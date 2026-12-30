package com.morningos.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.AppStyle
import com.morningos.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "morningos_preferences")

enum class AiProviderType(val label: String, val defaultBaseUrl: String, val defaultModel: String) {
    GEMINI(
        label = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-2.5-flash"
    ),
    OPENAI_COMPATIBLE(
        label = "OpenAI / Mistral / Groq",
        defaultBaseUrl = "https://api.mistral.ai",
        defaultModel = "mistral-small-latest"
    ),
    CUSTOM(
        label = "Custom Endpoint",
        defaultBaseUrl = "",
        defaultModel = ""
    )
}

enum class DashboardModule(val id: String, val label: String) {
    DAILY_PROGRESS("progress", "Daily progress"),
    TOP_THREE("top_three", "Three Most Important Tasks"),
    MORNING_PROTOCOL("morning", "Morning protocol"),
    QUICK_FOCUS("focus", "Focus summary & start"),
    HABITS("habits", "Today's habits"),
    UPCOMING_TASKS("upcoming", "Upcoming tasks"),
    MOOD("mood", "Daily mood check-in"),
    ANTI_SCROLL("wellbeing", "Daily screen time"),
}

enum class AppIconStyle(val label: String, val shortLabel: String) {
    MONOCHROME_TINTED("Monochrome Tinted", "Mono"),
    SYSTEM("System", "System")
}

@androidx.annotation.Keep
enum class WidgetTheme(val label: String) {
    CRISP_WHITE("Crisp White"),
    DARK("Dark")
}

data class UserPreferences(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appStyle: AppStyle = AppStyle.EDITORIAL,
    val widgetTheme: WidgetTheme = WidgetTheme.CRISP_WHITE,
    val dividerStyle: com.morningos.app.ui.theme.DividerStyle = com.morningos.app.ui.theme.DividerStyle.AUTO,
    val accentColor: AccentColorOption = AccentColorOption.TERRACOTTA,
    val appIconStyle: AppIconStyle = AppIconStyle.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val dailyFocusGoalMinutes: Int = 120,
    val dailySocialLimitMinutes: Int = 30,
    val defaultBreakMinutes: Int = 5,
    val autoStartBreak: Boolean = true,
    val vibrateOnFocusComplete: Boolean = true,
    val noInstagramBeforeFirstWin: Boolean = true,
    val blockInstagramReelsOnly: Boolean = false,
    val allowOneReelNoScroll: Boolean = false,
    val blockFullAppOnLimit: Boolean = true,
    val upiSafeGuardEnabled: Boolean = false,
    val showSystemAppsInUsage: Boolean = false,
    val morningReminderMinutes: Int = 450, // 7:30 AM
    val smartRemindersEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val wellbeingAlertsEnabled: Boolean = true,
    val habitGraceDaysPerWeek: Int = 1,
    val aiProvider: AiProviderType = AiProviderType.GEMINI,
    val aiBaseUrl: String = AiProviderType.GEMINI.defaultBaseUrl,
    val aiModel: String = "",
    val aiFallbackModel: String = "",
    val aiTimeoutSeconds: Int = 25,
    val aiConnectionState: String = "NOT_CONNECTED", // NOT_CONNECTED, CONNECTED, ERROR
    val aiLastLatencyMs: Int = 0,
    val aiLastError: String = "",
    val aiMaskedKeyPreview: String = "",
    val aiShareTasksHabits: Boolean = true,
    val aiShareFocusWellbeing: Boolean = true,
    val aiShareMood: Boolean = false,
    val aiShareJournal: Boolean = false, // Privacy-first: OFF by default!
    val supabaseUrl: String = "",
    val supabaseEmail: String = "",
    val supabaseUserId: String = "",
    val autoSyncEnabled: Boolean = false,
    val lastSyncTimestamp: Long = 0L,
    val visibleDashboardModules: List<String> = DashboardModule.entries.map { it.id },
    val dashboardModuleOrder: List<String> = DashboardModule.entries.map { it.id },
    val onboardingCompleted: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val allIds = DashboardModule.entries.map { it.id }
        val rawModules = p[Keys.DASHBOARD_MODULES]
        val parsedVisible = if (rawModules.isNullOrBlank()) {
            allIds
        } else {
            rawModules.split(",").filter { id -> id in allIds }.distinct()
                .ifEmpty { allIds }
        }
        val rawOrder = p[Keys.DASHBOARD_MODULE_ORDER]
        val parsedOrder = if (rawOrder.isNullOrBlank()) {
            // Seed order from existing visible ordering + append hidden/new sections cleanly
            (parsedVisible + allIds.filterNot { it in parsedVisible }).distinct()
        } else {
            val saved = rawOrder.split(",").filter { id -> id in allIds }.distinct()
            (saved + allIds.filterNot { it in saved }).distinct()
        }
        UserPreferences(
            userName = p[Keys.USER_NAME] ?: "",
            themeMode = ThemeMode.entries.firstOrNull { it.name == p[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            appStyle = AppStyle.entries.firstOrNull { it.name == p[Keys.APP_STYLE] } ?: AppStyle.EDITORIAL,
            widgetTheme = WidgetTheme.entries.firstOrNull { it.name == p[Keys.WIDGET_THEME] } ?: WidgetTheme.CRISP_WHITE,
            dividerStyle = com.morningos.app.ui.theme.DividerStyle.entries.firstOrNull { it.name == p[Keys.DIVIDER_STYLE] }
                ?: com.morningos.app.ui.theme.DividerStyle.AUTO,
            accentColor = AccentColorOption.entries.firstOrNull { it.name == p[Keys.ACCENT_COLOR] } ?: AccentColorOption.TERRACOTTA,
            appIconStyle = AppIconStyle.entries.firstOrNull { it.name == p[Keys.APP_ICON_STYLE] } ?: AppIconStyle.SYSTEM,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            dailyFocusGoalMinutes = (p[Keys.DAILY_FOCUS_GOAL] ?: 120).coerceIn(15, 600),
            dailySocialLimitMinutes = (p[Keys.DAILY_SOCIAL_LIMIT] ?: 30).coerceIn(1, 360),
            defaultBreakMinutes = (p[Keys.DEFAULT_BREAK_MINUTES] ?: 5).coerceIn(2, 30),
            autoStartBreak = p[Keys.AUTO_START_BREAK] ?: true,
            vibrateOnFocusComplete = p[Keys.VIBRATE_ON_FINISH] ?: true,
            noInstagramBeforeFirstWin = p[Keys.NO_IG_BEFORE_WIN] ?: true,
            blockInstagramReelsOnly = p[Keys.BLOCK_REELS_ONLY] ?: false,
            allowOneReelNoScroll = p[Keys.ALLOW_ONE_REEL_NO_SCROLL] ?: false,
            blockFullAppOnLimit = p[Keys.BLOCK_FULL_ON_LIMIT] ?: true,
            upiSafeGuardEnabled = p[Keys.UPI_SAFE_GUARD] ?: false,
            showSystemAppsInUsage = p[Keys.SHOW_SYSTEM_APPS] ?: false,
            morningReminderMinutes = p[Keys.MORNING_REMINDER_MINUTES] ?: 450,
            smartRemindersEnabled = p[Keys.SMART_REMINDERS] ?: true,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            wellbeingAlertsEnabled = p[Keys.WELLBEING_ALERTS] ?: true,
            habitGraceDaysPerWeek = (p[Keys.HABIT_GRACE_DAYS] ?: 1).coerceIn(0, 3),
            aiProvider = AiProviderType.entries.firstOrNull { it.name == p[Keys.AI_PROVIDER] } ?: AiProviderType.GEMINI,
            aiBaseUrl = p[Keys.AI_BASE_URL] ?: AiProviderType.GEMINI.defaultBaseUrl,
            aiModel = p[Keys.AI_MODEL] ?: "",
            aiFallbackModel = p[Keys.AI_FALLBACK_MODEL] ?: "",
            aiTimeoutSeconds = (p[Keys.AI_TIMEOUT_SECS] ?: 25).coerceIn(10, 90),
            aiConnectionState = p[Keys.AI_CONN_STATE] ?: "NOT_CONNECTED",
            aiLastLatencyMs = p[Keys.AI_LATENCY_MS] ?: 0,
            aiLastError = p[Keys.AI_LAST_ERROR] ?: "",
            aiMaskedKeyPreview = p[Keys.AI_MASKED_KEY] ?: "",
            aiShareTasksHabits = p[Keys.AI_SHARE_TASKS] ?: true,
            aiShareFocusWellbeing = p[Keys.AI_SHARE_FOCUS] ?: true,
            aiShareMood = p[Keys.AI_SHARE_MOOD] ?: false,
            aiShareJournal = p[Keys.AI_SHARE_JOURNAL] ?: false,
            supabaseUrl = p[Keys.SUPABASE_URL] ?: "",
            supabaseEmail = p[Keys.SUPABASE_EMAIL] ?: "",
            supabaseUserId = p[Keys.SUPABASE_USER_ID] ?: "",
            autoSyncEnabled = p[Keys.AUTO_SYNC] ?: false,
            lastSyncTimestamp = p[Keys.LAST_SYNC] ?: 0L,
            visibleDashboardModules = parsedVisible,
            dashboardModuleOrder = parsedOrder,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
        )
    }

    suspend fun updateUserName(name: String) = context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    suspend fun updateThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun updateAppStyle(style: AppStyle) = context.dataStore.edit { it[Keys.APP_STYLE] = style.name }
    suspend fun updateWidgetTheme(theme: WidgetTheme) = context.dataStore.edit { it[Keys.WIDGET_THEME] = theme.name }
    suspend fun updateDividerStyle(style: com.morningos.app.ui.theme.DividerStyle) = context.dataStore.edit { it[Keys.DIVIDER_STYLE] = style.name }
    suspend fun updateAccentColor(option: AccentColorOption) = context.dataStore.edit { it[Keys.ACCENT_COLOR] = option.name }
    suspend fun updateAppIconStyle(style: AppIconStyle) = context.dataStore.edit { it[Keys.APP_ICON_STYLE] = style.name }
    suspend fun updateHapticsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    suspend fun updateDailyFocusGoal(minutes: Int) = context.dataStore.edit { it[Keys.DAILY_FOCUS_GOAL] = minutes.coerceIn(15, 600) }
    suspend fun updateDailySocialLimit(minutes: Int) = context.dataStore.edit { it[Keys.DAILY_SOCIAL_LIMIT] = minutes.coerceIn(1, 360) }
    suspend fun updateDefaultBreakMinutes(minutes: Int) = context.dataStore.edit { it[Keys.DEFAULT_BREAK_MINUTES] = minutes.coerceIn(2, 30) }
    suspend fun updateAutoStartBreak(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_START_BREAK] = enabled }
    suspend fun updateVibrateOnFinish(enabled: Boolean) = context.dataStore.edit { it[Keys.VIBRATE_ON_FINISH] = enabled }
    suspend fun updateNoInstagramBeforeFirstWin(enabled: Boolean) = context.dataStore.edit { it[Keys.NO_IG_BEFORE_WIN] = enabled }
    suspend fun updateBlockInstagramReelsOnly(enabled: Boolean) = context.dataStore.edit { it[Keys.BLOCK_REELS_ONLY] = enabled }
    suspend fun updateAllowOneReelNoScroll(enabled: Boolean) = context.dataStore.edit { it[Keys.ALLOW_ONE_REEL_NO_SCROLL] = enabled }
    suspend fun updateBlockFullAppOnLimit(enabled: Boolean) = context.dataStore.edit { it[Keys.BLOCK_FULL_ON_LIMIT] = enabled }
    suspend fun updateUpiSafeGuardEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.UPI_SAFE_GUARD] = enabled }
    suspend fun updateShowSystemAppsInUsage(enabled: Boolean) = context.dataStore.edit { it[Keys.SHOW_SYSTEM_APPS] = enabled }
    suspend fun updateMorningReminderMinutes(minutes: Int) = context.dataStore.edit { it[Keys.MORNING_REMINDER_MINUTES] = minutes.coerceIn(0, 1439) }
    suspend fun updateSmartReminders(enabled: Boolean) = context.dataStore.edit { it[Keys.SMART_REMINDERS] = enabled }
    suspend fun updateNotificationsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    suspend fun updateWellbeingAlerts(enabled: Boolean) = context.dataStore.edit { it[Keys.WELLBEING_ALERTS] = enabled }
    suspend fun updateHabitGraceDays(days: Int) = context.dataStore.edit { it[Keys.HABIT_GRACE_DAYS] = days.coerceIn(0, 3) }
    suspend fun updateDashboardLayout(orderedIds: List<String>, visibleIds: List<String>) = context.dataStore.edit {
        val allIds = DashboardModule.entries.map { m -> m.id }
        val cleanOrder = (orderedIds.filter { id -> id in allIds } + allIds).distinct()
        val cleanVisible = visibleIds.filter { id -> id in allIds }.distinct().ifEmpty { listOf(cleanOrder.first()) }
        it[Keys.DASHBOARD_MODULE_ORDER] = cleanOrder.joinToString(",")
        it[Keys.DASHBOARD_MODULES] = cleanVisible.joinToString(",")
    }
    suspend fun updateDashboardModules(ids: List<String>) = context.dataStore.edit {
        it[Keys.DASHBOARD_MODULES] = ids.joinToString(",")
    }
    suspend fun updateOnboardingCompleted(done: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }

    suspend fun updateAiConfig(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        fallbackModel: String = "",
        timeoutSeconds: Int = 25
    ) = context.dataStore.edit {
        it[Keys.AI_PROVIDER] = provider.name
        it[Keys.AI_BASE_URL] = baseUrl.trim()
        it[Keys.AI_MODEL] = model.trim()
        it[Keys.AI_FALLBACK_MODEL] = fallbackModel.trim()
        it[Keys.AI_TIMEOUT_SECS] = timeoutSeconds.coerceIn(10, 90)
    }

    suspend fun updateAiConnectionStatus(state: String, latencyMs: Int = 0, errorMessage: String = "") = context.dataStore.edit {
        it[Keys.AI_CONN_STATE] = state
        it[Keys.AI_LATENCY_MS] = latencyMs
        it[Keys.AI_LAST_ERROR] = errorMessage
    }

    suspend fun updateAiMaskedKey(masked: String) = context.dataStore.edit {
        it[Keys.AI_MASKED_KEY] = masked
    }

    suspend fun updateAiPrivacy(
        shareTasks: Boolean,
        shareFocus: Boolean,
        shareMood: Boolean,
        shareJournal: Boolean
    ) = context.dataStore.edit {
        it[Keys.AI_SHARE_TASKS] = shareTasks
        it[Keys.AI_SHARE_FOCUS] = shareFocus
        it[Keys.AI_SHARE_MOOD] = shareMood
        it[Keys.AI_SHARE_JOURNAL] = shareJournal
    }

    suspend fun updateSupabaseAccount(url: String, email: String, userId: String) = context.dataStore.edit {
        it[Keys.SUPABASE_URL] = url.trim().trimEnd('/')
        it[Keys.SUPABASE_EMAIL] = email.trim()
        it[Keys.SUPABASE_USER_ID] = userId.trim()
    }

    suspend fun updateAutoSync(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    suspend fun updateLastSync(timestamp: Long) = context.dataStore.edit { it[Keys.LAST_SYNC] = timestamp }

    suspend fun clearAll() = context.dataStore.edit { it.clear() }

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_STYLE = stringPreferencesKey("app_style")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val DIVIDER_STYLE = stringPreferencesKey("divider_style")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DAILY_FOCUS_GOAL = intPreferencesKey("daily_focus_goal_min")
        val DAILY_SOCIAL_LIMIT = intPreferencesKey("daily_social_limit_min")
        val DEFAULT_BREAK_MINUTES = intPreferencesKey("default_break_min")
        val AUTO_START_BREAK = booleanPreferencesKey("auto_start_break")
        val VIBRATE_ON_FINISH = booleanPreferencesKey("vibrate_on_finish")
        val NO_IG_BEFORE_WIN = booleanPreferencesKey("no_ig_before_first_win")
        val BLOCK_REELS_ONLY = booleanPreferencesKey("block_reels_only")
        val ALLOW_ONE_REEL_NO_SCROLL = booleanPreferencesKey("allow_one_reel_no_scroll")
        val BLOCK_FULL_ON_LIMIT = booleanPreferencesKey("block_full_on_limit")
        val UPI_SAFE_GUARD = booleanPreferencesKey("upi_safe_guard_enabled")
        val SHOW_SYSTEM_APPS = booleanPreferencesKey("show_system_apps")
        val MORNING_REMINDER_MINUTES = intPreferencesKey("morning_reminder_min")
        val SMART_REMINDERS = booleanPreferencesKey("smart_reminders")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val WELLBEING_ALERTS = booleanPreferencesKey("wellbeing_alerts")
        val HABIT_GRACE_DAYS = intPreferencesKey("habit_grace_days")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_FALLBACK_MODEL = stringPreferencesKey("ai_fallback_model")
        val AI_TIMEOUT_SECS = intPreferencesKey("ai_timeout_secs")
        val AI_CONN_STATE = stringPreferencesKey("ai_conn_state")
        val AI_LATENCY_MS = intPreferencesKey("ai_latency_ms")
        val AI_LAST_ERROR = stringPreferencesKey("ai_last_error")
        val AI_MASKED_KEY = stringPreferencesKey("ai_masked_key")
        val AI_SHARE_TASKS = booleanPreferencesKey("ai_share_tasks")
        val AI_SHARE_FOCUS = booleanPreferencesKey("ai_share_focus")
        val AI_SHARE_MOOD = booleanPreferencesKey("ai_share_mood")
        val AI_SHARE_JOURNAL = booleanPreferencesKey("ai_share_journal")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_EMAIL = stringPreferencesKey("supabase_email")
        val SUPABASE_USER_ID = stringPreferencesKey("supabase_user_id")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val LAST_SYNC = longPreferencesKey("last_sync_ts")
        val DASHBOARD_MODULES = stringPreferencesKey("dashboard_modules")
        val DASHBOARD_MODULE_ORDER = stringPreferencesKey("dashboard_module_order")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
