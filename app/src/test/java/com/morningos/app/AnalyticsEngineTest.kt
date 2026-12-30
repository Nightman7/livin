package com.morningos.app

import com.morningos.app.data.local.FocusSessionEntity
import com.morningos.app.data.local.HabitCompletionEntity
import com.morningos.app.data.local.HabitCompletionStatus
import com.morningos.app.data.local.HabitEntity
import com.morningos.app.data.local.HabitScheduleType
import com.morningos.app.data.local.MoodEntryEntity
import com.morningos.app.data.local.MorningStepEntity
import com.morningos.app.data.local.ScreenTimeRecordEntity
import com.morningos.app.data.local.ScrollTaxEntryEntity
import com.morningos.app.data.local.ScrollTaxReason
import com.morningos.app.data.local.TaskEntity
import com.morningos.app.data.remote.AiCoachClient
import com.morningos.app.domain.AnalyticsEngine
import com.morningos.app.ui.components.MarkdownBlock
import com.morningos.app.ui.components.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AnalyticsEngineTest {

    private val baseDay = LocalDate.of(2026, 12, 27).toEpochDay()

    @Test
    fun recoveryStreakSurvivesSingleMissedDayWithGraceAllowance() {
        val habit = HabitEntity(id = "h1", name = "Read", scheduleType = HabitScheduleType.DAILY.name)
        val completions = listOf(
            HabitCompletionEntity(habitId = "h1", epochDay = baseDay, status = HabitCompletionStatus.COMPLETED.name),
            HabitCompletionEntity(habitId = "h1", epochDay = baseDay - 2, status = HabitCompletionStatus.COMPLETED.name),
            HabitCompletionEntity(habitId = "h1", epochDay = baseDay - 3, status = HabitCompletionStatus.COMPLETED.name),
        )
        val stats = AnalyticsEngine.calculateHabitStats(habit, completions, todayDay = baseDay, graceDaysPerWeek = 1)
        assertEquals(3, stats.currentStreak)
        assertEquals(1, stats.graceDaysUsedThisWeek)
        assertEquals(28, stats.heatmap28Days.size)
        assertEquals(2, stats.heatmap28Days.last())
    }

    @Test
    fun restDayPreservesHabitStreakWithoutInflatingCount() {
        val habit = HabitEntity(id = "h2", name = "Exercise", scheduleType = HabitScheduleType.DAILY.name)
        val completions = listOf(
            HabitCompletionEntity(habitId = "h2", epochDay = baseDay, status = HabitCompletionStatus.COMPLETED.name),
            HabitCompletionEntity(habitId = "h2", epochDay = baseDay - 1, status = HabitCompletionStatus.REST_DAY.name),
            HabitCompletionEntity(habitId = "h2", epochDay = baseDay - 2, status = HabitCompletionStatus.COMPLETED.name),
        )
        val stats = AnalyticsEngine.calculateHabitStats(habit, completions, todayDay = baseDay, graceDaysPerWeek = 0)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.totalCompletions)
        assertEquals(1, stats.heatmap28Days[26])
    }

    @Test
    fun consistencyIndexReturnsNullWhenNoIntentionsExist() {
        val result = AnalyticsEngine.calculateConsistencyIndex(
            todayTasks = emptyList(),
            activeHabits = emptyList(),
            habitCompletionsToday = emptyList(),
            morningSteps = emptyList(),
            morningDoneIdsToday = emptySet(),
            todayDay = baseDay
        )
        assertNull(result.score)
        assertEquals(0, result.totalIntentions)
    }

    @Test
    fun consistencyIndexCountsRealCompletedIntentionsAndRestDays() {
        val tasks = listOf(
            TaskEntity(id = "t1", title = "Read", dueEpochDay = baseDay, isCompleted = true, isTopThree = true),
            TaskEntity(id = "t2", title = "Notes", dueEpochDay = baseDay, isCompleted = false)
        )
        val habits = listOf(HabitEntity(id = "h1", name = "Stretch"))
        val comps = listOf(HabitCompletionEntity(habitId = "h1", epochDay = baseDay, status = HabitCompletionStatus.REST_DAY.name))
        val steps = listOf(MorningStepEntity(id = "s1", title = "Water"))
        val result = AnalyticsEngine.calculateConsistencyIndex(
            todayTasks = tasks,
            activeHabits = habits,
            habitCompletionsToday = comps,
            morningSteps = steps,
            morningDoneIdsToday = setOf("s1"),
            todayDay = baseDay
        )
        // 3 of 4 fulfilled (t1 done, h1 rest day honoured, morning done; t2 pending) => 75%
        assertEquals(75, result.score)
        assertEquals(3, result.fulfilledCount)
        assertEquals(4, result.totalIntentions)
    }

    @Test
    fun markdownParserHandlesHeadingsBulletsNumbersAndParagraphs() {
        val md = """
            ## Focus Plan
            Start with **5 minutes**.

            - Open notes
            - Silence phone

            1. Read page 1
            2. Summarize
        """.trimIndent()
        val blocks = MarkdownParser.parseBlocks(md)
        assertTrue(blocks.any { it is MarkdownBlock.Heading && it.level == 2 && it.text == "Focus Plan" })
        assertTrue(blocks.any { it is MarkdownBlock.Bullet && it.text == "Open notes" })
        assertTrue(blocks.any { it is MarkdownBlock.Numbered && it.number == "1" && it.text == "Read page 1" })
        assertTrue(blocks.any { it is MarkdownBlock.Paragraph && it.text.contains("**5 minutes**") })
    }

    @Test
    fun geminiModelDiscoveryFiltersOnlyGenerateContentModels() {
        val sampleJson = """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-flash",
                  "displayName": "Gemini 2.5 Flash",
                  "description": "Fast multimodal model",
                  "inputTokenLimit": 1048576,
                  "supportedGenerationMethods": ["generateContent", "countTokens"]
                },
                {
                  "name": "models/text-embedding-004",
                  "displayName": "Text Embedding",
                  "supportedGenerationMethods": ["embedContent"]
                }
              ]
            }
        """.trimIndent()
        val models = AiCoachClient.parseGeminiModelsResponse(sampleJson)
        assertEquals(1, models.size)
        assertEquals("gemini-2.5-flash", models[0].id)
        assertTrue(models[0].isRecommended)
    }

    @Test
    fun apiKeyMaskingAndModelValidationWorkSafely() {
        assertEquals("AQ.Ab8R••••••••", AiCoachClient.maskApiKey("AQ.Ab8R123456789"))
        assertEquals("", AiCoachClient.maskApiKey("   "))
        assertTrue(AiCoachClient.isValidModelId("gemini-2.5-flash"))
        assertFalse(AiCoachClient.isValidModelId("bad model with spaces!"))
        assertFalse(AiCoachClient.isValidModelId(""))
    }

    @Test
    fun weeklyReportWithNoDataNeverInventsStatistics() {
        val report = AnalyticsEngine.generateWeeklyReport(
            tasks = emptyList(),
            habits = emptyList(),
            habitCompletions = emptyList(),
            morningSteps = emptyList(),
            morningCompletions = emptyList(),
            focusSessions = emptyList(),
            moods = emptyList(),
            screenTime = emptyList(),
            scrollTax = emptyList(),
            todayDay = baseDay
        )
        assertFalse(report.hasAnyData)
        assertEquals(0, report.tasksCompleted)
        assertEquals(0, report.focusTotalMinutes)
        assertEquals(0, report.instagramTotalMinutes)
        assertEquals(0f, report.averageMood, 0.001f)
    }

    @Test
    fun weeklyReportAggregatesRealMetricsAndScrollTaxReasons() {
        val morningStart = LocalDate.ofEpochDay(baseDay).atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val tasks = listOf(
            TaskEntity(id = "t1", title = "Write thesis", dueEpochDay = baseDay, isCompleted = true, completedAt = morningStart),
            TaskEntity(id = "t2", title = "Review notes", dueEpochDay = baseDay, carriedForwardFromDay = baseDay - 1)
        )
        val sessions = listOf(
            FocusSessionEntity(
                mode = "DEEP_90", plannedMinutes = 90, actualSeconds = 90 * 60,
                epochDay = baseDay, startedAt = morningStart, completedAt = morningStart + 5_400_000L
            )
        )
        val screenTime = listOf(
            ScreenTimeRecordEntity(
                packageName = "com.instagram.android", appName = "Instagram",
                epochDay = baseDay, usageMinutes = 45, isSocialMedia = true
            )
        )
        val scrollTax = listOf(
            ScrollTaxEntryEntity(
                packageName = "com.instagram.android", appName = "Instagram",
                reason = ScrollTaxReason.AVOIDING_WORK.name, epochDay = baseDay
            ),
            ScrollTaxEntryEntity(
                packageName = "com.instagram.android", appName = "Instagram",
                reason = ScrollTaxReason.AVOIDING_WORK.name, epochDay = baseDay - 1
            )
        )
        val moods = listOf(MoodEntryEntity(epochDay = baseDay, moodLevel = 4, energyLevel = 4, stressLevel = 2))
        val report = AnalyticsEngine.generateWeeklyReport(
            tasks = tasks,
            habits = emptyList(),
            habitCompletions = emptyList(),
            morningSteps = listOf(MorningStepEntity(title = "Water")),
            morningCompletions = emptyList(),
            focusSessions = sessions,
            moods = moods,
            screenTime = screenTime,
            scrollTax = scrollTax,
            todayDay = baseDay,
            zone = ZoneOffset.UTC
        )
        assertTrue(report.hasAnyData)
        assertEquals(1, report.tasksCompleted)
        assertEquals(1, report.tasksPostponed)
        assertEquals(90, report.focusTotalMinutes)
        assertEquals(45, report.instagramTotalMinutes)
        assertEquals(45, report.dailyInstagramMinutes.last())
        assertTrue(report.disciplineScore in 1..100)
        assertEquals(4f, report.averageMood, 0.01f)
        assertEquals(2, report.scrollTaxReasonCounts[ScrollTaxReason.AVOIDING_WORK])
        assertTrue(report.biggestDistraction.contains("avoiding work", ignoreCase = true))
    }

    @Test
    fun weeklyBriefDetectorsAdaptToDaySpikeAndGuardState() {
        // Tuesday (2026-12-29)
        val tuesdayDay = LocalDate.of(2026, 12, 29).toEpochDay()
        val tasks = listOf(
            TaskEntity(id = "p1", title = "Study w10 of OM", dueEpochDay = tuesdayDay, isTopThree = true),
            TaskEntity(id = "p2", title = "Work on Margin", dueEpochDay = tuesdayDay, isTopThree = true)
        )
        val screenTime = listOf(
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 6, usageMinutes = 30, isSocialMedia = true),
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 5, usageMinutes = 35, isSocialMedia = true),
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 4, usageMinutes = 40, isSocialMedia = true),
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 3, usageMinutes = 160, isSocialMedia = true), // Saturday spike
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 2, usageMinutes = 45, isSocialMedia = true),
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay - 1, usageMinutes = 35, isSocialMedia = true),
            ScreenTimeRecordEntity(packageName = "com.instagram.android", appName = "Instagram", epochDay = tuesdayDay, usageMinutes = 13, isSocialMedia = true)
        )
        val report = AnalyticsEngine.generateWeeklyReport(
            tasks = tasks,
            habits = emptyList(),
            habitCompletions = emptyList(),
            morningSteps = listOf(MorningStepEntity(title = "Water")),
            morningCompletions = emptyList(),
            focusSessions = emptyList(),
            moods = emptyList(),
            screenTime = screenTime,
            scrollTax = emptyList(),
            todayDay = tuesdayDay,
            zone = ZoneOffset.UTC,
            dailyIgLimitMinutes = 60,
            blockReelsOnly = true,
            allowOneReel = false,
            blockWholeAppOnLimit = false
        )
        assertEquals(com.morningos.app.domain.WeeklyBriefMode.EARLY_WEEK, report.briefMode)
        assertEquals("THIS WEEK'S PRIORITIES", report.prioritiesHeader)
        assertTrue(report.briefEyebrow.contains("DAY 2 OF 7"))
        assertTrue(report.igSpikeSummary != null && report.igSpikeSummary!!.contains("Saturday"))
        assertTrue(report.whatNeedsImprovement.any { it.contains("Study w10 of OM") && it.contains("0m focused") })
        assertTrue(report.whatNeedsImprovement.any { it.contains("Reels Guard is active") && it.contains("Whole-App Limit") })
        assertFalse(report.whatNeedsImprovement.any { it.contains("turning on Reels-only blocking", ignoreCase = true) })
        assertFalse(report.showPeakChips)
    }

    @Test
    fun formatHelpersReturnReadableLabels() {
        assertEquals("1h 30m", AnalyticsEngine.formatMinutes(90))
        assertEquals("2h", AnalyticsEngine.formatMinutes(120))
        assertEquals("25m", AnalyticsEngine.formatMinutes(25))
        assertEquals("7:30 AM", AnalyticsEngine.formatClockMinutes(450))
        assertEquals("12:00 PM", AnalyticsEngine.formatClockMinutes(720))
        assertEquals("Good morning", AnalyticsEngine.greetingForHour(8))
        assertEquals("Good afternoon", AnalyticsEngine.greetingForHour(14))
        assertEquals("Good evening", AnalyticsEngine.greetingForHour(19))
    }

    @Test
    fun scrollTaxAndMoodLabelsMatchSpec() {
        assertEquals(6, ScrollTaxReason.entries.size)
        assertEquals("Messaging or DMs", ScrollTaxReason.TALKING_TO_SOMEONE.label)
        assertEquals(
            listOf("Very low", "Low", "Neutral", "Good", "Excellent"),
            com.morningos.app.data.local.MoodLevel.entries.map { it.label }
        )
    }

    @Test
    fun screenTimeClipsMidnightAndReconcilesHourlyBuckets() {
        val dayStart = 1_700_000_000_000L
        val dayEnd = dayStart + 24L * 3_600_000L
        val buckets = LongArray(24)
        // Session starts 30m before midnight and ends 45m after midnight => 45m in hour 0
        val added1 = com.morningos.app.wellbeing.ScreenTimeAggregator.clipIntervalToHourBuckets(
            intervalStartMs = dayStart - 30L * 60_000L,
            intervalEndMs = dayStart + 45L * 60_000L,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            outBuckets24 = buckets
        )
        // Session spans 1:30 AM -> 3:15 AM => 30m in h1, 60m in h2, 15m in h3
        val added2 = com.morningos.app.wellbeing.ScreenTimeAggregator.clipIntervalToHourBuckets(
            intervalStartMs = dayStart + 90L * 60_000L,
            intervalEndMs = dayStart + 195L * 60_000L,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            outBuckets24 = buckets
        )
        assertEquals(45L * 60_000L, added1)
        assertEquals(105L * 60_000L, added2)
        assertEquals(added1 + added2, buckets.sum())
        assertEquals(45L * 60_000L, buckets[0])
        assertEquals(30L * 60_000L, buckets[1])
        assertEquals(60L * 60_000L, buckets[2])
        assertEquals(15L * 60_000L, buckets[3])
    }

    @Test
    fun weekComparisonReturnsNullWithoutBaselineAndComputesAccurateDelta() {
        assertNull(
            com.morningos.app.wellbeing.ScreenTimeAggregator.computeWeekComparisonPct(
                currentTotalMs = 10_000_000L,
                currentDaysWithData = 3,
                previousTotalMs = 5_000_000L,
                previousDaysWithData = 1 // insufficient baseline!
            )
        )
        val delta = com.morningos.app.wellbeing.ScreenTimeAggregator.computeWeekComparisonPct(
            currentTotalMs = 4L * 3_600_000L,
            currentDaysWithData = 4, // 1h/day
            previousTotalMs = 6L * 3_600_000L,
            previousDaysWithData = 3 // 2h/day => -50%
        )
        assertEquals(-50, delta)
    }

    @Test
    fun categoryClassificationRespectsOverridesAndFallbacks() {
        val ig = com.morningos.app.wellbeing.ScreenTimeAggregator.classifyCategory(-1, "com.instagram.android", null)
        assertEquals(com.morningos.app.data.local.AppCategory.SOCIAL, ig)
        val overridden = com.morningos.app.wellbeing.ScreenTimeAggregator.classifyCategory(
            -1,
            "com.instagram.android",
            com.morningos.app.data.local.AppCategory.PRODUCTIVITY
        )
        assertEquals(com.morningos.app.data.local.AppCategory.PRODUCTIVITY, overridden)
        val yt = com.morningos.app.wellbeing.ScreenTimeAggregator.classifyCategory(-1, "com.google.android.youtube", null)
        assertEquals(com.morningos.app.data.local.AppCategory.VIDEO_AUDIO, yt)
    }

    @Test
    fun reelsDetectorScenarioA_homeFeedInlineAutoplayNeverBlocks() {
        val snap = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = true,
            feedTabSelected = true,
            hasHomeOnlyMarkers = true,
            clipsPagerFound = true,
            clipsPagerVisible = true,
            clipsPagerHeightPx = 1900,
            usableScreenHeightPx = 2200
        )
        val result = com.morningos.app.wellbeing.InstagramReelsDetector.classify(snap)
        assertEquals(com.morningos.app.wellbeing.InstagramScreenState.HOME_FEED, result.state)
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(snap))
    }

    @Test
    fun reelsDetectorScenarioB_missingClipsPagerDoesNotBlock() {
        val snap = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = true,
            feedTabSelected = false,
            hasHomeOnlyMarkers = false,
            clipsPagerFound = false,
            clipsPagerVisible = false,
            clipsPagerHeightPx = 0,
            usableScreenHeightPx = 2200
        )
        val result = com.morningos.app.wellbeing.InstagramReelsDetector.classify(snap)
        assertEquals(com.morningos.app.wellbeing.InstagramScreenState.OTHER_INSTAGRAM_SCREEN, result.state)
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(snap))
    }

    @Test
    fun reelsDetectorScenarioC_fullscreenReelsAbove85PctBlocks() {
        val snap = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = true,
            feedTabSelected = false,
            hasHomeOnlyMarkers = false,
            clipsPagerFound = true,
            clipsPagerVisible = true,
            clipsPagerHeightPx = 1980, // 90%
            usableScreenHeightPx = 2200
        )
        val result = com.morningos.app.wellbeing.InstagramReelsDetector.classify(snap)
        assertEquals(com.morningos.app.wellbeing.InstagramScreenState.FULLSCREEN_REELS, result.state)
        assertTrue(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(snap))
    }

    @Test
    fun reelsDetectorScenarioD_dmSharedReelBelow85PctDoesNotBlock() {
        val snap = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = false,
            feedTabSelected = false,
            hasHomeOnlyMarkers = false,
            clipsPagerFound = true,
            clipsPagerVisible = true,
            clipsPagerHeightPx = 1500, // 68% < 85%
            usableScreenHeightPx = 2200
        )
        val result = com.morningos.app.wellbeing.InstagramReelsDetector.classify(snap)
        assertEquals(com.morningos.app.wellbeing.InstagramScreenState.OTHER_INSTAGRAM_SCREEN, result.state)
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(snap))
    }

    @Test
    fun reelsDetectorScenarioE_homeOnlyMarkersOverrideEvenWithoutFeedTab() {
        val snap = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = false,
            feedTabSelected = false,
            hasHomeOnlyMarkers = true,
            clipsPagerFound = true,
            clipsPagerVisible = true,
            clipsPagerHeightPx = 2100,
            usableScreenHeightPx = 2200
        )
        val result = com.morningos.app.wellbeing.InstagramReelsDetector.classify(snap)
        assertEquals(com.morningos.app.wellbeing.InstagramScreenState.HOME_FEED, result.state)
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(snap))
    }

    @Test
    fun reelsDetectorScenarioF_finalBackGuardFailsClosedOnNullOrInvalid() {
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(null))
        val invalid = com.morningos.app.wellbeing.InstagramHierarchySnapshot(
            activePackage = "com.instagram.android",
            feedTabFound = false,
            feedTabSelected = false,
            hasHomeOnlyMarkers = false,
            clipsPagerFound = true,
            clipsPagerVisible = true,
            clipsPagerHeightPx = 1900,
            usableScreenHeightPx = 0
        )
        assertEquals(
            com.morningos.app.wellbeing.InstagramScreenState.UNKNOWN,
            com.morningos.app.wellbeing.InstagramReelsDetector.classify(invalid).state
        )
        assertFalse(com.morningos.app.wellbeing.InstagramReelsDetector.canDispatchReelsBack(invalid))
    }

    @Test
    fun ignitionStatsExcludesAbandonedFromRateAndSkippedFromTopFriction() {
        val records = listOf(
            com.morningos.app.data.local.IgnitionRecordEntity(
                avoidedTask = "Thesis",
                tinyStep = "Open doc",
                frictionTag = com.morningos.app.data.local.FrictionTag.TOO_BIG.name,
                plannedDurationSec = 120,
                actualDurationSec = 120,
                completionState = com.morningos.app.data.local.IgnitionCompletionState.COMPLETED.name,
                outcome = com.morningos.app.data.local.IgnitionOutcome.BROKE_THROUGH.name
            ),
            com.morningos.app.data.local.IgnitionRecordEntity(
                avoidedTask = "Email",
                tinyStep = "Read draft",
                frictionTag = com.morningos.app.data.local.FrictionTag.TOO_BIG.name,
                plannedDurationSec = 120,
                actualDurationSec = 60,
                completionState = com.morningos.app.data.local.IgnitionCompletionState.HANDED_OFF.name,
                outcome = com.morningos.app.data.local.IgnitionOutcome.CONTINUED_TO_FOCUS.name
            ),
            com.morningos.app.data.local.IgnitionRecordEntity(
                avoidedTask = "Taxes",
                tinyStep = "Find PDF",
                frictionTag = null,
                plannedDurationSec = 120,
                actualDurationSec = 120,
                completionState = com.morningos.app.data.local.IgnitionCompletionState.COMPLETED.name,
                outcome = com.morningos.app.data.local.IgnitionOutcome.STILL_STUCK.name
            ),
            com.morningos.app.data.local.IgnitionRecordEntity(
                avoidedTask = "Abandoned run",
                tinyStep = "Skip",
                frictionTag = com.morningos.app.data.local.FrictionTag.BORED.name,
                plannedDurationSec = 120,
                actualDurationSec = 10,
                completionState = com.morningos.app.data.local.IgnitionCompletionState.ABANDONED.name,
                outcome = null
            )
        )
        val summary = com.morningos.app.ui.screens.IgnitionStatsCalculator.summarize(records)
        assertEquals(4, summary.totalRecords)
        assertEquals(3, summary.validDenominator) // excludes ABANDONED
        assertEquals(2, summary.breakthroughCount) // BROKE_THROUGH + CONTINUED_TO_FOCUS
        assertEquals(66, summary.breakthroughRatePct) // 2 / 3 = 66%
        assertEquals(com.morningos.app.data.local.FrictionTag.TOO_BIG, summary.mostCommonFriction)
    }

    @Test
    fun oneReelControllerAllowsFirstReelBlocksOnScrollAndResetsOnExit() {
        val controller = com.morningos.app.wellbeing.OneReelSessionController()
        // Home feed never triggers or consumes allowance
        assertFalse(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.HOME_FEED,
                isReelsPagerScrolled = true,
                allowOneReelEnabled = true
            )
        )
        assertFalse(controller.sessionActive)

        // First Reel opened -> allowed!
        assertFalse(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.FULLSCREEN_REELS,
                isReelsPagerScrolled = false,
                allowOneReelEnabled = true
            )
        )
        assertTrue(controller.sessionActive)

        // Non-scroll event while watching first Reel -> still allowed!
        assertFalse(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.FULLSCREEN_REELS,
                isReelsPagerScrolled = false,
                allowOneReelEnabled = true
            )
        )

        // Scrolling on Reels pager -> blocks immediately and ends session
        assertTrue(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.FULLSCREEN_REELS,
                isReelsPagerScrolled = true,
                allowOneReelEnabled = true
            )
        )
        assertFalse(controller.sessionActive)

        // Leaving Reels resets session; disabled mode blocks immediately
        assertFalse(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.OTHER_INSTAGRAM_SCREEN,
                isReelsPagerScrolled = false,
                allowOneReelEnabled = true
            )
        )
        assertTrue(
            controller.shouldBlock(
                screenState = com.morningos.app.wellbeing.InstagramScreenState.FULLSCREEN_REELS,
                isReelsPagerScrolled = false,
                allowOneReelEnabled = false
            )
        )
    }
}
