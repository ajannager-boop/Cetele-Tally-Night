package com.kutamerikano.app.core.model

import com.kutamerikano.app.games.batak.BatakEngine
import com.kutamerikano.app.games.king.KingEngine

/** Oyun içi ceza hazır tuşu: (typeKey, puan). Etiket arayüzde typeKey üzerinden yerelleştirilir. */
data class PenaltyPreset(val typeKey: String, val label: String, val points: Int)

object GameDefinitions {

  const val KEY_FIRST_SPEAKER = "firstSpeaker"

  fun defaultsFor(type: GameType): Map<String, String> =
    when (type) {
      GameType.KING ->
        mapOf(
          "threshold" to "10",
          "kingMode" to KingEngine.MODE_FIXED,
          "kingMadeRule" to "ignored",
        )
      GameType.OKEY_101 ->
        mapOf(
          "hands" to "5",
          "mode" to "single",
          "lossRule" to "last1",
          "penaltyPoints" to "101",
          "kafa" to "off",
        )
      GameType.OKEY_CLASSIC ->
        mapOf(
          "endMode" to "race",
          "endValue" to "20",
          "startPoints" to "20",
          "dropProfile" to "2/4",
          "dropBase" to "3",
          "mode" to "single",
          "indicator" to "on",
        )
      GameType.BATAK ->
        mapOf(
          "mode" to BatakEngine.MODE_AUCTION,
          "profile" to BatakEngine.PROFILE_EL_KADAR,
          "zeroPenalty" to "on",
          "zeroMode" to BatakEngine.ZERO_BID,
          "kozSoz" to "on",
          "kozOver" to "off",
          "endMode" to "target",
          "endValue" to "101",
        )
      GameType.PISTI -> mapOf("mode" to "single", "endMode" to "target", "endValue" to "101")
      GameType.TAVLA ->
        mapOf("endMode" to "target", "endValue" to "5", "cube" to "on", "katmerli" to "on", "crawford" to "on")
      else -> emptyMap()
    }

  fun minPlayers(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.KING -> 4
      GameType.BATAK ->
        when (config["mode"]) {
          BatakEngine.MODE_TEAMS -> 4
          BatakEngine.MODE_KOZ_MACA, BatakEngine.MODE_GOMMELI -> 3
          else -> 3
        }
      GameType.PISTI -> if (config["mode"] == "teams") 4 else 2
      GameType.TAVLA -> 2
      GameType.CUSTOM -> config["minP"]?.toIntOrNull() ?: 2
      else -> 2
    }

  fun maxPlayers(type: GameType, config: Map<String, String>): Int =
    when (type) {
      GameType.KING -> 4
      GameType.BATAK ->
        when (config["mode"]) {
          BatakEngine.MODE_TEAMS -> 4
          BatakEngine.MODE_KOZ_MACA, BatakEngine.MODE_GOMMELI -> 3
          else -> 4
        }
      GameType.PISTI -> if (config["mode"] == "teams") 4 else 2
      GameType.TAVLA -> 2
      GameType.CUSTOM -> config["maxP"]?.toIntOrNull() ?: 8
      else -> 4
    }

  /** Oyuncu sayısı kuralı sağlandı mı? (exact ise min=max) */
  fun playerCountValid(type: GameType, config: Map<String, String>, count: Int): Boolean {
    if (count !in minPlayers(type, config)..maxPlayers(type, config)) return false
    return when (type) {
      GameType.KING -> count == 4
      GameType.BATAK ->
        when (config["mode"]) {
          BatakEngine.MODE_TEAMS -> count == 4
          BatakEngine.MODE_KOZ_MACA, BatakEngine.MODE_GOMMELI -> count == 3
          else -> count in 3..4
        }
      GameType.PISTI -> if (config["mode"] == "teams") count == 4 else count == 2
      GameType.TAVLA -> count == 2
      GameType.OKEY_101, GameType.OKEY_CLASSIC ->
        if (config["mode"] == "teams") count == 4 else count in 2..4
      else -> true
    }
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
        if (config["endMode"] == "target") config["endValue"]?.toIntOrNull() ?: 0 else 0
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
        val pts = config["penaltyPoints"]?.toIntOrNull() ?: 101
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
        val points = part.substring(idx + 1).toIntOrNull() ?: return@mapNotNull null
        PenaltyPreset(typeKey = "custom_preset", label = part.substring(0, idx), points = points)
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
    if (team == 0) com.kutamerikano.app.R.string.generic_team_a
    else com.kutamerikano.app.R.string.generic_team_b
}
