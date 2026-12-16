package com.kutamerikano.app.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kutamerikano.app.R
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutSeries
import com.kutamerikano.app.games.kut.KutTask

@Composable
fun KutTaskSelectionScreen(
  viewModel: KutGameViewModel,
  onBack: () -> Unit,
  onTaskSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val series = KutSeries(id = state.seriesId, taskKeys = state.taskKeys)
  val remaining = KutEngine.remainingTasks(series, state.completedTaskKeys)
  val speakerName = state.players.firstOrNull { it.id == state.speakerPlayerId }?.fullName ?: ""

  // Normal görevler bittiğinde Arabitiş son oyundan hemen önce forced olarak açılabilir
  // (aksi halde seçilebilir görev kalmaz); son turda ise Final doğrudan seçilebilir.
  val arabitiesAvailable =
    KutEngine.isArabitiesAvailable(
      enabled = state.arabitiesEnabled,
      used = state.arabitiesUsed,
      roundIndex = state.roundIndex,
      totalRounds = state.totalRounds,
      completedRounds = state.completedTaskKeys.size,
    ) ||
      (state.arabitiesEnabled &&
        !state.arabitiesUsed &&
        remaining.isEmpty() &&
        state.roundIndex < state.totalRounds)
  val arabitiesLockRes =
    when {
      state.arabitiesUsed -> R.string.kut_locked_used
      state.roundIndex <= 1 -> R.string.kut_locked_first_round
      state.roundIndex > state.totalRounds - 2 -> R.string.kut_locked_before_final
      state.completedTaskKeys.size < 1 -> R.string.kut_locked_not_spoken
      else -> R.string.kut_locked_not_spoken
    }

  val arabitiesDone = state.arabitiesUsed || !state.arabitiesEnabled
  val finalAvailable =
    remaining.isEmpty() &&
      (arabitiesDone || state.roundIndex >= state.totalRounds) &&
      !state.isFinalRound

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_task_selection_title), onBack = onBack) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Text(
          stringResource(R.string.kut_task_selection_sub, speakerName),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        Text(
          stringResource(R.string.kut_round_format, state.roundIndex, state.totalRounds),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      item {
        Text(
          stringResource(R.string.kut_available_tasks),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
      items(remaining, key = { it }) { key ->
        val task = KutTask.byKey(key) ?: return@items
        KutTaskRow(
          title = stringResource(task.titleRes),
          enabled = true,
          onClick = { viewModel.selectTask(key) { onTaskSelected() } },
        )
      }

      if (state.arabitiesEnabled) {
        item {
          Text(
            stringResource(R.string.kut_special_games),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp),
          )
        }
        item {
          KutTaskRow(
            title = stringResource(R.string.kut_task_arabitis),
            enabled = arabitiesAvailable,
            lockText = if (arabitiesAvailable) null else stringResource(arabitiesLockRes),
            onClick = {
              if (arabitiesAvailable) {
                viewModel.selectTask(KutEngine.ARABITIS_KEY) { onTaskSelected() }
              }
            },
          )
        }
      }

      item {
        Text(
          stringResource(R.string.kut_special_games),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 16.dp),
        )
      }
      item {
        KutTaskRow(
          title = stringResource(R.string.kut_task_final_round),
          enabled = finalAvailable,
          lockText = if (finalAvailable) null else stringResource(R.string.kut_locked_final),
          onClick = {
            if (finalAvailable) {
              viewModel.selectTask(KutEngine.FINAL_KEY) { onTaskSelected() }
            }
          },
        )
      }
    }
  }
}

@Composable
private fun KutTaskRow(
  title: String,
  enabled: Boolean,
  lockText: String? = null,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(
          if (enabled) MaterialTheme.colorScheme.surface
          else MaterialTheme.colorScheme.surfaceVariant,
        )
        .clickable(enabled = enabled, onClick = onClick)
        .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color =
          if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (lockText != null) {
        Text(
          lockText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (!enabled) {
      Box(
        modifier =
          Modifier.size(36.dp).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
