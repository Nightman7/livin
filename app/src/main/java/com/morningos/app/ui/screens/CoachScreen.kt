package com.morningos.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.EntranceFadeSlide
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MarkdownText
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.ProgressiveTopScrim
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.components.TypingDotsIndicator
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.morningSwitchColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CoachScreen(
    state: MorningOSUiState,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onQuickResetGeminiModel: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopRequest: () -> Unit = {},
    onUpdateAiPrivacy: (tasks: Boolean, focus: Boolean, mood: Boolean, journal: Boolean) -> Unit = { _, _, _, _ -> },
    onClearHistory: () -> Unit,
    autoSendPrompt: String? = null,
    onConsumeAutoSendPrompt: () -> Unit = {}
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var input by remember { mutableStateOf("") }
    var showContextSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(autoSendPrompt) {
        val prompt = autoSendPrompt
        if (!prompt.isNullOrBlank()) {
            onConsumeAutoSendPrompt()
            onSendMessage(prompt)
        }
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4
        }
    }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    // Dismiss-only keyboard behavior on user scroll: NEVER opens a closed keyboard on swipe!
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && imeBottomPx > 0) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    val starterPrompts = remember {
        listOf(
            "I wasted three hours today.",
            "Help me plan tomorrow.",
            "I have an exam in five days.",
            "Why have I been inconsistent this week?",
            "I keep opening Instagram whenever I study."
        )
    }

    // Check whether user is already near the bottom so auto-scroll never fights manual reading
    val isNearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }

    // Smooth auto-scroll when new messages arrive or coach starts replying
    LaunchedEffect(state.chatMessages.size, state.isCoachLoading) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0 && isNearBottom) {
            listState.animateScrollToItem(total - 1)
        }
    }

    // Theme-aware floating composer palette matching spec
    val composerBg = when {
        MorningTheme.colors.isAmoled -> Color(0xFF161614)
        MorningTheme.colors.isDark -> Color(0xFF1F1E1A)
        else -> MorningTheme.colors.elevated
    }
    val composerBorder = when {
        MorningTheme.colors.isAmoled -> Color(0xFF262522)
        MorningTheme.colors.isDark -> Color(0xFF2E2D28)
        else -> MorningTheme.colors.border
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean editorial header — NO raw model identifier!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Personal Coach", style = MaterialTheme.typography.headlineMedium, color = MorningTheme.colors.textPrimary)
                    Text(
                        if (state.preferences.aiShareJournal) "Approved stats · Journal opted in"
                        else "Approved stats · Journal private",
                        style = MaterialTheme.typography.bodySmall,
                        color = MorningTheme.colors.textSecondary
                    )
                }
                if (state.chatMessages.isNotEmpty()) {
                    IconButton(onClick = { showClearConfirm = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear chat", tint = MorningTheme.colors.textSecondary)
                    }
                }
            }

            if (!state.aiApiKeyConfigured) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    EditorialCard(contentPadding = 20.dp) {
                        Text("AI SETUP", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                        Spacer(Modifier.height(8.dp))
                        Text("Connect your coach", style = MaterialTheme.typography.headlineLarge, color = MorningTheme.colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Connect your own Gemini, OpenAI, or Mistral API key in Settings. Livin never bundles keys or fabricates responses, and keys are stored encrypted on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorningTheme.colors.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        StatusPill("Journal private by default", MorningTheme.colors.oliveSoft, MorningTheme.colors.olive)
                        Spacer(Modifier.height(18.dp))
                        MorphingActionButton(
                            text = "Open AI Settings",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenAiSettings
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Text("Continue offline", color = MorningTheme.colors.textPrimary)
                        }
                    }
                }
                return@Box
            }

            // Message transcript — dismiss-only keyboard on drag, smooth progressive fade top/bottom
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.chatMessages.isEmpty()) {
                        item(key = "starter_prompts") {
                            EntranceFadeSlide {
                                EditorialCard(containerColor = MorningTheme.colors.surface) {
                                    Text("Try asking directly:", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        starterPrompts.forEach { prompt ->
                                            EditorialChip(prompt, selected = false) {
                                                MorningHaptics.tick(view)
                                                onSendMessage(prompt)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(state.chatMessages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        val isError = msg.role == "error"
                        EntranceFadeSlide {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                EditorialCard(
                                    modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.96f),
                                    containerColor = when {
                                        isUser -> MorningTheme.colors.surfaceHigh
                                        isError -> MorningTheme.colors.dangerSoft
                                        else -> MorningTheme.colors.elevated
                                    },
                                    borderColor = if (isError) MorningTheme.colors.danger.copy(alpha = 0.45f) else null,
                                    contentPadding = 14.dp
                                ) {
                                    if (isError) {
                                        Text("COULD NOT GET REPLY", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.danger)
                                        Spacer(Modifier.height(4.dp))
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textPrimary)
                                        Spacer(Modifier.height(10.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            EditorialChip("AI Settings", selected = true, onClick = onOpenAiSettings)
                                            EditorialChip("Refresh models", selected = false, onClick = onQuickResetGeminiModel)
                                        }
                                    } else if (isUser) {
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = MorningTheme.colors.textPrimary)
                                    } else {
                                        MarkdownText(
                                            markdown = msg.content,
                                            color = MorningTheme.colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isCoachLoading) {
                        item(key = "typing_indicator") {
                            EditorialCard(
                                modifier = Modifier.fillMaxWidth(0.55f),
                                containerColor = MorningTheme.colors.surface,
                                contentPadding = 12.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                                    androidx.compose.material3.LoadingIndicator(
                                        color = MorningTheme.colors.accent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text("Thinking", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                                }
                            }
                        }
                    }
                }

                ProgressiveTopScrim(
                    scrolled = isScrolled,
                    canvasColor = MorningTheme.colors.background,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .height(24.dp)
                )
                // Soft non-touch-intercepting gradient fade behind the docked composer
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to MorningTheme.colors.background
                            )
                        )
                )
            }

            // Single coherent bottom-docked container owning navigationBars UNION ime (zero double-padding!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MorningTheme.colors.background)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Floating Material 3 Expressive pill composer (RoundedCornerShape(28.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ),
                    shape = MorningTheme.shapes.composer,
                    color = composerBg,
                    border = BorderStroke(1.dp, composerBorder),
                    tonalElevation = 0.dp,
                    shadowElevation = if (MorningTheme.colors.isAmoled || MorningTheme.isCyber) 0.dp else 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Leading + button opening context & privacy bottom sheet
                        IconButton(
                            onClick = {
                                MorningHaptics.tick(view)
                                showContextSheet = true
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Context and privacy settings",
                                tint = MorningTheme.colors.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Borderless multiline BasicTextField expanding smoothly up to 5 visible lines
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp, max = 124.dp)
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    text = "Ask your coach...",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                    color = MorningTheme.colors.textMuted
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    color = MorningTheme.colors.textPrimary
                                ),
                                cursorBrush = SolidColor(MorningTheme.colors.accent),
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.width(4.dp))

                        // Expressive Send / Stop button with damped spring shape morph
                        val canSend = input.isNotBlank() && !state.isCoachLoading
                        val btnInteraction = remember { MutableInteractionSource() }
                        val pressed by btnInteraction.collectIsPressedAsState()
                        val corner by animateDpAsState(
                            targetValue = if (pressed || state.isCoachLoading) 14.dp else 21.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                            label = "sendMorph"
                        )
                        val btnBg by animateColorAsState(
                            targetValue = when {
                                state.isCoachLoading -> MorningTheme.colors.surfaceHigh
                                canSend -> MorningTheme.colors.accent
                                else -> MorningTheme.colors.surface
                            },
                            animationSpec = tween(160),
                            label = "sendBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = when {
                                state.isCoachLoading -> MorningTheme.colors.textPrimary
                                canSend -> OnAccentCharcoal
                                else -> MorningTheme.colors.textMuted
                            },
                            animationSpec = tween(160),
                            label = "sendFg"
                        )

                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                onClick = {
                                    if (state.isCoachLoading) {
                                        MorningHaptics.tick(view)
                                        onStopRequest()
                                    } else if (input.isNotBlank()) {
                                        val txt = input.trim()
                                        MorningHaptics.tick(view)
                                        onSendMessage(txt)
                                        input = ""
                                    }
                                },
                                enabled = canSend || state.isCoachLoading,
                                interactionSource = btnInteraction,
                                modifier = Modifier.size(42.dp),
                                shape = RoundedCornerShape(corner),
                                color = btnBg
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isCoachLoading) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                                        contentDescription = if (state.isCoachLoading) "Stop generating" else "Send message",
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContextSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showContextSheet = false },
            sheetState = sheetState,
            containerColor = MorningTheme.colors.elevated
        ) {
            val prefs = state.preferences
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("COACH CONTEXT & PRIVACY", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.accent)
                Text(
                    "Choose which local stats your Coach can see when answering. Journal entries remain private unless you explicitly opt in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary
                )
                ContextToggleRow(
                    title = "Tasks, habits & morning routine",
                    subtitle = "Top 3 priorities, completion counts, streaks",
                    checked = prefs.aiShareTasksHabits,
                    onCheckedChange = { onUpdateAiPrivacy(it, prefs.aiShareFocusWellbeing, prefs.aiShareMood, prefs.aiShareJournal) }
                )
                HairlineDivider()
                ContextToggleRow(
                    title = "Focus & digital wellbeing",
                    subtitle = "Focus totals, Instagram usage, Scroll Tax reasons",
                    checked = prefs.aiShareFocusWellbeing,
                    onCheckedChange = { onUpdateAiPrivacy(prefs.aiShareTasksHabits, it, prefs.aiShareMood, prefs.aiShareJournal) }
                )
                HairlineDivider()
                ContextToggleRow(
                    title = "Mood & energy",
                    subtitle = "Today's mood, energy, and stress scores",
                    checked = prefs.aiShareMood,
                    onCheckedChange = { onUpdateAiPrivacy(prefs.aiShareTasksHabits, prefs.aiShareFocusWellbeing, it, prefs.aiShareJournal) }
                )
                HairlineDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MorningTheme.colors.olive)
                            Text("Share latest journal excerpt", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            if (prefs.aiShareJournal) "Opted in — shares up to 400 characters of latest entry"
                            else "Private — journal text is never sent",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (prefs.aiShareJournal) MorningTheme.colors.amber else MorningTheme.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = prefs.aiShareJournal,
                        onCheckedChange = { onUpdateAiPrivacy(prefs.aiShareTasksHabits, prefs.aiShareFocusWellbeing, prefs.aiShareMood, it) },
                        colors = morningSwitchColors(checkedTrack = MorningTheme.colors.amber)
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Clear conversation?") },
            text = { Text("This deletes your saved Personal Coach chat history from this device. Your tasks, habits, and journal entries are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onClearHistory()
                }) {
                    Text("Clear", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = MorningTheme.colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ContextToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = morningSwitchColors()
        )
    }
}
