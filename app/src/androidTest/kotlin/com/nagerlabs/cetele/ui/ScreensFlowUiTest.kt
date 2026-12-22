package com.nagerlabs.cetele.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.LanguageSetting
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.data.SettingsRepository
import com.nagerlabs.cetele.core.data.ThemeSetting
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.genericgame.CustomGameCreateScreen
import com.nagerlabs.cetele.ui.genericgame.CustomGamesListScreen
import com.nagerlabs.cetele.ui.guide.GuideScreen
import com.nagerlabs.cetele.ui.history.HistoryDetailScreen
import com.nagerlabs.cetele.ui.history.HistoryScreen
import com.nagerlabs.cetele.ui.history.StatisticsScreen
import com.nagerlabs.cetele.ui.players.PlayersScreen
import com.nagerlabs.cetele.ui.profile.PlayerProfileScreen
import com.nagerlabs.cetele.ui.settings.SettingsScreen
import com.nagerlabs.cetele.ui.tools.ToolsScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Oyun dışı ekranların açılış + temel etkileşim kilitleri: oyuncular
 * (ekle/arşivle), araçlar, ayarlar (tema/dil), rehber, geçmiş/istatistik/
 * profil, özel oyun oluşturma. Bellek içi DB kullanılır; ayarlar testi
 * test uygulamasının kendi DataStore'una yazar ve eski değeri geri yükler.
 */
class ScreensFlowUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun players_addThenArchive() {
    val db = TestFixtures.inMemoryDb()
    val repository = PlayerRepository(db.playerDao())
    composeRule.setContent {
      TestTheme { PlayersScreen(repository = repository, onBack = {}) }
    }
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.players_empty_title))
      .assertIsDisplayed()

    // Ekle: FAB → form → kaydet.
    composeRule
      .onNodeWithContentDescription(TestFixtures.string(R.string.players_add))
      .performClick()
    // İlk metin alanı arama kutusu; ad alanı etiketiyle bulunur.
    composeRule
      .onNode(
        hasSetTextAction() and
          hasAnyDescendant(hasText(TestFixtures.string(R.string.field_first_name))),
        useUnmergedTree = true,
      )
      .performTextInput("Ahmet")
    // Klavye diyalog düğmesini örtebilir.
    androidx.test.espresso.Espresso.closeSoftKeyboard()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(TestFixtures.string(R.string.common_save)).performClick()
    // Diyalog kapanıp oyuncu listede görünene kadar bekle (metin alanı da
    // "Ahmet" içerdiği için yalnızca isim varlığı yetmez).
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.common_save))
        .fetchSemanticsNodes()
        .isEmpty() &&
        composeRule.onAllNodesWithText("Ahmet").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("Ahmet").assertIsDisplayed()

    // Arşivle: kaldır → onay → listeden düşer, kayıt DB'de arşivli kalır.
    // Kart tıklanabilir olduğu için semantics birleşir; ikon unmerged ağaçta.
    composeRule
      .onNodeWithContentDescription(
        TestFixtures.string(R.string.player_remove_action),
        useUnmergedTree = true,
      )
      .performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.player_remove_action))
      .performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule.onAllNodesWithText("Ahmet").fetchSemanticsNodes().isEmpty()
    }
    val stored = runBlocking { db.playerDao().getAllOnce() }
    assertEquals(1, stored.size)
    assertTrue(stored.single().archived)
    db.close()
  }

  @Test
  fun tools_coinAndNamePicker() {
    composeRule.setContent { TestTheme { ToolsScreen(onBack = {}) } }
    composeRule.onNodeWithText(TestFixtures.string(R.string.tools_title)).assertIsDisplayed()

    // Yazı-tura: sonuç görünür.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_coin_flip))
      .performScrollTo()
      .performClick()
    val heads = TestFixtures.string(R.string.tools_coin_heads)
    val tails = TestFixtures.string(R.string.tools_coin_tails)
    assertTrue(
      composeRule.onAllNodesWithText(heads).fetchSemanticsNodes().isNotEmpty() ||
        composeRule.onAllNodesWithText(tails).fetchSemanticsNodes().isNotEmpty()
    )

    // Sayaç bölümü ve başlat düğmesi yerinde.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_timer_start))
      .performScrollTo()
      .assertIsDisplayed()

    // İsim kurası: boşken hata, isim girince sonuç.
    composeRule
      .onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText(TestFixtures.string(R.string.tools_name_pick)))
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_name_pick))
      .performClick()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_name_empty))
      .performScrollTo()
      .assertIsDisplayed()
    composeRule
      .onAllNodes(hasSetTextAction())[0]
      .performScrollTo()
      .performTextInput("Ahmet\nMehmet")
    composeRule
      .onNode(hasScrollToNodeAction())
      .performScrollToNode(hasText(TestFixtures.string(R.string.tools_name_pick)))
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.tools_name_pick))
      .performClick()
    // Seçilen isim, metin alanındaki içerikten ayrı bir düğüm olarak görünür.
    composeRule.waitUntil(timeoutMillis = 5_000) {
      composeRule.onAllNodesWithText("Ahmet").fetchSemanticsNodes().isNotEmpty() ||
        composeRule.onAllNodesWithText("Mehmet").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun settings_themeAndLanguageChange() {
    val db = TestFixtures.inMemoryDb()
    val repository = SettingsRepository(TestFixtures.context)
    val initial = runBlocking { repository.settings.first() }
    try {
      composeRule.setContent {
        TestTheme {
          SettingsScreen(
            repository = repository,
            backupRepository = GenericGameRepository(db),
            onBack = {},
            onLanguageApplied = {},
          )
        }
      }
      composeRule
        .onNodeWithText(TestFixtures.string(R.string.settings_title))
        .assertIsDisplayed()

      composeRule
        .onNodeWithText(TestFixtures.string(R.string.settings_theme_light))
        .performScrollTo()
        .performClick()
      composeRule.waitUntil(timeoutMillis = 10_000) {
        runBlocking { repository.settings.first().theme } == ThemeSetting.LIGHT
      }

      composeRule
        .onNodeWithText(TestFixtures.string(R.string.settings_language_en))
        .performScrollTo()
        .performClick()
      composeRule.waitUntil(timeoutMillis = 10_000) {
        runBlocking { repository.settings.first().language } == LanguageSetting.ENGLISH
      }
    } finally {
      // Test uygulamasının ayarlarını eski haline döndür.
      runBlocking {
        repository.setTheme(initial.theme)
        repository.setLanguage(initial.language)
      }
      db.close()
    }
  }

  @Test
  fun guide_expandKingShowsBody() {
    composeRule.setContent { TestTheme { GuideScreen(onBack = {}) } }
    composeRule.onNodeWithText(TestFixtures.string(R.string.guide_title)).assertIsDisplayed()
    // GuideBody başlık satırlarının sonundaki ':' işaretini kaldırır.
    val heading =
      TestFixtures.string(R.string.guide_king_body)
        .lineSequence()
        .first()
        .trim()
        .removeSuffix(":")
    composeRule.onNodeWithText(heading).assertDoesNotExist()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.game_king))
      .performScrollTo()
      .performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule.onAllNodesWithText(heading).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText(heading).assertIsDisplayed()
  }

  @Test
  fun historyStatisticsProfile_openWithFinishedGame() {
    val db = TestFixtures.inMemoryDb()
    val playerRepository = PlayerRepository(db.playerDao())
    val genericRepository = GenericGameRepository(db)
    val (ahmetId, sessionId) =
      runBlocking {
        val ahmet = playerRepository.addPlayer("Ahmet", "")
        val mehmet = playerRepository.addPlayer("Mehmet", "")
        val players =
          listOf(
            Player(id = ahmet, firstName = "Ahmet"),
            Player(id = mehmet, firstName = "Mehmet"),
          )
        val (session, mapping) =
          genericRepository.createSession(GameType.TAVLA, players, emptyMap())
        val round = genericRepository.createRound(session, 1, emptyMap())
        genericRepository.saveScores(round, mapping, mapOf(ahmet to 5, mehmet to 3))
        genericRepository.finishGame(session)
        ahmet to session
      }

    var screen by mutableStateOf("history")
    var detailId by mutableStateOf(0L)
    composeRule.setContent {
      TestTheme {
        when (screen) {
          "history" ->
            HistoryScreen(
              repository = genericRepository,
              onBack = {},
              onOpenDetail = {
                detailId = it
                screen = "detail"
              },
            )
          "detail" ->
            HistoryDetailScreen(
              repository = genericRepository,
              sessionId = detailId,
              onBack = {},
            )
          "stats" -> StatisticsScreen(repository = genericRepository, onBack = {})
          else ->
            PlayerProfileScreen(
              playerRepository = playerRepository,
              genericRepository = genericRepository,
              playerId = ahmetId,
              onBack = {},
            )
        }
      }
    }

    // Geçmiş: bitmiş oyun kartı + kazanan satırı.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.history_title))
      .assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.history_winners_format, "Ahmet"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    // Karta dokun → detay.
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.history_winners_format, "Ahmet"))
      .performScrollTo()
      .performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) { screen == "detail" }
    assertEquals(sessionId, detailId)
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.history_detail_title))
      .assertIsDisplayed()

    // İstatistik: toplam oyun satırı.
    screen = "stats"
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.statistics_title))
      .assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.stats_total_games))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    // Profil: oyun sayısı satırı.
    screen = "profile"
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.player_profile_title))
      .assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 10_000) {
      composeRule
        .onAllNodesWithText(TestFixtures.string(R.string.profile_games_format, 1))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    db.close()
  }

  @Test
  fun customGame_createAppearsInList() {
    val db = TestFixtures.inMemoryDb()
    val repository = CustomGameRepository(db)
    var creating by mutableStateOf(false)
    composeRule.setContent {
      TestTheme {
        if (creating) {
          CustomGameCreateScreen(
            repository = repository,
            onBack = { creating = false },
            onSaved = { creating = false },
          )
        } else {
          CustomGamesListScreen(
            repository = repository,
            onBack = {},
            onCreate = { creating = true },
            onPlay = {},
          )
        }
      }
    }
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.custom_game_create_button))
      .performClick()
    composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Bizim Oyun")
    composeRule.onNodeWithText(TestFixtures.string(R.string.common_save)).performClick()
    composeRule.waitUntil(timeoutMillis = 10_000) { !creating }
    composeRule.onNodeWithText("Bizim Oyun").performScrollTo().assertIsDisplayed()
    db.close()
  }
}
