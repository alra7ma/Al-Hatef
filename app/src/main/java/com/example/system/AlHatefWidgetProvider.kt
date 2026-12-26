package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class AlHatefWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_alhatef)

            views.setOnClickPendingIntent(
                R.id.widget_btn_keypad,
                createLaunchIntent(context, "KEYPAD", 101),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_recents,
                createLaunchIntent(context, "RECENTS", 102),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_emergency,
                createLaunchIntent(context, "EMERGENCY", 103),
            )

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun createLaunchIntent(context: Context, target: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_START_TARGET, target)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_START_TARGET = "alhatef_start_target"
    }
}
