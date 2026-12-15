package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

const val MIN_CHARACTER_COLORS = 1
const val MAX_CHARACTER_COLORS = 10
const val MAX_CHARACTER_IMAGES = 20

val DEFAULT_CHARACTER_PALETTE_HEX: List<String> = listOf(
    "#3E82F7",
    "#F2E4E6",
    "#B31630",
    "#C27A18",
    "#447C4E"
)

@Immutable
data class CharacterColorSwatch(
    val id: String,
    val hex: String,
    val isLocked: Boolean = false
)

@Immutable
data class CharacterImageFraming(
    val zoom: Float = 1f,
    val panFracX: Float = 0f,
    val panFracY: Float = 0f,
    val fitInside: Boolean = false
)

@Immutable
data class CharacterCardItem(
    val id: String,
    val name: String = "",
    val description: String = "",
    val imagePath: String? = null,
    val imagePaths: List<String> = listOfNotNull(imagePath?.takeIf { it.isNotBlank() }),
    val activeImageIndex: Int = 0,
    val imageFramings: Map<String, CharacterImageFraming> = emptyMap(),
    val swatches: List<CharacterColorSwatch> = DEFAULT_CHARACTER_PALETTE_HEX.mapIndexed { idx, hex ->
        CharacterColorSwatch(id = "sw_$idx", hex = hex, isLocked = false)
    },
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val resolvedImagePaths: List<String>
        get() = imagePaths.filter { it.isNotBlank() }.ifEmpty {
            listOfNotNull(imagePath?.takeIf { it.isNotBlank() })
        }

    val resolvedActiveImageIndex: Int
        get() {
            val list = resolvedImagePaths
            return if (list.isEmpty()) 0 else activeImageIndex.coerceIn(0, list.lastIndex)
        }

    val currentImagePath: String?
        get() {
            val list = resolvedImagePaths
            return list.getOrNull(resolvedActiveImageIndex)
        }

    val coverImagePath: String?
        get() = resolvedImagePaths.firstOrNull()

    fun framingForPath(path: String?): CharacterImageFraming =
        if (path.isNullOrBlank()) CharacterImageFraming() else (imageFramings[path] ?: CharacterImageFraming())

    fun withImages(paths: List<String>, activeIndex: Int = activeImageIndex): CharacterCardItem {
        val cleaned = paths.filter { it.isNotBlank() }.take(MAX_CHARACTER_IMAGES)
        val safeIdx = if (cleaned.isEmpty()) 0 else activeIndex.coerceIn(0, cleaned.lastIndex)
        val prunedFramings = if (imageFramings.isEmpty()) {
            emptyMap()
        } else {
            imageFramings.filterKeys { it in cleaned }
        }
        return copy(
            imagePath = cleaned.getOrNull(safeIdx),
            imagePaths = cleaned,
            activeImageIndex = safeIdx,
            imageFramings = prunedFramings
        )
    }
}

@Immutable
data class CharacterLibraryWorkspace(
    val id: String,
    val name: String,
    val cards: List<CharacterCardItem> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Pure-JVM RGB/HSV helper so palette generation is deterministic/testable without Android framework mocks.
 */
object CharacterPaletteGenerator {

    fun generateRandomPalette(
        currentSwatches: List<CharacterColorSwatch>,
        random: Random = Random.Default
    ): List<CharacterColorSwatch> {
        val targetCount = currentSwatches.size.coerceIn(MIN_CHARACTER_COLORS, MAX_CHARACTER_COLORS)
        val result = currentSwatches.take(targetCount).toMutableList()
        while (result.size < targetCount) {
            result.add(
                CharacterColorSwatch(
                    id = "sw_${System.nanoTime()}_${result.size}",
                    hex = "#6B7280",
                    isLocked = false
                )
            )
        }

        // Anchor hue from the first locked chromatic color, or pick a fresh seed hue.
        val lockedHexes = result.filter { it.isLocked }.map { it.hex }.toMutableList()
        val seedHue = result.firstOrNull { it.isLocked }
            ?.let { hexToHsv(it.hex) }
            ?.takeIf { it[1] > 0.16f }
            ?.get(0)
            ?: (random.nextFloat() * 360f)

        // Choose a pleasing character-design harmony scheme.
        val offsets = when (random.nextInt(5)) {
            0 -> listOf(0f, 32f, 180f, 210f, 145f, 330f)     // Split-comp + warm accent
            1 -> listOf(0f, 120f, 240f, 35f, 155f, 275f)     // Triadic
            2 -> listOf(0f, 90f, 180f, 270f, 45f, 225f)      // Tetradic editorial
            3 -> listOf(0f, 24f, 52f, 195f, 340f, 165f)      // Analogous + pop complement
            else -> listOf(0f, 150f, 210f, 25f, 290f, 75f)   // Vivid character contrast
        }

        // Roles guarantee crisp light/mid/accent/dark separation instead of flat mud.
        val roleList = buildRoleTemplates(targetCount, random)

        val chosenHexes = lockedHexes.toMutableList()
        var roleCursor = 0
        for (i in result.indices) {
            if (result[i].isLocked) continue
            val role = roleList[roleCursor % roleList.size]
            val baseOffset = offsets[(roleCursor + random.nextInt(2)) % offsets.size]
            roleCursor++

            var bestHex = DEFAULT_CHARACTER_PALETTE_HEX[i % DEFAULT_CHARACTER_PALETTE_HEX.size]
            var bestScore = -1.0
            for (attempt in 0 until 14) {
                val jitter = (random.nextFloat() * 26f - 13f) + attempt * 7f
                val h = ((seedHue + baseOffset + jitter) % 360f + 360f) % 360f
                val s = lerp(role.satMin, role.satMax, random.nextFloat()).coerceIn(0.03f, 0.96f)
                val v = lerp(role.valMin, role.valMax, random.nextFloat()).coerceIn(0.10f, 0.98f)
                val candidate = hsvToHex(h, s, v)
                val minDist = if (chosenHexes.isEmpty()) 999.0 else chosenHexes.minOf { rgbDistance(it, candidate) }
                if (minDist >= 78.0) {
                    bestHex = candidate
                    bestScore = minDist
                    break
                }
                if (minDist > bestScore) {
                    bestScore = minDist
                    bestHex = candidate
                }
            }
            chosenHexes.add(bestHex)
            result[i] = result[i].copy(hex = bestHex)
        }
        return result
    }

    fun generateNextDistinctColor(
        existingHexes: List<String>,
        random: Random = Random.Default
    ): String {
        val seedHue = existingHexes.firstOrNull()?.let { hexToHsv(it)[0] } ?: (random.nextFloat() * 360f)
        var bestHex = "#5A8DEE"
        var bestDist = -1.0
        for (attempt in 0 until 24) {
            val h = ((seedHue + attempt * 47f + random.nextFloat() * 30f) % 360f + 360f) % 360f
            val s = (0.18f + random.nextFloat() * 0.72f).coerceIn(0.08f, 0.94f)
            val v = (0.24f + random.nextFloat() * 0.72f).coerceIn(0.16f, 0.97f)
            val cand = hsvToHex(h, s, v)
            val dist = if (existingHexes.isEmpty()) 999.0 else existingHexes.minOf { rgbDistance(it, cand) }
            if (dist > bestDist) {
                bestDist = dist
                bestHex = cand
            }
        }
        return bestHex
    }

    private data class SwatchRole(
        val satMin: Float,
        val satMax: Float,
        val valMin: Float,
        val valMax: Float
    )

    private fun buildRoleTemplates(count: Int, random: Random): List<SwatchRole> {
        val core = mutableListOf(
            SwatchRole(0.58f, 0.88f, 0.66f, 0.95f), // Signature vibrant key color
            SwatchRole(0.05f, 0.18f, 0.88f, 0.98f), // Soft light highlight / cream / skin tint
            SwatchRole(0.62f, 0.92f, 0.48f, 0.78f), // Bold secondary accent
            SwatchRole(0.55f, 0.86f, 0.62f, 0.86f), // Warm/supporting midtone
            SwatchRole(0.32f, 0.68f, 0.28f, 0.56f), // Grounded dark anchor
            SwatchRole(0.24f, 0.55f, 0.72f, 0.92f), // Pastel support
            SwatchRole(0.12f, 0.34f, 0.16f, 0.36f), // Deep charcoal/neutral shadow
            SwatchRole(0.65f, 0.94f, 0.55f, 0.88f), // Extra bright pop
            SwatchRole(0.30f, 0.62f, 0.44f, 0.68f), // Muted cloth tone
            SwatchRole(0.08f, 0.26f, 0.66f, 0.84f)  // Cool neutral light
        )
        val selected = core.take(count.coerceAtLeast(1)).toMutableList()
        if (selected.size > 2) {
            selected.shuffle(random)
        }
        return selected
    }

    fun isLightColorHex(hex: String): Boolean {
        val (r, g, b) = parseRgb(hex) ?: return false
        val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        return lum > 0.62
    }

    fun parseRgb(hex: String): Triple<Int, Int, Int>? {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLongOrNull(16) ?: return null
        return when (clean.length) {
            6 -> Triple(
                ((value shr 16) and 0xFF).toInt(),
                ((value shr 8) and 0xFF).toInt(),
                (value and 0xFF).toInt()
            )
            8 -> Triple(
                ((value shr 16) and 0xFF).toInt(),
                ((value shr 8) and 0xFF).toInt(),
                (value and 0xFF).toInt()
            )
            else -> null
        }
    }

    fun rgbToHex(r: Int, g: Int, b: Int): String {
        val rr = r.coerceIn(0, 255)
        val gg = g.coerceIn(0, 255)
        val bb = b.coerceIn(0, 255)
        return "#%02X%02X%02X".format(rr, gg, bb)
    }

    fun hsvToHex(hue: Float, sat: Float, value: Float): String {
        val h = ((hue % 360f) + 360f) % 360f
        val s = sat.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return rgbToHex(
            ((r1 + m) * 255f).roundToInt(),
            ((g1 + m) * 255f).roundToInt(),
            ((b1 + m) * 255f).roundToInt()
        )
    }

    fun hexToHsv(hex: String): FloatArray {
        val (ri, gi, bi) = parseRgb(hex) ?: return floatArrayOf(0f, 0f, 0.5f)
        val r = ri / 255f
        val g = gi / 255f
        val b = bi / 255f
        val cMax = max(r, max(g, b))
        val cMin = min(r, min(g, b))
        val delta = cMax - cMin
        val h = when {
            delta < 1e-5f -> 0f
            cMax == r -> 60f * (((g - b) / delta) % 6f)
            cMax == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        val s = if (cMax < 1e-5f) 0f else delta / cMax
        return floatArrayOf(((h % 360f) + 360f) % 360f, s, cMax)
    }

    fun rgbDistance(hexA: String, hexB: String): Double {
        val a = parseRgb(hexA) ?: return 999.0
        val b = parseRgb(hexB) ?: return 999.0
        val dr = (a.first - b.first).toDouble()
        val dg = (a.second - b.second).toDouble()
        val db = (a.third - b.third).toDouble()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    fun rgbToOklab(r: Int, g: Int, b: Int): DoubleArray {
        val lr = srgbChannelToLinear(r)
        val lg = srgbChannelToLinear(g)
        val lb = srgbChannelToLinear(b)
        val l = cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb)
        val m = cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb)
        val s = cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb)
        return doubleArrayOf(
            0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        )
    }

    private fun srgbChannelToLinear(channel: Int): Double {
        val c = channel.coerceIn(0, 255) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun oklabDistSq(l1: Double, a1: Double, b1: Double, l2: Double, a2: Double, b2: Double): Double {
        val dl = l1 - l2
        val da = a1 - a2
        val db = b1 - b2
        return dl * dl + da * da + db * db
    }

    private class ColorBin(
        val key: Int,
        var weight: Double = 0.0,
        var rawCount: Int = 0,
        var sumR: Double = 0.0,
        var sumG: Double = 0.0,
        var sumB: Double = 0.0,
        var sumL: Double = 0.0,
        var sumA: Double = 0.0,
        var sumOb: Double = 0.0
    ) {
        var meanL: Double = 0.0
        var meanA: Double = 0.0
        var meanOb: Double = 0.0
        var meanR: Double = 0.0
        var meanG: Double = 0.0
        var meanB: Double = 0.0

        fun finalizeMeans() {
            val inv = if (weight > 1e-9) 1.0 / weight else 1.0
            meanL = sumL * inv
            meanA = sumA * inv
            meanOb = sumOb * inv
            meanR = sumR * inv
            meanG = sumG * inv
            meanB = sumB * inv
        }
    }

    private data class ColorCluster(
        val r: Int,
        val g: Int,
        val b: Int,
        val l: Double,
        val a: Double,
        val ob: Double,
        val weight: Double,
        val rawArea: Int,
        val chroma: Double,
        val score: Double
    )

    /**
     * Extracts the [targetCount] most prominent, perceptually distinct colors from a character image
     * using weighted K-Means++ in OKLab color space.
     *
     * Key behaviors tailored to character art:
     * - Detects and strongly down-weights uniform canvas/sheet border backgrounds (white, black, gray,
     *   or flat solid studio backdrops) when sufficient subject pixels exist.
     * - Applies a gentle center-subject spatial weighting so the character beats corners.
     * - Balances real pixel area with a subtle chroma factor so dominant outfits/hair/skin come first
     *   without losing signature vivid accents (eyes, scarf, trim).
     * - Keeps results strictly ordered from most dominant to accent (never discards dominant blues/greens
     *   by sorting into hue buckets first).
     * - Separates selected colors from [excludeHexes] (locked swatches) perceptually in OKLab.
     */
    fun extractDominantPaletteFromPixels(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        targetCount: Int,
        excludeHexes: List<String> = emptyList()
    ): List<String> {
        val desired = targetCount.coerceIn(1, MAX_CHARACTER_COLORS)
        if (width <= 0 || height <= 0 || argbPixels.size < width * height) return emptyList()

        // Step 1: Inspect perimeter pixels to detect flat/solid character-sheet backgrounds.
        val borderMarginX = (width * 0.05f).roundToInt().coerceAtLeast(1)
        val borderMarginY = (height * 0.05f).roundToInt().coerceAtLeast(1)
        val borderBins = HashMap<Int, Int>()
        val borderSumR = HashMap<Int, Long>()
        val borderSumG = HashMap<Int, Long>()
        val borderSumB = HashMap<Int, Long>()
        var opaqueBorderCount = 0
        var totalOpaqueCount = 0

        for (y in 0 until height) {
            val rowOff = y * width
            val isYBorder = y < borderMarginY || y >= height - borderMarginY
            for (x in 0 until width) {
                val px = argbPixels[rowOff + x]
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 128) continue
                totalOpaqueCount++
                if (isYBorder || x < borderMarginX || x >= width - borderMarginX) {
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    // 4-bit coarse bin catches slight JPEG compression / subtle paper grain
                    val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
                    borderBins[key] = (borderBins[key] ?: 0) + 1
                    borderSumR[key] = (borderSumR[key] ?: 0L) + r
                    borderSumG[key] = (borderSumG[key] ?: 0L) + g
                    borderSumB[key] = (borderSumB[key] ?: 0L) + b
                    opaqueBorderCount++
                }
            }
        }
        if (totalOpaqueCount == 0) return emptyList()

        var bgOklab: DoubleArray? = null
        if (opaqueBorderCount >= 16) {
            val topBorder = borderBins.entries.maxByOrNull { it.value }
            if (topBorder != null) {
                val frac = topBorder.value.toDouble() / opaqueBorderCount.toDouble()
                val br = (borderSumR[topBorder.key]!! / topBorder.value).toInt()
                val bg = (borderSumG[topBorder.key]!! / topBorder.value).toInt()
                val bb = (borderSumB[topBorder.key]!! / topBorder.value).toInt()
                val candLab = rgbToOklab(br, bg, bb)
                val bgChroma = sqrt(candLab[1] * candLab[1] + candLab[2] * candLab[2])
                val isUniformNeutralBackdrop = frac >= 0.46 && bgChroma < 0.055
                val isUniformSolidBackdrop = frac >= 0.68
                if (isUniformNeutralBackdrop || isUniformSolidBackdrop) {
                    // Verify enough non-background subject pixels exist before down-weighting.
                    var subjectPixels = 0
                    val step = max(1, (width * height) / 4000)
                    var sampled = 0
                    var i = 0
                    while (i < width * height) {
                        val px = argbPixels[i]
                        if (((px ushr 24) and 0xFF) >= 128) {
                            sampled++
                            val lab = rgbToOklab((px ushr 16) and 0xFF, (px ushr 8) and 0xFF, px and 0xFF)
                            if (oklabDistSq(lab[0], lab[1], lab[2], candLab[0], candLab[1], candLab[2]) > 0.055 * 0.055) {
                                subjectPixels++
                            }
                        }
                        i += step
                    }
                    if (sampled > 0 && subjectPixels.toDouble() / sampled.toDouble() >= 0.08) {
                        bgOklab = candLab
                    }
                }
            }
        }

        // Step 2: Build weighted 5-bit RGB pre-histogram with OKLab coordinates.
        val binsMap = HashMap<Int, ColorBin>(512)
        val bgRadiusSq = 0.058 * 0.058
        val halfW = (width - 1).coerceAtLeast(1) * 0.5
        val halfH = (height - 1).coerceAtLeast(1) * 0.5

        // Cache OKLab per 5-bit key? Better: compute exact OKLab per 5-bit center?
        // With <= 40,000 pixels on a 180px thumbnail, direct exact computation is only ~3ms and zero quantization bias.
        for (y in 0 until height) {
            val rowOff = y * width
            val ny = (y - halfH) / halfH
            val nySq = ny * ny
            for (x in 0 until width) {
                val px = argbPixels[rowOff + x]
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 128) continue
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                val lab = rgbToOklab(r, g, b)
                val l = lab[0]
                val a = lab[1]
                val ob = lab[2]

                val isBg = bgOklab != null &&
                    oklabDistSq(l, a, ob, bgOklab[0], bgOklab[1], bgOklab[2]) <= bgRadiusSq

                val nx = (x - halfW) / halfW
                val distSqFromCenter = (nx * nx + nySq).coerceAtMost(2.0)
                // Gentle subject-center bias: 1.30 at center -> 0.65 at extreme corners.
                val spatialWeight = 1.30 - 0.325 * distSqFromCenter
                val chroma = sqrt(a * a + ob * ob)
                // Keep real area dominant; add only a modest chroma lift so colorful clothes/eyes don't get buried.
                val chromaWeight = 1.0 + (chroma * 2.2).coerceAtMost(0.55)
                val bgFactor = if (isBg) 0.03 else 1.0
                val w = spatialWeight * chromaWeight * bgFactor

                val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
                val bin = binsMap.getOrPut(key) { ColorBin(key) }
                bin.weight += w
                bin.rawCount += if (isBg) 0 else 1
                bin.sumR += r * w
                bin.sumG += g * w
                bin.sumB += b * w
                bin.sumL += l * w
                bin.sumA += a * w
                bin.sumOb += ob * w
            }
        }

        if (binsMap.isEmpty()) return emptyList()
        val bins = binsMap.values.toList()
        bins.forEach { it.finalizeMeans() }

        // Step 3: Deterministic weighted K-Means++ initialization in OKLab space.
        val k = min(bins.size, (desired * 2 + 6).coerceIn(10, 24))
        val centL = DoubleArray(k)
        val centA = DoubleArray(k)
        val centOb = DoubleArray(k)

        val firstSeed = bins.maxBy { it.weight }
        centL[0] = firstSeed.meanL
        centA[0] = firstSeed.meanA
        centOb[0] = firstSeed.meanOb

        val minDistSq = DoubleArray(bins.size) { idx ->
            oklabDistSq(bins[idx].meanL, bins[idx].meanA, bins[idx].meanOb, centL[0], centA[0], centOb[0])
        }
        for (c in 1 until k) {
            var bestIdx = 0
            var bestScore = -1.0
            for (i in bins.indices) {
                val sc = bins[i].weight * minDistSq[i]
                if (sc > bestScore) {
                    bestScore = sc
                    bestIdx = i
                }
            }
            centL[c] = bins[bestIdx].meanL
            centA[c] = bins[bestIdx].meanA
            centOb[c] = bins[bestIdx].meanOb
            for (i in bins.indices) {
                val d = oklabDistSq(bins[i].meanL, bins[i].meanA, bins[i].meanOb, centL[c], centA[c], centOb[c])
                if (d < minDistSq[i]) minDistSq[i] = d
            }
        }

        // Step 4: 12 iterations of weighted K-Means in OKLab.
        val assign = IntArray(bins.size)
        val sumL = DoubleArray(k)
        val sumA = DoubleArray(k)
        val sumOb = DoubleArray(k)
        val sumW = DoubleArray(k)

        repeat(12) {
            sumL.fill(0.0)
            sumA.fill(0.0)
            sumOb.fill(0.0)
            sumW.fill(0.0)
            var changed = false

            for (i in bins.indices) {
                val bin = bins[i]
                var bestC = 0
                var bestD = Double.POSITIVE_INFINITY
                for (c in 0 until k) {
                    val d = oklabDistSq(bin.meanL, bin.meanA, bin.meanOb, centL[c], centA[c], centOb[c])
                    if (d < bestD) {
                        bestD = d
                        bestC = c
                    }
                }
                if (assign[i] != bestC) {
                    assign[i] = bestC
                    changed = true
                }
                val w = bin.weight
                sumW[bestC] += w
                sumL[bestC] += bin.meanL * w
                sumA[bestC] += bin.meanA * w
                sumOb[bestC] += bin.meanOb * w
            }
            for (c in 0 until k) {
                if (sumW[c] > 1e-9) {
                    val inv = 1.0 / sumW[c]
                    centL[c] = sumL[c] * inv
                    centA[c] = sumA[c] * inv
                    centOb[c] = sumOb[c] * inv
                }
            }
            if (!changed) return@repeat
        }

        // Step 5: Compute crisp representative RGB per cluster (60% weighted mean + 40% dominant bin mode
        // so flat cel-shaded colors stay faithful instead of muddying across antialiased edges).
        val cSumW = DoubleArray(k)
        val cSumR = DoubleArray(k)
        val cSumG = DoubleArray(k)
        val cSumB = DoubleArray(k)
        val cRawArea = IntArray(k)
        val cModeBin = arrayOfNulls<ColorBin>(k)

        for (i in bins.indices) {
            val c = assign[i]
            val bin = bins[i]
            cSumW[c] += bin.weight
            cSumR[c] += bin.meanR * bin.weight
            cSumG[c] += bin.meanG * bin.weight
            cSumB[c] += bin.meanB * bin.weight
            cRawArea[c] += bin.rawCount
            val curMode = cModeBin[c]
            if (curMode == null || bin.weight > curMode.weight) {
                cModeBin[c] = bin
            }
        }

        val totalClusterWeight = cSumW.sum().coerceAtLeast(1e-9)
        val rawClusters = buildList {
            for (c in 0 until k) {
                val w = cSumW[c]
                if (w <= 1e-6) continue
                val inv = 1.0 / w
                val avgR = cSumR[c] * inv
                val avgG = cSumG[c] * inv
                val avgB = cSumB[c] * inv
                val mode = cModeBin[c]
                val repR = if (mode != null) (avgR * 0.55 + mode.meanR * 0.45) else avgR
                val repG = if (mode != null) (avgG * 0.55 + mode.meanG * 0.45) else avgG
                val repB = if (mode != null) (avgB * 0.55 + mode.meanB * 0.45) else avgB
                val ri = repR.roundToInt().coerceIn(0, 255)
                val gi = repG.roundToInt().coerceIn(0, 255)
                val bi = repB.roundToInt().coerceIn(0, 255)
                val lab = rgbToOklab(ri, gi, bi)
                val chroma = sqrt(lab[1] * lab[1] + lab[2] * lab[2])
                val weightFrac = w / totalClusterWeight
                // Dominance-first score with gentle chroma accent boost for real visible features.
                val accentBoost = if (weightFrac >= 0.012) 1.0 + (chroma * 2.0).coerceAtMost(0.50) else 0.75
                add(
                    ColorCluster(
                        r = ri,
                        g = gi,
                        b = bi,
                        l = lab[0],
                        a = lab[1],
                        ob = lab[2],
                        weight = w,
                        rawArea = cRawArea[c],
                        chroma = chroma,
                        score = w * accentBoost
                    )
                )
            }
        }.sortedByDescending { it.score }

        if (rawClusters.isEmpty()) return emptyList()

        // Merge nearly identical clusters so a big softly-shaded region aggregates its full weight!
        val merged = mutableListOf<ColorCluster>()
        val mergeDistSq = 0.055 * 0.055
        for (cand in rawClusters) {
            val matchIdx = merged.indexOfFirst { existing ->
                oklabDistSq(existing.l, existing.a, existing.ob, cand.l, cand.a, cand.ob) < mergeDistSq
            }
            if (matchIdx >= 0) {
                val ex = merged[matchIdx]
                val combinedW = ex.weight + cand.weight
                // Keep the stronger cluster's crisp representative color while crediting full region weight.
                val bonus = 1.0 + (ex.chroma * 2.0).coerceAtMost(0.50)
                merged[matchIdx] = ex.copy(
                    weight = combinedW,
                    rawArea = ex.rawArea + cand.rawArea,
                    score = combinedW * bonus
                )
            } else {
                merged.add(cand)
            }
        }
        merged.sortByDescending { it.score }

        // Step 6: Greedily pick [desired] most dominant, perceptually distinct colors in prominence order.
        val lockedLabs = excludeHexes.mapNotNull { hex ->
            parseRgb(hex)?.let { (r, g, b) -> rgbToOklab(r, g, b) }
        }
        val selected = mutableListOf<ColorCluster>()
        val thresholds = doubleArrayOf(0.16, 0.13, 0.105, 0.085, 0.068, 0.052, 0.036, 0.022)

        for (minDist in thresholds) {
            if (selected.size >= desired) break
            val minDistSqThresh = minDist * minDist
            val lockDistSqThresh = (minDist * 0.85) * (minDist * 0.85)
            for (cand in merged) {
                if (selected.size >= desired) break
                if (cand in selected) continue
                val closeToSelected = selected.any { ex ->
                    oklabDistSq(ex.l, ex.a, ex.ob, cand.l, cand.a, cand.ob) < minDistSqThresh
                }
                if (closeToSelected) continue
                val closeToLocked = lockedLabs.any { lk ->
                    oklabDistSq(lk[0], lk[1], lk[2], cand.l, cand.a, cand.ob) < lockDistSqThresh
                }
                if (closeToLocked) continue
                selected.add(cand)
            }
        }

        // Fill any remaining slots if the image is nearly monochrome or tightly matches locked swatches.
        if (selected.size < desired) {
            for (cand in merged) {
                if (selected.size >= desired) break
                if (cand !in selected) selected.add(cand)
            }
        }

        val resultHexes = selected.map { rgbToHex(it.r, it.g, it.b) }.distinct().toMutableList()

        // Only if the image literally had fewer unique colors than requested, add subtle tint/shade variants.
        var seed = 0
        while (resultHexes.size < desired && resultHexes.isNotEmpty() && seed < desired * 2) {
            val hsv = hexToHsv(resultHexes[seed % resultHexes.size])
            val nextV = if (hsv[2] < 0.5f) (hsv[2] + 0.22f).coerceAtMost(0.95f) else (hsv[2] - 0.22f).coerceAtLeast(0.12f)
            val variant = hsvToHex(hsv[0], (hsv[1] * 0.85f).coerceIn(0.04f, 0.98f), nextV)
            if (variant !in resultHexes) {
                resultHexes.add(variant)
            }
            seed++
        }

        return resultHexes.take(desired)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
