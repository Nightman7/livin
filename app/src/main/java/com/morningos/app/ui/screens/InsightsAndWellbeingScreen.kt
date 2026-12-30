@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.morningos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.morningos.app.data.local.AppCategory
import com.morningos.app.data.local.BlockedAppEntity
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.data.local.TimelineCategory
import com.morningos.app.data.prefs.AppIconStyle
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.ScreenTimeUiState
import com.morningos.app.ui.components.AggregatedAppRow
import com.morningos.app.ui.components.AnimatedProgressBar
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.DualComparisonBarChart
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.EntranceFadeSlide
import com.morningos.app.ui.components.ExpressiveMilestoneBadge
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MoodTrendChart
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorningIcons
import com.morningos.app.ui.components.PerAppDetailBottomSheet
import com.morningos.app.ui.components.ProgressRing
import com.morningos.app.ui.components.RealAppIcon
import com.morningos.app.ui.components.ScreenTimeAnalyticsCard
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.components.cyberDotMatrix
import com.morningos.app.ui.components.wellbeingCategoryColor
import com.morningos.app.ui.modals.ScrollTaxDialog
import com.morningos.app.ui.theme.EditorialSerif
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.morningSwitchColors
import com.morningos.app.ui.theme.tabular
import com.morningos.app.wellbeing.UsageStatsHelper

@Composable
fun InsightsAndWellbeingScreen(
    state: MorningOSUiState,
    screenTimeState: ScreenTimeUiState = ScreenTimeUiState(),
    initialSubTab: Int = 0,
    onOpenCoach: () -> Unit,
    onDiscussBriefWithCoach: (String) -> Unit = { onOpenCoach() },
    onRefreshUsage: () -> Unit,
    onLogScrollTax: (String, ScrollTaxReason, String, Int) -> Unit,
    onUpsertBlockedRule: (BlockedAppEntity) -> Unit,
    onDeleteBlockedRule: (BlockedAppEntity) -> Unit,
    onSetAppCategoryOverride: (String, AppCategory) -> Unit = { _, _ -> },
    onClearAppCategoryOverride: (String) -> Unit = {},
    onToggleRequireFirstWin: (Boolean) -> Unit = {},
    onToggleBlockReelsOnly: (Boolean) -> Unit,
    onToggleAllowOneReelNoScroll: (Boolean) -> Unit = {},
    onToggleBlockFullOnLimit: (Boolean) -> Unit,
    onToggleUpiSafeGuard: (Boolean) -> Unit = {},
    onToggleShowSystemApps: (Boolean) -> Unit,
    onChangeAppIconStyle: (AppIconStyle) -> Unit = {},
    onUpdateDailySocialLimit: (Int) -> Unit,
    onAddTimelineEntry: (TimelineCategory, String, Int) -> Unit,
    onCreatePriorityTask: (String) -> Unit
) {
    val view = LocalView.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showScrollTax by remember { mutableStateOf(false) }
    var showTimelineDialog by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showSundayReset by remember { mutableStateOf(false) }
    var showGuardDisclosure by remember { mutableStateOf(false) }
    var detailApp by remember { mutableStateOf<AggregatedAppRow?>(null) }
    val context = LocalContext.current

    val weekResetKey = remember(state.todayEpochDay) {
        val cal = java.util.Calendar.getInstance()
        "reset_${cal.get(java.util.Calendar.YEAR)}_${cal.get(java.util.Calendar.WEEK_OF_YEAR)}"
    }
    val resetPrefs = remember(context) { context.getSharedPreferences("morningos_weekly_reset", android.content.Context.MODE_PRIVATE) }
    var isSundayResetDoneThisWeek by remember(weekResetKey) { mutableStateOf(resetPrefs.getBoolean(weekResetKey, false)) }

    val isCyber = MorningTheme.isCyber
    var activeTabScrolled by remember(subTab) { mutableStateOf(false) }
    val scrimAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (activeTabScrolled) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "insightsTopScrimAlpha"
    )
    val canvasBg = MorningTheme.colors.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .cyberDotMatrix(enabled = isCyber, isDark = MorningTheme.colors.isDark)
    ) {
        // Bulletproof fixed header: mathematically cannot overlap DAILY AVERAGE or WEEKLY INTELLIGENCE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(canvasBg.copy(alpha = scrimAlpha))
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Insights",
                    style = if (isCyber) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineLarge.copy(fontFamily = MorningTheme.displayFont),
                    color = MorningTheme.colors.textPrimary
                )
                OutlinedButton(
                    onClick = onOpenCoach,
                    shape = MorningTheme.shapes.input,
                    modifier = Modifier.heightIn(min = 38.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        MorningIcons.Sparkle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Coach", color = MorningTheme.colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(8.dp))
            ConnectedSegmentedControl(
                options = listOf("Weekly", "Wellbeing", "Timeline"),
                selectedIndex = subTab,
                activeColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent,
                activeContentColor = OnAccentCharcoal,
                onSelect = {
                    MorningHaptics.tick(view)
                    subTab = it
                }
            )
        }

        // Content container fills remaining height below header
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (subTab) {
                0 -> WeeklyIntelligenceTab(
                    state = state,
                    isResetDoneThisWeek = isSundayResetDoneThisWeek,
                    onDiscussBriefWithCoach = onDiscussBriefWithCoach,
                    onOpenSundayReset = { showSundayReset = true },
                    topPadding = 4.dp,
                    onScrolledChanged = { activeTabScrolled = it }
                )
                1 -> DigitalWellbeingTab(
                    state = state,
                    screenTimeState = screenTimeState,
                    onRefreshUsage = onRefreshUsage,
                    onOpenScrollTax = { showScrollTax = true },
                    onAddRule = { showAddRuleDialog = true },
                    onUpsertRule = onUpsertBlockedRule,
                    onOpenAppDetail = { detailApp = it },
                    onToggleRequireFirstWin = onToggleRequireFirstWin,
                    onToggleReelsOnly = onToggleBlockReelsOnly,
                    onToggleAllowOneReel = onToggleAllowOneReelNoScroll,
                    onToggleFullOnLimit = onToggleBlockFullOnLimit,
                    onToggleUpiSafeGuard = onToggleUpiSafeGuard,
                    onToggleShowSystemApps = onToggleShowSystemApps,
                    onChangeAppIconStyle = onChangeAppIconStyle,
                    onUpdateSocialLimit = onUpdateDailySocialLimit,
                    onRequestEnableGuard = { showGuardDisclosure = true },
                    topPadding = 4.dp,
                    onScrolledChanged = { activeTabScrolled = it }
                )
                else -> LifeTimelineTab(
                    state = state,
                    onAddManual = { showTimelineDialog = true },
                    onQuickLog = onAddTimelineEntry,
                    topPadding = 4.dp,
                    onScrolledChanged = { activeTabScrolled = it }
                )
            }

            // Thin 18dp non-clickable fade scrim strictly 0f at rest, fades in only after scrolling
            if (scrimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0.0f to canvasBg.copy(alpha = scrimAlpha),
                                1.0f to Color.Transparent
                            )
                        )
                )
            }
        }
    }

    detailApp?.let { selected ->
        val overrideCat = screenTimeState.categoryOverrides[selected.packageName]
        val liveApp = selected.copy(
            category = overrideCat ?: selected.category,
            isOverridden = overrideCat != null
        )
        PerAppDetailBottomSheet(
            app = liveApp,
            appHistorySnapshots = screenTimeState.appSnapshots,
            todayEpochDay = state.todayEpochDay,
            existingRule = state.blockedApps.firstOrNull { it.packageName == selected.packageName },
            appIconStyle = state.preferences.appIconStyle,
            onDismiss = { detailApp = null },
            onSelectCategory = { cat -> onSetAppCategoryOverride(selected.packageName, cat) },
            onResetCategory = { onClearAppCategoryOverride(selected.packageName) },
            onSaveLimit = onUpsertBlockedRule,
            onDeleteLimit = onDeleteBlockedRule
        )
    }

    if (showScrollTax) {
        val over = (state.instagramMinutesToday - state.preferences.dailySocialLimitMinutes).coerceAtLeast(0)
        ScrollTaxDialog(
            appName = "Instagram",
            minutesOver = over,
            onDismiss = { showScrollTax = false },
            onSubmit = { reason, note -> onLogScrollTax("Instagram", reason, note, over) }
        )
    }

    if (showTimelineDialog) {
        AddTimelineDialog(
            onDismiss = { showTimelineDialog = false },
            onSave = { cat, title, mins ->
                onAddTimelineEntry(cat, title, mins)
                showTimelineDialog = false
            }
        )
    }

    if (showAddRuleDialog) {
        AddBlockedAppDialog(
            onDismiss = { showAddRuleDialog = false },
            onSave = { appName, pkg, limit ->
                onUpsertBlockedRule(
                    BlockedAppEntity(
                        packageName = pkg,
                        appName = appName,
                        dailyLimitMinutes = limit,
                        blockDuringFocus = true,
                        blockBeforeFirstWin = true,
                        isEnabled = true
                    )
                )
                showAddRuleDialog = false
            }
        )
    }

    if (showSundayReset) {
        SundayResetDialog(
            suggested = state.weeklyReport?.suggestedNextWeekPriorities.orEmpty(),
            onDismiss = { showSundayReset = false },
            onCommitPriorities = { list ->
                list.forEach { if (it.isNotBlank()) onCreatePriorityTask(it.trim()) }
                resetPrefs.edit().putBoolean(weekResetKey, true).apply()
                isSundayResetDoneThisWeek = true
                showSundayReset = false
            }
        )
    }

    if (showGuardDisclosure) {
        AlertDialog(
            onDismissRequest = { showGuardDisclosure = false },
            title = { Text("Enable App & Reels Guard") },
            text = {
                Text(
                    "To actively block Instagram when your limit is reached — or block ONLY the Reels tab while keeping DMs and feed open — Android requires enabling Livin's Accessibility Guard.\n\n" +
                        "Privacy promise: this service only checks which monitored app or Reels tab is active. It never reads messages, passwords, captions, or personal content, and never sends data off your phone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGuardDisclosure = false
                    runCatching { context.startActivity(UsageStatsHelper.accessibilitySettingsIntent()) }
                }) { Text("Open Accessibility Settings", color = MorningTheme.colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showGuardDisclosure = false }) { Text("Not now") }
            }
        )
    }
}

@Composable
private fun WeeklyIntelligenceTab(
    state: MorningOSUiState,
    isResetDoneThisWeek: Boolean = false,
    onDiscussBriefWithCoach: (String) -> Unit,
    onOpenSundayReset: () -> Unit,
    topPadding: androidx.compose.ui.unit.Dp = 4.dp,
    onScrolledChanged: (Boolean) -> Unit = {}
) {
    val view = LocalView.current
    val report = state.weeklyReport ?: return
    var selectedChartIdx by remember { mutableIntStateOf(-1) }
    val scoreColor = when {
        report.disciplineScore >= 75 -> MorningTheme.colors.olive
        report.disciplineScore >= 45 -> MorningTheme.colors.accent
        else -> MorningTheme.colors.amber
    }

    val weeklyLimitMins = (state.preferences.dailySocialLimitMinutes * 7).coerceAtLeast(1)
    val igRatio = report.instagramTotalMinutes.toFloat() / weeklyLimitMins
    val igColor = proportionalLimitColor(igRatio)

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    val isScrolled by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 6 } }
    androidx.compose.runtime.LaunchedEffect(isScrolled) { onScrolledChanged(isScrolled) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Discipline Score Card
        item {
            EntranceFadeSlide {
                EditorialCard(isHero = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (report.hasAnyData && report.disciplineScore >= 75) {
                            ExpressiveMilestoneBadge(
                                label = "${report.disciplineScore}",
                                size = 96.dp
                            )
                        } else {
                            ProgressRing(
                                progress = report.disciplineScore / 100f,
                                size = 96.dp,
                                strokeWidth = 10.dp,
                                progressColor = scoreColor
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${report.disciplineScore}",
                                        style = MaterialTheme.typography.headlineMedium.tabular(),
                                        color = MorningTheme.colors.textPrimary
                                    )
                                    Text("SCORE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("WEEKLY INTELLIGENCE", style = MaterialTheme.typography.labelMedium, color = scoreColor)
                            Text(
                                when {
                                    !report.hasAnyData -> "Start logging to unlock your score"
                                    report.disciplineScore >= 75 -> "Strong, deliberate week"
                                    report.disciplineScore >= 45 -> "Steady momentum building"
                                    else -> "Room to tighten distractions"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MorningTheme.colors.textPrimary
                            )
                            Text(
                                "Computed strictly from your tasks, focus, habits, morning routine, and Instagram usage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Unified 2x2 KPI Card in Editorial/Cyber; 4 colour-blocked neo-brutalist KPI tiles in Pop
        item {
            if (MorningTheme.isPop) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PopKpiTile(
                            title = "DEEP FOCUS",
                            value = AnalyticsEngine.formatMinutes(report.focusTotalMinutes),
                            detail = "avg ${report.averageFocusSessionMinutes}m / sess",
                            containerColor = com.morningos.app.ui.theme.PopButterYellow,
                            modifier = Modifier.weight(1f)
                        )
                        PopKpiTile(
                            title = "INSTAGRAM 7D",
                            value = AnalyticsEngine.formatMinutes(report.instagramTotalMinutes),
                            detail = "limit ${AnalyticsEngine.formatMinutes(weeklyLimitMins)}",
                            containerColor = com.morningos.app.ui.theme.PopCoralPink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PopKpiTile(
                            title = "TASKS DONE",
                            value = "${report.tasksCompleted}",
                            detail = "${report.tasksPostponed} carried fwd",
                            containerColor = com.morningos.app.ui.theme.PopMint,
                            modifier = Modifier.weight(1f)
                        )
                        PopKpiTile(
                            title = "HABITS & AM",
                            value = "${report.habitConsistencyPct}%",
                            detail = "Morning ${report.morningConsistencyPct}%",
                            containerColor = com.morningos.app.ui.theme.PopPeriwinkle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                EditorialCard(isHero = MorningTheme.isCyber, contentPadding = 0.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            KpiCell(
                                title = "Deep Focus",
                                value = AnalyticsEngine.formatMinutes(report.focusTotalMinutes),
                                detail = "avg ${report.averageFocusSessionMinutes}m / session",
                                progress = (report.focusTotalMinutes / 420f).coerceIn(0f, 1f),
                                accent = MorningTheme.colors.accent,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MorningTheme.colors.divider)
                            )
                            KpiCell(
                                title = "Instagram 7d",
                                value = AnalyticsEngine.formatMinutes(report.instagramTotalMinutes),
                                detail = "limit ${AnalyticsEngine.formatMinutes(weeklyLimitMins)}",
                                progress = igRatio.coerceIn(0f, 1f),
                                accent = igColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            KpiCell(
                                title = "Tasks Done",
                                value = "${report.tasksCompleted}",
                                detail = "${report.tasksPostponed} carried forward",
                                progress = (report.tasksCompleted / 10f).coerceIn(0f, 1f),
                                accent = MorningTheme.colors.olive,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MorningTheme.colors.divider)
                            )
                            KpiCell(
                                title = "Habits & AM",
                                value = "${report.habitConsistencyPct}%",
                                detail = "Morning ${report.morningConsistencyPct}%",
                                progress = report.habitConsistencyPct / 100f,
                                accent = MorningTheme.colors.olive,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Interactive Focus vs Instagram Dual Bar Chart with Y-Axis Scale, 2dp zero markers & Tap-to-Inspect
        item {
            EditorialCard(isHero = MorningTheme.isCyber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FOCUS VS INSTAGRAM", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LegendDot("Focus", MorningTheme.colors.accent)
                        LegendDot("IG", MorningTheme.colors.danger)
                    }
                }
                Spacer(Modifier.height(14.dp))
                DualComparisonBarChart(
                    primaryValues = report.dailyFocusMinutes.map { it.toFloat() },
                    secondaryValues = report.dailyInstagramMinutes.map { it.toFloat() },
                    labels = report.dailyLabels,
                    primaryColor = MorningTheme.colors.accent,
                    secondaryColor = MorningTheme.colors.danger,
                    selectedIndex = selectedChartIdx,
                    onSelectIndex = { idx ->
                        MorningHaptics.tick(view)
                        selectedChartIdx = idx
                    }
                )
                Spacer(Modifier.height(8.dp))
                if (selectedChartIdx in report.dailyLabels.indices) {
                    val fMin = report.dailyFocusMinutes.getOrElse(selectedChartIdx) { 0 }
                    val iMin = report.dailyInstagramMinutes.getOrElse(selectedChartIdx) { 0 }
                    Surface(shape = RoundedCornerShape(10.dp), color = MorningTheme.colors.surface) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(report.dailyLabels[selectedChartIdx], style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Focus ${AnalyticsEngine.formatMinutes(fMin)}  ·  Instagram ${AnalyticsEngine.formatMinutes(iMin)}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                    }
                } else {
                    Text(
                        "Tap any day to inspect exact minutes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textMuted
                    )
                }
            }
        }

        if (report.dailyMoodValues.any { it > 0f }) {
            item {
                val checkInDays = report.dailyMoodValues.count { it > 0f }
                EditorialCard(popLipTint = com.morningos.app.ui.theme.PopPeriwinkle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MOOD RHYTHM", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                        Text(
                            if (checkInDays == 1) "1 check-in · avg ${"%.1f".format(report.averageMood)}/5"
                            else "avg ${"%.1f".format(report.averageMood)}/5",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopPeriwinkle else MorningTheme.colors.accent
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    MoodTrendChart(points = report.dailyMoodValues, labels = report.dailyLabels, lineColor = MorningTheme.colors.accent)
                }
            }
        }

        // UNIFIED WEEKLY BRIEF — single calm editorial card with dynamic mode, narrative & live priorities
        item {
            val isPopStyle = MorningTheme.isPop
            val isEditorialStyle = !isPopStyle && !MorningTheme.isCyber
            val wellAccent = when {
                isPopStyle -> com.morningos.app.ui.theme.PopMint
                isEditorialStyle -> MorningTheme.colors.accent
                else -> MorningTheme.colors.olive
            }
            val improveAccent = when {
                isPopStyle -> com.morningos.app.ui.theme.PopSoftTangerine
                isEditorialStyle -> MorningTheme.colors.accent.copy(alpha = 0.85f)
                else -> MorningTheme.colors.accent
            }
            val frictionAccent = when {
                isPopStyle -> com.morningos.app.ui.theme.PopCoralPink
                isEditorialStyle -> MorningTheme.colors.accent.copy(alpha = 0.72f)
                else -> MorningTheme.colors.danger
            }
            val prioAccent = when {
                isPopStyle -> com.morningos.app.ui.theme.PopPeriwinkle
                else -> MorningTheme.colors.textPrimary
            }

            EditorialCard(
                contentPadding = 18.dp,
                popLipTint = com.morningos.app.ui.theme.PopButterYellow
            ) {
                Text(
                    report.briefEyebrow,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (isPopStyle) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Weekly Brief",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MorningTheme.displayFont),
                        color = MorningTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    val resetBg = when {
                        isResetDoneThisWeek -> MorningTheme.colors.surface
                        isPopStyle -> com.morningos.app.ui.theme.PopButterYellow
                        else -> MorningTheme.colors.accent
                    }
                    val resetFg = when {
                        isResetDoneThisWeek -> MorningTheme.colors.textSecondary
                        else -> OnAccentCharcoal
                    }
                    val resetBorder = if (isPopStyle) {
                        androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF141311))
                    } else if (isResetDoneThisWeek) {
                        androidx.compose.foundation.BorderStroke(1.dp, MorningTheme.colors.border)
                    } else null
                    Surface(
                        onClick = {
                            MorningHaptics.tick(view)
                            onOpenSundayReset()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = resetBg,
                        border = resetBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isResetDoneThisWeek) Icons.Outlined.Check else MorningIcons.Sparkle,
                                contentDescription = null,
                                tint = resetFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isResetDoneThisWeek) "Reset done" else "Start Reset",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = resetFg
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    report.briefNarrative.ifBlank {
                        "Log a 25m focus session today to unlock your peak-window readout."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary
                )
                if (report.showPeakChips) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = "Peak: ${report.mostProductivePeriod.substringBefore(" (")}",
                            backgroundColor = MorningTheme.colors.surface,
                            contentColor = MorningTheme.colors.textSecondary
                        )
                        StatusPill(
                            text = "Best: ${report.mostProductiveDay.substringBefore(" (")}",
                            backgroundColor = MorningTheme.colors.surface,
                            contentColor = MorningTheme.colors.textSecondary
                        )
                    }
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))
                BriefSection("What went well", report.whatWentWell, wellAccent)

                HairlineDivider(Modifier.padding(vertical = 14.dp))
                BriefSection("What needs improvement", report.whatNeedsImprovement, improveAccent)

                HairlineDivider(Modifier.padding(vertical = 14.dp))
                Text("FRICTION & DISTRACTION", style = MaterialTheme.typography.labelMedium, color = frictionAccent)
                Spacer(Modifier.height(6.dp))
                Text(report.biggestDistraction, style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textPrimary)
                if (report.slippingHabits.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Slipping habits: ${report.slippingHabits.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = frictionAccent
                    )
                }

                HairlineDivider(Modifier.padding(vertical = 14.dp))
                Text(report.prioritiesHeader, style = MaterialTheme.typography.labelMedium, color = prioAccent)
                Spacer(Modifier.height(8.dp))
                report.priorityItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "0${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = prioAccent,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.isCompleted) MorningTheme.colors.textMuted else MorningTheme.colors.textPrimary,
                            textDecoration = if (item.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = item.statusLabel,
                            backgroundColor = when {
                                item.isCompleted && isPopStyle -> com.morningos.app.ui.theme.PopMint
                                item.isCompleted -> MorningTheme.colors.accentSoft
                                else -> MorningTheme.colors.surface
                            },
                            contentColor = when {
                                item.isCompleted && isPopStyle -> OnAccentCharcoal
                                item.isCompleted -> MorningTheme.colors.accent
                                else -> MorningTheme.colors.textSecondary
                            }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        MorningHaptics.tick(view)
                        val sessionCount = state.focusSessions.count {
                            it.epochDay in report.startEpochDay..report.endEpochDay && it.wasCompleted
                        }
                        val topTrigger = report.scrollTaxReasonCounts.maxByOrNull { it.value }?.key?.label ?: "None logged"
                        val prioritiesWithStatus = report.priorityItems.joinToString(", ") { "${it.title} [${it.statusLabel}]" }
                            .ifBlank { report.suggestedNextWeekPriorities.joinToString(", ") }
                        val guardSummary = buildString {
                            append("ReelsOnly=${state.preferences.blockInstagramReelsOnly}")
                            append(", Allow1Reel=${state.preferences.allowOneReelNoScroll}")
                            append(", WholeAppLimit=${state.preferences.blockFullAppOnLimit}")
                            append(", FirstWin=${state.preferences.noInstagramBeforeFirstWin}")
                        }
                        val debriefPrompt = buildString {
                            appendLine("Here is my Weekly Brief (${report.briefMode.name} · ${report.briefEyebrow}) for review:")
                            appendLine("• Consistency Score: ${report.disciplineScore}/100")
                            appendLine("• Deep Focus: ${report.focusTotalMinutes}m ($sessionCount sessions)")
                            appendLine("• Instagram: Today ${report.todayIgMinutes}m / ${report.dailyIgLimitMinutes}m limit · 7d ${report.instagramTotalMinutes}m / ${state.preferences.dailySocialLimitMinutes * 7}m limit (top trigger: $topTrigger)")
                            if (report.igSpikeSummary != null) {
                                appendLine("• IG Spike: ${report.igSpikeSummary}")
                            }
                            appendLine("• Guard Config: $guardSummary")
                            appendLine("• Tasks: ${report.tasksCompleted} done, ${report.tasksPostponed} carried forward")
                            appendLine("• Habits & Morning Protocol: ${report.habitConsistencyPct}% habits, ${report.morningConsistencyPct}% morning routine")
                            appendLine("• Mood avg: ${"%.1f".format(report.averageMood)}/5")
                            appendLine("• ${report.prioritiesHeader}: $prioritiesWithStatus")
                            appendLine()
                            appendLine("Give me a direct, no-fluff debrief:")
                            appendLine("1. What the numbers actually reveal right now.")
                            appendLine("2. The #1 friction leak I need to fix first (respecting my active Guard toggles).")
                            append("3. A concrete, realistic 48-hour action plan starting today.")
                        }
                        onDiscussBriefWithCoach(debriefPrompt)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(MorningIcons.Sparkle, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (isPopStyle) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Discuss brief with Coach",
                        style = MaterialTheme.typography.labelLarge,
                        color = MorningTheme.colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun proportionalLimitColor(ratio: Float): Color = when {
    ratio >= 1f -> MorningTheme.colors.danger
    ratio >= 0.85f -> MorningTheme.colors.amber
    else -> MorningTheme.colors.accent
}

@Composable
private fun BriefSection(title: String, items: List<String>, accent: Color) {
    Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = accent)
    Spacer(Modifier.height(8.dp))
    items.forEachIndexed { idx, line ->
        Row(modifier = Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
            Text(
                "0${idx + 1}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.padding(top = 2.dp, end = 10.dp)
            )
            Text(line, style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textPrimary)
        }
    }
}

@Composable
private fun PopKpiTile(
    title: String,
    value: String,
    detail: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        modifier = modifier,
        containerColor = containerColor,
        contentPadding = 14.dp
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = OnAccentCharcoal.copy(alpha = 0.72f),
            maxLines = 1
        )
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = OnAccentCharcoal,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = OnAccentCharcoal.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KpiCell(
    title: String,
    value: String,
    detail: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium.tabular(), color = MorningTheme.colors.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall.tabular(), color = MorningTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        AnimatedProgressBar(
            progress = progress,
            height = 5.dp,
            color = accent,
            trackColor = if (MorningTheme.isCyber && MorningTheme.colors.isDark) {
                Color.White.copy(alpha = 0.16f)
            } else MorningTheme.colors.track
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
    }
}

@Composable
private fun DigitalWellbeingTab(
    state: MorningOSUiState,
    screenTimeState: ScreenTimeUiState,
    onRefreshUsage: () -> Unit,
    onOpenScrollTax: () -> Unit,
    onAddRule: () -> Unit,
    onUpsertRule: (BlockedAppEntity) -> Unit,
    onOpenAppDetail: (AggregatedAppRow) -> Unit,
    onToggleRequireFirstWin: (Boolean) -> Unit = {},
    onToggleReelsOnly: (Boolean) -> Unit,
    onToggleAllowOneReel: (Boolean) -> Unit,
    onToggleFullOnLimit: (Boolean) -> Unit,
    onToggleUpiSafeGuard: (Boolean) -> Unit = {},
    onToggleShowSystemApps: (Boolean) -> Unit,
    onChangeAppIconStyle: (AppIconStyle) -> Unit,
    onUpdateSocialLimit: (Int) -> Unit,
    onRequestEnableGuard: () -> Unit,
    topPadding: androidx.compose.ui.unit.Dp = 10.dp,
    onScrolledChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accent = MorningTheme.colors.accent
    val igMins = state.instagramMinutesToday
    val limit = state.preferences.dailySocialLimitMinutes.coerceAtLeast(1)
    val igRatio = igMins.toFloat() / limit
    val overLimit = igMins >= limit
    val igRingColor = when {
        overLimit -> accent
        igRatio >= 0.85f -> accent.copy(alpha = 0.8f)
        else -> accent.copy(alpha = 0.65f)
    }
    val guardOk = state.hasAccessibilityGuard
    val upiSafeOn = state.preferences.upiSafeGuardEnabled && state.hasUsageAccess
    val usageOk = state.hasUsageAccess
    val hideSystemEnabled = !state.preferences.showSystemAppsInUsage

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    val isScrolled by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 6 } }
    androidx.compose.runtime.LaunchedEffect(isScrolled) { onScrolledChanged(isScrolled) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1 & 2. SCREEN TIME HERO + MOST USED APPS (first major analytics content!)
        item {
            ScreenTimeAnalyticsCard(
                screenTimeState = screenTimeState,
                todayEpochDay = state.todayEpochDay,
                blockedApps = state.blockedApps,
                hideSystemApps = hideSystemEnabled,
                appIconStyle = state.preferences.appIconStyle,
                onChangeAppIconStyle = onChangeAppIconStyle,
                onToggleHideSystemApps = { onToggleShowSystemApps(!state.preferences.showSystemAppsInUsage) },
                onOpenAppDetail = onOpenAppDetail,
                onRequestEnableUsageAccess = {
                    runCatching { context.startActivity(UsageStatsHelper.usageAccessSettingsIntent()) }
                }
            )
        }

        // 3. INSTAGRAM GUARD (strict single-accent palette)
        item {
            EditorialCard(borderColor = if (overLimit) accent.copy(alpha = 0.55f) else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Instagram Guard",
                            style = MaterialTheme.typography.titleLarge,
                            color = MorningTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = if (guardOk && usageOk) "Active" else "Setup",
                            backgroundColor = if (guardOk && usageOk) accent.copy(alpha = 0.2f) else MorningTheme.colors.surface,
                            contentColor = if (guardOk && usageOk) accent else MorningTheme.colors.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                MorningHaptics.tick(view)
                                onRefreshUsage()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (screenTimeState.isRefreshing) {
                            @OptIn(ExperimentalMaterial3ExpressiveApi::class)
                            LoadingIndicator(
                                modifier = Modifier.size(18.dp),
                                color = accent
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Refresh usage",
                                modifier = Modifier.size(16.dp),
                                tint = MorningTheme.colors.textSecondary
                            )
                        }
                        Text(
                            if (screenTimeState.isRefreshing) "Refreshing" else "Refresh",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (screenTimeState.isRefreshing) accent else MorningTheme.colors.textSecondary
                        )
                    }
                }

                if (!usageOk || (!guardOk && !upiSafeOn)) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (!usageOk) {
                            "Grant Usage Access for screen time and UPI-Safe Mode (no Accessibility needed for whole-app limits)."
                        } else {
                            "Choose UPI-Safe Mode for zero payment-app warnings (whole app only), or optional Reels Guard (Accessibility)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MorningTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!usageOk) {
                            Button(
                                onClick = { runCatching { context.startActivity(UsageStatsHelper.usageAccessSettingsIntent()) } },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAccentCharcoal
                                )
                            ) { Text("Usage Access") }
                        } else {
                            Button(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    onToggleUpiSafeGuard(true)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAccentCharcoal
                                )
                            ) { Text("UPI-Safe Mode") }
                            OutlinedButton(
                                onClick = onRequestEnableGuard,
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Reels Guard", color = MorningTheme.colors.textPrimary) }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRing(
                        progress = igRatio.coerceIn(0f, 1f),
                        size = 90.dp,
                        strokeWidth = 8.dp,
                        progressColor = igRingColor
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${igMins}m", style = MaterialTheme.typography.titleMedium.tabular())
                            Text("of ${limit}m", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textSecondary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (overLimit) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                                Text("Daily limit reached", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent)
                            }
                        } else {
                            Text(
                                text = if (igRatio >= 0.85f) "Approaching daily limit" else "Daily limit",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (igRatio >= 0.85f) accent else MorningTheme.colors.textSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateSocialLimit((limit - 5).coerceAtLeast(1)) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(42.dp)
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease limit", modifier = Modifier.size(16.dp)) }
                            Text("${limit}m / day", style = MaterialTheme.typography.titleSmall.tabular())
                            OutlinedButton(
                                onClick = { onUpdateSocialLimit((limit + 5).coerceAtMost(360)) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(42.dp)
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Increase limit", modifier = Modifier.size(16.dp)) }
                        }
                    }
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))

                // Rule 1: Require First Win (unified inside Instagram Guard!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text("Require First Win", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                        Text(
                            if (state.firstWinCompletedToday) "Earned today" else "1 morning step or task unlocks IG",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.firstWinCompletedToday && state.preferences.noInstagramBeforeFirstWin) accent else MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.preferences.noInstagramBeforeFirstWin,
                        onCheckedChange = {
                            MorningHaptics.tick(view)
                            onToggleRequireFirstWin(it)
                            if (it && !guardOk && !upiSafeOn && usageOk) onToggleUpiSafeGuard(true)
                        },
                        colors = morningSwitchColors(checkedTrack = accent)
                    )
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))

                // Rule 2: Block Reels only (optional Accessibility) + nested Allow 1 Reel | Block all selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text("Block Reels only", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                        Text(
                            if (upiSafeOn && !guardOk) "Paused in UPI-Safe Mode (requires Accessibility)."
                            else "Keeps Feed, Stories, and DMs open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.preferences.blockInstagramReelsOnly,
                        onCheckedChange = {
                            MorningHaptics.tick(view)
                            onToggleReelsOnly(it)
                            if (it && !guardOk) onRequestEnableGuard()
                        },
                        colors = morningSwitchColors(checkedTrack = accent)
                    )
                }

                androidx.compose.animation.AnimatedVisibility(visible = state.preferences.blockInstagramReelsOnly) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 10.dp)
                            .clip(MorningTheme.shapes.secondaryCard)
                            .background(MorningTheme.colors.surface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConnectedSegmentedControl(
                            options = listOf("Allow 1 Reel", "Block all"),
                            selectedIndex = if (state.preferences.allowOneReelNoScroll) 0 else 1,
                            activeColor = accent,
                            onSelect = { idx ->
                                MorningHaptics.tick(view)
                                onToggleAllowOneReel(idx == 0)
                            }
                        )
                        Text(
                            if (state.preferences.allowOneReelNoScroll) "Watch 1 shared Reel, exit on scroll" else "Exit Reels immediately on open",
                            style = MaterialTheme.typography.bodySmall,
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))

                // Rule 3: Block whole app at limit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text("Block whole app at limit", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                        Text(
                            "Pauses Instagram with Scroll Tax at limit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.preferences.blockFullAppOnLimit,
                        onCheckedChange = {
                            MorningHaptics.tick(view)
                            onToggleFullOnLimit(it)
                            if (it && !guardOk && !upiSafeOn && usageOk) onToggleUpiSafeGuard(true)
                        },
                        colors = morningSwitchColors(checkedTrack = accent)
                    )
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))

                // Rule 4: UPI-Safe Mode (Usage Access only — zero Accessibility warnings in payment apps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text("UPI-Safe Mode", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                        Text(
                            if (upiSafeOn) "Active · Usage Access only (zero UPI popups)"
                            else "Blocks whole app without Accessibility.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (upiSafeOn) accent else MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.preferences.upiSafeGuardEnabled,
                        onCheckedChange = {
                            MorningHaptics.tick(view)
                            if (it && !usageOk) {
                                runCatching { context.startActivity(UsageStatsHelper.usageAccessSettingsIntent()) }
                            } else {
                                onToggleUpiSafeGuard(it)
                            }
                        },
                        colors = morningSwitchColors(checkedTrack = accent)
                    )
                }

                if (upiSafeOn && !state.hasOverlayPermission) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { runCatching { context.startActivity(UsageStatsHelper.overlaySettingsIntent(context)) } },
                        shape = MorningTheme.shapes.input,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                    ) {
                        Text(
                            "Allow instant popup (Display over apps)",
                            color = MorningTheme.colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HairlineDivider(Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            MorningHaptics.tick(view)
                            if (state.hasAccessibilityGuard) {
                                com.morningos.app.wellbeing.UpiPauseManager.pauseForUpi(context)
                                onRefreshUsage()
                            } else {
                                onRequestEnableGuard()
                            }
                        },
                        shape = MorningTheme.shapes.input,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text(
                            when {
                                state.hasAccessibilityGuard -> "Pause Reels Guard (UPI 3m)"
                                upiSafeOn -> "Enable Reels Guard (optional)"
                                else -> "Enable Reels Guard"
                            },
                            color = MorningTheme.colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (upiSafeOn && !guardOk) {
                        "Zero Accessibility services active — GPay, PhonePe, Paytm & UPI apps won't warn. Whole-app blocking only."
                    } else {
                        "UPI-Safe Mode avoids payment-app warnings (whole app only). Reels-only blocking optionally requires Accessibility."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textMuted
                )
            }
        }

        // 4. THE SCROLL TAX (strict single-accent palette)
        item {
            val reasonCounts = state.weeklyReport?.scrollTaxReasonCounts.orEmpty()
            EditorialCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("THE SCROLL TAX", style = MaterialTheme.typography.labelMedium, color = accent)
                        Spacer(Modifier.height(2.dp))
                        Text("Caught yourself scrolling?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.scrollTaxEntries.count { it.epochDay == state.todayEpochDay }} check-ins today",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenScrollTax,
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Log tax", color = accent) }
                }

                if (reasonCounts.isNotEmpty()) {
                    HairlineDivider(Modifier.padding(vertical = 14.dp))
                    Text("TRIGGERS · LAST 7 DAYS", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    val total = reasonCounts.values.sum().coerceAtLeast(1)
                    reasonCounts.entries.sortedByDescending { it.value }.forEach { (reason, cnt) ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(reason.label, style = MaterialTheme.typography.bodyMedium)
                                Text("$cnt (${(cnt * 100) / total}%)", style = MaterialTheme.typography.bodySmall.tabular(), color = MorningTheme.colors.textSecondary)
                            }
                            Spacer(Modifier.height(4.dp))
                            AnimatedProgressBar(progress = cnt.toFloat() / total, height = 5.dp, color = accent)
                        }
                    }
                }
            }
        }

        // Grouped Monitored Apps & Limits card — destructive removal moved into Per-App Detail Sheet!
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Monitored Apps & Limits", modifier = Modifier.weight(1f))
                TextButton(onClick = onAddRule) {
                    Text("+ Add rule", color = accent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            if (state.blockedApps.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MorningTheme.colors.surface.copy(alpha = 0.55f))
                        .clickable(onClick = onAddRule)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("No extra app rules", style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textSecondary)
                    Text("+ Add app limit", style = MaterialTheme.typography.labelLarge, color = accent)
                }
            } else {
                EditorialCard(contentPadding = 0.dp) {
                    state.blockedApps.forEachIndexed { idx, rule ->
                        if (idx > 0) HairlineDivider(Modifier.padding(start = 64.dp, end = 16.dp))
                        val cat = screenTimeState.categoryOverrides[rule.packageName]
                            ?: screenTimeState.appSnapshots.firstOrNull { it.packageName == rule.packageName }
                                ?.let { AppCategory.fromName(it.category) }
                            ?: if (rule.packageName in UsageStatsHelper.SOCIAL_PACKAGES) AppCategory.SOCIAL else AppCategory.OTHER
                        val fgMs = screenTimeState.appSnapshots
                            .filter { it.packageName == rule.packageName && it.epochDay == state.todayEpochDay }
                            .sumOf { it.foregroundMs }
                        val opens = screenTimeState.appSnapshots
                            .filter { it.packageName == rule.packageName && it.epochDay == state.todayEpochDay }
                            .sumOf { it.openCount }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    MorningHaptics.tick(view)
                                    onOpenAppDetail(
                                        AggregatedAppRow(
                                            packageName = rule.packageName,
                                            appName = rule.appName,
                                            foregroundMs = fgMs,
                                            openCount = opens,
                                            category = cat,
                                            isOverridden = screenTimeState.categoryOverrides.containsKey(rule.packageName)
                                        )
                                    )
                                }
                                .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RealAppIcon(
                                packageName = rule.packageName,
                                appName = rule.appName,
                                tintColor = accent,
                                softBgColor = wellbeingCategoryColor(cat, accent).copy(alpha = 0.2f),
                                appIconStyle = state.preferences.appIconStyle,
                                size = 36.dp
                            )
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    rule.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MorningTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${rule.dailyLimitMinutes}m/day · ${if (rule.blockDuringFocus) "Focus guard on" else "Alert only"}",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MorningTheme.colors.textSecondary
                                )
                            }
                            Switch(
                                checked = rule.isEnabled,
                                onCheckedChange = { onUpsertRule(rule.copy(isEnabled = it)) },
                                colors = morningSwitchColors(checkedTrack = accent)
                            )
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = "Edit limit",
                                modifier = Modifier.size(18.dp),
                                tint = MorningTheme.colors.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LifeTimelineTab(
    state: MorningOSUiState,
    onAddManual: () -> Unit,
    onQuickLog: (TimelineCategory, String, Int) -> Unit,
    topPadding: androidx.compose.ui.unit.Dp = 10.dp,
    onScrolledChanged: (Boolean) -> Unit = {}
) {
    val view = LocalView.current
    val totals = remember(state.timelineEntries, state.focusSessions, state.screenTimeToday, state.todayEpochDay) {
        val map = mutableMapOf<TimelineCategory, Int>()
        state.timelineEntries.filter { it.epochDay == state.todayEpochDay }.forEach { e ->
            val cat = TimelineCategory.entries.firstOrNull { it.name == e.category } ?: TimelineCategory.WORK
            map[cat] = (map[cat] ?: 0) + e.durationMinutes
        }
        state.focusSessions.filter { it.epochDay == state.todayEpochDay && it.mode != "BREAK" }.forEach { s ->
            map[TimelineCategory.WORK] = (map[TimelineCategory.WORK] ?: 0) + (s.actualSeconds / 60).coerceAtLeast(0)
        }
        val socialMins = state.screenTimeToday.filter { it.isSocialMedia }.sumOf { it.usageMinutes }
        if (socialMins > 0) map[TimelineCategory.SOCIAL_MEDIA] = (map[TimelineCategory.SOCIAL_MEDIA] ?: 0) + socialMins
        map
    }
    val nonZero = remember(totals) {
        TimelineCategory.entries.mapNotNull { cat ->
            val mins = totals[cat] ?: 0
            if (mins > 0) cat to mins else null
        }.sortedByDescending { it.second }
    }
    val grandTotal = nonZero.sumOf { it.second }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    val isScrolled by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 } }
    androidx.compose.runtime.LaunchedEffect(isScrolled) { onScrolledChanged(isScrolled) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("TODAY'S LIFE TIMELINE", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                TextButton(onClick = onAddManual) {
                    Text("+ Custom block", color = MorningTheme.colors.accent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Equal three-column quick-log grid — zero orphan chips on a second row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(TimelineCategory.STUDYING, "Study", 30),
                    Triple(TimelineCategory.EXERCISE, "Exercise", 30),
                    Triple(TimelineCategory.READING, "Reading", 20)
                ).forEach { (cat, label, mins) ->
                    Surface(
                        onClick = {
                            MorningHaptics.confirm(view)
                            onQuickLog(cat, label, mins)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MorningTheme.colors.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("+ $label", style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.textPrimary, maxLines = 1)
                            Text("${mins}m", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            EditorialCard {
                if (nonZero.isEmpty()) {
                    Text(
                        "No time blocks recorded today yet. Focus sessions and tracked social media appear automatically, or tap a quick pill above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MorningTheme.colors.textSecondary
                    )
                } else {
                    Text(
                        "${AnalyticsEngine.formatMinutes(grandTotal)} recorded today",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MorningTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    val timelineAccent = MorningTheme.colors.accent
                    val isEditorialStyle = !MorningTheme.isPop && !MorningTheme.isCyber
                    val barColorFor: (Int, TimelineCategory) -> Color = { idx, cat ->
                        if (isEditorialStyle) {
                            when {
                                idx == 0 || cat == TimelineCategory.SOCIAL_MEDIA -> timelineAccent
                                idx == 1 -> timelineAccent.copy(alpha = 0.65f)
                                idx == 2 -> timelineAccent.copy(alpha = 0.42f)
                                else -> timelineAccent.copy(alpha = 0.25f)
                            }
                        } else {
                            Color(cat.colorHex)
                        }
                    }
                    // Stacked proportional horizontal bar representing ONLY recorded time
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MorningTheme.colors.track),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        nonZero.forEachIndexed { idx, (cat, mins) ->
                            Box(
                                modifier = Modifier
                                    .weight(mins.toFloat())
                                    .fillMaxHeight()
                                    .background(barColorFor(idx, cat))
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    nonZero.forEachIndexed { idx, (cat, mins) ->
                        if (idx > 0) HairlineDivider(Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(barColorFor(idx, cat)))
                                Spacer(Modifier.width(10.dp))
                                Text(cat.label, style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textPrimary)
                            }
                            Text(
                                "${AnalyticsEngine.formatMinutes(mins)} · ${(mins * 100) / grandTotal}%",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Shares reflect recorded activities only — untracked hours are omitted.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTimelineDialog(onDismiss: () -> Unit, onSave: (TimelineCategory, String, Int) -> Unit) {
    var category by remember { mutableStateOf(TimelineCategory.STUDYING) }
    var title by remember { mutableStateOf("") }
    var mins by remember { mutableStateOf("45") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MorningTheme.colors.elevated) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Log time block", style = MaterialTheme.typography.headlineMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimelineCategory.entries.forEach { c ->
                        EditorialChip(c.label, selected = category == c) { category = c }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Label (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(category, title, mins.toIntOrNull() ?: 45) },
                        colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = MorningTheme.colors.onAccent)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun AddBlockedAppDialog(onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var appName by remember { mutableStateOf("YouTube") }
    var pkg by remember { mutableStateOf("com.google.android.youtube") }
    var limit by remember { mutableStateOf("30") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MorningTheme.colors.elevated) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add app limit", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorialChip("YouTube", pkg.contains("youtube")) { appName = "YouTube"; pkg = "com.google.android.youtube" }
                    EditorialChip("Reddit", pkg.contains("reddit")) { appName = "Reddit"; pkg = "com.reddit.frontpage" }
                    EditorialChip("TikTok", pkg.contains("musically")) { appName = "TikTok"; pkg = "com.zhiliaoapp.musically" }
                }
                OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("Package name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = limit, onValueChange = { limit = it.filter(Char::isDigit) }, label = { Text("Daily limit (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(appName, pkg, limit.toIntOrNull() ?: 30) },
                        enabled = appName.isNotBlank() && pkg.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = MorningTheme.colors.onAccent)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun SundayResetDialog(
    suggested: List<String>,
    onDismiss: () -> Unit,
    onCommitPriorities: (List<String>) -> Unit
) {
    var p1 by remember { mutableStateOf(suggested.getOrElse(0) { "" }) }
    var p2 by remember { mutableStateOf(suggested.getOrElse(1) { "" }) }
    var p3 by remember { mutableStateOf(suggested.getOrElse(2) { "" }) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MorningTheme.colors.elevated) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SUNDAY RESET", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                Text("Plan next week's three priorities", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MorningTheme.displayFont))
                OutlinedTextField(value = p1, onValueChange = { p1 = it }, label = { Text("Priority 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = p2, onValueChange = { p2 = it }, label = { Text("Priority 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = p3, onValueChange = { p3 = it }, label = { Text("Priority 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onCommitPriorities(listOf(p1, p2, p3)) },
                        colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = MorningTheme.colors.onAccent)
                    ) { Text("Add as tasks") }
                }
            }
        }
    }
}
