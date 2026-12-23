package com.nagerlabs.cetele.ui

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.nagerlabs.cetele.core.data.AppDatabase
import com.nagerlabs.cetele.core.data.BackupManager
import com.nagerlabs.cetele.core.data.CustomGameRepository
import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.model.GameType
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yedek dışa/içe aktarma ve Room migration kilitleri. Tümü bellek içi ya da
 * test uygulamasına ait geçici dosyada koşar; gerçek uygulama verisine
 * dokunulmaz.
 */
class BackupMigrationTest {

  /** İki oyuncu + bitmiş bir Tavla oyunu + bir özel oyun içeren DB kurar. */
  private suspend fun seed(db: AppDatabase) {
    val playerRepository = PlayerRepository(db.playerDao())
    val genericRepository = GenericGameRepository(db)
    val ahmet = playerRepository.addPlayer("Ahmet", "")
    val mehmet = playerRepository.addPlayer("Mehmet", "")
    val players =
      listOf(Player(id = ahmet, firstName = "Ahmet"), Player(id = mehmet, firstName = "Mehmet"))
    val (session, mapping) = genericRepository.createSession(GameType.TAVLA, players, emptyMap())
    val round = genericRepository.createRound(session, 1, emptyMap())
    genericRepository.saveScores(round, mapping, mapOf(ahmet to 5, mehmet to 3))
    genericRepository.finishGame(session)
    CustomGameRepository(db).create("Bizim Oyun", mapOf("minP" to "2", "maxP" to "4"))
  }

  @Test
  fun backup_roundTrip_preservesData() = runBlocking {
    val source = TestFixtures.inMemoryDb()
    seed(source)
    val json = BackupManager.exportJson(source)

    val target = TestFixtures.inMemoryDb()
    assertTrue(BackupManager.importJson(target, json))

    val players = target.playerDao().getAllOnce()
    assertEquals(listOf("Ahmet", "Mehmet"), players.map { it.firstName }.sorted())
    val finished = GenericGameRepository(target).loadFinishedSnapshots()
    assertEquals(1, finished.size)
    assertEquals(GameType.TAVLA, finished.single().gameType)
    assertEquals(setOf(5, 3), finished.single().totalsByPlayerId.values.toSet())
    val custom = CustomGameRepository(target).getById(1L)
    assertEquals("Bizim Oyun", custom?.name)
    source.close()
    target.close()
  }

  @Test
  fun backup_corruptFile_rejectedAndDataIntact() = runBlocking {
    val db = TestFixtures.inMemoryDb()
    seed(db)
    val valid = BackupManager.exportJson(db)

    // Bozuk JSON, yanlış uygulama, kesik dosya ve FK'sı bozuk yedek reddedilir.
    assertFalse(BackupManager.importJson(db, "bu json değil"))
    assertFalse(BackupManager.importJson(db, """{"app":"baska","version":1}"""))
    assertFalse(BackupManager.importJson(db, valid.take(valid.length / 2)))
    val brokenFk = JSONObject(valid)
    brokenFk
      .getJSONArray("sessionPlayers")
      .getJSONObject(0)
      .put("playerId", 999_999L)
    assertFalse(BackupManager.importJson(db, brokenFk.toString()))

    // Hiçbir deneme mevcut veriye dokunmadı.
    assertEquals(2, db.playerDao().getAllOnce().size)
    assertEquals(1, GenericGameRepository(db).loadFinishedSnapshots().size)
    db.close()
  }

  @Test
  fun backup_previewReportsDataCounts() = runBlocking {
    val db = TestFixtures.inMemoryDb()
    seed(db)

    val preview = BackupManager.previewJson(BackupManager.exportJson(db))

    assertEquals(BackupManager.BackupPreview(2, 1, 0, 1), preview)
    db.close()
  }

  @Test
  fun backup_oldFormatWithoutArchived_importsAsUnarchived() = runBlocking {
    val source = TestFixtures.inMemoryDb()
    seed(source)
    // archived alanı eklenmeden önceki yedek biçimi.
    val old = JSONObject(BackupManager.exportJson(source))
    val players = old.getJSONArray("players")
    for (i in 0 until players.length()) {
      players.getJSONObject(i).remove("archived")
    }

    val target = TestFixtures.inMemoryDb()
    assertTrue(BackupManager.importJson(target, old.toString()))
    val imported = target.playerDao().getAllOnce()
    assertEquals(2, imported.size)
    assertTrue(imported.none { it.archived })
    source.close()
    target.close()
  }

  @Test
  fun migration_v4toV5_preservesPlayersAndAddsArchived() {
    val context = TestFixtures.context
    val name = "migration-test-v4.db"
    context.deleteDatabase(name)
    // v4 şeması: v5 ile aynı, yalnızca players.archived yok
    // (app/schemas/.../5.json createSql'leri, players uyarlanmış).
    val v4Schema =
      listOf(
        "CREATE TABLE IF NOT EXISTS `players` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `firstName` TEXT NOT NULL, `lastName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `game_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameType` TEXT NOT NULL, `configJson` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `finishedAt` INTEGER)",
        "CREATE TABLE IF NOT EXISTS `session_players` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionId` INTEGER NOT NULL, `playerId` INTEGER NOT NULL, `seatOrder` INTEGER NOT NULL, `teamIndex` INTEGER, FOREIGN KEY(`sessionId`) REFERENCES `game_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`playerId`) REFERENCES `players`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_session_players_sessionId_playerId` ON `session_players` (`sessionId`, `playerId`)",
        "CREATE INDEX IF NOT EXISTS `index_session_players_playerId` ON `session_players` (`playerId`)",
        "CREATE TABLE IF NOT EXISTS `rounds` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionId` INTEGER NOT NULL, `roundIndex` INTEGER NOT NULL, `metaJson` TEXT NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`sessionId`) REFERENCES `game_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_rounds_sessionId_roundIndex` ON `rounds` (`sessionId`, `roundIndex`)",
        "CREATE TABLE IF NOT EXISTS `score_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `roundId` INTEGER NOT NULL, `sessionPlayerId` INTEGER NOT NULL, `points` INTEGER NOT NULL, `breakdownJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`sessionPlayerId`) REFERENCES `session_players`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_score_entries_roundId_sessionPlayerId` ON `score_entries` (`roundId`, `sessionPlayerId`)",
        "CREATE INDEX IF NOT EXISTS `index_score_entries_sessionPlayerId` ON `score_entries` (`sessionPlayerId`)",
        "CREATE TABLE IF NOT EXISTS `penalty_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `roundId` INTEGER NOT NULL, `sessionPlayerId` INTEGER NOT NULL, `typeKey` TEXT NOT NULL, `label` TEXT NOT NULL, `points` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`roundId`) REFERENCES `rounds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`sessionPlayerId`) REFERENCES `session_players`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_penalty_entries_roundId` ON `penalty_entries` (`roundId`)",
        "CREATE INDEX IF NOT EXISTS `index_penalty_entries_sessionPlayerId` ON `penalty_entries` (`sessionPlayerId`)",
        "CREATE TABLE IF NOT EXISTS `saved_squads` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `gameType` TEXT, `playerIdsJson` TEXT NOT NULL, `seatOrderJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `custom_series` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `taskKeysJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `custom_games` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `configJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `audit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionId` INTEGER NOT NULL, `roundIndex` INTEGER NOT NULL, `playerId` INTEGER NOT NULL, `field` TEXT NOT NULL, `oldPoints` INTEGER NOT NULL, `newPoints` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`sessionId`) REFERENCES `game_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_audit_logs_sessionId` ON `audit_logs` (`sessionId`)",
      )
    val file = context.getDatabasePath(name)
    file.parentFile?.mkdirs()
    SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
      v4Schema.forEach { raw.execSQL(it) }
      raw.execSQL(
        "INSERT INTO players (firstName, lastName, colorIndex, createdAt) VALUES ('Ahmet', '', 0, 1)"
      )
      raw.execSQL(
        "INSERT INTO players (firstName, lastName, colorIndex, createdAt) VALUES ('Mehmet', '', 1, 2)"
      )
      raw.version = 4
    }

    // Gerçek Room açılışı: migration koşar, şema doğrulanır.
    val db =
      Room.databaseBuilder(context, AppDatabase::class.java, name)
        .addMigrations(AppDatabase.MIGRATION_4_5)
        .allowMainThreadQueries()
        .build()
    try {
      val players = runBlocking { db.playerDao().getAllOnce() }
      assertEquals(listOf("Ahmet", "Mehmet"), players.map { it.firstName }.sorted())
      assertTrue(players.none { it.archived })
      // Yeni şemada yazma da çalışır (archived varsayılanı).
      runBlocking { PlayerRepository(db.playerDao()).addPlayer("Ayşe", "") }
      assertEquals(3, runBlocking { db.playerDao().getAllOnce() }.size)
    } finally {
      db.close()
      context.deleteDatabase(name)
    }
  }
}
