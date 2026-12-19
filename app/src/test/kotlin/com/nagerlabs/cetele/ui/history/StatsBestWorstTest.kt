package com.nagerlabs.cetele.ui.history

import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.core.model.GameType
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsBestWorstTest {

  @Test
  fun bestWorst_highestWins_bestIsMax() {
    // King/Batak/Pişti/Tavla/Klasik Okey: en yüksek toplam en iyidir.
    val totals = listOf(-2170, -400, 100, 300)
    assertEquals(300 to -2170, bestWorst(totals, winnerHighest = true))
  }

  @Test
  fun bestWorst_lowestWins_bestIsMin() {
    // 101: en düşük toplam en iyidir.
    val totals = listOf(80, 250, 120)
    assertEquals(80 to 250, bestWorst(totals, winnerHighest = false))
  }

  @Test
  fun bestWorst_empty_isZeroPair() {
    assertEquals(0 to 0, bestWorst(emptyList(), winnerHighest = true))
    assertEquals(0 to 0, bestWorst(emptyList(), winnerHighest = false))
  }

  @Test
  fun directionMatchesGameDefinitions() {
    // Yön, GameDefinitions.winnerHighest ile aynı kaynaktan gelir.
    val totals = listOf(-100, 50)
    for (type in listOf(GameType.KING, GameType.BATAK, GameType.PISTI, GameType.TAVLA, GameType.OKEY_CLASSIC)) {
      assertEquals(
        "$type",
        50 to -100,
        bestWorst(totals, GameDefinitions.winnerHighest(type, emptyMap())),
      )
    }
    assertEquals(
      -100 to 50,
      bestWorst(totals, GameDefinitions.winnerHighest(GameType.OKEY_101, emptyMap())),
    )
  }
}
