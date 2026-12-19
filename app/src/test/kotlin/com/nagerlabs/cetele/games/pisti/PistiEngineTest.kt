package com.nagerlabs.cetele.games.pisti

import com.nagerlabs.cetele.games.pisti.PistiEngine.SideInput
import com.nagerlabs.cetele.games.pisti.PistiEngine.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

  // ---- Manuel puan ayarları ----

  @Test
  fun customPoints_fromConfigAndScoring() {
    val points =
      PistiEngine.pointsFromConfig(
        mapOf("pistiPoints" to "5", "pistiMostCardsPoints" to "4")
      )
    assertEquals(5, points.pisti)
    assertEquals(20, points.valePisti) // anahtarsız: yaygın değer
    assertEquals(4, points.mostCards)
    assertEquals(9, PistiEngine.scoreSide(SideInput(pistiCount = 1, mostCards = true), points))
    // Toplam kontrolü manuel puanlarla: 4+4+2+3+4 = 17
    assertEquals(17, points.cardPointsTotal())
    assertEquals(13, points.cardPointsTotal(mostCardsAwarded = false))
  }

  // ---- Engelleyici doğrulama ----

  /** Geçerli el: A 30 kart, B 22 kart; piştiler hariç toplam 16. */
  private fun validA() =
    SideInput(
      pistiCount = 1,
      aceCount = 3,
      jackCount = 2,
      hasSinek2 = true,
      mostCards = true,
      cardsTaken = 30,
    )

  private fun validB() =
    SideInput(aceCount = 1, jackCount = 2, hasKaro10 = true, cardsTaken = 22)

  @Test
  fun validate_validHandWithPisti_passes() {
    assertTrue(PistiEngine.validate(validA(), validB()).isEmpty())
  }

  @Test
  fun validate_pointsTotalCheckedEvenWithPisti() {
    // Pişti varken de piştiler hariç toplam 16 olmalı: karo 10 eksik işaretli.
    val errors = PistiEngine.validate(validA(), validB().copy(hasKaro10 = false))
    assertTrue(ValidationError.POINTS_TOTAL in errors)
    assertTrue(ValidationError.SPECIAL_CARD in errors)
  }

  @Test
  fun validate_cardsTotalMustBe52() {
    val errors = PistiEngine.validate(validA(), validB().copy(cardsTaken = 20))
    assertTrue(ValidationError.CARDS_TOTAL in errors)
    // Yalnız bir taraf girilmişse de engellenir.
    val oneSide = PistiEngine.validate(validA(), validB().copy(cardsTaken = null))
    assertTrue(ValidationError.CARDS_TOTAL in oneSide)
  }

  @Test
  fun validate_aceJackTotalsAndSpecialDuplicates() {
    val aceErrors = PistiEngine.validate(validA().copy(aceCount = 4), validB())
    assertTrue(ValidationError.ACE_JACK_TOTAL in aceErrors)
    val dupErrors = PistiEngine.validate(validA(), validB().copy(hasSinek2 = true))
    assertTrue(ValidationError.SPECIAL_CARD in dupErrors)
    val mostErrors = PistiEngine.validate(validA(), validB().copy(mostCards = true))
    assertTrue(ValidationError.MOST_CARDS_DUPLICATE in mostErrors)
  }

  @Test
  fun validate_countLimitsAndValePistiJacks() {
    val tooMany = PistiEngine.validate(validA().copy(pistiCount = 27), validB())
    assertTrue(ValidationError.COUNT_OUT_OF_RANGE in tooMany)
    val valeTotal =
      PistiEngine.validate(
        validA().copy(valePistiCount = 2, jackCount = 4),
        validB().copy(valePistiCount = 1, jackCount = 0),
      )
    assertTrue(ValidationError.COUNT_OUT_OF_RANGE in valeTotal)
    // Vale piştisi var ama o tarafta 2 vale yok.
    val valeJacks = PistiEngine.validate(validA().copy(valePistiCount = 1, jackCount = 1), validB())
    assertTrue(ValidationError.VALE_PISTI_JACKS in valeJacks)
  }

  @Test
  fun validate_cardsTooFewForMarkedCards() {
    // A 30 yerine 4 kart almış görünüyor ama 3 as + 2 vale + sinek 2 işaretli.
    val errors =
      PistiEngine.validate(
        validA().copy(cardsTaken = 4, mostCards = false),
        validB().copy(cardsTaken = 48, mostCards = true),
      )
    assertTrue(ValidationError.CARDS_TOO_FEW in errors)
  }

  @Test
  fun validate_tieCardsTotal13_passes() {
    val a =
      SideInput(aceCount = 2, jackCount = 2, hasSinek2 = true, cardsTaken = 26)
    val b =
      SideInput(aceCount = 2, jackCount = 2, hasKaro10 = true, cardsTaken = 26)
    assertTrue(PistiEngine.validate(a, b).isEmpty())
  }

  @Test
  fun validate_noMostCardsNoCards_isBlockedByTotal() {
    // Kart sayısı yok, en çok kart işaretli değil: toplam 13 ≠ 16.
    val errors =
      PistiEngine.validate(
        validA().copy(cardsTaken = null, mostCards = false),
        validB().copy(cardsTaken = null),
      )
    assertTrue(ValidationError.POINTS_TOTAL in errors)
  }
}
