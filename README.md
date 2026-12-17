# Çetele / Tally Night

<img src="docs/play-store-icon-512.png" alt="Çetele / Tally Night simgesi" width="128">

## Türkçe

Çetele, masa oyunlarında kağıt-kalem skor defterinin dijital karşılığıdır:
oyuncuları bir kez kaydedin, her elin skorunu telefondan girin, toplamları,
kazananı, geçmişi ve istatistikleri uygulama hesaplasın. Hesap yok, reklam
yok; oyun verileriniz cihazınızda kalır.

### Özellikler

- **Oyunlar:** Küt / Amerikano, King, 101 Okey, Klasik Okey, Batak, Pişti,
  Tavla ve kendi kurallarınızla özel oyunlar
- Oyuncu yönetimi, devam eden oyunlar, oyun geçmişi ve oyuncu istatistikleri
- Skor tablosunu görsel olarak paylaşma
- Yedekleme: tüm veriyi JSON dosyası olarak dışa/içe aktarma (kullanıcı
  kontrolünde)
- Masa araçları: zar, yazı-tura, sayaç ve isim kurası
- Türkçe / İngilizce arayüz, koyu ve açık tema, ana ekran widget'ı

### Derleme

Gereksinimler: JDK 21, Android SDK 37 (compileSdk/targetSdk 37, minSdk 24).
Projeyi Android Studio ile açabilir veya komut satırından derleyebilirsiniz:

```bash
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # birim testleri
```

Release derlemesi imzalıdır: proje kökünde `keystore.properties`
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) yoksa derleme
bilerek hata verir. Yalnızca CI/test amaçlı imzasız release için
`-PallowUnsignedRelease=true` ekleyin (imzasız çıktı yayınlanamaz).

### Gizlilik

Oyun verileri yalnızca cihazda saklanır; hesap, reklam ve izleme yoktur.
Tek istisna, sizin gönderdiğiniz geri bildirimlerdir. Ayrıntılar:
[docs/PRIVACY.md](docs/PRIVACY.md)

---

## English

Tally Night is the digital version of the paper score sheet for table
games: save your players once, enter each hand's score on your phone, and
let the app handle totals, winners, history and statistics. No account, no
ads; your game data stays on your device.

### Features

- **Games:** Küt / Amerikano, King, 101 Okey, Classic Okey, Batak, Pişti,
  Backgammon (Tavla) and custom games with your own rules
- Player management, games in progress, game history and player statistics
- Share the score table as an image
- Backup: export/import all data as a JSON file (under your control)
- Table tools: dice, coin flip, counter and name draw
- Turkish / English interface, dark and light themes, home-screen widget

### Building

Requirements: JDK 21, Android SDK 37 (compileSdk/targetSdk 37, minSdk 24).
Open the project in Android Studio or build from the command line:

```bash
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # unit tests
```

Release builds are signed: without `keystore.properties` in the project
root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) the build
fails on purpose. For an unsigned release for CI/testing only, add
`-PallowUnsignedRelease=true` (unsigned output cannot be published).

### Privacy

Game data is stored only on your device; there is no account, no ads and
no tracking. The only exception is feedback you choose to send. Details:
[docs/PRIVACY.md](docs/PRIVACY.md)
