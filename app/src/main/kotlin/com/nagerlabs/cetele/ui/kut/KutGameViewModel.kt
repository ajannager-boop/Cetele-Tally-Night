package com.nagerlabs.cetele.ui.kut

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nagerlabs.cetele.core.data.KutGameRepository
import com.nagerlabs.cetele.core.data.KutSessionSnapshot
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.games.kut.KutEngine
import com.nagerlabs.cetele.games.kut.KutMode
import com.nagerlabs.cetele.games.kut.KutSpeakerOutcome
import com.nagerlabs.cetele.games.kut.KutSeries
import com.nagerlabs.cetele.ui.DoubleTapGuard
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
  val scoreInputResetToken: Int = 0,
  /** Yeni kayıt olayı; sonuç snackbarı yalnızca bu token değişince çıkar. */
  val pendingSavedEventToken: Int = 0,
  val taskKeys: List<String> = emptyList(),
  val customSeriesId: Long? = null,
  val customSeriesName: String? = null,
  val islerPenaltyPoints: Int = KutEngine.DEFAULT_ISLER_PENALTY_POINTS,
  val speakerBonusEnabled: Boolean = false,
  val speakerBonusPoints: Int = KutEngine.DEFAULT_SPEAKER_BONUS_POINTS,
) {
  val seatPlayerIds: List<Long> get() = players.map { it.id }

  val speakerPlayerId: Long
    get() = KutEngine.speakerPlayerId(seatPlayerIds, firstSpeakerPlayerId, roundIndex)

  val isFinalRound: Boolean
    get() = currentTaskKey == KutEngine.FINAL_KEY

  fun penaltiesFor(playerId: Long): List<KutPenaltyUi> = penalties.filter { it.playerId == playerId }

  /** İşler atma vb. cezalar; konuşan bonusu ayrı kalemdir, buraya dahil değildir. */
  fun penaltyPointsFor(playerId: Long): Int =
    penaltiesFor(playerId)
      .filter { it.typeKey != KutEngine.SPEAKER_BONUS_TYPE_KEY }
      .sumOf { it.points }

  /** Bu el yazılmış konuşan bonusu (işaretli); yoksa 0. */
  fun speakerBonusPointsFor(playerId: Long): Int =
    penaltiesFor(playerId)
      .filter { it.typeKey == KutEngine.SPEAKER_BONUS_TYPE_KEY }
      .sumOf { it.points }

  fun totalFor(playerId: Long): Int = totals[playerId] ?: 0

  fun leaderPlayerIds(): Set<Long> {
    if (players.isEmpty()) return emptySet()
    val min = players.minOf { totalFor(it.id) }
    return players.filter { totalFor(it.id) == min }.map { it.id }.toSet()
  }
}

class KutGameViewModel(
  private val repository: KutGameRepository,
  /** Oyun bitince çağrılır; widget tazelenir. */
  private val onFinishedGamesChanged: () -> Unit = {},
) : ViewModel() {
  private val _uiState = MutableStateFlow(KutGameUiState())
  val uiState: StateFlow<KutGameUiState> = _uiState

  val activeSessionId: StateFlow<Long?> =
    repository.observeLatestActiveKutSession()
      .map { it?.id }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  private var penaltyJob: Job? = null
  private var restoreJob: Job? = null
  private var startInProgress = false

  /**
   * Çift dokunma korumaları: görev seçimi/el ilerletme/skor kaydı/bitirme
   * aynı tur üzerinde yarışmasın diye tek guard; ceza ekleme ayrı guard
   * (ceza yazılırken skor kaydı engellenmesin, ama çift ceza dokunması
   * ikinci kaydı oluşturmasın).
   */
  private val roundGuard = DoubleTapGuard()
  private val penaltyGuard = DoubleTapGuard()
  val actionInProgress: StateFlow<Boolean> = roundGuard.inProgress

  fun startGame(
    playersSeatOrder: List<Player>,
    seriesId: Int,
    mode: KutMode,
    islerPenaltyPoints: Int = KutEngine.DEFAULT_ISLER_PENALTY_POINTS,
    speakerBonusEnabled: Boolean = false,
    speakerBonusPoints: Int = KutEngine.DEFAULT_SPEAKER_BONUS_POINTS,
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
          firstSpeakerPlayerId = firstSpeakerPlayerId,
          taskKeys = taskKeys,
          customSeriesId = customSeriesId,
          customSeriesName = customSeriesName,
          islerPenaltyPoints = islerPenaltyPoints,
          speakerBonusEnabled = speakerBonusEnabled,
          speakerBonusPoints = speakerBonusPoints,
        )
      val series = KutSeries(id = seriesId, taskKeys = taskKeys)
      val total = KutEngine.totalRounds(series)
      val seatIds = playersSeatOrder.map { it.id }
      val base =
        KutGameUiState(
          started = true,
          loading = false,
          sessionId = sessionId,
          seriesId = seriesId,
          mode = mode,
          islerPenaltyPoints = islerPenaltyPoints,
          speakerBonusEnabled = speakerBonusEnabled,
          speakerBonusPoints = speakerBonusPoints,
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
        val task = KutEngine.sequentialOrder(series).first()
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
    if (!roundGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        val speaker = state.speakerPlayerId
        val roundId =
          repository.createRound(state.sessionId, state.roundIndex, taskKey, speaker, state.mode)
        _uiState.update {
          it.copy(currentTaskKey = taskKey, roundId = roundId, penalties = emptyList())
        }
        observePenalties(roundId)
        // Sonraki ekranın işlemi engellenmesin diye callback'ten önce bırak;
        // ikinci dokunma roundId dolu olduğu için zaten elenir.
        roundGuard.release()
        onSelected()
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma aynı turu iki kez açmaya çalıştıysa sessizce yok say.
      } finally {
        roundGuard.release()
      }
    }
  }

  fun addIslerPenalty(playerId: Long) {
    val state = _uiState.value
    val roundId = state.roundId ?: return
    val sessionPlayerId = state.sessionPlayerIdByPlayerId[playerId] ?: return
    if (!penaltyGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.addPenalty(
          roundId = roundId,
          sessionPlayerId = sessionPlayerId,
          typeKey = KutEngine.ISLER_PENALTY_TYPE_KEY,
          label = KutEngine.ISLER_PENALTY_TYPE_KEY,
          points = state.islerPenaltyPoints.coerceIn(0, KutEngine.MAX_CONFIG_POINTS),
        )
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma kısıta çarptıysa crash yerine yok say.
      } finally {
        penaltyGuard.release()
      }
    }
  }

  fun deletePenalty(penaltyId: Long) {
    // Ceza ekleme ile aynı guard: çift dokunma/silme yarışı tek işleme iner.
    if (!penaltyGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.deletePenalty(penaltyId)
      } finally {
        penaltyGuard.release()
      }
    }
  }

  fun saveScores(
    scoresByPlayerId: Map<Long, Int>,
    speakerOutcome: KutSpeakerOutcome? = null,
    onSaved: () -> Unit,
  ) {
    val state = _uiState.value
    val roundId = state.roundId ?: return
    if (!roundGuard.tryAcquire()) return
    val safeScores =
      scoresByPlayerId.mapValues { (_, v) -> v.coerceIn(-KutEngine.MAX_SCORE, KutEngine.MAX_SCORE) }
    val bonus =
      KutEngine.speakerBonusPoints(
        enabled = state.speakerBonusEnabled,
        bonusPoints = state.speakerBonusPoints,
        outcome = speakerOutcome,
      )
    viewModelScope.launch {
      try {
      repository.saveScores(
        roundId,
        state.sessionPlayerIdByPlayerId,
        safeScores,
        speakerBonus = if (bonus != 0) state.speakerPlayerId to bonus else null,
      )
      val totals = repository.totalsByPlayerId(state.sessionId, state.sessionPlayerIdByPlayerId)
      _uiState.update {
        it.copy(
          pendingSavedEventToken = it.pendingSavedEventToken + 1,
          scoresThisRound = safeScores,
          totals = totals,
          completedTaskKeys =
            it.currentTaskKey?.let { key -> it.completedTaskKeys + key } ?: it.completedTaskKeys,
        )
      }
      roundGuard.release()
      onSaved()
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma kısıta çarptıysa crash yerine yok say.
      } finally {
        roundGuard.release()
      }
    }
  }

  /** Snackbar gösterildikten sonra olay tüketilir; ekrana dönüşte tekrar çıkmaz. */
  fun consumeSavedEvent(token: Int) {
    _uiState.update {
      if (it.pendingSavedEventToken == token) it.copy(pendingSavedEventToken = 0) else it
    }
  }

  fun undoSavedScores(onUndone: () -> Unit) {
    val state = _uiState.value
    val roundId = state.roundId ?: return
    if (state.scoresThisRound.isEmpty() || !roundGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.clearRoundScores(roundId)
        val snapshot = repository.loadSnapshot(state.sessionId) ?: return@launch
        val totals =
          repository.totalsByPlayerId(snapshot.sessionId, snapshot.sessionPlayerIdByPlayerId)
        val completedTaskKeys =
          snapshot.rounds
            .filter { it.scoresByPlayerId.size >= snapshot.playersSeatOrder.size }
            .map { it.taskKey }
            .filter { it.isNotBlank() }
            .toSet()
        _uiState.update {
          it.copy(
            pendingSavedEventToken = 0,
            scoresThisRound = emptyMap(),
            scoreInputResetToken = it.scoreInputResetToken + 1,
            totals = totals,
            completedTaskKeys = completedTaskKeys,
          )
        }
        roundGuard.release()
        onUndone()
      } catch (_: SQLiteConstraintException) {
        // DB yarışında kayıt değiştiyse ekranda kalıp güncel durumu koru.
      } finally {
        roundGuard.release()
      }
    }
  }

  fun advanceRound() {
    val state = _uiState.value
    val nextIndex = state.roundIndex + 1
    if (nextIndex > state.totalRounds) return
    // Sonuç ekranından çift dokunma iki el birden ilerletmesin: ilerleme
    // sonrası currentTaskKey null olur, ikinci çağrı burada elenir.
    if (state.currentTaskKey == null) return
    if (!roundGuard.tryAcquire()) return
    penaltyJob?.cancel()
    _uiState.update {
      it.copy(
        pendingSavedEventToken = 0,
        roundIndex = nextIndex,
        currentTaskKey = null,
        roundId = null,
        scoresThisRound = emptyMap(),
        penalties = emptyList(),
      )
    }
    if (state.mode == KutMode.SEQUENTIAL) {
      viewModelScope.launch {
        try {
          val series = KutSeries(id = state.seriesId, taskKeys = state.taskKeys)
          val order = KutEngine.sequentialOrder(series)
          val task = order.getOrNull(nextIndex - 1) ?: KutEngine.FINAL_KEY
          val speaker =
            KutEngine.speakerPlayerId(state.seatPlayerIds, state.firstSpeakerPlayerId, nextIndex)
          val roundId =
            repository.createRound(state.sessionId, nextIndex, task, speaker, state.mode)
          _uiState.update { it.copy(currentTaskKey = task, roundId = roundId) }
          observePenalties(roundId)
        } catch (_: SQLiteConstraintException) {
          // Çift dokunma aynı turu iki kez açmaya çalıştıysa sessizce yok say.
        } finally {
          roundGuard.release()
        }
      }
    } else {
      roundGuard.release()
    }
  }

  fun finishGame(onFinished: () -> Unit) {
    val state = _uiState.value
    if (!roundGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        repository.finishGame(state.sessionId)
        onFinishedGamesChanged()
        roundGuard.release()
        onFinished()
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma kısıta çarptıysa crash yerine yok say.
      } finally {
        roundGuard.release()
      }
    }
  }

  /**
   * Süreç ölümü sonrası alt ekranlar (görev seçimi/skor girişi/sonuç) boş
   * ViewModel ile açılır; ekranlar bunu çağırıp aktif oyunu geri yükler.
   * Zaten başlamışsa ya da geri yükleme sürüyorsa ikinci çağrı yok sayılır
   * (sıralı modda çift tur açılmasını da engeller).
   */
  fun restoreIfNeeded() {
    if (_uiState.value.started) return
    restoreLatestActive {}
  }

  fun restoreLatestActive(onRestored: () -> Unit) {
    if (restoreJob?.isActive == true) return
    _uiState.update { it.copy(loading = true) }
    restoreJob =
      viewModelScope.launch {
        try {
          val snapshot = repository.loadLatestActiveSnapshot()
          if (snapshot == null) {
            _uiState.update { it.copy(loading = false) }
            return@launch
          }
          restoreFromSnapshot(snapshot)
          onRestored()
        } catch (_: SQLiteConstraintException) {
          // Sıralı modda tur zaten açılmışsa durumu yeniden okuyup tazele.
          runCatching { repository.loadLatestActiveSnapshot()?.let { restoreFromSnapshot(it) } }
        }
      }
  }

  fun restoreGame(sessionId: Long, onRestored: () -> Unit) {
    if (restoreJob?.isActive == true) return
    _uiState.update { it.copy(loading = true) }
    restoreJob =
      viewModelScope.launch {
        try {
          val snapshot = repository.loadSnapshot(sessionId)
          if (snapshot == null) {
            _uiState.update { it.copy(loading = false) }
            return@launch
          }
          restoreFromSnapshot(snapshot)
          onRestored()
        } catch (_: SQLiteConstraintException) {
          runCatching { repository.loadSnapshot(sessionId)?.let { restoreFromSnapshot(it) } }
        }
      }
  }

  fun resetGameState() {
    penaltyJob?.cancel()
    restoreJob?.cancel()
    _uiState.value = KutGameUiState()
  }

  /** Sonuç tablosu için skor tablosu (Küt gamei için SkorShare'da). */
  fun snapshotForShare(): KutSessionSnapshot? {
    val state = _uiState.value
    if (!state.started) return null
    // Paylaşım görseli için toplamlar yeterli; senkron sentetik snapshot kurulur.
    val rounds =
      state.players.mapIndexed { index, player ->
        com.nagerlabs.cetele.core.data.KutRoundInfo(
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
      firstSpeakerPlayerId = state.firstSpeakerPlayerId,
      playersSeatOrder = state.players,
      sessionPlayerIdByPlayerId = state.sessionPlayerIdByPlayerId,
      rounds = rounds,
      taskKeys = state.taskKeys,
      customSeriesId = state.customSeriesId,
      customSeriesName = state.customSeriesName,
      islerPenaltyPoints = state.islerPenaltyPoints,
      speakerBonusEnabled = state.speakerBonusEnabled,
      speakerBonusPoints = state.speakerBonusPoints,
    )
  }

  private suspend fun restoreFromSnapshot(snapshot: KutSessionSnapshot) {
    val series = KutSeries(id = snapshot.seriesId, taskKeys = snapshot.taskKeys)
    val total = KutEngine.totalRounds(series)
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
        islerPenaltyPoints = snapshot.islerPenaltyPoints,
        speakerBonusEnabled = snapshot.speakerBonusEnabled,
        speakerBonusPoints = snapshot.speakerBonusPoints,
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
      val order = KutEngine.sequentialOrder(series)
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
