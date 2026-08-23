# 🚀 PhoneGuard Launch Kit

Ready-to-paste posts for spreading the project. Post in this order for maximum effect. Tip: engage replies for the first 2-3 hours — early activity drives algorithms.

## 1) Reddit

### r/androidapps / r/opensource / r/privacy (title)
```
I built an open-source anti-theft app for Android that works over plain SMS — no cloud, no account, no subscription
```
Body:
```
After my friend's phone got stolen (and Find My Device was useless because the thief immediately pulled the SIM/offline), I built PhoneGuard.

How it works: you set a PIN and a trusted number. Then any phone can SMS commands to your phone:

• "PIN locate" → replies with a Google Maps link
• SIM swapped? Your trusted number instantly gets the new carrier/number + location
• "PIN alarm" → max-volume siren even on silent
• 3 wrong PIN attempts → secret front-camera photo of whoever is holding it
• "PIN lock", "PIN wipe", "PIN hide" (app vanishes from launcher)

Everything is SMS + GPS based, so it works with zero mobile data, zero accounts, and survives reboots. UI auto-translates: EN/TR/DE/ES/FR/AR.

MIT licensed, ~4 MB APK, targets Android 14 (works 8.0+).

Repo: https://github.com/l1ve709/PhoneGuard
Direct APK: https://github.com/l1ve709/PhoneGuard/releases

Roast my code, suggest features, or just tell me what command you'd add. Translations are super welcome (~60 strings).
```

### r/cybersecurity (title)
```
Open-source anti-theft for Android: offline-first, SMS-commanded, MIT licensed — feedback welcome
```

## 2) Hacker News (Show HN)
```
Show HN: PhoneGuard – open-source Android anti-theft via plain SMS (no cloud/account)
https://github.com/l1ve709/PhoneGuard
```
First comment template:
```
Hi HN! Most anti-theft tools depend on Google's servers or a vendor account, and die when the thief goes offline or swaps the SIM. PhoneGuard takes the dumbest reliable channel — SMS — and makes it the command bus: locate, siren, lock, wipe, hidden mode, and a front-camera selfie after 3 wrong PIN attempts. SIM-change detection alerts your second number automatically.

Stack: single-module Java Android app, zero cloud components, Device Admin for lock/wipe, ~60 string resources so translations are trivial (6 languages already).

Known trade-offs I'd love feedback on:
1) SMS is not encrypted — the PIN protects commands, but is there a better offline-friendly scheme?
2) Device Admin vs Device Owner provisioning — I stayed with admin for easy sideloading.
3) Camera capture is unreliable while the screen is locked on some OEMs.

Repo: https://github.com/l1ve709/PhoneGuard — MIT, roast away.
```

## 3) X / Twitter thread

**Tweet 1:**
```
🛡️ My phone got stolen → I built the antidote.

PhoneGuard: open-source Android anti-theft that runs on PLAIN SMS.

No cloud. No account. No subscription.

github.com/l1ve709/PhoneGuard 🧵
```
**Tweet 2:** `Thief swaps the SIM? Your second phone instantly gets: new carrier + number + GPS pin on a map.` + mockup-sms.png
**Tweet 3:** `3 wrong PIN attempts → silent front-camera photo of the thief. Saved to gallery + you get pinged.` + mockup-alarm.png
**Tweet 4:** `Locate • Siren • Lock • Wipe • Hide app — all from any $10 dumbphone over SMS. Works offline. 6 languages. MIT.` 
**Tweet 5:** `Star ⭐ if you know someone whose phone got stolen. PRs welcome (translations = 60 strings). github.com/l1ve709/PhoneGuard`

## 4) XDA Developers forum
Title: `[APP][8.0+] PhoneGuard — open-source SMS anti-theft (locate/siren/wipe/thief selfie)`
Post: Reddit body above + screenshots + "built by an XDA-style tinkerer, source or it didn't happen — it happened."

## 5) Turkish communities (DonanımHaber / TeknolojiHaber / r/KGBTR-offtopic tech threads)
```
Telefon çalınma koruması için açık kaynak uygulama yaptım — Koruma Kam / PhoneGuard

SIM değiştirilirse anında haber veriyor, SMS ile uzaktan konum/alarm/kilit/silme/fotoğraf. Google hesabı yok, sunucu yok, tamamen SMS+GPS. Ücretsiz & MIT lisanslı.

GitHub: https://github.com/l1ve709/PhoneGuard
APK: releases sekmesinde. Yıldız verirseniz çok yardımcı olur ⭐ Çeviri PR'larına açığım.
```

## 6) Product Hunt (later, after 30-50 stars)
Tagline: `Anti-theft for Android that works without internet`
Description focuses on the SMS-first angle + open-source trust.

## Star hygiene checklist (do once)
- [x] English README with badges & visuals
- [x] LICENSE (MIT), SECURITY.md, CONTRIBUTING.md
- [x] Topics & description set
- [ ] Upload `docs/img/banner.png` as Social preview: Settings → General → Social preview
- [ ] Pin the repo on your profile
- [ ] Add real device screenshots to docs/img/ later (huge conversion boost)
