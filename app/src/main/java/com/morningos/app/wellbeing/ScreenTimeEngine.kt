package com.morningos.app.wellbeing

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.morningos.app.data.local.AppCategory
import com.morningos.app.data.local.DailyAppUsageSnapshotEntity
import com.morningos.app.data.local.DailyScreenSnapshotEntity
import com.morningos.app.data.local.ScreenTimeRecordEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

data class ReconstructedDayResult(
    val daySnapshot: DailyScreenSnapshotEntity,
    val appSnapshots: List<DailyAppUsageSnapshotEntity>,
    val legacyRecords: List<ScreenTimeRecordEntity>
)

/**
 * Pure, unit-testable helpers for Screen Time interval splitting, category mapping,
 * JSON persistence, and honest baseline comparisons.
 */
object ScreenTimeAggregator {
    const val HOUR_MS = 3_600_000L
    const val DAY_HOURS = 24
    const val WAKE_DEBOUNCE_MS = 5_000L
    const val OPEN_DEBOUNCE_MS = 2_000L

    private val SOCIAL_HINT = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.snapchat.android",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.discord",
        "com.pinterest",
        "com.linkedin.android",
        "com.instagram.barcelona"
    )

    private val VIDEO_AUDIO_HINT = setOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.jio.media.ondemand",
        "com.apple.android.music",
        "org.videolan.vlc",
        "tv.twitch.android.app"
    )

    private val PRODUCTIVITY_HINT = setOf(
        "com.google.android.gm",
        "com.google.android.calendar",
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.keep",
        "notion.id",
        "md.obsidian",
        "com.microsoft.office.outlook",
        "com.microsoft.teams",
        "com.slack",
        "com.todoist",
        "com.anydo",
        "com.ticktick.task",
        "com.google.android.apps.tasks",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.openai.chatgpt",
        "com.anthropic.claude"
    )

    fun classifyCategory(
        systemCategory: Int,
        packageName: String,
        overrideCategory: AppCategory? = null
    ): AppCategory {
        if (overrideCategory != null) return overrideCategory
        val pkg = packageName.lowercase()
        when (pkg) {
            in SOCIAL_HINT -> return AppCategory.SOCIAL
            in VIDEO_AUDIO_HINT -> return AppCategory.VIDEO_AUDIO
            in PRODUCTIVITY_HINT -> return AppCategory.PRODUCTIVITY
        }
        return when (systemCategory) {
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO -> AppCategory.VIDEO_AUDIO
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            else -> when {
                pkg.contains("game") || pkg.contains("clash") || pkg.contains("pubg") -> AppCategory.GAMES
                pkg.contains("music") || pkg.contains("video") || pkg.contains("player") || pkg.contains("podcast") -> AppCategory.VIDEO_AUDIO
                pkg.contains("mail") || pkg.contains("docs") || pkg.contains("notes") || pkg.contains("calendar") -> AppCategory.PRODUCTIVITY
                pkg.contains("chat") || pkg.contains("social") || pkg.contains("gram") || pkg.contains("messenger") -> AppCategory.SOCIAL
                else -> AppCategory.OTHER
            }
        }
    }

    /**
     * Clips [intervalStartMs, intervalEndMs] strictly to [dayStartMs, dayEndMs]
     * and distributes milliseconds accurately into 24 hourly buckets.
     * Returns the total clipped duration added (ms).
     */
    fun clipIntervalToHourBuckets(
        intervalStartMs: Long,
        intervalEndMs: Long,
        dayStartMs: Long,
        dayEndMs: Long,
        outBuckets24: LongArray
    ): Long {
        val clampedStart = intervalStartMs.coerceAtLeast(dayStartMs)
        val clampedEnd = intervalEndMs.coerceAtMost(dayEndMs)
        if (clampedEnd <= clampedStart) return 0L

        var cursor = clampedStart
        var totalAdded = 0L
        while (cursor < clampedEnd) {
            val hourIdx = ((cursor - dayStartMs) / HOUR_MS).toInt().coerceIn(0, DAY_HOURS - 1)
            val nextHourBoundary = dayStartMs + (hourIdx + 1) * HOUR_MS
            val sliceEnd = clampedEnd.coerceAtMost(nextHourBoundary)
            val delta = sliceEnd - cursor
            if (delta > 0L) {
                outBuckets24[hourIdx] += delta
                totalAdded += delta
            }
            cursor = sliceEnd
        }
        return totalAdded
    }

    /**
     * Honest week-over-week comparison based on daily averages over days WITH recorded data.
     * Returns null when either week lacks baseline data (never invents percentages).
     */
    fun computeWeekComparisonPct(
        currentTotalMs: Long,
        currentDaysWithData: Int,
        previousTotalMs: Long,
        previousDaysWithData: Int
    ): Int? {
        if (currentDaysWithData <= 0 || previousDaysWithData < 2 || previousTotalMs <= 0L) return null
        val curAvg = currentTotalMs.toDouble() / currentDaysWithData
        val prevAvg = previousTotalMs.toDouble() / previousDaysWithData
        if (prevAvg <= 0.0) return null
        return (((curAvg - prevAvg) / prevAvg) * 100.0).toInt()
    }

    fun encodeHourlyCategoryBuckets(buckets: Array<MutableMap<AppCategory, Long>>): String {
        val arr = JSONArray()
        for (h in 0 until DAY_HOURS) {
            val obj = JSONObject()
            val map = buckets.getOrNull(h)
            map?.forEach { (cat, ms) ->
                if (ms > 0L) obj.put(cat.name, ms)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeHourlyCategoryBuckets(json: String): List<Map<AppCategory, Long>> {
        if (json.isBlank()) return List(DAY_HOURS) { emptyMap() }
        return runCatching {
            val arr = JSONArray(json)
            List(DAY_HOURS) { h ->
                val obj = arr.optJSONObject(h) ?: return@List emptyMap()
                val out = mutableMapOf<AppCategory, Long>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optLong(k, 0L)
                    if (v > 0L) {
                        val cat = AppCategory.fromName(k)
                        out[cat] = (out[cat] ?: 0L) + v
                    }
                }
                out
            }
        }.getOrElse { List(DAY_HOURS) { emptyMap() } }
    }

    fun encodeCategoryTotals(totals: Map<AppCategory, Long>): String {
        val obj = JSONObject()
        totals.forEach { (cat, ms) ->
            if (ms > 0L) obj.put(cat.name, ms)
        }
        return obj.toString()
    }

    fun encodeHourlyArray(buckets: LongArray): String {
        val arr = JSONArray()
        for (h in 0 until DAY_HOURS) {
            arr.put(buckets.getOrElse(h) { 0L })
        }
        return arr.toString()
    }

    fun decodeHourlyArray(json: String): LongArray {
        val out = LongArray(DAY_HOURS)
        if (json.isBlank()) return out
        runCatching {
            val arr = JSONArray(json)
            for (h in 0 until minOf(arr.length(), DAY_HOURS)) {
                out[h] = arr.optLong(h, 0L).coerceAtLeast(0L)
            }
        }
        return out
    }
}

object ScreenTimeEngine {
    /**
     * Reconstructs exact foreground intervals, 24 hourly category buckets, debounced screen wakes,
     * and canonical app labels for a single local calendar day [epochDay].
     *
     * Must always be called off the main thread (Dispatchers.IO / Dispatchers.Default).
     */
    fun queryDaySnapshot(
        context: Context,
        epochDay: Long,
        overrides: Map<String, AppCategory> = emptyMap(),
        notificationCount: Int? = null
    ): ReconstructedDayResult? {
        if (!UsageStatsHelper.hasUsageAccess(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null

        val zone = ZoneId.systemDefault()
        val date = LocalDate.ofEpochDay(epochDay)
        val dayStartMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val dayEndMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli().coerceAtMost(nowMs)
        if (dayEndMs <= dayStartMs) return null

        // Look back up to 12 hours so sessions crossing midnight are clipped accurately
        val lookbackMs = (dayStartMs - 12L * ScreenTimeAggregator.HOUR_MS).coerceAtLeast(0L)
        val events = usm.queryEvents(lookbackMs, dayEndMs)
        val event = UsageEvents.Event()

        val activeStartByPkg = mutableMapOf<String, Long>()
        val lastResumeByPkg = mutableMapOf<String, Long>()
        var lastForegroundPkg: String? = null
        val appHourlyMs = mutableMapOf<String, LongArray>()
        val appTotalsMs = mutableMapOf<String, Long>()
        val appOpens = mutableMapOf<String, Int>()

        var screenWakes = 0
        var lastWakeMs = 0L
        var firstWakeMs: Long? = null
        var sawKeyguardHidden = false

        fun closeInterval(pkg: String, endTimestamp: Long) {
            val started = activeStartByPkg.remove(pkg) ?: return
            if (pkg == context.packageName) return
            val buckets = appHourlyMs.getOrPut(pkg) { LongArray(ScreenTimeAggregator.DAY_HOURS) }
            val added = ScreenTimeAggregator.clipIntervalToHourBuckets(
                intervalStartMs = started,
                intervalEndMs = endTimestamp,
                dayStartMs = dayStartMs,
                dayEndMs = dayEndMs,
                outBuckets24 = buckets
            )
            if (added > 0L) {
                appTotalsMs[pkg] = (appTotalsMs[pkg] ?: 0L) + added
            }
        }

        fun closeAllActive(endTimestamp: Long) {
            val keys = activeStartByPkg.keys.toList()
            keys.forEach { closeInterval(it, endTimestamp) }
            lastForegroundPkg = null
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val ts = event.timeStamp
            val pkg = event.packageName

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (pkg.isNullOrBlank()) continue
                    if (pkg == context.packageName) {
                        // Do not count MORNINGOS or its blocker overlay as third-party usage; close previous app
                        closeAllActive(ts)
                        continue
                    }
                    // Ignore duplicate RESUMED for same already-active package to avoid double counting
                    if (!activeStartByPkg.containsKey(pkg)) {
                        activeStartByPkg[pkg] = ts
                    }
                    if (ts >= dayStartMs) {
                        val prevTs = lastResumeByPkg[pkg] ?: 0L
                        if (pkg != lastForegroundPkg || ts - prevTs > ScreenTimeAggregator.OPEN_DEBOUNCE_MS) {
                            appOpens[pkg] = (appOpens[pkg] ?: 0) + 1
                        }
                        lastResumeByPkg[pkg] = ts
                    }
                    lastForegroundPkg = pkg
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (pkg.isNullOrBlank()) continue
                    closeInterval(pkg, ts)
                    if (lastForegroundPkg == pkg) lastForegroundPkg = null
                }

                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN -> {
                    // Close all active sessions immediately when screen locks or turns off
                    closeAllActive(ts)
                }

                UsageEvents.Event.KEYGUARD_HIDDEN -> {
                    if (ts >= dayStartMs) {
                        sawKeyguardHidden = true
                        if (ts - lastWakeMs > ScreenTimeAggregator.WAKE_DEBOUNCE_MS) {
                            screenWakes++
                            lastWakeMs = ts
                            if (firstWakeMs == null) firstWakeMs = ts
                        }
                    }
                }

                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    if (ts >= dayStartMs && !sawKeyguardHidden) {
                        if (ts - lastWakeMs > ScreenTimeAggregator.WAKE_DEBOUNCE_MS) {
                            screenWakes++
                            lastWakeMs = ts
                            if (firstWakeMs == null) firstWakeMs = ts
                        }
                    }
                }
            }
        }
        // Close remaining open intervals cleanly at dayEndMs (now or midnight)
        closeAllActive(dayEndMs)

        // Filter out micro-glitches under 15 seconds while keeping real short opens
        val filteredTotals = appTotalsMs.filterValues { it >= 15_000L }

        val pm = context.packageManager
        val appSnapshots = mutableListOf<DailyAppUsageSnapshotEntity>()
        val categoryTotals = mutableMapOf<AppCategory, Long>()
        val hourlyCategoryBuckets = Array(ScreenTimeAggregator.DAY_HOURS) { mutableMapOf<AppCategory, Long>() }
        var totalDurationMs = 0L
        var totalOpens = 0
        val nowStamp = System.currentTimeMillis()

        filteredTotals.entries.sortedByDescending { it.value }.forEach { (pkg, fgMs) ->
            val info = getAppInfoSafe(pm, pkg)
            val label = try {
                info?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }?.let { AppIconCache.canonicalAppLabel(it) }
            } catch (_: Exception) {
                null
            } ?: UsageStatsHelper.appLabel(context, pkg)

            val sysCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info != null) {
                info.category
            } else {
                ApplicationInfo.CATEGORY_UNDEFINED
            }
            val effectiveCat = ScreenTimeAggregator.classifyCategory(
                systemCategory = sysCat,
                packageName = pkg,
                overrideCategory = overrides[pkg]
            )
            val autoCat = ScreenTimeAggregator.classifyCategory(
                systemCategory = sysCat,
                packageName = pkg,
                overrideCategory = null
            )
            val buckets = appHourlyMs[pkg] ?: LongArray(ScreenTimeAggregator.DAY_HOURS)
            val opens = appOpens[pkg] ?: 0
            val mins = ((fgMs + 30_000L) / 60_000L).toInt().coerceAtLeast(if (fgMs >= 30_000L) 1 else 0)

            // Reconcile category totals strictly from app totals (zero double counting)
            categoryTotals[effectiveCat] = (categoryTotals[effectiveCat] ?: 0L) + fgMs
            for (h in 0 until ScreenTimeAggregator.DAY_HOURS) {
                val hMs = buckets[h]
                if (hMs > 0L) {
                    val m = hourlyCategoryBuckets[h]
                    m[effectiveCat] = (m[effectiveCat] ?: 0L) + hMs
                }
            }
            totalDurationMs += fgMs
            totalOpens += opens

            appSnapshots.add(
                DailyAppUsageSnapshotEntity(
                    id = "${epochDay}_$pkg",
                    epochDay = epochDay,
                    packageName = pkg,
                    appName = label,
                    foregroundMs = fgMs,
                    usageMinutes = mins,
                    openCount = opens,
                    category = autoCat.name,
                    hourlyMsJson = ScreenTimeAggregator.encodeHourlyArray(buckets),
                    updatedAt = nowStamp
                )
            )
        }

        val totalMinutes = ((totalDurationMs + 30_000L) / 60_000L).toInt()
        val avgSessionSec = if (totalOpens > 0) (totalDurationMs / 1000L / totalOpens).toInt() else null

        val daySnapshot = DailyScreenSnapshotEntity(
            epochDay = epochDay,
            totalDurationMs = totalDurationMs,
            totalMinutes = totalMinutes,
            screenWakes = screenWakes,
            firstWakeTimestampMs = firstWakeMs,
            avgSessionSeconds = avgSessionSec,
            notificationCount = notificationCount,
            hourlyBucketsJson = ScreenTimeAggregator.encodeHourlyCategoryBuckets(hourlyCategoryBuckets),
            categoryTotalsJson = ScreenTimeAggregator.encodeCategoryTotals(categoryTotals),
            updatedAt = nowStamp
        )

        // Keep legacy screen_time_records synchronized for WeeklyIntelligenceReport & GuardCache
        val legacy = appSnapshots
            .filter { it.usageMinutes >= 1 }
            .take(40)
            .map { a ->
                val effective = overrides[a.packageName] ?: AppCategory.fromName(a.category)
                ScreenTimeRecordEntity(
                    id = a.id,
                    packageName = a.packageName,
                    appName = a.appName,
                    epochDay = epochDay,
                    usageMinutes = a.usageMinutes,
                    launchCount = a.openCount,
                    isSocialMedia = effective == AppCategory.SOCIAL || a.packageName in UsageStatsHelper.SOCIAL_PACKAGES,
                    updatedAt = nowStamp
                )
            }

        return ReconstructedDayResult(
            daySnapshot = daySnapshot,
            appSnapshots = appSnapshots,
            legacyRecords = legacy
        )
    }

    private fun getAppInfoSafe(pm: PackageManager, pkg: String): ApplicationInfo? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(pkg, 0)
        }
    } catch (_: Exception) {
        null
    }
}
