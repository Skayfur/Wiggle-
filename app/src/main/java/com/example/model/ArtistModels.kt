package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WheelCategory(val labelEs: String) {
    ANATOMY("Anatomía"),
    CREATURES("Criaturas"),
    ENVIRONMENTS("Escenarios"),
    STYLE("Estilo y Color"),
    CUSTOM("Personalizado");

    companion object {
        fun fromRaw(raw: String): WheelCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class WheelPalette(
    val labelEs: String,
    val sliceColors: List<Color>,
    val textColors: List<Color>
) {
    TERRACOTTA(
        labelEs = "Clásico",
        sliceColors = listOf(
            Color(0xFFC84B31), // Rojo cadmio
            Color(0xFFD99B38), // Ocre amarillo
            Color(0xFF5C8374), // Verde salvia
            Color(0xFF2D4F6C), // Azul Prusia
            Color(0xFFD46A4E), // Siena tostada
            Color(0xFFE5C16C)  // Amarillo Nápoles
        ),
        textColors = listOf(
            Color(0xFFF7F4EC),
            Color(0xFF141416),
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFF141416)
        )
    ),
    BOTANICAL(
        labelEs = "Acuarela",
        sliceColors = listOf(
            Color(0xFF7C8C4E), // Verde oliva
            Color(0xFF5C8374), // Salvia
            Color(0xFFCBBBA0), // Lino cálido
            Color(0xFF4E7A9E), // Azul cerúleo
            Color(0xFF6E4E3A), // Sombra tostada
            Color(0xFFEAE3D2)  // Marfil papel
        ),
        textColors = listOf(
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFF141416),
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFF141416)
        )
    ),
    TWILIGHT(
        labelEs = "Óleo",
        sliceColors = listOf(
            Color(0xFF7E455B), // Carmín alizarina
            Color(0xFF4B4E73), // Índigo pizarra
            Color(0xFFC27D84), // Rosa antiguo
            Color(0xFFD99B38), // Ocre dorado
            Color(0xFF2D4F6C), // Azul Prusia
            Color(0xFF6E4E3A)  // Umber
        ),
        textColors = listOf(
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFF141416),
            Color(0xFF141416),
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC)
        )
    ),
    OCHRE(
        labelEs = "Tinta y Papel",
        sliceColors = listOf(
            Color(0xFF2F3136), // Carbón
            Color(0xFF454850), // Grafito oscuro
            Color(0xFF59616B), // Gris Payne
            Color(0xFF8C867A), // Sepia suave
            Color(0xFFCBBBA0), // Arena lino
            Color(0xFFEAE3D2)  // Marfil
        ),
        textColors = listOf(
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFFF7F4EC),
            Color(0xFF141416),
            Color(0xFF141416),
            Color(0xFF141416)
        )
    );

    companion object {
        fun fromRaw(raw: String): WheelPalette =
            entries.firstOrNull { it.name == raw } ?: TERRACOTTA
    }
}

object StudioUnifiedPalette {
    val colors30: List<String> = listOf(
        // Neutrals (6)
        "#FFFFFF", "#EAE3D2", "#B8BCC8", "#6B7280", "#25272F", "#0F1014",
        // Reds & Oranges (6)
        "#8C1D24", "#C83E37", "#E85D4A", "#E67E22", "#F39C12", "#F5B749",
        // Yellows & Greens (6)
        "#F7D44C", "#D4E157", "#9CCC65", "#58B368", "#2E8B57", "#1E6B52",
        // Teals & Blues (6)
        "#1F9D8E", "#2EC4B6", "#4DD0E1", "#38A3D1", "#2563EB", "#1E3A8A",
        // Indigos, Violets & Pinks (6)
        "#4338CA", "#6D28D9", "#9333EA", "#C048C9", "#EC4899", "#F472B6"
    )

    val composeColors30: List<Color> = colors30.mapNotNull { it.toComposeColorOrNull() }
}

object ProcreateSwatches {
    val swatches: List<Color> = StudioUnifiedPalette.composeColors30
}

fun Color.toHexRgb(): String {
    val rgb = toArgb() and 0x00FFFFFF
    return String.format(Locale.US, "#%06X", rgb)
}

fun String.toComposeColorOrNull(): Color? {
    val trimmed = trim()
    if (!trimmed.startsWith("#")) return null
    val clean = trimmed.removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val raw = clean.toLongOrNull(16) ?: return null
    val argb = if (clean.length == 6) (0xFF000000L or raw) else raw
    return Color(argb)
}

fun Color.contrastingTextColor(): Color {
    // Relative luminance threshold tuned for matte Procreate swatches
    val lum = 0.299f * red + 0.587f * green + 0.114f * blue
    return if (lum > 0.62f) Color(0xFF121216) else Color(0xFFF6F7FA)
}

@Keep
@IgnoreExtraProperties
data class ArtistWheel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = WheelCategory.CUSTOM.name,
    val words: List<String> = emptyList(),
    val wordColors: List<String> = emptyList(),
    val paletteKey: String = WheelPalette.TERRACOTTA.name,
    val spinCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: WheelCategory
        get() = WheelCategory.fromRaw(category)

    val paletteEnum: WheelPalette
        get() = WheelPalette.fromRaw(paletteKey)

    fun colorForIndex(index: Int): Color {
        val custom = wordColors.getOrNull(index)?.toComposeColorOrNull()
        return custom ?: paletteEnum.sliceColors[index % paletteEnum.sliceColors.size]
    }

    fun hexForIndex(index: Int): String = colorForIndex(index).toHexRgb()
}

@Keep
@IgnoreExtraProperties
data class PracticeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val wheelId: String = "",
    val wheelTitle: String = "",
    val promptWord: String = "",
    val durationMinutes: Long = 10L,
    val completed: Boolean = false,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ReferenceCard(
    val id: String,
    val filePath: String,
    val label: String,
    val createdAtMillis: Long
)

data class ReferenceStackWorkspace(
    val id: String,
    val name: String,
    val updatedAtMillis: Long,
    val cards: List<ReferenceCard> = emptyList()
)

enum class ReferencePixelMode(val gridDim: Int) {
    OFF(0),
    GRID_2X2(2),
    GRID_3X3(3),
    GRID_4X4(4),
    GRID_5X5(5);

    fun next(): ReferencePixelMode = when (this) {
        OFF -> GRID_5X5
        GRID_5X5 -> GRID_4X4
        GRID_4X4 -> GRID_3X3
        GRID_3X3 -> GRID_2X2
        GRID_2X2 -> OFF
    }
}

fun nextPixelDimInList(currentDim: Int, enabledDims: List<Int>): Int {
    val sortedDesc = enabledDims.filter { it in 2..24 }.distinct().sortedDescending()
    if (sortedDesc.isEmpty()) return 0
    if (currentDim <= 0) return sortedDesc.first()
    val idx = sortedDesc.indexOfFirst { it <= currentDim }
    return if (idx in 0 until sortedDesc.lastIndex) {
        sortedDesc[idx + 1]
    } else if (idx == -1) {
        sortedDesc.first()
    } else {
        0
    }
}

data class BoardImageItem(
    val id: String,
    val filePath: String,
    val x: Float = 0f,
    val y: Float = 0f,
    val widthDp: Float = 180f,
    val aspectRatio: Float = 1f,
    val rotationDeg: Float = 0f,
    val isMirrored: Boolean = false,
    val isGrayscale: Boolean = false,
    val isLocked: Boolean = false,
    val zIndex: Int = 0,
    val pixelDim: Int = 0,
    val blurRadius: Float = 0f
) {
    fun nextPixelDim(enabledDims: List<Int> = listOf(2, 3, 4, 5)): Int =
        nextPixelDimInList(pixelDim, enabledDims)
}

data class BoardNoteItem(
    val id: String,
    val text: String,
    val x: Float = 24f,
    val y: Float = 24f,
    val widthDp: Float = 175f,
    val colorHex: String = "#23232A",
    val fontSizeSp: Float = 14f,
    val textAlign: String = "START",
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val textColorHex: String = "#F3F4F7",
    val isLocked: Boolean = false,
    val zIndex: Int = 0
)

data class BoardGroupFrame(
    val id: String,
    val title: String,
    val x: Float,
    val y: Float,
    val widthDp: Float,
    val heightDp: Float,
    val colorHex: String = "#272D38",
    val memberIds: List<String> = emptyList(),
    val isLocked: Boolean = false,
    val zIndex: Int = 0
)

data class BoardWorkspace(
    val id: String,
    val name: String,
    val updatedAtMillis: Long,
    val items: List<BoardImageItem> = emptyList(),
    val notes: List<BoardNoteItem> = emptyList(),
    val groups: List<BoardGroupFrame> = emptyList()
)

object BoardNoteSwatches {
    val swatches: List<String> = StudioUnifiedPalette.colors30
    val textSwatches: List<String> = StudioUnifiedPalette.colors30
}

object BoardGroupSwatches {
    val swatches: List<String> = StudioUnifiedPalette.colors30
}

enum class StudioFontOption(
    val displayName: String,
    val styleLabel: String,
    val fontResId: Int,
    val fontFamily: FontFamily
) {
    GABARITO("Gabarito", "Moderna", R.font.gabarito, FontFamily(Font(R.font.gabarito))),
    INTER("Inter", "UI Limpia", R.font.inter, FontFamily(Font(R.font.inter))),
    ROBOTO("Roboto", "Clásica Sans", R.font.roboto, FontFamily(Font(R.font.roboto))),
    GOOGLE_SANS("Google Sans", "Geométrica", R.font.google_sans, FontFamily(Font(R.font.google_sans))),
    ERICA_ONE("Erica One", "Display", R.font.erica_one, FontFamily(Font(R.font.erica_one))),
    LIBRE_CASLON_CONDENSED("Libre Caslon", "Editorial", R.font.libre_caslon_condensed, FontFamily(Font(R.font.libre_caslon_condensed))),
    SPACE_GROTESK("Space Grotesk", "Geométrica", R.font.space_grotesk, FontFamily(Font(R.font.space_grotesk))),
    PLUS_JAKARTA("Plus Jakarta", "Moderna", R.font.plus_jakarta_sans, FontFamily(Font(R.font.plus_jakarta_sans))),
    PLAYFAIR("Playfair Display", "Editorial", R.font.playfair_display, FontFamily(Font(R.font.playfair_display))),
    BEBAS_NEUE("Bebas Neue", "Impacto", R.font.bebas_neue, FontFamily(Font(R.font.bebas_neue))),
    PACIFICO("Pacifico", "Script", R.font.pacifico, FontFamily(Font(R.font.pacifico))),
    CINZEL("Cinzel", "Clásica", R.font.cinzel, FontFamily(Font(R.font.cinzel))),
    SYNE("Syne", "Vanguardia", R.font.syne, FontFamily(Font(R.font.syne))),
    JETBRAINS_MONO("JetBrains Mono", "Mono", R.font.jetbrains_mono, FontFamily(Font(R.font.jetbrains_mono)));

    companion object {
        fun fromKey(key: String): StudioFontOption =
            entries.firstOrNull { it.name == key } ?: GABARITO
    }
}

data class ImportedFontItem(
    val id: String,
    val displayName: String,
    val filePath: String
) {
    val fontKey: String get() = "$CUSTOM_FONT_PREFIX$id"

    companion object {
        const val CUSTOM_FONT_PREFIX = "custom:"
    }
}

enum class TextPositionMode {
    TOP_START,
    TOP_CENTER,
    TOP_END,
    CENTER_START,
    CENTER,
    CENTER_END,
    BOTTOM_START,
    BOTTOM_CENTER,
    BOTTOM_END;

    companion object {
        fun fromKey(raw: String): TextPositionMode =
            entries.firstOrNull { it.name == raw } ?: CENTER
    }
}

enum class TextCardShapeType {
    NONE,
    CIRCLE,
    ROUNDED_SQUARE,
    DIAMOND,
    TRIANGLE,
    PENTAGON,
    HEXAGON,
    OCTAGON,
    POLYGON,
    STAR,
    PILL,
    CROSS,
    BURST,
    ASTERISK,
    HEART,
    CLOUD,
    ARROW,
    SPEECH_BUBBLE,
    LIGHTNING,
    CRESCENT,
    ARCH,
    TAG,
    SCALLOP,
    RIBBON,
    RING;

    companion object {
        fun fromKey(raw: String): TextCardShapeType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ShapeFillMode {
    FILL,
    STROKE,
    BOTH;

    companion object {
        fun fromKey(raw: String): ShapeFillMode =
            entries.firstOrNull { it.name == raw } ?: FILL
    }
}

data class TextCardShapeLayer(
    val id: String = "shape_0",
    val shapeType: String = TextCardShapeType.NONE.name,
    val fillMode: String = ShapeFillMode.FILL.name,
    val colorHex: String = "#D99B38",
    val gradientHex: String? = null,
    val gradientAngleDeg: Float = 45f,
    val alpha: Float = 0.85f,
    val scale: Float = 0.68f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDeg: Float = 0f,
    val strokeDp: Float = 5f,
    val cornerPct: Float = 0f,
    val sides: Int = 6,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val shapeTypeEnum: TextCardShapeType
        get() = TextCardShapeType.fromKey(shapeType)

    val fillModeEnum: ShapeFillMode
        get() = ShapeFillMode.fromKey(fillMode)
}

data class TextCardTextLayer(
    val id: String,
    val text: String,
    val fontKey: String = StudioFontOption.GABARITO.name,
    val fontSizeSp: Float = 20f,
    val colorHex: String = "#F6F7FA",
    val gradientHex: String? = null,
    val gradientAngleDeg: Float = 45f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderlined: Boolean = false,
    val isUppercase: Boolean = false,
    val hasShadow: Boolean = false,
    val letterSpacingSp: Float = 0f,
    val lineHeightMultiplier: Float = 1.15f,
    val alpha: Float = 1f,
    val rotationDeg: Float = 0f,
    val textAlign: String = "CENTER",
    val offsetX: Float = 0f,
    val offsetY: Float = 0.28f
)

data class PerCharStyleArrays(
    val scales: List<Float>,
    val colors: List<String>,
    val bold: List<Boolean>,
    val italic: List<Boolean>,
    val underlined: List<Boolean>,
    val fontKeys: List<String>
)

fun adjustPerCharStylesForTextEdit(
    oldText: String,
    newText: String,
    scales: List<Float>,
    colors: List<String>,
    bold: List<Boolean>,
    italic: List<Boolean>,
    underlined: List<Boolean>,
    fontKeys: List<String> = emptyList()
): PerCharStyleArrays {
    if (oldText == newText) {
        return PerCharStyleArrays(scales, colors, bold, italic, underlined, fontKeys)
    }
    val oldLen = oldText.length
    val newLen = newText.length
    var prefix = 0
    val minLen = minOf(oldLen, newLen)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
        prefix++
    }
    var suffix = 0
    val maxSuffix = minLen - prefix
    while (suffix < maxSuffix && oldText[oldLen - 1 - suffix] == newText[newLen - 1 - suffix]) {
        suffix++
    }
    val insertedCount = (newLen - prefix - suffix).coerceAtLeast(0)
    val inheritIdx = (prefix - 1).coerceAtLeast(0)
    val inheritScale = scales.getOrElse(inheritIdx) { 1f }
    val inheritColor = colors.getOrElse(inheritIdx) { "" }
    val inheritBold = bold.getOrElse(inheritIdx) { false }
    val inheritItalic = italic.getOrElse(inheritIdx) { false }
    val inheritUnderline = underlined.getOrElse(inheritIdx) { false }
    val inheritFontKey = fontKeys.getOrElse(inheritIdx) { "" }

    fun <T> spliceList(source: List<T>, defaultValue: T, inheritValue: T): List<T> {
        if (source.isEmpty()) return emptyList()
        val out = ArrayList<T>(newLen)
        for (i in 0 until prefix) {
            out.add(source.getOrElse(i) { defaultValue })
        }
        repeat(insertedCount) {
            out.add(inheritValue)
        }
        val oldSuffixStart = oldLen - suffix
        for (i in oldSuffixStart until oldLen) {
            out.add(source.getOrElse(i) { defaultValue })
        }
        return out
    }

    return PerCharStyleArrays(
        scales = spliceList(scales, 1f, inheritScale),
        colors = spliceList(colors, "", inheritColor),
        bold = spliceList(bold, false, inheritBold),
        italic = spliceList(italic, false, inheritItalic),
        underlined = spliceList(underlined, false, inheritUnderline),
        fontKeys = spliceList(fontKeys, "", inheritFontKey)
    )
}

data class TextCardItem(
    val id: String,
    val text: String,
    val fontKey: String = StudioFontOption.GABARITO.name,
    val fontSizeSp: Float = 28f,
    val perCharScales: List<Float> = emptyList(),
    val perCharColors: List<String> = emptyList(),
    val perCharBold: List<Boolean> = emptyList(),
    val perCharItalic: List<Boolean> = emptyList(),
    val perCharUnderlined: List<Boolean> = emptyList(),
    val perCharFontKeys: List<String> = emptyList(),
    val rotationDeg: Float = 0f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderlined: Boolean = false,
    val isUppercase: Boolean = false,
    val hasShadow: Boolean = false,
    val letterSpacingSp: Float = 0f,
    val lineHeightMultiplier: Float = 1.18f,
    val textAlpha: Float = 1f,
    val textAlign: String = "CENTER",
    val textPosition: String = TextPositionMode.CENTER.name,
    val textPaddingDp: Float = 14f,
    val textColorHex: String = "#F6F7FA",
    val textGradientHex: String? = null,
    val textGradientAngleDeg: Float? = null,
    val bgColorHex: String = "#1B1B20",
    val bgGradientHex: String? = null,
    val bgImagePath: String? = null,
    val bgPixelDim: Int = 0,
    val bgBlurRadius: Float = 0f,
    val shapeType: String = TextCardShapeType.NONE.name,
    val shapeFillMode: String = ShapeFillMode.FILL.name,
    val shapeColorHex: String = "#D99B38",
    val shapeGradientHex: String? = null,
    val shapeGradientAngleDeg: Float? = null,
    val gradientAngleDeg: Float = 45f,
    val shapeAlpha: Float = 0.85f,
    val shapeScale: Float = 0.68f,
    val shapeScaleX: Float = 1f,
    val shapeScaleY: Float = 1f,
    val shapeRotationDeg: Float = 0f,
    val shapeStrokeDp: Float = 5f,
    val shapeCornerPct: Float = 0f,
    val shapeSides: Int = 6,
    val shapeOffsetX: Float = 0f,
    val shapeOffsetY: Float = 0f,
    val shapeLayers: List<TextCardShapeLayer> = emptyList(),
    val extraTextLayers: List<TextCardTextLayer> = emptyList(),
    val aspectRatio: Float = 1f,
    val updatedAtMillis: Long = 0L
) {
    val fontOption: StudioFontOption
        get() = StudioFontOption.fromKey(fontKey)

    val textPositionEnum: TextPositionMode
        get() = TextPositionMode.fromKey(textPosition)

    val shapeTypeEnum: TextCardShapeType
        get() = TextCardShapeType.fromKey(shapeType)

    val shapeFillModeEnum: ShapeFillMode
        get() = ShapeFillMode.fromKey(shapeFillMode)

    val effectiveTextGradientAngleDeg: Float
        get() = textGradientAngleDeg ?: gradientAngleDeg

    val effectiveShapeGradientAngleDeg: Float
        get() = shapeGradientAngleDeg ?: gradientAngleDeg

    fun resolvedShapeLayers(): List<TextCardShapeLayer> {
        if (shapeLayers.isNotEmpty()) {
            return shapeLayers.filter { it.shapeTypeEnum != TextCardShapeType.NONE }
        }
        if (shapeTypeEnum == TextCardShapeType.NONE) return emptyList()
        return listOf(
            TextCardShapeLayer(
                id = "primary_shape",
                shapeType = shapeType,
                fillMode = shapeFillMode,
                colorHex = shapeColorHex,
                gradientHex = shapeGradientHex,
                gradientAngleDeg = effectiveShapeGradientAngleDeg,
                alpha = shapeAlpha,
                scale = shapeScale,
                scaleX = shapeScaleX,
                scaleY = shapeScaleY,
                rotationDeg = shapeRotationDeg,
                strokeDp = shapeStrokeDp,
                cornerPct = shapeCornerPct,
                sides = shapeSides,
                offsetX = shapeOffsetX,
                offsetY = shapeOffsetY
            )
        )
    }
}

object TextCardSwatches {
    val textColors: List<String> = StudioUnifiedPalette.colors30
    val bgColors: List<String> = StudioUnifiedPalette.colors30
    val shapeColors: List<String> = StudioUnifiedPalette.colors30
}

object StarterArtistDecks {
    data class StarterTemplate(
        val id: String,
        val title: String,
        val category: WheelCategory,
        val palette: WheelPalette,
        val words: List<String>
    )

    val defaults: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "starter_anatomy",
            title = "Anatomía Express",
            category = WheelCategory.ANATOMY,
            palette = WheelPalette.TERRACOTTA,
            words = listOf(
                "Manos entrelazadas",
                "Escorzo dinámico",
                "Perfil con luz dura",
                "Salto en el aire",
                "Torso en torsión",
                "Expresión de asombro",
                "Pies en puntillas",
                "Rostro tres cuartos"
            )
        ),
        StarterTemplate(
            id = "starter_creatures",
            title = "Criaturas y Fantasía",
            category = WheelCategory.CREATURES,
            palette = WheelPalette.TWILIGHT,
            words = listOf(
                "Zorro de tres colas",
                "Dragón botánico",
                "Gólem de cerámica",
                "Búho astrónomo",
                "Polilla lunar",
                "Espíritu del musgo",
                "Caballero coralino",
                "Grifo miniatura"
            )
        ),
        StarterTemplate(
            id = "starter_environments",
            title = "Escenarios y Mundos",
            category = WheelCategory.ENVIRONMENTS,
            palette = WheelPalette.BOTANICAL,
            words = listOf(
                "Invernadero antiguo",
                "Taller flotante",
                "Callejón con lluvia",
                "Faro en acantilado",
                "Mercado nocturno",
                "Biblioteca circular",
                "Ruinas sumergidas",
                "Café entre árboles"
            )
        ),
        StarterTemplate(
            id = "starter_style",
            title = "Retos de Técnica",
            category = WheelCategory.STYLE,
            palette = WheelPalette.OCHRE,
            words = listOf(
                "Solo 3 colores",
                "Tinta sin boceto",
                "Contraluz fuerte",
                "Perspectiva picado",
                "Un trazo continuo",
                "Textura de gouache",
                "Silueta y rim light",
                "Composición triangular"
            )
        )
    )

    val quickArtistIdeas: List<String> = listOf(
        "Luz de vela",
        "Retrato en escorzo",
        "Botella de cristal",
        "Pliegues de tela",
        "Bosque con niebla",
        "Gato dormido",
        "Armadura oxidada",
        "Reflejo en charco",
        "Bodegón cítrico",
        "Mano sosteniendo pincel",
        "Arquitectura brutalista",
        "Nubes tormentosas"
    )
}
