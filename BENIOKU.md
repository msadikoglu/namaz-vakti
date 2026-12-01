# Namaz Vakti Hatırlatıcı (Android)

İnternet gerektirmeyen, 5 vakit namazı hatırlatan sade bir Android uygulaması.

## Özellikler

- **Vakitler telefonda hesaplanır** (Diyanet yöntemi: İmsak 18°, Yatsı 17°, ikindi asr-ı evvel, Diyanet temkinleri). Diyanet takvimiyle ±1 dk uyumlu.
- **81 il** listesi veya **GPS ile konum**.
- **Vakit girince bildirim** (isteğe bağlı).
- **Vakit çıkmadan 30 dk ve 15 dk önce bildirim**:
  - Sabah → Güneş doğuşundan önce
  - Öğle → İkindiden önce
  - İkindi → Akşamdan önce
  - Akşam → Yatsıdan önce
  - Yatsı → ertesi gün İmsaktan önce
- **Sadece sabah namazında (İmsak vaktinde) ezan** okunur. Ezan sesi olarak telefonundaki bir ses dosyasını seçersin (mp3, m4a vb.). Seçmezsen telefonun alarm sesi 1 dk çalar. Ezan **alarm ses seviyesinde** çalar, sessiz modda da duyulur. Bildirimdeki "Ezanı durdur" ile susturulur.
- Telefon yeniden başlasa, saat değişse de hatırlatmalar kendiliğinden yeniden kurulur.

## APK'yı elde etme

### Yol 1 — Bilgisayara bir şey kurmadan (GitHub ile)

1. github.com'da ücretsiz hesap aç, **New repository** ile boş bir depo oluştur (Private olabilir).
2. Bu klasörün **tüm içeriğini** depoya yükle (`.github` klasörü dahil — Windows/Mac'te gizli klasörleri göster).
   Git kullanıyorsan: `git init && git add . && git commit -m ilk && git branch -M main && git remote add origin <depo-adresi> && git push -u origin main`
3. Depoda **Actions** sekmesine gir. "APK derle" işi kendiliğinden başlar (~3-4 dk).
4. Bitince işin sayfasında en altta **Artifacts → namaz-vakti-apk** dosyasını indir; zip'in içindeki `app-debug.apk` uygulamandır.

### Yol 2 — Android Studio ile

1. Android Studio'yu kur, **Open** ile bu klasörü aç (Gradle senkronizasyonunu bekle).
2. Menüden **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`

## Telefona kurulum ve ilk ayarlar

1. APK'yı telefona at, aç. "Bilinmeyen kaynaklardan yükleme" iznini istenirse ver.
2. Uygulamayı aç → **bildirim iznini ver**.
3. **İl seç** ya da **Konumumu kullan**.
4. **Sabah ezanı sesi** bölümünden ezan dosyanı seç, **▶ Dene** ile kontrol et.
5. **Pil optimizasyonundan muaf tut** butonuna bas (özellikle Xiaomi, Samsung, Huawei, Oppo telefonlarda hatırlatmaların kaçmaması için önemli). Xiaomi'de ayrıca Ayarlar → Uygulamalar → Namaz Vakti → **Otomatik başlatma**'yı aç.

## Notlar

- Debug APK ile kurulum yapıldığında, farklı bir bilgisayarda/GitHub çalıştırmasında derlenen yeni sürüm güncelleme olarak kurulmayabilir; o durumda eski sürümü kaldırıp yenisini kur.
- Ezan kaydı telif nedeniyle uygulamaya gömülü değildir; kendi ezan ses dosyanı seçmelisin.
