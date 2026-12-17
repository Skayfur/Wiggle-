package com.example.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotTouch
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import com.example.data.BoardRepository
import com.example.data.BoardZoomIndicatorMode
import com.example.data.ClipboardImageHelper
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettings
import com.example.data.localizedName
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.CharacterPaletteGenerator
import com.example.model.contrastingTextColor
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import com.example.ui.components.EricaAsteriskIcon
import com.example.ui.components.isBoardColorSwatchNote
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private val QUICK_NOTE_COLORS = listOf(
    "#23252D",
    "#3B2E2A",
    "#26332D",
    "#242F3F",
    "#36283C",
    "#F4E8C1",
    "#F6F7FA"
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FloatingBoardWindowRoot(
    boards: List<BoardWorkspace>,
    activeBoardId: String,
    canUndo: Boolean,
    canRedo: Boolean,
    settings: StudioSettings,
    repository: BoardRepository,
    opacity: Float,
    onOpacityChange: (Float) -> Unit,
    cardsLocked: Boolean,
    onCardsLockedChange: (Boolean) -> Unit,
    globalGrayscale: Boolean,
    onGlobalGrayscaleChange: (Boolean) -> Unit,
    hideChrome: Boolean,
    onToggleHideChrome: () -> Unit,
    onAddImages: (centerX: Float, centerY: Float) -> Unit,
    getSavedViewport: (String) -> Triple<Float, Float, Float>?,
    onSaveViewport: (String, Float, Float, Float) -> Unit,
    isTouchLocked: Boolean,
    onEnableTouchLock: () -> Unit,
    onSetKeyboardFocusable: (Boolean) -> Unit,
    onGetWindowRect: () -> FloatingWindowRect,
    onMoveWindowTo: (Int, Int) -> Unit,
    onResizeWindowFromBottomEnd: (FloatingWindowRect, Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onOpenFullApp: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }

    val activeBoard = remember(boards, activeBoardId) {
        boards.firstOrNull { it.id == activeBoardId }
            ?: boards.firstOrNull()
            ?: BoardWorkspace("board_default", strings.defaultBoardName, 0L)
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val restoredViewport = remember(activeBoard.id) { getSavedViewport(activeBoard.id) }
    var boardPanX by remember(activeBoard.id) { mutableFloatStateOf(restoredViewport?.first ?: 0f) }
    var boardPanY by remember(activeBoard.id) { mutableFloatStateOf(restoredViewport?.second ?: 0f) }
    var boardZoom by remember(activeBoard.id) { mutableFloatStateOf(restoredViewport?.third ?: 1f) }
    var gestureReleasedZoomPct by remember(activeBoard.id) {
        mutableIntStateOf(((restoredViewport?.third ?: 1f) * 100f).roundToInt())
    }
    var didAutoFit by remember(activeBoard.id) { mutableStateOf(restoredViewport != null) }

    val latestBoardId by rememberUpdatedState(activeBoard.id)
    val latestPanX by rememberUpdatedState(boardPanX)
    val latestPanY by rememberUpdatedState(boardPanY)
    val latestZoom by rememberUpdatedState(boardZoom)
    val latestDidAutoFit by rememberUpdatedState(didAutoFit)
    val latestOnSaveViewport by rememberUpdatedState(onSaveViewport)

    DisposableEffect(activeBoard.id) {
        onDispose {
            if (latestDidAutoFit) {
                latestOnSaveViewport(latestBoardId, latestPanX, latestPanY, latestZoom)
            }
        }
    }

    var selection by remember(activeBoard.id) { mutableStateOf<FloatingBoardSelection?>(null) }
    var showOpacitySlider by remember { mutableStateOf(false) }
    var showBoardSwitcher by remember { mutableStateOf(false) }
    var showAddMenuPopover by remember { mutableStateOf(false) }
    var showFiltersPopover by remember { mutableStateOf(false) }
    var eyedropperActive by remember(activeBoard.id) { mutableStateOf(false) }
    var sampledHex by remember(activeBoard.id) { mutableStateOf<String?>(null) }

    var editingNote by remember { mutableStateOf<BoardNoteItem?>(null) }
    var creatingNote by remember { mutableStateOf(false) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val noteModalOpen = (editingNote != null || creatingNote) && !isTouchLocked

    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(feedbackSeq) {
        if (feedbackSeq > 0 && feedbackText != null) {
            delay(1100L)
            feedbackText = null
        }
    }

    LaunchedEffect(selection) {
        showFiltersPopover = false
    }

    LaunchedEffect(noteModalOpen) {
        onSetKeyboardFocusable(noteModalOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onSetKeyboardFocusable(false) }
    }

    LaunchedEffect(isTouchLocked, hideChrome) {
        if (isTouchLocked || hideChrome) {
            showOpacitySlider = false
            showBoardSwitcher = false
            showAddMenuPopover = false
            showFiltersPopover = false
            eyedropperActive = false
            sampledHex = null
            selection = null
            editingNote = null
            creatingNote = false
            pendingDeleteAction = null
        }
    }

    fun showFeedback(msg: String) {
        feedbackText = msg
        feedbackSeq++
    }

    fun copyHexToClipboard(hex: String) {
        val upper = hex.uppercase()
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Color", upper))
        }
        showFeedback("${strings.charactersColorCopiedMsg}: $upper")
    }

    fun viewportCenterBoardDp(): Pair<Float, Float> {
        if (viewportSize.width <= 0 || viewportSize.height <= 0 || boardZoom <= 0f) return 48f to 48f
        val cx = ((viewportSize.width * 0.5f - boardPanX) / density.density) / boardZoom
        val cy = ((viewportSize.height * 0.5f - boardPanY) / density.density) / boardZoom
        return cx to cy
    }

    fun fitToContent() {
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return
        val items = activeBoard.items
        val notes = activeBoard.notes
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
            val h = if (isBoardColorSwatchNote(note.text, note.colorHex)) note.widthDp * 0.68f else 104f
            minX = min(minX, note.x)
            minY = min(minY, note.y)
            maxX = max(maxX, note.x + note.widthDp)
            maxY = max(maxY, note.y + h)
        }
        val contentW = (maxX - minX).coerceAtLeast(80f)
        val contentH = (maxY - minY).coerceAtLeast(80f)
        val vw = viewportSize.width / density.density
        val vh = viewportSize.height / density.density
        val availW = (vw - 20f).coerceAtLeast(80f)
        val availH = (vh - 20f).coerceAtLeast(80f)
        val targetZoom = min(availW / contentW, availH / contentH).coerceIn(0.05f, 1.5f)
        val nextPanX = ((vw - contentW * targetZoom) * 0.5f - minX * targetZoom) * density.density
        val nextPanY = ((vh - contentH * targetZoom) * 0.5f - minY * targetZoom) * density.density
        boardZoom = targetZoom
        boardPanX = nextPanX
        boardPanY = nextPanY
        gestureReleasedZoomPct = (targetZoom * 100f).roundToInt()
        didAutoFit = true
        onSaveViewport(activeBoard.id, nextPanX, nextPanY, targetZoom)
    }

    LaunchedEffect(activeBoard.id, viewportSize, activeBoard.items.size, activeBoard.notes.size) {
        if (!didAutoFit && viewportSize.width > 0 && viewportSize.height > 0 &&
            (activeBoard.items.isNotEmpty() || activeBoard.notes.isNotEmpty())
        ) {
            fitToContent()
        }
    }

    val selectedImage = remember(selection, activeBoard.items) {
        (selection as? FloatingBoardSelection.Image)?.let { sel ->
            activeBoard.items.firstOrNull { it.id == sel.id }
        }
    }
    val selectedNote = remember(selection, activeBoard.notes) {
        (selection as? FloatingBoardSelection.Note)?.let { sel ->
            activeBoard.notes.firstOrNull { it.id == sel.id }
        }
    }
    val selectedGroup = remember(selection, activeBoard.groups) {
        (selection as? FloatingBoardSelection.Group)?.let { sel ->
            activeBoard.groups.firstOrNull { it.id == sel.id }
        }
    }

    val allBoardItemsLocked = remember(activeBoard.items, activeBoard.notes) {
        (activeBoard.items.isNotEmpty() || activeBoard.notes.isNotEmpty()) &&
            activeBoard.items.all { it.isLocked } &&
            activeBoard.notes.all { it.isLocked }
    }
    val effectiveLockActive = cardsLocked || allBoardItemsLocked
    LaunchedEffect(effectiveLockActive) {
        if (effectiveLockActive) {
            selection = null
        }
    }

    val latestGetRect by rememberUpdatedState(onGetWindowRect)
    val latestMoveWindow by rememberUpdatedState(onMoveWindowTo)
    val latestResizeBottomEnd by rememberUpdatedState(onResizeWindowFromBottomEnd)
    val showChrome = !isTouchLocked && !hideChrome

    val shadowPad = FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP.dp
    val cornerRadius = 18.dp
    val windowShape = RoundedCornerShape(cornerRadius)
    val showFullscreenOverlayControls = hideChrome && !isTouchLocked
    var showFullscreenControls by remember { mutableStateOf(true) }
    var fullscreenControlsActivityTick by remember { mutableIntStateOf(0) }
    var isDraggingFullscreenHandle by remember { mutableStateOf(false) }

    LaunchedEffect(showFullscreenOverlayControls) {
        if (showFullscreenOverlayControls) {
            showFullscreenControls = true
            fullscreenControlsActivityTick++
        } else {
            isDraggingFullscreenHandle = false
        }
    }

    LaunchedEffect(
        showFullscreenOverlayControls,
        showFullscreenControls,
        fullscreenControlsActivityTick,
        isDraggingFullscreenHandle
    ) {
        if (showFullscreenOverlayControls && showFullscreenControls && !isDraggingFullscreenHandle) {
            kotlinx.coroutines.delay(2800L)
            showFullscreenControls = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .drawSoftRoundedShadow(
                    inset = shadowPad,
                    cornerRadius = cornerRadius,
                    spread = 6.dp,
                    yOffset = 1.5.dp,
                    baseAlpha = 0.26f
                )
                .padding(shadowPad)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(showFullscreenOverlayControls) {
                        if (showFullscreenOverlayControls) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { it.pressed || it.changedToDownIgnoreConsumed() }) {
                                        showFullscreenControls = true
                                        fullscreenControlsActivityTick++
                                    }
                                }
                            }
                        }
                    }
                    .testTag("floating_board_window"),
                shape = windowShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 1f),
                border = BorderStroke(
                    width = 1.25.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 1f)
                ),
                shadowElevation = 0.dp
            ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Sleek Compact Top Chrome Bar (hidden in touch-lock and canvas-only modes)
            if (showChrome) {
                var dragStartRawX by remember { mutableFloatStateOf(0f) }
                var dragStartRawY by remember { mutableFloatStateOf(0f) }
                var dragStartWinX by remember { mutableIntStateOf(0) }
                var dragStartWinY by remember { mutableIntStateOf(0) }
                var draggedBeyondSlop by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    // Row A: Tight raw-coordinate drag bar + board name + minimize / expand / close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(25.dp)
                            .padding(start = 7.dp, end = 3.dp, top = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Draggable title + grip zone (tap without drag switches board)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                                .pointerInteropFilter { ev ->
                                    when (ev.actionMasked) {
                                        MotionEvent.ACTION_DOWN -> {
                                            val r = latestGetRect()
                                            dragStartRawX = ev.rawX
                                            dragStartRawY = ev.rawY
                                            dragStartWinX = r.x
                                            dragStartWinY = r.y
                                            draggedBeyondSlop = false
                                            true
                                        }
                                        MotionEvent.ACTION_MOVE -> {
                                            val dx = ev.rawX - dragStartRawX
                                            val dy = ev.rawY - dragStartRawY
                                            if (!draggedBeyondSlop && hypot(dx, dy) > touchSlop) {
                                                draggedBeyondSlop = true
                                            }
                                            if (draggedBeyondSlop) {
                                                latestMoveWindow(
                                                    dragStartWinX + dx.roundToInt(),
                                                    dragStartWinY + dy.roundToInt()
                                                )
                                            }
                                            true
                                        }
                                        MotionEvent.ACTION_UP -> {
                                            if (!draggedBeyondSlop && boards.size > 1) {
                                                showBoardSwitcher = !showBoardSwitcher
                                                showOpacitySlider = false
                                                showAddMenuPopover = false
                                            }
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .testTag("floating_board_drag_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            EricaAsteriskIcon(
                                contentDescription = null,
                                size = 13.dp,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeBoard.localizedName(strings),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (boards.size > 1) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = strings.boardFloatingSwitchBoardDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Remove,
                            contentDescription = strings.boardFloatingMinimizeDesc,
                            onClick = onMinimize,
                            testTag = "floating_board_minimize_btn"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = strings.boardFloatingExpandAppDesc,
                            onClick = onOpenFullApp,
                            testTag = "floating_board_open_app_btn"
                        )
                        CompactOverlayIconBtn(
                            icon = Icons.Rounded.Close,
                            contentDescription = strings.closeBtn,
                            onClick = onClose,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            testTag = "floating_board_close_btn"
                        )
                    }

                    // Row B1 (Tools Row 1, mirroring normal Board): Undo, Redo, Grouped Add (+), Eyedropper, Hide UI
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = strings.boardUndoDesc,
                                enabled = canUndo,
                                onClick = { scope.launch { repository.undo() } },
                                testTag = "floating_board_undo_btn"
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = strings.boardRedoDesc,
                                enabled = canRedo,
                                onClick = { scope.launch { repository.redo() } },
                                testTag = "floating_board_redo_btn"
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.Add,
                                contentDescription = strings.boardAddMenuDesc,
                                active = showAddMenuPopover,
                                onClick = {
                                    val next = !showAddMenuPopover
                                    showAddMenuPopover = next
                                    if (next) {
                                        showBoardSwitcher = false
                                        showOpacitySlider = false
                                        showFiltersPopover = false
                                    }
                                },
                                testTag = "floating_board_add_menu_btn"
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.Colorize,
                                contentDescription = strings.boardEyedropperDesc,
                                active = eyedropperActive,
                                onClick = {
                                    eyedropperActive = !eyedropperActive
                                    if (eyedropperActive) {
                                        selection = null
                                        showBoardSwitcher = false
                                        showOpacitySlider = false
                                        showAddMenuPopover = false
                                        showFiltersPopover = false
                                    } else {
                                        sampledHex = null
                                    }
                                },
                                testTag = "floating_board_eyedropper_btn"
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.VisibilityOff,
                                contentDescription = strings.boardFloatingHideUiDesc,
                                onClick = onToggleHideChrome,
                                testTag = "floating_board_hide_ui_btn"
                            )
                        }
                    }

                    // Row B2 (Tools Row 2, mirroring normal Board): Center/Zoom, Lock All, Grayscale, Opacity, Touch-Lock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(27.dp)
                            .padding(horizontal = 4.dp)
                            .padding(bottom = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val zoomMode = settings.boardZoomIndicatorMode
                        val showZoomPctText = zoomMode != BoardZoomIndicatorMode.OFF
                        val zoomPillWidth = if (showZoomPctText) {
                            (56f * density.fontScale.coerceIn(1f, 1.35f)).dp
                        } else {
                            28.dp
                        }
                        val zoomPctValue = when (zoomMode) {
                            BoardZoomIndicatorMode.REALTIME -> (boardZoom * 100f).roundToInt()
                            BoardZoomIndicatorMode.ON_GESTURE_END -> gestureReleasedZoomPct
                            BoardZoomIndicatorMode.OFF -> (boardZoom * 100f).roundToInt()
                        }
                        val zoomTextStyle = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = { fitToContent() },
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .widthIn(
                                        min = if (showZoomPctText) 42.dp else 28.dp,
                                        max = zoomPillWidth
                                    )
                                    .height(22.dp)
                                    .testTag("floating_board_fit_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitScreen,
                                        contentDescription = strings.charactersResetZoomDesc,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (showZoomPctText) {
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "${zoomPctValue}%",
                                            style = zoomTextStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = if (effectiveLockActive) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (effectiveLockActive) strings.boardUnlockAllDesc else strings.boardLockAllDesc,
                                active = effectiveLockActive,
                                onClick = {
                                    if (effectiveLockActive) {
                                        onCardsLockedChange(false)
                                        val hasAnyItemLocked = activeBoard.items.any { it.isLocked } ||
                                            activeBoard.notes.any { it.isLocked } ||
                                            activeBoard.groups.any { it.isLocked }
                                        if (hasAnyItemLocked) {
                                            scope.launch { repository.unlockAllElements() }
                                        }
                                    } else {
                                        onCardsLockedChange(true)
                                        selection = null
                                    }
                                },
                                testTag = "floating_board_lock_cards_btn"
                            )
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.Contrast,
                                contentDescription = strings.cardsGrayscaleDesc,
                                active = globalGrayscale,
                                onClick = { onGlobalGrayscaleChange(!globalGrayscale) },
                                testTag = "floating_board_grayscale_btn"
                            )
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.Opacity,
                                contentDescription = strings.boardFloatingOpacityDesc,
                                active = showOpacitySlider,
                                onClick = {
                                    showOpacitySlider = !showOpacitySlider
                                    showBoardSwitcher = false
                                    showAddMenuPopover = false
                                },
                                testTag = "floating_board_opacity_btn"
                            )
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CompactOverlayIconBtn(
                                icon = Icons.Rounded.DoNotTouch,
                                contentDescription = strings.boardFloatingPassThroughDesc,
                                onClick = onEnableTouchLock,
                                testTag = "floating_board_passthrough_btn"
                            )
                        }
                    }

                    // Optional inline opacity slider strip
                    AnimatedVisibility(visible = showOpacitySlider) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Opacity,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Slider(
                                value = opacity,
                                onValueChange = onOpacityChange,
                                valueRange = FloatingBoardGeometry.MIN_OPACITY..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .testTag("floating_board_opacity_slider")
                            )
                            val opacityLabelStyle = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            )
                            Box(contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = "100%",
                                    style = opacityLabelStyle,
                                    color = Color.Transparent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.clearAndSetSemantics {}
                                )
                                Text(
                                    text = "${(opacity * 100f).roundToInt()}%",
                                    style = opacityLabelStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                }
            }

            // 2. Interactive Board Canvas + Floating Inspector / Switcher / Note Editor + Resize Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                FloatingBoardCanvas(
                    board = activeBoard,
                    boardPanX = boardPanX,
                    boardPanY = boardPanY,
                    boardZoom = boardZoom,
                    onTransformViewport = { px, py, zm ->
                        boardPanX = px
                        boardPanY = py
                        boardZoom = zm
                        didAutoFit = true
                        onSaveViewport(activeBoard.id, px, py, zm)
                    },
                    onZoomGestureEnd = {
                        gestureReleasedZoomPct = (latestZoom * 100f).roundToInt()
                    },
                    viewportSize = viewportSize,
                    onViewportSizeChanged = { viewportSize = it },
                    selection = selection,
                    onSelectionChange = { next ->
                        selection = next
                        if (next != null) {
                            showBoardSwitcher = false
                            showAddMenuPopover = false
                        }
                    },
                    cardsLocked = effectiveLockActive,
                    globalGrayscale = globalGrayscale,
                    showCardBlur = settings.showCardBlur,
                    isTouchLocked = isTouchLocked,
                    eyedropperActive = eyedropperActive,
                    sampledHex = sampledHex,
                    onSampledHexChange = { sampledHex = it },
                    onDismissEyedropper = {
                        eyedropperActive = false
                        sampledHex = null
                    },
                    onRecordDragSnapshot = { repository.recordUndoSnapshotForGesture() },
                    onCancelDragSnapshot = {
                        repository.cancelDragRestoreInMemory()
                        scope.launch { repository.cancelDragRestoreSnapshot() }
                    },
                    onPersistBoard = { scope.launch { repository.persistCurrent() } },
                    onSetItemPosition = { id, x, y -> repository.setItemPositionInMemory(id, x, y) },
                    onResizeItemBy = { id, dw -> repository.resizeItemByInMemory(id, dw) },
                    onSetItemRotation = { id, degrees, persist ->
                        repository.setItemRotationInMemory(id, degrees)
                        if (persist) {
                            scope.launch { repository.persistCurrent() }
                        }
                    },
                    onBringItemToFront = { id -> scope.launch { repository.bringItemToFront(id) } },
                    onSetNotePosition = { id, x, y -> repository.setNotePositionInMemory(id, x, y) },
                    onResizeNoteBy = { id, dw -> repository.resizeNoteByInMemory(id, dw) },
                    onBringNoteToFront = { id -> scope.launch { repository.bringNoteToFront(id) } },
                    onEditNoteRequest = { note ->
                        creatingNote = false
                        editingNote = note
                    },
                    onMoveGroupBy = { gid, dx, dy -> repository.moveGroupByInMemory(gid, dx, dy) },
                    onEmptyDoubleTap = if (hideChrome && !isTouchLocked) onToggleHideChrome else null,
                    ultraPerformanceMode = settings.ultraPerformanceMode,
                    perfStrictViewportCulling = settings.perfStrictViewportCulling,
                    perfDistantCompressionLevel = settings.perfDistantCompressionLevel,
                    perfCompressionPercent = settings.perfCompressionPercent,
                    perfImageAntialiasing = settings.perfImageAntialiasing,
                    perfMaxTexturePx = settings.perfMaxTexturePx,
                    perfPauseAnimatedBoardItems = settings.perfPauseAnimatedBoardItems,
                    perfForceRgb565 = settings.perfForceRgb565,
                    perfDeferDecodeWhileMoving = settings.perfDeferDecodeWhileMoving,
                    perfDisableCanvasEffects = settings.perfDisableCanvasEffects
                )

                // Eye/canvas-only mode: auto-hiding drag handle pill + restore button rendered INSIDE the floating frame
                if (showFullscreenOverlayControls) {
                    var fsDragStartRawX by remember { mutableFloatStateOf(0f) }
                    var fsDragStartRawY by remember { mutableFloatStateOf(0f) }
                    var fsDragStartWinX by remember { mutableIntStateOf(0) }
                    var fsDragStartWinY by remember { mutableIntStateOf(0) }
                    var fsDraggedBeyondSlop by remember { mutableStateOf(false) }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFullscreenControls,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .widthIn(min = 56.dp, max = 96.dp)
                                    .height(20.dp)
                                    .semantics { contentDescription = strings.boardFloatingWindowDesc }
                                    .pointerInteropFilter { ev ->
                                        when (ev.actionMasked) {
                                            MotionEvent.ACTION_DOWN -> {
                                                isDraggingFullscreenHandle = true
                                                showFullscreenControls = true
                                                fullscreenControlsActivityTick++
                                                val r = latestGetRect()
                                                fsDragStartRawX = ev.rawX
                                                fsDragStartRawY = ev.rawY
                                                fsDragStartWinX = r.x
                                                fsDragStartWinY = r.y
                                                fsDraggedBeyondSlop = false
                                                true
                                            }
                                            MotionEvent.ACTION_MOVE -> {
                                                val dx = ev.rawX - fsDragStartRawX
                                                val dy = ev.rawY - fsDragStartRawY
                                                if (!fsDraggedBeyondSlop && hypot(dx, dy) > touchSlop) {
                                                    fsDraggedBeyondSlop = true
                                                }
                                                if (fsDraggedBeyondSlop) {
                                                    latestMoveWindow(
                                                        fsDragStartWinX + dx.roundToInt(),
                                                        fsDragStartWinY + dy.roundToInt()
                                                    )
                                                }
                                                true
                                            }
                                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                                isDraggingFullscreenHandle = false
                                                fullscreenControlsActivityTick++
                                                true
                                            }
                                            else -> false
                                        }
                                    }
                                    .testTag("floating_board_fullscreen_drag_bar")
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f))
                                    )
                                }
                            }

                            Surface(
                                onClick = onToggleHideChrome,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(26.dp)
                                    .testTag("floating_board_show_ui_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = strings.boardFloatingShowUiDesc,
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Opaque touch-lock gesture barrier: absorbs all pointer input when opacity > 80%
                // so the window stays 100% solid opaque without FLAG_NOT_TOUCHABLE dimming.
                if (isTouchLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                    }
                                }
                            }
                            .testTag("floating_board_touch_barrier")
                    )
                }

                // Inline board switcher panel
                if (showBoardSwitcher && showChrome) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .widthIn(min = 140.dp, max = 230.dp)
                            .heightIn(max = 190.dp)
                            .testTag("floating_board_switcher_panel"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp)
                        ) {
                            boards.forEach { ws ->
                                val isCurrent = ws.id == activeBoard.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch { repository.selectBoard(ws.id) }
                                            showBoardSwitcher = false
                                            selection = null
                                        }
                                        .background(
                                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else Color.Transparent
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ws.localizedName(strings),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${ws.items.size + ws.notes.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline grouped Add menu popover (Note, Image, Paste)
                if (showAddMenuPopover && showChrome) {
                    @OptIn(ExperimentalLayoutApi::class)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                            .widthIn(max = 260.dp)
                            .testTag("floating_board_add_menu_popover"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactOverlayMenuChip(
                                icon = Icons.Rounded.NoteAdd,
                                label = strings.boardNewNoteTitle,
                                onClick = {
                                    showAddMenuPopover = false
                                    eyedropperActive = false
                                    showOpacitySlider = false
                                    showBoardSwitcher = false
                                    editingNote = null
                                    creatingNote = true
                                },
                                modifier = Modifier.testTag("floating_board_add_note_btn")
                            )
                            CompactOverlayMenuChip(
                                icon = Icons.Rounded.AddPhotoAlternate,
                                label = strings.boardImagesBtn,
                                onClick = {
                                    showAddMenuPopover = false
                                    showBoardSwitcher = false
                                    showOpacitySlider = false
                                    val (cx, cy) = viewportCenterBoardDp()
                                    onAddImages(cx, cy)
                                },
                                modifier = Modifier.testTag("floating_board_add_image_btn")
                            )
                            CompactOverlayMenuChip(
                                icon = Icons.Rounded.ContentPaste,
                                label = strings.clipboardPasteImageBtn,
                                onClick = {
                                    showAddMenuPopover = false
                                    showBoardSwitcher = false
                                    showOpacitySlider = false
                                    val uris = ClipboardImageHelper.extractImageUris(context)
                                    if (uris.isEmpty()) {
                                        showFeedback(strings.clipboardNoImageMsg)
                                    } else {
                                        val (cx, cy) = viewportCenterBoardDp()
                                        scope.launch {
                                            repository.importImages(
                                                uris = uris,
                                                lockNewImages = effectiveLockActive,
                                                centerX = cx,
                                                centerY = cy
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("floating_board_paste_btn")
                            )
                        }
                    }
                }

                // Bottom transient feedback pill (above bottom dock, never blocks touches)
                androidx.compose.animation.AnimatedVisibility(
                    visible = feedbackText != null && !isTouchLocked,
                    enter = fadeIn(tween(110)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 52.dp, start = 10.dp, end = 28.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.inversePrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = feedbackText.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact bottom dock: Eyedropper OR Selected Image / Note / Group quick editor
                if (showChrome && !noteModalOpen) {
                    val bottomDockMod = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 10.dp, end = 34.dp, bottom = 6.dp)

                    if (eyedropperActive) {
                        val swatchColor = sampledHex?.toComposeColorOrNull()
                        Surface(
                            modifier = bottomDockMod.testTag("floating_board_eyedropper_dock"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (swatchColor != null && sampledHex != null) {
                                    val upper = sampledHex!!.uppercase()
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    )
                                    Text(
                                        text = upper,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.charactersCopyColorDesc,
                                        onClick = { copyHexToClipboard(upper) },
                                        testTag = "floating_eyedropper_copy_btn"
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.AddBox,
                                        contentDescription = strings.boardEyedropperAddCardDesc,
                                        active = true,
                                        onClick = {
                                            val (cx, cy) = viewportCenterBoardDp()
                                            val fg = if (CharacterPaletteGenerator.isLightColorHex(upper)) "#14161B" else "#FFFFFF"
                                            scope.launch {
                                                repository.addNote(
                                                    text = upper,
                                                    colorHex = upper,
                                                    fontSizeSp = 15f,
                                                    textAlign = "CENTER",
                                                    isBold = true,
                                                    isItalic = false,
                                                    textColorHex = fg,
                                                    x = cx,
                                                    y = cy
                                                )
                                            }
                                            showFeedback("${strings.boardEyedropperCardAddedMsg}: $upper")
                                        },
                                        testTag = "floating_eyedropper_add_btn"
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Colorize,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.boardEyedropperHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = strings.closeBtn,
                                    onClick = {
                                        eyedropperActive = false
                                        sampledHex = null
                                    }
                                )
                            }
                        }
                    } else if (selectedImage != null) {
                        val isSelYouTube = selectedImage.isYouTubeCard
                        val isSelFbx = selectedImage.isFbxModel
                        val isPix = isValidPixelGridCode(selectedImage.pixelDim)
                        val isBlurred = selectedImage.blurRadius > 0.5f
                        val hasActiveImageFilters = (!isSelYouTube && !isSelFbx && (
                            selectedImage.isGrayscale ||
                                (settings.showCardBlur && isBlurred) ||
                                (settings.showCardPixelation && isPix)
                            )) || selectedImage.opacity < 0.99f

                        Column(
                            modifier = bottomDockMod,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .testTag("floating_board_filters_popover")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (!isSelYouTube && !isSelFbx) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CompactOverlayMenuChip(
                                                    icon = Icons.Rounded.Contrast,
                                                    label = if (selectedImage.isGrayscale) strings.cardsGrayscaleDesc else "",
                                                    contentDesc = strings.cardsGrayscaleDesc,
                                                    selected = selectedImage.isGrayscale,
                                                    onClick = {
                                                        scope.launch {
                                                            repository.updateImageAndPersist(selectedImage.id) {
                                                                it.copy(isGrayscale = !it.isGrayscale)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("floating_board_img_grayscale_btn")
                                                )
                                                if (settings.showCardBlur) {
                                                    CompactOverlayMenuChip(
                                                        icon = Icons.Rounded.BlurOn,
                                                        label = if (isBlurred) strings.blurChipLabel else "",
                                                        contentDesc = strings.blurChipLabel,
                                                        selected = isBlurred,
                                                        onClick = {
                                                            scope.launch {
                                                                repository.updateImageAndPersist(selectedImage.id) {
                                                                    val next = if (it.blurRadius > 0.5f) 0f else settings.blurIntensity.toFloat().coerceIn(6f, 40f)
                                                                    it.copy(blurRadius = next)
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("floating_board_img_blur_btn")
                                                    )
                                                }
                                                if (settings.showCardPixelation) {
                                                    CompactOverlayMenuChip(
                                                        icon = Icons.Rounded.GridOn,
                                                        label = if (isPix) formatPixelGridLabel(selectedImage.pixelDim) else "",
                                                        contentDesc = strings.cardsPixelationDesc,
                                                        selected = isPix,
                                                        onClick = {
                                                            scope.launch {
                                                                repository.updateImageAndPersist(selectedImage.id) {
                                                                    it.copy(pixelDim = it.nextPixelDim(settings.enabledPixelDims))
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("floating_board_img_pixel_btn")
                                                    )
                                                }
                                            }
                                            if (settings.showCardBlur) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.BlurOn,
                                                        contentDescription = strings.blurChipLabel,
                                                        tint = if (isBlurred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "${blurPercent}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isBlurred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.widthIn(min = 30.dp)
                                                    )
                                                    Slider(
                                                        value = blurPercent.toFloat(),
                                                        onValueChange = { pct ->
                                                            if (!blurSliderUndoRecorded) {
                                                                repository.recordUndoSnapshotForGesture()
                                                                blurSliderUndoRecorded = true
                                                            }
                                                            val nextRadius = if (pct <= 1f) 0f else (pct / 100f * 40f).coerceIn(4f, 40f)
                                                            repository.setItemBlurInMemory(selectedImage.id, nextRadius)
                                                        },
                                                        onValueChangeFinished = {
                                                            blurSliderUndoRecorded = false
                                                            scope.launch { repository.persistCurrent() }
                                                        },
                                                        valueRange = 0f..100f,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(26.dp)
                                                            .testTag("floating_board_img_blur_slider")
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Opacity,
                                                contentDescription = strings.boardOpacityLabel,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${(selectedImage.opacity * 100f).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.widthIn(min = 30.dp)
                                            )
                                            Slider(
                                                value = selectedImage.opacity.coerceIn(0.10f, 1f),
                                                onValueChange = { nextOpacity ->
                                                    if (!opacitySliderUndoRecorded) {
                                                        repository.recordUndoSnapshotForGesture()
                                                        opacitySliderUndoRecorded = true
                                                    }
                                                    repository.setItemOpacityInMemory(selectedImage.id, nextOpacity)
                                                },
                                                onValueChangeFinished = {
                                                    opacitySliderUndoRecorded = false
                                                    scope.launch { repository.persistCurrent() }
                                                },
                                                valueRange = 0.10f..1f,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(26.dp)
                                                    .testTag("floating_board_img_opacity_slider")
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.testTag("floating_board_image_dock"),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.Flip,
                                        contentDescription = strings.cardsMirrorDesc,
                                        active = selectedImage.isMirrored,
                                        onClick = {
                                            scope.launch {
                                                repository.updateImageAndPersist(selectedImage.id) {
                                                    it.copy(isMirrored = !it.isMirrored)
                                                }
                                            }
                                        }
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.Rotate90DegreesCw,
                                        contentDescription = strings.cardsRotateDesc,
                                        onClick = {
                                            scope.launch {
                                                repository.updateImageAndPersist(selectedImage.id) {
                                                    it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f)
                                                }
                                            }
                                        }
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.Tune,
                                        contentDescription = strings.boardFiltersMenuDesc,
                                        active = showFiltersPopover || hasActiveImageFilters,
                                        onClick = {
                                            val next = !showFiltersPopover
                                            showFiltersPopover = next
                                            if (next) {
                                                showAddMenuPopover = false
                                                showBoardSwitcher = false
                                            }
                                        },
                                        testTag = "floating_board_filters_menu_btn"
                                    )
                                    CompactOverlayIconBtn(
                                        icon = if (selectedImage.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = if (selectedImage.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                                        active = selectedImage.isLocked,
                                        onClick = {
                                            scope.launch {
                                                repository.updateImageAndPersist(selectedImage.id) {
                                                    it.copy(isLocked = !it.isLocked)
                                                }
                                            }
                                        }
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.duplicateLabel,
                                        onClick = {
                                            scope.launch {
                                                val ids = repository.duplicateItems(setOf(selectedImage.id))
                                                ids.firstOrNull()?.let { selection = FloatingBoardSelection.Image(it) }
                                            }
                                        }
                                    )
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteBtn,
                                        tint = MaterialTheme.colorScheme.error,
                                        onClick = {
                                            val id = selectedImage.id
                                            pendingDeleteAction = {
                                                selection = null
                                                showFiltersPopover = false
                                                scope.launch { repository.deleteItem(id) }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else if (selectedNote != null) {
                        val isSwatch = isBoardColorSwatchNote(selectedNote.text, selectedNote.colorHex)
                        Surface(
                            modifier = bottomDockMod.testTag("floating_board_note_dock"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (isSwatch) {
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.charactersCopyColorDesc,
                                        onClick = { copyHexToClipboard(selectedNote.colorHex) }
                                    )
                                }
                                if (!selectedNote.isLocked && !effectiveLockActive) {
                                    CompactOverlayIconBtn(
                                        icon = Icons.Rounded.EditNote,
                                        contentDescription = strings.boardEditNoteTitle,
                                        onClick = {
                                            creatingNote = false
                                            editingNote = selectedNote
                                        }
                                    )
                                }
                                CompactOverlayIconBtn(
                                    icon = if (selectedNote.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (selectedNote.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                                    active = selectedNote.isLocked,
                                    onClick = {
                                        scope.launch {
                                            repository.updateNoteAndPersist(selectedNote.id) {
                                                it.copy(isLocked = !it.isLocked)
                                            }
                                        }
                                    }
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteBtn,
                                    tint = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        val id = selectedNote.id
                                        pendingDeleteAction = {
                                            selection = null
                                            scope.launch { repository.deleteNote(id) }
                                        }
                                    }
                                )
                            }
                        }
                    } else if (selectedGroup != null) {
                        Surface(
                            modifier = bottomDockMod,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = selectedGroup.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 100.dp)
                                )
                                CompactOverlayIconBtn(
                                    icon = if (selectedGroup.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (selectedGroup.isLocked) strings.unlockShortBtn else strings.lockedBadge,
                                    active = selectedGroup.isLocked,
                                    onClick = {
                                        scope.launch {
                                            repository.updateGroupAndPersist(selectedGroup.id) {
                                                it.copy(isLocked = !it.isLocked)
                                            }
                                        }
                                    }
                                )
                                CompactOverlayIconBtn(
                                    icon = Icons.Rounded.LayersClear,
                                    contentDescription = strings.boardUngroupBtn,
                                    onClick = {
                                        val id = selectedGroup.id
                                        selection = null
                                        scope.launch { repository.ungroupAndPersist(id) }
                                    }
                                )
                            }
                        }
                    }
                }

                // Inline Quick Note Editor (temporarily enables window keyboard focus)
                if (noteModalOpen) {
                    InlineFloatingNoteEditor(
                        initialNote = editingNote,
                        onDismiss = {
                            editingNote = null
                            creatingNote = false
                        },
                        onSave = { text, bgHex, isBold ->
                            val fgHex = if (CharacterPaletteGenerator.isLightColorHex(bgHex)) "#14161B" else "#F3F4F7"
                            val target = editingNote
                            editingNote = null
                            creatingNote = false
                            scope.launch {
                                if (target != null) {
                                    repository.updateNoteAndPersist(target.id) {
                                        it.copy(
                                            text = text,
                                            colorHex = bgHex,
                                            textColorHex = fgHex,
                                            isBold = isBold
                                        )
                                    }
                                } else {
                                    val (cx, cy) = viewportCenterBoardDp()
                                    repository.addNote(
                                        text = text,
                                        colorHex = bgHex,
                                        isBold = isBold,
                                        textColorHex = fgHex,
                                        x = cx,
                                        y = cy
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Minimalist bottom-end native raw-coordinate resize grip (works in normal AND eye/canvas-only mode)
                if (!isTouchLocked && !noteModalOpen) {
                    NativeOverlayResizeHandle(
                        contentDescription = strings.boardFloatingResizeDesc,
                        onGetStartRect = { latestGetRect() },
                        onResizeDelta = { start, dx, dy -> latestResizeBottomEnd(start, dx, dy) },
                        subtle = hideChrome,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .testTag("floating_board_resize_handle")
                    )
                }
            }
        }
        }

        pendingDeleteAction?.let { action ->
            com.example.ui.components.InOverlayConfirmDeleteCard(
                onConfirm = {
                    action()
                    pendingDeleteAction = null
                },
                onDismiss = { pendingDeleteAction = null },
                modifier = Modifier.clip(windowShape)
            )
        }
        }
    }
}

@Composable
private fun CompactOverlayMenuChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDesc: String? = null,
    selected: Boolean = false
) {
    val hasLabel = label.isNotBlank()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 32.dp)
            .then(
                if (!hasLabel && !contentDesc.isNullOrBlank()) {
                    Modifier.semantics { contentDescription = contentDesc }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (hasLabel) 8.dp else 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (hasLabel) 5.dp else 0.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp)
            )
            if (hasLabel) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NativeOverlayResizeHandle(
    contentDescription: String,
    onGetStartRect: () -> FloatingWindowRect,
    onResizeDelta: (FloatingWindowRect, Float, Float) -> Unit,
    subtle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val latestGetStart by rememberUpdatedState(onGetStartRect)
    val latestResize by rememberUpdatedState(onResizeDelta)
    val gripColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (subtle) 0.36f else 0.48f)

    Box(
        modifier = modifier
            .size(44.dp)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.BottomEnd
    ) {
        Canvas(
            modifier = Modifier
                .padding(end = 6.dp, bottom = 6.dp)
                .size(13.dp)
        ) {
            val stroke = 1.65.dp.toPx()
            drawLine(
                color = gripColor,
                start = Offset(size.width * 0.08f, size.height),
                end = Offset(size.width, size.height * 0.08f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = gripColor,
                start = Offset(size.width * 0.54f, size.height),
                end = Offset(size.width, size.height * 0.54f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                View(ctx).apply {
                    isClickable = true
                    isFocusable = false
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                        if (v.width > 0 && v.height > 0) {
                            ViewCompat.setSystemGestureExclusionRects(
                                v,
                                listOf(Rect(0, 0, v.width, v.height))
                            )
                        }
                    }
                    setOnTouchListener(object : View.OnTouchListener {
                        private var startRawX = 0f
                        private var startRawY = 0f
                        private var startRect: FloatingWindowRect? = null

                        override fun onTouch(v: View, ev: MotionEvent): Boolean {
                            when (ev.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                    startRawX = ev.rawX
                                    startRawY = ev.rawY
                                    startRect = latestGetStart()
                                    return true
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val rect = startRect ?: return false
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                    latestResize(rect, ev.rawX - startRawX, ev.rawY - startRawY)
                                    return true
                                }
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    startRect = null
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                                    return true
                                }
                                else -> return false
                            }
                        }
                    })
                }
            }
        )
    }
}

@Composable
private fun InlineFloatingNoteEditor(
    initialNote: BoardNoteItem?,
    onDismiss: () -> Unit,
    onSave: (text: String, bgHex: String, isBold: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    var text by remember(initialNote?.id) { mutableStateOf(initialNote?.text.orEmpty()) }
    var bgHex by remember(initialNote?.id) {
        mutableStateOf(initialNote?.colorHex ?: QUICK_NOTE_COLORS.first())
    }
    var isBold by remember(initialNote?.id) { mutableStateOf(initialNote?.isBold ?: false) }

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(onClick = onDismiss)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 300.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (initialNote != null) strings.boardEditNoteTitle else strings.boardNewNoteTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 240) text = it },
                    minLines = 2,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("floating_board_note_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_NOTE_COLORS.forEach { hex ->
                        val c = hex.toComposeColorOrNull() ?: Color(0xFF23252D)
                        val picked = bgHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (picked) 2.dp else 1.dp,
                                    color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { bgHex = hex }
                        ) {
                            if (picked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = c.contrastingTextColor(),
                                    modifier = Modifier
                                        .size(13.dp)
                                        .align(Alignment.Center)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    CompactOverlayIconBtn(
                        icon = Icons.Rounded.FormatBold,
                        contentDescription = "Bold",
                        active = isBold,
                        onClick = { isBold = !isBold }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(strings.cancelBtn, style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            val clean = text.trim()
                            if (clean.isNotEmpty()) onSave(clean, bgHex, isBold)
                        },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("floating_board_note_save_btn")
                    ) {
                        Text(strings.saveBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactOverlayIconBtn(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color? = null,
    testTag: String? = null
) {
    val bgColor = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val iconColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f)
        tint != null -> tint
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(bgColor)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(15.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FloatingBoardBubbleContent(
    onGetStartPos: () -> Pair<Int, Int>,
    onMoveTo: (Int, Int) -> Unit,
    onExpand: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    val latestStart by rememberUpdatedState(onGetStartPos)
    val latestMove by rememberUpdatedState(onMoveTo)
    val latestExpand by rememberUpdatedState(onExpand)

    var startRawX by remember { mutableFloatStateOf(0f) }
    var startRawY by remember { mutableFloatStateOf(0f) }
    var startWinX by remember { mutableIntStateOf(0) }
    var startWinY by remember { mutableIntStateOf(0) }
    var moved by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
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
                            true
                        }
                        else -> false
                    }
                }
                .testTag("floating_board_bubble"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 1f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                EricaAsteriskIcon(
                    contentDescription = null,
                    size = 24.dp,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FloatingBoardUnlockPillContent(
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

    var startRawX by remember { mutableFloatStateOf(0f) }
    var startRawY by remember { mutableFloatStateOf(0f) }
    var startWinX by remember { mutableIntStateOf(0) }
    var startWinY by remember { mutableIntStateOf(0) }
    var moved by remember { mutableStateOf(false) }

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
                            if (!moved) latestUnlock()
                            true
                        }
                        else -> false
                    }
                }
                .testTag("floating_board_unlock_pill"),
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

/**
 * Draws a deterministic multi-layer rounded drop shadow that fades strictly to alpha 0
 * inside [inset], avoiding square WindowManager surface clipping across all screen positions.
 */
internal fun Modifier.drawSoftRoundedShadow(
    inset: Dp,
    cornerRadius: Dp,
    spread: Dp = 6.dp,
    yOffset: Dp = 1.5.dp,
    baseAlpha: Float = 0.26f,
    layers: Int = 10
): Modifier = drawBehind {
    val padPx = inset.toPx()
    val shiftY = yOffset.toPx()
    val maxSpreadPx = spread.toPx().coerceAtMost((padPx - shiftY - 0.5f).coerceAtLeast(0f))
    if (maxSpreadPx <= 0.5f || size.width <= padPx * 2f || size.height <= padPx * 2f) return@drawBehind
    val baseW = size.width - padPx * 2f
    val baseH = size.height - padPx * 2f
    val baseCorner = cornerRadius.toPx()
    var weightSum = 0f
    for (i in 1..layers) {
        val t = i.toFloat() / (layers + 1).toFloat()
        weightSum += (1f - t).pow(2.2f)
    }
    if (weightSum <= 0f) return@drawBehind
    for (i in layers downTo 1) {
        val t = i.toFloat() / (layers + 1).toFloat()
        val expand = maxSpreadPx * t
        val layerAlpha = (baseAlpha * ((1f - t).pow(2.2f) / weightSum) * 1.18f).coerceIn(0f, 0.14f)
        if (layerAlpha <= 0.001f) continue
        val cr = baseCorner + expand * 0.85f
        drawRoundRect(
            color = Color.Black.copy(alpha = layerAlpha),
            topLeft = Offset(padPx - expand, padPx - expand + shiftY),
            size = Size(baseW + expand * 2f, baseH + expand * 2f),
            cornerRadius = CornerRadius(cr, cr)
        )
    }
}

/**
 * Draws a smooth radial-gradient circular shadow guaranteed to reach alpha 0 strictly
 * before touching the WindowManager overlay bounds.
 */
internal fun Modifier.drawSoftCircleShadow(
    circleDiameter: Dp,
    spread: Dp = 8.dp,
    yOffset: Dp = 1.5.dp,
    peakAlpha: Float = 0.28f
): Modifier = drawBehind {
    val circleR = circleDiameter.toPx() * 0.5f
    val shiftY = yOffset.toPx()
    val halfMin = min(size.width, size.height) * 0.5f
    val maxR = (halfMin - shiftY - 0.5f).coerceAtLeast(circleR)
    val shadowR = (circleR + spread.toPx()).coerceAtMost(maxR)
    if (shadowR <= circleR + 0.5f) return@drawBehind
    val edgeStop = (circleR / shadowR).coerceIn(0.1f, 0.9f)
    val span = 1f - edgeStop
    val shadowCenter = Offset(size.width * 0.5f, size.height * 0.5f + shiftY)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color.Black.copy(alpha = peakAlpha),
                edgeStop to Color.Black.copy(alpha = peakAlpha * 0.82f),
                (edgeStop + span * 0.35f) to Color.Black.copy(alpha = peakAlpha * 0.36f),
                (edgeStop + span * 0.70f) to Color.Black.copy(alpha = peakAlpha * 0.09f),
                1f to Color.Transparent
            ),
            center = shadowCenter,
            radius = shadowR
        ),
        radius = shadowR,
        center = shadowCenter
    )
}
