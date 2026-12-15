package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.math.ceil

object ColorPalettePngExporter {

    fun renderPaletteBitmap(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") harmonyLabel: String,
        hexColors: List<String>,
        widthPx: Int = 1200,
        heightPx: Int = 900,
        sphereSpec: ColorSpherePreviewSpec? = null
    ): Bitmap {
        val safeColors = hexColors.ifEmpty { listOf("#2B2D42", "#8D99AE", "#EDF2F4", "#EF233C", "#D90429") }
        val cols = when (safeColors.size) {
            4 -> 2
            9 -> 3
            16 -> 4
            25 -> 5
            in 1..6 -> safeColors.size
            else -> 6
        }
        val rows = ceil(safeColors.size / cols.toFloat()).toInt().coerceAtLeast(1)

        if (sphereSpec != null) {
            val sphereAreaW = 580
            val swatchAreaW = 740
            val totalW = sphereAreaW + swatchAreaW
            val totalH = 600
            val spherePx = 520

            val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.TRANSPARENT)

            val shadowArgb = parseHexArgb(sphereSpec.shadowHex, 0xFF4E0538.toInt())
            val baseArgb = parseHexArgb(sphereSpec.baseHex, 0xFFAF0624.toInt())
            val lightArgb = parseHexArgb(sphereSpec.lightHex, 0xFFF44D31.toInt())
            val bounceArgb = parseHexArgb(sphereSpec.bounceHex, 0xFF7D2C5C.toInt())

            val sphereBmp = renderSphereAndroidBitmap(
                sizePx = spherePx,
                shadowArgb = shadowArgb,
                baseArgb = baseArgb,
                lightArgb = lightArgb,
                bounceArgb = bounceArgb,
                lightBalance = sphereSpec.lightBalance
            )
            try {
                val sphereLeft = (sphereAreaW - spherePx) / 2f
                val sphereTop = (totalH - spherePx) / 2f
                canvas.drawBitmap(sphereBmp, sphereLeft, sphereTop, Paint(Paint.FILTER_BITMAP_FLAG))
            } finally {
                sphereBmp.recycle()
            }

            val gridTop = (totalH - spherePx) / 2
            val gridHeight = spherePx
            val swatchPaint = Paint().apply {
                isAntiAlias = false
                style = Paint.Style.FILL
            }
            safeColors.forEachIndexed { idx, hex ->
                val r = idx / cols
                val c = idx % cols
                val left = sphereAreaW + (c * swatchAreaW) / cols
                val right = sphereAreaW + ((c + 1) * swatchAreaW) / cols
                val top = gridTop + (r * gridHeight) / rows
                val bottom = gridTop + ((r + 1) * gridHeight) / rows
                val parsed = runCatching { Color.parseColor(hex) }.getOrElse { Color.GRAY }
                swatchPaint.color = parsed
                canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), swatchPaint)
            }

            return bitmap
        }

        val targetWidth = widthPx
        val targetHeight = when {
            cols == rows -> widthPx
            rows > 1 -> ((widthPx.toFloat() * rows.toFloat()) / cols.toFloat()).toInt().coerceAtLeast(360)
            else -> heightPx
        }

        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val swatchPaint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }

        safeColors.forEachIndexed { idx, hex ->
            val r = idx / cols
            val c = idx % cols
            val left = (c * targetWidth) / cols
            val right = ((c + 1) * targetWidth) / cols
            val top = (r * targetHeight) / rows
            val bottom = ((r + 1) * targetHeight) / rows
            val parsed = runCatching { Color.parseColor(hex) }.getOrElse { Color.GRAY }
            swatchPaint.color = parsed
            canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), swatchPaint)
        }

        return bitmap
    }

    private fun parseHexArgb(hex: String, fallback: Int): Int {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return fallback
        val parsed = clean.toLongOrNull(16) ?: return fallback
        return (0xFF shl 24) or (parsed and 0xFFFFFFL).toInt()
    }

    suspend fun saveToGalleryOrUri(
        context: Context,
        title: String,
        harmonyLabel: String,
        hexColors: List<String>,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle.",
        sphereSpec: ColorSpherePreviewSpec? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderPaletteBitmap(
                title = title,
                harmonyLabel = harmonyLabel,
                hexColors = hexColors,
                sphereSpec = sphereSpec
            )
            try {
                if (targetUri != null) {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        writePng(bitmap, out)
                    } ?: error("PNG write failed")
                    successMessage
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val fileName = "wiggle_paleta_${System.currentTimeMillis()}.png"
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
                    successMessage
                } else {
                    error("Use document picker")
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun writePng(bitmap: Bitmap, out: OutputStream) {
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
            error("PNG compress failed")
        }
    }
}
