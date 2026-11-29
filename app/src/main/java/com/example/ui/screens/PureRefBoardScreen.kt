package com.example.ui.screens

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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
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
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LocalStudioStrings
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.contrastingTextColor
import com.example.model.toComposeColorOrNull
import com.example.ui.components.BoardFullscreenDialog
import com.example.ui.components.BoardGroupDialog
import com.example.ui.components.BoardLibrarySheet
import com.example.ui.components.BoardNoteEditorDialog
import com.example.ui.components.PixelatedImageHelper
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private sealed interface BoardSelection {
    data class Image(val id: String) : BoardSelection
    data class Note(val id: String) : BoardSelection
    data class Group(val id: String) : BoardSelection
}

private data class SnapBounds(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

private data class SnapOutcome(
    val x: Float,
    val y: Float,
    val guideX: Float?,
    val guideY: Float?
)

private sealed interface BoardCanvasElement {
    val zIndex: Int
    data class ImageElement(val item: BoardImageItem) : BoardCanvasElement {
        override val zIndex: Int get() = item.zIndex
    }
    data class NoteElement(val note: BoardNoteItem) : BoardCanvasElement {
        override val zIndex: Int get() = note.zIndex
    }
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
    onSelectBoard: (String) -> Unit,
    onCreateBoard: (String) -> Unit,
    onRenameBoard: (String, String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onImportUris: (List<Uri>, Boolean) -> Unit,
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
    onToggleGrayscale: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleLockAll: (Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onAddNote: (String, String, Float, String, Boolean, Boolean, String) -> Unit,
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
    onToggleBlur: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    val items = activeBoard.items
    val notes = activeBoard.notes
    val groups = activeBoard.groups
    val allImagesLocked = remember(items) { items.isNotEmpty() && items.all { it.isLocked } }

    var lockNewImports by remember(activeBoard.id) { mutableStateOf(false) }
    val effectiveLockAll = allImagesLocked || (items.isEmpty() && lockNewImports)

    var pendingPixelExport by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var pendingBlurExport by remember { mutableStateOf<Pair<String, Float>?>(null) }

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
                        sourceFilePath = pending.first,
                        radius = pending.second,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    fun exportBoardPixelPng(filePath: String, pixelDim: Int) {
        if (pixelDim !in 2..24) return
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
            pixelPngCreateDocLauncher.launch("wiggle_pixel_${pixelDim}x${pixelDim}_${System.currentTimeMillis()}.png")
        }
    }

    fun exportBoardBlurPng(filePath: String, blurRadius: Float) {
        if (blurRadius <= 0.5f) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                PixelatedImageHelper.exportBlurredPngToGalleryOrUri(
                    context = context,
                    sourceFilePath = filePath,
                    radius = blurRadius,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingBlurExport = filePath to blurRadius
            blurPngCreateDocLauncher.launch("wiggle_blur_${blurRadius.roundToInt()}_${System.currentTimeMillis()}.png")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportUris(uris, effectiveLockAll)
            }
        }
    )

    var selection by remember(activeBoard.id) { mutableStateOf<BoardSelection?>(null) }
    var multiSelectMode by remember(activeBoard.id) { mutableStateOf(false) }
    var multiSelectedIds by remember(activeBoard.id) { mutableStateOf<Set<String>>(emptySet()) }

    var boardPanX by remember(activeBoard.id) { mutableFloatStateOf(0f) }
    var boardPanY by remember(activeBoard.id) { mutableFloatStateOf(0f) }
    var boardZoom by remember(activeBoard.id) { mutableFloatStateOf(1f) }
    var globalGrayscale by remember { mutableStateOf(false) }
    var snapEnabled by remember { mutableStateOf(false) }
    var snapGuideX by remember { mutableStateOf<Float?>(null) }
    var snapGuideY by remember { mutableStateOf<Float?>(null) }
    var fullscreenItemId by remember { mutableStateOf<String?>(null) }
    var showBoardLibrary by remember { mutableStateOf(false) }
    var noteEditorTarget by remember { mutableStateOf<BoardNoteItem?>(null) }
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var editingGroupTarget by remember { mutableStateOf<BoardGroupFrame?>(null) }
    var boardViewportSize by remember { mutableStateOf(IntSize.Zero) }
    var pendingFitGrid by remember { mutableStateOf(false) }

    val density = LocalDensity.current

    fun fitBoardToContent() {
        if (boardViewportSize.width <= 0 || boardViewportSize.height <= 0) return
        if (items.isEmpty() && notes.isEmpty()) {
            boardZoom = 1f
            boardPanX = 0f
            boardPanY = 0f
            return
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        items.forEach { item ->
            val swapped = (item.rotationDeg.roundToInt() / 90) % 2 != 0
            val ratio = if (swapped) (1f / item.aspectRatio).coerceIn(0.35f, 3f) else item.aspectRatio
            val h = item.widthDp / ratio
            minX = min(minX, item.x)
            minY = min(minY, item.y)
            maxX = max(maxX, item.x + item.widthDp)
            maxY = max(maxY, item.y + h)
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
        val topInsetDp = if (isFullscreen) 64f else 132f
        val availW = (vw - 36f).coerceAtLeast(120f)
        val availH = (vh - topInsetDp - 24f).coerceAtLeast(120f)
        val targetZoom = min(availW / contentW, availH / contentH).coerceIn(0.04f, 1.35f)
        boardZoom = targetZoom
        boardPanX = with(density) { ((vw - contentW * targetZoom) / 2f - minX * targetZoom).dp.toPx() }
        boardPanY = with(density) { (topInsetDp + ((availH - contentH * targetZoom) / 2f).coerceAtLeast(0f) - minY * targetZoom).dp.toPx() }
    }

    LaunchedEffect(items, notes, pendingFitGrid) {
        if (pendingFitGrid && (items.isNotEmpty() || notes.isNotEmpty())) {
            fitBoardToContent()
            pendingFitGrid = false
        }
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
        onDismiss = { fullscreenItemId = null },
        onToggleMirror = { fullscreenItem?.let { onToggleMirror(it.id) } },
        onRotate = { fullscreenItem?.let { onRotateItem(it.id) } },
        onToggleGrayscale = { fullscreenItem?.let { onToggleGrayscale(it.id) } },
        onCyclePixelDim = { fullscreenItem?.let { onCyclePixelDim(it.id) } },
        onToggleBlur = { fullscreenItem?.let { onToggleBlur(it.id) } },
        onExportPixelPng = {
            fullscreenItem?.let { item ->
                if (item.pixelDim in 2..24) exportBoardPixelPng(item.filePath, item.pixelDim)
            }
        },
        onExportBlurPng = {
            fullscreenItem?.let { item ->
                if (item.blurRadius > 0.5f) exportBoardBlurPng(item.filePath, item.blurRadius)
            }
        }
    )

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
            onDeleteBoard = onDeleteBoard,
            onDismiss = { showBoardLibrary = false }
        )
    }

    if (showCreateNoteDialog) {
        BoardNoteEditorDialog(
            initialNote = null,
            onDismiss = { showCreateNoteDialog = false },
            onSave = { text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex ->
                onAddNote(text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex)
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

    val allSnapBounds = remember(items, notes) {
        val imgBounds = items.map { item ->
            val swapped = (item.rotationDeg.roundToInt() / 90) % 2 != 0
            val ratio = if (swapped) (1f / item.aspectRatio).coerceIn(0.35f, 3f) else item.aspectRatio
            SnapBounds(item.id, item.x, item.y, item.widthDp, item.widthDp / ratio)
        }
        val noteBounds = notes.map { note ->
            SnapBounds(note.id, note.x, note.y, note.widthDp, 100f)
        }
        imgBounds + noteBounds
    }
    val currentSnapBounds by rememberUpdatedState(allSnapBounds)
    val currentSnapEnabled by rememberUpdatedState(snapEnabled)
    val latestMultiSelectMode by rememberUpdatedState(multiSelectMode)
    val latestMultiSelectedIds by rememberUpdatedState(multiSelectedIds)

    val combinedElements = remember(items, notes) {
        (items.map { BoardCanvasElement.ImageElement(it) } +
            notes.map { BoardCanvasElement.NoteElement(it) })
            .sortedBy { it.zIndex }
    }

    val boardBg = MaterialTheme.colorScheme.background
    val dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.065f)
    val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(boardBg)
            .onSizeChanged { boardViewportSize = it }
            .drawBehind {
                var step = 28.dp.toPx() * boardZoom
                val minStepPx = 18.dp.toPx()
                if (step > 0.5f) {
                    while (step < minStepPx) step *= 2f
                } else {
                    step = minStepPx
                }
                val offsetX = ((boardPanX % step) + step) % step
                val offsetY = ((boardPanY % step) + step) % step
                val pts = ArrayList<Offset>(256)
                var x = offsetX
                while (x < size.width) {
                    var y = offsetY
                    while (y < size.height) {
                        pts.add(Offset(x, y))
                        y += step
                    }
                    x += step
                }
                if (pts.isNotEmpty()) {
                    drawPoints(
                        points = pts,
                        pointMode = PointMode.Points,
                        color = dotColor,
                        strokeWidth = (2.4.dp.toPx() * boardZoom).coerceIn(1.5.dp.toPx(), 4.5.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                }
            }
            .pointerInput(activeBoard.id) {
                detectTapGestures(onTap = { selection = null })
            }
            .pointerInput(activeBoard.id) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val nextZoom = (boardZoom * zoom).coerceIn(0.04f, 4.0f)
                    val factor = if (boardZoom > 0f) nextZoom / boardZoom else 1f
                    boardPanX = centroid.x - (centroid.x - boardPanX) * factor + pan.x
                    boardPanY = centroid.y - (centroid.y - boardPanY) * factor + pan.y
                    boardZoom = nextZoom
                }
            }
    ) {
        // 1. Group Frame Boxes rendered behind images & notes
        groups.sortedBy { it.zIndex }.forEach { group ->
            key("grp_${group.id}") {
                val isSelected = selection == BoardSelection.Group(group.id)
                val frameColor = group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                val displayWidthDp = group.widthDp * boardZoom
                val displayHeightDp = group.heightDp * boardZoom
                val xPx = with(density) { (group.x * boardZoom).dp.toPx() } + boardPanX
                val yPx = with(density) { (group.y * boardZoom).dp.toPx() } + boardPanY

                val latestGroup by rememberUpdatedState(group)
                val latestZoom by rememberUpdatedState(boardZoom)

            val dragGroupModifier = if (!group.isLocked) {
                Modifier.pointerInput(group.id) {
                    detectSinglePointerDrag(
                        onDragStart = {
                            onRecordDragSnapshot()
                            selection = BoardSelection.Group(latestGroup.id)
                        },
                        onDragEnd = { onPersistBoard() },
                        onDragCancel = { onPersistBoard() }
                    ) { dragAmount ->
                        val zoomNow = latestZoom
                        val dxDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                        val dyDp = with(density) { (dragAmount.y / zoomNow).toDp().value }
                        onMoveGroupBy(latestGroup.id, dxDp, dyDp)
                    }
                }
            } else {
                Modifier
            }

            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = xPx
                        translationY = yPx
                    }
                    .size(width = displayWidthDp.dp, height = displayHeightDp.dp)
                    .pointerInput(group.id) {
                        detectSinglePointerTap(
                            onTap = {
                                if (!latestMultiSelectMode) {
                                    selection = BoardSelection.Group(group.id)
                                }
                            },
                            onDoubleTap = {
                                editingGroupTarget = group
                            }
                        )
                    }
                    .then(dragGroupModifier),
                shape = RoundedCornerShape((14f * boardZoom).coerceIn(3f, 16f).dp),
                color = frameColor.copy(alpha = 0.28f),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.25.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        frameColor.copy(alpha = 0.85f)
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize())
            }
            }
        }

        // 2. Freeform Board Elements (Images + Notes)
        combinedElements.forEach { element ->
            when (element) {
                is BoardCanvasElement.ImageElement -> {
                    val item = element.item
                    key("img_${item.id}") {
                    val isSingleSelected = !multiSelectMode && selection == BoardSelection.Image(item.id)
                    val isMultiSelected = multiSelectMode && item.id in multiSelectedIds
                    val isHighlighted = isSingleSelected || isMultiSelected

                    val isSwapped = (item.rotationDeg.roundToInt() / 90) % 2 != 0
                    val effectiveRatio = if (isSwapped) {
                        (1f / item.aspectRatio).coerceIn(0.35f, 3f)
                    } else {
                        item.aspectRatio
                    }
                    val displayWidthDp = item.widthDp * boardZoom
                    val displayHeightDp = displayWidthDp / effectiveRatio
                    val innerWidthDp = if (isSwapped) displayHeightDp else displayWidthDp
                    val innerHeightDp = if (isSwapped) displayWidthDp else displayHeightDp
                    val xPx = with(density) { (item.x * boardZoom).dp.toPx() } + boardPanX
                    val yPx = with(density) { (item.y * boardZoom).dp.toPx() } + boardPanY

                    val latestItem by rememberUpdatedState(item)
                    val latestZoom by rememberUpdatedState(boardZoom)

                    val dragImageModifier = if (!item.isLocked) {
                        Modifier.pointerInput(item.id) {
                            var rawX = 0f
                            var rawY = 0f
                            detectSinglePointerDrag(
                                onDragStart = {
                                    onRecordDragSnapshot()
                                    rawX = latestItem.x
                                    rawY = latestItem.y
                                    if (latestMultiSelectMode) {
                                        if (latestItem.id !in latestMultiSelectedIds) {
                                            multiSelectedIds = latestMultiSelectedIds + latestItem.id
                                        }
                                    } else {
                                        selection = BoardSelection.Image(latestItem.id)
                                        onBringItemToFront(latestItem.id)
                                    }
                                },
                                onDragEnd = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                },
                                onDragCancel = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                }
                            ) { dragAmount ->
                                val zoomNow = latestZoom
                                val dxDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                                val dyDp = with(density) { (dragAmount.y / zoomNow).toDp().value }

                                if (latestMultiSelectMode && latestMultiSelectedIds.size > 1) {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onMoveSelectionBy(latestMultiSelectedIds, dxDp, dyDp)
                                } else {
                                    rawX += dxDp
                                    rawY += dyDp
                                    val cur = latestItem
                                    val curSwapped = (cur.rotationDeg.roundToInt() / 90) % 2 != 0
                                    val curRatio = if (curSwapped) (1f / cur.aspectRatio).coerceIn(0.35f, 3f) else cur.aspectRatio
                                    val curH = cur.widthDp / curRatio

                                    if (currentSnapEnabled) {
                                        val snapped = computeSnap(
                                            selfId = cur.id,
                                            rawX = rawX,
                                            rawY = rawY,
                                            w = cur.widthDp,
                                            h = curH,
                                            others = currentSnapBounds
                                        )
                                        snapGuideX = snapped.guideX
                                        snapGuideY = snapped.guideY
                                        onSetItemPosition(cur.id, snapped.x, snapped.y)
                                    } else {
                                        snapGuideX = null
                                        snapGuideY = null
                                        onSetItemPosition(cur.id, rawX, rawY)
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = xPx
                                translationY = yPx
                            }
                            .size(width = displayWidthDp.dp, height = displayHeightDp.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .pointerInput(item.id) {
                                detectSinglePointerTap(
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
                                    }
                                )
                            }
                            .then(dragImageModifier),
                        contentAlignment = Alignment.Center
                    ) {
                        val isPixel = item.pixelDim in 2..24
                        val isBlurred = showCardBlur && item.blurRadius > 0.5f

                        val initialPixel = remember(item.filePath, item.pixelDim) {
                            if (isPixel) {
                                PixelatedImageHelper.getCachedPixelatedFromFile(item.filePath, item.pixelDim)
                                    ?.bitmap?.asImageBitmap()
                            } else {
                                null
                            }
                        }
                        val pixelBmp by produceState<ImageBitmap?>(
                            initialValue = initialPixel,
                            item.filePath,
                            item.pixelDim
                        ) {
                            value = if (item.pixelDim in 2..24) {
                                PixelatedImageHelper.loadPixelatedFromFile(item.filePath, item.pixelDim)
                                    ?.bitmap
                                    ?.asImageBitmap()
                            } else {
                                null
                            }
                        }

                        val initialBlur = remember(item.filePath, item.blurRadius, isBlurred) {
                            if (!isPixel && isBlurred) {
                                PixelatedImageHelper.getCachedBlurredFromFile(item.filePath, item.blurRadius)
                                    ?.asImageBitmap()
                            } else {
                                null
                            }
                        }
                        val blurBmp by produceState<ImageBitmap?>(
                            initialValue = initialBlur,
                            item.filePath,
                            item.blurRadius,
                            isPixel,
                            isBlurred
                        ) {
                            value = if (!isPixel && isBlurred) {
                                PixelatedImageHelper.loadBlurredFromFile(item.filePath, item.blurRadius)
                                    ?.asImageBitmap()
                            } else {
                                null
                            }
                        }

                        if (isPixel) {
                            if (pixelBmp != null) {
                                Image(
                                    bitmap = pixelBmp!!,
                                    contentDescription = strings.boardImagesBtn,
                                    contentScale = ContentScale.FillBounds,
                                    filterQuality = FilterQuality.None,
                                    colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                    modifier = Modifier
                                        .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                        .graphicsLayer {
                                            scaleX = if (item.isMirrored) -1f else 1f
                                            rotationZ = item.rotationDeg
                                        }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                        .graphicsLayer {
                                            scaleX = if (item.isMirrored) -1f else 1f
                                            rotationZ = item.rotationDeg
                                        }
                                        .background(Color(0xFF0E0F12))
                                )
                            }
                        } else if (isBlurred) {
                            if (blurBmp != null) {
                                Image(
                                    bitmap = blurBmp!!,
                                    contentDescription = strings.boardImagesBtn,
                                    contentScale = ContentScale.FillBounds,
                                    colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                    modifier = Modifier
                                        .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                        .graphicsLayer {
                                            scaleX = if (item.isMirrored) -1f else 1f
                                            rotationZ = item.rotationDeg
                                        }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                        .graphicsLayer {
                                            scaleX = if (item.isMirrored) -1f else 1f
                                            rotationZ = item.rotationDeg
                                        }
                                        .background(Color(0xFF0E0F12))
                                )
                            }
                        } else {
                            val imageReq = remember(item.filePath) {
                                ImageRequest.Builder(context)
                                    .data(File(item.filePath))
                                    .size(512)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = imageReq,
                                contentDescription = strings.boardImagesBtn,
                                contentScale = ContentScale.FillBounds,
                                colorFilter = if (item.isGrayscale || globalGrayscale) grayscaleFilter else null,
                                modifier = Modifier
                                    .requiredSize(width = innerWidthDp.dp, height = innerHeightDp.dp)
                                    .graphicsLayer {
                                        scaleX = if (item.isMirrored) -1f else 1f
                                        rotationZ = item.rotationDeg
                                    }
                            )
                        }

                        if (isHighlighted) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .border(
                                        width = if (isMultiSelected) 2.dp else 1.75.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            )
                        }

                        if (isMultiSelected) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = strings.selectedBadge,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (item.isLocked && isSingleSelected) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = strings.lockedBadge,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(12.dp)
                                )
                            }
                        }

                        if (isSingleSelected && !item.isLocked) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(30.dp)
                                    .pointerInput(item.id) {
                                        detectSinglePointerDrag(
                                            requireUnconsumedDown = false,
                                            consumeDownImmediately = true,
                                            onDragStart = { onRecordDragSnapshot() },
                                            onDragEnd = { onPersistBoard() },
                                            onDragCancel = { onPersistBoard() }
                                        ) { dragAmount ->
                                            val zoomNow = latestZoom
                                            val dominantPx = (dragAmount.x + dragAmount.y * 0.45f)
                                            val deltaDp = with(density) { (dominantPx / zoomNow).toDp().value }
                                            onResizeItemBy(latestItem.id, deltaDp)
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = strings.cardsFullscreenDesc,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                is BoardCanvasElement.NoteElement -> {
                    val note = element.note
                    key("note_${note.id}") {
                    val isSingleSelected = !multiSelectMode && selection == BoardSelection.Note(note.id)
                    val isMultiSelected = multiSelectMode && note.id in multiSelectedIds
                    val isHighlighted = isSingleSelected || isMultiSelected

                    val displayWidthDp = note.widthDp * boardZoom
                    val xPx = with(density) { (note.x * boardZoom).dp.toPx() } + boardPanX
                    val yPx = with(density) { (note.y * boardZoom).dp.toPx() } + boardPanY
                    val noteBg = note.colorHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceContainer
                    val noteFg = note.textColorHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.onSurface

                    val latestNote by rememberUpdatedState(note)
                    val latestZoom by rememberUpdatedState(boardZoom)

                    val dragNoteModifier = if (!note.isLocked) {
                        Modifier.pointerInput(note.id) {
                            var rawX = 0f
                            var rawY = 0f
                            detectSinglePointerDrag(
                                onDragStart = {
                                    onRecordDragSnapshot()
                                    rawX = latestNote.x
                                    rawY = latestNote.y
                                    if (latestMultiSelectMode) {
                                        if (latestNote.id !in latestMultiSelectedIds) {
                                            multiSelectedIds = latestMultiSelectedIds + latestNote.id
                                        }
                                    } else {
                                        selection = BoardSelection.Note(latestNote.id)
                                        onBringNoteToFront(latestNote.id)
                                    }
                                },
                                onDragEnd = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                },
                                onDragCancel = {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onPersistBoard()
                                }
                            ) { dragAmount ->
                                val zoomNow = latestZoom
                                val dxDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                                val dyDp = with(density) { (dragAmount.y / zoomNow).toDp().value }

                                if (latestMultiSelectMode && latestMultiSelectedIds.size > 1) {
                                    snapGuideX = null
                                    snapGuideY = null
                                    onMoveSelectionBy(latestMultiSelectedIds, dxDp, dyDp)
                                } else {
                                    rawX += dxDp
                                    rawY += dyDp

                                    if (currentSnapEnabled) {
                                        val snapped = computeSnap(
                                            selfId = latestNote.id,
                                            rawX = rawX,
                                            rawY = rawY,
                                            w = latestNote.widthDp,
                                            h = 100f,
                                            others = currentSnapBounds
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
                        }
                    } else {
                        Modifier
                    }

                    val noteCornerDp = (10f * boardZoom).coerceIn(1.5f, 14f).dp
                    val notePadDp = (12f * boardZoom).coerceIn(1f, 18f).dp
                    val handlePadDp = (22f * boardZoom).coerceIn(4f, 26f).dp
                    val noteFontSp = (note.fontSizeSp * boardZoom).coerceIn(1.2f, 44f).sp
                    val noteLineHeightSp = (note.fontSizeSp * 1.32f * boardZoom).coerceIn(1.6f, 56f).sp

                    Surface(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = xPx
                                translationY = yPx
                            }
                            .width(displayWidthDp.dp)
                            .pointerInput(note.id) {
                                detectSinglePointerTap(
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
                                        if (!latestMultiSelectMode) {
                                            selection = BoardSelection.Note(note.id)
                                            noteEditorTarget = note
                                        }
                                    }
                                )
                            }
                            .then(dragNoteModifier),
                        shape = RoundedCornerShape(noteCornerDp),
                        color = noteBg,
                        border = BorderStroke(
                            width = if (isHighlighted) 1.85.dp else 1.dp,
                            color = if (isHighlighted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        shadowElevation = (4f * boardZoom).coerceIn(1f, 6f).dp
                    ) {
                        Box(modifier = Modifier.padding(notePadDp)) {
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

                            if (isSingleSelected && !note.isLocked) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(24.dp)
                                        .pointerInput(note.id) {
                                            detectSinglePointerDrag(
                                                requireUnconsumedDown = false,
                                                consumeDownImmediately = true,
                                                onDragStart = { onRecordDragSnapshot() },
                                                onDragEnd = { onPersistBoard() },
                                                onDragCancel = { onPersistBoard() }
                                            ) { dragAmount ->
                                                val zoomNow = latestZoom
                                                val deltaDp = with(density) { (dragAmount.x / zoomNow).toDp().value }
                                                onResizeNoteBy(latestNote.id, deltaDp)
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
            }
        }

        // 2b. Group Header Titles rendered ABOVE images & notes so they are never hidden underneath
        groups.sortedBy { it.zIndex }.forEach { group ->
            key("grphdr_${group.id}") {
            val frameColor = group.colorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
            val xPx = with(density) { (group.x * boardZoom).dp.toPx() } + boardPanX
            val yPx = with(density) { (group.y * boardZoom).dp.toPx() } + boardPanY
            val maxBadgeW = (group.widthDp * boardZoom).coerceAtLeast(64f)
            Surface(
                shape = RoundedCornerShape(
                    topStart = (10f * boardZoom).coerceIn(3f, 12f).dp,
                    bottomEnd = (10f * boardZoom).coerceIn(3f, 12f).dp
                ),
                color = frameColor.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = xPx
                        translationY = yPx
                    }
                    .widthIn(max = maxBadgeW.dp)
                    .pointerInput(group.id) {
                        detectSinglePointerTap(
                            onTap = {
                                if (!latestMultiSelectMode) {
                                    selection = BoardSelection.Group(group.id)
                                }
                            },
                            onDoubleTap = {
                                editingGroupTarget = group
                            }
                        )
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
                    .padding(24.dp)
                    .widthIn(max = 390.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Dashboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = activeBoard.name,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.boardEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Text(strings.boardImagesBtn)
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
                            Text(strings.boardNoteBtn)
                        }
                    }
                }
            }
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
                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.boardUndoDesc)
                    }
                    IconButton(onClick = onRedo, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.boardRedoDesc)
                    }
                    IconButton(
                        onClick = {
                            val next = !effectiveLockAll
                            lockNewImports = next
                            if (items.isNotEmpty()) onToggleLockAll(next)
                        }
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
                    // Row 1: Boards Icon, Undo, Redo, Add Note, Add Images, Fullscreen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showBoardLibrary = true },
                            modifier = Modifier.testTag("open_board_library_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "${strings.boardLibraryTitle} (${activeBoard.name})",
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
                            onClick = { showCreateNoteDialog = true },
                            modifier = Modifier.testTag("board_add_note_button")
                        ) {
                            Icon(Icons.Rounded.NoteAdd, contentDescription = strings.boardNewNoteTitle)
                        }

                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("board_import_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.boardImagesBtn)
                        }

                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("board_fullscreen_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                        }
                    }

                    // Row 2: Zoom Reset/Center, Multi-select, Lock All, Snap, Grayscale, Arrange Grid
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
                            Text(
                                text = "${(boardZoom * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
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
                                if (items.isNotEmpty()) {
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
                            onClick = { snapEnabled = !snapEnabled },
                            colors = if (snapEnabled) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButtonDefaults.iconButtonColors()
                            },
                            modifier = Modifier.testTag("board_snap_button")
                        ) {
                            Icon(Icons.Rounded.GridOn, contentDescription = strings.boardSnapDesc)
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

        // 6. Bottom Dock: Multi-select OR Selected Image / Note / Group Inspector
        val dockModifier = Modifier
            .align(Alignment.BottomCenter)
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 14.dp, vertical = 14.dp)

        if (multiSelectMode) {
            Surface(
                modifier = dockModifier,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
            Surface(
                modifier = dockModifier.widthIn(max = 580.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    IconButton(onClick = { onToggleGrayscale(selectedImage.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = strings.cardsGrayscaleDesc,
                            tint = if (selectedImage.isGrayscale) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val isPix = selectedImage.pixelDim in 2..24
                    Surface(
                        onClick = { onCyclePixelDim(selectedImage.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPix) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.testTag("board_image_pixel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridOn,
                                contentDescription = strings.cardsPixelationDesc,
                                tint = if (isPix) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                            if (isPix) {
                                Text(
                                    text = "${selectedImage.pixelDim}×${selectedImage.pixelDim}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (isPix) {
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
                    if (showCardBlur) {
                        val isBlurred = selectedImage.blurRadius > 0.5f
                        IconButton(
                            onClick = { onToggleBlur(selectedImage.id) },
                            modifier = Modifier.testTag("board_image_blur_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BlurOn,
                                contentDescription = strings.blurChipLabel,
                                tint = if (isBlurred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isBlurred) {
                            IconButton(
                                onClick = { exportBoardBlurPng(selectedImage.filePath, selectedImage.blurRadius) },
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
                    IconButton(onClick = { onToggleLock(selectedImage.id) }) {
                        Icon(
                            imageVector = if (selectedImage.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (selectedImage.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                            tint = if (selectedImage.isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { fullscreenItemId = selectedImage.id }) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                    }
                    IconButton(
                        onClick = {
                            val id = selectedImage.id
                            selection = null
                            onDeleteItem(id)
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn)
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
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { noteEditorTarget = selectedNote }) {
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
                            selection = null
                            onDeleteNote(id)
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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

private fun computeSnap(
    selfId: String,
    rawX: Float,
    rawY: Float,
    w: Float,
    h: Float,
    others: List<SnapBounds>,
    threshold: Float = 10f,
    gap: Float = 8f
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

        val xCandidates = listOf(
            (other.x - rawX) to other.x,
            (oRight - selfRight) to oRight,
            (oCenterX - selfCenterX) to oCenterX,
            ((oRight + gap) - rawX) to (oRight + gap),
            ((other.x - gap - w) - rawX) to (other.x - gap)
        )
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
        val yCandidates = listOf(
            (other.y - rawY) to other.y,
            (oBottom - selfBottom) to oBottom,
            (oCenterY - selfCenterY) to oCenterY,
            ((oBottom + gap) - rawY) to (oBottom + gap),
            ((other.y - gap - h) - rawY) to (other.y - gap)
        )
        for ((delta, guide) in yCandidates) {
            val ad = abs(delta)
            if (ad < bestDy) {
                bestDy = ad
                bestY = rawY + delta
                guideY = guide
            }
        }
    }

    if (guideX == null) {
        val gridX = (rawX / 16f).roundToInt() * 16f
        if (abs(gridX - rawX) <= 4.5f) {
            bestX = gridX
        }
    }
    if (guideY == null) {
        val gridY = (rawY / 16f).roundToInt() * 16f
        if (abs(gridY - rawY) <= 4.5f) {
            bestY = gridY
        }
    }

    return SnapOutcome(x = bestX, y = bestY, guideX = guideX, guideY = guideY)
}

private suspend fun PointerInputScope.detectSinglePointerTap(
    onTap: () -> Unit,
    onDoubleTap: (() -> Unit)? = null
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val startPos = down.position
        val downId = down.id
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.changes.count { it.pressed } > 1) {
                cancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                change.consume()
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
            onTap()
            return@awaitEachGesture
        }
        val secondStart = secondDown.position
        val secondId = secondDown.id
        var secondCancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            if (event.changes.count { it.pressed } > 1) {
                secondCancelled = true
                break
            }
            val change = event.changes.firstOrNull { it.id == secondId } ?: break
            if (change.changedToUpIgnoreConsumed()) {
                change.consume()
                break
            }
            if ((change.position - secondStart).getDistance() > viewConfiguration.touchSlop) {
                secondCancelled = true
                break
            }
        }
        if (!secondCancelled) {
            onDoubleTap()
        }
    }
}

private suspend fun PointerInputScope.detectSinglePointerDrag(
    requireUnconsumedDown: Boolean = true,
    consumeDownImmediately: Boolean = false,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDrag: (dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = requireUnconsumedDown)
        if (consumeDownImmediately) {
            down.consume()
        }
        val pointerId = down.id
        var started = false
        var totalDelta = Offset.Zero
        val slop = viewConfiguration.touchSlop

        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (event.changes.count { it.pressed } > 1) {
                    if (started) {
                        started = false
                        onDragCancel()
                    }
                    return@awaitEachGesture
                }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (requireUnconsumedDown && !started && change.isConsumed) {
                    return@awaitEachGesture
                }
                if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                    if (started) {
                        change.consume()
                        started = false
                        onDragEnd()
                    }
                    return@awaitEachGesture
                }
                val delta = change.position - change.previousPosition
                if (!started) {
                    totalDelta += delta
                    if (totalDelta.getDistance() > slop) {
                        started = true
                        change.consume()
                        onDragStart()
                        if (delta != Offset.Zero) onDrag(delta)
                    }
                } else if (delta != Offset.Zero) {
                    change.consume()
                    onDrag(delta)
                }
            }
        } catch (e: Exception) {
            if (started) onDragCancel()
            throw e
        }
    }
}
