package com.kutamerikano.app.games.tileokey

/**
 * 101 Okey ve Klasik Okey el sonu puanlaması (standart masa kuralları).
 *
 * 101: bitiren normal −101; okeyle/çiftle/elden bitiş ×2, çift+okey ve elden+okey ×4.
 * Açan kalan taş toplamını, çift açan 2 katını, açamayan sabit 202'yi (çarpanla) yazar.
 * Elde kalan okey açmış oyuncuya ayrıca +101 ekler (çarpana girmez).
 *
 * Klasik: herkes başlangıç puanından düşer; normal bitiş diğer oyunculara −[base],
 * okeyle/çifte bitiş ×2, çift+okey ×4. Gösterge gösteren 0 yazar, diğerleri −1 kaybeder.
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

  const val NOT_OPEN_PENALTY = 202
  const val FINISHER_POINTS = 101
  const val JOKER_LEFT_PENALTY = 101

  fun multiplier101(finishType: String): Int =
    when (finishType) {
      FINISH_OK, FINISH_PAIRS, FINISH_ELDEN -> 2
      FINISH_PAIRS_OK, FINISH_ELDEN_OK -> 4
      else -> 1
    }

  /**
   * @param finisherId eli bitiren oyuncu; null = kimse bitiremedi (taşlar bitti, ×1)
   * @param remainingByPlayerId açan oyuncuların elinde kalan taş sayı toplamı
   * @param jokerLeftIds elinde okey kalan açmış oyuncular (+101, çarpan dışı)
   * @param partnerId eşli oyunda bitirenin eşi: elden bitiş dışında 0 yazar
   *   (kendi el içi cezaları ayrıca ceza kaydı olarak işlenir)
   * @param kafaSoft eşli "kafa" yumuşatması: elden bitişte eşi açmış oyuncunun
   *   kalanı ×1, açamayanlar 202×2 yazar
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
  ): Map<Long, Int> {
    val mult = if (finisherId == null) 1 else multiplier101(finishType)
    val elden = finishType == FINISH_ELDEN || finishType == FINISH_ELDEN_OK
    val partnerOpened =
      partnerId != null &&
        (statusByPlayerId[partnerId] == STATUS_OPEN || statusByPlayerId[partnerId] == STATUS_PAIRS)
    val kafaApplies = elden && kafaSoft && partnerOpened && finisherId != null
    return playerIds.associateWith { playerId ->
      when {
        playerId == finisherId -> -FINISHER_POINTS * mult
        // Eşli: bitirenin eşi puan yazmaz (elden bitiş hariç; orada herkes ceza yazar)
        playerId == partnerId && !elden && finisherId != null -> 0
        elden && finisherId != null -> {
          val status = statusByPlayerId[playerId] ?: STATUS_NOT_OPEN
          // Elde kalan okey cezası elden bitişte de açmış/çift açmış oyuncuya +101 eklenir.
          val jokerPenalty =
            if ((status == STATUS_OPEN || status == STATUS_PAIRS) && playerId in jokerLeftIds) {
              JOKER_LEFT_PENALTY
            } else {
              0
            }
          if (kafaApplies) {
            val base =
              when (status) {
                STATUS_OPEN -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0)
                STATUS_PAIRS -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * 2
                // Yumuşatma açamayanı kötüleştirmemeli: pairsnotopen da 202×2 yazar.
                else -> NOT_OPEN_PENALTY * 2
              }
            base + jokerPenalty
          } else {
            NOT_OPEN_PENALTY * mult + jokerPenalty
          }
        }
        else -> {
          val status = statusByPlayerId[playerId] ?: STATUS_NOT_OPEN
          val base =
            when (status) {
              STATUS_OPEN -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * mult
              STATUS_PAIRS -> (remainingByPlayerId[playerId] ?: 0).coerceAtLeast(0) * 2 * mult
              STATUS_PAIRS_NOT_OPEN -> NOT_OPEN_PENALTY * 2 * mult
              else -> NOT_OPEN_PENALTY * mult
            }
          val jokerPenalty =
            if (status != STATUS_NOT_OPEN && status != STATUS_PAIRS_NOT_OPEN &&
              playerId in jokerLeftIds) JOKER_LEFT_PENALTY else 0
          base + jokerPenalty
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
      dropProfile.startsWith("custom") -> dropProfile.removePrefix("custom").removePrefix(":").toIntOrNull() ?: 1
      dropProfile.startsWith("2") -> 2
      else -> 1
    }

  fun multiplierClassic(finishType: String): Int =
    when (finishType) {
      CLASSIC_OK, CLASSIC_PAIRS -> 2
      CLASSIC_PAIRS_OK -> 4
      else -> 1
    }

  /**
   * Klasik puanlar: bitiren 0, diğerleri −(base × çarpan). Göstergeyi gösteren 0 yazar;
   * tekilde diğer herkes, eşlide rakip takım −1 kaybeder.
   * @param finisherId null = el kapanmadı (bitiş puanı yok, yalnız gösterge işler)
   */
  fun scoreClassic(
    finisherId: Long?,
    finishType: String,
    indicatorId: Long?,
    seatPlayerIds: List<Long>,
    dropProfile: String,
    teams: Boolean,
  ): Map<Long, Int> {
    val drop = classicBasePoints(dropProfile) * multiplierClassic(finishType)
    fun teamOf(playerId: Long): Int = seatPlayerIds.indexOf(playerId) % 2
    return seatPlayerIds.associateWith { playerId ->
      var score = 0
      if (finisherId != null && playerId != finisherId) score -= drop
      if (indicatorId != null && playerId != indicatorId) {
        val indicatorTeam = teamOf(indicatorId)
        if (!teams || teamOf(playerId) != indicatorTeam) score -= 1
      }
      score
    }
  }
}
