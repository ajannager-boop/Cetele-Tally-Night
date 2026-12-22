package com.nagerlabs.cetele.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ActiveGameSummaryRow(
  val sessionId: Long,
  val gameType: String,
  val configJson: String,
  val createdAt: Long,
  val playerId: Long,
  val firstName: String,
  val lastName: String,
  val colorIndex: Int,
  val archived: Boolean,
  val seatOrder: Int,
  val roundCount: Int,
)

@Dao
interface GameSessionDao {
  @Insert suspend fun insert(session: GameSessionEntity): Long

  @Insert suspend fun insertPlayers(players: List<SessionPlayerEntity>): List<Long>

  @Query("SELECT * FROM game_sessions WHERE id = :id")
  suspend fun getById(id: Long): GameSessionEntity?

  @Query(
    "SELECT * FROM game_sessions WHERE gameType = :gameType AND status = 'ACTIVE' " +
      "ORDER BY createdAt DESC LIMIT 1"
  )
  fun observeLatestActive(gameType: String): Flow<GameSessionEntity?>

  @Query(
    "SELECT * FROM game_sessions WHERE status = 'ACTIVE' ORDER BY createdAt DESC LIMIT 1"
  )
  fun observeLatestActiveAny(): Flow<GameSessionEntity?>

  @Query(
    "SELECT * FROM game_sessions WHERE status = 'ACTIVE' ORDER BY createdAt DESC LIMIT :limit"
  )
  fun observeActiveAll(limit: Int): Flow<List<GameSessionEntity>>

  @Query(
    """
    SELECT
      gs.id AS sessionId,
      gs.gameType AS gameType,
      gs.configJson AS configJson,
      gs.createdAt AS createdAt,
      p.id AS playerId,
      p.firstName AS firstName,
      p.lastName AS lastName,
      p.colorIndex AS colorIndex,
      p.archived AS archived,
      sp.seatOrder AS seatOrder,
      COALESCE(round_counts.roundCount, 0) AS roundCount
    FROM game_sessions AS gs
    INNER JOIN session_players AS sp ON sp.sessionId = gs.id
    INNER JOIN players AS p ON p.id = sp.playerId
    LEFT JOIN (
      SELECT r.sessionId AS sessionId, COUNT(DISTINCT r.id) AS roundCount
      FROM rounds AS r
      INNER JOIN score_entries AS se ON se.roundId = r.id
      WHERE r.sessionId IN (
        SELECT id FROM game_sessions
        WHERE status = 'ACTIVE'
        ORDER BY createdAt DESC
        LIMIT :limit
      )
      GROUP BY r.sessionId
    ) AS round_counts ON round_counts.sessionId = gs.id
    WHERE gs.status = 'ACTIVE'
      AND gs.id IN (
        SELECT id FROM game_sessions
        WHERE status = 'ACTIVE'
        ORDER BY createdAt DESC
        LIMIT :limit
      )
    ORDER BY gs.createdAt DESC, sp.seatOrder ASC
    """
  )
  fun observeActiveSummaryRows(limit: Int): Flow<List<ActiveGameSummaryRow>>

  @Query("DELETE FROM session_players WHERE sessionId = :sessionId")
  suspend fun deletePlayersBySession(sessionId: Long)

  @Query("DELETE FROM game_sessions WHERE id = :sessionId")
  suspend fun deleteById(sessionId: Long)

  @Query("SELECT * FROM game_sessions WHERE status = 'FINISHED' ORDER BY finishedAt DESC")
  fun observeFinished(): Flow<List<GameSessionEntity>>

  @Query("SELECT * FROM game_sessions WHERE status = 'FINISHED' ORDER BY finishedAt DESC")
  suspend fun getFinishedOnce(): List<GameSessionEntity>

  @Query("SELECT * FROM session_players WHERE sessionId = :sessionId ORDER BY seatOrder")
  suspend fun getPlayers(sessionId: Long): List<SessionPlayerEntity>

  @Query("UPDATE game_sessions SET status = 'FINISHED', finishedAt = :finishedAt WHERE id = :id")
  suspend fun finish(id: Long, finishedAt: Long)

  @Query("UPDATE game_sessions SET configJson = :configJson WHERE id = :id")
  suspend fun updateConfig(id: Long, configJson: String)

  @Query("UPDATE game_sessions SET status = 'ACTIVE', finishedAt = NULL WHERE id = :id")
  suspend fun reopen(id: Long)

  @Query("SELECT * FROM game_sessions")
  suspend fun getAllOnce(): List<GameSessionEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(sessions: List<GameSessionEntity>)

  @Query("DELETE FROM game_sessions")
  suspend fun deleteAllSessions()

  @Query("SELECT * FROM session_players")
  suspend fun getAllPlayersOnce(): List<SessionPlayerEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAllPlayers(players: List<SessionPlayerEntity>)

  @Query("DELETE FROM session_players")
  suspend fun deleteAllPlayers()
}

@Dao
interface RoundDao {
  @Insert suspend fun insert(round: RoundEntity): Long

  @Query("SELECT * FROM rounds WHERE sessionId = :sessionId ORDER BY roundIndex")
  suspend fun getBySession(sessionId: Long): List<RoundEntity>

  @Query("UPDATE rounds SET metaJson = :metaJson WHERE id = :roundId")
  suspend fun updateMeta(roundId: Long, metaJson: String)

  @Query("DELETE FROM rounds WHERE sessionId = :sessionId")
  suspend fun deleteBySession(sessionId: Long)

  @Query("DELETE FROM rounds WHERE id = :roundId")
  suspend fun deleteById(roundId: Long)

  @Query("SELECT * FROM rounds WHERE id = :roundId")
  suspend fun getById(roundId: Long): RoundEntity?

  @Query("SELECT * FROM rounds")
  suspend fun getAllOnce(): List<RoundEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(rounds: List<RoundEntity>)

  @Query("DELETE FROM rounds")
  suspend fun deleteAll()
}

@Dao
interface ScoreEntryDao {
  @Insert suspend fun insert(entry: ScoreEntryEntity): Long

  @Query("DELETE FROM score_entries WHERE roundId = :roundId AND sessionPlayerId = :sessionPlayerId")
  suspend fun deleteByRoundAndPlayer(roundId: Long, sessionPlayerId: Long)

  @Query("SELECT * FROM score_entries WHERE roundId = :roundId")
  suspend fun getByRound(roundId: Long): List<ScoreEntryEntity>

  @Query("DELETE FROM score_entries WHERE roundId = :roundId")
  suspend fun deleteByRound(roundId: Long)

  @Query(
    "SELECT se.* FROM score_entries se INNER JOIN rounds r ON se.roundId = r.id " +
      "WHERE r.sessionId = :sessionId"
  )
  suspend fun getBySession(sessionId: Long): List<ScoreEntryEntity>

  @Query(
    "DELETE FROM score_entries WHERE roundId IN " +
      "(SELECT id FROM rounds WHERE sessionId = :sessionId)"
  )
  suspend fun deleteBySession(sessionId: Long)

  @Query("SELECT * FROM score_entries")
  suspend fun getAllOnce(): List<ScoreEntryEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<ScoreEntryEntity>)

  @Query("DELETE FROM score_entries")
  suspend fun deleteAll()
}

@Dao
interface PenaltyEntryDao {
  @Insert suspend fun insert(entry: PenaltyEntryEntity): Long

  @Query("DELETE FROM penalty_entries WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("SELECT * FROM penalty_entries WHERE roundId = :roundId ORDER BY createdAt")
  fun observeByRound(roundId: Long): Flow<List<PenaltyEntryEntity>>

  @Query("SELECT * FROM penalty_entries WHERE roundId = :roundId ORDER BY createdAt")
  suspend fun getByRound(roundId: Long): List<PenaltyEntryEntity>

  @Query("DELETE FROM penalty_entries WHERE roundId = :roundId")
  suspend fun deleteByRound(roundId: Long)

  @Query(
    "SELECT pe.* FROM penalty_entries pe INNER JOIN rounds r ON pe.roundId = r.id " +
      "WHERE r.sessionId = :sessionId"
  )
  suspend fun getBySession(sessionId: Long): List<PenaltyEntryEntity>

  @Query(
    "DELETE FROM penalty_entries WHERE roundId IN " +
      "(SELECT id FROM rounds WHERE sessionId = :sessionId)"
  )
  suspend fun deleteBySession(sessionId: Long)

  @Query("SELECT * FROM penalty_entries")
  suspend fun getAllOnce(): List<PenaltyEntryEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<PenaltyEntryEntity>)

  @Query("DELETE FROM penalty_entries")
  suspend fun deleteAll()
}

@Dao
interface AuditLogDao {
  @Insert suspend fun insert(entry: AuditLogEntity): Long

  @Query("SELECT * FROM audit_logs WHERE sessionId = :sessionId ORDER BY createdAt, id")
  fun observeBySession(sessionId: Long): Flow<List<AuditLogEntity>>

  @Query("SELECT * FROM audit_logs WHERE sessionId = :sessionId ORDER BY createdAt, id")
  suspend fun getBySession(sessionId: Long): List<AuditLogEntity>

  @Query("DELETE FROM audit_logs WHERE sessionId = :sessionId")
  suspend fun deleteBySession(sessionId: Long)

  @Query("SELECT * FROM audit_logs")
  suspend fun getAllOnce(): List<AuditLogEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<AuditLogEntity>)

  @Query("DELETE FROM audit_logs")
  suspend fun deleteAll()
}

@Dao
interface CustomSeriesDao {
  @Query("SELECT * FROM custom_series ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<CustomSeriesEntity>>

  @Query("SELECT * FROM custom_series WHERE id = :id")
  suspend fun getById(id: Long): CustomSeriesEntity?

  @Insert suspend fun insert(entity: CustomSeriesEntity): Long

  @Query("DELETE FROM custom_series WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("SELECT * FROM custom_series")
  suspend fun getAllOnce(): List<CustomSeriesEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<CustomSeriesEntity>)

  @Query("DELETE FROM custom_series")
  suspend fun deleteAll()
}

@Dao
interface CustomGameDao {
  @Query("SELECT * FROM custom_games ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<CustomGameEntity>>

  @Query("SELECT * FROM custom_games WHERE id = :id")
  suspend fun getById(id: Long): CustomGameEntity?

  @Insert suspend fun insert(entity: CustomGameEntity): Long

  @Query("DELETE FROM custom_games WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("SELECT * FROM custom_games")
  suspend fun getAllOnce(): List<CustomGameEntity>

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<CustomGameEntity>)

  @Query("DELETE FROM custom_games")
  suspend fun deleteAll()
}
