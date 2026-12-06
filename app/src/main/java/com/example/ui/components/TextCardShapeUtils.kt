package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.model.PatternStyleMode
import com.example.model.ShapeFillMode
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.toComposeColorOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class PatternTileSpec(
    val shapeIndex: Int,
    val centerX: Float,
    val centerY: Float,
    val rotationDeg: Float,
    val scaleFactor: Float
)

fun shouldRenderPatternCell(r: Int, c: Int, mode: PatternStyleMode): Boolean {
    return !(mode == PatternStyleMode.CHECKER && ((r + c) and 1) != 0)
}

fun resolvePatternTileSpec(
    r: Int,
    c: Int,
    cellW: Float,
    cellH: Float,
    shiftX: Float,
    shiftY: Float,
    mode: PatternStyleMode,
    legacyStagger: Boolean,
    baseRotationDeg: Float,
    shapeCount: Int
): PatternTileSpec {
    val staggerX = when {
        mode == PatternStyleMode.BRICK || (mode == PatternStyleMode.GRID && legacyStagger) ->
            if ((r and 1) != 0) cellW * 0.5f else 0f
        mode == PatternStyleMode.DIAG_FLIP -> {
            val band = ((r % 3) + 3) % 3
            band * (cellW / 3f)
        }
        else -> 0f
    }
    val waveY = if (mode == PatternStyleMode.WAVE) {
        (sin(c * 0.95) * cellH * 0.24).toFloat()
    } else {
        0f
    }
    val cx = (c + 0.5f) * cellW + staggerX + shiftX
    val cy = (r + 0.5f) * cellH + waveY + shiftY
    val altChecker = ((r + c) and 1) != 0
    val tileRot = when (mode) {
        PatternStyleMode.FLIP_ALT -> if (altChecker) baseRotationDeg + 180f else baseRotationDeg
        PatternStyleMode.ROTATE_90_ALT -> if (altChecker) baseRotationDeg + 90f else baseRotationDeg
        PatternStyleMode.DIAG_FLIP -> if ((c and 1) != 0) baseRotationDeg + 180f else baseRotationDeg
        PatternStyleMode.PINWHEEL_ALT -> baseRotationDeg + (((r and 1) * 2 + (c and 1)) * 90f)
        else -> baseRotationDeg
    }
    val tileScale = when (mode) {
        PatternStyleMode.SCALE_ALT -> if (altChecker) 0.62f else 1.14f
        PatternStyleMode.PINWHEEL_ALT -> if (altChecker) 0.84f else 1.0f
        else -> 1f
    }
    val rawIdx = when {
        shapeCount <= 1 -> 0
        mode == PatternStyleMode.CHECKER -> java.lang.Math.floorDiv(c - r, 2) + r
        mode == PatternStyleMode.PINWHEEL_ALT -> ((r and 1) * 2) + (c and 1)
        else -> r + c
    }
    val shapeIdx = if (shapeCount <= 1) 0 else ((rawIdx % shapeCount) + shapeCount) % shapeCount
    return PatternTileSpec(
        shapeIndex = shapeIdx,
        centerX = cx,
        centerY = cy,
        rotationDeg = tileRot,
        scaleFactor = tileScale
    )
}

fun computeComposeLinearGradient(
    color1: Color,
    color2: Color,
    angleDeg: Float,
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float
): Brush {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val span = (abs(dx) * halfW + abs(dy) * halfH).coerceAtLeast(1f)
    val mid = Color(
        red = (color1.red + color2.red) * 0.5f,
        green = (color1.green + color2.green) * 0.5f,
        blue = (color1.blue + color2.blue) * 0.5f,
        alpha = (color1.alpha + color2.alpha) * 0.5f
    )
    return Brush.linearGradient(
        colors = listOf(color1, mid, color2),
        start = Offset(cx - dx * span, cy - dy * span),
        end = Offset(cx + dx * span, cy + dy * span)
    )
}

fun computeAndroidLinearGradient(
    color1: Int,
    color2: Int,
    angleDeg: Float,
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float
): LinearGradient {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val span = (abs(dx) * halfW + abs(dy) * halfH).coerceAtLeast(1f)
    // 17-stop interpolated ramp prevents visible 8-bit banding on wide gradients
    val stopCount = 17
    val colors = IntArray(stopCount) { idx ->
        val t = idx / (stopCount - 1f)
        ColorUtils.blendARGB(color1, color2, t)
    }
    val positions = FloatArray(stopCount) { idx -> idx / (stopCount - 1f) }
    return LinearGradient(
        cx - dx * span,
        cy - dy * span,
        cx + dx * span,
        cy + dy * span,
        colors,
        positions,
        Shader.TileMode.CLAMP
    )
}

data class ShapeLayerGeometry(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val rotationDeg: Float
)

fun computeShapeLayerGeometry(
    width: Float,
    height: Float,
    layer: TextCardShapeLayer
): ShapeLayerGeometry {
    val cx = width * (0.5f + layer.offsetX.coerceIn(-0.75f, 0.75f))
    val cy = height * (0.5f + layer.offsetY.coerceIn(-0.75f, 0.75f))
    val baseRadius = (min(width, height) * 0.5f) * layer.scale.coerceIn(0.10f, 2.20f)
    val rx = baseRadius * layer.scaleX.coerceIn(0.20f, 2.50f)
    val ry = baseRadius * layer.scaleY.coerceIn(0.20f, 2.50f)
    return ShapeLayerGeometry(cx = cx, cy = cy, rx = rx, ry = ry, rotationDeg = layer.rotationDeg)
}

fun DrawScope.drawTextCardShapeLayer(
    context: Context,
    card: TextCardItem,
    scaleFactor: Float
) {
    val layers = card.resolvedShapeLayers()
    if (layers.isEmpty()) return
    layers.forEach { layer ->
        drawSingleComposeShapeLayer(context, layer, scaleFactor)
    }
}

fun DrawScope.drawSingleComposeShapeLayer(
    context: Context,
    layer: TextCardShapeLayer,
    scaleFactor: Float
) {
    val type = layer.shapeTypeEnum
    if (type == TextCardShapeType.NONE) return

    val baseColor = layer.colorHex.toComposeColorOrNull() ?: Color(0xFFD99B38)
    val gradColor = layer.gradientHex?.toComposeColorOrNull()
    val alpha = layer.alpha.coerceIn(0.05f, 1f)
    val fillMode = layer.fillModeEnum
    val strokePx = (layer.strokeDp * scaleFactor).dp.toPx().coerceAtLeast(0.5f)

    val fillAlpha = if (fillMode == ShapeFillMode.BOTH) alpha * 0.34f else alpha
    val fillCol = baseColor.copy(alpha = fillAlpha)
    val strokeCol = baseColor.copy(alpha = alpha)

    if (!layer.patternEnabled) {
        val geom = computeShapeLayerGeometry(size.width, size.height, layer)
        drawComposeShapeInstance(
            context = context,
            type = type,
            layer = layer,
            cx = geom.cx,
            cy = geom.cy,
            rx = geom.rx,
            ry = geom.ry,
            strokePx = strokePx,
            baseColor = baseColor,
            gradColor = gradColor,
            fillAlpha = fillAlpha,
            alpha = alpha,
            fillCol = fillCol,
            strokeCol = strokeCol,
            fillMode = fillMode
        )
        return
    }

    val cols = layer.patternCols.coerceIn(2, 6)
    val rows = layer.patternRows.coerceIn(2, 6)
    val cellW = size.width / cols.toFloat()
    val cellH = size.height / rows.toFloat()
    val tileBaseR = (min(cellW, cellH) * 0.44f) * layer.scale.coerceIn(0.10f, 2.20f)
    val tileRx = tileBaseR * layer.scaleX.coerceIn(0.20f, 2.50f)
    val tileRy = tileBaseR * layer.scaleY.coerceIn(0.20f, 2.50f)
    val patStrokePx = (strokePx / max(cols, rows).toFloat().coerceAtLeast(2f) * 1.4f).coerceAtLeast(0.4f)
    val shiftX = layer.offsetX.coerceIn(-0.75f, 0.75f) * cellW
    val shiftY = layer.offsetY.coerceIn(-0.75f, 0.75f) * cellH
    val patMode = layer.patternStyleEnum
    val shapePool = layer.resolvedPatternShapes()
    if (shapePool.isEmpty()) return

    for (r in -1..rows) {
        for (c in -1..cols) {
            if (!shouldRenderPatternCell(r, c, patMode)) continue
            val tileSpec = resolvePatternTileSpec(
                r = r,
                c = c,
                cellW = cellW,
                cellH = cellH,
                shiftX = shiftX,
                shiftY = shiftY,
                mode = patMode,
                legacyStagger = layer.patternStagger,
                baseRotationDeg = layer.rotationDeg,
                shapeCount = shapePool.size
            )
            val cy = tileSpec.centerY
            val cx = tileSpec.centerX
            val scaledRx = tileRx * tileSpec.scaleFactor
            val scaledRy = tileRy * tileSpec.scaleFactor
            if (cy + scaledRy < -2f || cy - scaledRy > size.height + 2f) continue
            if (cx + scaledRx < -2f || cx - scaledRx > size.width + 2f) continue
            val tileType = shapePool[tileSpec.shapeIndex]
            drawComposeShapeInstance(
                context = context,
                type = tileType,
                layer = layer,
                rotationOverride = tileSpec.rotationDeg,
                cx = cx,
                cy = cy,
                rx = scaledRx,
                ry = scaledRy,
                strokePx = patStrokePx * tileSpec.scaleFactor.coerceAtLeast(0.5f),
                baseColor = baseColor,
                gradColor = gradColor,
                fillAlpha = fillAlpha,
                alpha = alpha,
                fillCol = fillCol,
                strokeCol = strokeCol,
                fillMode = fillMode
            )
        }
    }
}

private fun DrawScope.drawComposeShapeInstance(
    context: Context,
    type: TextCardShapeType,
    layer: TextCardShapeLayer,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    strokePx: Float,
    baseColor: Color,
    gradColor: Color?,
    fillAlpha: Float,
    alpha: Float,
    fillCol: Color,
    strokeCol: Color,
    fillMode: ShapeFillMode,
    rotationOverride: Float = layer.rotationDeg
) {
    val fillBrush = gradColor?.let { c2 ->
        computeComposeLinearGradient(
            color1 = fillCol,
            color2 = c2.copy(alpha = fillAlpha),
            angleDeg = layer.gradientAngleDeg,
            cx = cx,
            cy = cy,
            halfW = rx,
            halfH = ry
        )
    }
    val strokeBrush = gradColor?.let { c2 ->
        computeComposeLinearGradient(
            color1 = strokeCol,
            color2 = c2.copy(alpha = alpha),
            angleDeg = layer.gradientAngleDeg,
            cx = cx,
            cy = cy,
            halfW = rx,
            halfH = ry
        )
    }

    val cornerRatio = layer.cornerPct.coerceIn(0f, 0.95f)
    val minR = min(rx, ry)
    val pointedCornerPx = if (cornerRatio > 0.005f) minR * cornerRatio * 0.34f else 0f

    rotate(degrees = rotationOverride, pivot = Offset(cx, cy)) {
        val androidPath = buildAndroidShapePath(
            context = context,
            type = type,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            sides = layer.sides,
            cornerPct = layer.cornerPct,
            strokePx = strokePx
        )
        if (androidPath != null) {
            val supportsCornerEffect = type !in listOf(
                TextCardShapeType.CIRCLE,
                TextCardShapeType.ROUNDED_SQUARE,
                TextCardShapeType.PILL,
                TextCardShapeType.HEART,
                TextCardShapeType.CLOUD,
                TextCardShapeType.CRESCENT,
                TextCardShapeType.ARCH,
                TextCardShapeType.SCALLOP,
                TextCardShapeType.RING
            )
            if (pointedCornerPx > 0.5f && supportsCornerEffect) {
                drawRoundedAndroidPathInCompose(
                    drawScope = this,
                    androidPath = androidPath,
                    baseColor = baseColor,
                    gradColor = gradColor,
                    angleDeg = layer.gradientAngleDeg,
                    cx = cx,
                    cy = cy,
                    rx = rx,
                    ry = ry,
                    fillAlpha = fillAlpha,
                    strokeAlpha = alpha,
                    strokePx = strokePx,
                    cornerRadiusPx = pointedCornerPx,
                    fillMode = fillMode
                )
            } else {
                val composePath: Path = androidPath.asComposePath()
                if (fillMode == ShapeFillMode.FILL || fillMode == ShapeFillMode.BOTH) {
                    if (fillBrush != null) {
                        drawPath(path = composePath, brush = fillBrush, style = Fill)
                    } else {
                        drawPath(path = composePath, color = fillCol, style = Fill)
                    }
                }
                if (fillMode == ShapeFillMode.STROKE || fillMode == ShapeFillMode.BOTH) {
                    val strokeStyle = Stroke(width = strokePx, join = StrokeJoin.Round)
                    if (strokeBrush != null) {
                        drawPath(path = composePath, brush = strokeBrush, style = strokeStyle)
                    } else {
                        drawPath(path = composePath, color = strokeCol, style = strokeStyle)
                    }
                }
            }
        }
    }
}

private fun drawRoundedAndroidPathInCompose(
    drawScope: DrawScope,
    androidPath: android.graphics.Path,
    baseColor: Color,
    gradColor: Color?,
    angleDeg: Float,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    fillAlpha: Float,
    strokeAlpha: Float,
    strokePx: Float,
    cornerRadiusPx: Float,
    fillMode: ShapeFillMode
) {
    val nc = drawScope.drawContext.canvas.nativeCanvas
    val cornerEffect = android.graphics.CornerPathEffect(cornerRadiusPx)
    if (fillMode == ShapeFillMode.FILL || fillMode == ShapeFillMode.BOTH) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            style = Paint.Style.FILL
            pathEffect = cornerEffect
            val c1 = baseColor.copy(alpha = fillAlpha).toArgb()
            color = c1
            if (gradColor != null) {
                val c2 = gradColor.copy(alpha = fillAlpha).toArgb()
                shader = computeAndroidLinearGradient(c1, c2, angleDeg, cx, cy, rx, ry)
            }
        }
        nc.drawPath(androidPath, fillPaint)
    }
    if (fillMode == ShapeFillMode.STROKE || fillMode == ShapeFillMode.BOTH) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeJoin = Paint.Join.ROUND
            pathEffect = cornerEffect
            val c1 = baseColor.copy(alpha = strokeAlpha).toArgb()
            color = c1
            if (gradColor != null) {
                val c2 = gradColor.copy(alpha = strokeAlpha).toArgb()
                shader = computeAndroidLinearGradient(c1, c2, angleDeg, cx, cy, rx, ry)
            }
        }
        nc.drawPath(androidPath, strokePaint)
    }
}

fun drawAndroidShapeLayer(
    context: Context,
    canvas: Canvas,
    sizePx: Int,
    card: TextCardItem
) {
    drawAndroidShapeLayer(context, canvas, sizePx, sizePx, card)
}

fun drawAndroidShapeLayer(
    context: Context,
    canvas: Canvas,
    widthPx: Int,
    heightPx: Int,
    card: TextCardItem
) {
    val layers = card.resolvedShapeLayers()
    if (layers.isEmpty()) return
    layers.forEach { layer ->
        drawSingleAndroidShapeLayer(context, canvas, widthPx, heightPx, layer)
    }
}

fun drawSingleAndroidShapeLayer(
    context: Context,
    canvas: Canvas,
    widthPx: Int,
    heightPx: Int,
    layer: TextCardShapeLayer
) {
    val type = layer.shapeTypeEnum
    if (type == TextCardShapeType.NONE) return

    val baseInt = runCatching { android.graphics.Color.parseColor(layer.colorHex) }
        .getOrElse { android.graphics.Color.rgb(217, 155, 56) }
    val gradInt = layer.gradientHex?.let { hex ->
        runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()
    }
    val alpha = layer.alpha.coerceIn(0.05f, 1f)
    val fillMode = layer.fillModeEnum
    val minDim = min(widthPx, heightPx)
    val strokePx = layer.strokeDp * (minDim / 340f)

    if (!layer.patternEnabled) {
        val cx = widthPx * (0.5f + layer.offsetX.coerceIn(-0.75f, 0.75f))
        val cy = heightPx * (0.5f + layer.offsetY.coerceIn(-0.75f, 0.75f))
        val baseRadius = (minDim * 0.5f) * layer.scale.coerceIn(0.10f, 2.20f)
        val rx = baseRadius * layer.scaleX.coerceIn(0.20f, 2.50f)
        val ry = baseRadius * layer.scaleY.coerceIn(0.20f, 2.50f)
        drawAndroidShapeInstance(
            context = context,
            canvas = canvas,
            type = type,
            layer = layer,
            cx = cx,
            cy = cy,
            rx = rx,
            ry = ry,
            strokePx = strokePx,
            baseInt = baseInt,
            gradInt = gradInt,
            alpha = alpha,
            fillMode = fillMode
        )
        return
    }

    val cols = layer.patternCols.coerceIn(2, 6)
    val rows = layer.patternRows.coerceIn(2, 6)
    val cellW = widthPx / cols.toFloat()
    val cellH = heightPx / rows.toFloat()
    val tileBaseR = (min(cellW, cellH) * 0.44f) * layer.scale.coerceIn(0.10f, 2.20f)
    val tileRx = tileBaseR * layer.scaleX.coerceIn(0.20f, 2.50f)
    val tileRy = tileBaseR * layer.scaleY.coerceIn(0.20f, 2.50f)
    val patStrokePx = (strokePx / max(cols, rows).toFloat().coerceAtLeast(2f) * 1.4f).coerceAtLeast(1f)
    val shiftX = layer.offsetX.coerceIn(-0.75f, 0.75f) * cellW
    val shiftY = layer.offsetY.coerceIn(-0.75f, 0.75f) * cellH
    val patMode = layer.patternStyleEnum
    val shapePool = layer.resolvedPatternShapes()
    if (shapePool.isEmpty()) return

    for (r in -1..rows) {
        for (c in -1..cols) {
            if (!shouldRenderPatternCell(r, c, patMode)) continue
            val tileSpec = resolvePatternTileSpec(
                r = r,
                c = c,
                cellW = cellW,
                cellH = cellH,
                shiftX = shiftX,
                shiftY = shiftY,
                mode = patMode,
                legacyStagger = layer.patternStagger,
                baseRotationDeg = layer.rotationDeg,
                shapeCount = shapePool.size
            )
            val cy = tileSpec.centerY
            val cx = tileSpec.centerX
            val scaledRx = tileRx * tileSpec.scaleFactor
            val scaledRy = tileRy * tileSpec.scaleFactor
            if (cy + scaledRy < -2f || cy - scaledRy > heightPx + 2f) continue
            if (cx + scaledRx < -2f || cx - scaledRx > widthPx + 2f) continue
            val tileType = shapePool[tileSpec.shapeIndex]
            drawAndroidShapeInstance(
                context = context,
                canvas = canvas,
                type = tileType,
                layer = layer,
                rotationOverride = tileSpec.rotationDeg,
                cx = cx,
                cy = cy,
                rx = scaledRx,
                ry = scaledRy,
                strokePx = patStrokePx * tileSpec.scaleFactor.coerceAtLeast(0.5f),
                baseInt = baseInt,
                gradInt = gradInt,
                alpha = alpha,
                fillMode = fillMode
            )
        }
    }
}

private fun drawAndroidShapeInstance(
    context: Context,
    canvas: Canvas,
    type: TextCardShapeType,
    layer: TextCardShapeLayer,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    strokePx: Float,
    baseInt: Int,
    gradInt: Int?,
    alpha: Float,
    fillMode: ShapeFillMode,
    rotationOverride: Float = layer.rotationDeg
) {
    val fillAlpha = ((if (fillMode == ShapeFillMode.BOTH) alpha * 0.34f else alpha) * 255f).roundToInt().coerceIn(5, 255)
    val sAlpha = (alpha * 255f).roundToInt().coerceIn(5, 255)

    fun withAlpha(colorInt: Int, alphaByte: Int): Int = android.graphics.Color.argb(
        alphaByte,
        android.graphics.Color.red(colorInt),
        android.graphics.Color.green(colorInt),
        android.graphics.Color.blue(colorInt)
    )

    val cornerRatio = layer.cornerPct.coerceIn(0f, 0.95f)
    val supportsCornerEffect = type !in listOf(
        TextCardShapeType.NONE,
        TextCardShapeType.CIRCLE,
        TextCardShapeType.ROUNDED_SQUARE,
        TextCardShapeType.PILL,
        TextCardShapeType.HEART,
        TextCardShapeType.CLOUD,
        TextCardShapeType.CRESCENT,
        TextCardShapeType.ARCH,
        TextCardShapeType.SCALLOP,
        TextCardShapeType.RING
    )
    val pointedCornerPx = if (cornerRatio > 0.005f && supportsCornerEffect) {
        min(rx, ry) * cornerRatio * 0.34f
    } else {
        0f
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.FILL
        if (pointedCornerPx > 0.5f) {
            pathEffect = android.graphics.CornerPathEffect(pointedCornerPx)
        }
        val c1 = withAlpha(baseInt, fillAlpha)
        color = c1
        if (gradInt != null) {
            shader = computeAndroidLinearGradient(
                color1 = c1,
                color2 = withAlpha(gradInt, fillAlpha),
                angleDeg = layer.gradientAngleDeg,
                cx = cx,
                cy = cy,
                halfW = rx,
                halfH = ry
            )
        }
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeJoin = Paint.Join.ROUND
        if (pointedCornerPx > 0.5f) {
            pathEffect = android.graphics.CornerPathEffect(pointedCornerPx)
        }
        val c1 = withAlpha(baseInt, sAlpha)
        color = c1
        if (gradInt != null) {
            shader = computeAndroidLinearGradient(
                color1 = c1,
                color2 = withAlpha(gradInt, sAlpha),
                angleDeg = layer.gradientAngleDeg,
                cx = cx,
                cy = cy,
                halfW = rx,
                halfH = ry
            )
        }
    }

    val path = buildAndroidShapePath(
        context = context,
        type = type,
        cx = cx,
        cy = cy,
        rx = rx,
        ry = ry,
        sides = layer.sides,
        cornerPct = layer.cornerPct,
        strokePx = strokePx
    ) ?: return

    canvas.save()
    canvas.rotate(rotationOverride, cx, cy)
    if (fillMode == ShapeFillMode.FILL || fillMode == ShapeFillMode.BOTH) {
        canvas.drawPath(path, fillPaint)
    }
    if (fillMode == ShapeFillMode.STROKE || fillMode == ShapeFillMode.BOTH) {
        canvas.drawPath(path, strokePaint)
    }
    canvas.restore()
}

fun buildAndroidShapePath(
    context: Context,
    type: TextCardShapeType,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    sides: Int,
    cornerPct: Float,
    strokePx: Float = 0f
): android.graphics.Path? {
    if (type == TextCardShapeType.NONE) return null
    val path = android.graphics.Path()
    val minR = min(rx, ry)
    when (type) {
        TextCardShapeType.NONE -> return null
        TextCardShapeType.ASTERISK -> {
            val norm = EricaAsteriskPathCache.getNormalizedAndroidPath(context)
            val m = Matrix().apply {
                setScale(rx * 2f, ry * 2f)
                postTranslate(cx, cy)
            }
            norm.transform(m)
            return norm
        }
        TextCardShapeType.CIRCLE -> {
            path.addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), android.graphics.Path.Direction.CW)
        }
        TextCardShapeType.ROUNDED_SQUARE -> {
            val corner = minR * cornerPct.coerceIn(0f, 0.48f) * 2f
            path.addRoundRect(
                RectF(cx - rx, cy - ry, cx + rx, cy + ry),
                corner,
                corner,
                android.graphics.Path.Direction.CW
            )
        }
        TextCardShapeType.PILL -> {
            val h = ry * 2f * (0.42f + cornerPct.coerceIn(0f, 0.5f) * 0.65f)
            val corner = h / 2f
            path.addRoundRect(
                RectF(cx - rx, cy - h / 2f, cx + rx, cy + h / 2f),
                corner,
                corner,
                android.graphics.Path.Direction.CW
            )
        }
        TextCardShapeType.HEART -> {
            val w = rx * 2f
            val h = ry * 2f
            val topY = cy - h * 0.42f
            path.moveTo(cx, cy + h * 0.46f)
            path.cubicTo(
                cx - w * 0.62f, cy + h * 0.14f,
                cx - w * 0.52f, topY - h * 0.08f,
                cx, cy - h * 0.16f
            )
            path.cubicTo(
                cx + w * 0.52f, topY - h * 0.08f,
                cx + w * 0.62f, cy + h * 0.14f,
                cx, cy + h * 0.46f
            )
            path.close()
        }
        TextCardShapeType.CLOUD -> {
            path.addRoundRect(
                RectF(cx - rx * 0.85f, cy - ry * 0.12f, cx + rx * 0.85f, cy + ry * 0.56f),
                ry * 0.34f,
                ry * 0.34f,
                android.graphics.Path.Direction.CW
            )
            val lobes = listOf(
                RectF(cx - rx * 0.64f, cy - ry * 0.44f, cx + rx * 0.06f, cy + ry * 0.28f),
                RectF(cx - rx * 0.20f, cy - ry * 0.62f, cx + rx * 0.54f, cy + ry * 0.22f),
                RectF(cx + rx * 0.22f, cy - ry * 0.32f, cx + rx * 0.90f, cy + ry * 0.38f),
                RectF(cx - rx * 0.92f, cy - ry * 0.24f, cx - rx * 0.24f, cy + ry * 0.44f)
            )
            lobes.forEach { oval ->
                val part = android.graphics.Path().apply {
                    addOval(oval, android.graphics.Path.Direction.CW)
                }
                path.op(part, android.graphics.Path.Op.UNION)
            }
        }
        TextCardShapeType.SPEECH_BUBBLE -> {
            val cr = minR * max(0.18f, cornerPct.coerceIn(0f, 0.42f))
            path.addRoundRect(
                RectF(cx - rx, cy - ry * 0.78f, cx + rx, cy + ry * 0.48f),
                cr,
                cr,
                android.graphics.Path.Direction.CW
            )
            val tail = android.graphics.Path().apply {
                moveTo(cx - rx * 0.36f, cy + ry * 0.44f)
                lineTo(cx - rx * 0.56f, cy + ry * 0.92f)
                lineTo(cx - rx * 0.02f, cy + ry * 0.44f)
                close()
            }
            path.op(tail, android.graphics.Path.Op.UNION)
        }
        TextCardShapeType.CRESCENT -> {
            val outer = android.graphics.Path().apply {
                addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), android.graphics.Path.Direction.CW)
            }
            val inner = android.graphics.Path().apply {
                addOval(
                    RectF(cx - rx * 0.42f, cy - ry * 0.92f, cx + rx * 1.18f, cy + ry * 0.80f),
                    android.graphics.Path.Direction.CW
                )
            }
            outer.op(inner, android.graphics.Path.Op.DIFFERENCE)
            return outer
        }
        TextCardShapeType.ARCH -> {
            val rectTop = RectF(cx - rx, cy - ry, cx + rx, cy + ry * 0.2f)
            path.moveTo(cx - rx, cy + ry)
            path.lineTo(cx - rx, cy - ry * 0.4f)
            path.arcTo(rectTop, 180f, 180f, false)
            path.lineTo(cx + rx, cy + ry)
            path.close()
        }
        TextCardShapeType.SCALLOP -> {
            val lobes = sides.coerceIn(6, 20)
            val innerR = 0.84f - (cornerPct.coerceIn(0f, 0.5f) * 0.24f)
            val pts = lobes * 2
            for (i in 0 until pts) {
                val a1 = -PI / 2.0 + i * (2.0 * PI / pts)
                val a2 = -PI / 2.0 + (i + 1) * (2.0 * PI / pts)
                val aMid = (a1 + a2) * 0.5
                val ctrlFactor = if (i % 2 == 0) 1.08f else innerR * 0.94f
                val ex = cx + rx * (if (i % 2 == 0) innerR else 1f) * cos(a2).toFloat()
                val ey = cy + ry * (if (i % 2 == 0) innerR else 1f) * sin(a2).toFloat()
                if (i == 0) {
                    path.moveTo(
                        cx + rx * cos(a1).toFloat(),
                        cy + ry * sin(a1).toFloat()
                    )
                }
                path.quadTo(
                    cx + rx * ctrlFactor * cos(aMid).toFloat(),
                    cy + ry * ctrlFactor * sin(aMid).toFloat(),
                    ex,
                    ey
                )
            }
            path.close()
        }
        TextCardShapeType.RING -> {
            val thicknessRatio = (0.44f + cornerPct.coerceIn(0f, 0.40f)).coerceIn(0.32f, 0.84f)
            val outer = android.graphics.Path().apply {
                addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), android.graphics.Path.Direction.CW)
            }
            val inner = android.graphics.Path().apply {
                addOval(
                    RectF(cx - rx * thicknessRatio, cy - ry * thicknessRatio, cx + rx * thicknessRatio, cy + ry * thicknessRatio),
                    android.graphics.Path.Direction.CW
                )
            }
            outer.op(inner, android.graphics.Path.Op.DIFFERENCE)
            outer.fillType = android.graphics.Path.FillType.EVEN_ODD
            return outer
        }
        else -> {
            val pts = buildShapePolygonPoints(type, cx, cy, rx, ry, sides)
            if (pts.isEmpty()) return null
            path.moveTo(pts[0].first, pts[0].second)
            for (i in 1 until pts.size) {
                path.lineTo(pts[i].first, pts[i].second)
            }
            path.close()
        }
    }
    return path
}

private fun buildShapePolygonPoints(
    type: TextCardShapeType,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    sides: Int
): List<Pair<Float, Float>> = when (type) {
    TextCardShapeType.DIAMOND -> listOf(
        cx to (cy - ry),
        (cx + rx * 0.88f) to cy,
        cx to (cy + ry),
        (cx - rx * 0.88f) to cy
    )
    TextCardShapeType.TRIANGLE -> regularPolygon(cx, cy, rx, ry, 3, -PI / 2.0)
    TextCardShapeType.PENTAGON -> regularPolygon(cx, cy, rx, ry, 5, -PI / 2.0)
    TextCardShapeType.HEXAGON -> regularPolygon(cx, cy, rx, ry, 6, -PI / 6.0)
    TextCardShapeType.OCTAGON -> regularPolygon(cx, cy, rx, ry, 8, -PI / 8.0)
    TextCardShapeType.POLYGON -> regularPolygon(cx, cy, rx, ry, sides.coerceIn(3, 24), -PI / 2.0)
    TextCardShapeType.STAR -> starPolygon(
        cx = cx,
        cy = cy,
        outerRx = rx,
        outerRy = ry,
        innerRx = rx * 0.44f,
        innerRy = ry * 0.44f,
        points = sides.coerceIn(4, 24)
    )
    TextCardShapeType.BURST -> starPolygon(
        cx = cx,
        cy = cy,
        outerRx = rx,
        outerRy = ry,
        innerRx = rx * 0.72f,
        innerRy = ry * 0.72f,
        points = (sides * 2).coerceIn(8, 36)
    )
    TextCardShapeType.CROSS -> {
        val armX = rx * 0.34f
        val armY = ry * 0.34f
        listOf(
            (cx - armX) to (cy - ry),
            (cx + armX) to (cy - ry),
            (cx + armX) to (cy - armY),
            (cx + rx) to (cy - armY),
            (cx + rx) to (cy + armY),
            (cx + armX) to (cy + armY),
            (cx + armX) to (cy + ry),
            (cx - armX) to (cy + ry),
            (cx - armX) to (cy + armY),
            (cx - rx) to (cy + armY),
            (cx - rx) to (cy - armY),
            (cx - armX) to (cy - armY)
        )
    }
    TextCardShapeType.ARROW -> listOf(
        (cx - rx) to (cy - ry * 0.36f),
        (cx + rx * 0.16f) to (cy - ry * 0.36f),
        (cx + rx * 0.16f) to (cy - ry * 0.82f),
        (cx + rx) to cy,
        (cx + rx * 0.16f) to (cy + ry * 0.82f),
        (cx + rx * 0.16f) to (cy + ry * 0.36f),
        (cx - rx) to (cy + ry * 0.36f)
    )
    TextCardShapeType.LIGHTNING -> listOf(
        (cx + rx * 0.14f) to (cy - ry),
        (cx - rx * 0.56f) to (cy + ry * 0.08f),
        (cx - rx * 0.04f) to (cy + ry * 0.08f),
        (cx - rx * 0.24f) to (cy + ry),
        (cx + rx * 0.58f) to (cy - ry * 0.10f),
        (cx + rx * 0.04f) to (cy - ry * 0.10f)
    )
    TextCardShapeType.TAG -> listOf(
        (cx - rx * 0.92f) to (cy - ry * 0.58f),
        (cx + rx * 0.44f) to (cy - ry * 0.58f),
        (cx + rx) to cy,
        (cx + rx * 0.44f) to (cy + ry * 0.58f),
        (cx - rx * 0.92f) to (cy + ry * 0.58f)
    )
    TextCardShapeType.RIBBON -> listOf(
        (cx - rx) to (cy - ry * 0.46f),
        (cx + rx) to (cy - ry * 0.46f),
        (cx + rx * 0.74f) to cy,
        (cx + rx) to (cy + ry * 0.46f),
        (cx - rx) to (cy + ry * 0.46f),
        (cx - rx * 0.74f) to cy
    )
    else -> emptyList()
}

private fun regularPolygon(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    sides: Int,
    startAngleRad: Double
): List<Pair<Float, Float>> = List(sides) { idx ->
    val angle = startAngleRad + idx * (2.0 * PI / sides)
    (cx + rx * cos(angle).toFloat()) to (cy + ry * sin(angle).toFloat())
}

private fun starPolygon(
    cx: Float,
    cy: Float,
    outerRx: Float,
    outerRy: Float,
    innerRx: Float,
    innerRy: Float,
    points: Int
): List<Pair<Float, Float>> {
    val total = points * 2
    val start = -PI / 2.0
    return List(total) { idx ->
        val ax = if (idx % 2 == 0) outerRx else innerRx
        val ay = if (idx % 2 == 0) outerRy else innerRy
        val angle = start + idx * (2.0 * PI / total)
        (cx + ax * cos(angle).toFloat()) to (cy + ay * sin(angle).toFloat())
    }
}
