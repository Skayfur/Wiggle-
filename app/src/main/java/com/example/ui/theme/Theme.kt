package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.data.SavedAdaptivePaletteData
import com.example.data.TabCustomThemeData
import com.example.model.toComposeColorOrNull

private val WiggleDarkScheme = darkColorScheme(
    primary = StudioGrayAccent,
    onPrimary = OnStudioGrayAccent,
    primaryContainer = StudioGrayContainer,
    onPrimaryContainer = OnStudioGrayContainer,
    secondary = StudioSilver,
    onSecondary = OnStudioSilver,
    secondaryContainer = StudioSilverContainer,
    onSecondaryContainer = OnStudioSilverContainer,
    tertiary = StudioPewter,
    onTertiary = Color(0xFF14151A),
    tertiaryContainer = StudioPewterContainer,
    onTertiaryContainer = OnStudioPewterContainer,
    background = ProcreateCanvas,
    onBackground = ProcreateTextPrimary,
    surface = ProcreatePanel,
    onSurface = ProcreateTextPrimary,
    surfaceVariant = ProcreateCard,
    onSurfaceVariant = ProcreateTextMuted,
    surfaceContainerLowest = ProcreateCanvas,
    surfaceContainerLow = ProcreatePanel,
    surfaceContainer = ProcreateCard,
    surfaceContainerHigh = ProcreateCardElevated,
    surfaceContainerHighest = Color(0xFF34343F),
    outline = ProcreateTextMuted,
    outlineVariant = ProcreateBorder,
    error = StudioError,
    onError = Color(0xFF3B080A),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WiggleAmoledScheme = darkColorScheme(
    primary = Color(0xFFE6E8EE),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1E1E24),
    onPrimaryContainer = Color(0xFFF3F4F7),
    secondary = Color(0xFFB4B6C0),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF15151B),
    onSecondaryContainer = Color(0xFFE0E2EA),
    tertiary = Color(0xFF8A8D99),
    onTertiary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF3F4F7),
    surface = Color(0xFF08080C),
    onSurface = Color(0xFFF3F4F7),
    surfaceVariant = Color(0xFF111117),
    onSurfaceVariant = Color(0xFF9C9EA9),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF08080C),
    surfaceContainer = Color(0xFF111117),
    surfaceContainerHigh = Color(0xFF1A1A22),
    surfaceContainerHighest = Color(0xFF24242E),
    outline = Color(0xFF7D808D),
    outlineVariant = Color(0xFF282832),
    error = StudioError,
    onError = Color(0xFF3B080A),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WiggleDarkGrayScheme = darkColorScheme(
    primary = Color(0xFFE0E1E6),
    onPrimary = Color(0xFF1A1B1E),
    primaryContainer = Color(0xFF383A40),
    onPrimaryContainer = Color(0xFFF0F1F4),
    secondary = Color(0xFFB3B5BC),
    onSecondary = Color(0xFF1E1F23),
    secondaryContainer = Color(0xFF2E3036),
    onSecondaryContainer = Color(0xFFE3E4EA),
    tertiary = Color(0xFF8C8E96),
    onTertiary = Color(0xFF18191C),
    background = Color(0xFF1B1C1F),
    onBackground = Color(0xFFF2F3F6),
    surface = Color(0xFF222327),
    onSurface = Color(0xFFF2F3F6),
    surfaceVariant = Color(0xFF2B2D32),
    onSurfaceVariant = Color(0xFFACAEC0),
    surfaceContainerLowest = Color(0xFF16171A),
    surfaceContainerLow = Color(0xFF222327),
    surfaceContainer = Color(0xFF2B2D32),
    surfaceContainerHigh = Color(0xFF34363C),
    surfaceContainerHighest = Color(0xFF3E4047),
    outline = Color(0xFF8F929E),
    outlineVariant = Color(0xFF40424A),
    error = StudioError,
    onError = Color(0xFF3B080A),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WiggleSlateScheme = darkColorScheme(
    primary = Color(0xFFE3E5EC),
    onPrimary = Color(0xFF1B1D23),
    primaryContainer = Color(0xFF3C404D),
    onPrimaryContainer = Color(0xFFF0F1F5),
    secondary = Color(0xFFB5B8C4),
    onSecondary = Color(0xFF1E2026),
    secondaryContainer = Color(0xFF323642),
    onSecondaryContainer = Color(0xFFE5E7EE),
    tertiary = Color(0xFF8C909E),
    onTertiary = Color(0xFF191B20),
    background = Color(0xFF2A2D36),
    onBackground = Color(0xFFF4F5F8),
    surface = Color(0xFF313540),
    onSurface = Color(0xFFF4F5F8),
    surfaceVariant = Color(0xFF3A3F4B),
    onSurfaceVariant = Color(0xFFB8BCC9),
    surfaceContainerLowest = Color(0xFF24272F),
    surfaceContainerLow = Color(0xFF313540),
    surfaceContainer = Color(0xFF393E4A),
    surfaceContainerHigh = Color(0xFF434957),
    surfaceContainerHighest = Color(0xFF4D5363),
    outline = Color(0xFF969AA8),
    outlineVariant = Color(0xFF505566),
    error = StudioError,
    onError = Color(0xFF3B080A),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val WiggleLightScheme = lightColorScheme(
    primary = Color(0xFF3D3E47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E4EA),
    onPrimaryContainer = Color(0xFF18191E),
    secondary = Color(0xFF5D5F6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E9EE),
    onSecondaryContainer = Color(0xFF202127),
    tertiary = Color(0xFF767885),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightPanel,
    onSurface = LightInk,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightPanel,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = LightCard,
    surfaceContainerHigh = Color(0xFFE2E2E8),
    outline = LightInkMuted,
    outlineVariant = LightBorder
)

private fun buildAdaptiveScheme(adaptive: AdaptiveCardPalette?, lightFallback: Boolean = false): ColorScheme {
    if (adaptive == null) return if (lightFallback) WiggleLightScheme else WiggleDarkScheme
    val lum = 0.299f * adaptive.primary.red + 0.587f * adaptive.primary.green + 0.114f * adaptive.primary.blue
    val onPrimary = if (lum > 0.62f) Color(0xFF111216) else Color(0xFFF6F7FA)
    if (adaptive.isLight) {
        return lightColorScheme(
            primary = adaptive.primary,
            onPrimary = onPrimary,
            primaryContainer = adaptive.primaryContainer,
            onPrimaryContainer = Color(0xFF14151B),
            secondary = adaptive.secondary,
            onSecondary = Color.White,
            secondaryContainer = adaptive.card,
            onSecondaryContainer = Color(0xFF1B1D24),
            tertiary = adaptive.secondary,
            onTertiary = Color.White,
            background = adaptive.background,
            onBackground = Color(0xFF14151B),
            surface = adaptive.surface,
            onSurface = Color(0xFF14151B),
            surfaceVariant = adaptive.card,
            onSurfaceVariant = Color(0xFF535664),
            surfaceContainerLowest = adaptive.surface,
            surfaceContainerLow = adaptive.background,
            surfaceContainer = adaptive.card,
            surfaceContainerHigh = adaptive.cardElevated,
            surfaceContainerHighest = adaptive.cardElevated,
            outline = Color(0xFF707484),
            outlineVariant = adaptive.border
        )
    }
    return darkColorScheme(
        primary = adaptive.primary,
        onPrimary = onPrimary,
        primaryContainer = adaptive.primaryContainer,
        onPrimaryContainer = Color(0xFFF4F5F8),
        secondary = adaptive.secondary,
        onSecondary = Color(0xFF121318),
        secondaryContainer = adaptive.card,
        onSecondaryContainer = Color(0xFFEAEBF0),
        tertiary = adaptive.secondary,
        onTertiary = Color(0xFF121318),
        background = adaptive.background,
        onBackground = Color(0xFFF3F4F7),
        surface = adaptive.surface,
        onSurface = Color(0xFFF3F4F7),
        surfaceVariant = adaptive.card,
        onSurfaceVariant = Color(0xFFA8AAB8),
        surfaceContainerLowest = adaptive.background,
        surfaceContainerLow = adaptive.surface,
        surfaceContainer = adaptive.card,
        surfaceContainerHigh = adaptive.cardElevated,
        surfaceContainerHighest = adaptive.cardElevated,
        outline = Color(0xFF9396A4),
        outlineVariant = adaptive.border,
        error = StudioError,
        onError = Color(0xFF3B080A),
        errorContainer = StudioErrorContainer,
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

private fun Color.luminanceApprox(): Float =
    0.299f * red + 0.587f * green + 0.114f * blue

internal fun buildCustomTabColorScheme(custom: TabCustomThemeData): ColorScheme {
    val defaultBg = if (custom.isLight) Color(0xFFF6F6F8) else Color(0xFF141519)
    val defaultSurface = if (custom.isLight) Color(0xFFFFFFFF) else Color(0xFF1C1D22)
    val defaultCard = if (custom.isLight) Color(0xFFECEEF3) else Color(0xFF25272E)
    val defaultText = if (custom.isLight) Color(0xFF15161B) else Color(0xFFF3F4F7)
    val defaultPrimary = if (custom.isLight) Color(0xFF3D3E47) else Color(0xFFE0E1E6)
    val defaultSecondary = if (custom.isLight) Color(0xFF5D5F6B) else Color(0xFFB3B5BC)
    val defaultBorder = if (custom.isLight) Color(0xFFC9CCD6) else Color(0xFF3A3C46)

    val primary = custom.primaryHex.toComposeColorOrNull() ?: defaultPrimary
    val secondary = custom.secondaryHex.toComposeColorOrNull() ?: defaultSecondary
    val background = custom.backgroundHex.toComposeColorOrNull() ?: defaultBg
    val surface = custom.surfaceHex.toComposeColorOrNull() ?: defaultSurface
    val card = custom.cardHex.toComposeColorOrNull() ?: defaultCard
    val text = custom.textHex.toComposeColorOrNull() ?: defaultText
    val border = custom.borderHex.toComposeColorOrNull() ?: defaultBorder

    val onPrimary = if (primary.luminanceApprox() > 0.58f) Color(0xFF111216) else Color(0xFFF8F9FA)
    val onSecondary = if (secondary.luminanceApprox() > 0.58f) Color(0xFF111216) else Color(0xFFF8F9FA)
    val mutedText = lerp(text, background, 0.36f)
    val outline = lerp(border, text, 0.30f)

    return if (custom.isLight) {
        val primaryContainer = lerp(primary, surface, 0.78f)
        val onPrimaryContainer = lerp(primary, Color(0xFF111216), 0.70f)
        val secondaryContainer = lerp(secondary, surface, 0.80f)
        val cardHigh = lerp(card, surface, 0.45f)
        val cardHighest = lerp(card, text, 0.10f)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = secondary,
            onTertiary = onSecondary,
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = text,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = card,
            onSurfaceVariant = mutedText,
            surfaceContainerLowest = surface,
            surfaceContainerLow = background,
            surfaceContainer = card,
            surfaceContainerHigh = cardHigh,
            surfaceContainerHighest = cardHighest,
            outline = outline,
            outlineVariant = border,
            error = StudioError,
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
    } else {
        val primaryContainer = lerp(primary, background, 0.72f)
        val onPrimaryContainer = lerp(primary, Color.White, 0.72f)
        val secondaryContainer = lerp(secondary, background, 0.75f)
        val cardHigh = lerp(card, Color.White, 0.08f)
        val cardHighest = lerp(card, Color.White, 0.14f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = secondary,
            onTertiary = onSecondary,
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = text,
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = card,
            onSurfaceVariant = mutedText,
            surfaceContainerLowest = background,
            surfaceContainerLow = surface,
            surfaceContainer = card,
            surfaceContainerHigh = cardHigh,
            surfaceContainerHighest = cardHighest,
            outline = outline,
            outlineVariant = border,
            error = StudioError,
            onError = Color(0xFF3B080A),
            errorContainer = StudioErrorContainer,
            onErrorContainer = Color(0xFFFFDAD6)
        )
    }
}

val WiggleShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WiggleTheme(
    themeMode: AppThemeMode = AppThemeMode.ADAPTIVE_CARD_AUTO,
    primaryFontFamily: FontFamily = PlusJakartaFamily,
    secondaryFontFamily: FontFamily = PlusJakartaFamily,
    adaptivePalette: AdaptiveCardPalette? = null,
    savedAdaptivePalette: SavedAdaptivePaletteData? = null,
    customTabTheme: TabCustomThemeData? = null,
    globalCustomTheme: TabCustomThemeData? = null,
    systemInDarkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val savedPalette = remember(savedAdaptivePalette) {
        savedAdaptivePalette?.toAdaptiveCardPalette()
    }
    val colorScheme = remember(themeMode, adaptivePalette, savedPalette, customTabTheme, globalCustomTheme, systemInDarkTheme) {
        if (customTabTheme != null && customTabTheme.enabled) {
            buildCustomTabColorScheme(customTabTheme)
        } else {
            when (themeMode) {
                AppThemeMode.OBSIDIAN -> WiggleDarkScheme
                AppThemeMode.AMOLED -> WiggleAmoledScheme
                AppThemeMode.DARK_GRAY -> WiggleDarkGrayScheme
                AppThemeMode.SLATE -> WiggleSlateScheme
                AppThemeMode.PAPER -> WiggleLightScheme
                AppThemeMode.ADAPTIVE_CARD_AUTO -> buildAdaptiveScheme(adaptivePalette, lightFallback = !systemInDarkTheme)
                AppThemeMode.ADAPTIVE_CARD -> buildAdaptiveScheme(adaptivePalette, lightFallback = false)
                AppThemeMode.ADAPTIVE_CARD_LIGHT -> buildAdaptiveScheme(adaptivePalette, lightFallback = true)
                AppThemeMode.SAVED_ADAPTIVE -> buildAdaptiveScheme(savedPalette ?: adaptivePalette, lightFallback = savedPalette?.isLight ?: false)
                AppThemeMode.CUSTOM_SAVED -> if (globalCustomTheme != null) {
                    buildCustomTabColorScheme(globalCustomTheme)
                } else {
                    WiggleDarkScheme
                }
            }
        }
    }

    val typography = remember(primaryFontFamily, secondaryFontFamily) {
        buildWiggleTypography(
            bodyFamily = secondaryFontFamily,
            displayFamily = primaryFontFamily
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = WiggleShapes,
        content = content
    )
}
