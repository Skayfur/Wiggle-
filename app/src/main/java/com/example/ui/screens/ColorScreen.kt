package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LocalStudioStrings
import com.example.data.localizedLabel
import com.example.model.BuiltInStudioPalettes
import com.example.model.ColorHarmonyEngine
import com.example.model.ColorHarmonyMode
import com.example.model.SavedColorPalette
import com.example.model.contrastingTextColor
import com.example.model.toComposeColorOrNull
import com.example.ui.components.ColorPalettePngExporter
import com.example.ui.components.CustomHexColorPickerDialog
import com.example.ui.components.PixelatedImageHelper
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ColorScreen(
    savedPalettes: List<SavedColorPalette>,
    onSavePalette: (String, String, List<String>) -> Unit,
    onDeletePalette: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current

    var baseHue by remember { mutableFloatStateOf(28f) }
    var baseSat by remember { mutableFloatStateOf(0.72f) }
    var baseVal by remember { mutableFloatStateOf(0.88f) }
    var harmonyMode by remember { mutableStateOf(ColorHarmonyMode.ANALOGOUS) }
    var paletteColors by remember {
        mutableStateOf(
            ColorHarmonyEngine.generatePalette(28f, 0.72f, 0.88f, ColorHarmonyMode.ANALOGOUS)
        )
    }
    var selectedSlotIndex by remember { mutableIntStateOf(15) }
    var lockedSlots by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }

    var extractedImageUri by remember { mutableStateOf<Uri?>(null) }
    var extractGridDim by remember { mutableIntStateOf(0) } // 0=full(30), 2..24 = pixelated matrix
    var extractedColors by remember { mutableStateOf<List<String>>(emptyList()) }
    var extractedPixelPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var paletteNameInput by remember { mutableStateOf("") }
    var pendingExportPayload by remember { mutableStateOf<Triple<String, String, List<String>>?>(null) }

    fun regenerateHarmony(
        hue: Float = baseHue,
        sat: Float = baseSat,
        valB: Float = baseVal,
        mode: ColorHarmonyMode = harmonyMode
    ) {
        val fresh = ColorHarmonyEngine.generatePalette(hue, sat, valB, mode)
        paletteColors = fresh.mapIndexed { idx, hex ->
            if (idx in lockedSlots) paletteColors.getOrElse(idx) { hex } else hex
        }
    }

    LaunchedEffect(extractedImageUri, extractGridDim) {
        val uri = extractedImageUri ?: return@LaunchedEffect
        if (extractGridDim in 2..24) {
            val res = PixelatedImageHelper.extractPaletteFromUri(context, uri, extractGridDim)
            if (res != null) {
                extractedPixelPreview = res.bitmap.asImageBitmap()
                extractedColors = res.paletteHex
            } else {
                onShowMessage(strings.extractErrorMsg)
            }
        } else {
            extractedPixelPreview = null
            ColorHarmonyEngine.extractPaletteFromUri(context, uri, count = 30)
                .onSuccess { colors -> extractedColors = colors }
                .onFailure { err ->
                    onShowMessage(err.localizedMessage ?: strings.extractErrorMsg)
                }
        }
    }

    val imageExtractorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                extractedImageUri = uri
            }
        }
    )

    val pngCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val payload = pendingExportPayload
            pendingExportPayload = null
            if (uri != null && payload != null) {
                scope.launch {
                    ColorPalettePngExporter.saveToGalleryOrUri(
                        context = context,
                        title = payload.first,
                        harmonyLabel = payload.second,
                        hexColors = payload.third,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { onShowMessage(it) }
                        .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    fun exportPalettePng(title: String, harmonyLabel: String, colors: List<String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            scope.launch {
                ColorPalettePngExporter.saveToGalleryOrUri(
                    context = context,
                    title = title,
                    harmonyLabel = harmonyLabel,
                    hexColors = colors,
                    targetUri = null,
                    successMessage = strings.pngExportSuccessMsg
                )
                    .onSuccess { onShowMessage(it) }
                    .onFailure { onShowMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
            }
        } else {
            pendingExportPayload = Triple(title, harmonyLabel, colors)
            pngCreateDocLauncher.launch("wiggle_palette_${System.currentTimeMillis()}.png")
        }
    }

    if (editingSlotIndex != null) {
        val idx = editingSlotIndex!!
        val currentHex = paletteColors.getOrElse(idx) { "#888888" }
        CustomHexColorPickerDialog(
            title = "#${idx + 1}",
            initialHex = currentHex,
            onDismiss = { editingSlotIndex = null },
            onSelectHex = { chosen ->
                paletteColors = paletteColors.toMutableList().apply {
                    if (idx in indices) set(idx, chosen)
                }
                lockedSlots = lockedSlots + idx
                selectedSlotIndex = idx
                chosen.toComposeColorOrNull()?.let { c ->
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                    baseHue = hsv[0]
                    baseSat = hsv[1]
                    baseVal = hsv[2]
                }
                editingSlotIndex = null
            }
        )
    }

    if (showSaveDialog) {
        val localizedHarmony = harmonyMode.localizedLabel(strings)
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(strings.savePalette) },
            text = {
                OutlinedTextField(
                    value = paletteNameInput,
                    onValueChange = { if (it.length <= 40) paletteNameInput = it },
                    label = { Text(strings.nameLabel) },
                    placeholder = { Text(localizedHarmony) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePalette(
                            paletteNameInput.ifBlank { localizedHarmony },
                            harmonyMode.name,
                            paletteColors
                        )
                        paletteNameInput = ""
                        showSaveDialog = false
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    val panelBg = MaterialTheme.colorScheme.surfaceContainerLow
    val safeSelectedIdx = selectedSlotIndex.coerceIn(0, (paletteColors.size - 1).coerceAtLeast(0))
    val activeHex = paletteColors.getOrElse(safeSelectedIdx) { "#888888" }
    val activeComposeColor = activeHex.toComposeColorOrNull() ?: Color.Gray
    val isActiveSlotLocked = safeSelectedIdx in lockedSlots

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
        val isCompactSquare = kotlin.math.abs(maxWidth.value - maxHeight.value) < 160f || maxHeight < 620.dp
        val portraitWheelSize = if (isCompactSquare) {
            minOf(maxWidth * 0.44f, maxHeight * 0.34f, 184.dp).coerceAtLeast(148.dp)
        } else {
            204.dp
        }
        val landscapeWheelSize = minOf(maxHeight * 0.44f, 180.dp).coerceAtLeast(140.dp)

        @Composable
        fun HeaderAndHarmonySection() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.colorTitle,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = strings.colorSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        imageExtractorLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("extract_palette_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ImageSearch,
                        contentDescription = strings.extractFromImage
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorHarmonyMode.entries.forEach { mode ->
                    val selected = harmonyMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = {
                            harmonyMode = mode
                            regenerateHarmony(mode = mode)
                        },
                        label = {
                            Text(
                                text = mode.localizedLabel(strings),
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("harmony_chip_${mode.name.lowercase()}")
                    )
                }
            }
        }

        @Composable
        fun WheelAndInspectorCard(wheelSize: androidx.compose.ui.unit.Dp) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = panelBg),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveColorWheel(
                        baseHue = baseHue,
                        baseSat = baseSat,
                        baseVal = baseVal,
                        harmonyMode = harmonyMode,
                        onHueSatChanged = { newHue, newSat ->
                            baseHue = newHue
                            baseSat = newSat
                            regenerateHarmony(hue = newHue, sat = newSat)
                        },
                        modifier = Modifier
                            .size(wheelSize)
                            .testTag("color_wheel_canvas")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.brightnessLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = baseVal,
                            onValueChange = { nextVal ->
                                baseVal = nextVal
                                regenerateHarmony(valB = nextVal)
                            },
                            valueRange = 0.2f..1f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(baseVal * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(activeComposeColor)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.activeColorLabel} · #${safeSelectedIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = activeHex.uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeHex))
                                    onShowMessage("${strings.copiedHex}: $activeHex")
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copiedHex,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    lockedSlots = if (isActiveSlotLocked) {
                                        lockedSlots - safeSelectedIdx
                                    } else {
                                        lockedSlots + safeSelectedIdx
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isActiveSlotLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = if (isActiveSlotLocked) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { editingSlotIndex = safeSelectedIdx },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        @Composable
        fun SwatchGridAndActionsCard() {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = panelBg),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProcreateSwatchGrid(
                        hexColors = paletteColors,
                        selectedIndex = safeSelectedIdx,
                        lockedSlots = lockedSlots,
                        onSelectSwatch = { idx, hex ->
                            selectedSlotIndex = idx
                            if (idx !in lockedSlots) {
                                hex.toComposeColorOrNull()?.let { c ->
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                    baseHue = hsv[0]
                                    baseSat = hsv[1].coerceAtLeast(0.05f)
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nextHue = Random.nextFloat() * 360f
                                val nextSat = 0.48f + Random.nextFloat() * 0.45f
                                val nextVal = 0.65f + Random.nextFloat() * 0.30f
                                baseHue = nextHue
                                baseSat = nextSat
                                baseVal = nextVal
                                regenerateHarmony(nextHue, nextSat, nextVal)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.randomHarmony, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = { showSaveDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_color_palette_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.saveBtn, maxLines = 1, softWrap = false)
                        }

                        Button(
                            onClick = {
                                val modeName = harmonyMode.localizedLabel(strings)
                                exportPalettePng("Wiggle · $modeName", modeName, paletteColors)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_color_png_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PNG", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        @Composable
        fun ExtractedAndSavedSection() {
            AnimatedVisibility(visible = extractedImageUri != null && extractedColors.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = panelBg),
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val pxThumb = extractedPixelPreview
                            if (extractGridDim in 2..24 && pxThumb != null) {
                                Image(
                                    bitmap = pxThumb,
                                    contentDescription = strings.extractedTitle,
                                    contentScale = ContentScale.Crop,
                                    filterQuality = FilterQuality.None,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                )
                            } else {
                                AsyncImage(
                                    model = extractedImageUri,
                                    contentDescription = strings.extractedTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.extractedTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${extractedColors.size} ${strings.swatchesWord}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf(0 to strings.pixelOffLabel) +
                                PixelatedImageHelper.allPresetDims.map { it to "${it}×${it}" }).forEach { (dim, label) ->
                                FilterChip(
                                    selected = extractGridDim == dim,
                                    onClick = { extractGridDim = dim },
                                    label = { Text(label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        ProcreateSwatchGrid(
                            hexColors = extractedColors,
                            selectedIndex = -1,
                            lockedSlots = emptySet(),
                            onSelectSwatch = { _, hex ->
                                clipboard.setText(AnnotatedString(hex))
                                onShowMessage("${strings.copiedHex}: $hex")
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    paletteColors = extractedColors
                                    lockedSlots = emptySet()
                                    selectedSlotIndex = 0
                                    extractedColors.firstOrNull()?.toComposeColorOrNull()?.let { c ->
                                        val hsv = FloatArray(3)
                                        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                        baseHue = hsv[0]
                                        baseSat = hsv[1]
                                        baseVal = hsv[2]
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.applyExtracted, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    exportPalettePng("Wiggle · ${strings.extractedTitle}", strings.extractedTitle, extractedColors)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Text(
                text = strings.studioPalettesTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 2.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(BuiltInStudioPalettes.all, key = { it.id }) { preset ->
                    val presetName = preset.labelSelector(strings)
                    Card(
                        onClick = {
                            paletteColors = preset.hexColors
                            lockedSlots = emptySet()
                            selectedSlotIndex = 0
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = panelBg),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.width(236.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = presetName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { exportPalettePng(presetName, presetName, preset.hexColors) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = strings.exportPng,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            CompactSwatchPreviewGrid(hexColors = preset.hexColors)
                        }
                    }
                }
            }

            Text(
                text = strings.savedPalettesTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (savedPalettes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = panelBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.noSavedPalettes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedPalettes.forEach { pal ->
                        Card(
                            onClick = {
                                paletteColors = pal.hexColors
                                harmonyMode = ColorHarmonyMode.fromKey(pal.harmonyMode)
                                lockedSlots = emptySet()
                                selectedSlotIndex = 0
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = panelBg),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pal.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${pal.hexColors.size} ${strings.swatchesWord}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(pal.hexColors.joinToString(", ")))
                                                onShowMessage("${strings.copiedHex}: ${pal.hexColors.firstOrNull().orEmpty()}")
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val mode = ColorHarmonyMode.fromKey(pal.harmonyMode)
                                                exportPalettePng(pal.name, mode.localizedLabel(strings), pal.hexColors)
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeletePalette(pal.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                CompactSwatchPreviewGrid(hexColors = pal.hexColors)
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeaderAndHarmonySection()
                    WheelAndInspectorCard(wheelSize = landscapeWheelSize)
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SwatchGridAndActionsCard()
                    ExtractedAndSavedSection()
                    Spacer(Modifier.height(10.dp))
                }
            }
        } else {
            val hPad = if (isCompactSquare) 12.dp else 16.dp
            val vPad = if (isCompactSquare) 8.dp else 12.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(if (isCompactSquare) 8.dp else 12.dp)
            ) {
                HeaderAndHarmonySection()
                WheelAndInspectorCard(wheelSize = portraitWheelSize)
                SwatchGridAndActionsCard()
                ExtractedAndSavedSection()
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun ProcreateSwatchGrid(
    hexColors: List<String>,
    selectedIndex: Int,
    lockedSlots: Set<Int>,
    onSelectSwatch: (Int, String) -> Unit
) {
    val columns = when (hexColors.size) {
        4 -> 2
        9 -> 3
        16 -> 4
        25 -> 5
        in 1..5 -> hexColors.size
        else -> 6
    }
    val rows = hexColors.chunked(columns)
    val tileCorner = 2.dp
    val tileGap = 1.5.dp

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF0E0F12),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tileGap),
            verticalArrangement = Arrangement.spacedBy(tileGap)
        ) {
            rows.forEachIndexed { rIdx, rowHexes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tileGap)
                ) {
                    rowHexes.forEachIndexed { cIdx, hex ->
                        val flatIndex = rIdx * columns + cIdx
                        val rawColor = hex.toComposeColorOrNull() ?: Color.Gray
                        val isSelected = flatIndex == selectedIndex
                        val isLocked = flatIndex in lockedSlots
                        val fg = rawColor.contrastingTextColor()

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(tileCorner))
                                .background(rawColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(tileCorner))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectSwatch(flatIndex, hex) }
                                .testTag("color_swatch_$flatIndex"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = fg.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                            } else if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(fg.copy(alpha = 0.9f))
                                )
                            }
                        }
                    }
                    repeat((columns - rowHexes.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSwatchPreviewGrid(hexColors: List<String>) {
    val cols = when (hexColors.size) {
        4 -> 2
        9 -> 3
        16 -> 4
        25 -> 5
        in 1..5 -> hexColors.size
        else -> 6
    }
    val rows = hexColors.chunked(cols)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0E0F12))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
            .padding(1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        rows.forEach { rowHexes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                rowHexes.forEach { hex ->
                    val c = hex.toComposeColorOrNull() ?: Color.Gray
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .background(c)
                    )
                }
                repeat((cols - rowHexes.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun harmonyWheelPoints(
    baseHue: Float,
    baseSat: Float,
    mode: ColorHarmonyMode
): List<Pair<Float, Float>> = when (mode) {
    ColorHarmonyMode.ANALOGOUS -> listOf(
        ((baseHue + 330f) % 360f) to baseSat,
        ((baseHue + 345f) % 360f) to baseSat,
        ((baseHue + 15f) % 360f) to baseSat,
        ((baseHue + 30f) % 360f) to baseSat
    )
    ColorHarmonyMode.COMPLEMENTARY -> listOf(
        ((baseHue + 180f) % 360f) to baseSat
    )
    ColorHarmonyMode.TRIADIC -> listOf(
        ((baseHue + 120f) % 360f) to baseSat,
        ((baseHue + 240f) % 360f) to baseSat
    )
    ColorHarmonyMode.SPLIT_COMP -> listOf(
        ((baseHue + 150f) % 360f) to baseSat,
        ((baseHue + 210f) % 360f) to baseSat
    )
    ColorHarmonyMode.TETRADIC -> listOf(
        ((baseHue + 90f) % 360f) to baseSat,
        ((baseHue + 180f) % 360f) to baseSat,
        ((baseHue + 270f) % 360f) to baseSat
    )
    ColorHarmonyMode.MONOCHROMATIC -> listOf(0.24f, 0.48f, 0.72f, 0.94f)
        .filter { kotlin.math.abs(it - baseSat) >= 0.14f }
        .map { baseHue to it }
}

@Composable
private fun InteractiveColorWheel(
    baseHue: Float,
    baseSat: Float,
    baseVal: Float,
    harmonyMode: ColorHarmonyMode,
    onHueSatChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val wheelPadPx = remember(density) { with(density) { 10.dp.toPx() } }
    val hueColors = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }

    fun updateFromOffset(offset: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = (minOf(width, height) / 2f) - wheelPadPx
        if (radius <= 1f) return
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = hypot(dx, dy)
        val sat = (dist / radius).coerceIn(0.05f, 1f)
        var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
        if (deg < 0f) deg += 360f
        onHueSatChanged(deg, sat)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .pointerInput(wheelPadPx) {
                detectTapGestures { pos ->
                    updateFromOffset(pos, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(wheelPadPx) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f) - wheelPadPx
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.sweepGradient(colors = hueColors, center = center),
                radius = radius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            if (baseVal < 0.99f) {
                drawCircle(
                    color = Color.Black.copy(alpha = (1f - baseVal).coerceIn(0f, 0.72f)),
                    radius = radius,
                    center = center
                )
            }
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Primary handle position
            val baseRad = Math.toRadians(baseHue.toDouble())
            val baseDist = baseSat.coerceIn(0.05f, 1f) * radius
            val hx = center.x + (cos(baseRad) * baseDist).toFloat()
            val hy = center.y + (sin(baseRad) * baseDist).toFloat()
            val activePos = Offset(hx, hy)

            // Draw clean harmony guide lines & non-overlapping markers
            val minSepPx = 14.dp.toPx()
            val harmonyPts = harmonyWheelPoints(baseHue, baseSat, harmonyMode)
            harmonyPts.forEach { (hDeg, sVal) ->
                val rad = Math.toRadians(hDeg.toDouble())
                val rDist = sVal.coerceIn(0.05f, 1f) * radius
                val mx = center.x + (cos(rad) * rDist).toFloat()
                val my = center.y + (sin(rad) * rDist).toFloat()
                val markerPos = Offset(mx, my)
                if (hypot(mx - hx, my - hy) >= minSepPx) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = activePos,
                        end = markerPos,
                        strokeWidth = 1.25.dp.toPx()
                    )
                    val dotColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hDeg, sVal, baseVal)))
                    drawCircle(
                        color = dotColor,
                        radius = 5.5.dp.toPx(),
                        center = markerPos
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = 5.5.dp.toPx(),
                        center = markerPos,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }

            // Primary selector handle
            val activeColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, baseSat, baseVal)))
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = 12.dp.toPx(),
                center = activePos
            )
            drawCircle(
                color = activeColor,
                radius = 10.dp.toPx(),
                center = activePos
            )
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = activePos,
                style = Stroke(width = 2.6.dp.toPx())
            )
        }
    }
}
