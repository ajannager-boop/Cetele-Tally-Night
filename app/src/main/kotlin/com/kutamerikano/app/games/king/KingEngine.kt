package com.kutamerikano.app.games.king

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

  fun sectionByKey(key: String): KingSection =
    listOf(EL, KUPA, ERKEK, KIZ, RIFKI, SONIKI, KOZ).firstOrNull { it.key == key } ?: EL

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

  /** COUNTS bölümlerinde sayı → puan dönüşümü. */
  fun scoresForCounts(section: KingSection, countsByPlayerId: Map<Long, Int>): Map<Long, Int> =
    countsByPlayerId.mapValues { (_, count) -> count * section.unitPoints }

  /** COUNTS bölümünde toplam doğrulaması (uyarı amaçlı; kayıt engellenmez). */
  fun countsTotalIsValid(section: KingSection, countsByPlayerId: Map<Long, Int>): Boolean =
    countsByPlayerId.values.sum() == section.expectedTotal

  /** Rıfkı'da malı alan oyuncuya ceza. */
  fun scoresForRifki(selectedPlayerId: Long, allPlayerIds: List<Long>): Map<Long, Int> =
    allPlayerIds.associateWith { if (it == selectedPlayerId) RIFKI.unitPoints else 0 }

  /** Son İki'de 12. ve 13. eli alanlara ayrı ayrı ceza (aynı oyuncu ikisini de alabilir). */
  fun scoresForSonIki(
    twelfthPlayerId: Long,
    thirteenthPlayerId: Long,
    allPlayerIds: List<Long>,
  ): Map<Long, Int> =
    allPlayerIds.associateWith { playerId ->
      (if (playerId == twelfthPlayerId) SONIKI.unitPoints else 0) +
        (if (playerId == thirteenthPlayerId) SONIKI.unitPoints else 0)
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
    val rights = (0 until playerCount).associateWith { 3 to 2 }.toMutableMap()
    playedSelections.forEach { (seat, key) ->
      val (ceza, koz) = rights[seat] ?: (3 to 2)
      rights[seat] =
        if (key == KOZ.key) ceza to (koz - 1).coerceAtLeast(0)
        else (ceza - 1).coerceAtLeast(0) to koz
    }
    return rights
  }

  /** Bu elde seçenin seçebileceği bölümler (ilk 4 elde yalnızca cezalar). */
  fun choiceAvailableSections(
    selectorSeat: Int,
    playedSelections: List<Pair<Int, String>>,
    handIndexZeroBased: Int,
  ): List<KingSection> {
    val takenPenaltyKeys =
      playedSelections.filter { it.first == selectorSeat && it.second != KOZ.key }.map { it.second }.toSet()
    val penalties = penaltySections.filter { it.key !in takenPenaltyKeys }
    val kozRemaining = playedSelections.count { it.first == selectorSeat && it.second == KOZ.key } < 2
    return if (handIndexZeroBased < 4 || !kozRemaining) penalties else penalties + KOZ
  }
}
