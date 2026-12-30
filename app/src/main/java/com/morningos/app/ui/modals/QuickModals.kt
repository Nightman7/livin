package com.morningos.app.ui.modals

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.data.prefs.DashboardModule
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.PrioritySelectorRow
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.morningSwitchColors
import com.morningos.app.ui.theme.tabular
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Upgraded Quick Capture modal — strictly `Task | Idea` (Reminder removed).
 * Preserves form state when switching between Task and Idea.
 */
@Composable
fun QuickCaptureDialog(
    todayEpochDay: Long = AnalyticsEngine.todayEpochDay(),
    initialMode: Int = 0,
    onDismiss: () -> Unit,
    onSaveTask: (title: String, priority: TaskPriority, dueEpochDay: Long, reminderMinutes: Int?, estimatedMinutes: Int) -> Unit,
    onSaveIdea: (text: String, tag: String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    var mode by remember(initialMode) { mutableIntStateOf(initialMode) } // 0 = Task, 1 = Idea
    // Task state (preserved across tab switch)
    var taskTitle by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var scheduleChoice by remember { mutableIntStateOf(0) } // 0=Today, 1=Tomorrow, 2=Custom
    var customDueDay by remember { mutableLongStateOf(todayEpochDay) }
    var pickedTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var durationMinutes by remember { mutableIntStateOf(30) }

    // Idea state (preserved across tab switch)
    var ideaText by remember { mutableStateOf("") }
    var ideaTag by remember { mutableStateOf("") }

    val canSave = if (mode == 0) taskTitle.isNotBlank() else ideaText.isNotBlank()

    fun openDateTimePicker() {
        val initialDate = LocalDate.ofEpochDay(customDueDay)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                customDueDay = LocalDate.of(year, month + 1, dayOfMonth).toEpochDay()
                val nowTime = LocalTime.now()
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        pickedTimeMinutes = hour * 60 + minute
                        scheduleChoice = 2
                    },
                    pickedTimeMinutes?.div(60) ?: nowTime.hour,
                    pickedTimeMinutes?.rem(60) ?: nowTime.minute,
                    false
                ).show()
                scheduleChoice = 2
            },
            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MorningTheme.colors.elevated,
            tonalElevation = 0.dp,
            border = if (MorningTheme.colors.isAmoled) BorderStroke(1.dp, MorningTheme.colors.border) else null
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "QUICK CAPTURE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MorningTheme.colors.accent
                )
                ConnectedSegmentedControl(
                    options = listOf("Task", "Idea"),
                    selectedIndex = mode,
                    onSelect = {
                        MorningHaptics.tick(view)
                        mode = it
                    }
                )

                if (mode == 0) {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        placeholder = { Text("What needs doing?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text("PRIORITY", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    PrioritySelectorRow(
                        selected = priority,
                        onSelect = {
                            MorningHaptics.tick(view)
                            priority = it
                        }
                    )

                    Text("SCHEDULE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val customLabel = if (scheduleChoice == 2) {
                            val d = LocalDate.ofEpochDay(customDueDay).format(DateTimeFormatter.ofPattern("d MMM"))
                            val t = pickedTimeMinutes?.let { " · ${AnalyticsEngine.formatClockMinutes(it)}" }.orEmpty()
                            "$d$t"
                        } else "Pick time"

                        EditorialChip(
                            label = "Today",
                            selected = scheduleChoice == 0,
                            onClick = {
                                scheduleChoice = 0
                                customDueDay = todayEpochDay
                                pickedTimeMinutes = null
                            }
                        )
                        EditorialChip(
                            label = "Tomorrow",
                            selected = scheduleChoice == 1,
                            onClick = {
                                scheduleChoice = 1
                                customDueDay = todayEpochDay + 1L
                                pickedTimeMinutes = null
                            }
                        )
                        Surface(
                            onClick = { openDateTimePicker() },
                            shape = RoundedCornerShape(12.dp),
                            color = if (scheduleChoice == 2) MorningTheme.colors.accent else MorningTheme.colors.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (scheduleChoice == 2) OnAccentCharcoal else MorningTheme.colors.textSecondary
                                )
                                Text(
                                    customLabel,
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = if (scheduleChoice == 2) OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = ideaText,
                        onValueChange = { ideaText = it },
                        placeholder = { Text("Capture a thought, draft, or insight...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = ideaTag,
                        onValueChange = { ideaTag = it.take(24) },
                        placeholder = { Text("Optional tag (e.g. Project, Writing)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = MorningTheme.colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            if (mode == 0 && taskTitle.isNotBlank()) {
                                MorningHaptics.confirm(view)
                                val due = when (scheduleChoice) {
                                    1 -> todayEpochDay + 1L
                                    2 -> customDueDay
                                    else -> todayEpochDay
                                }
                                onSaveTask(
                                    taskTitle.trim(),
                                    priority,
                                    due,
                                    if (scheduleChoice == 2) pickedTimeMinutes else null,
                                    0
                                )
                                onDismiss()
                            } else if (mode == 1 && ideaText.isNotBlank()) {
                                MorningHaptics.confirm(view)
                                onSaveIdea(ideaText.trim(), ideaTag.trim())
                                onDismiss()
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MorningTheme.colors.accent,
                            contentColor = OnAccentCharcoal
                        )
                    ) {
                        Text(if (mode == 0) "Add task" else "Save idea", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScrollTaxDialog(
    appName: String = "Instagram",
    minutesOver: Int = 0,
    onDismiss: () -> Unit,
    onSubmit: (ScrollTaxReason, String) -> Unit
) {
    var selected by remember { mutableStateOf<ScrollTaxReason?>(null) }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MorningTheme.colors.elevated
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("THE SCROLL TAX", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                Spacer(Modifier.height(6.dp))
                Text("What were you looking for?", style = MaterialTheme.typography.headlineMedium, color = MorningTheme.colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (minutesOver > 0) "$appName is ${minutesOver}m over your limit today."
                    else "Naming the trigger helps catch autopilot loops.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MorningTheme.colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScrollTaxReason.entries.forEach { reason ->
                        EditorialChip(
                            label = reason.label,
                            selected = selected == reason,
                            selectedColor = MorningTheme.colors.accent,
                            selectedTextColor = OnAccentCharcoal,
                            onClick = { selected = reason }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional context") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Button(
                        onClick = {
                            val r = selected ?: return@Button
                            onSubmit(r, note.trim())
                            onDismiss()
                        },
                        enabled = selected != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MorningTheme.colors.accent,
                            contentColor = OnAccentCharcoal
                        )
                    ) { Text("Log tax", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

/**
 * Upgraded Customise Today modal supporting:
 * - Long-press drag-to-reorder using Icons.Rounded.DragHandle
 * - Accessible Up/Down move buttons
 * - Visibility switches (never toggled while dragging)
 * - Cancel discards changes; Save layout persists exact order + visibility
 */
@Composable
fun DashboardCustomizeDialog(
    currentOrderedIds: List<String>,
    currentVisibleIds: List<String>,
    onDismiss: () -> Unit,
    onSave: (orderedIds: List<String>, visibleIds: List<String>) -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val allIds = remember { DashboardModule.entries.map { it.id } }
    val moduleById = remember { DashboardModule.entries.associateBy { it.id } }

    val orderedIds = remember {
        mutableStateListOf<String>().apply {
            addAll((currentOrderedIds.filter { it in allIds } + allIds).distinct())
        }
    }
    val visibleSet = remember {
        mutableStateListOf<String>().apply {
            addAll(currentVisibleIds.filter { it in allIds }.ifEmpty { listOf(allIds.first()) })
        }
    }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(density) { 58.dp.toPx() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MorningTheme.colors.elevated,
            border = if (MorningTheme.colors.isAmoled) BorderStroke(1.dp, MorningTheme.colors.border) else null
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("CUSTOMISE TODAY", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                Text("Reorder & toggle sections", style = MaterialTheme.typography.titleLarge, color = MorningTheme.colors.textPrimary)
                Text(
                    "Long-press the handle to drag, or use the arrows.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    orderedIds.forEachIndexed { idx, modId ->
                        val mod = moduleById[modId] ?: return@forEachIndexed
                        val isVisible = visibleSet.contains(modId)
                        val isDragging = draggingId == modId

                        if (idx > 0 && !isDragging) HairlineDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier
                                            .shadow(6.dp, RoundedCornerShape(12.dp))
                                            .background(MorningTheme.colors.surfaceHigh, RoundedCornerShape(12.dp))
                                    } else Modifier
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Drag handle
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .pointerInput(modId) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                MorningHaptics.tick(view)
                                                draggingId = modId
                                                dragOffsetY = 0f
                                            },
                                            onDragEnd = {
                                                draggingId = null
                                                dragOffsetY = 0f
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetY += dragAmount.y
                                                val currentIndex = orderedIds.indexOf(modId)
                                                if (dragOffsetY > rowHeightPx * 0.75f && currentIndex < orderedIds.lastIndex) {
                                                    orderedIds.removeAt(currentIndex)
                                                    orderedIds.add(currentIndex + 1, modId)
                                                    dragOffsetY -= rowHeightPx
                                                    MorningHaptics.tick(view)
                                                } else if (dragOffsetY < -rowHeightPx * 0.75f && currentIndex > 0) {
                                                    orderedIds.removeAt(currentIndex)
                                                    orderedIds.add(currentIndex - 1, modId)
                                                    dragOffsetY += rowHeightPx
                                                    MorningHaptics.tick(view)
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DragHandle,
                                    contentDescription = "Reorder ${mod.label}",
                                    tint = if (isDragging) MorningTheme.colors.accent else MorningTheme.colors.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = mod.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isVisible) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            // Accessible precision up/down controls
                            Column {
                                IconButton(
                                    onClick = {
                                        val i = orderedIds.indexOf(modId)
                                        if (i > 0) {
                                            orderedIds.removeAt(i)
                                            orderedIds.add(i - 1, modId)
                                            MorningHaptics.tick(view)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.KeyboardArrowUp,
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (idx > 0) MorningTheme.colors.textSecondary else MorningTheme.colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val i = orderedIds.indexOf(modId)
                                        if (i in 0 until orderedIds.lastIndex) {
                                            orderedIds.removeAt(i)
                                            orderedIds.add(i + 1, modId)
                                            MorningHaptics.tick(view)
                                        }
                                    },
                                    enabled = idx < orderedIds.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (idx < orderedIds.lastIndex) MorningTheme.colors.textSecondary else MorningTheme.colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                            }

                            Spacer(Modifier.width(4.dp))
                            Switch(
                                checked = isVisible,
                                enabled = draggingId == null,
                                onCheckedChange = { checked ->
                                    if (checked && !visibleSet.contains(modId)) {
                                        visibleSet.add(modId)
                                    } else if (!checked && visibleSet.size > 1) {
                                        visibleSet.remove(modId)
                                    }
                                },
                                colors = morningSwitchColors()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel", color = MorningTheme.colors.textSecondary) }
                    Button(
                        onClick = {
                            MorningHaptics.confirm(view)
                            onSave(orderedIds.toList(), visibleSet.toList())
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MorningTheme.colors.accent,
                            contentColor = OnAccentCharcoal
                        )
                    ) { Text("Save layout", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
