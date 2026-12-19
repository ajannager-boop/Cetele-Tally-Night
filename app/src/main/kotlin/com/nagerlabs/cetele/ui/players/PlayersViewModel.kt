package com.nagerlabs.cetele.ui.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import java.util.Locale
import com.nagerlabs.cetele.ui.DoubleTapGuard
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

  /** Ekle/güncelle/sil çift dokunmada iki kez çalışmasın. */
  private val writeGuard = DoubleTapGuard()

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
    if (!writeGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.addPlayer(firstName, lastName)
      } finally {
        writeGuard.release()
      }
    }
  }

  fun updatePlayer(player: Player, firstName: String, lastName: String) {
    if (!writeGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.updatePlayer(player.copy(firstName = firstName, lastName = lastName))
      } finally {
        writeGuard.release()
      }
    }
  }

  fun deletePlayer(player: Player) {
    if (!writeGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.deletePlayer(player)
      } finally {
        writeGuard.release()
      }
    }
  }
}
