package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.graphics.scale
import com.example.model.decodePixelGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PixelatedBitmapResult(
    val bitmap: Bitmap,
    val aspectRatio: Float,
    val paletteHex: List<String>
)

object PixelatedImageHelper {

    val allPresetDims: List<Int> = listOf(2, 3, 4, 5, 6, 8, 12, 16, 24)
    val supportedDims: List<Int> = listOf(2, 3, 4, 5)

    private val pixelCache = object : LruCache<String, PixelatedBitmapResult>(48) {}
    private val blurCache = object : LruCache<String, Bitmap>(24) {}

    private fun pixelCacheKey(filePath: String, cols: Int, rows: Int): String {
        val mod = runCatching { File(filePath).lastModified() }.getOrDefault(0L)
        return "pix|$filePath|${cols}x${rows}|$mod"
    }

    private fun hasNormalizedCrop(
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float
    ): Boolean = cropLeft > 0.002f || cropTop > 0.002f || cropRight < 0.998f || cropBottom < 0.998f

    private fun cropNormalizedBitmap(
        src: Bitmap,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float
    ): Bitmap {
        if (!hasNormalizedCrop(cropLeft, cropTop, cropRight, cropBottom)) return src
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val l = cropLeft.coerceIn(0f, 0.95f)
        val t = cropTop.coerceIn(0f, 0.95f)
        val r = cropRight.coerceIn((l + 0.02f).coerceAtMost(1f), 1f)
        val b = cropBottom.coerceIn((t + 0.02f).coerceAtMost(1f), 1f)
        val xPx = (l * w).roundToInt().coerceIn(0, (w - 1).coerceAtLeast(0))
        val yPx = (t * h).roundToInt().coerceIn(0, (h - 1).coerceAtLeast(0))
        val cropW = ((r - l) * w).roundToInt().coerceIn(1, (w - xPx).coerceAtLeast(1))
        val cropH = ((b - t) * h).roundToInt().coerceIn(1, (h - yPx).coerceAtLeast(1))
        return Bitmap.createBitmap(src, xPx, yPx, cropW, cropH)
    }

    private fun blurCacheKey(
        filePath: String,
        radius: Float,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ): String {
        val mod = runCatching { File(filePath).lastModified() }.getOrDefault(0L)
        val rInt = radius.roundToInt().coerceIn(1, 50)
        val cl = (cropLeft.coerceIn(0f, 1f) * 1000f).roundToInt()
        val ct = (cropTop.coerceIn(0f, 1f) * 1000f).roundToInt()
        val cr = (cropRight.coerceIn(0f, 1f) * 1000f).roundToInt()
        val cb = (cropBottom.coerceIn(0f, 1f) * 1000f).roundToInt()
        return "blur|$filePath|$rInt|$cl,$ct,$cr,$cb|$mod"
    }

    fun getCachedPixelatedFromFile(filePath: String, gridDim: Int): PixelatedBitmapResult? {
        if (filePath.isBlank()) return null
        val spec = decodePixelGrid(gridDim) ?: return null
        val cached = pixelCache.get(pixelCacheKey(filePath, spec.cols, spec.rows))
        return cached?.takeIf { !it.bitmap.isRecycled }
    }

    fun getCachedBlurredFromFile(
        filePath: String,
        radius: Float,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ): Bitmap? {
        if (filePath.isBlank() || radius <= 0.5f) return null
        val cached = blurCache.get(blurCacheKey(filePath, radius, cropLeft, cropTop, cropRight, cropBottom))
        return cached?.takeIf { !it.isRecycled }
    }

    fun decodeSourceSampled(filePath: String, maxSize: Int = 512): Bitmap? {
        val file = File(filePath)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSize || bounds.outHeight / sampleSize > maxSize) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(filePath, opts)
    }

    fun decodeUriSampled(context: Context, uri: Uri, maxSize: Int = 512): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSize || bounds.outHeight / sampleSize > maxSize) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    fun buildPixelatedBitmapResult(
        source: Bitmap,
        gridDim: Int
    ): PixelatedBitmapResult {
        val spec = decodePixelGrid(gridDim)
        val cols = spec?.cols ?: gridDim.coerceIn(2, 24)
        val rows = spec?.rows ?: gridDim.coerceIn(2, 24)
        return buildPixelatedBitmapResult(source, cols, rows)
    }

    fun buildPixelatedBitmapResult(
        source: Bitmap,
        cols: Int,
        rows: Int
    ): PixelatedBitmapResult {
        val safeCols = cols.coerceIn(2, 24)
        val safeRows = rows.coerceIn(2, 24)
        val aspect = if (source.height > 0) {
            (source.width.toFloat() / source.height.toFloat()).coerceIn(0.25f, 4f)
        } else {
            1f
        }
        val gridBitmap = source.scale(safeCols, safeRows, filter = true)
        val total = safeCols * safeRows
        val pixels = IntArray(total)
        gridBitmap.getPixels(pixels, 0, safeCols, 0, 0, safeCols, safeRows)
        val colors = if (total <= 30) {
            pixels.map { px -> String.format(Locale.US, "#%06X", px and 0x00FFFFFF) }
        } else {
            val picked = LinkedHashSet<String>(30)
            val step = (total / 30f).coerceAtLeast(1f)
            var cursor = 0f
            while (picked.size < 30 && cursor.roundToInt() < total) {
                val px = pixels[cursor.roundToInt().coerceIn(0, total - 1)]
                picked.add(String.format(Locale.US, "#%06X", px and 0x00FFFFFF))
                cursor += step
            }
            if (picked.size < 30) {
                for (px in pixels) {
                    if (picked.size >= 30) break
                    picked.add(String.format(Locale.US, "#%06X", px and 0x00FFFFFF))
                }
            }
            picked.toList()
        }
        return PixelatedBitmapResult(
            bitmap = gridBitmap,
            aspectRatio = aspect,
            paletteHex = colors
        )
    }

    suspend fun loadPixelatedFromFile(
        filePath: String,
        gridDim: Int
    ): PixelatedBitmapResult? = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext null
        val spec = decodePixelGrid(gridDim) ?: return@withContext null
        val key = pixelCacheKey(filePath, spec.cols, spec.rows)
        pixelCache.get(key)?.takeIf { !it.bitmap.isRecycled }?.let { return@withContext it }

        val src = decodeSourceSampled(filePath, maxSize = 420) ?: return@withContext null
        try {
            val result = buildPixelatedBitmapResult(src, spec.cols, spec.rows)
            pixelCache.put(key, result)
            result
        } finally {
            src.recycle()
        }
    }

    suspend fun extractPaletteFromUri(
        context: Context,
        uri: Uri,
        gridDim: Int
    ): PixelatedBitmapResult? = withContext(Dispatchers.IO) {
        val src = decodeUriSampled(context, uri, maxSize = 480) ?: return@withContext null
        try {
            buildPixelatedBitmapResult(src, gridDim)
        } finally {
            src.recycle()
        }
    }

    fun applyFastBoxBlur(source: Bitmap, radius: Float): Bitmap {
        val safeRadius = radius.coerceIn(1f, 50f)
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        // Downscale proportional to blur radius for smooth Gaussian-like bokeh in <8ms
        val downFactor = (1f + safeRadius * 0.22f).coerceIn(1.2f, 8f)
        val workW = (srcW / downFactor).roundToInt().coerceIn(24, 340)
        val workH = (srcH / downFactor).roundToInt().coerceIn(24, 340)
        val small = source.scale(workW, workH, filter = true)

        val pixels = IntArray(workW * workH)
        small.getPixels(pixels, 0, workW, 0, 0, workW, workH)
        val tmp = IntArray(workW * workH)
        val boxRadius = ((safeRadius / downFactor).roundToInt()).coerceIn(2, 16)

        // Two horizontal + vertical separable box passes approximate Gaussian smoothly
        repeat(2) {
            boxBlurHorizontal(pixels, tmp, workW, workH, boxRadius)
            boxBlurVertical(tmp, pixels, workW, workH, boxRadius)
        }
        small.setPixels(pixels, 0, workW, 0, 0, workW, workH)

        // Draw cleanly to output size with bilinear + dithering
        val outW = min(srcW, 900)
        val outH = min(srcH, 900)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(small, Rect(0, 0, workW, workH), Rect(0, 0, outW, outH), paint)
        small.recycle()
        return out
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (y in 0 until h) {
            val rowOff = y * w
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -r..r) {
                val p = src[rowOff + i.coerceIn(0, w - 1)]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until w) {
                dst[rowOff + x] = ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outIdx = (x - r).coerceIn(0, w - 1)
                val inIdx = (x + r + 1).coerceIn(0, w - 1)
                val pOut = src[rowOff + outIdx]
                val pIn = src[rowOff + inIdx]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (x in 0 until w) {
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -r..r) {
                val p = src[i.coerceIn(0, h - 1) * w + x]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outIdx = (y - r).coerceIn(0, h - 1)
                val inIdx = (y + r + 1).coerceIn(0, h - 1)
                val pOut = src[outIdx * w + x]
                val pIn = src[inIdx * w + x]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }

    suspend fun loadBlurredFromFile(
        filePath: String,
        radius: Float,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (filePath.isBlank() || radius <= 0.5f) return@withContext null
        val key = blurCacheKey(filePath, radius, cropLeft, cropTop, cropRight, cropBottom)
        blurCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val decodeCap = if (hasNormalizedCrop(cropLeft, cropTop, cropRight, cropBottom)) 1280 else 680
        val src = decodeSourceSampled(filePath, maxSize = decodeCap) ?: return@withContext null
        val cropped = try {
            cropNormalizedBitmap(src, cropLeft, cropTop, cropRight, cropBottom)
        } finally {
            // Delay recycle until after check if src === cropped
        }
        if (cropped !== src && !src.isRecycled) {
            src.recycle()
        }
        try {
            val blurred = applyFastBoxBlur(cropped, radius)
            blurCache.put(key, blurred)
            blurred
        } finally {
            if (!cropped.isRecycled) cropped.recycle()
        }
    }

    fun renderCrispPixelatedBitmap(
        sourceFilePath: String,
        gridDim: Int,
        maxOutputDim: Int = 1080
    ): Bitmap? {
        val src = decodeSourceSampled(sourceFilePath, maxSize = 720) ?: return null
        val spec = decodePixelGrid(gridDim)
        val safeCols = spec?.cols ?: gridDim.coerceIn(2, 24)
        val safeRows = spec?.rows ?: gridDim.coerceIn(2, 24)
        val aspect = if (src.height > 0) {
            (src.width.toFloat() / src.height.toFloat()).coerceIn(0.2f, 5f)
        } else {
            1f
        }
        val grid = try {
            src.scale(safeCols, safeRows, filter = true)
        } finally {
            src.recycle()
        }
        return try {
            val (outW, outH) = if (aspect >= 1f) {
                maxOutputDim to (maxOutputDim / aspect).roundToInt().coerceAtLeast(safeRows)
            } else {
                (maxOutputDim * aspect).roundToInt().coerceAtLeast(safeCols) to maxOutputDim
            }
            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint().apply {
                isFilterBitmap = false
                isAntiAlias = false
                isDither = false
            }
            val srcRect = Rect(0, 0, safeCols, safeRows)
            val dstRect = Rect(0, 0, outW, outH)
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(grid, srcRect, dstRect, paint)
            output
        } finally {
            grid.recycle()
        }
    }

    fun renderBlurredExportBitmap(
        sourceFilePath: String,
        radius: Float,
        maxOutputDim: Int = 1280,
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ): Bitmap? {
        val decodeCap = if (hasNormalizedCrop(cropLeft, cropTop, cropRight, cropBottom)) max(maxOutputDim, 1920) else maxOutputDim
        val src = decodeSourceSampled(sourceFilePath, maxSize = decodeCap) ?: return null
        val cropped = cropNormalizedBitmap(src, cropLeft, cropTop, cropRight, cropBottom)
        if (cropped !== src && !src.isRecycled) {
            src.recycle()
        }
        return try {
            applyFastBoxBlur(cropped, radius)
        } finally {
            if (!cropped.isRecycled) cropped.recycle()
        }
    }

    suspend fun exportPixelatedPngToGalleryOrUri(
        context: Context,
        sourceFilePath: String,
        gridDim: Int,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle."
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCrispPixelatedBitmap(sourceFilePath, gridDim)
                ?: error("Could not read source image")
            try {
                val spec = decodePixelGrid(gridDim)
                val cols = spec?.cols ?: max(2, gridDim)
                val rows = spec?.rows ?: max(2, gridDim)
                val fileName = "wiggle_pixel_${cols}x${rows}_${System.currentTimeMillis()}.png"
                writeBitmapPngDestination(context, bitmap, fileName, targetUri, successMessage)
            } finally {
                bitmap.recycle()
            }
        }
    }

    suspend fun exportBlurredPngToGalleryOrUri(
        context: Context,
        sourceFilePath: String,
        radius: Float,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle.",
        cropLeft: Float = 0f,
        cropTop: Float = 0f,
        cropRight: Float = 1f,
        cropBottom: Float = 1f
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderBlurredExportBitmap(
                sourceFilePath = sourceFilePath,
                radius = radius,
                cropLeft = cropLeft,
                cropTop = cropTop,
                cropRight = cropRight,
                cropBottom = cropBottom
            )
                ?: error("Could not read source image")
            try {
                val rInt = radius.roundToInt().coerceAtLeast(1)
                val fileName = "wiggle_blur_${rInt}_${System.currentTimeMillis()}.png"
                writeBitmapPngDestination(context, bitmap, fileName, targetUri, successMessage)
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun writeBitmapPngDestination(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        targetUri: Uri?,
        successMessage: String
    ): String {
        if (targetUri != null) {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writePng(bitmap, out)
            } ?: error("PNG write failed")
            return successMessage
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wiggle")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore insert failed")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    writePng(bitmap, out)
                } ?: error("Output stream failed")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return successMessage
        } else {
            error("Use document picker")
        }
    }

    private fun writePng(bitmap: Bitmap, out: OutputStream) {
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            error("PNG compress failed")
        }
    }
}
