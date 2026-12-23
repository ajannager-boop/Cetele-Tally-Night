package com.nagerlabs.cetele.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.AppDatabase
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.genericgame.GenericGameScreen
import com.nagerlabs.cetele.ui.genericgame.GenericGameViewModel
import com.nagerlabs.cetele.ui.genericgame.GenericSetupScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/**
 * Generic oyunların uçtan uca akışı: kurulum ekranında oyuncu seç → başlat →
 * panelden bir el kaydet → oyunu bitir → sonuç ekranı. Gerçek ekranlar +
 * gerçek ViewModel + bellek içi Room; cihazdaki veriye dokunulmaz.
 */
class GenericFlowUiTest {

  @get:Rule val composeRule = createComposeRule()

  private val names = listOf("Ahmet", "Mehmet", "Ayşe", "Fatma")

  /** Oyuncuları ekler, kurulum ekranını açar; başlatılınca oyun ekranına geçer. */
  private fun launchSetup(type: GameType): Pair<AppDatabase, GenericGameViewModel> {
    val db = TestFixtures.inMemoryDb()
    runBlocking {
      val repo = PlayerRepository(db.playerDao())
      names.forEach { repo.addPlayer(it, "") }
    }
    val viewModel = TestFixtures.viewModel(db)
    viewModel.configure(type)
    var started by mutableStateOf(false)
    composeRule.setContent {
      TestTheme {
        if (started) {
          GenericGameScreen(viewModel = viewModel, gameType = type, onExitHome = {})
        } else {
          GenericSetupScreen(
            viewModel = viewModel,
            onBack = {},
            onStarted = { started = true },
          )
        }
      }
    }
    // configure() varsayılanları asenkron yükler.
    composeRule.waitUntil(timeoutMillis = 20_000) {
      viewModel.setupState.value.gameType == type &&
        viewModel.setupState.value.players.size == names.size
    }
    return db to viewModel
  }

  private fun selectPlayersAndStart(count: Int) {
    names.take(count).forEach { name ->
      // Seçenek bölümü uzun oyunlarda oyuncu satırları LazyColumn'da
      // compose edilmemiş olabilir; önce kaydırarak görünür yap.
      if (composeRule.onAllNodesWithText(name).fetchSemanticsNodes().isEmpty()) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(name))
      }
      composeRule.onNodeWithText(name).performScrollTo().performClick()
    }
    // İki adımlı kurulum: 1. adım oyuncu seçimi → Devam, 2. adım kurulum → Başlat.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.kut_continue))
      .assertIsEnabled()
      .performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_setup_title))
      .assertIsDisplayed()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_start_game))
      .assertIsEnabled()
      .performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.generic_save_hand))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
  }

  private fun clickSaveHand() {
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_save_hand))
      .performScrollTo()
      .assertIsEnabled()
      .performClick()
  }

  /** El kaydedildikten sonra oyunu bitirir ve sonuç ekranını doğrular. */
  private fun finishAndAssertResult(viewModel: GenericGameViewModel) {
    composeRule.waitUntil(timeoutMillis = 10_000) {
      (viewModel.uiState.value.snapshot?.scoredRoundCount ?: 0) == 1
    }
    // Uzun panellerde bitir düğmesi kaydırma alanının en altında; snackbar/
    // gezinme çubuğu dokunmayı yutabilir. Önce dokunma dene, diyalog
    // açılmazsa düğmenin semantics tıklama eylemini çağır.
    val okText = TestFixtures.string(R.string.common_ok)
    val finishText = TestFixtures.string(R.string.generic_finish_now)
    repeat(3) {
      if (composeRule.onAllNodesWithText(okText).fetchSemanticsNodes().isNotEmpty()) {
        return@repeat
      }
      composeRule.onNodeWithText(finishText).performScrollTo().performClick()
      composeRule.waitForIdle()
      Thread.sleep(700)
    }
    if (composeRule.onAllNodesWithText(okText).fetchSemanticsNodes().isEmpty()) {
      val button =
        composeRule
          .onNode(hasClickAction() and hasAnyDescendant(hasText(finishText)), useUnmergedTree = true)
          .fetchSemanticsNode()
      button.config[SemanticsActions.OnClick].action?.invoke()
      composeRule.waitForIdle()
    }
    composeRule.onNodeWithText(okText).performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) { viewModel.uiState.value.isFinished }
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_home_button))
      .performScrollTo()
      .assertIsDisplayed()
    assertEquals(1, viewModel.uiState.value.snapshot?.scoredRoundCount)
    assertNotNull(viewModel.uiState.value.snapshot?.finishedAt)
  }

  /** İsim çipi (ihaleci/kazanan): tıklanabilir üst öğesi olan isim düğümü. */
  private fun clickPlayerChip(name: String) {
    composeRule
      .onNode(hasText(name) and hasAnyAncestor(hasClickAction()), useUnmergedTree = true)
      .performScrollTo()
      .performClick()
  }

  @Test
  fun setup_twoSteps_validationAndBackPreservesSelection() {
    val (db, _) = launchSetup(GameType.TAVLA)
    val continueText = TestFixtures.string(R.string.kut_continue)
    // 1. adım: oyuncu seçimi; sayı yetersizken Devam kapalı, hata metni görünür.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.kut_select_players_title))
      .assertIsDisplayed()
    composeRule.onNodeWithText(continueText).assertIsNotEnabled()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_exact_players_needed, 2, 0))
      .assertIsDisplayed()
    // Kurulum seçenekleri 1. adımda yok.
    assertEquals(
      0,
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.generic_setup_title))
        .fetchSemanticsNodes()
        .size,
    )
    composeRule.onNodeWithText("Ahmet").performScrollTo().performClick()
    composeRule.onNodeWithText(continueText).assertIsNotEnabled()
    composeRule.onNodeWithText("Mehmet").performScrollTo().performClick()
    composeRule.onNodeWithText(continueText).assertIsEnabled().performClick()
    // 2. adım: kurulum seçenekleri + Başlat.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_setup_title))
      .assertIsDisplayed()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_start_game))
      .assertIsEnabled()
    // Geri: 1. adıma döner, seçimler korunur (Devam hâlâ açık).
    composeRule
      .onNodeWithContentDescription(TestFixtures.string(R.string.common_back))
      .performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.kut_select_players_title))
      .assertIsDisplayed()
    composeRule.onNodeWithText(continueText).assertIsEnabled()
    db.close()
  }

  @Test
  fun snapshotLoadFailureShowsRetryAction() {
    val db = TestFixtures.inMemoryDb()
    val viewModel = TestFixtures.viewModel(db)
    db.close()

    composeRule.setContent {
      TestTheme {
        GenericGameScreen(viewModel = viewModel, gameType = GameType.TAVLA, onExitHome = {})
      }
    }

    composeRule.waitUntil(timeoutMillis = 10_000) { viewModel.uiState.value.loadError }
    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_load_error)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_retry)).assertIsEnabled()
  }

  @Test
  fun king_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.KING)
    selectPlayersAndStart(4)
    // İlk el ceza bölümüdür; sayılar 0 iken toplam uyumsuzluğu onay ister.
    clickSaveHand()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.king_save_anyway))
      .performClick()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun batak_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.BATAK)
    selectPlayersAndStart(4)
    clickPlayerChip("Ahmet")
    // El toplamı 13 olmalı: Ahmet'e 13 el yaz.
    val increase =
      TestFixtures.string(
        R.string.stepper_increase_format,
        "Ahmet " + TestFixtures.string(R.string.batak_hands_title),
      )
    repeat(13) {
      composeRule.onNodeWithContentDescription(increase).performScrollTo().performClick()
    }
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun okey101_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.OKEY_101)
    selectPlayersAndStart(4)
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun okeyClassic_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.OKEY_CLASSIC)
    selectPlayersAndStart(4)
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun pisti_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.PISTI)
    selectPlayersAndStart(2)
    // Geçerli el: sinek 2 bir tarafta, karo 10 öbür tarafta, en çok kart tek tarafta.
    fun check(labelRes: Int, side: Int) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(labelRes))[side]
        .performScrollTo()
        .performClick()
    }
    check(R.string.pisti_sinek2, 0)
    check(R.string.pisti_karo10, 1)
    check(R.string.pisti_most_cards, 0)
    // Kart puanları toplamı 16 olmalı: sinek2(2)+karo10(3)+en çok kart(3)
    // + 4 as + 4 vale = 16.
    fun step(labelRes: Int, times: Int) {
      val increase =
        TestFixtures.string(
          R.string.stepper_increase_format,
          TestFixtures.string(labelRes),
        )
      repeat(times) {
        composeRule
          .onAllNodesWithContentDescription(increase)[0]
          .performScrollTo()
          .performClick()
      }
    }
    step(R.string.pisti_aces, 4)
    step(R.string.pisti_jacks, 4)
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun tavla_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.TAVLA)
    selectPlayersAndStart(2)
    clickPlayerChip("Ahmet")
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }

  @Test
  fun savedHandSnackbarAllowsImmediateUndo() {
    val (db, viewModel) = launchSetup(GameType.TAVLA)
    selectPlayersAndStart(2)
    val snapshot = viewModel.uiState.value.snapshot!!
    viewModel.saveHand(snapshot.playersSeatOrder.associate { it.id to 10 }, emptyMap())
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.snapshot?.scoredRoundCount == 1
    }

    composeRule
      .onNodeWithText(TestFixtures.string(R.string.generic_undo_saved_hand))
      .assertIsDisplayed()
      .performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      viewModel.uiState.value.snapshot?.scoredRoundCount == 0
    }
    db.close()
  }

  @Test
  fun custom_setupStartSaveHandFinish() {
    val (db, viewModel) = launchSetup(GameType.CUSTOM)
    selectPlayersAndStart(2)
    // Serbest skor alanları: iki oyuncuya da puan girilmeden kaydet açılmaz.
    val fields = composeRule.onAllNodes(hasSetTextAction())
    fields[0].performScrollTo().performTextInput("10")
    fields[1].performScrollTo().performTextInput("5")
    clickSaveHand()
    finishAndAssertResult(viewModel)
    db.close()
  }
}
