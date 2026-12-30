package com.morningos.app.widgets

import android.content.Context
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.wellbeing.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object LivinWidgetData {

    suspend fun loadSnapshot(context: Context): WidgetSnapshot = withContext(Dispatchers.IO) {
        val app = context.applicationContext as MorningOSApplication
        val db = app.container.database
        val prefs = app.container.preferences.preferences.first()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayEpochDay = today.toEpochDay()

        val allTasks = db.taskDao().getAllTasksSync().filter { !it.isDeleted }
        val habitCompletions = db.habitDao().getAllCompletionsSync()
        val focusSessions = db.focusDao().getAllSessionsSync()
        val morningSteps = db.morningDao().getAllStepsSync()
        val morningDoneToday = db.morningDao().getAllStepCompletionsSync()
            .filter { it.epochDay == todayEpochDay }
            .map { it.stepId }
            .toSet()

        // Completed days across tasks, habits, and focus sessions (last ~16 weeks)
        val minEpochDay = todayEpochDay - 120L
        val completedDays = mutableSetOf<Long>()

        allTasks.forEach { t ->
            if (t.isCompleted) {
                val ts = t.completedAt
                val day = if (ts != null && ts > 0L) {
                    Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toEpochDay()
                } else {
                    t.dueEpochDay
                }
                if (day in minEpochDay..todayEpochDay) completedDays.add(day)
            }
        }
        habitCompletions.forEach { c ->
            if (c.status == HabitCompletionStatus.COMPLETED.name && c.epochDay in minEpochDay..todayEpochDay) {
                completedDays.add(c.epochDay)
            }
        }
        focusSessions.forEach { s ->
            if (s.epochDay in minEpochDay..todayEpochDay && s.actualSeconds >= 60) {
                completedDays.add(s.epochDay)
            }
        }

        // Top 3 priorities (pinned today or unfinished pinned — keep stable order so taps don't jump)
        val pinned = allTasks
            .filter { t ->
                t.isTopThree && (
                    !t.isCompleted ||
                        (t.completedAt != null && Instant.ofEpochMilli(t.completedAt).atZone(zone).toLocalDate().toEpochDay() == todayEpochDay)
                    )
            }
            .sortedBy { it.createdAt }
            .take(3)
            .map { WidgetTaskRow(id = it.id, title = it.title, isCompleted = it.isCompleted) }

        // Today's progress metrics (aligned with app dashboard)
        val todayTasks = allTasks.filter { t ->
            t.dueEpochDay == todayEpochDay ||
                t.isTopThree ||
                (t.completedAt != null && Instant.ofEpochMilli(t.completedAt).atZone(zone).toLocalDate().toEpochDay() == todayEpochDay)
        }
        val tasksTotal = todayTasks.size
        val tasksDone = todayTasks.count { it.isCompleted }
        val focusedMinutes = focusSessions
            .filter { it.epochDay == todayEpochDay }
            .sumOf { it.actualSeconds } / 60

        val taskFrac = if (tasksTotal > 0) tasksDone.toFloat() / tasksTotal.toFloat() else 0f
        val focusGoal = prefs.dailyFocusGoalMinutes.coerceAtLeast(15)
        val focusFrac = (focusedMinutes.toFloat() / focusGoal.toFloat()).coerceIn(0f, 1f)
        val morningFrac = if (morningSteps.isNotEmpty()) {
            morningDoneToday.size.toFloat() / morningSteps.size.toFloat()
        } else 0f

        val weights = mutableListOf<Pair<Float, Float>>()
        if (tasksTotal > 0) weights.add(0.45f to taskFrac)
        weights.add(0.30f to focusFrac)
        if (morningSteps.isNotEmpty()) weights.add(0.25f to morningFrac)
        val weightSum = weights.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val progressPct = ((weights.sumOf { (it.first * it.second).toDouble() }.toFloat() / weightSum) * 100f)
            .toInt()
            .coerceIn(0, 100)

        // Screen Time & Instagram Guardrail
        val usageGranted = UsageStatsHelper.hasUsageAccess(context)
        var screenTimeMin = 0
        var igMin = 0
        if (usageGranted) {
            runCatching {
                val rows = UsageStatsHelper.queryTodayUsage(context, todayEpochDay)
                screenTimeMin = rows.filter { !UsageStatsHelper.isSystemLauncherOrOsApp(it.packageName, it.appName) }
                    .sumOf { it.usageMinutes }
                igMin = rows.firstOrNull { it.packageName == "com.instagram.android" }?.usageMinutes ?: 0
            }
        }
        if (screenTimeMin == 0) {
            val savedSnap = db.wellbeingDao().getDailySnapshotSync(todayEpochDay)
            if (savedSnap != null) {
                screenTimeMin = savedSnap.totalMinutes
            }
        }
        val igLimit = db.wellbeingDao().getBlockedAppsSync()
            .firstOrNull { it.packageName == "com.instagram.android" }
            ?.dailyLimitMinutes
            ?: prefs.dailySocialLimitMinutes

        WidgetSnapshot(
            widgetTheme = prefs.widgetTheme,
            appStyle = prefs.appStyle,
            accentOption = prefs.accentColor,
            todayEpochDay = todayEpochDay,
            completedDays = completedDays,
            screenTimeMinutes = screenTimeMin,
            igMinutes = igMin,
            igLimitMinutes = igLimit.coerceAtLeast(1),
            usageGranted = usageGranted,
            topThreeTasks = pinned,
            progressPercent = progressPct,
            focusedMinutes = focusedMinutes,
            tasksDoneCount = tasksDone,
            tasksTotalCount = tasksTotal
        )
    }

    suspend fun toggleTaskFromWidget(context: Context, taskId: String) = withContext(Dispatchers.IO) {
        val app = context.applicationContext as MorningOSApplication
        val dao = app.container.database.taskDao()
        val task = dao.getTaskById(taskId) ?: return@withContext
        val now = System.currentTimeMillis()
        val nextDone = !task.isCompleted
        dao.upsertTask(
            task.copy(
                isCompleted = nextDone,
                completedAt = if (nextDone) now else null,
                updatedAt = now
            )
        )
    }
}
