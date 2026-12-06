package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.LocalStudioStrings
import androidx.compose.foundation.horizontalScroll
import com.example.model.BoardWorkspace
import com.example.model.FAN_STACK_ID
import com.example.model.ImportedFontItem
import com.example.model.POMODORO_STACK_ID
import com.example.model.ReferenceCard
import com.example.model.ReferenceStackWorkspace
import com.example.model.TextCardItem
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.ui.components.PinterestImportDialog
import com.example.ui.components.PixelatedImageHelper
import com.example.ui.components.ReferenceLibrarySheet
import com.example.ui.components.StudioOverlayPortal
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
    enableDoubleReferenceCards: Boolean = true,
    showReferenceBlackMargin: Boolean = false,
    customTimerSeconds: Int = 0,
    timerFontFamily: FontFamily = AppFontChoice.RAPIDARROWS.fontFamily,
    importedFonts: List<ImportedFontItem> = emptyList(),
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    boards: List<BoardWorkspace> = emptyList(),
    onImportUris: (List<android.net.Uri>) -> Unit,
    onSetSecondaryImage: (String, Uri) -> Unit = { _, _ -> },
    onClearSecondaryImage: (String) -> Unit = {},
    onSendStackToBoard: () -> Unit = {},
    onNextCard: () -> Unit,
    onPreviousCard: () -> Unit,
    onShuffleCards: () -> Unit,
    onDeleteCard: (String) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onToggleMirror: () -> Unit,
    onRotateRight: () -> Unit,
    onCyclePixelMode: () -> Unit,
    onToggleBlur: () -> Unit = {},
    onSelectStack: (String) -> Unit,
    onCreateStack: (String) -> Unit,
    onRenameStack: (String, String) -> Unit,
    onDeleteStack: (String) -> Unit,
    onImportCustomFont: () -> Unit = {},
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit = {},
    onImportTextBgImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportTextBgFromFile: suspend (String) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onExportTextCardPng: (TextCardItem) -> Unit = {},
    onAddTextCard: (TextCardItem, String) -> Unit = { _, _ -> },
    onUpdateTextCard: (String, TextCardItem, String) -> Unit = { _, _, _ -> },
    onSendTextCardToTextTab: (TextCardItem) -> Unit = {},
    isPinterestImporting: Boolean = false,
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
    var showCardOverlays by remember { mutableStateOf(true) }
    var editingTextCardTarget by remember { mutableStateOf<ReferenceCard?>(null) }
    var creatingTextCard by remember { mutableStateOf(false) }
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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportUris(uris)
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
    val animatedRotation = rotationAnim.value
    val animatedMirrorScale = mirrorAnim.value

    val formattedTime = remember(sessionState.remainingSeconds, sessionState.intervalSeconds, strings.cardsFreeInterval) {
        if (sessionState.intervalSeconds <= 0) {
            strings.cardsFreeInterval
        } else {
            val m = sessionState.remainingSeconds / 60
            val s = sessionState.remainingSeconds % 60
            String.format(Locale.getDefault(), "%02d:%02d", m, s)
        }
    }

    val timerProgress = remember(sessionState.remainingSeconds, sessionState.intervalSeconds) {
        if (sessionState.intervalSeconds <= 0) 0f
        else (sessionState.remainingSeconds.toFloat() / sessionState.intervalSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = timerProgress,
        animationSpec = tween(durationMillis = 300),
        label = "refTimerProgress"
    )

    val activePixelDim = if (showPixelationToggle && isValidPixelGridCode(sessionState.pixelDim)) {
        sessionState.pixelDim
    } else if (showPixelationToggle && isValidPixelGridCode(sessionState.pixelMode.gridDim)) {
        sessionState.pixelMode.gridDim
    } else {
        0
    }
    val activeBlurRadius = if (showBlurToggle) sessionState.blurRadius else 0f
    val pomodoroFillFraction = if (isPomodoroStack && sessionState.intervalSeconds > 0) {
        (1f - animatedProgress).coerceIn(0f, 1f)
    } else {
        0f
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
            (card.filePath.isNotBlank() && card.filePath !in warmedAspectKeys) ||
                (!card.secondaryFilePath.isNullOrBlank() && card.secondaryFilePath!! !in warmedAspectKeys)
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
            if (card.textCard == null && card.filePath.isNotBlank() && warmedCoilKeys.add(card.filePath)) {
                loader.enqueue(
                    buildReferenceCardImageRequest(
                        context = context,
                        filePath = card.filePath,
                        decodeSizePx = 960
                    )
                )
            }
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
            if (idx >= 3 && idx % 4 == 3) delay(12L)
        }
        if (warmedCoilKeys.size > 160) warmedCoilKeys.clear()
        if (warmedAspectKeys.size > 320) warmedAspectKeys.clear()
    }

    LaunchedEffect(displayCards.take(5).map { it.filePath to it.secondaryFilePath }, activePixelDim, activeBlurRadius) {
        if (isValidPixelGridCode(activePixelDim) || activeBlurRadius > 0.5f) {
            withContext(Dispatchers.IO) {
                displayCards.take(5).forEach { card ->
                    if (isValidPixelGridCode(activePixelDim)) {
                        PixelatedImageHelper.loadPixelatedFromFile(card.filePath, activePixelDim)
                        card.secondaryFilePath?.let { PixelatedImageHelper.loadPixelatedFromFile(it, activePixelDim) }
                    } else if (activeBlurRadius > 0.5f) {
                        PixelatedImageHelper.loadBlurredFromFile(card.filePath, activeBlurRadius)
                        card.secondaryFilePath?.let { PixelatedImageHelper.loadBlurredFromFile(it, activeBlurRadius) }
                    }
                }
            }
        }
    }

    if (showPinterestDialog) {
        PinterestImportDialog(
            isImporting = isPinterestImporting,
            onDismiss = { showPinterestDialog = false },
            onConfirmImport = { url ->
                onImportPinterestBoard(url) { ok ->
                    if (ok) showPinterestDialog = false
                }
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
            onDeleteStack = onDeleteStack,
            onSendStackToBoard = {
                onSendStackToBoard()
                showLibrarySheet = false
            },
            onDismiss = { showLibrarySheet = false }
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

    var doubleDisplayMode by remember(topCard?.id, topCard?.secondaryFilePath) {
        mutableIntStateOf(if (!topCard?.secondaryFilePath.isNullOrBlank()) 2 else 0)
    }
    val effectiveDoubleMode = if (enableDoubleReferenceCards && !topCard?.secondaryFilePath.isNullOrBlank()) {
        doubleDisplayMode.coerceIn(0, 2)
    } else {
        0
    }
    val activeTopExportPath = remember(topCard?.filePath, topCard?.secondaryFilePath, effectiveDoubleMode) {
        if (effectiveDoubleMode == 1 && !topCard?.secondaryFilePath.isNullOrBlank()) {
            topCard?.secondaryFilePath.orEmpty()
        } else {
            topCard?.filePath.orEmpty()
        }
    }

    FullscreenReferenceDialog(
        visible = showFullscreen && topCard != null,
        card = topCard,
        importedFonts = importedFonts,
        formattedTime = formattedTime,
        timerFontFamily = timerFontFamily,
        sessionState = sessionState,
        showTimer = !isFanStack,
        pixelDim = activePixelDim,
        blurRadius = activeBlurRadius,
        showPixelationToggle = showPixelationToggle,
        showBlurToggle = showBlurToggle,
        enableDoubleReferenceCards = enableDoubleReferenceCards,
        doubleDisplayMode = effectiveDoubleMode,
        onSelectDoubleDisplayMode = { doubleDisplayMode = it },
        onPickSecondaryImage = {
            topCard?.let {
                pendingSecondaryTargetCardId = it.id
                secondaryPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        },
        onClearSecondaryImage = {
            topCard?.let { onClearSecondaryImage(it.id) }
        },
        rotationDeg = animatedRotation,
        mirrorScaleX = animatedMirrorScale,
        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
        hasMultipleCards = cards.size > 1,
        onDismiss = { showFullscreen = false },
        onToggleMirror = handleToggleMirror,
        onRotateRight = handleRotateRight,
        onToggleGrayscale = onToggleGrayscale,
        onCyclePixelMode = onCyclePixelMode,
        onToggleBlur = onToggleBlur,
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

    val stackSubtitle = remember(cards.size, sessionState.completedInSession, activeStack?.name, strings) {
        val stackName = activeStack?.name?.takeIf { it.isNotBlank() }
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
        val isCompactLandscape = maxHeight < 460.dp && maxWidth > maxHeight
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
                        rotationDeg = animatedRotation,
                        mirrorScaleX = animatedMirrorScale,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        isCompact = true,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = effectiveDoubleMode,
                        showBlackMargin = showReferenceBlackMargin,
                        showOverlays = showCardOverlays,
                        onToggleOverlays = { showCardOverlays = !showCardOverlays },
                        isPomodoroMode = isPomodoroStack,
                        isFanMode = isFanStack,
                        isBlowing = isBlowing,
                        isFanWinner = isFanWinner,
                        blowingOutCardId = blowingOutCardId,
                        blowingDirection = blowingDirection,
                        pomodoroFillFraction = pomodoroFillFraction,
                        isTimerRunning = sessionState.isRunning,
                        hasTimerInterval = sessionState.intervalSeconds > 0,
                        formattedTime = formattedTime,
                        timerFontFamily = timerFontFamily,
                        onToggleRunning = onToggleRunning,
                        onSelectDoubleDisplayMode = { doubleDisplayMode = it },
                        onPickSecondaryImage = {
                            topCard?.let {
                                pendingSecondaryTargetCardId = it.id
                                secondaryPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onClearSecondaryImage = { topCard?.let { onClearSecondaryImage(it.id) } },
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onLaunchCreateTextCard = {
                            editingTextCardTarget = null
                            creatingTextCard = true
                        },
                        onEditTextCard = { target ->
                            creatingTextCard = false
                            editingTextCardTarget = target
                        },
                        onSendTextCardToTextTab = onSendTextCardToTextTab,
                        onNextCard = onNextCard,
                        onOpenFullscreen = { showFullscreen = true },
                        onDeleteCard = onDeleteCard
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
                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    creatingTextCard = true
                                },
                                modifier = Modifier.size(40.dp).testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.size(40.dp).testTag("ref_pinterest_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = strings.pinterestImportTitle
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

                    if (!isFanStack) {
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
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (sessionState.isRunning) strings.cardsPracticingBadge else strings.cardsTimerBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sessionState.isRunning) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = formattedTime,
                                        fontFamily = timerFontFamily,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontSize = 26.sp
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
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
                    }

                    if (displayCards.isNotEmpty()) {
                        ReferenceTransformDock(
                            sessionState = sessionState,
                            pixelDim = activePixelDim,
                            blurRadius = activeBlurRadius,
                            showPixelationToggle = showPixelationToggle,
                            showBlurToggle = showBlurToggle,
                            onToggleMirror = onToggleMirror,
                            onRotateRight = onRotateRight,
                            onToggleGrayscale = onToggleGrayscale,
                            onCyclePixelMode = onCyclePixelMode,
                            onToggleBlur = onToggleBlur,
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

                        ReferencePlaybackDock(
                            cardCount = displayCards.size,
                            sessionState = sessionState,
                            showPlayButton = !isFanStack,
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

                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    creatingTextCard = true
                                },
                                modifier = Modifier.testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.testTag("ref_pinterest_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = strings.pinterestImportTitle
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

                            FilledTonalIconButton(
                                onClick = {
                                    editingTextCardTarget = null
                                    creatingTextCard = true
                                },
                                modifier = Modifier.size(42.dp).testTag("create_ref_text_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { showPinterestDialog = true },
                                modifier = Modifier.size(42.dp).testTag("ref_pinterest_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = strings.pinterestImportTitle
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

                if (!isFanStack) {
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

                if (!isFanStack && (displayCards.isNotEmpty() || isPomodoroStack) && sessionState.intervalSeconds > 0) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sessionState.isRunning) strings.cardsPracticingBadge else strings.cardsTimerBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sessionState.isRunning) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = formattedTime,
                                fontFamily = timerFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                fontSize = 33.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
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
                        rotationDeg = animatedRotation,
                        mirrorScaleX = animatedMirrorScale,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        isCompact = isSquareOrShort,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = effectiveDoubleMode,
                        showBlackMargin = showReferenceBlackMargin,
                        showOverlays = showCardOverlays,
                        onToggleOverlays = { showCardOverlays = !showCardOverlays },
                        isPomodoroMode = isPomodoroStack,
                        isFanMode = isFanStack,
                        isBlowing = isBlowing,
                        isFanWinner = isFanWinner,
                        blowingOutCardId = blowingOutCardId,
                        blowingDirection = blowingDirection,
                        pomodoroFillFraction = pomodoroFillFraction,
                        isTimerRunning = sessionState.isRunning,
                        hasTimerInterval = sessionState.intervalSeconds > 0,
                        formattedTime = formattedTime,
                        timerFontFamily = timerFontFamily,
                        onToggleRunning = onToggleRunning,
                        onSelectDoubleDisplayMode = { doubleDisplayMode = it },
                        onPickSecondaryImage = {
                            topCard?.let {
                                pendingSecondaryTargetCardId = it.id
                                secondaryPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onClearSecondaryImage = { topCard?.let { onClearSecondaryImage(it.id) } },
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onLaunchCreateTextCard = {
                            editingTextCardTarget = null
                            creatingTextCard = true
                        },
                        onEditTextCard = { target ->
                            creatingTextCard = false
                            editingTextCardTarget = target
                        },
                        onSendTextCardToTextTab = onSendTextCardToTextTab,
                        onNextCard = onNextCard,
                        onOpenFullscreen = { showFullscreen = true },
                        onDeleteCard = onDeleteCard
                    )
                }

                if (displayCards.isNotEmpty()) {
                    Spacer(Modifier.height(if (isSquareOrShort) 6.dp else 10.dp))

                    ReferenceTransformDock(
                        sessionState = sessionState,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        showPixelationToggle = showPixelationToggle,
                        showBlurToggle = showBlurToggle,
                        onToggleMirror = handleToggleMirror,
                        onRotateRight = handleRotateRight,
                        onToggleGrayscale = onToggleGrayscale,
                        onCyclePixelMode = onCyclePixelMode,
                        onToggleBlur = onToggleBlur,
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

                    ReferencePlaybackDock(
                        cardCount = displayCards.size,
                        sessionState = sessionState,
                        showPlayButton = !isFanStack,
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
private fun PomodoroLiquidWaveOverlay(
    fillFraction: Float,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val waveColor = MaterialTheme.colorScheme.primary
    val secondaryWaveColor = MaterialTheme.colorScheme.secondary
    val infiniteTransition = rememberInfiniteTransition(label = "pomodoroLiquidWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val effectiveFill = if (isRunning) fillFraction.coerceIn(0.05f, 1f) else fillFraction.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        if (effectiveFill <= 0.005f || size.width <= 0f || size.height <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val baseY = h * (1f - effectiveFill)
        val amp = (6.dp.toPx()).coerceAtMost(h * 0.045f) * if (effectiveFill >= 0.985f) 0.25f else 1f
        val step = (w / 32f).coerceAtLeast(6f)

        val backPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w + step) {
                val clampedX = x.coerceAtMost(w)
                val y = (baseY + sin((clampedX / w) * 2.2f * PI.toFloat() - phase * 0.85f + 1.2f) * amp * 0.85f)
                    .coerceIn(0f, h)
                lineTo(clampedX, y)
                x += step
            }
            lineTo(w, h)
            close()
        }
        drawPath(path = backPath, color = secondaryWaveColor.copy(alpha = 0.16f))

        val frontPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w + step) {
                val clampedX = x.coerceAtMost(w)
                val y = (baseY + sin((clampedX / w) * 2.5f * PI.toFloat() + phase) * amp)
                    .coerceIn(0f, h)
                lineTo(clampedX, y)
                x += step
            }
            lineTo(w, h)
            close()
        }
        drawPath(path = frontPath, color = waveColor.copy(alpha = 0.24f))

        val crestPath = Path().apply {
            var x = 0f
            var started = false
            while (x <= w + step) {
                val clampedX = x.coerceAtMost(w)
                val y = (baseY + sin((clampedX / w) * 2.5f * PI.toFloat() + phase) * amp)
                    .coerceIn(0f, h)
                if (!started) {
                    moveTo(clampedX, y)
                    started = true
                } else {
                    lineTo(clampedX, y)
                }
                x += step
            }
        }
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
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        for (i in 0..5) {
            val yFrac = 0.16f + i * 0.135f
            val baseY = h * yFrac
            val xOffset = ((progress + i * 0.21f) % 1f) * (w + 140.dp.toPx()) - 70.dp.toPx()
            val streakLen = (68 + (i % 3) * 26).dp.toPx()
            val p = Path().apply {
                moveTo(xOffset - streakLen, baseY)
                quadraticTo(
                    xOffset - streakLen * 0.45f,
                    baseY - 14.dp.toPx(),
                    xOffset,
                    baseY + 4.dp.toPx()
                )
            }
            drawPath(
                path = p,
                color = windColor.copy(alpha = 0.42f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun ReferenceCardStackArea(
    cards: List<ReferenceCard>,
    importedFonts: List<ImportedFontItem>,
    rotationDeg: Float,
    mirrorScaleX: Float,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    isCompact: Boolean,
    enableDoubleReferenceCards: Boolean,
    doubleDisplayMode: Int,
    showBlackMargin: Boolean,
    showOverlays: Boolean,
    onToggleOverlays: () -> Unit,
    isPomodoroMode: Boolean = false,
    isFanMode: Boolean = false,
    isBlowing: Boolean = false,
    isFanWinner: Boolean = false,
    blowingOutCardId: String? = null,
    blowingDirection: Float = 1f,
    pomodoroFillFraction: Float = 0f,
    isTimerRunning: Boolean = false,
    hasTimerInterval: Boolean = false,
    formattedTime: String = "",
    timerFontFamily: FontFamily = AppFontChoice.RAPIDARROWS.fontFamily,
    onToggleRunning: () -> Unit = {},
    onSelectDoubleDisplayMode: (Int) -> Unit,
    onPickSecondaryImage: () -> Unit,
    onClearSecondaryImage: () -> Unit,
    onLaunchImport: () -> Unit,
    onLaunchCreateTextCard: () -> Unit,
    onEditTextCard: (ReferenceCard) -> Unit,
    onSendTextCardToTextTab: (TextCardItem) -> Unit = {},
    onNextCard: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDeleteCard: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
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
                        fillFraction = pomodoroFillFraction,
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
                    Text(
                        text = formattedTime.ifBlank { strings.cardsFreeInterval },
                        fontFamily = timerFontFamily,
                        style = MaterialTheme.typography.displaySmall,
                        fontSize = if (isCompact) 36.sp else 44.sp,
                        color = MaterialTheme.colorScheme.onSurface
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
                    SwipeableReferenceCard(
                        card = card,
                        importedFonts = importedFonts,
                        depthIndex = depthIndex,
                        rotationDeg = if (depthIndex == 0) rotationDeg else 0f,
                        mirrorScaleX = if (depthIndex == 0) mirrorScaleX else 1f,
                        grayscaleFilter = grayscaleFilter,
                        pixelDim = pixelDim,
                        blurRadius = blurRadius,
                        enableDoubleReferenceCards = enableDoubleReferenceCards,
                        doubleDisplayMode = if (depthIndex == 0) doubleDisplayMode else 0,
                        showBlackMargin = showBlackMargin,
                        showOverlays = showOverlays,
                        onToggleOverlays = onToggleOverlays,
                        isPomodoroMode = isPomodoroMode,
                        isWinnerCard = isFanWinner && depthIndex == 0,
                        isBeingBlownAway = isFanMode && blowingOutCardId == card.id,
                        blowingDirection = blowingDirection,
                        pomodoroFillFraction = pomodoroFillFraction,
                        isTimerRunning = isTimerRunning,
                        hasTimerInterval = hasTimerInterval,
                        onSelectDoubleDisplayMode = onSelectDoubleDisplayMode,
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
    sessionState: ReferenceSessionState,
    pixelDim: Int,
    blurRadius: Float,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean,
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
                colors = if (sessionState.isMirrored) {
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
                colors = if (sessionState.grayscaleMode) {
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
                if (isPixelActive) {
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
                if (isBlurActive) {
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
    sessionState: ReferenceSessionState,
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
                    enabled = sessionState.intervalSeconds > 0,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("ref_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (sessionState.isRunning) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = if (sessionState.isRunning) strings.cardsPauseDesc else strings.cardsPlayDesc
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

private data class CardBodyRenderState(
    val card: ReferenceCard,
    val importedFonts: List<ImportedFontItem>,
    val depthIndex: Int,
    val rotationDeg: Float,
    val mirrorScaleX: Float,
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
    val pomodoroFillFraction: Float,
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
    rotationDeg: Float,
    mirrorScaleX: Float,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    enableDoubleReferenceCards: Boolean,
    doubleDisplayMode: Int,
    showBlackMargin: Boolean,
    showOverlays: Boolean,
    onToggleOverlays: () -> Unit,
    isPomodoroMode: Boolean = false,
    isWinnerCard: Boolean = false,
    isBeingBlownAway: Boolean = false,
    blowingDirection: Float = 1f,
    pomodoroFillFraction: Float = 0f,
    isTimerRunning: Boolean = false,
    hasTimerInterval: Boolean = false,
    onSelectDoubleDisplayMode: (Int) -> Unit,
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

    val latestDepthIndex by rememberUpdatedState(depthIndex)
    val latestCanSwipe by rememberUpdatedState(canSwipe)
    val latestOnOpenFullscreen by rememberUpdatedState(onOpenFullscreen)
    val latestOnSwipedAway by rememberUpdatedState(onSwipedAway)
    val latestOnToggleOverlays by rememberUpdatedState(onToggleOverlays)
    val latestOnSelectDoubleDisplayMode by rememberUpdatedState(onSelectDoubleDisplayMode)
    val latestOnPickSecondaryImage by rememberUpdatedState(onPickSecondaryImage)
    val latestOnClearSecondaryImage by rememberUpdatedState(onClearSecondaryImage)
    val latestOnEditTextCard by rememberUpdatedState(onEditTextCard)
    val latestOnSendToTextTab by rememberUpdatedState(onSendToTextTab)
    val latestOnDelete by rememberUpdatedState(onDelete)

    val gestureModifier = Modifier
        .pointerInput(card.id) {
            detectTapGestures(
                onTap = {
                    if (latestDepthIndex == 0 && !awaitingRemovalAfterSwipe) {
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
                if (latestDepthIndex != 0 || awaitingRemovalAfterSwipe) return@detectDragGestures
                change.consume()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    offsetX.snapTo(offsetX.value + dragAmount.x)
                    offsetY.snapTo(offsetY.value + dragAmount.y * 0.36f)
                }
            }
        }

    val quarterTurnSwapped = (rotationDeg.roundToInt() / 90) % 2 != 0
    val isTextCard = card.textCard != null
    val hasSecondary = !isTextCard && enableDoubleReferenceCards && !card.secondaryFilePath.isNullOrBlank()
    val effectiveMode = if (hasSecondary) doubleDisplayMode.coerceIn(0, 2) else 0
    val activeSinglePath = if (effectiveMode == 1 && hasSecondary) card.secondaryFilePath!! else card.filePath
    val singleAspect = if (isTextCard && !showBlackMargin) {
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
            rotationDeg = rotationDeg,
            mirrorScaleX = mirrorScaleX,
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
            pomodoroFillFraction = pomodoroFillFraction,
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
                        if (state.effectiveMode == 2 && state.hasSecondary) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clipToBounds(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val halfW = if (state.quarterTurnSwapped) maxHeight else maxWidth
                                    val halfH = if (state.quarterTurnSwapped) maxWidth else maxHeight
                                    ReferenceCardArtwork(
                                        filePath = state.card.filePath,
                                        pixelDim = state.pixelDim,
                                        blurRadius = state.blurRadius,
                                        contentDescription = bodyStrings.cardsTitle,
                                        colorFilter = state.grayscaleFilter,
                                        modifier = Modifier
                                            .requiredSize(width = halfW, height = halfH)
                                            .graphicsLayer {
                                                scaleX = state.mirrorScaleX
                                                rotationZ = state.rotationDeg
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
                                    val halfW = if (state.quarterTurnSwapped) maxHeight else maxWidth
                                    val halfH = if (state.quarterTurnSwapped) maxWidth else maxHeight
                                    ReferenceCardArtwork(
                                        filePath = state.card.secondaryFilePath!!,
                                        pixelDim = state.pixelDim,
                                        blurRadius = state.blurRadius,
                                        contentDescription = bodyStrings.cardsTitle,
                                        colorFilter = state.grayscaleFilter,
                                        modifier = Modifier
                                            .requiredSize(width = halfW, height = halfH)
                                            .graphicsLayer {
                                                scaleX = state.mirrorScaleX
                                                rotationZ = state.rotationDeg
                                            }
                                    )
                                }
                            }
                        } else if (bodyIsTextCard && !isValidPixelGridCode(state.pixelDim) && state.blurRadius <= 0.5f && state.grayscaleFilter == null) {
                            val targetW = if (state.quarterTurnSwapped) maxHeight else maxWidth
                            val targetH = if (state.quarterTurnSwapped) maxWidth else maxHeight
                            StyledTextCardContent(
                                card = state.card.textCard!!,
                                importedFonts = state.importedFonts,
                                modifier = Modifier
                                    .requiredSize(width = targetW, height = targetH)
                                    .graphicsLayer {
                                        scaleX = state.mirrorScaleX
                                        rotationZ = state.rotationDeg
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
                                        scaleX = state.mirrorScaleX
                                        rotationZ = state.rotationDeg
                                    }
                            )
                        }

                        if (state.depthIndex == 0 && state.isPomodoroMode && state.hasTimerInterval) {
                            PomodoroLiquidWaveOverlay(
                                fillFraction = state.pomodoroFillFraction,
                                isRunning = state.isTimerRunning,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (state.depthIndex == 0) {
                            if (!state.sideButtonsOutside) {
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

                            if (state.showOverlays && state.enableDoubleReferenceCards && !bodyIsTextCard) {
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
                            }

                            if (state.showOverlays && !state.sideButtonsOutside) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                visible = state.showTapHint && state.showOverlays,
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

        if (sideButtonsOutside) {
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
private fun FullscreenReferenceDialog(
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

    StudioOverlayPortal(
        key = "ref_fullscreen",
        visible = visible && card != null,
        onDismiss = onDismiss
    ) {
        val currentCard = card ?: return@StudioOverlayPortal
        BackHandler { onDismiss() }

        val hasSecondary = enableDoubleReferenceCards && !currentCard.secondaryFilePath.isNullOrBlank()
        val effectiveMode = if (hasSecondary) doubleDisplayMode.coerceIn(0, 2) else 0
        val activeSinglePath = if (effectiveMode == 1 && hasSecondary) currentCard.secondaryFilePath!! else currentCard.filePath

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070709))
                .onSizeChanged { containerSize = it }
                .pointerInput(currentCard.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        }
                    )
                }
                .pointerInput(currentCard.id) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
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
                    }
                }
        ) {
            val quarterTurnSwapped = (rotationDeg.roundToInt() / 90) % 2 != 0
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = panX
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
                    if (showTimer && sessionState.intervalSeconds > 0) {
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

                    if (enableDoubleReferenceCards) {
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
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeBtn,
                                tint = Color.White
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter),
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
                        if (hasMultipleCards) {
                            IconButton(onClick = onPreviousCard) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.cardsPrevDesc,
                                    tint = Color.White
                                )
                            }
                        }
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
                            if (isPix) {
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
                            if (isBlurred) {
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
                        if (hasMultipleCards) {
                            IconButton(onClick = onNextCard) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.cardsNextDesc,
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
