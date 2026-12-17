package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.data.StudioStrings
import com.example.model.ImportedFontItem
import com.example.model.SketchbookFormat
import com.example.model.SketchbookPage
import com.example.model.SketchbookPageFit
import com.example.model.SketchbookPaperPresets
import com.example.model.SketchbookWorkspace
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardItem
import com.example.model.toComposeColorOrNull
import java.io.File

sealed interface SketchbookSpreadSlot {
    data class FrontCover(val book: SketchbookWorkspace) : SketchbookSpreadSlot
    data class DoublePage(val page: SketchbookPage, val pageIndex: Int) : SketchbookSpreadSlot
    data class PairedPages(
        val leftPage: SketchbookPage?,
        val leftIndex: Int?,
        val rightPage: SketchbookPage?,
        val rightIndex: Int?
    ) : SketchbookSpreadSlot
    data class BackCover(val book: SketchbookWorkspace) : SketchbookSpreadSlot
}

fun buildSketchbookSpreadSlots(book: SketchbookWorkspace): List<SketchbookSpreadSlot> {
    val result = mutableListOf<SketchbookSpreadSlot>()
    result += SketchbookSpreadSlot.FrontCover(book)
    val pages = book.pages
    if (pages.isEmpty()) {
        result += SketchbookSpreadSlot.PairedPages(null, null, null, null)
    } else {
        var i = 0
        while (i < pages.size) {
            val current = pages[i]
            if (current.isDoubleSpread) {
                result += SketchbookSpreadSlot.DoublePage(current, i)
                i += 1
            } else {
                val next = pages.getOrNull(i + 1)
                if (next != null && !next.isDoubleSpread) {
                    result += SketchbookSpreadSlot.PairedPages(
                        leftPage = current,
                        leftIndex = i,
                        rightPage = next,
                        rightIndex = i + 1
                    )
                    i += 2
                } else {
                    result += SketchbookSpreadSlot.PairedPages(
                        leftPage = current,
                        leftIndex = i,
                        rightPage = null,
                        rightIndex = null
                    )
                    i += 1
                }
            }
        }
    }
    result += SketchbookSpreadSlot.BackCover(book)
    return result
}

fun slotIndexForPage(slots: List<SketchbookSpreadSlot>, pageId: String): Int {
    val found = slots.indexOfFirst { slot ->
        when (slot) {
            is SketchbookSpreadSlot.DoublePage -> slot.page.id == pageId
            is SketchbookSpreadSlot.PairedPages -> slot.leftPage?.id == pageId || slot.rightPage?.id == pageId
            else -> false
        }
    }
    return if (found >= 0) found else 1.coerceAtMost(slots.lastIndex.coerceAtLeast(0))
}

fun contrastingPaperInkColor(paperColor: Color): Color =
    if (paperColor.luminance() < 0.36f) Color(0xFFE0DDD5) else Color(0xFF6B6356)

data class SketchbookPaperEdgeColors(
    val base: Color,
    val highlight: Color,
    val shadow: Color,
    val border: Color
)

fun sketchbookPaperEdgeColors(paperColor: Color): SketchbookPaperEdgeColors {
    val isDark = paperColor.luminance() < 0.25f
    return if (isDark) {
        SketchbookPaperEdgeColors(
            base = lerp(paperColor, Color.Black, 0.12f),
            highlight = lerp(paperColor, Color.White, 0.14f),
            shadow = lerp(paperColor, Color.Black, 0.48f),
            border = lerp(paperColor, Color.White, 0.20f)
        )
    } else {
        SketchbookPaperEdgeColors(
            base = lerp(paperColor, Color.Black, 0.04f),
            highlight = paperColor,
            shadow = lerp(paperColor, Color.Black, 0.18f),
            border = lerp(paperColor, Color.Black, 0.24f)
        )
    }
}

fun SketchbookFormat.localizedLabel(strings: StudioStrings): String = when (this) {
    SketchbookFormat.PORTRAIT_3_4 -> strings.sketchbookFormatPortrait
    SketchbookFormat.SQUARE_1_1 -> strings.sketchbookFormatSquare
    SketchbookFormat.LANDSCAPE_4_3 -> strings.sketchbookFormatLandscape
    SketchbookFormat.WIDE_16_10 -> strings.sketchbookFormatWide
    SketchbookFormat.POCKET_2_3 -> strings.sketchbookFormatPocket
}

@Composable
fun sketchbookPageImageRequest(path: String, decodeSizePx: Int = 960): ImageRequest {
    val context = LocalContext.current
    return remember(path, decodeSizePx) {
        val cacheKey = "skb_${path}_$decodeSizePx"
        ImageRequest.Builder(context)
            .data(File(path))
            .size(decodeSizePx)
            .precision(Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .placeholderMemoryCacheKey(cacheKey)
            .crossfade(false)
            .build()
    }
}

data class AspectCropFillDimensions(
    val width: Float,
    val height: Float
)

fun computeAspectCropFillSize(
    containerWidth: Float,
    containerHeight: Float,
    targetAspect: Float
): AspectCropFillDimensions {
    val safeW = containerWidth.coerceAtLeast(1f)
    val safeH = containerHeight.coerceAtLeast(1f)
    val safeAspect = targetAspect.coerceIn(0.45f, 2.2f)
    val containerRatio = safeW / safeH
    return if (containerRatio > safeAspect) {
        AspectCropFillDimensions(width = safeW, height = safeW / safeAspect)
    } else {
        AspectCropFillDimensions(width = safeH * safeAspect, height = safeH)
    }
}

@Composable
fun AspectPreservingTextCard(
    card: TextCardItem,
    importedFonts: List<ImportedFontItem>,
    scaleFactor: Float = 1f,
    fillContainerBackground: Boolean = false,
    fallbackBgColor: Color = Color(0xFF1B1B20),
    modifier: Modifier = Modifier
) {
    val targetAspect = card.aspectRatio.coerceIn(0.45f, 2.2f)
    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        if (fillContainerBackground) {
            StyledTextCardBackdrop(
                card = card,
                fallbackBgColor = fallbackBgColor,
                modifier = Modifier.fillMaxSize()
            )
            val cropDims = computeAspectCropFillSize(
                containerWidth = maxWidth.value,
                containerHeight = maxHeight.value,
                targetAspect = targetAspect
            )
            val cropW = cropDims.width.dp
            val cropH = cropDims.height.dp
            val insetX = ((cropW - maxWidth) * 0.5f).coerceAtLeast(0.dp)
            val insetY = ((cropH - maxHeight) * 0.5f).coerceAtLeast(0.dp)
            StyledTextCardContent(
                card = card,
                importedFonts = importedFonts,
                scaleFactor = scaleFactor,
                omitBackground = true,
                visibleBoundsInsetX = insetX,
                visibleBoundsInsetY = insetY,
                modifier = Modifier.requiredSize(width = cropW, height = cropH)
            )
        } else {
            val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
            val (fitW, fitH) = if (containerRatio > targetAspect) {
                (maxHeight * targetAspect) to maxHeight
            } else {
                maxWidth to (maxWidth / targetAspect)
            }
            StyledTextCardContent(
                card = card,
                importedFonts = importedFonts,
                scaleFactor = scaleFactor,
                omitBackground = false,
                modifier = Modifier.size(width = fitW, height = fitH)
            )
        }
    }
}

@Composable
fun SketchbookCoverSurface(
    coverColor: Color,
    imagePath: String?,
    textCard: TextCardItem?,
    importedFonts: List<ImportedFontItem>,
    isFrontCover: Boolean,
    title: String,
    scaleFactor: Float = 0.56f,
    fitMode: SketchbookPageFit = SketchbookPageFit.FILL,
    spineCornerDp: Dp = 4.dp,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isFill = fitMode == SketchbookPageFit.FILL
    val corners = if (isFrontCover) {
        RoundedCornerShape(topStart = spineCornerDp, bottomStart = spineCornerDp, topEnd = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = spineCornerDp, bottomEnd = spineCornerDp)
    }
    Box(
        modifier = modifier
            .clip(corners)
            .background(coverColor)
            .clickable(onClick = onClick)
    ) {
        val fitPad = (12f * scaleFactor.coerceIn(0.32f, 1f)).dp
        val contentMod = if (isFill) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .padding(fitPad)
                .clip(RoundedCornerShape(4.dp))
        }
        if (textCard != null) {
            AspectPreservingTextCard(
                card = textCard,
                importedFonts = importedFonts,
                scaleFactor = scaleFactor,
                fillContainerBackground = isFill,
                fallbackBgColor = coverColor,
                modifier = contentMod
            )
        } else if (!imagePath.isNullOrBlank()) {
            AsyncImage(
                model = sketchbookPageImageRequest(imagePath, 900),
                contentDescription = title,
                contentScale = if (isFill) ContentScale.Crop else ContentScale.Fit,
                modifier = contentMod
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Book,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .size(54.dp)
                    .align(Alignment.Center)
            )
        }

        // Spine Groove Highlight & Shadow on hinge side
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight()
                .align(if (isFrontCover) Alignment.CenterStart else Alignment.CenterEnd)
                .background(
                    Brush.horizontalGradient(
                        if (isFrontCover) {
                            listOf(
                                Color.Black.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.07f),
                                Color.Black.copy(alpha = 0.11f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.11f),
                                Color.White.copy(alpha = 0.07f),
                                Color.Black.copy(alpha = 0.16f)
                            )
                        }
                    )
                )
        )
    }
}

@Composable
fun SketchbookShelfCard(
    book: SketchbookWorkspace,
    importedFonts: List<ImportedFontItem>,
    isActive: Boolean,
    canDelete: Boolean,
    maxCardWidth: Dp,
    maxCoverHeight: Dp,
    onOpenSpread: () -> Unit,
    onOpenGrid: () -> Unit,
    onAddPages: () -> Unit,
    onSendPages: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onPickFrontCoverImage: () -> Unit,
    onCustomizeFrontCoverText: () -> Unit,
    onPickBackCoverImage: () -> Unit,
    onCustomizeBackCoverText: () -> Unit,
    onStackWith: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val coverColor = book.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
    val formatAspect = book.formatEnum.aspectRatio.coerceIn(0.6f, 1.65f)
    val isTightHeight = maxCoverHeight < 136.dp
    var showMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableW = maxWidth.coerceAtMost(maxCardWidth)
        val naturalHeight = availableW / formatAspect
        val (resolvedWidth, resolvedHeight) = if (naturalHeight > maxCoverHeight) {
            (maxCoverHeight * formatAspect).coerceAtMost(availableW) to maxCoverHeight
        } else {
            availableW to naturalHeight
        }
        val colWidth = resolvedWidth.coerceAtLeast(minOf(availableW, if (isTightHeight) 140.dp else 152.dp))
        val actionBtnSize = ((colWidth - 14.dp) / 4f).coerceIn(30.dp, 40.dp)
        val actionIconSize = if (actionBtnSize < 36.dp) 18.dp else 21.dp

        Column(
            modifier = Modifier.width(colWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTightHeight) 4.dp else 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = book.title,
                    style = if (isTightHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${book.pages.size} ${strings.sketchbookPagesWord} · ${book.formatEnum.ratioLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(width = resolvedWidth, height = resolvedHeight)
            ) {
                val coverShape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                SketchbookCoverSurface(
                    coverColor = coverColor,
                    imagePath = book.coverImagePath,
                    textCard = book.coverTextCard,
                    importedFonts = importedFonts,
                    isFrontCover = true,
                    title = book.title,
                    scaleFactor = 0.52f,
                    fitMode = book.coverFitModeEnum,
                    onClick = onOpenSpread,
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(10.dp, coverShape)
                        .testTag("sketchbook_cover_${book.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilledTonalIconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(actionBtnSize)
                    ) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(actionIconSize)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.sketchbookRenameTitle) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        if (onDuplicate != null) {
                            DropdownMenuItem(
                                text = { Text(strings.duplicateLabel) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onDuplicate()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(strings.sketchbookSettingsTitle) },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("${strings.sketchbookFrontCoverLabel}: ${strings.bgImageLabel}") },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onPickFrontCoverImage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("${strings.sketchbookFrontCoverLabel}: ${strings.sketchbookCustomizeTextCardBtn}") },
                            leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onCustomizeFrontCoverText()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("${strings.sketchbookBackCoverLabel}: ${strings.bgImageLabel}") },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onPickBackCoverImage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("${strings.sketchbookBackCoverLabel}: ${strings.sketchbookCustomizeTextCardBtn}") },
                            leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onCustomizeBackCoverText()
                            }
                        )
                        if (onStackWith != null) {
                            DropdownMenuItem(
                                text = { Text(strings.sketchbookStackWithBtn) },
                                leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onStackWith()
                                }
                            )
                        }
                        if (canDelete) {
                            DropdownMenuItem(
                                text = { Text(strings.deleteBtn, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }

                FilledTonalIconButton(
                    onClick = onSendPages,
                    enabled = book.pages.any { it.filePath.isNotBlank() },
                    modifier = Modifier.size(actionBtnSize)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.sketchbookSendToBtn,
                        modifier = Modifier.size(actionIconSize)
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenGrid,
                    modifier = Modifier.size(actionBtnSize)
                ) {
                    Icon(
                        Icons.Rounded.GridView,
                        contentDescription = strings.sketchbookOpenGridDesc,
                        modifier = Modifier.size(actionIconSize)
                    )
                }

                FilledTonalIconButton(
                    onClick = onAddPages,
                    modifier = Modifier.size(actionBtnSize)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = strings.sketchbookAddPagesBtn,
                        modifier = Modifier.size(actionIconSize)
                    )
                }
            }
        }
    }
}

@Composable
fun SketchbookStackShelfCard(
    stackId: String,
    stackTitle: String,
    books: List<SketchbookWorkspace>,
    importedFonts: List<ImportedFontItem>,
    activeSketchbookId: String?,
    maxCardWidth: Dp,
    maxCoverHeight: Dp,
    onOpenStack: () -> Unit,
    onOpenTopBook: () -> Unit,
    onRenameStack: () -> Unit,
    onDisbandStack: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val leadBook = remember(books, activeSketchbookId) {
        books.firstOrNull { it.id == activeSketchbookId } ?: books.first()
    }
    val backBook1 = remember(books, leadBook) { books.firstOrNull { it.id != leadBook.id } }
    val backBook2 = remember(books, leadBook, backBook1) {
        books.firstOrNull { it.id != leadBook.id && it.id != backBook1?.id }
    }
    val totalPages = remember(books) { books.sumOf { it.pages.size } }
    val containsActive = remember(books, activeSketchbookId) { books.any { it.id == activeSketchbookId } }

    val formatAspect = leadBook.formatEnum.aspectRatio.coerceIn(0.6f, 1.65f)
    val isTightHeight = maxCoverHeight < 136.dp
    var showMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableW = maxWidth.coerceAtMost(maxCardWidth)
        val naturalHeight = availableW / formatAspect
        val (resolvedWidth, resolvedHeight) = if (naturalHeight > maxCoverHeight) {
            (maxCoverHeight * formatAspect).coerceAtMost(availableW) to maxCoverHeight
        } else {
            availableW to naturalHeight
        }
        val colWidth = resolvedWidth.coerceAtLeast(minOf(availableW, if (isTightHeight) 140.dp else 152.dp))
        val actionBtnSize = ((colWidth - 12.dp) / 3f).coerceIn(32.dp, 40.dp)
        val actionIconSize = if (actionBtnSize < 36.dp) 18.dp else 21.dp

        Column(
            modifier = Modifier.width(colWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTightHeight) 4.dp else 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stackTitle,
                    style = if (isTightHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${books.size} ${strings.sketchbookBooksWord} · $totalPages ${strings.sketchbookPagesWord}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (containsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val step = if (backBook2 != null) 7.dp else 5.dp
            Box(
                modifier = Modifier.size(width = resolvedWidth, height = resolvedHeight)
            ) {
                val coverShape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                if (backBook2 != null) {
                    val c2 = backBook2.coverColorHex.toComposeColorOrNull() ?: Color(0xFF394252)
                    SketchbookCoverSurface(
                        coverColor = c2,
                        imagePath = backBook2.coverImagePath,
                        textCard = backBook2.coverTextCard,
                        importedFonts = importedFonts,
                        isFrontCover = true,
                        title = backBook2.title,
                        scaleFactor = 0.44f,
                        fitMode = backBook2.coverFitModeEnum,
                        onClick = onOpenStack,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = step * 2, bottom = step * 2)
                            .shadow(3.dp, coverShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.25f), coverShape)
                    )
                }
                if (backBook1 != null) {
                    val c1 = backBook1.coverColorHex.toComposeColorOrNull() ?: Color(0xFF2F3746)
                    val insetMid = if (backBook2 != null) step else 0.dp
                    val padStart1 = if (backBook2 != null) step else step
                    val padBottom1 = if (backBook2 != null) step else step
                    SketchbookCoverSurface(
                        coverColor = c1,
                        imagePath = backBook1.coverImagePath,
                        textCard = backBook1.coverTextCard,
                        importedFonts = importedFonts,
                        isFrontCover = true,
                        title = backBook1.title,
                        scaleFactor = 0.46f,
                        fitMode = backBook1.coverFitModeEnum,
                        onClick = onOpenStack,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = padStart1, end = insetMid, top = insetMid, bottom = padBottom1)
                            .shadow(3.dp, coverShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.28f), coverShape)
                    )
                }
                val leadColor = leadBook.coverColorHex.toComposeColorOrNull() ?: Color(0xFF272D38)
                val frontPad = if (backBook2 != null) step * 2 else step
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = frontPad, top = frontPad)
                ) {
                    SketchbookCoverSurface(
                        coverColor = leadColor,
                        imagePath = leadBook.coverImagePath,
                        textCard = leadBook.coverTextCard,
                        importedFonts = importedFonts,
                        isFrontCover = true,
                        title = stackTitle,
                        scaleFactor = 0.48f,
                        fitMode = leadBook.coverFitModeEnum,
                        onClick = onOpenStack,
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(4.dp, coverShape)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), coverShape)
                            .testTag("sketchbook_stack_$stackId")
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${books.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilledTonalIconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(actionBtnSize)
                    ) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(actionIconSize)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.sketchbookStackNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onRenameStack()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.sketchbookDisbandStackBtn) },
                            leadingIcon = { Icon(Icons.Rounded.LayersClear, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onDisbandStack()
                            }
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onOpenStack,
                    modifier = Modifier.size(actionBtnSize)
                ) {
                    Icon(
                        Icons.Rounded.Layers,
                        contentDescription = strings.sketchbookStackTitle,
                        modifier = Modifier.size(actionIconSize)
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenTopBook,
                    modifier = Modifier.size(actionBtnSize)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = strings.sketchbookOpenGridDesc,
                        modifier = Modifier.size(actionIconSize)
                    )
                }
            }
        }
    }
}

@Composable
fun SpreadPaperLeaf(
    page: SketchbookPage?,
    pageNumber: Int?,
    showPageNumbers: Boolean,
    paperColor: Color,
    isLeftSide: Boolean,
    importedFonts: List<ImportedFontItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFill = page?.fitModeEnum == SketchbookPageFit.FILL
    val inkColor = contrastingPaperInkColor(paperColor)

    Box(
        modifier = modifier
            .background(paperColor)
            .clipToBounds()
            .clickable(enabled = page != null, onClick = onClick)
    ) {
        if (page != null && !page.isBlank) {
            val contentMod = if (isFill) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isLeftSide) 10.dp else 14.dp,
                        end = if (isLeftSide) 14.dp else 10.dp,
                        top = 12.dp,
                        bottom = if (showPageNumbers && pageNumber != null) 22.dp else 14.dp
                    )
                    .clip(RoundedCornerShape(4.dp))
            }
            val textCard = page.textCard
            if (textCard != null) {
                AspectPreservingTextCard(
                    card = textCard,
                    importedFonts = importedFonts,
                    scaleFactor = 0.65f,
                    fillContainerBackground = isFill,
                    fallbackBgColor = paperColor,
                    modifier = contentMod
                )
            } else if (page.filePath.isNotBlank()) {
                AsyncImage(
                    model = sketchbookPageImageRequest(page.filePath, 960),
                    contentDescription = null,
                    contentScale = if (isFill) ContentScale.Crop else ContentScale.Fit,
                    modifier = contentMod
                )
            }
        }

        if (showPageNumbers && pageNumber != null) {
            Surface(
                shape = CircleShape,
                color = if (isFill) paperColor.copy(alpha = 0.72f) else Color.Transparent,
                modifier = Modifier
                    .align(if (isLeftSide) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = pageNumber.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = inkColor,
                    modifier = Modifier.padding(horizontal = if (isFill) 6.dp else 2.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun DoubleSpreadLeafContent(
    page: SketchbookPage,
    pageNumber: Int,
    showPageNumbers: Boolean,
    paperColor: Color,
    importedFonts: List<ImportedFontItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFill = page.fitModeEnum == SketchbookPageFit.FILL
    val inkColor = contrastingPaperInkColor(paperColor)

    Box(
        modifier = modifier
            .background(paperColor)
            .clipToBounds()
            .clickable(onClick = onClick)
    ) {
        if (!page.isBlank) {
            val contentMod = if (isFill) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = 12.dp,
                        bottom = if (showPageNumbers) 22.dp else 14.dp
                    )
                    .clip(RoundedCornerShape(4.dp))
            }
            val textCard = page.textCard
            if (textCard != null) {
                AspectPreservingTextCard(
                    card = textCard,
                    importedFonts = importedFonts,
                    scaleFactor = 0.75f,
                    fillContainerBackground = isFill,
                    fallbackBgColor = paperColor,
                    modifier = contentMod
                )
            } else if (page.filePath.isNotBlank()) {
                AsyncImage(
                    model = sketchbookPageImageRequest(page.filePath, 1280),
                    contentDescription = null,
                    contentScale = if (isFill) ContentScale.Crop else ContentScale.Fit,
                    modifier = contentMod
                )
            }
        }

        if (showPageNumbers) {
            Surface(
                shape = CircleShape,
                color = if (isFill) paperColor.copy(alpha = 0.72f) else Color.Transparent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = pageNumber.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = inkColor,
                    modifier = Modifier.padding(horizontal = if (isFill) 6.dp else 2.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun UnifiedColorStripPicker(
    selectedHex: String,
    colors: List<String> = StudioUnifiedPalette.colors30,
    onSelectHex: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val color = hex.toComposeColorOrNull() ?: Color.Gray
            val checkTint = if (color.luminance() > 0.55f) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SketchbookFormatChipRow(
    selectedFormat: SketchbookFormat,
    onSelectFormat: (SketchbookFormat) -> Unit
) {
    val strings = LocalStudioStrings.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(SketchbookFormat.entries) { format ->
            FilterChip(
                selected = format == selectedFormat,
                onClick = { onSelectFormat(format) },
                label = { Text(format.localizedLabel(strings), maxLines = 1, softWrap = false) }
            )
        }
    }
}

@Composable
fun SketchbookSettingsDialog(
    book: SketchbookWorkspace,
    onSave: (
        formatKey: String,
        paperColorHex: String,
        showPageNumbers: Boolean,
        coverColorHex: String,
        bulkFitMode: String?,
        bulkDoubleSpread: Boolean?
    ) -> Unit,
    onSwapCovers: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var draftFormat by remember(book.id) { mutableStateOf(book.formatEnum) }
    var draftPaperHex by remember(book.id) { mutableStateOf(book.paperColorHex) }
    var draftShowNumbers by remember(book.id) { mutableStateOf(book.showPageNumbers) }
    var draftCoverHex by remember(book.id) { mutableStateOf(book.coverColorHex) }

    val nonBlankPages = remember(book.id, book.pages) { book.pages.filter { !it.isBlank } }
    var bulkAllFill by remember(book.id) {
        mutableStateOf(
            nonBlankPages.isNotEmpty() && nonBlankPages.all { it.fitModeEnum == SketchbookPageFit.FILL }
        )
    }
    var bulkFillTouched by remember(book.id) { mutableStateOf(false) }
    var bulkAllDouble by remember(book.id) {
        mutableStateOf(
            book.pages.isNotEmpty() && book.pages.all { it.isDoubleSpread }
        )
    }
    var bulkDoubleTouched by remember(book.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.sketchbookSettingsTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.sketchbookFormatLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SketchbookFormatChipRow(
                    selectedFormat = draftFormat,
                    onSelectFormat = { draftFormat = it }
                )

                Text(
                    text = strings.sketchbookPaperColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UnifiedColorStripPicker(
                    selectedHex = draftPaperHex,
                    colors = SketchbookPaperPresets.colors,
                    onSelectHex = { draftPaperHex = it }
                )

                Text(
                    text = strings.sketchbookCoverColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UnifiedColorStripPicker(
                    selectedHex = draftCoverHex,
                    onSelectHex = { draftCoverHex = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sketchbookPageNumbersLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = draftShowNumbers,
                        onCheckedChange = { draftShowNumbers = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sketchbookAllFillLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (nonBlankPages.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = bulkAllFill,
                        enabled = nonBlankPages.isNotEmpty(),
                        onCheckedChange = {
                            bulkAllFill = it
                            bulkFillTouched = true
                        },
                        modifier = Modifier.testTag("sketchbook_all_fill_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sketchbookAllDoubleLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (book.pages.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = bulkAllDouble,
                        enabled = book.pages.isNotEmpty(),
                        onCheckedChange = {
                            bulkAllDouble = it
                            bulkDoubleTouched = true
                        },
                        modifier = Modifier.testTag("sketchbook_all_double_switch")
                    )
                }

                OutlinedButton(
                    onClick = {
                        onSwapCovers()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.sketchbookSwapCoversBtn, maxLines = 1, softWrap = false)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bulkFitArg = if (bulkFillTouched && nonBlankPages.isNotEmpty()) {
                        if (bulkAllFill) SketchbookPageFit.FILL.name else SketchbookPageFit.FIT.name
                    } else null
                    val bulkDoubleArg = if (bulkDoubleTouched && book.pages.isNotEmpty()) {
                        bulkAllDouble
                    } else null
                    onSave(
                        draftFormat.name,
                        draftPaperHex,
                        draftShowNumbers,
                        draftCoverHex,
                        bulkFitArg,
                        bulkDoubleArg
                    )
                    onDismiss()
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SketchbookTextCardPickerSheet(
    title: String,
    textCards: List<TextCardItem>,
    importedFonts: List<ImportedFontItem>,
    onPickExisting: (TextCardItem) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .heightIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
            Button(
                onClick = {
                    onDismiss()
                    onCreateNew()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.createTextCardBtn)
            }

            if (textCards.isNotEmpty()) {
                Text(
                    text = strings.sketchbookPickExistingTextCardLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(textCards, key = { it.id }) { card ->
                        Card(
                            onClick = {
                                onPickExisting(card)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clipToBounds()
                            ) {
                                AspectPreservingTextCard(
                                    card = card,
                                    importedFonts = importedFonts,
                                    scaleFactor = 0.42f,
                                    fillContainerBackground = true,
                                    fallbackBgColor = Color(0xFF181920),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
