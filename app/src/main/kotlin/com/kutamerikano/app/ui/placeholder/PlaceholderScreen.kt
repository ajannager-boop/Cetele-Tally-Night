package com.kutamerikano.app.ui.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R

@Composable
fun EmptyState(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    com.kutamerikano.app.ui.design.GradientBadge(
      colors =
        com.kutamerikano.app.ui.theme.BrandDeepGreen to
          com.kutamerikano.app.ui.theme.BrandGreen,
      size = 88.dp,
    ) {
      Icon(
        icon,
        contentDescription = null,
        modifier = Modifier.size(44.dp),
        tint = com.kutamerikano.app.ui.theme.BrandGold,
      )
    }
    Text(
      text = title,
      modifier = Modifier.padding(top = 16.dp),
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center,
    )
    Text(
      text = subtitle,
      modifier = Modifier.padding(top = 4.dp),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceholderScreen(
  title: String,
  emptyTitle: String,
  emptySubtitle: String,
  icon: ImageVector,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = {
      TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), 
        title = { Text(title) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.common_back),
            )
          }
        },
      )
    },
  ) { innerPadding ->
    EmptyState(
      icon = icon,
      title = emptyTitle,
      subtitle = emptySubtitle,
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    )
  }
}
