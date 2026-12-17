package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.LocalStudioStrings
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.BoardWorkspace
import kotlinx.coroutines.delay
import com.example.model.ImportedFontItem
import com.example.model.ReferenceStackWorkspace
import com.example.model.SketchbookFormat
import com.example.model.SketchbookPage
import com.example.model.SketchbookPageFit
import com.example.model.SketchbookPaperPresets
import com.example.model.SketchbookWorkspace
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardItem
import com.example.model.toComposeColorOrNull
import com.example.ui.components.AspectPreservingTextCard
import com.example.ui.components.DoubleSpreadLeafContent
import com.example.ui.components.SketchbookCoverSurface
import com.example.ui.components.SketchbookFormatChipRow
import com.example.ui.components.SketchbookSettingsDialog
import com.example.ui.components.SketchbookShelfCard
import com.example.ui.components.SketchbookSpreadSlot
import com.example.ui.components.SketchbookStackShelfCard
import com.example.ui.components.SketchbookTextCardPickerSheet
import com.example.ui.components.SpreadPaperLeaf
import com.example.ui.components.StudioOverlayPortal
import com.example.ui.components.TextCardEditorSheet
import com.example.ui.components.TextCardPngExporter
import com.example.ui.components.UnifiedColorStripPicker
import com.example.ui.components.buildSketchbookSpreadSlots
import com.example.ui.components.contrastingPaperInkColor
import com.example.ui.components.sketchbookPageImageRequest
import com.example.ui.components.sketchbookPaperEdgeColors
import com.example.ui.components.slotIndexForPage
import com.example.ui.viewmodel.SketchbookViewState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private enum class SketchbookTextTarget {
    NEW_PAGE,
    EDIT_PAGE,
    FRONT_COVER,
    BACK_COVER
}

private data class TextCardSheetRequest(
    val bookId: String,
    val target: SketchbookTextTarget,
    val pageId: String? = null,
    val existingCard: TextCardItem? = null
)

private sealed interface ShelfEntry {
    val key: String
    val bookIds: List<String>

    data class Single(val book: SketchbookWorkspace) : ShelfEntry {
        override val key: String = "single_${book.id}"
        override val bookIds: List<String> = listOf(book.id)
    }

    data class Stack(
        val stackId: String,
        val title: String,
        val books: List<SketchbookWorkspace>
    ) : ShelfEntry {
        override val key: String = "stack_$stackId"
        override val bookIds: List<String> = books.map { it.id }
    }
}

private fun buildShelfEntries(books: List<SketchbookWorkspace>): List<ShelfEntry> {
    val grouped = HashMap<String, MutableList<SketchbookWorkspace>>()
    books.forEach { book ->
        val sid = book.stackId?.takeIf { it.isNotBlank() }
        if (sid != null) {
            grouped.getOrPut(sid) { mutableListOf() }.add(book)
        }
    }
    val emittedStacks = HashSet<String>()
    return buildList {
        books.forEach { book ->
            val sid = book.stackId?.takeIf { it.isNotBlank() }
            val stackBooks = if (sid != null) grouped[sid] else null
            if (sid != null && stackBooks != null && stackBooks.size >= 2) {
                if (emittedStacks.add(sid)) {
                    val stackTitle = stackBooks.firstNotNullOfOrNull { it.stackTitle?.takeIf(String::isNotBlank) }
                        ?: stackBooks.first().title
                    add(ShelfEntry.Stack(stackId = sid, title = stackTitle, books = stackBooks))
                }
            } else {
                add(ShelfEntry.Single(book))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SketchbookScreen(
    sketchbooks: List<SketchbookWorkspace>,
    activeSketchbookId: String?,
    viewState: SketchbookViewState = SketchbookViewState(),
    onOpenBookView: (String, Boolean, Int?) -> Unit = { _, _, _ -> },
    onCloseBookView: () -> Unit = {},
    onSetGridView: (Boolean) -> Unit = {},
    onSetShelfGridView: (Boolean) -> Unit = {},
    onSetSpreadIndex: (String, Int) -> Unit = { _, _ -> },
    getSavedBookZoom: (String, Int) -> Triple<Float, Float, Float>? = { _, _ -> null },
    onSaveBookZoom: (String, Int, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
    getSavedShelfScroll: () -> Pair<Int, Int> = { 0 to 0 },
    onSaveShelfScroll: (Int, Int) -> Unit = { _, _ -> },
    textCards: List<TextCardItem> = emptyList(),
    importedFonts: List<ImportedFontItem> = emptyList(),
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    referenceStacks: List<ReferenceStackWorkspace> = emptyList(),
    boards: List<BoardWorkspace> = emptyList(),
    onSelectSketchbook: (String) -> Unit,
    onCreateSketchbook: (String, String, String, String, Boolean) -> Unit,
    onRenameSketchbook: (String, String) -> Unit,
    onDuplicateSketchbook: (String) -> Unit = {},
    onUpdateCoverColor: (String, String) -> Unit,
    onUpdateBookSettings: (String, String?, String?, Boolean?, String?, String?, Boolean?) -> Unit = { _, _, _, _, _, _, _ -> },
    onSetCoverImageFromUri: (String, Uri) -> Unit,
    onSetBackCoverImageFromUri: (String, Uri) -> Unit = { _, _ -> },
    onSetCoverPage: (String, String?) -> Unit,
    onSetBackCoverPage: (String, String?) -> Unit = { _, _ -> },
    onSetCoverTextCard: (String, TextCardItem?, String?) -> Unit = { _, _, _ -> },
    onSetBackCoverTextCard: (String, TextCardItem?, String?) -> Unit = { _, _, _ -> },
    onUpdateCoverFitMode: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onSwapCovers: (String) -> Unit = {},
    onDeleteSketchbook: (String) -> Unit,
    onAddPagesFromUris: (String, List<Uri>) -> Unit,
    onAddBlankPage: (String, Int?, Boolean) -> Unit = { _, _, _ -> },
    onClearPageToBlank: (String, String) -> Unit = { _, _ -> },
    onSetPageImageFromUri: (String, String, Uri) -> Unit = { _, _, _ -> },
    onAddTextCardPage: (String, TextCardItem, String, Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateTextCardPage: (String, String, TextCardItem, String) -> Unit = { _, _, _, _ -> },
    onUpdatePageOptions: (String, String, String?, Boolean?) -> Unit = { _, _, _, _ -> },
    onDeletePage: (String, String) -> Unit,
    onReorderPages: (String, Int, Int) -> Unit,
    onReorderPagesById: (String, List<String>) -> Unit = { _, _ -> },
    onReorderSketchbooks: (List<String>) -> Unit = {},
    onStackSketchbooks: (String, String, String?) -> Unit = { _, _, _ -> },
    onUnstackSketchbook: (String) -> Unit = {},
    onRenameSketchbookStack: (String, String) -> Unit = { _, _ -> },
    onDisbandSketchbookStack: (String) -> Unit = {},
    onSendPagesToCards: (List<String>) -> Unit,
    onSendPagesToBoard: (List<String>) -> Unit,
    onImportCustomFont: () -> Unit = {},
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit = {},
    onImportTextBgImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportTextBgFromFile: suspend (String) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openedBookId = viewState.openedBookId
    val isGridView = viewState.isGridView
    val spreadIndex = openedBookId?.let { viewState.spreadIndexByBook[it] } ?: 1
    var bookOpenSeq by remember { mutableIntStateOf(0) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newBookTitle by remember { mutableStateOf("") }
    var newBookColorHex by remember { mutableStateOf("#272D38") }
    var newBookFormat by remember { mutableStateOf(SketchbookFormat.PORTRAIT_3_4) }
    var newBookPaperHex by remember { mutableStateOf(SketchbookPaperPresets.colors.first()) }
    var newBookShowNumbers by remember { mutableStateOf(true) }
    var pendingScrollToNewBook by remember { mutableStateOf(false) }
    var firstBookIdBeforeCreate by remember { mutableStateOf<String?>(null) }

    var renamingBook by remember { mutableStateOf<SketchbookWorkspace?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var settingsBook by remember { mutableStateOf<SketchbookWorkspace?>(null) }
    var sendPromptPaths by remember { mutableStateOf<List<String>?>(null) }
    var pendingAddBookId by remember { mutableStateOf<String?>(null) }
    var pendingCoverUriTarget by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingPageImageTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var inspectingPage by remember { mutableStateOf<Pair<SketchbookWorkspace, SketchbookPage>?>(null) }
    var coverActionsTarget by remember { mutableStateOf<Pair<SketchbookWorkspace, Boolean>?>(null) }
    var textPickerRequest by remember { mutableStateOf<TextCardSheetRequest?>(null) }
    var textEditorRequest by remember { mutableStateOf<TextCardSheetRequest?>(null) }
    var textEditorDoubleSpread by remember { mutableStateOf(false) }
    var stackingSourceBook by remember { mutableStateOf<SketchbookWorkspace?>(null) }
    var browsingStackId by remember { mutableStateOf<String?>(null) }
    var renamingStackPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renameStackDraft by remember { mutableStateOf("") }
    var pendingDeleteAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    pendingDeleteAction?.let { (message, action) ->
        com.example.ui.components.ConfirmDeleteDialog(
            message = message,
            onConfirm = {
                action()
                pendingDeleteAction = null
            },
            onDismiss = { pendingDeleteAction = null }
        )
    }

    val openedBook = remember(sketchbooks, openedBookId) {
        openedBookId?.let { id -> sketchbooks.firstOrNull { it.id == id } }
    }

    LaunchedEffect(openedBookId, sketchbooks) {
        if (openedBookId != null && openedBook == null) {
            onCloseBookView()
        }
    }

    LaunchedEffect(openedBookId, isGridView) {
        if (openedBookId == null || isGridView) {
            bookOpenSeq = 0
        }
    }

    BackHandler(enabled = inspectingPage != null || coverActionsTarget != null || openedBook != null) {
        when {
            inspectingPage != null -> inspectingPage = null
            coverActionsTarget != null -> coverActionsTarget = null
            isGridView -> onSetGridView(false)
            openedBook != null -> onCloseBookView()
        }
    }

    val pagesPickerMaxItems = remember { safeMultiPhotoPickLimit() }
    val pagesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = pagesPickerMaxItems)
    ) { uris ->
        val targetId = pendingAddBookId ?: openedBookId ?: activeSketchbookId
        pendingAddBookId = null
        if (uris.isNotEmpty() && !targetId.isNullOrBlank()) {
            onAddPagesFromUris(targetId, uris)
        }
    }

    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingCoverUriTarget
        pendingCoverUriTarget = null
        if (uri != null && target != null) {
            if (target.second) {
                onSetCoverImageFromUri(target.first, uri)
            } else {
                onSetBackCoverImageFromUri(target.first, uri)
            }
        }
    }

    val singlePageImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingPageImageTarget
        pendingPageImageTarget = null
        if (uri != null && target != null) {
            onSetPageImageFromUri(target.first, target.second, uri)
        }
    }

    suspend fun renderAndApplyTextCard(request: TextCardSheetRequest, card: TextCardItem, doubleSpread: Boolean) {
        val tempFile = withContext(Dispatchers.IO) {
            val bmp = TextCardPngExporter.renderCardBitmap(
                context = context,
                card = card,
                importedFonts = importedFonts
            )
            val out = File(context.cacheDir, "skb_txt_${System.currentTimeMillis()}.png")
            out.outputStream().use { stream ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bmp.recycle()
            out.absolutePath
        }
        when (request.target) {
            SketchbookTextTarget.NEW_PAGE -> onAddTextCardPage(request.bookId, card, tempFile, doubleSpread)
            SketchbookTextTarget.EDIT_PAGE -> request.pageId?.let { onUpdateTextCardPage(request.bookId, it, card, tempFile) }
            SketchbookTextTarget.FRONT_COVER -> onSetCoverTextCard(request.bookId, card, tempFile)
            SketchbookTextTarget.BACK_COVER -> onSetBackCoverTextCard(request.bookId, card, tempFile)
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.sketchbookNewBtn) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = newBookTitle,
                        onValueChange = { if (it.length <= 40) newBookTitle = it },
                        label = { Text(strings.nameLabel) },
                        placeholder = { Text(strings.sketchbookTitle) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.sketchbookFormatLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SketchbookFormatChipRow(
                        selectedFormat = newBookFormat,
                        onSelectFormat = { newBookFormat = it }
                    )
                    Text(
                        text = strings.sketchbookCoverColorLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UnifiedColorStripPicker(
                        selectedHex = newBookColorHex,
                        onSelectHex = { newBookColorHex = it }
                    )
                    Text(
                        text = strings.sketchbookPaperColorLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    UnifiedColorStripPicker(
                        selectedHex = newBookPaperHex,
                        colors = SketchbookPaperPresets.colors,
                        onSelectHex = { newBookPaperHex = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.sketchbookPageNumbersLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = newBookShowNumbers, onCheckedChange = { newBookShowNumbers = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        firstBookIdBeforeCreate = sketchbooks.firstOrNull()?.id
                        pendingScrollToNewBook = true
                        onSaveShelfScroll(0, 0)
                        onCreateSketchbook(
                            newBookTitle.ifBlank { "${strings.sketchbookTitle} ${sketchbooks.size + 1}" },
                            newBookColorHex,
                            newBookFormat.name,
                            newBookPaperHex,
                            newBookShowNumbers
                        )
                        newBookTitle = ""
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("sketchbook_create_confirm_button")
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    renamingBook?.let { book ->
        AlertDialog(
            onDismissRequest = { renamingBook = null },
            title = { Text(strings.sketchbookRenameTitle) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { if (it.length <= 40) renameDraft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameDraft.isNotBlank()) {
                            onRenameSketchbook(book.id, renameDraft.trim())
                        }
                        renamingBook = null
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingBook = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    settingsBook?.let { targetBook ->
        val latest = sketchbooks.firstOrNull { it.id == targetBook.id } ?: targetBook
        SketchbookSettingsDialog(
            book = latest,
            onSave = { formatKey, paperHex, showNumbers, coverHex, bulkFitMode, bulkDoubleSpread ->
                onUpdateBookSettings(
                    latest.id,
                    formatKey,
                    paperHex,
                    showNumbers,
                    coverHex,
                    bulkFitMode,
                    bulkDoubleSpread
                )
            },
            onSwapCovers = { onSwapCovers(latest.id) },
            onDismiss = { settingsBook = null }
        )
    }

    coverActionsTarget?.let { (targetBook, isFront) ->
        val book = sketchbooks.firstOrNull { it.id == targetBook.id } ?: targetBook
        val hasImageOrCard = if (isFront) {
            !book.coverImagePath.isNullOrBlank() || book.coverTextCard != null
        } else {
            !book.backCoverImagePath.isNullOrBlank() || book.backCoverTextCard != null
        }
        AlertDialog(
            onDismissRequest = { coverActionsTarget = null },
            title = {
                Text(if (isFront) strings.sketchbookFrontCoverLabel else strings.sketchbookBackCoverLabel)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            coverActionsTarget = null
                            pendingCoverUriTarget = book.id to isFront
                            coverImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.bgImageLabel)
                    }
                    OutlinedButton(
                        onClick = {
                            val existingCard = if (isFront) book.coverTextCard else book.backCoverTextCard
                            val target = if (isFront) SketchbookTextTarget.FRONT_COVER else SketchbookTextTarget.BACK_COVER
                            coverActionsTarget = null
                            if (existingCard != null) {
                                textEditorDoubleSpread = false
                                textEditorRequest = TextCardSheetRequest(
                                    bookId = book.id,
                                    target = target,
                                    existingCard = existingCard
                                )
                            } else {
                                textPickerRequest = TextCardSheetRequest(
                                    bookId = book.id,
                                    target = target
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sketchbookCustomizeTextCardBtn)
                    }
                    if (hasImageOrCard) {
                        val coverFit = if (isFront) book.coverFitModeEnum else book.backCoverFitModeEnum
                        val isCoverFill = coverFit == SketchbookPageFit.FILL
                        OutlinedButton(
                            onClick = {
                                val nextFit = if (isCoverFill) SketchbookPageFit.FIT.name else SketchbookPageFit.FILL.name
                                onUpdateCoverFitMode(book.id, isFront, nextFit)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${strings.sketchbookPageFitLabel}: ${if (isCoverFill) strings.sketchbookFitFill else strings.sketchbookFitContain}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            coverActionsTarget = null
                            settingsBook = book
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sketchbookSettingsTitle)
                    }
                    if (hasImageOrCard) {
                        OutlinedButton(
                            onClick = {
                                if (isFront) onSetCoverPage(book.id, null) else onSetBackCoverPage(book.id, null)
                                coverActionsTarget = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.sketchbookClearCoverBtn)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { coverActionsTarget = null }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    sendPromptPaths?.let { paths ->
        AlertDialog(
            onDismissRequest = { sendPromptPaths = null },
            title = { Text(strings.sketchbookSendToBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onSendPagesToCards(paths)
                            sendPromptPaths = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sendToCardsBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            onSendPagesToBoard(paths)
                            sendPromptPaths = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sendToBoardBtn)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { sendPromptPaths = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    textPickerRequest?.let { req ->
        val sheetTitle = when (req.target) {
            SketchbookTextTarget.FRONT_COVER -> strings.sketchbookFrontCoverLabel
            SketchbookTextTarget.BACK_COVER -> strings.sketchbookBackCoverLabel
            else -> strings.sketchbookAddTextPageBtn
        }
        SketchbookTextCardPickerSheet(
            title = sheetTitle,
            textCards = textCards,
            importedFonts = importedFonts,
            onPickExisting = { picked ->
                scope.launch {
                    renderAndApplyTextCard(req, picked, doubleSpread = false)
                }
            },
            onCreateNew = {
                textEditorDoubleSpread = false
                textEditorRequest = req
            },
            onDismiss = { textPickerRequest = null }
        )
    }

    textEditorRequest?.let { req ->
        val bookAspect = sketchbooks.firstOrNull { it.id == req.bookId }?.formatEnum?.aspectRatio ?: 0.75f
        TextCardEditorSheet(
            initialCard = req.existingCard,
            importedFonts = importedFonts,
            cardAspectRatio = req.existingCard?.aspectRatio ?: bookAspect,
            enabledPixelDims = enabledPixelDims,
            referenceStacks = referenceStacks,
            boards = boards,
            onImportFontClick = onImportCustomFont,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onImportBackgroundImage = onImportTextBgImage,
            onImportBackgroundFromFile = onImportTextBgFromFile,
            onExportPng = { onShowMessage(strings.saveBtn) },
            onDismiss = { textEditorRequest = null },
            onSave = { savedCard ->
                val spreadFlag = textEditorDoubleSpread
                textEditorRequest = null
                scope.launch {
                    renderAndApplyTextCard(req, savedCard, doubleSpread = spreadFlag)
                }
            }
        )
    }

    // Fullscreen Page Inspector overlay
    StudioOverlayPortal(
        key = "sketchbook_page_inspector",
        visible = inspectingPage != null,
        onDismiss = { inspectingPage = null }
    ) {
        val current = inspectingPage ?: return@StudioOverlayPortal
        val book = sketchbooks.firstOrNull { it.id == current.first.id } ?: current.first
        val page = book.pages.firstOrNull { it.id == current.second.id } ?: current.second
        var zoom by remember(page.id) { mutableFloatStateOf(1f) }
        var panOffset by remember(page.id) { mutableStateOf(Offset.Zero) }
        val isFill = page.fitModeEnum == SketchbookPageFit.FILL
        val inspectPaperColor = book.paperColorHex.toComposeColorOrNull() ?: Color(0xFFF6F2E9)
        val inspectPaperInk = contrastingPaperInkColor(inspectPaperColor)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF508090C))
                .pointerInput(page.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoom = if (zoom > 1.05f) 1f else 2.2f
                            panOffset = Offset.Zero
                        }
                    )
                }
                .pointerInput(page.id) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        val nextZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                        zoom = nextZoom
                        panOffset = if (nextZoom <= 1.02f) Offset.Zero else panOffset + pan
                    }
                }
        ) {
            if (page.isBlank) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = inspectPaperColor,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth(0.78f)
                            .aspectRatio(book.formatEnum.aspectRatio.coerceIn(0.6f, 1.65f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NoteAdd,
                                contentDescription = null,
                                tint = inspectPaperInk.copy(alpha = 0.55f),
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = strings.sketchbookBlankPageLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = inspectPaperInk.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            } else if (page.textCard != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFill) 0.dp else 28.dp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AspectPreservingTextCard(
                        card = page.textCard,
                        importedFonts = importedFonts,
                        fillContainerBackground = isFill,
                        fallbackBgColor = inspectPaperColor,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                AsyncImage(
                    model = remember(page.filePath) {
                        ImageRequest.Builder(context)
                            .data(File(page.filePath))
                            .size(1600)
                            .precision(Precision.INEXACT)
                            .memoryCacheKey("skb_${page.filePath}_1600")
                            .placeholderMemoryCacheKey("skb_${page.filePath}_1280")
                            .crossfade(false)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f)
                ) {
                    IconButton(onClick = { inspectingPage = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!page.isBlank) {
                        Surface(
                            onClick = {
                                val nextFit = if (isFill) SketchbookPageFit.FIT.name else SketchbookPageFit.FILL.name
                                onUpdatePageOptions(book.id, page.id, nextFit, null)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isFill) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.66f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isFill) strings.sketchbookFitFill else strings.sketchbookFitContain,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            onUpdatePageOptions(book.id, page.id, null, !page.isDoubleSpread)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (page.isDoubleSpread) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.66f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("2P", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (page.textCard != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.66f)
                        ) {
                            IconButton(
                                onClick = {
                                    inspectingPage = null
                                    textEditorDoubleSpread = page.isDoubleSpread
                                    textEditorRequest = TextCardSheetRequest(
                                        bookId = book.id,
                                        target = SketchbookTextTarget.EDIT_PAGE,
                                        pageId = page.id,
                                        existingCard = page.textCard
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editTextCardDesc, tint = Color.White)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                if (page.isBlank) {
                    Surface(
                        onClick = {
                            pendingPageImageTarget = book.id to page.id
                            singlePageImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(strings.bgImageLabel, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        onClick = {
                            inspectingPage = null
                            textPickerRequest = TextCardSheetRequest(
                                bookId = book.id,
                                target = SketchbookTextTarget.EDIT_PAGE,
                                pageId = page.id
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(strings.sketchbookAddTextPageBtn, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    Surface(
                        onClick = {
                            onSetCoverPage(book.id, page.filePath)
                            inspectingPage = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD166), modifier = Modifier.size(16.dp))
                            Text(strings.sketchbookSetCoverBtn, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Surface(
                        onClick = {
                            onSetBackCoverPage(book.id, page.filePath)
                            inspectingPage = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Flip, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(strings.sketchbookSetBackCoverBtn, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.68f)) {
                        IconButton(onClick = { sendPromptPaths = listOf(page.filePath) }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.sketchbookSendToBtn, tint = Color.White)
                        }
                    }

                    Surface(
                        onClick = {
                            pendingDeleteAction = strings.confirmClearPageMsg to {
                                onClearPageToBlank(book.id, page.id)
                                inspectingPage = null
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(strings.sketchbookClearToBlankBtn, color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.68f)) {
                        IconButton(
                            onClick = {
                                pendingDeleteAction = strings.confirmDeleteGenericMsg to {
                                    onDeletePage(book.id, page.id)
                                    inspectingPage = null
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, tint = Color(0xFFFF7D7D))
                        }
                    }
                }
            }
        }
    }

    if (stackingSourceBook != null) {
        val srcBook = stackingSourceBook!!
        val candidates = remember(sketchbooks, srcBook.id) {
            sketchbooks.filter { it.id != srcBook.id && (srcBook.stackId == null || it.stackId != srcBook.stackId) }
        }
        AlertDialog(
            onDismissRequest = { stackingSourceBook = null },
            title = { Text(strings.sketchbookStackWithBtn) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!srcBook.stackId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                onUnstackSketchbook(srcBook.id)
                                stackingSourceBook = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.LayersClear, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.sketchbookUnstackBtn)
                        }
                    }
                    candidates.forEach { target ->
                        val targetLabel = target.stackTitle?.takeIf { it.isNotBlank() } ?: target.title
                        val targetColor = target.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                        Surface(
                            onClick = {
                                onStackSketchbooks(srcBook.id, target.id, targetLabel)
                                stackingSourceBook = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 24.dp, height = 32.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(targetColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = target.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${target.pages.size} ${strings.sketchbookPagesWord}" +
                                            if (!target.stackTitle.isNullOrBlank()) " · ${target.stackTitle}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { stackingSourceBook = null }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    if (renamingStackPair != null) {
        val (targetStackId, _) = renamingStackPair!!
        AlertDialog(
            onDismissRequest = { renamingStackPair = null },
            title = { Text(strings.sketchbookStackNameLabel) },
            text = {
                OutlinedTextField(
                    value = renameStackDraft,
                    onValueChange = { renameStackDraft = it.take(40) },
                    singleLine = true,
                    label = { Text(strings.sketchbookStackNameLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = renameStackDraft.trim()
                        if (clean.isNotEmpty()) {
                            onRenameSketchbookStack(targetStackId, clean)
                        }
                        renamingStackPair = null
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingStackPair = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (browsingStackId != null) {
        val targetStackId = browsingStackId!!
        val stackBooks = remember(sketchbooks, targetStackId) {
            sketchbooks.filter { it.stackId == targetStackId }
        }
        if (stackBooks.isEmpty()) {
            LaunchedEffect(targetStackId) { browsingStackId = null }
        } else {
            val currentStackTitle = stackBooks.firstNotNullOfOrNull { it.stackTitle?.takeIf(String::isNotBlank) }
                ?: stackBooks.first().title
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { browsingStackId = null },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    val isCompactLandscapeSheet = maxWidth > maxHeight && maxHeight < 480.dp

                    @Composable
                    fun StackBooksListColumn(listModifier: Modifier) {
                        Column(
                            modifier = listModifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            stackBooks.forEachIndexed { idx, book ->
                                val cColor = book.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                                Surface(
                                    onClick = {
                                        browsingStackId = null
                                        val bookSlots = buildSketchbookSpreadSlots(book)
                                        val savedSlot = viewState.spreadIndexByBook[book.id]
                                        val resumeSlot = if (savedSlot != null && savedSlot in 1 until bookSlots.size && bookSlots[savedSlot] !is SketchbookSpreadSlot.BackCover) {
                                            savedSlot
                                        } else {
                                            1
                                        }
                                        onSelectSketchbook(book.id)
                                        onOpenBookView(book.id, false, resumeSlot)
                                        bookOpenSeq++
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (book.id == activeSketchbookId) 1.5.dp else 1.dp,
                                        color = if (book.id == activeSketchbookId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SketchbookCoverSurface(
                                            coverColor = cColor,
                                            imagePath = book.coverImagePath,
                                            textCard = book.coverTextCard,
                                            importedFonts = importedFonts,
                                            isFrontCover = true,
                                            title = book.title,
                                            scaleFactor = 0.22f,
                                            fitMode = book.coverFitModeEnum,
                                            onClick = {},
                                            modifier = Modifier.size(width = 48.dp, height = 64.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = book.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${book.pages.size} ${strings.sketchbookPagesWord} · ${book.formatEnum.ratioLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (idx > 0) {
                                            IconButton(
                                                onClick = {
                                                    val prevBook = stackBooks[idx - 1]
                                                    val allIds = sketchbooks.map { it.id }.toMutableList()
                                                    val iA = allIds.indexOf(book.id)
                                                    val iB = allIds.indexOf(prevBook.id)
                                                    if (iA >= 0 && iB >= 0) {
                                                        allIds[iA] = prevBook.id
                                                        allIds[iB] = book.id
                                                        onReorderSketchbooks(allIds)
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                                            }
                                        }
                                        if (idx < stackBooks.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    val nextBook = stackBooks[idx + 1]
                                                    val allIds = sketchbooks.map { it.id }.toMutableList()
                                                    val iA = allIds.indexOf(book.id)
                                                    val iB = allIds.indexOf(nextBook.id)
                                                    if (iA >= 0 && iB >= 0) {
                                                        allIds[iA] = nextBook.id
                                                        allIds[iB] = book.id
                                                        onReorderSketchbooks(allIds)
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                browsingStackId = null
                                                onSelectSketchbook(book.id)
                                                onOpenBookView(book.id, true, null)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.GridView, contentDescription = strings.sketchbookOpenGridDesc, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                onUnstackSketchbook(book.id)
                                                if (stackBooks.size <= 2) browsingStackId = null
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.LayersClear, contentDescription = strings.sketchbookUnstackBtn, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isCompactLandscapeSheet) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(bottom = 14.dp)
                                .heightIn(max = 310.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(0.36f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = currentStackTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stackBooks.size} ${strings.sketchbookBooksWord}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            renameStackDraft = currentStackTitle
                                            renamingStackPair = targetStackId to currentStackTitle
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = strings.sketchbookStackNameLabel)
                                    }
                                    FilledTonalIconButton(
                                        onClick = {
                                            onDisbandSketchbookStack(targetStackId)
                                            browsingStackId = null
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.LayersClear, contentDescription = strings.sketchbookDisbandStackBtn)
                                    }
                                }
                            }
                            StackBooksListColumn(
                                listModifier = Modifier.weight(0.64f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(bottom = 24.dp)
                                .heightIn(max = 560.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentStackTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${stackBooks.size} ${strings.sketchbookBooksWord}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        renameStackDraft = currentStackTitle
                                        renamingStackPair = targetStackId to currentStackTitle
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.sketchbookStackNameLabel)
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        onDisbandSketchbookStack(targetStackId)
                                        browsingStackId = null
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.LayersClear, contentDescription = strings.sketchbookDisbandStackBtn)
                                }
                            }
                            StackBooksListColumn(
                                listModifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactLandscape = maxHeight < 500.dp && maxWidth > maxHeight
        val isWide = maxWidth >= 680.dp

        if (openedBook == null) {
            // SHELF VIEW
            val shelfMaxCardW = if (isCompactLandscape) 168.dp else if (isWide) 232.dp else 206.dp
            val shelfMaxCoverH = (maxHeight - if (isCompactLandscape) 154.dp else 198.dp).coerceAtLeast(88.dp)
            val gridCardW = if (isCompactLandscape) 148.dp else if (isWide) 178.dp else 160.dp
            val gridCoverH = if (isCompactLandscape) 140.dp else 188.dp
            val shelfEntries = remember(sketchbooks) { buildShelfEntries(sketchbooks) }
            val shelfHaptic = LocalHapticFeedback.current
            var draggingShelfOrder by remember { mutableStateOf<List<ShelfEntry>?>(null) }
            var committedShelfIds by remember { mutableStateOf<List<String>?>(null) }
            val displayedShelfEntries = draggingShelfOrder ?: shelfEntries
            var draggingEntryKey by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(shelfEntries, draggingEntryKey) {
                if (draggingEntryKey == null) {
                    val expected = committedShelfIds
                    val currentIds = shelfEntries.flatMap { it.bookIds }
                    if (expected != null) {
                        if (currentIds == expected) {
                            draggingShelfOrder = null
                            committedShelfIds = null
                        } else {
                            delay(1500L)
                            draggingShelfOrder = null
                            committedShelfIds = null
                        }
                    } else if (draggingShelfOrder != null) {
                        draggingShelfOrder = null
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = if (isCompactLandscape) 14.dp else 18.dp, vertical = if (isCompactLandscape) 6.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.sketchbookTitle,
                            style = if (isCompactLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCompactLandscape && displayedShelfEntries.size > 1) {
                            Text(
                                text = strings.dragReorderHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sketchbooks.isNotEmpty()) {
                            FilledTonalIconButton(
                                onClick = { onSetShelfGridView(!viewState.shelfIsGridView) },
                                modifier = Modifier
                                    .size(if (isCompactLandscape) 36.dp else 40.dp)
                                    .testTag("sketchbook_shelf_view_toggle")
                            ) {
                                Icon(
                                    imageVector = if (viewState.shelfIsGridView) Icons.Rounded.ViewCarousel else Icons.Rounded.GridView,
                                    contentDescription = if (viewState.shelfIsGridView) {
                                        strings.sketchbookShelfCarouselDesc
                                    } else {
                                        strings.sketchbookShelfGridDesc
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                newBookTitle = ""
                                newBookColorHex = StudioUnifiedPalette.colors30[
                                    (sketchbooks.size * 5) % StudioUnifiedPalette.colors30.size
                                ]
                                newBookFormat = SketchbookFormat.PORTRAIT_3_4
                                newBookPaperHex = SketchbookPaperPresets.colors.first()
                                newBookShowNumbers = true
                                showCreateDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (isCompactLandscape) 7.dp else 10.dp),
                            modifier = Modifier.testTag("sketchbook_new_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sketchbookNewBtn, maxLines = 1, softWrap = false)
                        }
                    }
                }

                if (sketchbooks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 360.dp)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(strings.sketchbookEmptyTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = strings.sketchbookEmptyDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    @Composable
                    fun RenderShelfEntryItem(entry: ShelfEntry, cardW: Dp, coverH: Dp) {
                        when (entry) {
                            is ShelfEntry.Single -> {
                                val book = entry.book
                                SketchbookShelfCard(
                                    book = book,
                                    importedFonts = importedFonts,
                                    isActive = book.id == activeSketchbookId,
                                    canDelete = sketchbooks.size > 1,
                                    maxCardWidth = cardW,
                                    maxCoverHeight = coverH,
                                    onOpenSpread = {
                                        val bookSlots = buildSketchbookSpreadSlots(book)
                                        val savedSlot = viewState.spreadIndexByBook[book.id]
                                        val resumeSlot = if (savedSlot != null && savedSlot in 1 until bookSlots.size && bookSlots[savedSlot] !is SketchbookSpreadSlot.BackCover) {
                                            savedSlot
                                        } else {
                                            1
                                        }
                                        onSelectSketchbook(book.id)
                                        onOpenBookView(book.id, false, resumeSlot)
                                        bookOpenSeq++
                                    },
                                    onOpenGrid = {
                                        onSelectSketchbook(book.id)
                                        onOpenBookView(book.id, true, null)
                                    },
                                    onAddPages = {
                                        pendingAddBookId = book.id
                                        pagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onSendPages = {
                                        val paths = book.pages.mapNotNull { it.filePath.takeIf(String::isNotBlank) }
                                        if (paths.isNotEmpty()) {
                                            sendPromptPaths = paths
                                        }
                                    },
                                    onRename = {
                                        renameDraft = book.title
                                        renamingBook = book
                                    },
                                    onDuplicate = { onDuplicateSketchbook(book.id) },
                                    onOpenSettings = { settingsBook = book },
                                    onPickFrontCoverImage = {
                                        pendingCoverUriTarget = book.id to true
                                        coverImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onCustomizeFrontCoverText = {
                                        textPickerRequest = TextCardSheetRequest(
                                            bookId = book.id,
                                            target = SketchbookTextTarget.FRONT_COVER
                                        )
                                    },
                                    onPickBackCoverImage = {
                                        pendingCoverUriTarget = book.id to false
                                        coverImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onCustomizeBackCoverText = {
                                        textPickerRequest = TextCardSheetRequest(
                                            bookId = book.id,
                                            target = SketchbookTextTarget.BACK_COVER
                                        )
                                    },
                                    onStackWith = if (sketchbooks.size > 1) {
                                        { stackingSourceBook = book }
                                    } else null,
                                    onDelete = {
                                        pendingDeleteAction = strings.confirmDeleteGenericMsg to {
                                            onDeleteSketchbook(book.id)
                                        }
                                    }
                                )
                            }

                            is ShelfEntry.Stack -> {
                                val leadBook = entry.books.firstOrNull { it.id == activeSketchbookId } ?: entry.books.first()
                                SketchbookStackShelfCard(
                                    stackId = entry.stackId,
                                    stackTitle = entry.title,
                                    books = entry.books,
                                    importedFonts = importedFonts,
                                    activeSketchbookId = activeSketchbookId,
                                    maxCardWidth = cardW,
                                    maxCoverHeight = coverH,
                                    onOpenStack = { browsingStackId = entry.stackId },
                                    onOpenTopBook = {
                                        val bookSlots = buildSketchbookSpreadSlots(leadBook)
                                        val savedSlot = viewState.spreadIndexByBook[leadBook.id]
                                        val resumeSlot = if (savedSlot != null && savedSlot in 1 until bookSlots.size && bookSlots[savedSlot] !is SketchbookSpreadSlot.BackCover) {
                                            savedSlot
                                        } else {
                                            1
                                        }
                                        onSelectSketchbook(leadBook.id)
                                        onOpenBookView(leadBook.id, false, resumeSlot)
                                        bookOpenSeq++
                                    },
                                    onRenameStack = {
                                        renameStackDraft = entry.title
                                        renamingStackPair = entry.stackId to entry.title
                                    },
                                    onDisbandStack = { onDisbandSketchbookStack(entry.stackId) }
                                )
                            }
                        }
                    }

                    if (!isCompactLandscape && displayedShelfEntries.size > 1) {
                        Text(
                            text = strings.dragReorderHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val latestShelfOrder by rememberUpdatedState(draggingShelfOrder)
                    val latestBaseEntries by rememberUpdatedState(shelfEntries)
                    val latestOnReorderSketchbooks by rememberUpdatedState(onReorderSketchbooks)

                    if (viewState.shelfIsGridView) {
                        val shelfGridState = rememberLazyGridState()
                        val newestBookId = sketchbooks.firstOrNull()?.id
                        LaunchedEffect(newestBookId, pendingScrollToNewBook) {
                            if (pendingScrollToNewBook && newestBookId != null && newestBookId != firstBookIdBeforeCreate) {
                                pendingScrollToNewBook = false
                                firstBookIdBeforeCreate = null
                                onSaveShelfScroll(0, 0)
                                shelfGridState.animateScrollToItem(0, 0)
                            }
                        }
                        var gridDragOffset by remember { mutableStateOf(Offset.Zero) }
                        var lastGridPointerY by remember { mutableFloatStateOf(0f) }
                        var lastGridSwapUptimeMs by remember { mutableLongStateOf(0L) }
                        var pendingGridSourceOffset by remember { mutableStateOf<IntOffset?>(null) }

                        LaunchedEffect(draggingEntryKey) {
                            while (draggingEntryKey != null) {
                                val viewportHeight = shelfGridState.layoutInfo.viewportSize.height.toFloat()
                                if (viewportHeight > 0f) {
                                    val edgeThreshold = (viewportHeight * 0.14f).coerceIn(64f, 150f)
                                    val scrollDelta = when {
                                        lastGridPointerY < edgeThreshold ->
                                            -((edgeThreshold - lastGridPointerY) / edgeThreshold * 18f).coerceAtLeast(4f)
                                        lastGridPointerY > viewportHeight - edgeThreshold ->
                                            (((lastGridPointerY - (viewportHeight - edgeThreshold)) / edgeThreshold) * 18f).coerceAtLeast(4f)
                                        else -> 0f
                                    }
                                    if (scrollDelta != 0f) {
                                        val scrolled = shelfGridState.scrollBy(scrollDelta)
                                        if (scrolled != 0f) {
                                            gridDragOffset += Offset(0f, scrolled)
                                        }
                                    }
                                }
                                delay(16L)
                            }
                        }

                        LazyVerticalGrid(
                            state = shelfGridState,
                            columns = GridCells.Adaptive(minSize = if (isCompactLandscape) 150.dp else 166.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { startOffset ->
                                            val hit = shelfGridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                startOffset.x.toInt() in info.offset.x..(info.offset.x + info.size.width) &&
                                                    startOffset.y.toInt() in info.offset.y..(info.offset.y + info.size.height)
                                            }
                                            val hitKey = hit?.key as? String
                                            val base = latestShelfOrder ?: latestBaseEntries
                                            if (hitKey != null && base.size > 1 && base.any { it.key == hitKey }) {
                                                draggingShelfOrder = base
                                                committedShelfIds = null
                                                draggingEntryKey = hitKey
                                                gridDragOffset = Offset.Zero
                                                lastGridPointerY = startOffset.y
                                                lastGridSwapUptimeMs = 0L
                                                pendingGridSourceOffset = null
                                                shelfHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            val activeKey = draggingEntryKey ?: return@detectDragGesturesAfterLongPress
                                            change.consume()
                                            lastGridPointerY = change.position.y
                                            gridDragOffset += dragAmount
                                            val currentOrder = latestShelfOrder ?: latestBaseEntries
                                            val visible = shelfGridState.layoutInfo.visibleItemsInfo
                                            val draggedInfo = visible.firstOrNull { it.key == activeKey }
                                                ?: return@detectDragGesturesAfterLongPress
                                            val lockedOffset = pendingGridSourceOffset
                                            if (lockedOffset != null) {
                                                if (draggedInfo.offset == lockedOffset) {
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                                pendingGridSourceOffset = null
                                            }
                                            if (change.uptimeMillis - lastGridSwapUptimeMs < 210L) {
                                                return@detectDragGesturesAfterLongPress
                                            }
                                            val pointerX = change.position.x
                                            val pointerY = change.position.y
                                            val targetInfo = visible.firstOrNull { candidate ->
                                                val candKey = candidate.key as? String
                                                val insetX = candidate.size.width * 0.14f
                                                val insetY = candidate.size.height * 0.14f
                                                candKey != null &&
                                                    candKey != activeKey &&
                                                    pointerX in (candidate.offset.x + insetX)..(candidate.offset.x + candidate.size.width - insetX) &&
                                                    pointerY in (candidate.offset.y + insetY)..(candidate.offset.y + candidate.size.height - insetY)
                                            }
                                            if (targetInfo != null) {
                                                val fromIdx = currentOrder.indexOfFirst { it.key == activeKey }
                                                val targetKey = targetInfo.key as? String
                                                val toIdx = currentOrder.indexOfFirst { it.key == targetKey }
                                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                    val mutable = currentOrder.toMutableList()
                                                    val moved = mutable.removeAt(fromIdx)
                                                    mutable.add(toIdx, moved)
                                                    draggingShelfOrder = mutable
                                                    pendingGridSourceOffset = draggedInfo.offset
                                                    lastGridSwapUptimeMs = change.uptimeMillis
                                                    gridDragOffset += Offset(
                                                        x = (draggedInfo.offset.x - targetInfo.offset.x).toFloat(),
                                                        y = (draggedInfo.offset.y - targetInfo.offset.y).toFloat()
                                                    )
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingEntryKey != null) {
                                                val finalOrder = latestShelfOrder ?: latestBaseEntries
                                                val newIds = finalOrder.flatMap { it.bookIds }
                                                val oldIds = latestBaseEntries.flatMap { it.bookIds }
                                                if (newIds != oldIds) {
                                                    committedShelfIds = newIds
                                                    latestOnReorderSketchbooks(newIds)
                                                } else {
                                                    draggingShelfOrder = null
                                                    committedShelfIds = null
                                                }
                                            }
                                            draggingEntryKey = null
                                            gridDragOffset = Offset.Zero
                                            pendingGridSourceOffset = null
                                        },
                                        onDragCancel = {
                                            draggingEntryKey = null
                                            gridDragOffset = Offset.Zero
                                            draggingShelfOrder = null
                                            committedShelfIds = null
                                            pendingGridSourceOffset = null
                                        }
                                    )
                                },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            items(displayedShelfEntries, key = { it.key }) { entry ->
                                val isDragging = draggingEntryKey == entry.key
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
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationX = gridDragOffset.x
                                                translationY = gridDragOffset.y
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                            }
                                        },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    RenderShelfEntryItem(entry, gridCardW, gridCoverH)
                                }
                            }
                        }
                    } else {
                        val initialShelfScroll = remember { getSavedShelfScroll() }
                        val shelfListState = rememberLazyListState(
                            initialFirstVisibleItemIndex = initialShelfScroll.first,
                            initialFirstVisibleItemScrollOffset = initialShelfScroll.second
                        )
                        val newestBookId = sketchbooks.firstOrNull()?.id
                        LaunchedEffect(newestBookId, pendingScrollToNewBook) {
                            if (pendingScrollToNewBook && newestBookId != null && newestBookId != firstBookIdBeforeCreate) {
                                pendingScrollToNewBook = false
                                firstBookIdBeforeCreate = null
                                onSaveShelfScroll(0, 0)
                                shelfListState.animateScrollToItem(0, 0)
                            }
                        }
                        DisposableEffect(shelfListState) {
                            onDispose {
                                onSaveShelfScroll(
                                    shelfListState.firstVisibleItemIndex,
                                    shelfListState.firstVisibleItemScrollOffset
                                )
                            }
                        }

                        var shelfDragOffsetX by remember { mutableFloatStateOf(0f) }
                        var lastShelfPointerX by remember { mutableFloatStateOf(0f) }
                        var lastShelfSwapUptimeMs by remember { mutableLongStateOf(0L) }
                        var pendingShelfSourceOffsetX by remember { mutableStateOf<Int?>(null) }

                        LaunchedEffect(draggingEntryKey) {
                            while (draggingEntryKey != null) {
                                val viewportWidth = shelfListState.layoutInfo.viewportSize.width.toFloat()
                                if (viewportWidth > 0f) {
                                    val edgeThreshold = (viewportWidth * 0.14f).coerceIn(64f, 150f)
                                    val scrollDelta = when {
                                        lastShelfPointerX < edgeThreshold ->
                                            -((edgeThreshold - lastShelfPointerX) / edgeThreshold * 18f).coerceAtLeast(4f)
                                        lastShelfPointerX > viewportWidth - edgeThreshold ->
                                            (((lastShelfPointerX - (viewportWidth - edgeThreshold)) / edgeThreshold) * 18f).coerceAtLeast(4f)
                                        else -> 0f
                                    }
                                    if (scrollDelta != 0f) {
                                        val scrolled = shelfListState.scrollBy(scrollDelta)
                                        if (scrolled != 0f) {
                                            shelfDragOffsetX += scrolled
                                        }
                                    }
                                }
                                delay(16L)
                            }
                        }

                        LazyRow(
                            state = shelfListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { startOffset ->
                                            val hit = shelfListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                startOffset.x.toInt() in info.offset..(info.offset + info.size)
                                            }
                                            val hitKey = hit?.key as? String
                                            val base = latestShelfOrder ?: latestBaseEntries
                                            if (hitKey != null && base.size > 1 && base.any { it.key == hitKey }) {
                                                draggingShelfOrder = base
                                                committedShelfIds = null
                                                draggingEntryKey = hitKey
                                                shelfDragOffsetX = 0f
                                                lastShelfPointerX = startOffset.x
                                                lastShelfSwapUptimeMs = 0L
                                                pendingShelfSourceOffsetX = null
                                                shelfHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            val activeKey = draggingEntryKey ?: return@detectDragGesturesAfterLongPress
                                            change.consume()
                                            lastShelfPointerX = change.position.x
                                            shelfDragOffsetX += dragAmount.x
                                            val currentOrder = latestShelfOrder ?: latestBaseEntries
                                            val visible = shelfListState.layoutInfo.visibleItemsInfo
                                            val draggedInfo = visible.firstOrNull { it.key == activeKey }
                                                ?: return@detectDragGesturesAfterLongPress
                                            val lockedOffset = pendingShelfSourceOffsetX
                                            if (lockedOffset != null) {
                                                if (draggedInfo.offset == lockedOffset) {
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                                pendingShelfSourceOffsetX = null
                                            }
                                            if (change.uptimeMillis - lastShelfSwapUptimeMs < 210L) {
                                                return@detectDragGesturesAfterLongPress
                                            }
                                            val pointerX = change.position.x
                                            val targetInfo = visible.firstOrNull { candidate ->
                                                val candKey = candidate.key as? String
                                                val insetX = candidate.size * 0.14f
                                                candKey != null &&
                                                    candKey != activeKey &&
                                                    pointerX in (candidate.offset + insetX)..(candidate.offset + candidate.size - insetX)
                                            }
                                            if (targetInfo != null) {
                                                val fromIdx = currentOrder.indexOfFirst { it.key == activeKey }
                                                val targetKey = targetInfo.key as? String
                                                val toIdx = currentOrder.indexOfFirst { it.key == targetKey }
                                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                    val mutable = currentOrder.toMutableList()
                                                    val moved = mutable.removeAt(fromIdx)
                                                    mutable.add(toIdx, moved)
                                                    draggingShelfOrder = mutable
                                                    pendingShelfSourceOffsetX = draggedInfo.offset
                                                    lastShelfSwapUptimeMs = change.uptimeMillis
                                                    shelfDragOffsetX += (draggedInfo.offset - targetInfo.offset).toFloat()
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (draggingEntryKey != null) {
                                                val finalOrder = latestShelfOrder ?: latestBaseEntries
                                                val newIds = finalOrder.flatMap { it.bookIds }
                                                val oldIds = latestBaseEntries.flatMap { it.bookIds }
                                                if (newIds != oldIds) {
                                                    committedShelfIds = newIds
                                                    latestOnReorderSketchbooks(newIds)
                                                } else {
                                                    draggingShelfOrder = null
                                                    committedShelfIds = null
                                                }
                                            }
                                            draggingEntryKey = null
                                            shelfDragOffsetX = 0f
                                            pendingShelfSourceOffsetX = null
                                        },
                                        onDragCancel = {
                                            draggingEntryKey = null
                                            shelfDragOffsetX = 0f
                                            draggingShelfOrder = null
                                            committedShelfIds = null
                                            pendingShelfSourceOffsetX = null
                                        }
                                    )
                                },
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            items(displayedShelfEntries, key = { it.key }) { entry ->
                                val isDragging = draggingEntryKey == entry.key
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
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationX = shelfDragOffsetX
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                            }
                                        }
                                ) {
                                    RenderShelfEntryItem(entry, shelfMaxCardW, shelfMaxCoverH)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // OPEN BOOK VIEW (SPREAD OR GRID)
            val pages = openedBook.pages
            val slots = remember(openedBook) { buildSketchbookSpreadSlots(openedBook) }
            val safeSlotIdx = spreadIndex.coerceIn(0, (slots.size - 1).coerceAtLeast(0))
            if (safeSlotIdx != spreadIndex) {
                LaunchedEffect(openedBook.id, safeSlotIdx) { onSetSpreadIndex(openedBook.id, safeSlotIdx) }
            }

            // Preload neighboring page images into Coil RAM cache to eliminate flip flicker
            LaunchedEffect(openedBook.id, safeSlotIdx, pages.size, openedBook.coverImagePath, openedBook.backCoverImagePath) {
                kotlinx.coroutines.delay(280L)
                val pathsToWarm = linkedSetOf<Pair<String, Int>>()
                openedBook.coverImagePath?.let { pathsToWarm += it to 960 }
                openedBook.backCoverImagePath?.let { pathsToWarm += it to 960 }
                val start = (safeSlotIdx - 1).coerceAtLeast(0)
                val end = (safeSlotIdx + 2).coerceAtMost(slots.lastIndex)
                for (i in start..end) {
                    when (val slot = slots.getOrNull(i)) {
                        is SketchbookSpreadSlot.DoublePage -> {
                            if (slot.page.filePath.isNotBlank()) pathsToWarm += slot.page.filePath to 1280
                        }
                        is SketchbookSpreadSlot.PairedPages -> {
                            slot.leftPage?.filePath?.takeIf { it.isNotBlank() }?.let { pathsToWarm += it to 960 }
                            slot.rightPage?.filePath?.takeIf { it.isNotBlank() }?.let { pathsToWarm += it to 960 }
                        }
                        else -> Unit
                    }
                }
                val memCache = context.imageLoader.memoryCache
                pathsToWarm.forEach { (path, sizePx) ->
                    val key = "skb_${path}_$sizePx"
                    if (memCache?.get(coil.memory.MemoryCache.Key(key)) == null) {
                        context.imageLoader.enqueue(
                            ImageRequest.Builder(context)
                                .data(File(path))
                                .size(sizePx)
                                .precision(Precision.INEXACT)
                                .memoryCacheKey(key)
                                .build()
                        )
                    }
                }
            }

            // Opening cover swing animation on opening a book from shelf
            val openSwingAnim = remember(openedBook.id, bookOpenSeq) {
                Animatable(if (bookOpenSeq > 0 && !isGridView) 0f else -180f)
            }
            LaunchedEffect(openedBook.id, bookOpenSeq) {
                if (bookOpenSeq > 0 && !isGridView) {
                    openSwingAnim.snapTo(0f)
                    StudioSoundEngine.play(StudioSoundCue.PAGE_FLIP)
                    openSwingAnim.animateTo(-180f, tween(460, easing = FastOutSlowInEasing))
                } else {
                    openSwingAnim.snapTo(-180f)
                }
            }

            val savedZoom = remember(openedBook.id, safeSlotIdx) { getSavedBookZoom(openedBook.id, safeSlotIdx) }
            var bookZoom by remember(openedBook.id, safeSlotIdx) { mutableFloatStateOf(savedZoom?.first ?: 1f) }
            var bookPan by remember(openedBook.id, safeSlotIdx) {
                mutableStateOf(
                    if (savedZoom != null) Offset(savedZoom.second, savedZoom.third) else Offset.Zero
                )
            }
            val latestBookZoom by rememberUpdatedState(bookZoom)
            val latestBookPan by rememberUpdatedState(bookPan)

            @OptIn(FlowPreview::class)
            LaunchedEffect(openedBook.id, safeSlotIdx) {
                snapshotFlow { Triple(latestBookZoom, latestBookPan.x, latestBookPan.y) }
                    .distinctUntilChanged()
                    .debounce(150L)
                    .collect { (z, px, py) ->
                        onSaveBookZoom(openedBook.id, safeSlotIdx, z, px, py)
                    }
            }
            DisposableEffect(openedBook.id, safeSlotIdx) {
                onDispose {
                    onSaveBookZoom(openedBook.id, safeSlotIdx, latestBookZoom, latestBookPan.x, latestBookPan.y)
                }
            }

            val flipAnim = remember { Animatable(0f) }
            var flipDir by remember { mutableIntStateOf(0) }

            suspend fun animatePageTurn(direction: Int) {
                if (openSwingAnim.value > -179.5f) {
                    openSwingAnim.snapTo(-180f)
                }
                if (bookZoom > 1.02f) {
                    bookZoom = 1f
                    bookPan = Offset.Zero
                    onSaveBookZoom(openedBook.id, safeSlotIdx, 1f, 0f, 0f)
                }
                if (direction > 0 && safeSlotIdx < slots.lastIndex) {
                    try {
                        flipDir = 1
                        StudioSoundEngine.play(StudioSoundCue.PAGE_FLIP)
                        flipAnim.animateTo(-180f, tween(390, easing = FastOutSlowInEasing))
                        onSetSpreadIndex(openedBook.id, (safeSlotIdx + 1).coerceAtMost(slots.lastIndex))
                    } finally {
                        flipAnim.snapTo(0f)
                        flipDir = 0
                    }
                } else if (direction < 0 && safeSlotIdx > 0) {
                    try {
                        flipDir = -1
                        StudioSoundEngine.play(StudioSoundCue.PAGE_FLIP)
                        flipAnim.animateTo(180f, tween(390, easing = FastOutSlowInEasing))
                        onSetSpreadIndex(openedBook.id, (safeSlotIdx - 1).coerceAtLeast(0))
                    } finally {
                        flipAnim.snapTo(0f)
                        flipDir = 0
                    }
                } else {
                    try {
                        if (abs(flipAnim.value) > 0.05f) {
                            flipAnim.animateTo(0f, tween(180))
                        }
                    } finally {
                        flipAnim.snapTo(0f)
                        flipDir = 0
                    }
                }
            }

            val currentSlot = slots.getOrNull(safeSlotIdx)
            val slotStatusText = when (currentSlot) {
                is SketchbookSpreadSlot.FrontCover -> strings.sketchbookFrontCoverLabel
                is SketchbookSpreadSlot.BackCover -> strings.sketchbookBackCoverLabel
                is SketchbookSpreadSlot.DoublePage -> "${currentSlot.pageIndex + 1} (2P) / ${pages.size}"
                is SketchbookSpreadSlot.PairedPages -> {
                    if (pages.isEmpty()) "0 / 0"
                    else {
                        val l = currentSlot.leftIndex?.plus(1)
                        val r = currentSlot.rightIndex?.plus(1)
                        when {
                            l != null && r != null -> "$l–$r / ${pages.size}"
                            l != null -> "$l / ${pages.size}"
                            r != null -> "$r / ${pages.size}"
                            else -> "0 / ${pages.size}"
                        }
                    }
                }
                null -> ""
            }

            @Composable
            fun OpenBookContentArea(areaModifier: Modifier) {
                if (isGridView) {
                    SketchbookGridPanel(
                        book = openedBook,
                        slots = slots,
                        importedFonts = importedFonts,
                        onOpenSlot = { slotIdx ->
                            onSetSpreadIndex(openedBook.id, slotIdx)
                            onSetGridView(false)
                        },
                        onEditFrontCover = { coverActionsTarget = openedBook to true },
                        onEditBackCover = { coverActionsTarget = openedBook to false },
                        onSwapCovers = { onSwapCovers(openedBook.id) },
                        onToggleCoverFit = { isFront ->
                            val currentFit = if (isFront) openedBook.coverFitModeEnum else openedBook.backCoverFitModeEnum
                            val nextFit = if (currentFit == SketchbookPageFit.FILL) {
                                SketchbookPageFit.FIT.name
                            } else {
                                SketchbookPageFit.FILL.name
                            }
                            onUpdateCoverFitMode(openedBook.id, isFront, nextFit)
                        },
                        onToggleFit = { page ->
                            val nextFit = if (page.fitModeEnum == SketchbookPageFit.FILL) {
                                SketchbookPageFit.FIT.name
                            } else {
                                SketchbookPageFit.FILL.name
                            }
                            onUpdatePageOptions(openedBook.id, page.id, nextFit, null)
                        },
                        onToggleDoubleSpread = { page ->
                            onUpdatePageOptions(openedBook.id, page.id, null, !page.isDoubleSpread)
                        },
                        onReorderPagesById = { orderedIds -> onReorderPagesById(openedBook.id, orderedIds) },
                        onDeletePage = { pageId ->
                            pendingDeleteAction = strings.confirmDeleteGenericMsg to {
                                onDeletePage(openedBook.id, pageId)
                            }
                        },
                        modifier = areaModifier
                    )
                } else {
                    val density = LocalDensity.current.density
                    val coverTint = openedBook.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                    val paperColor = openedBook.paperColorHex.toComposeColorOrNull() ?: Color(0xFFF6F2E9)
                    val paperEdges = sketchbookPaperEdgeColors(paperColor)
                    val pageAspect = openedBook.formatEnum.aspectRatio
                    val spreadAspect = pageAspect * 2f

                    val latestSafeIdx by rememberUpdatedState(safeSlotIdx)
                    val latestLastIdx by rememberUpdatedState(slots.lastIndex)

                    BoxWithConstraints(
                        modifier = areaModifier
                            .pointerInput(openedBook.id, safeSlotIdx, slots.size) {
                                val touchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    if (abs(flipAnim.value) < 0.5f && flipDir != 0) {
                                        flipDir = 0
                                    }
                                    var totalDragX = 0f
                                    var dragStarted = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.count { it.pressed }
                                        if (pressed == 0) break

                                        if (pressed >= 2 || bookZoom > 1.03f) {
                                            val zoomChange = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            val nextZoom = (bookZoom * zoomChange).coerceIn(1f, 4f)
                                            bookZoom = nextZoom
                                            if (nextZoom <= 1.02f) {
                                                bookPan = Offset.Zero
                                            } else {
                                                val maxPanX = (nextZoom - 1f) * size.width * 0.52f
                                                val maxPanY = (nextZoom - 1f) * size.height * 0.52f
                                                bookPan = Offset(
                                                    x = (bookPan.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                                    y = (bookPan.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                                )
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else {
                                            val change = event.changes.firstOrNull() ?: break
                                            val dx = change.position.x - change.previousPosition.x
                                            totalDragX += dx
                                            if (!dragStarted && abs(totalDragX) > touchSlop) {
                                                dragStarted = true
                                            }
                                            if (dragStarted) {
                                                change.consume()
                                                scope.launch {
                                                    if (openSwingAnim.value > -179.5f) {
                                                        openSwingAnim.snapTo(-180f)
                                                    }
                                                    val cur = flipAnim.value
                                                    val candidate = cur + (dx / size.width.coerceAtLeast(1).toFloat()) * 220f
                                                    when (flipDir) {
                                                        1 -> {
                                                            if (candidate >= 0f) {
                                                                flipAnim.snapTo(0f)
                                                                flipDir = 0
                                                            } else {
                                                                flipAnim.snapTo(candidate.coerceIn(-180f, 0f))
                                                            }
                                                        }
                                                        -1 -> {
                                                            if (candidate <= 0f) {
                                                                flipAnim.snapTo(0f)
                                                                flipDir = 0
                                                            } else {
                                                                flipAnim.snapTo(candidate.coerceIn(0f, 180f))
                                                            }
                                                        }
                                                        else -> {
                                                            if (dx < 0f && latestSafeIdx < latestLastIdx) {
                                                                flipDir = 1
                                                                flipAnim.snapTo(candidate.coerceIn(-180f, 0f))
                                                            } else if (dx > 0f && latestSafeIdx > 0) {
                                                                flipDir = -1
                                                                flipAnim.snapTo(candidate.coerceIn(0f, 180f))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (dragStarted && bookZoom <= 1.03f && flipDir != 0) {
                                        scope.launch {
                                            val cur = flipAnim.value
                                            when {
                                                flipDir == 1 && cur <= -48f && latestSafeIdx < latestLastIdx -> {
                                                    try {
                                                        StudioSoundEngine.play(StudioSoundCue.PAGE_FLIP)
                                                        flipAnim.animateTo(-180f, tween(250, easing = FastOutSlowInEasing))
                                                        onSetSpreadIndex(openedBook.id, (latestSafeIdx + 1).coerceAtMost(latestLastIdx))
                                                    } finally {
                                                        flipAnim.snapTo(0f)
                                                        flipDir = 0
                                                    }
                                                }
                                                flipDir == -1 && cur >= 48f && latestSafeIdx > 0 -> {
                                                    try {
                                                        StudioSoundEngine.play(StudioSoundCue.PAGE_FLIP)
                                                        flipAnim.animateTo(180f, tween(250, easing = FastOutSlowInEasing))
                                                        onSetSpreadIndex(openedBook.id, (latestSafeIdx - 1).coerceAtLeast(0))
                                                    } finally {
                                                        flipAnim.snapTo(0f)
                                                        flipDir = 0
                                                    }
                                                }
                                                else -> {
                                                    try {
                                                        if (abs(cur) > 0.05f) {
                                                            flipAnim.animateTo(0f, tween(180))
                                                        }
                                                    } finally {
                                                        flipAnim.snapTo(0f)
                                                        flipDir = 0
                                                    }
                                                }
                                            }
                                        }
                                    } else if (flipDir != 0 && abs(flipAnim.value) < 0.05f) {
                                        flipDir = 0
                                    }
                                }
                            }
                            .pointerInput(openedBook.id, safeSlotIdx) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (bookZoom > 1.05f) {
                                            bookZoom = 1f
                                            bookPan = Offset.Zero
                                        } else {
                                            bookZoom = 2.2f
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val availW = (maxWidth - 20.dp).coerceAtLeast(120.dp)
                        val availH = (maxHeight - 24.dp).coerceAtLeast(100.dp)
                        val singleW = min(availW.value, availH.value * pageAspect).dp
                        val singleH = (singleW.value / pageAspect).dp
                        val spreadW = min(availW.value, availH.value * spreadAspect).dp
                        val spreadH = (spreadW.value / spreadAspect).dp

                        val prevSlot = slots.getOrNull((safeSlotIdx - 1).coerceAtLeast(0))
                        val nextSlot = slots.getOrNull((safeSlotIdx + 1).coerceAtMost(slots.lastIndex))
                        val angle = flipAnim.value
                        val openAngle = openSwingAnim.value
                        val isOpeningFromShelfActive = openAngle > -179.5f &&
                            flipDir == 0 &&
                            currentSlot !is SketchbookSpreadSlot.FrontCover &&
                            currentSlot !is SketchbookSpreadSlot.BackCover

                        val isShowingFrontCoverAtRest = currentSlot is SketchbookSpreadSlot.FrontCover && flipDir == 0 && !isOpeningFromShelfActive
                        val isShowingBackCoverAtRest = currentSlot is SketchbookSpreadSlot.BackCover && flipDir == 0 && !isOpeningFromShelfActive

                        val isOpeningFrontFromCoverSlot = currentSlot is SketchbookSpreadSlot.FrontCover && flipDir == 1
                        val isClosingToFrontCover = flipDir == -1 && prevSlot is SketchbookSpreadSlot.FrontCover
                        val isClosingToBackCover = flipDir == 1 && nextSlot is SketchbookSpreadSlot.BackCover
                        val isOpeningBackFromCoverSlot = currentSlot is SketchbookSpreadSlot.BackCover && flipDir == -1

                        val isFrontCoverTransition = isOpeningFrontFromCoverSlot || isClosingToFrontCover || isOpeningFromShelfActive
                        val isBackCoverTransition = isClosingToBackCover || isOpeningBackFromCoverSlot

                        val closedProgress = when {
                            isOpeningFrontFromCoverSlot -> (1f - (-angle / 180f)).coerceIn(0f, 1f)
                            isOpeningFromShelfActive -> (1f - (-openAngle / 180f)).coerceIn(0f, 1f)
                            isClosingToFrontCover -> (angle / 180f).coerceIn(0f, 1f)
                            isClosingToBackCover -> (-angle / 180f).coerceIn(0f, 1f)
                            isOpeningBackFromCoverSlot -> (1f - (angle / 180f)).coerceIn(0f, 1f)
                            else -> 0f
                        }

                        val targetHalfW = spreadW / 2f
                        val halfW = (targetHalfW.value + (singleW.value - targetHalfW.value) * closedProgress).dp
                        val bookW = halfW * 2f
                        val bookH = (spreadH.value + (singleH.value - spreadH.value) * closedProgress).dp
                        val innerSpreadW = (bookW - 32.dp).coerceAtLeast(100.dp)
                        val bookShiftPx = with(LocalDensity.current) {
                            when {
                                isFrontCoverTransition -> -(halfW * 0.5f * closedProgress).toPx()
                                isBackCoverTransition -> (halfW * 0.5f * closedProgress).toPx()
                                else -> 0f
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (bookZoom > 1.03f && flipDir == 0 && !isOpeningFromShelfActive) Modifier.clipToBounds() else Modifier)
                                .graphicsLayer {
                                    scaleX = bookZoom
                                    scaleY = bookZoom
                                    translationX = bookPan.x + bookShiftPx
                                    translationY = bookPan.y
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isShowingFrontCoverAtRest -> {
                                    // Single Closed Front Cover
                                    val shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                                    SketchbookCoverSurface(
                                        coverColor = coverTint,
                                        imagePath = openedBook.coverImagePath,
                                        textCard = openedBook.coverTextCard,
                                        importedFonts = importedFonts,
                                        isFrontCover = true,
                                        title = openedBook.title,
                                        scaleFactor = 0.72f,
                                        fitMode = openedBook.coverFitModeEnum,
                                        onClick = { coverActionsTarget = openedBook to true },
                                        modifier = Modifier
                                            .size(width = singleW, height = singleH)
                                            .shadow(4.dp, shape)
                                    )
                                }

                                isShowingBackCoverAtRest -> {
                                    // Single Closed Back Cover
                                    val shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 4.dp, bottomEnd = 4.dp)
                                    SketchbookCoverSurface(
                                        coverColor = coverTint,
                                        imagePath = openedBook.backCoverImagePath,
                                        textCard = openedBook.backCoverTextCard,
                                        importedFonts = importedFonts,
                                        isFrontCover = false,
                                        title = openedBook.title,
                                        scaleFactor = 0.72f,
                                        fitMode = openedBook.backCoverFitModeEnum,
                                        onClick = { coverActionsTarget = openedBook to false },
                                        modifier = Modifier
                                            .size(width = singleW, height = singleH)
                                            .shadow(4.dp, shape)
                                    )
                                }

                                else -> {
                                    // Open 2-Page Spread OR Seamless Cover-to-Spread Transition
                                    val showLeftDesk = !isFrontCoverTransition
                                    val showRightDesk = !isBackCoverTransition
                                    Box(
                                        modifier = Modifier.requiredSize(width = bookW, height = bookH)
                                    ) {
                                        // 1) Desk Book Shell + Base Spread Layer
                                        if (showLeftDesk && showRightDesk) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .shadow(4.dp, RoundedCornerShape(16.dp))
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(coverTint)
                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(9.dp))
                                                ) {
                                                    // Left stacked paper ridges
                                                    Box(
                                                        modifier = Modifier
                                                            .width(8.dp)
                                                            .fillMaxHeight()
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    listOf(paperEdges.shadow, paperEdges.highlight, paperEdges.base)
                                                                )
                                                            )
                                                    )

                                                    // Base two-page paper spread container
                                                    BoxWithConstraints(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                            .background(paperColor)
                                                            .clipToBounds()
                                                    ) {
                                                        val densityObj = LocalDensity.current
                                                        val spreadPxW = with(densityObj) { maxWidth.roundToPx() }.coerceAtLeast(2)
                                                        val leftPxW = spreadPxW / 2
                                                        val rightPxW = spreadPxW - leftPxW
                                                        val leftDpW = with(densityObj) { leftPxW.toDp() }
                                                        val rightDpW = with(densityObj) { rightPxW.toDp() }

                                                        val baseLeftSlot = if (flipDir == -1) prevSlot else currentSlot
                                                        val baseRightSlot = if (flipDir == 1) nextSlot else currentSlot

                                                        // Base Layer (.zIndex 1f)
                                                        if (flipDir == 0 && currentSlot is SketchbookSpreadSlot.DoublePage) {
                                                            DoubleSpreadLeafContent(
                                                                page = currentSlot.page,
                                                                pageNumber = currentSlot.pageIndex + 1,
                                                                showPageNumbers = openedBook.showPageNumbers,
                                                                paperColor = paperColor,
                                                                importedFonts = importedFonts,
                                                                onClick = { inspectingPage = openedBook to currentSlot.page },
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .zIndex(1f)
                                                            )
                                                        } else {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .zIndex(1f)
                                                            ) {
                                                                SpreadHalfSlotRenderer(
                                                                    slot = baseLeftSlot,
                                                                    isLeftHalf = true,
                                                                    book = openedBook,
                                                                    paperColor = paperColor,
                                                                    coverColor = coverTint,
                                                                    innerSpreadW = innerSpreadW,
                                                                    importedFonts = importedFonts,
                                                                    onClickPage = { pg -> inspectingPage = openedBook to pg },
                                                                    onClickCover = { isFront -> coverActionsTarget = openedBook to isFront },
                                                                    totalSpreadWidthPx = spreadPxW,
                                                                    leftSplitWidthPx = leftPxW,
                                                                    modifier = Modifier
                                                                        .width(leftDpW)
                                                                        .fillMaxHeight()
                                                                        .align(Alignment.CenterStart)
                                                                )
                                                                SpreadHalfSlotRenderer(
                                                                    slot = baseRightSlot,
                                                                    isLeftHalf = false,
                                                                    book = openedBook,
                                                                    paperColor = paperColor,
                                                                    coverColor = coverTint,
                                                                    innerSpreadW = innerSpreadW,
                                                                    importedFonts = importedFonts,
                                                                    onClickPage = { pg -> inspectingPage = openedBook to pg },
                                                                    onClickCover = { isFront -> coverActionsTarget = openedBook to isFront },
                                                                    totalSpreadWidthPx = spreadPxW,
                                                                    leftSplitWidthPx = leftPxW,
                                                                    modifier = Modifier
                                                                        .width(rightDpW)
                                                                        .fillMaxHeight()
                                                                        .align(Alignment.CenterEnd)
                                                                )
                                                            }
                                                        }

                                                        // Rich Center Spine Gutter Shadow — matches turning-state darkness at rest (.zIndex 3f)
                                                        Box(
                                                            modifier = Modifier
                                                                .width(30.dp)
                                                                .fillMaxHeight()
                                                                .align(Alignment.Center)
                                                                .zIndex(3f)
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        listOf(
                                                                            Color.Transparent,
                                                                            Color.Black.copy(alpha = 0.09f),
                                                                            Color.Black.copy(alpha = 0.22f),
                                                                            Color.Black.copy(alpha = 0.36f),
                                                                            Color.Black.copy(alpha = 0.22f),
                                                                            Color.Black.copy(alpha = 0.09f),
                                                                            Color.Transparent
                                                                        )
                                                                    )
                                                                )
                                                        )
                                                    }

                                                    // Right stacked paper ridges
                                                    Box(
                                                        modifier = Modifier
                                                            .width(8.dp)
                                                            .fillMaxHeight()
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    listOf(paperEdges.base, paperEdges.highlight, paperEdges.shadow)
                                                                )
                                                            )
                                                    )
                                                }
                                            }
                                        } else {
                                            // Fade out and subtly tuck the stationary inner half-book behind the cover while opening/closing
                                            // so inner sheet edges and square spine corners never peek past the rounded cover.
                                            val deskAlpha = ((0.88f - closedProgress) / 0.22f).coerceIn(0f, 1f)
                                            val tuckFraction = ((closedProgress - 0.18f) / 0.64f).coerceIn(0f, 1f)
                                            val deskSpineInset = (6f * tuckFraction).dp
                                            val deskOuterInset = (2.5f * tuckFraction).dp
                                            val deskVerticalInset = (2.5f * tuckFraction).dp
                                            val deskSpineCorner = (4f * closedProgress).dp
                                            val deskShadowDp = (4f * (1f - closedProgress * 1.3f).coerceIn(0f, 1f)).dp
                                            val deskPaperSpineInset = (5f * tuckFraction).dp
                                            if (showRightDesk && deskAlpha > 0.01f) {
                                                // Only Right Half sits on the desk (FrontCover opening/closing)
                                                val rightDeskSlot = if (isOpeningFrontFromCoverSlot) nextSlot else currentSlot
                                                HalfBookShellPage(
                                                    slot = rightDeskSlot,
                                                    isLeftHalf = false,
                                                    book = openedBook,
                                                    paperColor = paperColor,
                                                    coverColor = coverTint,
                                                    innerSpreadW = innerSpreadW,
                                                    importedFonts = importedFonts,
                                                    onClickPage = {},
                                                    onClickCover = {},
                                                    spineCornerDp = deskSpineCorner,
                                                    shadowElevationDp = deskShadowDp,
                                                    spinePaperInsetDp = deskPaperSpineInset,
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.5f)
                                                        .fillMaxHeight()
                                                        .align(Alignment.CenterEnd)
                                                        .padding(
                                                            start = deskSpineInset,
                                                            end = deskOuterInset,
                                                            top = deskVerticalInset,
                                                            bottom = deskVerticalInset
                                                        )
                                                        .graphicsLayer { alpha = deskAlpha }
                                                )
                                            } else if (showLeftDesk && deskAlpha > 0.01f) {
                                                // Only Left Half sits on the desk (BackCover opening/closing)
                                                val leftDeskSlot = if (isOpeningBackFromCoverSlot) prevSlot else currentSlot
                                                HalfBookShellPage(
                                                    slot = leftDeskSlot,
                                                    isLeftHalf = true,
                                                    book = openedBook,
                                                    paperColor = paperColor,
                                                    coverColor = coverTint,
                                                    innerSpreadW = innerSpreadW,
                                                    importedFonts = importedFonts,
                                                    onClickPage = {},
                                                    onClickCover = {},
                                                    spineCornerDp = deskSpineCorner,
                                                    shadowElevationDp = deskShadowDp,
                                                    spinePaperInsetDp = deskPaperSpineInset,
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.5f)
                                                        .fillMaxHeight()
                                                        .align(Alignment.CenterStart)
                                                        .padding(
                                                            start = deskOuterInset,
                                                            end = deskSpineInset,
                                                            top = deskVerticalInset,
                                                            bottom = deskVerticalInset
                                                        )
                                                        .graphicsLayer { alpha = deskAlpha }
                                                )
                                            }
                                        }

                                        // 2) Unclipped 3D Turning Leaves Overlay
                                        if (!showLeftDesk || !showRightDesk) {
                                            // Cover-to-Spread / Spread-to-Cover 3D Turning Half-Book Leaf
                                            val leafAngle = if (isOpeningFromShelfActive) openAngle else angle
                                            val flipRightToLeft = isOpeningFrontFromCoverSlot || isOpeningFromShelfActive || isClosingToBackCover
                                            val pastHalf = if (flipRightToLeft) leafAngle <= -90f else leafAngle >= 90f
                                            val foldShadowAlpha = (abs(sin(Math.toRadians(leafAngle.toDouble()))).toFloat() * 0.26f).coerceIn(0f, 0.26f)

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.5f)
                                                    .fillMaxHeight()
                                                    .align(if (flipRightToLeft) Alignment.CenterEnd else Alignment.CenterStart)
                                                    .zIndex(7f)
                                                    .graphicsLayer {
                                                        rotationY = leafAngle
                                                        transformOrigin = TransformOrigin(if (flipRightToLeft) 0f else 1f, 0.5f)
                                                        cameraDistance = 14f * density
                                                    }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .graphicsLayer {
                                                            if (pastHalf) rotationY = 180f
                                                        }
                                                ) {
                                                    val isLeafFrontCoverFace = (isOpeningFrontFromCoverSlot && !pastHalf) ||
                                                        (isOpeningFromShelfActive && !pastHalf) ||
                                                        (isClosingToFrontCover && pastHalf)
                                                    val isLeafBackCoverFace = (isOpeningBackFromCoverSlot && !pastHalf) ||
                                                        (isClosingToBackCover && pastHalf)
                                                    val isLeafLeftHalf = isOpeningFrontFromCoverSlot || isOpeningFromShelfActive || isClosingToFrontCover
                                                    val leafClipShape = when {
                                                        isLeafFrontCoverFace -> RoundedCornerShape(
                                                            topStart = 4.dp,
                                                            bottomStart = 4.dp,
                                                            topEnd = 16.dp,
                                                            bottomEnd = 16.dp
                                                        )
                                                        isLeafBackCoverFace -> RoundedCornerShape(
                                                            topStart = 16.dp,
                                                            bottomStart = 16.dp,
                                                            topEnd = 4.dp,
                                                            bottomEnd = 4.dp
                                                        )
                                                        isLeafLeftHalf -> RoundedCornerShape(
                                                            topStart = 16.dp,
                                                            bottomStart = 16.dp,
                                                            topEnd = 0.dp,
                                                            bottomEnd = 0.dp
                                                        )
                                                        else -> RoundedCornerShape(
                                                            topStart = 0.dp,
                                                            bottomStart = 0.dp,
                                                            topEnd = 16.dp,
                                                            bottomEnd = 16.dp
                                                        )
                                                    }

                                                    when {
                                                        isLeafFrontCoverFace -> {
                                                            SketchbookCoverSurface(
                                                                coverColor = coverTint,
                                                                imagePath = openedBook.coverImagePath,
                                                                textCard = openedBook.coverTextCard,
                                                                importedFonts = importedFonts,
                                                                isFrontCover = true,
                                                                title = openedBook.title,
                                                                scaleFactor = 0.64f,
                                                                fitMode = openedBook.coverFitModeEnum,
                                                                spineCornerDp = 4.dp,
                                                                onClick = {},
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .shadow(3.dp, leafClipShape)
                                                            )
                                                        }

                                                        isLeafBackCoverFace -> {
                                                            SketchbookCoverSurface(
                                                                coverColor = coverTint,
                                                                imagePath = openedBook.backCoverImagePath,
                                                                textCard = openedBook.backCoverTextCard,
                                                                importedFonts = importedFonts,
                                                                isFrontCover = false,
                                                                title = openedBook.title,
                                                                scaleFactor = 0.64f,
                                                                fitMode = openedBook.backCoverFitModeEnum,
                                                                spineCornerDp = 4.dp,
                                                                onClick = {},
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .shadow(3.dp, leafClipShape)
                                                            )
                                                        }

                                                        else -> {
                                                            val pageSlot = when {
                                                                isOpeningFrontFromCoverSlot -> nextSlot
                                                                isOpeningBackFromCoverSlot -> prevSlot
                                                                else -> currentSlot
                                                            }
                                                            val leafSpineTuck = (3.5f * ((closedProgress - 0.15f) / 0.35f).coerceIn(0f, 1f)).dp
                                                            HalfBookShellPage(
                                                                slot = pageSlot,
                                                                isLeftHalf = isLeafLeftHalf,
                                                                book = openedBook,
                                                                paperColor = paperColor,
                                                                coverColor = coverTint,
                                                                innerSpreadW = innerSpreadW,
                                                                importedFonts = importedFonts,
                                                                onClickPage = {},
                                                                onClickCover = {},
                                                                shadowElevationDp = 3.dp,
                                                                spinePaperInsetDp = leafSpineTuck,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
                                                    }

                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(leafClipShape)
                                                            .background(Color.Black.copy(alpha = foldShadowAlpha))
                                                    )
                                                }
                                            }
                                        } else {
                                            // Normal Inner Spread 3D Turning Leaf (unclipped by book bounds)
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                                    .padding(horizontal = 8.dp)
                                                    .zIndex(5f)
                                            ) {
                                                val densityObj = LocalDensity.current
                                                val spreadPxW = with(densityObj) { maxWidth.roundToPx() }.coerceAtLeast(2)
                                                val leftPxW = spreadPxW / 2
                                                val rightPxW = spreadPxW - leftPxW
                                                val leftDpW = with(densityObj) { leftPxW.toDp() }
                                                val rightDpW = with(densityObj) { rightPxW.toDp() }

                                                if (flipDir == 1) {
                                                    val pastHalf = angle <= -90f
                                                    val foldShadowAlpha = (abs(sin(Math.toRadians(angle.toDouble()))).toFloat() * 0.26f).coerceIn(0f, 0.26f)
                                                    Box(
                                                        modifier = Modifier
                                                            .width(rightDpW)
                                                            .fillMaxHeight()
                                                            .align(Alignment.CenterEnd)
                                                            .zIndex(5f)
                                                            .graphicsLayer {
                                                                rotationY = angle
                                                                transformOrigin = TransformOrigin(0f, 0.5f)
                                                                cameraDistance = 14f * density
                                                            }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(paperColor)
                                                                .clipToBounds()
                                                                .graphicsLayer {
                                                                    if (pastHalf) rotationY = 180f
                                                                }
                                                        ) {
                                                            SpreadHalfSlotRenderer(
                                                                slot = if (pastHalf) nextSlot else currentSlot,
                                                                isLeftHalf = pastHalf,
                                                                book = openedBook,
                                                                paperColor = paperColor,
                                                                coverColor = coverTint,
                                                                innerSpreadW = innerSpreadW,
                                                                importedFonts = importedFonts,
                                                                onClickPage = {},
                                                                onClickCover = {},
                                                                totalSpreadWidthPx = spreadPxW,
                                                                leftSplitWidthPx = leftPxW,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .width(15.dp)
                                                                    .fillMaxHeight()
                                                                    .align(if (pastHalf) Alignment.CenterEnd else Alignment.CenterStart)
                                                                    .background(
                                                                        Brush.horizontalGradient(
                                                                            if (pastHalf) {
                                                                                listOf(
                                                                                    Color.Transparent,
                                                                                    Color.Black.copy(alpha = 0.09f),
                                                                                    Color.Black.copy(alpha = 0.22f),
                                                                                    Color.Black.copy(alpha = 0.36f)
                                                                                )
                                                                            } else {
                                                                                listOf(
                                                                                    Color.Black.copy(alpha = 0.36f),
                                                                                    Color.Black.copy(alpha = 0.22f),
                                                                                    Color.Black.copy(alpha = 0.09f),
                                                                                    Color.Transparent
                                                                                )
                                                                            }
                                                                        )
                                                                    )
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(Color.Black.copy(alpha = foldShadowAlpha))
                                                            )
                                                        }
                                                    }
                                                } else if (flipDir == -1) {
                                                    val pastHalf = angle >= 90f
                                                    val foldShadowAlpha = (abs(sin(Math.toRadians(angle.toDouble()))).toFloat() * 0.26f).coerceIn(0f, 0.26f)
                                                    Box(
                                                        modifier = Modifier
                                                            .width(leftDpW)
                                                            .fillMaxHeight()
                                                            .align(Alignment.CenterStart)
                                                            .zIndex(5f)
                                                            .graphicsLayer {
                                                                rotationY = angle
                                                                transformOrigin = TransformOrigin(1f, 0.5f)
                                                                cameraDistance = 14f * density
                                                            }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(paperColor)
                                                                .clipToBounds()
                                                                .graphicsLayer {
                                                                    if (pastHalf) rotationY = 180f
                                                                }
                                                        ) {
                                                            SpreadHalfSlotRenderer(
                                                                slot = if (pastHalf) prevSlot else currentSlot,
                                                                isLeftHalf = !pastHalf,
                                                                book = openedBook,
                                                                paperColor = paperColor,
                                                                coverColor = coverTint,
                                                                innerSpreadW = innerSpreadW,
                                                                importedFonts = importedFonts,
                                                                onClickPage = {},
                                                                onClickCover = {},
                                                                totalSpreadWidthPx = spreadPxW,
                                                                leftSplitWidthPx = leftPxW,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .width(15.dp)
                                                                    .fillMaxHeight()
                                                                    .align(if (!pastHalf) Alignment.CenterEnd else Alignment.CenterStart)
                                                                    .background(
                                                                        Brush.horizontalGradient(
                                                                            if (!pastHalf) {
                                                                                listOf(
                                                                                    Color.Transparent,
                                                                                    Color.Black.copy(alpha = 0.09f),
                                                                                    Color.Black.copy(alpha = 0.22f),
                                                                                    Color.Black.copy(alpha = 0.36f)
                                                                                )
                                                                            } else {
                                                                                listOf(
                                                                                    Color.Black.copy(alpha = 0.36f),
                                                                                    Color.Black.copy(alpha = 0.22f),
                                                                                    Color.Black.copy(alpha = 0.09f),
                                                                                    Color.Transparent
                                                                                )
                                                                            }
                                                                        )
                                                                    )
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(Color.Black.copy(alpha = foldShadowAlpha))
                                                            )
                                                        }
                                                    }
                                                }

                                                if (flipDir != 0) {
                                                    // Subtle Center Spine Crease proportional to fold angle (no sudden jump on touch) (.zIndex 9f)
                                                    val creaseAlpha = (abs(sin(Math.toRadians(angle.toDouble()))).toFloat() * 0.08f).coerceIn(0f, 0.08f)
                                                    if (creaseAlpha > 0.005f) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(6.dp)
                                                                .fillMaxHeight()
                                                                .align(Alignment.Center)
                                                                .zIndex(9f)
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        listOf(
                                                                            Color.Transparent,
                                                                            Color.Black.copy(alpha = creaseAlpha),
                                                                            Color.Transparent
                                                                        )
                                                                    )
                                                                )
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
            }

            if (isCompactLandscape && !isGridView) {
                // Landscape adapted Open Book Layout: fixed side column widths prevent controls & book from shifting when status text changes
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(52.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FilledTonalIconButton(
                                onClick = { onCloseBookView() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sketchbook_close_book_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.sketchbookCloseBookDesc)
                            }
                            FilledTonalIconButton(
                                onClick = { onSetGridView(true) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sketchbook_toggle_grid_button")
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = strings.sketchbookOpenGridDesc)
                            }
                            FilledTonalIconButton(
                                onClick = { settingsBook = openedBook },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = strings.sketchbookSettingsTitle)
                            }
                            if (bookZoom > 1.03f) {
                                FilledTonalIconButton(
                                    onClick = {
                                        bookZoom = 1f
                                        bookPan = Offset.Zero
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = strings.sketchbookZoomResetDesc)
                                }
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { scope.launch { animatePageTurn(-1) } },
                            enabled = safeSlotIdx > 0 && flipDir == 0,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("sketchbook_prev_spread_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.cardsPrevDesc)
                        }
                    }

                    val elevateOpenBookForFlip = !isGridView && (flipDir != 0 || openSwingAnim.value > -179.5f)
                    OpenBookContentArea(
                        areaModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .zIndex(if (elevateOpenBookForFlip) 12f else 0f)
                    )

                    Column(
                        modifier = Modifier
                            .width(104.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    pendingAddBookId = openedBook.id
                                    pagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sketchbook_add_pages_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.sketchbookAddPagesBtn)
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    textPickerRequest = TextCardSheetRequest(
                                        bookId = openedBook.id,
                                        target = SketchbookTextTarget.NEW_PAGE
                                    )
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.TextFields, contentDescription = strings.sketchbookAddTextPageBtn)
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    val insertIdx = if (currentSlot is SketchbookSpreadSlot.FrontCover) 0 else null
                                    onAddBlankPage(openedBook.id, insertIdx, false)
                                    onShowMessage(strings.sketchbookBlankPageLabel)
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sketchbook_add_blank_page_button")
                            ) {
                                Icon(Icons.Rounded.NoteAdd, contentDescription = strings.sketchbookBlankPageBtn)
                            }
                        }
                        Text(
                            text = slotStatusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalIconButton(
                            onClick = { scope.launch { animatePageTurn(1) } },
                            enabled = safeSlotIdx < slots.lastIndex && flipDir == 0,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("sketchbook_next_spread_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = strings.cardsNextDesc)
                        }
                    }
                }
            } else {
                // Portrait / Tablet / Grid Open Book Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onCloseBookView() },
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("sketchbook_close_book_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.sketchbookCloseBookDesc)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = openedBook.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pages.size} ${strings.sketchbookPagesWord} · ${openedBook.formatEnum.ratioLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isGridView && bookZoom > 1.03f) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            bookZoom = 1f
                                            bookPan = Offset.Zero
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = strings.sketchbookZoomResetDesc)
                                    }
                                }
                                FilledTonalIconButton(
                                    onClick = { settingsBook = openedBook },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = strings.sketchbookSettingsTitle)
                                }
                                FilledTonalIconButton(
                                    onClick = { onSetGridView(!isGridView) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("sketchbook_toggle_grid_button")
                                ) {
                                    Icon(
                                        imageVector = if (isGridView) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.GridView,
                                        contentDescription = strings.sketchbookOpenGridDesc
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        textPickerRequest = TextCardSheetRequest(
                                            bookId = openedBook.id,
                                            target = SketchbookTextTarget.NEW_PAGE
                                        )
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.TextFields, contentDescription = strings.sketchbookAddTextPageBtn)
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        val insertIdx = if (!isGridView && currentSlot is SketchbookSpreadSlot.FrontCover) 0 else null
                                        onAddBlankPage(openedBook.id, insertIdx, false)
                                        onShowMessage(strings.sketchbookBlankPageLabel)
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("sketchbook_add_blank_page_button")
                                ) {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = strings.sketchbookBlankPageBtn)
                                }
                                val sendablePaths = pages.mapNotNull { it.filePath.takeIf(String::isNotBlank) }
                                if (sendablePaths.isNotEmpty()) {
                                    FilledTonalIconButton(
                                        onClick = { sendPromptPaths = sendablePaths },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.sketchbookSendToBtn)
                                    }
                                }
                                Button(
                                    onClick = {
                                        pendingAddBookId = openedBook.id
                                        pagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("sketchbook_add_pages_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.sketchbookAddPagesBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onCloseBookView() },
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("sketchbook_close_book_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.sketchbookCloseBookDesc)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = openedBook.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pages.size} ${strings.sketchbookPagesWord} · ${openedBook.formatEnum.ratioLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isGridView && bookZoom > 1.03f) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            bookZoom = 1f
                                            bookPan = Offset.Zero
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = strings.sketchbookZoomResetDesc)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { settingsBook = openedBook },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = strings.sketchbookSettingsTitle)
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onSetGridView(!isGridView) },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("sketchbook_toggle_grid_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isGridView) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.GridView,
                                            contentDescription = strings.sketchbookOpenGridDesc
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = {
                                            textPickerRequest = TextCardSheetRequest(
                                                bookId = openedBook.id,
                                                target = SketchbookTextTarget.NEW_PAGE
                                            )
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = strings.sketchbookAddTextPageBtn)
                                    }
                                    FilledTonalIconButton(
                                        onClick = {
                                            val insertIdx = if (!isGridView && currentSlot is SketchbookSpreadSlot.FrontCover) 0 else null
                                            onAddBlankPage(openedBook.id, insertIdx, false)
                                            onShowMessage(strings.sketchbookBlankPageLabel)
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("sketchbook_add_blank_page_button")
                                    ) {
                                        Icon(Icons.Rounded.NoteAdd, contentDescription = strings.sketchbookBlankPageBtn)
                                    }
                                    val sendablePaths = pages.mapNotNull { it.filePath.takeIf(String::isNotBlank) }
                                    if (sendablePaths.isNotEmpty()) {
                                        FilledTonalIconButton(
                                            onClick = { sendPromptPaths = sendablePaths },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.sketchbookSendToBtn)
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        pendingAddBookId = openedBook.id
                                        pagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("sketchbook_add_pages_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.sketchbookAddPagesBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    val elevateOpenBookForFlip = !isGridView && (flipDir != 0 || openSwingAnim.value > -179.5f)
                    OpenBookContentArea(
                        areaModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .zIndex(if (elevateOpenBookForFlip) 12f else 0f)
                    )

                    if (!isGridView) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { scope.launch { animatePageTurn(-1) } },
                                enabled = safeSlotIdx > 0 && flipDir == 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("sketchbook_prev_spread_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.cardsPrevDesc)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = slotStatusText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.sketchbookFlipHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { scope.launch { animatePageTurn(1) } },
                                enabled = safeSlotIdx < slots.lastIndex && flipDir == 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("sketchbook_next_spread_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = strings.cardsNextDesc)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HalfBookShellPage(
    slot: SketchbookSpreadSlot?,
    isLeftHalf: Boolean,
    book: SketchbookWorkspace,
    paperColor: Color,
    coverColor: Color,
    innerSpreadW: Dp,
    importedFonts: List<ImportedFontItem>,
    onClickPage: (SketchbookPage) -> Unit,
    onClickCover: (Boolean) -> Unit,
    spineCornerDp: Dp = 0.dp,
    shadowElevationDp: Dp = 14.dp,
    spinePaperInsetDp: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val shellShape = if (isLeftHalf) {
        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = spineCornerDp, bottomEnd = spineCornerDp)
    } else {
        RoundedCornerShape(topStart = spineCornerDp, bottomStart = spineCornerDp, topEnd = 16.dp, bottomEnd = 16.dp)
    }
    val innerSpineCorner = if (spinePaperInsetDp > 0.2.dp) 3.dp else 0.dp
    val innerPaperShape = if (isLeftHalf) {
        RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp, topEnd = innerSpineCorner, bottomEnd = innerSpineCorner)
    } else {
        RoundedCornerShape(topStart = innerSpineCorner, bottomStart = innerSpineCorner, topEnd = 9.dp, bottomEnd = 9.dp)
    }
    val paperEdges = sketchbookPaperEdgeColors(paperColor)
    Box(
        modifier = modifier
            .then(
                if (shadowElevationDp > 0.25.dp) Modifier.shadow(shadowElevationDp, shellShape) else Modifier
            )
            .clip(shellShape)
            .background(coverColor)
            .padding(
                top = 7.dp,
                bottom = 7.dp,
                start = if (isLeftHalf) 8.dp else spinePaperInsetDp,
                end = if (isLeftHalf) spinePaperInsetDp else 8.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerPaperShape)
        ) {
            if (isLeftHalf) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(paperEdges.shadow, paperEdges.highlight, paperEdges.base)
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(paperColor)
                    .clipToBounds()
            ) {
                SpreadHalfSlotRenderer(
                    slot = slot,
                    isLeftHalf = isLeftHalf,
                    book = book,
                    paperColor = paperColor,
                    coverColor = coverColor,
                    innerSpreadW = innerSpreadW,
                    importedFonts = importedFonts,
                    onClickPage = onClickPage,
                    onClickCover = onClickCover,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .width(15.dp)
                        .fillMaxHeight()
                        .align(if (isLeftHalf) Alignment.CenterEnd else Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                if (isLeftHalf) {
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.09f),
                                        Color.Black.copy(alpha = 0.22f),
                                        Color.Black.copy(alpha = 0.36f)
                                    )
                                } else {
                                    listOf(
                                        Color.Black.copy(alpha = 0.36f),
                                        Color.Black.copy(alpha = 0.22f),
                                        Color.Black.copy(alpha = 0.09f),
                                        Color.Transparent
                                    )
                                }
                            )
                        )
                )
            }
            if (!isLeftHalf) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(paperEdges.base, paperEdges.highlight, paperEdges.shadow)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun SpreadHalfSlotRenderer(
    slot: SketchbookSpreadSlot?,
    isLeftHalf: Boolean,
    book: SketchbookWorkspace,
    paperColor: Color,
    coverColor: Color,
    innerSpreadW: Dp,
    importedFonts: List<ImportedFontItem>,
    onClickPage: (SketchbookPage) -> Unit,
    onClickCover: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    totalSpreadWidthPx: Int? = null,
    leftSplitWidthPx: Int? = null
) {
    when (slot) {
        is SketchbookSpreadSlot.FrontCover -> {
            if (!isLeftHalf) {
                SketchbookCoverSurface(
                    coverColor = coverColor,
                    imagePath = book.coverImagePath,
                    textCard = book.coverTextCard,
                    importedFonts = importedFonts,
                    isFrontCover = true,
                    title = book.title,
                    scaleFactor = 0.56f,
                    fitMode = book.coverFitModeEnum,
                    onClick = { onClickCover(true) },
                    modifier = modifier
                )
            } else {
                Box(modifier = modifier.background(paperColor))
            }
        }

        is SketchbookSpreadSlot.BackCover -> {
            if (isLeftHalf) {
                SketchbookCoverSurface(
                    coverColor = coverColor,
                    imagePath = book.backCoverImagePath,
                    textCard = book.backCoverTextCard,
                    importedFonts = importedFonts,
                    isFrontCover = false,
                    title = book.title,
                    scaleFactor = 0.56f,
                    fitMode = book.backCoverFitModeEnum,
                    onClick = { onClickCover(false) },
                    modifier = modifier
                )
            } else {
                Box(modifier = modifier.background(paperColor))
            }
        }

        is SketchbookSpreadSlot.DoublePage -> {
            Layout(
                content = {
                    DoubleSpreadLeafContent(
                        page = slot.page,
                        pageNumber = slot.pageIndex + 1,
                        showPageNumbers = book.showPageNumbers,
                        paperColor = paperColor,
                        importedFonts = importedFonts,
                        onClick = { onClickPage(slot.page) },
                        modifier = Modifier.fillMaxSize()
                    )
                },
                modifier = modifier
                    .background(paperColor)
                    .clipToBounds()
            ) { measurables, constraints ->
                val halfW = constraints.maxWidth.coerceAtLeast(1)
                val halfH = constraints.maxHeight.coerceAtLeast(1)
                val fullSpreadW = (totalSpreadWidthPx ?: (halfW * 2)).coerceAtLeast(halfW)
                val rightOffset = leftSplitWidthPx ?: (fullSpreadW - halfW)
                val placeable = measurables.first().measure(
                    Constraints.fixed(width = fullSpreadW, height = halfH)
                )
                layout(halfW, halfH) {
                    val x = if (isLeftHalf) 0 else -rightOffset
                    placeable.place(x = x, y = 0)
                }
            }
        }

        is SketchbookSpreadSlot.PairedPages -> {
            val page = if (isLeftHalf) slot.leftPage else slot.rightPage
            val num = if (isLeftHalf) slot.leftIndex?.plus(1) else slot.rightIndex?.plus(1)
            SpreadPaperLeaf(
                page = page,
                pageNumber = num,
                showPageNumbers = book.showPageNumbers,
                paperColor = paperColor,
                isLeftSide = isLeftHalf,
                importedFonts = importedFonts,
                onClick = { if (page != null) onClickPage(page) },
                modifier = modifier
            )
        }

        null -> Box(modifier = modifier.background(paperColor))
    }
}

@Composable
private fun SketchbookGridPanel(
    book: SketchbookWorkspace,
    slots: List<SketchbookSpreadSlot>,
    importedFonts: List<ImportedFontItem>,
    onOpenSlot: (Int) -> Unit,
    onEditFrontCover: () -> Unit,
    onEditBackCover: () -> Unit,
    onSwapCovers: () -> Unit,
    onToggleCoverFit: (Boolean) -> Unit,
    onToggleFit: (SketchbookPage) -> Unit,
    onToggleDoubleSpread: (SketchbookPage) -> Unit,
    onReorderPagesById: (List<String>) -> Unit,
    onDeletePage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val coverTint = book.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
    val paperColor = book.paperColorHex.toComposeColorOrNull() ?: Color(0xFFF6F2E9)
    val paperInk = contrastingPaperInkColor(paperColor)
    val cellAspect = book.formatEnum.aspectRatio.coerceIn(0.62f, 1.55f)

    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current
    // Key ONLY by book.id so pointerInput(book.id) never captures a stale MutableState across page updates!
    var draggingOrder by remember(book.id) { mutableStateOf<List<SketchbookPage>?>(null) }
    var committedPageIds by remember(book.id) { mutableStateOf<List<String>?>(null) }
    val displayedPages = draggingOrder ?: book.pages
    var draggingPageId by remember(book.id) { mutableStateOf<String?>(null) }
    var dragOffset by remember(book.id) { mutableStateOf(Offset.Zero) }
    var lastPointerY by remember(book.id) { mutableFloatStateOf(0f) }
    var lastSwapUptimeMs by remember(book.id) { mutableLongStateOf(0L) }
    var pendingSourceOffset by remember(book.id) { mutableStateOf<IntOffset?>(null) }

    val latestDraggingOrder by rememberUpdatedState(draggingOrder)
    val latestBookPages by rememberUpdatedState(book.pages)
    val latestOnReorderPagesById by rememberUpdatedState(onReorderPagesById)

    LaunchedEffect(book.id, book.pages, draggingPageId) {
        if (draggingPageId == null) {
            val expected = committedPageIds
            val currentIds = book.pages.map { it.id }
            if (expected != null) {
                if (currentIds == expected) {
                    draggingOrder = null
                    committedPageIds = null
                } else {
                    delay(1500L)
                    draggingOrder = null
                    committedPageIds = null
                }
            } else if (draggingOrder != null) {
                draggingOrder = null
            }
        }
    }

    LaunchedEffect(draggingPageId) {
        while (draggingPageId != null) {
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

    Column(modifier = modifier) {
        if (displayedPages.size > 1) {
            Text(
                text = strings.dragReorderHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 136.dp),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(book.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { startOffset ->
                            val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                startOffset.x.toInt() in info.offset.x..(info.offset.x + info.size.width) &&
                                    startOffset.y.toInt() in info.offset.y..(info.offset.y + info.size.height)
                            }
                            val id = hit?.key as? String
                            val currentBase = latestDraggingOrder ?: latestBookPages
                            if (id != null &&
                                id != "grid_front_cover" &&
                                id != "grid_back_cover" &&
                                currentBase.size > 1 &&
                                currentBase.any { it.id == id }
                            ) {
                                draggingOrder = currentBase
                                committedPageIds = null
                                draggingPageId = id
                                dragOffset = Offset.Zero
                                lastPointerY = startOffset.y
                                lastSwapUptimeMs = 0L
                                pendingSourceOffset = null
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val activeId = draggingPageId ?: return@detectDragGesturesAfterLongPress
                            change.consume()
                            lastPointerY = change.position.y
                            dragOffset += dragAmount
                            val currentOrder = latestDraggingOrder ?: latestBookPages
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
                                val candKey = candidate.key as? String
                                val insetX = candidate.size.width * 0.14f
                                val insetY = candidate.size.height * 0.14f
                                candKey != null &&
                                    candKey != activeId &&
                                    candKey != "grid_front_cover" &&
                                    candKey != "grid_back_cover" &&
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
                            if (draggingPageId != null) {
                                val finalOrder = latestDraggingOrder ?: latestBookPages
                                val newIds = finalOrder.map { it.id }
                                val changed = newIds != latestBookPages.map { it.id }
                                if (changed) {
                                    committedPageIds = newIds
                                    latestOnReorderPagesById(newIds)
                                } else {
                                    draggingOrder = null
                                    committedPageIds = null
                                }
                            }
                            draggingPageId = null
                            dragOffset = Offset.Zero
                            pendingSourceOffset = null
                        },
                        onDragCancel = {
                            draggingPageId = null
                            dragOffset = Offset.Zero
                            draggingOrder = null
                            committedPageIds = null
                            pendingSourceOffset = null
                        }
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            // Front Cover Card in Grid
            item(key = "grid_front_cover") {
                val hasFrontContent = !book.coverImagePath.isNullOrBlank() || book.coverTextCard != null
                val isFrontFill = book.coverFitModeEnum == SketchbookPageFit.FILL
                Surface(
                    onClick = { onOpenSlot(0) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(cellAspect)
                    ) {
                        SketchbookCoverSurface(
                            coverColor = coverTint,
                            imagePath = book.coverImagePath,
                            textCard = book.coverTextCard,
                            importedFonts = importedFonts,
                            isFrontCover = true,
                            title = book.title,
                            scaleFactor = 0.36f,
                            fitMode = book.coverFitModeEnum,
                            onClick = { onOpenSlot(0) },
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.68f)
                            ) {
                                Text(
                                    text = strings.sketchbookFrontCoverLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (hasFrontContent) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFrontFill) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.64f),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clickable { onToggleCoverFit(true) }
                                        .testTag("grid_front_cover_fit_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isFrontFill) Icons.Rounded.Fullscreen else Icons.Rounded.AspectRatio,
                                            contentDescription = if (isFrontFill) strings.sketchbookFitFill else strings.sketchbookFitContain,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable(onClick = onSwapCovers)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Flip, contentDescription = strings.sketchbookSwapCoversBtn, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable(onClick = onEditFrontCover)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Inner Pages
            itemsIndexed(displayedPages, key = { _, pg -> pg.id }) { idx, page ->
                val isFill = page.fitModeEnum == SketchbookPageFit.FILL
                val isDragging = draggingPageId == page.id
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
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.04f
                                scaleY = 1.04f
                            }
                        }
                ) {
                    Surface(
                        onClick = { if (draggingPageId == null) onOpenSlot(slotIndexForPage(slots, page.id)) },
                        shape = RoundedCornerShape(14.dp),
                        color = paperColor,
                        border = BorderStroke(
                            width = if (isDragging) 2.dp else 1.dp,
                            color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (isDragging) 10.dp else 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(cellAspect)
                                .clipToBounds()
                        ) {
                            if (page.isBlank) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NoteAdd,
                                        contentDescription = null,
                                        tint = paperInk.copy(alpha = 0.42f),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = strings.sketchbookBlankPageLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paperInk.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (page.textCard != null) {
                                AspectPreservingTextCard(
                                    card = page.textCard,
                                    importedFonts = importedFonts,
                                    scaleFactor = 0.36f,
                                    fillContainerBackground = isFill,
                                    fallbackBgColor = paperColor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(if (isFill) 0.dp else 6.dp)
                                )
                            } else {
                                AsyncImage(
                                    model = sketchbookPageImageRequest(page.filePath, 540),
                                    contentDescription = null,
                                    contentScale = if (isFill) ContentScale.Crop else ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(if (isFill) 0.dp else 4.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.64f)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (!page.isBlank) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isFill) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.64f),
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clickable { onToggleFit(page) }
                                            .testTag("grid_page_fit_button_${page.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isFill) Icons.Rounded.Fullscreen else Icons.Rounded.AspectRatio,
                                                contentDescription = if (isFill) strings.sketchbookFitFill else strings.sketchbookFitContain,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (page.isDoubleSpread) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.64f),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clickable { onToggleDoubleSpread(page) }
                                        .testTag("grid_page_spread_button_${page.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoStories,
                                            contentDescription = strings.sketchbookDoubleSpreadLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clickable { onDeletePage(page.id) }
                                    .testTag("grid_page_delete_button_${page.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, tint = Color(0xFFFF8686), modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Back Cover Card in Grid
            item(key = "grid_back_cover") {
                val hasBackContent = !book.backCoverImagePath.isNullOrBlank() || book.backCoverTextCard != null
                val isBackFill = book.backCoverFitModeEnum == SketchbookPageFit.FILL
                Surface(
                    onClick = { onOpenSlot(slots.lastIndex.coerceAtLeast(0)) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(cellAspect)
                    ) {
                        SketchbookCoverSurface(
                            coverColor = coverTint,
                            imagePath = book.backCoverImagePath,
                            textCard = book.backCoverTextCard,
                            importedFonts = importedFonts,
                            isFrontCover = false,
                            title = book.title,
                            scaleFactor = 0.36f,
                            fitMode = book.backCoverFitModeEnum,
                            onClick = { onOpenSlot(slots.lastIndex.coerceAtLeast(0)) },
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.68f)
                            ) {
                                Text(
                                    text = strings.sketchbookBackCoverLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (hasBackContent) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isBackFill) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.64f),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clickable { onToggleCoverFit(false) }
                                        .testTag("grid_back_cover_fit_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isBackFill) Icons.Rounded.Fullscreen else Icons.Rounded.AspectRatio,
                                            contentDescription = if (isBackFill) strings.sketchbookFitFill else strings.sketchbookFitContain,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .clickable(onClick = onEditBackCover)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
