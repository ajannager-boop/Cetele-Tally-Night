package com.kutamerikano.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.genericgame.GenericResultContent
import org.junit.Rule
import org.junit.Test

/**
 * Sonuç ekranı regresyonları (Claude test bulguları A + D):
 * King erken bitiş, beraberlik başlığı ve eşli Batak takım kartları.
 */
class ResultContentUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun kingEarlyFinish_showsInfoNoteNotBalanceWarning() {
    // King yapan oyuncu (id=2) toplamda geride; kazanan yine o olmalı ve
    // denge uyarısı yerine erken bitiş bilgi metni görünmeli.
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.KING,
        config = mapOf(GameDefinitions.KEY_KING_MADE_WINNER to "2"),
        totals = mapOf(1L to -100, 2L to -500, 3L to -200, 4L to -300),
      )
    composeRule.setContent {
      TestTheme {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = true,
          onHome = {},
          onRematch = {},
        )
      }
    }

    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_winner_title)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.king_made_banner)).assertIsDisplayed()
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.king_early_finish_note))
      .assertIsDisplayed()
    // Kırmızı denge uyarısı erken bitişte çıkmamalı (toplam -1100, beklenen 0).
    composeRule
      .onNodeWithText(TestFixtures.string(R.string.king_sum_warn_format, 0, -1100))
      .assertDoesNotExist()
    composeRule.onNodeWithText("Mehmet").assertIsDisplayed()
  }

  @Test
  fun tie_showsTieTitle() {
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.PISTI,
        totals = mapOf(1L to 50, 2L to 50),
      )
    composeRule.setContent {
      TestTheme {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = false,
          onHome = {},
          onRematch = {},
        )
      }
    }

    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_tie_title)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_winner_title)).assertDoesNotExist()
  }

  @Test
  fun okey101AllEqual_showsTieTitleNotWinner() {
    // Takımsız 101, 202-202: winners() boş küme döner; başlık "Kazanan"
    // değil "Beraberlik" olmalı.
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.OKEY_101,
        config = mapOf("mode" to "single", "lossRule" to "last1"),
        totals = mapOf(1L to 202, 2L to 202),
      )
    composeRule.setContent {
      TestTheme {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = false,
          onHome = {},
          onRematch = {},
        )
      }
    }

    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_tie_title)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_winner_title)).assertDoesNotExist()
  }

  @Test
  fun pairedBatakTie_showsTieTitle() {
    // Eşli Batak takım toplamları eşit (75-75): iki takım da kazanan
    // kümesinde; başlık beraberlik olmalı.
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.BATAK,
        config = mapOf("mode" to "esli"),
        totals = mapOf(1L to 40, 2L to 40, 3L to 35, 4L to 35),
      )
    composeRule.setContent {
      TestTheme {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = false,
          onHome = {},
          onRematch = {},
        )
      }
    }

    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_tie_title)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.kut_winner_title)).assertDoesNotExist()
  }

  @Test
  fun pairedBatak_showsTeamCardsWithTeamTotals() {
    // Koltuk sırası 1,2,3,4: Takım 1 = 1+3 = 75, Takım 2 = 2+4 = 15.
    val snapshot =
      TestFixtures.snapshot(
        type = GameType.BATAK,
        config = mapOf("mode" to "esli"),
        totals = mapOf(1L to 40, 2L to 10, 3L to 35, 4L to 5),
      )
    composeRule.setContent {
      TestTheme {
        GenericResultContent(
          snapshot = snapshot,
          kingMade = false,
          onHome = {},
          onRematch = {},
        )
      }
    }

    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_team_a)).assertIsDisplayed()
    composeRule.onNodeWithText(TestFixtures.string(R.string.generic_team_b)).assertIsDisplayed()
    composeRule.onNodeWithText("75").assertIsDisplayed()
    composeRule.onNodeWithText("15").assertIsDisplayed()
  }
}
