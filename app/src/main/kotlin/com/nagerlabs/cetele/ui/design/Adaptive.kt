package com.nagerlabs.cetele.ui.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ekran genişliğine göre düzen kararları (tablet / katlanabilir / yatay).
 * Yeni bağımlılık yok; LocalConfiguration üzerinden hesaplanır.
 *
 * Kırılma noktaları (Material pencere boyutu sınıflarıyla aynı):
 * - dar (telefon dikey): < 600dp — mevcut düzen birebir korunur
 * - geniş: >= 600dp — içerik ortalanır, sütun sayısı artar
 * - çok geniş: >= 840dp — oyun ekranlarında iki sütun (tablo + giriş)
 */
data class AdaptiveWindow(val widthDp: Int, val heightDp: Int) {
  val isWide: Boolean get() = widthDp >= 600
  val isExpanded: Boolean get() = widthDp >= 840

  /** Yatay telefon gibi yüksekliği dar ekranlar: sabit yükseklikler taşabilir. */
  val isShortHeight: Boolean get() = heightDp < 480
}

@Composable
fun rememberAdaptiveWindow(): AdaptiveWindow {
  val configuration = LocalConfiguration.current
  return AdaptiveWindow(
    widthDp = configuration.screenWidthDp,
    heightDp = configuration.screenHeightDp,
  )
}

/**
 * İçeriği en fazla [maxWidth] genişliğinde tutup yatayda ortalar.
 * Dar ekranda (telefon) genişlik ekranı doldurduğu için görünüm değişmez.
 * Kapsayıcının kendisinin tam genişlikte olması gerekir; yükseklik için
 * ayrıca fillMaxHeight() ile birlikte kullanılır.
 */
fun Modifier.adaptiveContent(maxWidth: Dp = 840.dp): Modifier =
  this.fillMaxWidth()
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = maxWidth)

/** Liste/form ekranları için standart içerik genişliği. */
val AdaptiveListMaxWidth: Dp = 840.dp

/** Ana ekran / oyun seçimi gibi kart ızgaraları için içerik genişliği. */
val AdaptiveGridMaxWidth: Dp = 1080.dp

/** Oyun ekranı iki sütun düzeninde giriş panelinin sabit genişliği. */
val AdaptivePanelWidth: Dp = 400.dp

/** Dialoglar tablette tam genişliğe gerilmez (Material önerisi: en fazla 560dp). */
fun Modifier.dialogMaxWidth(): Modifier = this.widthIn(max = 560.dp)
