# Küt / Amerikano ve Tüm Oyun Serisi — Ürün ve Teknik Plan

> Durum: Uygulama geliştirildi; geliştirme ve yayın hazırlığı sürüyor (Aralık 2026).
> Bu belge tarihsel ürün/teknik plandır; güncel durum için README.md'ye bakın.
> Teknoloji kararı: Native Android — Kotlin + Jetpack Compose (Android Studio şablonu ile birebir)
> Sürümler (kurulu Studio 2026.2.2 şablonundan): AGP 9.0.1, Gradle 9.1.0, Kotlin 2.3.20,
> Compose BOM 2026.03.01, compileSdk/targetSdk 37, minSdk 24
> Örnek uygulama incelemesi: YazBoz Skor Defteri v1.1.0 APK (Flutter) — işlev/akış analizi yapıldı,
> kod/görsel/metin kopyalanmayacak; kendi özgün kod, tasarım ve metinlerimizle geliştirilecek.

## 1. Vizyon

Kağıt-kalem yazboz defterinin dijital karşılığı: Türkiye'nin klasik masa oyunları (Küt/Amerikano,
King, 101 Okey, Klasik Okey) başta olmak üzere tüm oyun serisi için puan takibi, oyuncu yönetimi,
geçmiş ve istatistik tek uygulamada. **Çevrimdışı-first**: hesap yok, internet gerekmez, reklam yok
(başlangıç). Oyun modülleri bağımsız eklenti (plugin) mimarisiyle geliştirilebilir olacak; yeni oyun
eklemek çekirdek akışlara dokunmadan yapılabilecek.

Çok dillilik: Oyun adı Türkçe **"Küt"**, İngilizce **"Amerikano"**. Uygulama dili TR/EN,
kullanıcı ayarlardan seçebilecek (sistem dili varsayılan).

## 2. Oyun Modülleri (kapsam geniş)

### 2.1 Küt / Amerikano (amiral gemisi — Faz 1)
- Oyuncu: en az 2 kişi (seçim sayacı, hızlı oyuncu ekleme)
- Kurulum: Oyun Serisi 1–6, Oyun Modu (Seçmeli / Sıralı), Arabitiş (Açık/Kapalı)
- Seriler klasik masa listelerinden derlendi: 1 Masa Standardı (12 oyun, varsayılan),
  2 Hızlı 5 (6), 3 Kahvehane 14 (14), 4 Üçlüler (9), 5 Gelişmiş 17 (17, çift oyunlarıyla),
  6 Maraton 24 (24). Sayılar görev + Elden Bitişi toplamıdır.
- **Özel Seri:** Kullanıcı kendi görev setini sırayla seçip ad vererek kaydedebilir
  (`custom_series` tablosu); kurulumda standart serilerle aynı şekilde seçilir/silinir,
  Seçmeli ve Sıralı modda kullanılabilir.
- Masa sırası: sürükle-bırak veya rastgele yerleştirme
- İlk konuşmacı seçimi → özet onay ekranı → oyun başlar
- Görevler: üçlü/dörtlü küt ve seriler + karışımları, beşli–sekizli seriler, çiftler (3–7),
  Arabitiş (özel oyun: ilk oyunda oynanamaz, herkes bir kez konuştuktan sonra açılır,
  son oyundan hemen önceye yerleştirilemez), Elden Oyun Bitişi (her zaman son oyun)
- Seçmeli modda konuşmacı oynamanmış uygun görevden birini seçer; sıralı modda serinin
  sabit sırası otomatik ilerler. Konuşma sırası masa düzeninde döner.
- Puanlama: eli bitiren 0; diğer oyuncular ellerinde kalan kartların puan toplamını kendileri
  sayıp söyler, skor tutan kişi tek ekrandan her oyuncunun puanını girer (uygulama kimsenin
  kartını görmez; kart seçici yok). Kart değerleri: 2–9 yüz değeri, 10/J/Q/K=10, **As=10**
  (kullanıcı masası kuralı), Joker=25 puan (kesin masa kuralı).
  Elle serbest giriş ve negatif puan desteklenir.
- **Oyun içi ceza — İşler Atma (50 puan):** tur oynanırken skor tablosundan "Ceza Ekle" ile
  ilgili oyuncuya anında eklenebilir; tur puanı = kalan kart puanı + cezalar. Bir turda birden
  çok işler cezası yazılabilir ve yanlış yazılan ceza geri alınabilir. Tur sonucu ekranında
  puan kırılımı (kalan kart + ceza) gösterilir. Miktar kurulum/ayarlardan değiştirilebilir.
- Kazanan: toplam puanı en düşük oyuncu; eşitlikte birden fazla kazanan (beraberlik).

### 2.2 King (Faz 2)
- 4 oyuncu, 20 oyun (6 ceza ×2 + kozlar ×2 hakları; ilk 4 oyun yalnızca ceza)
- Konuşan seçimi; ceza/koşul seçimi; kozda alınan el sayısı girişi
- Cezalar (puanlar): El Almaz 50/el, Kupa Almaz 30/kupa, Erkek Almaz 60/erkek, Kız Almaz 100/kız,
  Rıfkı 320 (malı alan oyuncu seçilir), Son İki 180/el (12. ve 13. eli alanlar ayrı ayrı işaretlenir;
  ikisini de alan oyuncu −360 yazar; birim puan ayardan değiştirilebilir)
- **Doğrulama:** her elde girilen toplamlar beklenenle karşılaştırılır (El/Kupa/Koz toplamı 13 el/kart,
  Erkek 8, Kız 4, Rıfkı 1 kişi, Son İki 2 el; tur toplamları −650/−390/−480/−400/−320/−360, koz +650).
  Tutmazsa uyarı gösterilir ama kayda izin verilir. Maç sonunda dört oyuncunun toplamının 0 olduğu
  kontrolü sonuç ekranında gösterilir. Her oyuncunun kalan ceza/koz hakları (0/2) skor tablosunda görünür.
- Koz: her el 50 puan; toplam el = 13 doğrulaması. "King yaptı" eşiği ayarlanabilir
  (varsayılan 10+ el → oyun erken biter; 11/12/13 seçenekleri)

### 2.3 101 Okey (Faz 2)
- 2–4 oyuncu; 4 kişide tekli veya eşli (takım kurulumu: Takım 1 seçilir, kalanlar Takım 2)
- Oynanacak el sayısı seçimi; el puanları girişi, toplamlar otomatik
- Hızlı tuşlar: Biter, Açamadı, çift açamadı vb. (standart ceza değerleri)
- **Oyun içi cezalar:** el sürerken işlek taş atma / el gösterme gibi cezalar tek dokunuşla o
  anki elin ilgili oyuncusuna eklenir (değerler masa kuralına göre ayarlanabilir, örn. +101/+202);
  geri alınabilir ve el toplamına dahil olur, kırılımı el sonucunda görünür.
- Kazanan: kurulan kaybeden kuralına göre (tekli: en yüksek puanlı son 1/2 kaybeder;
  eşli: takım toplamına göre) — kural kurulumda seçilir.

### 2.4 Klasik Okey (Faz 2, 101 ile ortak motor)
- 2–4 oyuncu, tekli/eşli; bitiş şekli: Sabit El (7–21, tek sayılar) veya Puandan Düşme
  (başlangıç puanı seçimi, ≤0 olunca biter)
- El düşme sistemi: 1/2 (normal 1, okeyle 2) veya 2/4 (normal 2, okeyle 4) (+ özel profil)
- Gösterge: her el başında gösterge gösteren oyuncu/takım +1 (var/yok seçeneği)
- Bitişi yapan + bitiş tipi (normal/okey) seçimiyle puan otomatik

### 2.5 Batak (Faz 3) — varyantlar ayarlanabilir
- Modlar: İhaleli (tekli), Eşli, Koz Maça, Gömmeli (3 kişi)
- El puanı girişi: ihaleyi alan + ihale değeri + koz + herkesin aldığı el sayısı
  (toplam el doğrulaması: 13 / gömmelide 16)
- Puanlama varyantları masaya göre seçilebilir: ihale tutarsa "aldığı el kadar" veya
  "10×ihale + fazla el"; batarsa "−ihale" veya "−10×ihale"; hiç el alamayanın cezası
  (yandan batma açık/kapalı) — kurulum ekranında masa kuralı olarak sunulur.
- Bitiş: hedef puana (ör. 51/61/71/81) ilk ulaşan veya belirlenen el sayısı sonunda.

### 2.6 Pişti (Faz 3)
- Tekli (2 kişi) veya Eşli (4 kişi, takımlar); hedef puan 51/101/151 veya tek el
- El girişi bileşenleri: pişti sayısı, vale piştisi sayısı, toplanan as sayısı (0–4),
  vale sayısı (0–4), sinek 2 var mı, karo 10 var mı, en çok kart kimde → puan otomatik:
  kart puanları (her As 1, her Vale 1, 2♣=2, 10♦=3, çoğunluk 3) + pişti 10 / vale piştisi 20.

### 2.7 Tavla (Faz 3)
- 2 kişilik maç takibi; hedef puan (3/5/7/11…) veya sabit el sayısı
- Her el: kazanan, mars mı, katmerli mars mı (açık/kapalı masa kuralı), katlama küpü değeri
  (küp açık/kapalı; 1–2–4–8…)
- Puan: oyun 1, mars 2, katmerli 3, hepsi × küp. Crawford kuralı opsiyonel (ileri faz).

### 2.8 Araçlar (Faz 4 — oyunlardan bağımsız)
- **Zar:** tek/çift (5 zar desteği opsiyonel), animasyon, ses+titreşim, sallayarak atma,
  son 10 atış geçmişi (ekran açıkken)
- **Yazı Tura:** para çevirme animasyonu, ses/titreşim, son 10 sonuç
- **Süre Sayacı:** geri sayım + tur sayacı (hamle süresi)
- **Sayaç/Çetele:** birden çok +/− sayacı
- **İsim Kurası:** liste içinden rastgele seç (masa sırası dağıtımında da kullanılır)
- **Karşılıklı Gösterim:** 2 kişilik oyunlarda skorun iki yöne de okunabilir büyük gösterimi
  (özellikle Tavla'da kullanışlı)

### 2.9 Özel Oyun Oluşturucu (Faz 4 — genişletilebilirliğin çekirdeği)
- Kendi skor tablonu kur: oyuncu sayısı aralığı, başlangıç puanı, el sayısı/hedef,
  hızlı puan tuşları (etiket + değer), kazanan yönü (en yüksek/en düşük)
- Şablonlar kaydedilir, tekrar kullanılır. Bu motor sayesinde yeni oyun eklemek ucuzlar.

## 3. Ortak Platform Özellikleri

- **Oyuncular:** kayıt defteri (ad/soyad, zorunlu ad doğrulaması, mükerrer kontrol),
  arama, düzenleme/silme, otomatik renk + baş harf avatarı, oyuncu detayında istatistik özeti.
- **Hazır masalar / aynı kadroyu tekrar başlat:** sık oynanan kadro + masa sırası kaydedilir,
  tek dokunuşla yeni oyun ("Rövanş").
- **Devam eden oyunlar:** yarım kalan oyun ana ekranda kart olarak durur, kaldığı yerden sürer;
  çoklu aktif oyun desteği, oyundan çıkışta onay.
- **Oyun içi ceza sistemi (tüm oyunlara uygulanabilir):** tur/el sürerken ilgili oyuncuya tek
  dokunuşla ceza ekleme — Küt'te "İşler Atma" 50, 101'de işlek taş/el gösterme cezaları vb.
  Ceza türleri ve değerleri oyuna ve masa kuralına göre tanımlanır; birden çok ceza yazılabilir,
  geri alınabilir; tur/el sonucunda kırılımıyla gösterilir (kalan/el puanı + cezalar = tur puanı).
- **Puan düzeltme:** geçmişte/aktif oyunda yanlış girilen el düzenlenebilir; toplamlar yeniden
  hesaplanır (küçük değişiklik günlüğü: eski/yeni değer + zaman damgası — Faz 4).
- **Oyun Geçmişi:** tamamlanan oyunlar listesi (oyun türü filtresi + arama + tarih gruplaması),
  oyun detayı: sonuç tablosu + tur tur skor dökümü.
- **İstatistikler:** genel (toplam oyun/tur, benzersiz oyuncu, en çok oynanan oyun),
  oyuncu bazlı (oynanan/galibiyet/puan mak–min, galibiyet serisi "streak", rozetler — Faz 5),
  oyun türü bazlı alt kırılımlar, kafa kafaya (head-to-head) karşılaştırma (Faz 4/5).
  Kazanan yönü oyuna göre değişir (Küt/101'de düşük, diğerlerinde yüksek) — istatistik motoru
  bunu oyun tanımından alır.
- **Paylaşım:** oyun sonucu paylaşım kartı (görsel oluşturup sistem paylaşımıyla gönderme),
  metin özeti paylaşımı. (Faz 4)
- **Yedekleme:** tüm veriyi JSON dosyası olarak dışa/içe aktar (cihaz değişiminde kurtarma). (Faz 4)
- **Ayarlar:** dil (TR/EN), tema (sistem/açık/koyu), ses/titreşim, oyun varsayılanları
  (örn. King eşiği), gizlilik/hakkında, sürüm.
- **Oyun rehberleri:** her oyuna "Nasıl oynanır?" ekranı (kendi özgün metinlerimizle).

### Detaylı gözden geçirme ile eklenen özellikler

**A. Tüm oyunlara ortak (masada hız ve hata önleme):**
- **Geri Al:** son girilen skor/ceza işlemi tek dokunuşla geri alınır, değerler giriş alanına geri
  doldurulur (yeniden yazma derdi olmadan düzeltme). (Faz 1, ortak skor bileşeninde)
- **İfade ile puan girişi + büyük tuşlu klavye:** "100+50-25" gibi hesap yazılabilir, anlık sonuç
  gösterilir; +/- ve temizleme tuşlarıyla masada hızlı giriş. (Faz 1)
- **Ekranı açık tut:** aktif oyun ekranlarında ekranın kararmasını engelleyen ayar seçeneği. (Faz 1)
- **Lider göstergesi:** skor tablosunda lider taç/rozetli ve herkesin liderle farkı görünür; sütun
  sırası masa düzeninde sabit kalır (sıralama yalnızca sonuç ekranında uygulanır). (Faz 1)
- **Skor gelişim grafiği:** oyun detayında kümülatif puan çizgisi (oyuncu başına tur tur). (Faz 4)
- **Oyuncu profil sayfası:** oyuncu bazlı oyun istatistikleri, son oyunları, kafa kafa özeti. (Faz 4)
- **Ana ekran widget'ı:** devam eden oyun özeti ve son skor (Faz 5, opsiyonel).
- **Tema/düzen uyumu:** ek masa temaları (kozmetik, Faz 4 opsiyonel), tablet/yatay düzen,
  sistem yazı boyutuna saygı.

**B. Oyun bazlı ekler:**
- **Küt:** eli bitiren için tek dokunuş "Bitti (0)"; Arabitiş açılma sayacı ("herkes bir kez
  konuştuktan sonra açılır" ilerlemesi rozetle); sıralı modda sıradaki görevin önceden gösterimi;
  oynanmış/oynanmamış görevlerin işaretli ilerleme listesi. (Faz 1)
- **King:** el toplamı doğrulamaları ve maç sonu sıfır-toplam kontrolü (yukarıda 2.2'de);
  "King yaptı" banneri ve erken bitiş onayı. (Faz 2)
- **101:** eşlide **takıma tek giriş** modu (takım puanı bir kez girilir) + oyuncu oyuncu giriş
  seçeneği; hızlı "Açamadı / Bitti" tuşları; kalan el sayısı göstergesi. (Faz 2)
- **Klasik Okey:** bitiş tipi seçenekleri (Normal / Okeyle / Çift / Çift+Okey — sistem profiliyle
  çarpan tablosu); puandan düşme modunda kritik durum uyarısı (0'a yaklaşınca banner). (Faz 2)
- **Batak:** hedef puana ilerleme göstergesi (örn. 51'e ne kadar kaldı); eşlide "çiz" (slam)
  iddiası opsiyonel ayar. (Faz 3)
- **Pişti:** her tarafın kart sayısı girişiyle "en çok kart" puanının otomatik verilmesi ve
  toplam 52 kart doğrulaması. (Faz 3)
- **Tavla:** oyun ekranında karşılıklı (180° ters) gösterim; el dökümünde mars/küp rozetleri. (Faz 3)
- **Otomatik dönüşümler (oyun kurulumunda açılır/kapatılır):** konuşmacı (Küt), gösterge sahibi
  (Okey), dağıtan (Pişti/Batak/Tavla) masa sırasında kendiliğinden ilerler. (Faz 2–3)

**C. Sonraya bırakılan / reddedilenler:**
- Sesli puan girişi: Faz 5+ opsiyonel (konuşma tanıma karmaşıklığı ve TR doğruluk riski).
- Çok cihazlı canlı takip / QR ile izleyici katılımı: Faz 5 (yerel ağ senkronu ayrı iş).
- Oyun içi otomatik tur sayacı: araçlardaki Süre Sayacı yeterli; Faz 4'te opsiyonel eklenebilir.
- Kart seçiciyle kalan puan hesaplama: **kaldırıldı** — skor tutan tek kişi, herkes kendi kartını
  sayıp toplamı söylüyor.

## 4. Mimari (genişletilebilirlik burada)

```
app (Compose UI, Navigation3, tema)
 ├─ core/
 │   ├─ data/        Room: Player, GameSession, SessionPlayer, Round, ScoreEntry,
 │   │               SavedSquad; DAO'lar; DataStore ayarları
 │   ├─ model/       GameDefinition (id, başlık, min/maks oyuncu, kazanan yönü,
 │   │               comingSoon), GameConfig (JSON, sürümlü)
 │   └─ stats/       türetilmiş istatistik sorguları
 ├─ features/        home, players, history, statistics, settings, tools
 └─ games/           her oyun kendi modülü:
     ├─ kut/         seri tanımları (veri), görev ilerleme motoru, skor ekranı
     ├─ king/        ceza/kozy tipleri, puan motoru + doğrulama
     ├─ tileokey/    101 + Klasik Okey ortak motoru (fark: kurulum seçenekleri)
     ├─ batak/       ihale/koza + el sayısı → puan motoru
     ├─ pisti/       bileşen girişi → puan motoru
     ├─ tavla/       mars/küp puan motoru
     └─ custom/      özel oyun oluşturucu motoru
```

Ortak kurulum adımları soyutlanır: Oyuncu Seçimi → Kurulum Seçenekleri → Masa Sırası →
İlk Oyuncu/dağıtan (varsa) → Özet Onay. Her oyun modülü bu adımlara kendi seçeneklerini bağlar;
çekirdek akışlara yeni oyun eklemek için yalnızca modül + kayıt (registry) güncellemesi gerekir.
Puan motorları saf Kotlin fonksiyonlarıdır (birim testleri kolay).

## 5. Veri Modeli (Room)

- `players(id, ad, soyad, renkIndex, createdAt)`
- `game_sessions(id, gameType, configJson, status[ACTIVE|FINISHED], createdAt, finishedAt)`
- `session_players(id, sessionId, playerId, seatOrder, teamIndex?)`
- `rounds(id, sessionId, roundIndex, metaJson{konuşmacı, görev, dağıtan, ihale, koz…}, note)`
- `score_entries(id, roundId, sessionPlayerId, points, breakdownJson, createdAt, updatedAt)`
  — breakdownJson: düzeltme ve detay gösterimi için bileşenler (pişti sayıları, batak elleri…)
- `penalty_entries(id, roundId, sessionPlayerId, typeKey, label, points, createdAt)` —
  oyun içi cezalar (örn. Küt işler atma); tur puanına eklenir, ayrı ayrı geri alınabilir.
- `saved_squads(id, name, gameType, playerIdsJson, seatOrderJson)` — hazır masa şablonları
- Ayarlar: DataStore (dil, tema, ses)

## 6. Faz Planı

| Faz | İçerik | Çıktı |
|---|---|---|
| 0 | Proje iskeleti, tema + TR/EN altyapı, Room şeması v1, oyuncular CRUD/arama, ana sayfa kabuğu, ayarlar; oyun seçim ekranında "yakında" yer tutucuları | Açılır kapanır iskelet |
| 1 | **Küt/Amerikano** tam modül + oyun içi işler atma cezası (50 puan), devam eden oyun, geçmiş/detay | Oynanabilir ilk oyun |
| 2 | **King** tam modül; **101 + Klasik Okey** ortak motor + oyun içi ceza sistemi | 4 oyun hazır |
| 3 | **Batak, Pişti, Tavla** modülleri (manuel kural varyantlarıyla) | 7 oyun hazır |
| 4 | Araçlar (zar, yazı tura, sayaç, süre), Özel Oyun oluşturucu, paylaşım kartı, yedekleme (JSON), hazır masalar/rövanş, kafa kafa istatistik, skor gelişim grafiği + oyuncu profil sayfası | Geniş ürün |
| 5 (opsiyonel) | Sezon/lig puan tablosu, rozetler/seriler, turnuva fikri, yakın cihazlara canlı izleme (QR), hesap bölüşme, ana ekran widget'ı | Gelişmiş özellikler |

Her faz: puan motoru birim testleri + Pixel_9 emülatöründe elle oyun akışı testi +
Android Studio'da açılış kontrolü. İlk build'de Gradle/dependency indirmesi nedeniyle
ilk derleme internet gerektirir ve yavaş olabilir.

## 7. Karar Bekleyen Noktalar

1. **Marka/paket adı:** Genel uygulama adı ve `applicationId` (örn. `com.<alanadı>.kutamerikano`)
   — kullanıcıdan.
2. **Küt seri listeleri:** Serbest tanımlı kendi serilerimiz mi modülde veri olarak tutacağız;
   6 serinin görev listeleri ve sıralı mod sırası örnekten mi çıkarılacak, yoksa kendi
   masanızdaki klasik sıralama mı kullanılacak?
3. **Masa kuralları değişkenleri:** Batak puan varyantları, King eşiği vb. kurulumda seçilebilir
   olacak (varsayılanlar plandaki gibi). Kullanıcının masasında farklı oynanan kural varsa bildirilecek.
4. **Başlangıç politikaları:** çevrimdışı-only, reklamsız, analitiksiz, hesapsız (v1).
   Bulut senkron / çok cihazlı canlı takip ileri faza bırakıldı.
5. **Teyit bekleyen masa değerleri:** 101 oyun içi ceza değerleri (işlek taş vb. —
   varsayılanlar +101/+202 olarak ayarlanabilir sunulacak). (Küt kart değerleri kesinleşti:
   As=10, Joker=25.)
