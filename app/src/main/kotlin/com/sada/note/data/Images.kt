package com.sada.note.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Base64
import kotlin.math.max
import kotlin.math.roundToInt

/** Account photos are stored as small JPEG data URLs (same as the web app), so backups carry them. */
object Images {
    private const val MAX_WIDTH = 520
    private const val QUALITY = 72

    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    /** Reads a picked photo, scales it to at most 520 px wide and returns a JPEG data URL. */
    suspend fun shrink(context: Context, uri: Uri): String? = withContext(Dispatchers.Default) {
        runCatching {
            val bitmap = decode(context, uri) ?: return@runCatching null
            val w = minOf(MAX_WIDTH, bitmap.width)
            val h = (bitmap.height * w / bitmap.width.toFloat()).roundToInt().coerceAtLeast(1)
            val scaled = if (w == bitmap.width) bitmap else Bitmap.createScaledBitmap(bitmap, w, h, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
            "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(out.toByteArray())
        }.getOrNull()
    }

    private fun decode(context: Context, uri: Uri): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder applies EXIF rotation and lets us decode straight to a small size.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val sw = info.size.width
                val sh = info.size.height
                if (sw > MAX_WIDTH * 2) {
                    val f = MAX_WIDTH * 2f / sw
                    decoder.setTargetSize((sw * f).roundToInt(), (sh * f).roundToInt().coerceAtLeast(1))
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_WIDTH) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = max(1, sample) }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }

    private fun fromDataUrl(dataUrl: String): ImageBitmap? = runCatching {
        val bytes = Base64.getMimeDecoder().decode(dataUrl.substringAfter(','))
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()

    private fun key(dataUrl: String) = "${dataUrl.length}:${dataUrl.hashCode()}"

    fun cached(dataUrl: String): ImageBitmap? = if (dataUrl.isEmpty()) null else cache.get(key(dataUrl))

    /** Decodes a data URL off the main thread, with an in-memory cache for scrolling lists. */
    @Composable
    fun rememberImage(dataUrl: String): State<ImageBitmap?> =
        produceState(initialValue = cached(dataUrl), dataUrl) {
            if (dataUrl.isEmpty()) {
                value = null
                return@produceState
            }
            val k = key(dataUrl)
            value = cache.get(k) ?: withContext(Dispatchers.Default) { fromDataUrl(dataUrl) }?.also { cache.put(k, it) }
        }
}
