package com.example.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

data class AdaptiveCardPalette(
    val primary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val isLight: Boolean
)

private val adaptivePaletteCache = ConcurrentHashMap<String, AdaptiveCardPalette>()

fun getCachedAdaptiveCardPalette(filePath: String?): AdaptiveCardPalette? {
    if (filePath.isNullOrBlank()) return null
    val file = File(filePath)
    if (!file.exists()) return null
    return adaptivePaletteCache["$filePath|${file.lastModified()}"]
}

suspend fun extractAdaptiveCardPalette(filePath: String?): AdaptiveCardPalette? = withContext(Dispatchers.IO) {
    if (filePath.isNullOrBlank()) return@withContext null
    val file = File(filePath)
    if (!file.exists()) return@withContext null

    val cacheKey = "$filePath|${file.lastModified()}"
    adaptivePaletteCache[cacheKey]?.let { return@withContext it }

    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val maxDim = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        val sample = (maxDim / 48).coerceAtLeast(1)
        val loadOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, loadOpts) ?: return@withContext null

        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()

        val bucketCounts = IntArray(36)
        val bucketSatSum = FloatArray(36)
        val bucketRedSum = LongArray(36)
        val bucketGreenSum = LongArray(36)
        val bucketBlueSum = LongArray(36)

        var totalR = 0L
        var totalG = 0L
        var totalB = 0L
        var totalCount = 0L

        for (y in 0 until h step 2) {
            val rowOffset = y * w
            for (x in 0 until w step 2) {
                val px = pixels[rowOffset + x]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                totalR += r
                totalG += g
                totalB += b
                totalCount++

                val rf = r / 255f
                val gf = g / 255f
                val bf = b / 255f
                val cMax = max(rf, max(gf, bf))
                val cMin = min(rf, min(gf, bf))
                val delta = cMax - cMin
                val sat = if (cMax <= 0.0001f) 0f else delta / cMax
                val hue = when {
                    delta <= 0.0001f -> 0f
                    cMax == rf -> 60f * (((gf - bf) / delta).let { if (it < 0f) it + 6f else it } % 6f)
                    cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
                    else -> 60f * (((rf - gf) / delta) + 4f)
                }.let { if (it < 0f) it + 360f else it }

                val bIdx = ((hue / 10f).toInt()).coerceIn(0, 35)
                bucketCounts[bIdx]++
                bucketSatSum[bIdx] += sat
                bucketRedSum[bIdx] += r.toLong()
                bucketGreenSum[bIdx] += g.toLong()
                bucketBlueSum[bIdx] += b.toLong()
            }
        }

        if (totalCount == 0L) return@withContext null

        val avgColor = Color(
            red = (totalR / totalCount).toInt() / 255f,
            green = (totalG / totalCount).toInt() / 255f,
            blue = (totalB / totalCount).toInt() / 255f
        )

        var bestBucket = 0
        var bestScore = -1f
        for (i in 0 until 36) {
            val cnt = bucketCounts[i]
            if (cnt == 0) continue
            val avgSat = bucketSatSum[i] / cnt
            val score = cnt.toFloat() * (0.4f + avgSat * 1.8f)
            if (score > bestScore) {
                bestScore = score
                bestBucket = i
            }
        }

        val accentRaw = if (bucketCounts[bestBucket] > 0) {
            val c = bucketCounts[bestBucket]
            Color(
                red = (bucketRedSum[bestBucket] / c).toInt() / 255f,
                green = (bucketGreenSum[bestBucket] / c).toInt() / 255f,
                blue = (bucketBlueSum[bestBucket] / c).toInt() / 255f
            )
        } else {
            avgColor
        }

        val accentHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(accentRaw.toArgb(), accentHsv)
        accentHsv[1] = accentHsv[1].coerceIn(0.28f, 0.78f)
        accentHsv[2] = accentHsv[2].coerceIn(0.74f, 0.94f)
        val primary = Color(android.graphics.Color.HSVToColor(accentHsv))

        val secHsv = floatArrayOf(accentHsv[0], (accentHsv[1] * 0.55f).coerceIn(0.12f, 0.5f), 0.78f)
        val secondary = Color(android.graphics.Color.HSVToColor(secHsv))

        val darkBase = Color(0xFF0E0F12)
        val background = lerp(darkBase, avgColor, 0.14f)
        val surface = lerp(Color(0xFF15161B), avgColor, 0.18f)
        val card = lerp(Color(0xFF1D1E25), avgColor, 0.22f)
        val cardElevated = lerp(Color(0xFF262831), avgColor, 0.25f)
        val border = lerp(Color(0xFF343642), primary, 0.24f)
        val primaryContainer = lerp(Color(0xFF24262F), primary, 0.28f)

        val palette = AdaptiveCardPalette(
            primary = primary,
            primaryContainer = primaryContainer,
            secondary = secondary,
            background = background,
            surface = surface,
            card = card,
            cardElevated = cardElevated,
            border = border,
            isLight = false
        )
        if (adaptivePaletteCache.size > 64) {
            adaptivePaletteCache.clear()
        }
        adaptivePaletteCache[cacheKey] = palette
        palette
    } catch (_: Exception) {
        null
    }
}
