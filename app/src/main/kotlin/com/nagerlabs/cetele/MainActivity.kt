package com.nagerlabs.cetele

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.core.data.AppDatabase
import com.nagerlabs.cetele.core.data.AppSettings
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.data.CustomSeriesRepository
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.KutGameRepository
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.data.SettingsRepository
import com.nagerlabs.cetele.core.data.ThemeSetting
import com.nagerlabs.cetele.ui.design.BrandBackground
import com.nagerlabs.cetele.ui.design.FeedbackSettings
import com.nagerlabs.cetele.ui.design.LocalFeedbackSettings
import com.nagerlabs.cetele.ui.splash.LoadingScreen
import com.nagerlabs.cetele.ui.theme.KutAppTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

  override fun attachBaseContext(newBase: Context) {
    val languageCode = SettingsRepository.savedLanguageCode(newBase)
    val context =
      if (languageCode == LanguageSettingCodes.TURKISH || languageCode == LanguageSettingCodes.ENGLISH) {
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(Locale.forLanguageTag(languageCode))
        newBase.createConfigurationContext(config)
      } else {
        newBase
      }
    super.attachBaseContext(context)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val settingsRepository = SettingsRepository(this)
    val database = AppDatabase.getInstance(this)
    val playerRepository = PlayerRepository(database.playerDao())
    val kutGameRepository = KutGameRepository(database)
    val customSeriesRepository = CustomSeriesRepository(database)
    val genericGameRepository = GenericGameRepository(database)
    val customGameRepository = CustomGameRepository(database)

    setContent {
      val settings by settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
      )
      val darkTheme =
        when (settings.theme) {
          ThemeSetting.SYSTEM -> isSystemInDarkTheme()
          ThemeSetting.LIGHT -> false
          ThemeSetting.DARK -> true
        }

      DisposableEffect(settings.keepScreenOn) {
        if (settings.keepScreenOn) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
      }

      KutAppTheme(darkTheme = darkTheme) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          var showLoading by rememberSaveable { mutableStateOf(true) }
          if (showLoading) {
            LoadingScreen(onFinished = { showLoading = false })
          } else {
            CompositionLocalProvider(
              LocalFeedbackSettings provides
                FeedbackSettings(sound = settings.sound, vibration = settings.vibration)
            ) {
              BrandBackground {
                // Edge-to-edge: keep bottom bars/FABs/snackbars above the
                // system navigation bar on every screen.
                Box(
                  modifier =
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                MainNavigation(
                  playerRepository = playerRepository,
                  kutGameRepository = kutGameRepository,
                  customSeriesRepository = customSeriesRepository,
                  settingsRepository = settingsRepository,
                  genericGameRepository = genericGameRepository,
                  customGameRepository = customGameRepository,
                  onLanguageApplied = { recreate() },
                )
                }
              }
            }
          }
        }
      }
    }
  }

  private object LanguageSettingCodes {
    const val TURKISH = "tr"
    const val ENGLISH = "en"
  }
}
