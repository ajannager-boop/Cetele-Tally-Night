package com.kutamerikano.app.games.tavla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TavlaEngineTest {

  @Test
  fun points_normalMarsKatmerli() {
    assertEquals(1, TavlaEngine.pointsFor(TavlaEngine.TYPE_NORMAL, 1))
    assertEquals(2, TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 1))
    assertEquals(3, TavlaEngine.pointsFor(TavlaEngine.TYPE_KATMERLI, 1))
  }

  @Test
  fun points_cubeMultiplies() {
    assertEquals(8, TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 4))
    assertEquals(96, TavlaEngine.pointsFor(TavlaEngine.TYPE_KATMERLI, 32))
  }

  @Test
  fun points_dropIsNormalGameAtPreviousCube() {
    // Pas: önceki küp 2 ise kazanan 2 puan alır (katlanan 4 değil).
    assertEquals(2, TavlaEngine.pointsFor(TavlaEngine.TYPE_DROP, 2))
    assertEquals(1, TavlaEngine.pointsFor(TavlaEngine.TYPE_DROP, 1))
    assertEquals(8, TavlaEngine.pointsFor(TavlaEngine.TYPE_DROP, 8))
  }

  @Test
  fun points_unknownTypeAndCubeRejected() {
    assertThrows(IllegalArgumentException::class.java) {
      TavlaEngine.pointsFor("unknown", 1)
    }
    assertThrows(IllegalArgumentException::class.java) {
      TavlaEngine.pointsFor(TavlaEngine.TYPE_NORMAL, 0)
    }
    assertThrows(IllegalArgumentException::class.java) {
      TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 3)
    }
  }

  @Test
  fun customPoints_fromConfigAndScoring() {
    val points = TavlaEngine.pointsFromConfig(mapOf("tavlaMarsPoints" to "3"))
    assertEquals(1, points.normal) // anahtarsız: yaygın değer
    assertEquals(3, points.mars)
    assertEquals(3, points.katmerli)
    assertEquals(6, TavlaEngine.pointsFor(TavlaEngine.TYPE_MARS, 2, points))
    // Pas manuel normal puanla da önceki küple çarpılır.
    val custom = TavlaEngine.pointsFromConfig(mapOf("tavlaNormalPoints" to "2"))
    assertEquals(4, TavlaEngine.pointsFor(TavlaEngine.TYPE_DROP, 2, custom))
  }

  @Test
  fun presets_traditionalAndModern() {
    val traditional = TavlaEngine.rulesForPreset(TavlaEngine.PRESET_TRADITIONAL)!!
    assertEquals(TavlaEngine.Rules(cube = false, katmerli = false, crawford = false), traditional)
    val modern = TavlaEngine.rulesForPreset(TavlaEngine.PRESET_MODERN)!!
    assertEquals(TavlaEngine.Rules(cube = true, katmerli = true, crawford = true), modern)
    assertEquals(TavlaEngine.PRESET_TRADITIONAL, TavlaEngine.presetForRules(traditional))
    assertEquals(TavlaEngine.PRESET_MODERN, TavlaEngine.presetForRules(modern))
    // Ev kuralı karışımı: küp açık, katmerli/Crawford kapalı.
    assertEquals(
      TavlaEngine.PRESET_CUSTOM,
      TavlaEngine.presetForRules(TavlaEngine.Rules(cube = true, katmerli = false, crawford = false)),
    )
  }

  @Test
  fun rulesFromConfig_legacySessionKeepsOldDefaults() {
    // Anahtarsız eski oturum: küp+katmerli+Crawford açık (eski davranış).
    assertEquals(
      TavlaEngine.Rules(cube = true, katmerli = true, crawford = true),
      TavlaEngine.rulesFromConfig(emptyMap()),
    )
    assertEquals(
      TavlaEngine.Rules(cube = false, katmerli = false, crawford = false),
      TavlaEngine.rulesFromConfig(
        mapOf("cube" to "off", "katmerli" to "off", "crawford" to "off")
      ),
    )
  }
}
