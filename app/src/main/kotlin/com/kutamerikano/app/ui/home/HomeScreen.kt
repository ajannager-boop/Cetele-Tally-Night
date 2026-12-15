package com.kutamerikano.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kutamerikano.app.Games
import com.kutamerikano.app.GenericGame
import com.kutamerikano.app.History
import com.kutamerikano.app.KutGame
import com.kutamerikano.app.Players
import com.kutamerikano.app.R
import com.kutamerikano.app.Settings
import com.kutamerikano.app.Statistics
import com.kutamerikano.app.Tools
import androidx.compose.material.icons.filled.Build
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.KutGameRepository
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.model.GameType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
  repository: PlayerRepository,
  kutRepository: KutGameRepository? = null,
  private val genericRepository: GenericGameRepository? = null,
) : ViewModel() {
  val playerCount: StateFlow<Int> =
    repository.playerCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

  /** Son 10 aktif oyun (Küt dahil) — ana sayfadaki devam listesi. */
  val activeGames: StateFlow<List<com.kutamerikano.app.core.data.ActiveGameSummary>> =
    genericRepository?.observeActiveSummaries(10)
      ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
      ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())

  fun deleteActiveGame(sessionId: Long) {
    val repo = genericRepository ?: return
    viewModelScope.launch { repo.deleteSession(sessionId) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  repository: PlayerRepository,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
  kutRepository: KutGameRepository? = null,
  genericRepository: GenericGameRepository? = null,
  viewModel: HomeViewModel = viewModel { HomeViewModel(repository, kutRepository, genericRepository) },
) {
  val playerCount by viewModel.playerCount.collectAsStateWithLifecycle()
  val activeGames by viewModel.activeGames.collectAsStateWithLifecycle()
  var deleteTarget by androidx.compose.runtime.remember {
    androidx.compose.runtime.mutableStateOf<com.kutamerikano.app.core.data.ActiveGameSummary?>(null)
  }

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        actions = {
          IconButton(onClick = { onNavigate(Settings) }) {
            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.home_settings))
          }
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Card(
          onClick = { onNavigate(Games) },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(
                      androidx.compose.ui.graphics.Color(0xFF0C6B4F),
                      androidx.compose.ui.graphics.Color(0xFF12805F),
                      androidx.compose.ui.graphics.Color(0xFF0B3D2E),
                    )
                  )
                )
          ) {
            Row(
              modifier = Modifier.padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(56.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Filled.PlayArrow,
                  contentDescription = null,
                  tint = androidx.compose.ui.graphics.Color.White,
                  modifier = Modifier.size(32.dp),
                )
              }
              Column {
                Text(
                  stringResource(R.string.home_new_game),
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = androidx.compose.ui.graphics.Color.White,
                )
                Text(
                  stringResource(R.string.home_new_game_sub),
                  style = MaterialTheme.typography.bodyMedium,
                  color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                )
              }
            }
          }
        }
      }

      if (activeGames.isNotEmpty()) {
        item {
          Text(
            stringResource(R.string.home_active_games),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(activeGames, key = { it.sessionId }) { game ->
          ActiveGameCard(
            game = game,
            onClick = {
              if (game.gameType == GameType.KUT) {
                onNavigate(KutGame(game.sessionId))
              } else {
                onNavigate(GenericGame(game.gameType.name, sessionId = game.sessionId))
              }
            },
            onDelete = { deleteTarget = game },
          )
        }
      }

      item {
        HomeNavCard(
          icon = Icons.Filled.Person,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          title = stringResource(R.string.home_players),
          subtitle = pluralStringResource(R.plurals.players_registered, playerCount, playerCount),
          onClick = { onNavigate(Players) },
        )
      }
      item {
        HomeNavCard(
          icon = Icons.Filled.History,
          containerColor = MaterialTheme.colorScheme.tertiaryContainer,
          title = stringResource(R.string.home_history),
          subtitle = stringResource(R.string.home_history_sub),
          onClick = { onNavigate(History) },
        )
      }
      item {
        HomeNavCard(
          icon = Icons.Filled.BarChart,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          title = stringResource(R.string.home_statistics),
          subtitle = stringResource(R.string.home_statistics_sub),
          onClick = { onNavigate(Statistics) },
        )
      }
      item {
        HomeNavCard(
          icon = Icons.Filled.Build,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          title = stringResource(R.string.tools_title),
          subtitle = stringResource(R.string.tools_subtitle),
          onClick = { onNavigate(Tools) },
        )
      }
      item {
        HomeNavCard(
          icon = Icons.Filled.Settings,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          title = stringResource(R.string.home_settings),
          subtitle = stringResource(R.string.home_settings_sub),
          onClick = { onNavigate(Settings) },
        )
      }

      item {
        Text(
          text = stringResource(R.string.home_footer),
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(stringResource(R.string.active_delete_title)) },
      text = { Text(stringResource(R.string.active_delete_confirm)) },
      confirmButton = {
        TextButton(
          onClick = {
            deleteTarget = null
            viewModel.deleteActiveGame(target.sessionId)
          }
        ) {
          Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text(stringResource(R.string.common_cancel))
        }
      },
    )
  }
}

@Composable
private fun HomeNavCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primaryContainer,
) {
  Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}


@Composable
private fun ActiveGameCard(
  game: com.kutamerikano.app.core.data.ActiveGameSummary,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val title =
    if (game.gameType == GameType.CUSTOM) {
      game.config["name"]?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.game_custom)
    } else {
      stringResource(game.gameType.titleRes)
    }
  val dateText = androidx.compose.runtime.remember(game.createdAt) {
    java.text.DateFormat.getDateTimeInstance(
      java.text.DateFormat.MEDIUM,
      java.text.DateFormat.SHORT,
      java.util.Locale.getDefault(),
    ).format(java.util.Date(game.createdAt))
  }
  Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Filled.PlayArrow,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
          game.playersSeatOrder.joinToString(", ") { it.fullName },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          "$dateText · ${stringResource(R.string.generic_hand_format, game.roundCount)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          Icons.Filled.Delete,
          contentDescription = stringResource(R.string.common_delete),
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
