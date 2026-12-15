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
        density: Float
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(320)
        val safeH = screenHeightPx.coerceAtLeast(320)
        val isLandscape = safeW > safeH
        val targetW = if (isLandscape) {
            (safeW * 0.44f).roundToInt()
        } else {
            (safeW * 0.76f).roundToInt()
        }
        val targetH = if (isLandscape) {
            (safeH * 0.68f).roundToInt()
        } else {
            (safeH * 0.44f).roundToInt()
        }
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost((safeW * 0.92f).roundToInt())
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost((safeH * 0.90f).roundToInt())
        val maxDefaultW = (440f * density).roundToInt().coerceAtLeast(minW)
        val maxDefaultH = (480f * density).roundToInt().coerceAtLeast(minH)
        val w = targetW.coerceIn(minW, minOf(maxDefaultW, (safeW * 0.94f).roundToInt()))
        val h = targetH.coerceIn(minH, minOf(maxDefaultH, (safeH * 0.88f).roundToInt()))
        val marginX = (28f * density).roundToInt()
        val marginTop = (48f * density).roundToInt()
        val x = if (isLandscape) {
            (safeW - w - marginX).coerceAtLeast(0)
        } else {
            ((safeW - w) / 2).coerceAtLeast(0)
        }
        val y = marginTop.coerceAtMost((safeH - h).coerceAtLeast(0))
        return FloatingWindowRect(x = x, y = y, width = w, height = h)
    }

    fun clampWindowRect(
        rect: FloatingWindowRect,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val w = rect.width.coerceIn(minW, maxW)
        val h = rect.height.coerceIn(minH, maxH)
        // Keep the entire visible floating window inside the screen borders (allowing only transparent shadow bleed)
        val minX = -bleed
        val maxX = (safeW - w + bleed).coerceAtLeast(minX)
        val minY = -bleed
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
        edgeBleedPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val maxWFromX = (safeW + bleed - startRect.x).coerceIn(minW, maxW)
        val maxHFromY = (safeH + bleed - startRect.y).coerceIn(minH, maxH)
        val nextW = (startRect.width + deltaRawX.roundToInt()).coerceIn(minW, maxWFromX)
        val nextH = (startRect.height + deltaRawY.roundToInt()).coerceIn(minH, maxHFromY)
        return startRect.copy(width = nextW, height = nextH)
    }

    fun resizeFromBottomStart(
        startRect: FloatingWindowRect,
        deltaRawX: Float,
        deltaRawY: Float,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float,
        edgeBleedPx: Int = 0
    ): FloatingWindowRect {
        val safeW = screenWidthPx.coerceAtLeast(200)
        val safeH = screenHeightPx.coerceAtLeast(200)
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val maxW = ((safeW * 0.98f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val maxH = ((safeH * 0.94f).roundToInt() + bleed * 2).coerceAtLeast(160)
        val minW = (MIN_WIDTH_DP * density).roundToInt().coerceAtMost(maxW)
        val minH = (MIN_HEIGHT_DP * density).roundToInt().coerceAtMost(maxH)
        val rightEdge = startRect.x + startRect.width
        val maxWFromRight = (rightEdge + bleed).coerceIn(minW, maxW)
        val maxHFromY = (safeH + bleed - startRect.y).coerceIn(minH, maxH)
        val nextW = (startRect.width - deltaRawX.roundToInt()).coerceIn(minW, maxWFromRight)
        val nextX = (rightEdge - nextW).coerceAtLeast(-bleed)
        val nextH = (startRect.height + deltaRawY.roundToInt()).coerceIn(minH, maxHFromY)
        return FloatingWindowRect(x = nextX, y = startRect.y, width = nextW, height = nextH)
    }

    fun clampPointForBox(
        x: Int,
        y: Int,
        boxWidthPx: Int,
        boxHeightPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        edgeBleedPx: Int = 0
    ): Pair<Int, Int> {
        val bleed = edgeBleedPx.coerceAtLeast(0)
        val minX = -bleed
        val minY = -bleed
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
        edgeBleedPx: Int = 0
    ): Pair<Int, Int> {
        val inset = (4f * density).roundToInt()
        val rawX = boardRect.x + boardRect.width - pillSizePx - inset
        val rawY = boardRect.y + inset
        return clampPointForBox(rawX, rawY, pillSizePx, pillSizePx, screenWidthPx, screenHeightPx, edgeBleedPx)
    }
}
