package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.CoroutineStart
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.CharacterLibraryState
import com.example.data.FileMetaCache
import com.example.data.LocalStudioStrings
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.CharacterCardItem
import com.example.model.CharacterPaletteGenerator
import com.example.model.CharacterRefLibrary
import com.example.model.ColorHarmonyEngine
import com.example.model.MAX_CHARACTER_COLORS
import com.example.model.MAX_CHARACTER_IMAGES
import com.example.model.MIN_CHARACTER_COLORS
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.toComposeColorOrNull
import com.example.ui.components.CharacterCardPngExporter
import com.example.ui.components.CharacterColorEditDialog
import com.example.ui.components.CharacterImagePreviewOverlay
import com.example.ui.components.CharacterLibraryOverlay
import com.example.ui.components.CharacterMiniRefLibraryPanel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.localizedName
import com.example.ui.components.sampleBitmapHexAtTouch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SwatchDragAxis {
    NONE,
    REORDER_Y,
    DELETE_LEFT,
    SWIPE_DECK
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction.coerceIn(0f, 1f)

@Composable
fun CharactersScreen(
    state: CharacterLibraryState,
    onSelectCard: (String) -> Unit,
    onReorderCardsById: (List<String>) -> Unit,
    onNextCard: () -> Unit,
    onPreviousCard: () -> Unit,
    onCreateCard: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onDeleteCard: (String) -> Unit,
    onRandomizePalette: () -> Unit,
    onApplyExtractedPalette: (List<String>) -> Boolean,
    onAddColor: (String?) -> Boolean,
    onRemoveColor: (String) -> Boolean,
    onToggleLockColor: (String) -> Unit,
    onUpdateColorHex: (String, String) -> Unit,
    onMoveColor: (Int, Int) -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateDescription: (String) -> Unit,
    onAddImageUris: (List<Uri>) -> Unit,
    onReplaceImageAtIndex: (Int, Uri) -> Unit,
    onSelectActiveImage: (Int) -> Unit,
    onStepActiveImage: (Int) -> Unit,
    onRemoveImageAtIndex: (Int) -> Unit,
    onSelectLibrary: (String) -> Unit,
    onCreateLibrary: (String) -> Unit,
    onRenameLibrary: (String, String) -> Unit,
    onDuplicateLibrary: (String) -> Unit = {},
    onDeleteLibrary: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    characterRefLibraries: List<CharacterRefLibrary> = emptyList(),
    organizerFolders: List<OrganizerFolder> = emptyList(),
    organizerItems: List<OrganizedImageItem> = emptyList(),
    onCreateCharRefTag: (String, String, String?) -> Unit = { _, _, _ -> },
    onDeleteCharRefTag: (String, String) -> Unit = { _, _ -> },
    onAddCharRefPhotos: (String, List<Uri>, String, List<String>) -> Unit = { _, _, _, _ -> },
    onAddCharRefFromOrganizer: (String, List<OrganizedImageItem>, String, List<String>) -> Unit = { _, _, _, _ -> },
    onToggleCharRefTag: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteCharRefItem: (String, String) -> Unit = { _, _ -> },
    onSaveImageFraming: (cardId: String, imagePath: String, zoom: Float, panFracX: Float, panFracY: Float, fitInside: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    paletteRatio: Float = 0.50f,
    onPaletteRatioChange: (Float) -> Unit = {},
    panelRatio: Float = 0.58f,
    onPanelRatioChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    // Automatically clear text cursor/focus whenever the soft keyboard is dismissed.
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (wasImeVisible && !imeVisible) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = imeVisible
    }

    val activeLibrary = remember(state.libraries, state.activeLibraryId) {
        state.libraries.firstOrNull { it.id == state.activeLibraryId } ?: state.libraries.first()
    }
    val cards = activeLibrary.cards
    val activeIndex = remember(cards, state.activeCardId) {
        cards.indexOfFirst { it.id == state.activeCardId }.coerceAtLeast(0)
    }
    val activeCard = cards.getOrNull(activeIndex) ?: cards.first()
    val activeCharRefLib = remember(characterRefLibraries, activeCard.id) {
        characterRefLibraries.firstOrNull { it.characterId == activeCard.id }
    }
    val activeImagePaths = remember(activeCard.imagePaths, activeCard.imagePath) {
        activeCard.resolvedImagePaths.filter { FileMetaCache.exists(it) }
    }
    val activeImageIndex = activeCard.resolvedActiveImageIndex
        .coerceIn(0, (activeImagePaths.size - 1).coerceAtLeast(0))
    val activeCurrentImagePath = activeImagePaths.getOrNull(activeImageIndex)
    val hasActiveImage = activeCurrentImagePath != null

    var selectedSwatchId by rememberSaveable(activeCard.id) { mutableStateOf<String?>(null) }
    var hideColors by rememberSaveable { mutableStateOf(false) }
    var showRatioControls by rememberSaveable { mutableStateOf(false) }
    var localPaletteRatio by remember(paletteRatio) { mutableFloatStateOf(paletteRatio.coerceIn(0.18f, 0.52f)) }
    var localPanelRatio by remember(panelRatio) { mutableFloatStateOf(panelRatio.coerceIn(0.30f, 0.74f)) }
    var showRefLibraryBelowName by rememberSaveable { mutableStateOf(false) }
    var showLibraryOverlay by rememberSaveable { mutableStateOf(false) }
    var showImagePreview by rememberSaveable { mutableStateOf(false) }
    var editingSwatchId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingReplaceImageIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingExportCard by remember { mutableStateOf<CharacterCardItem?>(null) }
    var pendingDeleteSwatchId by remember { mutableStateOf<String?>(null) }

    // Eyedropper state for sampling directly from the character card's image.
    var eyedropperActive by remember(activeCard.id) { mutableStateOf(false) }
    var sampledHex by remember(activeCard.id) { mutableStateOf<String?>(null) }
    var isExtractingPalette by remember { mutableStateOf(false) }

    LaunchedEffect(hasActiveImage) {
        if (!hasActiveImage && eyedropperActive) {
            eyedropperActive = false
            sampledHex = null
        }
    }

    if (eyedropperActive && !showImagePreview && !showLibraryOverlay && editingSwatchId == null) {
        BackHandler {
            eyedropperActive = false
            sampledHex = null
        }
    }

    // Keep text fields responsive locally while debouncing persistence in ViewModel.
    var nameDraft by remember(activeCard.id) { mutableStateOf(activeCard.name) }
    var descDraft by remember(activeCard.id) { mutableStateOf(activeCard.description) }
    LaunchedEffect(activeCard.id, activeCard.name) {
        if (nameDraft != activeCard.name) nameDraft = activeCard.name
    }
    LaunchedEffect(activeCard.id, activeCard.description) {
        if (descDraft != activeCard.description) descDraft = activeCard.description
    }

    val multiPickLimit = remember { safeMultiPhotoPickLimit(MAX_CHARACTER_IMAGES) }
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = multiPickLimit)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddImageUris(uris)
        }
    }

    val replacePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idx = pendingReplaceImageIndex
        pendingReplaceImageIndex = null
        if (uri != null && idx != null) {
            onReplaceImageAtIndex(idx, uri)
        }
    }

    val pngCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val cardToExport = pendingExportCard
        pendingExportCard = null
        if (uri != null && cardToExport != null) {
            scope.launch {
                CharacterCardPngExporter.saveToGalleryOrUri(
                    context = context,
                    card = cardToExport,
                    targetUri = uri,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        }
    }

    fun launchAddImagesPicker() {
        focusManager.clearFocus(force = true)
        if (activeImagePaths.size >= MAX_CHARACTER_IMAGES) {
            onShowMessage(strings.charactersMaxImagesMsg)
            return
        }
        multiPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchReplaceImagePicker(index: Int) {
        focusManager.clearFocus(force = true)
        pendingReplaceImageIndex = index
        replacePhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun triggerExtractPalette() {
        focusManager.clearFocus(force = true)
        val path = activeCurrentImagePath
        if (path.isNullOrBlank() || !File(path).exists()) {
            onShowMessage(strings.charactersNeedImageMsg)
            return
        }
        if (isExtractingPalette) return
        isExtractingPalette = true
        scope.launch {
            try {
                val lockedHexes = activeCard.swatches.filter { it.isLocked }.map { it.hex }
                val unlockedCount = (activeCard.swatches.size - lockedHexes.size)
                    .coerceAtLeast(1)
                ColorHarmonyEngine.extractCharacterPaletteFromFile(
                    filePath = path,
                    count = unlockedCount,
                    excludeHexes = lockedHexes
                )
                    .onSuccess { extracted ->
                        if (onApplyExtractedPalette(extracted)) {
                            StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                            onShowMessage(strings.charactersExtractPaletteSuccessMsg)
                        }
                    }
                    .onFailure {
                        onShowMessage(it.localizedMessage ?: strings.charactersNeedImageMsg)
                    }
            } finally {
                isExtractingPalette = false
            }
        }
    }

    fun triggerExportPng() {
        focusManager.clearFocus(force = true)
        val snapshot = activeCard.copy(name = nameDraft, description = descDraft)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                CharacterCardPngExporter.saveToGalleryOrUri(
                    context = context,
                    card = snapshot,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingExportCard = snapshot
            pngCreateDocLauncher.launch("wiggle_character_${System.currentTimeMillis()}.png")
        }
    }

    fun copyHexToClipboard(hex: String) {
        val upper = hex.uppercase()
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Color", upper))
        }
        onShowMessage("${strings.charactersColorCopiedMsg}: $upper")
    }

    fun applySampledToSelected(hex: String) {
        val targetId = selectedSwatchId
            ?: activeCard.swatches.firstOrNull { !it.isLocked }?.id
            ?: activeCard.swatches.firstOrNull()?.id
            ?: return
        onUpdateColorHex(targetId, hex)
        StudioSoundEngine.play(StudioSoundCue.WHEEL_TICK)
    }

    fun addSampledColor(hex: String) {
        if (onAddColor(hex)) {
            StudioSoundEngine.play(StudioSoundCue.WHEEL_TICK)
        }
    }

    if (showLibraryOverlay) {
        CharacterLibraryOverlay(
            libraries = state.libraries,
            activeLibrary = activeLibrary,
            activeCardId = activeCard.id,
            onSelectLibrary = onSelectLibrary,
            onCreateLibrary = onCreateLibrary,
            onRenameLibrary = onRenameLibrary,
            onDuplicateLibrary = onDuplicateLibrary,
            onDeleteLibrary = onDeleteLibrary,
            onSelectCard = { id ->
                selectedSwatchId = null
                eyedropperActive = false
                sampledHex = null
                onSelectCard(id)
            },
            onReorderCardsById = onReorderCardsById,
            onCreateCard = {
                selectedSwatchId = null
                eyedropperActive = false
                sampledHex = null
                onCreateCard()
            },
            onDeleteCard = onDeleteCard,
            onDismiss = { showLibraryOverlay = false }
        )
    }

    if (showImagePreview && activeImagePaths.isNotEmpty()) {
        CharacterImagePreviewOverlay(
            imagePaths = activeImagePaths,
            activeIndex = activeImageIndex,
            title = activeCard.name.ifBlank { strings.tabCharacters },
            hasSelectedSwatch = selectedSwatchId != null || activeCard.swatches.isNotEmpty(),
            canAddSwatch = activeCard.swatches.size < MAX_CHARACTER_COLORS,
            onSelectIndex = onSelectActiveImage,
            onApplySampledHex = ::applySampledToSelected,
            onAddSampledHex = ::addSampledColor,
            onCopyHex = { hex -> onShowMessage("${strings.charactersColorCopiedMsg}: ${hex.uppercase()}") },
            onAddImages = ::launchAddImagesPicker,
            onReplaceImage = ::launchReplaceImagePicker,
            onRemoveImage = onRemoveImageAtIndex,
            onDismiss = { showImagePreview = false }
        )
    }

    editingSwatchId?.let { swId ->
        val sw = activeCard.swatches.firstOrNull { it.id == swId }
        if (sw != null) {
            CharacterColorEditDialog(
                initialHex = sw.hex,
                onDismiss = { editingSwatchId = null },
                onApply = { updatedHex ->
                    onUpdateColorHex(sw.id, updatedHex)
                    editingSwatchId = null
                }
            )
        } else {
            editingSwatchId = null
        }
    }

    pendingDeleteSwatchId?.let { targetSwatchId ->
        ConfirmDeleteDialog(
            onConfirm = {
                if (onRemoveColor(targetSwatchId)) {
                    if (selectedSwatchId == targetSwatchId) selectedSwatchId = null
                    onShowMessage(strings.charactersColorDeletedMsg)
                }
                pendingDeleteSwatchId = null
            },
            onDismiss = { pendingDeleteSwatchId = null }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus(force = true)
                if (selectedSwatchId != null && !eyedropperActive) {
                    selectedSwatchId = null
                }
            }
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
        val isCompactHeight = maxHeight < 640.dp
        val hPad = if (isLandscape) 16.dp else 18.dp
        val showSubtitle = cards.size > 1 || state.libraries.size > 1
        val subtitleText = "${activeLibrary.localizedName(strings)} · ${activeIndex + 1}/${cards.size}"

        val dockBlock: @Composable (Modifier, Boolean) -> Unit = { dockMod, compact ->
            if (eyedropperActive) {
                CharacterEyedropperDock(
                    sampledHex = sampledHex,
                    canApply = selectedSwatchId != null || activeCard.swatches.isNotEmpty(),
                    canAddColor = activeCard.swatches.size < MAX_CHARACTER_COLORS,
                    compact = compact,
                    onApplyColor = ::applySampledToSelected,
                    onAddColor = ::addSampledColor,
                    onCopyHex = ::copyHexToClipboard,
                    onClose = {
                        eyedropperActive = false
                        sampledHex = null
                    },
                    modifier = dockMod
                )
            } else {
                CharacterActionDock(
                    canAddColor = activeCard.swatches.size < MAX_CHARACTER_COLORS,
                    hasImage = hasActiveImage,
                    eyedropperActive = eyedropperActive,
                    compact = compact,
                    onAddColor = {
                        focusManager.clearFocus(force = true)
                        if (onAddColor(null)) {
                            StudioSoundEngine.play(StudioSoundCue.WHEEL_TICK)
                        }
                    },
                    onRandomize = {
                        focusManager.clearFocus(force = true)
                        StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                        onRandomizePalette()
                    },
                    onExtractPalette = ::triggerExtractPalette,
                    onToggleEyedropper = {
                        focusManager.clearFocus(force = true)
                        if (!hasActiveImage) {
                            onShowMessage(strings.charactersNeedImageMsg)
                        } else {
                            eyedropperActive = !eyedropperActive
                            if (!eyedropperActive) sampledHex = null
                        }
                    },
                    onSaveToLibrary = {
                        focusManager.clearFocus(force = true)
                        onSaveToLibrary()
                        onShowMessage(strings.charactersSavedMsg)
                    },
                    onExportPng = ::triggerExportPng,
                    modifier = dockMod
                )
            }
        }

        val effPanelRatio = localPanelRatio.coerceIn(0.30f, 0.74f)

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(effPanelRatio)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CharactersHeaderRow(
                        title = strings.tabCharacters,
                        subtitle = if (showSubtitle) subtitleText else null,
                        compact = true,
                        hideColors = hideColors,
                        showRatioControls = showRatioControls,
                        onToggleRatioControls = {
                            focusManager.clearFocus(force = true)
                            showRatioControls = !showRatioControls
                        },
                        onToggleHideColors = {
                            focusManager.clearFocus(force = true)
                            hideColors = !hideColors
                            if (hideColors) {
                                selectedSwatchId = null
                            }
                        },
                        onOpenLibrary = {
                            focusManager.clearFocus(force = true)
                            showLibraryOverlay = true
                        },
                        onNewCard = {
                            focusManager.clearFocus(force = true)
                            StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                            selectedSwatchId = null
                            eyedropperActive = false
                            sampledHex = null
                            onCreateCard()
                        }
                    )

                    if (showRatioControls) {
                        CharacterSplitRatioBar(
                            showPaletteSection = !hideColors,
                            paletteRatio = localPaletteRatio,
                            onPaletteRatioChange = { next ->
                                val clamped = next.coerceIn(0.18f, 0.52f)
                                localPaletteRatio = clamped
                                onPaletteRatioChange(clamped)
                            },
                            panelRatio = localPanelRatio,
                            onPanelRatioChange = { next ->
                                val clamped = next.coerceIn(0.30f, 0.74f)
                                localPanelRatio = clamped
                                onPanelRatioChange(clamped)
                            },
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    CharacterStackCardDeck(
                        cards = cards,
                        activeIndex = activeIndex,
                        hideColors = hideColors,
                        paletteRatio = localPaletteRatio,
                        onSaveImageFraming = onSaveImageFraming,
                        selectedSwatchId = selectedSwatchId,
                        eyedropperActive = eyedropperActive,
                        sampledHex = sampledHex,
                        onSampledHexChange = { sampledHex = it },
                        onSelectSwatch = { id ->
                            focusManager.clearFocus(force = true)
                            selectedSwatchId = if (selectedSwatchId == id) null else id
                        },
                        onEditSwatch = { id ->
                            focusManager.clearFocus(force = true)
                            editingSwatchId = id
                        },
                        onCopyHex = ::copyHexToClipboard,
                        onToggleLock = onToggleLockColor,
                        onMoveSwatch = onMoveColor,
                        onRemoveSwatch = { id ->
                            pendingDeleteSwatchId = id
                        },
                        onImageClick = {
                            focusManager.clearFocus(force = true)
                            if (hasActiveImage) {
                                showImagePreview = true
                            } else {
                                launchAddImagesPicker()
                            }
                        },
                        onAddImages = ::launchAddImagesPicker,
                        onStepImage = onStepActiveImage,
                        onSwipeNext = {
                            focusManager.clearFocus(force = true)
                            selectedSwatchId = null
                            eyedropperActive = false
                            sampledHex = null
                            StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                            onNextCard()
                        },
                        onSwipePrev = {
                            focusManager.clearFocus(force = true)
                            selectedSwatchId = null
                            eyedropperActive = false
                            sampledHex = null
                            StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                            onPreviousCard()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f - effPanelRatio)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    dockBlock(Modifier.fillMaxWidth(), true)

                    CharacterNameFieldCard(
                        value = nameDraft,
                        placeholder = strings.charactersNamePlaceholder,
                        compact = true,
                        onDone = { focusManager.clearFocus(force = true) },
                        onValueChange = {
                            nameDraft = it
                            onUpdateName(it)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    CharacterBottomPanelSwitcher(
                        showRefLibrary = showRefLibraryBelowName,
                        refCount = activeCharRefLib?.items?.size ?: 0,
                        compact = true,
                        onSelectMode = { refMode ->
                            focusManager.clearFocus(force = true)
                            showRefLibraryBelowName = refMode
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showRefLibraryBelowName) {
                        CharacterMiniRefLibraryPanel(
                            characterId = activeCard.id,
                            characterName = activeCard.name,
                            library = activeCharRefLib,
                            organizerFolders = organizerFolders,
                            organizerItems = organizerItems,
                            onCreateTag = { tagName, colorHex ->
                                onCreateCharRefTag(activeCard.id, tagName, colorHex)
                            },
                            onDeleteTag = { tagId ->
                                onDeleteCharRefTag(activeCard.id, tagId)
                            },
                            onAddPhotosFromUris = { uris, tagIds ->
                                onAddCharRefPhotos(activeCard.id, uris, activeCard.name, tagIds)
                            },
                            onAddFromOrganizerItems = { picked, tagIds ->
                                onAddCharRefFromOrganizer(activeCard.id, picked, activeCard.name, tagIds)
                            },
                            onToggleItemTag = { itemId, tagId ->
                                onToggleCharRefTag(activeCard.id, itemId, tagId)
                            },
                            onDeleteItem = { itemId ->
                                onDeleteCharRefItem(activeCard.id, itemId)
                            },
                            minCellSize = 68.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        CharacterDescriptionFieldCard(
                            value = descDraft,
                            placeholder = strings.charactersDescPlaceholder,
                            onValueChange = {
                                descDraft = it
                                onUpdateDescription(it)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        } else {
            val deckWeight = effPanelRatio
            val bottomWeight = 1f - effPanelRatio
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad, vertical = if (isCompactHeight) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
            ) {
                CharactersHeaderRow(
                    title = strings.tabCharacters,
                    subtitle = if (showSubtitle) subtitleText else null,
                    compact = isCompactHeight,
                    hideColors = hideColors,
                    showRatioControls = showRatioControls,
                    onToggleRatioControls = {
                        focusManager.clearFocus(force = true)
                        showRatioControls = !showRatioControls
                    },
                    onToggleHideColors = {
                        focusManager.clearFocus(force = true)
                        hideColors = !hideColors
                        if (hideColors) {
                            selectedSwatchId = null
                        }
                    },
                    onOpenLibrary = {
                        focusManager.clearFocus(force = true)
                        showLibraryOverlay = true
                    },
                    onNewCard = {
                        focusManager.clearFocus(force = true)
                        StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                        selectedSwatchId = null
                        eyedropperActive = false
                        sampledHex = null
                        onCreateCard()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                )

                if (showRatioControls) {
                    CharacterSplitRatioBar(
                        showPaletteSection = !hideColors,
                        paletteRatio = localPaletteRatio,
                        onPaletteRatioChange = { next ->
                            val clamped = next.coerceIn(0.18f, 0.52f)
                            localPaletteRatio = clamped
                            onPaletteRatioChange(clamped)
                        },
                        panelRatio = localPanelRatio,
                        onPanelRatioChange = { next ->
                            val clamped = next.coerceIn(0.30f, 0.74f)
                            localPanelRatio = clamped
                            onPanelRatioChange(clamped)
                        },
                        compact = isCompactHeight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    )
                }

                CharacterStackCardDeck(
                    cards = cards,
                    activeIndex = activeIndex,
                    hideColors = hideColors,
                    paletteRatio = localPaletteRatio,
                    onSaveImageFraming = onSaveImageFraming,
                    selectedSwatchId = selectedSwatchId,
                    eyedropperActive = eyedropperActive,
                    sampledHex = sampledHex,
                    onSampledHexChange = { sampledHex = it },
                    onSelectSwatch = { id ->
                        focusManager.clearFocus(force = true)
                        selectedSwatchId = if (selectedSwatchId == id) null else id
                    },
                    onEditSwatch = { id ->
                        focusManager.clearFocus(force = true)
                        editingSwatchId = id
                    },
                    onCopyHex = ::copyHexToClipboard,
                    onToggleLock = onToggleLockColor,
                    onMoveSwatch = onMoveColor,
                    onRemoveSwatch = { id ->
                        pendingDeleteSwatchId = id
                    },
                    onImageClick = {
                        focusManager.clearFocus(force = true)
                        if (hasActiveImage) {
                            showImagePreview = true
                        } else {
                            launchAddImagesPicker()
                        }
                    },
                    onAddImages = ::launchAddImagesPicker,
                    onStepImage = onStepActiveImage,
                    onSwipeNext = {
                        focusManager.clearFocus(force = true)
                        selectedSwatchId = null
                        eyedropperActive = false
                        sampledHex = null
                        StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                        onNextCard()
                    },
                    onSwipePrev = {
                        focusManager.clearFocus(force = true)
                        selectedSwatchId = null
                        eyedropperActive = false
                        sampledHex = null
                        StudioSoundEngine.play(StudioSoundCue.CARD_SWIPE)
                        onPreviousCard()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .weight(deckWeight)
                )

                dockBlock(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    isCompactHeight
                )

                CharacterNameFieldCard(
                    value = nameDraft,
                    placeholder = strings.charactersNamePlaceholder,
                    compact = isCompactHeight,
                    onDone = { focusManager.clearFocus(force = true) },
                    onValueChange = {
                        nameDraft = it
                        onUpdateName(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                )

                CharacterBottomPanelSwitcher(
                    showRefLibrary = showRefLibraryBelowName,
                    refCount = activeCharRefLib?.items?.size ?: 0,
                    compact = true,
                    onSelectMode = { refMode ->
                        focusManager.clearFocus(force = true)
                        showRefLibraryBelowName = refMode
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                )

                if (showRefLibraryBelowName) {
                    CharacterMiniRefLibraryPanel(
                        characterId = activeCard.id,
                        characterName = activeCard.name,
                        library = activeCharRefLib,
                        organizerFolders = organizerFolders,
                        organizerItems = organizerItems,
                        onCreateTag = { tagName, colorHex ->
                            onCreateCharRefTag(activeCard.id, tagName, colorHex)
                        },
                        onDeleteTag = { tagId ->
                            onDeleteCharRefTag(activeCard.id, tagId)
                        },
                        onAddPhotosFromUris = { uris, tagIds ->
                            onAddCharRefPhotos(activeCard.id, uris, activeCard.name, tagIds)
                        },
                        onAddFromOrganizerItems = { picked, tagIds ->
                            onAddCharRefFromOrganizer(activeCard.id, picked, activeCard.name, tagIds)
                        },
                        onToggleItemTag = { itemId, tagId ->
                            onToggleCharRefTag(activeCard.id, itemId, tagId)
                        },
                        onDeleteItem = { itemId ->
                            onDeleteCharRefItem(activeCard.id, itemId)
                        },
                        minCellSize = 62.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .weight(bottomWeight)
                            .heightIn(min = 72.dp)
                    )
                } else {
                    CharacterDescriptionFieldCard(
                        value = descDraft,
                        placeholder = strings.charactersDescPlaceholder,
                        onValueChange = {
                            descDraft = it
                            onUpdateDescription(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .weight(bottomWeight)
                            .heightIn(min = 56.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterBottomPanelSwitcher(
    showRefLibrary: Boolean,
    refCount: Int,
    compact: Boolean,
    onSelectMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val descBg = if (!showRefLibrary) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            val descFg = if (!showRefLibrary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val refBg = if (showRefLibrary) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            val refFg = if (showRefLibrary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                onClick = { onSelectMode(false) },
                shape = RoundedCornerShape(14.dp),
                color = descBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("characters_desc_mode_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = descFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = strings.charactersDescModeBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (!showRefLibrary) FontWeight.Bold else FontWeight.Medium,
                        color = descFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                onClick = { onSelectMode(true) },
                shape = RoundedCornerShape(14.dp),
                color = refBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("characters_ref_lib_mode_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Collections,
                        contentDescription = null,
                        tint = refFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (refCount > 0) "${strings.charactersRefLibModeBtn} ($refCount)" else strings.charactersRefLibModeBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (showRefLibrary) FontWeight.Bold else FontWeight.Medium,
                        color = refFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterSplitRatioBar(
    showPaletteSection: Boolean,
    paletteRatio: Float,
    onPaletteRatioChange: (Float) -> Unit,
    panelRatio: Float,
    onPanelRatioChange: (Float) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val palettePct = (paletteRatio * 100f).roundToInt()
    val panelPct = (panelRatio * 100f).roundToInt()
    Surface(
        modifier = modifier.testTag("characters_palette_ratio_bar"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (compact) 168.dp else 240.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showPaletteSection) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.charactersPaletteRatioLabel}: $palettePct% / ${100 - palettePct}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0.22f, 0.35f, 0.50f).forEach { preset ->
                            val active = abs(paletteRatio - preset) < 0.025f
                            FilterChip(
                                selected = active,
                                onClick = { onPaletteRatioChange(preset) },
                                label = { Text("${(preset * 100f).roundToInt()}%") },
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("characters_ratio_preset_${(preset * 100f).roundToInt()}")
                            )
                        }
                    }
                }
                Slider(
                    value = paletteRatio,
                    onValueChange = onPaletteRatioChange,
                    valueRange = 0.18f..0.52f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("characters_palette_ratio_slider")
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.charactersPanelRatioLabel}: $panelPct% / ${100 - panelPct}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0.38f, 0.58f, 0.72f).forEach { preset ->
                        val active = abs(panelRatio - preset) < 0.025f
                        FilterChip(
                            selected = active,
                            onClick = { onPanelRatioChange(preset) },
                            label = { Text("${(preset * 100f).roundToInt()}%") },
                            modifier = Modifier
                                .height(28.dp)
                                .testTag("characters_panel_ratio_preset_${(preset * 100f).roundToInt()}")
                        )
                    }
                }
            }
            Slider(
                value = panelRatio,
                onValueChange = onPanelRatioChange,
                valueRange = 0.30f..0.74f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("characters_panel_ratio_slider")
            )
        }
    }
}

@Composable
private fun CharactersHeaderRow(
    title: String,
    subtitle: String?,
    compact: Boolean,
    hideColors: Boolean,
    showRatioControls: Boolean,
    onToggleRatioControls: () -> Unit,
    onToggleHideColors: () -> Unit,
    onOpenLibrary: () -> Unit,
    onNewCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val btnSize = if (compact) 40.dp else 44.dp
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onToggleRatioControls,
                colors = if (showRatioControls) {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButtonDefaults.filledTonalIconButtonColors()
                },
                modifier = Modifier
                    .size(btnSize)
                    .testTag("characters_palette_ratio_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = strings.charactersPanelRatioLabel,
                    modifier = Modifier.size(20.dp)
                )
            }
            FilledTonalIconButton(
                onClick = onToggleHideColors,
                colors = if (hideColors) {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButtonDefaults.filledTonalIconButtonColors()
                },
                modifier = Modifier
                    .size(btnSize)
                    .testTag("characters_toggle_image_only_button")
            ) {
                Icon(
                    imageVector = if (hideColors) Icons.Rounded.Image else Icons.Rounded.Palette,
                    contentDescription = if (hideColors) strings.charactersShowColorsDesc else strings.charactersHideColorsDesc,
                    modifier = Modifier.size(20.dp)
                )
            }
            FilledTonalIconButton(
                onClick = onOpenLibrary,
                modifier = Modifier
                    .size(btnSize)
                    .testTag("characters_library_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmarks,
                    contentDescription = strings.charactersLibraryTitle,
                    modifier = Modifier.size(20.dp)
                )
            }
            FilledTonalIconButton(
                onClick = onNewCard,
                modifier = Modifier
                    .size(btnSize)
                    .testTag("characters_new_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SentimentSatisfied,
                    contentDescription = strings.charactersNewCardDesc,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun CharacterStackCardDeck(
    cards: List<CharacterCardItem>,
    activeIndex: Int,
    hideColors: Boolean,
    paletteRatio: Float,
    onSaveImageFraming: (cardId: String, imagePath: String, zoom: Float, panFracX: Float, panFracY: Float, fitInside: Boolean) -> Unit,
    selectedSwatchId: String?,
    eyedropperActive: Boolean,
    sampledHex: String?,
    onSampledHexChange: (String?) -> Unit,
    onSelectSwatch: (String) -> Unit,
    onEditSwatch: (String) -> Unit,
    onCopyHex: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveSwatch: (Int, Int) -> Unit,
    onRemoveSwatch: (String) -> Unit,
    onImageClick: () -> Unit,
    onAddImages: () -> Unit,
    onStepImage: (Int) -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val swipeOffsetX = remember { Animatable(0f) }
    var isExiting by remember { mutableStateOf(false) }
    var pendingExitFromId by remember { mutableStateOf<String?>(null) }
    var latchedExitRight by remember { mutableStateOf<Boolean?>(null) }

    val activeCard = cards[activeIndex]
    var isTopCardEditingZoom by remember(activeCard.id) { mutableStateOf(false) }
    val handoffJustCompleted = pendingExitFromId != null && activeCard.id != pendingExitFromId
    val canSwipeDeck = cards.size > 1 && !eyedropperActive && !isExiting && !isTopCardEditingZoom

    val latestCanSwipe by rememberUpdatedState(canSwipeDeck)
    val latestActiveCardId by rememberUpdatedState(activeCard.id)
    val latestOnSwipeNext by rememberUpdatedState(onSwipeNext)
    val latestOnSwipePrev by rememberUpdatedState(onSwipePrev)

    // Hold the exited offset until activeCard.id actually advances so the outgoing card never
    // snaps back to x = 0 for a frame before the ViewModel state propagates.
    LaunchedEffect(activeCard.id, pendingExitFromId, cards.size) {
        val pending = pendingExitFromId
        if (pending != null) {
            if (activeCard.id != pending || cards.size <= 1) {
                swipeOffsetX.snapTo(0f)
                pendingExitFromId = null
                latchedExitRight = null
                isExiting = false
            } else {
                // Defensive reset in case a swipe callback cannot advance the active card.
                delay(350L)
                if (pendingExitFromId == pending) {
                    swipeOffsetX.snapTo(0f)
                    pendingExitFromId = null
                    latchedExitRight = null
                    isExiting = false
                }
            }
        } else if (!isExiting && swipeOffsetX.value != 0f) {
            swipeOffsetX.snapTo(0f)
        }
    }

    val backCount = (cards.size - 1).coerceIn(0, 2)
    val depthBottomPad = when (backCount) {
        2 -> 18.dp
        1 -> 11.dp
        else -> 0.dp
    }
    val depthSidePad = if (backCount > 0) 6.dp else 0.dp
    val cardShape = RoundedCornerShape(28.dp)

    BoxWithConstraints(
        modifier = modifier
            .padding(start = depthSidePad, end = depthSidePad, top = 2.dp, bottom = depthBottomPad),
        contentAlignment = Alignment.Center
    ) {
        val cardSlotSize = IntSize(
            width = if (constraints.hasBoundedWidth) constraints.maxWidth else 0,
            height = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        )
        val deckWidthPx = (if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 600f)
            .coerceAtLeast(120f)
        val latestDeckWidthPx by rememberUpdatedState(deckWidthPx)

        fun handleDeckDragDelta(deltaX: Float) {
            if (!latestCanSwipe || isExiting) return
            val maxShift = latestDeckWidthPx * 1.15f
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                if (!isExiting) {
                    swipeOffsetX.snapTo((swipeOffsetX.value + deltaX).coerceIn(-maxShift, maxShift))
                }
            }
        }

        fun handleDeckDragEnd() {
            if (isExiting) return
            val widthPx = latestDeckWidthPx
            val threshold = widthPx * 0.22f
            val cur = swipeOffsetX.value
            val exitingCardId = latestActiveCardId
            scope.launch {
                if (isExiting) return@launch
                when {
                    latestCanSwipe && cur < -threshold -> {
                        isExiting = true
                        latchedExitRight = false
                        try {
                            swipeOffsetX.animateTo(
                                targetValue = -widthPx * 1.48f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )
                            pendingExitFromId = exitingCardId
                            latestOnSwipeNext()
                        } catch (e: CancellationException) {
                            isExiting = false
                            latchedExitRight = null
                            pendingExitFromId = null
                            throw e
                        }
                    }
                    latestCanSwipe && cur > threshold -> {
                        isExiting = true
                        latchedExitRight = true
                        try {
                            swipeOffsetX.animateTo(
                                targetValue = widthPx * 1.48f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )
                            pendingExitFromId = exitingCardId
                            latestOnSwipePrev()
                        } catch (e: CancellationException) {
                            isExiting = false
                            latchedExitRight = null
                            pendingExitFromId = null
                            throw e
                        }
                    }
                    else -> {
                        swipeOffsetX.animateTo(
                            0f,
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
            }
        }

        fun handleDeckDragCancel() {
            if (isExiting) return
            scope.launch {
                if (!isExiting) {
                    swipeOffsetX.animateTo(
                        0f,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    )
                }
            }
        }

        // Read swipeOffsetX inside derivedStateOf / graphicsLayer / drawBehind so dragging cards
        // never triggers composable-body recompositions of all 3 card subtrees per frame.
        val draggingRight by remember(handoffJustCompleted, latchedExitRight) {
            derivedStateOf {
                if (handoffJustCompleted) {
                    false
                } else {
                    latchedExitRight ?: (swipeOffsetX.value > 8f)
                }
            }
        }

        // Render all visible stack slots with unified key(slotCard.id) nodes so promoting the next
        // card reuses its exact Compose subtree and Coil AsyncImage without a 1-frame flash.
        val count = cards.size
        val denomPx = (deckWidthPx * 0.56f).coerceAtLeast(120f)
        for (depth in backCount downTo 0) {
            val targetIdx = when {
                depth == 0 -> activeIndex
                draggingRight -> (activeIndex - depth + count * 2) % count
                else -> (activeIndex + depth) % count
            }
            val slotCard = cards[targetIdx]
            val isTop = depth == 0

            val restScale = 1f - depth * 0.045f
            val promotedScale = 1f - (depth - 1).coerceAtLeast(0) * 0.045f
            val restYDp = depth * 12f
            val promotedYDp = (depth - 1).coerceAtLeast(0) * 12f
            val restTilt = when (depth) {
                1 -> -2.2f
                2 -> 2.4f
                else -> 0f
            }
            val promotedTilt = when (depth - 1) {
                1 -> -2.2f
                else -> 0f
            }
            val staticElevationDp = when (depth) {
                0 -> 6f
                1 -> 3f
                else -> 1.5f
            }
            val scrimProvider: () -> Float = remember(isTop, depth, handoffJustCompleted, denomPx) {
                if (isTop) {
                    { 0f }
                } else {
                    {
                        val eff = if (handoffJustCompleted) 0f else swipeOffsetX.value
                        val prog = (abs(eff) / denomPx).coerceIn(0f, 1f)
                        lerpFloat(depth * 0.14f, (depth - 1) * 0.14f, prog)
                    }
                }
            }

            key(slotCard.id) {
                CharacterSplitCardSurface(
                    card = slotCard,
                    isInteractive = isTop,
                    hideColors = hideColors,
                    paletteRatio = paletteRatio,
                    onSaveImageFraming = onSaveImageFraming,
                    onEditingZoomChange = { editing -> if (isTop) isTopCardEditingZoom = editing },
                    scrimAlphaProvider = scrimProvider,
                    knownCardSize = cardSlotSize,
                    canSwipeDeck = isTop && canSwipeDeck,
                    selectedSwatchId = if (isTop) selectedSwatchId else null,
                    eyedropperActive = isTop && eyedropperActive,
                    sampledHex = if (isTop) sampledHex else null,
                    onSampledHexChange = onSampledHexChange,
                    onDeckDragDelta = ::handleDeckDragDelta,
                    onDeckDragEnd = ::handleDeckDragEnd,
                    onDeckDragCancel = ::handleDeckDragCancel,
                    onSelectSwatch = onSelectSwatch,
                    onEditSwatch = onEditSwatch,
                    onCopyHex = onCopyHex,
                    onToggleLock = onToggleLock,
                    onMoveSwatch = onMoveSwatch,
                    onRemoveSwatch = onRemoveSwatch,
                    onImageClick = onImageClick,
                    onAddImages = onAddImages,
                    onStepImage = onStepImage,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex((backCount - depth).toFloat())
                        .graphicsLayer {
                            val eff = if (handoffJustCompleted) 0f else swipeOffsetX.value
                            val prog = (abs(eff) / denomPx).coerceIn(0f, 1f)
                            val dragFraction = (eff / deckWidthPx).coerceIn(-1.5f, 1.5f)
                            val curScale = if (isTop) 1f else lerpFloat(restScale, promotedScale, prog)
                            val curYDp = if (isTop) 0f else lerpFloat(restYDp, promotedYDp, prog)
                            val curTilt = if (isTop) dragFraction * 7.5f else lerpFloat(restTilt, promotedTilt, prog)
                            translationX = if (isTop) eff else 0f
                            translationY = if (isTop) {
                                abs(dragFraction) * 18.dp.toPx()
                            } else {
                                curYDp.dp.toPx()
                            }
                            scaleX = curScale
                            scaleY = curScale
                            rotationZ = curTilt
                            shadowElevation = staticElevationDp.dp.toPx()
                            shape = cardShape
                            clip = false
                            alpha = 1f
                        }
                        .then(if (isTop) Modifier.testTag("character_active_card") else Modifier)
                )
            }
        }
    }
}

@Composable
private fun CharacterSplitCardSurface(
    card: CharacterCardItem,
    isInteractive: Boolean,
    hideColors: Boolean,
    paletteRatio: Float,
    onSaveImageFraming: (cardId: String, imagePath: String, zoom: Float, panFracX: Float, panFracY: Float, fitInside: Boolean) -> Unit,
    onEditingZoomChange: (Boolean) -> Unit,
    scrimAlphaProvider: () -> Float,
    knownCardSize: IntSize,
    canSwipeDeck: Boolean,
    selectedSwatchId: String?,
    eyedropperActive: Boolean,
    sampledHex: String?,
    onSampledHexChange: (String?) -> Unit,
    onDeckDragDelta: (Float) -> Unit,
    onDeckDragEnd: () -> Unit,
    onDeckDragCancel: () -> Unit,
    onSelectSwatch: (String) -> Unit,
    onEditSwatch: (String) -> Unit,
    onCopyHex: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveSwatch: (Int, Int) -> Unit,
    onRemoveSwatch: (String) -> Unit,
    onImageClick: () -> Unit,
    onAddImages: () -> Unit,
    onStepImage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val density = LocalDensity.current
    val cardShape = RoundedCornerShape(28.dp)
    var measuredCardSize by remember { mutableStateOf(IntSize.Zero) }
    val cardSize = if (measuredCardSize.width > 0 && measuredCardSize.height > 0) {
        measuredCardSize
    } else {
        knownCardSize
    }
    var imagePaneSize by remember { mutableStateOf(IntSize.Zero) }

    val swatches = card.swatches
    val effectivePaletteRatio = if (hideColors) 0f else paletteRatio.coerceIn(0.18f, 0.52f)
    val canDeleteSwatch = swatches.size > MIN_CHARACTER_COLORS
    val slotHeightPx = if (swatches.isNotEmpty() && cardSize.height > 0) {
        cardSize.height.toFloat() / swatches.size.toFloat()
    } else 120f
    val halfWidthPx = cardSize.width * effectivePaletteRatio.coerceAtLeast(0.25f)

    // In-card zoom/pan + multi-image state for the character image pane
    val existingImages = remember(card.imagePaths, card.imagePath) {
        card.resolvedImagePaths.filter { FileMetaCache.exists(it) }
    }
    val totalImages = existingImages.size
    val activeImgIdx = card.resolvedActiveImageIndex.coerceIn(0, (totalImages - 1).coerceAtLeast(0))
    val imgPath = existingImages.getOrNull(activeImgIdx)
    val imgFile = remember(imgPath) { imgPath?.let(::File) }
    val hasImage = imgFile != null
    val savedFraming = remember(card.id, imgPath, card.imageFramings) {
        card.framingForPath(imgPath)
    }
    var imageZoom by remember(card.id, imgPath) { mutableFloatStateOf(savedFraming.zoom.coerceIn(0.45f, 5f)) }
    var imagePanFracX by remember(card.id, imgPath) { mutableFloatStateOf(savedFraming.panFracX) }
    var imagePanFracY by remember(card.id, imgPath) { mutableFloatStateOf(savedFraming.panFracY) }
    var fitInsideCard by remember(card.id, imgPath) { mutableStateOf(savedFraming.fitInside) }
    var isEditingZoom by remember(card.id, imgPath) { mutableStateOf(false) }

    LaunchedEffect(savedFraming, isEditingZoom) {
        if (!isEditingZoom) {
            imageZoom = savedFraming.zoom.coerceIn(0.45f, 5f)
            imagePanFracX = savedFraming.panFracX
            imagePanFracY = savedFraming.panFracY
            fitInsideCard = savedFraming.fitInside
        }
    }
    LaunchedEffect(isInteractive, isEditingZoom) {
        onEditingZoomChange(isInteractive && isEditingZoom)
    }

    val imagePanX = if (imagePaneSize.width > 0) imagePanFracX * imagePaneSize.width else 0f
    val imagePanY = if (imagePaneSize.height > 0) imagePanFracY * imagePaneSize.height else 0f

    // Eyedropper bitmap & loupe coordinate state (only loaded while eyedropperActive)
    var samplingBitmap by remember(imgPath) { mutableStateOf<Bitmap?>(null) }
    var eyedropperTouchPos by remember(card.id, eyedropperActive) { mutableStateOf<Offset?>(null) }
    var eyedropperTouching by remember(card.id, eyedropperActive) { mutableStateOf(false) }

    LaunchedEffect(imgPath, eyedropperActive) {
        if (eyedropperActive && !imgPath.isNullOrBlank() && samplingBitmap == null) {
            samplingBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(imgPath)
                    if (!f.exists()) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(imgPath, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 800) sample *= 2
                    BitmapFactory.decodeFile(imgPath, BitmapFactory.Options().apply { inSampleSize = sample })
                }.getOrNull()
            }
        }
    }
    DisposableEffect(imgPath) {
        onDispose {
            samplingBitmap?.let { bmp -> if (!bmp.isRecycled) bmp.recycle() }
            samplingBitmap = null
        }
    }

    // Swatch drag state — hit-box stays stationary during drag; visual child translates smoothly at 100% opacity!
    val dragScope = rememberCoroutineScope()
    var draggingSwatchId by remember(card.id) { mutableStateOf<String?>(null) }
    var dragStartTopPx by remember(card.id) { mutableFloatStateOf(0f) }
    var dragVisualDeltaY by remember(card.id) { mutableFloatStateOf(0f) }
    var dragOffsetX by remember(card.id) { mutableFloatStateOf(0f) }
    var activeDragAxis by remember(card.id) { mutableStateOf(SwatchDragAxis.NONE) }
    var lastTapSwatchId by remember(card.id) { mutableStateOf<String?>(null) }
    var lastTapTimeMs by remember(card.id) { mutableStateOf(0L) }
    var imagePaneCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(isInteractive) {
        if (!isInteractive) {
            draggingSwatchId = null
            activeDragAxis = SwatchDragAxis.NONE
            dragOffsetX = 0f
            dragVisualDeltaY = 0f
        }
    }

    val latestSwatches by rememberUpdatedState(swatches)
    val latestSlotH by rememberUpdatedState(slotHeightPx)
    val latestCardH by rememberUpdatedState(cardSize.height.toFloat())
    val latestHalfW by rememberUpdatedState(halfWidthPx)
    val latestCanDelete by rememberUpdatedState(canDeleteSwatch)
    val latestCanSwipe by rememberUpdatedState(canSwipeDeck)
    val latestOnDeckDelta by rememberUpdatedState(onDeckDragDelta)
    val latestOnDeckEnd by rememberUpdatedState(onDeckDragEnd)
    val latestOnDeckCancel by rememberUpdatedState(onDeckDragCancel)
    val latestOnMoveSwatch by rememberUpdatedState(onMoveSwatch)
    val latestOnRemoveSwatch by rememberUpdatedState(onRemoveSwatch)
    val latestOnSelectSwatch by rememberUpdatedState(onSelectSwatch)
    val latestOnEditSwatch by rememberUpdatedState(onEditSwatch)
    val latestOnImageClick by rememberUpdatedState(onImageClick)
    val latestOnSampledHex by rememberUpdatedState(onSampledHexChange)
    val latestBitmap by rememberUpdatedState(samplingBitmap)
    val latestImagePaneSize by rememberUpdatedState(imagePaneSize)
    val latestImageZoom by rememberUpdatedState(imageZoom)
    val latestImagePanX by rememberUpdatedState(imagePanX)
    val latestImagePanY by rememberUpdatedState(imagePanY)
    val latestImagePanFracX by rememberUpdatedState(imagePanFracX)
    val latestImagePanFracY by rememberUpdatedState(imagePanFracY)
    val latestIsEditingZoom by rememberUpdatedState(isEditingZoom)

    fun clampImagePanFrac(fx: Float, fy: Float, z: Float, pane: IntSize): Pair<Float, Float> {
        if (pane.width <= 0 || pane.height <= 0 || abs(z - 1f) <= 0.02f) return 0f to 0f
        val maxFrac = if (z > 1f) (z - 1f) * 0.55f else 0.42f
        return fx.coerceIn(-maxFrac, maxFrac) to fy.coerceIn(-maxFrac, maxFrac)
    }

    val touchSlopPx = with(density) { 8.dp.toPx() }

    Box(
        modifier = modifier
            .clip(cardShape)
            .background(Color(0xFF050608))
            .onSizeChanged { measuredCardSize = it }
    ) {
        // Right side (or full width in image-only mode): character image
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(1f - effectivePaletteRatio)
                .align(Alignment.CenterEnd)
                .zIndex(0f)
                .clip(if (hideColors) cardShape else RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
                .background(Color(0xFF050608))
                .onGloballyPositioned { imagePaneCoords = it }
                .onSizeChanged { imagePaneSize = it }
                .then(
                    if (isInteractive) {
                        Modifier.pointerInput(card.id, hasImage, eyedropperActive, fitInsideCard) {
                            if (eyedropperActive && hasImage) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            eyedropperTouching = true
                            eyedropperTouchPos = down.position
                            latestBitmap?.let { bmp ->
                                sampleBitmapHexAtTouch(
                                    bitmap = bmp,
                                    touchX = down.position.x,
                                    touchY = down.position.y,
                                    boxWidth = latestImagePaneSize.width.toFloat(),
                                    boxHeight = latestImagePaneSize.height.toFloat(),
                                    zoom = latestImageZoom,
                                    panX = latestImagePanX,
                                    panY = latestImagePanY,
                                    isFit = fitInsideCard
                                )?.let { latestOnSampledHex(it) }
                            }
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (change.pressed) {
                                    change.consume()
                                    val clamped = Offset(
                                        change.position.x.coerceIn(0f, latestImagePaneSize.width.toFloat().coerceAtLeast(1f)),
                                        change.position.y.coerceIn(0f, latestImagePaneSize.height.toFloat().coerceAtLeast(1f))
                                    )
                                    eyedropperTouchPos = clamped
                                    latestBitmap?.let { bmp ->
                                        sampleBitmapHexAtTouch(
                                            bitmap = bmp,
                                            touchX = clamped.x,
                                            touchY = clamped.y,
                                            boxWidth = latestImagePaneSize.width.toFloat(),
                                            boxHeight = latestImagePaneSize.height.toFloat(),
                                            zoom = latestImageZoom,
                                            panX = latestImagePanX,
                                            panY = latestImagePanY,
                                            isFit = fitInsideCard
                                        )?.let { latestOnSampledHex(it) }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            eyedropperTouching = false
                        }
                    } else {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var swipingDeck = false
                            var zoomingOrPanning = false
                            var lastRoot = imagePaneCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                            val startRoot = lastRoot
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break

                                if (hasImage && (pressedCount >= 2 || latestIsEditingZoom)) {
                                    if (swipingDeck) {
                                        swipingDeck = false
                                        latestOnDeckCancel()
                                    }
                                    if (pressedCount >= 2 && !latestIsEditingZoom) {
                                        isEditingZoom = true
                                    }
                                    val zoomDelta = event.calculateZoom()
                                    val panDelta = event.calculatePan()
                                    val nextZ = (latestImageZoom * zoomDelta).coerceIn(0.45f, 5f)
                                    val pw = latestImagePaneSize.width.coerceAtLeast(1).toFloat()
                                    val ph = latestImagePaneSize.height.coerceAtLeast(1).toFloat()
                                    if (pressedCount >= 2 || abs(panDelta.x) > 0.5f || abs(panDelta.y) > 0.5f) {
                                        zoomingOrPanning = true
                                        val (nfx, nfy) = clampImagePanFrac(
                                            latestImagePanFracX + panDelta.x / pw,
                                            latestImagePanFracY + panDelta.y / ph,
                                            nextZ,
                                            latestImagePaneSize
                                        )
                                        imageZoom = nextZ
                                        imagePanFracX = nfx
                                        imagePanFracY = nfy
                                        event.changes.forEach { it.consume() }
                                    }
                                } else if (!zoomingOrPanning && latestCanSwipe) {
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.first()
                                    val curRoot = imagePaneCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                                    val stepDx = if (curRoot != null && lastRoot != null) {
                                        curRoot.x - lastRoot.x
                                    } else {
                                        change.position.x - change.previousPosition.x
                                    }
                                    val totalDx = if (curRoot != null && startRoot != null) {
                                        curRoot.x - startRoot.x
                                    } else {
                                        change.position.x - down.position.x
                                    }
                                    val totalDy = if (curRoot != null && startRoot != null) {
                                        curRoot.y - startRoot.y
                                    } else {
                                        change.position.y - down.position.y
                                    }
                                    if (curRoot != null) lastRoot = curRoot

                                    if (!swipingDeck) {
                                        if (abs(totalDx) > touchSlopPx && abs(totalDx) > abs(totalDy) * 1.15f) {
                                            swipingDeck = true
                                            change.consume()
                                            latestOnDeckDelta(totalDx)
                                        }
                                    } else if (stepDx != 0f) {
                                        change.consume()
                                        latestOnDeckDelta(stepDx)
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            if (swipingDeck) {
                                latestOnDeckEnd()
                            }
                        }
                    }
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isInteractive && !eyedropperActive) {
                        Modifier.pointerInput(card.id, imgPath, hasImage) {
                            detectTapGestures(
                                onTap = {
                                    if (!latestIsEditingZoom) latestOnImageClick()
                                },
                                onDoubleTap = if (hasImage) {
                                    { tapOffset ->
                                        if (abs(latestImageZoom - 1f) > 0.05f) {
                                            imageZoom = 1f
                                            imagePanFracX = 0f
                                            imagePanFracY = 0f
                                            if (!latestIsEditingZoom && !imgPath.isNullOrBlank()) {
                                                onSaveImageFraming(card.id, imgPath, 1f, 0f, 0f, fitInsideCard)
                                            }
                                        } else {
                                            val targetZ = 2.2f
                                            val pw = latestImagePaneSize.width.coerceAtLeast(1).toFloat()
                                            val ph = latestImagePaneSize.height.coerceAtLeast(1).toFloat()
                                            val cx = pw / 2f
                                            val cy = ph / 2f
                                            val (nfx, nfy) = clampImagePanFrac(
                                                ((cx - tapOffset.x) * (targetZ - 1f)) / pw,
                                                ((cy - tapOffset.y) * (targetZ - 1f)) / ph,
                                                targetZ,
                                                latestImagePaneSize
                                            )
                                            imageZoom = targetZ
                                            imagePanFracX = nfx
                                            imagePanFracY = nfy
                                            isEditingZoom = true
                                        }
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .then(if (isInteractive) Modifier.testTag("character_image_slot") else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (hasImage && imgFile != null && imgPath != null) {
                val context = LocalContext.current
                val decodePx = if (isInteractive) 1280 else 640
                val imageReq = remember(imgPath, decodePx) {
                    ImageRequest.Builder(context)
                        .data(imgFile)
                        .size(decodePx)
                        .precision(Precision.INEXACT)
                        .memoryCacheKey("char_${imgPath}_$decodePx")
                        .apply {
                            if (isInteractive) placeholderMemoryCacheKey("char_${imgPath}_640")
                        }
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = imageReq,
                    contentDescription = if (isInteractive) card.name.ifBlank { strings.charactersPickImageDesc } else null,
                    contentScale = if (fitInsideCard || imageZoom < 0.98f) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = imagePanX
                            translationY = imagePanY
                            scaleX = imageZoom
                            scaleY = imageZoom
                        }
                )
                if (isInteractive && !eyedropperActive) {
                    Surface(
                        onClick = {
                            val nextFit = !fitInsideCard
                            fitInsideCard = nextFit
                            if (!imgPath.isNullOrBlank()) {
                                onSaveImageFraming(
                                    card.id,
                                    imgPath,
                                    imageZoom,
                                    imagePanFracX,
                                    imagePanFracY,
                                    nextFit
                                )
                            }
                        },
                        shape = CircleShape,
                        color = if (fitInsideCard) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                        } else {
                            Color.Black.copy(alpha = 0.58f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (fitInsideCard) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .size(32.dp)
                            .testTag("characters_fit_image_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FitScreen,
                                contentDescription = strings.charactersFitImageLabel,
                                tint = if (fitInsideCard) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (totalImages < MAX_CHARACTER_IMAGES) {
                        Surface(
                            onClick = onAddImages,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(32.dp)
                                .testTag("characters_add_more_images_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.charactersAddImagesDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        if (abs(imageZoom - 1f) > 0.03f || abs(imagePanFracX) > 0.01f || abs(imagePanFracY) > 0.01f) {
                            Surface(
                                onClick = {
                                    imageZoom = 1f
                                    imagePanFracX = 0f
                                    imagePanFracY = 0f
                                    if (!isEditingZoom && !imgPath.isNullOrBlank()) {
                                        onSaveImageFraming(card.id, imgPath, 1f, 0f, 0f, fitInsideCard)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.68f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("characters_reset_zoom_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = strings.charactersResetZoomDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = String.format("%.1fx", imageZoom),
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
                                    if (!imgPath.isNullOrBlank()) {
                                        onSaveImageFraming(
                                            card.id,
                                            imgPath,
                                            imageZoom,
                                            imagePanFracX,
                                            imagePanFracY,
                                            fitInsideCard
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("characters_save_zoom_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = strings.charactersSaveZoomLabel,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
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
                                    .size(32.dp)
                                    .testTag("characters_edit_zoom_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = strings.charactersEditZoomLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (totalImages > 1) {
                        Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Black.copy(alpha = 0.64f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                                    .testTag("characters_image_pager_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { onStepImage(-1) }
                                            .testTag("characters_prev_image_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = strings.cardsPrevDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "${activeImgIdx + 1}/$totalImages",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { onStepImage(1) }
                                            .testTag("characters_next_image_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = strings.cardsNextDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                }
            } else {
                CharacterSilhouettePlaceholder(
                    contentDescription = strings.charactersPickImageDesc,
                    showBadge = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Left half: vertical stack of color swatches — instant selection snap (zero delay/animation),
        // stationary hit-box (covers 100% of protruding right tongue with zero coordinate feedback jitter),
        // and 100% solid opaque rendering at all times (never fades transparent on drag).
        if (!hideColors && cardSize.width > 0 && cardSize.height > 0 && swatches.isNotEmpty()) {
            swatches.forEachIndexed { idx, sw ->
                key(sw.id) {
                    val isSelected = selectedSwatchId == sw.id
                    val isDragging = draggingSwatchId == sw.id
                    val isReorderingThis = isDragging && activeDragAxis == SwatchDragAxis.REORDER_Y
                    val isDeletingThis = isDragging && activeDragAxis == SwatchDragAxis.DELETE_LEFT && latestCanDelete
                    val widthFraction = if (isSelected) (effectivePaletteRatio + 0.08f).coerceAtMost(0.68f) else effectivePaletteRatio
                    val topPx = (cardSize.height.toFloat() * idx / swatches.size).roundToInt()
                    val bottomPx = (cardSize.height.toFloat() * (idx + 1) / swatches.size).roundToInt()
                    val rawHeightPx = (bottomPx - topPx).coerceAtLeast(1)
                    val heightDp = with(density) { (rawHeightPx + if (isSelected) 0 else 1).toDp() }

                    val bgColor = sw.hex.toComposeColorOrNull() ?: Color.Gray
                    val contentTint = if (CharacterPaletteGenerator.isLightColorHex(sw.hex)) {
                        Color(0xFF14161B)
                    } else {
                        Color.White
                    }
                    val deleteProgress = if (isDeletingThis && dragOffsetX < 0f) {
                        (abs(dragOffsetX) / (latestHalfW * 0.40f).coerceAtLeast(56f)).coerceIn(0f, 1f)
                    } else 0f

                    val swatchCornerShape = if (isSelected) {
                        RoundedCornerShape(
                            topStart = if (idx == 0 && !isDragging) 28.dp else 6.dp,
                            bottomStart = if (idx == swatches.lastIndex && !isDragging) 28.dp else 6.dp,
                            topEnd = 24.dp,
                            bottomEnd = 24.dp
                        )
                    } else {
                        RoundedCornerShape(0.dp)
                    }

                    var swatchCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val latestIsSelected by rememberUpdatedState(isSelected)

                    // Stationary hit wrapper: offset stays frozen during active drag so pointer coordinates never oscillate,
                    // and pointerInput sits BEFORE clip(swatchCornerShape) so the entire protruding right tongue responds!
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(0, if (isReorderingThis) dragStartTopPx.roundToInt() else topPx)
                            }
                            .fillMaxWidth(widthFraction)
                            .height(heightDp)
                            .zIndex(if (isDragging) 8f else if (isSelected) 5f else 1f)
                            .onGloballyPositioned { swatchCoords = it }
                            .then(
                                if (isInteractive) {
                                    Modifier.pointerInput(sw.id, eyedropperActive) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val downConsumedByChild = down.isConsumed
                                            // Consume unconsumed down on Main pass (children like Copy/Lock
                                            // IconButtons already ran first) so the outer screen dismiss
                                            // clickable never clears selectedSwatchId on the same tap.
                                            if (!downConsumedByChild) {
                                                down.consume()
                                            }
                                            val downPos = down.position
                                            val startRoot = swatchCoords?.takeIf { it.isAttached }?.localToRoot(downPos)
                                            var lastRoot = startRoot
                                            var axis = SwatchDragAxis.NONE
                                            var localIdx = latestSwatches.indexOfFirst { it.id == sw.id }
                                            val initialTop = if (localIdx >= 0 && latestSwatches.isNotEmpty()) {
                                                latestCardH * localIdx / latestSwatches.size.toFloat()
                                            } else 0f
                                            var currentDeleteX = 0f
                                            var longPressed = false
                                            var blockedHorizontal = false
                                            var upWasConsumed = false
                                            var completedNormally = false

                                            val longPressJob: Job? = if (!eyedropperActive && !downConsumedByChild) {
                                                dragScope.launch {
                                                    delay(viewConfiguration.longPressTimeoutMillis)
                                                    if (axis == SwatchDragAxis.NONE && !blockedHorizontal) {
                                                        longPressed = true
                                                        latestOnEditSwatch(sw.id)
                                                    }
                                                }
                                            } else null

                                            try {
                                                do {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        upWasConsumed = change.isConsumed
                                                        if (!downConsumedByChild && !upWasConsumed) {
                                                            change.consume()
                                                        }
                                                        break
                                                    }
                                                    if (eyedropperActive) continue

                                            val curRoot = swatchCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                                            val rootDx = if (curRoot != null && lastRoot != null) {
                                                curRoot.x - lastRoot.x
                                            } else {
                                                change.position.x - change.previousPosition.x
                                            }
                                            val totalX = if (curRoot != null && startRoot != null) {
                                                curRoot.x - startRoot.x
                                            } else {
                                                change.position.x - downPos.x
                                            }
                                            val totalY = if (curRoot != null && startRoot != null) {
                                                curRoot.y - startRoot.y
                                            } else {
                                                change.position.y - downPos.y
                                            }
                                            if (curRoot != null) lastRoot = curRoot

                                            if (longPressed) {
                                                change.consume()
                                                continue
                                            }

                                            if (axis == SwatchDragAxis.NONE) {
                                                val absX = abs(totalX)
                                                val absY = abs(totalY)
                                                if (absX < touchSlopPx && absY < touchSlopPx) continue
                                                longPressJob?.cancel()

                                                if (!latestIsSelected) {
                                                    if (latestCanSwipe && absX > absY * 1.1f) {
                                                        axis = SwatchDragAxis.SWIPE_DECK
                                                        change.consume()
                                                        latestOnDeckDelta(totalX)
                                                    } else if (absY > touchSlopPx * 1.5f) {
                                                        blockedHorizontal = true
                                                    }
                                                } else {
                                                    axis = when {
                                                        absY >= absX -> SwatchDragAxis.REORDER_Y
                                                        totalX < 0f && latestCanDelete -> SwatchDragAxis.DELETE_LEFT
                                                        totalX > 0f && latestCanSwipe -> SwatchDragAxis.SWIPE_DECK
                                                        else -> {
                                                            blockedHorizontal = true
                                                            change.consume()
                                                            SwatchDragAxis.NONE
                                                        }
                                                    }
                                                    when (axis) {
                                                        SwatchDragAxis.REORDER_Y -> {
                                                            localIdx = latestSwatches.indexOfFirst { it.id == sw.id }
                                                            val slotH = latestSlotH.coerceAtLeast(16f)
                                                            val maxTop = (latestCardH - slotH).coerceAtLeast(0f)
                                                            dragStartTopPx = initialTop
                                                            dragVisualDeltaY = totalY.coerceIn(-initialTop, maxTop - initialTop)
                                                            dragOffsetX = 0f
                                                            draggingSwatchId = sw.id
                                                            activeDragAxis = SwatchDragAxis.REORDER_Y
                                                            change.consume()
                                                        }
                                                        SwatchDragAxis.DELETE_LEFT -> {
                                                            currentDeleteX = totalX.coerceIn(-latestHalfW * 0.80f, 0f)
                                                            dragStartTopPx = initialTop
                                                            dragVisualDeltaY = 0f
                                                            dragOffsetX = currentDeleteX
                                                            draggingSwatchId = sw.id
                                                            activeDragAxis = SwatchDragAxis.DELETE_LEFT
                                                            change.consume()
                                                        }
                                                        SwatchDragAxis.SWIPE_DECK -> {
                                                            change.consume()
                                                            latestOnDeckDelta(totalX)
                                                        }
                                                        SwatchDragAxis.NONE -> Unit
                                                    }
                                                }
                                            } else {
                                                when (axis) {
                                                    SwatchDragAxis.REORDER_Y -> {
                                                        change.consume()
                                                        val count = latestSwatches.size
                                                        val slotH = latestSlotH.coerceAtLeast(16f)
                                                        val maxTop = (latestCardH - slotH).coerceAtLeast(0f)
                                                        val clampedDeltaY = totalY.coerceIn(-initialTop, maxTop - initialTop)
                                                        dragVisualDeltaY = clampedDeltaY
                                                        dragOffsetX = 0f
                                                        if (count > 1 && localIdx in 0 until count) {
                                                            val centerY = initialTop + clampedDeltaY + slotH * 0.5f
                                                            val desiredIdx = (centerY / slotH).toInt().coerceIn(0, count - 1)
                                                            while (localIdx < desiredIdx) {
                                                                latestOnMoveSwatch(localIdx, localIdx + 1)
                                                                localIdx++
                                                            }
                                                            while (localIdx > desiredIdx) {
                                                                latestOnMoveSwatch(localIdx, localIdx - 1)
                                                                localIdx--
                                                            }
                                                        }
                                                    }
                                                    SwatchDragAxis.DELETE_LEFT -> {
                                                        change.consume()
                                                        currentDeleteX = totalX.coerceIn(-latestHalfW * 0.80f, 0f)
                                                        dragOffsetX = currentDeleteX
                                                    }
                                                    SwatchDragAxis.SWIPE_DECK -> {
                                                        change.consume()
                                                        if (rootDx != 0f) {
                                                            latestOnDeckDelta(rootDx)
                                                        }
                                                    }
                                                    SwatchDragAxis.NONE -> Unit
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                        completedNormally = true
                                    } finally {
                                        longPressJob?.cancel()
                                        if (!completedNormally) {
                                            if (draggingSwatchId == sw.id) {
                                                draggingSwatchId = null
                                                activeDragAxis = SwatchDragAxis.NONE
                                                dragOffsetX = 0f
                                                dragVisualDeltaY = 0f
                                            }
                                            if (axis == SwatchDragAxis.SWIPE_DECK) {
                                                latestOnDeckCancel()
                                            }
                                        }
                                    }

                                    when (axis) {
                                        SwatchDragAxis.DELETE_LEFT -> {
                                            val threshold = (latestHalfW * 0.40f).coerceAtLeast(56f)
                                            if (latestCanDelete && currentDeleteX < -threshold) {
                                                latestOnRemoveSwatch(sw.id)
                                            }
                                            draggingSwatchId = null
                                            activeDragAxis = SwatchDragAxis.NONE
                                            dragOffsetX = 0f
                                            dragVisualDeltaY = 0f
                                        }
                                        SwatchDragAxis.REORDER_Y -> {
                                            draggingSwatchId = null
                                            activeDragAxis = SwatchDragAxis.NONE
                                            dragOffsetX = 0f
                                            dragVisualDeltaY = 0f
                                        }
                                        SwatchDragAxis.SWIPE_DECK -> {
                                            latestOnDeckEnd()
                                        }
                                        SwatchDragAxis.NONE -> {
                                            if (!longPressed && !blockedHorizontal && !downConsumedByChild && !upWasConsumed) {
                                                val now = System.currentTimeMillis()
                                                if (!eyedropperActive && lastTapSwatchId == sw.id && (now - lastTapTimeMs) <= 260L) {
                                                    lastTapSwatchId = null
                                                    lastTapTimeMs = 0L
                                                    latestOnEditSwatch(sw.id)
                                                } else {
                                                    lastTapSwatchId = sw.id
                                                    lastTapTimeMs = now
                                                    latestOnSelectSwatch(sw.id)
                                                }
                                            }
                                        }
                                    }
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .then(if (isInteractive) Modifier.testTag("character_swatch_$idx") else Modifier)
                    ) {
                        // Visual swatch bar: ALWAYS 100% opaque (no alpha fading when dragging left/right/up/down!)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = if (isDeletingThis) dragOffsetX else 0f
                                    translationY = if (isReorderingThis) dragVisualDeltaY else 0f
                                    alpha = 1f
                                }
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = if (isDragging) 10.dp else 5.dp,
                                            shape = swatchCornerShape,
                                            clip = false
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(swatchCornerShape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                if (deleteProgress > 0.55f) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteBtn,
                                        tint = contentTint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    val iconSize = if (swatches.size >= 8) 18.dp else 23.dp
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onCopyHex(sw.hex) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("character_swatch_copy")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = strings.charactersCopyColorDesc,
                                                tint = contentTint,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleLock(sw.id) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("character_swatch_lock")
                                        ) {
                                            Icon(
                                                imageVector = if (sw.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (sw.isLocked) strings.boardUnlockAllDesc else strings.boardLockAllDesc,
                                                tint = contentTint,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("character_swatch_drag"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenWith,
                                                contentDescription = strings.charactersDragColorHint,
                                                tint = contentTint,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                    }
                                }
                            } else if (sw.isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = contentTint.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 12.dp)
                                        .size(if (swatches.size >= 8) 13.dp else 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Crosshair + floating color loupe ring rendered above both halves when eyedropper is active
        val ePos = eyedropperTouchPos
        val eHex = sampledHex
        if (eyedropperActive && hasImage && ePos != null && eHex != null && cardSize.width > 0) {
            val globalPos = Offset(cardSize.width * effectivePaletteRatio + ePos.x, ePos.y)
            val swatchCol = eHex.toComposeColorOrNull() ?: Color.Gray
            val loupePx = with(density) { 54.dp.toPx() }
            val liftPx = with(density) { (if (eyedropperTouching) 60.dp else 36.dp).toPx() }
            val lx = (globalPos.x - loupePx / 2f).coerceIn(8f, (cardSize.width - loupePx - 8f).coerceAtLeast(8f))
            val ly = (globalPos.y - loupePx / 2f - liftPx).coerceAtLeast(8f)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9f)
            ) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.6f),
                    radius = 6.5.dp.toPx(),
                    center = globalPos,
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = globalPos,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            Box(
                modifier = Modifier
                    .zIndex(9.5f)
                    .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                    .size(54.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(swatchCol)
                    .border(3.5.dp, Color.White, CircleShape)
                    .border(4.5.dp, Color.Black.copy(alpha = 0.28f), CircleShape)
            )
        }

        // Solid opaque depth darkening for background peek cards drawn purely in DrawScope (zero recomposition)
        if (!isInteractive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9.8f)
                    .drawBehind {
                        val a = scrimAlphaProvider()
                        if (a > 0.005f) {
                            drawRect(Color.Black.copy(alpha = a))
                        }
                    }
            )
        }

        // Crisp outer border overlay matching the mockup's rounded frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .border(1.4.dp, MaterialTheme.colorScheme.outlineVariant, cardShape)
        )
    }
}

@Composable
private fun CharacterSilhouettePlaceholder(
    contentDescription: String?,
    showBadge: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val unit = minOf(size.width * 0.23f, size.height * 0.135f)
            // Head
            drawCircle(
                color = Color.White,
                radius = unit * 0.74f,
                center = Offset(cx, cy - unit * 2.15f)
            )
            // Torso (rounded top shoulders)
            val torsoW = unit * 2.38f
            val torsoH = unit * 2.15f
            val torsoTop = cy - unit * 1.08f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - torsoW / 2f, torsoTop),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(unit * 0.42f, unit * 0.42f)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(cx - torsoW / 2f, torsoTop + torsoH * 0.65f),
                size = Size(torsoW, torsoH * 0.35f)
            )
            // Pillar legs
            val legW = unit * 1.12f
            val legH = unit * 2.02f
            drawRect(
                color = Color.White,
                topLeft = Offset(cx - legW / 2f, torsoTop + torsoH - 2f),
                size = Size(legW, legH)
            )
        }
        if (showBadge) {
            Icon(
                imageVector = Icons.Rounded.ImageSearch,
                contentDescription = contentDescription,
                tint = Color(0xFF101216),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun CharacterActionDock(
    canAddColor: Boolean,
    hasImage: Boolean,
    eyedropperActive: Boolean,
    compact: Boolean,
    onAddColor: () -> Unit,
    onRandomize: () -> Unit,
    onExtractPalette: () -> Unit,
    onToggleEyedropper: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val dockHeight = if (compact) 52.dp else 60.dp
    val iconTint = MaterialTheme.colorScheme.onSurface
    val dimmedTint = iconTint.copy(alpha = 0.38f)

    Surface(
        modifier = modifier.height(dockHeight),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrowDock = maxWidth < 276.dp
            val btnSize = if (isNarrowDock) 40.dp else 44.dp
            Row(
                modifier = if (isNarrowDock) {
                    Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp)
                },
                horizontalArrangement = if (isNarrowDock) Arrangement.spacedBy(2.dp) else Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onAddColor,
                    enabled = canAddColor,
                    modifier = Modifier
                        .size(btnSize)
                        .semantics { contentDescription = strings.charactersAddColorDesc }
                        .testTag("characters_add_color_button")
                ) {
                    AddSwatchRectIcon(
                        tint = if (canAddColor) iconTint else dimmedTint,
                        modifier = Modifier.size(23.dp)
                    )
                }
                IconButton(
                    onClick = onRandomize,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("characters_randomize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = strings.charactersRandomizeDesc,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onExtractPalette,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("characters_extract_palette_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = strings.charactersExtractPaletteDesc,
                        tint = if (hasImage) iconTint else dimmedTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onToggleEyedropper,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("characters_eyedropper_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = strings.boardEyedropperDesc,
                        tint = when {
                            eyedropperActive -> MaterialTheme.colorScheme.primary
                            hasImage -> iconTint
                            else -> dimmedTint
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onSaveToLibrary,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("characters_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = strings.charactersSaveDesc,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onExportPng,
                    modifier = Modifier
                        .size(btnSize)
                        .testTag("characters_export_png_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = strings.exportPng,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterEyedropperDock(
    sampledHex: String?,
    canApply: Boolean,
    canAddColor: Boolean,
    compact: Boolean,
    onApplyColor: (String) -> Unit,
    onAddColor: (String) -> Unit,
    onCopyHex: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val dockHeight = if (compact) 52.dp else 60.dp
    val swatchCol = sampledHex?.toComposeColorOrNull()

    Surface(
        modifier = modifier
            .height(dockHeight)
            .testTag("characters_eyedropper_dock"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sampledHex != null && swatchCol != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatchCol)
                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                Text(
                    text = sampledHex.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (canApply) {
                    FilledIconButton(
                        onClick = { onApplyColor(sampledHex) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("characters_eyedropper_apply")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = strings.charactersApplyColorDesc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (canAddColor) {
                    FilledTonalIconButton(
                        onClick = { onAddColor(sampledHex) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("characters_eyedropper_add")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.charactersAddColorDesc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = { onCopyHex(sampledHex) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("characters_eyedropper_copy")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = strings.charactersCopyColorDesc,
                        modifier = Modifier.size(17.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Colorize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.charactersEyedropperHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("characters_eyedropper_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeBtn,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Custom hollow swatch rectangle with bottom-right '+' matching the mockup's add-color icon.
 */
@Composable
private fun AddSwatchRectIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.085f
        val left = size.width * 0.08f
        val top = size.height * 0.24f
        val rectW = size.width * 0.68f
        val rectH = size.height * 0.44f
        drawRoundRect(
            color = tint,
            topLeft = Offset(left, top),
            size = Size(rectW, rectH),
            cornerRadius = CornerRadius(stroke * 1.1f, stroke * 1.1f),
            style = Stroke(width = stroke)
        )
        val plusCx = size.width * 0.78f
        val plusCy = size.height * 0.69f
        val arm = size.minDimension * 0.16f
        drawLine(
            color = tint,
            start = Offset(plusCx - arm, plusCy),
            end = Offset(plusCx + arm, plusCy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(plusCx, plusCy - arm),
            end = Offset(plusCx, plusCy + arm),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CharacterNameFieldCard(
    value: String,
    placeholder: String,
    compact: Boolean,
    onDone: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(if (compact) 52.dp else 62.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.take(64)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontSize = if (compact) 19.sp else 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("characters_name_input"),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (compact) 19.sp else 22.sp,
                                    textAlign = TextAlign.Center
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun CharacterDescriptionFieldCard(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (value.isEmpty()) 0.78f else 0.50f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(it.take(1200)) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("characters_description_input")
                )
            }
        }
    }
}
