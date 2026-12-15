package com.kutamerikano.app.games.kut

import com.kutamerikano.app.core.data.CustomSeriesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KutEngineTest {

  @Test
  fun totalRounds_excludesArabitiesIncludesFinal() {
    val series = KutSeriesRegistry.byId(1)
    assertEquals(11, series.taskKeys.size)
    assertEquals(12, KutEngine.totalRounds(series, arabitiesEnabled = false))
    // Arabitiş kaldırıldı: arabitiesEnabled=true bile toplamı artırmaz.
    assertEquals(12, KutEngine.totalRounds(series, arabitiesEnabled = true))
  }

  @Test
  fun sequentialOrder_excludesArabitiesFinalLast() {
    val series = KutSeriesRegistry.byId(1)
    val order = KutEngine.sequentialOrder(series, arabitiesEnabled = true)
    assertFalse(KutEngine.ARABITIS_KEY in order)
    assertEquals(KutEngine.FINAL_KEY, order.last())
    assertEquals(KutEngine.totalRounds(series, true), order.size)
    assertEquals(series.taskKeys + KutEngine.FINAL_KEY, order)
  }

  @Test
  fun seriesRegistry_hasSixSeriesWithKnownKeys() {
    assertEquals(6, KutSeriesRegistry.series.size)
    KutSeriesRegistry.series.forEach { series ->
      series.taskKeys.forEach { key ->
        assertTrue("Unknown task key: $key", KutTask.byKey(key) != null)
      }
    }
    assertEquals(11, KutSeriesRegistry.byId(1).taskKeys.size) // Masa Standardı
    assertEquals(5, KutSeriesRegistry.byId(2).taskKeys.size) // Hızlı 5
    assertEquals(13, KutSeriesRegistry.byId(3).taskKeys.size) // Kahvehane 14
    assertEquals(8, KutSeriesRegistry.byId(4).taskKeys.size) // Üçlüler
    assertEquals(16, KutSeriesRegistry.byId(5).taskKeys.size) // Gelişmiş 17
    assertEquals(23, KutSeriesRegistry.byId(6).taskKeys.size) // Maraton 24
    assertEquals(1, KutSeriesRegistry.byId(99).id)
  }

  @Test
  fun series_matchClassicTableLists() {
    // Tüm seriler 1 Üçlü Küt ile başlar
    KutSeriesRegistry.series.forEach { series ->
      assertEquals("one_triple_set", series.taskKeys.first())
      assertEquals(series.taskKeys.size, series.taskKeys.distinct().size)
    }
    // Seri 1 = Masa Standardı (kullanıcının bulduğu klasik 12 oyunluk liste)
    assertEquals(
      listOf(
        "one_triple_set",
        "one_triple_run",
        "two_triple_sets",
        "two_triple_runs",
        "one_triple_set_one_triple_run",
        "one_four_set",
        "one_four_run",
        "two_four_sets",
        "two_four_runs",
        "one_four_set_one_four_run",
        "one_five_run",
      ),
      KutSeriesRegistry.byId(1).taskKeys,
    )
    // Seri 3 = Seri 1 + 2×5'li Seri + 5'li Seri/4'lü Küt (Kahvehane 14)
    val s1 = KutSeriesRegistry.byId(1).taskKeys
    val s3 = KutSeriesRegistry.byId(3).taskKeys
    assertEquals(s1, s3.take(s1.size))
    assertEquals(listOf("two_five_runs", "one_five_run_one_four_set"), s3.drop(s1.size))
    // Seri 4 = sadece 3'lü görevler
    assertTrue(
      KutSeriesRegistry.byId(4).taskKeys.none { it.contains("four") || it.contains("five") }
    )
    // Seri 5 ve 6 çift oyunları içerir
    assertTrue("six_pairs" in KutSeriesRegistry.byId(5).taskKeys)
    assertTrue("seven_pairs" in KutSeriesRegistry.byId(6).taskKeys)
  }

  @Test
  fun regularTasks_cover49PlusTwoNewCombos() {
    assertEquals(51, KutTask.regularTasks.size)
    assertEquals(51, KutTask.regularTasks.map { it.key }.distinct().size)
    assertTrue(KutTask.byKey("one_five_run_one_triple_set") != null)
    assertTrue(KutTask.byKey("one_six_run_one_triple_set") != null)
  }

  @Test
  fun speaker_rotatesFromFirstSpeaker() {
    val seats = listOf(10L, 20L, 30L, 40L)
    assertEquals(20L, KutEngine.speakerPlayerId(seats, 20L, 1))
    assertEquals(30L, KutEngine.speakerPlayerId(seats, 20L, 2))
    assertEquals(20L, KutEngine.speakerPlayerId(seats, 20L, 5))
  }

  @Test
  fun arabitiesAvailability_alwaysFalse() {
    assertFalse(KutEngine.isArabitiesAvailable(true, false, 1, 10, 0))
    assertFalse(KutEngine.isArabitiesAvailable(true, false, 2, 10, 1))
    assertFalse(KutEngine.isArabitiesAvailable(true, true, 3, 10, 2))
    assertFalse(KutEngine.isArabitiesAvailable(true, false, 9, 10, 8))
    assertFalse(KutEngine.isArabitiesAvailable(false, false, 2, 10, 1))
  }

  @Test
  fun evaluateScoreExpression_parsesSignedTerms() {
    assertEquals(85, KutEngine.evaluateScoreExpression("50+35"))
    assertEquals(50, KutEngine.evaluateScoreExpression("100-50"))
    assertEquals(125, KutEngine.evaluateScoreExpression("100+50-25"))
    assertEquals(0, KutEngine.evaluateScoreExpression("0"))
    assertEquals(-10, KutEngine.evaluateScoreExpression("-10"))
    assertEquals(90, KutEngine.evaluateScoreExpression(" 90 "))
  }

  @Test
  fun evaluateScoreExpression_rejectsInvalid() {
    assertNull(KutEngine.evaluateScoreExpression(""))
    assertNull(KutEngine.evaluateScoreExpression("abc"))
    assertNull(KutEngine.evaluateScoreExpression("50+"))
    assertNull(KutEngine.evaluateScoreExpression("+"))
    assertNull(KutEngine.evaluateScoreExpression("5.5"))
  }

  @Test
  fun customSeriesTaskKeys_roundTrip() {
    val keys = listOf("one_triple_set", "three_pairs", "one_five_run")
    assertEquals(keys, CustomSeriesRepository.decodeTaskKeys(CustomSeriesRepository.encodeTaskKeys(keys)))
    assertEquals(emptyList<String>(), CustomSeriesRepository.decodeTaskKeys(""))
    assertEquals(listOf("a", "b"), CustomSeriesRepository.decodeTaskKeys("a,, b ,"))
  }

  @Test
  fun remainingTasks_excludesCompleted() {
    val series = KutSeriesRegistry.byId(1)
    val remaining = KutEngine.remainingTasks(series, setOf(series.taskKeys.first()))
    assertEquals(series.taskKeys.size - 1, remaining.size)
    assertFalse(series.taskKeys.first() in remaining)
  }
}
