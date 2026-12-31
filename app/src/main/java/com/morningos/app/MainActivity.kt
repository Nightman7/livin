package com.morningos.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.morningos.app.data.local.FocusMode
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.MorningOSViewModel
import com.morningos.app.ui.components.AmbientBackground
import com.morningos.app.ui.components.AmbientTab
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorningIcons
import com.morningos.app.ui.components.popKeycapLip
import com.morningos.app.ui.modals.QuickCaptureDialog
import com.morningos.app.ui.screens.CoachScreen
import com.morningos.app.ui.screens.FocusScreen
import com.morningos.app.ui.screens.IgnitionExperienceDialog
import com.morningos.app.ui.screens.InsightsAndWellbeingScreen
import com.morningos.app.ui.screens.JournalAndMoodScreen
import com.morningos.app.ui.screens.SettingsScreen
import com.morningos.app.ui.screens.TasksAndHabitsScreen
import com.morningos.app.ui.screens.TodayScreen
import com.morningos.app.ui.theme.MorningOSTheme
import com.morningos.app.ui.theme.MorningTheme
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    TODAY("Today", MorningIcons.Today),
    TASKS("Tasks", MorningIcons.Tasks),
    FOCUS("Focus", MorningIcons.Focus),
    JOURNAL("Journal", MorningIcons.Journal),
    INSIGHTS("Insights", MorningIcons.Insights)
}

private enum class OverlayScreen { NONE, COACH, SETTINGS }

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: MorningOSViewModel
    private var pendingWidgetTarget by mutableStateOf<String?>(null)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Respect user decision gracefully */ }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(com.morningos.app.widgets.LivinWidgetUpdater.EXTRA_WIDGET_TARGET)?.let {
            pendingWidgetTarget = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[MorningOSViewModel::class.java]
        pendingWidgetTarget = intent?.getStringExtra(com.morningos.app.widgets.LivinWidgetUpdater.EXTRA_WIDGET_TARGET)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val screenTimeState by viewModel.screenTimeState.collectAsStateWithLifecycle()
            val ideas by viewModel.ideas.collectAsStateWithLifecycle()
            val ignitionRecords by viewModel.ignitionRecords.collectAsStateWithLifecycle()
            val discoveredModels by viewModel.discoveredModels.collectAsStateWithLifecycle()
            val isDiscoveringModels by viewModel.isDiscoveringModels.collectAsStateWithLifecycle()
            val modelDiscoveryError by viewModel.modelDiscoveryError.collectAsStateWithLifecycle()

            MorningOSTheme(
                themeMode = state.preferences.themeMode,
                accentOption = state.preferences.accentColor,
                appStyle = state.preferences.appStyle,
                dividerStyle = state.preferences.dividerStyle
            ) {
                var selectedTab by remember { mutableStateOf(MainTab.TODAY) }
                var tasksInitialSubTab by remember { mutableIntStateOf(0) }
                var insightsInitialSubTab by remember { mutableIntStateOf(0) }
                var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
                var previousOverlay by remember { mutableStateOf(OverlayScreen.NONE) }
                var journalFullScreen by remember { mutableStateOf(false) }
                var journalPrefillText by remember { mutableStateOf<String?>(null) }
                var pendingCoachAutoPrompt by remember { mutableStateOf<String?>(null) }
                var showQuickCapture by remember { mutableStateOf(false) }
                var quickCaptureMode by remember { mutableIntStateOf(0) }
                var fabMenuExpanded by remember { mutableStateOf(false) }
                var showAntiProc by remember { mutableStateOf(false) }
                var taskCreateSignal by remember { mutableIntStateOf(0) }
                var habitCreateSignal by remember { mutableIntStateOf(0) }
                var morningStepCreateSignal by remember { mutableIntStateOf(0) }
                var currentTasksSubTab by remember { mutableIntStateOf(0) }
                var lastBackPressMs by remember { mutableLongStateOf(0L) }
                val snackbarHost = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val tabStateHolder = rememberSaveableStateHolder()
                val rootView = LocalView.current

                LaunchedEffect(pendingWidgetTarget) {
                    val target = pendingWidgetTarget ?: return@LaunchedEffect
                    pendingWidgetTarget = null
                    fabMenuExpanded = false
                    overlay = OverlayScreen.NONE
                    previousOverlay = OverlayScreen.NONE
                    when (target) {
                        "insights" -> {
                            insightsInitialSubTab = 0
                            selectedTab = MainTab.INSIGHTS
                        }
                        "wellbeing" -> {
                            insightsInitialSubTab = 1
                            selectedTab = MainTab.INSIGHTS
                        }
                        "tasks" -> {
                            tasksInitialSubTab = 0
                            currentTasksSubTab = 0
                            selectedTab = MainTab.TASKS
                        }
                        "focus" -> selectedTab = MainTab.FOCUS
                        "quick_task" -> {
                            selectedTab = MainTab.TODAY
                            quickCaptureMode = 0
                            showQuickCapture = true
                        }
                        "journal_write" -> selectedTab = MainTab.JOURNAL
                        "mood" -> selectedTab = MainTab.JOURNAL
                    }
                }

                LaunchedEffect(
                    state.tasks,
                    state.habitCompletions,
                    state.morningCompletionsToday,
                    state.todayFocusMinutes,
                    state.preferences.appStyle,
                    state.preferences.accentColor,
                    state.preferences.widgetTheme
                ) {
                    com.morningos.app.widgets.LivinWidgetUpdater.updateAll(this@MainActivity)
                }

                BackHandler(enabled = true) {
                    when {
                        fabMenuExpanded -> fabMenuExpanded = false
                        showQuickCapture -> showQuickCapture = false
                        showAntiProc -> showAntiProc = false
                        overlay == OverlayScreen.SETTINGS && previousOverlay == OverlayScreen.COACH -> {
                            overlay = OverlayScreen.COACH
                            previousOverlay = OverlayScreen.NONE
                        }
                        overlay != OverlayScreen.NONE -> {
                            overlay = OverlayScreen.NONE
                            previousOverlay = OverlayScreen.NONE
                        }
                        selectedTab != MainTab.TODAY -> {
                            selectedTab = MainTab.TODAY
                        }
                        else -> {
                            val now = System.currentTimeMillis()
                            if (now - lastBackPressMs < 2000L) {
                                finish()
                            } else {
                                lastBackPressMs = now
                                scope.launch {
                                    snackbarHost.showSnackbar("Press back again to exit Livin")
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(state.statusMessage) {
                    val msg = state.statusMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHost.showSnackbar(msg)
                        viewModel.clearStatusMessage()
                    }
                }

                val hideDock = overlay != OverlayScreen.NONE ||
                    (selectedTab == MainTab.FOCUS && state.activeFocus.isActive) ||
                    (selectedTab == MainTab.JOURNAL && journalFullScreen)

                val showFab = !hideDock && (selectedTab == MainTab.TODAY || selectedTab == MainTab.TASKS)
                var todayFabHidden by remember { mutableStateOf(false) }
                LaunchedEffect(selectedTab) {
                    if (selectedTab != MainTab.TODAY) todayFabHidden = false
                }
                val activeAmbientTab = when (overlay) {
                    OverlayScreen.COACH -> AmbientTab.COACH
                    OverlayScreen.SETTINGS -> AmbientTab.SETTINGS
                    OverlayScreen.NONE -> when (selectedTab) {
                        MainTab.TODAY -> AmbientTab.TODAY
                        MainTab.TASKS -> AmbientTab.TASKS
                        MainTab.FOCUS -> AmbientTab.FOCUS
                        MainTab.JOURNAL -> if (journalFullScreen) AmbientTab.SETTINGS else AmbientTab.JOURNAL
                        MainTab.INSIGHTS -> AmbientTab.INSIGHTS
                    }
                }

                AmbientBackground(
                    activeTab = activeAmbientTab,
                    modifier = Modifier.fillMaxSize()
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHost,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        // Dock is 62dp + 14dp bottom pad + 12dp clearance = 88dp
                                        bottom = if (hideDock) 16.dp else 92.dp
                                    )
                            ) { data ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (MorningTheme.colors.isDark) Color(0xFF1F1E1A) else MorningTheme.colors.elevated,
                                    border = BorderStroke(1.dp, MorningTheme.colors.border),
                                    shadowElevation = if (MorningTheme.colors.isAmoled) 0.dp else 4.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MorningTheme.colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = data.visuals.message,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MorningTheme.colors.textPrimary,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val actionLabel = data.visuals.actionLabel
                                        if (!actionLabel.isNullOrBlank()) {
                                            androidx.compose.material3.TextButton(
                                                onClick = { data.performAction() },
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = actionLabel,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MorningTheme.colors.accent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        floatingActionButton = {}
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            Crossfade(
                                targetState = overlay,
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                                label = "overlayFade"
                            ) { ov ->
                                when (ov) {
                                    OverlayScreen.COACH -> CoachScreen(
                                        state = state,
                                        onBack = {
                                            overlay = OverlayScreen.NONE
                                            previousOverlay = OverlayScreen.NONE
                                        },
                                        onOpenAiSettings = {
                                            previousOverlay = OverlayScreen.COACH
                                            overlay = OverlayScreen.SETTINGS
                                        },
                                        onQuickResetGeminiModel = {
                                            viewModel.quickResetGeminiModel()
                                            previousOverlay = OverlayScreen.COACH
                                            overlay = OverlayScreen.SETTINGS
                                        },
                                        onSendMessage = viewModel::sendCoachMessage,
                                        onStopRequest = viewModel::stopCoachRequest,
                                        onUpdateAiPrivacy = viewModel::updateAiPrivacy,
                                        onClearHistory = viewModel::clearCoachHistory,
                                        autoSendPrompt = pendingCoachAutoPrompt,
                                        onConsumeAutoSendPrompt = { pendingCoachAutoPrompt = null }
                                    )
                                    OverlayScreen.SETTINGS -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                    ) { SettingsScreen(
                                        state = state,
                                        discoveredModels = discoveredModels,
                                        isDiscoveringModels = isDiscoveringModels,
                                        modelDiscoveryError = modelDiscoveryError,
                                        onBack = {
                                            if (previousOverlay == OverlayScreen.COACH) {
                                                overlay = OverlayScreen.COACH
                                                previousOverlay = OverlayScreen.NONE
                                            } else {
                                                overlay = OverlayScreen.NONE
                                            }
                                        },
                                        onUpdateName = viewModel::updateUserName,
                                        onUpdateTheme = viewModel::updateThemeMode,
                                        onUpdateAppStyle = viewModel::updateAppStyle,
                                        onUpdateWidgetTheme = viewModel::updateWidgetTheme,
                                        onUpdateDividerStyle = viewModel::updateDividerStyle,
                                        onUpdateAccentColor = viewModel::updateAccentColor,
                                        onUpdateAppIconStyle = viewModel::updateAppIconStyle,
                                        onUpdateHapticsEnabled = viewModel::updateHapticsEnabled,
                                        onUpdateFocusGoal = viewModel::updateDailyFocusGoal,
                                        onUpdateSocialLimit = viewModel::updateDailySocialLimit,
                                        onUpdateDefaultBreak = viewModel::updateDefaultBreak,
                                        onUpdateVibrate = viewModel::updateVibrateOnFinish,
                                        onUpdateNoIgFirstWin = viewModel::updateNoInstagramBeforeFirstWin,
                                        onUpdateBlockReelsOnly = viewModel::updateBlockInstagramReelsOnly,
                                        onUpdateBlockFullOnLimit = viewModel::updateBlockFullAppOnLimit,
                                        onUpdateUpiSafeGuard = viewModel::updateUpiSafeGuardEnabled,
                                        onUpdateNotifications = viewModel::updateNotificationsEnabled,
                                        onUpdateSmartReminders = viewModel::updateSmartReminders,
                                        onUpdateWellbeingAlerts = viewModel::updateWellbeingAlerts,
                                        onUpdateHabitGrace = viewModel::updateHabitGraceDays,
                                        onDiscoverModels = { key, url -> viewModel.discoverGeminiModels(key, url) },
                                        onSaveAndTestAi = { prov, url, mod, fb, to, key, cb ->
                                            viewModel.saveAndTestAiConfig(prov, url, mod, fb, to, key, cb)
                                        },
                                        onClearAiKey = viewModel::clearAiApiKey,
                                        onUpdateAiPrivacy = viewModel::updateAiPrivacy,
                                        onSignInSupabase = viewModel::signInSupabase,
                                        onSignUpSupabase = viewModel::signUpSupabase,
                                        onSyncNow = viewModel::syncNow,
                                        onSignOutSupabase = viewModel::signOutSupabase,
                                        onExportJson = viewModel::buildExportJson,
                                        onImportJson = viewModel::importBackupJson,
                                        onWipeAllData = viewModel::wipeAllData
                                    ) }
                                    OverlayScreen.NONE -> {
                                        val reducedMotion = com.morningos.app.ui.components.rememberReducedMotion()
                                        val isPopStyle = MorningTheme.isPop
                                        val isCyberStyle = MorningTheme.isCyber
                                        val tabDuration = when {
                                            reducedMotion -> 0
                                            isCyberStyle -> 110
                                            isPopStyle -> 200
                                            else -> 180
                                        }
                                        Crossfade(
                                            targetState = selectedTab,
                                            animationSpec = tween(durationMillis = tabDuration, easing = FastOutSlowInEasing),
                                            label = "tabCrossfade"
                                        ) { tab ->
                                            val settleOffset = remember(tab) {
                                                androidx.compose.animation.core.Animatable(
                                                    if (reducedMotion) 0f else if (isCyberStyle) 6f else 18f
                                                )
                                            }
                                            LaunchedEffect(tab) {
                                                if (!reducedMotion) {
                                                    settleOffset.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = if (isPopStyle) {
                                                            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                                                        } else {
                                                            tween(durationMillis = tabDuration, easing = FastOutSlowInEasing)
                                                        }
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    translationY = settleOffset.value
                                                }
                                            ) {
                                            tabStateHolder.SaveableStateProvider(tab.name) {
                                                when (tab) {
                                                    MainTab.TODAY -> TodayScreen(
                                                        state = state,
                                                        screenTimeState = screenTimeState,
                                                        onToggleTask = viewModel::toggleTaskCompleted,
                                                        onToggleHabit = { habitId -> viewModel.toggleHabitForDay(habitId) },
                                                        onToggleMorningStep = { stepId -> viewModel.toggleMorningStep(stepId) },
                                                        onSkipMorningStep = viewModel::skipMorningStepToday,
                                                        onUndoSkipMorningStep = viewModel::undoSkipMorningStep,
                                                        onQuickMood = { level -> viewModel.saveMood(level, 3, 2) },
                                                        onStartQuickFocus = { selectedTab = MainTab.FOCUS },
                                                        onOpenTasks = { tasksInitialSubTab = 0; selectedTab = MainTab.TASKS },
                                                        onOpenHabits = { tasksInitialSubTab = 2; selectedTab = MainTab.TASKS },
                                                        onOpenMorning = { tasksInitialSubTab = 3; selectedTab = MainTab.TASKS },
                                                        onOpenWellbeing = { insightsInitialSubTab = 1; selectedTab = MainTab.INSIGHTS },
                                                        onOpenCoach = { previousOverlay = OverlayScreen.NONE; overlay = OverlayScreen.COACH },
                                                        onOpenSettings = { previousOverlay = OverlayScreen.NONE; overlay = OverlayScreen.SETTINGS },
                                                        onOpenQuickCapture = { showQuickCapture = true },
                                                        onOpenAntiProcrastination = { showAntiProc = true },
                                                        onSaveDashboardLayout = viewModel::updateDashboardLayout,
                                                        onCarryForward = viewModel::carryForwardUnfinishedTasks,
                                                        onScrollDirectionChanged = { todayFabHidden = it }
                                                    )
                                                    MainTab.TASKS -> TasksAndHabitsScreen(
                                                        state = state,
                                                        ideas = ideas,
                                                        initialSubTab = tasksInitialSubTab,
                                                        createTaskSignal = taskCreateSignal,
                                                        createHabitSignal = habitCreateSignal,
                                                        createMorningStepSignal = morningStepCreateSignal,
                                                        onSubTabChanged = { currentTasksSubTab = it },
                                                        onAddOrUpdateTask = viewModel::addOrUpdateTask,
                                                        onToggleTask = viewModel::toggleTaskCompleted,
                                                        onToggleTopThree = viewModel::toggleTopThree,
                                                        onDeleteTask = viewModel::deleteTask,
                                                        onCarryForward = viewModel::carryForwardUnfinishedTasks,
                                                        onAddSubtask = viewModel::addSubtask,
                                                        onToggleSubtask = viewModel::toggleSubtask,
                                                        onDeleteSubtask = viewModel::deleteSubtask,
                                                        onAddIdea = { text, tag -> viewModel.addIdea(text, tag) },
                                                        onDeleteIdea = { id ->
                                                            ideas.firstOrNull { it.id == id }?.let(viewModel::deleteIdea)
                                                        },
                                                        onPromoteIdeaToTask = { idea, title, desc, dueDay, prio, cat, est, isTop3, rec ->
                                                            viewModel.addOrUpdateTask(
                                                                existingId = null,
                                                                title = title,
                                                                description = desc,
                                                                dueEpochDay = dueDay,
                                                                priority = prio,
                                                                category = cat,
                                                                estimatedMinutes = est,
                                                                isTopThree = isTop3,
                                                                recurrence = rec,
                                                                reminderTimeMinutes = null
                                                            )
                                                            viewModel.markIdeaPromoted(idea, "promoted_${idea.id}")
                                                        },
                                                        onMoveIdeaToJournal = { idea ->
                                                            journalPrefillText = idea.text
                                                            viewModel.markIdeaMovedToJournal(idea, "journal_${idea.id}")
                                                            selectedTab = MainTab.JOURNAL
                                                        },
                                                        onAddHabit = viewModel::addHabit,
                                                        onUpdateHabit = viewModel::updateHabit,
                                                        onToggleHabit = { id, status, note ->
                                                            viewModel.toggleHabitForDay(id, state.todayEpochDay, status, note)
                                                        },
                                                        onDeleteHabit = viewModel::deleteHabit,
                                                        onToggleMorningStep = { id -> viewModel.toggleMorningStep(id) },
                                                        onSkipMorningStep = viewModel::skipMorningStepToday,
                                                        onUndoSkipMorningStep = viewModel::undoSkipMorningStep,
                                                        onAddMorningStep = viewModel::addMorningStep,
                                                        onUpdateMorningStep = viewModel::updateMorningStep,
                                                        onMoveMorningStep = viewModel::moveMorningStep,
                                                        onDeleteMorningStep = viewModel::deleteMorningStep,
                                                        onToggleNoIgFirstWin = viewModel::updateNoInstagramBeforeFirstWin,
                                                        onConsumeCreateTaskSignal = { taskCreateSignal = 0 },
                                                        onConsumeCreateHabitSignal = { habitCreateSignal = 0 },
                                                        onConsumeCreateMorningStepSignal = { morningStepCreateSignal = 0 }
                                                    )
                                                    MainTab.FOCUS -> FocusScreen(
                                                        state = state,
                                                        onStartFocus = { mode, mins, task -> viewModel.startFocus(mode, mins, task) },
                                                        onTogglePause = viewModel::toggleFocusPause,
                                                        onAddDistraction = viewModel::addFocusDistraction,
                                                        onUpdateNotes = viewModel::updateFocusNotes,
                                                        onStopAndSave = viewModel::stopAndSaveFocus,
                                                        onClearBanner = viewModel::clearFocusBanner
                                                    )
                                                    MainTab.JOURNAL -> JournalAndMoodScreen(
                                                        state = state,
                                                        prefillContent = journalPrefillText,
                                                        onConsumePrefill = { journalPrefillText = null },
                                                        onSaveJournal = viewModel::saveJournalEntry,
                                                        onSaveJournalDraft = viewModel::saveJournalDraft,
                                                        onDeleteJournal = viewModel::deleteJournalEntry,
                                                        onDeleteJournalDraftById = viewModel::deleteJournalDraftById,
                                                        onDraftSavedNotice = { draftId ->
                                                            scope.launch {
                                                                val res = snackbarHost.showSnackbar(
                                                                    message = "Saved to drafts",
                                                                    actionLabel = "Discard",
                                                                    duration = androidx.compose.material3.SnackbarDuration.Short
                                                                )
                                                                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                                    viewModel.deleteJournalDraftById(draftId)
                                                                }
                                                            }
                                                        },
                                                        onSaveMood = viewModel::saveMood,
                                                        onOpenAiPrivacySettings = {
                                                            previousOverlay = OverlayScreen.NONE
                                                            overlay = OverlayScreen.SETTINGS
                                                        },
                                                        onFullScreenModeChanged = { journalFullScreen = it }
                                                    )
                                                    MainTab.INSIGHTS -> InsightsAndWellbeingScreen(
                                                        state = state,
                                                        screenTimeState = screenTimeState,
                                                        initialSubTab = insightsInitialSubTab,
                                                        onOpenCoach = { previousOverlay = OverlayScreen.NONE; overlay = OverlayScreen.COACH },
                                                        onDiscussBriefWithCoach = { prompt ->
                                                            pendingCoachAutoPrompt = prompt
                                                            previousOverlay = OverlayScreen.NONE
                                                            overlay = OverlayScreen.COACH
                                                        },
                                                        onRefreshUsage = viewModel::refreshPermissionsAndUsage,
                                                        onLogScrollTax = viewModel::logScrollTax,
                                                        onUpsertBlockedRule = viewModel::upsertBlockedAppRule,
                                                        onDeleteBlockedRule = viewModel::deleteBlockedAppRule,
                                                        onSetAppCategoryOverride = viewModel::setAppCategoryOverride,
                                                        onClearAppCategoryOverride = viewModel::clearAppCategoryOverride,
                                                        onToggleRequireFirstWin = viewModel::updateNoInstagramBeforeFirstWin,
                                                        onToggleBlockReelsOnly = viewModel::updateBlockInstagramReelsOnly,
                                                        onToggleAllowOneReelNoScroll = viewModel::updateAllowOneReelNoScroll,
                                                        onToggleBlockFullOnLimit = viewModel::updateBlockFullAppOnLimit,
                                                        onToggleUpiSafeGuard = viewModel::updateUpiSafeGuardEnabled,
                                                        onToggleShowSystemApps = viewModel::updateShowSystemAppsInUsage,
                                                        onChangeAppIconStyle = viewModel::updateAppIconStyle,
                                                        onUpdateDailySocialLimit = viewModel::updateDailySocialLimit,
                                                        onAddTimelineEntry = viewModel::addTimelineEntry,
                                                        onCreatePriorityTask = { title ->
                                                            viewModel.addOrUpdateTask(
                                                                title = title,
                                                                dueEpochDay = AnalyticsEngine.todayEpochDay(),
                                                                priority = TaskPriority.HIGH,
                                                                category = "Weekly Priority"
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Dim scrim when Today's Expressive FAB menu is expanded
                    AnimatedVisibility(
                        visible = fabMenuExpanded && (selectedTab == MainTab.TODAY || selectedTab == MainTab.TASKS) && !hideDock,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { fabMenuExpanded = false }
                                )
                        )
                    }

                    // Subtle theme-aware vertical gradient fade + Split-Dock Bottom Row (Dock Pill + Expressive '+' on Today/Tasks)
                    if (!hideDock) {
                        val showSplitPlus = selectedTab == MainTab.TODAY || selectedTab == MainTab.TASKS
                        val localView = LocalView.current
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .height(104.dp)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.38f to MorningTheme.colors.background.copy(alpha = 0.85f),
                                        1f to MorningTheme.colors.background
                                    )
                                )
                        )

                        // Expandable M3 Expressive action pills directly above the thumb-zone '+' button
                        AnimatedVisibility(
                            visible = fabMenuExpanded && showSplitPlus,
                            enter = fadeIn(tween(160)) + slideInVertically(
                                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                            ) { it / 2 },
                            exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 3 },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(end = 16.dp, bottom = 84.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data class FabAction(
                                    val key: String,
                                    val label: String,
                                    val icon: androidx.compose.ui.graphics.vector.ImageVector,
                                    val onClick: () -> Unit
                                )

                                val allActions = listOf(
                                    FabAction("morning", "New Morning Step", Icons.Outlined.WbSunny) {
                                        MorningHaptics.tick(localView)
                                        fabMenuExpanded = false
                                        if (selectedTab == MainTab.TASKS && currentTasksSubTab == 3) {
                                            morningStepCreateSignal++
                                        } else {
                                            tasksInitialSubTab = 3
                                            currentTasksSubTab = 3
                                            selectedTab = MainTab.TASKS
                                            morningStepCreateSignal++
                                        }
                                    },
                                    FabAction("habit", "New Habit", Icons.Outlined.Repeat) {
                                        MorningHaptics.tick(localView)
                                        fabMenuExpanded = false
                                        if (selectedTab == MainTab.TASKS && currentTasksSubTab == 2) {
                                            habitCreateSignal++
                                        } else {
                                            tasksInitialSubTab = 2
                                            currentTasksSubTab = 2
                                            selectedTab = MainTab.TASKS
                                            habitCreateSignal++
                                        }
                                    },
                                    FabAction("idea", "Capture Idea", MorningIcons.Sparkle) {
                                        MorningHaptics.tick(localView)
                                        fabMenuExpanded = false
                                        quickCaptureMode = 1
                                        showQuickCapture = true
                                    },
                                    FabAction("task", "New Task", Icons.Outlined.CheckCircle) {
                                        MorningHaptics.tick(localView)
                                        fabMenuExpanded = false
                                        if (selectedTab == MainTab.TASKS && currentTasksSubTab == 0) {
                                            taskCreateSignal++
                                        } else {
                                            quickCaptureMode = 0
                                            showQuickCapture = true
                                        }
                                    }
                                )

                                val thumbKey = if (selectedTab == MainTab.TASKS) {
                                    when (currentTasksSubTab) {
                                        1 -> "idea"
                                        2 -> "habit"
                                        3 -> "morning"
                                        else -> "task"
                                    }
                                } else {
                                    "task"
                                }

                                val orderedActions = allActions.filter { it.key != thumbKey } +
                                    allActions.filter { it.key == thumbKey }

                                orderedActions.forEach { action ->
                                    SplitDockActionPill(
                                        label = action.label,
                                        icon = action.icon,
                                        onClick = action.onClick
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MorningFloatingDock(
                                selected = selectedTab,
                                onSelect = { tab ->
                                    fabMenuExpanded = false
                                    taskCreateSignal = 0
                                    habitCreateSignal = 0
                                    morningStepCreateSignal = 0
                                    selectedTab = tab
                                    if (tab == MainTab.TASKS) {
                                        tasksInitialSubTab = 0
                                        currentTasksSubTab = 0
                                    }
                                    if (tab == MainTab.INSIGHTS) insightsInitialSubTab = 0
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedVisibility(
                                visible = showSplitPlus,
                                enter = fadeIn(tween(180)) + expandHorizontally(
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                                exit = fadeOut(tween(130)) + shrinkHorizontally(tween(130))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(10.dp))
                                    ExpressiveSplitPlusButton(
                                        expanded = fabMenuExpanded,
                                        onClick = {
                                            MorningHaptics.tick(localView)
                                            fabMenuExpanded = !fabMenuExpanded
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showQuickCapture) {
                    QuickCaptureDialog(
                        todayEpochDay = state.todayEpochDay,
                        initialMode = quickCaptureMode,
                        onDismiss = { showQuickCapture = false },
                        onSaveTask = viewModel::addQuickTask,
                        onSaveIdea = { text, tag ->
                            viewModel.addIdea(text, tag)
                        }
                    )
                }

                if (showAntiProc) {
                    IgnitionExperienceDialog(
                        openTasks = remember(state.tasks) { state.tasks.filter { !it.isDeleted && !it.isCompleted } },
                        historyRecords = ignitionRecords,
                        onDismiss = { showAntiProc = false },
                        onSaveRecord = viewModel::saveIgnitionRecord,
                        onHandoffToFocus = { linkedTask, avoidedTitle, tinyStep, _ ->
                            viewModel.startFocus(
                                mode = FocusMode.POMODORO_25,
                                minutes = 25,
                                task = linkedTask,
                                note = "Continued from Ignition · Avoiding: $avoidedTitle · Step: $tinyStep"
                            )
                            showAntiProc = false
                            selectedTab = MainTab.FOCUS
                        }
                    )
                }
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshPermissionsAndUsage()
        }
    }
}

/**
 * OPTION B: Ultra-responsive icons-only floating pill navigation dock.
 * - All 5 destinations occupy equal fixed-width slots (weight(1f)).
 * - Neighbouring icons NEVER shift horizontally.
 * - One active pill slides smoothly underneath using graphicsLayer { translationX } (compositor-only).
 */
@Composable
private fun MorningFloatingDock(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val tabs = MainTab.entries
    val animatedIndex by animateFloatAsState(
        targetValue = selected.ordinal.toFloat(),
        animationSpec = tween(durationMillis = if (isCyber) 140 else 190, easing = FastOutSlowInEasing),
        label = "dockSlideIdx"
    )
    val dockShape = MorningTheme.shapes.dock
    val dockBg = when {
        isPop && MorningTheme.colors.isDark -> Color(0xFF181715)
        isPop -> Color(0xFF141311)
        else -> MorningTheme.colors.surfaceHigh
    }
    val dockBorder = when {
        isPop -> BorderStroke(1.5.dp, Color(0xFF34332F))
        MorningTheme.colors.isAmoled || isCyber -> BorderStroke(1.dp, MorningTheme.colors.border)
        else -> null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .popKeycapLip(
                enabled = isPop,
                cornerRadius = 22.dp,
                offsetX = 0.dp,
                offsetY = 3.dp,
                lipColor = if (MorningTheme.colors.isDark) Color(0xFF2B2933) else Color(0xFF141311)
            ),
        shape = dockShape,
        color = dockBg,
        shadowElevation = if (MorningTheme.colors.isAmoled || isCyber || isPop) 0.dp else 8.dp,
        border = dockBorder
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCyber) 10.dp else 8.dp,
                    vertical = if (isPop) 8.dp else 7.dp
                )
        ) {
            val slotWidthPx = with(density) { (maxWidth / tabs.size).toPx() }
            val slotWidthDp = maxWidth / tabs.size

            // Single compositor-only sliding active indicator (comfortably inset from outer rim)
            if (isCyber) {
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * slotWidthPx
                        }
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MorningTheme.colors.accent.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(slotWidthDp * 0.44f)
                            .height(2.5.dp)
                            .padding(bottom = 1.dp)
                            .background(MorningTheme.colors.accent, RoundedCornerShape(1.dp))
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * slotWidthPx
                        }
                        .padding(horizontal = if (isPop) 3.dp else 1.dp, vertical = if (isPop) 1.dp else 0.dp)
                        .background(
                            if (isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent,
                            RoundedCornerShape(25.dp)
                        )
                )
            }

            // Five equal fixed-width icon buttons
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isSelected = tab == selected
                    val targetTint = when {
                        isCyber && isSelected -> MorningTheme.colors.accent
                        isPop && isSelected -> com.morningos.app.ui.theme.OnAccentCharcoal
                        isPop -> Color(0xFFA6A49C)
                        isSelected -> MorningTheme.colors.onAccent
                        else -> MorningTheme.colors.textSecondary
                    }
                    val iconTint by animateColorAsState(
                        targetValue = targetTint,
                        animationSpec = tween(if (isCyber) 110 else 150),
                        label = "dockIconTint"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isSelected) {
                                    MorningHaptics.tick(view)
                                    onSelect(tab)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Thumb-zone 60dp × 60dp Material 3 Expressive '+' button sitting beside the floating dock on Today & Tasks:
 * - Editorial: soft squircle (20.dp) morphing smoothly to circle (30.dp) and rotating '+' → '×' (45°)
 *   when pressed/expanded via M3 Expressive spatial spring, subtle 1.dp tonal highlight.
 * - Pop: Coral Pink 3D keycap button (1.5.dp dark border + 3.dp bottom lip, #141311 icon).
 * - Cyber: asymmetric chamfered accent keycap (CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp)).
 */
@Composable
private fun ExpressiveSplitPlusButton(
    expanded: Boolean,
    onClick: () -> Unit
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val isDark = MorningTheme.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = if (expanded || pressed) 30.dp else 20.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splitPlusCorner"
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "splitPlusRot"
    )
    val fill = if (isPop) com.morningos.app.ui.theme.PopCoralPink else MorningTheme.colors.accent
    val shape = when {
        isCyber -> CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp, topStart = 4.dp, bottomEnd = 4.dp)
        isPop -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(corner)
    }
    val border = when {
        isPop -> BorderStroke(1.5.dp, Color(0xFF141311))
        isCyber -> BorderStroke(1.dp, MorningTheme.colors.accent)
        else -> BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.16f else 0.35f))
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(60.dp)
            .popKeycapLip(
                enabled = isPop,
                cornerRadius = 20.dp,
                offsetX = 1.dp,
                offsetY = 3.dp,
                lipColor = if (isDark) {
                    androidx.compose.ui.graphics.lerp(com.morningos.app.ui.theme.PopCoralPink, Color(0xFF141311), 0.55f)
                } else Color(0xFF141311)
            ),
        shape = shape,
        color = fill,
        contentColor = Color(0xFF141311),
        border = border,
        shadowElevation = if (isPop || isCyber || MorningTheme.colors.isAmoled) 0.dp else 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = MorningIcons.Plus,
                contentDescription = if (expanded) "Close actions" else "Quick actions",
                tint = Color(0xFF141311),
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }
    }
}

@Composable
private fun SplitDockActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val shape = when {
        isCyber -> CutCornerShape(topEnd = 10.dp, bottomStart = 10.dp, topStart = 4.dp, bottomEnd = 4.dp)
        isPop -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(18.dp)
    }
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.elevated,
        contentColor = if (isPop) Color(0xFF141311) else MorningTheme.colors.textPrimary,
        border = BorderStroke(
            width = if (isPop) 1.5.dp else 1.dp,
            color = if (isPop) Color(0xFF141311) else MorningTheme.colors.border
        ),
        shadowElevation = if (isPop || isCyber || MorningTheme.colors.isAmoled) 0.dp else 4.dp,
        modifier = Modifier.popKeycapLip(
            enabled = isPop,
            cornerRadius = 16.dp,
            offsetX = 1.dp,
            offsetY = 2.dp,
            lipColor = if (MorningTheme.colors.isDark) Color(0xFF2B2933) else Color(0xFF141311)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPop) Color(0xFF141311) else MorningTheme.colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (isPop) Color(0xFF141311) else MorningTheme.colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
