package com.morningos.app.wellbeing

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.morningos.app.MainActivity
import com.morningos.app.MorningOSApplication
import com.morningos.app.R
import com.morningos.app.notifications.MorningOSNotifications
import com.morningos.app.service.FocusTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Coordinates the Accessibility-free "UPI-Safe Mode" monitor service.
 * Enforces whole-app daily limits, Focus locks, and First Win rules via UsageStatsManager only,
 * so banking/UPI apps never display an Accessibility warning.
 */
object UpiSafeGuardController {
    private const val PREF = "morningos_upi_safe_guard"
    private const val KEY_ENABLED = "upi_safe_enabled"

    @Volatile
    var isRunning: Boolean = false
        internal set

    fun isPersistedEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setPersistedEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun sync(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        setPersistedEnabled(appCtx, enabled)
        if (enabled && UsageStatsHelper.hasUsageAccess(appCtx)) {
            start(appCtx)
        } else {
            stop(appCtx)
        }
    }

    fun start(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (!UsageStatsHelper.hasUsageAccess(appCtx)) return false
        val intent = Intent(appCtx, UpiSafeGuardService::class.java).apply {
            action = UpiSafeGuardService.ACTION_START
        }
        return runCatching {
            appCtx.startForegroundService(intent)
            true
        }.getOrDefault(false)
    }

    fun stop(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            appCtx.stopService(Intent(appCtx, UpiSafeGuardService::class.java))
        }
        isRunning = false
    }
}

/**
 * Lightweight, screen-aware foreground monitor using UsageStatsManager only (zero Accessibility).
 * - Pauses polling immediately when the screen turns off.
 * - Reuses GuardCache, GuardOverrideState, and FocusGuardActivity so rules & Allow 5m stay identical.
 * - Defers cleanly when AppBlockerAccessibilityService is active to avoid duplicate launches.
 */
class UpiSafeGuardService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    @Volatile
    private var isScreenInteractive = true
    private var lastKnownForegroundPkg: String? = null
    private var lastUsageRefreshMs = 0L
    private var lastBlockLaunchMs = 0L
    private var cachedUsageMap: Map<String, Int> = emptyMap()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> isScreenInteractive = false
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> isScreenInteractive = true
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = pm?.isInteractive ?: true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            UpiSafeGuardController.setPersistedEnabled(this, false)
            UpiSafeGuardController.isRunning = false
            stopSelf()
            return START_NOT_STICKY
        }
        if (!UsageStatsHelper.hasUsageAccess(this)) {
            UpiSafeGuardController.isRunning = false
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        startForeground(NOTIF_ID, buildNotification())
        UpiSafeGuardController.isRunning = true

        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch { monitorLoop() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        UpiSafeGuardController.isRunning = false
        monitorJob?.cancel()
        scope.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun monitorLoop() {
        val app = applicationContext as? MorningOSApplication ?: return
        while (scope.isActive) {
            if (!isScreenInteractive) {
                delay(4_000L)
                continue
            }
            if (!UpiSafeGuardController.isPersistedEnabled(this) || !UsageStatsHelper.hasUsageAccess(this)) {
                stopSelf()
                return
            }

            // If user also has Reels Guard Accessibility enabled, let it handle blocking to prevent duplicates
            if (AppBlockerAccessibilityService.activeInstance != null) {
                delay(3_000L)
                continue
            }

            val recentPkg = UsageStatsHelper.getRecentForegroundPackage(this, lookbackMs = 60_000L)
            if (recentPkg != null) {
                lastKnownForegroundPkg = recentPkg
            }
            val fgPkg = lastKnownForegroundPkg
            val now = System.currentTimeMillis()

            if (fgPkg != null && fgPkg != packageName) {
                val prefsSnap = GuardCache.getSnapshot(this)
                val rule = prefsSnap.rules[fgPkg]
                val isInstagram = fgPkg == AppBlockerAccessibilityService.INSTAGRAM_PACKAGE
                val shouldCheck = rule?.isEnabled == true ||
                    (isInstagram && (prefsSnap.noIgBeforeFirstWin || prefsSnap.blockFullOnLimit))

                if (shouldCheck && !GuardOverrideState.isOverrideActive(this, fgPkg, now)) {
                    // Refresh UsageStats coarsely only while a guarded app is in foreground
                    if (now - lastUsageRefreshMs > 25_000L) {
                        lastUsageRefreshMs = now
                        val records = UsageStatsHelper.queryTodayUsage(this)
                        if (records.isNotEmpty()) {
                            cachedUsageMap = records.associate { it.packageName to it.usageMinutes }
                            app.container.database.wellbeingDao().upsertScreenTimeRecords(records)
                        }
                    }

                    val activeFocus = FocusTimerController.state.value.isActive
                    val focusBlock = activeFocus && (rule?.blockDuringFocus ?: false)
                    val firstWinBlock = isInstagram && prefsSnap.noIgBeforeFirstWin && !prefsSnap.firstWinDoneToday
                    val limit = rule?.dailyLimitMinutes ?: prefsSnap.defaultSocialLimit
                    val usedMinutes = cachedUsageMap[fgPkg] ?: prefsSnap.usageMinutes[fgPkg] ?: 0
                    val limitBlock = if (isInstagram) {
                        prefsSnap.blockFullOnLimit && usedMinutes >= limit
                    } else {
                        rule?.isEnabled == true && usedMinutes >= limit
                    }

                    if ((focusBlock || firstWinBlock || limitBlock) && now - lastBlockLaunchMs > 2_500L) {
                        lastBlockLaunchMs = now
                        val reason = when {
                            focusBlock -> FocusGuardActivity.REASON_FOCUS
                            firstWinBlock -> FocusGuardActivity.REASON_FIRST_WIN
                            else -> FocusGuardActivity.REASON_LIMIT
                        }
                        val appLabel = rule?.appName ?: UsageStatsHelper.appLabel(this, fgPkg)
                        val over = (usedMinutes - limit).coerceAtLeast(0)
                        launchGuardOrNotify(fgPkg, appLabel, reason, over)
                    }
                }
            }

            delay(1_500L)
        }
    }

    private fun launchGuardOrNotify(pkg: String, appLabel: String, reason: String, minutesOver: Int) {
        val guardIntent = Intent(this, FocusGuardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(FocusGuardActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(FocusGuardActivity.EXTRA_APP_NAME, appLabel)
            putExtra(FocusGuardActivity.EXTRA_REASON, reason)
            putExtra(FocusGuardActivity.EXTRA_MINUTES_OVER, minutesOver)
        }

        // If Display-over-other-apps is granted, Android allows immediate foreground launch
        val started = runCatching {
            if (UsageStatsHelper.hasOverlayPermission(this)) {
                startActivity(guardIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!started) {
            postGuardNotification(guardIntent, appLabel, reason, minutesOver)
        }
    }

    private fun postGuardNotification(
        guardIntent: Intent,
        appLabel: String,
        reason: String,
        minutesOver: Int
    ) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val pi = PendingIntent.getActivity(
            this,
            NOTIF_ID_ALERT,
            guardIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = when (reason) {
            FocusGuardActivity.REASON_FOCUS -> "Focus lock: pause $appLabel"
            FocusGuardActivity.REASON_FIRST_WIN -> "First Win required before $appLabel"
            else -> "$appLabel daily limit reached"
        }
        val body = when (reason) {
            FocusGuardActivity.REASON_FOCUS -> "Tap to return to your focus block."
            FocusGuardActivity.REASON_FIRST_WIN -> "Complete 1 morning step or task to unlock."
            else -> if (minutesOver > 0) "${minutesOver}m over limit. Tap to log Scroll Tax." else "Tap to pause and log Scroll Tax."
        }
        val notif = NotificationCompat.Builder(this, MorningOSNotifications.CHANNEL_WELLBEING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIF_ID_ALERT, notif)
        } catch (_: SecurityException) {
            // Respect revoked POST_NOTIFICATIONS permission gracefully
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            "UPI-Safe Guard",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps whole-app limits active using Usage Access only (no Accessibility warnings in UPI apps)."
            setShowBadge(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(): android.app.Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, UpiSafeGuardService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this,
            NOTIF_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("UPI-Safe Guard active")
            .setContentText("Whole-app limits via Usage Access · Zero UPI popups")
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    companion object {
        const val ACTION_START = "com.morningos.app.action.UPI_SAFE_START"
        const val ACTION_STOP = "com.morningos.app.action.UPI_SAFE_STOP"
        private const val CHANNEL_ID = "morningos_upi_safe_guard"
        private const val NOTIF_ID = 4301
        private const val NOTIF_ID_ALERT = 4302
    }
}
