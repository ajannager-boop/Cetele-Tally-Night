package com.kutamerikano.app.ui.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.data.PlayerRepository
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayersUiState(
  val players: List<Player> = emptyList(),
  val query: String = "",
  val totalCount: Int = 0,
)

class PlayersViewModel(private val repository: PlayerRepository) : ViewModel() {
  private val query = MutableStateFlow("")

  val uiState: StateFlow<PlayersUiState> =
    combine(repository.players, query) { list, text ->
        val filtered =
          if (text.isBlank()) {
            list
          } else {
            val needle = text.trim().lowercase(Locale.forLanguageTag("tr"))
            list.filter { it.fullName.lowercase(Locale.forLanguageTag("tr")).contains(needle) }
          }
        PlayersUiState(players = filtered, query = text, totalCount = list.size)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayersUiState())

  fun onQueryChange(value: String) {
    query.value = value
  }

  suspend fun isDuplicate(firstName: String, lastName: String, excludeId: Long? = null): Boolean =
    repository.isDuplicate(firstName, lastName, excludeId)

  fun addPlayer(firstName: String, lastName: String) {
    viewModelScope.launch { repository.addPlayer(firstName, lastName) }
  }

  fun updatePlayer(player: Player, firstName: String, lastName: String) {
    viewModelScope.launch {
      repository.updatePlayer(player.copy(firstName = firstName, lastName = lastName))
    }
  }

  fun deletePlayer(player: Player) {
    viewModelScope.launch { repository.deletePlayer(player) }
  }
}
