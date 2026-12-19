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
import com.kutamerikano.app.R
import com.kutamerikano.app.core.model.GameDefinitions
import com.kutamerikano.app.core.model.GameType
import java.text.DateFormat
import java.util.Date
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kazanan satırı: boş kazanan kümesi (örn. 101 Okey'de herkes eşit)
 * "Kazanan: " boşluğu yerine beraberlik gösterir. Saf fonksiyon (testli).
 */
internal fun shareWinnerLine(winnerNames: String, winnerFormat: String, tieText: String): String =
  if (winnerNames.isBlank()) tieText else String.format(winnerFormat, winnerNames)

/** Paylaşım sürerken ikinci dokunma ikinci seçici açmasın. */
private val shareInProgress = AtomicBoolean(false)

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
  if (!shareInProgress.compareAndSet(false, true)) return
  // Bitmap çizimi + PNG yazımı ana thread'i kilitlemesin: arka planda yapılır,
  // seçici ana thread'de açılır. Uygulama context'i kullanıldığı için
  // NEW_TASK bayrağı gerekir.
  val appContext = context.applicationContext
  CoroutineScope(Dispatchers.Default).launch {
    try {
      val intent =
        try {
          val bitmap = buildScoreBitmap(appContext, snapshot)
          // Görsel, FileProvider kapsamı dar tutulabilsin diye cache altında
          // yalnızca paylaşım için ayrılmış alt klasöre yazılır (file_paths.xml).
          val dir = File(appContext.cacheDir, "shared_scores").apply { mkdirs() }
          val file = File(dir, "score_${snapshot.sessionId}_${System.currentTimeMillis()}.png")
          FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
          val uri: Uri =
            FileProvider.getUriForFile(appContext, appContext.packageName + ".fileprovider", file)
          Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        } catch (_: Exception) {
          Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildScoreText(appContext, snapshot))
          }
        }
      val chooser =
        Intent.createChooser(intent, appContext.getString(R.string.share_chooser_title))
          .apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
          }
      withContext(Dispatchers.Main) {
        runCatching { appContext.startActivity(chooser) }
      }
      // Dosya cache'te kalır; alıcı uygulama seçimi sırasında okuyabilsin diye silmiyoruz.
    } finally {
      shareInProgress.set(false)
    }
  }
}

private fun buildScoreText(context: Context, snapshot: GenericSessionSnapshot): String {
  val totals = snapshot.totalsByPlayerId
  val winners = GameDefinitions.winners(snapshot.gameType, snapshot.config, snapshot.playersSeatOrder.map { it.id }, totals)
  val ranking = GameDefinitions.ranking(snapshot.gameType, snapshot.config, snapshot.playersSeatOrder.map { it.id }, totals)
  val offset = startOffset(snapshot.gameType, snapshot.config)
  val title = shareTitle(context, snapshot)
  val winnerNames =
    snapshot.playersSeatOrder.filter { it.id in winners }.joinToString(", ") { it.fullName }
  return buildString {
    appendLine(title)
    shareDateText(context, snapshot)?.let { appendLine(it) }
    appendLine(
      shareWinnerLine(
        winnerNames,
        context.getString(R.string.share_winner_format, "%1\$s"),
        context.getString(R.string.kut_tie_title),
      )
    )
    appendLine("────")
    ranking.forEach { playerId ->
      val name = snapshot.playersSeatOrder.firstOrNull { it.id == playerId }?.fullName ?: "?"
      val mark = if (playerId in winners) "🏆 " else ""
      appendLine("$mark$name · ${(totals[playerId] ?: 0) + offset}")
    }
  }
}

private fun shareTitle(context: Context, snapshot: GenericSessionSnapshot): String =
  snapshot.config["name"]?.takeIf { snapshot.gameType == GameType.CUSTOM && it.isNotBlank() }
    ?: context.getString(snapshot.gameType.titleRes)

/** Bitiş tarihi varsa onu, yoksa paylaşım anını uygulama diliyle yazar. */
private fun shareDateText(context: Context, snapshot: GenericSessionSnapshot): String? {
  val time = snapshot.finishedAt ?: System.currentTimeMillis()
  val locale = context.resources.configuration.locales[0]
  return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
    .format(Date(time))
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

private fun buildScoreBitmap(context: Context, snapshot: GenericSessionSnapshot): Bitmap {
  val players = snapshot.playersSeatOrder
  val totals = snapshot.totalsByPlayerId
  val winners =
    GameDefinitions.winners(snapshot.gameType, snapshot.config, players.map { it.id }, totals)
  val ranking =
    GameDefinitions.ranking(snapshot.gameType, snapshot.config, players.map { it.id }, totals)
  val offset = startOffset(snapshot.gameType, snapshot.config)
  val title = shareTitle(context, snapshot)
  val winnerNames =
    players.filter { it.id in winners }.joinToString(", ") { it.fullName }
  val dateText = shareDateText(context, snapshot)

  // Gece masası paleti
  val night = Color.parseColor("#06130B")
  val gold = Color.parseColor("#F2C14E")
  val cream = Color.parseColor("#FFF3E0")

  val width = 1080
  val rowHeight = 120
  val headerHeight = 400
  val height = headerHeight + rowHeight * ranking.size + 140
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)

  val bgPaint = Paint().apply { color = night }
  canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
  // Altın üst şerit
  val stripePaint = Paint().apply { color = gold }
  canvas.drawRect(0f, 0f, width.toFloat(), 14f, stripePaint)

  val titlePaint = Paint().apply {
    color = cream
    textSize = 60f
    isAntiAlias = true
    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
  }
  canvas.drawText(title, 60f, 120f, titlePaint)

  val metaPaint = Paint().apply {
    color = gold
    textSize = 40f
    isAntiAlias = true
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }
  var metaY = 190f
  canvas.drawText(
    "🏆 " +
      shareWinnerLine(
        winnerNames,
        context.getString(R.string.share_winner_format, "%1\$s"),
        context.getString(R.string.kut_tie_title),
      ),
    60f,
    metaY,
    metaPaint,
  )
  metaY += 58f
  dateText?.let {
    val datePaint = Paint().apply {
      color = cream
      alpha = 190
      textSize = 36f
      isAntiAlias = true
    }
    canvas.drawText(it, 60f, metaY, datePaint)
  }

  // Sütun başlıkları: solda oyuncu, sağda puan (satırlarla aynı hizada)
  val headerPaint = Paint().apply {
    color = gold
    textSize = 38f
    isAntiAlias = true
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }
  val headerY = headerHeight - 50f
  canvas.drawText(context.getString(R.string.share_column_player), 60f, headerY, headerPaint)
  val scoreHeader = context.getString(R.string.share_column_score)
  canvas.drawText(
    scoreHeader,
    width - 60f - headerPaint.measureText(scoreHeader),
    headerY,
    headerPaint,
  )
  val dividerPaint = Paint().apply { color = gold; alpha = 110; strokeWidth = 2f }
  canvas.drawLine(60f, headerHeight - 28f, width - 60f, headerHeight - 28f, dividerPaint)

  val rowPaint = Paint().apply { textSize = 46f; color = cream; isAntiAlias = true }
  val winnerPaint = Paint().apply {
    textSize = 46f
    color = gold
    isAntiAlias = true
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }
  val rankPaint = Paint().apply {
    textSize = 46f
    color = gold
    isAntiAlias = true
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }

  ranking.forEachIndexed { index, playerId ->
    val y = headerHeight + 60f + index * rowHeight.toFloat()
    val player = players.firstOrNull { it.id == playerId } ?: return@forEachIndexed
    val score = (totals[playerId] ?: 0) + offset
    val isWinner = playerId in winners
    val paint = if (isWinner) winnerPaint else rowPaint
    canvas.drawText((index + 1).toString(), 60f, y, rankPaint)
    val name = if (isWinner) "🏆 ${player.fullName}" else player.fullName
    canvas.drawText(name, 170f, y, paint)
    val scoreText = score.toString()
    canvas.drawText(scoreText, width - 60f - paint.measureText(scoreText), y, paint)
  }

  val footerPaint = Paint().apply {
    textSize = 34f
    color = gold
    isAntiAlias = true
  }
  canvas.drawText(context.getString(R.string.share_footer), 60f, height - 50f, footerPaint)

  return bitmap
}
