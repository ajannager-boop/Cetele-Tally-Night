package com.kutamerikano.app.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.ui.genericgame.OptionChips
import com.kutamerikano.app.ui.kut.KutTopBar
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun ToolsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  Scaffold(
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.tools_title), onBack = onBack) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item { DiceSection() }
      item { CoinSection() }
      item { TimerSection() }
      item { NamePickerSection() }
    }
  }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      content()
    }
  }
}

@Composable
private fun DiceSection() {
  var count by remember { mutableIntStateOf(2) }
  var results by remember { mutableStateOf<List<Int>>(emptyList()) }
  SectionCard(stringResource(R.string.tools_dice_title)) {
    OptionChips(
      title = stringResource(R.string.tools_dice_count),
      options = (1..6).map { it.toString() to it.toString() },
      selectedKey = count.toString(),
      onSelect = { count = it.toIntOrNull() ?: 2 },
    )
    if (results.isNotEmpty()) {
      Text(
        results.joinToString("  "),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Button(onClick = { results = List(count) { Random.nextInt(1, 7) } }, modifier = Modifier.fillMaxWidth()) {
      Text(stringResource(R.string.tools_roll))
    }
  }
}

@Composable
private fun CoinSection() {
  var heads by remember { mutableStateOf<Boolean?>(null) }
  SectionCard(stringResource(R.string.tools_coin_title)) {
    heads?.let { isHeads ->
      Text(
        stringResource(if (isHeads) R.string.tools_coin_heads else R.string.tools_coin_tails),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Button(onClick = { heads = Random.nextBoolean() }, modifier = Modifier.fillMaxWidth()) {
      Text(stringResource(R.string.tools_coin_flip))
    }
  }
}

@Composable
private fun TimerSection() {
  var totalSeconds by remember { mutableIntStateOf(5 * 60) }
  var remaining by remember { mutableIntStateOf(5 * 60) }
  var running by remember { mutableStateOf(false) }
  LaunchedEffect(running) {
    while (running && remaining > 0) {
      delay(1000)
      if (remaining > 0) remaining--
      if (remaining == 0) running = false
    }
  }
  val mm = remaining / 60
  val ss = remaining % 60
  SectionCard(stringResource(R.string.tools_timer_title)) {
    OptionChips(
      title = stringResource(R.string.tools_timer_title),
      options = listOf(1, 5, 10, 15, 30).map { it.toString() to stringResource(R.string.tools_timer_minutes_format, it) },
      selectedKey = (totalSeconds / 60).toString(),
      onSelect = { value ->
        running = false
        totalSeconds = (value.toIntOrNull() ?: 5) * 60
        remaining = totalSeconds
      },
    )
    Text(
      "%02d:%02d".format(mm, ss),
      style = MaterialTheme.typography.displayMedium,
      fontWeight = FontWeight.Bold,
      color = if (remaining == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      Button(
        onClick = { running = !running },
        enabled = remaining > 0 || !running,
        modifier = Modifier.weight(1f),
      ) {
        Text(stringResource(if (running) R.string.tools_timer_pause else R.string.tools_timer_start))
      }
      OutlinedButton(
        onClick = {
          running = false
          remaining = totalSeconds
        },
        modifier = Modifier.weight(1f),
      ) {
        Text(stringResource(R.string.tools_timer_reset))
      }
    }
  }
}

@Composable
private fun NamePickerSection() {
  var input by remember { mutableStateOf("") }
  var picked by remember { mutableStateOf<String?>(null) }
  var error by remember { mutableStateOf(false) }
  SectionCard(stringResource(R.string.tools_name_title)) {
    OutlinedTextField(
      value = input,
      onValueChange = { input = it },
      label = { Text(stringResource(R.string.tools_name_hint)) },
      modifier = Modifier.fillMaxWidth(),
      minLines = 3,
    )
    if (error) {
      Text(stringResource(R.string.tools_name_empty), color = MaterialTheme.colorScheme.error)
    }
    picked?.let {
      Text(
        it,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Button(
      onClick = {
        val names = input.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) {
          error = true
          picked = null
        } else {
          error = false
          picked = names.random()
        }
      },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(stringResource(R.string.tools_name_pick))
    }
  }
}
