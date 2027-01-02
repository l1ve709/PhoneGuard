<div align="center">

<img src="docs/img/en/banner.png" alt="PhoneGuard. Your phone guards itself. Free, open-source anti-theft for Android that works over plain SMS." width="100%">

<br>

[![Release](https://img.shields.io/github/v/release/l1ve709/PhoneGuard?color=0b5d41)](https://github.com/l1ve709/PhoneGuard/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/l1ve709/PhoneGuard/release.yml?branch=main&label=tests)](https://github.com/l1ve709/PhoneGuard/actions/workflows/release.yml)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-0b5d41)](#requirements)
[![License: MIT](https://img.shields.io/github/license/l1ve709/PhoneGuard?color=0b5d41)](LICENSE)

**English** · [Türkçe](docs/README.tr.md)

### [Download the latest APK](https://github.com/l1ve709/PhoneGuard/releases/latest)

[Installation](#installation) · [Commands](#commands) · [One-time codes](#one-time-codes) · [Discord and Telegram](#discord-and-telegram) · [Limits](#what-android-does-not-allow) · [FAQ](#faq)

</div>

---

PhoneGuard helps you find and protect a lost or stolen phone. Text it from any other phone, even one without internet, and it replies with its location, sounds a siren, takes a photo, locks itself or erases its data. If something suspicious happens, it contacts you first.

- **No account, no server, no subscription.** Your phones talk to each other directly.
- **Works without internet.** Only the optional Discord and Telegram connections need it.
- **Intercepted messages are useless.** With [one-time codes](#one-time-codes), a command that someone else has read cannot be sent again.
- **Open source, with no ads or trackers.** Photos and history are encrypted on your phone.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/img/en/sms.png" alt="Text messages with the commands locate, alarm, lock and photo, and the replies"><br><b>Control it by SMS</b><br><sub>Example conversation</sub></td>
    <td align="center" width="33%"><img src="docs/img/en/siren.png" alt="Red full-screen siren that asks for the PIN"><br><b>Siren</b><br><sub>Stop it with your PIN</sub></td>
    <td align="center" width="33%"><img src="docs/img/en/main.png" alt="Main screen with every protection item ticked"><br><b>Status at a glance</b><br><sub>Tap a line to fix it</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/img/en/wizard.png" alt="Set-up step that explains the SMS permission"><br><b>Guided set-up</b><br><sub>Every permission explained</sub></td>
    <td align="center"><img src="docs/img/en/notifications.png" alt="Notification settings with an SMS checkbox for each event"><br><b>You choose the alerts</b><br><sub>Separately for each event</sub></td>
    <td align="center"><img src="docs/img/en/main-dark.png" alt="Main screen in dark mode"><br><b>Dark mode</b><br><sub>Follows your phone</sub></td>
  </tr>
  <tr>
    <td></td>
    <td align="center"><img src="docs/img/en/remote.png" alt="Buttons for locate, siren, lock, photo and other commands to another phone"><br><b>Remote control</b><br><sub>Buttons instead of commands</sub></td>
    <td></td>
  </tr>
</table>

## Features

| On your command | By itself |
|---|---|
| 📍 **Location** as a map link, once or at regular intervals | 🔔 **New SIM card:** alert with the location |
| 🚨 **Siren**, even in silent mode | 📸 **Intruder photo** after 3 failed unlocks or wrong PINs |
| 📸 **Photo** with the front camera | 🔌 **Unattended mode:** siren when the phone is unplugged or moved |
| 🔒 **Lock** the screen | 🔋 **Low battery:** alert with the location |
| 💣 **Wipe** all data | 🛡️ **Tampering:** alert when someone tries to remove its admin rights |

**Also included**

- **Remote control:** buttons on your second phone that prepare the SMS, no set-up or permissions needed there
- **One-time codes** instead of the PIN, as in authenticator apps
- Up to three trusted numbers, with the country code added automatically
- Alerts by SMS, by bot, both or not at all, for each event
- Encrypted history of all incidents and photos for 30 days, with CSV export
- Protection against guessed PINs: weak PINs are refused, and repeated wrong attempts are blocked

## Installation

1. Download the APK from [**Releases**](https://github.com/l1ve709/PhoneGuard/releases/latest) and open it. Allow *Install unknown apps* if Android asks.
2. Choose a **PIN** (6–12 digits) and add at least one **trusted number**.
3. Follow the set-up assistant. You can continue later by tapping any line marked ❌.
4. Tap **Send a test alert** and **Take a test photo** to check that everything works.

> [!TIP]
> **Samsung:** also add PhoneGuard under *Settings → Battery → Background usage limits → Never sleeping apps*. Otherwise One UI may stop it after a while.

**Updating?** Install the new version over the old one. Your settings are kept. [Obtainium](https://obtainium.imranr.dev) can tell you about new versions: add `https://github.com/l1ve709/PhoneGuard` there.

**Coming from 3.0.0 or older?** The package name has changed to `io.github.l1ve709.phoneguard`, so Android treats the next version as a different app. Note your PIN, trusted numbers and bot settings, turn off PhoneGuard's device admin access, uninstall the old app, then install and set up the new one. One-time codes need a new key on both phones. Do not keep both apps: each would answer your commands.

### If Google Play Protect blocks the installation

Play Protect may refuse with *"This app can request access to sensitive data"*. Google [treats apps as high-risk](https://developers.google.com/android/play-protect/warning-dev-guidance) if they can receive SMS and were downloaded with a browser or messenger. PhoneGuard needs that permission for its commands. Installing from a computer has worked in this case:

1. Turn on *USB debugging* in the developer options and connect the phone.
2. Run `adb install PhoneGuard-vX.Y.Z.apk` ([get adb](https://developer.android.com/tools/releases/platform-tools)).
3. Turn USB debugging off again.

Only do this with an APK from this repository, and compare it with `SHA256SUMS.txt` from the same release.

<details>
<summary><b>Android says "Restricted setting"</b></summary>
<br>

On Android 13 and later, open the system's *App info* page for PhoneGuard, tap ⋮ and choose *Allow restricted settings*. Then continue the set-up.
</details>

### Requirements

- Android 8.0 or later. Every release is tested automatically on Android 8, 12 and 14 emulators.
- A SIM card that can send SMS, and a second phone. Any phone that can text will do.

## Commands

Send an SMS with your PIN and a command. With the PIN `482913`:

| SMS | What happens |
|---|---|
| `482913 locate` | Replies with a map link |
| `482913 track 15` | Sends the location every 15 minutes, 12 times (5–120 minutes) |
| `482913 untrack` | Stops tracking |
| `482913 alarm` | Starts the siren, for up to 30 minutes |
| `482913 stop` | Stops the siren and turns off unattended mode |
| `482913 photo` | Takes a front-camera photo |
| `482913 lock` | Locks the screen |
| `482913 ring` | Turns the ringer up |
| `482913 info` | Replies with battery, carrier and protection status |
| `482913 hide` / `show` | Hides or restores the app icon |
| `482913 wipe` | **Erases the phone.** This cannot be undone |

Photos taken by SMS command are kept on the phone. To receive them elsewhere, connect a bot.

<details>
<summary><b>Turkish commands</b></summary>
<br>

They work on every phone, whatever its language: `konum`, `takip`, `takipdur`, `alarm`, `durdur`, `foto`, `kilit`, `ses`, `bilgi`, `gizle`, `ac`, `sil`.
</details>

## One-time codes

An SMS with your PIN can be read by others, and whoever knows the PIN can wipe your phone. With one-time codes, each message contains a 6-digit code that works only once.

1. On the phone you want to protect, open **One-time codes** and create a key.
2. On your second phone, open **Control another phone** and scan it. Any authenticator app works as well: type its code instead of the PIN, for example `739201 locate`.
3. Send a command or check one code. Then you can turn on **Accept only one-time codes by SMS**.

Keep the key on a **second device**. If the codes exist only on the lost phone, they are lost with it. Both phones need the correct time; codes stay valid for about five minutes, and the network's time stamp is used for messages that arrive late.

## Discord and Telegram

Connect your own bot to receive alerts **and photos**, and to send commands in a direct message. Both are optional. The app explains each step under *Connections*.

- Most commands work without the PIN: `locate`, `photo`, `alarm`, …
- `stop`, `hide` and `wipe` still need it (`482913 stop`), in case someone else can open your chat.
- Only the user ID you entered is obeyed.
- Undelivered alerts are sent again when the connection returns.

> [!IMPORTANT]
> Create a **new bot only for PhoneGuard**. Its token is stored on a phone that could be stolen, and you can revoke it at any time.

While the phone sleeps, a bot command can take ten minutes or longer. Use SMS when it is urgent.

## What Android does not allow

It is better to know these limits before you need the app:

- **Commands after a restart** only work once the screen has been unlocked for the first time. SIM alerts do not have to wait for that.
- **Photos after a restart** are unavailable on Android 11 and later until PhoneGuard has been opened once. `info` tells you whether the camera is ready.
- **The screen passcode** cannot be changed by apps.
- **A switched-off phone** cannot be reached by any app.
- **SMS is not encrypted**, and a command with your PIN can be read and repeated. The person holding the lost phone may even see it as a notification. Use [one-time codes](#one-time-codes), or at least a PIN you use nowhere else.
- **Switching location on** is not allowed to ordinary apps. There is [a way with a computer](#can-it-switch-location-back-on).

## Permissions

| Permission | Why |
|---|---|
| SMS | To receive commands and send alerts. Other messages are neither stored nor forwarded |
| Location, at any time | To find the phone while nobody is using it |
| Camera | For intruder photos |
| Phone | To notice a different SIM card. PhoneGuard makes no calls |
| Device admin | To lock and wipe the phone, and to notice failed unlocks |
| Internet | Only for your own Discord or Telegram bot |
| Change secure settings | Optional, only to switch location back on. Android never grants it by itself |

More about how your data is protected: [SECURITY.md](SECURITY.md)

## FAQ

<details>
<summary><b>Can a thief simply restart the phone?</b></summary>
<br>

Yes. No app can block a restart with the hardware buttons. PhoneGuard starts again by itself and checks the SIM card. It can also report restarts and shutdowns. By SMS this is off by default; you can turn it on under *Notification settings*.
</details>

### Can it switch location back on?

Yes, if you allow it once from a computer with [adb](https://developer.android.com/tools/releases/platform-tools):

```bash
adb shell pm grant io.github.l1ve709.phoneguard android.permission.WRITE_SECURE_SETTINGS
```

`locate` and `track` then turn location on if the thief has turned it off. Without this step PhoneGuard tells you that location is off.

<details>
<summary><b>Can I block Safe Mode?</b></summary>
<br>

Yes, if PhoneGuard is the *device owner*. This needs a phone without accounts, ideally a freshly reset one:

```bash
adb shell dpm set-device-owner io.github.l1ve709.phoneguard/.AdminReceiver
```

Then open PhoneGuard once. It blocks Safe Mode automatically.
</details>

<details>
<summary><b>Why is it not on Google Play?</b></summary>
<br>

Google Play restricts apps that use SMS and background location. PhoneGuard needs both.
</details>

<details>
<summary><b>How do I know the APK matches the source code?</b></summary>
<br>

GitHub Actions builds every release from this repository, and the [build logs](https://github.com/l1ve709/PhoneGuard/actions/workflows/release.yml) are public. You can also [build it yourself](#building-from-source).
</details>

<details>
<summary><b>May I install it on someone else's phone?</b></summary>
<br>

Only with the owner's informed consent. Anything else is illegal in many countries.
</details>

## Building from source

You need JDK 17 or later and the Android SDK (platform 34). With JDK 21 the result is identical to the release, apart from the signature.

```bash
# 1. Create a signing key
keytool -genkeypair -v -keystore app/koruma.keystore -alias koruma \
  -keyalg RSA -keysize 2048 -validity 10950 \
  -storepass YOURPASS -keypass YOURPASS -dname "CN=PhoneGuard"

# 2. Tell Gradle about it. Git ignores both files
cat > koruma-signing.properties <<EOF
storeFile=app/koruma.keystore
storePassword=YOURPASS
keyAlias=koruma
keyPassword=YOURPASS
EOF

# 3. Build app/build/outputs/apk/release/app-release.apk
./gradlew assembleRelease
```

## Contributing

Bug reports, translations and pull requests are welcome. Start with [CONTRIBUTING.md](CONTRIBUTING.md), and report security problems as described in [SECURITY.md](SECURITY.md).

The app is available in English, Turkish, German, Spanish, French and Arabic. To add a language, translate [`values/strings.xml`](app/src/main/res/values/strings.xml).

If PhoneGuard is useful to you, a ⭐ helps others find it.

## License and responsible use

[MIT](LICENSE). Use PhoneGuard only on devices that you own or have explicit permission to protect. Installing it on another person's phone without their consent may be a crime. The authors accept no liability for misuse.
