package com.kutamerikano.app.games.tavla

import org.junit.Assert.assertEquals
import org.junit.Test

class TavlaEngineTest {

  @Test
  fun points_normalMarsKatmerli() {
    assertEquals(1, TavlaEngine.pointsFor(TavlaEngine.TYPE_NORMAL, 1))
    assertEquals(2, TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 1))
    assertEquals(3, TavlaEngine.pointsFor(TavlaEngine.TYPE_KATMERLI, 1))
    assertEquals(1, TavlaEngine.pointsFor("unknown", 1))
  }

  @Test
  fun points_cubeMultipliesAndClamps() {
    assertEquals(8, TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 4))
    assertEquals(96, TavlaEngine.pointsFor(TavlaEngine.TYPE_KATMERLI, 32))
    assertEquals(1, TavlaEngine.pointsFor(TavlaEngine.TYPE_NORMAL, 0))
  }
}
