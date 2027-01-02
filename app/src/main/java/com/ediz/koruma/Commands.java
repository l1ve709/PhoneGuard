package com.ediz.koruma;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.TelephonyManager;
import android.util.Log;

/**
 * Carries out commands, wherever they come from. The sender is a phone number or "chat:" and the id of a
 * {@link Chat}, and is where the answer goes.
 */
final class Commands {
    private static final String CHAT = "chat:";
    private static final AttemptLimiter CHAT_PINS = new AttemptLimiter(5, 15 * 60 * 1000);

    private Commands() { }

    static boolean isChat(String sender) { return sender.startsWith(CHAT); }

    static void reply(Context c, String to, String text) {
        if (!isChat(to)) { SmsSender.send(c, to, text); return; }
        Chat chat = Chat.byId(to.substring(CHAT.length()));
        if (chat == null || !chat.enabled(c)) return;
        Chat.IO.execute(() -> {
            try { chat.send(c, text, null); } catch (Exception e) { chat.failed(c, e); }
        });
    }

    private static void reply(Context c, String to, int text) { reply(c, to, c.getString(text)); }

    /** A message from the owner's chat account. Only commands that a thief could abuse need the PIN. */
    static void fromChat(Context c, Chat chat, String body) {
        String from = CHAT + chat.id;
        CommandParser.Command cmd = CommandParser.parseChat(body);
        if (cmd == null) { reply(c, from, R.string.chat_help); return; }
        long now = SystemClock.elapsedRealtime();
        if (!cmd.pin.isEmpty() || CommandParser.needsPin(cmd.action)) {
            if (CHAT_PINS.blocked(from, now)) { reply(c, from, R.string.chat_blocked); return; }
            if (!Prefs.checkPin(c, cmd.pin) && !Codes.accept(c, cmd.pin, System.currentTimeMillis())) {
                if (!cmd.pin.isEmpty()) CHAT_PINS.fail(from, now);
                reply(c, from, cmd.pin.isEmpty() ? R.string.chat_needs_pin : R.string.wrong_pin);
                return;
            }
            CHAT_PINS.reset(from);
        }
        execute(c, from, cmd);
    }

    /** Must be called on the main thread, after the sender has been checked. */
    static void execute(Context c, String from, CommandParser.Command cmd) {
        DevicePolicyManager dpm = c.getSystemService(DevicePolicyManager.class);
        switch (cmd.action) {
            case LOCATE:
                LocationHelper.turnOn(c);
                guard(c, from, GuardService.LOCATE, from, null);
                break;
            case TRACK: {
                LocationHelper.turnOn(c);
                int min = CommandParser.trackMinutes(cmd.arg);
                guard(c, from, GuardService.TRACK, min + " " + from,
                        c.getString(R.string.sms_track_on, min, GuardService.TRACK_UPDATES));
                break;
            }
            case UNTRACK:
                guard(c, from, GuardService.UNTRACK, null, c.getString(R.string.sms_track_off));
                break;
            case ALARM:
                guard(c, from, GuardService.SIREN, null, c.getString(R.string.sms_alarm_on));
                break;
            case STOP:
                guard(c, from, GuardService.SIREN_STOP, null, c.getString(R.string.sms_alarm_off));
                break;
            case PHOTO:
                guard(c, from, GuardService.PHOTO, from, null);
                break;
            case LOCK:
                if (!AdminReceiver.isActive(c)) { reply(c, from, R.string.sms_admin_off); break; }
                dpm.lockNow();
                reply(c, from, cmd.arg.isEmpty() ? R.string.sms_lock_ok : R.string.sms_lock_no_passcode);
                break;
            case WIPE:
                wipe(c, from, dpm);
                break;
            case INFO:
                reply(c, from, info(c));
                break;
            case HIDE:
                setAlias(c, false);
                reply(c, from, R.string.sms_hidden);
                break;
            case SHOW:
                setAlias(c, true);
                reply(c, from, R.string.sms_shown);
                break;
            case RING:
                ring(c, from);
                break;
            default:
                reply(c, from, isChat(from) ? R.string.chat_help : R.string.sms_unknown);
                break;
        }
    }

    private static void guard(Context c, String from, String action, String arg, String ok) {
        if (!GuardService.run(c, action, arg)) reply(c, from, R.string.sms_blocked);
        else if (ok != null) reply(c, from, ok);
    }

    private static void wipe(Context c, String from, DevicePolicyManager dpm) {
        if (!AdminReceiver.isActive(c)) { reply(c, from, R.string.sms_admin_off); return; }
        GuardService.run(c, GuardService.REFRESH, null); // keeps the process alive until the reset
        reply(c, from, c.getString(R.string.sms_wipe_start,
                LocationHelper.lastKnownLink(c, c.getString(R.string.word_unknown))));
        // Give the reply a moment to leave the phone
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                // wipeDevice() is reserved for device owners
                if (Build.VERSION.SDK_INT >= 34 && dpm.isDeviceOwnerApp(c.getPackageName())) dpm.wipeDevice(0);
                else dpm.wipeData(0);
            } catch (RuntimeException e) {
                Log.e("PhoneGuard", "Wipe failed", e);
                reply(c, from, R.string.sms_wipe_failed);
            }
        }, 5000);
    }

    private static void ring(Context c, String from) {
        AudioManager am = c.getSystemService(AudioManager.class);
        try {
            am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            am.setStreamVolume(AudioManager.STREAM_RING, am.getStreamMaxVolume(AudioManager.STREAM_RING), 0);
            reply(c, from, R.string.sms_ring_ok);
        } catch (SecurityException e) {
            reply(c, from, R.string.sms_ring_dnd);
        }
    }

    private static String info(Context c) {
        BatteryManager bm = c.getSystemService(BatteryManager.class);
        TelephonyManager tm = c.getSystemService(TelephonyManager.class);
        String yes = c.getString(R.string.word_on), no = c.getString(R.string.word_off);
        return c.getString(R.string.info_header)
                + c.getString(R.string.info_model, Build.MODEL) + "\n"
                + c.getString(R.string.info_battery, bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%"
                        + (bm.isCharging() ? " ⚡" : "")) + "\n"
                + c.getString(R.string.info_carrier, tm.getNetworkOperatorName()) + "\n"
                + c.getString(R.string.info_admin, AdminReceiver.isActive(c) ? yes : no) + "\n"
                + c.getString(R.string.info_camera, GuardService.isCameraReady() ? yes : no) + "\n"
                + c.getString(R.string.info_trusted, Prefs.trusted(c).size());
    }

    private static void setAlias(Context c, boolean enable) {
        c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, "com.ediz.koruma.MainAlias"),
                enable ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }
}
