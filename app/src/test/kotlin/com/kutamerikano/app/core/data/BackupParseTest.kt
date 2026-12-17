package com.kutamerikano.app.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BackupManager.parseAndValidate testleri (gerçek org.json test
 * classpath'inde): bozuk dosya mevcut veriyi silmeden reddedilmeli.
 */
class BackupParseTest {

  private fun backupJson(
    version: String = "1",
    app: String = "\"cetele\"",
    players: String = """[{"id":1,"firstName":"Ali","lastName":"V","colorIndex":0,"createdAt":1}]""",
    extra: String = "",
  ): String =
    """
    {
      "version": $version,
      "app": $app,
      "players": $players,
      "sessions": [],
      "sessionPlayers": [],
      "rounds": [],
      "scores": [],
      "penalties": [],
      "customSeries": [],
      "customGames": [],
      "auditLogs": []
      $extra
    }
    """.trimIndent()

  @Test
  fun parse_acceptsOldFormatWithoutArchived() {
    val parsed = BackupManager.parseAndValidate(backupJson())
    assertNotNull(parsed)
    assertEquals(1, parsed!!.players.size)
    assertFalse(parsed.players[0].archived)
  }

  @Test
  fun parse_acceptsArchivedTrue() {
    val json =
      backupJson(
        players =
          """[{"id":1,"firstName":"Ali","createdAt":1,"archived":true}]"""
      )
    val parsed = BackupManager.parseAndValidate(json)
    assertNotNull(parsed)
    assertTrue(parsed!!.players[0].archived)
  }

  @Test
  fun parse_rejectsMalformedJson() {
    assertNull(BackupManager.parseAndValidate("bu json degil"))
    assertNull(BackupManager.parseAndValidate("{"))
    assertNull(BackupManager.parseAndValidate(""))
    assertNull(BackupManager.parseAndValidate("[]"))
  }

  @Test
  fun parse_rejectsWrongApp() {
    assertNull(BackupManager.parseAndValidate(backupJson(app = "\"baska\"")))
    assertNull(BackupManager.parseAndValidate(backupJson(app = "42")))
  }

  @Test
  fun parse_versionVariants() {
    assertNotNull(BackupManager.parseAndValidate(backupJson(version = "1")))
    assertNull(BackupManager.parseAndValidate(backupJson(version = "0")))
    assertNull(BackupManager.parseAndValidate(backupJson(version = "2")))
    assertNull(BackupManager.parseAndValidate(backupJson(version = "-1")))
    // Tip katılığı: sürüm string/ondalık olamaz.
    assertNull(BackupManager.parseAndValidate(backupJson(version = "\"1\"")))
    assertNull(BackupManager.parseAndValidate(backupJson(version = "1.0")))
  }

  @Test
  fun parse_rejectsMissingVersion() {
    val json = backupJson().replace("\"version\": 1,", "")
    assertNull(BackupManager.parseAndValidate(json))
  }

  @Test
  fun parse_rejectsMissingArray() {
    val json = backupJson().replace("\"scores\": [],", "")
    assertNull(BackupManager.parseAndValidate(json))
  }

  @Test
  fun parse_rejectsArrayOfWrongType() {
    val json = backupJson().replace("\"players\": [", "\"players\": {\"x\": [")
    assertNull(BackupManager.parseAndValidate(json))
    // Dizi elemanı obje değilse de reddedilir.
    assertNull(BackupManager.parseAndValidate(backupJson(players = "[42]")))
    assertNull(BackupManager.parseAndValidate(backupJson(players = "\"ali\"")))
  }

  @Test
  fun parse_typeStrictness() {
    // id string olamaz
    assertNull(
      BackupManager.parseAndValidate(
        backupJson(players = """[{"id":"1","firstName":"Ali"}]""")
      )
    )
    // firstName sayı olamaz
    assertNull(
      BackupManager.parseAndValidate(
        backupJson(players = """[{"id":1,"firstName":42}]""")
      )
    )
    // archived string olamaz
    assertNull(
      BackupManager.parseAndValidate(
        backupJson(players = """[{"id":1,"firstName":"Ali","archived":"evet"}]""")
      )
    )
    // createdAt ondalık olamaz
    assertNull(
      BackupManager.parseAndValidate(
        backupJson(players = """[{"id":1,"firstName":"Ali","createdAt":1.5}]""")
      )
    )
  }

  @Test
  fun parse_rejectsBrokenForeignKey() {
    val json =
      backupJson().replace(
        "\"sessionPlayers\": []",
        "\"sessionPlayers\": [{\"id\":9,\"sessionId\":7,\"playerId\":99,\"seatOrder\":0}]",
      )
    assertNull(BackupManager.parseAndValidate(json))
  }

  @Test
  fun parse_rejectsDeeplyNestedJsonWithoutCrashing() {
    val deep = "[".repeat(500) + "]".repeat(500)
    assertTrue(BackupManager.exceedsMaxDepth(deep))
    assertNull(BackupManager.parseAndValidate(deep))
    val deepObject = "{\"a\":".repeat(500) + "1" + "}".repeat(500)
    assertNull(BackupManager.parseAndValidate(deepObject))
  }

  @Test
  fun exceedsMaxDepth_ignoresBracketsInsideStrings() {
    val json = backupJson(
      players = """[{"id":1,"firstName":"[[[[[[[[[[","createdAt":1}]"""
    )
    assertFalse(BackupManager.exceedsMaxDepth(json))
    assertNotNull(BackupManager.parseAndValidate(json))
  }
}
