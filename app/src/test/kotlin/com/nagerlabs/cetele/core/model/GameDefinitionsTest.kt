package com.nagerlabs.cetele.core.model

import com.nagerlabs.cetele.games.king.KingEngine
import com.nagerlabs.cetele.games.tileokey.TileOkeyScoring
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDefinitionsTest {

  @Test
  fun playerCounts_kingExactlyFour() {
    assertTrue(GameDefinitions.playerCountValid(GameType.KING, emptyMap(), 4))
    assertFalse(GameDefinitions.playerCountValid(GameType.KING, emptyMap(), 3))
  }

  @Test
  fun playerCounts_batakModes() {
    assertTrue(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "esli"), 4))
    assertFalse(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "esli"), 3))
    // Koz maça ve ihaleli 4 kişi; 3 kişilik biçim gömmelidir.
    assertTrue(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "koz_maca"), 4))
    assertFalse(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "koz_maca"), 3))
    assertFalse(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "ihale"), 3))
    assertTrue(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "ihale"), 4))
    assertTrue(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "gommeli"), 3))
    assertFalse(GameDefinitions.playerCountValid(GameType.BATAK, mapOf("mode" to "gommeli"), 4))
    assertEquals(4, GameDefinitions.minPlayers(GameType.BATAK, mapOf("mode" to "koz_maca")))
    assertEquals(3, GameDefinitions.maxPlayers(GameType.BATAK, mapOf("mode" to "gommeli")))
  }

  @Test
  fun playerCounts_customRangeFromConfig() {
    val config = mapOf("minP" to "2", "maxP" to "6")
    assertTrue(GameDefinitions.playerCountValid(GameType.CUSTOM, config, 2))
    assertTrue(GameDefinitions.playerCountValid(GameType.CUSTOM, config, 6))
    assertFalse(GameDefinitions.playerCountValid(GameType.CUSTOM, config, 7))
  }

  @Test
  fun setupCounts_anyModeCountsValidAtPlayerStep() {
    // İki adımlı kurulum 1. adım: mod henüz seçilmediğinden bir modla
    // oynanabilen her sayı geçerli (gömmeli/eşli erişilebilir kalır).
    assertEquals(listOf(4), GameDefinitions.setupValidPlayerCounts(GameType.KING, emptyMap()))
    assertEquals(listOf(3, 4), GameDefinitions.setupValidPlayerCounts(GameType.BATAK, emptyMap()))
    assertEquals(listOf(2, 4), GameDefinitions.setupValidPlayerCounts(GameType.PISTI, emptyMap()))
    assertEquals(listOf(2), GameDefinitions.setupValidPlayerCounts(GameType.TAVLA, emptyMap()))
    assertEquals(
      listOf(2, 3, 4),
      GameDefinitions.setupValidPlayerCounts(GameType.OKEY_101, emptyMap()),
    )
    assertEquals(
      listOf(2, 3, 4, 5, 6),
      GameDefinitions.setupValidPlayerCounts(
        GameType.CUSTOM,
        mapOf("minP" to "2", "maxP" to "6"),
      ),
    )
  }

  @Test
  fun configForPlayerCount_alignsModeWithCount() {
    // Batak: 3 kişi gömmeli, 4 kişi gömmeli olamaz.
    assertEquals(
      "gommeli",
      GameDefinitions.configForPlayerCount(GameType.BATAK, mapOf("mode" to "ihale"), 3)["mode"],
    )
    assertEquals(
      "ihale",
      GameDefinitions.configForPlayerCount(GameType.BATAK, mapOf("mode" to "gommeli"), 4)["mode"],
    )
    // Sayıya uyan seçim korunur.
    assertEquals(
      "koz_maca",
      GameDefinitions.configForPlayerCount(GameType.BATAK, mapOf("mode" to "koz_maca"), 4)["mode"],
    )
    // Pişti: 4 kişi eşli, 2 kişi tekli.
    assertEquals(
      "teams",
      GameDefinitions.configForPlayerCount(GameType.PISTI, mapOf("mode" to "single"), 4)["mode"],
    )
    assertEquals(
      "single",
      GameDefinitions.configForPlayerCount(GameType.PISTI, mapOf("mode" to "teams"), 2)["mode"],
    )
    // Okey: 4'ten az kişide eşli tekliye döner, 4 kişide seçim korunur.
    assertEquals(
      "single",
      GameDefinitions.configForPlayerCount(GameType.OKEY_101, mapOf("mode" to "teams"), 3)["mode"],
    )
    assertEquals(
      "teams",
      GameDefinitions.configForPlayerCount(GameType.OKEY_101, mapOf("mode" to "teams"), 4)["mode"],
    )
    // Uyumlanan config oyuncu sayısıyla geçerli olmalı.
    listOf(GameType.BATAK, GameType.PISTI, GameType.OKEY_101, GameType.OKEY_CLASSIC).forEach { type ->
      GameDefinitions.setupValidPlayerCounts(type, emptyMap()).forEach { count ->
        val aligned =
          GameDefinitions.configForPlayerCount(type, mapOf("mode" to "teams"), count)
        assertTrue(
          "$type $count",
          GameDefinitions.playerCountValid(type, aligned, count),
        )
      }
    }
  }

  @Test
  fun winners_101LastOneLoses() {
    val totals = mapOf(1L to 100, 2L to 250, 3L to 80, 4L to 120)
    val winners =
      GameDefinitions.winners(GameType.OKEY_101, mapOf("mode" to "single", "lossRule" to "last1"), listOf(1L, 2L, 3L, 4L), totals)
    assertEquals(setOf(1L, 3L, 4L), winners)
  }

  @Test
  fun winners_101LastTwoLose() {
    val totals = mapOf(1L to 100, 2L to 250, 3L to 80, 4L to 120)
    val winners =
      GameDefinitions.winners(GameType.OKEY_101, mapOf("mode" to "single", "lossRule" to "last2"), listOf(1L, 2L, 3L, 4L), totals)
    assertEquals(setOf(1L, 3L), winners)
  }

  @Test
  fun winners_101AllEqualNoWinner() {
    // Takımsız 101'de herkes eşitse (202-202) kazanan yoktur: boş küme.
    // Sonuç başlığı bunu beraberlik sayar; istatistikte galibiyet yazılmaz
    // (wins sayımı "id in winners" ile yapılır, boş kümede kimse sayılmaz).
    val totals = mapOf(1L to 202, 2L to 202)
    assertEquals(
      emptySet<Long>(),
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last1"),
        listOf(1L, 2L),
        totals,
      ),
    )
    assertEquals(
      emptySet<Long>(),
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last2"),
        listOf(1L, 2L),
        totals,
      ),
    )
    // Dört oyuncu da eşitse yine boş.
    assertEquals(
      emptySet<Long>(),
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last1"),
        listOf(1L, 2L, 3L, 4L),
        mapOf(1L to 202, 2L to 202, 3L to 202, 4L to 202),
      ),
    )
  }

  @Test
  fun winners_teamsBySeatParity() {
    // Team 0 = seats 0,2 (ids 1,3); Team 1 = seats 1,3 (ids 2,4). Batak high wins.
    val totals = mapOf(1L to 50, 2L to 10, 3L to 60, 4L to 20)
    val winners =
      GameDefinitions.winners(GameType.BATAK, mapOf("mode" to "esli"), listOf(1L, 2L, 3L, 4L), totals)
    assertEquals(setOf(1L, 3L), winners)
  }

  @Test
  fun winners_highestForKingTieAllowed() {
    // King'de en yüksek toplam kazanır (0 ve üzeri "çıktı"); eşitlikte birden fazla kazanan olabilir.
    val totals = mapOf(1L to -100, 2L to -100, 3L to 60, 4L to 60)
    val winners = GameDefinitions.winners(GameType.KING, emptyMap(), listOf(1L, 2L, 3L, 4L), totals)
    assertEquals(setOf(3L, 4L), winners)
    assertEquals(listOf(4L, 3L, 2L, 1L), GameDefinitions.ranking(GameType.KING, emptyMap(), listOf(1L, 2L, 3L, 4L), totals))
  }

  @Test
  fun penaltyPresets_101Values() {
    val presets = GameDefinitions.penaltyPresets(GameType.OKEY_101, emptyMap())
    assertEquals(listOf(101, 101, 101, 101), presets.map { it.points })
  }

  @Test
  fun presetEncodeDecode_roundTrip() {
    val presets =
      listOf(
        PenaltyPreset("custom_preset", "Bonus", 50),
        PenaltyPreset("custom_preset", "Ceza", -10),
      )
    val decoded = GameDefinitions.decodePresetList(GameDefinitions.encodePresetList(presets))
    assertEquals(listOf("Bonus" to 50, "Ceza" to -10), decoded.map { it.label to it.points })
  }

  @Test
  fun okey101_defaultsIncludePenaltyPointsAndKafaOff() {
    val defs = GameDefinitions.defaultsFor(GameType.OKEY_101)
    assertEquals("101", defs["penaltyPoints"])
    assertEquals("off", defs["kafa"])
    // Yeni oyun varsayılanları: çift açamadım düz 202, manuel puanlar yaygın değerler.
    assertEquals("flat", defs["pairsNotOpenRule"])
    assertEquals("penalty", defs["eldenPartner"])
    assertEquals("full", defs["deckOutRule"])
    assertEquals("101", defs["finisherPoints"])
    assertEquals("202", defs["notOpenPoints"])
    assertEquals("101", defs["jokerLeftPoints"])
    val presets = GameDefinitions.penaltyPresets(GameType.OKEY_101, defs)
    assertEquals(4, presets.size)
    assertTrue(presets.all { it.points == 101 })
    assertEquals(
      listOf("islek_tas", "okey_atma", "geri_toplama", "okey_alinmasi"),
      presets.map { it.typeKey },
    )
  }

  @Test
  fun king_defaultsIncludeFixedModeAndIgnoredRule() {
    val defs = GameDefinitions.defaultsFor(GameType.KING)
    // Yeni oyun varsayılanı seçimli (dejenere); sabit sıra seçenek olarak kalır.
    assertEquals("choice", defs["kingMode"])
    assertEquals("ignored", defs["kingMadeRule"])
    assertEquals("on", defs["kingFirstFourPenalty"])
    assertEquals("minus10", defs["kingBatanRule"])
    assertEquals("-50", defs["kingElPoints"])
    assertEquals("-320", defs["kingRifkiPoints"])
    assertEquals("50", defs["kingKozPoints"])
  }

  @Test
  fun classic_defaultsRaceToZero() {
    val defs = GameDefinitions.defaultsFor(GameType.OKEY_CLASSIC)
    assertEquals("race", defs["endMode"])
    assertEquals("20", defs["endValue"])
    assertEquals("20", defs["startPoints"])
    assertEquals("2/4", defs["dropProfile"])
    assertEquals("2", defs["dropBase"])
    assertEquals("team", defs["teamScoring"])
    assertEquals("1", defs["indicatorPoints"])
    assertEquals(0, GameDefinitions.expectedRounds(GameType.OKEY_CLASSIC, defs))
  }

  @Test
  fun batak_defaultsIncludeZeroModeAndSozluKozMaca() {
    val defs = GameDefinitions.defaultsFor(GameType.BATAK)
    assertEquals("bid", defs["zeroMode"])
    assertEquals("on", defs["kozSoz"])
    // 3+ fazla cezası yeni oyunlarda açık; maç varsayılanı 11 dağıtım;
    // eşli savunan takım toplamı bayrağı yalnız yeni oyunlarda.
    assertEquals("on", defs["kozOver"])
    assertEquals("hands", defs["endMode"])
    assertEquals("11", defs["endValue"])
    assertEquals("team", defs["teamDefenderScoring"])
    assertEquals(11, GameDefinitions.expectedRounds(GameType.BATAK, defs))
  }

  @Test
  fun tavla_defaultsTraditional() {
    // Yeni oyun varsayılanı geleneksel: küp/katmerli/Crawford kapalı.
    val defs = GameDefinitions.defaultsFor(GameType.TAVLA)
    assertEquals("traditional", defs["tavlaPreset"])
    assertEquals("off", defs["cube"])
    assertEquals("off", defs["katmerli"])
    assertEquals("off", defs["crawford"])
    assertEquals("1", defs["tavlaNormalPoints"])
    assertEquals("2", defs["tavlaMarsPoints"])
    assertEquals("3", defs["tavlaKatmerliPoints"])
    // 1 puanlık tek oyun hedefi ve hedefsiz oturum desteklenir.
    assertEquals(1, GameDefinitions.targetPoints(GameType.TAVLA, defs + ("endValue" to "1")))
    assertEquals(
      0,
      GameDefinitions.targetPoints(GameType.TAVLA, defs + ("endMode" to "free")),
    )
    assertEquals(
      0,
      GameDefinitions.expectedRounds(GameType.TAVLA, defs + ("endMode" to "free")),
    )
  }

  @Test
  fun pisti_defaultsIncludeManualPoints() {
    val defs = GameDefinitions.defaultsFor(GameType.PISTI)
    assertEquals("10", defs["pistiPoints"])
    assertEquals("20", defs["pistiValePoints"])
    assertEquals("1", defs["pistiAcePoints"])
    assertEquals("1", defs["pistiJackPoints"])
    assertEquals("2", defs["pistiSinek2Points"])
    assertEquals("3", defs["pistiKaro10Points"])
    assertEquals("3", defs["pistiMostCardsPoints"])
  }

  @Test
  fun king_choiceRightsAndAvailability() {
    val played = listOf(0 to "el", 0 to "kupa", 0 to "erkek", 1 to "kiz", 1 to "rifki", 1 to "soniki")
    val rights = KingEngine.choiceRightsRemaining(played, 4)
    assertEquals(0 to 2, rights[0])
    assertEquals(0 to 2, rights[1])
    val available = KingEngine.choiceAvailableSections(0, played, 4)
    assertEquals(1, available.count { it.key == "koz" })
    assertTrue(available.any { it.key == "koz" })
    // İlk 4 elde koz yok; 0. el seçen (0 numaralı) ilk cezayı aldı → kalan 5 ceza bölümü.
    val firstHandAvailable = KingEngine.choiceAvailableSections(0, played, 0)
    assertEquals(3, firstHandAvailable.size)
    assertTrue(firstHandAvailable.none { it.key == "koz" })
  }

  @Test
  fun okey101Scoring_partnerZeroAndKafaSoft() {
    val players = listOf(1L, 2L, 3L, 4L)
    val status = mapOf(1L to "open", 2L to "open", 3L to "open", 4L to "open")
    val remaining = mapOf(1L to 10, 2L to 10, 3L to 10, 4L to 10)
    val partnerZero =
      TileOkeyScoring.score101(1L, TileOkeyScoring.FINISH_NORMAL, status, remaining, emptySet(), players, partnerId = 3L)
    // Bitiren -101; eş 0; diğerleri kalan toplamı.
    assertEquals(-101, partnerZero[1L])
    assertEquals(0, partnerZero[3L])
    assertEquals(10, partnerZero[2L])
    assertEquals(10, partnerZero[4L])

    val kafa =
      TileOkeyScoring.score101(
        1L,
        TileOkeyScoring.FINISH_ELDEN,
        status,
        remaining,
        emptySet(),
        players,
        partnerId = 3L,
        kafaSoft = true,
      )
    // Elden bitiş: kafa yumuşatma devre dışı bırakıldı; bitiren -202 (2×101), diğerleri -404.
    assertEquals(-202, kafa[1L])
    assertEquals(10, kafa[2L])
    assertEquals(10, kafa[4L])
    // Kafa yumuşatma açıkken diğerleri 202×1 olur.
    val kafaSoftOpen =
      TileOkeyScoring.score101(
        1L,
        TileOkeyScoring.FINISH_ELDEN,
        status,
        remaining,
        emptySet(),
        players,
        partnerId = 3L,
        kafaSoft = true,
      )
    assertEquals(10, kafaSoftOpen[2L])
    assertEquals(10, kafaSoftOpen[4L])
  }

  @Test
  fun targetReached_highAndLow() {
    assertTrue(
      GameDefinitions.targetReached(GameType.PISTI, mapOf("endMode" to "target", "endValue" to "101"), mapOf(1L to 101))
    )
    assertFalse(
      GameDefinitions.targetReached(GameType.PISTI, mapOf("endMode" to "target", "endValue" to "101"), mapOf(1L to 100))
    )
  }

  @Test
  fun winners_teamsTieBothTeamsWin() {
    // Team 0 = 50+60 = 110, Team 1 = 55+55 = 110 → iki takım da kazanan.
    val totals = mapOf(1L to 50, 2L to 55, 3L to 60, 4L to 55)
    val winners =
      GameDefinitions.winners(GameType.BATAK, mapOf("mode" to "esli"), listOf(1L, 2L, 3L, 4L), totals)
    assertEquals(setOf(1L, 2L, 3L, 4L), winners)
  }

  @Test
  fun winners_teamsLowTieBothTeamsWin() {
    // 101 eşli: düşük takım kazanır; takım toplamları eşitse hepsi kazanan.
    val totals = mapOf(1L to 100, 2L to 90, 3L to 50, 4L to 60)
    val winners =
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "teams"),
        listOf(1L, 2L, 3L, 4L),
        totals,
      )
    assertEquals(setOf(1L, 2L, 3L, 4L), winners)
  }

  @Test
  fun winners_101LoserBoundaryTieExpandsLast1() {
    // En yüksekte iki oyuncu eşit: ikisi de kaybeden, kazananlar diğerleri.
    val totals = mapOf(1L to 250, 2L to 250, 3L to 80, 4L to 100)
    val winners =
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last1"),
        listOf(1L, 2L, 3L, 4L),
        totals,
      )
    assertEquals(setOf(3L, 4L), winners)
  }

  @Test
  fun winners_101LoserBoundaryTieExpandsLast2() {
    // last2 sınırı 120; 120'deki iki oyuncu da kaybeden tarafında.
    val totals = mapOf(1L to 250, 2L to 120, 3L to 120, 4L to 80)
    val winners =
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last2"),
        listOf(1L, 2L, 3L, 4L),
        totals,
      )
    assertEquals(setOf(4L), winners)
  }

  @Test
  fun winners_101AllEqualNoWinners() {
    val totals = mapOf(1L to 100, 2L to 100, 3L to 100, 4L to 100)
    val winners =
      GameDefinitions.winners(
        GameType.OKEY_101,
        mapOf("mode" to "single", "lossRule" to "last1"),
        listOf(1L, 2L, 3L, 4L),
        totals,
      )
    assertEquals(emptySet<Long>(), winners)
  }

  @Test
  fun targetReached_customLowEndsOnlyWhenTargetExceeded() {
    val config = mapOf("winnerHigh" to "false", "endMode" to "target", "endValue" to "101")
    // Başlangıçta (0) ve hedefe tam eşitken oyun bitmez.
    assertFalse(GameDefinitions.targetReached(GameType.CUSTOM, config, mapOf(1L to 0, 2L to 0)))
    assertFalse(GameDefinitions.targetReached(GameType.CUSTOM, config, mapOf(1L to 101, 2L to 40)))
    // Bir oyuncu hedefi aşınca biter.
    assertTrue(GameDefinitions.targetReached(GameType.CUSTOM, config, mapOf(1L to 102, 2L to 40)))
    // En düşük kazanır.
    assertEquals(
      setOf(2L),
      GameDefinitions.winners(GameType.CUSTOM, config, listOf(1L, 2L), mapOf(1L to 102, 2L to 40)),
    )
  }

  @Test
  fun isTiedAtTarget_highDirection() {
    val config = mapOf("mode" to "single", "endMode" to "target", "endValue" to "101")
    val seats = listOf(1L, 2L, 3L)
    assertTrue(
      GameDefinitions.isTiedAtTarget(GameType.PISTI, config, seats, mapOf(1L to 120, 2L to 120, 3L to 50))
    )
    assertFalse(
      GameDefinitions.isTiedAtTarget(GameType.PISTI, config, seats, mapOf(1L to 120, 2L to 110, 3L to 50))
    )
    // Hedefe ulaşılmadıysa beraberlik sayılmaz.
    assertFalse(
      GameDefinitions.isTiedAtTarget(GameType.PISTI, config, seats, mapOf(1L to 90, 2L to 90, 3L to 50))
    )
  }

  @Test
  fun isTiedAtTarget_lowDirection() {
    val config = mapOf("winnerHigh" to "false", "endMode" to "target", "endValue" to "101")
    val seats = listOf(1L, 2L, 3L)
    // Hedef aşıldı ve en düşük paylaşılıyor → bir el daha.
    assertTrue(
      GameDefinitions.isTiedAtTarget(GameType.CUSTOM, config, seats, mapOf(1L to 150, 2L to 40, 3L to 40))
    )
    // En düşük tek kişide → oyun biter.
    assertFalse(
      GameDefinitions.isTiedAtTarget(GameType.CUSTOM, config, seats, mapOf(1L to 150, 2L to 40, 3L to 60))
    )
    // Hedef aşılmadıysa en düşük eşitliği oyunu uzatmaz.
    assertFalse(
      GameDefinitions.isTiedAtTarget(GameType.CUSTOM, config, seats, mapOf(1L to 90, 2L to 40, 3L to 40))
    )
  }

  @Test
  fun isTiedAtTarget_teamsUsesTeamTotals() {
    // Takım toplamları eşit ve hedef üstünde → beraberlik.
    val config = mapOf("mode" to "esli", "endMode" to "target", "endValue" to "101")
    val seats = listOf(1L, 2L, 3L, 4L)
    assertTrue(
      GameDefinitions.isTiedAtTarget(
        GameType.BATAK,
        config,
        seats,
        mapOf(1L to 60, 2L to 55, 3L to 50, 4L to 55),
      )
    )
    assertFalse(
      GameDefinitions.isTiedAtTarget(
        GameType.BATAK,
        config,
        seats,
        mapOf(1L to 60, 2L to 55, 3L to 51, 4L to 55),
      )
    )
  }

  @Test
  fun winners_kingMadeIgnored_kingMakerWinsDespiteTotals() {
    // "ignored": koz eli yazılmaz, toplamlar ara toplamdır; King yapan
    // geride olsa bile kazanan odur.
    val config =
      mapOf(
        "kingMadeRule" to "ignored",
        GameDefinitions.KEY_KING_MADE_WINNER to "2",
      )
    val totals = mapOf(1L to -400, 2L to -2170, 3L to 100, 4L to 300)
    assertEquals(
      setOf(2L),
      GameDefinitions.winners(GameType.KING, config, listOf(1L, 2L, 3L, 4L), totals),
    )
  }

  @Test
  fun winners_kingMadeCounted_kingMakerWinsDespiteTotals() {
    // "counted": koz puanı yazılır ama kazanan yine King yapan oyuncudur.
    val config =
      mapOf(
        "kingMadeRule" to "counted",
        GameDefinitions.KEY_KING_MADE_WINNER to "3",
      )
    val totals = mapOf(1L to 650, 2L to -200, 3L to -100, 4L to -350)
    assertEquals(
      setOf(3L),
      GameDefinitions.winners(GameType.KING, config, listOf(1L, 2L, 3L, 4L), totals),
    )
  }

  @Test
  fun winners_kingCelebrateOrUndone_noOverride() {
    // Celebrate'de meta yazılmaz; undo sonrası meta temizlenir. İki durumda
    // da kazanan toplamlardan hesaplanır (en yüksek).
    val totals = mapOf(1L to -400, 2L to -2170, 3L to 100, 4L to 300)
    val celebrate = mapOf("kingMadeRule" to "celebrate")
    assertEquals(
      setOf(4L),
      GameDefinitions.winners(GameType.KING, celebrate, listOf(1L, 2L, 3L, 4L), totals),
    )
    val undone = mapOf("kingMadeRule" to "ignored")
    assertEquals(
      setOf(4L),
      GameDefinitions.winners(GameType.KING, undone, listOf(1L, 2L, 3L, 4L), totals),
    )
    // Meta'daki oyuncu oturumda yoksa (bozuk/eski veri) override uygulanmaz.
    val stale =
      mapOf(GameDefinitions.KEY_KING_MADE_WINNER to "99")
    assertEquals(
      setOf(4L),
      GameDefinitions.winners(GameType.KING, stale, listOf(1L, 2L, 3L, 4L), totals),
    )
  }
}
