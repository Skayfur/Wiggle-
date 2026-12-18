package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.ui.zIndex
import com.example.data.FileMetaCache
import com.example.data.LocalStudioStrings
import com.example.model.BoardImageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private object CroppedBoardBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }

    fun get(cacheKey: String): Bitmap? = cache.get(cacheKey)?.takeIf { !it.isRecycled }

    suspend fun getOrDecode(
        filePath: String,
        maxDimPx: Int = 1440,
        preferRgb565: Boolean = true
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext null
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        val fmtFlag = if (preferRgb565) 565 else 8888
        val cacheKey = "$filePath|${file.lastModified()}|${file.length()}|$maxDimPx|$fmtFlag"
        get(cacheKey)?.let { return@withContext it }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        val maxEdge = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxEdge / sample > maxDimPx * 2) sample *= 2
        val isPngOrAlpha = bounds.outMimeType == "image/png" ||
            bounds.outMimeType == "image/webp" ||
            filePath.endsWith(".png", ignoreCase = true)
        val useRgb565 = preferRgb565 && !isPngOrAlpha

        val decoded = runCatching {
            BitmapFactory.decodeFile(
                filePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull() ?: return@withContext null
        cache.put(cacheKey, decoded)
        decoded
    }
}

@Composable
fun CroppedBoardImage(
    filePath: String,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    contentDescription: String?,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = FilterQuality.Medium,
    maxDecodePx: Int = 1440,
    preferRgb565: Boolean = true,
    modifier: Modifier = Modifier
) {
    val fileMeta = remember(filePath) {
        FileMetaCache.metaKey(filePath)
    }
    val fmtFlag = if (preferRgb565) 565 else 8888
    val initialBmp = remember(filePath, fileMeta, maxDecodePx, fmtFlag) {
        val key = "$filePath|$fileMeta|$maxDecodePx|$fmtFlag"
        CroppedBoardBitmapCache.get(key)?.asImageBitmap()
    }
    var lastValidBmp by remember(filePath) { mutableStateOf<ImageBitmap?>(initialBmp) }
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = initialBmp,
        filePath,
        fileMeta,
        maxDecodePx,
        preferRgb565
    ) {
        var decoded = CroppedBoardBitmapCache.getOrDecode(filePath, maxDecodePx, preferRgb565)
        if (decoded == null && preferRgb565) {
            decoded = CroppedBoardBitmapCache.getOrDecode(filePath, maxDecodePx, preferRgb565 = false)
        }
        val img = decoded?.asImageBitmap()
        if (img != null) {
            lastValidBmp = img
            value = img
        }
    }

    val safeL = cropLeft.coerceIn(0f, 0.94f)
    val safeT = cropTop.coerceIn(0f, 0.94f)
    val safeR = cropRight.coerceIn(safeL + 0.05f, 1f)
    val safeB = cropBottom.coerceIn(safeT + 0.05f, 1f)

    val bmp = imageBitmap ?: lastValidBmp
    if (bmp == null) {
        Box(modifier = modifier.background(Color(0xFF0E0F12)))
    } else {
        Canvas(modifier = modifier) {
            val dstW = size.width.roundToInt().coerceAtLeast(1)
            val dstH = size.height.roundToInt().coerceAtLeast(1)
            val srcW = bmp.width.coerceAtLeast(1)
            val srcH = bmp.height.coerceAtLeast(1)
            val lPx = (safeL * srcW).roundToInt().coerceIn(0, srcW - 1)
            val tPx = (safeT * srcH).roundToInt().coerceIn(0, srcH - 1)
            val rPx = (safeR * srcW).roundToInt().coerceIn(lPx + 1, srcW)
            val bPx = (safeB * srcH).roundToInt().coerceIn(tPx + 1, srcH)
            drawImage(
                image = bmp,
                srcOffset = IntOffset(lPx, tPx),
                srcSize = IntSize((rPx - lPx).coerceAtLeast(1), (bPx - tPx).coerceAtLeast(1)),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(dstW, dstH),
                filterQuality = filterQuality,
                colorFilter = colorFilter
            )
        }
    }
}

private enum class BoardTransformTab {
    CROP,
    COMPRESS
}

private enum class CropDragHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE_BOX
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardCropCompressDialog(
    item: BoardImageItem,
    onDismiss: () -> Unit,
    onRecordSnapshot: () -> Unit = {},
    onApplyCrop: (cropLeft: Float, cropTop: Float, cropRight: Float, cropBottom: Float, nextAspectRatio: Float) -> Unit,
    onCompressFile: (qualityPercent: Int, maxDimensionPx: Int) -> Unit
) {
    val strings = LocalStudioStrings.current
    var activeTab by remember(item.id) { mutableStateOf(BoardTransformTab.CROP) }
    var snapshotRecorded by remember(item.id) { mutableStateOf(false) }

    var cropLeft by remember(item.id) { mutableFloatStateOf(item.cropLeft.coerceIn(0f, 0.88f)) }
    var cropTop by remember(item.id) { mutableFloatStateOf(item.cropTop.coerceIn(0f, 0.88f)) }
    var cropRight by remember(item.id) { mutableFloatStateOf(item.cropRight.coerceIn(0.12f, 1f)) }
    var cropBottom by remember(item.id) { mutableFloatStateOf(item.cropBottom.coerceIn(0.12f, 1f)) }

    var compressQuality by remember(item.id) { mutableIntStateOf(80) }
    var compressMaxDim by remember(item.id) { mutableIntStateOf(1280) }

    val naturalInfo by produceState<Triple<Int, Int, ImageBitmap?>?>(
        initialValue = null,
        item.filePath
    ) {
        value = withContext(Dispatchers.IO) {
            val file = File(item.filePath)
            if (!file.exists()) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(item.filePath, bounds)
            val w = bounds.outWidth.coerceAtLeast(1)
            val h = bounds.outHeight.coerceAtLeast(1)
            val bmp = CroppedBoardBitmapCache.getOrDecode(item.filePath, 1024)?.asImageBitmap()
            Triple(w, h, bmp)
        }
    }

    val natW = naturalInfo?.first ?: 100
    val natH = naturalInfo?.second ?: 100
    val natAspect = (natW.toFloat() / natH.toFloat()).coerceIn(0.20f, 5.0f)

    fun ensureSnapshot() {
        if (!snapshotRecorded) {
            snapshotRecorded = true
            onRecordSnapshot()
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(40f)
            .background(Color.Black.copy(alpha = 0.60f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isCompactLandscape = maxHeight < 480.dp || (maxWidth > maxHeight * 1.15f && maxHeight < 540.dp)
            val dialogMaxW = if (isCompactLandscape) (maxWidth * 0.96f).coerceAtMost(700.dp) else (maxWidth * 0.94f).coerceAtMost(540.dp)
            val dialogMaxH = if (isCompactLandscape) (maxHeight * 0.96f).coerceAtLeast(220.dp) else (maxHeight * 0.92f).coerceAtMost(680.dp)

            Surface(
                modifier = Modifier
                    .widthIn(max = dialogMaxW)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxH)
                    .pointerInput(Unit) {
                        detectTapGestures { /* Swallow taps inside dialog surface without merging semantics */ }
                    }
                    .testTag("board_free_transform_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                val previewBmp = naturalInfo?.third
                val primaryColor = MaterialTheme.colorScheme.primary

                @Composable
                fun CropPreviewCanvas(
                    availW: androidx.compose.ui.unit.Dp,
                    availH: androidx.compose.ui.unit.Dp
                ) {
                    val safeW = availW.coerceAtLeast(100.dp)
                    val safeH = availH.coerceAtLeast(100.dp)
                    val boxRatio = if (safeH.value > 0f) safeW.value / safeH.value else 1f
                    val fitW = if (boxRatio > natAspect) safeH * natAspect else safeW
                    val fitH = if (boxRatio > natAspect) safeH else safeW / natAspect

                    Box(
                        modifier = Modifier
                            .size(width = fitW, height = fitH)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0E0F12))
                    ) {
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp,
                                contentDescription = strings.boardCropTab,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        var activeHandle by remember { mutableStateOf<CropDragHandle?>(null) }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("board_crop_canvas")
                                .pointerInput(item.id) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val lx = cropLeft * w
                                            val rx = cropRight * w
                                            val ty = cropTop * h
                                            val by = cropBottom * h
                                            val hitRadius = 42.dp.toPx()
                                            val corners = listOf(
                                                CropDragHandle.TOP_LEFT to hypot(start.x - lx, start.y - ty),
                                                CropDragHandle.TOP_RIGHT to hypot(start.x - rx, start.y - ty),
                                                CropDragHandle.BOTTOM_LEFT to hypot(start.x - lx, start.y - by),
                                                CropDragHandle.BOTTOM_RIGHT to hypot(start.x - rx, start.y - by)
                                            )
                                            val nearest = corners.minByOrNull { it.second }
                                            activeHandle = when {
                                                nearest != null && nearest.second <= hitRadius -> nearest.first
                                                start.x in lx..rx && start.y in ty..by -> CropDragHandle.MOVE_BOX
                                                else -> nearest?.first
                                            }
                                        },
                                        onDragEnd = { activeHandle = null },
                                        onDragCancel = { activeHandle = null }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val dx = dragAmount.x / w
                                        val dy = dragAmount.y / h
                                        val minSpan = 0.12f
                                        when (activeHandle) {
                                            CropDragHandle.TOP_LEFT -> {
                                                cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                            }
                                            CropDragHandle.TOP_RIGHT -> {
                                                cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                            }
                                            CropDragHandle.BOTTOM_LEFT -> {
                                                cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                            }
                                            CropDragHandle.BOTTOM_RIGHT -> {
                                                cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                            }
                                            CropDragHandle.MOVE_BOX -> {
                                                val cw = cropRight - cropLeft
                                                val ch = cropBottom - cropTop
                                                val nl = (cropLeft + dx).coerceIn(0f, (1f - cw).coerceAtLeast(0f))
                                                val nt = (cropTop + dy).coerceIn(0f, (1f - ch).coerceAtLeast(0f))
                                                cropLeft = nl
                                                cropRight = (nl + cw).coerceAtMost(1f)
                                                cropTop = nt
                                                cropBottom = (nt + ch).coerceAtMost(1f)
                                            }
                                            null -> Unit
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val lx = cropLeft * w
                            val ty = cropTop * h
                            val rx = cropRight * w
                            val by = cropBottom * h
                            val shade = Color.Black.copy(alpha = 0.56f)

                            drawRect(shade, Offset.Zero, Size(w, ty))
                            drawRect(shade, Offset(0f, by), Size(w, (h - by).coerceAtLeast(0f)))
                            drawRect(shade, Offset(0f, ty), Size(lx, (by - ty).coerceAtLeast(0f)))
                            drawRect(shade, Offset(rx, ty), Size((w - rx).coerceAtLeast(0f), (by - ty).coerceAtLeast(0f)))

                            val boxW = (rx - lx).coerceAtLeast(1f)
                            val boxH = (by - ty).coerceAtLeast(1f)
                            drawRect(
                                color = primaryColor,
                                topLeft = Offset(lx, ty),
                                size = Size(boxW, boxH),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            val handleRadius = 8.dp.toPx()
                            listOf(
                                Offset(lx, ty),
                                Offset(rx, ty),
                                Offset(lx, by),
                                Offset(rx, by)
                            ).forEach { corner ->
                                drawCircle(color = Color.White, radius = handleRadius, center = corner)
                                drawCircle(color = primaryColor, radius = handleRadius * 0.72f, center = corner)
                            }
                        }
                    }
                }

                @Composable
                fun CropActionButtons() {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ensureSnapshot()
                                cropLeft = 0f
                                cropTop = 0f
                                cropRight = 1f
                                cropBottom = 1f
                                onApplyCrop(0f, 0f, 1f, 1f, natAspect)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_reset_crop_button")
                        ) {
                            Text(strings.boardResetCropBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                ensureSnapshot()
                                val cropNormW = (cropRight - cropLeft).coerceIn(0.05f, 1f)
                                val cropNormH = (cropBottom - cropTop).coerceIn(0.05f, 1f)
                                val nextAspect = ((natW * cropNormW) / (natH * cropNormH)).coerceIn(0.20f, 5.0f)
                                onApplyCrop(cropLeft, cropTop, cropRight, cropBottom, nextAspect)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("board_apply_crop_button")
                        ) {
                            Text(strings.boardApplyCropBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                @Composable
                fun CompressPanelContent() {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${strings.boardCompressQualityLabel}: $compressQuality%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Slider(
                                value = compressQuality.toFloat(),
                                onValueChange = { compressQuality = it.roundToInt().coerceIn(20, 95) },
                                valueRange = 20f..95f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("board_compress_quality_slider")
                            )
                            Text(
                                text = strings.boardCompressMaxResLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    720 to "720p",
                                    1280 to "1280p",
                                    2048 to "2048p",
                                    4096 to strings.boardCompressOriginalRes
                                ).forEach { (dim, label) ->
                                    FilterChip(
                                        selected = compressMaxDim == dim,
                                        onClick = { compressMaxDim = dim },
                                        label = { Text(label, maxLines = 1, softWrap = false) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    ensureSnapshot()
                                    onCompressFile(compressQuality, compressMaxDim)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("board_compress_file_button")
                            ) {
                                Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.boardCompressFileBtn)
                            }
                        }
                    }
                }

                @Composable
                fun HeaderAndTabs(compact: Boolean) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.boardFreeTransformBtn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("board_free_transform_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeTab == BoardTransformTab.CROP,
                            onClick = { activeTab = BoardTransformTab.CROP },
                            label = { Text(strings.boardCropTab, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier.testTag("board_transform_tab_crop")
                        )
                        FilterChip(
                            selected = activeTab == BoardTransformTab.COMPRESS,
                            onClick = { activeTab = BoardTransformTab.COMPRESS },
                            label = { Text(strings.boardCompressTab, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier.testTag("board_transform_tab_compress")
                        )
                    }
                }

                if (isCompactLandscape && activeTab == BoardTransformTab.CROP) {
                    val landscapePreviewMaxH = (dialogMaxH - 28.dp).coerceIn(130.dp, 290.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = 130.dp, max = landscapePreviewMaxH),
                            contentAlignment = Alignment.Center
                        ) {
                            CropPreviewCanvas(availW = maxWidth, availH = maxHeight)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeaderAndTabs(compact = true)
                            CropActionButtons()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeaderAndTabs(compact = false)
                        when (activeTab) {
                            BoardTransformTab.CROP -> {
                                val portraitPreviewMaxH = (dialogMaxH - 180.dp).coerceIn(160.dp, 320.dp)
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = portraitPreviewMaxH),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CropPreviewCanvas(availW = maxWidth, availH = maxHeight)
                                }
                                CropActionButtons()
                            }
                            BoardTransformTab.COMPRESS -> {
                                CompressPanelContent()
                            }
                        }
                    }
                }
            }
        }
    }
}
