package com.nagerlabs.cetele.ui.kut

import com.nagerlabs.cetele.ui.design.adaptiveContent
import com.nagerlabs.cetele.ui.design.dialogMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.games.kut.KutEngine
import kotlinx.coroutines.launch

@Composable
fun KutPlayersSelectScreen(
  viewModel: KutSetupViewModel,
  onBack: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showAdd by remember { mutableStateOf(false) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_select_players_title), onBack = onBack) },
    bottomBar = {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.selectedIds.size >= 2 && !KutEngine.isUsualPlayerCount(state.selectedIds.size)) {
          Text(
            stringResource(R.string.kut_player_count_warning, state.selectedIds.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
        Text(
          stringResource(R.string.kut_min_players, state.selectedIds.size),
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (state.selectedIds.size >= 2) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.error,
        )
        Button(
          onClick = onContinue,
          enabled = state.selectedIds.size >= 2,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(stringResource(R.string.kut_continue))
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(state.players, key = { it.id }) { player ->
        val checked = player.id in state.selectedIds
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                if (checked) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
              )
              .clickable { viewModel.togglePlayer(player.id, !checked) }
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KutAvatar(player)
          Text(
            player.fullName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
          Checkbox(checked = checked, onCheckedChange = { viewModel.togglePlayer(player.id, it) })
        }
      }
      item {
        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Text(stringResource(R.string.players_add), modifier = Modifier.padding(start = 8.dp))
        }
      }
    }
  }

  if (showAdd) {
    KutAddPlayerDialog(
      viewModel = viewModel,
      onDismiss = { showAdd = false },
    )
  }
}

@Composable
private fun KutAddPlayerDialog(viewModel: KutSetupViewModel, onDismiss: () -> Unit) {
  var firstName by remember { mutableStateOf("") }
  var lastName by remember { mutableStateOf("") }
  var errorRes by remember { mutableStateOf<Int?>(null) }
  var submitting by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  AlertDialog(
    modifier = Modifier.dialogMaxWidth(),
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.players_add)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = firstName,
          onValueChange = {
            firstName = it
            errorRes = null
          },
          label = { Text(stringResource(R.string.field_first_name)) },
          singleLine = true,
          isError = errorRes != null,
          supportingText = {
            errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lastName,
          onValueChange = { lastName = it },
          label = { Text(stringResource(R.string.field_last_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier =
              Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            stringResource(R.string.players_empty_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        enabled = !submitting,
        onClick = {
          if (submitting) return@Button
          val first = firstName.trim()
          val last = lastName.trim()
          if (first.isEmpty()) {
            errorRes = R.string.player_name_required
          } else {
            submitting = true
            scope.launch {
              try {
                if (viewModel.isDuplicate(first, last)) {
                  errorRes = R.string.player_duplicate
                } else {
                  viewModel.addPlayerAndSelect(first, last)
                  onDismiss()
                }
              } finally {
                submitting = false
              }
            }
          }
        }
      ) {
        Text(stringResource(R.string.common_add))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
    },
  )
}
