package com.kutamerikano.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.GenericSessionSnapshot
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.genericgame.OptionChips
import com.kutamerikano.app.ui.genericgame.startOffset
import com.kutamerikano.app.ui.kut.KutAvatar
import com.kutamerikano.app.ui.kut.KutTopBar
import com.kutamerikano.app.ui.design.EmptyState
import com.kutamerikano.app.ui.design.dialogMaxWidth
import com.kutamerikano.app.ui.design.adaptiveContent
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import com.kutamerikano.app.ui.design.BrandCard
import com.kutamerikano.app.ui.design.BrandLoading
import androidx.compose.material.icons.rounded.EmojiEvents

@Composable
private fun useFinishedGames(repository: GenericGameRepository): List<GenericSessionSnapshot>? {
  var games by remember { mutableStateOf<List<GenericSessionSnapshot>?>(null) }
  LaunchedEffect(repository) { games = repository.loadFinishedSnapshots() }
  return games
}

/** Uygulama dili (MainActivity locale'i uygular); sistem dili değil. */
@Composable
private fun appLocale(): Locale =
  androidx.compose.ui.platform.LocalConfiguration.current.locales[0]

private fun formatDate(time: Long?, locale: Locale): String =
  if (time == null) "" else DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(time))

@Composable
fun HistoryScreen(
  repository: GenericGameRepository,
  onBack: () -> Unit,
  onOpenDetail: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val loadedGames = useFinishedGames(repository)
  val locale = appLocale()
  var filter by remember { mutableStateOf<String?>(null) }
  val games = loadedGames.orEmpty()
  val typesPresent = games.map { it.gameType }.distinct()
  val filtered = if (filter == null) games else games.filter { it.gameType.name == filter }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.history_title), onBack = onBack) },
  ) { innerPadding ->
    if (loadedGames == null) {
      BrandLoading(modifier = Modifier.padding(innerPadding))
    } else if (games.isEmpty()) {
      androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentAlignment = Alignment.Center,
      ) {
        EmptyState(
          icon = Icons.Rounded.History,
          title = stringResource(R.string.history_empty_title),
          subtitle = stringResource(R.string.history_empty_sub),
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          val options =
            listOf<Pair<String, String>>("all" to stringResource(R.string.history_filter_all)) +
              typesPresent.map { it.name to stringResource(it.titleRes) }
          OptionChips(
            title = stringResource(R.string.history_filter_all),
            options = options,
            selectedKey = filter ?: "all",
            onSelect = { filter = if (it == "all") null else it },
          )
        }
        items(filtered, key = { it.sessionId }) { game ->
          val totals = game.totalsByPlayerId
          val winners =
            GameDefinitions.winners(game.gameType, game.config, game.playersSeatOrder.map { it.id }, totals)
          val winnerNames =
            game.playersSeatOrder.filter { it.id in winners }.joinToString(", ") { it.fullName }
          val title =
            if (game.gameType == GameType.CUSTOM) {
              game.config["name"]?.takeIf { it.isNotBlank() } ?: stringResource(R.string.game_custom)
            } else {
              stringResource(game.gameType.titleRes)
            }
          BrandCard(modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(game.sessionId) }) {
            Row(
              modifier = Modifier.padding(16.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              com.kutamerikano.app.ui.design.GradientBadge(
                colors = com.kutamerikano.app.ui.design.gameAccent(game.gameType),
                size = 52.dp,
              ) {
                com.kutamerikano.app.ui.design.GameGlyph(
                  game.gameType,
                  modifier = Modifier.size(34.dp),
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(formatDate(game.finishedAt, locale), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                game.playersSeatOrder.joinToString(", ") { it.fullName },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (winnerNames.isNotBlank()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = com.kutamerikano.app.ui.design.brandGoldTextColor(),
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    stringResource(R.string.history_winners_format, winnerNames),
                    fontWeight = FontWeight.SemiBold,
                    color = com.kutamerikano.app.ui.design.brandGoldTextColor(),
                  )
                }
              }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun HistoryDetailScreen(
  repository: GenericGameRepository,
  sessionId: Long,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var snapshot by remember(sessionId) { mutableStateOf<GenericSessionSnapshot?>(null) }
  var auditLogs by remember(sessionId) { mutableStateOf<List<com.kutamerikano.app.core.data.AuditLogEntity>>(emptyList()) }
  var refreshKey by remember(sessionId) { mutableStateOf(0) }
  var loaded by remember(sessionId) { mutableStateOf(false) }
  LaunchedEffect(sessionId, refreshKey) {
    snapshot = repository.loadSnapshot(sessionId)
    auditLogs = repository.getAuditLogs(sessionId)
    loaded = true
  }
  val locale = appLocale()
  var editingRound by remember { mutableStateOf<com.kutamerikano.app.core.data.GenericRoundInfo?>(null) }
  var savingEdit by remember { mutableStateOf(false) }
  val editTexts = remember { androidx.compose.runtime.mutableStateMapOf<Long, String>() }
  val scope = rememberCoroutineScope()
  val game = snapshot

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.history_detail_title), onBack = onBack) },
  ) { innerPadding ->
    if (game == null) {
      if (!loaded) {
        BrandLoading(modifier = Modifier.padding(innerPadding))
      } else {
        androidx.compose.foundation.layout.Box(
          modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
          contentAlignment = Alignment.Center,
        ) {
          Text(stringResource(R.string.history_no_rounds))
        }
      }
    } else {
      val totals = game.totalsByPlayerId
      val offset = startOffset(game.gameType, game.config)
      val byId = game.playersSeatOrder.associateBy { it.id }
      LazyColumn(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              val title =
                if (game.gameType == GameType.CUSTOM) {
                  game.config["name"]?.takeIf { it.isNotBlank() } ?: stringResource(R.string.game_custom)
                } else {
                  stringResource(game.gameType.titleRes)
                }
              Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(formatDate(game.finishedAt, locale), color = MaterialTheme.colorScheme.onSurfaceVariant)
              if (game.gameType == GameType.KING) {
                val balanced = totals.values.sum() == 0
                Text(
                  stringResource(if (balanced) R.string.king_sum_zero_ok else R.string.king_sum_zero_warn),
                  color = if (balanced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              game.playersSeatOrder.forEach { player ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KutAvatar(player, sizeDp = 32)
                    Text(player.fullName)
                  }
                  Text(((totals[player.id] ?: 0) + offset).toString(), fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
        if (game.scoredRounds.size >= 2) {
          item { ScoreChartCard(game) }
        }
        if (game.rounds.isEmpty()) {
          item { Text(stringResource(R.string.history_no_rounds)) }
        }
        items(game.rounds, key = { it.roundId }) { round ->
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  stringResource(R.string.generic_hand_format, round.roundIndex),
                  fontWeight = FontWeight.Bold,
                )
                if (round.scoresByPlayerId.isNotEmpty()) {
                  TextButton(
                    onClick = {
                      editTexts.clear()
                      game.playersSeatOrder.forEach { player ->
                        editTexts[player.id] = (round.scoresByPlayerId[player.id] ?: 0).toString()
                      }
                      editingRound = round
                    }
                  ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.history_edit_title), modifier = Modifier.padding(start = 4.dp))
                  }
                }
              }
              game.playersSeatOrder.forEach { player ->
                val score = round.scoresByPlayerId[player.id] ?: 0
                val penaltySum =
                  round.penalties
                    .filter { p ->
                      game.sessionPlayerIdByPlayerId.entries.firstOrNull { it.value == p.sessionPlayerId }?.key == player.id
                    }
                    .sumOf { it.points }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(player.fullName)
                  Text(
                    if (penaltySum != 0) "$score (+$penaltySum) = ${score + penaltySum}" else score.toString(),
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
            }
          }
        }
        if (auditLogs.isNotEmpty()) {
          item {
            BrandCard(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  stringResource(R.string.history_audit_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                auditLogs.forEach { log ->
                  val playerName =
                    game.playersSeatOrder.firstOrNull { it.id == log.playerId }?.fullName ?: "#${log.playerId}"
                  Text(
                    stringResource(
                      R.string.history_audit_format,
                      formatDate(log.createdAt, locale),
                      log.roundIndex,
                      playerName,
                      log.oldPoints,
                      log.newPoints,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
          }
        }
      }
      editingRound?.let { round ->
        AlertDialog(
          modifier = Modifier.dialogMaxWidth(),
          onDismissRequest = { editingRound = null },
          title = { Text(stringResource(R.string.history_edit_title)) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              game.playersSeatOrder.forEach { player ->
                OutlinedTextField(
                  value = editTexts[player.id] ?: "",
                  onValueChange = {
                    editTexts[player.id] =
                      com.kutamerikano.app.ui.sanitizeManualScoreInput(it)
                  },
                  isError =
                    com.kutamerikano.app.ui.parseManualScore(editTexts[player.id] ?: "") == null,
                  label = { Text(player.fullName) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          },
          confirmButton = {
            val editValid =
              game.playersSeatOrder.all {
                com.kutamerikano.app.ui.parseManualScore(editTexts[it.id] ?: "") != null
              }
            TextButton(
              enabled = editValid && !savingEdit,
              onClick = {
                if (savingEdit) return@TextButton
                savingEdit = true
                val newScores =
                  game.playersSeatOrder.associate { player ->
                    player.id to
                      (com.kutamerikano.app.ui.parseManualScore(editTexts[player.id] ?: "")
                        ?: (round.scoresByPlayerId[player.id] ?: 0))
                  }
                scope.launch {
                  repository.updateRoundScores(
                    sessionId = game.sessionId,
                    roundId = round.roundId,
                    roundIndex = round.roundIndex,
                    sessionPlayerIdByPlayerId = game.sessionPlayerIdByPlayerId,
                    playersSeatOrder = game.playersSeatOrder,
                    newScoresByPlayerId = newScores,
                  )
                  editingRound = null
                  savingEdit = false
                  refreshKey++
                }
              }
            ) {
              Text(stringResource(R.string.common_ok))
            }
          },
          dismissButton = {
            TextButton(onClick = { editingRound = null }) {
              Text(stringResource(R.string.common_cancel))
            }
          },
        )
      }
    }
  }
}

@Composable
private fun ScoreChartCard(game: GenericSessionSnapshot) {
  val rounds = game.scoredRounds
  val players = game.playersSeatOrder
  val colors =
    listOf(
      Color(0xFF0C6B4F),
      Color(0xFFB5502E),
      Color(0xFF3366CC),
      Color(0xFF8F6B14),
    )
  val series: List<List<Int>> =
    players.map { player ->
      val cumulative = mutableListOf(0)
      var running = 0
      rounds.forEach { round ->
        val penalty =
          round.penalties
            .filter { p ->
              game.sessionPlayerIdByPlayerId.entries.firstOrNull { it.value == p.sessionPlayerId }?.key == player.id
            }
            .sumOf { it.points }
        running += (round.scoresByPlayerId[player.id] ?: 0) + penalty
        cumulative.add(running)
      }
      cumulative
    }
  BrandCard(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        stringResource(R.string.generic_score_chart_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
        val allValues = series.flatten()
        val minY = (allValues.minOrNull() ?: 0).toFloat()
        val maxY = (allValues.maxOrNull() ?: 0).toFloat()
        val range = (maxY - minY).takeIf { it > 0f } ?: 1f
        val stepX = if (rounds.size > 0) size.width / rounds.size else size.width
        fun point(index: Int, value: Int): Offset {
          val x = index * stepX
          val y = size.height - ((value - minY) / range) * (size.height - 16f) - 8f
          return Offset(x, y)
        }
        series.forEachIndexed { playerIndex, values ->
          val color = colors[playerIndex % colors.size]
          val path = Path()
          values.forEachIndexed { index, value ->
            val pt = point(index, value)
            if (index == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
          }
          drawPath(path, color, style = Stroke(width = 3f))
          values.forEachIndexed { index, value ->
            drawCircle(color, radius = 4f, center = point(index, value))
          }
        }
      }
      players.forEachIndexed { index, player ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier =
              Modifier.size(12.dp).background(colors[index % colors.size], CircleShape)
          )
          Text(player.fullName, style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}

@Composable
fun StatisticsScreen(
  repository: GenericGameRepository,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val loadedGames = useFinishedGames(repository)
  val locale = appLocale()
  val games = loadedGames.orEmpty()

  Scaffold(containerColor = Color.Transparent,
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.statistics_title), onBack = onBack) },
  ) { innerPadding ->
    if (loadedGames == null) {
      BrandLoading(modifier = Modifier.padding(innerPadding))
    } else if (games.isEmpty()) {
      androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentAlignment = Alignment.Center,
      ) {
        EmptyState(
          icon = Icons.Rounded.BarChart,
          title = stringResource(R.string.statistics_empty_title),
          subtitle = stringResource(R.string.stats_empty_sub),
        )
      }
    } else {
      val totalRounds = games.sumOf { it.rounds.size }
      val uniquePlayers = games.flatMap { it.playersSeatOrder.map { p -> p.id } }.distinct().size
      val mostPlayed = games.groupingBy { it.gameType }.eachCount().maxByOrNull { it.value }?.key
      val playerStats = computePlayerStats(games)

      LazyColumn(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              StatRow(stringResource(R.string.stats_total_games), games.size.toString())
              StatRow(stringResource(R.string.stats_total_rounds), totalRounds.toString())
              StatRow(stringResource(R.string.stats_unique_players), uniquePlayers.toString())
              if (mostPlayed != null) {
                StatRow(stringResource(R.string.stats_most_played), stringResource(mostPlayed.titleRes))
              }
            }
          }
        }
        item {
          Text(
            stringResource(R.string.stats_players_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(playerStats, key = { it.player.id }) { stat ->
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KutAvatar(stat.player)
                Text(stat.player.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              }
              Text(stringResource(R.string.stats_played_format, stat.played))
              Text(stringResource(R.string.stats_wins_format, stat.wins))
              // Ortalama/en iyi/en kötü oyun türü bazlı: farklı ölçek ve yöndeki
              // oyunlar (örn. King −2000, Tavla 5) aynı ortalamada karışmaz.
              stat.byGame.forEach { line ->
                Text(
                  stringResource(
                    R.string.stats_by_game_format,
                    stringResource(line.gameType.titleRes),
                    String.format(locale, "%.1f", line.average),
                    line.best,
                    line.worst,
                    line.games,
                  ),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun StatRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, fontWeight = FontWeight.Bold, color = com.kutamerikano.app.ui.design.brandGoldTextColor())
  }
}

internal data class GameStatLine(
  val gameType: GameType,
  val games: Int,
  val average: Double,
  val best: Int,
  val worst: Int,
)

private data class PlayerStatLine(
  val player: com.kutamerikano.app.core.data.Player,
  val played: Int,
  val wins: Int,
  val byGame: List<GameStatLine>,
)

/**
 * En iyi/en kötü toplam, oyunun kazanan yönüne göre: yüksek kazanan oyunlarda
 * (King/Batak/Pişti/Tavla/Klasik Okey) best=max; düşük kazananlarda (101)
 * best=min. Boş listede (0, 0).
 */
internal fun bestWorst(totals: List<Int>, winnerHighest: Boolean): Pair<Int, Int> =
  when {
    totals.isEmpty() -> 0 to 0
    winnerHighest -> totals.max() to totals.min()
    else -> totals.min() to totals.max()
  }

private fun computePlayerStats(games: List<GenericSessionSnapshot>): List<PlayerStatLine> {
  val byPlayer = mutableMapOf<Long, com.kutamerikano.app.core.data.Player>()
  val played = mutableMapOf<Long, Int>()
  val wins = mutableMapOf<Long, Int>()
  // Oyuncu → oyun türü → (kazanan yönü, toplamlar). Yön config'e bağlı
  // olabildiği için (özel oyun) tür içinde de ilk oyunun yönü kullanılır;
  // aynı türde yön değişmişse en son oyunun yönü geçerlidir.
  val totalsByPlayerAndGame =
    mutableMapOf<Long, MutableMap<GameType, Pair<Boolean, MutableList<Int>>>>()
  games.forEach { game ->
    val totals = game.totalsByPlayerId
    val offset = startOffset(game.gameType, game.config)
    val winnerIds =
      GameDefinitions.winners(game.gameType, game.config, game.playersSeatOrder.map { it.id }, totals)
    val highest = GameDefinitions.winnerHighest(game.gameType, game.config)
    game.playersSeatOrder.forEach { player ->
      byPlayer[player.id] = player
      played[player.id] = (played[player.id] ?: 0) + 1
      if (player.id in winnerIds) wins[player.id] = (wins[player.id] ?: 0) + 1
      val perGame = totalsByPlayerAndGame.getOrPut(player.id) { mutableMapOf() }
      val entry = perGame.getOrPut(game.gameType) { highest to mutableListOf() }
      perGame[game.gameType] = highest to entry.second
      entry.second.add((totals[player.id] ?: 0) + offset)
    }
  }
  return byPlayer.values
    .map { player ->
      val byGame =
        totalsByPlayerAndGame[player.id].orEmpty().entries
          .map { (type, directionAndTotals) ->
            val (highest, list) = directionAndTotals
            val (best, worst) = bestWorst(list, highest)
            GameStatLine(
              gameType = type,
              games = list.size,
              average = if (list.isEmpty()) 0.0 else list.average(),
              best = best,
              worst = worst,
            )
          }
          .sortedByDescending { it.games }
      PlayerStatLine(
        player = player,
        played = played[player.id] ?: 0,
        wins = wins[player.id] ?: 0,
        byGame = byGame,
      )
    }
    .sortedWith(compareByDescending<PlayerStatLine> { it.wins }.thenByDescending { it.played })
}
