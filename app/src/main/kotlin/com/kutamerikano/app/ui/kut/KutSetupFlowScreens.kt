package com.kutamerikano.app.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kutamerikano.app.R
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutMode
import com.kutamerikano.app.games.kut.KutSeries
import com.kutamerikano.app.games.kut.KutSeriesRegistry
import com.kutamerikano.app.games.kut.KutTask
import com.kutamerikano.app.ui.design.BrandCard
import com.kutamerikano.app.ui.design.dialogMaxWidth
import com.kutamerikano.app.ui.design.adaptiveContent

// region Setup options (series / mode / penalties)

@Composable
fun KutSetupOptionsScreen(
  viewModel: KutSetupViewModel,
  onBack: () -> Unit,
  onContinue: () -> Unit,
  onCreateCustom: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var detailsLabel by remember { mutableStateOf<String?>(null) }
  var detailsTaskKeys by remember { mutableStateOf<List<String>>(emptyList()) }
  var deleteCandidate by remember { mutableStateOf<com.kutamerikano.app.core.data.CustomSeries?>(null) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_setup_title), onBack = onBack) },
    bottomBar = {
      Button(
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Text(stringResource(R.string.kut_continue))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          stringResource(R.string.kut_setup_series),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      items(KutSeriesRegistry.series, key = { it.id }) { series ->
        val total = KutEngine.totalRounds(series)
        val selected = series.id == state.seriesId && state.selectedCustomSeriesId == null
        val seriesLabel = stringResource(R.string.kut_series_format, series.id)
        BrandCard(
          modifier = Modifier.fillMaxWidth().clickable { viewModel.setSeries(series.id) },
          colors =
            androidx.compose.material3.CardDefaults.cardColors(
              containerColor =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            ),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RadioButton(selected = selected, onClick = { viewModel.setSeries(series.id) })
            Column(modifier = Modifier.weight(1f)) {
              Text(
                stringResource(R.string.kut_series_format, series.id),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                pluralStringResource(R.plurals.kut_games_count, total, total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                detailsLabel = seriesLabel
                detailsTaskKeys = series.taskKeys
              }
            ) {
              Icon(
                Icons.Rounded.Info,
                contentDescription = stringResource(R.string.kut_details),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      item {
        Text(
          stringResource(R.string.kut_custom_series_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
      if (state.customSeries.isEmpty()) {
        item {
          Text(
            stringResource(R.string.kut_custom_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      items(state.customSeries, key = { "custom_${it.id}" }) { custom ->
        val total = custom.taskKeys.size + 1
        val selected = custom.id == state.selectedCustomSeriesId
        BrandCard(
          modifier = Modifier.fillMaxWidth().clickable { viewModel.selectCustomSeries(custom.id) },
          colors =
            androidx.compose.material3.CardDefaults.cardColors(
              containerColor =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            ),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RadioButton(selected = selected, onClick = { viewModel.selectCustomSeries(custom.id) })
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  custom.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(50))
                      .background(MaterialTheme.colorScheme.secondaryContainer)
                      .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                  Text(
                    stringResource(R.string.kut_custom_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Text(
                pluralStringResource(R.plurals.kut_games_count, total, total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                detailsLabel = custom.name
                detailsTaskKeys = custom.taskKeys
              }
            ) {
              Icon(
                Icons.Rounded.Info,
                contentDescription = stringResource(R.string.kut_details),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(onClick = { deleteCandidate = custom }) {
              Icon(
                Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.common_delete),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
      item {
        OutlinedButton(onClick = onCreateCustom, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Text(stringResource(R.string.kut_custom_create_button), modifier = Modifier.padding(start = 8.dp))
        }
      }

      item {
        Text(
          stringResource(R.string.kut_setup_mode),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
      item { KutModeOption(state.mode == KutMode.SELECTABLE, R.string.kut_mode_selectable, R.string.kut_mode_selectable_sub) { viewModel.setMode(KutMode.SELECTABLE) } }
      item { KutModeOption(state.mode == KutMode.SEQUENTIAL, R.string.kut_mode_sequential, R.string.kut_mode_sequential_sub) { viewModel.setMode(KutMode.SEQUENTIAL) } }

      item {
        com.kutamerikano.app.ui.genericgame.OptionChips(
          title = stringResource(R.string.kut_isler_penalty_title),
          options = listOf("25", "50", "75").map { it to it },
          selectedKey = state.islerPenaltyPoints.toString(),
          onSelect = {
            viewModel.setIslerPenaltyPoints(
              it.toIntOrNull() ?: KutEngine.DEFAULT_ISLER_PENALTY_POINTS
            )
          },
        )
      }
      item {
        KutPointStepperRow(
          label = stringResource(R.string.kut_custom_points),
          value = state.islerPenaltyPoints,
          onChange = { viewModel.setIslerPenaltyPoints(it) },
        )
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              stringResource(R.string.kut_speaker_bonus_title),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              stringResource(R.string.kut_speaker_bonus_sub),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = state.speakerBonusEnabled,
            onCheckedChange = { viewModel.setSpeakerBonusEnabled(it) },
          )
        }
      }
      if (state.speakerBonusEnabled) {
        item {
          KutPointStepperRow(
            label = stringResource(R.string.kut_speaker_bonus_points),
            value = state.speakerBonusPoints,
            onChange = { viewModel.setSpeakerBonusPoints(it) },
          )
        }
      }
    }
  }

  detailsLabel?.let { label ->
    val total =
      KutEngine.totalRounds(KutSeries(id = 0, taskKeys = detailsTaskKeys))
    val totalLabel = pluralStringResource(R.plurals.kut_games_count, total, total)
    val taskKeys =
      buildList {
        addAll(detailsTaskKeys)
        add(KutEngine.FINAL_KEY)
      }
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { detailsLabel = null },
      title = { Text(stringResource(R.string.kut_series_details_title, label, totalLabel)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            itemsIndexed(taskKeys) { index, key ->
              val task = KutTask.byKey(key)
              Text(
                "${index + 1}. ${task?.let { stringResource(it.titleRes) } ?: key}",
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }
          Text(
            stringResource(R.string.kut_series_details_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { detailsLabel = null }) { Text(stringResource(R.string.common_ok)) }
      },
    )
  }

  deleteCandidate?.let { custom ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { deleteCandidate = null },
      title = { Text(stringResource(R.string.kut_custom_delete_title, custom.name)) },
      text = { Text(stringResource(R.string.kut_custom_delete_confirm)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteCustomSeries(custom.id)
            deleteCandidate = null
          }
        ) {
          Text(stringResource(R.string.common_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteCandidate = null }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }
}

@Composable
private fun KutModeOption(selected: Boolean, titleRes: Int, subRes: Int, onClick: () -> Unit) {
  BrandCard(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    colors =
      androidx.compose.material3.CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
      ),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      RadioButton(selected = selected, onClick = onClick)
      Column {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
          stringResource(subRes),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

// endregion

// region Seat order

@Composable
fun KutSeatOrderScreen(
  viewModel: KutSetupViewModel,
  onBack: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_seat_order_title), onBack = onBack) },
    bottomBar = {
      Button(
        onClick = onContinue,
        enabled = state.seatPlayers.size >= 2,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Text(stringResource(R.string.kut_continue))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Text(
          stringResource(R.string.kut_seat_order_sub),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        OutlinedButton(onClick = { viewModel.shuffleSeatOrder() }, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Shuffle, contentDescription = null)
          Text(stringResource(R.string.kut_shuffle), modifier = Modifier.padding(start = 8.dp))
        }
      }
      itemsIndexed(state.seatPlayers, key = { _, p -> p.id }) { index, player ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(32.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              (index + 1).toString(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          KutAvatar(player)
          Text(
            player.fullName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          IconButton(
            onClick = { viewModel.moveSeat(player.id, up = true) },
            enabled = index > 0,
          ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.kut_move_up))
          }
          IconButton(
            onClick = { viewModel.moveSeat(player.id, up = false) },
            enabled = index < state.seatPlayers.lastIndex,
          ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.kut_move_down))
          }
        }
      }
    }
  }
}

// endregion

// region First speaker

@Composable
fun KutFirstSpeakerScreen(
  viewModel: KutSetupViewModel,
  onBack: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_first_speaker_title), onBack = onBack) },
    bottomBar = {
      Button(
        onClick = onContinue,
        enabled = state.firstSpeakerPlayerId != null,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Text(stringResource(R.string.kut_continue))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Text(
          stringResource(R.string.kut_first_speaker_sub),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      items(state.seatPlayers, key = { it.id }) { player ->
        val selected = player.id == state.firstSpeakerPlayerId
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(16.dp),
              )
              .clickable { viewModel.setFirstSpeaker(player.id) }
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KutAvatar(player)
          Text(
            player.fullName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          RadioButton(selected = selected, onClick = { viewModel.setFirstSpeaker(player.id) })
        }
      }
    }
  }
}

// endregion

// region Ready

@Composable
fun KutReadyScreen(
  setupViewModel: KutSetupViewModel,
  gameViewModel: KutGameViewModel,
  onBack: () -> Unit,
  onStarted: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by setupViewModel.uiState.collectAsStateWithLifecycle()
  val custom = state.selectedCustomSeries
  val series =
    custom?.let { KutSeries(id = state.seriesId, taskKeys = it.taskKeys) }
      ?: KutSeriesRegistry.byId(state.seriesId)
  val total = KutEngine.totalRounds(series)
  val seriesLabel =
    custom?.name ?: stringResource(R.string.kut_series_format, state.seriesId)
  val modeLabel =
    stringResource(
      if (state.mode == KutMode.SELECTABLE) R.string.kut_mode_selectable else R.string.kut_mode_sequential
    )
  val firstSpeakerName =
    state.seatPlayers.firstOrNull { it.id == state.firstSpeakerPlayerId }?.fullName ?: "—"
  var starting by remember { mutableStateOf(false) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_ready_title), onBack = onBack) },
    bottomBar = {
      Button(
        onClick = {
          if (starting) return@Button
          starting = true
          val first = state.firstSpeakerPlayerId ?: state.seatPlayers.firstOrNull()?.id ?: 0L
          gameViewModel.startGame(
            playersSeatOrder = state.seatPlayers,
            seriesId = state.seriesId,
            mode = state.mode,
            islerPenaltyPoints = state.islerPenaltyPoints,
            speakerBonusEnabled = state.speakerBonusEnabled,
            speakerBonusPoints = state.speakerBonusPoints,
            firstSpeakerPlayerId = first,
            taskKeys = series.taskKeys,
            customSeriesId = custom?.id,
            customSeriesName = custom?.name,
            onStarted = onStarted,
          )
        },
        enabled = state.seatPlayers.size >= 2 && !starting,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Text(stringResource(R.string.kut_start_game))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            KutSummaryRow(
              stringResource(R.string.kut_ready_series),
              "$seriesLabel · ${pluralStringResource(R.plurals.kut_games_count, total, total)}",
            )
            KutSummaryRow(stringResource(R.string.kut_ready_mode), modeLabel)
            KutSummaryRow(
              stringResource(R.string.kut_isler_penalty_title),
              state.islerPenaltyPoints.toString(),
            )
            KutSummaryRow(
              stringResource(R.string.kut_speaker_bonus_title),
              if (state.speakerBonusEnabled) {
                state.speakerBonusPoints.toString()
              } else {
                stringResource(R.string.kut_off)
              },
            )
            KutSummaryRow(stringResource(R.string.kut_ready_first_speaker), firstSpeakerName)
          }
        }
      }
      item {
        Text(
          stringResource(R.string.kut_ready_players, state.seatPlayers.size),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      itemsIndexed(state.seatPlayers, key = { _, p -> p.id }) { index, player ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            (index + 1).toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          KutAvatar(player, sizeDp = 40)
          Text(
            player.fullName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          if (player.id == state.firstSpeakerPlayerId) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(MaterialTheme.colorScheme.primaryContainer)
                  .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(
                stringResource(R.string.kut_ready_first_speaker),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KutPointStepperRow(label: String, value: Int, onChange: (Int) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, modifier = Modifier.weight(1f))
    com.kutamerikano.app.ui.genericgame.Stepper(
      value = value,
      onChange = { onChange(it.coerceIn(0, 500)) },
      label = label,
    )
  }
}

@Composable
private fun KutSummaryRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}

// endregion
