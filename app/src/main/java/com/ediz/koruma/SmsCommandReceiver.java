package com.ediz.koruma;

import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Telephony;
import android.telephony.PhoneNumberUtils;
import android.telephony.SmsMessage;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.List;

public class SmsCommandReceiver extends BroadcastReceiver {
    private static final long WINDOW_MS = 15 * 60 * 1000;
    private static final String EVERYONE = "*";
    /** A sender is ignored for a while after five wrong PINs, all unknown senders together after twenty. */
    private static final AttemptLimiter PER_SENDER = new AttemptLimiter(5, WINDOW_MS);
    private static final AttemptLimiter OVERALL = new AttemptLimiter(20, WINDOW_MS);

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()) || !Prefs.hasPin(c)) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0 || parts[0] == null) return;
        StringBuilder body = new StringBuilder();
        for (SmsMessage m : parts) if (m != null && m.getMessageBody() != null) body.append(m.getMessageBody());
        String from = parts[0].getOriginatingAddress();
        if (from == null) return;

        CommandParser.Command cmd = CommandParser.parse(body.toString());
        if (cmd != null) handle(c.getApplicationContext(), from, cmd);
    }

    @SuppressWarnings("deprecation")
    private static boolean isTrusted(Context c, String from) {
        for (String n : Prefs.trusted(c)) if (PhoneNumberUtils.compare(n, from)) return true;
        return false;
    }

    private void handle(Context c, String from, CommandParser.Command cmd) {
        boolean trusted = isTrusted(c, from);
        if (!trusted && Prefs.on(c, Prefs.TRUSTED_ONLY)) return;
        // An unknown word after digits is most likely a verification code, not a command
        if (!trusted && cmd.action == CommandParser.Action.UNKNOWN) return;

        long now = SystemClock.elapsedRealtime();
        if (PER_SENDER.blocked(from, now) || (!trusted && OVERALL.blocked(EVERYONE, now))) return;
        if (!Prefs.checkPin(c, cmd.pin)) {
            if (cmd.action == CommandParser.Action.UNKNOWN) return;
            OVERALL.fail(EVERYONE, now);
            if (PER_SENDER.fail(from, now) == 3) {
                GuardService.run(c, GuardService.LOCATE_ALERT, c.getString(R.string.evt_wrong_sms, from));
            }
            return;
        }
        PER_SENDER.reset(from);
        execute(c, from, cmd);
    }

    private void execute(Context c, String from, CommandParser.Command cmd) {
        DevicePolicyManager dpm = c.getSystemService(DevicePolicyManager.class);
        switch (cmd.action) {
            case LOCATE:
                guard(c, from, GuardService.LOCATE, from, null);
                break;
            case TRACK: {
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
                SmsSender.send(c, from, info(c));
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
                reply(c, from, R.string.sms_unknown);
                break;
        }
    }

    private void guard(Context c, String from, String action, String arg, String ok) {
        if (!GuardService.run(c, action, arg)) reply(c, from, R.string.sms_blocked);
        else if (ok != null) SmsSender.send(c, from, ok);
    }

    private void reply(Context c, String to, int text) { SmsSender.send(c, to, c.getString(text)); }

    private void wipe(Context c, String from, DevicePolicyManager dpm) {
        if (!AdminReceiver.isActive(c)) { reply(c, from, R.string.sms_admin_off); return; }
        SmsSender.send(c, from, c.getString(R.string.sms_wipe_start,
                LocationHelper.lastKnownLink(c, c.getString(R.string.word_unknown))));
        // Give the reply a moment to leave the phone
        PendingResult pending = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                // wipeDevice() is reserved for device owners
                if (Build.VERSION.SDK_INT >= 34 && dpm.isDeviceOwnerApp(c.getPackageName())) dpm.wipeDevice(0);
                else dpm.wipeData(0);
            } catch (RuntimeException e) {
                Log.e("PhoneGuard", "Wipe failed", e);
                reply(c, from, R.string.sms_wipe_failed);
            } finally {
                pending.finish();
            }
        }, 5000);
    }

    private void ring(Context c, String from) {
        AudioManager am = c.getSystemService(AudioManager.class);
        try {
            am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            am.setStreamVolume(AudioManager.STREAM_RING, am.getStreamMaxVolume(AudioManager.STREAM_RING), 0);
            reply(c, from, R.string.sms_ring_ok);
        } catch (SecurityException e) {
            reply(c, from, R.string.sms_ring_dnd);
        }
    }

    private String info(Context c) {
        BatteryManager bm = c.getSystemService(BatteryManager.class);
        TelephonyManager tm = c.getSystemService(TelephonyManager.class);
        List<String> trusted = Prefs.trusted(c);
        String yes = c.getString(R.string.word_on), no = c.getString(R.string.word_off);
        return c.getString(R.string.info_header)
                + c.getString(R.string.info_model, Build.MODEL) + "\n"
                + c.getString(R.string.info_battery, bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%"
                        + (bm.isCharging() ? " ⚡" : "")) + "\n"
                + c.getString(R.string.info_carrier, tm.getNetworkOperatorName()) + "\n"
                + c.getString(R.string.info_admin, AdminReceiver.isActive(c) ? yes : no) + "\n"
                + c.getString(R.string.info_camera, GuardService.isCameraReady() ? yes : no) + "\n"
                + c.getString(R.string.info_trusted, trusted.size());
    }

    private void setAlias(Context c, boolean enable) {
        c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, "com.ediz.koruma.MainAlias"),
                enable ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }
}
