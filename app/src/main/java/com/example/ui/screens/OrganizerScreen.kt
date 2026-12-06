package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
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
import androidx.compose.material3.Icon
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
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerSortMode
import com.example.model.OrganizerTag
import com.example.model.OrganizerViewMode
import com.example.model.SketchbookWorkspace
import com.example.model.StudioUnifiedPalette
import com.example.model.sortOrganizedItems
import com.example.model.toComposeColorOrNull
import com.example.ui.components.PinterestImportDialog
import com.example.ui.components.StudioOverlayPortal

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun OrganizerScreen(
    folders: List<OrganizerFolder>,
    tags: List<OrganizerTag>,
    items: List<OrganizedImageItem>,
    sketchbooks: List<SketchbookWorkspace>,
    onLinkSafFolder: (Uri) -> Unit,
    onCreateInternalFolder: (String) -> Unit,
    onImportPhotosToInternalFolder: (String?, List<Uri>) -> Unit,
    onRefreshSafFolders: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onDeleteImages: (Set<String>) -> Unit = {},
    onCreateTag: (String, String?) -> Unit,
    onDeleteTag: (String) -> Unit,
    onToggleTagOnImages: (Set<String>, String) -> Unit,
    onSendToCards: (List<String>) -> Unit,
    onSendToBoard: (List<String>) -> Unit,
    onSendToSketchbook: (String, List<String>) -> Unit,
    onSetFolderCover: (String, String?) -> Unit = { _, _ -> },
    isPinterestImporting: Boolean = false,
    onImportPinterestBoard: (String, String?, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current

    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTagName by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortModeName by rememberSaveable { mutableStateOf(OrganizerSortMode.DATE_DESC.name) }
    var viewModeName by rememberSaveable { mutableStateOf(OrganizerViewMode.GRID_COMPACT.name) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderDraft by remember { mutableStateOf("") }

    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagNameDraft by remember { mutableStateOf("") }
    var newTagColorHex by remember { mutableStateOf(StudioUnifiedPalette.colors30.first()) }

    var showBatchTagDialog by remember { mutableStateOf(false) }
    var sketchbookPickerUris by remember { mutableStateOf<List<String>?>(null) }
    var inspectingItem by remember { mutableStateOf<OrganizedImageItem?>(null) }
    var deletingTagTarget by remember { mutableStateOf<OrganizerTag?>(null) }
    var coverPickerFolderId by remember { mutableStateOf<String?>(null) }
    var showPinterestDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteImageIds by remember { mutableStateOf<Set<String>?>(null) }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onLinkSafFolder(treeUri)
        }
    }

    val photoImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val targetInternalId = selectedFolderId?.takeIf { fid ->
                folders.any { it.id == fid && it.isInternal }
            }
            onImportPhotosToInternalFolder(targetInternalId, uris)
        }
    }

    BackHandler(enabled = inspectingItem != null || selectionMode) {
        when {
            inspectingItem != null -> inspectingItem = null
            selectionMode -> {
                selectionMode = false
                selectedItemIds = emptySet()
            }
        }
    }

    val sortMode = remember(sortModeName) {
        runCatching { OrganizerSortMode.valueOf(sortModeName) }.getOrDefault(OrganizerSortMode.DATE_DESC)
    }
    val viewMode = remember(viewModeName) {
        runCatching { OrganizerViewMode.valueOf(viewModeName) }.getOrDefault(OrganizerViewMode.GRID_COMPACT)
    }

    var didAutoRefreshSaf by rememberSaveable { mutableStateOf(false) }
    val hasSafFolders = remember(folders) { folders.any { !it.isInternal } }
    LaunchedEffect(hasSafFolders) {
        if (hasSafFolders && !didAutoRefreshSaf) {
            didAutoRefreshSaf = true
            onRefreshSafFolders()
        }
    }

    val filteredItems = remember(items, selectedFolderId, selectedTagName, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = items.filter { item ->
            val folderOk = selectedFolderId == null || item.folderId == selectedFolderId
            val tagOk = selectedTagName == null || selectedTagName in item.tags
            val queryOk = q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            folderOk && tagOk && queryOk
        }
        sortOrganizedItems(matched, sortMode)
    }

    val tagColorLookup = remember(tags) {
        tags.associate { it.name to (it.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)) }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text(strings.organizerNewFolderBtn) },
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
                        onCreateInternalFolder(newFolderDraft.ifBlank { "${strings.organizerFoldersWord} ${folders.size + 1}" })
                        newFolderDraft = ""
                        showNewFolderDialog = false
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showNewTagDialog) {
        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            title = { Text(strings.organizerNewTagBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newTagNameDraft,
                        onValueChange = { if (it.length <= 24) newTagNameDraft = it },
                        placeholder = { Text(strings.organizerTagPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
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
                        if (trimmed.isNotEmpty()) {
                            onCreateTag(trimmed, newTagColorHex)
                            if (selectionMode && selectedItemIds.isNotEmpty()) {
                                onToggleTagOnImages(selectedItemIds, trimmed)
                            }
                        }
                        newTagNameDraft = ""
                        showNewTagDialog = false
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTagDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    deletingTagTarget?.let { tag ->
        AlertDialog(
            onDismissRequest = { deletingTagTarget = null },
            title = { Text(tag.name) },
            text = { Text(strings.deleteBtn) },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedTagName == tag.name) selectedTagName = null
                        onDeleteTag(tag.name)
                        deletingTagTarget = null
                    }
                ) {
                    Text(strings.deleteBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTagTarget = null }) {
                    Text(strings.cancelBtn)
                }
            }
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
                                label = { Text(tag.name, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showBatchTagDialog = false
                            newTagNameDraft = ""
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
        val targetInternalId = selectedFolderId?.takeIf { fid ->
            folders.any { it.id == fid && it.isInternal }
        }
        PinterestImportDialog(
            isImporting = isPinterestImporting,
            onDismiss = { showPinterestDialog = false },
            onConfirmImport = { url ->
                onImportPinterestBoard(url, targetInternalId) { ok ->
                    if (ok) showPinterestDialog = false
                }
            }
        )
    }

    pendingDeleteImageIds?.let { targetIds ->
        if (targetIds.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { pendingDeleteImageIds = null },
                title = { Text(strings.organizerDeleteImagesTitle) },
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
                            onDeleteImages(targetIds)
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
                        Text(strings.deleteBtn)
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
        val targetFolder = folders.firstOrNull { it.id == targetFid }
        val folderImgs = remember(items, targetFid) { items.filter { it.folderId == targetFid } }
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

    // Fullscreen image + tags inspector with horizontal swipe between filtered images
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF608090C))
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activePageZoom <= 1.05f,
                key = { page -> pagerList[page].id },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageEntry = pagerList[page]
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

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                    IconButton(onClick = { inspectingItem = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                    }
                }
                Text(
                    text = if (pagerList.size > 1) {
                        "${pagerState.currentPage + 1}/${pagerList.size} · ${liveItem.displayName}"
                    } else {
                        liveItem.displayName
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                        IconButton(onClick = { onSendToCards(listOf(liveItem.uriString)) }) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = strings.sendToCardsBtn, tint = Color.White)
                        }
                    }
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                        IconButton(onClick = { onSendToBoard(listOf(liveItem.uriString)) }) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = strings.sendToBoardBtn, tint = Color.White)
                        }
                    }
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                        IconButton(onClick = { sketchbookPickerUris = listOf(liveItem.uriString) }) {
                            Icon(Icons.Rounded.Book, contentDescription = strings.organizerSendToSketchbookBtn, tint = Color.White)
                        }
                    }
                    val itemFolder = folders.firstOrNull { it.id == liveItem.folderId }
                    if (itemFolder != null) {
                        val isFolderCover = itemFolder.coverUriString == liveItem.uriString
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                            IconButton(
                                onClick = { onSetFolderCover(itemFolder.id, liveItem.uriString) },
                                modifier = Modifier.testTag("organizer_set_folder_cover_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = strings.organizerChooseFolderCoverTitle,
                                    tint = if (isFolderCover) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                        }
                    }
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f)) {
                        IconButton(
                            onClick = { pendingDeleteImageIds = setOf(liveItem.id) },
                            modifier = Modifier.testTag("organizer_inspector_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.organizerDeleteImagesTitle,
                                tint = Color(0xFFFF8A80)
                            )
                        }
                    }
                }
            }

            // Bottom tag toggle strip
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tags.forEach { tag ->
                        val active = tag.name in liveItem.tags
                        val tagColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                        FilterChip(
                            selected = active,
                            onClick = { onToggleTagOnImages(setOf(liveItem.id), tag.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(tagColor)
                                )
                            },
                            label = { Text(tag.name, maxLines = 1, softWrap = false) }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            newTagNameDraft = ""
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
    }

    val folderLookup = remember(folders) { folders.associateBy { it.id } }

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
                onClick = { showNewFolderDialog = true },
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
                Icon(Icons.Rounded.CloudDownload, contentDescription = strings.pinterestImportTitle)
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
    fun SearchBarField() {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.organizerSearchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    @Composable
    fun ViewSortFolderChips(wrapLines: Boolean) {
        @Composable
        fun ChipsContent() {
            Box {
                val activeViewIcon = when (viewMode) {
                    OrganizerViewMode.GRID_COMPACT -> Icons.Rounded.GridView
                    OrganizerViewMode.GRID_LARGE -> Icons.Rounded.ViewAgenda
                    OrganizerViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                    OrganizerViewMode.FOLDERS_AND_IMAGES -> Icons.Rounded.FolderCopy
                }
                val activeViewLabel = when (viewMode) {
                    OrganizerViewMode.GRID_COMPACT -> strings.organizerViewCompact
                    OrganizerViewMode.GRID_LARGE -> strings.organizerViewLarge
                    OrganizerViewMode.LIST -> strings.organizerViewList
                    OrganizerViewMode.FOLDERS_AND_IMAGES -> strings.organizerViewFoldersImages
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
                        Triple(OrganizerViewMode.FOLDERS_AND_IMAGES, strings.organizerViewFoldersImages, Icons.Rounded.FolderCopy)
                    ).forEach { (mode, label, icon) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            trailingIcon = if (viewMode == mode) {
                                { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else null,
                            onClick = {
                                viewModeName = mode.name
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

            FilterChip(
                selected = selectedFolderId == null,
                onClick = { selectedFolderId = null },
                label = { Text(strings.organizerAllFolders, maxLines = 1, softWrap = false) }
            )
            folders.forEach { folder ->
                val isSelected = selectedFolderId == folder.id
                val count = remember(items, folder.id) { items.count { it.folderId == folder.id } }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFolderId = if (isSelected) null else folder.id },
                    leadingIcon = {
                        Icon(
                            imageVector = if (folder.isInternal) Icons.Rounded.Folder else Icons.Rounded.FolderSpecial,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.organizerDeleteFolderDesc,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        selectedFolderId = null
                                        onDeleteFolder(folder.id)
                                    }
                            )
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
        @Composable
        fun TagsContent() {
            FilterChip(
                selected = selectedTagName == null,
                onClick = { selectedTagName = null },
                leadingIcon = { Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(strings.organizerAllTags, maxLines = 1, softWrap = false) }
            )
            tags.forEach { tag ->
                val isSelected = selectedTagName == tag.name
                val dotColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTagName = if (isSelected) null else tag.name },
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
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.deleteBtn,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { deletingTagTarget = tag }
                            )
                        }
                    } else null,
                    label = { Text(tag.name, maxLines = 1, softWrap = false) }
                )
            }
            OutlinedButton(
                onClick = {
                    newTagNameDraft = ""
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

    @Composable
    fun MainContentArea(contentModifier: Modifier) {
        val showFoldersInGrid = viewMode == OrganizerViewMode.FOLDERS_AND_IMAGES && folders.isNotEmpty()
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
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(strings.organizerEmptyTitle, style = MaterialTheme.typography.titleMedium)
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
        } else {
            val gridColumns = when (viewMode) {
                OrganizerViewMode.GRID_COMPACT -> GridCells.Adaptive(minSize = 104.dp)
                OrganizerViewMode.GRID_LARGE -> GridCells.Adaptive(minSize = 164.dp)
                OrganizerViewMode.LIST -> GridCells.Fixed(1)
                OrganizerViewMode.FOLDERS_AND_IMAGES -> GridCells.Adaptive(minSize = 122.dp)
            }
            LazyVerticalGrid(
                columns = gridColumns,
                modifier = contentModifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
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
                    items(folders, key = { "folder_card_${it.id}" }) { folder ->
                        val folderImages = remember(items, folder.id) { items.filter { it.folderId == folder.id } }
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
                                        model = ImageRequest.Builder(context)
                                            .data(Uri.parse(thumbUri))
                                            .size(360)
                                            .precision(Precision.INEXACT)
                                            .build(),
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
                }

                items(filteredItems, key = { it.id }) { item ->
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
                                        model = ImageRequest.Builder(context)
                                            .data(Uri.parse(item.uriString))
                                            .size(280)
                                            .precision(Precision.INEXACT)
                                            .build(),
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

                        OrganizerViewMode.GRID_LARGE -> {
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
                                            .aspectRatio(1.1f)
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(Uri.parse(item.uriString))
                                                .size(560)
                                                .precision(Precision.INEXACT)
                                                .build(),
                                            contentDescription = item.displayName,
                                            contentScale = ContentScale.Crop,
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .combinedClickable(onClick = onItemClick, onLongClick = onItemLongClick)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(Uri.parse(item.uriString))
                                            .size(460)
                                            .precision(Precision.INEXACT)
                                            .build(),
                                        contentDescription = item.displayName,
                                        contentScale = ContentScale.Crop,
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
            }
        }
    }

    @Composable
    fun SelectionBatchBar() {
        AnimatedVisibility(visible = selectionMode && selectedItemIds.isNotEmpty()) {
            val chosenUris = remember(items, selectedItemIds) {
                items.filter { it.id in selectedItemIds }.map { it.uriString }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        text = "${selectedItemIds.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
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
                            text = "${folders.size} ${strings.organizerFoldersWord} · ${items.size} ${strings.organizerImagesWord}",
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
                                text = "${folders.size} ${strings.organizerFoldersWord} · ${items.size} ${strings.organizerImagesWord}",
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
                                text = "${folders.size} ${strings.organizerFoldersWord} · ${items.size} ${strings.organizerImagesWord}",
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
