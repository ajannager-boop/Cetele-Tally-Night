package com.kutamerikano.app.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.design.AdaptiveGridMaxWidth
import com.kutamerikano.app.ui.design.dialogMaxWidth
import com.kutamerikano.app.ui.design.BrandBackground
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.rememberAdaptiveWindow
import com.kutamerikano.app.ui.design.GameGlyph
import com.kutamerikano.app.ui.design.GradientBadge
import com.kutamerikano.app.ui.design.gameAccent
import com.kutamerikano.app.ui.theme.BrandGold

@Composable
fun GameSelectionScreen(
  onBack: () -> Unit,
  onKutClick: () -> Unit = {},
  onGameClick: (GameType) -> Unit = {},
  onGuideClick: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selected by remember { mutableStateOf<GameType?>(null) }
  val window = rememberAdaptiveWindow()
  val columns =
    when {
      window.widthDp >= 1200 -> 4
      window.isExpanded -> 3
      window.isWide -> 2
      else -> 1
    }

  BrandBackground(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.fillMaxHeight().adaptiveContent(AdaptiveGridMaxWidth),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 52.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            IconButton(onClick = onBack) {
              Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.common_back),
              )
            }
          }
          Column {
            Text(
              stringResource(R.string.games_title),
              style = MaterialTheme.typography.headlineLarge,
            )
            Text(
              stringResource(R.string.games_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      item {
        Card(
          onClick = onGuideClick,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
            ),
          border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.35f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.MenuBook,
              contentDescription = null,
              tint = BrandGold,
              modifier = Modifier.size(24.dp),
            )
            Text(
              stringResource(R.string.guide_title),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            Icon(
              Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      items(GameType.entries.chunked(columns), key = { it.first().name }) { rowGames ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          rowGames.forEach { game ->
            Box(modifier = Modifier.weight(1f)) {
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
          repeat(columns - rowGames.size) { Spacer(modifier = Modifier.weight(1f)) }
        }
      }
    }
  }

  selected?.let { game ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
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
  val accent = gameAccent(game)
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
      ),
    border = BorderStroke(1.dp, accent.second.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      GradientBadge(colors = accent, size = 62.dp) {
        GameGlyph(game, modifier = Modifier.size(40.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          stringResource(game.titleRes),
          style = MaterialTheme.typography.titleLarge,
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
          )
        }
      } else {
        Icon(
          Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = accent.second,
        )
      }
    }
  }
}
