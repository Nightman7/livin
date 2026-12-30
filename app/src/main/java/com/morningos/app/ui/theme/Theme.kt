package com.morningos.app.ui.theme

import android.app.Activity
import androidx.annotation.Keep
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Keep
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED")
}

@Keep
enum class AppStyle(val label: String, val description: String) {
    EDITORIAL(
        label = "Editorial",
        description = "Warm serif typography, soft organic shapes, calm notebook feel."
    ),
    CYBER(
        label = "Cyber",
        description = "Machined chamfers, monospace telemetry, segmented HUD instruments."
    ),
    POP(
        label = "Pop",
        description = "Neo-brutalist borders, hard offset shadows, bold editorial colour blocks."
    )
}

@Keep
enum class DividerStyle(val label: String) {
    AUTO("Auto"),
    WAVE("Wave"),
    STRAIGHT("Straight"),
    DASHED("Dashed"),
    DOTTED("Dotted"),
    DOUBLE("Double"),
    DIAMOND("Diamond")
}

@Immutable
data class MorningOsShapeTokens(
    val heroCard: Shape,
    val secondaryCard: Shape,
    val primaryButton: Shape,
    val chip: Shape,
    val dock: Shape,
    val composer: Shape,
    val input: Shape
)

@Immutable
data class MorningOsSurfaceTokens(
    val showCardBordersByDefault: Boolean,
    val showHeroReticles: Boolean,
    val showDotMatrixCanvas: Boolean,
    val isCyber: Boolean,
    val eyebrowPrefix: String
)

val EditorialShapeTokens = MorningOsShapeTokens(
    heroCard = RoundedCornerShape(18.dp),
    secondaryCard = RoundedCornerShape(16.dp),
    primaryButton = RoundedCornerShape(16.dp),
    chip = RoundedCornerShape(18.dp),
    dock = RoundedCornerShape(30.dp),
    composer = RoundedCornerShape(28.dp),
    input = RoundedCornerShape(14.dp)
)

val CyberShapeTokens = MorningOsShapeTokens(
    heroCard = CutCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomEnd = 4.dp, bottomStart = 14.dp),
    secondaryCard = RoundedCornerShape(6.dp),
    primaryButton = CutCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomEnd = 4.dp, bottomStart = 14.dp),
    chip = RoundedCornerShape(4.dp),
    dock = CutCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
    composer = CutCornerShape(topEnd = 14.dp, bottomStart = 14.dp, topStart = 4.dp, bottomEnd = 4.dp),
    input = RoundedCornerShape(6.dp)
)

val EditorialSurfaceTokens = MorningOsSurfaceTokens(
    showCardBordersByDefault = false,
    showHeroReticles = false,
    showDotMatrixCanvas = false,
    isCyber = false,
    eyebrowPrefix = ""
)

val CyberSurfaceTokens = MorningOsSurfaceTokens(
    showCardBordersByDefault = true,
    showHeroReticles = true,
    showDotMatrixCanvas = true,
    isCyber = true,
    eyebrowPrefix = "// "
)

val PopShapeTokens = MorningOsShapeTokens(
    heroCard = RoundedCornerShape(20.dp),
    secondaryCard = RoundedCornerShape(20.dp),
    primaryButton = RoundedCornerShape(16.dp),
    chip = RoundedCornerShape(12.dp),
    dock = RoundedCornerShape(22.dp),
    composer = RoundedCornerShape(18.dp),
    input = RoundedCornerShape(16.dp)
)

val PopSurfaceTokens = MorningOsSurfaceTokens(
    showCardBordersByDefault = true,
    showHeroReticles = false,
    showDotMatrixCanvas = false,
    isCyber = false,
    eyebrowPrefix = ""
)

val LocalAppStyle = staticCompositionLocalOf { AppStyle.EDITORIAL }
val LocalDividerStyle = staticCompositionLocalOf { DividerStyle.AUTO }
val LocalMorningShapes = staticCompositionLocalOf { EditorialShapeTokens }
val LocalMorningSurfaceTokens = staticCompositionLocalOf { EditorialSurfaceTokens }
val LocalEditorialDisplayFont = staticCompositionLocalOf<androidx.compose.ui.text.font.FontFamily> { InstrumentSerif }

val MorningShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

val CyberShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = CutCornerShape(6.dp),
    large = CutCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomEnd = 4.dp, bottomStart = 14.dp),
    extraLarge = CutCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 6.dp, bottomStart = 18.dp),
)

object MorningTheme {
    val colors: MorningColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMorningColors.current

    val style: AppStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAppStyle.current

    val dividerStyle: DividerStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalDividerStyle.current

    val isCyber: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAppStyle.current == AppStyle.CYBER

    val isPop: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAppStyle.current == AppStyle.POP

    val shapes: MorningOsShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalMorningShapes.current

    val surfaces: MorningOsSurfaceTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalMorningSurfaceTokens.current

    val displayFont: androidx.compose.ui.text.font.FontFamily
        @Composable
        @ReadOnlyComposable
        get() = when (LocalAppStyle.current) {
            AppStyle.EDITORIAL -> InstrumentSerif
            AppStyle.POP -> BricolageGrotesque
            AppStyle.CYBER -> JetBrainsMono
        }
}

/**
 * Formats an eyebrow label with the Cyber `// ` prefix when Cyber style is active.
 */
@Composable
@ReadOnlyComposable
fun styledEyebrow(label: String): String =
    "${MorningTheme.surfaces.eyebrowPrefix}${label.uppercase()}"

/**
 * Shared high-contrast Material 3 Switch palette used across every screen in MORNINGOS.
 * Ensures the thumb is unmistakably visible in Dark, AMOLED, and Light modes.
 */
@Composable
fun morningSwitchColors(
    checkedTrack: Color = MorningTheme.colors.accent
): SwitchColors {
    val isDark = MorningTheme.colors.isDark
    return SwitchDefaults.colors(
        checkedTrackColor = checkedTrack,
        checkedThumbColor = OnAccentCharcoal,
        checkedBorderColor = checkedTrack,
        uncheckedThumbColor = if (isDark) Color(0xFFE6E3DC) else Color(0xFF6B6760),
        uncheckedTrackColor = if (isDark) Color(0xFF262521) else Color(0xFFE6E2D9),
        uncheckedBorderColor = if (isDark) Color(0xFF4A4842) else Color(0xFFB5B0A5),
        disabledCheckedTrackColor = checkedTrack.copy(alpha = 0.4f),
        disabledCheckedThumbColor = OnAccentCharcoal.copy(alpha = 0.55f),
        disabledUncheckedTrackColor = if (isDark) Color(0xFF1D1C19) else Color(0xFFEDEAE2),
        disabledUncheckedThumbColor = if (isDark) Color(0xFF6F6D66) else Color(0xFFB5B0A5),
        disabledUncheckedBorderColor = if (isDark) Color(0xFF33312C) else Color(0xFFD5D0C6)
    )
}

@Composable
fun MorningOSTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentOption: AccentColorOption = AccentColorOption.TERRACOTTA,
    appStyle: AppStyle = AppStyle.EDITORIAL,
    dividerStyle: DividerStyle = DividerStyle.AUTO,
    content: @Composable () -> Unit
) {
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isCyber = appStyle == AppStyle.CYBER
    val isPop = appStyle == AppStyle.POP
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val accent = if (useDarkTheme) accentOption.darkAccent else accentOption.lightAccent
    val accentSoft = when {
        isAmoled -> accentOption.amoledSoft
        useDarkTheme -> accentOption.darkSoft
        else -> accentOption.lightSoft
    }

    val baseColors = when {
        isPop && isAmoled -> PopAmoledMorningColors
        isPop && useDarkTheme -> PopDarkMorningColors
        isPop -> PopLightMorningColors
        isCyber && isAmoled -> CyberAmoledMorningColors
        isCyber && useDarkTheme -> CyberDarkMorningColors
        isCyber -> CyberLightMorningColors
        isAmoled -> AmoledMorningColors
        useDarkTheme -> DarkMorningColors
        else -> LightMorningColors
    }
    // Note: danger (#D4725C) is deliberately never overridden by accentOption.
    val morningColors = baseColors.copy(
        accent = accent,
        accentSoft = accentSoft,
        onAccent = OnAccentCharcoal
    )

    val colorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = OnAccentCharcoal,
            primaryContainer = accentSoft,
            onPrimaryContainer = morningColors.textPrimary,
            secondary = morningColors.olive,
            onSecondary = OnAccentCharcoal,
            secondaryContainer = morningColors.oliveSoft,
            onSecondaryContainer = morningColors.textPrimary,
            tertiary = morningColors.amber,
            onTertiary = OnAccentCharcoal,
            background = morningColors.background,
            onBackground = morningColors.textPrimary,
            surface = morningColors.elevated,
            onSurface = morningColors.textPrimary,
            surfaceVariant = morningColors.surface,
            onSurfaceVariant = morningColors.textSecondary,
            surfaceContainerLowest = morningColors.background,
            surfaceContainerLow = morningColors.elevated,
            surfaceContainer = morningColors.elevated,
            surfaceContainerHigh = morningColors.surface,
            surfaceContainerHighest = morningColors.surfaceHigh,
            outline = morningColors.border,
            outlineVariant = morningColors.divider,
            error = SemanticWarning,
            onError = OnAccentCharcoal,
            errorContainer = morningColors.dangerSoft,
            onErrorContainer = morningColors.textPrimary,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = OnAccentCharcoal,
            primaryContainer = accentSoft,
            onPrimaryContainer = morningColors.textPrimary,
            secondary = morningColors.olive,
            onSecondary = OnAccentCharcoal,
            secondaryContainer = morningColors.oliveSoft,
            onSecondaryContainer = morningColors.textPrimary,
            tertiary = morningColors.amber,
            onTertiary = OnAccentCharcoal,
            background = morningColors.background,
            onBackground = morningColors.textPrimary,
            surface = morningColors.elevated,
            onSurface = morningColors.textPrimary,
            surfaceVariant = morningColors.surface,
            onSurfaceVariant = morningColors.textSecondary,
            surfaceContainerLowest = morningColors.background,
            surfaceContainerLow = morningColors.elevated,
            surfaceContainer = morningColors.elevated,
            surfaceContainerHigh = morningColors.surface,
            surfaceContainerHighest = morningColors.surfaceHigh,
            outline = morningColors.border,
            outlineVariant = morningColors.divider,
            error = SemanticWarning,
            onError = OnAccentCharcoal,
            errorContainer = morningColors.dangerSoft,
            onErrorContainer = morningColors.textPrimary,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDarkTheme
                isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    val shapeTokens = when {
        isPop -> PopShapeTokens
        isCyber -> CyberShapeTokens
        else -> EditorialShapeTokens
    }
    val surfaceTokens = when {
        isPop -> PopSurfaceTokens
        isCyber -> CyberSurfaceTokens
        else -> EditorialSurfaceTokens
    }
    val activeTypography = when {
        isPop -> PopTypography
        isCyber -> CyberTypography
        else -> MorningTypography
    }
    val activeM3Shapes = if (isCyber) CyberShapes else MorningShapes

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    CompositionLocalProvider(
        LocalMorningColors provides morningColors,
        LocalAppStyle provides appStyle,
        LocalDividerStyle provides dividerStyle,
        LocalMorningShapes provides shapeTokens,
        LocalMorningSurfaceTokens provides surfaceTokens
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = activeTypography,
            shapes = activeM3Shapes,
            content = content
        )
    }
}
