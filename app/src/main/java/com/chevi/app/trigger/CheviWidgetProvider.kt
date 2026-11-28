package com.chevi.app.trigger

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.chevi.app.R

/**
 * 1-tap home-screen widget ("Talk to Chevi") that launches Chevi's listening session.
 */
class CheviWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val intent = Intent(context, CheviAssistActivity::class.java)
            .putExtra(CheviAssistActivity.EXTRA_SOURCE, "widget")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pendingIntent = PendingIntent.getActivity(
            context,
            201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.chevi_widget)
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
