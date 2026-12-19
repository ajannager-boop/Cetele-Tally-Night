package com.kutamerikano.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.data.PlayerEntity
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.history.StatisticsScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Regresyon (paket B): istatistikte en iyi/en kötü yönü oyun türüne göre.
 * Batak'ta yüksek kazandığı için en iyi=max; 101'de düşük kazandığı için
 * en iyi=min olmalı. Satırlar oyun türü bazlı, ölçekler karışmaz.
 */
class StatisticsUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun bestWorstDirection_perGameType() {
    val db = TestFixtures.inMemoryDb()
    val repository = GenericGameRepository(db)

    runBlocking {
      val ahmetId = db.playerDao().insert(PlayerEntity(firstName = "Ahmet"))
      val mehmetId = db.playerDao().insert(PlayerEntity(firstName = "Mehmet"))
      val ayseId = db.playerDao().insert(PlayerEntity(firstName = "Ayşe"))
      val fatmaId = db.playerDao().insert(PlayerEntity(firstName = "Fatma"))
      val four =
        listOf(
          Player(ahmetId, "Ahmet"),
          Player(mehmetId, "Mehmet"),
          Player(ayseId, "Ayşe"),
          Player(fatmaId, "Fatma"),
        )

      suspend fun finishedGame(type: GameType, totals: Map<Long, Int>) {
        val (sessionId, mapping) = repository.createSession(type, four, emptyMap())
        val roundId = repository.createRound(sessionId, 0, emptyMap())
        repository.saveScores(roundId, mapping, totals)
        repository.finishGame(sessionId)
      }

      // Batak (yüksek kazanır): Ahmet 120 ve 40 -> en iyi 120, en kötü 40.
      finishedGame(GameType.BATAK, mapOf(ahmetId to 120, mehmetId to 10, ayseId to 20, fatmaId to 30))
      finishedGame(GameType.BATAK, mapOf(ahmetId to 40, mehmetId to 90, ayseId to 20, fatmaId to 30))
      // 101 (düşük kazanır): Ahmet 300 ve 900 -> en iyi 300, en kötü 900.
      finishedGame(GameType.OKEY_101, mapOf(ahmetId to 300, mehmetId to 500, ayseId to 600, fatmaId to 700))
      finishedGame(GameType.OKEY_101, mapOf(ahmetId to 900, mehmetId to 500, ayseId to 600, fatmaId to 700))
    }

    composeRule.setContent {
      TestTheme { StatisticsScreen(repository = repository, onBack = {}) }
    }

    // Ahmet kartındaki oyun bazlı satırlar; ortalama ondalık ayracı locale'e
    // göre değişebildiği için iki varyant da kabul edilir.
    fun assertStatLine(type: GameType, averages: List<String>, best: Int, worst: Int, games: Int) {
      val title = TestFixtures.string(type.titleRes)
      val candidates =
        averages.map { avg ->
          TestFixtures.string(R.string.stats_by_game_format, title, avg, best, worst, games)
        }
      composeRule.waitUntil(timeoutMillis = 10_000) {
        candidates.any {
          composeRule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()
        }
      }
      val found =
        candidates.first {
          composeRule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()
        }
      composeRule.onNodeWithText(found).performScrollTo().assertIsDisplayed()
    }

    assertStatLine(GameType.BATAK, listOf("80,0", "80.0"), best = 120, worst = 40, games = 2)
    assertStatLine(GameType.OKEY_101, listOf("600,0", "600.0"), best = 300, worst = 900, games = 2)
    assertTrue(true)
    db.close()
  }
}
