package com.morningos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningos.app.data.local.AppCategory
import com.morningos.app.data.local.BlockedAppEntity
import com.morningos.app.data.local.DailyAppUsageSnapshotEntity
import com.morningos.app.data.prefs.AppIconStyle
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.ScreenTimeUiState
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.morningSwitchColors
import com.morningos.app.ui.theme.tabular
import com.morningos.app.wellbeing.MorningNotificationCounterService
import com.morningos.app.wellbeing.ScreenTimeAggregator
import com.morningos.app.wellbeing.UsageStatsHelper
import com.morningos.app.wellbeing.rememberAppIcon
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class AggregatedAppRow(
    val packageName: String,
    val appName: String,
    val foregroundMs: Long,
    val openCount: Int,
    val category: AppCategory,
    val isOverridden: Boolean
)

/**
 * Strict single-accent tonal mapping for Insights > Wellbeing.
 * Uses only alpha variations of the selected global Accent Color (no off-palette hues).
 */
fun wellbeingCategoryColor(category: AppCategory, accent: Color): Color = when (category) {
    AppCategory.SOCIAL -> accent
    AppCategory.VIDEO_AUDIO -> accent.copy(alpha = 0.65f)
    AppCategory.PRODUCTIVITY -> accent.copy(alpha = 0.45f)
    AppCategory.GAMES -> accent.copy(alpha = 0.35f)
    AppCategory.OTHER -> accent.copy(alpha = 0.25f)
}

/**
 * Rounded launcher icon with async LRU caching and 2 user-selectable styles:
 * - MONOCHROME_TINTED: desaturates real system launcher icon inside a subtle tonal square
 * - SYSTEM: unmodified real system launcher icon
 */
@Composable
fun RealAppIcon(
    packageName: String,
    appName: String,
    tintColor: Color,
    softBgColor: Color,
    appIconStyle: AppIconStyle = AppIconStyle.SYSTEM,
    size: Dp = 40.dp
) {
    val loaded = rememberAppIcon(packageName, appIconStyle)
    val shape = RoundedCornerShape(12.dp)
    val isDark = MorningTheme.colors.isDark
    val tonalSquareBg = if (isDark) Color(0xFF1F1E1A) else Color(0xFFF0EDE6)
    val monoTint = if (isDark) Color(0xFFF2F0EA) else Color(0xFF141311)

    if (loaded != null) {
        val useDesaturated = appIconStyle == AppIconStyle.MONOCHROME_TINTED
        val colorFilter = if (useDesaturated) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
        val bg = if (useDesaturated) tonalSquareBg else Color.Transparent
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = loaded.bitmap,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.size(size)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(if (appIconStyle == AppIconStyle.SYSTEM) softBgColor else tonalSquareBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = if (appIconStyle == AppIconStyle.SYSTEM) tintColor else monoTint
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenTimeAnalyticsCard(
    screenTimeState: ScreenTimeUiState,
    todayEpochDay: Long,
    blockedApps: List<BlockedAppEntity>,
    hideSystemApps: Boolean,
    appIconStyle: AppIconStyle = AppIconStyle.SYSTEM,
    onChangeAppIconStyle: (AppIconStyle) -> Unit = {},
    onToggleHideSystemApps: () -> Unit,
    onOpenAppDetail: (AggregatedAppRow) -> Unit,
    onRequestEnableUsageAccess: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accent = MorningTheme.colors.accent

    var mode by remember { mutableIntStateOf(0) } // 0 = Week, 1 = Day
    var weekOffset by remember { mutableIntStateOf(0) } // 0 = current week, -1 = last week, ...
    var dayOffset by remember { mutableIntStateOf(0) } // 0 = today, -1 = yesterday, ...
    var selectedChartIdx by remember { mutableIntStateOf(-1) }
    var selectedCategoryFilter by remember { mutableStateOf<AppCategory?>(null) }
    var sortByOpens by remember { mutableStateOf(false) }
    var showNotifDisclosure by remember { mutableStateOf(false) }

    val snapshotByDay = remember(screenTimeState.dailySnapshots) {
        screenTimeState.dailySnapshots.associateBy { it.epochDay }
    }
    val todayDate = remember(todayEpochDay) { LocalDate.ofEpochDay(todayEpochDay) }

    // Week range: Monday..Sunday
    val currentWeekMonday = remember(todayDate, weekOffset) {
        todayDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(weekOffset.toLong())
    }
    val weekDays = remember(currentWeekMonday) {
        (0L..6L).map { currentWeekMonday.plusDays(it).toEpochDay() }
    }
    val prevWeekDays = remember(currentWeekMonday) {
        val prevMon = currentWeekMonday.minusWeeks(1)
        (0L..6L).map { prevMon.plusDays(it).toEpochDay() }
    }
    val selectedDay = todayEpochDay + dayOffset.toLong()

    // App snapshot rows aggregated for active range (Week or Day)
    val rangeDays = if (mode == 0) weekDays else listOf(selectedDay)
    val rangeApps = remember(screenTimeState.appSnapshots, rangeDays, screenTimeState.categoryOverrides) {
        val daySet = rangeDays.toSet()
        screenTimeState.appSnapshots
            .filter { it.epochDay in daySet }
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val latest = list.maxByOrNull { it.epochDay }!!
                val overrideCat = screenTimeState.categoryOverrides[pkg]
                AggregatedAppRow(
                    packageName = pkg,
                    appName = latest.appName,
                    foregroundMs = list.sumOf { it.foregroundMs },
                    openCount = list.sumOf { it.openCount },
                    category = overrideCat ?: AppCategory.fromName(latest.category),
                    isOverridden = overrideCat != null
                )
            }
    }

    // Reconcile category totals strictly from aggregated app rows (zero double-counting)
    val categoryTotalsMs = remember(rangeApps) {
        val m = mutableMapOf<AppCategory, Long>()
        rangeApps.forEach { row ->
            m[row.category] = (m[row.category] ?: 0L) + row.foregroundMs
        }
        m.entries.sortedByDescending { it.value }
    }

    // Weekly stacked bars (M..S) derived strictly from appSnapshots so overrides reflect immediately
    val weekStacks = remember(weekDays, screenTimeState.appSnapshots, screenTimeState.categoryOverrides) {
        weekDays.map { day ->
            val dayApps = screenTimeState.appSnapshots.filter { it.epochDay == day }
            val byCat = mutableMapOf<AppCategory, Long>()
            dayApps.forEach { a ->
                val cat = screenTimeState.categoryOverrides[a.packageName] ?: AppCategory.fromName(a.category)
                byCat[cat] = (byCat[cat] ?: 0L) + a.foregroundMs
            }
            byCat
        }
    }
    val weekTotalsMs = remember(weekStacks) { weekStacks.map { it.values.sum() } }
    val weekDaysWithData = remember(weekTotalsMs) { weekTotalsMs.count { it > 0L } }
    val weekTotalMs = remember(weekTotalsMs) { weekTotalsMs.sum() }
    val weekDailyAvgMs = if (weekDaysWithData > 0) weekTotalMs / weekDaysWithData else 0L

    // Previous week comparison (null when baseline is insufficient — never invents a comparison!)
    val prevWeekComparison = remember(prevWeekDays, snapshotByDay, weekTotalMs, weekDaysWithData) {
        val prevTotals = prevWeekDays.mapNotNull { snapshotByDay[it]?.totalDurationMs?.takeIf { d -> d > 0L } }
        ScreenTimeAggregator.computeWeekComparisonPct(
            currentTotalMs = weekTotalMs,
            currentDaysWithData = weekDaysWithData,
            previousTotalMs = prevTotals.sum(),
            previousDaysWithData = prevTotals.size
        )
    }

    // Hourly stacked buckets for Day mode (24 buckets)
    val dayHourlyBuckets = remember(selectedDay, snapshotByDay) {
        val snap = snapshotByDay[selectedDay]
        if (snap != null) ScreenTimeAggregator.decodeHourlyCategoryBuckets(snap.hourlyBucketsJson)
        else List(ScreenTimeAggregator.DAY_HOURS) { emptyMap() }
    }
    val dayTotalMs = remember(rangeApps) { rangeApps.sumOf { it.foregroundMs } }
    val daySnapshot = snapshotByDay[selectedDay]

    // Hero primary value
    val heroValueMs = if (mode == 0) weekDailyAvgMs else dayTotalMs
    val heroValueText = when {
        !screenTimeState.hasUsageAccess -> "—"
        mode == 0 && weekDaysWithData == 0 -> "—"
        mode == 1 && daySnapshot == null && dayTotalMs == 0L -> "—"
        else -> formatDurationMs(heroValueMs)
    }

    // Date navigation label
    val rangeLabel = remember(mode, currentWeekMonday, selectedDay, todayEpochDay) {
        if (mode == 0) {
            val sun = currentWeekMonday.plusDays(6)
            val f = DateTimeFormatter.ofPattern("d MMM")
            "${currentWeekMonday.format(f)} – ${sun.format(f)}"
        } else {
            when (selectedDay) {
                todayEpochDay -> "Today · ${LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ofPattern("d MMM"))}"
                todayEpochDay - 1 -> "Yesterday · ${LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ofPattern("d MMM"))}"
                else -> LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ofPattern("EEE, d MMM"))
            }
        }
    }

    // Filtered & sorted Most Used app rows
    val visibleApps = remember(rangeApps, hideSystemApps, selectedCategoryFilter, sortByOpens) {
        rangeApps
            .filter { row ->
                (!hideSystemApps || !UsageStatsHelper.isSystemLauncherOrOsApp(row.packageName, row.appName)) &&
                    (selectedCategoryFilter == null || row.category == selectedCategoryFilter)
            }
            .let { list ->
                if (sortByOpens) list.sortedByDescending { it.openCount }
                else list.sortedByDescending { it.foregroundMs }
            }
    }

    val blockedByPkg = remember(blockedApps) { blockedApps.associateBy { it.packageName } }

    // Metrics strip values
    val wakesDisplay = when {
        !screenTimeState.hasUsageAccess -> "—"
        mode == 0 -> {
            val snaps = weekDays.mapNotNull { snapshotByDay[it] }.filter { it.totalDurationMs > 0L || it.screenWakes > 0 }
            if (snaps.isEmpty()) "—" else "${snaps.sumOf { it.screenWakes } / snaps.size}"
        }
        else -> daySnapshot?.screenWakes?.toString() ?: "—"
    }
    val thirdMetricLabel = if (mode == 0) "AVG SESSION" else "FIRST WAKE"
    val thirdMetricValue = when {
        !screenTimeState.hasUsageAccess -> "—"
        mode == 0 -> {
            val totalOpens = rangeApps.sumOf { it.openCount }
            if (totalOpens <= 0 || weekTotalMs <= 0L) "—"
            else formatSecondsCompact((weekTotalMs / 1000L / totalOpens).toInt())
        }
        else -> daySnapshot?.firstWakeTimestampMs?.let { ts ->
            Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("h:mm a"))
        } ?: "—"
    }
    val notifDisplay: String? = if (!screenTimeState.hasNotificationAccess) null else {
        if (mode == 0) {
            val sum = weekDays.mapNotNull { d ->
                if (d == todayEpochDay) screenTimeState.todayNotificationCount
                else snapshotByDay[d]?.notificationCount
            }.sum()
            sum.toString()
        } else {
            if (selectedDay == todayEpochDay) screenTimeState.todayNotificationCount.toString()
            else daySnapshot?.notificationCount?.toString() ?: "—"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. SCREEN TIME HERO CARD
        EditorialCard(isHero = true, contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mode == 0) "DAILY AVERAGE" else if (selectedDay == todayEpochDay) "TODAY" else "SCREEN TIME",
                        style = MaterialTheme.typography.labelMedium,
                        color = MorningTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = heroValueText,
                        style = MaterialTheme.typography.displayLarge.tabular().copy(fontWeight = FontWeight.Normal),
                        color = MorningTheme.colors.textPrimary
                    )
                }
                if (screenTimeState.hasUsageAccess && mode == 0) {
                    val comp = prevWeekComparison
                    val pillText = when {
                        comp == null -> "Collecting baseline"
                        comp < 0 -> "↓ ${-comp}% vs last wk"
                        comp > 0 -> "↑ $comp% vs last wk"
                        else -> "Same as last wk"
                    }
                    val pillBg = when {
                        comp == null -> MorningTheme.colors.surface
                        comp < 0 -> accent.copy(alpha = 0.14f)
                        comp > 0 -> accent.copy(alpha = 0.24f)
                        else -> MorningTheme.colors.surface
                    }
                    val pillFg = when {
                        comp == null -> MorningTheme.colors.textSecondary
                        else -> accent
                    }
                    StatusPill(pillText, pillBg, pillFg)
                }
            }

            if (!screenTimeState.hasUsageAccess) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Enable Usage Access to track real daily screen time, app categories, and hourly usage patterns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onRequestEnableUsageAccess, shape = RoundedCornerShape(12.dp)) {
                    Text("Enable Usage Access", color = MorningTheme.colors.textPrimary)
                }
            } else {
                Spacer(Modifier.height(12.dp))
                ConnectedSegmentedControl(
                    options = listOf("Week", "Day"),
                    selectedIndex = mode,
                    activeColor = MorningTheme.colors.surfaceHigh,
                    activeContentColor = MorningTheme.colors.textPrimary,
                    onSelect = {
                        MorningHaptics.tick(view)
                        mode = it
                        selectedChartIdx = -1
                    }
                )
                Spacer(Modifier.height(8.dp))
                // Date / week navigator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            MorningHaptics.tick(view)
                            selectedChartIdx = -1
                            if (mode == 0) weekOffset-- else dayOffset--
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous", tint = MorningTheme.colors.textPrimary)
                    }
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MorningTheme.colors.textPrimary
                    )
                    val canGoNext = if (mode == 0) weekOffset < 0 else dayOffset < 0
                    IconButton(
                        onClick = {
                            MorningHaptics.tick(view)
                            selectedChartIdx = -1
                            if (mode == 0) weekOffset++ else dayOffset++
                        },
                        enabled = canGoNext,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = "Next",
                            tint = if (canGoNext) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted.copy(alpha = 0.4f)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                // Interactive Stacked Canvas Chart (7-day Week OR 24-hour Day)
                if (mode == 0) {
                    StackedUsageWeekChart(
                        stacks = weekStacks,
                        avgMs = weekDailyAvgMs,
                        selectedIndex = selectedChartIdx,
                        onSelect = { idx ->
                            MorningHaptics.tick(view)
                            selectedChartIdx = if (selectedChartIdx == idx) -1 else idx
                        }
                    )
                    if (selectedChartIdx in 0..6) {
                        val dayDate = LocalDate.ofEpochDay(weekDays[selectedChartIdx])
                        val ms = weekTotalsMs[selectedChartIdx]
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = MorningTheme.colors.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(dayDate.format(DateTimeFormatter.ofPattern("EEE, d MMM")), style = MaterialTheme.typography.labelLarge)
                                Text(
                                    if (ms > 0L) formatDurationMs(ms) else "No data recorded",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = if (ms > 0L) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted
                                )
                            }
                        }
                    }
                } else {
                    StackedUsageDayChart(
                        hourlyBuckets = dayHourlyBuckets,
                        hasSnapshot = daySnapshot != null,
                        selectedHour = selectedChartIdx,
                        onSelectHour = { h ->
                            MorningHaptics.tick(view)
                            selectedChartIdx = if (selectedChartIdx == h) -1 else h
                        }
                    )
                    if (selectedChartIdx in 0..23) {
                        val ms = dayHourlyBuckets[selectedChartIdx].values.sum()
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = MorningTheme.colors.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatHourRange(selectedChartIdx), style = MaterialTheme.typography.labelLarge.tabular())
                                Text(
                                    if (ms > 0L) formatDurationMs(ms) else if (daySnapshot == null) "Unavailable" else "0m",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = if (ms > 0L) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted
                                )
                            }
                        }
                    }
                }

                // Top 3 Categories filter strip — equal-width pills inside card bounds with ellipsis on narrow phones
                if (categoryTotalsMs.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val topThree = categoryTotalsMs.take(3)
                        topThree.forEach { (cat, ms) ->
                            val selected = selectedCategoryFilter == cat
                            Surface(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    selectedCategoryFilter = if (selected) null else cat
                                },
                                modifier = Modifier.weight(1f),
                                shape = MorningTheme.shapes.chip,
                                color = if (selected) MorningTheme.colors.accent else MorningTheme.colors.surface,
                                border = if (MorningTheme.isPop) BorderStroke(1.25.dp, MorningTheme.colors.border) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) MorningTheme.colors.onAccent else wellbeingCategoryColor(cat, accent))
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${cat.shortLabel} ${formatDurationMs(ms)}",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.5.sp),
                                        color = if (selected) MorningTheme.colors.onAccent else MorningTheme.colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (selectedCategoryFilter != null) {
                            Surface(
                                onClick = { selectedCategoryFilter = null },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear filter", modifier = Modifier.size(14.dp), tint = MorningTheme.colors.textSecondary)
                                    Spacer(Modifier.width(2.dp))
                                    Text("Clear", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. THREE-METRIC GROUPED STRIP (1dp vertical hairlines)
        EditorialCard(contentPadding = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                MetricCell(
                    label = "PICKUPS",
                    value = wakesDisplay,
                    modifier = Modifier.weight(1f)
                )
                Box(Modifier.width(1.dp).fillMaxHeight().background(MorningTheme.colors.divider))
                if (notifDisplay == null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showNotifDisclosure = true }
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("NOTIFICATIONS", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Text("Enable", style = MaterialTheme.typography.titleMedium, color = MorningTheme.colors.accent)
                    }
                } else {
                    MetricCell(
                        label = "NOTIFICATIONS",
                        value = notifDisplay,
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(MorningTheme.colors.divider))
                MetricCell(
                    label = thirdMetricLabel,
                    value = thirdMetricValue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. MOST USED HEADER + ALIGNED HIDE SYSTEM PILL + TIME/OPENS SEGMENTED CONTROL
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedCategoryFilter?.let { "MOST USED · ${it.shortLabel.uppercase()}" } ?: "MOST USED",
                style = MaterialTheme.typography.labelMedium,
                color = MorningTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = {
                        MorningHaptics.tick(view)
                        onToggleHideSystemApps()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (hideSystemApps) MorningTheme.colors.surfaceHigh else Color.Transparent,
                    border = BorderStroke(1.dp, if (hideSystemApps) MorningTheme.colors.border else MorningTheme.colors.divider),
                    modifier = Modifier.height(34.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Hide system",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (hideSystemApps) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MorningTheme.colors.surface,
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(false to "Time", true to "Opens").forEach { (isOpens, lbl) ->
                            val sel = sortByOpens == isOpens
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (sel) MorningTheme.colors.elevated else Color.Transparent)
                                    .clickable {
                                        MorningHaptics.tick(view)
                                        sortByOpens = isOpens
                                    }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lbl,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (sel) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact App Icons quick toggle (synced with Settings > App Icons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ICON STYLE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textMuted)
            Surface(shape = RoundedCornerShape(10.dp), color = MorningTheme.colors.surface) {
                Row(modifier = Modifier.padding(2.dp)) {
                    AppIconStyle.entries.forEach { style ->
                        val sel = appIconStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) accent else Color.Transparent)
                                .clickable {
                                    MorningHaptics.tick(view)
                                    onChangeAppIconStyle(style)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = style.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (sel) com.morningos.app.ui.theme.OnAccentCharcoal else MorningTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 4. GROUPED MOST USED APP LIST (real rounded icons + canonical labels + chevron)
        EditorialCard(contentPadding = 0.dp) {
            if (visibleApps.isEmpty()) {
                Text(
                    when {
                        !screenTimeState.hasUsageAccess -> "Grant Usage Access above to view per-app usage."
                        selectedCategoryFilter != null -> "No apps in this category for the selected period."
                        else -> "No foreground app usage recorded for this period."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                val top = visibleApps.take(15)
                val maxMetric = if (sortByOpens) {
                    top.maxOf { it.openCount }.coerceAtLeast(1).toFloat()
                } else {
                    top.maxOf { it.foregroundMs }.coerceAtLeast(1L).toFloat()
                }

                top.forEachIndexed { idx, row ->
                    if (idx > 0) HairlineDivider(Modifier.padding(start = 64.dp, end = 16.dp))
                    val barColor = wellbeingCategoryColor(row.category, accent)
                    val fraction = if (sortByOpens) row.openCount / maxMetric else row.foregroundMs / maxMetric
                    val hasLimit = blockedByPkg[row.packageName]?.isEnabled == true

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable {
                                MorningHaptics.tick(view)
                                onOpenAppDetail(row)
                            }
                            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RealAppIcon(
                            packageName = row.packageName,
                            appName = row.appName,
                            tintColor = accent,
                            softBgColor = accent.copy(alpha = 0.14f),
                            appIconStyle = appIconStyle,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = row.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MorningTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (hasLimit) {
                                    Box(
                                        Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            AnimatedProgressBar(
                                progress = fraction,
                                height = 4.dp,
                                color = barColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatDurationMs(row.foregroundMs),
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = MorningTheme.colors.textPrimary
                            )
                            Text(
                                text = "${row.openCount} open${if (row.openCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MorningTheme.colors.textMuted
                            )
                        }
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = "Details",
                            tint = MorningTheme.colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showNotifDisclosure) {
        AlertDialog(
            onDismissRequest = { showNotifDisclosure = false },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Enable Notification Counter", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Livin can count how many notifications arrive each day so you can spot interruptions.\n\n" +
                        "Privacy guarantee: this optional listener stores ONLY the app package name and timestamp. It never reads notification titles, messages, senders, or private content, and never leaves your phone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotifDisclosure = false
                    runCatching { context.startActivity(MorningNotificationCounterService.settingsIntent()) }
                }) { Text("Open Settings", color = MorningTheme.colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showNotifDisclosure = false }) { Text("Not now") }
            }
        )
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MorningTheme.colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MorningTheme.colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun StackedUsageWeekChart(
    stacks: List<Map<AppCategory, Long>>,
    avgMs: Long,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val track = MorningTheme.colors.track
    val accentColor = MorningTheme.colors.accent
    val isCyber = MorningTheme.isCyber
    val maxDayMs = maxOf(stacks.maxOfOrNull { it.values.sum() } ?: 0L, avgMs, 3_600_000L)
    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                val count = stacks.size
                if (count == 0) return@Canvas
                val slot = size.width / count
                val barW = (slot * 0.44f).coerceAtMost(24.dp.toPx())

                // Subtle bottom baseline
                drawLine(track, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())

                // Dashed horizontal average reference line
                if (avgMs > 0L) {
                    val avgY = size.height - ((avgMs.toFloat() / maxDayMs) * (size.height - 14.dp.toPx()))
                    drawLine(
                        color = track.copy(alpha = 0.95f),
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                stacks.forEachIndexed { idx, byCat ->
                    val centerX = idx * slot + slot / 2f
                    val total = byCat.values.sum()
                    if (idx == selectedIndex) {
                        drawRoundRect(
                            color = track.copy(alpha = 0.35f),
                            topLeft = Offset(idx * slot + 3.dp.toPx(), 0f),
                            size = Size(slot - 6.dp.toPx(), size.height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    if (total <= 0L) {
                        drawRoundRect(
                            color = track,
                            topLeft = Offset(centerX - barW / 2f, size.height - 2.dp.toPx()),
                            size = Size(barW, 2.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    } else {
                        var yBottom = size.height
                        val usableH = size.height - 14.dp.toPx()
                        if (isCyber) {
                            val blockH = 3.5.dp.toPx()
                            val gapH = 1.5.dp.toPx()
                            val stepH = blockH + gapH
                            AppCategory.entries.forEach { cat ->
                                val v = byCat[cat] ?: 0L
                                if (v > 0L) {
                                    val segH = (v.toFloat() / maxDayMs * usableH).coerceAtLeast(blockH)
                                    val targetTop = (yBottom - segH).coerceAtLeast(0f)
                                    val catColor = wellbeingCategoryColor(cat, accentColor)
                                    var y = yBottom - blockH
                                    while (y >= targetTop - 1f && y >= 0f) {
                                        drawRoundRect(
                                            color = catColor,
                                            topLeft = Offset(centerX - barW / 2f, y),
                                            size = Size(barW, blockH),
                                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                                        )
                                        y -= stepH
                                    }
                                    yBottom = targetTop - gapH
                                }
                            }
                        } else {
                            AppCategory.entries.forEach { cat ->
                                val v = byCat[cat] ?: 0L
                                if (v > 0L) {
                                    val segH = (v.toFloat() / maxDayMs * usableH).coerceAtLeast(2.dp.toPx())
                                    val top = (yBottom - segH).coerceAtLeast(0f)
                                    drawRoundRect(
                                        color = wellbeingCategoryColor(cat, accentColor),
                                        topLeft = Offset(centerX - barW / 2f, top),
                                        size = Size(barW, yBottom - top),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                    yBottom = top - 1.dp.toPx()
                                }
                            }
                        }
                    }
                }
            }
            if (avgMs > 0L) {
                Text(
                    text = if (isCyber) "AVG // ${formatDurationMs(avgMs)}" else "avg ${formatDurationMs(avgMs)}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MorningTheme.colors.textMuted,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                )
            }
            // Transparent tap targets per day
            Row(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                dayLabels.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelect(idx) }
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            dayLabels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                    color = if (idx == selectedIndex) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable { onSelect(idx) }
                )
            }
        }
    }
}

@Composable
private fun StackedUsageDayChart(
    hourlyBuckets: List<Map<AppCategory, Long>>,
    hasSnapshot: Boolean,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit
) {
    val track = MorningTheme.colors.track
    val accentColor = MorningTheme.colors.accent
    val maxHourMs = maxOf(hourlyBuckets.maxOfOrNull { it.values.sum() } ?: 0L, 1_800_000L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(124.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(124.dp)) {
                val count = 24
                val slot = size.width / count
                val barW = (slot * 0.68f).coerceAtLeast(3.dp.toPx())
                drawLine(track, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())

                for (h in 0 until count) {
                    val map = hourlyBuckets.getOrNull(h) ?: emptyMap()
                    val total = map.values.sum()
                    val centerX = h * slot + slot / 2f
                    if (h == selectedHour) {
                        drawRoundRect(
                            color = track.copy(alpha = 0.4f),
                            topLeft = Offset(h * slot, 0f),
                            size = Size(slot, size.height),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    if (total <= 0L) {
                        if (hasSnapshot) {
                            drawRoundRect(
                                color = track.copy(alpha = 0.6f),
                                topLeft = Offset(centerX - barW / 2f, size.height - 2.dp.toPx()),
                                size = Size(barW, 2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                    } else {
                        var yBottom = size.height
                        AppCategory.entries.forEach { cat ->
                            val v = map[cat] ?: 0L
                            if (v > 0L) {
                                val segH = (v.toFloat() / maxHourMs * (size.height - 8.dp.toPx())).coerceAtLeast(2.dp.toPx())
                                val top = (yBottom - segH).coerceAtLeast(0f)
                                drawRoundRect(
                                    color = wellbeingCategoryColor(cat, accentColor),
                                    topLeft = Offset(centerX - barW / 2f, top),
                                    size = Size(barW, yBottom - top),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                                yBottom = top
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().height(124.dp)) {
                for (h in 0 until 24) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectHour(h) }
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("12a", "6a", "12p", "6p").forEach { lbl ->
                Text(lbl, style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PerAppDetailBottomSheet(
    app: AggregatedAppRow,
    appHistorySnapshots: List<DailyAppUsageSnapshotEntity>,
    todayEpochDay: Long,
    existingRule: BlockedAppEntity?,
    appIconStyle: AppIconStyle = AppIconStyle.SYSTEM,
    onDismiss: () -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onResetCategory: () -> Unit,
    onSaveLimit: (BlockedAppEntity) -> Unit,
    onDeleteLimit: (BlockedAppEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val accent = MorningTheme.colors.accent

    var selectedCategory by remember(app.packageName, app.category) { mutableStateOf(app.category) }
    var limitEnabled by remember(existingRule) { mutableStateOf(existingRule?.isEnabled ?: false) }
    var limitMinutes by remember(existingRule) { mutableIntStateOf(existingRule?.dailyLimitMinutes ?: 30) }
    var showRemoveConfirm by remember { mutableStateOf(false) }

    val weekDays = remember(todayEpochDay) { ((todayEpochDay - 6)..todayEpochDay).toList() }
    val historyByDay = remember(appHistorySnapshots, app.packageName) {
        appHistorySnapshots.filter { it.packageName == app.packageName }.associateBy { it.epochDay }
    }
    val weekValuesMs = remember(weekDays, historyByDay) { weekDays.map { historyByDay[it]?.foregroundMs ?: 0L } }
    val activeDays = weekValuesMs.count { it > 0L }.coerceAtLeast(1)
    val avgMs = weekValuesMs.sum() / activeDays
    val totalOpens = remember(weekDays, historyByDay) { weekDays.sumOf { historyByDay[it]?.openCount ?: 0 } }
    val maxDayMs = maxOf(weekValuesMs.maxOrNull() ?: 0L, 1_800_000L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MorningTheme.colors.elevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RealAppIcon(
                    packageName = app.packageName,
                    appName = app.appName,
                    tintColor = accent,
                    softBgColor = accent.copy(alpha = 0.14f),
                    appIconStyle = appIconStyle,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.appName, style = MaterialTheme.typography.headlineMedium, color = MorningTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${selectedCategory.label}  ·  ${formatDurationMs(avgMs)}/day  ·  $totalOpens opens (7d)",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MorningTheme.colors.textSecondary
                    )
                }
            }

            // 7-day bar chart
            val track = MorningTheme.colors.track
            val barColor = wellbeingCategoryColor(selectedCategory, accent)
            Column {
                Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    val slot = size.width / 7f
                    val barW = (slot * 0.42f).coerceAtMost(20.dp.toPx())
                    drawLine(track, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                    weekValuesMs.forEachIndexed { i, ms ->
                        val cx = i * slot + slot / 2f
                        if (ms <= 0L) {
                            drawRoundRect(track, Offset(cx - barW / 2f, size.height - 2.dp.toPx()), Size(barW, 2.dp.toPx()), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
                        } else {
                            val h = (ms.toFloat() / maxDayMs * (size.height - 8.dp.toPx())).coerceAtLeast(3.dp.toPx())
                            drawRoundRect(barColor, Offset(cx - barW / 2f, size.height - h), Size(barW, h), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekDays.forEach { d ->
                        Text(
                            LocalDate.ofEpochDay(d).dayOfWeek.name.take(1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MorningTheme.colors.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            HairlineDivider()

            // Category override selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                    if (app.isOverridden) {
                        TextButton(onClick = { onResetCategory() }) {
                            Text("Reset auto", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppCategory.entries.forEach { cat ->
                        EditorialChip(
                            label = cat.shortLabel,
                            selected = selectedCategory == cat,
                            onClick = {
                                MorningHaptics.tick(view)
                                selectedCategory = cat
                                onSelectCategory(cat)
                            }
                        )
                    }
                }
            }

            HairlineDivider()

            // Unified Daily Limit toggle & stepper (shared with Instagram Guard)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text("Daily limit", style = MaterialTheme.typography.titleSmall)
                        Text("Triggers Scroll Tax pause when reached", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                    }
                    Switch(
                        checked = limitEnabled,
                        onCheckedChange = { enabled ->
                            limitEnabled = enabled
                            val updated = (existingRule ?: BlockedAppEntity(
                                packageName = app.packageName,
                                appName = app.appName,
                                dailyLimitMinutes = limitMinutes
                            )).copy(
                                appName = app.appName,
                                dailyLimitMinutes = limitMinutes,
                                isEnabled = enabled,
                                updatedAt = System.currentTimeMillis()
                            )
                            onSaveLimit(updated)
                        },
                        colors = morningSwitchColors()
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            limitMinutes = (limitMinutes - 5).coerceAtLeast(5)
                            val updated = (existingRule ?: BlockedAppEntity(
                                packageName = app.packageName,
                                appName = app.appName
                            )).copy(
                                appName = app.appName,
                                dailyLimitMinutes = limitMinutes,
                                isEnabled = limitEnabled,
                                updatedAt = System.currentTimeMillis()
                            )
                            onSaveLimit(updated)
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(42.dp)
                    ) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease limit", modifier = Modifier.size(16.dp)) }
                    Text("$limitMinutes min / day", style = MaterialTheme.typography.titleMedium.tabular())
                    OutlinedButton(
                        onClick = {
                            limitMinutes = (limitMinutes + 5).coerceAtMost(360)
                            val updated = (existingRule ?: BlockedAppEntity(
                                packageName = app.packageName,
                                appName = app.appName
                            )).copy(
                                appName = app.appName,
                                dailyLimitMinutes = limitMinutes,
                                isEnabled = limitEnabled,
                                updatedAt = System.currentTimeMillis()
                            )
                            onSaveLimit(updated)
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(42.dp)
                    ) { Icon(Icons.Outlined.Add, contentDescription = "Increase limit", modifier = Modifier.size(16.dp)) }
                }

                if (existingRule != null) {
                    TextButton(onClick = { showRemoveConfirm = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove limit", color = accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showRemoveConfirm && existingRule != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            containerColor = MorningTheme.colors.elevated,
            title = { Text("Remove limit for ${app.appName}?") },
            text = { Text("Livin will stop monitoring a daily limit for this app. Usage tracking continues.") },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveConfirm = false
                    onDeleteLimit(existingRule)
                    onDismiss()
                }) { Text("Remove", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

fun formatDurationMs(ms: Long): String {
    val totalMins = ((ms + 30_000L) / 60_000L).toInt()
    if (totalMins <= 0) return if (ms > 0L) "<1m" else "0m"
    return AnalyticsEngine.formatMinutes(totalMins)
}

private fun formatSecondsCompact(seconds: Int): String = when {
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m"
    else -> AnalyticsEngine.formatMinutes(seconds / 60)
}

private fun formatHourRange(hour: Int): String {
    fun fmt(h: Int): String = when {
        h == 0 || h == 24 -> "12a"
        h == 12 -> "12p"
        h < 12 -> "${h}a"
        else -> "${h - 12}p"
    }
    return "${fmt(hour)} – ${fmt(hour + 1)}"
}
