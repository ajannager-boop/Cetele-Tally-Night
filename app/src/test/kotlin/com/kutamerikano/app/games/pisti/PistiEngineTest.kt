package com.kutamerikano.app.games.pisti

import com.kutamerikano.app.games.pisti.PistiEngine.SideInput
import org.junit.Assert.assertEquals
import org.junit.Test

class PistiEngineTest {

  @Test
  fun emptySide_scoresZero() {
    assertEquals(0, PistiEngine.scoreSide(SideInput()))
  }

  @Test
  fun fullScore_combinesAllComponents() {
    val input =
      SideInput(
        pistiCount = 2,
        valePistiCount = 1,
        aceCount = 3,
        jackCount = 1,
        hasSinek2 = true,
        hasKaro10 = true,
        mostCards = true,
      )
    // 2*10 + 1*20 + 3 + 1 + 2 + 3 + 3 = 52
    assertEquals(52, PistiEngine.scoreSide(input))
  }

  @Test
  fun mostCardsAutoResolvedFromCardsTaken() {
    val a = SideInput(pistiCount = 1, cardsTaken = 20)
    val b = SideInput(pistiCount = 1, cardsTaken = 18)
    val (sA, sB) = PistiEngine.scoreHand(a, b)
    // 1 pisti (10) + en çok kart (3) = 13; 2. taraf sadece pisti (10)
    assertEquals(13, sA)
    assertEquals(10, sB)
  }

  @Test
  fun mostCardsTieGivesNobodyPoints() {
    val a = SideInput(pistiCount = 1, cardsTaken = 17)
    val b = SideInput(pistiCount = 1, cardsTaken = 17)
    val (sA, sB) = PistiEngine.scoreHand(a, b)
    assertEquals(10, sA)
    assertEquals(10, sB)
  }

  @Test
  fun aceAndJackCountsClamped() {
    assertEquals(4, PistiEngine.scoreSide(SideInput(aceCount = 9)))
    assertEquals(0, PistiEngine.scoreSide(SideInput(jackCount = -2)))
  }
}
