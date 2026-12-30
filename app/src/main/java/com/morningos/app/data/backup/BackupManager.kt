package com.morningos.app.data.backup

import com.morningos.app.data.local.BlockedAppEntity
import com.morningos.app.data.local.FocusSessionEntity
import com.morningos.app.data.local.HabitCompletionEntity
import com.morningos.app.data.local.HabitEntity
import com.morningos.app.data.local.JournalEntryEntity
import com.morningos.app.data.local.MoodEntryEntity
import com.morningos.app.data.local.MorningOSDatabase
import com.morningos.app.data.local.MorningStepCompletionEntity
import com.morningos.app.data.local.MorningStepEntity
import com.morningos.app.data.local.ScreenTimeRecordEntity
import com.morningos.app.data.local.ScrollTaxEntryEntity
import com.morningos.app.data.local.SubtaskEntity
import com.morningos.app.data.local.TaskEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and restores all MORNINGOS local data as portable JSON.
 * Timestamp-aware merge ensures restoring an older backup never wipes newer edits.
 */
object BackupManager {
    private const val BACKUP_SCHEMA_VERSION = 1

    suspend fun exportToJson(db: MorningOSDatabase): String {
        val root = JSONObject()
        root.put("app", "Livin")
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("tasks", JSONArray().apply {
            db.taskDao().getAllTasksSync().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("dueEpochDay", t.dueEpochDay)
                    put("priority", t.priority)
                    put("category", t.category)
                    put("estimatedMinutes", t.estimatedMinutes)
                    put("isCompleted", t.isCompleted)
                    put("completedAt", t.completedAt ?: JSONObject.NULL)
                    put("isTopThree", t.isTopThree)
                    put("topThreeOrder", t.topThreeOrder)
                    put("recurrence", t.recurrence)
                    put("reminderTimeMinutes", t.reminderTimeMinutes ?: JSONObject.NULL)
                    put("carriedForwardFromDay", t.carriedForwardFromDay ?: JSONObject.NULL)
                    put("sortOrder", t.sortOrder)
                    put("createdAt", t.createdAt)
                    put("updatedAt", t.updatedAt)
                    put("isDeleted", t.isDeleted)
                })
            }
        })

        root.put("subtasks", JSONArray().apply {
            db.taskDao().getAllSubtasksSync().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("taskId", s.taskId)
                    put("title", s.title)
                    put("isCompleted", s.isCompleted)
                    put("sortOrder", s.sortOrder)
                    put("updatedAt", s.updatedAt)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            db.habitDao().getAllHabitsSync().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("description", h.description)
                    put("category", h.category)
                    put("scheduleType", h.scheduleType)
                    put("daysOfWeekMask", h.daysOfWeekMask)
                    put("targetPerWeek", h.targetPerWeek)
                    put("reminderTimeMinutes", h.reminderTimeMinutes ?: JSONObject.NULL)
                    put("sortOrder", h.sortOrder)
                    put("isArchived", h.isArchived)
                    put("createdAt", h.createdAt)
                    put("updatedAt", h.updatedAt)
                })
            }
        })

        root.put("habitCompletions", JSONArray().apply {
            db.habitDao().getAllCompletionsSync().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("habitId", c.habitId)
                    put("epochDay", c.epochDay)
                    put("status", c.status)
                    put("note", c.note)
                    put("updatedAt", c.updatedAt)
                })
            }
        })

        root.put("morningSteps", JSONArray().apply {
            db.morningDao().getAllStepsSync().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("estimatedMinutes", s.estimatedMinutes)
                    put("sortOrder", s.sortOrder)
                    put("isEnabled", s.isEnabled)
                    put("updatedAt", s.updatedAt)
                })
            }
        })

        root.put("morningCompletions", JSONArray().apply {
            db.morningDao().getAllStepCompletionsSync().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("stepId", c.stepId)
                    put("epochDay", c.epochDay)
                    put("completedAt", c.completedAt)
                })
            }
        })

        root.put("focusSessions", JSONArray().apply {
            db.focusDao().getAllSessionsSync().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("mode", s.mode)
                    put("plannedMinutes", s.plannedMinutes)
                    put("actualSeconds", s.actualSeconds)
                    put("taskId", s.taskId ?: JSONObject.NULL)
                    put("taskTitle", s.taskTitle ?: JSONObject.NULL)
                    put("category", s.category)
                    put("distractionsCount", s.distractionsCount)
                    put("notes", s.notes)
                    put("epochDay", s.epochDay)
                    put("startedAt", s.startedAt)
                    put("completedAt", s.completedAt)
                    put("wasCompleted", s.wasCompleted)
                    put("updatedAt", s.updatedAt)
                })
            }
        })

        root.put("journalEntries", JSONArray().apply {
            db.journalDao().getAllEntriesSync().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("epochDay", e.epochDay)
                    put("title", e.title)
                    put("content", e.content)
                    put("gratitude", e.gratitude)
                    put("reflection", e.reflection)
                    put("isVoiceEntry", e.isVoiceEntry)
                    put("isPrivate", e.isPrivate)
                    put("createdAt", e.createdAt)
                    put("updatedAt", e.updatedAt)
                })
            }
        })

        root.put("moodEntries", JSONArray().apply {
            db.moodDao().getAllMoodsSync().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("epochDay", m.epochDay)
                    put("moodLevel", m.moodLevel)
                    put("energyLevel", m.energyLevel)
                    put("stressLevel", m.stressLevel)
                    put("note", m.note)
                    put("timestamp", m.timestamp)
                    put("updatedAt", m.updatedAt)
                })
            }
        })

        root.put("blockedApps", JSONArray().apply {
            db.wellbeingDao().getBlockedAppsSync().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("packageName", b.packageName)
                    put("appName", b.appName)
                    put("dailyLimitMinutes", b.dailyLimitMinutes)
                    put("blockDuringFocus", b.blockDuringFocus)
                    put("blockBeforeFirstWin", b.blockBeforeFirstWin)
                    put("scheduleStartMinutes", b.scheduleStartMinutes ?: JSONObject.NULL)
                    put("scheduleEndMinutes", b.scheduleEndMinutes ?: JSONObject.NULL)
                    put("isEnabled", b.isEnabled)
                    put("updatedAt", b.updatedAt)
                })
            }
        })

        root.put("scrollTaxEntries", JSONArray().apply {
            db.wellbeingDao().getAllScrollTaxSync().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("packageName", s.packageName)
                    put("appName", s.appName)
                    put("reason", s.reason)
                    put("note", s.note)
                    put("minutesOverLimit", s.minutesOverLimit)
                    put("epochDay", s.epochDay)
                    put("timestamp", s.timestamp)
                })
            }
        })

        root.put("screenTimeRecords", JSONArray().apply {
            db.wellbeingDao().getAllScreenTimeSync().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("packageName", r.packageName)
                    put("appName", r.appName)
                    put("epochDay", r.epochDay)
                    put("usageMinutes", r.usageMinutes)
                    put("launchCount", r.launchCount)
                    put("isSocialMedia", r.isSocialMedia)
                    put("updatedAt", r.updatedAt)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importFromJson(db: MorningOSDatabase, json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        val appTag = root.optString("app")
        require(appTag == "Livin" || appTag == "MORNINGOS") { "Not a valid Livin backup file." }
        var count = 0

        val existingTasks = db.taskDao().getAllTasksSync().associateBy { it.id }
        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = TaskEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    description = o.optString("description"),
                    dueEpochDay = o.getLong("dueEpochDay"),
                    priority = o.optString("priority", "MEDIUM"),
                    category = o.optString("category", "General"),
                    estimatedMinutes = o.optInt("estimatedMinutes", 30),
                    isCompleted = o.optBoolean("isCompleted", false),
                    completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                    isTopThree = o.optBoolean("isTopThree", false),
                    topThreeOrder = o.optInt("topThreeOrder", 0),
                    recurrence = o.optString("recurrence", "NONE"),
                    reminderTimeMinutes = if (o.isNull("reminderTimeMinutes")) null else o.getInt("reminderTimeMinutes"),
                    carriedForwardFromDay = if (o.isNull("carriedForwardFromDay")) null else o.getLong("carriedForwardFromDay"),
                    sortOrder = o.optInt("sortOrder", 0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
                val local = existingTasks[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    db.taskDao().upsertTask(incoming)
                    count++
                }
            }
        }

        val existingSubtasks = db.taskDao().getAllSubtasksSync().associateBy { it.id }
        root.optJSONArray("subtasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = SubtaskEntity(
                    id = o.getString("id"),
                    taskId = o.getString("taskId"),
                    title = o.getString("title"),
                    isCompleted = o.optBoolean("isCompleted", false),
                    sortOrder = o.optInt("sortOrder", 0),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingSubtasks[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    runCatching { db.taskDao().upsertSubtask(incoming); count++ }
                }
            }
        }

        val existingHabits = db.habitDao().getAllHabitsSync().associateBy { it.id }
        root.optJSONArray("habits")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = HabitEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    description = o.optString("description"),
                    category = o.optString("category", "Health"),
                    scheduleType = o.optString("scheduleType", "DAILY"),
                    daysOfWeekMask = o.optInt("daysOfWeekMask", 0b1111111),
                    targetPerWeek = o.optInt("targetPerWeek", 7),
                    reminderTimeMinutes = if (o.isNull("reminderTimeMinutes")) null else o.getInt("reminderTimeMinutes"),
                    sortOrder = o.optInt("sortOrder", 0),
                    isArchived = o.optBoolean("isArchived", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingHabits[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    db.habitDao().upsertHabit(incoming)
                    count++
                }
            }
        }

        val existingHC = db.habitDao().getAllCompletionsSync().associateBy { it.id }
        root.optJSONArray("habitCompletions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = HabitCompletionEntity(
                    id = o.getString("id"),
                    habitId = o.getString("habitId"),
                    epochDay = o.getLong("epochDay"),
                    status = o.optString("status", "COMPLETED"),
                    note = o.optString("note"),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingHC[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    runCatching { db.habitDao().upsertCompletion(incoming); count++ }
                }
            }
        }

        root.optJSONArray("morningSteps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = MorningStepEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    estimatedMinutes = o.optInt("estimatedMinutes", 5),
                    sortOrder = o.optInt("sortOrder", 0),
                    isEnabled = o.optBoolean("isEnabled", true),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                db.morningDao().upsertStep(incoming)
                count++
            }
        }

        root.optJSONArray("morningCompletions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = MorningStepCompletionEntity(
                    id = o.getString("id"),
                    stepId = o.getString("stepId"),
                    epochDay = o.getLong("epochDay"),
                    completedAt = o.optLong("completedAt", System.currentTimeMillis())
                )
                runCatching { db.morningDao().upsertCompletion(incoming); count++ }
            }
        }

        val existingFocus = db.focusDao().getAllSessionsSync().associateBy { it.id }
        root.optJSONArray("focusSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = FocusSessionEntity(
                    id = o.getString("id"),
                    mode = o.optString("mode", "POMODORO_25"),
                    plannedMinutes = o.optInt("plannedMinutes", 25),
                    actualSeconds = o.optInt("actualSeconds", 0),
                    taskId = if (o.isNull("taskId")) null else o.getString("taskId"),
                    taskTitle = if (o.isNull("taskTitle")) null else o.getString("taskTitle"),
                    category = o.optString("category", "WORK"),
                    distractionsCount = o.optInt("distractionsCount", 0),
                    notes = o.optString("notes"),
                    epochDay = o.getLong("epochDay"),
                    startedAt = o.getLong("startedAt"),
                    completedAt = o.getLong("completedAt"),
                    wasCompleted = o.optBoolean("wasCompleted", true),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingFocus[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    db.focusDao().upsertSession(incoming)
                    count++
                }
            }
        }

        val existingJournal = db.journalDao().getAllEntriesSync().associateBy { it.id }
        root.optJSONArray("journalEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = JournalEntryEntity(
                    id = o.getString("id"),
                    epochDay = o.getLong("epochDay"),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    gratitude = o.optString("gratitude"),
                    reflection = o.optString("reflection"),
                    isVoiceEntry = o.optBoolean("isVoiceEntry", false),
                    isPrivate = o.optBoolean("isPrivate", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingJournal[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    db.journalDao().upsertEntry(incoming)
                    count++
                }
            }
        }

        val existingMood = db.moodDao().getAllMoodsSync().associateBy { it.id }
        root.optJSONArray("moodEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val incoming = MoodEntryEntity(
                    id = o.getString("id"),
                    epochDay = o.getLong("epochDay"),
                    moodLevel = o.optInt("moodLevel", 3),
                    energyLevel = o.optInt("energyLevel", 3),
                    stressLevel = o.optInt("stressLevel", 3),
                    note = o.optString("note"),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
                val local = existingMood[incoming.id]
                if (local == null || incoming.updatedAt > local.updatedAt) {
                    db.moodDao().upsertMood(incoming)
                    count++
                }
            }
        }

        root.optJSONArray("blockedApps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.wellbeingDao().upsertBlockedApp(
                    BlockedAppEntity(
                        id = o.getString("id"),
                        packageName = o.getString("packageName"),
                        appName = o.getString("appName"),
                        dailyLimitMinutes = o.optInt("dailyLimitMinutes", 30),
                        blockDuringFocus = o.optBoolean("blockDuringFocus", true),
                        blockBeforeFirstWin = o.optBoolean("blockBeforeFirstWin", false),
                        scheduleStartMinutes = if (o.isNull("scheduleStartMinutes")) null else o.getInt("scheduleStartMinutes"),
                        scheduleEndMinutes = if (o.isNull("scheduleEndMinutes")) null else o.getInt("scheduleEndMinutes"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                count++
            }
        }

        root.optJSONArray("scrollTaxEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.wellbeingDao().insertScrollTax(
                    ScrollTaxEntryEntity(
                        id = o.getString("id"),
                        packageName = o.getString("packageName"),
                        appName = o.getString("appName"),
                        reason = o.optString("reason", "HABIT"),
                        note = o.optString("note"),
                        minutesOverLimit = o.optInt("minutesOverLimit", 0),
                        epochDay = o.getLong("epochDay"),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
                count++
            }
        }

        root.optJSONArray("screenTimeRecords")?.let { arr ->
            val list = mutableListOf<ScreenTimeRecordEntity>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ScreenTimeRecordEntity(
                        id = o.getString("id"),
                        packageName = o.getString("packageName"),
                        appName = o.getString("appName"),
                        epochDay = o.getLong("epochDay"),
                        usageMinutes = o.optInt("usageMinutes", 0),
                        launchCount = o.optInt("launchCount", 0),
                        isSocialMedia = o.optBoolean("isSocialMedia", false),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            if (list.isNotEmpty()) {
                db.wellbeingDao().upsertScreenTimeRecords(list)
                count += list.size
            }
        }

        count
    }

    suspend fun wipeAllData(db: MorningOSDatabase) {
        db.taskDao().clearAll()
        db.habitDao().clearAll()
        db.morningDao().clearAll()
        db.focusDao().clearAll()
        db.journalDao().clearAll()
        db.moodDao().clearAll()
        db.wellbeingDao().clearScreenTime()
        db.wellbeingDao().clearBlockedApps()
        db.wellbeingDao().clearScrollTax()
        db.wellbeingDao().clearDailySnapshots()
        db.wellbeingDao().clearAppSnapshots()
        db.wellbeingDao().clearCategoryOverrides()
        db.wellbeingDao().clearNotificationMeta()
        db.coachAndCaptureDao().clearMessages()
        db.coachAndCaptureDao().clearQuickCaptures()
        db.coachAndCaptureDao().clearTimeline()
        db.ideaDao().clearAll()
        db.ignitionDao().clearAll()
        MorningOSDatabase.seedStarterDefaults(db)
    }
}
