package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import com.example.data.AnimatedImageDecoderFactory
import com.example.data.BoardZoomIndicatorMode
import com.example.data.ClipboardImageHelper
import com.example.data.FileMetaCache
import com.example.data.ImageFormatUtils
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.data.PinterestImportProgress
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.YouTubeUrlParser
import com.example.model.contrastingTextColor
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import com.example.model.CharacterPaletteGenerator
import com.example.model.advanceBoardRotationDeg
import com.example.model.computeBoardItemCenterLocalPx
import com.example.model.rotatedBoundsExtents
import com.example.ui.components.AddYouTubeCardDialog
import com.example.ui.components.BoardCropCompressDialog
import com.example.ui.components.BoardEyedropperBottomDock
import com.example.ui.components.BoardEyedropperGestureLayer
import com.example.ui.components.CroppedBoardImage
import com.example.ui.components.FbxStaticThumbnail
import com.example.ui.components.YouTubeCardPlayer
import com.example.ui.components.isBoardColorSwatchNote
import com.example.ui.components.BoardFullscreenDialog
import com.example.ui.components.BoardGroupDialog
import com.example.ui.components.BoardLibrarySheet
import com.example.ui.components.BoardNoteEditorDialog
import com.example.ui.components.PinterestImportDialog
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.components.PixelatedImageHelper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.overlay.FloatingBoardService
import com.example.overlay.FloatingImagesService
import com.example.ui.viewmodel.BoardViewportState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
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
import kotlin.math.sqrt

private const val MAX_BOARD_LAYOUT_PX = 2048f
private const val MAX_BOARD_CONSTRAINT_PX = 16_384

private fun stableBoardElementLayoutScale(
    maxDimDp: Float,
    density: Float,
    maxLayoutPx: Float = MAX_BOARD_LAYOUT_PX
): Float {
    val dimPx = maxDimDp.coerceAtLeast(1f) * density
    return if (dimPx > maxLayoutPx) {
        (maxLayoutPx / dimPx).coerceAtLeast(0.01f)
    } else {
        1f
    }
}

/**
 * Measures every board world child (groups, images, headers, notes) with strictly infinite
 * constraints so Compose's LayoutNode never clamps oversized items to the screen viewport or
 * applies automatic centering offset (`apparentToRealOffset`) during zoom.
 */
@Composable
private fun UnboundedBoardWorldLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val unbounded = Constraints(
            minWidth = 0,
            maxWidth = Constraints.Infinity,
            minHeight = 0,
            maxHeight = Constraints.Infinity
        )
        val placeables = measurables.map { it.measure(unbounded) }
        layout(
            width = constraints.maxWidth.coerceAtLeast(0),
            height = constraints.maxHeight.coerceAtLeast(0)
        ) {
            placeables.forEach { it.place(0, 0) }
        }
    }
}

private fun Modifier.unboundedFixedSizePx(widthPx: Int, heightPx: Int): Modifier = this.layout { measurable, _ ->
    val w = widthPx.coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
    val h = heightPx.coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(w, h) { placeable.place(0, 0) }
}

private fun Modifier.unboundedFixedWidth(width: Dp): Modifier = this.layout { measurable, constraints ->
    val w = width.roundToPx().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
    val placeable = measurable.measure(
        constraints.copy(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity)
    )
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private fun Modifier.unboundedMaxWidth(maxWidth: Dp): Modifier = this.layout { measurable, constraints ->
    val maxW = maxWidth.roundToPx().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
    val placeable = measurable.measure(
        constraints.copy(minWidth = 0, maxWidth = maxW, minHeight = 0, maxHeight = Constraints.Infinity)
    )
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private sealed interface BoardSelection {
    data class Image(val id: String) : BoardSelection
    data class Note(val id: String) : BoardSelection
    data class Group(val id: String) : BoardSelection
}

internal data class SnapBounds(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

internal data class SnapOutcome(
    val x: Float,
    val y: Float,
    val guideX: Float?,
    val guideY: Float?
)

internal data class ResizeSnapOutcome(
    val widthDp: Float,
    val guideX: Float?,
    val guideY: Float?
)

private data class PendingBlurExport(
    val filePath: String,
    val radius: Float,
    val cropLeft: Float,
    val cropTop: Float,
    val cropRight: Float,
    val cropBottom: Float
)

private class BoardPointerState {
    var pressedCount: Int = 0
    var prevPressedCount: Int = 0
    var hadMultiTouchInGesture: Boolean = false
    var pendingChildDragCount: Int = 0
    val activeDragAborts = mutableSetOf<() -> Unit>()
    val pointerRootPositions = HashMap<Long, Offset>()
}

@Composable
fun PureRefBoardScreen(
    boards: List<BoardWorkspace>,
    activeBoard: BoardWorkspace,
    isFullscreen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onToggleFullscreen: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRecordDragSnapshot: () -> Unit,
    onCancelDragSnapshot: () -> Unit = {},
    onSelectBoard: (String) -> Unit,
    onCreateBoard: (String) -> Unit,
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit = {},
    onDeleteBoard: (String) -> Unit,
    onImportUris: (List<Uri>, Boolean, Float?, Float?) -> Unit,
    onAddYouTubeVideo: (videoId: String, title: String?, lockNewImages: Boolean, centerX: Float?, centerY: Float?) -> Unit = { _, _, _, _, _ -> },
    onSetItemPosition: (String, Float, Float) -> Unit,
    onMoveSelectionBy: (Set<String>, Float, Float) -> Unit,
    onMoveGroupBy: (String, Float, Float) -> Unit,
    onResizeItemBy: (String, Float) -> Unit,
    onSetNotePosition: (String, Float, Float) -> Unit,
    onResizeNoteBy: (String, Float) -> Unit,
    onPersistBoard: () -> Unit,
    onBringItemToFront: (String) -> Unit,
    onToggleMirror: (String) -> Unit,
    onRotateItem: (String) -> Unit,
    onSetItemRotation: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    onSetItemAspectRatio: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    onSetItemCrop: (String, Float, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _ -> },
    onCompressItemImage: (String, Int, Int) -> Unit = { _, _, _ -> },
    onToggleGrayscale: (String) -> Unit,
    onSetItemOpacity: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    onToggleLock: (String) -> Unit,
    onToggleLockAll: (Boolean) -> Unit,
    onDuplicateItems: (Set<String>, (List<String>) -> Unit) -> Unit = { _, _ -> },
    onDeleteItem: (String) -> Unit,
    onDeleteSelection: (Set<String>, Set<String>) -> Unit = { _, _ -> },
    onAddNote: (String, String, Float, String, Boolean, Boolean, String, Float?, Float?) -> Unit,
    onUpdateNote: (String, String, String, Float, String, Boolean, Boolean, String) -> Unit,
    onBringNoteToFront: (String) -> Unit,
    onToggleNoteLock: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onGroupSelection: (String, Set<String>, String) -> Unit,
    onUpdateGroup: (String, String, String, Boolean) -> Unit,
    onToggleGroupLock: (String) -> Unit,
    onUngroup: (String) -> Unit,
    onArrangeGrid: (Int) -> Unit,
    onCyclePixelDim: (String) -> Unit = {},
    showCardBlur: Boolean = true,
    hideFilterSavePngButtons: Boolean = true,
    boardZoomIndicatorMode: BoardZoomIndicatorMode = BoardZoomIndicatorMode.OFF,
    showFbxImport: Boolean = false,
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
    onToggleBlur: (String) -> Unit = {},
    onSetItemBlur: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    defaultBlurIntensity: Float = 18f,
    onSendBoardToCards: () -> Unit = {},
    getSavedViewport: (String) -> BoardViewportState? = { null },
    onSaveViewport: (String, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    isPinterestImporting: Boolean = false,
    pinterestImportProgress: PinterestImportProgress? = null,
    onImportPinterestBoard: (String, Float?, Float?, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    val items = activeBoard.items
    val notes = activeBoard.notes
    val groups = activeBoard.groups
    val allElementsLocked = remember(items, notes) {
        (items.isNotEmpty() || notes.isNotEmpty()) &&
            items.all { it.isLocked } &&
            notes.all { it.isLocked }
    }

    var lockNewImports by remember(activeBoard.id) { mutableStateOf(false) }
    val effectiveLockAll = allElementsLocked || (items.isEmpty() && notes.isEmpty() && lockNewImports)

    var pendingPixelExport by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var pendingBlurExport by remember { mutableStateOf<PendingBlurExport?>(null) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    pendingDeleteAction?.let { action ->
        com.example.ui.components.ConfirmDeleteDialog(
            onConfirm = {
                action()
                pendingDeleteAction = null
            },
            onDismiss = { pendingDeleteAction = null }
        )
    }

    val pixelPngCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val pending = pendingPixelExport
            pendingPixelExport = null
            if (uri != null && pending != null) {
                scope.launch {
                    PixelatedImageHelper.exportPixelatedPngToGalleryOrUri(
                        context = context,
                        sourceFilePath = pending.first,
                        gridDim = pending.second,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    val blurPngCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val pending = pendingBlurExport
            pendingBlurExport = null
            if (uri != null && pending != null) {
                scope.launch {
                    PixelatedImageHelper.exportBlurredPngToGalleryOrUri(
                        context = context,
                        sourceFilePath = pending.filePath,
                        radius = pending.radius,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg,
                        cropLeft = pending.cropLeft,
                        cropTop = pending.cropTop,
                        cropRight = pending.cropRight,
                        cropBottom = pending.cropBottom
                    )
                        .onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    fun exportBoardPixelPng(filePath: String, pixelDim: Int) {
        if (!isValidPixelGridCode(pixelDim)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                PixelatedImageHelper.exportPixelatedPngToGalleryOrUri(
                    context = context,
                    sourceFilePath = filePath,
                    gridDim = pixelDim,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingPixelExport = filePath to pixelDim
            pixelPngCreateDocLauncher.launch("wiggle_pixel_${formatPixelGridLabel(pixelDim)}_${System.currentTimeMillis()}.png")
        }
    }

    fun exportBoardBlurPng(
        filePath: String,
        blurRadius: Float,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ) {
        if (blurRadius <= 0.5f) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                PixelatedImageHelper.exportBlurredPngToGalleryOrUri(
                    context = context,
                    sourceFilePath = filePath,
                    radius = blurRadius,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg,
                    cropLeft = cropLeft,
                    cropTop = cropTop,
                    cropRight = cropRight,
                    cropBottom = cropBottom
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingBlurExport = PendingBlurExport(
                filePath = filePath,
                radius = blurRadius,
                cropLeft = cropLeft,
                cropTop = cropTop,
                cropRight = cropRight,
                cropBottom = cropBottom
            )
            blurPngCreateDocLauncher.launch("wiggle_blur_${blurRadius.roundToInt()}_${System.currentTimeMillis()}.png")
        }
    }

    val density = LocalDensity.current
    val initialViewport = remember(activeBoard.id) { getSavedViewport(activeBoard.id) }
    var boardPanX by remember(activeBoard.id) { mutableFloatStateOf(initialViewport?.panX ?: 0f) }
    var boardPanY by remember(activeBoard.id) { mutableFloatStateOf(initialViewport?.panY ?: 0f) }
    var boardZoom by remember(activeBoard.id) { mutableFloatStateOf(initialViewport?.zoom ?: 1f) }
    var settledZoom by remember(activeBoard.id) { mutableFloatStateOf(initialViewport?.zoom ?: 1f) }
    var boardViewportSize by remember { mutableStateOf(IntSize.Zero) }

    val latestBoardId by rememberUpdatedState(activeBoard.id)
    val latestPanX by rememberUpdatedState(boardPanX)
    val latestPanY by rememberUpdatedState(boardPanY)
    val latestZoom by rememberUpdatedState(boardZoom)

    @OptIn(FlowPreview::class)
    LaunchedEffect(activeBoard.id) {
        snapshotFlow { Triple(boardPanX, boardPanY, boardZoom) }
            .distinctUntilChanged()
            .debounce(150L)
            .collect { (px, py, zm) ->
                onSaveViewport(latestBoardId, px, py, zm)
            }
    }

    DisposableEffect(activeBoard.id) {
        onDispose {
            onSaveViewport(latestBoardId, latestPanX, latestPanY, latestZoom)
        }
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
    val effectiveMaxTexturePx = if (ultraPerformanceMode) perfMaxTexturePx.coerceIn(512, 2048) else 1440
    val effectivePauseAnimated = ultraPerformanceMode && perfPauseAnimatedBoardItems
    val effectiveForceRgb565 = if (ultraPerformanceMode) perfForceRgb565 else true
    val effectiveDeferDecode = !ultraPerformanceMode || perfDeferDecodeWhileMoving
    val disableBoardEffects = ultraPerformanceMode && perfDisableCanvasEffects

    val noteHeightsDp = remember(activeBoard.id) { mutableStateMapOf<String, Float>() }

    // Outward-quantized world-space visibility window without recreated FloatArray churn.
    val visibleBoundsWindow by remember(strictCulling, density.density) {
        derivedStateOf {
            if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0) {
                null
            } else {
                val d = density.density.coerceAtLeast(0.5f)
                val scale = (boardZoom * d).coerceAtLeast(0.001f)
                val marginPx = if (strictCulling) {
                    36f * d
                } else {
                    max(boardViewportSize.width, boardViewportSize.height) * 0.25f + 120f
                }
                val rawWorldMinX = (-marginPx - boardPanX) / scale
                val rawWorldMaxX = (boardViewportSize.width + marginPx - boardPanX) / scale
                val rawWorldMinY = (-marginPx - boardPanY) / scale
                val rawWorldMaxY = (boardViewportSize.height + marginPx - boardPanY) / scale
                val worldStep = ((if (strictCulling) 48f else 120f) / scale).coerceAtLeast(12f)
                BoardWorldWindow(
                    minX = floor(rawWorldMinX / worldStep) * worldStep,
                    maxX = ceil(rawWorldMaxX / worldStep) * worldStep,
                    minY = floor(rawWorldMinY / worldStep) * worldStep,
                    maxY = ceil(rawWorldMaxY / worldStep) * worldStep
                )
            }
        }
    }

    val visibleItemIds by remember(items) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                items.mapTo(HashSet(items.size)) { it.id }
            } else {
                val out = HashSet<String>(items.size)
                for (it in items) {
                    val safeRatio = it.aspectRatio.coerceIn(0.20f, 5.0f)
                    val unrotH = it.widthDp / safeRatio
                    val (rotW, rotH) = rotatedBoundsExtents(it.widthDp, unrotH, it.rotationDeg)
                    val cx = it.x + it.widthDp * 0.5f
                    val cy = it.y + unrotH * 0.5f
                    val left = cx - rotW * 0.5f
                    val top = cy - rotH * 0.5f
                    if (left + rotW >= win.minX && left <= win.maxX && top + rotH >= win.minY && top <= win.maxY) {
                        out.add(it.id)
                    }
                }
                out
            }
        }
    }

    val visibleNoteIds by remember(notes) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                notes.mapTo(HashSet(notes.size)) { it.id }
            } else {
                val out = HashSet<String>(notes.size)
                for (note in notes) {
                    val estH = max(noteHeightsDp[note.id] ?: (note.widthDp * 0.85f), 180f)
                    if (note.x + note.widthDp >= win.minX && note.x <= win.maxX && note.y + estH >= win.minY && note.y <= win.maxY) {
                        out.add(note.id)
                    }
                }
                out
            }
        }
    }

    val visibleGroupIds by remember(groups) {
        derivedStateOf {
            val win = visibleBoundsWindow
            if (win == null) {
                groups.mapTo(HashSet(groups.size)) { it.id }
            } else {
                val out = HashSet<String>(groups.size)
                for (grp in groups) {
                    if (grp.x + grp.widthDp >= win.minX && grp.x <= win.maxX && grp.y + grp.heightDp >= win.minY && grp.y <= win.maxY) {
                        out.add(grp.id)
                    }
                }
                out
            }
        }
    }

    // Debounce LOD tier switches while pinching so intermediate bitmap tiers aren't decoded for every image.
    var activeLod by remember(activeBoard.id, effectiveCompressionPercent) {
        mutableStateOf(computeBoardImageLod(boardZoom, effectiveCompressionLevel, effectiveCompressionPercent))
    }
    var activeDecodeZoom by remember(activeBoard.id) { mutableFloatStateOf(boardZoom) }
    val pointerState = remember(activeBoard.id) { BoardPointerState() }
    @OptIn(FlowPreview::class)
    LaunchedEffect(activeBoard.id, effectiveCompressionPercent, ultraPerformanceMode, effectiveDeferDecode) {
        val debounceMs = when {
            !effectiveDeferDecode -> 85L
            ultraPerformanceMode -> 300L
            else -> 220L
        }
        snapshotFlow {
            val lod = computeBoardImageLod(boardZoom, effectiveCompressionLevel, effectiveCompressionPercent)
            val qZoom = quantizeBoardDecodeZoom(boardZoom)
            lod to qZoom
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

    var boardWarmupProgress by remember(activeBoard.id) { mutableStateOf<Float?>(null) }

    LaunchedEffect(
        activeBoard.id,
        disableBoardEffects,
        effectiveCompressionPercent,
        effectiveMaxTexturePx,
        effectiveForceRgb565,
        effectiveDeferDecode
    ) {
        if (disableBoardEffects) {
            boardWarmupProgress = null
            return@LaunchedEffect
        }
        val loader = context.imageLoader
        val targetLod = activeLod
        val targetZoom = activeDecodeZoom
        val fmtTag = if (effectiveForceRgb565) "565" else "8888"
        val animTag = if (effectivePauseAnimated) "_static" else ""
        val memCache = loader.memoryCache
        val warmupTargets = items.filter {
            !it.isYouTubeCard && !it.isFbxModel && it.filePath.isNotBlank() &&
                !it.filePath.endsWith(".gif", ignoreCase = true)
        }.let { valid ->
            val vis = valid.filter { it.id in visibleItemIds }
            (if (vis.isNotEmpty()) vis else valid).take(12)
        }.filter { boardItem ->
            val ratio = boardItem.aspectRatio.coerceIn(0.20f, 5.0f)
            val maxDp = max(boardItem.widthDp, boardItem.widthDp / ratio)
            val (_, suffix) = computeBoardItemDecodePx(
                targetLod,
                maxDp,
                targetZoom,
                density.density,
                effectiveCompressionLevel,
                effectiveCompressionPercent,
                effectiveMaxTexturePx
            )
            val fileMeta = FileMetaCache.metaKey(boardItem.filePath)
            val key = "${boardItem.filePath}|${fileMeta}_${suffix}_$fmtTag$animTag"
            memCache?.get(coil.memory.MemoryCache.Key(key)) == null
        }
        if (warmupTargets.isEmpty()) {
            boardWarmupProgress = null
            return@LaunchedEffect
        }
        boardWarmupProgress = 0.04f
        try {
            warmupTargets.forEachIndexed { idx, boardItem ->
                if (effectiveDeferDecode) {
                    while (pointerState.pressedCount > 0 || pointerState.pendingChildDragCount > 0) {
                        delay(80L)
                    }
                }
                val ratio = boardItem.aspectRatio.coerceIn(0.20f, 5.0f)
                val maxDp = max(boardItem.widthDp, boardItem.widthDp / ratio)
                val (decodePx, suffix) = computeBoardItemDecodePx(
                    targetLod,
                    maxDp,
                    targetZoom,
                    density.density,
                    effectiveCompressionLevel,
                    effectiveCompressionPercent,
                    effectiveMaxTexturePx
                )
                val fileMeta = FileMetaCache.metaKey(boardItem.filePath)
                val key = "${boardItem.filePath}|${fileMeta}_${suffix}_$fmtTag$animTag"
                loader.execute(
                    ImageRequest.Builder(context)
                        .data(File(boardItem.filePath))
                        .size(decodePx)
                        .precision(Precision.INEXACT)
                        .apply {
                            if (effectivePauseAnimated) {
                                setParameter(AnimatedImageDecoderFactory.PARAM_PAUSE_ANIMATION, true)
                            }
                        }
                        .allowRgb565(effectiveForceRgb565)
                        .memoryCacheKey(key)
                        .build()
                )
                boardWarmupProgress = ((idx + 1).toFloat() / warmupTargets.size).coerceIn(0.05f, 1f)
            }
            delay(140L)
        } finally {
            boardWarmupProgress = null
        }
    }

    val itemMediaKeys = remember(items) { items.map { it.id to it.filePath } }
    LaunchedEffect(
        activeBoard.id,
        itemMediaKeys,
        activeLod,
        activeDecodeZoom,
        visibleItemIds,
        disableBoardEffects,
        effectiveCompressionPercent,
        effectiveMaxTexturePx,
        effectiveForceRgb565,
        effectivePauseAnimated,
        effectiveDeferDecode
    ) {
        if (items.isEmpty() || disableBoardEffects) return@LaunchedEffect
        // Defer background preloads slightly so initial composition and active gestures render first.
        delay(260L)
        if (effectiveDeferDecode) {
            while (pointerState.pressedCount > 0 || pointerState.pendingChildDragCount > 0) {
                delay(90L)
            }
        }
        val loader = context.imageLoader
        val fmtTag = if (effectiveForceRgb565) "565" else "8888"
        val animTag = if (effectivePauseAnimated) "_static" else ""
        val preloadLimit = when (activeLod) {
            BoardImageLodTier.TINY -> 14
            BoardImageLodTier.MICRO -> 12
            BoardImageLodTier.LOW -> 10
            BoardImageLodTier.MID -> 8
            BoardImageLodTier.HIGH -> 5
        }
        var queued = 0
        for (boardItem in items) {
            if (queued >= preloadLimit) break
            if (boardItem.isYouTubeCard || boardItem.isFbxModel || boardItem.filePath.isBlank()) continue
            if (boardItem.filePath.endsWith(".gif", ignoreCase = true)) continue
            if (boardItem.id !in visibleItemIds) continue
            if (effectiveDeferDecode && (pointerState.pressedCount > 0 || pointerState.pendingChildDragCount > 0)) break
            if (queued > 0 && queued % 2 == 0) delay(24L)
            val ratio = boardItem.aspectRatio.coerceIn(0.20f, 5.0f)
            val maxDp = max(boardItem.widthDp, boardItem.widthDp / ratio)
            val (decodePx, suffix) = computeBoardItemDecodePx(
                activeLod,
                maxDp,
                activeDecodeZoom,
                density.density,
                effectiveCompressionLevel,
                effectiveCompressionPercent,
                effectiveMaxTexturePx
            )
            val fileMeta = FileMetaCache.metaKey(boardItem.filePath)
            val key = "${boardItem.filePath}|${fileMeta}_${suffix}_$fmtTag$animTag"
            queued++
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(File(boardItem.filePath))
                    .size(decodePx)
                    .precision(Precision.INEXACT)
                    .apply {
                        if (effectivePauseAnimated) {
                            setParameter(AnimatedImageDecoderFactory.PARAM_PAUSE_ANIMATION, true)
                        }
                    }
                    .allowRgb565(effectiveForceRgb565)
                    .memoryCacheKey(key)
                    .build()
            )
        }
    }

    fun viewportCenterBoardDp(): Pair<Float, Float>? {
        if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0 || boardZoom <= 0f) return null
        val cxDp = ((boardViewportSize.width * 0.5f - boardPanX) / density.density) / boardZoom
        val cyDp = ((boardViewportSize.height * 0.5f - boardPanY) / density.density) / boardZoom
        return cxDp to cyDp
    }

    fun pasteImagesFromClipboard() {
        val uris = ClipboardImageHelper.extractImageUris(context)
        if (uris.isEmpty()) {
            onShowMessage(strings.clipboardNoImageMsg)
        } else {
            val center = viewportCenterBoardDp()
            onImportUris(uris, effectiveLockAll, center?.first, center?.second)
        }
    }

    val photoPickerMaxItems = remember { safeMultiPhotoPickLimit() }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = photoPickerMaxItems),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                val center = viewportCenterBoardDp()
                onImportUris(uris, effectiveLockAll, center?.first, center?.second)
            }
        }
    )

    val fbxDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                val ext = ImageFormatUtils.resolveExtensionForUri(context.contentResolver, uri, "")
                if (ext == "fbx") {
                    val center = viewportCenterBoardDp()
                    onImportUris(listOf(uri), effectiveLockAll, center?.first, center?.second)
                } else {
                    onShowMessage(strings.importFbxBtn)
                }
            }
        }
    )

    var selection by remember(activeBoard.id) { mutableStateOf<BoardSelection?>(null) }
    var multiSelectMode by remember(activeBoard.id) { mutableStateOf(false) }
    var multiSelectedIds by remember(activeBoard.id) { mutableStateOf<Set<String>>(emptySet()) }
    var playingYouTubeItemId by remember(activeBoard.id) { mutableStateOf<String?>(null) }

    var globalGrayscale by remember { mutableStateOf(false) }
    var snapEnabled by remember { mutableStateOf(false) }
    var snapResizeEnabled by remember { mutableStateOf(false) }
    var snapFlushBorders by remember { mutableStateOf(false) }
    var snapCenters by remember { mutableStateOf(false) }
    var snapGuideX by remember { mutableStateOf<Float?>(null) }
    var snapGuideY by remember { mutableStateOf<Float?>(null) }
    var fullscreenItemId by remember { mutableStateOf<String?>(null) }
    var cropTransformItemId by remember(activeBoard.id) { mutableStateOf<String?>(null) }
    var showBoardLibrary by remember { mutableStateOf(false) }
    var noteEditorTarget by remember { mutableStateOf<BoardNoteItem?>(null) }
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var showYouTubeDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var editingGroupTarget by remember { mutableStateOf<BoardGroupFrame?>(null) }
    var showPinterestDialog by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var pendingFitGrid by remember { mutableStateOf(false) }

    LaunchedEffect(fullscreenItemId, items) {
        if (fullscreenItemId != null || items.none { it.id == playingYouTubeItemId }) {
            playingYouTubeItemId = null
        }
    }

    val isFloatingBoardRunning by FloatingBoardService.isRunning.collectAsStateWithLifecycle()
    val floatingImageWindows by FloatingImagesService.activeWindows.collectAsStateWithLifecycle()
    var showFloatingWindowsDialog by remember { mutableStateOf(false) }
    var pendingOverlayAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val floatingImagesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = safeMultiPhotoPickLimit(24))
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (FloatingImagesService.startWithUris(context, uris)) {
                onShowMessage("${strings.floatingImagesTitle} (${uris.size})")
            }
        }
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (FloatingBoardService.canDrawOverlays(context)) {
            val pending = pendingOverlayAction
            pendingOverlayAction = null
            if (pending != null) {
                pending()
            } else if (FloatingBoardService.start(context)) {
                onShowMessage(strings.boardFloatingWindowActiveMsg)
            }
        } else {
            pendingOverlayAction = null
        }
    }

    fun runWithOverlayPermission(action: () -> Unit) {
        if (FloatingBoardService.canDrawOverlays(context)) {
            action()
        } else {
            pendingOverlayAction = action
            showOverlayPermissionDialog = true
        }
    }

    fun toggleFloatingBoardWindow() {
        if (isFloatingBoardRunning) {
            FloatingBoardService.stop(context)
            onShowMessage(strings.boardFloatingWindowClosedMsg)
        } else {
            runWithOverlayPermission {
                if (FloatingBoardService.start(context)) {
                    onShowMessage(strings.boardFloatingWindowActiveMsg)
                }
            }
        }
    }

    fun floatSelectedBoardImage(img: BoardImageItem) {
        runWithOverlayPermission {
            if (
                FloatingImagesService.startWithPath(
                    context = context,
                    filePath = img.filePath,
                    aspectRatio = img.aspectRatio,
                    rotationDeg = img.rotationDeg,
                    isMirrored = img.isMirrored,
                    isGrayscale = img.isGrayscale
                )
            ) {
                onShowMessage(strings.floatingImagesTitle)
            }
        }
    }

    if (showFloatingWindowsDialog) {
        AlertDialog(
            onDismissRequest = { showFloatingWindowsDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = strings.floatingImagesWindowChoiceTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            showFloatingWindowsDialog = false
                            toggleFloatingBoardWindow()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isFloatingBoardRunning) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isFloatingBoardRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("floating_mode_board_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.boardFloatingWindowDesc,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isFloatingBoardRunning) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "ON",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            showFloatingWindowsDialog = false
                            runWithOverlayPermission {
                                floatingImagesPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("floating_mode_images_pick_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.floatingImagesAddBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (floatingImageWindows.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                FloatingImagesService.stopAll(context)
                                onShowMessage(strings.floatingImagesCloseAllBtn)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("floating_images_close_all_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.floatingImagesCloseAllBtn} (${floatingImageWindows.size})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFloatingWindowsDialog = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                showOverlayPermissionDialog = false
                pendingOverlayAction = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = strings.boardFloatingPermTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = strings.boardFloatingPermBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverlayPermissionDialog = false
                        runCatching {
                            overlayPermissionLauncher.launch(
                                FloatingBoardService.createOverlayPermissionIntent(context)
                            )
                        }
                    },
                    modifier = Modifier.testTag("board_floating_perm_confirm_btn")
                ) {
                    Text(strings.boardFloatingPermGrantBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        pendingOverlayAction = null
                    },
                    modifier = Modifier.testTag("board_floating_perm_cancel_btn")
                ) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val viewportAvailMaxWidth = maxWidth

    var showAddMenuPopover by remember(activeBoard.id) { mutableStateOf(false) }
    var showFiltersPopover by remember(activeBoard.id) { mutableStateOf(false) }
    var showSnapMenuPopover by remember(activeBoard.id) { mutableStateOf(false) }

    LaunchedEffect(selection, isFullscreen, multiSelectMode) {
        if (selection !is BoardSelection.Image || isFullscreen || multiSelectMode) {
            showFiltersPopover = false
        }
        if (isFullscreen) {
            showAddMenuPopover = false
            showSnapMenuPopover = false
        }
    }

    fun focusBoardOnItem(item: BoardImageItem) {
        if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0) return
        val unrotH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
        val (rotW, rotH) = rotatedBoundsExtents(item.widthDp, unrotH, item.rotationDeg)
        val cxDp = item.x + item.widthDp * 0.5f
        val cyDp = item.y + unrotH * 0.5f
        val vw = boardViewportSize.width / density.density
        val vh = boardViewportSize.height / density.density
        val topInsetDp = if (isFullscreen) 56f else if (isCompactLandscape) 72f else 132f
        val bottomInsetDp = 96f
        val availW = (vw - 48f).coerceAtLeast(120f)
        val availH = (vh - topInsetDp - bottomInsetDp).coerceAtLeast(120f)
        val targetZoom = min(availW / rotW.coerceAtLeast(60f), availH / rotH.coerceAtLeast(60f)).coerceIn(0.10f, 2.50f)
        boardZoom = targetZoom
        settledZoom = targetZoom
        boardPanX = with(density) { (vw * 0.5f - cxDp * targetZoom).dp.toPx() }
        boardPanY = with(density) { (topInsetDp + availH * 0.5f - cyDp * targetZoom).dp.toPx() }
    }

    fun fitBoardToContent() {
        if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0) return
        if (items.isEmpty() && notes.isEmpty()) {
            boardZoom = 1f
            settledZoom = 1f
            boardPanX = 0f
            boardPanY = 0f
            return
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        items.forEach { item ->
            val unrotH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
            val (rotW, rotH) = rotatedBoundsExtents(item.widthDp, unrotH, item.rotationDeg)
            val cx = item.x + item.widthDp * 0.5f
            val cy = item.y + unrotH * 0.5f
            minX = min(minX, cx - rotW * 0.5f)
            minY = min(minY, cy - rotH * 0.5f)
            maxX = max(maxX, cx + rotW * 0.5f)
            maxY = max(maxY, cy + rotH * 0.5f)
        }
        notes.forEach { note ->
            minX = min(minX, note.x)
            minY = min(minY, note.y)
            maxX = max(maxX, note.x + note.widthDp)
            maxY = max(maxY, note.y + 112f)
        }
        val contentW = (maxX - minX).coerceAtLeast(120f)
        val contentH = (maxY - minY).coerceAtLeast(120f)
        val vw = boardViewportSize.width / density.density
        val vh = boardViewportSize.height / density.density
        val topInsetDp = if (isFullscreen) 56f else if (isCompactLandscape) 72f else 132f
        val availW = (vw - 36f).coerceAtLeast(120f)
        val availH = (vh - topInsetDp - 24f).coerceAtLeast(120f)
        val targetZoom = min(availW / contentW, availH / contentH).coerceIn(0.04f, 1.35f)
        boardZoom = targetZoom
        settledZoom = targetZoom
        boardPanX = with(density) { ((vw - contentW * targetZoom) / 2f - minX * targetZoom).dp.toPx() }
        boardPanY = with(density) { (topInsetDp + ((availH - contentH * targetZoom) / 2f).coerceAtLeast(0f) - minY * targetZoom).dp.toPx() }
    }

    var previousItemCount by remember(activeBoard.id) { mutableIntStateOf(items.size) }
    LaunchedEffect(items, notes, pendingFitGrid, boardViewportSize) {
        if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0) return@LaunchedEffect
        val autoFitInitialMultiImport = previousItemCount == 0 && items.size > 1
        if ((pendingFitGrid || autoFitInitialMultiImport) && (items.isNotEmpty() || notes.isNotEmpty())) {
            fitBoardToContent()
            pendingFitGrid = false
        }
        previousItemCount = items.size
    }
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val selectedImage = remember(items, selection, multiSelectMode) {
        if (multiSelectMode) null
        else (selection as? BoardSelection.Image)?.let { sel -> items.firstOrNull { it.id == sel.id } }
    }
    val selectedNote = remember(notes, selection, multiSelectMode) {
        if (multiSelectMode) null
        else (selection as? BoardSelection.Note)?.let { sel -> notes.firstOrNull { it.id == sel.id } }
    }
    val selectedGroup = remember(groups, selection, multiSelectMode) {
        if (multiSelectMode) null
        else (selection as? BoardSelection.Group)?.let { sel -> groups.firstOrNull { it.id == sel.id } }
    }

    val fullscreenItem = remember(items, fullscreenItemId) {
        fullscreenItemId?.let { id -> items.firstOrNull { it.id == id } }
    }
    BoardFullscreenDialog(
        visible = fullscreenItem != null,
        item = fullscreenItem,
        grayscaleFilter = if (fullscreenItem?.isGrayscale == true || globalGrayscale) grayscaleFilter else null,
        showBlurToggle = showCardBlur,
        hideFilterSavePngButtons = hideFilterSavePngButtons,
        onDismiss = { fullscreenItemId = null },
        onToggleMirror = { fullscreenItem?.let { onToggleMirror(it.id) } },
        onRotate = { fullscreenItem?.let { onRotateItem(it.id) } },
        onToggleGrayscale = { fullscreenItem?.let { onToggleGrayscale(it.id) } },
        onCyclePixelDim = { fullscreenItem?.let { onCyclePixelDim(it.id) } },
        onToggleBlur = { fullscreenItem?.let { onToggleBlur(it.id) } },
        onExportPixelPng = {
            fullscreenItem?.let { item ->
                if (isValidPixelGridCode(item.pixelDim)) exportBoardPixelPng(item.filePath, item.pixelDim)
            }
        },
        onExportBlurPng = {
            fullscreenItem?.let { item ->
                if (item.blurRadius > 0.5f) {
                    exportBoardBlurPng(
                        filePath = item.filePath,
                        blurRadius = item.blurRadius,
                        cropLeft = item.cropLeft,
                        cropTop = item.cropTop,
                        cropRight = item.cropRight,
                        cropBottom = item.cropBottom
                    )
                }
            }
        }
    )

    val cropTransformItem = remember(items, cropTransformItemId) {
        cropTransformItemId?.let { id -> items.firstOrNull { it.id == id && !it.isYouTubeCard && !it.isFbxModel } }
    }
    if (cropTransformItem != null) {
        BoardCropCompressDialog(
            item = cropTransformItem,
            onDismiss = { cropTransformItemId = null },
            onRecordSnapshot = onRecordDragSnapshot,
            onApplyCrop = { l, t, r, b, nextAspect ->
                onSetItemCrop(cropTransformItem.id, l, t, r, b, nextAspect)
            },
            onCompressFile = { quality, maxDimPx ->
                onCompressItemImage(cropTransformItem.id, quality, maxDimPx)
            }
        )
    }

    if (showBoardLibrary) {
        BoardLibrarySheet(
            boards = boards,
            activeBoardId = activeBoard.id,
            onSelectBoard = {
                onSelectBoard(it)
                showBoardLibrary = false
            },
            onCreateBoard = onCreateBoard,
            onRenameBoard = onRenameBoard,
            onDuplicateBoard = onDuplicateBoard,
            onDeleteBoard = onDeleteBoard,
            onSendBoardToCards = {
                onSendBoardToCards()
                showBoardLibrary = false
            },
            onDismiss = { showBoardLibrary = false }
        )
    }

    if (showCreateNoteDialog) {
        BoardNoteEditorDialog(
            initialNote = null,
            onDismiss = { showCreateNoteDialog = false },
            onSave = { text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex ->
                val center = viewportCenterBoardDp()
                onAddNote(text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex, center?.first, center?.second)
                showCreateNoteDialog = false
            }
        )
    }

    if (noteEditorTarget != null) {
        val target = noteEditorTarget!!
        BoardNoteEditorDialog(
            initialNote = target,
            onDismiss = { noteEditorTarget = null },
            onSave = { text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex ->
                onUpdateNote(target.id, text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex)
                noteEditorTarget = null
            }
        )
    }

    if (showCreateGroupDialog) {
        BoardGroupDialog(
            initialGroup = null,
            selectedCount = multiSelectedIds.size,
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { title, colorHex ->
                onGroupSelection(title, multiSelectedIds, colorHex)
                showCreateGroupDialog = false
                multiSelectedIds = emptySet()
                multiSelectMode = false
            }
        )
    }

    if (editingGroupTarget != null) {
        val target = editingGroupTarget!!
        BoardGroupDialog(
            initialGroup = target,
            selectedCount = target.memberIds.size,
            onDismiss = { editingGroupTarget = null },
            onConfirm = { title, colorHex ->
                onUpdateGroup(target.id, title, colorHex, target.isLocked)
                editingGroupTarget = null
            }
        )
    }

    if (showPinterestDialog) {
        PinterestImportDialog(
            isImporting = isPinterestImporting,
            progress = pinterestImportProgress,
            onDismiss = { showPinterestDialog = false },
            onConfirmImport = { url ->
                val center = viewportCenterBoardDp()
                onImportPinterestBoard(url, center?.first, center?.second) { ok ->
                    if (ok) showPinterestDialog = false
                }
            }
        )
    }

    if (showYouTubeDialog) {
        AddYouTubeCardDialog(
            onDismiss = { showYouTubeDialog = false },
            onAddVideo = { videoId, title ->
                val center = viewportCenterBoardDp()
                onAddYouTubeVideo(videoId, title, effectiveLockAll, center?.first, center?.second)
                showYouTubeDialog = false
                onShowMessage(strings.youtubeCardAddedMsg)
            }
        )
    }

    val anySnapEnabled = snapEnabled || snapResizeEnabled || snapFlushBorders || snapCenters
    val allSnapBounds = remember(items, notes, groups, anySnapEnabled, noteHeightsDp.size) {
        if (!anySnapEnabled) {
            emptyList()
        } else {
            val imgBounds = items.map { item ->
                val unrotH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
                val (rotW, rotH) = rotatedBoundsExtents(item.widthDp, unrotH, item.rotationDeg)
                val cx = item.x + item.widthDp * 0.5f
                val cy = item.y + unrotH * 0.5f
                SnapBounds(item.id, cx - rotW * 0.5f, cy - rotH * 0.5f, rotW, rotH)
            }
            val noteBounds = notes.map { note ->
                SnapBounds(note.id, note.x, note.y, note.widthDp, noteHeightsDp[note.id] ?: 100f)
            }
            val groupBounds = groups.map { grp ->
                SnapBounds(grp.id, grp.x, grp.y, grp.widthDp, grp.heightDp)
            }
            imgBounds + noteBounds + groupBounds
        }
    }
    val currentSnapBounds by rememberUpdatedState(allSnapBounds)
    val currentSnapEnabled by rememberUpdatedState(snapEnabled)
    val currentSnapResizeEnabled by rememberUpdatedState(snapResizeEnabled)
    val currentSnapFlushBorders by rememberUpdatedState(snapFlushBorders)
    val currentSnapCenters by rememberUpdatedState(snapCenters)
    val latestMultiSelectMode by rememberUpdatedState(multiSelectMode)
    val latestMultiSelectedIds by rememberUpdatedState(multiSelectedIds)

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
    var eyedropperActive by remember(activeBoard.id) { mutableStateOf(false) }
    var sampledBoardHex by remember(activeBoard.id) { mutableStateOf<String?>(null) }

    val boardBg = MaterialTheme.colorScheme.background
    val dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.065f)
    val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    val dotPointsScratch = remember { ArrayList<Offset>(256) }
    val boardCanvasCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(boardBg)
            .onGloballyPositioned { boardCanvasCoordsRef[0] = it }
            .onSizeChanged { boardViewportSize = it }
            .pointerInput(activeBoard.id) {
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
                        if (pointerState.prevPressedCount == 0 && count > 0) {
                            pointerState.hadMultiTouchInGesture = count > 1
                        } else if (count > 1) {
                            pointerState.hadMultiTouchInGesture = true
                        }
                        pointerState.pressedCount = count
                        pointerState.prevPressedCount = count
                        if (count > 1) {
                            pointerState.activeDragAborts.toList().forEach { abort -> abort() }
                        } else if (count == 0) {
                            pointerState.hadMultiTouchInGesture = false
                            pointerState.pendingChildDragCount = 0
                            pointerState.pointerRootPositions.clear()
                        }
                    }
                }
            }
            .pointerInput(activeBoard.id) {
                detectSinglePointerTap(
                    pointerState = pointerState,
                    onTap = {
                        selection = null
                        showAddMenuPopover = false
                        showFiltersPopover = false
                        showSnapMenuPopover = false
                    }
                )
            }
            .pointerInput(activeBoard.id) {
                detectBoardCanvasGestures(
                    pointerState = pointerState,
                    onGestureEnd = { settledZoom = boardZoom }
                ) { centroid, pan, zoom ->
                    if (!centroid.isSpecified || !zoom.isFinite() || !pan.x.isFinite() || !pan.y.isFinite()) {
                        return@detectBoardCanvasGestures
                    }
                    val nextZoom = (boardZoom * zoom).coerceIn(0.04f, 4.0f)
                    val factor = if (boardZoom > 0f) nextZoom / boardZoom else 1f
                    val nextPanX = centroid.x - (centroid.x - boardPanX) * factor + pan.x
                    val nextPanY = centroid.y - (centroid.y - boardPanY) * factor + pan.y
                    if (nextPanX.isFinite() && nextPanY.isFinite() && nextZoom.isFinite()) {
                        boardPanX = nextPanX
                        boardPanY = nextPanY
                        boardZoom = nextZoom
                    }
                }
            }
            .testTag("board_canvas")
    ) {
        if (!disableBoardEffects) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        var step = 34.dp.toPx() * boardZoom
                        val minStepPx = 24.dp.toPx()
                        if (step > 0.5f) {
                            while (step < minStepPx) step *= 2f
                        } else {
                            step = minStepPx
                        }
                        val offsetX = ((boardPanX % step) + step) % step
                        val offsetY = ((boardPanY % step) + step) % step
                        dotPointsScratch.clear()
                        var x = offsetX
                        while (x < size.width) {
                            var y = offsetY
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
                                strokeWidth = (2.4.dp.toPx() * boardZoom).coerceIn(1.5.dp.toPx(), 4.5.dp.toPx()),
                                cap = StrokeCap.Round
                            )
                        }
                    }
            )
        }
        key(activeBoard.id) {
        UnboundedBoardWorldLayout(modifier = Modifier.fillMaxSize()) {
        // 1. Group Frame Boxes rendered behind images & notes (stable layout + draw-phase GPU transform)
        val densityPx = density.density
        val isLowDetailZoom = activeLod == BoardImageLodTier.TINY || activeLod == BoardImageLodTier.MICRO
        val quantizedHandleZoom by remember {
            derivedStateOf { (boardZoom * 6f).roundToInt().coerceAtLeast(1) / 6f }
        }
        val quantizedGroupLayoutZoom by remember {
            derivedStateOf { minOf((boardZoom * 4f).roundToInt().coerceAtLeast(1) / 4f, 1f) }
        }
        var activeDraggedImageId by remember(activeBoard.id) { mutableStateOf<String?>(null) }
        var activeDraggedNoteId by remember(activeBoard.id) { mutableStateOf<String?>(null) }
        sortedGroups.forEach { group ->
            val isSelected = selection == BoardSelection.Group(group.id)
            if (!isSelected && group.id !in visibleGroupIds) return@forEach

            key("grp_${group.id}") {
                val frameColor = remember(group.colorHex) {
                    group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                }
                val baseLayoutScale = stableBoardElementLayoutScale(
                    maxDimDp = max(group.widthDp, group.heightDp),
                    density = densityPx
                )
                val wPxInt = (group.widthDp * baseLayoutScale * densityPx).roundToInt().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
                val hPxInt = (group.heightDp * baseLayoutScale * densityPx).roundToInt().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
                val dpPerLocalPxX = group.widthDp / wPxInt.toFloat()
                val dpPerLocalPxY = group.heightDp / hPxInt.toFloat()

                val members = remember(group.memberIds) { group.memberIds.toSet() }
                val hasLockedMembers = remember(items, notes, members) {
                    items.any { it.id in members && it.isLocked } ||
                        notes.any { it.id in members && it.isLocked }
                }
                val canDragGroupBody = isSelected && !group.isLocked && !hasLockedMembers
                val latestGroup by rememberUpdatedState(group)
                val latestCanDragGroupBody by rememberUpdatedState(canDragGroupBody)

                val groupBorderColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    frameColor.copy(alpha = 0.85f)
                }
                val groupFillColor = frameColor.copy(alpha = 0.28f)

                Box(
                    modifier = Modifier
                        .zIndex(0f)
                        .graphicsLayer {
                            val z = boardZoom
                            translationX = group.x * z * densityPx + boardPanX
                            translationY = group.y * z * densityPx + boardPanY
                            scaleX = ((group.widthDp * z * densityPx) / wPxInt.toFloat()).coerceAtLeast(0.001f)
                            scaleY = ((group.heightDp * z * densityPx) / hPxInt.toFloat()).coerceAtLeast(0.001f)
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .unboundedFixedSizePx(widthPx = wPxInt, heightPx = hPxInt)
                        .drawWithContent {
                            val z = boardZoom
                            val currentScale = max(
                                (group.widthDp * z * densityPx) / wPxInt.toFloat(),
                                (group.heightDp * z * densityPx) / hPxInt.toFloat()
                            ).coerceAtLeast(0.02f)
                            val strokePx = ((if (isSelected) 2f else 1.25f) * densityPx / currentScale)
                                .coerceIn(0.6f, 48f)
                            val radiusPx = (14f * densityPx * baseLayoutScale).coerceIn(0f, min(size.width, size.height) * 0.25f)
                            if (isLowDetailZoom || disableBoardEffects) {
                                drawRect(color = groupFillColor)
                                drawRect(color = groupBorderColor, style = ComposeStroke(width = strokePx))
                            } else {
                                val cr = CornerRadius(radiusPx, radiusPx)
                                drawRoundRect(color = groupFillColor, cornerRadius = cr)
                                drawRoundRect(
                                    color = groupBorderColor,
                                    cornerRadius = cr,
                                    style = ComposeStroke(width = strokePx)
                                )
                            }
                            drawContent()
                        }
                        .testTag("board_group_${group.id}")
                        .pointerInput(group.id, wPxInt, hPxInt) {
                            var rawGroupX = 0f
                            var rawGroupY = 0f
                            var groupSnapExcludedIds: Set<String> = emptySet()
                            detectBoardElementTapAndDrag(
                                pointerState = pointerState,
                                canStartDrag = { latestCanDragGroupBody },
                                localScaleProvider = {
                                    val z = latestZoom
                                    max(
                                        (latestGroup.widthDp * z * densityPx) / wPxInt.toFloat(),
                                        (latestGroup.heightDp * z * densityPx) / hPxInt.toFloat()
                                    ).coerceAtLeast(0.02f)
                                },
                                onTap = {
                                    if (!latestMultiSelectMode) {
                                        selection = BoardSelection.Group(latestGroup.id)
                                    }
                                },
                                onDoubleTap = {
                                    editingGroupTarget = latestGroup
                                },
                                onDragStart = {
                                    onRecordDragSnapshot()
                                    rawGroupX = latestGroup.x
                                    rawGroupY = latestGroup.y
                                    groupSnapExcludedIds = latestGroup.memberIds.toSet() + latestGroup.id
                                    selection = BoardSelection.Group(latestGroup.id)
                                },
                                onDragEnd = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                },
                                onDragCancel = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onCancelDragSnapshot()
                                },
                                onMultiTouchAbort = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onCancelDragSnapshot()
                                }
                            ) { dragAmount ->
                                val dxDp = dragAmount.x * dpPerLocalPxX
                                val dyDp = dragAmount.y * dpPerLocalPxY
                                val curGrp = latestGroup
                                if (currentSnapEnabled || currentSnapFlushBorders || currentSnapCenters) {
                                    rawGroupX += dxDp
                                    rawGroupY += dyDp
                                    val snapped = computeSnap(
                                        selfId = curGrp.id,
                                        rawX = rawGroupX,
                                        rawY = rawGroupY,
                                        w = curGrp.widthDp,
                                        h = curGrp.heightDp,
                                        others = currentSnapBounds.filterNot { it.id in groupSnapExcludedIds },
                                        gap = if (currentSnapFlushBorders) 0f else 8f,
                                        snapEdges = currentSnapEnabled || currentSnapFlushBorders,
                                        snapCenters = currentSnapCenters
                                    )
                                    snapGuideX = snapped.guideX
                                    snapGuideY = snapped.guideY
                                    onMoveGroupBy(curGrp.id, snapped.x - curGrp.x, snapped.y - curGrp.y)
                                } else {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onMoveGroupBy(curGrp.id, dxDp, dyDp)
                                }
                            }
                        }
                )
            }
        }

        // 2a. Freeform Board Images (stable unzoomed layout + draw-phase graphicsLayer + debounced LOD)
        sortedItems.forEach { item ->
            val isSingleSelected = !multiSelectMode && selection == BoardSelection.Image(item.id)
            val isMultiSelected = multiSelectMode && item.id in multiSelectedIds
            val isHighlighted = isSingleSelected || isMultiSelected
            if (!isHighlighted && item.id !in visibleItemIds) return@forEach

            key("img_${item.id}") {
                    val effectiveRatio = item.aspectRatio.coerceIn(0.20f, 5.0f)
                    val itemHeightDp = item.widthDp / effectiveRatio
                    var isResizingItem by remember(item.id) { mutableStateOf(false) }
                    var latchedWidthDp by remember(item.id) { mutableFloatStateOf(item.widthDp) }
                    val layoutWidthDp = if (isResizingItem) latchedWidthDp else item.widthDp
                    val layoutHeightDp = layoutWidthDp / effectiveRatio
                    val baseLayoutScale = stableBoardElementLayoutScale(
                        maxDimDp = max(layoutWidthDp, layoutHeightDp),
                        density = densityPx
                    )
                    val wPxInt = (layoutWidthDp * baseLayoutScale * densityPx).roundToInt().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
                    val hPxInt = (layoutHeightDp * baseLayoutScale * densityPx).roundToInt().coerceIn(1, MAX_BOARD_CONSTRAINT_PX)
                    val dpPerLocalPxX = layoutWidthDp / wPxInt.toFloat()
                    val dpPerLocalPxY = layoutHeightDp / hPxInt.toFloat()
                    val innerWidthDp = wPxInt / densityPx
                    val innerHeightDp = hPxInt / densityPx

                    val latestItem by rememberUpdatedState(item)
                    val latestWPxInt by rememberUpdatedState(wPxInt)
                    val latestHPxInt by rememberUpdatedState(hPxInt)
                    val latestDpPerLocalPxX by rememberUpdatedState(dpPerLocalPxX)
                    val latestDpPerLocalPxY by rememberUpdatedState(dpPerLocalPxY)

                    val isItemYouTubePlaying = item.isYouTubeCard && playingYouTubeItemId == item.id
                    val latestCanDragItem by rememberUpdatedState(!item.isLocked && !isItemYouTubePlaying)

                    val highlightColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .zIndex(if (activeDraggedImageId == item.id) 250f else 10f)
                            .graphicsLayer {
                                val z = boardZoom
                                translationX = item.x * z * densityPx + boardPanX
                                translationY = item.y * z * densityPx + boardPanY
                                scaleX = ((item.widthDp * z * densityPx) / wPxInt.toFloat()).coerceAtLeast(0.001f)
                                scaleY = ((itemHeightDp * z * densityPx) / hPxInt.toFloat()).coerceAtLeast(0.001f)
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .unboundedFixedSizePx(widthPx = wPxInt, heightPx = hPxInt)
                            .testTag("board_item_${item.id}")
                            .pointerInput(item.id) {
                                var rawX = 0f
                                var rawY = 0f
                                var prevSelection: BoardSelection? = null
                                detectBoardElementTapAndDrag(
                                    pointerState = pointerState,
                                    canStartDrag = { latestCanDragItem },
                                    localScaleProvider = {
                                        val z = latestZoom
                                        val cur = latestItem
                                        val curRatio = cur.aspectRatio.coerceIn(0.20f, 5.0f)
                                        val curH = cur.widthDp / curRatio
                                        max(
                                            (cur.widthDp * z * densityPx) / latestWPxInt.toFloat().coerceAtLeast(1f),
                                            (curH * z * densityPx) / latestHPxInt.toFloat().coerceAtLeast(1f)
                                        ).coerceAtLeast(0.02f)
                                    },
                                    onTap = {
                                        if (latestMultiSelectMode) {
                                            multiSelectedIds = if (item.id in latestMultiSelectedIds) {
                                                latestMultiSelectedIds - item.id
                                            } else {
                                                latestMultiSelectedIds + item.id
                                            }
                                        } else {
                                            selection = BoardSelection.Image(item.id)
                                            onBringItemToFront(item.id)
                                        }
                                    },
                                    onDoubleTap = {
                                        if (!latestMultiSelectMode) {
                                            selection = BoardSelection.Image(item.id)
                                            fullscreenItemId = item.id
                                        }
                                    },
                                    onDragStart = {
                                        onRecordDragSnapshot()
                                        activeDraggedImageId = latestItem.id
                                        rawX = latestItem.x
                                        rawY = latestItem.y
                                        prevSelection = selection
                                        if (latestMultiSelectMode) {
                                            if (latestItem.id !in latestMultiSelectedIds) {
                                                multiSelectedIds = latestMultiSelectedIds + latestItem.id
                                            }
                                        } else {
                                            selection = BoardSelection.Image(latestItem.id)
                                        }
                                    },
                                    onDragEnd = {
                                        activeDraggedImageId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) {
                                            onBringItemToFront(latestItem.id)
                                        }
                                        onPersistBoard()
                                    },
                                    onDragCancel = {
                                        activeDraggedImageId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) selection = prevSelection
                                        onCancelDragSnapshot()
                                    },
                                    onMultiTouchAbort = {
                                        activeDraggedImageId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) selection = prevSelection
                                        onCancelDragSnapshot()
                                    }
                                ) { dragAmount ->
                                    val dxDp = dragAmount.x * latestDpPerLocalPxX
                                    val dyDp = dragAmount.y * latestDpPerLocalPxY

                                    if (latestMultiSelectMode && latestMultiSelectedIds.size > 1) {
                                        snapGuideX = null
                                        snapGuideY = null
                                        onMoveSelectionBy(latestMultiSelectedIds, dxDp, dyDp)
                                    } else {
                                        rawX += dxDp
                                        rawY += dyDp
                                        val cur = latestItem
                                        val curRatio = cur.aspectRatio.coerceIn(0.20f, 5.0f)
                                        val curH = cur.widthDp / curRatio

                                        if (currentSnapEnabled || currentSnapFlushBorders || currentSnapCenters) {
                                            val (rotW, rotH) = rotatedBoundsExtents(cur.widthDp, curH, cur.rotationDeg)
                                            val offsetW = (rotW - cur.widthDp) * 0.5f
                                            val offsetH = (rotH - curH) * 0.5f
                                            val snapped = computeSnap(
                                                selfId = cur.id,
                                                rawX = rawX - offsetW,
                                                rawY = rawY - offsetH,
                                                w = rotW,
                                                h = rotH,
                                                others = currentSnapBounds,
                                                gap = if (currentSnapFlushBorders) 0f else 8f,
                                                snapEdges = currentSnapEnabled || currentSnapFlushBorders,
                                                snapCenters = currentSnapCenters
                                            )
                                            snapGuideX = snapped.guideX
                                            snapGuideY = snapped.guideY
                                            onSetItemPosition(cur.id, snapped.x + offsetW, snapped.y + offsetH)
                                        } else {
                                            snapGuideX = null
                                            snapGuideY = null
                                            onSetItemPosition(cur.id, rawX, rawY)
                                        }
                                    }
                                }
                            },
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
                                .then(if (isLowDetailZoom || disableBoardEffects) Modifier else Modifier.clip(RoundedCornerShape(4.dp)))
                                .then(
                                    if (isHighlighted) {
                                        Modifier.drawWithContent {
                                            drawContent()
                                            val z = boardZoom
                                            val currentScale = max(
                                                (item.widthDp * z * densityPx) / wPxInt.toFloat(),
                                                (itemHeightDp * z * densityPx) / hPxInt.toFloat()
                                            ).coerceAtLeast(0.02f)
                                            val strokePx = (2.5f * densityPx / currentScale).coerceIn(1f, 48f)
                                            val half = strokePx * 0.5f
                                            val insetSize = androidx.compose.ui.geometry.Size(
                                                (size.width - strokePx).coerceAtLeast(0f),
                                                (size.height - strokePx).coerceAtLeast(0f)
                                            )
                                            if (isLowDetailZoom || disableBoardEffects) {
                                                drawRect(
                                                    color = highlightColor,
                                                    topLeft = Offset(half, half),
                                                    size = insetSize,
                                                    style = ComposeStroke(width = strokePx)
                                                )
                                            } else {
                                                val r = (4.dp.toPx() - half).coerceAtLeast(0f)
                                                drawRoundRect(
                                                    color = highlightColor,
                                                    topLeft = Offset(half, half),
                                                    size = insetSize,
                                                    cornerRadius = CornerRadius(r, r),
                                                    style = ComposeStroke(width = strokePx)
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
                            val mirrorMod = Modifier
                                .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                .graphicsLayer {
                                    scaleX = if (item.isMirrored) -1f else 1f
                                }
                            val lod = activeLod
                            val (itemDecodeMaxPx, decodeKeySuffix) = remember(
                                item.widthDp,
                                itemHeightDp,
                                lod,
                                activeDecodeZoom,
                                densityPx,
                                effectiveCompressionPercent,
                                effectiveMaxTexturePx
                            ) {
                                computeBoardItemDecodePx(
                                    lod = lod,
                                    itemMaxDimDp = max(item.widthDp, itemHeightDp),
                                    zoom = activeDecodeZoom,
                                    densityPx = densityPx,
                                    compressionLevel = effectiveCompressionLevel,
                                    compressionPercent = effectiveCompressionPercent,
                                    maxTexturePx = effectiveMaxTexturePx
                                )
                            }
                            val resolvedImageFilterQuality = if (effectiveAntialiasing) {
                                FilterQuality.Medium
                            } else {
                                FilterQuality.None
                            }

                            if (isYouTube) {
                                YouTubeCardPlayer(
                                    videoId = item.youtubeVideoId.orEmpty(),
                                    label = item.youtubeTitle.orEmpty(),
                                    isPlaying = isItemYouTubePlaying,
                                    isInteractive = isItemYouTubePlaying,
                                    onPlayRequest = {
                                        selection = BoardSelection.Image(item.id)
                                        playingYouTubeItemId = item.id
                                    },
                                    onStopRequest = {
                                        if (playingYouTubeItemId == item.id) playingYouTubeItemId = null
                                    },
                                    showControlsOverlay = false,
                                    colorFilter = if (globalGrayscale) grayscaleFilter else null,
                                    modifier = Modifier.requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                )
                            } else if (isFbx) {
                                FbxStaticThumbnail(
                                    filePath = item.filePath,
                                    modifier = mirrorMod
                                )
                            } else if (isPixel) {
                                val initialPixel = remember(item.id, item.filePath, item.pixelDim) {
                                    PixelatedImageHelper.getCachedPixelatedFromFile(item.filePath, item.pixelDim)
                                        ?.bitmap?.asImageBitmap()
                                }
                                var lastValidPixelBmp by remember(item.id, item.filePath) {
                                    mutableStateOf<ImageBitmap?>(initialPixel)
                                }
                                val pixelBmp by produceState<ImageBitmap?>(
                                    initialValue = initialPixel,
                                    item.id,
                                    item.filePath,
                                    item.pixelDim
                                ) {
                                    var res = PixelatedImageHelper.loadPixelatedFromFile(item.filePath, item.pixelDim)
                                        ?.bitmap
                                        ?.asImageBitmap()
                                    if (res == null) {
                                        delay(120L)
                                        res = PixelatedImageHelper.loadPixelatedFromFile(item.filePath, item.pixelDim)
                                            ?.bitmap
                                            ?.asImageBitmap()
                                    }
                                    if (res != null) {
                                        lastValidPixelBmp = res
                                        value = res
                                    }
                                }
                                val resolvedPixelBmp = pixelBmp ?: lastValidPixelBmp
                                if (resolvedPixelBmp != null) {
                                    Image(
                                        bitmap = resolvedPixelBmp,
                                        contentDescription = strings.boardImagesBtn,
                                        contentScale = ContentScale.FillBounds,
                                        filterQuality = FilterQuality.None,
                                        colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                        modifier = mirrorMod
                                    )
                                } else {
                                    Box(modifier = mirrorMod.background(Color(0xFF0E0F12)))
                                }
                            } else if (isBlurred) {
                                val initialBlur = remember(
                                    item.id,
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
                                var lastValidBlurBmp by remember(item.id, item.filePath) {
                                    mutableStateOf<ImageBitmap?>(initialBlur)
                                }
                                val blurBmp by produceState<ImageBitmap?>(
                                    initialValue = initialBlur,
                                    item.id,
                                    item.filePath,
                                    item.blurRadius,
                                    item.cropLeft,
                                    item.cropTop,
                                    item.cropRight,
                                    item.cropBottom
                                ) {
                                    var res = PixelatedImageHelper.loadBlurredFromFile(
                                        filePath = item.filePath,
                                        radius = item.blurRadius,
                                        cropLeft = item.cropLeft,
                                        cropTop = item.cropTop,
                                        cropRight = item.cropRight,
                                        cropBottom = item.cropBottom
                                    )?.asImageBitmap()
                                    if (res == null) {
                                        delay(120L)
                                        res = PixelatedImageHelper.loadBlurredFromFile(
                                            filePath = item.filePath,
                                            radius = item.blurRadius,
                                            cropLeft = item.cropLeft,
                                            cropTop = item.cropTop,
                                            cropRight = item.cropRight,
                                            cropBottom = item.cropBottom
                                        )?.asImageBitmap()
                                    }
                                    if (res != null) {
                                        lastValidBlurBmp = res
                                        value = res
                                    }
                                }
                                val resolvedBlurBmp = blurBmp ?: lastValidBlurBmp
                                if (resolvedBlurBmp != null) {
                                    Image(
                                        bitmap = resolvedBlurBmp,
                                        contentDescription = strings.boardImagesBtn,
                                        contentScale = ContentScale.FillBounds,
                                        filterQuality = resolvedImageFilterQuality,
                                        colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                        modifier = mirrorMod
                                    )
                                } else {
                                    Box(modifier = mirrorMod.background(Color(0xFF0E0F12)))
                                }
                            } else if (item.hasCrop) {
                                CroppedBoardImage(
                                    filePath = item.filePath,
                                    cropLeft = item.cropLeft,
                                    cropTop = item.cropTop,
                                    cropRight = item.cropRight,
                                    cropBottom = item.cropBottom,
                                    contentDescription = strings.boardImagesBtn,
                                    colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                    filterQuality = resolvedImageFilterQuality,
                                    maxDecodePx = itemDecodeMaxPx.coerceAtLeast(16),
                                    preferRgb565 = effectiveForceRgb565,
                                    modifier = mirrorMod
                                )
                            } else {
                                val isGif = remember(item.filePath) {
                                    item.filePath.endsWith(".gif", ignoreCase = true)
                                }
                                val fileMeta = remember(item.filePath) {
                                    FileMetaCache.metaKey(item.filePath)
                                }
                                val fmtTag = if (effectiveForceRgb565) "565" else "8888"
                                val animTag = if (effectivePauseAnimated) "_static" else ""
                                val baseMemKey = if (isGif && !effectivePauseAnimated) {
                                    "${item.filePath}|${fileMeta}_gif_$fmtTag"
                                } else {
                                    "${item.filePath}|${fileMeta}_${decodeKeySuffix}_$fmtTag$animTag"
                                }
                                var lastLoadedMemKey by remember(item.id, item.filePath) { mutableStateOf<String?>(null) }
                                var lastSuccessPainter by remember(item.id, item.filePath) { mutableStateOf<Painter?>(null) }
                                var retryAttempt by remember(item.id, item.filePath) { mutableIntStateOf(0) }
                                var loadFailed by remember(item.id, item.filePath, baseMemKey) { mutableStateOf(false) }

                                LaunchedEffect(item.id, item.filePath, baseMemKey, loadFailed, retryAttempt) {
                                    if (loadFailed && retryAttempt < 2) {
                                        delay(140L * (retryAttempt + 1))
                                        retryAttempt++
                                    }
                                }

                                val attemptRgb565 = effectiveForceRgb565 && retryAttempt == 0
                                val memKey = if (retryAttempt == 0) baseMemKey else "${baseMemKey}_r$retryAttempt"
                                val imageReq = remember(
                                    item.id,
                                    item.filePath,
                                    isGif,
                                    effectivePauseAnimated,
                                    attemptRgb565,
                                    if (isGif && !effectivePauseAnimated) 0 else itemDecodeMaxPx,
                                    memKey
                                ) {
                                    val fallbackKey = lastLoadedMemKey?.takeIf { it != memKey }
                                    ImageRequest.Builder(context)
                                        .data(File(item.filePath))
                                        .apply {
                                            if (!isGif || effectivePauseAnimated) {
                                                size(itemDecodeMaxPx)
                                                precision(Precision.INEXACT)
                                            }
                                            if (effectivePauseAnimated) {
                                                setParameter(AnimatedImageDecoderFactory.PARAM_PAUSE_ANIMATION, true)
                                            }
                                            if (fallbackKey != null) {
                                                placeholderMemoryCacheKey(fallbackKey)
                                            }
                                        }
                                        .allowRgb565(attemptRgb565)
                                        .memoryCacheKey(memKey)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = imageReq,
                                    contentDescription = strings.boardImagesBtn,
                                    contentScale = ContentScale.FillBounds,
                                    filterQuality = resolvedImageFilterQuality,
                                    placeholder = lastSuccessPainter,
                                    error = lastSuccessPainter,
                                    colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                    onSuccess = { success ->
                                        loadFailed = false
                                        lastLoadedMemKey = memKey
                                        lastSuccessPainter = success.painter
                                    },
                                    onError = {
                                        loadFailed = true
                                    },
                                    modifier = mirrorMod
                                )
                            }

                            if (isMultiSelected) {
                                val badgeScale = ((item.widthDp * quantizedHandleZoom * densityPx) / wPxInt.toFloat()).coerceAtLeast(0.15f)
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding((6f / badgeScale).coerceIn(2f, 24f).dp)
                                        .size((22f / badgeScale).coerceIn(10f, 64f).dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = strings.selectedBadge,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size((14f / badgeScale).coerceIn(7f, 40f).dp)
                                        )
                                    }
                                }
                            }

                            if (item.isLocked && isSingleSelected) {
                                val lockScale = ((item.widthDp * quantizedHandleZoom * densityPx) / wPxInt.toFloat()).coerceAtLeast(0.20f)
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.68f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding((6f / lockScale).coerceIn(2f, 20f).dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = strings.lockedBadge,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding((4f / lockScale).coerceIn(2f, 12f).dp)
                                            .size((12f / lockScale).coerceIn(8f, 36f).dp)
                                    )
                                }
                            }

                            if (isSingleSelected && !item.isLocked) {
                                val curScale = max(
                                    (item.widthDp * quantizedHandleZoom * densityPx) / wPxInt.toFloat(),
                                    (itemHeightDp * quantizedHandleZoom * densityPx) / hPxInt.toFloat()
                                ).coerceAtLeast(0.18f)
                                val handleSizeDp = (34f / curScale).coerceIn(18f, 68f).dp
                                val handlePadDp = (4f / curScale).coerceIn(1f, 12f).dp
                                val handleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                val latestOnResize by rememberUpdatedState(onResizeItemBy)
                                val latestOnRecord by rememberUpdatedState(onRecordDragSnapshot)
                                val latestOnPersist by rememberUpdatedState(onPersistBoard)
                                val latestOnCancel by rememberUpdatedState(onCancelDragSnapshot)
                                if (!item.isYouTubeCard) {
                                    val rotateHandleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                    val latestOnSetRotation by rememberUpdatedState(onSetItemRotation)
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        border = BorderStroke(
                                            width = (1.5f / curScale).coerceIn(1f, 3f).dp,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(handlePadDp)
                                            .size(handleSizeDp)
                                            .testTag("board_rotate_handle_${item.id}")
                                            .onGloballyPositioned { rotateHandleCoordsRef[0] = it }
                                            .pointerInput(item.id) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    if (latestItem.isLocked ||
                                                        pointerState.pressedCount > 1 ||
                                                        pointerState.hadMultiTouchInGesture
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
                                                            if (aborted || latestItem.isLocked ||
                                                                event.changes.count { it.pressed } > 1 ||
                                                                pointerState.pressedCount > 1 ||
                                                                pointerState.hadMultiTouchInGesture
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
                                                            change.consume()
                                                            val curLocal = resolveBoardLocal(pointerId.value, change.position)
                                                            if (!started && (curLocal - startLocal).getDistance() >= 2.5f * densityPx) {
                                                                started = true
                                                                latestOnRecord()
                                                            }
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
                                                modifier = Modifier.size((15f / curScale).coerceIn(9f, 36f).dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(handlePadDp)
                                        .size(handleSizeDp)
                                        .testTag("board_resize_handle_${item.id}")
                                        .onGloballyPositioned { handleCoordsRef[0] = it }
                                        .pointerInput(item.id) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                if (latestItem.isLocked ||
                                                    pointerState.pressedCount > 1 ||
                                                    pointerState.hadMultiTouchInGesture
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
                                                        snapGuideX = null
                                                        snapGuideY = null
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
                                                        if (aborted || latestItem.isLocked ||
                                                            event.changes.count { it.pressed } > 1 ||
                                                            pointerState.pressedCount > 1 ||
                                                            pointerState.hadMultiTouchInGesture
                                                        ) {
                                                            abortCb()
                                                            return@awaitEachGesture
                                                        }
                                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                        if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                                            change.consume()
                                                            snapGuideX = null
                                                            snapGuideY = null
                                                            if (started && !aborted) {
                                                                started = false
                                                                latestOnPersist()
                                                            }
                                                            return@awaitEachGesture
                                                        }
                                                        change.consume()
                                                        val curRoot = resolveResizeLocal(pointerId.value, change.position)
                                                        val totalRootDelta = curRoot - startRoot
                                                        if (!started && totalRootDelta.getDistance() >= 2.5f * densityPx) {
                                                            started = true
                                                            latestOnRecord()
                                                        }
                                                        if (started && !aborted) {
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
                                                            val deltaFromStart = localDx * 0.65f + localDyAsWidth * 0.35f
                                                            val rawTargetW = (startWidthDp + deltaFromStart).coerceIn(84f, 520f)
                                                            val targetW = if (currentSnapResizeEnabled) {
                                                                val snapped = computeResizeSnap(
                                                                    selfId = cur.id,
                                                                    rawWidthDp = rawTargetW,
                                                                    x = cur.x,
                                                                    y = cur.y,
                                                                    aspectRatio = r,
                                                                    rotationDeg = cur.rotationDeg,
                                                                    isNote = false,
                                                                    minWidthDp = 84f,
                                                                    maxWidthDp = 520f,
                                                                    others = currentSnapBounds,
                                                                    gapDp = if (currentSnapFlushBorders) 0f else 8f,
                                                                    snapCenters = currentSnapCenters
                                                                )
                                                                snapGuideX = snapped.guideX
                                                                snapGuideY = snapped.guideY
                                                                snapped.widthDp
                                                            } else {
                                                                snapGuideX = null
                                                                snapGuideY = null
                                                                rawTargetW
                                                            }
                                                            val stepDelta = targetW - lastAppliedWidthDp
                                                            if (abs(stepDelta) >= 0.25f) {
                                                                lastAppliedWidthDp = targetW
                                                                latestOnResize(cur.id, stepDelta)
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    snapGuideX = null
                                                    snapGuideY = null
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
                                            contentDescription = strings.cardsFullscreenDesc,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size((15f / curScale).coerceIn(9f, 36f).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // 2b. Group Header Titles rendered ABOVE group boxes & images (draggable anytime when unlocked)
        sortedGroups.forEach { group ->
            val isGroupSelected = selection == BoardSelection.Group(group.id)
            if (!isGroupSelected && group.id !in visibleGroupIds) return@forEach

            key("grphdr_${group.id}") {
                val frameColor = remember(group.colorHex) { group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38) }
                val layoutZoom = quantizedGroupLayoutZoom
                val maxBadgeW = (group.widthDp * layoutZoom).coerceIn(64f, 1000f)

                val members = remember(group.memberIds) { group.memberIds.toSet() }
                val hasLockedMembers = remember(items, notes, members) {
                    items.any { it.id in members && it.isLocked } ||
                        notes.any { it.id in members && it.isLocked }
                }
                val latestGroup by rememberUpdatedState(group)
                val latestLayoutZoom by rememberUpdatedState(layoutZoom)
                val latestCanDragHeader by rememberUpdatedState(!group.isLocked && !hasLockedMembers)

                val badgeShape = RoundedCornerShape(
                    topStart = (10f * layoutZoom).coerceIn(3f, 12f).dp,
                    bottomEnd = (10f * layoutZoom).coerceIn(3f, 12f).dp
                )
                Box(
                    modifier = Modifier
                        .zIndex(100f)
                        .graphicsLayer {
                            val z = boardZoom
                            val es = if (layoutZoom > 0f) z / layoutZoom else 1f
                            translationX = group.x * z * densityPx + boardPanX
                            translationY = group.y * z * densityPx + boardPanY
                            scaleX = es
                            scaleY = es
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .unboundedMaxWidth(maxBadgeW.dp)
                        .clip(badgeShape)
                        .background(frameColor.copy(alpha = 0.94f), badgeShape)
                        .testTag("board_group_header_${group.id}")
                        .pointerInput(group.id) {
                            var prevSelection: BoardSelection? = null
                            var rawGroupX = 0f
                            var rawGroupY = 0f
                            var groupSnapExcludedIds: Set<String> = emptySet()
                            detectBoardElementTapAndDrag(
                                pointerState = pointerState,
                                canStartDrag = { latestCanDragHeader },
                                localScaleProvider = {
                                    val lz = latestLayoutZoom
                                    if (lz > 0f) latestZoom / lz else 1f
                                },
                                onTap = {
                                    if (!latestMultiSelectMode) {
                                        selection = BoardSelection.Group(latestGroup.id)
                                    }
                                },
                                onDoubleTap = {
                                    editingGroupTarget = latestGroup
                                },
                                onDragStart = {
                                    onRecordDragSnapshot()
                                    prevSelection = selection
                                    rawGroupX = latestGroup.x
                                    rawGroupY = latestGroup.y
                                    groupSnapExcludedIds = latestGroup.memberIds.toSet() + latestGroup.id
                                    selection = BoardSelection.Group(latestGroup.id)
                                },
                                onDragEnd = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                },
                                onDragCancel = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    selection = prevSelection
                                    onCancelDragSnapshot()
                                },
                                onMultiTouchAbort = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    selection = prevSelection
                                    onCancelDragSnapshot()
                                }
                            ) { dragAmount ->
                                val zoomNow = latestLayoutZoom
                                val dxDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                                val dyDp = with(density) { (dragAmount.y / zoomNow).toDp().value }
                                val curGrp = latestGroup
                                if (currentSnapEnabled || currentSnapFlushBorders || currentSnapCenters) {
                                    rawGroupX += dxDp
                                    rawGroupY += dyDp
                                    val snapped = computeSnap(
                                        selfId = curGrp.id,
                                        rawX = rawGroupX,
                                        rawY = rawGroupY,
                                        w = curGrp.widthDp,
                                        h = curGrp.heightDp,
                                        others = currentSnapBounds.filterNot { it.id in groupSnapExcludedIds },
                                        gap = if (currentSnapFlushBorders) 0f else 8f,
                                        snapEdges = currentSnapEnabled || currentSnapFlushBorders,
                                        snapCenters = currentSnapCenters
                                    )
                                    snapGuideX = snapped.guideX
                                    snapGuideY = snapped.guideY
                                    onMoveGroupBy(curGrp.id, snapped.x - curGrp.x, snapped.y - curGrp.y)
                                } else {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onMoveGroupBy(curGrp.id, dxDp, dyDp)
                                }
                            }
                        }
                ) {
                    val badgeTint = frameColor.contrastingTextColor()
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (group.isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.lockedBadge,
                                tint = badgeTint,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2c. Board Notes rendered ABOVE Group Boxes, Images, and Group Header Titles
        sortedNotes.forEach { note ->
            val isSingleSelected = !multiSelectMode && selection == BoardSelection.Note(note.id)
            val isMultiSelected = multiSelectMode && note.id in multiSelectedIds
            val isHighlighted = isSingleSelected || isMultiSelected
            if (!isHighlighted && note.id !in visibleNoteIds) return@forEach

            key("note_${note.id}") {
                val layoutZoom = stableBoardElementLayoutScale(
                    maxDimDp = note.widthDp,
                    density = densityPx
                )
                val quantizedExtraScale = if (layoutZoom > 0f) quantizedHandleZoom / layoutZoom else 1f
                val displayWidthDp = note.widthDp * layoutZoom
                val noteBg = remember(note.colorHex) { note.colorHex.toComposeColorOrNull() } ?: MaterialTheme.colorScheme.surfaceContainer
                val noteFg = remember(note.textColorHex) { note.textColorHex.toComposeColorOrNull() } ?: MaterialTheme.colorScheme.onSurface

                val latestNote by rememberUpdatedState(note)
                val latestLayoutZoom by rememberUpdatedState(layoutZoom)
                val latestCanDragNote by rememberUpdatedState(!note.isLocked)

                    val noteCornerDp = (10f * layoutZoom).coerceIn(1.5f, 14f).dp
                    val notePadDp = (12f * layoutZoom).coerceIn(1f, 18f).dp
                    val handlePadDp = (22f * layoutZoom).coerceIn(4f, 26f).dp
                    val noteFontSp = (note.fontSizeSp * layoutZoom).coerceIn(1.2f, 44f).sp
                    val noteLineHeightSp = (note.fontSizeSp * 1.32f * layoutZoom).coerceIn(1.6f, 56f).sp

                    Surface(
                        modifier = Modifier
                            .zIndex(if (activeDraggedNoteId == note.id) 260f else 200f)
                            .graphicsLayer {
                                val z = boardZoom
                                val es = if (layoutZoom > 0f) z / layoutZoom else 1f
                                translationX = note.x * z * densityPx + boardPanX
                                translationY = note.y * z * densityPx + boardPanY
                                scaleX = es
                                scaleY = es
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .unboundedFixedWidth(displayWidthDp.dp)
                            .onSizeChanged { sz ->
                                val hDp = sz.height / (densityPx * layoutZoom).coerceAtLeast(0.01f)
                                if (hDp > 10f) noteHeightsDp[note.id] = hDp
                            }
                            .testTag("board_note_${note.id}")
                            .pointerInput(note.id) {
                                var rawX = 0f
                                var rawY = 0f
                                var prevSelection: BoardSelection? = null
                                detectBoardElementTapAndDrag(
                                    pointerState = pointerState,
                                    canStartDrag = { latestCanDragNote },
                                    localScaleProvider = {
                                        val lz = latestLayoutZoom
                                        if (lz > 0f) latestZoom / lz else 1f
                                    },
                                    onTap = {
                                        if (latestMultiSelectMode) {
                                            multiSelectedIds = if (note.id in latestMultiSelectedIds) {
                                                latestMultiSelectedIds - note.id
                                            } else {
                                                latestMultiSelectedIds + note.id
                                            }
                                        } else {
                                            selection = BoardSelection.Note(note.id)
                                            onBringNoteToFront(note.id)
                                        }
                                    },
                                    onDoubleTap = {
                                        if (!latestMultiSelectMode && !latestNote.isLocked) {
                                            selection = BoardSelection.Note(latestNote.id)
                                            noteEditorTarget = latestNote
                                        }
                                    },
                                    onDragStart = {
                                        onRecordDragSnapshot()
                                        activeDraggedNoteId = latestNote.id
                                        rawX = latestNote.x
                                        rawY = latestNote.y
                                        prevSelection = selection
                                        if (latestMultiSelectMode) {
                                            if (latestNote.id !in latestMultiSelectedIds) {
                                                multiSelectedIds = latestMultiSelectedIds + latestNote.id
                                            }
                                        } else {
                                            selection = BoardSelection.Note(latestNote.id)
                                        }
                                    },
                                    onDragEnd = {
                                        activeDraggedNoteId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) {
                                            onBringNoteToFront(latestNote.id)
                                        }
                                        onPersistBoard()
                                    },
                                    onDragCancel = {
                                        activeDraggedNoteId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) selection = prevSelection
                                        onCancelDragSnapshot()
                                    },
                                    onMultiTouchAbort = {
                                        activeDraggedNoteId = null
                                        snapGuideX = null
                                        snapGuideY = null
                                        if (!latestMultiSelectMode) selection = prevSelection
                                        onCancelDragSnapshot()
                                    }
                                ) { dragAmount ->
                                    val zoomNow = latestLayoutZoom
                                    val dxDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                                    val dyDp = with(density) { (dragAmount.y / zoomNow).toDp().value }

                                    if (latestMultiSelectMode && latestMultiSelectedIds.size > 1) {
                                        snapGuideX = null
                                        snapGuideY = null
                                        onMoveSelectionBy(latestMultiSelectedIds, dxDp, dyDp)
                                    } else {
                                        rawX += dxDp
                                        rawY += dyDp

                                        if (currentSnapEnabled || currentSnapFlushBorders || currentSnapCenters) {
                                            val snapped = computeSnap(
                                                selfId = latestNote.id,
                                                rawX = rawX,
                                                rawY = rawY,
                                                w = latestNote.widthDp,
                                                h = noteHeightsDp[latestNote.id] ?: 100f,
                                                others = currentSnapBounds,
                                                gap = if (currentSnapFlushBorders) 0f else 8f,
                                                snapEdges = currentSnapEnabled || currentSnapFlushBorders,
                                                snapCenters = currentSnapCenters
                                            )
                                            snapGuideX = snapped.guideX
                                            snapGuideY = snapped.guideY
                                            onSetNotePosition(latestNote.id, snapped.x, snapped.y)
                                        } else {
                                            snapGuideX = null
                                            snapGuideY = null
                                            onSetNotePosition(latestNote.id, rawX, rawY)
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(noteCornerDp),
                        color = noteBg,
                        border = BorderStroke(
                            width = ((if (isHighlighted) 1.85f else 1f) / quantizedExtraScale).coerceIn(0.6f, 2f).dp,
                            color = if (isHighlighted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        shadowElevation = 0.dp
                    ) {
                        val isColorCard = isBoardColorSwatchNote(note.text, note.colorHex)
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isColorCard) {
                                        Modifier.heightIn(min = (displayWidthDp * 0.68f).dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(notePadDp)
                        ) {
                            Text(
                                text = note.text,
                                color = noteFg,
                                fontSize = noteFontSp,
                                lineHeight = noteLineHeightSp,
                                fontWeight = if (note.isBold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (note.isItalic) FontStyle.Italic else FontStyle.Normal,
                                textAlign = when (note.textAlign) {
                                    "CENTER" -> TextAlign.Center
                                    "END" -> TextAlign.End
                                    else -> TextAlign.Start
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(if (isColorCard) Alignment.BottomCenter else Alignment.TopStart)
                                    .padding(end = if ((isSingleSelected && !note.isLocked) || isMultiSelected) handlePadDp else 0.dp)
                            )

                            if (isMultiSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = strings.selectedBadge,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }

                            if (note.isLocked && isSingleSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.68f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.lockedBadge,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }

                            if (isSingleSelected && !note.isLocked) {
                                val noteHandleCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                val latestOnResizeNote by rememberUpdatedState(onResizeNoteBy)
                                val latestOnRecordNote by rememberUpdatedState(onRecordDragSnapshot)
                                val latestOnPersistNote by rememberUpdatedState(onPersistBoard)
                                val latestOnCancelNote by rememberUpdatedState(onCancelDragSnapshot)
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(26.dp)
                                        .testTag("board_note_resize_handle_${note.id}")
                                        .onGloballyPositioned { noteHandleCoordsRef[0] = it }
                                        .pointerInput(note.id) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                if (latestNote.isLocked ||
                                                    pointerState.pressedCount > 1 ||
                                                    pointerState.hadMultiTouchInGesture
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
                                                var started = false
                                                var aborted = false
                                                val abortCb: () -> Unit = {
                                                    if (!aborted) {
                                                        aborted = true
                                                        snapGuideX = null
                                                        snapGuideY = null
                                                        if (started) {
                                                            started = false
                                                            latestOnCancelNote()
                                                        }
                                                    }
                                                }
                                                pointerState.activeDragAborts.add(abortCb)
                                                try {
                                                    var lastAppliedNoteWidthDp = startWidthDp.coerceIn(110f, 360f)
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                                        if (aborted || latestNote.isLocked ||
                                                            event.changes.count { it.pressed } > 1 ||
                                                            pointerState.pressedCount > 1 ||
                                                            pointerState.hadMultiTouchInGesture
                                                        ) {
                                                            abortCb()
                                                            return@awaitEachGesture
                                                        }
                                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                        if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                                                            change.consume()
                                                            snapGuideX = null
                                                            snapGuideY = null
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
                                                            val rawTargetW = (startWidthDp + deltaFromStart).coerceIn(110f, 360f)
                                                            val targetW = if (currentSnapResizeEnabled) {
                                                                val curN = latestNote
                                                                val snapped = computeResizeSnap(
                                                                    selfId = curN.id,
                                                                    rawWidthDp = rawTargetW,
                                                                    x = curN.x,
                                                                    y = curN.y,
                                                                    aspectRatio = 1f,
                                                                    rotationDeg = 0f,
                                                                    isNote = true,
                                                                    minWidthDp = 110f,
                                                                    maxWidthDp = 360f,
                                                                    others = currentSnapBounds,
                                                                    gapDp = if (currentSnapFlushBorders) 0f else 8f,
                                                                    snapCenters = currentSnapCenters
                                                                )
                                                                snapGuideX = snapped.guideX
                                                                snapGuideY = snapped.guideY
                                                                snapped.widthDp
                                                            } else {
                                                                snapGuideX = null
                                                                snapGuideY = null
                                                                rawTargetW
                                                            }
                                                            val stepDelta = targetW - lastAppliedNoteWidthDp
                                                            if (abs(stepDelta) >= 0.25f) {
                                                                lastAppliedNoteWidthDp = targetW
                                                                latestOnResizeNote(latestNote.id, stepDelta)
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    snapGuideX = null
                                                    snapGuideY = null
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
                                            contentDescription = strings.boardNoteSizeLabel,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
            }
        }
        } // End UnboundedBoardWorldLayout
        } // End key(activeBoard.id)

        // 3. Smart Snapping Guide Lines Overlay
        if (snapGuideX != null || snapGuideY != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        snapGuideX?.let { gx ->
                            val lineXPx = (gx * boardZoom).dp.toPx() + boardPanX
                            drawLine(
                                color = guideColor,
                                start = Offset(lineXPx, 0f),
                                end = Offset(lineXPx, size.height),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dash
                            )
                        }
                        snapGuideY?.let { gy ->
                            val lineYPx = (gy * boardZoom).dp.toPx() + boardPanY
                            drawLine(
                                color = guideColor,
                                start = Offset(0f, lineYPx),
                                end = Offset(size.width, lineYPx),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dash
                            )
                        }
                    }
            )
        }

        // 4. Empty Board State
        if (items.isEmpty() && notes.isEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp, vertical = if (isCompactLandscape) 12.dp else 24.dp)
                    .padding(top = if (isCompactLandscape && !isFullscreen) 46.dp else 0.dp)
                    .widthIn(max = if (isCompactLandscape) 460.dp else 390.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(if (isCompactLandscape) 16.dp else 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(if (isCompactLandscape) 44.dp else 60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Dashboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (isCompactLandscape) 22.dp else 28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(if (isCompactLandscape) 8.dp else 14.dp))
                    Text(
                        text = activeBoard.localizedName(strings),
                        style = if (isCompactLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(if (isCompactLandscape) 4.dp else 8.dp))
                    Text(
                        text = strings.boardEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(if (isCompactLandscape) 12.dp else 18.dp))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("empty_import_board_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.boardImagesBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { showCreateNoteDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NoteAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.boardNoteBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { showYouTubeDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("board_empty_youtube_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartDisplay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.boardAddYouTubeBtn, maxLines = 1, softWrap = false)
                        }
                        if (showFbxImport) {
                            OutlinedButton(
                                onClick = { fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("board_empty_fbx_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.importFbxBtn, maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = { showPinterestDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("board_empty_pinterest_button")
                        ) {
                            PinterestLogoIcon(
                                contentDescription = null,
                                size = 18.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pinterestImportTitle, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { pasteImagesFromClipboard() },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("board_empty_paste_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.clipboardPasteImageBtn, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (eyedropperActive) {
            BoardEyedropperGestureLayer(
                viewportSize = boardViewportSize,
                boardPanX = boardPanX,
                boardPanY = boardPanY,
                boardZoom = boardZoom,
                items = items,
                notes = notes,
                globalGrayscale = globalGrayscale,
                boardBgColor = boardBg,
                sampledHex = sampledBoardHex,
                onSampledHexChange = { sampledBoardHex = it },
                onDismiss = {
                    eyedropperActive = false
                    sampledBoardHex = null
                }
            )
        }

        // 5. Top Floating Board Toolbar OR Minimal Fullscreen Pill
        if (isFullscreen) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = !effectiveLockAll
                            lockNewImports = next
                            if (items.isNotEmpty() || notes.isNotEmpty()) onToggleLockAll(next)
                        },
                        modifier = Modifier.testTag("board_lock_all_button")
                    ) {
                        Icon(
                            imageVector = if (effectiveLockAll) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (effectiveLockAll) strings.boardUnlockAllDesc else strings.boardLockAllDesc,
                            tint = if (effectiveLockAll) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("board_exit_fullscreen_button")
                    ) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = strings.exitFullscreen)
                    }
                }
            }
        } else if (isCompactLandscape) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .widthIn(max = (viewportAvailMaxWidth - 20.dp).coerceAtLeast(200.dp)),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { showBoardLibrary = true },
                        modifier = Modifier.testTag("open_board_library_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "${strings.boardLibraryTitle} (${activeBoard.localizedName(strings)})",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("board_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.boardUndoDesc)
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("board_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.boardRedoDesc)
                    }
                    IconButton(
                        onClick = {
                            val next = !showAddMenuPopover
                            showAddMenuPopover = next
                            if (next) showFiltersPopover = false
                        },
                        colors = if (showAddMenuPopover) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_add_menu_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.boardAddMenuDesc)
                    }
                    VerticalDivider(
                        modifier = Modifier
                            .height(22.dp)
                            .padding(horizontal = 2.dp)
                    )
                    Surface(
                        onClick = { fitBoardToContent() },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        BoardZoomMarkerPill(
                            mode = boardZoomIndicatorMode,
                            settledZoom = settledZoom,
                            liveZoomProvider = { boardZoom },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            if (!multiSelectMode) {
                                multiSelectedIds = emptySet()
                            } else {
                                selection = null
                                showAddMenuPopover = false
                                showFiltersPopover = false
                            }
                        },
                        colors = if (multiSelectMode) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_multiselect_button")
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = strings.boardSelSuffix)
                    }
                    IconButton(
                        onClick = {
                            val next = !effectiveLockAll
                            lockNewImports = next
                            if (items.isNotEmpty() || notes.isNotEmpty()) {
                                onToggleLockAll(next)
                            }
                        },
                        colors = if (effectiveLockAll) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_lock_all_button")
                    ) {
                        Icon(
                            imageVector = if (effectiveLockAll) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (effectiveLockAll) strings.boardUnlockAllDesc else strings.boardLockAllDesc
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = !showSnapMenuPopover
                            showSnapMenuPopover = next
                            if (next) {
                                showAddMenuPopover = false
                                showFiltersPopover = false
                            }
                        },
                        colors = if (anySnapEnabled || showSnapMenuPopover) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_snap_button")
                    ) {
                        Icon(BoardSnapMagnetIcon, contentDescription = strings.boardSnapDesc)
                    }
                    IconButton(
                        onClick = { globalGrayscale = !globalGrayscale },
                        colors = if (globalGrayscale) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_global_grayscale_button")
                    ) {
                        Icon(Icons.Rounded.Contrast, contentDescription = strings.cardsGrayscaleDesc)
                    }
                    IconButton(
                        onClick = {
                            eyedropperActive = !eyedropperActive
                            if (eyedropperActive) {
                                selection = null
                                multiSelectMode = false
                                multiSelectedIds = emptySet()
                                showAddMenuPopover = false
                                showFiltersPopover = false
                                showSnapMenuPopover = false
                            } else {
                                sampledBoardHex = null
                            }
                        },
                        colors = if (eyedropperActive) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_eyedropper_button")
                    ) {
                        Icon(Icons.Rounded.Colorize, contentDescription = strings.boardEyedropperDesc)
                    }
                    IconButton(
                        onClick = {
                            val totalCount = (items.size + notes.size).coerceAtLeast(1)
                            val adaptiveCols = ceil(sqrt(totalCount.toDouble())).toInt().coerceIn(2, 6)
                            val cols = if (boardViewportSize.width > boardViewportSize.height * 1.15f) {
                                adaptiveCols.coerceAtLeast(3)
                            } else {
                                adaptiveCols
                            }
                            pendingFitGrid = true
                            onArrangeGrid(cols)
                        },
                        enabled = items.isNotEmpty() || notes.isNotEmpty(),
                        modifier = Modifier.testTag("board_arrange_button")
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = strings.boardArrangeGridDesc)
                    }
                    IconButton(
                        onClick = { showFloatingWindowsDialog = true },
                        colors = if (isFloatingBoardRunning || floatingImageWindows.isNotEmpty()) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        },
                        modifier = Modifier.testTag("board_floating_window_button")
                    ) {
                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = strings.boardFloatingWindowDesc)
                    }
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("board_fullscreen_button")
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    // Row 1: Boards Icon, Undo, Redo, Add Menu (+), Floating Window, Fullscreen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showBoardLibrary = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_board_library_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "${strings.boardLibraryTitle} (${activeBoard.localizedName(strings)})",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = onUndo,
                            enabled = canUndo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.boardUndoDesc)
                        }

                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.boardRedoDesc)
                        }

                        IconButton(
                            onClick = {
                                val next = !showAddMenuPopover
                                showAddMenuPopover = next
                                if (next) {
                                    showFiltersPopover = false
                                    showSnapMenuPopover = false
                                }
                            },
                            colors = if (showAddMenuPopover) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_add_menu_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.boardAddMenuDesc)
                        }

                        IconButton(
                            onClick = { showFloatingWindowsDialog = true },
                            colors = if (isFloatingBoardRunning || floatingImageWindows.isNotEmpty()) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_floating_window_button")
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = strings.boardFloatingWindowDesc)
                        }

                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_fullscreen_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                        }
                    }

                    // Row 2: Zoom Reset/Center, Multi-select, Lock All, Snap (Magnet), Grayscale, Eyedropper, Arrange Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { fitBoardToContent() },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            BoardZoomMarkerPill(
                                mode = boardZoomIndicatorMode,
                                settledZoom = settledZoom,
                                liveZoomProvider = { boardZoom },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                multiSelectMode = !multiSelectMode
                                if (!multiSelectMode) {
                                    multiSelectedIds = emptySet()
                                } else {
                                    selection = null
                                    showAddMenuPopover = false
                                    showFiltersPopover = false
                                }
                            },
                            colors = if (multiSelectMode) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_multiselect_button")
                        ) {
                            Icon(Icons.Rounded.Checklist, contentDescription = strings.boardSelSuffix)
                        }

                        IconButton(
                            onClick = {
                                val next = !effectiveLockAll
                                lockNewImports = next
                                if (items.isNotEmpty() || notes.isNotEmpty()) {
                                    onToggleLockAll(next)
                                }
                            },
                            colors = if (effectiveLockAll) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_lock_all_button")
                        ) {
                            Icon(
                                imageVector = if (effectiveLockAll) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (effectiveLockAll) strings.boardUnlockAllDesc else strings.boardLockAllDesc
                            )
                        }

                        IconButton(
                            onClick = {
                                val next = !showSnapMenuPopover
                                showSnapMenuPopover = next
                                if (next) {
                                    showAddMenuPopover = false
                                    showFiltersPopover = false
                                }
                            },
                            colors = if (anySnapEnabled || showSnapMenuPopover) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_snap_button")
                        ) {
                            Icon(BoardSnapMagnetIcon, contentDescription = strings.boardSnapDesc)
                        }

                        IconButton(
                            onClick = { globalGrayscale = !globalGrayscale },
                            colors = if (globalGrayscale) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_global_grayscale_button")
                        ) {
                            Icon(Icons.Rounded.Contrast, contentDescription = strings.cardsGrayscaleDesc)
                        }

                        IconButton(
                            onClick = {
                                eyedropperActive = !eyedropperActive
                                if (eyedropperActive) {
                                    selection = null
                                    multiSelectMode = false
                                    multiSelectedIds = emptySet()
                                    showAddMenuPopover = false
                                    showFiltersPopover = false
                                    showSnapMenuPopover = false
                                } else {
                                    sampledBoardHex = null
                                }
                            },
                            colors = if (eyedropperActive) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_eyedropper_button")
                        ) {
                            Icon(Icons.Rounded.Colorize, contentDescription = strings.boardEyedropperDesc)
                        }

                        IconButton(
                            onClick = {
                                val totalCount = (items.size + notes.size).coerceAtLeast(1)
                                val adaptiveCols = ceil(sqrt(totalCount.toDouble())).toInt().coerceIn(2, 6)
                                val cols = if (boardViewportSize.width > boardViewportSize.height * 1.15f) {
                                    adaptiveCols.coerceAtLeast(3)
                                } else {
                                    adaptiveCols
                                }
                                pendingFitGrid = true
                                onArrangeGrid(cols)
                            },
                            enabled = items.isNotEmpty() || notes.isNotEmpty(),
                            modifier = Modifier.testTag("board_arrange_button")
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = strings.boardArrangeGridDesc)
                        }
                    }
                }
            }
        }

        if (!isFullscreen && showSnapMenuPopover) {
            @OptIn(ExperimentalLayoutApi::class)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (isCompactLandscape) 60.dp else 116.dp,
                        start = 12.dp,
                        end = 12.dp
                    )
                    .widthIn(max = if (isCompactLandscape) 520.dp else 400.dp)
                    .testTag("board_snap_popover"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                FlowRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoardMenuActionChip(
                        icon = BoardSnapMagnetIcon,
                        label = strings.boardSnapMoveLabel,
                        selected = snapEnabled,
                        onClick = { snapEnabled = !snapEnabled },
                        modifier = Modifier.testTag("board_snap_move_chip")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.OpenInFull,
                        label = strings.boardSnapScaleLabel,
                        selected = snapResizeEnabled,
                        onClick = { snapResizeEnabled = !snapResizeEnabled },
                        modifier = Modifier.testTag("board_snap_scale_chip")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.FitScreen,
                        label = strings.boardSnapFlushLabel,
                        selected = snapFlushBorders,
                        onClick = { snapFlushBorders = !snapFlushBorders },
                        modifier = Modifier.testTag("board_snap_flush_chip")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.CenterFocusStrong,
                        label = strings.boardSnapCenterLabel,
                        selected = snapCenters,
                        onClick = { snapCenters = !snapCenters },
                        modifier = Modifier.testTag("board_snap_center_chip")
                    )
                }
            }
        }

        if (!isFullscreen && showAddMenuPopover) {
            @OptIn(ExperimentalLayoutApi::class)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (isCompactLandscape) 60.dp else 116.dp,
                        start = 12.dp,
                        end = 12.dp
                    )
                    .widthIn(max = if (isCompactLandscape) 620.dp else 440.dp)
                    .testTag("board_add_menu_popover"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                FlowRow(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoardMenuActionChip(
                        icon = Icons.Rounded.NoteAdd,
                        label = strings.boardNewNoteTitle,
                        onClick = {
                            showAddMenuPopover = false
                            showCreateNoteDialog = true
                        },
                        modifier = Modifier.testTag("board_add_note_button")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.AddPhotoAlternate,
                        label = strings.boardImagesBtn,
                        onClick = {
                            showAddMenuPopover = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("board_import_button")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.SmartDisplay,
                        label = strings.boardAddYouTubeBtn,
                        onClick = {
                            showAddMenuPopover = false
                            showYouTubeDialog = true
                        },
                        modifier = Modifier.testTag("board_add_youtube_button")
                    )
                    if (showFbxImport) {
                        BoardMenuActionChip(
                            icon = Icons.Rounded.ViewInAr,
                            label = strings.importFbxBtn,
                            onClick = {
                                showAddMenuPopover = false
                                fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.testTag("board_import_fbx_button")
                        )
                    }
                    BoardMenuActionChip(
                        icon = null,
                        leadingContent = {
                            PinterestLogoIcon(
                                contentDescription = null,
                                size = 18.dp
                            )
                        },
                        label = strings.pinterestImportTitle,
                        onClick = {
                            showAddMenuPopover = false
                            showPinterestDialog = true
                        },
                        modifier = Modifier.testTag("board_pinterest_import_button")
                    )
                    BoardMenuActionChip(
                        icon = Icons.Rounded.ContentPaste,
                        label = strings.clipboardPasteImageBtn,
                        onClick = {
                            showAddMenuPopover = false
                            pasteImagesFromClipboard()
                        },
                        modifier = Modifier.testTag("board_paste_button")
                    )
                }
            }
        }

        val warmupPct = boardWarmupProgress
        if (warmupPct != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = when {
                            isFullscreen -> 60.dp
                            isCompactLandscape -> 62.dp
                            else -> 118.dp
                        }
                    )
                    .widthIn(max = 280.dp)
                    .testTag("board_warmup_progress_bar"),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.boardWarmupLoadingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { warmupPct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        // 6. Bottom Dock: Multi-select OR Selected Image / Note / Group Inspector
        val dockModifier = Modifier
            .align(Alignment.BottomCenter)
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = if (isCompactLandscape) 6.dp else 14.dp)

        if (eyedropperActive) {
            BoardEyedropperBottomDock(
                sampledHex = sampledBoardHex,
                onCopyHex = { },
                onAddColorCard = { hex ->
                    val center = viewportCenterBoardDp()
                    val textColor = if (CharacterPaletteGenerator.isLightColorHex(hex)) "#14161B" else "#FFFFFF"
                    onAddNote(hex, hex, 15f, "CENTER", true, false, textColor, center?.first, center?.second)
                },
                onClose = {
                    eyedropperActive = false
                    sampledBoardHex = null
                },
                modifier = dockModifier
            )
        } else if (multiSelectMode) {
            Surface(
                modifier = dockModifier,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = if (isCompactLandscape) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${multiSelectedIds.size} ${strings.boardSelSuffix}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = {
                            multiSelectedIds = (items.map { it.id } + notes.map { it.id }).toSet()
                        },
                        enabled = items.isNotEmpty() || notes.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.boardAllBtn, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { showCreateGroupDialog = true },
                        enabled = multiSelectedIds.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("board_group_selection_button")
                    ) {
                        Text(strings.boardGroupBtn, maxLines = 1, softWrap = false)
                    }
                    val selectedImageIds = items.asSequence().map { it.id }.filter { it in multiSelectedIds }.toSet()
                    val selectedNoteIds = notes.asSequence().map { it.id }.filter { it in multiSelectedIds }.toSet()
                    IconButton(
                        onClick = {
                            onDuplicateItems(selectedImageIds) { newIds ->
                                multiSelectedIds = newIds.toSet()
                            }
                        },
                        enabled = selectedImageIds.isNotEmpty(),
                        modifier = Modifier.testTag("board_multi_duplicate_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateLabel)
                    }
                    IconButton(
                        onClick = {
                            val imgIds = selectedImageIds.toSet()
                            val noteIds = selectedNoteIds.toSet()
                            pendingDeleteAction = {
                                onDeleteSelection(imgIds, noteIds)
                                multiSelectedIds = emptySet()
                                multiSelectMode = false
                            }
                        },
                        enabled = selectedImageIds.isNotEmpty() || selectedNoteIds.isNotEmpty(),
                        modifier = Modifier.testTag("board_multi_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteBtn,
                            tint = if (selectedImageIds.isNotEmpty() || selectedNoteIds.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            multiSelectMode = false
                            multiSelectedIds = emptySet()
                        }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                    }
                }
            }
        } else if (selectedImage != null) {
            val isSelYouTube = selectedImage.isYouTubeCard
            val isSelFbx = selectedImage.isFbxModel
            val isSelYouTubePlaying = isSelYouTube && playingYouTubeItemId == selectedImage.id
            val isPix = isValidPixelGridCode(selectedImage.pixelDim)
            val isBlurred = selectedImage.blurRadius > 0.5f
            val hasActiveImageFilters = (!isSelYouTube && !isSelFbx && (
                selectedImage.isGrayscale ||
                    isPix ||
                    (showCardBlur && isBlurred)
                )) || selectedImage.opacity < 0.99f

            Column(
                modifier = dockModifier.widthIn(max = if (isCompactLandscape) 720.dp else 580.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 3.dp else 6.dp)
            ) {
                if (showFiltersPopover) {
                    var blurSliderUndoRecorded by remember(selectedImage.id) { mutableStateOf(false) }
                    var opacitySliderUndoRecorded by remember(selectedImage.id) { mutableStateOf(false) }
                    val blurPercent = if (!isBlurred) {
                        0
                    } else {
                        ((selectedImage.blurRadius.coerceIn(4f, 40f) / 40f) * 100f).roundToInt().coerceIn(5, 100)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("board_filters_popover")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isSelYouTube && !isSelFbx) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BoardMenuActionChip(
                                        icon = Icons.Rounded.Contrast,
                                        label = strings.cardsGrayscaleDesc,
                                        selected = selectedImage.isGrayscale,
                                        showLabel = selectedImage.isGrayscale,
                                        onClick = { onToggleGrayscale(selectedImage.id) },
                                        modifier = Modifier.testTag("board_image_grayscale_button")
                                    )
                                    if (showCardBlur) {
                                        BoardMenuActionChip(
                                            icon = Icons.Rounded.BlurOn,
                                            label = strings.blurChipLabel,
                                            selected = isBlurred,
                                            showLabel = isBlurred,
                                            onClick = { onToggleBlur(selectedImage.id) },
                                            modifier = Modifier.testTag("board_image_blur_button")
                                        )
                                        if (isBlurred && !hideFilterSavePngButtons) {
                                            IconButton(
                                                onClick = {
                                                    exportBoardBlurPng(
                                                        filePath = selectedImage.filePath,
                                                        blurRadius = selectedImage.blurRadius,
                                                        cropLeft = selectedImage.cropLeft,
                                                        cropTop = selectedImage.cropTop,
                                                        cropRight = selectedImage.cropRight,
                                                        cropBottom = selectedImage.cropBottom
                                                    )
                                                },
                                                modifier = Modifier.testTag("board_export_blur_png_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = strings.exportBlurPngDesc,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    BoardMenuActionChip(
                                        icon = Icons.Rounded.GridOn,
                                        label = if (isPix) formatPixelGridLabel(selectedImage.pixelDim) else strings.cardsPixelationDesc,
                                        selected = isPix,
                                        showLabel = isPix,
                                        onClick = { onCyclePixelDim(selectedImage.id) },
                                        modifier = Modifier.testTag("board_image_pixel_button")
                                    )
                                    if (isPix && !hideFilterSavePngButtons) {
                                        IconButton(
                                            onClick = { exportBoardPixelPng(selectedImage.filePath, selectedImage.pixelDim) },
                                            modifier = Modifier.testTag("board_export_pixel_png_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = strings.exportPixelPngDesc,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                if (showCardBlur) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BlurOn,
                                            contentDescription = strings.blurChipLabel,
                                            tint = if (isBlurred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${blurPercent}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isBlurred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.widthIn(min = 36.dp)
                                        )
                                        Slider(
                                            value = blurPercent.toFloat(),
                                            onValueChange = { pct ->
                                                if (!blurSliderUndoRecorded) {
                                                    onRecordDragSnapshot()
                                                    blurSliderUndoRecorded = true
                                                }
                                                val nextRadius = if (pct <= 1f) {
                                                    0f
                                                } else {
                                                    (pct / 100f * 40f).coerceIn(4f, 40f)
                                                }
                                                onSetItemBlur(selectedImage.id, nextRadius, false)
                                            },
                                            onValueChangeFinished = {
                                                blurSliderUndoRecorded = false
                                                onSetItemBlur(selectedImage.id, selectedImage.blurRadius, true)
                                            },
                                            valueRange = 0f..100f,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("board_item_blur_slider")
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Opacity,
                                    contentDescription = strings.boardOpacityLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${(selectedImage.opacity * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 36.dp)
                                )
                                Slider(
                                    value = selectedImage.opacity.coerceIn(0.10f, 1f),
                                    onValueChange = { nextOpacity ->
                                        if (!opacitySliderUndoRecorded) {
                                            onRecordDragSnapshot()
                                            opacitySliderUndoRecorded = true
                                        }
                                        onSetItemOpacity(selectedImage.id, nextOpacity, false)
                                    },
                                    onValueChangeFinished = {
                                        opacitySliderUndoRecorded = false
                                        onSetItemOpacity(selectedImage.id, selectedImage.opacity.coerceIn(0.10f, 1f), true)
                                    },
                                    valueRange = 0.10f..1f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("board_item_opacity_slider")
                                )
                            }
                        }
                    }
                }
                var showDoubleTapHint by remember(selectedImage.id, isSelYouTube) {
                    mutableStateOf(true)
                }
                LaunchedEffect(selectedImage.id, isSelYouTube) {
                    if (!isSelYouTube) {
                        showDoubleTapHint = true
                        delay(3000L)
                        showDoubleTapHint = false
                    }
                }
                if (isSelYouTube || showDoubleTapHint) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("board_double_tap_hint")
                    ) {
                        Text(
                            text = if (isSelYouTube) {
                                selectedImage.youtubeTitle?.takeIf { it.isNotBlank() } ?: strings.youtubeVideoBadge
                            } else {
                                strings.boardDoubleTapFullscreenHint
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isCompactLandscape) 2.dp else 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = if (isCompactLandscape) 2.dp else 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelYouTube) {
                            IconButton(
                                onClick = {
                                    playingYouTubeItemId = if (isSelYouTubePlaying) null else selectedImage.id
                                },
                                modifier = Modifier.testTag("board_youtube_play_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isSelYouTubePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isSelYouTubePlaying) strings.closeBtn else strings.youtubePlayDesc,
                                    tint = if (isSelYouTubePlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    playingYouTubeItemId = null
                                    fullscreenItemId = selectedImage.id
                                },
                                modifier = Modifier.testTag("board_youtube_fullscreen_button")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                            }
                            IconButton(
                                onClick = {
                                    val vid = selectedImage.youtubeVideoId.orEmpty()
                                    if (YouTubeUrlParser.isValidVideoId(vid)) {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(YouTubeUrlParser.watchUrl(vid))).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                },
                                modifier = Modifier.testTag("board_youtube_external_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.youtubeOpenExternalDesc)
                            }
                        } else if (isSelFbx) {
                            IconButton(
                                onClick = { fullscreenItemId = selectedImage.id },
                                modifier = Modifier.testTag("board_fbx_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = strings.cardsFullscreenDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            IconButton(onClick = { onToggleMirror(selectedImage.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Flip,
                                    contentDescription = strings.cardsMirrorDesc,
                                    tint = if (selectedImage.isMirrored) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { onRotateItem(selectedImage.id) }) {
                                Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = strings.cardsRotateDesc)
                            }
                            IconButton(
                                onClick = { cropTransformItemId = selectedImage.id },
                                modifier = Modifier.testTag("board_free_transform_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Crop,
                                    contentDescription = strings.boardFreeTransformBtn,
                                    tint = if (selectedImage.hasCrop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = !showFiltersPopover
                                showFiltersPopover = next
                                if (next) {
                                    showAddMenuPopover = false
                                    showSnapMenuPopover = false
                                }
                            },
                            colors = if (showFiltersPopover || hasActiveImageFilters) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_filters_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = strings.boardFiltersMenuDesc
                            )
                        }
                        IconButton(
                            onClick = { focusBoardOnItem(selectedImage) },
                            modifier = Modifier.testTag("board_focus_selection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = strings.boardFocusSelectionDesc
                            )
                        }
                        if (!isSelYouTube && !isSelFbx) {
                            IconButton(
                                onClick = { floatSelectedBoardImage(selectedImage) },
                                modifier = Modifier.testTag("board_float_selected_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = strings.floatingImagesSendAction
                                )
                            }
                        }
                        IconButton(onClick = { onToggleLock(selectedImage.id) }) {
                            Icon(
                                imageVector = if (selectedImage.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (selectedImage.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                                tint = if (selectedImage.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                onDuplicateItems(setOf(selectedImage.id)) { newIds ->
                                    newIds.firstOrNull()?.let { selection = BoardSelection.Image(it) }
                                }
                            },
                            modifier = Modifier.testTag("board_image_duplicate_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateLabel)
                        }
                        IconButton(
                            onClick = {
                                val id = selectedImage.id
                                pendingDeleteAction = {
                                    selection = null
                                    showFiltersPopover = false
                                    playingYouTubeItemId = null
                                    onDeleteItem(id)
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn)
                        }
                    }
                }
            }
        } else if (selectedNote != null) {
            Surface(
                modifier = dockModifier,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = if (isCompactLandscape) 2.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (!selectedNote.isLocked) noteEditorTarget = selectedNote
                        },
                        enabled = !selectedNote.isLocked
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = strings.boardEditNoteTitle)
                    }
                    IconButton(onClick = { onToggleNoteLock(selectedNote.id) }) {
                        Icon(
                            imageVector = if (selectedNote.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (selectedNote.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                            tint = if (selectedNote.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            val id = selectedNote.id
                            pendingDeleteAction = {
                                selection = null
                                onDeleteNote(id)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn)
                    }
                }
            }
        } else if (selectedGroup != null) {
            Surface(
                modifier = dockModifier,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = if (isCompactLandscape) 2.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedGroup.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 140.dp)
                            .padding(end = 4.dp)
                    )
                    IconButton(onClick = { editingGroupTarget = selectedGroup }) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.boardEditGroupTitle)
                    }
                    IconButton(onClick = { onToggleGroupLock(selectedGroup.id) }) {
                        Icon(
                            imageVector = if (selectedGroup.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (selectedGroup.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                            tint = if (selectedGroup.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            val id = selectedGroup.id
                            selection = null
                            onUngroup(id)
                        }
                    ) {
                        Icon(Icons.Rounded.LayersClear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.boardUngroupBtn, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
    }
}

internal fun computeSnap(
    selfId: String,
    rawX: Float,
    rawY: Float,
    w: Float,
    h: Float,
    others: List<SnapBounds>,
    threshold: Float = 10f,
    gap: Float = 8f,
    snapEdges: Boolean = true,
    snapCenters: Boolean = false
): SnapOutcome {
    var bestX = rawX
    var bestDx = threshold + 1f
    var guideX: Float? = null

    var bestY = rawY
    var bestDy = threshold + 1f
    var guideY: Float? = null

    val selfCenterX = rawX + w / 2f
    val selfRight = rawX + w
    val selfCenterY = rawY + h / 2f
    val selfBottom = rawY + h

    for (other in others) {
        if (other.id == selfId) continue
        val oCenterX = other.x + other.w / 2f
        val oRight = other.x + other.w

        val xCandidates = buildList {
            if (snapEdges) {
                add((other.x - rawX) to other.x)
                add((oRight - selfRight) to oRight)
                add(((oRight + gap) - rawX) to (oRight + gap))
                add(((other.x - gap - w) - rawX) to (other.x - gap))
            }
            if (snapCenters) {
                add((oCenterX - selfCenterX) to oCenterX)
            }
        }
        for ((delta, guide) in xCandidates) {
            val ad = abs(delta)
            if (ad < bestDx) {
                bestDx = ad
                bestX = rawX + delta
                guideX = guide
            }
        }

        val oCenterY = other.y + other.h / 2f
        val oBottom = other.y + other.h
        val yCandidates = buildList {
            if (snapEdges) {
                add((other.y - rawY) to other.y)
                add((oBottom - selfBottom) to oBottom)
                add(((oBottom + gap) - rawY) to (oBottom + gap))
                add(((other.y - gap - h) - rawY) to (other.y - gap))
            }
            if (snapCenters) {
                add((oCenterY - selfCenterY) to oCenterY)
            }
        }
        for ((delta, guide) in yCandidates) {
            val ad = abs(delta)
            if (ad < bestDy) {
                bestDy = ad
                bestY = rawY + delta
                guideY = guide
            }
        }
    }

    if (snapEdges && guideX == null) {
        val gridX = (rawX / 16f).roundToInt() * 16f
        if (abs(gridX - rawX) <= 4.5f) {
            bestX = gridX
        }
    }
    if (snapEdges && guideY == null) {
        val gridY = (rawY / 16f).roundToInt() * 16f
        if (abs(gridY - rawY) <= 4.5f) {
            bestY = gridY
        }
    }

    return SnapOutcome(x = bestX, y = bestY, guideX = guideX, guideY = guideY)
}

internal fun computeResizeSnap(
    selfId: String,
    rawWidthDp: Float,
    x: Float,
    y: Float,
    aspectRatio: Float,
    rotationDeg: Float,
    isNote: Boolean,
    minWidthDp: Float,
    maxWidthDp: Float,
    others: List<SnapBounds>,
    thresholdDp: Float = 8f,
    gapDp: Float = 8f,
    snapCenters: Boolean = false
): ResizeSnapOutcome {
    val clampedRaw = rawWidthDp.coerceIn(minWidthDp, maxWidthDp)
    val safeRatio = aspectRatio.coerceIn(0.20f, 5.0f)
    var bestW = clampedRaw
    var bestDiff = thresholdDp + 1f
    var guideX: Float? = null
    var guideY: Float? = null

    fun considerCandidate(candW: Float, gX: Float?, gY: Float?) {
        if (!candW.isFinite()) return
        val clampedCand = candW.coerceIn(minWidthDp, maxWidthDp)
        val diff = abs(clampedCand - clampedRaw)
        if (diff <= thresholdDp && diff < bestDiff) {
            bestDiff = diff
            bestW = clampedCand
            guideX = gX
            guideY = gY
        }
    }

    val rawH = clampedRaw / safeRatio
    val (_, _) = if (isNote) clampedRaw to 0f else rotatedBoundsExtents(clampedRaw, rawH, rotationDeg)
    val (unitRotW, unitRotH) = if (isNote) 1f to 0f else rotatedBoundsExtents(1f, 1f / safeRatio, rotationDeg)

    for (other in others) {
        if (other.id == selfId) continue
        val oRight = other.x + other.w
        val oBottom = other.y + other.h
        val oCenterX = other.x + other.w * 0.5f
        val oCenterY = other.y + other.h * 0.5f

        if (isNote) {
            // 1. Match note width to other image/note/group width
            val edgeX = x + other.w
            considerCandidate(other.w, edgeX, null)
            // 2. Align note right edge to other's left, right, or gap-left
            considerCandidate(other.x - x, other.x, null)
            considerCandidate(oRight - x, oRight, null)
            considerCandidate((other.x - gapDp) - x, other.x - gapDp, null)
            // 3. Align note center to other's horizontal center when enabled
            if (snapCenters) {
                considerCandidate((oCenterX - x) * 2f, oCenterX, null)
            }
        } else {
            // 1. Match visual width (or rotated extent) to other element's width
            val candFromW = if (unitRotW > 0.05f) other.w / unitRotW else other.w
            val (mwRotW, _) = rotatedBoundsExtents(candFromW, candFromW / safeRatio, rotationDeg)
            val mwRight = x + candFromW * 0.5f + mwRotW * 0.5f
            considerCandidate(candFromW, mwRight, null)

            // 2. Match visual height to other element's height
            val candFromH = if (unitRotH > 0.05f) other.h / unitRotH else other.h * safeRatio
            val (_, mhRotH) = rotatedBoundsExtents(candFromH, candFromH / safeRatio, rotationDeg)
            val mhBottom = y + (candFromH / safeRatio) * 0.5f + mhRotH * 0.5f
            considerCandidate(candFromH, null, mhBottom)

            // 3. Align right bounding edge with other's left/right/gap
            val kX = (0.5f + unitRotW * 0.5f).coerceAtLeast(0.1f)
            considerCandidate((other.x - x) / kX, other.x, null)
            considerCandidate((oRight - x) / kX, oRight, null)
            considerCandidate(((other.x - gapDp) - x) / kX, other.x - gapDp, null)

            // 4. Align bottom bounding edge with other's top/bottom/gap
            val kY = ((0.5f / safeRatio) + unitRotH * 0.5f).coerceAtLeast(0.1f)
            considerCandidate((other.y - y) / kY, null, other.y)
            considerCandidate((oBottom - y) / kY, null, oBottom)
            considerCandidate(((other.y - gapDp) - y) / kY, null, other.y - gapDp)

            // 5. Align item center with other's center when enabled
            if (snapCenters) {
                considerCandidate((oCenterX - x) * 2f, oCenterX, null)
                considerCandidate((oCenterY - y) * 2f * safeRatio, null, oCenterY)
            }
        }
    }

    if (guideX == null && guideY == null) {
        val gridW = ((clampedRaw / 16f).roundToInt() * 16f).coerceIn(minWidthDp, maxWidthDp)
        if (abs(gridW - clampedRaw) <= 4.0f) {
            bestW = gridW
        }
    }

    return ResizeSnapOutcome(widthDp = bestW, guideX = guideX, guideY = guideY)
}

private suspend fun PointerInputScope.detectBoardCanvasGestures(
    pointerState: BoardPointerState,
    onGestureEnd: () -> Unit = {},
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit
) {
    awaitEachGesture {
        var zoom = 1f
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop
        var sawMultiTouch = false

        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val pressedChanges = event.changes.filter { it.pressed }
            if (pressedChanges.size > 1 ||
                pointerState.pressedCount > 1 ||
                pointerState.hadMultiTouchInGesture
            ) {
                sawMultiTouch = true
            }
            val anyConsumed = event.changes.any { it.isConsumed }
            val waitingForChildDrag = pressedChanges.size == 1 && !sawMultiTouch && pointerState.pendingChildDragCount > 0
            if ((!sawMultiTouch && anyConsumed) || waitingForChildDrag) {
                zoom = 1f
                pan = Offset.Zero
                pastTouchSlop = false
                continue
            }
            val zoomChange = if (pressedChanges.size >= 2) event.calculateZoom() else 1f
            val panChange = if (sawMultiTouch && pressedChanges.size < 2) {
                Offset.Zero
            } else {
                event.calculatePan()
            }
            if (!pastTouchSlop) {
                zoom *= zoomChange
                pan += panChange
                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                val zoomMotion = abs(1 - zoom) * centroidSize
                val panMotion = pan.getDistance()
                if (zoomMotion > touchSlop || panMotion > touchSlop) {
                    pastTouchSlop = true
                }
            }
            if (pastTouchSlop) {
                val centroid = event.calculateCentroid(useCurrent = false)
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    onGesture(centroid, panChange, zoomChange)
                }
                event.changes.forEach {
                    if (it.positionChanged()) {
                        it.consume()
                    }
                }
            }
        } while (event.changes.any { it.pressed })
        if (pastTouchSlop) {
            onGestureEnd()
        }
    }
}

private suspend fun PointerInputScope.detectSinglePointerTap(
    pointerState: BoardPointerState? = null,
    onTap: () -> Unit,
    onDoubleTap: (() -> Unit)? = null
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture)) {
            return@awaitEachGesture
        }
        val startPos = down.position
        val downId = down.id
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val isMultiTouch = event.changes.count { it.pressed } > 1 ||
                (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))
            if (isMultiTouch) {
                cancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                if ((pointerState != null && pointerState.hadMultiTouchInGesture) || change.isConsumed) {
                    cancelled = true
                } else {
                    change.consume()
                }
                break
            }
            if ((change.position - startPos).getDistance() > viewConfiguration.touchSlop) {
                cancelled = true
                break
            }
        }
        if (cancelled) return@awaitEachGesture

        if (onDoubleTap == null) {
            onTap()
            return@awaitEachGesture
        }

        val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
            awaitFirstDown(requireUnconsumed = false)
        }
        if (secondDown == null) {
            if (pointerState == null || !pointerState.hadMultiTouchInGesture) {
                onTap()
            }
            return@awaitEachGesture
        }
        if (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture)) {
            return@awaitEachGesture
        }
        val secondStart = secondDown.position
        val secondId = secondDown.id
        var secondCancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val isMultiTouch = event.changes.count { it.pressed } > 1 ||
                (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))
            if (isMultiTouch) {
                secondCancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == secondId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                if ((pointerState != null && pointerState.hadMultiTouchInGesture) || change.isConsumed) {
                    secondCancelled = true
                } else {
                    change.consume()
                }
                break
            }
            if ((change.position - secondStart).getDistance() > viewConfiguration.touchSlop) {
                secondCancelled = true
                break
            }
        }
        if (!secondCancelled && (pointerState == null || !pointerState.hadMultiTouchInGesture)) {
            onDoubleTap()
        }
    }
}

private suspend fun PointerInputScope.detectSinglePointerDrag(
    pointerState: BoardPointerState? = null,
    requireUnconsumedDown: Boolean = true,
    consumeDownImmediately: Boolean = false,
    localScaleProvider: () -> Float = { 1f },
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onMultiTouchAbort: (() -> Unit)? = null,
    onDrag: (dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = requireUnconsumedDown)
        if (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture)) {
            return@awaitEachGesture
        }
        if (consumeDownImmediately) {
            down.consume()
        }
        val pointerId = down.id
        val downTimeMs = down.uptimeMillis
        val disambiguationMs = if (consumeDownImmediately) 0L else 95L
        var started = false
        var aborted = false
        var totalDelta = Offset.Zero
        val slop = viewConfiguration.touchSlop
        var registeredPending = false
        if (!consumeDownImmediately && pointerState != null) {
            pointerState.pendingChildDragCount++
            registeredPending = true
        }
        val releasePending: () -> Unit = {
            if (registeredPending) {
                registeredPending = false
                if (pointerState != null && pointerState.pendingChildDragCount > 0) {
                    pointerState.pendingChildDragCount--
                }
            }
        }

        val abortDragCallback: () -> Unit = {
            if (!aborted) {
                aborted = true
                releasePending()
                if (started) {
                    started = false
                    if (onMultiTouchAbort != null) {
                        onMultiTouchAbort()
                    } else {
                        onDragCancel()
                    }
                }
            }
        }
        pointerState?.activeDragAborts?.add(abortDragCallback)

        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val isMultiTouch = aborted ||
                    event.changes.count { it.pressed } > 1 ||
                    (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))
                if (isMultiTouch) {
                    abortDragCallback()
                    return@awaitEachGesture
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (requireUnconsumedDown && !started && change.isConsumed) {
                    releasePending()
                    return@awaitEachGesture
                }
                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                    releasePending()
                    if (aborted || (pointerState != null && pointerState.hadMultiTouchInGesture)) {
                        abortDragCallback()
                    } else if (started) {
                        change.consume()
                        started = false
                        onDragEnd()
                    }
                    return@awaitEachGesture
                }
                val delta = change.position - change.previousPosition
                if (!started) {
                    totalDelta += delta
                    val elapsedMs = change.uptimeMillis - downTimeMs
                    val effectiveSlop = slop / localScaleProvider().coerceAtLeast(0.02f)
                    if (totalDelta.getDistance() > effectiveSlop && elapsedMs >= disambiguationMs) {
                        if (aborted || (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))) {
                            abortDragCallback()
                            return@awaitEachGesture
                        }
                        started = true
                        releasePending()
                        change.consume()
                        onDragStart()
                        if (!aborted && delta != Offset.Zero) onDrag(delta)
                    }
                } else if (delta != Offset.Zero) {
                    change.consume()
                    onDrag(delta)
                }
            }
        } catch (e: Exception) {
            releasePending()
            if (started) {
                started = false
                onDragCancel()
            }
            throw e
        } finally {
            releasePending()
            pointerState?.activeDragAborts?.remove(abortDragCallback)
            if (started && (aborted || (pointerState != null && pointerState.hadMultiTouchInGesture))) {
                started = false
                if (onMultiTouchAbort != null) onMultiTouchAbort() else onDragCancel()
            }
        }
    }
}

private suspend fun PointerInputScope.detectBoardElementTapAndDrag(
    pointerState: BoardPointerState? = null,
    canStartDrag: () -> Boolean = { true },
    localScaleProvider: () -> Float = { 1f },
    onTap: () -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onMultiTouchAbort: (() -> Unit)? = null,
    onDrag: (dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        if (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture)) {
            return@awaitEachGesture
        }
        val pointerId = down.id
        val startPos = down.position
        val downTimeMs = down.uptimeMillis
        val canDrag = canStartDrag()
        val disambiguationMs = 95L
        var started = false
        var aborted = false
        var movedBeyondTapSlop = false
        var totalDelta = Offset.Zero
        val slop = viewConfiguration.touchSlop
        var registeredPending = false
        if (canDrag && pointerState != null) {
            pointerState.pendingChildDragCount++
            registeredPending = true
        }
        val releasePending: () -> Unit = {
            if (registeredPending) {
                registeredPending = false
                if (pointerState != null && pointerState.pendingChildDragCount > 0) {
                    pointerState.pendingChildDragCount--
                }
            }
        }
        val abortDragCallback: () -> Unit = {
            if (!aborted) {
                aborted = true
                releasePending()
                if (started) {
                    started = false
                    if (onMultiTouchAbort != null) {
                        onMultiTouchAbort()
                    } else {
                        onDragCancel()
                    }
                }
            }
        }
        pointerState?.activeDragAborts?.add(abortDragCallback)

        var tapCandidate = false
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val isMultiTouch = aborted ||
                    event.changes.count { it.pressed } > 1 ||
                    (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))
                if (isMultiTouch) {
                    abortDragCallback()
                    return@awaitEachGesture
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!started && change.isConsumed) {
                    releasePending()
                    return@awaitEachGesture
                }
                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                    releasePending()
                    if (aborted || (pointerState != null && pointerState.hadMultiTouchInGesture)) {
                        abortDragCallback()
                    } else if (started) {
                        change.consume()
                        started = false
                        onDragEnd()
                    } else if (!movedBeyondTapSlop && !change.isConsumed) {
                        change.consume()
                        tapCandidate = true
                    }
                    break
                }
                val delta = change.position - change.previousPosition
                if (!started) {
                    totalDelta += delta
                    if ((change.position - startPos).getDistance() > slop) {
                        movedBeyondTapSlop = true
                    }
                    if (canDrag) {
                        val elapsedMs = change.uptimeMillis - downTimeMs
                        val effectiveSlop = slop / localScaleProvider().coerceAtLeast(0.02f)
                        if (totalDelta.getDistance() > effectiveSlop && elapsedMs >= disambiguationMs) {
                            if (aborted || (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))) {
                                abortDragCallback()
                                return@awaitEachGesture
                            }
                            started = true
                            releasePending()
                            change.consume()
                            onDragStart()
                            if (!aborted && delta != Offset.Zero) onDrag(delta)
                        }
                    }
                } else if (delta != Offset.Zero) {
                    change.consume()
                    onDrag(delta)
                }
            }
        } catch (e: Exception) {
            releasePending()
            if (started) {
                started = false
                onDragCancel()
            }
            throw e
        } finally {
            releasePending()
            pointerState?.activeDragAborts?.remove(abortDragCallback)
            if (started && (aborted || (pointerState != null && pointerState.hadMultiTouchInGesture))) {
                started = false
                if (onMultiTouchAbort != null) onMultiTouchAbort() else onDragCancel()
            }
        }

        if (!tapCandidate) return@awaitEachGesture
        if (onDoubleTap == null) {
            onTap()
            return@awaitEachGesture
        }
        val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
            awaitFirstDown(requireUnconsumed = false)
        }
        if (secondDown == null) {
            if (pointerState == null || !pointerState.hadMultiTouchInGesture) {
                onTap()
            }
            return@awaitEachGesture
        }
        if (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture)) {
            return@awaitEachGesture
        }
        val secondStart = secondDown.position
        val secondId = secondDown.id
        var secondCancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val isMultiTouch = event.changes.count { it.pressed } > 1 ||
                (pointerState != null && (pointerState.pressedCount > 1 || pointerState.hadMultiTouchInGesture))
            if (isMultiTouch) {
                secondCancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == secondId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                if ((pointerState != null && pointerState.hadMultiTouchInGesture) || change.isConsumed) {
                    secondCancelled = true
                } else {
                    change.consume()
                }
                break
            }
            if ((change.position - secondStart).getDistance() > slop) {
                secondCancelled = true
                break
            }
        }
        if (!secondCancelled && (pointerState == null || !pointerState.hadMultiTouchInGesture)) {
            onDoubleTap()
        }
    }
}

@Composable
private fun BoardZoomMarkerPill(
    mode: BoardZoomIndicatorMode,
    settledZoom: Float,
    liveZoomProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    when (mode) {
        BoardZoomIndicatorMode.OFF -> {
            Icon(
                imageVector = Icons.Rounded.FitScreen,
                contentDescription = strings.charactersResetZoomDesc,
                modifier = modifier.size(18.dp)
            )
        }
        BoardZoomIndicatorMode.ON_GESTURE_END -> {
            val pct = (settledZoom * 100f).roundToInt()
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                modifier = modifier
            )
        }
        BoardZoomIndicatorMode.REALTIME -> {
            val pct by remember {
                derivedStateOf { (liveZoomProvider() * 100f).roundToInt() }
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                modifier = modifier
            )
        }
    }
}

private data class BoardWorldWindow(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
)

internal enum class BoardImageLodTier(val decodeMaxPx: Int, val keySuffix: String) {
    TINY(96, "lod_tiny"),
    MICRO(144, "lod_micro"),
    LOW(320, "lod_low"),
    MID(640, "lod_mid"),
    HIGH(1440, "lod_hi")
}

internal fun computeBoardImageLod(
    zoom: Float,
    compressionLevel: Int = 0,
    compressionPercent: Int = -1
): BoardImageLodTier {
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
            zoom <= 0.14f -> BoardImageLodTier.TINY
            zoom <= 0.30f -> BoardImageLodTier.MICRO
            zoom <= 0.70f -> BoardImageLodTier.LOW
            zoom < 1.55f -> BoardImageLodTier.MID
            else -> BoardImageLodTier.HIGH
        }
    }
    val t = pct / 100f
    val tinyZ = 0.14f + t * 0.31f   // 0%: 0.14, 50%: 0.295, 80%: 0.388, 100%: 0.45
    val microZ = 0.30f + t * 0.62f  // 0%: 0.30, 50%: 0.610, 80%: 0.796, 100%: 0.92
    val lowZ = 0.70f + t * 0.75f    // 0%: 0.70, 50%: 1.075, 80%: 1.300, 100%: 1.45
    val midZ = 1.55f + t * 0.95f    // 0%: 1.55, 50%: 2.025, 80%: 2.310, 100%: 2.50
    return when {
        zoom <= tinyZ -> BoardImageLodTier.TINY
        zoom <= microZ -> BoardImageLodTier.MICRO
        zoom <= lowZ -> BoardImageLodTier.LOW
        zoom < midZ -> BoardImageLodTier.MID
        else -> BoardImageLodTier.HIGH
    }
}

internal fun quantizeBoardDecodeZoom(zoom: Float): Float = when {
    zoom <= 0.25f -> 0.20f
    zoom <= 0.45f -> 0.38f
    zoom <= 0.75f -> 0.62f
    zoom <= 1.15f -> 0.95f
    zoom <= 1.75f -> 1.45f
    else -> 2.20f
}

private val COMPACT_PERCENT_BUCKETS = intArrayOf(
    16, 20, 24, 28, 36, 48, 64, 96, 144, 196, 256, 360, 480, 720, 1024, 1440, 2048
)

internal fun computeBoardItemDecodePx(
    lod: BoardImageLodTier,
    itemMaxDimDp: Float,
    zoom: Float,
    densityPx: Float,
    compressionLevel: Int = 0,
    compressionPercent: Int = -1,
    maxTexturePx: Int = 1440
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
        val suffix = if (cap == 1440) lod.keySuffix else "${lod.keySuffix}_$px"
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
        BoardImageLodTier.TINY -> (72f - 55f * t).roundToInt().coerceIn(16, 72)
        BoardImageLodTier.MICRO -> (128f - 96f * t).roundToInt().coerceIn(28, 128)
        BoardImageLodTier.LOW -> (280f - 216f * t).roundToInt().coerceIn(48, 280)
        BoardImageLodTier.MID -> (580f - 440f * t).roundToInt().coerceIn(96, 580)
        BoardImageLodTier.HIGH -> (1280f - 1000f * t).roundToInt().coerceIn(240, 1280)
    }.coerceAtMost(cap)
    val target = (screenMaxPx * scaleFactor).roundToInt().coerceIn(floorPx.coerceAtMost(tierCap), tierCap)
    val bucket = COMPACT_PERCENT_BUCKETS.firstOrNull { it >= target } ?: COMPACT_PERCENT_BUCKETS.last()
    return bucket to "lod_px_$bucket"
}

@Composable
private fun BoardMenuActionChip(
    icon: ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showLabel: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showLabel) 12.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (showLabel) 6.dp else 0.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (showLabel) null else label,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (showLabel) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val BoardSnapMagnetIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BoardSnapMagnet",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(5f, 4f)
            lineTo(9f, 4f)
            lineTo(9f, 7f)
            lineTo(5f, 7f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(15f, 4f)
            lineTo(19f, 4f)
            lineTo(19f, 7f)
            lineTo(15f, 7f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(5f, 8.2f)
            lineTo(9f, 8.2f)
            lineTo(9f, 13f)
            curveTo(9f, 14.66f, 10.34f, 16f, 12f, 16f)
            curveTo(13.66f, 16f, 15f, 14.66f, 15f, 13f)
            lineTo(15f, 8.2f)
            lineTo(19f, 8.2f)
            lineTo(19f, 13f)
            curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f)
            curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
            close()
        }
    }.build()
}


