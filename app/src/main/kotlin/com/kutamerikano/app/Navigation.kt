package com.kutamerikano.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.kutamerikano.app.core.data.CustomGameRepository
import com.kutamerikano.app.core.data.CustomSeriesRepository
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.KutGameRepository
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.data.SettingsRepository
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.games.GameSelectionScreen
import com.kutamerikano.app.ui.guide.GuideScreen
import com.kutamerikano.app.ui.profile.PlayerProfileScreen
import com.kutamerikano.app.ui.tools.ToolsScreen
import com.kutamerikano.app.ui.genericgame.CustomGameCreateScreen
import com.kutamerikano.app.ui.genericgame.CustomGamesListScreen
import com.kutamerikano.app.ui.genericgame.GenericGameScreen
import com.kutamerikano.app.ui.genericgame.GenericGameViewModel
import com.kutamerikano.app.ui.genericgame.GenericSetupScreen
import com.kutamerikano.app.ui.history.HistoryDetailScreen
import com.kutamerikano.app.ui.history.HistoryScreen
import com.kutamerikano.app.ui.history.StatisticsScreen
import com.kutamerikano.app.ui.home.HomeScreen
import com.kutamerikano.app.ui.kut.KutCustomSeriesCreateScreen
import com.kutamerikano.app.ui.kut.KutFinishScreen
import com.kutamerikano.app.ui.kut.KutFirstSpeakerScreen
import com.kutamerikano.app.ui.kut.KutGameScreen
import com.kutamerikano.app.ui.kut.KutGameViewModel
import com.kutamerikano.app.ui.kut.KutPlayersSelectScreen
import com.kutamerikano.app.ui.kut.KutReadyScreen
import com.kutamerikano.app.ui.kut.KutResultScreen
import com.kutamerikano.app.ui.kut.KutScoreEntryScreen
import com.kutamerikano.app.ui.kut.KutSeatOrderScreen
import com.kutamerikano.app.ui.kut.KutSetupOptionsScreen
import com.kutamerikano.app.ui.kut.KutSetupViewModel
import com.kutamerikano.app.ui.kut.KutTaskSelectionScreen
import com.kutamerikano.app.ui.placeholder.PlaceholderScreen
import com.kutamerikano.app.ui.players.PlayersScreen
import com.kutamerikano.app.ui.settings.SettingsScreen

@Composable
fun MainNavigation(
  playerRepository: PlayerRepository,
  kutGameRepository: KutGameRepository,
  customSeriesRepository: CustomSeriesRepository,
  settingsRepository: SettingsRepository,
  genericGameRepository: GenericGameRepository,
  customGameRepository: CustomGameRepository,
  onLanguageApplied: () -> Unit,
) {
  val backStack = rememberNavBackStack(Main)
  val kutSetupViewModel: KutSetupViewModel =
    viewModel { KutSetupViewModel(playerRepository, customSeriesRepository) }
  val kutGameViewModel: KutGameViewModel = viewModel { KutGameViewModel(kutGameRepository) }
  val genericGameViewModel: GenericGameViewModel =
    viewModel { GenericGameViewModel(playerRepository, genericGameRepository, customGameRepository) }

  fun popBack() {
    backStack.removeLastOrNull()
  }

  fun popToRoot() {
    while (backStack.size > 1) {
      backStack.removeLastOrNull()
    }
  }

  fun popToKutGame() {
    while (backStack.isNotEmpty() && backStack.last() !is KutGame) {
      backStack.removeLastOrNull()
    }
  }

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<Main> {
          HomeScreen(
            repository = playerRepository,
            kutRepository = kutGameRepository,
            genericRepository = genericGameRepository,
            onNavigate = { key -> backStack.add(key as NavKey) },
          )
        }
        entry<Games> {
          GameSelectionScreen(
            onBack = { popBack() },
            onGuideClick = { backStack.add(Guide) },
            onKutClick = { backStack.add(KutPlayersSelect) },
            onGameClick = { type ->
              when (type) {
                GameType.CUSTOM -> backStack.add(CustomGames)
                else -> backStack.add(GenericSetup(type.name))
              }
            },
          )
        }
        entry<Players> {
          PlayersScreen(
            repository = playerRepository,
            onBack = { popBack() },
            onPlayerClick = { playerId -> backStack.add(PlayerProfile(playerId)) },
          )
        }
        entry<PlayerProfile> { key ->
          PlayerProfileScreen(
            playerRepository = playerRepository,
            genericRepository = genericGameRepository,
            playerId = key.playerId,
            onBack = { popBack() },
          )
        }
        entry<Tools> {
          ToolsScreen(onBack = { popBack() })
        }
        entry<Guide> {
          GuideScreen(onBack = { popBack() })
        }
        entry<History> {
          HistoryScreen(
            repository = genericGameRepository,
            onBack = { popBack() },
            onOpenDetail = { sessionId -> backStack.add(HistoryDetail(sessionId)) },
          )
        }
        entry<HistoryDetail> { key ->
          HistoryDetailScreen(
            repository = genericGameRepository,
            sessionId = key.sessionId,
            onBack = { popBack() },
          )
        }
        entry<Statistics> {
          StatisticsScreen(
            repository = genericGameRepository,
            onBack = { popBack() },
          )
        }
        entry<Settings> {
          SettingsScreen(
            repository = settingsRepository,
            backupRepository = genericGameRepository,
            onBack = { popBack() },
            onLanguageApplied = onLanguageApplied,
            onFeedbackClick = { backStack.add(Feedback) },
          )
        }
        entry<Feedback> {
          com.kutamerikano.app.ui.feedback.FeedbackScreen(onBack = { popBack() })
        }

        entry<KutPlayersSelect> {
          KutPlayersSelectScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { backStack.add(KutSetupOptions) },
          )
        }
        entry<KutSetupOptions> {
          KutSetupOptionsScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { backStack.add(KutSeatOrder) },
            onCreateCustom = { backStack.add(KutCustomSeriesCreate) },
          )
        }
        entry<KutCustomSeriesCreate> {
          KutCustomSeriesCreateScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onSaved = { popBack() },
          )
        }
        entry<KutSeatOrder> {
          KutSeatOrderScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { backStack.add(KutFirstSpeaker) },
          )
        }
        entry<KutFirstSpeaker> {
          KutFirstSpeakerScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { backStack.add(KutReady) },
          )
        }
        entry<KutReady> {
          KutReadyScreen(
            setupViewModel = kutSetupViewModel,
            gameViewModel = kutGameViewModel,
            onBack = { popBack() },
            onStarted = {
              popToRoot()
              backStack.add(KutGame())
            },
          )
        }
        entry<KutGame> { key ->
          KutGameScreen(
            viewModel = kutGameViewModel,
            sessionId = key.sessionId,
            onExitToHome = { popToRoot() },
            onNavigateToTaskSelection = { backStack.add(KutTaskSelection) },
            onNavigateToScoreEntry = { backStack.add(KutScoreEntry) },
          )
        }
        entry<KutTaskSelection> {
          KutTaskSelectionScreen(
            viewModel = kutGameViewModel,
            onBack = { popBack() },
            onTaskSelected = { popBack() },
          )
        }
        entry<KutScoreEntry> {
          KutScoreEntryScreen(
            viewModel = kutGameViewModel,
            onBack = { popBack() },
            onSaved = { backStack.add(KutResult) },
          )
        }
        entry<KutResult> {
          KutResultScreen(
            viewModel = kutGameViewModel,
            onBack = { popBack() },
            onEditScores = { popBack() },
            onNextRound = { popToKutGame() },
            onFinishGame = {
              kutGameViewModel.finishGame { backStack.add(KutFinish) }
            },
          )
        }
        entry<KutFinish> {
          KutFinishScreen(
            viewModel = kutGameViewModel,
            onHome = {
              kutGameViewModel.resetGameState()
              kutSetupViewModel.resetForNewSetup()
              popToRoot()
            },
            onRematch = {
              val seatIds = kutGameViewModel.uiState.value.seatPlayerIds
              kutGameViewModel.resetGameState()
              kutSetupViewModel.prepareRematch(seatIds)
              popToRoot()
              backStack.add(KutSetupOptions)
            },
          )
        }
        entry<GenericSetup> { key ->
          val type = runCatching { GameType.valueOf(key.gameType) }.getOrNull() ?: GameType.CUSTOM
          androidx.compose.runtime.LaunchedEffect(key) {
            genericGameViewModel.configure(type, key.customGameId)
          }
          GenericSetupScreen(
            viewModel = genericGameViewModel,
            onBack = { popBack() },
            onStarted = {
              popToRoot()
              backStack.add(GenericGame(type.name, key.customGameId))
            },
          )
        }
        entry<GenericGame> { key ->
          val type = runCatching { GameType.valueOf(key.gameType) }.getOrNull() ?: GameType.CUSTOM
          GenericGameScreen(
            viewModel = genericGameViewModel,
            gameType = type,
            sessionId = key.sessionId,
            onExitHome = {
              genericGameViewModel.resetForNewGame()
              popToRoot()
            },
          )
        }
        entry<CustomGames> {
          CustomGamesListScreen(
            repository = customGameRepository,
            onBack = { popBack() },
            onCreate = { backStack.add(CustomGameCreate) },
            onPlay = { game -> backStack.add(GenericSetup(GameType.CUSTOM.name, game.id)) },
          )
        }
        entry<CustomGameCreate> {
          CustomGameCreateScreen(
            repository = customGameRepository,
            onBack = { popBack() },
            onSaved = { popBack() },
          )
        }
      },
  )
}
