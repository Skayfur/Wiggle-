package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.model.FAN_STACK_ID
import com.example.model.ImportedFontItem
import com.example.model.POMODORO_STACK_ID
import com.example.model.ReferenceStackWorkspace
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceLibrarySheet(
    stacks: List<ReferenceStackWorkspace>,
    activeStackId: String,
    importedFonts: List<ImportedFontItem> = emptyList(),
    onSelectStack: (String) -> Unit,
    onCreateStack: (String) -> Unit,
    onRenameStack: (String, String) -> Unit,
    onDuplicateStack: (String) -> Unit = {},
    onDeleteStack: (String) -> Unit,
    onSendStackToBoard: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewStackDialog by remember { mutableStateOf(false) }
    var renamingStack by remember { mutableStateOf<ReferenceStackWorkspace?>(null) }
    var pendingDeleteStack by remember { mutableStateOf<ReferenceStackWorkspace?>(null) }
    var nameInput by remember { mutableStateOf("") }

    pendingDeleteStack?.let { target ->
        ConfirmDeleteDialog(
            title = "${strings.deleteBtn}: ${target.localizedName(strings)}",
            onConfirm = {
                onDeleteStack(target.id)
                pendingDeleteStack = null
            },
            onDismiss = { pendingDeleteStack = null }
        )
    }

    if (showNewStackDialog) {
        AlertDialog(
            onDismissRequest = { showNewStackDialog = false },
            title = { Text(strings.cardsNewStackTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text(strings.cardsStackNameLabel) },
                    placeholder = { Text(strings.cardsStackNamePlaceholder) },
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
                            onCreateStack(clean)
                            nameInput = ""
                            showNewStackDialog = false
                            onDismiss()
                        }
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewStackDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (renamingStack != null) {
        val target = renamingStack!!
        AlertDialog(
            onDismissRequest = { renamingStack = null },
            title = { Text(strings.cardsRenameStackTitle) },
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
                            onRenameStack(target.id, clean)
                            renamingStack = null
                        }
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingStack = null }) {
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
        val activeStack = stacks.firstOrNull { it.id == activeStackId }
        val savedLabel = if (stacks.size == 1) strings.cardsSavedStackSingular else strings.cardsSavedStackPlural

        @Composable
        fun StacksLazyList(listModifier: Modifier, padding: PaddingValues) {
            LazyColumn(
                modifier = listModifier,
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stacks, key = { it.id }) { stack ->
                    val isActive = stack.id == activeStackId
                    Card(
                        onClick = { onSelectStack(stack.id) },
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
                                val thumb = stack.cards.firstOrNull()
                                val thumbTextCard = thumb?.textCard
                                if (thumbTextCard != null) {
                                    val ratio = thumbTextCard.aspectRatio.coerceIn(0.45f, 2.2f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StyledTextCardContent(
                                            card = thumbTextCard,
                                            importedFonts = importedFonts,
                                            modifier = Modifier.aspectRatio(
                                                ratio = ratio,
                                                matchHeightConstraintsFirst = ratio < 1f
                                            )
                                        )
                                    }
                                } else if (thumb != null && thumb.isYouTubeCard) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = com.example.model.YouTubeUrlParser.thumbnailUrl(thumb.youtubeVideoId.orEmpty()),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xE6CC0000),
                                            modifier = Modifier.size(width = 22.dp, height = 16.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                } else if (thumb != null && thumb.filePath.isNotBlank()) {
                                    AsyncImage(
                                        model = File(thumb.filePath),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stack.localizedName(strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val countLabel = if (stack.cards.size == 1) strings.cardsCardSingular else strings.cardsCardPlural
                                Text(
                                    text = "${stack.cards.size} $countLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    onDuplicateStack(stack.id)
                                    onDismiss()
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateLabel)
                            }

                            IconButton(
                                onClick = {
                                    nameInput = stack.localizedName(strings)
                                    renamingStack = stack
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.cardsRenameStackTitle)
                            }

                            if (stacks.size > 1 && stack.id != POMODORO_STACK_ID && stack.id != FAN_STACK_ID) {
                                IconButton(onClick = { pendingDeleteStack = stack }) {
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
                                        text = strings.cardsLibraryTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${stacks.size} $savedLabel",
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
                                    showNewStackDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.cardsCreateStackBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (onSendStackToBoard != null && activeStack != null && activeStack.cards.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.sharedLibrariesTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        onSendStackToBoard()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.sendToBoardBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxHeight()
                    )

                    StacksLazyList(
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
                                text = strings.cardsLibraryTitle,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${stacks.size} $savedLabel",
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
                                showNewStackDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.cardsCreateStackBtn)
                        }
                    }

                    StacksLazyList(
                        listModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        padding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    )

                    if (onSendStackToBoard != null && activeStack != null && activeStack.cards.isNotEmpty()) {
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
                                    onSendStackToBoard()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.sendToBoardBtn, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
