# Security Policy

## Supported versions

| Version | Supported |
|---------|-----------|
| 4.0.x   | ✅        |
| 3.0.x   | ✅        |
| 2.1.x   | ✅        |
| 2.0.x   | ✅        |
| 1.2.1   | ✅        |
| < 1.2.1 | ❌ (cannot be installed) |

## Reporting a vulnerability

**Please do not open a public issue for security vulnerabilities.**

Open a private [security advisory](https://github.com/l1ve709/PhoneGuard/security/advisories/new) or contact the maintainer directly. You will get a response within 72 hours. Credit is given in the release notes if desired.

## How data is protected

- The PIN is stored only as a salted PBKDF2 hash.
- Incidents, photos and the bot tokens are encrypted with AES-256-GCM; the key is kept in the Android Keystore. Reports made after a reboot, before the first unlock, are kept unencrypted in the app's private storage until the key becomes available.
- Keys for one-time codes are encrypted in the same way.
- Trusted numbers and settings are kept in the app's private storage.
- Five wrong PINs or codes by SMS block a sender for 15 minutes, twenty for a day. Every third wrong PIN in the app pauses input, from one minute up to 15; changing the clock or restarting does not shorten this.
- Discord and Telegram commands are accepted only from the configured user ID. Anyone who can use that account can locate the phone or start the siren; stopping the siren, hiding the app and wiping also need the PIN.
- SMS is not encrypted, and sender numbers can be forged. Someone who reads a command with your PIN can send commands too.
- **Commands also appear in the lost phone's own messages**, often even as a notification on its lock screen. A command with your PIN can therefore show the PIN to the person holding the phone. A one-time code is already used by then.
- One-time codes (TOTP, RFC 6238) prevent that once *Accept only one-time codes by SMS* is on: each code works once, for about five minutes. Someone who can stop an SMS before it arrives could still use its code themselves within that time.
- About 20 codes are valid at any moment. Wrong codes and PINs from numbers that are not trusted are therefore limited to 60 a day in total.
- Anyone who can open *Control another phone* on your second phone can send commands if a key is saved there. If you set a PhoneGuard PIN on that phone, it protects this screen.

## Known limits

- Someone who can unlock the phone can switch off device admin and uninstall or force-stop PhoneGuard. You get an alert when they try to switch off device admin. Use a strong screen lock.
- With root access or a forensic tool, the stored hash of a short PIN can be guessed.
- Someone who forges your trusted number can block it for commands by sending wrong PINs. Commands from another phone still work, unless you allow only trusted numbers.

## How releases are built

GitHub Actions builds the APK without access to the signing key and signs it in a separate job. All actions are pinned to a commit, and Gradle is checked against its official checksum.

## Responsible use

PhoneGuard is defensive software for protecting devices **you own** or are explicitly authorized to monitor. We consider the following out of scope and will not provide support for:

- Installing PhoneGuard on another person's device without their informed consent
- Using the hidden mode or photo capture to stalk, harass or surveil anyone
- Any use that violates applicable law (TCK, GDPR, CFAA, etc.)

Maintainers may refuse help with deployments that appear non-consensual.
