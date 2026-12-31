package com.morningos.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.data.local.HabitEntity
import com.morningos.app.data.local.HabitScheduleType
import com.morningos.app.data.local.IdeaEntity
import com.morningos.app.data.local.MorningStepEntity
import com.morningos.app.data.local.SubtaskEntity
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.data.local.TaskRecurrence
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.components.AnimatedProgressBar
import com.morningos.app.data.local.carriedDays
import com.morningos.app.data.local.priorityEnum
import com.morningos.app.data.local.sortedByPriorityUrgency
import com.morningos.app.ui.components.AnimatedStrikeText
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.ConsistencyHeatmap
import com.morningos.app.ui.components.CyberChassisSection
import com.morningos.app.ui.components.CyberDottedDivider
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.EditorialEmptyState
import com.morningos.app.ui.components.ExpressiveDivider
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MinimalCheckCircle
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.PopFolderSection
import com.morningos.app.ui.components.PriorityBadge
import com.morningos.app.ui.components.PrioritySelectorRow
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.components.ThemedEmptySlotCard
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import com.morningos.app.ui.theme.PopSoftTangerine
import com.morningos.app.ui.theme.morningSwitchColors
import com.morningos.app.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksAndHabitsScreen(
    state: MorningOSUiState,
    ideas: List<IdeaEntity> = emptyList(),
    initialSubTab: Int = 0, // 0 = Tasks, 1 = Ideas, 2 = Habits, 3 = Morning
    createTaskSignal: Int = 0,
    createHabitSignal: Int = 0,
    createMorningStepSignal: Int = 0,
    onSubTabChanged: (Int) -> Unit = {},
    onAddOrUpdateTask: (String?, String, String, Long, TaskPriority, String, Int, Boolean, TaskRecurrence, Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleTopThree: (TaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onCarryForward: () -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit,
    onAddIdea: (String, String) -> Unit = { _, _ -> },
    onDeleteIdea: (String) -> Unit = {},
    onPromoteIdeaToTask: (IdeaEntity, String, String, Long, TaskPriority, String, Int, Boolean, TaskRecurrence) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onMoveIdeaToJournal: (IdeaEntity) -> Unit = {},
    onAddHabit: (String, String, String, HabitScheduleType, Int, Int) -> Unit,
    onUpdateHabit: (HabitEntity, String, String, String, HabitScheduleType, Int, Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleHabit: (String, HabitCompletionStatus, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onToggleMorningStep: (String) -> Unit,
    onSkipMorningStep: (String) -> Unit = {},
    onUndoSkipMorningStep: (String) -> Unit = {},
    onAddMorningStep: (String, Int) -> Unit,
    onUpdateMorningStep: (MorningStepEntity, String, Int) -> Unit = { _, _, _ -> },
    onMoveMorningStep: (String, Int) -> Unit = { _, _ -> },
    onDeleteMorningStep: (MorningStepEntity) -> Unit,
    onToggleNoIgFirstWin: (Boolean) -> Unit,
    onConsumeCreateTaskSignal: () -> Unit = {},
    onConsumeCreateHabitSignal: () -> Unit = {},
    onConsumeCreateMorningStepSignal: () -> Unit = {}
) {
    val view = LocalView.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var promotingIdea by remember { mutableStateOf<IdeaEntity?>(null) }
    var showIdeaDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showStepDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<MorningStepEntity?>(null) }

    LaunchedEffect(subTab) {
        onSubTabChanged(subTab)
    }

    // Open contextual creation dialog strictly when the user taps '+' and immediately consume the one-shot signal
    LaunchedEffect(createTaskSignal) {
        if (createTaskSignal > 0) {
            onConsumeCreateTaskSignal()
            when (subTab) {
                1 -> showIdeaDialog = true
                2 -> { editingHabit = null; showHabitDialog = true }
                3 -> { editingStep = null; showStepDialog = true }
                else -> { editingTask = null; promotingIdea = null; showTaskDialog = true }
            }
        }
    }
    LaunchedEffect(createHabitSignal) {
        if (createHabitSignal > 0) {
            onConsumeCreateHabitSignal()
            subTab = 2
            editingHabit = null
            showHabitDialog = true
        }
    }
    LaunchedEffect(createMorningStepSignal) {
        if (createMorningStepSignal > 0) {
            onConsumeCreateMorningStepSignal()
            subTab = 3
            editingStep = null
            showStepDialog = true
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = when (subTab) {
                    1 -> "Ideas"
                    2 -> "Habits"
                    3 -> "Morning Protocol"
                    else -> "Tasks"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MorningTheme.colors.textPrimary
            )
            Spacer(Modifier.height(10.dp))
            ConnectedSegmentedControl(
                options = listOf("Tasks", "Ideas", "Habits", "Morning"),
                selectedIndex = subTab,
                activeColors = if (MorningTheme.isPop) {
                    listOf(PopButterYellow, PopCoralPink, PopMint, PopSoftTangerine)
                } else null,
                onSelect = {
                    MorningHaptics.tick(view)
                    subTab = it
                }
            )
        }

        when (subTab) {
            0 -> TasksListContent(
                state = state,
                onEditTask = { editingTask = it; promotingIdea = null; showTaskDialog = true },
                onToggleTask = {
                    MorningHaptics.confirm(view)
                    onToggleTask(it)
                },
                onToggleTopThree = {
                    MorningHaptics.tick(view)
                    onToggleTopThree(it)
                },
                onDeleteTask = onDeleteTask,
                onCarryForward = onCarryForward,
                onAddSubtask = onAddSubtask,
                onToggleSubtask = onToggleSubtask,
                onDeleteSubtask = onDeleteSubtask,
                onCreateTask = { editingTask = null; promotingIdea = null; showTaskDialog = true }
            )
            1 -> IdeasListContent(
                ideas = ideas,
                onAddIdeaClick = { showIdeaDialog = true },
                onPromoteToTask = { idea ->
                    promotingIdea = idea
                    editingTask = null
                    showTaskDialog = true
                },
                onMoveToJournal = onMoveIdeaToJournal,
                onDeleteIdea = onDeleteIdea
            )
            2 -> HabitsListContent(
                state = state,
                onToggleHabit = { id, status, note ->
                    MorningHaptics.confirm(view)
                    onToggleHabit(id, status, note)
                },
                onEditHabit = { h ->
                    MorningHaptics.tick(view)
                    editingHabit = h
                    showHabitDialog = true
                },
                onDeleteHabit = onDeleteHabit,
                onCreateHabit = {
                    MorningHaptics.tick(view)
                    editingHabit = null
                    showHabitDialog = true
                }
            )
            else -> MorningProtocolContent(
                state = state,
                onToggleStep = { id ->
                    MorningHaptics.confirm(view)
                    onToggleMorningStep(id)
                },
                onSkipStep = { id ->
                    MorningHaptics.tick(view)
                    onSkipMorningStep(id)
                },
                onUndoSkip = { id ->
                    MorningHaptics.tick(view)
                    onUndoSkipMorningStep(id)
                },
                onEditStep = { step ->
                    MorningHaptics.tick(view)
                    editingStep = step
                    showStepDialog = true
                },
                onMoveStep = { id, dir ->
                    MorningHaptics.tick(view)
                    onMoveMorningStep(id, dir)
                },
                onDeleteStep = onDeleteMorningStep,
                onToggleNoIg = onToggleNoIgFirstWin,
                onAddStep = {
                    MorningHaptics.tick(view)
                    editingStep = null
                    showStepDialog = true
                }
            )
        }
    }

    if (showTaskDialog) {
        val idea = promotingIdea
        TaskEditorDialog(
            existing = editingTask,
            initialTitle = idea?.text,
            todayEpochDay = state.todayEpochDay,
            topThreeCount = state.topThreeTasks.size,
            onDismiss = {
                showTaskDialog = false
                promotingIdea = null
            },
            onSave = { title, desc, dueDay, prio, cat, est, isTop3, rec ->
                if (idea != null) {
                    onPromoteIdeaToTask(idea, title, desc, dueDay, prio, cat, est, isTop3, rec)
                } else {
                    onAddOrUpdateTask(editingTask?.id, title, desc, dueDay, prio, cat, est, isTop3, rec, null)
                }
                showTaskDialog = false
                promotingIdea = null
            }
        )
    }

    if (showIdeaDialog) {
        IdeaEditorDialog(
            onDismiss = { showIdeaDialog = false },
            onSave = { text, tag ->
                onAddIdea(text, tag)
                showIdeaDialog = false
            }
        )
    }

    if (showHabitDialog) {
        val target = editingHabit
        HabitEditorDialog(
            existing = target,
            onDismiss = {
                showHabitDialog = false
                editingHabit = null
            },
            onSave = { name, desc, cat, type, mask, targetPerWeek ->
                if (target != null) {
                    onUpdateHabit(target, name, desc, cat, type, mask, targetPerWeek)
                } else {
                    onAddHabit(name, desc, cat, type, mask, targetPerWeek)
                }
                showHabitDialog = false
                editingHabit = null
            }
        )
    }

    if (showStepDialog) {
        val target = editingStep
        MorningStepDialog(
            existing = target,
            onDismiss = {
                showStepDialog = false
                editingStep = null
            },
            onSave = { title, mins ->
                if (target != null) {
                    onUpdateMorningStep(target, title, mins)
                } else {
                    onAddMorningStep(title, mins)
                }
                showStepDialog = false
                editingStep = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TasksListContent(
    state: MorningOSUiState,
    onEditTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleTopThree: (TaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onCarryForward: () -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (SubtaskEntity) -> Unit,
    onCreateTask: () -> Unit
) {
    var viewRange by remember { mutableIntStateOf(0) } // 0=Today, 1=Week, 2=Month, 3=All
    var search by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf<TaskPriority?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var showCompleted by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<String?>(null) }
    var newSubtaskText by remember { mutableStateOf("") }

    val availableCategories = remember(state.tasks) {
        state.tasks.filter { !it.isDeleted }.map { it.category }.distinct().sorted()
    }
    val activeFilterCount = (if (!showCompleted) 1 else 0) +
        (if (priorityFilter != null) 1 else 0) +
        (if (categoryFilter != null) 1 else 0)

    val topThreeIds = remember(state.topThreeTasks) { state.topThreeTasks.map { it.id }.toSet() }
    val showTopThreeCard = viewRange == 0 && search.isBlank() && activeFilterCount == 0

    val filtered = remember(state.tasks, viewRange, search, priorityFilter, categoryFilter, showCompleted, state.todayEpochDay, topThreeIds, showTopThreeCard) {
        val today = state.todayEpochDay
        state.tasks.filter { t ->
            if (t.isDeleted) return@filter false
            // Never duplicate tasks that are already pinned in THREE MOST IMPORTANT directly above
            if (showTopThreeCard && t.id in topThreeIds) return@filter false
            val matchesRange = when (viewRange) {
                0 -> t.dueEpochDay == today
                1 -> t.dueEpochDay in today..(today + 6)
                2 -> t.dueEpochDay in today..(today + 29)
                else -> true
            }
            val matchesSearch = search.isBlank() ||
                t.title.contains(search, ignoreCase = true) ||
                t.category.contains(search, ignoreCase = true)
            val matchesPriority = priorityFilter == null || t.priority == priorityFilter!!.name
            val matchesCategory = categoryFilter == null || t.category == categoryFilter
            val matchesDone = showCompleted || !t.isCompleted
            matchesRange && matchesSearch && matchesPriority && matchesCategory && matchesDone
        }.sortedByPriorityUrgency(today)
    }

    var lowExpanded by remember { mutableStateOf(false) }
    val shouldSplitLow = remember(filtered, priorityFilter) {
        val active = filtered.filter { !it.isCompleted }
        priorityFilter == null &&
            active.size >= 3 &&
            active.any { it.priorityEnum() == TaskPriority.HIGH || it.priorityEnum() == TaskPriority.CRITICAL } &&
            active.any { it.priorityEnum() == TaskPriority.LOW }
    }
    val mainTasks = remember(filtered, shouldSplitLow) {
        if (!shouldSplitLow) filtered else filtered.filterNot { !it.isCompleted && it.priorityEnum() == TaskPriority.LOW }
    }
    val quietLowTasks = remember(filtered, shouldSplitLow) {
        if (!shouldSplitLow) emptyList() else filtered.filter { !it.isCompleted && it.priorityEnum() == TaskPriority.LOW }
    }

    val todayDone = state.todayTasks.count { it.isCompleted }
    val todayTotal = state.todayTasks.size

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.morningos.app.ui.components.BindAmbientScroll(listState)
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Evenly distributed underline timeframe tabs with full-width 1dp baseline & sliding 2dp accent underline
        item {
            val ranges = listOf("Today", "Week", "Month", "All")
            val density = LocalDensity.current
            val animatedIdx by animateFloatAsState(
                targetValue = viewRange.toFloat(),
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "rangeUnderline"
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ranges.forEachIndexed { idx, label ->
                        val selected = viewRange == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewRange = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                    val slotWidth = maxWidth / ranges.size
                    val slotPx = with(density) { slotWidth.toPx() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MorningTheme.colors.divider)
                    )
                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .height(if (MorningTheme.isPop) 3.dp else 2.dp)
                            .graphicsLayer { translationX = animatedIdx * slotPx }
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (MorningTheme.isPop) PopButterYellow else MorningTheme.colors.accent)
                    )
                }
            }
        }

        // Clean search bar + single compact Filter sheet button
        item {
            val isPop = MorningTheme.isPop
            val isCyber = MorningTheme.isCyber
            val isDark = MorningTheme.colors.isDark
            val popLipColor = if (isDark) Color(0xFF2B2933) else OnAccentCharcoal
            val fieldShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search tasks...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isPop) Modifier.drawBehind {
                                val r = 14.dp.toPx()
                                drawRoundRect(
                                    color = popLipColor,
                                    topLeft = androidx.compose.ui.geometry.Offset(1.dp.toPx(), 2.5.dp.toPx()),
                                    size = size,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
                                )
                            } else Modifier
                        ),
                    shape = fieldShape
                )
                FilledTonalIconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier
                        .size(52.dp)
                        .then(
                            if (isPop) Modifier
                                .drawBehind {
                                    val r = 14.dp.toPx()
                                    drawRoundRect(
                                        color = if (isDark && activeFilterCount == 0) popLipColor else OnAccentCharcoal,
                                        topLeft = androidx.compose.ui.geometry.Offset(1.dp.toPx(), 2.5.dp.toPx()),
                                        size = size,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
                                    )
                                }
                                .border(
                                    1.5.dp,
                                    if (isDark && activeFilterCount == 0) Color(0xFF38363F) else OnAccentCharcoal,
                                    fieldShape
                                ) else Modifier
                        ),
                    shape = fieldShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = when {
                            activeFilterCount > 0 && isPop -> PopPeriwinkle
                            activeFilterCount > 0 -> MorningTheme.colors.accent
                            else -> MorningTheme.colors.surface
                        },
                        contentColor = if (activeFilterCount > 0) OnAccentCharcoal else MorningTheme.colors.textPrimary
                    )
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = "Filter tasks")
                }
            }
        }

        if (state.overdueCount > 0) {
            item {
                when {
                    MorningTheme.isCyber -> {
                        val warnShape = CutCornerShape(6.dp)
                        val warnColor = MorningTheme.colors.amber
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(warnShape)
                                .background(if (MorningTheme.colors.isAmoled) Color(0xFF14110D) else MorningTheme.colors.amberSoft)
                                .border(1.dp, warnColor.copy(alpha = 0.65f), warnShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "[WARN] ${state.overdueCount} unfinished from earlier",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = warnColor,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(warnColor)
                                    .clickable(onClick = onCarryForward)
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
                    MorningTheme.isPop -> {
                        val stickerColor = PopSoftTangerine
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${state.overdueCount} unfinished from earlier",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = OnAccentCharcoal,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OnAccentCharcoal)
                                    .clickable(onClick = onCarryForward)
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    "Carry to today",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFF7F5F0)
                                )
                            }
                        }
                    }
                    else -> {
                        EditorialCard(
                            containerColor = MorningTheme.colors.amberSoft,
                            contentPadding = 14.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${state.overdueCount} unfinished from earlier",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MorningTheme.colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = onCarryForward, shape = RoundedCornerShape(10.dp)) {
                                    Text("Carry to today", style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Three Most Important Tasks (hidden during active search/filter; always framed when empty)
        if (showTopThreeCard) {
            item {
                if (state.topThreeTasks.isEmpty()) {
                    ThemedEmptySlotCard(
                        label = "Three Most Important · 0/3",
                        subtitle = "Pin up to 3 priorities for today",
                        actionLabel = "+ Pick task",
                        popAccentColor = PopPeriwinkle,
                        onClick = onCreateTask
                    )
                } else {
                    val topDone = state.topThreeTasks.count { it.isCompleted }
                    val topTotal = state.topThreeTasks.size
                    val topThreeBody: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
                        state.topThreeTasks.forEachIndexed { idx, t ->
                            if (idx > 0) {
                                if (MorningTheme.isCyber) CyberDottedDivider(Modifier.padding(vertical = 4.dp))
                                else HairlineDivider(Modifier.padding(vertical = 4.dp))
                            }
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedTaskId = if (expandedTaskId == t.id) null else t.id }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MinimalCheckCircle(
                                        checked = t.isCompleted,
                                        accentColor = if (MorningTheme.isPop) PopPeriwinkle else MorningTheme.colors.accent,
                                        size = 18.dp,
                                        touchSize = 32.dp
                                    ) {
                                        onToggleTask(t)
                                    }
                                    Text(
                                        t.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.3f
                                        ),
                                        textDecoration = if (t.isCompleted) TextDecoration.LineThrough else null,
                                        color = if (t.isCompleted) MorningTheme.colors.textMuted else MorningTheme.colors.textPrimary,
                                        modifier = Modifier.weight(1f).padding(top = 5.dp),
                                        softWrap = true,
                                        maxLines = 3
                                    )
                                    val topPrio = TaskPriority.entries.firstOrNull { it.name == t.priority } ?: TaskPriority.MEDIUM
                                    if (topPrio == TaskPriority.HIGH || topPrio == TaskPriority.CRITICAL) {
                                        Box(modifier = Modifier.padding(top = 4.dp)) {
                                            PriorityBadge(priority = topPrio)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onToggleTopThree(t) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = "Unpin from Top 3",
                                            tint = if (MorningTheme.isPop) PopPeriwinkle else MorningTheme.colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (expandedTaskId == t.id) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onEditTask(t) }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = MorningTheme.colors.textPrimary)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit", color = MorningTheme.colors.textPrimary)
                                        }
                                        TextButton(onClick = { onDeleteTask(t.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp), tint = MorningTheme.colors.danger)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete", color = MorningTheme.colors.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    when {
                        MorningTheme.isCyber -> CyberChassisSection(
                            moduleTag = "01",
                            title = "Three Most Important · $topDone/$topTotal",
                            footerText = "$topDone/$topTotal done today",
                            trayContent = topThreeBody
                        )
                        MorningTheme.isPop -> PopFolderSection(
                            tabColor = PopPeriwinkle,
                            icon = Icons.Outlined.PushPin,
                            title = "Three Most Important · $topDone/$topTotal",
                            trayContent = topThreeBody
                        )
                        else -> EditorialCard(
                            containerColor = MorningTheme.colors.surface,
                            contentPadding = 14.dp
                        ) {
                            SectionHeader("Three Most Important · $topDone/$topTotal done today")
                            Spacer(Modifier.height(com.morningos.app.ui.theme.MorningSpacing.cardHeaderToContent))
                            topThreeBody()
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty() && (!showTopThreeCard || state.topThreeTasks.isEmpty())) {
            item {
                ThemedEmptySlotCard(
                    label = if (activeFilterCount > 0) "No matching tasks" else "No tasks scheduled",
                    subtitle = if (activeFilterCount > 0) "Try adjusting or clearing filters" else "Capture one meaningful next step",
                    actionLabel = "+ Create task",
                    popAccentColor = PopButterYellow,
                    onClick = onCreateTask
                )
            }
        } else {
            items(mainTasks, key = { it.id }) { task ->
                val expanded = expandedTaskId == task.id
                val subtasks = state.subtasksByTask[task.id].orEmpty()
                val prioEnum = task.priorityEnum()
                val carried = task.carriedDays(state.todayEpochDay)
                val isCritical = prioEnum == TaskPriority.CRITICAL && !task.isCompleted
                val isHigh = prioEnum == TaskPriority.HIGH && !task.isCompleted
                val isLow = prioEnum == TaskPriority.LOW && !task.isCompleted
                val isPop = MorningTheme.isPop
                val isCyber = MorningTheme.isCyber
                val accent = MorningTheme.colors.accent
                val cardBg = when {
                    isPop && isCritical -> com.morningos.app.ui.theme.PopCoralPink.copy(alpha = 0.14f)
                    !isPop && !isCyber && isCritical -> accent.copy(alpha = 0.11f)
                    else -> MorningTheme.colors.elevated
                }
                val cardBorder = when {
                    isPop && isCritical -> com.morningos.app.ui.theme.PopCoralPink
                    isPop && isHigh -> com.morningos.app.ui.theme.PopSoftTangerine
                    isCyber && isCritical -> accent
                    else -> null
                }
                val railColor = when {
                    isPop && isCritical -> com.morningos.app.ui.theme.PopCoralPink
                    isPop && isHigh -> com.morningos.app.ui.theme.PopSoftTangerine
                    isCritical -> accent
                    isHigh -> accent.copy(alpha = 0.72f)
                    else -> Color.Transparent
                }
                val view = LocalView.current
                val triggerTaskToggle = {
                    when {
                        task.isCompleted -> MorningHaptics.uncheck(view)
                        prioEnum == TaskPriority.CRITICAL -> MorningHaptics.milestone(view)
                        prioEnum == TaskPriority.HIGH -> MorningHaptics.topOrHabitComplete(view)
                        prioEnum == TaskPriority.MEDIUM -> MorningHaptics.taskComplete(view)
                        else -> MorningHaptics.tick(view)
                    }
                    onToggleTask(task)
                }
                var confirmDelete by remember(task.id) { mutableStateOf(false) }

                EditorialCard(
                    modifier = Modifier.animateItem(),
                    containerColor = cardBg,
                    borderColor = cardBorder,
                    popLipTint = if (isPop && isCritical) com.morningos.app.ui.theme.PopCoralPink else null,
                    onClick = { expandedTaskId = if (expanded) null else task.id },
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (isCritical || isHigh) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .width(if (isCritical) 3.dp else 2.dp)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(railColor)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        MinimalCheckCircle(
                            checked = task.isCompleted,
                            accentColor = when {
                                isPop && isCritical -> com.morningos.app.ui.theme.PopCoralPink
                                isPop && isHigh -> com.morningos.app.ui.theme.PopSoftTangerine
                                isPop -> com.morningos.app.ui.theme.PopMint
                                isLow -> MorningTheme.colors.textMuted
                                else -> accent
                            },
                            size = if (isCritical || isHigh) 22.dp else 20.dp,
                            touchSize = 36.dp,
                            onToggle = triggerTaskToggle
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f).padding(top = 5.dp)) {
                            AnimatedStrikeText(
                                text = task.title,
                                struck = task.isCompleted,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    lineHeight = MaterialTheme.typography.titleMedium.fontSize * 1.3f,
                                    fontWeight = when {
                                        isCritical -> FontWeight.SemiBold
                                        isHigh -> FontWeight.Medium
                                        else -> FontWeight.Normal
                                    }
                                ),
                                activeColor = if (isLow) MorningTheme.colors.textPrimary.copy(alpha = 0.72f) else MorningTheme.colors.textPrimary
                            )
                            if ((isCritical || isHigh) && carried >= 1L) {
                                Text(
                                    text = "Carried ${carried}d",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (isPop) com.morningos.app.ui.theme.PopCoralPink else accent.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (!isLow && (prioEnum != TaskPriority.MEDIUM || isCyber)) {
                            Spacer(Modifier.width(6.dp))
                            Box(modifier = Modifier.padding(top = 7.dp)) {
                                PriorityBadge(priority = prioEnum)
                            }
                        }
                        if (task.dueEpochDay != state.todayEpochDay && carried == 0L) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = LocalDate.ofEpochDay(task.dueEpochDay).format(DateTimeFormatter.ofPattern("d MMM")),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MorningTheme.colors.textSecondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleTopThree(task) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = "Pin to Top 3",
                                tint = when {
                                    task.isTopThree && isPop -> PopPeriwinkle
                                    task.isTopThree -> accent
                                    else -> MorningTheme.colors.textMuted
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (expanded) {
                        Spacer(Modifier.height(12.dp))
                        HairlineDivider()
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (task.description.isNotBlank()) {
                                Text(task.description, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                            }
                            Text(
                                "Due: ${LocalDate.ofEpochDay(task.dueEpochDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))} · ${TaskRecurrence.entries.firstOrNull { it.name == task.recurrence }?.label ?: "One-time"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary
                            )
                            if (subtasks.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    subtasks.forEach { st ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MinimalCheckCircle(st.isCompleted, MorningTheme.colors.olive, size = 16.dp) {
                                                onToggleSubtask(st)
                                            }
                                            Text(
                                                st.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                textDecoration = if (st.isCompleted) TextDecoration.LineThrough else null,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { onDeleteSubtask(st) }, modifier = Modifier.size(40.dp)) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp), tint = MorningTheme.colors.textMuted)
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = newSubtaskText,
                                    onValueChange = { newSubtaskText = it },
                                    placeholder = { Text("Add subtask...", style = MaterialTheme.typography.bodyMedium) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                                OutlinedButton(
                                    onClick = {
                                        if (newSubtaskText.isNotBlank()) {
                                            onAddSubtask(task.id, newSubtaskText)
                                            newSubtaskText = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp)
                                ) { Text("Add", color = MorningTheme.colors.textPrimary, style = MaterialTheme.typography.labelLarge) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onEditTask(task) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MorningTheme.colors.textPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit", color = MorningTheme.colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { confirmDelete = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MorningTheme.colors.danger, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete", color = MorningTheme.colors.danger, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        containerColor = MorningTheme.colors.elevated,
                        title = { Text("Delete task?") },
                        text = { Text("This permanently removes \"${task.title}\" and its subtasks.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmDelete = false
                                onDeleteTask(task.id)
                            }) { Text("Delete", color = MorningTheme.colors.danger) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                        }
                    )
                }
            }
            if (quietLowTasks.isNotEmpty()) {
                item(key = "quiet_low_divider") {
                    val lowHeaderView = LocalView.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                MorningHaptics.tick(lowHeaderView)
                                lowExpanded = !lowExpanded
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "QUIET / LOW PRIORITY · ${quietLowTasks.size} ${if (lowExpanded) "▴" else "▾"}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MorningTheme.colors.textMuted,
                            maxLines = 1
                        )
                        ExpressiveDivider(modifier = Modifier.weight(1f))
                    }
                }
                if (lowExpanded) {
                    items(quietLowTasks, key = { it.id }) { task ->
                        val view = LocalView.current
                        EditorialCard(
                            modifier = Modifier.animateItem(),
                            onClick = { expandedTaskId = if (expandedTaskId == task.id) null else task.id },
                            contentPadding = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                MinimalCheckCircle(
                                    checked = task.isCompleted,
                                    accentColor = MorningTheme.colors.textMuted,
                                    size = 18.dp,
                                    touchSize = 34.dp,
                                    onToggle = {
                                        MorningHaptics.tick(view)
                                        onToggleTask(task)
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                AnimatedStrikeText(
                                    text = task.title,
                                    struck = task.isCompleted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    activeColor = MorningTheme.colors.textPrimary.copy(alpha = 0.72f),
                                    modifier = Modifier.weight(1f).padding(top = 6.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleTopThree(task) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.PushPin,
                                        contentDescription = "Pin to Top 3",
                                        tint = MorningTheme.colors.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MorningTheme.colors.elevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Filter tasks", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = {
                        showCompleted = true
                        priorityFilter = null
                        categoryFilter = null
                    }) { Text("Reset all", color = MorningTheme.colors.accent) }
                }
                Text("STATUS", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialChip("Show completed", selected = showCompleted) { showCompleted = true }
                    EditorialChip("Open only", selected = !showCompleted) { showCompleted = false }
                }
                Text("PRIORITY", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        EditorialChip(p.label, selected = priorityFilter == p) {
                            priorityFilter = if (priorityFilter == p) null else p
                        }
                    }
                }
                if (availableCategories.isNotEmpty()) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableCategories.forEach { cat ->
                            EditorialChip(cat, selected = categoryFilter == cat) {
                                categoryFilter = if (categoryFilter == cat) null else cat
                            }
                        }
                    }
                }
                MorphingActionButton(
                    text = "Apply filters",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showFilterSheet = false }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HabitsListContent(
    state: MorningOSUiState,
    onToggleHabit: (String, HabitCompletionStatus, String) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onCreateHabit: () -> Unit
) {
    var deleteCandidate by remember { mutableStateOf<HabitEntity?>(null) }
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val habitAccent = if (isPop) PopCoralPink else MorningTheme.colors.accent
    val pillShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(12.dp)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            EditorialCard(containerColor = MorningTheme.colors.surface, contentPadding = 14.dp) {
                Text(
                    "RECOVERY-ORIENTED CONSISTENCY",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPop) PopCoralPink else MorningTheme.colors.olive
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Missing one day won't erase progress. You have ${state.preferences.habitGraceDaysPerWeek} grace day${if (state.preferences.habitGraceDaysPerWeek == 1) "" else "s"} per week, plus intentional Rest Days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary
                )
            }
        }

        if (state.habits.isEmpty()) {
            item {
                ThemedEmptySlotCard(
                    label = "No habits yet",
                    subtitle = "Start with one tiny daily anchor",
                    actionLabel = "+ Create your first habit",
                    popAccentColor = PopCoralPink,
                    onClick = onCreateHabit
                )
            }
        } else {
            items(state.habits, key = { it.id }) { habit ->
                val stats = state.habitStatsMap[habit.id]
                val todayEntry = state.habitCompletions.firstOrNull {
                    it.habitId == habit.id && it.epochDay == state.todayEpochDay
                }
                val isDone = todayEntry?.status == HabitCompletionStatus.COMPLETED.name
                val isRest = todayEntry?.status == HabitCompletionStatus.REST_DAY.name
                val scheduleLabel = remember(habit.scheduleType, habit.daysOfWeekMask, habit.targetPerWeek) {
                    when (habit.scheduleType) {
                        HabitScheduleType.WEEKLY.name -> "${habit.targetPerWeek}× / week"
                        HabitScheduleType.SELECTED_DAYS.name -> {
                            if (habit.daysOfWeekMask == 0b0011111) {
                                "Weekdays"
                            } else {
                                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                                val picked = days.filterIndexed { i, _ -> (habit.daysOfWeekMask and (1 shl i)) != 0 }
                                if (picked.size == 7) "Every day" else picked.joinToString(", ")
                            }
                        }
                        else -> "Every day"
                    }
                }
                val subtitleText = if (habit.category.isNotBlank()) "${habit.category} · $scheduleLabel" else scheduleLabel

                EditorialCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalCheckCircle(
                            checked = isDone,
                            accentColor = habitAccent,
                            touchSize = 36.dp,
                            onToggle = { onToggleHabit(habit.id, HabitCompletionStatus.COMPLETED, "") }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onEditHabit(habit) }
                        ) {
                            Text(
                                habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MorningTheme.colors.textPrimary,
                                maxLines = 2
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onEditHabit(habit) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit habit",
                                tint = MorningTheme.colors.textMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = { deleteCandidate = habit }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete habit",
                                tint = MorningTheme.colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val badgeShape = if (isCyber) CutCornerShape(4.dp) else RoundedCornerShape(999.dp)
                            Surface(
                                shape = badgeShape,
                                color = if (isPop) PopCoralPink.copy(alpha = 0.2f) else MorningTheme.colors.oliveSoft,
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "${stats?.currentStreak ?: 0}d streak",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = if (isPop) PopCoralPink else MorningTheme.colors.olive,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Surface(
                                shape = badgeShape,
                                color = MorningTheme.colors.surface,
                                border = BorderStroke(1.dp, MorningTheme.colors.border),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "7d: ${stats?.last7DaysCompletionPct ?: 0}%",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MorningTheme.colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    onToggleHabit(habit.id, HabitCompletionStatus.REST_DAY, "Intentional recovery")
                                },
                                shape = badgeShape,
                                color = when {
                                    isRest && isPop -> PopCoralPink
                                    isRest -> MorningTheme.colors.amberSoft
                                    else -> MorningTheme.colors.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isRest && isPop -> OnAccentCharcoal
                                        isRest -> MorningTheme.colors.amber.copy(alpha = 0.55f)
                                        else -> MorningTheme.colors.border
                                    }
                                ),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = if (isRest) "Resting" else "Rest day",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isRest) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isRest && isPop -> OnAccentCharcoal
                                            isRest -> MorningTheme.colors.amber
                                            else -> MorningTheme.colors.textSecondary
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (stats != null) {
                        Spacer(Modifier.height(10.dp))
                        ConsistencyHeatmap(
                            cells = stats.heatmap28Days,
                            columns = 7,
                            completedColor = habitAccent,
                            showWeekdayHeaders = true,
                            todayIndex = stats.heatmap28Days.lastIndex
                        )
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Delete habit?", color = MorningTheme.colors.textPrimary) },
            text = {
                Text(
                    "\"${target.name}\" and its streak history will be permanently removed.",
                    color = MorningTheme.colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(target.id)
                    deleteCandidate = null
                }) {
                    Text("Delete", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = MorningTheme.colors.textSecondary)
                }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MorningProtocolContent(
    state: MorningOSUiState,
    onToggleStep: (String) -> Unit,
    onSkipStep: (String) -> Unit,
    onUndoSkip: (String) -> Unit,
    onEditStep: (MorningStepEntity) -> Unit,
    onMoveStep: (String, Int) -> Unit,
    onDeleteStep: (MorningStepEntity) -> Unit,
    onToggleNoIg: (Boolean) -> Unit,
    onAddStep: () -> Unit
) {
    val doneCount = state.morningCompletionsToday.size
    val skippedCount = state.morningSkippedToday.count { id -> state.morningSteps.any { it.id == id } && !state.morningCompletionsToday.contains(id) }
    val totalCount = state.morningSteps.size
    var deleteCandidate by remember { mutableStateOf<MorningStepEntity?>(null) }

    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val stepAccent = if (isPop) PopSoftTangerine else MorningTheme.colors.accent
    val pillShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(12.dp)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            EditorialCard {
                Text("ROUTINE PROGRESS", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (skippedCount > 0) "$doneCount of $totalCount done · $skippedCount skipped" else "$doneCount of $totalCount steps done",
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = MorningTheme.colors.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                AnimatedProgressBar(progress = state.morningProgressFraction, color = stepAccent)
            }
        }

        item {
            val noIgOn = state.preferences.noInstagramBeforeFirstWin
            val morningUnlocked = doneCount > 0
            val firstWinSubtitle = when {
                !noIgOn -> "Off — Instagram isn't paused before your first win."
                morningUnlocked -> "Unlocked for today — you finished $doneCount morning step${if (doneCount == 1) "" else "s"}."
                state.firstWinCompletedToday -> "Unlocked for today — earned from a completed task or focus session."
                else -> "Pauses Instagram until you complete a morning step, task, or focus session (skipped steps don't unlock)."
            }
            EditorialCard(
                containerColor = when {
                    noIgOn && state.firstWinCompletedToday && isPop -> PopSoftTangerine.copy(alpha = 0.16f)
                    noIgOn && state.firstWinCompletedToday -> MorningTheme.colors.oliveSoft
                    else -> MorningTheme.colors.surface
                }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("No Instagram Before First Win", style = MaterialTheme.typography.titleMedium, color = MorningTheme.colors.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            firstWinSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = noIgOn,
                        onCheckedChange = onToggleNoIg,
                        colors = morningSwitchColors()
                    )
                }
            }
        }

        if (state.morningSteps.isEmpty()) {
            item {
                ThemedEmptySlotCard(
                    label = "No morning steps yet",
                    subtitle = "Build a short, repeatable sequence",
                    actionLabel = "+ Add your first step",
                    popAccentColor = PopSoftTangerine,
                    onClick = onAddStep
                )
            }
        } else {
            itemsIndexed(state.morningSteps, key = { _, step -> step.id }) { index, step ->
                val checked = state.morningCompletionsToday.contains(step.id)
                val skipped = !checked && state.morningSkippedToday.contains(step.id)
                var showSkipMenu by remember(step.id) { mutableStateOf(false) }
                val view = LocalView.current

                Box {
                    EditorialCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onToggleStep(step.id) },
                                    onLongClick = {
                                        MorningHaptics.tick(view)
                                        showSkipMenu = true
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (skipped) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RemoveCircleOutline,
                                        contentDescription = "Skipped today",
                                        tint = Color(0xFF7A7872),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                MinimalCheckCircle(
                                    checked = checked,
                                    accentColor = stepAccent,
                                    touchSize = 34.dp
                                ) {
                                    onToggleStep(step.id)
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onEditStep(step) }
                            ) {
                                Text(
                                    step.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        checked -> MorningTheme.colors.textMuted
                                        skipped -> MorningTheme.colors.textSecondary.copy(alpha = 0.65f)
                                        else -> MorningTheme.colors.textPrimary
                                    },
                                    textDecoration = if (checked) TextDecoration.LineThrough else null,
                                    maxLines = 2
                                )
                                if (skipped) {
                                    Text(
                                        "Skipped today",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MorningTheme.colors.textMuted
                                    )
                                } else if (step.estimatedMinutes > 0) {
                                    Text(
                                        "${step.estimatedMinutes} min",
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = MorningTheme.colors.textSecondary
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveStep(step.id, -1) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.KeyboardArrowUp,
                                            contentDescription = "Move up",
                                            tint = if (index > 0) MorningTheme.colors.textMuted else MorningTheme.colors.textMuted.copy(alpha = 0.25f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveStep(step.id, 1) },
                                        enabled = index < state.morningSteps.lastIndex,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            tint = if (index < state.morningSteps.lastIndex) MorningTheme.colors.textMuted else MorningTheme.colors.textMuted.copy(alpha = 0.25f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(onClick = { onEditStep(step) }, modifier = Modifier.size(28.dp)) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Edit step",
                                            tint = MorningTheme.colors.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(onClick = { deleteCandidate = step }, modifier = Modifier.size(28.dp)) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove step",
                                            tint = MorningTheme.colors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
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
                                    onUndoSkip(step.id)
                                }
                            )
                        } else if (!checked) {
                            DropdownMenuItem(
                                text = { Text("Skip today") },
                                onClick = {
                                    showSkipMenu = false
                                    onSkipStep(step.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Remove morning step?", color = MorningTheme.colors.textPrimary) },
            text = {
                Text(
                    "\"${target.title}\" will be removed from your Morning Protocol.",
                    color = MorningTheme.colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteStep(target)
                    deleteCandidate = null
                }) {
                    Text("Remove", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = MorningTheme.colors.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    existing: TaskEntity?,
    initialTitle: String? = null,
    todayEpochDay: Long,
    topThreeCount: Int = 0,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, TaskPriority, String, Int, Boolean, TaskRecurrence) -> Unit
) {
    var title by remember(existing?.id, initialTitle) { mutableStateOf(existing?.title ?: initialTitle.orEmpty()) }
    var desc by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var priority by remember(existing?.id) { mutableStateOf(TaskPriority.entries.firstOrNull { it.name == existing?.priority } ?: TaskPriority.MEDIUM) }
    var recurrence by remember(existing?.id) { mutableStateOf(TaskRecurrence.entries.firstOrNull { it.name == existing?.recurrence } ?: TaskRecurrence.NONE) }
    var isTopThree by remember(existing?.id) { mutableStateOf(existing?.isTopThree ?: false) }
    var dueOffset by remember(existing?.id) { mutableIntStateOf(((existing?.dueEpochDay ?: todayEpochDay) - todayEpochDay).toInt()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MorningTheme.colors.elevated) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (existing == null) "New task" else "Edit task", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Text("DUE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Today", 1 to "Tomorrow", 7 to "+1 wk").forEach { (d, lbl) ->
                        EditorialChip(lbl, selected = dueOffset == d) { dueOffset = d }
                    }
                }
                Text("PRIORITY", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                PrioritySelectorRow(
                    selected = priority,
                    onSelect = { chosen ->
                        priority = chosen
                        if (chosen == TaskPriority.CRITICAL && dueOffset == 0 && !isTopThree && topThreeCount < 3) {
                            isTopThree = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (priority == TaskPriority.CRITICAL && dueOffset == 0 && topThreeCount < 3 && !isTopThree) {
                    Surface(
                        onClick = { isTopThree = true },
                        shape = RoundedCornerShape(8.dp),
                        color = MorningTheme.colors.accentSoft
                    ) {
                        Text(
                            text = "Suggested: Pin to Today's Top 3 (${topThreeCount}/3 used)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MorningTheme.colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Text("REPEAT", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskRecurrence.entries.forEach { r ->
                        val shortLabel = when (r) {
                            TaskRecurrence.NONE -> "Once"
                            TaskRecurrence.DAILY -> "Daily"
                            TaskRecurrence.WEEKDAYS -> "Wkdays"
                            TaskRecurrence.WEEKLY -> "Weekly"
                        }
                        val isSel = recurrence == r
                        Surface(
                            onClick = { recurrence = r },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) MorningTheme.colors.accent else MorningTheme.colors.surface,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    ),
                                    color = if (isSel) OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = isTopThree,
                        onCheckedChange = { isTopThree = it },
                        colors = morningSwitchColors()
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Pin to Three Most Important Tasks", style = MaterialTheme.typography.bodyMedium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                title,
                                desc,
                                todayEpochDay + dueOffset,
                                priority,
                                existing?.category?.ifBlank { "General" } ?: "General",
                                existing?.estimatedMinutes ?: 0,
                                isTopThree,
                                recurrence
                            )
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MorningTheme.colors.accent,
                            contentColor = OnAccentCharcoal,
                            disabledContainerColor = MorningTheme.colors.surface,
                            disabledContentColor = MorningTheme.colors.textMuted
                        )
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun HabitEditorDialog(
    existing: HabitEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, HabitScheduleType, Int, Int) -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val habitAccent = if (isPop) PopCoralPink else MorningTheme.colors.accent
    val dialogShape = if (isCyber) CutCornerShape(10.dp) else RoundedCornerShape(22.dp)
    val pillShape = if (isCyber) CutCornerShape(5.dp) else RoundedCornerShape(10.dp)
    val btnShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(12.dp)

    // Map existing habit into 3 simple modes: 0 = Every day, 1 = Weekdays, 2 = Pick days
    val initialMode = remember(existing?.id) {
        when {
            existing == null -> 0
            existing.scheduleType == HabitScheduleType.SELECTED_DAYS.name && existing.daysOfWeekMask == 0b0011111 -> 1
            existing.scheduleType == HabitScheduleType.SELECTED_DAYS.name -> 2
            existing.scheduleType == HabitScheduleType.WEEKLY.name -> 2
            else -> 0
        }
    }

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category.orEmpty()) }
    var scheduleMode by remember(existing?.id) { mutableIntStateOf(initialMode) }
    var mask by remember(existing?.id) {
        mutableIntStateOf(
            when {
                existing == null -> 0b1111111
                existing.daysOfWeekMask != 0 -> existing.daysOfWeekMask
                else -> 0b1111111
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = dialogShape,
            color = MorningTheme.colors.elevated,
            border = if (isPop) BorderStroke(1.5.dp, if (MorningTheme.colors.isDark) Color(0xFF38363F) else OnAccentCharcoal)
            else if (isCyber) BorderStroke(1.dp, MorningTheme.colors.border)
            else null
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "New habit" else "Edit habit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MorningTheme.colors.textPrimary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    placeholder = { Text("Reading, Stretching, No late scrolling") },
                    singleLine = true,
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "SCHEDULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textSecondary
                    )
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Every day", "Weekdays", "Pick days").forEachIndexed { idx, label ->
                                val selected = scheduleMode == idx
                                Surface(
                                    onClick = {
                                        scheduleMode = idx
                                        if (idx == 0) mask = 0b1111111
                                        else if (idx == 1) mask = 0b0011111
                                    },
                                    shape = pillShape,
                                    color = if (selected) habitAccent else MorningTheme.colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected && isPop -> OnAccentCharcoal
                                            selected -> habitAccent
                                            else -> MorningTheme.colors.border
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (scheduleMode == 2) {
                        Spacer(Modifier.height(2.dp))
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, lbl ->
                                    val bit = 1 shl idx
                                    val on = (mask and bit) != 0
                                    Surface(
                                        onClick = {
                                            val next = mask xor bit
                                            if (next != 0) mask = next
                                        },
                                        shape = pillShape,
                                        color = if (on) habitAccent else MorningTheme.colors.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                on && isPop -> OnAccentCharcoal
                                                on -> habitAccent
                                                else -> MorningTheme.colors.border
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (on) OnAccentCharcoal else MorningTheme.colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Tag or area (optional)") },
                        placeholder = { Text("Health, Focus, Mind") },
                        singleLine = true,
                        shape = btnShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Health", "Focus", "Mind").forEach { tag ->
                                val selected = category.equals(tag, ignoreCase = true)
                                Surface(
                                    onClick = { category = if (selected) "" else tag },
                                    shape = pillShape,
                                    color = if (selected) habitAccent.copy(alpha = 0.22f) else MorningTheme.colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) habitAccent else MorningTheme.colors.border
                                    ),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) habitAccent else MorningTheme.colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = btnShape) {
                        Text("Cancel", color = MorningTheme.colors.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val type = if (scheduleMode == 0) HabitScheduleType.DAILY else HabitScheduleType.SELECTED_DAYS
                            val finalMask = when (scheduleMode) {
                                0 -> 0b1111111
                                1 -> 0b0011111
                                else -> if (mask == 0) 0b1111111 else mask
                            }
                            val targetCount = Integer.bitCount(finalMask).coerceIn(1, 7)
                            onSave(
                                name.trim(),
                                existing?.description.orEmpty(),
                                category.trim(),
                                type,
                                finalMask,
                                targetCount
                            )
                        },
                        enabled = name.isNotBlank(),
                        shape = btnShape,
                        border = if (isPop && name.isNotBlank()) BorderStroke(1.5.dp, OnAccentCharcoal) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = habitAccent,
                            contentColor = OnAccentCharcoal,
                            disabledContainerColor = MorningTheme.colors.surface,
                            disabledContentColor = MorningTheme.colors.textMuted
                        )
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun MorningStepDialog(
    existing: MorningStepEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val stepAccent = if (isPop) PopSoftTangerine else MorningTheme.colors.accent
    val dialogShape = if (isCyber) CutCornerShape(10.dp) else RoundedCornerShape(22.dp)
    val pillShape = if (isCyber) CutCornerShape(5.dp) else RoundedCornerShape(10.dp)
    val btnShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(12.dp)

    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var mins by remember(existing?.id) {
        mutableStateOf(
            if (existing != null && existing.estimatedMinutes > 0) existing.estimatedMinutes.toString() else ""
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = dialogShape,
            color = MorningTheme.colors.elevated,
            border = if (isPop) BorderStroke(1.5.dp, if (MorningTheme.colors.isDark) Color(0xFF38363F) else OnAccentCharcoal)
            else if (isCyber) BorderStroke(1.dp, MorningTheme.colors.border)
            else null
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "New morning step" else "Edit morning step",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MorningTheme.colors.textPrimary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Step name") },
                    placeholder = { Text("Drink water, Sunlight walk, Stretch") },
                    singleLine = true,
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "DURATION (OPTIONAL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textSecondary
                    )
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(2, 5, 10, 15).forEach { preset ->
                                val selected = mins == preset.toString()
                                Surface(
                                    onClick = { mins = if (selected) "" else preset.toString() },
                                    shape = pillShape,
                                    color = if (selected) stepAccent else MorningTheme.colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected && isPop -> OnAccentCharcoal
                                            selected -> stepAccent
                                            else -> MorningTheme.colors.border
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${preset}m",
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) OnAccentCharcoal else MorningTheme.colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { mins = it.filter(Char::isDigit).take(3) },
                        label = { Text("Custom minutes (blank for no timer)") },
                        singleLine = true,
                        shape = btnShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = btnShape) {
                        Text("Cancel", color = MorningTheme.colors.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(title.trim(), mins.toIntOrNull()?.coerceIn(0, 180) ?: 0) },
                        enabled = title.isNotBlank(),
                        shape = btnShape,
                        border = if (isPop && title.isNotBlank()) BorderStroke(1.5.dp, OnAccentCharcoal) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = stepAccent,
                            contentColor = OnAccentCharcoal,
                            disabledContainerColor = MorningTheme.colors.surface,
                            disabledContentColor = MorningTheme.colors.textMuted
                        )
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun IdeasListContent(
    ideas: List<IdeaEntity>,
    onAddIdeaClick: () -> Unit,
    onPromoteToTask: (IdeaEntity) -> Unit,
    onMoveToJournal: (IdeaEntity) -> Unit,
    onDeleteIdea: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    val donePrefs = remember(context) {
        context.getSharedPreferences("livin_idea_done_prefs", android.content.Context.MODE_PRIVATE)
    }
    var doneIdeaIds by remember {
        mutableStateOf(donePrefs.getStringSet("done_idea_ids", emptySet())?.toSet().orEmpty())
    }
    val toggleIdeaDone: (IdeaEntity) -> Unit = { target ->
        val next = doneIdeaIds.toMutableSet()
        val nowDone = if (target.id in next) {
            next.remove(target.id)
            false
        } else {
            next.add(target.id)
            true
        }
        if (nowDone) MorningHaptics.taskComplete(view) else MorningHaptics.uncheck(view)
        doneIdeaIds = next
        donePrefs.edit().putStringSet("done_idea_ids", next).apply()
    }

    var search by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<IdeaEntity?>(null) }

    val filtered = remember(ideas, search, doneIdeaIds) {
        val matching = if (search.isBlank()) ideas
        else ideas.filter {
            it.text.contains(search, ignoreCase = true) ||
                it.tag.contains(search, ignoreCase = true)
        }
        // Keep active ideas at the top and crossed-off ideas gently parked at the bottom
        val active = matching.filter { it.id !in doneIdeaIds }
        val done = matching.filter { it.id in doneIdeaIds }
        active + done
    }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("d MMM · h:mm a")
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val isCyber = MorningTheme.isCyber
            val fieldShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(14.dp)

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ideas or tags...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = fieldShape
            )
        }

        if (filtered.isEmpty()) {
            item {
                ThemedEmptySlotCard(
                    label = if (search.isBlank()) "No captured ideas yet" else "No matching ideas",
                    subtitle = if (search.isBlank()) "Park stray thoughts before they interrupt focus" else "Try a different keyword or tag",
                    actionLabel = "+ Capture idea",
                    popAccentColor = PopMint,
                    onClick = onAddIdeaClick
                )
            }
        } else {
            items(filtered, key = { it.id }) { idea ->
                val tsText = remember(idea.createdAt) {
                    Instant.ofEpochMilli(idea.createdAt)
                        .atZone(ZoneId.systemDefault())
                        .format(timeFormatter)
                }
                val isDone = idea.id in doneIdeaIds
                val alreadyPromoted = !idea.promotedTaskId.isNullOrBlank()
                val alreadyJournaled = !idea.movedToJournalId.isNullOrBlank()

                val isPop = MorningTheme.isPop
                val isCyber = MorningTheme.isCyber
                val popPalette = remember {
                    listOf(
                        com.morningos.app.ui.theme.PopButterYellow,
                        com.morningos.app.ui.theme.PopMint,
                        com.morningos.app.ui.theme.PopCoralPink,
                        com.morningos.app.ui.theme.PopSoftTangerine
                    )
                }
                val noteBg = if (isPop) popPalette[(idea.id.hashCode().let { if (it < 0) -it else it }) % popPalette.size] else MorningTheme.colors.elevated
                val noteMetaColor = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal.copy(alpha = 0.72f) else MorningTheme.colors.textMuted
                val noteInk = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.textPrimary
                val checkAccent = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.accent
                val cardAlpha by animateFloatAsState(
                    targetValue = if (isDone) 0.62f else 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                    label = "idea_done_alpha"
                )

                Box(
                    modifier = Modifier
                        .animateItem(
                            placementSpec = androidx.compose.animation.core.spring(
                                dampingRatio = 0.85f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessVeryLow
                            )
                        )
                        .graphicsLayer { alpha = cardAlpha }
                ) {
                    EditorialCard(
                        containerColor = noteBg,
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tsText.uppercase(),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = noteMetaColor
                            )
                            if (idea.tag.isNotBlank()) {
                                StatusPill(
                                    text = idea.tag,
                                    backgroundColor = if (isPop) androidx.compose.ui.graphics.Color(0xFFFFFFFF).copy(alpha = 0.7f) else MorningTheme.colors.accentSoft,
                                    contentColor = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.accent
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { toggleIdeaDone(idea) },
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.morningos.app.ui.components.ExpressiveCheckButton(
                                checked = isDone,
                                visualSize = 20.dp,
                                touchSize = 28.dp,
                                accentColor = checkAccent,
                                interactive = true,
                                onToggle = { toggleIdeaDone(idea) },
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            com.morningos.app.ui.components.AnimatedStrikeText(
                                text = idea.text,
                                struck = isDone,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = if (isCyber) com.morningos.app.ui.theme.JetBrainsMono else MaterialTheme.typography.bodyLarge.fontFamily
                                ),
                                activeColor = noteInk,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HairlineDivider()
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val actionBtnShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(10.dp)
                            OutlinedButton(
                                onClick = { onPromoteToTask(idea) },
                                enabled = !alreadyPromoted,
                                shape = actionBtnShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text(
                                    text = if (alreadyPromoted) "Promoted" else "To task",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else if (alreadyPromoted) MorningTheme.colors.textMuted else MorningTheme.colors.textPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = { onMoveToJournal(idea) },
                                shape = actionBtnShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text(
                                    text = if (alreadyJournaled) "Open journal" else "To journal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.textPrimary
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = { deleteCandidate = idea },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete idea",
                                    tint = if (isPop) com.morningos.app.ui.theme.OnAccentCharcoal.copy(alpha = 0.78f) else MorningTheme.colors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Delete this idea?") },
            text = { Text("This removes the idea from your workspace permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    if (target.id in doneIdeaIds) {
                        val cleaned = doneIdeaIds - target.id
                        doneIdeaIds = cleaned
                        donePrefs.edit().putStringSet("done_idea_ids", cleaned).apply()
                    }
                    onDeleteIdea(target.id)
                    deleteCandidate = null
                }) { Text("Delete", color = MorningTheme.colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun IdeaEditorDialog(
    onDismiss: () -> Unit,
    onSave: (text: String, tag: String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MorningTheme.colors.elevated) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Capture idea", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Write a thought, question, or spark...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Tag (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancel", color = MorningTheme.colors.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(text.trim(), tag.trim()) },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MorningTheme.colors.accent,
                            contentColor = MorningTheme.colors.onAccent
                        )
                    ) { Text("Save") }
                }
            }
        }
    }
}
