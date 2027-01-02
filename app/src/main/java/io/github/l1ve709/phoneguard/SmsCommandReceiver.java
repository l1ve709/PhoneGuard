package io.github.l1ve709.phoneguard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.provider.Telephony;
import android.telephony.PhoneNumberUtils;
import android.telephony.SmsMessage;

public class SmsCommandReceiver extends BroadcastReceiver {
    private static final long WINDOW_MS = 15 * 60 * 1000;
    private static final String EVERYONE = "*";
    /** A sender is ignored for a while after five wrong PINs, all unknown senders together after twenty. */
    private static final AttemptLimiter PER_SENDER = new AttemptLimiter(5, WINDOW_MS);
    private static final AttemptLimiter OVERALL = new AttemptLimiter(20, WINDOW_MS);
    /** Several one-time codes are valid at any moment, so patient guessing has to be limited as well. */
    private static final AttemptLimiter DAILY = new AttemptLimiter(60, 24 * 60 * 60 * 1000L);
    /** Applies to trusted numbers too, since a sender can be forged. */
    private static final AttemptLimiter DAILY_SENDER = new AttemptLimiter(20, 24 * 60 * 60 * 1000L);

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
        if (cmd != null) handle(c.getApplicationContext(), from, cmd, parts[0].getTimestampMillis());
    }

    @SuppressWarnings("deprecation")
    private static boolean isTrusted(Context c, String from) {
        for (String n : Prefs.trusted(c)) if (PhoneNumberUtils.compare(n, from)) return true;
        return false;
    }

    private void handle(Context c, String from, CommandParser.Command cmd, long sentAt) {
        boolean trusted = isTrusted(c, from);
        if (!trusted && Prefs.on(c, Prefs.TRUSTED_ONLY)) return;
        // An unknown word after digits is most likely a verification code, not a command
        if (!trusted && cmd.action == CommandParser.Action.UNKNOWN) return;

        long now = SystemClock.elapsedRealtime();
        if (PER_SENDER.blocked(from, now) || DAILY_SENDER.blocked(from, now)) return;
        if (!trusted && (OVERALL.blocked(EVERYONE, now) || DAILY.blocked(EVERYONE, now))) return;
        boolean codesOnly = Codes.required(c);
        if (!Codes.accept(c, cmd.pin, sentAt) && (codesOnly || !Prefs.checkPin(c, cmd.pin))) {
            if (cmd.action == CommandParser.Action.UNKNOWN) return;
            OVERALL.fail(EVERYONE, now);
            DAILY.fail(EVERYONE, now);
            DAILY_SENDER.fail(from, now);
            if (codesOnly && trusted && Prefs.checkPin(c, cmd.pin)) Commands.reply(c, from, c.getString(R.string.codes_needed));
            if (PER_SENDER.fail(from, now) == 3) {
                GuardService.run(c, GuardService.LOCATE_ALERT,
                        AlertType.WRONG_PIN + " " + c.getString(R.string.evt_wrong_sms, from));
            }
            return;
        }
        PER_SENDER.reset(from);
        DAILY_SENDER.reset(from);
        Commands.execute(c, from, cmd);
    }
}
