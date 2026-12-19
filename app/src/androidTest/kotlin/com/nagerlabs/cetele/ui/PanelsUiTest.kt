package com.nagerlabs.cetele.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.PlayerEntity
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.genericgame.BatakPanel
import com.nagerlabs.cetele.ui.genericgame.PistiPanel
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
          com.nagerlabs.cetele.core.data.Player(id = p1, firstName = "Ahmet"),
          com.nagerlabs.cetele.core.data.Player(id = p2, firstName = "Mehmet"),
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

  @Test
  fun batakPanel_formSurvivesSaveableRestore() {
    // Döndürme/süreç ölümü: ihaleci/teklif/koz/eller saveable durumdan
    // geri gelmeli, sıfırlanmamalı.
    val db = TestFixtures.inMemoryDb()
    val viewModel = TestFixtures.viewModel(db)
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.BATAK,
        config = mapOf("mode" to "ihale"),
        totals = mapOf(1L to 0, 2L to 0, 3L to 0, 4L to 0),
      )
    // Süreç ölümü benzetimi: saveable kayıt defteri kaydedilip panel
    // sökülür, yeni kayıt defteriyle (kayıtlı değerlerle) yeniden kurulur.
    val firstRegistry = SaveableStateRegistry(restoredValues = null) { true }
    val registryState = mutableStateOf<SaveableStateRegistry>(firstRegistry)
    val showState = mutableStateOf(true)
    composeRule.setContent {
      CompositionLocalProvider(LocalSaveableStateRegistry provides registryState.value) {
        TestTheme {
          if (showState.value) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
              BatakPanel(viewModel = viewModel, snapshot = snapshot, roundIndex = 1)
            }
          }
        }
      }
    }

    // İhaleci Ahmet, teklif 90, koz Kupa, Ahmet'in eli 3.
    composeRule
      .onAllNodesWithText("Ahmet")
      .filterToOne(hasClickAction())
      .performScrollTo()
      .performClick()
    composeRule.onNodeWithText("90").performScrollTo().performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.suit_hearts))
      .performScrollTo()
      .performClick()
    val increaseLabel =
      TestFixtures.string(
        R.string.stepper_increase_format,
        "Ahmet " + TestFixtures.string(R.string.batak_hands_title),
      )
    repeat(3) {
      composeRule.onNodeWithContentDescription(increaseLabel).performScrollTo().performClick()
    }

    val savedValues = firstRegistry.performSave()
    composeRule.runOnIdle { showState.value = false }
    composeRule.runOnIdle {
      registryState.value = SaveableStateRegistry(restoredValues = savedValues) { true }
      showState.value = true
    }

    composeRule
      .onAllNodesWithText("Ahmet")
      .filterToOne(hasClickAction())
      .performScrollTo()
      .assertIsSelected()
    composeRule.onNodeWithText("90").performScrollTo().assertIsSelected()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.suit_hearts))
      .performScrollTo()
      .assertIsSelected()
    // El sayısı 3 korunmuş: stepper değeri + önizleme satırı (ihaleci
    // seçili, teklif 90, el 3 < 9: battı, el-kadar profilinde önizleme -9).
    assertTrue(composeRule.onAllNodesWithText("3").fetchSemanticsNodes().isNotEmpty())
    composeRule.onNodeWithText("-9").performScrollTo().assertIsDisplayed()
    db.close()
  }
}
