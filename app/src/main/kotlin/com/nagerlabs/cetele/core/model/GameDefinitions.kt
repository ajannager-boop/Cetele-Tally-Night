package com.nagerlabs.cetele.core.model

import com.nagerlabs.cetele.games.batak.BatakEngine
import com.nagerlabs.cetele.games.king.KingEngine

/** Oyun içi ceza hazır tuşu: (typeKey, puan). Etiket arayüzde typeKey üzerinden yerelleştirilir. */
data class PenaltyPreset(val typeKey: String, val label: String, val points: Int)

object GameDefinitions {

  const val KEY_FIRST_SPEAKER = "firstSpeaker"

  /**
   * King Tek Başına ile erken biten oturumda kazanan oyuncunun id'si.
   * Oturum config'inde saklanır (eski oturumlar/yedekler anahtarsız açılır,
   * şema değişikliği gerekmez); rövanşta taşınmaz.
   */
  const val KEY_KING_MADE_WINNER = "kingMadeWinnerId"

  fun defaultsFor(type: GameType): Map<String, String> =
    when (type) {
      GameType.KING ->
        mapOf(
          "threshold" to "10",
          // Yaygın oynanış seçimli (dejenere); sabit sıra seçenek olarak kalır.
          // Anahtarı taşımayan eski oturumlar sabit sırayla açılır.
          "kingMode" to KingEngine.MODE_CHOICE,
          "kingMadeRule" to "ignored",
          // İlk 4 el yalnızca ceza: anlaşmaya göre; varsayılan açık,
          // kurulumda kapatılabilir. Anahtarsız eski oturumlarda açıktır.
          "kingFirstFourPenalty" to "on",
          // Batan sınırı yaygın uygulamada −10 ve altı; anahtarsız eski
          // oturumlarda eski sınır (0'ın altı) geçerlidir.
          "kingBatanRule" to KingEngine.BATAN_MINUS_TEN,
          // Manuel puan ayarları (yaygın değerler varsayılan)
          "kingElPoints" to "-50",
          "kingKupaPoints" to "-30",
          "kingErkekPoints" to "-60",
          "kingKizPoints" to "-100",
          "kingRifkiPoints" to "-320",
          "kingSonIkiPoints" to "-180",
          "kingKozPoints" to "50",
        )
      GameType.OKEY_101 ->
        mapOf(
          "hands" to "5",
          "mode" to "single",
          "lossRule" to "last1",
          "penaltyPoints" to "101",
          "kafa" to "off",
          // Yeni varsayılanlar yalnız yeni oyunlara uygulanır; bu anahtarları
          // taşımayan eski oturumlar/yedekler eski davranışla açılır
          // (çift açamadım 404×çarpan, elden bitişte eş ceza yazar,
          // deste biterse açamayan tam puan yazar).
          "pairsNotOpenRule" to "flat",
          "eldenPartner" to "penalty",
          "deckOutRule" to "full",
          // Manuel puan ayarları (yaygın değerler varsayılan)
          "finisherPoints" to "101",
          "notOpenPoints" to "202",
          "jokerLeftPoints" to "101",
        )
      GameType.OKEY_CLASSIC ->
        mapOf(
          "endMode" to "race",
          "endValue" to "20",
          "startPoints" to "20",
          "dropProfile" to "2/4",
          "dropBase" to "2",
          "mode" to "single",
          "indicator" to "on",
          // Eşli puanlama takım başına bir kez düşer. Anahtarı taşımayan eski
          // oturumlar eski hesapla (eş de düşer, rakip iki kat) devam eder.
          "teamScoring" to "team",
          // Manuel puan ayarları (yaygın değerler varsayılan)
          "indicatorPoints" to "1",
        )
      GameType.BATAK ->
        mapOf(
          "mode" to BatakEngine.MODE_AUCTION,
          "profile" to BatakEngine.PROFILE_EL_KADAR,
          "zeroPenalty" to "on",
          "zeroMode" to BatakEngine.ZERO_BID,
          "kozSoz" to "on",
          // Koz maçada 3+ fazla cezası birçok kaynakta ana kural: yeni
          // oyunlarda açık (kapatılabilir). Anahtarı taşımayan/eski değeri
          // "off" olan oturumlar eski davranışla devam eder.
          "kozOver" to "on",
          // Yaygın maç 11 dağıtımdır; hedef puan kurulumda seçilebilir.
          "endMode" to "hands",
          "endValue" to "11",
          // Eşlide savunan takım puanı takım toplamı olarak iki eşe de
          // yazılır. Anahtarı taşımayan eski oturumlar eski (bireysel)
          // hesapla devam eder.
          "teamDefenderScoring" to "team",
          // Manuel puanlar ("othersPerTrick", "zeroFixedPoints") profile
          // bağlı varsayılanı anahtar yokken alır; kurulumda ayarlanınca yazılır.
        )
      GameType.PISTI ->
        mapOf(
          "mode" to "single",
          "endMode" to "target",
          "endValue" to "101",
          // Manuel puan ayarları (yaygın değerler varsayılan)
          "pistiPoints" to "10",
          "pistiValePoints" to "20",
          "pistiAcePoints" to "1",
          "pistiJackPoints" to "1",
          "pistiSinek2Points" to "2",
          "pistiKaro10Points" to "3",
          "pistiMostCardsPoints" to "3",
        )
      GameType.TAVLA ->
        mapOf(
          "endMode" to "target",
          "endValue" to "5",
          // Yeni oyun varsayılanı geleneksel Türk tavlası: küp, katmerli
          // mars ve Crawford kapalı (oyun 1, mars 2). Modern hazır ayar
          // kurulumda seçilir. Anahtarları taşımayan eski oturumlar eski
          // varsayılanla (üçü de açık) açılır.
          "tavlaPreset" to "traditional",
          "cube" to "off",
          "katmerli" to "off",
          "crawford" to "off",
          // Manuel puan ayarları (yaygın değerler varsayılan)
          "tavlaNormalPoints" to "1",
          "tavlaMarsPoints" to "2",
          "tavlaKatmerliPoints" to "3",
        )
      else -> emptyMap()
    }

  fun minPlayers(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.KING -> 4
      // İhaleli/eşli/koz maça 4 kişi; 3 kişilik biçim gömmelidir (16 el).
      // Eski 3 kişilik oturumlar açılırken bu kontrol kullanılmaz.
      GameType.BATAK -> if (config["mode"] == BatakEngine.MODE_GOMMELI) 3 else 4
      GameType.PISTI -> if (config["mode"] == "teams") 4 else 2
      GameType.TAVLA -> 2
      GameType.CUSTOM -> (config["minP"]?.toIntOrNull() ?: 2).coerceIn(1, 20)
      else -> 2
    }

  fun maxPlayers(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.KING -> 4
      GameType.BATAK -> if (config["mode"] == BatakEngine.MODE_GOMMELI) 3 else 4
      GameType.PISTI -> if (config["mode"] == "teams") 4 else 2
      GameType.TAVLA -> 2
      GameType.CUSTOM -> (config["maxP"]?.toIntOrNull() ?: 8).coerceIn(1, 20)
      else -> 4
    }

  /** Oyuncu sayısı kuralı sağlandı mı? (exact ise min=max) */
  fun playerCountValid(type: GameType, config: Map<String, String>, count: Int): Boolean {
    if (count !in minPlayers(type, config)..maxPlayers(type, config)) return false
    return when (type) {
      GameType.KING -> count == 4
      GameType.BATAK ->
        if (config["mode"] == BatakEngine.MODE_GOMMELI) count == 3 else count == 4
      GameType.PISTI -> if (config["mode"] == "teams") count == 4 else count == 2
      GameType.TAVLA -> count == 2
      GameType.OKEY_101, GameType.OKEY_CLASSIC ->
        if (config["mode"] == "teams") count == 4 else count in 2..4
      else -> true
    }
  }

  /**
   * İki adımlı kurulumun 1. adımında (oyuncu seçimi) geçerli oyuncu sayıları.
   * Mod henüz seçilmediği için, herhangi bir modla oynanabilen sayılar geçerli
   * sayılır: Batak 3 (gömmeli) veya 4, Pişti 2 (tekli) veya 4 (eşli).
   * Aksi halde bu modlar 1. adımda hiç seçilemezdi.
   */
  fun setupValidPlayerCounts(type: GameType, config: Map<String, String>): List<Int> =
    when (type) {
      GameType.KING -> listOf(4)
      GameType.BATAK -> listOf(3, 4)
      GameType.PISTI -> listOf(2, 4)
      GameType.TAVLA -> listOf(2)
      GameType.OKEY_101, GameType.OKEY_CLASSIC -> listOf(2, 3, 4)
      GameType.CUSTOM -> (minPlayers(type, config)..maxPlayers(type, config)).toList()
      else -> (minPlayers(type, config)..maxPlayers(type, config)).toList()
    }

  /**
   * 1. adımdan 2. adıma geçerken modu seçilen oyuncu sayısıyla uyumlu hale
   * getirir (örn. Batak'ta 3 kişi gömmeli, Pişti'de 4 kişi eşli). Sayıya
   * uyan mevcut seçim korunur; yalnızca uyumsuz mod en yakın geçerli moda
   * çevrilir, kullanıcı 2. adımda yine değiştirebilir.
   */
  fun configForPlayerCount(
    type: GameType,
    config: Map<String, String>,
    count: Int,
  ): Map<String, String> =
    when (type) {
      GameType.BATAK ->
        when {
          count == 3 && config["mode"] != BatakEngine.MODE_GOMMELI ->
            config + ("mode" to BatakEngine.MODE_GOMMELI)
          count == 4 && config["mode"] == BatakEngine.MODE_GOMMELI ->
            config + ("mode" to BatakEngine.MODE_AUCTION)
          else -> config
        }
      GameType.PISTI ->
        when {
          count == 4 && config["mode"] != "teams" -> config + ("mode" to "teams")
          count == 2 && config["mode"] == "teams" -> config + ("mode" to "single")
          else -> config
        }
      GameType.OKEY_101, GameType.OKEY_CLASSIC ->
        if (count != 4 && config["mode"] == "teams") config + ("mode" to "single") else config
      else -> config
    }

  fun isTeams(type: GameType, config: Map<String, String>): Boolean =
    when (type) {
      GameType.BATAK -> config["mode"] == BatakEngine.MODE_TEAMS
      GameType.OKEY_101, GameType.OKEY_CLASSIC, GameType.PISTI -> config["mode"] == "teams"
      else -> false
    }

  fun winnerHighest(type: GameType, config: Map<String, String>): Boolean =
    when (type) {
      // Klasik Okey: ham toplamlar düşülen puanlardır (bitiren 0, diğerleri negatif);
      // en yüksek (sıfıra en yakın / puandan düşmede en çok kalan) kazanır.
      // King: cezalar negatif, koz pozitif; en yüksek toplam (0 ve üzeri "çıktı") kazanır.
      GameType.KING, GameType.BATAK, GameType.PISTI, GameType.TAVLA, GameType.OKEY_CLASSIC -> true
      GameType.CUSTOM -> config["winnerHigh"]?.toBooleanStrictOrNull() ?: true
      else -> false
    }

  /** Sabit el sayısı varsa toplam tur sayısı; hedef/serbest oyunda 0. */
  fun expectedRounds(type: GameType, config: Map<String, String>): Int =
    expectedRoundsRaw(type, config).coerceIn(0, 1000)

  private fun expectedRoundsRaw(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.KING -> 20
      GameType.OKEY_101 -> config["hands"]?.toIntOrNull() ?: 5
      GameType.OKEY_CLASSIC ->
        if (config["endMode"] == "fixed") config["endValue"]?.toIntOrNull() ?: 13 else 0
      GameType.BATAK ->
        if (config["endMode"] == "hands") config["endValue"]?.toIntOrNull() ?: 15 else 0
      GameType.PISTI ->
        if (config["endMode"] == "hands") config["endValue"]?.toIntOrNull() ?: 1 else 0
      GameType.TAVLA ->
        if (config["endMode"] == "hands") config["endValue"]?.toIntOrNull() ?: 10 else 0
      GameType.CUSTOM ->
        if (config["endMode"] == "hands") config["endValue"]?.toIntOrNull() ?: 10 else 0
      else -> 0
    }

  /** Hedef puan (0 = hedef yok). */
  fun targetPoints(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.BATAK, GameType.PISTI, GameType.TAVLA, GameType.CUSTOM ->
        if (config["endMode"] == "target") {
          (config["endValue"]?.toIntOrNull() ?: 0).coerceIn(0, 1_000_000)
        } else 0
      else -> 0
    }

  /**
   * Hedefe ulaşıldı mı? [totals] görünen toplamlardır (başlangıç puanı dahil).
   *
   * Yüksek skor kazanırsa: biri hedefe ulaşınca/aşınca biter.
   * Düşük skor kazanırsa (özel oyun): skorlar hedefin altında başlar; bir
   * oyuncu hedefi AŞINCA oyun biter ve en düşük toplam kazanır. (Eski
   * "en düşük <= hedef" kuralı, skorlar 0'dan başladığı için pozitif hedefte
   * ilk elde oyunu bitiriyordu.)
   */
  fun targetReached(type: GameType, config: Map<String, String>, totals: Map<Long, Int>): Boolean {
    val target = targetPoints(type, config)
    if (target <= 0 || totals.isEmpty()) return false
    return if (winnerHighest(type, config)) totals.values.max() >= target
    else totals.values.max() > target
  }

  /**
   * Hedef aşıldığı hâlde kazanan konumunda beraberlik var mı? (Beraberlikte
   * bir el daha oynanır.) [totals] görünen toplamlardır; eşli oyunda takım
   * toplamlarına bakılır. Yüksek yönde en yüksek, düşük yönde en düşük
   * toplamın paylaşılması beraberliktir.
   */
  fun isTiedAtTarget(
    type: GameType,
    config: Map<String, String>,
    seatPlayerIds: List<Long>,
    totals: Map<Long, Int>,
  ): Boolean {
    val target = targetPoints(type, config)
    if (target <= 0 || seatPlayerIds.isEmpty()) return false
    val values: Collection<Int> =
      if (isTeams(type, config) && seatPlayerIds.size == 4) {
        teamTotals(seatPlayerIds, totals).values
      } else {
        seatPlayerIds.map { totals[it] ?: 0 }
      }
    if (values.isEmpty()) return false
    return if (winnerHighest(type, config)) {
      val best = values.max()
      best >= target && values.count { it == best } > 1
    } else {
      // Düşük yön: oyun biri hedefi aşınca biter; en düşük paylaşılıyorsa beraberlik.
      values.max() > target && values.count { it == values.min() } > 1
    }
  }

  fun penaltyPresets(type: GameType, config: Map<String, String>): List<PenaltyPreset> =
    when (type) {
      GameType.OKEY_101 -> {
        val pts = (config["penaltyPoints"]?.toIntOrNull() ?: 101).coerceIn(0, 1000)
        listOf(
          PenaltyPreset("islek_tas", "islek_tas", pts),
          PenaltyPreset("okey_atma", "okey_atma", pts),
          PenaltyPreset("geri_toplama", "geri_toplama", pts),
          PenaltyPreset("okey_alinmasi", "okey_alinmasi", pts),
        )
      }
      GameType.CUSTOM ->
        decodePresetList(config["penalties"])
      else -> emptyList()
    }

  /** Özel oyunun hızlı puan tuşları: "Etiket:+50,Etiket2:-10" biçimi. */
  fun quickScoreButtons(config: Map<String, String>): List<PenaltyPreset> =
    decodePresetList(config["quick"])

  fun encodePresetList(presets: List<PenaltyPreset>): String =
    presets.joinToString(",") { "${sanitize(it.label)}|${it.points}" }

  fun decodePresetList(raw: String?): List<PenaltyPreset> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(",").mapNotNull { part ->
      val idx = part.lastIndexOf('|')
      if (idx <= 0) null
      else {
        // Long ile oku: Int taşan değer sessizce düşmesin, clamp'lensin.
        val points = part.substring(idx + 1).toLongOrNull() ?: return@mapNotNull null
        PenaltyPreset(
          typeKey = "custom_preset",
          label = part.substring(0, idx),
          points = points.coerceIn(-1_000_000L, 1_000_000L).toInt(),
        )
      }
    }
  }

  fun sanitizeLabel(label: String): String = sanitize(label)

  private fun sanitize(value: String): String =
    value.replace(";", " ").replace("=", " ").replace(",", " ").replace("|", " ").trim()

  /**
   * Kazanan(lar)ı döndürür. 101'de kaybeden kuralına göre kazananlar kaybedenler dışındakilerdir.
   */
  fun winners(
    type: GameType,
    config: Map<String, String>,
    seatPlayerIds: List<Long>,
    totals: Map<Long, Int>,
  ): Set<Long> {
    if (seatPlayerIds.isEmpty()) return emptySet()
    if (type == GameType.KING) {
      // King Tek Başına: kazanan, toplam ne olursa olsun King yapan oyuncudur
      // ("ignored"da el yazılmaz, "counted"da yazılır ama kazanan yine odur).
      val kingMaker = config[KEY_KING_MADE_WINNER]?.toLongOrNull()
      if (kingMaker != null && kingMaker in seatPlayerIds) return setOf(kingMaker)
    }
    if (type == GameType.OKEY_101 && !isTeams(type, config)) {
      // Kaybeden sınırında eşit puan varsa eşitlerin hepsi kaybeden tarafındadır;
      // kaybeden sayısı eşitlikte genişler. Herkes eşitse kazanan yoktur.
      val sortedDesc = seatPlayerIds.sortedByDescending { totals[it] ?: 0 }
      val loserCount = (if (config["lossRule"] == "last2") 2 else 1)
        .coerceAtMost(seatPlayerIds.size)
      val loserThreshold = totals[sortedDesc[loserCount - 1]] ?: 0
      return seatPlayerIds.filter { (totals[it] ?: 0) < loserThreshold }.toSet()
    }
    if (isTeams(type, config) && seatPlayerIds.size == 4) {
      // Eşit en iyi takımların hepsi kazanır (beraberlikte ilk takım seçilmez).
      val teamTotals = teamTotals(seatPlayerIds, totals)
      val bestValue =
        if (winnerHighest(type, config)) teamTotals.values.maxOrNull()
        else teamTotals.values.minOrNull()
      val winningTeams = teamTotals.filterValues { it == bestValue }.keys
      return seatPlayerIds.filterIndexed { index, _ -> teamOf(index) in winningTeams }.toSet()
    }
    val best =
      if (winnerHighest(type, config)) seatPlayerIds.maxOf { totals[it] ?: 0 }
      else seatPlayerIds.minOf { totals[it] ?: 0 }
    return seatPlayerIds.filter { (totals[it] ?: 0) == best }.toSet()
  }

  /** Sıralama: kazanan yönüne göre ilk kazanan başta. */
  fun ranking(
    type: GameType,
    config: Map<String, String>,
    seatPlayerIds: List<Long>,
    totals: Map<Long, Int>,
  ): List<Long> {
    val ascending = seatPlayerIds.sortedBy { totals[it] ?: 0 }
    return if (winnerHighest(type, config)) ascending.reversed() else ascending
  }

  fun teamOf(seatIndex: Int): Int = seatIndex % 2

  fun teamTotals(seatPlayerIds: List<Long>, totals: Map<Long, Int>): Map<Int, Int> =
    mapOf(
      0 to seatPlayerIds.filterIndexed { i, _ -> teamOf(i) == 0 }.sumOf { totals[it] ?: 0 },
      1 to seatPlayerIds.filterIndexed { i, _ -> teamOf(i) == 1 }.sumOf { totals[it] ?: 0 },
    )

  fun teamLabelRes(team: Int): Int =
    if (team == 0) com.nagerlabs.cetele.R.string.generic_team_a
    else com.nagerlabs.cetele.R.string.generic_team_b
}
