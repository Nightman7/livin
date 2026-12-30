package com.morningos.app.service

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.morningos.app.MainActivity
import com.morningos.app.MorningOSApplication
import com.morningos.app.data.local.FocusMode
import com.morningos.app.data.local.FocusSessionEntity
import com.morningos.app.data.local.TimelineCategory
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.notifications.MorningOSNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ActiveFocusState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val mode: FocusMode = FocusMode.POMODORO_25,
    val plannedSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val taskId: String? = null,
    val taskTitle: String? = null,
    val distractionsCount: Int = 0,
    val notes: String = "",
    val startedAt: Long = 0L,
    val lastCompletedBanner: String? = null
)

/**
 * Shared focus timer state controller backed by Foreground Service so sessions
 * stay accurate when MORNINGOS is minimised or the screen locks.
 */
object FocusTimerController {
    private val _state = MutableStateFlow(ActiveFocusState())
    val state: StateFlow<ActiveFocusState> = _state.asStateFlow()

    fun updateState(transform: (ActiveFocusState) -> ActiveFocusState) {
        _state.value = transform(_state.value)
    }

    fun start(
        context: Context,
        mode: FocusMode,
        durationMinutes: Int,
        taskId: String?,
        taskTitle: String?,
        initialNote: String = ""
    ) {
        val totalSecs = (durationMinutes.coerceIn(1, 240)) * 60
        _state.value = ActiveFocusState(
            isActive = true,
            isPaused = false,
            mode = mode,
            plannedSeconds = totalSecs,
            remainingSeconds = totalSecs,
            elapsedSeconds = 0,
            taskId = taskId,
            taskTitle = taskTitle,
            distractionsCount = 0,
            notes = initialNote,
            startedAt = System.currentTimeMillis(),
            lastCompletedBanner = null
        )
        val intent = Intent(context, FocusTimerService::class.java).apply { action = FocusTimerService.ACTION_START }
        context.startForegroundService(intent)
    }

    fun togglePause(context: Context) {
        val cur = _state.value
        if (!cur.isActive) return
        _state.value = cur.copy(isPaused = !cur.isPaused)
        val intent = Intent(context, FocusTimerService::class.java).apply { action = FocusTimerService.ACTION_REFRESH }
        runCatching { context.startService(intent) }
    }

    fun addDistraction() {
        val cur = _state.value
        if (!cur.isActive) return
        _state.value = cur.copy(distractionsCount = cur.distractionsCount + 1)
    }

    fun updateNotes(note: String) {
        _state.value = _state.value.copy(notes = note)
    }

    fun stopAndSave(context: Context) {
        val intent = Intent(context, FocusTimerService::class.java).apply { action = FocusTimerService.ACTION_STOP_SAVE }
        runCatching { context.startService(intent) }
    }

    fun clearBanner() {
        _state.value = _state.value.copy(lastCompletedBanner = null)
    }
}

class FocusTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(MorningOSNotifications.NOTIF_ID_FOCUS_RUNNING, buildNotification(FocusTimerController.state.value))
                startTicking()
            }
            ACTION_PAUSE_TOGGLE -> {
                FocusTimerController.togglePause(this)
                updateNotification(FocusTimerController.state.value)
            }
            ACTION_REFRESH -> {
                updateNotification(FocusTimerController.state.value)
            }
            ACTION_STOP_SAVE -> {
                finishSession(completedNaturally = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (FocusTimerController.state.value.isActive) {
                delay(1000L)
                val cur = FocusTimerController.state.value
                if (!cur.isActive) break
                if (cur.isPaused) continue

                val nextRemaining = (cur.remainingSeconds - 1).coerceAtLeast(0)
                val nextElapsed = cur.elapsedSeconds + 1
                FocusTimerController.updateState {
                    it.copy(remainingSeconds = nextRemaining, elapsedSeconds = nextElapsed)
                }
                if (nextRemaining % 5 == 0 || nextRemaining <= 10) {
                    updateNotification(FocusTimerController.state.value)
                }
                if (nextRemaining == 0) {
                    finishSession(completedNaturally = true)
                    break
                }
            }
        }
    }

    private fun finishSession(completedNaturally: Boolean) {
        tickJob?.cancel()
        val snap = FocusTimerController.state.value
        val now = System.currentTimeMillis()
        val actualSecs = snap.elapsedSeconds.coerceAtLeast(0)

        FocusTimerController.updateState {
            ActiveFocusState(
                isActive = false,
                lastCompletedBanner = if (completedNaturally) {
                    "${snap.mode.label} complete · ${actualSecs / 60}m logged"
                } else if (actualSecs >= 60) {
                    "Session saved · ${actualSecs / 60}m logged"
                } else null
            )
        }

        val app = applicationContext as? MorningOSApplication
        if (app != null && (completedNaturally || actualSecs >= 30)) {
            serviceScope.launch(Dispatchers.IO) {
                app.container.database.focusDao().upsertSession(
                    FocusSessionEntity(
                        mode = snap.mode.name,
                        plannedMinutes = (snap.plannedSeconds / 60).coerceAtLeast(1),
                        actualSeconds = actualSecs,
                        taskId = snap.taskId,
                        taskTitle = snap.taskTitle,
                        category = if (snap.mode == FocusMode.BREAK) TimelineCategory.ENTERTAINMENT.name else TimelineCategory.WORK.name,
                        distractionsCount = snap.distractionsCount,
                        notes = snap.notes.trim(),
                        epochDay = AnalyticsEngine.todayEpochDay(),
                        startedAt = if (snap.startedAt > 0) snap.startedAt else now - actualSecs * 1000L,
                        completedAt = now,
                        wasCompleted = completedNaturally,
                        updatedAt = now
                    )
                )
                val prefs = app.container.preferences.preferences.first()
                if (completedNaturally && prefs.notificationsEnabled) {
                    val label = snap.taskTitle?.let { " on \"$it\"" } ?: ""
                    MorningOSNotifications.showSimple(
                        this@FocusTimerService,
                        MorningOSNotifications.CHANNEL_FOCUS,
                        MorningOSNotifications.NOTIF_ID_FOCUS_DONE,
                        "${snap.mode.label} complete",
                        "You stayed focused for ${AnalyticsEngine.formatMinutes(actualSecs / 60)}$label."
                    )
                }
                if (completedNaturally && prefs.vibrateOnFocusComplete) {
                    vibrateGently()
                }
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun vibrateGently() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun updateNotification(state: ActiveFocusState) {
        if (!state.isActive) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(MorningOSNotifications.NOTIF_ID_FOCUS_RUNNING, buildNotification(state))
    }

    private fun buildNotification(state: ActiveFocusState): android.app.Notification {
        val mins = state.remainingSeconds / 60
        val secs = state.remainingSeconds % 60
        val timeText = "%02d:%02d".format(mins, secs)
        val openPi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pausePi = PendingIntent.getBroadcast(
            this, 1,
            Intent(this, FocusActionReceiver::class.java).setAction(ACTION_PAUSE_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getBroadcast(
            this, 2,
            Intent(this, FocusActionReceiver::class.java).setAction(ACTION_STOP_SAVE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, MorningOSNotifications.CHANNEL_FOCUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("${state.mode.label} · $timeText${if (state.isPaused) " (Paused)" else ""}")
            .setContentText(state.taskTitle ?: "Stay with the work.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, if (state.isPaused) "Resume" else "Pause", pausePi)
            .addAction(0, "End", stopPi)
            .build()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.morningos.app.FOCUS_START"
        const val ACTION_PAUSE_TOGGLE = "com.morningos.app.FOCUS_PAUSE_TOGGLE"
        const val ACTION_REFRESH = "com.morningos.app.FOCUS_REFRESH"
        const val ACTION_STOP_SAVE = "com.morningos.app.FOCUS_STOP_SAVE"
    }
}

class FocusActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val svcIntent = Intent(context, FocusTimerService::class.java).setAction(action)
        runCatching { context.startService(svcIntent) }
    }
}
