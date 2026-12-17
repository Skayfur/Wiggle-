package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-JVM helpers for GIF frame index wrapping/clamping and GIF89a graphic-control delay parsing.
 */
object GifFrameMath {
    const val DEFAULT_FRAME_DELAY_MS = 100
    const val MIN_FRAME_DELAY_MS = 20
    const val MAX_DECODED_FRAMES = 96

    fun stepFrameIndex(current: Int, delta: Int, frameCount: Int): Int {
        if (frameCount <= 0) return 0
        val mod = (current + delta) % frameCount
        return if (mod < 0) mod + frameCount else mod
    }

    fun clampFrameIndex(index: Int, frameCount: Int): Int {
        if (frameCount <= 0) return 0
        return index.coerceIn(0, frameCount - 1)
    }

    /**
     * Extracts per-frame timestamps (ms) and delays (ms) directly from a GIF byte stream's
     * Graphic Control Extension blocks (`0x21 0xF9 0x04 ...`). Falls back cleanly if absent.
     */
    fun extractGifFrameDelaysMs(bytes: ByteArray): List<Int> {
        if (bytes.size < 14) return emptyList()
        val sig = String(bytes, 0, 6, Charsets.US_ASCII)
        if (sig != "GIF87a" && sig != "GIF89a") return emptyList()

        val packed = bytes[10].toInt() and 0xFF
        var pos = 13
        if ((packed and 0x80) != 0) {
            val gctSize = 3 * (1 shl ((packed and 0x07) + 1))
            pos += gctSize
        }

        val delays = ArrayList<Int>(32)
        var pendingDelayMs = DEFAULT_FRAME_DELAY_MS
        val n = bytes.size

        fun skipSubBlocks(start: Int): Int {
            var p = start
            while (p < n) {
                val len = bytes[p].toInt() and 0xFF
                p++
                if (len == 0) break
                p += len
            }
            return p.coerceAtMost(n)
        }

        while (pos < n) {
            when (bytes[pos].toInt() and 0xFF) {
                0x3B -> break // Trailer
                0x21 -> { // Extension introducer
                    if (pos + 1 >= n) break
                    val label = bytes[pos + 1].toInt() and 0xFF
                    pos += 2
                    if (label == 0xF9 && pos + 5 < n && (bytes[pos].toInt() and 0xFF) == 4) {
                        val lo = bytes[pos + 2].toInt() and 0xFF
                        val hi = bytes[pos + 3].toInt() and 0xFF
                        val cs = lo or (hi shl 8) // hundredths of a second
                        val ms = cs * 10
                        pendingDelayMs = if (ms <= 10) DEFAULT_FRAME_DELAY_MS else ms.coerceAtLeast(MIN_FRAME_DELAY_MS)
                        pos = skipSubBlocks(pos)
                    } else {
                        pos = skipSubBlocks(pos)
                    }
                }
                0x2C -> { // Image descriptor
                    if (pos + 10 >= n) break
                    val imgPacked = bytes[pos + 9].toInt() and 0xFF
                    pos += 10
                    if ((imgPacked and 0x80) != 0) {
                        val lctSize = 3 * (1 shl ((imgPacked and 0x07) + 1))
                        pos += lctSize
                    }
                    if (pos >= n) break
                    pos++ // LZW min code size
                    pos = skipSubBlocks(pos)
                    delays.add(pendingDelayMs)
                    pendingDelayMs = DEFAULT_FRAME_DELAY_MS
                    if (delays.size >= 360) break
                }
                else -> pos++
            }
        }
        return delays
    }
}

data class DecodedGifFrames(
    val bitmaps: List<Bitmap>,
    val imageBitmaps: List<ImageBitmap>,
    val delaysMs: List<Int>
) {
    val count: Int get() = imageBitmaps.size

    fun recycle() {
        bitmaps.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

@Suppress("DEPRECATION")
suspend fun decodeAnimatedGifFrames(
    filePath: String,
    maxDimensionPx: Int = 900,
    maxFrames: Int = GifFrameMath.MAX_DECODED_FRAMES
): DecodedGifFrames? = withContext(Dispatchers.IO) {
    val file = File(filePath)
    if (!file.exists() || file.length() < 14L) return@withContext null
    val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
    val movie = runCatching { Movie.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        ?: return@withContext null
    val srcW = movie.width()
    val srcH = movie.height()
    if (srcW <= 0 || srcH <= 0) return@withContext null

    val rawDelays = GifFrameMath.extractGifFrameDelaysMs(bytes)
    val movieDuration = movie.duration()

    // Determine timestamp samples
    val sampleTimes = ArrayList<Int>()
    val sampleDelays = ArrayList<Int>()
    if (rawDelays.size >= 2) {
        val totalRaw = rawDelays.size
        val stride = ((totalRaw + maxFrames - 1) / maxFrames).coerceAtLeast(1)
        var t = 0
        var i = 0
        while (i < totalRaw) {
            var accDelay = 0
            val end = min(totalRaw, i + stride)
            for (k in i until end) {
                accDelay += rawDelays[k]
            }
            sampleTimes.add(t + 1)
            sampleDelays.add(accDelay.coerceAtLeast(GifFrameMath.MIN_FRAME_DELAY_MS))
            t += accDelay
            i = end
        }
    } else if (movieDuration > 40) {
        val estCount = (movieDuration / GifFrameMath.DEFAULT_FRAME_DELAY_MS).coerceIn(2, maxFrames)
        val step = (movieDuration / estCount).coerceAtLeast(GifFrameMath.MIN_FRAME_DELAY_MS)
        for (i in 0 until estCount) {
            sampleTimes.add((i * step) + 1)
            sampleDelays.add(step)
        }
    } else {
        return@withContext null
    }

    if (sampleTimes.size < 2) return@withContext null

    // Keep decoded bitmap memory modest (~24MB cap even for long GIFs)
    val frameCapScale = when {
        sampleTimes.size > 64 -> 540
        sampleTimes.size > 32 -> 700
        else -> maxDimensionPx
    }
    val maxSide = maxOf(srcW, srcH)
    val scale = if (maxSide > frameCapScale) frameCapScale.toFloat() / maxSide.toFloat() else 1f
    val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
    val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val bitmaps = ArrayList<Bitmap>(sampleTimes.size)
    val imageBitmaps = ArrayList<ImageBitmap>(sampleTimes.size)
    try {
        val safeDuration = movieDuration.takeIf { it > 0 } ?: sampleDelays.sum().coerceAtLeast(1)
        for (ts in sampleTimes) {
            val bmp = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            movie.setTime(ts.coerceIn(0, (safeDuration - 1).coerceAtLeast(0)))
            movie.draw(canvas, 0f, 0f, paint)
            bitmaps.add(bmp)
            imageBitmaps.add(bmp.asImageBitmap())
        }
    } catch (_: OutOfMemoryError) {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        return@withContext null
    } catch (_: Throwable) {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        return@withContext null
    }

    if (imageBitmaps.size < 2) {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        return@withContext null
    }
    DecodedGifFrames(bitmaps = bitmaps, imageBitmaps = imageBitmaps, delaysMs = sampleDelays)
}

@Composable
fun GifScrubberControlBar(
    frameCount: Int,
    currentFrameIndex: Int,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    onSeekFrame: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    if (frameCount < 2) return
    val safeIndex = GifFrameMath.clampFrameIndex(currentFrameIndex, frameCount)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.74f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onStepPrev,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("gif_prev_frame_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = strings.gifPrevFrameDesc,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("gif_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) strings.cardsPauseDesc else strings.cardsPlayDesc,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onStepNext,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("gif_next_frame_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = strings.gifNextFrameDesc,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Slider(
                    value = safeIndex.toFloat(),
                    onValueChange = { raw ->
                        onSeekFrame(raw.roundToInt().coerceIn(0, frameCount - 1))
                    },
                    valueRange = 0f..(frameCount - 1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gif_frame_slider")
                )
                Text(
                    text = "${safeIndex + 1}/$frameCount",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}
