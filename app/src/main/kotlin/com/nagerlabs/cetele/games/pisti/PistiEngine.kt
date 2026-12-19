package com.nagerlabs.cetele.games.pisti

/** Pişti el puanlama motoru: bileşenlerden el puanını otomatik hesaplar. */
object PistiEngine {

  /** Manuel puan ayarları; yaygın değerler varsayılandır (kurulumda değiştirilebilir). */
  data class Points(
    val pisti: Int = 10,
    val valePisti: Int = 20,
    val ace: Int = 1,
    val jack: Int = 1,
    val sinek2: Int = 2,
    val karo10: Int = 3,
    val mostCards: Int = 3,
  ) {
    /** Piştiler hariç bir elde paylaşılan toplam (en çok kart eşitliğinde mostCards düşer). */
    fun cardPointsTotal(mostCardsAwarded: Boolean = true): Int =
      4 * ace + 4 * jack + sinek2 + karo10 + if (mostCardsAwarded) mostCards else 0
  }

  /**
   * Config'teki manuel puanları okur; anahtar yoksa yaygın değer geçerlidir.
   * Değerler kurulum stepper aralıklarına clamp'lenir (bozuk config taşma
   * ya da negatif puan üretemez).
   */
  fun pointsFromConfig(config: Map<String, String>): Points {
    val defaults = Points()
    fun read(key: String, default: Int, range: IntRange): Int =
      (config[key]?.toIntOrNull() ?: default).coerceIn(range)
    return Points(
      pisti = read("pistiPoints", defaults.pisti, 0..100),
      valePisti = read("pistiValePoints", defaults.valePisti, 0..200),
      ace = read("pistiAcePoints", defaults.ace, 0..20),
      jack = read("pistiJackPoints", defaults.jack, 0..20),
      sinek2 = read("pistiSinek2Points", defaults.sinek2, 0..50),
      karo10 = read("pistiKaro10Points", defaults.karo10, 0..50),
      mostCards = read("pistiMostCardsPoints", defaults.mostCards, 0..50),
    )
  }

  data class SideInput(
    val pistiCount: Int = 0,
    val valePistiCount: Int = 0,
    val aceCount: Int = 0,
    val jackCount: Int = 0,
    val hasSinek2: Boolean = false,
    val hasKaro10: Boolean = false,
    val mostCards: Boolean = false,
    /** Alınan kart sayısı girildiyse en çok kart bundan otomatik belirlenir. */
    val cardsTaken: Int? = null,
  )

  /** En çok kartı alan taraf en çok kart puanını alır; eşitlikte kimse almaz. */
  fun resolveMostCards(cardsA: Int, cardsB: Int): Pair<Boolean, Boolean> =
    when {
      cardsA > cardsB -> true to false
      cardsB > cardsA -> false to true
      else -> false to false
    }

  /** İki tarafın puanını hesaplar; kart sayıları varsa en çok kartı otomatik belirler. */
  fun scoreHand(
    sideA: SideInput,
    sideB: SideInput,
    points: Points = Points(),
  ): Pair<Int, Int> {
    val (mostA, mostB) =
      if (sideA.cardsTaken != null && sideB.cardsTaken != null) {
        resolveMostCards(sideA.cardsTaken, sideB.cardsTaken)
      } else {
        sideA.mostCards to sideB.mostCards
      }
    return scoreSide(sideA.copy(mostCards = mostA), points) to
      scoreSide(sideB.copy(mostCards = mostB), points)
  }

  fun scoreSide(input: SideInput, points: Points = Points()): Int =
    input.pistiCount.coerceIn(0, 26) * points.pisti.coerceIn(0, 100) +
      input.valePistiCount.coerceIn(0, 2) * points.valePisti.coerceIn(0, 200) +
      input.aceCount.coerceIn(0, 4) * points.ace.coerceIn(0, 20) +
      input.jackCount.coerceIn(0, 4) * points.jack.coerceIn(0, 20) +
      (if (input.hasSinek2) points.sinek2.coerceIn(0, 50) else 0) +
      (if (input.hasKaro10) points.karo10.coerceIn(0, 50) else 0) +
      (if (input.mostCards) points.mostCards.coerceIn(0, 50) else 0)

  /** Kaydı engelleyen doğrulama hataları; boş küme = kayıt geçerli. */
  enum class ValidationError {
    /** Sayı alanlarından biri fiziksel sınırın dışında (negatif, pişti > 26, vale piştisi > 2…). */
    COUNT_OUT_OF_RANGE,

    /** Kart sayıları girilmiş ama toplam 52 değil (veya yalnız bir taraf girilmiş). */
    CARDS_TOTAL,

    /** As veya vale toplamı 4'ü aşıyor. */
    ACE_JACK_TOTAL,

    /** Sinek 2 / karo 10 iki tarafta da işaretli ya da hiç işaretli değil. */
    SPECIAL_CARD,

    /** En çok kart iki tarafta da işaretli. */
    MOST_CARDS_DUPLICATE,

    /** Vale piştisi sayısı, o tarafın vale sayısıyla (pişti başına 2 vale) uyuşmuyor. */
    VALE_PISTI_JACKS,

    /** Girilen kart sayısı, işaretlenen değerli kart/pişti sayısından az. */
    CARDS_TOO_FEW,

    /** Piştiler hariç puan toplamı beklenenle (varsayılan 16, eşitlikte 13) uyuşmuyor. */
    POINTS_TOTAL,
  }

  /**
   * İmkânsız el kaydını engeller. [sideA]/[sideB] en çok kartı çözülmüş
   * (kart sayıları girilmişse otomatik belirlenmiş) girdiler olmalıdır.
   */
  fun validate(
    sideA: SideInput,
    sideB: SideInput,
    points: Points = Points(),
  ): Set<ValidationError> {
    val sides = listOf(sideA, sideB)
    val errors = mutableSetOf<ValidationError>()

    // Fiziksel sınırlar: her pişti en az 2 kart toplar (toplam ≤ 26);
    // vale piştisi 4 valeyle en çok 2 kez olabilir.
    if (
      sides.any {
        it.pistiCount < 0 || it.valePistiCount < 0 || it.aceCount < 0 || it.jackCount < 0 ||
          it.pistiCount > 26 || it.valePistiCount > 2 ||
          (it.cardsTaken != null && it.cardsTaken !in 0..52)
      } ||
        sides.sumOf { it.pistiCount + it.valePistiCount } > 26 ||
        sides.sumOf { it.valePistiCount } > 2
    ) {
      errors += ValidationError.COUNT_OUT_OF_RANGE
    }

    val anyCards = sides.any { it.cardsTaken != null }
    val bothCards = sides.all { it.cardsTaken != null }
    if (anyCards && (!bothCards || sides.sumOf { it.cardsTaken ?: 0 } != 52)) {
      errors += ValidationError.CARDS_TOTAL
    }

    if (sides.sumOf { it.aceCount } > 4 || sides.sumOf { it.jackCount } > 4) {
      errors += ValidationError.ACE_JACK_TOTAL
    }

    // Sinek 2 ve karo 10 tek karttır: tam bir tarafta olmalı.
    if (sides.count { it.hasSinek2 } != 1 || sides.count { it.hasKaro10 } != 1) {
      errors += ValidationError.SPECIAL_CARD
    }

    if (sides.count { it.mostCards } > 1) {
      errors += ValidationError.MOST_CARDS_DUPLICATE
    }

    // Vale piştisi yapan taraf, pişti başına 2 valeyi toplamış olur.
    if (sides.any { it.valePistiCount * 2 > it.jackCount }) {
      errors += ValidationError.VALE_PISTI_JACKS
    }

    // Toplanan kart sayısı; as/vale/özel kartların ve piştilerin
    // gerektirdiği en az kart sayısından küçük olamaz.
    if (
      sides.any { side ->
        val taken = side.cardsTaken ?: return@any false
        val minCards =
          maxOf(
            side.aceCount + side.jackCount +
              (if (side.hasSinek2) 1 else 0) + (if (side.hasKaro10) 1 else 0),
            (side.pistiCount + side.valePistiCount) * 2,
          )
        taken < minCards
      }
    ) {
      errors += ValidationError.CARDS_TOO_FEW
    }

    // Piştiler hariç toplam her elde sabittir (varsayılan 16; kartlar
    // eşitse en çok kart puanı düşer, 13). Pişti varken de geçerlidir.
    val tie = bothCards && sideA.cardsTaken == sideB.cardsTaken
    val cardPoints =
      sides.sumOf { side ->
        scoreSide(side, points) -
          side.pistiCount.coerceAtLeast(0) * points.pisti -
          side.valePistiCount.coerceAtLeast(0) * points.valePisti
      }
    if (cardPoints != points.cardPointsTotal(mostCardsAwarded = !tie)) {
      errors += ValidationError.POINTS_TOTAL
    }

    return errors
  }
}
