package com.morningos.app.wellbeing

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.local.ScrollTaxEntryEntity
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.EditorialChip
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.EditorialSerif
import com.morningos.app.ui.theme.MorningOSTheme
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.ThemeMode
import com.morningos.app.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Isolated Scroll Tax blocker screen (own taskAffinity, excluded from Recents).
 * - "Save & leave <App>": disabled until a reason is chosen; saves entry, returns to launcher, removes task.
 * - "Leave without logging": skips check-in, returns directly to Android launcher, removes task.
 * - "Allow 5m": commits grace period synchronously, launches target app directly (no CLEAR_TASK!),
 *   falls back to HOME if unavailable, and calls finishAndRemoveTask() so MORNINGOS never flashes.
 */
class FocusGuardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkgName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: AppBlockerAccessibilityService.INSTAGRAM_PACKAGE
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Instagram"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: REASON_LIMIT
        val minutesOver = intent.getIntExtra(EXTRA_MINUTES_OVER, 0)
        val app = application as MorningOSApplication

        setContent {
            var themeMode by remember { mutableStateOf(ThemeMode.DARK) }
            var accentOpt by remember { mutableStateOf(AccentColorOption.TERRACOTTA) }
            var appStyle by remember { mutableStateOf(com.morningos.app.ui.theme.AppStyle.EDITORIAL) }
            LaunchedEffect(Unit) {
                val p = app.container.preferences.preferences.first()
                themeMode = p.themeMode
                accentOpt = p.accentColor
                appStyle = p.appStyle
            }

            MorningOSTheme(themeMode = themeMode, accentOption = accentOpt, appStyle = appStyle) {
                val view = LocalView.current
                var selectedReason by remember { mutableStateOf<ScrollTaxReason?>(null) }
                var note by remember { mutableStateOf("") }
                var isSaving by remember { mutableStateOf(false) }

                val isCyber = MorningTheme.isCyber
                val badge = when {
                    isCyber && reason == REASON_FOCUS -> "// ACCESS INTERCEPTED · FOCUS LOCK"
                    isCyber && reason == REASON_FIRST_WIN -> "// ACCESS INTERCEPTED · FIRST WIN REQUIRED"
                    isCyber -> "// ACCESS INTERCEPTED · SCROLL TAX"
                    reason == REASON_FOCUS -> "FOCUS GUARD"
                    reason == REASON_FIRST_WIN -> "NO INSTAGRAM BEFORE FIRST WIN"
                    else -> "THE SCROLL TAX"
                }
                val headline = when (reason) {
                    REASON_FOCUS -> "You're in a focus block."
                    REASON_FIRST_WIN -> "Earn your first win first."
                    else -> "Pause for ten seconds."
                }
                val sub = when (reason) {
                    REASON_FOCUS -> "Finish your active deep work session before opening $appName."
                    REASON_FIRST_WIN -> "Complete one meaningful task today to unlock $appName automatically."
                    else -> if (minutesOver > 0) "${minutesOver}m over your $appName limit today."
                    else "You reached your daily $appName limit."
                }

                val reasons = ScrollTaxReason.entries

                Scaffold(containerColor = MorningTheme.colors.background) { inner ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MorningTheme.colors.background)
                            .padding(inner)
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(badge, style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.danger)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            headline,
                            style = if (isCyber) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineLarge.copy(fontFamily = MorningTheme.displayFont),
                            color = MorningTheme.colors.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(sub, style = MaterialTheme.typography.bodyLarge.tabular(), color = MorningTheme.colors.textSecondary)

                        Spacer(Modifier.height(18.dp))
                        EditorialCard(isHero = true, contentPadding = 16.dp) {
                            Text(
                                "What pulled you here?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MorningTheme.colors.textPrimary
                            )
                            Spacer(Modifier.height(14.dp))
                            // Clean 2-column equal-width grid
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                reasons.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { r ->
                                            EditorialChip(
                                                label = r.label,
                                                selected = selectedReason == r,
                                                selectedColor = MorningTheme.colors.accent,
                                                selectedTextColor = MorningTheme.colors.onAccent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                onClick = {
                                                    MorningHaptics.tick(view)
                                                    selectedReason = r
                                                }
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Optional note") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                        }

                        Spacer(Modifier.height(22.dp))

                        // 1. Primary action — disabled/muted until user selects a reason!
                        MorphingActionButton(
                            text = if (isSaving) "Saving…" else "Save & leave $appName",
                            enabled = selectedReason != null && !isSaving,
                            containerColor = MorningTheme.colors.accent,
                            contentColor = MorningTheme.colors.onAccent,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val chosen = selectedReason ?: return@MorphingActionButton
                                isSaving = true
                                MorningHaptics.confirm(view)
                                lifecycleScope.launch {
                                    withContext(Dispatchers.IO) {
                                        app.container.database.wellbeingDao().insertScrollTax(
                                            ScrollTaxEntryEntity(
                                                packageName = pkgName,
                                                appName = appName,
                                                reason = chosen.name,
                                                note = note.trim(),
                                                minutesOverLimit = minutesOver,
                                                epochDay = AnalyticsEngine.todayEpochDay()
                                            )
                                        )
                                    }
                                    leaveToLauncherAndRemoveTask()
                                }
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        // 2. Secondary outlined action — skips logging and exits to Android launcher
                        OutlinedButton(
                            onClick = {
                                MorningHaptics.tick(view)
                                leaveToLauncherAndRemoveTask()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("Leave without logging", color = MorningTheme.colors.textPrimary)
                        }

                        Spacer(Modifier.height(8.dp))

                        // 3. Low-contrast ghost link — commits 5-min grace period and launches target app explicitly
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = {
                                    allowFiveMinutesAndOpenApp(pkgName)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    "Allow 5m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MorningTheme.colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun allowFiveMinutesAndOpenApp(pkgName: String) {
        // 1. Persist grace timestamp synchronously BEFORE launching or closing!
        GuardOverrideState.grantOverride(this, pkgName, minutes = 5)

        // 2. Launch target app directly with FLAG_ACTIVITY_NEW_TASK (NO CLEAR_TASK so state is preserved!)
        val launchIntent = packageManager.getLaunchIntentForPackage(pkgName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = if (launchIntent != null) {
            runCatching { startActivity(launchIntent) }.isSuccess
        } else {
            false
        }
        if (!launched) {
            launchHomeLauncher()
        }
        // 3. Remove isolated blocker task cleanly so MORNINGOS never flashes underneath
        overridePendingTransition(0, 0)
        finishAndRemoveTask()
    }

    private fun leaveToLauncherAndRemoveTask() {
        launchHomeLauncher()
        overridePendingTransition(0, 0)
        finishAndRemoveTask()
    }

    private fun launchHomeLauncher() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(home) }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_MINUTES_OVER = "extra_minutes_over"

        const val REASON_LIMIT = "limit"
        const val REASON_FIRST_WIN = "first_win"
        const val REASON_FOCUS = "focus"
    }
}
