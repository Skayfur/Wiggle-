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
        title: String,
        harmonyLabel: String,
        hexColors: List<String>,
        widthPx: Int = 1280,
        heightPx: Int = 960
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
        val isSquarePixelPalette = safeColors.size in listOf(4, 9, 16, 25)
        val dynamicHeight = when {
            isSquarePixelPalette -> widthPx + 110
            safeColors.size > 6 -> (240 + rows * 172 + 60).coerceAtLeast(heightPx)
            else -> heightPx
        }

        val bitmap = Bitmap.createBitmap(widthPx, dynamicHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(16, 17, 21))

        val pad = 52f
        val headerH = 120f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 210, 214, 224)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(title.ifBlank { "Wiggle Palette" }, pad, pad + 48f, titlePaint)
        canvas.drawText("$harmonyLabel · ${safeColors.size}", pad, pad + 88f, subtitlePaint)

        val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val totalW = widthPx - pad * 2f

        if (safeColors.size <= 6 && !isSquarePixelPalette) {
            val footerH = 110f
            val swatchTop = pad + headerH
            val swatchBottom = dynamicHeight - pad - footerH
            val gap = 4f
            val colW = (totalW - gap * (cols - 1)) / cols.toFloat()

            val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val rgbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 200, 204, 214)
                textSize = 19f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            safeColors.forEachIndexed { idx, hex ->
                val left = pad + idx * (colW + gap)
                val rect = RectF(left, swatchTop, left + colW, swatchBottom)
                val parsed = runCatching { Color.parseColor(hex) }.getOrElse { Color.GRAY }
                swatchPaint.color = parsed
                canvas.drawRoundRect(rect, 4f, 4f, swatchPaint)

                val cx = left + colW / 2f
                canvas.drawText(hex.uppercase(), cx, swatchBottom + 48f, hexPaint)
                canvas.drawText(
                    "RGB ${Color.red(parsed)},${Color.green(parsed)},${Color.blue(parsed)}",
                    cx,
                    swatchBottom + 80f,
                    rgbPaint
                )
            }
        } else {
            val gridTop = pad + headerH
            val gridHeight = dynamicHeight - gridTop - pad
            val gap = 4f
            val tileW = (totalW - gap * (cols - 1)) / cols.toFloat()
            val tileH = (gridHeight - gap * (rows - 1)) / rows.toFloat()

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = if (cols <= 4) 24f else 19f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            safeColors.forEachIndexed { idx, hex ->
                val r = idx / cols
                val c = idx % cols
                val left = pad + c * (tileW + gap)
                val top = gridTop + r * (tileH + gap)
                val rect = RectF(left, top, left + tileW, top + tileH)
                val parsed = runCatching { Color.parseColor(hex) }.getOrElse { Color.GRAY }
                swatchPaint.color = parsed
                canvas.drawRoundRect(rect, 3f, 3f, swatchPaint)

                val lum = (0.299f * Color.red(parsed) + 0.587f * Color.green(parsed) + 0.114f * Color.blue(parsed)) / 255f
                labelPaint.color = if (lum > 0.62f) Color.argb(225, 18, 18, 22) else Color.argb(240, 248, 249, 252)
                canvas.drawText(
                    hex.uppercase(),
                    left + tileW / 2f,
                    top + tileH - 16f,
                    labelPaint
                )
            }
        }

        return bitmap
    }

    suspend fun saveToGalleryOrUri(
        context: Context,
        title: String,
        harmonyLabel: String,
        hexColors: List<String>,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle."
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderPaletteBitmap(title, harmonyLabel, hexColors)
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
