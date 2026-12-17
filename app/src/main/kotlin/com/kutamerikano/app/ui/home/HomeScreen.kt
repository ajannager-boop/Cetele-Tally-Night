package com.kutamerikano.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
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
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.KutGameRepository
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.design.AdaptiveGridMaxWidth
import com.kutamerikano.app.ui.design.dialogMaxWidth
import com.kutamerikano.app.ui.design.BrandBackground
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.rememberAdaptiveWindow
import com.kutamerikano.app.ui.design.GameGlyph
import com.kutamerikano.app.ui.design.GradientBadge
import com.kutamerikano.app.ui.design.drawTallyMarks
import com.kutamerikano.app.ui.design.gameAccent
import com.kutamerikano.app.ui.theme.BrandCream
import com.kutamerikano.app.ui.theme.BrandDeepGreen
import com.kutamerikano.app.ui.theme.BrandGold
import com.kutamerikano.app.ui.theme.BrandGreen
import com.kutamerikano.app.ui.theme.BrandTea
import com.kutamerikano.app.ui.theme.BrandTeaLight
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
  var deleteTarget by remember {
    mutableStateOf<com.kutamerikano.app.core.data.ActiveGameSummary?>(null)
  }
  val window = rememberAdaptiveWindow()

  BrandBackground(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.fillMaxHeight().adaptiveContent(AdaptiveGridMaxWidth),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item { HomeHeader(onSettings = { onNavigate(Settings) }) }
      item { NewGameHero(onClick = { onNavigate(Games) }) }

      if (activeGames.isNotEmpty()) {
        item {
          SectionTitle(
            icon = Icons.Rounded.PlayArrow,
            text = stringResource(R.string.home_active_games),
          )
        }
        if (window.isWide) {
          items(activeGames.chunked(2), key = { it.first().sessionId }) { rowGames ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              rowGames.forEach { game ->
                Box(modifier = Modifier.weight(1f)) {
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
              if (rowGames.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        } else {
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
      }

      if (window.isExpanded) {
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HomeNavCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Rounded.Groups,
              accent = BrandGreen to Color(0xFF12A150),
              title = stringResource(R.string.home_players),
              subtitle = pluralStringResource(R.plurals.players_registered, playerCount, playerCount),
              onClick = { onNavigate(Players) },
            )
            HomeNavCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Rounded.History,
              accent = BrandTea to BrandTeaLight,
              title = stringResource(R.string.home_history),
              subtitle = stringResource(R.string.home_history_sub),
              onClick = { onNavigate(History) },
            )
            HomeNavCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Rounded.Leaderboard,
              accent = Color(0xFF8F6B14) to BrandGold,
              title = stringResource(R.string.home_statistics),
              subtitle = stringResource(R.string.home_statistics_sub),
              onClick = { onNavigate(Statistics) },
            )
            HomeNavCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Rounded.Handyman,
              accent = Color(0xFF0E5A6E) to Color(0xFF1B9AAA),
              title = stringResource(R.string.tools_title),
              subtitle = stringResource(R.string.tools_subtitle),
              onClick = { onNavigate(Tools) },
            )
          }
        }
      } else {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Groups,
            accent = BrandGreen to Color(0xFF12A150),
            title = stringResource(R.string.home_players),
            subtitle = pluralStringResource(R.plurals.players_registered, playerCount, playerCount),
            onClick = { onNavigate(Players) },
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.History,
            accent = BrandTea to BrandTeaLight,
            title = stringResource(R.string.home_history),
            subtitle = stringResource(R.string.home_history_sub),
            onClick = { onNavigate(History) },
          )
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Leaderboard,
            accent = Color(0xFF8F6B14) to BrandGold,
            title = stringResource(R.string.home_statistics),
            subtitle = stringResource(R.string.home_statistics_sub),
            onClick = { onNavigate(Statistics) },
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Handyman,
            accent = Color(0xFF0E5A6E) to Color(0xFF1B9AAA),
            title = stringResource(R.string.tools_title),
            subtitle = stringResource(R.string.tools_subtitle),
            onClick = { onNavigate(Tools) },
          )
        }
      }
      }
      item {
        HomeSettingsRow(onClick = { onNavigate(Settings) })
      }
      item {
        Text(
          text = stringResource(R.string.home_footer),
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
          textAlign = TextAlign.Center,
        )
      }
    }
  }

  deleteTarget?.let { target ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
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
internal fun HomeHeader(onSettings: () -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    Box(
      modifier =
        Modifier.size(62.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(Brush.linearGradient(listOf(BrandDeepGreen, BrandGreen)))
          .border(1.dp, BrandGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.ic_launcher_foreground),
        contentDescription = null,
        modifier = Modifier.size(56.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Çetele",
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = stringResource(R.string.home_tagline),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Box(
      modifier =
        Modifier.size(46.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      IconButton(onClick = onSettings) {
        Icon(
          Icons.Rounded.Settings,
          contentDescription = stringResource(R.string.home_settings),
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
internal fun NewGameHero(onClick: () -> Unit) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(30.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF0B4A24), BrandGreen, Color(0xFF0E7A3E))
            )
          )
          .border(1.dp, BrandGold.copy(alpha = 0.30f), RoundedCornerShape(30.dp))
    ) {
      Canvas(Modifier.matchParentSize()) {
        drawCircle(
          brush =
            Brush.radialGradient(
              listOf(BrandGold.copy(alpha = 0.35f), Color.Transparent),
              center = Offset(size.width * 0.92f, size.height * 0.1f),
              radius = size.width * 0.55f,
            ),
          radius = size.width * 0.55f,
          center = Offset(size.width * 0.92f, size.height * 0.1f),
        )
        drawTallyMarks(
          origin = Offset(size.width * 0.58f, size.height * 0.58f),
          scale = 0.55f,
          color = BrandCream.copy(alpha = 0.10f),
        )
      }
      Row(
        modifier = Modifier.padding(start = 22.dp, end = 10.dp, top = 20.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            stringResource(R.string.home_new_game),
            style = MaterialTheme.typography.headlineLarge,
            color = BrandCream,
          )
          Text(
            stringResource(R.string.home_new_game_sub),
            style = MaterialTheme.typography.bodyMedium,
            color = BrandCream.copy(alpha = 0.85f),
          )
          Spacer(Modifier.size(6.dp))
          Row(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(BrandGold)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = Color(0xFF2E1F00),
              modifier = Modifier.size(18.dp),
            )
            Text(
              stringResource(R.string.home_new_game),
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFF2E1F00),
            )
          }
        }
        Image(
          painter = painterResource(R.drawable.ic_launcher_foreground),
          contentDescription = null,
          modifier = Modifier.size(if (rememberAdaptiveWindow().isWide) 150.dp else 118.dp),
        )
      }
    }
  }
}

@Composable
private fun SectionTitle(icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.padding(top = 4.dp),
  ) {
    Icon(icon, contentDescription = null, tint = com.kutamerikano.app.ui.design.brandGoldTextColor(), modifier = Modifier.size(20.dp))
    Text(text, style = MaterialTheme.typography.titleLarge)
  }
}

@Composable
internal fun HomeNavCard(
  icon: ImageVector,
  accent: Pair<Color, Color>,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.heightIn(min = 148.dp),
    shape = RoundedCornerShape(26.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GradientBadge(colors = accent, size = 48.dp) {
        Icon(icon, contentDescription = null, tint = BrandCream, modifier = Modifier.size(26.dp))
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
        )
      }
    }
  }
}

@Composable
internal fun HomeSettingsRow(onClick: () -> Unit) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      GradientBadge(colors = Color(0xFF37474F) to Color(0xFF78909C), size = 48.dp) {
        Icon(
          Icons.Rounded.Settings,
          contentDescription = null,
          tint = BrandCream,
          modifier = Modifier.size(26.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(stringResource(R.string.home_settings), style = MaterialTheme.typography.titleMedium)
        Text(
          stringResource(R.string.home_settings_sub),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
  val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
  val dateText = remember(game.createdAt, locale) {
    java.text.DateFormat.getDateTimeInstance(
      java.text.DateFormat.MEDIUM,
      java.text.DateFormat.SHORT,
      locale,
    ).format(java.util.Date(game.createdAt))
  }
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
      ),
    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      GradientBadge(colors = gameAccent(game.gameType), size = 54.dp) {
        GameGlyph(game.gameType, modifier = Modifier.size(34.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
          game.playersSeatOrder.joinToString(", ") { it.fullName },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          "$dateText · ${stringResource(R.string.generic_hand_format, game.roundCount)}",
          style = MaterialTheme.typography.bodySmall,
          color = com.kutamerikano.app.ui.design.brandGoldTextColor(),
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          Icons.Rounded.Delete,
          contentDescription = stringResource(R.string.common_delete),
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
