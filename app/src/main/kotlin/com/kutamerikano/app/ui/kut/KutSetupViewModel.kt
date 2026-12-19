package com.kutamerikano.app.ui.kut

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutamerikano.app.core.data.CustomSeries
import com.kutamerikano.app.core.data.CustomSeriesRepository
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutMode
import com.kutamerikano.app.ui.DoubleTapGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KutSetupUiState(
  val players: List<Player> = emptyList(),
  val selectedIds: List<Long> = emptyList(),
  val seriesId: Int = 1,
  val mode: KutMode = KutMode.SELECTABLE,
  val islerPenaltyPoints: Int = KutEngine.DEFAULT_ISLER_PENALTY_POINTS,
  val speakerBonusEnabled: Boolean = false,
  val speakerBonusPoints: Int = KutEngine.DEFAULT_SPEAKER_BONUS_POINTS,
  val seatOrder: List<Long> = emptyList(),
  val firstSpeakerPlayerId: Long? = null,
  val customSeries: List<CustomSeries> = emptyList(),
  val selectedCustomSeriesId: Long? = null,
) {
  val selectedPlayers: List<Player>
    get() {
      val byId = players.associateBy { it.id }
      return selectedIds.mapNotNull { byId[it] }
    }

  val seatPlayers: List<Player>
    get() {
      val byId = players.associateBy { it.id }
      return seatOrder.mapNotNull { byId[it] }
    }

  val selectedCustomSeries: CustomSeries?
    get() = customSeries.firstOrNull { it.id == selectedCustomSeriesId }
}

/**
 * Rövanş kurulumu: oyuncular/koltuklar biten oyundan, seri (hazır ya da özel),
 * mod ve ceza/bonus ayarları da biten oyunun ayarlarından taşınır; yalnızca
 * ilk konuşan koltuk sırasının başına döner. Saf fonksiyon (birim testli).
 */
fun rematchSetupState(
  current: KutSetupUiState,
  seatOrderPlayerIds: List<Long>,
  seriesId: Int,
  customSeriesId: Long?,
  mode: KutMode,
  islerPenaltyPoints: Int,
  speakerBonusEnabled: Boolean,
  speakerBonusPoints: Int,
): KutSetupUiState =
  current.copy(
    selectedIds = seatOrderPlayerIds,
    seatOrder = seatOrderPlayerIds,
    firstSpeakerPlayerId = seatOrderPlayerIds.firstOrNull(),
    seriesId = seriesId,
    selectedCustomSeriesId = customSeriesId,
    mode = mode,
    islerPenaltyPoints = islerPenaltyPoints,
    speakerBonusEnabled = speakerBonusEnabled,
    speakerBonusPoints = speakerBonusPoints,
  )

class KutSetupViewModel(
  private val playerRepository: PlayerRepository,
  private val customSeriesRepository: CustomSeriesRepository,
) : ViewModel() {
  private val rawState = MutableStateFlow(KutSetupUiState())

  /** Oyuncu/özel seri ekleme çift dokunmada iki kayıt oluşturmasın. */
  private val createGuard = DoubleTapGuard()

  val uiState: StateFlow<KutSetupUiState> =
    combine(playerRepository.players, rawState, customSeriesRepository.observeCustomSeries()) { players, state, customs ->
        val availableIds = players.map { it.id }.toSet()
        val selected = state.selectedIds.filter { it in availableIds }
        val seat = state.seatOrder.filter { it in selected } + selected.filter { it !in state.seatOrder }
        val customIds = customs.map { it.id }.toSet()
        state.copy(
          players = players,
          selectedIds = selected,
          seatOrder = seat,
          firstSpeakerPlayerId =
            state.firstSpeakerPlayerId?.takeIf { it in seat } ?: seat.firstOrNull(),
          customSeries = customs,
          selectedCustomSeriesId = state.selectedCustomSeriesId?.takeIf { it in customIds },
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KutSetupUiState())

  fun togglePlayer(playerId: Long, checked: Boolean) {
    rawState.update { state ->
      val selected =
        if (checked) {
          if (playerId in state.selectedIds) state.selectedIds else state.selectedIds + playerId
        } else {
          state.selectedIds - playerId
        }
      state.copy(selectedIds = selected)
    }
  }

  fun setSeries(seriesId: Int) {
    rawState.update { it.copy(seriesId = seriesId, selectedCustomSeriesId = null) }
  }

  fun selectCustomSeries(customSeriesId: Long) {
    rawState.update { it.copy(selectedCustomSeriesId = customSeriesId) }
  }

  fun createCustomSeries(name: String, taskKeys: List<String>, onCreated: (Long) -> Unit) {
    if (!createGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        val id = customSeriesRepository.create(name, taskKeys)
        rawState.update { it.copy(selectedCustomSeriesId = id) }
        onCreated(id)
      } finally {
        createGuard.release()
      }
    }
  }

  fun deleteCustomSeries(customSeriesId: Long) {
    viewModelScope.launch {
      customSeriesRepository.delete(customSeriesId)
      rawState.update { state ->
        if (state.selectedCustomSeriesId == customSeriesId) {
          state.copy(selectedCustomSeriesId = null)
        } else state
      }
    }
  }

  fun setMode(mode: KutMode) {
    rawState.update { it.copy(mode = mode) }
  }

  fun setIslerPenaltyPoints(points: Int) {
    rawState.update { it.copy(islerPenaltyPoints = points.coerceIn(0, 500)) }
  }

  fun setSpeakerBonusEnabled(enabled: Boolean) {
    rawState.update { it.copy(speakerBonusEnabled = enabled) }
  }

  fun setSpeakerBonusPoints(points: Int) {
    rawState.update { it.copy(speakerBonusPoints = points.coerceIn(0, 500)) }
  }

  fun shuffleSeatOrder() {
    val current = uiState.value.seatOrder
    if (current.size > 1) {
      rawState.update { it.copy(seatOrder = current.shuffled()) }
    }
  }

  fun moveSeat(playerId: Long, up: Boolean) {
    val current = uiState.value.seatOrder.toMutableList()
    val index = current.indexOf(playerId)
    if (index < 0) return
    val target = if (up) index - 1 else index + 1
    if (target !in current.indices) return
    val tmp = current[index]
    current[index] = current[target]
    current[target] = tmp
    rawState.update { it.copy(seatOrder = current) }
  }

  fun setFirstSpeaker(playerId: Long) {
    rawState.update { it.copy(firstSpeakerPlayerId = playerId) }
  }

  suspend fun isDuplicate(firstName: String, lastName: String): Boolean =
    playerRepository.isDuplicate(firstName, lastName)

  fun addPlayerAndSelect(firstName: String, lastName: String) {
    if (!createGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        val id = playerRepository.addPlayer(firstName, lastName)
        togglePlayer(id, checked = true)
      } finally {
        createGuard.release()
      }
    }
  }

  fun prepareRematch(
    seatOrderPlayerIds: List<Long>,
    seriesId: Int,
    customSeriesId: Long?,
    mode: KutMode,
    islerPenaltyPoints: Int,
    speakerBonusEnabled: Boolean,
    speakerBonusPoints: Int,
  ) {
    rawState.update {
      rematchSetupState(
        current = it,
        seatOrderPlayerIds = seatOrderPlayerIds,
        seriesId = seriesId,
        customSeriesId = customSeriesId,
        mode = mode,
        islerPenaltyPoints = islerPenaltyPoints,
        speakerBonusEnabled = speakerBonusEnabled,
        speakerBonusPoints = speakerBonusPoints,
      )
    }
  }

  fun resetForNewSetup() {
    rawState.update {
      KutSetupUiState(
        seriesId = it.seriesId,
        mode = it.mode,
        islerPenaltyPoints = it.islerPenaltyPoints,
        speakerBonusEnabled = it.speakerBonusEnabled,
        speakerBonusPoints = it.speakerBonusPoints,
      )
    }
  }
}
