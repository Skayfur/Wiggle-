package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.model.CharacterRefLibrary
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerTag
import com.example.model.toComposeColorOrNull
import com.example.model.wouldFolderCreateCycle
import com.example.model.wouldTagCreateCycle

sealed interface OrganizerExplorerDestination {
    data object All : OrganizerExplorerDestination
    data object Trash : OrganizerExplorerDestination
    data class Folder(val folderId: String) : OrganizerExplorerDestination
    data class Tag(val tagName: String) : OrganizerExplorerDestination
    data class CharacterLib(val characterId: String) : OrganizerExplorerDestination
    data class AppLibraries(val category: AppLibraryCategory? = null) : OrganizerExplorerDestination
}

@Composable
fun OrganizerExplorerSidebar(
    destination: OrganizerExplorerDestination,
    folders: List<OrganizerFolder>,
    tags: List<OrganizerTag>,
    items: List<OrganizedImageItem>,
    characterLibraries: List<CharacterRefLibrary>,
    onSelectDestination: (OrganizerExplorerDestination) -> Unit,
    onCreateSubfolder: (parentFolderId: String?) -> Unit,
    onRenameFolder: (OrganizerFolder) -> Unit,
    onDuplicateFolder: (OrganizerFolder) -> Unit = {},
    onMoveFolder: (OrganizerFolder) -> Unit,
    onSetFolderCover: (OrganizerFolder) -> Unit,
    onTrashFolder: (OrganizerFolder) -> Unit,
    onRestoreFolder: (OrganizerFolder) -> Unit,
    onDeleteFolderPermanent: (OrganizerFolder) -> Unit,
    onCreateTag: (parentTagName: String?) -> Unit,
    onRenameTag: (OrganizerTag) -> Unit,
    onReparentTag: (OrganizerTag) -> Unit,
    onDeleteTag: (OrganizerTag) -> Unit,
    selectedTagNames: Set<String> = emptySet(),
    onToggleFilterTag: ((String) -> Unit)? = null,
    onClearFilterTags: () -> Unit = {},
    onSetTagGroup: (OrganizerTag) -> Unit = {},
    onRenameTagGroup: (String) -> Unit = {},
    appLibraryCounts: Map<AppLibraryCategory, Int> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current

    val activeFolders = remember(folders) { folders.filterNot { it.isTrashed } }
    val trashedFolders = remember(folders) { folders.filter { it.isTrashed } }
    val activeItems = remember(items) { items.filterNot { it.isTrashed } }
    val trashedCount = remember(items, trashedFolders) {
        items.count { it.isTrashed } + trashedFolders.size
    }

    var expandTagsSection by remember { mutableStateOf(true) }
    var expandFoldersSection by remember { mutableStateOf(true) }
    var expandCharactersSection by remember { mutableStateOf(true) }
    var expandLibrariesSection by remember { mutableStateOf(true) }
    var collapsedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var collapsedTagNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var collapsedGroupNames by remember { mutableStateOf<Set<String>>(emptySet()) }

    val activeFolderIds = remember(activeFolders) { activeFolders.map { it.id }.toSet() }
    val rootFolders = remember(activeFolders, activeFolderIds) {
        activeFolders.filter { it.parentFolderId == null || it.parentFolderId !in activeFolderIds }
    }
    val foldersByParent = remember(activeFolders) {
        activeFolders.groupBy { it.parentFolderId }
    }

    val tagNamesLower = remember(tags) { tags.map { it.name.lowercase() }.toSet() }
    val rootTags = remember(tags, tagNamesLower) {
        tags.filter { it.parentTagName.isNullOrBlank() || it.parentTagName!!.lowercase() !in tagNamesLower }
    }
    val tagsByParentLower = remember(tags) {
        tags.groupBy { it.parentTagName?.lowercase() }
    }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .testTag("organizer_explorer_sidebar"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // All content row
            SidebarNavRow(
                icon = Icons.Rounded.Collections,
                label = strings.organizerAllContent,
                count = activeItems.size,
                selected = destination is OrganizerExplorerDestination.All,
                onClick = { onSelectDestination(OrganizerExplorerDestination.All) },
                modifier = Modifier.testTag("explorer_nav_all")
            )

            // Trash row
            SidebarNavRow(
                icon = Icons.Rounded.DeleteOutline,
                label = strings.organizerTrash,
                count = trashedCount,
                selected = destination is OrganizerExplorerDestination.Trash,
                accentTint = if (trashedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { onSelectDestination(OrganizerExplorerDestination.Trash) },
                modifier = Modifier.testTag("explorer_nav_trash")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Tag Hierarchies Section
            SidebarSectionHeader(
                icon = Icons.Rounded.AccountTree,
                title = strings.organizerTagHierarchies,
                expanded = expandTagsSection,
                onToggleExpand = { expandTagsSection = !expandTagsSection },
                onAdd = { onCreateTag(null) },
                addDescription = strings.organizerNewTagBtn
            )

            if (expandTagsSection) {
                if (selectedTagNames.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onClearFilterTags() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("explorer_clear_tags_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = strings.organizerClearTagsBtn,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${strings.organizerClearTagsBtn} (${selectedTagNames.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val groupedRoots = remember(rootTags) {
                    rootTags.groupBy { it.groupName?.trim()?.takeIf { g -> g.isNotEmpty() } }
                }
                val namedGroupKeys = remember(groupedRoots) {
                    groupedRoots.keys.filterNotNull().sorted()
                }
                val ungroupedRoots = remember(groupedRoots) {
                    groupedRoots[null].orEmpty()
                }

                namedGroupKeys.forEach { groupName ->
                    val groupTags = groupedRoots[groupName].orEmpty()
                    val isGroupCollapsed = groupName in collapsedGroupNames
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                collapsedGroupNames = if (isGroupCollapsed) {
                                    collapsedGroupNames - groupName
                                } else {
                                    collapsedGroupNames + groupName
                                }
                            }
                            .padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isGroupCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Workspaces,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = groupName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRenameTagGroup(groupName) },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.organizerRenameGroupBtn,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (!isGroupCollapsed) {
                        groupTags.forEach { rootTag ->
                            ExplorerTagBranch(
                                tag = rootTag,
                                depth = 1,
                                tagsByParentLower = tagsByParentLower,
                                collapsedTagNames = collapsedTagNames,
                                activeItems = activeItems,
                                destination = destination,
                                selectedTagNames = selectedTagNames,
                                onToggleCollapse = { key ->
                                    collapsedTagNames = if (key in collapsedTagNames) collapsedTagNames - key else collapsedTagNames + key
                                },
                                onSelectDestination = onSelectDestination,
                                onToggleFilterTag = onToggleFilterTag,
                                onCreateTag = onCreateTag,
                                onRenameTag = onRenameTag,
                                onReparentTag = onReparentTag,
                                onSetTagGroup = onSetTagGroup,
                                onDeleteTag = onDeleteTag
                            )
                        }
                    }
                }

                if (namedGroupKeys.isNotEmpty() && ungroupedRoots.isNotEmpty()) {
                    Text(
                        text = strings.organizerUngroupedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }

                ungroupedRoots.forEach { rootTag ->
                    ExplorerTagBranch(
                        tag = rootTag,
                        depth = 0,
                        tagsByParentLower = tagsByParentLower,
                        collapsedTagNames = collapsedTagNames,
                        activeItems = activeItems,
                        destination = destination,
                        selectedTagNames = selectedTagNames,
                        onToggleCollapse = { key ->
                            collapsedTagNames = if (key in collapsedTagNames) collapsedTagNames - key else collapsedTagNames + key
                        },
                        onSelectDestination = onSelectDestination,
                        onToggleFilterTag = onToggleFilterTag,
                        onCreateTag = onCreateTag,
                        onRenameTag = onRenameTag,
                        onReparentTag = onReparentTag,
                        onSetTagGroup = onSetTagGroup,
                        onDeleteTag = onDeleteTag
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Nested Folders Tree Section
            SidebarSectionHeader(
                icon = Icons.Rounded.Folder,
                title = strings.organizerFoldersWord,
                expanded = expandFoldersSection,
                onToggleExpand = { expandFoldersSection = !expandFoldersSection },
                onAdd = { onCreateSubfolder(null) },
                addDescription = strings.organizerNewFolderBtn
            )

            if (expandFoldersSection) {
                rootFolders.forEach { rootFolder ->
                    ExplorerFolderBranch(
                        folder = rootFolder,
                        depth = 0,
                        foldersByParent = foldersByParent,
                        collapsedFolderIds = collapsedFolderIds,
                        activeItems = activeItems,
                        destination = destination,
                        onToggleCollapse = { fid ->
                            collapsedFolderIds = if (fid in collapsedFolderIds) collapsedFolderIds - fid else collapsedFolderIds + fid
                        },
                        onSelectDestination = onSelectDestination,
                        onCreateSubfolder = onCreateSubfolder,
                        onRenameFolder = onRenameFolder,
                        onDuplicateFolder = onDuplicateFolder,
                        onMoveFolder = onMoveFolder,
                        onSetFolderCover = onSetFolderCover,
                        onTrashFolder = onTrashFolder
                    )
                }

                if (destination is OrganizerExplorerDestination.Trash && trashedFolders.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "${strings.organizerTrash} · ${strings.organizerFoldersWord}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    trashedFolders.forEach { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRestoreFolder(folder) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = strings.organizerRestoreBtn, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDeleteFolderPermanent(folder) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.organizerDeleteForeverBtn, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            if (characterLibraries.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SidebarSectionHeader(
                    icon = Icons.Rounded.Person,
                    title = strings.organizerCharactersSection,
                    expanded = expandCharactersSection,
                    onToggleExpand = { expandCharactersSection = !expandCharactersSection },
                    onAdd = null,
                    addDescription = null
                )

                if (expandCharactersSection) {
                    characterLibraries.forEach { lib ->
                        val isSelected = destination is OrganizerExplorerDestination.CharacterLib &&
                            destination.characterId == lib.characterId
                        val accentCol = lib.customAccentHex?.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectDestination(OrganizerExplorerDestination.CharacterLib(lib.characterId)) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("explorer_character_${lib.characterId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(accentCol)
                            )
                            Text(
                                text = lib.characterName.ifBlank { strings.tabCharacters },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${lib.items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            SidebarSectionHeader(
                icon = Icons.Rounded.CollectionsBookmark,
                title = strings.organizerAppLibrariesTitle,
                expanded = expandLibrariesSection,
                onToggleExpand = { expandLibrariesSection = !expandLibrariesSection },
                onAdd = null,
                addDescription = null
            )

            if (expandLibrariesSection) {
                val totalLibsCount = appLibraryCounts.values.sum()
                SidebarNavRow(
                    icon = Icons.Rounded.CollectionsBookmark,
                    label = strings.organizerAllContent,
                    count = totalLibsCount,
                    selected = destination is OrganizerExplorerDestination.AppLibraries && destination.category == null,
                    onClick = { onSelectDestination(OrganizerExplorerDestination.AppLibraries(null)) },
                    modifier = Modifier.testTag("explorer_library_all")
                )
                AppLibraryCategory.entries.forEach { cat ->
                    val isSelected = destination is OrganizerExplorerDestination.AppLibraries && destination.category == cat
                    SidebarNavRow(
                        icon = cat.icon(),
                        label = cat.localizedTitle(strings),
                        count = appLibraryCounts[cat] ?: 0,
                        selected = isSelected,
                        onClick = { onSelectDestination(OrganizerExplorerDestination.AppLibraries(cat)) },
                        modifier = Modifier.testTag("explorer_library_${cat.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ExplorerTagBranch(
    tag: OrganizerTag,
    depth: Int,
    tagsByParentLower: Map<String?, List<OrganizerTag>>,
    collapsedTagNames: Set<String>,
    activeItems: List<OrganizedImageItem>,
    destination: OrganizerExplorerDestination,
    selectedTagNames: Set<String>,
    onToggleCollapse: (String) -> Unit,
    onSelectDestination: (OrganizerExplorerDestination) -> Unit,
    onToggleFilterTag: ((String) -> Unit)?,
    onCreateTag: (String?) -> Unit,
    onRenameTag: (OrganizerTag) -> Unit,
    onReparentTag: (OrganizerTag) -> Unit,
    onSetTagGroup: (OrganizerTag) -> Unit,
    onDeleteTag: (OrganizerTag) -> Unit
) {
    val strings = LocalStudioStrings.current
    val children = tagsByParentLower[tag.name.lowercase()].orEmpty()
    val isCollapsed = tag.name.lowercase() in collapsedTagNames
    val count = activeItems.count { it.tags.any { t -> t.equals(tag.name, ignoreCase = true) } }
    val dotColor = tag.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
    val isSelectedInMulti = selectedTagNames.any { it.equals(tag.name, ignoreCase = true) }
    val isSelected = isSelectedInMulti ||
        (destination is OrganizerExplorerDestination.Tag && destination.tagName.equals(tag.name, ignoreCase = true))
    var menuExpanded by remember(tag.id) { mutableStateOf(false) }

    key("tag_${tag.id}_${tag.name}_$depth") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else Color.Transparent
                )
                .clickable {
                    if (onToggleFilterTag != null) {
                        onToggleFilterTag(tag.name)
                    } else {
                        onSelectDestination(OrganizerExplorerDestination.Tag(tag.name))
                    }
                }
                .padding(start = (6 + depth * 14).dp, end = 2.dp, top = 5.dp, bottom = 5.dp)
                .testTag("explorer_tag_${tag.name}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (children.isNotEmpty()) {
                IconButton(
                    onClick = { onToggleCollapse(tag.name.lowercase()) },
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(18.dp))
            }

            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = tag.localizedName(strings),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSelectedInMulti) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = tag.name,
                        modifier = Modifier.size(15.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.organizerNewTagBtn) },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCreateTag(tag.name)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.organizerRenameBtn) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRenameTag(tag)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.organizerParentTagLabel) },
                        leadingIcon = { Icon(Icons.Rounded.AccountTree, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onReparentTag(tag)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.organizerTagGroupLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Workspaces, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSetTagGroup(tag)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.deleteBtn, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDeleteTag(tag)
                        }
                    )
                }
            }
        }

        if (!isCollapsed && depth < 4) {
            children.forEach { child ->
                ExplorerTagBranch(
                    tag = child,
                    depth = depth + 1,
                    tagsByParentLower = tagsByParentLower,
                    collapsedTagNames = collapsedTagNames,
                    activeItems = activeItems,
                    destination = destination,
                    selectedTagNames = selectedTagNames,
                    onToggleCollapse = onToggleCollapse,
                    onSelectDestination = onSelectDestination,
                    onToggleFilterTag = onToggleFilterTag,
                    onCreateTag = onCreateTag,
                    onRenameTag = onRenameTag,
                    onReparentTag = onReparentTag,
                    onSetTagGroup = onSetTagGroup,
                    onDeleteTag = onDeleteTag
                )
            }
        }
    }
}

@Composable
private fun ExplorerFolderBranch(
    folder: OrganizerFolder,
    depth: Int,
    foldersByParent: Map<String?, List<OrganizerFolder>>,
    collapsedFolderIds: Set<String>,
    activeItems: List<OrganizedImageItem>,
    destination: OrganizerExplorerDestination,
    onToggleCollapse: (String) -> Unit,
    onSelectDestination: (OrganizerExplorerDestination) -> Unit,
    onCreateSubfolder: (String?) -> Unit,
    onRenameFolder: (OrganizerFolder) -> Unit,
    onDuplicateFolder: (OrganizerFolder) -> Unit = {},
    onMoveFolder: (OrganizerFolder) -> Unit,
    onSetFolderCover: (OrganizerFolder) -> Unit,
    onTrashFolder: (OrganizerFolder) -> Unit
) {
    val strings = LocalStudioStrings.current
    val children = foldersByParent[folder.id].orEmpty()
    val isCollapsed = folder.id in collapsedFolderIds
    val count = activeItems.count { it.folderId == folder.id }
    val isSelected = destination is OrganizerExplorerDestination.Folder && destination.folderId == folder.id
    var menuExpanded by remember(folder.id) { mutableStateOf(false) }

    key("folder_${folder.id}_$depth") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else Color.Transparent
                )
                .clickable { onSelectDestination(OrganizerExplorerDestination.Folder(folder.id)) }
                .padding(start = (6 + depth * 14).dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (children.isNotEmpty()) {
                IconButton(
                    onClick = { onToggleCollapse(folder.id) },
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(18.dp))
            }

            Icon(
                imageVector = if (folder.isInternal) Icons.Rounded.Folder else Icons.Rounded.FolderSpecial,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = folder.name,
                        modifier = Modifier.size(15.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (folder.isInternal) {
                        DropdownMenuItem(
                            text = { Text(strings.organizerNewSubfolderBtn) },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCreateSubfolder(folder.id)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.organizerRenameBtn) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRenameFolder(folder)
                        }
                    )
                    if (folder.isInternal) {
                        DropdownMenuItem(
                            text = { Text(strings.duplicateLabel) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicateFolder(folder)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.organizerMoveBtn) },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onMoveFolder(folder)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.organizerChooseFolderCoverTitle) },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSetFolderCover(folder)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.organizerTrash, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onTrashFolder(folder)
                        }
                    )
                }
            }
        }

        if (!isCollapsed && depth < 5) {
            children.forEach { child ->
                ExplorerFolderBranch(
                    folder = child,
                    depth = depth + 1,
                    foldersByParent = foldersByParent,
                    collapsedFolderIds = collapsedFolderIds,
                    activeItems = activeItems,
                    destination = destination,
                    onToggleCollapse = onToggleCollapse,
                    onSelectDestination = onSelectDestination,
                    onCreateSubfolder = onCreateSubfolder,
                    onRenameFolder = onRenameFolder,
                    onDuplicateFolder = onDuplicateFolder,
                    onMoveFolder = onMoveFolder,
                    onSetFolderCover = onSetFolderCover,
                    onTrashFolder = onTrashFolder
                )
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    accentTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val contentTint = accentTint ?: if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SidebarSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAdd: (() -> Unit)?,
    addDescription: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onAdd != null) {
            IconButton(
                onClick = onAdd,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = addDescription,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun OrganizerRenameDialog(
    title: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var draft by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 64) draft = it },
                label = { Text(strings.nameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("organizer_rename_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) onConfirm(clean)
                    onDismiss()
                },
                enabled = draft.trim().isNotEmpty(),
                modifier = Modifier.testTag("organizer_rename_confirm")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
fun OrganizerFolderTargetDialog(
    title: String,
    folders: List<OrganizerFolder>,
    allowRoot: Boolean,
    movingFolderId: String? = null,
    onSelectFolder: (targetFolderId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val activeInternal = remember(folders, movingFolderId) {
        folders.filter {
            !it.isTrashed && it.isInternal &&
                (movingFolderId == null || !wouldFolderCreateCycle(folders, movingFolderId, it.id))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (allowRoot) {
                    OutlinedButton(
                        onClick = {
                            onSelectFolder(null)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.organizerRootLabel, maxLines = 1)
                    }
                }
                if (activeInternal.isEmpty() && !allowRoot) {
                    Text(
                        text = strings.organizerEmptyDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activeInternal.forEach { folder ->
                        OutlinedButton(
                            onClick = {
                                onSelectFolder(folder.id)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = folder.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
fun OrganizerTagReparentDialog(
    targetTag: OrganizerTag,
    allTags: List<OrganizerTag>,
    onSelectParent: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val candidates = remember(allTags, targetTag) {
        allTags.filter { candidate ->
            !wouldTagCreateCycle(allTags, targetTag.name, candidate.name)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.organizerParentTagLabel} · ${targetTag.localizedName(strings)}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSelectParent(null)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.organizerRootLabel)
                }
                candidates.forEach { candidate ->
                    val dotColor = candidate.colorHex.toComposeColorOrNull() ?: Color(0xFF38A3D1)
                    OutlinedButton(
                        onClick = {
                            onSelectParent(candidate.name)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = candidate.localizedName(strings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrganizerTagGroupDialog(
    targetTag: OrganizerTag,
    existingGroups: List<String>,
    onSelectGroup: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var draft by remember(targetTag.id, targetTag.groupName) {
        mutableStateOf(targetTag.groupName.orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.organizerTagGroupLabel} · ${targetTag.localizedName(strings)}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 40) draft = it },
                    placeholder = { Text(strings.organizerNewGroupHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("organizer_tag_group_input")
                )
                if (existingGroups.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = draft.trim().isEmpty(),
                            onClick = { draft = "" },
                            label = { Text(strings.organizerUngroupedLabel, maxLines = 1, softWrap = false) }
                        )
                        existingGroups.forEach { grp ->
                            FilterChip(
                                selected = draft.trim().equals(grp, ignoreCase = true),
                                onClick = { draft = grp },
                                label = { Text(grp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = draft.trim().takeIf { it.isNotEmpty() }
                    onSelectGroup(clean)
                    onDismiss()
                },
                modifier = Modifier.testTag("organizer_tag_group_confirm")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

