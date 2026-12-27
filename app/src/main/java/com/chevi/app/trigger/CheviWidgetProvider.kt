package com.chevi.app.trigger

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.chevi.app.R
import com.chevi.app.ui.MainActivity

/**
 * Compact 3-action home-screen widget (Talk · Live · Catch-Up) for 1-tap earbud control.
 */
class CheviWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val talkIntent = Intent(context, CheviAssistActivity::class.java)
            .putExtra(CheviAssistActivity.EXTRA_SOURCE, "widget")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val talkPi = PendingIntent.getActivity(
            context,
            201,
            talkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val liveIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_SHORTCUT_ACTION, "live_call")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val livePi = PendingIntent.getActivity(
            context,
            202,
            liveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val catchUpIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_SHORTCUT_ACTION, "catch_up")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val catchUpPi = PendingIntent.getActivity(
            context,
            203,
            catchUpIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.chevi_widget)
            views.setOnClickPendingIntent(R.id.widget_btn_talk, talkPi)
            views.setOnClickPendingIntent(R.id.widget_btn_live, livePi)
            views.setOnClickPendingIntent(R.id.widget_btn_catchup, catchUpPi)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
