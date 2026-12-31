package com.morningos.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.morningos.app.data.prefs.AiProviderType
import com.morningos.app.data.prefs.AppIconStyle
import com.morningos.app.data.remote.AiCoachClient
import com.morningos.app.data.remote.DiscoveredModel
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.ExpressiveDivider
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.AppStyle
import com.morningos.app.ui.theme.DividerStyle
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.ThemeMode
import com.morningos.app.ui.theme.morningSwitchColors
import com.morningos.app.ui.theme.styledEyebrow
import com.morningos.app.ui.theme.tabular
import com.morningos.app.wellbeing.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MorningOSUiState,
    discoveredModels: List<DiscoveredModel>,
    isDiscoveringModels: Boolean,
    modelDiscoveryError: String?,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateAppStyle: (AppStyle) -> Unit = {},
    onUpdateWidgetTheme: (com.morningos.app.data.prefs.WidgetTheme) -> Unit = {},
    onUpdateDividerStyle: (DividerStyle) -> Unit = {},
    onUpdateAccentColor: (AccentColorOption) -> Unit,
    onUpdateAppIconStyle: (AppIconStyle) -> Unit = {},
    onUpdateHapticsEnabled: (Boolean) -> Unit = {},
    onUpdateFocusGoal: (Int) -> Unit,
    onUpdateSocialLimit: (Int) -> Unit,
    onUpdateDefaultBreak: (Int) -> Unit,
    onUpdateVibrate: (Boolean) -> Unit,
    onUpdateNoIgFirstWin: (Boolean) -> Unit,
    onUpdateBlockReelsOnly: (Boolean) -> Unit,
    onUpdateBlockFullOnLimit: (Boolean) -> Unit,
    onUpdateUpiSafeGuard: (Boolean) -> Unit = {},
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateSmartReminders: (Boolean) -> Unit,
    onUpdateWellbeingAlerts: (Boolean) -> Unit,
    onUpdateHabitGrace: (Int) -> Unit,
    onDiscoverModels: (newKey: String, baseUrl: String) -> Unit,
    onSaveAndTestAi: (AiProviderType, String, String, String, Int, String, (Boolean) -> Unit) -> Unit,
    onClearAiKey: () -> Unit,
    onUpdateAiPrivacy: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSignInSupabase: (String, String, String, String) -> Unit,
    onSignUpSupabase: (String, String, String, String) -> Unit,
    onSyncNow: () -> Unit,
    onSignOutSupabase: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onWipeAllData: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = state.preferences

    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var focusGoalInput by remember(prefs.dailyFocusGoalMinutes) { mutableStateOf(prefs.dailyFocusGoalMinutes.toString()) }
    var socialLimitInput by remember(prefs.dailySocialLimitMinutes) { mutableStateOf(prefs.dailySocialLimitMinutes.toString()) }

    // Consumer-facing AI configuration state
    var selectedProvider by remember(prefs.aiProvider) { mutableStateOf(prefs.aiProvider) }
    var aiBaseUrl by remember(prefs.aiBaseUrl) { mutableStateOf(prefs.aiBaseUrl) }
    var aiModel by remember(prefs.aiModel) { mutableStateOf(prefs.aiModel) }
    var aiFallbackModel by remember(prefs.aiFallbackModel) { mutableStateOf(prefs.aiFallbackModel) }
    var aiTimeout by remember(prefs.aiTimeoutSeconds) { mutableFloatStateOf(prefs.aiTimeoutSeconds.toFloat()) }
    var aiApiKeyInput by remember { mutableStateOf("") }
    var showApiKeyText by remember { mutableStateOf(false) }
    var editingExistingKey by remember { mutableStateOf(false) }
    var showRemoveKeyConfirm by remember { mutableStateOf(false) }
    var showAdvancedAi by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var customModelDraft by remember { mutableStateOf("") }
    var dirtyAfterSuccess by remember { mutableStateOf(true) }

    var sbUrl by remember(prefs.supabaseUrl) { mutableStateOf(prefs.supabaseUrl) }
    var sbAnonKey by remember { mutableStateOf("") }
    var sbEmail by remember(prefs.supabaseEmail) { mutableStateOf(prefs.supabaseEmail) }
    var sbPassword by remember { mutableStateOf("") }

    var showWipeConfirm by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }.isSuccess
                }
                backupStatus = if (ok) "Backup exported successfully." else "Could not write backup file."
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    onImportJson(raw)
                    backupStatus = "Import started — newer local edits are protected."
                } else {
                    backupStatus = "Could not read selected file."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MorningTheme.colors.background)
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
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MorningTheme.colors.textPrimary)
            Spacer(Modifier.weight(1f))
            StatusPill("v1.18.3", MorningTheme.colors.surface, MorningTheme.colors.textSecondary)
            Spacer(Modifier.width(12.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Profile, Theme (System/Light/Dark/AMOLED), Interface Style (Editorial/Cyber) & 12 Curated Accent Swatches
            item {
                EditorialCard {
                    SectionHeader("Profile & Appearance")
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("First name (for greeting)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { onUpdateName(nameInput) }, shape = MorningTheme.shapes.input) {
                            Text("Save", color = MorningTheme.colors.textPrimary)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(styledEyebrow("Theme"), style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    ConnectedSegmentedControl(
                        options = ThemeMode.entries.map { it.label },
                        selectedIndex = prefs.themeMode.ordinal,
                        onSelect = {
                            MorningHaptics.tick(view)
                            onUpdateTheme(ThemeMode.entries[it])
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(styledEyebrow("Interface Style"), style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    ConnectedSegmentedControl(
                        options = AppStyle.entries.map { it.label },
                        selectedIndex = prefs.appStyle.ordinal,
                        onSelect = {
                            MorningHaptics.tick(view)
                            onUpdateAppStyle(AppStyle.entries[it])
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = prefs.appStyle.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MorningTheme.colors.textSecondary
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(styledEyebrow("Widget Theme"), style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    ConnectedSegmentedControl(
                        options = com.morningos.app.data.prefs.WidgetTheme.entries.map { it.label },
                        selectedIndex = prefs.widgetTheme.ordinal,
                        onSelect = {
                            MorningHaptics.tick(view)
                            onUpdateWidgetTheme(com.morningos.app.data.prefs.WidgetTheme.entries[it])
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Haptic Feedback",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MorningTheme.colors.textPrimary
                            )
                            Text(
                                text = "Tactile pops when completing tasks, habits & milestones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                        Switch(
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = {
                                onUpdateHapticsEnabled(it)
                                if (it) MorningHaptics.taskComplete(view)
                            },
                            colors = morningSwitchColors()
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(styledEyebrow("Accent Color · ${prefs.accentColor.label}"), style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentColorOption.entries.chunked(6).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                rowItems.forEach { opt ->
                                    val selected = prefs.accentColor == opt
                                    val swatch = if (MorningTheme.colors.isDark) opt.darkAccent else opt.lightAccent
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                MorningHaptics.tick(view)
                                                onUpdateAccentColor(opt)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .then(
                                                    if (selected) Modifier.border(2.5.dp, MorningTheme.colors.textPrimary, CircleShape)
                                                    else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(Icons.Outlined.Check, contentDescription = opt.label, tint = OnAccentCharcoal, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(14.dp))
                    Text("APP ICONS", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppIconStyle.entries.forEach { style ->
                            val sel = prefs.appIconStyle == style
                            Surface(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    onUpdateAppIconStyle(style)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) MorningTheme.colors.accentSoft else MorningTheme.colors.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MorningTheme.colors.textPrimary
                                    )
                                    if (sel) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "Selected",
                                            tint = MorningTheme.colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. REDESIGNED CONSUMER-FACING AI CONFIGURATION (Section 6)
            item {
                val isConnected = prefs.aiConnectionState == "CONNECTED" && state.aiApiKeyConfigured
                val isError = prefs.aiConnectionState == "ERROR"
                val statusLabel = when {
                    state.isTestingAi -> "Testing…"
                    isConnected && prefs.aiLastLatencyMs > 0 -> "Connected · ${"%.1fs".format(prefs.aiLastLatencyMs / 1000.0)}"
                    isConnected -> "Connected"
                    isError -> "Connection error"
                    else -> "Not connected"
                }
                val statusColor = when {
                    state.isTestingAi -> MorningTheme.colors.accent
                    isConnected -> MorningTheme.colors.olive
                    isError -> MorningTheme.colors.danger
                    else -> MorningTheme.colors.textSecondary
                }
                val statusBg = when {
                    state.isTestingAi -> MorningTheme.colors.accentSoft
                    isConnected -> MorningTheme.colors.oliveSoft
                    isError -> MorningTheme.colors.dangerSoft
                    else -> MorningTheme.colors.surface
                }

                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI COACH", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                        StatusPill(statusLabel, statusBg, statusColor)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Full-width connected segmented provider control
                    ConnectedSegmentedControl(
                        options = listOf("Gemini", "OpenAI/Mistral", "Custom"),
                        selectedIndex = selectedProvider.ordinal,
                        onSelect = { idx ->
                            val next = AiProviderType.entries[idx]
                            selectedProvider = next
                            if (next == AiProviderType.GEMINI) {
                                aiBaseUrl = AiCoachClient.OFFICIAL_GEMINI_BASE_URL
                            } else if (aiBaseUrl == AiCoachClient.OFFICIAL_GEMINI_BASE_URL) {
                                aiBaseUrl = next.defaultBaseUrl
                            }
                            dirtyAfterSuccess = true
                        }
                    )

                    Spacer(Modifier.height(14.dp))

                    // State-aware API Key section (collapsed masked row when saved!)
                    if (state.aiApiKeyConfigured && !editingExistingKey) {
                        val masked = prefs.aiMaskedKeyPreview.ifBlank { "••••••••••••" }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MorningTheme.colors.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(start = 14.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "API Key · $masked",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = MorningTheme.colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { editingExistingKey = true; dirtyAfterSuccess = true }) {
                                    Text("Change", color = MorningTheme.colors.accent)
                                }
                                IconButton(
                                    onClick = { showRemoveKeyConfirm = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove key", tint = MorningTheme.colors.danger)
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = aiApiKeyInput,
                            onValueChange = { aiApiKeyInput = it; dirtyAfterSuccess = true },
                            label = { Text("API key") },
                            placeholder = { Text(if (selectedProvider == AiProviderType.GEMINI) "Paste Gemini API key" else "Paste provider API key") },
                            singleLine = true,
                            visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKeyText = !showApiKeyText }) {
                                    Icon(
                                        if (showApiKeyText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (selectedProvider == AiProviderType.GEMINI) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey")))
                                    }
                                }) {
                                    Text("Get key in AI Studio", style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.accent)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MorningTheme.colors.accent)
                                }
                                if (state.aiApiKeyConfigured && editingExistingKey) {
                                    TextButton(onClick = { editingExistingKey = false; aiApiKeyInput = "" }) {
                                        Text("Cancel", color = MorningTheme.colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Live Model Picker for Gemini (ZERO hardcoded fake model chips!)
                    if (selectedProvider == AiProviderType.GEMINI) {
                        Text("MODEL", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = {
                                showModelPicker = true
                                if (discoveredModels.isEmpty() && (state.aiApiKeyConfigured || aiApiKeyInput.isNotBlank())) {
                                    onDiscoverModels(aiApiKeyInput, aiBaseUrl)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MorningTheme.colors.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        aiModel.ifBlank { "Choose a Gemini model" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (aiModel.isNotBlank()) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary
                                    )
                                    Text(
                                        if (discoveredModels.isNotEmpty()) "${discoveredModels.size} live models loaded"
                                        else "Tap to discover available models",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MorningTheme.colors.textMuted
                                    )
                                }
                                if (isDiscoveringModels) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MorningTheme.colors.accent)
                                } else {
                                    Icon(Icons.Outlined.ExpandMore, contentDescription = "Pick model", tint = MorningTheme.colors.textSecondary)
                                }
                            }
                        }
                        if (!modelDiscoveryError.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(modelDiscoveryError, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.danger)
                        }
                    } else {
                        // OpenAI / Mistral / Custom fields
                        OutlinedTextField(
                            value = aiBaseUrl,
                            onValueChange = { aiBaseUrl = it; dirtyAfterSuccess = true },
                            label = { Text("HTTPS Base URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = aiModel,
                            onValueChange = { aiModel = it; dirtyAfterSuccess = true },
                            label = { Text("Model identifier") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Collapsed Advanced Settings (hides Gemini Base URL plumbing by default!)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAdvancedAi = !showAdvancedAi }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Advanced settings", style = MaterialTheme.typography.labelLarge, color = MorningTheme.colors.textSecondary)
                        Icon(if (showAdvancedAi) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = MorningTheme.colors.textSecondary)
                    }
                    AnimatedVisibility(visible = showAdvancedAi, enter = expandVertically(), exit = shrinkVertically()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            if (selectedProvider == AiProviderType.GEMINI) {
                                OutlinedTextField(
                                    value = aiBaseUrl,
                                    onValueChange = { aiBaseUrl = it; dirtyAfterSuccess = true },
                                    label = { Text("Custom Gemini Base URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = aiFallbackModel,
                                    onValueChange = { aiFallbackModel = it; dirtyAfterSuccess = true },
                                    label = { Text("Fallback model (used once on HTTP 503)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text("Request timeout: ${aiTimeout.toInt()}s", style = MaterialTheme.typography.bodySmall.tabular(), color = MorningTheme.colors.textSecondary)
                            Slider(
                                value = aiTimeout,
                                onValueChange = { aiTimeout = it; dirtyAfterSuccess = true },
                                valueRange = 10f..60f,
                                colors = SliderDefaults.colors(thumbColor = MorningTheme.colors.accent, activeTrackColor = MorningTheme.colors.accent)
                            )
                        }
                    }

                    if (!state.aiTestStatus.isNullOrBlank() && prefs.aiConnectionState == "ERROR") {
                        Spacer(Modifier.height(6.dp))
                        Text(state.aiTestStatus, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.danger)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Single merged full-width primary action: SAVE & TEST
                    val canRun = !state.isTestingAi && (dirtyAfterSuccess || !isConnected || aiApiKeyInput.isNotBlank())
                    MorphingActionButton(
                        text = if (state.isTestingAi) "TESTING…" else "SAVE & TEST",
                        enabled = canRun,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            MorningHaptics.confirm(view)
                            onSaveAndTestAi(
                                selectedProvider,
                                aiBaseUrl,
                                aiModel,
                                aiFallbackModel,
                                aiTimeout.toInt(),
                                aiApiKeyInput
                            ) { ok ->
                                if (ok) {
                                    aiApiKeyInput = ""
                                    editingExistingKey = false
                                    dirtyAfterSuccess = false
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Direct API keys are stored encrypted inside Android Keystore and excluded from backups. For maximum production security, consider a backend proxy.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textMuted
                    )
                }
            }

            // 3. Goals, Focus & Wellbeing Guard
            item {
                EditorialCard {
                    SectionHeader("Daily Goals & Focus")
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = focusGoalInput,
                            onValueChange = { focusGoalInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("Focus goal (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = socialLimitInput,
                            onValueChange = { socialLimitInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("IG limit (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                onUpdateFocusGoal(focusGoalInput.toIntOrNull() ?: 120)
                                onUpdateSocialLimit(socialLimitInput.toIntOrNull() ?: 30)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Set", color = MorningTheme.colors.textPrimary) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Habit grace days per week: ${prefs.habitGraceDaysPerWeek}", style = MaterialTheme.typography.bodySmall.tabular())
                    Spacer(Modifier.height(6.dp))
                    ConnectedSegmentedControl(
                        options = listOf("0", "1", "2", "3"),
                        selectedIndex = prefs.habitGraceDaysPerWeek.coerceIn(0, 3),
                        onSelect = { onUpdateHabitGrace(it) }
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingSwitchRow("Vibrate when focus finishes", prefs.vibrateOnFocusComplete, onUpdateVibrate)
                    SettingSwitchRow("No Instagram before first win", prefs.noInstagramBeforeFirstWin, onUpdateNoIgFirstWin)
                    SettingSwitchRow("Block Instagram when limit hit", prefs.blockFullAppOnLimit, onUpdateBlockFullOnLimit)
                    SettingSwitchRow("UPI-Safe Mode (no Accessibility)", prefs.upiSafeGuardEnabled, onUpdateUpiSafeGuard)
                    SettingSwitchRow("Block Instagram Reels only", prefs.blockInstagramReelsOnly, onUpdateBlockReelsOnly)
                }
            }

            // 4. Notifications & Android Permissions
            item {
                EditorialCard {
                    SectionHeader("Notifications & Android Access")
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow("Enable notifications", prefs.notificationsEnabled, onUpdateNotifications)
                    SettingSwitchRow("Smart routine & evening reminders", prefs.smartRemindersEnabled, onUpdateSmartReminders)
                    SettingSwitchRow("Screen-time Scroll Tax alerts", prefs.wellbeingAlertsEnabled, onUpdateWellbeingAlerts)
                    HairlineDivider(Modifier.padding(vertical = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Usage Access", style = MaterialTheme.typography.titleSmall)
                            Text(if (state.hasUsageAccess) "Granted" else "Needed for screen-time & UPI-Safe Mode", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                        }
                        OutlinedButton(onClick = { runCatching { context.startActivity(UsageStatsHelper.usageAccessSettingsIntent()) } }, shape = RoundedCornerShape(10.dp)) {
                            Text(if (state.hasUsageAccess) "Manage" else "Grant", color = MorningTheme.colors.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reels Guard (Accessibility · Optional)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (state.hasAccessibilityGuard) "Active (some UPI apps warn while on)"
                                else "Only needed to block Reels separately",
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary
                            )
                        }
                        OutlinedButton(onClick = { runCatching { context.startActivity(UsageStatsHelper.accessibilitySettingsIntent()) } }, shape = RoundedCornerShape(10.dp)) {
                            Text(if (state.hasAccessibilityGuard) "Active" else "Enable", color = MorningTheme.colors.textPrimary)
                        }
                    }
                }
            }

            // 5. Privacy Controls
            item {
                EditorialCard {
                    SectionHeader("Privacy & AI Data Controls")
                    Spacer(Modifier.height(6.dp))
                    Text("Journal entries remain private unless you explicitly opt in.", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow("Share tasks & habits summary", prefs.aiShareTasksHabits) {
                        onUpdateAiPrivacy(it, prefs.aiShareFocusWellbeing, prefs.aiShareMood, prefs.aiShareJournal)
                    }
                    SettingSwitchRow("Share focus & screen-time stats", prefs.aiShareFocusWellbeing) {
                        onUpdateAiPrivacy(prefs.aiShareTasksHabits, it, prefs.aiShareMood, prefs.aiShareJournal)
                    }
                    SettingSwitchRow("Share mood summary", prefs.aiShareMood) {
                        onUpdateAiPrivacy(prefs.aiShareTasksHabits, prefs.aiShareFocusWellbeing, it, prefs.aiShareJournal)
                    }
                    SettingSwitchRow("Include journal entries (opt-in)", prefs.aiShareJournal) {
                        onUpdateAiPrivacy(prefs.aiShareTasksHabits, prefs.aiShareFocusWellbeing, prefs.aiShareMood, it)
                    }
                }
            }

            // 6. Optional Cloud Sync
            item {
                EditorialCard {
                    SectionHeader("Optional Cloud Sync (Supabase)")
                    Spacer(Modifier.height(6.dp))
                    if (state.supabaseConfigured) {
                        Text("Signed in as ${prefs.supabaseEmail}", style = MaterialTheme.typography.titleSmall)
                        if (prefs.lastSyncTimestamp > 0L) {
                            val last = Instant.ofEpochMilli(prefs.lastSyncTimestamp).atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                            Text("Last sync: $last", style = MaterialTheme.typography.bodySmall.tabular(), color = MorningTheme.colors.textSecondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !state.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.olive, contentColor = OnAccentCharcoal)
                            ) { Text(if (state.isSyncing) "Syncing..." else "Sync now") }
                            OutlinedButton(onClick = onSignOutSupabase, shape = RoundedCornerShape(12.dp)) { Text("Sign out", color = MorningTheme.colors.textPrimary) }
                        }
                    } else {
                        Text("Core features work completely offline. Optionally connect Supabase to sync tasks using timestamp-safe merges.", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = sbUrl, onValueChange = { sbUrl = it }, label = { Text("Supabase Project URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = sbAnonKey, onValueChange = { sbAnonKey = it }, label = { Text("Anon public key") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = sbEmail, onValueChange = { sbEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = sbPassword, onValueChange = { sbPassword = it }, label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSignInSupabase(sbUrl, sbAnonKey, sbEmail, sbPassword) },
                                enabled = sbUrl.isNotBlank() && sbAnonKey.isNotBlank() && sbEmail.isNotBlank() && sbPassword.isNotBlank() && !state.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = MorningTheme.colors.onAccent)
                            ) { Text("Sign in") }
                            OutlinedButton(
                                onClick = { onSignUpSupabase(sbUrl, sbAnonKey, sbEmail, sbPassword) },
                                enabled = sbUrl.isNotBlank() && sbAnonKey.isNotBlank() && sbEmail.isNotBlank() && sbPassword.length >= 6 && !state.isSyncing,
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Create account", color = MorningTheme.colors.textPrimary) }
                        }
                    }
                }
            }

            // 7. Data Export, Backup & Reset
            item {
                EditorialCard {
                    SectionHeader("Data Export, Backup & Reset")
                    Spacer(Modifier.height(8.dp))
                    if (backupStatus != null) {
                        Text(backupStatus!!, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.olive)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("morningos-backup-${AnalyticsEngine.todayEpochDay()}.json") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON", color = MorningTheme.colors.textPrimary) }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore backup", color = MorningTheme.colors.textPrimary) }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showWipeConfirm = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Delete all local data", color = MorningTheme.colors.danger) }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    // Live Gemini Model Discovery Bottom Sheet
    if (showModelPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModelPicker = false },
            sheetState = sheetState,
            containerColor = MorningTheme.colors.elevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gemini models", style = MaterialTheme.typography.headlineMedium)
                    IconButton(
                        onClick = { onDiscoverModels(aiApiKeyInput, aiBaseUrl) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh models")
                    }
                }
                if (isDiscoveringModels) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MorningTheme.colors.accent)
                        Text("Fetching compatible models from Google…", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (!modelDiscoveryError.isNullOrBlank()) {
                    Text(modelDiscoveryError, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.danger)
                }

                val recommended = discoveredModels.filter { it.isRecommended }
                val others = discoveredModels.filterNot { it.isRecommended }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (recommended.isNotEmpty()) {
                        item { Text("RECOMMENDED", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.accent) }
                        items(recommended, key = { "rec_${it.id}" }) { m ->
                            ModelOptionRow(m, selected = aiModel == m.id) {
                                aiModel = m.id
                                dirtyAfterSuccess = true
                                showModelPicker = false
                            }
                        }
                    }
                    if (others.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("ALL COMPATIBLE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                        }
                        items(others, key = { "all_${it.id}" }) { m ->
                            ModelOptionRow(m, selected = aiModel == m.id) {
                                aiModel = m.id
                                dirtyAfterSuccess = true
                                showModelPicker = false
                            }
                        }
                    }
                }

                HairlineDivider()
                Text("CUSTOM MODEL ID", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customModelDraft,
                        onValueChange = { customModelDraft = it },
                        placeholder = { Text("Enter verified model ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = customModelDraft.trim().removePrefix("models/")
                            if (AiCoachClient.isValidModelId(clean)) {
                                aiModel = clean
                                dirtyAfterSuccess = true
                                customModelDraft = ""
                                showModelPicker = false
                            }
                        },
                        enabled = AiCoachClient.isValidModelId(customModelDraft),
                        colors = ButtonDefaults.buttonColors(containerColor = MorningTheme.colors.accent, contentColor = MorningTheme.colors.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Use") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showRemoveKeyConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveKeyConfirm = false },
            title = { Text("Remove saved API key?") },
            text = { Text("Personal Coach will pause until you add another API key. All your local tasks, habits, and journal stay untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAiKey()
                    editingExistingKey = false
                    showRemoveKeyConfirm = false
                }) { Text("Remove", color = MorningTheme.colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveKeyConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete all local data?") },
            text = { Text("This removes your tasks, habits, journal entries, mood history, focus sessions, and stored API keys from this device.") },
            confirmButton = {
                TextButton(onClick = { onWipeAllData(); showWipeConfirm = false }) {
                    Text("Delete everything", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ModelOptionRow(model: DiscoveredModel, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MorningTheme.colors.accent else MorningTheme.colors.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    model.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) MorningTheme.colors.onAccent else MorningTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (model.inputTokenLimit > 0) {
                    Text(
                        "${model.inputTokenLimit / 1000}k ctx",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (selected) MorningTheme.colors.onAccent.copy(alpha = 0.75f) else MorningTheme.colors.textMuted
                    )
                }
            }
            Text(
                model.id,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MorningTheme.colors.onAccent.copy(alpha = 0.8f) else MorningTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = morningSwitchColors()
        )
    }
}
