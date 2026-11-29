package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import coil.compose.AsyncImage
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.AppFontChoice
import com.example.data.LocalStudioStrings
import androidx.compose.foundation.horizontalScroll
import com.example.model.ReferenceCard
import com.example.model.ReferenceStackWorkspace
import com.example.ui.components.PixelatedImageHelper
import com.example.ui.components.ReferenceLibrarySheet
import com.example.ui.components.StudioOverlayPortal
import com.example.ui.viewmodel.ReferenceSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReferenceStackScreen(
    cards: List<ReferenceCard>,
    stacks: List<ReferenceStackWorkspace>,
    activeStack: ReferenceStackWorkspace?,
    sessionState: ReferenceSessionState,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean = true,
    timerFontFamily: FontFamily = AppFontChoice.LIBRE_CASLON_CONDENSED.fontFamily,
    onImportUris: (List<android.net.Uri>) -> Unit,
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
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    var showFullscreen by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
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
        if (gridDim !in 2..24) return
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
            pixelPngCreateDocLauncher.launch("wiggle_pixel_${gridDim}x${gridDim}_${System.currentTimeMillis()}.png")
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

    val intervals = remember(strings.cardsFreeInterval) {
        listOf(
            30 to "30s",
            60 to "1m",
            120 to "2m",
            300 to "5m",
            600 to "10m",
            0 to strings.cardsFreeInterval
        )
    }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val animatedRotation by animateFloatAsState(
        targetValue = sessionState.rotationQuarterTurns * 90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "refImageRotation"
    )
    val animatedMirrorScale by animateFloatAsState(
        targetValue = if (sessionState.isMirrored) -1f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "refImageMirror"
    )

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

    val activePixelDim = if (showPixelationToggle && sessionState.pixelDim in 2..24) {
        sessionState.pixelDim
    } else if (showPixelationToggle && sessionState.pixelMode.gridDim in 2..24) {
        sessionState.pixelMode.gridDim
    } else {
        0
    }
    val activeBlurRadius = if (showBlurToggle) sessionState.blurRadius else 0f

    if (showLibrarySheet) {
        ReferenceLibrarySheet(
            stacks = stacks,
            activeStackId = activeStack?.id.orEmpty(),
            onSelectStack = { stackId ->
                onSelectStack(stackId)
                showLibrarySheet = false
            },
            onCreateStack = onCreateStack,
            onRenameStack = onRenameStack,
            onDeleteStack = onDeleteStack,
            onDismiss = { showLibrarySheet = false }
        )
    }

    val topCard = cards.firstOrNull()
    FullscreenReferenceDialog(
        visible = showFullscreen && topCard != null,
        card = topCard,
        formattedTime = formattedTime,
        sessionState = sessionState,
        pixelDim = activePixelDim,
        blurRadius = activeBlurRadius,
        showPixelationToggle = showPixelationToggle,
        showBlurToggle = showBlurToggle,
        rotationDeg = animatedRotation,
        mirrorScaleX = animatedMirrorScale,
        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
        hasMultipleCards = cards.size > 1,
        onDismiss = { showFullscreen = false },
        onToggleMirror = onToggleMirror,
        onRotateRight = onRotateRight,
        onToggleGrayscale = onToggleGrayscale,
        onCyclePixelMode = onCyclePixelMode,
        onToggleBlur = onToggleBlur,
        onExportPixelPng = {
            if (topCard != null && activePixelDim in 2..24) {
                exportPixelatedCardPng(topCard.filePath, activePixelDim)
            }
        },
        onExportBlurPng = {
            if (topCard != null && activeBlurRadius > 0.5f) {
                exportBlurredCardPng(topCard.filePath, activeBlurRadius)
            }
        },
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
                        cards = cards,
                        rotationDeg = animatedRotation,
                        mirrorScaleX = animatedMirrorScale,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        isCompact = true,
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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

                    if (cards.isNotEmpty() && sessionState.intervalSeconds > 0) {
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

                    if (cards.isNotEmpty()) {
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
                                if (topCard != null && activePixelDim in 2..24) {
                                    exportPixelatedCardPng(topCard.filePath, activePixelDim)
                                }
                            },
                            onExportBlurPng = {
                                if (topCard != null && activeBlurRadius > 0.5f) {
                                    exportBlurredCardPng(topCard.filePath, activeBlurRadius)
                                }
                            },
                            onOpenFullscreen = { showFullscreen = true },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ReferencePlaybackDock(
                            cardCount = cards.size,
                            sessionState = sessionState,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = hPad, vertical = headerVPad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.cardsTitle,
                            style = if (isSquareOrShort) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stackSubtitle,
                            style = if (isSquareOrShort) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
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

                if (cards.isNotEmpty() && sessionState.intervalSeconds > 0) {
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
                        cards = cards,
                        rotationDeg = animatedRotation,
                        mirrorScaleX = animatedMirrorScale,
                        grayscaleFilter = if (sessionState.grayscaleMode) grayscaleFilter else null,
                        pixelDim = activePixelDim,
                        blurRadius = activeBlurRadius,
                        isCompact = isSquareOrShort,
                        onLaunchImport = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onNextCard = onNextCard,
                        onOpenFullscreen = { showFullscreen = true },
                        onDeleteCard = onDeleteCard
                    )
                }

                if (cards.isNotEmpty()) {
                    Spacer(Modifier.height(if (isSquareOrShort) 6.dp else 10.dp))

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
                            if (topCard != null && activePixelDim in 2..24) {
                                exportPixelatedCardPng(topCard.filePath, activePixelDim)
                            }
                        },
                        onExportBlurPng = {
                            if (topCard != null && activeBlurRadius > 0.5f) {
                                exportBlurredCardPng(topCard.filePath, activeBlurRadius)
                            }
                        },
                        onOpenFullscreen = { showFullscreen = true },
                        modifier = Modifier
                            .padding(horizontal = hPad)
                            .widthIn(max = 520.dp)
                    )

                    Spacer(Modifier.height(if (isSquareOrShort) 6.dp else 8.dp))

                    ReferencePlaybackDock(
                        cardCount = cards.size,
                        sessionState = sessionState,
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
private fun ReferenceCardStackArea(
    cards: List<ReferenceCard>,
    rotationDeg: Float,
    mirrorScaleX: Float,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    isCompact: Boolean,
    onLaunchImport: () -> Unit,
    onNextCard: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDeleteCard: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    if (cards.isEmpty()) {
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
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 22.dp else 28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(if (isCompact) 10.dp else 16.dp))
                Text(
                    text = strings.cardsEmptyTitle,
                    style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                if (!isCompact) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.cardsEmptyDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(if (isCompact) 12.dp else 20.dp))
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
                    Spacer(Modifier.width(8.dp))
                    Text(strings.cardsImportBtn)
                }
            }
        }
    } else {
        val visibleCards = cards.take(3).reversed()
        visibleCards.forEach { card ->
            val depthIndex = cards.indexOf(card)
            key(card.id) {
                SwipeableReferenceCard(
                    card = card,
                    depthIndex = depthIndex,
                    rotationDeg = if (depthIndex == 0) rotationDeg else 0f,
                    mirrorScaleX = if (depthIndex == 0) mirrorScaleX else 1f,
                    grayscaleFilter = grayscaleFilter,
                    pixelDim = if (depthIndex == 0) pixelDim else 0,
                    blurRadius = if (depthIndex == 0) blurRadius else 0f,
                    onSwipedAway = onNextCard,
                    onOpenFullscreen = onOpenFullscreen,
                    onDelete = { onDeleteCard(card.id) },
                    modifier = Modifier.fillMaxSize()
                )
            }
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
    onOpenFullscreen: () -> Unit,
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
                val isPixelActive = pixelDim in 2..24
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
                                text = "${pixelDim}×${pixelDim}",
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

            IconButton(
                onClick = onOpenFullscreen,
                modifier = Modifier.testTag("ref_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = strings.cardsFullscreenDesc
                )
            }
        }
    }
}

@Composable
private fun ReferencePlaybackDock(
    cardCount: Int,
    sessionState: ReferenceSessionState,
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

@Composable
private fun ReferenceCardArtwork(
    filePath: String,
    pixelDim: Int,
    blurRadius: Float,
    contentDescription: String,
    colorFilter: ColorFilter?,
    modifier: Modifier = Modifier
) {
    val isPixel = pixelDim in 2..24
    val isBlurred = blurRadius > 0.5f

    if (!isPixel && !isBlurred) {
        AsyncImage(
            model = File(filePath),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else if (isPixel) {
        val gridDim = pixelDim.coerceIn(2, 24)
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
            Box(modifier = modifier.background(Color(0xFF0D0D10)))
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
            Box(modifier = modifier.background(Color(0xFF0D0D10)))
        }
    }
}

@Composable
private fun SwipeableReferenceCard(
    card: ReferenceCard,
    depthIndex: Int,
    rotationDeg: Float,
    mirrorScaleX: Float,
    grayscaleFilter: ColorFilter?,
    pixelDim: Int,
    blurRadius: Float,
    onSwipedAway: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    var showTapHint by remember(card.id) { mutableStateOf(true) }
    LaunchedEffect(card.id, depthIndex) {
        if (depthIndex == 0) {
            showTapHint = true
            delay(3000L)
            showTapHint = false
        }
    }

    val targetScale by animateFloatAsState(
        targetValue = 1f - depthIndex * 0.045f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "stackScale"
    )
    val targetTranslateY by animateFloatAsState(
        targetValue = depthIndex * 26f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "stackOffsetY"
    )
    val restingTilt = when (depthIndex) {
        1 -> -2.2f
        2 -> 2.4f
        else -> 0f
    }

    LaunchedEffect(depthIndex) {
        if (depthIndex == 0) {
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
        }
    }

    val gestureModifier = if (depthIndex == 0) {
        Modifier
            .pointerInput(card.id) {
                detectTapGestures(onTap = { onOpenFullscreen() })
            }
            .pointerInput(card.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) > 220f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                                val dir = if (offsetX.value > 0f) 1100f else -1100f
                                offsetX.animateTo(dir, tween(220))
                                onSwipedAway()
                            } else {
                                launch { offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                                launch { offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { offsetX.animateTo(0f, spring()) }
                            launch { offsetY.animateTo(0f, spring()) }
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        offsetX.snapTo(offsetX.value + dragAmount.x)
                        offsetY.snapTo(offsetY.value + dragAmount.y * 0.4f)
                    }
                }
            }
    } else {
        Modifier
    }

    val quarterTurnSwapped = (rotationDeg.roundToInt() / 90) % 2 != 0

    Surface(
        modifier = modifier
            .graphicsLayer {
                translationX = if (depthIndex == 0) offsetX.value else 0f
                translationY = (if (depthIndex == 0) offsetY.value else 0f) + targetTranslateY
                scaleX = targetScale
                scaleY = targetScale
                rotationZ = if (depthIndex == 0) (offsetX.value / 28f).coerceIn(-16f, 16f) else restingTilt
            }
            .then(gestureModifier),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0D0D10),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = (10 - depthIndex * 3).dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            val targetW = if (quarterTurnSwapped) maxHeight else maxWidth
            val targetH = if (quarterTurnSwapped) maxWidth else maxHeight

            val strings = LocalStudioStrings.current
            ReferenceCardArtwork(
                filePath = card.filePath,
                pixelDim = pixelDim,
                blurRadius = blurRadius,
                contentDescription = strings.cardsTitle,
                colorFilter = grayscaleFilter,
                modifier = Modifier
                    .requiredSize(width = targetW, height = targetH)
                    .graphicsLayer {
                        scaleX = mirrorScaleX
                        rotationZ = rotationDeg
                    }
            )

            if (depthIndex == 0) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = onOpenFullscreen,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = strings.cardsFullscreenDesc,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.cardsDeleteDesc,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showTapHint,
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
                            text = strings.cardsTapFullscreenHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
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
    formattedTime: String,
    sessionState: ReferenceSessionState,
    pixelDim: Int,
    blurRadius: Float,
    showPixelationToggle: Boolean,
    showBlurToggle: Boolean,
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
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val targetW = if (quarterTurnSwapped) maxHeight else maxWidth
                val targetH = if (quarterTurnSwapped) maxWidth else maxHeight

                ReferenceCardArtwork(
                    filePath = currentCard.filePath,
                    pixelDim = pixelDim,
                    blurRadius = blurRadius,
                    contentDescription = strings.cardsFullscreenDesc,
                    colorFilter = grayscaleFilter,
                    modifier = Modifier
                        .requiredSize(width = targetW, height = targetH)
                        .graphicsLayer {
                            translationX = panX
                            translationY = panY
                            scaleX = zoom * mirrorScaleX
                            scaleY = zoom
                            rotationZ = rotationDeg
                        }
                )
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
                    if (sessionState.intervalSeconds > 0) {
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
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontSize = 22.sp,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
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
                            val isPix = pixelDim in 2..24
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
                                            text = "${pixelDim}×${pixelDim}",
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
