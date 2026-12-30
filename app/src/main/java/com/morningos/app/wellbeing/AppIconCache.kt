package com.morningos.app.wellbeing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.morningos.app.data.prefs.AppIconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LoadedAppIcon(
    val bitmap: ImageBitmap,
    val isFromIconPack: Boolean = false
)

/**
 * In-memory LRU cache for real Android launcher icons, loaded off the main thread.
 */
object AppIconCache {
    private const val MAX_ICON_PX = 96
    private val cache = LruCache<String, LoadedAppIcon>(160)
    private val missingKeys = mutableSetOf<String>()

    private fun cacheKey(packageName: String, style: AppIconStyle): String = "${style.name}:$packageName"

    fun getCached(packageName: String, style: AppIconStyle): LoadedAppIcon? = synchronized(this) {
        cache.get(cacheKey(packageName, style))
    }

    fun clear() = synchronized(this) {
        cache.evictAll()
        missingKeys.clear()
    }

    suspend fun loadIcon(
        context: Context,
        packageName: String,
        style: AppIconStyle = AppIconStyle.SYSTEM
    ): LoadedAppIcon? {
        val key = cacheKey(packageName, style)
        synchronized(this) {
            cache.get(key)?.let { return it }
            if (key in missingKeys) return null
        }
        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                LoadedAppIcon(drawableToBitmap(drawable, MAX_ICON_PX).asImageBitmap(), isFromIconPack = false)
            }.getOrNull()
            synchronized(this@AppIconCache) {
                if (loaded != null) cache.put(key, loaded)
                else missingKeys.add(key)
            }
            loaded
        }
    }

    fun canonicalAppLabel(raw: String): String = when {
        raw.equals("youtube", ignoreCase = true) -> "YouTube"
        raw.equals("whatsapp", ignoreCase = true) -> "WhatsApp"
        raw.equals("linkedin", ignoreCase = true) -> "LinkedIn"
        raw.equals("tiktok", ignoreCase = true) -> "TikTok"
        else -> raw
    }

    fun drawableToBitmap(drawable: Drawable, maxPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width > maxPx || src.height > maxPx) {
                Bitmap.createScaledBitmap(src, maxPx, maxPx, true)
            } else src
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}

@androidx.compose.runtime.Composable
fun rememberAppIcon(
    packageName: String,
    style: AppIconStyle = AppIconStyle.SYSTEM
): LoadedAppIcon? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val state = androidx.compose.runtime.remember(packageName, style) {
        androidx.compose.runtime.mutableStateOf(AppIconCache.getCached(packageName, style))
    }
    androidx.compose.runtime.LaunchedEffect(packageName, style) {
        if (state.value == null) {
            state.value = AppIconCache.loadIcon(context, packageName, style)
        }
    }
    return state.value
}
