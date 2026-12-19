package com.kutamerikano.app.ui.kut

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kutamerikano.app.R
import com.kutamerikano.app.games.kut.KutTask
import com.kutamerikano.app.util.shareScoreSnapshot
import com.kutamerikano.app.ui.design.BrandCard
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.GameFeedbackKind
import com.kutamerikano.app.ui.design.rememberGameFeedback

@Composable
fun KutResultScreen(
  viewModel: KutGameViewModel,
  onBack: () -> Unit,
  onEditScores: () -> Unit,
  onNextRound: () -> Unit,
  onFinishGame: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!rememberKutGameRestored(viewModel, stringResource(R.string.kut_result_title), onBack)) return
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  val appContext = LocalContext.current
  val currentTask = state.currentTaskKey?.let { KutTask.byKey(it) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_result_title), onBack = onBack) },
    bottomBar = {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (state.isFinalRound) {
          Button(onClick = onFinishGame, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.kut_finish_game))
          }
        } else {
          Button(
            onClick = {
              viewModel.advanceRound()
              onNextRound()
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.kut_next_round))
          }
        }
        OutlinedButton(onClick = onEditScores, modifier = Modifier.fillMaxWidth()) {
          Text(stringResource(R.string.kut_edit_scores))
        }
        OutlinedButton(
          onClick = {
            val snapshot = viewModel.snapshotForShare()
            if (snapshot != null) {
              shareScoreSnapshot(appContext, snapshot)
            }
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null)
          Text(stringResource(R.string.share_score_title), modifier = Modifier.padding(start = 8.dp))
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            stringResource(R.string.kut_round_format, state.roundIndex, state.totalRounds),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          currentTask?.let {
            Text(
              stringResource(it.titleRes),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("", modifier = Modifier.weight(1f))
          Text(
            stringResource(R.string.kut_round_points),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            stringResource(R.string.kut_total_points),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp),
          )
        }
      }
      items(state.players, key = { it.id }) { player ->
        val remaining = state.scoresThisRound[player.id] ?: 0
        val penalty = state.penaltyPointsFor(player.id)
        val speakerBonus = state.speakerBonusPointsFor(player.id)
        val roundPoints = remaining + penalty + speakerBonus
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            KutAvatar(player, sizeDp = 40)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                player.fullName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                stringResource(R.string.kut_breakdown_format, remaining, penalty) +
                  if (speakerBonus != 0) {
                    " · " +
                      stringResource(
                        R.string.kut_breakdown_bonus_format,
                        if (speakerBonus > 0) "+$speakerBonus" else "$speakerBonus",
                      )
                  } else {
                    ""
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              roundPoints.toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              state.totalFor(player.id).toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(start = 8.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun KutFinishScreen(
  viewModel: KutGameViewModel,
  onHome: () -> Unit,
  onRematch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val sorted = state.players.sortedBy { state.totalFor(it.id) }
  val winnerIds = state.leaderPlayerIds()
  val winners = state.players.filter { it.id in winnerIds }
  val isTie = winners.size > 1
  val winnerNames = winners.joinToString(", ") { it.fullName }
  val appContext = LocalContext.current
  val feedback = rememberGameFeedback()
  // Geri tuşu bitmiş oyuna dönmez; ana ekrana gider (back stack temizlenir).
  androidx.activity.compose.BackHandler { onHome() }
  LaunchedEffect(state.sessionId) {
    if (state.sessionId > 0) feedback.play(GameFeedbackKind.FINISH)
  }

  Scaffold(containerColor = Color.Transparent, modifier = modifier) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(8.dp),
          )
          Text(
            stringResource(if (isTie) R.string.kut_tie_title else R.string.kut_winner_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          if (winnerNames.isNotBlank()) {
            Text(
              winnerNames,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
      item {
        Text(
          stringResource(R.string.kut_final_ranking),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      itemsIndexed(sorted, key = { _, p -> p.id }) { index, player ->
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              (index + 1).toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            KutAvatar(player, sizeDp = 40)
            Text(
              player.fullName,
              modifier = Modifier.weight(1f),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
            )
            Text(
              state.totalFor(player.id).toString(),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              val snapshot = viewModel.snapshotForShare()
              if (snapshot != null) {
                shareScoreSnapshot(appContext, snapshot)
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Text(stringResource(R.string.share_score_title), modifier = Modifier.padding(start = 8.dp))
          }
          Button(onClick = onRematch, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.kut_rematch))
          }
          OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.kut_home))
          }
        }
      }
    }
  }
}
