package com.morningos.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        MorningStepEntity::class,
        MorningStepCompletionEntity::class,
        FocusSessionEntity::class,
        JournalEntryEntity::class,
        MoodEntryEntity::class,
        ScreenTimeRecordEntity::class,
        BlockedAppEntity::class,
        ScrollTaxEntryEntity::class,
        ChatMessageEntity::class,
        QuickCaptureEntity::class,
        LifeTimelineEntryEntity::class,
        AppCategoryOverrideEntity::class,
        DailyScreenSnapshotEntity::class,
        DailyAppUsageSnapshotEntity::class,
        NotificationEventMetaEntity::class,
        IdeaEntity::class,
        IgnitionRecordEntity::class,
    ],
    version = 4,
    exportSchema = true
)
abstract class MorningOSDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun morningDao(): MorningDao
    abstract fun focusDao(): FocusDao
    abstract fun journalDao(): JournalDao
    abstract fun moodDao(): MoodDao
    abstract fun wellbeingDao(): WellbeingDao
    abstract fun coachAndCaptureDao(): CoachAndCaptureDao
    abstract fun ideaDao(): IdeaDao
    abstract fun ignitionDao(): IgnitionDao

    companion object {
        @Volatile
        private var INSTANCE: MorningOSDatabase? = null

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_category_overrides` (
                        `packageName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_screen_snapshots` (
                        `epochDay` INTEGER NOT NULL,
                        `totalDurationMs` INTEGER NOT NULL,
                        `totalMinutes` INTEGER NOT NULL,
                        `screenWakes` INTEGER NOT NULL,
                        `firstWakeTimestampMs` INTEGER,
                        `avgSessionSeconds` INTEGER,
                        `notificationCount` INTEGER,
                        `hourlyBucketsJson` TEXT NOT NULL,
                        `categoryTotalsJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`epochDay`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_app_usage_snapshots` (
                        `id` TEXT NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `foregroundMs` INTEGER NOT NULL,
                        `usageMinutes` INTEGER NOT NULL,
                        `openCount` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `hourlyMsJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_app_usage_snapshots_epochDay` ON `daily_app_usage_snapshots` (`epochDay`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_app_usage_snapshots_packageName_epochDay` ON `daily_app_usage_snapshots` (`packageName`, `epochDay`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notification_events_meta` (
                        `id` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_events_meta_epochDay` ON `notification_events_meta` (`epochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_events_meta_packageName_epochDay` ON `notification_events_meta` (`packageName`, `epochDay`)")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ideas` (
                        `id` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `tag` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `promotedTaskId` TEXT,
                        `movedToJournalId` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ideas_createdAt` ON `ideas` (`createdAt`)")
                // Migrate any existing IDEA rows from quick_captures safely without losing them
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `ideas` (`id`, `text`, `tag`, `createdAt`, `updatedAt`, `promotedTaskId`, `movedToJournalId`)
                    SELECT `id`, `content`, '', `createdAt`, `createdAt`, `convertedTaskId`, NULL
                    FROM `quick_captures`
                    WHERE `captureType` = 'IDEA'
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ignition_records` (
                        `id` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `avoidedTask` TEXT NOT NULL,
                        `linkedTaskId` TEXT,
                        `frictionTag` TEXT,
                        `tinyStep` TEXT NOT NULL,
                        `plannedDurationSec` INTEGER NOT NULL,
                        `actualDurationSec` INTEGER NOT NULL,
                        `outcome` TEXT,
                        `linkedFocusSessionId` TEXT,
                        `completionState` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ignition_records_timestamp` ON `ignition_records` (`timestamp`)")
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `journal_entries` ADD COLUMN `isDraft` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): MorningOSDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): MorningOSDatabase {
            return Room.databaseBuilder(
                context,
                MorningOSDatabase::class.java,
                "morningos.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedStarterDefaults(getInstance(context))
                        }
                    }
                })
                .build()
        }

        /**
         * Seeds only structural defaults (customizable Morning Protocol checklist & Instagram monitor rule).
         * Does NOT fabricate fake tasks, fake stats, fake journal entries, or fake streaks.
         */
        suspend fun seedStarterDefaults(db: MorningOSDatabase) {
            val existingSteps = db.morningDao().getAllStepsSync()
            if (existingSteps.isEmpty()) {
                val defaultSteps = listOf(
                    MorningStepEntity(id = "step_wake", title = "Wake up on time", estimatedMinutes = 2, sortOrder = 0),
                    MorningStepEntity(id = "step_water", title = "Drink a full glass of water", estimatedMinutes = 2, sortOrder = 1),
                    MorningStepEntity(id = "step_bed", title = "Make your bed", estimatedMinutes = 3, sortOrder = 2),
                    MorningStepEntity(id = "step_exercise", title = "Move or exercise", estimatedMinutes = 20, sortOrder = 3),
                    MorningStepEntity(id = "step_read", title = "Read something meaningful", estimatedMinutes = 15, sortOrder = 4),
                    MorningStepEntity(id = "step_plan", title = "Plan your three priorities", estimatedMinutes = 5, sortOrder = 5),
                    MorningStepEntity(id = "step_focus", title = "Start first deep-work session", estimatedMinutes = 25, sortOrder = 6),
                )
                db.morningDao().upsertSteps(defaultSteps)
            }
            val existingBlocked = db.wellbeingDao().getBlockedAppsSync()
            if (existingBlocked.isEmpty()) {
                db.wellbeingDao().upsertBlockedApp(
                    BlockedAppEntity(
                        id = "app_instagram",
                        packageName = "com.instagram.android",
                        appName = "Instagram",
                        dailyLimitMinutes = 30,
                        blockDuringFocus = true,
                        blockBeforeFirstWin = true,
                        isEnabled = true
                    )
                )
            }
        }
    }
}
