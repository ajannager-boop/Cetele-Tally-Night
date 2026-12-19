package com.nagerlabs.cetele.ui

import androidx.compose.ui.graphics.Color
import com.nagerlabs.cetele.games.kut.KutMode
import com.nagerlabs.cetele.ui.design.avatarGradients
import com.nagerlabs.cetele.ui.kut.KutSetupUiState
import com.nagerlabs.cetele.ui.kut.rematchSetupState
import com.nagerlabs.cetele.ui.theme.BrandCream
import com.nagerlabs.cetele.util.shareWinnerLine
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kod denetimi orta bulgularının regresyon testleri. */
class AuditMediumFixesTest {

  @Test
  fun rematch_preservesSeriesModeAndSettings() {
    val current = KutSetupUiState(seriesId = 1, mode = KutMode.SELECTABLE)
    val rematch =
      rematchSetupState(
        current = current,
        seatOrderPlayerIds = listOf(3L, 1L, 2L),
        seriesId = 5,
        customSeriesId = 42L,
        mode = KutMode.SEQUENTIAL,
        islerPenaltyPoints = 75,
        speakerBonusEnabled = true,
        speakerBonusPoints = 30,
      )
    // Seri/mod sıfırlanmaz; biten oyunun ayarları taşınır.
    assertEquals(5, rematch.seriesId)
    assertEquals(42L, rematch.selectedCustomSeriesId)
    assertEquals(KutMode.SEQUENTIAL, rematch.mode)
    assertEquals(75, rematch.islerPenaltyPoints)
    assertTrue(rematch.speakerBonusEnabled)
    assertEquals(30, rematch.speakerBonusPoints)
    assertEquals(listOf(3L, 1L, 2L), rematch.selectedIds)
    assertEquals(listOf(3L, 1L, 2L), rematch.seatOrder)
    assertEquals(3L, rematch.firstSpeakerPlayerId)
  }

  @Test
  fun shareWinnerLine_emptyWinnersShowsTie() {
    assertEquals("Beraberlik", shareWinnerLine("", "Kazanan: %1\$s", "Beraberlik"))
    assertEquals("Beraberlik", shareWinnerLine("  ", "Kazanan: %1\$s", "Beraberlik"))
    assertEquals("Kazanan: Ahmet", shareWinnerLine("Ahmet", "Kazanan: %1\$s", "Beraberlik"))
    assertEquals(
      "Kazanan: Ahmet, Mehmet",
      shareWinnerLine("Ahmet, Mehmet", "Kazanan: %1\$s", "Beraberlik"),
    )
  }

  @Test
  fun avatarGradients_creamInitialsMeetAaContrast() {
    // Degradenin her noktası iki uç arasında olduğundan uçlar en kötü durumdur.
    avatarGradients.forEachIndexed { index, (start, end) ->
      listOf(start, end).forEach { color ->
        val ratio = contrastRatio(BrandCream, color)
        assertTrue(
          "avatar $index kontrastı $ratio < 4.5 (renk=$color)",
          ratio >= 4.5,
        )
      }
    }
  }

  private fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
  }

  private fun relativeLuminance(color: Color): Double {
    fun channel(value: Float): Double {
      val v = value.toDouble()
      return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) +
      0.7152 * channel(color.green) +
      0.0722 * channel(color.blue)
  }
}
