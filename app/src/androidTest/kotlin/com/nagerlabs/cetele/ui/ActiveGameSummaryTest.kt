package com.nagerlabs.cetele.ui

import com.nagerlabs.cetele.core.data.GenericGameRepository
import com.nagerlabs.cetele.core.data.ActiveGameSummary
import com.nagerlabs.cetele.core.data.Player
import com.nagerlabs.cetele.core.data.PlayerRepository
import com.nagerlabs.cetele.core.model.GameType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveGameSummaryTest {

  @Test
  fun summariesKeepSeatOrderAndRefreshWhenRoundIsScored() = runBlocking {
    val db = TestFixtures.inMemoryDb()
    val playerRepository = PlayerRepository(db.playerDao())
    val first = Player(id = playerRepository.addPlayer("First", ""), firstName = "First")
    val second = Player(id = playerRepository.addPlayer("Second", ""), firstName = "Second")
    val repository = GenericGameRepository(db)
    val emissions = Channel<List<ActiveGameSummary>>(Channel.UNLIMITED)
    val collector = launch {
      repository.observeActiveSummaries().collect { emissions.send(it) }
    }

    try {
      assertTrue(withTimeout(5_000) { emissions.receive() }.isEmpty())
      val (sessionId, mapping) = repository.createSession(GameType.TAVLA, listOf(second, first), emptyMap())
      val initial =
        withTimeout(5_000) {
          while (true) {
            val summary = emissions.receive().singleOrNull()
            if (summary != null) return@withTimeout summary
          }
          error("unreachable")
        }
      assertEquals(listOf(second.id, first.id), initial.playersSeatOrder.map { it.id })
      assertEquals(0, initial.roundCount)

      val roundId = repository.createRound(sessionId, 1, emptyMap())
      repository.saveScores(roundId, mapping, mapOf(second.id to 3, first.id to 5))
      val updated =
        withTimeout(5_000) {
          while (true) {
            val summary = emissions.receive().singleOrNull()
            if (summary?.roundCount == 1) return@withTimeout summary
          }
          error("unreachable")
        }
      assertEquals(sessionId, updated.sessionId)
      assertEquals(1, updated.roundCount)
    } finally {
      collector.cancel()
      emissions.close()
      db.close()
    }
  }
}
