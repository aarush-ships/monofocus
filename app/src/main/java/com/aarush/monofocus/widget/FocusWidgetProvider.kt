package com.aarush.monofocus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aarush.monofocus.MainActivity
import com.aarush.monofocus.R

class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val statusLabel = prefs.getString(KEY_STATUS, DEFAULT_STATUS) ?: DEFAULT_STATUS
        val timeText = prefs.getString(KEY_TIME, DEFAULT_TIME) ?: DEFAULT_TIME
        val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)

        val views = buildRemoteViews(context, statusLabel, timeText, isRunning)
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        const val ACTION_QUICK_START = "com.aarush.monofocus.widget.ACTION_QUICK_START"

        private const val PREFS_NAME = "focus_widget_prefs"
        private const val KEY_STATUS = "status_label"
        private const val KEY_TIME = "time_text"
        private const val KEY_IS_RUNNING = "is_running"

        private const val DEFAULT_STATUS = "Focus Mode"
        private const val DEFAULT_TIME = "25:00"
        private const val LABEL_START = "Start"
        private const val LABEL_OPEN = "Open"
        private const val EXTRA_OPEN_TIMER = "open_timer"

        private const val REQUEST_OPEN_APP = 1001
        private const val REQUEST_QUICK_START = 1002

        fun refreshAll(
            context: Context,
            statusLabel: String,
            timeText: String,
            isRunning: Boolean
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATUS, statusLabel)
                .putString(KEY_TIME, timeText)
                .putBoolean(KEY_IS_RUNNING, isRunning)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FocusWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) return

            val views = buildRemoteViews(context, statusLabel, timeText, isRunning)
            widgetIds.forEach { appWidgetId ->
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            statusLabel: String,
            timeText: String,
            isRunning: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_focus_mode)
            views.setTextViewText(R.id.widget_status_text, statusLabel)
            views.setTextViewText(R.id.widget_time_text, timeText)
            views.setTextViewText(
                R.id.widget_action_btn,
                if (isRunning) LABEL_OPEN else LABEL_START
            )

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

            val quickStartIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_QUICK_START
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_TIMER, true)
            }
            val quickStartPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_QUICK_START,
                quickStartIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_action_btn, quickStartPendingIntent)

            return views
        }
    }
}
