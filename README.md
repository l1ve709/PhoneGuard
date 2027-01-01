<div align="center">

# 🛡️ PhoneGuard

**Open-source anti-theft protection for Android — your phone guards itself.**

[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/l1ve709/PhoneGuard)](https://github.com/l1ve709/PhoneGuard/releases)
[![Platform](https://img.shields.io/badge/platform-Android%208%2B-blue)](#-requirements)
[![Stars](https://img.shields.io/github/stars/l1ve709/PhoneGuard?style=flat)](https://github.com/l1ve709/PhoneGuard/stargazers)
[![Language](https://img.shields.io/badge/UI-EN%20%7C%20TR%20%7C%20DE%20%7C%20ES%20%7C%20FR%20%7C%20AR-orange)](#-languages)

*No cloud account. No subscription. No server — everything works over plain SMS.*

**English** | [Türkçe](docs/README.tr.md)

<img src="docs/img/banner.png" alt="PhoneGuard banner" width="100%"/>

<a href="docs/img/mockup-setup.png"><img src="docs/img/mockup-setup.png" width="250" align="left"/></a>
<a href="docs/img/mockup-alarm.png"><img src="docs/img/mockup-alarm.png" width="250" alt="siren screen"/></a>
<a href="docs/img/mockup-sms.png"><img src="docs/img/mockup-sms.png" width="250" alt="remote SMS commands"/></a>

</div>

---

## 📖 What is PhoneGuard?

PhoneGuard helps you find and protect a lost or stolen phone. You control it with SMS commands from any other phone, and it alerts you by itself when something suspicious happens. There is **no PhoneGuard server and no account**. Everything except the optional Discord and Telegram connections works without internet.

| | |
|---|---|
| 📍 | **Remote location** — replies with a map link, once or repeatedly (`track`) |
| 🔔 | **SIM-change alert** — a new SIM card triggers an alert with the location |
| 🚨 | **Siren** — plays on the alarm channel, even in silent mode |
| 📸 | **Intruder photo** — front-camera photo after 3 wrong PINs in the app *or on the lock screen* |
| 🔌 | **Unattended mode** — siren and alert when the charger is unplugged or the phone is moved |
| 🔋 | **Low battery, shutdown and reboot alerts** — with the last or current location |
| 🎚️ | **Notification settings** — choose for every event whether it is sent by SMS, to your bot, both or not at all |
| 🔒 | **Remote lock and wipe** — through Device Admin |
| 🗂 | **Incident history** — encrypted on the phone for 30 days, CSV export |
| 💬 | **Discord and Telegram (optional)** — alerts, photos *and commands* through your own bot; alerts are resent when the connection returns |
| 👥 | **Up to three trusted numbers** — the country code is added automatically |

## ⌨️ SMS Commands

Prefix every command with your PIN. If your PIN is `482913`:

```
482913 locate        → 📍 map link with the position
482913 track 15      → position every 15 minutes, 12 times (5–120 min)
482913 untrack       → stop tracking
482913 alarm         → 🚨 start the siren (works in silent mode)
482913 stop          → stop the siren and unattended mode
482913 lock          → lock the screen
482913 wipe          → 💣 factory reset
482913 photo         → 📸 front-camera photo
482913 info          → battery, carrier and protection status
482913 hide          → hide the app icon
482913 show          → restore the app icon
482913 ring          → turn the ringer up
```

> Turkish keywords also work in every language build: `konum`, `takip`, `takipdur`, `alarm`, `durdur`, `kilit`, `sil`, `foto`, `bilgi`, `gizle`, `ac`, `ses` — so commands never break, no matter what language the phone uses.

## 💬 Discord and Telegram

Both are optional and use **your own bot**; there is no PhoneGuard server in between. Set them up under *Connections* in the app, which explains every step.

- Write commands to the bot in a direct message, without a PIN: `locate`, `track 15`, `alarm`, `photo`, …
- `stop`, `hide` and `wipe` need the PIN in front (`482913 stop`), because someone holding your phone may also have your chat open.
- Only messages from the user ID you entered are accepted.
- The phone asks for new commands every 30 seconds while it is awake. While it sleeps this can take ten minutes or longer, so use SMS when it is urgent.
- Create a **new bot only for PhoneGuard**. Its token is stored encrypted on the phone, but a phone can be stolen; you can revoke the token at any time.

## 📲 Installation

1. Grab the latest APK from [**Releases**](https://github.com/l1ve709/PhoneGuard/releases)
2. Open it and allow *"install unknown apps"*
3. Open PhoneGuard and save a **PIN** (6–12 digits) and at least one **trusted number**
4. The set-up assistant explains and asks for one permission at a time. You can continue later with any line marked ❌
5. Use **Send a test alert** and **Take a test photo** to check that everything works
6. On Samsung/One UI: also add the app to *Never sleeping apps* (Settings → Battery → Background usage limits)

If Android calls a setting *restricted* (Android 13+), open the system's *App info* page for PhoneGuard, tap ⋮ and choose *Allow restricted settings*.

### If Google Play Protect blocks the installation

Play Protect may refuse with *"This app can request access to sensitive data"*. Google [treats apps as high-risk](https://developers.google.com/android/play-protect/warning-dev-guidance) when they are installed from a browser, messenger or file manager and use permissions such as receiving SMS. PhoneGuard needs that permission for its SMS commands. Installing from a computer has worked in this case:

1. Turn on *USB debugging* in the developer options and connect the phone
2. Run `adb install PhoneGuard-vX.Y.Z.apk` ([Platform Tools](https://developer.android.com/tools/releases/platform-tools))
3. Turn USB debugging off again

Only do this with an APK from this repository's Releases page, and compare it with `SHA256SUMS.txt`.

> **Updating from 1.2.1:** your PIN and trusted number are kept. Open the app once afterwards and complete any line marked ❌.

### Requirements
- Android **8.0+** (tested automatically on Android 8, 12 and 14)
- A second phone as the trusted number (any dumbphone works!)

## 🌍 Languages

The UI follows the device system language automatically:

🇬🇧 English *(default)* · 🇹🇷 Türkçe · 🇩🇪 Deutsch · 🇪🇸 Español · 🇫🇷 Français · 🇸🇦 العربية

Missing your language? [Open a PR](CONTRIBUTING.md) adding `values-xx/strings.xml` — it's ~60 strings.

## 🏗️ Building from Source

```bash
# 1) create your signing key
keytool -genkeypair -v -keystore app/koruma.keystore -alias koruma \
  -keyalg RSA -keysize 2048 -validity 10950 \
  -storepass YOURPASS -keypass YOURPASS -dname "CN=PhoneGuard"

# 2) signing config lives OUTSIDE the repo
cat > koruma-signing.properties <<EOF
storeFile=app/koruma.keystore
storePassword=YOURPASS
keyAlias=koruma
keyPassword=YOURPASS
EOF

# 3) build
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

Tags starting with `v` build a signed APK via GitHub Actions, run an end-to-end test on Android 8, 12 and 14 emulators, and attach it to the release.

## ⚠️ What Android does not allow

- **Photos after a reboot:** on Android 11+ the camera stays unavailable in the background until PhoneGuard has been opened once. `info` tells you whether remote photos are ready.
- **SMS commands after a reboot:** Android delivers SMS to apps only after the first screen unlock. SIM alerts, and reboot alerts by SMS if turned on, do not have to wait for that.
- **Changing the screen passcode:** no longer possible for apps since Android 8.
- **SMS is not a secure channel:** commands contain your PIN in plain text. Turn on *Accept commands only from trusted numbers*, and choose a PIN that you use nowhere else.

## ❓ FAQ

<details>
<summary><b>Does it work without internet / mobile data?</b></summary>
Yes. Commands and alerts run over SMS and GPS. Only the optional Discord and Telegram connections need a data connection.
</details>

<details>
<summary><b>Thieves force-reboot the phone with the side buttons — can that be blocked?</b></summary>
Honestly: <b>no app can block the hardware key-combo reboot</b>. It is handled below Android (kernel / power-controller level) by design, so it works even when the OS is frozen. PhoneGuard instead makes the reset <i>pointless</i>:

- 🔄 <b>Reboot alert</b> — the moment the phone boots again, PhoneGuard reports it with a fresh GPS location. By SMS this is off by default; turn it on under <i>Notification settings</i>
- ⚠️ <b>Shutdown alert</b> — a normal (menu) power-off triggers a last-location SMS, if the phone still manages to send it
- 🛡 <b>Instant re-arm</b> — after every boot the SIM check and all receivers are active again automatically
- 🚫 <b>Safe Mode block</b> — see the Device Owner section below: thieves commonly reboot into Safe Mode to disable security apps; as Device Owner, PhoneGuard disables Safe Mode entirely at OS level
</details>

<details>
<summary><b>Advanced: Device Owner mode (blocks Safe Mode)</b></summary>
Plain Device Admin cannot restrict Safe Mode; Android only allows <i>Device Owner</i> to set <code>DISALLOW_SAFE_BOOT</code>. If you accept a one-time ADB setup:

```bash
# uninstall any existing copy first, then install the APK and run:
adb shell dpm set-device-owner com.ediz.koruma/.AdminReceiver
# then open PhoneGuard once and enable Device Admin
```
When PhoneGuard runs as Device Owner, it applies the safe-boot restriction automatically. Note: device owner provisioning is easiest on a freshly reset device without accounts.
</details>

<details>
<summary><b>What if the thief turns the phone off?</b></summary>
Commands are processed once the phone has been started and unlocked. SIM-change alerts, and reboot alerts if you turned them on, are sent before that.
</details>

<details>
<summary><b>Can I track my own family's phones?</b></summary>
Technically yes, but installing surveillance software on devices you don't own — or without the owner's informed consent — is illegal in most jurisdictions. This tool is for protecting <i>your own</i> hardware.
</details>

<details>
<summary><b>Why isn't it on Google Play?</b></summary>
Google Play policies restrict default-SMS-handler and background-location apps of this type. Sideloading keeps it permission-complete and free.
</details>

<details>
<summary><b>Is the APK reproducible?</b></summary>
Releases are built by GitHub Actions from this exact source. You can always build it yourself.
</details>

## 🤝 Contributing

Translations, bug fixes and features are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md). Security issues → [SECURITY.md](SECURITY.md).

## ⚠️ Legal Disclaimer

This software is intended **solely for protecting devices you own or have explicit permission to monitor**. Installing it on another person's device without their knowledge and consent may violate criminal law (e.g., TCK, GDPR, computer fraud & abuse statutes). The authors assume no liability for misuse.

## 📜 License

[MIT](LICENSE) © 2026 — free to use, modify and share.
