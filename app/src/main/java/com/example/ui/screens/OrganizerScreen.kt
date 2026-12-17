package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.data.PinterestImportProgress
import com.example.data.localizedName
import com.example.data.localizedOrganizerTagName
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.ArtistWheel
import com.example.model.BoardWorkspace
import com.example.model.CharacterLibraryWorkspace
import com.example.model.CharacterRefLibrary
import com.example.model.ColorPaletteLibrary
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerSortMode
import com.example.model.OrganizerTag
import com.example.model.OrganizerViewMode
import com.example.model.ReferenceStackWorkspace
import com.example.model.SketchbookWorkspace
import com.example.model.StudioUnifiedPalette
import com.example.model.TextLibraryWorkspace
import com.example.model.sortOrganizedItems
import com.example.model.toComposeColorOrNull
import com.example.ui.components.AppLibraryCategory
import com.example.ui.components.CharacterMiniRefLibraryPanel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.OrganizerAppLibrariesBrowser
import com.example.ui.components.OrganizerExplorerDestination
import com.example.ui.components.OrganizerExplorerSidebar
import com.example.ui.components.OrganizerFolderTargetDialog
import com.example.ui.components.OrganizerRenameDialog
import com.example.ui.components.OrganizerTagGroupDialog
import com.example.ui.components.OrganizerTagReparentDialog
import com.example.ui.components.PinterestImportDialog
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.components.StudioOverlayPortal
import com.example.ui.components.localizedTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private const val TAG_GROUP_UNGROUPED = "__UNGROUPED__"
private val organizerAspectRatioCache = java.util.concurrent.ConcurrentHashMap<String, Float>(256)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun OrganizerScreen(
    folders: List<OrganizerFolder>,
    tags: List<OrganizerTag>,
    items: List<OrganizedImageItem>,
    sketchbooks: List<SketchbookWorkspace>,
    characterLibraries: List<CharacterRefLibrary> = emptyList(),
    persistedViewMode: OrganizerViewMode? = null,
    onViewModeChange: ((OrganizerViewMode) -> Unit)? = null,
    realAspectRatio: Boolean = false,
    onToggleRealAspectRatio: (Boolean) -> Unit = {},
    gridCellDp: Float = 124f,
    onGridCellDpChange: (Float) -> Unit = {},
    onLinkSafFolder: (Uri) -> Unit,
    onCreateInternalFolder: (String, String?) -> Unit,
    onRenameFolder: (String, String) -> Unit = { _, _ -> },
    onDuplicateFolder: (String) -> Unit = {},
    onMoveFolder: (String, String?) -> Unit = { _, _ -> },
    onTrashFolder: (String) -> Unit = {},
    onRestoreFolder: (String) -> Unit = {},
    onDeleteFolder: (String) -> Unit,
    onImportPhotosToInternalFolder: (String?, List<Uri>) -> Unit,
    onRefreshSafFolders: () -> Unit,
    onRenameImage: (String, String) -> Unit = { _, _ -> },
    onMoveImages: (Set<String>, String) -> Unit = { _, _ -> },
    onCopyImages: (Set<String>, String) -> Unit = { _, _ -> },
    onTrashImages: (Set<String>) -> Unit = {},
    onRestoreImages: (Set<String>) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onDeleteImages: (Set<String>) -> Unit = {},
    onCreateTag: (String, String?, String?) -> Unit,
    onCreateTagWithGroup: ((String, String?, String?, String?) -> Unit)? = null,
    onRenameTag: (String, String) -> Unit = { _, _ -> },
    onSetTagParent: (String, String?) -> Unit = { _, _ -> },
    onSetTagGroup: (String, String?) -> Unit = { _, _ -> },
    onRenameTagGroup: (String, String?) -> Unit = { _, _ -> },
    onDeleteTag: (String) -> Unit,
    onToggleTagOnImages: (Set<String>, String) -> Unit,
    onSendToCards: (List<String>) -> Unit,
    onSendToBoard: (List<String>) -> Unit,
    onSendToSketchbook: (String, List<String>) -> Unit,
    onSetFolderCover: (String, String?) -> Unit = { _, _ -> },
    onCreateCharRefTag: (String, String, String?) -> Unit = { _, _, _ -> },
    onDeleteCharRefTag: (String, String) -> Unit = { _, _ -> },
    onAddCharRefPhotos: (String, List<Uri>, String, List<String>) -> Unit = { _, _, _, _ -> },
    onAddCharRefFromOrganizer: (String, List<OrganizedImageItem>, String, List<String>) -> Unit = { _, _, _, _ -> },
    onToggleCharRefTag: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteCharRefItem: (String, String) -> Unit = { _, _ -> },
    onUpdateCharRefMeta: (String, String?, String) -> Unit = { _, _, _ -> },
    isPinterestImporting: Boolean = false,
    pinterestImportProgress: PinterestImportProgress? = null,
    onImportPinterestBoard: (String, String?, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    referenceStacks: List<ReferenceStackWorkspace> = emptyList(),
    boards: List<BoardWorkspace> = emptyList(),
    characterWorkspaces: List<CharacterLibraryWorkspace> = emptyList(),
    textLibraries: List<TextLibraryWorkspace> = emptyList(),
    colorLibraries: List<ColorPaletteLibrary> = emptyList(),
    rouletteWheels: List<ArtistWheel> = emptyList(),
    onOpenAppLibrary: (AppLibraryCategory, String?) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current

    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTagNamesCsv by rememberSaveable { mutableStateOf("") }
    val selectedTagNames = remember(selectedTagNamesCsv) {
        selectedTagNamesCsv.split('|').filter { it.isNotBlank() }.toSet()
    }
    fun updateSelectedTags(next: Set<String>) {
        selectedTagNamesCsv = next.filter { it.isNotBlank() }.distinct().joinToString("|")
    }
    fun toggleSelectedTag(tagName: String) {
        val exists = selectedTagNames.any { it.equals(tagName, ignoreCase = true) }
        val next = if (exists) {
            selectedTagNames.filterNot { it.equals(tagName, ignoreCase = true) }.toSet()
        } else {
            selectedTagNames + tagName
        }
        updateSelectedTags(next)
    }

    var selectedTagGroupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showAllLibrariesStandard by rememberSaveable { mutableStateOf(false) }
    var selectedStandardLibCategoryName by rememberSaveable { mutableStateOf<String?>(null) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortModeName by rememberSaveable { mutableStateOf(OrganizerSortMode.DATE_DESC.name) }
    var viewModeName by rememberSaveable {
        mutableStateOf((persistedViewMode ?: OrganizerViewMode.GRID_COMPACT).name)
    }
    LaunchedEffect(persistedViewMode) {
        if (persistedViewMode != null && persistedViewMode.name != viewModeName) {
            viewModeName = persistedViewMode.name
        }
    }
    var localRealAspectRatio by rememberSaveable { mutableStateOf(realAspectRatio) }
    LaunchedEffect(realAspectRatio) {
        localRealAspectRatio = realAspectRatio
    }
    var localGridCellDp by rememberSaveable { mutableFloatStateOf(gridCellDp.coerceIn(72f, 260f)) }
    LaunchedEffect(gridCellDp) {
        localGridCellDp = gridCellDp.coerceIn(72f, 260f)
    }

    var explorerDest by remember { mutableStateOf<OrganizerExplorerDestination>(OrganizerExplorerDestination.All) }
    var showPortraitSidebarDrawer by remember { mutableStateOf(false) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderParentId by remember { mutableStateOf<String?>(null) }
    var newFolderDraft by remember { mutableStateOf("") }

    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagParentName by remember { mutableStateOf<String?>(null) }
    var newTagNameDraft by remember { mutableStateOf("") }
    var newTagGroupDraft by remember { mutableStateOf("") }
    var newTagColorHex by remember { mutableStateOf(StudioUnifiedPalette.colors30.first()) }

    var showBatchTagDialog by remember { mutableStateOf(false) }
    var sketchbookPickerUris by remember { mutableStateOf<List<String>?>(null) }
    var inspectingItem by remember { mutableStateOf<OrganizedImageItem?>(null) }
    var inspectorBannerMessage by remember { mutableStateOf<String?>(null) }

    var deletingTagTarget by remember { mutableStateOf<OrganizerTag?>(null) }
    var renamingTagTarget by remember { mutableStateOf<OrganizerTag?>(null) }
    var reparentingTagTarget by remember { mutableStateOf<OrganizerTag?>(null) }
    var groupingTagTarget by remember { mutableStateOf<OrganizerTag?>(null) }
    var renamingTagGroupTarget by remember { mutableStateOf<String?>(null) }
    var renamingFolderTarget by remember { mutableStateOf<OrganizerFolder?>(null) }
    var movingFolderTarget by remember { mutableStateOf<OrganizerFolder?>(null) }
    var renamingImageTarget by remember { mutableStateOf<OrganizedImageItem?>(null) }
    var moveImagesIds by remember { mutableStateOf<Set<String>?>(null) }
    var copyImagesIds by remember { mutableStateOf<Set<String>?>(null) }

    var coverPickerFolderId by remember { mutableStateOf<String?>(null) }
    var showPinterestDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteImageIds by remember { mutableStateOf<Set<String>?>(null) }
    var pendingPermanentDeleteFolderId by remember { mutableStateOf<String?>(null) }
    var pendingTrashFolderId by remember { mutableStateOf<String?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(inspectorBannerMessage) {
        if (inspectorBannerMessage != null) {
            delay(2200L)
            inspectorBannerMessage = null
        }
    }

    val sortMode = remember(sortModeName) {
        runCatching { OrganizerSortMode.valueOf(sortModeName) }.getOrDefault(OrganizerSortMode.DATE_DESC)
    }
    val viewMode = persistedViewMode ?: remember(viewModeName) {
        runCatching { OrganizerViewMode.valueOf(viewModeName) }.getOrDefault(OrganizerViewMode.GRID_COMPACT)
    }
    val isExplorerMode = viewMode == OrganizerViewMode.EXPLORER

    val activeFolders = remember(folders) { folders.filterNot { it.isTrashed }.distinctBy { it.id } }
    val activeItems = remember(items) { items.filterNot { it.isTrashed }.distinctBy { it.id } }
    val trashedItems = remember(items) { items.filter { it.isTrashed }.distinctBy { it.id } }
    val trashedFolders = remember(folders) { folders.filter { it.isTrashed }.distinctBy { it.id } }
    val activeInternalFolderTargetId = remember(isExplorerMode, explorerDest, selectedFolderId, activeFolders) {
        val candidate = if (isExplorerMode) (explorerDest as? OrganizerExplorerDestination.Folder)?.folderId else selectedFolderId
        candidate?.takeIf { fid -> activeFolders.any { it.id == fid && it.isInternal } }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onLinkSafFolder(treeUri)
        }
    }

    val photoImportMaxItems = remember { safeMultiPhotoPickLimit() }
    val photoImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = photoImportMaxItems)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportPhotosToInternalFolder(activeInternalFolderTargetId, uris)
        }
    }

    BackHandler(enabled = inspectingItem != null || selectionMode || showPortraitSidebarDrawer) {
        when {
            inspectingItem != null -> inspectingItem = null
            showPortraitSidebarDrawer -> showPortraitSidebarDrawer = false
            selectionMode -> {
                selectionMode = false
                selectedItemIds = emptySet()
            }
        }
    }

    var didAutoRefreshSaf by rememberSaveable { mutableStateOf(false) }
    val hasSafFolders = remember(activeFolders) { activeFolders.any { !it.isInternal } }
    LaunchedEffect(hasSafFolders) {
        if (hasSafFolders && !didAutoRefreshSaf) {
            didAutoRefreshSaf = true
            onRefreshSafFolders()
        }
    }

    val isTrashDestination = isExplorerMode && explorerDest is OrganizerExplorerDestination.Trash

    val existingTagGroups = remember(tags) {
        tags.mapNotNull { it.groupName?.trim()?.takeIf { g -> g.isNotEmpty() } }
            .distinct()
            .sorted()
    }

    val appLibraryCounts = remember(
        referenceStacks,
        boards,
        sketchbooks,
        characterWorkspaces,
        characterLibraries,
        textLibraries,
        colorLibraries,
        rouletteWheels
    ) {
        mapOf(
            AppLibraryCategory.REFERENCES to referenceStacks.size,
            AppLibraryCategory.BOARDS to boards.size,
            AppLibraryCategory.SKETCHBOOKS to sketchbooks.size,
            AppLibraryCategory.CHARACTERS to maxOf(characterWorkspaces.size, characterLibraries.size),
            AppLibraryCategory.TEXTS to textLibraries.size,
            AppLibraryCategory.PALETTES to colorLibraries.size,
            AppLibraryCategory.ROULETTES to rouletteWheels.size
        )
    }

    val activeItemsByFolder = remember(activeItems) { activeItems.groupBy { it.folderId } }

    val itemAspectRatios = remember {
        mutableStateMapOf<String, Float>().apply {
            putAll(organizerAspectRatioCache)
        }
    }
    LaunchedEffect(activeItems, trashedItems, localRealAspectRatio) {
        if (!localRealAspectRatio) return@LaunchedEffect
        val pending = (activeItems + trashedItems).filter { item ->
            val cached = organizerAspectRatioCache[item.id]
            if (cached != null) {
                if (item.id !in itemAspectRatios) itemAspectRatios[item.id] = cached
                false
            } else {
                item.id !in itemAspectRatios
            }
        }
        if (pending.isEmpty()) return@LaunchedEffect
        pending.chunked(12).forEach { batch ->
            val decoded = withContext(Dispatchers.IO) {
                batch.map { item ->
                    val ratio = runCatching {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        val uri = Uri.parse(item.uriString)
                        when (uri.scheme?.lowercase()) {
                            "file" -> {
                                val path = uri.path
                                if (!path.isNullOrBlank() && com.example.data.FileMetaCache.exists(path)) {
                                    BitmapFactory.decodeFile(path, opts)
                                }
                            }
                            "content" -> {
                                context.contentResolver.openInputStream(uri)?.use { stream ->
                                    BitmapFactory.decodeStream(stream, null, opts)
                                }
                            }
                            null, "" -> {
                                if (com.example.data.FileMetaCache.exists(item.uriString)) {
                                    BitmapFactory.decodeFile(item.uriString, opts)
                                }
                            }
                        }
                        if (opts.outWidth > 0 && opts.outHeight > 0) {
                            (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.38f, 2.8f)
                        } else null
                    }.getOrNull() ?: 1f
                    item.id to ratio
                }
            }
            decoded.forEach { (id, ratio) ->
                if (organizerAspectRatioCache.size > 4000) organizerAspectRatioCache.clear()
                organizerAspectRatioCache[id] = ratio
                itemAspectRatios[id] = ratio
            }
            kotlinx.coroutines.yield()
        }
    }

    val filteredItems = remember(
        items,
        activeItems,
        trashedItems,
        isExplorerMode,
        explorerDest,
        selectedFolderId,
        selectedTagNames,
        searchQuery,
        sortMode,
        strings
    ) {
        val q = searchQuery.trim().lowercase()
        val sourcePool = if (isExplorerMode) {
            when (val dest = explorerDest) {
                is OrganizerExplorerDestination.All -> {
                    if (selectedTagNames.isEmpty()) activeItems
                    else activeItems.filter { item ->
                        selectedTagNames.any { sel -> item.tags.any { it.equals(sel, ignoreCase = true) } }
                    }
                }
                is OrganizerExplorerDestination.Trash -> trashedItems
                is OrganizerExplorerDestination.Folder -> activeItems.filter { item ->
                    item.folderId == dest.folderId &&
                        (selectedTagNames.isEmpty() || selectedTagNames.any { sel -> item.tags.any { it.equals(sel, ignoreCase = true) } })
                }
                is OrganizerExplorerDestination.Tag -> {
                    val reqTags = if (selectedTagNames.isNotEmpty()) selectedTagNames else setOf(dest.tagName)
                    activeItems.filter { item ->
                        reqTags.any { sel -> item.tags.any { it.equals(sel, ignoreCase = true) } }
                    }
                }
                is OrganizerExplorerDestination.CharacterLib,
                is OrganizerExplorerDestination.AppLibraries -> emptyList()
            }
        } else {
            activeItems.filter { item ->
                val folderOk = selectedFolderId == null || item.folderId == selectedFolderId
                val tagOk = selectedTagNames.isEmpty() ||
                    selectedTagNames.any { sel -> item.tags.any { it.equals(sel, ignoreCase = true) } }
                folderOk && tagOk
            }
        }

        val matched = sourcePool.filter { item ->
            q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.tags.any { raw ->
                    raw.lowercase().contains(q) ||
                        localizedOrganizerTagName(raw, strings).lowercase().contains(q)
                }
        }
        sortOrganizedItems(matched, sortMode)
    }

    val tagColorLookup = remember(tags) {
        tags.associate { it.name to (it.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)) }
    }
    val folderLookup = remember(folders) { folders.associateBy { it.id } }

    // --- Dialogs ---

    pendingTrashFolderId?.let { folderId ->
        ConfirmDeleteDialog(
            title = strings.organizerDeleteFolderDesc,
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                if (selectedFolderId == folderId) selectedFolderId = null
                if ((explorerDest as? OrganizerExplorerDestination.Folder)?.folderId == folderId) {
                    explorerDest = OrganizerExplorerDestination.All
                }
                onTrashFolder(folderId)
                pendingTrashFolderId = null
            },
            onDismiss = { pendingTrashFolderId = null }
        )
    }

    pendingPermanentDeleteFolderId?.let { folderId ->
        ConfirmDeleteDialog(
            title = strings.organizerDeleteForeverBtn,
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                if (selectedFolderId == folderId) selectedFolderId = null
                onDeleteFolder(folderId)
                pendingPermanentDeleteFolderId = null
            },
            onDismiss = { pendingPermanentDeleteFolderId = null }
        )
    }

    if (showEmptyTrashConfirm) {
        ConfirmDeleteDialog(
            title = strings.organizerEmptyTrashBtn,
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                onEmptyTrash()
                selectionMode = false
                selectedItemIds = emptySet()
                showEmptyTrashConfirm = false
            },
            onDismiss = { showEmptyTrashConfirm = false }
        )
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = {
                showNewFolderDialog = false
                newFolderParentId = null
            },
            title = {
                Text(if (newFolderParentId != null) strings.organizerNewSubfolderBtn else strings.organizerNewFolderBtn)
            },
            text = {
                OutlinedTextField(
                    value = newFolderDraft,
                    onValueChange = { if (it.length <= 36) newFolderDraft = it },
                    label = { Text(strings.nameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateInternalFolder(
                            newFolderDraft.ifBlank { "${strings.organizerFoldersWord} ${activeFolders.size + 1}" },
                            newFolderParentId
                        )
                        newFolderDraft = ""
                        newFolderParentId = null
                        showNewFolderDialog = false
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNewFolderDialog = false
                        newFolderParentId = null
                    }
                ) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showNewTagDialog) {
        AlertDialog(
            onDismissRequest = {
                showNewTagDialog = false
                newTagParentName = null
                newTagGroupDraft = ""
            },
            title = { Text(strings.organizerNewTagBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!newTagParentName.isNullOrBlank()) {
                        Text(
                            text = "${strings.organizerParentTagLabel}: #$newTagParentName",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedTextField(
                        value = newTagNameDraft,
                        onValueChange = { if (it.length <= 24) newTagNameDraft = it },
                        placeholder = { Text(strings.organizerTagPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newTagGroupDraft,
                        onValueChange = { if (it.length <= 40) newTagGroupDraft = it },
                        label = { Text(strings.organizerTagGroupLabel) },
                        placeholder = { Text(strings.organizerNewGroupHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (existingTagGroups.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingTagGroups.forEach { grp ->
                                FilterChip(
                                    selected = newTagGroupDraft.trim().equals(grp, ignoreCase = true),
                                    onClick = {
                                        newTagGroupDraft = if (newTagGroupDraft.trim().equals(grp, ignoreCase = true)) "" else grp
                                    },
                                    label = { Text(grp, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioUnifiedPalette.colors30.forEach { hex ->
                            val selected = newTagColorHex.equals(hex, ignoreCase = true)
                            val c = hex.toComposeColorOrNull() ?: Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { newTagColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newTagNameDraft.trim()
                        val grp = newTagGroupDraft.trim().takeIf { it.isNotEmpty() }
                        if (trimmed.isNotEmpty()) {
                            if (onCreateTagWithGroup != null) {
                                onCreateTagWithGroup(trimmed, newTagColorHex, newTagParentName, grp)
                            } else {
                                onCreateTag(trimmed, newTagColorHex, newTagParentName)
                                if (grp != null) onSetTagGroup(trimmed, grp)
                            }
                            if (selectionMode && selectedItemIds.isNotEmpty()) {
                                onToggleTagOnImages(selectedItemIds, trimmed)
                            }
                        }
                        newTagNameDraft = ""
                        newTagParentName = null
                        newTagGroupDraft = ""
                        showNewTagDialog = false
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNewTagDialog = false
                        newTagParentName = null
                        newTagGroupDraft = ""
                    }
                ) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    deletingTagTarget?.let { tag ->
        ConfirmDeleteDialog(
            title = tag.localizedName(strings),
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                if (selectedTagNames.any { it.equals(tag.name, ignoreCase = true) }) {
                    updateSelectedTags(selectedTagNames.filterNot { it.equals(tag.name, ignoreCase = true) }.toSet())
                }
                if ((explorerDest as? OrganizerExplorerDestination.Tag)?.tagName.equals(tag.name, ignoreCase = true)) {
                    explorerDest = OrganizerExplorerDestination.All
                }
                onDeleteTag(tag.name)
                deletingTagTarget = null
            },
            onDismiss = { deletingTagTarget = null }
        )
    }

    renamingTagTarget?.let { tag ->
        OrganizerRenameDialog(
            title = strings.organizerRenameBtn,
            initialValue = tag.name,
            onConfirm = { newName ->
                onRenameTag(tag.name, newName)
                if (selectedTagNames.any { it.equals(tag.name, ignoreCase = true) }) {
                    updateSelectedTags(
                        selectedTagNames.map { if (it.equals(tag.name, ignoreCase = true)) newName else it }.toSet()
                    )
                }
                if ((explorerDest as? OrganizerExplorerDestination.Tag)?.tagName.equals(tag.name, ignoreCase = true)) {
                    explorerDest = OrganizerExplorerDestination.Tag(newName)
                }
            },
            onDismiss = { renamingTagTarget = null }
        )
    }

    reparentingTagTarget?.let { tag ->
        OrganizerTagReparentDialog(
            targetTag = tag,
            allTags = tags,
            onSelectParent = { parentName ->
                onSetTagParent(tag.name, parentName)
            },
            onDismiss = { reparentingTagTarget = null }
        )
    }

    groupingTagTarget?.let { tag ->
        OrganizerTagGroupDialog(
            targetTag = tag,
            existingGroups = existingTagGroups,
            onSelectGroup = { groupName ->
                onSetTagGroup(tag.name, groupName)
            },
            onDismiss = { groupingTagTarget = null }
        )
    }

    renamingTagGroupTarget?.let { oldGroup ->
        OrganizerRenameDialog(
            title = strings.organizerRenameGroupBtn,
            initialValue = oldGroup,
            onConfirm = { newGroup ->
                onRenameTagGroup(oldGroup, newGroup)
                if (selectedTagGroupFilter == oldGroup) {
                    selectedTagGroupFilter = newGroup
                }
            },
            onDismiss = { renamingTagGroupTarget = null }
        )
    }

    renamingFolderTarget?.let { folder ->
        OrganizerRenameDialog(
            title = strings.organizerRenameBtn,
            initialValue = folder.name,
            onConfirm = { newName -> onRenameFolder(folder.id, newName) },
            onDismiss = { renamingFolderTarget = null }
        )
    }

    movingFolderTarget?.let { folder ->
        OrganizerFolderTargetDialog(
            title = "${strings.organizerMoveBtn} · ${folder.name}",
            folders = activeFolders,
            allowRoot = true,
            movingFolderId = folder.id,
            onSelectFolder = { parentId -> onMoveFolder(folder.id, parentId) },
            onDismiss = { movingFolderTarget = null }
        )
    }

    renamingImageTarget?.let { img ->
        OrganizerRenameDialog(
            title = strings.organizerRenameBtn,
            initialValue = img.displayName,
            onConfirm = { newName -> onRenameImage(img.id, newName) },
            onDismiss = { renamingImageTarget = null }
        )
    }

    moveImagesIds?.let { targetIds ->
        OrganizerFolderTargetDialog(
            title = "${strings.organizerMoveBtn} (${targetIds.size})",
            folders = activeFolders,
            allowRoot = false,
            onSelectFolder = { folderId ->
                if (!folderId.isNullOrBlank()) {
                    onMoveImages(targetIds, folderId)
                    selectionMode = false
                    selectedItemIds = emptySet()
                }
            },
            onDismiss = { moveImagesIds = null }
        )
    }

    copyImagesIds?.let { targetIds ->
        OrganizerFolderTargetDialog(
            title = "${strings.organizerCopyBtn} (${targetIds.size})",
            folders = activeFolders,
            allowRoot = false,
            onSelectFolder = { folderId ->
                if (!folderId.isNullOrBlank()) {
                    onCopyImages(targetIds, folderId)
                    selectionMode = false
                    selectedItemIds = emptySet()
                }
            },
            onDismiss = { copyImagesIds = null }
        )
    }

    if (showBatchTagDialog && selectedItemIds.isNotEmpty()) {
        val selectedItems = items.filter { it.id in selectedItemIds }
        AlertDialog(
            onDismissRequest = { showBatchTagDialog = false },
            title = { Text(strings.organizerTagSelectedBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tags.forEach { tag ->
                            val allHave = selectedItems.isNotEmpty() && selectedItems.all { tag.name in it.tags }
                            val tagColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                            FilterChip(
                                selected = allHave,
                                onClick = { onToggleTagOnImages(selectedItemIds, tag.name) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(tagColor)
                                    )
                                },
                                label = { Text(tag.localizedName(strings), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showBatchTagDialog = false
                            newTagNameDraft = ""
                            newTagParentName = null
                            showNewTagDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.organizerNewTagBtn)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBatchTagDialog = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    sketchbookPickerUris?.let { urisToSend ->
        AlertDialog(
            onDismissRequest = { sketchbookPickerUris = null },
            title = { Text(strings.organizerSendToSketchbookBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sketchbooks.isEmpty()) {
                        Button(
                            onClick = {
                                onSendToSketchbook("", urisToSend)
                                if (inspectingItem != null) {
                                    inspectorBannerMessage = strings.organizerSendToSketchbookBtn
                                }
                                sketchbookPickerUris = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.sketchbookTitle)
                        }
                    } else {
                        sketchbooks.forEach { book ->
                            OutlinedButton(
                                onClick = {
                                    onSendToSketchbook(book.id, urisToSend)
                                    if (inspectingItem != null) {
                                        inspectorBannerMessage = strings.organizerSendToSketchbookBtn
                                    }
                                    sketchbookPickerUris = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${book.title} (${book.pages.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { sketchbookPickerUris = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showPinterestDialog) {
        PinterestImportDialog(
            isImporting = isPinterestImporting,
            progress = pinterestImportProgress,
            onDismiss = { showPinterestDialog = false },
            onConfirmImport = { url ->
                onImportPinterestBoard(url, activeInternalFolderTargetId) { ok ->
                    if (ok) showPinterestDialog = false
                }
            }
        )
    }

    pendingDeleteImageIds?.let { targetIds ->
        if (targetIds.isNotEmpty()) {
            val permanentlyDelete = isTrashDestination || items.filter { it.id in targetIds }.all { it.isTrashed }
            AlertDialog(
                onDismissRequest = { pendingDeleteImageIds = null },
                title = {
                    Text(if (permanentlyDelete) strings.organizerDeleteForeverBtn else strings.organizerDeleteImagesTitle)
                },
                text = {
                    val bodyText = if (targetIds.size == 1) {
                        strings.organizerDeleteSingleImageConfirm
                    } else {
                        "${strings.organizerDeleteImagesConfirm} (${targetIds.size})"
                    }
                    Text(bodyText)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val currentInsp = inspectingItem
                            if (currentInsp != null && currentInsp.id in targetIds) {
                                val remaining = filteredItems.filterNot { it.id in targetIds }
                                val oldIndex = filteredItems.indexOfFirst { it.id == currentInsp.id }
                                inspectingItem = remaining.getOrNull(oldIndex.coerceAtMost((remaining.size - 1).coerceAtLeast(0)))
                            }
                            if (permanentlyDelete) {
                                onDeleteImages(targetIds)
                            } else {
                                onTrashImages(targetIds)
                            }
                            val updatedSelected = selectedItemIds - targetIds
                            selectedItemIds = updatedSelected
                            if (updatedSelected.isEmpty()) selectionMode = false
                            pendingDeleteImageIds = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("organizer_confirm_delete_images_button")
                    ) {
                        Text(if (permanentlyDelete) strings.organizerDeleteForeverBtn else strings.deleteBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteImageIds = null }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
    }

    coverPickerFolderId?.let { targetFid ->
        val targetFolder = activeFolders.firstOrNull { it.id == targetFid }
        val folderImgs = remember(activeItems, targetFid) { activeItems.filter { it.folderId == targetFid } }
        if (targetFolder != null) {
            AlertDialog(
                onDismissRequest = { coverPickerFolderId = null },
                title = { Text("${strings.organizerChooseFolderCoverTitle} · ${targetFolder.name}", maxLines = 2, overflow = TextOverflow.Ellipsis) },
                text = {
                    if (folderImgs.isEmpty()) {
                        Text(
                            text = strings.organizerEmptyDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(folderImgs, key = { "cov_${it.id}" }) { img ->
                                val isCurrentCover = targetFolder.coverUriString == img.uriString
                                Surface(
                                    onClick = {
                                        onSetFolderCover(targetFolder.id, img.uriString)
                                        coverPickerFolderId = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (isCurrentCover) 2.5.dp else 1.dp,
                                        color = if (isCurrentCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.aspectRatio(1f)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(Uri.parse(img.uriString))
                                                .size(280)
                                                .precision(Precision.INEXACT)
                                                .build(),
                                            contentDescription = img.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isCurrentCover) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(20.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { coverPickerFolderId = null }) {
                        Text(strings.closeBtn)
                    }
                },
                dismissButton = if (targetFolder.coverUriString != null) {
                    {
                        TextButton(
                            onClick = {
                                onSetFolderCover(targetFolder.id, null)
                                coverPickerFolderId = null
                            }
                        ) {
                            Text(strings.organizerClearFolderCoverBtn)
                        }
                    }
                } else null
            )
        }
    }

    @Composable
    fun ActionButtonsBlock(useFlow: Boolean) {
        @Composable
        fun ButtonsContent() {
            if (selectionMode) {
                FilledIconButton(
                    onClick = {
                        selectionMode = false
                        selectedItemIds = emptySet()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("organizer_select_mode_button")
                ) {
                    Icon(Icons.Rounded.Checklist, contentDescription = strings.organizerSelectModeBtn)
                }
            } else {
                FilledTonalIconButton(
                    onClick = { selectionMode = true },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("organizer_select_mode_button")
                ) {
                    Icon(Icons.Rounded.Checklist, contentDescription = strings.organizerSelectModeBtn)
                }
            }

            FilledTonalIconButton(
                onClick = {
                    newFolderParentId = activeInternalFolderTargetId
                    showNewFolderDialog = true
                },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("organizer_new_folder_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = strings.organizerNewFolderBtn)
            }

            FilledTonalIconButton(
                onClick = { safFolderLauncher.launch(null) },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("organizer_link_saf_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = strings.organizerAddFolderBtn)
            }

            FilledTonalIconButton(
                onClick = {
                    photoImportLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("organizer_import_photos_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.organizerImportPhotosBtn)
            }

            FilledTonalIconButton(
                onClick = { showPinterestDialog = true },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("organizer_pinterest_import_button")
            ) {
                PinterestLogoIcon(
                    contentDescription = strings.pinterestImportTitle,
                    size = 20.dp
                )
            }
        }

        if (useFlow) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ButtonsContent()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ButtonsContent()
            }
        }
    }

    @Composable
    fun SearchBarField(modifier: Modifier = Modifier) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.organizerSearchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth()
        )
    }

    @Composable
    fun ViewSortModeRow(
        scrollable: Boolean = true,
        fillWidth: Boolean = true
    ) {
        val rowModifier = Modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                val activeViewIcon = when (viewMode) {
                    OrganizerViewMode.GRID_COMPACT -> Icons.Rounded.GridView
                    OrganizerViewMode.GRID_LARGE -> Icons.Rounded.ViewAgenda
                    OrganizerViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                    OrganizerViewMode.FOLDERS_AND_IMAGES -> Icons.Rounded.FolderCopy
                    OrganizerViewMode.EXPLORER -> Icons.Rounded.AccountTree
                }
                val activeViewLabel = when (viewMode) {
                    OrganizerViewMode.GRID_COMPACT -> strings.organizerViewCompact
                    OrganizerViewMode.GRID_LARGE -> strings.organizerViewLarge
                    OrganizerViewMode.LIST -> strings.organizerViewList
                    OrganizerViewMode.FOLDERS_AND_IMAGES -> strings.organizerViewFoldersImages
                    OrganizerViewMode.EXPLORER -> strings.organizerViewExplorer
                }
                FilterChip(
                    selected = true,
                    onClick = { showViewMenu = true },
                    leadingIcon = {
                        Icon(
                            imageVector = activeViewIcon,
                            contentDescription = activeViewLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(activeViewLabel, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("organizer_view_mode_chip")
                )
                DropdownMenu(
                    expanded = showViewMenu,
                    onDismissRequest = { showViewMenu = false }
                ) {
                    listOf(
                        Triple(OrganizerViewMode.GRID_COMPACT, strings.organizerViewCompact, Icons.Rounded.GridView),
                        Triple(OrganizerViewMode.GRID_LARGE, strings.organizerViewLarge, Icons.Rounded.ViewAgenda),
                        Triple(OrganizerViewMode.LIST, strings.organizerViewList, Icons.AutoMirrored.Rounded.ViewList),
                        Triple(OrganizerViewMode.FOLDERS_AND_IMAGES, strings.organizerViewFoldersImages, Icons.Rounded.FolderCopy),
                        Triple(OrganizerViewMode.EXPLORER, strings.organizerViewExplorer, Icons.Rounded.AccountTree)
                    ).forEach { (mode, label, icon) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            trailingIcon = if (viewMode == mode) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                viewModeName = mode.name
                                onViewModeChange?.invoke(mode)
                                if (mode == OrganizerViewMode.EXPLORER) {
                                    showAllLibrariesStandard = false
                                }
                                showViewMenu = false
                            }
                        )
                    }
                }
            }

            Box {
                val activeSortLabel = when (sortMode) {
                    OrganizerSortMode.DATE_DESC -> strings.organizerSortDateDesc
                    OrganizerSortMode.DATE_ASC -> strings.organizerSortDateAsc
                    OrganizerSortMode.NAME_ASC -> strings.organizerSortNameAsc
                    OrganizerSortMode.NAME_DESC -> strings.organizerSortNameDesc
                    OrganizerSortMode.MOST_TAGS -> strings.organizerSortMostTags
                }
                FilterChip(
                    selected = true,
                    onClick = { showSortMenu = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = strings.organizerSortLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(activeSortLabel, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("organizer_sort_chip")
                )
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    listOf(
                        OrganizerSortMode.DATE_DESC to strings.organizerSortDateDesc,
                        OrganizerSortMode.DATE_ASC to strings.organizerSortDateAsc,
                        OrganizerSortMode.NAME_ASC to strings.organizerSortNameAsc,
                        OrganizerSortMode.NAME_DESC to strings.organizerSortNameDesc,
                        OrganizerSortMode.MOST_TAGS to strings.organizerSortMostTags
                    ).forEach { (mode, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = if (sortMode == mode) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                sortModeName = mode.name
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            if (viewMode != OrganizerViewMode.LIST) {
                FilterChip(
                    selected = localRealAspectRatio,
                    onClick = {
                        val next = !localRealAspectRatio
                        localRealAspectRatio = next
                        onToggleRealAspectRatio(next)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = strings.organizerRealAspectLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(strings.organizerRealAspectLabel, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("organizer_real_aspect_chip")
                )
            }
        }
    }

    @Composable
    fun ViewSortFolderChips(wrapLines: Boolean) {
        @Composable
        fun ChipsContent() {
            ViewSortModeRow(scrollable = false, fillWidth = false)
            FilterChip(
                selected = !showAllLibrariesStandard && selectedFolderId == null,
                onClick = {
                    showAllLibrariesStandard = false
                    selectedFolderId = null
                },
                label = { Text(strings.organizerAllFolders, maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = showAllLibrariesStandard,
                onClick = { showAllLibrariesStandard = !showAllLibrariesStandard },
                leadingIcon = {
                    Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(strings.organizerAppLibrariesTitle, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("organizer_app_libraries_chip")
            )
            activeFolders.forEach { folder ->
                val isSelected = !showAllLibrariesStandard && selectedFolderId == folder.id
                val count = activeItemsByFolder[folder.id]?.size ?: 0
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        showAllLibrariesStandard = false
                        selectedFolderId = if (isSelected) null else folder.id
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (folder.isInternal) Icons.Rounded.Folder else Icons.Rounded.FolderSpecial,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (folder.isInternal) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.duplicateLabel,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDuplicateFolder(folder.id) }
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.organizerDeleteFolderDesc,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { pendingTrashFolderId = folder.id }
                                )
                            }
                        }
                    } else null,
                    label = {
                        Text("${folder.name} ($count)", maxLines = 1, softWrap = false)
                    }
                )
            }
        }

        if (wrapLines) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChipsContent()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipsContent()
            }
        }
    }

    @Composable
    fun TagFilterChips(wrapLines: Boolean) {
        val visibleTags = remember(tags, selectedTagGroupFilter) {
            when (val gf = selectedTagGroupFilter) {
                null -> tags
                TAG_GROUP_UNGROUPED -> tags.filter { it.groupName.isNullOrBlank() }
                else -> tags.filter { it.groupName.equals(gf, ignoreCase = true) }
            }
        }

        @Composable
        fun TagsContent() {
            FilterChip(
                selected = selectedTagNames.isEmpty(),
                onClick = { updateSelectedTags(emptySet()) },
                leadingIcon = { Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(strings.organizerAllTags, maxLines = 1, softWrap = false) }
            )
            if (selectedTagNames.size > 1) {
                OutlinedButton(
                    onClick = { updateSelectedTags(emptySet()) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("organizer_clear_tags_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.organizerClearTagsBtn, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${strings.organizerClearTagsBtn} (${selectedTagNames.size})", maxLines = 1, softWrap = false)
                }
            }
            visibleTags.forEach { tag ->
                val isSelected = selectedTagNames.any { it.equals(tag.name, ignoreCase = true) }
                val dotColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                FilterChip(
                    selected = isSelected,
                    onClick = { toggleSelectedTag(tag.name) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Workspaces,
                                    contentDescription = strings.organizerTagGroupLabel,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { groupingTagTarget = tag }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.deleteBtn,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { deletingTagTarget = tag }
                                )
                            }
                        }
                    } else null,
                    label = { Text(tag.localizedName(strings), maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("organizer_tag_chip_${tag.name}")
                )
            }
            OutlinedButton(
                onClick = {
                    newTagNameDraft = ""
                    newTagParentName = null
                    newTagGroupDraft = selectedTagGroupFilter?.takeUnless { it == TAG_GROUP_UNGROUPED }.orEmpty()
                    showNewTagDialog = true
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.organizerNewTagBtn, maxLines = 1, softWrap = false)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (existingTagGroups.isNotEmpty()) {
                val groupRowModifier = if (wrapLines) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                }
                Row(
                    modifier = groupRowModifier,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedTagGroupFilter == null,
                        onClick = { selectedTagGroupFilter = null },
                        leadingIcon = { Icon(Icons.Rounded.Workspaces, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text(strings.organizerTagGroupsTitle, maxLines = 1, softWrap = false) }
                    )
                    existingTagGroups.forEach { grp ->
                        val isGroupSel = selectedTagGroupFilter == grp
                        FilterChip(
                            selected = isGroupSel,
                            onClick = { selectedTagGroupFilter = if (isGroupSel) null else grp },
                            trailingIcon = if (isGroupSel) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = strings.organizerRenameGroupBtn,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { renamingTagGroupTarget = grp }
                                    )
                                }
                            } else null,
                            label = { Text(grp, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("organizer_tag_group_chip_$grp")
                        )
                    }
                    if (tags.any { it.groupName.isNullOrBlank() }) {
                        FilterChip(
                            selected = selectedTagGroupFilter == TAG_GROUP_UNGROUPED,
                            onClick = {
                                selectedTagGroupFilter = if (selectedTagGroupFilter == TAG_GROUP_UNGROUPED) null else TAG_GROUP_UNGROUPED
                            },
                            label = { Text(strings.organizerUngroupedLabel, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            if (wrapLines) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TagsContent()
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagsContent()
                }
            }
        }
    }

    @Composable
    fun FolderCardTile(folder: OrganizerFolder) {
        val folderImages = activeItemsByFolder[folder.id].orEmpty()
        val thumbUri = remember(folder.coverUriString, folderImages) {
            folder.coverUriString?.takeIf { uri ->
                folderImages.any { it.uriString == uri } || uri.isNotBlank()
            } ?: folderImages.firstOrNull()?.uriString
        }
        Surface(
            onClick = { selectedFolderId = folder.id },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("organizer_folder_card_${folder.id}")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (thumbUri != null) {
                    AsyncImage(
                        model = remember(thumbUri) {
                            ImageRequest.Builder(context)
                                .data(Uri.parse(thumbUri))
                                .size(360)
                                .precision(Precision.INEXACT)
                                .memoryCacheKey("org_folder_${thumbUri}_360")
                                .crossfade(false)
                                .build()
                        },
                        contentDescription = folder.name,
                        contentScale = ContentScale.Crop,
                        alpha = 0.72f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (thumbUri != null) 0.42f else 0.14f))
                )
                Icon(
                    imageVector = if (folder.isInternal) Icons.Rounded.Folder else Icons.Rounded.FolderSpecial,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(26.dp)
                )
                if (folderImages.isNotEmpty()) {
                    Surface(
                        onClick = { coverPickerFolderId = folder.id },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.54f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(34.dp)
                            .testTag("organizer_pick_folder_cover_${folder.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = strings.organizerChooseFolderCoverTitle,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${folderImages.size} ${strings.organizerImagesWord}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
        }
    }

    @Composable
    fun OrganizerGridItemCard(item: OrganizedImageItem) {
        val isSelected = item.id in selectedItemIds
        val onItemClick: () -> Unit = {
            if (selectionMode) {
                selectedItemIds = if (isSelected) selectedItemIds - item.id else selectedItemIds + item.id
            } else {
                inspectingItem = item
            }
        }
        val onItemLongClick: () -> Unit = {
            selectionMode = true
            selectedItemIds = selectedItemIds + item.id
        }
        val naturalRatio = itemAspectRatios[item.id] ?: 1f

        when (viewMode) {
            OrganizerViewMode.LIST -> {
                val folderName = folderLookup[item.folderId]?.name.orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isSelected) 2.2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = onItemClick, onLongClick = onItemLongClick)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = remember(item.uriString) {
                                ImageRequest.Builder(context)
                                    .data(Uri.parse(item.uriString))
                                    .size(280)
                                    .precision(Precision.INEXACT)
                                    .memoryCacheKey("org_list_${item.uriString}_280")
                                    .crossfade(false)
                                    .build()
                            },
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (folderName.isNotBlank()) {
                                    Text(
                                        text = folderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.tags.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        item.tags.take(4).forEach { tagName ->
                                            val c = tagColorLookup[tagName] ?: Color(0xFF38A3D1)
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (selectionMode) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                border = BorderStroke(1.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(24.dp)
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OrganizerViewMode.EXPLORER -> {
                val frameRatio = if (localRealAspectRatio) naturalRatio else 0.92f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = onItemClick, onLongClick = onItemLongClick),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(frameRatio)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = remember(item.uriString) {
                                    ImageRequest.Builder(context)
                                        .data(Uri.parse(item.uriString))
                                        .size(560)
                                        .precision(Precision.INEXACT)
                                        .memoryCacheKey("org_grid_${item.uriString}_560")
                                        .crossfade(false)
                                        .build()
                                },
                                contentDescription = item.displayName,
                                contentScale = if (localRealAspectRatio) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selectionMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(22.dp)
                                ) {
                                    if (isSelected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                            if (isSelected) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                ) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (item.tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item.tags.take(3).forEach { tagName ->
                                val c = tagColorLookup[tagName] ?: Color(0xFF38A3D1)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = c.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, c.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "#${localizedOrganizerTagName(tagName, strings)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OrganizerViewMode.GRID_LARGE -> {
                val frameRatio = if (localRealAspectRatio) naturalRatio else 1.1f
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = onItemClick, onLongClick = onItemLongClick)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(frameRatio)
                        ) {
                            AsyncImage(
                                model = remember(item.uriString) {
                                    ImageRequest.Builder(context)
                                        .data(Uri.parse(item.uriString))
                                        .size(560)
                                        .precision(Precision.INEXACT)
                                        .memoryCacheKey("org_grid_${item.uriString}_560")
                                        .crossfade(false)
                                        .build()
                                },
                                contentDescription = item.displayName,
                                contentScale = if (localRealAspectRatio) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selectionMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(24.dp)
                                ) {
                                    if (isSelected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            item.tags.take(3).forEach { tagName ->
                                val c = tagColorLookup[tagName] ?: Color(0xFF38A3D1)
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                )
                            }
                        }
                    }
                }
            }

            OrganizerViewMode.GRID_COMPACT, OrganizerViewMode.FOLDERS_AND_IMAGES -> {
                val frameRatio = if (localRealAspectRatio) naturalRatio else 1f
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(frameRatio)
                        .combinedClickable(onClick = onItemClick, onLongClick = onItemLongClick)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = remember(item.uriString) {
                                ImageRequest.Builder(context)
                                    .data(Uri.parse(item.uriString))
                                    .size(520)
                                    .precision(Precision.INEXACT)
                                    .memoryCacheKey("org_grid_${item.uriString}_520")
                                    .crossfade(false)
                                    .build()
                            },
                            contentDescription = item.displayName,
                            contentScale = if (localRealAspectRatio) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (item.tags.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.56f))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item.tags.take(4).forEach { tagName ->
                                    val c = tagColorLookup[tagName] ?: Color(0xFF38A3D1)
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                    )
                                }
                            }
                        }

                        if (selectionMode) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.5.dp, Color.White),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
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
    fun MainContentArea(contentModifier: Modifier) {
        if (isExplorerMode && explorerDest is OrganizerExplorerDestination.CharacterLib) {
            val targetId = (explorerDest as OrganizerExplorerDestination.CharacterLib).characterId
            val targetLib = characterLibraries.firstOrNull { it.characterId == targetId }
            CharacterMiniRefLibraryPanel(
                characterId = targetId,
                characterName = targetLib?.characterName.orEmpty(),
                library = targetLib,
                organizerFolders = folders,
                organizerItems = items,
                onCreateTag = { name, colorHex -> onCreateCharRefTag(targetId, name, colorHex) },
                onDeleteTag = { tagId -> onDeleteCharRefTag(targetId, tagId) },
                onAddPhotosFromUris = { uris, tagIds ->
                    onAddCharRefPhotos(targetId, uris, targetLib?.characterName.orEmpty(), tagIds)
                },
                onAddFromOrganizerItems = { picked, tagIds ->
                    onAddCharRefFromOrganizer(targetId, picked, targetLib?.characterName.orEmpty(), tagIds)
                },
                onToggleItemTag = { itemId, tagId -> onToggleCharRefTag(targetId, itemId, tagId) },
                onDeleteItem = { itemId -> onDeleteCharRefItem(targetId, itemId) },
                allowMetaCustomize = true,
                onUpdateMeta = { accHex, note -> onUpdateCharRefMeta(targetId, accHex, note) },
                minCellSize = 92.dp,
                modifier = contentModifier.fillMaxWidth()
            )
            return
        }

        val explorerLibDest = if (isExplorerMode) explorerDest as? OrganizerExplorerDestination.AppLibraries else null
        if (explorerLibDest != null || (!isExplorerMode && showAllLibrariesStandard)) {
            val initialCat = explorerLibDest?.category ?: selectedStandardLibCategoryName?.let { raw ->
                runCatching { AppLibraryCategory.valueOf(raw) }.getOrNull()
            }
            OrganizerAppLibrariesBrowser(
                selectedCategory = initialCat,
                onSelectCategory = { cat ->
                    if (isExplorerMode) {
                        explorerDest = OrganizerExplorerDestination.AppLibraries(cat)
                    } else {
                        selectedStandardLibCategoryName = cat?.name
                    }
                },
                referenceStacks = referenceStacks,
                boards = boards,
                sketchbooks = sketchbooks,
                characterWorkspaces = characterWorkspaces,
                characterLibraries = characterLibraries,
                textLibraries = textLibraries,
                colorLibraries = colorLibraries,
                rouletteWheels = rouletteWheels,
                onOpenAppLibrary = onOpenAppLibrary,
                modifier = contentModifier.fillMaxWidth()
            )
            return
        }

        val showFoldersInGrid = viewMode == OrganizerViewMode.FOLDERS_AND_IMAGES && activeFolders.isNotEmpty()
        if (filteredItems.isEmpty() && (!showFoldersInGrid || selectedFolderId != null)) {
            Box(
                modifier = contentModifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isTrashDestination) Icons.Rounded.DeleteOutline else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isTrashDestination) strings.organizerTrash else strings.organizerEmptyTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (!isTrashDestination) {
                            Text(
                                text = strings.organizerEmptyDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { safFolderLauncher.launch(null) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.organizerAddFolderBtn, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoImportLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.organizerImportPhotosBtn, maxLines = 1, softWrap = false)
                                }
                            }
                            OutlinedButton(
                                onClick = { showPinterestDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pinterestImportTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = contentModifier
                    .fillMaxWidth()
                    .pointerInput(viewMode) {
                        if (viewMode == OrganizerViewMode.LIST) return@pointerInput
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var didPinch = false
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (kotlin.math.abs(zoomChange - 1f) > 0.004f) {
                                        didPinch = true
                                        localGridCellDp = (localGridCellDp * zoomChange).coerceIn(72f, 260f)
                                        event.changes.forEach { ch ->
                                            if (ch.positionChanged()) ch.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            if (didPinch) {
                                onGridCellDpChange(localGridCellDp)
                            }
                        }
                    }
                    .testTag("organizer_grid_pinch_container")
            ) {
                val columnCount = if (viewMode == OrganizerViewMode.LIST) {
                    1
                } else {
                    (maxWidth.value / localGridCellDp).roundToInt().coerceIn(2, 6)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (localRealAspectRatio && viewMode != OrganizerViewMode.LIST) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(columnCount),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalItemSpacing = 10.dp,
                            contentPadding = PaddingValues(bottom = 14.dp)
                        ) {
                            if (isTrashDestination && (trashedFolders.isNotEmpty() || trashedItems.isNotEmpty())) {
                                item(key = "trash_empty_header", span = StaggeredGridItemSpan.FullLine) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.organizerTrash} (${trashedItems.size + trashedFolders.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        OutlinedButton(
                                            onClick = { showEmptyTrashConfirm = true },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                            modifier = Modifier.testTag("organizer_empty_trash_button")
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.organizerEmptyTrashBtn, color = MaterialTheme.colorScheme.error, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            if (showFoldersInGrid && selectedFolderId != null) {
                                item(key = "folder_back_header", span = StaggeredGridItemSpan.FullLine) {
                                    val activeFolder = folderLookup[selectedFolderId]
                                    Surface(
                                        onClick = { selectedFolderId = null },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.organizerAllFoldersBack,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${strings.organizerAllFoldersBack} · ${activeFolder?.name.orEmpty()}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            } else if (showFoldersInGrid && selectedFolderId == null) {
                                staggeredItems(
                                    activeFolders,
                                    key = { "folder_card_${it.id}" },
                                    contentType = { "folder_card" }
                                ) { folder ->
                                    FolderCardTile(folder)
                                }
                            }

                            staggeredItems(
                                filteredItems,
                                key = { it.id },
                                contentType = { "organizer_image" }
                            ) { item ->
                                OrganizerGridItemCard(item)
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columnCount),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 14.dp)
                        ) {
                            if (isTrashDestination && (trashedFolders.isNotEmpty() || trashedItems.isNotEmpty())) {
                                item(key = "trash_empty_header", span = { GridItemSpan(maxLineSpan) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.organizerTrash} (${trashedItems.size + trashedFolders.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        OutlinedButton(
                                            onClick = { showEmptyTrashConfirm = true },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                            modifier = Modifier.testTag("organizer_empty_trash_button")
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.organizerEmptyTrashBtn, color = MaterialTheme.colorScheme.error, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            if (showFoldersInGrid && selectedFolderId != null) {
                                item(key = "folder_back_header", span = { GridItemSpan(maxLineSpan) }) {
                                    val activeFolder = folderLookup[selectedFolderId]
                                    Surface(
                                        onClick = { selectedFolderId = null },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.organizerAllFoldersBack,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${strings.organizerAllFoldersBack} · ${activeFolder?.name.orEmpty()}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            } else if (showFoldersInGrid && selectedFolderId == null) {
                                items(
                                    activeFolders,
                                    key = { "folder_card_${it.id}" },
                                    contentType = { "folder_card" }
                                ) { folder ->
                                    FolderCardTile(folder)
                                }
                            }

                            items(
                                filteredItems,
                                key = { it.id },
                                contentType = { "organizer_image" }
                            ) { item ->
                                OrganizerGridItemCard(item)
                            }
                        }
                    }

                    if (viewMode != OrganizerViewMode.LIST) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .testTag("organizer_columns_badge")
                        ) {
                            Text(
                                text = "$columnCount ${strings.organizerColumnsSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SelectionBatchBar() {
        AnimatedVisibility(visible = selectionMode && selectedItemIds.isNotEmpty()) {
            val selectedItems = remember(items, selectedItemIds) { items.filter { it.id in selectedItemIds } }
            val chosenUris = remember(selectedItems) { selectedItems.map { it.uriString } }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedItemIds.size} ${strings.organizerSelectedCountSuffix}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (isTrashDestination) {
                        Button(
                            onClick = {
                                onRestoreImages(selectedItemIds)
                                selectionMode = false
                                selectedItemIds = emptySet()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerRestoreBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { pendingDeleteImageIds = selectedItemIds },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.organizerDeleteForeverBtn, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerDeleteForeverBtn, color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                        }
                    } else {
                        Button(
                            onClick = { showBatchTagDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerTagSelectedBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { moveImagesIds = selectedItemIds },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("organizer_batch_move_button")
                        ) {
                            Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerMoveBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { copyImagesIds = selectedItemIds },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("organizer_batch_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerCopyBtn, maxLines = 1, softWrap = false)
                        }
                        if (selectedItems.size == 1) {
                            OutlinedButton(
                                onClick = { renamingImageTarget = selectedItems.first() },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.organizerRenameBtn, maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = { onSendToCards(chosenUris) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.sendToCardsBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { onSendToBoard(chosenUris) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.sendToBoardBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { sketchbookPickerUris = chosenUris },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerSendToSketchbookBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { pendingDeleteImageIds = selectedItemIds },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("organizer_batch_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deleteBtn,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings.deleteBtn,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ExplorerSidebarInstance(sidebarModifier: Modifier = Modifier) {
        OrganizerExplorerSidebar(
            destination = explorerDest,
            folders = folders,
            tags = tags,
            items = items,
            characterLibraries = characterLibraries,
            selectedTagNames = selectedTagNames,
            onToggleFilterTag = { tagName ->
                toggleSelectedTag(tagName)
                if (explorerDest !is OrganizerExplorerDestination.All &&
                    explorerDest !is OrganizerExplorerDestination.Folder &&
                    explorerDest !is OrganizerExplorerDestination.Tag
                ) {
                    explorerDest = OrganizerExplorerDestination.All
                }
            },
            onClearFilterTags = { updateSelectedTags(emptySet()) },
            onSelectDestination = { dest ->
                explorerDest = dest
                if (dest is OrganizerExplorerDestination.Tag) {
                    updateSelectedTags(setOf(dest.tagName))
                } else {
                    updateSelectedTags(emptySet())
                }
                selectionMode = false
                selectedItemIds = emptySet()
                showPortraitSidebarDrawer = false
            },
            onCreateSubfolder = { parentId ->
                newFolderParentId = parentId
                newFolderDraft = ""
                showNewFolderDialog = true
            },
            onRenameFolder = { folder -> renamingFolderTarget = folder },
            onDuplicateFolder = { folder -> onDuplicateFolder(folder.id) },
            onMoveFolder = { folder -> movingFolderTarget = folder },
            onSetFolderCover = { folder -> coverPickerFolderId = folder.id },
            onTrashFolder = { folder -> pendingTrashFolderId = folder.id },
            onRestoreFolder = { folder -> onRestoreFolder(folder.id) },
            onDeleteFolderPermanent = { folder -> pendingPermanentDeleteFolderId = folder.id },
            onCreateTag = { parentName ->
                newTagParentName = parentName
                newTagNameDraft = ""
                newTagGroupDraft = ""
                showNewTagDialog = true
            },
            onRenameTag = { tag -> renamingTagTarget = tag },
            onReparentTag = { tag -> reparentingTagTarget = tag },
            onSetTagGroup = { tag -> groupingTagTarget = tag },
            onRenameTagGroup = { grp -> renamingTagGroupTarget = grp },
            onDeleteTag = { tag -> deletingTagTarget = tag },
            appLibraryCounts = appLibraryCounts,
            modifier = sidebarModifier
        )
    }

    val explorerBreadcrumbTitle = remember(explorerDest, folderLookup, characterLibraries, selectedTagNames, strings) {
        val baseTitle = when (val dest = explorerDest) {
            is OrganizerExplorerDestination.All -> strings.organizerAllContent
            is OrganizerExplorerDestination.Trash -> strings.organizerTrash
            is OrganizerExplorerDestination.Folder -> folderLookup[dest.folderId]?.name ?: strings.organizerFoldersWord
            is OrganizerExplorerDestination.Tag -> "#${localizedOrganizerTagName(dest.tagName, strings)}"
            is OrganizerExplorerDestination.CharacterLib -> {
                characterLibraries.firstOrNull { it.characterId == dest.characterId }?.characterName
                    ?: strings.organizerCharactersSection
            }
            is OrganizerExplorerDestination.AppLibraries -> {
                dest.category?.localizedTitle(strings) ?: strings.organizerAppLibrariesTitle
            }
        }
        if (selectedTagNames.isNotEmpty() &&
            (explorerDest is OrganizerExplorerDestination.All ||
                explorerDest is OrganizerExplorerDestination.Folder ||
                explorerDest is OrganizerExplorerDestination.Tag)
        ) {
            val tagSummary = selectedTagNames.joinToString(" + ") { "#${localizedOrganizerTagName(it, strings)}" }
            if (explorerDest is OrganizerExplorerDestination.Tag) tagSummary else "$baseTitle · $tagSummary"
        } else {
            baseTitle
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideOrLandscape = maxWidth > maxHeight && maxWidth >= 560.dp || maxWidth >= 700.dp

        if (isExplorerMode) {
            if (isWideOrLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExplorerSidebarInstance(
                        sidebarModifier = Modifier
                            .widthIn(min = 230.dp, max = 280.dp)
                            .weight(0.32f)
                    )

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier
                            .weight(0.68f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = explorerBreadcrumbTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            ActionButtonsBlock(useFlow = false)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SearchBarField(modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.widthIn(max = 260.dp)) {
                                ViewSortModeRow(scrollable = true, fillWidth = false)
                            }
                        }
                        MainContentArea(contentModifier = Modifier.weight(1f))
                        SelectionBatchBar()
                    }
                }
            } else {
                // Portrait Explorer Mode with swipe/tap drawer sidebar
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { showPortraitSidebarDrawer = !showPortraitSidebarDrawer },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_explorer_drawer_button")
                            ) {
                                Icon(Icons.Rounded.Menu, contentDescription = strings.organizerViewExplorer)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = explorerBreadcrumbTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeFolders.size} ${strings.organizerFoldersWord} · ${activeItems.size} ${strings.organizerImagesWord}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        ActionButtonsBlock(useFlow = true)
                        SearchBarField()
                        ViewSortModeRow()
                        MainContentArea(contentModifier = Modifier.weight(1f))
                        SelectionBatchBar()
                    }

                    if (showPortraitSidebarDrawer) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable { showPortraitSidebarDrawer = false }
                        )
                    }

                    AnimatedVisibility(
                        visible = showPortraitSidebarDrawer,
                        enter = slideInHorizontally(initialOffsetX = { -it }),
                        exit = slideOutHorizontally(targetOffsetX = { -it }),
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(min = 250.dp, max = 310.dp)
                            .padding(8.dp)
                    ) {
                        ExplorerSidebarInstance(sidebarModifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.37f)
                            .widthIn(min = 240.dp, max = 350.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = strings.organizerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeFolders.size} ${strings.organizerFoldersWord} · ${activeItems.size} ${strings.organizerImagesWord}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ActionButtonsBlock(useFlow = true)
                        SearchBarField()
                        ViewSortFolderChips(wrapLines = true)
                        TagFilterChips(wrapLines = true)
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier
                            .weight(0.63f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MainContentArea(contentModifier = Modifier.weight(1f))
                        SelectionBatchBar()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (this@BoxWithConstraints.maxWidth >= 560.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = strings.organizerTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeFolders.size} ${strings.organizerFoldersWord} · ${activeItems.size} ${strings.organizerImagesWord}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ActionButtonsBlock(useFlow = false)
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = strings.organizerTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeFolders.size} ${strings.organizerFoldersWord} · ${activeItems.size} ${strings.organizerImagesWord}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ActionButtonsBlock(useFlow = true)
                        }
                    }

                    SearchBarField()
                    ViewSortFolderChips(wrapLines = false)
                    TagFilterChips(wrapLines = false)
                    MainContentArea(contentModifier = Modifier.weight(1f))
                    SelectionBatchBar()
                }
            }
        }
    }

    // Fullscreen image + tags inspector with inline visible toast banner above the dark scrim
    StudioOverlayPortal(
        key = "organizer_image_inspector",
        visible = inspectingItem != null,
        onDismiss = { inspectingItem = null }
    ) {
        val currentBase = inspectingItem ?: return@StudioOverlayPortal
        val pagerList = remember(filteredItems, currentBase.id) {
            if (filteredItems.any { it.id == currentBase.id }) filteredItems else listOf(currentBase)
        }
        val initialPage = remember(currentBase.id, pagerList) {
            pagerList.indexOfFirst { it.id == currentBase.id }.coerceAtLeast(0)
        }
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pagerList.size })
        LaunchedEffect(currentBase.id) {
            val targetIdx = pagerList.indexOfFirst { it.id == currentBase.id }
            if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                pagerState.scrollToPage(targetIdx)
            }
        }
        val currentEntry = pagerList.getOrElse(pagerState.currentPage) { currentBase }
        val liveItem = items.firstOrNull { it.id == currentEntry.id } ?: currentEntry
        var activePageZoom by remember(pagerState.currentPage, liveItem.id) { mutableFloatStateOf(1f) }
        var hideInspectorChrome by remember(currentBase.id) { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF608090C))
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activePageZoom <= 1.05f,
                key = { page -> pagerList.getOrNull(page)?.id ?: "page_$page" },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageEntry = pagerList.getOrElse(page) { currentBase }
                val pageLive = items.firstOrNull { it.id == pageEntry.id } ?: pageEntry
                var zoom by remember(pageLive.id) { mutableFloatStateOf(1f) }
                var panOffset by remember(pageLive.id) { mutableStateOf(Offset.Zero) }
                LaunchedEffect(pagerState.currentPage, zoom) {
                    if (pagerState.currentPage == page) {
                        activePageZoom = zoom
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pageLive.id) {
                            detectTapGestures(
                                onTap = { hideInspectorChrome = !hideInspectorChrome },
                                onDoubleTap = {
                                    zoom = if (zoom > 1.05f) 1f else 2.2f
                                    panOffset = Offset.Zero
                                }
                            )
                        }
                        .pointerInput(pageLive.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2 || zoom > 1.03f) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val nextZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                                        zoom = nextZoom
                                        panOffset = if (nextZoom <= 1.03f) Offset.Zero else panOffset + panChange
                                        event.changes.forEach { ch ->
                                            if (ch.positionChanged()) ch.consume()
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(Uri.parse(pageLive.uriString))
                            .crossfade(false)
                            .build(),
                        contentDescription = pageLive.displayName,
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
            }

            if (hideInspectorChrome) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.TopStart)
                ) {
                    IconButton(
                        onClick = { hideInspectorChrome = false },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("organizer_inspector_show_ui_button")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = strings.organizerShowUiDesc, tint = Color.White)
                    }
                }
            }

            // Top bar
            AnimatedVisibility(
                visible = !hideInspectorChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter)
            ) {
                val itemFolder = folderLookup[liveItem.folderId]

                @Composable
                fun ActionButtonsRow(modifier: Modifier = Modifier) {
                    Row(
                        modifier = modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = { hideInspectorChrome = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_hide_ui_button")
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = strings.organizerHideUiDesc, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = {
                                    onSendToCards(listOf(liveItem.uriString))
                                    inspectorBannerMessage = strings.sendToCardsBtn
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_send_cards")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = strings.sendToCardsBtn, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = {
                                    onSendToBoard(listOf(liveItem.uriString))
                                    inspectorBannerMessage = strings.sendToBoardBtn
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_send_board")
                            ) {
                                Icon(Icons.Rounded.Dashboard, contentDescription = strings.sendToBoardBtn, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = { sketchbookPickerUris = listOf(liveItem.uriString) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_send_sketchbook")
                            ) {
                                Icon(Icons.Rounded.Book, contentDescription = strings.organizerSendToSketchbookBtn, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = { renamingImageTarget = liveItem },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_rename")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.organizerRenameBtn, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (itemFolder != null && !itemFolder.isTrashed) {
                            val isFolderCover = itemFolder.coverUriString == liveItem.uriString
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                                IconButton(
                                    onClick = {
                                        onSetFolderCover(itemFolder.id, liveItem.uriString)
                                        inspectorBannerMessage = strings.organizerChooseFolderCoverTitle
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("organizer_set_folder_cover_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = strings.organizerChooseFolderCoverTitle,
                                        tint = if (isFolderCover) MaterialTheme.colorScheme.primary else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                            IconButton(
                                onClick = { pendingDeleteImageIds = setOf(liveItem.id) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("organizer_inspector_delete_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.organizerDeleteImagesTitle,
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.64f)) {
                        IconButton(
                            onClick = { inspectingItem = null },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    ActionButtonsRow(modifier = Modifier.weight(1f, fill = false))
                }
            }

            // Inline floating feedback banner rendered directly above the fullscreen overlay
            AnimatedVisibility(
                visible = inspectorBannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.testTag("organizer_inspector_feedback_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = inspectorBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom tag toggle strip: show only tags active on this image plus compact assign menu
            val activeTags = remember(tags, liveItem.tags) {
                tags.filter { tag -> liveItem.tags.any { it.equals(tag.name, ignoreCase = true) } }
            }
            val inactiveTags = remember(tags, liveItem.tags) {
                tags.filterNot { tag -> liveItem.tags.any { it.equals(tag.name, ignoreCase = true) } }
            }
            var showAssignTagDialog by remember(liveItem.id) { mutableStateOf(false) }

            AnimatedVisibility(
                visible = !hideInspectorChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeTags.forEach { tag ->
                            val tagColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                            FilterChip(
                                selected = true,
                                onClick = { onToggleTagOnImages(setOf(liveItem.id), tag.name) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(tagColor)
                                    )
                                },
                                label = { Text(tag.localizedName(strings), maxLines = 1, softWrap = false) }
                            )
                        }
                        if (inactiveTags.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showAssignTagDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("organizer_inspector_assign_tag_button")
                            ) {
                                Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.organizerTagSelectedBtn, maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                newTagNameDraft = ""
                                newTagParentName = null
                                newTagGroupDraft = ""
                                showNewTagDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.organizerNewTagBtn, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            if (showAssignTagDialog && inactiveTags.isNotEmpty()) {
                BackHandler(enabled = true) { showAssignTagDialog = false }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.56f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showAssignTagDialog = false }
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .testTag("organizer_inspector_assign_tag_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.organizerTagSelectedBtn,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                inactiveTags.forEach { tag ->
                                    val tagColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                                    Surface(
                                        onClick = {
                                            onToggleTagOnImages(setOf(liveItem.id), tag.name)
                                            showAssignTagDialog = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(tagColor)
                                            )
                                            Text(
                                                text = tag.localizedName(strings),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showAssignTagDialog = false }) {
                                    Text(strings.closeBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
