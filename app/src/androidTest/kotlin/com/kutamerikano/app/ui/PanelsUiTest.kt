package com.kutamerikano.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.PlayerEntity
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.genericgame.BatakPanel
import com.kutamerikano.app.ui.genericgame.PistiPanel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Panel regresyonları: Batak önizleme ölçeği (C) ve undo sonrası giriş
 * geri yükleme (D). İkisi de gerçek panel + gerçek ViewModel ile koşar;
 * veritabanı bellek içidir.
 */
class PanelsUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun batakPreview_withoutBidder_showsRawTricks() {
    val db = TestFixtures.inMemoryDb()
    val viewModel = TestFixtures.viewModel(db)
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.BATAK,
        config = mapOf("mode" to "ihale"),
        totals = mapOf(1L to 0, 2L to 0, 3L to 0, 4L to 0),
      )
    composeRule.setContent {
      TestTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          BatakPanel(viewModel = viewModel, snapshot = snapshot, roundIndex = 0)
        }
      }
    }

    // Ahmet'in aldığı eli 3 yap; ihaleci seçilmeden önizleme ham el (3)
    // göstermeli, el×10 (30) değil. (30 ihale çiplerinde yok.)
    val increaseLabel =
      TestFixtures.string(
        R.string.stepper_increase_format,
        "Ahmet " + TestFixtures.string(R.string.batak_hands_title),
      )
    repeat(3) {
      composeRule.onNodeWithContentDescription(increaseLabel).performScrollTo().performClick()
    }

    composeRule
      .onNodeWithText(TestFixtures.string(R.string.batak_preview_title))
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithText("30").assertDoesNotExist()
    // "3" hem stepper değerinde hem önizleme satırında görünür.
    assertTrue(composeRule.onAllNodesWithText("3").fetchSemanticsNodes().size >= 2)
    db.close()
  }

  @Test
  fun pistiUndo_restoresInputFields() {
    val db = TestFixtures.inMemoryDb()
    val genericRepository = GenericGameRepository(db)
    val viewModel = TestFixtures.viewModel(db)

    val sessionId = runBlocking {
      val p1 = db.playerDao().insert(PlayerEntity(firstName = "Ahmet"))
      val p2 = db.playerDao().insert(PlayerEntity(firstName = "Mehmet"))
      val players =
        listOf(
          com.kutamerikano.app.core.data.Player(id = p1, firstName = "Ahmet"),
          com.kutamerikano.app.core.data.Player(id = p2, firstName = "Mehmet"),
        )
      genericRepository.createSession(GameType.PISTI, players, emptyMap()).first
    }

    viewModel.loadForGame(GameType.PISTI, sessionId)
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.snapshot?.sessionId == sessionId
    }
    val players = viewModel.uiState.value.snapshot!!.playersSeatOrder

    // Bir el kaydet: taraf 1 kart 30, taraf 2 kart 22 (meta sides formatı
    // panelin ürettiğiyle aynı).
    val meta =
      "side0=2:0:3:2:1:0:1:cards:30|side1=1:0:1:2:0:1:0:cards:22"
    viewModel.saveHand(
      scores = mapOf(players[0].id to 41, players[1].id to 12),
      meta = mapOf("sides" to meta),
    )
    composeRule.waitUntil(timeoutMillis = 10_000) {
      (viewModel.uiState.value.snapshot?.scoredRoundCount ?: 0) == 1
    }

    viewModel.undoLastHand()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.restoredHand.value != null &&
        (viewModel.uiState.value.snapshot?.scoredRoundCount ?: -1) == 0
    }
    val snapshotAfterUndo = viewModel.uiState.value.snapshot!!

    composeRule.setContent {
      TestTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          PistiPanel(viewModel = viewModel, snapshot = snapshotAfterUndo, roundIndex = 1)
        }
      }
    }

    // Kart sayısı alanları boş değil, geri yüklenmiş olmalı.
    composeRule.onNodeWithText("30").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("22").performScrollTo().assertIsDisplayed()
    db.close()
  }
}
