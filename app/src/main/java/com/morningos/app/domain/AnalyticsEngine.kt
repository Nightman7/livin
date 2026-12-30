package com.morningos.app.domain

import com.morningos.app.data.local.FocusSessionEntity
import com.morningos.app.data.local.HabitCompletionEntity
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.data.local.HabitEntity
import com.morningos.app.data.local.HabitScheduleType
import com.morningos.app.data.local.MoodEntryEntity
import com.morningos.app.data.local.MorningStepCompletionEntity
import com.morningos.app.data.local.MorningStepEntity
import com.morningos.app.data.local.ScreenTimeRecordEntity
import com.morningos.app.data.local.ScrollTaxEntryEntity
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.data.local.carriedDays
import com.morningos.app.data.local.priorityEnum
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class HabitStats(
    val habitId: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val last7DaysCompletionPct: Int,
    val last30DaysCompletionPct: Int,
    val totalCompletions: Int,
    val graceDaysUsedThisWeek: Int,
    val heatmap28Days: List<Int> // 0 empty, 1 rest/recovery, 2 completed
)

@androidx.annotation.Keep
enum class WeeklyBriefMode {
    EARLY_WEEK,
    LATE_WEEK,
    SUNDAY_REVIEW
}

@androidx.annotation.Keep
data class BriefPriorityItem(
    val title: String,
    val statusLabel: String,
    val isCompleted: Boolean = false
)

data class WeeklyIntelligenceReport(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val tasksCompleted: Int,
    val tasksPostponed: Int,
    val focusTotalMinutes: Int,
    val averageFocusSessionMinutes: Int,
    val habitConsistencyPct: Int,
    val morningConsistencyPct: Int,
    val instagramTotalMinutes: Int,
    val averageMood: Float,
    val mostProductiveDay: String,
    val mostProductivePeriod: String,
    val dailyFocusMinutes: List<Int>, // 7 days ending today
    val dailyInstagramMinutes: List<Int>, // 7 days ending today
    val dailyLabels: List<String>,
    val dailyMoodValues: List<Float>,
    val disciplineScore: Int, // 0..100 strictly computed from real stored data
    val scrollTaxReasonCounts: Map<ScrollTaxReason, Int>,
    val whatWentWell: List<String>,
    val whatNeedsImprovement: List<String>,
    val biggestDistraction: String,
    val slippingHabits: List<String>,
    val suggestedNextWeekPriorities: List<String>,
    val hasAnyData: Boolean,
    val briefMode: WeeklyBriefMode = WeeklyBriefMode.SUNDAY_REVIEW,
    val briefEyebrow: String = "WEEKLY REVIEW · SUNDAY RESET",
    val briefNarrative: String = "",
    val prioritiesHeader: String = "NEXT WEEK'S THREE PRIORITIES",
    val priorityItems: List<BriefPriorityItem> = emptyList(),
    val todayIgMinutes: Int = 0,
    val dailyIgLimitMinutes: Int = 60,
    val igSpikeSummary: String? = null,
    val showPeakChips: Boolean = false
)

data class ConsistencyBreakdown(
    val score: Int?, // null when user has no intentions logged yet today (never fakes 0%)
    val fulfilled: List<String>,
    val pendingOrMissed: List<String>,
    val tip: String,
    val totalIntentions: Int,
    val fulfilledCount: Int
)

object AnalyticsEngine {

    fun todayEpochDay(zone: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.now(zone).toEpochDay()

    fun greetingForHour(hour: Int = LocalTime.now().hour): String = when (hour) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Quiet hours"
    }

    private val earlyMorningGreetings = listOf(
        "Rise & build",
        "Early bird mode",
        "Fresh canvas",
        "Beat the scroll",
        "First light"
    )
    private val morningGreetings = listOf(
        "Systems online",
        "Coffee & clarity",
        "Wakey wakey",
        "Fresh tab energy",
        "Zero-drift morning",
        "Heads up",
        "Ready to roll",
        "Sharp morning"
    )
    private val afternoonGreetings = listOf(
        "Midday check-in",
        "Second wind",
        "Keep it rolling",
        "Still in the zone",
        "Afternoon reset",
        "No-drift zone"
    )
    private val eveningGreetings = listOf(
        "Golden hour",
        "Landing the plane",
        "Evening check-in",
        "Close the loops",
        "Easy evening",
        "Winding down"
    )
    enum class DayBucket(val label: String) {
        LATE_NIGHT("Late night"),         // 00:00–04:59
        EARLY_MORNING("Early morning"),   // 05:00–08:29
        MORNING("Morning"),               // 08:30–11:59
        AFTERNOON("Afternoon"),           // 12:00–15:59
        LATE_AFTERNOON("Late afternoon"), // 16:00–18:14
        EVENING("Evening"),               // 18:15–20:59
        NIGHT("Night")                    // 21:00–23:59
    }

    fun dayBucketForTime(hour: Int, minute: Int = 0): DayBucket {
        val total = (hour.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)
        return when (total) {
            in 0..299 -> DayBucket.LATE_NIGHT          // 00:00–04:59
            in 300..509 -> DayBucket.EARLY_MORNING     // 05:00–08:29
            in 510..719 -> DayBucket.MORNING           // 08:30–11:59
            in 720..959 -> DayBucket.AFTERNOON         // 12:00–15:59
            in 960..1094 -> DayBucket.LATE_AFTERNOON   // 16:00–18:14
            in 1095..1259 -> DayBucket.EVENING         // 18:15–20:59
            else -> DayBucket.NIGHT                    // 21:00–23:59
        }
    }

    private val bucketGreetings: Map<DayBucket, List<String>> = mapOf(
        DayBucket.LATE_NIGHT to listOf("Still up", "Quiet hours", "Late night"),
        DayBucket.EARLY_MORNING to listOf("Early start", "Good morning", "Quiet dawn"),
        DayBucket.MORNING to listOf("Good morning", "Clear slate", "Morning"),
        DayBucket.AFTERNOON to listOf("Good afternoon", "Midday check", "Keep rolling"),
        DayBucket.LATE_AFTERNOON to listOf("Golden hour", "Late afternoon", "Final stretch"),
        DayBucket.EVENING to listOf("Good evening", "Winding down", "Evening check"),
        DayBucket.NIGHT to listOf("Good night", "Lights low", "Close the loop")
    )

    private val bucketThoughts: Map<DayBucket, List<String>> = mapOf(
        DayBucket.LATE_NIGHT to listOf(
            "If it can wait until sunrise, let it wait.",
            "Rest is productive when tomorrow needs a clear head.",
            "Close the open tabs and give your mind a quiet landing."
        ),
        DayBucket.EARLY_MORNING to listOf(
            "Water first, quiet focus second, phone last.",
            "Protect the first hour — the rest of the day usually copies it.",
            "One small win before the world wakes up changes your whole pace."
        ),
        DayBucket.MORNING to listOf(
            "One finished priority before noon beats five tabs kept open.",
            "Motivation is unreliable. Tiny first steps almost never miss.",
            "2-minute rule: if starting feels heavy, just open the file."
        ),
        DayBucket.AFTERNOON to listOf(
            "Pick one unfinished thing and move it forward by 25 minutes.",
            "Ask yourself: am I resting, or hiding from one awkward task?",
            "Focus isn't willpower; make the distraction mildly inconvenient."
        ),
        DayBucket.LATE_AFTERNOON to listOf(
            "Golden hour push: wrap your heaviest loop before dusk.",
            "Done and real beats polished and stuck in your head.",
            "Finish strong now so your evening actually feels like yours."
        ),
        DayBucket.EVENING to listOf(
            "Step back, note what moved today, and park the rest for tomorrow.",
            "Leave fewer open loops today so your brain gets to clock out.",
            "A calm evening sets up an effortless morning."
        ),
        DayBucket.NIGHT to listOf(
            "No new battles tonight. Park tomorrow's top one and rest.",
            "Past scroll curfew — bored scrolling borrows energy from tomorrow.",
            "Quiet down early; consistency loves a steady sleep window."
        )
    )

    fun playfulGreeting(
        hour: Int = LocalTime.now().hour,
        epochDay: Long = todayEpochDay(),
        minute: Int = LocalTime.now().minute
    ): String {
        val bucket = dayBucketForTime(hour, minute)
        val pool = bucketGreetings[bucket] ?: listOf("Hello")
        val seed = epochDay + bucket.ordinal.toLong()
        val idx = ((seed % pool.size) + pool.size) % pool.size
        return pool[idx.toInt()]
    }

    fun dailyThought(
        epochDay: Long = todayEpochDay(),
        offset: Int = 0,
        hour: Int = LocalTime.now().hour,
        minute: Int = LocalTime.now().minute
    ): String {
        val bucket = dayBucketForTime(hour, minute)
        val pool = bucketThoughts[bucket] ?: listOf("One clear step at a time.")
        val raw = epochDay + offset.toLong()
        val idx = ((raw % pool.size) + pool.size) % pool.size
        return pool[idx.toInt()]
    }

    fun calculateConsistencyIndex(
        todayTasks: List<TaskEntity>,
        activeHabits: List<HabitEntity>,
        habitCompletionsToday: List<HabitCompletionEntity>,
        morningSteps: List<MorningStepEntity>,
        morningDoneIdsToday: Set<String>,
        todayDay: Long = todayEpochDay()
    ): ConsistencyBreakdown {
        val fulfilled = mutableListOf<String>()
        val pending = mutableListOf<String>()

        val relevantTasks = todayTasks.filter { !it.isDeleted }
        relevantTasks.forEach { t ->
            val label = if (t.isTopThree) "Priority: ${t.title}" else "Task: ${t.title}"
            if (t.isCompleted) fulfilled.add(label) else pending.add(label)
        }

        val compMap = habitCompletionsToday.associateBy { it.habitId }
        activeHabits.filter { !it.isArchived && isHabitScheduledOnDay(it, todayDay) }.forEach { h ->
            val st = compMap[h.id]?.status
            when (st) {
                HabitCompletionStatus.COMPLETED.name -> fulfilled.add("Habit: ${h.name}")
                HabitCompletionStatus.REST_DAY.name -> fulfilled.add("Rest day: ${h.name}")
                else -> pending.add("Habit: ${h.name}")
            }
        }

        val enabledSteps = morningSteps.filter { it.isEnabled }
        if (enabledSteps.isNotEmpty()) {
            val doneCount = enabledSteps.count { morningDoneIdsToday.contains(it.id) }
            if (doneCount == enabledSteps.size) {
                fulfilled.add("Morning Protocol ($doneCount/${enabledSteps.size})")
            } else {
                if (doneCount > 0) fulfilled.add("Morning Protocol ($doneCount/${enabledSteps.size} started)")
                pending.add("Morning Protocol (${enabledSteps.size - doneCount} remaining)")
            }
        }

        val totalUnits = relevantTasks.size +
            activeHabits.count { !it.isArchived && isHabitScheduledOnDay(it, todayDay) } +
            if (enabledSteps.isNotEmpty()) 1 else 0

        if (totalUnits == 0) {
            return ConsistencyBreakdown(
                score = null,
                fulfilled = emptyList(),
                pendingOrMissed = emptyList(),
                tip = "Add a priority task, habit, or morning step to begin measuring intention vs action.",
                totalIntentions = 0,
                fulfilledCount = 0
            )
        }

        val taskWeightTotal = relevantTasks.sumOf { it.priorityEnum().weight }
        val taskWeightDone = relevantTasks.filter { it.isCompleted }.sumOf { it.priorityEnum().weight }
        val habitTotal = activeHabits.count { !it.isArchived && isHabitScheduledOnDay(it, todayDay) }
        val habitDone = activeHabits.count { h ->
            !h.isArchived && isHabitScheduledOnDay(h, todayDay) &&
                (compMap[h.id]?.status == HabitCompletionStatus.COMPLETED.name ||
                    compMap[h.id]?.status == HabitCompletionStatus.REST_DAY.name)
        }
        val morningWeight = if (enabledSteps.isNotEmpty()) 2 else 0
        val morningFullWeight = if (enabledSteps.isNotEmpty() && enabledSteps.all { morningDoneIdsToday.contains(it.id) }) 2 else 0
        val weightedTotal = taskWeightTotal + (habitTotal * 2) + morningWeight
        val weightedDone = taskWeightDone + (habitDone * 2) + morningFullWeight
        val score = if (weightedTotal > 0) ((weightedDone * 100) / weightedTotal).coerceIn(0, 100) else 0
        val completedUnits = relevantTasks.count { it.isCompleted } + habitDone + if (morningFullWeight > 0) 1 else 0

        val tip = when {
            score == 100 -> "Every recorded intention for today is complete."
            pending.any { it.startsWith("Priority:") } -> "Finish one pinned priority task before opening social media."
            pending.any { it.startsWith("Habit:") } -> "Shrink your remaining habit to a 5-minute version to keep momentum."
            pending.any { it.startsWith("Morning Protocol") } -> "Close one remaining morning step to anchor the day."
            else -> "Keep closing open loops one at a time."
        }

        return ConsistencyBreakdown(
            score = score,
            fulfilled = fulfilled,
            pendingOrMissed = pending,
            tip = tip,
            totalIntentions = totalUnits,
            fulfilledCount = completedUnits
        )
    }

    fun isHabitScheduledOnDay(habit: HabitEntity, epochDay: Long): Boolean {
        val type = HabitScheduleType.entries.firstOrNull { it.name == habit.scheduleType } ?: HabitScheduleType.DAILY
        return when (type) {
            HabitScheduleType.DAILY -> true
            HabitScheduleType.WEEKLY -> true
            HabitScheduleType.SELECTED_DAYS -> {
                val dowIndex = LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1 // Mon=0..Sun=6
                (habit.daysOfWeekMask and (1 shl dowIndex)) != 0
            }
        }
    }

    /**
     * Recovery-oriented streak calculator:
     * Missing a single day within the weekly grace allowance does NOT destroy a user's streak.
     * Explicit REST_DAY entries preserve momentum without penalising recovery.
     */
    fun calculateHabitStats(
        habit: HabitEntity,
        completions: List<HabitCompletionEntity>,
        todayDay: Long = todayEpochDay(),
        graceDaysPerWeek: Int = 1
    ): HabitStats {
        val byDay = completions
            .filter { it.habitId == habit.id }
            .associateBy { it.epochDay }

        val totalCompleted = byDay.values.count { it.status == HabitCompletionStatus.COMPLETED.name }

        // 28-day heatmap (oldest -> newest)
        val heatmap = (todayDay - 27..todayDay).map { day ->
            when (byDay[day]?.status) {
                HabitCompletionStatus.COMPLETED.name -> 2
                HabitCompletionStatus.REST_DAY.name -> 1
                else -> 0
            }
        }

        // Recovery-oriented current streak
        var currentStreak = 0
        var graceBudget = graceDaysPerWeek
        var missedInWindow = 0
        for (offset in 0..365) {
            val day = todayDay - offset
            if (!isHabitScheduledOnDay(habit, day)) continue
            val entry = byDay[day]
            when (entry?.status) {
                HabitCompletionStatus.COMPLETED.name -> {
                    currentStreak++
                }
                HabitCompletionStatus.REST_DAY.name -> {
                    // Rest preserves streak without adding an artificial completion
                    continue
                }
                else -> {
                    // Today not completed yet shouldn't break yesterday's streak
                    if (offset == 0) continue
                    if (graceBudget > 0) {
                        graceBudget--
                        missedInWindow++
                        continue
                    } else {
                        break
                    }
                }
            }
        }

        // Best streak (scans from oldest completion to today)
        val firstDay = byDay.keys.minOrNull() ?: todayDay
        var bestStreak = 0
        var running = 0
        var runGrace = graceDaysPerWeek
        for (day in firstDay..todayDay) {
            if (!isHabitScheduledOnDay(habit, day)) continue
            when (byDay[day]?.status) {
                HabitCompletionStatus.COMPLETED.name -> {
                    running++
                    if (running > bestStreak) bestStreak = running
                }
                HabitCompletionStatus.REST_DAY.name -> continue
                else -> {
                    if (runGrace > 0 && running > 0) {
                        runGrace--
                    } else {
                        running = 0
                        runGrace = graceDaysPerWeek
                    }
                }
            }
        }

        fun pctOverDays(daysCount: Int): Int {
            val start = todayDay - (daysCount - 1)
            var scheduled = 0
            var completed = 0
            for (d in start..todayDay) {
                if (!isHabitScheduledOnDay(habit, d)) continue
                val st = byDay[d]?.status
                if (st == HabitCompletionStatus.REST_DAY.name) continue
                scheduled++
                if (st == HabitCompletionStatus.COMPLETED.name) completed++
            }
            if (habit.scheduleType == HabitScheduleType.WEEKLY.name) {
                val target = ((habit.targetPerWeek * daysCount) / 7.0).coerceAtLeast(1.0)
                return ((completed / target) * 100.0).toInt().coerceIn(0, 100)
            }
            return if (scheduled == 0) 0 else ((completed * 100) / scheduled).coerceIn(0, 100)
        }

        return HabitStats(
            habitId = habit.id,
            currentStreak = currentStreak,
            bestStreak = maxOf(bestStreak, currentStreak),
            last7DaysCompletionPct = pctOverDays(7),
            last30DaysCompletionPct = pctOverDays(30),
            totalCompletions = totalCompleted,
            graceDaysUsedThisWeek = missedInWindow,
            heatmap28Days = heatmap
        )
    }

    /**
     * Generates a strictly factual Weekly Intelligence report derived from actual Room records.
     * Never fabricates numbers or claims progress that didn't happen.
     */
    fun generateWeeklyReport(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitCompletions: List<HabitCompletionEntity>,
        morningSteps: List<MorningStepEntity>,
        morningCompletions: List<MorningStepCompletionEntity>,
        focusSessions: List<FocusSessionEntity>,
        moods: List<MoodEntryEntity>,
        screenTime: List<ScreenTimeRecordEntity>,
        scrollTax: List<ScrollTaxEntryEntity>,
        todayDay: Long = todayEpochDay(),
        zone: ZoneId = ZoneId.systemDefault(),
        dailyIgLimitMinutes: Int = 60,
        blockReelsOnly: Boolean = false,
        allowOneReel: Boolean = false,
        blockWholeAppOnLimit: Boolean = true,
        requireFirstWin: Boolean = true,
        isResetDoneThisWeek: Boolean = false
    ): WeeklyIntelligenceReport {
        val startDay = todayDay - 6
        val days = (startDay..todayDay).toList()
        val todayDate = LocalDate.ofEpochDay(todayDay)
        val dayOfWeek = todayDate.dayOfWeek
        val dayNumberInWeek = dayOfWeek.value // 1 = Mon .. 7 = Sun
        val weekStartDay = todayDay - (dayNumberInWeek - 1)
        val daysLeftInWeek = (7 - dayNumberInWeek).coerceAtLeast(0)
        val safeDailyLimit = dailyIgLimitMinutes.coerceAtLeast(1)

        val briefMode = when {
            dayNumberInWeek == 7 || isResetDoneThisWeek -> WeeklyBriefMode.SUNDAY_REVIEW
            dayNumberInWeek <= 3 -> WeeklyBriefMode.EARLY_WEEK
            else -> WeeklyBriefMode.LATE_WEEK
        }
        val briefEyebrow = when (briefMode) {
            WeeklyBriefMode.EARLY_WEEK -> "WEEK IN PROGRESS · DAY $dayNumberInWeek OF 7"
            WeeklyBriefMode.LATE_WEEK -> "PACING CHECK · $daysLeftInWeek DAY${if (daysLeftInWeek == 1) "" else "S"} LEFT"
            WeeklyBriefMode.SUNDAY_REVIEW -> "WEEKLY REVIEW · SUNDAY RESET"
        }
        val prioritiesHeader = when (briefMode) {
            WeeklyBriefMode.EARLY_WEEK -> "THIS WEEK'S PRIORITIES"
            WeeklyBriefMode.LATE_WEEK -> "STILL TO CLOSE THIS WEEK"
            WeeklyBriefMode.SUNDAY_REVIEW -> "NEXT WEEK'S THREE PRIORITIES"
        }

        val weekTasks = tasks.filter { !it.isDeleted && it.dueEpochDay in startDay..todayDay }
        val completedTasks = tasks.filter {
            !it.isDeleted && it.isCompleted && it.completedAt != null &&
                Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate().toEpochDay() in startDay..todayDay
        }.size
        val postponedTasks = tasks.count {
            !it.isDeleted && it.carriedForwardFromDay != null && it.carriedForwardFromDay in startDay..todayDay
        }

        val weekSessions = focusSessions.filter { it.epochDay in startDay..todayDay && it.mode != "BREAK" }
        val currentWeekSessions = focusSessions.filter { it.epochDay in weekStartDay..todayDay && it.mode != "BREAK" }
        val focusMinutes = weekSessions.sumOf { (it.actualSeconds / 60).coerceAtLeast(if (it.wasCompleted) it.plannedMinutes else 0) }
        val avgFocus = if (weekSessions.isEmpty()) 0 else focusMinutes / weekSessions.size

        val dailyFocus = days.map { day ->
            weekSessions.filter { it.epochDay == day }.sumOf { (it.actualSeconds / 60).coerceAtLeast(0) }
        }
        val dailyLabels = days.map { d ->
            LocalDate.ofEpochDay(d).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
        }

        val dailyMoods = days.map { d ->
            val m = moods.filter { it.epochDay == d }
            if (m.isEmpty()) 0f else m.map { it.moodLevel.toFloat() }.average().toFloat()
        }
        val weekMoods = moods.filter { it.epochDay in startDay..todayDay }
        val avgMood = if (weekMoods.isEmpty()) 0f else weekMoods.map { it.moodLevel.toFloat() }.average().toFloat()

        // Habit consistency + prior 7d trend comparison
        val activeHabits = habits.filter { !it.isArchived }
        val habitStatsNow = activeHabits.map { it to calculateHabitStats(it, habitCompletions, todayDay).last7DaysCompletionPct }
        val habitStatsPrior = activeHabits.map { it to calculateHabitStats(it, habitCompletions, todayDay - 7).last7DaysCompletionPct }
        val hasPriorHabitData = habitCompletions.any { it.epochDay in (todayDay - 13)..(todayDay - 7) }
        val habitConsistency = if (habitStatsNow.isEmpty()) 0 else habitStatsNow.map { it.second }.average().toInt()
        val priorHabitConsistency = if (habitStatsPrior.isEmpty()) 0 else habitStatsPrior.map { it.second }.average().toInt()

        // Morning routine consistency + today's check-ins
        val enabledStepsCount = morningSteps.count { it.isEnabled }.coerceAtLeast(0)
        val morningDoneToday = morningCompletions.count { it.epochDay == todayDay }
        val morningConsistency = if (enabledStepsCount == 0) {
            0
        } else {
            val doneInWeek = morningCompletions.count { it.epochDay in startDay..todayDay }
            ((doneInWeek * 100) / (enabledStepsCount * 7)).coerceIn(0, 100)
        }

        // Instagram / social media usage (today live vs trailing 7-day + spike day)
        val dailyInstagram = days.map { day ->
            screenTime
                .filter { it.epochDay == day && it.packageName == "com.instagram.android" }
                .sumOf { it.usageMinutes }
        }
        val igMinutes = dailyInstagram.sum()
        val todayIgMinutes = dailyInstagram.lastOrNull() ?: 0
        val igWeeklyLimit = safeDailyLimit * 7

        val sortedIg = dailyInstagram.sorted()
        val medianIg = if (sortedIg.isEmpty()) 0 else sortedIg[sortedIg.size / 2]
        val peakIgIdx = dailyInstagram.indices.maxByOrNull { dailyInstagram[it] } ?: -1
        val peakIgVal = if (peakIgIdx >= 0) dailyInstagram[peakIgIdx] else 0
        val igSpikeSummary: String? = if (
            peakIgIdx >= 0 &&
            peakIgVal >= 60 &&
            igMinutes > 0 &&
            (medianIg == 0 || peakIgVal >= (medianIg * 1.8f))
        ) {
            val peakDayName = LocalDate.ofEpochDay(days[peakIgIdx]).dayOfWeek
                .getDisplayName(TextStyle.FULL, Locale.getDefault())
            val pctShare = ((peakIgVal * 100f) / igMinutes).toInt().coerceIn(1, 100)
            "$peakDayName drove $pctShare% of your weekly IG (${peakIgVal}m)"
        } else null

        val focusScore = (focusMinutes.toFloat() / (60 * 7f)).coerceIn(0f, 1f) * 35f
        val taskScore = (completedTasks.toFloat() / 7f).coerceIn(0f, 1f) * 25f
        val habitScore = (habitConsistency / 100f) * 20f
        val morningScore = (morningConsistency / 100f) * 20f
        val overrunPenalty = if (igMinutes > 210) ((igMinutes - 210) / 30f).coerceAtMost(20f) else 0f
        val computedDiscipline = (focusScore + taskScore + habitScore + morningScore - overrunPenalty).toInt().coerceIn(0, 100)

        // Most productive day / period (show chips only when >= 3 focus sessions exist)
        val showPeakChips = weekSessions.size >= 3
        val bestIdx = dailyFocus.indices.maxByOrNull { dailyFocus[it] } ?: -1
        val mostProductiveDay = if (bestIdx >= 0 && dailyFocus[bestIdx] > 0) {
            val ld = LocalDate.ofEpochDay(days[bestIdx])
            "${ld.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} (${dailyFocus[bestIdx]}m focused)"
        } else {
            "No focus sessions recorded yet"
        }

        val periodCounts = weekSessions.groupBy { s ->
            val hr = Instant.ofEpochMilli(s.startedAt).atZone(zone).hour
            when (hr) {
                in 4..11 -> "Morning (4am–12pm)"
                in 12..16 -> "Afternoon (12pm–5pm)"
                in 17..21 -> "Evening (5pm–10pm)"
                else -> "Late night"
            }
        }
        val mostProductivePeriod = periodCounts.maxByOrNull { (_, list) -> list.sumOf { it.actualSeconds } }?.key
            ?: "Not enough data yet"

        // Scroll tax patterns
        val weekScroll = scrollTax.filter { it.epochDay in startDay..todayDay }
        val reasonCounts = ScrollTaxReason.entries.associateWith { r ->
            weekScroll.count { it.reason == r.name }
        }.filterValues { it > 0 }
        val topReason = reasonCounts.maxByOrNull { it.value }?.key

        val biggestDistraction = when {
            igSpikeSummary != null && topReason != null -> "$igSpikeSummary — mostly driven by ${topReason.label.lowercase()}."
            igSpikeSummary != null -> "$igSpikeSummary — keep weekend sessions bounded."
            topReason != null && igMinutes > 0 -> "Instagram (${igMinutes}m) — mostly driven by ${topReason.label.lowercase()}"
            topReason != null -> "${topReason.label} (${reasonCounts[topReason]} Scroll Tax check-ins)"
            igMinutes > 0 && todayIgMinutes < safeDailyLimit -> "Today is quiet so far (IG ${todayIgMinutes}m). Trailing 7-day total is still ${igMinutes}m."
            igMinutes > 0 -> "Instagram (${igMinutes}m trailing 7d vs ${igWeeklyLimit}m limit)"
            else -> "No distraction triggers logged yet"
        }

        val slippingHabits = habitStatsNow
            .filter { it.second < 50 }
            .sortedBy { it.second }
            .map { "${it.first.name} (${it.second}%)" }

        // Cross-reference live pinned Top-3 tasks against focus sessions this week (Mon..today)
        val pinnedTopThree = tasks.filter { !it.isDeleted && it.isTopThree }
        fun focusMinutesForTask(t: TaskEntity): Int = currentWeekSessions
            .filter { s -> s.taskId == t.id || (!s.taskTitle.isNullOrBlank() && s.taskTitle.equals(t.title, ignoreCase = true)) }
            .sumOf { (it.actualSeconds / 60).coerceAtLeast(if (it.wasCompleted) it.plannedMinutes else 0) }

        val unfocusedPins = pinnedTopThree.filter { !it.isCompleted && focusMinutesForTask(it) == 0 }

        val wentWell = buildList {
            if (completedTasks > 0) add("Completed $completedTasks task${if (completedTasks == 1) "" else "s"} across the last 7 days.")
            if (focusMinutes >= 25) add("Logged ${formatMinutes(focusMinutes)} of deep focus across ${weekSessions.size} session${if (weekSessions.size == 1) "" else "s"}.")
            if (morningDoneToday > 0 && enabledStepsCount > 0) add("Checked off $morningDoneToday/$enabledStepsCount morning protocol step${if (morningDoneToday == 1) "" else "s"} today.")
            if (todayIgMinutes in 1 until (safeDailyLimit / 2).coerceAtLeast(15) && igMinutes > 0) {
                add("Today's Instagram is low so far (${todayIgMinutes}m / ${safeDailyLimit}m limit).")
            } else if (igMinutes == 0 && screenTime.any { it.epochDay in startDay..todayDay }) {
                add("Zero Instagram minutes logged across the last 7 days.")
            }
            if (hasPriorHabitData && habitConsistency > priorHabitConsistency && habitConsistency >= 20) {
                add("Habit consistency moved up from $priorHabitConsistency% to $habitConsistency%.")
            } else if (habitConsistency >= 70) {
                add("Maintained $habitConsistency% overall habit consistency.")
            } else {
                val rising = habitStatsNow.mapNotNull { (h, nowPct) ->
                    val oldPct = habitStatsPrior.firstOrNull { it.first.id == h.id }?.second ?: 0
                    if (hasPriorHabitData && nowPct > oldPct && nowPct >= 20) "${h.name} is up to $nowPct%" else null
                }.firstOrNull()
                if (rising != null) add("$rising (keep the tiny minimum floor).")
            }
            if (avgMood >= 3.8f) add("Average mood stayed steady at ${"%.1f".format(avgMood)} / 5.")
            if (isEmpty()) add("Keep logging tasks, focus sessions, or habits so your factual wins appear here.")
        }

        val improvements = buildList {
            val stuckUrgent = tasks.filter { t ->
                !t.isDeleted && !t.isCompleted &&
                    (t.priorityEnum() == TaskPriority.CRITICAL || t.priorityEnum() == TaskPriority.HIGH) &&
                    t.carriedDays(todayDay) >= 1L
            }.sortedByDescending { it.priorityEnum().weight * 10 + it.carriedDays(todayDay).toInt() }
            if (stuckUrgent.isNotEmpty()) {
                val top = stuckUrgent.first()
                val days = top.carriedDays(todayDay)
                add("${top.priorityEnum().label} task '${top.title}' has been carried $days day${if (days == 1L) "" else "s"} — focus first today or lower its priority.")
            }
            if (unfocusedPins.isNotEmpty() && briefMode != WeeklyBriefMode.SUNDAY_REVIEW) {
                val names = unfocusedPins.take(2).joinToString(" and ") { "'${it.title}'" }
                add("You pinned $names, with 0m focused on ${if (unfocusedPins.size == 1) "it" else "either"} so far this week.")
            }
            if (igMinutes > (igWeeklyLimit * 0.6f).toInt() || igMinutes > 180) {
                when {
                    blockReelsOnly && !blockWholeAppOnLimit && allowOneReel ->
                        add("Reels Guard (1-Reel mode) is active, yet IG hit ${igMinutes}m in 7d — Feed/DMs may be the leak. Consider enabling Whole-App Limit at ${safeDailyLimit}m or switching to strict Reels block.")
                    blockReelsOnly && !blockWholeAppOnLimit ->
                        add("Reels Guard is active, yet IG still hit ${igMinutes}m in 7d — Feed/DMs may be the leak. Consider enabling Whole-App Limit at ${safeDailyLimit}m.")
                    blockReelsOnly && blockWholeAppOnLimit ->
                        add("Both Reels Guard and Whole-App Limit (${safeDailyLimit}m) are on, and IG reached ${igMinutes}m over 7d — tighten the daily limit or check weekend spikes.")
                    !blockReelsOnly ->
                        add("Instagram reached ${igMinutes}m in 7d. Try turning on Reels-only blocking or tightening your ${safeDailyLimit}m daily limit.")
                }
            }
            if (postponedTasks >= 3) add("$postponedTasks tasks carried forward — consider splitting large ones into smaller steps.")
            if (slippingHabits.isNotEmpty()) add("Stabilise ${slippingHabits.first()} with a smaller minimum version.")
            if (weekSessions.isEmpty()) add("No focus sessions logged yet — today still has room for one 25m block.")
            if (topReason == ScrollTaxReason.AVOIDING_WORK) add("Scroll Tax shows 'avoiding work' was your main trigger. Use 'Stuck? Reset' before opening social apps.")
            if (isEmpty()) add("No major friction patterns detected from this week's data.")
        }

        // Dynamic live priority items with inline status pill
        val priorityItems: List<BriefPriorityItem> = when (briefMode) {
            WeeklyBriefMode.EARLY_WEEK, WeeklyBriefMode.LATE_WEEK -> buildList {
                val relevantPins = if (briefMode == WeeklyBriefMode.LATE_WEEK) {
                    pinnedTopThree.sortedBy { it.isCompleted }
                } else {
                    pinnedTopThree
                }
                relevantPins.take(3).forEach { t ->
                    val focusedMins = focusMinutesForTask(t)
                    val label = when {
                        t.isCompleted -> "Completed"
                        focusedMins > 0 -> "${focusedMins}m done"
                        t.dueEpochDay == todayDay -> "Due today"
                        else -> "0m focused"
                    }
                    add(BriefPriorityItem(title = t.title, statusLabel = label, isCompleted = t.isCompleted))
                }
                if (size < 3 && slippingHabits.isNotEmpty()) {
                    val hName = slippingHabits.first().substringBefore(" (")
                    val pct = slippingHabits.first().substringAfter("(").substringBefore(")")
                    add(BriefPriorityItem(title = hName, statusLabel = "$pct wk", isCompleted = false))
                }
                if (isEmpty()) {
                    tasks.filter { !it.isDeleted && !it.isCompleted }
                        .sortedByDescending { if (it.priority == "CRITICAL") 4 else if (it.priority == "HIGH") 3 else if (it.priority == "MEDIUM") 2 else 1 }
                        .take(3)
                        .forEach { t ->
                            val label = if (t.dueEpochDay == todayDay) "Due today" else "0m focused"
                            add(BriefPriorityItem(title = t.title, statusLabel = label, isCompleted = false))
                        }
                }
            }.take(3)

            WeeklyBriefMode.SUNDAY_REVIEW -> buildList {
                if (slippingHabits.isNotEmpty()) {
                    val hName = slippingHabits.first().substringBefore(" (")
                    add(BriefPriorityItem("Rebuild $hName", "Habit", false))
                }
                tasks.filter { !it.isDeleted && !it.isCompleted }
                    .sortedByDescending { if (it.priority == "CRITICAL") 4 else if (it.priority == "HIGH") 3 else if (it.priority == "MEDIUM") 2 else 1 }
                    .take(2)
                    .forEach { add(BriefPriorityItem(it.title, "Queued", false)) }
                if (size < 3) add(BriefPriorityItem("Complete one focused session before social media", "Goal", false))
            }.take(3)
        }
        val suggestedPriorities = priorityItems.map { it.title }

        // Dynamic 1-2 sentence executive narrative
        val narrativeParts = mutableListOf<String>()
        if (todayIgMinutes > 0 && todayIgMinutes <= (safeDailyLimit * 0.5f).toInt() && igMinutes >= 150) {
            narrativeParts.add("Today is quiet so far (IG ${todayIgMinutes}m / ${safeDailyLimit}m). Keep it going — trailing 7-day total is still elevated at ${igMinutes}m.")
        } else if (igSpikeSummary != null) {
            narrativeParts.add("$igSpikeSummary — watch that single-day spike.")
        } else if (focusMinutes >= 60 && weekSessions.size >= 3) {
            narrativeParts.add("Solid rhythm across ${weekSessions.size} sessions (${formatMinutes(focusMinutes)} focused); peak window is $mostProductivePeriod.")
        } else if (briefMode == WeeklyBriefMode.LATE_WEEK && igMinutes > 0) {
            val projected = ((igMinutes.toFloat() / 7f) * 7f).toInt()
            narrativeParts.add("IG pacing ~${projected}m vs ${igWeeklyLimit}m weekly limit with $daysLeftInWeek day${if (daysLeftInWeek == 1) "" else "s"} left to close the week.")
        } else if (briefMode == WeeklyBriefMode.EARLY_WEEK) {
            val todayFocusNote = if (weekSessions.isEmpty()) "Today still has room for one 25m block" else "${formatMinutes(focusMinutes)} focused in the rolling window"
            narrativeParts.add("Day $dayNumberInWeek of 7. $todayFocusNote — keep momentum light and deliberate.")
        } else if (weekSessions.isNotEmpty()) {
            narrativeParts.add("${formatMinutes(focusMinutes)} focused across ${weekSessions.size} session${if (weekSessions.size == 1) "" else "s"} so far.")
        } else {
            narrativeParts.add("Log a single 25m focus session today to unlock your peak-window readout.")
        }
        val briefNarrative = narrativeParts.joinToString(" ")

        val hasData = weekTasks.isNotEmpty() || weekSessions.isNotEmpty() || weekMoods.isNotEmpty() ||
            habitCompletions.any { it.epochDay in startDay..todayDay } || igMinutes > 0 || weekScroll.isNotEmpty()

        return WeeklyIntelligenceReport(
            startEpochDay = startDay,
            endEpochDay = todayDay,
            tasksCompleted = completedTasks,
            tasksPostponed = postponedTasks,
            focusTotalMinutes = focusMinutes,
            averageFocusSessionMinutes = avgFocus,
            habitConsistencyPct = habitConsistency,
            morningConsistencyPct = morningConsistency,
            instagramTotalMinutes = igMinutes,
            averageMood = avgMood,
            mostProductiveDay = mostProductiveDay,
            mostProductivePeriod = mostProductivePeriod,
            dailyFocusMinutes = dailyFocus,
            dailyInstagramMinutes = dailyInstagram,
            dailyLabels = dailyLabels,
            dailyMoodValues = dailyMoods,
            disciplineScore = if (hasData) computedDiscipline else 0,
            scrollTaxReasonCounts = reasonCounts,
            whatWentWell = wentWell,
            whatNeedsImprovement = improvements,
            biggestDistraction = biggestDistraction,
            slippingHabits = slippingHabits,
            suggestedNextWeekPriorities = suggestedPriorities,
            hasAnyData = hasData,
            briefMode = briefMode,
            briefEyebrow = briefEyebrow,
            briefNarrative = briefNarrative,
            prioritiesHeader = prioritiesHeader,
            priorityItems = priorityItems,
            todayIgMinutes = todayIgMinutes,
            dailyIgLimitMinutes = safeDailyLimit,
            igSpikeSummary = igSpikeSummary,
            showPeakChips = showPeakChips
        )
    }

    fun formatMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatClockMinutes(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        val suffix = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "%d:%02d %s".format(h12, m, suffix)
    }

    fun dayOfWeekBitIndex(dayOfWeek: DayOfWeek): Int = dayOfWeek.value - 1
}
