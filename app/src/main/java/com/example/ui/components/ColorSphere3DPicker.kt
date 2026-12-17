package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.RestartAlt
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.model.toComposeColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hoisted, tab-persistent state for the 3D color sphere picker.
 */
@Immutable
data class ColorSphereState(
    val shadowHex: String = "#4E0538",
    val baseHex: String = "#AF0624",
    val lightHex: String = "#F44D31",
    val bounceHex: String = "#7D2C5C",
    val lightBalance: Float = 0.50f,
    val hueShiftDeg: Float = 0f,
    val reticleNx: Float = 0.14f,
    val reticleNy: Float = -0.08f
)

@Immutable
data class ColorSpherePreviewSpec(
    val shadowHex: String,
    val baseHex: String,
    val lightHex: String,
    val bounceHex: String,
    val lightBalance: Float = 0.50f
)

/**
 * Pure-JVM 3D matte-satin sphere shading engine.
 * Blends [shadowArgb] -> [baseArgb] -> [lightArgb] in perceptual mixed space with a clean,
 * luminous base-to-light transition (avoiding muddy dark mid-light dips), optional
 * opposite-hemisphere [bounceArgb] reflected rim light, global [hueShiftDeg] rotation,
 * and a soft velvety specular bloom.
 */
object ColorSphere3DEngine {

    const val DEFAULT_BOUNCE_ARGB: Int = 0xFF7D2C5C.toInt()
    private const val SPHERE_MODE_PREFIX = "SPHERE3D|"
    private const val FROM_LUT_SIZE = 2048
    private val TO_SOFT_LINEAR_LUT = FloatArray(256) { i ->
        (i / 255f).pow(1.6f)
    }
    private val FROM_SOFT_LINEAR_LUT = IntArray(FROM_LUT_SIZE + 1) { i ->
        val lin = i / FROM_LUT_SIZE.toFloat()
        (lin.pow(1f / 1.6f) * 255f).roundToInt().coerceIn(0, 255)
    }

    private class SphereShadingGeometry(
        val sizePx: Int,
        val activeCount: Int,
        val pixelIndex: IntArray,
        val alphaShifted: IntArray,
        val isShadowZone: BooleanArray,
        val wShadow: FloatArray,
        val wBase: FloatArray,
        val wLight: FloatArray,
        val liftAdd: FloatArray,
        val bounceStrength: FloatArray,
        val specFactor: FloatArray,
        val rimShade: FloatArray
    )

    private val geometryCacheLock = Any()
    private val geometryCache = object : LinkedHashMap<Long, SphereShadingGeometry>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, SphereShadingGeometry>?): Boolean {
            return size > 3
        }
    }

    private fun geometryKey(sizePx: Int, lightBalance: Float): Long {
        val safeBal = if (lightBalance.isFinite()) lightBalance.coerceIn(0f, 1f) else 0.50f
        val balSteps = (safeBal * 1000f).roundToInt().coerceIn(0, 1000)
        return (sizePx.toLong() shl 16) or balSteps.toLong()
    }

    fun hasCachedGeometry(sizePx: Int, lightBalance: Float): Boolean {
        val safeSize = sizePx.coerceIn(64, 800)
        val key = geometryKey(safeSize, lightBalance)
        return synchronized(geometryCacheLock) { geometryCache.containsKey(key) }
    }

    private fun getOrBuildGeometry(safeSize: Int, safeBalance: Float): SphereShadingGeometry {
        val key = geometryKey(safeSize, safeBalance)
        synchronized(geometryCacheLock) {
            geometryCache[key]?.let { return it }
        }
        val built = buildShadingGeometry(safeSize, safeBalance)
        synchronized(geometryCacheLock) {
            geometryCache[key] = built
        }
        return built
    }

    private fun buildShadingGeometry(safeSize: Int, safeBalance: Float): SphereShadingGeometry {
        val total = safeSize * safeSize
        val half = (safeSize - 1) * 0.5f
        val invR = 1f / (half - 1.5f).coerceAtLeast(1f)
        val aaEdge = invR * 1.45f
        val b = safeBalance

        val azimuth = -0.78f + (b - 0.5f) * 0.16f
        val lxRaw = cos(azimuth) * 0.70f
        val lyRaw = sin(azimuth) * 0.70f
        val lzRaw = 0.62f + b * 0.34f
        val lLen = sqrt(lxRaw * lxRaw + lyRaw * lyRaw + lzRaw * lzRaw).coerceAtLeast(1e-5f)
        val lx = lxRaw / lLen
        val ly = lyRaw / lLen
        val lz = lzRaw / lLen

        val hxRaw = lx
        val hyRaw = ly
        val hzRaw = lz + 1f
        val hLen = sqrt(hxRaw * hxRaw + hyRaw * hyRaw + hzRaw * hzRaw).coerceAtLeast(1e-5f)
        val hx = hxRaw / hLen
        val hy = hyRaw / hLen
        val hz = hzRaw / hLen

        val wrapShift = (b - 0.50f) * 0.58f
        val diffEdge0 = -0.68f - wrapShift * 0.5f
        val diffEdge1 = 0.88f - wrapShift * 0.32f
        val pivot = (0.40f - (b - 0.50f) * 0.22f).coerceIn(0.20f, 0.64f)
        val invPivot = 1f / pivot.coerceAtLeast(1e-4f)
        val invOneMinusPivot = 1f / (1f - pivot).coerceAtLeast(1e-4f)
        val occStrength = (0.28f - b * 0.14f).coerceIn(0.08f, 0.32f)
        val midLiftScale = 0.09f + b * 0.06f
        val bounceScale = 0.72f + b * 0.18f
        val broadSpecScale = 0.30f + b * 0.24f
        val crispSpecScale = 0.14f + b * 0.16f
        val blx = -lx * 0.92f
        val bly = -ly * 0.92f + 0.32f
        val piF = kotlin.math.PI.toFloat()

        // First pass upper bound on active pixels (~pi/4 of square)
        val maxActive = (total * 0.84f).toInt().coerceAtMost(total) + 64
        val idxArr = IntArray(maxActive)
        val alphaArr = IntArray(maxActive)
        val shadowZoneArr = BooleanArray(maxActive)
        val wShadowArr = FloatArray(maxActive)
        val wBaseArr = FloatArray(maxActive)
        val wLightArr = FloatArray(maxActive)
        val liftAddArr = FloatArray(maxActive)
        val bounceArr = FloatArray(maxActive)
        val specArr = FloatArray(maxActive)
        val rimArr = FloatArray(maxActive)

        var k = 0
        for (y in 0 until safeSize) {
            val ny = (y - half) * invR
            val ny2 = ny * ny
            val rowOffset = y * safeSize
            for (x in 0 until safeSize) {
                val nx = (x - half) * invR
                val r2 = nx * nx + ny2
                val dist = sqrt(r2.coerceAtLeast(0f))
                if (!dist.isFinite() || dist >= 1f + aaEdge) continue

                val clampedNx: Float
                val clampedNy: Float
                val nz: Float
                if (r2 >= 1f) {
                    val inv = 1f / dist.coerceAtLeast(1e-6f)
                    clampedNx = nx * inv * 0.998f
                    clampedNy = ny * inv * 0.998f
                    nz = sqrt((1f - clampedNx * clampedNx - clampedNy * clampedNy).coerceAtLeast(0f))
                } else {
                    clampedNx = nx
                    clampedNy = ny
                    nz = sqrt((1f - r2).coerceAtLeast(0f))
                }

                val ndotl = (clampedNx * lx + clampedNy * ly + nz * lz).coerceIn(-1f, 1f)
                val diffuse = smoothstep(diffEdge0, diffEdge1, ndotl)

                val isShadow = diffuse < pivot
                shadowZoneArr[k] = isShadow
                if (isShadow) {
                    val t = smoothstep(0f, 1f, (diffuse * invPivot).coerceIn(0f, 1f))
                    val sinCore = max(0f, sin(t * piF))
                    val coreBand = sinCore.pow(0.85f) * (1f - t * 0.55f)
                    val invT = (1f - t).coerceIn(0f, 1f)
                    val occFactor = (1f - coreBand * occStrength - invT * invT * 0.18f).coerceIn(0.42f, 1f)
                    wShadowArr[k] = (1f - t) * occFactor
                    wBaseArr[k] = t * occFactor
                    wLightArr[k] = 0f
                    liftAddArr[k] = 0f
                } else {
                    val rawT = ((diffuse - pivot) * invOneMinusPivot).coerceIn(0f, 1f)
                    val t = rawT.coerceAtLeast(0f).pow(0.76f)
                    val eased = lerp(t, smoothstep(0f, 1f, rawT), 0.35f)
                    val midLift = max(0f, sin(rawT * piF)) * midLiftScale
                    wShadowArr[k] = 0f
                    wBaseArr[k] = 1f - eased
                    wLightArr[k] = eased + 0.35f * midLift
                    liftAddArr[k] = 0.12f * midLift
                }

                val oneMinusNz = (1f - nz).coerceIn(0f, 1f)
                val bounceDot = (clampedNx * blx + clampedNy * bly + nz * 0.14f).coerceIn(0f, 1f)
                val fresnel = oneMinusNz.pow(1.15f)
                val shadowMask = (1f - smoothstep(0.10f, 0.55f, diffuse)).coerceIn(0f, 1f)
                val bs = (bounceDot.pow(1.35f) * (0.42f + 0.58f * fresnel) * shadowMask * bounceScale)
                    .coerceIn(0f, 0.78f)
                bounceArr[k] = bs

                val ndoth = (clampedNx * hx + clampedNy * hy + nz * hz).coerceIn(0f, 1f)
                val ndoth2 = ndoth * ndoth
                val ndoth4 = ndoth2 * ndoth2
                val broadBloom = ndoth.pow(3.2f) * broadSpecScale
                val crispSpec = (ndoth4 * ndoth4 * ndoth4 * ndoth) * crispSpecScale
                specArr[k] = (broadBloom * 0.58f + crispSpec).coerceIn(0f, 0.80f)

                rimArr[k] = 1f - oneMinusNz.pow(3.2f) * 0.16f * (1f - diffuse * 0.65f) * (1f - bs * 0.8f)

                val alpha = if (dist <= 1f - aaEdge * 0.25f) {
                    255
                } else {
                    val tAa = ((1f + aaEdge - dist) / (aaEdge * 1.25f)).coerceIn(0f, 1f)
                    val smooth = tAa * tAa * (3f - 2f * tAa) * 255f
                    if (smooth.isFinite()) smooth.roundToInt().coerceIn(0, 255) else 0
                }
                idxArr[k] = rowOffset + x
                alphaArr[k] = alpha shl 24
                k++
            }
        }

        return SphereShadingGeometry(
            sizePx = safeSize,
            activeCount = k,
            pixelIndex = idxArr,
            alphaShifted = alphaArr,
            isShadowZone = shadowZoneArr,
            wShadow = wShadowArr,
            wBase = wBaseArr,
            wLight = wLightArr,
            liftAdd = liftAddArr,
            bounceStrength = bounceArr,
            specFactor = specArr,
            rimShade = rimArr
        )
    }
    private val LEGACY_SPHERE_LABELS = setOf(
        "bola 3d",
        "3d sphere",
        "esfera 3d",
        "3d-сфера",
        "3d球体",
        "3d 球体",
        "sphère 3d",
        "sphere 3d",
        "3d-kugel",
        "sfera 3d"
    )

    fun encodeSpherePaletteMode(
        shadowHex: String,
        baseHex: String,
        lightHex: String,
        bounceHex: String,
        lightBalance: Float
    ): String {
        val safeBalance = if (lightBalance.isFinite()) lightBalance.coerceIn(0f, 1f) else 0.50f
        return buildString {
            append(SPHERE_MODE_PREFIX)
            append(normalizeHexOrDefault(shadowHex, "#4E0538"))
            append('|')
            append(normalizeHexOrDefault(baseHex, "#AF0624"))
            append('|')
            append(normalizeHexOrDefault(lightHex, "#F44D31"))
            append('|')
            append(normalizeHexOrDefault(bounceHex, "#7D2C5C"))
            append('|')
            append(String.format(Locale.US, "%.2f", safeBalance))
        }
    }

    fun decodeSpherePaletteMode(
        harmonyMode: String,
        fallbackHexColors: List<String> = emptyList()
    ): ColorSpherePreviewSpec? {
        val trimmed = harmonyMode.trim()
        if (trimmed.startsWith(SPHERE_MODE_PREFIX, ignoreCase = true)) {
            val parts = trimmed.split('|')
            if (parts.size >= 5) {
                val shadow = normalizeHexOrDefault(parts[1], "#4E0538")
                val base = normalizeHexOrDefault(parts[2], "#AF0624")
                val light = normalizeHexOrDefault(parts[3], "#F44D31")
                val bounce = normalizeHexOrDefault(parts[4], "#7D2C5C")
                val parsedBal = parts.getOrNull(5)
                    ?.replace(',', '.')
                    ?.toFloatOrNull()
                    ?.takeIf { it.isFinite() }
                    ?.coerceIn(0f, 1f)
                    ?: 0.50f
                return ColorSpherePreviewSpec(
                    shadowHex = shadow,
                    baseHex = base,
                    lightHex = light,
                    bounceHex = bounce,
                    lightBalance = parsedBal
                )
            }
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower in LEGACY_SPHERE_LABELS) {
            val valid = fallbackHexColors.mapNotNull { parseHexOrNull(it) }
            if (valid.size == 12) {
                return ColorSpherePreviewSpec(
                    shadowHex = argbToHex(valid[5]),
                    baseHex = argbToHex(valid[3]),
                    lightHex = argbToHex(valid[1]),
                    bounceHex = argbToHex(valid[11]),
                    lightBalance = 0.50f
                )
            }
            if (valid.size >= 30) {
                return ColorSpherePreviewSpec(
                    shadowHex = argbToHex(valid[24]),
                    baseHex = argbToHex(valid[14]),
                    lightHex = argbToHex(valid[0]),
                    bounceHex = argbToHex(valid[29]),
                    lightBalance = 0.50f
                )
            }
            if (valid.isNotEmpty()) {
                val sorted = valid.sortedBy { perceptualLuma(it) }
                val shadow = sorted.first()
                val light = sorted.last()
                val base = sorted[sorted.size / 2]
                val bounce = sorted[(sorted.size / 4).coerceIn(0, sorted.lastIndex)]
                return ColorSpherePreviewSpec(
                    shadowHex = argbToHex(shadow),
                    baseHex = argbToHex(base),
                    lightHex = argbToHex(light),
                    bounceHex = argbToHex(bounce),
                    lightBalance = 0.50f
                )
            }
            return ColorSpherePreviewSpec(
                shadowHex = "#4E0538",
                baseHex = "#AF0624",
                lightHex = "#F44D31",
                bounceHex = "#7D2C5C",
                lightBalance = 0.50f
            )
        }
        return null
    }

    /**
     * Pure-JVM RGB->HSV->RGB hue rotation so the entire sphere (shadow, base, light, bounce)
     * can shift smoothly without requiring Android framework classes.
     */
    fun shiftHueArgb(argb: Int, deltaHueDeg: Float): Int {
        if (!deltaHueDeg.isFinite()) return argb
        val normDelta = ((deltaHueDeg % 360f) + 360f) % 360f
        if (normDelta < 0.01f || normDelta > 359.99f) return argb
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        if (delta <= 1e-5f) return argb

        var h = when (maxC) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        if (h < 0f) h += 360f
        val s = if (maxC > 1e-5f) delta / maxC else 0f
        val v = maxC

        val nextH = (h + normDelta) % 360f
        val c = v * s
        val x = c * (1f - abs(((nextH / 60f) % 2f) - 1f))
        val m = v - c
        val (rr, gg, bb) = when {
            nextH < 60f -> Triple(c, x, 0f)
            nextH < 120f -> Triple(x, c, 0f)
            nextH < 180f -> Triple(0f, c, x)
            nextH < 240f -> Triple(0f, x, c)
            nextH < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val outR = ((rr + m) * 255f).roundToInt().coerceIn(0, 255)
        val outG = ((gg + m) * 255f).roundToInt().coerceIn(0, 255)
        val outB = ((bb + m) * 255f).roundToInt().coerceIn(0, 255)
        return (argb and (0xFF shl 24)) or (outR shl 16) or (outG shl 8) or outB
    }

    fun shiftHueHex(hex: String, deltaHueDeg: Float): String {
        val clean = hex.trim().removePrefix("#")
        val parsed = clean.toLongOrNull(16) ?: return hex
        val rgb = (parsed and 0xFFFFFFL).toInt()
        val shifted = shiftHueArgb((0xFF shl 24) or rgb, deltaHueDeg)
        return argbToHex(shifted)
    }

    fun sampleSphereArgb(
        nx: Float,
        ny: Float,
        shadowArgb: Int,
        baseArgb: Int,
        lightArgb: Int,
        lightBalance: Float = 0.50f,
        bounceArgb: Int = DEFAULT_BOUNCE_ARGB
    ): Int {
        val safeNx = if (nx.isFinite()) nx else 0f
        val safeNy = if (ny.isFinite()) ny else 0f
        val r2 = safeNx * safeNx + safeNy * safeNy
        val clampedNx: Float
        val clampedNy: Float
        val nz: Float
        if (r2 >= 1f) {
            val inv = 1f / sqrt(r2.coerceAtLeast(1e-6f))
            clampedNx = safeNx * inv * 0.998f
            clampedNy = safeNy * inv * 0.998f
            nz = sqrt((1f - clampedNx * clampedNx - clampedNy * clampedNy).coerceAtLeast(0f))
        } else {
            clampedNx = safeNx
            clampedNy = safeNy
            nz = sqrt((1f - r2).coerceAtLeast(0f))
        }

        // Balance adjusts both light elevation/wrap and specular warmth around an upper-right key light
        val b = if (lightBalance.isFinite()) lightBalance.coerceIn(0f, 1f) else 0.50f
        val azimuth = -0.78f + (b - 0.5f) * 0.16f // upper-right
        val lxRaw = cos(azimuth) * 0.70f
        val lyRaw = sin(azimuth) * 0.70f
        val lzRaw = 0.62f + b * 0.34f
        val lLen = sqrt(lxRaw * lxRaw + lyRaw * lyRaw + lzRaw * lzRaw).coerceAtLeast(1e-5f)
        val lx = lxRaw / lLen
        val ly = lyRaw / lLen
        val lz = lzRaw / lLen

        val ndotl = (clampedNx * lx + clampedNy * ly + nz * lz).coerceIn(-1f, 1f)
        // Soft wrapped diffuse mapped to [0..1] with generous lit midtone region
        val wrapShift = (b - 0.50f) * 0.58f
        val diffuse = smoothstep(-0.68f - wrapShift * 0.5f, 0.88f - wrapShift * 0.32f, ndotl)

        // Blend shadow->base in soft gamma space (1.6) so transitions stay vibrant without dark midtone dips
        val sr = toSoftLinear((shadowArgb shr 16) and 0xFF)
        val sg = toSoftLinear((shadowArgb shr 8) and 0xFF)
        val sb = toSoftLinear(shadowArgb and 0xFF)

        val br = toSoftLinear((baseArgb shr 16) and 0xFF)
        val bg = toSoftLinear((baseArgb shr 8) and 0xFF)
        val bb = toSoftLinear(baseArgb and 0xFF)

        val lr = toSoftLinear((lightArgb shr 16) and 0xFF)
        val lg = toSoftLinear((lightArgb shr 8) and 0xFF)
        val lb = toSoftLinear(lightArgb and 0xFF)

        val bcr = toSoftLinear((bounceArgb shr 16) and 0xFF)
        val bcg = toSoftLinear((bounceArgb shr 8) and 0xFF)
        val bcb = toSoftLinear(bounceArgb and 0xFF)

        // Lower pivot gives a wider, brighter, silkier transition between base and light
        val pivot = (0.40f - (b - 0.50f) * 0.22f).coerceIn(0.20f, 0.64f)
        var rr: Float
        var gg: Float
        var bl: Float
        if (diffuse < pivot) {
            val t = smoothstep(0f, 1f, (diffuse / pivot).coerceIn(0f, 1f))
            rr = lerp(sr, br, t)
            gg = lerp(sg, bg, t)
            bl = lerp(sb, bb, t)
            // Rich core shadow band right behind the terminator before bounce light lifts the rim.
            // Clamp sin(...) >= 0f because PI.toFloat() slightly exceeds pi (sin(PI.toFloat()) < 0 -> NaN in pow!).
            val sinCore = max(0f, sin(t * kotlin.math.PI.toFloat()))
            val coreBand = sinCore.pow(0.85f) * (1f - t * 0.55f)
            val occStrength = (0.28f - b * 0.14f).coerceIn(0.08f, 0.32f)
            val invT = (1f - t).coerceIn(0f, 1f)
            val occFactor = (1f - coreBand * occStrength - invT.pow(2.0f) * 0.18f).coerceIn(0.42f, 1f)
            rr *= occFactor
            gg *= occFactor
            bl *= occFactor
        } else {
            // Smooth luminous ramp from base -> full light color with mild convex curve so it doesn't feel dark
            val rawT = ((diffuse - pivot) / (1f - pivot).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
            val t = rawT.coerceAtLeast(0f).pow(0.76f)
            val eased = lerp(t, smoothstep(0f, 1f, rawT), 0.35f)
            rr = lerp(br, lr, eased)
            gg = lerp(bg, lg, eased)
            bl = lerp(bb, lb, eased)
            // Preserve luminous lift right across the mid-light zone
            val midLift = max(0f, sin(rawT * kotlin.math.PI.toFloat())) * (0.09f + b * 0.06f)
            rr = (rr + (lr * 0.35f + 0.12f) * midLift).coerceAtMost(1f)
            gg = (gg + (lg * 0.35f + 0.12f) * midLift).coerceAtMost(1f)
            bl = (bl + (lb * 0.35f + 0.12f) * midLift).coerceAtMost(1f)
        }

        // Reflected bounce light on the underside/rim opposite the key light (classic painting sphere!)
        val bounceDot = (clampedNx * (-lx * 0.92f) + clampedNy * (-ly * 0.92f + 0.32f) + nz * 0.14f).coerceIn(0f, 1f)
        val fresnel = (1f - nz).coerceIn(0f, 1f).pow(1.15f)
        val shadowMask = (1f - smoothstep(0.10f, 0.55f, diffuse)).coerceIn(0f, 1f)
        val bounceStrength = (bounceDot.pow(1.35f) * (0.42f + 0.58f * fresnel) * shadowMask * (0.72f + b * 0.18f))
            .coerceIn(0f, 0.78f)
        rr = lerp(rr, bcr, bounceStrength)
        gg = lerp(gg, bcg, bounceStrength)
        bl = lerp(bl, bcb, bounceStrength)

        // Soft velvety Blinn-Phong specular highlight tinted toward light color & soft white
        val hxRaw = lx
        val hyRaw = ly
        val hzRaw = lz + 1f
        val hLen = sqrt(hxRaw * hxRaw + hyRaw * hyRaw + hzRaw * hzRaw).coerceAtLeast(1e-5f)
        val ndoth = (clampedNx * (hxRaw / hLen) + clampedNy * (hyRaw / hLen) + nz * (hzRaw / hLen)).coerceIn(0f, 1f)
        val broadBloom = ndoth.pow(3.2f) * (0.30f + b * 0.24f)
        val crispSpec = ndoth.pow(13f) * (0.14f + b * 0.16f)
        val specR = lerp(lr, 1f, 0.46f)
        val specG = lerp(lg, 1f, 0.46f)
        val specB = lerp(lb, 1f, 0.46f)
        rr = lerp(rr, specR, (broadBloom * 0.58f + crispSpec).coerceIn(0f, 0.80f))
        gg = lerp(gg, specG, (broadBloom * 0.58f + crispSpec).coerceIn(0f, 0.80f))
        bl = lerp(bl, specB, (broadBloom * 0.58f + crispSpec).coerceIn(0f, 0.80f))

        // Gentle grazing rim darkening only where bounce light isn't illuminating the edge
        val rimShade = 1f - (1f - nz).coerceIn(0f, 1f).pow(3.2f) * 0.16f * (1f - diffuse * 0.65f) * (1f - bounceStrength * 0.8f)
        val outR = fromSoftLinear((rr * rimShade).coerceIn(0f, 1f))
        val outG = fromSoftLinear((gg * rimShade).coerceIn(0f, 1f))
        val outB = fromSoftLinear((bl * rimShade).coerceIn(0f, 1f))
        return (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
    }

    /**
     * Builds a clean, artist-friendly 12-swatch palette (2 symmetric rows × 6 columns):
     * - Row 1 (Main Value Ramp, brightest → darkest):
     *   [Specular Highlight, Key Light (exact), Mid-Light, Base (exact), Mid-Shadow, Core Shadow (exact)]
     * - Row 2 (Halftones, Occlusion & Bounce Light):
     *   [Soft Specular, Upper Halftone, Lower Halftone, Deep Occlusion, Shadow→Bounce, Bounce Light (exact)]
     */
    fun buildSpherePalette(
        shadowArgb: Int,
        baseArgb: Int,
        lightArgb: Int,
        bounceArgb: Int = DEFAULT_BOUNCE_ARGB,
        lightBalance: Float = 0.50f
    ): List<String> {
        val b = if (lightBalance.isFinite()) lightBalance.coerceIn(0f, 1f) else 0.50f
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()

        val specMix = (0.34f + b * 0.22f).coerceIn(0.24f, 0.60f)
        val specularHighlight = blendSoftLinear(lightArgb, white, specMix)
        val midLight = blendSoftLinear(baseArgb, lightArgb, (0.56f + (b - 0.5f) * 0.22f).coerceIn(0.35f, 0.78f))
        val midShadow = blendSoftLinear(shadowArgb, baseArgb, (0.52f + (b - 0.5f) * 0.20f).coerceIn(0.30f, 0.74f))

        val softSpecular = blendSoftLinear(lightArgb, specularHighlight, 0.48f)
        val upperHalftone = blendSoftLinear(baseArgb, lightArgb, (0.28f + (b - 0.5f) * 0.16f).coerceIn(0.14f, 0.48f))
        val lowerHalftone = blendSoftLinear(shadowArgb, baseArgb, (0.76f + (b - 0.5f) * 0.12f).coerceIn(0.60f, 0.88f))
        val occAmount = (0.28f - b * 0.12f).coerceIn(0.12f, 0.34f)
        val deepOcclusion = blendSoftLinear(shadowArgb, black, occAmount)
        val shadowToBounce = blendSoftLinear(shadowArgb, bounceArgb, 0.50f)

        return listOf(
            // Row 1: Main value ramp (bright -> dark)
            argbToHex(specularHighlight),
            argbToHex(lightArgb),
            argbToHex(midLight),
            argbToHex(baseArgb),
            argbToHex(midShadow),
            argbToHex(shadowArgb),
            // Row 2: Nuanced halftones, deep occlusion & bounce rim
            argbToHex(softSpecular),
            argbToHex(upperHalftone),
            argbToHex(lowerHalftone),
            argbToHex(deepOcclusion),
            argbToHex(shadowToBounce),
            argbToHex(bounceArgb)
        )
    }

    /** Backwards-compatible alias delegating to the organized 12-swatch sphere palette. */
    fun buildSpherePalette30(
        shadowArgb: Int,
        baseArgb: Int,
        lightArgb: Int,
        bounceArgb: Int = DEFAULT_BOUNCE_ARGB,
        lightBalance: Float = 0.50f
    ): List<String> = buildSpherePalette(shadowArgb, baseArgb, lightArgb, bounceArgb, lightBalance)

    fun buildSphereRampHexes(
        shadowArgb: Int,
        baseArgb: Int,
        lightArgb: Int,
        lightBalance: Float,
        sampledArgb: Int,
        bounceArgb: Int = DEFAULT_BOUNCE_ARGB
    ): List<String> {
        val deepShadow = sampleSphereArgb(-0.56f, 0.48f, shadowArgb, baseArgb, lightArgb, lightBalance, bounceArgb)
        val midShadow = sampleSphereArgb(-0.26f, 0.26f, shadowArgb, baseArgb, lightArgb, lightBalance, bounceArgb)
        val midTone = sampleSphereArgb(0.06f, -0.06f, shadowArgb, baseArgb, lightArgb, lightBalance, bounceArgb)
        val warmLight = sampleSphereArgb(0.32f, -0.34f, shadowArgb, baseArgb, lightArgb, lightBalance, bounceArgb)
        val highlight = sampleSphereArgb(0.50f, -0.52f, shadowArgb, baseArgb, lightArgb, lightBalance, bounceArgb)
        return listOf(
            argbToHex(bounceArgb),
            argbToHex(shadowArgb),
            argbToHex(deepShadow),
            argbToHex(midShadow),
            argbToHex(baseArgb),
            argbToHex(midTone),
            argbToHex(sampledArgb),
            argbToHex(warmLight),
            argbToHex(lightArgb),
            argbToHex(highlight)
        ).distinct()
    }

    fun argbToHex(argb: Int): String =
        String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

    private fun parseHexOrNull(hex: String): Int? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return null
        val parsed = clean.toLongOrNull(16) ?: return null
        return (0xFF shl 24) or (parsed and 0xFFFFFFL).toInt()
    }

    private fun normalizeHexOrDefault(hex: String, fallback: String): String =
        parseHexOrNull(hex)?.let(::argbToHex) ?: fallback

    private fun perceptualLuma(argb: Int): Float {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun blendSoftLinear(aArgb: Int, bArgb: Int, t: Float): Int {
        val f = if (t.isFinite()) t.coerceIn(0f, 1f) else 0f
        val ar = toSoftLinear((aArgb shr 16) and 0xFF)
        val ag = toSoftLinear((aArgb shr 8) and 0xFF)
        val ab = toSoftLinear(aArgb and 0xFF)
        val br = toSoftLinear((bArgb shr 16) and 0xFF)
        val bg = toSoftLinear((bArgb shr 8) and 0xFF)
        val bb = toSoftLinear(bArgb and 0xFF)
        val outR = fromSoftLinear(lerp(ar, br, f))
        val outG = fromSoftLinear(lerp(ag, bg, f))
        val outB = fromSoftLinear(lerp(ab, bb, f))
        return (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
    }

    private fun toSoftLinear(channel: Int): Float =
        TO_SOFT_LINEAR_LUT[channel.coerceIn(0, 255)]

    private fun fromSoftLinear(linear: Float): Int {
        val safe = if (linear.isFinite()) linear.coerceIn(0f, 1f) else 0f
        return FROM_SOFT_LINEAR_LUT[(safe * FROM_LUT_SIZE).toInt().coerceIn(0, FROM_LUT_SIZE)]
    }

    /**
     * Renders an anti-aliased ARGB_8888 pixel buffer of the shaded 3D sphere at [sizePx].
     * Uses gamma LUTs and cached per-pixel shading coefficients so color/hue sliders update in real time.
     */
    fun renderSpherePixels(
        sizePx: Int,
        shadowArgb: Int,
        baseArgb: Int,
        lightArgb: Int,
        bounceArgb: Int,
        lightBalance: Float,
        outPixels: IntArray? = null
    ): IntArray {
        val safeSize = sizePx.coerceIn(64, 800)
        val safeBalance = if (lightBalance.isFinite()) lightBalance.coerceIn(0f, 1f) else 0.50f
        val geom = getOrBuildGeometry(safeSize, safeBalance)
        val needed = safeSize * safeSize
        val pixels = if (outPixels != null && outPixels.size == needed) outPixels else IntArray(needed)

        val sr = TO_SOFT_LINEAR_LUT[(shadowArgb shr 16) and 0xFF]
        val sg = TO_SOFT_LINEAR_LUT[(shadowArgb shr 8) and 0xFF]
        val sb = TO_SOFT_LINEAR_LUT[shadowArgb and 0xFF]

        val br = TO_SOFT_LINEAR_LUT[(baseArgb shr 16) and 0xFF]
        val bg = TO_SOFT_LINEAR_LUT[(baseArgb shr 8) and 0xFF]
        val bb = TO_SOFT_LINEAR_LUT[baseArgb and 0xFF]

        val lr = TO_SOFT_LINEAR_LUT[(lightArgb shr 16) and 0xFF]
        val lg = TO_SOFT_LINEAR_LUT[(lightArgb shr 8) and 0xFF]
        val lb = TO_SOFT_LINEAR_LUT[lightArgb and 0xFF]

        val bcr = TO_SOFT_LINEAR_LUT[(bounceArgb shr 16) and 0xFF]
        val bcg = TO_SOFT_LINEAR_LUT[(bounceArgb shr 8) and 0xFF]
        val bcb = TO_SOFT_LINEAR_LUT[bounceArgb and 0xFF]

        val specR = lr + (1f - lr) * 0.46f
        val specG = lg + (1f - lg) * 0.46f
        val specB = lb + (1f - lb) * 0.46f

        val idxArr = geom.pixelIndex
        val alphaArr = geom.alphaShifted
        val shadowZoneArr = geom.isShadowZone
        val wShadowArr = geom.wShadow
        val wBaseArr = geom.wBase
        val wLightArr = geom.wLight
        val liftAddArr = geom.liftAdd
        val bounceArr = geom.bounceStrength
        val specArr = geom.specFactor
        val rimArr = geom.rimShade
        val count = geom.activeCount
        val lut = FROM_SOFT_LINEAR_LUT
        val lutMaxF = FROM_LUT_SIZE.toFloat()

        for (i in 0 until count) {
            val wS = wShadowArr[i]
            val wB = wBaseArr[i]
            val wL = wLightArr[i]
            val lAdd = liftAddArr[i]
            var rr: Float
            var gg: Float
            var bl: Float
            if (shadowZoneArr[i]) {
                rr = sr * wS + br * wB
                gg = sg * wS + bg * wB
                bl = sb * wS + bb * wB
            } else {
                rr = (br * wB + lr * wL + lAdd).coerceAtMost(1f)
                gg = (bg * wB + lg * wL + lAdd).coerceAtMost(1f)
                bl = (bb * wB + lb * wL + lAdd).coerceAtMost(1f)
            }

            val bs = bounceArr[i]
            rr += (bcr - rr) * bs
            gg += (bcg - gg) * bs
            bl += (bcb - bl) * bs

            val sf = specArr[i]
            rr += (specR - rr) * sf
            gg += (specG - gg) * sf
            bl += (specB - bl) * sf

            val rim = rimArr[i]
            val rLin = (rr * rim).coerceIn(0f, 1f)
            val gLin = (gg * rim).coerceIn(0f, 1f)
            val bLin = (bl * rim).coerceIn(0f, 1f)

            val outR = lut[(rLin * lutMaxF).toInt()]
            val outG = lut[(gLin * lutMaxF).toInt()]
            val outB = lut[(bLin * lutMaxF).toInt()]
            pixels[idxArr[i]] = alphaArr[i] or (outR shl 16) or (outG shl 8) or outB
        }
        return pixels
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val span = (edge1 - edge0).takeIf { it.isFinite() && it > 1e-5f } ?: 1f
        val safeX = if (x.isFinite()) x else edge0
        val t = ((safeX - edge0) / span).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

private enum class SphereColorSlot { SHADOW, BASE, LIGHT, BOUNCE }

fun renderSphereAndroidBitmap(
    sizePx: Int,
    shadowArgb: Int,
    baseArgb: Int,
    lightArgb: Int,
    bounceArgb: Int,
    lightBalance: Float,
    outBitmap: Bitmap? = null,
    outPixels: IntArray? = null
): Bitmap {
    val safeSize = sizePx.coerceIn(64, 800)
    val pixels = ColorSphere3DEngine.renderSpherePixels(
        sizePx = safeSize,
        shadowArgb = shadowArgb,
        baseArgb = baseArgb,
        lightArgb = lightArgb,
        bounceArgb = bounceArgb,
        lightBalance = lightBalance,
        outPixels = outPixels
    )
    val reusable = outBitmap?.takeIf {
        !it.isRecycled &&
            it.isMutable &&
            it.width == safeSize &&
            it.height == safeSize &&
            it.config == Bitmap.Config.ARGB_8888
    }
    val bmp = reusable ?: Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, safeSize, 0, 0, safeSize, safeSize)
    return bmp
}

private fun renderSphereBitmap(
    sizePx: Int,
    shadowArgb: Int,
    baseArgb: Int,
    lightArgb: Int,
    bounceArgb: Int,
    lightBalance: Float
): ImageBitmap = renderSphereAndroidBitmap(
    sizePx = sizePx,
    shadowArgb = shadowArgb,
    baseArgb = baseArgb,
    lightArgb = lightArgb,
    bounceArgb = bounceArgb,
    lightBalance = lightBalance
).asImageBitmap()

/**
 * Compact shaded 3D sphere thumbnail displayed beside saved sphere palettes in the gallery.
 */
@Composable
fun MiniColorSphereThumbnail(
    spec: ColorSpherePreviewSpec,
    contentDescription: String? = null,
    size: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val thumbPx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceIn(144, 260)
    }
    val shadowArgb = remember(spec.shadowHex) {
        (spec.shadowHex.toComposeColorOrNull() ?: Color(0xFF4E0538)).toArgb()
    }
    val baseArgb = remember(spec.baseHex) {
        (spec.baseHex.toComposeColorOrNull() ?: Color(0xFFAF0624)).toArgb()
    }
    val lightArgb = remember(spec.lightHex) {
        (spec.lightHex.toComposeColorOrNull() ?: Color(0xFFF44D31)).toArgb()
    }
    val bounceArgb = remember(spec.bounceHex) {
        (spec.bounceHex.toComposeColorOrNull() ?: Color(0xFF7D2C5C)).toArgb()
    }
    val qBal = remember(spec.lightBalance) {
        val safe = if (spec.lightBalance.isFinite()) spec.lightBalance.coerceIn(0f, 1f) else 0.50f
        (safe * 50f).roundToInt() / 50f
    }
    var bitmap by remember {
        mutableStateOf(
            renderSphereBitmap(
                sizePx = 128,
                shadowArgb = shadowArgb,
                baseArgb = baseArgb,
                lightArgb = lightArgb,
                bounceArgb = bounceArgb,
                lightBalance = qBal
            )
        )
    }
    LaunchedEffect(thumbPx, shadowArgb, baseArgb, lightArgb, bounceArgb, qBal) {
        bitmap = withContext(Dispatchers.Default) {
            renderSphereBitmap(
                sizePx = thumbPx,
                shadowArgb = shadowArgb,
                baseArgb = baseArgb,
                lightArgb = lightArgb,
                bounceArgb = bounceArgb,
                lightBalance = qBal
            )
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(this.size.width * 0.50f, this.size.height * 0.58f),
                    radius = this.size.minDimension * 0.50f
                )
            )
        }
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.Medium,
            modifier = Modifier
                .fillMaxSize(0.92f)
                .clip(CircleShape)
        )
    }
}

/**
 * Interactive 3D shaded color sphere picker with persisted state:
 * - Drag reticle anywhere on the sphere to sample lighting/shading tones live.
 * - Tap Shadow (moon), Base (droplet), Light (sun), or Bounce light (flare) swatch to customize it inline.
 * - Drag the Hue ("Matiz") slider to shift the entire sphere cohesively.
 * - Drag the light-balance slider to shift light/shadow wrap across the sphere.
 * - Tap the bookmark button to save the active sphere palette displayed above.
 */
@Composable
fun ColorSphere3DPicker(
    state: ColorSphereState,
    onStateChange: (ColorSphereState) -> Unit,
    onSampledColorChanged: (String) -> Unit,
    onSpherePaletteChanged: (List<String>) -> Unit,
    onSaveSpherePalette: () -> Unit,
    modifier: Modifier = Modifier,
    sphereSize: Dp = 264.dp,
    compact: Boolean = false,
    showSphereCanvas: Boolean = true,
    showControls: Boolean = true
) {
    val strings = LocalStudioStrings.current
    var editingSlot by remember { mutableStateOf<SphereColorSlot?>(null) }
    val latestState by rememberUpdatedState(state)
    val latestOnStateChange by rememberUpdatedState(onStateChange)

    val rawShadowColor = remember(state.shadowHex) { state.shadowHex.toComposeColorOrNull() ?: Color(0xFF4E0538) }
    val rawBaseColor = remember(state.baseHex) { state.baseHex.toComposeColorOrNull() ?: Color(0xFFAF0624) }
    val rawLightColor = remember(state.lightHex) { state.lightHex.toComposeColorOrNull() ?: Color(0xFFF44D31) }
    val rawBounceColor = remember(state.bounceHex) { state.bounceHex.toComposeColorOrNull() ?: Color(0xFF7D2C5C) }

    val effShadowArgb = remember(rawShadowColor, state.hueShiftDeg) {
        ColorSphere3DEngine.shiftHueArgb(rawShadowColor.toArgb(), state.hueShiftDeg)
    }
    val effBaseArgb = remember(rawBaseColor, state.hueShiftDeg) {
        ColorSphere3DEngine.shiftHueArgb(rawBaseColor.toArgb(), state.hueShiftDeg)
    }
    val effLightArgb = remember(rawLightColor, state.hueShiftDeg) {
        ColorSphere3DEngine.shiftHueArgb(rawLightColor.toArgb(), state.hueShiftDeg)
    }
    val effBounceArgb = remember(rawBounceColor, state.hueShiftDeg) {
        ColorSphere3DEngine.shiftHueArgb(rawBounceColor.toArgb(), state.hueShiftDeg)
    }

    val shadowColor = Color(effShadowArgb)
    val baseColor = Color(effBaseArgb)
    val lightColor = Color(effLightArgb)
    val bounceColor = Color(effBounceArgb)

    // Render sphere smoothly at crisp preview resolution (up to 520px) with instant cached recoloring
    val density = LocalDensity.current
    val targetSpherePx = remember(sphereSize, density) {
        with(density) { sphereSize.roundToPx() }.coerceIn(360, 520)
    }
    val safeBalance = if (state.lightBalance.isFinite()) state.lightBalance.coerceIn(0f, 1f) else 0.50f
    val quantizedBalance = (safeBalance * 50f).roundToInt() / 50f
    val pingPongBitmaps = remember { arrayOfNulls<Bitmap>(2) }
    val pingPongFastBitmaps = remember { arrayOfNulls<Bitmap>(2) }
    val pixelScratchHolder = remember { arrayOfNulls<IntArray>(2) }
    val pingPongSlot = remember { intArrayOf(0) }

    fun nextRenderedSphereBitmap(px: Int, isFastPreview: Boolean): ImageBitmap {
        val safePx = px.coerceIn(64, 800)
        val pool = if (isFastPreview) pingPongFastBitmaps else pingPongBitmaps
        val slot = pingPongSlot[0]
        pingPongSlot[0] = 1 - slot
        val needed = safePx * safePx
        val scratchIdx = if (isFastPreview) 1 else 0
        val scratch = pixelScratchHolder[scratchIdx]?.takeIf { it.size == needed }
            ?: IntArray(needed).also { pixelScratchHolder[scratchIdx] = it }
        val bmp = renderSphereAndroidBitmap(
            sizePx = safePx,
            shadowArgb = effShadowArgb,
            baseArgb = effBaseArgb,
            lightArgb = effLightArgb,
            bounceArgb = effBounceArgb,
            lightBalance = quantizedBalance,
            outBitmap = pool[slot],
            outPixels = scratch
        )
        pool[slot] = bmp
        return bmp.asImageBitmap()
    }

    var sphereBitmap by remember {
        mutableStateOf(
            nextRenderedSphereBitmap(px = 144, isFastPreview = true)
        )
    }
    LaunchedEffect(targetSpherePx, effShadowArgb, effBaseArgb, effLightArgb, effBounceArgb, quantizedBalance) {
        if (ColorSphere3DEngine.hasCachedGeometry(targetSpherePx, quantizedBalance)) {
            sphereBitmap = withContext(Dispatchers.Default) {
                nextRenderedSphereBitmap(px = targetSpherePx, isFastPreview = false)
            }
        } else {
            val fastPx = (targetSpherePx / 3).coerceIn(136, 176)
            sphereBitmap = withContext(Dispatchers.Default) {
                nextRenderedSphereBitmap(px = fastPx, isFastPreview = true)
            }
            delay(55L)
            sphereBitmap = withContext(Dispatchers.Default) {
                nextRenderedSphereBitmap(px = targetSpherePx, isFastPreview = false)
            }
        }
    }

    val sampledArgb = remember(
        state.reticleNx,
        state.reticleNy,
        effShadowArgb,
        effBaseArgb,
        effLightArgb,
        effBounceArgb,
        safeBalance
    ) {
        ColorSphere3DEngine.sampleSphereArgb(
            nx = state.reticleNx,
            ny = state.reticleNy,
            shadowArgb = effShadowArgb,
            baseArgb = effBaseArgb,
            lightArgb = effLightArgb,
            lightBalance = safeBalance,
            bounceArgb = effBounceArgb
        )
    }
    val sampledColor = Color(sampledArgb)
    val sampledHex = remember(sampledArgb) { ColorSphere3DEngine.argbToHex(sampledArgb) }

    val spherePalette = remember(effShadowArgb, effBaseArgb, effLightArgb, effBounceArgb, quantizedBalance) {
        ColorSphere3DEngine.buildSpherePalette(
            shadowArgb = effShadowArgb,
            baseArgb = effBaseArgb,
            lightArgb = effLightArgb,
            bounceArgb = effBounceArgb,
            lightBalance = quantizedBalance
        )
    }

    val latestOnPalette by rememberUpdatedState(onSpherePaletteChanged)
    LaunchedEffect(spherePalette) {
        latestOnPalette(spherePalette)
    }

    val latestOnSampled by rememberUpdatedState(onSampledColorChanged)
    LaunchedEffect(sampledHex) {
        latestOnSampled(sampledHex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        if (showSphereCanvas) {
        // 1. 3D Shaded Sphere + Draggable White Reticle
        Box(
            modifier = Modifier
                .size(sphereSize)
                .pointerInput(Unit) {
                    fun updateFromOffset(pos: Offset) {
                        val half = minOf(size.width, size.height) * 0.5f
                        if (half <= 1f) return
                        val r = (half - 2f).coerceAtLeast(1f)
                        var nx = (pos.x - size.width * 0.5f) / r
                        var ny = (pos.y - size.height * 0.5f) / r
                        val dist = hypot(nx, ny)
                        if (dist > 0.96f) {
                            val scale = 0.96f / dist
                            nx *= scale
                            ny *= scale
                        }
                        latestOnStateChange(latestState.copy(reticleNx = nx, reticleNy = ny))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        updateFromOffset(down.position)
                        drag(down.id) { change ->
                            change.consume()
                            updateFromOffset(change.position)
                        }
                    }
                }
                .testTag("color_sphere_3d_canvas"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = sphereBitmap,
                contentDescription = strings.colorSphere3dTab,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = minOf(size.width, size.height) * 0.5f - 2f
                val cx = size.width * 0.5f + state.reticleNx * r
                val cy = size.height * 0.5f + state.reticleNy * r
                val ringRadius = (size.minDimension * 0.068f).coerceIn(11.dp.toPx(), 17.dp.toPx())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.36f),
                    radius = ringRadius + 1.4.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = sampledColor,
                    radius = ringRadius - 1.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }
        }
        }

        if (showControls) {
        // 2. Shadow (Moon) · Base (Droplet) · Light (Sun) · Bounce Light (Flare) Swatch Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SphereSlotSwatch(
                icon = Icons.Outlined.DarkMode,
                label = strings.colorSphereShadowLabel,
                color = shadowColor,
                selected = editingSlot == SphereColorSlot.SHADOW,
                onClick = {
                    editingSlot = if (editingSlot == SphereColorSlot.SHADOW) null else SphereColorSlot.SHADOW
                },
                testTag = "sphere_slot_shadow"
            )
            SphereSlotSwatch(
                icon = Icons.Outlined.WaterDrop,
                label = strings.colorSphereBaseLabel,
                color = baseColor,
                selected = editingSlot == SphereColorSlot.BASE,
                onClick = {
                    editingSlot = if (editingSlot == SphereColorSlot.BASE) null else SphereColorSlot.BASE
                },
                testTag = "sphere_slot_base"
            )
            SphereSlotSwatch(
                icon = Icons.Outlined.LightMode,
                label = strings.colorSphereLightLabel,
                color = lightColor,
                selected = editingSlot == SphereColorSlot.LIGHT,
                onClick = {
                    editingSlot = if (editingSlot == SphereColorSlot.LIGHT) null else SphereColorSlot.LIGHT
                },
                testTag = "sphere_slot_light"
            )
            SphereSlotSwatch(
                icon = Icons.Outlined.Flare,
                label = strings.colorSphereBounceLabel,
                color = bounceColor,
                selected = editingSlot == SphereColorSlot.BOUNCE,
                onClick = {
                    editingSlot = if (editingSlot == SphereColorSlot.BOUNCE) null else SphereColorSlot.BOUNCE
                },
                testTag = "sphere_slot_bounce"
            )
        }

        // 3. Inline HSB Editor for the active tapped slot (Shadow / Base / Light / Bounce)
        AnimatedVisibility(visible = editingSlot != null) {
            val slot = editingSlot ?: return@AnimatedVisibility
            val slotTitle = when (slot) {
                SphereColorSlot.SHADOW -> strings.colorSphereShadowLabel
                SphereColorSlot.BASE -> strings.colorSphereBaseLabel
                SphereColorSlot.LIGHT -> strings.colorSphereLightLabel
                SphereColorSlot.BOUNCE -> strings.colorSphereBounceLabel
            }
            val currentEffArgb = when (slot) {
                SphereColorSlot.SHADOW -> effShadowArgb
                SphereColorSlot.BASE -> effBaseArgb
                SphereColorSlot.LIGHT -> effLightArgb
                SphereColorSlot.BOUNCE -> effBounceArgb
            }
            val currentHex = ColorSphere3DEngine.argbToHex(currentEffArgb)
            val hsv = remember(currentEffArgb) {
                FloatArray(3).also { arr ->
                    android.graphics.Color.colorToHSV(currentEffArgb, arr)
                }
            }
            var slotHue by remember(slot, currentEffArgb) { mutableFloatStateOf(hsv[0]) }
            var slotSat by remember(slot, currentEffArgb) { mutableFloatStateOf(hsv[1]) }
            var slotVal by remember(slot, currentEffArgb) { mutableFloatStateOf(hsv[2]) }

            fun commitSlotHsv(h: Float, s: Float, v: Float) {
                slotHue = h
                slotSat = s
                slotVal = v
                val pickedArgb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
                // Store un-shifted raw color so hueShift slider continues working seamlessly
                val rawArgb = ColorSphere3DEngine.shiftHueArgb(pickedArgb, -state.hueShiftDeg)
                val rawHex = ColorSphere3DEngine.argbToHex(rawArgb)
                val updated = when (slot) {
                    SphereColorSlot.SHADOW -> state.copy(shadowHex = rawHex)
                    SphereColorSlot.BASE -> state.copy(baseHex = rawHex)
                    SphereColorSlot.LIGHT -> state.copy(lightHex = rawHex)
                    SphereColorSlot.BOUNCE -> state.copy(bounceHex = rawHex)
                }
                onStateChange(updated)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(currentEffArgb))
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            )
                            Text(
                                text = slotTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = currentHex,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { editingSlot = null },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeBtn,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    SphereGradientSlider(
                        value = slotHue / 360f,
                        onValueChange = { commitSlotHsv((it * 360f).coerceIn(0f, 360f), slotSat, slotVal) },
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        ),
                        label = "H"
                    )
                    SphereGradientSlider(
                        value = slotSat,
                        onValueChange = { commitSlotHsv(slotHue, it.coerceIn(0f, 1f), slotVal) },
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(slotHue, 0f, slotVal))),
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(slotHue, 1f, slotVal)))
                            )
                        ),
                        label = "S"
                    )
                    SphereGradientSlider(
                        value = slotVal,
                        onValueChange = { commitSlotHsv(slotHue, slotSat, it.coerceIn(0f, 1f)) },
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Black,
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(slotHue, slotSat, 1f)))
                            )
                        ),
                        label = "B"
                    )
                }
            }
        }

        // 4. Global Hue Shift ("Matiz") Slider — shifts shadow, base, light & bounce together
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ColorLens,
                contentDescription = strings.colorSphereHueShiftLabel,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF00FFFF),
                                    Color(0xFF0000FF),
                                    Color(0xFFFF00FF),
                                    Color(0xFFFF0000),
                                    Color(0xFFFFFF00),
                                    Color(0xFF00FF00),
                                    Color(0xFF00FFFF)
                                )
                            )
                        )
                        .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )
                Slider(
                    value = state.hueShiftDeg,
                    onValueChange = { onStateChange(state.copy(hueShiftDeg = it)) },
                    valueRange = -180f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_sphere_hue_slider")
                )
            }
            if (abs(state.hueShiftDeg) >= 1f) {
                IconButton(
                    onClick = { onStateChange(state.copy(hueShiftDeg = 0f)) },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("color_sphere_hue_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = strings.colorSphereHueShiftLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // 5. Light Balance Slider + Save Active Top Palette Bookmark Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Slider(
                value = state.lightBalance,
                onValueChange = { onStateChange(state.copy(lightBalance = it)) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("color_sphere_balance_slider")
            )

            Surface(
                onClick = onSaveSpherePalette,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("color_sphere_save_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = strings.savePalette,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(if (compact) 19.dp else 22.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun SphereSlotSwatch(
    icon: ImageVector,
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val ringColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.White.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Box(
            modifier = Modifier
                .size(31.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = ringColor,
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun SphereGradientSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    brush: Brush,
    label: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(width = 14.dp, height = 16.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(brush)
                    .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
            Slider(
                value = value.coerceIn(0f, 1f),
                onValueChange = onValueChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
