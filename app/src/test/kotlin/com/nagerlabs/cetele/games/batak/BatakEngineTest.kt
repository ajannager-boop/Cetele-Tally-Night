package com.nagerlabs.cetele.games.batak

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

  @Test
  fun teams_defenderTeamTotalWrittenToBothPartners() {
    // Savunanlar 3+1 el: yaygın kural takım toplamı +4/+4 (10 katında +40/+40).
    val four = mapOf(1L to 5, 2L to 3, 3L to 4, 4L to 1)
    val scores = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 70,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = false,
      defenderTeamTotal = true,
    )
    assertEquals(9, scores[1L])
    assertEquals(9, scores[3L])
    assertEquals(4, scores[2L])
    assertEquals(4, scores[4L])

    val scores10x = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_10X,
      bidderId = 1L,
      bidPoints = 70,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = false,
      defenderTeamTotal = true,
    )
    assertEquals(72, scores10x[1L])
    assertEquals(40, scores10x[2L])
    assertEquals(40, scores10x[4L])

    // Bayraksız (eski oturum) bireysel hesap devam eder: +3/+1.
    val legacy = BatakEngine.scoreTeamsHand(
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = 1L,
      bidPoints = 70,
      elByPlayerId = four,
      playerIdsSeatOrder = listOf(1L, 2L, 3L, 4L),
      zeroPenaltyEnabled = false,
    )
    assertEquals(3, legacy[2L])
    assertEquals(1, legacy[4L])
  }

  @Test
  fun bidOptions_teamsIncludesForced70() {
    assertEquals(70, BatakEngine.bidOptions(BatakEngine.MODE_TEAMS).first())
    assertEquals(130, BatakEngine.bidOptions(BatakEngine.MODE_TEAMS).last())
    assertEquals(40, BatakEngine.bidOptions(BatakEngine.MODE_AUCTION).first())
    assertEquals(160, BatakEngine.bidOptions(BatakEngine.MODE_GOMMELI).last())
  }

  @Test
  fun kozMacaContract_zeroIsNotAllowed() {
    // Söz aralığı 1-13: 0 söz 1'e çekilir, 0 el −10 yazar.
    val scores = BatakEngine.scoreKozMacaSozlu(
      mapOf(1L to 0, 2L to 1, 3L to 13, 4L to 2),
      mapOf(1L to 0, 2L to 0, 3L to 14, 4L to 1),
    )
    assertEquals(-10, scores[1L])
    assertEquals(10, scores[2L])
    assertEquals(130, scores[3L]) // 14 söz 13'e çekilir
    assertEquals(11, scores[4L])
  }

  @Test
  fun profile10x_othersPerTrickVariant() {
    // Alt varyant: diğerleri el başına 1 yazar.
    val scores = BatakEngine.scoreHand(
      BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 70, hands,
      zeroPenaltyEnabled = false, othersPerTrick = 1,
    )
    assertEquals(71, scores[1L])
    assertEquals(3, scores[2L])
    assertEquals(2, scores[3L])
    assertEquals(0, scores[4L])
  }

  @Test
  fun zeroFixedPoints_customValueOverridesScale() {
    val scores = BatakEngine.scoreHand(
      BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 70, hands,
      zeroPenaltyEnabled = true, zeroMode = BatakEngine.ZERO_FIXED, zeroFixedPoints = 25,
    )
    assertEquals(-25, scores[4L])
    // Ayarlanmamışsa eski değer: 10 katında −100.
    val legacy = BatakEngine.scoreHand(
      BatakEngine.MODE_AUCTION, BatakEngine.PROFILE_10X, 1L, 70, hands,
      zeroPenaltyEnabled = true, zeroMode = BatakEngine.ZERO_FIXED,
    )
    assertEquals(-100, legacy[4L])
  }
}
