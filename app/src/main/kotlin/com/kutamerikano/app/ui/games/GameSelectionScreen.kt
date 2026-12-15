package com.kutamerikano.app.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lens
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSelectionScreen(
  onBack: () -> Unit,
  onKutClick: () -> Unit = {},
  onGameClick: (GameType) -> Unit = {},
  onGuideClick: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selected by remember { mutableStateOf<GameType?>(null) }

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.games_title)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.common_back),
            )
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          stringResource(R.string.games_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 4.dp),
        )
      }
      item {
        androidx.compose.material3.OutlinedButton(
          onClick = onGuideClick,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(stringResource(R.string.guide_title))
        }
      }
      items(GameType.entries, key = { it.name }) { game ->
        GameCard(
          game = game,
          onClick = {
            when {
              game == GameType.KUT -> onKutClick()
              game.available -> onGameClick(game)
              else -> selected = game
            }
          },
        )
      }
    }
  }

  selected?.let { game ->
    AlertDialog(
      onDismissRequest = { selected = null },
      title = { Text(stringResource(game.titleRes)) },
      text = { Text(stringResource(R.string.games_coming_soon_msg)) },
      confirmButton = {
        TextButton(onClick = { selected = null }) { Text(stringResource(R.string.common_ok)) }
      },
    )
  }
}

@Composable
private fun GameCard(game: GameType, onClick: () -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier =
          Modifier.size(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(gameIcon(game), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          stringResource(game.titleRes),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          stringResource(game.subtitleRes),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!game.available) {
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.secondaryContainer)
              .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            stringResource(R.string.games_coming_soon),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

private fun gameIcon(game: GameType): ImageVector =
  when (game) {
    GameType.KUT -> Icons.Filled.Style
    GameType.KING -> Icons.Filled.Star
    GameType.OKEY_101 -> Icons.Filled.GridView
    GameType.OKEY_CLASSIC -> Icons.Filled.Lens
    GameType.BATAK -> Icons.Filled.Bolt
    GameType.PISTI -> Icons.Filled.Layers
    GameType.TAVLA -> Icons.Filled.Casino
    GameType.CUSTOM -> Icons.Filled.Tune
  }
