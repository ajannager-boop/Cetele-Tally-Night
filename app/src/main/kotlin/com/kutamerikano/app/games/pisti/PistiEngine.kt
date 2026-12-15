package com.kutamerikano.app.games.pisti

/** Pişti el puanlama motoru: bileşenlerden el puanını otomatik hesaplar. */
object PistiEngine {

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

  /** En çok kartı alan taraf +3 alır; eşitlikte kimse almaz. */
  fun resolveMostCards(cardsA: Int, cardsB: Int): Pair<Boolean, Boolean> =
    when {
      cardsA > cardsB -> true to false
      cardsB > cardsA -> false to true
      else -> false to false
    }

  /** İki tarafın puanını hesaplar; kart sayıları varsa en çok kartı otomatik belirler. */
  fun scoreHand(sideA: SideInput, sideB: SideInput): Pair<Int, Int> {
    val (mostA, mostB) =
      if (sideA.cardsTaken != null && sideB.cardsTaken != null) {
        resolveMostCards(sideA.cardsTaken, sideB.cardsTaken)
      } else {
        sideA.mostCards to sideB.mostCards
      }
    return scoreSide(sideA.copy(mostCards = mostA)) to scoreSide(sideB.copy(mostCards = mostB))
  }

  fun scoreSide(input: SideInput): Int =
    input.pistiCount * 10 +
      input.valePistiCount * 20 +
      input.aceCount.coerceIn(0, 4) +
      input.jackCount.coerceIn(0, 4) +
      (if (input.hasSinek2) 2 else 0) +
      (if (input.hasKaro10) 3 else 0) +
      (if (input.mostCards) 3 else 0)
}
