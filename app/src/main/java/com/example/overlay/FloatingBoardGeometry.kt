package com.example.overlay

import kotlin.math.roundToInt

/**
 * Pure-JVM geometry bounds and clamping math for the resizable floating Board overlay.
 */
data class FloatingWindowRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

object FloatingBoardGeometry {
    const val MIN_WIDTH_DP = 180f
    const val MIN_HEIGHT_DP = 160f
    const val WINDOW_SHADOW_PAD_DP = 8f
    const val BUBBLE_SIZE_DP = 70f
    const val BUBBLE_SHADOW_PAD_DP = 10f
    const val UNLOCK_PILL_SIZE_DP = 58f
    const val UNLOCK_PILL_SHADOW_PAD_DP = 10f
    const val DEFAULT_OPACITY = 1.0f
    const val MIN_OPACITY = 0.25f

    fun defaultWindowRect(
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(320)
        val safeH = screenHeightPx.coerceAtLeast(320)
        val safeTop = minTopPx.coerceAtLeast(0)
        val availH = (safeH - safeTop).coerceAtLeast(200)
        val isLandscape = safeW > safeH
        val targetW = if (isLandscape) {
            (safeW * 0.44f).roundToInt()
        } else {
            (safeW * 0.76f).roundToInt()
        }
        val targetH = if (isLandscape) {
            (availH * 0.68f).roundToInt()
        } else {
            (availH * 0.46f).roundToInt()
        }
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost((safeW * 0.92f).roundToInt())
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost((availH * 0.90f).roundToInt())
        val maxDefaultW = (440f * density).roundToInt().coerceAtLeast(minW)
        val maxDefaultH = (480f * density).roundToInt().coerceAtLeast(minH)
        val w = targetW.coerceIn(minW, minOf(maxDefaultW, (safeW * 0.94f).roundToInt()))
        val h = targetH.coerceIn(minH, minOf(maxDefaultH, (availH * 0.90f).roundToInt()))
        val marginX = (28f * density).roundToInt()
        val marginTop = maxOf((48f * density).roundToInt(), safeTop + (8f * density).roundToInt())
        val x = if (isLandscape) {
            (safeW - w - marginX).coerceAtLeast(0)
        } else {
            ((safeW - w) / 2).coerceAtLeast(0)
        }
        val maxY = (safeH - h).coerceAtLeast(safeTop)
        val y = marginTop.coerceIn(safeTop, maxY)
        return FloatingWindowRect(x = x, y = y, width = w, height = h)
    }

    fun clampWindowRect(
        rect: FloatingWindowRect,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minY = if (safeTop > 0) safeTop else -bleed
        val availH = (safeH - minY).coerceAtLeast(160)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = if (safeTop > 0) {
            (availH + bleed).coerceAtLeast(160)
        } else {
            ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        }
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val w = rect.width.coerceIn(minW, maxW)
        val h = rect.height.coerceIn(minH, maxH)
        // Keep top edge strictly at or below safeTop (status bar / cutout) so it is never trapped
        val minX = -bleed
        val maxX = (safeW - w + bleed).coerceAtLeast(minX)
        val maxY = (safeH - h + bleed).coerceAtLeast(minY)
        val x = rect.x.coerceIn(minX, maxX)
        val y = rect.y.coerceIn(minY, maxY)
        return FloatingWindowRect(x = x, y = y, width = w, height = h)
    }

    fun resizeFromBottomEnd(
        startRect: FloatingWindowRect,
        deltaRawX: Float,
        deltaRawY: Float,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minY = if (safeTop > 0) safeTop else -bleed
        val clampedStartY = startRect.y.coerceAtLeast(minY)
        val availH = (safeH - minY).coerceAtLeast(160)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = if (safeTop > 0) {
            (availH + bleed).coerceAtLeast(160)
        } else {
            ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        }
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val maxWFromX = (safeW + bleed - startRect.x).coerceIn(minW, maxW)
        val maxHFromY = (safeH + bleed - clampedStartY).coerceIn(minH, maxH)
        val nextW = (startRect.width + deltaRawX.roundToInt()).coerceIn(minW, maxWFromX)
        val nextH = (startRect.height + deltaRawY.roundToInt()).coerceIn(minH, maxHFromY)
        return startRect.copy(y = clampedStartY, width = nextW, height = nextH)
    }

    fun resizeFromBottomStart(
        startRect: FloatingWindowRect,
        deltaRawX: Float,
        deltaRawY: Float,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minY = if (safeTop > 0) safeTop else -bleed
        val clampedStartY = startRect.y.coerceAtLeast(minY)
        val availH = (safeH - minY).coerceAtLeast(160)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = if (safeTop > 0) {
            (availH + bleed).coerceAtLeast(160)
        } else {
            ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        }
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val rightEdge = startRect.x + startRect.width
        val maxWFromRight = (rightEdge + bleed).coerceIn(minW, maxW)
        val maxHFromY = (safeH + bleed - clampedStartY).coerceIn(minH, maxH)
        val nextW = (startRect.width - deltaRawX.roundToInt()).coerceIn(minW, maxWFromRight)
        val nextX = (rightEdge - nextW).coerceAtLeast(-bleed)
        val nextH = (startRect.height + deltaRawY.roundToInt()).coerceIn(minH, maxHFromY)
        return FloatingWindowRect(x = nextX, y = clampedStartY, width = nextW, height = nextH)
    }

    fun clampPointForBox(
        x: Int,
        y: Int,
        boxWidthPx: Int,
        boxHeightPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): Pair<Int, Int> {
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minX = -bleed
        val minY = if (safeTop > 0) safeTop else -bleed
        val maxX = (screenWidthPx - boxWidthPx + bleed).coerceAtLeast(minX)
        val maxY = (screenHeightPx - boxHeightPx + bleed).coerceAtLeast(minY)
        return x.coerceIn(minX, maxX) to y.coerceIn(minY, maxY)
    }

    fun defaultUnlockPillPosition(
        boardRect: FloatingWindowRect,
        pillSizePx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): Pair<Int, Int> {
        val inset = (4f * density).roundToInt()
        val rawX = boardRect.x + boardRect.width - pillSizePx - inset
        val rawY = boardRect.y + inset
        return clampPointForBox(
            x = rawX,
            y = rawY,
            boxWidthPx = pillSizePx,
            boxHeightPx = pillSizePx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            edgeBleedPx = edgeBleedPx,
            minTopPx = minTopPx
        )
    }

    const val IMAGE_WIN_MIN_WIDTH_DP = 96f
    const val IMAGE_WIN_MIN_HEIGHT_DP = 96f

    fun defaultFloatingImageRect(
        indexOffset: Int,
        aspectRatio: Float,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(320)
        val safeH = screenHeightPx.coerceAtLeast(320)
        val safeTop = minTopPx.coerceAtLeast(0)
        val safeRatio = aspectRatio.takeIf { it.isFinite() && it > 0.05f }?.coerceIn(0.25f, 4.0f) ?: 1f
        val availH = (safeH - safeTop).coerceAtLeast(200)
        val baseWidth = minOf((210f * density).roundToInt(), (safeW * 0.62f).roundToInt())
        var w = baseWidth
        var h = (w / safeRatio).roundToInt()
        val maxAvailH = (availH * 0.65f).roundToInt().coerceAtLeast((IMAGE_WIN_MIN_HEIGHT_DP * density).roundToInt())
        if (h > maxAvailH) {
            h = maxAvailH
            w = (h * safeRatio).roundToInt()
        }
        val stepPx = ((indexOffset % 5) * 26f * density).roundToInt()
        val startX = ((safeW - w) / 2 + stepPx - (24f * density).roundToInt()).coerceAtLeast(0)
        val startY = maxOf(safeTop + (12f * density).roundToInt(), (48f * density).roundToInt()) + stepPx
        return clampFloatingImageRect(
            rect = FloatingWindowRect(x = startX, y = startY, width = w, height = h),
            screenWidthPx = safeW,
            screenHeightPx = safeH,
            density = density,
            edgeBleedPx = edgeBleedPx,
            minTopPx = safeTop
        )
    }

    fun clampFloatingImageRect(
        rect: FloatingWindowRect,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minY = if (safeTop > 0) safeTop else -bleed
        val availH = (safeH - minY).coerceAtLeast(120)
        val maxW = ((safeW * 0.96f).roundToInt() + bleed * 2).coerceAtLeast(120)
        val maxH = if (safeTop > 0) {
            (availH + bleed).coerceAtLeast(120)
        } else {
            ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(120)
        }
        val minW = (IMAGE_WIN_MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (IMAGE_WIN_MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val w = rect.width.coerceIn(minW, maxW)
        val h = rect.height.coerceIn(minH, maxH)
        val minX = -bleed
        val maxX = (safeW - w + bleed).coerceAtLeast(minX)
        val maxY = (safeH - h + bleed).coerceAtLeast(minY)
        return FloatingWindowRect(
            x = rect.x.coerceIn(minX, maxX),
            y = rect.y.coerceIn(minY, maxY),
            width = w,
            height = h
        )
    }

    fun resizeFloatingImageFromCorner(
        startRect: FloatingWindowRect,
        deltaRawX: Float,
        deltaRawY: Float,
        aspectRatio: Float,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val safeTop = minTopPx.coerceAtLeast(0)
        val minY = if (safeTop > 0) safeTop else -bleed
        val clampedStartY = startRect.y.coerceAtLeast(minY)
        val safeRatio = aspectRatio.takeIf { it.isFinite() && it > 0.05f }?.coerceIn(0.25f, 4.0f) ?: 1f

        val availH = (safeH - minY).coerceAtLeast(120)
        val maxWGlobal = ((safeW * 0.96f).roundToInt() + bleed * 2).coerceAtLeast(120)
        val maxHGlobal = if (safeTop > 0) (availH + bleed).coerceAtLeast(120) else ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(120)
        val minW = (IMAGE_WIN_MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxWGlobal)
        val minH = (IMAGE_WIN_MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxHGlobal)
        val maxWFromX = (safeW + bleed - startRect.x).coerceIn(minW, maxWGlobal)
        val maxHFromY = (safeH + bleed - clampedStartY).coerceIn(minH, maxHGlobal)

        val candidateFromX = startRect.width + deltaRawX.roundToInt()
        val candidateFromY = ((startRect.height + deltaRawY.roundToInt()) * safeRatio).roundToInt()
        val chosenW = if (kotlin.math.abs(deltaRawX) >= kotlin.math.abs(deltaRawY * safeRatio)) {
            candidateFromX
        } else {
            candidateFromY
        }

        val maxWByHeight = (maxHFromY * safeRatio).roundToInt().coerceAtLeast(minW)
        val minWByHeight = (minH * safeRatio).roundToInt().coerceAtMost(maxWFromX)
        val effectiveMinW = maxOf(minW, minWByHeight).coerceAtMost(maxWFromX)
        val effectiveMaxW = minOf(maxWFromX, maxWByHeight).coerceAtLeast(effectiveMinW)
        val nextW = chosenW.coerceIn(effectiveMinW, effectiveMaxW)
        val nextH = (nextW / safeRatio).roundToInt().coerceIn(minH, maxHFromY)
        return FloatingWindowRect(x = startRect.x, y = clampedStartY, width = nextW, height = nextH)
    }

    fun normalizeRightAngleDeg(deg: Float): Float {
        if (!deg.isFinite()) return 0f
        val snapped = ((deg / 90f).roundToInt() * 90)
        val mod = ((snapped % 360) + 360) % 360
        return mod.toFloat()
    }

    fun isQuarterTurnRotation(deg: Float): Boolean {
        val norm = normalizeRightAngleDeg(deg).roundToInt()
        return norm == 90 || norm == 270
    }

    fun effectiveImageAspectRatio(aspectRatio: Float, rotationDeg: Float): Float {
        val safeRatio = aspectRatio.takeIf { it.isFinite() && it > 0.05f }?.coerceIn(0.25f, 4.0f) ?: 1f
        return if (isQuarterTurnRotation(rotationDeg)) {
            (1f / safeRatio).coerceIn(0.25f, 4.0f)
        } else {
            safeRatio
        }
    }

    fun rotateFloatingImageRect90(
        rect: FloatingWindowRect,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0,
        minTopPx: Int = 0
    ): FloatingWindowRect {
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val contentW = (rect.width - bleed * 2).coerceAtLeast(1)
        val contentH = (rect.height - bleed * 2).coerceAtLeast(1)
        val nextW = contentH + bleed * 2
        val nextH = contentW + bleed * 2
        val centerX = rect.x + rect.width / 2f
        val centerY = rect.y + rect.height / 2f
        val rawX = (centerX - nextW / 2f).roundToInt()
        val rawY = (centerY - nextH / 2f).roundToInt()
        return clampFloatingImageRect(
            rect = FloatingWindowRect(x = rawX, y = rawY, width = nextW, height = nextH),
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            density = density,
            edgeBleedPx = bleed,
            minTopPx = minTopPx
        )
    }
}
