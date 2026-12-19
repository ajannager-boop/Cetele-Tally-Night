package com.nagerlabs.cetele.ui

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
import com.nagerlabs.cetele.ui.design.AdaptiveGridMaxWidth
import com.nagerlabs.cetele.ui.design.BrandBackground
import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.games.GameSelectionScreen
import com.nagerlabs.cetele.ui.guide.GuideScreen
import com.nagerlabs.cetele.ui.home.HomeHeader
import com.nagerlabs.cetele.ui.home.HomeNavCard
import com.nagerlabs.cetele.ui.home.HomeSettingsRow
import com.nagerlabs.cetele.ui.home.NewGameHero
import com.nagerlabs.cetele.ui.theme.BrandGold
import com.nagerlabs.cetele.ui.theme.BrandGreen
import com.nagerlabs.cetele.ui.theme.BrandTea
import com.nagerlabs.cetele.ui.theme.BrandTeaLight
import com.nagerlabs.cetele.ui.theme.KutAppTheme
import com.nagerlabs.cetele.ui.tools.ToolsScreen
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.games.batak.BatakEngine
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.ui.genericgame.GenericOptions
import com.nagerlabs.cetele.ui.genericgame.OptionChips
import com.nagerlabs.cetele.ui.genericgame.PlayerChips
import com.nagerlabs.cetele.ui.genericgame.Stepper
import com.nagerlabs.cetele.ui.kut.KutAvatar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.style.TextAlign
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.ui.design.GameGlyph
import com.nagerlabs.cetele.ui.design.GradientBadge
import com.nagerlabs.cetele.ui.design.brandGoldTextColor
import com.nagerlabs.cetele.ui.design.gameAccent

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

// ---- Google Play mağaza ekran görüntüleri (Türkçe, koyu tema) ----
// Telefon: 1080x2160px (411x822dp @420dpi, 2:1 — Play oran sınırı içinde).
// Tablet: 2560x1600px (1280x800dp @320dpi).

private const val STORE_PHONE = "spec:width=1080px,height=2160px,dpi=420"
private const val STORE_TABLET = "spec:width=2560px,height=1600px,dpi=320"

@Preview(name = "Store 1 Home TR", locale = "tr", device = STORE_PHONE, showBackground = true)
@Composable
private fun StoreHomePreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground {
      Column(
        modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        HomeHeader(onSettings = {})
        NewGameHero(onClick = {})

        // Devam eden oyun bölümü: ActiveGameCard private olduğu için aynı
        // gerçek parçalarla (GradientBadge + GameGlyph) aynalanır.
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = brandGoldTextColor(),
            modifier = Modifier.size(20.dp),
          )
          Text(
            stringResource(R.string.home_active_games),
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Card(
          onClick = {},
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
            GradientBadge(colors = gameAccent(GameType.BATAK), size = 54.dp) {
              GameGlyph(GameType.BATAK, modifier = Modifier.size(34.dp))
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                stringResource(R.string.game_batak),
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                "Ahmet, Mehmet, Ayşe, Fatma",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
              Text(
                "18 Ara 2026 20:30 · " + stringResource(R.string.generic_hand_format, 7),
                style = MaterialTheme.typography.bodySmall,
                color = brandGoldTextColor(),
              )
            }
            IconButton(onClick = {}) {
              Icon(
                Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.common_delete),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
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
}

@Preview(name = "Store 2 Games TR", locale = "tr", device = STORE_PHONE, showBackground = true)
@Composable
private fun StoreGamesPreview() {
  KutAppTheme(darkTheme = true) {
    GameSelectionScreen(onBack = {})
  }
}

@Preview(name = "Store 4 Guide TR", locale = "tr", device = STORE_PHONE, showBackground = true)
@Composable
private fun StoreGuidePreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { GuideScreen(onBack = {}) }
  }
}

@Preview(name = "Store 5 Tools TR", locale = "tr", device = STORE_PHONE, showBackground = true)
@Composable
private fun StoreToolsPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground { ToolsScreen(onBack = {}) }
  }
}

@Preview(name = "Store 6 Tablet TR", locale = "tr", device = STORE_TABLET, showBackground = true)
@Composable
private fun StoreTabletPreview() {
  KutAppTheme(darkTheme = true) {
    GameSelectionScreen(onBack = {})
  }
}

/**
 * Aktif Batak ekranı: GenericActiveContent/BatakPanel ViewModel'e bağlı olduğu
 * için aynı gerçek bileşenlerle (BrandCard, PlayerChips, OptionChips, Stepper,
 * KutAvatar) ve gerçek BatakEngine hesabıyla stateless kompozisyon.
 * Düzen, GenericGameScreen'deki dar ekran LazyColumn sırasının aynısı.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Store 3 Batak TR", locale = "tr", device = STORE_PHONE, showBackground = true)
@Composable
private fun StoreBatakPreview() {
  val players =
    listOf(
      Player(1, "Ahmet", colorIndex = 0),
      Player(2, "Mehmet", colorIndex = 1),
      Player(3, "Ayşe", colorIndex = 2),
      Player(4, "Fatma", colorIndex = 3),
    )
  val totals = mapOf(1L to 42, 2L to 18, 3L to 35, 4L to -6)
  val hands = mapOf(1L to 4, 2L to 3, 3L to 5, 4L to 1)
  val bidderId = 3L
  val bid = 80
  val previewScores =
    BatakEngine.scoreHand(
      mode = BatakEngine.MODE_AUCTION,
      profile = BatakEngine.PROFILE_EL_KADAR,
      bidderId = bidderId,
      bidPoints = bid,
      elByPlayerId = hands,
      zeroPenaltyEnabled = true,
      zeroMode = BatakEngine.ZERO_BID,
    )
  KutAppTheme(darkTheme = true) {
    BrandBackground {
      Scaffold(
        containerColor = Color.Transparent,
        topBar = {
          TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            title = { Text(stringResource(R.string.game_batak)) },
            navigationIcon = {
              IconButton(onClick = {}) {
                Icon(
                  Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.common_back),
                )
              }
            },
          )
        },
      ) { innerPadding ->
        LazyColumn(
          modifier = Modifier.fillMaxHeight().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                stringResource(R.string.generic_hand_of_format, 7, 11),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                stringResource(R.string.generic_leader_gap_format, "Ahmet", 7),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
          }
          item {
            BrandCard(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  stringResource(R.string.generic_totals_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                players.forEach { player ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      KutAvatar(player, sizeDp = 32)
                      Text(player.fullName)
                    }
                    Text(
                      (totals[player.id] ?: 0).toString(),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
          }
          item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                stringResource(R.string.batak_bidder_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              PlayerChips(players, bidderId, null) {}
              Text(
                stringResource(R.string.batak_bid_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                BatakEngine.bidOptions(BatakEngine.MODE_AUCTION).forEach { value ->
                  Surface(
                    shape = RoundedCornerShape(50),
                    color =
                      if (value == bid) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.heightIn(min = 48.dp),
                  ) {
                    Text(
                      value.toString(),
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                      fontWeight = if (value == bid) FontWeight.Bold else FontWeight.Normal,
                    )
                  }
                }
              }
              OptionChips(
                title = stringResource(R.string.batak_trump_title),
                options =
                  listOf(
                    "spades" to stringResource(R.string.suit_spades),
                    "hearts" to stringResource(R.string.suit_hearts),
                    "diamonds" to stringResource(R.string.suit_diamonds),
                    "clubs" to stringResource(R.string.suit_clubs),
                  ),
                selectedKey = "spades",
                onSelect = {},
              )
              Text(
                stringResource(R.string.batak_hands_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              players.forEach { player ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  KutAvatar(player, sizeDp = 36)
                  Text(player.fullName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                  Stepper(value = hands[player.id] ?: 0, onChange = {})
                }
              }
              BrandCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(stringResource(R.string.batak_preview_title), fontWeight = FontWeight.Bold)
                  Text(
                    stringResource(R.string.batak_made),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  players.forEach { player ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(player.fullName)
                      Text(
                        (previewScores[player.id] ?: 0).toString(),
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }
              Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(
                  stringResource(R.string.generic_save_hand),
                  modifier = Modifier.padding(start = 8.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Preview(name = "King Setup TR", locale = "tr", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun KingSetupPreview() {
  KutAppTheme(darkTheme = true) {
    BrandBackground {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Text(
            "King kurulum",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        item {
          GenericOptions(
            type = GameType.KING,
            config = GameDefinitions.defaultsFor(GameType.KING),
            onChange = { _, _ -> },
          )
        }
      }
    }
  }
}
