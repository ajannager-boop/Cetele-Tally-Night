package com.kutamerikano.app.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
  // Oyuncu listesi ve kurulum seçimleri: arşivliler görünmez.
  @Query(
    "SELECT * FROM players WHERE archived = 0 " +
      "ORDER BY firstName COLLATE NOCASE, lastName COLLATE NOCASE"
  )
  fun observeAll(): Flow<List<PlayerEntity>>

  @Query("SELECT COUNT(*) FROM players WHERE archived = 0")
  fun observeCount(): Flow<Int>

  // Arşivliler dahil tüm oyuncular (geçmiş/istatistik/yedek için).
  @Query("SELECT * FROM players")
  suspend fun getAllOnce(): List<PlayerEntity>

  @Query("SELECT * FROM players WHERE id = :id")
  suspend fun getById(id: Long): PlayerEntity?

  @Insert
  suspend fun insert(player: PlayerEntity): Long

  @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
  suspend fun insertAll(players: List<PlayerEntity>)

  @Query("DELETE FROM players")
  suspend fun deleteAll()

  @Update
  suspend fun update(player: PlayerEntity)

  // Not: tek oyuncu silme yok; oyuncu kaldırma soft-delete (archived) ile yapılır.
}

@Database(
  entities = [
    PlayerEntity::class,
    GameSessionEntity::class,
    SessionPlayerEntity::class,
    RoundEntity::class,
    ScoreEntryEntity::class,
    PenaltyEntryEntity::class,
    SavedSquadEntity::class,
    CustomSeriesEntity::class,
    CustomGameEntity::class,
    AuditLogEntity::class,
  ],
  version = 5,
  exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun playerDao(): PlayerDao

  abstract fun gameSessionDao(): GameSessionDao

  abstract fun roundDao(): RoundDao

  abstract fun scoreEntryDao(): ScoreEntryDao

  abstract fun penaltyEntryDao(): PenaltyEntryDao

  abstract fun customSeriesDao(): CustomSeriesDao

  abstract fun customGameDao(): CustomGameDao

  abstract fun auditLogDao(): AuditLogDao

  companion object {
    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_series` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
              "`name` TEXT NOT NULL, `taskKeysJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
          )
        }
      }
    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `audit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
              "`sessionId` INTEGER NOT NULL, `roundIndex` INTEGER NOT NULL, `playerId` INTEGER NOT NULL, " +
              "`field` TEXT NOT NULL, `oldPoints` INTEGER NOT NULL, `newPoints` INTEGER NOT NULL, " +
              "`createdAt` INTEGER NOT NULL, " +
              "FOREIGN KEY(`sessionId`) REFERENCES `game_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_logs_sessionId` ON `audit_logs` (`sessionId`)")
        }
      }
    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_games` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
              "`name` TEXT NOT NULL, `configJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
          )
        }
      }
    // internal: migration instrumentation testinin gerçek Room açılışıyla kilitlemesi için.
    internal val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          // Soft-delete bayrağı; mevcut oyuncular arşivsiz başlar.
          db.execSQL("ALTER TABLE `players` ADD COLUMN `archived` INTEGER NOT NULL DEFAULT 0")
        }
      }
    @Volatile private var instance: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "kutamerikano.db",
          )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
          .build()
          .also { instance = it }
      }
  }
}
