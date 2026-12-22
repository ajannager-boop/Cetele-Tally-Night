package com.nagerlabs.cetele.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.home.HomeScreen
import com.nagerlabs.cetele.ui.home.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class HomeActiveGamesUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun latestGameIsVisibleAndOtherGamesStartCollapsed() {
    val db = TestFixtures.inMemoryDb()
    val playerRepository = PlayerRepository(db.playerDao())
    val genericRepository = GenericGameRepository(db)
    val viewModel = HomeViewModel(playerRepository, genericRepository = genericRepository)

    runBlocking {
      val olderPlayers =
        listOf("Older One", "Older Two").map { name ->
          Player(id = playerRepository.addPlayer(name, ""), firstName = name)
        }
      genericRepository.createSession(GameType.TAVLA, olderPlayers, emptyMap())
      delay(10)
      val latestPlayers =
        listOf("Latest One", "Latest Two").map { name ->
          Player(id = playerRepository.addPlayer(name, ""), firstName = name)
        }
      genericRepository.createSession(GameType.PISTI, latestPlayers, emptyMap())
    }

    composeRule.setContent {
      TestTheme {
        HomeScreen(
          repository = playerRepository,
          onNavigate = {},
          genericRepository = genericRepository,
          viewModel = viewModel,
        )
      }
    }
    composeRule.waitUntil(timeoutMillis = 10_000) { viewModel.activeGames.value.size == 2 }

    composeRule.onNodeWithText(TestFixtures.string(R.string.home_continue_game)).assertIsDisplayed()
    composeRule.onNodeWithText("Latest One, Latest Two").assertIsDisplayed()
    composeRule.onNodeWithText("Older One, Older Two").assertDoesNotExist()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.home_other_active_games, 1))
      .performClick()
    composeRule.onNodeWithText("Older One, Older Two").assertIsDisplayed()

    db.close()
  }
}
