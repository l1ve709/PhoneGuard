<div align="center">

# 🛡 Koruma Kam (PhoneGuard)

**English** | [Türkçe](../README.md) — Türkçe belgelendirme aşağıdadır.

</div>

---

Samsung A56 (Android 14/15, One UI) başta olmak üzere tüm Android 8.0+ cihazlar için tasarlanmış, **çalınma ve kayıp önleme** uygulaması. Uygulama Google Play dışı (sideload) kullanım içindir.

## 🌍 Diller / Languages

Varsayılan dil **İngilizce**dir; uygulama telefonun sistem diline göre otomatik yerelleşir:

🇬🇧 English (default) · 🇹🇷 Türkçe · 🇩🇪 Deutsch · 🇪🇸 Español · 🇫🇷 Français · 🇸🇦 العربية

SMS komutları **her dilde çalışır**: hem İngilizce (`locate`, `alarm`, `stop`, `lock`, `wipe`, `photo`, `info`, `hide`, `show`, `ring`) hem Türkçe (`konum`, `alarm`, `durdur`, `kilit`, `sil`, `foto`, `bilgi`, `gizle`, `ac`, `ses`) anahtar kelimeleri kabul edilir — böylece telefonun dili ne olursa olsun komutlar bozulmaz.

## ✨ Özellikler

| Özellik | Açıklama |
|---|---|
| 📍 Uzaktan konum | SMS ile harita bağlantısı; `takip` ile düzenli konum |
| 🔔 SIM değişikliği | Yeni SIM takılınca konumla birlikte uyarı |
| 🚨 Siren | Alarm kanalından çalar, sessiz modda da duyulur |
| 📸 Hırsız fotoğrafı | Uygulamada veya ekran kilidinde 3 yanlış denemede ön kamera fotoğrafı |
| 🔌 Başıboş bırakma modu | Şarj kablosu çekilince veya telefon hareket edince siren ve uyarı |
| 🔋 Pil, kapanma ve yeniden başlatma uyarıları | Son veya güncel konumla |
| 🎚️ Bildirim ayarları | Her olay için SMS, bot, ikisi veya hiçbiri seçilebilir. Kapanma ve yeniden başlatma SMS'i varsayılan olarak kapalıdır |
| 🔒 Uzaktan kilit ve silme | Cihaz yöneticisi yetkisiyle |
| 🗂 Olay geçmişi | Telefonda 30 gün şifreli saklanır, CSV olarak aktarılır |
| 💬 Discord ve Telegram (isteğe bağlı) | Kendi botunuzla uyarı ve fotoğraf alın, komut gönderin |
| 👥 Güvenilir numaralar | En fazla üç numara, ülke kodu otomatik eklenir |

## 📲 Kurulum

1. [Releases](https://github.com/l1ve709/PhoneGuard/releases) sayfasından son APK'yı indirip açın
2. "Bilinmeyen uygulamaları yükle" iznini verin
3. **PIN** (6–12 hane) ve en az bir **güvenilir numara** kaydedin
4. Kurulum sihirbazı izinleri tek tek açıklayarak ister. ❌ işaretli satırlardan daha sonra devam edebilirsiniz
5. **Deneme uyarısı gönder** ve **Deneme fotoğrafı çek** ile kontrol edin
6. Samsung'da uygulamayı *Asla uykuya geçmeyen uygulamalar* listesine ekleyin

Android 13+ bir ayarın *kısıtlı* olduğunu söylerse PhoneGuard'ın sistemdeki *Uygulama bilgileri* sayfasında ⋮ → *Kısıtlanmış ayarlara izin ver*'i seçin.

**Google Play Protect kurulumu engellerse:** PhoneGuard, SMS komutları için SMS alma izni ister ve Google bu izni riskli sayar. Bu durumda telefonda *USB hata ayıklama*'yı açıp bilgisayardan `adb install PhoneGuard-vX.Y.Z.apk` ile kurabilirsiniz. Ardından USB hata ayıklamayı kapatın. Yalnızca bu deponun Releases sayfasındaki APK'yı kullanın.

## 💬 Discord ve Telegram

Uygulamadaki *Bağlantılar* ekranından kendi botunuzu bağlayın. Bota özel mesajla PIN'siz komut yazabilirsiniz (`konum`, `foto`, `alarm`). `durdur`, `gizle` ve `sil` için başına PIN yazmanız gerekir. Telefon uykudayken komutun ulaşması on dakika veya daha uzun sürebilir. Yalnızca PhoneGuard için yeni bir bot oluşturun.

## 📱 SMS Komutları

Tüm komutlar PIN ile başlar. Örnek: PIN'iniz `482913` ise (İngilizce ve Türkçe karşılıklar):

```
482913 konum / locate      → 📍 harita bağlantısı
482913 takip 15 / track 15 → 15 dakikada bir konum, 12 kez (5–120 dk)
482913 takipdur / untrack  → takibi durdurur
482913 alarm               → 🚨 siren başlatır (sessiz modda bile)
482913 durdur / stop       → sireni ve başıboş bırakma modunu kapatır
482913 kilit / lock        → ekranı kilitler
482913 sil / wipe          → 💣 fabrika ayarlarına döner
482913 foto / photo        → 📸 ön kamera fotoğrafı çeker
482913 bilgi / info        → pil, operatör ve koruma durumu
482913 gizle / hide        → uygulama simgesini gizler
482913 ac / show           → uygulama simgesini geri getirir
482913 ses / ring          → zil sesini açar
```

## 🔨 Derleme

Gereksinim: JDK 17, Android SDK (platform 34, build-tools 34)

```bash
# 1) imzalama anahtarı üret
keytool -genkeypair -v -keystore app/koruma.keystore -alias koruma \
  -keyalg RSA -keysize 2048 -validity 10950 \
  -storepass SIFRENIZ -keypass SIFRENIZ \
  -dname "CN=PhoneGuard"

# 2) imzalama bilgilerini repoya dahil olmayan dosyaya yaz
cat > koruma-signing.properties <<EOF
storeFile=app/koruma.keystore
storePassword=SIFRENIZ
keyAlias=koruma
keyPassword=SIFRENIZ
EOF

# 3) derle
./gradlew assembleRelease
# Çıktı: app/build/outputs/apk/release/app-release.apk
```

> `koruma-signing.properties` ve keystore dosyası `.gitignore` ile hariç tutulur; repoya asla şifre/anahtar commit etmeyin.

## ⚠️ Sınırlar ve Yasal Not

- Yeniden başlatmadan sonra SMS komutları, ekran kilidi ilk kez açılana kadar işlenmez. SIM uyarıları ve açtıysanız yeniden başlatma SMS'i bunu beklemez.
- Android 11+ sürümlerde uzaktan fotoğraf, yeniden başlatmadan sonra PhoneGuard bir kez açılana kadar çalışmaz.
- Android 8'den beri uygulamalar ekran şifresini değiştiremez.
- SMS güvenli bir kanal değildir: komutlar PIN'inizi düz metin olarak taşır. Başka yerde kullanmadığınız bir PIN seçin.
- Bu araç **yalnızca kendi cihazınızı** veya açık rızasıyla sahip olduğunuz cihazları korumak içindir. Sahibinin bilgisi ve rızası dışında bir cihaza kurmak, izlemek veya uzaktan kontrol etmek çoğu ülkede suçtur (KVKK, GDPR, TCK vb.). Geliştirici kötüye kullanımdan sorumlu tutulamaz.

## 📁 Yapı

```
app/src/main/java/com/ediz/koruma/
├── GuardService.java       → sürekli çalışan koruma servisi (SIM, kapanma, şarj, hareket, konum)
├── SmsCommandReceiver.java → SMS komutları ve deneme sınırı
├── CommandParser.java      → SMS metnini komuta çevirir
├── MainActivity.java       → kurulum, durum ve ayarlar
├── EventsActivity.java     → olay geçmişi
├── EventLog.java, Crypto.java → şifreli kayıt
├── Chat.java, Discord.java, Telegram.java → isteğe bağlı bot bağlantıları
├── Commands.java           → SMS ve bot komutlarını yürütür
├── SetupActivity.java      → izin sihirbazı
├── PhotoCapture.java, Siren.java, SimMonitor.java, LocationHelper.java
└── PinHasher.java, AttemptLimiter.java, MotionDetector.java → birim testli çekirdek
```
