package com.nagerlabs.cetele.ui.guide

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.kut.KutTopBar
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.AdaptiveGridMaxWidth
import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.rememberAdaptiveWindow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment

private fun guideBodyRes(type: GameType): Int =
  when (type) {
    GameType.KUT -> R.string.guide_kut_body
    GameType.KING -> R.string.guide_king_body
    GameType.OKEY_101 -> R.string.guide_okey101_body
    GameType.OKEY_CLASSIC -> R.string.guide_okey_classic_body
    GameType.BATAK -> R.string.guide_batak_body
    GameType.PISTI -> R.string.guide_pisti_body
    GameType.TAVLA -> R.string.guide_tavla_body
    GameType.CUSTOM -> R.string.guide_kut_body
  }

@Composable
fun GuideScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  var expanded by remember { mutableStateOf<GameType?>(null) }
  val window = rememberAdaptiveWindow()
  val types =
    listOf(
      GameType.KUT,
      GameType.KING,
      GameType.OKEY_101,
      GameType.OKEY_CLASSIC,
      GameType.BATAK,
      GameType.PISTI,
      GameType.TAVLA,
    )
  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.guide_title), onBack = onBack) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(AdaptiveGridMaxWidth),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(types.chunked(if (window.isWide) 2 else 1), key = { it.first().name }) { rowTypes ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
          rowTypes.forEach { type ->
            Box(modifier = Modifier.weight(1f)) {
        BrandCard(
          modifier = Modifier.fillMaxWidth().clickable {
            expanded = if (expanded == type) null else type
          }
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              com.nagerlabs.cetele.ui.design.GradientBadge(
                colors = com.nagerlabs.cetele.ui.design.gameAccent(type),
                size = 52.dp,
              ) {
                com.nagerlabs.cetele.ui.design.GameGlyph(
                  type,
                  modifier = Modifier.size(34.dp),
                )
              }
              Text(
                stringResource(type.titleRes),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
              )
              Icon(
                if (expanded == type) Icons.Rounded.KeyboardArrowUp
                else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = com.nagerlabs.cetele.ui.design.brandGoldTextColor(),
              )
            }
            if (expanded == type) {
              GuideBody(stringResource(guideBodyRes(type)))
            }
          }
        }
            }
          }
          if (rowTypes.size == 1 && window.isWide) {
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/** Renders a guide body: short lines ending with ':' become gold section headings. */
@Composable
private fun GuideBody(body: String) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    body.split('\n').forEach { line ->
      val trimmed = line.trim()
      if (trimmed.isEmpty()) return@forEach
      val isHeading = trimmed.endsWith(':') && trimmed.length <= 32 && !trimmed.contains('.')
      if (isHeading) {
        Text(
          trimmed.removeSuffix(":"),
          style = MaterialTheme.typography.titleSmall,
          color = com.nagerlabs.cetele.ui.design.brandGoldTextColor(),
          modifier = Modifier.padding(top = 8.dp),
        )
      } else {
        Text(trimmed, style = MaterialTheme.typography.bodyMedium)
      }
    }
  }
}
