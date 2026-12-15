package com.example.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.StudioStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

enum class ColorHarmonyMode(val labelEs: String, val labelEn: String) {
    ANALOGOUS("Análoga", "Analogous"),
    COMPLEMENTARY("Complementaria", "Complementary"),
    TRIADIC("Triádica", "Triadic"),
    SPLIT_COMP("Dividida", "Split"),
    TETRADIC("Tétrada", "Tetradic"),
    MONOCHROMATIC("Monocroma", "Mono");

    companion object {
        fun fromKey(raw: String): ColorHarmonyMode =
            entries.firstOrNull { it.name == raw } ?: ANALOGOUS
    }
}

@Immutable
data class StudioPresetPalette(
    val id: String,
    val labelSelector: (StudioStrings) -> String,
    val hexColors: List<String>
)

object BuiltInStudioPalettes {
    val all: List<StudioPresetPalette> = listOf(
        StudioPresetPalette(
            id = "preset_portrait",
            labelSelector = { it.presetPortrait },
            hexColors = listOf(
                "#FFF3EB", "#FFE4D4", "#FFD1BA", "#F7BCA0", "#E89E7E", "#D47F60",
                "#F8D9D6", "#F0B6B2", "#E38B87", "#CE6664", "#AD4548", "#832B31",
                "#F4D7B5", "#E4BA8B", "#CFA06A", "#B27F4C", "#8C5D35", "#613C20",
                "#D8B49A", "#BA9075", "#9B7159", "#7C5541", "#5E3D2D", "#41271C",
                "#E6C7C2", "#C99A98", "#9E6D70", "#764B52", "#513139", "#2F1B22"
            )
        ),
        StudioPresetPalette(
            id = "preset_earth",
            labelSelector = { it.presetEarth },
            hexColors = listOf(
                "#F6EFE2", "#EAD9BE", "#D9BF96", "#C39F6D", "#A57C4B", "#7E5931",
                "#F4DFC8", "#E6B88C", "#D48E5B", "#BD6638", "#984623", "#6B2E16",
                "#E8DCC8", "#CEB999", "#AE9470", "#8B7150", "#685137", "#463523",
                "#DCE4D5", "#B8C7AE", "#8EA585", "#65815F", "#455E42", "#2B3D29",
                "#DDE6EB", "#B0C6D4", "#7E9FB4", "#527890", "#34556B", "#1E3546"
            )
        ),
        StudioPresetPalette(
            id = "preset_neon",
            labelSelector = { it.presetNeon },
            hexColors = listOf(
                "#FFE3F6", "#FF9BE0", "#FF4DC4", "#E6009E", "#A80076", "#66004A",
                "#FFF1CC", "#FFD56B", "#FFB01F", "#EB7A00", "#B04E00", "#6B2D00",
                "#DDFCE4", "#98F5B1", "#3CE674", "#00C44B", "#008C34", "#00521E",
                "#D8F8FF", "#8BE7FF", "#2FD0FF", "#00A3EB", "#006DB0", "#003F6E",
                "#EDE0FF", "#C49EFF", "#9452FF", "#6819EB", "#4609A8", "#270463"
            )
        ),
        StudioPresetPalette(
            id = "preset_pastel",
            labelSelector = { it.presetPastel },
            hexColors = listOf(
                "#FFF0F3", "#FFD6DF", "#FFB5C5", "#F294AA", "#DC7690", "#BA5B74",
                "#FFF4E4", "#FFE2BD", "#FFCC94", "#F2B172", "#DA9353", "#B5733B",
                "#FBFBE3", "#F4F2B8", "#EAE58B", "#D6CE67", "#B8AE4C", "#8F8635",
                "#E7F7EE", "#C2EAD4", "#9ADBB8", "#76C29B", "#56A17D", "#3D7B5E",
                "#EAF2FF", "#C8DCFC", "#A2C2F7", "#7EA4E6", "#5E84C9", "#4465A3"
            )
        ),
        StudioPresetPalette(
            id = "preset_botanical",
            labelSelector = { it.presetBotanical },
            hexColors = listOf(
                "#EEF5E4", "#D3E4BD", "#B2CE8F", "#8DB164", "#688A43", "#445E29",
                "#E1F2EA", "#B8DEC9", "#87C4A4", "#57A37E", "#377C5B", "#21523B",
                "#F6EFE0", "#E5D4B1", "#CEB17E", "#AF8B50", "#866432", "#59411E",
                "#FCECE8", "#F4C5BC", "#E69588", "#CF6759", "#A84439", "#752A23",
                "#E8EDF2", "#C2CFD9", "#95AAB9", "#698294", "#465D6E", "#2A3A47"
            )
        ),
        StudioPresetPalette(
            id = "preset_neutrals",
            labelSelector = { it.presetNeutrals },
            hexColors = listOf(
                "#FFFFFF", "#EAECEF", "#CFD4DC", "#AEB5C2", "#8890A0", "#646C7C",
                "#474E5C", "#333844", "#242831", "#181B22", "#101217", "#08090C",
                "#FBF8F3", "#EDE6DA", "#D8CEBD", "#BDB09C", "#9E8F7B", "#7C6E5C",
                "#5D5143", "#43392E", "#2F271F", "#211B15", "#16110D", "#0B0806",
                "#ECECF2", "#C9CAD8", "#9EA1B5", "#72768D", "#4D5166", "#2B2E3D"
            )
        )
    )
}

@Immutable
data class SavedColorPalette(
    val id: String,
    val name: String,
    val harmonyMode: String,
    val hexColors: List<String>,
    val updatedAtMillis: Long
)

object ColorHarmonyEngine {

    /**
     * Generates a Procreate-style 30-swatch grid (5 tonal rows x 6 harmonic columns).
     * Row 0: luminous tints
     * Row 1: bright pastels
     * Row 2: core pure harmony hues
     * Row 3: rich midtones
     * Row 4: deep shadows
     */
    fun generatePalette(
        baseHue: Float,
        baseSat: Float,
        baseVal: Float,
        mode: ColorHarmonyMode
    ): List<String> {
        val h = ((baseHue % 360f) + 360f) % 360f
        val s = baseSat.coerceIn(0.10f, 1f)

        val columns: List<Pair<Float, Float>> = when (mode) {
            ColorHarmonyMode.ANALOGOUS -> listOf(
                ((h - 45f + 360f) % 360f) to (s * 0.85f),
                ((h - 27f + 360f) % 360f) to (s * 0.94f),
                ((h - 12f + 360f) % 360f) to s,
                h to s,
                ((h + 18f) % 360f) to (s * 0.96f),
                ((h + 38f) % 360f) to (s * 0.86f)
            )
            ColorHarmonyMode.COMPLEMENTARY -> listOf(
                ((h - 10f + 360f) % 360f) to (s * 0.85f),
                h to s,
                h to (s * 0.55f),
                ((h + 180f) % 360f) to (s * 0.58f),
                ((h + 180f) % 360f) to s,
                ((h + 194f) % 360f) to (s * 0.88f)
            )
            ColorHarmonyMode.TRIADIC -> listOf(
                h to s,
                ((h + 24f) % 360f) to (s * 0.72f),
                ((h + 120f) % 360f) to s,
                ((h + 144f) % 360f) to (s * 0.72f),
                ((h + 240f) % 360f) to s,
                ((h + 264f) % 360f) to (s * 0.72f)
            )
            ColorHarmonyMode.SPLIT_COMP -> listOf(
                ((h - 12f + 360f) % 360f) to (s * 0.80f),
                h to s,
                ((h + 150f) % 360f) to s,
                ((h + 180f) % 360f) to (s * 0.52f),
                ((h + 210f) % 360f) to s,
                ((h + 225f) % 360f) to (s * 0.76f)
            )
            ColorHarmonyMode.TETRADIC -> listOf(
                h to s,
                ((h + 90f) % 360f) to s,
                ((h + 180f) % 360f) to s,
                ((h + 270f) % 360f) to s,
                ((h + 45f) % 360f) to (s * 0.62f),
                ((h + 225f) % 360f) to (s * 0.62f)
            )
            ColorHarmonyMode.MONOCHROMATIC -> listOf(
                h to (s * 0.18f).coerceAtLeast(0.05f),
                h to (s * 0.38f).coerceAtLeast(0.08f),
                h to (s * 0.60f).coerceAtLeast(0.12f),
                h to (s * 0.82f).coerceAtLeast(0.16f),
                h to s,
                ((h + 6f) % 360f) to (s * 1.08f).coerceAtMost(1f)
            )
        }

        // 5 strictly separated tonal steps (top light tints -> core hue -> deep shadow) across 6 columns = 30 swatches
        val satScales = listOf(0.24f, 0.54f, 0.96f, 1.06f, 0.88f)
        val valTargets = computeTonalRowValues(baseVal)

        val result = ArrayList<String>(30)
        for (row in 0 until 5) {
            for (col in 0 until 6) {
                val (colHue, colSat) = columns[col]
                val finalSat = (colSat * satScales[row]).coerceIn(0.04f, 1f)
                val finalVal = valTargets[row]
                result += Color(android.graphics.Color.HSVToColor(floatArrayOf(colHue, finalSat, finalVal))).toHexRgb()
            }
        }
        return result
    }

    /**
     * Computes 5 strictly decreasing HSV value targets across baseVal [0f..1f],
     * shifting the entire window darker or lighter while preserving clear row separation
     * (>= 0.12 value gap between adjacent rows) at both extremes.
     */
    fun computeTonalRowValues(baseVal: Float): List<Float> {
        val b = baseVal.coerceIn(0f, 1f)
        val topVal = when {
            b <= 0.5f -> 0.58f + (b / 0.5f) * (0.93f - 0.58f)
            else -> 0.93f + ((b - 0.5f) / 0.5f) * (0.99f - 0.93f)
        }
        val bottomVal = when {
            b <= 0.5f -> 0.06f + (b / 0.5f) * (0.14f - 0.06f)
            else -> 0.14f + ((b - 0.5f) / 0.5f) * (0.35f - 0.14f)
        }
        val valWeights = listOf(1.0f, 0.76f, 0.52f, 0.27f, 0.0f)
        return valWeights.map { w ->
            (bottomVal + (topVal - bottomVal) * w).coerceIn(0.05f, 0.99f)
        }
    }

    /**
     * Extracts up to 30 rich colors from an image URI (quantizing up to 24 distinct colors,
     * then completing to 30 with tonal highlight/shadow steps if needed so it fills a Procreate 6x5 card).
     */
    suspend fun extractPaletteFromUri(
        context: Context,
        uri: Uri,
        count: Int = 30
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 180).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Image read error")

            try {
                quantizeBitmap(bitmap, count)
            } finally {
                bitmap.recycle()
            }
        }
    }

    /**
     * Extracts the principal, perceptually distinct colors of a character image file
     * using weighted OKLab K-Means++ clustering with flat background suppression.
     */
    suspend fun extractCharacterPaletteFromFile(
        filePath: String,
        count: Int,
        excludeHexes: List<String> = emptyList()
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, boundsOpts)
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= 200) {
                sampleSize *= 2
            }
            val decoded = BitmapFactory.decodeFile(
                filePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            ) ?: error("Image read error")

            val working = try {
                val curMax = max(decoded.width, decoded.height)
                if (curMax > 200) {
                    val scale = 200f / curMax.toFloat()
                    val tw = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val th = (decoded.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, tw, th, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
            } catch (e: Exception) {
                decoded.recycle()
                throw e
            }

            try {
                val w = working.width
                val h = working.height
                val pixels = IntArray(w * h)
                working.getPixels(pixels, 0, w, 0, 0, w, h)
                CharacterPaletteGenerator.extractDominantPaletteFromPixels(
                    argbPixels = pixels,
                    width = w,
                    height = h,
                    targetCount = count,
                    excludeHexes = excludeHexes
                )
            } finally {
                working.recycle()
            }
        }
    }

    private fun quantizeBitmap(bitmap: Bitmap, count: Int): List<String> {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val bucketCounts = HashMap<Int, Int>()
        val bucketSumR = HashMap<Int, Long>()
        val bucketSumG = HashMap<Int, Long>()
        val bucketSumB = HashMap<Int, Long>()

        val hsv = FloatArray(3)
        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val weight = if (hsv[1] > 0.20f && hsv[2] in 0.12f..0.96f) 3 else 1

            val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
            bucketCounts[key] = (bucketCounts[key] ?: 0) + weight
            bucketSumR[key] = (bucketSumR[key] ?: 0L) + r.toLong() * weight
            bucketSumG[key] = (bucketSumG[key] ?: 0L) + g.toLong() * weight
            bucketSumB[key] = (bucketSumB[key] ?: 0L) + b.toLong() * weight
        }

        val sortedBuckets = bucketCounts.entries
            .sortedByDescending { it.value }
            .map { entry ->
                val k = entry.key
                val c = entry.value.coerceAtLeast(1)
                val r = ((bucketSumR[k] ?: 0L) / c).toInt().coerceIn(0, 255)
                val g = ((bucketSumG[k] ?: 0L) / c).toInt().coerceIn(0, 255)
                val b = ((bucketSumB[k] ?: 0L) / c).toInt().coerceIn(0, 255)
                Triple(r, g, b)
            }

        val chosen = mutableListOf<Triple<Int, Int, Int>>()
        var minDist = 44.0
        while (chosen.size < count && minDist >= 10.0) {
            for (cand in sortedBuckets) {
                if (chosen.size >= count) break
                val tooClose = chosen.any { existing ->
                    val dr = (existing.first - cand.first).toDouble()
                    val dg = (existing.second - cand.second).toDouble()
                    val db = (existing.third - cand.third).toDouble()
                    sqrt(dr * dr + dg * dg + db * db) < minDist
                }
                if (!tooClose) {
                    chosen += cand
                }
            }
            minDist -= 6.0
        }

        for (cand in sortedBuckets) {
            if (chosen.size >= count) break
            if (cand !in chosen) chosen += cand
        }

        if (chosen.isEmpty()) {
            return BuiltInStudioPalettes.all.first().hexColors.take(count)
        }

        val hexes = chosen.map { (r, g, b) -> Color(r, g, b).toHexRgb() }.toMutableList()

        // Sort extracted colors smoothly by hue + brightness so the 30-swatch grid reads visually cleanly
        val sortedByHsv = hexes.sortedWith { a, b ->
            val ca = a.toComposeColorOrNull()?.toArgb() ?: 0
            val cb = b.toComposeColorOrNull()?.toArgb() ?: 0
            val ha = FloatArray(3)
            val hb = FloatArray(3)
            android.graphics.Color.colorToHSV(ca, ha)
            android.graphics.Color.colorToHSV(cb, hb)
            val bucketA = if (ha[1] < 0.12f) -1 else (ha[0] / 30f).toInt()
            val bucketB = if (hb[1] < 0.12f) -1 else (hb[0] / 30f).toInt()
            if (bucketA != bucketB) bucketA.compareTo(bucketB) else hb[2].compareTo(ha[2])
        }.toMutableList()

        // If an image had fewer than target count distinct colors, expand cleanly with tonal steps
        var seedIdx = 0
        while (sortedByHsv.size < count && sortedByHsv.isNotEmpty()) {
            val baseColor = sortedByHsv[seedIdx % sortedByHsv.size].toComposeColorOrNull() ?: Color.Gray
            val tmpHsv = FloatArray(3)
            android.graphics.Color.colorToHSV(baseColor.toArgb(), tmpHsv)
            val isDark = tmpHsv[2] < 0.5f
            tmpHsv[2] = if (isDark) (tmpHsv[2] + 0.24f).coerceAtMost(0.95f) else (tmpHsv[2] - 0.24f).coerceAtLeast(0.12f)
            tmpHsv[1] = (tmpHsv[1] * 0.82f).coerceIn(0.05f, 1f)
            sortedByHsv += Color(android.graphics.Color.HSVToColor(tmpHsv)).toHexRgb()
            seedIdx++
        }

        return sortedByHsv.take(count)
    }

    fun rgbDistance(hexA: String, hexB: String): Double {
        val a = hexA.toComposeColorOrNull()?.toArgb() ?: return 999.0
        val b = hexB.toComposeColorOrNull()?.toArgb() ?: return 999.0
        val dr = abs(((a ushr 16) and 0xFF) - ((b ushr 16) and 0xFF)).toDouble()
        val dg = abs(((a ushr 8) and 0xFF) - ((b ushr 8) and 0xFF)).toDouble()
        val db = abs((a and 0xFF) - (b and 0xFF)).toDouble()
        return sqrt(dr * dr + dg * dg + db * db)
    }
}
