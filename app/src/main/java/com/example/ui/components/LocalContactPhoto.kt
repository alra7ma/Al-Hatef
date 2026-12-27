package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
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

    fun decodeSampled(context: Context, uriString: String, targetPx: Int): ImageBitmap? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val reqSize = targetPx.coerceIn(64, 512)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
        }
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxDim > reqSize) {
            while (maxDim / (sample * 2) >= reqSize) {
                sample *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        }.getOrNull()
    }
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
    val cached = ContactPhotoCache.cache.get(photoUri)
    val bitmapState = produceState<ImageBitmap?>(initialValue = cached, photoUri, targetPx) {
        value = cached
        if (value == null) {
            val loaded = withContext(Dispatchers.IO) {
                ContactPhotoCache.decodeSampled(context, photoUri, targetPx)
            }
            if (loaded != null) {
                ContactPhotoCache.cache.put(photoUri, loaded)
                value = loaded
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
