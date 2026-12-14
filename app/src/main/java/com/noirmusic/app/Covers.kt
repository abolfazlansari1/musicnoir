package com.noirmusic.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Stores user-chosen images (playlist covers, song covers) as square JPEGs inside the app's private folder. */
object CoverStore {
    const val PLAYLIST_DIR = "playlist_covers"
    const val TRACK_DIR = "track_covers"

    fun file(ctx: Context, folder: String, name: String): File = File(File(ctx.filesDir, folder).apply { mkdirs() }, name)

    /** Decodes the picked image (down-sampled first so large photos never run out of memory), centre-crops it to a square and saves it as JPEG. */
    fun saveSquare(ctx: Context, uri: Uri, folder: String, name: String, size: Int = 640): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= size * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val src = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return false
        val side = minOf(src.width, src.height).coerceAtLeast(1)
        val crop = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(crop, size, size, true)
        FileOutputStream(file(ctx, folder, name)).use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        true
    }.getOrDefault(false)

    /** Decodes a saved cover, down-sampled to roughly [px] pixels for the requested slot. */
    fun decode(ctx: Context, folder: String, name: String, px: Int): Bitmap? = runCatching {
        val f = file(ctx, folder, name)
        if (!f.exists() || f.length() == 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
        BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    fun delete(ctx: Context, folder: String, name: String) { runCatching { file(ctx, folder, name).delete() } }
}

/** Shows a cover photo saved on disk with a soft cross-fade and rim light. */
@Composable
fun CoverImage(path: String, modifier: Modifier = Modifier, corner: Dp = 16.dp, px: Int = 320) {
    var bmp by remember(path, px) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path, px) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(path)
                if (!f.exists()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()
        }
    }
    val shape = remember(corner) { RoundedCornerShape(corner) }
    val image = remember(bmp) { bmp?.asImageBitmap() }
    Box(modifier.clip(shape).background(N.panel2), contentAlignment = Alignment.Center) {
        Crossfade(image, label = "cover") { b ->
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.QueueMusic, null, tint = Color.White.copy(alpha = .42f), modifier = Modifier.fillMaxSize(.4f))
        }
        Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = .09f), shape))
    }
}

/** Playlist cover: the user's photo if set, otherwise the artwork of the first song, otherwise an accent tile. */
@Composable
fun PlaylistCover(name: String, first: MusicTrack?, modifier: Modifier = Modifier, px: Int = 160, corner: Dp = 16.dp) {
    val vm = LocalVm.current
    val path = vm.playlistCoverPath(name)
    when {
        path != null -> CoverImage(path, modifier, corner, px = px)
        first != null -> Artwork(first, modifier, px = px, corner = corner)
        else -> {
            val shape = remember(corner) { RoundedCornerShape(corner) }
            Box(
                modifier.clip(shape)
                    .background(Brush.linearGradient(listOf(N.accent.copy(alpha = .34f), N.accent.copy(alpha = .10f))))
                    .border(1.dp, N.accent.copy(alpha = .22f), shape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.QueueMusic, null, tint = N.accent, modifier = Modifier.fillMaxSize(.42f)) }
        }
    }
}
