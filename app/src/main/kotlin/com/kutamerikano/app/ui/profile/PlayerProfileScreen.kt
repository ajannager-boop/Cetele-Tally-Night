package com.kutamerikano.app.ui.profile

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.GenericSessionSnapshot
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.ui.kut.KutAvatar
import com.kutamerikano.app.ui.kut.KutTopBar
import com.kutamerikano.app.ui.design.BrandCard
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.BrandLoading

@Composable
fun PlayerProfileScreen(
  playerRepository: PlayerRepository,
  genericRepository: GenericGameRepository,
  playerId: Long,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val players by playerRepository.players.collectAsState(initial = null)
  val player = players?.firstOrNull { it.id == playerId }
  var loadedGames by remember(playerId) { mutableStateOf<List<GenericSessionSnapshot>?>(null) }
  LaunchedEffect(playerId) { loadedGames = genericRepository.loadFinishedSnapshots() }
  val games = loadedGames.orEmpty()
  val loading = players == null || loadedGames == null

  val myGames = games.filter { game -> game.playersSeatOrder.any { it.id == playerId } }
  val wins =
    myGames.count { game ->
      val ids = game.playersSeatOrder.map { it.id }
      playerId in GameDefinitions.winners(game.gameType, game.config, ids, game.totalsByPlayerId)
    }
  // Kafa kafaya: rakip id -> (benim kazandıklarım, rakibin kazandıkları)
  val h2h = mutableMapOf<Long, Pair<Int, Int>>()
  val opponentNames = mutableMapOf<Long, String>()
  myGames.forEach { game ->
    val ids = game.playersSeatOrder.map { it.id }
    val winnerIds = GameDefinitions.winners(game.gameType, game.config, ids, game.totalsByPlayerId)
    game.playersSeatOrder.filter { it.id != playerId }.forEach { opponent ->
      opponentNames[opponent.id] = opponent.fullName
      val (mine, theirs) = h2h[opponent.id] ?: (0 to 0)
      h2h[opponent.id] =
        (mine + if (playerId in winnerIds) 1 else 0) to
          (theirs + if (opponent.id in winnerIds) 1 else 0)
    }
  }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.player_profile_title), onBack = onBack) },
  ) { innerPadding ->
    if (loading) {
      BrandLoading(modifier = Modifier.padding(innerPadding))
      return@Scaffold
    }
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              player?.let { KutAvatar(it, sizeDp = 68) }
              Text(
                player?.fullName ?: "-",
                style = MaterialTheme.typography.headlineSmall,
              )
            }
            Text(stringResource(R.string.profile_games_format, myGames.size))
            Text(stringResource(R.string.profile_wins_format, wins))
            if (myGames.isEmpty()) {
              Text(stringResource(R.string.profile_no_games), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
      if (h2h.isNotEmpty()) {
        item {
          Text(
            stringResource(R.string.profile_head_to_head),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(h2h.entries.sortedByDescending { it.value.first + it.value.second }, key = { it.key }) { (opponentId, record) ->
          BrandCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(opponentNames[opponentId] ?: "-")
              Text(
                stringResource(
                  R.string.profile_h2h_format,
                  player?.fullName ?: "-",
                  record.first,
                  opponentNames[opponentId] ?: "-",
                  record.second,
                ),
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }
}
