package com.morningos.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

import androidx.annotation.Keep

@Keep
enum class TaskPriority(
    val label: String,
    val weight: Int,
    val cyberCode: String,
    val consequenceHint: String
) {
    LOW("Low", 1, "P3", "Sits quietly at the bottom — zero pressure."),
    MEDIUM("Medium", 2, "P2", "Standard queue — tackle in normal flow."),
    HIGH("High", 3, "P1", "Floats to the top of Tasks, Today & Deep Work."),
    CRITICAL("Critical", 5, "P0", "Leads the screen, weights 5×, & suggests Top-3.")
}

fun TaskEntity.priorityEnum(): TaskPriority =
    TaskPriority.entries.firstOrNull { it.name == priority } ?: TaskPriority.MEDIUM

fun TaskEntity.carriedDays(todayEpochDay: Long): Long {
    val origin = carriedForwardFromDay
    val fromDue = if (!isCompleted && dueEpochDay < todayEpochDay) todayEpochDay - dueEpochDay else 0L
    val fromCarry = if (!isCompleted && origin != null && origin < todayEpochDay) todayEpochDay - origin else 0L
    return maxOf(fromDue, fromCarry)
}

/**
 * Global smart sort across Today > Upcoming, Tasks, and Deep Work > Link task:
 * 1. Incomplete before completed
 * 2. Priority descending (CRITICAL -> HIGH -> MEDIUM -> LOW)
 * 3. Due urgency (overdue -> today -> tomorrow -> later)
 * 4. Created timestamp (newest first tie-break)
 */
fun List<TaskEntity>.sortedByPriorityUrgency(todayEpochDay: Long): List<TaskEntity> =
    sortedWith(
        compareBy<TaskEntity>(
            { it.isCompleted },
            { -it.priorityEnum().weight },
            {
                when {
                    it.dueEpochDay < todayEpochDay -> 0 // overdue
                    it.dueEpochDay == todayEpochDay -> 1 // today
                    it.dueEpochDay == todayEpochDay + 1L -> 2 // tomorrow
                    else -> 3 // later
                }
            },
            { it.dueEpochDay },
            { -it.createdAt }
        )
    )

enum class TaskRecurrence(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly")
}

enum class HabitScheduleType(val label: String) {
    DAILY("Every day"),
    WEEKLY("Times per week"),
    SELECTED_DAYS("Selected days")
}

enum class HabitCompletionStatus(val label: String) {
    COMPLETED("Done"),
    REST_DAY("Rest day"),
    SKIPPED("Skipped")
}

enum class FocusMode(val label: String, val defaultMinutes: Int) {
    POMODORO_25("Pomodoro", 25),
    FOCUS_50("Focus", 50),
    DEEP_90("Deep Work", 90),
    ANTI_PROCRASTINATION_5("Start Small", 5),
    BREAK("Break", 5),
    CUSTOM("Custom", 35)
}

enum class MoodLevel(val value: Int, val label: String) {
    VERY_LOW(1, "Very low"),
    LOW(2, "Low"),
    NEUTRAL(3, "Neutral"),
    GOOD(4, "Good"),
    EXCELLENT(5, "Excellent");

    companion object {
        fun fromValue(v: Int): MoodLevel = entries.firstOrNull { it.value == v } ?: NEUTRAL
    }
}

enum class ScrollTaxReason(val label: String) {
    ENTERTAINMENT("Entertainment"),
    BOREDOM("Boredom"),
    AVOIDING_WORK("Avoiding work"),
    TALKING_TO_SOMEONE("Messaging or DMs"),
    HABIT("Habit"),
    OTHER("Other")
}

enum class TimelineCategory(val label: String, val colorHex: Long) {
    STUDYING("Studying", 0xFF879477),
    WORK("Work", 0xFFC87955),
    EXERCISE("Exercise", 0xFF6B8E78),
    READING("Reading", 0xFF8B7D6B),
    ENTERTAINMENT("Entertainment", 0xFFC49245),
    SOCIAL_MEDIA("Social media", 0xFFB4534B),
    PERSONAL_PROJECTS("Personal projects", 0xFF5E7180)
}

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["dueEpochDay"]),
        Index(value = ["isTopThree", "dueEpochDay"]),
        Index(value = ["isCompleted", "isDeleted"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val dueEpochDay: Long,
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = "General",
    val estimatedMinutes: Int = 30,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isTopThree: Boolean = false,
    val topThreeOrder: Int = 0,
    val recurrence: String = TaskRecurrence.NONE.name,
    val reminderTimeMinutes: Int? = null, // minutes past midnight
    val carriedForwardFromDay: Long? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val syncedAt: Long? = null
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class SubtaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habits",
    indices = [Index(value = ["isArchived"])]
)
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String = "Health",
    val scheduleType: String = HabitScheduleType.DAILY.name,
    val daysOfWeekMask: Int = 0b1111111, // bit 0 = Mon .. bit 6 = Sun
    val targetPerWeek: Int = 7,
    val reminderTimeMinutes: Int? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)

@Entity(
    tableName = "habit_completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class HabitCompletionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val epochDay: Long,
    val status: String = HabitCompletionStatus.COMPLETED.name,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "morning_steps")
data class MorningStepEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val estimatedMinutes: Int = 5,
    val sortOrder: Int = 0,
    val isEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "morning_step_completions",
    foreignKeys = [
        ForeignKey(
            entity = MorningStepEntity::class,
            parentColumns = ["id"],
            childColumns = ["stepId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["stepId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class MorningStepCompletionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val stepId: String,
    val epochDay: Long,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "focus_sessions",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["startedAt"])
    ]
)
data class FocusSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val mode: String = FocusMode.POMODORO_25.name,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val taskId: String? = null,
    val taskTitle: String? = null,
    val category: String = TimelineCategory.WORK.name,
    val distractionsCount: Int = 0,
    val notes: String = "",
    val epochDay: Long,
    val startedAt: Long,
    val completedAt: Long,
    val wasCompleted: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)

@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["updatedAt"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val epochDay: Long,
    val title: String = "",
    val content: String = "",
    val gratitude: String = "",
    val reflection: String = "",
    val isVoiceEntry: Boolean = false,
    val isPrivate: Boolean = true,
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)

@Entity(
    tableName = "mood_entries",
    indices = [Index(value = ["epochDay"])]
)
data class MoodEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val epochDay: Long,
    val moodLevel: Int, // 1..5
    val energyLevel: Int, // 1..5
    val stressLevel: Int, // 1..5
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)

@Entity(
    tableName = "screen_time_records",
    indices = [
        Index(value = ["packageName", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class ScreenTimeRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appName: String,
    val epochDay: Long,
    val usageMinutes: Int,
    val launchCount: Int = 0,
    val isSocialMedia: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "blocked_apps",
    indices = [Index(value = ["packageName"], unique = true)]
)
data class BlockedAppEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int = 30,
    val blockDuringFocus: Boolean = true,
    val blockBeforeFirstWin: Boolean = false,
    val scheduleStartMinutes: Int? = null,
    val scheduleEndMinutes: Int? = null,
    val isEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scroll_tax_entries",
    indices = [Index(value = ["epochDay"])]
)
data class ScrollTaxEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val appName: String,
    val reason: String,
    val note: String = "",
    val minutesOverLimit: Int = 0,
    val epochDay: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["createdAt"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "assistant"
    val content: String,
    val providerLabel: String = "",
    val contextSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quick_captures",
    indices = [Index(value = ["createdAt"])]
)
data class QuickCaptureEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val content: String,
    val captureType: String = "IDEA", // IDEA, TASK, REMINDER
    val convertedTaskId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "life_timeline_entries",
    indices = [Index(value = ["epochDay"])]
)
data class LifeTimelineEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val epochDay: Long,
    val category: String, // TimelineCategory.name
    val title: String = "",
    val durationMinutes: Int,
    val startMinutes: Int = 540, // default 9:00 AM
    val source: String = "MANUAL", // MANUAL, FOCUS, USAGE
    val updatedAt: Long = System.currentTimeMillis()
)

enum class AppCategory(val label: String, val shortLabel: String, val colorHex: Long) {
    SOCIAL("Social", "Social", 0xFFD4725C),
    VIDEO_AUDIO("Video & Audio", "Video", 0xFF9AB6D3),
    PRODUCTIVITY("Productivity", "Work", 0xFF8CB07D),
    GAMES("Games", "Games", 0xFFD5A95E),
    OTHER("Other", "Other", 0xFF8E8B82);

    companion object {
        fun fromName(name: String?): AppCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}

@Entity(tableName = "app_category_overrides")
data class AppCategoryOverrideEntity(
    @PrimaryKey val packageName: String,
    val category: String, // AppCategory.name
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_screen_snapshots")
data class DailyScreenSnapshotEntity(
    @PrimaryKey val epochDay: Long,
    val totalDurationMs: Long = 0L,
    val totalMinutes: Int = 0,
    val screenWakes: Int = 0,
    val firstWakeTimestampMs: Long? = null,
    val avgSessionSeconds: Int? = null,
    val notificationCount: Int? = null,
    val hourlyBucketsJson: String = "[]", // 24 JSON objects: { "SOCIAL": ms, ... }
    val categoryTotalsJson: String = "{}", // { "SOCIAL": ms, ... }
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_app_usage_snapshots",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["packageName", "epochDay"], unique = true)
    ]
)
data class DailyAppUsageSnapshotEntity(
    @PrimaryKey val id: String, // "${epochDay}_$packageName"
    val epochDay: Long,
    val packageName: String,
    val appName: String,
    val foregroundMs: Long,
    val usageMinutes: Int,
    val openCount: Int,
    val category: String, // auto-classified AppCategory.name
    val hourlyMsJson: String = "[]", // 24 Long values
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Strictly metadata-only notification counter rows.
 * NEVER stores notification titles, body text, sender names, or private content.
 */
@Entity(
    tableName = "notification_events_meta",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["packageName", "epochDay"])
    ]
)
data class NotificationEventMetaEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    val epochDay: Long,
    val timestampMs: Long
)

@Entity(
    tableName = "ideas",
    indices = [Index(value = ["createdAt"])]
)
data class IdeaEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val text: String,
    val tag: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val promotedTaskId: String? = null,
    val movedToJournalId: String? = null
)

enum class FrictionTag(val label: String) {
    TOO_BIG("Too big"),
    UNCLEAR_START("Unclear start"),
    LOW_ENERGY("Low energy"),
    PERFECTIONISM("Perfectionism"),
    BORED("Bored")
}

enum class IgnitionOutcome(val label: String) {
    BROKE_THROUGH("Broke through"),
    CONTINUED_TO_FOCUS("Continued to Focus"),
    STILL_STUCK("Still stuck")
}

enum class IgnitionCompletionState(val label: String) {
    COMPLETED("Completed"),
    HANDED_OFF("Handed off to Focus"),
    ABANDONED("Abandoned")
}

@Entity(
    tableName = "ignition_records",
    indices = [Index(value = ["timestamp"])]
)
data class IgnitionRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val avoidedTask: String,
    val linkedTaskId: String? = null,
    val frictionTag: String? = null, // FrictionTag.name or null if skipped
    val tinyStep: String,
    val plannedDurationSec: Int,
    val actualDurationSec: Int,
    val outcome: String? = null, // IgnitionOutcome.name or null if abandoned before check-in
    val linkedFocusSessionId: String? = null,
    val completionState: String = IgnitionCompletionState.COMPLETED.name
)
