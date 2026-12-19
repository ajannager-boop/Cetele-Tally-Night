package com.nagerlabs.cetele.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class LanguageSetting(val code: String) {
  SYSTEM("system"),
  TURKISH("tr"),
  ENGLISH("en"),
  ;

  companion object {
    fun fromCode(code: String?): LanguageSetting = entries.firstOrNull { it.code == code } ?: SYSTEM
  }
}

enum class ThemeSetting(val code: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark"),
  ;

  companion object {
    fun fromCode(code: String?): ThemeSetting = entries.firstOrNull { it.code == code } ?: DARK
  }
}

data class AppSettings(
  val language: LanguageSetting = LanguageSetting.SYSTEM,
  val theme: ThemeSetting = ThemeSetting.DARK,
  val sound: Boolean = true,
  val vibration: Boolean = true,
  val keepScreenOn: Boolean = false,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
  private val sharedPrefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

  // Bozuk preferences dosyası uygulamayı çökertmesin: varsayılanlara düş.
  val preferences: Flow<Preferences> =
    context.dataStore.data.catch { e ->
      if (e is IOException) emit(emptyPreferences()) else throw e
    }

  val settings: Flow<AppSettings> =
    preferences.map { prefs ->
      AppSettings(
        language = LanguageSetting.fromCode(prefs[KEY_LANGUAGE]),
        theme = ThemeSetting.fromCode(prefs[KEY_THEME]),
        sound = prefs[KEY_SOUND] ?: true,
        vibration = prefs[KEY_VIBRATION] ?: true,
        keepScreenOn = prefs[KEY_KEEP_SCREEN_ON] ?: false,
      )
    }

  suspend fun setLanguage(language: LanguageSetting) {
    sharedPrefs.edit().putString("language", language.code).commit()
    context.dataStore.edit { it[KEY_LANGUAGE] = language.code }
  }

  suspend fun setTheme(theme: ThemeSetting) {
    context.dataStore.edit { it[KEY_THEME] = theme.code }
  }

  suspend fun setSound(enabled: Boolean) {
    context.dataStore.edit { it[KEY_SOUND] = enabled }
  }

  suspend fun setVibration(enabled: Boolean) {
    context.dataStore.edit { it[KEY_VIBRATION] = enabled }
  }

  suspend fun setKeepScreenOn(enabled: Boolean) {
    context.dataStore.edit { it[KEY_KEEP_SCREEN_ON] = enabled }
  }

  companion object {
    private val KEY_LANGUAGE = stringPreferencesKey("language")
    private val KEY_THEME = stringPreferencesKey("theme")
    private val KEY_SOUND = booleanPreferencesKey("sound")
    private val KEY_VIBRATION = booleanPreferencesKey("vibration")
    private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")

    fun savedLanguageCode(context: Context): String =
      context.getSharedPreferences("settings", Context.MODE_PRIVATE).getString("language", "system")
        ?: "system"
  }
}
