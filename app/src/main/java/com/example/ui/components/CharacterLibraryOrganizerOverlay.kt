package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.data.StudioStrings
import com.example.model.CharacterCardItem
import com.example.model.CharacterLibraryWorkspace
import com.example.model.toComposeColorOrNull
import kotlinx.coroutines.delay
import java.io.File

fun CharacterLibraryWorkspace.localizedName(strings: StudioStrings): String =
    if (id == "charlib_default" && name.equals("Principal", ignoreCase = true)) {
        strings.defaultLibraryName
    } else {
        name
    }

/**
 * Adaptive drag-to-reorder organizer & library overlay for Character cards.
 * Mirrors ReferenceCardsOrganizerOverlay & Sketchbook page organizer with pointer-anchored
 * draw-phase translation (zero flicker on swap/edge-scroll), compact-landscape side rail,
 * and an image-only toggle to hide the color palette column across the grid.
 */
@Composable
fun CharacterLibraryOverlay(
    libraries: List<CharacterLibraryWorkspace>,
    activeLibrary: CharacterLibraryWorkspace,
    activeCardId: String,
    onSelectLibrary: (String) -> Unit,
    onCreateLibrary: (String) -> Unit,
    onRenameLibrary: (String, String) -> Unit,
    onDuplicateLibrary: (String) -> Unit = {},
    onDeleteLibrary: (String) -> Unit,
    onSelectCard: (String) -> Unit,
    onReorderCardsById: (List<String>) -> Unit,
    onCreateCard: () -> Unit,
    onDeleteCard: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current

    var hideColors by rememberSaveable { mutableStateOf(false) }
    var showCreateLibDialog by rememberSaveable { mutableStateOf(false) }
    var renamingLibId by rememberSaveable { mutableStateOf<String?>(null) }
    var draftLibName by rememberSaveable { mutableStateOf("") }
    var pendingDeleteLibraryId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteCardId by remember { mutableStateOf<String?>(null) }

    val libId = activeLibrary.id
    val cards = activeLibrary.cards

    var draggingOrder by remember(libId) { mutableStateOf<List<CharacterCardItem>?>(null) }
    var committedCardIds by remember(libId) { mutableStateOf<List<String>?>(null) }
    val displayedCards = draggingOrder ?: cards
    var draggingCardId by remember(libId) { mutableStateOf<String?>(null) }
    var grabOffsetInItem by remember(libId) { mutableStateOf(Offset.Zero) }
    var pointerPosition by remember(libId) { mutableStateOf(Offset.Zero) }
    var lastKnownSlotOffset by remember(libId) { mutableStateOf(IntOffset.Zero) }
    var lastSwapUptimeMs by remember(libId) { mutableLongStateOf(0L) }
    var pendingSourceOffset by remember(libId) { mutableStateOf<IntOffset?>(null) }

    val latestDraggingOrder by rememberUpdatedState(draggingOrder)
    val latestCards by rememberUpdatedState(cards)
    val latestOnReorderCardsById by rememberUpdatedState(onReorderCardsById)

    LaunchedEffect(libId, cards, draggingCardId) {
        if (draggingCardId == null) {
            val expected = committedCardIds
            val currentIds = cards.map { it.id }
            if (expected != null) {
                if (currentIds == expected) {
                    draggingOrder = null
                    committedCardIds = null
                } else {
                    delay(1500L)
                    draggingOrder = null
                    committedCardIds = null
                }
            } else if (draggingOrder != null) {
                draggingOrder = null
            }
        }
    }

    LaunchedEffect(draggingCardId) {
        while (draggingCardId != null) {
            val viewportHeight = gridState.layoutInfo.viewportSize.height.toFloat()
            if (viewportHeight > 0f) {
                val edgeThreshold = (viewportHeight * 0.16f).coerceIn(48f, 148f)
                val pointerY = pointerPosition.y
                val scrollDelta = when {
                    pointerY < edgeThreshold ->
                        -((edgeThreshold - pointerY) / edgeThreshold * 18f).coerceAtLeast(4f)
                    pointerY > viewportHeight - edgeThreshold ->
                        (((pointerY - (viewportHeight - edgeThreshold)) / edgeThreshold) * 18f).coerceAtLeast(4f)
                    else -> 0f
                }
                if (scrollDelta != 0f) {
                    gridState.scrollBy(scrollDelta)
                }
            }
            delay(16L)
        }
    }

    val countLabel = if (displayedCards.size == 1) strings.cardsCardSingular else strings.cardsCardPlural
    val subtitleText = "${activeLibrary.localizedName(strings)} · ${displayedCards.size} $countLabel"

    @Composable
    fun LibraryPillsRow(modifier: Modifier = Modifier) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            libraries.forEach { lib ->
                val selected = lib.id == activeLibrary.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLibrary(lib.id) },
                    label = {
                        Text(
                            text = "${lib.localizedName(strings)} (${lib.cards.size})",
                            maxLines = 1
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.duplicateLabel,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDuplicateLibrary(lib.id) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.textRenameLibraryTitle,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            renamingLibId = lib.id
                                            draftLibName = lib.name
                                        }
                                )
                                if (libraries.size > 1) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteBtn,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { pendingDeleteLibraryId = lib.id }
                                    )
                                }
                            }
                        }
                    } else null
                )
            }
            OutlinedButton(
                onClick = {
                    draftLibName = ""
                    showCreateLibDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.createBtn, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    @Composable
    fun CharacterOrganizerGrid(
        minCellSize: Dp,
        cardAspectRatio: Float,
        spacing: Dp,
        bottomPadding: Dp,
        modifier: Modifier = Modifier
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = minCellSize),
            modifier = modifier.pointerInput(libId) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        val hit = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                            startOffset.x.toInt() in info.offset.x..(info.offset.x + info.size.width) &&
                                startOffset.y.toInt() in info.offset.y..(info.offset.y + info.size.height)
                        }
                        val id = hit?.key as? String
                        val currentBase = latestDraggingOrder ?: latestCards
                        if (hit != null &&
                            id != null &&
                            currentBase.size > 1 &&
                            currentBase.any { it.id == id }
                        ) {
                            draggingOrder = currentBase
                            committedCardIds = null
                            draggingCardId = id
                            pointerPosition = startOffset
                            grabOffsetInItem = Offset(
                                x = startOffset.x - hit.offset.x.toFloat(),
                                y = startOffset.y - hit.offset.y.toFloat()
                            )
                            lastKnownSlotOffset = hit.offset
                            lastSwapUptimeMs = 0L
                            pendingSourceOffset = null
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, _ ->
                        val activeId = draggingCardId ?: return@detectDragGesturesAfterLongPress
                        change.consume()
                        pointerPosition = change.position
                        val currentOrder = latestDraggingOrder ?: latestCards
                        val visible = gridState.layoutInfo.visibleItemsInfo
                        val draggedInfo = visible.firstOrNull { it.key == activeId }
                            ?: return@detectDragGesturesAfterLongPress
                        lastKnownSlotOffset = draggedInfo.offset

                        val lockedOffset = pendingSourceOffset
                        if (lockedOffset != null) {
                            if (draggedInfo.offset == lockedOffset) {
                                return@detectDragGesturesAfterLongPress
                            }
                            pendingSourceOffset = null
                        }
                        if (change.uptimeMillis - lastSwapUptimeMs < 180L) {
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
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                    onDragEnd = {
                        if (draggingCardId != null) {
                            val finalOrder = latestDraggingOrder ?: latestCards
                            val newIds = finalOrder.map { it.id }
                            val changed = newIds != latestCards.map { it.id }
                            if (changed) {
                                committedCardIds = newIds
                                latestOnReorderCardsById(newIds)
                            } else {
                                draggingOrder = null
                                committedCardIds = null
                            }
                        }
                        draggingCardId = null
                        grabOffsetInItem = Offset.Zero
                        pendingSourceOffset = null
                    },
                    onDragCancel = {
                        draggingCardId = null
                        grabOffsetInItem = Offset.Zero
                        draggingOrder = null
                        committedCardIds = null
                        pendingSourceOffset = null
                    }
                )
            },
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            itemsIndexed(displayedCards, key = { _, card -> card.id }) { idx, card ->
                val isDragging = draggingCardId == card.id
                val isActive = card.id == activeCardId
                val imagePaths = card.resolvedImagePaths
                val previewPath = card.currentImagePath
                val imageExists = remember(previewPath) {
                    !previewPath.isNullOrBlank() && File(previewPath).exists()
                }

                Box(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec = if (isDragging) {
                                null
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            }
                        )
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                val slotOffset = gridState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.key == card.id }
                                    ?.offset
                                    ?: lastKnownSlotOffset
                                translationX = pointerPosition.x - grabOffsetInItem.x - slotOffset.x.toFloat()
                                translationY = pointerPosition.y - grabOffsetInItem.y - slotOffset.y.toFloat()
                                scaleX = 1.04f
                                scaleY = 1.04f
                            }
                        }
                ) {
                    Surface(
                        onClick = {
                            if (draggingCardId == null) {
                                onSelectCard(card.id)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isDragging || isActive) 2.dp else 1.dp,
                            color = if (isDragging || isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        shadowElevation = if (isDragging) 10.dp else 0.dp,
                        modifier = Modifier.testTag("character_lib_card_${card.id}")
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(cardAspectRatio)
                                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                    .clipToBounds()
                                    .background(Color(0xFF0B0C0F))
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (!hideColors) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        ) {
                                            card.swatches.forEach { sw ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .weight(1f)
                                                        .background(sw.hex.toComposeColorOrNull() ?: Color.Gray)
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(Color(0xFF0B0C0F)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (imageExists && !previewPath.isNullOrBlank()) {
                                            val cacheKey = "char_grid_${previewPath}_540"
                                            val req = remember(previewPath) {
                                                ImageRequest.Builder(context)
                                                    .data(File(previewPath))
                                                    .size(540)
                                                    .precision(Precision.INEXACT)
                                                    .memoryCacheKey(cacheKey)
                                                    .placeholderMemoryCacheKey(cacheKey)
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = req,
                                                contentDescription = card.name.ifBlank { strings.tabCharacters },
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.ImageSearch,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.52f),
                                                modifier = Modifier.size(if (hideColors) 30.dp else 22.dp)
                                            )
                                        }
                                    }
                                }

                                // Top-left index pill + multi-image count pill
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Black.copy(alpha = 0.64f)
                                        }
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                Color.White
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (imagePaths.size > 1) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.66f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Collections,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "${imagePaths.size}",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }

                                if (displayedCards.size > 1) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.64f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                            .clickable {
                                                if (draggingCardId == null) {
                                                    pendingDeleteCardId = card.id
                                                }
                                            }
                                            .testTag("character_lib_delete_${card.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.deleteBtn,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = card.name.ifBlank { strings.charactersNamePlaceholder },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (card.name.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    StudioOverlayPortal(
        key = "character_library_overlay",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler {
            when {
                pendingDeleteLibraryId != null -> pendingDeleteLibraryId = null
                pendingDeleteCardId != null -> pendingDeleteCardId = null
                else -> onDismiss()
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
                val isWideTablet = maxWidth >= 840.dp
                val cardAspect = if (hideColors) 0.85f else 1.02f

                if (isCompactLandscape) {
                    val railWidth = (maxWidth * 0.28f).coerceIn(192.dp, 248.dp)
                    val landscapeMinCell = if (maxWidth >= 780.dp) 136.dp else 118.dp
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .width(railWidth)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = onDismiss,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("character_lib_close")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.closeBtn
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.charactersLibraryTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitleText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )

                                    LibraryPillsRow()

                                    if (displayedCards.size > 1) {
                                        Text(
                                            text = strings.dragReorderHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (hideColors) {
                                        Button(
                                            onClick = { hideColors = false },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("character_lib_toggle_colors")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = strings.charactersShowColorsDesc,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.charactersImageOnlyChip,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = { hideColors = true },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("character_lib_toggle_colors")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = strings.charactersHideColorsDesc,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.charactersImageOnlyChip,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onCreateCard()
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("character_lib_add_card")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.charactersNewCardDesc,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        CharacterOrganizerGrid(
                            minCellSize = landscapeMinCell,
                            cardAspectRatio = cardAspect,
                            spacing = 8.dp,
                            bottomPadding = 10.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("character_lib_close")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.closeBtn
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.charactersLibraryTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (hideColors) {
                                FilledIconButton(
                                    onClick = { hideColors = false },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("character_lib_toggle_colors")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = strings.charactersShowColorsDesc
                                    )
                                }
                            } else {
                                FilledTonalIconButton(
                                    onClick = { hideColors = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("character_lib_toggle_colors")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = strings.charactersHideColorsDesc
                                    )
                                }
                            }
                            FilledIconButton(
                                onClick = {
                                    onCreateCard()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("character_lib_add_card")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.charactersNewCardDesc
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        LibraryPillsRow(modifier = Modifier.padding(bottom = 6.dp))

                        if (displayedCards.size > 1) {
                            Text(
                                text = strings.dragReorderHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        CharacterOrganizerGrid(
                            minCellSize = if (isWideTablet) 160.dp else 142.dp,
                            cardAspectRatio = cardAspect,
                            spacing = 10.dp,
                            bottomPadding = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                pendingDeleteLibraryId?.let { targetLibId ->
                    InOverlayConfirmDeleteCard(
                        onConfirm = {
                            onDeleteLibrary(targetLibId)
                            pendingDeleteLibraryId = null
                        },
                        onDismiss = { pendingDeleteLibraryId = null }
                    )
                }

                pendingDeleteCardId?.let { targetCardId ->
                    InOverlayConfirmDeleteCard(
                        onConfirm = {
                            onDeleteCard(targetCardId)
                            pendingDeleteCardId = null
                        },
                        onDismiss = { pendingDeleteCardId = null }
                    )
                }
            }
        }
    }

    if (showCreateLibDialog) {
        AlertDialog(
            onDismissRequest = { showCreateLibDialog = false },
            title = { Text(strings.charactersLibraryTitle) },
            text = {
                OutlinedTextField(
                    value = draftLibName,
                    onValueChange = { draftLibName = it.take(36) },
                    singleLine = true,
                    label = { Text(strings.charactersNamePlaceholder) }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftLibName.isNotBlank()) onCreateLibrary(draftLibName.trim())
                        showCreateLibDialog = false
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateLibDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    renamingLibId?.let { targetId ->
        val target = libraries.firstOrNull { it.id == targetId }
        if (target == null) {
            renamingLibId = null
        } else {
            AlertDialog(
                onDismissRequest = { renamingLibId = null },
                title = { Text(strings.textRenameLibraryTitle) },
                text = {
                    OutlinedTextField(
                        value = draftLibName,
                        onValueChange = { draftLibName = it.take(36) },
                        singleLine = true,
                        label = { Text(strings.charactersNamePlaceholder) }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (draftLibName.isNotBlank()) onRenameLibrary(target.id, draftLibName.trim())
                            renamingLibId = null
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { renamingLibId = null }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
    }
}
