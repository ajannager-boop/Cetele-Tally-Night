package com.kutamerikano.app.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Yedek doğrulamasının saf (JSON'suz) kısmı: benzersizlik + FK tutarlılığı.
 * Ayrıştırma/tip kontrolleri org.json gerektirdiği için cihazda çalışır;
 * buradaki kontroller bozuk yedeğin mevcut veriyi silmesini engelleyen
 * ikinci savunma hattıdır.
 */
class BackupValidationTest {

  private fun validBackup(): BackupManager.ParsedBackup =
    BackupManager.ParsedBackup(
      players =
        listOf(
          PlayerEntity(id = 1, firstName = "Ali", createdAt = 1),
          PlayerEntity(id = 2, firstName = "Veli", createdAt = 1, archived = true),
        ),
      sessions =
        listOf(
          GameSessionEntity(id = 10, gameType = "PISTI", status = "FINISHED", createdAt = 1, finishedAt = 2)
        ),
      sessionPlayers =
        listOf(
          SessionPlayerEntity(id = 100, sessionId = 10, playerId = 1, seatOrder = 0),
          SessionPlayerEntity(id = 101, sessionId = 10, playerId = 2, seatOrder = 1),
        ),
      rounds = listOf(RoundEntity(id = 1000, sessionId = 10, roundIndex = 0, createdAt = 1)),
      scores =
        listOf(
          ScoreEntryEntity(id = 1, roundId = 1000, sessionPlayerId = 100, points = 50, createdAt = 1, updatedAt = 1),
          ScoreEntryEntity(id = 2, roundId = 1000, sessionPlayerId = 101, points = 30, createdAt = 1, updatedAt = 1),
        ),
      penalties =
        listOf(
          PenaltyEntryEntity(id = 1, roundId = 1000, sessionPlayerId = 100, typeKey = "x", label = "X", points = 10, createdAt = 1)
        ),
      customSeries = listOf(CustomSeriesEntity(id = 1, name = "Seri", taskKeysJson = "a,b", createdAt = 1)),
      customGames = listOf(CustomGameEntity(id = 1, name = "Oyun", configJson = "k=v", createdAt = 1)),
      auditLogs =
        listOf(
          AuditLogEntity(id = 1, sessionId = 10, roundIndex = 0, playerId = 1, field = "score", oldPoints = 40, newPoints = 50, createdAt = 1)
        ),
    )

  @Test
  fun validate_acceptsConsistentBackup() {
    assertTrue(BackupManager.validate(validBackup()))
  }

  @Test
  fun validate_acceptsEmptyBackup() {
    val empty =
      BackupManager.ParsedBackup(
        players = emptyList(),
        sessions = emptyList(),
        sessionPlayers = emptyList(),
        rounds = emptyList(),
        scores = emptyList(),
        penalties = emptyList(),
        customSeries = emptyList(),
        customGames = emptyList(),
        auditLogs = emptyList(),
      )
    assertTrue(BackupManager.validate(empty))
  }

  @Test
  fun validate_rejectsDuplicateIds() {
    val b = validBackup().copy(
      players = validBackup().players + PlayerEntity(id = 1, firstName = "Kopya", createdAt = 1)
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsNonPositiveIds() {
    val b = validBackup().copy(
      players = listOf(PlayerEntity(id = 0, firstName = "Sıfır", createdAt = 1))
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsSessionPlayerWithUnknownPlayer() {
    val b = validBackup().copy(
      sessionPlayers =
        listOf(SessionPlayerEntity(id = 100, sessionId = 10, playerId = 999, seatOrder = 0))
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsRoundWithUnknownSession() {
    val b = validBackup().copy(
      rounds = listOf(RoundEntity(id = 1000, sessionId = 999, roundIndex = 0, createdAt = 1))
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsScoreWithUnknownRound() {
    val b = validBackup().copy(
      scores =
        listOf(ScoreEntryEntity(id = 1, roundId = 999, sessionPlayerId = 100, points = 1, createdAt = 1, updatedAt = 1))
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsScoreFromAnotherSession() {
    // Tur başka oturumda, oyuncu bu oturumda: FK'lar tek tek geçerli ama
    // çapraz tutarlılık bozuk.
    val base = validBackup()
    val b = base.copy(
      sessions = base.sessions + GameSessionEntity(id = 11, gameType = "PISTI", createdAt = 1),
      rounds = base.rounds + RoundEntity(id = 1001, sessionId = 11, roundIndex = 0, createdAt = 1),
      scores =
        listOf(ScoreEntryEntity(id = 9, roundId = 1001, sessionPlayerId = 100, points = 1, createdAt = 1, updatedAt = 1)),
    )
    assertFalse(BackupManager.validate(b))
  }

  @Test
  fun validate_rejectsDuplicateSeatAndRoundIndex() {
    val base = validBackup()
    val dupSeat = base.copy(
      sessionPlayers =
        listOf(
          SessionPlayerEntity(id = 100, sessionId = 10, playerId = 1, seatOrder = 0),
          SessionPlayerEntity(id = 101, sessionId = 10, playerId = 2, seatOrder = 0),
        )
    )
    assertFalse(BackupManager.validate(dupSeat))
    val dupRound = base.copy(
      rounds =
        listOf(
          RoundEntity(id = 1000, sessionId = 10, roundIndex = 0, createdAt = 1),
          RoundEntity(id = 1001, sessionId = 10, roundIndex = 0, createdAt = 1),
        )
    )
    assertFalse(BackupManager.validate(dupRound))
  }

  @Test
  fun validate_rejectsBadStatusAndBlankNames() {
    val base = validBackup()
    assertFalse(
      BackupManager.validate(
        base.copy(sessions = listOf(GameSessionEntity(id = 10, gameType = "PISTI", status = "BOZUK", createdAt = 1)))
      )
    )
    assertFalse(
      BackupManager.validate(
        base.copy(players = listOf(PlayerEntity(id = 1, firstName = " ", createdAt = 1)))
      )
    )
  }
}
