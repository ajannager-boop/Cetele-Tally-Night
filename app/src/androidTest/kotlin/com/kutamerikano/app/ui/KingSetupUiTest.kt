package com.kutamerikano.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameType
import com.kutamerikano.app.ui.genericgame.GenericOptions
import org.junit.Rule
import org.junit.Test

/**
 * Regresyon: King Made Rule seçenekleri yatay kaydırılabilir satırda kırpılıyor,
 * varsayılan seçenek (ignored) ekran dışında kalıyordu. FlowRow sonrası üç
 * seçenek de görünür olmalı.
 */
class KingSetupUiTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun kingMadeRuleOptions_allVisible() {
    composeRule.setContent {
      TestTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          GenericOptions(type = GameType.KING, config = emptyMap(), onChange = { _, _ -> })
        }
      }
    }

    listOf(
        R.string.king_made_celebrate,
        R.string.king_made_counted,
        R.string.king_made_ignored,
      )
      .forEach { resId ->
        composeRule
          .onNodeWithText(TestFixtures.string(resId))
          .performScrollTo()
          .assertIsDisplayed()
      }
  }
}
