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
 * Each window stays permanently bound to its own image (never swapping positions or pixels with
 * another window), while supporting smooth whole-image & bubble dragging, minimize-to-bubble,
 * soft rounded shadow, compact bottom action dock, inline opacity slider (preserving exact
 * user opacity even when touch-locked), and aspect-preserving corner resize.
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
    onBringToFront: () -> Unit = {},
    sharedPainters: MutableMap<String, Painter>? = null,
    isVisualHidden: Boolean = false,
    onGestureStart: () -> Unit = {},
    onGestureEnd: () -> Unit = {},
    onGetStartRectForId: (String) -> FloatingWindowRect = { onGetStartRect() },
    onGetBubblePosForId: (String) -> Pair<Int, Int> = { onGetBubblePos() },
    onMoveToForId: (String, Int, Int) -> Unit = { _, nx, ny -> onMoveTo(nx, ny) },
    onMoveBubbleToForId: (String, Int, Int) -> Unit = { _, nx, ny -> onMoveBubbleTo(nx, ny) },
    onResizeByForId: (String, FloatingWindowRect, Float, Float) -> Unit = { _, r, dx, dy -> onResizeBy(r, dx, dy) },
    onRotate90ForId: (String) -> Unit = { onRotate90() },
    onToggleMirrorForId: (String) -> Unit = { onToggleMirror() },
    onToggleGrayscaleForId: (String) -> Unit = { onToggleGrayscale() },
    onOpacityChangeForId: (String, Float) -> Unit = { _, next -> onOpacityChange(next) },
    onToggleMinimizedForId: (String) -> Unit = { onToggleMinimized() },
    onToggleTouchLockForId: (String) -> Unit = { onToggleTouchLock() },
    onCloseForId: (String) -> Unit = { onClose() },
    onBringToFrontForId: (String) -> Unit = { onBringToFront() },
    onTapBodyForId: ((String) -> Unit)? = null,
    onControlsChangedForId: ((String, Boolean, Boolean) -> Unit)? = null,
    onSetSlotGestureActive: (Boolean) -> Unit = {}
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }

    var localControlsVisible by remember(state.id) { mutableStateOf(state.controlsVisible) }
    var localShowOpacitySlider by remember(state.id) { mutableStateOf(state.showOpacitySlider) }
    val effectiveControlsVisible = if (onControlsChangedForId != null) state.controlsVisible else localControlsVisible
    val effectiveShowOpacitySlider = if (onControlsChangedForId != null) state.showOpacitySlider else localShowOpacitySlider

    var isAdjustingOpacity by remember(state.id) { mutableStateOf(false) }
    var interactionNonce by remember(state.id) { mutableIntStateOf(0) }

    var activeBodyImageId by remember(state.id) { mutableStateOf<String?>(null) }
    var activeBodyWasBubble by remember(state.id) { mutableStateOf(false) }
    var dragStartX by remember(state.id) { mutableFloatStateOf(0f) }
    var dragStartY by remember(state.id) { mutableFloatStateOf(0f) }
    var startRectMove by remember(state.id) { mutableStateOf(state.rect) }
    var startBubblePos by remember(state.id) { mutableStateOf(0 to 0) }
    var totalMoveDist by remember(state.id) { mutableFloatStateOf(0f) }

    var activeResizeImageId by remember(state.id) { mutableStateOf<String?>(null) }
    var resizeStartX by remember(state.id) { mutableFloatStateOf(0f) }
    var resizeStartY by remember(state.id) { mutableFloatStateOf(0f) }
    var startRectResize by remember(state.id) { mutableStateOf(state.rect) }

    val latestState by rememberUpdatedState(state)
    val latestEffectiveControlsVisible by rememberUpdatedState(effectiveControlsVisible)
    val latestGetStartRect by rememberUpdatedState(onGetStartRectForId)
    val latestGetBubblePos by rememberUpdatedState(onGetBubblePosForId)
    val latestMoveTo by rememberUpdatedState(onMoveToForId)
    val latestMoveBubbleTo by rememberUpdatedState(onMoveBubbleToForId)
    val latestResizeBy by rememberUpdatedState(onResizeByForId)
    val latestRotate90 by rememberUpdatedState(onRotate90ForId)
    val latestToggleMirror by rememberUpdatedState(onToggleMirrorForId)
    val latestToggleGrayscale by rememberUpdatedState(onToggleGrayscaleForId)
    val latestOpacityChange by rememberUpdatedState(onOpacityChangeForId)
    val latestToggleMinimized by rememberUpdatedState(onToggleMinimizedForId)
    val latestToggleTouchLock by rememberUpdatedState(onToggleTouchLockForId)
    val latestClose by rememberUpdatedState(onCloseForId)
    val latestBringToFront by rememberUpdatedState(onBringToFrontForId)
    val latestTapBody by rememberUpdatedState(onTapBodyForId)
    val latestControlsChanged by rememberUpdatedState(onControlsChangedForId)
    val latestGestureStart by rememberUpdatedState(onGestureStart)
    val latestGestureEnd by rememberUpdatedState(onGestureEnd)
    val latestSetSlotGestureActive by rememberUpdatedState(onSetSlotGestureActive)

    fun updateControls(targetId: String, visible: Boolean, slider: Boolean) {
        val external = latestControlsChanged
        if (external != null) {
            external(targetId, visible, slider)
        } else if (targetId == latestState.id) {
            localControlsVisible = visible
            localShowOpacitySlider = slider
        }
    }

    fun handleTapBody(targetId: String) {
        val tapHandler = latestTapBody
        if (tapHandler != null) {
            tapHandler(targetId)
        } else if (targetId == latestState.id) {
            val nextVisible = !localControlsVisible
            localControlsVisible = nextVisible
            if (!nextVisible) localShowOpacitySlider = false
        }
    }

    val isGestureActive = activeBodyImageId != null || activeResizeImageId != null
    LaunchedEffect(
        state.id,
        state.isMinimized,
        effectiveControlsVisible,
        effectiveShowOpacitySlider,
        isAdjustingOpacity,
        isGestureActive,
        interactionNonce,
        state.isTouchLocked
    ) {
        if (!state.isMinimized &&
            effectiveControlsVisible &&
            !state.isTouchLocked &&
            !isAdjustingOpacity &&
            !isGestureActive
        ) {
            delay(if (effectiveShowOpacitySlider) 5500L else 3600L)
            updateControls(state.id, visible = false, slider = false)
        }
    }

    val clampedOpacity = state.opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
    // At <= 80% opacity while touch-locked, WindowManager.LayoutParams.alpha handles opacity so
    // Android 12+ allows pass-through touches. Above 80% (or unlocked), params.alpha stays 1.0f
    // and Compose renders exact opacity directly without FLAG_NOT_TOUCHABLE dimming.
    val contentAlpha = if (FloatingImagesService.shouldUseNotTouchableFlag(clampedOpacity, state.isTouchLocked)) {
        1f
    } else {
        clampedOpacity
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (isVisualHidden) 0f else 1f }
            .testTag("floating_image_window_${state.id}")
    ) {
        // 1. Visual layer (reused identically by the topmost drag proxy)
        FloatingImageVisualLayer(
            state = state,
            controlsVisible = effectiveControlsVisible,
            contentAlpha = contentAlpha,
            sharedPainters = sharedPainters,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Always-attached body/bubble gesture layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (state.isMinimized) {
                        Modifier
                    } else {
                        Modifier.padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
                    }
                )
                .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            val current = latestState
                            if (current.isTouchLocked) return@pointerInteropFilter false
                            val targetId = current.id
                            val isBubble = current.isMinimized
                            activeBodyImageId = targetId
                            activeBodyWasBubble = isBubble
                            dragStartX = event.rawX
                            dragStartY = event.rawY
                            if (isBubble) {
                                startBubblePos = latestGetBubblePos(targetId)
                            } else {
                                startRectMove = latestGetStartRect(targetId)
                            }
                            totalMoveDist = 0f
                            latestSetSlotGestureActive(true)
                            latestGestureStart()
                            interactionNonce++
                            latestBringToFront(targetId)
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val targetId = activeBodyImageId ?: return@pointerInteropFilter false
                            val dx = event.rawX - dragStartX
                            val dy = event.rawY - dragStartY
                            totalMoveDist = maxOf(totalMoveDist, hypot(dx, dy))
                            if (totalMoveDist > touchSlop) {
                                if (activeBodyWasBubble) {
                                    latestMoveBubbleTo(
                                        targetId,
                                        startBubblePos.first + dx.roundToInt(),
                                        startBubblePos.second + dy.roundToInt()
                                    )
                                } else {
                                    latestMoveTo(
                                        targetId,
                                        startRectMove.x + dx.roundToInt(),
                                        startRectMove.y + dy.roundToInt()
                                    )
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            val targetId = activeBodyImageId ?: return@pointerInteropFilter false
                            val wasBubble = activeBodyWasBubble
                            activeBodyImageId = null
                            if (totalMoveDist <= touchSlop) {
                                if (wasBubble) {
                                    latestToggleMinimized(targetId)
                                } else {
                                    handleTapBody(targetId)
                                }
                            } else {
                                interactionNonce++
                            }
                            latestSetSlotGestureActive(false)
                            latestGestureEnd()
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            if (activeBodyImageId != null) {
                                activeBodyImageId = null
                                latestSetSlotGestureActive(false)
                                latestGestureEnd()
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
        )

        // 3. Overlay controls when expanded (close button, compact bottom dock + slider, resize grip)
        if (!state.isMinimized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
            ) {
                val showControls = effectiveControlsVisible && !state.isTouchLocked

                // Top-right corner close button
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    FloatingCloseButtonVisual(
                        contentDescription = strings.closeBtn,
                        modifier = Modifier
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = strings.closeBtn
                                role = Role.Button
                            }
                            .clickable {
                                latestClose(state.id)
                            }
                            .testTag("floating_img_close_${state.id}")
                    )
                }

                // Bottom Floating-Board-style compact controls dock + optional inline opacity slider
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 6.dp, end = 30.dp, bottom = 6.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedVisibility(visible = effectiveShowOpacitySlider) {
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
                                        value = clampedOpacity,
                                        onValueChange = { next ->
                                            isAdjustingOpacity = true
                                            interactionNonce++
                                            latestOpacityChange(state.id, next)
                                        },
                                        onValueChangeFinished = {
                                            isAdjustingOpacity = false
                                            interactionNonce++
                                            latestBringToFront(state.id)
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
                                            text = "${(clampedOpacity * 100f).roundToInt()}%",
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
                                        latestToggleMirror(state.id)
                                        latestBringToFront(state.id)
                                    },
                                    testTag = "floating_img_mirror_${state.id}"
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.Rotate90DegreesCw,
                                    contentDescription = strings.cardsRotateDesc,
                                    active = FloatingBoardGeometry.normalizeRightAngleDeg(state.rotationDeg) != 0f,
                                    onClick = {
                                        interactionNonce++
                                        latestRotate90(state.id)
                                        latestBringToFront(state.id)
                                    },
                                    testTag = "floating_img_rotate_${state.id}"
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.Contrast,
                                    contentDescription = strings.cardsGrayscaleDesc,
                                    active = state.isGrayscale,
                                    onClick = {
                                        interactionNonce++
                                        latestToggleGrayscale(state.id)
                                        latestBringToFront(state.id)
                                    },
                                    testTag = "floating_img_grayscale_${state.id}"
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.Opacity,
                                    contentDescription = strings.boardFloatingOpacityDesc,
                                    active = effectiveShowOpacitySlider || state.opacity < 0.99f,
                                    onClick = {
                                        interactionNonce++
                                        updateControls(
                                            state.id,
                                            visible = true,
                                            slider = !effectiveShowOpacitySlider
                                        )
                                        latestBringToFront(state.id)
                                    },
                                    testTag = "floating_img_opacity_${state.id}"
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = strings.boardFloatingMinimizeDesc,
                                    active = false,
                                    onClick = {
                                        updateControls(state.id, visible = effectiveControlsVisible, slider = false)
                                        latestToggleMinimized(state.id)
                                        latestBringToFront(state.id)
                                    },
                                    testTag = "floating_img_minimize_${state.id}"
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.Lock,
                                    contentDescription = strings.boardFloatingPassThroughDesc,
                                    active = false,
                                    onClick = {
                                        updateControls(state.id, visible = effectiveControlsVisible, slider = false)
                                        latestToggleTouchLock(state.id)
                                    },
                                    testTag = "floating_img_lock_${state.id}"
                                )
                            }
                        }
                    }
                }

                // Bottom-right corner resize grip
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .size(22.dp)
                        .pointerInteropFilter { event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    val current = latestState
                                    if (!latestEffectiveControlsVisible || current.isTouchLocked || current.isMinimized) {
                                        return@pointerInteropFilter false
                                    }
                                    val targetId = current.id
                                    activeResizeImageId = targetId
                                    resizeStartX = event.rawX
                                    resizeStartY = event.rawY
                                    startRectResize = latestGetStartRect(targetId)
                                    latestSetSlotGestureActive(true)
                                    latestGestureStart()
                                    interactionNonce++
                                    latestBringToFront(targetId)
                                    true
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val targetId = activeResizeImageId ?: return@pointerInteropFilter false
                                    latestResizeBy(
                                        targetId,
                                        startRectResize,
                                        event.rawX - resizeStartX,
                                        event.rawY - resizeStartY
                                    )
                                    true
                                }
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    if (activeResizeImageId != null) {
                                        activeResizeImageId = null
                                        interactionNonce++
                                        latestSetSlotGestureActive(false)
                                        latestGestureEnd()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        }
                ) {
                    AnimatedVisibility(
                        visible = showControls,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(22.dp)
                                .testTag("floating_img_resize_${state.id}")
                        ) {
                            FloatingResizeGripIcon()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure non-interactive visual representation of a floating reference image (expanded or bubble),
 * shared by both the real window and the temporary topmost drag proxy so bringing an image to the
 * front on ACTION_DOWN never moves or swaps any other window.
 */
@Composable
fun FloatingImageVisualLayer(
    state: FloatingImageWindowState,
    controlsVisible: Boolean,
    contentAlpha: Float,
    sharedPainters: MutableMap<String, Painter>? = null,
    showStaticControls: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val grayFilter = remember(state.isGrayscale) {
        if (state.isGrayscale) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }
    val cornerRadius = 14.dp
    val shape = RoundedCornerShape(cornerRadius)
    var lastSuccessPainter by remember(state.id, state.filePath) {
        mutableStateOf(sharedPainters?.get(state.filePath))
    }
    val effectivePlaceholder = sharedPainters?.get(state.filePath) ?: lastSuccessPainter

    Box(
        modifier = modifier.then(
            when {
                state.isMinimized -> Modifier.drawSoftCircleShadow(
                    circleDiameter = 50.dp,
                    spread = 8.dp,
                    yOffset = 1.5.dp,
                    peakAlpha = 0.28f
                )
                !state.isTouchLocked -> Modifier.drawSoftRoundedShadow(
                    inset = FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp,
                    cornerRadius = cornerRadius,
                    spread = 7.dp,
                    yOffset = 1.5.dp,
                    baseAlpha = (0.28f * contentAlpha).coerceIn(0.06f, 0.28f)
                )
                else -> Modifier
            }
        )
    ) {
        if (state.isMinimized) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.8.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .semantics {
                            contentDescription = strings.boardFloatingNotifShowBtn
                            role = Role.Button
                        }
                        .testTag("floating_img_bubble_${state.id}")
                ) {
                    AsyncImage(
                        model = remember(context, state.filePath) {
                            ImageRequest.Builder(context)
                                .data(File(state.filePath))
                                .memoryCacheKey(state.filePath)
                                .placeholderMemoryCacheKey(state.filePath)
                                .crossfade(false)
                                .build()
                        },
                        contentDescription = strings.floatingImagesTitle,
                        contentScale = ContentScale.Crop,
                        colorFilter = grayFilter,
                        placeholder = effectivePlaceholder,
                        error = effectivePlaceholder,
                        onSuccess = {
                            sharedPainters?.put(state.filePath, it.painter)
                            lastSuccessPainter = it.painter
                        },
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
        } else {
            val isQuarterTurn = FloatingBoardGeometry.isQuarterTurnRotation(state.rotationDeg)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
                    .clip(shape)
                    .graphicsLayer { alpha = contentAlpha }
                    .background(Color.Black.copy(alpha = if (state.isTouchLocked) 0.04f else 0.14f))
            ) {
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    AsyncImage(
                        model = remember(context, state.filePath) {
                            ImageRequest.Builder(context)
                                .data(File(state.filePath))
                                .memoryCacheKey(state.filePath)
                                .placeholderMemoryCacheKey(state.filePath)
                                .crossfade(false)
                                .build()
                        },
                        contentDescription = strings.floatingImagesTitle,
                        contentScale = ContentScale.Crop,
                        colorFilter = grayFilter,
                        placeholder = effectivePlaceholder,
                        error = effectivePlaceholder,
                        onSuccess = {
                            sharedPainters?.put(state.filePath, it.painter)
                            lastSuccessPainter = it.painter
                        },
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

                if (controlsVisible && !state.isTouchLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), shape)
                    )
                }
            }

            if (showStaticControls && controlsVisible && !state.isTouchLocked) {
                FloatingImageStaticControlsChrome(
                    state = state,
                    clampedOpacity = state.opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f),
                    showOpacitySlider = state.showOpacitySlider,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingCloseButtonVisual(
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.size(22.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun FloatingResizeGripIcon() {
    val strings = LocalStudioStrings.current
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = strings.boardFloatingResizeDesc,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun FloatingImageStaticControlsChrome(
    state: FloatingImageWindowState,
    clampedOpacity: Float,
    showOpacitySlider: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Box(modifier = modifier) {
        FloatingCloseButtonVisual(
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 6.dp, end = 30.dp, bottom = 6.dp)
        ) {
            if (showOpacitySlider) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.widthIn(min = 140.dp, max = 220.dp)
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
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Slider(
                            value = clampedOpacity,
                            onValueChange = {},
                            valueRange = FloatingBoardGeometry.MIN_OPACITY..1f,
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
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
                                text = "${(clampedOpacity * 100f).roundToInt()}%",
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        onClick = {},
                        testTag = "floating_proxy_mirror_${state.id}"
                    )
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.Rotate90DegreesCw,
                        contentDescription = strings.cardsRotateDesc,
                        active = FloatingBoardGeometry.normalizeRightAngleDeg(state.rotationDeg) != 0f,
                        onClick = {},
                        testTag = "floating_proxy_rotate_${state.id}"
                    )
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.Contrast,
                        contentDescription = strings.cardsGrayscaleDesc,
                        active = state.isGrayscale,
                        onClick = {},
                        testTag = "floating_proxy_grayscale_${state.id}"
                    )
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.Opacity,
                        contentDescription = strings.boardFloatingOpacityDesc,
                        active = showOpacitySlider || state.opacity < 0.99f,
                        onClick = {},
                        testTag = "floating_proxy_opacity_${state.id}"
                    )
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = strings.boardFloatingMinimizeDesc,
                        active = false,
                        onClick = {},
                        testTag = "floating_proxy_minimize_${state.id}"
                    )
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.Lock,
                        contentDescription = strings.boardFloatingPassThroughDesc,
                        active = false,
                        onClick = {},
                        testTag = "floating_proxy_lock_${state.id}"
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(5.dp)
                .size(22.dp)
        ) {
            FloatingResizeGripIcon()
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
