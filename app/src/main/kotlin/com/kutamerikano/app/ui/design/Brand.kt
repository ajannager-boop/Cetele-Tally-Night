package com.kutamerikano.app.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.theme.BrandCream
import com.kutamerikano.app.ui.theme.BrandDeepGreen
import com.kutamerikano.app.ui.theme.BrandGold
import com.kutamerikano.app.ui.theme.BrandGreen
import com.kutamerikano.app.ui.theme.BrandMint
import com.kutamerikano.app.ui.theme.BrandNight
import com.kutamerikano.app.ui.theme.BrandTea
import com.kutamerikano.app.ui.theme.BrandTeaLight

/**
 * "Gece masası" arka planı: derin yeşil degrade, sağ üstte altın ışıma
 * ve sol altta silik çetele çentikleri. Ana ekranlarda düz zemin yerine kullanılır.
 */
@Composable
fun BrandBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  // Koyu/açık kararı yalnızca uygulamanın seçili temasının arka planına
  // bakar; sistem teması karışırsa açık uygulama koyu degrade alırdı.
  val dark = MaterialTheme.colorScheme.background == BrandNight
  val top = if (dark) Color(0xFF0A2E18) else Color(0xFFEAF3E2)
  val bottom = MaterialTheme.colorScheme.background
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(top, bottom, bottom)))
  ) {
    Canvas(Modifier.fillMaxSize()) {
      // altın ışıma (tabak sarısı)
      drawCircle(
        brush =
          Brush.radialGradient(
            listOf(BrandGold.copy(alpha = if (dark) 0.20f else 0.28f), Color.Transparent),
            center = Offset(size.width * 1.02f, size.height * 0.02f),
            radius = size.width * 0.85f,
          ),
        radius = size.width * 0.85f,
        center = Offset(size.width * 1.02f, size.height * 0.02f),
      )
      // yeşil ışıma sol alt
      drawCircle(
        brush =
          Brush.radialGradient(
            listOf(BrandGreen.copy(alpha = if (dark) 0.35f else 0.18f), Color.Transparent),
            center = Offset(size.width * -0.05f, size.height * 0.95f),
            radius = size.width * 0.9f,
          ),
        radius = size.width * 0.9f,
        center = Offset(size.width * -0.05f, size.height * 0.95f),
      )
      drawTallyMarks(
        origin = Offset(size.width * 0.06f, size.height * 0.88f),
        scale = size.width / 520f,
        color = BrandCream.copy(alpha = if (dark) 0.07f else 0.10f),
      )
    }
    CompositionLocalProvider(
      LocalContentColor provides MaterialTheme.colorScheme.onBackground
    ) {
      content()
    }
  }
}

/** Çetele çentikleri: dört dik çizgi + çapraz beşinci. */
fun DrawScope.drawTallyMarks(origin: Offset, scale: Float, color: Color, stroke: Float = 7f) {
  val w = stroke * scale
  for (i in 0..3) {
    val x = origin.x + i * 26f * scale
    drawLine(color, Offset(x, origin.y), Offset(x, origin.y + 64f * scale), w, StrokeCap.Round)
  }
  drawLine(
    color,
    Offset(origin.x - 14f * scale, origin.y + 52f * scale),
    Offset(origin.x + 92f * scale, origin.y + 12f * scale),
    w,
    StrokeCap.Round,
  )
}

/** Oyunlara özel vurgu renkleri (degrade rozetler için). */
fun gameAccent(game: GameType): Pair<Color, Color> =
  when (game) {
    GameType.KUT -> BrandGreen to Color(0xFF12A150)
    GameType.KING -> Color(0xFF8F6B14) to BrandGold
    GameType.OKEY_101 -> Color(0xFF0E5A6E) to Color(0xFF1B9AAA)
    GameType.OKEY_CLASSIC -> Color(0xFF14532D) to BrandMint
    GameType.BATAK -> Color(0xFF3B2E6E) to Color(0xFF7C6BD9)
    GameType.PISTI -> BrandTea to BrandTeaLight
    GameType.TAVLA -> Color(0xFF6E3B12) to Color(0xFFD98E4A)
    GameType.CUSTOM -> Color(0xFF5A2E6E) to Color(0xFFB06BD9)
  }

/** Degrade, yuvarlatılmış köşeli ikon rozeti. */
@Composable
fun GradientBadge(
  colors: Pair<Color, Color>,
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.32f))
        .background(Brush.linearGradient(listOf(colors.first, colors.second)))
        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(size * 0.32f)),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

/**
 * Metin/ikon olarak kullanılan altın vurgu rengi, temaya duyarlı:
 * koyu temada [BrandGold], açık temada okunaklı koyu altın
 * (secondary, #8F6B14). Açık zeminde parlak altın kontrastı yetersizdir.
 */
@Composable
fun brandGoldTextColor(): Color =
  if (MaterialTheme.colorScheme.background == BrandNight) BrandGold
  else MaterialTheme.colorScheme.secondary

/**
 * Her oyun için sıfırdan çizilmiş simge: iskambil, taç, okey taşı,
 * maça, yelpaze kartlar, tavla üçgenleri, ayar çubukları.
 */
@Composable
fun GameGlyph(game: GameType, modifier: Modifier = Modifier, tint: Color = BrandCream) {
  Canvas(modifier.size(34.dp)) {
    val s = size.minDimension / 48f
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val stroke = 3.4f * s
    when (game) {
      GameType.KUT -> {
        rotate(-14f, o(24f, 24f)) {
          drawRoundRect(
            tint.copy(alpha = 0.45f),
            topLeft = o(8f, 8f),
            size = Size(24f * s, 34f * s),
            cornerRadius = CornerRadius(4f * s),
            style = Stroke(stroke),
          )
        }
        rotate(10f, o(24f, 24f)) {
          drawRoundRect(
            tint,
            topLeft = o(17f, 7f),
            size = Size(24f * s, 34f * s),
            cornerRadius = CornerRadius(4f * s),
            style = Stroke(stroke),
          )
          drawTallyMarks(o(23f, 17f), 0.16f * s, BrandGold, stroke = 16f)
        }
      }
      GameType.KING -> {
        val crown =
          Path().apply {
            moveTo(7f * s, 36f * s)
            lineTo(5f * s, 16f * s)
            lineTo(16f * s, 26f * s)
            lineTo(24f * s, 11f * s)
            lineTo(32f * s, 26f * s)
            lineTo(43f * s, 16f * s)
            lineTo(41f * s, 36f * s)
            close()
          }
        drawPath(crown, tint, style = Stroke(stroke))
        drawLine(tint, o(9f, 42f), o(39f, 42f), stroke, StrokeCap.Round)
        listOf(5f, 24f, 43f).forEach { x -> drawCircle(BrandGold, 2.6f * s, o(x, 12f)) }
      }
      GameType.OKEY_101, GameType.OKEY_CLASSIC -> {
        drawRoundRect(
          tint,
          topLeft = o(13f, 5f),
          size = Size(22f * s, 38f * s),
          cornerRadius = CornerRadius(5f * s),
          style = Stroke(stroke),
        )
        drawCircle(BrandGold, 6.5f * s, o(24f, 17f), style = Stroke(stroke))
        drawCircle(tint, 2.2f * s, o(24f, 17f))
        if (game == GameType.OKEY_101) {
          listOf(18f, 24f, 30f).forEach { x -> drawCircle(tint, 1.9f * s, o(x, 34f)) }
        } else {
          drawLine(tint, o(19f, 34f), o(29f, 34f), stroke, StrokeCap.Round)
        }
      }
      GameType.BATAK -> {
        val spade =
          Path().apply {
            moveTo(24f * s, 5f * s)
            cubicTo(24f * s, 16f * s, 8f * s, 22f * s, 8f * s, 31f * s)
            cubicTo(8f * s, 38f * s, 15f * s, 41f * s, 20f * s, 38f * s)
            cubicTo(19f * s, 41f * s, 17f * s, 43f * s, 14f * s, 44f * s)
            lineTo(34f * s, 44f * s)
            cubicTo(31f * s, 43f * s, 29f * s, 41f * s, 28f * s, 38f * s)
            cubicTo(33f * s, 41f * s, 40f * s, 38f * s, 40f * s, 31f * s)
            cubicTo(40f * s, 22f * s, 24f * s, 16f * s, 24f * s, 5f * s)
            close()
          }
        drawPath(spade, tint)
        drawCircle(BrandGold, 2.4f * s, o(24f, 27f))
      }
      GameType.PISTI -> {
        listOf(-22f, 0f, 22f).forEachIndexed { i, angle ->
          rotate(angle, o(24f, 38f)) {
            drawRoundRect(
              if (i == 1) tint else tint.copy(alpha = 0.55f),
              topLeft = o(16f, 7f),
              size = Size(16f * s, 29f * s),
              cornerRadius = CornerRadius(3.5f * s),
              style = Stroke(stroke),
            )
          }
        }
        drawCircle(BrandGold, 3f * s, o(24f, 20f))
      }
      GameType.TAVLA -> {
        drawRoundRect(
          tint,
          topLeft = o(5f, 9f),
          size = Size(38f * s, 30f * s),
          cornerRadius = CornerRadius(4f * s),
          style = Stroke(stroke),
        )
        listOf(11f, 19f, 29f, 37f).forEachIndexed { i, x ->
          val tri =
            Path().apply {
              if (i % 2 == 0) {
                moveTo((x - 3.5f) * s, 11f * s); lineTo((x + 3.5f) * s, 11f * s); lineTo(x * s, 24f * s)
              } else {
                moveTo((x - 3.5f) * s, 37f * s); lineTo((x + 3.5f) * s, 37f * s); lineTo(x * s, 24f * s)
              }
              close()
            }
          drawPath(tri, if (i % 2 == 0) BrandGold else tint.copy(alpha = 0.7f))
        }
        drawCircle(tint, 2.4f * s, o(24f, 24f))
      }
      GameType.CUSTOM -> {
        listOf(14f, 24f, 34f).forEachIndexed { i, y ->
          drawLine(tint.copy(alpha = 0.55f), o(8f, y), o(40f, y), stroke, StrokeCap.Round)
          val knobX = listOf(30f, 16f, 26f)[i]
          drawCircle(BrandGold, 4.2f * s, o(knobX, y))
          drawCircle(BrandDeepGreen, 1.8f * s, o(knobX, y))
        }
      }
    }
  }
}

/**
 * Oyuncu avatarı: isim baş harfleri, oyuncuya özel degrade squircle üzerinde.
 * Baş harfler BrandCream; degrade uçlarının ikisi de krem metinle en az
 * 4.5:1 (WCAG AA, normal metin) kontrast verir — açık uçlar bu yüzden
 * marka renklerinin koyulaştırılmış tonlarıdır (birim testle doğrulanır).
 */
val avatarGradients =
  listOf(
    Color(0xFF0B4A24) to Color(0xFF0E7A3C),
    Color(0xFF6E520E) to Color(0xFF8A650F),
    BrandTea to Color(0xFFB44A1F),
    Color(0xFF0E5A6E) to Color(0xFF14707E),
    Color(0xFF3B2E6E) to Color(0xFF5F4FC4),
    Color(0xFF6E2E4A) to Color(0xFFB23A6E),
    Color(0xFF14532D) to Color(0xFF1E7A4C),
    Color(0xFF37474F) to Color(0xFF546E7A),
  )

@Composable
fun PlayerAvatar(initials: String, colorIndex: Int, modifier: Modifier = Modifier, size: Dp = 48.dp) {
  val colors = avatarGradients[colorIndex.mod(avatarGradients.size)]
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.34f))
        .background(Brush.linearGradient(listOf(colors.first, colors.second)))
        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(size * 0.34f)),
    contentAlignment = Alignment.Center,
  ) {
    androidx.compose.material3.Text(
      text = initials,
      color = BrandCream,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
    )
  }
}

/** Ortak marka kartı: yuvarlak köşe, yarı saydam yeşil zemin, ince çerçeve. */
@Composable
fun BrandCard(
  modifier: Modifier = Modifier,
  shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(26.dp),
  colors: androidx.compose.material3.CardColors =
    androidx.compose.material3.CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    ),
  border: androidx.compose.foundation.BorderStroke? =
    androidx.compose.foundation.BorderStroke(
      1.dp,
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    ),
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  androidx.compose.material3.Card(
    modifier = modifier,
    shape = shape,
    colors = colors,
    border = border,
    elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    content = content,
  )
}

@Composable
fun BrandCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(26.dp),
  colors: androidx.compose.material3.CardColors =
    androidx.compose.material3.CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    ),
  border: androidx.compose.foundation.BorderStroke? =
    androidx.compose.foundation.BorderStroke(
      1.dp,
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    ),
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  androidx.compose.material3.Card(
    onClick = onClick,
    modifier = modifier,
    shape = shape,
    colors = colors,
    border = border,
    elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    content = content,
  )
}

/**
 * Ortak yükleme göstergesi: veri henüz gelmeden "boş" durumu flaşı yerine
 * gösterilir. Ekranlar null başlangıç durumuyla bunu kullanır.
 */
@Composable
fun BrandLoading(modifier: Modifier = Modifier) {
  val description = stringResource(R.string.loading_content_description)
  Box(
    modifier = modifier.fillMaxSize().semantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      androidx.compose.material3.CircularProgressIndicator(color = BrandGold)
      androidx.compose.material3.Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
      )
    }
  }
}
