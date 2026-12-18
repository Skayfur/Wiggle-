package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.AppFontChoice
import com.example.data.ClipboardImageHelper
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.ImageFormatUtils
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.data.PinterestImportProgress
import com.example.data.safeMultiPhotoPickLimit
import androidx.compose.foundation.horizontalScroll
import com.example.model.BoardWorkspace
import com.example.model.FAN_STACK_ID
import com.example.model.ImportedFontItem
import com.example.model.POMODORO_STACK_ID
import com.example.model.ReferenceCard
import com.example.model.ReferenceStackWorkspace
import com.example.model.TextCardItem
import com.example.model.YouTubeUrlParser
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DecodedGifFrames
import com.example.ui.components.FbxModelViewer
import com.example.ui.components.GifFrameMath
import com.example.ui.components.GifScrubberControlBar
import com.example.ui.components.PinterestImportDialog
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.components.PixelatedImageHelper
import com.example.ui.components.ReferenceCardsOrganizerOverlay
import com.example.ui.components.ReferenceLibrarySheet
import com.example.ui.components.StudioOverlayPortal
import com.example.ui.components.decodeAnimatedGifFrames
import com.example.ui.components.AddReferenceTextCardChooserDialog
import com.example.ui.components.ExistingTextCardPickerDialog
import com.example.ui.components.StyledTextCardContent
import com.example.ui.components.TextCardEditorSheet
import com.example.ui.components.TextCardPngExporter
import com.example.ui.viewmodel.ReferenceSessionState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ReferenceStackScreen(
    cards: List<ReferenceCard>,
    stacks: List<ReferenceStackWorkspace>,
    activeStack: ReferenceStackWorkspace?,
    sessionState: ReferenceSessionState,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean = false,
    hideFilterSavePngButtons: Boolean = false,
    enableDoubleReferenceCards: Boolean = true,
    showReferenceBlackMargin: Boolean = false,
    hideTimer: Boolean = false,
    customTimerSeconds: Int = 0,
    showFbxImport: Boolean = false,
    timerFontFamily: FontFamily = AppFontChoice.RAPIDARROWS.fontFamily,
    importedFonts: List<ImportedFontItem> = emptyList(),
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    boards: List<BoardWorkspace> = emptyList(),
    onImportUris: (List<android.net.Uri>) -> Unit,
    onAddYouTubeCard: (videoId: String, title: String?) -> Unit = { _, _ -> },
    onSetSecondaryImage: (String, Uri) -> Unit = { _, _ -> },
    onClearSecondaryImage: (String) -> Unit = {},
    onSetCardDualViewMode: (String, Int) -> Unit = { _, _ -> },
    onSavePaneFraming: (cardId: String, isSecondary: Boolean, zoom: Float, panFracX: Float, panFracY: Float, cropFill: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onSendStackToBoard: () -> Unit = {},
    onSendCardToBoard: (ReferenceCard) -> Unit = {},
    onNextCard: () -> Unit,
    onPreviousCard: () -> Unit,
    onShuffleCards: () -> Unit,
    onReorderCardsById: (List<String>) -> Unit = {},
    onDeleteCard: (String) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onToggleMirror: () -> Unit,
    onRotateRight: () -> Unit,
    onCyclePixelMode: () -> Unit,
    onCycleCardPixelMode: ((String) -> Unit)? = null,
    onToggleBlur: () -> Unit = {},
    onToggleCardBlur: ((String) -> Unit)? = null,
    onSelectStack: (String) -> Unit,
    onCreateStack: (String) -> Unit,
    onRenameStack: (String, String) -> Unit,
    onDuplicateStack: (String) -> Unit = {},
    onDeleteStack: (String) -> Unit,
    onImportCustomFont: () -> Unit = {},
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit = {},
    onImportTextBgImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportTextBgFromFile: suspend (String) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onExportTextCardPng: (TextCardItem) -> Unit = {},
    savedTextCards: List<TextCardItem> = emptyList(),
    onAddTextCard: (TextCardItem, String) -> Unit = { _, _ -> },
    onImportExistingTextCards: (List<TextCardItem>) -> Unit = {},
    onUpdateTextCard: (String, TextCardItem, String) -> Unit = { _, _, _ -> },
    onSendTextCardToTextTab: (TextCardItem) -> Unit = {},
    isPinterestImporting: Boolean = false,
    pinterestImportProgress: PinterestImportProgress? = null,
    onImportPinterestBoard: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    var showFullscreen by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showPinterestDialog by remember { mutableStateOf(false) }
    var showYouTubeDialog by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var showCardOverlays by remember { mutableStateOf(true) }

    LaunchedEffect(hideTimer) {
        if (hideTimer && sessionState.isRunning) {
            onToggleRunning()
        }
    }
    var editingTextCardTarget by remember { mutableStateOf<ReferenceCard?>(null) }
    var creatingTextCard by remember { mutableStateOf(false) }
    var showAddTextChooserDialog by remember { mutableStateOf(false) }
    var showExistingTextPickerDialog by remember { mutableStateOf(false) }
    val existingTextCardPool = remember(savedTextCards, stacks, cards) {
        val seen = LinkedHashMap<String, TextCardItem>()
        savedTextCards.forEach { tc -> seen.putIfAbsent(tc.id, tc) }
        stacks.forEach { stack ->
            stack.cards.forEach { rc ->
                val tc = rc.textCard
                if (tc != null) seen.putIfAbsent(tc.id, tc)
            }
        }
        cards.forEach { rc ->
            val tc = rc.textCard
            if (tc != null) seen.putIfAbsent(tc.id, tc)
        }
        seen.values.toList()
    }
    var pendingPixelExport by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var pendingBlurExport by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var pendingDeleteCardId by remember { mutableStateOf<String?>(null) }
    var pendingClearSecondaryCardId by remember { mutableStateOf<String?>(null) }

    pendingDeleteCardId?.let { cardId ->
        ConfirmDeleteDialog(
            onConfirm = {
                onDeleteCard(cardId)
                pendingDeleteCardId = null
            },
            onDismiss = { pendingDeleteCardId = null }
        )
    }

    pendingClearSecondaryCardId?.let { cardId ->
        ConfirmDeleteDialog(
            onConfirm = {
                onClearSecondaryImage(cardId)
                pendingClearSecondaryCardId = null
            },
            onDismiss = { pendingClearSecondaryCardId = null }
        )
    }

    LaunchedEffect(cards.isEmpty()) {
        if (cards.isEmpty() && isGridView) {
            isGridView = false
        }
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

    fun exportPixelatedCardPng(filePath: String, gridDim: Int) {
        if (!isValidPixelGridCode(gridDim)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                PixelatedImageHelper.exportPixelatedPngToGalleryOrUri(
                    context = context,
                    sourceFilePath = filePath,
                    gridDim = gridDim,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingPixelExport = filePath to gridDim
            pixelPngCreateDocLauncher.launch("wiggle_pixel_${formatPixelGridLabel(gridDim)}_${System.currentTimeMillis()}.png")
        }
    }

    fun exportBlurredCardPng(filePath: String, blurRadius: Float) {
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

    fun pasteImagesFromClipboard() {
        val uris = ClipboardImageHelper.extractImageUris(context)
        if (uris.isEmpty()) {
            onShowMessage(strings.clipboardNoImageMsg)
        } else {
            onImportUris(uris)
        }
    }

    val photoPickerMaxItems = remember { safeMultiPhotoPickLimit() }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = photoPickerMaxItems),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportUris(uris)
            }
        }
    )

    val fbxDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                val ext = ImageFormatUtils.resolveExtensionForUri(context.contentResolver, uri, "")
                if (ext == "fbx") {
                    onImportUris(listOf(uri))
                } else {
                    onShowMessage(strings.importFbxBtn)
                }
            }
        }
    )

    var pendingSecondaryTargetCardId by remember { mutableStateOf<String?>(null) }
    val secondaryPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = pendingSecondaryTargetCardId
            pendingSecondaryTargetCardId = null
            if (uri != null && targetId != null) {
                onSetSecondaryImage(targetId, uri)
            }
        }
    )

    val intervals = remember(strings.cardsFreeInterval, customTimerSeconds) {
        val list = mutableListOf(
            30 to "30s",
            60 to "1m",
            120 to "2m",
            300 to "5m",
            600 to "10m"
        )
        if (customTimerSeconds > 0 && list.none { it.first == customTimerSeconds }) {
            val m = customTimerSeconds / 60
            val s = customTimerSeconds % 60
            val label = when {
                m > 0 && s > 0 -> String.format(Locale.getDefault(), "%d:%02d", m, s)
                m > 0 -> "${m}m"
                else -> "${s}s"
            }
            list.add(0, customTimerSeconds to label)
        }
        list.add(0 to strings.cardsFreeInterval)
        list
    }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val isPomodoroStack = activeStack?.id == POMODORO_STACK_ID
    val isFanStack = activeStack?.id == FAN_STACK_ID

    var hiddenFanIds by remember(activeStack?.id) { mutableStateOf<Set<String>>(emptySet()) }
    var fanBlowOrderIds by remember(activeStack?.id) { mutableStateOf<List<String>>(emptyList()) }
    var isBlowing by remember(activeStack?.id) { mutableStateOf(false) }
    var blowingOutCardId by remember(activeStack?.id) { mutableStateOf<String?>(null) }
    var blowingDirection by remember(activeStack?.id) { mutableFloatStateOf(1f) }
    val displayCards = remember(cards, isFanStack, hiddenFanIds, fanBlowOrderIds) {
        if (!isFanStack) {
            cards
        } else {
            val remaining = cards.filterNot { it.id in hiddenFanIds }
            if (fanBlowOrderIds.isEmpty()) {
                remaining
            } else {
                val rank = HashMap<String, Int>(fanBlowOrderIds.size)
                fanBlowOrderIds.forEachIndexed { idx, id -> rank[id] = idx }
                remaining.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
            }
        }
    }
    val isFanWinner = isFanStack && displayCards.size == 1 && cards.size > 1
    val topCard = displayCards.firstOrNull()
    val topCardId = topCard?.id

    var localTransformCardId by remember(activeStack?.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(sessionState.transformCardId) {
        if (sessionState.transformCardId == null) {
            localTransformCardId = null
        }
    }
    val handleToggleMirror: () -> Unit = {
        localTransformCardId = topCardId
        onToggleMirror()
    }
    val handleRotateRight: () -> Unit = {
        localTransformCardId = topCardId
        onRotateRight()
    }

    val cardMatchesTransform = topCardId != null && (
        sessionState.transformCardId == topCardId ||
            (isFanStack && sessionState.transformCardId != null && localTransformCardId == topCardId)
        )
    val targetQuarterTurns = if (cardMatchesTransform) sessionState.rotationQuarterTurns else 0
    val targetMirrorSign = if (cardMatchesTransform && sessionState.isMirrored) -1f else 1f
    val targetQuarterTurnSwapped = targetQuarterTurns % 2 != 0
    val rotationAnim = remember(topCardId) { Animatable(targetQuarterTurns * 90f) }
    val mirrorAnim = remember(topCardId) { Animatable(targetMirrorSign) }
    LaunchedEffect(topCardId, targetQuarterTurns) {
        val targetDeg = targetQuarterTurns * 90f
        if (rotationAnim.value != targetDeg) {
            rotationAnim.animateTo(
                targetValue = targetDeg,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            )
        }
    }
    LaunchedEffect(topCardId, targetMirrorSign) {
        if (mirrorAnim.value != targetMirrorSign) {
            mirrorAnim.animateTo(
                targetValue = targetMirrorSign,
                animationSpec = tween(durationMillis = 180)
            )
        }
    }
    val rotationDegProvider: () -> Float = remember(rotationAnim) { { rotationAnim.value } }
    val mirrorScaleXProvider: () -> Float = remember(mirrorAnim) { { mirrorAnim.value } }
    val latestSessionState by rememberUpdatedState(sessionState)
    val remainingSecondsProvider: () -> Int = remember { { latestSessionState.remainingSeconds } }

    val activePixelDim = if (showPixelationToggle) {
        val cardDim = topCard?.pixelDim ?: 0
        when {
            isValidPixelGridCode(cardDim) -> cardDim
            onCycleCardPixelMode == null && isValidPixelGridCode(sessionState.pixelDim) -> sessionState.pixelDim
            onCycleCardPixelMode == null && isValidPixelGridCode(sessionState.pixelMode.gridDim) -> sessionState.pixelMode.gridDim
            else -> 0
        }
    } else {
        0
    }
    val handleCyclePixelMode: () -> Unit = {
        topCard?.let { cardItem ->
            if (onCycleCardPixelMode != null) {
                onCycleCardPixelMode(cardItem.id)
            } else {
                onCyclePixelMode()
            }
        }
    }
    val activeBlurRadius = if (showBlurToggle) (topCard?.blurRadius ?: 0f) else 0f
    val handleToggleBlur: () -> Unit = {
        topCard?.let { cardItem ->
            if (onToggleCardBlur != null) {
                onToggleCardBlur(cardItem.id)
            } else {
                onToggleBlur()
            }
        }
    }

    val cardIdsSignature = remember(cards) { cards.map { it.id } }
    LaunchedEffect(cardIdsSignature, isFanStack) {
        if (!isFanStack) {
            fanBlowOrderIds = emptyList()
        } else if (cards.isNotEmpty() && cards.none { it.id !in hiddenFanIds }) {
            hiddenFanIds = emptySet()
            fanBlowOrderIds = emptyList()
            isBlowing = false
            blowingOutCardId = null
        } else if (!isBlowing && fanBlowOrderIds.isNotEmpty()) {
            // Reset blow order if user shuffled/added/removed cards manually after a round
            val currentSet = cardIdsSignature.toSet()
            if (fanBlowOrderIds.toSet() != currentSet && hiddenFanIds.isEmpty()) {
                fanBlowOrderIds = emptyList()
            }
        }
    }

    LaunchedEffect(isFanStack) {
        if (isFanStack && sessionState.isRunning) {
            onToggleRunning()
        }
    }

    LaunchedEffect(isBlowing, isFanStack) {
        if (isBlowing && isFanStack) {
            val initialRemaining = cards.filterNot { it.id in hiddenFanIds }
            if (initialRemaining.size > 1) {
                val rng = Random(System.nanoTime())
                val chosenWinnerId = initialRemaining[rng.nextInt(initialRemaining.size)].id
                val orderedIds = initialRemaining
                    .filter { it.id != chosenWinnerId }
                    .map { it.id } + chosenWinnerId
                fanBlowOrderIds = orderedIds
                // Give Compose a brief beat so the winner is tucked to the bottom before top cards peel off
                delay(48L)
                var idx = 0
                while (true) {
                    val remainingIds = orderedIds.filterNot { it in hiddenFanIds }
                    if (remainingIds.size <= 1) break
                    val victimId = remainingIds.first()
                    if (victimId == chosenWinnerId) break
                    blowingDirection = if (idx % 2 == 0) 1f else -1f
                    blowingOutCardId = victimId
                    StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                    delay(245L)
                    hiddenFanIds = hiddenFanIds + victimId
                    blowingOutCardId = null
                    idx++
                    delay(55L)
                }
            }
            isBlowing = false
            blowingOutCardId = null
        }
    }

    val warmedAspectKeys = remember { HashSet<String>() }
    val warmedCoilKeys = remember { HashSet<String>() }
    val deckContentSignature = remember(displayCards) {
        displayCards.map { "${it.id}|${it.filePath}|${it.secondaryFilePath.orEmpty()}" }.toSet()
    }

    LaunchedEffect(deckContentSignature) {
        if (displayCards.isEmpty()) return@LaunchedEffect
        val loader = context.imageLoader
        val aspectPending = displayCards.take(36).filter { card ->
            !card.isYouTubeCard && !card.isFbxModel && (
                (card.filePath.isNotBlank() && card.filePath !in warmedAspectKeys) ||
                    (!card.secondaryFilePath.isNullOrBlank() && card.secondaryFilePath!! !in warmedAspectKeys)
                )
        }
        if (aspectPending.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                aspectPending.forEach { card ->
                    if (card.filePath.isNotBlank()) {
                        readAndCacheAspectRatio(card.filePath)
                        warmedAspectKeys.add(card.filePath)
                    }
                    card.secondaryFilePath?.takeIf { it.isNotBlank() }?.let { sec ->
                        readAndCacheAspectRatio(sec)
                        warmedAspectKeys.add(sec)
                    }
                }
            }
        }
        val toWarm = displayCards.take(20)
        toWarm.forEachIndexed { idx, card ->
            if (card.textCard == null && !card.isYouTubeCard && !card.isFbxModel && card.filePath.isNotBlank() && warmedCoilKeys.add(card.filePath)) {
                loader.enqueue(
                    buildReferenceCardImageRequest(
                        context = context,
                        filePath = card.filePath,
                        decodeSizePx = 960
                    )
                )
            }
            if (!card.isYouTubeCard && !card.isFbxModel) {
                card.secondaryFilePath?.takeIf { it.isNotBlank() }?.let { secPath ->
                    if (warmedCoilKeys.add(secPath)) {
                        loader.enqueue(
                            buildReferenceCardImageRequest(
                                context = context,
                                filePath = secPath,
                                decodeSizePx = 960
                            )
                        )
                    }
                }
            }
            if (idx >= 3 && idx % 4 == 3) delay(12L)
        }
        if (warmedCoilKeys.size > 160) warmedCoilKeys.clear()
        if (warmedAspectKeys.size > 320) warmedAspectKeys.clear()
    }

    LaunchedEffect(
        displayCards.take(5).map { listOf(it.filePath, it.secondaryFilePath, it.blurRadius, it.pixelDim) },
        showPixelationToggle,
        showBlurToggle,
        activePixelDim
    ) {
        val topFive = displayCards.take(5)
        val anyPixel = showPixelationToggle && (isValidPixelGridCode(activePixelDim) || topFive.any { isValidPixelGridCode(it.pixelDim) })
        val anyBlur = showBlurToggle && topFive.any { it.blurRadius > 0.5f }
        if (anyPixel || anyBlur) {
            withContext(Dispatchers.IO) {
                topFive.forEach { card ->
                    if (card.isYouTubeCard || card.isFbxModel) return@forEach
                    val cardPix = if (showPixelationToggle) {
                        if (isValidPixelGridCode(card.pixelDim)) card.pixelDim
                        else if (onCycleCardPixelMode == null && isValidPixelGridCode(activePixelDim)) activePixelDim
                        else 0
                    } else 0
                    if (isValidPixelGridCode(cardPix)) {
                        PixelatedImageHelper.loadPixelatedFromFile(card.filePath, cardPix)
                        card.secondaryFilePath?.let { PixelatedImageHelper.loadPixelatedFromFile(it, cardPix) }
                    }
                    if (showBlurToggle && card.blurRadius > 0.5f) {
                        PixelatedImageHelper.loadBlurredFromFile(card.filePath, card.blurRadius)
                        card.secondaryFilePath?.let { PixelatedImageHelper.loadBlurredFromFile(it, card.blurRadius) }
                    }
                }
            }
        }
    }

    if (showPinterestDialog) {
        PinterestImportDialog(
            isImporting = isPinterestImporting,
            progress = pinterestImportProgress,
            onDismiss = { showPinterestDialog = false },
            onConfirmImport = { url ->
                onImportPinterestBoard(url) { ok ->
                    if (ok) showPinterestDialog = false
                }
            }
        )
    }

    if (showYouTubeDialog) {
        com.example.ui.components.AddYouTubeCardDialog(
            onDismiss = { showYouTubeDialog = false },
            onAddVideo = { videoId, title ->
                onAddYouTubeCard(videoId, title)
                onShowMessage(strings.youtubeCardAddedMsg)
            }
        )
    }

    if (showLibrarySheet) {
        ReferenceLibrarySheet(
            stacks = stacks,
            activeStackId = activeStack?.id.orEmpty(),
            importedFonts = importedFonts,
            onSelectStack = { stackId ->
                onSelectStack(stackId)
                showLibrarySheet = false
            },
            onCreateStack = onCreateStack,
            onRenameStack = onRenameStack,
            onDuplicateStack = onDuplicateStack,
            onDeleteStack = onDeleteStack,
            onSendStackToBoard = {
                onSendStackToBoard()
                showLibrarySheet = false
            },
            onDismiss = { showLibrarySheet = false }
        )
    }

    if (showAddTextChooserDialog) {
        AddReferenceTextCardChooserDialog(
            existingCount = existingTextCardPool.size,
            onCreateNew = {
                showAddTextChooserDialog = false
                editingTextCardTarget = null
                creatingTextCard = true
            },
            onPickExisting = {
                showAddTextChooserDialog = false
                showExistingTextPickerDialog = true
            },
            onDismiss = { showAddTextChooserDialog = false }
        )
    }

    if (showExistingTextPickerDialog) {
        ExistingTextCardPickerDialog(
            availableCards = existingTextCardPool,
            importedFonts = importedFonts,
            onConfirmSelection = { picked ->
                showExistingTextPickerDialog = false
                if (picked.isNotEmpty()) {
                    onImportExistingTextCards(picked)
                }
            },
            onCreateNewInstead = {
                showExistingTextPickerDialog = false
                editingTextCardTarget = null
                creatingTextCard = true
            },
            onDismiss = { showExistingTextPickerDialog = false }
        )
    }

    if (creatingTextCard || editingTextCardTarget != null) {
        val editingCard = editingTextCardTarget
        TextCardEditorSheet(
            initialCard = editingCard?.textCard,
            importedFonts = importedFonts,
            cardAspectRatio = editingCard?.textCard?.aspectRatio ?: 1f,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = stacks,
            boards = boards,
            onImportFontClick = onImportCustomFont,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onImportBackgroundImage = onImportTextBgImage,
            onImportBackgroundFromFile = onImportTextBgFromFile,
            onExportPng = onExportTextCardPng,
            onDismiss = {
                creatingTextCard = false
                editingTextCardTarget = null
            },
            onSave = { savedTextCard ->
                scope.launch {
                    val tempFile = withContext(Dispatchers.IO) {
                        val bmp = TextCardPngExporter.renderCardBitmap(
                            context = context,
                            card = savedTextCard,
                            importedFonts = importedFonts
                        )
                        val out = File(context.cacheDir, "reftxt_${System.currentTimeMillis()}.png")
                        out.outputStream().use { stream ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                        }
                        bmp.recycle()
                        out.absolutePath
                    }
                    if (editingCard != null) {
                        onUpdateTextCard(editingCard.id, savedTextCard, tempFile)
                    } else {
                        onAddTextCard(savedTextCard, tempFile)
                    }
                    creatingTextCard = false
                    editingTextCardTarget = null
                }
            }
        )
    }

    val dualModeOverrides = remember { mutableStateMapOf<String, Int>() }
    LaunchedEffect(cards) {
        cards.forEach { cardItem ->
            if (dualModeOverrides[cardItem.id] == cardItem.dualViewMode) {
                dualModeOverrides.remove(cardItem.id)
            }
        }
    }
    val resolveCardDualMode: (ReferenceCard?) -> Int = { cardItem ->
        if (cardItem == null || cardItem.secondaryFilePath.isNullOrBlank()) 0
        else (dualModeOverrides[cardItem.id] ?: cardItem.dualViewMode).coerceIn(0, 2)
    }
    val doubleDisplayMode = resolveCardDualMode(topCard)
    val effectiveDoubleMode = if (enableDoubleReferenceCards && !topCard?.secondaryFilePath.isNullOrBlank()) {
        doubleDisplayMode.coerceIn(0, 2)
    } else {
        0
    }
    val selectDoubleDisplayModeForTop: (Int) -> Unit = { nextMode ->
        topCard?.let { cardItem ->
            val clamped = nextMode.coerceIn(0, 2)
            dualModeOverrides[cardItem.id] = clamped
            onSetCardDualViewMode(cardItem.id, clamped)
        }
    }
    val activeTopExportPath = remember(topCard?.filePath, topCard?.secondaryFilePath, effectiveDoubleMode) {
        if (effectiveDoubleMode == 1 && !topCard?.secondaryFilePath.isNullOrBlank()) {
            topCard?.secondaryFilePath.orEmpty()
        } else {
            topCard?.filePath.orEmpty()
        }
    }
    val isTopYouTube = topCard?.isYouTubeCard == true
    val isTopFbx = topCard?.isFbxModel == true
    val topYouTubeTitle = topCard?.label?.trim().orEmpty().ifBlank { strings.youtubeVideoBadge }
    var playingYouTubeCardId by remember { mutableStateOf<String?>(null) }
    var fbxOrbitModeCardId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(topCard?.id, showFullscreen, displayCards.size) {
        if (showFullscreen || displayCards.isEmpty() || topCard?.id != playingYouTubeCardId) {
            playingYouTubeCardId = null
        }
        if (showFullscreen || displayCards.isEmpty() || topCard?.id != fbxOrbitModeCardId) {
            fbxOrbitModeCardId = null
        }
    }
    val isTopYouTubePlaying = isTopYouTube && playingYouTubeCardId == topCard?.id
    val openTopYouTubeExternal: () -> Unit = {
        val vid = topCard?.youtubeVideoId.orEmpty()
        if (YouTubeUrlParser.isValidVideoId(vid)) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(YouTubeUrlParser.watchUrl(vid))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    if (isGridView && cards.isNotEmpty()) {
        ReferenceCardsOrganizerOverlay(
            stackId = activeStack?.id ?: "default_stack",
            stackName = activeStack?.localizedName(strings) ?: strings.cardsTitle,
            cards = cards,
            importedFonts = importedFonts,
            onSelectCardToTop = { selectedIdx, ordered ->
                if (selectedIdx in ordered.indices && selectedIdx > 0) {
                    val rotated = ordered.drop(selectedIdx) + ordered.take(selectedIdx)
                    onReorderCardsById(rotated.map { it.id })
                }
            },
            onReorderCardsById = onReorderCardsById,
            onDeleteCard = onDeleteCard,
            onSendCardToBoard = onSendCardToBoard,
            onAddImages = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onAddTextCard = {
                editingTextCardTarget = null
                showAddTextChooserDialog = true
            },
            onDismiss = { isGridView = false }
        )
    }

    if (showFullscreen && topCard != null) {
        val fullscreenFormattedTime = remember(
            sessionState.remainingSeconds,
            sessionState.intervalSeconds,
            strings.cardsFreeInterval
        ) {
            formatReferenceTimerText(
                remainingSeconds = sessionState.remainingSeconds,
                intervalSeconds = sessionState.intervalSeconds,
                freeIntervalLabel = strings.cardsFreeInterval
            )
        }
        FullscreenReferenceDialog(
            visible = true,
            card = topCard,
            importedFonts = importedFonts,
            formattedTime = fullscreenFormattedTime,
            timerFontFamily = timerFontFamily,
            sessionState = sessionState,
            showTimer = !isFanStack && !hideTimer,
            pixelDim = activePixelDim,
            blurRadius = activeBlurRadius,
            showPixelationToggle = showPixelationToggle,
            showBlurToggle = showBlurToggle,
            hideFilterSavePngButtons = hideFilterSavePngButtons,
            enableDoubleReferenceCards = enableDoubleReferenceCards,
            doubleDisplayMode = effectiveDoubleMode,
            onSelectDoubleDisplayMode = selectDoubleDisplayModeForTop,
            onPickSecondaryImage = {
                topCard?.let {
                    pendingSecondaryTargetCardId = it.id
                    secondaryPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            },
            onClearSecondaryImage = {
                topCard?.let { pendingClearSecondaryCardId = it.id }
            },
            rotationDeg = rotationAnim.value,
            mirrorScaleX = mirrorAnim.value,
            grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
            hasMultipleCards = cards.size > 1,
            onDismiss = { showFullscreen = false },
            onToggleMirror = handleToggleMirror,
            onRotateRight = handleRotateRight,
            onToggleGrayscale = onToggleGrayscale,
            onCyclePixelMode = handleCyclePixelMode,
            onToggleBlur = handleToggleBlur,
            onExportPixelPng = {
                if (activeTopExportPath.isNotBlank() && isValidPixelGridCode(activePixelDim)) {
                    exportPixelatedCardPng(activeTopExportPath, activePixelDim)
                }
            },
            onExportBlurPng = {
                if (activeTopExportPath.isNotBlank() && activeBlurRadius > 0.5f) {
                    exportBlurredCardPng(activeTopExportPath, activeBlurRadius)
                }
            },
            onSendTextCardToTextTab = onSendTextCardToTextTab,
            onToggleRunning = onToggleRunning,
            onPreviousCard = onPreviousCard,
            onNextCard = onNextCard
        )
    }

    val stackSubtitle = remember(cards.size, sessionState.completedInSession, activeStack?.id, activeStack?.name, strings) {
        val stackName = activeStack?.localizedName(strings)?.takeIf { it.isNotBlank() }
        val base = if (cards.isEmpty()) {
            strings.cardsEmptySubtitle
        } else {
            val cardWord = if (cards.size == 1) strings.cardsCardSingular else strings.cardsCardPlural
            "${cards.size} $cardWord · ${sessionState.completedInSession} ${strings.cardsCompletedWord}"
        }
        if (stackName != null) "$stackName · $base" else base
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        // Account for immersive fullscreen (hidden status/nav bars expand maxHeight beyond 460dp on phones)
        val isCompactLandscape = maxWidth > maxHeight && (maxHeight < 620.dp || maxWidth >= maxHeight * 1.18f)
        val isSquareOrShort = abs(maxWidth.value - maxHeight.value) < 160f || maxHeight < 620.dp

        if (isCompactLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    ReferenceCardStackArea(
                        cards = displayCards,
                        importedFonts = importedFonts,
                        rotationDegProvider = rotationDegProvider,
                        mirrorScaleXProvider = mirrorScaleXProvider,
                        quarterTurnSwapped = targetQuarterTurnSwapped,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        showPixelationToggle = showPixelationToggle,
                        usePerCardPixelDim = onCycleCardPixelMode != null,
                        showBlurToggle = showBlurToggle,
                        isCompact = true,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = effectiveDoubleMode,
                        showBlackMargin = showReferenceBlackMargin,
                        showOverlays = showCardOverlays,
                        onToggleOverlays = { showCardOverlays = !showCardOverlays },
                        playingYouTubeCardId = playingYouTubeCardId,
                        onSetYouTubePlaying = { cardId, playing ->
                            playingYouTubeCardId = if (playing) cardId else null
                        },
                        fbxOrbitModeCardId = fbxOrbitModeCardId,
                        onSetFbxOrbitMode = { cardId, active ->
                            fbxOrbitModeCardId = if (active) cardId else null
                        },
                        isPomodoroMode = isPomodoroStack,
                        isFanMode = isFanStack,
                        isBlowing = isBlowing,
                        isFanWinner = isFanWinner,
                        blowingOutCardId = blowingOutCardId,
                        blowingDirection = blowingDirection,
                        intervalSeconds = sessionState.intervalSeconds,
                        remainingSecondsProvider = remainingSecondsProvider,
                        isTimerRunning = sessionState.isRunning,
                        timerFontFamily = timerFontFamily,
                        onToggleRunning = onToggleRunning,
                        onSelectDoubleDisplayMode = selectDoubleDisplayModeForTop,
                        onSavePaneFraming = onSavePaneFraming,
                        onPickSecondaryImage = {
                            topCard?.let {
                                pendingSecondaryTargetCardId = it.id
                                secondaryPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onClearSecondaryImage = { topCard?.let { pendingClearSecondaryCardId = it.id } },
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPasteFromClipboard = ::pasteImagesFromClipboard,
                        showFbxImport = showFbxImport,
                        onLaunchImportFbx = {
                            fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        onLaunchCreateTextCard = {
                            editingTextCardTarget = null
                            showAddTextChooserDialog = true
                        },
                        onEditTextCard = { target ->
                            creatingTextCard = false
                            editingTextCardTarget = target
                        },
                        onSendTextCardToTextTab = onSendTextCardToTextTab,
                        onNextCard = onNextCard,
                        onOpenFullscreen = {
                            playingYouTubeCardId = null
                            showFullscreen = true
                        },
                        onDeleteCard = { cardId -> pendingDeleteCardId = cardId }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.cardsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stackSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { showLibrarySheet = true },
                                modifier = Modifier.size(40.dp).testTag("open_ref_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = strings.cardsLibraryTitle
                                )
                            }
                            if (cards.isNotEmpty()) {
                                FilledTonalIconButton(
                                    onClick = { isGridView = true },
                                    modifier = Modifier.size(40.dp).testTag("ref_toggle_organizer_grid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = strings.dragReorderHint
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    showAddTextChooserDialog = true
                                },
                                modifier = Modifier.size(40.dp).testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { showYouTubeDialog = true },
                                modifier = Modifier.size(40.dp).testTag("ref_youtube_add_button")
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.SmartDisplay,
                                    contentDescription = strings.youtubeAddDialogTitle
                                )
                            }
                            if (showFbxImport) {
                                FilledTonalIconButton(
                                    onClick = {
                                        fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    },
                                    modifier = Modifier.size(40.dp).testTag("ref_fbx_import_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = strings.importFbxBtn
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.size(40.dp).testTag("ref_pinterest_import_button")
                            ) {
                                PinterestLogoIcon(
                                    contentDescription = strings.pinterestImportTitle,
                                    size = 20.dp
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { pasteImagesFromClipboard() },
                                modifier = Modifier.size(40.dp).testTag("ref_paste_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.clipboardPasteImageBtn
                                )
                            }
                            FilledIconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(40.dp).testTag("import_references_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.cardsImportShort
                                )
                            }
                        }
                    }

                    if (isFanStack && cards.isNotEmpty()) {
                        FanModeControlsBar(
                            remainingCount = displayCards.size,
                            totalCount = cards.size,
                            isBlowing = isBlowing,
                            canReset = hiddenFanIds.isNotEmpty() && !isBlowing,
                            onBlow = { if (displayCards.size > 1 && !isBlowing) isBlowing = true },
                            onReset = {
                                hiddenFanIds = emptySet()
                                fanBlowOrderIds = emptyList()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (isTopYouTube && topCard != null) {
                        ReferenceYouTubeControlBar(
                            title = topYouTubeTitle,
                            isPlaying = isTopYouTubePlaying,
                            onTogglePlay = {
                                playingYouTubeCardId = if (isTopYouTubePlaying) null else topCard.id
                            },
                            onOpenFullscreen = {
                                playingYouTubeCardId = null
                                showFullscreen = true
                            },
                            onOpenExternal = openTopYouTubeExternal,
                            onDelete = { pendingDeleteCardId = topCard.id },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (!isFanStack && !hideTimer) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(intervals.size) { idx ->
                                val (secs, label) = intervals[idx]
                                FilterChip(
                                    selected = sessionState.intervalSeconds == secs,
                                    onClick = { onSelectInterval(secs) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        if ((displayCards.isNotEmpty() || isPomodoroStack) && sessionState.intervalSeconds > 0) {
                            ReferenceTimerBanner(
                                remainingSecondsProvider = remainingSecondsProvider,
                                intervalSeconds = sessionState.intervalSeconds,
                                isRunning = sessionState.isRunning,
                                timerFontFamily = timerFontFamily,
                                compact = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (displayCards.isNotEmpty()) {
                        if (!isTopYouTube && !isTopFbx) {
                            ReferenceTransformDock(
                                isMirrored = sessionState.isMirrored,
                                grayscaleMode = sessionState.grayscaleMode,
                                pixelDim = activePixelDim,
                                blurRadius = activeBlurRadius,
                                showPixelationToggle = showPixelationToggle,
                                showBlurToggle = showBlurToggle,
                                hideFilterSavePngButtons = hideFilterSavePngButtons,
                                onToggleMirror = handleToggleMirror,
                                onRotateRight = handleRotateRight,
                                onToggleGrayscale = onToggleGrayscale,
                                onCyclePixelMode = handleCyclePixelMode,
                                onToggleBlur = handleToggleBlur,
                                onExportPixelPng = {
                                    if (activeTopExportPath.isNotBlank() && isValidPixelGridCode(activePixelDim)) {
                                        exportPixelatedCardPng(activeTopExportPath, activePixelDim)
                                    }
                                },
                                onExportBlurPng = {
                                    if (activeTopExportPath.isNotBlank() && activeBlurRadius > 0.5f) {
                                        exportBlurredCardPng(activeTopExportPath, activeBlurRadius)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ReferencePlaybackDock(
                            cardCount = displayCards.size,
                            intervalSeconds = sessionState.intervalSeconds,
                            isRunning = sessionState.isRunning,
                            showPlayButton = !isFanStack && !hideTimer && !isTopYouTube,
                            onPreviousCard = onPreviousCard,
                            onToggleRunning = onToggleRunning,
                            onShuffleCards = onShuffleCards,
                            onNextCard = onNextCard,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            val hPad = if (isSquareOrShort) 14.dp else 20.dp
            val headerVPad = if (isSquareOrShort) 6.dp else 12.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (isSquareOrShort) 6.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (this@BoxWithConstraints.maxWidth >= 560.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .padding(horizontal = hPad, vertical = headerVPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = strings.cardsTitle,
                                style = if (isSquareOrShort) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stackSubtitle,
                                style = if (isSquareOrShort) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { showLibrarySheet = true },
                                modifier = Modifier.testTag("open_ref_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = strings.cardsLibraryTitle
                                )
                            }

                            if (cards.isNotEmpty()) {
                                FilledTonalIconButton(
                                    onClick = { isGridView = true },
                                    modifier = Modifier.testTag("ref_toggle_organizer_grid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = strings.dragReorderHint
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    showAddTextChooserDialog = true
                                },
                                modifier = Modifier.testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { showYouTubeDialog = true },
                                modifier = Modifier.testTag("ref_youtube_add_button")
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.SmartDisplay,
                                    contentDescription = strings.youtubeAddDialogTitle
                                )
                            }

                            if (showFbxImport) {
                                FilledTonalIconButton(
                                    onClick = {
                                        fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    },
                                    modifier = Modifier.testTag("ref_fbx_import_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = strings.importFbxBtn
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.testTag("ref_pinterest_import_button")
                            ) {
                                PinterestLogoIcon(
                                    contentDescription = strings.pinterestImportTitle,
                                    size = 20.dp
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { pasteImagesFromClipboard() },
                                modifier = Modifier.testTag("ref_paste_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.clipboardPasteImageBtn
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("import_references_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.cardsImportShort
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .padding(horizontal = hPad, vertical = headerVPad),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.cardsTitle,
                                style = if (isSquareOrShort) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stackSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { showLibrarySheet = true },
                                modifier = Modifier.size(42.dp).testTag("open_ref_library_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = strings.cardsLibraryTitle
                                )
                            }

                            if (cards.isNotEmpty()) {
                                FilledTonalIconButton(
                                    onClick = { isGridView = true },
                                    modifier = Modifier.size(42.dp).testTag("ref_toggle_organizer_grid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = strings.dragReorderHint
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    showAddTextChooserDialog = true
                                },
                                modifier = Modifier.size(42.dp).testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { showYouTubeDialog = true },
                                modifier = Modifier.size(42.dp).testTag("ref_youtube_add_button")
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.SmartDisplay,
                                    contentDescription = strings.youtubeAddDialogTitle
                                )
                            }

                            if (showFbxImport) {
                                FilledTonalIconButton(
                                    onClick = {
                                        fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    },
                                    modifier = Modifier.size(42.dp).testTag("ref_fbx_import_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = strings.importFbxBtn
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.size(42.dp).testTag("ref_pinterest_import_button")
                            ) {
                                PinterestLogoIcon(
                                    contentDescription = strings.pinterestImportTitle,
                                    size = 20.dp
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { pasteImagesFromClipboard() },
                                modifier = Modifier.size(42.dp).testTag("ref_paste_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = strings.clipboardPasteImageBtn
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(42.dp).testTag("import_references_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.cardsImportShort
                                )
                            }
                        }
                    }
                }

                if (isTopYouTube && topCard != null) {
                    Spacer(Modifier.height(6.dp))
                    ReferenceYouTubeControlBar(
                        title = topYouTubeTitle,
                        isPlaying = isTopYouTubePlaying,
                        onTogglePlay = {
                            playingYouTubeCardId = if (isTopYouTubePlaying) null else topCard.id
                        },
                        onOpenFullscreen = {
                            playingYouTubeCardId = null
                            showFullscreen = true
                        },
                        onOpenExternal = openTopYouTubeExternal,
                        onDelete = { pendingDeleteCardId = topCard.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp)
                    )
                } else if (!isFanStack && !hideTimer) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                    ) {
                        items(intervals.size) { idx ->
                            val (secs, label) = intervals[idx]
                            FilterChip(
                                selected = sessionState.intervalSeconds == secs,
                                onClick = { onSelectInterval(secs) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (isFanStack && cards.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FanModeControlsBar(
                        remainingCount = displayCards.size,
                        totalCount = cards.size,
                        isBlowing = isBlowing,
                        canReset = hiddenFanIds.isNotEmpty() && !isBlowing,
                        onBlow = { if (displayCards.size > 1 && !isBlowing) isBlowing = true },
                        onReset = {
                            hiddenFanIds = emptySet()
                            fanBlowOrderIds = emptyList()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = hPad)
                    )
                }

                if (!isTopYouTube && !isFanStack && !hideTimer && (displayCards.isNotEmpty() || isPomodoroStack) && sessionState.intervalSeconds > 0) {
                    Spacer(Modifier.height(8.dp))
                    ReferenceTimerBanner(
                        remainingSecondsProvider = remainingSecondsProvider,
                        intervalSeconds = sessionState.intervalSeconds,
                        isRunning = sessionState.isRunning,
                        timerFontFamily = timerFontFamily,
                        compact = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ReferenceCardStackArea(
                        cards = displayCards,
                        importedFonts = importedFonts,
                        rotationDegProvider = rotationDegProvider,
                        mirrorScaleXProvider = mirrorScaleXProvider,
                        quarterTurnSwapped = targetQuarterTurnSwapped,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        showPixelationToggle = showPixelationToggle,
                        usePerCardPixelDim = onCycleCardPixelMode != null,
                        showBlurToggle = showBlurToggle,
                        isCompact = isSquareOrShort,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = effectiveDoubleMode,
                        showBlackMargin = showReferenceBlackMargin,
                        showOverlays = showCardOverlays,
                        onToggleOverlays = { showCardOverlays = !showCardOverlays },
                        playingYouTubeCardId = playingYouTubeCardId,
                        onSetYouTubePlaying = { cardId, playing ->
                            playingYouTubeCardId = if (playing) cardId else null
                        },
                        fbxOrbitModeCardId = fbxOrbitModeCardId,
                        onSetFbxOrbitMode = { cardId, active ->
                            fbxOrbitModeCardId = if (active) cardId else null
                        },
                        isPomodoroMode = isPomodoroStack,
                        isFanMode = isFanStack,
                        isBlowing = isBlowing,
                        isFanWinner = isFanWinner,
                        blowingOutCardId = blowingOutCardId,
                        blowingDirection = blowingDirection,
                        intervalSeconds = sessionState.intervalSeconds,
                        remainingSecondsProvider = remainingSecondsProvider,
                        isTimerRunning = sessionState.isRunning,
                        timerFontFamily = timerFontFamily,
                        onToggleRunning = onToggleRunning,
                        onSelectDoubleDisplayMode = selectDoubleDisplayModeForTop,
                        onSavePaneFraming = onSavePaneFraming,
                        onPickSecondaryImage = {
                            topCard?.let {
                                pendingSecondaryTargetCardId = it.id
                                secondaryPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onClearSecondaryImage = { topCard?.let { pendingClearSecondaryCardId = it.id } },
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPasteFromClipboard = ::pasteImagesFromClipboard,
                        showFbxImport = showFbxImport,
                        onLaunchImportFbx = {
                            fbxDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        onLaunchCreateTextCard = {
                            editingTextCardTarget = null
                            showAddTextChooserDialog = true
                        },
                        onEditTextCard = { target ->
                            creatingTextCard = false
                            editingTextCardTarget = target
                        },
                        onSendTextCardToTextTab = onSendTextCardToTextTab,
                        onNextCard = onNextCard,
                        onOpenFullscreen = {
                            playingYouTubeCardId = null
                            showFullscreen = true
                        },
                        onDeleteCard = { cardId -> pendingDeleteCardId = cardId }
                    )
                }

                if (displayCards.isNotEmpty()) {
                    Spacer(Modifier.height(if (isSquareOrShort) 6.dp else 10.dp))

                    if (!isTopYouTube && !isTopFbx) {
                        ReferenceTransformDock(
                            isMirrored = sessionState.isMirrored,
                            grayscaleMode = sessionState.grayscaleMode,
                            pixelDim = activePixelDim,
                            blurRadius = activeBlurRadius,
                            showPixelationToggle = showPixelationToggle,
                            showBlurToggle = showBlurToggle,
                            hideFilterSavePngButtons = hideFilterSavePngButtons,
                            onToggleMirror = handleToggleMirror,
                            onRotateRight = handleRotateRight,
                            onToggleGrayscale = onToggleGrayscale,
                            onCyclePixelMode = handleCyclePixelMode,
                            onToggleBlur = handleToggleBlur,
                            onExportPixelPng = {
                                if (activeTopExportPath.isNotBlank() && isValidPixelGridCode(activePixelDim)) {
                                    exportPixelatedCardPng(activeTopExportPath, activePixelDim)
                                }
                            },
                            onExportBlurPng = {
                                if (activeTopExportPath.isNotBlank() && activeBlurRadius > 0.5f) {
                                    exportBlurredCardPng(activeTopExportPath, activeBlurRadius)
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = hPad)
                                .widthIn(max = 520.dp)
                        )

                        Spacer(Modifier.height(if (isSquareOrShort) 6.dp else 8.dp))
                    }

                    ReferencePlaybackDock(
                        cardCount = displayCards.size,
                        intervalSeconds = sessionState.intervalSeconds,
                        isRunning = sessionState.isRunning,
                        showPlayButton = !isFanStack && !hideTimer && !isTopYouTube,
                        onPreviousCard = onPreviousCard,
                        onToggleRunning = onToggleRunning,
                        onShuffleCards = onShuffleCards,
                        onNextCard = onNextCard,
                        modifier = Modifier
                            .padding(horizontal = hPad)
                            .widthIn(max = 520.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceYouTubeControlBar(
    title: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onOpenExternal: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("ref_youtube_title_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SmartDisplay,
                    contentDescription = strings.youtubeVideoBadge,
                    tint = Color(0xFFFF2B2B),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onTogglePlay,
                    colors = if (isPlaying) {
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        IconButtonDefaults.filledTonalIconButtonColors()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("ref_youtube_external_play_toggle")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) strings.closeBtn else strings.youtubePlayDesc
                    )
                }
                FilledTonalIconButton(
                    onClick = onOpenFullscreen,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("ref_youtube_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = strings.cardsFullscreenDesc
                    )
                }
                FilledTonalIconButton(
                    onClick = onOpenExternal,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("ref_youtube_external_open_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = strings.youtubeOpenExternalDesc
                    )
                }
                FilledTonalIconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("ref_youtube_external_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.cardsDeleteDesc
                    )
                }
            }
        }
    }
}

private fun formatReferenceTimerText(
    remainingSeconds: Int,
    intervalSeconds: Int,
    freeIntervalLabel: String
): String {
    if (intervalSeconds <= 0) return freeIntervalLabel
    val m = remainingSeconds / 60
    val s = remainingSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", m, s)
}

@Composable
private fun ReferenceTimerBanner(
    remainingSecondsProvider: () -> Int,
    intervalSeconds: Int,
    isRunning: Boolean,
    timerFontFamily: FontFamily,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val remaining = remainingSecondsProvider()
    val formatted = formatReferenceTimerText(remaining, intervalSeconds, strings.cardsFreeInterval)
    val rawProgress = if (intervalSeconds <= 0) {
        0f
    } else {
        (remaining.toFloat() / intervalSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 300),
        label = "refTimerProgress"
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isRunning) strings.cardsPracticingBadge else strings.cardsTimerBadge,
                style = MaterialTheme.typography.labelSmall,
                color = if (isRunning) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = formatted,
                fontFamily = timerFontFamily,
                style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                fontSize = if (compact) 26.sp else 33.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(if (compact) 3.dp else 4.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

@Composable
private fun PomodoroLiquidWaveOverlay(
    intervalSeconds: Int,
    remainingSecondsProvider: () -> Int,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val waveColor = MaterialTheme.colorScheme.primary
    val secondaryWaveColor = MaterialTheme.colorScheme.secondary
    val remaining = remainingSecondsProvider()
    val targetFill = if (intervalSeconds > 0) {
        (1f - (remaining.toFloat() / intervalSeconds.toFloat()).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = tween(durationMillis = 300),
        label = "pomodoroWaveFill"
    )
    val phase = if (isRunning) {
        val infiniteTransition = rememberInfiniteTransition(label = "pomodoroLiquidWave")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI.toFloat()),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        ).value
    } else {
        0f
    }
    val effectiveFill = if (isRunning) animatedFill.coerceIn(0.05f, 1f) else animatedFill.coerceIn(0f, 1f)
    val backPath = remember { Path() }
    val frontPath = remember { Path() }
    val crestPath = remember { Path() }

    Canvas(modifier = modifier) {
        if (effectiveFill <= 0.005f || size.width <= 0f || size.height <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val baseY = h * (1f - effectiveFill)
        val amp = (6.dp.toPx()).coerceAtMost(h * 0.045f) * if (effectiveFill >= 0.985f) 0.25f else 1f
        val step = (w / 32f).coerceAtLeast(6f)

        backPath.reset()
        backPath.moveTo(0f, h)
        var x = 0f
        while (x <= w + step) {
            val clampedX = x.coerceAtMost(w)
            val y = (baseY + sin((clampedX / w) * 2.2f * PI.toFloat() - phase * 0.85f + 1.2f) * amp * 0.85f)
                .coerceIn(0f, h)
            backPath.lineTo(clampedX, y)
            x += step
        }
        backPath.lineTo(w, h)
        backPath.close()
        drawPath(path = backPath, color = secondaryWaveColor.copy(alpha = 0.16f))

        frontPath.reset()
        crestPath.reset()
        frontPath.moveTo(0f, h)
        x = 0f
        var startedCrest = false
        while (x <= w + step) {
            val clampedX = x.coerceAtMost(w)
            val y = (baseY + sin((clampedX / w) * 2.5f * PI.toFloat() + phase) * amp)
                .coerceIn(0f, h)
            frontPath.lineTo(clampedX, y)
            if (!startedCrest) {
                crestPath.moveTo(clampedX, y)
                startedCrest = true
            } else {
                crestPath.lineTo(clampedX, y)
            }
            x += step
        }
        frontPath.lineTo(w, h)
        frontPath.close()
        drawPath(path = frontPath, color = waveColor.copy(alpha = 0.24f))
        drawPath(
            path = crestPath,
            color = waveColor.copy(alpha = 0.58f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun FanModeControlsBar(
    remainingCount: Int,
    totalCount: Int,
    isBlowing: Boolean,
    canReset: Boolean,
    onBlow: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Air,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$remainingCount / $totalCount ${strings.fanRemainingLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canReset) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("fan_reset_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.fanResetBtn, maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = onBlow,
                    enabled = !isBlowing && remainingCount > 1,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("fan_blow_button")
                ) {
                    Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.fanBlowBtn, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun FanWindStreaksOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val windColor = MaterialTheme.colorScheme.primary
    val infiniteTransition = rememberInfiniteTransition(label = "fanWindOverlay")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "windPhase"
    )
    val windPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        for (i in 0..5) {
            val yFrac = 0.16f + i * 0.135f
            val baseY = h * yFrac
            val xOffset = ((progress + i * 0.21f) % 1f) * (w + 140.dp.toPx()) - 70.dp.toPx()
            val streakLen = (68 + (i % 3) * 26).dp.toPx()
            windPath.reset()
            windPath.moveTo(xOffset - streakLen, baseY)
            windPath.quadraticTo(
                xOffset - streakLen * 0.45f,
                baseY - 14.dp.toPx(),
                xOffset,
                baseY + 4.dp.toPx()
            )
            drawPath(
                path = windPath,
                color = windColor.copy(alpha = 0.42f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun PomodoroEmptyTimerClock(
    remainingSecondsProvider: () -> Int,
    intervalSeconds: Int,
    timerFontFamily: FontFamily,
    isCompact: Boolean
) {
    val strings = LocalStudioStrings.current
    val text = formatReferenceTimerText(
        remainingSeconds = remainingSecondsProvider(),
        intervalSeconds = intervalSeconds,
        freeIntervalLabel = strings.cardsFreeInterval
    )
    Text(
        text = text.ifBlank { strings.cardsFreeInterval },
        fontFamily = timerFontFamily,
        style = MaterialTheme.typography.displaySmall,
        fontSize = if (isCompact) 36.sp else 44.sp,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun ReferenceCardStackArea(
    cards: List<ReferenceCard>,
    importedFonts: List<ImportedFontItem>,
    rotationDegProvider: () -> Float,
    mirrorScaleXProvider: () -> Float,
    quarterTurnSwapped: Boolean,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    showPixelationToggle: Boolean = true,
    usePerCardPixelDim: Boolean = true,
    showBlurToggle: Boolean = false,
    isCompact: Boolean,
    enableDoubleReferenceCards: Boolean,
    doubleDisplayMode: Int,
    showBlackMargin: Boolean,
    showOverlays: Boolean,
    onToggleOverlays: () -> Unit,
    playingYouTubeCardId: String? = null,
    onSetYouTubePlaying: (String, Boolean) -> Unit = { _, _ -> },
    fbxOrbitModeCardId: String? = null,
    onSetFbxOrbitMode: (String, Boolean) -> Unit = { _, _ -> },
    isPomodoroMode: Boolean = false,
    isFanMode: Boolean = false,
    isBlowing: Boolean = false,
    isFanWinner: Boolean = false,
    blowingOutCardId: String? = null,
    blowingDirection: Float = 1f,
    intervalSeconds: Int = 0,
    remainingSecondsProvider: () -> Int = { 0 },
    isTimerRunning: Boolean = false,
    timerFontFamily: FontFamily = AppFontChoice.RAPIDARROWS.fontFamily,
    onToggleRunning: () -> Unit = {},
    onSelectDoubleDisplayMode: (Int) -> Unit,
    onSavePaneFraming: (cardId: String, isSecondary: Boolean, zoom: Float, panFracX: Float, panFracY: Float, cropFill: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onPickSecondaryImage: () -> Unit,
    onClearSecondaryImage: () -> Unit,
    onLaunchImport: () -> Unit,
    onPasteFromClipboard: () -> Unit = {},
    showFbxImport: Boolean = false,
    onLaunchImportFbx: () -> Unit = {},
    onLaunchCreateTextCard: () -> Unit,
    onEditTextCard: (ReferenceCard) -> Unit,
    onSendTextCardToTextTab: (TextCardItem) -> Unit = {},
    onNextCard: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDeleteCard: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val hasTimerInterval = intervalSeconds > 0
    if (cards.isEmpty() && isPomodoroMode) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isCompact) Modifier.fillMaxHeight() else Modifier.height(340.dp)),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                if (hasTimerInterval) {
                    PomodoroLiquidWaveOverlay(
                        intervalSeconds = intervalSeconds,
                        remainingSecondsProvider = remainingSecondsProvider,
                        isRunning = isTimerRunning,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isCompact) 16.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isTimerRunning) strings.cardsPracticingBadge else strings.cardsTimerBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    PomodoroEmptyTimerClock(
                        remainingSecondsProvider = remainingSecondsProvider,
                        intervalSeconds = intervalSeconds,
                        timerFontFamily = timerFontFamily,
                        isCompact = isCompact
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.pomodoroEmptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 280.dp)
                    )
                    Spacer(Modifier.height(if (isCompact) 10.dp else 16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = onToggleRunning,
                            enabled = hasTimerInterval,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("pomodoro_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isTimerRunning) strings.cardsPauseDesc else strings.cardsPlayDesc
                            )
                        }
                        OutlinedButton(
                            onClick = onLaunchImport,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("empty_import_references_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.cardsImportShort)
                        }
                    }
                }
            }
        }
    } else if (cards.isEmpty()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isCompact) Modifier.fillMaxHeight() else Modifier.height(340.dp)),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isCompact) 18.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(if (isCompact) 48.dp else 64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFanMode) Icons.Rounded.Air else Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 22.dp else 28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(if (isCompact) 10.dp else 16.dp))
                Text(
                    text = if (isFanMode) strings.fanBlowBtn else strings.cardsEmptyTitle,
                    style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                if (!isCompact) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isFanMode) strings.fanEmptyHint else strings.cardsEmptyDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(if (isCompact) 12.dp else 20.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onLaunchImport,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_import_references_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.cardsImportBtn, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onPasteFromClipboard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_paste_references_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.clipboardPasteImageBtn, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onLaunchCreateTextCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_create_text_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.createTextCardBtn, maxLines = 1, softWrap = false)
                    }
                    if (showFbxImport) {
                        OutlinedButton(
                            onClick = onLaunchImportFbx,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("empty_import_fbx_button")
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
                }
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val visibleCards = cards.take(3).reversed()
            visibleCards.forEach { card ->
                val depthIndex = cards.indexOf(card)
                val layerZ = if (isFanMode && blowingOutCardId == card.id) 10f else (3 - depthIndex).toFloat()
                key(card.id) {
                    val isFbxOrbit = card.isFbxModel && fbxOrbitModeCardId == card.id
                    val cardDualMode = if (depthIndex == 0) {
                        doubleDisplayMode
                    } else if (!card.secondaryFilePath.isNullOrBlank()) {
                        card.dualViewMode.coerceIn(0, 2)
                    } else {
                        0
                    }
                    SwipeableReferenceCard(
                        card = card,
                        importedFonts = importedFonts,
                        depthIndex = depthIndex,
                        canSwipe = !isFbxOrbit,
                        rotationDegProvider = if (depthIndex == 0) rotationDegProvider else { { 0f } },
                        mirrorScaleXProvider = if (depthIndex == 0) mirrorScaleXProvider else { { 1f } },
                        quarterTurnSwapped = if (depthIndex == 0) quarterTurnSwapped else false,
                        grayscaleFilter = grayscaleFilter,
                        pixelDim = if (!showPixelationToggle) 0 else if (usePerCardPixelDim) {
                            if (isValidPixelGridCode(card.pixelDim)) card.pixelDim else 0
                        } else pixelDim,
                        blurRadius = if (showBlurToggle) card.blurRadius else 0f,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = cardDualMode,
                        showBlackMargin = showBlackMargin,
                        showOverlays = showOverlays,
                        onToggleOverlays = onToggleOverlays,
                        isYouTubePlaying = playingYouTubeCardId == card.id,
                        onSetYouTubePlaying = { playing -> onSetYouTubePlaying(card.id, playing) },
                        isFbxOrbitMode = isFbxOrbit,
                        onToggleFbxOrbitMode = { onSetFbxOrbitMode(card.id, !isFbxOrbit) },
                        isPomodoroMode = isPomodoroMode,
                        isWinnerCard = isFanWinner && depthIndex == 0,
                        isBeingBlownAway = isFanMode && blowingOutCardId == card.id,
                        blowingDirection = blowingDirection,
                        intervalSeconds = intervalSeconds,
                        remainingSecondsProvider = remainingSecondsProvider,
                        isTimerRunning = isTimerRunning,
                        hasTimerInterval = hasTimerInterval,
                        onSelectDoubleDisplayMode = onSelectDoubleDisplayMode,
                        onSavePaneFraming = { isSecondary, zoom, panFracX, panFracY, cropFill ->
                            onSavePaneFraming(card.id, isSecondary, zoom, panFracX, panFracY, cropFill)
                        },
                        onPickSecondaryImage = onPickSecondaryImage,
                        onClearSecondaryImage = onClearSecondaryImage,
                        onEditTextCard = { onEditTextCard(card) },
                        onSendToTextTab = { card.textCard?.let(onSendTextCardToTextTab) },
                        onSwipedAway = onNextCard,
                        onOpenFullscreen = onOpenFullscreen,
                        onDelete = { onDeleteCard(card.id) },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(layerZ)
                    )
                }
            }
            FanWindStreaksOverlay(
                visible = isFanMode && isBlowing,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(12f)
            )
        }
    }
}

@Composable
private fun ReferenceTransformDock(
    isMirrored: Boolean,
    grayscaleMode: Boolean,
    pixelDim: Int,
    blurRadius: Float,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean,
    hideFilterSavePngButtons: Boolean = false,
    onToggleMirror: () -> Unit,
    onRotateRight: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onCyclePixelMode: () -> Unit,
    onToggleBlur: () -> Unit,
    onExportPixelPng: () -> Unit,
    onExportBlurPng: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleMirror,
                colors = if (isMirrored) {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButtonDefaults.iconButtonColors()
                },
                modifier = Modifier.testTag("ref_mirror_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = strings.cardsMirrorDesc
                )
            }

            IconButton(
                onClick = onRotateRight,
                modifier = Modifier.testTag("ref_rotate_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Rotate90DegreesCw,
                    contentDescription = strings.cardsRotateDesc
                )
            }

            IconButton(
                onClick = onToggleGrayscale,
                colors = if (grayscaleMode) {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButtonDefaults.iconButtonColors()
                },
                modifier = Modifier.testTag("ref_grayscale_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Contrast,
                    contentDescription = strings.cardsGrayscaleDesc
                )
            }

            if (showPixelationToggle) {
                val isPixelActive = isValidPixelGridCode(pixelDim)
                Surface(
                    onClick = onCyclePixelMode,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPixelActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier.testTag("ref_pixel_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = strings.cardsPixelationDesc,
                            tint = if (isPixelActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        if (isPixelActive) {
                            Text(
                                text = formatPixelGridLabel(pixelDim),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (isPixelActive && !hideFilterSavePngButtons) {
                    IconButton(
                        onClick = onExportPixelPng,
                        modifier = Modifier.testTag("ref_export_pixel_png_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = strings.exportPixelPngDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (showBlurToggle) {
                val isBlurActive = blurRadius > 0.5f
                IconButton(
                    onClick = onToggleBlur,
                    colors = if (isBlurActive) {
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        IconButtonDefaults.iconButtonColors()
                    },
                    modifier = Modifier.testTag("ref_blur_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = strings.blurChipLabel
                    )
                }
                if (isBlurActive && !hideFilterSavePngButtons) {
                    IconButton(
                        onClick = onExportBlurPng,
                        modifier = Modifier.testTag("ref_export_blur_png_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = strings.exportBlurPngDesc,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferencePlaybackDock(
    cardCount: Int,
    intervalSeconds: Int,
    isRunning: Boolean,
    showPlayButton: Boolean = true,
    onPreviousCard: () -> Unit,
    onToggleRunning: () -> Unit,
    onShuffleCards: () -> Unit,
    onNextCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                    onPreviousCard()
                },
                enabled = cardCount > 1,
                modifier = Modifier.testTag("ref_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.cardsPrevDesc
                )
            }

            if (showPlayButton) {
                FilledIconButton(
                    onClick = onToggleRunning,
                    enabled = intervalSeconds > 0,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("ref_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = if (isRunning) strings.cardsPauseDesc else strings.cardsPlayDesc
                    )
                }
            }

            FilledTonalIconButton(
                onClick = {
                    StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                    onShuffleCards()
                },
                enabled = cardCount > 1,
                modifier = Modifier.testTag("ref_shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = strings.cardsShuffleDesc
                )
            }

            IconButton(
                onClick = {
                    StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                    onNextCard()
                },
                enabled = cardCount > 1,
                modifier = Modifier.testTag("ref_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = strings.cardsNextDesc
                )
            }
        }
    }
}

private val aspectRatioMemoryCache = ConcurrentHashMap<String, Float>()

private fun readAndCacheAspectRatio(filePath: String): Float? {
    if (filePath.isBlank()) return null
    aspectRatioMemoryCache[filePath]?.let { return it }
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(filePath, opts)
    return if (opts.outWidth > 0 && opts.outHeight > 0) {
        (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.2f, 5f).also {
            aspectRatioMemoryCache[filePath] = it
        }
    } else {
        null
    }
}

@Composable
private fun rememberImageAspectRatio(filePath: String): Float? {
    val cached = remember(filePath) { aspectRatioMemoryCache[filePath] }
    return produceState<Float?>(initialValue = cached, filePath) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { readAndCacheAspectRatio(filePath) }
        }
    }.value
}

@Composable
private fun DoubleCardModePill(
    hasSecondary: Boolean,
    doubleDisplayMode: Int,
    onSelectMode: (Int) -> Unit,
    onPickSecondary: () -> Unit,
    onClearSecondary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        if (!hasSecondary) {
            Row(
                modifier = Modifier
                    .clickable(onClick = onPickSecondary)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = strings.doubleRefAddSecondBtn,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "2",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(0 to "1", 1 to "2", 2 to "◫").forEach { (mode, label) ->
                    val selected = doubleDisplayMode == mode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onClearSecondary,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.doubleRefClearSecondDesc,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private fun buildReferenceCardImageRequest(
    context: android.content.Context,
    filePath: String,
    decodeSizePx: Int = 960,
    placeholderKey: String? = null
): ImageRequest = ImageRequest.Builder(context)
    .data(File(filePath))
    .size(decodeSizePx)
    .precision(Precision.INEXACT)
    .memoryCacheKey("ref_${filePath}_${decodeSizePx}")
    .apply {
        if (!placeholderKey.isNullOrBlank()) {
            placeholderMemoryCacheKey(placeholderKey)
        }
    }
    .crossfade(false)
    .build()

@Composable
private fun ReferenceCardArtwork(
    filePath: String,
    pixelDim: Int,
    blurRadius: Float,
    contentDescription: String,
    colorFilter: ColorFilter?,
    modifier: Modifier = Modifier,
    decodeSizePx: Int = 960
) {
    val isPixel = isValidPixelGridCode(pixelDim)
    val isBlurred = blurRadius > 0.5f

    if (!isPixel && !isBlurred) {
        val context = LocalContext.current
        val request = remember(filePath, decodeSizePx) {
            buildReferenceCardImageRequest(
                context = context,
                filePath = filePath,
                decodeSizePx = decodeSizePx,
                placeholderKey = if (decodeSizePx > 960) "ref_${filePath}_960" else null
            )
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else if (isPixel) {
        val gridDim = pixelDim
        val initialPixel = remember(filePath, gridDim, isBlurred, blurRadius) {
            if (!isBlurred) {
                PixelatedImageHelper.getCachedPixelatedFromFile(filePath, gridDim)
                    ?.let { it.bitmap.asImageBitmap() to it.aspectRatio }
            } else {
                null
            }
        }
        val pixelBitmap by produceState<Pair<ImageBitmap, Float>?>(
            initialValue = initialPixel,
            filePath,
            gridDim,
            isBlurred,
            blurRadius
        ) {
            val loaded = PixelatedImageHelper.loadPixelatedFromFile(filePath, gridDim)
            value = if (loaded == null) {
                null
            } else if (!isBlurred) {
                loaded.bitmap.asImageBitmap() to loaded.aspectRatio
            } else {
                withContext(Dispatchers.IO) {
                    val outW = if (loaded.aspectRatio >= 1f) 240 else (240 * loaded.aspectRatio).roundToInt().coerceAtLeast(24)
                    val outH = if (loaded.aspectRatio >= 1f) (240 / loaded.aspectRatio).roundToInt().coerceAtLeast(24) else 240
                    val scaled = android.graphics.Bitmap.createScaledBitmap(loaded.bitmap, outW, outH, false)
                    val blurred = try {
                        PixelatedImageHelper.applyFastBoxBlur(scaled, blurRadius)
                    } finally {
                        if (scaled !== loaded.bitmap) scaled.recycle()
                    }
                    blurred.asImageBitmap() to loaded.aspectRatio
                }
            }
        }

        val data = pixelBitmap
        if (data != null) {
            val (bmp, aspect) = data
            BoxWithConstraints(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                val drawW = if (containerRatio > aspect) maxHeight * aspect else maxWidth
                val drawH = if (containerRatio > aspect) maxHeight else maxWidth / aspect
                Image(
                    bitmap = bmp,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.FillBounds,
                    filterQuality = if (isBlurred) FilterQuality.Low else FilterQuality.None,
                    colorFilter = colorFilter,
                    modifier = Modifier.size(width = drawW, height = drawH)
                )
            }
        } else {
            Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow))
        }
    } else {
        val initialBlur = remember(filePath, blurRadius) {
            PixelatedImageHelper.getCachedBlurredFromFile(filePath, blurRadius)?.asImageBitmap()
        }
        val blurBitmap by produceState<ImageBitmap?>(
            initialValue = initialBlur,
            filePath,
            blurRadius
        ) {
            value = PixelatedImageHelper.loadBlurredFromFile(filePath, blurRadius)?.asImageBitmap()
        }
        val bmp = blurBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = modifier
            )
        } else {
            Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow))
        }
    }
}

@Composable
private fun DualSplitHalfArtwork(
    cardId: String,
    paneKey: String,
    filePath: String,
    pixelDim: Int,
    blurRadius: Float,
    contentDescription: String,
    colorFilter: ColorFilter?,
    rotationDegProvider: () -> Float,
    mirrorScaleXProvider: () -> Float,
    quarterTurnSwapped: Boolean,
    isInteractive: Boolean,
    showOverlays: Boolean,
    initialZoom: Float = 1f,
    initialPanFracX: Float = 0f,
    initialPanFracY: Float = 0f,
    initialCropFill: Boolean = false,
    onSaveFraming: (zoom: Float, panFracX: Float, panFracY: Float, cropFill: Boolean) -> Unit = { _, _, _, _ -> },
    onTapOpenFullscreen: () -> Unit,
    onEditingZoomChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    var zoom by remember(cardId, filePath, paneKey) { mutableFloatStateOf(initialZoom.coerceIn(0.55f, 4.5f)) }
    var panFracX by remember(cardId, filePath, paneKey) { mutableFloatStateOf(initialPanFracX) }
    var panFracY by remember(cardId, filePath, paneKey) { mutableFloatStateOf(initialPanFracY) }
    var cropFill by remember(cardId, filePath, paneKey) { mutableStateOf(initialCropFill) }
    var isEditingZoom by remember(cardId, filePath, paneKey) { mutableStateOf(false) }
    var paneSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(initialZoom, initialPanFracX, initialPanFracY, initialCropFill, isEditingZoom) {
        if (!isEditingZoom) {
            zoom = initialZoom.coerceIn(0.55f, 4.5f)
            panFracX = initialPanFracX
            panFracY = initialPanFracY
            cropFill = initialCropFill
        }
    }

    LaunchedEffect(isInteractive, isEditingZoom) {
        onEditingZoomChange(isInteractive && isEditingZoom)
    }

    val panX = if (paneSize.width > 0) panFracX * paneSize.width else 0f
    val panY = if (paneSize.height > 0) panFracY * paneSize.height else 0f
    val isZoomed = abs(zoom - 1f) > 0.03f || abs(panFracX) > 0.01f || abs(panFracY) > 0.01f

    val latestZoom by rememberUpdatedState(zoom)
    val latestPanFracX by rememberUpdatedState(panFracX)
    val latestPanFracY by rememberUpdatedState(panFracY)
    val latestCropFill by rememberUpdatedState(cropFill)
    val latestIsEditingZoom by rememberUpdatedState(isEditingZoom)
    val latestPaneSize by rememberUpdatedState(paneSize)
    val latestOnTapOpenFullscreen by rememberUpdatedState(onTapOpenFullscreen)
    val latestOnSaveFraming by rememberUpdatedState(onSaveFraming)

    fun clampDualPanFrac(fx: Float, fy: Float, z: Float, size: IntSize): Pair<Float, Float> {
        if (size.width <= 0 || size.height <= 0 || abs(z - 1f) <= 0.02f) return 0f to 0f
        val maxFrac = if (z > 1f) (z - 1f) * 0.55f else 0.42f
        return fx.coerceIn(-maxFrac, maxFrac) to fy.coerceIn(-maxFrac, maxFrac)
    }

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { paneSize = it }
            .then(
                if (isInteractive) {
                    Modifier
                        .pointerInput(cardId, filePath, paneKey) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var gestureInteracting = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) break
                                    if (pressedCount >= 2 || latestIsEditingZoom) {
                                        if (pressedCount >= 2 && !latestIsEditingZoom) {
                                            isEditingZoom = true
                                        }
                                        val zDelta = event.calculateZoom()
                                        val pDelta = event.calculatePan()
                                        val nextZ = (latestZoom * zDelta).coerceIn(0.55f, 4.5f)
                                        val pw = latestPaneSize.width.coerceAtLeast(1).toFloat()
                                        val ph = latestPaneSize.height.coerceAtLeast(1).toFloat()
                                        if (pressedCount >= 2 || abs(pDelta.x) > 0.5f || abs(pDelta.y) > 0.5f || latestIsEditingZoom) {
                                            gestureInteracting = true
                                            val (nfx, nfy) = clampDualPanFrac(
                                                latestPanFracX + pDelta.x / pw,
                                                latestPanFracY + pDelta.y / ph,
                                                nextZ,
                                                latestPaneSize
                                            )
                                            zoom = nextZ
                                            panFracX = nfx
                                            panFracY = nfy
                                            event.changes.forEach { it.consume() }
                                        }
                                    } else if (gestureInteracting) {
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .pointerInput(cardId, filePath, paneKey) {
                            detectTapGestures(
                                onTap = {
                                    if (!latestIsEditingZoom) latestOnTapOpenFullscreen()
                                },
                                onDoubleTap = {
                                    if (abs(latestZoom - 1f) > 0.04f) {
                                        zoom = 1f
                                        panFracX = 0f
                                        panFracY = 0f
                                        if (!latestIsEditingZoom) {
                                            latestOnSaveFraming(1f, 0f, 0f, latestCropFill)
                                        }
                                    } else {
                                        zoom = 2.1f
                                        panFracX = 0f
                                        panFracY = 0f
                                        isEditingZoom = true
                                    }
                                }
                            )
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val halfW = if (quarterTurnSwapped) maxHeight else maxWidth
        val halfH = if (quarterTurnSwapped) maxWidth else maxHeight
        val isPlainRaster = !isValidPixelGridCode(pixelDim) && blurRadius <= 0.5f
        if (cropFill && isPlainRaster) {
            val cropFillReq = remember(filePath) {
                buildReferenceCardImageRequest(
                    context = context,
                    filePath = filePath,
                    decodeSizePx = 960
                )
            }
            AsyncImage(
                model = cropFillReq,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier
                    .requiredSize(width = halfW, height = halfH)
                    .graphicsLayer {
                        val msx = mirrorScaleXProvider()
                        translationX = panX
                        translationY = panY
                        scaleX = msx * zoom
                        scaleY = zoom
                        rotationZ = rotationDegProvider()
                    }
            )
        } else {
            ReferenceCardArtwork(
                filePath = filePath,
                pixelDim = pixelDim,
                blurRadius = blurRadius,
                contentDescription = contentDescription,
                colorFilter = colorFilter,
                modifier = Modifier
                    .requiredSize(width = halfW, height = halfH)
                    .graphicsLayer {
                        val msx = mirrorScaleXProvider()
                        translationX = panX
                        translationY = panY
                        scaleX = msx * zoom
                        scaleY = zoom
                        rotationZ = rotationDegProvider()
                    }
            )
        }

        if (isInteractive && (showOverlays || isZoomed || cropFill || isEditingZoom)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                if (isPlainRaster) {
                    Surface(
                        onClick = {
                            val nextCrop = !cropFill
                            cropFill = nextCrop
                            onSaveFraming(zoom, panFracX, panFracY, nextCrop)
                        },
                        shape = CircleShape,
                        color = if (cropFill) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("ref_dual_fit_toggle_$paneKey")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FitScreen,
                                contentDescription = strings.charactersFitImageLabel,
                                tint = if (cropFill) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                if (isZoomed) {
                    Surface(
                        onClick = {
                            zoom = 1f
                            panFracX = 0f
                            panFracY = 0f
                            if (!isEditingZoom) {
                                onSaveFraming(1f, 0f, 0f, cropFill)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier.testTag("ref_dual_zoom_reset_$paneKey")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = strings.charactersResetZoomDesc,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", zoom),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                if (isEditingZoom) {
                    Surface(
                        onClick = {
                            isEditingZoom = false
                            onSaveFraming(zoom, panFracX, panFracY, cropFill)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("ref_dual_save_zoom_$paneKey")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = strings.charactersSaveZoomLabel,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.charactersSaveZoomLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = { isEditingZoom = true },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("ref_dual_edit_zoom_$paneKey")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = strings.charactersEditZoomLabel,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class CardBodyRenderState(
    val card: ReferenceCard,
    val importedFonts: List<ImportedFontItem>,
    val depthIndex: Int,
    val quarterTurnSwapped: Boolean,
    val grayscaleFilter: ColorFilter?,
    val pixelDim: Int,
    val blurRadius: Float,
    val enableDoubleReferenceCards: Boolean,
    val hasSecondary: Boolean,
    val effectiveMode: Int,
    val activeSinglePath: String,
    val showBlackMargin: Boolean,
    val showOverlays: Boolean,
    val sideButtonsOutside: Boolean,
    val isPomodoroMode: Boolean,
    val isWinnerCard: Boolean,
    val intervalSeconds: Int,
    val isTimerRunning: Boolean,
    val hasTimerInterval: Boolean,
    val hasResolvedBounds: Boolean,
    val showTapHint: Boolean
)

@Composable
private fun SwipeableReferenceCard(
    card: ReferenceCard,
    importedFonts: List<ImportedFontItem>,
    depthIndex: Int,
    canSwipe: Boolean = true,
    rotationDegProvider: () -> Float,
    mirrorScaleXProvider: () -> Float,
    quarterTurnSwapped: Boolean,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    enableDoubleReferenceCards: Boolean,
    doubleDisplayMode: Int,
    showBlackMargin: Boolean,
    showOverlays: Boolean,
    onToggleOverlays: () -> Unit,
    isYouTubePlaying: Boolean = false,
    onSetYouTubePlaying: (Boolean) -> Unit = {},
    isFbxOrbitMode: Boolean = false,
    onToggleFbxOrbitMode: () -> Unit = {},
    isPomodoroMode: Boolean = false,
    isWinnerCard: Boolean = false,
    isBeingBlownAway: Boolean = false,
    blowingDirection: Float = 1f,
    intervalSeconds: Int = 0,
    remainingSecondsProvider: () -> Int = { 0 },
    isTimerRunning: Boolean = false,
    hasTimerInterval: Boolean = false,
    onSelectDoubleDisplayMode: (Int) -> Unit,
    onSavePaneFraming: (isSecondary: Boolean, zoom: Float, panFracX: Float, panFracY: Float, cropFill: Boolean) -> Unit = { _, _, _, _, _ -> },
    onPickSecondaryImage: () -> Unit,
    onClearSecondaryImage: () -> Unit,
    onEditTextCard: () -> Unit,
    onSendToTextTab: () -> Unit = {},
    onSwipedAway: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var awaitingRemovalAfterSwipe by remember(card.id) { mutableStateOf(false) }

    var showTapHint by remember(card.id) { mutableStateOf(true) }
    LaunchedEffect(card.id, depthIndex) {
        if (depthIndex == 0) {
            showTapHint = true
            delay(3000L)
            showTapHint = false
        }
    }

    LaunchedEffect(isBeingBlownAway) {
        if (isBeingBlownAway) {
            launch { offsetX.animateTo(blowingDirection * 1250f, tween(220)) }
            launch { offsetY.animateTo(-180f, tween(220)) }
        }
    }

    val targetScaleState = animateFloatAsState(
        targetValue = 1f - depthIndex * 0.045f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "stackScale"
    )
    val targetTranslateYState = animateFloatAsState(
        targetValue = depthIndex * 24f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "stackOffsetY"
    )
    val restingTilt = when (depthIndex) {
        1 -> -2.2f
        2 -> 2.4f
        else -> 0f
    }
    val animatedRestingTiltState = animateFloatAsState(
        targetValue = restingTilt,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "stackTilt"
    )

    LaunchedEffect(card.id) {
        if (!isBeingBlownAway) {
            awaitingRemovalAfterSwipe = false
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    LaunchedEffect(depthIndex, isBeingBlownAway) {
        if (!isBeingBlownAway && depthIndex != 0) {
            awaitingRemovalAfterSwipe = false
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    LaunchedEffect(awaitingRemovalAfterSwipe) {
        if (awaitingRemovalAfterSwipe) {
            delay(450L)
            if (awaitingRemovalAfterSwipe) {
                awaitingRemovalAfterSwipe = false
                offsetX.snapTo(0f)
                offsetY.snapTo(0f)
            }
        }
    }

    var dualPaneLeftEditingZoom by remember(card.id) { mutableStateOf(false) }
    var dualPaneRightEditingZoom by remember(card.id) { mutableStateOf(false) }
    val latestDepthIndex by rememberUpdatedState(depthIndex)
    val latestCanSwipe by rememberUpdatedState(canSwipe && !dualPaneLeftEditingZoom && !dualPaneRightEditingZoom)
    val latestOnOpenFullscreen by rememberUpdatedState(onOpenFullscreen)
    val latestOnSwipedAway by rememberUpdatedState(onSwipedAway)
    val latestOnToggleOverlays by rememberUpdatedState(onToggleOverlays)
    val latestOnSelectDoubleDisplayMode by rememberUpdatedState(onSelectDoubleDisplayMode)
    val latestOnPickSecondaryImage by rememberUpdatedState(onPickSecondaryImage)
    val latestOnClearSecondaryImage by rememberUpdatedState(onClearSecondaryImage)
    val latestOnEditTextCard by rememberUpdatedState(onEditTextCard)
    val latestOnSendToTextTab by rememberUpdatedState(onSendToTextTab)
    val latestOnDelete by rememberUpdatedState(onDelete)
    val latestIsYouTubePlaying by rememberUpdatedState(isYouTubePlaying)
    val latestOnToggleFbxOrbitMode by rememberUpdatedState(onToggleFbxOrbitMode)

    val gestureModifier = if (isYouTubePlaying || (card.isFbxModel && isFbxOrbitMode)) {
        Modifier
    } else Modifier
        .pointerInput(card.id) {
            detectTapGestures(
                onTap = {
                    if (latestDepthIndex == 0 && !awaitingRemovalAfterSwipe && !latestIsYouTubePlaying) {
                        latestOnOpenFullscreen()
                    }
                }
            )
        }
        .pointerInput(card.id) {
            val velocityTracker = VelocityTracker()
            detectDragGestures(
                onDragStart = {
                    velocityTracker.resetTracking()
                },
                onDragEnd = {
                    if (latestDepthIndex != 0) return@detectDragGestures
                    val velocity = velocityTracker.calculateVelocity()
                    scope.launch {
                        val shouldFling = latestCanSwipe && (abs(offsetX.value) > 200f || abs(velocity.x) > 850f)
                        if (shouldFling) {
                            awaitingRemovalAfterSwipe = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                            val dir = when {
                                abs(offsetX.value) >= 80f -> if (offsetX.value >= 0f) 1150f else -1150f
                                abs(velocity.x) > 350f -> if (velocity.x >= 0f) 1150f else -1150f
                                offsetX.value >= 0f -> 1150f
                                else -> -1150f
                            }
                            offsetX.animateTo(dir, tween(145))
                            latestOnSwipedAway()
                        } else {
                            launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            launch {
                                offsetY.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                },
                onDragCancel = {
                    velocityTracker.resetTracking()
                    scope.launch {
                        launch { offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy)) }
                        launch { offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy)) }
                    }
                }
            ) { change, dragAmount ->
                if (latestDepthIndex != 0 || awaitingRemovalAfterSwipe || !latestCanSwipe) return@detectDragGestures
                change.consume()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    offsetX.snapTo(offsetX.value + dragAmount.x)
                    offsetY.snapTo(offsetY.value + dragAmount.y * 0.36f)
                }
            }
        }

    val isTextCard = card.textCard != null
    val isYouTubeCard = card.isYouTubeCard
    val isFbxCard = card.isFbxModel
    val hasSecondary = !isTextCard && !isYouTubeCard && !isFbxCard && enableDoubleReferenceCards && !card.secondaryFilePath.isNullOrBlank()
    val effectiveMode = if (hasSecondary) doubleDisplayMode.coerceIn(0, 2) else 0
    val activeSinglePath = if (effectiveMode == 1 && hasSecondary) card.secondaryFilePath!! else card.filePath
    val singleAspect = if (isYouTubeCard && !showBlackMargin) {
        16f / 9f
    } else if (isFbxCard && !showBlackMargin) {
        1f
    } else if (isTextCard && !showBlackMargin) {
        card.textCard!!.aspectRatio.coerceIn(0.4f, 2.2f)
    } else if (!showBlackMargin && effectiveMode != 2) {
        rememberImageAspectRatio(activeSinglePath)
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier.then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        val outerMaxWidth = maxWidth
        val outerMaxHeight = maxHeight
        val strings = LocalStudioStrings.current
        val hasResolvedBounds = showBlackMargin || effectiveMode == 2 || singleAspect != null
        val (cardW, cardH) = if (!showBlackMargin && effectiveMode != 2 && singleAspect != null) {
            val displayAspect = if (quarterTurnSwapped) (1f / singleAspect).coerceIn(0.2f, 5f) else singleAspect
            val containerRatio = if (outerMaxHeight.value > 0f) outerMaxWidth.value / outerMaxHeight.value else 1f
            val w = if (containerRatio > displayAspect) outerMaxHeight * displayAspect else outerMaxWidth
            val h = if (containerRatio > displayAspect) outerMaxHeight else outerMaxWidth / displayAspect
            w to h
        } else {
            outerMaxWidth to outerMaxHeight
        }
        val sideButtonsOutside = depthIndex == 0 &&
            !showBlackMargin &&
            effectiveMode != 2 &&
            !isFbxCard &&
            singleAspect != null &&
            cardW < 268.dp &&
            (outerMaxWidth - cardW) >= 88.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val activeDrag = depthIndex == 0 || isBeingBlownAway
                    translationX = if (activeDrag) offsetX.value else 0f
                    translationY = (if (activeDrag) offsetY.value else 0f) + targetTranslateYState.value
                    scaleX = targetScaleState.value
                    scaleY = targetScaleState.value
                    rotationZ = if (activeDrag) (offsetX.value / 28f).coerceIn(-16f, 16f) else animatedRestingTiltState.value
                    alpha = if (isBeingBlownAway) (1f - (abs(offsetX.value) / 1100f)).coerceIn(0f, 1f) else 1f
                },
            contentAlignment = Alignment.Center
        ) {

        val cardSurfaceModifier = (if (!showBlackMargin && effectiveMode != 2 && singleAspect != null) {
            Modifier.size(width = cardW, height = cardH)
        } else {
            Modifier.fillMaxSize()
        }).alpha(if (hasResolvedBounds) 1f else 0f)

        val state = CardBodyRenderState(
            card = card,
            importedFonts = importedFonts,
            depthIndex = depthIndex,
            quarterTurnSwapped = quarterTurnSwapped,
            grayscaleFilter = grayscaleFilter,
            pixelDim = pixelDim,
            blurRadius = blurRadius,
            enableDoubleReferenceCards = enableDoubleReferenceCards,
            hasSecondary = hasSecondary,
            effectiveMode = effectiveMode,
            activeSinglePath = activeSinglePath,
            showBlackMargin = showBlackMargin,
            showOverlays = showOverlays,
            sideButtonsOutside = sideButtonsOutside,
            isPomodoroMode = isPomodoroMode,
            isWinnerCard = isWinnerCard,
            intervalSeconds = intervalSeconds,
            isTimerRunning = isTimerRunning,
            hasTimerInterval = hasTimerInterval,
            hasResolvedBounds = hasResolvedBounds,
            showTapHint = showTapHint
        )

        val bodyStrings = strings
        val bodyIsTextCard = isTextCard
        Surface(
            modifier = cardSurfaceModifier.align(Alignment.Center),
            shape = RoundedCornerShape(22.dp),
            color = if (state.showBlackMargin) Color(0xFF0D0D10) else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (state.isWinnerCard) 2.2.dp else 1.dp,
                color = if (state.isWinnerCard) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            shadowElevation = if (state.hasResolvedBounds) 4.dp else 0.dp
        ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.card.isYouTubeCard) {
                            com.example.ui.components.YouTubeCardPlayer(
                                videoId = state.card.youtubeVideoId.orEmpty(),
                                label = state.card.label,
                                isPlaying = isYouTubePlaying,
                                isInteractive = state.depthIndex == 0 && !isBeingBlownAway,
                                onPlayRequest = { onSetYouTubePlaying(true) },
                                onStopRequest = { onSetYouTubePlaying(false) },
                                showControlsOverlay = false,
                                colorFilter = state.grayscaleFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (state.card.isFbxModel) {
                            FbxModelViewer(
                                filePath = state.card.filePath,
                                interactive = state.depthIndex == 0 && isFbxOrbitMode,
                                showControls = state.depthIndex == 0 && isFbxOrbitMode,
                                resolutionPx = if (state.depthIndex == 0 && isFbxOrbitMode) 360 else 240,
                                resetOrbitLabel = bodyStrings.fbxResetOrbitLabel,
                                wireframeLabel = bodyStrings.fbxWireframeLabel,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (state.effectiveMode == 2 && state.hasSecondary) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                DualSplitHalfArtwork(
                                    cardId = state.card.id,
                                    paneKey = "left",
                                    filePath = state.card.filePath,
                                    pixelDim = state.pixelDim,
                                    blurRadius = state.blurRadius,
                                    contentDescription = bodyStrings.cardsTitle,
                                    colorFilter = state.grayscaleFilter,
                                    rotationDegProvider = rotationDegProvider,
                                    mirrorScaleXProvider = mirrorScaleXProvider,
                                    quarterTurnSwapped = state.quarterTurnSwapped,
                                    isInteractive = state.depthIndex == 0 && !isBeingBlownAway,
                                    showOverlays = state.showOverlays,
                                    initialZoom = state.card.primaryZoom,
                                    initialPanFracX = state.card.primaryPanFracX,
                                    initialPanFracY = state.card.primaryPanFracY,
                                    initialCropFill = state.card.primaryCropFill,
                                    onSaveFraming = { z, px, py, cf ->
                                        onSavePaneFraming(false, z, px, py, cf)
                                    },
                                    onTapOpenFullscreen = { latestOnOpenFullscreen() },
                                    onEditingZoomChange = { dualPaneLeftEditingZoom = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.28f))
                                )
                                DualSplitHalfArtwork(
                                    cardId = state.card.id,
                                    paneKey = "right",
                                    filePath = state.card.secondaryFilePath!!,
                                    pixelDim = state.pixelDim,
                                    blurRadius = state.blurRadius,
                                    contentDescription = bodyStrings.cardsTitle,
                                    colorFilter = state.grayscaleFilter,
                                    rotationDegProvider = rotationDegProvider,
                                    mirrorScaleXProvider = mirrorScaleXProvider,
                                    quarterTurnSwapped = state.quarterTurnSwapped,
                                    isInteractive = state.depthIndex == 0 && !isBeingBlownAway,
                                    showOverlays = state.showOverlays,
                                    initialZoom = state.card.secondaryZoom,
                                    initialPanFracX = state.card.secondaryPanFracX,
                                    initialPanFracY = state.card.secondaryPanFracY,
                                    initialCropFill = state.card.secondaryCropFill,
                                    onSaveFraming = { z, px, py, cf ->
                                        onSavePaneFraming(true, z, px, py, cf)
                                    },
                                    onTapOpenFullscreen = { latestOnOpenFullscreen() },
                                    onEditingZoomChange = { dualPaneRightEditingZoom = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        } else if (state.hasSecondary) {
                            val showingSecondary = state.effectiveMode == 1
                            DualSplitHalfArtwork(
                                cardId = state.card.id,
                                paneKey = if (showingSecondary) "right" else "left",
                                filePath = state.activeSinglePath,
                                pixelDim = state.pixelDim,
                                blurRadius = state.blurRadius,
                                contentDescription = bodyStrings.cardsTitle,
                                colorFilter = state.grayscaleFilter,
                                rotationDegProvider = rotationDegProvider,
                                mirrorScaleXProvider = mirrorScaleXProvider,
                                quarterTurnSwapped = state.quarterTurnSwapped,
                                isInteractive = state.depthIndex == 0 && !isBeingBlownAway,
                                showOverlays = state.showOverlays,
                                initialZoom = if (showingSecondary) state.card.secondaryZoom else state.card.primaryZoom,
                                initialPanFracX = if (showingSecondary) state.card.secondaryPanFracX else state.card.primaryPanFracX,
                                initialPanFracY = if (showingSecondary) state.card.secondaryPanFracY else state.card.primaryPanFracY,
                                initialCropFill = if (showingSecondary) state.card.secondaryCropFill else state.card.primaryCropFill,
                                onSaveFraming = { z, px, py, cf ->
                                    onSavePaneFraming(showingSecondary, z, px, py, cf)
                                },
                                onTapOpenFullscreen = { latestOnOpenFullscreen() },
                                onEditingZoomChange = { editing ->
                                    if (showingSecondary) {
                                        dualPaneRightEditingZoom = editing
                                        dualPaneLeftEditingZoom = false
                                    } else {
                                        dualPaneLeftEditingZoom = editing
                                        dualPaneRightEditingZoom = false
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (bodyIsTextCard && !isValidPixelGridCode(state.pixelDim) && state.blurRadius <= 0.5f && state.grayscaleFilter == null) {
                            val targetW = if (state.quarterTurnSwapped) maxHeight else maxWidth
                            val targetH = if (state.quarterTurnSwapped) maxWidth else maxHeight
                            StyledTextCardContent(
                                card = state.card.textCard!!,
                                importedFonts = state.importedFonts,
                                modifier = Modifier
                                    .requiredSize(width = targetW, height = targetH)
                                    .graphicsLayer {
                                        scaleX = mirrorScaleXProvider()
                                        rotationZ = rotationDegProvider()
                                    }
                            )
                        } else {
                            val targetW = if (state.quarterTurnSwapped) maxHeight else maxWidth
                            val targetH = if (state.quarterTurnSwapped) maxWidth else maxHeight
                            ReferenceCardArtwork(
                                filePath = state.activeSinglePath,
                                pixelDim = state.pixelDim,
                                blurRadius = state.blurRadius,
                                contentDescription = bodyStrings.cardsTitle,
                                colorFilter = state.grayscaleFilter,
                                modifier = Modifier
                                    .requiredSize(width = targetW, height = targetH)
                                    .graphicsLayer {
                                        scaleX = mirrorScaleXProvider()
                                        rotationZ = rotationDegProvider()
                                    }
                            )
                        }

                        if (state.depthIndex == 0 && state.isPomodoroMode && state.hasTimerInterval) {
                            PomodoroLiquidWaveOverlay(
                                intervalSeconds = state.intervalSeconds,
                                remainingSecondsProvider = remainingSecondsProvider,
                                isRunning = state.isTimerRunning,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (state.depthIndex == 0) {
                            if (!state.sideButtonsOutside && !state.card.isYouTubeCard) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = if (state.showOverlays) 0.58f else 0.34f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    IconButton(
                                        onClick = { latestOnToggleOverlays() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("ref_toggle_overlays_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.showOverlays) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (state.showOverlays) bodyStrings.cardsHideOverlaysDesc else bodyStrings.cardsShowOverlaysDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            if (state.showOverlays && state.enableDoubleReferenceCards && !bodyIsTextCard && !state.card.isYouTubeCard && !state.card.isFbxModel) {
                                DoubleCardModePill(
                                    hasSecondary = state.hasSecondary,
                                    doubleDisplayMode = state.effectiveMode,
                                    onSelectMode = { latestOnSelectDoubleDisplayMode(it) },
                                    onPickSecondary = { latestOnPickSecondaryImage() },
                                    onClearSecondary = { latestOnClearSecondaryImage() },
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                )
                            } else if (state.showOverlays && state.card.isFbxModel) {
                                Surface(
                                    onClick = { latestOnToggleFbxOrbitMode() },
                                    shape = CircleShape,
                                    color = if (isFbxOrbitMode) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.62f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                        .testTag("ref_fbx_orbit_toggle_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ViewInAr,
                                            contentDescription = bodyStrings.fbxOrbitModeOn,
                                            tint = if (isFbxOrbitMode) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "360°",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFbxOrbitMode) MaterialTheme.colorScheme.onPrimary else Color.White
                                        )
                                    }
                                }
                            }

                            if (state.showOverlays && !state.sideButtonsOutside && !state.card.isYouTubeCard) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.card.isFbxModel) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.58f)
                                        ) {
                                            IconButton(
                                                onClick = { latestOnOpenFullscreen() },
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .testTag("ref_fbx_fullscreen_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Fullscreen,
                                                    contentDescription = bodyStrings.cardsFullscreenDesc,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (bodyIsTextCard) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.58f)
                                        ) {
                                            IconButton(
                                                onClick = { latestOnSendToTextTab() },
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .testTag("ref_send_to_texto_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = bodyStrings.sendToTextTabBtn,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.58f)
                                        ) {
                                            IconButton(
                                                onClick = { latestOnEditTextCard() },
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .testTag("ref_edit_text_card_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = bodyStrings.editTextCardDesc,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.58f)
                                    ) {
                                        IconButton(
                                            onClick = { latestOnDelete() },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = bodyStrings.cardsDeleteDesc,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.isWinnerCard) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = bodyStrings.fanWinnerBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = state.showTapHint && state.showOverlays && !state.card.isYouTubeCard,
                                enter = fadeIn(tween(220)),
                                exit = fadeOut(tween(450)),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = bodyStrings.cardsTapFullscreenHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
        }

        if (sideButtonsOutside && !isYouTubeCard) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = (cardW + 104.dp).coerceAtMost(outerMaxWidth), height = cardH)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                        alpha = if (showOverlays) 0.92f else 0.45f
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(
                            alpha = if (showOverlays) 1f else 0.55f
                        )
                    ),
                    shadowElevation = if (showOverlays) 4.dp else 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 4.dp, top = 6.dp)
                ) {
                    IconButton(
                        onClick = onToggleOverlays,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("ref_toggle_overlays_button")
                    ) {
                        Icon(
                            imageVector = if (showOverlays) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (showOverlays) strings.cardsHideOverlaysDesc else strings.cardsShowOverlaysDesc,
                            tint = MaterialTheme.colorScheme.onSurface.copy(
                                alpha = if (showOverlays) 1f else 0.72f
                            ),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (showOverlays) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp, top = 6.dp)
                    ) {
                        if (isTextCard) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 4.dp
                            ) {
                                IconButton(
                                    onClick = onSendToTextTab,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("ref_send_to_texto_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = strings.sendToTextTabBtn,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 4.dp
                            ) {
                                IconButton(
                                    onClick = onEditTextCard,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("ref_edit_text_card_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = strings.editTextCardDesc,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.cardsDeleteDesc,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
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

@Composable
internal fun FullscreenReferenceDialog(
    visible: Boolean,
    card: ReferenceCard?,
    importedFonts: List<ImportedFontItem>,
    formattedTime: String,
    timerFontFamily: FontFamily,
    sessionState: ReferenceSessionState,
    showTimer: Boolean = true,
    pixelDim: Int,
    blurRadius: Float,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean,
    hideFilterSavePngButtons: Boolean = false,
    enableDoubleReferenceCards: Boolean,
    doubleDisplayMode: Int,
    onSelectDoubleDisplayMode: (Int) -> Unit,
    onPickSecondaryImage: () -> Unit,
    onClearSecondaryImage: () -> Unit,
    rotationDeg: Float,
    mirrorScaleX: Float,
    grayscaleFilter: ColorFilter?,
    hasMultipleCards: Boolean,
    onDismiss: () -> Unit,
    onToggleMirror: () -> Unit,
    onRotateRight: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onCyclePixelMode: () -> Unit,
    onToggleBlur: () -> Unit,
    onExportPixelPng: () -> Unit,
    onExportBlurPng: () -> Unit,
    onSendTextCardToTextTab: (TextCardItem) -> Unit = {},
    onToggleRunning: () -> Unit,
    onPreviousCard: () -> Unit,
    onNextCard: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val activeCardId = card?.id.orEmpty()
    var zoom by remember(activeCardId) { mutableFloatStateOf(1f) }
    var panX by remember(activeCardId) { mutableFloatStateOf(0f) }
    var panY by remember(activeCardId) { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val swipeOffsetX = remember { Animatable(0f) }
    var pendingSwipeEntryDir by remember { mutableIntStateOf(0) }
    val swipeScope = rememberCoroutineScope()
    val latestHasMultiple by rememberUpdatedState(hasMultipleCards)
    val latestOnPrev by rememberUpdatedState(onPreviousCard)
    val latestOnNext by rememberUpdatedState(onNextCard)

    LaunchedEffect(activeCardId) {
        val dir = pendingSwipeEntryDir
        pendingSwipeEntryDir = 0
        if (dir != 0 && containerSize.width > 0) {
            swipeOffsetX.snapTo(dir * (containerSize.width * 0.28f))
            swipeOffsetX.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        } else {
            swipeOffsetX.snapTo(0f)
        }
    }

    StudioOverlayPortal(
        key = "ref_fullscreen",
        visible = visible && card != null,
        onDismiss = onDismiss
    ) {
        val currentCard = card ?: return@StudioOverlayPortal
        BackHandler { onDismiss() }

        val isFsYouTube = currentCard.isYouTubeCard
        val isFsFbx = currentCard.isFbxModel
        val hasSecondary = !isFsYouTube && !isFsFbx && enableDoubleReferenceCards && !currentCard.secondaryFilePath.isNullOrBlank()
        val effectiveMode = if (hasSecondary) doubleDisplayMode.coerceIn(0, 2) else 0
        val activeSinglePath = if (effectiveMode == 1 && hasSecondary) currentCard.secondaryFilePath!! else currentCard.filePath

        val isFsGifCandidate = !isFsYouTube &&
            !isFsFbx &&
            currentCard.textCard == null &&
            !(effectiveMode == 2 && hasSecondary) &&
            !isValidPixelGridCode(pixelDim) &&
            blurRadius <= 0.5f &&
            activeSinglePath.isNotBlank() &&
            ImageFormatUtils.isAnimatedFile(activeSinglePath)

        var decodedGif by remember(currentCard.id, activeSinglePath, isFsGifCandidate) {
            mutableStateOf<DecodedGifFrames?>(null)
        }
        var gifIsPlaying by remember(currentCard.id, activeSinglePath) { mutableStateOf(true) }
        var gifFrameIndex by remember(currentCard.id, activeSinglePath) { mutableIntStateOf(0) }

        LaunchedEffect(activeSinglePath, isFsGifCandidate) {
            if (!isFsGifCandidate) {
                decodedGif?.recycle()
                decodedGif = null
                return@LaunchedEffect
            }
            val result = decodeAnimatedGifFrames(activeSinglePath)
            decodedGif?.recycle()
            decodedGif = result
            gifFrameIndex = 0
        }

        DisposableEffect(decodedGif) {
            val active = decodedGif
            onDispose { active?.recycle() }
        }

        LaunchedEffect(decodedGif, gifIsPlaying) {
            val gif = decodedGif ?: return@LaunchedEffect
            if (!gifIsPlaying || gif.count < 2) return@LaunchedEffect
            while (true) {
                val safeIdx = GifFrameMath.clampFrameIndex(gifFrameIndex, gif.count)
                val waitMs = gif.delaysMs.getOrElse(safeIdx) { GifFrameMath.DEFAULT_FRAME_DELAY_MS }
                    .coerceAtLeast(GifFrameMath.MIN_FRAME_DELAY_MS)
                    .toLong()
                kotlinx.coroutines.delay(waitMs)
                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, 1, gif.count)
            }
        }

        val gestureMod = if (isFsYouTube || isFsFbx) {
            Modifier
        } else {
            Modifier
                .pointerInput(currentCard.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                            swipeScope.launch { swipeOffsetX.animateTo(0f, tween(140)) }
                        }
                    )
                }
                .pointerInput(currentCard.id) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var isHorizontalSwipe = false
                        var isMultiTouch = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.isEmpty()) break

                            if (pressedChanges.size >= 2) {
                                isMultiTouch = true
                                isHorizontalSwipe = false
                                val gestureZoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                val oldZoom = zoom
                                val nextZoom = (oldZoom * gestureZoom).coerceIn(1f, 5f)
                                if (nextZoom <= 1.001f) {
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    val ratio = nextZoom / oldZoom
                                    val centerX = containerSize.width / 2f
                                    val centerY = containerSize.height / 2f
                                    val offsetX = centroid.x - centerX
                                    val offsetY = centroid.y - centerY
                                    zoom = nextZoom
                                    panX = (panX - offsetX) * ratio + offsetX + pan.x
                                    panY = (panY - offsetY) * ratio + offsetY + pan.y
                                }
                                if (swipeOffsetX.value != 0f) {
                                    swipeScope.launch { swipeOffsetX.snapTo(0f) }
                                }
                                event.changes.forEach { it.consume() }
                            } else if (!isMultiTouch) {
                                val change = pressedChanges.first()
                                val delta = change.position - change.previousPosition
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (zoom > 1.02f) {
                                    panX += delta.x
                                    panY += delta.y
                                    change.consume()
                                } else {
                                    totalDragX += delta.x
                                    totalDragY += delta.y
                                    if (!isHorizontalSwipe &&
                                        kotlin.math.abs(totalDragX) > touchSlop &&
                                        kotlin.math.abs(totalDragX) > kotlin.math.abs(totalDragY) * 1.15f
                                    ) {
                                        isHorizontalSwipe = true
                                    }
                                    if (isHorizontalSwipe) {
                                        val damped = if (latestHasMultiple) totalDragX else totalDragX * 0.25f
                                        swipeScope.launch { swipeOffsetX.snapTo(damped) }
                                        change.consume()
                                    }
                                }
                            }
                        }

                        if (!isMultiTouch && zoom <= 1.02f && isHorizontalSwipe) {
                            val vx = velocityTracker.calculateVelocity().x
                            val distThreshold = (containerSize.width * 0.20f).coerceIn(110f, 240f)
                            val swipeNext = latestHasMultiple && (
                                totalDragX <= -distThreshold ||
                                    (vx <= -650f && totalDragX < -touchSlop * 2f)
                                )
                            val swipePrev = latestHasMultiple && (
                                totalDragX >= distThreshold ||
                                    (vx >= 650f && totalDragX > touchSlop * 2f)
                                )
                            when {
                                swipeNext -> {
                                    pendingSwipeEntryDir = 1
                                    latestOnNext()
                                }
                                swipePrev -> {
                                    pendingSwipeEntryDir = -1
                                    latestOnPrev()
                                }
                                else -> {
                                    swipeScope.launch {
                                        swipeOffsetX.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            }
                        } else if (swipeOffsetX.value != 0f) {
                            swipeScope.launch { swipeOffsetX.animateTo(0f, tween(140)) }
                        }
                    }
                }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070709))
                .onSizeChanged { containerSize = it }
                .then(gestureMod)
                .testTag("ref_fullscreen_viewer")
        ) {
            val quarterTurnSwapped = (rotationDeg.roundToInt() / 90) % 2 != 0
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = panX + swipeOffsetX.value
                        translationY = panY
                        scaleX = zoom
                        scaleY = zoom
                    },
                contentAlignment = Alignment.Center
            ) {
                if (effectiveMode == 2 && hasSecondary) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            val halfW = if (quarterTurnSwapped) maxHeight else maxWidth
                            val halfH = if (quarterTurnSwapped) maxWidth else maxHeight
                            ReferenceCardArtwork(
                                filePath = currentCard.filePath,
                                pixelDim = pixelDim,
                                blurRadius = blurRadius,
                                contentDescription = strings.cardsFullscreenDesc,
                                colorFilter = grayscaleFilter,
                                decodeSizePx = 1800,
                                modifier = Modifier
                                    .requiredSize(width = halfW, height = halfH)
                                    .graphicsLayer {
                                        scaleX = mirrorScaleX
                                        rotationZ = rotationDeg
                                    }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            val halfW = if (quarterTurnSwapped) maxHeight else maxWidth
                            val halfH = if (quarterTurnSwapped) maxWidth else maxHeight
                            ReferenceCardArtwork(
                                filePath = currentCard.secondaryFilePath!!,
                                pixelDim = pixelDim,
                                blurRadius = blurRadius,
                                contentDescription = strings.cardsFullscreenDesc,
                                colorFilter = grayscaleFilter,
                                decodeSizePx = 1800,
                                modifier = Modifier
                                    .requiredSize(width = halfW, height = halfH)
                                    .graphicsLayer {
                                        scaleX = mirrorScaleX
                                        rotationZ = rotationDeg
                                    }
                            )
                        }
                    }
                } else if (isFsYouTube) {
                    var fsYtPlaying by remember(currentCard.id) { mutableStateOf(true) }
                    com.example.ui.components.YouTubeCardPlayer(
                        videoId = currentCard.youtubeVideoId.orEmpty(),
                        label = currentCard.label,
                        isPlaying = fsYtPlaying,
                        isInteractive = true,
                        onPlayRequest = { fsYtPlaying = true },
                        onStopRequest = { fsYtPlaying = false },
                        showControlsOverlay = false,
                        colorFilter = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 12.dp)
                            .aspectRatio(16f / 9f)
                    )
                } else if (isFsFbx) {
                    FbxModelViewer(
                        filePath = currentCard.filePath,
                        interactive = true,
                        showControls = true,
                        resolutionPx = 420,
                        resetOrbitLabel = strings.fbxResetOrbitLabel,
                        wireframeLabel = strings.fbxWireframeLabel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 64.dp, bottom = 24.dp, start = 8.dp, end = 8.dp)
                    )
                } else if (currentCard.textCard != null && !isValidPixelGridCode(pixelDim) && blurRadius <= 0.5f && grayscaleFilter == null) {
                    val textCard = currentCard.textCard
                    val cardAspect = textCard.aspectRatio.coerceIn(0.4f, 2.2f)
                    val displayAspect = if (quarterTurnSwapped) (1f / cardAspect).coerceIn(0.4f, 2.5f) else cardAspect
                    val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                    val drawW = if (containerRatio > displayAspect) maxHeight * displayAspect else maxWidth
                    val drawH = if (containerRatio > displayAspect) maxHeight else maxWidth / displayAspect
                    val targetW = if (quarterTurnSwapped) drawH else drawW
                    val targetH = if (quarterTurnSwapped) drawW else drawH

                    StyledTextCardContent(
                        card = textCard,
                        importedFonts = importedFonts,
                        modifier = Modifier
                            .requiredSize(width = targetW, height = targetH)
                            .graphicsLayer {
                                scaleX = mirrorScaleX
                                rotationZ = rotationDeg
                            }
                    )
                } else {
                    val targetW = if (quarterTurnSwapped) maxHeight else maxWidth
                    val targetH = if (quarterTurnSwapped) maxWidth else maxHeight
                    val activeGif = decodedGif?.takeIf { it.count >= 2 }

                    if (activeGif != null) {
                        val safeIdx = GifFrameMath.clampFrameIndex(gifFrameIndex, activeGif.count)
                        Image(
                            bitmap = activeGif.imageBitmaps[safeIdx],
                            contentDescription = strings.cardsFullscreenDesc,
                            contentScale = ContentScale.Fit,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .requiredSize(width = targetW, height = targetH)
                                .graphicsLayer {
                                    scaleX = mirrorScaleX
                                    rotationZ = rotationDeg
                                }
                        )
                    } else {
                        ReferenceCardArtwork(
                            filePath = activeSinglePath,
                            pixelDim = pixelDim,
                            blurRadius = blurRadius,
                            contentDescription = strings.cardsFullscreenDesc,
                            colorFilter = grayscaleFilter,
                            decodeSizePx = 1800,
                            modifier = Modifier
                                .requiredSize(width = targetW, height = targetH)
                                .graphicsLayer {
                                    scaleX = mirrorScaleX
                                    rotationZ = rotationDeg
                                }
                        )
                    }
                }
            }

            // Safe-area HUD container inside the edge-to-edge root window so bottom bars never clip
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isFsYouTube && showTimer && sessionState.intervalSeconds > 0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onToggleRunning,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (sessionState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (sessionState.isRunning) strings.cardsPauseDesc else strings.cardsPlayDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = formattedTime,
                                    fontFamily = timerFontFamily,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontSize = 22.sp,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (!isFsYouTube && !isFsFbx && enableDoubleReferenceCards) {
                        DoubleCardModePill(
                            hasSecondary = hasSecondary,
                            doubleDisplayMode = effectiveMode,
                            onSelectMode = onSelectDoubleDisplayMode,
                            onPickSecondary = onPickSecondaryImage,
                            onClearSecondary = onClearSecondaryImage
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("ref_fullscreen_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeBtn,
                                tint = Color.White
                            )
                        }
                    }
                }

                if (!isFsYouTube && !isFsFbx) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeGif = decodedGif?.takeIf { it.count >= 2 }
                    if (activeGif != null) {
                        GifScrubberControlBar(
                            frameCount = activeGif.count,
                            currentFrameIndex = gifFrameIndex,
                            isPlaying = gifIsPlaying,
                            onTogglePlay = { gifIsPlaying = !gifIsPlaying },
                            onStepPrev = {
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, -1, activeGif.count)
                            },
                            onStepNext = {
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, 1, activeGif.count)
                            },
                            onSeekFrame = { target ->
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.clampFrameIndex(target, activeGif.count)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                    }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleMirror) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = strings.cardsMirrorDesc,
                                tint = if (sessionState.isMirrored) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        IconButton(onClick = onRotateRight) {
                            Icon(
                                imageVector = Icons.Rounded.Rotate90DegreesCw,
                                contentDescription = strings.cardsRotateDesc,
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onToggleGrayscale) {
                            Icon(
                                imageVector = Icons.Rounded.Contrast,
                                contentDescription = strings.cardsGrayscaleDesc,
                                tint = if (sessionState.grayscaleMode) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        if (showPixelationToggle) {
                            val isPix = isValidPixelGridCode(pixelDim)
                            Surface(
                                onClick = onCyclePixelMode,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isPix) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridOn,
                                        contentDescription = strings.cardsPixelationDesc,
                                        tint = if (isPix) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (isPix) {
                                        Text(
                                            text = formatPixelGridLabel(pixelDim),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (isPix && !hideFilterSavePngButtons) {
                                IconButton(onClick = onExportPixelPng) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = strings.exportPixelPngDesc,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (showBlurToggle) {
                            val isBlurred = blurRadius > 0.5f
                            IconButton(onClick = onToggleBlur) {
                                Icon(
                                    imageVector = Icons.Rounded.BlurOn,
                                    contentDescription = strings.blurChipLabel,
                                    tint = if (isBlurred) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                            if (isBlurred && !hideFilterSavePngButtons) {
                                IconButton(onClick = onExportBlurPng) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = strings.exportBlurPngDesc,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (currentCard.textCard != null) {
                            IconButton(onClick = { onSendTextCardToTextTab(currentCard.textCard) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.sendToTextTabBtn,
                                    tint = Color.White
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
}
