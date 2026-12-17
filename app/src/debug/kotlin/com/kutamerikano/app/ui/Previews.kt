package com.kutamerikano.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.ui.design.AdaptiveGridMaxWidth
import com.kutamerikano.app.ui.design.BrandBackground
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.games.GameSelectionScreen
import com.kutamerikano.app.ui.guide.GuideScreen
import com.kutamerikano.app.ui.home.HomeHeader
import com.kutamerikano.app.ui.home.HomeNavCard
import com.kutamerikano.app.ui.home.HomeSettingsRow
import com.kutamerikano.app.ui.home.NewGameHero
import com.kutamerikano.app.ui.theme.BrandGold
import com.kutamerikano.app.ui.theme.BrandGreen
import com.kutamerikano.app.ui.theme.BrandTea
import com.kutamerikano.app.ui.theme.BrandTeaLight
import com.kutamerikano.app.ui.theme.KutAppTheme
import com.kutamerikano.app.ui.tools.ToolsScreen

// @Preview'lar yalnızca debug kaynak setinde: ui-tooling-preview release'e girmez.

@Preview(name = "Games dark", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun GameSelectionPreview() {
  KutAppTheme(darkTheme = true) {
    GameSelectionScreen(onBack = {})
  }
}

@Preview(name = "Guide dark", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun GuidePreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { GuideScreen(onBack = {}) }
  }
}

@Preview(name = "Tools dark", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ToolsPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { ToolsScreen(onBack = {}) }
  }
}

@Preview(name = "Home dark", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HomePreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground {
      Column(
        modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 56.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        HomeHeader(onSettings = {})
        NewGameHero(onClick = {})
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Groups,
            accent = BrandGreen to Color(0xFF12A150),
            title = "Oyuncular",
            subtitle = "4 oyuncu kayıtlı",
            onClick = {},
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.History,
            accent = BrandTea to BrandTeaLight,
            title = "Oyun Geçmişi",
            subtitle = "Tamamlanan oyunlar",
            onClick = {},
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Leaderboard,
            accent = Color(0xFF8F6B14) to BrandGold,
            title = "İstatistikler",
            subtitle = "Oyuncu ve oyun istatistikleri",
            onClick = {},
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Handyman,
            accent = Color(0xFF0E5A6E) to Color(0xFF1B9AAA),
            title = "Araçlar",
            subtitle = "Zar, yazı-tura, sayaç ve isim kurası",
            onClick = {},
          )
        }
        HomeSettingsRow(onClick = {})
      }
    }
  }
}

@Preview(name = "Games tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun GameSelectionTabletPreview() {
  KutAppTheme(darkTheme = true) {
    GameSelectionScreen(onBack = {})
  }
}

@Preview(name = "Games tablet portrait", widthDp = 800, heightDp = 1280, showBackground = true)
@Composable
private fun GameSelectionTabletPortraitPreview() {
  KutAppTheme(darkTheme = true) {
    GameSelectionScreen(onBack = {})
  }
}

@Preview(name = "Guide tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun GuideTabletPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { GuideScreen(onBack = {}) }
  }
}

@Preview(name = "Tools tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun ToolsTabletPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { ToolsScreen(onBack = {}) }
  }
}

@Preview(name = "Home tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun HomeTabletPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground {
      Column(
        modifier =
          Modifier.adaptiveContent(AdaptiveGridMaxWidth)
            .padding(start = 20.dp, end = 20.dp, top = 56.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        HomeHeader(onSettings = {})
        NewGameHero(onClick = {})
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Groups,
            accent = BrandGreen to Color(0xFF12A150),
            title = "Oyuncular",
            subtitle = "4 oyuncu kayıtlı",
            onClick = {},
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.History,
            accent = BrandTea to BrandTeaLight,
            title = "Oyun Geçmişi",
            subtitle = "Tamamlanan oyunlar",
            onClick = {},
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Leaderboard,
            accent = Color(0xFF8F6B14) to BrandGold,
            title = "İstatistikler",
            subtitle = "Oyuncu ve oyun istatistikleri",
            onClick = {},
          )
          HomeNavCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Handyman,
            accent = Color(0xFF0E5A6E) to Color(0xFF1B9AAA),
            title = "Araçlar",
            subtitle = "Zar, yazı-tura, sayaç ve isim kurası",
            onClick = {},
          )
        }
        HomeSettingsRow(onClick = {})
      }
    }
  }
}
