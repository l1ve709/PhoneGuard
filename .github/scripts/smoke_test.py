#!/usr/bin/env python3
"""End-to-end test of the release APK on a running emulator: set-up, then one part.

commands: SMS commands and alarms. reboot: restart of protection, then a factory reset.
"""
import base64
import glob
import hashlib
import hmac
import os
import re
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "io.github.l1ve709.phoneguard"
PIN = "482913"
OWNER = "5551234567"
STRANGER = "5559876543"
OUT = "smoke"
os.makedirs(OUT, exist_ok=True)


def adb(*args, check=True, timeout=60):
    r = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout, errors="replace")
    if check and r.returncode:
        raise RuntimeError(f"adb {' '.join(args)}: {r.stdout}{r.stderr}")
    return r.stdout + r.stderr


def shell(cmd, **kw):
    return adb("shell", cmd, **kw)


def step(text):
    print(f"--- {text}", flush=True)


def wait(what, condition, seconds=30):
    end = time.time() + seconds
    while time.time() < end:
        if condition():
            print(f"ok: {what}", flush=True)
            return
        time.sleep(1)
    raise AssertionError(f"timed out: {what}")


def nodes():
    for _ in range(5):
        shell("uiautomator dump /sdcard/ui.xml", check=False)
        xml = adb("exec-out", "cat", "/sdcard/ui.xml", check=False)
        try:
            return list(ET.fromstring(xml[xml.index("<?xml"):]).iter("node"))
        except (ValueError, ET.ParseError):
            time.sleep(1)
    return []


def find(view):
    for attempt in range(20):
        for n in nodes():
            if n.get("resource-id") == f"{PKG}:id/{view}":
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
                if y2 - y1 > 20:
                    return n, (x1 + x2) // 2, (y1 + y2) // 2
        # Look further down first, then all the way back up
        a, b = (7, 4) if attempt < 7 else (3, 7)
        shell(f"input swipe {W // 2} {H * a // 10} {W // 2} {H * b // 10} 300")
    raise AssertionError(f"view not found: {view}")


def tap(view):
    _, x, y = find(view)
    shell(f"input tap {x} {y}")
    time.sleep(1)


def fill(view, text, clear=0):
    tap(view)
    if clear:
        shell("input keyevent 123")  # end of the text
        shell("input keyevent " + " ".join(["67"] * clear))
    shell(f"input text {text}")


def open_app():
    # A busy emulator may drop the start or show it late
    for _ in range(4):
        shell("cmd statusbar collapse", check=False)
        shell(f"am start -W -n {PKG}/.MainAlias")
        for _ in range(5):
            if any(n.get("package") == PKG for n in nodes()):
                break
            time.sleep(1)
        else:
            continue
        break
    else:
        raise AssertionError("the app does not come to the foreground")
    if any(n.get("resource-id") == f"{PKG}:id/etPinEntry" for n in nodes()):
        fill("etPinEntry", PIN)
        tap("btnUnlock")
        time.sleep(2)


def tap_described(text):
    for _ in range(8):
        for n in nodes():
            if n.get("content-desc") == text:
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
                if y2 - y1 > 20:
                    shell(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
                    time.sleep(1)
                    return n
        shell(f"input swipe {W // 2} {H * 7 // 10} {W // 2} {H * 4 // 10} 300")
    raise AssertionError(f"not found: {text}")


def sent():
    query = "content query --uri content://sms/sent --projection body"
    out = shell(query, check=False)
    if "Row:" not in out and "No result" not in out:
        out = shell(f"su 0 {query}", check=False)  # Android 8 does not let the shell read SMS
    # Never mistake an unreadable list for an empty one
    assert "Row:" in out or "No result" in out, f"cannot read the sent SMS: {out[:300]}"
    return out


def home():
    shell("input keyevent HOME")
    time.sleep(2)


def sms(sender, text):
    print(f"sms from {sender}: {text}", flush=True)
    adb("emu", "sms", "send", sender, text)


def siren():
    dump = shell("dumpsys notification --noredact", check=False)
    return bool(re.search(rf"NotificationRecord\([^\n]*pkg={PKG}[^\n]*id=1002", dump))


def asleep():
    return "mWakefulness=Awake" not in shell("dumpsys power")


def siren_screen():
    # Only the "Hist" lines list open screens; others also mention the last one that was closed
    dump = shell("dumpsys activity activities", check=False)
    return bool(re.search(r"Hist\s+#\d+: ActivityRecord\{[^\n]*\.AlarmActivity", dump))


def guard():
    return "isForeground=true" in shell(f"dumpsys activity services {PKG}/.GuardService", check=False)


def history():
    open_app()
    tap("btnEvents")
    time.sleep(2)
    text = "\n".join(n.get("text") or "" for n in nodes())
    shell("input keyevent BACK")
    home()
    return text


def code(key, step):
    """One-time code as an authenticator app calculates it (RFC 6238)."""
    h = hmac.new(base64.b32decode(key), struct.pack(">Q", step), hashlib.sha1).digest()
    o = h[19] & 15
    return f"{(struct.unpack('>I', h[o:o + 4])[0] & 0x7fffffff) % 1000000:06d}"


def phone_step():
    return int(shell("date +%s").split()[0]) // 30


def crashes():
    log = adb("logcat", "-d", "-b", "crash", check=False)
    return log if PKG in log else ""


def main():
    global W, H
    W, H = map(int, re.findall(r"(\d+)x(\d+)", shell("wm size"))[-1])
    api = int(shell("getprop ro.build.version.sdk"))

    new = glob.glob("PhoneGuard-*.apk")[0]
    if sys.argv[1] == "screenshots":
        return screenshots(new, sys.argv[2])
    old = "old/old.apk"
    # The reboot part starts from the previous release to cover the update as well
    upgrade = sys.argv[1] == "reboot" and os.path.exists(old)

    step(f"install and start without any permission (update test: {upgrade})")
    print(adb("install", old if upgrade else new, timeout=180))
    open_app()
    adb_png("1-first-start")
    find("etPin")

    if not upgrade:
        wizard()

    step("grant permissions and set up")
    print(adb("install", "-r", "-g", old if upgrade else new, timeout=180))
    print(shell(f"dpm set-active-admin {PKG}/.AdminReceiver"))
    shell(f"dumpsys deviceidle whitelist +{PKG}")
    adb("emu", "geo", "fix", "28.9784", "41.0082")
    open_app()
    fill("etPin", PIN)
    fill("etPin2", PIN)
    fill("etTrusted", OWNER)
    tap("btnSave")
    if upgrade:
        step("update from the previous release")
        home()
        print(adb("install", "-r", "-g", new, timeout=180))
    wait("guard service runs", guard)
    home()
    open_app()
    adb_png("2-set-up")
    home()

    if sys.argv[1] == "commands":
        commands()
    else:
        reboot_and_wipe(api)
    print("ALL PASSED")


def screenshots(apk, lang):
    """Pictures for the README, taken from the real app. Needs Android 13+ for the app language."""
    def clean_status_bar():
        shell("settings put global sysui_demo_allowed 1")
        demo = "am broadcast -a com.android.systemui.demo -e command"
        shell(f"{demo} enter; {demo} clock -e hhmm 0941; {demo} notifications -e visible false; "
              f"{demo} battery -e level 100 -e plugged false; "
              f"{demo} network -e mobile show -e datatype none -e level 4")
        time.sleep(2)

    def restart():
        shell(f"am force-stop {PKG}")
        open_app()

    # Nothing else may cover the app: no "isn't responding" windows, no message banners
    shell("settings put global hide_error_dialogs 1")
    shell("pm disable-user --user 0 com.google.android.apps.messaging")
    print(adb("install", apk, timeout=180))
    shell(f"cmd locale set-app-locales {PKG} --user 0 --locales {lang}")
    clean_status_bar()
    open_app()
    fill("etPin", PIN)
    fill("etPin2", PIN)
    fill("etTrusted", "2025550123")
    tap("btnSave")
    find("tvStepTitle")
    time.sleep(4)  # until the "saved" message is gone
    adb_png("wizard")

    print(adb("install", "-r", "-g", apk, timeout=180))
    shell(f"dpm set-active-admin {PKG}/.AdminReceiver; dumpsys deviceidle whitelist +{PKG}")
    restart()
    wait("guard service runs", guard)
    time.sleep(2)
    adb_png("main")

    # The incident history is missing here because Android blocks pictures of it
    for button, name in (("btnAlerts", "notifications"), ("btnConnections", "connections")):
        tap(button)
        time.sleep(3)
        adb_png(name)
        shell("input keyevent BACK")
        time.sleep(1)
    restart()
    tap("btnRemote")
    fill("etRemoteNumber", "2025550123")
    fill("etRemoteKey", "GEZDGNBVGY3TQOJQ")
    tap("btnRemoteSave")
    time.sleep(3)
    adb_png("remote")
    home()
    shell("input keyevent SLEEP")
    time.sleep(3)
    sms(OWNER, f"{PIN} alarm")
    wait("siren screen", lambda: siren_screen() and not asleep())
    time.sleep(4)
    adb_png("siren")
    sms(OWNER, f"{PIN} stop")
    wait("siren off", lambda: not siren())
    shell("input keyevent WAKEUP; wm dismiss-keyguard; cmd uimode night yes")
    clean_status_bar()
    restart()
    time.sleep(2)
    adb_png("main-dark")
    assert not crashes(), crashes()


def wizard():
    step("set-up wizard asks for permissions one by one")
    fill("etPin", "123456")
    fill("etPin2", "123456")
    fill("etTrusted", "2025550123")
    tap("btnSave")
    assert not guard(), "a weak PIN was accepted"
    fill("etPin", PIN, clear=6)
    fill("etPin2", PIN, clear=6)
    tap("btnAddNumber")
    texts = [n.get("text") or "" for n in nodes()]
    assert any("+12025550123" in t for t in texts), f"country code not added: {texts}"
    tap("btnSave")
    time.sleep(2)
    first = find("tvStepTitle")[0].get("text")
    adb_png("1b-wizard")
    tap("btnStep")
    time.sleep(2)
    allow = [n for n in nodes() if (n.get("resource-id") or "").endswith("permission_allow_button")]
    assert allow, "no system permission dialog"
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", allow[0].get("bounds")))
    shell(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
    wait("wizard moved on", lambda: find("tvStepTitle")[0].get("text") != first)
    tap("btnSkip")
    home()


def commands():
    step("ordinary messages and wrong PINs do nothing")
    for text in ("Hello, how are you?", f"{PIN} is your verification code", "111111 alarm"):
        sms(STRANGER, text)
    time.sleep(6)
    assert not siren(), "siren started by a wrong message"

    step("siren by SMS")
    sms(OWNER, f"{PIN} alarm")
    wait("siren on", siren)
    adb_png("3-siren")
    sms(OWNER, f"{PIN} stop")
    wait("siren off", lambda: not siren())
    wait("siren screen closed", lambda: not siren_screen())

    step("siren while the screen is off")
    shell("input keyevent SLEEP")
    time.sleep(3)
    assert asleep(), "the screen came back on"
    sms(OWNER, f"{PIN} alarm")
    wait("siren screen shown over the lock screen", lambda: siren_screen() and not asleep())
    sms(OWNER, f"{PIN} stop")
    wait("siren off", lambda: not siren())
    wait("siren screen closed", lambda: not siren_screen())
    shell("input keyevent WAKEUP; wm dismiss-keyguard")

    step("photo and location while the app is in the background")
    home()
    adb("emu", "geo", "fix", "28.9784", "41.0082")
    sms(OWNER, f"{PIN} photo")
    sms(OWNER, f"{PIN} locate")
    time.sleep(35)
    text = history()
    print(text)
    assert "Photo taken" in text, "no photo in the history"
    assert "maps.google.com" in text, "no position in the history"

    step("low battery is reported by SMS, the charger alarm no longer after switching it off")
    shell("dumpsys battery unplug; dumpsys battery set level 50")
    time.sleep(2)
    shell("dumpsys battery set level 5")
    wait("low battery SMS", lambda: "battery is low" in sent())
    shell("dumpsys battery reset")
    open_app()
    tap("btnAlerts")
    time.sleep(1)
    adb_png("4-notification-settings")
    box = tap_described("SMS: Charger alarm")
    assert box.get("checked") == "true", "charger alarm was not reported by default"
    box = tap_described("SMS: Phone was restarted")
    assert box.get("checked") == "false", "restarts are reported by default"
    tap_described("SMS: Phone was restarted")
    shell("input keyevent BACK")

    step("charger alarm")
    open_app()
    tap("swCharger")
    home()
    shell("dumpsys battery unplug")
    wait("siren after unplugging", siren)
    sms(OWNER, f"{PIN} stop")
    wait("siren off", lambda: not siren())
    wait("siren screen closed", lambda: not siren_screen())
    shell("dumpsys battery reset")
    assert "charger was unplugged" in history(), "charger alarm missing in the history"
    assert "charger was unplugged" not in sent(), "SMS sent although it was switched off"

    step("remote lock")
    # Locking right after a siren used to turn the screen back on now and then
    for _ in range(4):
        sms(OWNER, f"{PIN} alarm")
        wait("siren on", siren)
        sms(OWNER, f"{PIN} stop")
        wait("siren off", lambda: not siren())
        sms(OWNER, f"{PIN} lock")
        wait("screen off", asleep)
        time.sleep(3)
        assert asleep(), "the screen came back on after locking"
        shell("input keyevent WAKEUP; wm dismiss-keyguard")
        time.sleep(2)

    step("location is switched back on")
    shell(f"pm grant {PKG} android.permission.WRITE_SECURE_SETTINGS")
    if int(shell("getprop ro.build.version.sdk")) < 28:
        # Android 8 derives the mode from this list, and the shell can only change the list
        shell("settings put secure location_providers_allowed -gps")
        shell("settings put secure location_providers_allowed -network")
        setting, off = "location_providers_allowed", ("", "null")
    else:
        shell("settings put secure location_mode 0")
        setting, off = "location_mode", ("0",)

    def located():
        return shell(f"settings get secure {setting}").strip() not in off
    time.sleep(2)
    assert not located(), "location is still on"
    sms(OWNER, f"{PIN} locate")
    wait("location on", located)

    one_time_codes()
    remote_control()

    step("a trusted sender is blocked after five wrong PINs")
    for _ in range(5):
        sms(OWNER, "111111 info")
        time.sleep(1)
    sms(OWNER, f"{PIN} alarm")
    time.sleep(6)
    assert not siren(), "sender was not blocked"

    assert not crashes(), crashes()
    save_log("logcat")


def one_time_codes():
    step("one-time codes")
    time.sleep(10)  # a banner for the last SMS could cover the button
    open_app()
    tap("btnCodes")
    tap("btnCreateKey")
    key = find("tvKey")[0].get("text").replace(" ", "")
    assert re.fullmatch("[A-Z2-7]{16}", key), "no key shown"
    assert find("swCodesOnly")[0].get("enabled") == "false", "codes can be required before one has worked"
    now = phone_step()
    fill("etCode", code(key, now))
    tap("btnCheckCode")
    box = find("swCodesOnly")[0]
    assert box.get("enabled") == "true", "a correct code was refused"
    tap("swCodesOnly")
    shell("input keyevent BACK")
    home()

    sms(OWNER, f"{PIN} alarm")
    wait("hint that a code is needed", lambda: "only one-time codes" in sent())
    assert not siren(), "the PIN still works by SMS"
    sms(OWNER, f"{code(key, now)} alarm")  # used in the app before
    time.sleep(5)
    assert not siren(), "a used code was accepted"
    sms(OWNER, f"{code(key, now + 1)} alarm")
    wait("siren on with a code", siren)
    sms(OWNER, f"{code(key, now + 2)} stop")
    wait("siren off", lambda: not siren())
    wait("siren screen closed", lambda: not siren_screen())
    sms(OWNER, f"{code(key, now + 1)} alarm")
    time.sleep(5)
    assert not siren(), "a recorded message could be sent again"

    step("codes work although someone has changed the clock")
    shell("settings put global auto_time 0")
    print(shell("su 0 date @$(($(date +%s) + 259200))", check=False))
    assert phone_step() > time.time() // 30 + 8000, "the clock could not be changed"
    sms(OWNER, f"{code(key, int(time.time()) // 30 + 4)} alarm")
    wait("siren on with a wrong clock", siren)
    sms(OWNER, f"{code(key, int(time.time()) // 30 + 5)} stop")
    wait("siren off", lambda: not siren())
    wait("siren screen closed", lambda: not siren_screen())
    shell("su 0 date @$(($(date +%s) - 259200))", check=False)
    shell("settings put global auto_time 1")
    time.sleep(10)

    open_app()
    tap("btnCodes")
    tap("btnDeleteKey")
    press("android:id/button1")
    assert find("btnCreateKey"), "key not deleted"
    shell("input keyevent BACK")


def press(resource):
    for n in nodes():
        if n.get("resource-id") == resource:
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
            shell(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
            time.sleep(1)
            return
    raise AssertionError(f"not on the screen: {resource}")


def remote_control():
    step("remote control opens a finished SMS")
    open_app()
    tap("btnRemote")
    fill("etRemoteNumber", "2025550123")
    fill("etRemoteKey", "GEZDGNBVGY3TQOJQ")
    tap("btnRemoteSave")
    adb_png("5-remote")
    tap("cmdLocate")
    wait("messaging app opened", lambda: PKG not in focus())
    time.sleep(4)
    adb_png("6-message")
    now, texts = phone_step(), "\n".join(n.get("text") or "" for n in nodes())
    print(texts)
    codes = [code("GEZDGNBVGY3TQOJQ", now + i) for i in range(-4, 2)]
    # The messaging app of an emulator may show its own welcome screen first
    if "locate" in texts:
        assert any(f"{c} locate" in texts for c in codes), "wrong code in the message"
    home()


def focus():
    dump = shell("dumpsys activity activities", check=False)
    m = re.search(r"(?:mResumedActivity|topResumedActivity|ResumedActivity)[:=]\s*(\S.*)", dump)
    return m.group(1) if m else PKG


def reboot_and_wipe(api):
    step("reboot")
    adb("reboot")
    time.sleep(15)
    adb("wait-for-device", timeout=240)
    wait("boot", lambda: shell("getprop sys.boot_completed", check=False).strip() == "1", 240)
    wait("guard service runs again", guard, 120)
    shell("input keyevent WAKEUP; wm dismiss-keyguard", check=False)
    time.sleep(30)
    text = history()
    print(text)
    assert "restarted" in text, "reboot was not recorded"
    assert "restarted" not in sent(), "a restart cost an SMS"
    assert not crashes(), crashes()
    save_log("logcat")

    step(f"remote wipe on API {api}")
    log = open(f"{OUT}/wipe.txt", "w")
    p = subprocess.Popen(["adb", "logcat", "-T", "1"], stdout=log, stderr=log)
    sms(OWNER, f"{PIN} wipe")
    time.sleep(20)
    p.kill()
    log.close()
    text = open(f"{OUT}/wipe.txt", errors="replace").read()
    for line in text.splitlines():
        if re.search(r"PhoneGuard|wipe|MasterClear|RecoverySystem", line, re.I):
            print(line)
    assert "Wipe failed" not in text, "Android refused the wipe"
    # Emulators have no working recovery, so the request arriving there is as far as this can be tested
    assert "--wipe_data" in text or "rebootWipeUserData" in text, "no sign of a wipe"


def adb_png(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f, timeout=60)


def save_log(name):
    with open(f"{OUT}/{name}.txt", "w") as f:
        f.write(adb("logcat", "-d", check=False))


try:
    main()
except Exception as e:  # keep evidence for every kind of failure
    print(f"::error::{type(e).__name__}: {str(e)[:500]}")
    try:
        adb_png("failure")
        save_log("failure-logcat")
        print("\n".join(str(n.get("text")) for n in nodes() if n.get("text")))
        print(crashes()[:4000])
    except Exception as e2:
        print(f"no evidence: {e2}")
    sys.exit(1)
