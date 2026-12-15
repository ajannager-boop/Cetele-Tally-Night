package com.kutamerikano.app.games.tavla

/** Tavla puanlama: oyun 1, mars 2, katmerli mars 3; hepsi katlama küpüyle çarpılır. */
object TavlaEngine {

  const val TYPE_NORMAL = "normal"
  const val TYPE_MARS = "mars"
  const val TYPE_KATMERLI = "katmerli"

  val cubeValues = listOf(1, 2, 4, 8, 16, 32, 64)

  fun pointsFor(type: String, cube: Int): Int {
    val base =
      when (type) {
        TYPE_MARS -> 2
        TYPE_KATMERLI -> 3
        else -> 1
      }
    return base * cube.coerceAtLeast(1)
  }
}
