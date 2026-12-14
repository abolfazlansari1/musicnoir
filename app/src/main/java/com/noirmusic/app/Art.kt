package com.noirmusic.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Artwork loading: system thumbnail (API 29+), embedded picture, then the legacy album-art provider. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
object ArtCache {
    private val decoder = Dispatchers.IO.limitedParallelism(3)
    private val cache = object : LruCache<String, Bitmap>(56 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val misses: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val colors = ConcurrentHashMap<Long, Int>()
    private val fileColors = ConcurrentHashMap<String, Int>()

    /** Bumped whenever a cover is changed or the cache is cleared, so composables reload their artwork. */
    var version by mutableStateOf(0); private set

    fun key(id: Long, px: Int) = "$id:$px"
    fun peek(key: String): Bitmap? = cache.get(key)
    /** Lets previously missing artwork be retried after the library is rescanned. */
    fun forgetMisses() { misses.clear() }

    /** A cover chosen by the user always replaces the embedded artwork of that song. */
    fun overrideFile(ctx: Context, id: Long): File = File(File(ctx.filesDir, CoverStore.TRACK_DIR), "$id.jpg")

    private fun decodeOverride(ctx: Context, id: Long, px: Int): Bitmap? {
        val f = overrideFile(ctx, id)
        if (!f.exists() || f.length() == 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            if (bounds.outWidth <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    suspend fun load(ctx: Context, id: Long, uri: Uri, artUri: Uri?, px: Int): Bitmap? = withContext(decoder) {
        val k = key(id, px)
        cache.get(k)?.let { return@withContext it }
        decodeOverride(ctx, id, px)?.let { cache.put(k, it); return@withContext it }
        if (k in misses) return@withContext null
        val bmp = decodeSync(ctx, uri, artUri, px)
        if (bmp != null) cache.put(k, bmp) else misses.add(k)
        bmp
    }

    /** Drops every cached size and colour of a song after its cover changed. */
    fun invalidate(ctx: Context, id: Long) {
        runCatching {
            cache.snapshot().keys.filter { it.startsWith("$id:") }.forEach { cache.remove(it) }
            misses.removeAll { it.startsWith("$id:") }
            colors.remove(id)
            File(ctx.cacheDir, "art/$id.jpg").delete()
        }
        version++
    }

    /** Empties the in-memory artwork cache and the temporary JPEG folder. */
    fun clearAll() {
        runCatching { cache.evictAll(); misses.clear(); colors.clear(); fileColors.clear() }
        version++
    }

    fun decodeSync(ctx: Context, uri: Uri, artUri: Uri?, px: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try { return ctx.contentResolver.loadThumbnail(uri, Size(px, px), null) } catch (_: Exception) {}
        }
        try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                val data = r.embeddedPicture
                if (data != null) decodeBytes(data, px)?.let { return it }
            } finally { runCatching { r.release() } }
        } catch (_: Exception) {}
        if (artUri != null) {
            try {
                ctx.contentResolver.openInputStream(artUri)?.use { s -> BitmapFactory.decodeStream(s)?.let { return it } }
            } catch (_: Exception) {}
        }
        return null
    }

    private fun decodeBytes(data: ByteArray, px: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
        return BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    suspend fun jpeg(ctx: Context, id: Long, uri: Uri, artUri: Uri?): ByteArray? {
        val b = load(ctx, id, uri, artUri, 320) ?: return null
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray()
    }

    /** A darkened accent color taken from the artwork, used to tint the player. */
    suspend fun accentFor(ctx: Context, t: MusicTrack): Color? = withContext(Dispatchers.IO) {
        colors[t.id]?.let { return@withContext Color(it) }
        val b = load(ctx, t.id, t.uri, t.artworkUri, 128) ?: return@withContext null
        val out = accentFrom(b) ?: return@withContext null
        colors[t.id] = out
        Color(out)
    }

    /** Accent colour for a cover photo saved on disk (playlist covers). */
    suspend fun accentForFile(path: String): Color? = withContext(Dispatchers.IO) {
        fileColors[path]?.let { return@withContext Color(it) }
        val b = runCatching { BitmapFactory.decodeFile(path) }.getOrNull() ?: return@withContext null
        val out = accentFrom(b) ?: return@withContext null
        fileColors[path] = out
        Color(out)
    }

    private fun accentFrom(b: Bitmap): Int? {
        val p = Palette.from(b).maximumColorCount(16).generate()
        val rgb = listOf(p.getDarkVibrantColor(0), p.getVibrantColor(0), p.getDominantColor(0)).firstOrNull { it != 0 } ?: return null
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(rgb, hsv)
        hsv[1] = hsv[1].coerceAtMost(.75f)
        hsv[2] = hsv[2].coerceIn(.28f, .6f)
        return android.graphics.Color.HSVToColor(hsv)
    }
}

@Composable
fun Artwork(track: MusicTrack?, modifier: Modifier = Modifier, px: Int = 256, corner: Dp = 14.dp) {
    val ctx = LocalContext.current
    val rev = ArtCache.version
    val baseKey = track?.let { ArtCache.key(it.id, px) }
    val key = baseKey?.let { "$it@$rev" }
    var bmp by remember(key) { mutableStateOf(baseKey?.let { ArtCache.peek(it) }) }
    LaunchedEffect(key) {
        if (track != null && bmp == null) bmp = ArtCache.load(ctx, track.id, track.uri, track.artworkUri, px)
    }
    val seed = ((track?.albumId ?: 0L) * 47 + (track?.album?.hashCode() ?: 0)).toInt()
    val brush = remember(seed) {
        val hue = ((seed % 360) + 360) % 360
        Brush.linearGradient(listOf(Color.hsv(hue.toFloat(), .45f, .42f), Color.hsv(((hue + 40) % 360).toFloat(), .5f, .16f)))
    }
    val shape = remember(corner) { RoundedCornerShape(corner) }
    val image = remember(bmp) { bmp?.asImageBitmap() }
    Box(modifier.clip(shape).background(brush), contentAlignment = Alignment.Center) {
        if (px >= 400) {
            Crossfade(image, label = "art") { b ->
                if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = .55f), modifier = Modifier.fillMaxSize(.42f))
            }
        } else if (image != null) {
            Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = .55f), modifier = Modifier.fillMaxSize(.42f))
        }
        // subtle rim light so covers sit on dark surfaces instead of floating flat
        Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = .09f), shape))
    }
}
