package com.nagerlabs.cetele.ui.kut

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nagerlabs.cetele.R
import com.nagerlabs.cetele.games.kut.KutTask
import com.nagerlabs.cetele.ui.design.BrandCard
import com.nagerlabs.cetele.ui.design.adaptiveContent

@Composable
fun KutCustomSeriesCreateScreen(
  viewModel: KutSetupViewModel,
  onBack: () -> Unit,
  onSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var name by rememberSaveable { mutableStateOf("") }
  // Seçili görevler virgülle birleştirilip saklanır (rotation'da kaybolmaz).
  var selectedKeysJoined by rememberSaveable { mutableStateOf("") }
  val selectedKeys: List<String> =
    if (selectedKeysJoined.isEmpty()) emptyList() else selectedKeysJoined.split(",")
  fun setSelectedKeys(keys: List<String>) {
    selectedKeysJoined = keys.joinToString(",")
  }
  var saving by remember { mutableStateOf(false) }
  val canSave = !saving && name.trim().isNotEmpty() && selectedKeys.isNotEmpty()

  Scaffold(containerColor = Color.Transparent, 
    modifier = modifier,
    topBar = { KutTopBar(title = stringResource(R.string.kut_custom_create_title), onBack = onBack) },
    bottomBar = {
      Button(
        onClick = {
          if (saving) return@Button
          saving = true
          viewModel.createCustomSeries(name.trim(), selectedKeys) { onSaved() }
        },
        enabled = canSave,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
      ) {
        Text(stringResource(R.string.common_save))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxHeight().padding(innerPadding).adaptiveContent(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.kut_custom_name_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        Text(
          stringResource(R.string.kut_custom_tasks_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            stringResource(R.string.kut_custom_selected_tasks),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            stringResource(R.string.kut_custom_selected_count, selectedKeys.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (selectedKeys.isEmpty()) {
        item {
          Text(
            stringResource(R.string.kut_custom_no_tasks),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        itemsIndexed(selectedKeys, key = { index, key -> "${index}_$key" }) { index, key ->
          val task = KutTask.byKey(key) ?: return@itemsIndexed
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(32.dp).clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surface),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                (index + 1).toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            Text(
              stringResource(task.titleRes),
              modifier = Modifier.weight(1f),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
            )
            IconButton(onClick = { setSelectedKeys(selectedKeys - key) }) {
              Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.common_delete),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }

      item {
        Text(
          stringResource(R.string.kut_available_tasks),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(top = 16.dp),
        )
      }
      items(KutTask.regularTasks, key = { it.key }) { task ->
        val alreadySelected = task.key in selectedKeys
        BrandCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable(enabled = !alreadySelected) {
                  setSelectedKeys(selectedKeys + task.key)
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              stringResource(task.titleRes),
              modifier = Modifier.weight(1f),
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color =
                if (alreadySelected) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            Icon(
              if (alreadySelected) Icons.Rounded.Check else Icons.Rounded.Add,
              contentDescription = null,
              tint =
                if (alreadySelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
