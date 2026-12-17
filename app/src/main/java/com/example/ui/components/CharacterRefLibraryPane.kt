package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.CharacterRefItem
import com.example.model.CharacterRefLibrary
import com.example.model.CharacterRefTag
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.StudioUnifiedPalette
import com.example.model.toComposeColorOrNull

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterMiniRefLibraryPanel(
    characterId: String,
    characterName: String,
    library: CharacterRefLibrary?,
    organizerFolders: List<OrganizerFolder>,
    organizerItems: List<OrganizedImageItem>,
    onCreateTag: (String, String?) -> Unit,
    onDeleteTag: (String) -> Unit,
    onAddPhotosFromUris: (List<Uri>, List<String>) -> Unit,
    onAddFromOrganizerItems: (List<OrganizedImageItem>, List<String>) -> Unit,
    onToggleItemTag: (String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    allowMetaCustomize: Boolean = false,
    onUpdateMeta: (String?, String) -> Unit = { _, _ -> },
    minCellSize: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current

    val tags = library?.tags.orEmpty()
    val items = library?.items.orEmpty()
    val accentColor = library?.customAccentHex?.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary

    var selectedTagIds by remember(characterId) { mutableStateOf<Set<String>>(emptySet()) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagDraft by remember { mutableStateOf("") }
    var newTagColorHex by remember { mutableStateOf(StudioUnifiedPalette.colors30[2]) }
    var showAddSourceDialog by remember { mutableStateOf(false) }
    var showOrganizerPickerDialog by remember { mutableStateOf(false) }
    var inspectingItem by remember { mutableStateOf<CharacterRefItem?>(null) }
    var pendingDeleteTag by remember { mutableStateOf<CharacterRefTag?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<CharacterRefItem?>(null) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val activeValidTagIds = remember(selectedTagIds, tags) {
        val known = tags.map { it.id }.toSet()
        selectedTagIds.filter { it in known }.toSet()
    }

    val multiPickLimit = remember { safeMultiPhotoPickLimit() }
    val devicePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = multiPickLimit)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPhotosFromUris(uris, activeValidTagIds.toList())
        }
    }

    val filteredItems = remember(items, activeValidTagIds) {
        val base = if (activeValidTagIds.isEmpty()) items else items.filter { item ->
            activeValidTagIds.any { it in item.tagIds }
        }
        base.distinctBy { it.id }
    }
    val tagLookup = remember(tags) { tags.associateBy { it.id } }

    if (showNewTagDialog) {
        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            title = { Text(strings.charactersRefNewTagTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTagDraft,
                        onValueChange = { if (it.length <= 24) newTagDraft = it },
                        placeholder = { Text(strings.organizerTagPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("char_ref_new_tag_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioUnifiedPalette.colors30.forEach { hex ->
                            val isSelected = newTagColorHex.equals(hex, ignoreCase = true)
                            val col = hex.toComposeColorOrNull() ?: Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { newTagColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newTagDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateTag(trimmed, newTagColorHex)
                        }
                        newTagDraft = ""
                        showNewTagDialog = false
                    },
                    modifier = Modifier.testTag("char_ref_create_tag_confirm")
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

    pendingDeleteTag?.let { targetTag ->
        ConfirmDeleteDialog(
            title = targetTag.name,
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                selectedTagIds = selectedTagIds - targetTag.id
                onDeleteTag(targetTag.id)
                pendingDeleteTag = null
            },
            onDismiss = { pendingDeleteTag = null }
        )
    }

    pendingDeleteItem?.let { targetItem ->
        ConfirmDeleteDialog(
            title = targetItem.displayName.ifBlank { strings.charactersRefLibModeBtn },
            message = strings.confirmDeleteGenericMsg,
            onConfirm = {
                if (inspectingItem?.id == targetItem.id) inspectingItem = null
                onDeleteItem(targetItem.id)
                pendingDeleteItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    if (showAddSourceDialog) {
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            title = { Text(strings.charactersRefLibModeBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showAddSourceDialog = false
                            devicePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("char_ref_add_from_device_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.charactersRefAddFromDevice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            showAddSourceDialog = false
                            showOrganizerPickerDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("char_ref_add_from_folders_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.charactersRefAddFromFolders, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddSourceDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showOrganizerPickerDialog) {
        OrganizerImagesPickerDialog(
            folders = organizerFolders.filterNot { it.isTrashed },
            items = organizerItems.filterNot { it.isTrashed },
            onConfirmPick = { picked ->
                showOrganizerPickerDialog = false
                if (picked.isNotEmpty()) {
                    onAddFromOrganizerItems(picked, activeValidTagIds.toList())
                }
            },
            onDismiss = { showOrganizerPickerDialog = false }
        )
    }

    if (showCustomizeDialog && allowMetaCustomize) {
        var noteDraft by remember(characterId) { mutableStateOf(library?.note.orEmpty()) }
        var accentDraft by remember(characterId) { mutableStateOf(library?.customAccentHex) }
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text(characterName.ifBlank { strings.tabCharacters }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { if (it.length <= 240) noteDraft = it },
                        label = { Text(strings.charactersDescPlaceholder) },
                        maxLines = 3,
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
                            val isSelected = accentDraft.equals(hex, ignoreCase = true)
                            val col = hex.toComposeColorOrNull() ?: Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { accentDraft = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMeta(accentDraft, noteDraft.trim())
                    showCustomizeDialog = false
                }) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    inspectingItem?.let { currentInspect ->
        val liveInspect = items.firstOrNull { it.id == currentInspect.id }
        if (liveInspect != null) {
            StudioOverlayPortal(
                key = "char_ref_inspector_${characterId}",
                visible = true,
                onDismiss = { inspectingItem = null }
            ) {
                BackHandler { inspectingItem = null }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF608090C))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(Uri.parse(liveInspect.uriString))
                            .size(1600)
                            .precision(Precision.INEXACT)
                            .memoryCacheKey("char_ref_full_${liveInspect.uriString}_1600")
                            .placeholderMemoryCacheKey("char_ref_320_${liveInspect.uriString}")
                            .crossfade(false)
                            .build(),
                        contentDescription = liveInspect.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 64.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                            IconButton(
                                onClick = { inspectingItem = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                            }
                        }
                        Text(
                            text = liveInspect.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                            IconButton(
                                onClick = { pendingDeleteItem = liveInspect },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("char_ref_inspector_delete")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, tint = Color(0xFFFF8A80))
                            }
                        }
                    }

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
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tags.forEach { tag ->
                                val hasTag = tag.id in liveInspect.tagIds
                                val tagColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFFE85D4A)
                                FilterChip(
                                    selected = hasTag,
                                    onClick = { onToggleItemTag(liveInspect.id, tag.id) },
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
                    }
                }
            }
        } else {
            inspectingItem = null
        }
    }

    Surface(
        modifier = modifier.testTag("character_mini_ref_library_panel"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Optional custom header bar inside Folders Explorer character view
            if (allowMetaCustomize) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = characterName.ifBlank { strings.tabCharacters },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { showCustomizeDialog = true },
                        modifier = Modifier.testTag("char_ref_customize_meta_button")
                    ) {
                        Text(strings.organizerRenameBtn, maxLines = 1)
                    }
                }
                if (!library?.note.isNullOrBlank()) {
                    Text(
                        text = library?.note.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tag chip strip + Clear filters + "+ Tag" button + "+" Add Ref button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tags.forEach { tag ->
                    val isSelected = tag.id in activeValidTagIds
                    val dotColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFFE85D4A)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedTagIds = if (isSelected) selectedTagIds - tag.id else selectedTagIds + tag.id
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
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
                                        .size(14.dp)
                                        .clickable { pendingDeleteTag = tag }
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.testTag("char_ref_tag_chip_${tag.name}")
                    )
                }

                if (activeValidTagIds.isNotEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = { selectedTagIds = emptySet() },
                        leadingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = {
                            Text(
                                text = strings.organizerClearTagsBtn,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("char_ref_clear_tags_button")
                    )
                }

                OutlinedButton(
                    onClick = {
                        newTagDraft = ""
                        showNewTagDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("char_ref_add_tag_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.charactersRefAddTagBtn, maxLines = 1, softWrap = false)
                }

                FilledIconButtonCompat(
                    onClick = { showAddSourceDialog = true },
                    accentColor = accentColor,
                    contentDescription = strings.charactersRefAddFromDevice,
                    modifier = Modifier.testTag("char_ref_add_image_button")
                )
            }

            if (filteredItems.isEmpty()) {
                val filteredEmpty = items.isNotEmpty() && activeValidTagIds.isNotEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clickable {
                            if (filteredEmpty) selectedTagIds = emptySet() else showAddSourceDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = null,
                            tint = accentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = if (filteredEmpty) strings.charactersRefNoMatchTitle else strings.charactersRefEmptyTitle,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center
                        )
                        if (filteredEmpty) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { selectedTagIds = emptySet() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("char_ref_empty_clear_filters")
                                ) {
                                    Text(strings.organizerClearTagsBtn, maxLines = 1, softWrap = false)
                                }
                                FilledTonalButton(
                                    onClick = { showAddSourceDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.charactersRefAddFromDevice, maxLines = 1, softWrap = false)
                                }
                            }
                        } else {
                            Text(
                                text = strings.charactersRefEmptyDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCellSize),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredItems, key = { it.id }, contentType = { "char_ref_item" }) { item ->
                        var showQuickTagMenu by remember(item.id) { mutableStateOf(false) }
                        Surface(
                            onClick = { inspectingItem = item },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .testTag("char_ref_item_${item.id}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = remember(item.uriString) {
                                        ImageRequest.Builder(context)
                                            .data(Uri.parse(item.uriString))
                                            .size(320)
                                            .precision(Precision.INEXACT)
                                            .memoryCacheKey("char_ref_320_${item.uriString}")
                                            .crossfade(false)
                                            .build()
                                    },
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (tags.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                    ) {
                                        Surface(
                                            onClick = { showQuickTagMenu = true },
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.58f),
                                            modifier = Modifier
                                                .size(22.dp)
                                                .testTag("char_ref_item_tag_menu_${item.id}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Sell,
                                                    contentDescription = strings.charactersRefAssignTagDesc,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showQuickTagMenu,
                                            onDismissRequest = { showQuickTagMenu = false }
                                        ) {
                                            tags.forEach { tag ->
                                                val assigned = tag.id in item.tagIds
                                                val dotCol = tag.colorHex.toComposeColorOrNull() ?: accentColor
                                                DropdownMenuItem(
                                                    text = { Text(tag.name) },
                                                    leadingIcon = {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(dotCol)
                                                        )
                                                    },
                                                    trailingIcon = if (assigned) {
                                                        {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    } else null,
                                                    onClick = {
                                                        onToggleItemTag(item.id, tag.id)
                                                    },
                                                    modifier = Modifier.testTag("char_ref_quick_tag_${item.id}_${tag.name}")
                                                )
                                            }
                                        }
                                    }
                                }
                                if (item.tagIds.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        item.tagIds.take(4).forEach { tid ->
                                            val dotCol = tagLookup[tid]?.colorHex?.toComposeColorOrNull()
                                            if (dotCol != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotCol)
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
private fun FilledIconButtonCompat(
    onClick: () -> Unit,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accentColor,
        modifier = modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OrganizerImagesPickerDialog(
    folders: List<OrganizerFolder>,
    items: List<OrganizedImageItem>,
    onConfirmPick: (List<OrganizedImageItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    var activeFolderId by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val visibleItems = remember(items, activeFolderId) {
        if (activeFolderId == null) items else items.filter { it.folderId == activeFolderId }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.charactersRefAddFromFolders) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = activeFolderId == null,
                        onClick = { activeFolderId = null },
                        label = { Text(strings.organizerAllFolders, maxLines = 1, softWrap = false) }
                    )
                    folders.forEach { folder ->
                        FilterChip(
                            selected = activeFolderId == folder.id,
                            onClick = { activeFolderId = folder.id },
                            label = { Text(folder.name, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                if (visibleItems.isEmpty()) {
                    Text(
                        text = strings.organizerEmptyDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(visibleItems, key = { "pick_${it.id}" }) { img ->
                            val isSelected = img.id in selectedIds
                            Surface(
                                onClick = {
                                    selectedIds = if (isSelected) selectedIds - img.id else selectedIds + img.id
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.aspectRatio(1f)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(Uri.parse(img.uriString))
                                            .size(260)
                                            .precision(Precision.INEXACT)
                                            .build(),
                                        contentDescription = img.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmPick(items.filter { it.id in selectedIds })
                },
                enabled = selectedIds.isNotEmpty()
            ) {
                Text(
                    if (selectedIds.isEmpty()) strings.saveBtn
                    else "${strings.saveBtn} (${selectedIds.size})"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}
