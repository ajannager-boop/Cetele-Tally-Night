package com.kutamerikano.app.games

import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.games.batak.BatakEngine
import com.kutamerikano.app.games.king.KingEngine
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutSpeakerOutcome
import com.kutamerikano.app.games.pisti.PistiEngine
import com.kutamerikano.app.games.tavla.TavlaEngine
import com.kutamerikano.app.games.tileokey.TileOkeyScoring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Taşma / crash guard sınır testleri: bozuk config ve aşırı girişler. */
class EngineBoundsTest {

  // ---- Küt ----

  @Test
  fun kut_evaluateScoreExpression_overflowRejected() {
    assertEquals(1_000_000, KutEngine.evaluateScoreExpression("1000000"))
    assertEquals(-1_000_000, KutEngine.evaluateScoreExpression("-1000000"))
    assertEquals(1_000_000, KutEngine.evaluateScoreExpression("500000+500000"))
    assertNull(KutEngine.evaluateScoreExpression("1000001"))
    assertNull(KutEngine.evaluateScoreExpression("2147483647+1"))
    assertNull(KutEngine.evaluateScoreExpression("999999999999999999999"))
    assertNull(KutEngine.evaluateScoreExpression("999999999+1"))
    assertNull(KutEngine.evaluateScoreExpression("-999999999999999999999+1"))
  }

  @Test
  fun kut_speakerPlayerId_extremeRoundIndex() {
    val seats = listOf(10L, 20L, 30L)
    assertEquals(10L, KutEngine.speakerPlayerId(seats, 10L, Int.MAX_VALUE))
    assertEquals(20L, KutEngine.speakerPlayerId(seats, 10L, Int.MAX_VALUE - 2))
    assertEquals(10L, KutEngine.speakerPlayerId(seats, 10L, 0))
    assertEquals(10L, KutEngine.speakerPlayerId(seats, 10L, -5))
    assertEquals(0L, KutEngine.speakerPlayerId(emptyList(), 10L, 3))
    // İlk konuşan listede yoksa ilk koltuktan başlanır.
    assertEquals(20L, KutEngine.speakerPlayerId(seats, 99L, 2))
  }

  @Test
  fun kut_configPointsClamped() {
    assertEquals(1000, KutEngine.resolveIslerPenaltyPoints(999_999))
    assertEquals(1000, KutEngine.resolveSpeakerBonusPoints(999_999))
    assertEquals(
      -1000,
      KutEngine.speakerBonusPoints(true, 999_999, KutSpeakerOutcome.FINISHED),
    )
  }

  // ---- King ----

  @Test
  fun king_buildSequence_nonPositivePlayerCount() {
    assertTrue(KingEngine.buildSequence(0).isEmpty())
    assertTrue(KingEngine.buildSequence(-3).isEmpty())
    assertEquals(20, KingEngine.buildSequence(4).size)
  }

  @Test
  fun king_scoresForCounts_clampsCounts() {
    val scores =
      KingEngine.scoresForCounts(KingEngine.EL, mapOf(1L to -2, 2L to 99, 3L to 5))
    assertEquals(0, scores[1L])
    assertEquals(13 * -50, scores[2L])
    assertEquals(5 * -50, scores[3L])
  }

  @Test
  fun king_sectionWithPoints_clampsConfig() {
    assertEquals(
      0,
      KingEngine.sectionWithPoints(KingEngine.EL, mapOf("kingElPoints" to "99999")).unitPoints,
    )
    assertEquals(
      -500,
      KingEngine.sectionWithPoints(KingEngine.EL, mapOf("kingElPoints" to "-99999")).unitPoints,
    )
    assertEquals(
      500,
      KingEngine.sectionWithPoints(KingEngine.KOZ, mapOf("kingKozPoints" to "99999")).unitPoints,
    )
    assertEquals(
      0,
      KingEngine.sectionWithPoints(KingEngine.KOZ, mapOf("kingKozPoints" to "-5")).unitPoints,
    )
  }

  // ---- Batak ----

  @Test
  fun batak_scoreTeamsHand_wrongPlayerCountDoesNotCrash() {
    val three =
      BatakEngine.scoreTeamsHand(
        profile = BatakEngine.PROFILE_EL_KADAR,
        bidderId = 1L,
        bidPoints = 90,
        elByPlayerId = mapOf(1L to 5, 2L to 4, 3L to 4),
        playerIdsSeatOrder = listOf(1L, 2L, 3L),
        zeroPenaltyEnabled = true,
      )
    assertEquals(mapOf(1L to 0, 2L to 0, 3L to 0), three)
    val five =
      BatakEngine.scoreTeamsHand(
        profile = BatakEngine.PROFILE_EL_KADAR,
        bidderId = 1L,
        bidPoints = 90,
        elByPlayerId = (1L..5L).associateWith { 2 },
        playerIdsSeatOrder = (1L..5L).toList(),
        zeroPenaltyEnabled = true,
      )
    assertTrue(five.values.all { it == 0 })
  }

  @Test
  fun batak_negativeZeroFixedPointsDoesNotReward() {
    val scores =
      BatakEngine.scoreHand(
        BatakEngine.MODE_AUCTION,
        BatakEngine.PROFILE_EL_KADAR,
        bidderId = 1L,
        bidPoints = 70,
        elByPlayerId = mapOf(1L to 7, 2L to 6, 3L to 0, 4L to 0),
        zeroPenaltyEnabled = true,
        zeroMode = BatakEngine.ZERO_FIXED,
        zeroFixedPoints = -100,
      )
    // Negatif sabit ceza ödüle dönmez: 0 el alan 0 yazar.
    assertEquals(0, scores[3L])
    assertEquals(0, scores[4L])
  }

  @Test
  fun batak_configPointsClamped() {
    val scores =
      BatakEngine.scoreHand(
        BatakEngine.MODE_AUCTION,
        BatakEngine.PROFILE_EL_KADAR,
        bidderId = 1L,
        bidPoints = 999_999,
        elByPlayerId = mapOf(1L to 7, 2L to 3, 3L to 3, 4L to 0),
        zeroPenaltyEnabled = false,
        othersPerTrick = 999_999,
      )
    assertEquals(3 * BatakEngine.MAX_OTHERS_PER_TRICK, scores[2L])
  }

  // ---- Pişti / Tavla ----

  @Test
  fun pisti_pointsFromConfig_clamped() {
    val points =
      PistiEngine.pointsFromConfig(
        mapOf("pistiPoints" to "99999", "pistiAcePoints" to "-5")
      )
    assertEquals(100, points.pisti)
    assertEquals(0, points.ace)
  }

  @Test
  fun tavla_pointsFromConfig_clamped() {
    val points =
      TavlaEngine.pointsFromConfig(
        mapOf("tavlaNormalPoints" to "99999", "tavlaMarsPoints" to "-1")
      )
    assertEquals(20, points.normal)
    assertEquals(0, points.mars)
    assertEquals(
      20 * 64,
      TavlaEngine.pointsFor(TavlaEngine.TYPE_NORMAL, 64, TavlaEngine.Points(normal = 99999)),
    )
  }

  // ---- Tile Okey ----

  @Test
  fun tileOkey_classicBasePoints_customClamped() {
    assertEquals(20, TileOkeyScoring.classicBasePoints("custom:99999"))
    assertEquals(1, TileOkeyScoring.classicBasePoints("custom:-5"))
    assertEquals(2, TileOkeyScoring.classicBasePoints("custom:abc"))
    assertEquals(3, TileOkeyScoring.classicBasePoints("custom:3"))
  }

  @Test
  fun tileOkey_scoreClassic_unknownFinisherAndIndicator() {
    val seats = listOf(1L, 2L, 3L, 4L)
    // Eşli: bitiren/gösteren listede yoksa kimse düşmez.
    val teams =
      TileOkeyScoring.scoreClassic(
        finisherId = 99L,
        finishType = TileOkeyScoring.CLASSIC_NORMAL,
        indicatorId = 98L,
        seatPlayerIds = seats,
        dropProfile = "2/4",
        teams = true,
      )
    assertTrue(teams.values.all { it == 0 })
    // Tekil: bilinmeyen gösteren ceza yazdırmaz, bitiren kuralı işler.
    val single =
      TileOkeyScoring.scoreClassic(
        finisherId = 1L,
        finishType = TileOkeyScoring.CLASSIC_NORMAL,
        indicatorId = 99L,
        seatPlayerIds = seats,
        dropProfile = "2/4",
        teams = false,
      )
    assertEquals(0, single[1L])
    assertEquals(-2, single[2L])
  }

  @Test
  fun tileOkey_score101_unknownFinisherAndOverflowClamps() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 99L,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId =
          mapOf(
            1L to TileOkeyScoring.STATUS_OPEN,
            2L to TileOkeyScoring.STATUS_NOT_OPEN,
          ),
        remainingByPlayerId = mapOf(1L to 999_999),
        jokerLeftIds = emptySet(),
        playerIds = listOf(1L, 2L),
        finisherPoints = 999_999,
        notOpenPoints = 999_999,
      )
    // Bitiren yok sayılır (x1); kalan taş ve açamayan puanı clamp'li.
    assertEquals(TileOkeyScoring.MAX_REMAINING, scores[1L])
    assertEquals(TileOkeyScoring.MAX_NOT_OPEN_POINTS, scores[2L])
  }

  // ---- GameDefinitions config sınırları ----

  @Test
  fun gameDefinitions_configValuesClamped() {
    val presets = GameDefinitions.decodePresetList("A|999999999,B|-999999999")
    assertEquals(1_000_000, presets[0].points)
    assertEquals(-1_000_000, presets[1].points)
    val penalty =
      GameDefinitions.penaltyPresets(GameType.OKEY_101, mapOf("penaltyPoints" to "99999"))
    assertTrue(penalty.all { it.points == 1000 })
    assertEquals(
      1000,
      GameDefinitions.expectedRounds(GameType.OKEY_101, mapOf("hands" to "99999")),
    )
  }
}
