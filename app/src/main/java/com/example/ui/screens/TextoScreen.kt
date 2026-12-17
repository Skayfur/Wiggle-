package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.model.BoardWorkspace
import com.example.model.ImportedFontItem
import com.example.model.ReferenceStackWorkspace
import com.example.model.TextCardFormatPreset
import com.example.model.TextCardItem
import com.example.model.TextLibraryWorkspace
import com.example.ui.components.AspectPreservingTextCard
import com.example.ui.components.CollageSlotPickerDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.StudioOverlayPortal
import com.example.ui.components.GoogleFontsBrowserDialog
import com.example.ui.components.StyledTextCardContent
import com.example.ui.components.TextCardEditorSheet
import com.example.ui.components.TextCardPngExporter
import com.example.ui.components.TextLibrarySheet
import kotlin.math.abs
import kotlinx.coroutines.launch

private enum class TextoViewMode {
    CARDS,
    COLLAGE_4,
    PRESENTATION
}

@Composable
fun TextoScreen(
    cards: List<TextCardItem>,
    presentationSlides: List<TextCardItem> = emptyList(),
    importedFonts: List<ImportedFontItem>,
    collageCardIds: List<String>,
    libraries: List<TextLibraryWorkspace> = emptyList(),
    activeLibrary: TextLibraryWorkspace = TextLibraryWorkspace(id = "txtlib_default", name = "Principal", updatedAtMillis = 0L),
    referenceStacks: List<ReferenceStackWorkspace> = emptyList(),
    boards: List<BoardWorkspace> = emptyList(),
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    onSelectLibrary: (String) -> Unit = {},
    onCreateLibrary: (String) -> Unit = {},
    onRenameLibrary: (String, String) -> Unit = { _, _ -> },
    onDuplicateLibrary: (String) -> Unit = {},
    onDeleteLibrary: (String) -> Unit = {},
    onAddCard: (TextCardItem) -> Unit,
    onUpdateCard: (TextCardItem) -> Unit,
    onDuplicateCard: (String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onReorderCards: (List<String>) -> Unit = {},
    onAddSlide: (TextCardItem) -> Unit = {},
    onUpdateSlide: (TextCardItem) -> Unit = {},
    onDuplicateSlide: (String) -> Unit = {},
    onDeleteSlide: (String) -> Unit = {},
    onMoveSlide: (String, Int) -> Unit = { _, _ -> },
    onApplySharedText: (Set<String>, String) -> Unit,
    onAdjustCollageTextSizes: (Set<String>, Float) -> Unit = { _, _ -> },
    onAdjustCollageShapeScales: (Set<String>, Float) -> Unit = { _, _ -> },
    onToggleCardInCollage: (String) -> Unit,
    onSetCollageSlotCard: (Int, String) -> Unit,
    onImportCustomFont: (Uri) -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteCustomFont: (String) -> Unit,
    onImportBackgroundImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportBackgroundFromFile: suspend (String) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportTextCardsToBoard: (List<TextCardItem>) -> Unit = {},
    onImportTextCardsToReferenceStack: (List<TextCardItem>) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current

    var viewMode by rememberSaveable { mutableStateOf(TextoViewMode.CARDS) }
    var editingTarget by remember { mutableStateOf<TextCardItem?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var editingSlide by remember { mutableStateOf<TextCardItem?>(null) }
    var showCreateSlideEditor by remember { mutableStateOf(false) }
    var showCollageFullscreen by remember { mutableStateOf(false) }
    var showSlideshow by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showGoogleFontsBrowser by rememberSaveable { mutableStateOf(false) }
    var slotPickerTarget by remember { mutableStateOf<Int?>(null) }
    var sharedTextInput by remember { mutableStateOf("") }
    var pendingExportCard by remember { mutableStateOf<TextCardItem?>(null) }
    var pendingDeleteCardId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteSlideId by remember { mutableStateOf<String?>(null) }

    pendingDeleteCardId?.let { cardId ->
        ConfirmDeleteDialog(
            onConfirm = {
                onDeleteCard(cardId)
                pendingDeleteCardId = null
            },
            onDismiss = { pendingDeleteCardId = null }
        )
    }

    pendingDeleteSlideId?.let { slideId ->
        ConfirmDeleteDialog(
            onConfirm = {
                onDeleteSlide(slideId)
                pendingDeleteSlideId = null
            },
            onDismiss = { pendingDeleteSlideId = null }
        )
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                onImportCustomFont(uri)
            }
        }
    )

    val pngCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val card = pendingExportCard
            pendingExportCard = null
            if (uri != null && card != null) {
                scope.launch {
                    TextCardPngExporter.saveToGalleryOrUri(
                        context = context,
                        card = card,
                        importedFonts = importedFonts,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    fun triggerExportPng(card: TextCardItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                TextCardPngExporter.saveToGalleryOrUri(
                    context = context,
                    card = card,
                    importedFonts = importedFonts,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingExportCard = card
            pngCreateDocLauncher.launch("wiggle_texto_${System.currentTimeMillis()}.png")
        }
    }

    val collageCards = remember(cards, collageCardIds) {
        collageCardIds.mapNotNull { id -> cards.firstOrNull { it.id == id } }.take(4)
    }

    if (showGoogleFontsBrowser) {
        GoogleFontsBrowserDialog(
            importedFonts = importedFonts,
            onDownloadFamily = onImportGoogleFont,
            onFontReady = {},
            onDismiss = { showGoogleFontsBrowser = false }
        )
    }

    if (showCreateEditor) {
        TextCardEditorSheet(
            initialCard = null,
            importedFonts = importedFonts,
            cardAspectRatio = 1f,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = referenceStacks,
            boards = boards,
            onImportFontClick = {
                fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*"))
            },
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteCustomFont,
            onImportBackgroundImage = onImportBackgroundImage,
            onImportBackgroundFromFile = onImportBackgroundFromFile,
            onExportPng = { triggerExportPng(it) },
            onDismiss = { showCreateEditor = false },
            onSave = { draft ->
                onAddCard(draft)
                showCreateEditor = false
            }
        )
    }

    if (editingTarget != null) {
        val target = editingTarget!!
        TextCardEditorSheet(
            initialCard = target,
            importedFonts = importedFonts,
            cardAspectRatio = target.aspectRatio,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = referenceStacks,
            boards = boards,
            onImportFontClick = {
                fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*"))
            },
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteCustomFont,
            onImportBackgroundImage = onImportBackgroundImage,
            onImportBackgroundFromFile = onImportBackgroundFromFile,
            onExportPng = { triggerExportPng(it) },
            onDismiss = { editingTarget = null },
            onSave = { updated ->
                onUpdateCard(updated)
                editingTarget = null
            }
        )
    }

    if (showCreateSlideEditor) {
        TextCardEditorSheet(
            initialCard = null,
            importedFonts = importedFonts,
            cardAspectRatio = 16f / 9f,
            allowFormatSelection = false,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = referenceStacks,
            boards = boards,
            onImportFontClick = {
                fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*"))
            },
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteCustomFont,
            onImportBackgroundImage = onImportBackgroundImage,
            onImportBackgroundFromFile = onImportBackgroundFromFile,
            onExportPng = { triggerExportPng(it) },
            onDismiss = { showCreateSlideEditor = false },
            onSave = { draft ->
                onAddSlide(draft.copy(aspectRatio = 16f / 9f))
                showCreateSlideEditor = false
            }
        )
    }

    if (editingSlide != null) {
        val target = editingSlide!!
        TextCardEditorSheet(
            initialCard = target,
            importedFonts = importedFonts,
            cardAspectRatio = 16f / 9f,
            allowFormatSelection = false,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = referenceStacks,
            boards = boards,
            onImportFontClick = {
                fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*"))
            },
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteCustomFont,
            onImportBackgroundImage = onImportBackgroundImage,
            onImportBackgroundFromFile = onImportBackgroundFromFile,
            onExportPng = { triggerExportPng(it) },
            onDismiss = { editingSlide = null },
            onSave = { updated ->
                onUpdateSlide(updated.copy(aspectRatio = 16f / 9f))
                editingSlide = null
            }
        )
    }

    if (showLibrarySheet && libraries.isNotEmpty()) {
        TextLibrarySheet(
            libraries = libraries,
            activeLibrary = activeLibrary,
            importedFonts = importedFonts,
            onSelectLibrary = onSelectLibrary,
            onCreateLibrary = onCreateLibrary,
            onRenameLibrary = onRenameLibrary,
            onDuplicateLibrary = onDuplicateLibrary,
            onDeleteLibrary = onDeleteLibrary,
            onSendToCards = { onImportTextCardsToReferenceStack(activeLibrary.cards) },
            onSendToBoard = { onImportTextCardsToBoard(activeLibrary.cards) },
            onDismiss = { showLibrarySheet = false }
        )
    }

    if (slotPickerTarget != null) {
        val slotIdx = slotPickerTarget!!
        CollageSlotPickerDialog(
            slotIndex = slotIdx,
            allCards = cards,
            importedFonts = importedFonts,
            currentCollageIds = collageCardIds,
            onPickCard = { cardId ->
                onSetCollageSlotCard(slotIdx, cardId)
                slotPickerTarget = null
            },
            onDismiss = { slotPickerTarget = null }
        )
    }

    if (showCollageFullscreen && collageCards.isNotEmpty()) {
        CollageFullscreenDialog(
            collageCards = collageCards,
            importedFonts = importedFonts,
            onCardClick = { editingTarget = it },
            onDismiss = { showCollageFullscreen = false }
        )
    }

    if (showSlideshow && presentationSlides.isNotEmpty()) {
        PresentationSlideshowDialog(
            slides = presentationSlides,
            importedFonts = importedFonts,
            onDismiss = { showSlideshow = false }
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val horizontalPad = if (maxWidth < 360.dp) 12.dp else 16.dp
        val verticalPad = if (maxHeight < 580.dp) 8.dp else 12.dp
        val haptic = LocalHapticFeedback.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = horizontalPad, vertical = verticalPad)
        ) {
            // Studio Header with compact icon-only action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = strings.textStudioTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (viewMode == TextoViewMode.PRESENTATION) {
                            "${activeLibrary.localizedName(strings)} · ${presentationSlides.size}"
                        } else {
                            "${activeLibrary.localizedName(strings)} · ${cards.size}"
                        },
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
                    if (libraries.isNotEmpty()) {
                        FilledTonalIconButton(
                            onClick = { showLibrarySheet = true },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("text_library_button")
                        ) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = strings.textLibraryTitle,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { showGoogleFontsBrowser = true },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("texto_google_fonts_button")
                    ) {
                        Icon(
                            Icons.Rounded.FontDownload,
                            contentDescription = strings.googleFontsTitle,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (viewMode == TextoViewMode.PRESENTATION && presentationSlides.isNotEmpty()) {
                        FilledTonalIconButton(
                            onClick = { showSlideshow = true },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("start_slideshow_button")
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = strings.slideshowBtn,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = {
                                fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "*/*"))
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("import_font_button")
                        ) {
                            Icon(
                                Icons.Rounded.FileUpload,
                                contentDescription = strings.fontBtn,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            if (viewMode == TextoViewMode.PRESENTATION) {
                                showCreateSlideEditor = true
                            } else {
                                showCreateEditor = true
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("add_text_card_button")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = if (viewMode == TextoViewMode.PRESENTATION) strings.newSlideBtn else strings.newCardBtn,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // View Mode Switcher: Tarjetas 1:1 vs Collage 2x2 vs Presentación 16:9
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = viewMode == TextoViewMode.CARDS,
                    onClick = { viewMode = TextoViewMode.CARDS },
                    label = { Text(strings.textCardsTab, maxLines = 1, softWrap = false) },
                    leadingIcon = {
                        Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("text_mode_cards_chip")
                )
                FilterChip(
                    selected = viewMode == TextoViewMode.COLLAGE_4,
                    onClick = { viewMode = TextoViewMode.COLLAGE_4 },
                    label = {
                        Text(
                            text = "${strings.collageTab} (${collageCards.size}/4)",
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("text_mode_collage_chip")
                )
                FilterChip(
                    selected = viewMode == TextoViewMode.PRESENTATION,
                    onClick = { viewMode = TextoViewMode.PRESENTATION },
                    label = { Text(strings.presentationTab, maxLines = 1, softWrap = false) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("text_mode_presentation_chip")
                )

                if (viewMode == TextoViewMode.COLLAGE_4 && collageCards.isNotEmpty()) {
                    IconButton(
                        onClick = { showCollageFullscreen = true },
                        modifier = Modifier.testTag("collage_fullscreen_button")
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = strings.cardsFullscreenDesc)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (viewMode == TextoViewMode.PRESENTATION) {
                if (presentationSlides.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.widthIn(max = 380.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Slideshow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = strings.slidesEmptyDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = { showCreateSlideEditor = true },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.newSlideBtn)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(presentationSlides, key = { _, slide -> slide.id }) { idx, slide ->
                            PresentationSlideTile(
                                index = idx,
                                total = presentationSlides.size,
                                slide = slide,
                                importedFonts = importedFonts,
                                onEdit = { editingSlide = slide },
                                onMoveUp = { onMoveSlide(slide.id, -1) },
                                onMoveDown = { onMoveSlide(slide.id, 1) },
                                onDuplicate = { onDuplicateSlide(slide.id) },
                                onExportPng = { triggerExportPng(slide.copy(aspectRatio = 16f / 9f)) },
                                onDelete = { pendingDeleteSlideId = slide.id }
                            )
                        }
                    }
                }
            } else if (cards.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 380.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = strings.textEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.textEmptyDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { showCreateEditor = true },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.textCreateCardBtn)
                            }
                        }
                    }
                }
            } else if (viewMode == TextoViewMode.CARDS) {
                val gridState = rememberLazyGridState()
                var draggingOrder by remember(cards) { mutableStateOf<List<TextCardItem>?>(null) }
                var draggingCardId by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableStateOf(Offset.Zero) }
                var lastPointerY by remember { mutableFloatStateOf(0f) }
                var lastSwapUptimeMs by remember { mutableLongStateOf(0L) }
                var pendingSourceOffset by remember { mutableStateOf<IntOffset?>(null) }

                val displayedCards = draggingOrder ?: cards
                val latestCards by rememberUpdatedState(cards)
                val latestDraggingOrder by rememberUpdatedState(draggingOrder)
                val latestOnReorder by rememberUpdatedState(onReorderCards)

                LaunchedEffect(draggingCardId) {
                    while (draggingCardId != null) {
                        val viewportHeight = gridState.layoutInfo.viewportSize.height.toFloat()
                        if (viewportHeight > 0f) {
                            val edgeThreshold = (viewportHeight * 0.14f).coerceIn(72f, 160f)
                            val scrollDelta = when {
                                lastPointerY < edgeThreshold ->
                                    -((edgeThreshold - lastPointerY) / edgeThreshold * 18f).coerceAtLeast(4f)
                                lastPointerY > viewportHeight - edgeThreshold ->
                                    (((lastPointerY - (viewportHeight - edgeThreshold)) / edgeThreshold) * 18f).coerceAtLeast(4f)
                                else -> 0f
                            }
                            if (scrollDelta != 0f) {
                                val scrolled = gridState.scrollBy(scrollDelta)
                                if (scrolled != 0f) {
                                    dragOffset += Offset(0f, scrolled)
                                }
                            }
                        }
                        delay(16L)
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    if (displayedCards.size > 1) {
                        Text(
                            text = strings.dragReorderHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                            startOffset.x.toInt() in info.offset.x..(info.offset.x + info.size.width) &&
                                                startOffset.y.toInt() in info.offset.y..(info.offset.y + info.size.height)
                                        }
                                        val id = hit?.key as? String
                                        if (id != null && latestCards.size > 1) {
                                            draggingOrder = latestCards
                                            draggingCardId = id
                                            dragOffset = Offset.Zero
                                            lastPointerY = startOffset.y
                                            lastSwapUptimeMs = 0L
                                            pendingSourceOffset = null
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        val activeId = draggingCardId ?: return@detectDragGesturesAfterLongPress
                                        change.consume()
                                        lastPointerY = change.position.y
                                        dragOffset += dragAmount
                                        val currentOrder = latestDraggingOrder ?: latestCards
                                        val visible = gridState.layoutInfo.visibleItemsInfo
                                        val draggedInfo = visible.firstOrNull { it.key == activeId } ?: return@detectDragGesturesAfterLongPress

                                        val lockedOffset = pendingSourceOffset
                                        if (lockedOffset != null) {
                                            if (draggedInfo.offset == lockedOffset) {
                                                return@detectDragGesturesAfterLongPress
                                            }
                                            pendingSourceOffset = null
                                        }
                                        if (change.uptimeMillis - lastSwapUptimeMs < 210L) {
                                            return@detectDragGesturesAfterLongPress
                                        }

                                        val pointerX = change.position.x
                                        val pointerY = change.position.y
                                        val targetInfo = visible.firstOrNull { candidate ->
                                            val insetX = candidate.size.width * 0.14f
                                            val insetY = candidate.size.height * 0.14f
                                            candidate.key != activeId &&
                                                pointerX in (candidate.offset.x + insetX)..(candidate.offset.x + candidate.size.width - insetX) &&
                                                pointerY in (candidate.offset.y + insetY)..(candidate.offset.y + candidate.size.height - insetY)
                                        }
                                        if (targetInfo != null) {
                                            val fromIdx = currentOrder.indexOfFirst { it.id == activeId }
                                            val targetId = targetInfo.key as? String
                                            val toIdx = currentOrder.indexOfFirst { it.id == targetId }
                                            if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                val mutable = currentOrder.toMutableList()
                                                val moved = mutable.removeAt(fromIdx)
                                                mutable.add(toIdx, moved)
                                                draggingOrder = mutable
                                                pendingSourceOffset = draggedInfo.offset
                                                lastSwapUptimeMs = change.uptimeMillis
                                                dragOffset += Offset(
                                                    x = (draggedInfo.offset.x - targetInfo.offset.x).toFloat(),
                                                    y = (draggedInfo.offset.y - targetInfo.offset.y).toFloat()
                                                )
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (draggingCardId != null) {
                                            val finalOrder = latestDraggingOrder ?: latestCards
                                            val changed = finalOrder.map { it.id } != latestCards.map { it.id }
                                            if (changed) {
                                                latestOnReorder(finalOrder.map { it.id })
                                            } else {
                                                draggingOrder = null
                                            }
                                        }
                                        draggingCardId = null
                                        dragOffset = Offset.Zero
                                        pendingSourceOffset = null
                                    },
                                    onDragCancel = {
                                        draggingCardId = null
                                        dragOffset = Offset.Zero
                                        draggingOrder = null
                                        pendingSourceOffset = null
                                    }
                                )
                            },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(displayedCards, key = { it.id }) { card ->
                            val isDragging = draggingCardId == card.id
                            val slotIdx = collageCardIds.indexOf(card.id)
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (isDragging) {
                                            Modifier
                                        } else {
                                            Modifier.animateItem(
                                                placementSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    )
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.03f
                                            scaleY = 1.03f
                                        }
                                    }
                            ) {
                                TextCardSquareTile(
                                    card = card,
                                    importedFonts = importedFonts,
                                    isInCollage = slotIdx >= 0,
                                    collageSlotNumber = if (slotIdx >= 0) slotIdx + 1 else null,
                                    isDragging = isDragging,
                                    onEdit = { editingTarget = card },
                                    onExportPng = { triggerExportPng(card) },
                                    onDuplicate = { onDuplicateCard(card.id) },
                                    onDelete = { pendingDeleteCardId = card.id },
                                    onToggleCollage = { onToggleCardInCollage(card.id) }
                                )
                            }
                        }
                    }
                }
            } else {
                // Collage 2x2 Comparison View (1:1 squares)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = sharedTextInput,
                            onValueChange = { if (it.length <= 80) sharedTextInput = it },
                            placeholder = { Text(strings.textCollagePlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val targetIds = collageCards.map { it.id }.toSet()
                                onApplySharedText(targetIds, sharedTextInput)
                                sharedTextInput = ""
                            },
                            enabled = sharedTextInput.isNotBlank() && collageCards.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Text(strings.applyBtn, maxLines = 1, softWrap = false)
                        }
                    }

                    if (collageCards.isNotEmpty()) {
                        val collageIdsSet = remember(collageCards) { collageCards.map { it.id }.toSet() }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.collageTextSizeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    FilledTonalIconButton(
                                        onClick = { onAdjustCollageTextSizes(collageIdsSet, -3f) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("collage_text_decrease")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = "${strings.collageTextSizeLabel} -",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onAdjustCollageTextSizes(collageIdsSet, 3f) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("collage_text_increase")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "${strings.collageTextSizeLabel} +",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.collageShapeSizeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    FilledTonalIconButton(
                                        onClick = { onAdjustCollageShapeScales(collageIdsSet, -0.10f) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("collage_shape_decrease")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = "${strings.collageShapeSizeLabel} -",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onAdjustCollageShapeScales(collageIdsSet, 0.10f) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("collage_shape_increase")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "${strings.collageShapeSizeLabel} +",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Collage2x2Grid(
                        collageCards = collageCards,
                        importedFonts = importedFonts,
                        onCardClick = { editingTarget = it },
                        onSwapSlotClick = { slotIdx -> slotPickerTarget = slotIdx },
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TextCardSquareTile(
    card: TextCardItem,
    importedFonts: List<ImportedFontItem>,
    isInCollage: Boolean,
    collageSlotNumber: Int?,
    isDragging: Boolean = false,
    onEdit: () -> Unit,
    onExportPng: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleCollage: () -> Unit
) {
    val strings = LocalStudioStrings.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (isDragging || isInCollage) 1.6.dp else 1.dp,
            color = if (isDragging || isInCollage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Aspect-preserving thumbnail inside square grid tile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clipToBounds()
            ) {
                AspectPreservingTextCard(
                    card = card,
                    importedFonts = importedFonts,
                    scaleFactor = 0.68f,
                    fillContainerBackground = false,
                    modifier = Modifier.fillMaxSize()
                )
                if (abs(card.aspectRatio - 1f) > 0.05f) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = TextCardFormatPreset.fromAspectRatio(card.aspectRatio).ratioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Single compact icon action row with compact Collage slot toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleCollage,
                    shape = CircleShape,
                    color = if (isInCollage) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    border = if (isInCollage) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.testTag("toggle_collage_${card.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isInCollage) Icons.Rounded.Check else Icons.Rounded.GridView,
                            contentDescription = strings.collageTab,
                            tint = if (isInCollage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        if (collageSlotNumber != null) {
                            Text(
                                text = "$collageSlotNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                IconButton(onClick = onExportPng, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = strings.exportPng,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = strings.duplicateLabel,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteBtn,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Collage2x2Grid(
    collageCards: List<TextCardItem>,
    importedFonts: List<ImportedFontItem>,
    onCardClick: (TextCardItem) -> Unit,
    onSwapSlotClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val slots = remember(collageCards) {
        List(4) { idx -> collageCards.getOrNull(idx) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (rowIdx in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIdx in 0..1) {
                    val slotIdx = rowIdx * 2 + colIdx
                    val card = slots[slotIdx]
                    if (card != null) {
                        Surface(
                            onClick = { onCardClick(card) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clipToBounds()
                            ) {
                                AspectPreservingTextCard(
                                    card = card,
                                    importedFonts = importedFonts,
                                    scaleFactor = 0.62f,
                                    fillContainerBackground = false,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (onSwapSlotClick != null) {
                                    Surface(
                                        onClick = { onSwapSlotClick(slotIdx) },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.58f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = strings.pickCardSlotPrefix,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onSwapSlotClick?.invoke(slotIdx) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${strings.textAddSlotPrefix} #${slotIdx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresentationSlideTile(
    index: Int,
    total: Int,
    slide: TextCardItem,
    importedFonts: List<ImportedFontItem>,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onExportPng: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStudioStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clipToBounds()
                    .clickable(onClick = onEdit)
            ) {
                StyledTextCardContent(
                    card = slide.copy(aspectRatio = 16f / 9f),
                    importedFonts = importedFonts
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMoveDown, enabled = index < total - 1, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onExportPng, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateLabel, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PresentationSlideshowDialog(
    slides: List<TextCardItem>,
    importedFonts: List<ImportedFontItem>,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var currentIndex by remember(slides) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val currentSlide = slides.getOrNull(safeIndex)

    StudioOverlayPortal(
        key = "presentation_slideshow",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
        ) {
            if (currentSlide != null) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        StyledTextCardContent(
                            card = currentSlide.copy(aspectRatio = 16f / 9f),
                            importedFonts = importedFonts
                        )
                    }
                }
            }

            // Bottom Navigation Overlay
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        enabled = safeIndex > 0
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = strings.cardsPrevDesc,
                            tint = if (safeIndex > 0) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    Text(
                        text = "${safeIndex + 1} / ${slides.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(
                        onClick = { if (safeIndex < slides.lastIndex) currentIndex = safeIndex + 1 },
                        enabled = safeIndex < slides.lastIndex
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = strings.cardsNextDesc,
                            tint = if (safeIndex < slides.lastIndex) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CollageFullscreenDialog(
    collageCards: List<TextCardItem>,
    importedFonts: List<ImportedFontItem>,
    onCardClick: (TextCardItem) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    StudioOverlayPortal(
        key = "collage_fullscreen",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0D))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val side = minOf(maxWidth, maxHeight, 680.dp)
                Collage2x2Grid(
                    collageCards = collageCards,
                    importedFonts = importedFonts,
                    onCardClick = { card ->
                        onDismiss()
                        onCardClick(card)
                    },
                    onSwapSlotClick = null,
                    modifier = Modifier.size(side)
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                }
            }
        }
    }
}
