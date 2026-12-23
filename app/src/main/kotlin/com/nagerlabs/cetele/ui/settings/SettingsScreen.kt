package com.nagerlabs.cetele.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.BackupManager
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.AppSettings
import com.nagerlabs.cetele.core.data.LanguageSetting
import com.nagerlabs.cetele.core.data.SettingsRepository
import com.nagerlabs.cetele.core.data.ThemeSetting
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
import com.nagerlabs.cetele.ui.design.adaptiveContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip

const val PRIVACY_POLICY_URL = "https://ajannager-boop.github.io/Cetele-Tally-Night/privacy.html"

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
  val settings: StateFlow<AppSettings> =
    repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

  fun setLanguage(language: LanguageSetting, onApplied: () -> Unit) {
    viewModelScope.launch {
      repository.setLanguage(language)
      onApplied()
    }
  }

  fun setTheme(theme: ThemeSetting) {
    viewModelScope.launch { repository.setTheme(theme) }
  }

  fun setSound(enabled: Boolean) {
    viewModelScope.launch { repository.setSound(enabled) }
  }

  fun setVibration(enabled: Boolean) {
    viewModelScope.launch { repository.setVibration(enabled) }
  }

  fun setKeepScreenOn(enabled: Boolean) {
    viewModelScope.launch { repository.setKeepScreenOn(enabled) }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  repository: SettingsRepository,
  backupRepository: GenericGameRepository,
  onBack: () -> Unit,
  onLanguageApplied: () -> Unit,
  onFeedbackClick: () -> Unit = {},
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = viewModel { SettingsViewModel(repository) },
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val backupExportDoneText = stringResource(R.string.backup_export_done)
  val backupImportDoneText = stringResource(R.string.backup_import_done)
  val backupErrorText = stringResource(R.string.backup_error)
  val backupTooLargeText = stringResource(R.string.backup_too_large)
  val scope = rememberCoroutineScope()
  var backupMessage by remember { mutableStateOf<String?>(null) }
  var pendingImportText by remember { mutableStateOf<String?>(null) }
  var pendingImportPreview by remember { mutableStateOf<BackupManager.BackupPreview?>(null) }
  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          // Dosya yazımı ana thread'de yapılmaz.
          val ok = runCatching {
            val json = backupRepository.exportBackupJson()
            withContext(Dispatchers.IO) {
              val out = context.contentResolver.openOutputStream(uri)
                ?: throw java.io.IOException("cannot open backup file")
              out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            true
          }.getOrDefault(false)
          backupMessage = if (ok) backupExportDoneText else backupErrorText
        }
      }
    }
  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          // Boyut sınırı okuma sırasında uygulanır; devasa dosya belleğe alınmaz.
          // null sonuç = sınır aşıldı, exception = okuma hatası.
          // Dosya okuma ana thread'de yapılmaz.
          val result = runCatching {
            withContext(Dispatchers.IO) {
            val input =
              context.contentResolver.openInputStream(uri)
                ?: throw java.io.IOException("cannot open backup file")
            input.use {
              val out = java.io.ByteArrayOutputStream()
              val chunk = ByteArray(8192)
              var total = 0
              var tooLarge = false
              while (!tooLarge) {
                val read = it.read(chunk)
                if (read < 0) break
                total += read
                if (total > com.nagerlabs.cetele.core.data.BackupManager.MAX_BACKUP_BYTES) {
                  tooLarge = true
                } else {
                  out.write(chunk, 0, read)
                }
              }
              if (tooLarge) null else out.toString(Charsets.UTF_8.name())
            }
            }
          }
          val text = result.getOrNull()
          val preview =
            text?.let {
              withContext(Dispatchers.Default) { backupRepository.previewBackupJson(it) }
            }
          when {
            result.isFailure -> backupMessage = backupErrorText
            text == null -> backupMessage = backupTooLargeText
            text.isBlank() -> backupMessage = backupErrorText
            preview == null -> backupMessage = backupErrorText
            else -> {
              pendingImportText = text
              pendingImportPreview = preview
            }
          }
        }
      }
    }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = {
      TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), 
        title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
          IconButton(onClick = onBack) {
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
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(R.string.settings_language))
            RadioRow(
              label = stringResource(R.string.settings_language_system),
              selected = settings.language == LanguageSetting.SYSTEM,
              onClick = { viewModel.setLanguage(LanguageSetting.SYSTEM, onLanguageApplied) },
            )
            RadioRow(
              label = stringResource(R.string.settings_language_tr),
              selected = settings.language == LanguageSetting.TURKISH,
              onClick = { viewModel.setLanguage(LanguageSetting.TURKISH, onLanguageApplied) },
            )
            RadioRow(
              label = stringResource(R.string.settings_language_en),
              selected = settings.language == LanguageSetting.ENGLISH,
              onClick = { viewModel.setLanguage(LanguageSetting.ENGLISH, onLanguageApplied) },
            )
          }
        }
      }

      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(R.string.settings_theme))
            RadioRow(
              label = stringResource(R.string.settings_theme_system),
              selected = settings.theme == ThemeSetting.SYSTEM,
              onClick = { viewModel.setTheme(ThemeSetting.SYSTEM) },
            )
            RadioRow(
              label = stringResource(R.string.settings_theme_light),
              selected = settings.theme == ThemeSetting.LIGHT,
              onClick = { viewModel.setTheme(ThemeSetting.LIGHT) },
            )
            RadioRow(
              label = stringResource(R.string.settings_theme_dark),
              selected = settings.theme == ThemeSetting.DARK,
              onClick = { viewModel.setTheme(ThemeSetting.DARK) },
            )
          }
        }
      }

      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleRow(
              title = stringResource(R.string.settings_sound),
              subtitle = stringResource(R.string.settings_sound_sub),
              checked = settings.sound,
              onCheckedChange = viewModel::setSound,
            )
            ToggleRow(
              title = stringResource(R.string.settings_vibration),
              subtitle = stringResource(R.string.settings_vibration_sub),
              checked = settings.vibration,
              onCheckedChange = viewModel::setVibration,
            )
            ToggleRow(
              title = stringResource(R.string.settings_keep_screen),
              subtitle = stringResource(R.string.settings_keep_screen_sub),
              checked = settings.keepScreenOn,
              onCheckedChange = viewModel::setKeepScreenOn,
            )
          }
        }
      }

      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.backup_title))
            Text(
              stringResource(R.string.backup_sub),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = { exportLauncher.launch("cetele-yedek.json") },
                modifier = Modifier.weight(1f),
              ) {
                Text(stringResource(R.string.backup_export))
              }
              OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier.weight(1f),
              ) {
                Text(stringResource(R.string.backup_import))
              }
            }
            backupMessage?.let { message ->
              Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      item {
        BrandCard(
          onClick = onFeedbackClick,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Icon(
              Icons.Rounded.Feedback,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                stringResource(R.string.settings_feedback),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                stringResource(R.string.settings_feedback_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        BrandCard(
          onClick = {
            // Tarayıcı yoksa/başlatılamazsa uygulama çökmesin.
            runCatching {
              context.startActivity(
                android.content.Intent(
                  android.content.Intent.ACTION_VIEW,
                  android.net.Uri.parse(PRIVACY_POLICY_URL),
                )
              )
            }
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Icon(
              Icons.Rounded.PrivacyTip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                stringResource(R.string.settings_privacy),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                stringResource(R.string.settings_privacy_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Icon(
              Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                stringResource(R.string.settings_about),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                stringResource(R.string.settings_version, com.nagerlabs.cetele.BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
    if (pendingImportText != null) {
      AlertDialog(
        modifier = Modifier.dialogMaxWidth(),
        onDismissRequest = {
          pendingImportText = null
          pendingImportPreview = null
        },
        title = { Text(stringResource(R.string.backup_import)) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pendingImportPreview?.let { preview ->
              Text(
                stringResource(
                  R.string.backup_import_summary,
                  preview.playerCount,
                  preview.gameCount,
                  preview.activeGameCount,
                  preview.roundCount,
                )
              )
            }
            Text(stringResource(R.string.backup_import_confirm))
          }
        },
        confirmButton = {
          TextButton(
            onClick = {
              val text = pendingImportText ?: return@TextButton
              pendingImportText = null
              pendingImportPreview = null
              scope.launch {
                val ok = backupRepository.importBackupJson(text)
                backupMessage = if (ok) backupImportDoneText else backupErrorText
              }
            }
          ) {
            Text(stringResource(R.string.common_ok))
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              pendingImportText = null
              pendingImportPreview = null
            }
          ) { Text(stringResource(R.string.common_cancel)) }
        },
      )
    }
  }
}

@Composable
private fun SectionTitle(text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.padding(bottom = 6.dp),
  ) {
    Box(
      modifier =
        Modifier.size(width = 4.dp, height = 20.dp)
          .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
          .background(com.nagerlabs.cetele.ui.theme.BrandGold)
    )
    Text(
      text = text,
      style = MaterialTheme.typography.titleLarge,
    )
  }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RadioButton(selected = selected, onClick = onClick)
    Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
