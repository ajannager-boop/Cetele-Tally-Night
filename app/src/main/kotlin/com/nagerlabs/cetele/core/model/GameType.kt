package com.nagerlabs.cetele.core.model

import androidx.annotation.StringRes
import com.nagerlabs.cetele.R

enum class GameType(
  @param:StringRes val titleRes: Int,
  @param:StringRes val subtitleRes: Int,
  val available: Boolean,
) {
  KUT(R.string.game_kut, R.string.game_kut_sub, available = true),
  KING(R.string.game_king, R.string.game_king_sub, available = true),
  OKEY_101(R.string.game_101, R.string.game_101_sub, available = true),
  OKEY_CLASSIC(R.string.game_okey, R.string.game_okey_sub, available = true),
  BATAK(R.string.game_batak, R.string.game_batak_sub, available = true),
  PISTI(R.string.game_pisti, R.string.game_pisti_sub, available = true),
  TAVLA(R.string.game_tavla, R.string.game_tavla_sub, available = true),
  CUSTOM(R.string.game_custom, R.string.game_custom_sub, available = true),
}
