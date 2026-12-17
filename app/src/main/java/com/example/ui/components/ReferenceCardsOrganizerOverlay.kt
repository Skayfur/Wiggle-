package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.model.ImportedFontItem
import com.example.model.ReferenceCard
import kotlinx.coroutines.delay
import java.io.File

/**
 * Adaptive drag-to-reorder organizer for stackable reference cards.
 * Uses a supporting side-rail + denser full-height grid in compact landscape,
 * and pointer-anchored draw-phase translation to eliminate flicker on swap and edge scroll.
 */
@Composable
fun ReferenceCardsOrganizerOverlay(
    stackId: String,
    stackName: String,
    cards: List<ReferenceCard>,
    importedFonts: List<ImportedFontItem>,
    onSelectCardToTop: (Int, List<ReferenceCard>) -> Unit,
    onReorderCardsById: (List<String>) -> Unit,
    onDeleteCard: (String) -> Unit,
    onSendCardToBoard: (ReferenceCard) -> Unit = {},
    onAddImages: () -> Unit,
    onAddTextCard: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val haptic = LocalHapticFeedback.current

    var draggingOrder by remember(stackId) { mutableStateOf<List<ReferenceCard>?>(null) }
    var committedCardIds by remember(stackId) { mutableStateOf<List<String>?>(null) }
    val displayedCards = draggingOrder ?: cards
    var draggingCardId by remember(stackId) { mutableStateOf<String?>(null) }
    var grabOffsetInItem by remember(stackId) { mutableStateOf(Offset.Zero) }
    var pointerPosition by remember(stackId) { mutableStateOf(Offset.Zero) }
    var lastKnownSlotOffset by remember(stackId) { mutableStateOf(IntOffset.Zero) }
    var lastSwapUptimeMs by remember(stackId) { mutableLongStateOf(0L) }
    var pendingSourceOffset by remember(stackId) { mutableStateOf<IntOffset?>(null) }
    var pendingDeleteCardId by remember(stackId) { mutableStateOf<String?>(null) }

    val latestDraggingOrder by rememberUpdatedState(draggingOrder)
    val latestCards by rememberUpdatedState(cards)
    val latestOnReorderCardsById by rememberUpdatedState(onReorderCardsById)

    LaunchedEffect(stackId, cards, draggingCardId) {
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

    val resolvedTitle = stackName.ifBlank { strings.cardsTitle }
    val countLabel = if (displayedCards.size == 1) strings.cardsCardSingular else strings.cardsCardPlural
    val countText = "${displayedCards.size} $countLabel"

    @Composable
    fun OrganizerCardsGrid(
        minCellSize: Dp,
        cardAspectRatio: Float,
        spacing: Dp,
        bottomPadding: Dp,
        modifier: Modifier = Modifier
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = minCellSize),
            modifier = modifier.pointerInput(stackId) {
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
                                onSelectCardToTop(idx, displayedCards)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isDragging) 2.dp else 1.dp,
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        shadowElevation = if (isDragging) 10.dp else 0.dp,
                        modifier = Modifier.testTag("ref_grid_card_${card.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(cardAspectRatio)
                                .clipToBounds()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            if (card.textCard != null) {
                                StyledTextCardContent(
                                    card = card.textCard,
                                    importedFonts = importedFonts,
                                    scaleFactor = 0.34f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (card.isYouTubeCard) {
                                val ytId = card.youtubeVideoId.orEmpty()
                                val thumbUrl = com.example.model.YouTubeUrlParser.thumbnailUrl(ytId)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF0E0E11)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(thumbUrl)
                                            .size(540)
                                            .precision(Precision.INEXACT)
                                            .crossfade(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xE6CC0000),
                                        modifier = Modifier.size(width = 36.dp, height = 24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            } else if (card.isFbxModel) {
                                FbxStaticThumbnail(
                                    filePath = card.filePath,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val cacheKey = "ref_grid_${card.filePath}_540"
                                val req = remember(card.filePath) {
                                    ImageRequest.Builder(context)
                                        .data(File(card.filePath))
                                        .size(540)
                                        .precision(Precision.INEXACT)
                                        .memoryCacheKey(cacheKey)
                                        .placeholderMemoryCacheKey(cacheKey)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = req,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Top-left circular index pill + optional compare / text badge
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (idx == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Black.copy(alpha = 0.64f)
                                    }
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = if (idx == 0) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            Color.White
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (!card.secondaryFilePath.isNullOrBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.64f),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Compare,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                                if (card.textCard != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.64f),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.TextFields,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom-right actions: send to board + delete
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.66f),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clickable {
                                            if (draggingCardId == null) {
                                                onSendCardToBoard(card)
                                            }
                                        }
                                        .testTag("ref_grid_card_send_board_${card.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Dashboard,
                                            contentDescription = strings.sendToBoardBtn,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.66f),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clickable {
                                            if (draggingCardId == null) {
                                                pendingDeleteCardId = card.id
                                            }
                                        }
                                        .testTag("ref_grid_card_delete_${card.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.deleteBtn,
                                            tint = Color(0xFFFF8686),
                                            modifier = Modifier.size(16.dp)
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

    StudioOverlayPortal(
        key = "ref_cards_organizer",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("ref_cards_organizer_overlay")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val availableHeight = maxHeight
                val isCompactLandscape = maxWidth > availableHeight && availableHeight < 520.dp
                val isWideTablet = maxWidth >= 600.dp && !isCompactLandscape

                if (isCompactLandscape) {
                    val railWidth = (maxWidth * 0.25f).coerceIn(168.dp, 224.dp)
                    val landscapeMinCellSize = if (availableHeight < 380.dp) 106.dp else 118.dp
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left supporting side-rail to free maximum vertical space for the card grid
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
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = onDismiss,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("ref_organizer_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.closeBtn
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = resolvedTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = countText,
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
                                    Button(
                                        onClick = onAddImages,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ref_organizer_add_image_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.cardsImportShort,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = onAddTextCard,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ref_organizer_add_text_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TextFields,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.tabText,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = onDismiss,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ref_organizer_stack_view_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Style,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.cardsTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        OrganizerCardsGrid(
                            minCellSize = landscapeMinCellSize,
                            cardAspectRatio = 0.88f,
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
                                    .testTag("ref_organizer_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.closeBtn
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalIconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ref_organizer_stack_view_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Style,
                                    contentDescription = strings.cardsTitle
                                )
                            }
                            FilledTonalIconButton(
                                onClick = onAddTextCard,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ref_organizer_add_text_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = strings.createTextCardBtn
                                )
                            }
                            FilledIconButton(
                                onClick = onAddImages,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ref_organizer_add_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.cardsImportShort
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        if (displayedCards.size > 1) {
                            Text(
                                text = strings.dragReorderHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        OrganizerCardsGrid(
                            minCellSize = if (isWideTablet) 152.dp else 136.dp,
                            cardAspectRatio = 0.78f,
                            spacing = 10.dp,
                            bottomPadding = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                pendingDeleteCardId?.let { cardId ->
                    InOverlayConfirmDeleteCard(
                        onConfirm = {
                            onDeleteCard(cardId)
                            pendingDeleteCardId = null
                        },
                        onDismiss = { pendingDeleteCardId = null }
                    )
                }
            }
        }
    }
}
