package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.data.localizedLabel
import com.example.model.ArtistWheel
import com.example.model.StarterArtistDecks
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import com.example.model.toComposeColorOrNull
import com.example.model.toHexRgb

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WheelEditorDialog(
    initialWheel: ArtistWheel?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ) -> Unit
) {
    val strings = LocalStudioStrings.current
    var title by remember(initialWheel) { mutableStateOf(initialWheel?.title ?: "") }
    var category by remember(initialWheel) {
        mutableStateOf(initialWheel?.categoryEnum ?: WheelCategory.CUSTOM)
    }
    var palette by remember(initialWheel) {
        mutableStateOf(initialWheel?.paletteEnum ?: WheelPalette.TERRACOTTA)
    }
    val wordPairs = remember(initialWheel) {
        mutableStateListOf<Pair<String, String>>().apply {
            if (initialWheel != null) {
                initialWheel.words.forEachIndexed { idx, w ->
                    add(w to initialWheel.hexForIndex(idx))
                }
            }
        }
    }
    var wordInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var editingColorIndex by remember { mutableIntStateOf(-1) }
    var pendingDeleteWordIdx by remember { mutableStateOf<Int?>(null) }

    pendingDeleteWordIdx?.let { idx ->
        if (idx in wordPairs.indices) {
            val targetWord = wordPairs[idx].first
            ConfirmDeleteDialog(
                title = "${strings.deleteBtn}: $targetWord",
                onConfirm = {
                    if (idx in wordPairs.indices) {
                        wordPairs.removeAt(idx)
                    }
                    pendingDeleteWordIdx = null
                },
                onDismiss = { pendingDeleteWordIdx = null }
            )
        } else {
            pendingDeleteWordIdx = null
        }
    }

    if (editingColorIndex in wordPairs.indices) {
        val (targetWord, targetHex) = wordPairs[editingColorIndex]
        val initialColor = targetHex.toComposeColorOrNull() ?: palette.sliceColors.first()
        WordColorPickerDialog(
            word = targetWord,
            initialColor = initialColor,
            onDismiss = { editingColorIndex = -1 },
            onColorSelected = { chosenColor ->
                wordPairs[editingColorIndex] = targetWord to chosenColor.toHexRgb()
                editingColorIndex = -1
            }
        )
    }

    fun nextColorHex(index: Int): String =
        palette.sliceColors[index % palette.sliceColors.size].toHexRgb()

    fun addPendingWords() {
        val parsed = wordInput
            .split(",", "\n")
            .map { it.trim().take(40) }
            .filter { it.isNotEmpty() }
        if (parsed.isNotEmpty()) {
            parsed.forEach { w ->
                if (wordPairs.size < 40 && wordPairs.none { it.first == w }) {
                    wordPairs.add(w to nextColorHex(wordPairs.size))
                }
            }
            wordInput = ""
            validationError = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initialWheel == null) strings.newWheelTitle else strings.editWheelTitle,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 50) {
                            title = it
                            validationError = null
                        }
                    },
                    label = { Text(strings.deckNameLabel) },
                    placeholder = { Text(strings.deckNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wheel_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = strings.categoryLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WheelCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.localizedLabel(strings)) }
                        )
                    }
                }

                Text(
                    text = strings.basePaletteLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPalette.entries.forEach { p ->
                        val isSelected = palette == p
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { palette = p }
                                .padding(4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    )
                            ) {
                                p.sliceColors.take(3).forEach { sliceColor ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .background(sliceColor)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = p.localizedLabel(strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "${strings.wordsLabel} (${wordPairs.size}/40) · ${strings.wordsColorHint}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = wordInput,
                        onValueChange = { wordInput = it },
                        label = { Text(strings.addWordsCommaLabel) },
                        placeholder = { Text(strings.addWordsPlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wheel_word_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { addPendingWords() },
                        modifier = Modifier.testTag("wheel_add_word_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.addBtn
                        )
                    }
                }

                if (wordPairs.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        wordPairs.forEachIndexed { idx, (w, hex) ->
                            val dotColor = hex.toComposeColorOrNull() ?: Color.Gray
                            InputChip(
                                selected = false,
                                onClick = { editingColorIndex = idx },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            )
                                    )
                                },
                                label = { Text(w) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { pendingDeleteWordIdx = idx },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "${strings.deleteBtn} $w",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    addPendingWords()
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        validationError = strings.errWheelNameRequired
                    } else if (wordPairs.isEmpty()) {
                        validationError = strings.errWheelWordRequired
                    } else {
                        onSave(
                            cleanTitle,
                            category,
                            wordPairs.map { it.first },
                            wordPairs.map { it.second },
                            palette
                        )
                    }
                },
                modifier = Modifier.testTag("save_wheel_button")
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
