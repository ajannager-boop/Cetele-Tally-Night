package com.nagerlabs.cetele.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.ui.theme.BrandDeepGreen
import com.nagerlabs.cetele.ui.theme.BrandGold
import com.nagerlabs.cetele.ui.theme.BrandGreen

/** Boş liste/durum ekranlarında kullanılan ortak "gece masası" boş durum bileşeni. */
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
    GradientBadge(
      colors = BrandDeepGreen to BrandGreen,
      size = 88.dp,
    ) {
      Icon(
        icon,
        contentDescription = null,
        modifier = Modifier.size(44.dp),
        tint = BrandGold,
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
