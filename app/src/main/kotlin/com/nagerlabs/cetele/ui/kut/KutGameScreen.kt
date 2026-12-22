package com.nagerlabs.cetele.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.games.kut.KutMode
import com.nagerlabs.cetele.games.kut.KutTask
import com.nagerlabs.cetele.ui.design.AdaptivePanelWidth
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.rememberAdaptiveWindow
import com.nagerlabs.cetele.ui.design.BrandLoading
import com.nagerlabs.cetele.ui.design.GameFeedbackKind
import com.nagerlabs.cetele.ui.design.rememberGameFeedback

@Composable
fun KutGameScreen(
  viewModel: KutGameViewModel,
  onExitToHome: () -> Unit,
  onNavigateToTaskSelection: () -> Unit,
  onNavigateToScoreEntry: () -> Unit,
  onFinishGame: () -> Unit,
  modifier: Modifier = Modifier,
  sessionId: Long = 0,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  var showExit by remember { mutableStateOf(false) }
  var showFinishConfirm by remember { mutableStateOf(false) }
  var showPenaltyDialog by remember { mutableStateOf(false) }
  var deletePenaltyTarget by remember { mutableStateOf<KutPenaltyUi?>(null) }
  val feedback = rememberGameFeedback()
  val window = rememberAdaptiveWindow()

  BackHandler { showExit = true }

  LaunchedEffect(sessionId) {
    val current = viewModel.uiState.value
    val needsRestore =
      !current.started || (sessionId > 0 && current.sessionId != sessionId)
    if (needsRestore) {
      if (sessionId > 0) viewModel.restoreGame(sessionId) {} else viewModel.restoreLatestActive {}
    }
  }

  if (!state.started) {
    Scaffold(containerColor = Color.Transparent, modifier = modifier) { innerPadding ->
      if (state.loading) {
        BrandLoading(modifier = Modifier.padding(innerPadding))
      } else {
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            stringResource(R.string.kut_task_not_selected),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    return
  }

  val speaker = state.players.firstOrNull { it.id == state.speakerPlayerId }
  val currentTask = state.currentTaskKey?.let { KutTask.byKey(it) }
  val showLeader = state.players.any { state.totalFor(it.id) != 0 }
  val leaders = if (showLeader) state.leaderPlayerIds() else emptySet()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.game_kut), onBack = { showExit = true }) },
    bottomBar = {
      if (!window.isExpanded) {
        KutGameActions(
          state = state,
          busy = busy,
          onNavigateToTaskSelection = onNavigateToTaskSelection,
          onNavigateToScoreEntry = onNavigateToScoreEntry,
          onAddPenalty = { showPenaltyDialog = true },
          onFinishGame = { showFinishConfirm = true },
          modifier = Modifier.padding(16.dp),
        )
      }
    },
  ) { innerPadding ->
    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
    LazyColumn(
      modifier =
        if (window.isExpanded) Modifier.weight(1f).fillMaxHeight()
        else Modifier.fillMaxHeight().adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              stringResource(R.string.kut_round_format, state.roundIndex, state.totalRounds),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              stringResource(R.string.kut_task_title),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              currentTask?.let { stringResource(it.titleRes) }
                ?: stringResource(R.string.kut_task_not_selected),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            if (currentTask == null && state.roundId == null) {
              Text(
                stringResource(R.string.kut_task_select_first),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            speaker?.let {
              Text(
                "${stringResource(R.string.kut_speaker)}: ${it.fullName}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
      items(state.players, key = { it.id }) { player ->
        KutStandingRow(
          player = player,
          total = state.totalFor(player.id),
          isLeader = player.id in leaders,
          penalties = state.penaltiesFor(player.id),
          onDeletePenalty = { penaltyId ->
            deletePenaltyTarget = state.penalties.firstOrNull { it.id == penaltyId }
          },
        )
      }
    }
    if (window.isExpanded) {
      KutGameActions(
        state = state,
        busy = busy,
        onNavigateToTaskSelection = onNavigateToTaskSelection,
        onNavigateToScoreEntry = onNavigateToScoreEntry,
        onAddPenalty = { showPenaltyDialog = true },
        onFinishGame = { showFinishConfirm = true },
        modifier = Modifier.width(AdaptivePanelWidth).padding(top = 16.dp, end = 16.dp, bottom = 16.dp),
      )
    }
    }
  }

  if (showExit) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { showExit = false },
      title = { Text(stringResource(R.string.kut_exit_title)) },
      text = { Text(stringResource(R.string.kut_exit_confirm)) },
      confirmButton = {
        Button(
          onClick = {
            showExit = false
            onExitToHome()
          }
        ) {
          Text(stringResource(R.string.kut_exit))
        }
      },
      dismissButton = {
        TextButton(onClick = { showExit = false }) { Text(stringResource(R.string.common_cancel)) }
      },
    )
  }

  if (showFinishConfirm) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { showFinishConfirm = false },
      title = { Text(stringResource(R.string.generic_finish_now)) },
      text = { Text(stringResource(R.string.generic_finish_confirm_message)) },
      confirmButton = {
        TextButton(
          onClick = {
            showFinishConfirm = false
            onFinishGame()
          },
          enabled = !busy,
        ) {
          Text(stringResource(R.string.common_ok))
        }
      },
      dismissButton = {
        TextButton(onClick = { showFinishConfirm = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }

  deletePenaltyTarget?.let { penalty ->
    val penaltyLabel = kutPenaltyLabel(penalty.typeKey, penalty.label)
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { deletePenaltyTarget = null },
      title = { Text(stringResource(R.string.penalty_delete_title)) },
      text = {
        Text(
          stringResource(
            R.string.penalty_delete_confirm_format,
            penaltyLabel,
            penalty.points,
          )
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            deletePenaltyTarget = null
            viewModel.deletePenalty(penalty.id)
          }
        ) {
          Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletePenaltyTarget = null }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }

  if (showPenaltyDialog) {
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { showPenaltyDialog = false },
      title = {
        Column {
          Text(stringResource(R.string.kut_add_penalty_to))
          Text(
            "${stringResource(R.string.kut_penalty_isler)} · ${stringResource(R.string.kut_penalty_points_format, state.islerPenaltyPoints)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          state.players.forEach { player ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = {
                  feedback.play(GameFeedbackKind.PENALTY)
                  viewModel.addIslerPenalty(player.id)
                  showPenaltyDialog = false
                },
                modifier = Modifier.weight(1f),
              ) {
                Text(player.fullName, modifier = Modifier.weight(1f))
                Text("+${state.islerPenaltyPoints}")
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showPenaltyDialog = false }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }
}


/** Küt aksiyonları: dar ekranda alt barda, geniş ekranda sağ panelde. */
@Composable
private fun KutGameActions(
  state: KutGameUiState,
  busy: Boolean,
  onNavigateToTaskSelection: () -> Unit,
  onNavigateToScoreEntry: () -> Unit,
  onAddPenalty: () -> Unit,
  onFinishGame: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (state.mode == KutMode.SELECTABLE && state.roundId == null) {
      Button(onClick = onNavigateToTaskSelection, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.kut_select_task))
      }
    } else if (state.roundId != null) {
      Button(onClick = onNavigateToScoreEntry, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.kut_enter_scores))
      }
      OutlinedButton(onClick = onAddPenalty, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.kut_add_penalty))
      }
    }
    OutlinedButton(onClick = onFinishGame, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
      Text(stringResource(R.string.generic_finish_now))
    }
  }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun KutStandingRow(
  player: Player,
  total: Int,
  isLeader: Boolean,
  penalties: List<KutPenaltyUi>,
  onDeletePenalty: (Long) -> Unit,
) {
  BrandCard(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KutAvatar(player)
        Text(
          player.fullName,
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
        )
        if (isLeader) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(
              Icons.Rounded.Star,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              stringResource(R.string.kut_leader),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Text(
          total.toString(),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }
      if (penalties.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          penalties.forEach { penalty ->
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(MaterialTheme.colorScheme.errorContainer)
                  .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val penaltyLabel = kutPenaltyLabel(penalty.typeKey, penalty.label)
              Text(
                "$penaltyLabel: ${if (penalty.points >= 0) "+" else ""}${penalty.points}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              IconButton(
                onClick = { onDeletePenalty(penalty.id) },
                modifier = Modifier.size(28.dp),
              ) {
                Icon(
                  Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.common_delete),
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
