package com.nagerlabs.cetele.ui.design

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Ayarlardaki ses/titreşim tercihleri. MainActivity, AppSettings'i bu
 * CompositionLocal ile tüm ekranlara ulaştırır; ekranlar yalnızca
 * [rememberGameFeedback] çağırır.
 */
data class FeedbackSettings(
  val sound: Boolean = true,
  val vibration: Boolean = true,
)

val LocalFeedbackSettings = staticCompositionLocalOf { FeedbackSettings() }

enum class GameFeedbackKind {
  /** El/skor kaydedildi. */
  SAVE,

  /** Ceza eklendi. */
  PENALTY,

  /** Oyun bitti. */
  FINISH,
}

/**
 * Skor kaydı, ceza ve oyun bitişinde kısa ses + haptic geri bildirimi.
 * İki kanal da ilgili ayara saygılıdır; ikisi de kapalıysa hiçbir şey yapmaz.
 */
class GameFeedback internal constructor(
  private val settings: FeedbackSettings,
  private val haptic: HapticFeedback,
) {
  private var toneGenerator: ToneGenerator? = null

  fun play(kind: GameFeedbackKind) {
    if (settings.vibration) {
      haptic.performHapticFeedback(
        when (kind) {
          GameFeedbackKind.SAVE -> HapticFeedbackType.TextHandleMove
          GameFeedbackKind.PENALTY -> HapticFeedbackType.LongPress
          GameFeedbackKind.FINISH -> HapticFeedbackType.LongPress
        }
      )
    }
    if (settings.sound) {
      val generator =
        toneGenerator
          ?: runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME) }
            .getOrNull()
            ?.also { toneGenerator = it }
      val (tone, durationMs) =
        when (kind) {
          GameFeedbackKind.SAVE -> ToneGenerator.TONE_PROP_ACK to 120
          GameFeedbackKind.PENALTY -> ToneGenerator.TONE_PROP_NACK to 150
          GameFeedbackKind.FINISH -> ToneGenerator.TONE_PROP_BEEP2 to 350
        }
      runCatching { generator?.startTone(tone, durationMs) }
    }
  }

  internal fun release() {
    runCatching { toneGenerator?.release() }
    toneGenerator = null
  }

  private companion object {
    const val TONE_VOLUME = 55
  }
}

@Composable
fun rememberGameFeedback(): GameFeedback {
  val settings = LocalFeedbackSettings.current
  val haptic = LocalHapticFeedback.current
  val feedback = remember(settings, haptic) { GameFeedback(settings, haptic) }
  DisposableEffect(feedback) { onDispose { feedback.release() } }
  return feedback
}
