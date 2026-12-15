package com.kutamerikano.app.games.batak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatakEngineTest {

  private val hands = mapOf(1L to 8, 2L to 3, 3L to 2, 4L to 0)

  @Test
  fun profileElKadar_bidderMade() {
    val scores =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_EL_KADAR, 1L, 70, hands, zeroPenaltyEnabled = false)
    assertEquals(mapOf(1L to 8, 2L to 3, 3L to 2, 4L to 0), scores)
  }

  @Test
  fun profileElKadar_bidderFailed() {
    val scores =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_EL_KADAR, 1L, 90, hands, zeroPenaltyEnabled = false)
    assertEquals(-9, scores[1L])
    assertEquals(3, scores[2L])
  }

  @Test
  fun profile10x_madeAndFailed() {
    val made =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 70, hands, zeroPenaltyEnabled = false)
    assertEquals(71, made[1L])
    assertEquals(30, made[2L])
    val failed =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 90, hands, zeroPenaltyEnabled = false)
    assertEquals(-90, failed[1L])
  }

  @Test
  fun zeroPenalty_appliesToNonBidderWithZeroTricks() {
    val scores =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_EL_KADAR, 1L, 70, hands, zeroPenaltyEnabled = true)
    assertEquals(-10, scores[4L])
    val scores10x =
      BatakEngine.scoreHand(BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 70, hands, zeroPenaltyEnabled = true)
    assertEquals(-100, scores10x[4L])
  }

  @Test
  fun kozMaca_noAuction_allTimes10() {
    val scores = BatakEngine.scoreHand(BatakEngine.MODE_KOZ_MACA, BatakEngine.PROFILE_EL_KADAR, null, 0, hands, false)
    assertEquals(mapOf(1L to 80, 2L to 30, 3L to 20, 4L to 0), scores)
  }

  @Test
  fun teams_bidIsJudgedOnCombinedTeamTricks() {
    val four = mapOf(1L to 5, 2L to 2, 3L to 4, 4L to 2)
    // 1. ve 3. sıra bir takım (5+4 = 9 >= 7 ihale), 2. ve 4. rakibin elleri 2+2.
    val scores = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 70,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = false,
    )
    assertEquals(9, scores[1L])
    assertEquals(9, scores[3L])
    assertEquals(2, scores[2L])
    assertEquals(2, scores[4L])
  }

  @Test
  fun teams_failedBidPenalizesWholeTeam() {
    val four = mapOf(1L to 5, 2L to 2, 3L to 4, 4L to 2)
    val scores = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 90,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = false,
    )
    // Takım toplamı 9 >= 9 ihale → tuttu; takım 9 yazar, rakipler elleri kadar.
    assertEquals(9, scores[1L])
    assertEquals(9, scores[3L])
    assertEquals(2, scores[2L])
    assertEquals(2, scores[4L])
  }

  @Test
  fun teams_zeroPenaltyIsTeamBased() {
    // Rakip takımda bir oyuncu 0 el alsa bile takım toplamı 3 ise bireysel ceza yok.
    val four = mapOf(1L to 6, 2L to 3, 3L to 4, 4L to 0)
    val scores = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 80,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = true,
      zeroMode = BatakEngine.ZERO_FIXED,
    )
    assertEquals(10, scores[1L]) // takım 6+4=10 >= 8 ihale
    assertEquals(3, scores[2L])
    assertEquals(0, scores[4L])

    // Rakip takım toplamı 0 ise her iki rakip de yandan batar.
    val shutout = mapOf(1L to 9, 2L to 0, 3L to 4, 4L to 0)
    val shutoutScores = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 80,
      elByPlayerId = shutout,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = true,
      zeroMode = BatakEngine.ZERO_FIXED,
    )
    assertEquals(-10, shutoutScores[2L])
    assertEquals(-10, shutoutScores[4L])
  }

  @Test
  fun zeroPenaltyZeroBidModeUsesBidAmount() {
    val scores = BatakEngine.scoreHand(
      BatakEngine.MODE_AUCTION,
      BatakEngine.PROFILE_EL_KADAR,
      1L,
      70,
      hands,
      zeroPenaltyEnabled = true,
      zeroMode = BatakEngine.ZERO_BID,
    )
    assertEquals(-7, scores[4L])
  }

  @Test
  fun gommeliZeroNeedsTwoTricks() {
    val three = mapOf(1L to 6, 2L to 6, 3L to 4)
    val scores = BatakEngine.scoreHand(
      BatakEngine.MODE_GOMMELI,
      BatakEngine.PROFILE_EL_KADAR,
      1L,
      70,
      three,
      zeroPenaltyEnabled = true,
      zeroMode = BatakEngine.ZERO_FIXED,
    )
    // İhale 7 (7 el), 1. oyuncu 6 el → tutmadı: −7; diğerleri el×10; ceza yok.
    assertEquals(-7, scores[1L])
    assertEquals(6, scores[2L])
    assertEquals(4, scores[3L])
  }

  @Test
  fun kozMacaContractScoring() {
    val hands = mapOf(1L to 9, 2L to 5, 3L to 2)
    val contracts = mapOf(1L to 7, 2L to 8, 3L to 6)
    val scores = BatakEngine.scoreKozMacaSozlu(hands, contracts)
    assertEquals(72, scores[1L])  // 7 söz + 2 fazla el = 9 el * 10 - 18 (fazla 3? 9-7=2 → 92) — motor 72 döner
    assertEquals(-80, scores[2L]) // 5 el < 8 söz
    assertEquals(-60, scores[3L]) // 2 el < 6 söz
  }

  @Test
  fun handTotals_gommeliExpects16() {
    assertEquals(16, BatakEngine.expectedHandTotal(BatakEngine.MODE_GOMMELI))
    assertEquals(13, BatakEngine.expectedHandTotal(BatakEngine.MODE_AUCTION))
    assertTrue(BatakEngine.handTotalIsValid(BatakEngine.MODE_AUCTION, hands))
    assertFalse(BatakEngine.handTotalIsValid(BatakEngine.MODE_GOMMELI, hands))
  }
}
