# Security Policy

## Supported versions

| Version | Supported |
|---------|-----------|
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
- Trusted numbers and settings are kept in the app's private storage.
- Five wrong PINs by SMS block a sender for 15 minutes. Three wrong PINs in the app pause input for a minute.
- Discord and Telegram commands are accepted only from the configured user ID. Anyone who can use that account can locate the phone or start the siren; stopping the siren, hiding the app and wiping also need the PIN.
- SMS commands carry the PIN in plain text, and sender numbers can be forged. There is no protection against someone who can read a command SMS and send it again.

## Responsible use

PhoneGuard is defensive software for protecting devices **you own** or are explicitly authorized to monitor. We consider the following out of scope and will not provide support for:

- Installing PhoneGuard on another person's device without their informed consent
- Using the hidden mode or photo capture to stalk, harass or surveil anyone
- Any use that violates applicable law (TCK, GDPR, CFAA, etc.)

Maintainers may refuse help with deployments that appear non-consensual.
