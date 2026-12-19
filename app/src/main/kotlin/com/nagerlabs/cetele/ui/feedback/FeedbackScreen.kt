package com.nagerlabs.cetele.ui.feedback

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.ui.genericgame.OptionChips
import com.nagerlabs.cetele.ui.kut.KutTopBar
import kotlinx.coroutines.launch
import java.util.Locale
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.adaptiveContent

/** Alıcı adresi arayüzde hiç gösterilmez; yalnızca e-posta yedeği niyetinin içinde kullanılır. */
private const val FEEDBACK_RECIPIENT = "ajannager@gmail.com"

@Composable
fun FeedbackScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var category by rememberSaveable { mutableStateOf("suggestion") }
  var name by rememberSaveable { mutableStateOf("") }
  var message by rememberSaveable { mutableStateOf("") }
  var messageError by rememberSaveable { mutableStateOf(false) }
  var sending by remember { mutableStateOf(false) }
  var sent by rememberSaveable { mutableStateOf(false) }
  var showError by rememberSaveable { mutableStateOf(false) }
  val appName = stringResource(R.string.app_name)
  val noMailAppText = stringResource(R.string.feedback_no_mail_app)
  val categoryLabels =
    mapOf(
      "suggestion" to stringResource(R.string.feedback_category_suggestion),
      "complaint" to stringResource(R.string.feedback_category_complaint),
      "other" to stringResource(R.string.feedback_category_other),
    )

  fun deviceInfo(): String {
    val versionName =
      runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull() ?: ""
    return "$appName $versionName · Android ${Build.VERSION.RELEASE} · ${Build.MODEL} · " +
      Locale.getDefault().toLanguageTag()
  }

  fun sendViaEmail() {
    val categoryLabel = categoryLabels[category] ?: category
    val body =
      buildString {
        name.trim().takeIf { it.isNotEmpty() }?.let { appendLine(it); appendLine() }
        appendLine(message.trim())
        appendLine()
        appendLine("---")
        appendLine(deviceInfo())
      }
    val intent =
      Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.fromParts("mailto", FEEDBACK_RECIPIENT, null)
        putExtra(Intent.EXTRA_SUBJECT, "[$appName] $categoryLabel")
        putExtra(Intent.EXTRA_TEXT, body)
      }
    try {
      context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
      Toast.makeText(context, noMailAppText, Toast.LENGTH_LONG).show()
    }
  }

  fun sendInApp() {
    val categoryLabel = categoryLabels[category] ?: category
    sending = true
    showError = false
    scope.launch {
      val result =
        FeedbackSender.send(
          category = categoryLabel,
          name = name.trim(),
          message = message.trim(),
          deviceInfo = deviceInfo(),
          subject = "[$appName] $categoryLabel",
        )
      sending = false
      when (result) {
        FeedbackSender.Result.Sent -> sent = true
        FeedbackSender.Result.NotConfigured -> sendViaEmail()
        FeedbackSender.Result.Failed -> showError = true
      }
    }
  }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.feedback_title), onBack = onBack) },
  ) { innerPadding ->
    if (sent) {
      Column(
        modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp),
        )
        Text(
          stringResource(R.string.feedback_sent_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          stringResource(R.string.feedback_sent_sub),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
          Text(stringResource(R.string.common_ok))
        }
      }
      return@Scaffold
    }
    Column(
      modifier =
        Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent().padding(16.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        stringResource(R.string.feedback_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        stringResource(R.string.feedback_privacy_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OptionChips(
        title = stringResource(R.string.feedback_category_suggestion),
        options = categoryLabels.entries.map { it.key to it.value },
        selectedKey = category,
        onSelect = { category = it },
      )
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.feedback_name_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = message,
        onValueChange = {
          message = it
          messageError = false
        },
        label = { Text(stringResource(R.string.feedback_message_hint)) },
        isError = messageError,
        supportingText = {
          if (messageError) {
            Text(
              stringResource(R.string.feedback_message_required),
              color = MaterialTheme.colorScheme.error,
            )
          }
        },
        minLines = 5,
        modifier = Modifier.fillMaxWidth(),
      )
      if (showError) {
        BrandCard(
          modifier = Modifier.fillMaxWidth(),
          colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
          ),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              stringResource(R.string.feedback_error),
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { sendInApp() }, enabled = !sending) {
                Text(stringResource(R.string.feedback_retry))
              }
              OutlinedButton(onClick = { sendViaEmail() }) {
                Text(stringResource(R.string.feedback_send_via_email))
              }
            }
          }
        }
      }
      Button(
        onClick = {
          if (message.isBlank()) {
            messageError = true
          } else {
            sendInApp()
          }
        },
        enabled = !sending,
        modifier = Modifier.fillMaxWidth(),
      ) {
        if (sending) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Text(stringResource(R.string.feedback_sending), modifier = Modifier.padding(start = 8.dp))
        } else {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
          Text(stringResource(R.string.feedback_send), modifier = Modifier.padding(start = 8.dp))
        }
      }
    }
  }
}
