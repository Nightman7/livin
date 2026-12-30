package com.morningos.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Six muted pastel editorial accent options.
 * Enum constant names are preserved for backward compatibility with persisted DataStore values.
 * Text/icons on any filled accent surface MUST always use OnAccentCharcoal (#141311).
 */
val OnAccentCharcoal = Color(0xFF141311)

/**
 * Reserved semantic warning color (exceeded limits, distractions, wellbeing warnings, friction).
 * Never overridden by user's selected accent color.
 */
val SemanticWarning = Color(0xFFD4725C)
val SemanticWarningSoftLight = Color(0xFFF6E4DF)
val SemanticWarningSoftDark = Color(0xFF33201C)
val SemanticWarningSoftAmoled = Color(0xFF281814)

/**
 * Reserved semantic success color for genuine completion / healthy states.
 */
val SemanticSuccessLight = Color(0xFF5D7A52)
val SemanticSuccessDark = Color(0xFF8CB07D)

enum class AccentColorOption(
    val label: String,
    val lightAccent: Color,
    val lightSoft: Color,
    val darkAccent: Color,
    val darkSoft: Color,
    val amoledSoft: Color
) {
    TERRACOTTA(
        label = "Terracotta",
        lightAccent = Color(0xFFD99B78),
        lightSoft = Color(0xFFF4E6DF),
        darkAccent = Color(0xFFD99B78),
        darkSoft = Color(0xFF352620),
        amoledSoft = Color(0xFF281B16)
    ),
    OLIVE(
        label = "Sage",
        lightAccent = Color(0xFFA3BE9C),
        lightSoft = Color(0xFFE9F0E5),
        darkAccent = Color(0xFFA3BE9C),
        darkSoft = Color(0xFF242D20),
        amoledSoft = Color(0xFF1A2217)
    ),
    COBALT(
        label = "Mist Blue",
        lightAccent = Color(0xFF92B4D4),
        lightSoft = Color(0xFFE5EDF5),
        darkAccent = Color(0xFF92B4D4),
        darkSoft = Color(0xFF1E2833),
        amoledSoft = Color(0xFF151E27)
    ),
    PLUM(
        label = "Mauve",
        lightAccent = Color(0xFFC9A3B8),
        lightSoft = Color(0xFFF2E8ED),
        darkAccent = Color(0xFFC9A3B8),
        darkSoft = Color(0xFF30222A),
        amoledSoft = Color(0xFF24181F)
    ),
    AMBER(
        label = "Ochre",
        lightAccent = Color(0xFFDFB46E),
        lightSoft = Color(0xFFF6EEDF),
        darkAccent = Color(0xFFDFB46E),
        darkSoft = Color(0xFF332919),
        amoledSoft = Color(0xFF261E12)
    ),
    CRIMSON(
        label = "Coral",
        lightAccent = Color(0xFFDC8B86),
        lightSoft = Color(0xFFF7E7E3),
        darkAccent = Color(0xFFDC8B86),
        darkSoft = Color(0xFF36221E),
        amoledSoft = Color(0xFF281815)
    ),
    LAVENDER(
        label = "Lavender",
        lightAccent = Color(0xFFB3A5D8),
        lightSoft = Color(0xFFECE8F5),
        darkAccent = Color(0xFFB3A5D8),
        darkSoft = Color(0xFF292434),
        amoledSoft = Color(0xFF1E1A26)
    ),
    EUCALYPTUS(
        label = "Eucalyptus",
        lightAccent = Color(0xFF85BDB5),
        lightSoft = Color(0xFFE3F0EE),
        darkAccent = Color(0xFF85BDB5),
        darkSoft = Color(0xFF1D2C2A),
        amoledSoft = Color(0xFF14201F)
    ),
    SAND(
        label = "Sand",
        lightAccent = Color(0xFFD2C6B2),
        lightSoft = Color(0xFFF2EFE9),
        darkAccent = Color(0xFFD2C6B2),
        darkSoft = Color(0xFF2F2C26),
        amoledSoft = Color(0xFF22201C)
    ),
    OLIVE_GREEN(
        label = "Olive",
        lightAccent = Color(0xFFB5C28C),
        lightSoft = Color(0xFFECF0E2),
        darkAccent = Color(0xFFB5C28C),
        darkSoft = Color(0xFF292D1E),
        amoledSoft = Color(0xFF1E2216)
    ),
    ROSEWOOD(
        label = "Rosewood",
        lightAccent = Color(0xFFD499A4),
        lightSoft = Color(0xFFF5E8EB),
        darkAccent = Color(0xFFD499A4),
        darkSoft = Color(0xFF332125),
        amoledSoft = Color(0xFF26181B)
    ),
    MONOCHROME(
        label = "Monochrome",
        lightAccent = Color(0xFFD4D4CE),
        lightSoft = Color(0xFFEDEDEA),
        darkAccent = Color(0xFFD4D4CE),
        darkSoft = Color(0xFF2B2B28),
        amoledSoft = Color(0xFF1F1F1D)
    )
}

@Immutable
data class MorningColors(
    val background: Color,          // Canvas / surfaceContainerLowest
    val surface: Color,             // Secondary container / surfaceContainer
    val elevated: Color,            // Primary card surface / surfaceContainer
    val surfaceHigh: Color,         // Elevated sheet / dock / surfaceContainerHigh
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,            // Always #141311 for crisp pastel contrast
    val olive: Color,               // Semantic success / healthy completion
    val oliveSoft: Color,
    val border: Color,              // Subtle hairline border (used mainly in AMOLED & active states)
    val divider: Color,
    val track: Color,
    val danger: Color,              // Semantic warning #D4725C (never overridden by accent)
    val dangerSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val isDark: Boolean,
    val isAmoled: Boolean = false,
)

// Warm editorial Light palette
val LightMorningColors = MorningColors(
    background = Color(0xFFF7F5F0),
    surface = Color(0xFFEEEAE1),
    elevated = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE7E2D8),
    textPrimary = Color(0xFF292929),
    textSecondary = Color(0xFF88847D),
    textMuted = Color(0xFFA7A299),
    accent = AccentColorOption.TERRACOTTA.lightAccent,
    accentSoft = AccentColorOption.TERRACOTTA.lightSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessLight,
    oliveSoft = Color(0xFFE6EEE2),
    border = Color(0xFFE0DBD1),
    divider = Color(0xFFE9E4DC),
    track = Color(0xFFDFDAD0),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftLight,
    amber = Color(0xFFB8873D),
    amberSoft = Color(0xFFF4ECDA),
    isDark = false,
    isAmoled = false,
)

// Warm editorial charcoal Dark palette
val DarkMorningColors = MorningColors(
    background = Color(0xFF121210),
    surface = Color(0xFF252420),
    elevated = Color(0xFF1C1B18),
    surfaceHigh = Color(0xFF2A2925),
    textPrimary = Color(0xFFF2F0EA),
    textSecondary = Color(0xFF9C9A92),
    textMuted = Color(0xFF6F6D66),
    accent = AccentColorOption.TERRACOTTA.darkAccent,
    accentSoft = AccentColorOption.TERRACOTTA.darkSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessDark,
    oliveSoft = Color(0xFF222B1E),
    border = Color(0xFF2A2925),
    divider = Color(0xFF272622),
    track = Color(0xFF33312C),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftDark,
    amber = Color(0xFFD5A95E),
    amberSoft = Color(0xFF322A1B),
    isDark = true,
    isAmoled = false,
)

// True black AMOLED palette with crisp surface separation
val AmoledMorningColors = MorningColors(
    background = Color(0xFF000000),
    surface = Color(0xFF1D1C19),
    elevated = Color(0xFF141412),
    surfaceHigh = Color(0xFF22211E),
    textPrimary = Color(0xFFF2F0EA),
    textSecondary = Color(0xFF9C9A92),
    textMuted = Color(0xFF6B6962),
    accent = AccentColorOption.TERRACOTTA.darkAccent,
    accentSoft = AccentColorOption.TERRACOTTA.amoledSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessDark,
    oliveSoft = Color(0xFF192117),
    border = Color(0xFF242320),
    divider = Color(0xFF1E1D1A),
    track = Color(0xFF2B2A26),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftAmoled,
    amber = Color(0xFFD5A95E),
    amberSoft = Color(0xFF261F13),
    isDark = true,
    isAmoled = true,
)

// Cyber technical paper Light palette
val CyberLightMorningColors = MorningColors(
    background = Color(0xFFF2F3F5),
    surface = Color(0xFFE9ECF0),
    elevated = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE2E6EC),
    textPrimary = Color(0xFF14161A),
    textSecondary = Color(0xFF606774),
    textMuted = Color(0xFF8A92A0),
    accent = AccentColorOption.TERRACOTTA.lightAccent,
    accentSoft = AccentColorOption.TERRACOTTA.lightSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessLight,
    oliveSoft = Color(0xFFE3ECE0),
    border = Color(0xFFD8DCE3),
    divider = Color(0xFFE2E5EB),
    track = Color(0xFFD3D8E0),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftLight,
    amber = Color(0xFFB8873D),
    amberSoft = Color(0xFFF4ECDA),
    isDark = false,
    isAmoled = false,
)

// Cyber cold graphite Dark palette
val CyberDarkMorningColors = MorningColors(
    background = Color(0xFF090A0D),
    surface = Color(0xFF1A1D24),
    elevated = Color(0xFF13151A),
    surfaceHigh = Color(0xFF20242D),
    textPrimary = Color(0xFFF0F2F6),
    textSecondary = Color(0xFF8B93A3),
    textMuted = Color(0xFF5D6472),
    accent = AccentColorOption.TERRACOTTA.darkAccent,
    accentSoft = AccentColorOption.TERRACOTTA.darkSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessDark,
    oliveSoft = Color(0xFF1A2518),
    border = Color(0xFF262A33),
    divider = Color(0xFF1F232B),
    track = Color(0xFF2A2E38),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftDark,
    amber = Color(0xFFD5A95E),
    amberSoft = Color(0xFF2C2417),
    isDark = true,
    isAmoled = false,
)

// Cyber true-black AMOLED palette
val CyberAmoledMorningColors = MorningColors(
    background = Color(0xFF000000),
    surface = Color(0xFF15171B),
    elevated = Color(0xFF0D0E10),
    surfaceHigh = Color(0xFF1C1F24),
    textPrimary = Color(0xFFF0F2F6),
    textSecondary = Color(0xFF8B93A3),
    textMuted = Color(0xFF5D6472),
    accent = AccentColorOption.TERRACOTTA.darkAccent,
    accentSoft = AccentColorOption.TERRACOTTA.amoledSoft,
    onAccent = OnAccentCharcoal,
    olive = SemanticSuccessDark,
    oliveSoft = Color(0xFF152014),
    border = Color(0xFF222429),
    divider = Color(0xFF191B20),
    track = Color(0xFF262930),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftAmoled,
    amber = Color(0xFFD5A95E),
    amberSoft = Color(0xFF221B11),
    isDark = true,
    isAmoled = true,
)

// Curated Pop (5-color semantic neo-brutalist) hero palette
val PopButterYellow = Color(0xFFF6DC6B)
val PopMint = Color(0xFF8CE6B4)
val PopCoralPink = Color(0xFFF794B4)
val PopPeriwinkle = Color(0xFFA6ADFF)
val PopSoftTangerine = Color(0xFFFFB07C)

// Pop Light palette (#FAF7F0)
val PopLightMorningColors = MorningColors(
    background = Color(0xFFFAF7F0),
    surface = Color(0xFFF0ECE2),
    elevated = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE7E2D6),
    textPrimary = Color(0xFF141311),
    textSecondary = Color(0xFF56534C),
    textMuted = Color(0xFF7D7970),
    accent = PopButterYellow,
    accentSoft = Color(0xFFFBF0BD),
    onAccent = OnAccentCharcoal,
    olive = PopMint,
    oliveSoft = Color(0xFFD9F7E6),
    border = Color(0xFF141311),
    divider = Color(0xFF141311).copy(alpha = 0.22f),
    track = Color(0xFFE2DDD1),
    danger = SemanticWarning,
    dangerSoft = SemanticWarningSoftLight,
    amber = PopSoftTangerine,
    amberSoft = Color(0xFFFFE7D6),
    isDark = false,
    isAmoled = false,
)

// Pop Dark palette (#0D0D0F)
val PopDarkMorningColors = MorningColors(
    background = Color(0xFF0D0D0F),
    surface = Color(0xFF1C1C22),
    elevated = Color(0xFF141418),
    surfaceHigh = Color(0xFF23232A),
    textPrimary = Color(0xFFF7F5F0),
    textSecondary = Color(0xFFA6A49C),
    textMuted = Color(0xFF74726B),
    accent = PopButterYellow,
    accentSoft = Color(0xFF312C17),
    onAccent = OnAccentCharcoal,
    olive = PopMint,
    oliveSoft = Color(0xFF172D21),
    border = Color(0xFF38363F),
    divider = Color(0xFF2C2C34),
    track = Color(0xFF2A2A32),
    danger = PopCoralPink,
    dangerSoft = Color(0xFF361F28),
    amber = PopSoftTangerine,
    amberSoft = Color(0xFF362419),
    isDark = true,
    isAmoled = false,
)

// Pop AMOLED palette (#000000)
val PopAmoledMorningColors = MorningColors(
    background = Color(0xFF000000),
    surface = Color(0xFF16161B),
    elevated = Color(0xFF121216),
    surfaceHigh = Color(0xFF1E1E24),
    textPrimary = Color(0xFFF7F5F0),
    textSecondary = Color(0xFFA6A49C),
    textMuted = Color(0xFF74726B),
    accent = PopButterYellow,
    accentSoft = Color(0xFF292412),
    onAccent = OnAccentCharcoal,
    olive = PopMint,
    oliveSoft = Color(0xFF13241B),
    border = Color(0xFF38363F),
    divider = Color(0xFF25252C),
    track = Color(0xFF24242B),
    danger = PopCoralPink,
    dangerSoft = Color(0xFF2C1920),
    amber = PopSoftTangerine,
    amberSoft = Color(0xFF2B1D14),
    isDark = true,
    isAmoled = true,
)

val LocalMorningColors = staticCompositionLocalOf { LightMorningColors }
