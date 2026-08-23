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
| 🔔 SIM Değişikliği Alarmı | Hırsız SIM kartı değiştirirse güvenilir numaranıza otomatik SMS + GPS konumu gönderilir |
| 📍 Uzaktan Konum Takibi | SMS ile harita linki döner (GPS + şebeke, arka planda çalışır) |
| 🚨 Yüksek Sesli Siren | Telefon sessiz modda olsa bile medya sesi maksimumda çalar, ekran aydınlanır |
| 🔒 Uzaktan Kilitleme | Ekranı kilitler, isterseniz yeni şifre belirler |
| 💣 Fabrika Ayarları | Kişisel verileri uzaktan siler |
| 📸 Hırsız Fotoğrafı | Ön kameradan gizlice fotoğraf çeker, galeriye kaydeder |
| 🕵 Gizli Mod | Uygulama menüden kaybolur, sadece SMS komutuyla geri gelir |
| ⛔ Yanlış PIN Koruması | Uygulamaya veya SMS'e 3 kez yanlış PIN → fotoğraf + uyarı SMS'i |
| 🔄 Otomatik Devamlılık | Cihaz yeniden başlasa da koruma aktif kalır |
| 🔋 Samsung Pil Optimizasyonu | Muafiyet isteği ile agresif kapatmaya karşı korunur |

## 📲 Kurulum

1. `KorumaKam-v1.0.apk` dosyasını telefonunuza kopyalayın ve açın
2. "Bilinmeyen kaynaklara izin ver" deyin
3. Uygulamada sırayla:
   - **PIN** (min 6 hane) ve **güvenilir numara** girip kaydedin
   - **Cihaz yöneticisini** etkinleştirin
   - **İzinleri** verin (SMS, konum, telefon, bildirim)
   - **Pil optimizasyonundan** muaf tutun
4. Ayarlar > Pil > Uygulama uyku modu listesinden çıkarın (One UI)

## 📱 SMS Komutları

Tüm komutlar PIN ile başlar. Örnek: PIN'iniz `482913` ise (İngilizce ve Türkçe karşılıklar):

```
482913 konum / locate     → 📍 harita linki ile yanıt verir
482913 alarm / alarm      → 🚨 siren başlatır (sessiz modda bile)
482913 durdur / stop      → sireni kapatır (uygulamadan PIN ile de olur)
482913 kilit 9999 / lock  → ekranı kilitler + yeni şifre 9999
482913 sil / wipe         → 💣 fabrika ayarlarına döner
482913 foto / photo       → 📸 ön kamera fotoğrafı çeker
482913 bilgi / info       → batarya, operatör, hat, yönetici durumu
482913 gizle / hide       → uygulama ikonunu gizler
482913 ac / show          → uygulamayı geri getirir
482913 ses / ring         → zil profilini normale alır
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

- Cihaz **kilitliyken/kapalıyken** SMS işlenemez (SIM PIN kapalı olmalı); internet açıldığında komutlar işlenir.
- Android 10+ bazı kimlik bilgilerini kısıtlar; SIM tespiti operatör/hat/ICCID kombinasyonuyla yapılır.
- Bu araç **yalnızca kendi cihazınızı** veya açık rızasıyla sahip olduğunuz cihazları korumak içindir. Sahibinin bilgisi ve rızası dışında bir cihaza kurmak, izlemek veya uzaktan kontrol etmek çoğu ülkede suçtur (KVKK, GDPR, TCK vb.). Geliştirici kötüye kullanımdan sorumlu tutulamaz.

## 📁 Yapı

```
app/src/main/java/com/ediz/koruma/
├── MainActivity.java      → kurulum sihirbazı (PIN, numara, izinler)
├── PinActivity.java       → uygulama kilidi + hırsız selfie tetikleyicisi
├── AlarmActivity.java     → tam ekran siren ekranı
├── SmsCommandReceiver.java→ uzak SMS komut işleyici
├── SimChangeReceiver.java → boot + SIM değişim algılama
├── LocateService.java     → foreground konum servisi
├── AlarmService.java      → siren servisi (mediaPlayback)
├── PhotoService.java      → ön kamera servisi (camera)
├── LocationHelper.java    → GPS/network konum sağlayıcı
├── AdminReceiver.java     → device admin (kilit/silme yetkisi)
├── SmsSender.java         → çok parçalı SMS gönderimi
├── Prefs.java             → SharedPreferences yardımcısı
└── Notify.java            → bildirim kanalları
```
