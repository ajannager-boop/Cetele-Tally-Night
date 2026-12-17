package com.kutamerikano.app.games.tileokey

/**
 * 101 Okey ve Klasik Okey el sonu puanlaması (standart masa kuralları).
 *
 * 101: bitiren normal −101; okeyle/çiftle/elden bitiş ×2, çift+okey ve elden+okey ×4.
 * Açan kalan taş toplamını, çift açan 2 katını, açamayan sabit 202'yi (çarpanla) yazar.
 * "Çift açamadım" yaygın kuralda düz 202'dir (çarpansız); 404×çarpan ev kuralı seçeneğidir.
 * Elde kalan her okey açmış oyuncuya ayrıca +101 ekler (çarpana girmez).
 * Puan değerleri kurulumdan ayarlanabilir; varsayılanlar yaygın değerlerdir.
 *
 * Klasik: herkes başlangıç puanından düşer; normal bitiş diğer oyunculara −[base],
 * okeyle/çifte bitiş ×2, çift+okey ×4. Gösterge gösteren 0 yazar, diğerleri −1 kaybeder.
 * Eşli oyunda kayıp takım başına bir kez yazılır: bitirenin/gösterenin eşi düşmez,
 * rakip takım toplamda düşme/gösterge puanı kadar kaybeder (iki eş arasında bölüşülür).
 */
object TileOkeyScoring {

  // 101 oyuncu durumları
  const val STATUS_OPEN = "open" // seri/küt ile açtı
  const val STATUS_PAIRS = "pairs" // çift açtı
  const val STATUS_NOT_OPEN = "notopen" // hiç açamadı
  const val STATUS_PAIRS_NOT_OPEN = "pairsnotopen" // çift açamadı (ilan edip açamadı)

  // 101 bitiş tipleri
  const val FINISH_NORMAL = "normal"
  const val FINISH_OK = "okey"
  const val FINISH_PAIRS = "pairs"
  const val FINISH_PAIRS_OK = "pairs_okey"
  const val FINISH_ELDEN = "elden"
  const val FINISH_ELDEN_OK = "elden_okey"

  // Deste biterse (bitiren yokken) açamayan kuralı
  const val DECK_OUT_FULL = "full" // açamayan tam puan (202) yazar (varsayılan)
  const val DECK_OUT_HALF = "half" // açamayan yarı puan (101) yazar
  const val DECK_OUT_CANCEL = "cancel" // el iptal: kimse puan yazmaz

  const val NOT_OPEN_PENALTY = 202
  const val FINISHER_POINTS = 101
  const val JOKER_LEFT_PENALTY = 101
  const val INDICATOR_PENALTY = 1

  fun multiplier101(finishType: String): Int =
    when (finishType) {
      FINISH_OK, FINISH_PAIRS, FINISH_ELDEN -> 2
      FINISH_PAIRS_OK, FINISH_ELDEN_OK -> 4
      else -> 1
    }

  /**
   * @param finisherId eli bitiren oyuncu; null = kimse bitiremedi (taşlar bitti, ×1)
   * @param remainingByPlayerId açan oyuncuların elinde kalan taş sayı toplamı
   * @param jokerLeftIds elinde okey kalan açmış oyuncular (geriye uyumluluk; sayı
   *   [jokerCountByPlayerId] ile verilirse o geçerlidir)
   * @param jokerCountByPlayerId oyuncu başına elde kalan okey sayısı (0-2);
   *   ceza okey başına [jokerLeftPoints] olarak eklenir
   * @param partnerId eşli oyunda bitirenin eşi: elden bitiş dışında 0 yazar
   *   (kendi el içi cezaları ayrıca ceza kaydı olarak işlenir)
   * @param kafaSoft eşli "kafa" yumuşatması: elden bitişte eşi açmış oyuncunun
   *   kalanı ×1, açamayanlar 202×2 yazar
   * @param pairsNotOpenFlat true (varsayılan/yaygın): "çift açamadım" düz
   *   [notOpenPoints] yazar; false (ev kuralı): 2×[notOpenPoints]×çarpan yazar
   * @param eldenPartnerZero true ise elden bitişte de bitirenin eşi 0 yazar
   *   (varsayılan false: eş de diğerleri gibi ceza yazar)
   * @param deckOutRule bitiren yokken açamayanın kuralı ([DECK_OUT_FULL] vb.)
   */
  fun score101(
    finisherId: Long?,
    finishType: String,
    statusByPlayerId: Map<Long, String>,
    remainingByPlayerId: Map<Long, Int>,
    jokerLeftIds: Set<Long>,
    playerIds: List<Long>,
    partnerId: Long? = null,
    kafaSoft: Boolean = false,
    jokerCountByPlayerId: Map<Long, Int> = emptyMap(),
    finisherPoints: Int = FINISHER_POINTS,
    notOpenPoints: Int = NOT_OPEN_PENALTY,
    jokerLeftPoints: Int = JOKER_LEFT_PENALTY,
    pairsNotOpenFlat: Boolean = true,
    eldenPartnerZero: Boolean = false,
    deckOutRule: String = DECK_OUT_FULL,
  ): Map<Long, Int> {
    if (finisherId == null && deckOutRule == DECK_OUT_CANCEL) {
      return playerIds.associateWith { 0 }
    }
    val mult = if (finisherId == null) 1 else multiplier101(finishType)
    val elden = finishType == FINISH_ELDEN || finishType == FINISH_ELDEN_OK
    val partnerOpened =
      partnerId != null &&
        (statusByPlayerId[partnerId] == STATUS_OPEN || statusByPlayerId[partnerId] == STATUS_PAIRS)
    val kafaApplies = elden && kafaSoft && partnerOpened && finisherId != null

    fun jokerPenalty(playerId: Long, status: String): Int {
      if (status != STATUS_OPEN && status != STATUS_PAIRS) return 0
      val count =
        (jokerCountByPlayerId[playerId] ?: if (playerId in jokerLeftIds) 1 else 0)
          .coerceIn(0, 2)
      return count * jokerLeftPoints
    }

    return playerIds.associateWith { playerId ->
      val status = statusByPlayerId[playerId] ?: STATUS_NOT_OPEN
      when {
        playerId == finisherId -> -finisherPoints * mult
        // Eşli: bitirenin eşi puan yazmaz (elden bitiş hariç; orada herkes ceza yazar,
        // eldenPartnerZero seçeneği açıksa elden bitişte de eş 0 yazar)
        playerId == partnerId && finisherId != null && (!elden || eldenPartnerZero) -> 0
        elden && finisherId != null -> {
          if (kafaApplies) {
            val base =
              when (status) {
                STATUS_OPEN -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0)
                STATUS_PAIRS -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * 2
                // Yumuşatma açamayanı kötüleştirmemeli: pairsnotopen da 202×2 yazar.
                else -> notOpenPoints * 2
              }
            base + jokerPenalty(playerId, status)
          } else {
            notOpenPoints * mult + jokerPenalty(playerId, status)
          }
        }
        else -> {
          val base =
            when (status) {
              STATUS_OPEN -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * mult
              STATUS_PAIRS -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * 2 * mult
              STATUS_PAIRS_NOT_OPEN ->
                if (pairsNotOpenFlat) notOpenPoints else notOpenPoints * 2 * mult
              else ->
                if (finisherId == null && deckOutRule == DECK_OUT_HALF) notOpenPoints / 2
                else notOpenPoints * mult
            }
          base + jokerPenalty(playerId, status)
        }
      }
    }
  }

  // Klasik bitiş tipleri
  const val CLASSIC_NORMAL = "normal"
  const val CLASSIC_OK = "okey"
  const val CLASSIC_PAIRS = "pairs"
  const val CLASSIC_PAIRS_OK = "pairs_okey"

  fun classicBasePoints(dropProfile: String): Int =
    when {
      dropProfile.startsWith("custom") -> dropProfile.removePrefix("custom").removePrefix(":").toIntOrNull() ?: 2
      dropProfile.startsWith("2") -> 2
      dropProfile.startsWith("1") -> 1
      // Bilinmeyen/eksik profilde varsayılan yaygın 2/4'tür (sessizce 1/2'ye düşülmez).
      else -> 2
    }

  fun multiplierClassic(finishType: String): Int =
    when (finishType) {
      CLASSIC_OK, CLASSIC_PAIRS -> 2
      CLASSIC_PAIRS_OK -> 4
      else -> 1
    }

  /**
   * Klasik puanlar: bitiren 0, diğerleri −(base × çarpan). Göstergeyi gösteren 0 yazar;
   * tekilde diğer herkes −[indicatorPoints] kaybeder.
   *
   * Eşli oyunda (yeni kural) kayıp takım başına bir kez yazılır: bitirenin ve
   * gösterenin eşi düşmez; rakip takım toplamda düşme/gösterge puanı kadar
   * kaybeder. Skorlar oyuncu başına saklandığı için takım kaybı iki eş arasında
   * olabildiğince eşit bölüşülür (tek sayıda ilk koltuk 1 fazla düşer); böylece
   * takım toplamı tam olarak bir kez düşmüş olur (örn. gösterge toplam −1).
   *
   * [legacyTeamScoring] eski oturumlar içindir: bitirenin eşi de düşer ve rakip
   * takımın iki oyuncusu da tam düşer (eski davranış aynen korunur).
   *
   * @param finisherId null = el kapanmadı (bitiş puanı yok, yalnız gösterge işler)
   */
  fun scoreClassic(
    finisherId: Long?,
    finishType: String,
    indicatorId: Long?,
    seatPlayerIds: List<Long>,
    dropProfile: String,
    teams: Boolean,
    indicatorPoints: Int = INDICATOR_PENALTY,
    legacyTeamScoring: Boolean = false,
  ): Map<Long, Int> {
    val drop = classicBasePoints(dropProfile) * multiplierClassic(finishType)
    fun teamOf(playerId: Long): Int = seatPlayerIds.indexOf(playerId) % 2
    val scores = seatPlayerIds.associateWith { 0 }.toMutableMap()

    // Bir takımın toplam kaybını iki eş arasında bölüştürür (toplam tam [amount]).
    fun chargeTeam(team: Int, amount: Int) {
      val members = seatPlayerIds.filter { teamOf(it) == team }
      if (members.isEmpty() || amount == 0) return
      val share = amount / members.size
      var remainder = amount - share * members.size
      members.forEach { member ->
        val extra = if (remainder > 0) 1 else 0
        if (remainder > 0) remainder--
        scores[member] = (scores[member] ?: 0) - (share + extra)
      }
    }

    if (teams && !legacyTeamScoring && seatPlayerIds.size == 4) {
      if (finisherId != null) chargeTeam(1 - teamOf(finisherId), drop)
      if (indicatorId != null) chargeTeam(1 - teamOf(indicatorId), indicatorPoints)
      return scores
    }

    seatPlayerIds.forEach { playerId ->
      var score = 0
      if (finisherId != null && playerId != finisherId) score -= drop
      if (indicatorId != null && playerId != indicatorId) {
        val indicatorTeam = teamOf(indicatorId)
        if (!teams || teamOf(playerId) != indicatorTeam) score -= indicatorPoints
      }
      scores[playerId] = score
    }
    return scores
  }
}
