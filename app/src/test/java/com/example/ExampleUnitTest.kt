package com.example

import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.ALL_DEFAULT_TABS
import com.example.data.AppFontChoice
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.StudioSettings
import com.example.data.stringsForLanguage
import com.example.model.BoardImageItem
import com.example.model.ReferencePixelMode
import com.example.model.ShapeFillMode
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextPositionMode
import com.example.model.adjustPerCharStylesForTextEdit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultStudioSettings_areConsistent() {
        val defaults = StudioSettings()
        assertEquals(AppThemeMode.OBSIDIAN, defaults.themeMode)
        assertEquals(AppFontChoice.ERICA_ONE.name, defaults.primaryFontKey)
        assertEquals(AppFontChoice.GOOGLE_SANS.name, defaults.secondaryFontKey)
        assertEquals(AppFontChoice.LIBRE_CASLON_CONDENSED.name, defaults.timerFontKey)
        assertTrue(defaults.asteriskTabIcons)
        assertTrue(defaults.asteriskRoulettePointer)
        assertTrue(defaults.showHeaderAsteriskWatermark)
        assertEquals(DEFAULT_PIXEL_DIMS, defaults.enabledPixelDims)
        assertTrue(9 <= ALL_AVAILABLE_PIXEL_DIMS.size)
        assertTrue(defaults.showCardBlur)
        assertEquals(18, defaults.blurIntensity)
        assertEquals(ALL_DEFAULT_TABS, defaults.enabledTabs)
        assertTrue(StudioTab.SETTINGS.name in defaults.enabledTabs)
    }

    @Test
    fun unifiedPalette_and_textCardDefaults_areConsistent() {
        assertEquals(30, StudioUnifiedPalette.colors30.size)
        val defaultCard = TextCardItem(id = "test", text = "Wiggle")
        assertEquals(1f, defaultCard.aspectRatio, 0.001f)
        assertEquals(0f, defaultCard.shapeCornerPct, 0.0001f)
        assertEquals(0f, TextCardShapeLayer().cornerPct, 0.0001f)
        assertTrue(defaultCard.perCharColors.isEmpty())
        assertTrue(defaultCard.perCharBold.isEmpty())
        assertTrue(defaultCard.perCharItalic.isEmpty())
        assertTrue(defaultCard.perCharUnderlined.isEmpty())
        assertTrue(defaultCard.perCharFontKeys.isEmpty())
    }

    @Test
    fun adjustPerCharStylesForTextEdit_preservesUnchangedSuffixIndices() {
        // Original: "ABCD" -> index 0 (#111111, bold=true), 1 (#222222), 2 (#333333), 3 (#444444)
        val scales = listOf(1.0f, 1.2f, 1.5f, 2.0f)
        val colors = listOf("#111111", "#222222", "#333333", "#444444")
        val bold = listOf(true, false, false, true)
        val italic = listOf(false, true, false, false)
        val underlined = listOf(false, false, true, false)
        val fontKeys = listOf("", "SYNE", "", "PACIFICO")

        // Delete 'B' at index 1 -> "ACD": C and D keep their original styles
        val afterDelete = adjustPerCharStylesForTextEdit(
            oldText = "ABCD",
            newText = "ACD",
            scales = scales,
            colors = colors,
            bold = bold,
            italic = italic,
            underlined = underlined,
            fontKeys = fontKeys
        )
        assertEquals(listOf("#111111", "#333333", "#444444"), afterDelete.colors)
        assertEquals(listOf(1.0f, 1.5f, 2.0f), afterDelete.scales)
        assertEquals(listOf(true, false, true), afterDelete.bold)
        assertEquals(listOf("", "", "PACIFICO"), afterDelete.fontKeys)

        // Insert "XY" after 'A' in "ACD" -> "AXYCD": XY inherit index 0, C/D stay #333333/#444444
        val afterInsert = adjustPerCharStylesForTextEdit(
            oldText = "ACD",
            newText = "AXYCD",
            scales = afterDelete.scales,
            colors = afterDelete.colors,
            bold = afterDelete.bold,
            italic = afterDelete.italic,
            underlined = afterDelete.underlined,
            fontKeys = afterDelete.fontKeys
        )
        assertEquals(listOf("#111111", "#111111", "#111111", "#333333", "#444444"), afterInsert.colors)
        assertEquals(listOf(true, true, true, false, true), afterInsert.bold)
        assertEquals(listOf("", "", "", "", "PACIFICO"), afterInsert.fontKeys)
    }

    @Test
    fun enumLookups_and_pixelCycling_areSafe() {
        assertEquals(AppThemeMode.OBSIDIAN, AppThemeMode.fromKey("UNKNOWN"))
        assertEquals(AppFontChoice.GOOGLE_SANS, AppFontChoice.fromKey("UNKNOWN"))
        assertEquals(AppLanguage.ES, AppLanguage.fromKey("UNKNOWN"))
        assertEquals(TextPositionMode.CENTER, TextPositionMode.fromKey("UNKNOWN"))
        assertEquals(TextCardShapeType.NONE, TextCardShapeType.fromKey("UNKNOWN"))
        assertEquals(TextCardShapeType.ASTERISK, TextCardShapeType.fromKey("ASTERISK"))
        assertEquals(25, TextCardShapeType.entries.size)
        assertEquals(ShapeFillMode.FILL, ShapeFillMode.fromKey("UNKNOWN"))
        assertEquals(
            listOf(
                ReferencePixelMode.OFF,
                ReferencePixelMode.GRID_2X2,
                ReferencePixelMode.GRID_3X3,
                ReferencePixelMode.GRID_4X4,
                ReferencePixelMode.GRID_5X5
            ),
            ReferencePixelMode.entries
        )
        assertEquals(5, BoardImageItem(id = "1", filePath = "").nextPixelDim())
        assertEquals(16, BoardImageItem(id = "1", filePath = "", pixelDim = 0).nextPixelDim(listOf(2, 5, 8, 16)))
        assertEquals(2, BoardImageItem(id = "1", filePath = "", pixelDim = 5).nextPixelDim(listOf(2, 5, 8, 16)))
        assertEquals(0, BoardImageItem(id = "1", filePath = "", pixelDim = 2).nextPixelDim(listOf(2, 5, 8, 16)))
    }

    @Test
    fun allLanguages_providePopulatedStrings() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue("Missing cards tab for $lang", s.tabCards.isNotBlank())
            assertTrue("Missing board tab for $lang", s.tabBoard.isNotBlank())
            assertTrue("Missing text tab for $lang", s.tabText.isNotBlank())
            assertTrue("Missing color tab for $lang", s.tabColor.isNotBlank())
            assertTrue("Missing roulette tab for $lang", s.tabRoulette.isNotBlank())
            assertTrue("Missing settings tab for $lang", s.tabSettings.isNotBlank())
            assertTrue("Missing asterisk shape for $lang", s.shapeAsterisk.isNotBlank())
            assertTrue("Missing pentagon shape for $lang", s.shapePentagon.isNotBlank())
            assertTrue("Missing heart shape for $lang", s.shapeHeart.isNotBlank())
            assertTrue("Missing ring shape for $lang", s.shapeRing.isNotBlank())
            assertTrue("Missing drag reorder hint for $lang", s.dragReorderHint.isNotBlank())
            assertTrue("Missing watermark title for $lang", s.headerAsteriskWatermarkTitle.isNotBlank())
            assertTrue("Missing blur setting title for $lang", s.blurSettingTitle.isNotBlank())
            assertTrue("Missing text padding label for $lang", s.textPaddingLabel.isNotBlank())
            assertTrue("Missing randomize desc for $lang", s.randomizeStyleDesc.isNotBlank())
            assertTrue("Missing presentation tab for $lang", s.presentationTab.isNotBlank())
            assertTrue("Missing timer font label for $lang", s.timerFontLabel.isNotBlank())
            assertTrue("Missing google fonts title for $lang", s.googleFontsTitle.isNotBlank())
            assertFalse("Unexpected placeholder in themeDarkGray for $lang", s.themeDarkGray.isBlank())
        }
    }
}
