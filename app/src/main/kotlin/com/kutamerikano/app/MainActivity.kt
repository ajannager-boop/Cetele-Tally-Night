package com.kutamerikano.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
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
import com.kutamerikano.app.core.data.AppDatabase
import com.kutamerikano.app.core.data.AppSettings
import com.kutamerikano.app.core.data.CustomGameRepository
import com.kutamerikano.app.core.data.CustomSeriesRepository
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.KutGameRepository
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.data.SettingsRepository
import com.kutamerikano.app.core.data.ThemeSetting
import com.kutamerikano.app.ui.design.BrandBackground
import com.kutamerikano.app.ui.design.FeedbackSettings
import com.kutamerikano.app.ui.design.LocalFeedbackSettings
import com.kutamerikano.app.ui.splash.LoadingScreen
import com.kutamerikano.app.ui.theme.KutAppTheme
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

  private object LanguageSettingCodes {
    const val TURKISH = "tr"
    const val ENGLISH = "en"
  }
}
