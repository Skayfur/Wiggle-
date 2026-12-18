package com.example.overlay

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LocalStudioStrings
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * UI content for an individual independent floating reference image window.
 * Supports smooth whole-image dragging, minimize-to-bubble, soft rounded shadow (no square OS clip),
 * compact Floating-Board-style bottom action dock, inline smooth opacity slider (with zero OS
 * touch-blocking at any opacity), and aspect-preserving corner resize.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FloatingImageWindowContent(
    state: FloatingImageWindowState,
    onGetStartRect: () -> FloatingWindowRect,
    onGetBubblePos: () -> Pair<Int, Int>,
    onMoveTo: (Int, Int) -> Unit,
    onMoveBubbleTo: (Int, Int) -> Unit,
    onResizeBy: (FloatingWindowRect, Float, Float) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onToggleMinimized: () -> Unit,
    onToggleTouchLock: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onRotate90: () -> Unit = {},
    onBringToFront: () -> Unit = {}
) {
    if (state.isMinimized) {
        FloatingImageBubbleContent(
            state = state,
            onGetStartPos = onGetBubblePos,
            onMoveTo = onMoveBubbleTo,
            onExpand = onToggleMinimized,
            onBringToFront = onBringToFront,
            modifier = modifier
        )
        return
    }

    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    var controlsVisible by remember(state.id) { mutableStateOf(true) }
    var showOpacitySlider by remember(state.id) { mutableStateOf(false) }
    var isAdjustingOpacity by remember(state.id) { mutableStateOf(false) }
    var interactionNonce by remember(state.id) { mutableIntStateOf(0) }

    LaunchedEffect(controlsVisible, showOpacitySlider, isAdjustingOpacity, interactionNonce, state.isTouchLocked) {
        if (controlsVisible && !state.isTouchLocked && !isAdjustingOpacity) {
            delay(if (showOpacitySlider) 5500L else 3600L)
            controlsVisible = false
            showOpacitySlider = false
        }
    }

    val latestGetStartRect by rememberUpdatedState(onGetStartRect)
    val latestMoveTo by rememberUpdatedState(onMoveTo)
    val latestResizeBy by rememberUpdatedState(onResizeBy)
    val latestBringToFront by rememberUpdatedState(onBringToFront)

    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var startRectMove by remember { mutableStateOf(state.rect) }
    var totalMoveDist by remember { mutableFloatStateOf(0f) }

    var resizeStartX by remember { mutableFloatStateOf(0f) }
    var resizeStartY by remember { mutableFloatStateOf(0f) }
    var startRectResize by remember { mutableStateOf(state.rect) }

    val grayFilter = remember(state.isGrayscale) {
        if (state.isGrayscale) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    // Visual alpha is rendered in Compose when unlocked so params.alpha stays 1.0f
    // and Android 12+ never blocks touch events even at minimum opacity.
    val contentAlpha = if (state.isTouchLocked) {
        1f
    } else {
        state.opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
    }

    val cornerRadius = 14.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (!state.isTouchLocked) {
                    Modifier.drawSoftRoundedShadow(
                        inset = FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp,
                        cornerRadius = cornerRadius,
                        spread = 7.dp,
                        yOffset = 1.5.dp,
                        baseAlpha = (0.28f * contentAlpha).coerceIn(0.06f, 0.28f)
                    )
                } else {
                    Modifier
                }
            )
            .padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
            .testTag("floating_image_window_${state.id}")
    ) {
        var lastSuccessPainter by remember(state.id, state.filePath) { mutableStateOf<Painter?>(null) }
        val isQuarterTurn = FloatingBoardGeometry.isQuarterTurnRotation(state.rotationDeg)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .graphicsLayer { alpha = contentAlpha }
                .background(Color.Black.copy(alpha = if (state.isTouchLocked) 0.04f else 0.14f))
        ) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!state.isTouchLocked) {
                            Modifier.pointerInteropFilter { event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        dragStartX = event.rawX
                                        dragStartY = event.rawY
                                        startRectMove = latestGetStartRect()
                                        totalMoveDist = 0f
                                        true
                                    }
                                    MotionEvent.ACTION_MOVE -> {
                                        val dx = event.rawX - dragStartX
                                        val dy = event.rawY - dragStartY
                                        totalMoveDist = maxOf(totalMoveDist, hypot(dx, dy))
                                        if (totalMoveDist > touchSlop) {
                                            latestMoveTo(
                                                startRectMove.x + dx.roundToInt(),
                                                startRectMove.y + dy.roundToInt()
                                            )
                                        }
                                        true
                                    }
                                    MotionEvent.ACTION_UP -> {
                                        if (totalMoveDist <= touchSlop) {
                                            val nextVisible = !controlsVisible
                                            controlsVisible = nextVisible
                                            if (!nextVisible) showOpacitySlider = false
                                        }
                                        interactionNonce++
                                        latestBringToFront()
                                        true
                                    }
                                    else -> false
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                AsyncImage(
                    model = remember(context, state.filePath) {
                        ImageRequest.Builder(context)
                            .data(File(state.filePath))
                            .memoryCacheKey(state.filePath)
                            .crossfade(false)
                            .build()
                    },
                    contentDescription = strings.floatingImagesTitle,
                    contentScale = ContentScale.Crop,
                    colorFilter = grayFilter,
                    placeholder = lastSuccessPainter,
                    error = lastSuccessPainter,
                    onSuccess = { lastSuccessPainter = it.painter },
                    modifier = Modifier
                        .then(
                            if (isQuarterTurn) {
                                Modifier.requiredSize(width = maxHeight, height = maxWidth)
                            } else {
                                Modifier.fillMaxSize()
                            }
                        )
                        .graphicsLayer {
                            rotationZ = state.rotationDeg
                            scaleX = if (state.isMirrored) -1f else 1f
                        }
                )
            }

            // Non-blocking selection outline so whole-image dragging keeps working while buttons are shown
            if (controlsVisible && !state.isTouchLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), shape)
                )
            }
        }

        // Top-right corner close button (kept clear of the bottom action dock)
        AnimatedVisibility(
            visible = controlsVisible && !state.isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = strings.closeBtn
                        role = Role.Button
                    }
                    .clickable(onClick = onClose)
                    .testTag("floating_img_close_${state.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Bottom Floating-Board-style compact controls dock + optional inline opacity slider
        AnimatedVisibility(
            visible = controlsVisible && !state.isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 6.dp, end = 30.dp, bottom = 6.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.pointerInput(state.id) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (ev.changes.any { it.changedToUpIgnoreConsumed() } &&
                                ev.changes.none { it.pressed }
                            ) {
                                latestBringToFront()
                            }
                        }
                    }
                }
            ) {
                AnimatedVisibility(visible = showOpacitySlider) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .widthIn(min = 140.dp, max = 220.dp)
                            .testTag("floating_img_opacity_bar_${state.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Opacity,
                                contentDescription = strings.boardFloatingOpacityDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Slider(
                                value = state.opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f),
                                onValueChange = { next ->
                                    isAdjustingOpacity = true
                                    interactionNonce++
                                    onOpacityChange(next)
                                },
                                onValueChangeFinished = {
                                    isAdjustingOpacity = false
                                    interactionNonce++
                                },
                                valueRange = FloatingBoardGeometry.MIN_OPACITY..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp)
                                    .testTag("floating_img_opacity_slider_${state.id}")
                            )
                            val pctStyle = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            )
                            Box(contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = "100%",
                                    style = pctStyle,
                                    color = Color.Transparent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clearAndSetSemantics {}
                                )
                                Text(
                                    text = "${(state.opacity * 100f).roundToInt()}%",
                                    style = pctStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("floating_img_dock_${state.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Flip,
                            contentDescription = strings.cardsMirrorDesc,
                            active = state.isMirrored,
                            onClick = {
                                interactionNonce++
                                onToggleMirror()
                            },
                            testTag = "floating_img_mirror_${state.id}"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Rotate90DegreesCw,
                            contentDescription = strings.cardsRotateDesc,
                            active = FloatingBoardGeometry.normalizeRightAngleDeg(state.rotationDeg) != 0f,
                            onClick = {
                                interactionNonce++
                                onRotate90()
                            },
                            testTag = "floating_img_rotate_${state.id}"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Contrast,
                            contentDescription = strings.cardsGrayscaleDesc,
                            active = state.isGrayscale,
                            onClick = {
                                interactionNonce++
                                onToggleGrayscale()
                            },
                            testTag = "floating_img_grayscale_${state.id}"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Opacity,
                            contentDescription = strings.boardFloatingOpacityDesc,
                            active = showOpacitySlider || state.opacity < 0.99f,
                            onClick = {
                                interactionNonce++
                                showOpacitySlider = !showOpacitySlider
                            },
                            testTag = "floating_img_opacity_${state.id}"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.boardFloatingMinimizeDesc,
                            active = false,
                            onClick = {
                                showOpacitySlider = false
                                onToggleMinimized()
                            },
                            testTag = "floating_img_minimize_${state.id}"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Lock,
                            contentDescription = strings.boardFloatingPassThroughDesc,
                            active = false,
                            onClick = {
                                showOpacitySlider = false
                                onToggleTouchLock()
                            },
                            testTag = "floating_img_lock_${state.id}"
                        )
                    }
                }
            }
        }

        // Compact bottom-right corner resize grip matching Floating Board sizing
        AnimatedVisibility(
            visible = controlsVisible && !state.isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(5.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(22.dp)
                    .pointerInteropFilter { event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                resizeStartX = event.rawX
                                resizeStartY = event.rawY
                                startRectResize = latestGetStartRect()
                                interactionNonce++
                                true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                latestResizeBy(
                                    startRectResize,
                                    event.rawX - resizeStartX,
                                    event.rawY - resizeStartY
                                )
                                true
                            }
                            MotionEvent.ACTION_UP -> {
                                interactionNonce++
                                latestBringToFront()
                                true
                            }
                            else -> false
                        }
                    }
                    .testTag("floating_img_resize_${state.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = strings.boardFloatingResizeDesc,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FloatingImageBubbleContent(
    state: FloatingImageWindowState,
    onGetStartPos: () -> Pair<Int, Int>,
    onMoveTo: (Int, Int) -> Unit,
    onExpand: () -> Unit,
    onBringToFront: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    val latestStart by rememberUpdatedState(onGetStartPos)
    val latestMove by rememberUpdatedState(onMoveTo)
    val latestExpand by rememberUpdatedState(onExpand)
    val latestBringToFront by rememberUpdatedState(onBringToFront)

    var startRawX by remember { mutableFloatStateOf(0f) }
    var startRawY by remember { mutableFloatStateOf(0f) }
    var startWinX by remember { mutableIntStateOf(0) }
    var startWinY by remember { mutableIntStateOf(0) }
    var moved by remember { mutableStateOf(false) }

    val grayFilter = remember(state.isGrayscale) {
        if (state.isGrayscale) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawSoftCircleShadow(
                circleDiameter = 50.dp,
                spread = 8.dp,
                yOffset = 1.5.dp,
                peakAlpha = 0.28f
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(50.dp)
                .semantics {
                    contentDescription = strings.boardFloatingNotifShowBtn
                    role = Role.Button
                }
                .pointerInteropFilter { ev ->
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            val (wx, wy) = latestStart()
                            startRawX = ev.rawX
                            startRawY = ev.rawY
                            startWinX = wx
                            startWinY = wy
                            moved = false
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = ev.rawX - startRawX
                            val dy = ev.rawY - startRawY
                            if (!moved && hypot(dx, dy) > touchSlop) moved = true
                            if (moved) {
                                latestMove(startWinX + dx.roundToInt(), startWinY + dy.roundToInt())
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (!moved) latestExpand()
                            latestBringToFront()
                            true
                        }
                        else -> false
                    }
                }
                .testTag("floating_img_bubble_${state.id}"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary),
            shadowElevation = 0.dp
        ) {
            var bubbleLastPainter by remember(state.id, state.filePath) { mutableStateOf<Painter?>(null) }
            AsyncImage(
                model = remember(context, state.filePath) {
                    ImageRequest.Builder(context)
                        .data(File(state.filePath))
                        .memoryCacheKey(state.filePath)
                        .crossfade(false)
                        .build()
                },
                contentDescription = strings.floatingImagesTitle,
                contentScale = ContentScale.Crop,
                colorFilter = grayFilter,
                placeholder = bubbleLastPainter,
                error = bubbleLastPainter,
                onSuccess = { bubbleLastPainter = it.painter },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .graphicsLayer {
                        rotationZ = state.rotationDeg
                        scaleX = if (state.isMirrored) -1f else 1f
                    }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FloatingImageUnlockPillContent(
    onGetStartPos: () -> Pair<Int, Int>,
    onMoveTo: (Int, Int) -> Unit,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    val latestStart by rememberUpdatedState(onGetStartPos)
    val latestMove by rememberUpdatedState(onMoveTo)
    val latestUnlock by rememberUpdatedState(onUnlock)

    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var startPos by remember { mutableStateOf(0 to 0) }
    var moved by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawSoftCircleShadow(
                circleDiameter = 38.dp,
                spread = 8.dp,
                yOffset = 1.5.dp,
                peakAlpha = 0.26f
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(38.dp)
                .semantics {
                    contentDescription = strings.boardFloatingUnlockTouchDesc
                    role = Role.Button
                }
                .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            dragStartX = event.rawX
                            dragStartY = event.rawY
                            startPos = latestStart()
                            moved = 0f
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.rawX - dragStartX
                            val dy = event.rawY - dragStartY
                            moved = maxOf(moved, hypot(dx, dy))
                            if (moved > touchSlop) {
                                latestMove(startPos.first + dx.roundToInt(), startPos.second + dy.roundToInt())
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (moved <= touchSlop) latestUnlock()
                            true
                        }
                        else -> false
                    }
                }
                .testTag("floating_image_unlock_pill"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
            border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 1f)),
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
