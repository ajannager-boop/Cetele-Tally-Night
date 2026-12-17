package com.kutamerikano.app.ui.genericgame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.games.batak.BatakEngine
import com.kutamerikano.app.games.king.KingEngine
import com.kutamerikano.app.ui.kut.KutAvatar
import com.kutamerikano.app.ui.kut.KutTopBar
import kotlinx.coroutines.launch

@Composable
fun GenericSetupScreen(
  viewModel: GenericGameViewModel,
  onBack: () -> Unit,
  onStarted: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.setupState.collectAsStateWithLifecycle()
  val type = state.gameType ?: GameType.CUSTOM
  val config = state.config
  val minP = GameDefinitions.minPlayers(type, config)
  val maxP = GameDefinitions.maxPlayers(type, config)
  val count = state.selectedIds.size
  val valid = GameDefinitions.playerCountValid(type, config, count)
  var showAdd by remember { mutableStateOf(false) }
  var starting by remember { mutableStateOf(false) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = {
      KutTopBar(
        title = state.customGameName ?: stringResource(type.titleRes),
        onBack = onBack,
      )
    },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            if (minP == maxP) stringResource(R.string.generic_exact_players_needed, minP, count)
            else stringResource(R.string.generic_players_needed, minP, maxP, count),
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (valid) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.error,
        )
        Button(
          onClick = {
            if (!starting) {
              starting = true
              viewModel.startGame(onStarted)
            }
          },
          enabled = valid && !starting,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(stringResource(R.string.generic_start_game))
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item { Text(stringResource(R.string.generic_setup_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
      item { GenericOptions(type = type, config = config, onChange = viewModel::setConfig) }
      items(state.players, key = { it.id }) { player ->
        PlayerSelectRow(
          player = player,
          order = state.selectedIds.indexOf(player.id).let { if (it >= 0) it + 1 else null },
          onToggle = { checked -> viewModel.togglePlayer(player.id, checked) },
        )
      }
      item {
        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Text(stringResource(R.string.players_add), modifier = Modifier.padding(start = 8.dp))
        }
      }
    }
  }

  if (showAdd) {
    AddPlayerDialog(
      onDismiss = { showAdd = false },
      isDuplicate = { first, last -> viewModel.isDuplicate(first, last) },
      onAdd = { first, last ->
        viewModel.addPlayerAndSelect(first, last)
        showAdd = false
      },
    )
  }
}

@Composable
private fun PlayerSelectRow(player: Player, order: Int?, onToggle: (Boolean) -> Unit) {
  val checked = order != null
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          if (checked) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
          shape = RoundedCornerShape(16.dp),
        )
        .clickable { onToggle(!checked) }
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
    if (checked) {
      Box(
        modifier =
          Modifier.size(26.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          order.toString(),
          color = MaterialTheme.colorScheme.onPrimary,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    Checkbox(checked = checked, onCheckedChange = onToggle)
  }
}

@Composable
private fun AddPlayerDialog(
  onDismiss: () -> Unit,
  isDuplicate: suspend (String, String) -> Boolean,
  onAdd: (String, String) -> Unit,
) {
  var firstName by remember { mutableStateOf("") }
  var lastName by remember { mutableStateOf("") }
  var errorRes by remember { mutableStateOf<Int?>(null) }
  val scope = rememberCoroutineScope()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.players_add)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = firstName,
          onValueChange = {
            firstName = it
            errorRes = null
          },
          label = { Text(stringResource(R.string.field_first_name)) },
          singleLine = true,
          isError = errorRes != null,
          supportingText = {
            errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lastName,
          onValueChange = { lastName = it },
          label = { Text(stringResource(R.string.field_last_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val first = firstName.trim()
          val last = lastName.trim()
          if (first.isEmpty()) {
            errorRes = R.string.player_name_required
          } else {
            scope.launch {
              if (isDuplicate(first, last)) {
                errorRes = R.string.player_duplicate
              } else {
                onAdd(first, last)
              }
            }
          }
        }
      ) {
        Text(stringResource(R.string.common_add))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
    },
  )
}

@Composable
internal fun OptionChips(
  title: String,
  options: List<Pair<String, String>>,
  selectedKey: String,
  onSelect: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Row(
      modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { (key, label) ->
        val selected = key == selectedKey
        val isSelected = selected
        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (selected) com.kutamerikano.app.ui.theme.BrandGold
            else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
          border =
            androidx.compose.foundation.BorderStroke(
              1.dp,
              if (selected) com.kutamerikano.app.ui.theme.BrandGold
              else MaterialTheme.colorScheme.outlineVariant,
            ),
          modifier =
            Modifier.heightIn(min = 48.dp)
              .semantics {
                role = Role.RadioButton
                this.selected = isSelected
              }
              .clickable { onSelect(key) },
        ) {
          Text(
            label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color =
              if (selected) Color(0xFF2E1F00)
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun GenericOptions(
  type: GameType,
  config: Map<String, String>,
  onChange: (String, String) -> Unit,
) {
  val singleLabel = stringResource(R.string.generic_mode_single)
  val teamsLabel = stringResource(R.string.generic_mode_teams)
  when (type) {
    GameType.KING -> {
      OptionChips(
        title = stringResource(R.string.king_mode_title),
        options =
          listOf(
            KingEngine.MODE_FIXED to stringResource(R.string.king_mode_fixed),
            KingEngine.MODE_CHOICE to stringResource(R.string.king_mode_choice),
          ),
        selectedKey = config["kingMode"] ?: KingEngine.MODE_FIXED,
        onSelect = { onChange("kingMode", it) },
      )
      OptionChips(
        title = stringResource(R.string.king_threshold_title),
        options = listOf("10", "11", "12", "13").map { it to it },
        selectedKey = config["threshold"] ?: "10",
        onSelect = { onChange("threshold", it) },
      )
      OptionChips(
        title = stringResource(R.string.king_made_rule_title),
        options =
          listOf(
            "celebrate" to stringResource(R.string.king_made_celebrate),
            "counted" to stringResource(R.string.king_made_counted),
            "ignored" to stringResource(R.string.king_made_ignored),
          ),
        selectedKey = config["kingMadeRule"] ?: "ignored",
        onSelect = { onChange("kingMadeRule", it) },
      )
    }
    GameType.OKEY_101 -> {
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options = listOf("single" to singleLabel, "teams" to teamsLabel),
        selectedKey = config["mode"] ?: "single",
        onSelect = { onChange("mode", it) },
      )
      OptionChips(
        title = stringResource(R.string.okey101_hands_title),
        options = listOf("3", "5", "7", "9", "11").map { it to it },
        selectedKey = config["hands"] ?: "5",
        onSelect = { onChange("hands", it) },
      )
      if ((config["mode"] ?: "single") == "teams") {
        OptionChips(
          title = stringResource(R.string.okey101_kafa_title),
          options =
            listOf(
              "off" to stringResource(R.string.common_cancel),
              "on" to stringResource(R.string.common_ok),
            ),
          selectedKey = config["kafa"] ?: "off",
          onSelect = { onChange("kafa", it) },
        )
      }
      OptionChips(
        title = stringResource(R.string.okey101_penalty_points_title),
        options = listOf("50", "101", "202").map { it to it },
        selectedKey = config["penaltyPoints"] ?: "101",
        onSelect = { onChange("penaltyPoints", it) },
      )
      if ((config["mode"] ?: "single") != "teams") {
        OptionChips(
          title = stringResource(R.string.okey101_loss_last1),
          options =
            listOf(
              "last1" to stringResource(R.string.okey101_loss_last1),
              "last2" to stringResource(R.string.okey101_loss_last2),
            ),
          selectedKey = config["lossRule"] ?: "last1",
          onSelect = { onChange("lossRule", it) },
        )
      }
    }
    GameType.OKEY_CLASSIC -> {
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options = listOf("single" to singleLabel, "teams" to teamsLabel),
        selectedKey = config["mode"] ?: "single",
        onSelect = { onChange("mode", it) },
      )
      OptionChips(
        title = stringResource(R.string.generic_end_title),
        options =
          listOf(
            "fixed" to stringResource(R.string.okey_end_fixed),
            "race" to stringResource(R.string.okey_end_race),
          ),
        selectedKey = config["endMode"] ?: "race",
        onSelect = { value ->
          onChange("endMode", value)
          if (value == "race") {
            onChange("endValue", "20")
            onChange("startPoints", "20")
          } else {
            onChange("endValue", "13")
          }
        },
      )
      if ((config["endMode"] ?: "race") == "fixed") {
        OptionChips(
          title = stringResource(R.string.okey_fixed_hands_title),
          options = listOf("7", "9", "11", "13", "15", "17", "19", "21").map { it to it },
          selectedKey = config["endValue"] ?: "13",
          onSelect = { onChange("endValue", it) },
        )
      } else {
        OptionChips(
          title = stringResource(R.string.okey_start_points_title),
          options = listOf("12", "20", "30").map { it to it },
          selectedKey = config["endValue"] ?: "20",
          onSelect = { value ->
            onChange("endValue", value)
            onChange("startPoints", value)
          },
        )
      }
      OptionChips(
        title = stringResource(R.string.okey_drop_profile_title),
        options =
          listOf(
            "1/2" to stringResource(R.string.okey_drop_1_2),
            "2/4" to stringResource(R.string.okey_drop_2_4),
            "custom" to stringResource(R.string.okey_drop_custom),
          ),
        selectedKey = config["dropProfile"] ?: "1/2",
        onSelect = { onChange("dropProfile", it) },
      )
      if ((config["dropProfile"] ?: "1/2") == "custom") {
        OptionChips(
          title = stringResource(R.string.okey_drop_base_title),
          options = listOf("1", "2", "3", "4", "5").map { it to ("×$it") },
          selectedKey = config["dropBase"] ?: "3",
          onSelect = { onChange("dropBase", it) },
        )
      }
      OptionChips(
        title = stringResource(R.string.okey_indicator_title),
        options =
          listOf(
            "on" to stringResource(R.string.common_ok),
            "off" to stringResource(R.string.common_cancel),
          ),
        selectedKey = config["indicator"] ?: "on",
        onSelect = { onChange("indicator", it) },
      )
    }
    GameType.BATAK -> {
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options =
          listOf(
            BatakEngine.MODE_AUCTION to stringResource(R.string.batak_mode_auction),
            BatakEngine.MODE_TEAMS to stringResource(R.string.batak_mode_teams),
            BatakEngine.MODE_KOZ_MACA to stringResource(R.string.batak_mode_koz_maca),
            BatakEngine.MODE_GOMMELI to stringResource(R.string.batak_mode_gommeli),
          ),
        selectedKey = config["mode"] ?: BatakEngine.MODE_AUCTION,
        onSelect = { onChange("mode", it) },
      )
      if ((config["mode"] ?: BatakEngine.MODE_AUCTION) != BatakEngine.MODE_KOZ_MACA) {
        OptionChips(
          title = stringResource(R.string.batak_profile_title),
          options =
            listOf(
              BatakEngine.PROFILE_EL_KADAR to stringResource(R.string.batak_profile_el),
              BatakEngine.PROFILE_10X to stringResource(R.string.batak_profile_x10),
            ),
          selectedKey = config["profile"] ?: BatakEngine.PROFILE_EL_KADAR,
          onSelect = { onChange("profile", it) },
        )
        OptionChips(
          title = stringResource(R.string.batak_zero_penalty_title),
          options =
            listOf(
              BatakEngine.ZERO_FIXED to stringResource(R.string.batak_zero_fixed),
              BatakEngine.ZERO_BID to stringResource(R.string.batak_zero_bid),
              BatakEngine.ZERO_OFF to stringResource(R.string.common_cancel),
            ),
          selectedKey = config["zeroMode"] ?: if ((config["zeroPenalty"] ?: "on") == "on") BatakEngine.ZERO_BID else BatakEngine.ZERO_OFF,
          onSelect = { value ->
            onChange("zeroMode", value)
            onChange("zeroPenalty", if (value == BatakEngine.ZERO_OFF) "off" else "on")
          },
        )
      } else {
        OptionChips(
          title = stringResource(R.string.batak_koz_soz_title),
          options =
            listOf(
              "on" to stringResource(R.string.batak_koz_soz_on),
              "off" to stringResource(R.string.batak_koz_soz_off),
            ),
          selectedKey = config["kozSoz"] ?: "on",
          onSelect = { onChange("kozSoz", it) },
        )
        if ((config["kozSoz"] ?: "on") == "on") {
          OptionChips(
            title = stringResource(R.string.batak_over_penalty_title),
            options =
              listOf(
                "off" to stringResource(R.string.common_cancel),
                "on" to stringResource(R.string.common_ok),
              ),
            selectedKey = config["kozOver"] ?: "off",
            onSelect = { onChange("kozOver", it) },
          )
        }
      }
      EndOptions(type, config, onChange, targetValues = listOf("51", "61", "71", "81", "101"))
    }
    GameType.PISTI -> {
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options = listOf("single" to singleLabel, "teams" to teamsLabel),
        selectedKey = config["mode"] ?: "single",
        onSelect = { onChange("mode", it) },
      )
      EndOptions(type, config, onChange, targetValues = listOf("51", "101", "151"))
    }
    GameType.TAVLA -> {
      EndOptions(type, config, onChange, targetValues = listOf("3", "5", "7", "9", "11", "13", "15", "21", "25"))
      OptionChips(
        title = stringResource(R.string.tavla_cube_title),
        options =
          listOf(
            "on" to stringResource(R.string.tavla_cube_on),
            "off" to stringResource(R.string.common_cancel),
          ),
        selectedKey = config["cube"] ?: "on",
        onSelect = { onChange("cube", it) },
      )
      OptionChips(
        title = stringResource(R.string.tavla_katmerli_on),
        options =
          listOf(
            "on" to stringResource(R.string.common_ok),
            "off" to stringResource(R.string.common_cancel),
          ),
        selectedKey = config["katmerli"] ?: "on",
        onSelect = { onChange("katmerli", it) },
      )
      OptionChips(
        title = stringResource(R.string.tavla_crawford_title),
        options =
          listOf(
            "on" to stringResource(R.string.common_ok),
            "off" to stringResource(R.string.common_cancel),
          ),
        selectedKey = config["crawford"] ?: "on",
        onSelect = { onChange("crawford", it) },
      )
    }
    GameType.CUSTOM -> {
      val range =
        stringResource(
          R.string.custom_game_players_range_format,
          config["minP"]?.toIntOrNull() ?: 2,
          config["maxP"]?.toIntOrNull() ?: 8,
        )
      Text(range, style = MaterialTheme.typography.bodyMedium)
    }
    GameType.KUT -> Unit
  }
}

@Composable
private fun EndOptions(
  type: GameType,
  config: Map<String, String>,
  onChange: (String, String) -> Unit,
  targetValues: List<String>,
) {
  val endMode = config["endMode"] ?: "target"
  OptionChips(
    title = stringResource(R.string.generic_end_title),
    options =
      listOf(
        "target" to stringResource(R.string.generic_end_target),
        "hands" to stringResource(R.string.generic_end_hands),
      ),
    selectedKey = endMode,
    onSelect = { value ->
      onChange("endMode", value)
      val fallback = if (value == "target") targetValues.last() else if (type == GameType.PISTI) "1" else "15"
      val current = config["endValue"]
      val validValues = if (value == "target") targetValues else listOf("1", "5", "10", "15", "20")
      if (current == null || current !in validValues) onChange("endValue", fallback)
    },
  )
  if (endMode == "target") {
    OptionChips(
      title = stringResource(R.string.pisti_target_title),
      options = targetValues.map { it to it },
      selectedKey = config["endValue"] ?: targetValues.last(),
      onSelect = { onChange("endValue", it) },
    )
  } else if (type == GameType.PISTI) {
    OptionChips(
      title = stringResource(R.string.generic_end_hands),
      options = listOf("1" to stringResource(R.string.pisti_single_hand)),
      selectedKey = config["endValue"] ?: "1",
      onSelect = { onChange("endValue", it) },
    )
  } else {
    OptionChips(
      title = stringResource(R.string.generic_end_hands),
      options = listOf("5", "10", "15", "20").map { it to it },
      selectedKey = config["endValue"] ?: "15",
      onSelect = { onChange("endValue", it) },
    )
  }
}
