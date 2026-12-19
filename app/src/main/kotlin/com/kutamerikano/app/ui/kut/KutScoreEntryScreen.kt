package com.kutamerikano.app.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kutamerikano.app.R
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutSpeakerOutcome
import com.kutamerikano.app.games.kut.KutTask
import com.kutamerikano.app.ui.design.BrandCard
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.GameFeedbackKind
import com.kutamerikano.app.ui.design.rememberGameFeedback
import com.kutamerikano.app.ui.rememberSaveableEnum
import com.kutamerikano.app.ui.rememberSaveableFormValue
import com.kutamerikano.app.ui.rememberSaveablePlayerMap

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun KutScoreEntryScreen(
  viewModel: KutGameViewModel,
  onBack: () -> Unit,
  onSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!rememberKutGameRestored(viewModel, stringResource(R.string.kut_score_entry_title), onBack)) return
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val busy by viewModel.actionInProgress.collectAsStateWithLifecycle()
  // Form durumu döndürme/süreç ölümüne dayanıklı: anahtar oturuma bağlı,
  // girdiler (oturum, el) değişince yeni el kayıtlı skorlarla/boş açılır.
  val formInputs = arrayOf<Any?>(state.sessionId, state.roundIndex)
  val texts = rememberSaveablePlayerMap(
    key = "form-kut-${state.sessionId}-texts",
    inputs = formInputs,
  ) {
    state.players.associate { player ->
      player.id to (state.scoresThisRound[player.id]?.toString() ?: "")
    }
  }
  var showError by rememberSaveableFormValue(
    key = "form-kut-${state.sessionId}-showError",
    inputs = formInputs,
  ) { false }
  // Konuşan bonusu açıkken konuşanın durumu; düzenleme girişinde kayıtlı bonusdan
  // türetilir (bonus kalemi akışla geç gelirse seçim ona göre güncellenir).
  val existingSpeakerBonus = state.speakerBonusPointsFor(state.speakerPlayerId)
  var speakerOutcome by rememberSaveableEnum(
    key = "form-kut-${state.sessionId}-speakerOutcome",
    inputs = arrayOf<Any?>(state.sessionId, state.roundIndex, existingSpeakerBonus),
  ) {
    when {
      existingSpeakerBonus < 0 -> KutSpeakerOutcome.FINISHED
      existingSpeakerBonus > 0 -> KutSpeakerOutcome.NOT_OPENED
      else -> KutSpeakerOutcome.OPENED
    }
  }
  val feedback = rememberGameFeedback()

  val currentTask = state.currentTaskKey?.let { KutTask.byKey(it) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_score_entry_title), onBack = onBack) },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showError) {
          Text(
            stringResource(R.string.kut_score_entry_error),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Button(
          onClick = {
            val parsed =
              state.players.mapNotNull { player ->
                val value = KutEngine.evaluateScoreExpression(texts[player.id] ?: "")
                value?.let { player.id to it }
              }.toMap()
            if (parsed.size == state.players.size) {
              showError = false
              viewModel.saveScores(
                parsed,
                speakerOutcome = if (state.speakerBonusEnabled) speakerOutcome else null,
              ) {
                feedback.play(GameFeedbackKind.SAVE)
                onSaved()
              }
            } else {
              showError = true
            }
          },
          enabled = !busy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(stringResource(R.string.common_save))
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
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
          Text(
            stringResource(R.string.kut_score_entry_sub),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (state.speakerBonusEnabled) {
        item {
          val speakerName =
            state.players.firstOrNull { it.id == state.speakerPlayerId }?.fullName ?: ""
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                stringResource(
                  R.string.kut_speaker_bonus_entry_title,
                  speakerName,
                  state.speakerBonusPoints,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KutSpeakerOutcomeChip(
                  label =
                    stringResource(
                      R.string.kut_speaker_outcome_finished,
                      state.speakerBonusPoints,
                    ),
                  selected = speakerOutcome == KutSpeakerOutcome.FINISHED,
                  onClick = { speakerOutcome = KutSpeakerOutcome.FINISHED },
                )
                KutSpeakerOutcomeChip(
                  label = stringResource(R.string.kut_speaker_outcome_opened),
                  selected = speakerOutcome == KutSpeakerOutcome.OPENED,
                  onClick = { speakerOutcome = KutSpeakerOutcome.OPENED },
                )
                KutSpeakerOutcomeChip(
                  label =
                    stringResource(
                      R.string.kut_speaker_outcome_not_opened,
                      state.speakerBonusPoints,
                    ),
                  selected = speakerOutcome == KutSpeakerOutcome.NOT_OPENED,
                  onClick = { speakerOutcome = KutSpeakerOutcome.NOT_OPENED },
                )
              }
            }
          }
        }
      }
      items(state.players, key = { it.id }) { player ->
        val text = texts[player.id] ?: ""
        val evaluated = KutEngine.evaluateScoreExpression(text)
        val penaltyPoints = state.penaltyPointsFor(player.id)
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              KutAvatar(player)
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  player.fullName,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  stringResource(R.string.kut_total_points) + ": ${state.totalFor(player.id)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedTextField(
                value = text,
                onValueChange = { newValue ->
                  texts[player.id] = newValue
                  showError = false
                },
                singleLine = true,
                isError = text.isNotEmpty() && evaluated == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.width(120.dp),
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AssistChip(
                onClick = {
                  texts[player.id] = "0"
                  showError = false
                },
                label = { Text(stringResource(R.string.kut_finished_quick)) },
              )
              if (penaltyPoints > 0) {
                BoxPenaltyChip(penaltyPoints)
              }
              if (text.isNotEmpty() && evaluated != null) {
                Text(
                  "= $evaluated",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KutSpeakerOutcomeChip(label: String, selected: Boolean, onClick: () -> Unit) {
  androidx.compose.material3.FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label) },
  )
}

@Composable
private fun BoxPenaltyChip(points: Int) {
  androidx.compose.foundation.layout.Box(
    modifier =
      Modifier.clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.errorContainer)
        .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    Text(
      stringResource(R.string.kut_penalty_chip_format, points),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onErrorContainer,
      fontWeight = FontWeight.Bold,
    )
  }
}
