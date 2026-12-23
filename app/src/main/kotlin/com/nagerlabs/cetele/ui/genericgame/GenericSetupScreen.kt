package com.nagerlabs.cetele.ui.genericgame

import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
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
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.games.batak.BatakEngine
import com.nagerlabs.cetele.games.king.KingEngine
import com.nagerlabs.cetele.games.pisti.PistiEngine
import com.nagerlabs.cetele.games.tavla.TavlaEngine
import com.nagerlabs.cetele.ui.kut.KutAvatar
import com.nagerlabs.cetele.ui.kut.KutTopBar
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
  // Küt ile aynı iki adımlı akış: 1 oyuncu seçimi, 2 kurulum seçenekleri.
  // Seçimler ViewModel'de durduğu için adımlar arası geçişte korunur.
  var step by rememberSaveable { mutableIntStateOf(1) }
  // 1. adımda mod henüz seçilmediğinden, bir modla oynanabilen her sayı
  // geçerlidir (Batak 3/4, Pişti 2/4); mod 2. adıma geçerken uyumlanır.
  val setupCounts = GameDefinitions.setupValidPlayerCounts(type, config)
  val setupValid = count in setupCounts
  var showAdd by remember { mutableStateOf(false) }
  var starting by remember { mutableStateOf(false) }

  BackHandler(enabled = step == 2) { step = 1 }

  Scaffold(containerColor = Color.Transparent,
    modifier = modifier,
    topBar = {
      KutTopBar(
        title = state.customGameName ?: stringResource(type.titleRes),
        onBack = { if (step == 2) step = 1 else onBack() },
      )
    },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (step == 1) {
          Text(
            text =
              when {
                setupCounts.size == 1 ->
                  stringResource(R.string.generic_exact_players_needed, setupCounts.first(), count)
                setupCounts == (setupCounts.first()..setupCounts.last()).toList() ->
                  stringResource(
                    R.string.generic_players_needed,
                    setupCounts.first(),
                    setupCounts.last(),
                    count,
                  )
                else ->
                  stringResource(
                    R.string.generic_players_needed_options,
                    setupCounts.joinToString(" / "),
                    count,
                  )
              },
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (setupValid) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.error,
          )
          Button(
            onClick = {
              // Modu seçilen oyuncu sayısıyla uyumlu hale getir (örn.
              // Batak 3 kişi gömmeli); kullanıcı 2. adımda değiştirebilir.
              GameDefinitions.configForPlayerCount(type, config, count)
                .forEach { (key, value) ->
                  if (config[key] != value) viewModel.setConfig(key, value)
                }
              step = 2
            },
            enabled = setupValid,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.kut_continue))
          }
        } else {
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
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (step == 1) {
        item { Text(stringResource(R.string.kut_select_players_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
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
      } else {
        item { Text(stringResource(R.string.generic_setup_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { GenericOptions(type = type, config = config, onChange = viewModel::setConfig) }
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
  var submitting by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  AlertDialog(
    modifier = Modifier.dialogMaxWidth(),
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
        enabled = !submitting,
        onClick = {
          if (submitting) return@Button
          val first = firstName.trim()
          val last = lastName.trim()
          if (first.isEmpty()) {
            errorRes = R.string.player_name_required
          } else {
            submitting = true
            scope.launch {
              try {
                if (isDuplicate(first, last)) {
                  errorRes = R.string.player_duplicate
                } else {
                  onAdd(first, last)
                }
              } finally {
                submitting = false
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun OptionChips(
  title: String,
  options: List<Pair<String, String>>,
  selectedKey: String,
  onSelect: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    // Yatay kaydırma yerine alt satıra sar: uzun etiketler (King Made Rule
    // gibi) kırpılmaz, seçili seçenek her zaman görünür.
    androidx.compose.foundation.layout.FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { (key, label) ->
        val selected = key == selectedKey
        val isSelected = selected
        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (selected) com.nagerlabs.cetele.ui.theme.BrandGold
            else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
          border =
            androidx.compose.foundation.BorderStroke(
              1.dp,
              if (selected) com.nagerlabs.cetele.ui.theme.BrandGold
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

/** Katlanabilir ikincil bölüm: manuel puan ayarları (stepper satırları). */
@Composable
private fun PointsSettingsSection(content: @Composable () -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .semantics { role = Role.Button }
          .clickable { expanded = !expanded },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        stringResource(R.string.points_settings_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(if (expanded) "▾" else "▸", style = MaterialTheme.typography.titleMedium)
    }
    if (expanded) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
  }
}

@Composable
private fun PointStepperRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, modifier = Modifier.weight(1f))
    Stepper(value, { onChange(it.coerceIn(range)) }, label = label)
  }
}

@Composable
internal fun GenericOptions(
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
            KingEngine.MODE_CHOICE to stringResource(R.string.king_mode_choice),
            KingEngine.MODE_FIXED to stringResource(R.string.king_mode_fixed),
          ),
        selectedKey = config["kingMode"] ?: KingEngine.MODE_CHOICE,
        onSelect = { onChange("kingMode", it) },
      )
      if ((config["kingMode"] ?: KingEngine.MODE_CHOICE) == KingEngine.MODE_CHOICE) {
        OptionChips(
          title = stringResource(R.string.king_first_four_title),
          options =
            listOf(
              "on" to stringResource(R.string.kut_on),
              "off" to stringResource(R.string.kut_off),
            ),
          selectedKey = config["kingFirstFourPenalty"] ?: "on",
          onSelect = { onChange("kingFirstFourPenalty", it) },
        )
      }
      OptionChips(
        title = stringResource(R.string.king_batan_title),
        options =
          listOf(
            KingEngine.BATAN_MINUS_TEN to stringResource(R.string.king_batan_minus10),
            KingEngine.BATAN_BELOW_ZERO to stringResource(R.string.king_batan_below_zero),
          ),
        selectedKey = config["kingBatanRule"] ?: KingEngine.BATAN_MINUS_TEN,
        onSelect = { onChange("kingBatanRule", it) },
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
      PointsSettingsSection {
        PointStepperRow(
          label = stringResource(R.string.king_el_points_title),
          value = config["kingElPoints"]?.toIntOrNull() ?: KingEngine.EL.unitPoints,
          range = -500..0,
        ) { onChange("kingElPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_kupa_points_title),
          value = config["kingKupaPoints"]?.toIntOrNull() ?: KingEngine.KUPA.unitPoints,
          range = -500..0,
        ) { onChange("kingKupaPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_erkek_points_title),
          value = config["kingErkekPoints"]?.toIntOrNull() ?: KingEngine.ERKEK.unitPoints,
          range = -500..0,
        ) { onChange("kingErkekPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_kiz_points_title),
          value = config["kingKizPoints"]?.toIntOrNull() ?: KingEngine.KIZ.unitPoints,
          range = -1000..0,
        ) { onChange("kingKizPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_rifki_points_title),
          value = config["kingRifkiPoints"]?.toIntOrNull() ?: KingEngine.RIFKI.unitPoints,
          range = -2000..0,
        ) { onChange("kingRifkiPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_soniki_points_title),
          value = config["kingSonIkiPoints"]?.toIntOrNull() ?: KingEngine.SONIKI.unitPoints,
          range = -1000..0,
        ) { onChange("kingSonIkiPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.king_koz_points_title),
          value = config["kingKozPoints"]?.toIntOrNull() ?: KingEngine.KOZ.unitPoints,
          range = 0..500,
        ) { onChange("kingKozPoints", it.toString()) }
      }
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
              "off" to stringResource(R.string.kut_off),
              "on" to stringResource(R.string.kut_on),
            ),
          selectedKey = config["kafa"] ?: "off",
          onSelect = { onChange("kafa", it) },
        )
        OptionChips(
          title = stringResource(R.string.okey101_elden_partner_title),
          options =
            listOf(
              "penalty" to stringResource(R.string.okey101_elden_partner_penalty),
              "zero" to stringResource(R.string.okey101_elden_partner_zero),
            ),
          selectedKey = config["eldenPartner"] ?: "penalty",
          onSelect = { onChange("eldenPartner", it) },
        )
      }
      OptionChips(
        title = stringResource(R.string.okey101_pairs_notopen_rule_title),
        options =
          listOf(
            "flat" to stringResource(R.string.okey101_pairs_notopen_flat),
            "multiplied" to stringResource(R.string.okey101_pairs_notopen_multiplied),
          ),
        selectedKey = config["pairsNotOpenRule"] ?: "flat",
        onSelect = { onChange("pairsNotOpenRule", it) },
      )
      OptionChips(
        title = stringResource(R.string.okey101_deck_out_title),
        options =
          listOf(
            "full" to stringResource(R.string.okey101_deck_out_full),
            "half" to stringResource(R.string.okey101_deck_out_half),
            "cancel" to stringResource(R.string.okey101_deck_out_cancel),
          ),
        selectedKey = config["deckOutRule"] ?: "full",
        onSelect = { onChange("deckOutRule", it) },
      )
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
      PointsSettingsSection {
        PointStepperRow(
          label = stringResource(R.string.okey101_finisher_points_title),
          value = config["finisherPoints"]?.toIntOrNull() ?: 101,
          range = 1..500,
        ) { onChange("finisherPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.okey101_notopen_points_title),
          value = config["notOpenPoints"]?.toIntOrNull() ?: 202,
          range = 1..1000,
        ) { onChange("notOpenPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.okey101_joker_points_title),
          value = config["jokerLeftPoints"]?.toIntOrNull() ?: 101,
          range = 0..500,
        ) { onChange("jokerLeftPoints", it.toString()) }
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
        selectedKey = config["dropProfile"] ?: "2/4",
        onSelect = { onChange("dropProfile", it) },
      )
      if ((config["dropProfile"] ?: "2/4") == "custom") {
        OptionChips(
          title = stringResource(R.string.okey_drop_base_title),
          options = listOf("1", "2", "3", "4", "5").map { it to ("×$it") },
          selectedKey = config["dropBase"] ?: "2",
          onSelect = { onChange("dropBase", it) },
        )
      }
      OptionChips(
        title = stringResource(R.string.okey_indicator_title),
        options =
          listOf(
            "on" to stringResource(R.string.kut_on),
            "off" to stringResource(R.string.kut_off),
          ),
        selectedKey = config["indicator"] ?: "on",
        onSelect = { onChange("indicator", it) },
      )
      PointsSettingsSection {
        PointStepperRow(
          label = stringResource(R.string.okey_start_points_title),
          value = config["startPoints"]?.toIntOrNull() ?: 20,
          range = 1..200,
        ) { value ->
          onChange("startPoints", value.toString())
          if ((config["endMode"] ?: "race") == "race") onChange("endValue", value.toString())
        }
        PointStepperRow(
          label = stringResource(R.string.okey_drop_points_title),
          value =
            when (config["dropProfile"] ?: "2/4") {
              "1/2" -> 1
              "custom" -> config["dropBase"]?.toIntOrNull() ?: 2
              else -> 2
            },
          range = 1..20,
        ) { value ->
          onChange("dropProfile", "custom")
          onChange("dropBase", value.toString())
        }
        PointStepperRow(
          label = stringResource(R.string.okey_indicator_points_title),
          value = config["indicatorPoints"]?.toIntOrNull() ?: 1,
          range = 0..20,
        ) { onChange("indicatorPoints", it.toString()) }
      }
    }
    GameType.BATAK -> {
      val batakMode = config["mode"] ?: BatakEngine.MODE_AUCTION
      val batakProfile = config["profile"] ?: BatakEngine.PROFILE_EL_KADAR
      val batakScale = if (batakProfile == BatakEngine.PROFILE_10X) 10 else 1
      val batakZeroMode =
        config["zeroMode"]
          ?: if ((config["zeroPenalty"] ?: "on") == "on") BatakEngine.ZERO_BID
          else BatakEngine.ZERO_OFF
      // Hedef puan seçenekleri/varsayılanı mod+profile göre değişir: koz
      // maçada yaygın hedef 201, el kadar profilinde 51 (101 yaklaşık 20 el
      // sürüyordu; 51, 11 dağıtımlık maçla uyumlu), 10 katında 501.
      fun batakTargets(mode: String, profile: String): Pair<List<String>, String> =
        when {
          mode == BatakEngine.MODE_KOZ_MACA -> listOf("101", "201", "301") to "201"
          profile == BatakEngine.PROFILE_10X ->
            listOf("201", "301", "501", "701", "1001") to "501"
          else -> listOf("31", "41", "51", "61", "81", "101") to "51"
        }
      fun fixBatakTarget(mode: String, profile: String) {
        if ((config["endMode"] ?: "hands") == "target") {
          val (values, fallback) = batakTargets(mode, profile)
          if (config["endValue"] !in values) onChange("endValue", fallback)
        }
      }
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options =
          listOf(
            BatakEngine.MODE_AUCTION to stringResource(R.string.batak_mode_auction),
            BatakEngine.MODE_TEAMS to stringResource(R.string.batak_mode_teams),
            BatakEngine.MODE_KOZ_MACA to stringResource(R.string.batak_mode_koz_maca),
            BatakEngine.MODE_GOMMELI to stringResource(R.string.batak_mode_gommeli),
          ),
        selectedKey = batakMode,
        onSelect = { value ->
          onChange("mode", value)
          fixBatakTarget(value, batakProfile)
        },
      )
      if (batakMode != BatakEngine.MODE_GOMMELI) {
        Text(
          stringResource(R.string.batak_three_player_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (batakMode != BatakEngine.MODE_KOZ_MACA) {
        OptionChips(
          title = stringResource(R.string.batak_profile_title),
          options =
            listOf(
              BatakEngine.PROFILE_EL_KADAR to stringResource(R.string.batak_profile_el),
              BatakEngine.PROFILE_10X to stringResource(R.string.batak_profile_x10),
            ),
          selectedKey = batakProfile,
          onSelect = { value ->
            // Sabit yandan batma değeri eski profilin varsayılanındaysa
            // (el kadar 10, 10 katı 100) yeni profile ölçeklenir; elle
            // ayarlanmış değer korunur.
            val currentFixed = config["zeroFixedPoints"]?.toIntOrNull()
            onChange("profile", value)
            if (currentFixed == null || currentFixed == 10 * batakScale) {
              val newScale = if (value == BatakEngine.PROFILE_10X) 10 else 1
              onChange("zeroFixedPoints", (10 * newScale).toString())
            }
            fixBatakTarget(batakMode, value)
          },
        )
        if (batakProfile == BatakEngine.PROFILE_10X) {
          // Yaygın alt varyant: diğerleri el başına 10 yerine 1 yazar.
          OptionChips(
            title = stringResource(R.string.batak_others_per_trick_title),
            options = listOf("10" to "10", "1" to "1"),
            selectedKey = config["othersPerTrick"] ?: "10",
            onSelect = { onChange("othersPerTrick", it) },
          )
        }
        OptionChips(
          title = stringResource(R.string.batak_zero_penalty_title),
          options =
            listOf(
              BatakEngine.ZERO_FIXED to
                stringResource(
                  R.string.batak_zero_fixed,
                  config["zeroFixedPoints"]?.toIntOrNull() ?: 10 * batakScale,
                ),
              // Dinamik birim örneği: 80 ihalede ceza el-kadar profilde −8,
              // 10 katı profilde −80 (hesap değişmez, etiket netleşir).
              BatakEngine.ZERO_BID to
                stringResource(R.string.batak_zero_bid_format, 8 * batakScale),
              BatakEngine.ZERO_OFF to stringResource(R.string.kut_off),
            ),
          selectedKey = batakZeroMode,
          onSelect = { value ->
            onChange("zeroMode", value)
            onChange("zeroPenalty", if (value == BatakEngine.ZERO_OFF) "off" else "on")
          },
        )
        PointsSettingsSection {
          PointStepperRow(
            label = stringResource(R.string.batak_others_per_trick_title),
            value = config["othersPerTrick"]?.toIntOrNull() ?: batakScale,
            range = 0..50,
          ) { onChange("othersPerTrick", it.toString()) }
          if (batakZeroMode == BatakEngine.ZERO_FIXED) {
            PointStepperRow(
              label = stringResource(R.string.batak_zero_fixed_points_title),
              value = config["zeroFixedPoints"]?.toIntOrNull() ?: 10 * batakScale,
              range = 0..500,
            ) { onChange("zeroFixedPoints", it.toString()) }
          }
        }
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
                "off" to stringResource(R.string.kut_off),
                "on" to stringResource(R.string.kut_on),
              ),
            // Yeni oyun varsayılanı açık (defaultsFor); panelde anahtarsız
            // eski oturumlar kapalı devam eder.
            selectedKey = config["kozOver"] ?: "on",
            onSelect = { onChange("kozOver", it) },
          )
        }
      }
      val (batakTargetValues, batakDefaultTarget) = batakTargets(batakMode, batakProfile)
      EndOptions(
        type,
        config,
        onChange,
        targetValues = batakTargetValues,
        defaultTarget = batakDefaultTarget,
        handsValues = listOf("5", "7", "10", "11", "15", "20"),
        defaultHands = "11",
      )
    }
    GameType.PISTI -> {
      OptionChips(
        title = stringResource(R.string.generic_mode_title),
        options = listOf("single" to singleLabel, "teams" to teamsLabel),
        selectedKey = config["mode"] ?: "single",
        onSelect = { onChange("mode", it) },
      )
      EndOptions(type, config, onChange, targetValues = listOf("51", "101", "151"))
      val pistiPoints = PistiEngine.pointsFromConfig(config)
      PointsSettingsSection {
        PointStepperRow(
          label = stringResource(R.string.pisti_points_title),
          value = pistiPoints.pisti,
          range = 0..100,
        ) { onChange("pistiPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_vale_points_title),
          value = pistiPoints.valePisti,
          range = 0..200,
        ) { onChange("pistiValePoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_ace_points_title),
          value = pistiPoints.ace,
          range = 0..20,
        ) { onChange("pistiAcePoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_jack_points_title),
          value = pistiPoints.jack,
          range = 0..20,
        ) { onChange("pistiJackPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_sinek2_points_title),
          value = pistiPoints.sinek2,
          range = 0..50,
        ) { onChange("pistiSinek2Points", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_karo10_points_title),
          value = pistiPoints.karo10,
          range = 0..50,
        ) { onChange("pistiKaro10Points", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.pisti_most_cards_points_title),
          value = pistiPoints.mostCards,
          range = 0..50,
        ) { onChange("pistiMostCardsPoints", it.toString()) }
      }
    }
    GameType.TAVLA -> {
      // Hazır ayar birincil seçimdir: geleneksel (küp/katmerli/Crawford
      // kapalı, yeni oyun varsayılanı) veya modern (üçü de açık).
      // Bağımsız seçenekler altında ev kuralı karışımlarına izin verir;
      // karışımda hazır ayar "Özel" görünür.
      val tavlaRules = TavlaEngine.rulesFromConfig(config)
      val tavlaPreset =
        config["tavlaPreset"]?.takeIf { it == TavlaEngine.presetForRules(tavlaRules) }
          ?: TavlaEngine.presetForRules(tavlaRules)
      OptionChips(
        title = stringResource(R.string.tavla_preset_title),
        options =
          listOf(
            TavlaEngine.PRESET_TRADITIONAL to stringResource(R.string.tavla_preset_traditional),
            TavlaEngine.PRESET_MODERN to stringResource(R.string.tavla_preset_modern),
            TavlaEngine.PRESET_CUSTOM to stringResource(R.string.tavla_preset_custom),
          ),
        selectedKey = tavlaPreset,
        onSelect = { preset ->
          TavlaEngine.rulesForPreset(preset)?.let { rules ->
            onChange("tavlaPreset", preset)
            onChange("cube", if (rules.cube) "on" else "off")
            onChange("katmerli", if (rules.katmerli) "on" else "off")
            onChange("crawford", if (rules.crawford) "on" else "off")
          }
        },
      )
      Text(
        stringResource(R.string.tavla_preset_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      EndOptions(
        type,
        config,
        onChange,
        targetValues = listOf("1", "3", "5", "7", "9", "11", "13", "15", "21", "25"),
        defaultTarget = "5",
        allowFree = true,
      )
      fun tavlaToggle(key: String, value: String) {
        onChange(key, value)
        val updated =
          when (key) {
            "cube" -> tavlaRules.copy(cube = value == "on")
            "katmerli" -> tavlaRules.copy(katmerli = value == "on")
            else -> tavlaRules.copy(crawford = value == "on")
          }
        onChange("tavlaPreset", TavlaEngine.presetForRules(updated))
      }
      OptionChips(
        title = stringResource(R.string.tavla_cube_title),
        options =
          listOf(
            "on" to stringResource(R.string.kut_on),
            "off" to stringResource(R.string.kut_off),
          ),
        selectedKey = if (tavlaRules.cube) "on" else "off",
        onSelect = { tavlaToggle("cube", it) },
      )
      OptionChips(
        title = stringResource(R.string.tavla_katmerli_title),
        options =
          listOf(
            "on" to stringResource(R.string.kut_on),
            "off" to stringResource(R.string.kut_off),
          ),
        selectedKey = if (tavlaRules.katmerli) "on" else "off",
        onSelect = { tavlaToggle("katmerli", it) },
      )
      OptionChips(
        title = stringResource(R.string.tavla_crawford_title),
        options =
          listOf(
            "on" to stringResource(R.string.kut_on),
            "off" to stringResource(R.string.kut_off),
          ),
        selectedKey = if (tavlaRules.crawford) "on" else "off",
        onSelect = { tavlaToggle("crawford", it) },
      )
      val tavlaPoints = TavlaEngine.pointsFromConfig(config)
      PointsSettingsSection {
        PointStepperRow(
          label = stringResource(R.string.tavla_normal_points_title),
          value = tavlaPoints.normal,
          range = 0..20,
        ) { onChange("tavlaNormalPoints", it.toString()) }
        PointStepperRow(
          label = stringResource(R.string.tavla_mars_points_title),
          value = tavlaPoints.mars,
          range = 0..20,
        ) { onChange("tavlaMarsPoints", it.toString()) }
        if (tavlaRules.katmerli) {
          PointStepperRow(
            label = stringResource(R.string.tavla_katmerli_points_title),
            value = tavlaPoints.katmerli,
            range = 0..20,
          ) { onChange("tavlaKatmerliPoints", it.toString()) }
        }
      }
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
  defaultTarget: String? = null,
  handsValues: List<String> = listOf("5", "10", "15", "20"),
  defaultHands: String = "15",
  allowFree: Boolean = false,
) {
  val endMode = config["endMode"] ?: "target"
  OptionChips(
    title = stringResource(R.string.generic_end_title),
    options =
      buildList {
        add("target" to stringResource(R.string.generic_end_target))
        add("hands" to stringResource(R.string.generic_end_hands))
        // Hedefsiz oturum: oyun elle bitirilir (örn. tavlada tek oyunlar).
        if (allowFree) add("free" to stringResource(R.string.custom_game_end_none))
      },
    selectedKey = endMode,
    onSelect = { value ->
      onChange("endMode", value)
      if (value != "free") {
        val fallback =
          if (value == "target") defaultTarget ?: targetValues.last()
          else if (type == GameType.PISTI) "1"
          else defaultHands
        val current = config["endValue"]
        val validValues = if (value == "target") targetValues else handsValues + "1"
        if (current == null || current !in validValues) onChange("endValue", fallback)
      }
    },
  )
  if (endMode == "target") {
    OptionChips(
      title = stringResource(R.string.pisti_target_title),
      options = targetValues.map { it to it },
      selectedKey = config["endValue"] ?: defaultTarget ?: targetValues.last(),
      onSelect = { onChange("endValue", it) },
    )
  } else if (endMode == "free") {
    // Hedefsiz oturumda değer seçimi yok.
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
      options = handsValues.map { it to it },
      selectedKey = config["endValue"] ?: defaultHands,
      onSelect = { onChange("endValue", it) },
    )
  }
}
