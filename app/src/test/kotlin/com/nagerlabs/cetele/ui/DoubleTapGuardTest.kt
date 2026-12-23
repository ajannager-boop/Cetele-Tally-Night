package com.nagerlabs.cetele.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapGuardTest {

  @Test
  fun secondAcquireRejectedUntilRelease() {
    val guard = DoubleTapGuard()
    assertFalse(guard.inProgress.value)
    assertTrue(guard.tryAcquire())
    assertTrue(guard.inProgress.value)
    // Çift dokunma: ikinci çağrı reddedilir.
    assertFalse(guard.tryAcquire())
    guard.release()
    assertFalse(guard.inProgress.value)
    assertTrue(guard.tryAcquire())
    guard.release()
  }
}

class ScoreInputTest {

  @Test
  fun parseManualScore_boundsAndInvalid() {
    assertEquals(0, parseManualScore(""))
    assertEquals(0, parseManualScore("  "))
    assertEquals(42, parseManualScore("42"))
    assertEquals(-42, parseManualScore("-42"))
    assertEquals(1_000_000, parseManualScore("1000000"))
    assertNull(parseManualScore("1000001"))
    assertNull(parseManualScore("-1000001"))
    assertNull(parseManualScore("-"))
    assertNull(parseManualScore("999999999999"))
    assertNull(parseManualScore("12a"))
    assertNull(parseManualScore("100+50-25"))
  }

  @Test
  fun sanitizeInputs_limitLengthAndSign() {
    assertEquals("-1234567", sanitizeManualScoreInput("-123456789"))
    assertEquals("1234567", sanitizeManualScoreInput("123456789"))
    assertEquals("-12", sanitizeManualScoreInput("--12"))
    assertEquals("1234", sanitizeRemainingInput("123456"))
    assertEquals("12", sanitizeRemainingInput("-12"))
  }

  // Küt skor girişi: yalnızca negatif olmayan sayı; ifade/işaret kabul edilmez.
  @Test
  fun nonNegativeScore_onlyDigits() {
    assertEquals(0, parseNonNegativeScore("0"))
    assertEquals(85, parseNonNegativeScore("85"))
    assertEquals(1_000_000, parseNonNegativeScore("1000000"))
    assertNull(parseNonNegativeScore(""))
    assertNull(parseNonNegativeScore("-10"))
    assertNull(parseNonNegativeScore("50+35"))
    assertNull(parseNonNegativeScore("100-50"))
    assertNull(parseNonNegativeScore("1000001"))
    assertEquals("5035", sanitizeNonNegativeScoreInput("50+35"))
    assertEquals("10", sanitizeNonNegativeScoreInput("-10"))
    assertEquals("1234567", sanitizeNonNegativeScoreInput("123456789"))
  }
}
