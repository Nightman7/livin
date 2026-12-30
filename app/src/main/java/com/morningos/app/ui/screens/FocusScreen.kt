package com.morningos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningos.app.data.local.FocusMode
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.ConsistencyHeatmap
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.ProgressRing
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatMetric
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.components.cyberDotMatrix
import com.morningos.app.ui.components.ProgressiveTopScrim
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    state: MorningOSUiState,
    onStartFocus: (FocusMode, Int, TaskEntity?) -> Unit,
    onTogglePause: () -> Unit,
    onAddDistraction: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onStopAndSave: () -> Unit,
    onClearBanner: () -> Unit
) {
    val view = LocalView.current
    val active = state.activeFocus

    // Full-screen distraction-free Focus UI when session is running
    if (active.isActive) {
        var showNoteDialog by remember { mutableStateOf(false) }
        val mins = active.remainingSeconds / 60
        val secs = active.remainingSeconds % 60
        val progress = if (active.plannedSeconds > 0) {
            1f - (active.remainingSeconds.toFloat() / active.plannedSeconds.toFloat())
        } else 0f

        val isCyber = MorningTheme.isCyber
        val ringColor = if (active.mode == FocusMode.BREAK) MorningTheme.colors.olive else MorningTheme.colors.accent
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MorningTheme.colors.background)
                .cyberDotMatrix(enabled = isCyber, isDark = MorningTheme.colors.isDark)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (isCyber) "// ${active.mode.label.uppercase()} · %02d:%02d".format(mins, secs) else active.mode.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MorningTheme.colors.accent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    active.taskTitle ?: "Deep work session",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MorningTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (active.isPaused) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Paused", MorningTheme.colors.amberSoft, MorningTheme.colors.amber)
                }
            }

            if (isCyber) {
                com.morningos.app.ui.components.SegmentedTickRing(
                    progress = progress.coerceIn(0f, 1f),
                    size = 268.dp,
                    tickLength = 14.dp,
                    tickWidth = 2.6.dp,
                    segments = 48,
                    accentColor = ringColor,
                    isRunning = !active.isPaused,
                    isPaused = active.isPaused,
                    showGlow = true
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        com.morningos.app.ui.components.RollingTimerText(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displayLarge.tabular(),
                            color = MorningTheme.colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${active.distractionsCount} distraction${if (active.distractionsCount == 1) "" else "s"}".uppercase(),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (active.distractionsCount > 0) MorningTheme.colors.danger else MorningTheme.colors.textSecondary
                        )
                    }
                }
            } else {
                // Single clean M3 Expressive wavy progress ring (flattens calmly when paused)
                val density = androidx.compose.ui.platform.LocalDensity.current
                val waveAmp by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (active.isPaused) 0f else 1f,
                    animationSpec = androidx.compose.animation.core.tween(320),
                    label = "focusWaveAmp"
                )
                Box(
                    modifier = Modifier.size(268.dp),
                    contentAlignment = Alignment.Center
                ) {
                    @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                    androidx.compose.material3.CircularWavyProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(264.dp),
                        color = if (MorningTheme.isPop && !active.isPaused) com.morningos.app.ui.theme.PopMint else ringColor,
                        trackColor = MorningTheme.colors.track,
                        stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = with(density) { (if (MorningTheme.isPop) 14.dp else 10.dp).toPx() },
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        ),
                        trackStroke = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = with(density) { (if (MorningTheme.isPop) 14.dp else 10.dp).toPx() },
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        ),
                        amplitude = { waveAmp }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        com.morningos.app.ui.components.RollingTimerText(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displayLarge.tabular(),
                            color = MorningTheme.colors.textPrimary
                        )
                        Text(
                            text = "${active.distractionsCount} distraction${if (active.distractionsCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = if (active.distractionsCount > 0) MorningTheme.colors.danger else MorningTheme.colors.textSecondary
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            MorningHaptics.softImpact(view)
                            onAddDistraction()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(17.dp), tint = MorningTheme.colors.danger)
                        Spacer(Modifier.width(6.dp))
                        Text("Caught distraction", color = MorningTheme.colors.textPrimary, maxLines = 1)
                    }
                    TextButton(
                        onClick = { showNoteDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (active.notes.isBlank()) "+ Note" else "Edit note",
                            color = if (active.notes.isBlank()) MorningTheme.colors.textSecondary else MorningTheme.colors.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MorphingActionButton(
                        text = if (active.isPaused) "Resume" else "Pause",
                        containerColor = MorningTheme.colors.accent,
                        contentColor = MorningTheme.colors.onAccent,
                        leadingIcon = { Icon(if (active.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            MorningHaptics.tick(view)
                            onTogglePause()
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            MorningHaptics.confirm(view)
                            onStopAndSave()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null, tint = MorningTheme.colors.danger)
                        Spacer(Modifier.width(6.dp))
                        Text("End & save", color = MorningTheme.colors.danger)
                    }
                }
            }
        }

        if (showNoteDialog) {
            AlertDialog(
                onDismissRequest = { showNoteDialog = false },
                containerColor = MorningTheme.colors.elevated,
                title = { Text("Session note", style = MaterialTheme.typography.headlineMedium) },
                text = {
                    OutlinedTextField(
                        value = active.notes,
                        onValueChange = onUpdateNotes,
                        placeholder = { Text("Jot a quick thought or next step...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp)
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showNoteDialog = false }) {
                        Text("Done", color = MorningTheme.colors.accent)
                    }
                }
            )
        }
        return
    }

    // Idle Focus Hub
    val modes = remember {
        listOf(FocusMode.POMODORO_25, FocusMode.FOCUS_50, FocusMode.DEEP_90, FocusMode.CUSTOM)
    }
    var selectedModeIdx by remember { mutableIntStateOf(0) }
    var isBreakMode by remember { mutableStateOf(false) }
    val selectedMode = if (isBreakMode) FocusMode.BREAK else modes[selectedModeIdx]
    var customMinutes by remember { mutableStateOf("40") }
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var selectedHeatmapIdx by remember { mutableIntStateOf(-1) }

    val priorityTasks = remember(state.tasks, state.todayEpochDay) {
        val today = state.todayEpochDay
        val open = state.tasks.filter { !it.isDeleted && !it.isCompleted }
        val sorted = open.sortedWith(
            compareBy<TaskEntity>(
                { -(com.morningos.app.data.local.TaskPriority.entries.firstOrNull { p -> p.name == it.priority }?.weight ?: 2) },
                { if (it.dueEpochDay <= today) 0 else 1 },
                { !it.isTopThree },
                { it.dueEpochDay },
                { -it.createdAt }
            )
        )
        sorted.take(8)
    }
    val suggestedUrgentTask = remember(priorityTasks, state.todayEpochDay) {
        priorityTasks.firstOrNull { t ->
            t.dueEpochDay <= state.todayEpochDay && (t.priority == "CRITICAL" || t.priority == "HIGH")
        }
    }

    val focusByDay = remember(state.focusSessions) {
        state.focusSessions
            .filter { it.mode != FocusMode.BREAK.name }
            .groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { (it.actualSeconds / 60).coerceAtLeast(if (it.wasCompleted) it.plannedMinutes else 0) } }
    }
    val heatmapDays = remember(state.todayEpochDay) { (state.todayEpochDay - 27..state.todayEpochDay).toList() }
    val focusHeatmap28 = remember(heatmapDays, focusByDay, state.preferences.dailyFocusGoalMinutes) {
        heatmapDays.map { day ->
            val m = focusByDay[day] ?: 0
            when {
                m >= state.preferences.dailyFocusGoalMinutes -> 2
                m > 0 -> 1
                else -> 0
            }
        }
    }

    val duration = when {
        isBreakMode -> state.preferences.defaultBreakMinutes.coerceIn(1, 60)
        selectedMode == FocusMode.CUSTOM -> customMinutes.toIntOrNull()?.coerceIn(1, 240) ?: 40
        else -> selectedMode.defaultMinutes
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    val isScrolled by remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4
        }
    }
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val density = androidx.compose.ui.platform.LocalDensity.current
    var headerHeightDp by remember { androidx.compose.runtime.mutableStateOf(72.dp) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .cyberDotMatrix(enabled = isCyber, isDark = MorningTheme.colors.isDark)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = headerHeightDp + 8.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (active.lastCompletedBanner != null) {
                item {
                    EditorialCard(containerColor = MorningTheme.colors.oliveSoft, contentPadding = 12.dp, onClick = onClearBanner) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(active.lastCompletedBanner, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.olive)
                        }
                    }
                }
            }

            // Expressive Focus Launcher Card with non-truncating 4-option duration selector + 5m break toggle
            item {
                EditorialCard(
                    isHero = true,
                    popLipTint = if (isPop) com.morningos.app.ui.theme.PopButterYellow else null,
                    contentPadding = 14.dp,
                    verticalPadding = 14.dp
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "DURATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = MorningTheme.colors.textSecondary
                    )
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalMinimumInteractiveComponentSize provides androidx.compose.ui.unit.Dp.Unspecified
                    ) {
                        Surface(
                            onClick = {
                                MorningHaptics.tick(view)
                                isBreakMode = !isBreakMode
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isPop && isBreakMode -> com.morningos.app.ui.theme.PopMint
                                isBreakMode -> MorningTheme.colors.oliveSoft
                                else -> MorningTheme.colors.surface
                            },
                            border = if (isPop) androidx.compose.foundation.BorderStroke(
                                1.25.dp,
                                if (isBreakMode) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.border
                            ) else null
                        ) {
                            Text(
                                text = if (isBreakMode) "${state.preferences.defaultBreakMinutes}m break ✓" else "${state.preferences.defaultBreakMinutes}m break",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isPop && isBreakMode -> com.morningos.app.ui.theme.OnAccentCharcoal
                                    isBreakMode -> MorningTheme.colors.olive
                                    else -> MorningTheme.colors.textSecondary
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ConnectedSegmentedControl(
                    options = listOf("25m", "50m", "90m", "Custom"),
                    selectedIndex = if (isBreakMode) -1 else selectedModeIdx,
                    activeColor = if (isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent,
                    activeContentColor = com.morningos.app.ui.theme.OnAccentCharcoal,
                    onSelect = {
                        MorningHaptics.tick(view)
                        isBreakMode = false
                        selectedModeIdx = it
                    }
                )

                if (selectedMode == FocusMode.CUSTOM) {
                    Spacer(Modifier.height(12.dp))
                    // Expressive scrollable minute picker + compact steppers (replaces plain numeric box)
                    val curCustom = customMinutes.toIntOrNull()?.coerceIn(1, 240) ?: 40
                    val wheelOptions = remember { listOf(10, 15, 20, 30, 40, 45, 60, 75, 100, 120, 150, 180) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    customMinutes = (curCustom - 5).coerceAtLeast(1).toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) { Text("-5m", style = MaterialTheme.typography.labelLarge.tabular(), color = MorningTheme.colors.textPrimary) }
                            Text(
                                "${curCustom} min",
                                style = MaterialTheme.typography.headlineMedium.tabular(),
                                color = MorningTheme.colors.textPrimary
                            )
                            OutlinedButton(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    customMinutes = (curCustom + 5).coerceAtMost(240).toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) { Text("+5m", style = MaterialTheme.typography.labelLarge.tabular(), color = MorningTheme.colors.textPrimary) }
                        }
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(wheelOptions) { minsOpt ->
                                val sel = curCustom == minsOpt
                                Surface(
                                    onClick = {
                                        MorningHaptics.tick(view)
                                        customMinutes = minsOpt.toString()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        sel && isPop -> com.morningos.app.ui.theme.PopButterYellow
                                        sel -> MorningTheme.colors.accent
                                        else -> MorningTheme.colors.surface
                                    }
                                ) {
                                    Text(
                                        text = "${minsOpt}m",
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        color = if (sel) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                // Clean single-line task selector immediately above the Begin button
                Surface(
                    onClick = { showPresetsSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MorningTheme.colors.surface,
                    border = if (isPop) androidx.compose.foundation.BorderStroke(1.25.dp, MorningTheme.colors.border) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTask?.title ?: "Link a priority task (optional)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedTask != null) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedTask != null) {
                            IconButton(onClick = { selectedTask = null }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear linked task", modifier = Modifier.size(16.dp))
                            }
                        } else {
                            Icon(Icons.Outlined.ExpandMore, contentDescription = "Choose task", tint = MorningTheme.colors.textSecondary)
                        }
                    }
                }

                if (selectedTask == null && suggestedUrgentTask != null) {
                    val sugPrio = com.morningos.app.data.local.TaskPriority.entries.firstOrNull { it.name == suggestedUrgentTask.priority }
                        ?: com.morningos.app.data.local.TaskPriority.HIGH
                    val isCritSug = sugPrio == com.morningos.app.data.local.TaskPriority.CRITICAL
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = {
                            MorningHaptics.tick(view)
                            selectedTask = suggestedUrgentTask
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isPop && isCritSug -> com.morningos.app.ui.theme.PopCoralPink
                            isPop -> com.morningos.app.ui.theme.PopSoftTangerine
                            else -> MorningTheme.colors.accent.copy(alpha = 0.14f)
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            if (isPop) 1.5.dp else 1.dp,
                            if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.accent.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Link \"${suggestedUrgentTask.title}\" · ${sugPrio.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Tap",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isPop) FontWeight.Bold else FontWeight.Normal),
                                color = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal.copy(alpha = 0.72f) else MorningTheme.colors.textMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                val beginBg = if (isPop) com.morningos.app.ui.theme.PopMint else MorningTheme.colors.accent
                val beginFg = com.morningos.app.ui.theme.OnAccentCharcoal
                // True M3 Expressive SplitButtonLayout: Leading launches immediately, Trailing opens presets & tasks
                @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                val chevronRotation by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (showPresetsSheet) 180f else 0f,
                    label = "splitChevronRot"
                )
                @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                androidx.compose.material3.SplitButtonLayout(
                    modifier = Modifier.fillMaxWidth(),
                    leadingButton = {
                        androidx.compose.material3.SplitButtonDefaults.LeadingButton(
                            onClick = {
                                MorningHaptics.confirm(view)
                                onStartFocus(selectedMode, duration, selectedTask)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp),
                            shapes = if (isCyber) androidx.compose.material3.SplitButtonShapes(
                                shape = androidx.compose.foundation.shape.CutCornerShape(topStart = 4.dp, bottomStart = 14.dp, topEnd = 2.dp, bottomEnd = 2.dp),
                                pressedShape = androidx.compose.foundation.shape.CutCornerShape(topStart = 4.dp, bottomStart = 14.dp, topEnd = 2.dp, bottomEnd = 2.dp),
                                checkedShape = androidx.compose.foundation.shape.CutCornerShape(topStart = 4.dp, bottomStart = 14.dp, topEnd = 2.dp, bottomEnd = 2.dp)
                            ) else androidx.compose.material3.SplitButtonDefaults.leadingButtonShapesFor(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = beginBg,
                                contentColor = beginFg
                            )
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Begin ${duration}m ${selectedMode.label}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isPop) FontWeight.ExtraBold else FontWeight.SemiBold).tabular(),
                                maxLines = 1
                            )
                        }
                    },
                    trailingButton = {
                        androidx.compose.material3.SplitButtonDefaults.TrailingButton(
                            checked = showPresetsSheet,
                            onCheckedChange = {
                                MorningHaptics.tick(view)
                                showPresetsSheet = it
                            },
                            modifier = Modifier.heightIn(min = 52.dp),
                            shapes = if (isCyber) androidx.compose.material3.SplitButtonShapes(
                                shape = androidx.compose.foundation.shape.CutCornerShape(topEnd = 14.dp, bottomEnd = 4.dp, topStart = 2.dp, bottomStart = 2.dp),
                                pressedShape = androidx.compose.foundation.shape.CutCornerShape(topEnd = 14.dp, bottomEnd = 4.dp, topStart = 2.dp, bottomStart = 2.dp),
                                checkedShape = androidx.compose.foundation.shape.CutCornerShape(topEnd = 14.dp, bottomEnd = 4.dp, topStart = 2.dp, bottomStart = 2.dp)
                            ) else androidx.compose.material3.SplitButtonDefaults.trailingButtonShapesFor(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = beginBg,
                                contentColor = beginFg
                            )
                        ) {
                            Icon(
                                Icons.Outlined.ExpandMore,
                                contentDescription = "More presets",
                                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                )
            }
        }

        // Daily Focus Stats
        item {
            val goal = state.preferences.dailyFocusGoalMinutes.coerceAtLeast(1)
            val progress = (state.todayFocusMinutes.toFloat() / goal).coerceIn(0f, 1f)
            val statsAccent = if (isPop) com.morningos.app.ui.theme.PopPeriwinkle else MorningTheme.colors.accent
            EditorialCard(
                popLipTint = if (isPop) com.morningos.app.ui.theme.PopPeriwinkle else null,
                contentPadding = 14.dp,
                verticalPadding = 14.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ProgressRing(progress = progress, size = 74.dp, strokeWidth = 8.dp, progressColor = statsAccent) {
                        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall.tabular())
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                        val total7d = state.weeklyReport?.focusTotalMinutes ?: 0
                        val avg7d = total7d / 7
                        StatMetric("Today", AnalyticsEngine.formatMinutes(state.todayFocusMinutes), subtitle = "Goal ${AnalyticsEngine.formatMinutes(goal)}")
                        StatMetric("Sessions", state.focusSessions.count { it.epochDay == state.todayEpochDay && it.mode != "BREAK" }.toString(), subtitle = "Logged")
                        StatMetric("Total 7d", AnalyticsEngine.formatMinutes(total7d), subtitle = "Avg ${AnalyticsEngine.formatMinutes(avg7d)}/d")
                    }
                }
            }
        }

        // Interactive 28-Day Focus Calendar Heatmap with weekday headers + tap-to-inspect!
        item {
            val heatAccent = if (isPop) com.morningos.app.ui.theme.PopMint else MorningTheme.colors.accent
            EditorialCard(
                popLipTint = if (isPop) com.morningos.app.ui.theme.PopMint else null,
                contentPadding = 14.dp,
                verticalPadding = 14.dp
            ) {
                SectionHeader("Focus Calendar · Last 28 Days")
                Spacer(Modifier.height(10.dp))
                ConsistencyHeatmap(
                    cells = focusHeatmap28,
                    columns = 7,
                    completedColor = heatAccent,
                    restColor = heatAccent.copy(alpha = 0.42f),
                    showWeekdayHeaders = true,
                    todayIndex = 27,
                    selectedIndex = selectedHeatmapIdx,
                    onCellClick = { idx ->
                        MorningHaptics.tick(view)
                        selectedHeatmapIdx = if (selectedHeatmapIdx == idx) -1 else idx
                    }
                )
                if (selectedHeatmapIdx in heatmapDays.indices) {
                    val day = heatmapDays[selectedHeatmapIdx]
                    val mins = focusByDay[day] ?: 0
                    val dateLbl = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = MorningTheme.colors.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dateLbl, style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.textPrimary)
                            Text(
                                if (mins > 0) "${AnalyticsEngine.formatMinutes(mins)} focused" else "No focus recorded",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = if (mins > 0) MorningTheme.colors.accent else MorningTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Recent Sessions
        item { SectionHeader("Recent Sessions") }
        val recent = state.focusSessions.take(15)
        if (recent.isEmpty()) {
            item {
                EditorialCard(containerColor = MorningTheme.colors.surface) {
                    Text(
                        "No focus sessions recorded yet. Completed timers save automatically here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MorningTheme.colors.textSecondary
                    )
                }
            }
        } else {
            items(recent, key = { it.id }) { s ->
                val timeStr = remember(s.startedAt) {
                    Instant.ofEpochMilli(s.startedAt).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                }
                EditorialCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.taskTitle ?: FocusMode.entries.firstOrNull { it.name == s.mode }?.label ?: s.mode,
                                style = MaterialTheme.typography.titleMedium,
                                color = MorningTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$timeStr · ${s.distractionsCount} distraction${if (s.distractionsCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = if (s.distractionsCount > 0) MorningTheme.colors.danger else MorningTheme.colors.textSecondary
                            )
                            if (s.notes.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(s.notes, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textMuted, maxLines = 2)
                            }
                        }
                        StatusPill(
                            text = AnalyticsEngine.formatMinutes((s.actualSeconds / 60).coerceAtLeast(1)),
                            backgroundColor = if (s.wasCompleted) MorningTheme.colors.oliveSoft else MorningTheme.colors.dangerSoft,
                            contentColor = if (s.wasCompleted) MorningTheme.colors.olive else MorningTheme.colors.danger
                        )
                    }
                }
            }
        }
        }
        // Compact pinned overlay header (zero oversized void) + feathered fade below on scroll
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MorningTheme.colors.background.copy(alpha = if (isCyber) 1f else if (isScrolled) 0.94f else 0f))
                    .onSizeChanged { sz ->
                        val h = with(density) { sz.height.toDp() }
                        if (h > 0.dp) headerHeightDp = h
                    }
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
            ) {
                Text(
                    "Deep Work",
                    style = if (isCyber) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = MorningTheme.displayFont
                    ),
                    color = MorningTheme.colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Single-task with intention. Fewer hours, deeper output.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ProgressiveTopScrim(
                scrolled = isScrolled,
                canvasColor = MorningTheme.colors.background,
                modifier = Modifier.height(24.dp)
            )
        }
    }

    if (showPresetsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPresetsSheet = false },
            sheetState = sheetState,
            containerColor = MorningTheme.colors.elevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Link a task", style = MaterialTheme.typography.headlineMedium)
                Surface(
                    onClick = { selectedTask = null; showPresetsSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTask == null) MorningTheme.colors.accentSoft else MorningTheme.colors.surface
                ) {
                    Text(
                        "No linked task (open focus)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
                priorityTasks.forEach { t ->
                    val chosen = selectedTask?.id == t.id
                    Surface(
                        onClick = {
                            selectedTask = t
                            showPresetsSheet = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) MorningTheme.colors.accent else MorningTheme.colors.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                t.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.3f
                                ),
                                color = if (chosen) MorningTheme.colors.onAccent else MorningTheme.colors.textPrimary,
                                softWrap = true,
                                maxLines = 3,
                                modifier = Modifier.weight(1f)
                            )
                            val tp = com.morningos.app.data.local.TaskPriority.entries.firstOrNull { it.name == t.priority }
                                ?: com.morningos.app.data.local.TaskPriority.MEDIUM
                            if (!chosen && tp != com.morningos.app.data.local.TaskPriority.LOW) {
                                Spacer(Modifier.width(6.dp))
                                Box(modifier = Modifier.padding(top = 1.dp)) {
                                    com.morningos.app.ui.components.PriorityBadge(priority = tp)
                                }
                            }
                            if (t.isTopThree) {
                                Spacer(Modifier.width(6.dp))
                                Box(modifier = Modifier.padding(top = 1.dp)) {
                                    StatusPill("Top 3", MorningTheme.colors.surfaceHigh, MorningTheme.colors.textPrimary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
