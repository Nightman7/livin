package com.morningos.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.backup.BackupManager
import com.morningos.app.data.local.AppCategory
import com.morningos.app.data.local.AppCategoryOverrideEntity
import com.morningos.app.data.local.BlockedAppEntity
import com.morningos.app.data.local.ChatMessageEntity
import com.morningos.app.data.local.DailyAppUsageSnapshotEntity
import com.morningos.app.data.local.DailyScreenSnapshotEntity
import com.morningos.app.data.local.FocusMode
import com.morningos.app.data.local.FocusSessionEntity
import com.morningos.app.data.local.HabitCompletionEntity
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.data.local.HabitEntity
import com.morningos.app.data.local.HabitScheduleType
import com.morningos.app.data.local.IdeaEntity
import com.morningos.app.data.local.IgnitionRecordEntity
import com.morningos.app.data.local.JournalEntryEntity
import com.morningos.app.data.local.LifeTimelineEntryEntity
import com.morningos.app.data.local.MoodEntryEntity
import com.morningos.app.data.local.MorningStepCompletionEntity
import com.morningos.app.data.local.priorityEnum
import com.morningos.app.data.local.MorningStepEntity
import com.morningos.app.data.local.QuickCaptureEntity
import com.morningos.app.data.local.ScreenTimeRecordEntity
import com.morningos.app.data.local.ScrollTaxEntryEntity
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.data.local.SubtaskEntity
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.data.local.TaskRecurrence
import com.morningos.app.data.local.TimelineCategory
import com.morningos.app.data.prefs.AiProviderType
import com.morningos.app.data.prefs.AppIconStyle
import com.morningos.app.data.prefs.UserPreferences
import com.morningos.app.data.remote.AiCoachClient
import com.morningos.app.data.remote.AiCoachRequest
import com.morningos.app.data.remote.DiscoveredModel
import com.morningos.app.data.remote.SupabaseSyncClient
import com.morningos.app.data.security.SecureKeyStore
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.domain.HabitStats
import com.morningos.app.domain.WeeklyIntelligenceReport
import com.morningos.app.service.ActiveFocusState
import com.morningos.app.service.FocusTimerController
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.ThemeMode
import com.morningos.app.wellbeing.GuardCache
import com.morningos.app.wellbeing.MorningNotificationCounterService
import com.morningos.app.wellbeing.ScreenTimeEngine
import com.morningos.app.wellbeing.UsageStatsHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class ScreenTimeUiState(
    val dailySnapshots: List<DailyScreenSnapshotEntity> = emptyList(),
    val appSnapshots: List<DailyAppUsageSnapshotEntity> = emptyList(),
    val categoryOverrides: Map<String, AppCategory> = emptyMap(),
    val hasUsageAccess: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val todayNotificationCount: Int = 0,
    val isRefreshing: Boolean = false
)

data class MorningOSUiState(
    val todayEpochDay: Long = AnalyticsEngine.todayEpochDay(),
    val preferences: UserPreferences = UserPreferences(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasksByTask: Map<String, List<SubtaskEntity>> = emptyMap(),
    val overdueCount: Int = 0,
    val habits: List<HabitEntity> = emptyList(),
    val habitCompletions: List<HabitCompletionEntity> = emptyList(),
    val habitStatsMap: Map<String, HabitStats> = emptyMap(),
    val morningSteps: List<MorningStepEntity> = emptyList(),
    val morningCompletionsToday: Set<String> = emptySet(),
    val morningSkippedToday: Set<String> = emptySet(),
    val morningAllCompletions: List<MorningStepCompletionEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val activeFocus: ActiveFocusState = ActiveFocusState(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val journalDrafts: List<JournalEntryEntity> = emptyList(),
    val moodEntries: List<MoodEntryEntity> = emptyList(),
    val screenTimeToday: List<ScreenTimeRecordEntity> = emptyList(),
    val screenTimeAll: List<ScreenTimeRecordEntity> = emptyList(),
    val blockedApps: List<BlockedAppEntity> = emptyList(),
    val scrollTaxEntries: List<ScrollTaxEntryEntity> = emptyList(),
    val chatMessages: List<ChatMessageEntity> = emptyList(),
    val quickCaptures: List<QuickCaptureEntity> = emptyList(),
    val timelineEntries: List<LifeTimelineEntryEntity> = emptyList(),
    val weeklyReport: WeeklyIntelligenceReport? = null,
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityGuard: Boolean = false,
    val hasUpiSafeGuard: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val aiApiKeyConfigured: Boolean = false,
    val supabaseConfigured: Boolean = false,
    val isCoachLoading: Boolean = false,
    val isTestingAi: Boolean = false,
    val aiTestStatus: String? = null,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
) {
    val todayTasks: List<TaskEntity>
        get() = tasks.filter { !it.isDeleted && it.dueEpochDay == todayEpochDay }

    val topThreeTasks: List<TaskEntity>
        get() = todayTasks.filter { it.isTopThree }.sortedBy { it.topThreeOrder }.take(3)

    val firstWinCompletedToday: Boolean
        get() = morningCompletionsToday.isNotEmpty() ||
            todayTasks.any { it.isCompleted } ||
            focusSessions.any { it.epochDay == todayEpochDay && it.wasCompleted && it.mode != FocusMode.BREAK.name }

    val todayFocusMinutes: Int
        get() = focusSessions
            .filter { it.epochDay == todayEpochDay && it.mode != FocusMode.BREAK.name }
            .sumOf { (it.actualSeconds / 60).coerceAtLeast(if (it.wasCompleted) it.plannedMinutes else 0) }

    val instagramMinutesToday: Int
        get() = screenTimeToday.firstOrNull { it.packageName == "com.instagram.android" }?.usageMinutes ?: 0

    val todayMood: MoodEntryEntity?
        get() = moodEntries.firstOrNull { it.epochDay == todayEpochDay }

    val morningProgressFraction: Float
        get() = if (morningSteps.isEmpty()) 0f else morningCompletionsToday.size.toFloat() / morningSteps.size.toFloat()

    val dailyProgressFraction: Float
        get() {
            val active = todayTasks.filter { !it.isDeleted }
            val weightedTaskTotal = active.sumOf { it.priorityEnum().weight }.coerceAtLeast(1)
            val weightedTaskDone = active.filter { it.isCompleted }.sumOf { it.priorityEnum().weight }
            val taskRatio = weightedTaskDone.toFloat() / weightedTaskTotal.toFloat()
            val focusRatio = (todayFocusMinutes.toFloat() / preferences.dailyFocusGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
            val morningRatio = morningProgressFraction
            return if (active.isEmpty() && morningSteps.isEmpty()) focusRatio
            else (taskRatio * 0.45f + focusRatio * 0.35f + morningRatio * 0.2f).coerceIn(0f, 1f)
        }
}

class MorningOSViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MorningOSApplication
    private val db = app.container.database
    private val prefsRepo = app.container.preferences
    private val secureKeys = app.container.secureKeys

    private val _isCoachLoading = MutableStateFlow(false)
    private val _isTestingAi = MutableStateFlow(false)
    private val _aiTestStatus = MutableStateFlow<String?>(null)
    private val _discoveredModels = MutableStateFlow<List<DiscoveredModel>>(emptyList())
    private val _isDiscoveringModels = MutableStateFlow(false)
    private val _modelDiscoveryError = MutableStateFlow<String?>(null)
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _permissionsTick = MutableStateFlow(0)
    private val _isRefreshingScreenTime = MutableStateFlow(false)
    private val screenTimeRefreshInFlight = AtomicBoolean(false)
    private var hasBackfilledScreenTime = false
    private val morningSkipPrefs by lazy {
        app.getSharedPreferences("morningos_morning_skips", android.content.Context.MODE_PRIVATE)
    }
    private fun todaySkipKey(): String = "skipped_${java.time.LocalDate.now()}"
    private fun readSkippedToday(): Set<String> =
        morningSkipPrefs.getStringSet(todaySkipKey(), emptySet())?.toSet().orEmpty()
    private var currentCoachJob: Job? = null
    private val _aiKeyConfigured = MutableStateFlow(
        secureKeys.getSecret(SecureKeyStore.KEY_AI_API_KEY).isNotBlank()
    )

    val discoveredModels: StateFlow<List<DiscoveredModel>> = _discoveredModels.asStateFlow()
    val isDiscoveringModels: StateFlow<Boolean> = _isDiscoveringModels.asStateFlow()
    val modelDiscoveryError: StateFlow<String?> = _modelDiscoveryError.asStateFlow()
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val ideas: StateFlow<List<IdeaEntity>> = db.ideaDao().observeAllIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ignitionRecords: StateFlow<List<IgnitionRecordEntity>> = db.ignitionDao().observeAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val screenTimeState: StateFlow<ScreenTimeUiState> = combine(
        db.wellbeingDao().observeDailySnapshotsInRange(
            AnalyticsEngine.todayEpochDay() - 35,
            AnalyticsEngine.todayEpochDay()
        ),
        db.wellbeingDao().observeAppSnapshotsInRange(
            AnalyticsEngine.todayEpochDay() - 35,
            AnalyticsEngine.todayEpochDay()
        ),
        db.wellbeingDao().observeCategoryOverrides(),
        db.wellbeingDao().observeNotificationCountForDay(AnalyticsEngine.todayEpochDay()),
        combine(_permissionsTick, _isRefreshingScreenTime) { _, r -> r }
    ) { daily, apps, overrides, todayNotifs, refreshing ->
        ScreenTimeUiState(
            dailySnapshots = daily,
            appSnapshots = apps,
            categoryOverrides = overrides.associate { it.packageName to AppCategory.fromName(it.category) },
            hasUsageAccess = UsageStatsHelper.hasUsageAccess(app),
            hasNotificationAccess = MorningNotificationCounterService.isNotificationAccessEnabled(app),
            todayNotificationCount = todayNotifs,
            isRefreshing = refreshing
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScreenTimeUiState())

    // Intermediate combined flows (Kotlin combine supports up to 5 args cleanly)
    private val tasksFlow = combine(
        db.taskDao().observeAllTasks(),
        db.taskDao().observeAllSubtasks()
    ) { tasks, subtasks -> tasks to subtasks.groupBy { it.taskId } }

    private val habitsAndMorningFlow = combine(
        db.habitDao().observeActiveHabits(),
        db.habitDao().observeAllCompletions(),
        db.morningDao().observeSteps(),
        db.morningDao().observeCompletionsInRange(
            AnalyticsEngine.todayEpochDay() - 30,
            AnalyticsEngine.todayEpochDay()
        )
    ) { habits, completions, steps, morningComps ->
        Quad(habits, completions, steps, morningComps)
    }

    private val journalAndMoodFlow = combine(
        combine(
            db.journalDao().observeAllEntries(),
            db.journalDao().observeDrafts()
        ) { published, drafts -> published to drafts },
        db.moodDao().observeAllMoods(),
        db.focusDao().observeAllSessions(),
        FocusTimerController.state
    ) { journalPair, mood, sessions, activeFocus ->
        Quad(journalPair, mood, sessions, activeFocus)
    }

    private val wellbeingFlow = combine(
        db.wellbeingDao().observeScreenTimeInRange(
            AnalyticsEngine.todayEpochDay() - 14,
            AnalyticsEngine.todayEpochDay()
        ),
        db.wellbeingDao().observeBlockedApps(),
        db.wellbeingDao().observeScrollTaxEntries()
    ) { screen, blocked, tax -> Triple(screen, blocked, tax) }

    private val miscFlow = combine(
        db.coachAndCaptureDao().observeMessages(),
        db.coachAndCaptureDao().observeQuickCaptures(),
        db.coachAndCaptureDao().observeTimelineInRange(
            AnalyticsEngine.todayEpochDay() - 14,
            AnalyticsEngine.todayEpochDay()
        ),
        _isCoachLoading,
        combine(_isSyncing, _isTestingAi, _aiTestStatus) { s, t, ts -> Triple(s, t, ts) }
    ) { msgs, caps, timeline, coachLoad, extraFlags ->
        Quint(msgs, caps, timeline, coachLoad, extraFlags)
    }

    val uiState: StateFlow<MorningOSUiState> = combine(
        prefsRepo.preferences,
        tasksFlow,
        habitsAndMorningFlow,
        journalAndMoodFlow,
        combine(wellbeingFlow, miscFlow, _statusMessage, _permissionsTick) { w, m, msg, _ ->
            Quad(w, m, msg, 0)
        }
    ) { prefs, tasksPair, hm, jm, extra ->
        val today = AnalyticsEngine.todayEpochDay()
        val (tasks, subtasks) = tasksPair
        val (habits, habitCompletions, morningSteps, morningAllComps) = hm
        val (journalPair, moods, focusSessions, activeFocus) = jm
        val (journal, journalDrafts) = journalPair
        val (wellbeing, misc, msg, _) = extra
        val (screenAll, blockedApps, scrollTax) = wellbeing
        val (msgs, captures, timeline, coachLoading, extraFlags) = misc
        val (syncing, testingAi, testStatus) = extraFlags

        val statsMap = habits.associate { h ->
            h.id to AnalyticsEngine.calculateHabitStats(h, habitCompletions, today, prefs.habitGraceDaysPerWeek)
        }

        val morningToday = morningAllComps.filter { it.epochDay == today }.map { it.stepId }.toSet()
        val overdue = tasks.count { !it.isDeleted && !it.isCompleted && it.dueEpochDay < today }
        val todayScreen = screenAll.filter { it.epochDay == today }.sortedByDescending { it.usageMinutes }
        val firstWinDone = morningToday.isNotEmpty() ||
            tasks.any { !it.isDeleted && it.dueEpochDay == today && it.isCompleted } ||
            focusSessions.any { it.epochDay == today && it.wasCompleted && it.mode != FocusMode.BREAK.name }

        // Keep Accessibility Guard cache strictly in sync with live rules, usage, and First Win status
        GuardCache.save(
            context = app,
            blockReelsOnly = prefs.blockInstagramReelsOnly,
            allowOneReelNoScroll = prefs.allowOneReelNoScroll,
            blockFullOnLimit = prefs.blockFullAppOnLimit,
            noIgBeforeFirstWin = prefs.noInstagramBeforeFirstWin,
            firstWinDoneToday = firstWinDone,
            defaultSocialLimit = prefs.dailySocialLimitMinutes,
            rules = blockedApps.associate { b ->
                b.packageName to GuardCache.RuleSnap(
                    appName = b.appName,
                    dailyLimitMinutes = b.dailyLimitMinutes,
                    blockDuringFocus = b.blockDuringFocus,
                    blockBeforeFirstWin = b.blockBeforeFirstWin,
                    isEnabled = b.isEnabled
                )
            },
            usageMinutes = todayScreen.associate { it.packageName to it.usageMinutes },
            appStyleName = prefs.appStyle.name,
            themeModeName = prefs.themeMode.name,
            accentOptionName = prefs.accentColor.name
        )

        val report = AnalyticsEngine.generateWeeklyReport(
            tasks = tasks,
            habits = habits,
            habitCompletions = habitCompletions,
            morningSteps = morningSteps,
            morningCompletions = morningAllComps,
            focusSessions = focusSessions,
            moods = moods,
            screenTime = screenAll,
            scrollTax = scrollTax,
            todayDay = today,
            dailyIgLimitMinutes = prefs.dailySocialLimitMinutes,
            blockReelsOnly = prefs.blockInstagramReelsOnly,
            allowOneReel = prefs.allowOneReelNoScroll,
            blockWholeAppOnLimit = prefs.blockFullAppOnLimit,
            requireFirstWin = prefs.noInstagramBeforeFirstWin
        )

        com.morningos.app.ui.components.MorningHaptics.enabled = prefs.hapticsEnabled

        MorningOSUiState(
            todayEpochDay = today,
            preferences = prefs,
            tasks = tasks,
            subtasksByTask = subtasks,
            overdueCount = overdue,
            habits = habits,
            habitCompletions = habitCompletions,
            habitStatsMap = statsMap,
            morningSteps = morningSteps,
            morningCompletionsToday = morningToday,
            morningSkippedToday = readSkippedToday(),
            morningAllCompletions = morningAllComps,
            focusSessions = focusSessions,
            activeFocus = activeFocus,
            journalEntries = journal,
            journalDrafts = journalDrafts,
            moodEntries = moods,
            screenTimeToday = todayScreen,
            screenTimeAll = screenAll,
            blockedApps = blockedApps,
            scrollTaxEntries = scrollTax,
            chatMessages = msgs,
            quickCaptures = captures,
            timelineEntries = timeline,
            weeklyReport = report,
            hasUsageAccess = UsageStatsHelper.hasUsageAccess(app),
            hasAccessibilityGuard = UsageStatsHelper.isAccessibilityGuardEnabled(app),
            hasUpiSafeGuard = com.morningos.app.wellbeing.UpiSafeGuardController.isRunning,
            hasOverlayPermission = UsageStatsHelper.hasOverlayPermission(app),
            aiApiKeyConfigured = _aiKeyConfigured.value,
            supabaseConfigured = prefs.supabaseUrl.isNotBlank() && prefs.supabaseUserId.isNotBlank(),
            isCoachLoading = coachLoading,
            isTestingAi = testingAi,
            aiTestStatus = testStatus,
            isSyncing = syncing,
            statusMessage = msg
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MorningOSUiState())

    init {
        refreshScreenTime()
        if (com.morningos.app.wellbeing.UpiSafeGuardController.isPersistedEnabled(app)) {
            com.morningos.app.wellbeing.UpiSafeGuardController.sync(app, true)
        }
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    private fun showMessage(msg: String) { _statusMessage.value = msg }

    fun refreshPermissionsAndUsage() {
        val persistedUpiSafe = com.morningos.app.wellbeing.UpiSafeGuardController.isPersistedEnabled(app)
        if (!persistedUpiSafe && uiState.value.preferences.upiSafeGuardEnabled) {
            viewModelScope.launch { prefsRepo.updateUpiSafeGuardEnabled(false) }
        } else if (persistedUpiSafe && UsageStatsHelper.hasUsageAccess(app) &&
            !com.morningos.app.wellbeing.UpiSafeGuardController.isRunning
        ) {
            com.morningos.app.wellbeing.UpiSafeGuardController.sync(app, true)
        }
        _permissionsTick.value++
        refreshScreenTime()
    }

    fun refreshScreenTime(backfillDays: Int = 7) {
        if (!screenTimeRefreshInFlight.compareAndSet(false, true)) return
        _isRefreshingScreenTime.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (!UsageStatsHelper.hasUsageAccess(app)) return@launch
                val today = AnalyticsEngine.todayEpochDay()
                val overrides = db.wellbeingDao().getCategoryOverridesSync()
                    .associate { it.packageName to AppCategory.fromName(it.category) }
                val notifEnabled = MorningNotificationCounterService.isNotificationAccessEnabled(app)

                val daysToProcess = if (!hasBackfilledScreenTime) {
                    hasBackfilledScreenTime = true
                    (backfillDays downTo 0).map { today - it.toLong() }
                } else {
                    listOf(today)
                }

                daysToProcess.forEach { day ->
                    // Skip historical days that already have a snapshot unless it's today or yesterday
                    if (day < today - 1 && db.wellbeingDao().getDailySnapshotSync(day) != null) return@forEach
                    val notifCount = if (notifEnabled) db.wellbeingDao().countNotificationsForDay(day) else null
                    val res = ScreenTimeEngine.queryDaySnapshot(
                        context = app,
                        epochDay = day,
                        overrides = overrides,
                        notificationCount = notifCount
                    ) ?: return@forEach
                    db.wellbeingDao().upsertDailySnapshot(res.daySnapshot)
                    if (res.appSnapshots.isNotEmpty()) {
                        db.wellbeingDao().upsertAppSnapshots(res.appSnapshots)
                    }
                    if (res.legacyRecords.isNotEmpty()) {
                        db.wellbeingDao().upsertScreenTimeRecords(res.legacyRecords)
                    }
                }
            } finally {
                screenTimeRefreshInFlight.set(false)
                _isRefreshingScreenTime.value = false
            }
        }
    }

    fun setAppCategoryOverride(packageName: String, category: AppCategory) {
        viewModelScope.launch(Dispatchers.IO) {
            db.wellbeingDao().upsertCategoryOverride(
                AppCategoryOverrideEntity(packageName = packageName, category = category.name)
            )
            // Rebuild today snapshot so hourly buckets & category totals reconcile immediately
            hasBackfilledScreenTime = false
            refreshScreenTime(backfillDays = 6)
        }
    }

    fun clearAppCategoryOverride(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.wellbeingDao().deleteCategoryOverride(packageName)
            hasBackfilledScreenTime = false
            refreshScreenTime(backfillDays = 6)
        }
    }

    // --- TASKS ---
    fun addOrUpdateTask(
        existingId: String? = null,
        title: String,
        description: String = "",
        dueEpochDay: Long = AnalyticsEngine.todayEpochDay(),
        priority: TaskPriority = TaskPriority.MEDIUM,
        category: String = "General",
        estimatedMinutes: Int = 30,
        isTopThree: Boolean = false,
        recurrence: TaskRecurrence = TaskRecurrence.NONE,
        reminderTimeMinutes: Int? = null,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = existingId?.let { db.taskDao().getTaskById(it) }
            val now = System.currentTimeMillis()
            val task = (existing ?: TaskEntity(title = title.trim(), dueEpochDay = dueEpochDay)).copy(
                title = title.trim(),
                description = description.trim(),
                dueEpochDay = dueEpochDay,
                priority = priority.name,
                category = category.trim().ifBlank { "General" },
                estimatedMinutes = estimatedMinutes.coerceIn(5, 600),
                isTopThree = isTopThree,
                recurrence = recurrence.name,
                reminderTimeMinutes = reminderTimeMinutes,
                updatedAt = now
            )
            db.taskDao().upsertTask(task)
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val nextDone = !task.isCompleted
            db.taskDao().upsertTask(
                task.copy(
                    isCompleted = nextDone,
                    completedAt = if (nextDone) now else null,
                    updatedAt = now
                )
            )
            // Schedule next recurrence ONLY when user completes it (never auto-complete!)
            if (nextDone && task.recurrence != TaskRecurrence.NONE.name) {
                val nextDay = when (TaskRecurrence.entries.firstOrNull { it.name == task.recurrence }) {
                    TaskRecurrence.DAILY -> task.dueEpochDay + 1
                    TaskRecurrence.WEEKDAYS -> {
                        var d = LocalDate.ofEpochDay(task.dueEpochDay).plusDays(1)
                        while (d.dayOfWeek.value >= 6) d = d.plusDays(1)
                        d.toEpochDay()
                    }
                    TaskRecurrence.WEEKLY -> task.dueEpochDay + 7
                    else -> null
                }
                if (nextDay != null) {
                    db.taskDao().upsertTask(
                        task.copy(
                            id = UUID.randomUUID().toString(),
                            dueEpochDay = nextDay,
                            isCompleted = false,
                            completedAt = null,
                            isTopThree = false,
                            carriedForwardFromDay = null,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    fun toggleTopThree(task: TaskEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentTop = uiState.value.topThreeTasks
            if (!task.isTopThree && currentTop.size >= 3) {
                showMessage("You already have three top priorities today. Unpin one first.")
                return@launch
            }
            db.taskDao().upsertTask(
                task.copy(
                    isTopThree = !task.isTopThree,
                    dueEpochDay = if (!task.isTopThree) AnalyticsEngine.todayEpochDay() else task.dueEpochDay,
                    topThreeOrder = if (!task.isTopThree) currentTop.size else 0,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.taskDao().softDeleteTask(taskId)
        }
    }

    fun carryForwardUnfinishedTasks() {
        viewModelScope.launch(Dispatchers.IO) {
            val today = AnalyticsEngine.todayEpochDay()
            val overdue = db.taskDao().getOverdueUnfinishedTasks(today)
            val now = System.currentTimeMillis()
            overdue.forEach { t ->
                db.taskDao().upsertTask(
                    t.copy(
                        dueEpochDay = today,
                        carriedForwardFromDay = t.carriedForwardFromDay ?: t.dueEpochDay,
                        updatedAt = now
                    )
                )
            }
            if (overdue.isNotEmpty()) {
                showMessage("Carried forward ${overdue.size} unfinished task${if (overdue.size == 1) "" else "s"} to today.")
            }
        }
    }

    fun addSubtask(taskId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.taskDao().upsertSubtask(SubtaskEntity(taskId = taskId, title = title.trim()))
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.taskDao().upsertSubtask(
                subtask.copy(isCompleted = !subtask.isCompleted, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun deleteSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.taskDao().deleteSubtask(subtask) }
    }

    // --- HABITS ---
    fun addHabit(
        name: String,
        description: String = "",
        category: String = "Health",
        scheduleType: HabitScheduleType = HabitScheduleType.DAILY,
        daysOfWeekMask: Int = 0b1111111,
        targetPerWeek: Int = 7
    ) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.habitDao().upsertHabit(
                HabitEntity(
                    name = name.trim(),
                    description = description.trim(),
                    category = category.trim().ifBlank { "Health" },
                    scheduleType = scheduleType.name,
                    daysOfWeekMask = daysOfWeekMask,
                    targetPerWeek = targetPerWeek.coerceIn(1, 7)
                )
            )
        }
    }

    fun updateHabit(
        existing: HabitEntity,
        name: String,
        description: String = existing.description,
        category: String = existing.category,
        scheduleType: HabitScheduleType = HabitScheduleType.DAILY,
        daysOfWeekMask: Int = existing.daysOfWeekMask,
        targetPerWeek: Int = existing.targetPerWeek
    ) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.habitDao().upsertHabit(
                existing.copy(
                    name = name.trim(),
                    description = description.trim(),
                    category = category.trim(),
                    scheduleType = scheduleType.name,
                    daysOfWeekMask = daysOfWeekMask,
                    targetPerWeek = targetPerWeek.coerceIn(1, 7)
                )
            )
        }
    }

    fun toggleHabitForDay(
        habitId: String,
        epochDay: Long = AnalyticsEngine.todayEpochDay(),
        status: HabitCompletionStatus = HabitCompletionStatus.COMPLETED,
        note: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.habitDao().getCompletion(habitId, epochDay)
            if (existing != null && existing.status == status.name && note.isBlank()) {
                db.habitDao().deleteCompletion(habitId, epochDay)
            } else {
                db.habitDao().upsertCompletion(
                    HabitCompletionEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        habitId = habitId,
                        epochDay = epochDay,
                        status = status.name,
                        note = note.ifBlank { existing?.note.orEmpty() },
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch(Dispatchers.IO) { db.habitDao().archiveHabit(habitId) }
    }

    // --- MORNING PROTOCOL ---
    fun toggleMorningStep(stepId: String, epochDay: Long = AnalyticsEngine.todayEpochDay()) {
        viewModelScope.launch(Dispatchers.IO) {
            val done = uiState.value.morningCompletionsToday.contains(stepId)
            if (done) {
                db.morningDao().deleteCompletion(stepId, epochDay)
            } else {
                db.morningDao().upsertCompletion(
                    MorningStepCompletionEntity(stepId = stepId, epochDay = epochDay)
                )
                // Marking done removes any same-day skip cleanly
                val curSkips = readSkippedToday()
                if (curSkips.contains(stepId)) {
                    val updated = curSkips - stepId
                    morningSkipPrefs.edit().putStringSet(todaySkipKey(), updated).apply()
                    _permissionsTick.value++
                }
            }
        }
    }

    fun skipMorningStepToday(stepId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val today = AnalyticsEngine.todayEpochDay()
            // Never allow a completed step to stay marked done when skipped
            if (uiState.value.morningCompletionsToday.contains(stepId)) {
                db.morningDao().deleteCompletion(stepId, today)
            }
            val updated = readSkippedToday() + stepId
            morningSkipPrefs.edit().putStringSet(todaySkipKey(), updated).apply()
            _permissionsTick.value++
        }
    }

    fun undoSkipMorningStep(stepId: String) {
        val updated = readSkippedToday() - stepId
        morningSkipPrefs.edit().putStringSet(todaySkipKey(), updated).apply()
        _permissionsTick.value++
    }

    fun addMorningStep(title: String, estimatedMinutes: Int) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val nextOrder = (uiState.value.morningSteps.maxOfOrNull { it.sortOrder } ?: -1) + 1
            db.morningDao().upsertStep(
                MorningStepEntity(
                    title = title.trim(),
                    estimatedMinutes = estimatedMinutes.coerceIn(0, 120),
                    sortOrder = nextOrder
                )
            )
        }
    }

    fun updateMorningStep(existing: MorningStepEntity, title: String, estimatedMinutes: Int) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.morningDao().upsertStep(
                existing.copy(
                    title = title.trim(),
                    estimatedMinutes = estimatedMinutes.coerceIn(0, 120)
                )
            )
        }
    }

    fun moveMorningStep(stepId: String, direction: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val ordered = uiState.value.morningSteps.sortedBy { it.sortOrder }.toMutableList()
            val idx = ordered.indexOfFirst { it.id == stepId }
            val targetIdx = idx + direction
            if (idx < 0 || targetIdx !in ordered.indices) return@launch
            val moved = ordered.removeAt(idx)
            ordered.add(targetIdx, moved)
            ordered.forEachIndexed { newOrder, step ->
                if (step.sortOrder != newOrder) {
                    db.morningDao().upsertStep(step.copy(sortOrder = newOrder))
                }
            }
        }
    }

    fun deleteMorningStep(step: MorningStepEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.morningDao().deleteStep(step) }
    }

    // --- FOCUS ---
    fun startFocus(
        mode: FocusMode,
        minutes: Int,
        task: TaskEntity? = null,
        note: String = ""
    ) {
        FocusTimerController.start(
            context = app,
            mode = mode,
            durationMinutes = minutes,
            taskId = task?.id,
            taskTitle = task?.title,
            initialNote = note
        )
    }

    fun toggleFocusPause() = FocusTimerController.togglePause(app)
    fun addFocusDistraction() = FocusTimerController.addDistraction()
    fun updateFocusNotes(note: String) = FocusTimerController.updateNotes(note)
    fun stopAndSaveFocus() = FocusTimerController.stopAndSave(app)
    fun clearFocusBanner() = FocusTimerController.clearBanner()

    // --- JOURNAL & MOOD ---
    fun saveJournalEntry(
        existingId: String? = null,
        epochDay: Long = AnalyticsEngine.todayEpochDay(),
        title: String,
        content: String,
        gratitude: String,
        reflection: String,
        isVoiceEntry: Boolean = false
    ) {
        if (title.isBlank() && content.isBlank() && gratitude.isBlank() && reflection.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.journalDao().upsertEntry(
                JournalEntryEntity(
                    id = existingId ?: UUID.randomUUID().toString(),
                    epochDay = epochDay,
                    title = title.trim(),
                    content = content.trim(),
                    gratitude = gratitude.trim(),
                    reflection = reflection.trim(),
                    isVoiceEntry = isVoiceEntry,
                    isPrivate = true,
                    createdAt = if (existingId != null) now else now,
                    updatedAt = now
                )
            )
            showMessage("Journal entry saved privately on this device.")
        }
    }

    fun deleteJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.journalDao().deleteEntry(entry) }
    }

    fun saveJournalDraft(
        draftId: String,
        epochDay: Long,
        title: String,
        content: String,
        gratitude: String,
        reflection: String,
        isVoiceEntry: Boolean = false
    ) {
        val meaningful = title.isNotBlank() || content.isNotBlank() || gratitude.isNotBlank() || reflection.isNotBlank()
        if (!meaningful) return
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                val now = System.currentTimeMillis()
                db.journalDao().upsertEntry(
                    JournalEntryEntity(
                        id = draftId,
                        epochDay = epochDay,
                        title = title,
                        content = content,
                        gratitude = gratitude,
                        reflection = reflection,
                        isVoiceEntry = isVoiceEntry,
                        isPrivate = true,
                        isDraft = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    fun deleteJournalDraftById(id: String) {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                db.journalDao().deleteEntryById(id)
            }
        }
    }

    fun saveMood(
        moodLevel: Int,
        energyLevel: Int,
        stressLevel: Int,
        note: String = "",
        epochDay: Long = AnalyticsEngine.todayEpochDay()
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            db.moodDao().upsertMood(
                MoodEntryEntity(
                    epochDay = epochDay,
                    moodLevel = moodLevel.coerceIn(1, 5),
                    energyLevel = energyLevel.coerceIn(1, 5),
                    stressLevel = stressLevel.coerceIn(1, 5),
                    note = note.trim()
                )
            )
            showMessage("Mood check-in recorded.")
        }
    }

    // --- WELLBEING & SCROLL TAX ---
    fun logScrollTax(appName: String, reason: ScrollTaxReason, note: String = "", minutesOver: Int = 0) {
        viewModelScope.launch(Dispatchers.IO) {
            db.wellbeingDao().insertScrollTax(
                ScrollTaxEntryEntity(
                    packageName = if (appName.equals("Instagram", ignoreCase = true)) "com.instagram.android" else appName.lowercase(),
                    appName = appName,
                    reason = reason.name,
                    note = note.trim(),
                    minutesOverLimit = minutesOver,
                    epochDay = AnalyticsEngine.todayEpochDay()
                )
            )
            showMessage("Scroll Tax logged: ${reason.label}.")
        }
    }

    fun upsertBlockedAppRule(rule: BlockedAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.wellbeingDao().upsertBlockedApp(rule.copy(updatedAt = System.currentTimeMillis()))
            if (rule.packageName == "com.instagram.android") {
                prefsRepo.updateDailySocialLimit(rule.dailyLimitMinutes.coerceIn(1, 360))
            }
        }
    }

    fun deleteBlockedAppRule(rule: BlockedAppEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.wellbeingDao().deleteBlockedApp(rule) }
    }

    fun addQuickTask(
        title: String,
        priority: TaskPriority,
        dueEpochDay: Long,
        reminderMinutes: Int?,
        estimatedMinutes: Int
    ) {
        val clean = title.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val task = TaskEntity(
                title = clean,
                dueEpochDay = dueEpochDay,
                priority = priority.name,
                category = "General",
                estimatedMinutes = estimatedMinutes,
                reminderTimeMinutes = reminderMinutes
            )
            db.taskDao().upsertTask(task)
            showMessage("Task added")
        }
    }

    fun addIdea(text: String, tag: String = "") {
        val clean = text.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.ideaDao().upsertIdea(
                IdeaEntity(
                    text = clean,
                    tag = tag.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
            showMessage("Saved to Ideas")
        }
    }

    fun deleteIdea(idea: IdeaEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ideaDao().deleteIdea(idea)
            showMessage("Idea deleted")
        }
    }

    fun markIdeaPromoted(idea: IdeaEntity, taskId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ideaDao().upsertIdea(idea.copy(promotedTaskId = taskId, updatedAt = System.currentTimeMillis()))
        }
    }

    fun markIdeaMovedToJournal(idea: IdeaEntity, journalId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ideaDao().upsertIdea(idea.copy(movedToJournalId = journalId, updatedAt = System.currentTimeMillis()))
        }
    }

    fun saveIgnitionRecord(record: IgnitionRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ignitionDao().upsertRecord(record)
        }
    }

    // --- QUICK CAPTURE & LIFE TIMELINE ---
    fun addQuickCapture(content: String, type: String = "IDEA") {
        if (content.isBlank()) return
        if (type == "IDEA") {
            addIdea(content)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.coachAndCaptureDao().insertQuickCapture(
                QuickCaptureEntity(content = content.trim(), captureType = type)
            )
            if (type == "TASK") {
                db.taskDao().upsertTask(
                    TaskEntity(title = content.trim(), dueEpochDay = AnalyticsEngine.todayEpochDay())
                )
                showMessage("Task added")
            } else {
                showMessage("Saved to Ideas")
            }
        }
    }

    fun deleteQuickCapture(cap: QuickCaptureEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.coachAndCaptureDao().deleteQuickCapture(cap) }
    }

    fun addTimelineEntry(category: TimelineCategory, title: String, durationMinutes: Int, startMinutes: Int = 540) {
        viewModelScope.launch(Dispatchers.IO) {
            db.coachAndCaptureDao().upsertTimelineEntry(
                LifeTimelineEntryEntity(
                    epochDay = AnalyticsEngine.todayEpochDay(),
                    category = category.name,
                    title = title.trim().ifBlank { category.label },
                    durationMinutes = durationMinutes.coerceIn(5, 720),
                    startMinutes = startMinutes
                )
            )
        }
    }

    fun deleteTimelineEntry(entry: LifeTimelineEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.coachAndCaptureDao().deleteTimelineEntry(entry) }
    }

    // --- PERSONAL AI COACH ---
    fun sendCoachMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isBlank()) return
        currentCoachJob?.cancel()
        currentCoachJob = viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            val apiKey = secureKeys.getSecret(SecureKeyStore.KEY_AI_API_KEY)
            if (apiKey.isBlank()) {
                showMessage("Configure your AI API key in Settings > AI Configuration first.")
                return@launch
            }
            val userMsg = ChatMessageEntity(role = "user", content = trimmed)
            withContext(Dispatchers.IO) { db.coachAndCaptureDao().insertMessage(userMsg) }
            _isCoachLoading.value = true

            try {
                val contextData = buildApprovedAiContext(prefs)
                val history = uiState.value.chatMessages.takeLast(10).map { it.role to it.content }
                val result = AiCoachClient.sendMessage(
                    AiCoachRequest(
                        provider = prefs.aiProvider,
                        baseUrl = prefs.aiBaseUrl,
                        model = prefs.aiModel,
                        fallbackModel = prefs.aiFallbackModel,
                        timeoutSeconds = prefs.aiTimeoutSeconds,
                        apiKey = apiKey,
                        systemPrompt = AiCoachClient.COACH_SYSTEM_PROMPT + "\n\nUser-approved local context:\n" + contextData,
                        conversationHistory = history,
                        userMessage = trimmed
                    )
                )
                result.onSuccess { reply ->
                    withContext(Dispatchers.IO) {
                        db.coachAndCaptureDao().insertMessage(
                            ChatMessageEntity(
                                role = "assistant",
                                content = reply.text,
                                providerLabel = reply.modelUsed,
                                contextSummary = if (reply.usedFallback) "Used fallback model" else ""
                            )
                        )
                    }
                }.onFailure { err ->
                    val errorText = err.message ?: "Could not reach the AI provider."
                    withContext(Dispatchers.IO) {
                        db.coachAndCaptureDao().insertMessage(
                            ChatMessageEntity(
                                role = "error",
                                content = errorText,
                                providerLabel = ""
                            )
                        )
                    }
                    showMessage(errorText.lineSequence().firstOrNull() ?: errorText)
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                _isCoachLoading.value = false
            }
        }
    }

    fun stopCoachRequest() {
        currentCoachJob?.cancel()
        currentCoachJob = null
        _isCoachLoading.value = false
        showMessage("Cancelled coach reply.")
    }

    fun clearCoachHistory() {
        viewModelScope.launch(Dispatchers.IO) { db.coachAndCaptureDao().clearMessages() }
    }

    fun discoverGeminiModels(newKeyIfEntered: String = "", baseUrlOverride: String = "") {
        viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            val keyToUse = newKeyIfEntered.trim().ifBlank { secureKeys.getSecret(SecureKeyStore.KEY_AI_API_KEY) }
            if (keyToUse.isBlank()) {
                _modelDiscoveryError.value = "Enter your Gemini API key first to load live models."
                return@launch
            }
            _isDiscoveringModels.value = true
            _modelDiscoveryError.value = null
            val res = AiCoachClient.discoverGeminiModels(
                apiKey = keyToUse,
                baseUrl = baseUrlOverride.ifBlank { prefs.aiBaseUrl.ifBlank { AiCoachClient.OFFICIAL_GEMINI_BASE_URL } },
                timeoutSeconds = prefs.aiTimeoutSeconds
            )
            _isDiscoveringModels.value = false
            res.onSuccess { models ->
                _discoveredModels.value = models
                _modelDiscoveryError.value = null
            }.onFailure { err ->
                _modelDiscoveryError.value = err.message ?: "Could not fetch Gemini models."
            }
        }
    }

    fun quickResetGeminiModel() {
        discoverGeminiModels()
        showMessage("Refreshing live Gemini models in Settings.")
    }

    fun saveAndTestAiConfig(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        fallbackModel: String,
        timeoutSeconds: Int,
        newKeyIfEntered: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanModel = model.trim().removePrefix("models/")
            val cleanFallback = fallbackModel.trim().removePrefix("models/")
            val effectiveBase = when (provider) {
                AiProviderType.GEMINI -> baseUrl.trim().trimEnd('/').ifBlank { AiCoachClient.OFFICIAL_GEMINI_BASE_URL }
                else -> baseUrl.trim().trimEnd('/')
            }
            val keyToUse = newKeyIfEntered.trim().ifBlank { secureKeys.getSecret(SecureKeyStore.KEY_AI_API_KEY) }

            if (keyToUse.isBlank()) {
                _aiTestStatus.value = "Enter an API key to connect."
                prefsRepo.updateAiConnectionStatus("ERROR", 0, "Missing API key.")
                onComplete(false)
                return@launch
            }
            if (!effectiveBase.startsWith("https://")) {
                _aiTestStatus.value = "Base URL must start with https://"
                prefsRepo.updateAiConnectionStatus("ERROR", 0, "Base URL must use HTTPS.")
                onComplete(false)
                return@launch
            }
            if (!AiCoachClient.isValidModelId(cleanModel)) {
                _aiTestStatus.value = "Select a valid model before testing."
                prefsRepo.updateAiConnectionStatus("ERROR", 0, "Invalid or empty model ID.")
                onComplete(false)
                return@launch
            }

            _isTestingAi.value = true
            _aiTestStatus.value = "Testing..."

            // Save securely first
            if (newKeyIfEntered.isNotBlank()) {
                secureKeys.putSecret(SecureKeyStore.KEY_AI_API_KEY, keyToUse)
                _aiKeyConfigured.value = true
                prefsRepo.updateAiMaskedKey(AiCoachClient.maskApiKey(keyToUse))
            } else if (prefsRepo.preferences.first().aiMaskedKeyPreview.isBlank()) {
                prefsRepo.updateAiMaskedKey(AiCoachClient.maskApiKey(keyToUse))
            }
            prefsRepo.updateAiConfig(provider, effectiveBase, cleanModel, cleanFallback, timeoutSeconds)
            _permissionsTick.value++

            // If Gemini and no models loaded yet, populate live list quietly in background
            if (provider == AiProviderType.GEMINI && _discoveredModels.value.isEmpty()) {
                AiCoachClient.discoverGeminiModels(keyToUse, effectiveBase, timeoutSeconds)
                    .onSuccess { _discoveredModels.value = it }
            }

            val res = AiCoachClient.testConnection(provider, effectiveBase, cleanModel, keyToUse, timeoutSeconds)
            _isTestingAi.value = false
            res.onSuccess { latencyMs ->
                val secs = "%.1fs".format(latencyMs / 1000.0)
                prefsRepo.updateAiConnectionStatus("CONNECTED", latencyMs, "")
                _aiTestStatus.value = "Connected · $secs"
                showMessage("Connected · $secs")
                onComplete(true)
            }.onFailure { err ->
                val msg = err.message ?: "Connection error"
                prefsRepo.updateAiConnectionStatus("ERROR", 0, msg)
                _aiTestStatus.value = msg
                onComplete(false)
            }
        }
    }

    private suspend fun buildApprovedAiContext(prefs: UserPreferences): String {
        val st = uiState.value
        val sb = StringBuilder()
        sb.appendLine("Today: ${LocalDate.ofEpochDay(st.todayEpochDay)}")
        if (prefs.aiShareTasksHabits) {
            sb.appendLine("Top 3 tasks today:")
            st.topThreeTasks.forEach { sb.appendLine("- [${if (it.isCompleted) "done" else "open"}] ${it.title} (${it.estimatedMinutes}m)") }
            sb.appendLine("Total tasks today: ${st.todayTasks.size} (${st.todayTasks.count { it.isCompleted }} completed). Overdue: ${st.overdueCount}.")
            sb.appendLine("Morning protocol: ${st.morningCompletionsToday.size}/${st.morningSteps.size} completed.")
            if (st.habits.isNotEmpty()) {
                val summary = st.habits.joinToString(", ") { h ->
                    "${h.name} (${st.habitStatsMap[h.id]?.last7DaysCompletionPct ?: 0}% 7d)"
                }
                sb.appendLine("Habits: $summary")
            }
        }
        if (prefs.aiShareFocusWellbeing) {
            sb.appendLine("Focus today: ${st.todayFocusMinutes}m / goal ${prefs.dailyFocusGoalMinutes}m.")
            sb.appendLine("Weekly focus: ${st.weeklyReport?.focusTotalMinutes ?: 0}m. Most productive: ${st.weeklyReport?.mostProductivePeriod ?: "unknown"}.")
            sb.appendLine("Instagram today: ${st.instagramMinutesToday}m / limit ${prefs.dailySocialLimitMinutes}m.")
            val reasons = st.weeklyReport?.scrollTaxReasonCounts.orEmpty()
            if (reasons.isNotEmpty()) {
                sb.appendLine("Scroll Tax reasons (7d): " + reasons.entries.joinToString { "${it.key.label}=${it.value}" })
            }
        }
        if (prefs.aiShareMood && st.todayMood != null) {
            sb.appendLine("Today mood: ${st.todayMood?.moodLevel}/5, energy ${st.todayMood?.energyLevel}/5, stress ${st.todayMood?.stressLevel}/5.")
        }
        if (prefs.aiShareJournal) {
            val latest = st.journalEntries.firstOrNull()
            if (latest != null) {
                sb.appendLine("Latest journal excerpt (explicitly shared): ${com.morningos.app.data.local.JournalDocument.plainText(latest.content).take(400)}")
            }
        }
        return sb.toString()
    }

    // --- SETTINGS ---
    fun updateUserName(name: String) = viewModelScope.launch { prefsRepo.updateUserName(name) }
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefsRepo.updateThemeMode(mode)
        com.morningos.app.widgets.LivinWidgetUpdater.updateAll(getApplication())
    }
    fun updateAppStyle(style: com.morningos.app.ui.theme.AppStyle) = viewModelScope.launch {
        prefsRepo.updateAppStyle(style)
        com.morningos.app.widgets.LivinWidgetUpdater.updateAll(getApplication())
    }
    fun updateWidgetTheme(theme: com.morningos.app.data.prefs.WidgetTheme) = viewModelScope.launch {
        prefsRepo.updateWidgetTheme(theme)
        com.morningos.app.widgets.LivinWidgetUpdater.updateAll(getApplication())
    }
    fun updateDividerStyle(style: com.morningos.app.ui.theme.DividerStyle) = viewModelScope.launch { prefsRepo.updateDividerStyle(style) }
    fun updateAccentColor(option: AccentColorOption) = viewModelScope.launch {
        prefsRepo.updateAccentColor(option)
        com.morningos.app.widgets.LivinWidgetUpdater.updateAll(getApplication())
    }
    fun updateAppIconStyle(style: AppIconStyle) = viewModelScope.launch { prefsRepo.updateAppIconStyle(style) }
    fun updateHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        com.morningos.app.ui.components.MorningHaptics.enabled = enabled
        prefsRepo.updateHapticsEnabled(enabled)
    }
    fun updateDailyFocusGoal(mins: Int) = viewModelScope.launch { prefsRepo.updateDailyFocusGoal(mins) }
    fun updateDailySocialLimit(mins: Int) = viewModelScope.launch {
        val clamped = mins.coerceIn(1, 360)
        prefsRepo.updateDailySocialLimit(clamped)
        val ig = uiState.value.blockedApps.firstOrNull { it.packageName == "com.instagram.android" }
        if (ig != null) {
            db.wellbeingDao().upsertBlockedApp(ig.copy(dailyLimitMinutes = clamped, updatedAt = System.currentTimeMillis()))
        }
    }
    fun updateDefaultBreak(mins: Int) = viewModelScope.launch { prefsRepo.updateDefaultBreakMinutes(mins) }
    fun updateVibrateOnFinish(on: Boolean) = viewModelScope.launch { prefsRepo.updateVibrateOnFinish(on) }
    fun updateNoInstagramBeforeFirstWin(on: Boolean) = viewModelScope.launch { prefsRepo.updateNoInstagramBeforeFirstWin(on) }
    fun updateBlockInstagramReelsOnly(on: Boolean) = viewModelScope.launch { prefsRepo.updateBlockInstagramReelsOnly(on) }
    fun updateAllowOneReelNoScroll(on: Boolean) = viewModelScope.launch { prefsRepo.updateAllowOneReelNoScroll(on) }
    fun updateBlockFullAppOnLimit(on: Boolean) = viewModelScope.launch { prefsRepo.updateBlockFullAppOnLimit(on) }
    fun updateUpiSafeGuardEnabled(on: Boolean) = viewModelScope.launch {
        if (on && !UsageStatsHelper.hasUsageAccess(app)) {
            prefsRepo.updateUpiSafeGuardEnabled(false)
            com.morningos.app.wellbeing.UpiSafeGuardController.sync(app, false)
            showMessage("Grant Usage Access first to turn on UPI-Safe Mode.")
            return@launch
        }
        prefsRepo.updateUpiSafeGuardEnabled(on)
        com.morningos.app.wellbeing.UpiSafeGuardController.sync(app, on)
        if (on) {
            val disabledA11y = com.morningos.app.wellbeing.UpiPauseManager.disableAccessibilityForUpiSafeMode(app)
            if (disabledA11y) {
                showMessage("UPI-Safe Mode on — Accessibility turned off so UPI apps won't warn you.")
            } else {
                showMessage("UPI-Safe Mode active (Usage Access only · zero UPI popups).")
            }
        } else {
            showMessage("UPI-Safe Mode stopped.")
        }
        _permissionsTick.value++
    }
    fun updateShowSystemAppsInUsage(on: Boolean) = viewModelScope.launch { prefsRepo.updateShowSystemAppsInUsage(on) }
    fun updateMorningReminderMinutes(mins: Int) = viewModelScope.launch { prefsRepo.updateMorningReminderMinutes(mins) }
    fun updateNotificationsEnabled(on: Boolean) = viewModelScope.launch { prefsRepo.updateNotificationsEnabled(on) }
    fun updateSmartReminders(on: Boolean) = viewModelScope.launch { prefsRepo.updateSmartReminders(on) }
    fun updateWellbeingAlerts(on: Boolean) = viewModelScope.launch { prefsRepo.updateWellbeingAlerts(on) }
    fun updateHabitGraceDays(days: Int) = viewModelScope.launch { prefsRepo.updateHabitGraceDays(days) }
    fun updateDashboardModules(ids: List<String>) = viewModelScope.launch { prefsRepo.updateDashboardModules(ids) }
    fun updateDashboardLayout(orderedIds: List<String>, visibleIds: List<String>) = viewModelScope.launch {
        prefsRepo.updateDashboardLayout(orderedIds, visibleIds)
    }
    fun completeOnboarding() = viewModelScope.launch { prefsRepo.updateOnboardingCompleted(true) }

    fun clearAiApiKey() {
        viewModelScope.launch {
            secureKeys.putSecret(SecureKeyStore.KEY_AI_API_KEY, "")
            _aiKeyConfigured.value = false
            prefsRepo.updateAiMaskedKey("")
            prefsRepo.updateAiConnectionStatus("NOT_CONNECTED", 0, "")
            _discoveredModels.value = emptyList()
            _modelDiscoveryError.value = null
            _aiTestStatus.value = null
            _permissionsTick.value++
            showMessage("API key removed.")
        }
    }

    fun updateAiPrivacy(tasks: Boolean, focus: Boolean, mood: Boolean, journal: Boolean) {
        viewModelScope.launch { prefsRepo.updateAiPrivacy(tasks, focus, mood, journal) }
    }

    // --- SUPABASE SYNC ---
    fun signInSupabase(url: String, anonKey: String, email: String, password: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = SupabaseSyncClient.signIn(url, anonKey, email, password)
            _isSyncing.value = false
            res.onSuccess { auth ->
                secureKeys.putSecret(SecureKeyStore.KEY_SUPABASE_ANON_KEY, anonKey.trim())
                secureKeys.putSecret(SecureKeyStore.KEY_SUPABASE_ACCESS_TOKEN, auth.accessToken)
                prefsRepo.updateSupabaseAccount(url, auth.email, auth.userId)
                showMessage("Signed in to Supabase as ${auth.email}.")
            }.onFailure { err ->
                showMessage(err.message ?: "Supabase sign-in failed.")
            }
        }
    }

    fun signUpSupabase(url: String, anonKey: String, email: String, password: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = SupabaseSyncClient.signUp(url, anonKey, email, password)
            _isSyncing.value = false
            res.onSuccess { msg -> showMessage(msg) }
                .onFailure { err -> showMessage(err.message ?: "Sign-up failed.") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            val anon = secureKeys.getSecret(SecureKeyStore.KEY_SUPABASE_ANON_KEY)
            val token = secureKeys.getSecret(SecureKeyStore.KEY_SUPABASE_ACCESS_TOKEN)
            _isSyncing.value = true
            val res = SupabaseSyncClient.syncTasks(db, prefs.supabaseUrl, anon, token, prefs.supabaseUserId)
            _isSyncing.value = false
            res.onSuccess { summary ->
                prefsRepo.updateLastSync(summary.syncedAt)
                showMessage("Synced: ${summary.uploadedCount} sent, ${summary.downloadedCount} received.")
            }.onFailure { err -> showMessage(err.message ?: "Sync failed.") }
        }
    }

    fun signOutSupabase() {
        viewModelScope.launch {
            secureKeys.putSecret(SecureKeyStore.KEY_SUPABASE_ACCESS_TOKEN, "")
            prefsRepo.updateSupabaseAccount(prefsRepo.preferences.first().supabaseUrl, "", "")
            showMessage("Signed out of cloud sync. Local data remains intact.")
        }
    }

    // --- BACKUP & WIPE ---
    suspend fun buildExportJson(): String = withContext(Dispatchers.IO) { BackupManager.exportToJson(db) }

    fun importBackupJson(json: String) {
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.importFromJson(db, json)
                .onSuccess { count -> showMessage("Restored $count item${if (count == 1) "" else "s"} without overwriting newer edits.") }
                .onFailure { err -> showMessage(err.message ?: "Invalid backup file.") }
        }
    }

    fun wipeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.wipeAllData(db)
            prefsRepo.clearAll()
            secureKeys.clearAll()
            _aiKeyConfigured.value = false
            showMessage("All local data cleared.")
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
