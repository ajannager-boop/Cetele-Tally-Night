package com.kutamerikano.app.games.tileokey

import org.junit.Assert.assertEquals
import org.junit.Test

class TileOkeyScoringTest {

  private val players = listOf(1L, 2L, 3L, 4L)

  @Test
  fun okey101_normalFinish() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = mapOf(2L to TileOkeyScoring.STATUS_OPEN, 3L to TileOkeyScoring.STATUS_PAIRS),
        remainingByPlayerId = mapOf(2L to 23, 3L to 15),
        jokerLeftIds = emptySet(),
        playerIds = players,
      )
    assertEquals(mapOf(1L to -101, 2L to 23, 3L to 30, 4L to 202), scores)
  }

  @Test
  fun okey101_okeyFinishDoubles() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_OK,
        statusByPlayerId = mapOf(2L to TileOkeyScoring.STATUS_OPEN),
        remainingByPlayerId = mapOf(2L to 23),
        jokerLeftIds = setOf(2L),
        playerIds = players,
      )
    // bitiren -202, açan 23*2 + elde okey 101, açamayanlar 404
    assertEquals(mapOf(1L to -202, 2L to 147, 3L to 404, 4L to 404), scores)
  }

  @Test
  fun okey101_pairsOkFinishQuadruples() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 2L,
        finishType = TileOkeyScoring.FINISH_PAIRS_OK,
        statusByPlayerId = mapOf(1L to TileOkeyScoring.STATUS_PAIRS),
        remainingByPlayerId = mapOf(1L to 10),
        jokerLeftIds = emptySet(),
        playerIds = players,
      )
    assertEquals(-404, scores[2L])
    assertEquals(80, scores[1L]) // 10 * 2 (çift) * 4
    assertEquals(808, scores[3L])
  }

  @Test
  fun okey101_eldenEveryoneElse404() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_ELDEN,
        statusByPlayerId = emptyMap(),
        remainingByPlayerId = emptyMap(),
        jokerLeftIds = emptySet(),
        playerIds = players,
      )
    assertEquals(mapOf(1L to -202, 2L to 404, 3L to 404, 4L to 404), scores)
  }

  @Test
  fun okey101_eldenSoftPairsNotOpenAndJokerLeft() {
    val status =
      mapOf(
        2L to TileOkeyScoring.STATUS_OPEN,
        3L to TileOkeyScoring.STATUS_OPEN,
        4L to TileOkeyScoring.STATUS_PAIRS_NOT_OPEN,
      )
    val remaining = mapOf(2L to 10, 3L to 10)
    val soft =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_ELDEN,
        statusByPlayerId = status,
        remainingByPlayerId = remaining,
        jokerLeftIds = setOf(2L),
        playerIds = players,
        partnerId = 3L,
        kafaSoft = true,
      )
    assertEquals(-202, soft[1L])
    assertEquals(111, soft[2L]) // kalan 10 ×1 + elde okey 101
    assertEquals(10, soft[3L])
    assertEquals(404, soft[4L]) // yumuşatma açamayanı kötüleştirmez (önceden 808'di)

    val hard =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_ELDEN,
        statusByPlayerId = status,
        remainingByPlayerId = remaining,
        jokerLeftIds = setOf(2L),
        playerIds = players,
        partnerId = 3L,
        kafaSoft = false,
      )
    assertEquals(505, hard[2L]) // elden düz 404 + elde okey 101
    assertEquals(404, hard[4L])
  }

  @Test
  fun okey101_noFinisherBaseScoring() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = null,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = mapOf(1L to TileOkeyScoring.STATUS_OPEN),
        remainingByPlayerId = mapOf(1L to 40),
        jokerLeftIds = emptySet(),
        playerIds = players,
      )
    assertEquals(mapOf(1L to 40, 2L to 202, 3L to 202, 4L to 202), scores)
  }

  @Test
  fun classic_normalAndIndicator() {
    val scores =
      TileOkeyScoring.scoreClassic(
        finisherId = 1L,
        finishType = TileOkeyScoring.CLASSIC_NORMAL,
        indicatorId = 2L,
        seatPlayerIds = players,
        dropProfile = "2/4",
        teams = false,
      )
    // bitiren 0; gösteren yalnız bitiş düşüşü; diğerleri -2-1
    assertEquals(mapOf(1L to -1, 2L to -2, 3L to -3, 4L to -3), scores)
  }

  @Test
  fun classic_pairsOkAndNoFinisher() {
    val pairsOk =
      TileOkeyScoring.scoreClassic(1L, TileOkeyScoring.CLASSIC_PAIRS_OK, null, players, "2/4", false)
    assertEquals(mapOf(1L to 0, 2L to -8, 3L to -8, 4L to -8), pairsOk)
    val noFinisher =
      TileOkeyScoring.scoreClassic(null, TileOkeyScoring.CLASSIC_NORMAL, 3L, players, "1/2", false)
    assertEquals(mapOf(1L to -1, 2L to -1, 3L to 0, 4L to -1), noFinisher)
  }

  @Test
  fun classic_teamsIndicatorOnlyOpponentsLose() {
    val scores =
      TileOkeyScoring.scoreClassic(
        finisherId = 3L,
        finishType = TileOkeyScoring.CLASSIC_OK,
        indicatorId = 1L,
        seatPlayerIds = players,
        dropProfile = "1/2",
        teams = true,
      )
    // takimlar: {1,3} ve {2,4}; bitiren 3 (takim arkadasi 1 kendini gosterdi: -1 yok)
    // 1: gosteren, bitiren degil -> -2 (okey bitis 1*2); 2: -2-1; 4: -2-1
    assertEquals(mapOf(1L to -2, 2L to -3, 3L to 0, 4L to -3), scores)
  }
}
