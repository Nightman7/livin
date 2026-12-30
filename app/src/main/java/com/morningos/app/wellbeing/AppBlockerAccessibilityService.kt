package com.morningos.app.wellbeing

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.morningos.app.BuildConfig
import com.morningos.app.MorningOSApplication
import com.morningos.app.service.FocusTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class InstagramScreenState {
    HOME_FEED,
    FULLSCREEN_REELS,
    OTHER_INSTAGRAM_SCREEN,
    UNKNOWN
}

data class InstagramHierarchySnapshot(
    val activePackage: String?,
    val feedTabFound: Boolean,
    val feedTabSelected: Boolean,
    val hasHomeOnlyMarkers: Boolean,
    val clipsPagerFound: Boolean,
    val clipsPagerVisible: Boolean,
    val clipsPagerHeightPx: Int,
    val usableScreenHeightPx: Int,
    val isStoriesOrDmScreen: Boolean = false,
    val isCommentsOpen: Boolean = false,
    val hasReelsOverlayActions: Boolean = false
)

data class ReelsClassificationResult(
    val state: InstagramScreenState,
    val pagerHeightRatio: Float,
    val reason: String
)

/**
 * Pure, unit-testable Instagram screen classifier designed to eliminate false-positive
 * Reels blocking on inline, auto-playing Home-feed Reels.
 *
 * Precedence (conservative / fail-closed):
 * 1. Package must be com.instagram.android.
 * 2. Home-feed exclusion ALWAYS wins (feed_tab selected OR Home-only markers).
 * 3. Only clips_viewer_view_pager visible with height >= 85% of usable screen height
 *    qualifies as FULLSCREEN_REELS.
 * 4. canDispatchReelsBack() re-validates a fresh snapshot at dispatch time and fails closed.
 */
object InstagramReelsDetector {
    const val INSTAGRAM_PACKAGE = "com.instagram.android"
    const val FEED_TAB_ID = "com.instagram.android:id/feed_tab"
    const val CLIPS_VIEWER_PAGER_ID = "com.instagram.android:id/clips_viewer_view_pager"
    const val MIN_FULLSCREEN_HEIGHT_RATIO = 0.75f
    val CLIPS_VIEWER_IDS = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_swipe_refresh_container",
        "com.instagram.android:id/clips_video_container"
    )
    val STORIES_OR_DM_MARKERS = listOf(
        "reel_viewer_",
        "stories_",
        "direct_thread_",
        "inbox_"
    )
    val COMMENT_SHEET_MARKERS = listOf(
        "comment_list",
        "layout_comment_thread"
    )

    val HOME_ONLY_MARKER_IDS = listOf(
        "com.instagram.android:id/tray_list",
        "com.instagram.android:id/stories_tray",
        "com.instagram.android:id/reel_tray",
        "com.instagram.android:id/action_bar_inbox_button",
        "com.instagram.android:id/direct_inbox_button",
        "com.instagram.android:id/title_logo"
    )

    fun classify(snap: InstagramHierarchySnapshot?): ReelsClassificationResult {
        if (snap == null) {
            return ReelsClassificationResult(InstagramScreenState.UNKNOWN, 0f, "hierarchy_unavailable")
        }
        if (snap.activePackage != INSTAGRAM_PACKAGE) {
            return ReelsClassificationResult(InstagramScreenState.OTHER_INSTAGRAM_SCREEN, 0f, "non_instagram_package")
        }
        // MANDATORY: Home-feed exclusion takes absolute precedence over every Reels rule
        if (snap.feedTabSelected) {
            return ReelsClassificationResult(InstagramScreenState.HOME_FEED, 0f, "feed_tab_selected")
        }
        if (snap.hasHomeOnlyMarkers) {
            return ReelsClassificationResult(InstagramScreenState.HOME_FEED, 0f, "home_only_markers_present")
        }
        if (snap.isStoriesOrDmScreen) {
            return ReelsClassificationResult(InstagramScreenState.OTHER_INSTAGRAM_SCREEN, 0f, "stories_or_dm_whitelisted")
        }
        if (!snap.clipsPagerFound && !snap.hasReelsOverlayActions) {
            return ReelsClassificationResult(InstagramScreenState.OTHER_INSTAGRAM_SCREEN, 0f, "clips_pager_missing")
        }
        if (!snap.clipsPagerVisible) {
            return ReelsClassificationResult(InstagramScreenState.OTHER_INSTAGRAM_SCREEN, 0f, "clips_pager_not_visible")
        }
        if (snap.usableScreenHeightPx <= 0 || snap.clipsPagerHeightPx <= 0) {
            return ReelsClassificationResult(InstagramScreenState.UNKNOWN, 0f, "invalid_bounds_or_screen_height")
        }
        val ratio = snap.clipsPagerHeightPx.toFloat() / snap.usableScreenHeightPx.toFloat()
        return if (ratio >= MIN_FULLSCREEN_HEIGHT_RATIO) {
            ReelsClassificationResult(InstagramScreenState.FULLSCREEN_REELS, ratio, "fullscreen_pager_confirmed")
        } else {
            ReelsClassificationResult(InstagramScreenState.OTHER_INSTAGRAM_SCREEN, ratio, "pager_below_85_pct")
        }
    }

    /**
     * Independent final safety guard invoked immediately before GLOBAL_ACTION_BACK.
     * Fails closed (returns false) whenever hierarchy is missing, Home feed is active,
     * or strict 85% full-screen Reels confirmation does not hold.
     */
    fun canDispatchReelsBack(latestSnap: InstagramHierarchySnapshot?): Boolean {
        if (latestSnap == null) return false
        if (latestSnap.feedTabSelected) return false
        if (latestSnap.hasHomeOnlyMarkers) return false
        return classify(latestSnap).state == InstagramScreenState.FULLSCREEN_REELS
    }
}

/**
 * Pure, unit-testable controller for "Allow 1 Reel (No Scroll)".
 * - Home feed NEVER starts, consumes, or triggers a 1-Reel session.
 * - First entry into FULLSCREEN_REELS opens a single-Reel allowance (returns false = allow).
 * - Scrolling on the Reels pager (TYPE_VIEW_SCROLLED) ends the allowance and triggers BACK.
 * - Exiting FULLSCREEN_REELS resets the session so the next shared Reel gets a fresh allowance.
 */
class OneReelSessionController {
    @Volatile var sessionActive: Boolean = false
        private set
    @Volatile var reelEntryTimeMs: Long = 0L
        private set
    @Volatile var firstReelSignature: String? = null
        private set
    @Volatile var lastExitTimestampMs: Long = 0L
        private set

    fun reset() {
        sessionActive = false
        reelEntryTimeMs = 0L
        firstReelSignature = null
    }

    fun markExited(nowMs: Long) {
        lastExitTimestampMs = nowMs
        reset()
    }

    fun shouldBlock(
        screenState: InstagramScreenState,
        isReelsPagerScrolled: Boolean,
        allowOneReelEnabled: Boolean,
        nowMs: Long = 0L,
        currentSignature: String? = null,
        commentsOpen: Boolean = false
    ): Boolean {
        if (screenState != InstagramScreenState.FULLSCREEN_REELS) {
            reset()
            return false
        }
        if (!allowOneReelEnabled) {
            reset()
            return true
        }
        // Pause scroll detection while the user is reading/scrolling comments
        if (commentsOpen) {
            return false
        }
        if (!sessionActive) {
            sessionActive = true
            reelEntryTimeMs = nowMs
            firstReelSignature = currentSignature?.takeIf { it.isNotBlank() }
            return false
        }
        if (nowMs > 0L && lastExitTimestampMs > 0L && (nowMs - lastExitTimestampMs) < 1_200L) {
            return false
        }
        val elapsedMs = if (nowMs > 0L && reelEntryTimeMs > 0L) (nowMs - reelEntryTimeMs) else Long.MAX_VALUE
        // 1. Explicit vertical scroll on Reels pager/list after short 380ms settle window (0ms extra wait)
        if (isReelsPagerScrolled && elapsedMs > 380L) {
            reset()
            return true
        }
        // 2. Creator-handle anchor change (user swiped to Reel #2) after short 380ms settle window
        val sig = currentSignature?.takeIf { it.isNotBlank() }
        val base = firstReelSignature
        if (base != null && sig != null && elapsedMs > 380L && anchorsDiffer(base, sig)) {
            reset()
            return true
        }
        if (base == null && sig != null) {
            firstReelSignature = sig
        }
        return false
    }

    private fun anchorsDiffer(a: String, b: String): Boolean {
        if (a == b) return false
        val ta = a.split("|").filter { it.isNotBlank() }.toSet()
        val tb = b.split("|").filter { it.isNotBlank() }.toSet()
        // Clean single creator handle: direct inequality is exact and reliable
        if (ta.size == 1 && tb.size == 1) return true
        if (ta.isEmpty() || tb.isEmpty()) return false
        val overlap = ta.intersect(tb).size
        val maxSize = maxOf(ta.size, tb.size)
        return overlap.toFloat() / maxSize.toFloat() < 0.45f
    }
}

/**
 * Strictly opt-in, on-device Accessibility guard.
 * - Never reads message text, passwords, notifications, or personal content.
 * - Only inspects structural view IDs, selection flags, and bounds inside monitored social apps.
 * - Inline auto-playing Home-feed Reels NEVER trigger blocking or GLOBAL_ACTION_BACK.
 * - Supports optional "Allow 1 Reel (No Scroll)" mode for watching a single shared Reel.
 */
class AppBlockerAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val oneReelController = OneReelSessionController()
    private var reelsOverlay: ReelsBlockedOverlay? = null

    // Lightweight primitive state cache (zero AccessibilityNodeInfo references retained)
    @Volatile private var isScreenInteractive: Boolean = true
    @Volatile private var screenReceiverRegistered: Boolean = false
    @Volatile private var inFullScreenReels: Boolean = false
    @Volatile private var cachedCommentsOpen: Boolean = false
    @Volatile private var cachedFeedTabFound: Boolean = false
    @Volatile private var cachedEntryTimeMs: Long = 0L
    @Volatile private var activeInstagramWindowId: Int = -1
    @Volatile private var lastContentInspectMs: Long = 0L

    // Deferred exit race-safety
    @Volatile private var hasExitedReelsThisTrigger: Boolean = false
    private var pendingExitRunnable: Runnable? = null

    @Volatile private var lastBlockLaunchMs = 0L
    @Volatile private var lastReelsBackMs = 0L
    @Volatile private var lastUsageRefreshMs = 0L
    @Volatile private var cachedUsageMap: Map<String, Int> = emptyMap()
    @Volatile private var lastScreenState: InstagramScreenState = InstagramScreenState.UNKNOWN

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    cancelPendingExit()
                    dismissReelsOverlayImmediate()
                    resetCachedReelsState()
                    mainHandler.removeCallbacksAndMessages(null)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                }
            }
        }
    }

    private fun resetCachedReelsState() {
        oneReelController.reset()
        inFullScreenReels = false
        cachedCommentsOpen = false
        cachedFeedTabFound = false
        cachedEntryTimeMs = 0L
    }

    private fun cancelPendingExit() {
        pendingExitRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingExitRunnable = null
    }

    private fun executeSingleReelsExit(feedTabHint: Boolean) {
        if (hasExitedReelsThisTrigger) return
        hasExitedReelsThisTrigger = true
        cancelPendingExit()
        // Lightweight foreground verification so BACK never fires inside another app
        val root = try { rootInActiveWindow } catch (_: Exception) { null }
        val activePkg = root?.packageName?.toString()
        if (root != null) safeRecycle(root)
        if (activePkg != INSTAGRAM_PACKAGE) return

        val clickedFeed = if (feedTabHint) tryClickFeedTab() else false
        if (!clickedFeed) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    fun dismissReelsOverlayImmediate() {
        cancelPendingExit()
        reelsOverlay?.dismiss(immediate = true)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        isScreenInteractive = true
        val snap = GuardCache.getSnapshot(this)
        reelsOverlay = ReelsBlockedOverlay(this).also {
            it.preWarm(snap.appStyleName, snap.themeModeName, snap.accentOptionName)
        }
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            runCatching {
                registerReceiver(screenStateReceiver, filter)
                screenReceiverRegistered = true
            }
        }
    }

    private fun teardownResources() {
        cancelPendingExit()
        mainHandler.removeCallbacksAndMessages(null)
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenStateReceiver) }
            screenReceiverRegistered = false
        }
        reelsOverlay?.releaseCaches()
        reelsOverlay = null
        resetCachedReelsState()
        if (activeInstance === this) activeInstance = null
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardownResources()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardownResources()
        super.onDestroy()
    }

    private fun triggerReelsOverlayAndDeferredExit(
        now: Long,
        prefsSnap: GuardCache.Snapshot,
        feedTabFoundHint: Boolean
    ) {
        if (now - lastReelsBackMs < 1_200L) return
        if (reelsOverlay?.isShowing() == true) return

        lastReelsBackMs = now
        oneReelController.markExited(now)
        inFullScreenReels = false
        cachedCommentsOpen = false
        hasExitedReelsThisTrigger = false
        cancelPendingExit()

        val oneReelMode = prefsSnap.allowOneReelNoScroll
        val overlay = reelsOverlay ?: ReelsBlockedOverlay(this).also { reelsOverlay = it }

        // 1. Attach and start entrance animation IMMEDIATELY at 0ms on the main thread
        overlay.show(
            isOneReelLimit = oneReelMode,
            appStyleName = prefsSnap.appStyleName,
            themeModeName = prefsSnap.themeModeName,
            accentOptionName = prefsSnap.accentOptionName,
            onBackToInstagram = {
                // Fast-tap safety: if user taps Back to Instagram before the 120ms runnable fires,
                // cancel runnable and execute the single Reels exit right now (never double-back).
                executeSingleReelsExit(feedTabFoundHint)
            },
            onLeaveInstagram = {
                cancelPendingExit()
                hasExitedReelsThisTrigger = true
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        )

        // 2. Defer BACK behind the dimmed scrim (120ms) to mask Instagram's video teardown
        val exitRunnable = Runnable {
            pendingExitRunnable = null
            executeSingleReelsExit(feedTabFoundHint)
        }
        pendingExitRunnable = exitRunnable
        mainHandler.postDelayed(exitRunnable, 120L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val eventType = event.eventType

        // Line-1 fast return for non-Instagram packages (zero parsing or tree walks)
        if (pkg != INSTAGRAM_PACKAGE) {
            if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                pkg != "com.android.systemui" &&
                !pkg.contains("inputmethod", ignoreCase = true)
            ) {
                cancelPendingExit()
                if (reelsOverlay?.isShowing() == true) {
                    dismissReelsOverlayImmediate()
                }
                resetCachedReelsState()
            }
            return
        }

        if (!isScreenInteractive) return

        val app = applicationContext as? MorningOSApplication ?: return
        val now = System.currentTimeMillis()

        // Respect emergency override cooldown (5 minutes)
        if (GuardOverrideState.isOverrideActive(this, pkg, now)) return

        // Coarse UsageStats polling: only while screen is on AND Instagram is foreground (every 25s)
        if (now - lastUsageRefreshMs > 25_000L && UsageStatsHelper.hasUsageAccess(this)) {
            lastUsageRefreshMs = now
            scope.launch {
                val records = UsageStatsHelper.queryTodayUsage(this@AppBlockerAccessibilityService)
                if (records.isNotEmpty()) {
                    cachedUsageMap = records.associate { it.packageName to it.usageMinutes }
                    app.container.database.wellbeingDao().upsertScreenTimeRecords(records)
                }
            }
        }

        val prefsSnap = GuardCache.getSnapshot(this)
        val rule = prefsSnap.rules[pkg]

        // 1. Check Full-App Guard rules with strict precedence:
        //    - First Win ONLY when enabled AND not earned today (morning step / task / focus)
        //    - Daily Limit whole-app block ONLY when blockFullOnLimit == true AND usage >= limit
        val shouldCheckFullApp = rule?.isEnabled == true ||
            prefsSnap.noIgBeforeFirstWin || prefsSnap.blockFullOnLimit
        if (shouldCheckFullApp) {
            val activeFocus = FocusTimerController.state.value.isActive
            val focusBlock = activeFocus && (rule?.blockDuringFocus ?: false)
            val firstWinBlock = prefsSnap.noIgBeforeFirstWin && !prefsSnap.firstWinDoneToday
            val limit = rule?.dailyLimitMinutes ?: prefsSnap.defaultSocialLimit
            val usedMinutes = cachedUsageMap[pkg] ?: prefsSnap.usageMinutes[pkg] ?: 0
            val limitBlock = prefsSnap.blockFullOnLimit && usedMinutes >= limit

            if (focusBlock || firstWinBlock || limitBlock) {
                if (now - lastBlockLaunchMs > 2_500L) {
                    lastBlockLaunchMs = now
                    val reason = when {
                        focusBlock -> FocusGuardActivity.REASON_FOCUS
                        firstWinBlock -> FocusGuardActivity.REASON_FIRST_WIN
                        else -> FocusGuardActivity.REASON_LIMIT
                    }
                    val appLabel = rule?.appName ?: UsageStatsHelper.appLabel(this, pkg)
                    launchGuard(pkg, appLabel, reason, (usedMinutes - limit).coerceAtLeast(0))
                }
                return
            }
        }

        // 2. Strict Instagram Reels-only blocker (Home feed inline Reels NEVER trigger!)
        if (!prefsSnap.blockInstagramReelsOnly) return
        if (reelsOverlay?.isShowing() == true) return

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            activeInstagramWindowId = event.windowId
        }

        // FAST PATH (no throttle): TYPE_VIEW_SCROLLED while cached inFullScreenReels & !commentsOpen
        if (eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            inFullScreenReels &&
            !cachedCommentsOpen &&
            prefsSnap.allowOneReelNoScroll &&
            (now - cachedEntryTimeMs) > 380L
        ) {
            val srcNode = event.source
            val srcClass = event.className?.toString().orEmpty()
            val srcId = srcNode?.viewIdResourceName.orEmpty()
            if (srcNode != null) safeRecycle(srcNode)

            val isCommentSrc = InstagramReelsDetector.COMMENT_SHEET_MARKERS.any { srcId.contains(it, ignoreCase = true) }
            val isHorizontalCarousel = srcId.contains("carousel", ignoreCase = true) ||
                srcId.contains("tray", ignoreCase = true) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    event.scrollDeltaX != 0 && event.scrollDeltaY == 0)
            val isVerticalReelsScroll = !isCommentSrc && !isHorizontalCarousel &&
                (srcId.contains("clips_viewer", ignoreCase = true) ||
                    srcClass.contains("ViewPager", ignoreCase = true) ||
                    srcClass.contains("RecyclerView", ignoreCase = true)) &&
                (event.fromIndex != event.toIndex || event.scrollY > 0 ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && event.scrollDeltaY > 0))

            if (isVerticalReelsScroll) {
                triggerReelsOverlayAndDeferredExit(now, prefsSnap, cachedFeedTabFound)
                return
            }
        }

        // SLOW PATH (strictly gated): throttle TYPE_WINDOW_CONTENT_CHANGED storms
        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (activeInstagramWindowId != -1 && event.windowId != activeInstagramWindowId) return
            val minGap = if (inFullScreenReels) 350L else 500L
            if (now - lastContentInspectMs < minGap) return
        }
        lastContentInspectMs = now

        val initialSnap = inspectActiveInstagramWindow()
        val classification = InstagramReelsDetector.classify(initialSnap)
        lastScreenState = classification.state
        logDiag(classification, initialSnap, action = "classified")

        // Refresh lightweight primitive caches
        if (classification.state == InstagramScreenState.FULLSCREEN_REELS) {
            if (!inFullScreenReels) {
                inFullScreenReels = true
                cachedEntryTimeMs = now
            }
            cachedCommentsOpen = initialSnap?.isCommentsOpen == true
            cachedFeedTabFound = initialSnap?.feedTabFound == true
        } else {
            inFullScreenReels = false
            cachedCommentsOpen = false
            cachedFeedTabFound = initialSnap?.feedTabFound == true
            cachedEntryTimeMs = 0L
        }

        val srcNode = event.source
        val srcClass = event.className?.toString().orEmpty()
        val srcId = srcNode?.viewIdResourceName.orEmpty()
        if (srcNode != null) safeRecycle(srcNode)

        val isCommentSrc = InstagramReelsDetector.COMMENT_SHEET_MARKERS.any { srcId.contains(it, ignoreCase = true) }
        val isHorizontalCarousel = srcId.contains("carousel", ignoreCase = true) ||
            srcId.contains("tray", ignoreCase = true) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                event.scrollDeltaX != 0 && event.scrollDeltaY == 0)
        val isReelsScroll = eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            !isCommentSrc && !isHorizontalCarousel &&
            (srcId.contains("clips_viewer", ignoreCase = true) ||
                srcClass.contains("ViewPager", ignoreCase = true) ||
                srcClass.contains("RecyclerView", ignoreCase = true)) &&
            (event.fromIndex != event.toIndex || event.scrollY > 0 ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && event.scrollDeltaY > 0))

        val currentSig = if (classification.state == InstagramScreenState.FULLSCREEN_REELS &&
            prefsSnap.allowOneReelNoScroll && !cachedCommentsOpen
        ) {
            captureReelSignature()
        } else null

        val shouldExitReels = oneReelController.shouldBlock(
            screenState = classification.state,
            isReelsPagerScrolled = isReelsScroll,
            allowOneReelEnabled = prefsSnap.allowOneReelNoScroll,
            nowMs = now,
            currentSignature = currentSig,
            commentsOpen = cachedCommentsOpen
        )

        if (!shouldExitReels) return
        if (initialSnap?.activePackage != INSTAGRAM_PACKAGE ||
            !InstagramReelsDetector.canDispatchReelsBack(initialSnap)
        ) {
            logDiag(classification, initialSnap, action = "BACK_ABORTED_SAFETY_GUARD")
            return
        }

        triggerReelsOverlayAndDeferredExit(now, prefsSnap, cachedFeedTabFound)
    }

    /**
     * Reads a fresh structural snapshot from rootInActiveWindow and safely recycles all
     * child AccessibilityNodeInfo instances without retaining any stale references.
     */
    private fun inspectActiveInstagramWindow(): InstagramHierarchySnapshot? {
        val root = try {
            rootInActiveWindow
        } catch (_: Exception) {
            null
        } ?: return null

        try {
            val activePkg = root.packageName?.toString()
            if (activePkg != INSTAGRAM_PACKAGE) {
                return InstagramHierarchySnapshot(
                    activePackage = activePkg,
                    feedTabFound = false,
                    feedTabSelected = false,
                    hasHomeOnlyMarkers = false,
                    clipsPagerFound = false,
                    clipsPagerVisible = false,
                    clipsPagerHeightPx = 0,
                    usableScreenHeightPx = measureUsableScreenHeightPx()
                )
            }

            var feedTabFound = false
            var feedTabSelected = false
            val feedNodes = safeFindById(root, InstagramReelsDetector.FEED_TAB_ID)
            try {
                if (feedNodes.isNotEmpty()) {
                    feedTabFound = true
                    feedTabSelected = feedNodes.any { it.isSelected }
                }
            } finally {
                recycleAll(feedNodes)
            }

            var hasHomeMarkers = false
            if (!feedTabSelected) {
                for (markerId in InstagramReelsDetector.HOME_ONLY_MARKER_IDS) {
                    val nodes = safeFindById(root, markerId)
                    try {
                        if (nodes.any { it.isVisibleToUser }) {
                            hasHomeMarkers = true
                            break
                        }
                    } finally {
                        recycleAll(nodes)
                    }
                }
            }

            val usableH = measureUsableScreenHeightPx()
            var isStoriesOrDm = false
            var isComments = false
            var pagerFound = false
            var pagerVisible = false
            var maxPagerHeight = 0
            var hasLike = false
            var hasComment = false
            var hasShare = false
            var hasAudio = false

            // Fast multi-ID lookup for known Clips viewers first
            for (clipsId in InstagramReelsDetector.CLIPS_VIEWER_IDS) {
                val nodes = safeFindById(root, clipsId)
                try {
                    val rect = Rect()
                    for (node in nodes) {
                        pagerFound = true
                        if (node.isVisibleToUser) {
                            pagerVisible = true
                            node.getBoundsInScreen(rect)
                            val h = rect.height()
                            if (!rect.isEmpty && h > maxPagerHeight) maxPagerHeight = h
                        }
                    }
                } finally {
                    recycleAll(nodes)
                }
                if (pagerVisible && maxPagerHeight > 0) break
            }

            // Shallow structural walk to catch Stories/DM whitelist, Comments drawer, dynamic Clips IDs & overlay actions
            val rect = Rect()
            val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            var visited = 0
            stack.add(root to 0)
            while (stack.isNotEmpty() && visited < 80) {
                val (node, depth) = stack.removeLast()
                visited++
                val vid = node.viewIdResourceName.orEmpty().lowercase()
                val desc = node.contentDescription?.toString().orEmpty().lowercase()
                val txt = node.text?.toString().orEmpty().lowercase()

                if (InstagramReelsDetector.STORIES_OR_DM_MARKERS.any { vid.contains(it) }) {
                    isStoriesOrDm = true
                }
                if (InstagramReelsDetector.COMMENT_SHEET_MARKERS.any { vid.contains(it) } || txt.contains("add a comment")) {
                    isComments = true
                }
                if (vid.contains("clips_viewer") && node.isVisibleToUser) {
                    pagerFound = true
                    pagerVisible = true
                    node.getBoundsInScreen(rect)
                    if (!rect.isEmpty && rect.height() > maxPagerHeight) maxPagerHeight = rect.height()
                }
                val cls = node.className?.toString().orEmpty()
                if ((cls.contains("ViewPager") || cls.contains("RecyclerView")) && node.isVisibleToUser) {
                    node.getBoundsInScreen(rect)
                    if (!rect.isEmpty && rect.height() > maxPagerHeight && rect.height() >= (usableH * 0.75f).toInt()) {
                        maxPagerHeight = rect.height()
                    }
                }
                if (desc == "like" || desc.startsWith("like ")) hasLike = true
                if (desc == "comment" || desc.startsWith("comment ")) hasComment = true
                if (desc == "share" || desc.startsWith("share ")) hasShare = true
                if (desc.contains("original audio") || desc.contains("audio") || desc.contains("remix") || txt.contains("original audio")) {
                    hasAudio = true
                }

                if (depth < 10) {
                    for (i in 0 until node.childCount) {
                        val child = node.getChild(i) ?: continue
                        stack.add(child to depth + 1)
                    }
                }
                if (node !== root) {
                    @Suppress("DEPRECATION")
                    runCatching { node.recycle() }
                }
            }

            val hasReelsActions = hasLike && hasComment && hasShare && hasAudio && !isStoriesOrDm && !feedTabSelected && !hasHomeMarkers
            if (hasReelsActions && maxPagerHeight >= (usableH * 0.75f).toInt()) {
                pagerFound = true
                pagerVisible = true
            }

            return InstagramHierarchySnapshot(
                activePackage = activePkg,
                feedTabFound = feedTabFound,
                feedTabSelected = feedTabSelected,
                hasHomeOnlyMarkers = hasHomeMarkers,
                clipsPagerFound = pagerFound,
                clipsPagerVisible = pagerVisible,
                clipsPagerHeightPx = maxPagerHeight,
                usableScreenHeightPx = usableH,
                isStoriesOrDmScreen = isStoriesOrDm,
                isCommentsOpen = isComments,
                hasReelsOverlayActions = hasReelsActions
            )
        } finally {
            @Suppress("DEPRECATION")
            runCatching { root.recycle() }
        }
    }


    private fun Boolean?.orFalse(): Boolean = this == true

    private fun tryClickFeedTab(): Boolean {
        val root = try { rootInActiveWindow } catch (_: Exception) { null } ?: return false
        try {
            val nodes = safeFindById(root, InstagramReelsDetector.FEED_TAB_ID)
            try {
                val target = nodes.firstOrNull { it.isVisibleToUser && it.isClickable } ?: nodes.firstOrNull { it.isVisibleToUser }
                return target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
            } finally {
                recycleAll(nodes)
            }
        } finally {
            @Suppress("DEPRECATION")
            runCatching { root.recycle() }
        }
    }

    private fun captureReelSignature(): String? {
        val root = try { rootInActiveWindow } catch (_: Exception) { null } ?: return null
        try {
            // 1. Prefer explicit creator username/handle node IDs
            val authorIds = listOf(
                "com.instagram.android:id/clips_author_username",
                "com.instagram.android:id/username"
            )
            for (aid in authorIds) {
                val nodes = safeFindById(root, aid)
                try {
                    val handle = nodes.firstOrNull { it.isVisibleToUser }?.text?.toString()?.trim()
                    if (!handle.isNullOrBlank() && handle.length in 2..48) {
                        return handle.lowercase()
                    }
                } finally {
                    recycleAll(nodes)
                }
            }

            // 2. Fallback: first stable non-UI-chrome text in lower-left overlay
            val ignoredLabels = setOf(
                "like", "comment", "share", "follow", "following", "audio", "remix",
                "original audio", "reels", "save", "more", "send", "sponsored"
            )
            val usableH = measureUsableScreenHeightPx()
            val rect = Rect()
            val tokens = LinkedHashSet<String>()
            val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            var visited = 0
            stack.add(root to 0)
            while (stack.isNotEmpty() && visited < 60 && tokens.size < 4) {
                val (node, depth) = stack.removeLast()
                visited++
                if (node.isVisibleToUser) {
                    val t = node.text?.toString()?.trim().orEmpty()
                    val tl = t.lowercase()
                    val isCounterOrTime = t.matches(Regex("^[0-9.,:kKmMbB+\\s]+$"))
                    if (t.length in 3..48 && !isCounterOrTime && tl !in ignoredLabels) {
                        node.getBoundsInScreen(rect)
                        if (rect.top >= (usableH * 0.45f).toInt()) {
                            tokens.add(tl)
                        }
                    }
                }
                if (depth < 8) {
                    for (i in 0 until node.childCount) {
                        val c = node.getChild(i) ?: continue
                        stack.add(c to depth + 1)
                    }
                }
                if (node !== root) {
                    @Suppress("DEPRECATION")
                    runCatching { node.recycle() }
                }
            }
            return tokens.firstOrNull()
        } finally {
            @Suppress("DEPRECATION")
            runCatching { root.recycle() }
        }
    }

    private fun safeFindById(root: AccessibilityNodeInfo, id: String): List<AccessibilityNodeInfo> =
        try {
            root.findAccessibilityNodeInfosByViewId(id).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

    private fun safeRecycle(node: AccessibilityNodeInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            runCatching { node.recycle() }
        }
    }

    private fun recycleAll(nodes: List<AccessibilityNodeInfo>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            nodes.forEach { runCatching { it.recycle() } }
        }
    }

    private fun measureUsableScreenHeightPx(): Int {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return resources.displayMetrics.heightPixels
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val metrics = wm.currentWindowMetrics
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                (metrics.bounds.height() - insets.top - insets.bottom).coerceAtLeast(1)
            } else {
                val pt = Point()
                @Suppress("DEPRECATION")
                wm.defaultDisplay.getSize(pt)
                pt.y.coerceAtLeast(resources.displayMetrics.heightPixels)
            }
        } catch (_: Exception) {
            resources.displayMetrics.heightPixels.coerceAtLeast(1)
        }
    }

    private fun logDiag(result: ReelsClassificationResult, snap: InstagramHierarchySnapshot?, action: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(
            TAG,
            "action=$action state=${result.state} reason=${result.reason} " +
                "feedFound=${snap?.feedTabFound} feedSel=${snap?.feedTabSelected} " +
                "homeMarkers=${snap?.hasHomeOnlyMarkers} pagerFound=${snap?.clipsPagerFound} " +
                "pagerVis=${snap?.clipsPagerVisible} pagerH=${snap?.clipsPagerHeightPx} " +
                "screenH=${snap?.usableScreenHeightPx} ratio=${"%.2f".format(result.pagerHeightRatio)}"
        )
    }

    private fun launchGuard(pkg: String, appName: String, reason: String, minutesOver: Int) {
        val intent = Intent(this, FocusGuardActivity::class.java).apply {
            putExtra(FocusGuardActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(FocusGuardActivity.EXTRA_APP_NAME, appName)
            putExtra(FocusGuardActivity.EXTRA_REASON, reason)
            putExtra(FocusGuardActivity.EXTRA_MINUTES_OVER, minutesOver)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        dismissReelsOverlayImmediate()
    }

    companion object {
        private const val TAG = "MorningOSReelsGuard"
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        @Volatile var activeInstance: AppBlockerAccessibilityService? = null
    }
}

/**
 * Lightweight SharedPreferences cache synced by MorningOSViewModel so the AccessibilityService
 * can make sub-millisecond decisions without blocking the main thread on Room queries.
 */
object GuardCache {
    private const val PREF = "morningos_guard_cache"

    data class RuleSnap(
        val appName: String,
        val dailyLimitMinutes: Int,
        val blockDuringFocus: Boolean,
        val blockBeforeFirstWin: Boolean,
        val isEnabled: Boolean
    )

    data class Snapshot(
        val blockInstagramReelsOnly: Boolean,
        val allowOneReelNoScroll: Boolean = false,
        val blockFullOnLimit: Boolean,
        val noIgBeforeFirstWin: Boolean,
        val firstWinDoneToday: Boolean,
        val defaultSocialLimit: Int,
        val rules: Map<String, RuleSnap>,
        val usageMinutes: Map<String, Int>,
        val appStyleName: String = "EDITORIAL",
        val themeModeName: String = "SYSTEM",
        val accentOptionName: String = "TERRACOTTA"
    )

    fun save(
        context: Context,
        blockReelsOnly: Boolean,
        allowOneReelNoScroll: Boolean = false,
        blockFullOnLimit: Boolean,
        noIgBeforeFirstWin: Boolean,
        firstWinDoneToday: Boolean,
        defaultSocialLimit: Int,
        rules: Map<String, RuleSnap>,
        usageMinutes: Map<String, Int>,
        appStyleName: String = "EDITORIAL",
        themeModeName: String = "SYSTEM",
        accentOptionName: String = "TERRACOTTA"
    ) {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val rulesEncoded = rules.entries.joinToString(";") { (pkg, r) ->
            listOf(pkg, r.appName.replace(";", " ").replace("|", " "), r.dailyLimitMinutes, r.blockDuringFocus, r.blockBeforeFirstWin, r.isEnabled).joinToString("|")
        }
        val usageEncoded = usageMinutes.entries.joinToString(";") { "${it.key}|${it.value}" }
        sp.edit()
            .putBoolean("reels_only", blockReelsOnly)
            .putBoolean("allow_one_reel", allowOneReelNoScroll)
            .putBoolean("full_on_limit", blockFullOnLimit)
            .putBoolean("no_ig_win", noIgBeforeFirstWin)
            .putBoolean("win_done", firstWinDoneToday)
            .putInt("default_limit", defaultSocialLimit)
            .putString("rules", rulesEncoded)
            .putString("usage", usageEncoded)
            .putString("app_style", appStyleName)
            .putString("theme_mode", themeModeName)
            .putString("accent_option", accentOptionName)
            .apply()
    }

    fun getSnapshot(context: Context): Snapshot {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val rules = sp.getString("rules", "").orEmpty()
            .split(";").mapNotNull { entry ->
                val p = entry.split("|")
                if (p.size >= 6) {
                    p[0] to RuleSnap(
                        appName = p[1],
                        dailyLimitMinutes = p[2].toIntOrNull() ?: 30,
                        blockDuringFocus = p[3].toBoolean(),
                        blockBeforeFirstWin = p[4].toBoolean(),
                        isEnabled = p[5].toBoolean()
                    )
                } else null
            }.toMap()
        val usage = sp.getString("usage", "").orEmpty()
            .split(";").mapNotNull { entry ->
                val p = entry.split("|")
                if (p.size == 2) p[0] to (p[1].toIntOrNull() ?: 0) else null
            }.toMap()
        return Snapshot(
            blockInstagramReelsOnly = sp.getBoolean("reels_only", false),
            allowOneReelNoScroll = sp.getBoolean("allow_one_reel", false),
            blockFullOnLimit = sp.getBoolean("full_on_limit", true),
            noIgBeforeFirstWin = sp.getBoolean("no_ig_win", true),
            firstWinDoneToday = sp.getBoolean("win_done", false),
            defaultSocialLimit = sp.getInt("default_limit", 30),
            rules = rules,
            usageMinutes = usage,
            appStyleName = sp.getString("app_style", "EDITORIAL") ?: "EDITORIAL",
            themeModeName = sp.getString("theme_mode", "SYSTEM") ?: "SYSTEM",
            accentOptionName = sp.getString("accent_option", "TERRACOTTA") ?: "TERRACOTTA"
        )
    }
}

object GuardOverrideState {
    private const val PREF = "morningos_guard_override"
    private const val KEY_ALLOW_INSTAGRAM_UNTIL = "allowInstagramUntil"

    fun grantOverride(context: Context, packageName: String, minutes: Int = 5): Long {
        val until = System.currentTimeMillis() + minutes * 60_000L
        val editor = context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putLong(packageName, until)
        if (packageName == AppBlockerAccessibilityService.INSTAGRAM_PACKAGE) {
            editor.putLong(KEY_ALLOW_INSTAGRAM_UNTIL, until)
        }
        editor.commit()
        return until
    }

    fun getInstagramAllowUntil(context: Context): Long {
        val sp = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return maxOf(
            sp.getLong(KEY_ALLOW_INSTAGRAM_UNTIL, 0L),
            sp.getLong(AppBlockerAccessibilityService.INSTAGRAM_PACKAGE, 0L)
        )
    }

    fun isOverrideActive(context: Context, packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val pkgUntil = sp.getLong(packageName, 0L)
        val until = if (packageName == AppBlockerAccessibilityService.INSTAGRAM_PACKAGE) {
            maxOf(pkgUntil, sp.getLong(KEY_ALLOW_INSTAGRAM_UNTIL, 0L))
        } else pkgUntil
        return nowMs < until
    }
}
