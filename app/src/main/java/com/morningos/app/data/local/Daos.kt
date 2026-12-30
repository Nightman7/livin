package com.morningos.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE isDeleted = 0 ORDER BY isCompleted ASC, isTopThree DESC, topThreeOrder ASC, dueEpochDay ASC, sortOrder ASC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isDeleted = 0 AND dueEpochDay = :epochDay ORDER BY isCompleted ASC, isTopThree DESC, topThreeOrder ASC, sortOrder ASC, createdAt DESC")
    fun observeTasksForDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isDeleted = 0 AND dueEpochDay BETWEEN :startDay AND :endDay ORDER BY dueEpochDay ASC, isCompleted ASC, isTopThree DESC, createdAt DESC")
    fun observeTasksInRange(startDay: Long, endDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isDeleted = 0 AND isCompleted = 0 AND dueEpochDay < :todayEpochDay ORDER BY dueEpochDay ASC")
    suspend fun getOverdueUnfinishedTasks(todayEpochDay: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSync(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET isDeleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteTask(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks")
    suspend fun clearAll()

    // Subtasks
    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC")
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC")
    fun observeSubtasksForTask(taskId: String): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllSubtasksSync(): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtask(subtask: SubtaskEntity)

    @Delete
    suspend fun deleteSubtask(subtask: SubtaskEntity)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabitsSync(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("UPDATE habits SET isArchived = 1, updatedAt = :now WHERE id = :id")
    suspend fun archiveHabit(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: String)

    @Query("DELETE FROM habits")
    suspend fun clearAll()

    @Query("SELECT * FROM habit_completions WHERE epochDay BETWEEN :startDay AND :endDay")
    fun observeCompletionsInRange(startDay: Long, endDay: Long): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY epochDay DESC")
    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions")
    suspend fun getAllCompletionsSync(): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getCompletion(habitId: String, epochDay: Long): HabitCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteCompletion(habitId: String, epochDay: Long)
}

@Dao
interface MorningDao {
    @Query("SELECT * FROM morning_steps WHERE isEnabled = 1 ORDER BY sortOrder ASC")
    fun observeSteps(): Flow<List<MorningStepEntity>>

    @Query("SELECT * FROM morning_steps")
    suspend fun getAllStepsSync(): List<MorningStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStep(step: MorningStepEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<MorningStepEntity>)

    @Delete
    suspend fun deleteStep(step: MorningStepEntity)

    @Query("SELECT * FROM morning_step_completions WHERE epochDay = :epochDay")
    fun observeCompletionsForDay(epochDay: Long): Flow<List<MorningStepCompletionEntity>>

    @Query("SELECT * FROM morning_step_completions WHERE epochDay BETWEEN :startDay AND :endDay")
    fun observeCompletionsInRange(startDay: Long, endDay: Long): Flow<List<MorningStepCompletionEntity>>

    @Query("SELECT * FROM morning_step_completions")
    suspend fun getAllStepCompletionsSync(): List<MorningStepCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: MorningStepCompletionEntity)

    @Query("DELETE FROM morning_step_completions WHERE stepId = :stepId AND epochDay = :epochDay")
    suspend fun deleteCompletion(stepId: String, epochDay: Long)

    @Query("DELETE FROM morning_steps")
    suspend fun clearAll()
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE epochDay = :epochDay ORDER BY startedAt DESC")
    fun observeSessionsForDay(epochDay: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY startedAt DESC")
    fun observeSessionsInRange(startDay: Long, endDay: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllSessionsSync(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: FocusSessionEntity)

    @Delete
    suspend fun deleteSession(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE isDraft = 0 ORDER BY epochDay DESC, updatedAt DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDraft = 1 ORDER BY updatedAt DESC")
    fun observeDrafts(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE epochDay = :epochDay AND isDraft = 0 ORDER BY updatedAt DESC")
    fun observeEntriesForDay(epochDay: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDraft = 0")
    suspend fun getAllEntriesSync(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("DELETE FROM journal_entries")
    suspend fun clearAll()
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_entries ORDER BY timestamp DESC")
    fun observeAllMoods(): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries WHERE epochDay = :epochDay ORDER BY timestamp DESC LIMIT 1")
    fun observeLatestMoodForDay(epochDay: Long): Flow<MoodEntryEntity?>

    @Query("SELECT * FROM mood_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC")
    fun observeMoodsInRange(startDay: Long, endDay: Long): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries")
    suspend fun getAllMoodsSync(): List<MoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMood(mood: MoodEntryEntity)

    @Delete
    suspend fun deleteMood(mood: MoodEntryEntity)

    @Query("DELETE FROM mood_entries")
    suspend fun clearAll()
}

@Dao
interface WellbeingDao {
    @Query("SELECT * FROM screen_time_records WHERE epochDay = :epochDay ORDER BY usageMinutes DESC")
    fun observeScreenTimeForDay(epochDay: Long): Flow<List<ScreenTimeRecordEntity>>

    @Query("SELECT * FROM screen_time_records WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC")
    fun observeScreenTimeInRange(startDay: Long, endDay: Long): Flow<List<ScreenTimeRecordEntity>>

    @Query("SELECT * FROM screen_time_records")
    suspend fun getAllScreenTimeSync(): List<ScreenTimeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScreenTimeRecords(records: List<ScreenTimeRecordEntity>)

    @Query("DELETE FROM screen_time_records")
    suspend fun clearScreenTime()

    // Blocked / Monitored apps
    @Query("SELECT * FROM blocked_apps ORDER BY appName ASC")
    fun observeBlockedApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps")
    suspend fun getBlockedAppsSync(): List<BlockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedApp(app: BlockedAppEntity)

    @Delete
    suspend fun deleteBlockedApp(app: BlockedAppEntity)

    @Query("DELETE FROM blocked_apps")
    suspend fun clearBlockedApps()

    // Scroll Tax
    @Query("SELECT * FROM scroll_tax_entries ORDER BY timestamp DESC")
    fun observeScrollTaxEntries(): Flow<List<ScrollTaxEntryEntity>>

    @Query("SELECT * FROM scroll_tax_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY timestamp DESC")
    fun observeScrollTaxInRange(startDay: Long, endDay: Long): Flow<List<ScrollTaxEntryEntity>>

    @Query("SELECT * FROM scroll_tax_entries")
    suspend fun getAllScrollTaxSync(): List<ScrollTaxEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScrollTax(entry: ScrollTaxEntryEntity)

    @Query("DELETE FROM scroll_tax_entries")
    suspend fun clearScrollTax()

    // Phase 2: Screen Time snapshots & overrides
    @Query("SELECT * FROM daily_screen_snapshots WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC")
    fun observeDailySnapshotsInRange(startDay: Long, endDay: Long): Flow<List<DailyScreenSnapshotEntity>>

    @Query("SELECT * FROM daily_screen_snapshots WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getDailySnapshotSync(epochDay: Long): DailyScreenSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySnapshot(snapshot: DailyScreenSnapshotEntity)

    @Query("SELECT * FROM daily_app_usage_snapshots WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY foregroundMs DESC")
    fun observeAppSnapshotsInRange(startDay: Long, endDay: Long): Flow<List<DailyAppUsageSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSnapshots(snapshots: List<DailyAppUsageSnapshotEntity>)

    @Query("SELECT * FROM app_category_overrides")
    fun observeCategoryOverrides(): Flow<List<AppCategoryOverrideEntity>>

    @Query("SELECT * FROM app_category_overrides")
    suspend fun getCategoryOverridesSync(): List<AppCategoryOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryOverride(override: AppCategoryOverrideEntity)

    @Query("DELETE FROM app_category_overrides WHERE packageName = :packageName")
    suspend fun deleteCategoryOverride(packageName: String)

    // Metadata-only notification counts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotificationMeta(meta: NotificationEventMetaEntity)

    @Query("SELECT COUNT(*) FROM notification_events_meta WHERE epochDay = :epochDay")
    suspend fun countNotificationsForDay(epochDay: Long): Int

    @Query("SELECT COUNT(*) FROM notification_events_meta WHERE epochDay = :epochDay")
    fun observeNotificationCountForDay(epochDay: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notification_events_meta WHERE epochDay BETWEEN :startDay AND :endDay")
    fun observeNotificationCountInRange(startDay: Long, endDay: Long): Flow<Int>

    @Query("DELETE FROM notification_events_meta WHERE epochDay < :cutoffEpochDay")
    suspend fun pruneOldNotificationMeta(cutoffEpochDay: Long)

    @Query("DELETE FROM daily_screen_snapshots")
    suspend fun clearDailySnapshots()

    @Query("DELETE FROM daily_app_usage_snapshots")
    suspend fun clearAppSnapshots()

    @Query("DELETE FROM app_category_overrides")
    suspend fun clearCategoryOverrides()

    @Query("DELETE FROM notification_events_meta")
    suspend fun clearNotificationMeta()
}

@Dao
interface CoachAndCaptureDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM quick_captures ORDER BY createdAt DESC")
    fun observeQuickCaptures(): Flow<List<QuickCaptureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickCapture(capture: QuickCaptureEntity)

    @Delete
    suspend fun deleteQuickCapture(capture: QuickCaptureEntity)

    @Query("DELETE FROM quick_captures")
    suspend fun clearQuickCaptures()

    @Query("SELECT * FROM life_timeline_entries WHERE epochDay = :epochDay ORDER BY startMinutes ASC")
    fun observeTimelineForDay(epochDay: Long): Flow<List<LifeTimelineEntryEntity>>

    @Query("SELECT * FROM life_timeline_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay DESC, startMinutes ASC")
    fun observeTimelineInRange(startDay: Long, endDay: Long): Flow<List<LifeTimelineEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimelineEntry(entry: LifeTimelineEntryEntity)

    @Delete
    suspend fun deleteTimelineEntry(entry: LifeTimelineEntryEntity)

    @Query("DELETE FROM life_timeline_entries")
    suspend fun clearTimeline()
}

@Dao
interface IdeaDao {
    @Query("SELECT * FROM ideas ORDER BY createdAt DESC")
    fun observeAllIdeas(): Flow<List<IdeaEntity>>

    @Query("SELECT * FROM ideas WHERE id = :id LIMIT 1")
    suspend fun getIdeaById(id: String): IdeaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIdea(idea: IdeaEntity)

    @Delete
    suspend fun deleteIdea(idea: IdeaEntity)

    @Query("DELETE FROM ideas")
    suspend fun clearAll()
}

@Dao
interface IgnitionDao {
    @Query("SELECT * FROM ignition_records ORDER BY timestamp DESC")
    fun observeAllRecords(): Flow<List<IgnitionRecordEntity>>

    @Query("SELECT * FROM ignition_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: String): IgnitionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: IgnitionRecordEntity)

    @Query("DELETE FROM ignition_records")
    suspend fun clearAll()
}
