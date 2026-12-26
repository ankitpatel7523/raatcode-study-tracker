package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Home screen widget displaying streak days, today's 2h/4h study target progress,
 * 60-day Python progress, and a quick-launch "Start Padhai" button.
 */
class RaatCodeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val streakDays = prefs.getInt(KEY_STREAK, 0)
        val studiedMin = prefs.getInt(KEY_STUDIED_MIN, 0)
        val targetMin = prefs.getInt(KEY_TARGET_MIN, 120).coerceAtLeast(1)
        val pythonDone = prefs.getInt(KEY_PYTHON_DONE, 0)
        val pythonTotal = prefs.getInt(KEY_PYTHON_TOTAL, 60).coerceAtLeast(1)
        val penaltyActive = prefs.getBoolean(KEY_PENALTY, false)

        appWidgetIds.forEach { widgetId ->
            val views = buildRemoteViews(
                context = context,
                streakDays = streakDays,
                studiedMinutes = studiedMin,
                targetMinutes = targetMin,
                pythonDone = pythonDone,
                pythonTotal = pythonTotal,
                penaltyActive = penaltyActive
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        private const val PREFS_NAME = "raatcode_widget_prefs"
        private const val KEY_STREAK = "streak_days"
        private const val KEY_STUDIED_MIN = "studied_min"
        private const val KEY_TARGET_MIN = "target_min"
        private const val KEY_PYTHON_DONE = "python_done"
        private const val KEY_PYTHON_TOTAL = "python_total"
        private const val KEY_PENALTY = "penalty_active"

        fun updateWidget(
            context: Context,
            streakDays: Int,
            studiedMinutes: Int,
            targetMinutes: Int,
            pythonDone: Int,
            pythonTotal: Int,
            penaltyActive: Boolean
        ) {
            val appContext = context.applicationContext
            val safeTarget = targetMinutes.coerceAtLeast(1)
            val safePythonTotal = pythonTotal.coerceAtLeast(1)

            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_STREAK, streakDays)
                .putInt(KEY_STUDIED_MIN, studiedMinutes)
                .putInt(KEY_TARGET_MIN, safeTarget)
                .putInt(KEY_PYTHON_DONE, pythonDone)
                .putInt(KEY_PYTHON_TOTAL, safePythonTotal)
                .putBoolean(KEY_PENALTY, penaltyActive)
                .apply()

            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, RaatCodeWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val views = buildRemoteViews(
                context = appContext,
                streakDays = streakDays,
                studiedMinutes = studiedMinutes,
                targetMinutes = safeTarget,
                pythonDone = pythonDone,
                pythonTotal = safePythonTotal,
                penaltyActive = penaltyActive
            )
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildRemoteViews(
            context: Context,
            streakDays: Int,
            studiedMinutes: Int,
            targetMinutes: Int,
            pythonDone: Int,
            pythonTotal: Int,
            penaltyActive: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_raatcode)
            val percent = ((studiedMinutes * 100f) / targetMinutes).toInt().coerceIn(0, 100)
            val modeLabel = if (penaltyActive) "4h Penalty" else "2h Goal"

            views.setTextViewText(R.id.widget_title, "RaatCode • $modeLabel")
            views.setTextViewText(R.id.widget_streak, "${streakDays}d Streak")
            views.setTextViewText(
                R.id.widget_progress_text,
                "Aaj: ${formatCompact(studiedMinutes)} / ${formatCompact(targetMinutes)} ($percent%)"
            )
            views.setProgressBar(R.id.widget_progress_bar, 100, percent, false)
            views.setTextViewText(
                R.id.widget_python_text,
                "Python 60d: $pythonDone/$pythonTotal"
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                30022,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_start_button, pendingIntent)
            return views
        }

        private fun formatCompact(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h == 0 -> "${m}m"
                m == 0 -> "${h}h"
                else -> "${h}h ${m}m"
            }
        }
    }
}
