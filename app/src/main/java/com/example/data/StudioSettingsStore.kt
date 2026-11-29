package com.example.data

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.model.ImportedFontItem
import com.example.model.StudioFontOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class AppThemeMode(val labelEs: String, val subtitleEs: String) {
    OBSIDIAN("Obsidiana", "Oscuro profundo"),
    AMOLED("AMOLED", "Negro puro"),
    DARK_GRAY("Gris oscuro", "Grafito mate"),
    SLATE("Pizarra", "Gris neutro"),
    PAPER("Papel", "Claro de estudio"),
    ADAPTIVE_CARD("Adaptativo", "Colores de tarjeta");

    companion object {
        fun fromKey(raw: String): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: OBSIDIAN
    }
}

enum class AppFontChoice(
    val displayName: String,
    val fontFamily: FontFamily
) {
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

fun resolveUiFontFamily(
    fontKey: String,
    importedFonts: List<ImportedFontItem>
): FontFamily {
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
    importedFonts: List<ImportedFontItem>
): String {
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
    "COLOR",
    "ROULETTE",
    "SETTINGS"
)

val DEFAULT_PIXEL_DIMS: List<Int> = listOf(2, 3, 4, 5)
val ALL_AVAILABLE_PIXEL_DIMS: List<Int> = listOf(2, 3, 4, 5, 6, 8, 12, 16, 24)

data class StudioSettings(
    val themeMode: AppThemeMode = AppThemeMode.OBSIDIAN,
    val primaryFontKey: String = AppFontChoice.ERICA_ONE.name,
    val secondaryFontKey: String = AppFontChoice.GOOGLE_SANS.name,
    val timerFontKey: String = AppFontChoice.LIBRE_CASLON_CONDENSED.name,
    val language: AppLanguage = AppLanguage.ES,
    val hideTabLabels: Boolean = true,
    val asteriskTabIcons: Boolean = true,
    val asteriskRoulettePointer: Boolean = true,
    val showHeaderAsteriskWatermark: Boolean = true,
    val soundEnabled: Boolean = true,
    val showCardPixelation: Boolean = true,
    val enabledPixelDims: List<Int> = DEFAULT_PIXEL_DIMS,
    val showCardBlur: Boolean = true,
    val blurIntensity: Int = 18,
    val isAppFullscreen: Boolean = false,
    val enabledTabs: Set<String> = ALL_DEFAULT_TABS
)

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
            val tabsArr = obj.optJSONArray("enabledTabs")
            val parsedTabs = if (tabsArr != null) {
                buildSet {
                    for (i in 0 until tabsArr.length()) {
                        add(tabsArr.optString(i))
                    }
                    add("SETTINGS")
                }
            } else {
                ALL_DEFAULT_TABS
            }
            val dimsArr = obj.optJSONArray("enabledPixelDims")
            val parsedDims = if (dimsArr != null) {
                buildList {
                    for (i in 0 until dimsArr.length()) {
                        val v = dimsArr.optInt(i, -1)
                        if (v in ALL_AVAILABLE_PIXEL_DIMS) add(v)
                    }
                }.distinct().sorted().ifEmpty { DEFAULT_PIXEL_DIMS }
            } else {
                DEFAULT_PIXEL_DIMS
            }
            val legacyFont = obj.optString("appFont", AppFontChoice.ERICA_ONE.name)
            val primaryKey = obj.optString("primaryFontKey", "").ifBlank { legacyFont }
            val secondaryKey = obj.optString("secondaryFontKey", "").ifBlank { AppFontChoice.GOOGLE_SANS.name }
            val timerKey = obj.optString("timerFontKey", "").ifBlank { AppFontChoice.LIBRE_CASLON_CONDENSED.name }
            StudioSettings(
                themeMode = AppThemeMode.fromKey(obj.optString("themeMode", AppThemeMode.OBSIDIAN.name)),
                primaryFontKey = primaryKey,
                secondaryFontKey = secondaryKey,
                timerFontKey = timerKey,
                language = AppLanguage.fromKey(obj.optString("language", AppLanguage.ES.name)),
                hideTabLabels = obj.optBoolean("hideTabLabels", true),
                asteriskTabIcons = obj.optBoolean("asteriskTabIcons", true),
                asteriskRoulettePointer = obj.optBoolean("asteriskRoulettePointer", true),
                showHeaderAsteriskWatermark = obj.optBoolean("showHeaderAsteriskWatermark", true),
                soundEnabled = obj.optBoolean("soundEnabled", true),
                showCardPixelation = obj.optBoolean("showCardPixelation", true),
                enabledPixelDims = parsedDims,
                showCardBlur = obj.optBoolean("showCardBlur", true),
                blurIntensity = obj.optInt("blurIntensity", 18).coerceIn(6, 40),
                isAppFullscreen = obj.optBoolean("isAppFullscreen", false),
                enabledTabs = parsedTabs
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
                put("hideTabLabels", settings.hideTabLabels)
                put("asteriskTabIcons", settings.asteriskTabIcons)
                put("asteriskRoulettePointer", settings.asteriskRoulettePointer)
                put("showHeaderAsteriskWatermark", settings.showHeaderAsteriskWatermark)
                put("soundEnabled", settings.soundEnabled)
                put("showCardPixelation", settings.showCardPixelation)
                put("enabledPixelDims", JSONArray(settings.enabledPixelDims))
                put("showCardBlur", settings.showCardBlur)
                put("blurIntensity", settings.blurIntensity)
                put("isAppFullscreen", settings.isAppFullscreen)
                put("enabledTabs", JSONArray(settings.enabledTabs.toList()))
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(obj.toString())
            tmp.renameTo(file)
        }
    }
}
