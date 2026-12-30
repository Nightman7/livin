package com.morningos.app.wellbeing

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import com.morningos.app.data.local.ScreenTimeRecordEntity
import com.morningos.app.domain.AnalyticsEngine
import java.time.LocalDate
import java.time.ZoneId

object UsageStatsHelper {
    val SOCIAL_PACKAGES = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.google.android.youtube",
        "com.pinterest",
        "com.ss.android.ugc.trill"
    )

    fun isSystemLauncherOrOsApp(packageName: String, appName: String): Boolean {
        val lower = packageName.lowercase()
        val label = appName.lowercase()
        return lower.contains("launcher") ||
            lower.contains("systemui") ||
            lower.contains("settings") ||
            lower.contains("packageinstaller") ||
            lower.contains("permissioncontroller") ||
            label.contains("system launcher") ||
            label.contains("pixel launcher") ||
            label.contains("one ui home") ||
            label.contains("quickstep")
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityGuardEnabled(context: Context): Boolean {
        val expected = ComponentName(context, AppBlockerAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }

    fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun appLabel(context: Context, packageName: String): String {
        val known = when (packageName) {
            "com.instagram.android" -> "Instagram"
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill" -> "TikTok"
            "com.twitter.android" -> "X / Twitter"
            "com.reddit.frontpage" -> "Reddit"
            "com.facebook.katana" -> "Facebook"
            "com.snapchat.android" -> "Snapchat"
            "com.google.android.youtube" -> "YouTube"
            else -> null
        }
        if (known != null) return known
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(packageName, 0)
            }
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    fun queryTodayUsage(context: Context, epochDay: Long = AnalyticsEngine.todayEpochDay()): List<ScreenTimeRecordEntity> {
        if (!hasUsageAccess(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val date = LocalDate.ofEpochDay(epochDay)
        val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli().coerceAtMost(System.currentTimeMillis())
        if (endMs <= startMs) return emptyList()

        val events = usm.queryEvents(startMs, endMs)
        val event = UsageEvents.Event()
        val foregroundStart = mutableMapOf<String, Long>()
        val totalsMs = mutableMapOf<String, Long>()
        val launches = mutableMapOf<String, Int>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    foregroundStart[pkg] = event.timeStamp
                    launches[pkg] = (launches[pkg] ?: 0) + 1
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val started = foregroundStart.remove(pkg)
                    if (started != null && event.timeStamp > started) {
                        totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (event.timeStamp - started)
                    }
                }
            }
        }
        foregroundStart.forEach { (pkg, started) ->
            if (endMs > started) {
                totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (endMs - started)
            }
        }

        if (totalsMs.isEmpty()) {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
            stats.orEmpty().forEach { s ->
                if (s.totalTimeInForeground > 60_000L && s.packageName != context.packageName) {
                    totalsMs[s.packageName] = (totalsMs[s.packageName] ?: 0L) + s.totalTimeInForeground
                }
            }
        }

        return totalsMs
            .mapValues { (it.value / 60_000L).toInt() }
            .filterValues { it >= 1 }
            .entries
            .sortedByDescending { it.value }
            .take(30)
            .map { (pkg, mins) ->
                ScreenTimeRecordEntity(
                    id = "${epochDay}_$pkg",
                    packageName = pkg,
                    appName = appLabel(context, pkg),
                    epochDay = epochDay,
                    usageMinutes = mins,
                    launchCount = launches[pkg] ?: 0,
                    isSocialMedia = pkg in SOCIAL_PACKAGES,
                    updatedAt = System.currentTimeMillis()
                )
            }
    }

    /**
     * Fast foreground app lookup using UsageEvents over a short trailing window.
     * Returns null if no foreground transition occurred within lookbackMs.
     */
    fun getRecentForegroundPackage(context: Context, lookbackMs: Long = 60_000L): String? {
        if (!hasUsageAccess(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val endMs = System.currentTimeMillis()
        val startMs = (endMs - lookbackMs).coerceAtLeast(0L)
        val events = try {
            usm.queryEvents(startMs, endMs)
        } catch (_: Exception) {
            return null
        }
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED && event.timeStamp >= latestTs) {
                latestTs = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }
}
