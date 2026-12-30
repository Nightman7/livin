package com.morningos.app.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.morningos.app.MorningOSApplication
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.notifications.MorningOSNotifications
import com.morningos.app.wellbeing.UsageStatsHelper
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object WorkScheduler {
    private const val WORK_WELLBEING = "morningos_wellbeing_monitor"
    private const val WORK_REMINDERS = "morningos_smart_reminders"

    fun scheduleAll(context: Context) {
        val wm = WorkManager.getInstance(context)

        val wellbeingReq = PeriodicWorkRequestBuilder<WellbeingMonitorWorker>(20, TimeUnit.MINUTES).build()
        wm.enqueueUniquePeriodicWork(WORK_WELLBEING, ExistingPeriodicWorkPolicy.KEEP, wellbeingReq)

        val reminderReq = PeriodicWorkRequestBuilder<SmartReminderWorker>(1, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(WORK_REMINDERS, ExistingPeriodicWorkPolicy.KEEP, reminderReq)
    }
}

class WellbeingMonitorWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? MorningOSApplication ?: return Result.success()
        val prefs = app.container.preferences.preferences.first()
        if (!UsageStatsHelper.hasUsageAccess(applicationContext)) return Result.success()

        val db = app.container.database
        val today = AnalyticsEngine.todayEpochDay()
        val overrides = db.wellbeingDao().getCategoryOverridesSync()
            .associate { it.packageName to com.morningos.app.data.local.AppCategory.fromName(it.category) }
        val notifEnabled = com.morningos.app.wellbeing.MorningNotificationCounterService.isNotificationAccessEnabled(applicationContext)
        val notifCount = if (notifEnabled) db.wellbeingDao().countNotificationsForDay(today) else null

        val result = com.morningos.app.wellbeing.ScreenTimeEngine.queryDaySnapshot(
            context = applicationContext,
            epochDay = today,
            overrides = overrides,
            notificationCount = notifCount
        ) ?: return Result.success()

        db.wellbeingDao().upsertDailySnapshot(result.daySnapshot)
        if (result.appSnapshots.isNotEmpty()) {
            db.wellbeingDao().upsertAppSnapshots(result.appSnapshots)
        }
        if (result.legacyRecords.isNotEmpty()) {
            db.wellbeingDao().upsertScreenTimeRecords(result.legacyRecords)
        }
        db.wellbeingDao().pruneOldNotificationMeta(today - 35)

        if (prefs.notificationsEnabled && prefs.wellbeingAlertsEnabled) {
            val rules = db.wellbeingDao().getBlockedAppsSync()
                .filter { it.isEnabled }
            for (rule in rules) {
                val usage = result.legacyRecords.firstOrNull { it.packageName == rule.packageName }?.usageMinutes ?: 0
                if (usage >= rule.dailyLimitMinutes) {
                    MorningOSNotifications.showScrollTaxAlert(
                        applicationContext,
                        rule.appName,
                        usage,
                        rule.dailyLimitMinutes
                    )
                    break // Avoid spammy multiple alerts
                }
            }
        }
        return Result.success()
    }
}

class SmartReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? MorningOSApplication ?: return Result.success()
        val prefs = app.container.preferences.preferences.first()
        if (!prefs.notificationsEnabled || !prefs.smartRemindersEnabled) return Result.success()

        val nowMins = LocalTime.now().hour * 60 + LocalTime.now().minute
        val today = AnalyticsEngine.todayEpochDay()
        val db = app.container.database

        // Morning protocol gentle reminder within a 60-minute window
        val morningDiff = nowMins - prefs.morningReminderMinutes
        if (morningDiff in 0..59) {
            val steps = db.morningDao().observeSteps().first()
            val done = db.morningDao().observeCompletionsForDay(today).first()
            if (steps.isNotEmpty() && done.size < steps.size) {
                MorningOSNotifications.showSimple(
                    applicationContext,
                    MorningOSNotifications.CHANNEL_ROUTINE,
                    MorningOSNotifications.NOTIF_ID_ROUTINE,
                    "Morning Protocol",
                    "${steps.size - done.size} step${if (steps.size - done.size == 1) "" else "s"} left. Protect the first hour."
                )
            }
        }

        // Single restrained evening check-in (7 PM hour) if top priorities are still open
        if (LocalTime.now().hour == 19) {
            val tasks = db.taskDao().observeTasksForDay(today).first()
            val openTop = tasks.count { it.isTopThree && !it.isCompleted }
            if (openTop > 0) {
                MorningOSNotifications.showSimple(
                    applicationContext,
                    MorningOSNotifications.CHANNEL_HABITS,
                    MorningOSNotifications.NOTIF_ID_HABIT,
                    "Evening check-in",
                    "$openTop priority task${if (openTop == 1) "" else "s"} remain today. Close or carry forward thoughtfully."
                )
            }
        }
        return Result.success()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            WorkScheduler.scheduleAll(context)
            val upiSafe = com.morningos.app.wellbeing.UpiSafeGuardController.isPersistedEnabled(context)
            if (upiSafe) {
                com.morningos.app.wellbeing.UpiSafeGuardController.sync(context, true)
            }
        }
    }
}
