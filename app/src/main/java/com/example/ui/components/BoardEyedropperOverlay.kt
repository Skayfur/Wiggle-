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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.CharacterPaletteGenerator
import com.example.model.decodePixelGrid
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-JVM UV inverse mapping accounting for horizontal mirror and 90-degree clockwise rotations.
 */
fun mapBoardItemUvToSourceUv(
    uDisplayed: Float,
    vDisplayed: Float,
    rotationDeg: Float,
    isMirrored: Boolean
): Pair<Float, Float> {
    val u = (if (isMirrored) 1f - uDisplayed else uDisplayed).coerceIn(0f, 1f)
    val v = vDisplayed.coerceIn(0f, 1f)
    val steps = (((rotationDeg.roundToInt() / 90) % 4) + 4) % 4
    return when (steps) {
        1 -> v to (1f - u)           // 90° CW -> inverse 90° CCW
        2 -> (1f - u) to (1f - v)    // 180°
        3 -> (1f - v) to u           // 270° CW -> inverse 90° CW
        else -> u to v
    }
}

class BoardEyedropperBitmapCache(private val maxEntries: Int = 10) {
    private val cache = object : LinkedHashMap<String, Bitmap>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            if (size > maxEntries) {
                eldest?.value?.let { bmp -> if (!bmp.isRecycled) bmp.recycle() }
                return true
            }
            return false
        }
    }

    @Synchronized
    fun getOrLoad(filePath: String, maxDimPx: Int = 512): Bitmap? {
        val existing = cache[filePath]
        if (existing != null && !existing.isRecycled) return existing
        val file = File(filePath)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        val rawMax = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (rawMax / sample > maxDimPx * 2) sample *= 2
        val decoded = runCatching {
            BitmapFactory.decodeFile(
                filePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull() ?: return null
        cache[filePath] = decoded
        return decoded
    }

    @Synchronized
    fun clear() {
        cache.values.forEach { if (!it.isRecycled) it.recycle() }
        cache.clear()
    }
}

suspend fun sampleBoardColorAtScreenPx(
    screenOffset: Offset,
    boardPanX: Float,
    boardPanY: Float,
    boardZoom: Float,
    densityPx: Float,
    items: List<BoardImageItem>,
    notes: List<BoardNoteItem>,
    globalGrayscale: Boolean,
    boardBgColor: Color,
    cache: BoardEyedropperBitmapCache
): String = withContext(Dispatchers.Default) {
    val scale = (boardZoom * densityPx).coerceAtLeast(0.0001f)
    val worldX = (screenOffset.x - boardPanX) / scale
    val worldY = (screenOffset.y - boardPanY) / scale

    // Check topmost note or image by zIndex descending
    data class HitCandidate(val zIndex: Int, val isNote: Boolean, val img: BoardImageItem? = null, val note: BoardNoteItem? = null)
    val hits = ArrayList<HitCandidate>(4)

    for (item in items) {
        val safeAspect = item.aspectRatio.coerceIn(0.20f, 5.0f)
        val hDp = item.widthDp / safeAspect
        val cx = item.x + item.widthDp * 0.5f
        val cy = item.y + hDp * 0.5f
        val rad = Math.toRadians(item.rotationDeg.toDouble())
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        val dx = worldX - cx
        val dy = worldY - cy
        val lx = dx * cosA + dy * sinA
        val ly = -dx * sinA + dy * cosA
        if (kotlin.math.abs(lx) <= item.widthDp * 0.5f && kotlin.math.abs(ly) <= hDp * 0.5f) {
            hits.add(HitCandidate(item.zIndex, isNote = false, img = item))
        }
    }
    for (note in notes) {
        val estH = if (isBoardColorSwatchNote(note.text, note.colorHex)) {
            note.widthDp * 0.68f
        } else {
            110f
        }
        if (worldX >= note.x && worldX <= note.x + note.widthDp && worldY >= note.y && worldY <= note.y + estH) {
            hits.add(HitCandidate(note.zIndex, isNote = true, note = note))
        }
    }
    hits.sortByDescending { it.zIndex }

    for (hit in hits) {
        if (hit.isNote && hit.note != null) {
            val nc = hit.note.colorHex.toComposeColorOrNull() ?: continue
            return@withContext argbToHexRgb(nc.toArgb(), applyGrayscale = globalGrayscale)
        }
        val item = hit.img ?: continue
        val bmp = cache.getOrLoad(item.filePath) ?: continue
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) continue

        val safeAspect = item.aspectRatio.coerceIn(0.20f, 5.0f)
        val hDp = (item.widthDp / safeAspect).coerceAtLeast(1f)
        val cx = item.x + item.widthDp * 0.5f
        val cy = item.y + hDp * 0.5f
        val rad = Math.toRadians(item.rotationDeg.toDouble())
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        val dx = worldX - cx
        val dy = worldY - cy
        val lx = dx * cosA + dy * sinA
        val ly = -dx * sinA + dy * cosA
        val uCard = (lx / item.widthDp.coerceAtLeast(1f) + 0.5f).coerceIn(0f, 1f)
        val vCard = (ly / hDp + 0.5f).coerceIn(0f, 1f)
        val uUnmirrored = if (item.isMirrored) (1f - uCard) else uCard
        val uSrc = (item.cropLeft + uUnmirrored * item.normalizedCropWidth).coerceIn(0f, 1f)
        val vSrc = (item.cropTop + vCard * item.normalizedCropHeight).coerceIn(0f, 1f)

        val pixelSpec = if (isValidPixelGridCode(item.pixelDim)) decodePixelGrid(item.pixelDim) else null
        val (px, py) = if (pixelSpec != null) {
            val col = (uSrc * pixelSpec.cols).toInt().coerceIn(0, pixelSpec.cols - 1)
            val row = (vSrc * pixelSpec.rows).toInt().coerceIn(0, pixelSpec.rows - 1)
            val sampleX = ((col + 0.5f) / pixelSpec.cols * (bmp.width - 1)).roundToInt().coerceIn(0, bmp.width - 1)
            val sampleY = ((row + 0.5f) / pixelSpec.rows * (bmp.height - 1)).roundToInt().coerceIn(0, bmp.height - 1)
            sampleX to sampleY
        } else {
            (uSrc * (bmp.width - 1)).roundToInt().coerceIn(0, bmp.width - 1) to
                (vSrc * (bmp.height - 1)).roundToInt().coerceIn(0, bmp.height - 1)
        }

        val argb = runCatching { bmp.getPixel(px, py) }.getOrNull() ?: continue
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 24) continue
        return@withContext argbToHexRgb(argb, applyGrayscale = globalGrayscale || item.isGrayscale)
    }

    argbToHexRgb(boardBgColor.toArgb(), applyGrayscale = globalGrayscale)
}

private fun argbToHexRgb(argb: Int, applyGrayscale: Boolean): String {
    var r = (argb ushr 16) and 0xFF
    var g = (argb ushr 8) and 0xFF
    var b = argb and 0xFF
    if (applyGrayscale) {
        val lum = (0.299 * r + 0.587 * g + 0.114 * b).roundToInt().coerceIn(0, 255)
        r = lum
        g = lum
        b = lum
    }
    return CharacterPaletteGenerator.rgbToHex(r, g, b)
}

@Composable
fun BoardEyedropperGestureLayer(
    viewportSize: IntSize,
    boardPanX: Float,
    boardPanY: Float,
    boardZoom: Float,
    items: List<BoardImageItem>,
    notes: List<BoardNoteItem>,
    globalGrayscale: Boolean,
    boardBgColor: Color,
    sampledHex: String?,
    onSampledHexChange: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enableBackHandler: Boolean = true
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val cache = remember { BoardEyedropperBitmapCache() }
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var isTouching by remember { mutableStateOf(false) }
    var sampleJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            sampleJob?.cancel()
            cache.clear()
        }
    }

    if (enableBackHandler) {
        BackHandler(onBack = onDismiss)
    }

    val latestPanX by rememberUpdatedState(boardPanX)
    val latestPanY by rememberUpdatedState(boardPanY)
    val latestZoom by rememberUpdatedState(boardZoom)
    val latestItems by rememberUpdatedState(items)
    val latestNotes by rememberUpdatedState(notes)
    val latestGray by rememberUpdatedState(globalGrayscale)
    val latestBg by rememberUpdatedState(boardBgColor)

    fun triggerSample(pos: Offset) {
        pointerPos = pos
        sampleJob?.cancel()
        sampleJob = scope.launch {
            val hex = sampleBoardColorAtScreenPx(
                screenOffset = pos,
                boardPanX = latestPanX,
                boardPanY = latestPanY,
                boardZoom = latestZoom,
                densityPx = density.density,
                items = latestItems,
                notes = latestNotes,
                globalGrayscale = latestGray,
                boardBgColor = latestBg,
                cache = cache
            )
            onSampledHexChange(hex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isTouching = true
                    triggerSample(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            isTouching = false
                            break
                        }
                        change.consume()
                        triggerSample(change.position)
                    }
                }
            }
            .testTag("board_eyedropper_layer")
    ) {
        val pos = pointerPos
        val hex = sampledHex
        if (pos != null && hex != null) {
            val swatchColor = hex.toComposeColorOrNull() ?: boardBgColor
            val loupeSizePx = with(density) { 64.dp.toPx() }
            val liftPx = with(density) { (if (isTouching) 72.dp else 44.dp).toPx() }
            val lx = (pos.x - loupeSizePx / 2f).coerceIn(8f, (viewportSize.width - loupeSizePx - 8f).coerceAtLeast(8f))
            val ly = (pos.y - loupeSizePx / 2f - liftPx).coerceAtLeast(12f)

            // Crisp crosshair dot at the exact sampled coordinate
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = 7.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.5.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Floating color loupe ring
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
}

fun isBoardColorSwatchNote(text: String, colorHex: String): Boolean {
    val clean = text.trim().uppercase()
    if (clean.length != 7 || !clean.startsWith("#")) return false
    return clean == colorHex.trim().uppercase() && CharacterPaletteGenerator.parseRgb(clean) != null
}

/**
 * Pure inverse mapping from a touch coordinate inside a centered-zoom/pan image box
 * (rendered with either ContentScale.Crop or ContentScale.Fit) to normalized source
 * bitmap coordinates (u, v) in [0, 1], or null when touching outside the fitted image.
 */
fun mapImageTouchToSourceUv(
    touchX: Float,
    touchY: Float,
    boxWidth: Float,
    boxHeight: Float,
    imageWidth: Float,
    imageHeight: Float,
    zoom: Float = 1f,
    panX: Float = 0f,
    panY: Float = 0f,
    isFit: Boolean = false
): Pair<Float, Float>? {
    if (boxWidth <= 0f || boxHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) return null
    val safeZoom = zoom.coerceAtLeast(0.01f)
    val cx = boxWidth / 2f
    val cy = boxHeight / 2f
    // Undo graphicsLayer { translationX = panX; translationY = panY; scaleX = zoom; scaleY = zoom } around center
    val unscaledX = (touchX - cx - panX) / safeZoom + cx
    val unscaledY = (touchY - cy - panY) / safeZoom + cy

    val scaleX = boxWidth / imageWidth
    val scaleY = boxHeight / imageHeight
    val contentScale = if (isFit) minOf(scaleX, scaleY) else maxOf(scaleX, scaleY)
    val drawnW = imageWidth * contentScale
    val drawnH = imageHeight * contentScale
    val left = (boxWidth - drawnW) / 2f
    val top = (boxHeight - drawnH) / 2f

    val u = (unscaledX - left) / drawnW
    val v = (unscaledY - top) / drawnH
    if (u < 0f || u > 1f || v < 0f || v > 1f) {
        return if (isFit) null else u.coerceIn(0f, 1f) to v.coerceIn(0f, 1f)
    }
    return u to v
}

fun sampleBitmapHexAtTouch(
    bitmap: Bitmap,
    touchX: Float,
    touchY: Float,
    boxWidth: Float,
    boxHeight: Float,
    zoom: Float = 1f,
    panX: Float = 0f,
    panY: Float = 0f,
    isFit: Boolean = false
): String? {
    if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
    val (u, v) = mapImageTouchToSourceUv(
        touchX = touchX,
        touchY = touchY,
        boxWidth = boxWidth,
        boxHeight = boxHeight,
        imageWidth = bitmap.width.toFloat(),
        imageHeight = bitmap.height.toFloat(),
        zoom = zoom,
        panX = panX,
        panY = panY,
        isFit = isFit
    ) ?: return null
    val px = (u * (bitmap.width - 1)).roundToInt().coerceIn(0, bitmap.width - 1)
    val py = (v * (bitmap.height - 1)).roundToInt().coerceIn(0, bitmap.height - 1)
    val argb = runCatching { bitmap.getPixel(px, py) }.getOrNull() ?: return null
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return String.format("#%02X%02X%02X", r, g, b)
}

@Composable
fun BoardEyedropperBottomDock(
    sampledHex: String?,
    onCopyHex: (String) -> Unit,
    onAddColorCard: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val swatchColor = sampledHex?.toComposeColorOrNull()

    var feedbackText by remember { mutableStateOf<String?>(null) }
    var feedbackSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(feedbackSeq) {
        if (feedbackSeq > 0 && feedbackText != null) {
            kotlinx.coroutines.delay(1100L)
            feedbackText = null
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = feedbackText != null,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(160))
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("board_eyedropper_feedback_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inversePrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = feedbackText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.testTag("board_eyedropper_dock"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (swatchColor != null && sampledHex != null) {
                    val upperHex = sampledHex.uppercase()
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Column {
                        Text(
                            text = upperHex,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.boardEyedropperDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                    FilledIconButton(
                        onClick = {
                            onAddColorCard(upperHex)
                            feedbackText = "${strings.boardEyedropperCardAddedMsg}: $upperHex"
                            feedbackSeq++
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("board_eyedropper_add_card")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddBox,
                            contentDescription = strings.boardEyedropperAddCardDesc,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Color", upperHex))
                            }
                            onCopyHex(upperHex)
                            feedbackText = "${strings.charactersColorCopiedMsg}: $upperHex"
                            feedbackSeq++
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("board_eyedropper_copy")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.charactersCopyColorDesc,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.boardEyedropperHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("board_eyedropper_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeBtn
                    )
                }
            }
        }
    }
}
