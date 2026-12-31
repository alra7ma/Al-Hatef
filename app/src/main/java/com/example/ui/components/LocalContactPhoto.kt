package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.core.net.toUri
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object ContactPhotoCache {
    private const val MAX_BYTES = 4 * 1024 * 1024
    val cache = object : LruCache<String, ImageBitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }
    val failedKeys = LruCache<String, Boolean>(128)

    fun bucketFor(targetPx: Int): Int = when {
        targetPx <= 128 -> 128
        targetPx <= 256 -> 256
        else -> 512
    }

    fun decodeSampled(context: Context, uriString: String, bucketPx: Int): ImageBitmap? {
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxDim > bucketPx) {
            while (maxDim / (sample * 2) >= bucketPx) {
                sample *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}

fun clearContactPhotoCache() {
    ContactPhotoCache.cache.evictAll()
    ContactPhotoCache.failedKeys.evictAll()
}

@Composable
fun LocalContactPhoto(
    photoUri: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { size.roundToPx() }
    val bucketPx = ContactPhotoCache.bucketFor(targetPx)
    val cacheKey = "$photoUri#$bucketPx"
    val cached = ContactPhotoCache.cache.get(cacheKey)
    val knownFailed = ContactPhotoCache.failedKeys.get(cacheKey) == true
    val bitmapState = produceState<ImageBitmap?>(initialValue = cached, cacheKey) {
        value = cached
        if (value == null && !knownFailed) {
            val loaded = withContext(Dispatchers.IO) {
                ContactPhotoCache.decodeSampled(context, photoUri, bucketPx)
            }
            if (loaded != null) {
                ContactPhotoCache.cache.put(cacheKey, loaded)
                value = loaded
            } else {
                ContactPhotoCache.failedKeys.put(cacheKey, true)
            }
        }
    }
    val bmp = bitmapState.value
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        fallback()
    }
}
