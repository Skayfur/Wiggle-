package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.core.content.res.ResourcesCompat
import com.example.model.ImportedFontItem
import com.example.model.StudioFontOption
import com.example.model.TextCardItem
import com.example.model.TextCardTextLayer
import com.example.model.TextPositionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object TextCardPngExporter {
    const val TRANSPARENT_BG = "TRANSPARENT"

    fun resolveTypefaceByKey(
        context: Context,
        fontKey: String,
        importedFonts: List<ImportedFontItem>
    ): Typeface {
        val base = if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
            val fontId = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
            val custom = importedFonts.firstOrNull { it.id == fontId }
            if (custom != null && File(custom.filePath).exists()) {
                runCatching { Typeface.createFromFile(custom.filePath) }.getOrNull()
            } else {
                null
            }
        } else {
            val opt = StudioFontOption.fromKey(fontKey)
            runCatching { ResourcesCompat.getFont(context, opt.fontResId) }.getOrNull()
        }
        return base ?: Typeface.DEFAULT
    }

    fun resolveAndroidTypeface(
        context: Context,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>,
        ignoreCardBoldItalic: Boolean = false
    ): Typeface {
        val base = resolveTypefaceByKey(context, card.fontKey, importedFonts)
        if (ignoreCardBoldItalic) {
            return Typeface.create(base, Typeface.NORMAL)
        }
        val style = when {
            card.isBold && card.isItalic -> Typeface.BOLD_ITALIC
            card.isBold -> Typeface.BOLD
            card.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    fun renderCardBitmap(
        context: Context,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>
    ): Bitmap {
        return if (card.aspectRatio > 1.2f) {
            renderBitmapInternal(context, card, importedFonts, widthPx = 2560, heightPx = 1440)
        } else {
            renderBitmapInternal(context, card, importedFonts, widthPx = 1920, heightPx = 1920)
        }
    }

    fun renderSquareBitmap(
        context: Context,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>,
        sizePx: Int = 1080
    ): Bitmap = renderBitmapInternal(context, card, importedFonts, widthPx = sizePx, heightPx = sizePx)

    private fun renderBitmapInternal(
        context: Context,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val minDim = min(widthPx, heightPx)
        val scale = minDim / 340f

        // 1. Background solid color or dithered multi-stop linear gradient
        if (!card.bgColorHex.equals(TRANSPARENT_BG, ignoreCase = true)) {
            val bgColor1 = runCatching { Color.parseColor(card.bgColorHex) }.getOrElse { Color.rgb(27, 27, 32) }
            val bgColor2 = card.bgGradientHex?.let { runCatching { Color.parseColor(it) }.getOrNull() }
            if (bgColor2 != null) {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                    shader = computeAndroidLinearGradient(
                        color1 = bgColor1,
                        color2 = bgColor2,
                        angleDeg = card.gradientAngleDeg,
                        cx = widthPx / 2f,
                        cy = heightPx / 2f,
                        halfW = widthPx / 2f,
                        halfH = heightPx / 2f
                    )
                }
                canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgPaint)
            } else {
                canvas.drawColor(bgColor1)
            }
        }

        // 2. Background image, pixelated mosaic, or blurred backdrop
        val bgPath = card.bgImagePath
        if (!bgPath.isNullOrBlank() && File(bgPath).exists()) {
            val pixelDim = card.bgPixelDim
            val blurRadius = card.bgBlurRadius
            if (pixelDim in 2..24) {
                val src = PixelatedImageHelper.decodeSourceSampled(bgPath, maxSize = 640)
                if (src != null) {
                    val res = PixelatedImageHelper.buildPixelatedBitmapResult(src, pixelDim)
                    src.recycle()
                    try {
                        drawBitmapCenterCrop(canvas, res.bitmap, widthPx, heightPx, crispPixelated = true)
                    } finally {
                        res.bitmap.recycle()
                    }
                }
            } else if (blurRadius > 0.5f) {
                val blurred = PixelatedImageHelper.renderBlurredExportBitmap(bgPath, blurRadius, maxOutputDim = 1280)
                if (blurred != null) {
                    try {
                        drawBitmapCenterCrop(canvas, blurred, widthPx, heightPx, crispPixelated = false)
                    } finally {
                        blurred.recycle()
                    }
                }
            } else {
                val src = PixelatedImageHelper.decodeSourceSampled(bgPath, maxSize = max(widthPx, heightPx))
                if (src != null) {
                    try {
                        drawBitmapCenterCrop(canvas, src, widthPx, heightPx, crispPixelated = false)
                    } finally {
                        src.recycle()
                    }
                }
            }
        }

        // 3. Geometric shape layers behind text
        drawAndroidShapeLayer(context, canvas, widthPx, heightPx, card)

        // 4. Main Text layer (matching StyledTextCardContent block placement & intrinsic width)
        drawPrimaryTextLayer(
            context = context,
            canvas = canvas,
            card = card,
            importedFonts = importedFonts,
            widthPx = widthPx,
            heightPx = heightPx,
            scale = scale
        )

        // 5. Extra Text layers on top
        card.extraTextLayers.forEach { layer ->
            if (layer.text.isNotBlank()) {
                drawExtraTextLayer(
                    context = context,
                    canvas = canvas,
                    layer = layer,
                    importedFonts = importedFonts,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    scale = scale
                )
            }
        }

        return bitmap
    }

    private fun drawPrimaryTextLayer(
        context: Context,
        canvas: Canvas,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>,
        widthPx: Int,
        heightPx: Int,
        scale: Float
    ) {
        val fgBase = runCatching { Color.parseColor(card.textColorHex) }.getOrElse { Color.WHITE }
        val fgGradBase = card.textGradientHex?.let { runCatching { Color.parseColor(it) }.getOrNull() }
        val alphaByte = (card.textAlpha * 255f).roundToInt().coerceIn(25, 255)
        val fgColor1 = Color.argb(alphaByte, Color.red(fgBase), Color.green(fgBase), Color.blue(fgBase))
        val fgColor2 = fgGradBase?.let {
            Color.argb(alphaByte, Color.red(it), Color.green(it), Color.blue(it))
        }

        val hasPerCharStyles = card.perCharBold.isNotEmpty() || card.perCharItalic.isNotEmpty()
        val hasPerCharUnderline = card.perCharUnderlined.isNotEmpty()

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
            color = fgColor1
            typeface = resolveAndroidTypeface(
                context = context,
                card = card,
                importedFonts = importedFonts,
                ignoreCardBoldItalic = hasPerCharStyles
            )
            textSize = card.fontSizeSp * scale
            letterSpacing = if (card.fontSizeSp > 0f) card.letterSpacingSp / card.fontSizeSp else 0f
            isUnderlineText = card.isUnderlined && !hasPerCharUnderline
            if (card.hasShadow) {
                setShadowLayer(12f * (scale / 3f).coerceAtLeast(1f), 0f, 6f * (scale / 3f).coerceAtLeast(1f), Color.argb(145, 0, 0, 0))
            }
        }

        val displayText = if (card.isUppercase) card.text.uppercase() else card.text
        val spannable = SpannableString(displayText)
        displayText.indices.forEach { i ->
            val charScale = card.perCharScales.getOrNull(i) ?: 1f
            if (charScale != 1f) {
                spannable.setSpan(
                    RelativeSizeSpan(charScale.coerceIn(0.25f, 4.0f)),
                    i,
                    i + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            val charFontKey = card.perCharFontKeys.getOrNull(i).orEmpty()
            if (charFontKey.isNotBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val customTf = resolveTypefaceByKey(context, charFontKey, importedFonts)
                spannable.setSpan(
                    TypefaceSpan(customTf),
                    i,
                    i + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            val charColorHex = card.perCharColors.getOrNull(i).orEmpty()
            if (charColorHex.isNotBlank()) {
                runCatching { Color.parseColor(charColorHex) }.getOrNull()?.let { parsed ->
                    val argb = Color.argb(
                        alphaByte,
                        Color.red(parsed),
                        Color.green(parsed),
                        Color.blue(parsed)
                    )
                    spannable.setSpan(
                        ForegroundColorSpan(argb),
                        i,
                        i + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            if (hasPerCharStyles) {
                val b = card.perCharBold.getOrNull(i) ?: card.isBold
                val itl = card.perCharItalic.getOrNull(i) ?: card.isItalic
                val style = when {
                    b && itl -> Typeface.BOLD_ITALIC
                    b -> Typeface.BOLD
                    itl -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                if (style != Typeface.NORMAL) {
                    spannable.setSpan(
                        StyleSpan(style),
                        i,
                        i + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            if (hasPerCharUnderline) {
                val und = card.perCharUnderlined.getOrNull(i) ?: card.isUnderlined
                if (und) {
                    spannable.setSpan(
                        UnderlineSpan(),
                        i,
                        i + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        val paddingPx = (card.textPaddingDp.coerceIn(0f, 64f) * scale).roundToInt()
        val maxContentWidth = (widthPx - paddingPx * 2).coerceAtLeast(80)
        val layoutAlign = when (card.textAlign) {
            "START" -> Layout.Alignment.ALIGN_NORMAL
            "END" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        val measureLayout = StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, paint, maxContentWidth)
            .setAlignment(layoutAlign)
            .setIncludePad(false)
            .setLineSpacing(0f, (card.lineHeightMultiplier / 1.18f).coerceIn(0.55f, 2.6f))
            .build()

        var maxLineW = 1f
        for (line in 0 until measureLayout.lineCount) {
            val lw = measureLayout.getLineWidth(line)
            if (lw > maxLineW) maxLineW = lw
        }
        val blockWidth = maxLineW.roundToInt().coerceIn(1, maxContentWidth)
        val layout = if (blockWidth < maxContentWidth) {
            StaticLayout.Builder
                .obtain(spannable, 0, spannable.length, paint, blockWidth)
                .setAlignment(layoutAlign)
                .setIncludePad(false)
                .setLineSpacing(0f, (card.lineHeightMultiplier / 1.18f).coerceIn(0.55f, 2.6f))
                .build()
        } else {
            measureLayout
        }

        if (fgColor2 != null) {
            paint.shader = computeAndroidLinearGradient(
                color1 = fgColor1,
                color2 = fgColor2,
                angleDeg = card.effectiveTextGradientAngleDeg,
                cx = blockWidth / 2f,
                cy = (layout.height / 2f).coerceAtLeast(1f),
                halfW = blockWidth / 2f,
                halfH = (layout.height / 2f).coerceAtLeast(1f)
            )
        }

        val pos = card.textPositionEnum
        val leftOffset = when (pos) {
            TextPositionMode.TOP_START, TextPositionMode.CENTER_START, TextPositionMode.BOTTOM_START ->
                paddingPx.toFloat()
            TextPositionMode.TOP_END, TextPositionMode.CENTER_END, TextPositionMode.BOTTOM_END ->
                (widthPx - paddingPx - blockWidth).coerceAtLeast(paddingPx).toFloat()
            else ->
                ((widthPx - blockWidth) / 2f).coerceAtLeast(paddingPx.toFloat())
        }
        val topOffset = when (pos) {
            TextPositionMode.TOP_START, TextPositionMode.TOP_CENTER, TextPositionMode.TOP_END ->
                paddingPx.toFloat()
            TextPositionMode.BOTTOM_START, TextPositionMode.BOTTOM_CENTER, TextPositionMode.BOTTOM_END ->
                (heightPx - paddingPx - layout.height).coerceAtLeast(paddingPx).toFloat()
            else ->
                ((heightPx - layout.height) / 2f).coerceAtLeast(paddingPx.toFloat())
        }

        val pivotX = leftOffset + blockWidth / 2f
        val pivotY = topOffset + layout.height / 2f
        canvas.save()
        canvas.rotate(card.rotationDeg, pivotX, pivotY)
        canvas.translate(leftOffset, topOffset)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawExtraTextLayer(
        context: Context,
        canvas: Canvas,
        layer: TextCardTextLayer,
        importedFonts: List<ImportedFontItem>,
        widthPx: Int,
        heightPx: Int,
        scale: Float
    ) {
        val fgBase = runCatching { Color.parseColor(layer.colorHex) }.getOrElse { Color.WHITE }
        val fgGradBase = layer.gradientHex?.let { runCatching { Color.parseColor(it) }.getOrNull() }
        val alphaByte = (layer.alpha * 255f).roundToInt().coerceIn(25, 255)
        val fgColor1 = Color.argb(alphaByte, Color.red(fgBase), Color.green(fgBase), Color.blue(fgBase))
        val fgColor2 = fgGradBase?.let {
            Color.argb(alphaByte, Color.red(it), Color.green(it), Color.blue(it))
        }
        val baseTf = resolveTypefaceByKey(context, layer.fontKey, importedFonts)
        val tfStyle = when {
            layer.isBold && layer.isItalic -> Typeface.BOLD_ITALIC
            layer.isBold -> Typeface.BOLD
            layer.isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
            color = fgColor1
            typeface = Typeface.create(baseTf, tfStyle)
            textSize = layer.fontSizeSp * scale
            letterSpacing = if (layer.fontSizeSp > 0f) layer.letterSpacingSp / layer.fontSizeSp else 0f
            isUnderlineText = layer.isUnderlined
            if (layer.hasShadow) {
                setShadowLayer(10f * (scale / 3f).coerceAtLeast(1f), 0f, 4f * (scale / 3f).coerceAtLeast(1f), Color.argb(145, 0, 0, 0))
            }
        }
        val display = if (layer.isUppercase) layer.text.uppercase() else layer.text
        val layoutAlign = when (layer.textAlign) {
            "START" -> Layout.Alignment.ALIGN_NORMAL
            "END" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        val maxContentW = (widthPx * 0.9f).roundToInt().coerceAtLeast(60)
        val measure = StaticLayout.Builder
            .obtain(display, 0, display.length, paint, maxContentW)
            .setAlignment(layoutAlign)
            .setIncludePad(false)
            .setLineSpacing(0f, (layer.lineHeightMultiplier / 1.18f).coerceIn(0.55f, 2.6f))
            .build()
        var maxLineW = 1f
        for (i in 0 until measure.lineCount) {
            if (measure.getLineWidth(i) > maxLineW) maxLineW = measure.getLineWidth(i)
        }
        val blockW = maxLineW.roundToInt().coerceIn(1, maxContentW)
        val layout = if (blockW < maxContentW) {
            StaticLayout.Builder
                .obtain(display, 0, display.length, paint, blockW)
                .setAlignment(layoutAlign)
                .setIncludePad(false)
                .setLineSpacing(0f, (layer.lineHeightMultiplier / 1.18f).coerceIn(0.55f, 2.6f))
                .build()
        } else {
            measure
        }
        if (fgColor2 != null) {
            paint.shader = computeAndroidLinearGradient(
                color1 = fgColor1,
                color2 = fgColor2,
                angleDeg = layer.gradientAngleDeg,
                cx = blockW / 2f,
                cy = (layout.height / 2f).coerceAtLeast(1f),
                halfW = blockW / 2f,
                halfH = (layout.height / 2f).coerceAtLeast(1f)
            )
        }
        val cx = widthPx * (0.5f + layer.offsetX.coerceIn(-0.48f, 0.48f))
        val cy = heightPx * (0.5f + layer.offsetY.coerceIn(-0.48f, 0.48f))
        val left = cx - blockW / 2f
        val top = cy - layout.height / 2f
        canvas.save()
        canvas.rotate(layer.rotationDeg, cx, cy)
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawBitmapCenterCrop(
        canvas: Canvas,
        bmp: Bitmap,
        targetW: Int,
        targetH: Int,
        crispPixelated: Boolean
    ) {
        val bw = bmp.width
        val bh = bmp.height
        if (bw <= 0 || bh <= 0 || targetW <= 0 || targetH <= 0) return
        val srcRatio = bw.toFloat() / bh.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val (cropW, cropH) = if (srcRatio > dstRatio) {
            (bh * dstRatio).roundToInt().coerceIn(1, bw) to bh
        } else {
            bw to (bw / dstRatio).roundToInt().coerceIn(1, bh)
        }
        val left = (bw - cropW) / 2
        val top = (bh - cropH) / 2
        val srcRect = Rect(left, top, left + cropW, top + cropH)
        val dstRect = Rect(0, 0, targetW, targetH)
        val paint = Paint().apply {
            isFilterBitmap = !crispPixelated
            isAntiAlias = !crispPixelated
            isDither = !crispPixelated
        }
        canvas.drawBitmap(bmp, srcRect, dstRect, paint)
    }

    suspend fun saveToGalleryOrUri(
        context: Context,
        card: TextCardItem,
        importedFonts: List<ImportedFontItem>,
        targetUri: Uri? = null,
        successMessage: String = "PNG saved in Pictures/Wiggle."
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCardBitmap(context, card, importedFonts)
            try {
                if (targetUri != null) {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        writePng(bitmap, out)
                    } ?: error("PNG write failed")
                    successMessage
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val fileName = "wiggle_texto_${System.currentTimeMillis()}.png"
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
            error("Error al comprimir PNG.")
        }
    }
}
