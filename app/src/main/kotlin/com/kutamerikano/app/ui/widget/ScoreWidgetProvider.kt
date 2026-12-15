package com.kutamerikano.app.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.kutamerikano.app.R
import com.kutamerikano.app.core.data.AppDatabase
import com.kutamerikano.app.core.data.GenericGameRepository
import com.kutamerikano.app.core.model.GameDefinitions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScoreWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = GenericGameRepository(AppDatabase.getInstance(context))
        val latest = repository.loadFinishedSnapshots().firstOrNull()
        appWidgetIds.forEach { widgetId ->
          val views = RemoteViews(context.packageName, R.layout.widget_score)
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
              context.getString(R.string.widget_winner_format, winnerNames),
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
