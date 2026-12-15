package com.kutamerikano.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.kutamerikano.app.core.data.KutRoundInfo
import com.kutamerikano.app.core.data.KutSessionSnapshot
import com.kutamerikano.app.core.data.GenericRoundInfo
import com.kutamerikano.app.core.data.GenericSessionSnapshot
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import java.io.File
import java.io.FileOutputStream

/** Sonuç ekranındaki skor tablosunu görsel olarak çizip WhatsApp/Instagram vb. ile paylaşır. */
fun shareScoreSnapshot(
  context: Context,
  snapshot: GenericSessionSnapshot,
) {
  shareSnapshot(context, snapshot.toGenericSnapshot())
}

fun shareScoreSnapshot(
  context: Context,
  snapshot: KutSessionSnapshot,
) {
  shareSnapshot(context, snapshot.toGenericSnapshot())
}

private fun shareSnapshot(context: Context, snapshot: GenericSessionSnapshot) {
  val bitmap = buildScoreBitmap(snapshot)
  val dir = context.cacheDir
  val file = File(dir, "score_${snapshot.sessionId}_${System.currentTimeMillis()}.png")
  try {
    FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    val uri: Uri =
      FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser =
      Intent.createChooser(intent, context.getString(com.kutamerikano.app.R.string.share_chooser_title))
        .apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    context.startActivity(chooser)
  } catch (_: Exception) {
    val text = buildScoreText(snapshot)
    val fallback =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
    runCatching {
      context.startActivity(Intent.createChooser(fallback, context.getString(com.kutamerikano.app.R.string.share_chooser_title)))
    }
  }
  // Dosya cache'te kalır; alıcı uygulama seçimi sırasında okuyabilsin diye silmiyoruz.
}

private fun buildScoreText(snapshot: GenericSessionSnapshot): String {
  val totals = snapshot.totalsByPlayerId
  val winners = GameDefinitions.winners(snapshot.gameType, snapshot.config, snapshot.playersSeatOrder.map { it.id }, totals)
  val ranking = GameDefinitions.ranking(snapshot.gameType, snapshot.config, snapshot.playersSeatOrder.map { it.id }, totals)
  val offset = startOffset(snapshot.gameType, snapshot.config)
  val title = snapshot.config["name"]?.takeIf { snapshot.gameType == GameType.CUSTOM } ?: snapshot.gameType.titleText()
  return buildString {
    appendLine(title)
    appendLine("────")
    ranking.forEach { playerId ->
      val name = snapshot.playersSeatOrder.firstOrNull { it.id == playerId }?.fullName ?: "?"
      val mark = if (playerId in winners) "🏆 " else ""
      appendLine("$mark$name · ${(totals[playerId] ?: 0) + offset}")
    }
  }
}

fun GenericSessionSnapshot.toGenericSnapshot(): GenericSessionSnapshot = this

fun KutSessionSnapshot.toGenericSnapshot(): GenericSessionSnapshot {
  val rounds = this.rounds.map { info ->
    GenericRoundInfo(
      roundId = info.roundId,
      roundIndex = info.roundIndex,
      meta = mapOf("task" to info.taskKey),
      scoresByPlayerId = info.scoresByPlayerId,
      penalties = info.penalties,
    )
  }
  return GenericSessionSnapshot(
    sessionId = sessionId,
    gameType = GameType.KUT,
    config = mapOf(
      "name" to (customSeriesName ?: seriesId.toString()),
      "mode" to mode.name,
    ),
    playersSeatOrder = playersSeatOrder,
    sessionPlayerIdByPlayerId = sessionPlayerIdByPlayerId,
    rounds = rounds,
    finishedAt = null,
  )
}

private fun startOffset(type: GameType, config: Map<String, String>): Int =
  if (type == GameType.OKEY_CLASSIC && config["endMode"] == "race") {
    -(config["endValue"]?.toIntOrNull() ?: 20)
  } else 0

private fun GameType.titleText(): String = when (this) {
  GameType.KUT -> "Amerikano (Küt)"
  GameType.KING -> "King"
  GameType.OKEY_101 -> "101 Okey"
  GameType.OKEY_CLASSIC -> "Klasik Okey"
  GameType.BATAK -> "Batak"
  GameType.PISTI -> "Pişti"
  GameType.TAVLA -> "Tavla"
  GameType.CUSTOM -> "Özel Oyun"
}

private fun buildScoreBitmap(snapshot: GenericSessionSnapshot): Bitmap {
  val players = snapshot.playersSeatOrder
  val totals = snapshot.totalsByPlayerId
  val winners =
    GameDefinitions.winners(snapshot.gameType, snapshot.config, players.map { it.id }, totals)
  val ranking =
    GameDefinitions.ranking(snapshot.gameType, snapshot.config, players.map { it.id }, totals)
  val offset = startOffset(snapshot.gameType, snapshot.config)
  val title =
    snapshot.config["name"]?.takeIf { snapshot.gameType == GameType.CUSTOM } ?: snapshot.gameType.titleText()

  val width = 1080
  val rowHeight = 120
  val height = 520 + rowHeight * ranking.size
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)

  val bg = Paint().apply { color = Color.parseColor("#0C1410"); textSize = 42f }
  canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

  val titlePaint = Paint().apply {
    color = Color.parseColor("#F3EBD3")
    textSize = 56f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }
  canvas.drawText(title, 60f, 130f, titlePaint)

  val headerPaint = Paint().apply {
    color = Color.parseColor("#E8C36A")
    textSize = 40f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }
  canvas.drawText("PUAN", 60f, 210f, headerPaint)
  canvas.drawText("SİTE", 900f, 210f, headerPaint)

  val rowPaint = Paint().apply { textSize = 44f; color = Color.WHITE }
  val winnerPaint = Paint().apply { textSize = 44f; color = Color.parseColor("#8AD8B4"); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
  val rankPaint = Paint().apply { textSize = 44f; color = Color.parseColor("#E8C36A"); typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }

  ranking.forEachIndexed { index, playerId ->
    val y = 300f + index * rowHeight.toFloat()
    val player = players.firstOrNull { it.id == playerId } ?: return@forEachIndexed
    val score = (totals[playerId] ?: 0) + offset
    val isWinner = playerId in winners
    val paint = if (isWinner) winnerPaint else rowPaint
    canvas.drawText((index + 1).toString(), 60f, y + 40f, rankPaint)
    canvas.drawText(player.fullName, 220f, y + 40f, paint)
    canvas.drawText(score.toString(), 900f, y + 40f, paint)
  }

  val footerPaint = Paint().apply {
    textSize = 32f
    color = Color.parseColor("#8AD8B4")
  }
  val footer = "Çetele · Skor Defteri v1.0.0"
  canvas.drawText(footer, 60f, height - 50f, footerPaint)

  return bitmap
}