package com.kutamerikano.app.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class PlayerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val firstName: String,
  val lastName: String = "",
  val colorIndex: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  // Soft-delete: arşivli oyuncu listelerde/seçimlerde görünmez ama geçmiş
  // oyunlar, istatistikler ve profil korunur (CASCADE ile geçmiş bozulmaz).
  val archived: Boolean = false,
)

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val gameType: String,
  val configJson: String = "{}",
  val status: String = "ACTIVE",
  val createdAt: Long = System.currentTimeMillis(),
  val finishedAt: Long? = null,
)

@Entity(
  tableName = "session_players",
  foreignKeys = [
    ForeignKey(
      entity = GameSessionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PlayerEntity::class,
      parentColumns = ["id"],
      childColumns = ["playerId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["sessionId", "playerId"], unique = true),
    Index(value = ["playerId"]),
  ],
)
data class SessionPlayerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: Long,
  val playerId: Long,
  val seatOrder: Int,
  val teamIndex: Int? = null,
)

@Entity(
  tableName = "rounds",
  foreignKeys = [
    ForeignKey(
      entity = GameSessionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["sessionId", "roundIndex"], unique = true)],
)
data class RoundEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: Long,
  val roundIndex: Int,
  val metaJson: String = "{}",
  val note: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "score_entries",
  foreignKeys = [
    ForeignKey(
      entity = RoundEntity::class,
      parentColumns = ["id"],
      childColumns = ["roundId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = SessionPlayerEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionPlayerId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["roundId", "sessionPlayerId"], unique = true),
    Index(value = ["sessionPlayerId"]),
  ],
)
data class ScoreEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val roundId: Long,
  val sessionPlayerId: Long,
  val points: Int,
  val breakdownJson: String = "{}",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "penalty_entries",
  foreignKeys = [
    ForeignKey(
      entity = RoundEntity::class,
      parentColumns = ["id"],
      childColumns = ["roundId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = SessionPlayerEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionPlayerId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index(value = ["roundId"]), Index(value = ["sessionPlayerId"])],
)
data class PenaltyEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val roundId: Long,
  val sessionPlayerId: Long,
  val typeKey: String,
  val label: String,
  val points: Int,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_squads")
data class SavedSquadEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val gameType: String? = null,
  val playerIdsJson: String = "[]",
  val seatOrderJson: String = "[]",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_series")
data class CustomSeriesEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  // Virgülle ayrılmış kut task key'leri, seçili sırada
  val taskKeysJson: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "audit_logs",
  foreignKeys = [
    ForeignKey(
      entity = GameSessionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["sessionId"])],
)
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: Long,
  val roundIndex: Int,
  val playerId: Long,
  val field: String,
  val oldPoints: Int,
  val newPoints: Int,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_games")
data class CustomGameEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  // Oyun tanımı meta formatında (key=value;...) saklanır
  val configJson: String,
  val createdAt: Long = System.currentTimeMillis(),
)
