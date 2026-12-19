package com.nagerlabs.cetele.ui.splash

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import com.nagerlabs.cetele.R
import kotlinx.coroutines.delay

/** Full length of the bundled loading animation (37 frames). */
private const val LOADING_ANIMATION_MS = 3_000L

private val LoadingBackground = Color(0xFF096526)

/**
 * Branded loading screen shown once on cold start. Plays the bundled
 * "Çaylar demleniyor…" animation once, then calls [onFinished].
 * Tapping anywhere skips it.
 */
@Composable
fun LoadingScreen(onFinished: () -> Unit) {
  val description = stringResource(R.string.loading_content_description)

  LaunchedEffect(Unit) {
    delay(LOADING_ANIMATION_MS)
    onFinished()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(LoadingBackground)
        .clickable { onFinished() }
        .semantics { contentDescription = description },
  ) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { context ->
        ImageView(context).apply {
          scaleType = ImageView.ScaleType.CENTER_CROP
          contentDescription = description
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.resources, R.raw.cetele_loading)
            val drawable = ImageDecoder.decodeDrawable(source)
            setImageDrawable(drawable)
            (drawable as? AnimatedImageDrawable)?.start()
          } else {
            // Pre-API 28 has no AnimatedImageDrawable; show the first frame.
            val bitmap =
              BitmapFactory.decodeResource(context.resources, R.raw.cetele_loading)
            setImageBitmap(bitmap)
          }
        }
      },
    )
  }
}
