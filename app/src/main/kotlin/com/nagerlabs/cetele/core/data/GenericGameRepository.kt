package com.nagerlabs.cetele.core.data

import androidx.room.withTransaction
import com.nagerlabs.cetele.core.model.GameType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class GenericRoundInfo(
  val roundId: Long,
  val roundIndex: Int,
  val meta: Map<String, String>,
  val scoresByPlayerId: Map<Long, Int>,
  val penalties: List<PenaltyEntryEntity>,
)

data class GenericSessionSnapshot(
  val sessionId: Long,
  val gameType: GameType,
  val config: Map<String, String>,
  val playersSeatOrder: List<Player>,
  val sessionPlayerIdByPlayerId: Map<Long, Long>,
  val rounds: List<GenericRoundInfo>,
  val finishedAt: Long? = null,
) {
  /** Skor girilmiş (kaydedilmiş) turlar; ceza için açılmış skoruz tur el sayılmaz. */
  val scoredRounds: List<GenericRoundInfo>
    get() = rounds.filter { it.scoresByPlayerId.isNotEmpty() }

  val scoredRoundCount: Int
    get() = scoredRounds.size

  val totalsByPlayerId: Map<Long, Int>
    get() {
      val totals = playersSeatOrder.associate { it.id to 0 }.toMutableMap()
      rounds.forEach { round ->
        round.scoresByPlayerId.forEach { (playerId, points) ->
          totals[playerId] = (totals[playerId] ?: 0) + points
        }
        round.penalties.forEach { penalty ->
          val playerId =
            sessionPlayerIdByPlayerId.entries.firstOrNull { it.value == penalty.sessionPlayerId }?.key
          if (playerId != null) totals[playerId] = (totals[playerId] ?: 0) + penalty.points
        }
      }
      return totals
    }
}

data class ActiveGameSummary(
  val sessionId: Long,
  val gameType: GameType,
  val config: Map<String, String>,
  val createdAt: Long,
  val playersSeatOrder: List<Player>,
  val roundCount: Int,
)

/** Tüm jenerik oyunlar (King, Okeyler, Batak, Pişti, Tavla, Özel) için ortak repository. */
class GenericGameRepository(private val db: AppDatabase) {
  private val sessionDao = db.gameSessionDao()
  private val roundDao = db.roundDao()
  private val scoreDao = db.scoreEntryDao()
  private val penaltyDao = db.penaltyEntryDao()
  private val playerDao = db.playerDao()

  fun observeLatestActive(gameType: GameType): Flow<GameSessionEntity?> =
    sessionDao.observeLatestActive(gameType.name)

  fun observeLatestActiveAny(): Flow<GameSessionEntity?> = sessionDao.observeLatestActiveAny()

  /** En güncel (varsayılan 10) aktif oyun — Küt dahil tüm türler. */
  fun observeActiveSummaries(limit: Int = 10): Flow<List<ActiveGameSummary>> =
    sessionDao.observeActiveSummaryRows(limit).map { rows ->
      rows.groupBy { it.sessionId }.values.mapNotNull { sessionRows ->
        val first = sessionRows.first()
        val type = runCatching { GameType.valueOf(first.gameType) }.getOrNull() ?: return@mapNotNull null
        ActiveGameSummary(
          sessionId = first.sessionId,
          gameType = type,
          config = KutGameRepository.decodeMeta(first.configJson),
          createdAt = first.createdAt,
          playersSeatOrder =
            sessionRows.map { row ->
              Player(
                id = row.playerId,
                firstName = row.firstName,
                lastName = row.lastName,
                colorIndex = row.colorIndex,
                archived = row.archived,
              )
            },
          roundCount = first.roundCount,
        )
      }
    }

  /** Yarım oyunu kalıcı olarak siler (oturum + turlar + skorlar + cezalar). */
  suspend fun deleteSession(sessionId: Long) {
    db.withTransaction {
      db.penaltyEntryDao().deleteBySession(sessionId)
      scoreDao.deleteBySession(sessionId)
      roundDao.deleteBySession(sessionId)
      sessionDao.deletePlayersBySession(sessionId)
      sessionDao.deleteById(sessionId)
    }
  }

  fun observeFinished(): Flow<List<GameSessionEntity>> = sessionDao.observeFinished()

  suspend fun createSession(
    gameType: GameType,
    playersSeatOrder: List<Player>,
    config: Map<String, String>,
  ): Pair<Long, Map<Long, Long>> =
    db.withTransaction {
      val sessionId =
        sessionDao.insert(
          GameSessionEntity(
            gameType = gameType.name,
            configJson = KutGameRepository.encodeMeta(config),
            status = "ACTIVE",
          )
        )
      val entities =
        playersSeatOrder.mapIndexed { index, player ->
          SessionPlayerEntity(sessionId = sessionId, playerId = player.id, seatOrder = index)
        }
      val ids = sessionDao.insertPlayers(entities)
      val mapping = playersSeatOrder.map { it.id }.zip(ids).toMap()
      sessionId to mapping
    }

  suspend fun createRound(
    sessionId: Long,
    roundIndex: Int,
    meta: Map<String, String>,
  ): Long =
    roundDao.insert(
      RoundEntity(
        sessionId = sessionId,
        roundIndex = roundIndex,
        metaJson = KutGameRepository.encodeMeta(meta),
      )
    )

  suspend fun updateRoundMeta(roundId: Long, meta: Map<String, String>) {
    roundDao.updateMeta(roundId, KutGameRepository.encodeMeta(meta))
  }

  private val auditLogDao = db.auditLogDao()

  suspend fun getAuditLogs(sessionId: Long): List<AuditLogEntity> = auditLogDao.getBySession(sessionId)

  suspend fun exportBackupJson(): String = BackupManager.exportJson(db)

  fun previewBackupJson(text: String): BackupManager.BackupPreview? = BackupManager.previewJson(text)

  suspend fun importBackupJson(text: String): Boolean = BackupManager.importJson(db, text)

  fun observeAuditLogs(sessionId: Long): Flow<List<AuditLogEntity>> = auditLogDao.observeBySession(sessionId)

  /** Geçmiş el skorlarını düzenler; değişen her oyuncu için audit kaydı yazar. */
  suspend fun updateRoundScores(
    sessionId: Long,
    roundId: Long,
    roundIndex: Int,
    sessionPlayerIdByPlayerId: Map<Long, Long>,
    playersSeatOrder: List<Player>,
    newScoresByPlayerId: Map<Long, Int>,
  ) {
    // Skor güncellemeleri + audit kayıtları atomik: yarıda kesilirse el eski hâlinde kalır.
    db.withTransaction {
      val oldEntries = scoreDao.getByRound(roundId)
      val oldBySessionPlayerId = oldEntries.associate { it.sessionPlayerId to it.points }
      newScoresByPlayerId.forEach { (playerId, newPoints) ->
        val sessionPlayerId = sessionPlayerIdByPlayerId[playerId] ?: return@forEach
        scoreDao.deleteByRoundAndPlayer(roundId, sessionPlayerId)
        scoreDao.insert(
          ScoreEntryEntity(roundId = roundId, sessionPlayerId = sessionPlayerId, points = newPoints)
        )
        val oldPoints = oldBySessionPlayerId[sessionPlayerId] ?: 0
        if (oldPoints != newPoints) {
          auditLogDao.insert(
            AuditLogEntity(
              sessionId = sessionId,
              roundIndex = roundIndex,
              playerId = playerId,
              field = "score",
              oldPoints = oldPoints,
              newPoints = newPoints,
            )
          )
        }
      }
    }
  }

  suspend fun saveScores(
    roundId: Long,
    sessionPlayerIdByPlayerId: Map<Long, Long>,
    scoresByPlayerId: Map<Long, Int>,
  ) {
    db.withTransaction {
      scoresByPlayerId.forEach { (playerId, points) ->
        val sessionPlayerId = sessionPlayerIdByPlayerId[playerId] ?: return@forEach
        scoreDao.deleteByRoundAndPlayer(roundId, sessionPlayerId)
        scoreDao.insert(
          ScoreEntryEntity(roundId = roundId, sessionPlayerId = sessionPlayerId, points = points)
        )
      }
    }
  }

  suspend fun addPenalty(
    roundId: Long,
    sessionPlayerId: Long,
    typeKey: String,
    label: String,
    points: Int,
  ) {
    penaltyDao.insert(
      PenaltyEntryEntity(
        roundId = roundId,
        sessionPlayerId = sessionPlayerId,
        typeKey = typeKey,
        label = label,
        points = points,
      )
    )
  }

  suspend fun deletePenalty(id: Long) {
    penaltyDao.deleteById(id)
  }

  /** Turu; skorları ve cezalarıyla birlikte siler (geri al / el düzenleme altyapısı). */
  suspend fun deleteRound(roundId: Long) {
    db.withTransaction {
      penaltyDao.deleteByRound(roundId)
      scoreDao.deleteByRound(roundId)
      roundDao.deleteById(roundId)
    }
  }

  fun observePenalties(roundId: Long): Flow<List<PenaltyEntryEntity>> =
    penaltyDao.observeByRound(roundId)

  suspend fun totalsByPlayerId(
    sessionId: Long,
    sessionPlayerIdByPlayerId: Map<Long, Long>,
  ): Map<Long, Int> {
    val snapshot = loadSnapshot(sessionId) ?: return emptyMap()
    return snapshot.totalsByPlayerId
  }

  suspend fun finishGame(sessionId: Long) {
    sessionDao.finish(sessionId, System.currentTimeMillis())
  }

  /** Oturum config'ini günceller (örn. King Tek Başına kazananı meta'sı). */
  suspend fun updateSessionConfig(sessionId: Long, config: Map<String, String>) {
    sessionDao.updateConfig(sessionId, KutGameRepository.encodeMeta(config))
  }

  /** Biten oyunu geri açar (erken bitiş geri alındığında). */
  suspend fun reopenSession(sessionId: Long) {
    sessionDao.reopen(sessionId)
  }

  suspend fun loadSnapshot(sessionId: Long): GenericSessionSnapshot? {
    val session = sessionDao.getById(sessionId) ?: return null
    val gameType =
      runCatching { GameType.valueOf(session.gameType) }.getOrNull() ?: return null
    val config = KutGameRepository.decodeMeta(session.configJson)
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
        GenericRoundInfo(
          roundId = round.id,
          roundIndex = round.roundIndex,
          meta = KutGameRepository.decodeMeta(round.metaJson),
          scoresByPlayerId =
            (scoresByRound[round.id] ?: emptyList()).mapNotNull { entry ->
              val pid = playerIdBySessionPlayer[entry.sessionPlayerId] ?: return@mapNotNull null
              pid to entry.points
            }.toMap(),
          penalties = penaltiesByRound[round.id] ?: emptyList(),
        )
      }
    return GenericSessionSnapshot(
      sessionId = sessionId,
      gameType = gameType,
      config = config,
      playersSeatOrder = playersSeatOrder,
      sessionPlayerIdByPlayerId = sessionPlayerIdByPlayerId,
      rounds = rounds,
      finishedAt = session.finishedAt,
    )
  }

  suspend fun loadLatestActiveSnapshot(gameType: GameType): GenericSessionSnapshot? {
    val entity = sessionDao.observeLatestActive(gameType.name).first()
    return entity?.let { loadSnapshot(it.id) }
  }

  suspend fun loadFinishedSnapshots(): List<GenericSessionSnapshot> =
    sessionDao.getFinishedOnce().mapNotNull { loadSnapshot(it.id) }
}

private fun PlayerEntity.toDomain(): Player =
  Player(id = id, firstName = firstName, lastName = lastName, colorIndex = colorIndex, archived = archived)
