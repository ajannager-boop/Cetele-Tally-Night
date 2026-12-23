package com.nagerlabs.cetele.ui.genericgame

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.GenericSessionSnapshot
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.model.GameDefinitions
import com.nagerlabs.cetele.core.model.GameType
import com.nagerlabs.cetele.games.king.KingEngine
import com.nagerlabs.cetele.ui.DoubleTapGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class GenericSetupUiState(
  val players: List<Player> = emptyList(),
  val selectedIds: List<Long> = emptyList(),
  val config: Map<String, String> = emptyMap(),
  val gameType: GameType? = null,
  val customGameId: Long = 0,
  val customGameName: String? = null,
) {
  val selectedPlayers: List<Player>
    get() {
      val byId = players.associateBy { it.id }
      return selectedIds.mapNotNull { byId[it] }
    }
}

/**
 * Geri alınan elin giriş durumu: paneller, roundIndex eşleşirse alanlarını
 * bu meta/skorlarla başlatır (undo sonrası girişler boşalmaz).
 */
data class RestoredHand(
  val sessionId: Long,
  val roundIndex: Int,
  val meta: Map<String, String>,
  val scoresByPlayerId: Map<Long, Int>,
  val token: Long,
)

data class GenericGameUiState(
  val snapshot: GenericSessionSnapshot? = null,
  val loading: Boolean = true,
  val currentRoundId: Long? = null,
  val finished: Boolean = false,
  val kingMade: Boolean = false,
  val loadError: Boolean = false,
) {
  val roundIndex: Int get() = (snapshot?.rounds?.size ?: 0) + 1
  val isFinished: Boolean get() = finished || snapshot?.finishedAt != null
}

/** Başlangıç puanı ofseti (yalnızca bilgi amaçlı gösterim + bitiş kontrolü). */
fun startOffset(type: GameType, config: Map<String, String>): Int =
  when (type) {
    GameType.CUSTOM -> (config["start"]?.toIntOrNull() ?: 0).coerceIn(-1_000_000, 1_000_000)
    GameType.OKEY_CLASSIC ->
      if (config["endMode"] == "race") {
        (config["startPoints"]?.toIntOrNull() ?: 0).coerceIn(0, 1_000_000)
      } else 0
    else -> 0
  }

class GenericGameViewModel(
  private val playerRepository: PlayerRepository,
  private val genericRepository: GenericGameRepository,
  private val customGameRepository: CustomGameRepository,
  /** Biten oyunlar kümesi değişince (bitiş / bitmiş oyunu geri alma) çağrılır; widget tazelenir. */
  private val onFinishedGamesChanged: () -> Unit = {},
) : ViewModel() {

  private val rawSetup = MutableStateFlow(GenericSetupUiState())
  private val gameState = MutableStateFlow(GenericGameUiState())
  private var loadJob: kotlinx.coroutines.Job? = null
  private var startInProgress = false

  /**
   * Yazma işlemleri (el kaydı, ceza, rövanş, geri al, bitir) için çift
   * dokunma koruması: biri sürerken ikinci çağrı yok sayılır; arayüz
   * [actionInProgress] ile butonları devre dışı bırakır.
   */
  private val actionGuard = DoubleTapGuard()
  val actionInProgress: StateFlow<Boolean> = actionGuard.inProgress

  /** Oyuncu ekleme çift dokunmada iki kayıt oluşturmasın (oyun guard'ından ayrı). */
  private val createGuard = DoubleTapGuard()

  val setupState: StateFlow<GenericSetupUiState> =
    combine(playerRepository.players, rawSetup) { players, state ->
        state.copy(
          players = players,
          selectedIds = state.selectedIds.filter { id -> players.any { it.id == id } },
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GenericSetupUiState())

  val uiState: StateFlow<GenericGameUiState> = gameState

  private val restoredHandState = MutableStateFlow<RestoredHand?>(null)
  val restoredHand: StateFlow<RestoredHand?> = restoredHandState
  private var restoreToken = 0L

  /** Oyun başına son kurulum (kural seçenekleri + oyuncu seçimi), oturum içi. */
  private val savedSetups = mutableMapOf<Pair<GameType, Long>, GenericSetupUiState>()

  /**
   * Kurulum ekranı açılırken çağrılır. Aynı oyun tekrar çağrılırsa mevcut
   * seçim korunur; farklı oyuna geçilirse o oyunun son kurulumu (varsa)
   * geri getirilir, yoksa varsayılanlar kullanılır.
   */
  fun configure(type: GameType, customGameId: Long = 0) {
    val current = rawSetup.value
    if (current.gameType == type && current.customGameId == customGameId) return
    current.gameType?.let { savedSetups[it to current.customGameId] = current }
    val saved = savedSetups[type to customGameId]
    if (saved != null) {
      rawSetup.value = saved.copy(players = current.players)
      return
    }
    viewModelScope.launch {
      val base = GameDefinitions.defaultsFor(type).toMutableMap()
      var customName: String? = null
      if (type == GameType.CUSTOM && customGameId > 0) {
        val custom = customGameRepository.getById(customGameId)
        if (custom != null) {
          base.putAll(custom.config)
          customName = custom.name
        }
      }
      // Bu sırada kullanıcı başka oyuna geçtiyse geç gelen sonucu ezme.
      val now = rawSetup.value
      if (now.gameType != null && (now.gameType != type || now.customGameId != customGameId) &&
        savedSetups.containsKey(type to customGameId).not() && now !== current
      ) {
        savedSetups[type to customGameId] =
          GenericSetupUiState(config = base, gameType = type, customGameId = customGameId, customGameName = customName)
        return@launch
      }
      rawSetup.value =
        GenericSetupUiState(
          players = current.players,
          config = base,
          gameType = type,
          customGameId = customGameId,
          customGameName = customName,
        )
    }
  }

  fun togglePlayer(playerId: Long, checked: Boolean) {
    rawSetup.update { state ->
      val selected =
        if (checked) {
          if (playerId in state.selectedIds) state.selectedIds else state.selectedIds + playerId
        } else {
          state.selectedIds - playerId
        }
      state.copy(selectedIds = selected)
    }
  }

  fun setConfig(key: String, value: String) {
    rawSetup.update { it.copy(config = it.config + (key to value)) }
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

  fun startGame(onStarted: () -> Unit) {
    if (startInProgress) return
    val setup = setupState.value
    val type = setup.gameType ?: return
    if (!GameDefinitions.playerCountValid(type, setup.config, setup.selectedPlayers.size)) return
    startInProgress = true
    viewModelScope.launch {
      try {
      val config =
        setup.config +
          if (setup.customGameId > 0) mapOf("customGameId" to setup.customGameId.toString())
          else emptyMap()
      val (sessionId, _) =
        genericRepository.createSession(type, setup.selectedPlayers, config)
      gameState.value = GenericGameUiState(loading = true)
      val snapshot = genericRepository.loadSnapshot(sessionId)
        gameState.value = GenericGameUiState(snapshot = snapshot, loading = false)
        onStarted()
      } finally {
        startInProgress = false
      }
    }
  }

  /** Oyun ekranı: belirli oturumu (varsa) ya da türün en güncel aktif oturumunu yükler. */
  fun loadForGame(type: GameType, sessionId: Long = 0) {
    val current = gameState.value.snapshot
    if (current != null && current.gameType == type && current.finishedAt == null) {
      if (sessionId == 0L || current.sessionId == sessionId) return
    }
    if (loadJob?.isActive == true) return
    loadJob = viewModelScope.launch {
      gameState.value = GenericGameUiState(loading = true)
      try {
        val snapshot =
          if (sessionId > 0) genericRepository.loadSnapshot(sessionId)
          else genericRepository.loadLatestActiveSnapshot(type)
        gameState.value =
          GenericGameUiState(
            snapshot = snapshot,
            loading = false,
            finished = snapshot?.finishedAt != null,
          )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // SQLite dışı hatalar da (bozuk meta, eşleme vb.) çökertmek yerine
        // hata ekranına düşer; CancellationException yukarıda yeniden fırlatılır.
        reportLoadFailure(e)
      }
    }
  }

  private fun reportLoadFailure(error: Exception) {
    Log.e(TAG, "Unable to load game snapshot", error)
    gameState.value = GenericGameUiState(loading = false, loadError = true)
  }

  private suspend fun ensureRound(snapshot: GenericSessionSnapshot, meta: Map<String, String>): Long {
    val existing = gameState.value.currentRoundId
    if (existing != null) {
      genericRepository.updateRoundMeta(existing, meta)
      return existing
    }
    // El içi ceza önceden tur açmış olabilir (skoruz son tur): o turu yeniden kullan.
    // Aksi halde süreç ölümünden sonra yeni tur açılır, el sayısı kayar ve oyun erken biter.
    val pendingRound = snapshot.rounds.maxByOrNull { it.roundIndex }
      ?.takeIf { it.scoresByPlayerId.isEmpty() }
    if (pendingRound != null) {
      genericRepository.updateRoundMeta(pendingRound.roundId, meta)
      gameState.update { it.copy(currentRoundId = pendingRound.roundId) }
      return pendingRound.roundId
    }
    val roundIndex = snapshot.scoredRoundCount + 1
    val fromDb = snapshot.rounds.firstOrNull { it.roundIndex == roundIndex }
    if (fromDb != null) {
      genericRepository.updateRoundMeta(fromDb.roundId, meta)
      gameState.update { it.copy(currentRoundId = fromDb.roundId) }
      return fromDb.roundId
    }
    val roundId = genericRepository.createRound(snapshot.sessionId, roundIndex, meta)
    gameState.update { it.copy(currentRoundId = roundId) }
    return roundId
  }

  fun addPenalty(playerId: Long, typeKey: String, label: String, points: Int) {
    val snapshot = gameState.value.snapshot ?: return
    val sessionPlayerId = snapshot.sessionPlayerIdByPlayerId[playerId] ?: return
    if (!actionGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        val roundId = ensureRound(snapshot, defaultRoundMeta(snapshot))
        genericRepository.addPenalty(
          roundId,
          sessionPlayerId,
          typeKey,
          label,
          points.coerceIn(-1_000_000, 1_000_000),
        )
        reload()
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma yarışı kısıta çarptıysa crash yerine durumu tazele.
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  fun deletePenalty(penaltyId: Long) {
    // El kaydı/ceza ekleme ile aynı guard: silme + reload, süren yazmanın
    // durumunu ezmesin; çift dokunma da tek silmeye iner.
    if (!actionGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        genericRepository.deletePenalty(penaltyId)
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  /** Eli kaydeder; bitiş koşulu sağlanırsa oyunu bitirir. */
  fun saveHand(scores: Map<Long, Int>, meta: Map<String, String>) {
    val snapshot = gameState.value.snapshot ?: return
    if (!actionGuard.tryAcquire()) return
    val safeScores = scores.mapValues { (_, v) -> v.coerceIn(-1_000_000, 1_000_000) }
    viewModelScope.launch {
      try {
      val kingMakerId = kingMakerId(snapshot.gameType, snapshot.config, meta)
      val wasKingMade = kingMakerId != null
      // King-made kuralları:
      // - "ignored" (yeni oyun varsayılanı): oyun biter, koz elinin puanları sayılmaz
      //   (önceki toplamlar geçerlidir; King tek başına kazanan çıkar).
      // - "counted": oyun biter, koz elinin puanları geçerlidir; kazanan yine
      //   King yapan oyuncudur (toplamlar bilgi amaçlıdır).
      // - "celebrate" (eski kayıtlar): koz elindeki 10+ el sadece kutlanır, oyun 20'ye devam eder.
      val kingMadeRule = snapshot.config["kingMadeRule"] ?: "celebrate"
      val finishKingMade = wasKingMade && kingMadeRule != "celebrate"
      val ignoreKingHand = wasKingMade && kingMadeRule == "ignored"
      val roundId = ensureRound(snapshot, meta)
      genericRepository.updateRoundMeta(roundId, meta)
      if (!ignoreKingHand) {
        genericRepository.saveScores(roundId, snapshot.sessionPlayerIdByPlayerId, safeScores)
      }
      if (finishKingMade) {
        // Kazananı oturum meta'sına kalıcı yaz: sonuç/geçmiş/istatistik aynı
        // winners() yolundan okur. Celebrate'de override yok.
        kingMakerId?.let { makerId ->
          genericRepository.updateSessionConfig(
            snapshot.sessionId,
            snapshot.config + (GameDefinitions.KEY_KING_MADE_WINNER to makerId.toString()),
          )
        }
      }
      gameState.update { it.copy(currentRoundId = null) }
      val reloaded = genericRepository.loadSnapshot(snapshot.sessionId) ?: return@launch
      val shouldFinish =
        finishKingMade || shouldFinishAfterSave(reloaded)
      if (shouldFinish) {
        genericRepository.finishGame(reloaded.sessionId)
        onFinishedGamesChanged()
        val finishedSnapshot = genericRepository.loadSnapshot(reloaded.sessionId)
        gameState.value =
          GenericGameUiState(
            snapshot = finishedSnapshot,
            loading = false,
            finished = true,
            kingMade = wasKingMade,
          )
      } else {
        gameState.value = GenericGameUiState(snapshot = reloaded, loading = false)
      }
      } catch (_: SQLiteConstraintException) {
        // Çift dokunma yarışı kısıta çarptıysa crash yerine durumu tazele.
        gameState.update { it.copy(currentRoundId = null) }
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  fun finishNow() {
    val snapshot = gameState.value.snapshot ?: return
    if (!actionGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        genericRepository.finishGame(snapshot.sessionId)
        onFinishedGamesChanged()
        val finishedSnapshot = genericRepository.loadSnapshot(snapshot.sessionId)
        gameState.value =
          GenericGameUiState(snapshot = finishedSnapshot, loading = false, finished = true)
      } catch (_: SQLiteConstraintException) {
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  /**
   * Son kaydedilen eli geri alır (skorlar + o elin cezaları + tur kaydı silinir).
   * Silinen elin giriş durumu [restoredHand] ile panele geri verilir.
   * Oyun bitmişse (örn. King Tek Başına erken bitişi) oyun yeniden açılır ve
   * kazanan meta'sı temizlenir.
   */
  fun undoLastHand(expectedSessionId: Long? = null, expectedRoundIndex: Int? = null) {
    val snapshot = gameState.value.snapshot ?: return
    val wasFinished = gameState.value.isFinished
    // "ignored" King elinde skor yazılmaz; o tur meta'sındaki kingMade
    // işaretiyle tanınır ve geri alınabilir.
    val lastRound =
      snapshot.rounds
        .filter { it.scoresByPlayerId.isNotEmpty() || it.meta["kingMade"] == "1" }
        .maxByOrNull { it.roundIndex }
        ?: return
    if (
      (expectedSessionId != null && snapshot.sessionId != expectedSessionId) ||
        (expectedRoundIndex != null && lastRound.roundIndex != expectedRoundIndex)
    ) {
      return
    }
    if (!actionGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        restoredHandState.value =
          RestoredHand(
            sessionId = snapshot.sessionId,
            roundIndex = lastRound.roundIndex,
            meta = lastRound.meta,
            scoresByPlayerId = lastRound.scoresByPlayerId,
            token = ++restoreToken,
          )
        genericRepository.deleteRound(lastRound.roundId)
        if (snapshot.config.containsKey(GameDefinitions.KEY_KING_MADE_WINNER)) {
          genericRepository.updateSessionConfig(
            snapshot.sessionId,
            snapshot.config - GameDefinitions.KEY_KING_MADE_WINNER,
          )
        }
        if (wasFinished) {
          genericRepository.reopenSession(snapshot.sessionId)
          onFinishedGamesChanged()
        }
        val reloaded = genericRepository.loadSnapshot(snapshot.sessionId)
        gameState.value =
          GenericGameUiState(snapshot = reloaded, loading = false, finished = false)
      } catch (_: SQLiteConstraintException) {
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  fun rematch(onDone: () -> Unit) {
    val snapshot = gameState.value.snapshot ?: return
    if (!actionGuard.tryAcquire()) return
    viewModelScope.launch {
      try {
        val (sessionId, _) =
          genericRepository.createSession(
            snapshot.gameType,
            snapshot.playersSeatOrder,
            // King kazananı meta'sı yeni oturuma taşınmaz.
            snapshot.config - GameDefinitions.KEY_KING_MADE_WINNER,
          )
        val fresh = genericRepository.loadSnapshot(sessionId)
        gameState.value = GenericGameUiState(snapshot = fresh, loading = false)
        onDone()
      } catch (_: SQLiteConstraintException) {
        reload()
      } finally {
        actionGuard.release()
      }
    }
  }

  fun resetForNewGame() {
    // Oyuncu seçimi korunur; farklı oyuna geçişte configure() sıfırlar.
    gameState.value = GenericGameUiState()
  }

  private suspend fun reload() {
    val sessionId = gameState.value.snapshot?.sessionId ?: return
    val snapshot = genericRepository.loadSnapshot(sessionId) ?: return
    gameState.update { it.copy(snapshot = snapshot, loading = false) }
  }

  private fun defaultRoundMeta(snapshot: GenericSessionSnapshot): Map<String, String> {
    if (snapshot.gameType != GameType.KING) return emptyMap()
    val def = KingEngine.buildSequence(snapshot.playersSeatOrder.size)
      .getOrNull(snapshot.scoredRoundCount)
    return if (def != null) mapOf("section" to def.section.key, "takerSeat" to def.takerSeat.toString())
    else emptyMap()
  }

  /** Koz elinde eşiğe ulaşan oyuncunun id'si (King yapan); yoksa null. */
  private fun kingMakerId(type: GameType, config: Map<String, String>, meta: Map<String, String>): Long? {
    if (type != GameType.KING || meta["section"] != KingEngine.KOZ.key) return null
    val threshold = (config["threshold"]?.toIntOrNull() ?: 10).coerceIn(1, 13)
    return meta["counts"].orEmpty().split(",").mapNotNull { part ->
      val pieces = part.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
      val id = pieces[0].toLongOrNull() ?: return@mapNotNull null
      val count = pieces[1].toIntOrNull() ?: return@mapNotNull null
      id to count
    }.firstOrNull { (_, count) -> count >= threshold }?.first
  }

  private fun shouldFinishAfterSave(snapshot: GenericSessionSnapshot): Boolean {
    val type = snapshot.gameType
    val config = snapshot.config
    if (type == GameType.KING) return snapshot.scoredRoundCount >= 20
    val expected = GameDefinitions.expectedRounds(type, config)
    if (expected > 0 && snapshot.scoredRoundCount >= expected) return true
    val offset = startOffset(type, config)
    val displayTotals = snapshot.totalsByPlayerId.mapValues { (_, v) -> v + offset }
    if (GameDefinitions.targetReached(type, config, displayTotals)) {
      // Kazanan konumunda beraberlik varsa bir el daha oynanır.
      val playerIds = snapshot.playersSeatOrder.map { it.id }
      return !GameDefinitions.isTiedAtTarget(type, config, playerIds, displayTotals)
    }
    if (type == GameType.OKEY_CLASSIC && config["endMode"] == "race") {
      // Yeni eşli hesapta kayıp takım başına bir kez yazılır; bitiş de takım
      // toplamına bakılır (başlangıç puanı + takımın toplam düşüşü).
      if (GameDefinitions.isTeams(type, config) && config["teamScoring"] == "team" &&
        snapshot.playersSeatOrder.size == 4) {
        val teamTotals =
          GameDefinitions.teamTotals(
            snapshot.playersSeatOrder.map { it.id },
            snapshot.totalsByPlayerId,
          )
        return teamTotals.values.any { it + offset <= 0 }
      }
      return displayTotals.values.any { it <= 0 }
    }
    return false
  }

  private companion object {
    const val TAG = "GenericGameViewModel"
  }
}
