package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.GoogleFontsImporter
import com.example.data.LocalStudioStrings
import com.example.data.localizedName
import com.example.data.StudioStrings
import com.example.model.BoardWorkspace
import com.example.model.ImportedFontItem
import com.example.model.PatternStyleMode
import com.example.model.ReferenceStackWorkspace
import com.example.model.ShapeFillMode
import com.example.model.StudioFontOption
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardFormatPreset
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextCardSwatches
import com.example.model.TextCardTextLayer
import com.example.model.TextLibraryWorkspace
import com.example.model.TextPositionMode
import com.example.model.adjustPerCharStylesForTextEdit
import com.example.model.contrastingTextColor
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.toComposeColorOrNull
import com.example.model.toHexRgb
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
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

private sealed interface StackLayerKey {
    data object PrimaryText : StackLayerKey
    data class ExtraText(val idx: Int) : StackLayerKey
    data class Shape(val idx: Int) : StackLayerKey
}

private data class StackLayerEntry(
    val key: StackLayerKey,
    val label: String,
    val zOrder: Int,
    val isSelected: Boolean
)

private fun resolveCardFontFamilyUncached(
    fontKey: String,
    importedFonts: List<ImportedFontItem>
): FontFamily {
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        val item = importedFonts.firstOrNull { it.id == id }
        if (item != null) {
            val file = File(item.filePath)
            if (file.exists()) {
                val loaded = runCatching { FontFamily(Font(file = file, weight = FontWeight.Normal)) }.getOrNull()
                if (loaded != null) return loaded
            }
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
        val cell = 12.dp.toPx().coerceAtLeast(2f)
        val cols = (size.width / cell).toInt() + 2
        val rows = (size.height / cell).toInt() + 2
        val dark = Color(0xFF1A1A20)
        val light = Color(0xFF26262F)
        drawRect(color = dark)
        for (r in 0 until rows) {
            val top = floor(r * cell)
            val bottom = ceil((r + 1) * cell)
            for (c in 0 until cols) {
                if ((r + c) % 2 != 0) {
                    val left = floor(c * cell)
                    val right = ceil((c + 1) * cell)
                    drawRect(
                        color = light,
                        topLeft = Offset(left, top),
                        size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f))
                    )
                }
            }
        }
    }
}

@Composable
fun StyledTextCardBackdrop(
    card: TextCardItem,
    fallbackBgColor: Color = Color(0xFF1B1B20),
    modifier: Modifier = Modifier
) {
    val isTransparent = card.bgColorHex.equals(TextCardPngExporter.TRANSPARENT_BG, ignoreCase = true)
    val bgColor = if (isTransparent) fallbackBgColor else (card.bgColorHex.toComposeColorOrNull() ?: fallbackBgColor)
    val bgGrad = if (isTransparent) null else card.bgGradientHex?.toComposeColorOrNull()
    val bgPath = card.bgImagePath
    val initialPixelBg = remember(bgPath, card.bgPixelDim) {
        if (!bgPath.isNullOrBlank() && isValidPixelGridCode(card.bgPixelDim)) {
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
        value = if (!bgPath.isNullOrBlank() && isValidPixelGridCode(card.bgPixelDim)) {
            PixelatedImageHelper.getCachedPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
                ?: PixelatedImageHelper.loadPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
        } else {
            null
        }
    }

    val initialBlurBg = remember(bgPath, card.bgPixelDim, card.bgBlurRadius) {
        if (!bgPath.isNullOrBlank() && !isValidPixelGridCode(card.bgPixelDim) && card.bgBlurRadius > 0.5f) {
            PixelatedImageHelper.getCachedBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
        } else {
            null
        }
    }
    val blurredBgBitmap by produceState<ImageBitmap?>(
        initialValue = initialBlurBg,
        key1 = bgPath,
        key2 = card.bgPixelDim,
        key3 = card.bgBlurRadius.roundToInt()
    ) {
        value = if (!bgPath.isNullOrBlank() && !isValidPixelGridCode(card.bgPixelDim) && card.bgBlurRadius > 0.5f) {
            PixelatedImageHelper.getCachedBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
                ?: PixelatedImageHelper.loadBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
        } else {
            null
        }
    }

    Box(modifier = modifier.clipToBounds()) {
        if (bgGrad != null) {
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

        if (!bgPath.isNullOrBlank() && File(bgPath).exists()) {
            when {
                isValidPixelGridCode(card.bgPixelDim) -> {
                    val crispBmp = pixelatedBgBitmap
                    if (crispBmp != null) {
                        Image(
                            bitmap = crispBmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.fillMaxSize()
                        )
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
    }
}

@Composable
fun StyledTextCardContent(
    card: TextCardItem,
    importedFonts: List<ImportedFontItem>,
    scaleFactor: Float = 1f,
    modifier: Modifier = Modifier,
    highlightedCharIndices: Set<Int> = emptySet(),
    omitBackground: Boolean = false,
    visibleBoundsInsetX: Dp = 0.dp,
    visibleBoundsInsetY: Dp = 0.dp,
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
        if (!bgPath.isNullOrBlank() && isValidPixelGridCode(card.bgPixelDim)) {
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
        value = if (!bgPath.isNullOrBlank() && isValidPixelGridCode(card.bgPixelDim)) {
            PixelatedImageHelper.getCachedPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
                ?: PixelatedImageHelper.loadPixelatedFromFile(bgPath, card.bgPixelDim)?.bitmap?.asImageBitmap()
        } else {
            null
        }
    }

    val initialBlurBg = remember(bgPath, card.bgPixelDim, card.bgBlurRadius) {
        if (!bgPath.isNullOrBlank() && !isValidPixelGridCode(card.bgPixelDim) && card.bgBlurRadius > 0.5f) {
            PixelatedImageHelper.getCachedBlurredFromFile(bgPath, card.bgBlurRadius)?.asImageBitmap()
        } else {
            null
        }
    }
    val blurredBgBitmap by produceState<ImageBitmap?>(
        initialValue = initialBlurBg,
        key1 = bgPath,
        key2 = card.bgPixelDim,
        key3 = card.bgBlurRadius.roundToInt()
    ) {
        value = if (!bgPath.isNullOrBlank() && !isValidPixelGridCode(card.bgPixelDim) && card.bgBlurRadius > 0.5f) {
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

    val latestOnCardTap by rememberUpdatedState(onCardTap)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (onCardTap != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onTap = { latestOnCardTap?.invoke() })
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // Canonical 340-unit reference matches TextCardPngExporter across all preview sizes, font scales, and orientations
        val density = LocalDensity.current
        val canonicalScale = (minOf(maxWidth.value, maxHeight.value) / 340f).coerceAtLeast(0.05f)
        val patCols = card.patternCols.coerceIn(2, 6)
        val patRows = card.patternRows.coerceIn(2, 6)
        val patTextScale = if (card.patternEnabled) {
            (1.35f / max(patCols, patRows).toFloat()).coerceIn(0.22f, 0.72f)
        } else {
            1f
        }
        val baseFontDp = (card.fontSizeSp * canonicalScale * patTextScale).coerceIn(0.6f, 340f)
        val baseFontSp = with(density) { baseFontDp.dp.toSp() }
        val baseLineHeightSp = with(density) { (baseFontDp * card.lineHeightMultiplier).dp.toSp() }
        val baseLetterSpacingSp = with(density) { (card.letterSpacingSp * canonicalScale * patTextScale).dp.toSp() }
        val hasPerCharScale = remember(card.perCharScales) {
            card.perCharScales.any { it != 1f }
        }

        val annotated = remember(
            renderedText,
            card.perCharScales,
            card.perCharColors,
            card.perCharBold,
            card.perCharItalic,
            card.perCharUnderlined,
            card.perCharFontKeys,
            card.lineHeightMultiplier,
            hasPerCharScale,
            perCharFontMap,
            alphaClamped,
            baseFontDp,
            highlightedCharIndices,
            highlightBg,
            density.density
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
                        val charSp = with(density) {
                            (if (charScale != 1f) (baseFontDp * charScale).coerceIn(0.5f, 520f) else baseFontDp).dp.toSp()
                        }
                        withStyle(
                            SpanStyle(
                                fontSize = charSp,
                                color = charColor ?: Color.Unspecified,
                                fontFamily = charFontFamily,
                                fontWeight = when (charBold) {
                                    true -> FontWeight.ExtraBold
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
        val resolvedShapes = card.resolvedShapeLayers()
        val platformTextStyle = remember { PlatformTextStyle(includeFontPadding = false) }
        val lineHeightStyle = remember {
            LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = placementAlignment
        ) {
            if (!omitBackground) {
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
                        isValidPixelGridCode(card.bgPixelDim) -> {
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
            }

            // 3. Interleaved Z-ordered Shape Layers, Primary Text, and Extra Text Layers
            val renderItems = buildList<Triple<Int, Int, @Composable () -> Unit>> {
                resolvedShapes.forEachIndexed { idx, shapeLayer ->
                    add(
                        Triple(shapeLayer.zOrder, idx) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawSingleComposeShapeLayer(
                                    context = context,
                                    layer = shapeLayer,
                                    scaleFactor = canonicalScale
                                )
                            }
                        }
                    )
                }

                // Primary text render item (skipped when text is left blank for shape-only cards)
                if (renderedText.isNotBlank()) {
                add(
                    Triple(card.primaryTextZOrder, 1000) {
                        val targetShapeGeom = if (!card.patternEnabled) {
                            card.textInShapeLayerId?.let { shapeId ->
                                resolvedShapes.firstOrNull { it.id == shapeId }
                            }?.let { computeShapeLayerGeometry(boxW, boxH, it) }
                        } else null

                        val textAlignVal = when (card.textAlign) {
                            "START" -> TextAlign.Start
                            "END" -> TextAlign.End
                            else -> TextAlign.Center
                        }

                        if (card.patternEnabled) {
                            val patShadow = if (card.hasShadow) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    offset = Offset(0f, 3f * canonicalScale * patTextScale),
                                    blurRadius = (8f * canonicalScale * patTextScale).coerceAtLeast(0.4f)
                                )
                            } else {
                                null
                            }
                            val cellW = boxW / patCols.toFloat()
                            val cellH = boxH / patRows.toFloat()
                            val maxTileW = with(density) { (cellW * 0.92f).toDp().coerceAtLeast(2.dp) }
                            val baseStyle = TextStyle(
                                brush = textBrush,
                                shadow = patShadow,
                                fontSynthesis = FontSynthesis.All,
                                platformStyle = platformTextStyle,
                                lineHeightStyle = lineHeightStyle
                            )
                            val patMode = card.patternStyleEnum
                            var leaderAssigned = false
                            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                for (r in -1..patRows) {
                                    for (c in -1..patCols) {
                                        if (!shouldRenderPatternCell(r, c, patMode)) continue
                                        val tileSpec = resolvePatternTileSpec(
                                            r = r,
                                            c = c,
                                            cellW = cellW,
                                            cellH = cellH,
                                            shiftX = 0f,
                                            shiftY = 0f,
                                            mode = patMode,
                                            legacyStagger = card.patternStagger,
                                            baseRotationDeg = card.rotationDeg,
                                            shapeCount = 1
                                        )
                                        val cy = tileSpec.centerY
                                        val cx = tileSpec.centerX
                                        if (cy + cellH * 0.6f < 0f || cy - cellH * 0.6f > boxH) continue
                                        if (cx + cellW * 0.6f < 0f || cx - cellW * 0.6f > boxW) continue
                                        val isLeaderTile = !leaderAssigned
                                        leaderAssigned = true
                                        val tileModifier = Modifier
                                            .align(Alignment.Center)
                                            .widthIn(max = maxTileW)
                                            .then(
                                                if (isLeaderTile) Modifier.onSizeChanged { textLayoutSize = it }
                                                else Modifier
                                            )
                                            .graphicsLayer {
                                                translationX = cx - boxW * 0.5f
                                                translationY = cy - boxH * 0.5f
                                                rotationZ = tileSpec.rotationDeg
                                                scaleX = tileSpec.scaleFactor
                                                scaleY = tileSpec.scaleFactor
                                            }
                                        if (hasPerCharScale) {
                                            val naturalStyle = if (textBrush != null) {
                                                TextStyle(
                                                    brush = textBrush,
                                                    fontFamily = fontFamily,
                                                    fontSize = baseFontSp,
                                                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
                                                    fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                                    fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                                    textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                                    letterSpacing = baseLetterSpacingSp,
                                                    textAlign = textAlignVal,
                                                    shadow = patShadow,
                                                    fontSynthesis = FontSynthesis.All,
                                                    platformStyle = platformTextStyle
                                                )
                                            } else {
                                                TextStyle(
                                                    color = fgColor,
                                                    fontFamily = fontFamily,
                                                    fontSize = baseFontSp,
                                                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
                                                    fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                                    fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                                    textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                                    letterSpacing = baseLetterSpacingSp,
                                                    textAlign = textAlignVal,
                                                    shadow = patShadow,
                                                    fontSynthesis = FontSynthesis.All,
                                                    platformStyle = platformTextStyle
                                                )
                                            }
                                            BasicText(
                                                text = annotated,
                                                style = naturalStyle,
                                                modifier = tileModifier
                                            )
                                        } else {
                                            Text(
                                                text = annotated,
                                                color = if (textBrush != null) Color.Unspecified else fgColor,
                                                fontFamily = fontFamily,
                                                fontSize = baseFontSp,
                                                lineHeight = baseLineHeightSp,
                                                fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                                fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                                textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                                letterSpacing = baseLetterSpacingSp,
                                                textAlign = textAlignVal,
                                                style = baseStyle,
                                                modifier = tileModifier
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (card.textOnCircle) {
                            val baseCx = targetShapeGeom?.cx ?: (boxW * 0.5f)
                            val baseCy = targetShapeGeom?.cy ?: (boxH * 0.5f)
                            val textSizePx = with(density) { baseFontDp.dp.toPx() }
                            val insetXPx = with(density) { visibleBoundsInsetX.toPx() }
                            val insetYPx = with(density) { visibleBoundsInsetY.toPx() }
                            val visibleMinDim = min(
                                (boxW - insetXPx * 2f).coerceAtLeast(boxW * 0.35f),
                                (boxH - insetYPx * 2f).coerceAtLeast(boxH * 0.35f)
                            )
                            val rawMaxR = targetShapeGeom?.let { min(it.rx, it.ry) } ?: (visibleMinDim * 0.5f)
                            val insetR = if (targetShapeGeom == null) {
                                if (card.circleOutward) {
                                    (textSizePx * 0.95f).coerceAtMost(rawMaxR * 0.48f)
                                } else {
                                    (textSizePx * 0.12f).coerceAtMost(rawMaxR * 0.16f)
                                }
                            } else {
                                0f
                            }
                            val effectiveMaxR = (rawMaxR - insetR).coerceAtLeast(rawMaxR * 0.42f)
                            val radius = (effectiveMaxR * card.circleRadiusPct.coerceIn(0.20f, 0.96f)).coerceAtLeast(2f)
                            val rot = (targetShapeGeom?.rotationDeg ?: 0f) + card.rotationDeg
                            val typeface = remember(card.fontKey, card.isBold, card.isItalic, importedFonts) {
                                TextCardPngExporter.resolveAndroidTypeface(context, card, importedFonts)
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
                                    this.typeface = typeface
                                    textSize = textSizePx
                                    color = fgColor.toArgb()
                                    isUnderlineText = card.isUnderlined
                                    if (card.fontSizeSp > 0f && card.letterSpacingSp != 0f) {
                                        letterSpacing = card.letterSpacingSp / card.fontSizeSp
                                    }
                                    if (card.hasShadow) {
                                        setShadowLayer(
                                            (10f * canonicalScale).coerceAtLeast(0.5f),
                                            0f,
                                            4f * canonicalScale,
                                            android.graphics.Color.argb(145, 0, 0, 0)
                                        )
                                    }
                                }
                                TextCardPngExporter.drawCircularTextOnCanvas(
                                    canvas = drawContext.canvas.nativeCanvas,
                                    text = renderedText,
                                    paint = paint,
                                    cx = baseCx,
                                    cy = baseCy,
                                    radius = radius,
                                    startDeg = card.circleStartDeg,
                                    outward = card.circleOutward,
                                    extraRotationDeg = rot,
                                    fgColor1 = fgColor.toArgb(),
                                    fgColor2 = gradFg?.copy(alpha = alphaClamped)?.toArgb(),
                                    gradientAngleDeg = card.effectiveTextGradientAngleDeg
                                )
                            }
                        } else {
                            val textShadow = if (card.hasShadow) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    offset = Offset(0f, 4f * canonicalScale),
                                    blurRadius = (10f * canonicalScale).coerceAtLeast(0.5f)
                                )
                            } else {
                                null
                            }
                            val textPad = (card.textPaddingDp.coerceIn(0f, 64f) * canonicalScale).coerceAtLeast(0f).dp
                            val textModifier = if (targetShapeGeom != null) {
                                val maxWidthDp = with(density) {
                                    (targetShapeGeom.rx * 1.48f).toDp().coerceAtLeast(4.dp)
                                }
                                Modifier
                                    .align(Alignment.Center)
                                    .widthIn(max = maxWidthDp)
                                    .onSizeChanged { textLayoutSize = it }
                                    .graphicsLayer {
                                        translationX = targetShapeGeom.cx - boxW * 0.5f
                                        translationY = targetShapeGeom.cy - boxH * 0.5f
                                        rotationZ = targetShapeGeom.rotationDeg + card.rotationDeg
                                    }
                            } else {
                                val visibleMaxWidth = (this@BoxWithConstraints.maxWidth - visibleBoundsInsetX * 2f - textPad * 2f)
                                    .coerceAtLeast(24.dp)
                                Modifier
                                    .align(placementAlignment)
                                    .padding(horizontal = visibleBoundsInsetX, vertical = visibleBoundsInsetY)
                                    .padding(textPad)
                                    .widthIn(max = visibleMaxWidth)
                                    .onSizeChanged { textLayoutSize = it }
                                    .graphicsLayer {
                                        rotationZ = card.rotationDeg
                                    }
                            }
                            if (hasPerCharScale) {
                                val naturalStyle = if (textBrush != null) {
                                    TextStyle(
                                        brush = textBrush,
                                        fontFamily = fontFamily,
                                        fontSize = baseFontSp,
                                        lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
                                        fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                        fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                        textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                        letterSpacing = baseLetterSpacingSp,
                                        textAlign = textAlignVal,
                                        shadow = textShadow,
                                        fontSynthesis = FontSynthesis.All,
                                        platformStyle = platformTextStyle
                                    )
                                } else {
                                    TextStyle(
                                        color = fgColor,
                                        fontFamily = fontFamily,
                                        fontSize = baseFontSp,
                                        lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified,
                                        fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                        fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                        textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                        letterSpacing = baseLetterSpacingSp,
                                        textAlign = textAlignVal,
                                        shadow = textShadow,
                                        fontSynthesis = FontSynthesis.All,
                                        platformStyle = platformTextStyle
                                    )
                                }
                                BasicText(
                                    text = annotated,
                                    style = naturalStyle,
                                    modifier = textModifier
                                )
                            } else {
                                Text(
                                    text = annotated,
                                    color = if (textBrush != null) Color.Unspecified else fgColor,
                                    fontFamily = fontFamily,
                                    fontSize = baseFontSp,
                                    lineHeight = baseLineHeightSp,
                                    fontWeight = if (card.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                    fontStyle = if (card.isItalic) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = if (card.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                    letterSpacing = baseLetterSpacingSp,
                                    textAlign = textAlignVal,
                                    style = TextStyle(
                                        brush = textBrush,
                                        shadow = textShadow,
                                        fontSynthesis = FontSynthesis.All,
                                        platformStyle = platformTextStyle,
                                        lineHeightStyle = lineHeightStyle
                                    ),
                                    modifier = textModifier
                                )
                            }
                        }
                    }
                )
                }

                // Extra Text Layers
                card.extraTextLayers.forEachIndexed { idx, layer ->
                    if (layer.text.isNotBlank()) {
                        add(
                            Triple(layer.zOrder, 2000 + idx) {
                                val layerAlpha = layer.alpha.coerceIn(0.15f, 1f)
                                val layerFg = (layer.colorHex.toComposeColorOrNull() ?: Color.White).copy(alpha = layerAlpha)
                                val layerGrad = layer.gradientHex?.toComposeColorOrNull()?.copy(alpha = layerAlpha)
                                val layerCols = layer.patternCols.coerceIn(2, 6)
                                val layerRows = layer.patternRows.coerceIn(2, 6)
                                val layerPatScale = if (layer.patternEnabled) {
                                    (1.35f / max(layerCols, layerRows).toFloat()).coerceIn(0.22f, 0.72f)
                                } else {
                                    1f
                                }
                                val layerFontDp = (layer.fontSizeSp * canonicalScale * layerPatScale).coerceIn(0.6f, 340f)
                                val layerSp = with(density) { layerFontDp.dp.toSp() }
                                val layerLineHeightSp = with(density) { (layerFontDp * layer.lineHeightMultiplier).dp.toSp() }
                                val layerLetterSp = with(density) { (layer.letterSpacingSp * canonicalScale * layerPatScale).dp.toSp() }
                                val layerFamily = resolveCardFontFamilyUncached(layer.fontKey, importedFonts)
                                val targetShapeGeom = if (!layer.patternEnabled) {
                                    layer.textInShapeLayerId?.let { shapeId ->
                                        resolvedShapes.firstOrNull { it.id == shapeId }
                                    }?.let { computeShapeLayerGeometry(boxW, boxH, it) }
                                } else null
                                val layerDisplay = if (layer.isUppercase) layer.text.uppercase() else layer.text
                                val layerAlign = when (layer.textAlign) {
                                    "START" -> TextAlign.Start
                                    "END" -> TextAlign.End
                                    else -> TextAlign.Center
                                }

                                if (layer.patternEnabled) {
                                    val layerShadow = if (layer.hasShadow) {
                                        Shadow(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            offset = Offset(0f, 3f * canonicalScale * layerPatScale),
                                            blurRadius = (8f * canonicalScale * layerPatScale).coerceAtLeast(0.4f)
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
                                    val cellW = boxW / layerCols.toFloat()
                                    val cellH = boxH / layerRows.toFloat()
                                    val maxTileW = with(density) { (cellW * 0.92f).toDp().coerceAtLeast(2.dp) }
                                    val layerStyle = TextStyle(
                                        brush = layerBrush,
                                        shadow = layerShadow,
                                        fontSynthesis = FontSynthesis.All,
                                        platformStyle = platformTextStyle,
                                        lineHeightStyle = lineHeightStyle
                                    )
                                    val patMode = layer.patternStyleEnum
                                    var leaderAssigned = false
                                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                        for (r in -1..layerRows) {
                                            for (c in -1..layerCols) {
                                                if (!shouldRenderPatternCell(r, c, patMode)) continue
                                                val tileSpec = resolvePatternTileSpec(
                                                    r = r,
                                                    c = c,
                                                    cellW = cellW,
                                                    cellH = cellH,
                                                    shiftX = 0f,
                                                    shiftY = 0f,
                                                    mode = patMode,
                                                    legacyStagger = layer.patternStagger,
                                                    baseRotationDeg = layer.rotationDeg,
                                                    shapeCount = 1
                                                )
                                                val cy = tileSpec.centerY
                                                val cx = tileSpec.centerX
                                                if (cy + cellH * 0.6f < 0f || cy - cellH * 0.6f > boxH) continue
                                                if (cx + cellW * 0.6f < 0f || cx - cellW * 0.6f > boxW) continue
                                                val isLeader = !leaderAssigned
                                                leaderAssigned = true
                                                Text(
                                                    text = layerDisplay,
                                                    color = if (layerBrush != null) Color.Unspecified else layerFg,
                                                    fontFamily = layerFamily,
                                                    fontSize = layerSp,
                                                    lineHeight = layerLineHeightSp,
                                                    fontWeight = if (layer.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                                    fontStyle = if (layer.isItalic) FontStyle.Italic else FontStyle.Normal,
                                                    textDecoration = if (layer.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                                    letterSpacing = layerLetterSp,
                                                    textAlign = layerAlign,
                                                    style = layerStyle,
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .widthIn(max = maxTileW)
                                                        .then(
                                                            if (isLeader) Modifier.onSizeChanged { layerSize = it }
                                                            else Modifier
                                                        )
                                                        .graphicsLayer {
                                                            translationX = cx - boxW * 0.5f
                                                            translationY = cy - boxH * 0.5f
                                                            rotationZ = tileSpec.rotationDeg
                                                            scaleX = tileSpec.scaleFactor
                                                            scaleY = tileSpec.scaleFactor
                                                        }
                                                )
                                            }
                                        }
                                    }
                                } else if (layer.textOnCircle) {
                                    val baseCx = targetShapeGeom?.cx ?: (boxW * (0.5f + layer.offsetX.coerceIn(-0.48f, 0.48f)))
                                    val baseCy = targetShapeGeom?.cy ?: (boxH * (0.5f + layer.offsetY.coerceIn(-0.48f, 0.48f)))
                                    val textSizePx = with(density) { layerFontDp.dp.toPx() }
                                    val rawMaxR = targetShapeGeom?.let { min(it.rx, it.ry) } ?: (min(boxW, boxH) * 0.5f)
                                    val insetR = if (targetShapeGeom == null) {
                                        if (layer.circleOutward) {
                                            (textSizePx * 0.95f).coerceAtMost(rawMaxR * 0.48f)
                                        } else {
                                            (textSizePx * 0.12f).coerceAtMost(rawMaxR * 0.16f)
                                        }
                                    } else {
                                        0f
                                    }
                                    val effectiveMaxR = (rawMaxR - insetR).coerceAtLeast(rawMaxR * 0.42f)
                                    val radius = (effectiveMaxR * layer.circleRadiusPct.coerceIn(0.20f, 0.96f)).coerceAtLeast(2f)
                                    val rot = (targetShapeGeom?.rotationDeg ?: 0f) + layer.rotationDeg
                                    val typeface = remember(layer.id, layer.fontKey, layer.isBold, layer.isItalic, importedFonts) {
                                        val base = TextCardPngExporter.resolveTypefaceByKey(context, layer.fontKey, importedFonts)
                                        val style = when {
                                            layer.isBold && layer.isItalic -> android.graphics.Typeface.BOLD_ITALIC
                                            layer.isBold -> android.graphics.Typeface.BOLD
                                            layer.isItalic -> android.graphics.Typeface.ITALIC
                                            else -> android.graphics.Typeface.NORMAL
                                        }
                                        android.graphics.Typeface.create(base, style)
                                    }
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.DITHER_FLAG).apply {
                                            this.typeface = typeface
                                            textSize = textSizePx
                                            color = layerFg.toArgb()
                                            isUnderlineText = layer.isUnderlined
                                            if (layer.fontSizeSp > 0f && layer.letterSpacingSp != 0f) {
                                                letterSpacing = layer.letterSpacingSp / layer.fontSizeSp
                                            }
                                            if (layer.hasShadow) {
                                                setShadowLayer(
                                                    (8f * canonicalScale).coerceAtLeast(0.4f),
                                                    0f,
                                                    4f * canonicalScale,
                                                    android.graphics.Color.argb(145, 0, 0, 0)
                                                )
                                            }
                                        }
                                        TextCardPngExporter.drawCircularTextOnCanvas(
                                            canvas = drawContext.canvas.nativeCanvas,
                                            text = layerDisplay,
                                            paint = paint,
                                            cx = baseCx,
                                            cy = baseCy,
                                            radius = radius,
                                            startDeg = layer.circleStartDeg,
                                            outward = layer.circleOutward,
                                            extraRotationDeg = rot,
                                            fgColor1 = layerFg.toArgb(),
                                            fgColor2 = layerGrad?.toArgb(),
                                            gradientAngleDeg = layer.gradientAngleDeg
                                        )
                                    }
                                } else {
                                    val layerShadow = if (layer.hasShadow) {
                                        Shadow(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            offset = Offset(0f, 4f * canonicalScale),
                                            blurRadius = (8f * canonicalScale).coerceAtLeast(0.4f)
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
                                    val layerMod = if (targetShapeGeom != null) {
                                        val maxWidthDp = with(density) {
                                            (targetShapeGeom.rx * 1.48f).toDp().coerceAtLeast(4.dp)
                                        }
                                        Modifier
                                            .align(Alignment.Center)
                                            .widthIn(max = maxWidthDp)
                                            .onSizeChanged { layerSize = it }
                                            .graphicsLayer {
                                                translationX = targetShapeGeom.cx - boxW * 0.5f
                                                translationY = targetShapeGeom.cy - boxH * 0.5f
                                                rotationZ = targetShapeGeom.rotationDeg + layer.rotationDeg
                                            }
                                    } else {
                                        Modifier
                                            .align(Alignment.Center)
                                            .onSizeChanged { layerSize = it }
                                            .graphicsLayer {
                                                translationX = layer.offsetX.coerceIn(-0.48f, 0.48f) * boxW
                                                translationY = layer.offsetY.coerceIn(-0.48f, 0.48f) * boxH
                                                rotationZ = layer.rotationDeg
                                            }
                                    }
                                    Text(
                                        text = layerDisplay,
                                        color = if (layerBrush != null) Color.Unspecified else layerFg,
                                        fontFamily = layerFamily,
                                        fontSize = layerSp,
                                        lineHeight = layerLineHeightSp,
                                        fontWeight = if (layer.isBold) FontWeight.ExtraBold else FontWeight.Normal,
                                        fontStyle = if (layer.isItalic) FontStyle.Italic else FontStyle.Normal,
                                        textDecoration = if (layer.isUnderlined) TextDecoration.Underline else TextDecoration.None,
                                        letterSpacing = layerLetterSp,
                                        textAlign = layerAlign,
                                        style = TextStyle(
                                            brush = layerBrush,
                                            shadow = layerShadow,
                                            fontSynthesis = FontSynthesis.All,
                                            platformStyle = platformTextStyle,
                                            lineHeightStyle = lineHeightStyle
                                        ),
                                        modifier = layerMod
                                    )
                                }
                            }
                        )
                    }
                }
            }
            renderItems
                .sortedWith(compareBy<Triple<Int, Int, @Composable () -> Unit>> { it.first }.thenBy { it.second })
                .forEach { (_, _, drawComposable) ->
                    drawComposable()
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
    allowFormatSelection: Boolean = true,
    enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    referenceStacks: List<ReferenceStackWorkspace> = emptyList(),
    boards: List<BoardWorkspace> = emptyList(),
    onImportFontClick: () -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit,
    onImportBackgroundImage: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onImportBackgroundFromFile: suspend (String) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
    onExportPng: (TextCardItem) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TextCardItem) -> Unit
) {
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()
    var selectedAspectRatio by remember(initialCard, cardAspectRatio) {
        mutableFloatStateOf(cardAspectRatio.coerceIn(0.45f, 2.2f))
    }

    var textFieldValue by remember(initialCard) {
        val init = initialCard?.text ?: ""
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
    var primaryTextZOrder by remember(initialCard) { mutableIntStateOf(initialCard?.primaryTextZOrder ?: 10) }
    var primaryTextInShapeLayerId by remember(initialCard) { mutableStateOf(initialCard?.textInShapeLayerId) }
    var primaryTextOnCircle by remember(initialCard) { mutableStateOf(initialCard?.textOnCircle ?: false) }
    var primaryCircleRadiusPct by remember(initialCard) { mutableFloatStateOf(initialCard?.circleRadiusPct ?: 0.62f) }
    var primaryCircleStartDeg by remember(initialCard) { mutableFloatStateOf(initialCard?.circleStartDeg ?: -90f) }
    var primaryCircleOutward by remember(initialCard) { mutableStateOf(initialCard?.circleOutward ?: true) }
    var patternEnabled by remember(initialCard) { mutableStateOf(initialCard?.patternEnabled ?: false) }
    var patternCols by remember(initialCard) { mutableIntStateOf(initialCard?.patternCols ?: 3) }
    var patternRows by remember(initialCard) { mutableIntStateOf(initialCard?.patternRows ?: 3) }
    var patternStagger by remember(initialCard) { mutableStateOf(initialCard?.patternStagger ?: false) }
    var patternMode by remember(initialCard) {
        mutableStateOf(initialCard?.patternStyleEnum ?: PatternStyleMode.GRID)
    }
    // -1 = primary text layer; 0..lastIndex = extra text layer
    var activeTextLayerIdx by remember(initialCard) { mutableIntStateOf(-1) }

    var activeTab by remember { mutableStateOf(EditorPanelTab.TEXT) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showSpanFontPicker by remember { mutableStateOf(false) }
    var pendingDeleteLayerAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    pendingDeleteLayerAction?.let { action ->
        ConfirmDeleteDialog(
            onConfirm = {
                action()
                pendingDeleteLayerAction = null
            },
            onDismiss = { pendingDeleteLayerAction = null }
        )
    }
    var showExtraLayerFontPicker by remember { mutableStateOf(false) }
    var showStudioBgPicker by remember { mutableStateOf(false) }
    var customColorMode by remember { mutableStateOf<String?>(null) }
    var showInlineQuickEdit by remember { mutableStateOf(false) }
    var showFullscreenPreview by remember { mutableStateOf(false) }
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
    val activeExtraLayerId = activeExtraLayer?.id
    var extraTextFieldValue by remember(initialCard, activeExtraLayerId) {
        val init = activeExtraLayer?.text.orEmpty()
        mutableStateOf(TextFieldValue(text = init, selection = TextRange(init.length)))
    }
    LaunchedEffect(activeExtraLayerId, activeExtraLayer?.text) {
        val targetText = activeExtraLayer?.text.orEmpty()
        if (extraTextFieldValue.text != targetText) {
            extraTextFieldValue = TextFieldValue(
                text = targetText,
                selection = TextRange(targetText.length)
            )
        }
    }

    fun updateActiveExtraLayer(transform: (TextCardTextLayer) -> TextCardTextLayer) {
        if (safeExtraLayerIdx < 0) return
        extraTextLayers = extraTextLayers.mapIndexed { idx, layer ->
            if (idx == safeExtraLayerIdx) transform(layer) else layer
        }
    }

    fun buildSortedLayerEntries(): List<StackLayerEntry> {
        val list = mutableListOf<StackLayerEntry>()
        list += StackLayerEntry(
            key = StackLayerKey.PrimaryText,
            label = strings.primaryTextLayerLabel,
            zOrder = primaryTextZOrder,
            isSelected = (activeTab == EditorPanelTab.TEXT || activeTab == EditorPanelTab.STYLE || activeTab == EditorPanelTab.COLOR) && safeExtraLayerIdx < 0
        )
        extraTextLayers.forEachIndexed { idx, tl ->
            list += StackLayerEntry(
                key = StackLayerKey.ExtraText(idx),
                label = "${strings.extraTextLayerPrefix} ${idx + 1}: ${tl.text.take(10).ifBlank { "…" }}",
                zOrder = tl.zOrder,
                isSelected = (activeTab == EditorPanelTab.TEXT || activeTab == EditorPanelTab.STYLE || activeTab == EditorPanelTab.COLOR) && safeExtraLayerIdx == idx
            )
        }
        shapeLayers.forEachIndexed { idx, sl ->
            if (sl.shapeTypeEnum != TextCardShapeType.NONE) {
                list += StackLayerEntry(
                    key = StackLayerKey.Shape(idx),
                    label = "${strings.shapeLayerPrefix} ${idx + 1} · ${sl.shapeTypeEnum.localizedLabel(strings)}",
                    zOrder = sl.zOrder,
                    isSelected = activeTab == EditorPanelTab.SHAPE && safeShapeLayerIdx == idx
                )
            }
        }
        // Highest zOrder on top (frontmost)
        return list.sortedWith(
            compareByDescending<StackLayerEntry> { it.zOrder }
                .thenBy {
                    when (it.key) {
                        is StackLayerKey.ExtraText -> 0
                        StackLayerKey.PrimaryText -> 1
                        is StackLayerKey.Shape -> 2
                    }
                }
        )
    }

    fun applyNormalizedLayerOrder(frontToBack: List<StackLayerEntry>) {
        val total = frontToBack.size
        var nextPrimaryZ = primaryTextZOrder
        val nextExtra = extraTextLayers.toMutableList()
        val nextShapes = shapeLayers.toMutableList()
        frontToBack.forEachIndexed { pos, entry ->
            val assignedZ = (total - pos) * 10
            when (val k = entry.key) {
                StackLayerKey.PrimaryText -> nextPrimaryZ = assignedZ
                is StackLayerKey.ExtraText -> {
                    nextExtra.getOrNull(k.idx)?.let { nextExtra[k.idx] = it.copy(zOrder = assignedZ) }
                }
                is StackLayerKey.Shape -> {
                    nextShapes.getOrNull(k.idx)?.let { nextShapes[k.idx] = it.copy(zOrder = assignedZ) }
                }
            }
        }
        primaryTextZOrder = nextPrimaryZ
        extraTextLayers = nextExtra
        shapeLayers = nextShapes
    }

    fun moveLayerStep(key: StackLayerKey, deltaFrontToBack: Int) {
        val sorted = buildSortedLayerEntries().toMutableList()
        val curIdx = sorted.indexOfFirst { it.key == key }
        if (curIdx < 0) return
        val targetIdx = (curIdx + deltaFrontToBack).coerceIn(0, sorted.lastIndex)
        if (targetIdx == curIdx) return
        val item = sorted.removeAt(curIdx)
        sorted.add(targetIdx, item)
        applyNormalizedLayerOrder(sorted)
    }

    fun moveLayerToFront(key: StackLayerKey) {
        val sorted = buildSortedLayerEntries().toMutableList()
        val curIdx = sorted.indexOfFirst { it.key == key }
        if (curIdx <= 0) return
        val item = sorted.removeAt(curIdx)
        sorted.add(0, item)
        applyNormalizedLayerOrder(sorted)
    }

    fun selectStackLayer(key: StackLayerKey) {
        when (key) {
            StackLayerKey.PrimaryText -> {
                activeTextLayerIdx = -1
                if (activeTab == EditorPanelTab.SHAPE) activeTab = EditorPanelTab.STYLE
            }
            is StackLayerKey.ExtraText -> {
                activeTextLayerIdx = key.idx
                if (activeTab == EditorPanelTab.SHAPE) activeTab = EditorPanelTab.STYLE
            }
            is StackLayerKey.Shape -> {
                selectedShapeLayerIdx = key.idx
                activeTab = EditorPanelTab.SHAPE
            }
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
            val dim = if (isValidPixelGridCode(bgPixelDim)) bgPixelDim else 4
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
        text = text,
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
        primaryTextZOrder = primaryTextZOrder,
        textInShapeLayerId = primaryTextInShapeLayerId,
        textOnCircle = primaryTextOnCircle,
        circleRadiusPct = primaryCircleRadiusPct,
        circleStartDeg = primaryCircleStartDeg,
        circleOutward = primaryCircleOutward,
        patternEnabled = patternEnabled,
        patternCols = patternCols,
        patternRows = patternRows,
        patternStagger = (patternMode == PatternStyleMode.BRICK),
        patternMode = patternMode.name,
        aspectRatio = selectedAspectRatio,
        updatedAtMillis = System.currentTimeMillis()
    )

    val handleTopCloseClick: () -> Unit = {
        onSave(draft)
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
            onFontImported = { fontKey = it },
            onImportFontClick = onImportFontClick,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onDismiss = { showFontPicker = false }
        )
    }

    if (showSpanFontPicker && hasRangeSelection) {
        val currentSpanFont = perCharFontKeys.getOrNull(safeStart!!)?.takeIf { it.isNotBlank() } ?: fontKey
        val applySpanFont: (String) -> Unit = { chosenKey ->
            val list = MutableList(text.length) { idx -> perCharFontKeys.getOrNull(idx) ?: "" }
            for (idx in safeStart..safeEnd!!) {
                if (idx in list.indices) list[idx] = chosenKey
            }
            perCharFontKeys = list
        }
        FontPickerDialog(
            selectedFontKey = currentSpanFont,
            previewText = text.substring(safeStart, safeEnd!! + 1).ifBlank { "Wiggle" },
            importedFonts = importedFonts,
            onSelectFont = { chosenKey ->
                applySpanFont(chosenKey)
                showSpanFontPicker = false
            },
            onFontImported = applySpanFont,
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
            onFontImported = { chosenKey ->
                updateActiveExtraLayer { it.copy(fontKey = chosenKey) }
            },
            onImportFontClick = onImportFontClick,
            onImportGoogleFont = onImportGoogleFont,
            onDeleteImportedFont = onDeleteImportedFont,
            onDismiss = { showExtraLayerFontPicker = false }
        )
    }

    if (showStudioBgPicker) {
        StudioBackgroundPickerDialog(
            referenceStacks = referenceStacks,
            boards = boards,
            onPickPath = { chosenPath ->
                showStudioBgPicker = false
                scope.launch {
                    onImportBackgroundFromFile(chosenPath).onSuccess { savedPath ->
                        bgImagePath = savedPath
                    }
                }
            },
            onDismiss = { showStudioBgPicker = false }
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
                .aspectRatio(
                    ratio = selectedAspectRatio,
                    matchHeightConstraintsFirst = selectedAspectRatio < 1f
                )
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
                                            pendingDeleteLayerAction = {
                                                extraTextLayers = extraTextLayers.filterIndexed { i, _ -> i != idx }
                                                if (activeTextLayerIdx >= extraTextLayers.size) {
                                                    activeTextLayerIdx = extraTextLayers.size - 1
                                                }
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
                                        text = "",
                                        fontKey = fontKey,
                                        colorHex = textColorHex,
                                        offsetY = if (extraTextLayers.isEmpty()) 0.28f else -0.28f,
                                        zOrder = 20 + extraTextLayers.size * 5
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
                            value = extraTextFieldValue,
                            onValueChange = { nextVal ->
                                if (nextVal.text.length <= 160) {
                                    extraTextFieldValue = nextVal
                                    if (nextVal.text != activeExtraLayer.text) {
                                        updateActiveExtraLayer { it.copy(text = nextVal.text) }
                                    }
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
                    if (allowFormatSelection) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.textCardFormatLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val activePreset = TextCardFormatPreset.fromAspectRatio(selectedAspectRatio)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextCardFormatPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = activePreset == preset,
                                        onClick = { selectedAspectRatio = preset.aspectRatio },
                                        label = { Text(preset.ratioLabel, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("format_preset_${preset.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (activeExtraLayer != null) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                value = activeExtraLayer.fontSizeSp.coerceIn(8f, 200f),
                                onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(fontSizeSp = v) } },
                                valueRange = 8f..200f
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

                        InteractiveLayerStackPanel(
                            title = strings.interactiveLayersLabel,
                            layers = buildSortedLayerEntries(),
                            onSelect = ::selectStackLayer,
                            onMoveUp = { key -> moveLayerStep(key, -1) },
                            onMoveDown = { key -> moveLayerStep(key, +1) },
                            onBringToFront = ::moveLayerToFront
                        )

                        val availableShapesForExtra = activeStoredShapeLayers
                        if (availableShapesForExtra.isNotEmpty()) {
                            Text(
                                text = strings.textInShapeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = activeExtraLayer.textInShapeLayerId == null,
                                    onClick = { updateActiveExtraLayer { l -> l.copy(textInShapeLayerId = null) } },
                                    label = { Text(strings.textInShapeNone, maxLines = 1, softWrap = false) }
                                )
                                availableShapesForExtra.forEachIndexed { idx, sLayer ->
                                    FilterChip(
                                        selected = activeExtraLayer.textInShapeLayerId == sLayer.id,
                                        onClick = { updateActiveExtraLayer { l -> l.copy(textInShapeLayerId = sLayer.id) } },
                                        label = {
                                            Text(
                                                "${strings.shapeLayerPrefix} ${idx + 1} · ${sLayer.shapeTypeEnum.localizedLabel(strings)}",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.textOnCircleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = activeExtraLayer.textOnCircle,
                                onCheckedChange = { checked ->
                                    updateActiveExtraLayer { l -> l.copy(textOnCircle = checked) }
                                }
                            )
                        }
                        if (activeExtraLayer.textOnCircle) {
                            CompactSliderRow(strings.circleRadiusLabel, "${(activeExtraLayer.circleRadiusPct * 100).roundToInt()}%") {
                                Slider(
                                    value = activeExtraLayer.circleRadiusPct.coerceIn(0.20f, 0.96f),
                                    onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(circleRadiusPct = v) } },
                                    valueRange = 0.20f..0.96f
                                )
                            }
                            CompactSliderRow(strings.circleStartAngleLabel, "${activeExtraLayer.circleStartDeg.roundToInt()}°") {
                                Slider(
                                    value = activeExtraLayer.circleStartDeg.coerceIn(-180f, 180f),
                                    onValueChange = { v -> updateActiveExtraLayer { l -> l.copy(circleStartDeg = v) } },
                                    valueRange = -180f..180f
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.circleOutwardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = activeExtraLayer.circleOutward,
                                    onCheckedChange = { checked ->
                                        updateActiveExtraLayer { l -> l.copy(circleOutward = checked) }
                                    }
                                )
                            }
                        }

                        PatternGridControlsCard(
                            enabled = activeExtraLayer.patternEnabled,
                            cols = activeExtraLayer.patternCols,
                            rows = activeExtraLayer.patternRows,
                            patternMode = activeExtraLayer.patternStyleEnum,
                            onEnabledChange = { v -> updateActiveExtraLayer { l -> l.copy(patternEnabled = v) } },
                            onColsChange = { c -> updateActiveExtraLayer { l -> l.copy(patternCols = c) } },
                            onRowsChange = { r -> updateActiveExtraLayer { l -> l.copy(patternRows = r) } },
                            onPatternModeChange = { m ->
                                updateActiveExtraLayer { l ->
                                    l.copy(
                                        patternMode = m.name,
                                        patternStagger = (m == PatternStyleMode.BRICK)
                                    )
                                }
                            }
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FormatToggleBtn(
                                selected = isBold,
                                onClick = {
                                    isBold = !isBold
                                    if (perCharBold.isNotEmpty()) {
                                        perCharBold = emptyList()
                                    }
                                },
                                icon = Icons.Rounded.FormatBold,
                                description = strings.boldLabel
                            )
                            FormatToggleBtn(
                                selected = isItalic,
                                onClick = {
                                    isItalic = !isItalic
                                    if (perCharItalic.isNotEmpty()) {
                                        perCharItalic = emptyList()
                                    }
                                },
                                icon = Icons.Rounded.FormatItalic,
                                description = strings.italicLabel
                            )
                            FormatToggleBtn(
                                selected = isUnderlined,
                                onClick = {
                                    isUnderlined = !isUnderlined
                                    if (perCharUnderlined.isNotEmpty()) {
                                        perCharUnderlined = emptyList()
                                    }
                                },
                                icon = Icons.Rounded.FormatUnderlined,
                                description = strings.underlineLabel
                            )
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
                                value = fontSizeSp.coerceIn(8f, 200f),
                                onValueChange = { fontSizeSp = it },
                                valueRange = 8f..200f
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

                        InteractiveLayerStackPanel(
                            title = strings.interactiveLayersLabel,
                            layers = buildSortedLayerEntries(),
                            onSelect = ::selectStackLayer,
                            onMoveUp = { key -> moveLayerStep(key, -1) },
                            onMoveDown = { key -> moveLayerStep(key, +1) },
                            onBringToFront = ::moveLayerToFront
                        )

                        val availableShapesForPrimary = activeStoredShapeLayers
                        if (availableShapesForPrimary.isNotEmpty()) {
                            Text(
                                text = strings.textInShapeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = primaryTextInShapeLayerId == null,
                                    onClick = { primaryTextInShapeLayerId = null },
                                    label = { Text(strings.textInShapeNone, maxLines = 1, softWrap = false) }
                                )
                                availableShapesForPrimary.forEachIndexed { idx, sLayer ->
                                    FilterChip(
                                        selected = primaryTextInShapeLayerId == sLayer.id,
                                        onClick = { primaryTextInShapeLayerId = sLayer.id },
                                        label = {
                                            Text(
                                                "${strings.shapeLayerPrefix} ${idx + 1} · ${sLayer.shapeTypeEnum.localizedLabel(strings)}",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.textOnCircleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = primaryTextOnCircle,
                                onCheckedChange = { primaryTextOnCircle = it }
                            )
                        }
                        if (primaryTextOnCircle) {
                            CompactSliderRow(strings.circleRadiusLabel, "${(primaryCircleRadiusPct * 100).roundToInt()}%") {
                                Slider(
                                    value = primaryCircleRadiusPct.coerceIn(0.20f, 0.96f),
                                    onValueChange = { primaryCircleRadiusPct = it },
                                    valueRange = 0.20f..0.96f
                                )
                            }
                            CompactSliderRow(strings.circleStartAngleLabel, "${primaryCircleStartDeg.roundToInt()}°") {
                                Slider(
                                    value = primaryCircleStartDeg.coerceIn(-180f, 180f),
                                    onValueChange = { primaryCircleStartDeg = it },
                                    valueRange = -180f..180f
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.circleOutwardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = primaryCircleOutward,
                                    onCheckedChange = { primaryCircleOutward = it }
                                )
                            }
                        }

                        PatternGridControlsCard(
                            enabled = patternEnabled,
                            cols = patternCols,
                            rows = patternRows,
                            patternMode = patternMode,
                            onEnabledChange = { patternEnabled = it },
                            onColsChange = { patternCols = it },
                            onRowsChange = { patternRows = it },
                            onPatternModeChange = { m ->
                                patternMode = m
                                patternStagger = (m == PatternStyleMode.BRICK)
                            }
                        )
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
                    val hasStudioImages = referenceStacks.any { it.cards.isNotEmpty() } || boards.any { it.items.isNotEmpty() }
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
                        if (hasStudioImages) {
                            OutlinedButton(
                                onClick = { showStudioBgPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.pickFromStudioLabel, maxLines = 1, softWrap = false)
                            }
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
                        val pixelDimsChoices = remember(enabledPixelDims, bgPixelDim) {
                            buildList {
                                addAll(enabledPixelDims.filter(::isValidPixelGridCode))
                                if (isValidPixelGridCode(bgPixelDim) && bgPixelDim !in this) {
                                    add(bgPixelDim)
                                }
                            }.distinct().ifEmpty { DEFAULT_PIXEL_DIMS }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val opts = listOf(0 to strings.pixelOffLabel) +
                                pixelDimsChoices.map { dim -> dim to formatPixelGridLabel(dim) }
                            opts.forEach { (dim, label) ->
                                FilterChip(
                                    selected = bgPixelDim == dim,
                                    onClick = {
                                        bgPixelDim = dim
                                        if (isValidPixelGridCode(dim)) bgBlurRadius = 0f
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
                        shapeLayers.forEachIndexed { idx, sLayer ->
                            FilterChip(
                                selected = safeShapeLayerIdx == idx,
                                onClick = { selectedShapeLayerIdx = idx },
                                label = { Text("${strings.shapeLayerPrefix} ${idx + 1}", maxLines = 1, softWrap = false) },
                                trailingIcon = if (shapeLayers.size > 1) {
                                    {
                                        IconButton(
                                            onClick = {
                                                val removedId = sLayer.id
                                                pendingDeleteLayerAction = {
                                                    shapeLayers = shapeLayers.filterIndexed { i, _ -> i != idx }
                                                    if (primaryTextInShapeLayerId == removedId) {
                                                        primaryTextInShapeLayerId = null
                                                    }
                                                    extraTextLayers = extraTextLayers.map { tl ->
                                                        if (tl.textInShapeLayerId == removedId) tl.copy(textInShapeLayerId = null) else tl
                                                    }
                                                    selectedShapeLayerIdx = selectedShapeLayerIdx.coerceIn(0, (shapeLayers.size - 1).coerceAtLeast(0))
                                                }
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
                                    val maxZ = shapeLayers.maxOfOrNull { it.zOrder } ?: 0
                                    val nextLayer = TextCardShapeLayer(
                                        id = "shape_${System.currentTimeMillis()}_${shapeLayers.size}",
                                        shapeType = TextCardShapeType.CIRCLE.name,
                                        cornerPct = 0f,
                                        zOrder = maxZ + 2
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
                                onClick = {
                                    updateActiveShape {
                                        it.copy(
                                            shapeType = typeOpt.name,
                                            extraShapeTypes = it.extraShapeTypes.filter { ex ->
                                                ex != typeOpt.name && ex != TextCardShapeType.NONE.name
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }

                    if (currentShape != TextCardShapeType.NONE) {
                        InteractiveLayerStackPanel(
                            title = strings.interactiveLayersLabel,
                            layers = buildSortedLayerEntries(),
                            onSelect = ::selectStackLayer,
                            onMoveUp = { key -> moveLayerStep(key, -1) },
                            onMoveDown = { key -> moveLayerStep(key, +1) },
                            onBringToFront = ::moveLayerToFront
                        )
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

                        PatternGridControlsCard(
                            enabled = activeShape.patternEnabled,
                            cols = activeShape.patternCols,
                            rows = activeShape.patternRows,
                            patternMode = activeShape.patternStyleEnum,
                            primaryShapeType = currentShape,
                            selectedExtraShapes = activeShape.extraShapeTypes,
                            onEnabledChange = { v -> updateActiveShape { s -> s.copy(patternEnabled = v) } },
                            onColsChange = { c -> updateActiveShape { s -> s.copy(patternCols = c) } },
                            onRowsChange = { r -> updateActiveShape { s -> s.copy(patternRows = r) } },
                            onPatternModeChange = { m ->
                                updateActiveShape { s ->
                                    s.copy(
                                        patternMode = m.name,
                                        patternStagger = (m == PatternStyleMode.BRICK)
                                    )
                                }
                            },
                            onToggleExtraShape = { extraOpt ->
                                updateActiveShape { s ->
                                    val cleanExtras = s.extraShapeTypes.filter {
                                        it != TextCardShapeType.NONE.name && it != s.shapeType
                                    }
                                    val updatedExtras = if (extraOpt.name in cleanExtras) {
                                        cleanExtras - extraOpt.name
                                    } else {
                                        (cleanExtras + extraOpt.name).take(6)
                                    }
                                    s.copy(extraShapeTypes = updatedExtras)
                                }
                            }
                        )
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
                enabled = true,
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
                                        onClick = { showFullscreenPreview = true },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("editor_fullscreen_preview_button")
                                    ) {
                                        Icon(Icons.Rounded.Fullscreen, contentDescription = strings.previewFullscreenDesc, modifier = Modifier.size(20.dp))
                                    }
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
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("editor_close_save_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.saveBtn, modifier = Modifier.size(20.dp))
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
                                        val maxBoxW = minOf(maxWidth, if (selectedAspectRatio > 1.2f) 320.dp else 240.dp)
                                        val maxBoxH = minOf(maxHeight, 240.dp)
                                        val containerRatio = if (maxBoxH.value > 0f) maxBoxW.value / maxBoxH.value else 1f
                                        val (fitW, fitH) = if (containerRatio > selectedAspectRatio) {
                                            (maxBoxH * selectedAspectRatio) to maxBoxH
                                        } else {
                                            maxBoxW to (maxBoxW / selectedAspectRatio)
                                        }
                                        PreviewSurface(previewModifier = Modifier.size(width = fitW, height = fitH))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = showInlineQuickEdit,
                                            onClick = { showInlineQuickEdit = !showInlineQuickEdit },
                                            label = { Text(strings.inlineEditBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                        )
                                        if (allowFormatSelection) {
                                            val curPreset = TextCardFormatPreset.fromAspectRatio(selectedAspectRatio)
                                            FilterChip(
                                                selected = activeTab == EditorPanelTab.STYLE,
                                                onClick = {
                                                    val nextIdx = (TextCardFormatPreset.entries.indexOf(curPreset) + 1) % TextCardFormatPreset.entries.size
                                                    selectedAspectRatio = TextCardFormatPreset.entries[nextIdx].aspectRatio
                                                },
                                                label = { Text(curPreset.ratioLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                            )
                                        }
                                    }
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
                                            onClick = { showFullscreenPreview = true },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("editor_fullscreen_preview_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Fullscreen,
                                                contentDescription = strings.previewFullscreenDesc,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("editor_close_save_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = strings.saveBtn,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                val maxBoxW = if (selectedAspectRatio > 1.2f) minOf(availableWidth - 28.dp, 310.dp) else previewSide
                                val maxBoxH = if (selectedAspectRatio > 1.2f) maxBoxW / selectedAspectRatio else previewSide
                                val containerRatio = if (maxBoxH.value > 0f) maxBoxW.value / maxBoxH.value else 1f
                                val (fitW, fitH) = if (containerRatio > selectedAspectRatio) {
                                    (maxBoxH * selectedAspectRatio) to maxBoxH
                                } else {
                                    maxBoxW to (maxBoxW / selectedAspectRatio)
                                }
                                PreviewSurface(previewModifier = Modifier.size(width = fitW, height = fitH))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = showInlineQuickEdit,
                                        onClick = { showInlineQuickEdit = !showInlineQuickEdit },
                                        label = { Text(strings.inlineEditBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        },
                                        modifier = Modifier.testTag("preview_inline_edit_chip")
                                    )
                                    if (allowFormatSelection) {
                                        val curPreset = TextCardFormatPreset.fromAspectRatio(selectedAspectRatio)
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                val nextIdx = (TextCardFormatPreset.entries.indexOf(curPreset) + 1) % TextCardFormatPreset.entries.size
                                                selectedAspectRatio = TextCardFormatPreset.entries[nextIdx].aspectRatio
                                            },
                                            label = { Text(curPreset.ratioLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.testTag("preview_cycle_format_chip")
                                        )
                                    }
                                }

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

    if (showFullscreenPreview) {
        StudioOverlayPortal(
            key = "text_card_editor_fullscreen",
            visible = true,
            onDismiss = { showFullscreenPreview = false }
        ) {
            BackHandler { showFullscreenPreview = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val boxMaxW = minOf(maxWidth, 560.dp)
                    val boxMaxH = maxHeight
                    val containerRatio = if (boxMaxH.value > 0f) boxMaxW.value / boxMaxH.value else 1f
                    val (fitW, fitH) = if (containerRatio > selectedAspectRatio) {
                        (boxMaxH * selectedAspectRatio) to boxMaxH
                    } else {
                        boxMaxW to (boxMaxW / selectedAspectRatio)
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.size(width = fitW, height = fitH)
                    ) {
                        StyledTextCardContent(
                            card = draft,
                            importedFonts = importedFonts,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                IconButton(
                    onClick = { showFullscreenPreview = false },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("close_editor_fullscreen_preview_button")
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
    onFontImported: (String) -> Unit = onSelectFont,
    onImportFontClick: () -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onDeleteImportedFont: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var showGoogleFontsBrowser by remember { mutableStateOf(false) }

    val pickerEntries = buildList {
        importedFonts.forEach { custom ->
            add(
                PickerFontEntry(
                    key = custom.fontKey,
                    displayName = custom.displayName,
                    fontFamily = resolveCardFontFamily(custom.fontKey, importedFonts),
                    isImported = true,
                    deleteId = custom.id
                )
            )
        }
        StudioFontOption.entries.forEach { option ->
            add(
                PickerFontEntry(
                    key = option.name,
                    displayName = option.displayName,
                    fontFamily = option.fontFamily,
                    isImported = false,
                    deleteId = null
                )
            )
        }
    }

    AdaptiveFontPickerOverlay(
        overlayKey = "texto_font_picker",
        title = strings.typographiesTitle,
        selectedFontKey = selectedFontKey,
        previewText = previewText,
        entries = pickerEntries,
        onSelectFont = onSelectFont,
        onOpenGoogleFonts = { showGoogleFontsBrowser = true },
        onImportLocalFont = onImportFontClick,
        onDeleteImportedFont = onDeleteImportedFont,
        onDismiss = onDismiss
    )

    if (showGoogleFontsBrowser) {
        GoogleFontsBrowserDialog(
            importedFonts = importedFonts,
            onDownloadFamily = onImportGoogleFont,
            onFontReady = { item ->
                onFontImported(item.fontKey)
            },
            onDismiss = { showGoogleFontsBrowser = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleFontsBrowserDialog(
    importedFonts: List<ImportedFontItem>,
    onDownloadFamily: suspend (String) -> Result<ImportedFontItem>,
    onFontReady: (ImportedFontItem) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val latestOnDownloadFamily by rememberUpdatedState(onDownloadFamily)
    val latestOnFontReady by rememberUpdatedState(onFontReady)
    val latestImportedFonts by rememberUpdatedState(importedFonts)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(GoogleFontsImporter.GOOGLE_FONTS_HOME_URL) }
    var canGoBack by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var pageLoadFailed by remember { mutableStateOf(false) }
    var detectedFamily by remember { mutableStateOf<String?>(null) }
    var lastSpecimenFamily by remember { mutableStateOf<String?>(null) }
    var downloadingFamily by remember { mutableStateOf<String?>(null) }
    var lastImportedFamily by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val triggerImport: (String) -> Unit = remember(scope) {
        { rawFamily ->
            val family = rawFamily.trim()
            if (family.isNotEmpty() && downloadingFamily == null) {
                val existing = latestImportedFonts.firstOrNull {
                    it.displayName.equals(family, ignoreCase = true)
                }
                if (existing != null) {
                    errorMsg = null
                    lastImportedFamily = existing.displayName
                    latestOnFontReady(existing)
                } else {
                    downloadingFamily = family
                    errorMsg = null
                    scope.launch {
                        latestOnDownloadFamily(family)
                            .onSuccess { imported ->
                                lastImportedFamily = imported.displayName
                                latestOnFontReady(imported)
                            }
                            .onFailure { errorMsg = it.localizedMessage ?: "Error" }
                        downloadingFamily = null
                    }
                }
            }
        }
    }

    val openExternalHttps: (String) -> Unit = remember(context) {
        { url ->
            if (url.startsWith("https://", ignoreCase = true)) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    val syncUrlState: (WebView?, String?) -> Unit = remember {
        { view, url ->
            val effectiveUrl = url?.takeIf { it.isNotBlank() } ?: view?.url.orEmpty()
            if (effectiveUrl.isNotBlank()) {
                currentUrl = effectiveUrl
                val fromUrl = GoogleFontsImporter.extractFamilyFromGoogleFontsUrl(effectiveUrl)
                val fromTitle = if (fromUrl == null && effectiveUrl.contains("fonts.google.com", ignoreCase = true)) {
                    GoogleFontsImporter.extractFamilyFromPageTitle(view?.title)
                } else {
                    null
                }
                val isSelectionRoute = effectiveUrl.contains("/selection", ignoreCase = true)
                val parsed = fromUrl ?: fromTitle ?: if (isSelectionRoute) lastSpecimenFamily else null
                detectedFamily = parsed
                if (fromUrl != null || fromTitle != null) {
                    lastSpecimenFamily = fromUrl ?: fromTitle
                }
            }
            canGoBack = view?.canGoBack() == true
        }
    }

    // Google Fonts SPA often uses history.replaceState; poll URL/title gently so the active family stays in sync.
    LaunchedEffect(webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        while (true) {
            delay(350L)
            syncUrlState(wv, wv.url)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    val handleBack: () -> Unit = {
        if (downloadingFamily == null) {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }
    }

    StudioOverlayPortal(
        key = "google_fonts_browser",
        visible = true,
        onDismiss = handleBack
    ) {
        BackHandler(enabled = downloadingFamily == null, onBack = handleBack)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("google_fonts_webview_dialog"),
                contentAlignment = Alignment.Center
            ) {
                val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
                val dialogMaxWidth = if (isCompactLandscape) 960.dp else 720.dp

                Surface(
                    shape = RoundedCornerShape(if (isCompactLandscape) 14.dp else 18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = dialogMaxWidth)
                ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Compact Browser Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = if (isCompactLandscape) 2.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack && downloadingFamily == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("google_fonts_web_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cardsPrevDesc,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.googleFontsTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detectedFamily ?: "fonts.google.com",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (detectedFamily != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                pageLoadFailed = false
                                errorMsg = null
                                webViewRef?.reload()
                            },
                            enabled = downloadingFamily == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("google_fonts_web_reload")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.reloadDesc,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { openExternalHttps(currentUrl) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("google_fonts_web_external")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = strings.openInBrowserBtn,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = downloadingFamily == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("google_fonts_web_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeBtn,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (loadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    } else {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }

                    // Embedded Google Fonts Webpage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("google_fonts_webview"),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = false
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.javaScriptCanOpenWindowsAutomatically = false
                                    settings.setSupportMultipleWindows(false)
                                    settings.builtInZoomControls = true
                                    settings.displayZoomControls = false
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress.coerceIn(0, 100)
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            if (GoogleFontsImporter.isDirectDownloadUrl(target)) {
                                                val family = GoogleFontsImporter.extractFamilyFromGoogleFontsUrl(target)
                                                    ?: detectedFamily
                                                    ?: lastSpecimenFamily
                                                if (family != null) {
                                                    post { triggerImport(family) }
                                                    return true
                                                }
                                            }
                                            if (GoogleFontsImporter.isAllowedWebViewUrl(target)) {
                                                return false
                                            }
                                            if (target.startsWith("https://", ignoreCase = true)) {
                                                openExternalHttps(target)
                                            }
                                            return true
                                        }

                                        override fun doUpdateVisitedHistory(
                                            view: WebView?,
                                            url: String?,
                                            isReload: Boolean
                                        ) {
                                            super.doUpdateVisitedHistory(view, url, isReload)
                                            post { syncUrlState(view, url) }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            post {
                                                pageLoadFailed = false
                                                syncUrlState(view, url)
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            super.onReceivedError(view, request, error)
                                            if (request?.isForMainFrame == true) {
                                                post { pageLoadFailed = true }
                                            }
                                        }
                                    }

                                    setDownloadListener { url, _, _, _, _ ->
                                        val family = GoogleFontsImporter.extractFamilyFromGoogleFontsUrl(url)
                                            ?: detectedFamily
                                            ?: lastSpecimenFamily
                                        if (family != null) {
                                            post { triggerImport(family) }
                                        } else {
                                            openExternalHttps(url)
                                        }
                                    }

                                    webViewRef = this
                                    loadUrl(GoogleFontsImporter.GOOGLE_FONTS_HOME_URL)
                                }
                            }
                        )

                        if (pageLoadFailed) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "fonts.google.com",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                pageLoadFailed = false
                                                webViewRef?.loadUrl(currentUrl.ifBlank { GoogleFontsImporter.GOOGLE_FONTS_HOME_URL })
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.retryBtn)
                                        }
                                        OutlinedButton(onClick = { openExternalHttps(currentUrl) }) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.openInBrowserBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Bottom One-Tap Import Bar & Error Banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(
                                horizontal = 12.dp,
                                vertical = if (isCompactLandscape) 6.dp else 8.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (lastImportedFamily != null && errorMsg == null && downloadingFamily == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_fonts_web_imported_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${lastImportedFamily} · ${strings.importedBadge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (errorMsg != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = errorMsg!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { errorMsg = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.closeBtn,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        val activeFamily = detectedFamily
                        val existingMatch = remember(activeFamily, importedFonts) {
                            if (activeFamily == null) null
                            else importedFonts.firstOrNull { it.displayName.equals(activeFamily, ignoreCase = true) }
                        }

                        when {
                            downloadingFamily != null -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "${strings.downloadingLabel} $downloadingFamily",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            activeFamily != null -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FontDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeFamily,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (existingMatch != null) {
                                            Text(
                                                text = strings.importedBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { triggerImport(activeFamily) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("google_fonts_web_import_button")
                                    ) {
                                        Icon(
                                            imageVector = if (existingMatch != null) Icons.Rounded.Check else Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (existingMatch != null) strings.applyBtn else strings.importShortBtn,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "fonts.google.com · ${strings.importShortBtn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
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
                                color = Color(0xFF0E0E11),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(46.dp)
                            ) {
                                val ratio = card.aspectRatio.coerceIn(0.45f, 2.2f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StyledTextCardContent(
                                        card = card,
                                        importedFonts = importedFonts,
                                        modifier = Modifier.aspectRatio(
                                            ratio = ratio,
                                            matchHeightConstraintsFirst = ratio < 1f
                                        )
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.text.ifBlank { strings.blankCardLabel },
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
                        val strokeWidth = when (shapeType) {
                            TextCardShapeType.ASTERISK -> 1.3.dp.toPx()
                            TextCardShapeType.CLOUD -> 1.55.dp.toPx()
                            TextCardShapeType.RING -> 1.5.dp.toPx()
                            else -> 1.9.dp.toPx()
                        }
                        drawPath(
                            path = composePath,
                            color = iconColor,
                            style = Stroke(width = strokeWidth, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        )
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

@Composable
private fun InteractiveLayerStackPanel(
    title: String,
    layers: List<StackLayerEntry>,
    onSelect: (StackLayerKey) -> Unit,
    onMoveUp: (StackLayerKey) -> Unit,
    onMoveDown: (StackLayerKey) -> Unit,
    onBringToFront: (StackLayerKey) -> Unit
) {
    val strings = LocalStudioStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${strings.moveLayerTopDesc} ↑",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            layers.forEachIndexed { idx, entry ->
                val isTop = idx == 0
                val isBottom = idx == layers.lastIndex
                Surface(
                    onClick = { onSelect(entry.key) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (entry.isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = if (entry.isSelected) 1.4.dp else 1.dp,
                        color = if (entry.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(18.dp)
                        )
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (entry.isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isTop && layers.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "TOP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = { onMoveUp(entry.key) },
                            enabled = !isTop,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = strings.layerUpDesc,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onMoveDown(entry.key) },
                            enabled = !isBottom,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = strings.layerDownDesc,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onBringToFront(entry.key) },
                            enabled = !isTop,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerticalAlignTop,
                                contentDescription = strings.moveLayerTopDesc,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBackgroundPickerDialog(
    referenceStacks: List<ReferenceStackWorkspace>,
    boards: List<BoardWorkspace>,
    onPickPath: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val imageEntries = remember(referenceStacks, boards, strings) {
        buildList<Pair<String, String>> {
            referenceStacks.forEach { stack ->
                val stackLabel = stack.localizedName(strings)
                stack.cards.forEach { card ->
                    if (File(card.filePath).exists()) {
                        add(card.filePath to stackLabel)
                    }
                }
            }
            boards.forEach { board ->
                val boardLabel = board.localizedName(strings)
                board.items.forEach { item ->
                    if (File(item.filePath).exists()) {
                        add(item.filePath to boardLabel)
                    }
                }
            }
        }.distinctBy { it.first }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.pickFromStudioLabel) },
        text = {
            if (imageEntries.isEmpty()) {
                Text(
                    text = strings.bgImageLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(imageEntries.chunked(3)) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { (path, _) ->
                                Card(
                                    onClick = { onPickPath(path) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                ) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TextLibrarySheet(
    libraries: List<TextLibraryWorkspace>,
    activeLibrary: TextLibraryWorkspace,
    importedFonts: List<ImportedFontItem> = emptyList(),
    onSelectLibrary: (String) -> Unit,
    onCreateLibrary: (String) -> Unit,
    onRenameLibrary: (String, String) -> Unit,
    onDuplicateLibrary: (String) -> Unit = {},
    onDeleteLibrary: (String) -> Unit,
    onSendToCards: () -> Unit,
    onSendToBoard: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<TextLibraryWorkspace?>(null) }
    var pendingDeleteLibrary by remember { mutableStateOf<TextLibraryWorkspace?>(null) }

    pendingDeleteLibrary?.let { lib ->
        ConfirmDeleteDialog(
            title = "${strings.deleteBtn}: ${lib.localizedName(strings)}",
            onConfirm = {
                onDeleteLibrary(lib.id)
                pendingDeleteLibrary = null
            },
            onDismiss = { pendingDeleteLibrary = null }
        )
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.textNewLibraryTitle) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text(strings.textLibraryNameLabel) },
                    placeholder = { Text(strings.textLibraryNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateLibrary(name)
                        showCreateDialog = false
                        onDismiss()
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text(strings.createBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(strings.textRenameLibraryTitle) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 40) newName = it },
                    label = { Text(strings.nameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameLibrary(target.id, newName)
                        renameTarget = null
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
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
        val countLabel = if (libraries.size == 1) strings.textSavedLibrarySingular else strings.textSavedLibraryPlural

        @Composable
        fun TextLibrariesLazyList(listModifier: Modifier, padding: PaddingValues) {
            LazyColumn(
                modifier = listModifier,
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(libraries, key = { it.id }) { lib ->
                    val isActive = lib.id == activeLibrary.id
                    Card(
                        onClick = {
                            onSelectLibrary(lib.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val previewCard = lib.cards.firstOrNull()
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (previewCard != null) Color(0xFF0E0E11)
                                        else if (isActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewCard != null) {
                                    val ratio = previewCard.aspectRatio.coerceIn(0.45f, 2.2f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StyledTextCardContent(
                                            card = previewCard,
                                            importedFonts = importedFonts,
                                            modifier = Modifier.aspectRatio(
                                                ratio = ratio,
                                                matchHeightConstraintsFirst = ratio < 1f
                                            )
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (isActive) Icons.Rounded.Check else Icons.Rounded.Style,
                                        contentDescription = null,
                                        tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lib.localizedName(strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val formatted = remember(lib.updatedAtMillis) {
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(lib.updatedAtMillis))
                                }
                                Text(
                                    text = "${lib.cards.size} · ${lib.presentationSlides.size} ${strings.presentationTab} · $formatted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    onDuplicateLibrary(lib.id)
                                    onDismiss()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.duplicateLabel,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { renameTarget = lib }) {
                                Icon(
                                    imageVector = Icons.Rounded.DriveFileRenameOutline,
                                    contentDescription = strings.textRenameLibraryTitle,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (libraries.size > 1) {
                                IconButton(onClick = { pendingDeleteLibrary = lib }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteBtn,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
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
            val maxSheetHeight = if (isCompactLandscape) (maxHeight * 0.92f).coerceAtLeast(240.dp) else 580.dp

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
                            .weight(0.40f)
                            .fillMaxHeight()
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.textLibraryTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${libraries.size} $countLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                                }
                            }
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.textCreateLibraryBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (activeLibrary.cards.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.sharedLibrariesTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onSendToCards()
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.sendToCardsBtn, maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSendToBoard()
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.sendToBoardBtn, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.fillMaxHeight()
                    )

                    TextLibrariesLazyList(
                        listModifier = Modifier
                            .weight(0.60f)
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
                                text = strings.textLibraryTitle,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${libraries.size} $countLabel",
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
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.textCreateLibraryBtn)
                        }
                    }

                    TextLibrariesLazyList(
                        listModifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        padding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    )

                    if (activeLibrary.cards.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.sharedLibrariesTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSendToCards()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.sendToCardsBtn, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSendToBoard()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.sendToBoardBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternGridControlsCard(
    enabled: Boolean,
    cols: Int,
    rows: Int,
    patternMode: PatternStyleMode,
    primaryShapeType: TextCardShapeType? = null,
    selectedExtraShapes: List<String> = emptyList(),
    onEnabledChange: (Boolean) -> Unit,
    onColsChange: (Int) -> Unit,
    onRowsChange: (Int) -> Unit,
    onPatternModeChange: (PatternStyleMode) -> Unit,
    onToggleExtraShape: ((TextCardShapeType) -> Unit)? = null
) {
    val strings = LocalStudioStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.patternLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange
                )
            }
            if (enabled) {
                CompactSliderRow(strings.patternColsLabel, "${cols.coerceIn(2, 6)}") {
                    Slider(
                        value = cols.coerceIn(2, 6).toFloat(),
                        onValueChange = { onColsChange(it.roundToInt().coerceIn(2, 6)) },
                        valueRange = 2f..6f,
                        steps = 3
                    )
                }
                CompactSliderRow(strings.patternRowsLabel, "${rows.coerceIn(2, 6)}") {
                    Slider(
                        value = rows.coerceIn(2, 6).toFloat(),
                        onValueChange = { onRowsChange(it.roundToInt().coerceIn(2, 6)) },
                        valueRange = 2f..6f,
                        steps = 3
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PatternStyleMode.entries.forEach { modeOpt ->
                        val chipLabel = when (modeOpt) {
                            PatternStyleMode.GRID -> strings.patternGrid
                            PatternStyleMode.BRICK -> strings.patternBrick
                            PatternStyleMode.CHECKER -> strings.patternChecker
                            PatternStyleMode.FLIP_ALT -> strings.patternFlipAlt
                            PatternStyleMode.WAVE -> strings.patternWave
                            PatternStyleMode.ROTATE_90_ALT -> strings.patternRotate90Alt
                            PatternStyleMode.SCALE_ALT -> strings.patternScaleAlt
                            PatternStyleMode.DIAG_FLIP -> strings.patternDiagFlip
                            PatternStyleMode.PINWHEEL_ALT -> strings.patternPinwheelAlt
                        }
                        FilterChip(
                            selected = patternMode == modeOpt,
                            onClick = { onPatternModeChange(modeOpt) },
                            label = { Text(chipLabel, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                if (primaryShapeType != null && primaryShapeType != TextCardShapeType.NONE && onToggleExtraShape != null) {
                    Text(
                        text = strings.patternMultiShapeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextCardShapeType.entries
                            .filter { it != TextCardShapeType.NONE && it != primaryShapeType }
                            .forEach { extraType ->
                                val isIncluded = extraType.name in selectedExtraShapes
                                ShapeTypeIconTile(
                                    shapeType = extraType,
                                    selected = isIncluded,
                                    contentDescription = extraType.localizedLabel(strings),
                                    onClick = { onToggleExtraShape(extraType) }
                                )
                            }
                    }
                }
            }
        }
    }
}

