package com.nagerlabs.cetele

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.data.CustomSeriesRepository
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.KutGameRepository
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.data.SettingsRepository
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.games.GameSelectionScreen
import com.nagerlabs.cetele.ui.guide.GuideScreen
import com.nagerlabs.cetele.ui.profile.PlayerProfileScreen
import com.nagerlabs.cetele.ui.tools.ToolsScreen
import com.nagerlabs.cetele.ui.widget.ScoreWidgetProvider
import com.nagerlabs.cetele.ui.genericgame.CustomGameCreateScreen
import com.nagerlabs.cetele.ui.genericgame.CustomGamesListScreen
import com.nagerlabs.cetele.ui.genericgame.GenericGameScreen
import com.nagerlabs.cetele.ui.genericgame.GenericGameViewModel
import com.nagerlabs.cetele.ui.genericgame.GenericSetupScreen
import com.nagerlabs.cetele.ui.history.HistoryDetailScreen
import com.nagerlabs.cetele.ui.history.HistoryScreen
import com.nagerlabs.cetele.ui.history.StatisticsScreen
import com.nagerlabs.cetele.ui.home.HomeScreen
import com.nagerlabs.cetele.ui.kut.KutCustomSeriesCreateScreen
import com.nagerlabs.cetele.ui.kut.KutFinishScreen
import com.nagerlabs.cetele.ui.kut.KutFirstSpeakerScreen
import com.nagerlabs.cetele.ui.kut.KutGameScreen
import com.nagerlabs.cetele.ui.kut.KutGameViewModel
import com.nagerlabs.cetele.ui.kut.KutPlayersSelectScreen
import com.nagerlabs.cetele.ui.kut.KutReadyScreen
import com.nagerlabs.cetele.ui.kut.KutResultScreen
import com.nagerlabs.cetele.ui.kut.KutScoreEntryScreen
import com.nagerlabs.cetele.ui.kut.KutSeatOrderScreen
import com.nagerlabs.cetele.ui.kut.KutSetupOptionsScreen
import com.nagerlabs.cetele.ui.kut.KutSetupViewModel
import com.nagerlabs.cetele.ui.kut.KutTaskSelectionScreen
import com.nagerlabs.cetele.ui.players.PlayersScreen
import com.nagerlabs.cetele.ui.settings.SettingsScreen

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
  val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
  val refreshWidget: () -> Unit = { ScoreWidgetProvider.requestUpdate(appContext) }
  val kutGameViewModel: KutGameViewModel =
    viewModel { KutGameViewModel(kutGameRepository, refreshWidget) }
  val genericGameViewModel: GenericGameViewModel =
    viewModel {
      GenericGameViewModel(
        playerRepository,
        genericGameRepository,
        customGameRepository,
        refreshWidget,
      )
    }

  /** Aynı ekranı üst üste eklemez (çift dokunma koruması). */
  fun push(key: NavKey) {
    if (backStack.lastOrNull() != key) backStack.add(key)
  }

  fun popBack() {
    // Kök ekran (Main) asla pop edilmez; boş back stack NavDisplay'i bozar.
    if (backStack.size > 1) backStack.removeLastOrNull()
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
    onBack = { popBack() },
    entryProvider =
      entryProvider {
        entry<Main> {
          HomeScreen(
            repository = playerRepository,
            kutRepository = kutGameRepository,
            genericRepository = genericGameRepository,
            onNavigate = { key -> push(key as NavKey) },
          )
        }
        entry<Games> {
          GameSelectionScreen(
            onBack = { popBack() },
            onGuideClick = { push(Guide) },
            onKutClick = { push(KutPlayersSelect) },
            onGameClick = { type ->
              when (type) {
                GameType.CUSTOM -> push(CustomGames)
                else -> push(GenericSetup(type.name))
              }
            },
          )
        }
        entry<Players> {
          PlayersScreen(
            repository = playerRepository,
            onBack = { popBack() },
            onPlayerClick = { playerId -> push(PlayerProfile(playerId)) },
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
            onOpenDetail = { sessionId -> push(HistoryDetail(sessionId)) },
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
            onFeedbackClick = { push(Feedback) },
          )
        }
        entry<Feedback> {
          com.nagerlabs.cetele.ui.feedback.FeedbackScreen(onBack = { popBack() })
        }

        entry<KutPlayersSelect> {
          KutPlayersSelectScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { push(KutSetupOptions) },
          )
        }
        entry<KutSetupOptions> {
          KutSetupOptionsScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { push(KutSeatOrder) },
            onCreateCustom = { push(KutCustomSeriesCreate) },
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
            onContinue = { push(KutFirstSpeaker) },
          )
        }
        entry<KutFirstSpeaker> {
          KutFirstSpeakerScreen(
            viewModel = kutSetupViewModel,
            onBack = { popBack() },
            onContinue = { push(KutReady) },
          )
        }
        entry<KutReady> {
          KutReadyScreen(
            setupViewModel = kutSetupViewModel,
            gameViewModel = kutGameViewModel,
            onBack = { popBack() },
            onStarted = {
              popToRoot()
              push(KutGame())
            },
          )
        }
        entry<KutGame> { key ->
          KutGameScreen(
            viewModel = kutGameViewModel,
            sessionId = key.sessionId,
            onExitToHome = { popToRoot() },
            onNavigateToTaskSelection = { push(KutTaskSelection) },
            onNavigateToScoreEntry = { push(KutScoreEntry) },
            onFinishGame = {
              kutGameViewModel.finishGame {
                popToRoot()
                push(KutFinish)
              }
            },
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
            onSaved = { push(KutResult) },
          )
        }
        entry<KutResult> {
          KutResultScreen(
            viewModel = kutGameViewModel,
            onBack = { popBack() },
            onEditScores = { popBack() },
            onNextRound = { popToKutGame() },
            onFinishGame = {
              kutGameViewModel.finishGame {
                // Bitmiş oyunun ekranları back stack'te kalmasın: geri tuşu
                // KutFinish'ten ana ekrana döner, bitmiş oyuna değil.
                popToRoot()
                push(KutFinish)
              }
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
              // Seri/mod/ayarlar biten oyundan taşınır (sıfırlanmaz).
              val finished = kutGameViewModel.uiState.value
              kutGameViewModel.resetGameState()
              kutSetupViewModel.prepareRematch(
                seatOrderPlayerIds = finished.seatPlayerIds,
                seriesId = finished.seriesId,
                customSeriesId = finished.customSeriesId,
                mode = finished.mode,
                islerPenaltyPoints = finished.islerPenaltyPoints,
                speakerBonusEnabled = finished.speakerBonusEnabled,
                speakerBonusPoints = finished.speakerBonusPoints,
              )
              popToRoot()
              push(KutSetupOptions)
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
              push(GenericGame(type.name, key.customGameId))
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
            onCreate = { push(CustomGameCreate) },
            onPlay = { game -> push(GenericSetup(GameType.CUSTOM.name, game.id)) },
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
