package com.kutamerikano.app.games.kut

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
    val safeRound = roundIndex.coerceAtLeast(1)
    return seatOrder[(firstIndex + safeRound - 1) % seatOrder.size]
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
    return when (outcome) {
      KutSpeakerOutcome.FINISHED -> -bonusPoints
      KutSpeakerOutcome.NOT_OPENED -> bonusPoints
      KutSpeakerOutcome.OPENED, null -> 0
    }
  }

  /** Kayıtlı oturumdan işler atma cezasını çözer; değer yoksa eski davranış (50). */
  fun resolveIslerPenaltyPoints(stored: Int?): Int =
    stored?.takeIf { it >= 0 } ?: LEGACY_ISLER_PENALTY_POINTS

  /** Kayıtlı oturumdan konuşan bonusu durumunu çözer; değer yoksa kapalı (eski davranış). */
  fun resolveSpeakerBonusEnabled(stored: Boolean?): Boolean = stored ?: false

  /** Kayıtlı oturumdan bonus miktarını çözer; değer yoksa varsayılan 50. */
  fun resolveSpeakerBonusPoints(stored: Int?): Int =
    stored?.takeIf { it >= 0 } ?: DEFAULT_SPEAKER_BONUS_POINTS

  fun evaluateScoreExpression(raw: String): Int? {
    val text = raw.replace(" ", "")
    if (text.isEmpty()) return null
    var index = 0
    var sign = 1
    if (text[0] == '-') {
      sign = -1
      index = 1
      if (text.length == 1) return null
    } else if (text[0] == '+') {
      index = 1
      if (text.length == 1) return null
    }
    var total = 0
    var termStart = index
    var currentSign = sign
    while (index <= text.length) {
      if (index == text.length || text[index] == '+' || text[index] == '-') {
        val term = text.substring(termStart, index)
        if (term.isEmpty() || !term.all { it.isDigit() }) return null
        val value = term.toIntOrNull() ?: return null
        total += currentSign * value
        if (index < text.length) {
          currentSign = if (text[index] == '-') -1 else 1
          termStart = index + 1
        }
      }
      index++
    }
    return total
  }
}
