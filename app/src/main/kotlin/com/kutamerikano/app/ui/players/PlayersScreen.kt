package com.kutamerikano.app.ui.players

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.ui.design.EmptyState
import com.kutamerikano.app.ui.design.dialogMaxWidth
import com.kutamerikano.app.ui.design.AdaptiveGridMaxWidth
import com.kutamerikano.app.ui.design.adaptiveContent
import com.kutamerikano.app.ui.design.rememberAdaptiveWindow
import kotlinx.coroutines.launch

private val avatarColors =
  listOf(
    Color(0xFF2E7D32),
    Color(0xFF1565C0),
    Color(0xFF6A1B9A),
    Color(0xFFEF6C00),
    Color(0xFFAD1457),
    Color(0xFF00838F),
    Color(0xFF5D4037),
    Color(0xFF37474F),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersScreen(
  repository: PlayerRepository,
  onBack: () -> Unit,
  onPlayerClick: (Long) -> Unit = {},
  modifier: Modifier = Modifier,
  viewModel: PlayersViewModel = viewModel { PlayersViewModel(repository) },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val window = rememberAdaptiveWindow()
  var showAdd by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<Player?>(null) }
  var deleting by remember { mutableStateOf<Player?>(null) }

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = {
      TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), 
        title = { Text(stringResource(R.string.players_title)) },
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
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAdd = true },
        containerColor = com.kutamerikano.app.ui.theme.BrandGold,
        contentColor = Color(0xFF2E1F00),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.players_add))
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(AdaptiveGridMaxWidth).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = uiState.query,
        onValueChange = viewModel::onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.players_search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.query.isNotEmpty()) {
            IconButton(onClick = { viewModel.onQueryChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_cancel))
            }
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      )

      when {
        uiState.totalCount == 0 ->
          EmptyState(
            icon = Icons.Rounded.Person,
            title = stringResource(R.string.players_empty_title),
            subtitle = stringResource(R.string.players_empty_sub),
            modifier = Modifier.fillMaxSize(),
          )
        uiState.players.isEmpty() ->
          EmptyState(
            icon = Icons.Rounded.Search,
            title = stringResource(R.string.players_no_result_title),
            subtitle = stringResource(R.string.players_no_result_sub),
            modifier = Modifier.fillMaxSize(),
          )
        else ->
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
          ) {
            items(
              uiState.players.chunked(if (window.isWide) 2 else 1),
              key = { it.first().id },
            ) { rowPlayers ->
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowPlayers.forEach { player ->
                  androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                    PlayerRow(
                      player = player,
                      onEdit = { editing = player },
                      onDelete = { deleting = player },
                      onClick = { onPlayerClick(player.id) },
                    )
                  }
                }
                if (rowPlayers.size == 1 && window.isWide) {
                  androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
      }
    }
  }

  if (showAdd) {
    PlayerFormDialog(
      title = stringResource(R.string.players_add),
      initialFirstName = "",
      initialLastName = "",
      isDuplicate = { first, last -> viewModel.isDuplicate(first, last) },
      onDismiss = { showAdd = false },
      onSubmit = { first, last ->
        viewModel.addPlayer(first, last)
        showAdd = false
      },
    )
  }

  editing?.let { player ->
    PlayerFormDialog(
      title = stringResource(R.string.players_edit_title),
      initialFirstName = player.firstName,
      initialLastName = player.lastName,
      isDuplicate = { first, last -> viewModel.isDuplicate(first, last, excludeId = player.id) },
      onDismiss = { editing = null },
      onSubmit = { first, last ->
        viewModel.updatePlayer(player, first, last)
        editing = null
      },
    )
  }

  deleting?.let { player ->
    AlertDialog(
      modifier = Modifier.dialogMaxWidth(),
      onDismissRequest = { deleting = null },
      title = { Text(stringResource(R.string.player_delete_title, player.fullName)) },
      text = { Text(stringResource(R.string.player_delete_confirm)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deletePlayer(player)
            deleting = null
          },
        ) {
          Text(stringResource(R.string.player_remove_action))
        }
      },
      dismissButton = {
        TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.common_cancel)) }
      },
    )
  }
}

@Composable
private fun PlayerRow(
  player: Player,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onClick: () -> Unit = {},
) {
  com.kutamerikano.app.ui.design.BrandCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    com.kutamerikano.app.ui.design.PlayerAvatar(
      initials = player.initials,
      colorIndex = player.colorIndex,
      size = 52.dp,
    )
    Text(
      text = player.fullName,
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.Medium,
    )
    IconButton(onClick = onEdit) {
      Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.common_edit))
    }
    IconButton(onClick = onDelete) {
      Icon(
        Icons.Rounded.Delete,
        contentDescription = stringResource(R.string.player_remove_action),
        tint = MaterialTheme.colorScheme.error,
      )
    }
  }
  }
}

@Composable
private fun PlayerFormDialog(
  title: String,
  initialFirstName: String,
  initialLastName: String,
  isDuplicate: suspend (String, String) -> Boolean,
  onDismiss: () -> Unit,
  onSubmit: (String, String) -> Unit,
) {
  var firstName by remember { mutableStateOf(initialFirstName) }
  var lastName by remember { mutableStateOf(initialLastName) }
  var errorRes by remember { mutableStateOf<Int?>(null) }
  var submitting by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  AlertDialog(
    modifier = Modifier.dialogMaxWidth(),
    onDismissRequest = onDismiss,
    title = { Text(title) },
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
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onDismiss() }),
          modifier = Modifier.fillMaxWidth(),
        )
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
                if (isDuplicate(first, last)) {
                  errorRes = R.string.player_duplicate
                } else {
                  onSubmit(first, last)
                }
              } finally {
                submitting = false
              }
            }
          }
        }
      ) {
        Text(stringResource(R.string.common_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
    },
  )
}
