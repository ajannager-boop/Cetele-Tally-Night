package com.kutamerikano.app.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.Player

val kutAvatarColors =
  listOf(
    Color(0xFF2E7D32),
    Color(0xFF1565C0),
    Color(0xFF6A1B9A),
    Color(0xFFEF6C00),
    Color(0xFFAD1457),
    Color(0xFF00838F),
    Color(0xFF5D4037),
    Color(0xFF37474F),
  )

@Composable
fun KutAvatar(player: Player, modifier: Modifier = Modifier, sizeDp: Int = 48) {
  com.kutamerikano.app.ui.design.PlayerAvatar(
    initials = player.initials,
    colorIndex = player.colorIndex,
    modifier = modifier,
    size = sizeDp.dp,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KutTopBar(
  title: String,
  onBack: () -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
) {
  TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), 
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    navigationIcon = {
      IconButton(
        onClick = onBack,
        modifier =
          Modifier.clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)),
      ) {
        Icon(
          Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.common_back),
        )
      }
    },
    actions = actions,
  )
}
