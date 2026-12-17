package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.data.LocalStudioStrings
import com.example.data.localizedLabel
import com.example.model.ArtistWheel
import com.example.model.RouletteShapeMode
import com.example.model.UiState
import com.example.model.toHexRgb
import com.example.ui.components.RouletteWheelCanvas
import com.example.ui.components.WordColorPickerDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouletteScreen(
    wheelsState: UiState<List<ArtistWheel>>,
    selectedWheelId: String?,
    lastWinningWord: String?,
    isSpinning: Boolean,
    lockedWordsByWheel: Map<String, Set<String>>,
    autoLockAfterSpin: Boolean,
    useAsteriskPointer: Boolean = true,
    showDividers: Boolean = true,
    wheelShape: RouletteShapeMode = RouletteShapeMode.WAVY,
    syncedSliceColors: List<Color>? = null,
    onSelectWheel: (String) -> Unit,
    onSpinStarted: () -> Unit,
    onSpinCompleted: (ArtistWheel, String) -> Unit,
    onAddWord: (ArtistWheel, String) -> Unit,
    onUpdateWordColor: (ArtistWheel, Int, String) -> Unit,
    onRemoveWord: (ArtistWheel, String) -> Unit,
    onShuffleWords: (ArtistWheel) -> Unit,
    onToggleAutoLock: () -> Unit,
    onToggleWordLock: (String, String) -> Unit,
    onUnlockAllWords: (String) -> Unit,
    onSaveQuickPractice: (ArtistWheel, String) -> Unit,
    onStartPracticeTimer: (ArtistWheel, String) -> Unit,
    onOpenNewWheel: () -> Unit,
    onEditWheel: (ArtistWheel) -> Unit,
    onDuplicateWheel: (String) -> Unit = {},
    onDeleteWheel: (String) -> Unit,
    onRestoreStarters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    var spinTriggerCount by remember { mutableIntStateOf(0) }
    var newWordInput by remember { mutableStateOf("") }
    var colorPickerTarget by remember { mutableStateOf<Pair<ArtistWheel, Int>?>(null) }
    var showDecksSheet by remember { mutableStateOf(false) }
    var pendingDeleteWord by remember { mutableStateOf<Pair<ArtistWheel, String>?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    pendingDeleteWord?.let { (wheel, word) ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = "${strings.deleteBtn}: $word",
            onConfirm = {
                onRemoveWord(wheel, word)
                pendingDeleteWord = null
            },
            onDismiss = { pendingDeleteWord = null }
        )
    }

    if (colorPickerTarget != null) {
        val (wheel, wordIdx) = colorPickerTarget!!
        if (wordIdx in wheel.words.indices) {
            WordColorPickerDialog(
                word = wheel.words[wordIdx],
                initialColor = wheel.colorForIndex(wordIdx),
                onDismiss = { colorPickerTarget = null },
                onColorSelected = { chosen ->
                    onUpdateWordColor(wheel, wordIdx, chosen.toHexRgb())
                    colorPickerTarget = null
                }
            )
        } else {
            colorPickerTarget = null
        }
    }

    when (wheelsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.wheelLoadingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.wheelErrorTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = wheelsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        is UiState.Success -> {
            val wheels = wheelsState.data

            if (showDecksSheet) {
                DecksManagerSheet(
                    wheels = wheels,
                    selectedWheelId = selectedWheelId,
                    onSelectWheel = onSelectWheel,
                    onCreateWheel = onOpenNewWheel,
                    onEditWheel = onEditWheel,
                    onDuplicateWheel = onDuplicateWheel,
                    onDeleteWheel = onDeleteWheel,
                    onRestoreStarters = onRestoreStarters,
                    onDismiss = { showDecksSheet = false }
                )
            }

            if (wheels.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 400.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = strings.wheelEmptyTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.wheelEmptyDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilledTonalButton(onClick = onRestoreStarters) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.loadIdeasBtn)
                            }
                            Button(onClick = onOpenNewWheel) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.newDeckBtn)
                            }
                        }
                    }
                }
                return
            }

            val activeWheel = remember(wheels, selectedWheelId) {
                wheels.firstOrNull { it.id == selectedWheelId } ?: wheels.first()
            }
            val effectivePaletteColors = remember(syncedSliceColors) {
                syncedSliceColors?.takeIf { it.isNotEmpty() }
            }
            fun colorForWordIndex(index: Int): Color =
                effectivePaletteColors?.let { it[index % it.size] } ?: activeWheel.colorForIndex(index)

            val lockedSet = lockedWordsByWheel[activeWheel.id].orEmpty()
            val unlockedIndexedWords = remember(activeWheel, lockedSet, effectivePaletteColors) {
                activeWheel.words.mapIndexedNotNull { idx, word ->
                    if (word in lockedSet) null else word to colorForWordIndex(idx)
                }
            }
            val unlockedWords = remember(unlockedIndexedWords) { unlockedIndexedWords.map { it.first } }
            val unlockedColors = remember(unlockedIndexedWords) { unlockedIndexedWords.map { it.second } }

            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val isCompactOrSquare = kotlin.math.abs(maxWidth.value - maxHeight.value) < 160f || maxHeight < 620.dp
                val wheelHeight = if (isCompactOrSquare) {
                    minOf(maxWidth * 0.65f, maxHeight * 0.42f, 240.dp).coerceAtLeast(180.dp)
                } else {
                    276.dp
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = if (isCompactOrSquare) 12.dp else 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Header showing Ruleta title, active deck subtitle & circular icon actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = strings.tabRoulette,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeWheel.title} · ${unlockedWords.size}/${activeWheel.words.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { showDecksSheet = true },
                            enabled = !isSpinning,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("open_decks_manager_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = strings.decksBtn,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { onEditWheel(activeWheel) },
                            enabled = !isSpinning,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("edit_active_wheel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.editWheelTitle,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (unlockedWords.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .height(290.dp)
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = strings.allWordsLockedTitle,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.allWordsLockedDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = { onUnlockAllWords(activeWheel.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("unlock_all_empty_button")
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.unlockAllBtn)
                            }
                        }
                    }
                } else {
                    RouletteWheelCanvas(
                        words = unlockedWords,
                        sliceColors = unlockedColors,
                        palette = activeWheel.paletteEnum,
                        isSpinning = isSpinning,
                        spinTriggerCount = spinTriggerCount,
                        useAsteriskPointer = useAsteriskPointer,
                        showDividers = showDividers,
                        wheelShape = wheelShape,
                        onSpinRequested = {
                            if (!isSpinning && unlockedWords.isNotEmpty()) {
                                spinTriggerCount++
                            }
                        },
                        onSpinStarted = onSpinStarted,
                        onSpinFinished = { winner ->
                            onSpinCompleted(activeWheel, winner)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 350.dp)
                            .height(wheelHeight)
                            .padding(horizontal = 16.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (!isSpinning && unlockedWords.isNotEmpty()) {
                            spinTriggerCount++
                        }
                    },
                    enabled = !isSpinning && unlockedWords.isNotEmpty(),
                    modifier = Modifier
                        .widthIn(min = 188.dp)
                        .height(44.dp)
                        .testTag("spin_cta_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PieChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSpinning) strings.spinningBtn else strings.spinWheelBtn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Minimalist Winning Prompt Reveal Card
                AnimatedVisibility(
                    visible = lastWinningWord != null && !isSpinning,
                    enter = fadeIn(tween(260)) +
                        scaleIn(
                            initialScale = 0.92f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        ) +
                        expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val prompt = lastWinningWord.orEmpty()
                    val winIdx = activeWheel.words.indexOf(prompt)
                    val winAccent = if (winIdx >= 0) colorForWordIndex(winIdx) else MaterialTheme.colorScheme.primary

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("winning_prompt_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        border = BorderStroke(1.dp, winAccent.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(winAccent)
                                )
                                Text(
                                    text = if (prompt in lockedSet) strings.lockedBadge else strings.selectedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            AnimatedContent(
                                targetState = prompt,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "winningWordSwap"
                            ) { word ->
                                Text(
                                    text = word,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onStartPracticeTimer(activeWheel, prompt) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_timer_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.practiceBtn, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { onSaveQuickPractice(activeWheel, prompt) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_quick_practice_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(strings.saveBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Compact Words, Per-Word Colors, Lock & Shuffle Panel
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.wordsLabel} (${activeWheel.words.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedButton(
                                onClick = { onShuffleWords(activeWheel) },
                                enabled = !isSpinning && activeWheel.words.size > 1,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("shuffle_words_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.shuffleBtn, maxLines = 1, softWrap = false)
                            }
                        }

                        // Auto-lock toggle + Unlock all bar
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = autoLockAfterSpin,
                                onClick = onToggleAutoLock,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (autoLockAfterSpin) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = strings.lockOnSpinChip,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("auto_lock_chip")
                            )

                            if (lockedSet.isNotEmpty()) {
                                AssistChip(
                                    onClick = { onUnlockAllWords(activeWheel.id) },
                                    enabled = !isSpinning,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "${strings.unlockShortBtn} (${lockedSet.size})",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier.testTag("unlock_all_words_chip")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newWordInput,
                                onValueChange = { newWordInput = it },
                                placeholder = { Text(strings.addWordPlaceholder) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (newWordInput.isNotBlank()) {
                                            onAddWord(activeWheel, newWordInput)
                                            newWordInput = ""
                                            keyboardController?.hide()
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_word_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            FilledIconButton(
                                onClick = {
                                    if (newWordInput.isNotBlank()) {
                                        onAddWord(activeWheel, newWordInput)
                                        newWordInput = ""
                                        keyboardController?.hide()
                                    }
                                },
                                enabled = !isSpinning && newWordInput.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("quick_add_word_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.addBtn
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeWheel.words.forEachIndexed { idx, word ->
                                val chipColor = colorForWordIndex(idx)
                                val isWinner = word == lastWinningWord
                                val isLocked = word in lockedSet
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isWinner) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = if (isWinner) 1.5.dp else 1.dp,
                                        color = if (isWinner) chipColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .alpha(if (isLocked) 0.55f else 1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isSpinning) {
                                            colorPickerTarget = activeWheel to idx
                                        }
                                        .testTag("word_chip_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(chipColor)
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape
                                                )
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (isLocked) TextDecoration.LineThrough else null,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        IconButton(
                                            onClick = { if (!isSpinning) onToggleWordLock(activeWheel.id, word) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (isLocked) "${strings.unlockShortBtn} $word" else "${strings.lockedBadge} $word",
                                                tint = if (isLocked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { if (!isSpinning) pendingDeleteWord = activeWheel to word },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "${strings.deleteBtn} $word",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
