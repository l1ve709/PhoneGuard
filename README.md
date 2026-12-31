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

PhoneGuard turns a stolen or lost phone into a trap: it silently reports its location, blasts a siren, photographs the thief and can wipe itself — all triggered by simple SMS commands that you send from any other phone. There is **no server, no account, no internet requirement**: if the SIM card survives, you stay in control.

| | |
|---|---|
| 📍 | **Remote location** — replies with a Google Maps link (GPS + network) |
| 🔔 | **SIM-change alarm** — thief swaps the SIM? Your trusted number gets an instant alert + location |
| 🚨 | **Loud siren** — max volume even in silent mode, screen lights up |
| 📸 | **Intruder selfie** — front-camera photo after 3 wrong PIN attempts (app *or* SMS) |
| 🔒 | **Remote lock** — lock the screen, optionally set a new passcode |
| 💣 | **Remote wipe** — factory reset via Device Admin |
| 🕵️ | **Hidden mode** — app vanishes from the launcher; only an SMS brings it back |
| ♻️ | **Boot persistence** — protection survives reboots |
| 🔋 | **Samsung-proof** — battery-optimization exemption request (tested on One UI 6/7) |

## ⌨️ SMS Commands

Prefix every command with your PIN. If your PIN is `482913`:

```
482913 locate        → 📍 map link with live position
482913 alarm         → 🚨 start the siren (works in silent mode)
482913 stop          → silence the siren
482913 lock 9999     → lock screen + set new passcode 9999
482913 wipe          → 💣 factory reset
482913 photo         → 📸 secret front-camera selfie
482913 info          → battery, carrier, line, admin status report
482913 hide          → hide the app icon
482913 show          → restore the app icon
482913 ring          → reset ringer to normal
```

> Turkish keywords also work in every language build: `konum`, `alarm`, `durdur`, `kilit`, `sil`, `foto`, `bilgi`, `gizle`, `ac`, `ses` — so commands never break, no matter what language the phone uses.

## 📲 Installation

1. Grab the latest APK from [**Releases**](https://github.com/l1ve709/PhoneGuard/releases)
2. Open it and allow *"install unknown apps"*
3. Complete the 4-step setup inside the app:
   - Set a **PIN** (min. 6 digits) + a **trusted number** (a second phone you own)
   - Enable **Device Admin** (required for remote lock/wipe)
   - Grant **permissions** (SMS · Location · Phone · Notifications)
   - Exclude from **battery optimization**
4. On Samsung/One UI: also remove the app from the *sleeping apps* list

### Requirements
- Android **8.0+** (targeting Android 14)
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

Tags starting with `v` build a signed APK via GitHub Actions, test that it installs and starts on Android 8, 12 and 14 emulators, and attach it to the release.

## ❓ FAQ

<details>
<summary><b>Does it work without internet / mobile data?</b></summary>
Yes. Everything runs over SMS and GPS. No data connection is ever needed.
</details>

<details>
<summary><b>Thieves force-reboot the phone with the side buttons — can that be blocked?</b></summary>
Honestly: <b>no app can block the hardware key-combo reboot</b>. It is handled below Android (kernel / power-controller level) by design, so it works even when the OS is frozen. PhoneGuard instead makes the reset <i>pointless</i>:

- 🔄 <b>Reboot alert</b> — the moment the phone boots again, your trusted number receives "phone rebooted" + a fresh GPS location (toggle in the app)
- ⚠️ <b>Shutdown alert</b> — a normal (menu) power-off also triggers a last-location SMS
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
When PhoneGuard runs as Device Owner, it automatically applies the safe-boot restriction in <code>onEnabled</code>. Note: device owner provisioning is easiest on a freshly reset device without accounts.
</details>

<details>
<summary><b>What if the thief turns the phone off?</b></summary>
Commands are processed when the phone next boots and unlocks. The SIM-change alert fires as soon as the new SIM registers.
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
