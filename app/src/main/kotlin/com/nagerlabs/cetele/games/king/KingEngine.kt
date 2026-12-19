package com.nagerlabs.cetele.games.king

/** King bölüm (ceza/koz) tanımları ve 20 oyunluk maç sırası. */
object KingEngine {

  enum class KingKind { COUNTS, SELECT_ONE, SELECT_TWO }

  data class KingSection(
    val key: String,
    val kind: KingKind,
    /** El/kupa/erkek/kız için beklenen toplam; SELECT_* için seçilmesi gereken kişi/el sayısı. */
    val expectedTotal: Int,
    /** Birim puan (ceza negatif, koz pozitif). */
    val unitPoints: Int,
  )

  val EL = KingSection("el", KingKind.COUNTS, expectedTotal = 13, unitPoints = -50)
  val KUPA = KingSection("kupa", KingKind.COUNTS, expectedTotal = 13, unitPoints = -30)
  val ERKEK = KingSection("erkek", KingKind.COUNTS, expectedTotal = 8, unitPoints = -60)
  val KIZ = KingSection("kiz", KingKind.COUNTS, expectedTotal = 4, unitPoints = -100)
  val RIFKI = KingSection("rifki", KingKind.SELECT_ONE, expectedTotal = 1, unitPoints = -320)
  val SONIKI = KingSection("soniki", KingKind.SELECT_TWO, expectedTotal = 2, unitPoints = -180)
  val KOZ = KingSection("koz", KingKind.COUNTS, expectedTotal = 13, unitPoints = 50)

  val allSections: List<KingSection> = listOf(EL, KUPA, ERKEK, KIZ, RIFKI, SONIKI, KOZ)

  fun sectionByKey(key: String): KingSection =
    allSections.firstOrNull { it.key == key } ?: EL

  // ---- Manuel puan ayarları (kurulumdaki "Puan ayarları" stepper'ları) ----

  /** Bölümün birim puanının config anahtarı. Anahtar yoksa yaygın değer geçerlidir. */
  fun pointsConfigKey(sectionKey: String): String =
    when (sectionKey) {
      EL.key -> "kingElPoints"
      KUPA.key -> "kingKupaPoints"
      ERKEK.key -> "kingErkekPoints"
      KIZ.key -> "kingKizPoints"
      RIFKI.key -> "kingRifkiPoints"
      SONIKI.key -> "kingSonIkiPoints"
      else -> "kingKozPoints"
    }

  /**
   * Bölümün manuel birim puanının makul aralığı (kurulum stepper'larıyla
   * aynı). Bozuk yedek/config'den gelen aşırı değer buraya clamp'lenir;
   * böylece el toplamları taşmaz.
   */
  fun pointsRangeFor(sectionKey: String): IntRange =
    when (sectionKey) {
      EL.key, KUPA.key, ERKEK.key -> -500..0
      KIZ.key, SONIKI.key -> -1000..0
      RIFKI.key -> -2000..0
      else -> 0..500 // koz
    }

  /** Bölümü config'teki (varsa) manuel birim puanıyla döndürür (makul aralığa clamp'li). */
  fun sectionWithPoints(section: KingSection, config: Map<String, String>): KingSection =
    config[pointsConfigKey(section.key)]?.toIntOrNull()?.let {
      section.copy(unitPoints = it.coerceIn(pointsRangeFor(section.key)))
    } ?: section

  /** Bir elin dört oyuncuya dağıtacağı beklenen toplam puan. */
  fun expectedHandTotal(section: KingSection): Int =
    when (section.kind) {
      KingKind.COUNTS -> section.expectedTotal * section.unitPoints
      KingKind.SELECT_ONE -> section.unitPoints
      KingKind.SELECT_TWO -> 2 * section.unitPoints
    }

  /**
   * 20 elin tamamı (her ceza 2 kez + 8 koz) oynandığında toplamların
   * ulaşması gereken değer. Varsayılan puanlarla 0'dır; manuel puanlarda
   * sıfır dengesi denetimi bu beklenen toplama göre yapılır.
   */
  fun expectedMatchTotal(config: Map<String, String>): Int =
    2 * penaltySections.sumOf { expectedHandTotal(sectionWithPoints(it, config)) } +
      8 * expectedHandTotal(sectionWithPoints(KOZ, config))

  data class KingRoundDef(
    /** 1'den başlayan oyun numarası */
    val roundIndex: Int,
    val section: KingSection,
    /** Masa sırasındaki koltuk indeksi */
    val takerSeat: Int,
  )

  /**
   * Maç 20 oyundur: 2 tur (cycle) × (6 ceza oyunu + 4 koz oyunu).
   * İlk 4 oyun yalnızca cezadır. Her oyuncu her turda 1 kez koz alır (toplam 2 koz hakkı).
   * Tur toplamları: El −650, Kupa −390, Erkek −480, Kız −400, Rıfkı −320, Son İki −360, Koz +650;
   * bir turun (6 ceza + 4 koz) genel toplamı 0'dır.
   */
  fun buildSequence(playerCount: Int): List<KingRoundDef> {
    // Oyuncu sayısı bozuksa (0/negatif) mod sıfıra bölme crash'i yerine
    // boş sıra döner; çağıranlar getOrNull ile zaten güvenli.
    if (playerCount <= 0) return emptyList()
    val defs = mutableListOf<KingRoundDef>()
    var seat = 0
    var kozTaker = 0
    repeat(2) {
      fun addCeza(section: KingSection) {
        defs += KingRoundDef(defs.size + 1, section, seat % playerCount)
        seat++
      }
      fun addKoz() {
        defs += KingRoundDef(defs.size + 1, KOZ, kozTaker % playerCount)
        kozTaker++
      }
      addCeza(EL)
      addCeza(KUPA)
      addCeza(ERKEK)
      addCeza(KIZ)
      addKoz()
      addCeza(RIFKI)
      addCeza(SONIKI)
      addKoz()
      addKoz()
      addKoz()
    }
    return defs
  }

  /** COUNTS bölümlerinde sayı → puan dönüşümü. El sayısı 0..13'e clamp'lenir. */
  fun scoresForCounts(section: KingSection, countsByPlayerId: Map<Long, Int>): Map<Long, Int> =
    countsByPlayerId.mapValues { (_, count) ->
      count.coerceIn(0, 13) * section.unitPoints.coerceIn(pointsRangeFor(section.key))
    }

  /** COUNTS bölümünde toplam doğrulaması (uyarı amaçlı; kayıt engellenmez). */
  fun countsTotalIsValid(section: KingSection, countsByPlayerId: Map<Long, Int>): Boolean =
    countsByPlayerId.values.sum() == section.expectedTotal

  /** Rıfkı'da malı alan oyuncuya ceza. */
  fun scoresForRifki(
    selectedPlayerId: Long,
    allPlayerIds: List<Long>,
    unitPoints: Int = RIFKI.unitPoints,
  ): Map<Long, Int> =
    allPlayerIds.associateWith { if (it == selectedPlayerId) unitPoints else 0 }

  /** Son İki'de 12. ve 13. eli alanlara ayrı ayrı ceza (aynı oyuncu ikisini de alabilir). */
  fun scoresForSonIki(
    twelfthPlayerId: Long,
    thirteenthPlayerId: Long,
    allPlayerIds: List<Long>,
    unitPoints: Int = SONIKI.unitPoints,
  ): Map<Long, Int> =
    allPlayerIds.associateWith { playerId ->
      (if (playerId == twelfthPlayerId) unitPoints else 0) +
        (if (playerId == thirteenthPlayerId) unitPoints else 0)
    }

  /** Koz oyununda King yaptı eşiğine ulaşıldı mı? */
  fun kingMadeReached(section: KingSection, countsByPlayerId: Map<Long, Int>, threshold: Int): Boolean =
    section.key == KOZ.key && countsByPlayerId.values.any { it >= threshold }

  // ---- Seçimli King modu (her oyuncu 3 ceza + 2 koz seçer; ilk 4 oyun yalnızca ceza) ----

  const val MODE_FIXED = "fixed"
  const val MODE_CHOICE = "choice"

  val penaltySections: List<KingSection> = listOf(EL, KUPA, ERKEK, KIZ, RIFKI, SONIKI)

  /** Seçim sırası her elde döner: oyun indeksi (0'dan) % oyuncu sayısı. */
  fun selectorSeatForHand(handIndexZeroBased: Int, playerCount: Int): Int =
    if (playerCount <= 0) 0 else handIndexZeroBased % playerCount

  /**
   * Geçmiş seçimler (sırayla (seçen koltuk, bölüm anahtarı) çiftleri) üzerinden
   * her koltuğun kalan ceza/koz hakkı: ceza hakkı 3, koz hakkı 2.
   */
  fun choiceRightsRemaining(
    playedSelections: List<Pair<Int, String>>,
    playerCount: Int,
  ): Map<Int, Pair<Int, Int>> {
    if (playerCount <= 0) return emptyMap()
    val rights = (0 until playerCount).associateWith { 3 to 2 }.toMutableMap()
    playedSelections.forEach { (seat, key) ->
      val (ceza, koz) = rights[seat] ?: (3 to 2)
      rights[seat] =
        if (key == KOZ.key) ceza to (koz - 1).coerceAtLeast(0)
        else (ceza - 1).coerceAtLeast(0) to koz
    }
    return rights
  }

  /** Her ceza oyunu bütün oyunda en çok bu kadar kez seçilebilir. */
  const val MAX_PENALTY_PLAYS = 2

  /**
   * Her cezanın oyunda kaç kez seçildiği (küresel sayaç; seçen kim olursa
   * olsun). Eski oturumlarda da geçmiş ellerden türetilir.
   */
  fun penaltyPlayCounts(playedSelections: List<Pair<Int, String>>): Map<String, Int> =
    penaltySections.associate { section ->
      section.key to playedSelections.count { it.second == section.key }
    }

  /** İlk 4 el yalnızca ceza kuralı açık mı? Anahtar yoksa (eski oturum) açıktır. */
  fun firstFourPenaltyOnly(config: Map<String, String>): Boolean =
    config["kingFirstFourPenalty"] != "off"

  /**
   * Bu elde seçenin seçebileceği bölümler. Seçen aynı cezayı iki kez
   * seçemez; her ceza oyunda en çok [MAX_PENALTY_PLAYS] kez oynanır
   * (küresel sayaç dolan ceza seçilemez). İlk 4 elde yalnızca ceza kuralı
   * açıksa koz seçilemez.
   *
   * Kilitlenme koruması: kuralı ihlal etmiş eski oturumlarda (bir ceza
   * 2'den çok oynanmışsa) ya da dağılım seçeni cezasız bırakırsa oyun
   * durmaz — önce koz (hakkı varsa), o da yoksa seçenin henüz seçmediği
   * en az oynanmış cezalar sunulur.
   */
  fun choiceAvailableSections(
    selectorSeat: Int,
    playedSelections: List<Pair<Int, String>>,
    handIndexZeroBased: Int,
    firstFourPenaltyOnly: Boolean = true,
  ): List<KingSection> {
    val takenPenaltyKeys =
      playedSelections.filter { it.first == selectorSeat && it.second != KOZ.key }.map { it.second }.toSet()
    val playCounts = penaltyPlayCounts(playedSelections)
    val penalties =
      penaltySections.filter {
        it.key !in takenPenaltyKeys && (playCounts[it.key] ?: 0) < MAX_PENALTY_PLAYS
      }
    val kozRemaining = playedSelections.count { it.first == selectorSeat && it.second == KOZ.key } < 2
    val kozAllowed = kozRemaining && (!firstFourPenaltyOnly || handIndexZeroBased >= 4)
    val available = if (kozAllowed) penalties + KOZ else penalties
    if (available.isNotEmpty()) return available
    if (kozRemaining) return listOf(KOZ)
    return penaltySections
      .filter { it.key !in takenPenaltyKeys }
      .sortedBy { playCounts[it.key] ?: 0 }
      .ifEmpty { penaltySections }
  }

  // ---- Çıktı / batan durumu (yalnızca gösterim; toplamlar sıfır dengelidir) ----

  const val BATAN_BELOW_ZERO = "belowZero"
  const val BATAN_MINUS_TEN = "minus10"

  enum class KingStatus { OUT, BETWEEN, BATAN }

  /**
   * Toplam 0 ve üzeri çıkmış sayılır. Batan sınırı yaygın uygulamada
   * −10 ve altıdır (arası ne çıkmış ne batmıştır); "0'ın altı" ev
   * kuralında negatif herkes batandır. Anahtar yoksa (eski oturum)
   * eski sınır (0'ın altı) geçerlidir.
   */
  fun statusFor(total: Int, batanRule: String?): KingStatus =
    when {
      total >= 0 -> KingStatus.OUT
      batanRule == BATAN_MINUS_TEN && total > -10 -> KingStatus.BETWEEN
      else -> KingStatus.BATAN
    }
}
