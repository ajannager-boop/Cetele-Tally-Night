package com.nagerlabs.cetele.core.data

import androidx.room.withTransaction
import com.nagerlabs.cetele.games.kut.KutEngine
import com.nagerlabs.cetele.games.kut.KutMode
import kotlinx.coroutines.flow.Flow

data class KutRoundInfo(
  val roundId: Long,
  val roundIndex: Int,
  val taskKey: String,
  val speakerPlayerId: Long,
  val scoresByPlayerId: Map<Long, Int>,
  val penalties: List<PenaltyEntryEntity>,
)

data class KutSessionSnapshot(
  val sessionId: Long,
  val seriesId: Int,
  val mode: KutMode,
  val firstSpeakerPlayerId: Long,
  val playersSeatOrder: List<Player>,
  val sessionPlayerIdByPlayerId: Map<Long, Long>,
  val rounds: List<KutRoundInfo>,
  val taskKeys: List<String> = emptyList(),
  val customSeriesId: Long? = null,
  val customSeriesName: String? = null,
  val islerPenaltyPoints: Int = KutEngine.DEFAULT_ISLER_PENALTY_POINTS,
  val speakerBonusEnabled: Boolean = false,
  val speakerBonusPoints: Int = KutEngine.DEFAULT_SPEAKER_BONUS_POINTS,
)

class KutGameRepository(private val db: AppDatabase) {
  private val sessionDao = db.gameSessionDao()
  private val roundDao = db.roundDao()
  private val scoreDao = db.scoreEntryDao()
  private val penaltyDao = db.penaltyEntryDao()
  private val playerDao = db.playerDao()

  fun observeLatestActiveKutSession(): Flow<GameSessionEntity?> =
    sessionDao.observeLatestActive(GAME_TYPE_KUT)

  suspend fun createGame(
    playersSeatOrder: List<Player>,
    seriesId: Int,
    mode: KutMode,
    firstSpeakerPlayerId: Long,
    taskKeys: List<String>,
    customSeriesId: Long? = null,
    customSeriesName: String? = null,
    islerPenaltyPoints: Int = KutEngine.DEFAULT_ISLER_PENALTY_POINTS,
    speakerBonusEnabled: Boolean = false,
    speakerBonusPoints: Int = KutEngine.DEFAULT_SPEAKER_BONUS_POINTS,
  ): Pair<Long, Map<Long, Long>> {
    val config =
      encodeMeta(
        mapOf(
          "series" to seriesId.toString(),
          "mode" to mode.name,
          "firstSpeaker" to firstSpeakerPlayerId.toString(),
          "tasks" to taskKeys.joinToString(","),
          "customSeries" to (customSeriesId?.toString() ?: ""),
          "customName" to (customSeriesName ?: "").replace(";", " ").replace("=", " "),
          "islerPenalty" to islerPenaltyPoints.toString(),
          "speakerBonus" to speakerBonusEnabled.toString(),
          "speakerBonusPoints" to speakerBonusPoints.toString(),
        )
      )
    return db.withTransaction {
      val sessionId =
        sessionDao.insert(
          GameSessionEntity(gameType = GAME_TYPE_KUT, configJson = config, status = "ACTIVE")
        )
      val entities =
        playersSeatOrder.mapIndexed { index, player ->
          SessionPlayerEntity(sessionId = sessionId, playerId = player.id, seatOrder = index)
        }
      val ids = sessionDao.insertPlayers(entities)
      val mapping = playersSeatOrder.map { it.id }.zip(ids).toMap()
      sessionId to mapping
    }
  }

  suspend fun createRound(
    sessionId: Long,
    roundIndex: Int,
    taskKey: String,
    speakerPlayerId: Long,
    mode: KutMode,
  ): Long {
    val meta =
      encodeMeta(
        mapOf(
          "task" to taskKey,
          "speaker" to speakerPlayerId.toString(),
          "mode" to mode.name,
        )
      )
    return roundDao.insert(
      RoundEntity(sessionId = sessionId, roundIndex = roundIndex, metaJson = meta)
    )
  }

  /**
   * El skorlarını kaydeder. Konuşan bonusu açıksa [speakerBonus] (oyuncu id -> işaretli
   * puan) ayrı bir kalem olarak yazılır; skorlar düzenlenip yeniden kaydedilirse eski
   * bonus kalemi silinip yenisiyle değiştirilir (çift yazılmaz). Bonus 0 ise kalem yok.
   */
  suspend fun saveScores(
    roundId: Long,
    sessionPlayerIdByPlayerId: Map<Long, Long>,
    scoresByPlayerId: Map<Long, Int>,
    speakerBonus: Pair<Long, Int>? = null,
  ) {
    val now = System.currentTimeMillis()
    db.withTransaction {
      penaltyDao.getByRound(roundId)
        .filter { it.typeKey == KutEngine.SPEAKER_BONUS_TYPE_KEY }
        .forEach { penaltyDao.deleteById(it.id) }
      if (speakerBonus != null && speakerBonus.second != 0) {
        sessionPlayerIdByPlayerId[speakerBonus.first]?.let { sessionPlayerId ->
          penaltyDao.insert(
            PenaltyEntryEntity(
              roundId = roundId,
              sessionPlayerId = sessionPlayerId,
              typeKey = KutEngine.SPEAKER_BONUS_TYPE_KEY,
              label = KutEngine.SPEAKER_BONUS_TYPE_KEY,
              points = speakerBonus.second,
            )
          )
        }
      }
      scoresByPlayerId.forEach { (playerId, points) ->
        val sessionPlayerId = sessionPlayerIdByPlayerId[playerId] ?: return@forEach
        scoreDao.deleteByRoundAndPlayer(roundId, sessionPlayerId)
        scoreDao.insert(
          ScoreEntryEntity(
            roundId = roundId,
            sessionPlayerId = sessionPlayerId,
            points = points,
            createdAt = now,
            updatedAt = now,
          )
        )
      }
    }
  }

  suspend fun clearRoundScores(roundId: Long) {
    db.withTransaction {
      scoreDao.deleteByRound(roundId)
      penaltyDao.getByRound(roundId)
        .filter { it.typeKey == KutEngine.SPEAKER_BONUS_TYPE_KEY }
        .forEach { penaltyDao.deleteById(it.id) }
    }
  }

  suspend fun addPenalty(
    roundId: Long,
    sessionPlayerId: Long,
    typeKey: String,
    label: String,
    points: Int,
  ): Long =
    penaltyDao.insert(
      PenaltyEntryEntity(
        roundId = roundId,
        sessionPlayerId = sessionPlayerId,
        typeKey = typeKey,
        label = label,
        points = points,
      )
    )

  suspend fun deletePenalty(penaltyId: Long) {
    penaltyDao.deleteById(penaltyId)
  }

  fun observePenalties(roundId: Long): Flow<List<PenaltyEntryEntity>> =
    penaltyDao.observeByRound(roundId)

  suspend fun totalsByPlayerId(
    sessionId: Long,
    sessionPlayerIdByPlayerId: Map<Long, Long>,
  ): Map<Long, Int> {
    val playerIdBySessionPlayer = sessionPlayerIdByPlayerId.entries.associate { (p, s) -> s to p }
    val totals = sessionPlayerIdByPlayerId.keys.associateWith { 0 }.toMutableMap()
    scoreDao.getBySession(sessionId).forEach { entry ->
      val playerId = playerIdBySessionPlayer[entry.sessionPlayerId] ?: return@forEach
      totals[playerId] = (totals[playerId] ?: 0) + entry.points
    }
    penaltyDao.getBySession(sessionId).forEach { entry ->
      val playerId = playerIdBySessionPlayer[entry.sessionPlayerId] ?: return@forEach
      totals[playerId] = (totals[playerId] ?: 0) + entry.points
    }
    return totals
  }

  suspend fun finishGame(sessionId: Long) {
    sessionDao.finish(sessionId, System.currentTimeMillis())
  }

  suspend fun loadLatestActiveSnapshot(): KutSessionSnapshot? {
    val session = sessionDao.observeLatestActive(GAME_TYPE_KUT)
    var entity: GameSessionEntity? = null
    try {
      session.collect {
        entity = it
        throw SnapshotReady
      }
    } catch (e: SnapshotReady) {
      // İlk değeri alıp akışı bırakıyoruz.
    }
    return entity?.let { loadSnapshot(it.id) }
  }

  suspend fun loadSnapshot(sessionId: Long): KutSessionSnapshot? {
    val session = sessionDao.getById(sessionId) ?: return null
    if (session.gameType != GAME_TYPE_KUT) return null
    val config = decodeMeta(session.configJson)
    val seriesId = config["series"]?.toIntOrNull() ?: 1
    val mode = runCatching { KutMode.valueOf(config["mode"] ?: KutMode.SELECTABLE.name) }
      .getOrDefault(KutMode.SELECTABLE)
    val firstSpeaker = config["firstSpeaker"]?.toLongOrNull() ?: 0L
    val taskKeys =
      CustomSeriesRepository.decodeTaskKeys(config["tasks"] ?: "")
        .ifEmpty {
          com.nagerlabs.cetele.games.kut.KutSeriesRegistry.byId(seriesId).taskKeys
        }
    val customSeriesId = config["customSeries"]?.toLongOrNull()
    val customSeriesName = config["customName"]?.takeIf { it.isNotBlank() }

    val sessionPlayers = sessionDao.getPlayers(sessionId)
    val playersById = playerDao.getAllOnce().associateBy { it.id }
    val playersSeatOrder =
      sessionPlayers.mapNotNull { sp -> playersById[sp.playerId]?.toDomain() }
    val sessionPlayerIdByPlayerId = sessionPlayers.associate { it.playerId to it.id }
    val playerIdBySessionPlayer = sessionPlayers.associate { it.id to it.playerId }

    val scoresByRound = scoreDao.getBySession(sessionId).groupBy { it.roundId }
    val penaltiesByRound = penaltyDao.getBySession(sessionId).groupBy { it.roundId }

    val rounds =
      roundDao.getBySession(sessionId).map { round ->
        val meta = decodeMeta(round.metaJson)
        KutRoundInfo(
          roundId = round.id,
          roundIndex = round.roundIndex,
          taskKey = meta["task"] ?: "",
          speakerPlayerId = meta["speaker"]?.toLongOrNull() ?: firstSpeaker,
          scoresByPlayerId =
            (scoresByRound[round.id] ?: emptyList()).mapNotNull { entry ->
              val pid = playerIdBySessionPlayer[entry.sessionPlayerId] ?: return@mapNotNull null
              pid to entry.points
            }
              .toMap(),
          penalties = penaltiesByRound[round.id] ?: emptyList(),
        )
      }

    return KutSessionSnapshot(
      sessionId = sessionId,
      seriesId = seriesId,
      mode = mode,
      firstSpeakerPlayerId = firstSpeaker,
      playersSeatOrder = playersSeatOrder,
      sessionPlayerIdByPlayerId = sessionPlayerIdByPlayerId,
      rounds = rounds,
      taskKeys = taskKeys,
      customSeriesId = customSeriesId,
      customSeriesName = customSeriesName,
      // Eski oturum/yedeklerde anahtar yoksa eski davranış korunur (işler 50, bonus kapalı).
      islerPenaltyPoints =
        KutEngine.resolveIslerPenaltyPoints(config["islerPenalty"]?.toIntOrNull()),
      speakerBonusEnabled =
        KutEngine.resolveSpeakerBonusEnabled(config["speakerBonus"]?.toBooleanStrictOrNull()),
      speakerBonusPoints =
        KutEngine.resolveSpeakerBonusPoints(config["speakerBonusPoints"]?.toIntOrNull()),
    )
  }

  private object SnapshotReady : Exception()

  companion object {
    const val GAME_TYPE_KUT = "KUT"

    fun encodeMeta(values: Map<String, String>): String =
      values.entries.joinToString(";") { "${it.key}=${it.value}" }

    fun decodeMeta(raw: String): Map<String, String> {
      if (raw.isBlank() || raw == "{}") return emptyMap()
      return raw.split(";").mapNotNull { part ->
        val idx = part.indexOf('=')
        if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
      }
        .toMap()
    }
  }
}

private fun PlayerEntity.toDomain(): Player =
  Player(id = id, firstName = firstName, lastName = lastName, colorIndex = colorIndex, archived = archived)
