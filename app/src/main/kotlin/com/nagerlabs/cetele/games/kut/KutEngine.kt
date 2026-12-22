package com.nagerlabs.cetele.games.kut

enum class KutMode {
  SELECTABLE,
  SEQUENTIAL,
}

/** El sonunda konuşanın durumu; konuşan bonusu buna göre hesaplanır. */
enum class KutSpeakerOutcome {
  /** Konuşan eli bitirdi: bonus kadar eksi yazar. */
  FINISHED,

  /** Konuşan açtı ama bitiremedi: bonus yok. */
  OPENED,

  /** Konuşan hiç açamadı: bonus kadar artı yazar. */
  NOT_OPENED,
}

object KutEngine {
  const val FINAL_KEY = "final_round"
  const val ISLER_PENALTY_TYPE_KEY = "isler_atma"
  const val SPEAKER_BONUS_TYPE_KEY = "speaker_bonus"

  /** Yaygın kural: işler atma cezası 25 puandır (yeni oyunların varsayılanı). */
  const val DEFAULT_ISLER_PENALTY_POINTS = 25

  /**
   * İşler atma seçeneği eklenmeden önce açılmış oturumlarda config'de değer yoktur;
   * o oturumlar eski davranışla (50) devam eder.
   */
  const val LEGACY_ISLER_PENALTY_POINTS = 50

  /** Konuşan bonusu varsayılan kapalıdır; açılırsa yaygın miktar 50 puandır. */
  const val DEFAULT_SPEAKER_BONUS_POINTS = 50

  /** Elle girilebilecek en büyük mutlak skor; aşan ifade reddedilir. */
  const val MAX_SCORE = 1_000_000

  /** Config'ten okunan ceza/bonus miktarlarının üst sınırı. */
  const val MAX_CONFIG_POINTS = 1_000

  /** Yaygın oyuncu sayısı aralığı 3-5'tir; dışına çıkmak engellenmez, uyarılır. */
  val USUAL_PLAYER_COUNT_RANGE = 3..5

  fun isUsualPlayerCount(count: Int): Boolean = count in USUAL_PLAYER_COUNT_RANGE

  fun totalRounds(series: KutSeries): Int = series.taskKeys.size + 1

  fun sequentialOrder(series: KutSeries): List<String> = series.taskKeys + FINAL_KEY

  fun remainingTasks(series: KutSeries, completedTaskKeys: Set<String>): List<String> =
    series.taskKeys.filter { it !in completedTaskKeys }

  fun speakerPlayerId(seatOrder: List<Long>, firstSpeakerId: Long, roundIndex: Int): Long {
    if (seatOrder.isEmpty()) return 0L
    val firstIndex = seatOrder.indexOf(firstSpeakerId).coerceAtLeast(0)
    // roundIndex Int.MAX_VALUE olsa bile taşma olmasın diye mod önce alınır.
    val offset = (roundIndex.toLong().coerceAtLeast(1L) - 1L) % seatOrder.size
    return seatOrder[((firstIndex + offset) % seatOrder.size).toInt()]
  }

  /**
   * Konuşan bonusunun el skoruna eklenecek işaretli değeri.
   * Bonus kapalıysa, miktar pozitif değilse veya durum bilinmiyorsa 0'dır.
   */
  fun speakerBonusPoints(
    enabled: Boolean,
    bonusPoints: Int,
    outcome: KutSpeakerOutcome?,
  ): Int {
    if (!enabled || bonusPoints <= 0) return 0
    val clamped = bonusPoints.coerceAtMost(MAX_CONFIG_POINTS)
    return when (outcome) {
      KutSpeakerOutcome.FINISHED -> -clamped
      KutSpeakerOutcome.NOT_OPENED -> clamped
      KutSpeakerOutcome.OPENED, null -> 0
    }
  }

  /** Kayıtlı oturumdan işler atma cezasını çözer; değer yoksa eski davranış (50). */
  fun resolveIslerPenaltyPoints(stored: Int?): Int =
    stored?.takeIf { it >= 0 }?.coerceAtMost(MAX_CONFIG_POINTS) ?: LEGACY_ISLER_PENALTY_POINTS

  /** Kayıtlı oturumdan konuşan bonusu durumunu çözer; değer yoksa kapalı (eski davranış). */
  fun resolveSpeakerBonusEnabled(stored: Boolean?): Boolean = stored ?: false

  /** Kayıtlı oturumdan bonus miktarını çözer; değer yoksa varsayılan 50. */
  fun resolveSpeakerBonusPoints(stored: Int?): Int =
    stored?.takeIf { it >= 0 }?.coerceAtMost(MAX_CONFIG_POINTS) ?: DEFAULT_SPEAKER_BONUS_POINTS

}
