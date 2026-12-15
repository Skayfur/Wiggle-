package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.max
import kotlin.math.min

/**
 * Extracts and caches the exact "*" glyph path from res/font/erica_one.ttf,
 * normalized so (0, 0) is the true geometric center of its bounding box and
 * max(width, height) == 1f. This guarantees rotation pivots around the visual
 * center of the asterisk rather than an asymmetric font ascender box.
 */
object EricaAsteriskPathCache {
    @Volatile
    private var cachedNormalizedAndroidPath: android.graphics.Path? = null

    fun getNormalizedAndroidPath(context: Context): android.graphics.Path {
        cachedNormalizedAndroidPath?.let { return android.graphics.Path(it) }
        val built = synchronized(this) {
            cachedNormalizedAndroidPath?.let { return@synchronized android.graphics.Path(it) }
            val tf = runCatching { ResourcesCompat.getFont(context, R.font.erica_one) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                textSize = 100f
            }
            val raw = android.graphics.Path()
            paint.getTextPath("*", 0, 1, 0f, 0f, raw)
            val bounds = RectF()
            raw.computeBounds(bounds, true)
            if (bounds.width() > 0.1f && bounds.height() > 0.1f) {
                val scale = 1f / max(bounds.width(), bounds.height())
                val matrix = Matrix().apply {
                    setTranslate(-bounds.centerX(), -bounds.centerY())
                    postScale(scale, scale)
                }
                raw.transform(matrix)
            } else {
                // Safe geometric fallback if font path lookup failed
                raw.reset()
                raw.addCircle(0f, 0f, 0.45f, android.graphics.Path.Direction.CW)
            }
            cachedNormalizedAndroidPath = raw
            android.graphics.Path(raw)
        }
        return built
    }

    fun buildComposePath(
        context: Context,
        cx: Float,
        cy: Float,
        diameter: Float
    ): Path {
        val matrix = Matrix().apply {
            setScale(diameter, diameter)
            postTranslate(cx, cy)
        }
        val out = getNormalizedAndroidPath(context)
        out.transform(matrix)
        return out.asComposePath()
    }

    fun buildAndroidPath(
        context: Context,
        cx: Float,
        cy: Float,
        diameter: Float
    ): android.graphics.Path {
        val matrix = Matrix().apply {
            setScale(diameter, diameter)
            postTranslate(cx, cy)
        }
        val out = getNormalizedAndroidPath(context)
        out.transform(matrix)
        return out
    }
}

@Composable
fun EricaAsteriskIcon(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
    rotationDeg: Float = 0f,
    selected: Boolean = true
) {
    val context = LocalContext.current
    val normalizedPath = remember(context) {
        EricaAsteriskPathCache.getNormalizedAndroidPath(context).asComposePath()
    }
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsMod)
    ) {
        val diameter = min(this.size.width, this.size.height) * if (selected) 0.92f else 0.78f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        withTransform({
            translate(left = cx, top = cy)
            if (rotationDeg != 0f) {
                rotate(degrees = rotationDeg, pivot = Offset.Zero)
            }
            scale(scaleX = diameter, scaleY = diameter, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawPath(path = normalizedPath, color = tint, style = Fill)
            } else {
                drawPath(
                    path = normalizedPath,
                    color = tint.copy(alpha = 0.72f),
                    style = Stroke(width = 1.6f.dp.toPx() / diameter, join = StrokeJoin.Round)
                )
            }
        }
    }
}

fun DrawScope.drawCenteredEricaAsterisk(
    context: Context,
    cx: Float,
    cy: Float,
    diameter: Float,
    color: Color? = null,
    brush: Brush? = null,
    strokeColor: Color? = null,
    strokeBrush: Brush? = null,
    strokeWidthPx: Float = 0f,
    rotationDeg: Float = 0f,
    alpha: Float = 1f
) {
    val path = EricaAsteriskPathCache.buildComposePath(context, cx, cy, diameter)
    rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
        if (brush != null) {
            drawPath(path = path, brush = brush, alpha = alpha, style = Fill)
        } else if (color != null) {
            drawPath(path = path, color = color, alpha = alpha, style = Fill)
        }
        if (strokeWidthPx > 0f) {
            val stroke = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)
            if (strokeBrush != null) {
                drawPath(path = path, brush = strokeBrush, alpha = alpha, style = stroke)
            } else if (strokeColor != null) {
                drawPath(path = path, color = strokeColor, alpha = alpha, style = stroke)
            }
        }
    }
}

object EricaWPathCache {
    @Volatile
    private var cachedNormalizedAndroidPath: android.graphics.Path? = null

    fun getNormalizedAndroidPath(context: Context): android.graphics.Path {
        cachedNormalizedAndroidPath?.let { return android.graphics.Path(it) }
        val built = synchronized(this) {
            cachedNormalizedAndroidPath?.let { return@synchronized android.graphics.Path(it) }
            val tf = runCatching { ResourcesCompat.getFont(context, R.font.erica_one) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                textSize = 100f
            }
            val raw = android.graphics.Path()
            paint.getTextPath("W", 0, 1, 0f, 0f, raw)
            val bounds = RectF()
            raw.computeBounds(bounds, true)
            if (bounds.width() > 0.1f && bounds.height() > 0.1f) {
                val scale = 1f / max(bounds.width(), bounds.height())
                val matrix = Matrix().apply {
                    setTranslate(-bounds.centerX(), -bounds.centerY())
                    postScale(scale, scale)
                }
                raw.transform(matrix)
            } else {
                raw.reset()
                raw.addRect(-0.4f, -0.35f, 0.4f, 0.35f, android.graphics.Path.Direction.CW)
            }
            cachedNormalizedAndroidPath = raw
            android.graphics.Path(raw)
        }
        return built
    }
}

@Composable
fun EricaWIcon(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
    selected: Boolean = true
) {
    val context = LocalContext.current
    val normalizedPath = remember(context) {
        EricaWPathCache.getNormalizedAndroidPath(context).asComposePath()
    }
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsMod)
    ) {
        val diameter = min(this.size.width, this.size.height) * if (selected) 0.94f else 0.80f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        withTransform({
            translate(left = cx, top = cy)
            scale(scaleX = diameter, scaleY = diameter, pivot = Offset.Zero)
        }) {
            if (selected) {
                drawPath(path = normalizedPath, color = tint, style = Fill)
            } else {
                drawPath(
                    path = normalizedPath,
                    color = tint.copy(alpha = 0.72f),
                    style = Stroke(width = 1.6f.dp.toPx() / diameter, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
fun HeaderTranslucentAsteriskWatermark(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.095f,
    animate: Boolean = false
) {
    if (!visible) return
    val context = LocalContext.current
    val normalizedPath = remember(context) {
        EricaAsteriskPathCache.getNormalizedAndroidPath(context).asComposePath()
    }
    val rotationState: State<Float>? = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "header_asterisk_spin")
        infiniteTransition.animateFloat(
            initialValue = -14f,
            targetValue = 346f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "header_asterisk_rotation"
        )
    } else {
        null
    }
    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = rotationState?.value ?: -14f
            transformOrigin = TransformOrigin(0.36f, 0.34f)
        }
    ) {
        val diameter = min(this.size.width, this.size.height) * 0.92f
        val cx = this.size.width * 0.36f
        val cy = this.size.height * 0.34f
        withTransform({
            translate(left = cx, top = cy)
            scale(scaleX = diameter, scaleY = diameter, pivot = Offset.Zero)
        }) {
            drawPath(
                path = normalizedPath,
                color = tint.copy(alpha = alpha.coerceIn(0.02f, 0.25f)),
                style = Fill
            )
        }
    }
}

