package com.morningos.app.wellbeing

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.annotation.Keep
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.prefs.UserPreferences
import com.morningos.app.ui.components.popHardShadow
import com.morningos.app.ui.theme.EditorialSerif
import com.morningos.app.ui.theme.MorningOSTheme
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopButterYellow

/**
 * Lightweight, transparent floating overlay popup shown when Reels Guard exits Reels.
 * Styled to match the user's active Interface Style (Editorial / Cyber / Pop), theme, and accent.
 */
@Keep
class ReelsBlockedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isOneReelLimit = intent?.getBooleanExtra(EXTRA_ONE_REEL_LIMIT, false) ?: false
        val app = application as? MorningOSApplication

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                returnToInstagram()
            }
        })

        setContent {
            val prefsFlow = remember(app) { app?.container?.preferences?.preferences }
            val prefs by (prefsFlow?.collectAsState(initial = UserPreferences())
                ?: androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(UserPreferences()) })

            MorningOSTheme(
                themeMode = prefs.themeMode,
                accentOption = prefs.accentColor,
                appStyle = prefs.appStyle
            ) {
                val isPop = MorningTheme.isPop
                val isCyber = MorningTheme.isCyber
                val cardBg = MorningTheme.colors.elevated
                val cardBorder = if (isPop) {
                    BorderStroke(1.5.dp, Color(0xFF141311))
                } else {
                    BorderStroke(1.dp, MorningTheme.colors.border)
                }
                val cardShape = if (isCyber) {
                    MorningTheme.shapes.heroCard
                } else {
                    RoundedCornerShape(22.dp)
                }
                val ctaBg = if (isPop) PopButterYellow else MorningTheme.colors.accent
                val ctaBorder = if (isPop) BorderStroke(1.5.dp, Color(0xFF141311)) else null

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.60f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { returnToInstagram() }
                        )
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .popHardShadow(
                                enabled = isPop,
                                cornerRadius = 22.dp,
                                offset = 4.dp,
                                shadowColor = Color(0xFF141311)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        shape = cardShape,
                        color = cardBg,
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isPop) PopButterYellow else MorningTheme.colors.accentSoft,
                                border = if (isPop) BorderStroke(1.5.dp, Color(0xFF141311)) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = if (isPop) OnAccentCharcoal else MorningTheme.colors.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCyber) "// REELS GUARD" else "REELS GUARD",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        ),
                                        color = if (isPop) OnAccentCharcoal else MorningTheme.colors.accent
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))

                            Text(
                                text = if (isOneReelLimit) "1 Reel limit reached." else "Reels are blocked.",
                                style = if (isCyber) {
                                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                                } else if (isPop) {
                                    MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = MorningTheme.displayFont,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMedium.copy(fontFamily = MorningTheme.displayFont)
                                },
                                color = MorningTheme.colors.textPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Stories, DMs, and your feed stay open.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MorningTheme.colors.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            Surface(
                                onClick = { returnToInstagram() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                shape = if (isCyber) MorningTheme.shapes.primaryButton else RoundedCornerShape(14.dp),
                                color = ctaBg,
                                border = ctaBorder
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                    Text(
                                        text = "Back to Instagram",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = OnAccentCharcoal
                                    )
                                }
                            }

                            TextButton(
                                onClick = { leaveToHome() },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text(
                                    text = "Leave Instagram",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MorningTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun returnToInstagram() {
        val launchIntent = packageManager.getLaunchIntentForPackage(AppBlockerAccessibilityService.INSTAGRAM_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(launchIntent) }
        } else {
            leaveToHome()
            return
        }
        finishAndRemoveTask()
    }

    private fun leaveToHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(home) }
        finishAndRemoveTask()
    }

    companion object {
        const val EXTRA_ONE_REEL_LIMIT = "extra_one_reel_limit"

        fun createIntent(context: Context, isOneReelLimit: Boolean): Intent =
            Intent(context, ReelsBlockedActivity::class.java).apply {
                putExtra(EXTRA_ONE_REEL_LIMIT, isOneReelLimit)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
    }
}
