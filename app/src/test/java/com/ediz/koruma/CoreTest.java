package com.ediz.koruma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ediz.koruma.CommandParser.Action;

import org.junit.Test;

public class CoreTest {

    private static void command(String sms, Action action, String arg) {
        CommandParser.Command c = CommandParser.parse(sms);
        assertEquals(sms, "482913", c.pin);
        assertEquals(sms, action, c.action);
        assertEquals(sms, arg, c.arg);
    }

    @Test public void understandsCommands() {
        command("482913 locate", Action.LOCATE, "");
        command(" 482913  LOCATE \n", Action.LOCATE, "");
        command("482913konum", Action.LOCATE, "");
        command("482913 lock 9999", Action.LOCK, "9999");
        command("482913 KİLİT", Action.LOCK, "");
        command("482913 aç", Action.SHOW, "");
        command("482913 SIL", Action.WIPE, "");
        command("482913 track 30", Action.TRACK, "30");
        command("482913 is your verification code", Action.UNKNOWN, "your verification code");
    }

    @Test public void ignoresOrdinaryMessages() {
        for (String s : new String[]{null, "", "stop", "Hello", "Your code is 482913", "482913", "2024 info",
                "Call 5551234567 alarm", "1234567890123 alarm"}) {
            assertNull(s, CommandParser.parse(s));
        }
    }

    @Test public void limitsTrackingInterval() {
        assertEquals(15, CommandParser.trackMinutes(""));
        assertEquals(5, CommandParser.trackMinutes("1"));
        assertEquals(30, CommandParser.trackMinutes("30"));
        assertEquals(120, CommandParser.trackMinutes("9999"));
    }

    @Test public void hashesPins() {
        String h = PinHasher.hash("482913");
        assertFalse(h.contains("482913"));
        assertNotEquals(h, PinHasher.hash("482913"));
        assertTrue(PinHasher.matches("482913", h));
        assertFalse(PinHasher.matches("482914", h));
        assertFalse(PinHasher.matches("", h));
        assertFalse(PinHasher.matches("482913", null));
    }

    @Test public void limitsAttempts() {
        AttemptLimiter l = new AttemptLimiter(3, 1000);
        assertEquals(1, l.fail("a", 0));
        assertEquals(2, l.fail("a", 100));
        assertFalse(l.blocked("a", 100));
        assertEquals(3, l.fail("a", 200));
        assertTrue(l.blocked("a", 300));
        assertFalse(l.blocked("b", 300));
        assertFalse(l.blocked("a", 1000));
        l.fail("a", 1001);
        l.reset("a");
        assertFalse(l.blocked("a", 1001));
    }

    @Test public void detectsMotionOnlyAfterSettling() {
        MotionDetector d = new MotionDetector();
        assertFalse(d.sample(5, 5, 5, 0));
        assertFalse(d.sample(0, 0, 9.8f, 9000));
        for (int t = 10000; t < 20000; t += 200) assertFalse(d.sample(0.1f, 0, 9.7f, t));
        assertFalse(d.sample(4, 0, 9, 20000));      // a single bump
        assertFalse(d.sample(0, 0, 9.8f, 20200));
        assertFalse(d.sample(4, 0, 9, 20400));
        assertFalse(d.sample(4, 1, 8, 20600));
        assertTrue(d.sample(3, 2, 8, 20800));
    }
}
