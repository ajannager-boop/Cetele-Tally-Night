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
  fun choice_penaltyCappedAtTwoPlaysGlobally() {
    // El iki kez oynandı (farklı seçenler); üçüncü kez kimse seçemez.
    val played = listOf(0 to "el", 1 to "el", 2 to "kupa")
    assertEquals(2, KingEngine.penaltyPlayCounts(played)["el"])
    assertEquals(1, KingEngine.penaltyPlayCounts(played)["kupa"])
    assertEquals(0, KingEngine.penaltyPlayCounts(played)["kiz"])
    val available = KingEngine.choiceAvailableSections(3, played, 4)
    assertTrue(available.none { it.key == "el" })
    assertTrue(available.any { it.key == "kupa" })
    assertTrue(available.any { it.key == "koz" })
  }

  @Test
  fun choice_violatedOldSessionDoesNotLock() {
    // Eski oturum kuralı ihlal etmiş: el 4 kez, diğer cezalar da dolmuş;
    // seçenin koz hakkı varsa koz, yoksa en az oynanmış ceza sunulur.
    val played =
      listOf(
        0 to "el", 1 to "el", 2 to "el", 3 to "el",
        0 to "kupa", 1 to "kupa", 2 to "erkek", 3 to "erkek",
        0 to "kiz", 1 to "kiz", 2 to "rifki", 3 to "rifki",
        1 to "soniki", 2 to "soniki",
      )
    // 0 numaralı seçen el/kupa/kiz seçmiş; kalan cezalar (erkek/rifki/soniki) dolu.
    val withKoz = KingEngine.choiceAvailableSections(0, played, 14)
    assertEquals(listOf("koz"), withKoz.map { it.key })
    val noKozPlayed = played + listOf(0 to "koz", 0 to "koz")
    val fallback = KingEngine.choiceAvailableSections(0, noKozPlayed, 16)
    assertTrue(fallback.isNotEmpty())
    assertTrue(fallback.none { it.key in setOf("el", "kupa", "kiz", "koz") })
  }

  @Test
  fun choice_firstFourPenaltyOnlyCanBeTurnedOff() {
    assertTrue(KingEngine.firstFourPenaltyOnly(emptyMap()))
    assertTrue(KingEngine.firstFourPenaltyOnly(mapOf("kingFirstFourPenalty" to "on")))
    assertFalse(KingEngine.firstFourPenaltyOnly(mapOf("kingFirstFourPenalty" to "off")))
    val firstHandOn = KingEngine.choiceAvailableSections(0, emptyList(), 0, firstFourPenaltyOnly = true)
    assertTrue(firstHandOn.none { it.key == "koz" })
    val firstHandOff = KingEngine.choiceAvailableSections(0, emptyList(), 0, firstFourPenaltyOnly = false)
    assertTrue(firstHandOff.any { it.key == "koz" })
  }

  @Test
  fun status_batanThresholdsAndOldSessionFallback() {
    assertEquals(KingEngine.KingStatus.OUT, KingEngine.statusFor(0, KingEngine.BATAN_MINUS_TEN))
    assertEquals(KingEngine.KingStatus.BETWEEN, KingEngine.statusFor(-9, KingEngine.BATAN_MINUS_TEN))
    assertEquals(KingEngine.KingStatus.BATAN, KingEngine.statusFor(-10, KingEngine.BATAN_MINUS_TEN))
    assertEquals(KingEngine.KingStatus.BATAN, KingEngine.statusFor(-1, KingEngine.BATAN_BELOW_ZERO))
    // Anahtarsız eski oturum eski sınırla (0'ın altı) açılır.
    assertEquals(KingEngine.KingStatus.BATAN, KingEngine.statusFor(-1, null))
    assertEquals(KingEngine.KingStatus.OUT, KingEngine.statusFor(5, null))
  }

  @Test
  fun manualPoints_sectionScoresAndExpectedMatchTotal() {
    val config = mapOf("kingElPoints" to "-40", "kingRifkiPoints" to "-300", "kingKozPoints" to "60")
    assertEquals(-40, KingEngine.sectionWithPoints(KingEngine.EL, config).unitPoints)
    // Anahtarsız bölüm yaygın değerde kalır (eski oturum davranışı).
    assertEquals(-30, KingEngine.sectionWithPoints(KingEngine.KUPA, config).unitPoints)
    assertEquals(-30, KingEngine.sectionWithPoints(KingEngine.KUPA, emptyMap()).unitPoints)
    assertEquals(
      mapOf(1L to 0, 2L to -300, 3L to 0, 4L to 0),
      KingEngine.scoresForRifki(2L, listOf(1L, 2L, 3L, 4L), -300),
    )
    assertEquals(
      mapOf(1L to -200, 2L to 0, 3L to 0, 4L to 0),
      KingEngine.scoresForSonIki(1L, 1L, listOf(1L, 2L, 3L, 4L), -100),
    )
    // Varsayılanlarla beklenen toplam 0; manuel değerlerle yeniden türetilir:
    // el: 2×13×(−40−(−50)) = +260; rifki: 2×(−300−(−320)) = +40;
    // koz: 8×13×(60−50) = +1040 → toplam 1340.
    assertEquals(0, KingEngine.expectedMatchTotal(emptyMap()))
    assertEquals(1340, KingEngine.expectedMatchTotal(config))
  }

  @Test
  fun kingMadeReached_onlyTrumpAndThreshold() {
    assertTrue(KingEngine.kingMadeReached(KingEngine.KOZ, mapOf(1L to 10, 2L to 3), 10))
    assertFalse(KingEngine.kingMadeReached(KingEngine.KOZ, mapOf(1L to 9, 2L to 4), 10))
    assertFalse(KingEngine.kingMadeReached(KingEngine.EL, mapOf(1L to 13), 10))
  }
}
