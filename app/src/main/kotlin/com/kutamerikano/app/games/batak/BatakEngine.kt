package com.kutamerikano.app.games.batak

/** Batak el puanlama motoru. Profil seçimi masa kuralına göre kurulumda yapılır. */
object BatakEngine {

  /** Profil A: tutarsa kozcu aldığı el kadar (+el), batarsa −ihale (el birimi); diğerleri +el. */
  const val PROFILE_EL_KADAR = "el_kadar"

  /** Profil B (10 katı): tutarsa 10×ihale + fazla el, batarsa −10×ihale; diğerleri el×10. */
  const val PROFILE_10X = "x10"

  const val MODE_AUCTION = "ihale" // İhaleli tekli (4 kişi)
  const val MODE_TEAMS = "esli" // Eşli (4 kişi, 2v2)
  const val MODE_KOZ_MACA = "koz_maca" // Koz Maça (4 kişi; eski oturumlar 3 kişi olabilir)
  const val MODE_GOMMELI = "gommeli" // Gömmeli (3 kişi, 16 el)

  // Yandan batma modları
  const val ZERO_OFF = "off"
  const val ZERO_FIXED = "fixed" // sabit: −10 × ölçek
  const val ZERO_BID = "bid" // ihale/söz kadar: −ihale × ölçek

  // Config'ten gelen manuel puanların makul sınırları (kurulumla aynı).
  const val MAX_OTHERS_PER_TRICK = 50
  const val MAX_ZERO_FIXED_POINTS = 500
  const val MAX_BID_POINTS = 160
  const val MAX_EL = 16

  fun expectedHandTotal(mode: String): Int = if (mode == MODE_GOMMELI) 16 else 13

  fun handTotalIsValid(mode: String, elByPlayerId: Map<Long, Int>): Boolean =
    elByPlayerId.values.sum() == expectedHandTotal(mode)

  /**
   * İhale aralığı (puan): ihale 40-130 (40 zorunlu ihale), gömmeli 50-160,
   * eşli 70-130 (70 zorunlu ihale; normal açılış 80).
   */
  fun bidOptions(mode: String): List<Int> =
    when (mode) {
      MODE_GOMMELI -> (50..160 step 10).toList()
      MODE_TEAMS -> (70..130 step 10).toList()
      else -> (40..130 step 10).toList()
    }

  private fun zeroPenaltyPoints(
    zeroMode: String,
    scale: Int,
    bidEl: Int,
    el: Int,
    mode: String,
    zeroFixedPoints: Int?,
  ): Int {
    if (zeroMode == ZERO_OFF) return 0
    // Gömmeli'de "2 el alamayan" yandan batar; diğer modlarda hiç el alamayan.
    val needed = if (mode == MODE_GOMMELI) 2 else 1
    if (el >= needed) return 0
    // Sabit ceza mutlak puandır; ayarlanmamışsa eski değer (10 × ölçek) geçerlidir.
    // Negatif/aşırı config değeri cezayı ödüle çevirmesin diye clamp'lenir.
    val fixed = (zeroFixedPoints ?: 10 * scale).coerceIn(0, MAX_ZERO_FIXED_POINTS)
    return if (zeroMode == ZERO_BID) -bidEl * scale else -fixed
  }

  /**
   * El puanlarını hesaplar.
   * @param bidPoints ihale değeri (10'ar puanlık dilimler); ihale el karşılığı = bid/10.
   * @param zeroMode yandan batma modu ([ZERO_OFF]/[ZERO_FIXED]/[ZERO_BID]);
   *   eski çağıranlar için [zeroPenaltyEnabled]=false her durumda kapalıdır.
   * @param othersPerTrick ihaleyi almayanların el başına puanı; null ise profil
   *   ölçeği (el kadar 1, 10 katı 10). 10 katında 1 yapılması yaygın alt varyanttır.
   * @param zeroFixedPoints sabit yandan batma cezasının mutlak değeri; null ise
   *   eski değer (10 × ölçek: el kadarda 10, 10 katında 100).
   */
  fun scoreHand(
    mode: String,
    profile: String,
    bidderId: Long?,
    bidPoints: Int,
    elByPlayerId: Map<Long, Int>,
    zeroPenaltyEnabled: Boolean,
    zeroMode: String = ZERO_FIXED,
    othersPerTrick: Int? = null,
    zeroFixedPoints: Int? = null,
  ): Map<Long, Int> {
    val scale = if (profile == PROFILE_10X) 10 else 1
    val effectiveZeroMode = if (!zeroPenaltyEnabled) ZERO_OFF else zeroMode
    val safeOthers = othersPerTrick?.coerceIn(0, MAX_OTHERS_PER_TRICK)
    val safeEl = elByPlayerId.mapValues { (_, el) -> el.coerceIn(0, MAX_EL) }
    if (mode == MODE_KOZ_MACA || bidderId == null || bidderId !in safeEl) {
      // İhalesiz (sözsüz) Koz Maça: herkes aldığı el kadar yazar (10'luk birim)
      return safeEl.mapValues { (_, el) -> el * 10 }
    }
    val bidEl = bidPoints.coerceIn(0, MAX_BID_POINTS) / 10
    val bidderEl = safeEl.getValue(bidderId)
    val made = bidderEl >= bidEl
    return safeEl.mapValues { (playerId, el) ->
      val base =
        when {
          playerId == bidderId && made ->
            if (profile == PROFILE_10X) bidEl * 10 + (bidderEl - bidEl) else bidderEl
          playerId == bidderId -> -bidEl * scale
          else -> el * (safeOthers ?: scale)
        }
      val zeroPenalty =
        if (playerId != bidderId) {
          zeroPenaltyPoints(effectiveZeroMode, scale, bidEl, el, mode, zeroFixedPoints)
        } else 0
      base + zeroPenalty
    }
  }

  /**
   * Eşli Batak: ihaleyi bir takım alır; takımın elleri toplanır ve söz takım eline göre
   * tutturulur. Takım tutturursa iki oyuncu da takım skorunu yazar; tutturmazsa −ihale.
   * Savunan takımda da yaygın kural takım toplamının iki eşe de yazılmasıdır
   * ([defenderTeamTotal]=true: 3+1 el → +4/+4). Bayrak kapalıysa eski hesap
   * (herkes kendi eli kadar) geçerlidir; eski oturumlar böyle devam eder.
   */
  fun scoreTeamsHand(
    profile: String,
    bidderId: Long,
    bidPoints: Int,
    elByPlayerId: Map<Long, Int>,
    playerIdsSeatOrder: List<Long>,
    zeroPenaltyEnabled: Boolean,
    zeroMode: String = ZERO_FIXED,
    defenderTeamTotal: Boolean = false,
    othersPerTrick: Int? = null,
    zeroFixedPoints: Int? = null,
  ): Map<Long, Int> {
    val scale = if (profile == PROFILE_10X) 10 else 1
    val effectiveZeroMode = if (!zeroPenaltyEnabled) ZERO_OFF else zeroMode
    val safeOthers = othersPerTrick?.coerceIn(0, MAX_OTHERS_PER_TRICK)
    val safeEl = elByPlayerId.mapValues { (_, el) -> el.coerceIn(0, MAX_EL) }
    // Eşli hesap yalnız tam 4 kişide anlamlıdır; liste boyutu farklıysa
    // (bozuk oturum) crash yerine herkes 0 yazar.
    if (playerIdsSeatOrder.size != 4) return safeEl.mapValues { 0 }
    val bidderSeat = playerIdsSeatOrder.indexOf(bidderId)
    val partnerId = if (bidderSeat >= 0) playerIdsSeatOrder[(bidderSeat + 2) % 4] else null
    val bidderTeamIds = setOfNotNull(bidderId, partnerId)
    val bidEl = bidPoints.coerceIn(0, MAX_BID_POINTS) / 10
    val teamEl = bidderTeamIds.sumOf { safeEl[it] ?: 0 }
    val made = teamEl >= bidEl
    val teamScore =
      if (made) {
        if (profile == PROFILE_10X) bidEl * 10 + (teamEl - bidEl) else teamEl
      } else {
        -bidEl * scale
      }
    // Yandan batma takım bazlıdır: rakip takımın toplamı 0 else ceza yok (bireysel 0 el cezalanmaz).
    val opponentTeamEl =
      playerIdsSeatOrder.filter { it !in bidderTeamIds }.sumOf { safeEl[it] ?: 0 }
    val defenderScore =
      if (defenderTeamTotal) opponentTeamEl * (safeOthers ?: scale) else null
    return safeEl.mapValues { (playerId, el) ->
      val base =
        when {
          playerId in bidderTeamIds -> teamScore
          defenderScore != null -> defenderScore
          else -> el * (safeOthers ?: scale)
        }
      val zeroPenalty =
        if (playerId !in bidderTeamIds && opponentTeamEl == 0) {
          zeroPenaltyPoints(effectiveZeroMode, scale, bidEl, 0, MODE_TEAMS, zeroFixedPoints)
        } else 0
      base + zeroPenalty
    }
  }

  /**
   * Sözlü Koz Maça: herkes 1-13 arasında söz söyler (0 söz olamaz).
   * Tutarsa 10×söz + fazla el, tutamazsa −10×söz.
   * [overPenalty] açıksa sözünden 3+ fazla alan da −10×söz yazar.
   */
  fun scoreKozMacaSozlu(
    elByPlayerId: Map<Long, Int>,
    contractByPlayerId: Map<Long, Int>,
    overPenalty: Boolean = false,
  ): Map<Long, Int> =
    elByPlayerId.mapValues { (playerId, rawEl) ->
      val el = rawEl.coerceIn(0, 13)
      val contract = (contractByPlayerId[playerId] ?: 1).coerceIn(1, 13)
      when {
        overPenalty && el >= contract + 3 -> -contract * 10
        el >= contract -> contract * 10 + (el - contract)
        else -> -contract * 10
      }
    }
}
