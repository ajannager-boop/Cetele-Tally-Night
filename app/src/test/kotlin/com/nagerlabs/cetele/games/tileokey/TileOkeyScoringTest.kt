package com.nagerlabs.cetele.games.tileokey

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
  fun classic_teamsPartnerDoesNotDropAndOpposingTeamDropsOnce() {
    // Takımlar {1,3} ve {2,4}; normal bitiş düşmesi 2, takım başına bir kez.
    val scores =
      TileOkeyScoring.scoreClassic(1L, TileOkeyScoring.CLASSIC_NORMAL, null, players, "2/4", true)
    assertEquals(mapOf(1L to 0, 2L to -1, 3L to 0, 4L to -1), scores)
    assertEquals(-2, (scores[2L] ?: 0) + (scores[4L] ?: 0))

    // Okeyle bitiş: rakip takım toplam −4 (kişi başı −2 değil, takım başına −4).
    val okey =
      TileOkeyScoring.scoreClassic(1L, TileOkeyScoring.CLASSIC_OK, null, players, "2/4", true)
    assertEquals(mapOf(1L to 0, 2L to -2, 3L to 0, 4L to -2), okey)
  }

  @Test
  fun classic_teamsIndicatorIsOnePerTeam() {
    // Gösterge 1'de: eşi 3 düşmez, rakip takım toplam −1 (toplam −2 değil).
    val scores =
      TileOkeyScoring.scoreClassic(null, TileOkeyScoring.CLASSIC_NORMAL, 1L, players, "2/4", true)
    assertEquals(mapOf(1L to 0, 2L to -1, 3L to 0, 4L to 0), scores)
    assertEquals(-1, (scores[2L] ?: 0) + (scores[4L] ?: 0))
  }

  @Test
  fun classic_teamsFinisherAndIndicatorSameTeam() {
    val scores =
      TileOkeyScoring.scoreClassic(
        finisherId = 3L,
        finishType = TileOkeyScoring.CLASSIC_OK,
        indicatorId = 1L,
        seatPlayerIds = players,
        dropProfile = "1/2",
        teams = true,
      )
    // Takımlar {1,3} ve {2,4}: bitirenin/gösterenin takımı hiç düşmez.
    // Rakip takım: bitiş −2 + gösterge −1 = toplam −3, iki eş arasında bölüşülür.
    assertEquals(mapOf(1L to 0, 2L to -2, 3L to 0, 4L to -1), scores)
  }

  @Test
  fun classic_legacyTeamScoringKeepsOldBehaviour() {
    // Eski oturumlar: bitirenin eşi de düşer, rakip takım iki kat yazar.
    val scores =
      TileOkeyScoring.scoreClassic(
        finisherId = 3L,
        finishType = TileOkeyScoring.CLASSIC_OK,
        indicatorId = 1L,
        seatPlayerIds = players,
        dropProfile = "1/2",
        teams = true,
        legacyTeamScoring = true,
      )
    assertEquals(mapOf(1L to -2, 2L to -3, 3L to 0, 4L to -3), scores)
  }

  @Test
  fun classic_dropProfileFallbackIsTwoFour() {
    assertEquals(2, TileOkeyScoring.classicBasePoints("2/4"))
    assertEquals(1, TileOkeyScoring.classicBasePoints("1/2"))
    assertEquals(3, TileOkeyScoring.classicBasePoints("custom:3"))
    // Eksik/bozuk profil sessizce 1/2'ye düşmez; varsayılan 2/4'tür.
    assertEquals(2, TileOkeyScoring.classicBasePoints(""))
    assertEquals(2, TileOkeyScoring.classicBasePoints("custom:"))
  }

  @Test
  fun classic_manualIndicatorPoints() {
    val scores =
      TileOkeyScoring.scoreClassic(
        finisherId = null,
        finishType = TileOkeyScoring.CLASSIC_NORMAL,
        indicatorId = 1L,
        seatPlayerIds = players,
        dropProfile = "2/4",
        teams = false,
        indicatorPoints = 3,
      )
    assertEquals(mapOf(1L to 0, 2L to -3, 3L to -3, 4L to -3), scores)
  }

  @Test
  fun okey101_twoJokersLeftChargePerJoker() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = mapOf(2L to TileOkeyScoring.STATUS_OPEN, 3L to TileOkeyScoring.STATUS_PAIRS),
        remainingByPlayerId = mapOf(2L to 10, 3L to 10),
        jokerLeftIds = emptySet(),
        playerIds = players,
        jokerCountByPlayerId = mapOf(2L to 2, 3L to 1),
      )
    assertEquals(10 + 202, scores[2L]) // kalan 10 + 2 okey × 101
    assertEquals(20 + 101, scores[3L]) // çift kalan 10×2 + 1 okey × 101

    // Sayı 2 ile sınırlıdır.
    val clamped =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = mapOf(2L to TileOkeyScoring.STATUS_OPEN),
        remainingByPlayerId = mapOf(2L to 0),
        jokerLeftIds = emptySet(),
        playerIds = players,
        jokerCountByPlayerId = mapOf(2L to 5),
      )
    assertEquals(202, clamped[2L])
  }

  @Test
  fun okey101_pairsNotOpenFlatByDefaultMultipliedAsHouseRule() {
    val status = mapOf(2L to TileOkeyScoring.STATUS_PAIRS_NOT_OPEN)
    // Varsayılan (yaygın): düz 202, çarpan uygulanmaz.
    val flat =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_OK,
        statusByPlayerId = status,
        remainingByPlayerId = emptyMap(),
        jokerLeftIds = emptySet(),
        playerIds = players,
      )
    assertEquals(202, flat[2L])
    assertEquals(404, flat[3L]) // hiç açamayan çarpanla 404

    // Ev kuralı seçeneği: 404 × çarpan.
    val multiplied =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_OK,
        statusByPlayerId = status,
        remainingByPlayerId = emptyMap(),
        jokerLeftIds = emptySet(),
        playerIds = players,
        pairsNotOpenFlat = false,
      )
    assertEquals(808, multiplied[2L])
  }

  @Test
  fun okey101_manualPoints() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = mapOf(2L to TileOkeyScoring.STATUS_OPEN),
        remainingByPlayerId = mapOf(2L to 10),
        jokerLeftIds = emptySet(),
        playerIds = players,
        jokerCountByPlayerId = mapOf(2L to 1),
        finisherPoints = 50,
        notOpenPoints = 100,
        jokerLeftPoints = 30,
      )
    assertEquals(mapOf(1L to -50, 2L to 40, 3L to 100, 4L to 100), scores)
  }

  @Test
  fun okey101_eldenPartnerZeroOption() {
    val scores =
      TileOkeyScoring.score101(
        finisherId = 1L,
        finishType = TileOkeyScoring.FINISH_ELDEN,
        statusByPlayerId = emptyMap(),
        remainingByPlayerId = emptyMap(),
        jokerLeftIds = emptySet(),
        playerIds = players,
        partnerId = 3L,
        eldenPartnerZero = true,
      )
    assertEquals(mapOf(1L to -202, 2L to 404, 3L to 0, 4L to 404), scores)
  }

  @Test
  fun okey101_deckOutRules() {
    val status = mapOf(1L to TileOkeyScoring.STATUS_OPEN)
    val remaining = mapOf(1L to 40)
    fun deckOut(rule: String) =
      TileOkeyScoring.score101(
        finisherId = null,
        finishType = TileOkeyScoring.FINISH_NORMAL,
        statusByPlayerId = status,
        remainingByPlayerId = remaining,
        jokerLeftIds = emptySet(),
        playerIds = players,
        deckOutRule = rule,
      )
    assertEquals(mapOf(1L to 40, 2L to 202, 3L to 202, 4L to 202), deckOut(TileOkeyScoring.DECK_OUT_FULL))
    assertEquals(mapOf(1L to 40, 2L to 101, 3L to 101, 4L to 101), deckOut(TileOkeyScoring.DECK_OUT_HALF))
    assertEquals(mapOf(1L to 0, 2L to 0, 3L to 0, 4L to 0), deckOut(TileOkeyScoring.DECK_OUT_CANCEL))
  }
}
