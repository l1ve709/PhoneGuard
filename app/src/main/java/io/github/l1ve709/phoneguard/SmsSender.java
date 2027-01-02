package io.github.l1ve709.phoneguard;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Sends SMS and retries for a few minutes while there is no service, e.g. right after a boot. */
public class SmsSender {
    private static final String TAG = "PhoneGuard";
    private static final int MAX_ATTEMPTS = 6;
    private static final AtomicInteger REQUEST = new AtomicInteger((int) (System.currentTimeMillis() & 0xFFFFFF));

    public static void send(Context c, String number, String text) { send(c.getApplicationContext(), number, text, 1); }

    private static void send(Context c, String number, String text, int attempt) {
        if (number == null || number.trim().isEmpty()) return;
        try {
            SmsManager sm = manager(c);
            ArrayList<String> parts = sm.divideMessage(text);
            Intent i = new Intent(c, Result.class)
                    .putExtra("number", number).putExtra("text", text).putExtra("attempt", attempt);
            PendingIntent pi = PendingIntent.getBroadcast(c, REQUEST.incrementAndGet(), i,
                    PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);
            if (parts.size() <= 1) {
                sm.sendTextMessage(number, null, text, pi, null);
            } else {
                ArrayList<PendingIntent> sent = new ArrayList<>();
                sent.add(pi);
                for (int n = 1; n < parts.size(); n++) sent.add(null);
                sm.sendMultipartTextMessage(number, null, parts, sent, null);
            }
        } catch (Exception e) {
            Log.w(TAG, "SMS could not be sent", e);
        }
    }

    private static SmsManager manager(Context c) {
        int sub = SubscriptionManager.getDefaultSmsSubscriptionId();
        if (sub == SubscriptionManager.INVALID_SUBSCRIPTION_ID
                && c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            // Dual-SIM phone set to "always ask": use the first active SIM
            List<SubscriptionInfo> l = c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList();
            if (l != null && !l.isEmpty()) sub = l.get(0).getSubscriptionId();
        }
        // SmsManager is available as a system service only since Android 12
        SmsManager sm = c.getSystemService(SmsManager.class);
        if (sm == null) {
            return sub != SubscriptionManager.INVALID_SUBSCRIPTION_ID
                    ? SmsManager.getSmsManagerForSubscriptionId(sub) : SmsManager.getDefault();
        }
        return sub != SubscriptionManager.INVALID_SUBSCRIPTION_ID && android.os.Build.VERSION.SDK_INT >= 31
                ? sm.createForSubscriptionId(sub) : sm;
    }

    public static class Result extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            int attempt = i.getIntExtra("attempt", MAX_ATTEMPTS);
            if (getResultCode() == Activity.RESULT_OK) return;
            Log.w(TAG, "SMS attempt " + attempt + " failed with code " + getResultCode());
            if (attempt >= MAX_ATTEMPTS) return;
            Context app = c.getApplicationContext();
            new Handler(Looper.getMainLooper()).postDelayed(
                    () -> send(app, i.getStringExtra("number"), i.getStringExtra("text"), attempt + 1),
                    15000L << (attempt - 1));
        }
    }
}
