package com.morningos.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.morningos.app.MainActivity
import com.morningos.app.R
import com.morningos.app.wellbeing.FocusGuardActivity

object MorningOSNotifications {
    const val CHANNEL_FOCUS = "morningos_focus"
    const val CHANNEL_ROUTINE = "morningos_routine"
    const val CHANNEL_HABITS = "morningos_habits"
    const val CHANNEL_WELLBEING = "morningos_wellbeing"

    const val NOTIF_ID_FOCUS_RUNNING = 1001
    const val NOTIF_ID_FOCUS_DONE = 1002
    const val NOTIF_ID_ROUTINE = 2001
    const val NOTIF_ID_HABIT = 2002
    const val NOTIF_ID_WELLBEING = 3001

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_FOCUS,
                context.getString(R.string.channel_focus_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = context.getString(R.string.channel_focus_desc) },
            NotificationChannel(
                CHANNEL_ROUTINE,
                context.getString(R.string.channel_routine_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.channel_routine_desc) },
            NotificationChannel(
                CHANNEL_HABITS,
                context.getString(R.string.channel_habits_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.channel_habits_desc) },
            NotificationChannel(
                CHANNEL_WELLBEING,
                context.getString(R.string.channel_wellbeing_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = context.getString(R.string.channel_wellbeing_desc) },
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun canPost(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSimple(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!canPost(context)) return
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; fail gracefully.
        }
    }

    fun showScrollTaxAlert(context: Context, appName: String, usageMinutes: Int, limitMinutes: Int) {
        if (!canPost(context)) return
        val intent = Intent(context, FocusGuardActivity::class.java).apply {
            putExtra(FocusGuardActivity.EXTRA_APP_NAME, appName)
            putExtra(FocusGuardActivity.EXTRA_MINUTES_OVER, (usageMinutes - limitMinutes).coerceAtLeast(1))
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_WELLBEING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_WELLBEING)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Scroll Tax: $appName limit reached")
            .setContentText("${usageMinutes}m today (limit ${limitMinutes}m). Tap to log what you were looking for.")
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_WELLBEING, notif)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; fail gracefully.
        }
    }
}
