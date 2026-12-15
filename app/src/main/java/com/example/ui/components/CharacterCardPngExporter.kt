package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.model.CharacterCardItem
import com.example.model.CharacterPaletteGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import kotlin.math.max

object CharacterCardPngExporter {

    fun renderCharacterBitmap(
        card: CharacterCardItem,
        @Suppress("UNUSED_PARAMETER") surfaceColorArgb: Int = Color.parseColor("#181A1F"),
        cardColorArgb: Int = Color.parseColor("#21242B"),
        @Suppress("UNUSED_PARAMETER") borderColorArgb: Int = Color.parseColor("#3B3F4A"),
        textColorArgb: Int = Color.WHITE,
        secondaryTextArgb: Int = Color.parseColor("#C2C7D1")
    ): Bitmap {
        val width = 1200
        val contentW = width.toFloat()
        val splitCardH = 980f
        val hasName = card.name.isNotBlank()
        val hasDesc = card.description.isNotBlank()

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextArgb
            textSize = 34f
        }

        val nameBoxH = if (hasName) 116f else 0f
        val descLayout = if (hasDesc) {
            StaticLayout.Builder.obtain(
                card.description.trim(),
                0,
                card.description.trim().length,
                descPaint,
                (contentW - 72f).toInt().coerceAtLeast(100)
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(8f, 1f)
                .build()
        } else null
        val descBoxH = if (descLayout != null) max(140f, descLayout.height + 56f) else 0f

        var totalH = splitCardH
        if (hasName) totalH += nameBoxH
        if (hasDesc) totalH += descBoxH

        val bitmap = Bitmap.createBitmap(width, totalH.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cardColorArgb
        }

        // Frameless edge-to-edge split card (left palette swatches + right character image)
        val halfW = contentW / 2f
        val swatches = card.swatches.ifEmpty { emptyList() }
        val swatchPaint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }
        val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val swatchCount = swatches.size.coerceAtLeast(1)
        swatches.forEachIndexed { idx, sw ->
            val top = (splitCardH * idx) / swatchCount
            val bottom = (splitCardH * (idx + 1)) / swatchCount
            val parsed = runCatching { Color.parseColor(sw.hex) }.getOrElse { Color.GRAY }
            swatchPaint.color = parsed
            canvas.drawRect(0f, top, halfW, bottom + 1f, swatchPaint)

            hexPaint.color = if (CharacterPaletteGenerator.isLightColorHex(sw.hex)) {
                Color.argb(185, 20, 22, 28)
            } else {
                Color.argb(215, 255, 255, 255)
            }
            val textY = (top + bottom) / 2f - (hexPaint.descent() + hexPaint.ascent()) / 2f
            canvas.drawText(sw.hex.uppercase(), 28f, textY, hexPaint)
        }

        // Right image area
        val rightRect = RectF(halfW, 0f, contentW, splitCardH)
        val imgBgPaint = Paint().apply { color = Color.BLACK }
        canvas.drawRect(rightRect, imgBgPaint)

        val imgPath = card.currentImagePath
        val loaded = if (!imgPath.isNullOrBlank() && File(imgPath).exists()) {
            runCatching { BitmapFactory.decodeFile(imgPath) }.getOrNull()
        } else null

        if (loaded != null) {
            try {
                val dstRatio = rightRect.width() / rightRect.height()
                val srcRatio = loaded.width.toFloat() / loaded.height.toFloat().coerceAtLeast(1f)
                val srcRect = if (srcRatio > dstRatio) {
                    val cropW = (loaded.height * dstRatio).toInt().coerceIn(1, loaded.width)
                    val xOff = (loaded.width - cropW) / 2
                    Rect(xOff, 0, xOff + cropW, loaded.height)
                } else {
                    val cropH = (loaded.width / dstRatio).toInt().coerceIn(1, loaded.height)
                    val yOff = (loaded.height - cropH) / 2
                    Rect(0, yOff, loaded.width, yOff + cropH)
                }
                canvas.drawBitmap(loaded, srcRect, rightRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } finally {
                loaded.recycle()
            }
        } else {
            drawSilhouettePlaceholder(canvas, rightRect)
        }

        var cursorY = splitCardH
        if (hasName) {
            val nameRect = RectF(0f, cursorY, contentW, cursorY + nameBoxH)
            canvas.drawRect(nameRect, boxFillPaint)
            namePaint.textAlign = Paint.Align.CENTER
            val baseline = nameRect.centerY() - (namePaint.descent() + namePaint.ascent()) / 2f
            canvas.drawText(card.name.trim().take(48), nameRect.centerX(), baseline, namePaint)
            cursorY = nameRect.bottom
        }

        if (hasDesc && descLayout != null) {
            val descRect = RectF(0f, cursorY, contentW, cursorY + descBoxH)
            canvas.drawRect(descRect, boxFillPaint)
            canvas.save()
            canvas.translate(36f, descRect.centerY() - descLayout.height / 2f)
            descLayout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun drawSilhouettePlaceholder(canvas: Canvas, bounds: RectF) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val unit = bounds.width() * 0.22f
        // Head
        canvas.drawCircle(cx, cy - unit * 2.15f, unit * 0.72f, paint)
        // Torso
        val torsoRect = RectF(
            cx - unit * 1.18f,
            cy - unit * 1.12f,
            cx + unit * 1.18f,
            cy + unit * 1.05f
        )
        canvas.drawRoundRect(torsoRect, unit * 0.42f, unit * 0.42f, paint)
        // Lower body / pillar legs matching minimalist silhouette
        val legsRect = RectF(
            cx - unit * 0.56f,
            cy + unit * 0.85f,
            cx + unit * 0.56f,
            cy + unit * 2.95f
        )
        canvas.drawRect(legsRect, paint)
    }

    suspend fun saveToGalleryOrUri(
        context: Context,
        card: CharacterCardItem,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle."
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCharacterBitmap(card)
            try {
                if (targetUri != null) {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        writePng(bitmap, out)
                    } ?: error("PNG write failed")
                    successMessage
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val safeSlug = card.name.trim()
                        .lowercase()
                        .replace(Regex("[^a-z0-9]+"), "_")
                        .trim('_')
                        .take(24)
                        .ifBlank { "personaje" }
                    val fileName = "wiggle_${safeSlug}_${System.currentTimeMillis()}.png"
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
