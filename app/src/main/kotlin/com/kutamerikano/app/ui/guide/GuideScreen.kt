package com.kutamerikano.app.ui.guide

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.kut.KutTopBar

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
  Scaffold(
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.guide_title), onBack = onBack) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(types, key = { it.name }) { type ->
        Card(
          modifier = Modifier.fillMaxWidth().clickable {
            expanded = if (expanded == type) null else type
          }
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              stringResource(type.titleRes),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (expanded == type) {
              Text(stringResource(guideBodyRes(type)), style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }
  }
}
