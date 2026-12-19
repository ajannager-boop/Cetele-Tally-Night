package com.nagerlabs.cetele.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.AppDatabase
import com.nagerlabs.cetele.core.data.KutGameRepository
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.games.kut.KutMode
import com.nagerlabs.cetele.games.kut.KutSeriesRegistry
import com.nagerlabs.cetele.ui.kut.KutGameViewModel
import com.nagerlabs.cetele.ui.kut.KutScoreEntryScreen
import com.nagerlabs.cetele.ui.kut.KutTaskSelectionScreen
import com.nagerlabs.cetele.ui.tools.ToolsScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Kod denetimi orta bulguları: süreç ölümü sonrası boş Küt alt ekranları ve
 * 6 zar taşması. Süreç ölümü, aynı (bellek içi) veritabanına bağlı taze bir
 * ViewModel ile benzetilir; gerçek uygulama verisine dokunulmaz.
 */
class AuditMediumUiTest {

  @get:Rule val composeRule = createComposeRule()

  /** Aktif Küt oyunu kurar; istenirse ilk turu da açar. Oturum id'sini döner. */
  private fun seedKutGame(db: AppDatabase, openRound: Boolean): Long = runBlocking {
    val playerRepository = PlayerRepository(db.playerDao())
    val names = listOf("Ahmet", "Mehmet", "Ayşe", "Fatma")
    val players =
      names.mapIndexed { index, name ->
        Player(id = playerRepository.addPlayer(name, ""), firstName = name, colorIndex = index)
      }
    val repository = KutGameRepository(db)
    val (sessionId, _) =
      repository.createGame(
        playersSeatOrder = players,
        seriesId = 2,
        mode = KutMode.SELECTABLE,
        firstSpeakerPlayerId = players.first().id,
        taskKeys = KutSeriesRegistry.byId(2).taskKeys,
      )
    if (openRound) {
      repository.createRound(
        sessionId = sessionId,
        roundIndex = 1,
        taskKey = KutSeriesRegistry.byId(2).taskKeys.first(),
        speakerPlayerId = players.first().id,
        mode = KutMode.SELECTABLE,
      )
    }
    sessionId
  }

  @Test
  fun taskSelection_freshViewModel_restoresActiveGame() {
    val db = TestFixtures.inMemoryDb()
    seedKutGame(db, openRound = false)
    // Taze ViewModel = süreç ölümü sonrası durum.
    val viewModel = KutGameViewModel(KutGameRepository(db))
    composeRule.setContent {
      TestTheme {
        KutTaskSelectionScreen(viewModel = viewModel, onBack = {}, onTaskSelected = {})
      }
    }
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.kut_task_selection_sub, "Ahmet"))
      .assertIsDisplayed()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.kut_available_tasks))
      .assertIsDisplayed()
    db.close()
  }

  @Test
  fun scoreEntry_freshViewModel_restoresActiveGame() {
    val db = TestFixtures.inMemoryDb()
    seedKutGame(db, openRound = true)
    val viewModel = KutGameViewModel(KutGameRepository(db))
    composeRule.setContent {
      TestTheme {
        KutScoreEntryScreen(viewModel = viewModel, onBack = {}, onSaved = {})
      }
    }
    // Oyuncu satırları boş açılmamalı.
    composeRule.onNodeWithText("Ahmet").assertIsDisplayed()
    composeRule.onNodeWithText("Mehmet").assertIsDisplayed()
    db.close()
  }

  @Test
  fun sixDice_narrowWidth_allVisibleWithinBounds() {
    composeRule.setContent {
      TestTheme {
        Box(modifier = Modifier.width(320.dp)) { ToolsScreen(onBack = {}) }
      }
    }
    composeRule.onNodeWithText("6").performScrollTo().performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_roll))
      .performScrollTo()
      .performClick()

    val dicePrefix =
      TestFixtures.string(R.string.tools_dice_value_format, 0).substringBefore("0")
    val nodes =
      composeRule
        .onAllNodes(hasContentDescription(dicePrefix, substring = true))
        .fetchSemanticsNodes()
    assertEquals(6, nodes.size)
    // Hiçbir zar 320dp'lik kapsayıcının sağından taşmamalı (FlowRow sarar).
    val density = composeRule.density
    val maxRightPx = with(density) { 320.dp.toPx() }
    nodes.forEach { node ->
      assertTrue(
        "zar taştı: ${node.boundsInRoot}",
        node.boundsInRoot.right <= maxRightPx + 1f,
      )
    }
  }
}
