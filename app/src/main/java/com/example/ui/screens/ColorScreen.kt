package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.LocalStudioStrings
import com.example.data.localizedLabel
import com.example.model.BuiltInStudioPalettes
import com.example.model.ColorHarmonyEngine
import com.example.model.ColorHarmonyMode
import com.example.model.ColorPaletteLibrary
import com.example.model.SavedColorPalette
import com.example.model.StudioPresetPalette
import com.example.model.contrastingTextColor
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import com.example.ui.components.ColorPalettePngExporter
import com.example.ui.components.CustomHexColorPickerDialog
import com.example.ui.components.PixelatedImageHelper
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ColorScreen(
    savedPalettes: List<SavedColorPalette>,
    colorLibraries: List<ColorPaletteLibrary> = emptyList(),
    activeColorLibrary: ColorPaletteLibrary = ColorPaletteLibrary(id = "collib_default", name = "Principal", updatedAtMillis = 0L),
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    onSelectColorLibrary: (String) -> Unit = {},
    onCreateColorLibrary: (String) -> Unit = {},
    onRenameColorLibrary: (String, String) -> Unit = { _, _ -> },
    onDeleteColorLibrary: (String) -> Unit = {},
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
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showSavedPalettesSubView by remember { mutableStateOf(false) }
    var paletteNameInput by remember { mutableStateOf("") }
    var pendingExportPayload by remember { mutableStateOf<Triple<String, String, List<String>>?>(null) }

    BackHandler(enabled = showSavedPalettesSubView) {
        showSavedPalettesSubView = false
    }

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
        if (isValidPixelGridCode(extractGridDim)) {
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

    if (showLibrarySheet) {
        ColorLibrarySheet(
            libraries = colorLibraries,
            activeLibraryId = activeColorLibrary.id,
            onSelectLibrary = { libId ->
                onSelectColorLibrary(libId)
                showLibrarySheet = false
            },
            onCreateLibrary = onCreateColorLibrary,
            onRenameLibrary = onRenameColorLibrary,
            onDeleteLibrary = onDeleteColorLibrary,
            onDismiss = { showLibrarySheet = false }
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
        fun HeaderSection() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showSavedPalettesSubView) {
                        FilledTonalIconButton(
                            onClick = { showSavedPalettesSubView = false },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("close_saved_palettes_view_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.closeBtn
                            )
                        }
                    }
                    Text(
                        text = if (showSavedPalettesSubView) strings.savedPalettesTitle else strings.colorTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showSavedPalettesSubView) {
                        FilledIconButton(
                            onClick = { showSavedPalettesSubView = false },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("toggle_saved_palettes_view_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = strings.savedPalettesViewDesc
                            )
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = { showSavedPalettesSubView = true },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("toggle_saved_palettes_view_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = strings.savedPalettesViewDesc
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { showLibrarySheet = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("open_color_library_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = strings.colorLibraryTitle
                        )
                    }
                    if (!showSavedPalettesSubView) {
                        FilledTonalIconButton(
                            onClick = {
                                imageExtractorLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("extract_palette_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ImageSearch,
                                contentDescription = strings.extractFromImage
                            )
                        }
                    }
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

                    var sliderMode by remember { mutableIntStateOf(0) } // 0 = HSB, 1 = RGB
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = sliderMode == 0,
                            onClick = { sliderMode = 0 },
                            label = { Text(strings.colorHsbTab) }
                        )
                        FilterChip(
                            selected = sliderMode == 1,
                            onClick = { sliderMode = 1 },
                            label = { Text(strings.colorRgbTab) }
                        )
                    }

                    if (sliderMode == 0) {
                        val hueTrackColors = remember {
                            listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        }
                        val satStartColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, 0f, baseVal)))
                        val satEndColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, 1f, baseVal)))
                        val valEndColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, baseSat, 1f)))
                        val currentHsbThumb = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, baseSat, baseVal)))
                        ColorChannelSliderRow(
                            label = "H",
                            valueText = "${baseHue.roundToInt()}°",
                            value = baseHue,
                            valueRange = 0f..360f,
                            gradientColors = hueTrackColors,
                            thumbColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(baseHue, 1f, 1f))),
                            onValueChange = { nextHue ->
                                baseHue = nextHue
                                regenerateHarmony(hue = nextHue)
                            }
                        )
                        ColorChannelSliderRow(
                            label = "S",
                            valueText = "${(baseSat * 100).roundToInt()}%",
                            value = baseSat,
                            valueRange = 0.02f..1f,
                            gradientColors = listOf(satStartColor, satEndColor),
                            thumbColor = currentHsbThumb,
                            onValueChange = { nextSat ->
                                baseSat = nextSat
                                regenerateHarmony(sat = nextSat)
                            }
                        )
                        ColorChannelSliderRow(
                            label = strings.brightnessLabel,
                            valueText = "${(baseVal * 100).roundToInt()}%",
                            value = baseVal,
                            valueRange = 0f..1f,
                            gradientColors = listOf(Color.Black, valEndColor),
                            thumbColor = currentHsbThumb,
                            onValueChange = { nextVal ->
                                baseVal = nextVal
                                regenerateHarmony(valB = nextVal)
                            }
                        )
                    } else {
                        val rgbInt = android.graphics.Color.HSVToColor(floatArrayOf(baseHue, baseSat, baseVal))
                        val rVal = android.graphics.Color.red(rgbInt)
                        val gVal = android.graphics.Color.green(rgbInt)
                        val bVal = android.graphics.Color.blue(rgbInt)
                        val currentRgbColor = Color(rVal, gVal, bVal)
                        fun applyRgb(r: Int, g: Int, b: Int) {
                            val hsv = FloatArray(3)
                            android.graphics.Color.RGBToHSV(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255), hsv)
                            baseHue = hsv[0]
                            baseSat = hsv[1].coerceAtLeast(0.02f)
                            baseVal = hsv[2]
                            regenerateHarmony(hue = baseHue, sat = baseSat, valB = baseVal)
                        }
                        ColorChannelSliderRow(
                            label = strings.colorRedLabel,
                            valueText = rVal.toString(),
                            value = rVal.toFloat(),
                            valueRange = 0f..255f,
                            gradientColors = listOf(Color(0, gVal, bVal), Color(255, gVal, bVal)),
                            thumbColor = currentRgbColor,
                            onValueChange = { applyRgb(it.roundToInt(), gVal, bVal) }
                        )
                        ColorChannelSliderRow(
                            label = strings.colorGreenLabel,
                            valueText = gVal.toString(),
                            value = gVal.toFloat(),
                            valueRange = 0f..255f,
                            gradientColors = listOf(Color(rVal, 0, bVal), Color(rVal, 255, bVal)),
                            thumbColor = currentRgbColor,
                            onValueChange = { applyRgb(rVal, it.roundToInt(), bVal) }
                        )
                        ColorChannelSliderRow(
                            label = strings.colorBlueLabel,
                            valueText = bVal.toString(),
                            value = bVal.toFloat(),
                            valueRange = 0f..255f,
                            gradientColors = listOf(Color(rVal, gVal, 0), Color(rVal, gVal, 255)),
                            thumbColor = currentRgbColor,
                            onValueChange = { applyRgb(rVal, gVal, it.roundToInt()) }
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
        fun SwatchGridAndActionsCard(swatchHeight: Dp = 36.dp) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = panelBg),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (swatchHeight < 34.dp) 10.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (swatchHeight < 34.dp) 8.dp else 10.dp)
                ) {
                    ProcreateSwatchGrid(
                        hexColors = paletteColors,
                        selectedIndex = safeSelectedIdx,
                        lockedSlots = lockedSlots,
                        swatchHeight = swatchHeight,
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
        fun ExtractedSection() {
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
                            if (isValidPixelGridCode(extractGridDim) && pxThumb != null) {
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
                                enabledPixelDims.filter { isValidPixelGridCode(it) }.map { it to formatPixelGridLabel(it) }).forEach { (dim, label) ->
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
        }

        @Composable
        fun SavedPalettesSubViewContent() {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.studioPalettesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 2.dp)
                )
                StudioPalettesStack(
                    presets = BuiltInStudioPalettes.all,
                    panelBg = panelBg,
                    onApplyPreset = { preset ->
                        paletteColors = preset.hexColors
                        lockedSlots = emptySet()
                        selectedSlotIndex = 0
                        showSavedPalettesSubView = false
                    },
                    onCopyPreset = { preset ->
                        clipboard.setText(AnnotatedString(preset.hexColors.joinToString(", ")))
                        onShowMessage("${strings.copiedHex}: ${preset.hexColors.firstOrNull().orEmpty()}")
                    },
                    onExportPreset = { preset ->
                        val presetName = preset.labelSelector(strings)
                        exportPalettePng(presetName, presetName, preset.hexColors)
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.savedPalettesTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = activeColorLibrary.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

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
                    SavedPalettesStack(
                        libraryId = activeColorLibrary.id,
                        palettes = savedPalettes,
                        panelBg = panelBg,
                        onApplyPalette = { pal ->
                            paletteColors = pal.hexColors
                            harmonyMode = ColorHarmonyMode.fromKey(pal.harmonyMode)
                            lockedSlots = emptySet()
                            selectedSlotIndex = 0
                            showSavedPalettesSubView = false
                        },
                        onCopyPalette = { pal ->
                            clipboard.setText(AnnotatedString(pal.hexColors.joinToString(", ")))
                            onShowMessage("${strings.copiedHex}: ${pal.hexColors.firstOrNull().orEmpty()}")
                        },
                        onExportPalette = { pal ->
                            val mode = ColorHarmonyMode.fromKey(pal.harmonyMode)
                            exportPalettePng(pal.name, mode.localizedLabel(strings), pal.hexColors)
                        },
                        onDeletePalette = onDeletePalette
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (showSavedPalettesSubView) {
            val hPad = if (isCompactSquare) 12.dp else 16.dp
            val vPad = if (isCompactSquare) 8.dp else 10.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderSection()
                Box(modifier = Modifier.weight(1f)) {
                    SavedPalettesSubViewContent()
                }
            }
        } else if (isLandscape) {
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
                    HeaderSection()
                    WheelAndInspectorCard(wheelSize = landscapeWheelSize)
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SwatchGridAndActionsCard(swatchHeight = 30.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExtractedSection()
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        } else {
            val hPad = if (isCompactSquare) 12.dp else 16.dp
            val vPad = if (isCompactSquare) 8.dp else 10.dp
            val spacing = if (isCompactSquare) 8.dp else 10.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = hPad, vertical = vPad),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                HeaderSection()
                SwatchGridAndActionsCard(swatchHeight = if (isCompactSquare) 28.dp else 32.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    WheelAndInspectorCard(wheelSize = portraitWheelSize)
                    ExtractedSection()
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun StudioPalettesStack(
    presets: List<StudioPresetPalette>,
    panelBg: Color,
    onApplyPreset: (StudioPresetPalette) -> Unit,
    onCopyPreset: (StudioPresetPalette) -> Unit,
    onExportPreset: (StudioPresetPalette) -> Unit
) {
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var stackOffset by remember(presets.size) { mutableIntStateOf(0) }
    val safeOffset = if (presets.isEmpty()) 0 else (stackOffset % presets.size)
    val ordered = remember(presets, safeOffset) {
        if (presets.isEmpty()) emptyList()
        else List(presets.size) { i -> presets[(safeOffset + i) % presets.size] }
    }
    val visibleStack = remember(ordered) { ordered.take(3).reversed() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(316.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            visibleStack.forEach { preset ->
                val depthIndex = ordered.indexOf(preset)
                val presetName = preset.labelSelector(strings)
                key(preset.id) {
                    val dragX = remember { Animatable(0f) }
                    LaunchedEffect(depthIndex) {
                        if (depthIndex == 0) dragX.snapTo(0f)
                    }
                    val targetScale by animateFloatAsState(
                        targetValue = 1f - depthIndex * 0.04f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "studioPaletteStackScale"
                    )
                    val targetY by animateFloatAsState(
                        targetValue = depthIndex * 22f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "studioPaletteStackY"
                    )
                    val restingTilt = when (depthIndex) {
                        1 -> -1.6f
                        2 -> 1.8f
                        else -> 0f
                    }
                    val topDragModifier = if (depthIndex == 0 && presets.size > 1) {
                        Modifier.pointerInput(preset.id, presets.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (abs(dragX.value) > 150f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val dir = if (dragX.value > 0f) 900f else -900f
                                            dragX.animateTo(dir, tween(180))
                                            stackOffset = (stackOffset + 1) % presets.size
                                            dragX.snapTo(0f)
                                        } else {
                                            dragX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragX.animateTo(0f, spring()) }
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                scope.launch { dragX.snapTo(dragX.value + dragAmount) }
                            }
                        }
                    } else {
                        Modifier
                    }

                    Card(
                        onClick = {
                            if (depthIndex == 0) onApplyPreset(preset)
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = panelBg),
                        border = BorderStroke(
                            width = if (depthIndex == 0) 1.25.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = if (depthIndex == 0) dragX.value else 0f
                                translationY = targetY
                                scaleX = targetScale
                                scaleY = targetScale
                                rotationZ = if (depthIndex == 0) (dragX.value / 34f).coerceIn(-12f, 12f) else restingTilt
                            }
                            .then(topDragModifier)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = presetName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.hexColors.size} ${strings.swatchesWord} · ${safeOffset + 1}/${presets.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onCopyPreset(preset) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copiedHex, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onExportPreset(preset) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            CompactSwatchPreviewGrid(hexColors = preset.hexColors, swatchHeight = 34.dp)
                        }
                    }
                }
            }
        }
        Text(
            text = strings.colorStackSwipeHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SavedPalettesStack(
    libraryId: String,
    palettes: List<SavedColorPalette>,
    panelBg: Color,
    onApplyPalette: (SavedColorPalette) -> Unit,
    onCopyPalette: (SavedColorPalette) -> Unit,
    onExportPalette: (SavedColorPalette) -> Unit,
    onDeletePalette: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var stackOffset by remember(libraryId, palettes.size) { mutableIntStateOf(0) }
    val safeOffset = if (palettes.isEmpty()) 0 else (stackOffset % palettes.size)
    val ordered = remember(palettes, safeOffset) {
        if (palettes.isEmpty()) emptyList()
        else List(palettes.size) { i -> palettes[(safeOffset + i) % palettes.size] }
    }
    val visibleStack = remember(ordered) { ordered.take(3).reversed() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(316.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            visibleStack.forEach { pal ->
                val depthIndex = ordered.indexOf(pal)
                key(pal.id) {
                    val dragX = remember { Animatable(0f) }
                    LaunchedEffect(depthIndex) {
                        if (depthIndex == 0) dragX.snapTo(0f)
                    }
                    val targetScale by animateFloatAsState(
                        targetValue = 1f - depthIndex * 0.04f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "paletteStackScale"
                    )
                    val targetY by animateFloatAsState(
                        targetValue = depthIndex * 22f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "paletteStackY"
                    )
                    val restingTilt = when (depthIndex) {
                        1 -> -1.6f
                        2 -> 1.8f
                        else -> 0f
                    }
                    val topDragModifier = if (depthIndex == 0 && palettes.size > 1) {
                        Modifier.pointerInput(pal.id, palettes.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (abs(dragX.value) > 150f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val dir = if (dragX.value > 0f) 900f else -900f
                                            dragX.animateTo(dir, tween(180))
                                            stackOffset = (stackOffset + 1) % palettes.size
                                            dragX.snapTo(0f)
                                        } else {
                                            dragX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { dragX.animateTo(0f, spring()) }
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                scope.launch { dragX.snapTo(dragX.value + dragAmount) }
                            }
                        }
                    } else {
                        Modifier
                    }

                    Card(
                        onClick = {
                            if (depthIndex == 0) onApplyPalette(pal)
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = panelBg),
                        border = BorderStroke(
                            width = if (depthIndex == 0) 1.25.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = if (depthIndex == 0) dragX.value else 0f
                                translationY = targetY
                                scaleX = targetScale
                                scaleY = targetScale
                                rotationZ = if (depthIndex == 0) (dragX.value / 34f).coerceIn(-12f, 12f) else restingTilt
                            }
                            .then(topDragModifier)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pal.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pal.hexColors.size} ${strings.swatchesWord} · ${safeOffset + 1}/${palettes.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onCopyPalette(pal) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copiedHex, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onExportPalette(pal) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeletePalette(pal.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            CompactSwatchPreviewGrid(hexColors = pal.hexColors, swatchHeight = 34.dp)
                        }
                    }
                }
            }
        }
        Text(
            text = strings.colorStackSwipeHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorLibrarySheet(
    libraries: List<ColorPaletteLibrary>,
    activeLibraryId: String,
    onSelectLibrary: (String) -> Unit,
    onCreateLibrary: (String) -> Unit,
    onRenameLibrary: (String, String) -> Unit,
    onDeleteLibrary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewDialog by remember { mutableStateOf(false) }
    var renamingTarget by remember { mutableStateOf<ColorPaletteLibrary?>(null) }
    var nameInput by remember { mutableStateOf("") }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text(strings.colorNewLibraryTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text(strings.colorLibraryNameLabel) },
                    placeholder = { Text(strings.colorLibraryNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            onCreateLibrary(clean)
                            nameInput = ""
                            showNewDialog = false
                            onDismiss()
                        }
                    }
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (renamingTarget != null) {
        val target = renamingTarget!!
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text(strings.colorRenameLibraryTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text(strings.colorLibraryNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            onRenameLibrary(target.id, clean)
                            renamingTarget = null
                        }
                    }
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) {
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
        val libWord = if (libraries.size == 1) strings.colorSavedLibrarySingular else strings.colorSavedLibraryPlural

        @Composable
        fun ColorLibrariesLazyList(listModifier: Modifier, padding: PaddingValues) {
            LazyColumn(
                modifier = listModifier,
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(libraries, key = { it.id }) { lib ->
                    val isActive = lib.id == activeLibraryId
                    Card(
                        onClick = { onSelectLibrary(lib.id) },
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
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(46.dp)
                            ) {
                                val sampleHexes = lib.palettes.firstOrNull()?.hexColors?.take(4).orEmpty()
                                if (sampleHexes.isNotEmpty()) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        sampleHexes.forEach { hex ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .background(hex.toComposeColorOrNull() ?: Color.Gray)
                                            )
                                        }
                                    }
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lib.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lib.palettes.size} ${strings.savedPalettesTitle.lowercase()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    nameInput = lib.name
                                    renamingTarget = lib
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.colorRenameLibraryTitle)
                            }

                            if (libraries.size > 1) {
                                IconButton(onClick = { onDeleteLibrary(lib.id) }) {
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
                            .weight(0.38f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.colorLibraryTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${libraries.size} $libWord",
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
                                showNewDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.colorCreateLibraryBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxHeight()
                    )

                    ColorLibrariesLazyList(
                        listModifier = Modifier
                            .weight(0.62f)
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
                                text = strings.colorLibraryTitle,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${libraries.size} $libWord",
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
                                showNewDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.colorCreateLibraryBtn)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ColorLibrariesLazyList(
                        listModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        padding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorChannelSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    gradientColors: List<Color>,
    thumbColor: Color,
    onValueChange: (Float) -> Unit
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val density = LocalDensity.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 52.dp)
        )
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(34.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val thumbDiameter = 22.dp
            val thumbRadiusPx = with(density) { (thumbDiameter / 2).toPx() }
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val usableWidthPx = (totalWidthPx - thumbRadiusPx * 2f).coerceAtLeast(1f)

            fun emitFromX(xPx: Float) {
                val nextFrac = ((xPx - thumbRadiusPx) / usableWidthPx).coerceIn(0f, 1f)
                onValueChange(valueRange.start + nextFrac * span)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(valueRange.start, valueRange.endInclusive, usableWidthPx) {
                        detectTapGestures { offset -> emitFromX(offset.x) }
                    }
                    .pointerInput(valueRange.start, valueRange.endInclusive, usableWidthPx) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            emitFromX(change.position.x)
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(gradientColors))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                val centerPx = thumbRadiusPx + usableWidthPx * fraction
                val thumbOffsetDp = with(density) { (centerPx - thumbRadiusPx).toDp() }
                Box(
                    modifier = Modifier
                        .padding(start = thumbOffsetDp)
                        .size(thumbDiameter)
                        .clip(CircleShape)
                        .background(thumbColor)
                        .border(2.5.dp, Color.White, CircleShape)
                        .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(min = 38.dp)
        )
    }
}

@Composable
private fun ProcreateSwatchGrid(
    hexColors: List<String>,
    selectedIndex: Int,
    lockedSlots: Set<Int>,
    swatchHeight: Dp = 38.dp,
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

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
        ) {
            rows.forEachIndexed { rIdx, rowHexes ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowHexes.forEachIndexed { cIdx, hex ->
                        val flatIndex = rIdx * columns + cIdx
                        val rawColor = hex.toComposeColorOrNull() ?: Color.Gray
                        val isSelected = flatIndex == selectedIndex
                        val isLocked = flatIndex in lockedSlots
                        val fg = rawColor.contrastingTextColor()

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(swatchHeight)
                                .background(rawColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.2.dp, MaterialTheme.colorScheme.onSurface, RectangleShape)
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
private fun CompactSwatchPreviewGrid(
    hexColors: List<String>,
    swatchHeight: Dp = 18.dp
) {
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
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
    ) {
        rows.forEach { rowHexes ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowHexes.forEach { hex ->
                    val c = hex.toComposeColorOrNull() ?: Color.Gray
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(swatchHeight)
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

            fun pointFor(hDeg: Float, sVal: Float): Offset {
                val rad = Math.toRadians(hDeg.toDouble())
                val rDist = sVal.coerceIn(0.05f, 1f) * radius
                return Offset(
                    center.x + (cos(rad) * rDist).toFloat(),
                    center.y + (sin(rad) * rDist).toFloat()
                )
            }

            when (harmonyMode) {
                ColorHarmonyMode.ANALOGOUS -> {
                    val orderedArc = listOf(-30f, -15f, 0f, 15f, 30f).map { delta ->
                        pointFor((baseHue + delta + 360f) % 360f, baseSat)
                    }
                    for (i in 0 until orderedArc.lastIndex) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.5f),
                            start = orderedArc[i],
                            end = orderedArc[i + 1],
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }
                }
                ColorHarmonyMode.MONOCHROMATIC -> {
                    val allMono = (harmonyPts + (baseHue to baseSat)).sortedBy { it.second }
                    val monoPts = allMono.map { pointFor(it.first, it.second) }
                    if (monoPts.size >= 2) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.5f),
                            start = monoPts.first(),
                            end = monoPts.last(),
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }
                }
                else -> {
                    harmonyPts.forEach { (hDeg, sVal) ->
                        val markerPos = pointFor(hDeg, sVal)
                        if (hypot(markerPos.x - hx, markerPos.y - hy) >= minSepPx) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = activePos,
                                end = markerPos,
                                strokeWidth = 1.25.dp.toPx()
                            )
                        }
                    }
                }
            }

            harmonyPts.forEach { (hDeg, sVal) ->
                val markerPos = pointFor(hDeg, sVal)
                if (hypot(markerPos.x - hx, markerPos.y - hy) >= minSepPx) {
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
