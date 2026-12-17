package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalStudioStrings

data class PickerFontEntry(
    val key: String,
    val displayName: String,
    val fontFamily: FontFamily,
    val isImported: Boolean = false,
    val deleteId: String? = null
)

/**
 * Roomy, compact, landscape-adaptive font picker rendered inside [StudioOverlayPortal]
 * so it respects system edge-to-edge safe drawing insets and supports grid/list + search.
 */
@Composable
fun AdaptiveFontPickerOverlay(
    overlayKey: String,
    title: String,
    selectedFontKey: String,
    previewText: String,
    entries: List<PickerFontEntry>,
    onSelectFont: (String) -> Unit,
    onOpenGoogleFonts: () -> Unit,
    onImportLocalFont: () -> Unit,
    onDeleteImportedFont: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var searchQuery by rememberSaveable(overlayKey) { mutableStateOf("") }
    var isGridView by rememberSaveable(overlayKey) { mutableStateOf(true) }
    var pendingDeleteFontId by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(entries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            entries
        } else {
            entries.filter { it.displayName.contains(q, ignoreCase = true) }
        }
    }

    val samplePreview = remember(previewText) {
        previewText.trim().lineSequence().firstOrNull()?.take(20)?.ifBlank { null } ?: "Aa Bb 123"
    }

    StudioOverlayPortal(
        key = overlayKey,
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
                val isWide = maxWidth >= 600.dp
                val sheetMaxWidth = if (isCompactLandscape || isWide) 920.dp else 600.dp
                val sheetHeightFraction = if (isCompactLandscape) 0.94f else 0.84f
                val tileMinSize = if (isCompactLandscape) 132.dp else 138.dp

                Surface(
                    shape = RoundedCornerShape(if (isCompactLandscape) 16.dp else 20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = sheetMaxWidth)
                        .fillMaxHeight(sheetHeightFraction)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("${overlayKey}_dialog")
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header Row (compact, inline search on wide landscape screens)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = if (isCompactLandscape) 2.dp else 4.dp, bottom = if (isCompactLandscape) 2.dp else 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isCompactLandscape) 14.sp else 16.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (isCompactLandscape) Modifier.widthIn(max = 180.dp) else Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = "${filteredEntries.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (isCompactLandscape) {
                                CompactFontSearchPill(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = "${strings.typographiesTitle}…",
                                    clearDescription = strings.closeBtn,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .height(34.dp)
                                        .testTag("${overlayKey}_search")
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isGridView = !isGridView },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("${overlayKey}_layout_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                        contentDescription = if (isGridView) strings.fontViewListDesc else strings.fontViewGridDesc,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onOpenGoogleFonts,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("open_google_fonts_browser")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = strings.googleFontsTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onImportLocalFont,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("${overlayKey}_import_local")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FileUpload,
                                        contentDescription = strings.importShortBtn,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("${overlayKey}_close")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.closeBtn,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (!isCompactLandscape) {
                            CompactFontSearchPill(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = "${strings.typographiesTitle}…",
                                clearDescription = strings.closeBtn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                                    .height(36.dp)
                                    .testTag("${overlayKey}_search")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        if (filteredEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (isGridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = tileMinSize),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(if (isCompactLandscape) 8.dp else 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                gridItems(filteredEntries, key = { it.key }) { entry ->
                                    val selected = entry.key == selectedFontKey
                                    CompactFontGridTile(
                                        entry = entry,
                                        previewText = samplePreview,
                                        selected = selected,
                                        compact = isCompactLandscape,
                                        deleteDescription = strings.deleteBtn,
                                        selectedDescription = strings.selectedBadge,
                                        onClick = { onSelectFont(entry.key) },
                                        onDelete = entry.deleteId?.let { id ->
                                            onDeleteImportedFont?.let { { pendingDeleteFontId = id } }
                                        }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(if (isCompactLandscape) 8.dp else 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(filteredEntries, key = { it.key }) { entry ->
                                    val selected = entry.key == selectedFontKey
                                    CompactFontListRow(
                                        entry = entry,
                                        previewText = samplePreview,
                                        selected = selected,
                                        importedBadge = strings.importedBadge,
                                        deleteDescription = strings.deleteBtn,
                                        selectedDescription = strings.selectedBadge,
                                        onClick = { onSelectFont(entry.key) },
                                        onDelete = entry.deleteId?.let { id ->
                                            onDeleteImportedFont?.let { { pendingDeleteFontId = id } }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            pendingDeleteFontId?.let { fontId ->
                InOverlayConfirmDeleteCard(
                    onConfirm = {
                        onDeleteImportedFont?.invoke(fontId)
                        pendingDeleteFontId = null
                    },
                    onDismiss = { pendingDeleteFontId = null }
                )
            }
        }
    }
}

@Composable
private fun CompactFontSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = clearDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactFontGridTile(
    entry: PickerFontEntry,
    previewText: String,
    selected: Boolean,
    compact: Boolean,
    deleteDescription: String,
    selectedDescription: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 54.dp else 60.dp)
            .testTag("font_option_${entry.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = previewText,
                fontFamily = entry.fontFamily,
                fontSize = if (compact) 15.sp else 16.sp,
                lineHeight = if (compact) 18.sp else 20.sp,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (entry.isImported) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = selectedDescription,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (onDelete != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = deleteDescription,
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFontListRow(
    entry: PickerFontEntry,
    previewText: String,
    selected: Boolean,
    importedBadge: String,
    deleteDescription: String,
    selectedDescription: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("font_option_${entry.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    fontFamily = entry.fontFamily,
                    fontSize = 15.sp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isImported) {
                    Text(
                        text = importedBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = previewText,
                fontFamily = entry.fontFamily,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 116.dp)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = selectedDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = deleteDescription,
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
