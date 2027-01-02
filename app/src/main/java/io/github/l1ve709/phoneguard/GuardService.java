package io.github.l1ve709.phoneguard;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserManager;
import android.telephony.SubscriptionManager;
import android.util.Log;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/**
 * The one long-running service behind all protection features. Android delivers shutdown, SIM, charger
 * and similar broadcasts only to running apps, and gives the camera only to a service that was started
 * while the app was open, so everything runs here instead of in short-lived services.
 */
public class GuardService extends Service implements SensorEventListener {
    static final String REFRESH = "refresh";
    static final String REBOOTED = "rebooted";
    static final String LOCATE = "locate";
    static final String LOCATE_ALERT = "locate_alert";
    static final String SIREN = "siren";
    static final String SIREN_STOP = "siren_stop";
    static final String PHOTO = "photo";
    static final String INTRUDER = "intruder";
    static final String TRACK = "track";
    static final String UNTRACK = "untrack";
    static final String TRACK_TICK = "track_tick";
    static final String CHAT_TICK = "chat_tick";

    static final int TRACK_UPDATES = 12;
    private static final long SIREN_MAX_MS = 30 * 60 * 1000;
    private static final long LOCATE_MS = 25000;
    private static final long CHAT_AWAKE_MS = 30 * 1000;
    private static final long CHAT_ASLEEP_MS = 10 * 60 * 1000;

    private static final String TAG = "PhoneGuard";
    private static GuardService instance;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable sirenTimeout = () -> Siren.stop(this);
    private final Runnable chargerAlarm = () -> tripped(AlertType.CHARGER, R.string.evt_charger);
    private SubscriptionManager.OnSubscriptionsChangedListener simListener;
    private MotionDetector motion;
    private PowerManager.WakeLock motionLock;
    private boolean cameraReady;
    private boolean polling;
    private boolean simSeen;
    private final Runnable chatPoll = this::pollChats;
    private final Runnable simRemoved = () -> Alerts.raise(this, AlertType.SIM_REMOVED,
            getString(R.string.alert_fmt, getString(R.string.evt_sim_removed)));

    static boolean isRunning() { return instance != null; }

    /** False after a reboot until the app is opened once, since Android then withholds the camera. */
    static boolean isCameraReady() { return instance != null && instance.cameraReady; }

    /** Runs an action, starting the service if needed. Must be called on the main thread. */
    static boolean run(Context c, String action, String arg) {
        // While the app is visible, go through a real start: that is what grants camera access
        if (instance != null && !Session.isVisible()) {
            instance.handle(action, arg);
            return true;
        }
        try {
            c.startForegroundService(new Intent(c, GuardService.class).setAction(action).putExtra("arg", arg));
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "Android refused to start the guard service", e);
            return false;
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        Notify.channels(this);

        IntentFilter f = new IntentFilter(Intent.ACTION_SHUTDOWN);
        f.addAction(Intent.ACTION_BATTERY_LOW);
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);
        f.addAction(Intent.ACTION_USER_UNLOCKED);
        registerReceiver(events, f);

        getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(network);
        Chat.IO.execute(() -> EventLog.purge(this));
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        goForeground();
        handle(i == null || i.getAction() == null ? REFRESH : i.getAction(), i == null ? null : i.getStringExtra("arg"));
        return START_STICKY;
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void goForeground() {
        int base = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        if (Build.VERSION.SDK_INT >= 30) {
            int extra = 0;
            if (granted(Manifest.permission.CAMERA)) extra |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) extra |= ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            if (extra != 0 && (Session.isVisible() || cameraReady)) {
                try {
                    startForeground(Notify.ID_GUARD, Notify.guard(this), base | extra);
                    cameraReady = granted(Manifest.permission.CAMERA);
                    return;
                } catch (RuntimeException e) {
                    Log.w(TAG, "Continuing without camera and location access", e);
                }
            }
            cameraReady = false;
            startForeground(Notify.ID_GUARD, Notify.guard(this), base);
        } else {
            cameraReady = granted(Manifest.permission.CAMERA);
            startForeground(Notify.ID_GUARD, Notify.guard(this));
        }
    }

    private void handle(String action, String arg) {
        switch (action) {
            case REBOOTED:
                refresh();
                locateAlert(AlertType.REBOOT, getString(R.string.evt_reboot));
                break;
            case LOCATE: locateReply(arg); break;
            case LOCATE_ALERT: reported(arg); break;
            case SIREN: startSiren(); break;
            case SIREN_STOP: stopSiren(); break;
            case PHOTO: photo(arg, null); break;
            case INTRUDER:
                photo(null, reported(arg));
                break;
            case TRACK: startTracking(arg); break;
            case UNTRACK: Prefs.setInt(this, "track_left", 0); scheduleTrack(); break;
            case TRACK_TICK: trackTick(); break;
            case CHAT_TICK: pollChats(); break;
            default: refresh(); break;
        }
    }

    /** Applies settings and permissions that may have changed. */
    private void refresh() {
        listenForSims();
        checkSim();
        updateMotion();
        scheduleTrack();
        pollChats();
        blockSafeMode();
        if (!Prefs.on(this, Prefs.ARM_CHARGER)) main.removeCallbacks(chargerAlarm);
    }

    // --- system events -------------------------------------------------------------------------

    private final BroadcastReceiver events = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            switch (String.valueOf(i.getAction())) {
                case Intent.ACTION_SHUTDOWN:
                    Alerts.raise(c, AlertType.SHUTDOWN, getString(R.string.sms_shutdown,
                            LocationHelper.lastKnownLink(c, getString(R.string.word_unknown))));
                    break;
                case Intent.ACTION_BATTERY_LOW:
                    locateAlert(AlertType.LOW_BATTERY, getString(R.string.evt_low_battery));
                    break;
                case Intent.ACTION_POWER_DISCONNECTED:
                    // Five seconds for the owner to plug it back in
                    if (Prefs.on(c, Prefs.ARM_CHARGER)) main.postDelayed(chargerAlarm, 5000);
                    break;
                case Intent.ACTION_POWER_CONNECTED:
                    main.removeCallbacks(chargerAlarm);
                    break;
                case Intent.ACTION_USER_UNLOCKED:
                    Chat.IO.execute(() -> Chat.flushAll(GuardService.this));
                    break;
                default:
                    break;
            }
        }
    };

    private final ConnectivityManager.NetworkCallback network = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { Chat.IO.execute(() -> Chat.flushAll(GuardService.this)); }
    };

    private void listenForSims() {
        if (simListener != null || !SimMonitor.permitted(this)) return;
        simListener = new SubscriptionManager.OnSubscriptionsChangedListener() {
            @Override public void onSubscriptionsChanged() { checkSim(); }
        };
        getSystemService(SubscriptionManager.class).addOnSubscriptionsChangedListener(simListener);
    }

    private void checkSim() {
        String carrier = SimMonitor.findNew(this);
        if (carrier != null) locateAlert(AlertType.SIM, getString(R.string.evt_sim, carrier));
        // Without a SIM card no SMS can be sent, but the chats may still be reachable over Wi-Fi
        main.removeCallbacks(simRemoved);
        if (SimMonitor.present(this)) simSeen = true;
        else if (simSeen) { simSeen = false; main.postDelayed(simRemoved, 10000); }
    }

    private void blockSafeMode() {
        DevicePolicyManager dpm = getSystemService(DevicePolicyManager.class);
        if (dpm.isDeviceOwnerApp(getPackageName())) {
            dpm.addUserRestriction(new ComponentName(this, AdminReceiver.class), UserManager.DISALLOW_SAFE_BOOT);
        }
    }

    // --- chat commands -------------------------------------------------------------------------

    /** Asks the bots for new commands: often while the phone is awake, every ten minutes while it sleeps. */
    private void pollChats() {
        main.removeCallbacks(chatPoll);
        AlarmManager am = getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 2, new Intent(this, SystemReceiver.class).setAction(CHAT_TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!Chat.anyEnabled(this) || !Prefs.on(this, Prefs.CHAT_COMMANDS)) return;
        main.postDelayed(chatPoll, CHAT_AWAKE_MS);
        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + CHAT_ASLEEP_MS, pi);
        if (polling) return;
        polling = true;
        PowerManager.WakeLock w = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "phoneguard:chat");
        w.acquire(60000);
        Chat.IO.execute(() -> {
            for (Chat chat : Chat.ALL) {
                if (!chat.enabled(this)) continue;
                try {
                    List<String> texts = chat.poll(this);
                    chat.worked(this);
                    for (String text : texts) {
                        main.post(() -> Commands.fromChat(getApplicationContext(), chat, text));
                    }
                } catch (Exception e) {
                    chat.failed(this, e);
                }
            }
            main.post(() -> {
                polling = false;
                if (w.isHeld()) w.release();
            });
        });
    }

    // --- location ------------------------------------------------------------------------------

    private static String now() {
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(new Date());
    }

    private void withLocation(LocationHelper.Callback cb) {
        PowerManager.WakeLock w = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "phoneguard:locate");
        w.acquire(LOCATE_MS + 5000);
        LocationHelper.request(this, LOCATE_MS, link -> {
            cb.onResult(link);
            if (w.isHeld()) w.release();
        });
    }

    private void locateReply(String to) {
        withLocation(link -> {
            String text = getString(R.string.sms_locate_cmd, link, now());
            // Chats get every recorded event anyway
            if (!Commands.isChat(to)) SmsSender.send(this, to, text);
            Alerts.record(this, text, null, true);
        });
    }

    /** Sends the alert at once and the position as soon as there is one. */
    private void locateAlert(AlertType type, String what) {
        Alerts.raise(this, type, getString(R.string.alert_fmt, what));
        withLocation(link -> Alerts.position(this, type, getString(R.string.sms_locate_cmd, link, now())));
    }

    /** arg: the {@link AlertType}, a space and the text. */
    private AlertType reported(String arg) {
        int space = arg.indexOf(' ');
        AlertType type = AlertType.valueOf(arg.substring(0, space));
        locateAlert(type, arg.substring(space + 1));
        return type;
    }

    /** arg: minutes, a space and the number to report to. */
    private void startTracking(String arg) {
        int space = arg.indexOf(' ');
        Prefs.setInt(this, "track_minutes", Integer.parseInt(arg.substring(0, space)));
        Prefs.setString(this, "track_to", arg.substring(space + 1));
        Prefs.setInt(this, "track_left", TRACK_UPDATES);
        trackTick();
    }

    private void trackTick() {
        int left = Prefs.getInt(this, "track_left");
        if (left <= 0) return;
        Prefs.setInt(this, "track_left", left - 1);
        Prefs.setLong(this, "track_next", System.currentTimeMillis() + Prefs.getInt(this, "track_minutes") * 60000L);
        locateReply(Prefs.getString(this, "track_to"));
        scheduleTrack();
    }

    private void scheduleTrack() {
        AlarmManager am = getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 1, new Intent(this, SystemReceiver.class).setAction(TRACK_TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (Prefs.getInt(this, "track_left") > 0) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Prefs.getLong(this, "track_next"), pi);
        }
    }

    // --- siren, camera, motion -----------------------------------------------------------------

    private void startSiren() {
        Siren.start(this);
        main.removeCallbacks(sirenTimeout);
        main.postDelayed(sirenTimeout, SIREN_MAX_MS);
    }

    /** Also disarms, otherwise the siren would start again at the next movement. */
    private void stopSiren() {
        main.removeCallbacks(sirenTimeout);
        main.removeCallbacks(chargerAlarm);
        Siren.stop(this);
        Prefs.set(this, Prefs.ARM_CHARGER, false);
        Prefs.set(this, Prefs.ARM_MOTION, false);
        updateMotion();
    }

    private void tripped(AlertType type, int what) {
        startSiren();
        Prefs.set(this, Prefs.ARM_CHARGER, false);
        Prefs.set(this, Prefs.ARM_MOTION, false);
        updateMotion();
        locateAlert(type, getString(what));
        photo(null, type);
    }

    /** Takes a photo for an alert, or on command (no type). If a number is given, reports the result to it. */
    private void photo(String replyTo, AlertType type) {
        new Thread(() -> {
            String text;
            byte[] jpeg = null;
            try {
                jpeg = PhotoCapture.front();
                text = getString(Chat.anyEnabled(this) ? R.string.photo_saved_chat : R.string.photo_saved);
            } catch (Exception e) {
                Log.w(TAG, "Photo failed", e);
                text = getString(cameraReady ? R.string.photo_failed : R.string.photo_not_ready);
            }
            Alerts.record(this, text, jpeg, type == null || type.chat(this));
            if (replyTo != null && !Commands.isChat(replyTo)) SmsSender.send(this, replyTo, text);
        }).start();
    }

    private void updateMotion() {
        boolean want = Prefs.on(this, Prefs.ARM_MOTION);
        if (want == (motion != null)) return;
        SensorManager sm = getSystemService(SensorManager.class);
        if (want) {
            Sensor s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s == null) return;
            motion = new MotionDetector();
            motionLock = getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "phoneguard:motion");
            motionLock.acquire(12 * 60 * 60 * 1000L);
            sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
        } else {
            sm.unregisterListener(this);
            motion = null;
            if (motionLock.isHeld()) motionLock.release();
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (motion != null && motion.sample(e.values[0], e.values[1], e.values[2], SystemClock.elapsedRealtime())) {
            tripped(AlertType.MOTION, R.string.evt_motion);
        }
    }

    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }

    @Override
    public void onDestroy() {
        instance = null;
        main.removeCallbacksAndMessages(null);
        Siren.stop(this);
        getSystemService(SensorManager.class).unregisterListener(this);
        if (motionLock != null && motionLock.isHeld()) motionLock.release();
        if (simListener != null) {
            getSystemService(SubscriptionManager.class).removeOnSubscriptionsChangedListener(simListener);
        }
        getSystemService(ConnectivityManager.class).unregisterNetworkCallback(network);
        unregisterReceiver(events);
        super.onDestroy();
    }
}
