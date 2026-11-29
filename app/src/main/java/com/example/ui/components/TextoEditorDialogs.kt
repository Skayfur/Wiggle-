package com.example.ui.components

import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.GoogleFontCatalogEntry
import com.example.data.GoogleFontsImporter
import com.example.data.LocalStudioStrings
import com.example.data.StudioStrings
import com.example.model.ImportedFontItem
import com.example.model.ShapeFillMode
import com.example.model.StudioFontOption
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextCardSwatches
import com.example.model.TextCardTextLayer
import com.example.model.TextPositionMode
import com.example.model.adjustPerCharStylesForTextEdit
import com.example.model.contrastingTextColor
import com.example.model.toComposeColorOrNull
import com.example.model.toHexRgb
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class EditorPanelTab {
    TEXT,
    STYLE,
    COLOR,
    SHAPE;

    fun label(s: StudioStrings): String = when (this) {
        TEXT -> s.editorTabText
        STYLE -> s.editorTabStyle
        COLOR -> s.editorTabColor
        SHAPE -> s.editorTabShape
    }
}

private enum class PixelPaletteTarget {
    TEXT,
    BG,
    SHAPE
}

private fun TextCardShapeType.localizedLabel(s: StudioStrings): String = when (this) {
    TextCardShapeType.NONE -> s.shapeNone
    TextCardShapeType.CIRCLE -> s.shapeCircle
    TextCardShapeType.ROUNDED_SQUARE -> s.shapeSquare
    TextCardShapeType.DIAMOND -> s.shapeDiamond
    TextCardShapeType.TRIANGLE -> s.shapeTriangle
    TextCardShapeType.PENTAGON -> s.shapePentagon
    TextCardShapeType.HEXAGON -> s.shapeHexagon
    TextCardShapeType.OCTAGON -> s.shapeOctagon
    TextCardShapeType.POLYGON -> s.shapePolygon
    TextCardShapeType.STAR -> s.shapeStar
    TextCardShapeType.PILL -> s.shapePill
    TextCardShapeType.CROSS -> s.shapeCross
    TextCardShapeType.BURST -> s.shapeBurst
    TextCardShapeType.ASTERISK -> s.shapeAsterisk
    TextCardShapeType.HEART -> s.shapeHeart
    TextCardShapeType.CLOUD -> s.shapeCloud
    TextCardShapeType.ARROW -> s.shapeArrow
    TextCardShapeType.SPEECH_BUBBLE -> s.shapeSpeechBubble
    TextCardShapeType.LIGHTNING -> s.shapeLightning
    TextCardShapeType.CRESCENT -> s.shapeCrescent
    TextCardShapeType.ARCH -> s.shapeArch
    TextCardShapeType.TAG -> s.shapeTag
    TextCardShapeType.SCALLOP -> s.shapeScallop
    TextCardShapeType.RIBBON -> s.shapeRibbon
    TextCardShapeType.RING -> s.shapeRing
}

private fun ShapeFillMode.localizedLabel(s: StudioStrings): String = when (this) {
    ShapeFillMode.FILL -> s.shapeFillSolid
    ShapeFillMode.STROKE -> s.shapeFillOutline
    ShapeFillMode.BOTH -> s.shapeFillBoth
}

private fun resolveCardFontFamilyUncached(
    fontKey: String,
    importedFonts: List<ImportedFontItem>
): FontFamily {
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        val item = importedFonts.firstOrNull { it.id == id }
        if (item != null) {
            val tf = runCatching { Typeface.createFromFile(File(item.filePath)) }.getOrNull()
            if (tf != null) return FontFamily(tf)
        }
    }
    return StudioFontOption.fromKey(fontKey).fontFamily
}

@Composable
fun resolveCardFontFamily(
    fontKey: String,
    importedFonts: List<ImportedFontItem>
): FontFamily {
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        val item = importedFonts.firstOrNull { it.id == id }
        if (item != null) {
            return remember(item.filePath) {
                resolveCardFontFamilyUncached(fontKey, importedFonts)
            }
        }
    }
    return StudioFontOption.fromKey(fontKey).fontFamily
}

fun resolveCardFontDisplayName(
    fontKey: String,
    importedFonts: List<ImportedFontItem>
): String {
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        val item = importedFonts.firstOrNull { it.id == id }
        if (item != null) return item.displayName
    }
    return StudioFontOption.fromKey(fontKey).displayName
}

@Composable
fun TransparencyCheckerboard(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 12.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val dark = Color(0xFF1A1A20)
        val light = Color(0xFF26262F)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) dark else light,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}

@Composable
fun StyledTextCardContent(
    card: TextCardItem,
    importedFonts: List<ImportedFontItem>,
    scaleFactor: Float = 1f,
    modifier: Modifier = Modifier,
    highlightedCharIndices: Set<Int> = emptySet(),
    onCardTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isTransparent = card.bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)
    val bgColor = card.bgColorHex.toComposeColorOrNull() ?: Color(0xFF1B1B20)
    val bgGrad = card.bgGradientHex?.toComposeColorOrNull()
    val baseFg = card.textColorHex.toComposeColorOrNull() ?: Color(0xFFF6F7FA)
    val gradFg = card.textGradientHex?.toComposeColorOrNull()
    val alphaClamped = card.textAlpha.coerceIn(0.15f, 1f)
    val fgColor = baseFg.copy(alpha = alphaClamped)
    val fontFamily = resolveCardFontFamily(card.fontKey, importedFonts)
    val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
    val renderedText = if (card.isUppercase) card.text.uppercase() else card.text

    val placementAlignment = when (card.textPositionEnum) {
        TextPositionMode.TOP_START -> Alignment.TopStart
        TextPositionMode.TOP_CENTER -> Alignment.TopCenter
        TextPositionMode.TOP_END -> Alignment.TopEnd
        TextPositionMode.CENTER_START -> Alignment.CenterStart
        TextPositionMode.CENTER -> Alignment.Center
        TextPositionMode.CENTER_END -> Alignment.CenterEnd
        TextPositionMode.BOTTOM_START -> Alignment.BottomStart
        TextPositionMode.BOTTOM_CENTER -> Alignment.BottomCenter
        TextPositionMode.BOTTOM_END -> Alignment.BottomEnd
    }

    val bgPath = card.bgImagePath
    val initialPixelBg = remember(bgPath, card.bgPixelDim) {
        if (!bgPath.isNullOrBlank() && card.bgPixelDim in 2..24) {
            PixelatedImageHelper.getCachedPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
        } else {
            null
        }
    }
    val pixelatedBgBitmap by produceState<ImageBitmap?>(
        initialValue = initialPixelBg,
        key1 = bgPath,
        key2 = card.bgPixelDim
    ) {
        value = if (!bgPath.isNullOrBlank() && card.bgPixelDim in 2..24) {
            PixelatedImageHelper.getCachedPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
                ?: PixelatedImageHelper.loadPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
        } else {
            null
        }
    }

    val initialBlurBg = remember(bgPath, card.bgPixelDim, card.bgBlurRadius) {
        if (!bgPath.isNullOrBlank() && card.bgPixelDim !in 2..24 && card.bgBlurRadius > 0.5f) {
            PixelatedImageHelper.getCachedBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
        } else {
            null
        }
    }
    val blurredBgBitmap by produceState<ImageBitmap?>(
        initialValue = initialBlurBg,
        key1 = bgPath,
        key2 = card.bgBlurRadius.roundToInt()
    ) {
        value = if (!bgPath.isNullOrBlank() && card.bgPixelDim !in 2..24 && card.bgBlurRadius > 0.5f) {
            PixelatedImageHelper.getCachedBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
                ?: PixelatedImageHelper.loadBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
        } else {
            null
        }
    }

    var textLayoutSize by remember { mutableStateOf(IntSize(100, 40)) }
    val textBrush = remember(baseFg, gradFg, alphaClamped, card.effectiveTextGradientAngleDeg, textLayoutSize) {
        gradFg?.let { g ->
            val w = textLayoutSize.width.toFloat().coerceAtLeast(1f)
            val h = textLayoutSize.height.toFloat().coerceAtLeast(1f)
            computeComposeLinearGradient(
                color1 = baseFg.copy(alpha = alphaClamped),
                color2 = g.copy(alpha = alphaClamped),
                angleDeg = card.effectiveTextGradientAngleDeg,
                cx = w / 2f,
                cy = h / 2f,
                halfW = w / 2f,
                halfH = h / 2f
            )
        }
    }

    val perCharFontMap = remember(card.perCharFontKeys, importedFonts) {
        val distinctKeys = card.perCharFontKeys.filter { it.isNotBlank() }.distinct()
        distinctKeys.associateWith { k -> resolveCardFontFamilyUncached(k, importedFonts) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (onCardTap != null) {
                    Modifier.pointerInput(onCardTap) {
                        detectTapGestures(onTap = { onCardTap() })
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // Canonical 340-unit reference matches TextCardPngExporter across all preview sizes and orientations
        val canonicalScale = (minOf(maxWidth.value, maxHeight.value) / 340f).coerceAtLeast(0.18f)
        val baseSp = (card.fontSizeSp * canonicalScale).coerceIn(6f, 160f)
        val annotated = remember(
            renderedText,
            card.perCharScales,
            card.perCharColors,
            card.perCharBold,
            card.perCharItalic,
            card.perCharUnderlined,
            card.perCharFontKeys,
            perCharFontMap,
            alphaClamped,
            baseSp,
            highlightedCharIndices,
            highlightBg
        ) {
            buildAnnotatedString {
                renderedText.forEachIndexed { idx, ch ->
                    val charScale = card.perCharScales.getOrNull(idx) ?: 1f
                    val charColor = card.perCharColors.getOrNull(idx)
                        ?.takeIf { it.isNotBlank() }
                        ?.toComposeColorOrNull()
                        ?.copy(alpha = alphaClamped)
                    val charBold = card.perCharBold.getOrNull(idx)
                    val charItalic = card.perCharItalic.getOrNull(idx)
                    val charUnderline = card.perCharUnderlined.getOrNull(idx)
                    val charFontKey = card.perCharFontKeys.getOrNull(idx).orEmpty()
                    val charFontFamily = if (charFontKey.isNotBlank()) perCharFontMap[charFontKey] else null
                    val isHighlighted = idx in highlightedCharIndices
                    if (charScale != 1f || charColor != null || charBold != null || charItalic != null || charUnderline != null || charFontFamily != null || isHighlighted) {
                        withStyle(
                            SpanStyle(
                                fontSize = if (charScale != 1f) (baseSp * charScale).coerceIn(5f, 220f).sp else baseSp.sp,
                                color = charColor ?: Color.Unspecified,
                                fontFamily = charFontFamily,
                                fontWeight = when (charBold) {
                                    true -> FontWeight.Bold
                                    false -> FontWeight.Normal
                                    null -> null
                                },
                                fontStyle = when (charItalic) {
                                    true -> FontStyle.Italic
                                    false -> FontStyle.Normal
                                    null -> null
                                },
                                textDecoration = when (charUnderline) {
                                    true -> TextDecoration.Underline
                                    false -> TextDecoration.None
                                    null -> null
                                },
                                background = if (isHighlighted) highlightBg else Color.Unspecified
                            )
                        ) {
                            append(ch)
                        }
                    } else {
                        append(ch)
                    }
                }
            }
        }

        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = placementAlignment
        ) {
            // 1. Background solid color or linear gradient
            if (isTransparent) {
                TransparencyCheckerboard(modifier = Modifier.fillMaxSize())
            } else if (bgGrad != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = computeComposeLinearGradient(
                                    color1 = bgColor,
                                    color2 = bgGrad,
                                    angleDeg = card.gradientAngleDeg,
                                    cx = size.width / 2f,
                                    cy = size.height / 2f,
                                    halfW = size.width / 2f,
                                    halfH = size.height / 2f
                                )
                            )
                        }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                )
            }

            // 2. Background image (crisp pixelated mosaic, soft blur, or normal crop without raw flash)
            if (!bgPath.isNullOrBlank() && File(bgPath).exists()) {
                when {
                    card.bgPixelDim in 2..24 -> {
                        val crispBmp = pixelatedBgBitmap
                        if (crispBmp != null) {
                            Image(
                                bitmap = crispBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(bgColor))
                        }
                    }
                    card.bgBlurRadius > 0.5f -> {
                        val blurBmp = blurredBgBitmap
                        if (blurBmp != null) {
                            Image(
                                bitmap = blurBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.Low,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(bgColor))
                        }
                    }
                    else -> {
                        AsyncImage(
                            model = File(bgPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 3. Geometric shape layers behind text
            if (card.resolvedShapeLayers().isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawTextCardShapeLayer(
                        context = context,
                        card = card,
                        scaleFactor = canonicalScale
                    )
                }
            }

            // 4. Main Text layer (solid or gradient + optional drop shadow + per-char formatting)
            val textShadow = if (card.hasShadow) {
                Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = Offset(0f, 4f * canonicalScale),
                    blurRadius = (10f * canonicalScale).coerceAtLeast(2f)
                )
            } else {
                null
            }
            val textPad = (card.textPaddingDp.coerceIn(0f, 64f) * canonicalScale).coerceAtLeast(0f).dp
            Text(
                text = annotated,
                color = if (textBrush != null) Color.Unspecified else fgColor,
                fontFamily = fontFamily,
                fontSize = baseSp.sp,
                lineHeight = (baseSp * card.lineHeightMultiplier).sp,
                fontWeight = if (card.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                letterSpacing = (card.letterSpacingSp * canonicalScale).sp,
                textAlign = when (card.textAlign) {
                    "START" -> TextAlign.Start
                    "END" -> TextAlign.End
                    else -> TextAlign.Center
                },
                style = if (textBrush != null) {
                    TextStyle(brush = textBrush, shadow = textShadow)
                } else if (textShadow != null) {
                    TextStyle(shadow = textShadow)
                } else {
                    TextStyle.Default
                },
                modifier = Modifier
                    .padding(textPad)
                    .onSizeChanged { textLayoutSize = it }
                    .graphicsLayer {
                        rotationZ = card.rotationDeg
                    }
            )

            // 5. Extra Text Layers positioned freely in normalized card coordinates
            card.extraTextLayers.forEach { layer ->
                if (layer.text.isNotBlank()) {
                    val layerAlpha = layer.alpha.coerceIn(0.15f, 1f)
                    val layerFg = (layer.colorHex.toComposeColorOrNull() ?: Color.White).copy(alpha = layerAlpha)
                    val layerGrad = layer.gradientHex?.toComposeColorOrNull()?.copy(alpha = layerAlpha)
                    val layerSp = (layer.fontSizeSp * canonicalScale).coerceIn(6f, 160f)
                    val layerFamily = resolveCardFontFamilyUncached(layer.fontKey, importedFonts)
                    val layerShadow = if (layer.hasShadow) {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 4f * canonicalScale),
                            blurRadius = (8f * canonicalScale).coerceAtLeast(2f)
                        )
                    } else {
                        null
                    }
                    var layerSize by remember(layer.id) { mutableStateOf(IntSize(80, 30)) }
                    val layerBrush = remember(layerFg, layerGrad, layer.gradientAngleDeg, layerSize) {
                        layerGrad?.let { g ->
                            val lw = layerSize.width.toFloat().coerceAtLeast(1f)
                            val lh = layerSize.height.toFloat().coerceAtLeast(1f)
                            computeComposeLinearGradient(
                                color1 = layerFg,
                                color2 = g,
                                angleDeg = layer.gradientAngleDeg,
                                cx = lw / 2f,
                                cy = lh / 2f,
                                halfW = lw / 2f,
                                halfH = lh / 2f
                            )
                        }
                    }
                    Text(
                        text = if (layer.isUppercase) layer.text.uppercase() else layer.text,
                        color = if (layerBrush != null) Color.Unspecified else layerFg,
                        fontFamily = layerFamily,
                        fontSize = layerSp.sp,
                        lineHeight = (layerSp * layer.lineHeightMultiplier).sp,
                        fontWeight = if (layer.isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (layer.isItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (layer.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                        letterSpacing = (layer.letterSpacingSp * canonicalScale).sp,
                        textAlign = when (layer.textAlign) {
                            "START" -> TextAlign.Start
                            "END" -> TextAlign.End
                            else -> TextAlign.Center
                        },
                        style = when {
                            layerBrush != null -> TextStyle(brush = layerBrush, shadow = layerShadow)
                            layerShadow != null -> TextStyle(shadow = layerShadow)
                            else -> TextStyle.Default
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .onSizeChanged { layerSize = it }
                            .graphicsLayer {
                                translationX = layer.offsetX.coerceIn(-0.48f, 0.48f) * boxW
                                translationY = layer.offsetY.coerceIn(-0.48f, 0.48f) * boxH
                                rotationZ = layer.rotationDeg
                            }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextCardEditorSheet(
    initialCard: TextCardItem?,
    importedFonts: List<ImportedFontItem>,
    cardAspectRatio: Float = initialCard?.aspectRatio ?: 1f,
    onImportFontClick: () -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit,
    onImportBackgroundImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onExportPng: (TextCardItem) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TextCardItem) -> Unit
) {
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()

    var textFieldValue by remember(initialCard) {
        val init = initialCard?.text ?: "Wiggle"
        mutableStateOf(TextFieldValue(text = init, selection = TextRange(init.length)))
    }
    var fontKey by remember(initialCard) {
        mutableStateOf(initialCard?.fontKey ?: StudioFontOption.GABARITO.name)
    }
    var fontSizeSp by remember(initialCard) { mutableFloatStateOf(initialCard?.fontSizeSp ?: 30f) }
    var perCharScales by remember(initialCard) {
        mutableStateOf(initialCard?.perCharScales ?: emptyList())
    }
    var perCharColors by remember(initialCard) {
        mutableStateOf(initialCard?.perCharColors ?: emptyList())
    }
    var perCharBold by remember(initialCard) {
        mutableStateOf(initialCard?.perCharBold ?: emptyList())
    }
    var perCharItalic by remember(initialCard) {
        mutableStateOf(initialCard?.perCharItalic ?: emptyList())
    }
    var perCharUnderlined by remember(initialCard) {
        mutableStateOf(initialCard?.perCharUnderlined ?: emptyList())
    }
    var perCharFontKeys by remember(initialCard) {
        mutableStateOf(initialCard?.perCharFontKeys ?: emptyList())
    }
    var spanSelStart by remember(initialCard) { mutableStateOf<Int?>(null) }
    var spanSelEnd by remember(initialCard) { mutableStateOf<Int?>(null) }

    var rotationDeg by remember(initialCard) { mutableFloatStateOf(initialCard?.rotationDeg ?: 0f) }
    var letterSpacingSp by remember(initialCard) { mutableFloatStateOf(initialCard?.letterSpacingSp ?: 0f) }
    var lineHeightMultiplier by remember(initialCard) {
        mutableFloatStateOf(initialCard?.lineHeightMultiplier ?: 1.18f)
    }
    var textPaddingDp by remember(initialCard) {
        mutableFloatStateOf(initialCard?.textPaddingDp ?: 14f)
    }
    var textAlpha by remember(initialCard) { mutableFloatStateOf(initialCard?.textAlpha ?: 1f) }
    var isBold by remember(initialCard) { mutableStateOf(initialCard?.isBold ?: false) }
    var isItalic by remember(initialCard) { mutableStateOf(initialCard?.isItalic ?: false) }
    var isUnderlined by remember(initialCard) { mutableStateOf(initialCard?.isUnderlined ?: false) }
    var isUppercase by remember(initialCard) { mutableStateOf(initialCard?.isUppercase ?: false) }
    var hasShadow by remember(initialCard) { mutableStateOf(initialCard?.hasShadow ?: false) }
    var textAlign by remember(initialCard) { mutableStateOf(initialCard?.textAlign ?: "CENTER") }
    var textPosition by remember(initialCard) {
        mutableStateOf(initialCard?.textPosition ?: TextPositionMode.CENTER.name)
    }
    var textColorHex by remember(initialCard) {
        mutableStateOf(initialCard?.textColorHex ?: TextCardSwatches.textColors.first())
    }
    var textGradientHex by remember(initialCard) {
        mutableStateOf(initialCard?.textGradientHex)
    }
    var textGradientAngleDeg by remember(initialCard) {
        mutableFloatStateOf(initialCard?.effectiveTextGradientAngleDeg ?: 45f)
    }
    var bgColorHex by remember(initialCard) {
        mutableStateOf(initialCard?.bgColorHex ?: "#181920")
    }
    var bgGradientHex by remember(initialCard) {
        mutableStateOf(initialCard?.bgGradientHex)
    }
    var gradientAngleDeg by remember(initialCard) {
        mutableFloatStateOf(initialCard?.gradientAngleDeg ?: 45f)
    }
    var bgImagePath by remember(initialCard) {
        mutableStateOf(initialCard?.bgImagePath)
    }
    var bgPixelDim by remember(initialCard) {
        mutableIntStateOf(initialCard?.bgPixelDim ?: 0)
    }
    var bgBlurRadius by remember(initialCard) {
        mutableFloatStateOf(initialCard?.bgBlurRadius ?: 0f)
    }
    var cachedPixelPalette by remember(initialCard) { mutableStateOf<List<String>>(emptyList()) }

    var shapeLayers by remember(initialCard) {
        val resolved = initialCard?.resolvedShapeLayers().orEmpty()
        mutableStateOf(
            if (resolved.isNotEmpty()) {
                resolved
            } else {
                listOf(TextCardShapeLayer(id = "shape_0", cornerPct = 0f))
            }
        )
    }
    var selectedShapeLayerIdx by remember(initialCard) { mutableIntStateOf(0) }

    var extraTextLayers by remember(initialCard) {
        mutableStateOf(initialCard?.extraTextLayers ?: emptyList())
    }
    // -1 = primary text layer; 0..lastIndex = extra text layer
    var activeTextLayerIdx by remember(initialCard) { mutableIntStateOf(-1) }

    var activeTab by remember { mutableStateOf(EditorPanelTab.TEXT) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showSpanFontPicker by remember { mutableStateOf(false) }
    var showExtraLayerFontPicker by remember { mutableStateOf(false) }
    var customColorMode by remember { mutableStateOf<String?>(null) }
    var showInlineQuickEdit by remember { mutableStateOf(false) }
    var paletteTarget by remember { mutableStateOf(PixelPaletteTarget.TEXT) }

    val safeShapeLayerIdx = selectedShapeLayerIdx.coerceIn(0, (shapeLayers.size - 1).coerceAtLeast(0))
    val activeShape = shapeLayers.getOrElse(safeShapeLayerIdx) { TextCardShapeLayer(cornerPct = 0f) }

    fun updateActiveShape(transform: (TextCardShapeLayer) -> TextCardShapeLayer) {
        shapeLayers = shapeLayers.mapIndexed { idx, layer ->
            if (idx == safeShapeLayerIdx) transform(layer) else layer
        }
    }

    val safeExtraLayerIdx = if (activeTextLayerIdx in extraTextLayers.indices) activeTextLayerIdx else -1
    val activeExtraLayer = if (safeExtraLayerIdx >= 0) extraTextLayers[safeExtraLayerIdx] else null

    fun updateActiveExtraLayer(transform: (TextCardTextLayer) -> TextCardTextLayer) {
        if (safeExtraLayerIdx < 0) return
        extraTextLayers = extraTextLayers.mapIndexed { idx, layer ->
            if (idx == safeExtraLayerIdx) transform(layer) else layer
        }
    }

    val bgImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    onImportBackgroundImage(uri).onSuccess { savedPath ->
                        bgImagePath = savedPath
                    }
                }
            }
        }
    )

    val extractedPixelPalette by produceState<List<String>>(
        initialValue = emptyList(),
        key1 = bgImagePath,
        key2 = bgPixelDim
    ) {
        val p = bgImagePath
        value = if (!p.isNullOrBlank()) {
            val dim = if (bgPixelDim in 2..24) bgPixelDim else 4
            PixelatedImageHelper.loadPixelatedFromFile(p, dim)?.paletteHex?.distinct()?.take(24) ?: emptyList()
        } else {
            emptyList()
        }
    }

    LaunchedEffect(extractedPixelPalette) {
        if (extractedPixelPalette.isNotEmpty()) {
            cachedPixelPalette = extractedPixelPalette
        }
    }

    val text = textFieldValue.text
    val safeStart = spanSelStart?.coerceIn(0, (text.length - 1).coerceAtLeast(0))
    val safeEnd = spanSelEnd?.coerceIn(0, (text.length - 1).coerceAtLeast(0))
    val hasRangeSelection = text.isNotEmpty() && safeStart != null && safeEnd != null && safeStart <= safeEnd
    val selectedIndices = remember(safeStart, safeEnd, hasRangeSelection) {
        if (hasRangeSelection) (safeStart!!..safeEnd!!).toSet() else emptySet()
    }

    fun handleTextFieldChange(next: TextFieldValue) {
        if (next.text.length <= 280) {
            val oldText = text
            textFieldValue = next
            if (next.text != oldText) {
                val adjusted = adjustPerCharStylesForTextEdit(
                    oldText = oldText,
                    newText = next.text,
                    scales = perCharScales,
                    colors = perCharColors,
                    bold = perCharBold,
                    italic = perCharItalic,
                    underlined = perCharUnderlined,
                    fontKeys = perCharFontKeys
                )
                perCharScales = adjusted.scales
                perCharColors = adjusted.colors
                perCharBold = adjusted.bold
                perCharItalic = adjusted.italic
                perCharUnderlined = adjusted.underlined
                perCharFontKeys = adjusted.fontKeys

                val newLen = next.text.length
                if (newLen == 0) {
                    spanSelStart = null
                    spanSelEnd = null
                } else {
                    spanSelStart = spanSelStart?.coerceAtMost(newLen - 1)
                    spanSelEnd = spanSelEnd?.coerceAtMost(newLen - 1)
                }
            }
        }
    }

    fun applyRandomStyle() {
        val palette = StudioUnifiedPalette.colors30
        val bgChoice = palette[Random.nextInt(palette.size)]
        val bgGradChoice = if (Random.nextBoolean()) palette[Random.nextInt(palette.size)] else null
        val fgChoice = bgChoice.toComposeColorOrNull()?.contrastingTextColor()?.toHexRgb()
            ?: palette[Random.nextInt(palette.size)]
        val textGradChoice = if (Random.nextFloat() < 0.35f) palette[Random.nextInt(palette.size)] else null
        val shapeChoice = palette[Random.nextInt(palette.size)]
        val fonts = StudioFontOption.entries
        fontKey = fonts[Random.nextInt(fonts.size)].name
        bgColorHex = bgChoice
        bgGradientHex = bgGradChoice
        bgImagePath = null
        bgPixelDim = 0
        bgBlurRadius = 0f
        textColorHex = fgChoice
        textGradientHex = textGradChoice
        textGradientAngleDeg = listOf(0f, 45f, 90f, 135f, 180f).random()
        gradientAngleDeg = listOf(0f, 45f, 90f, 135f, 225f).random()
        hasShadow = Random.nextBoolean()
        isBold = Random.nextBoolean()
        val randomShapes = TextCardShapeType.entries.filter { it != TextCardShapeType.NONE }
        val pickedShape = randomShapes[Random.nextInt(randomShapes.size)]
        updateActiveShape {
            it.copy(
                shapeType = pickedShape.name,
                colorHex = shapeChoice,
                gradientHex = if (Random.nextFloat() < 0.4f) palette[Random.nextInt(palette.size)] else null,
                cornerPct = 0f,
                alpha = 0.55f + Random.nextFloat() * 0.35f,
                scale = 0.58f + Random.nextFloat() * 0.35f
            )
        }
    }

    val activeStoredShapeLayers = shapeLayers.filter { it.shapeTypeEnum != TextCardShapeType.NONE }
    val primaryMirrorShape = activeStoredShapeLayers.firstOrNull() ?: shapeLayers.first()

    val draft = TextCardItem(
        id = initialCard?.id ?: "",
        text = text.ifBlank { "Wiggle" },
        fontKey = fontKey,
        fontSizeSp = fontSizeSp,
        perCharScales = perCharScales,
        perCharColors = perCharColors,
        perCharBold = perCharBold,
        perCharItalic = perCharItalic,
        perCharUnderlined = perCharUnderlined,
        perCharFontKeys = perCharFontKeys,
        rotationDeg = rotationDeg,
        isBold = isBold,
        isItalic = isItalic,
        isUnderlined = isUnderlined,
        isUppercase = isUppercase,
        hasShadow = hasShadow,
        letterSpacingSp = letterSpacingSp,
        lineHeightMultiplier = lineHeightMultiplier,
        textAlpha = textAlpha,
        textAlign = textAlign,
        textPosition = textPosition,
        textPaddingDp = textPaddingDp,
        textColorHex = textColorHex,
        textGradientHex = textGradientHex,
        textGradientAngleDeg = textGradientAngleDeg,
        bgColorHex = bgColorHex,
        bgGradientHex = bgGradientHex,
        bgImagePath = bgImagePath,
        bgPixelDim = bgPixelDim,
        bgBlurRadius = bgBlurRadius,
        shapeType = primaryMirrorShape.shapeType,
        shapeFillMode = primaryMirrorShape.fillMode,
        shapeColorHex = primaryMirrorShape.colorHex,
        shapeGradientHex = primaryMirrorShape.gradientHex,
        shapeGradientAngleDeg = primaryMirrorShape.gradientAngleDeg,
        gradientAngleDeg = gradientAngleDeg,
        shapeAlpha = primaryMirrorShape.alpha,
        shapeScale = primaryMirrorShape.scale,
        shapeScaleX = primaryMirrorShape.scaleX,
        shapeScaleY = primaryMirrorShape.scaleY,
        shapeRotationDeg = primaryMirrorShape.rotationDeg,
        shapeStrokeDp = primaryMirrorShape.strokeDp,
        shapeCornerPct = primaryMirrorShape.cornerPct,
        shapeSides = primaryMirrorShape.sides,
        shapeOffsetX = primaryMirrorShape.offsetX,
        shapeOffsetY = primaryMirrorShape.offsetY,
        shapeLayers = activeStoredShapeLayers,
        extraTextLayers = extraTextLayers,
        aspectRatio = cardAspectRatio,
        updatedAtMillis = System.currentTimeMillis()
    )

    val handleTopCloseClick: () -> Unit = {
        if (initialCard == null && text.isNotBlank()) {
            onSave(draft)
        } else {
            onDismiss()
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selectedFontKey = fontKey,
            previewText = text.ifBlank { "Wiggle" },
            importedFonts = importedFonts,
            onSelectFont = {
                fontKey = it
                showFontPicker = false
            },
            onImportFontClick = onImportFontClick,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onDismiss = { showFontPicker = false }
        )
    }

    if (showSpanFontPicker && hasRangeSelection) {
        val currentSpanFont = perCharFontKeys.getOrNull(safeStart!!)?.takeIf { it.isNotBlank() } ?: fontKey
        FontPickerDialog(
            selectedFontKey = currentSpanFont,
            previewText = text.substring(safeStart, safeEnd!! + 1).ifBlank { "Wiggle" },
            importedFonts = importedFonts,
            onSelectFont = { chosenKey ->
                val list = MutableList(text.length) { idx -> perCharFontKeys.getOrNull(idx) ?: "" }
                for (idx in safeStart..safeEnd) {
                    if (idx in list.indices) list[idx] = chosenKey
                }
                perCharFontKeys = list
                showSpanFontPicker = false
            },
            onImportFontClick = onImportFontClick,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onDismiss = { showSpanFontPicker = false }
        )
    }

    if (showExtraLayerFontPicker && activeExtraLayer != null) {
        FontPickerDialog(
            selectedFontKey = activeExtraLayer.fontKey,
            previewText = activeExtraLayer.text.ifBlank { "Wiggle" },
            importedFonts = importedFonts,
            onSelectFont = { chosenKey ->
                updateActiveExtraLayer { it.copy(fontKey = chosenKey) }
                showExtraLayerFontPicker = false
            },
            onImportFontClick = onImportFontClick,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onDismiss = { showExtraLayerFontPicker = false }
        )
    }

    if (customColorMode != null) {
        val target = customColorMode!!
        val initialHex = when (target) {
            "TEXT" -> textColorHex
            "TEXT_GRAD" -> textGradientHex ?: textColorHex
            "EXTRA_TEXT" -> activeExtraLayer?.colorHex ?: "#F6F7FA"
            "EXTRA_TEXT_GRAD" -> activeExtraLayer?.gradientHex ?: (activeExtraLayer?.colorHex ?: "#F6F7FA")
            "SPAN_TEXT" -> {
                val firstIdx = selectedIndices.minOrNull() ?: 0
                perCharColors.getOrNull(firstIdx)?.takeIf { it.isNotBlank() } ?: textColorHex
            }
            "SHAPE" -> activeShape.colorHex
            "SHAPE_GRAD" -> activeShape.gradientHex ?: activeShape.colorHex
            "BG_GRAD" -> bgGradientHex ?: (if (bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)) "#1B1B20" else bgColorHex)
            else -> if (bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)) "#1B1B20" else bgColorHex
        }
        val title = when (target) {
            "TEXT", "SPAN_TEXT", "EXTRA_TEXT" -> strings.textColorLabel
            "TEXT_GRAD", "EXTRA_TEXT_GRAD" -> "${strings.textColorLabel} · ${strings.secondColorLabel}"
            "SHAPE" -> strings.shapeColorLabel
            "SHAPE_GRAD" -> "${strings.shapeColorLabel} · ${strings.secondColorLabel}"
            "BG_GRAD" -> "${strings.bgColorLabel} · ${strings.secondColorLabel}"
            else -> strings.bgColorLabel
        }
        CustomHexColorPickerDialog(
            title = title,
            initialHex = initialHex,
            onDismiss = { customColorMode = null },
            onSelectHex = { chosen ->
                when (target) {
                    "TEXT" -> textColorHex = chosen
                    "TEXT_GRAD" -> textGradientHex = chosen
                    "EXTRA_TEXT" -> updateActiveExtraLayer { it.copy(colorHex = chosen) }
                    "EXTRA_TEXT_GRAD" -> updateActiveExtraLayer { it.copy(gradientHex = chosen) }
                    "SPAN_TEXT" -> if (hasRangeSelection) {
                        val list = MutableList(text.length) { idx -> perCharColors.getOrNull(idx) ?: "" }
                        for (idx in safeStart!!..safeEnd!!) {
                            if (idx in list.indices) list[idx] = chosen
                        }
                        perCharColors = list
                    }
                    "SHAPE" -> updateActiveShape { it.copy(colorHex = chosen) }
                    "SHAPE_GRAD" -> updateActiveShape { it.copy(gradientHex = chosen) }
                    "BG_GRAD" -> {
                        bgGradientHex = chosen
                        bgImagePath = null
                        bgPixelDim = 0
                        bgBlurRadius = 0f
                    }
                    else -> {
                        bgColorHex = chosen
                        bgImagePath = null
                        bgPixelDim = 0
                        bgBlurRadius = 0f
                    }
                }
                customColorMode = null
            }
        )
    }

    @Composable
    fun PreviewSurface(previewModifier: Modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = previewModifier
                .aspectRatio(cardAspectRatio)
                .testTag("editor_pinned_preview")
        ) {
            StyledTextCardContent(
                card = draft,
                importedFonts = importedFonts,
                highlightedCharIndices = if (safeExtraLayerIdx < 0) selectedIndices else emptySet(),
                onCardTap = { showInlineQuickEdit = !showInlineQuickEdit }
            )
        }
    }

    @Composable
    fun TabSelectorRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorPanelTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Surface(
                    onClick = { activeTab = tab },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.label(strings),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun PerCharSpanFormatterCard() {
        if (text.isEmpty()) return
        val firstSel = safeStart
        val currentScale = if (hasRangeSelection && firstSel != null) {
            perCharScales.getOrNull(firstSel) ?: 1f
        } else {
            1f
        }
        val spanBold = if (hasRangeSelection && firstSel != null) {
            perCharBold.getOrNull(firstSel) ?: isBold
        } else {
            false
        }
        val spanItalic = if (hasRangeSelection && firstSel != null) {
            perCharItalic.getOrNull(firstSel) ?: isItalic
        } else {
            false
        }
        val spanUnderlined = if (hasRangeSelection && firstSel != null) {
            perCharUnderlined.getOrNull(firstSel) ?: isUnderlined
        } else {
            false
        }
        val spanColorHex = if (hasRangeSelection && firstSel != null) {
            perCharColors.getOrNull(firstSel)?.takeIf { it.isNotBlank() } ?: textColorHex
        } else {
            textColorHex
        }
        val spanFontKey = if (hasRangeSelection && firstSel != null) {
            perCharFontKeys.getOrNull(firstSel)?.takeIf { it.isNotBlank() } ?: fontKey
        } else {
            fontKey
        }
        val hasAnySpanOverride = perCharScales.any { it != 1f } ||
            perCharColors.any { it.isNotBlank() } ||
            perCharBold.isNotEmpty() ||
            perCharItalic.isNotEmpty() ||
            perCharUnderlined.isNotEmpty() ||
            perCharFontKeys.any { it.isNotBlank() }

        val selectionTextRange = remember(safeStart, safeEnd, hasRangeSelection) {
            if (hasRangeSelection) TextRange(safeStart!!, (safeEnd!! + 1).coerceAtMost(text.length))
            else TextRange(0)
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasRangeSelection) {
                            val sub = text.substring(safeStart!!, safeEnd!! + 1).replace('\n', ' ')
                            "\"${sub.take(14)}\" (${safeEnd - safeStart + 1})"
                        } else {
                            strings.noSelectionHint
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasRangeSelection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (text.isNotEmpty()) {
                                    spanSelStart = 0
                                    spanSelEnd = text.lastIndex
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = strings.allLettersBtn, modifier = Modifier.size(17.dp))
                        }
                        if (hasRangeSelection) {
                            IconButton(
                                onClick = {
                                    spanSelStart = null
                                    spanSelEnd = null
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.clearSelectionBtn, modifier = Modifier.size(17.dp))
                            }
                        }
                        if (hasAnySpanOverride) {
                            TextButton(
                                onClick = {
                                    perCharScales = emptyList()
                                    perCharColors = emptyList()
                                    perCharBold = emptyList()
                                    perCharItalic = emptyList()
                                    perCharUnderlined = emptyList()
                                    perCharFontKeys = emptyList()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(strings.resetSizesBtn, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Native keyboard-free Android text selection bar
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasRangeSelection) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_letter_selector_grid")
                ) {
                    BasicTextField(
                        value = TextFieldValue(text = text, selection = selectionTextRange),
                        onValueChange = { next ->
                            val sel = next.selection
                            if (!sel.collapsed && text.isNotEmpty()) {
                                spanSelStart = sel.min.coerceIn(0, text.lastIndex)
                                spanSelEnd = (sel.max - 1).coerceIn(spanSelStart!!, text.lastIndex)
                            } else if (sel.collapsed && text.isNotEmpty() && sel.start in text.indices) {
                                spanSelStart = sel.start
                                spanSelEnd = sel.start
                            }
                        },
                        readOnly = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                if (hasRangeSelection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FormatToggleBtn(
                            selected = spanBold,
                            onClick = {
                                val list = MutableList(text.length) { i -> perCharBold.getOrNull(i) ?: isBold }
                                val targetVal = !spanBold
                                for (i in safeStart!!..safeEnd!!) {
                                    if (i in list.indices) list[i] = targetVal
                                }
                                perCharBold = list
                            },
                            icon = Icons.Rounded.FormatBold,
                            description = strings.boldLabel
                        )
                        FormatToggleBtn(
                            selected = spanItalic,
                            onClick = {
                                val list = MutableList(text.length) { i -> perCharItalic.getOrNull(i) ?: isItalic }
                                val targetVal = !spanItalic
                                for (i in safeStart!!..safeEnd!!) {
                                    if (i in list.indices) list[i] = targetVal
                                }
                                perCharItalic = list
                            },
                            icon = Icons.Rounded.FormatItalic,
                            description = strings.italicLabel
                        )
                        FormatToggleBtn(
                            selected = spanUnderlined,
                            onClick = {
                                val list = MutableList(text.length) { i -> perCharUnderlined.getOrNull(i) ?: isUnderlined }
                                val targetVal = !spanUnderlined
                                for (i in safeStart!!..safeEnd!!) {
                                    if (i in list.indices) list[i] = targetVal
                                }
                                perCharUnderlined = list
                            },
                            icon = Icons.Rounded.FormatUnderlined,
                            description = strings.underlineLabel
                        )
                        OutlinedButton(
                            onClick = { showSpanFontPicker = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = resolveCardFontDisplayName(spanFontKey, importedFonts),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    CompactSliderRow(strings.perLetterSizeLabel, "${String.format(Locale.US, "%.2f", currentScale)}×") {
                        Slider(
                            value = currentScale.coerceIn(0.25f, 4.0f),
                            onValueChange = { nextScale ->
                                val list = MutableList(text.length) { idx -> perCharScales.getOrNull(idx) ?: 1f }
                                val quantized = (nextScale * 20f).roundToInt() / 20f
                                for (idx in safeStart!!..safeEnd!!) {
                                    if (idx in list.indices) list[idx] = quantized
                                }
                                perCharScales = list
                            },
                            valueRange = 0.25f..4.0f
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        TextCardSwatches.textColors.forEach { hex ->
                            ColorSwatchCircle(
                                hex = hex,
                                selected = hex.equals(spanColorHex, ignoreCase = true) && perCharColors.getOrNull(firstSel ?: -1)?.isNotBlank() == true,
                                onClick = {
                                    val list = MutableList(text.length) { idx -> perCharColors.getOrNull(idx) ?: "" }
                                    for (idx in safeStart!!..safeEnd!!) {
                                        if (idx in list.indices) list[idx] = hex
                                    }
                                    perCharColors = list
                                }
                            )
                        }
                        CustomColorTriggerCircle(
                            currentHex = spanColorHex,
                            selected = TextCardSwatches.textColors.none { it.equals(spanColorHex, ignoreCase = true) },
                            onClick = { customColorMode = "SPAN_TEXT" }
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun EditorTabControlsContent(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                EditorPanelTab.TEXT -> {
                    // Text Layers Bar (Primary + Extra free-positioned text layers)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = safeExtraLayerIdx < 0,
                            onClick = { activeTextLayerIdx = -1 },
                            leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.primaryTextLayerLabel, maxLines = 1, softWrap = false) }
                        )
                        extraTextLayers.forEachIndexed { idx, _ ->
                            FilterChip(
                                selected = safeExtraLayerIdx == idx,
                                onClick = { activeTextLayerIdx = idx },
                                label = { Text("${strings.extraTextLayerPrefix} ${idx + 1}", maxLines = 1, softWrap = false) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            extraTextLayers = extraTextLayers.filterIndexed { i, _ -> i != idx }
                                            if (activeTextLayerIdx >= extraTextLayers.size) {
                                                activeTextLayerIdx = extraTextLayers.size - 1
                                            }
                                        },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.removeLayerBtn, modifier = Modifier.size(13.dp))
                                    }
                                }
                            )
                        }
                        if (extraTextLayers.size < 4) {
                            OutlinedButton(
                                onClick = {
                                    val next = TextCardTextLayer(
                                        id = "txt_${System.currentTimeMillis()}_${extraTextLayers.size}",
                                        text = "Wiggle",
                                        fontKey = fontKey,
                                        colorHex = textColorHex,
                                        offsetY = if (extraTextLayers.isEmpty()) 0.28f else -0.28f
                                    )
                                    extraTextLayers = extraTextLayers + next
                                    activeTextLayerIdx = extraTextLayers.lastIndex
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.addTextLayerBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (activeExtraLayer != null) {
                        OutlinedTextField(
                            value = activeExtraLayer.text,
                            onValueChange = { nextStr ->
                                if (nextStr.length <= 160) {
                                    updateActiveExtraLayer { it.copy(text = nextStr) }
                                }
                            },
                            label = { Text("${strings.extraTextLayerPrefix} ${safeExtraLayerIdx + 1}") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        val extraFontName = resolveCardFontDisplayName(activeExtraLayer.fontKey, importedFonts)
                        val extraFontFamily = resolveCardFontFamily(activeExtraLayer.fontKey, importedFonts)
                        Surface(
                            onClick = { showExtraLayerFontPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.typographyLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(extraFontName, fontFamily = extraFontFamily, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(strings.chooseBtn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = textFieldValue,
                            onValueChange = ::handleTextFieldChange,
                            label = { Text(strings.textFieldLabel) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_main_text_field")
                        )

                        val currentFontName = resolveCardFontDisplayName(fontKey, importedFonts)
                        val currentFontFamily = resolveCardFontFamily(fontKey, importedFonts)

                        Surface(
                            onClick = { showFontPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_font_picker_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FontDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.typographyLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = currentFontName,
                                        fontFamily = currentFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = strings.chooseBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        PerCharSpanFormatterCard()
                    }
                }

                EditorPanelTab.STYLE -> {
                    if (activeExtraLayer != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FormatToggleBtn(activeExtraLayer.isBold, { updateActiveExtraLayer { l -> l.copy(isBold = !l.isBold) } }, Icons.Rounded.FormatBold, strings.boldLabel)
                            FormatToggleBtn(activeExtraLayer.isItalic, { updateActiveExtraLayer { l -> l.copy(isItalic = !l.isItalic) } }, Icons.Rounded.FormatItalic, strings.italicLabel)
                            FormatToggleBtn(activeExtraLayer.isUnderlined, { updateActiveExtraLayer { l -> l.copy(isUnderlined = !l.isUnderlined) } }, Icons.Rounded.FormatUnderlined, strings.underlineLabel)
                            FilterChip(
                                selected = activeExtraLayer.isUppercase,
                                onClick = { updateActiveExtraLayer { l -> l.copy(isUppercase = !l.isUppercase) } },
                                label = { Text(strings.uppercaseChip, maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = activeExtraLayer.hasShadow,
                                onClick = { updateActiveExtraLayer { l -> l.copy(hasShadow = !l.hasShadow) } },
                                label = { Text(strings.shadowChip, maxLines = 1, softWrap = false) }
                            )
                            FormatToggleBtn(activeExtraLayer.textAlign == "START", { updateActiveExtraLayer { l -> l.copy(textAlign = "START") } }, Icons.AutoMirrored.Rounded.FormatAlignLeft, "START")
                            FormatToggleBtn(activeExtraLayer.textAlign == "CENTER", { updateActiveExtraLayer { l -> l.copy(textAlign = "CENTER") } }, Icons.Rounded.FormatAlignCenter, "CENTER")
                            FormatToggleBtn(activeExtraLayer.textAlign == "END", { updateActiveExtraLayer { l -> l.copy(textAlign = "END") } }, Icons.AutoMirrored.Rounded.FormatAlignRight, "END")
                        }

                        CompactSliderRow(strings.baseSizeLabel, "${activeExtraLayer.fontSizeSp.roundToInt()} sp") {
                            Slider(
                                value = activeExtraLayer.fontSizeSp.coerceIn(8f, 120f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(fontSizeSp = v) } },
                                valueRange = 8f..120f
                            )
                        }
                        CompactSliderRow(strings.rotateLabel, "${activeExtraLayer.rotationDeg.roundToInt()}°") {
                            Slider(
                                value = activeExtraLayer.rotationDeg,
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(rotationDeg = v) } },
                                valueRange = -180f..180f
                            )
                        }
                        CompactSliderRow(strings.letterSpacingLabel, "${String.format(Locale.US, "%.1f", activeExtraLayer.letterSpacingSp)} sp") {
                            Slider(
                                value = activeExtraLayer.letterSpacingSp.coerceIn(-4f, 32f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(letterSpacingSp = v) } },
                                valueRange = -4f..32f
                            )
                        }
                        CompactSliderRow(strings.lineHeightLabel, "${String.format(Locale.US, "%.2f", activeExtraLayer.lineHeightMultiplier)}×") {
                            Slider(
                                value = activeExtraLayer.lineHeightMultiplier.coerceIn(0.6f, 3.0f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(lineHeightMultiplier = v) } },
                                valueRange = 0.6f..3.0f
                            )
                        }
                        CompactSliderRow(strings.shapeOffsetXLabel, "${(activeExtraLayer.offsetX * 100).roundToInt()}%") {
                            Slider(
                                value = activeExtraLayer.offsetX.coerceIn(-0.48f, 0.48f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(offsetX = v) } },
                                valueRange = -0.48f..0.48f
                            )
                        }
                        CompactSliderRow(strings.shapeOffsetYLabel, "${(activeExtraLayer.offsetY * 100).roundToInt()}%") {
                            Slider(
                                value = activeExtraLayer.offsetY.coerceIn(-0.48f, 0.48f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(offsetY = v) } },
                                valueRange = -0.48f..0.48f
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FormatToggleBtn(isBold, { isBold = !isBold }, Icons.Rounded.FormatBold, strings.boldLabel)
                            FormatToggleBtn(isItalic, { isItalic = !isItalic }, Icons.Rounded.FormatItalic, strings.italicLabel)
                            FormatToggleBtn(isUnderlined, { isUnderlined = !isUnderlined }, Icons.Rounded.FormatUnderlined, strings.underlineLabel)
                            FilterChip(
                                selected = isUppercase,
                                onClick = { isUppercase = !isUppercase },
                                label = { Text(strings.uppercaseChip, maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = hasShadow,
                                onClick = { hasShadow = !hasShadow },
                                label = { Text(strings.shadowChip, maxLines = 1, softWrap = false) }
                            )
                            FormatToggleBtn(textAlign == "START", { textAlign = "START" }, Icons.AutoMirrored.Rounded.FormatAlignLeft, "START")
                            FormatToggleBtn(textAlign == "CENTER", { textAlign = "CENTER" }, Icons.Rounded.FormatAlignCenter, "CENTER")
                            FormatToggleBtn(textAlign == "END", { textAlign = "END" }, Icons.AutoMirrored.Rounded.FormatAlignRight, "END")
                        }

                        TextPositionGridSelector(
                            selected = TextPositionMode.fromKey(textPosition),
                            onSelect = { textPosition = it.name }
                        )

                        CompactSliderRow(strings.baseSizeLabel, "${fontSizeSp.roundToInt()} sp") {
                            Slider(
                                value = fontSizeSp.coerceIn(8f, 120f),
                                onValueChange = { fontSizeSp = it },
                                valueRange = 8f..120f
                            )
                        }

                        CompactSliderRow(strings.textPaddingLabel, "${textPaddingDp.roundToInt()} dp") {
                            Slider(
                                value = textPaddingDp.coerceIn(0f, 64f),
                                onValueChange = { textPaddingDp = it },
                                valueRange = 0f..64f
                            )
                        }

                        CompactSliderRow(strings.rotateLabel, "${rotationDeg.roundToInt()}°") {
                            Slider(
                                value = rotationDeg,
                                onValueChange = { rotationDeg = it },
                                valueRange = -180f..180f
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(-90f, -15f, 0f, 15f, 90f).forEach { preset ->
                                FilterChip(
                                    selected = rotationDeg.roundToInt() == preset.roundToInt(),
                                    onClick = { rotationDeg = preset },
                                    label = { Text("${preset.roundToInt()}°", maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        CompactSliderRow(strings.letterSpacingLabel, "${String.format(Locale.US, "%.1f", letterSpacingSp)} sp") {
                            Slider(
                                value = letterSpacingSp.coerceIn(-4f, 32f),
                                onValueChange = { letterSpacingSp = it },
                                valueRange = -4f..32f
                            )
                        }

                        CompactSliderRow(strings.lineHeightLabel, "${String.format(Locale.US, "%.2f", lineHeightMultiplier)}×") {
                            Slider(
                                value = lineHeightMultiplier.coerceIn(0.6f, 3.0f),
                                onValueChange = { lineHeightMultiplier = it },
                                valueRange = 0.6f..3.0f
                            )
                        }
                    }
                }

                EditorPanelTab.COLOR -> {
                    val editingExtra = activeExtraLayer != null
                    val currentTextHex = activeExtraLayer?.colorHex ?: textColorHex
                    val currentTextGrad = if (editingExtra) activeExtraLayer?.gradientHex else textGradientHex
                    val currentTextAngle = if (editingExtra) activeExtraLayer?.gradientAngleDeg ?: 45f else textGradientAngleDeg
                    val currentTextAlpha = if (editingExtra) activeExtraLayer?.alpha ?: 1f else textAlpha

                    Text(
                        text = strings.textColorLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        TextCardSwatches.textColors.forEach { hex ->
                            ColorSwatchCircle(
                                hex = hex,
                                selected = hex.equals(currentTextHex, ignoreCase = true),
                                onClick = {
                                    if (editingExtra) {
                                        updateActiveExtraLayer { l -> l.copy(colorHex = hex) }
                                    } else {
                                        textColorHex = hex
                                    }
                                }
                            )
                        }
                        val isCustomText = TextCardSwatches.textColors.none { it.equals(currentTextHex, ignoreCase = true) }
                        CustomColorTriggerCircle(
                            currentHex = if (isCustomText) currentTextHex else null,
                            selected = isCustomText,
                            onClick = { customColorMode = if (editingExtra) "EXTRA_TEXT" else "TEXT" }
                        )
                    }

                    FilterChip(
                        selected = currentTextGrad != null,
                        onClick = {
                            if (editingExtra) {
                                updateActiveExtraLayer { l -> l.copy(gradientHex = if (l.gradientHex == null) "#E09F3E" else null) }
                            } else {
                                textGradientHex = if (textGradientHex == null) "#E09F3E" else null
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Gradient, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("${strings.gradientLabel} (${strings.editorTabText})", maxLines = 1, softWrap = false) }
                    )
                    if (currentTextGrad != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            TextCardSwatches.textColors.forEach { hex ->
                                ColorSwatchCircle(
                                    hex = hex,
                                    selected = hex.equals(currentTextGrad, ignoreCase = true),
                                    onClick = {
                                        if (editingExtra) {
                                            updateActiveExtraLayer { l -> l.copy(gradientHex = hex) }
                                        } else {
                                            textGradientHex = hex
                                        }
                                    }
                                )
                            }
                            val isCustomGrad = TextCardSwatches.textColors.none { it.equals(currentTextGrad, ignoreCase = true) }
                            CustomColorTriggerCircle(
                                currentHex = if (isCustomGrad) currentTextGrad else null,
                                selected = isCustomGrad,
                                onClick = { customColorMode = if (editingExtra) "EXTRA_TEXT_GRAD" else "TEXT_GRAD" }
                            )
                        }
                        CompactSliderRow(strings.textGradientAngleLabel, "${currentTextAngle.roundToInt()}°") {
                            Slider(
                                value = currentTextAngle,
                                onValueChange = { deg ->
                                    if (editingExtra) {
                                        updateActiveExtraLayer { l -> l.copy(gradientAngleDeg = deg) }
                                    } else {
                                        textGradientAngleDeg = deg
                                    }
                                },
                                valueRange = 0f..360f
                            )
                        }
                    }

                    CompactSliderRow(strings.opacityLabel, "${(currentTextAlpha * 100).roundToInt()}%") {
                        Slider(
                            value = currentTextAlpha,
                            onValueChange = { a ->
                                if (editingExtra) {
                                    updateActiveExtraLayer { l -> l.copy(alpha = a) }
                                } else {
                                    textAlpha = a
                                }
                            },
                            valueRange = 0.2f..1f
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = strings.backgroundLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val isTransparentSelected = bgImagePath.isNullOrBlank() &&
                            bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)
                        FilterChip(
                            selected = isTransparentSelected,
                            onClick = {
                                bgColorHex = TextCardPngExporter.TRANSPARENT_BG
                                bgGradientHex = null
                                bgImagePath = null
                                bgPixelDim = 0
                                bgBlurRadius = 0f
                            },
                            label = { Text(strings.transparentChip, maxLines = 1, softWrap = false) }
                        )
                        TextCardSwatches.bgColors.forEach { hex ->
                            ColorSwatchCircle(
                                hex = hex,
                                selected = bgImagePath.isNullOrBlank() && hex.equals(bgColorHex, ignoreCase = true),
                                onClick = {
                                    bgColorHex = hex
                                    bgImagePath = null
                                    bgPixelDim = 0
                                    bgBlurRadius = 0f
                                }
                            )
                        }
                        val isCustomBg = bgImagePath.isNullOrBlank() &&
                            !bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true) &&
                            TextCardSwatches.bgColors.none { it.equals(bgColorHex, ignoreCase = true) }
                        CustomColorTriggerCircle(
                            currentHex = if (isCustomBg) bgColorHex else null,
                            selected = isCustomBg,
                            onClick = { customColorMode = "BG" }
                        )
                    }

                    if (!bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)) {
                        FilterChip(
                            selected = bgGradientHex != null,
                            onClick = {
                                bgGradientHex = if (bgGradientHex == null) "#2D2942" else null
                                if (bgGradientHex != null) {
                                    bgImagePath = null
                                    bgPixelDim = 0
                                    bgBlurRadius = 0f
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Gradient, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("${strings.gradientLabel} (${strings.backgroundLabel})", maxLines = 1, softWrap = false) }
                        )
                        if (bgGradientHex != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                TextCardSwatches.bgColors.forEach { hex ->
                                    ColorSwatchCircle(
                                        hex = hex,
                                        selected = bgImagePath.isNullOrBlank() && hex.equals(bgGradientHex, ignoreCase = true),
                                        onClick = {
                                            bgGradientHex = hex
                                            bgImagePath = null
                                            bgPixelDim = 0
                                            bgBlurRadius = 0f
                                        }
                                    )
                                }
                                val isCustomBgGrad = TextCardSwatches.bgColors.none { it.equals(bgGradientHex, ignoreCase = true) }
                                CustomColorTriggerCircle(
                                    currentHex = if (isCustomBgGrad) bgGradientHex else null,
                                    selected = isCustomBgGrad,
                                    onClick = { customColorMode = "BG_GRAD" }
                                )
                            }
                            CompactSliderRow(strings.bgGradientAngleLabel, "${gradientAngleDeg.roundToInt()}°") {
                                Slider(
                                    value = gradientAngleDeg,
                                    onValueChange = { gradientAngleDeg = it },
                                    valueRange = 0f..360f
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = strings.bgImageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                bgImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.chooseBtn, maxLines = 1, softWrap = false)
                        }
                        if (!bgImagePath.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    bgImagePath = null
                                    bgPixelDim = 0
                                    bgBlurRadius = 0f
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(strings.clearBgImageBtn, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (!bgImagePath.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val opts = listOf(0 to strings.pixelOffLabel) +
                                PixelatedImageHelper.allPresetDims.map { dim -> dim to "${dim}×${dim}" }
                            opts.forEach { (dim, label) ->
                                FilterChip(
                                    selected = bgPixelDim == dim,
                                    onClick = {
                                        bgPixelDim = dim
                                        if (dim >= 2) bgBlurRadius = 0f
                                    },
                                    label = { Text(label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        CompactSliderRow(strings.bgBlurLabel, "${bgBlurRadius.roundToInt()} px") {
                            Slider(
                                value = bgBlurRadius.coerceIn(0f, 40f),
                                onValueChange = { r ->
                                    bgBlurRadius = r
                                    if (r > 0.5f) bgPixelDim = 0
                                },
                                valueRange = 0f..40f
                            )
                        }
                    }

                    if (cachedPixelPalette.isNotEmpty()) {
                        Text(
                            text = strings.pixelPaletteLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = paletteTarget == PixelPaletteTarget.TEXT,
                                onClick = { paletteTarget = PixelPaletteTarget.TEXT },
                                label = { Text(strings.editorTabText, maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = paletteTarget == PixelPaletteTarget.BG,
                                onClick = { paletteTarget = PixelPaletteTarget.BG },
                                label = { Text(strings.backgroundLabel, maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = paletteTarget == PixelPaletteTarget.SHAPE,
                                onClick = { paletteTarget = PixelPaletteTarget.SHAPE },
                                label = { Text(strings.editorTabShape, maxLines = 1, softWrap = false) }
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cachedPixelPalette.forEach { hex ->
                                val col = hex.toComposeColorOrNull() ?: Color.Gray
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(col)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                                        .clickable {
                                            when (paletteTarget) {
                                                PixelPaletteTarget.TEXT -> textColorHex = hex
                                                PixelPaletteTarget.BG -> {
                                                    bgColorHex = hex
                                                    bgGradientHex = null
                                                    bgImagePath = null
                                                    bgPixelDim = 0
                                                    bgBlurRadius = 0f
                                                }
                                                PixelPaletteTarget.SHAPE -> updateActiveShape { it.copy(colorHex = hex) }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                EditorPanelTab.SHAPE -> {
                    // Multi-layer shape manager
                    Text(
                        text = strings.shapeLayersLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        shapeLayers.forEachIndexed { idx, _ ->
                            FilterChip(
                                selected = safeShapeLayerIdx == idx,
                                onClick = { selectedShapeLayerIdx = idx },
                                label = { Text("${strings.shapeLayerPrefix} ${idx + 1}", maxLines = 1, softWrap = false) },
                                trailingIcon = if (shapeLayers.size > 1) {
                                    {
                                        IconButton(
                                            onClick = {
                                                shapeLayers = shapeLayers.filterIndexed { i, _ -> i != idx }
                                                selectedShapeLayerIdx = selectedShapeLayerIdx.coerceIn(0, (shapeLayers.size - 1).coerceAtLeast(0))
                                            },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.removeLayerBtn, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                } else null
                            )
                        }
                        if (shapeLayers.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    val nextLayer = TextCardShapeLayer(
                                        id = "shape_${System.currentTimeMillis()}_${shapeLayers.size}",
                                        shapeType = TextCardShapeType.CIRCLE.name,
                                        cornerPct = 0f
                                    )
                                    shapeLayers = shapeLayers + nextLayer
                                    selectedShapeLayerIdx = shapeLayers.lastIndex
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.addShapeLayerBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    val currentShape = activeShape.shapeTypeEnum
                    val currentFill = activeShape.fillModeEnum

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        TextCardShapeType.entries.forEach { typeOpt ->
                            ShapeTypeIconTile(
                                shapeType = typeOpt,
                                selected = currentShape == typeOpt,
                                contentDescription = typeOpt.localizedLabel(strings),
                                onClick = { updateActiveShape { it.copy(shapeType = typeOpt.name) } }
                            )
                        }
                    }

                    if (currentShape != TextCardShapeType.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShapeFillMode.entries.forEach { fillOpt ->
                                FilterChip(
                                    selected = currentFill == fillOpt,
                                    onClick = { updateActiveShape { it.copy(fillMode = fillOpt.name) } },
                                    label = { Text(fillOpt.localizedLabel(strings), maxLines = 1, softWrap = false) }
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            TextCardSwatches.shapeColors.forEach { hex ->
                                ColorSwatchCircle(
                                    hex = hex,
                                    selected = hex.equals(activeShape.colorHex, ignoreCase = true),
                                    onClick = { updateActiveShape { it.copy(colorHex = hex) } }
                                )
                            }
                            val isCustomShape = TextCardSwatches.shapeColors.none { it.equals(activeShape.colorHex, ignoreCase = true) }
                            CustomColorTriggerCircle(
                                currentHex = if (isCustomShape) activeShape.colorHex else null,
                                selected = isCustomShape,
                                onClick = { customColorMode = "SHAPE" }
                            )
                        }

                        FilterChip(
                            selected = activeShape.gradientHex != null,
                            onClick = {
                                updateActiveShape { it.copy(gradientHex = if (it.gradientHex == null) "#2EC4B6" else null) }
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Gradient, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("${strings.gradientLabel} (${strings.editorTabShape})", maxLines = 1, softWrap = false) }
                        )
                        if (activeShape.gradientHex != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                TextCardSwatches.shapeColors.forEach { hex ->
                                    ColorSwatchCircle(
                                        hex = hex,
                                        selected = hex.equals(activeShape.gradientHex, ignoreCase = true),
                                        onClick = { updateActiveShape { it.copy(gradientHex = hex) } }
                                    )
                                }
                                val isCustomShapeGrad = TextCardSwatches.shapeColors.none { it.equals(activeShape.gradientHex, ignoreCase = true) }
                                CustomColorTriggerCircle(
                                    currentHex = if (isCustomShapeGrad) activeShape.gradientHex else null,
                                    selected = isCustomShapeGrad,
                                    onClick = { customColorMode = "SHAPE_GRAD" }
                                )
                            }
                            CompactSliderRow(strings.shapeGradientAngleLabel, "${activeShape.gradientAngleDeg.roundToInt()}°") {
                                Slider(
                                    value = activeShape.gradientAngleDeg,
                                    onValueChange = { deg -> updateActiveShape { it.copy(gradientAngleDeg = deg) } },
                                    valueRange = 0f..360f
                                )
                            }
                        }

                        CompactSliderRow(strings.shapeSizeLabel, "${(activeShape.scale * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.scale.coerceIn(0.10f, 2.20f),
                                onValueChange = { v -> updateActiveShape { it.copy(scale = v) } },
                                valueRange = 0.10f..2.20f
                            )
                        }

                        CompactSliderRow(strings.shapeScaleXLabel, "${(activeShape.scaleX * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.scaleX.coerceIn(0.20f, 2.50f),
                                onValueChange = { v -> updateActiveShape { it.copy(scaleX = v) } },
                                valueRange = 0.20f..2.50f
                            )
                        }

                        CompactSliderRow(strings.shapeScaleYLabel, "${(activeShape.scaleY * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.scaleY.coerceIn(0.20f, 2.50f),
                                onValueChange = { v -> updateActiveShape { it.copy(scaleY = v) } },
                                valueRange = 0.20f..2.50f
                            )
                        }

                        CompactSliderRow(strings.shapeOpacityLabel, "${(activeShape.alpha * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.alpha.coerceIn(0.05f, 1f),
                                onValueChange = { v -> updateActiveShape { it.copy(alpha = v) } },
                                valueRange = 0.05f..1f
                            )
                        }

                        CompactSliderRow(strings.shapeRotateLabel, "${activeShape.rotationDeg.roundToInt()}°") {
                            Slider(
                                value = activeShape.rotationDeg,
                                onValueChange = { v -> updateActiveShape { it.copy(rotationDeg = v) } },
                                valueRange = -180f..180f
                            )
                        }

                        if (currentFill != ShapeFillMode.FILL) {
                            CompactSliderRow(strings.shapeStrokeLabel, "${String.format(Locale.US, "%.1f", activeShape.strokeDp)} dp") {
                                Slider(
                                    value = activeShape.strokeDp.coerceIn(0.5f, 36f),
                                    onValueChange = { v -> updateActiveShape { it.copy(strokeDp = v) } },
                                    valueRange = 0.5f..36f
                                )
                            }
                        }

                        if (currentShape in listOf(
                                TextCardShapeType.POLYGON,
                                TextCardShapeType.STAR,
                                TextCardShapeType.BURST,
                                TextCardShapeType.SCALLOP
                            )
                        ) {
                            CompactSliderRow(strings.shapeSidesLabel, "${activeShape.sides}") {
                                Slider(
                                    value = activeShape.sides.toFloat().coerceIn(3f, 24f),
                                    onValueChange = { v -> updateActiveShape { it.copy(sides = v.roundToInt().coerceIn(3, 24)) } },
                                    valueRange = 3f..24f
                                )
                            }
                        }

                        if (currentShape !in listOf(TextCardShapeType.NONE, TextCardShapeType.CIRCLE, TextCardShapeType.PILL)) {
                            CompactSliderRow(strings.shapeCornerLabel, "${(activeShape.cornerPct * 100).roundToInt()}%") {
                                Slider(
                                    value = activeShape.cornerPct.coerceIn(0f, 0.95f),
                                    onValueChange = { v -> updateActiveShape { it.copy(cornerPct = v) } },
                                    valueRange = 0f..0.95f
                                )
                            }
                        }

                        CompactSliderRow(strings.shapeOffsetXLabel, "${(activeShape.offsetX * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.offsetX.coerceIn(-0.75f, 0.75f),
                                onValueChange = { v -> updateActiveShape { it.copy(offsetX = v) } },
                                valueRange = -0.75f..0.75f
                            )
                        }

                        CompactSliderRow(strings.shapeOffsetYLabel, "${(activeShape.offsetY * 100).roundToInt()}%") {
                            Slider(
                                value = activeShape.offsetY.coerceIn(-0.75f, 0.75f),
                                onValueChange = { v -> updateActiveShape { it.copy(offsetY = v) } },
                                valueRange = -0.75f..0.75f
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ActionFooterRow() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.cancelBtn)
            }
            Button(
                onClick = { onSave(draft) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_text_card_button")
            ) {
                Text(strings.saveBtn)
            }
        }
    }

    StudioOverlayPortal(
        key = "text_card_editor",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f)
                    .widthIn(max = 900.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp

                    if (isLandscape) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (initialCard == null) strings.textCardNewTitle else strings.textCardEditTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = ::applyRandomStyle,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("randomize_text_style_button")
                                    ) {
                                        Icon(Icons.Rounded.Casino, contentDescription = strings.randomizeStyleDesc, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { onExportPng(draft) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = strings.exportPng, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = handleTopCloseClick,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                // Left pane: live 1:1 square preview + inline edit toggle
                                Column(
                                    modifier = Modifier
                                        .weight(0.40f)
                                        .fillMaxHeight()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val previewModifier = if (cardAspectRatio > 1.2f) {
                                            Modifier.widthIn(max = minOf(maxWidth, 320.dp))
                                        } else {
                                            Modifier.size(minOf(maxWidth, maxHeight, 240.dp))
                                        }
                                        PreviewSurface(previewModifier = previewModifier)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    FilterChip(
                                        selected = showInlineQuickEdit,
                                        onClick = { showInlineQuickEdit = !showInlineQuickEdit },
                                        label = { Text(strings.inlineEditBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    )
                                    AnimatedVisibility(visible = showInlineQuickEdit) {
                                        OutlinedTextField(
                                            value = textFieldValue,
                                            onValueChange = ::handleTextFieldChange,
                                            maxLines = 2,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )

                                // Right pane: tabs + scrollable controls + docked Save/Cancel
                                Column(
                                    modifier = Modifier
                                        .weight(0.60f)
                                        .fillMaxHeight()
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        TabSelectorRow()
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    EditorTabControlsContent(modifier = Modifier.weight(1f))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    ActionFooterRow()
                                }
                            }
                        }
                    } else {
                        val isCompactHeight = maxHeight < 580.dp
                        val availableWidth = maxWidth
                        val previewSide = when {
                            maxHeight < 480.dp -> 120.dp
                            maxHeight < 600.dp -> 150.dp
                            else -> 182.dp
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 14.dp,
                                        vertical = if (isCompactHeight) 6.dp else 10.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (initialCard == null) strings.textCardNewTitle else strings.textCardEditTitle,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = ::applyRandomStyle,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("randomize_text_style_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Casino,
                                                contentDescription = strings.randomizeStyleDesc,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onExportPng(draft) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Download,
                                                contentDescription = strings.exportPng,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = handleTopCloseClick,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = strings.closeBtn,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                val previewMod = if (cardAspectRatio > 1.2f) {
                                    Modifier.widthIn(max = minOf(availableWidth - 28.dp, 310.dp))
                                } else {
                                    Modifier.size(previewSide)
                                }
                                PreviewSurface(previewModifier = previewMod)

                                FilterChip(
                                    selected = showInlineQuickEdit,
                                    onClick = { showInlineQuickEdit = !showInlineQuickEdit },
                                    label = { Text(strings.inlineEditBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    modifier = Modifier.testTag("preview_inline_edit_chip")
                                )

                                AnimatedVisibility(visible = showInlineQuickEdit) {
                                    OutlinedTextField(
                                        value = textFieldValue,
                                        onValueChange = ::handleTextFieldChange,
                                        placeholder = { Text(strings.textFieldLabel) },
                                        maxLines = 2,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("inline_preview_text_field")
                                    )
                                }

                                TabSelectorRow()
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            EditorTabControlsContent(modifier = Modifier.weight(1f))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ActionFooterRow()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextPositionGridSelector(
    selected: TextPositionMode,
    onSelect: (TextPositionMode) -> Unit
) {
    val rows = remember {
        listOf(
            listOf(TextPositionMode.TOP_START, TextPositionMode.TOP_CENTER, TextPositionMode.TOP_END),
            listOf(TextPositionMode.CENTER_START, TextPositionMode.CENTER, TextPositionMode.CENTER_END),
            listOf(TextPositionMode.BOTTOM_START, TextPositionMode.BOTTOM_CENTER, TextPositionMode.BOTTOM_END)
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rows.forEach { rowModes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowModes.forEach { mode ->
                        val isSelected = selected == mode
                        val cellAlignment = when (mode) {
                            TextPositionMode.TOP_START -> Alignment.TopStart
                            TextPositionMode.TOP_CENTER -> Alignment.TopCenter
                            TextPositionMode.TOP_END -> Alignment.TopEnd
                            TextPositionMode.CENTER_START -> Alignment.CenterStart
                            TextPositionMode.CENTER -> Alignment.Center
                            TextPositionMode.CENTER_END -> Alignment.CenterEnd
                            TextPositionMode.BOTTOM_START -> Alignment.BottomStart
                            TextPositionMode.BOTTOM_CENTER -> Alignment.BottomCenter
                            TextPositionMode.BOTTOM_END -> Alignment.BottomEnd
                        }
                        Surface(
                            onClick = { onSelect(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("text_pos_${mode.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                contentAlignment = cellAlignment
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 14.dp, height = 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FontPickerDialog(
    selectedFontKey: String,
    previewText: String,
    importedFonts: List<ImportedFontItem>,
    onSelectFont: (String) -> Unit,
    onImportFontClick: () -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var showGoogleFontsBrowser by remember { mutableStateOf(false) }

    if (showGoogleFontsBrowser) {
        GoogleFontsBrowserDialog(
            importedFonts = importedFonts,
            onDownloadFamily = onImportGoogleFont,
            onFontReady = { item ->
                showGoogleFontsBrowser = false
                onSelectFont(item.fontKey)
            },
            onDismiss = { showGoogleFontsBrowser = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.typographiesTitle,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showGoogleFontsBrowser = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("open_google_fonts_browser")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = strings.googleFontsTitle, modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = onImportFontClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = strings.importShortBtn, modifier = Modifier.size(19.dp))
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (importedFonts.isNotEmpty()) {
                    items(importedFonts, key = { it.id }) { custom ->
                        val selected = selectedFontKey == custom.fontKey
                        val customFamily = resolveCardFontFamily(custom.fontKey, importedFonts)
                        FontOptionRowCard(
                            name = custom.displayName,
                            subtitle = strings.importedBadge,
                            previewText = previewText,
                            fontFamily = customFamily,
                            selected = selected,
                            deleteDescription = strings.deleteBtn,
                            selectedDescription = strings.selectedBadge,
                            onClick = { onSelectFont(custom.fontKey) },
                            onDelete = { onDeleteImportedFont(custom.id) }
                        )
                    }
                }

                items(StudioFontOption.entries, key = { it.name }) { option ->
                    val selected = selectedFontKey == option.name
                    FontOptionRowCard(
                        name = option.displayName,
                        subtitle = null,
                        previewText = previewText,
                        fontFamily = option.fontFamily,
                        selected = selected,
                        deleteDescription = strings.deleteBtn,
                        selectedDescription = strings.selectedBadge,
                        onClick = { onSelectFont(option.name) },
                        onDelete = null
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        }
    )
}

@Composable
fun GoogleFontsBrowserDialog(
    importedFonts: List<ImportedFontItem>,
    onDownloadFamily: suspend (String) -> Result<ImportedFontItem>,
    onFontReady: (ImportedFontItem) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val cacheDir = LocalContext.current.cacheDir
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var catalog by remember { mutableStateOf<List<GoogleFontCatalogEntry>>(GoogleFontsImporter.curatedFallbackCatalog) }
    var downloadingFamily by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        catalog = GoogleFontsImporter.fetchCatalog()
    }

    val filtered = remember(catalog, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) catalog.take(80)
        else catalog.filter { it.family.lowercase().contains(q) }.take(80)
    }

    AlertDialog(
        onDismissRequest = { if (downloadingFamily == null) onDismiss() },
        title = { Text(strings.googleFontsTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        errorMsg = null
                    },
                    placeholder = { Text(strings.searchGoogleFontsPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_fonts_search_input")
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val trimmedQuery = query.trim()
                    if (trimmedQuery.isNotEmpty() && filtered.none { it.family.equals(trimmedQuery, ignoreCase = true) }) {
                        item(key = "direct_download") {
                            val isBusy = downloadingFamily == trimmedQuery
                            Card(
                                onClick = {
                                    if (downloadingFamily == null) {
                                        downloadingFamily = trimmedQuery
                                        errorMsg = null
                                        scope.launch {
                                            onDownloadFamily(trimmedQuery)
                                                .onSuccess { onFontReady(it) }
                                                .onFailure { errorMsg = it.localizedMessage ?: "Error" }
                                            downloadingFamily = null
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(trimmedQuery, style = MaterialTheme.typography.titleSmall)
                                        Text("Google Fonts", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (isBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.Download, contentDescription = strings.downloadingLabel, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    items(filtered, key = { it.family }) { entry ->
                        val existing = importedFonts.firstOrNull { it.displayName.equals(entry.family, ignoreCase = true) }
                        val isBusy = downloadingFamily == entry.family
                        val previewTf by produceState<Typeface?>(
                            initialValue = GoogleFontsImporter.getCachedPreviewTypeface(entry.family),
                            key1 = entry.family
                        ) {
                            value = GoogleFontsImporter.getCachedPreviewTypeface(entry.family)
                                ?: GoogleFontsImporter.fetchPreviewTypeface(cacheDir, entry.family)
                        }
                        val previewFontFamily = remember(previewTf) {
                            previewTf?.let { FontFamily(it) } ?: FontFamily.Default
                        }
                        Card(
                            onClick = {
                                if (existing != null) {
                                    onFontReady(existing)
                                } else if (downloadingFamily == null) {
                                    downloadingFamily = entry.family
                                    errorMsg = null
                                    scope.launch {
                                        onDownloadFamily(entry.family)
                                            .onSuccess { onFontReady(it) }
                                            .onFailure { errorMsg = it.localizedMessage ?: "Error" }
                                        downloadingFamily = null
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (existing != null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.family,
                                        fontFamily = previewFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                when {
                                    isBusy -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    existing != null -> Icon(Icons.Rounded.Check, contentDescription = strings.selectedBadge, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    else -> Icon(Icons.Rounded.Download, contentDescription = strings.downloadingLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = downloadingFamily == null) {
                Text(strings.closeBtn)
            }
        }
    )
}

@Composable
private fun FontOptionRowCard(
    name: String,
    subtitle: String?,
    previewText: String,
    fontFamily: FontFamily,
    selected: Boolean,
    deleteDescription: String,
    selectedDescription: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = previewText.take(24),
                    fontFamily = fontFamily,
                    fontSize = 18.sp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (subtitle != null) "$name · $subtitle" else name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = deleteDescription,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = selectedDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CollageSlotPickerDialog(
    slotIndex: Int,
    allCards: List<TextCardItem>,
    importedFonts: List<ImportedFontItem>,
    currentCollageIds: List<String>,
    onPickCard: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.pickCardSlotPrefix} #${slotIndex + 1}") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allCards, key = { it.id }) { card ->
                    val slotPos = currentCollageIds.indexOf(card.id)
                    val isSelected = slotPos == slotIndex
                    Card(
                        onClick = { onPickCard(card.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(46.dp)
                            ) {
                                StyledTextCardContent(
                                    card = card,
                                    importedFonts = importedFonts,
                                    scaleFactor = 0.28f
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.text,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = resolveCardFontDisplayName(card.fontKey, importedFonts),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (slotPos >= 0) {
                                Text(
                                    text = "#${slotPos + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeBtn)
            }
        }
    )
}

@Composable
fun CustomHexColorPickerDialog(
    title: String,
    initialHex: String,
    onDismiss: () -> Unit,
    onSelectHex: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    val startHsv = remember(initialHex) {
        val c = initialHex.toComposeColorOrNull() ?: Color(0xFFD99B38)
        FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }
    }
    var hue by remember(initialHex) { mutableFloatStateOf(startHsv[0]) }
    var sat by remember(initialHex) { mutableFloatStateOf(startHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(startHsv[2]) }
    var hexInput by remember(initialHex) { mutableStateOf(initialHex.uppercase(Locale.US)) }

    val previewColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))

    fun syncHexFromHsv() {
        val c = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
        hexInput = c.toHexRgb()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = previewColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = hexInput,
                            color = previewColor.contrastingTextColor(),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase(Locale.US).take(7)
                        hexInput = cleaned
                        cleaned.toComposeColorOrNull()?.let { parsed ->
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed.toArgb(), hsv)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                        }
                    },
                    label = { Text(strings.hexCodeLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(strings.hueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(hue, 1f, 1f),
                        activeTrackColor = Color.hsv(hue, 0.9f, 0.9f)
                    )
                )

                Text(strings.saturationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..1f
                )

                Text(strings.brightnessLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..1f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectHex(previewColor.toHexRgb()) }
            ) {
                Text(strings.applyBtn)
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
private fun CompactSliderRow(
    label: String,
    valueLabel: String,
    slider: @Composable () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        slider()
    }
}

@Composable
private fun FormatToggleBtn(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    description: String
) {
    IconButton(
        onClick = onClick,
        colors = if (selected) {
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary
            )
        } else {
            IconButtonDefaults.iconButtonColors()
        }
    ) {
        Icon(icon, contentDescription = description)
    }
}

@Composable
private fun ShapeTypeIconTile(
    shapeType: TextCardShapeType,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val iconColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .size(44.dp)
            .testTag("shape_type_${shapeType.name.lowercase()}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (shapeType == TextCardShapeType.NONE) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = contentDescription,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = min(size.width, size.height) * 0.42f
                    val androidPath = buildAndroidShapePath(
                        context = context,
                        type = shapeType,
                        cx = cx,
                        cy = cy,
                        rx = r,
                        ry = r,
                        sides = 5,
                        cornerPct = 0f
                    )
                    if (androidPath != null) {
                        val composePath = androidPath.asComposePath()
                        if (shapeType == TextCardShapeType.ASTERISK || shapeType == TextCardShapeType.RING) {
                            drawPath(path = composePath, color = iconColor, style = Fill)
                        } else {
                            drawPath(
                                path = composePath,
                                color = iconColor,
                                style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    hex: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = hex.toComposeColorOrNull() ?: Color.Gray
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = color.contrastingTextColor(),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun CustomColorTriggerCircle(
    currentHex: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = currentHex?.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceContainer
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.Colorize else Icons.Rounded.Add,
            contentDescription = LocalStudioStrings.current.textColorLabel,
            tint = if (selected && currentHex != null) bg.contrastingTextColor() else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(14.dp)
        )
    }
}
