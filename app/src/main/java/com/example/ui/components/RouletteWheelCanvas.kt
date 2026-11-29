package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.LocalStudioStrings
import com.example.model.WheelPalette
import com.example.model.contrastingTextColor
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RouletteWheelCanvas(
    words: List<String>,
    sliceColors: List<Color>,
    palette: WheelPalette,
    isSpinning: Boolean,
    spinTriggerCount: Int,
    useAsteriskPointer: Boolean = true,
    onSpinRequested: () -> Unit,
    onSpinStarted: () -> Unit,
    onSpinFinished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val safeWords = remember(words, strings.wordsLabel) {
        if (words.isEmpty()) listOf(strings.wordsLabel) else words
    }
    val resolvedColors = remember(safeWords, sliceColors, palette) {
        safeWords.indices.map { idx ->
            sliceColors.getOrNull(idx) ?: palette.sliceColors[idx % palette.sliceColors.size]
        }
    }

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
    }

    val rotationAnim = remember { Animatable(0f) }
    val clapperAngle = remember { Animatable(0f) }
    var lastHandledTrigger by remember { mutableIntStateOf(0) }
    var lastTickSlice by remember { mutableIntStateOf(0) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "minimalHub")
    val idleHubScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hubBreath"
    )

    val wheelScale by animateFloatAsState(
        targetValue = if (isSpinning) 1.015f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "wheelSpinScale"
    )

    val currentRot = rotationAnim.value
    LaunchedEffect(currentRot, isSpinning, safeWords.size) {
        if (!isSpinning || safeWords.isEmpty()) return@LaunchedEffect
        val sweep = 360f / safeWords.size
        val tickIndex = floor(currentRot / sweep).toInt()
        if (tickIndex != lastTickSlice) {
            lastTickSlice = tickIndex
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            StudioSoundEngine.play(StudioSoundCue.WHEEL_TICK)
            scope.launch {
                clapperAngle.snapTo(-18f)
                clapperAngle.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    LaunchedEffect(spinTriggerCount) {
        if (spinTriggerCount > lastHandledTrigger && safeWords.isNotEmpty()) {
            lastHandledTrigger = spinTriggerCount
            onSpinStarted()
            val n = safeWords.size
            val sweep = 360f / n
            val targetIndex = Random.nextInt(n)
            val jitter = 0.2f + Random.nextFloat() * 0.6f
            val offsetFromTop = (targetIndex + jitter) * sweep
            val targetModAngle = ((360f - offsetFromTop) % 360f + 360f) % 360f

            val currentAngle = rotationAnim.value
            val currentMod = ((currentAngle % 360f) + 360f) % 360f
            val deltaMod = ((targetModAngle - currentMod) + 360f) % 360f
            val extraTurns = (5 + Random.nextInt(3)) * 360f
            val finalTarget = currentAngle + extraTurns + deltaMod

            lastTickSlice = floor(currentAngle / sweep).toInt()

            rotationAnim.animateTo(
                targetValue = finalTarget,
                animationSpec = tween(
                    durationMillis = 4000,
                    easing = CubicBezierEasing(0.10f, 0.88f, 0.18f, 1.0f)
                )
            )

            val restingMod = ((rotationAnim.value % 360f) + 360f) % 360f
            val restingOffsetFromTop = ((360f - restingMod) % 360f + 360f) % 360f
            val resolvedIndex = (floor(restingOffsetFromTop / sweep).toInt()) % n
            val winningWord = safeWords[resolvedIndex]

            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            StudioSoundEngine.play(StudioSoundCue.WHEEL_WIN)
            confettiTrigger++
            onSpinFinished(winningWord)
        }
    }

    val canvasBg = MaterialTheme.colorScheme.background
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant
    val pointerColor = MaterialTheme.colorScheme.onBackground
    val hubBg = MaterialTheme.colorScheme.surface
    val hubAccent = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val wheelSize = min(maxWidth, maxHeight).coerceIn(240.dp, 380.dp)
        val hubSize = (wheelSize * 0.19f).coerceIn(52.dp, 72.dp)

        Box(
            modifier = Modifier
                .size(wheelSize)
                .scale(wheelScale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(1f)
            ) {
                val diameter = size.minDimension
                val center = Offset(size.width / 2f, size.height / 2f)
                val wheelRadius = diameter * 0.44f
                val n = safeWords.size
                val sweep = 360f / n

                // Minimalist hairline outer guide ring
                drawCircle(
                    color = hairlineColor.copy(alpha = 0.7f),
                    radius = wheelRadius + 7.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )

                val sliceTopLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
                val sliceSize = Size(wheelRadius * 2f, wheelRadius * 2f)

                for (i in 0 until n) {
                    val sliceColor = resolvedColors[i]
                    val startAngle = -90f + i * sweep + rotationAnim.value

                    drawArc(
                        color = sliceColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = sliceTopLeft,
                        size = sliceSize
                    )

                    // Crisp minimalist 1.5dp canvas-colored gap divider
                    val rad = startAngle * (PI / 180.0)
                    drawLine(
                        color = canvasBg,
                        start = center,
                        end = Offset(
                            x = center.x + (wheelRadius * cos(rad)).toFloat(),
                            y = center.y + (wheelRadius * sin(rad)).toFloat()
                        ),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Minimalist crisp outer rim border
                drawCircle(
                    color = canvasBg,
                    radius = wheelRadius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Radial minimalist typography with luminance-aware contrast
                val textSizePx = when {
                    n <= 6 -> 13.5.sp.toPx()
                    n <= 12 -> 11.5.sp.toPx()
                    n <= 20 -> 9.5.sp.toPx()
                    else -> 8.sp.toPx()
                }
                val innerTextOffset = wheelRadius * 0.28f
                val maxTextWidth = wheelRadius * 0.62f

                for (i in 0 until n) {
                    val midAngleDeg = -90f + (i + 0.5f) * sweep + rotationAnim.value
                    val textColor = resolvedColors[i].contrastingTextColor()
                    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = textColor.toArgb()
                        textSize = textSizePx
                        this.typeface = typeface
                        textAlign = Paint.Align.LEFT
                    }
                    val ellipsized = TextUtils.ellipsize(
                        safeWords[i],
                        paint,
                        maxTextWidth,
                        TextUtils.TruncateAt.END
                    ).toString()

                    drawContext.canvas.nativeCanvas.apply {
                        save()
                        rotate(midAngleDeg, center.x, center.y)
                        val baselineOffset = (paint.descent() + paint.ascent()) / 2f
                        drawText(
                            ellipsized,
                            center.x + innerTextOffset,
                            center.y - baselineOffset,
                            paint
                        )
                        restore()
                    }
                }

                // Top pointer marker (Erica One asterisk or classic triangle)
                val pivot = Offset(center.x, center.y - wheelRadius - 12.dp.toPx())
                if (useAsteriskPointer) {
                    val markerDiameter = 34.dp.toPx()
                    val markerCy = center.y - wheelRadius - 2.dp.toPx()
                    drawCenteredEricaAsterisk(
                        context = context,
                        cx = center.x,
                        cy = markerCy,
                        diameter = markerDiameter,
                        color = pointerColor,
                        strokeColor = canvasBg,
                        strokeWidthPx = 2.2.dp.toPx(),
                        rotationDeg = 180f + clapperAngle.value * 1.4f
                    )
                } else {
                    rotate(degrees = clapperAngle.value, pivot = pivot) {
                        val pointerWidth = 18.dp.toPx()
                        val pointerHeight = 22.dp.toPx()
                        val pointerPath = Path().apply {
                            moveTo(pivot.x, pivot.y + pointerHeight)
                            lineTo(pivot.x - pointerWidth / 2f, pivot.y)
                            lineTo(pivot.x + pointerWidth / 2f, pivot.y)
                            close()
                        }
                        drawPath(path = pointerPath, color = pointerColor)
                        drawPath(
                            path = pointerPath,
                            color = canvasBg,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // Minimalist flat Procreate-style center hub
            Surface(
                modifier = Modifier
                    .size(hubSize)
                    .scale(if (isSpinning) 0.94f else idleHubScale)
                    .clip(CircleShape)
                    .border(2.dp, canvasBg, CircleShape)
                    .clickable(
                        enabled = !isSpinning,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSpinRequested
                    )
                    .testTag("spin_wheel_button"),
                shape = CircleShape,
                color = if (isSpinning) hubBg else hubAccent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = strings.spinWheelBtn,
                        tint = if (isSpinning) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Subtle minimalist ink-dot confetti burst
            MinimalDotBurstOverlay(
                triggerCount = confettiTrigger,
                colors = resolvedColors,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private data class InkDotParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
private fun MinimalDotBurstOverlay(
    triggerCount: Int,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    var particles by remember { mutableStateOf<List<InkDotParticle>>(emptyList()) }
    val progress = remember { Animatable(0f) }
    var lastPlayed by remember { mutableIntStateOf(0) }

    LaunchedEffect(triggerCount) {
        if (triggerCount > lastPlayed && colors.isNotEmpty()) {
            lastPlayed = triggerCount
            particles = List(24) {
                InkDotParticle(
                    angleRad = Random.nextFloat() * (2f * PI.toFloat()),
                    speed = 0.4f + Random.nextFloat() * 0.55f,
                    radius = 3f + Random.nextFloat() * 4f,
                    color = colors[it % colors.size]
                )
            }
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
            particles = emptyList()
        }
    }

    if (particles.isNotEmpty()) {
        Canvas(modifier = modifier) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxSpread = size.minDimension * 0.46f

            particles.forEach { p ->
                val dist = maxSpread * p.speed * t
                val pos = Offset(
                    x = center.x + cos(p.angleRad) * dist,
                    y = center.y + sin(p.angleRad) * dist
                )
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - 0.3f * t),
                    center = pos
                )
            }
        }
    }
}
