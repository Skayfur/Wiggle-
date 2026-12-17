package com.example.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.example.data.SavedAdaptivePaletteData
import com.example.data.TabCustomThemeData
import com.example.model.toComposeColorOrNull
import com.example.model.toHexRgb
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

fun AdaptiveCardPalette.toSavedData(): SavedAdaptivePaletteData = SavedAdaptivePaletteData(
    primaryHex = primary.toHexRgb(),
    primaryContainerHex = primaryContainer.toHexRgb(),
    secondaryHex = secondary.toHexRgb(),
    backgroundHex = background.toHexRgb(),
    surfaceHex = surface.toHexRgb(),
    cardHex = card.toHexRgb(),
    cardElevatedHex = cardElevated.toHexRgb(),
    borderHex = border.toHexRgb(),
    isLight = isLight
)

fun SavedAdaptivePaletteData.toTabCustomThemeData(
    primaryFontKey: String = "",
    secondaryFontKey: String = ""
): TabCustomThemeData = TabCustomThemeData(
    enabled = true,
    isLight = isLight,
    primaryHex = primaryHex,
    secondaryHex = secondaryHex,
    backgroundHex = backgroundHex,
    surfaceHex = surfaceHex,
    cardHex = cardHex,
    textHex = if (isLight) "#14151B" else "#F3F4F7",
    borderHex = borderHex,
    primaryFontKey = primaryFontKey,
    secondaryFontKey = secondaryFontKey
)

fun AdaptiveCardPalette.toTabCustomThemeData(
    primaryFontKey: String = "",
    secondaryFontKey: String = ""
): TabCustomThemeData = toSavedData().toTabCustomThemeData(
    primaryFontKey = primaryFontKey,
    secondaryFontKey = secondaryFontKey
)

fun SavedAdaptivePaletteData.toAdaptiveCardPalette(): AdaptiveCardPalette = AdaptiveCardPalette(
    primary = primaryHex.toComposeColorOrNull() ?: Color(0xFFD99B38),
    primaryContainer = primaryContainerHex.toComposeColorOrNull() ?: Color(0xFF24262F),
    secondary = secondaryHex.toComposeColorOrNull() ?: Color(0xFFB4B6C0),
    background = backgroundHex.toComposeColorOrNull() ?: Color(0xFF0E0F12),
    surface = surfaceHex.toComposeColorOrNull() ?: Color(0xFF15161B),
    card = cardHex.toComposeColorOrNull() ?: Color(0xFF1D1E25),
    cardElevated = cardElevatedHex.toComposeColorOrNull() ?: Color(0xFF262831),
    border = borderHex.toComposeColorOrNull() ?: Color(0xFF343642),
    isLight = isLight
)

fun getCachedAdaptiveCardPalette(filePath: String?, lightMode: Boolean = false): AdaptiveCardPalette? {
    if (filePath.isNullOrBlank()) return null
    val file = File(filePath)
    if (!file.exists()) return null
    return adaptivePaletteCache["$filePath|${file.lastModified()}|$lightMode"]
}

suspend fun extractAdaptiveCardPalette(filePath: String?, lightMode: Boolean = false): AdaptiveCardPalette? = withContext(Dispatchers.IO) {
    if (filePath.isNullOrBlank()) return@withContext null
    val file = File(filePath)
    if (!file.exists()) return@withContext null

    val cacheKey = "$filePath|${file.lastModified()}|$lightMode"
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

        val palette = if (lightMode) {
            accentHsv[1] = accentHsv[1].coerceIn(0.38f, 0.85f)
            accentHsv[2] = accentHsv[2].coerceIn(0.38f, 0.62f)
            val primary = Color(android.graphics.Color.HSVToColor(accentHsv))
            val secHsv = floatArrayOf(accentHsv[0], (accentHsv[1] * 0.55f).coerceIn(0.16f, 0.55f), 0.48f)
            val secondary = Color(android.graphics.Color.HSVToColor(secHsv))
            val lightTint = lerp(Color(0xFFF6F7FA), accentRaw, 0.10f)
            val background = lerp(lightTint, avgColor, 0.08f)
            val surface = lerp(Color(0xFFFFFFFF), accentRaw, 0.06f)
            val card = lerp(Color(0xFFF0F1F6), accentRaw, 0.11f)
            val cardElevated = lerp(Color(0xFFE7E9F1), accentRaw, 0.14f)
            val border = lerp(Color(0xFFD0D3DF), primary, 0.28f)
            val primaryContainer = lerp(Color(0xFFE9ECF6), primary, 0.22f)
            AdaptiveCardPalette(
                primary = primary,
                primaryContainer = primaryContainer,
                secondary = secondary,
                background = background,
                surface = surface,
                card = card,
                cardElevated = cardElevated,
                border = border,
                isLight = true
            )
        } else {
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

            AdaptiveCardPalette(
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
        }
        if (adaptivePaletteCache.size > 96) {
            adaptivePaletteCache.clear()
        }
        adaptivePaletteCache[cacheKey] = palette
        palette
    } catch (_: Exception) {
        null
    }
}

private val rouletteColorsCache = ConcurrentHashMap<String, List<String>>()

suspend fun extractTopCardRouletteColors(filePath: String?, count: Int = 12): List<String> = withContext(Dispatchers.IO) {
    if (filePath.isNullOrBlank()) return@withContext emptyList()
    val file = File(filePath)
    if (!file.exists()) return@withContext emptyList()

    val cacheKey = "$filePath|${file.lastModified()}|$count"
    rouletteColorsCache[cacheKey]?.let { return@withContext it }

    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val maxDim = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        val sample = (maxDim / 64).coerceAtLeast(1)
        val loadOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, loadOpts) ?: return@withContext emptyList()
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()

        val bucketCounts = IntArray(24)
        val bucketSatSum = FloatArray(24)
        val bucketR = LongArray(24)
        val bucketG = LongArray(24)
        val bucketB = LongArray(24)
        val hsv = FloatArray(3)

        for (y in 0 until h step 2) {
            val row = y * w
            for (x in 0 until w step 2) {
                val px = pixels[row + x]
                android.graphics.Color.colorToHSV(px, hsv)
                val bIdx = ((hsv[0] / 15f).toInt()).coerceIn(0, 23)
                bucketCounts[bIdx]++
                bucketSatSum[bIdx] += hsv[1]
                bucketR[bIdx] += android.graphics.Color.red(px).toLong()
                bucketG[bIdx] += android.graphics.Color.green(px).toLong()
                bucketB[bIdx] += android.graphics.Color.blue(px).toLong()
            }
        }

        val rankedBuckets = (0 until 24)
            .filter { bucketCounts[it] > 0 }
            .sortedByDescending { i ->
                val cnt = bucketCounts[i]
                val avgSat = bucketSatSum[i] / cnt
                cnt.toFloat() * (0.45f + avgSat * 1.9f)
            }
            .take(count.coerceIn(4, 16))

        val colors = rankedBuckets.map { i ->
            val cnt = bucketCounts[i]
            val c = Color(
                red = (bucketR[i] / cnt).toInt() / 255f,
                green = (bucketG[i] / cnt).toInt() / 255f,
                blue = (bucketB[i] / cnt).toInt() / 255f
            )
            c.toHexRgb()
        }
        if (colors.isNotEmpty()) {
            if (rouletteColorsCache.size > 64) rouletteColorsCache.clear()
            rouletteColorsCache[cacheKey] = colors
        }
        colors
    } catch (_: Exception) {
        emptyList()
    }
}
