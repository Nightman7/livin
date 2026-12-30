package com.morningos.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.Keep
import com.morningos.app.MainActivity
import com.morningos.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object LivinWidgetUpdater {
    const val EXTRA_WIDGET_TARGET = "livin_widget_target"
    const val ACTION_REFRESH_SCREEN_TIME = "com.morningos.app.widget.ACTION_REFRESH_SCREEN_TIME"
    const val ACTION_TOGGLE_TASK = "com.morningos.app.widget.ACTION_TOGGLE_TASK"
    const val EXTRA_TASK_ID = "task_id"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAll(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            runCatching {
                val manager = AppWidgetManager.getInstance(appCtx)
                val snap = LivinWidgetData.loadSnapshot(appCtx)
                pushWins(appCtx, manager, snap)
                pushScreenTime(appCtx, manager, snap)
                pushTopThree(appCtx, manager, snap)
                pushDailyProgress(appCtx, manager, snap)
                pushQuickStrip(appCtx, manager, snap)
            }
        }
    }

    internal fun launchAppIntent(context: Context, target: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_TARGET, target)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun pushWins(context: Context, manager: AppWidgetManager, snap: WidgetSnapshot) {
        val ids = manager.getAppWidgetIds(ComponentName(context, WinsGridWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val bmp = LivinWidgetRenderer.renderWinsGrid(context, snap)
        val views = RemoteViews(context.packageName, R.layout.widget_wins).apply {
            setImageViewBitmap(R.id.widget_image, bmp)
            setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, "insights", 1001))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    internal fun pushScreenTime(context: Context, manager: AppWidgetManager, snap: WidgetSnapshot) {
        val ids = manager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val bmp = LivinWidgetRenderer.renderScreenTime(context, snap)
        val refreshIntent = Intent(context, ScreenTimeWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_SCREEN_TIME
        }
        val refreshPi = PendingIntent.getBroadcast(
            context,
            1002,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val views = RemoteViews(context.packageName, R.layout.widget_screen_time).apply {
            setImageViewBitmap(R.id.widget_image, bmp)
            setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, "wellbeing", 1003))
            setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    internal fun pushTopThree(context: Context, manager: AppWidgetManager, snap: WidgetSnapshot) {
        val ids = manager.getAppWidgetIds(ComponentName(context, TopThreeWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val bmp = LivinWidgetRenderer.renderTopThree(context, snap)
        val rowViewIds = listOf(R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2)
        val views = RemoteViews(context.packageName, R.layout.widget_top_three).apply {
            setImageViewBitmap(R.id.widget_image, bmp)
            setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, "tasks", 1010))
            if (snap.topThreeTasks.isEmpty()) {
                rowViewIds.forEach { id ->
                    setOnClickPendingIntent(id, launchAppIntent(context, "tasks", 1010))
                }
            } else {
                rowViewIds.forEachIndexed { idx, viewId ->
                    val task = snap.topThreeTasks.getOrNull(idx)
                    if (task != null) {
                        val toggleIntent = Intent(context, TopThreeWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE_TASK
                            putExtra(EXTRA_TASK_ID, task.id)
                        }
                        val pi = PendingIntent.getBroadcast(
                            context,
                            2000 + idx,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        setOnClickPendingIntent(viewId, pi)
                    } else {
                        setOnClickPendingIntent(viewId, launchAppIntent(context, "tasks", 1010))
                    }
                }
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    internal fun pushDailyProgress(context: Context, manager: AppWidgetManager, snap: WidgetSnapshot) {
        val ids = manager.getAppWidgetIds(ComponentName(context, DailyProgressWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val bmp = LivinWidgetRenderer.renderDailyProgress(context, snap)
        val views = RemoteViews(context.packageName, R.layout.widget_daily_progress).apply {
            setImageViewBitmap(R.id.widget_image, bmp)
            setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, "focus", 1020))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    internal fun pushQuickStrip(context: Context, manager: AppWidgetManager, snap: WidgetSnapshot) {
        val ids = manager.getAppWidgetIds(ComponentName(context, QuickStripWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val bmp = LivinWidgetRenderer.renderQuickStrip(context, snap)
        val views = RemoteViews(context.packageName, R.layout.widget_quick_strip).apply {
            setImageViewBitmap(R.id.widget_image, bmp)
            setOnClickPendingIntent(R.id.widget_action_task, launchAppIntent(context, "quick_task", 1030))
            setOnClickPendingIntent(R.id.widget_action_focus, launchAppIntent(context, "focus", 1031))
            setOnClickPendingIntent(R.id.widget_action_write, launchAppIntent(context, "journal_write", 1032))
            setOnClickPendingIntent(R.id.widget_action_mood, launchAppIntent(context, "mood", 1033))
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}

@Keep
class WinsGridWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        LivinWidgetUpdater.updateAll(context)
    }
}

@Keep
class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        LivinWidgetUpdater.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == LivinWidgetUpdater.ACTION_REFRESH_SCREEN_TIME) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val manager = AppWidgetManager.getInstance(context)
                    val snap = LivinWidgetData.loadSnapshot(context)
                    LivinWidgetUpdater.pushScreenTime(context, manager, snap)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

@Keep
class TopThreeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        LivinWidgetUpdater.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == LivinWidgetUpdater.ACTION_TOGGLE_TASK) {
            val taskId = intent.getStringExtra(LivinWidgetUpdater.EXTRA_TASK_ID) ?: return
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    LivinWidgetData.toggleTaskFromWidget(context, taskId)
                    val manager = AppWidgetManager.getInstance(context)
                    val snap = LivinWidgetData.loadSnapshot(context)
                    LivinWidgetUpdater.pushTopThree(context, manager, snap)
                    LivinWidgetUpdater.pushDailyProgress(context, manager, snap)
                    LivinWidgetUpdater.pushWins(context, manager, snap)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

@Keep
class DailyProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        LivinWidgetUpdater.updateAll(context)
    }
}

@Keep
class QuickStripWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        LivinWidgetUpdater.updateAll(context)
    }
}
