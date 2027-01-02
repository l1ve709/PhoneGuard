<div align="center">

<img src="img/tr/banner.png" alt="PhoneGuard. Telefonunuz kendini korur. Android için SMS ile çalışan ücretsiz, açık kaynak hırsızlık koruması." width="100%">

<br>

[![Sürüm](https://img.shields.io/github/v/release/l1ve709/PhoneGuard?color=0b5d41&label=s%C3%BCr%C3%BCm)](https://github.com/l1ve709/PhoneGuard/releases/latest)
[![Testler](https://img.shields.io/github/actions/workflow/status/l1ve709/PhoneGuard/release.yml?branch=main&label=testler)](https://github.com/l1ve709/PhoneGuard/actions/workflows/release.yml)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-0b5d41)](#gereksinimler)
[![Lisans: MIT](https://img.shields.io/github/license/l1ve709/PhoneGuard?color=0b5d41&label=lisans)](../LICENSE)

[English](../README.md) · **Türkçe**

### [Son sürümü indir (APK)](https://github.com/l1ve709/PhoneGuard/releases/latest)

[Kurulum](#kurulum) · [Komutlar](#komutlar) · [Tek kullanımlık kodlar](#tek-kullanımlık-kodlar) · [Discord ve Telegram](#discord-ve-telegram) · [Sınırlar](#androidin-izin-vermedikleri) · [SSS](#sık-sorulan-sorular)

</div>

---

PhoneGuard, kaybolan veya çalınan telefonunuzu bulmanıza ve korumanıza yardım eder. Başka bir telefondan SMS gönderin: konumunu bildirir, siren çalar, fotoğraf çeker, kendini kilitler veya verilerini siler. Şüpheli bir durum olursa o size haber verir.

- **Hesap, sunucu ve abonelik yok.** Telefonlarınız doğrudan birbiriyle haberleşir.
- **İnternetsiz çalışır.** İnternet yalnızca isteğe bağlı Discord ve Telegram bağlantıları için gerekir.
- **Ele geçirilen mesaj işe yaramaz.** [Tek kullanımlık kodlarla](#tek-kullanımlık-kodlar) gönderilen bir komutu okuyan kişi onu yeniden kullanamaz.
- **Açık kaynak, reklamsız ve takipsiz.** Fotoğraflar ve geçmiş telefonunuzda şifreli saklanır.

## Ekran görüntüleri

<table>
  <tr>
    <td align="center" width="33%"><img src="img/tr/sms.png" alt="konum, alarm, kilit ve foto komutlarını ve yanıtlarını gösteren SMS konuşması"><br><b>SMS ile yönetin</b><br><sub>Örnek konuşma</sub></td>
    <td align="center" width="33%"><img src="img/tr/siren.png" alt="PIN isteyen kırmızı, tam ekran siren"><br><b>Siren</b><br><sub>PIN ile durdurulur</sub></td>
    <td align="center" width="33%"><img src="img/tr/main.png" alt="Bütün koruma satırları işaretli ana ekran"><br><b>Durum tek bakışta</b><br><sub>Eksik satıra dokunup düzeltin</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="img/tr/wizard.png" alt="SMS iznini açıklayan kurulum adımı"><br><b>Adım adım kurulum</b><br><sub>Her izin açıklanır</sub></td>
    <td align="center"><img src="img/tr/notifications.png" alt="Her olay için SMS kutusu olan bildirim ayarları"><br><b>Uyarıları siz seçin</b><br><sub>Her olay için ayrı ayrı</sub></td>
    <td align="center"><img src="img/tr/main-dark.png" alt="Karanlık modda ana ekran"><br><b>Karanlık mod</b><br><sub>Telefonunuza uyar</sub></td>
  </tr>
  <tr>
    <td></td>
    <td align="center"><img src="img/tr/remote.png" alt="Başka telefona konum, siren, kilit, fotoğraf ve diğer komutlar için düğmeler"><br><b>Uzaktan kumanda</b><br><sub>Komut yazmak yerine düğmeler</sub></td>
    <td></td>
  </tr>
</table>

## Özellikler

| Komutunuzla | Kendiliğinden |
|---|---|
| 📍 **Konum:** harita bağlantısı, tek sefer veya düzenli aralıklarla | 🔔 **Yeni SIM kart:** konumla birlikte uyarı |
| 🚨 **Siren:** sessiz modda bile çalar | 📸 **Hırsız fotoğrafı:** 3 hatalı kilit açma veya yanlış PIN'den sonra |
| 📸 **Fotoğraf:** ön kamerayla | 🔌 **Başıboş bırakma modu:** şarjdan çekilince veya hareket edince siren |
| 🔒 **Kilit:** ekranı kilitler | 🔋 **Pil azaldı:** konumla birlikte uyarı |
| 💣 **Silme:** bütün verileri siler | 🛡️ **Kurcalama:** yönetici yetkisi kaldırılmak istenince uyarı |

**Ayrıca**

- **Uzaktan kumanda:** ikinci telefonunuzda SMS’i hazırlayan düğmeler. Orada kurulum ve izin gerekmez
- PIN yerine, doğrulama uygulamalarındaki gibi **tek kullanımlık kodlar**
- En fazla üç güvenilir numara, ülke kodu otomatik eklenir
- Her olay için SMS, bot, ikisi birden veya hiçbiri seçilebilir
- Olaylar ve fotoğraflar 30 gün şifreli saklanır, geçmiş CSV olarak dışa aktarılabilir
- PIN tahminine karşı koruma: kolay PIN'ler reddedilir, tekrarlanan yanlış denemeler engellenir

## Kurulum

1. APK'yı [**Releases**](https://github.com/l1ve709/PhoneGuard/releases/latest) sayfasından indirip açın. Android sorarsa *Bilinmeyen uygulamaları yükle* iznini verin.
2. Bir **PIN** (6–12 hane) belirleyin ve en az bir **güvenilir numara** ekleyin.
3. Kurulum sihirbazını izleyin. Daha sonra ❌ işaretli bir satıra dokunarak devam edebilirsiniz.
4. **Deneme uyarısı gönder** ve **Deneme fotoğrafı çek** ile her şeyin çalıştığını kontrol edin.

> [!TIP]
> **Samsung:** PhoneGuard'ı *Ayarlar → Pil → Arka plan kullanım sınırları → Asla uykuya geçmeyen uygulamalar* listesine de ekleyin. Aksi hâlde One UI uygulamayı bir süre sonra durdurabilir.

**Güncelleme:** Yeni sürümü eskisinin üzerine kurun. Ayarlarınız korunur. Yeni sürümlerden [Obtainium](https://obtainium.imranr.dev) ile haberdar olabilirsiniz: oraya `https://github.com/l1ve709/PhoneGuard` adresini ekleyin.

**3.0.0 veya daha eski bir sürümden mi geçiyorsunuz?** Paket adı `io.github.l1ve709.phoneguard` oldu, bu yüzden Android sonraki sürümü ayrı bir uygulama sayar. PIN'inizi, güvenilir numaralarınızı ve bot ayarlarınızı not alın, PhoneGuard'ın cihaz yöneticisi yetkisini kapatın, eski uygulamayı kaldırın, sonra yenisini kurup ayarlayın. Tek kullanımlık kodlar için iki telefonda da yeni anahtar gerekir. İkisini birlikte tutmayın: komutlarınıza ikisi de cevap verir.

### Google Play Protect kurulumu engellerse

Play Protect, uygulamanın hassas verilere erişebileceğini söyleyip kurulumu engelleyebilir. Google, SMS alabilen ve tarayıcıdan veya mesajlaşma uygulamasından indirilen uygulamaları [riskli sayar](https://developers.google.com/android/play-protect/warning-dev-guidance). PhoneGuard'ın komutları bu izin olmadan çalışmaz. Bu durumda bilgisayardan kurmak işe yaradı:

1. Geliştirici seçeneklerinden *USB hata ayıklama*'yı açıp telefonu bilgisayara bağlayın.
2. `adb install PhoneGuard-vX.Y.Z.apk` komutunu çalıştırın ([adb'yi indirin](https://developer.android.com/tools/releases/platform-tools)).
3. USB hata ayıklamayı yeniden kapatın.

Bunu yalnızca bu depodan indirdiğiniz APK ile yapın ve dosyayı aynı sürümdeki `SHA256SUMS.txt` ile karşılaştırın.

<details>
<summary><b>Android "Kısıtlanmış ayar" diyorsa</b></summary>
<br>

Android 13 ve sonrasında PhoneGuard'ın sistemdeki *Uygulama bilgileri* sayfasını açın, ⋮ simgesine dokunup *Kısıtlanmış ayarlara izin ver*'i seçin. Sonra kuruluma devam edin.
</details>

### Gereksinimler

- Android 8.0 veya üzeri. Her sürüm Android 8, 12 ve 14 emülatörlerinde otomatik test edilir.
- SMS gönderebilen bir SIM kart ve ikinci bir telefon. SMS atabilen her telefon olur.

## Komutlar

PIN'inizi ve komutu SMS ile gönderin. PIN `482913` ise:

| SMS | Ne olur |
|---|---|
| `482913 konum` | Harita bağlantısı gönderir |
| `482913 takip 15` | 15 dakikada bir, 12 kez konum gönderir (5–120 dakika) |
| `482913 takipdur` | Takibi durdurur |
| `482913 alarm` | Sireni başlatır, en fazla 30 dakika çalar |
| `482913 durdur` | Sireni durdurur ve başıboş bırakma modunu kapatır |
| `482913 foto` | Ön kamerayla fotoğraf çeker |
| `482913 kilit` | Ekranı kilitler |
| `482913 ses` | Zil sesini açar |
| `482913 bilgi` | Pil, operatör ve koruma durumunu gönderir |
| `482913 gizle` / `ac` | Uygulama simgesini gizler veya geri getirir |
| `482913 sil` | **Telefonu sıfırlar.** Geri alınamaz |

SMS komutuyla çekilen fotoğraflar telefonda kalır. Başka yerden görmek için bir bot bağlayın.

<details>
<summary><b>İngilizce komutlar</b></summary>
<br>

Telefonun dili ne olursa olsun bunlar da çalışır: `locate`, `track`, `untrack`, `alarm`, `stop`, `photo`, `lock`, `ring`, `info`, `hide`, `show`, `wipe`.
</details>

## Tek kullanımlık kodlar

PIN içeren bir SMS başkaları tarafından okunabilir ve PIN'i bilen biri telefonunuzu sıfırlayabilir. Tek kullanımlık kodlarda her mesaj, yalnızca bir kez çalışan 6 haneli bir kod içerir.

1. Korumak istediğiniz telefonda **Tek kullanımlık kodlar** ekranını açıp anahtar oluşturun.
2. İkinci telefonunuzda **Başka telefonu yönet** ekranını açıp anahtarı okutun. Herhangi bir doğrulama (authenticator) uygulaması da olur: PIN yerine oradaki kodu yazın, örneğin `739201 konum`.
3. Bir komut gönderin veya bir kodu deneyin. Ardından **SMS ile yalnızca tek kullanımlık kod kabul et** seçeneğini açabilirsiniz.

Anahtarı **ikinci bir cihazda** saklayın. Kodlar yalnızca kaybolan telefondaysa onunla birlikte kaybolur. İki telefonun da saati doğru olmalıdır. Kodlar yaklaşık beş dakika geçerlidir, geç ulaşan mesajlarda şebekenin zaman damgası kullanılır.

## Discord ve Telegram

Kendi botunuzu bağlayarak uyarıları **ve fotoğrafları** alabilir, özel mesajla komut gönderebilirsiniz. İkisi de isteğe bağlıdır. Uygulama, *Bağlantılar* ekranında her adımı açıklar.

- Çoğu komut PIN'siz çalışır: `konum`, `foto`, `alarm`, …
- `durdur`, `gizle` ve `sil` için PIN gerekir (`482913 durdur`), çünkü sohbetinizi başkası da açabilir.
- Yalnızca girdiğiniz kullanıcı kimliğinden gelen komutlar kabul edilir.
- Ulaşmayan uyarılar, bağlantı geri gelince yeniden gönderilir.

> [!IMPORTANT]
> **Yalnızca PhoneGuard için yeni bir bot** oluşturun. Bot token'ı, çalınabilecek bir telefonda saklanır. Token'ı istediğiniz zaman iptal edebilirsiniz.

Telefon uykudayken bot komutunun ulaşması on dakika veya daha uzun sürebilir. Acil durumda SMS kullanın.

## Android'in izin vermedikleri

Bu sınırları uygulamaya ihtiyacınız olmadan önce bilmeniz iyi olur:

- **Yeniden başlatmadan sonra komutlar**, ekran kilidi ilk kez açılana kadar çalışmaz. SIM uyarıları bunu beklemez.
- **Yeniden başlatmadan sonra fotoğraf**, Android 11 ve sonrasında PhoneGuard bir kez açılana kadar çekilemez. Kameranın hazır olup olmadığını `bilgi` komutu söyler.
- **Ekran şifresini** uygulamalar değiştiremez.
- **Kapalı bir telefona** hiçbir uygulama ulaşamaz.
- **SMS şifreli değildir**, PIN içeren bir komut okunup yeniden gönderilebilir. Kaybolan telefonu elinde tutan kişi onu bildirim olarak bile görebilir. [Tek kullanımlık kod](#tek-kullanımlık-kodlar) kullanın veya en azından başka yerde kullanmadığınız bir PIN seçin.
- **Konumu açmaya** sıradan uygulamaların izni yoktur. Bunun için [bilgisayarla yapılan bir yol](#konumu-geri-açabilir-mi) var.

## İzinler

| İzin | Neden |
|---|---|
| SMS | Komut almak ve uyarı göndermek için. Diğer mesajlar saklanmaz ve iletilmez |
| Her zaman konum | Telefonu kimse kullanmıyorken de bulabilmek için |
| Kamera | Hırsız fotoğrafı için |
| Telefon | SIM kartın değiştiğini anlamak için. PhoneGuard arama yapmaz |
| Cihaz yöneticisi | Telefonu kilitlemek, sıfırlamak ve hatalı kilit açmaları fark etmek için |
| İnternet | Yalnızca kendi Discord veya Telegram botunuz için |
| Güvenli ayarları değiştirme | İsteğe bağlı, yalnızca konumu geri açmak için. Android bunu kendiliğinden vermez |

Verilerinizin nasıl korunduğu: [SECURITY.md](../SECURITY.md) (İngilizce)

## Sık sorulan sorular

<details>
<summary><b>Hırsız telefonu yeniden başlatırsa ne olur?</b></summary>
<br>

Hiçbir uygulama tuşlarla yeniden başlatmayı engelleyemez. PhoneGuard kendiliğinden yeniden çalışır ve SIM kartı kontrol eder. Yeniden başlatma ve kapanmayı da bildirebilir. Bunun SMS'i varsayılan olarak kapalıdır, *Bildirim ayarları*'ndan açabilirsiniz.
</details>

### Konumu geri açabilir mi?

Evet, bir kez bilgisayardan [adb](https://developer.android.com/tools/releases/platform-tools) ile izin verirseniz:

```bash
adb shell pm grant io.github.l1ve709.phoneguard android.permission.WRITE_SECURE_SETTINGS
```

Hırsız konumu kapattıysa `konum` ve `takip` komutları onu yeniden açar. Bu adımı yapmazsanız PhoneGuard size konumun kapalı olduğunu bildirir.

<details>
<summary><b>Güvenli Mod engellenebilir mi?</b></summary>
<br>

Evet, PhoneGuard *cihaz sahibi* yapılırsa. Bunun için telefonda hesap olmamalıdır, en kolayı yeni sıfırlanmış bir telefondur:

```bash
adb shell dpm set-device-owner io.github.l1ve709.phoneguard/.AdminReceiver
```

Ardından PhoneGuard'ı bir kez açın. Güvenli Mod'u kendiliğinden engeller.
</details>

<details>
<summary><b>Neden Google Play'de yok?</b></summary>
<br>

Google Play, SMS ve arka planda konum kullanan uygulamaları kısıtlar. PhoneGuard ikisine de ihtiyaç duyar.
</details>

<details>
<summary><b>APK'nın bu kaynak koddan derlendiğini nasıl bilebilirim?</b></summary>
<br>

Her sürümü GitHub Actions bu depodan derler, [derleme kayıtları](https://github.com/l1ve709/PhoneGuard/actions/workflows/release.yml) herkese açıktır. İsterseniz [kendiniz de derleyebilirsiniz](#kaynaktan-derleme).
</details>

<details>
<summary><b>Başkasının telefonuna kurabilir miyim?</b></summary>
<br>

Yalnızca sahibinin bilgisi ve açık rızasıyla. Aksi birçok ülkede suçtur.
</details>

## Kaynaktan derleme

JDK 17 veya üzeri ve Android SDK (platform 34) gerekir. JDK 21 ile çıkan APK, imza dışında yayınlanan sürümle aynıdır.

```bash
# 1. İmzalama anahtarı oluşturun
keytool -genkeypair -v -keystore app/koruma.keystore -alias koruma \
  -keyalg RSA -keysize 2048 -validity 10950 \
  -storepass SIFRENIZ -keypass SIFRENIZ -dname "CN=PhoneGuard"

# 2. Gradle'a tanıtın. Git iki dosyayı da yok sayar
cat > koruma-signing.properties <<EOF
storeFile=app/koruma.keystore
storePassword=SIFRENIZ
keyAlias=koruma
keyPassword=SIFRENIZ
EOF

# 3. Derleyin: app/build/outputs/apk/release/app-release.apk
./gradlew assembleRelease
```

## Katkı

Hata bildirimleri, çeviriler ve pull request'ler memnuniyetle karşılanır. [CONTRIBUTING.md](../CONTRIBUTING.md) ile başlayın, güvenlik açıklarını [SECURITY.md](../SECURITY.md) dosyasında anlatıldığı gibi bildirin.

Uygulama Türkçe, İngilizce, Almanca, İspanyolca, Fransızca ve Arapça kullanılabilir. Yeni bir dil eklemek için [`values/strings.xml`](../app/src/main/res/values/strings.xml) dosyasını çevirin.

PhoneGuard işinize yaradıysa bir ⭐ başkalarının da bulmasına yardımcı olur.

## Lisans ve sorumlu kullanım

[MIT](../LICENSE). PhoneGuard'ı yalnızca size ait olan veya korumak için açık izin aldığınız cihazlarda kullanın. Başkasının telefonuna rızası olmadan kurmak suç olabilir (TCK, KVKK). Geliştiriciler kötüye kullanımdan sorumlu değildir.
