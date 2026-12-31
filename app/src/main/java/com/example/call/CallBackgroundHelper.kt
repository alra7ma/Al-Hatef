package com.example.call

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val CALL_BG_PRESETS: List<Pair<String, String>> = listOf(
    "WARM_DARK" to "سيموني ليلي",
    "OCEAN_DARK" to "بحري داكن",
    "EMERALD_DARK" to "زمردي داكن",
    "ROYAL_DARK" to "ذهبي ليلي",
    "PURPLE_DARK" to "بنفسجي ملكي",
    "SUNSET_DARK" to "غروب دافئ",
    "AMOLED" to "أسود نقي",
)

fun resolveCallBgColors(styleKey: String, fallback: String = "WARM_DARK"): List<Color> {
    val effective = styleKey.takeIf { it.isNotBlank() && it != "CUSTOM_IMAGE" } ?: fallback
    return when (effective) {
        "OCEAN_DARK" -> listOf(Color(0xFF0E293D), Color(0xFF0A1924), Color(0xFF060E15))
        "EMERALD_DARK" -> listOf(Color(0xFF0F2D24), Color(0xFF0A1B16), Color(0xFF050E0B))
        "ROYAL_DARK" -> listOf(Color(0xFF28200D), Color(0xFF171207), Color(0xFF0D0A04))
        "PURPLE_DARK" -> listOf(Color(0xFF2E1A47), Color(0xFF1C1030), Color(0xFF0F091A))
        "SUNSET_DARK" -> listOf(Color(0xFF3E1B22), Color(0xFF25121C), Color(0xFF120A10))
        "AMOLED" -> listOf(Color(0xFF090909), Color(0xFF000000), Color(0xFF000000))
        else -> listOf(Color(0xFF2B1712), Color(0xFF170D0A), Color(0xFF0E0806))
    }
}

fun resolveActiveCallBg(
    isIncoming: Boolean,
    settings: AppSettings,
    isActive: Boolean = false,
): Pair<String, String> {
    if (isActive && settings.inCallActiveBgStyle.isNotBlank()) {
        val style = settings.inCallActiveBgStyle
        val uri = if (style == "CUSTOM_IMAGE") settings.inCallActiveBgUri else ""
        return style to uri
    }
    return if (isIncoming) {
        val style = settings.inCallIncomingBgStyle.ifBlank { settings.inCallBgStyle }
        val uri = if (style == "CUSTOM_IMAGE") settings.inCallIncomingBgUri else ""
        style to uri
    } else {
        val style = settings.inCallOutgoingBgStyle.ifBlank { settings.inCallBgStyle }
        val uri = if (style == "CUSTOM_IMAGE") settings.inCallOutgoingBgUri else ""
        style to uri
    }
}

private object CallBgBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }

    fun decode(context: Context, uriStr: String): ImageBitmap? {
        cache.get(uriStr)?.let { return it }
        val uri = runCatching { uriStr.toUri() }.getOrNull() ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / (sample * 2) >= 1080) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap()
            }?.also { cache.put(uriStr, it) }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}

@Composable
fun CallBackgroundLayer(
    styleKey: String,
    imageUri: String,
    fallbackStyle: String,
    darkScrim: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val gradientColors = resolveCallBgColors(styleKey, fallbackStyle)
    val customBitmap = produceState<ImageBitmap?>(initialValue = null, styleKey, imageUri) {
        value = if (styleKey == "CUSTOM_IMAGE" && imageUri.isNotBlank()) {
            withContext(Dispatchers.IO) { CallBgBitmapCache.decode(context, imageUri) }
        } else null
    }.value

    Box(modifier = modifier.background(Brush.verticalGradient(gradientColors))) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (darkScrim) {
                                listOf(Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.56f), Color.Black.copy(alpha = 0.80f))
                            } else {
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.52f))
                            }
                        )
                    ),
            )
        }
    }
}
