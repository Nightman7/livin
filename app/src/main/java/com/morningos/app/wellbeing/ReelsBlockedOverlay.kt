package com.morningos.app.wellbeing

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.morningos.app.R
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.AppStyle
import com.morningos.app.ui.theme.ThemeMode

/**
 * Ultra-fast, pre-warmed native-View TYPE_ACCESSIBILITY_OVERLAY popup for Reels Guard.
 *
 * - Pre-warms only lightweight immutable assets (Typeface, vector Drawable, parsed theme ints).
 *   Never retains detached View graphs, Bitmaps, or Activity contexts in memory.
 * - Uses separate scrim & card views with GPU .withLayer() and style-tuned tactile animations
 *   (Editorial soft overshoot, Cyber crisp lock-in, Pop playful spring).
 * - Uses FLAG_HARDWARE_ACCELERATED and windowAnimations = 0 so system transitions never fight ours.
 */
class ReelsBlockedOverlay(private val context: Context) {

    private data class ThemeTokens(
        val key: String,
        val style: AppStyle,
        val isDark: Boolean,
        val isAmoled: Boolean,
        val cardBgColor: Int,
        val cardBorderColor: Int,
        val textPrimaryColor: Int,
        val textSecondaryColor: Int,
        val badgeBgColor: Int,
        val badgeFgColor: Int,
        val ctaBgColor: Int,
        val shadowColor: Int
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    // Lightweight pre-warmed immutable assets (refreshed only when theme preferences change)
    private var editorialTypeface: Typeface? = null
    private var bricolageTypeface: Typeface? = null
    private var plusJakartaBoldTypeface: Typeface? = null
    private var shieldDrawableBase: Drawable? = null
    private var cachedTokens: ThemeTokens? = null

    @Volatile
    private var overlayView: View? = null
    private var scrimView: View? = null
    private var cardView: View? = null
    private var isDismissing: Boolean = false

    // Shared interpolators (zero allocation per swipe)
    private val scrimEnterInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
    private val cyberEnterInterpolator = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
    private val editorialEnterInterpolator = OvershootInterpolator(1.1f)
    private val popEnterInterpolator = OvershootInterpolator(1.55f)
    private val exitInterpolator = PathInterpolator(0.4f, 0f, 1f, 1f)

    fun isShowing(): Boolean = overlayView != null

    /**
     * Pre-warm lightweight font, small vector drawable, and parsed theme color ints.
     * Safe to call on service connect or whenever GuardCache preferences change.
     */
    fun preWarm(appStyleName: String, themeModeName: String, accentOptionName: String) {
        if (editorialTypeface == null) {
            editorialTypeface = runCatching {
                ResourcesCompat.getFont(context, R.font.instrument_serif_regular)
            }.getOrNull()
        }
        if (bricolageTypeface == null) {
            bricolageTypeface = runCatching {
                ResourcesCompat.getFont(context, R.font.bricolage_grotesque_extrabold)
            }.getOrNull()
        }
        if (plusJakartaBoldTypeface == null) {
            plusJakartaBoldTypeface = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold)
            }.getOrNull()
        }
        if (shieldDrawableBase == null) {
            shieldDrawableBase = runCatching {
                ContextCompat.getDrawable(context, R.drawable.ic_shield_guard)?.constantState
                    ?.newDrawable(context.resources)?.mutate()
            }.getOrNull()
        }
        resolveTokens(appStyleName, themeModeName, accentOptionName)
    }

    private fun resolveTokens(
        appStyleName: String,
        themeModeName: String,
        accentOptionName: String
    ): ThemeTokens {
        val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val key = "$appStyleName|$themeModeName|$accentOptionName|$isSystemDark"
        cachedTokens?.let { if (it.key == key) return it }

        val style = runCatching { AppStyle.valueOf(appStyleName) }.getOrDefault(AppStyle.EDITORIAL)
        val themeMode = runCatching { ThemeMode.valueOf(themeModeName) }.getOrDefault(ThemeMode.SYSTEM)
        val accentOption = runCatching { AccentColorOption.valueOf(accentOptionName) }
            .getOrDefault(AccentColorOption.TERRACOTTA)

        val isDark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
            ThemeMode.SYSTEM -> isSystemDark
        }
        val isAmoled = themeMode == ThemeMode.AMOLED
        val isPop = style == AppStyle.POP
        val isCyber = style == AppStyle.CYBER

        val charcoalInk = Color.parseColor("#141311")
        val popButterYellow = Color.parseColor("#F6DC6B")
        val cardBgColor = when {
            isPop && isAmoled -> Color.parseColor("#101013")
            isPop && isDark -> Color.parseColor("#17171B")
            isPop -> Color.WHITE
            isCyber && isAmoled -> Color.parseColor("#0D0E10")
            isCyber && isDark -> Color.parseColor("#13151A")
            isCyber -> Color.WHITE
            isAmoled -> Color.parseColor("#141412")
            isDark -> Color.parseColor("#1C1B18")
            else -> Color.WHITE
        }
        val cardBorderColor = when {
            isPop -> charcoalInk
            isCyber && isAmoled -> Color.parseColor("#222429")
            isCyber && isDark -> Color.parseColor("#262A33")
            isCyber -> Color.parseColor("#D8DCE3")
            isAmoled -> Color.parseColor("#242320")
            isDark -> Color.parseColor("#2A2925")
            else -> Color.parseColor("#E0DBD1")
        }
        val textPrimaryColor = when {
            isCyber && isDark -> Color.parseColor("#F0F2F6")
            isCyber -> Color.parseColor("#14161A")
            isPop && isDark -> Color.parseColor("#F7F5F0")
            isPop -> charcoalInk
            isDark -> Color.parseColor("#F2F0EA")
            else -> Color.parseColor("#292929")
        }
        val textSecondaryColor = when {
            isCyber && isDark -> Color.parseColor("#8B93A3")
            isCyber -> Color.parseColor("#606774")
            isPop && isDark -> Color.parseColor("#A6A49C")
            isPop -> Color.parseColor("#56534C")
            isDark -> Color.parseColor("#9C9A92")
            else -> Color.parseColor("#88847D")
        }
        val accentColor = (if (isDark) accentOption.darkAccent else accentOption.lightAccent).toArgb()
        val accentSoftColor = when {
            isAmoled -> accentOption.amoledSoft
            isDark -> accentOption.darkSoft
            else -> accentOption.lightSoft
        }.toArgb()

        val tokens = ThemeTokens(
            key = key,
            style = style,
            isDark = isDark,
            isAmoled = isAmoled,
            cardBgColor = cardBgColor,
            cardBorderColor = cardBorderColor,
            textPrimaryColor = textPrimaryColor,
            textSecondaryColor = textSecondaryColor,
            badgeBgColor = if (isPop) popButterYellow else accentSoftColor,
            badgeFgColor = if (isPop) charcoalInk else accentColor,
            ctaBgColor = if (isPop) popButterYellow else accentColor,
            shadowColor = if (isAmoled) Color.parseColor("#2E2E36") else charcoalInk
        )
        cachedTokens = tokens
        return tokens
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show(
        isOneReelLimit: Boolean,
        appStyleName: String,
        themeModeName: String,
        accentOptionName: String,
        onBackToInstagram: () -> Unit,
        onLeaveInstagram: () -> Unit
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post {
                show(isOneReelLimit, appStyleName, themeModeName, accentOptionName, onBackToInstagram, onLeaveInstagram)
            }
            return
        }
        if (overlayView != null) return
        isDismissing = false

        val tokens = resolveTokens(appStyleName, themeModeName, accentOptionName)
        val isPop = tokens.style == AppStyle.POP
        val isCyber = tokens.style == AppStyle.CYBER
        val charcoalInk = Color.parseColor("#141311")
        val density = context.resources.displayMetrics.density
        val dp = { v: Float -> (v * density + 0.5f).toInt() }
        val dpF = { v: Float -> v * density }

        val startScale: Float
        val startTransY: Float
        val transformDuration: Long
        val enterInterpolator = when (tokens.style) {
            AppStyle.POP -> {
                startScale = 0.82f
                startTransY = dpF(20f)
                transformDuration = 270L
                popEnterInterpolator
            }
            AppStyle.CYBER -> {
                startScale = 0.91f
                startTransY = dpF(10f)
                transformDuration = 190L
                cyberEnterInterpolator
            }
            AppStyle.EDITORIAL -> {
                startScale = 0.88f
                startTransY = dpF(14f)
                transformDuration = 250L
                editorialEnterInterpolator
            }
        }

        val handleUserDismiss = {
            if (!isDismissing) {
                onBackToInstagram()
                dismiss(immediate = false)
            }
        }

        // Root container (transparent; scrim and card animate independently inside)
        val root = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    handleUserDismiss()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusable = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    handleUserDismiss()
                    true
                } else false
            }
        }

        // 1. Separate Dimmed Scrim view (smoothly darkens Reels over 180ms)
        val scrim = View(context).apply {
            setBackgroundColor(Color.argb(153, 0, 0, 0))
            alpha = 0f
            isClickable = true
            setOnClickListener { handleUserDismiss() }
        }
        root.addView(
            scrim,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // 2. Centered Modal Card view (animated independently on GPU layer)
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22f), dp(22f), dp(22f), dp(18f))
            isClickable = true
            isFocusable = true
            setOnClickListener { /* Consume taps inside card so scrim doesn't dismiss */ }
            alpha = 0f
            scaleX = startScale
            scaleY = startScale
            translationY = startTransY

            val cornerPx = if (isCyber) dpF(10f) else dpF(22f)
            val strokePx = if (isPop) dp(1.5f) else dp(1f)
            val cardShape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(tokens.cardBgColor)
                setStroke(strokePx, tokens.cardBorderColor)
            }
            background = if (isPop) {
                val shadowShape = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerPx
                    setColor(tokens.shadowColor)
                }
                LayerDrawable(arrayOf(shadowShape, cardShape)).apply {
                    setLayerInset(0, dp(4f), dp(4f), 0, 0)
                    setLayerInset(1, 0, 0, dp(4f), dp(4f))
                }
            } else {
                cardShape
            }
        }

        // Pill Badge ("REELS GUARD")
        val badge = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = if (isCyber) dpF(4f) else dpF(999f)
                setColor(tokens.badgeBgColor)
                if (isPop) setStroke(dp(1.5f), charcoalInk)
            }
        }
        val shieldIcon = ImageView(context).apply {
            val d = shieldDrawableBase?.constantState?.newDrawable(context.resources)?.mutate()
                ?: ContextCompat.getDrawable(context, R.drawable.ic_shield_guard)?.mutate()
            setImageDrawable(d)
            setColorFilter(tokens.badgeFgColor)
            layoutParams = LinearLayout.LayoutParams(dp(14f), dp(14f)).apply {
                marginEnd = dp(6f)
            }
        }
        val badgeText = TextView(context).apply {
            text = if (isCyber) "// REELS GUARD" else "REELS GUARD"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(tokens.badgeFgColor)
            letterSpacing = 0.08f
            typeface = when {
                isCyber -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                isPop && plusJakartaBoldTypeface != null -> plusJakartaBoldTypeface
                else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        }
        badge.addView(shieldIcon)
        badge.addView(badgeText)
        card.addView(badge)

        // Headline
        val headline = TextView(context).apply {
            text = if (isOneReelLimit) "1 Reel limit reached." else "Reels are blocked."
            gravity = Gravity.CENTER
            setTextColor(tokens.textPrimaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isCyber) 22f else if (isPop) 24f else 28f)
            if (isPop) letterSpacing = -0.025f
            typeface = when {
                isCyber -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isPop && bricolageTypeface != null -> bricolageTypeface
                isPop -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                editorialTypeface != null -> editorialTypeface
                else -> Typeface.SERIF
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12f)
            }
        }
        card.addView(headline)

        // Body copy
        val body = TextView(context).apply {
            text = "Stories, DMs, and your feed stay open."
            gravity = Gravity.CENTER
            setTextColor(tokens.textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setLineSpacing(dpF(2f), 1.0f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8f)
            }
        }
        card.addView(body)

        // Primary CTA ("Back to Instagram") with physical press-scale micro-interaction
        val primaryBtn = TextView(context).apply {
            text = "Back to Instagram"
            gravity = Gravity.CENTER
            setTextColor(charcoalInk)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = if (isPop && plusJakartaBoldTypeface != null) plusJakartaBoldTypeface else Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            minimumHeight = dp(48f)
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            isClickable = true
            isFocusable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = if (isCyber) dpF(6f) else dpF(14f)
                setColor(tokens.ctaBgColor)
                if (isPop) setStroke(dp(1.5f), charcoalInk)
            }
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80L).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(120L)
                            .setInterpolator(editorialEnterInterpolator).start()
                    }
                }
                false
            }
            setOnClickListener { handleUserDismiss() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18f)
            }
        }
        card.addView(primaryBtn)

        // Secondary Link ("Leave Instagram")
        val leaveBtn = TextView(context).apply {
            text = "Leave Instagram"
            gravity = Gravity.CENTER
            setTextColor(tokens.textSecondaryColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            minimumHeight = dp(44f)
            setPadding(dp(16f), dp(10f), dp(16f), dp(6f))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                dismiss(immediate = true)
                onLeaveInstagram()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4f)
            }
        }
        card.addView(leaveBtn)

        val maxCardWidth = minOf(dp(320f), context.resources.displayMetrics.widthPixels - dp(48f))
        root.addView(
            card,
            FrameLayout.LayoutParams(maxCardWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            windowAnimations = 0
        }

        val added = runCatching {
            windowManager.addView(root, params)
            true
        }.getOrDefault(false)
        if (!added) return

        overlayView = root
        scrimView = scrim
        cardView = card
        root.requestFocus()

        // Subtle tactile haptic tick on pop entrance
        triggerPopHaptic(card)

        // Independent GPU-layered animations:
        // Scrim smoothly darkens Reels over 180ms
        scrim.animate()
            .alpha(1f)
            .setDuration(180L)
            .setInterpolator(scrimEnterInterpolator)
            .withLayer()
            .start()

        // Card opacity snaps in faster (120ms) so it never looks ghosted mid-pop
        card.animate()
            .alpha(1f)
            .setDuration(120L)
            .setInterpolator(scrimEnterInterpolator)
            .withLayer()
            .start()

        // Card transform (scale + upward rise) tuned per AppStyle
        card.animate()
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(transformDuration)
            .setInterpolator(enterInterpolator)
            .withLayer()
            .start()
    }

    private fun triggerPopHaptic(card: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vibrated = runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vibrator != null && vibrator.hasVibrator()) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    true
                } else false
            }.getOrDefault(false)
            if (vibrated) return
        }
        runCatching {
            card.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun dismiss(immediate: Boolean = false) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { dismiss(immediate) }
            return
        }
        val root = overlayView ?: return
        val scrim = scrimView
        val card = cardView

        if (immediate) {
            overlayView = null
            scrimView = null
            cardView = null
            isDismissing = false
            scrim?.animate()?.cancel()
            card?.animate()?.cancel()
            root.animate().cancel()
            removeViewSafely(root)
            return
        }

        if (isDismissing) return
        isDismissing = true

        val dropPx = 10f * context.resources.displayMetrics.density
        scrim?.animate()?.cancel()
        card?.animate()?.cancel()

        card?.animate()
            ?.alpha(0f)
            ?.scaleX(0.93f)
            ?.scaleY(0.93f)
            ?.translationY(dropPx)
            ?.setDuration(140L)
            ?.setInterpolator(exitInterpolator)
            ?.withLayer()
            ?.start()

        if (scrim != null) {
            scrim.animate()
                .alpha(0f)
                .setDuration(160L)
                .setInterpolator(exitInterpolator)
                .withLayer()
                .withEndAction {
                    if (overlayView === root) {
                        overlayView = null
                        scrimView = null
                        cardView = null
                    }
                    isDismissing = false
                    removeViewSafely(root)
                }
                .start()
        } else {
            if (overlayView === root) {
                overlayView = null
                scrimView = null
                cardView = null
            }
            isDismissing = false
            removeViewSafely(root)
        }
    }

    private fun removeViewSafely(view: View) {
        runCatching {
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            } else {
                windowManager.removeViewImmediate(view)
            }
        }
    }

    /** Release lightweight cached references on service teardown. */
    fun releaseCaches() {
        dismiss(immediate = true)
        editorialTypeface = null
        bricolageTypeface = null
        plusJakartaBoldTypeface = null
        shieldDrawableBase = null
        cachedTokens = null
    }
}
