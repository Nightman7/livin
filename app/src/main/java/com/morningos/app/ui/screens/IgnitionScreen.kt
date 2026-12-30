package com.morningos.app.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.morningos.app.data.local.FrictionTag
import com.morningos.app.data.local.IgnitionCompletionState
import com.morningos.app.data.local.IgnitionOutcome
import com.morningos.app.data.local.IgnitionRecordEntity
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.ProgressRing
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.theme.EditorialSerif
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.tabular
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class IgnitionSummaryStats(
    val totalRecords: Int,
    val validDenominator: Int,
    val breakthroughCount: Int,
    val breakthroughRatePct: Int?, // null when validDenominator == 0
    val mostCommonFriction: FrictionTag?
)

/**
 * Pure, unit-testable summary calculator for Ignition Reset History.
 * - Breakthrough rate explicitly excludes ABANDONED records from the denominator.
 * - Most common friction tag excludes skipped (null) tags.
 */
object IgnitionStatsCalculator {
    fun summarize(records: List<IgnitionRecordEntity>): IgnitionSummaryStats {
        val valid = records.filter {
            it.completionState == IgnitionCompletionState.COMPLETED.name ||
                it.completionState == IgnitionCompletionState.HANDED_OFF.name
        }
        val breakthroughs = valid.count {
            it.outcome == IgnitionOutcome.BROKE_THROUGH.name ||
                it.outcome == IgnitionOutcome.CONTINUED_TO_FOCUS.name
        }
        val ratePct = if (valid.isNotEmpty()) ((breakthroughs * 100) / valid.size) else null
        val topTag = records.mapNotNull { rec ->
            rec.frictionTag?.let { name -> FrictionTag.entries.firstOrNull { it.name == name } }
        }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

        return IgnitionSummaryStats(
            totalRecords = records.size,
            validDenominator = valid.size,
            breakthroughCount = breakthroughs,
            breakthroughRatePct = ratePct,
            mostCommonFriction = topTag
        )
    }
}

/**
 * Lightweight persisted runtime snapshot so an active Ignition countdown survives
 * app backgrounding and process recreation without duplicating records.
 */
object IgnitionRuntimeState {
    private const val PREF = "morningos_ignition_runtime"

    data class ActiveSession(
        val id: String,
        val avoidedTask: String,
        val linkedTaskId: String?,
        val frictionTag: String?,
        val tinyStep: String,
        val plannedSeconds: Int,
        val startedAtMs: Long,
        val endsAtMs: Long
    )

    fun save(context: Context, session: ActiveSession) {
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("id", session.id)
            .putString("avoidedTask", session.avoidedTask)
            .putString("linkedTaskId", session.linkedTaskId)
            .putString("frictionTag", session.frictionTag)
            .putString("tinyStep", session.tinyStep)
            .putInt("plannedSeconds", session.plannedSeconds)
            .putLong("startedAtMs", session.startedAtMs)
            .putLong("endsAtMs", session.endsAtMs)
            .commit()
    }

    fun load(context: Context): ActiveSession? {
        val sp = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val id = sp.getString("id", null) ?: return null
        val step = sp.getString("tinyStep", null) ?: return null
        return ActiveSession(
            id = id,
            avoidedTask = sp.getString("avoidedTask", "") ?: "",
            linkedTaskId = sp.getString("linkedTaskId", null),
            frictionTag = sp.getString("frictionTag", null),
            tinyStep = step,
            plannedSeconds = sp.getInt("plannedSeconds", 120),
            startedAtMs = sp.getLong("startedAtMs", System.currentTimeMillis()),
            endsAtMs = sp.getLong("endsAtMs", System.currentTimeMillis() + 120_000L)
        )
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().commit()
    }
}

private enum class IgnitionPhase { STEP_1, STEP_2, RUNNING, CHECK_IN, HISTORY }

/**
 * Friction-breaking Ignition workflow (completely distinct from Deep Work / Pomodoro).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IgnitionExperienceDialog(
    openTasks: List<TaskEntity>,
    historyRecords: List<IgnitionRecordEntity>,
    onDismiss: () -> Unit,
    onSaveRecord: (IgnitionRecordEntity) -> Unit,
    onHandoffToFocus: (linkedTask: TaskEntity?, avoidedTitle: String, tinyStep: String, recordId: String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    val restored = remember { IgnitionRuntimeState.load(context) }

    var phase by remember { mutableStateOf(if (restored != null) IgnitionPhase.RUNNING else IgnitionPhase.STEP_1) }
    var avoidedText by remember { mutableStateOf(restored?.avoidedTask ?: "") }
    var selectedTask by remember {
        mutableStateOf(
            restored?.linkedTaskId?.let { id -> openTasks.firstOrNull { it.id == id } }
                ?: openTasks.sortedWith(
                    compareByDescending<TaskEntity> {
                        when (it.priority) {
                            "CRITICAL" -> 5
                            "HIGH" -> 3
                            "MEDIUM" -> 2
                            else -> 1
                        }
                    }.thenByDescending { it.isTopThree }
                        .thenBy { it.dueEpochDay }
                ).firstOrNull()
        )
    }
    var selectedFriction by remember {
        mutableStateOf(restored?.frictionTag?.let { name -> FrictionTag.entries.firstOrNull { it.name == name } })
    }
    var tinyStep by remember { mutableStateOf(restored?.tinyStep ?: "") }
    var durationIdx by remember { mutableIntStateOf(if ((restored?.plannedSeconds ?: 120) >= 300) 1 else 0) } // 0=2m, 1=5m
    var activeSessionId by remember { mutableStateOf(restored?.id ?: "") }
    var startedAtMs by remember { mutableLongStateOf(restored?.startedAtMs ?: 0L) }
    var endsAtMs by remember { mutableLongStateOf(restored?.endsAtMs ?: 0L) }
    var plannedSeconds by remember { mutableIntStateOf(restored?.plannedSeconds ?: 120) }
    var remainingSeconds by remember { mutableIntStateOf(120) }
    var finalizeGuard by remember { mutableStateOf(false) } // Prevents duplicate record saves from rapid taps
    var rollingHandoffRequested by remember { mutableStateOf(false) }

    // Accurate wall-clock countdown surviving backgrounding
    LaunchedEffect(phase, endsAtMs) {
        if (phase == IgnitionPhase.RUNNING) {
            while (phase == IgnitionPhase.RUNNING) {
                val rem = (((endsAtMs - System.currentTimeMillis()) + 999L) / 1000L).toInt().coerceAtLeast(0)
                remainingSeconds = rem
                if (rem <= 0) {
                    MorningHaptics.confirm(view)
                    // Do NOT infer breakthrough just because timer reached zero — move to Outcome Check-in!
                    phase = IgnitionPhase.CHECK_IN
                    break
                }
                delay(250L)
            }
        }
    }

    fun actualElapsedSeconds(): Int {
        if (startedAtMs <= 0L) return 0
        return ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceIn(0, plannedSeconds + 3600)
    }

    fun startIgnition() {
        val id = UUID.randomUUID().toString()
        val planned = if (durationIdx == 0) 120 else 300
        val now = System.currentTimeMillis()
        val end = now + planned * 1000L
        val cleanAvoid = avoidedText.trim().ifBlank { selectedTask?.title ?: "Untitled resistance" }
        val cleanStep = tinyStep.trim().ifBlank { "Just open it and look for 2 minutes" }

        activeSessionId = id
        avoidedText = cleanAvoid
        tinyStep = cleanStep
        plannedSeconds = planned
        startedAtMs = now
        endsAtMs = end
        remainingSeconds = planned
        finalizeGuard = false
        rollingHandoffRequested = false

        IgnitionRuntimeState.save(
            context,
            IgnitionRuntimeState.ActiveSession(
                id = id,
                avoidedTask = cleanAvoid,
                linkedTaskId = selectedTask?.id,
                frictionTag = selectedFriction?.name,
                tinyStep = cleanStep,
                plannedSeconds = planned,
                startedAtMs = now,
                endsAtMs = end
            )
        )
        MorningHaptics.confirm(view)
        phase = IgnitionPhase.RUNNING
    }

    fun recordOutcome(outcome: IgnitionOutcome?, completionState: IgnitionCompletionState, launchFocusAfter: Boolean = false) {
        if (finalizeGuard) return
        finalizeGuard = true
        val recId = activeSessionId.ifBlank { UUID.randomUUID().toString() }
        val rec = IgnitionRecordEntity(
            id = recId,
            timestamp = startedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            avoidedTask = avoidedText.trim().ifBlank { "Untitled resistance" },
            linkedTaskId = selectedTask?.id,
            frictionTag = selectedFriction?.name,
            tinyStep = tinyStep.trim(),
            plannedDurationSec = plannedSeconds,
            actualDurationSec = actualElapsedSeconds(),
            outcome = outcome?.name,
            completionState = completionState.name
        )
        onSaveRecord(rec)
        IgnitionRuntimeState.clear(context)
        if (launchFocusAfter) {
            onHandoffToFocus(selectedTask, avoidedText.trim(), tinyStep.trim(), recId)
        }
        onDismiss()
    }

    fun abandonAndClose() {
        if (phase == IgnitionPhase.RUNNING && activeSessionId.isNotBlank()) {
            recordOutcome(null, IgnitionCompletionState.ABANDONED, false)
        } else {
            IgnitionRuntimeState.clear(context)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { abandonAndClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        BackHandler {
            when (phase) {
                IgnitionPhase.HISTORY -> phase = IgnitionPhase.STEP_1
                IgnitionPhase.STEP_2 -> phase = IgnitionPhase.STEP_1
                IgnitionPhase.RUNNING -> abandonAndClose()
                IgnitionPhase.CHECK_IN -> recordOutcome(IgnitionOutcome.STILL_STUCK, IgnitionCompletionState.ABANDONED)
                IgnitionPhase.STEP_1 -> onDismiss()
            }
        }

        // Full-screen calm Ignition surface
        if (phase == IgnitionPhase.RUNNING) {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            val progress = if (plannedSeconds > 0) 1f - (remainingSeconds.toFloat() / plannedSeconds) else 0f
            val pulse by rememberInfiniteTransition(label = "ignitionPulse").animateFloat(
                initialValue = 1f,
                targetValue = 1.035f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulseVal"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MorningTheme.colors.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "IGNITION · BREAKING FRICTION",
                            style = MaterialTheme.typography.labelMedium,
                            color = MorningTheme.colors.accent
                        )
                        IconButton(onClick = { abandonAndClose() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Leave reset", tint = MorningTheme.colors.textSecondary)
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(28.dp)
                    ) {
                        Text(
                            text = tinyStep,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = MorningTheme.displayFont,
                                fontSize = 30.sp,
                                lineHeight = 36.sp
                            ),
                            color = MorningTheme.colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        Box(
                            modifier = Modifier.scale(pulse),
                            contentAlignment = Alignment.Center
                        ) {
                            @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                            androidx.compose.material3.CircularWavyProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.size(204.dp),
                                color = MorningTheme.colors.accent,
                                trackColor = MorningTheme.colors.track,
                                stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = with(androidx.compose.ui.platform.LocalDensity.current) { 9.dp.toPx() },
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                ),
                                trackStroke = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = with(androidx.compose.ui.platform.LocalDensity.current) { 9.dp.toPx() },
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                            )
                            com.morningos.app.ui.components.RollingTimerText(
                                text = "%02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.headlineMedium.tabular().copy(fontSize = 32.sp),
                                color = MorningTheme.colors.textPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                MorningHaptics.confirm(view)
                                rollingHandoffRequested = true
                                phase = IgnitionPhase.CHECK_IN
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MorningTheme.colors.accent,
                                contentColor = OnAccentCharcoal
                            )
                        ) {
                            Text("I'm rolling → Keep going", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                MorningHaptics.tick(view)
                                rollingHandoffRequested = false
                                phase = IgnitionPhase.CHECK_IN
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("Done for now", color = MorningTheme.colors.textPrimary)
                        }
                    }
                }
            }
            return@Dialog
        }

        // Reset Log History view
        if (phase == IgnitionPhase.HISTORY) {
            ResetHistoryFullScreen(
                records = historyRecords,
                onBack = { phase = IgnitionPhase.STEP_1 }
            )
            return@Dialog
        }

        // Steps 1, 2, and Outcome Check-in
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MorningTheme.colors.background.copy(alpha = 0.7f))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MorningTheme.colors.elevated,
                border = if (MorningTheme.colors.isAmoled) BorderStroke(1.dp, MorningTheme.colors.border) else null
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with History button at top-right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            when (phase) {
                                IgnitionPhase.STEP_1 -> "IGNITION · STEP 1 OF 2"
                                IgnitionPhase.STEP_2 -> "IGNITION · STEP 2 OF 2"
                                else -> "OUTCOME CHECK-IN"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MorningTheme.colors.accent
                        )
                        if (phase == IgnitionPhase.STEP_1) {
                            TextButton(onClick = { phase = IgnitionPhase.HISTORY }) {
                                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MorningTheme.colors.accent)
                                Spacer(Modifier.width(4.dp))
                                Text("History", color = MorningTheme.colors.accent, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    when (phase) {
                        IgnitionPhase.STEP_1 -> {
                            Text("What are you avoiding?", style = MaterialTheme.typography.headlineLarge, color = MorningTheme.colors.textPrimary)
                            Text("Name the friction plainly. No judgement.", style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textSecondary)

                            OutlinedTextField(
                                value = avoidedText,
                                onValueChange = {
                                    avoidedText = it
                                    if (selectedTask != null && it != selectedTask?.title) selectedTask = null
                                },
                                placeholder = { Text("e.g. Opening chapter 4, replying to email...") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp)
                            )

                            if (openTasks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    openTasks.take(5).forEach { task ->
                                        EditorialChip(
                                            label = task.title.take(22),
                                            selected = selectedTask?.id == task.id,
                                            onClick = {
                                                selectedTask = task
                                                avoidedText = task.title
                                            }
                                        )
                                    }
                                }
                            }

                            Text("WHAT'S THE FRICTION? (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FrictionTag.entries.forEach { tag ->
                                    EditorialChip(
                                        label = tag.label,
                                        selected = selectedFriction == tag,
                                        onClick = {
                                            MorningHaptics.tick(view)
                                            selectedFriction = if (selectedFriction == tag) null else tag
                                        }
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Close", color = MorningTheme.colors.textSecondary)
                                }
                                Button(
                                    onClick = { phase = IgnitionPhase.STEP_2 },
                                    enabled = avoidedText.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = OnAccentCharcoal)
                                ) { Text("Next", fontWeight = FontWeight.SemiBold) }
                            }
                        }

                        IgnitionPhase.STEP_2 -> {
                            Text("What is the smallest 2-minute step?", style = MaterialTheme.typography.headlineLarge, color = MorningTheme.colors.textPrimary)
                            Text("Make it physically tiny so your brain stops resisting.", style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textSecondary)

                            OutlinedTextField(
                                value = tinyStep,
                                onValueChange = { tinyStep = it },
                                placeholder = { Text("e.g. Just open the file") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp)
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Just open the file", "Write 1 bullet", "Clear my desk").forEach { suggestion ->
                                    EditorialChip(
                                        label = suggestion,
                                        selected = tinyStep == suggestion,
                                        onClick = {
                                            MorningHaptics.tick(view)
                                            tinyStep = suggestion
                                        }
                                    )
                                }
                            }

                            Text("DURATION", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
                            ConnectedSegmentedControl(
                                options = listOf("2m", "5m"),
                                selectedIndex = durationIdx,
                                onSelect = {
                                    MorningHaptics.tick(view)
                                    durationIdx = it
                                }
                            )

                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { phase = IgnitionPhase.STEP_1 }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text("Back", color = MorningTheme.colors.textSecondary)
                                }
                                Button(
                                    onClick = { startIgnition() },
                                    enabled = tinyStep.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = OnAccentCharcoal)
                                ) { Text("Ignite", fontWeight = FontWeight.SemiBold) }
                            }
                        }

                        IgnitionPhase.CHECK_IN -> {
                            Text("How did that go?", style = MaterialTheme.typography.headlineLarge, color = MorningTheme.colors.textPrimary)
                            Text(
                                if (rollingHandoffRequested) "Want to hand this momentum into Deep Work, or log your outcome?"
                                else "Be honest — either outcome gives useful insight into what triggers resistance.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MorningTheme.colors.textSecondary
                            )

                            Button(
                                onClick = {
                                    MorningHaptics.confirm(view)
                                    recordOutcome(IgnitionOutcome.CONTINUED_TO_FOCUS, IgnitionCompletionState.HANDED_OFF, launchFocusAfter = true)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = OnAccentCharcoal)
                            ) {
                                Text("Continued to Focus (start Deep Work)", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    MorningHaptics.confirm(view)
                                    recordOutcome(IgnitionOutcome.BROKE_THROUGH, IgnitionCompletionState.COMPLETED, launchFocusAfter = false)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Broke through", color = MorningTheme.colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    recordOutcome(IgnitionOutcome.STILL_STUCK, IgnitionCompletionState.COMPLETED, launchFocusAfter = false)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Still stuck", color = MorningTheme.colors.textSecondary)
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResetHistoryFullScreen(
    records: List<IgnitionRecordEntity>,
    onBack: () -> Unit
) {
    var outcomeFilter by remember { mutableStateOf<IgnitionOutcome?>(null) }
    var frictionFilter by remember { mutableStateOf<FrictionTag?>(null) }

    val stats = remember(records) { IgnitionStatsCalculator.summarize(records) }
    val filtered = remember(records, outcomeFilter, frictionFilter) {
        records.filter { rec ->
            (outcomeFilter == null || rec.outcome == outcomeFilter?.name) &&
                (frictionFilter == null || rec.frictionTag == frictionFilter?.name)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MorningTheme.colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Reset Log", style = MaterialTheme.typography.headlineMedium, color = MorningTheme.colors.textPrimary)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary metrics derived from actual stored attempts
            item {
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BREAKTHROUGH RATE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stats.breakthroughRatePct?.let { "$it%" } ?: "—",
                                style = MaterialTheme.typography.headlineLarge.tabular(),
                                color = MorningTheme.colors.accent
                            )
                            Text(
                                text = if (stats.validDenominator > 0) "${stats.breakthroughCount} of ${stats.validDenominator} completed"
                                else "Excludes abandoned",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TOP FRICTION", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stats.mostCommonFriction?.label ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = MorningTheme.colors.textPrimary
                            )
                            Text(
                                text = "${stats.totalRecords} total attempt${if (stats.totalRecords == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (records.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IgnitionOutcome.entries.forEach { o ->
                            EditorialChip(
                                label = o.label,
                                selected = outcomeFilter == o,
                                onClick = { outcomeFilter = if (outcomeFilter == o) null else o }
                            )
                        }
                        FrictionTag.entries.forEach { f ->
                            EditorialChip(
                                label = f.label,
                                selected = frictionFilter == f,
                                onClick = { frictionFilter = if (frictionFilter == f) null else f }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EditorialCard(containerColor = MorningTheme.colors.surface) {
                        Text(
                            if (records.isEmpty()) "No resets logged yet. Whenever you feel stuck, tap Stuck? Reset on Today."
                            else "No resets match the active filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorningTheme.colors.textSecondary
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    val timeStr = remember(rec.timestamp) {
                        Instant.ofEpochMilli(rec.timestamp).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                    }
                    val outcomeLabel = IgnitionOutcome.entries.firstOrNull { it.name == rec.outcome }?.label
                        ?: IgnitionCompletionState.entries.firstOrNull { it.name == rec.completionState }?.label
                        ?: rec.completionState
                    val frictionLabel = rec.frictionTag?.let { name -> FrictionTag.entries.firstOrNull { it.name == name }?.label }
                    val isBreakthrough = rec.outcome == IgnitionOutcome.BROKE_THROUGH.name ||
                        rec.outcome == IgnitionOutcome.CONTINUED_TO_FOCUS.name

                    EditorialCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(timeStr, style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
                            StatusPill(
                                text = outcomeLabel,
                                backgroundColor = if (isBreakthrough) MorningTheme.colors.accentSoft else MorningTheme.colors.surface,
                                contentColor = if (isBreakthrough) MorningTheme.colors.accent else MorningTheme.colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(rec.avoidedTask, style = MaterialTheme.typography.titleMedium, color = MorningTheme.colors.textPrimary)
                        Text("Step: ${rec.tinyStep}", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${(rec.actualDurationSec / 60)}m ${rec.actualDurationSec % 60}s",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MorningTheme.colors.textMuted
                            )
                            if (frictionLabel != null) {
                                Text("· $frictionLabel", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
