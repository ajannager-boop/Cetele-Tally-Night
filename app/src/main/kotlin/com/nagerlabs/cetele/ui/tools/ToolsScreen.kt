package com.nagerlabs.cetele.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.ui.genericgame.OptionChips
import com.nagerlabs.cetele.ui.kut.KutTopBar
import kotlinx.coroutines.delay
import kotlin.random.Random
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.AdaptiveGridMaxWidth
import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.rememberAdaptiveWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun ToolsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  val window = rememberAdaptiveWindow()
  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.tools_title), onBack = onBack) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(AdaptiveGridMaxWidth),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (window.isWide) {
        item {
          Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(modifier = Modifier.weight(1f)) { DiceSection() }
            Box(modifier = Modifier.weight(1f)) { CoinSection() }
          }
        }
        item {
          Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(modifier = Modifier.weight(1f)) { TimerSection() }
            Box(modifier = Modifier.weight(1f)) { NamePickerSection() }
          }
        }
      } else {
        item { DiceSection() }
        item { CoinSection() }
        item { TimerSection() }
        item { NamePickerSection() }
      }
    }
  }
}

@Composable
private fun SectionCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Pair<Color, Color>,
  content: @Composable () -> Unit,
) {
  BrandCard(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        com.nagerlabs.cetele.ui.design.GradientBadge(colors = accent, size = 44.dp) {
          androidx.compose.material3.Icon(
            icon,
            contentDescription = null,
            tint = com.nagerlabs.cetele.ui.theme.BrandCream,
            modifier = Modifier.size(24.dp),
          )
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
      }
      content()
    }
  }
}

@Composable
private fun DiceFace(value: Int) {
  val description = stringResource(R.string.tools_dice_value_format, value)
  val pips =
    when (value) {
      1 -> listOf(4)
      2 -> listOf(0, 8)
      3 -> listOf(0, 4, 8)
      4 -> listOf(0, 2, 6, 8)
      5 -> listOf(0, 2, 4, 6, 8)
      else -> listOf(0, 2, 3, 5, 6, 8)
    }
  Box(
    modifier =
      Modifier.size(56.dp)
        .semantics { contentDescription = description }
        .clip(RoundedCornerShape(14.dp))
        .background(com.nagerlabs.cetele.ui.theme.BrandCream)
        .border(1.dp, com.nagerlabs.cetele.ui.theme.BrandGold, RoundedCornerShape(14.dp))
        .padding(9.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      for (row in 0..2) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          for (col in 0..2) {
            val idx = row * 3 + col
            Box(
              modifier =
                Modifier.size(9.dp)
                  .clip(CircleShape)
                  .background(
                    if (idx in pips) com.nagerlabs.cetele.ui.theme.BrandTea else Color.Transparent
                  )
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiceSection() {
  var count by remember { mutableIntStateOf(2) }
  var results by remember { mutableStateOf<List<Int>>(emptyList()) }
  SectionCard(stringResource(R.string.tools_dice_title), androidx.compose.material.icons.Icons.Rounded.Casino, Color(0xFF6E3B12) to Color(0xFFD98E4A)) {
    OptionChips(
      title = stringResource(R.string.tools_dice_count),
      options = (1..6).map { it.toString() to it.toString() },
      selectedKey = count.toString(),
      onSelect = { count = it.toIntOrNull() ?: 2 },
    )
    if (results.isNotEmpty()) {
      // 6 zar dar ekranda/yatayda iki sütunlu kartta taşmasın: sığmayan
      // zar alt satıra sarılır (sabit Row taşıyordu).
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        results.forEach { DiceFace(it) }
      }
    }
    Button(onClick = { results = List(count) { Random.nextInt(1, 7) } }, modifier = Modifier.fillMaxWidth()) {
      Text(stringResource(R.string.tools_roll))
    }
  }
}

@Composable
private fun CoinSection() {
  var heads by remember { mutableStateOf<Boolean?>(null) }
  SectionCard(stringResource(R.string.tools_coin_title), androidx.compose.material.icons.Icons.Rounded.Toll, Color(0xFF8F6B14) to com.nagerlabs.cetele.ui.theme.BrandGold) {
    heads?.let { isHeads ->
      Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                  listOf(Color(0xFF8F6B14), com.nagerlabs.cetele.ui.theme.BrandGold)
                )
              )
              .border(2.dp, Color(0xFF8F6B14), CircleShape),
          contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
          Text(
            "₺",
            style = MaterialTheme.typography.headlineMedium,
            color = Color(0xFF2E1F00),
          )
        }
        Text(
          stringResource(if (isHeads) R.string.tools_coin_heads else R.string.tools_coin_tails),
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Button(onClick = { heads = Random.nextBoolean() }, modifier = Modifier.fillMaxWidth()) {
      Text(stringResource(R.string.tools_coin_flip))
    }
  }
}

@Composable
private fun TimerSection() {
  var totalSeconds by rememberSaveable { mutableIntStateOf(5 * 60) }
  var remaining by rememberSaveable { mutableIntStateOf(5 * 60) }
  var running by rememberSaveable { mutableStateOf(false) }
  // Bitiş zaman damgası: rotation/process ölümünde sayaç sıfırlanmaz,
  // kalan süre her seferinde damgadan hesaplanır (kayma birikmez).
  var endAtMillis by rememberSaveable { mutableLongStateOf(0L) }
  LaunchedEffect(running, endAtMillis) {
    if (!running) return@LaunchedEffect
    while (true) {
      val millisLeft = endAtMillis - System.currentTimeMillis()
      remaining = ((millisLeft + 999) / 1000).toInt().coerceAtLeast(0)
      if (millisLeft <= 0) {
        running = false
        break
      }
      delay(minOf(250L, millisLeft))
    }
  }
  val mm = remaining / 60
  val ss = remaining % 60
  SectionCard(stringResource(R.string.tools_timer_title), androidx.compose.material.icons.Icons.Rounded.Timer, Color(0xFF0E5A6E) to Color(0xFF1B9AAA)) {
    OptionChips(
      title = stringResource(R.string.tools_timer_title),
      options = listOf(1, 5, 10, 15, 30).map { it.toString() to stringResource(R.string.tools_timer_minutes_format, it) },
      selectedKey = (totalSeconds / 60).toString(),
      onSelect = { value ->
        running = false
        endAtMillis = 0L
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
        onClick = {
          if (running) {
            remaining =
              ((endAtMillis - System.currentTimeMillis() + 999) / 1000)
                .toInt()
                .coerceAtLeast(0)
            running = false
          } else if (remaining > 0) {
            endAtMillis = System.currentTimeMillis() + remaining * 1000L
            running = true
          }
        },
        enabled = remaining > 0,
        modifier = Modifier.weight(1f),
      ) {
        Text(stringResource(if (running) R.string.tools_timer_pause else R.string.tools_timer_start))
      }
      OutlinedButton(
        onClick = {
          running = false
          endAtMillis = 0L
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
  var input by rememberSaveable { mutableStateOf("") }
  var picked by rememberSaveable { mutableStateOf<String?>(null) }
  var error by rememberSaveable { mutableStateOf(false) }
  SectionCard(stringResource(R.string.tools_name_title), androidx.compose.material.icons.Icons.Rounded.Shuffle, com.nagerlabs.cetele.ui.theme.BrandTea to com.nagerlabs.cetele.ui.theme.BrandTeaLight) {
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
