package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.ImageFormatUtils
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.model.BoardGroupFrame
import com.example.model.BoardGroupSwatches
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardNoteSwatches
import com.example.model.BoardWorkspace
import com.example.model.YouTubeUrlParser
import com.example.model.contrastingTextColor
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardLibrarySheet(
    boards: List<BoardWorkspace>,
    activeBoardId: String,
    onSelectBoard: (String) -> Unit,
    onCreateBoard: (String) -> Unit,
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit = {},
    onDeleteBoard: (String) -> Unit,
    onSendBoardToCards: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewBoardDialog by remember { mutableStateOf(false) }
    var renamingBoard by remember { mutableStateOf<BoardWorkspace?>(null) }
    var pendingDeleteBoard by remember { mutableStateOf<BoardWorkspace?>(null) }
    var nameInput by remember { mutableStateOf("") }

    pendingDeleteBoard?.let { target ->
        ConfirmDeleteDialog(
            title = "${strings.deleteBtn}: ${target.localizedName(strings)}",
            onConfirm = {
                onDeleteBoard(target.id)
                pendingDeleteBoard = null
            },
            onDismiss = { pendingDeleteBoard = null }
        )
    }

    if (showNewBoardDialog) {
        AlertDialog(
            onDismissRequest = { showNewBoardDialog = false },
            title = { Text(strings.boardNewTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text(strings.boardNameLabel) },
                    placeholder = { Text(strings.boardNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            onCreateBoard(clean)
                            nameInput = ""
                            showNewBoardDialog = false
                            onDismiss()
                        }
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewBoardDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (renamingBoard != null) {
        val target = renamingBoard!!
        AlertDialog(
            onDismissRequest = { renamingBoard = null },
            title = { Text(strings.boardRenameTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text(strings.nameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            onRenameBoard(target.id, clean)
                            renamingBoard = null
                        }
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingBoard = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        val savedLabel = if (boards.size == 1) strings.boardSavedSingular else strings.boardSavedPlural
        val activeBoard = boards.firstOrNull { it.id == activeBoardId }

        @Composable
        fun BoardsLazyList(listModifier: Modifier, padding: PaddingValues) {
            LazyColumn(
                modifier = listModifier,
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(boards, key = { it.id }) { board ->
                    val isActive = board.id == activeBoardId
                    Card(
                        onClick = { onSelectBoard(board.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.surfaceContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0E0E11),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(52.dp)
                            ) {
                                val thumb = board.items.firstOrNull()
                                if (thumb != null) {
                                    when {
                                        thumb.isYouTubeCard -> {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                AsyncImage(
                                                    model = YouTubeUrlParser.thumbnailUrl(thumb.youtubeVideoId.orEmpty()),
                                                    contentDescription = thumb.youtubeTitle ?: strings.youtubeVideoBadge,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.SmartDisplay,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFF1A1A),
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .size(20.dp)
                                                )
                                            }
                                        }
                                        thumb.isFbxModel -> {
                                            FbxStaticThumbnail(
                                                filePath = thumb.filePath,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            val ctx = LocalContext.current
                                            val thumbReq = remember(thumb.filePath) {
                                                ImageRequest.Builder(ctx)
                                                    .data(File(thumb.filePath))
                                                    .size(180)
                                                    .precision(Precision.INEXACT)
                                                    .memoryCacheKey("board_thumb_${thumb.filePath}_180")
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = thumbReq,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Dashboard,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("board_library_item_counts_${board.id}"),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = board.localizedName(strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${board.items.size} ${strings.boardImagesWord}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${board.notes.size} ${strings.boardNotesWord}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    nameInput = board.localizedName(strings)
                                    renamingBoard = board
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.boardRenameTitle)
                            }

                            IconButton(
                                onClick = { onDuplicateBoard(board.id) },
                                modifier = Modifier.testTag("board_duplicate_${board.id}")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateLabel)
                            }

                            if (boards.size > 1) {
                                IconButton(onClick = { pendingDeleteBoard = board }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn)
                                }
                            }
                        }
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            val isCompactLandscape = maxWidth > maxHeight && maxHeight < 500.dp
            val maxSheetHeight = if (isCompactLandscape) (maxHeight * 0.92f).coerceAtLeast(240.dp) else 560.dp

            if (isCompactLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight()
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.boardLibraryTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${boards.size} $savedLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                                }
                            }
                            Button(
                                onClick = {
                                    nameInput = ""
                                    showNewBoardDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.boardCreateNewBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (onSendBoardToCards != null && activeBoard != null && activeBoard.items.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.sharedLibrariesTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        onSendBoardToCards()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.sendToCardsBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxHeight()
                    )

                    BoardsLazyList(
                        listModifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight(),
                        padding = PaddingValues(vertical = 6.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.boardLibraryTitle,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${boards.size} $savedLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Button(
                            onClick = {
                                nameInput = ""
                                showNewBoardDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.boardCreateNewBtn)
                        }
                    }

                    BoardsLazyList(
                        listModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        padding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    )

                    if (onSendBoardToCards != null && activeBoard != null && activeBoard.items.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.sharedLibrariesTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    onSendBoardToCards()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.sendToCardsBtn, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardNoteEditorDialog(
    initialNote: BoardNoteItem?,
    onDismiss: () -> Unit,
    onSave: (
        text: String,
        colorHex: String,
        fontSizeSp: Float,
        textAlign: String,
        isBold: Boolean,
        isItalic: Boolean,
        textColorHex: String
    ) -> Unit
) {
    var text by remember(initialNote) { mutableStateOf(initialNote?.text ?: "") }
    var colorHex by remember(initialNote) {
        mutableStateOf(initialNote?.colorHex ?: "#25272F")
    }
    var fontSizeSp by remember(initialNote) { mutableFloatStateOf(initialNote?.fontSizeSp ?: 14f) }
    var textAlign by remember(initialNote) { mutableStateOf(initialNote?.textAlign ?: "START") }
    var isBold by remember(initialNote) { mutableStateOf(initialNote?.isBold ?: false) }
    var isItalic by remember(initialNote) { mutableStateOf(initialNote?.isItalic ?: false) }
    var textColorHex by remember(initialNote) {
        mutableStateOf(initialNote?.textColorHex ?: "#FFFFFF")
    }

    val strings = LocalStudioStrings.current
    val previewBg = colorHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceContainer
    val previewFg = textColorHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.onSurface

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialNote == null) strings.boardNewNoteTitle else strings.boardEditNoteTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = previewBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = text.ifBlank { strings.boardNotePreviewHint },
                        color = previewFg.copy(alpha = if (text.isBlank()) 0.55f else 1f),
                        fontSize = fontSizeSp.sp,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                        textAlign = when (textAlign) {
                            "CENTER" -> TextAlign.Center
                            "END" -> TextAlign.End
                            else -> TextAlign.Start
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 240) text = it },
                    label = { Text(strings.boardNoteTextLabel) },
                    placeholder = { Text(strings.boardNoteTextPlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.boardNoteSizeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${fontSizeSp.roundToInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = fontSizeSp,
                        onValueChange = { fontSizeSp = it },
                        valueRange = 11f..28f,
                        steps = 16
                    )
                }

                Text(
                    text = strings.boardNoteStyleAlignLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isBold = !isBold },
                        colors = if (isBold) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        }
                    ) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = strings.boldLabel)
                    }
                    IconButton(
                        onClick = { isItalic = !isItalic },
                        colors = if (isItalic) {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        }
                    ) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = strings.italicLabel)
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { textAlign = "START" },
                        colors = if (textAlign == "START") {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = strings.alignLeftDesc)
                    }
                    IconButton(
                        onClick = { textAlign = "CENTER" },
                        colors = if (textAlign == "CENTER") {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        }
                    ) {
                        Icon(Icons.Rounded.FormatAlignCenter, contentDescription = strings.alignCenterDesc)
                    }
                    IconButton(
                        onClick = { textAlign = "END" },
                        colors = if (textAlign == "END") {
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, contentDescription = strings.alignRightDesc)
                    }
                }

                Text(
                    text = strings.boardNoteTextColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BoardNoteSwatches.textSwatches.forEach { hex ->
                        val ink = hex.toComposeColorOrNull() ?: Color.White
                        val selected = hex.equals(textColorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ink)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { textColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = ink.contrastingTextColor(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.boardNoteBgColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BoardNoteSwatches.swatches.forEach { hex ->
                        val bg = hex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceContainer
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = bg.contrastingTextColor(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onSave(text, colorHex, fontSizeSp, textAlign, isBold, isItalic, textColorHex)
                    }
                },
                enabled = text.isNotBlank()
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardGroupDialog(
    initialGroup: BoardGroupFrame?,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (title: String, colorHex: String) -> Unit
) {
    val strings = LocalStudioStrings.current
    var title by remember(initialGroup) {
        mutableStateOf(initialGroup?.title ?: strings.boardDefaultGroupName)
    }
    var colorHex by remember(initialGroup) {
        mutableStateOf(initialGroup?.colorHex ?: "#25272F")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialGroup == null) {
                    "${strings.boardGroupTitlePrefix} ($selectedCount)"
                } else {
                    strings.boardEditGroupTitle
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 36) title = it },
                    label = { Text(strings.boardGroupTitleLabel) },
                    placeholder = { Text(strings.boardGroupTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Text(
                    text = strings.boardGroupColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    BoardGroupSwatches.swatches.forEach { hex ->
                        val bg = hex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceContainer
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = bg.contrastingTextColor(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim().ifEmpty { strings.boardDefaultGroupName }
                    onConfirm(clean, colorHex)
                }
            ) {
                Text(if (initialGroup == null) strings.boardGroupBtn else strings.saveBtn)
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
fun BoardFullscreenDialog(
    visible: Boolean,
    item: BoardImageItem?,
    grayscaleFilter: ColorFilter?,
    showBlurToggle: Boolean = true,
    hideFilterSavePngButtons: Boolean = false,
    onDismiss: () -> Unit,
    onToggleMirror: () -> Unit,
    onRotate: () -> Unit,
    onToggleGrayscale: () -> Unit,
    onCyclePixelDim: () -> Unit,
    onToggleBlur: () -> Unit = {},
    onExportPixelPng: () -> Unit,
    onExportBlurPng: () -> Unit = {}
) {
    val strings = LocalStudioStrings.current
    val activeId = item?.id.orEmpty()
    var zoom by remember(activeId) { mutableFloatStateOf(1f) }
    var panX by remember(activeId) { mutableFloatStateOf(0f) }
    var panY by remember(activeId) { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    StudioOverlayPortal(
        key = "board_fullscreen",
        visible = visible && item != null,
        onDismiss = onDismiss
    ) {
        val currentItem = item ?: return@StudioOverlayPortal
        BackHandler { onDismiss() }

        val isFsYouTube = currentItem.isYouTubeCard
        val isFsFbx = currentItem.isFbxModel
        val isPix = !isFsYouTube && !isFsFbx && isValidPixelGridCode(currentItem.pixelDim)
        val isBlurred = !isFsYouTube && !isFsFbx && showBlurToggle && currentItem.blurRadius > 0.5f

        val initialPixel = remember(currentItem.filePath, currentItem.pixelDim, isPix) {
            if (isPix) {
                PixelatedImageHelper.getCachedPixelatedFromFile(currentItem.filePath, currentItem.pixelDim)
                    ?.let { it.bitmap.asImageBitmap() to it.aspectRatio }
            } else {
                null
            }
        }
        val pixelBitmap by produceState<Pair<ImageBitmap, Float>?>(
            initialValue = initialPixel,
            currentItem.filePath,
            currentItem.pixelDim,
            isPix
        ) {
            value = if (isPix) {
                PixelatedImageHelper.loadPixelatedFromFile(currentItem.filePath, currentItem.pixelDim)
                    ?.let { it.bitmap.asImageBitmap() to it.aspectRatio }
            } else {
                null
            }
        }

        val initialBlur = remember(
            currentItem.filePath,
            currentItem.blurRadius,
            currentItem.cropLeft,
            currentItem.cropTop,
            currentItem.cropRight,
            currentItem.cropBottom,
            isBlurred
        ) {
            if (isBlurred) {
                PixelatedImageHelper.getCachedBlurredFromFile(
                    filePath = currentItem.filePath,
                    radius = currentItem.blurRadius,
                    cropLeft = currentItem.cropLeft,
                    cropTop = currentItem.cropTop,
                    cropRight = currentItem.cropRight,
                    cropBottom = currentItem.cropBottom
                )?.asImageBitmap()
            } else {
                null
            }
        }
        val blurBitmap by produceState<ImageBitmap?>(
            initialValue = initialBlur,
            currentItem.filePath,
            currentItem.blurRadius,
            currentItem.cropLeft,
            currentItem.cropTop,
            currentItem.cropRight,
            currentItem.cropBottom,
            isBlurred
        ) {
            value = if (isBlurred) {
                PixelatedImageHelper.loadBlurredFromFile(
                    filePath = currentItem.filePath,
                    radius = currentItem.blurRadius,
                    cropLeft = currentItem.cropLeft,
                    cropTop = currentItem.cropTop,
                    cropRight = currentItem.cropRight,
                    cropBottom = currentItem.cropBottom
                )?.asImageBitmap()
            } else {
                null
            }
        }

        val isGifCandidate = !isFsYouTube &&
            !isFsFbx &&
            !isPix &&
            !isBlurred &&
            currentItem.filePath.isNotBlank() &&
            ImageFormatUtils.isAnimatedFile(currentItem.filePath)

        var decodedGif by remember(currentItem.id, currentItem.filePath, isGifCandidate) {
            mutableStateOf<DecodedGifFrames?>(null)
        }
        var gifIsPlaying by remember(currentItem.id, currentItem.filePath) { mutableStateOf(true) }
        var gifFrameIndex by remember(currentItem.id, currentItem.filePath) { mutableIntStateOf(0) }

        LaunchedEffect(currentItem.filePath, isGifCandidate) {
            if (!isGifCandidate) {
                decodedGif?.recycle()
                decodedGif = null
                return@LaunchedEffect
            }
            val result = decodeAnimatedGifFrames(currentItem.filePath)
            decodedGif?.recycle()
            decodedGif = result
            gifFrameIndex = 0
        }

        DisposableEffect(decodedGif) {
            val active = decodedGif
            onDispose { active?.recycle() }
        }

        LaunchedEffect(decodedGif, gifIsPlaying) {
            val gif = decodedGif ?: return@LaunchedEffect
            if (!gifIsPlaying || gif.count < 2) return@LaunchedEffect
            while (true) {
                val safeIdx = GifFrameMath.clampFrameIndex(gifFrameIndex, gif.count)
                val waitMs = gif.delaysMs.getOrElse(safeIdx) { GifFrameMath.DEFAULT_FRAME_DELAY_MS }
                    .coerceAtLeast(GifFrameMath.MIN_FRAME_DELAY_MS)
                    .toLong()
                kotlinx.coroutines.delay(waitMs)
                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, 1, gif.count)
            }
        }

        val canvasGestureMod = if (isFsYouTube || isFsFbx) {
            Modifier
        } else {
            Modifier
                .pointerInput(currentItem.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        }
                    )
                }
                .pointerInput(currentItem.id) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                        if (nextZoom > 1f) {
                            val factor = if (zoom > 0f) nextZoom / zoom else 1f
                            val c = Offset(
                                centroid.x - containerSize.width / 2f,
                                centroid.y - containerSize.height / 2f
                            )
                            panX = c.x - (c.x - panX) * factor + pan.x
                            panY = c.y - (c.y - panY) * factor + pan.y
                        } else {
                            panX = 0f
                            panY = 0f
                        }
                        zoom = nextZoom
                    }
                }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070709))
                .onSizeChanged { containerSize = it }
                .then(canvasGestureMod)
        ) {
            val normAngle = ((currentItem.rotationDeg % 180f) + 180f) % 180f
            val isSwapped = kotlin.math.abs(normAngle - 90f) < 35f
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val targetW = if (isSwapped) maxHeight else maxWidth
                val targetH = if (isSwapped) maxWidth else maxHeight

                val pxData = pixelBitmap
                val blData = blurBitmap
                if (isFsYouTube) {
                    var fsYtPlaying by remember(currentItem.id) { mutableStateOf(true) }
                    YouTubeCardPlayer(
                        videoId = currentItem.youtubeVideoId.orEmpty(),
                        label = currentItem.youtubeTitle.orEmpty(),
                        isPlaying = fsYtPlaying,
                        isInteractive = true,
                        onPlayRequest = { fsYtPlaying = true },
                        onStopRequest = { fsYtPlaying = false },
                        showControlsOverlay = false,
                        colorFilter = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 16.dp)
                            .aspectRatio(16f / 9f)
                    )
                } else if (isFsFbx) {
                    FbxModelViewer(
                        filePath = currentItem.filePath,
                        interactive = true,
                        showControls = true,
                        resolutionPx = 420,
                        resetOrbitLabel = strings.fbxResetOrbitLabel,
                        wireframeLabel = strings.fbxWireframeLabel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 56.dp)
                    )
                } else if (isPix) {
                    if (pxData != null) {
                        val (bmp, aspect) = pxData
                        val containerRatio = if (targetH.value > 0f) targetW.value / targetH.value else 1f
                        val drawW = if (containerRatio > aspect) targetH * aspect else targetW
                        val drawH = if (containerRatio > aspect) targetH else targetW / aspect
                        Image(
                            bitmap = bmp,
                            contentDescription = strings.cardsFullscreenDesc,
                            contentScale = ContentScale.FillBounds,
                            filterQuality = FilterQuality.None,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .requiredSize(width = drawW, height = drawH)
                                .graphicsLayer {
                                    translationX = panX
                                    translationY = panY
                                    scaleX = zoom * (if (currentItem.isMirrored) -1f else 1f)
                                    scaleY = zoom
                                    rotationZ = currentItem.rotationDeg
                                }
                        )
                    } else {
                        Box(modifier = Modifier.requiredSize(width = targetW, height = targetH).background(Color(0xFF070709)))
                    }
                } else if (isBlurred) {
                    if (blData != null) {
                        Image(
                            bitmap = blData,
                            contentDescription = strings.cardsFullscreenDesc,
                            contentScale = ContentScale.Fit,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .requiredSize(width = targetW, height = targetH)
                                .graphicsLayer {
                                    translationX = panX
                                    translationY = panY
                                    scaleX = zoom * (if (currentItem.isMirrored) -1f else 1f)
                                    scaleY = zoom
                                    rotationZ = currentItem.rotationDeg
                                }
                        )
                    } else {
                        Box(modifier = Modifier.requiredSize(width = targetW, height = targetH).background(Color(0xFF070709)))
                    }
                } else {
                    val activeGif = decodedGif?.takeIf { it.count >= 2 }
                    if (activeGif != null) {
                        val safeIdx = GifFrameMath.clampFrameIndex(gifFrameIndex, activeGif.count)
                        Image(
                            bitmap = activeGif.imageBitmaps[safeIdx],
                            contentDescription = strings.cardsFullscreenDesc,
                            contentScale = ContentScale.Fit,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .requiredSize(width = targetW, height = targetH)
                                .graphicsLayer {
                                    translationX = panX
                                    translationY = panY
                                    scaleX = zoom * (if (currentItem.isMirrored) -1f else 1f)
                                    scaleY = zoom
                                    rotationZ = currentItem.rotationDeg
                                }
                        )
                    } else if (currentItem.hasCrop) {
                        val ratio = currentItem.aspectRatio.coerceIn(0.20f, 5.0f)
                        val containerRatio = if (targetH.value > 0f) targetW.value / targetH.value else 1f
                        val drawW = if (containerRatio > ratio) targetH * ratio else targetW
                        val drawH = if (containerRatio > ratio) targetH else targetW / ratio
                        CroppedBoardImage(
                            filePath = currentItem.filePath,
                            cropLeft = currentItem.cropLeft,
                            cropTop = currentItem.cropTop,
                            cropRight = currentItem.cropRight,
                            cropBottom = currentItem.cropBottom,
                            contentDescription = strings.cardsFullscreenDesc,
                            colorFilter = grayscaleFilter,
                            filterQuality = FilterQuality.Medium,
                            maxDecodePx = 2048,
                            modifier = Modifier
                                .requiredSize(width = drawW, height = drawH)
                                .graphicsLayer {
                                    translationX = panX
                                    translationY = panY
                                    scaleX = zoom * (if (currentItem.isMirrored) -1f else 1f)
                                    scaleY = zoom
                                    rotationZ = currentItem.rotationDeg
                                }
                        )
                    } else {
                        val ctx = LocalContext.current
                        val fsReq = remember(currentItem.filePath) {
                            ImageRequest.Builder(ctx)
                                .data(File(currentItem.filePath))
                                .size(1800)
                                .precision(Precision.INEXACT)
                                .memoryCacheKey("board_fs_${currentItem.filePath}_1800")
                                .placeholderMemoryCacheKey("${currentItem.filePath}_high")
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = fsReq,
                            contentDescription = strings.cardsFullscreenDesc,
                            contentScale = ContentScale.Fit,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .requiredSize(width = targetW, height = targetH)
                                .graphicsLayer {
                                    translationX = panX
                                    translationY = panY
                                    scaleX = zoom * (if (currentItem.isMirrored) -1f else 1f)
                                    scaleY = zoom
                                    rotationZ = currentItem.rotationDeg
                                }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeGif = decodedGif?.takeIf { it.count >= 2 }
                    if (activeGif != null) {
                        GifScrubberControlBar(
                            frameCount = activeGif.count,
                            currentFrameIndex = gifFrameIndex,
                            isPlaying = gifIsPlaying,
                            onTogglePlay = { gifIsPlaying = !gifIsPlaying },
                            onStepPrev = {
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, -1, activeGif.count)
                            },
                            onStepNext = {
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.stepFrameIndex(gifFrameIndex, 1, activeGif.count)
                            },
                            onSeekFrame = { target ->
                                gifIsPlaying = false
                                gifFrameIndex = GifFrameMath.clampFrameIndex(target, activeGif.count)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                        )
                    }

                    if (!isFsYouTube && !isFsFbx) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleMirror) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = strings.cardsMirrorDesc,
                                tint = if (currentItem.isMirrored) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        IconButton(onClick = onRotate) {
                            Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = strings.cardsRotateDesc, tint = Color.White)
                        }
                        IconButton(onClick = onToggleGrayscale) {
                            Icon(
                                imageVector = Icons.Rounded.Contrast,
                                contentDescription = strings.cardsGrayscaleDesc,
                                tint = if (currentItem.isGrayscale) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        Surface(
                            onClick = onCyclePixelDim,
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPix) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridOn,
                                    contentDescription = strings.cardsPixelationDesc,
                                    tint = if (isPix) MaterialTheme.colorScheme.primary else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isPix) {
                                    Text(
                                        text = formatPixelGridLabel(currentItem.pixelDim),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (isPix && !hideFilterSavePngButtons) {
                            IconButton(onClick = onExportPixelPng) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = strings.exportPixelPngDesc,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (showBlurToggle) {
                            IconButton(onClick = onToggleBlur) {
                                Icon(
                                    imageVector = Icons.Rounded.BlurOn,
                                    contentDescription = strings.blurChipLabel,
                                    tint = if (isBlurred) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                            if (isBlurred && !hideFilterSavePngButtons) {
                                IconButton(onClick = onExportBlurPng) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = strings.exportBlurPngDesc,
                                        tint = MaterialTheme.colorScheme.primary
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
