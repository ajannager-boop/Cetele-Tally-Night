package com.kutamerikano.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.kutamerikano.app.MainActivity
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.AppDatabase
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.model.GameDefinitions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScoreWidgetProvider : AppWidgetProvider() {

  companion object {
    /**
     * Oyun bitince (ya da bitmiş oyun geri alınınca) widget'ları hemen
     * tazeler; periyodik onUpdate (30 dk) beklenmez. Widget yoksa no-op.
     */
    fun requestUpdate(context: Context) {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val ids =
        manager.getAppWidgetIds(ComponentName(appContext, ScoreWidgetProvider::class.java))
      if (ids.isEmpty()) return
      val intent =
        Intent(appContext, ScoreWidgetProvider::class.java).apply {
          action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
      appContext.sendBroadcast(intent)
    }
  }

  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = GenericGameRepository(AppDatabase.getInstance(context))
        val latest = repository.loadFinishedSnapshots().firstOrNull()
        // Widget'a dokununca uygulama açılır (kök görünüme PendingIntent).
        val openAppIntent =
          Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          }
        val openAppPendingIntent =
          PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        appWidgetIds.forEach { widgetId ->
          val views = RemoteViews(context.packageName, R.layout.widget_score)
          views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
          if (latest == null) {
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_no_game))
            views.setTextViewText(R.id.widget_winner, "")
            views.setTextViewText(R.id.widget_totals, "")
          } else {
            val totals = latest.totalsByPlayerId
            val winners =
              GameDefinitions.winners(
                latest.gameType,
                latest.config,
                latest.playersSeatOrder.map { it.id },
                totals,
              )
            val winnerNames =
              latest.playersSeatOrder.filter { it.id in winners }.joinToString(", ") { it.fullName }
            views.setTextViewText(R.id.widget_title, context.getString(latest.gameType.titleRes))
            views.setTextViewText(
              R.id.widget_winner,
              // Boş kazanan kümesi (101'de herkes eşit) beraberliktir.
              if (winners.isEmpty()) context.getString(R.string.kut_tie_title)
              else context.getString(R.string.widget_winner_format, winnerNames),
            )
            views.setTextViewText(
              R.id.widget_totals,
              latest.playersSeatOrder.joinToString("\n") { player ->
                "${player.fullName}: ${totals[player.id] ?: 0}"
              },
            )
          }
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } catch (_: Exception) {
        // Widget sessizce eski içeriği korur.
      } finally {
        pending.finish()
      }
    }
  }
}
