package com.kutamerikano.app.games.kut

enum class KutMode {
  SELECTABLE,
  SEQUENTIAL,
}

object KutEngine {
  const val ARABITIS_KEY = "arabitis"
  const val FINAL_KEY = "final_round"
  const val ISLER_PENALTY_TYPE_KEY = "isler_atma"
  const val ISLER_PENALTY_POINTS = 50

  // Arabitiş bu oyundan tamamen kaldırıldı; parametre eski çağıranlarla uyum için bırakıldı.
  fun totalRounds(series: KutSeries, arabitiesEnabled: Boolean = false): Int =
    series.taskKeys.size + 1

  fun sequentialOrder(series: KutSeries, arabitiesEnabled: Boolean = false): List<String> {
    val order = series.taskKeys.toMutableList()
    order.add(FINAL_KEY)
    return order
  }

  fun remainingTasks(series: KutSeries, completedTaskKeys: Set<String>): List<String> =
    series.taskKeys.filter { it !in completedTaskKeys }

  fun speakerPlayerId(seatOrder: List<Long>, firstSpeakerId: Long, roundIndex: Int): Long {
    if (seatOrder.isEmpty()) return 0L
    val firstIndex = seatOrder.indexOf(firstSpeakerId).coerceAtLeast(0)
    val safeRound = roundIndex.coerceAtLeast(1)
    return seatOrder[(firstIndex + safeRound - 1) % seatOrder.size]
  }

  /** Arabitiş kaldırıldığı için artık hiçbir zaman kullanılabilir değildir. */
  fun isArabitiesAvailable(
    enabled: Boolean,
    used: Boolean,
    roundIndex: Int,
    totalRounds: Int,
    completedRounds: Int,
  ): Boolean = false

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
