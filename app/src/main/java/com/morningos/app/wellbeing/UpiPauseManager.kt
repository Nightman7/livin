package com.morningos.app.wellbeing

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.morningos.app.R
import java.util.concurrent.TimeUnit

/**
 * Coordinates the user-initiated "Pause for UPI" flow:
 * - Calls AccessibilityService.disableSelf() on the active Reels Guard instance (API 24+).
 * - Schedules a 3-minute local reminder notification via WorkManager pointing directly
 *   to Android Accessibility Settings so the user can manually re-enable Reels Guard.
 * - Never hides, spoofs, or bypasses payment-app security checks.
 */
object UpiPauseManager {
    private const val PREFS = "morningos_upi_pause"
    private const val KEY_PAUSED_AT = "paused_at_ms"
    private const val REMINDER_WORK_NAME = "upi_reenable_reels_guard"
    private const val CHANNEL_ID = "morningos_upi_reminder"
    private const val NOTIF_ID = 4208

    fun pauseForUpi(context: Context): Boolean {
        val service = AppBlockerAccessibilityService.activeInstance
        val disabled = if (service != null) {
            runCatching {
                service.dismissReelsOverlayImmediate()
                service.disableSelf()
                true
            }.getOrDefault(false)
        } else {
            false
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_PAUSED_AT, System.currentTimeMillis())
            .apply()

        scheduleReenableReminder(context)

        val msg = if (disabled) {
            "Reels Guard paused for UPI. Reminder in 3 min."
        } else {
            "Reels Guard is not running. Tap to open Accessibility settings."
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        return disabled
    }

    /**
     * Cleanly disables the active AccessibilityService when the user switches to UPI-Safe Mode
     * (no 3-minute re-enable reminder needed because UsageStats guard takes over immediately).
     */
    fun disableAccessibilityForUpiSafeMode(context: Context): Boolean {
        val service = AppBlockerAccessibilityService.activeInstance ?: return false
        return runCatching {
            service.dismissReelsOverlayImmediate()
            service.disableSelf()
            true
        }.getOrDefault(false)
    }

    private fun scheduleReenableReminder(context: Context) {
        val request = OneTimeWorkRequestBuilder<UpiReenableReminderWorker>()
            .setInitialDelay(3, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            REMINDER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun showReenableNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "UPI Pause Reminder",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminds you to re-enable Reels Guard after a UPI payment."
            }
            nm.createNotificationChannel(ch)
        }

        val settingsIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("UPI payment done? Re-enable Reels Guard")
            .setContentText("Tap to open Android Accessibility settings.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        try {
            nm.notify(NOTIF_ID, notif)
        } catch (_: SecurityException) {
            // Respect revoked POST_NOTIFICATIONS permission gracefully
        }
    }
}

class UpiReenableReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        UpiPauseManager.showReenableNotification(applicationContext)
        return Result.success()
    }
}

/**
 * Quick Settings Tile labelled "UPI Pause" so users can pause Reels Guard in one swipe
 * before opening a banking/UPI app, and re-enable it from Accessibility Settings after paying.
 */
class UpiPauseTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val isActive = AppBlockerAccessibilityService.activeInstance != null
        if (isActive) {
            UpiPauseManager.pauseForUpi(this)
        } else {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                startLegacyAccessibilitySettings(intent)
            }
        }
        updateTileState()
    }

    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startLegacyAccessibilitySettings(intent: Intent) {
        @Suppress("DEPRECATION")
        startActivityAndCollapse(intent)
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isActive = AppBlockerAccessibilityService.activeInstance != null
        tile.label = "UPI Pause"
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
