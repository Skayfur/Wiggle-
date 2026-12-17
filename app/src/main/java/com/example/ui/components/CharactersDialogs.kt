package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.model.CharacterPaletteGenerator
import com.example.model.MAX_CHARACTER_IMAGES
import com.example.model.toComposeColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CharacterColorEditDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val initialHsv = remember(initialHex) { CharacterPaletteGenerator.hexToHsv(initialHex) }
    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv[2]) }
    var hexText by remember(initialHex) { mutableStateOf(initialHex.uppercase()) }

    val previewHex = remember(hue, sat, value) { CharacterPaletteGenerator.hsvToHex(hue, sat, value) }
    val previewColor = previewHex.toComposeColorOrNull() ?: Color.Gray

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.charactersEditColorTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = previewHex,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (CharacterPaletteGenerator.isLightColorHex(previewHex)) {
                            Color(0xFF14161B)
                        } else {
                            Color.White
                        }
                    )
                }

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                        hexText = cleaned
                        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                        if (normalized.length == 7 && CharacterPaletteGenerator.parseRgb(normalized) != null) {
                            val parsed = CharacterPaletteGenerator.hexToHsv(normalized)
                            hue = parsed[0]
                            sat = parsed[1]
                            value = parsed[2]
                        }
                    },
                    singleLine = true,
                    label = { Text("HEX") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("H · ${hue.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        hexText = CharacterPaletteGenerator.hsvToHex(it, sat, value)
                    },
                    valueRange = 0f..360f
                )

                Text("S · ${(sat * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        hexText = CharacterPaletteGenerator.hsvToHex(hue, it, value)
                    },
                    valueRange = 0f..1f
                )

                Text("${strings.brightnessLabel} · ${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        hexText = CharacterPaletteGenerator.hsvToHex(hue, sat, it)
                    },
                    valueRange = 0f..1f
                )
            }
        },
        confirmButton = {
            Button(onClick = { onApply(previewHex) }) {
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

@Composable
fun CharacterImagePreviewOverlay(
    imagePaths: List<String>,
    activeIndex: Int,
    title: String,
    hasSelectedSwatch: Boolean,
    canAddSwatch: Boolean,
    maxImages: Int = MAX_CHARACTER_IMAGES,
    onSelectIndex: (Int) -> Unit,
    onApplySampledHex: (String) -> Unit,
    onAddSampledHex: (String) -> Unit,
    onCopyHex: (String) -> Unit,
    onAddImages: () -> Unit,
    onReplaceImage: (Int) -> Unit,
    onRemoveImage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (imagePaths.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val safeIndex = activeIndex.coerceIn(0, imagePaths.lastIndex)
    val imagePath = imagePaths[safeIndex]
    val hasMultiple = imagePaths.size > 1
    val canAddMore = imagePaths.size < maxImages

    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val density = LocalDensity.current

    var zoom by remember(imagePath) { mutableFloatStateOf(1f) }
    var panX by remember(imagePath) { mutableFloatStateOf(0f) }
    var panY by remember(imagePath) { mutableFloatStateOf(0f) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var eyedropperOn by remember { mutableStateOf(false) }
    var touchPos by remember(imagePath) { mutableStateOf<Offset?>(null) }
    var isTouching by remember(imagePath) { mutableStateOf(false) }
    var sampledHex by remember { mutableStateOf<String?>(null) }
    var samplingBitmap by remember(imagePath) { mutableStateOf<Bitmap?>(null) }
    var pendingRemoveImageIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(imagePath, eyedropperOn) {
        if (eyedropperOn && samplingBitmap == null) {
            samplingBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(imagePath)
                    if (!f.exists()) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(imagePath, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 900) sample *= 2
                    BitmapFactory.decodeFile(imagePath, BitmapFactory.Options().apply { inSampleSize = sample })
                }.getOrNull()
            }
        }
    }
    DisposableEffect(imagePath) {
        onDispose {
            samplingBitmap?.let { bmp -> if (!bmp.isRecycled) bmp.recycle() }
            samplingBitmap = null
        }
    }

    val latestZoom by rememberUpdatedState(zoom)
    val latestPanX by rememberUpdatedState(panX)
    val latestPanY by rememberUpdatedState(panY)
    val latestStageSize by rememberUpdatedState(stageSize)
    val latestBitmap by rememberUpdatedState(samplingBitmap)
    val latestSafeIndex by rememberUpdatedState(safeIndex)
    val latestCount by rememberUpdatedState(imagePaths.size)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)

    fun clampPan(x: Float, y: Float, z: Float, size: IntSize): Pair<Float, Float> {
        if (z <= 1f || size.width <= 0 || size.height <= 0) return 0f to 0f
        val maxX = (size.width * (z - 1f)) / 2f
        val maxY = (size.height * (z - 1f)) / 2f
        return x.coerceIn(-maxX, maxX) to y.coerceIn(-maxY, maxY)
    }

    val swipeThresholdPx = with(density) { 48.dp.toPx() }
    val bottomPad = when {
        eyedropperOn -> 72.dp
        hasMultiple -> 124.dp
        else -> 64.dp
    }

    StudioOverlayPortal(
        key = "character_image_preview",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler {
            if (pendingRemoveImageIndex != null) {
                pendingRemoveImageIndex = null
            } else if (eyedropperOn) {
                eyedropperOn = false
                touchPos = null
                sampledHex = null
            } else {
                onDismiss()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF508090C))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp, bottom = bottomPad)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .onSizeChanged { stageSize = it }
                    .pointerInput(imagePath, eyedropperOn) {
                        if (eyedropperOn) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                isTouching = true
                                touchPos = down.position
                                latestBitmap?.let { bmp ->
                                    sampleBitmapHexAtTouch(
                                        bitmap = bmp,
                                        touchX = down.position.x,
                                        touchY = down.position.y,
                                        boxWidth = latestStageSize.width.toFloat(),
                                        boxHeight = latestStageSize.height.toFloat(),
                                        zoom = latestZoom,
                                        panX = latestPanX,
                                        panY = latestPanY,
                                        isFit = true
                                    )?.let { sampledHex = it }
                                }
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (change.pressed) {
                                        change.consume()
                                        touchPos = change.position
                                        latestBitmap?.let { bmp ->
                                            sampleBitmapHexAtTouch(
                                                bitmap = bmp,
                                                touchX = change.position.x,
                                                touchY = change.position.y,
                                                boxWidth = latestStageSize.width.toFloat(),
                                                boxHeight = latestStageSize.height.toFloat(),
                                                zoom = latestZoom,
                                                panX = latestPanX,
                                                panY = latestPanY,
                                                isFit = true
                                            )?.let { sampledHex = it }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                                isTouching = false
                            }
                        } else {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var totalDx = 0f
                                var totalDy = 0f
                                var multiTouchOrZoomed = zoom > 1.01f
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    if (pointerCount >= 2 || zoom > 1.01f) {
                                        multiTouchOrZoomed = true
                                        val nextZoom = (zoom * zoomChange).coerceIn(1f, 6f)
                                        val (cx, cy) = clampPan(
                                            panX + panChange.x,
                                            panY + panChange.y,
                                            nextZoom,
                                            stageSize
                                        )
                                        zoom = nextZoom
                                        panX = cx
                                        panY = cy
                                        if (pointerCount >= 2 || (zoom > 1.01f && panChange != Offset.Zero)) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    } else if (pointerCount == 1 && latestCount > 1) {
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.first()
                                        totalDx = change.position.x - down.position.x
                                        totalDy = change.position.y - down.position.y
                                        if (abs(totalDx) > 18f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                            change.consume()
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (!multiTouchOrZoomed &&
                                    latestCount > 1 &&
                                    abs(totalDx) > swipeThresholdPx &&
                                    abs(totalDx) > abs(totalDy) * 1.25f
                                ) {
                                    val delta = if (totalDx < 0f) 1 else -1
                                    val next = ((latestSafeIndex + delta) % latestCount + latestCount) % latestCount
                                    latestOnSelectIndex(next)
                                }
                            }
                        }
                    }
                    .then(
                        if (!eyedropperOn) {
                            Modifier.pointerInput(imagePath) {
                                detectTapGestures(
                                    onDoubleTap = { tapOffset ->
                                        if (zoom > 1.05f) {
                                            zoom = 1f
                                            panX = 0f
                                            panY = 0f
                                        } else {
                                            val targetZ = 2.5f
                                            val cx = stageSize.width / 2f
                                            val cy = stageSize.height / 2f
                                            val (nx, ny) = clampPan(
                                                (cx - tapOffset.x) * (targetZ - 1f),
                                                (cy - tapOffset.y) * (targetZ - 1f),
                                                targetZ,
                                                stageSize
                                            )
                                            zoom = targetZ
                                            panX = nx
                                            panY = ny
                                        }
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val previewReq = remember(imagePath) {
                    ImageRequest.Builder(context)
                        .data(File(imagePath))
                        .size(1600)
                        .precision(Precision.INEXACT)
                        .memoryCacheKey("char_dlg_${imagePath}_1600")
                        .placeholderMemoryCacheKey("char_${imagePath}_1280")
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = previewReq,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = panX
                            translationY = panY
                            scaleX = zoom
                            scaleY = zoom
                        }
                )

                // Edge chevrons for quick gallery browsing when unzoomed
                if (hasMultiple && !eyedropperOn && zoom <= 1.02f) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .size(40.dp)
                            .clickable {
                                val prev = (safeIndex - 1 + imagePaths.size) % imagePaths.size
                                onSelectIndex(prev)
                            }
                            .testTag("character_preview_prev_image")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = strings.cardsPrevDesc,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                            .size(40.dp)
                            .clickable {
                                val next = (safeIndex + 1) % imagePaths.size
                                onSelectIndex(next)
                            }
                            .testTag("character_preview_next_image")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = strings.cardsNextDesc,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                val pos = touchPos
                val hex = sampledHex
                if (eyedropperOn && pos != null && hex != null) {
                    val swatchColor = hex.toComposeColorOrNull() ?: Color.Gray
                    val loupePx = with(density) { 64.dp.toPx() }
                    val liftPx = with(density) { (if (isTouching) 70.dp else 44.dp).toPx() }
                    val lx = (pos.x - loupePx / 2f).coerceIn(8f, (stageSize.width - loupePx - 8f).coerceAtLeast(8f))
                    val ly = (pos.y - loupePx / 2f - liftPx).coerceAtLeast(8f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.6f),
                            radius = 7.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 2.4.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 5.5.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                            .size(64.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(4.dp, Color.White, CircleShape)
                            .border(5.dp, Color.Black.copy(alpha = 0.28f), CircleShape)
                    )
                }
            }

            // Top-left counter pill when character has multiple images
            if (hasMultiple) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "${safeIndex + 1} / ${imagePaths.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Top-right action row: zoom reset chip, eyedropper toggle, close
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (zoom > 1.02f) {
                    Surface(
                        onClick = {
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.testTag("character_preview_reset_zoom")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = strings.charactersResetZoomDesc,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format("%.1fx", zoom),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (eyedropperOn) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = if (eyedropperOn) 0.5f else 0.16f))
                ) {
                    IconButton(
                        onClick = {
                            eyedropperOn = !eyedropperOn
                            if (!eyedropperOn) {
                                touchPos = null
                                sampledHex = null
                            }
                        },
                        modifier = Modifier.testTag("character_preview_eyedropper")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = strings.boardEyedropperDesc,
                            tint = if (eyedropperOn) MaterialTheme.colorScheme.onPrimary else Color.White
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = Color.White)
                    }
                }
            }

            if (eyedropperOn) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("character_preview_eyedropper_dock"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hex = sampledHex
                        val swCol = hex?.toComposeColorOrNull()
                        if (hex != null && swCol != null) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swCol)
                                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                            Text(
                                text = hex,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (hasSelectedSwatch) {
                                FilledIconButton(
                                    onClick = { onApplySampledHex(hex) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = strings.charactersApplyColorDesc,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (canAddSwatch) {
                                FilledTonalIconButton(
                                    onClick = { onAddSampledHex(hex) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = strings.charactersAddColorDesc,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    runCatching {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Color", hex))
                                    }
                                    onCopyHex(hex)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = strings.charactersCopyColorDesc,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Icon(
                                Icons.Rounded.Colorize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.charactersEyedropperHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasMultiple) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            imagePaths.forEachIndexed { idx, path ->
                                val selected = idx == safeIndex
                                val thumbReq = remember(path) {
                                    ImageRequest.Builder(context)
                                        .data(File(path))
                                        .size(180)
                                        .precision(Precision.INEXACT)
                                        .memoryCacheKey("char_thumb_${path}_180")
                                        .crossfade(false)
                                        .build()
                                }
                                Surface(
                                    onClick = { onSelectIndex(idx) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.28f)
                                    ),
                                    color = Color(0xFF14161B),
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("character_preview_thumb_$idx")
                                ) {
                                    AsyncImage(
                                        model = thumbReq,
                                        contentDescription = "${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            if (canAddMore) {
                                Surface(
                                    onClick = onAddImages,
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("character_preview_thumb_add")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = strings.charactersAddImagesDesc,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canAddMore) {
                            Button(
                                onClick = onAddImages,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("character_preview_add_images")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.charactersAddImagesDesc,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { onReplaceImage(safeIndex) },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("character_preview_replace_image")
                        ) {
                            Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.charactersReplaceImageDesc,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { pendingRemoveImageIndex = safeIndex },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("character_preview_remove_image")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.charactersRemoveImageDesc,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            pendingRemoveImageIndex?.let { removeIdx ->
                InOverlayConfirmDeleteCard(
                    onConfirm = {
                        val removingLast = imagePaths.size <= 1
                        pendingRemoveImageIndex = null
                        onRemoveImage(removeIdx)
                        if (removingLast) onDismiss()
                    },
                    onDismiss = { pendingRemoveImageIndex = null }
                )
            }
        }
    }
}
