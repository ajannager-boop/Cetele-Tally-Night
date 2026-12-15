package com.kutamerikano.app.games.king

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KingEngineTest {

  @Test
  fun sequence_has20RoundsFirst4ArePenaltyOnly() {
    val sequence = KingEngine.buildSequence(4)
    assertEquals(20, sequence.size)
    assertEquals(
      listOf(KingEngine.EL, KingEngine.KUPA, KingEngine.ERKEK, KingEngine.KIZ),
      sequence.take(4).map { it.section },
    )
  }

  @Test
  fun sequence_eachPlayerGetsTwoTrumpRounds() {
    val sequence = KingEngine.buildSequence(4)
    val kozTakers = sequence.filter { it.section == KingEngine.KOZ }.map { it.takerSeat }
    assertEquals(8, kozTakers.size)
    assertEquals(listOf(2, 2, 2, 2), kozTakers.groupingBy { it }.eachCount().values.sorted())
  }

  @Test
  fun sequence_roundTotalsBalanceToZeroPerCycle() {
    val cycle = KingEngine.buildSequence(4).take(10)
    val total =
      cycle.sumOf { def ->
        when (def.section.kind) {
          KingEngine.KingKind.COUNTS -> def.section.expectedTotal * def.section.unitPoints
          KingEngine.KingKind.SELECT_ONE -> KingEngine.RIFKI.unitPoints
          KingEngine.KingKind.SELECT_TWO -> 2 * KingEngine.SONIKI.unitPoints
        }
      }
    assertEquals(0, total)
  }

  @Test
  fun counts_scoresAndValidation() {
    val counts = mapOf(1L to 5, 2L to 4, 3L to 3, 4L to 1)
    assertTrue(KingEngine.countsTotalIsValid(KingEngine.EL, counts))
    assertFalse(KingEngine.countsTotalIsValid(KingEngine.EL, counts + (4L to 2)))
    assertEquals(mapOf(1L to -250, 2L to -200, 3L to -150, 4L to -50), KingEngine.scoresForCounts(KingEngine.EL, counts))
  }

  @Test
  fun rifkiAndSonIki_scores() {
    assertEquals(
      mapOf(1L to 0, 2L to -320, 3L to 0, 4L to 0),
      KingEngine.scoresForRifki(2L, listOf(1L, 2L, 3L, 4L)),
    )
    assertEquals(
      mapOf(1L to -360, 2L to 0, 3L to 0, 4L to 0),
      KingEngine.scoresForSonIki(1L, 1L, listOf(1L, 2L, 3L, 4L)),
    )
    assertEquals(
      mapOf(1L to -180, 2L to -180, 3L to 0, 4L to 0),
      KingEngine.scoresForSonIki(1L, 2L, listOf(1L, 2L, 3L, 4L)),
    )
  }

  @Test
  fun kingMadeReached_onlyTrumpAndThreshold() {
    assertTrue(KingEngine.kingMadeReached(KingEngine.KOZ, mapOf(1L to 10, 2L to 3), 10))
    assertFalse(KingEngine.kingMadeReached(KingEngine.KOZ, mapOf(1L to 9, 2L to 4), 10))
    assertFalse(KingEngine.kingMadeReached(KingEngine.EL, mapOf(1L to 13), 10))
  }
}
