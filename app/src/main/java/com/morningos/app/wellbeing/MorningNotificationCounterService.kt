package com.morningos.app.wellbeing

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.local.NotificationEventMetaEntity
import com.morningos.app.domain.AnalyticsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Strictly opt-in metadata-only notification counter.
 *
 * Privacy guarantee:
 * - Only stores packageName, local epochDay, and timestampMs.
 * - NEVER reads notification extras, title, body text, sender, actions, or private content.
 * - Never sends data off the device.
 */
class MorningNotificationCounterService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName) return
        // Ignore ongoing persistent notifications (e.g. music player/timer updates) to avoid inflation
        if (sbn.isOngoing) return

        val app = applicationContext as? MorningOSApplication ?: return
        val epochDay = AnalyticsEngine.todayEpochDay()
        val ts = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        serviceScope.launch {
            runCatching {
                app.container.database.wellbeingDao().insertNotificationMeta(
                    NotificationEventMetaEntity(
                        packageName = pkg,
                        epochDay = epochDay,
                        timestampMs = ts
                    )
                )
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            val expected = ComponentName(context, MorningNotificationCounterService::class.java).flattenToString()
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(flat)
            while (splitter.hasNext()) {
                val component = splitter.next()
                if (component.equals(expected, ignoreCase = true) ||
                    component.contains(MorningNotificationCounterService::class.java.simpleName)
                ) {
                    return true
                }
            }
            return false
        }

        fun settingsIntent(): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
