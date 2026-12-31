package com.ediz.koruma;

import android.content.Context;
import android.telephony.SmsManager;

import java.util.ArrayList;

public class SmsSender {
    public static void send(Context c, String number, String text) {
        if (number == null || number.trim().isEmpty()) return;
        try {
            // Available as a system service only since Android 12; null before that
            SmsManager sm = c.getSystemService(SmsManager.class);
            if (sm == null) sm = SmsManager.getDefault();
            ArrayList<String> parts = sm.divideMessage(text);
            if (parts.size() <= 1) sm.sendTextMessage(number, null, text, null, null);
            else sm.sendMultipartTextMessage(number, null, parts, null, null);
        } catch (Throwable ignored) { }
    }
}
