package com.nagerlabs.cetele.ui.genericgame

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.CustomGame
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.core.model.PenaltyPreset
import com.nagerlabs.cetele.ui.kut.KutTopBar
import kotlinx.coroutines.launch
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
import com.nagerlabs.cetele.ui.design.adaptiveContent

@Composable
fun CustomGamesListScreen(
  repository: CustomGameRepository,
  onBack: () -> Unit,
  onCreate: () -> Unit,
  onPlay: (CustomGame) -> Unit,
  modifier: Modifier = Modifier,
) {
  val games by repository.observeCustomGames().collectAsStateWithLifecycle(initialValue = emptyList())
  var deleteTarget by remember { mutableStateOf<CustomGame?>(null) }
  val scope = rememberCoroutineScope()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.custom_games_title), onBack = onBack) },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp)) {
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Text(stringResource(R.string.custom_game_create_button), modifier = Modifier.padding(start = 8.dp))
        }
      }
    },
  ) { innerPadding ->
    if (games.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          stringResource(R.string.custom_game_empty),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(games, key = { it.id }) { game ->
          BrandCard(modifier = Modifier.fillMaxWidth().clickable { onPlay(game) }) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(game.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  stringResource(
                    R.string.custom_game_players_range_format,
                    game.config["minP"]?.toIntOrNull() ?: 2,
                    game.config["maxP"]?.toIntOrNull() ?: 8,
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  stringResource(
                    if ((game.config["winnerHigh"] ?: "true").toBoolean()) R.string.custom_game_winner_high
                    else R.string.custom_game_winner_low
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { deleteTarget = game }) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.common_delete))
              }
            }
          }
        }
      }
    }
  }

  deleteTarget?.let { game ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { deleteTarget = null },
      title = { Text(game.name) },
      text = { Text(stringResource(R.string.custom_game_delete_confirm)) },
      confirmButton = {
        TextButton(
          onClick = {
            deleteTarget = null
            scope.launch { repository.delete(game.id) }
          }
        ) {
          Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.common_cancel)) }
      },
    )
  }
}

private data class PresetRow(var label: String = "", var value: String = "")

/** Preset satırlarını rotation/process ölümünde korur: [etiket, değer, etiket, değer...] */
private val presetRowListSaver =
  listSaver<MutableList<PresetRow>, String>(
    save = { rows -> rows.flatMap { listOf(it.label, it.value) } },
    restore = { flat ->
      flat
        .chunked(2)
        .map { PresetRow(it[0], it.getOrElse(1) { "" }) }
        .toMutableList()
        .let { rows -> mutableStateListOf<PresetRow>().apply { addAll(rows) } }
    },
  )

@Composable
fun CustomGameCreateScreen(
  repository: CustomGameRepository,
  onBack: () -> Unit,
  onSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var name by rememberSaveable { mutableStateOf("") }
  var nameError by rememberSaveable { mutableStateOf(false) }
  var minP by rememberSaveable { mutableStateOf(2) }
  var maxP by rememberSaveable { mutableStateOf(4) }
  var winnerHigh by rememberSaveable { mutableStateOf(true) }
  var endMode by rememberSaveable { mutableStateOf("target") }
  var endValue by rememberSaveable { mutableStateOf("101") }
  var start by rememberSaveable { mutableStateOf("0") }
  val quickRows = rememberSaveable(saver = presetRowListSaver) { mutableStateListOf(PresetRow()) }
  val penaltyRows =
    rememberSaveable(saver = presetRowListSaver) { mutableStateListOf(PresetRow()) }
  var saving by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.custom_game_create_title), onBack = onBack) },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp)) {
        Button(
          onClick = {
            if (name.isBlank()) {
              nameError = true
              return@Button
            }
            saving = true
            val config =
              buildMap {
                put("minP", minP.coerceAtLeast(2).toString())
                put("maxP", maxP.coerceAtLeast(minP).toString())
                put("winnerHigh", winnerHigh.toString())
                put("endMode", endMode)
                put("endValue", (endValue.toIntOrNull() ?: 0).coerceIn(0, 1_000_000).toString())
                put("start", (start.toIntOrNull() ?: 0).coerceIn(-1_000_000, 1_000_000).toString())
                put(
                  "quick",
                  GameDefinitions.encodePresetList(
                    quickRows.mapNotNull { row ->
                      val points =
                        com.nagerlabs.cetele.ui.parseManualScore(row.value)
                          ?: return@mapNotNull null
                      if (row.label.isBlank()) null else PenaltyPreset("custom_preset", row.label.trim(), points)
                    }
                  ),
                )
                put(
                  "penalties",
                  GameDefinitions.encodePresetList(
                    penaltyRows.mapNotNull { row ->
                      val points =
                        com.nagerlabs.cetele.ui.parseManualScore(row.value)
                          ?: return@mapNotNull null
                      if (row.label.isBlank()) null else PenaltyPreset("custom_preset", row.label.trim(), points)
                    }
                  ),
                )
              }
            scope.launch {
              repository.create(name.trim(), config)
              saving = false
              onSaved()
            }
          },
          enabled = !saving,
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            nameError = false
          },
          label = { Text(stringResource(R.string.custom_game_name_hint)) },
          singleLine = true,
          isError = nameError,
          supportingText = {
            if (nameError) {
              Text(stringResource(R.string.custom_game_name_required), color = MaterialTheme.colorScheme.error)
            }
          },
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StepperRow2(stringResource(R.string.custom_game_min_players), minP) {
            minP = it.coerceIn(2, 8)
            if (maxP < minP) maxP = minP
          }
          StepperRow2(stringResource(R.string.custom_game_max_players), maxP) {
            maxP = it.coerceIn(minP, 8)
          }
        }
      }
      item {
        OptionChips(
          title = stringResource(R.string.custom_game_winner_high),
          options =
            listOf(
              "high" to stringResource(R.string.custom_game_winner_high),
              "low" to stringResource(R.string.custom_game_winner_low),
            ),
          selectedKey = if (winnerHigh) "high" else "low",
          onSelect = { winnerHigh = it == "high" },
        )
      }
      item {
        OptionChips(
          title = stringResource(R.string.generic_end_title),
          options =
            listOf(
              "target" to stringResource(R.string.generic_end_target),
              "hands" to stringResource(R.string.generic_end_hands),
              "free" to stringResource(R.string.custom_game_end_none),
            ),
          selectedKey = endMode,
          onSelect = { endMode = it },
        )
      }
      if (endMode != "free") {
        item {
          OutlinedTextField(
            value = endValue,
            onValueChange = { endValue = it.filter { c -> c.isDigit() }.take(7) },
            label = {
              Text(
                if (endMode == "target") stringResource(R.string.generic_end_target)
                else stringResource(R.string.generic_end_hands)
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
      item {
        OutlinedTextField(
          value = start,
          onValueChange = { start = com.nagerlabs.cetele.ui.sanitizeManualScoreInput(it) },
          label = { Text(stringResource(R.string.custom_game_start_points)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        PresetEditor(
          title = stringResource(R.string.custom_game_quick_title),
          rows = quickRows,
          onRowsChange = { quickRows.clear(); quickRows.addAll(it) },
        )
      }
      item {
        PresetEditor(
          title = stringResource(R.string.custom_game_penalties_title),
          rows = penaltyRows,
          onRowsChange = { penaltyRows.clear(); penaltyRows.addAll(it) },
        )
      }
    }
  }
}

@Composable
private fun StepperRow2(label: String, value: Int, onChange: (Int) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label)
    Stepper(value, onChange, label = label)
  }
}

@Composable
private fun PresetEditor(
  title: String,
  rows: List<PresetRow>,
  onRowsChange: (List<PresetRow>) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Text(
      stringResource(R.string.custom_game_quick_hint),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    rows.forEachIndexed { index, row ->
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = row.label,
          onValueChange = { value ->
            val copy = rows.toMutableList()
            copy[index] = row.copy(label = value)
            onRowsChange(copy)
          },
          label = { Text(stringResource(R.string.custom_game_name_hint)) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = row.value,
          onValueChange = { value ->
            val copy = rows.toMutableList()
            copy[index] = row.copy(value = com.nagerlabs.cetele.ui.sanitizeManualScoreInput(value))
            onRowsChange(copy)
          },
          label = { Text(stringResource(R.string.custom_game_quick_value_hint)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = {
            val copy = rows.toMutableList().also { it.removeAt(index) }
            onRowsChange(copy.ifEmpty { listOf(PresetRow()) })
          }
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.common_delete))
        }
      }
    }
    OutlinedButton(
      onClick = { onRowsChange(rows + PresetRow()) },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = null)
      Text(stringResource(R.string.custom_game_add_row), modifier = Modifier.padding(start = 8.dp))
    }
  }
}
