package com.nagerlabs.cetele.ui.kut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.games.kut.KutEngine

@Composable
fun KutAvatar(player: Player, modifier: Modifier = Modifier, sizeDp: Int = 48) {
  com.nagerlabs.cetele.ui.design.PlayerAvatar(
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

/** Ceza/bonus kaleminin yerelleştirilmiş etiketi; bilinmeyen türde kayıtlı etiket kullanılır. */
@Composable
fun kutPenaltyLabel(typeKey: String, storedLabel: String): String =
  when (typeKey) {
    KutEngine.ISLER_PENALTY_TYPE_KEY -> stringResource(R.string.kut_penalty_isler)
    KutEngine.SPEAKER_BONUS_TYPE_KEY -> stringResource(R.string.kut_speaker_bonus_title)
    else -> storedLabel
  }

/**
 * Küt alt ekranları için süreç ölümü koruması: oyun durumu boşsa aktif oyun
 * geri yüklenene kadar yükleniyor (aktif oyun yoksa bilgi) gösterilir ve
 * asıl içerik hiç çizilmez. Böylece boş görev/skor ekranı açılmaz; skor
 * formunun saveable durumu da yanlış (0) oturum anahtarıyla ezilmez.
 *
 * @return true ise içerik çizilebilir.
 */
@Composable
fun rememberKutGameRestored(viewModel: KutGameViewModel, title: String, onBack: () -> Unit): Boolean {
  val state = viewModel.uiState.collectAsStateWithLifecycle().value
  LaunchedEffect(Unit) { viewModel.restoreIfNeeded() }
  if (state.started) return true
  Scaffold(
    containerColor = Color.Transparent,
    topBar = { KutTopBar(title = title, onBack = onBack) },
  ) { innerPadding ->
    if (state.loading) {
      com.nagerlabs.cetele.ui.design.BrandLoading(modifier = Modifier.padding(innerPadding))
    } else {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = androidx.compose.ui.Alignment.Center,
      ) {
        Text(
          stringResource(R.string.kut_task_not_selected),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
  return false
}
