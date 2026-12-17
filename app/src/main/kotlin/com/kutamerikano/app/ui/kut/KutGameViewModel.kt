package com.kutamerikano.app.ui.kut

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutamerikano.app.core.data.KutGameRepository
import com.kutamerikano.app.core.data.KutSessionSnapshot
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.games.kut.KutEngine
import com.kutamerikano.app.games.kut.KutMode
import com.kutamerikano.app.games.kut.KutSeries
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KutPenaltyUi(
  val id: Long,
  val playerId: Long,
  val typeKey: String,
  val label: String,
  val points: Int,
)

data class KutGameUiState(
  val started: Boolean = false,
  val loading: Boolean = true,
  val sessionId: Long = 0,
  val seriesId: Int = 1,
  val mode: KutMode = KutMode.SELECTABLE,
  val arabitiesEnabled: Boolean = false,
  val players: List<Player> = emptyList(),
  val sessionPlayerIdByPlayerId: Map<Long, Long> = emptyMap(),
  val firstSpeakerPlayerId: Long = 0,
  val roundIndex: Int = 1,
  val totalRounds: Int = 0,
  val currentTaskKey: String? = null,
  val roundId: Long? = null,
  val completedTaskKeys: Set<String> = emptySet(),
  val totals: Map<Long, Int> = emptyMap(),
  val penalties: List<KutPenaltyUi> = emptyList(),
  val scoresThisRound: Map<Long, Int> = emptyMap(),
  val taskKeys: List<String> = emptyList(),
  val customSeriesId: Long? = null,
  val customSeriesName: String? = null,
  val islerPenaltyPoints: Int = 50,
) {
  val seatPlayerIds: List<Long> get() = players.map { it.id }

  val speakerPlayerId: Long
    get() = KutEngine.speakerPlayerId(seatPlayerIds, firstSpeakerPlayerId, roundIndex)

  val arabitiesUsed: Boolean
    get() = KutEngine.ARABITIS_KEY in completedTaskKeys || currentTaskKey == KutEngine.ARABITIS_KEY

  val isFinalRound: Boolean
    get() = currentTaskKey == KutEngine.FINAL_KEY

  fun penaltiesFor(playerId: Long): List<KutPenaltyUi> = penalties.filter { it.playerId == playerId }

  fun penaltyPointsFor(playerId: Long): Int = penaltiesFor(playerId).sumOf { it.points }

  fun totalFor(playerId: Long): Int = totals[playerId] ?: 0

  fun leaderPlayerIds(): Set<Long> {
    if (players.isEmpty()) return emptySet()
    val min = players.minOf { totalFor(it.id) }
    return players.filter { totalFor(it.id) == min }.map { it.id }.toSet()
  }
}

class KutGameViewModel(private val repository: KutGameRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(KutGameUiState())
  val uiState: StateFlow<KutGameUiState> = _uiState

  val activeSessionId: StateFlow<Long?> =
    repository.observeLatestActiveKutSession()
      .map { it?.id }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  private var penaltyJob: Job? = null
  private var startInProgress = false

  fun startGame(
    playersSeatOrder: List<Player>,
    seriesId: Int,
    mode: KutMode,
    arabitiesEnabled: Boolean = false,
    islerPenaltyPoints: Int = 50,
    firstSpeakerPlayerId: Long,
    taskKeys: List<String>,
    customSeriesId: Long? = null,
    customSeriesName: String? = null,
    onStarted: () -> Unit,
  ) {
    if (startInProgress) return
    startInProgress = true
    viewModelScope.launch {
      try {
      val (sessionId, mapping) =
        repository.createGame(
          playersSeatOrder = playersSeatOrder,
          seriesId = seriesId,
          mode = mode,
          arabitiesEnabled = false,
          firstSpeakerPlayerId = firstSpeakerPlayerId,
          taskKeys = taskKeys,
          customSeriesId = customSeriesId,
          customSeriesName = customSeriesName,
          islerPenaltyPoints = islerPenaltyPoints,
        )
      val series = KutSeries(id = seriesId, taskKeys = taskKeys)
      val total = KutEngine.totalRounds(series, arabitiesEnabled)
      val seatIds = playersSeatOrder.map { it.id }
      val base =
        KutGameUiState(
          started = true,
          loading = false,
          sessionId = sessionId,
          seriesId = seriesId,
          mode = mode,
          arabitiesEnabled = false,
          islerPenaltyPoints = islerPenaltyPoints,
          players = playersSeatOrder,
          sessionPlayerIdByPlayerId = mapping,
          firstSpeakerPlayerId = firstSpeakerPlayerId,
          roundIndex = 1,
          totalRounds = total,
          totals = seatIds.associateWith { 0 },
          taskKeys = taskKeys,
          customSeriesId = customSeriesId,
          customSeriesName = customSeriesName,
        )
      _uiState.value = base
      if (mode == KutMode.SEQUENTIAL) {
        val task = KutEngine.sequentialOrder(series, arabitiesEnabled).first()
        val speaker = KutEngine.speakerPlayerId(seatIds, firstSpeakerPlayerId, 1)
        val roundId =
          repository.createRound(sessionId, 1, task, speaker, mode)
        _uiState.update { it.copy(currentTaskKey = task, roundId = roundId) }
        observePenalties(roundId)
      }
        onStarted()
      } finally {
        startInProgress = false
      }
    }
  }

  fun selectTask(taskKey: String, onSelected: () -> Unit) {
    val state = _uiState.value
    if (!state.started || state.roundId != null) return
    viewModelScope.launch {
      val speaker = state.speakerPlayerId
      val roundId =
        repository.createRound(state.sessionId, state.roundIndex, taskKey, speaker, state.mode)
      _uiState.update {
        it.copy(currentTaskKey = taskKey, roundId = roundId, penalties = emptyList())
      }
      observePenalties(roundId)
      onSelected()
    }
  }

  fun addIslerPenalty(playerId: Long) {
    val state = _uiState.value
    val roundId = state.roundId ?: return
    val sessionPlayerId = state.sessionPlayerIdByPlayerId[playerId] ?: return
    viewModelScope.launch {
      repository.addPenalty(
        roundId = roundId,
        sessionPlayerId = sessionPlayerId,
        typeKey = KutEngine.ISLER_PENALTY_TYPE_KEY,
        label = KutEngine.ISLER_PENALTY_TYPE_KEY,
        points = state.islerPenaltyPoints,
      )
    }
  }

  fun deletePenalty(penaltyId: Long) {
    viewModelScope.launch { repository.deletePenalty(penaltyId) }
  }

  fun saveScores(scoresByPlayerId: Map<Long, Int>, onSaved: () -> Unit) {
    val state = _uiState.value
    val roundId = state.roundId ?: return
    viewModelScope.launch {
      repository.saveScores(roundId, state.sessionPlayerIdByPlayerId, scoresByPlayerId)
      val totals = repository.totalsByPlayerId(state.sessionId, state.sessionPlayerIdByPlayerId)
      _uiState.update {
        it.copy(
          scoresThisRound = scoresByPlayerId,
          totals = totals,
          completedTaskKeys =
            it.currentTaskKey?.let { key -> it.completedTaskKeys + key } ?: it.completedTaskKeys,
        )
      }
      onSaved()
    }
  }

  fun advanceRound() {
    val state = _uiState.value
    val nextIndex = state.roundIndex + 1
    if (nextIndex > state.totalRounds) return
    penaltyJob?.cancel()
    _uiState.update {
      it.copy(
        roundIndex = nextIndex,
        currentTaskKey = null,
        roundId = null,
        scoresThisRound = emptyMap(),
        penalties = emptyList(),
      )
    }
    if (state.mode == KutMode.SEQUENTIAL) {
      viewModelScope.launch {
        val series = KutSeries(id = state.seriesId, taskKeys = state.taskKeys)
        val order = KutEngine.sequentialOrder(series, state.arabitiesEnabled)
        val task = order.getOrNull(nextIndex - 1) ?: KutEngine.FINAL_KEY
        val speaker = KutEngine.speakerPlayerId(state.seatPlayerIds, state.firstSpeakerPlayerId, nextIndex)
        val roundId =
          repository.createRound(state.sessionId, nextIndex, task, speaker, state.mode)
        _uiState.update { it.copy(currentTaskKey = task, roundId = roundId) }
        observePenalties(roundId)
      }
    }
  }

  fun finishGame(onFinished: () -> Unit) {
    val state = _uiState.value
    viewModelScope.launch {
      repository.finishGame(state.sessionId)
      onFinished()
    }
  }

  fun restoreLatestActive(onRestored: () -> Unit) {
    _uiState.update { it.copy(loading = true) }
    viewModelScope.launch {
      val snapshot = repository.loadLatestActiveSnapshot()
      if (snapshot == null) {
        _uiState.update { it.copy(loading = false) }
        return@launch
      }
      restoreFromSnapshot(snapshot)
      onRestored()
    }
  }

  fun restoreGame(sessionId: Long, onRestored: () -> Unit) {
    _uiState.update { it.copy(loading = true) }
    viewModelScope.launch {
      val snapshot = repository.loadSnapshot(sessionId)
      if (snapshot == null) {
        _uiState.update { it.copy(loading = false) }
        return@launch
      }
      restoreFromSnapshot(snapshot)
      onRestored()
    }
  }

  fun resetGameState() {
    penaltyJob?.cancel()
    _uiState.value = KutGameUiState()
  }

  /** Sonuç tablosu için skor tablosu (Küt gamei için SkorShare'da). */
  fun snapshotForShare(): KutSessionSnapshot? {
    val state = _uiState.value
    if (!state.started) return null
    // Paylaşım görseli için toplamlar yeterli; senkron sentetik snapshot kurulur.
    val rounds =
      state.players.mapIndexed { index, player ->
        com.kutamerikano.app.core.data.KutRoundInfo(
          roundId = 0L,
          roundIndex = index + 1,
          taskKey = "",
          speakerPlayerId = 0L,
          scoresByPlayerId = mapOf(player.id to state.totalFor(player.id)),
          penalties = emptyList(),
        )
      }
    return KutSessionSnapshot(
      sessionId = state.sessionId,
      seriesId = state.seriesId,
      mode = state.mode,
      arabitiesEnabled = false,
      firstSpeakerPlayerId = state.firstSpeakerPlayerId,
      playersSeatOrder = state.players,
      sessionPlayerIdByPlayerId = state.sessionPlayerIdByPlayerId,
      rounds = rounds,
      taskKeys = state.taskKeys,
      customSeriesId = state.customSeriesId,
      customSeriesName = state.customSeriesName,
      islerPenaltyPoints = state.islerPenaltyPoints,
    )
  }

  private suspend fun restoreFromSnapshot(snapshot: KutSessionSnapshot) {
    val series = KutSeries(id = snapshot.seriesId, taskKeys = snapshot.taskKeys)
    val total = KutEngine.totalRounds(series, snapshot.arabitiesEnabled)
    val totals =
      repository.totalsByPlayerId(snapshot.sessionId, snapshot.sessionPlayerIdByPlayerId)
    val playerCount = snapshot.playersSeatOrder.size
    val completeRounds = snapshot.rounds.filter { it.scoresByPlayerId.size >= playerCount }
    val completed = completeRounds.map { it.taskKey }.filter { it.isNotBlank() }.toSet()

    var currentIndex = 1
    var currentTask: String? = null
    var currentRoundId: Long? = null
    var scoresThisRound: Map<Long, Int> = emptyMap()

    val lastRound = snapshot.rounds.maxByOrNull { it.roundIndex }
    if (lastRound != null && completeRounds.none { it.roundId == lastRound.roundId }) {
      currentIndex = lastRound.roundIndex
      currentTask = lastRound.taskKey.ifBlank { null }
      currentRoundId = lastRound.roundId
      scoresThisRound = lastRound.scoresByPlayerId
    } else if (lastRound != null) {
      if (lastRound.roundIndex >= total) {
        currentIndex = total
        currentTask = lastRound.taskKey.ifBlank { null }
        currentRoundId = lastRound.roundId
        scoresThisRound = lastRound.scoresByPlayerId
      } else {
        currentIndex = lastRound.roundIndex + 1
      }
    }

    val base =
      KutGameUiState(
        started = true,
        loading = false,
        sessionId = snapshot.sessionId,
        seriesId = snapshot.seriesId,
        mode = snapshot.mode,
        arabitiesEnabled = false,
        islerPenaltyPoints = snapshot.islerPenaltyPoints,
        players = snapshot.playersSeatOrder,
        sessionPlayerIdByPlayerId = snapshot.sessionPlayerIdByPlayerId,
        firstSpeakerPlayerId = snapshot.firstSpeakerPlayerId,
        roundIndex = currentIndex,
        totalRounds = total,
        currentTaskKey = currentTask,
        roundId = currentRoundId,
        completedTaskKeys = completed,
        totals = totals,
        scoresThisRound = scoresThisRound,
        taskKeys = snapshot.taskKeys,
        customSeriesId = snapshot.customSeriesId,
        customSeriesName = snapshot.customSeriesName,
      )
    _uiState.value = base

    if (currentRoundId != null) {
      observePenalties(currentRoundId)
    } else if (snapshot.mode == KutMode.SEQUENTIAL) {
      val order = KutEngine.sequentialOrder(series, snapshot.arabitiesEnabled)
      val task = order.getOrNull(currentIndex - 1) ?: KutEngine.FINAL_KEY
      val speaker =
        KutEngine.speakerPlayerId(snapshot.playersSeatOrder.map { it.id }, snapshot.firstSpeakerPlayerId, currentIndex)
      val roundId =
        repository.createRound(snapshot.sessionId, currentIndex, task, speaker, snapshot.mode)
      _uiState.update { it.copy(currentTaskKey = task, roundId = roundId) }
      observePenalties(roundId)
    } else {
      penaltyJob?.cancel()
    }
  }

  private fun observePenalties(roundId: Long) {
    penaltyJob?.cancel()
    penaltyJob =
      viewModelScope.launch {
        repository.observePenalties(roundId).collect { entities ->
          val reverse = _uiState.value.sessionPlayerIdByPlayerId.entries.associate { (p, s) -> s to p }
          _uiState.update { state ->
            state.copy(
              penalties =
                entities.mapNotNull { entity ->
                  val playerId = reverse[entity.sessionPlayerId] ?: return@mapNotNull null
                  KutPenaltyUi(
                    id = entity.id,
                    playerId = playerId,
                    typeKey = entity.typeKey,
                    label = entity.label,
                    points = entity.points,
                  )
                }
            )
          }
        }
      }
  }
}
