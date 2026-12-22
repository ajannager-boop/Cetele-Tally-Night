package com.nagerlabs.cetele.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.AppDatabase
import com.nagerlabs.cetele.core.data.KutGameRepository
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.games.kut.KutMode
import com.nagerlabs.cetele.games.kut.KutSeriesRegistry
import com.nagerlabs.cetele.ui.kut.KutGameViewModel
import com.nagerlabs.cetele.ui.kut.KutGameScreen
import com.nagerlabs.cetele.ui.kut.KutResultScreen
import com.nagerlabs.cetele.ui.kut.KutScoreEntryScreen
import com.nagerlabs.cetele.ui.kut.KutTaskSelectionScreen
import com.nagerlabs.cetele.ui.tools.ToolsScreen
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicBoolean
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
  fun scoreEntry_acceptsSignedNumericScores() {
    val db = TestFixtures.inMemoryDb()
    val sessionId = seedKutGame(db, openRound = true)
    val repository = KutGameRepository(db)
    val viewModel = KutGameViewModel(repository)
    val players = runBlocking { repository.loadSnapshot(sessionId)!!.playersSeatOrder }
    composeRule.setContent {
      TestTheme {
        KutScoreEntryScreen(viewModel = viewModel, onBack = {}, onSaved = {})
      }
    }
    composeRule.waitUntil(timeoutMillis = 10_000) { viewModel.uiState.value.players.size == 4 }

    val scoreFields = composeRule.onAllNodes(hasSetTextAction())
    scoreFields[0].performTextInput("25")
    scoreFields[1].performTextInput("0")
    scoreFields[2].performTextInput("0")
    scoreFields[3].performTextInput("0")
    androidx.test.espresso.Espresso.closeSoftKeyboard()
    composeRule.onAllNodesWithText("−")[0].performClick()
    composeRule.onNodeWithText(TestFixtures.string(R.string.common_save)).performClick()

    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.scoresThisRound[players.first().id] == -25
    }
    db.close()
  }

  @Test
  fun kutGame_canFinishBeforeFinalRound() {
    val db = TestFixtures.inMemoryDb()
    val sessionId = seedKutGame(db, openRound = false)
    val viewModel = KutGameViewModel(KutGameRepository(db))
    val finished = AtomicBoolean(false)
    viewModel.restoreGame(sessionId) {}
    composeRule.setContent {
      TestTheme {
        KutGameScreen(
          viewModel = viewModel,
          onExitToHome = {},
          onNavigateToTaskSelection = {},
          onNavigateToScoreEntry = {},
          onFinishGame = { viewModel.finishGame { finished.set(true) } },
          sessionId = sessionId,
        )
      }
    }
    composeRule.waitUntil(timeoutMillis = 10_000) { viewModel.uiState.value.started }

    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_finish_now)).performClick()
    composeRule.onNodeWithText(TestFixtures.string(R.string.common_ok)).performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) { finished.get() }

    assertTrue(runBlocking { db.gameSessionDao().getById(sessionId)?.finishedAt != null })
    db.close()
  }

  @Test
  fun kutResult_undoSnackbarRemovesSavedScores() {
    val db = TestFixtures.inMemoryDb()
    val sessionId = seedKutGame(db, openRound = true)
    val repository = KutGameRepository(db)
    val viewModel = KutGameViewModel(repository)
    val returnedToEntry = AtomicBoolean(false)
    viewModel.restoreGame(sessionId) {}
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.roundId != null && viewModel.uiState.value.players.size == 4
    }
    val state = viewModel.uiState.value
    viewModel.saveScores(state.players.associate { it.id to 25 }, onSaved = {})
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.scoresThisRound.size == state.players.size
    }

    composeRule.setContent {
      TestTheme {
        KutResultScreen(
          viewModel = viewModel,
          onBack = {},
          onEditScores = { returnedToEntry.set(true) },
          onNextRound = {},
          onFinishGame = {},
        )
      }
    }
    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_finish_now)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.share_score_title)).assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.generic_undo_saved_hand))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_undo_saved_hand)).performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      returnedToEntry.get() && viewModel.uiState.value.scoresThisRound.isEmpty()
    }

    val savedRound = runBlocking { repository.loadSnapshot(sessionId)!!.rounds.single() }
    assertTrue(savedRound.scoresByPlayerId.isEmpty())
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
