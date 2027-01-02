package io.github.l1ve709.phoneguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.l1ve709.phoneguard.CommandParser.Action;

import com.google.zxing.common.BitMatrix;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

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

    @Test public void chatCommandsNeedNoPinUnlessRisky() {
        assertEquals(Action.LOCATE, CommandParser.parseChat("Locate").action);
        assertEquals("", CommandParser.parseChat("/photo").pin);
        assertEquals("30", CommandParser.parseChat("takip 30").arg);
        assertEquals("482913", CommandParser.parseChat("482913 wipe").pin);
        assertNull(CommandParser.parseChat("hello there"));
        assertNull(CommandParser.parseChat("482913 hello"));
        assertNull(CommandParser.parseChat(""));
        for (Action a : new Action[]{Action.STOP, Action.HIDE, Action.WIPE}) assertTrue(CommandParser.needsPin(a));
        assertFalse(CommandParser.needsPin(Action.LOCATE));
    }

    @Test public void refusesWeakPins() {
        for (String p : new String[]{"000000", "123456", "987654", "890123", "121212", "123123"}) {
            assertTrue(p, PinHasher.isWeak(p));
        }
        for (String p : new String[]{"482913", "112233", "19283746"}) assertFalse(p, PinHasher.isWeak(p));
    }

    @Test public void knowsCountries() {
        assertEquals("TR", Countries.of("+905321234567"));
        assertEquals("EG", Countries.of("+201001234567"));
        assertEquals("AE", Countries.of("+971501234567"));
        assertNull(Countries.of("+12025550123")); // shared by several countries
        assertNull(Countries.of("05321234567"));
        assertEquals("\uD83C\uDDF9\uD83C\uDDF7", Countries.flag("TR"));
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

    /** The key of the examples in RFC 6238. */
    private static final String KEY = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @Test public void oneTimeCodesMatchTheStandard() {
        assertEquals("287082", OneTimeCode.at(KEY, 59L / 30));
        assertEquals("081804", OneTimeCode.at(KEY, 1111111109L / 30));
        assertEquals("005924", OneTimeCode.at(KEY, 1234567890L / 30));
        assertEquals("353130", OneTimeCode.at(KEY, 20000000000L / 30));
    }

    @Test public void oneTimeCodesWorkOnceAndExpire() {
        long now = 1234567890000L, step = now / OneTimeCode.STEP_MS;
        Set<Long> used = new HashSet<>();
        String code = OneTimeCode.at(KEY, step);
        assertEquals(step, OneTimeCode.find(KEY, code, now, used));
        assertEquals(step, OneTimeCode.find(KEY, code, now + 4 * 60000, used));
        assertEquals(-1, OneTimeCode.find(KEY, code, now + 10 * 60000, used));
        used.add(step);
        assertEquals(-1, OneTimeCode.find(KEY, code, now, used));
        assertEquals(-1, OneTimeCode.find(KEY, "482913482913", now, used));
    }

    @Test public void commandsInARowGetDifferentCodes() {
        long now = 1234567890000L, last = 0;
        int n = 0;
        Set<Long> used = new HashSet<>();
        for (long s; (s = OneTimeCode.next(now, last)) >= 0; n++) {
            assertTrue(s > last);
            assertEquals(s, OneTimeCode.find(KEY, OneTimeCode.at(KEY, s), now, used));
            used.add(s);
            last = s;
        }
        assertTrue("only " + n, n >= 5);
        assertEquals(now / OneTimeCode.STEP_MS, OneTimeCode.next(now, last + 1000000)); // clock was wrong before
    }

    @Test public void pausesAfterWrongPinsGetLonger() {
        int[] minutes = {0, 0, 1, 0, 0, 2, 0, 0, 4, 0, 0, 8, 0, 0, 15, 0, 0, 15};
        for (int i = 0; i < minutes.length; i++) assertEquals(minutes[i] * 60000L, PinPause.after(i + 1));
        assertEquals(15 * 60000L, PinPause.after(3000));
        assertEquals(0, PinPause.left(0, 0, 5));
        assertEquals(40000, PinPause.left(100000, 60000, 120000));
        assertEquals(0, PinPause.left(100000, 60000, 160000));
        assertEquals(60000, PinPause.left(100000, 60000, 3000)); // restarted
    }

    @Test public void readsKeys() {
        assertEquals(KEY, OneTimeCode.parseKey("gezd gnbv gy3t qojq gezd gnbv gy3t qojq"));
        assertEquals(KEY, OneTimeCode.parseKey(OneTimeCode.uri(KEY, "Pixel 6 (Özel)")));
        for (String s : new String[]{"", "482913", "https://example.com", "otpauth://totp/x?issuer=y"}) {
            assertNull(s, OneTimeCode.parseKey(s));
        }
        String key = OneTimeCode.newKey();
        assertEquals(key, OneTimeCode.parseKey(key));
        assertNotEquals(key, OneTimeCode.newKey());
    }

    @Test public void qrCodeCanBeReadBack() throws Exception {
        String uri = OneTimeCode.uri(KEY, "SM-G991B");
        int w = 640, h = 480, size = 300;
        BitMatrix m = QrCode.encode(uri, size);
        byte[] picture = new byte[w * h * 3 / 2];
        for (int i = 0; i < w * h; i++) {
            int x = i % w - 150, y = i / w - 90;
            boolean black = x >= 0 && y >= 0 && x < size && y < size && m.get(x, y);
            picture[i] = (byte) (black ? 40 : 200);
        }
        assertEquals(uri, QrCode.decode(picture, w, h));
        assertNull(QrCode.decode(new byte[w * h], w, h));
    }
}
