package com.example.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SmartDisplay
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.AnimatedImageDecoderFactory
import com.example.data.LocalStudioStrings
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.YouTubeUrlParser
import com.example.model.advanceBoardRotationDeg
import com.example.model.computeBoardItemCenterLocalPx
import com.example.model.contrastingTextColor
import com.example.model.isValidPixelGridCode
import com.example.model.rotatedBoundsExtents
import com.example.model.toComposeColorOrNull
import com.example.ui.components.BoardEyedropperGestureLayer
import com.example.ui.components.CroppedBoardImage
import com.example.ui.components.FbxStaticThumbnail
import com.example.ui.components.PixelatedImageHelper
import com.example.ui.components.isBoardColorSwatchNote
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MAX_OVERLAY_LAYOUT_PX = 1600f
private const val MAX_OVERLAY_CONSTRAINT_PX = 16_384

internal sealed interface FloatingBoardSelection {
    data class Image(val id: String) : FloatingBoardSelection
    data class Note(val id: String) : FloatingBoardSelection
    data class Group(val id: String) : FloatingBoardSelection
}

/**
 * Pure-JVM viewport-space hit-tester used as a fallback whenever Compose child
 * graphicsLayer hit-testing misses a heavily zoomed-out or tiny board element.
 */
internal object FloatingBoardHitTest {
    fun findTopHit(
        tapXPx: Float,
        tapYPx: Float,
        panXPx: Float,
        panYPx: Float,
        zoom: Float,
        densityPx: Float,
        sortedItems: List<com.example.model.BoardImageItem>,
        sortedNotes: List<BoardNoteItem>,
        sortedGroups: List<com.example.model.BoardGroupFrame>,
        minTouchPadPx: Float = 6f * densityPx
    ): FloatingBoardSelection? {
        val scale = zoom * densityPx
        if (!scale.isFinite() || scale <= 1e-4f) return null
        val bx = (tapXPx - panXPx) / scale
        val by = (tapYPx - panYPx) / scale
        if (!bx.isFinite() || !by.isFinite()) return null

        // Pass 1: Exact bounds in top-to-bottom visual z-order (Notes -> Images -> Groups)
        for (i in sortedNotes.lastIndex downTo 0) {
            val n = sortedNotes[i]
            val h = if (isBoardColorSwatchNote(n.text, n.colorHex)) {
                n.widthDp * 0.68f
            } else {
                estimateNoteHeightDp(n)
            }
            if (bx >= n.x && bx <= n.x + n.widthDp && by >= n.y && by <= n.y + h) {
                return FloatingBoardSelection.Note(n.id)
            }
        }
        for (i in sortedItems.lastIndex downTo 0) {
            val item = sortedItems[i]
            if (isPointInsideRotatedItem(item, bx, by, padDp = 0f)) {
                return FloatingBoardSelection.Image(item.id)
            }
        }

        // Pass 2: Small screen-space forgiving slop for tiny zoomed-out images/notes
        val padDp = (minTouchPadPx / scale).coerceAtLeast(0f)
        if (padDp > 0f) {
            for (i in sortedItems.lastIndex downTo 0) {
                val item = sortedItems[i]
                if (isPointInsideRotatedItem(item, bx, by, padDp = padDp)) {
                    return FloatingBoardSelection.Image(item.id)
                }
            }
            for (i in sortedNotes.lastIndex downTo 0) {
                val n = sortedNotes[i]
                val h = if (isBoardColorSwatchNote(n.text, n.colorHex)) {
                    n.widthDp * 0.68f
                } else {
                    estimateNoteHeightDp(n)
                }
                if (bx >= n.x - padDp && bx <= n.x + n.widthDp + padDp &&
                    by >= n.y - padDp && by <= n.y + h + padDp
                ) {
                    return FloatingBoardSelection.Note(n.id)
                }
            }
        }

        // Pass 3: Group frame boxes (behind images)
        for (i in sortedGroups.lastIndex downTo 0) {
            val g = sortedGroups[i]
            if (bx >= g.x && bx <= g.x + g.widthDp && by >= g.y && by <= g.y + g.heightDp) {
                return FloatingBoardSelection.Group(g.id)
            }
        }
        return null
    }

    private fun isPointInsideRotatedItem(
        item: com.example.model.BoardImageItem,
        bx: Float,
        by: Float,
        padDp: Float
    ): Boolean {
        val hDp = imageHeightDp(item)
        val cx = item.x + item.widthDp * 0.5f
        val cy = item.y + hDp * 0.5f
        val rad = Math.toRadians(item.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val dx = bx - cx
        val dy = by - cy
        val lx = dx * cosA + dy * sinA
        val ly = -dx * sinA + dy * cosA
        return abs(lx) <= item.widthDp * 0.5f + padDp && abs(ly) <= hDp * 0.5f + padDp
    }

    private fun imageHeightDp(item: com.example.model.BoardImageItem): Float {
        val safeAspect = item.aspectRatio.takeIf { it.isFinite() && it > 0.01f }?.coerceIn(0.20f, 5.0f) ?: 1f
        return item.widthDp / safeAspect
    }

    private fun estimateNoteHeightDp(note: BoardNoteItem): Float {
        val charsPerLine = (note.widthDp / (note.fontSizeSp * 0.62f).coerceAtLeast(5f)).coerceAtLeast(6f)
        val explicitLines = note.text.split('\n').sumOf { line ->
            ((line.length / charsPerLine).toInt() + 1).coerceAtLeast(1)
        }.coerceAtLeast(1)
        val lineH = note.fontSizeSp * 1.35f
        return (explicitLines * lineH + 22f).coerceAtLeast(44f)
    }
}

private class FloatingPointerState {
    var pressedCount: Int = 0
    var hadMultiTouchInGesture: Boolean = false
    var pendingChildDragCount: Int = 0
    val activeDragAborts = mutableSetOf<() -> Unit>()
    val pointerRootPositions = HashMap<Long, Offset>()
}

private enum class OverlayLodTier(val decodeMaxPx: Int, val keySuffix: String) {
    TINY(96, "lod_tiny"),
    MICRO(144, "lod_micro"),
    LOW(320, "lod_low"),
    MID(640, "lod_mid"),
    HIGH(1280, "lod_hi")
}

private fun computeOverlayLod(
    zoom: Float,
    compressionLevel: Int = 0,
    compressionPercent: Int = -1
): OverlayLodTier {
    val pct = if (compressionPercent >= 0) {
        compressionPercent.coerceIn(0, 100)
    } else {
        when (compressionLevel.coerceIn(0, 2)) {
            0 -> 0
            1 -> 50
            else -> 80
        }
    }
    if (pct == 0) {
        return when {
            zoom <= 0.14f -> OverlayLodTier.TINY
            zoom <= 0.30f -> OverlayLodTier.MICRO
            zoom <= 0.72f -> OverlayLodTier.LOW
            zoom < 1.55f -> OverlayLodTier.MID
            else -> OverlayLodTier.HIGH
        }
    }
    val t = pct / 100f
    val tinyZ = 0.14f + t * 0.31f
    val microZ = 0.30f + t * 0.62f
    val lowZ = 0.72f + t * 0.73f
    val midZ = 1.55f + t * 0.95f
    return when {
        zoom <= tinyZ -> OverlayLodTier.TINY
        zoom <= microZ -> OverlayLodTier.MICRO
        zoom <= lowZ -> OverlayLodTier.LOW
        zoom < midZ -> OverlayLodTier.MID
        else -> OverlayLodTier.HIGH
    }
}

private fun quantizeOverlayDecodeZoom(zoom: Float): Float = when {
    zoom <= 0.25f -> 0.20f
    zoom <= 0.45f -> 0.38f
    zoom <= 0.75f -> 0.62f
    zoom <= 1.15f -> 0.95f
    zoom <= 1.75f -> 1.45f
    else -> 2.20f
}

private val OVERLAY_PERCENT_BUCKETS = intArrayOf(
    16, 20, 24, 28, 36, 48, 64, 96, 144, 196, 256, 360, 480, 720, 1024, 1280, 1440, 2048
)

private fun computeOverlayDecodePx(
    lod: OverlayLodTier,
    itemMaxDimDp: Float,
    zoom: Float,
    densityPx: Float,
    compressionLevel: Int,
    compressionPercent: Int = -1,
    maxTexturePx: Int = 1280
): Pair<Int, String> {
    val cap = maxTexturePx.coerceIn(256, 2048)
    val pct = if (compressionPercent >= 0) {
        compressionPercent.coerceIn(0, 100)
    } else {
        when (compressionLevel.coerceIn(0, 2)) {
            0 -> 0
            1 -> 50
            else -> 80
        }
    }
    if (pct == 0) {
        val px = lod.decodeMaxPx.coerceAtMost(cap)
        val suffix = if (cap == 1280) lod.keySuffix else "${lod.keySuffix}_$px"
        return px to suffix
    }
    val t = pct / 100f
    val screenMaxPx = itemMaxDimDp.coerceAtLeast(48f) * zoom.coerceAtLeast(0.04f) * densityPx.coerceAtLeast(1f)
    val scaleFactor = 1.35f - 0.60f * t
    val floorPx = when {
        pct >= 85 -> 16
        pct >= 60 -> 24
        else -> 32
    }
    val tierCap = when (lod) {
        OverlayLodTier.TINY -> (72f - 55f * t).roundToInt().coerceIn(16, 72)
        OverlayLodTier.MICRO -> (128f - 96f * t).roundToInt().coerceIn(28, 128)
        OverlayLodTier.LOW -> (280f - 216f * t).roundToInt().coerceIn(48, 280)
        OverlayLodTier.MID -> (580f - 440f * t).roundToInt().coerceIn(96, 580)
        OverlayLodTier.HIGH -> (1280f - 1000f * t).roundToInt().coerceIn(240, 1280)
    }.coerceAtMost(cap)
    val target = (screenMaxPx * scaleFactor).roundToInt().coerceIn(floorPx.coerceAtMost(tierCap), tierCap)
    val bucket = OVERLAY_PERCENT_BUCKETS.firstOrNull { it >= target } ?: OVERLAY_PERCENT_BUCKETS.last()
    return bucket to "lod_px_$bucket"
}

private fun overlayLayoutScale(maxDimDp: Float, density: Float): Float {
    val dimPx = maxDimDp.coerceAtLeast(1f) * density
    return if (dimPx > MAX_OVERLAY_LAYOUT_PX) {
        (MAX_OVERLAY_LAYOUT_PX / dimPx).coerceAtLeast(0.01f)
    } else {
        1f
    }
}

@Composable
private fun OverlayUnboundedWorldLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val unbounded = Constraints(0, Constraints.Infinity, 0, Constraints.Infinity)
        val placeables = measurables.map { it.measure(unbounded) }
        layout(
            width = constraints.maxWidth.coerceAtLeast(0),
            height = constraints.maxHeight.coerceAtLeast(0)
        ) {
            placeables.forEach { it.place(0, 0) }
        }
    }
}

private fun Modifier.overlayFixedSizePx(widthPx: Int, heightPx: Int): Modifier = this.layout { measurable, _ ->
    val w = widthPx.coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
    val h = heightPx.coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
    val p = measurable.measure(Constraints.fixed(w, h))
    layout(w, h) { p.place(0, 0) }
}

private fun Modifier.overlayFixedWidth(width: Dp): Modifier = this.layout { measurable, constraints ->
    val w = width.roundToPx().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
    val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity))
    layout(p.width, p.height) { p.place(0, 0) }
}

private fun Modifier.overlayMaxWidth(maxWidth: Dp): Modifier = this.layout { measurable, constraints ->
    val maxW = maxWidth.roundToPx().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
    val p = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxW, minHeight = 0, maxHeight = Constraints.Infinity))
    layout(p.width, p.height) { p.place(0, 0) }
}

@OptIn(FlowPreview::class)
@Composable
internal fun FloatingBoardCanvas(
    board: BoardWorkspace,
    boardPanX: Float,
    boardPanY: Float,
    boardZoom: Float,
    onTransformViewport: (newPanX: Float, newPanY: Float, newZoom: Float) -> Unit,
    onZoomGestureEnd: () -> Unit = {},
    viewportSize: IntSize,
    onViewportSizeChanged: (IntSize) -> Unit,
    selection: FloatingBoardSelection?,
    onSelectionChange: (FloatingBoardSelection?) -> Unit,
    cardsLocked: Boolean,
    globalGrayscale: Boolean,
    showCardBlur: Boolean,
    isTouchLocked: Boolean,
    eyedropperActive: Boolean,
    sampledHex: String?,
    onSampledHexChange: (String) -> Unit,
    onDismissEyedropper: () -> Unit,
    onRecordDragSnapshot: () -> Unit,
    onCancelDragSnapshot: () -> Unit,
    onPersistBoard: () -> Unit,
    onSetItemPosition: (String, Float, Float) -> Unit,
    onResizeItemBy: (String, Float) -> Unit,
    onSetItemRotation: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    onBringItemToFront: (String) -> Unit,
    onSetNotePosition: (String, Float, Float) -> Unit,
    onResizeNoteBy: (String, Float) -> Unit,
    onBringNoteToFront: (String) -> Unit,
    onEditNoteRequest: (BoardNoteItem) -> Unit,
    onMoveGroupBy: (String, Float, Float) -> Unit,
    onEmptyDoubleTap: (() -> Unit)? = null,
    ultraPerformanceMode: Boolean = false,
    perfStrictViewportCulling: Boolean = true,
    perfDistantCompressionLevel: Int = 2,
    perfCompressionPercent: Int = -1,
    perfImageAntialiasing: Boolean = true,
    perfMaxTexturePx: Int = 1024,
    perfPauseAnimatedBoardItems: Boolean = true,
    perfForceRgb565: Boolean = true,
    perfDeferDecodeWhileMoving: Boolean = true,
    perfDisableCanvasEffects: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val densityPx = density.density
    val strings = LocalStudioStrings.current
    val items = board.items
    val notes = board.notes
    val groups = board.groups

    val boardBg = MaterialTheme.colorScheme.background.copy(alpha = 1f)
    val dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)
    val highlightColor = MaterialTheme.colorScheme.primary
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val pointerState = remember(board.id) { FloatingPointerState() }
    var activeDraggedImageId by remember(board.id) { mutableStateOf<String?>(null) }
    var activeDraggedNoteId by remember(board.id) { mutableStateOf<String?>(null) }
    val sortedItems = remember(items) {
        var asc = true
        for (i in 1 until items.size) { if (items[i - 1].zIndex > items[i].zIndex) { asc = false; break } }
        if (asc) items else items.sortedBy { it.zIndex }
    }
    val sortedNotes = remember(notes) {
        var asc = true
        for (i in 1 until notes.size) { if (notes[i - 1].zIndex > notes[i].zIndex) { asc = false; break } }
        if (asc) notes else notes.sortedBy { it.zIndex }
    }
    val sortedGroups = remember(groups) {
        var asc = true
        for (i in 1 until groups.size) { if (groups[i - 1].zIndex > groups[i].zIndex) { asc = false; break } }
        if (asc) groups else groups.sortedBy { it.zIndex }
    }

    val strictCulling = ultraPerformanceMode && perfStrictViewportCulling
    val resolvedCompressionPercent = if (perfCompressionPercent >= 0) {
        perfCompressionPercent.coerceIn(0, 100)
    } else {
        when (perfDistantCompressionLevel.coerceIn(0, 2)) {
            0 -> 0
            1 -> 50
            else -> 80
        }
    }
    val effectiveCompressionPercent = if (ultraPerformanceMode) resolvedCompressionPercent else 0
    val effectiveCompressionLevel = when {
        effectiveCompressionPercent <= 0 -> 0
        effectiveCompressionPercent < 60 -> 1
        else -> 2
    }
    val effectiveAntialiasing = if (ultraPerformanceMode) perfImageAntialiasing else true
    val effectiveMaxTexturePx = if (ultraPerformanceMode) perfMaxTexturePx.coerceIn(512, 2048) else 1280
    val effectivePauseAnimated = ultraPerformanceMode && perfPauseAnimatedBoardItems
    val effectiveForceRgb565 = if (ultraPerformanceMode) perfForceRgb565 else true
    val effectiveDeferDecode = !ultraPerformanceMode || perfDeferDecodeWhileMoving
    val disableBoardEffects = ultraPerformanceMode && perfDisableCanvasEffects

    var activeLod by remember(board.id, effectiveCompressionPercent) {
        mutableStateOf(computeOverlayLod(boardZoom, effectiveCompressionLevel, effectiveCompressionPercent))
    }
    var activeDecodeZoom by remember(board.id) { mutableFloatStateOf(boardZoom) }
    val latestZoom by rememberUpdatedState(boardZoom)
    val latestPanX by rememberUpdatedState(boardPanX)
    val latestPanY by rememberUpdatedState(boardPanY)
    val latestCardsLocked by rememberUpdatedState(cardsLocked)
    val latestSelection by rememberUpdatedState(selection)
    val latestSortedItems by rememberUpdatedState(sortedItems)
    val latestSortedNotes by rememberUpdatedState(sortedNotes)
    val latestSortedGroups by rememberUpdatedState(sortedGroups)
    val latestOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val latestOnBringItemToFront by rememberUpdatedState(onBringItemToFront)
    val latestOnBringNoteToFront by rememberUpdatedState(onBringNoteToFront)
    val latestOnEmptyDoubleTap by rememberUpdatedState(onEmptyDoubleTap)
    val latestOnZoomGestureEnd by rememberUpdatedState(onZoomGestureEnd)

    LaunchedEffect(cardsLocked) {
        if (cardsLocked) {
            pointerState.activeDragAborts.toList().forEach { it() }
            pointerState.pendingChildDragCount = 0
        }
    }

    LaunchedEffect(board.id, effectiveCompressionPercent, ultraPerformanceMode, effectiveDeferDecode) {
        val debounceMs = when {
            !effectiveDeferDecode -> 85L
            ultraPerformanceMode -> 300L
            else -> 220L
        }
        snapshotFlow {
            computeOverlayLod(latestZoom, effectiveCompressionLevel, effectiveCompressionPercent) to quantizeOverlayDecodeZoom(latestZoom)
        }
            .distinctUntilChanged()
            .debounce(debounceMs)
            .collectLatest { (tier, qZoom) ->
                if (effectiveDeferDecode) {
                    while (pointerState.pressedCount > 0 || pointerState.pendingChildDragCount > 0) {
                        delay(80L)
                    }
                }
                activeLod = tier
                activeDecodeZoom = qZoom
            }
    }

    val visibleBoundsWindow by remember(viewportSize, strictCulling, densityPx) {
        derivedStateOf {
            if (viewportSize.width <= 0 || viewportSize.height <= 0) {
                null
            } else {
                val d = densityPx.coerceAtLeast(0.5f)
                val scale = (latestZoom * d).coerceAtLeast(0.001f)
                val marginPx = if (strictCulling) {
                    36f * d
                } else {
                    max(viewportSize.width, viewportSize.height) * 0.25f + 120f
                }
                val curPanX = latestPanX
                val curPanY = latestPanY
                val rawWorldMinX = (-marginPx - curPanX) / scale
                val rawWorldMaxX = (viewportSize.width + marginPx - curPanX) / scale
                val rawWorldMinY = (-marginPx - curPanY) / scale
                val rawWorldMaxY = (viewportSize.height + marginPx - curPanY) / scale
                val worldStep = ((if (strictCulling) 48f else 120f) / scale).coerceAtLeast(12f)
                val worldMinX = floor(rawWorldMinX / worldStep) * worldStep
                val worldMaxX = ceil(rawWorldMaxX / worldStep) * worldStep
                val worldMinY = floor(rawWorldMinY / worldStep) * worldStep
                val worldMaxY = ceil(rawWorldMaxY / worldStep) * worldStep
                floatArrayOf(worldMinX, worldMaxX, worldMinY, worldMaxY)
            }
        }
    }

    val visibleItemIds by remember(items, visibleBoundsWindow) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                items.mapTo(HashSet(items.size)) { it.id }
            } else {
                val minX = win[0]; val maxX = win[1]; val minY = win[2]; val maxY = win[3]
                val out = HashSet<String>(items.size)
                for (it in items) {
                    val safeRatio = it.aspectRatio.coerceIn(0.20f, 5.0f)
                    val unrotH = it.widthDp / safeRatio
                    val (rotW, rotH) = rotatedBoundsExtents(it.widthDp, unrotH, it.rotationDeg)
                    val cx = it.x + it.widthDp * 0.5f
                    val cy = it.y + unrotH * 0.5f
                    val left = cx - rotW * 0.5f
                    val top = cy - rotH * 0.5f
                    if (left + rotW >= minX && left <= maxX && top + rotH >= minY && top <= maxY) {
                        out.add(it.id)
                    }
                }
                out
            }
        }
    }

    val visibleNoteIds by remember(notes, visibleBoundsWindow) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                notes.mapTo(HashSet(notes.size)) { it.id }
            } else {
                val minX = win[0]; val maxX = win[1]; val minY = win[2]; val maxY = win[3]
                val out = HashSet<String>(notes.size)
                for (note in notes) {
                    val estH = max(note.widthDp * 0.85f, 180f)
                    if (note.x + note.widthDp >= minX && note.x <= maxX && note.y + estH >= minY && note.y <= maxY) {
                        out.add(note.id)
                    }
                }
                out
            }
        }
    }

    val visibleGroupIds by remember(groups, visibleBoundsWindow) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                groups.mapTo(HashSet(groups.size)) { it.id }
            } else {
                val minX = win[0]; val maxX = win[1]; val minY = win[2]; val maxY = win[3]
                val out = HashSet<String>(groups.size)
                for (grp in groups) {
                    if (grp.x + grp.widthDp >= minX && grp.x <= maxX && grp.y + grp.heightDp >= minY && grp.y <= maxY) {
                        out.add(grp.id)
                    }
                }
                out
            }
        }
    }

    val dotPointsScratch = remember { ArrayList<Offset>(128) }
    val boardCanvasCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(boardBg)
            .onGloballyPositioned { boardCanvasCoordsRef[0] = it }
            .onSizeChanged(onViewportSizeChanged)
            .pointerInput(board.id) {
                // Global Initial-pass pointer counter + root coordinate tracker so child resize never wobbles
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        var count = 0
                        for (ch in event.changes) {
                            if (ch.pressed) {
                                count++
                                pointerState.pointerRootPositions[ch.id.value] = ch.position
                            } else {
                                pointerState.pointerRootPositions.remove(ch.id.value)
                            }
                        }
                        pointerState.pressedCount = count
                        if (count > 1) {
                            pointerState.hadMultiTouchInGesture = true
                            val aborts = pointerState.activeDragAborts.toList()
                            aborts.forEach { it() }
                        } else if (count == 0) {
                            pointerState.hadMultiTouchInGesture = false
                            pointerState.pendingChildDragCount = 0
                            pointerState.pointerRootPositions.clear()
                        }
                    }
                }
            }
            .pointerInput(board.id, eyedropperActive, onEmptyDoubleTap != null) {
                if (!eyedropperActive) {
                    detectOverlaySingleTap(
                        pointerState = pointerState,
                        onTap = { tapPos ->
                            val hit = FloatingBoardHitTest.findTopHit(
                                tapXPx = tapPos.x,
                                tapYPx = tapPos.y,
                                panXPx = latestPanX,
                                panYPx = latestPanY,
                                zoom = latestZoom,
                                densityPx = densityPx,
                                sortedItems = latestSortedItems,
                                sortedNotes = latestSortedNotes,
                                sortedGroups = latestSortedGroups
                            )
                            when (hit) {
                                is FloatingBoardSelection.Image -> {
                                    latestOnSelectionChange(hit)
                                    if (!latestCardsLocked) {
                                        latestOnBringItemToFront(hit.id)
                                    }
                                }
                                is FloatingBoardSelection.Note -> {
                                    latestOnSelectionChange(hit)
                                    if (!latestCardsLocked) {
                                        latestOnBringNoteToFront(hit.id)
                                    }
                                }
                                is FloatingBoardSelection.Group -> {
                                    latestOnSelectionChange(hit)
                                }
                                null -> latestOnSelectionChange(null)
                            }
                        },
                        onDoubleTap = if (onEmptyDoubleTap != null) {
                            { latestOnEmptyDoubleTap?.invoke() }
                        } else {
                            null
                        }
                    )
                }
            }
            .pointerInput(board.id, eyedropperActive) {
                if (!eyedropperActive) {
                    detectOverlayCanvasGestures(
                        pointerState = pointerState,
                        onGestureEnd = { latestOnZoomGestureEnd() }
                    ) { centroid, pan, zoom ->
                        val curZoom = latestZoom
                        val curPanX = latestPanX
                        val curPanY = latestPanY
                        val nextZoom = (curZoom * zoom).coerceIn(0.04f, 4.0f)
                        val factor = if (curZoom > 0f) nextZoom / curZoom else 1f
                        val nextPanX = centroid.x - (centroid.x - curPanX) * factor + pan.x
                        val nextPanY = centroid.y - (centroid.y - curPanY) * factor + pan.y
                        onTransformViewport(nextPanX, nextPanY, nextZoom)
                    }
                }
            }
            .testTag("floating_board_canvas")
    ) {
        if (!disableBoardEffects) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val baseStep = 34.dp.toPx() * boardZoom
                        val minStep = 24.dp.toPx()
                        val step = when {
                            baseStep >= minStep -> baseStep
                            baseStep > 0.5f -> {
                                var s = baseStep
                                while (s < minStep) s *= 2f
                                s
                            }
                            else -> minStep
                        }
                        val ox = ((boardPanX % step) + step) % step
                        val oy = ((boardPanY % step) + step) % step
                        dotPointsScratch.clear()
                        var x = ox
                        while (x < size.width) {
                            var y = oy
                            while (y < size.height) {
                                dotPointsScratch.add(Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                        if (dotPointsScratch.isNotEmpty()) {
                            drawPoints(
                                points = dotPointsScratch,
                                pointMode = PointMode.Points,
                                color = dotColor,
                                strokeWidth = (2.dp.toPx() * boardZoom).coerceIn(1.2.dp.toPx(), 3.6.dp.toPx()),
                                cap = StrokeCap.Round
                            )
                        }
                    }
            )
        }
        OverlayUnboundedWorldLayout(modifier = Modifier.fillMaxSize()) {
            val isLowDetail = activeLod == OverlayLodTier.TINY || activeLod == OverlayLodTier.MICRO
            val quantizedHandleZoom by remember {
                derivedStateOf { (latestZoom * 6f).roundToInt().coerceAtLeast(1) / 6f }
            }
            val quantizedGroupLayoutZoom by remember {
                derivedStateOf { minOf((latestZoom * 4f).roundToInt().coerceAtLeast(1) / 4f, 1f) }
            }

            // 1. Group frame boxes
            sortedGroups.forEach { group ->
                val isSelected = !isTouchLocked && selection == FloatingBoardSelection.Group(group.id)
                if (!isSelected && group.id !in visibleGroupIds) return@forEach

                key("fgrp_${group.id}") {
                    val frameColor = remember(group.colorHex) {
                        group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                    }
                    val baseScale = overlayLayoutScale(max(group.widthDp, group.heightDp), densityPx)
                    val wPx = (group.widthDp * baseScale * densityPx).roundToInt().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
                    val hPx = (group.heightDp * baseScale * densityPx).roundToInt().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
                    val members = remember(group.memberIds) { group.memberIds.toSet() }
                    val hasLockedMembers = remember(items, notes, members) {
                        items.any { it.id in members && it.isLocked } ||
                            notes.any { it.id in members && it.isLocked }
                    }
                    val canDragBody = isSelected && !cardsLocked && !group.isLocked && !hasLockedMembers
                    val latestGroup by rememberUpdatedState(group)
                    val dpPerLocalX = group.widthDp / wPx.toFloat()
                    val dpPerLocalY = group.heightDp / hPx.toFloat()

                    val borderColor = if (isSelected) highlightColor else frameColor.copy(alpha = 0.85f)
                    val fillColor = frameColor.copy(alpha = 0.28f)

                    Box(
                        modifier = Modifier
                            .zIndex(0f)
                            .graphicsLayer {
                                val z = boardZoom
                                translationX = group.x * z * densityPx + boardPanX
                                translationY = group.y * z * densityPx + boardPanY
                                scaleX = ((group.widthDp * z * densityPx) / wPx.toFloat()).coerceAtLeast(0.001f)
                                scaleY = ((group.heightDp * z * densityPx) / hPx.toFloat()).coerceAtLeast(0.001f)
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .overlayFixedSizePx(wPx, hPx)
                            .drawWithContent {
                                val z = boardZoom
                                val curScale = max(
                                    (group.widthDp * z * densityPx) / wPx.toFloat(),
                                    (group.heightDp * z * densityPx) / hPx.toFloat()
                                ).coerceAtLeast(0.02f)
                                val strokePx = ((if (isSelected) 2f else 1.2f) * densityPx / curScale).coerceIn(0.6f, 44f)
                                val rPx = (12f * densityPx * baseScale).coerceIn(0f, min(size.width, size.height) * 0.25f)
                                if (isLowDetail || disableBoardEffects) {
                                    drawRect(fillColor)
                                    drawRect(borderColor, style = Stroke(width = strokePx))
                                } else {
                                    val cr = CornerRadius(rPx, rPx)
                                    drawRoundRect(fillColor, cornerRadius = cr)
                                    drawRoundRect(borderColor, cornerRadius = cr, style = Stroke(width = strokePx))
                                }
                                drawContent()
                            }
                            .pointerInput(group.id) {
                                detectOverlaySingleTap(
                                    pointerState = pointerState,
                                    localScaleProvider = {
                                        val z = latestZoom
                                        max(
                                            (latestGroup.widthDp * z * densityPx) / wPx.toFloat().coerceAtLeast(1f),
                                            (latestGroup.heightDp * z * densityPx) / hPx.toFloat().coerceAtLeast(1f)
                                        ).coerceAtLeast(0.01f)
                                    },
                                    onTap = { tapLocal ->
                                        val curGroup = latestGroup
                                        val bx = curGroup.x + tapLocal.x * dpPerLocalX
                                        val by = curGroup.y + tapLocal.y * dpPerLocalY
                                        val scale = latestZoom * densityPx
                                        val vx = bx * scale + latestPanX
                                        val vy = by * scale + latestPanY
                                        val hit = FloatingBoardHitTest.findTopHit(
                                            tapXPx = vx,
                                            tapYPx = vy,
                                            panXPx = latestPanX,
                                            panYPx = latestPanY,
                                            zoom = latestZoom,
                                            densityPx = densityPx,
                                            sortedItems = latestSortedItems,
                                            sortedNotes = latestSortedNotes,
                                            sortedGroups = latestSortedGroups
                                        )
                                        when (hit) {
                                            is FloatingBoardSelection.Image -> {
                                                latestOnSelectionChange(hit)
                                                if (!latestCardsLocked) {
                                                    latestOnBringItemToFront(hit.id)
                                                }
                                            }
                                            is FloatingBoardSelection.Note -> {
                                                latestOnSelectionChange(hit)
                                                if (!latestCardsLocked) {
                                                    latestOnBringNoteToFront(hit.id)
                                                }
                                            }
                                            else -> latestOnSelectionChange(FloatingBoardSelection.Group(curGroup.id))
                                        }
                                    }
                                )
                            }
                            .then(
                                if (canDragBody) {
                                    val latestCanDragBody by rememberUpdatedState(canDragBody)
                                    Modifier.pointerInput(group.id, wPx, hPx, canDragBody) {
                                        detectOverlaySingleDrag(
                                            pointerState = pointerState,
                                            canStartDrag = { latestCanDragBody && !latestCardsLocked && !latestGroup.isLocked },
                                            localScaleProvider = {
                                                val z = latestZoom
                                                max(
                                                    (latestGroup.widthDp * z * densityPx) / wPx.toFloat(),
                                                    (latestGroup.heightDp * z * densityPx) / hPx.toFloat()
                                                ).coerceAtLeast(0.02f)
                                            },
                                            onDragStart = {
                                                onRecordDragSnapshot()
                                                onSelectionChange(FloatingBoardSelection.Group(latestGroup.id))
                                            },
                                            onDragEnd = onPersistBoard,
                                            onDragCancel = onCancelDragSnapshot
                                        ) { d ->
                                            onMoveGroupBy(latestGroup.id, d.x * dpPerLocalX, d.y * dpPerLocalY)
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }

            // 2. Images
            sortedItems.forEach { item ->
                val isSelected = !isTouchLocked && selection == FloatingBoardSelection.Image(item.id)
                if (!isSelected && item.id !in visibleItemIds) return@forEach

                key("fimg_${item.id}") {
                    val ratio = item.aspectRatio.coerceIn(0.20f, 5.0f)
                    val heightDp = item.widthDp / ratio
                    var isResizingItem by remember(item.id) { mutableStateOf(false) }
                    var latchedWidthDp by remember(item.id) { mutableFloatStateOf(item.widthDp) }
                    val layoutWidthDp = if (isResizingItem) latchedWidthDp else item.widthDp
                    val layoutHeightDp = layoutWidthDp / ratio
                    val baseScale = overlayLayoutScale(max(layoutWidthDp, layoutHeightDp), densityPx)
                    val wPx = (layoutWidthDp * baseScale * densityPx).roundToInt().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
                    val hPx = (layoutHeightDp * baseScale * densityPx).roundToInt().coerceIn(1, MAX_OVERLAY_CONSTRAINT_PX)
                    val dpPerLocalX = layoutWidthDp / wPx.toFloat()
                    val dpPerLocalY = layoutHeightDp / hPx.toFloat()
                    val innerW = wPx / densityPx
                    val innerH = hPx / densityPx
                    val latestItem by rememberUpdatedState(item)
                    val latestWPx by rememberUpdatedState(wPx)
                    val latestHPx by rememberUpdatedState(hPx)
                    val latestDpPerLocalX by rememberUpdatedState(dpPerLocalX)
                    val latestDpPerLocalY by rememberUpdatedState(dpPerLocalY)

                    val canDrag = !cardsLocked && !item.isLocked
                    val latestCanDrag by rememberUpdatedState(canDrag)
                    val dragMod = if (canDrag) {
                        Modifier.pointerInput(item.id, canDrag) {
                            var rawX = 0f
                            var rawY = 0f
                            var prevSel: FloatingBoardSelection? = null
                            detectOverlaySingleDrag(
                                pointerState = pointerState,
                                canStartDrag = { latestCanDrag && !latestCardsLocked && !latestItem.isLocked },
                                localScaleProvider = {
                                    val z = latestZoom
                                    val cur = latestItem
                                    val cr = cur.aspectRatio.coerceIn(0.20f, 5.0f)
                                    val ch = cur.widthDp / cr
                                    max(
                                        (cur.widthDp * z * densityPx) / latestWPx.toFloat().coerceAtLeast(1f),
                                        (ch * z * densityPx) / latestHPx.toFloat().coerceAtLeast(1f)
                                    ).coerceAtLeast(0.02f)
                                },
                                onDragStart = {
                                    onRecordDragSnapshot()
                                    activeDraggedImageId = latestItem.id
                                    rawX = latestItem.x
                                    rawY = latestItem.y
                                    prevSel = latestSelection
                                    onSelectionChange(FloatingBoardSelection.Image(latestItem.id))
                                },
                                onDragEnd = {
                                    activeDraggedImageId = null
                                    onBringItemToFront(latestItem.id)
                                    onPersistBoard()
                                },
                                onDragCancel = {
                                    activeDraggedImageId = null
                                    onSelectionChange(prevSel)
                                    onCancelDragSnapshot()
                                }
                            ) { d ->
                                rawX += d.x * latestDpPerLocalX
                                rawY += d.y * latestDpPerLocalY
                                onSetItemPosition(latestItem.id, rawX, rawY)
                            }
                        }
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .zIndex(if (activeDraggedImageId == item.id) 250f else 10f)
                            .graphicsLayer {
                                val z = boardZoom
                                translationX = item.x * z * densityPx + boardPanX
                                translationY = item.y * z * densityPx + boardPanY
                                scaleX = ((item.widthDp * z * densityPx) / wPx.toFloat()).coerceAtLeast(0.001f)
                                scaleY = ((heightDp * z * densityPx) / hPx.toFloat()).coerceAtLeast(0.001f)
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .overlayFixedSizePx(wPx, hPx)
                            .pointerInput(item.id) {
                                detectOverlaySingleTap(
                                    pointerState = pointerState,
                                    localScaleProvider = {
                                        val z = latestZoom
                                        val cur = latestItem
                                        val cr = cur.aspectRatio.coerceIn(0.20f, 5.0f)
                                        val ch = cur.widthDp / cr
                                        max(
                                            (cur.widthDp * z * densityPx) / latestWPx.toFloat().coerceAtLeast(1f),
                                            (ch * z * densityPx) / latestHPx.toFloat().coerceAtLeast(1f)
                                        ).coerceAtLeast(0.01f)
                                    },
                                    onTap = {
                                        latestOnSelectionChange(FloatingBoardSelection.Image(latestItem.id))
                                        if (!latestCardsLocked && !latestItem.isLocked) {
                                            latestOnBringItemToFront(latestItem.id)
                                        }
                                    }
                                )
                            }
                            .then(dragMod)
                            .testTag("floating_board_item_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        val visualRot = if (item.isYouTubeCard) 0f else item.rotationDeg
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = visualRot
                                    alpha = item.opacity.coerceIn(0.10f, 1f)
                                }
                                .then(if (isLowDetail || disableBoardEffects) Modifier else Modifier.clip(RoundedCornerShape(4.dp)))
                                .then(
                                    if (isSelected) {
                                        Modifier.drawWithContent {
                                            drawContent()
                                            val z = boardZoom
                                            val curScale = max(
                                                (item.widthDp * z * densityPx) / wPx.toFloat(),
                                                (heightDp * z * densityPx) / hPx.toFloat()
                                            ).coerceAtLeast(0.02f)
                                            val strokePx = (2.5f * densityPx / curScale).coerceIn(1f, 44f)
                                            val half = strokePx * 0.5f
                                            val insetSize = Size(
                                                (size.width - strokePx).coerceAtLeast(0f),
                                                (size.height - strokePx).coerceAtLeast(0f)
                                            )
                                            if (isLowDetail || disableBoardEffects) {
                                                drawRect(
                                                    color = highlightColor,
                                                    topLeft = Offset(half, half),
                                                    size = insetSize,
                                                    style = Stroke(width = strokePx)
                                                )
                                            } else {
                                                val r = (4.dp.toPx() - half).coerceAtLeast(0f)
                                                drawRoundRect(
                                                    color = highlightColor,
                                                    topLeft = Offset(half, half),
                                                    size = insetSize,
                                                    cornerRadius = CornerRadius(r, r),
                                                    style = Stroke(width = strokePx)
                                                )
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val isYouTube = item.isYouTubeCard
                            val isFbx = item.isFbxModel
                            val isPixel = !isYouTube && !isFbx && isValidPixelGridCode(item.pixelDim)
                            val isBlurred = !isYouTube && !isFbx && showCardBlur && item.blurRadius > 0.5f
                            val cf = if (!isYouTube && (item.isGrayscale || globalGrayscale)) grayscaleFilter else null
                            val imgTransformMod = Modifier
                                .requiredSize(width = innerW.dp, height = innerH.dp)
                                .graphicsLayer {
                                    scaleX = if (item.isMirrored) -1f else 1f
                                }
                            val lod = activeLod
                            val (overlayDecodePx, overlayKeySuffix) = remember(
                                item.widthDp,
                                heightDp,
                                lod,
                                activeDecodeZoom,
                                densityPx,
                                effectiveCompressionPercent,
                                effectiveMaxTexturePx
                            ) {
                                computeOverlayDecodePx(
                                    lod = lod,
                                    itemMaxDimDp = max(item.widthDp, heightDp),
                                    zoom = activeDecodeZoom,
                                    densityPx = densityPx,
                                    compressionLevel = effectiveCompressionLevel,
                                    compressionPercent = effectiveCompressionPercent,
                                    maxTexturePx = effectiveMaxTexturePx
                                )
                            }
                            val resolvedOverlayFq = if (effectiveAntialiasing) {
                                FilterQuality.Medium
                            } else {
                                FilterQuality.None
                            }

                            if (isYouTube) {
                                Box(
                                    modifier = imgTransformMod.background(Color(0xFF0E0F12)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = YouTubeUrlParser.thumbnailUrl(item.youtubeVideoId.orEmpty()),
                                        contentDescription = item.youtubeTitle ?: strings.youtubeVideoBadge,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (globalGrayscale) grayscaleFilter else null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xCCFF0000),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = strings.youtubePlayDesc,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else if (isFbx) {
                                FbxStaticThumbnail(
                                    filePath = item.filePath,
                                    modifier = imgTransformMod
                                )
                            } else if (isPixel) {
                                val initBmp = remember(item.filePath, item.pixelDim) {
                                    PixelatedImageHelper.getCachedPixelatedFromFile(item.filePath, item.pixelDim)
                                        ?.bitmap?.asImageBitmap()
                                }
                                val bmp by produceState<ImageBitmap?>(initBmp, item.filePath, item.pixelDim) {
                                    value = PixelatedImageHelper.loadPixelatedFromFile(item.filePath, item.pixelDim)
                                        ?.bitmap?.asImageBitmap()
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp!!,
                                        contentDescription = strings.boardImagesBtn,
                                        contentScale = ContentScale.FillBounds,
                                        filterQuality = FilterQuality.None,
                                        colorFilter = cf,
                                        modifier = imgTransformMod
                                    )
                                } else {
                                    Box(imgTransformMod.background(Color(0xFF0E0F12)))
                                }
                            } else if (isBlurred) {
                                val initBmp = remember(
                                    item.filePath,
                                    item.blurRadius,
                                    item.cropLeft,
                                    item.cropTop,
                                    item.cropRight,
                                    item.cropBottom
                                ) {
                                    PixelatedImageHelper.getCachedBlurredFromFile(
                                        filePath = item.filePath,
                                        radius = item.blurRadius,
                                        cropLeft = item.cropLeft,
                                        cropTop = item.cropTop,
                                        cropRight = item.cropRight,
                                        cropBottom = item.cropBottom
                                    )?.asImageBitmap()
                                }
                                val bmp by produceState<ImageBitmap?>(
                                    initBmp,
                                    item.filePath,
                                    item.blurRadius,
                                    item.cropLeft,
                                    item.cropTop,
                                    item.cropRight,
                                    item.cropBottom
                                ) {
                                    value = PixelatedImageHelper.loadBlurredFromFile(
                                        filePath = item.filePath,
                                        radius = item.blurRadius,
                                        cropLeft = item.cropLeft,
                                        cropTop = item.cropTop,
                                        cropRight = item.cropRight,
                                        cropBottom = item.cropBottom
                                    )?.asImageBitmap()
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp!!,
                                        contentDescription = strings.boardImagesBtn,
                                        contentScale = ContentScale.FillBounds,
                                        filterQuality = resolvedOverlayFq,
                                        colorFilter = cf,
                                        modifier = imgTransformMod
                                    )
                                } else {
                                    Box(imgTransformMod.background(Color(0xFF0E0F12)))
                                }
                            } else if (item.hasCrop) {
                                CroppedBoardImage(
                                    filePath = item.filePath,
                                    cropLeft = item.cropLeft,
                                    cropTop = item.cropTop,
                                    cropRight = item.cropRight,
                                    cropBottom = item.cropBottom,
                                    contentDescription = strings.boardImagesBtn,
                                    colorFilter = cf,
                                    filterQuality = resolvedOverlayFq,
                                    maxDecodePx = overlayDecodePx.coerceAtLeast(16),
                                    preferRgb565 = effectiveForceRgb565,
                                    modifier = imgTransformMod
                                )
                            } else {
                                val isGif = remember(item.filePath) {
                                    item.filePath.endsWith(".gif", ignoreCase = true)
                                }
                                val fmtTag = if (effectiveForceRgb565) "565" else "8888"
                                val animTag = if (effectivePauseAnimated) "_static" else ""
                                val memKey = if (isGif && !effectivePauseAnimated) {
                                    "${item.filePath}_gif_$fmtTag"
                                } else {
                                    "${item.filePath}_${overlayKeySuffix}_$fmtTag$animTag"
                                }
                                var lastLoadedMemKey by remember(item.filePath) { mutableStateOf<String?>(null) }
                                var lastSuccessPainter by remember(item.filePath) { mutableStateOf<Painter?>(null) }
                                val request = remember(
                                    item.filePath,
                                    isGif,
                                    effectivePauseAnimated,
                                    effectiveForceRgb565,
                                    if (isGif && !effectivePauseAnimated) 0 else overlayDecodePx,
                                    memKey
                                ) {
                                    val fallbackKey = lastLoadedMemKey?.takeIf { it != memKey }
                                    ImageRequest.Builder(context)
                                        .data(File(item.filePath))
                                        .apply {
                                            if (!isGif || effectivePauseAnimated) {
                                                size(overlayDecodePx)
                                                precision(Precision.INEXACT)
                                            }
                                            if (effectivePauseAnimated) {
                                                setParameter(AnimatedImageDecoderFactory.PARAM_PAUSE_ANIMATION, true)
                                            }
                                            if (fallbackKey != null) {
                                                placeholderMemoryCacheKey(fallbackKey)
                                            }
                                        }
                                        .allowRgb565(effectiveForceRgb565)
                                        .memoryCacheKey(memKey)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = request,
                                    contentDescription = strings.boardImagesBtn,
                                    contentScale = ContentScale.FillBounds,
                                    filterQuality = resolvedOverlayFq,
                                    placeholder = lastSuccessPainter,
                                    error = lastSuccessPainter,
                                    colorFilter = cf,
                                    onSuccess = { success ->
                                        lastLoadedMemKey = memKey
                                        lastSuccessPainter = success.painter
                                    },
                                    modifier = imgTransformMod
                                )
                            }

                            if (isSelected && item.isLocked && !cardsLocked) {
                                val curScale = max(
                                    (item.widthDp * quantizedHandleZoom * densityPx) / wPx.toFloat(),
                                    (heightDp * quantizedHandleZoom * densityPx) / hPx.toFloat()
                                ).coerceAtLeast(0.18f)
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding((4f / curScale).coerceIn(1f, 10f).dp)
                                        .size((24f / curScale).coerceIn(14f, 44f).dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.lockedBadge,
                                            tint = Color.White,
                                            modifier = Modifier.size((13f / curScale).coerceIn(8f, 24f).dp)
                                        )
                                    }
                                }
                            }

                            if (isSelected && !item.isLocked && !cardsLocked) {
                                val curScale = max(
                                    (item.widthDp * quantizedHandleZoom * densityPx) / wPx.toFloat(),
                                    (heightDp * quantizedHandleZoom * densityPx) / hPx.toFloat()
                                ).coerceAtLeast(0.18f)
                                val handleSizeDp = (34f / curScale).coerceIn(18f, 68f).dp
                                val handlePadDp = (4f / curScale).coerceIn(1f, 10f).dp
                                val handleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                val latestOnResize by rememberUpdatedState(onResizeItemBy)
                                val latestOnSetRotation by rememberUpdatedState(onSetItemRotation)
                                val latestOnRecord by rememberUpdatedState(onRecordDragSnapshot)
                                val latestOnPersist by rememberUpdatedState(onPersistBoard)
                                val latestOnCancel by rememberUpdatedState(onCancelDragSnapshot)
                                if (!item.isYouTubeCard) {
                                    val rotateHandleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        border = BorderStroke(
                                            width = (1.5f / curScale).coerceIn(1f, 3f).dp,
                                            color = highlightColor
                                        ),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(handlePadDp)
                                            .size(handleSizeDp)
                                            .testTag("floating_board_rotate_handle_${item.id}")
                                            .onGloballyPositioned { rotateHandleCoordsRef[0] = it }
                                            .pointerInput(item.id, cardsLocked, item.isLocked) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    if (latestCardsLocked || latestItem.isLocked ||
                                                        pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                    ) {
                                                        return@awaitEachGesture
                                                    }
                                                    down.consume()
                                                    pointerState.pendingChildDragCount++
                                                    val pointerId = down.id
                                                    fun resolveBoardLocal(idValue: Long, localPos: Offset): Offset {
                                                        pointerState.pointerRootPositions[idValue]?.let { return it }
                                                        val bc = boardCanvasCoordsRef[0]
                                                        val hc = rotateHandleCoordsRef[0]
                                                        return if (bc != null && bc.isAttached && hc != null && hc.isAttached) {
                                                            bc.localPositionOf(hc, localPos)
                                                        } else {
                                                            localPos
                                                        }
                                                    }
                                                    val startLocal = resolveBoardLocal(pointerId.value, down.position)
                                                    val startItem = latestItem
                                                    val centerLocal = computeBoardItemCenterLocalPx(
                                                        itemX = startItem.x,
                                                        itemY = startItem.y,
                                                        itemWidthDp = startItem.widthDp,
                                                        itemAspectRatio = startItem.aspectRatio,
                                                        zoom = latestZoom,
                                                        panXPx = latestPanX,
                                                        panYPx = latestPanY,
                                                        densityPx = densityPx
                                                    )
                                                    var prevPointerDeg = Math.toDegrees(
                                                        atan2(
                                                            (startLocal.y - centerLocal.y).toDouble(),
                                                            (startLocal.x - centerLocal.x).toDouble()
                                                        )
                                                    ).toFloat()
                                                    var accumAngleDeg = startItem.rotationDeg
                                                    var lastAppliedDeg = accumAngleDeg
                                                    var started = false
                                                    var aborted = false
                                                    val abortCb: () -> Unit = {
                                                        if (!aborted) {
                                                            aborted = true
                                                            if (started) {
                                                                started = false
                                                                latestOnCancel()
                                                            }
                                                        }
                                                    }
                                                    pointerState.activeDragAborts.add(abortCb)
                                                    try {
                                                        while (true) {
                                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                                            if (aborted || latestCardsLocked || latestItem.isLocked ||
                                                                event.changes.count { it.pressed } > 1 ||
                                                                pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                            ) {
                                                                abortCb()
                                                                return@awaitEachGesture
                                                            }
                                                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                            if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                                                change.consume()
                                                                if (started && !aborted) {
                                                                    started = false
                                                                    latestOnSetRotation(latestItem.id, lastAppliedDeg, true)
                                                                }
                                                                return@awaitEachGesture
                                                            }
                                                            val curLocal = resolveBoardLocal(pointerId.value, change.position)
                                                            if (!started && (curLocal - startLocal).getDistance() >= 2.5f * densityPx) {
                                                                started = true
                                                                latestOnRecord()
                                                            }
                                                            change.consume()
                                                            if (started && !aborted) {
                                                                val curItem = latestItem
                                                                val curCenterLocal = computeBoardItemCenterLocalPx(
                                                                    itemX = curItem.x,
                                                                    itemY = curItem.y,
                                                                    itemWidthDp = curItem.widthDp,
                                                                    itemAspectRatio = curItem.aspectRatio,
                                                                    zoom = latestZoom,
                                                                    panXPx = latestPanX,
                                                                    panYPx = latestPanY,
                                                                    densityPx = densityPx
                                                                )
                                                                val dx = (curLocal.x - curCenterLocal.x).toDouble()
                                                                val dy = (curLocal.y - curCenterLocal.y).toDouble()
                                                                if (hypot(dx, dy) >= (6f * densityPx).toDouble()) {
                                                                    val curPointerDeg = Math.toDegrees(atan2(dy, dx)).toFloat()
                                                                    val (nextAngle, updatedPointerDeg) = advanceBoardRotationDeg(
                                                                        prevPointerDeg = prevPointerDeg,
                                                                        curPointerDeg = curPointerDeg,
                                                                        currentAccumDeg = accumAngleDeg
                                                                    )
                                                                    prevPointerDeg = updatedPointerDeg
                                                                    accumAngleDeg = nextAngle
                                                                    var angleDiff = abs(nextAngle - lastAppliedDeg)
                                                                    if (angleDiff > 180f) angleDiff = 360f - angleDiff
                                                                    if (angleDiff >= 0.25f) {
                                                                        lastAppliedDeg = nextAngle
                                                                        latestOnSetRotation(curItem.id, nextAngle, false)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } finally {
                                                        if (pointerState.pendingChildDragCount > 0) {
                                                            pointerState.pendingChildDragCount--
                                                        }
                                                        pointerState.activeDragAborts.remove(abortCb)
                                                    }
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.RotateRight,
                                                contentDescription = strings.cardsRotateDesc,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size((15f / curScale).coerceIn(9f, 34f).dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = highlightColor,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(handlePadDp)
                                        .size(handleSizeDp)
                                        .onGloballyPositioned { handleCoordsRef[0] = it }
                                        .pointerInput(item.id, cardsLocked, item.isLocked) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                if (latestCardsLocked || latestItem.isLocked ||
                                                    pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                ) {
                                                    return@awaitEachGesture
                                                }
                                                down.consume()
                                                pointerState.pendingChildDragCount++
                                                val pointerId = down.id
                                                val startWidthDp = latestItem.widthDp
                                                var lastAppliedWidthDp = startWidthDp.coerceIn(84f, 520f)
                                                latchedWidthDp = startWidthDp
                                                isResizingItem = true
                                                fun resolveResizeLocal(idValue: Long, localPos: Offset): Offset {
                                                    pointerState.pointerRootPositions[idValue]?.let { return it }
                                                    val bc = boardCanvasCoordsRef[0]
                                                    val hc = handleCoordsRef[0]
                                                    return if (bc != null && bc.isAttached && hc != null && hc.isAttached) {
                                                        bc.localPositionOf(hc, localPos)
                                                    } else {
                                                        localPos
                                                    }
                                                }
                                                val startRoot = resolveResizeLocal(pointerId.value, down.position)
                                                var started = false
                                                var aborted = false
                                                val abortCb: () -> Unit = {
                                                    if (!aborted) {
                                                        aborted = true
                                                        if (started) {
                                                            started = false
                                                            latestOnCancel()
                                                        }
                                                    }
                                                }
                                                pointerState.activeDragAborts.add(abortCb)
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                                        if (aborted || latestCardsLocked || latestItem.isLocked ||
                                                            event.changes.count { it.pressed } > 1 ||
                                                            pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                        ) {
                                                            abortCb()
                                                            return@awaitEachGesture
                                                        }
                                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                        if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                                            change.consume()
                                                            if (started && !aborted) {
                                                                started = false
                                                                latestOnPersist()
                                                            }
                                                            return@awaitEachGesture
                                                        }
                                                        val curRoot = resolveResizeLocal(pointerId.value, change.position)
                                                        val totalRootDelta = curRoot - startRoot
                                                        if (!started) {
                                                            if (totalRootDelta.getDistance() >= 2.5f * densityPx) {
                                                                started = true
                                                                latestOnRecord()
                                                            }
                                                        }
                                                        if (started && !aborted) {
                                                            change.consume()
                                                            val pxPerBoardDp = (latestZoom * densityPx).coerceAtLeast(0.05f)
                                                            val cur = latestItem
                                                            val r = cur.aspectRatio.coerceIn(0.20f, 5.0f)
                                                            val rad = Math.toRadians(cur.rotationDeg.toDouble())
                                                            val cosA = cos(rad).toFloat()
                                                            val sinA = sin(rad).toFloat()
                                                            val worldDx = totalRootDelta.x / pxPerBoardDp
                                                            val worldDy = totalRootDelta.y / pxPerBoardDp
                                                            val localDx = worldDx * cosA + worldDy * sinA
                                                            val localDyAsWidth = (-worldDx * sinA + worldDy * cosA) * r
                                                            val deltaFromStart = (localDx * 0.65f + localDyAsWidth * 0.35f)
                                                            val targetW = (startWidthDp + deltaFromStart).coerceIn(84f, 520f)
                                                            val stepDelta = targetW - lastAppliedWidthDp
                                                            if (abs(stepDelta) >= 0.25f) {
                                                                lastAppliedWidthDp = targetW
                                                                latestOnResize(cur.id, stepDelta)
                                                            }
                                                        } else {
                                                            change.consume()
                                                        }
                                                    }
                                                } finally {
                                                    isResizingItem = false
                                                    if (pointerState.pendingChildDragCount > 0) {
                                                        pointerState.pendingChildDragCount--
                                                    }
                                                    pointerState.activeDragAborts.remove(abortCb)
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInFull,
                                            contentDescription = strings.boardFloatingResizeDesc,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size((15f / curScale).coerceIn(9f, 34f).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Group Header Badges
            sortedGroups.forEach { group ->
                val isGroupSelected = !isTouchLocked && selection == FloatingBoardSelection.Group(group.id)
                if (!isGroupSelected && group.id !in visibleGroupIds) return@forEach

                key("fgrphdr_${group.id}") {
                    val frameColor = remember(group.colorHex) { group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38) }
                    val layoutZoom = quantizedGroupLayoutZoom
                    val maxBadgeW = (group.widthDp * layoutZoom).coerceIn(56f, 800f)
                    val members = remember(group.memberIds) { group.memberIds.toSet() }
                    val hasLockedMembers = remember(items, notes, members) {
                        items.any { it.id in members && it.isLocked } ||
                            notes.any { it.id in members && it.isLocked }
                    }
                    val latestGroup by rememberUpdatedState(group)
                    val latestLayoutZoom by rememberUpdatedState(layoutZoom)

                    val badgeShape = RoundedCornerShape(
                        topStart = (10f * layoutZoom).coerceIn(3f, 12f).dp,
                        bottomEnd = (10f * layoutZoom).coerceIn(3f, 12f).dp
                    )
                    Box(
                        modifier = Modifier
                            .zIndex(100f)
                            .graphicsLayer {
                                val z = latestZoom
                                val es = if (layoutZoom > 0f) z / layoutZoom else 1f
                                translationX = group.x * z * densityPx + latestPanX
                                translationY = group.y * z * densityPx + latestPanY
                                scaleX = es
                                scaleY = es
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .overlayMaxWidth(maxBadgeW.dp)
                            .clip(badgeShape)
                            .background(frameColor.copy(alpha = 0.94f), badgeShape)
                            .pointerInput(group.id) {
                                detectOverlaySingleTap(
                                    pointerState = pointerState,
                                    localScaleProvider = {
                                        val lz = latestLayoutZoom
                                        (if (lz > 0f) latestZoom / lz else 1f).coerceAtLeast(0.01f)
                                    },
                                    onTap = {
                                        latestOnSelectionChange(FloatingBoardSelection.Group(latestGroup.id))
                                    }
                                )
                            }
                            .then(
                                run {
                                    val canDragBadge = !cardsLocked && !group.isLocked && !hasLockedMembers
                                    val latestCanDragBadge by rememberUpdatedState(canDragBadge)
                                    if (canDragBadge) {
                                        Modifier.pointerInput(group.id, canDragBadge) {
                                            var prevSel: FloatingBoardSelection? = null
                                            detectOverlaySingleDrag(
                                                pointerState = pointerState,
                                                canStartDrag = { latestCanDragBadge && !latestCardsLocked && !latestGroup.isLocked },
                                                localScaleProvider = {
                                                    val lz = latestLayoutZoom
                                                    if (lz > 0f) latestZoom / lz else 1f
                                                },
                                                onDragStart = {
                                                    onRecordDragSnapshot()
                                                    prevSel = latestSelection
                                                    onSelectionChange(FloatingBoardSelection.Group(latestGroup.id))
                                                },
                                                onDragEnd = onPersistBoard,
                                                onDragCancel = {
                                                    onSelectionChange(prevSel)
                                                    onCancelDragSnapshot()
                                                }
                                            ) { d ->
                                                val zn = latestLayoutZoom
                                                val dx = with(density) { (d.x / zn).toDp().value }
                                                val dy = with(density) { (d.y / zn).toDp().value }
                                                onMoveGroupBy(latestGroup.id, dx, dy)
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                }
                            )
                    ) {
                        val tint = frameColor.contrastingTextColor()
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (group.isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = strings.lockedBadge,
                                    tint = tint,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Notes & Color Swatch Cards
            sortedNotes.forEach { note ->
                val isSelected = !isTouchLocked && selection == FloatingBoardSelection.Note(note.id)
                if (!isSelected && note.id !in visibleNoteIds) return@forEach

                key("fnote_${note.id}") {
                    val layoutZoom = overlayLayoutScale(note.widthDp, densityPx)
                    val quantizedExtraScale = if (layoutZoom > 0f) quantizedHandleZoom / layoutZoom else 1f
                    val displayW = note.widthDp * layoutZoom
                    val rawBg = remember(note.colorHex) { note.colorHex.toComposeColorOrNull() } ?: MaterialTheme.colorScheme.surfaceContainer
                    val noteBg = if (globalGrayscale) {
                        val lum = (0.299f * rawBg.red + 0.587f * rawBg.green + 0.114f * rawBg.blue).coerceIn(0f, 1f)
                        Color(lum, lum, lum, rawBg.alpha)
                    } else {
                        rawBg
                    }
                    val noteFg = remember(note.textColorHex) { note.textColorHex.toComposeColorOrNull() } ?: noteBg.contrastingTextColor()
                    val isColorCard = isBoardColorSwatchNote(note.text, note.colorHex)
                    val latestNote by rememberUpdatedState(note)
                    val latestLayoutZoom by rememberUpdatedState(layoutZoom)

                    val noteCornerDp = (10f * layoutZoom).coerceIn(1.5f, 14f).dp
                    val notePadDp = (11f * layoutZoom).coerceIn(1f, 16f).dp
                    val noteFontSp = (note.fontSizeSp * layoutZoom).coerceIn(2f, 40f).sp

                    Surface(
                        modifier = Modifier
                            .zIndex(if (activeDraggedNoteId == note.id) 260f else 200f)
                            .graphicsLayer {
                                val z = latestZoom
                                val es = if (layoutZoom > 0f) z / layoutZoom else 1f
                                translationX = note.x * z * densityPx + latestPanX
                                translationY = note.y * z * densityPx + latestPanY
                                scaleX = es
                                scaleY = es
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .overlayFixedWidth(displayW.dp)
                            .pointerInput(note.id) {
                                detectOverlaySingleTap(
                                    pointerState = pointerState,
                                    localScaleProvider = {
                                        val lz = latestLayoutZoom
                                        (if (lz > 0f) latestZoom / lz else 1f).coerceAtLeast(0.01f)
                                    },
                                    onTap = {
                                        latestOnSelectionChange(FloatingBoardSelection.Note(latestNote.id))
                                        if (!latestCardsLocked && !latestNote.isLocked) {
                                            latestOnBringNoteToFront(latestNote.id)
                                        }
                                    },
                                    onDoubleTap = {
                                        if (!latestCardsLocked && !latestNote.isLocked && !isColorCard) {
                                            latestOnSelectionChange(FloatingBoardSelection.Note(latestNote.id))
                                            onEditNoteRequest(latestNote)
                                        }
                                    }
                                )
                            }
                            .then(
                                run {
                                    val canDragNote = !cardsLocked && !note.isLocked
                                    val latestCanDragNote by rememberUpdatedState(canDragNote)
                                    if (canDragNote) {
                                        Modifier.pointerInput(note.id, canDragNote) {
                                            var rawX = 0f
                                            var rawY = 0f
                                            var prevSel: FloatingBoardSelection? = null
                                            detectOverlaySingleDrag(
                                                pointerState = pointerState,
                                                canStartDrag = { latestCanDragNote && !latestCardsLocked && !latestNote.isLocked },
                                                localScaleProvider = {
                                                    val lz = latestLayoutZoom
                                                    if (lz > 0f) latestZoom / lz else 1f
                                                },
                                                onDragStart = {
                                                    onRecordDragSnapshot()
                                                    activeDraggedNoteId = latestNote.id
                                                    rawX = latestNote.x
                                                    rawY = latestNote.y
                                                    prevSel = latestSelection
                                                    onSelectionChange(FloatingBoardSelection.Note(latestNote.id))
                                                },
                                                onDragEnd = {
                                                    activeDraggedNoteId = null
                                                    onBringNoteToFront(latestNote.id)
                                                    onPersistBoard()
                                                },
                                                onDragCancel = {
                                                    activeDraggedNoteId = null
                                                    onSelectionChange(prevSel)
                                                    onCancelDragSnapshot()
                                                }
                                            ) { d ->
                                                val zn = latestLayoutZoom
                                                rawX += with(density) { (d.x / zn).toDp().value }
                                                rawY += with(density) { (d.y / zn).toDp().value }
                                                onSetNotePosition(latestNote.id, rawX, rawY)
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                }
                            )
                            .testTag("floating_board_note_${note.id}"),
                        shape = RoundedCornerShape(noteCornerDp),
                        color = noteBg,
                        border = BorderStroke(
                            width = ((if (isSelected) 2f else 1f) / quantizedExtraScale).coerceIn(0.6f, 2.2f).dp,
                            color = if (isSelected) highlightColor else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isColorCard) Modifier.heightIn(min = (displayW * 0.68f).dp)
                                    else Modifier
                                )
                                .padding(notePadDp)
                        ) {
                            Text(
                                text = note.text,
                                color = noteFg,
                                fontSize = noteFontSp,
                                lineHeight = (note.fontSizeSp * 1.3f * layoutZoom).coerceIn(2.6f, 52f).sp,
                                fontFamily = if (isColorCard) FontFamily.Monospace else null,
                                fontWeight = if (note.isBold || isColorCard) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (note.isItalic) FontStyle.Italic else FontStyle.Normal,
                                textAlign = when (note.textAlign) {
                                    "CENTER" -> TextAlign.Center
                                    "END" -> TextAlign.End
                                    else -> TextAlign.Start
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(if (isColorCard) Alignment.BottomCenter else Alignment.TopStart)
                            )
                            if (isSelected && !note.isLocked && !cardsLocked) {
                                val noteHandleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                val latestOnResizeNote by rememberUpdatedState(onResizeNoteBy)
                                val latestOnRecordNote by rememberUpdatedState(onRecordDragSnapshot)
                                val latestOnPersistNote by rememberUpdatedState(onPersistBoard)
                                val latestOnCancelNote by rememberUpdatedState(onCancelDragSnapshot)
                                Surface(
                                    shape = CircleShape,
                                    color = highlightColor,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size((24f / quantizedExtraScale).coerceIn(12f, 44f).dp)
                                        .onGloballyPositioned { noteHandleCoordsRef[0] = it }
                                        .pointerInput(note.id, cardsLocked, note.isLocked) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                if (latestCardsLocked || latestNote.isLocked ||
                                                    pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                ) {
                                                    return@awaitEachGesture
                                                }
                                                down.consume()
                                                pointerState.pendingChildDragCount++
                                                val pointerId = down.id
                                                fun resolveNoteLocal(idValue: Long, localPos: Offset): Offset {
                                                    pointerState.pointerRootPositions[idValue]?.let { return it }
                                                    val bc = boardCanvasCoordsRef[0]
                                                    val hc = noteHandleCoordsRef[0]
                                                    return if (bc != null && bc.isAttached && hc != null && hc.isAttached) {
                                                        bc.localPositionOf(hc, localPos)
                                                    } else {
                                                        localPos
                                                    }
                                                }
                                                val startRoot = resolveNoteLocal(pointerId.value, down.position)
                                                val startWidthDp = latestNote.widthDp
                                                var lastAppliedNoteWidthDp = startWidthDp.coerceIn(110f, 360f)
                                                var started = false
                                                var aborted = false
                                                val abortCb: () -> Unit = {
                                                    if (!aborted) {
                                                        aborted = true
                                                        if (started) {
                                                            started = false
                                                            latestOnCancelNote()
                                                        }
                                                    }
                                                }
                                                pointerState.activeDragAborts.add(abortCb)
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                                        if (aborted || latestCardsLocked || latestNote.isLocked ||
                                                            event.changes.count { it.pressed } > 1 ||
                                                            pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                                                        ) {
                                                            abortCb()
                                                            return@awaitEachGesture
                                                        }
                                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                        if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                                            change.consume()
                                                            if (started && !aborted) {
                                                                started = false
                                                                latestOnPersistNote()
                                                            }
                                                            return@awaitEachGesture
                                                        }
                                                        change.consume()
                                                        val curRoot = resolveNoteLocal(pointerId.value, change.position)
                                                        val totalRootDelta = curRoot - startRoot
                                                        if (!started && totalRootDelta.getDistance() >= 2.5f * densityPx) {
                                                            started = true
                                                            latestOnRecordNote()
                                                        }
                                                        if (started && !aborted) {
                                                            val pxPerBoardDp = (latestZoom * densityPx).coerceAtLeast(0.05f)
                                                            val deltaFromStart = totalRootDelta.x / pxPerBoardDp
                                                            val targetW = (startWidthDp + deltaFromStart).coerceIn(110f, 360f)
                                                            val stepDelta = targetW - lastAppliedNoteWidthDp
                                                            if (abs(stepDelta) >= 0.25f) {
                                                                lastAppliedNoteWidthDp = targetW
                                                                latestOnResizeNote(latestNote.id, stepDelta)
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    if (pointerState.pendingChildDragCount > 0) {
                                                        pointerState.pendingChildDragCount--
                                                    }
                                                    pointerState.activeDragAborts.remove(abortCb)
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInFull,
                                            contentDescription = strings.boardFloatingResizeDesc,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size((12f / quantizedExtraScale).coerceIn(7f, 22f).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty board hint
        if (items.isEmpty() && notes.isEmpty() && !isTouchLocked) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dashboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = strings.boardEmptyHint,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Active Board Eyedropper gesture overlay (reuses exact UV/mirror/rotation/pixel sampling)
        if (eyedropperActive && !isTouchLocked) {
            BoardEyedropperGestureLayer(
                viewportSize = viewportSize,
                boardPanX = boardPanX,
                boardPanY = boardPanY,
                boardZoom = boardZoom,
                items = items,
                notes = notes,
                globalGrayscale = globalGrayscale,
                boardBgColor = boardBg,
                sampledHex = sampledHex,
                onSampledHexChange = onSampledHexChange,
                onDismiss = onDismissEyedropper,
                enableBackHandler = false
            )
        }
    }
}

private suspend fun PointerInputScope.detectOverlayCanvasGestures(
    pointerState: FloatingPointerState,
    onGestureEnd: () -> Unit = {},
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit
) {
    awaitEachGesture {
        var zoom = 1f
        var pan = Offset.Zero
        var pastSlop = false
        val slop = viewConfiguration.touchSlop
        var sawMultiTouch = false

        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size > 1 || pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) {
                sawMultiTouch = true
            }
            val anyConsumed = event.changes.any { it.isConsumed }
            val waitingForChild = pressed.size == 1 && !sawMultiTouch && pointerState.pendingChildDragCount > 0
            if ((!sawMultiTouch && anyConsumed) || waitingForChild) {
                zoom = 1f
                pan = Offset.Zero
                pastSlop = false
                continue
            }
            val zoomChange = if (pressed.size >= 2) event.calculateZoom() else 1f
            val panChange = if (sawMultiTouch && pressed.size < 2) Offset.Zero else event.calculatePan()
            if (!pastSlop) {
                zoom *= zoomChange
                pan += panChange
                val cs = event.calculateCentroidSize(useCurrent = false)
                if (abs(1f - zoom) * cs > slop || pan.getDistance() > slop) {
                    pastSlop = true
                }
            }
            if (pastSlop) {
                val centroid = event.calculateCentroid(useCurrent = false)
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    onGesture(centroid, panChange, zoomChange)
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (sawMultiTouch) {
            onGestureEnd()
        }
    }
}

private suspend fun PointerInputScope.detectOverlaySingleTap(
    pointerState: FloatingPointerState,
    localScaleProvider: () -> Float = { 1f },
    onTap: (Offset) -> Unit,
    onDoubleTap: (() -> Unit)? = null
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) return@awaitEachGesture
        val start = down.position
        val id = down.id
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.changes.count { it.pressed } > 1 || pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) {
                cancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == id } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                if (pointerState.hadMultiTouchInGesture || change.isConsumed) {
                    cancelled = true
                } else {
                    change.consume()
                }
                break
            }
            val effSlop = viewConfiguration.touchSlop / localScaleProvider().coerceAtLeast(0.01f)
            if ((change.position - start).getDistance() > effSlop) {
                cancelled = true
                break
            }
        }
        if (cancelled) return@awaitEachGesture
        if (onDoubleTap == null) {
            onTap(start)
            return@awaitEachGesture
        }
        val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
            awaitFirstDown(requireUnconsumed = false)
        }
        if (secondDown == null) {
            if (!pointerState.hadMultiTouchInGesture) onTap(start)
            return@awaitEachGesture
        }
        val secondStart = secondDown.position
        val secondId = secondDown.id
        var secondCancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.changes.count { it.pressed } > 1 || pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) {
                secondCancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == secondId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                if (pointerState.hadMultiTouchInGesture || change.isConsumed) secondCancelled = true else change.consume()
                break
            }
            val effSlop = viewConfiguration.touchSlop / localScaleProvider().coerceAtLeast(0.01f)
            if ((change.position - secondStart).getDistance() > effSlop) {
                secondCancelled = true
                break
            }
        }
        if (!secondCancelled && !pointerState.hadMultiTouchInGesture) {
            onDoubleTap()
        }
    }
}

private suspend fun PointerInputScope.detectOverlaySingleDrag(
    pointerState: FloatingPointerState,
    requireUnconsumedDown: Boolean = true,
    consumeDownImmediately: Boolean = false,
    canStartDrag: () -> Boolean = { true },
    localScaleProvider: () -> Float = { 1f },
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDrag: (Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = requireUnconsumedDown)
        if (!canStartDrag() || pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) {
            return@awaitEachGesture
        }
        if (consumeDownImmediately) down.consume()

        val id = down.id
        val downTime = down.uptimeMillis
        val disambigMs = if (consumeDownImmediately) 0L else 85L
        var started = false
        var aborted = false
        var total = Offset.Zero
        val slop = viewConfiguration.touchSlop
        var registered = false
        if (!consumeDownImmediately) {
            pointerState.pendingChildDragCount++
            registered = true
        }
        val release: () -> Unit = {
            if (registered) {
                registered = false
                if (pointerState.pendingChildDragCount > 0) pointerState.pendingChildDragCount--
            }
        }
        val abortCb: () -> Unit = {
            if (!aborted) {
                aborted = true
                release()
                if (started) {
                    started = false
                    onDragCancel()
                }
            }
        }
        pointerState.activeDragAborts.add(abortCb)
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (aborted || !canStartDrag() || event.changes.count { it.pressed } > 1 ||
                    pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture
                ) {
                    abortCb()
                    return@awaitEachGesture
                }
                val change = event.changes.firstOrNull { it.id == id } ?: break
                if (requireUnconsumedDown && !started && change.isConsumed) {
                    release()
                    return@awaitEachGesture
                }
                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                    release()
                    if (started && !aborted && !pointerState.hadMultiTouchInGesture) {
                        change.consume()
                        started = false
                        onDragEnd()
                    }
                    return@awaitEachGesture
                }
                val delta = change.position - change.previousPosition
                if (!started) {
                    total += delta
                    val effSlop = slop / localScaleProvider().coerceAtLeast(0.02f)
                    if (total.getDistance() > effSlop && (change.uptimeMillis - downTime) >= disambigMs) {
                        if (aborted || !canStartDrag() || pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture) {
                            abortCb()
                            return@awaitEachGesture
                        }
                        started = true
                        release()
                        change.consume()
                        onDragStart()
                        if (!aborted && canStartDrag() && delta != Offset.Zero) onDrag(delta)
                    }
                } else if (delta != Offset.Zero) {
                    if (!canStartDrag()) {
                        abortCb()
                        return@awaitEachGesture
                    }
                    change.consume()
                    onDrag(delta)
                }
            }
        } finally {
            release()
            pointerState.activeDragAborts.remove(abortCb)
        }
    }
}
