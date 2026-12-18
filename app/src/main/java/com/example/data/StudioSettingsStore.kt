package com.example.data

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.model.ImportedFontItem
import com.example.model.RouletteShapeMode
import com.example.model.StudioFontOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

import com.example.model.isValidPixelGridCode

enum class AppThemeMode(val labelEs: String, val subtitleEs: String) {
    OBSIDIAN("Obsidiana", "Oscuro profundo"),
    AMOLED("AMOLED", "Negro puro"),
    DARK_GRAY("Gris oscuro", "Grafito mate"),
    SLATE("Pizarra", "Gris neutro"),
    PAPER("Papel", "Claro de estudio"),
    ADAPTIVE_CARD_AUTO("Adaptativo Auto", "Según modo del sistema"),
    ADAPTIVE_CARD("Adaptativo Oscuro", "Colores de tarjeta"),
    ADAPTIVE_CARD_LIGHT("Adaptativo Claro", "Tarjeta en modo claro"),
    SAVED_ADAPTIVE("Adaptativo Guardado", "Tema fijado"),
    CUSTOM_SAVED("Tema de biblioteca", "Tema personalizado global");

    companion object {
        fun fromKey(raw: String): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: ADAPTIVE_CARD_AUTO
    }
}

enum class StudioIconPack {
    MATERIAL,
    PHOSPHOR;

    companion object {
        fun fromKey(raw: String?): StudioIconPack =
            entries.firstOrNull { it.name == raw } ?: PHOSPHOR
    }
}

@Immutable
data class NamedStudioTheme(
    val id: String,
    val name: String,
    val themeData: TabCustomThemeData,
    val source: String = "CUSTOM"
)

@Immutable
data class SavedAdaptivePaletteData(
    val primaryHex: String,
    val primaryContainerHex: String,
    val secondaryHex: String,
    val backgroundHex: String,
    val surfaceHex: String,
    val cardHex: String,
    val cardElevatedHex: String,
    val borderHex: String,
    val isLight: Boolean
)

@Immutable
data class TabCustomThemeData(
    val enabled: Boolean = false,
    val isLight: Boolean = false,
    val primaryHex: String = "#E0E1E6",
    val secondaryHex: String = "#B3B5BC",
    val backgroundHex: String = "#141519",
    val surfaceHex: String = "#1C1D22",
    val cardHex: String = "#25272E",
    val textHex: String = "#F3F4F7",
    val borderHex: String = "#3A3C46",
    val primaryFontKey: String = "",
    val secondaryFontKey: String = ""
)

enum class AppFontChoice(
    val displayName: String,
    val fontFamily: FontFamily
) {
    RAPIDARROWS(
        "Rapidarrows Regular",
        FontFamily(
            Font(R.font.rapid_arrows_regular, FontWeight.Normal),
            Font(R.font.rapid_arrows_regular, FontWeight.Medium),
            Font(R.font.rapid_arrows_regular, FontWeight.SemiBold),
            Font(R.font.rapid_arrows_regular, FontWeight.Bold)
        )
    ),
    ERICA_ONE(
        "Erica One",
        FontFamily(
            Font(R.font.erica_one, FontWeight.Normal),
            Font(R.font.erica_one, FontWeight.Medium),
            Font(R.font.erica_one, FontWeight.SemiBold),
            Font(R.font.erica_one, FontWeight.Bold)
        )
    ),
    GOOGLE_SANS(
        "Google Sans",
        FontFamily(
            Font(R.font.google_sans, FontWeight.Normal),
            Font(R.font.google_sans, FontWeight.Medium),
            Font(R.font.google_sans, FontWeight.SemiBold),
            Font(R.font.google_sans, FontWeight.Bold)
        )
    ),
    PLUS_JAKARTA(
        "Plus Jakarta",
        FontFamily(
            Font(R.font.plus_jakarta_sans, FontWeight.Normal),
            Font(R.font.plus_jakarta_sans, FontWeight.Medium),
            Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
            Font(R.font.plus_jakarta_sans, FontWeight.Bold)
        )
    ),
    GABARITO(
        "Gabarito",
        FontFamily(
            Font(R.font.gabarito, FontWeight.Normal),
            Font(R.font.gabarito, FontWeight.Medium),
            Font(R.font.gabarito, FontWeight.SemiBold),
            Font(R.font.gabarito, FontWeight.Bold)
        )
    ),
    INTER(
        "Inter",
        FontFamily(
            Font(R.font.inter, FontWeight.Normal),
            Font(R.font.inter, FontWeight.Medium),
            Font(R.font.inter, FontWeight.SemiBold),
            Font(R.font.inter, FontWeight.Bold)
        )
    ),
    ROBOTO(
        "Roboto",
        FontFamily(
            Font(R.font.roboto, FontWeight.Normal),
            Font(R.font.roboto, FontWeight.Medium),
            Font(R.font.roboto, FontWeight.SemiBold),
            Font(R.font.roboto, FontWeight.Bold)
        )
    ),
    SPACE_GROTESK(
        "Space Grotesk",
        FontFamily(
            Font(R.font.space_grotesk, FontWeight.Normal),
            Font(R.font.space_grotesk, FontWeight.Medium),
            Font(R.font.space_grotesk, FontWeight.SemiBold),
            Font(R.font.space_grotesk, FontWeight.Bold)
        )
    ),
    LIBRE_CASLON_CONDENSED(
        "Libre Caslon Condensed",
        FontFamily(
            Font(R.font.libre_caslon_condensed, FontWeight.Normal),
            Font(R.font.libre_caslon_condensed, FontWeight.Medium),
            Font(R.font.libre_caslon_condensed, FontWeight.SemiBold),
            Font(R.font.libre_caslon_condensed, FontWeight.Bold)
        )
    );

    companion object {
        fun fromKey(raw: String): AppFontChoice =
            entries.firstOrNull { it.name == raw } ?: GOOGLE_SANS
    }
}

fun defaultPrimaryFontKeyForLanguage(language: AppLanguage): String =
    if (language.supportsRapidarrows()) AppFontChoice.RAPIDARROWS.name else AppFontChoice.GOOGLE_SANS.name

fun resolveUiFontFamily(
    fontKey: String,
    importedFonts: List<ImportedFontItem>,
    language: AppLanguage? = null
): FontFamily {
    if (language != null && !language.supportsRapidarrows() && fontKey == AppFontChoice.RAPIDARROWS.name) {
        return FontFamily.SansSerif
    }
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        val item = importedFonts.firstOrNull { it.id == id }
        if (item != null && File(item.filePath).exists()) {
            val tf = runCatching { Typeface.createFromFile(File(item.filePath)) }.getOrNull()
            if (tf != null) return FontFamily(tf)
        }
    }
    AppFontChoice.entries.firstOrNull { it.name == fontKey }?.let { return it.fontFamily }
    StudioFontOption.entries.firstOrNull { it.name == fontKey }?.let { return it.fontFamily }
    return AppFontChoice.GOOGLE_SANS.fontFamily
}

fun resolveUiFontDisplayName(
    fontKey: String,
    importedFonts: List<ImportedFontItem>,
    language: AppLanguage? = null
): String {
    if (language != null && !language.supportsRapidarrows() && fontKey == AppFontChoice.RAPIDARROWS.name) {
        return AppFontChoice.GOOGLE_SANS.displayName
    }
    if (fontKey.startsWith(ImportedFontItem.CUSTOM_FONT_PREFIX)) {
        val id = fontKey.removePrefix(ImportedFontItem.CUSTOM_FONT_PREFIX)
        importedFonts.firstOrNull { it.id == id }?.let { return it.displayName }
    }
    AppFontChoice.entries.firstOrNull { it.name == fontKey }?.let { return it.displayName }
    StudioFontOption.entries.firstOrNull { it.name == fontKey }?.let { return it.displayName }
    return AppFontChoice.GOOGLE_SANS.displayName
}

val ALL_DEFAULT_TABS: Set<String> = setOf(
    "REFERENCES",
    "BOARD",
    "TEXTO",
    "CHARACTERS",
    "SKETCHBOOK",
    "ORGANIZER",
    "COMMISSIONS",
    "SETTINGS"
)

val DEFAULT_TAB_ORDER: List<String> = listOf(
    "REFERENCES",
    "BOARD",
    "TEXTO",
    "CHARACTERS",
    "COLOR",
    "SKETCHBOOK",
    "ORGANIZER",
    "COMMISSIONS",
    "ROULETTE",
    "SETTINGS"
)

fun normalizeTabOrder(
    rawOrder: List<String>,
    defaultOrder: List<String> = DEFAULT_TAB_ORDER
): List<String> {
    val allowed = defaultOrder.toSet()
    val filtered = rawOrder.asSequence().filter { it in allowed }.distinct().toList()
    val missing = defaultOrder.filter { it !in filtered }
    if (missing.isEmpty()) return filtered
    if (filtered.lastOrNull() == "SETTINGS" && "SETTINGS" !in missing) {
        return filtered.dropLast(1) + missing + "SETTINGS"
    }
    return filtered + missing
}

val DEFAULT_PIXEL_DIMS: List<Int> = listOf(5)
val ALL_AVAILABLE_PIXEL_DIMS: List<Int> = listOf(2, 3, 4, 5, 6, 8, 12, 16, 24)

enum class BoardZoomIndicatorMode {
    OFF,
    ON_GESTURE_END,
    REALTIME;

    companion object {
        fun fromKey(key: String?): BoardZoomIndicatorMode =
            entries.firstOrNull { it.name == key } ?: OFF
    }
}

@Immutable
data class StudioSettings(
    val themeMode: AppThemeMode = AppThemeMode.ADAPTIVE_CARD_AUTO,
    val primaryFontKey: String = AppFontChoice.RAPIDARROWS.name,
    val secondaryFontKey: String = AppFontChoice.RAPIDARROWS.name,
    val timerFontKey: String = AppFontChoice.RAPIDARROWS.name,
    val language: AppLanguage = AppLanguage.fromLocale(),
    val followSystemLanguage: Boolean = true,
    val hideTabLabels: Boolean = true,
    val asteriskTabIcons: Boolean = true,
    val hasChosenTabIconStyle: Boolean = false,
    val asteriskRoulettePointer: Boolean = true,
    val showHeaderAsteriskWatermark: Boolean = true,
    val animateHeaderAsteriskWatermark: Boolean = false,
    val soundEnabled: Boolean = true,
    val showCardPixelation: Boolean = true,
    val enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    val showCardBlur: Boolean = true,
    val blurIntensity: Int = 18,
    val hideFilterSavePngButtons: Boolean = true,
    val isAppFullscreen: Boolean = false,
    val enabledTabs: Set<String> = ALL_DEFAULT_TABS,
    val tabOrder: List<String> = DEFAULT_TAB_ORDER,
    val lastSelectedTabName: String = "REFERENCES",
    val enableDoubleReferenceCards: Boolean = true,
    val showReferenceBlackMargin: Boolean = false,
    val savedAdaptivePalette: SavedAdaptivePaletteData? = null,
    val customTabNames: Map<String, String> = emptyMap(),
    val rouletteShowDividers: Boolean = true,
    val rouletteShape: RouletteShapeMode = RouletteShapeMode.WAVY,
    val rouletteSyncCardColors: Boolean = false,
    val hideReferenceTimer: Boolean = false,
    val refCustomTimerSeconds: Int = 0,
    val uiWidthDpOverride: Int = 0,
    val enableFbx3dImport: Boolean = false,
    val organizerViewModeName: String = "GRID_COMPACT",
    val characterPaletteRatio: Float = 0.50f,
    val characterPanelRatio: Float = 0.58f,
    val organizerRealAspectRatio: Boolean = false,
    val organizerGridCellDp: Float = 124f,
    val boardZoomIndicatorMode: BoardZoomIndicatorMode = BoardZoomIndicatorMode.OFF,
    val ultraPerformanceMode: Boolean = false,
    val perfStrictViewportCulling: Boolean = true,
    val perfDistantCompressionLevel: Int = 2,
    val perfCompressionPercent: Int = 80,
    val perfImageAntialiasing: Boolean = true,
    val perfMaxTexturePx: Int = 1024,
    val perfPauseAnimatedBoardItems: Boolean = true,
    val perfForceRgb565: Boolean = true,
    val perfDeferDecodeWhileMoving: Boolean = true,
    val perfDisableCanvasEffects: Boolean = true,
    val perfReduceAppAnimations: Boolean = true,
    val keepScreenOn: Boolean = true,
    val tabCustomThemes: Map<String, TabCustomThemeData> = emptyMap(),
    val savedThemes: List<NamedStudioTheme> = emptyList(),
    val globalCustomTheme: TabCustomThemeData? = null,
    val iconPack: StudioIconPack = StudioIconPack.PHOSPHOR
) {
    fun effectiveLanguage(locale: Locale = Locale.getDefault()): AppLanguage =
        if (followSystemLanguage) AppLanguage.fromLocale(locale) else language
}

class StudioSettingsStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "wiggle_settings.json")

    private val _settings = MutableStateFlow(readSync())
    val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

    suspend fun update(transform: (StudioSettings) -> StudioSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        write(next)
    }

    private fun readSync(): StudioSettings {
        return runCatching {
            if (!file.exists()) return StudioSettings()
            val obj = JSONObject(file.readText())
            val schemaVersion = obj.optInt("tabsSchemaVersion", 1)
            val tabsArr = obj.optJSONArray("enabledTabs")
            val parsedTabs = if (tabsArr != null) {
                buildSet {
                    for (i in 0 until tabsArr.length()) {
                        add(tabsArr.optString(i))
                    }
                    if (schemaVersion < 2) {
                        remove("ROULETTE")
                        add("SKETCHBOOK")
                        add("ORGANIZER")
                    }
                    if (schemaVersion < 3) {
                        remove("COLOR")
                    }
                    if (schemaVersion < 4) {
                        add("CHARACTERS")
                    }
                    if (schemaVersion < 6) {
                        add("COMMISSIONS")
                    }
                    add("SETTINGS")
                }
            } else {
                ALL_DEFAULT_TABS
            }
            val orderArr = obj.optJSONArray("tabOrder")
            val parsedTabOrder = if (orderArr != null) {
                val raw = buildList {
                    for (i in 0 until orderArr.length()) {
                        add(orderArr.optString(i))
                    }
                }
                val normalized = normalizeTabOrder(raw)
                if (schemaVersion < 5 &&
                    normalized.size >= 2 &&
                    normalized[normalized.lastIndex - 1] == "SETTINGS" &&
                    normalized.last() == "CHARACTERS"
                ) {
                    val withoutSettings = normalized.filterNot { it == "SETTINGS" }
                    withoutSettings + "SETTINGS"
                } else {
                    normalized
                }
            } else {
                DEFAULT_TAB_ORDER
            }
            val pixelDimsSchemaVersion = obj.optInt("pixelDimsSchemaVersion", 1)
            val dimsArr = obj.optJSONArray("enabledPixelDims")
            val rawParsedDims = if (dimsArr != null) {
                buildList {
                    for (i in 0 until dimsArr.length()) {
                        val v = dimsArr.optInt(i, -1)
                        if (isValidPixelGridCode(v)) add(v)
                    }
                }.distinct().ifEmpty { DEFAULT_PIXEL_DIMS }
            } else {
                DEFAULT_PIXEL_DIMS
            }
            val parsedDims = if (pixelDimsSchemaVersion < 2 && rawParsedDims == listOf(2, 3, 4, 5)) {
                DEFAULT_PIXEL_DIMS
            } else {
                rawParsedDims
            }
            val savedObj = obj.optJSONObject("savedAdaptivePalette")
            val parsedSavedPalette = savedObj?.let { s ->
                val p = s.optString("primaryHex", "")
                if (p.isNotBlank()) {
                    SavedAdaptivePaletteData(
                        primaryHex = p,
                        primaryContainerHex = s.optString("primaryContainerHex", p),
                        secondaryHex = s.optString("secondaryHex", p),
                        backgroundHex = s.optString("backgroundHex", "#0E0F12"),
                        surfaceHex = s.optString("surfaceHex", "#15161B"),
                        cardHex = s.optString("cardHex", "#1D1E25"),
                        cardElevatedHex = s.optString("cardElevatedHex", "#262831"),
                        borderHex = s.optString("borderHex", "#343642"),
                        isLight = s.optBoolean("isLight", false)
                    )
                } else {
                    null
                }
            }
            val customNamesObj = obj.optJSONObject("customTabNames")
            val parsedTabNames = if (customNamesObj != null) {
                buildMap {
                    val keys = customNamesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = customNamesObj.optString(k, "").trim()
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
            } else {
                emptyMap()
            }
            val tabThemesObj = obj.optJSONObject("tabCustomThemes")
            val parsedTabCustomThemes = if (tabThemesObj != null) {
                buildMap {
                    val keys = tabThemesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val tObj = tabThemesObj.optJSONObject(k)
                        if (k.isNotBlank() && tObj != null) {
                            put(k, parseTabCustomThemeJson(tObj))
                        }
                    }
                }
            } else {
                emptyMap()
            }
            val savedThemesArr = obj.optJSONArray("savedThemes")
            val parsedSavedThemes = if (savedThemesArr != null) {
                buildList {
                    for (i in 0 until savedThemesArr.length()) {
                        val itemObj = savedThemesArr.optJSONObject(i) ?: continue
                        val tId = itemObj.optString("id", "").trim()
                        val tName = itemObj.optString("name", "").trim()
                        val dataObj = itemObj.optJSONObject("themeData") ?: continue
                        if (tId.isNotBlank() && tName.isNotBlank()) {
                            add(
                                NamedStudioTheme(
                                    id = tId,
                                    name = tName,
                                    themeData = parseTabCustomThemeJson(dataObj).copy(enabled = true),
                                    source = itemObj.optString("source", "CUSTOM").ifBlank { "CUSTOM" }
                                )
                            )
                        }
                    }
                }
            } else {
                emptyList()
            }
            val parsedGlobalCustomTheme = obj.optJSONObject("globalCustomTheme")?.let {
                parseTabCustomThemeJson(it).copy(enabled = true)
            }
            val iconPackSchemaVersion = obj.optInt("iconPackSchemaVersion", 1)
            val rawIconPack = obj.optString("iconPack", StudioIconPack.PHOSPHOR.name)
            val parsedIconPack = if (iconPackSchemaVersion < 2 && rawIconPack == StudioIconPack.MATERIAL.name) {
                StudioIconPack.PHOSPHOR
            } else {
                StudioIconPack.fromKey(rawIconPack)
            }
            val fontSchemaVersion = obj.optInt("fontSchemaVersion", 1)
            val blurSchemaVersion = obj.optInt("blurSchemaVersion", 1)
            val filterPngSchemaVersion = obj.optInt("filterPngSchemaVersion", 1)
            val legacyFont = obj.optString("appFont", AppFontChoice.RAPIDARROWS.name)
            val rawPrimaryKey = obj.optString("primaryFontKey", "").ifBlank { legacyFont }
            val primaryKey = if (fontSchemaVersion < 2 && rawPrimaryKey == AppFontChoice.ERICA_ONE.name) {
                AppFontChoice.RAPIDARROWS.name
            } else {
                rawPrimaryKey
            }
            val rawSecondaryKey = obj.optString("secondaryFontKey", "").ifBlank { AppFontChoice.RAPIDARROWS.name }
            val secondaryKey = if (fontSchemaVersion < 3 && rawSecondaryKey == AppFontChoice.GOOGLE_SANS.name) {
                AppFontChoice.RAPIDARROWS.name
            } else {
                rawSecondaryKey
            }
            val rawTimerKey = obj.optString("timerFontKey", "").ifBlank { AppFontChoice.RAPIDARROWS.name }
            val timerKey = if (fontSchemaVersion < 3 && rawTimerKey == AppFontChoice.LIBRE_CASLON_CONDENSED.name) {
                AppFontChoice.RAPIDARROWS.name
            } else {
                rawTimerKey
            }
            val parsedShowCardBlur = if (blurSchemaVersion < 3) {
                true
            } else {
                obj.optBoolean("showCardBlur", true)
            }
            val parsedHideFilterSavePngButtons = if (filterPngSchemaVersion < 2) {
                true
            } else {
                obj.optBoolean("hideFilterSavePngButtons", true)
            }
            val themeSchemaVersion = obj.optInt("themeSchemaVersion", 1)
            val rawThemeMode = obj.optString("themeMode", AppThemeMode.ADAPTIVE_CARD_AUTO.name)
            val parsedThemeMode = if (themeSchemaVersion < 2 && rawThemeMode == AppThemeMode.OBSIDIAN.name) {
                AppThemeMode.ADAPTIVE_CARD_AUTO
            } else {
                AppThemeMode.fromKey(rawThemeMode)
            }
            val languageSchemaVersion = obj.optInt("languageSchemaVersion", 1)
            val hasStoredLanguage = obj.has("language") && obj.optString("language", "").isNotBlank()
            val rawLanguage = obj.optString("language", "")
            val parsedFollowSystemLanguage = if (languageSchemaVersion < 2) {
                !hasStoredLanguage || rawLanguage == AppLanguage.ES.name
            } else {
                obj.optBoolean("followSystemLanguage", true)
            }
            val parsedLanguage = if (parsedFollowSystemLanguage) {
                AppLanguage.fromLocale()
            } else {
                AppLanguage.fromKey(rawLanguage)
            }
            StudioSettings(
                themeMode = parsedThemeMode,
                primaryFontKey = primaryKey,
                secondaryFontKey = secondaryKey,
                timerFontKey = timerKey,
                language = parsedLanguage,
                followSystemLanguage = parsedFollowSystemLanguage,
                hideTabLabels = obj.optBoolean("hideTabLabels", true),
                asteriskTabIcons = obj.optBoolean("asteriskTabIcons", true),
                hasChosenTabIconStyle = obj.optBoolean("hasChosenTabIconStyle", false),
                asteriskRoulettePointer = obj.optBoolean("asteriskRoulettePointer", true),
                showHeaderAsteriskWatermark = obj.optBoolean("showHeaderAsteriskWatermark", true),
                animateHeaderAsteriskWatermark = obj.optBoolean("animateHeaderAsteriskWatermark", false),
                soundEnabled = obj.optBoolean("soundEnabled", true),
                showCardPixelation = obj.optBoolean("showCardPixelation", true),
                enabledPixelDims = parsedDims,
                showCardBlur = parsedShowCardBlur,
                blurIntensity = obj.optInt("blurIntensity", 18).coerceIn(6, 40),
                hideFilterSavePngButtons = parsedHideFilterSavePngButtons,
                isAppFullscreen = obj.optBoolean("isAppFullscreen", false),
                enabledTabs = parsedTabs,
                tabOrder = parsedTabOrder,
                lastSelectedTabName = obj.optString("lastSelectedTabName", "REFERENCES").ifBlank { "REFERENCES" },
                enableDoubleReferenceCards = obj.optBoolean("enableDoubleReferenceCards", true),
                showReferenceBlackMargin = obj.optBoolean("showReferenceBlackMargin", false),
                savedAdaptivePalette = parsedSavedPalette,
                customTabNames = parsedTabNames,
                rouletteShowDividers = obj.optBoolean("rouletteShowDividers", true),
                rouletteShape = RouletteShapeMode.fromKey(obj.optString("rouletteShape", RouletteShapeMode.WAVY.name)),
                rouletteSyncCardColors = obj.optBoolean("rouletteSyncCardColors", false),
                hideReferenceTimer = obj.optBoolean("hideReferenceTimer", false),
                refCustomTimerSeconds = obj.optInt("refCustomTimerSeconds", 0).coerceIn(0, 10800),
                uiWidthDpOverride = obj.optInt("uiWidthDpOverride", 0).let { if (it == 0) 0 else it.coerceIn(360, 600) },
                enableFbx3dImport = obj.optBoolean("enableFbx3dImport", false),
                organizerViewModeName = obj.optString("organizerViewModeName", "GRID_COMPACT").ifBlank { "GRID_COMPACT" },
                characterPaletteRatio = obj.optDouble("characterPaletteRatio", 0.50).toFloat().coerceIn(0.18f, 0.52f),
                characterPanelRatio = obj.optDouble("characterPanelRatio", 0.58).toFloat().coerceIn(0.30f, 0.74f),
                organizerRealAspectRatio = obj.optBoolean("organizerRealAspectRatio", false),
                organizerGridCellDp = obj.optDouble("organizerGridCellDp", 124.0).toFloat().coerceIn(72f, 260f),
                boardZoomIndicatorMode = BoardZoomIndicatorMode.fromKey(obj.optString("boardZoomIndicatorMode", BoardZoomIndicatorMode.OFF.name)),
                ultraPerformanceMode = obj.optBoolean("ultraPerformanceMode", false),
                perfStrictViewportCulling = obj.optBoolean("perfStrictViewportCulling", true),
                perfDistantCompressionLevel = obj.optInt("perfDistantCompressionLevel", 2).coerceIn(0, 2),
                perfCompressionPercent = if (obj.has("perfCompressionPercent")) {
                    obj.optInt("perfCompressionPercent", 80).coerceIn(0, 100)
                } else {
                    when (obj.optInt("perfDistantCompressionLevel", 2).coerceIn(0, 2)) {
                        0 -> 0
                        1 -> 50
                        else -> 80
                    }
                },
                perfImageAntialiasing = obj.optBoolean("perfImageAntialiasing", true),
                perfMaxTexturePx = obj.optInt("perfMaxTexturePx", 1024).coerceIn(512, 2048),
                perfPauseAnimatedBoardItems = obj.optBoolean("perfPauseAnimatedBoardItems", true),
                perfForceRgb565 = obj.optBoolean("perfForceRgb565", true),
                perfDeferDecodeWhileMoving = obj.optBoolean("perfDeferDecodeWhileMoving", true),
                perfDisableCanvasEffects = obj.optBoolean("perfDisableCanvasEffects", true),
                perfReduceAppAnimations = obj.optBoolean("perfReduceAppAnimations", true),
                keepScreenOn = obj.optBoolean("keepScreenOn", true),
                tabCustomThemes = parsedTabCustomThemes,
                savedThemes = parsedSavedThemes,
                globalCustomTheme = parsedGlobalCustomTheme,
                iconPack = parsedIconPack
            )
        }.getOrElse { StudioSettings() }
    }

    private suspend fun write(settings: StudioSettings) = withContext(Dispatchers.IO) {
        runCatching {
            file.parentFile?.mkdirs()
            val obj = JSONObject().apply {
                put("themeMode", settings.themeMode.name)
                put("primaryFontKey", settings.primaryFontKey)
                put("secondaryFontKey", settings.secondaryFontKey)
                put("timerFontKey", settings.timerFontKey)
                put("language", settings.language.name)
                put("followSystemLanguage", settings.followSystemLanguage)
                put("hideTabLabels", settings.hideTabLabels)
                put("asteriskTabIcons", settings.asteriskTabIcons)
                put("hasChosenTabIconStyle", settings.hasChosenTabIconStyle)
                put("asteriskRoulettePointer", settings.asteriskRoulettePointer)
                put("showHeaderAsteriskWatermark", settings.showHeaderAsteriskWatermark)
                put("animateHeaderAsteriskWatermark", settings.animateHeaderAsteriskWatermark)
                put("soundEnabled", settings.soundEnabled)
                put("showCardPixelation", settings.showCardPixelation)
                put("enabledPixelDims", JSONArray(settings.enabledPixelDims))
                put("showCardBlur", settings.showCardBlur)
                put("blurIntensity", settings.blurIntensity)
                put("hideFilterSavePngButtons", settings.hideFilterSavePngButtons)
                put("isAppFullscreen", settings.isAppFullscreen)
                put("enabledTabs", JSONArray(settings.enabledTabs.toList()))
                put("tabOrder", JSONArray(normalizeTabOrder(settings.tabOrder)))
                put("lastSelectedTabName", settings.lastSelectedTabName)
                put("enableDoubleReferenceCards", settings.enableDoubleReferenceCards)
                put("showReferenceBlackMargin", settings.showReferenceBlackMargin)
                settings.savedAdaptivePalette?.let { sp ->
                    put("savedAdaptivePalette", JSONObject().apply {
                        put("primaryHex", sp.primaryHex)
                        put("primaryContainerHex", sp.primaryContainerHex)
                        put("secondaryHex", sp.secondaryHex)
                        put("backgroundHex", sp.backgroundHex)
                        put("surfaceHex", sp.surfaceHex)
                        put("cardHex", sp.cardHex)
                        put("cardElevatedHex", sp.cardElevatedHex)
                        put("borderHex", sp.borderHex)
                        put("isLight", sp.isLight)
                    })
                }
                if (settings.customTabNames.isNotEmpty()) {
                    put("customTabNames", JSONObject(settings.customTabNames))
                }
                put("rouletteShowDividers", settings.rouletteShowDividers)
                put("rouletteShape", settings.rouletteShape.name)
                put("rouletteSyncCardColors", settings.rouletteSyncCardColors)
                put("hideReferenceTimer", settings.hideReferenceTimer)
                put("refCustomTimerSeconds", settings.refCustomTimerSeconds)
                put("uiWidthDpOverride", settings.uiWidthDpOverride)
                put("enableFbx3dImport", settings.enableFbx3dImport)
                put("organizerViewModeName", settings.organizerViewModeName)
                put("characterPaletteRatio", settings.characterPaletteRatio.toDouble())
                put("characterPanelRatio", settings.characterPanelRatio.toDouble())
                put("organizerRealAspectRatio", settings.organizerRealAspectRatio)
                put("organizerGridCellDp", settings.organizerGridCellDp.toDouble())
                put("boardZoomIndicatorMode", settings.boardZoomIndicatorMode.name)
                put("ultraPerformanceMode", settings.ultraPerformanceMode)
                put("perfStrictViewportCulling", settings.perfStrictViewportCulling)
                put("perfDistantCompressionLevel", settings.perfDistantCompressionLevel.coerceIn(0, 2))
                put("perfCompressionPercent", settings.perfCompressionPercent.coerceIn(0, 100))
                put("perfImageAntialiasing", settings.perfImageAntialiasing)
                put("perfMaxTexturePx", settings.perfMaxTexturePx.coerceIn(512, 2048))
                put("perfPauseAnimatedBoardItems", settings.perfPauseAnimatedBoardItems)
                put("perfForceRgb565", settings.perfForceRgb565)
                put("perfDeferDecodeWhileMoving", settings.perfDeferDecodeWhileMoving)
                put("perfDisableCanvasEffects", settings.perfDisableCanvasEffects)
                put("perfReduceAppAnimations", settings.perfReduceAppAnimations)
                put("keepScreenOn", settings.keepScreenOn)
                if (settings.tabCustomThemes.isNotEmpty()) {
                    put("tabCustomThemes", JSONObject().apply {
                        settings.tabCustomThemes.forEach { (tabKey, data) ->
                            put(tabKey, tabCustomThemeToJson(data))
                        }
                    })
                }
                if (settings.savedThemes.isNotEmpty()) {
                    put("savedThemes", JSONArray().apply {
                        settings.savedThemes.forEach { item ->
                            put(JSONObject().apply {
                                put("id", item.id)
                                put("name", item.name)
                                put("source", item.source)
                                put("themeData", tabCustomThemeToJson(item.themeData))
                            })
                        }
                    })
                }
                settings.globalCustomTheme?.let { globalTheme ->
                    put("globalCustomTheme", tabCustomThemeToJson(globalTheme))
                }
                put("iconPack", settings.iconPack.name)
                put("iconPackSchemaVersion", 2)
                put("tabsSchemaVersion", 6)
                put("themeSchemaVersion", 2)
                put("languageSchemaVersion", 2)
                put("fontSchemaVersion", 3)
                put("blurSchemaVersion", 3)
                put("filterPngSchemaVersion", 2)
                put("pixelDimsSchemaVersion", 2)
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(obj.toString())
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun parseTabCustomThemeJson(tObj: JSONObject): TabCustomThemeData =
        TabCustomThemeData(
            enabled = tObj.optBoolean("enabled", false),
            isLight = tObj.optBoolean("isLight", false),
            primaryHex = tObj.optString("primaryHex", "#E0E1E6").ifBlank { "#E0E1E6" },
            secondaryHex = tObj.optString("secondaryHex", "#B3B5BC").ifBlank { "#B3B5BC" },
            backgroundHex = tObj.optString("backgroundHex", "#141519").ifBlank { "#141519" },
            surfaceHex = tObj.optString("surfaceHex", "#1C1D22").ifBlank { "#1C1D22" },
            cardHex = tObj.optString("cardHex", "#25272E").ifBlank { "#25272E" },
            textHex = tObj.optString("textHex", "#F3F4F7").ifBlank { "#F3F4F7" },
            borderHex = tObj.optString("borderHex", "#3A3C46").ifBlank { "#3A3C46" },
            primaryFontKey = tObj.optString("primaryFontKey", ""),
            secondaryFontKey = tObj.optString("secondaryFontKey", "")
        )

    private fun tabCustomThemeToJson(data: TabCustomThemeData): JSONObject =
        JSONObject().apply {
            put("enabled", data.enabled)
            put("isLight", data.isLight)
            put("primaryHex", data.primaryHex)
            put("secondaryHex", data.secondaryHex)
            put("backgroundHex", data.backgroundHex)
            put("surfaceHex", data.surfaceHex)
            put("cardHex", data.cardHex)
            put("textHex", data.textHex)
            put("borderHex", data.borderHex)
            put("primaryFontKey", data.primaryFontKey)
            put("secondaryFontKey", data.secondaryFontKey)
        }
}
