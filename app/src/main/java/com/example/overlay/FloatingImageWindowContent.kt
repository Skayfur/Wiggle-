package com.example.overlay

import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LocalStudioStrings
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/**
 * UI content for an individual independent floating reference image window.
 * Supports whole-image drag, tap-to-toggle auto-hiding controls (mirror, grayscale,
 * opacity cycle, touch-lock, close) and corner resize while preserving aspect ratio.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FloatingImageWindowContent(
    state: FloatingImageWindowState,
    onGetStartRect: () -> FloatingWindowRect,
    onMoveTo: (Int, Int) -> Unit,
    onResizeBy: (FloatingWindowRect, Float, Float) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onCycleOpacity: () -> Unit,
    onToggleTouchLock: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    var controlsVisible by remember(state.id) { mutableStateOf(true) }
    var interactionNonce by remember(state.id) { mutableIntStateOf(0) }

    LaunchedEffect(controlsVisible, interactionNonce, state.isTouchLocked) {
        if (controlsVisible && !state.isTouchLocked) {
            delay(3200L)
            controlsVisible = false
        }
    }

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

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp)
            .shadow(10.dp, shape, clip = false)
            .clip(shape)
            .background(Color.Black.copy(alpha = if (state.isTouchLocked) 0.05f else 0.14f))
            .testTag("floating_image_window_${state.id}")
    ) {
        AsyncImage(
            model = remember(state.filePath) {
                ImageRequest.Builder(context)
                    .data(File(state.filePath))
                    .crossfade(false)
                    .build()
            },
            contentDescription = strings.floatingImagesTitle,
            contentScale = ContentScale.Crop,
            colorFilter = grayFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (state.isMirrored) -1f else 1f
                }
                .then(
                    if (!state.isTouchLocked) {
                        Modifier.pointerInteropFilter { event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    dragStartX = event.rawX
                                    dragStartY = event.rawY
                                    startRectMove = onGetStartRect()
                                    totalMoveDist = 0f
                                    true
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val dx = event.rawX - dragStartX
                                    val dy = event.rawY - dragStartY
                                    totalMoveDist = maxOf(totalMoveDist, kotlin.math.hypot(dx, dy))
                                    if (totalMoveDist > 8f) {
                                        onMoveTo(
                                            startRectMove.x + dx.roundToInt(),
                                            startRectMove.y + dy.roundToInt()
                                        )
                                    }
                                    true
                                }
                                MotionEvent.ACTION_UP -> {
                                    if (totalMoveDist <= 8f) {
                                        controlsVisible = !controlsVisible
                                        interactionNonce++
                                    } else {
                                        interactionNonce++
                                    }
                                    true
                                }
                                else -> false
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        )

        // Subtle border frame when unlocked & controls visible
        if (controlsVisible && !state.isTouchLocked) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            ) {}
        }

        // Top compact auto-hiding floating pill bar
        AnimatedVisibility(
            visible = controlsVisible && !state.isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingImageBarBtn(
                        onClick = {
                            interactionNonce++
                            onToggleMirror()
                        },
                        highlighted = state.isMirrored,
                        testTag = "floating_img_mirror_${state.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = strings.cardsMirrorDesc,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    FloatingImageBarBtn(
                        onClick = {
                            interactionNonce++
                            onToggleGrayscale()
                        },
                        highlighted = state.isGrayscale,
                        testTag = "floating_img_grayscale_${state.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = strings.cardsGrayscaleDesc,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    FloatingImageBarBtn(
                        onClick = {
                            interactionNonce++
                            onCycleOpacity()
                        },
                        highlighted = state.opacity < 0.99f,
                        testTag = "floating_img_opacity_${state.id}"
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Opacity,
                                contentDescription = strings.boardFloatingOpacityDesc,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${(state.opacity * 100f).roundToInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    FloatingImageBarBtn(
                        onClick = {
                            onToggleTouchLock()
                        },
                        highlighted = false,
                        testTag = "floating_img_lock_${state.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = strings.boardFloatingPassThroughDesc,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    FloatingImageBarBtn(
                        onClick = onClose,
                        highlighted = false,
                        testTag = "floating_img_close_${state.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeBtn,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Bottom-right corner resize grip (auto-hides with controls)
        AnimatedVisibility(
            visible = controlsVisible && !state.isTouchLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(30.dp)
                    .pointerInteropFilter { event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                resizeStartX = event.rawX
                                resizeStartY = event.rawY
                                startRectResize = onGetStartRect()
                                interactionNonce++
                                true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                onResizeBy(
                                    startRectResize,
                                    event.rawX - resizeStartX,
                                    event.rawY - resizeStartY
                                )
                                true
                            }
                            MotionEvent.ACTION_UP -> {
                                interactionNonce++
                                true
                            }
                            else -> false
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = strings.boardFloatingResizeDesc,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingImageBarBtn(
    onClick: () -> Unit,
    highlighted: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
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
    val strings = LocalStudioStrings.current
    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var startPos by remember { mutableStateOf(0 to 0) }
    var moved by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(FloatingBoardGeometry.UNLOCK_PILL_SHADOW_PAD_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            modifier = Modifier
                .size(38.dp)
                .shadow(6.dp, CircleShape)
                .pointerInteropFilter { event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            dragStartX = event.rawX
                            dragStartY = event.rawY
                            startPos = onGetStartPos()
                            moved = 0f
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = event.rawX - dragStartX
                            val dy = event.rawY - dragStartY
                            moved = maxOf(moved, kotlin.math.hypot(dx, dy))
                            if (moved > 8f) {
                                onMoveTo(startPos.first + dx.roundToInt(), startPos.second + dy.roundToInt())
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (moved <= 8f) onUnlock()
                            true
                        }
                        else -> false
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = strings.boardFloatingUnlockTouchDesc,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
