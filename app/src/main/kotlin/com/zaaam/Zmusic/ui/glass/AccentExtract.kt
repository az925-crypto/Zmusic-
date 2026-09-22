package com.zaaam.Zmusic.ui.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ekstraksi accent DINAMIS dari album art (Coil 2 + Palette).
 * - allowHardware(false) WAJIB → Palette butuh software bitmap.
 * - Palette.generate() jalan di Dispatchers.Default (CPU-intensive).
 * - vibrantSwatch ?: dominantSwatch, fallback [GlassAccentFallback] (#FF375F).
 */
suspend fun extractAccentColor(bitmap: Bitmap?): Color = withContext(Dispatchers.Default) {
    if (bitmap == null) return@withContext GlassAccentFallback
    runCatching {
        val palette = Palette.from(bitmap).generate()
        val swatch = palette.vibrantSwatch ?: palette.dominantSwatch
        swatch?.let { Color(it.rgb) } ?: GlassAccentFallback
    }.getOrElse { e ->
        Log.w("GlassAccent", "ekstraksi palette gagal", e)
        GlassAccentFallback
    }
}

/** Varian URL: fetch bitmap via Coil 2 singleton lalu ekstrak. */
suspend fun extractAccentColor(context: Context, artworkUrl: String?): Color {
    if (artworkUrl.isNullOrEmpty()) return GlassAccentFallback
    val bmp = runCatching {
        val request = ImageRequest.Builder(context)
            .data(artworkUrl)
            .allowHardware(false)
            .size(256)
            .build()
        ((context.imageLoader.execute(request) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
    }.getOrElse { e ->
        Log.w("GlassAccent", "fetch artwork gagal", e)
        null
    }
    return extractAccentColor(bmp)
}

/** Versi Composable: ekstraksi ulang hanya saat URL berubah. */
@Composable
fun rememberExtractedAccent(artworkUrl: String?): Color {
    val context = LocalContext.current
    val accent by produceState(initialValue = GlassAccentFallback, key1 = artworkUrl) {
        value = extractAccentColor(context, artworkUrl)
    }
    return accent
}
