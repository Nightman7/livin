package com.morningos.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.morningos.app.data.local.AppCategory
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.data.local.MoodLevel
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.data.local.carriedDays
import com.morningos.app.data.local.priorityEnum
import com.morningos.app.data.local.sortedByPriorityUrgency
import com.morningos.app.data.prefs.DashboardModule
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.ScreenTimeUiState
import com.morningos.app.ui.components.CyberChassisSection
import com.morningos.app.ui.components.CyberDottedDivider
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EntranceFadeSlide
import com.morningos.app.ui.components.ExpressiveDivider
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.InlineCheckIndicator
import com.morningos.app.ui.components.MicroBlockBar
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorningIcons
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.PopFolderSection
import com.morningos.app.ui.components.ProgressRing
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.components.ThemedEmptySlotCard
import com.morningos.app.ui.components.ProgressiveTopScrim
import com.morningos.app.ui.components.cyberDotMatrix
import com.morningos.app.ui.components.formatDurationMs
import com.morningos.app.ui.components.wellbeingCategoryColor
import com.morningos.app.ui.modals.DashboardCustomizeDialog
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.tabular
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    state: MorningOSUiState,
    screenTimeState: ScreenTimeUiState = ScreenTimeUiState(),
    onToggleTask: (TaskEntity) -> Unit,
    onToggleHabit: (String) -> Unit,
    onToggleMorningStep: (String) -> Unit,
    onSkipMorningStep: (String) -> Unit = {},
    onUndoSkipMorningStep: (String) -> Unit = {},
    onQuickMood: (Int) -> Unit,
    onStartQuickFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenMorning: () -> Unit,
    onOpenWellbeing: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickCapture: () -> Unit = {},
    onOpenAntiProcrastination: () -> Unit,
    onSaveDashboardLayout: (orderedIds: List<String>, visibleIds: List<String>) -> Unit,
    onCarryForward: () -> Unit,
    onScrollDirectionChanged: (scrollingDown: Boolean) -> Unit = {}
) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCustomize by remember { mutableStateOf(false) }
    var showConsistencySheet by remember { mutableStateOf(false) }

    val dateFormatted = remember(state.todayEpochDay) {
        LocalDate.ofEpochDay(state.todayEpochDay).format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    }
    val greeting = remember(state.todayEpochDay) { AnalyticsEngine.playfulGreeting(epochDay = state.todayEpochDay) }
    var thoughtOffset by remember { mutableStateOf(0) }
    var currentHour by remember { mutableIntStateOf(LocalTime.now().hour) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentHour = LocalTime.now().hour
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val morningDoneCount = state.morningCompletionsToday.count { id -> state.morningSteps.any { it.id == id } }
    val morningSkippedCount = state.morningSkippedToday.count { id ->
        state.morningSteps.any { it.id == id } && !state.morningCompletionsToday.contains(id)
    }
    val morningTotalCount = state.morningSteps.size
    val morningResolvedCount = morningDoneCount + morningSkippedCount
    val morningAllResolved = morningTotalCount > 0 && morningResolvedCount >= morningTotalCount
    val morningAllCompleted = morningAllResolved && morningSkippedCount == 0
    val isAfterNoon = currentHour >= 12
    // 3-beat choreography when all morning steps resolve live:
    // 1) Keep open & celebrate (spring pop + soft haptic) so the final check & strikethrough land
    // 2) Softly fold the tray shut into its compact "Morning complete" lid
    // 3) Gently glide the collapsed lid down to second-last (right above Daily Mood)
    var morningExpanded by remember { mutableStateOf(!morningAllResolved && !isAfterNoon) }
    var morningSunk by remember { mutableStateOf(isAfterNoon || morningAllResolved) }
    var morningCelebratePulse by remember { mutableStateOf(false) }
    var morningCelebrateToken by remember { mutableIntStateOf(0) }
    var top3CelebrateToken by remember { mutableIntStateOf(0) }
    val allTop3Done = state.topThreeTasks.size >= 3 && state.topThreeTasks.all { it.isCompleted }
    var prevAllTop3Done by remember { mutableStateOf(allTop3Done) }
    androidx.compose.runtime.LaunchedEffect(allTop3Done) {
        if (allTop3Done && !prevAllTop3Done) {
            top3CelebrateToken++
            MorningHaptics.milestone(view)
        }
        prevAllTop3Done = allTop3Done
    }
    var prevMorningAllResolved by remember { mutableStateOf(morningAllResolved) }
    androidx.compose.runtime.LaunchedEffect(morningAllResolved, isAfterNoon) {
        if (morningAllResolved && !prevMorningAllResolved) {
            // Beat 1: Happy spring pop + celebration spark burst while final check + strikethrough play out
            morningCelebratePulse = true
            morningCelebrateToken++
            delay(320L)
            morningCelebratePulse = false
            delay(560L)
            // Beat 2: Cozy fold shut while still in place
            MorningHaptics.tick(view)
            morningExpanded = false
            delay(620L)
            // Beat 3: Smoothly glide the folded lid down to second-last (above Mood)
            morningSunk = true
        } else if (!morningAllResolved && prevMorningAllResolved && !isAfterNoon) {
            morningSunk = false
            delay(180L)
            morningExpanded = true
        } else if (isAfterNoon && !morningSunk) {
            morningSunk = true
        }
        prevMorningAllResolved = morningAllResolved
    }
    val morningScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (morningCelebratePulse) 1.022f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "morning_celebrate_scale"
    )
    val morningChevronRotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (morningExpanded) 0f else 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "morning_chevron_rot"
    )

    val visible = state.preferences.visibleDashboardModules
    val orderedModuleIds = remember(state.preferences.dashboardModuleOrder) {
        val allIds = DashboardModule.entries.map { it.id }
        val known = state.preferences.dashboardModuleOrder.filter { it in allIds }.distinct()
        known + allIds.filterNot { it in known }
    }
    // Sink Morning Protocol to second-last (directly above Daily Mood) once morningSunk is true
    val displayModuleOrder = remember(orderedModuleIds, morningSunk, visible) {
        if (!morningSunk || !orderedModuleIds.contains(DashboardModule.MORNING_PROTOCOL.id)) {
            orderedModuleIds
        } else {
            val withoutMorning = orderedModuleIds.filterNot { it == DashboardModule.MORNING_PROTOCOL.id }.toMutableList()
            val moodIdx = withoutMorning.indexOf(DashboardModule.MOOD.id)
            val insertAt = if (moodIdx >= 0) moodIdx else withoutMorning.size
            withoutMorning.add(insertAt.coerceIn(0, withoutMorning.size), DashboardModule.MORNING_PROTOCOL.id)
            withoutMorning
        }
    }
    val settlingTaskIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val todayScope = androidx.compose.runtime.rememberCoroutineScope()
    val settlingSnapshot = settlingTaskIds.toList()
    val pendingUpcoming = remember(state.tasks, state.todayEpochDay, settlingSnapshot) {
        state.tasks.filter {
            !it.isDeleted && !it.isTopThree && (!it.isCompleted || it.id in settlingSnapshot)
        }
            .sortedByPriorityUrgency(state.todayEpochDay)
            .take(5)
    }
    val completedTodayUpcoming = remember(state.tasks, state.todayEpochDay, settlingSnapshot) {
        val zone = java.time.ZoneId.systemDefault()
        state.tasks.filter { t ->
            if (t.isDeleted || t.isTopThree || !t.isCompleted || t.id in settlingSnapshot) return@filter false
            val ts = t.completedAt ?: return@filter false
            java.time.Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toEpochDay() == state.todayEpochDay
        }.sortedBy { it.completedAt ?: 0L }
    }
    val upcomingTasks = remember(pendingUpcoming, completedTodayUpcoming) {
        pendingUpcoming + completedTodayUpcoming
    }
    val showTop3 = visible.contains(DashboardModule.TOP_THREE.id)
    val showHabits = visible.contains(DashboardModule.HABITS.id)
    val showUpcoming = visible.contains(DashboardModule.UPCOMING_TASKS.id)
    val allThreeEmpty = false
    val firstEmptySlotId = if (allThreeEmpty) {
        orderedModuleIds.firstOrNull {
            it == DashboardModule.TOP_THREE.id || it == DashboardModule.HABITS.id || it == DashboardModule.UPCOMING_TASKS.id
        }
    } else null
    val consistency = remember(
        state.todayTasks,
        state.habits,
        state.habitCompletions,
        state.morningSteps,
        state.morningCompletionsToday,
        state.todayEpochDay
    ) {
        AnalyticsEngine.calculateConsistencyIndex(
            todayTasks = state.todayTasks,
            activeHabits = state.habits,
            habitCompletionsToday = state.habitCompletions.filter { it.epochDay == state.todayEpochDay },
            morningSteps = state.morningSteps,
            morningDoneIdsToday = state.morningCompletionsToday,
            todayDay = state.todayEpochDay
        )
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    val isScrolled by remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 28
        }
    }
    var prevIndex by remember { mutableStateOf(0) }
    var prevOffset by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val idx = listState.firstVisibleItemIndex
        val off = listState.firstVisibleItemScrollOffset
        when {
            idx == 0 && off <= 12 -> onScrollDirectionChanged(false)
            idx > prevIndex || (idx == prevIndex && off > prevOffset + 12) -> onScrollDirectionChanged(true)
            idx < prevIndex || (idx == prevIndex && off < prevOffset - 12) -> onScrollDirectionChanged(false)
        }
        prevIndex = idx
        prevOffset = off
    }
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val isEditorialMode = !isCyber && !isPop
    val dailyProgressVisible = visible.contains(DashboardModule.DAILY_PROGRESS.id)
    val mergeScreenTimeIntoDailyProgress = dailyProgressVisible

    // Hoisted Screen Time summary used both by the Editorial footer strip inside Daily Progress
    // and by the standalone Screen Time card in Pop/Cyber (or when Daily Progress is hidden).
    val stLimit = state.preferences.dailySocialLimitMinutes.coerceAtLeast(1)
    val stIgUsed = state.instagramMinutesToday
    val stIgOverLimit = stIgUsed >= stLimit
    val stTodayApps = remember(screenTimeState.appSnapshots, screenTimeState.categoryOverrides, state.todayEpochDay) {
        screenTimeState.appSnapshots
            .filter { it.epochDay == state.todayEpochDay }
            .map { snap ->
                val cat = screenTimeState.categoryOverrides[snap.packageName] ?: AppCategory.fromName(snap.category)
                cat to snap.foregroundMs
            }
    }
    val stTodayTotalMs = remember(stTodayApps) { stTodayApps.sumOf { it.second } }
    val stCatTotals = remember(stTodayApps) {
        stTodayApps.groupBy({ it.first }, { it.second })
            .mapValues { it.value.sum() }
            .entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
    }
    val stDeltaPct = remember(screenTimeState.dailySnapshots, state.todayEpochDay, stTodayTotalMs) {
        if (stTodayTotalMs <= 0L) null
        else {
            val prior = screenTimeState.dailySnapshots
                .filter { it.epochDay in (state.todayEpochDay - 7)..(state.todayEpochDay - 1) && it.totalDurationMs > 0L }
            if (prior.isEmpty()) null
            else {
                val prevAvg = prior.sumOf { it.totalDurationMs } / prior.size
                if (prevAvg <= 0L) null
                else (((stTodayTotalMs - prevAvg) * 100L) / prevAvg).toInt()
            }
        }
    }
    val stTotalDisplay = when {
        !state.hasUsageAccess -> "—"
        stTodayTotalMs > 0L -> formatDurationMs(stTodayTotalMs)
        state.screenTimeToday.isNotEmpty() -> AnalyticsEngine.formatMinutes(state.screenTimeToday.sumOf { it.usageMinutes })
        else -> "0m"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .cyberDotMatrix(enabled = isCyber, isDark = MorningTheme.colors.isDark)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Tight balanced top padding + dock clearance (FAB moved to top-right header on Today)
            contentPadding = PaddingValues(
                start = com.morningos.app.ui.theme.MorningSpacing.screenHorizontal,
                end = com.morningos.app.ui.theme.MorningSpacing.screenHorizontal,
                top = 10.dp,
                bottom = 128.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isEditorialMode) 14.dp else com.morningos.app.ui.theme.MorningSpacing.sectionGap)
        ) {
            // Top header — tight 3-line block with icons floated TopEnd so 38dp touch targets never inflate eyebrow gap
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = com.morningos.app.ui.theme.styledEyebrow(dateFormatted),
                            style = MaterialTheme.typography.labelMedium.copy(
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = MorningTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp, end = 80.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        val greetingName = state.preferences.userName.trim()
                        val fullGreeting = if (greetingName.isNotBlank()) "$greeting, $greetingName" else greeting
                        val cyberFontSize = when {
                            fullGreeting.length > 26 -> 18.5f
                            fullGreeting.length > 20 -> 20f
                            else -> 21.5f
                        }
                        Text(
                            text = fullGreeting,
                            style = when {
                                MorningTheme.isPop -> MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = MorningTheme.displayFont,
                                    fontSize = androidx.compose.ui.unit.TextUnit(
                                        if (fullGreeting.length > 24) 22f else 24f,
                                        androidx.compose.ui.unit.TextUnitType.Sp
                                    ),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(27f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                                isCyber -> MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(cyberFontSize, androidx.compose.ui.unit.TextUnitType.Sp),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(cyberFontSize + 4.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-0.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                                else -> MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = MorningTheme.displayFont,
                                    fontSize = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(31f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-0.28f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                )
                            },
                            color = MorningTheme.colors.textPrimary,
                            softWrap = true,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = AnalyticsEngine.dailyThought(state.todayEpochDay, thoughtOffset),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = when {
                                    isCyber -> com.morningos.app.ui.theme.JetBrainsMono
                                    isPop -> com.morningos.app.ui.theme.PlusJakartaSans
                                    else -> androidx.compose.ui.text.font.FontFamily.SansSerif
                                },
                                fontStyle = FontStyle.Normal,
                                fontSize = androidx.compose.ui.unit.TextUnit(if (isCyber) 12f else 14f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(if (isCyber) 17f else 19.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                letterSpacing = androidx.compose.ui.unit.TextUnit(if (isCyber) 0.0f else 0.14f, androidx.compose.ui.unit.TextUnitType.Sp),
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = if (MorningTheme.colors.isDark) androidx.compose.ui.graphics.Color(0xFFA3A098) else MorningTheme.colors.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    MorningHaptics.tick(view)
                                    thoughtOffset++
                                }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onOpenCoach, modifier = Modifier.size(36.dp)) {
                            Icon(
                                MorningIcons.Sparkle,
                                contentDescription = "Personal AI Coach",
                                tint = if (isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = MorningTheme.colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Carry-forward banner (never auto-completes unfinished tasks)
            if (state.overdueCount > 0) {
                item {
                    when {
                        isCyber -> {
                            val warnShape = CutCornerShape(6.dp)
                            val warnColor = MorningTheme.colors.amber
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(warnShape)
                                    .background(if (MorningTheme.colors.isAmoled) androidx.compose.ui.graphics.Color(0xFF14110D) else MorningTheme.colors.amberSoft)
                                    .border(1.dp, warnColor.copy(alpha = 0.65f), warnShape)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "[WARN] ${state.overdueCount} UNFINISHED",
                                        style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                        color = warnColor
                                    )
                                    Text(
                                        "Nothing is auto-completed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MorningTheme.colors.textPrimary.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CutCornerShape(4.dp))
                                        .background(warnColor)
                                        .clickable {
                                            MorningHaptics.tick(view)
                                            onCarryForward()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "CARRY FWD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OnAccentCharcoal
                                    )
                                }
                            }
                        }
                        isPop -> {
                            val stickerColor = com.morningos.app.ui.theme.PopSoftTangerine
                            val stickerLip = if (MorningTheme.colors.isDark) {
                                androidx.compose.ui.graphics.lerp(stickerColor, OnAccentCharcoal, 0.56f)
                            } else OnAccentCharcoal
                            val stickerShape = RoundedCornerShape(16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 3.dp)
                                    .drawBehind {
                                        drawRoundRect(
                                            color = stickerLip,
                                            topLeft = androidx.compose.ui.geometry.Offset(1.5.dp.toPx(), 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx())
                                        )
                                    }
                                    .clip(stickerShape)
                                    .background(stickerColor)
                                    .border(1.5.dp, OnAccentCharcoal, stickerShape)
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        "${state.overdueCount} unfinished task${if (state.overdueCount == 1) "" else "s"} from earlier",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = OnAccentCharcoal
                                    )
                                    Text(
                                        "Nothing is auto-completed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnAccentCharcoal.copy(alpha = 0.78f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(OnAccentCharcoal)
                                        .clickable {
                                            MorningHaptics.tick(view)
                                            onCarryForward()
                                        }
                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        "Carry forward",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = androidx.compose.ui.graphics.Color(0xFFF7F5F0)
                                    )
                                }
                            }
                        }
                        else -> {
                            EditorialCard(
                                containerColor = MorningTheme.colors.amberSoft,
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${state.overdueCount} unfinished task${if (state.overdueCount == 1) "" else "s"} from earlier",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MorningTheme.colors.textPrimary
                                        )
                                        Text(
                                            "Nothing is auto-completed. Bring them forward?",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MorningTheme.colors.textSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(onClick = {
                                        MorningHaptics.tick(view)
                                        onCarryForward()
                                    }, shape = RoundedCornerShape(12.dp)) {
                                        Text("Carry forward", style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // Expressive morphing primary actions
        item {
            EntranceFadeSlide(delayMillis = 30) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MorphingActionButton(
                        text = if (state.activeFocus.isActive) "Resume focus" else "Start focus",
                        containerColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopMint else MorningTheme.colors.accent,
                        contentColor = MorningTheme.colors.onAccent,
                        leadingIcon = {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            MorningHaptics.confirm(view)
                            onStartQuickFocus()
                        }
                    )
                    MorphingActionButton(
                        text = "Stuck? Reset",
                        containerColor = if (isPop && MorningTheme.colors.isDark) androidx.compose.ui.graphics.Color(0xFF1D1C22) else MorningTheme.colors.surface,
                        contentColor = MorningTheme.colors.textPrimary,
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopSoftTangerine else MorningTheme.colors.accent,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            MorningHaptics.tick(view)
                            onOpenAntiProcrastination()
                        }
                    )
                }
            }
        }

        // Render dashboard modules in the exact user-configured order
        displayModuleOrder.forEach { moduleId ->
            if (!visible.contains(moduleId)) return@forEach
            when (moduleId) {
                DashboardModule.DAILY_PROGRESS.id -> {
                    item(key = "mod_progress") {
                        val pct = (state.dailyProgressFraction * 100).toInt()
                        val doneTasks = state.todayTasks.count { it.isCompleted }
                        val isPopCard = MorningTheme.isPop
                        val isCyberCard = MorningTheme.isCyber
                        val isEditorialCard = !isPopCard && !isCyberCard
                        val heroBg = when {
                            isPopCard -> com.morningos.app.ui.theme.PopButterYellow
                            isEditorialCard -> androidx.compose.ui.graphics.lerp(
                                MorningTheme.colors.elevated,
                                MorningTheme.colors.accent,
                                if (MorningTheme.colors.isDark) 0.12f else 0.10f
                            )
                            else -> if (MorningTheme.colors.isAmoled) androidx.compose.ui.graphics.Color(0xFF0C0F14) else MorningTheme.colors.elevated
                        }
                        val heroPrimary = if (isPopCard) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.textPrimary
                        val heroSecondary = if (isPopCard) com.morningos.app.ui.theme.OnAccentCharcoal.copy(alpha = 0.72f) else MorningTheme.colors.textSecondary
                        val showMergedScreenTime = mergeScreenTimeIntoDailyProgress && visible.contains(DashboardModule.ANTI_SCROLL.id)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            EditorialCard(
                                isHero = true,
                                containerColor = heroBg,
                                contentPadding = 14.dp,
                                onClick = {
                                    MorningHaptics.tick(view)
                                    showConsistencySheet = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    if (state.dailyProgressFraction >= 1f) {
                                        com.morningos.app.ui.components.ExpressiveMilestoneBadge(
                                            label = "100%",
                                            size = 78.dp
                                        )
                                    } else {
                                        ProgressRing(
                                            progress = state.dailyProgressFraction,
                                            size = 78.dp,
                                            strokeWidth = if (isPopCard) 9.dp else 8.dp,
                                            progressColor = if (isPopCard) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.accent,
                                            trackColor = if (isPopCard) com.morningos.app.ui.theme.OnAccentCharcoal.copy(alpha = 0.24f) else MorningTheme.colors.track
                                        ) {
                                            Text(
                                                "$pct%",
                                                style = MaterialTheme.typography.titleLarge.tabular(),
                                                color = heroPrimary
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                if (isCyberCard) "[00] PROGRESS" else "DAILY PROGRESS",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = heroSecondary
                                            )
                                            val targetIdx = consistency.score ?: 0
                                            val animatedIdx by androidx.compose.animation.core.animateIntAsState(
                                                targetValue = targetIdx,
                                                animationSpec = androidx.compose.animation.core.tween(
                                                    durationMillis = if (isCyberCard) 260 else 560,
                                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                                ),
                                                label = "index_rollup"
                                            )
                                            StatusPill(
                                                text = consistency.score?.let { "Index $animatedIdx" } ?: "No plan",
                                                backgroundColor = when {
                                                    isPopCard -> com.morningos.app.ui.theme.OnAccentCharcoal
                                                    isEditorialCard -> MorningTheme.colors.accent
                                                    else -> MorningTheme.colors.accentSoft
                                                },
                                                contentColor = when {
                                                    isPopCard -> androidx.compose.ui.graphics.Color(0xFFF7F5F0)
                                                    isEditorialCard -> com.morningos.app.ui.theme.OnAccentCharcoal
                                                    else -> MorningTheme.colors.textPrimary
                                                }
                                            )
                                        }
                                        Text(
                                            AnalyticsEngine.formatMinutes(state.todayFocusMinutes),
                                            style = MaterialTheme.typography.headlineMedium.tabular(),
                                            color = heroPrimary
                                        )
                                        Text(
                                            "focused · $doneTasks/${state.todayTasks.size} tasks · ${state.morningCompletionsToday.size}/${state.morningSteps.size} morning",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = heroSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (showMergedScreenTime && isEditorialCard) {
                                    val accent = MorningTheme.colors.accent
                                    HairlineDivider(Modifier.padding(top = 12.dp, bottom = 10.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                MorningHaptics.tick(view)
                                                onOpenWellbeing()
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "SCREEN TIME · $stTotalDisplay",
                                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                                color = MorningTheme.colors.textPrimary,
                                                maxLines = 1
                                            )
                                            if (stDeltaPct != null && stDeltaPct != 0) {
                                                Text(
                                                    text = if (stDeltaPct < 0) "↓ ${-stDeltaPct}%" else "↑ $stDeltaPct%",
                                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                                    color = if (stDeltaPct < 0) accent else MorningTheme.colors.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(MorningTheme.colors.track)
                                        ) {
                                            if (stCatTotals.isNotEmpty() && stTodayTotalMs > 0L) {
                                                stCatTotals.forEachIndexed { idx, (_, ms) ->
                                                    val w = (ms.toFloat() / stTodayTotalMs.toFloat()).coerceAtLeast(0.03f)
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(w)
                                                            .fillMaxSize()
                                                            .background(
                                                                when (idx) {
                                                                    0 -> accent
                                                                    1 -> accent.copy(alpha = 0.62f)
                                                                    2 -> accent.copy(alpha = 0.38f)
                                                                    else -> accent.copy(alpha = 0.22f)
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                        StatusPill(
                                            text = "IG ${stIgUsed}m / ${stLimit}m",
                                            backgroundColor = if (stIgOverLimit) accent else MorningTheme.colors.surface,
                                            contentColor = if (stIgOverLimit) OnAccentCharcoal else MorningTheme.colors.textSecondary
                                        )
                                    }
                                }
                                if (showMergedScreenTime && isCyberCard) {
                                    val accent = MorningTheme.colors.accent
                                    Spacer(Modifier.height(10.dp))
                                    CyberDottedDivider(color = accent.copy(alpha = 0.28f))
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CutCornerShape(4.dp))
                                            .clickable {
                                                MorningHaptics.tick(view)
                                                onOpenWellbeing()
                                            }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "SCR:$stTotalDisplay",
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                            color = MorningTheme.colors.textPrimary,
                                            maxLines = 1
                                        )
                                        if (stDeltaPct != null && stDeltaPct != 0) {
                                            Text(
                                                text = if (stDeltaPct < 0) "↓ ${-stDeltaPct}%" else "↑ $stDeltaPct%",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = if (stDeltaPct < 0) accent else MorningTheme.colors.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                        MicroBlockBar(
                                            progress = if (stLimit > 0) (stIgUsed.toFloat() / stLimit.toFloat()).coerceIn(0f, 1f) else 0f,
                                            color = if (stIgOverLimit) MorningTheme.colors.danger else accent,
                                            trackColor = if (MorningTheme.colors.isDark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f) else MorningTheme.colors.track.copy(alpha = 0.55f),
                                            height = 6.dp,
                                            blockWidth = 4.dp,
                                            gap = 1.5.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "IG ${stIgUsed}/${stLimit}m",
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                            color = if (stIgOverLimit) MorningTheme.colors.danger else MorningTheme.colors.textSecondary,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .border(
                                                    0.75.dp,
                                                    if (stIgOverLimit) MorningTheme.colors.danger.copy(alpha = 0.6f) else MorningTheme.colors.border,
                                                    CutCornerShape(3.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            // Pop: slim connected dark Screen Time cartridge tray tucked symmetrically inside the flat underside of the yellow card
                            if (showMergedScreenTime && isPopCard) {
                                val trayShape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                val trayBg = if (MorningTheme.colors.isAmoled) androidx.compose.ui.graphics.Color(0xFF101014) else if (MorningTheme.colors.isDark) androidx.compose.ui.graphics.Color(0xFF15151B) else androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                                val trayBorder = if (MorningTheme.colors.isDark) com.morningos.app.ui.theme.PopCoralPink.copy(alpha = 0.85f) else OnAccentCharcoal
                                val trayLip = if (MorningTheme.colors.isDark) androidx.compose.ui.graphics.lerp(com.morningos.app.ui.theme.PopCoralPink, OnAccentCharcoal, 0.58f) else OnAccentCharcoal
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp)
                                        .drawBehind {
                                            val r = 16.dp.toPx()
                                            val ox = 1.5.dp.toPx()
                                            val oy = 3.dp.toPx()
                                            val p = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(ox, 0f)
                                                lineTo(ox, size.height - r + oy)
                                                quadraticTo(ox, size.height + oy, r + ox, size.height + oy)
                                                lineTo(size.width - r + ox, size.height + oy)
                                                quadraticTo(size.width + ox, size.height + oy, size.width + ox, size.height - r + oy)
                                                lineTo(size.width + ox, 0f)
                                                close()
                                            }
                                            drawPath(p, color = trayLip)
                                        }
                                        .clip(trayShape)
                                        .background(trayBg)
                                        .drawBehind {
                                            val stroke = 1.5.dp.toPx()
                                            val half = stroke / 2f
                                            val r = 16.dp.toPx()
                                            val w = size.width
                                            val h = size.height
                                            val bp = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(half, 0f)
                                                lineTo(half, h - r)
                                                quadraticTo(half, h - half, r, h - half)
                                                lineTo(w - r, h - half)
                                                quadraticTo(w - half, h - half, w - half, h - r)
                                                lineTo(w - half, 0f)
                                            }
                                            drawPath(bp, color = trayBorder, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                                        }
                                        .clickable {
                                            MorningHaptics.tick(view)
                                            onOpenWellbeing()
                                        }
                                        .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "SCREEN · $stTotalDisplay",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                        color = MorningTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MorningTheme.colors.track)
                                    ) {
                                        if (stCatTotals.isNotEmpty() && stTodayTotalMs > 0L) {
                                            stCatTotals.forEachIndexed { idx, (_, ms) ->
                                                val w = (ms.toFloat() / stTodayTotalMs.toFloat()).coerceAtLeast(0.03f)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(w)
                                                        .fillMaxSize()
                                                        .background(
                                                            when (idx) {
                                                                0 -> com.morningos.app.ui.theme.PopMint
                                                                1 -> com.morningos.app.ui.theme.PopPeriwinkle
                                                                2 -> com.morningos.app.ui.theme.PopCoralPink
                                                                else -> com.morningos.app.ui.theme.PopButterYellow
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(com.morningos.app.ui.theme.PopCoralPink)
                                            .border(1.25.dp, OnAccentCharcoal, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "IG ${stIgUsed}m",
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.ExtraBold),
                                            color = OnAccentCharcoal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardModule.TOP_THREE.id -> {
                    if (allThreeEmpty) {
                        if (firstEmptySlotId == moduleId) {
                            item(key = "mod_all_empty") {
                                if (isCyber) {
                                    CyberChassisSection(moduleTag = "01", title = "Day Setup", footerText = "Tap any slot to initialize") {
                                        CompactInlineActionRow("THREE MOST IMPORTANT", "+ Pick priorities", onOpenTasks)
                                        CyberDottedDivider()
                                        CompactInlineActionRow("TODAY'S HABITS", "+ Add habit", onOpenHabits)
                                        CyberDottedDivider()
                                        CompactInlineActionRow("UPCOMING TASKS", "+ Add task", onOpenTasks)
                                    }
                                } else if (isPop) {
                                    PopFolderSection(tabColor = com.morningos.app.ui.theme.PopPeriwinkle, icon = Icons.Outlined.PushPin, title = "Set Up Your Day") {
                                        CompactInlineActionRow("THREE MOST IMPORTANT", "+ Pick priorities", onOpenTasks)
                                        HairlineDivider(Modifier.padding(horizontal = 8.dp))
                                        CompactInlineActionRow("TODAY'S HABITS", "+ Add habit", onOpenHabits)
                                        HairlineDivider(Modifier.padding(horizontal = 8.dp))
                                        CompactInlineActionRow("UPCOMING TASKS", "+ Add task", onOpenTasks)
                                    }
                                } else {
                                    EditorialCard(containerColor = MorningTheme.colors.surface, contentPadding = 0.dp) {
                                        CompactInlineActionRow("THREE MOST IMPORTANT", "+ Pick priorities", onOpenTasks)
                                        HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                        CompactInlineActionRow("TODAY'S HABITS", "+ Add habit", onOpenHabits)
                                        HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                        CompactInlineActionRow("UPCOMING TASKS", "+ Add task", onOpenTasks)
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "mod_top_three") {
                            if (state.topThreeTasks.isEmpty()) {
                                ThemedEmptySlotCard(
                                    label = "Three Most Important",
                                    actionLabel = "+ Pick priorities",
                                    popAccentColor = com.morningos.app.ui.theme.PopPeriwinkle,
                                    onClick = onOpenTasks
                                )
                            } else {
                                val topThreeBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                                    state.topThreeTasks.forEachIndexed { idx, task ->
                                        if (idx > 0) {
                                            if (isCyber) CyberDottedDivider(Modifier.padding(vertical = 4.dp))
                                            else HairlineDivider(Modifier.padding(vertical = 4.dp))
                                        }
                                        val isLastRemaining = !task.isCompleted && state.topThreeTasks.count { !it.isCompleted } == 1
                                        val triggerToggle = {
                                            if (task.isCompleted) {
                                                MorningHaptics.uncheck(view)
                                            } else if (isLastRemaining) {
                                                MorningHaptics.milestone(view)
                                            } else {
                                                MorningHaptics.topOrHabitComplete(view)
                                            }
                                            onToggleTask(task)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = triggerToggle)
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            com.morningos.app.ui.components.ExpressiveCheckButton(
                                                checked = task.isCompleted,
                                                visualSize = 21.dp,
                                                touchSize = 32.dp,
                                                accentColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopPeriwinkle else MorningTheme.colors.accent,
                                                interactive = true,
                                                onToggle = triggerToggle
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            com.morningos.app.ui.components.AnimatedStrikeText(
                                                text = task.title,
                                                struck = task.isCompleted,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    lineHeight = MaterialTheme.typography.titleMedium.fontSize * 1.25f
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Box {
                                                StatusPill(
                                                    text = "#${idx + 1}",
                                                    backgroundColor = when {
                                                        MorningTheme.isPop && idx == 0 -> com.morningos.app.ui.theme.PopPeriwinkle
                                                        !MorningTheme.isPop && !MorningTheme.isCyber && idx == 0 -> MorningTheme.colors.accentSoft
                                                        else -> MorningTheme.colors.surface
                                                    },
                                                    contentColor = when {
                                                        MorningTheme.isPop && idx == 0 -> com.morningos.app.ui.theme.OnAccentCharcoal
                                                        !MorningTheme.isPop && !MorningTheme.isCyber && idx == 0 -> MorningTheme.colors.accent
                                                        else -> MorningTheme.colors.textSecondary
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                when {
                                    isCyber -> CyberChassisSection(
                                        moduleTag = "01",
                                        title = "Three Most Important",
                                        actionLabel = "Manage",
                                        onAction = onOpenTasks,
                                        footerText = "${state.topThreeTasks.count { it.isCompleted }}/${state.topThreeTasks.size} completed",
                                        trayContent = topThreeBody
                                    )
                                    isPop -> PopFolderSection(
                                        tabColor = com.morningos.app.ui.theme.PopPeriwinkle,
                                        icon = Icons.Outlined.PushPin,
                                        title = "Three Most Important",
                                        actionLabel = "Manage",
                                        onAction = onOpenTasks,
                                        trayContent = topThreeBody
                                    )
                                    else -> EditorialCard(contentPadding = 14.dp) {
                                        SectionHeader(
                                            title = "Three Most Important Tasks",
                                            actionLabel = "Manage",
                                            onAction = onOpenTasks
                                        )
                                        Spacer(Modifier.height(com.morningos.app.ui.theme.MorningSpacing.cardHeaderToContent))
                                        topThreeBody()
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardModule.ANTI_SCROLL.id -> if (!mergeScreenTimeIntoDailyProgress) {
                    item(key = "mod_wellbeing") {
                        val accent = MorningTheme.colors.accent
                        val limit = state.preferences.dailySocialLimitMinutes.coerceAtLeast(1)
                        val igUsed = state.instagramMinutesToday
                        val igOverLimit = igUsed >= limit

                        val todayApps = remember(screenTimeState.appSnapshots, screenTimeState.categoryOverrides, state.todayEpochDay) {
                            screenTimeState.appSnapshots
                                .filter { it.epochDay == state.todayEpochDay }
                                .map { snap ->
                                    val cat = screenTimeState.categoryOverrides[snap.packageName] ?: AppCategory.fromName(snap.category)
                                    cat to snap.foregroundMs
                                }
                        }
                        val todayTotalMs = remember(todayApps) { todayApps.sumOf { it.second } }
                        val catTotals = remember(todayApps) {
                            todayApps.groupBy({ it.first }, { it.second })
                                .mapValues { it.value.sum() }
                                .entries
                                .filter { it.value > 0L }
                                .sortedByDescending { it.value }
                        }

                        // Honest comparison vs average of prior 7 recorded days (null if no prior data)
                        val deltaPct = remember(screenTimeState.dailySnapshots, state.todayEpochDay, todayTotalMs) {
                            if (todayTotalMs <= 0L) null
                            else {
                                val prior = screenTimeState.dailySnapshots
                                    .filter { it.epochDay in (state.todayEpochDay - 7)..(state.todayEpochDay - 1) && it.totalDurationMs > 0L }
                                if (prior.isEmpty()) null
                                else {
                                    val prevAvg = prior.sumOf { it.totalDurationMs } / prior.size
                                    if (prevAvg <= 0L) null
                                    else (((todayTotalMs - prevAvg) * 100L) / prevAvg).toInt()
                                }
                            }
                        }

                        val totalDisplay = when {
                            !state.hasUsageAccess -> "—"
                            todayTotalMs > 0L -> formatDurationMs(todayTotalMs)
                            state.screenTimeToday.isNotEmpty() -> AnalyticsEngine.formatMinutes(state.screenTimeToday.sumOf { it.usageMinutes })
                            else -> "0m"
                        }
                        val captionText = when {
                            !state.hasUsageAccess -> "Tap to enable Usage Access"
                            catTotals.isEmpty() -> "No foreground usage yet"
                            else -> catTotals.take(2).joinToString(" · ") { (cat, ms) -> "${cat.shortLabel} ${formatDurationMs(ms)}" }
                        }

                        EditorialCard(
                            isHero = true,
                            onClick = onOpenWellbeing,
                            containerColor = MorningTheme.colors.elevated,
                            popLipTint = com.morningos.app.ui.theme.PopCoralPink,
                            contentPadding = 16.dp
                        ) {
                            // Top row: SCREEN TIME eyebrow + inline IG pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = com.morningos.app.ui.theme.styledEyebrow("Screen Time"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    ),
                                    color = MorningTheme.colors.textSecondary
                                )
                                StatusPill(
                                    text = "IG ${igUsed}m / ${limit}m",
                                    backgroundColor = when {
                                        MorningTheme.isPop -> com.morningos.app.ui.theme.PopCoralPink
                                        igOverLimit -> accent
                                        else -> MorningTheme.colors.surface
                                    },
                                    contentColor = when {
                                        MorningTheme.isPop -> OnAccentCharcoal
                                        igOverLimit -> OnAccentCharcoal
                                        else -> MorningTheme.colors.textSecondary
                                    }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            // Main row: tabular total + quiet delta on left, slim 6dp stacked accent bar + caption on right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = totalDisplay,
                                        style = MaterialTheme.typography.headlineMedium.tabular(),
                                        color = MorningTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    if (deltaPct != null && deltaPct != 0) {
                                        Text(
                                            text = if (deltaPct < 0) "↓ ${-deltaPct}%" else "↑ $deltaPct%",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = if (deltaPct < 0) accent else MorningTheme.colors.textSecondary,
                                            modifier = Modifier.padding(bottom = 3.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    // Slim 6dp horizontal stacked category bar using active Accent opacity steps (or Mint/Periwinkle/Coral in Pop)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (MorningTheme.isPop) 8.dp else 6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MorningTheme.colors.track)
                                    ) {
                                        if (catTotals.isNotEmpty() && todayTotalMs > 0L) {
                                            catTotals.forEachIndexed { idx, (cat, ms) ->
                                                val w = (ms.toFloat() / todayTotalMs.toFloat()).coerceAtLeast(0.02f)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(w)
                                                        .fillMaxSize()
                                                        .background(
                                                            if (MorningTheme.isPop) {
                                                                when (idx) {
                                                                    0 -> com.morningos.app.ui.theme.PopMint
                                                                    1 -> com.morningos.app.ui.theme.PopPeriwinkle
                                                                    2 -> com.morningos.app.ui.theme.PopCoralPink
                                                                    else -> com.morningos.app.ui.theme.PopButterYellow
                                                                }
                                                            } else {
                                                                when (idx) {
                                                                    0 -> accent
                                                                    1 -> accent.copy(alpha = 0.65f)
                                                                    2 -> accent.copy(alpha = 0.42f)
                                                                    else -> accent.copy(alpha = 0.25f)
                                                                }
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = captionText,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MorningTheme.colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                DashboardModule.MORNING_PROTOCOL.id -> {
                    item(key = "mod_morning") {
                        val doneCount = morningDoneCount
                        val skippedCount = morningSkippedCount
                        val totalCount = morningTotalCount
                        val allResolved = morningAllResolved
                        val allCompleted = morningAllCompleted

                        val collapsedLabel = when {
                            allCompleted -> "Morning complete · $doneCount/$totalCount"
                            allResolved -> "Morning closed · $doneCount done, $skippedCount skipped"
                            isAfterNoon && skippedCount > 0 -> "Morning · $doneCount/$totalCount · $skippedCount skipped"
                            isAfterNoon -> "Morning · $doneCount/$totalCount"
                            skippedCount > 0 -> "MORNING PROTOCOL · $doneCount/$totalCount · $skippedCount skipped"
                            else -> "MORNING PROTOCOL · $doneCount/$totalCount"
                        }

                        val badgeLeading: (@Composable () -> Unit)? = when {
                            allCompleted -> {
                                {
                                    val badgeShape = when {
                                        isCyber -> CutCornerShape(4.dp)
                                        else -> MaterialShapes.Cookie9Sided.toShape()
                                    }
                                    val badgeFill = if (isPop) com.morningos.app.ui.theme.PopMint else MorningTheme.colors.accent
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(badgeShape)
                                            .background(badgeFill),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Complete",
                                            tint = OnAccentCharcoal,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            allResolved -> {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MorningTheme.colors.surfaceHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.RemoveCircleOutline,
                                            contentDescription = "Closed",
                                            tint = MorningTheme.colors.textMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            else -> null
                        }

                        val morningRowsContent: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                                    state.morningSteps.forEachIndexed { idx, step ->
                                        val checked = state.morningCompletionsToday.contains(step.id)
                                        val skipped = !checked && state.morningSkippedToday.contains(step.id)
                                        var showSkipMenu by remember(step.id) { mutableStateOf(false) }

                                        val triggerMorning = {
                                            val willFinishAll = !checked && !skipped &&
                                                (morningResolvedCount + 1 >= morningTotalCount) && morningSkippedCount == 0
                                            when {
                                                checked -> MorningHaptics.uncheck(view)
                                                willFinishAll -> MorningHaptics.milestone(view)
                                                else -> MorningHaptics.taskComplete(view)
                                            }
                                            onToggleMorningStep(step.id)
                                        }
                                        if (idx > 0) {
                                            if (isCyber) CyberDottedDivider(Modifier.padding(vertical = 4.dp))
                                            else HairlineDivider(Modifier.padding(vertical = 4.dp))
                                        }
                                        Box {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .combinedClickable(
                                                        onClick = triggerMorning,
                                                        onLongClick = {
                                                            MorningHaptics.longPressSkip(view)
                                                            showSkipMenu = true
                                                        }
                                                    )
                                                    .padding(vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (skipped) {
                                                    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.RemoveCircleOutline,
                                                            contentDescription = "Skipped today",
                                                            tint = androidx.compose.ui.graphics.Color(0xFF7A7872),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                } else {
                                                    com.morningos.app.ui.components.ExpressiveCheckButton(
                                                        checked = checked,
                                                        visualSize = 20.dp,
                                                        touchSize = 32.dp,
                                                        accentColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopMint else MorningTheme.colors.accent,
                                                        interactive = true,
                                                        onToggle = triggerMorning
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                com.morningos.app.ui.components.AnimatedStrikeText(
                                                    text = step.title,
                                                    struck = checked,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    activeColor = if (skipped) MorningTheme.colors.textSecondary.copy(alpha = 0.65f) else MorningTheme.colors.textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (skipped) {
                                                    Text(
                                                        "Skipped",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MorningTheme.colors.textMuted
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showSkipMenu,
                                                onDismissRequest = { showSkipMenu = false }
                                            ) {
                                                if (skipped) {
                                                    DropdownMenuItem(
                                                        text = { Text("Undo skip") },
                                                        onClick = {
                                                            showSkipMenu = false
                                                            MorningHaptics.tick(view)
                                                            onUndoSkipMorningStep(step.id)
                                                        }
                                                    )
                                                } else if (!checked) {
                                                    DropdownMenuItem(
                                                        text = { Text("Skip today") },
                                                        onClick = {
                                                            showSkipMenu = false
                                                            MorningHaptics.tick(view)
                                                            onSkipMorningStep(step.id)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    // Quiet Edit action tucked strictly inside expanded view
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            text = "Edit routine",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isPop) com.morningos.app.ui.theme.PopSoftTangerine else MorningTheme.colors.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(onClick = onOpenMorning)
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                        }

                        Box(
                            modifier = Modifier
                                .animateItem(
                                    placementSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessVeryLow
                                    )
                                )
                                .graphicsLayer {
                                    scaleX = morningScale
                                    scaleY = morningScale
                                }
                        ) {
                        when {
                            isEditorialMode -> EditorialRaisedLidSection(
                                icon = Icons.Outlined.WbSunny,
                                title = collapsedLabel,
                                leadingBadge = badgeLeading,
                                showTray = morningExpanded,
                                onHeaderClick = {
                                    MorningHaptics.tick(view)
                                    morningExpanded = !morningExpanded
                                },
                                trailing = {
                                    Icon(
                                        imageVector = Icons.Outlined.ExpandLess,
                                        contentDescription = if (morningExpanded) "Collapse" else "Expand",
                                        tint = MorningTheme.colors.textSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer { rotationZ = morningChevronRotation }
                                    )
                                },
                                trayContent = morningRowsContent
                            )
                            isCyber -> CyberChassisSection(
                                moduleTag = "02",
                                title = if (allCompleted) "Morning Complete" else "Morning · $doneCount/$totalCount",
                                dotColor = if (allCompleted) MorningTheme.colors.olive else MorningTheme.colors.accent,
                                leadingBadge = badgeLeading,
                                showTray = morningExpanded,
                                onHeaderClick = {
                                    MorningHaptics.tick(view)
                                    morningExpanded = !morningExpanded
                                },
                                trailing = {
                                    Icon(
                                        imageVector = Icons.Outlined.ExpandLess,
                                        contentDescription = if (morningExpanded) "Collapse" else "Expand",
                                        tint = MorningTheme.colors.textSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer { rotationZ = morningChevronRotation }
                                    )
                                },
                                footerText = if (skippedCount > 0) "$doneCount done · $skippedCount skipped" else "$doneCount/$totalCount steps logged",
                                trayContent = morningRowsContent
                            )
                            else -> PopFolderSection(
                                tabColor = if (allCompleted) com.morningos.app.ui.theme.PopMint else com.morningos.app.ui.theme.PopSoftTangerine,
                                icon = Icons.Outlined.WbSunny,
                                title = if (allCompleted) "Morning Complete · $doneCount/$totalCount" else "Morning Protocol · $doneCount/$totalCount",
                                leadingBadge = badgeLeading,
                                showTray = morningExpanded,
                                onHeaderClick = {
                                    MorningHaptics.tick(view)
                                    morningExpanded = !morningExpanded
                                },
                                trailing = {
                                    Icon(
                                        imageVector = Icons.Outlined.ExpandLess,
                                        contentDescription = if (morningExpanded) "Collapse" else "Expand",
                                        tint = OnAccentCharcoal,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer { rotationZ = morningChevronRotation }
                                    )
                                },
                                trayContent = morningRowsContent
                            )
                        }
                        com.morningos.app.ui.components.CelebrationSparkBurst(
                            triggerToken = morningCelebrateToken,
                            modifier = Modifier.matchParentSize()
                        )
                        }
                    }
                }

                DashboardModule.HABITS.id -> {
                    if (allThreeEmpty) {
                        if (firstEmptySlotId == moduleId) {
                            item(key = "mod_all_empty") {
                                EditorialCard(containerColor = MorningTheme.colors.surface, contentPadding = 0.dp) {
                                    CompactInlineActionRow("THREE MOST IMPORTANT", "+ Pick priorities", onOpenTasks)
                                    HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                    CompactInlineActionRow("TODAY'S HABITS", "+ Add habit", onOpenHabits)
                                    HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                    CompactInlineActionRow("UPCOMING TASKS", "+ Add task", onOpenTasks)
                                }
                            }
                        }
                    } else {
                        item(key = "mod_habits") {
                            val habitsBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                                if (state.habits.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onOpenHabits)
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "No active habits yet",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MorningTheme.colors.textMuted
                                        )
                                        Text(
                                            "+ Add habit",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isPop) com.morningos.app.ui.theme.PopCoralPink else MorningTheme.colors.accent
                                        )
                                    }
                                } else {
                                    state.habits.take(5).forEachIndexed { idx, habit ->
                                        val comp = state.habitCompletions.firstOrNull { it.habitId == habit.id && it.epochDay == state.todayEpochDay }
                                        val done = comp?.status == HabitCompletionStatus.COMPLETED.name
                                        val st = state.habitStatsMap[habit.id]
                                        val milestones = setOf(7, 14, 21, 30, 60, 100)
                                        val nextStreak = (st?.currentStreak ?: 0) + (if (!done) 1 else 0)
                                        val hitsMilestone = !done && nextStreak in milestones
                                        var streakPulse by remember(habit.id) { mutableStateOf(0) }
                                        val badgeScale by androidx.compose.animation.core.animateFloatAsState(
                                            targetValue = if (streakPulse > 0) 1.0f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                                            label = "streakBadgeScale"
                                        )
                                        val triggerHabit = {
                                            when {
                                                done -> MorningHaptics.uncheck(view)
                                                hitsMilestone -> {
                                                    streakPulse++
                                                    MorningHaptics.milestone(view)
                                                }
                                                else -> MorningHaptics.topOrHabitComplete(view)
                                            }
                                            onToggleHabit(habit.id)
                                        }
                                        if (idx > 0) {
                                            if (isCyber) CyberDottedDivider(Modifier.padding(vertical = 4.dp))
                                            else HairlineDivider(Modifier.padding(vertical = 4.dp))
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = triggerHabit)
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            com.morningos.app.ui.components.ExpressiveCheckButton(
                                                checked = done,
                                                visualSize = 20.dp,
                                                touchSize = 32.dp,
                                                accentColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopCoralPink else MorningTheme.colors.accent,
                                                interactive = true,
                                                onToggle = triggerHabit
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            com.morningos.app.ui.components.AnimatedStrikeText(
                                                text = habit.name,
                                                struck = done,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (st != null && st.currentStreak > 0) {
                                                val isMilestone = st.currentStreak in milestones
                                                val pulseAnim = remember(habit.id) { androidx.compose.animation.core.Animatable(1f) }
                                                androidx.compose.runtime.LaunchedEffect(streakPulse) {
                                                    if (streakPulse > 0) {
                                                        pulseAnim.snapTo(1.22f)
                                                        pulseAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
                                                    }
                                                }
                                                StatusPill(
                                                    text = "${st.currentStreak}d",
                                                    backgroundColor = when {
                                                        isPop -> com.morningos.app.ui.theme.PopCoralPink
                                                        isMilestone -> MorningTheme.colors.accent
                                                        else -> MorningTheme.colors.accentSoft
                                                    },
                                                    contentColor = when {
                                                        isPop || isMilestone -> OnAccentCharcoal
                                                        else -> MorningTheme.colors.accent
                                                    },
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = pulseAnim.value * badgeScale
                                                        scaleY = pulseAnim.value * badgeScale
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessVeryLow
                                    )
                                )
                            ) {
                            when {
                                isEditorialMode -> EditorialRaisedLidSection(
                                    icon = Icons.Outlined.Loop,
                                    title = "Today's Habits",
                                    actionLabel = if (state.habits.isEmpty()) "+ Add" else "All",
                                    onAction = onOpenHabits,
                                    trayContent = habitsBody
                                )
                                state.habits.isEmpty() -> ThemedEmptySlotCard(
                                    label = "Today's Habits",
                                    actionLabel = "+ Add habit",
                                    popAccentColor = com.morningos.app.ui.theme.PopCoralPink,
                                    onClick = onOpenHabits
                                )
                                isCyber -> CyberChassisSection(
                                    moduleTag = "03",
                                    title = "Today's Habits",
                                    actionLabel = "All",
                                    onAction = onOpenHabits,
                                    footerText = "${state.habits.count { h -> state.habitCompletions.any { it.habitId == h.id && it.epochDay == state.todayEpochDay && it.status == HabitCompletionStatus.COMPLETED.name } }}/${state.habits.size} checked",
                                    trayContent = habitsBody
                                )
                                else -> PopFolderSection(
                                    tabColor = com.morningos.app.ui.theme.PopCoralPink,
                                    icon = Icons.Outlined.Loop,
                                    title = "Today's Habits",
                                    actionLabel = "All",
                                    onAction = onOpenHabits,
                                    trayContent = habitsBody
                                )
                            }
                            }
                        }
                    }
                }

                DashboardModule.UPCOMING_TASKS.id -> {
                    if (allThreeEmpty) {
                        if (firstEmptySlotId == moduleId) {
                            item(key = "mod_all_empty") {
                                EditorialCard(containerColor = MorningTheme.colors.surface, contentPadding = 0.dp) {
                                    CompactInlineActionRow("THREE MOST IMPORTANT", "+ Pick priorities", onOpenTasks)
                                    HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                    CompactInlineActionRow("TODAY'S HABITS", "+ Add habit", onOpenHabits)
                                    HairlineDivider(Modifier.padding(horizontal = 16.dp))
                                    CompactInlineActionRow("UPCOMING TASKS", "+ Add task", onOpenTasks)
                                }
                            }
                        }
                    } else {
                        item(key = "mod_upcoming") {
                            val upcomingBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                                if (upcomingTasks.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onOpenTasks)
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "All clear for today",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MorningTheme.colors.textMuted
                                        )
                                        Text(
                                            "+ Add task",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MorningTheme.colors.accent
                                        )
                                    }
                                } else {
                                    val showQuietSplit = pendingUpcoming.size >= 3 &&
                                        pendingUpcoming.any { it.priorityEnum() == TaskPriority.HIGH || it.priorityEnum() == TaskPriority.CRITICAL } &&
                                        pendingUpcoming.any { it.priorityEnum() == TaskPriority.LOW }
                                    var quietDividerShown = false
                                    var doneDividerShown = false
                                    upcomingTasks.forEachIndexed { idx, t ->
                                        val isInDoneSection = t.isCompleted && t.id !in settlingTaskIds
                                        val prio = t.priorityEnum()
                                        val carried = t.carriedDays(state.todayEpochDay)
                                        val isCrit = prio == TaskPriority.CRITICAL && !t.isCompleted
                                        val isHi = prio == TaskPriority.HIGH && !t.isCompleted
                                        val isLo = prio == TaskPriority.LOW && !t.isCompleted
                                        val accent = MorningTheme.colors.accent
                                        if (isInDoneSection && !doneDividerShown) {
                                            doneDividerShown = true
                                            if (idx > 0) {
                                                Text(
                                                    text = "DONE TODAY · ${completedTodayUpcoming.size}",
                                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                                    color = MorningTheme.colors.textMuted,
                                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                                )
                                            }
                                        } else if (showQuietSplit && !isInDoneSection && isLo && !quietDividerShown) {
                                            quietDividerShown = true
                                            val lowCount = pendingUpcoming.count { it.priorityEnum() == TaskPriority.LOW }
                                            Text(
                                                text = "QUIET / LOW PRIORITY · $lowCount",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MorningTheme.colors.textMuted,
                                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                            )
                                        } else if (idx > 0) {
                                            if (isCyber) CyberDottedDivider(Modifier.padding(vertical = 4.dp))
                                            else HairlineDivider(Modifier.padding(vertical = 4.dp))
                                        }
                                        val triggerUpcoming = {
                                            when {
                                                t.isCompleted -> MorningHaptics.uncheck(view)
                                                prio == TaskPriority.CRITICAL -> MorningHaptics.milestone(view)
                                                prio == TaskPriority.HIGH -> MorningHaptics.topOrHabitComplete(view)
                                                prio == TaskPriority.MEDIUM -> MorningHaptics.taskComplete(view)
                                                else -> MorningHaptics.tick(view)
                                            }
                                            if (!t.isCompleted) {
                                                if (t.id !in settlingTaskIds) settlingTaskIds.add(t.id)
                                                todayScope.launch {
                                                    delay(680L)
                                                    settlingTaskIds.remove(t.id)
                                                }
                                            } else {
                                                settlingTaskIds.remove(t.id)
                                            }
                                            onToggleTask(t)
                                        }
                                        val rowBg = when {
                                            isPop && isCrit -> com.morningos.app.ui.theme.PopCoralPink.copy(alpha = 0.14f)
                                            !isPop && !isCyber && isCrit -> accent.copy(alpha = 0.11f)
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(rowBg)
                                                .clickable(onClick = triggerUpcoming)
                                                .padding(horizontal = if (isCrit) 6.dp else 0.dp, vertical = 3.dp)
                                        ) {
                                            if (isCrit || isHi) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(if (isCrit) 3.dp else 2.dp)
                                                        .height(22.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(
                                                            when {
                                                                isPop && isCrit -> com.morningos.app.ui.theme.PopCoralPink
                                                                isPop && isHi -> com.morningos.app.ui.theme.PopSoftTangerine
                                                                isCrit -> accent
                                                                else -> accent.copy(alpha = 0.72f)
                                                            }
                                                        )
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            com.morningos.app.ui.components.ExpressiveCheckButton(
                                                checked = t.isCompleted,
                                                visualSize = if (isCrit || isHi) 21.dp else 19.dp,
                                                touchSize = 32.dp,
                                                accentColor = when {
                                                    isPop && isCrit -> com.morningos.app.ui.theme.PopCoralPink
                                                    isPop && isHi -> com.morningos.app.ui.theme.PopSoftTangerine
                                                    isPop -> com.morningos.app.ui.theme.PopMint
                                                    isLo -> MorningTheme.colors.textMuted
                                                    else -> accent
                                                },
                                                interactive = true,
                                                onToggle = triggerUpcoming
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                com.morningos.app.ui.components.AnimatedStrikeText(
                                                    text = t.title,
                                                    struck = t.isCompleted,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        lineHeight = MaterialTheme.typography.bodyLarge.fontSize * 1.3f,
                                                        fontWeight = when {
                                                            isCrit -> FontWeight.SemiBold
                                                            isHi -> FontWeight.Medium
                                                            else -> FontWeight.Normal
                                                        }
                                                    ),
                                                    activeColor = if (isLo) MorningTheme.colors.textPrimary.copy(alpha = 0.70f) else MorningTheme.colors.textPrimary
                                                )
                                                if ((isCrit || isHi) && carried >= 1L) {
                                                    Text(
                                                        text = "Carried ${carried}d",
                                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                                        color = if (isPop) com.morningos.app.ui.theme.PopCoralPink else accent.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }
                                            if (!t.isCompleted && !isLo && (prio != TaskPriority.MEDIUM || isCyber)) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(modifier = Modifier.padding(top = 5.dp)) {
                                                    com.morningos.app.ui.components.PriorityBadge(priority = prio)
                                                }
                                            }
                                            if (!t.isCompleted && t.dueEpochDay != state.todayEpochDay && carried == 0L) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    LocalDate.ofEpochDay(t.dueEpochDay).format(DateTimeFormatter.ofPattern("d MMM")),
                                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                                    color = MorningTheme.colors.textSecondary,
                                                    modifier = Modifier.padding(top = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessVeryLow
                                    )
                                )
                            ) {
                            when {
                                isEditorialMode -> EditorialRaisedLidSection(
                                    icon = Icons.Outlined.Checklist,
                                    title = "Upcoming Tasks",
                                    actionLabel = if (upcomingTasks.isEmpty()) "+ Add" else "See all",
                                    onAction = onOpenTasks,
                                    trayContent = upcomingBody
                                )
                                upcomingTasks.isEmpty() -> ThemedEmptySlotCard(
                                    label = "Upcoming Tasks",
                                    actionLabel = "+ Add task",
                                    popAccentColor = com.morningos.app.ui.theme.PopMint,
                                    onClick = onOpenTasks
                                )
                                isCyber -> CyberChassisSection(
                                    moduleTag = "04",
                                    title = "Upcoming Tasks",
                                    actionLabel = "See all",
                                    onAction = onOpenTasks,
                                    footerText = "${pendingUpcoming.size} open · ${completedTodayUpcoming.size} done today",
                                    trayContent = upcomingBody
                                )
                                else -> PopFolderSection(
                                    tabColor = com.morningos.app.ui.theme.PopMint,
                                    icon = Icons.Outlined.Checklist,
                                    title = "Upcoming Tasks",
                                    actionLabel = "See all",
                                    onAction = onOpenTasks,
                                    trayContent = upcomingBody
                                )
                            }
                            }
                        }
                    }
                }

                DashboardModule.MOOD.id -> {
                    item(key = "mod_mood") {
                        val curMood = state.todayMood?.moodLevel
                        val moodBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MoodLevel.entries.forEach { m ->
                                    val selected = curMood == m.value
                                    val selectedBg = if (isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(if (isCyber) CutCornerShape(4.dp) else RoundedCornerShape(10.dp))
                                            .background(if (selected) selectedBg else MorningTheme.colors.surface)
                                            .then(
                                                if (isPop && selected) Modifier.border(1.25.dp, OnAccentCharcoal, RoundedCornerShape(10.dp))
                                                else Modifier
                                            )
                                            .clickable {
                                                MorningHaptics.tick(view)
                                                onQuickMood(m.value)
                                            }
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = m.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier.animateItem(
                                placementSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessVeryLow
                                )
                            )
                        ) {
                        when {
                            isEditorialMode -> EditorialRaisedLidSection(
                                icon = Icons.Outlined.Mood,
                                title = "Daily Mood",
                                trayContent = moodBody
                            )
                            isCyber -> CyberChassisSection(
                                moduleTag = "05",
                                title = "Daily Mood",
                                footerText = curMood?.let { v -> MoodLevel.entries.firstOrNull { it.value == v }?.let { "LOGGED: ${it.label.uppercase()}" } } ?: "AWAITING CHECK-IN",
                                trayContent = moodBody
                            )
                            else -> PopFolderSection(
                                tabColor = com.morningos.app.ui.theme.PopButterYellow,
                                icon = Icons.Outlined.Mood,
                                title = "Daily Mood",
                                trayContent = moodBody
                            )
                        }
                        }
                    }
                }
            }
        }

        // Quiet bottom layout customisation trigger (replaces redundant top-right icon)
        item(key = "mod_customize") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = { showCustomize = true }) {
                    Text(
                        "Customise layout",
                        style = MaterialTheme.typography.labelMedium,
                        color = MorningTheme.colors.textMuted
                    )
                }
            }
        }
        }
        com.morningos.app.ui.components.ProgressiveTopScrim(
            scrolled = isScrolled,
            canvasColor = MorningTheme.colors.background,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .height(20.dp)
        )
    }

    if (showCustomize) {
        DashboardCustomizeDialog(
            currentOrderedIds = orderedModuleIds,
            currentVisibleIds = visible,
            onDismiss = { showCustomize = false },
            onSave = onSaveDashboardLayout
        )
    }

    if (showConsistencySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showConsistencySheet = false },
            sheetState = sheetState,
            containerColor = MorningTheme.colors.elevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("CONSISTENCY INDEX", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                Text(
                    consistency.score?.let { "$it% aligned today" } ?: "Not enough intentions recorded yet",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MorningTheme.colors.textPrimary
                )
                Text(
                    "Measures the share of today's recorded intentions — tasks, scheduled habits (rest days count as honoured), and morning routine — actually completed. Empty days are never scored as failure.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MorningTheme.colors.textSecondary
                )
                if (consistency.fulfilled.isNotEmpty()) {
                    Text("FULFILLED (${consistency.fulfilledCount}/${consistency.totalIntentions})", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.olive)
                    consistency.fulfilled.take(6).forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textPrimary)
                    }
                }
                if (consistency.pendingOrMissed.isNotEmpty()) {
                    Text("REMAINING", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.danger)
                    consistency.pendingOrMissed.take(6).forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                    }
                }
                HairlineDivider()
                Text(consistency.tip, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MorningTheme.colors.textPrimary)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CompactAddStrip(
    label: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val isEditorial = !MorningTheme.isPop && !MorningTheme.isCyber
    if (isEditorial) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ExpressiveDivider(Modifier.padding(top = 4.dp, bottom = 14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MorningTheme.colors.textSecondary
                )
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MorningTheme.colors.accent
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MorningTheme.colors.surface.copy(alpha = 0.7f))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MorningTheme.colors.textMuted
            )
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MorningTheme.colors.accent
            )
        }
    }
}

@Composable
private fun CompactInlineActionRow(
    label: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MorningTheme.colors.textMuted
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MorningTheme.colors.accent
        )
    }
}

/**
 * Enforces the 2-hero-card rule in Editorial mode: lower Today sections render open,
 * borderless rows on the canvas beneath a sleek architectural EditorialSectionCapHeader,
 * while Pop and Cyber keep their card containers.
 */
@Composable
private fun TodaySectionSurface(
    isEditorial: Boolean,
    popLipTint: androidx.compose.ui.graphics.Color? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    if (isEditorial) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            content = content
        )
    } else {
        EditorialCard(
            contentPadding = 14.dp,
            popLipTint = popLipTint,
            content = content
        )
    }
}

/**
 * Connected "Raised Lid + Inset Tray" section card for Editorial mode:
 * - Top header bar ("lid"): full width, thin border, subtle 2.5dp soft drop lip, gently overhanging.
 * - Body area ("tray"): directly underneath with zero vertical gap, inset 7.dp on left/right,
 *   thin matching hairline border on left, bottom rounded corners, and right (no top seam).
 */
@Composable
private fun EditorialRaisedLidSection(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onHeaderClick: (() -> Unit)? = null,
    leadingBadge: (@Composable () -> Unit)? = null,
    showTray: Boolean = true,
    trayContent: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val isDark = MorningTheme.colors.isDark
    val isAmoled = MorningTheme.colors.isAmoled
    val lidShape = RoundedCornerShape(11.dp)
    val lidBg = when {
        isAmoled -> androidx.compose.ui.graphics.Color(0xFF18171C)
        isDark -> MorningTheme.colors.surfaceHigh
        else -> androidx.compose.ui.graphics.Color(0xFFFFFFFF)
    }
    val lidBorder = if (isDark) {
        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.13f)
    } else {
        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.10f)
    }
    val lidShadow = if (isDark) {
        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)
    } else {
        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f)
    }
    val lidLip = if (isDark) {
        androidx.compose.ui.graphics.Color(0xFF0A0A0D)
    } else {
        androidx.compose.ui.graphics.Color(0xFFDCD7CE)
    }

    val trayBg = when {
        isAmoled -> androidx.compose.ui.graphics.Color(0xFF0D0D11)
        isDark -> MorningTheme.colors.surface.copy(alpha = 0.45f)
        else -> androidx.compose.ui.graphics.Color(0xFFFFFFFF).copy(alpha = 0.72f)
    }
    val trayBorder = if (isDark) {
        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f)
    } else {
        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .animateContentSize()
    ) {
        // Raised overhanging lid (zIndex 1f so it casts cleanly over the tray seam)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .heightIn(min = 38.dp)
                .drawBehind {
                    val cornerPx = 11.dp.toPx()
                    val lipY = 2.5.dp.toPx()
                    drawRoundRect(
                        color = lidShadow,
                        topLeft = androidx.compose.ui.geometry.Offset(0f, lipY + 1.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        color = lidLip,
                        topLeft = androidx.compose.ui.geometry.Offset(0f, lipY),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                    )
                }
                .clip(lidShape)
                .background(lidBg)
                .border(0.85.dp, lidBorder, lidShape)
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MorningTheme.colors.accent)
                )
                if (leadingBadge != null) {
                    leadingBadge()
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MorningTheme.colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium.tabular().copy(
                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.08f, androidx.compose.ui.unit.TextUnitType.Em)
                    ),
                    color = MorningTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                trailing != null -> trailing()
                actionLabel != null && onAction != null -> {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MorningTheme.colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onAction)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Inset connected tray — zero vertical gap, overhanging lid on both left & right,
        // left/bottom/right thin hairline border with soft rounded bottom corners (no top seam).
        AnimatedVisibility(
            visible = showTray,
            enter = expandVertically(
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 460,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                ),
                expandFrom = Alignment.Top
            ) + androidx.compose.animation.fadeIn(
                androidx.compose.animation.core.tween(durationMillis = 320, delayMillis = 80)
            ),
            exit = shrinkVertically(
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 520,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                ),
                shrinkTowards = Alignment.Top
            ) + androidx.compose.animation.fadeOut(
                androidx.compose.animation.core.tween(durationMillis = 260)
            )
        ) {
            val trayShape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp)
                    .clip(trayShape)
                    .background(trayBg)
                    .drawBehind {
                        val r = 12.dp.toPx()
                        val stroke = 0.75.dp.toPx()
                        val half = stroke / 2f
                        val w = size.width
                        val h = size.height
                        val p = androidx.compose.ui.graphics.Path().apply {
                            moveTo(half, 0f)
                            lineTo(half, h - r)
                            quadraticTo(half, h - half, r, h - half)
                            lineTo(w - r, h - half)
                            quadraticTo(w - half, h - half, w - half, h - r)
                            lineTo(w - half, 0f)
                        }
                        drawPath(
                            path = p,
                            color = trayBorder,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                content = trayContent
            )
        }
    }
}

/**
 * Architectural capsule header strip kept for compatibility if needed elsewhere.
 */
@Composable
private fun EditorialSectionCapHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onHeaderClick: (() -> Unit)? = null,
    leadingBadge: (@Composable () -> Unit)? = null
) {
    EditorialRaisedLidSection(
        icon = icon,
        title = title,
        actionLabel = actionLabel,
        onAction = onAction,
        trailing = trailing,
        onHeaderClick = onHeaderClick,
        leadingBadge = leadingBadge,
        showTray = false,
        trayContent = {}
    )
}

