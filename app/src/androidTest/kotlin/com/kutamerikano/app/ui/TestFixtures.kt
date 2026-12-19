package com.kutamerikano.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kutamerikano.app.core.data.AppDatabase
import com.kutamerikano.app.core.data.CustomGameRepository
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.data.GenericRoundInfo
import com.kutamerikano.app.core.data.GenericSessionSnapshot
import com.kutamerikano.app.core.data.Player
import com.kutamerikano.app.core.data.PlayerRepository
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.genericgame.GenericGameViewModel
import com.kutamerikano.app.ui.theme.KutAppTheme

/**
 * UI testleri için ortak kurulum.
 *
 * Testler gerçek bileşenleri sahte ama gerçekçi veriyle render eder; metinler
 * string kaynaklarından okunduğu için cihaz dili TR/EN olsa da çalışır.
 * Veritabanı gereken testler bellek içi (in-memory) Room kullanır; cihazdaki
 * gerçek uygulama verisine dokunulmaz.
 */
internal object TestFixtures {

  val context: Context get() = ApplicationProvider.getApplicationContext()

  fun string(resId: Int, vararg args: Any): String = context.getString(resId, *args)

  fun players(count: Int): List<Player> {
    val names = listOf("Ahmet", "Mehmet", "Ayşe", "Fatma", "Ali", "Zeynep")
    return (1..count).map { i ->
      Player(id = i.toLong(), firstName = names[(i - 1) % names.size], colorIndex = i - 1)
    }
  }

  /** Tek turda verilen toplamlarla bitmiş/active bir oturum anlık görüntüsü. */
  fun snapshot(
    type: GameType,
    config: Map<String, String> = emptyMap(),
    totals: Map<Long, Int>,
    playerCount: Int = totals.size,
    sessionId: Long = 1L,
  ): GenericSessionSnapshot {
    val players = players(playerCount)
    return GenericSessionSnapshot(
      sessionId = sessionId,
      gameType = type,
      config = config,
      playersSeatOrder = players,
      sessionPlayerIdByPlayerId = players.associate { it.id to it.id },
      rounds =
        listOf(
          GenericRoundInfo(
            roundId = 1L,
            roundIndex = 0,
            meta = emptyMap(),
            scoresByPlayerId = totals,
            penalties = emptyList(),
          )
        ),
      finishedAt = 1_700_000_000_000L,
    )
  }

  fun inMemoryDb(): AppDatabase =
    Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()

  fun viewModel(db: AppDatabase): GenericGameViewModel =
    GenericGameViewModel(
      playerRepository = PlayerRepository(db.playerDao()),
      genericRepository = GenericGameRepository(db),
      customGameRepository = CustomGameRepository(db),
    )
}

@Composable
internal fun TestTheme(content: @Composable () -> Unit) {
  KutAppTheme(darkTheme = true) { content() }
}
