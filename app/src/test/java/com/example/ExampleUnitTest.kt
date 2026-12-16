package com.example

import com.example.audio.StudioSoundCue
import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.ALL_DEFAULT_TABS
import com.example.data.AppFontChoice
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.DEFAULT_TAB_ORDER
import com.example.data.GoogleFontsImporter
import com.example.data.PinterestUrlValidator
import com.example.data.SavedAdaptivePaletteData
import com.example.data.StudioSettings
import com.example.data.defaultPrimaryFontKeyForLanguage
import com.example.data.normalizeTabOrder
import com.example.data.resolveUiFontDisplayName
import com.example.data.localizedName
import com.example.data.stringsForLanguage
import java.net.InetAddress
import java.util.Locale
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.ColorPaletteLibrary
import com.example.model.FAN_STACK_ID
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerSortMode
import com.example.model.OrganizerTag
import com.example.model.OrganizerViewMode
import com.example.model.POMODORO_STACK_ID
import com.example.model.PatternStyleMode
import com.example.model.PixelGridSpec
import com.example.model.ReferenceCard
import com.example.model.ReferencePixelMode
import com.example.model.RouletteShapeMode
import com.example.model.ShapeFillMode
import com.example.model.SketchbookFormat
import com.example.model.SketchbookPage
import com.example.model.SketchbookPageFit
import com.example.model.SketchbookPaperPresets
import com.example.model.SketchbookWorkspace
import com.example.model.StudioFontOption
import com.example.model.StudioUnifiedPalette
import com.example.model.TextCardFormatPreset
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextCardTextLayer
import com.example.model.TextPositionMode
import com.example.model.adjustPerCharStylesForTextEdit
import com.example.model.decodePixelGrid
import com.example.model.encodePixelGrid
import com.example.model.formatPixelGridLabel
import com.example.model.isValidPixelGridCode
import com.example.model.naturalCompareStrings
import com.example.model.nextPixelDimInList
import com.example.model.sortOrganizedItems
import com.example.ui.components.SketchbookSpreadSlot
import com.example.ui.components.buildSketchbookSpreadSlots
import com.example.ui.components.computeAspectCropFillSize
import com.example.ui.components.resolvePatternTileSpec
import com.example.ui.components.slotIndexForPage
import com.example.ui.screens.BoardImageLodTier
import com.example.ui.screens.computeBoardImageLod
import com.example.ui.screens.computeSettingsTabVisibility
import com.example.ui.viewmodel.ReferenceSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultStudioSettings_areConsistent() {
        val defaults = StudioSettings()
        assertEquals(AppThemeMode.ADAPTIVE_CARD_AUTO, defaults.themeMode)
        assertEquals(AppFontChoice.RAPIDARROWS.name, defaults.primaryFontKey)
        assertEquals(AppFontChoice.RAPIDARROWS.name, defaults.secondaryFontKey)
        assertEquals(AppFontChoice.RAPIDARROWS.name, defaults.timerFontKey)
        assertTrue(defaults.asteriskTabIcons)
        assertTrue(defaults.asteriskRoulettePointer)
        assertTrue(defaults.showHeaderAsteriskWatermark)
        assertTrue(defaults.enableDoubleReferenceCards)
        assertFalse(defaults.showReferenceBlackMargin)
        assertNull(defaults.savedAdaptivePalette)
        assertTrue(defaults.customTabNames.isEmpty())
        assertEquals(DEFAULT_PIXEL_DIMS, defaults.enabledPixelDims)
        assertTrue(9 <= ALL_AVAILABLE_PIXEL_DIMS.size)
        assertTrue(defaults.showCardBlur)
        assertEquals(18, defaults.blurIntensity)
        assertTrue(defaults.rouletteShowDividers)
        assertEquals(RouletteShapeMode.WAVY, defaults.rouletteShape)
        assertFalse(defaults.rouletteSyncCardColors)
        assertFalse(defaults.hideReferenceTimer)
        assertEquals(0, defaults.refCustomTimerSeconds)
        assertEquals(0, defaults.uiWidthDpOverride)
        assertEquals(ALL_DEFAULT_TABS, defaults.enabledTabs)
        assertEquals(DEFAULT_TAB_ORDER, defaults.tabOrder)
        assertTrue(StudioTab.CHARACTERS.name in defaults.enabledTabs)
        assertTrue(StudioTab.SKETCHBOOK.name in defaults.enabledTabs)
        assertTrue(StudioTab.ORGANIZER.name in defaults.enabledTabs)
        assertTrue(StudioTab.SETTINGS.name in defaults.enabledTabs)
        assertFalse(StudioTab.ROULETTE.name in ALL_DEFAULT_TABS)
        assertFalse(StudioTab.COLOR.name in ALL_DEFAULT_TABS)
        assertFalse(defaults.hasChosenTabIconStyle)
        assertTrue(defaults.followSystemLanguage)
        assertEquals(AppLanguage.fromLocale(), defaults.effectiveLanguage())
        assertEquals(AppLanguage.EN, AppLanguage.fromLocale(Locale.US))
        assertEquals(AppLanguage.ES, AppLanguage.fromLocale(Locale("es", "MX")))
        assertEquals(AppLanguage.PT_BR, AppLanguage.fromLocale(Locale("pt", "BR")))
        assertEquals(AppLanguage.JA, AppLanguage.fromLocale(Locale.JAPAN))
        assertEquals(AppLanguage.ZH, AppLanguage.fromLocale(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.RU, AppLanguage.fromLocale(Locale("ru", "RU")))
        assertEquals(AppLanguage.FR, AppLanguage.fromLocale(Locale.FRANCE))
        assertEquals(AppLanguage.DE, AppLanguage.fromLocale(Locale.GERMANY))
        assertEquals(AppLanguage.IT, AppLanguage.fromLocale(Locale.ITALY))
        assertEquals(AppLanguage.EN, AppLanguage.fromLocale(Locale("ko", "KR")))
        assertEquals(
            AppLanguage.JA,
            defaults.copy(followSystemLanguage = false, language = AppLanguage.JA).effectiveLanguage(Locale.US)
        )
        assertTrue(com.example.ui.viewmodel.SketchbookViewState().shelfIsGridView)
    }

    @Test
    fun unifiedPalette_and_textCardDefaults_areConsistent() {
        assertEquals(30, StudioUnifiedPalette.colors30.size)
        val defaultCard = TextCardItem(id = "test", text = "Wiggle")
        assertEquals(1f, defaultCard.aspectRatio, 0.001f)
        assertEquals(0f, defaultCard.shapeCornerPct, 0.0001f)
        assertEquals(1f, defaultCard.shapeAlpha, 0.0001f)
        assertEquals(0f, TextCardShapeLayer().cornerPct, 0.0001f)
        assertEquals(1f, TextCardShapeLayer().alpha, 0.0001f)
        assertEquals(10, defaultCard.primaryTextZOrder)
        assertNull(defaultCard.textInShapeLayerId)
        assertFalse(defaultCard.textOnCircle)
        assertEquals(0.62f, defaultCard.circleRadiusPct, 0.0001f)
        assertEquals(-90f, defaultCard.circleStartDeg, 0.0001f)
        assertTrue(defaultCard.circleOutward)
        val extraLayer = TextCardTextLayer(id = "layer1", text = "Hello")
        assertEquals(20, extraLayer.zOrder)
        assertNull(extraLayer.textInShapeLayerId)
        assertFalse(extraLayer.textOnCircle)
        assertEquals(0.62f, extraLayer.circleRadiusPct, 0.0001f)
        assertEquals(-90f, extraLayer.circleStartDeg, 0.0001f)
        assertTrue(extraLayer.circleOutward)
        val refCard = ReferenceCard(
            id = "c1",
            filePath = "/tmp/a.png",
            label = "Card 1",
            createdAtMillis = 1L
        )
        assertNull(refCard.secondaryFilePath)
        assertTrue(defaultCard.perCharColors.isEmpty())
        assertTrue(defaultCard.perCharBold.isEmpty())
        assertTrue(defaultCard.perCharItalic.isEmpty())
        assertTrue(defaultCard.perCharUnderlined.isEmpty())
        assertTrue(defaultCard.perCharFontKeys.isEmpty())
        assertFalse(defaultCard.patternEnabled)
        assertEquals(3, defaultCard.patternCols)
        assertEquals(3, defaultCard.patternRows)
        assertFalse(defaultCard.patternStagger)
        val shapeLayer = TextCardShapeLayer()
        assertFalse(shapeLayer.patternEnabled)
        assertEquals(3, shapeLayer.patternCols)
        assertEquals(3, shapeLayer.patternRows)
        assertFalse(shapeLayer.patternStagger)
        assertFalse(extraLayer.patternEnabled)
        assertEquals("stack_pomodoro", POMODORO_STACK_ID)
        assertEquals("stack_fan", FAN_STACK_ID)
        val textRefCard = ReferenceCard(
            id = "tc1",
            filePath = "",
            label = "Prompt",
            createdAtMillis = 2L,
            textCard = defaultCard
        )
        assertEquals("test", textRefCard.textCard?.id)
        val colorLib = ColorPaletteLibrary(id = "collib_default", name = "Principal", updatedAtMillis = 0L)
        assertTrue(colorLib.palettes.isEmpty())

        assertEquals(PatternStyleMode.GRID, PatternStyleMode.fromKey("UNKNOWN", fallbackStagger = false))
        assertEquals(PatternStyleMode.BRICK, PatternStyleMode.fromKey("UNKNOWN", fallbackStagger = true))
        assertEquals(PatternStyleMode.WAVE, PatternStyleMode.fromKey("WAVE"))
        assertEquals(9, PatternStyleMode.entries.size)
        assertEquals(6, TextCardFormatPreset.entries.size)
        assertEquals(5, OrganizerViewMode.entries.size)

        val sbPage = SketchbookPage(id = "p1", filePath = "/tmp/p1.png")
        assertEquals(SketchbookPageFit.FIT, sbPage.fitModeEnum)
        assertFalse(sbPage.isDoubleSpread)
        assertFalse(sbPage.isBlank)
        val blankPage = SketchbookPage(id = "p_blank", filePath = "")
        assertTrue(blankPage.isBlank)
        val sb = SketchbookWorkspace(id = "sb1", title = "Cuaderno 1", pages = listOf(sbPage))
        assertEquals("#272D38", sb.coverColorHex)
        assertEquals(1, sb.pages.size)
        assertEquals(SketchbookFormat.PORTRAIT_3_4, sb.formatEnum)
        assertEquals("#F6F2E9", sb.paperColorHex)
        assertTrue(sb.showPageNumbers)
        assertNull(sb.stackId)
        assertNull(sb.stackTitle)
        assertTrue(SketchbookPaperPresets.colors.size >= 5)
        assertEquals(5, SketchbookFormat.entries.size)
        assertEquals(5, OrganizerSortMode.entries.size)
        assertTrue(StudioSoundCue.entries.contains(StudioSoundCue.PAGE_FLIP))
        assertNull(ReferenceSessionState().transformCardId)

        val folder = OrganizerFolder(id = "f1", name = "Poses", isInternal = true)
        val tag = OrganizerTag(id = "t1", name = "Manos")
        val item = OrganizedImageItem(id = "i1", folderId = folder.id, uriString = "content://img/1", displayName = "hand.png")
        assertTrue(folder.isInternal)
        assertEquals("#38A3D1", tag.colorHex)
        assertTrue(item.tags.isEmpty())
    }

    @Test
    fun sketchbookSpreadSlots_supportCoversAndDoubleSpreads() {
        val emptyBook = SketchbookWorkspace(id = "empty", title = "Empty")
        val emptySlots = buildSketchbookSpreadSlots(emptyBook)
        assertEquals(3, emptySlots.size)
        assertTrue(emptySlots[0] is SketchbookSpreadSlot.FrontCover)
        assertTrue(emptySlots[1] is SketchbookSpreadSlot.PairedPages)
        assertTrue(emptySlots[2] is SketchbookSpreadSlot.BackCover)

        val p1 = SketchbookPage(id = "p1", filePath = "/tmp/1.png")
        val p2 = SketchbookPage(id = "p2", filePath = "/tmp/2.png", isDoubleSpread = true)
        val p3 = SketchbookPage(id = "p3", filePath = "/tmp/3.png", fitMode = SketchbookPageFit.FILL.name)
        val p4 = SketchbookPage(id = "p4", filePath = "/tmp/4.png")
        val book = SketchbookWorkspace(
            id = "b1",
            title = "Mixed",
            formatKey = SketchbookFormat.SQUARE_1_1.name,
            pages = listOf(p1, p2, p3, p4)
        )
        assertEquals(SketchbookFormat.SQUARE_1_1, book.formatEnum)
        val slots = buildSketchbookSpreadSlots(book)
        // FrontCover, Paired(p1, null), Double(p2), Paired(p3, p4), BackCover
        assertEquals(5, slots.size)
        assertTrue(slots[0] is SketchbookSpreadSlot.FrontCover)
        assertTrue(slots[1] is SketchbookSpreadSlot.PairedPages)
        assertTrue(slots[2] is SketchbookSpreadSlot.DoublePage)
        assertTrue(slots[3] is SketchbookSpreadSlot.PairedPages)
        assertTrue(slots[4] is SketchbookSpreadSlot.BackCover)
        assertEquals(2, slotIndexForPage(slots, "p2"))
        assertEquals(3, slotIndexForPage(slots, "p4"))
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
    fun pixelGridEncoding_decoding_and_cycling_areAccurate() {
        assertEquals(4, encodePixelGrid(4, 4))
        assertEquals(PixelGridSpec(4, 4), decodePixelGrid(4))
        assertEquals("4×4", formatPixelGridLabel(4))
        assertTrue(isValidPixelGridCode(4))

        val rect3x5 = encodePixelGrid(3, 5)
        assertEquals(1305, rect3x5)
        assertEquals(PixelGridSpec(3, 5), decodePixelGrid(rect3x5))
        assertEquals("3×5", formatPixelGridLabel(rect3x5))
        assertTrue(isValidPixelGridCode(rect3x5))

        val rect6x7 = encodePixelGrid(6, 7)
        assertEquals(PixelGridSpec(6, 7), decodePixelGrid(rect6x7))
        assertEquals("6×7", formatPixelGridLabel(rect6x7))

        assertFalse(isValidPixelGridCode(0))
        assertFalse(isValidPixelGridCode(1))
        assertFalse(isValidPixelGridCode(101))
        assertEquals("", formatPixelGridLabel(0))

        val customDims = listOf(2, rect3x5, 4, rect6x7)
        // Area descending: 6x7 (42) -> 4x4 (16) -> 3x5 (15) -> 2x2 (4) -> 0
        assertEquals(rect6x7, nextPixelDimInList(0, customDims))
        assertEquals(4, nextPixelDimInList(rect6x7, customDims))
        assertEquals(rect3x5, nextPixelDimInList(4, customDims))
        assertEquals(2, nextPixelDimInList(rect3x5, customDims))
        assertEquals(0, nextPixelDimInList(2, customDims))
    }

    @Test
    fun enumLookups_and_pixelCycling_areSafe() {
        assertEquals(AppThemeMode.ADAPTIVE_CARD_AUTO, AppThemeMode.fromKey("UNKNOWN"))
        assertEquals(AppThemeMode.ADAPTIVE_CARD_AUTO, AppThemeMode.fromKey("ADAPTIVE_CARD_AUTO"))
        assertEquals(AppThemeMode.ADAPTIVE_CARD_LIGHT, AppThemeMode.fromKey("ADAPTIVE_CARD_LIGHT"))
        assertEquals(AppThemeMode.SAVED_ADAPTIVE, AppThemeMode.fromKey("SAVED_ADAPTIVE"))
        val savedPalette = SavedAdaptivePaletteData(
            primaryHex = "#FF6B6B",
            primaryContainerHex = "#442222",
            secondaryHex = "#4ECDC4",
            backgroundHex = "#101014",
            surfaceHex = "#1A1A20",
            cardHex = "#202026",
            cardElevatedHex = "#2A2A32",
            borderHex = "#3A3A44",
            isLight = false
        )
        assertFalse(savedPalette.isLight)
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
        assertEquals(4, RouletteShapeMode.entries.size)
        assertEquals(RouletteShapeMode.WAVY, RouletteShapeMode.fromKey("UNKNOWN"))
        assertEquals(RouletteShapeMode.HEXAGON, RouletteShapeMode.fromKey("HEXAGON"))
        assertEquals(RouletteShapeMode.STAR, RouletteShapeMode.fromKey("STAR"))
    }

    @Test
    fun settingsFontList_deduplicatesKeysWithoutCrash() {
        val builtIn = AppFontChoice.entries.map { it.name to it.displayName }.toMutableList()
        val existingKeys = builtIn.map { it.first }.toHashSet()
        val existingNames = builtIn.map { it.second.lowercase() }.toHashSet()
        StudioFontOption.entries.forEach { opt ->
            if (opt.name !in existingKeys && opt.displayName.lowercase() !in existingNames) {
                builtIn.add(opt.name to opt.displayName)
                existingKeys.add(opt.name)
                existingNames.add(opt.displayName.lowercase())
            }
        }
        val keys = builtIn.map { it.first }
        assertEquals(keys.size, keys.distinct().size)

        assertTrue(AppLanguage.ES.supportsRapidarrows())
        assertTrue(AppLanguage.EN.supportsRapidarrows())
        assertTrue(AppLanguage.PT_BR.supportsRapidarrows())
        assertTrue(AppLanguage.FR.supportsRapidarrows())
        assertTrue(AppLanguage.DE.supportsRapidarrows())
        assertTrue(AppLanguage.IT.supportsRapidarrows())
        assertFalse(AppLanguage.RU.supportsRapidarrows())
        assertFalse(AppLanguage.JA.supportsRapidarrows())
        assertFalse(AppLanguage.ZH.supportsRapidarrows())
        assertEquals(AppFontChoice.RAPIDARROWS.name, defaultPrimaryFontKeyForLanguage(AppLanguage.ES))
        assertEquals(AppFontChoice.GOOGLE_SANS.name, defaultPrimaryFontKeyForLanguage(AppLanguage.JA))
        assertEquals("Rapidarrows Regular", resolveUiFontDisplayName(AppFontChoice.RAPIDARROWS.name, emptyList(), AppLanguage.ES))
        assertEquals("Google Sans", resolveUiFontDisplayName(AppFontChoice.RAPIDARROWS.name, emptyList(), AppLanguage.JA))
        assertEquals("Google Sans", resolveUiFontDisplayName(AppFontChoice.RAPIDARROWS.name, emptyList(), AppLanguage.RU))
        assertEquals("Google Sans", resolveUiFontDisplayName(AppFontChoice.RAPIDARROWS.name, emptyList(), AppLanguage.ZH))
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
            assertTrue("Missing adaptive light theme for $lang", s.extra.themeAdaptiveCardLight.isNotBlank())
            assertTrue("Missing saved adaptive theme for $lang", s.extra.themeSavedAdaptive.isNotBlank())
            assertTrue("Missing save adaptive button for $lang", s.extra.saveAdaptiveThemeBtn.isNotBlank())
            assertTrue("Missing double ref title for $lang", s.extra.doubleRefCardsTitle.isNotBlank())
            assertTrue("Missing ref black margin title for $lang", s.extra.refBlackMarginTitle.isNotBlank())
            assertTrue("Missing rename tab title for $lang", s.extra.renameTabTitle.isNotBlank())
            assertTrue("Missing send to cards for $lang", s.extra.sendToCardsBtn.isNotBlank())
            assertTrue("Missing send to board for $lang", s.extra.sendToBoardBtn.isNotBlank())
            assertTrue("Missing text on circle for $lang", s.extra.textOnCircleLabel.isNotBlank())
            assertTrue("Missing HSB tab for $lang", s.extra.colorHsbTab.isNotBlank())
            assertTrue("Missing RGB tab for $lang", s.extra.colorRgbTab.isNotBlank())
            assertTrue("Missing pick from studio for $lang", s.extra.pickFromStudioLabel.isNotBlank())
            assertTrue("Missing color title for $lang", s.colorTitle.isNotBlank())
            assertTrue("Missing roulette dividers for $lang", s.rouletteDividersTitle.isNotBlank())
            assertTrue("Missing roulette shape label for $lang", s.rouletteShapeLabel.isNotBlank())
            assertTrue("Missing roulette sync card colors for $lang", s.rouletteSyncCardColorsTitle.isNotBlank())
            assertTrue("Missing custom timer title for $lang", s.refCustomTimerTitle.isNotBlank())
            assertTrue("Missing color library title for $lang", s.colorLibraryTitle.isNotBlank())
            assertTrue("Missing color stack swipe hint for $lang", s.colorStackSwipeHint.isNotBlank())
            assertTrue("Missing collage text size for $lang", s.collageTextSizeLabel.isNotBlank())
            assertTrue("Missing collage shape size for $lang", s.collageShapeSizeLabel.isNotBlank())
            assertTrue("Missing pattern label for $lang", s.patternLabel.isNotBlank())
            assertTrue("Missing pomodoro empty hint for $lang", s.pomodoroEmptyHint.isNotBlank())
            assertTrue("Missing sketchbook tab for $lang", s.tabSketchbook.isNotBlank())
            assertTrue("Missing organizer tab for $lang", s.tabOrganizer.isNotBlank())
            assertTrue("Missing sketchbook title for $lang", s.sketchbookTitle.isNotBlank())
            assertTrue("Missing organizer title for $lang", s.organizerTitle.isNotBlank())
            assertTrue("Missing uiWidth title for $lang", s.uiWidthSettingTitle.isNotBlank())
            assertTrue("Missing saved palettes view desc for $lang", s.savedPalettesViewDesc.isNotBlank())
            assertTrue("Missing fan blow button for $lang", s.fanBlowBtn.isNotBlank())
            assertTrue("Missing wave pattern label for $lang", s.patternWave.isNotBlank())
            assertTrue("Missing send to text tab for $lang", s.sendToTextTabBtn.isNotBlank())
            assertTrue("Missing sketchbook settings for $lang", s.sketchbookSettingsTitle.isNotBlank())
            assertTrue("Missing sketchbook format portrait for $lang", s.sketchbookFormatPortrait.isNotBlank())
            assertTrue("Missing sketchbook format square for $lang", s.sketchbookFormatSquare.isNotBlank())
            assertTrue("Missing sketchbook format landscape for $lang", s.sketchbookFormatLandscape.isNotBlank())
            assertTrue("Missing sketchbook format wide for $lang", s.sketchbookFormatWide.isNotBlank())
            assertTrue("Missing sketchbook format pocket for $lang", s.sketchbookFormatPocket.isNotBlank())
            assertTrue("Missing sketchbook paper color for $lang", s.sketchbookPaperColorLabel.isNotBlank())
            assertTrue("Missing sketchbook page numbers for $lang", s.sketchbookPageNumbersLabel.isNotBlank())
            assertTrue("Missing sketchbook front cover for $lang", s.sketchbookFrontCoverLabel.isNotBlank())
            assertTrue("Missing sketchbook back cover for $lang", s.sketchbookBackCoverLabel.isNotBlank())
            assertTrue("Missing sketchbook swap covers for $lang", s.sketchbookSwapCoversBtn.isNotBlank())
            assertTrue("Missing sketchbook fit fill for $lang", s.sketchbookFitFill.isNotBlank())
            assertTrue("Missing sketchbook add text page for $lang", s.sketchbookAddTextPageBtn.isNotBlank())
            assertTrue("Missing sketchbook blank page button for $lang", s.sketchbookBlankPageBtn.isNotBlank())
            assertTrue("Missing sketchbook blank page label for $lang", s.sketchbookBlankPageLabel.isNotBlank())
            assertTrue("Missing sketchbook clear to blank button for $lang", s.sketchbookClearToBlankBtn.isNotBlank())
            assertTrue("Missing sketchbook all fill label for $lang", s.sketchbookAllFillLabel.isNotBlank())
            assertTrue("Missing sketchbook all double label for $lang", s.sketchbookAllDoubleLabel.isNotBlank())
            assertTrue("Missing organizer sort label for $lang", s.organizerSortLabel.isNotBlank())
            assertTrue("Missing organizer sort date desc for $lang", s.organizerSortDateDesc.isNotBlank())
            assertTrue("Missing organizer sort most tags for $lang", s.organizerSortMostTags.isNotBlank())
            assertTrue("Missing text card format label for $lang", s.textCardFormatLabel.isNotBlank())
            assertTrue("Missing pattern rotate90 for $lang", s.patternRotate90Alt.isNotBlank())
            assertTrue("Missing pattern scaleAlt for $lang", s.patternScaleAlt.isNotBlank())
            assertTrue("Missing pattern diagFlip for $lang", s.patternDiagFlip.isNotBlank())
            assertTrue("Missing pattern pinwheel for $lang", s.patternPinwheelAlt.isNotBlank())
            assertTrue("Missing pattern multiShape label for $lang", s.patternMultiShapeLabel.isNotBlank())
            assertTrue("Missing organizer view compact for $lang", s.organizerViewCompact.isNotBlank())
            assertTrue("Missing organizer view folders+images for $lang", s.organizerViewFoldersImages.isNotBlank())
            assertTrue("Missing tab move up desc for $lang", s.tabMoveUpDesc.isNotBlank())
            assertTrue("Missing sketchbook stack with btn for $lang", s.sketchbookStackWithBtn.isNotBlank())
            assertTrue("Missing sketchbook books word for $lang", s.sketchbookBooksWord.isNotBlank())
            assertTrue("Missing sketchbook shelf grid desc for $lang", s.sketchbookShelfGridDesc.isNotBlank())
            assertTrue("Missing sketchbook shelf carousel desc for $lang", s.sketchbookShelfCarouselDesc.isNotBlank())
            assertTrue("Missing pinterest import title for $lang", s.pinterestImportTitle.isNotBlank())
            assertTrue("Missing pinterest import desc for $lang", s.pinterestImportDesc.isNotBlank())
            assertTrue("Missing pinterest url label for $lang", s.pinterestUrlLabel.isNotBlank())
            assertTrue("Missing pinterest invalid url error for $lang", s.pinterestInvalidUrlError.isNotBlank())
            assertTrue("Missing pinterest importing label for $lang", s.pinterestImportingLabel.isNotBlank())
            assertTrue("Missing organizer folder cover title for $lang", s.organizerChooseFolderCoverTitle.isNotBlank())
            assertTrue("Missing organizer clear folder cover btn for $lang", s.organizerClearFolderCoverBtn.isNotBlank())
            assertTrue("Missing board double-tap hint for $lang", s.boardDoubleTapFullscreenHint.isNotBlank())
            assertTrue("Missing organizer delete images title for $lang", s.organizerDeleteImagesTitle.isNotBlank())
            assertTrue("Missing organizer delete images confirm for $lang", s.organizerDeleteImagesConfirm.isNotBlank())
            assertTrue("Missing organizer delete single confirm for $lang", s.organizerDeleteSingleImageConfirm.isNotBlank())
            assertTrue("Missing drive import title for $lang", s.driveImportTitle.isNotBlank())
            assertTrue("Missing drive connect btn for $lang", s.driveConnectBtn.isNotBlank())
            assertTrue("Missing drive connect desc for $lang", s.driveConnectDesc.isNotBlank())
            assertTrue("Missing drive my drive tab for $lang", s.driveMyDriveTab.isNotBlank())
            assertTrue("Missing drive shared tab for $lang", s.driveSharedWithMeTab.isNotBlank())
            assertTrue("Missing drive import folder btn for $lang", s.driveImportFolderBtn.isNotBlank())
            assertTrue("Missing drive import selected btn for $lang", s.driveImportSelectedBtn.isNotBlank())
            assertTrue("Missing drive system picker btn for $lang", s.drivePickSystemFilesBtn.isNotBlank())
            assertTrue("Missing drive cancelled msg for $lang", s.driveAuthCancelledMsg.isNotBlank())
            assertTrue("Missing drive switch account btn for $lang", s.driveSwitchAccountBtn.isNotBlank())
            assertTrue("Missing drive importing label for $lang", s.driveImportingLabel.isNotBlank())
            assertTrue("Missing font list view desc for $lang", s.fontViewListDesc.isNotBlank())
            assertTrue("Missing font grid view desc for $lang", s.fontViewGridDesc.isNotBlank())
            assertTrue("Missing auto language label for $lang", s.languageAutoLabel.isNotBlank())
            assertTrue("Missing fan stack name for $lang", s.fanStackName.isNotBlank())
            assertTrue("Missing pomodoro stack name for $lang", s.pomodoroStackName.isNotBlank())
            assertTrue("Missing default stack name for $lang", s.defaultStackName.isNotBlank())
            assertTrue("Missing default board name for $lang", s.defaultBoardName.isNotBlank())
            assertTrue("Missing default library name for $lang", s.defaultLibraryName.isNotBlank())
            assertTrue("Missing tag anatomy for $lang", s.tagAnatomy.isNotBlank())
            assertTrue("Missing tag color for $lang", s.tagColor.isNotBlank())
            assertTrue("Missing tag poses for $lang", s.tagPoses.isNotBlank())
            assertTrue("Missing tag backgrounds for $lang", s.tagBackgrounds.isNotBlank())
            assertTrue("Missing retry btn for $lang", s.retryBtn.isNotBlank())
            assertTrue("Missing open in browser btn for $lang", s.openInBrowserBtn.isNotBlank())
            assertTrue("Missing blank card label for $lang", s.blankCardLabel.isNotBlank())
            assertTrue("Missing hide ref timer title for $lang", s.hideRefTimerTitle.isNotBlank())
            assertTrue("Missing hide ref timer subtitle for $lang", s.hideRefTimerSubtitle.isNotBlank())
            assertTrue("Missing characters tab for $lang", s.tabCharacters.isNotBlank())
            assertTrue("Missing characters name placeholder for $lang", s.charactersNamePlaceholder.isNotBlank())
            assertTrue("Missing characters desc placeholder for $lang", s.charactersDescPlaceholder.isNotBlank())
            assertTrue("Missing board eyedropper desc for $lang", s.boardEyedropperDesc.isNotBlank())
            assertTrue("Missing onboarding title for $lang", s.onboardingTabIconsTitle.isNotBlank())
            assertTrue("Missing onboarding continue for $lang", s.onboardingContinueBtn.isNotBlank())
        }
        val en = stringsForLanguage(AppLanguage.EN)
        val fanStack = com.example.model.ReferenceStackWorkspace(id = FAN_STACK_ID, name = "Ventilador", updatedAtMillis = 0L)
        assertEquals("Fan", fanStack.localizedName(en))
        assertEquals("My Fan", fanStack.copy(name = "My Fan").localizedName(en))
        val ja = stringsForLanguage(AppLanguage.JA)
        val pomoStack = com.example.model.ReferenceStackWorkspace(id = POMODORO_STACK_ID, name = "Pomodoro", updatedAtMillis = 0L)
        assertEquals("ポモドーロ", pomoStack.localizedName(ja))
        assertEquals("Anatomy", OrganizerTag("tag_anat", "Anatomía").localizedName(en))
        assertEquals("Backgrounds", OrganizerTag("tag_bg", "Fondos").localizedName(en))
        assertEquals("Hands", OrganizerTag("tag_custom", "Hands").localizedName(en))
        assertEquals("Main board", BoardWorkspace("board_default", "Board principal", 0L).localizedName(en))
        assertEquals("Main", ColorPaletteLibrary("collib_default", "Principal", 0L).localizedName(en))
        assertEquals("", TextCardItem(id = "blank", text = "").text)
    }

    @Test
    fun organizerSorting_naturalNamesDatesAndTagsWorkAccurately() {
        assertTrue(naturalCompareStrings("img_2.png", "img_10.png") < 0)
        assertTrue(naturalCompareStrings("2.jpg", "10.jpg") < 0)
        assertTrue(naturalCompareStrings("Ábaco.png", "Bote.png") < 0)
        assertTrue(naturalCompareStrings("Sketch_003", "sketch_12") < 0)

        val a = OrganizedImageItem(id = "a", folderId = "f1", uriString = "u1", displayName = "img_10.png", tags = listOf("t1"), addedAtMillis = 100L)
        val b = OrganizedImageItem(id = "b", folderId = "f1", uriString = "u2", displayName = "img_2.png", tags = listOf("t1", "t2"), addedAtMillis = 300L)
        val c = OrganizedImageItem(id = "c", folderId = "f1", uriString = "u3", displayName = "Árbol_1.png", tags = emptyList(), addedAtMillis = 200L)
        val d = OrganizedImageItem(id = "d", folderId = "f1", uriString = "u4", displayName = "img_1.png", tags = listOf("t1"), addedAtMillis = 200L)
        val items = listOf(a, b, c, d)

        assertEquals(listOf("b", "c", "d", "a"), sortOrganizedItems(items, OrganizerSortMode.DATE_DESC).map { it.id })
        assertEquals(listOf("a", "c", "d", "b"), sortOrganizedItems(items, OrganizerSortMode.DATE_ASC).map { it.id })
        assertEquals(listOf("c", "d", "b", "a"), sortOrganizedItems(items, OrganizerSortMode.NAME_ASC).map { it.id })
        assertEquals(listOf("a", "b", "d", "c"), sortOrganizedItems(items, OrganizerSortMode.NAME_DESC).map { it.id })
        assertEquals(listOf("b", "d", "a", "c"), sortOrganizedItems(items, OrganizerSortMode.MOST_TAGS).map { it.id })
    }

    @Test
    fun newPatternModes_multiShape_formatPresets_and_tabOrderNormalization() {
        val layer = TextCardShapeLayer(
            shapeType = TextCardShapeType.STAR.name,
            extraShapeTypes = listOf(TextCardShapeType.HEART.name, TextCardShapeType.NONE.name, TextCardShapeType.STAR.name)
        )
        assertEquals(
            listOf(TextCardShapeType.STAR, TextCardShapeType.HEART),
            layer.resolvedPatternShapes()
        )

        val rotEven = resolvePatternTileSpec(
            r = 0, c = 0, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.ROTATE_90_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 2
        )
        val rotOdd = resolvePatternTileSpec(
            r = 0, c = 1, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.ROTATE_90_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 2
        )
        assertEquals(0f, rotEven.rotationDeg, 0.01f)
        assertEquals(90f, rotOdd.rotationDeg, 0.01f)
        assertEquals(0, rotEven.shapeIndex)
        assertEquals(1, rotOdd.shapeIndex)

        val scaleAlt = resolvePatternTileSpec(
            r = 1, c = 0, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.SCALE_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 1
        )
        assertEquals(0.62f, scaleAlt.scaleFactor, 0.01f)

        val pin00 = resolvePatternTileSpec(
            r = 0, c = 0, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.PINWHEEL_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 1
        )
        val pin01 = resolvePatternTileSpec(
            r = 0, c = 1, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.PINWHEEL_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 1
        )
        val pin11 = resolvePatternTileSpec(
            r = 1, c = 1, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.PINWHEEL_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 1
        )
        val pin10 = resolvePatternTileSpec(
            r = 1, c = 0, cellW = 100f, cellH = 100f, shiftX = 0f, shiftY = 0f,
            mode = PatternStyleMode.PINWHEEL_ALT, legacyStagger = false, baseRotationDeg = 0f, shapeCount = 1
        )
        assertEquals(0f, pin00.rotationDeg, 0.01f)
        assertEquals(90f, pin01.rotationDeg, 0.01f)
        assertEquals(270f, pin11.rotationDeg, 0.01f)
        assertEquals(180f, pin10.rotationDeg, 0.01f)

        val card = TextCardItem(
            id = "c_fmt",
            text = "Hola",
            aspectRatio = TextCardFormatPreset.PORTRAIT_3_4.aspectRatio,
            shapeLayers = listOf(layer)
        )
        assertEquals(0.75f, card.aspectRatio, 0.001f)
        assertEquals(listOf(TextCardShapeType.HEART.name, TextCardShapeType.NONE.name, TextCardShapeType.STAR.name), card.shapeLayers.first().extraShapeTypes)
        assertTrue(com.example.ui.components.shouldRenderPatternCell(0, 0, PatternStyleMode.CHECKER))
        assertFalse(com.example.ui.components.shouldRenderPatternCell(0, 1, PatternStyleMode.CHECKER))
        assertTrue(com.example.ui.components.shouldRenderPatternCell(0, 1, PatternStyleMode.ROTATE_90_ALT))

        assertEquals(TextCardFormatPreset.PORTRAIT_3_4, TextCardFormatPreset.fromAspectRatio(0.75f))
        assertEquals(TextCardFormatPreset.WIDE_16_9, TextCardFormatPreset.fromAspectRatio(16f / 9f))

        val stackedBook = SketchbookWorkspace(id = "sb2", title = "Bok 2", stackId = "stk_1", stackTitle = "Bocetos")
        assertEquals("stk_1", stackedBook.stackId)
        assertEquals("Bocetos", stackedBook.stackTitle)

        val customTabOrder = normalizeTabOrder(listOf("SETTINGS", "UNKNOWN", "BOARD", "SETTINGS"))
        assertEquals("SETTINGS", customTabOrder.first())
        assertEquals("BOARD", customTabOrder[1])
        assertEquals(DEFAULT_TAB_ORDER.size, customTabOrder.size)
        assertEquals(DEFAULT_TAB_ORDER.toSet(), customTabOrder.toSet())

        // ColorHarmonyEngine brightness ramp keeps strictly decreasing values with >= 0.12 step at all extremes
        listOf(0f, 0.05f, 0.15f, 0.35f, 0.5f, 0.85f, 0.95f, 1.0f).forEach { b ->
            val rows = com.example.model.ColorHarmonyEngine.computeTonalRowValues(b)
            assertEquals(5, rows.size)
            for (i in 0 until 4) {
                val gap = rows[i] - rows[i + 1]
                assertTrue("Expected distinct row gap at brightness=$b (row $i..${i + 1} gap=$gap)", gap >= 0.12f)
            }
        }

        // CharacterPaletteGenerator preserves locked swatches and produces valid distinct 6-digit hexes
        val lockedSwatches = listOf(
            com.example.model.CharacterColorSwatch("s0", "#112233", isLocked = true),
            com.example.model.CharacterColorSwatch("s1", "#445566", isLocked = false),
            com.example.model.CharacterColorSwatch("s2", "#778899", isLocked = false),
            com.example.model.CharacterColorSwatch("s3", "#AABBCC", isLocked = true),
            com.example.model.CharacterColorSwatch("s4", "#DDEEFF", isLocked = false)
        )
        val regenerated = com.example.model.CharacterPaletteGenerator.generateRandomPalette(
            lockedSwatches,
            kotlin.random.Random(42)
        )
        assertEquals(5, regenerated.size)
        assertEquals("#112233", regenerated[0].hex)
        assertEquals("#AABBCC", regenerated[3].hex)
        regenerated.forEach { sw ->
            assertTrue("Valid hex expected, got ${sw.hex}", sw.hex.matches(Regex("^#[0-9A-F]{6}$")))
        }

        // Board eyedropper UV inverse mapping across mirror and 90-degree rotations
        val (u0, v0) = com.example.ui.components.mapBoardItemUvToSourceUv(0.2f, 0.3f, 0f, false)
        assertEquals(0.2f, u0, 0.001f)
        assertEquals(0.3f, v0, 0.001f)
        val (um, vm) = com.example.ui.components.mapBoardItemUvToSourceUv(0.2f, 0.3f, 0f, true)
        assertEquals(0.8f, um, 0.001f)
        assertEquals(0.3f, vm, 0.001f)
        val (ur, vr) = com.example.ui.components.mapBoardItemUvToSourceUv(0.2f, 0.3f, 90f, false)
        assertEquals(0.3f, ur, 0.001f)
        assertEquals(0.8f, vr, 0.001f)

        // SETTINGS stays last when normalizing an older tab order missing newly added tabs like CHARACTERS
        val legacyOrder = listOf("REFERENCES", "BOARD", "TEXTO", "COLOR", "SKETCHBOOK", "ORGANIZER", "ROULETTE", "SETTINGS")
        val migratedOrder = normalizeTabOrder(legacyOrder)
        assertEquals("SETTINGS", migratedOrder.last())
        assertTrue("CHARACTERS" in migratedOrder)
        assertEquals(DEFAULT_TAB_ORDER.size, migratedOrder.size)

        // Board color swatch note detection
        assertTrue(com.example.ui.components.isBoardColorSwatchNote("#3A82F6", "#3a82f6"))
        assertFalse(com.example.ui.components.isBoardColorSwatchNote("My note", "#3A82F6"))
        assertFalse(com.example.ui.components.isBoardColorSwatchNote("#FF0000", "#3A82F6"))

        // Zoomable character image touch-to-UV inverse mapping (Crop & Fit)
        val centerUv = com.example.ui.components.mapImageTouchToSourceUv(
            touchX = 100f, touchY = 200f,
            boxWidth = 200f, boxHeight = 400f,
            imageWidth = 400f, imageHeight = 400f,
            zoom = 2f, panX = 0f, panY = 0f, isFit = false
        )!!
        assertEquals(0.5f, centerUv.first, 0.001f)
        assertEquals(0.5f, centerUv.second, 0.001f)
        // Touching letterbox margin in Fit mode returns null
        assertNull(
            com.example.ui.components.mapImageTouchToSourceUv(
                touchX = 100f, touchY = 5f,
                boxWidth = 200f, boxHeight = 400f,
                imageWidth = 400f, imageHeight = 200f,
                zoom = 1f, panX = 0f, panY = 0f, isFit = true
            )
        )

        // Verify all new localized strings are non-blank across all 9 languages
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(s.charactersExtractPaletteDesc.isNotBlank())
            assertTrue(s.charactersExtractPaletteSuccessMsg.isNotBlank())
            assertTrue(s.charactersNeedImageMsg.isNotBlank())
            assertTrue(s.charactersEyedropperHint.isNotBlank())
            assertTrue(s.charactersApplyColorDesc.isNotBlank())
            assertTrue(s.charactersResetZoomDesc.isNotBlank())
            assertTrue(s.charactersHideColorsDesc.isNotBlank())
            assertTrue(s.charactersShowColorsDesc.isNotBlank())
            assertTrue(s.charactersImageOnlyChip.isNotBlank())
            assertTrue(s.charactersAddImagesDesc.isNotBlank())
            assertTrue(s.charactersReplaceImageDesc.isNotBlank())
            assertTrue(s.charactersMaxImagesMsg.isNotBlank())
            assertTrue(s.boardEyedropperAddCardDesc.isNotBlank())
            assertTrue(s.boardEyedropperCardAddedMsg.isNotBlank())
        }

        // CharacterCardItem multi-image helpers & legacy imagePath fallback
        val legacyChar = com.example.model.CharacterCardItem(id = "ch_1", imagePath = "/tmp/a.png")
        assertEquals(listOf("/tmp/a.png"), legacyChar.resolvedImagePaths)
        assertEquals("/tmp/a.png", legacyChar.currentImagePath)
        val multiChar = legacyChar.withImages(listOf("/tmp/a.png", "", "/tmp/b.png", "/tmp/c.png"), activeIndex = 2)
        assertEquals(listOf("/tmp/a.png", "/tmp/b.png", "/tmp/c.png"), multiChar.resolvedImagePaths)
        assertEquals(2, multiChar.resolvedActiveImageIndex)
        assertEquals("/tmp/c.png", multiChar.currentImagePath)
        assertEquals("/tmp/c.png", multiChar.imagePath)
        val clampedChar = multiChar.withImages((1..30).map { "/tmp/$it.png" }, activeIndex = 99)
        assertEquals(com.example.model.MAX_CHARACTER_IMAGES, clampedChar.resolvedImagePaths.size)
        assertEquals(com.example.model.MAX_CHARACTER_IMAGES - 1, clampedChar.resolvedActiveImageIndex)

        // OKLab K-Means++ character palette extractor picks true dominant subject colors (suppressing flat white backdrop)
        val w = 100
        val h = 100
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() } // 100% white character-sheet canvas
        fun fillRect(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int) {
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    pixels[y * w + x] = argb
                }
            }
        }
        // Character in center: royal blue coat (biggest), emerald cape, warm gold armor, crimson scarf, charcoal boots
        fillRect(25, 25, 75, 55, 0xFF1F57D6.toInt()) // royal blue (1500 px)
        fillRect(25, 55, 60, 82, 0xFF238C56.toInt()) // emerald green (945 px)
        fillRect(60, 55, 78, 82, 0xFFE0A422.toInt()) // warm gold (486 px)
        fillRect(35, 16, 65, 25, 0xFFC9283E.toInt()) // crimson scarf (270 px)
        fillRect(35, 82, 65, 90, 0xFF23262E.toInt()) // charcoal boots (240 px)

        val extracted = com.example.model.CharacterPaletteGenerator.extractDominantPaletteFromPixels(
            argbPixels = pixels,
            width = w,
            height = h,
            targetCount = 5
        )
        assertEquals(5, extracted.size)
        // Royal blue (biggest subject color) should be found (NOT dropped by hue-bucket sorting!)
        assertTrue("Expected blue in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#1F57D6") < 25.0 })
        assertTrue("Expected green in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#238C56") < 25.0 })
        assertTrue("Expected gold in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#E0A422") < 25.0 })
        assertTrue("Expected crimson in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#C9283E") < 25.0 })
        assertTrue("Expected charcoal in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#23262E") < 25.0 })
        // Flat white sheet backdrop should NOT steal one of the 5 main swatches
        assertFalse("Did not expect white backdrop in $extracted", extracted.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#FFFFFF") < 25.0 })

        // Respects locked/excluded colors
        val unlockedOnly = com.example.model.CharacterPaletteGenerator.extractDominantPaletteFromPixels(
            argbPixels = pixels,
            width = w,
            height = h,
            targetCount = 4,
            excludeHexes = listOf("#1F57D6")
        )
        assertEquals(4, unlockedOnly.size)
        assertFalse("Locked blue should be excluded from $unlockedOnly", unlockedOnly.any { com.example.model.CharacterPaletteGenerator.rgbDistance(it, "#1F57D6") < 25.0 })
    }

    @Test
    fun pinterestUrlValidator_enforcesHttpsAllowlistPublicIpsAndImageRanking() {
        assertTrue(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://www.pinterest.com/artist/poses/") != null)
        assertTrue(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://es.pinterest.com/board/sketches/") != null)
        assertTrue(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://pin.it/abc123") != null)
        assertTrue(PinterestUrlValidator.parseValidatedPinimgUrl("https://i.pinimg.com/736x/ab/cd/ef/sample.jpg") != null)

        // Strict HTTPS, host allowlist, no credentials, no custom ports, no IP literals
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("http://www.pinterest.com/artist/poses/"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("file:///etc/passwd"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://user:pass@www.pinterest.com/artist/"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://www.pinterest.com:8443/artist/"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://evil.com/pinterest.com/board"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://127.0.0.1/board"))
        assertNull(PinterestUrlValidator.parseValidatedPinterestPageUrl("https://[::1]/board"))

        // Safe public IP checks
        assertFalse(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))))
        assertFalse(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(10, 0, 0, 5))))
        assertFalse(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 1, 10))))
        assertFalse(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(169.toByte(), 254.toByte(), 169.toByte(), 254.toByte()))))
        assertFalse(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(100, 64, 0, 1))))
        assertTrue(PinterestUrlValidator.isSafePublicAddress(InetAddress.getByAddress(byteArrayOf(151.toByte(), 101.toByte(), 1, 67))))

        val html = """
            <html><head><meta property="og:title" content="Anatomy &amp; Hands - Pinterest" /></head>
            <body>
            <img src="https:\/\/i.pinimg.com\/75x75_RS\/av\/at\/ar.jpg" />
            <img src="https:\/\/i.pinimg.com\/236x\/aa\/bb\/cc\/pose1.jpg" />
            <img src="https://i.pinimg.com/736x/aa/bb/cc/pose1.jpg" />
            <img src="https://i.pinimg.com/originals/dd/ee/ff/pose2.png" />
            </body></html>
        """.trimIndent()
        assertEquals("Anatomy & Hands", PinterestUrlValidator.extractBoardTitle(html))
        assertEquals(
            listOf(
                "https://i.pinimg.com/736x/aa/bb/cc/pose1.jpg",
                "https://i.pinimg.com/originals/dd/ee/ff/pose2.png"
            ),
            PinterestUrlValidator.extractPinterestImageUrls(html)
        )
    }

    @Test
    fun boardLodTiers_and_duplicateHelper_and_settingsVisibility_workCorrectly() {
        assertEquals(BoardImageLodTier.TINY, computeBoardImageLod(0.10f))
        assertEquals(BoardImageLodTier.MICRO, computeBoardImageLod(0.25f))
        assertEquals(BoardImageLodTier.LOW, computeBoardImageLod(0.50f))
        assertEquals(BoardImageLodTier.MID, computeBoardImageLod(1.00f))
        assertEquals(BoardImageLodTier.HIGH, computeBoardImageLod(1.60f))
        assertEquals(100, com.example.data.clampMultiPhotoPickLimit(100, 100))
        assertEquals(50, com.example.data.clampMultiPhotoPickLimit(100, 50))
        assertEquals(100, com.example.data.clampMultiPhotoPickLimit(100, 500))
        assertEquals(
            0.5f,
            com.example.data.PinterestImportProgress(
                phase = com.example.data.PinterestImportPhase.DOWNLOADING,
                completed = 25,
                total = 50
            ).fraction!!,
            0.0001f
        )
        assertNull(
            com.example.data.PinterestImportProgress(
                phase = com.example.data.PinterestImportPhase.SCANNING,
                completed = 0,
                total = 25
            ).fraction
        )

        val src = BoardImageItem(
            id = "img_1",
            filePath = "/tmp/sample.png",
            x = 100f,
            y = 120f,
            widthDp = 220f,
            aspectRatio = 1.25f,
            rotationDeg = 90f,
            isMirrored = true,
            isGrayscale = true,
            pixelDim = 1305,
            blurRadius = 12f,
            isLocked = true,
            zIndex = 5
        )
        var counter = 0
        val duplicated = com.example.data.buildDuplicatedBoardItems(listOf(src), baseZIndex = 10) {
            counter++
            "dup_$counter"
        }
        assertEquals(1, duplicated.size)
        val copy = duplicated.first()
        assertEquals("dup_1", copy.id)
        assertEquals(124f, copy.x, 0.01f)
        assertEquals(144f, copy.y, 0.01f)
        assertFalse(copy.isLocked)
        assertEquals(10, copy.zIndex)
        assertEquals(90f, copy.rotationDeg, 0.01f)
        assertTrue(copy.isMirrored)
        assertTrue(copy.isGrayscale)
        assertEquals(1305, copy.pixelDim)
        assertEquals(12f, copy.blurRadius, 0.01f)

        val sbDefault = SketchbookWorkspace(id = "sb_cover", title = "Portada")
        assertEquals(SketchbookPageFit.FILL, sbDefault.coverFitModeEnum)
        assertEquals(SketchbookPageFit.FILL, sbDefault.backCoverFitModeEnum)

        val customFolder = OrganizerFolder(id = "f_cov", name = "Hands", coverUriString = "file:///tmp/thumb.jpg")
        assertEquals("file:///tmp/thumb.jpg", customFolder.coverUriString)

        val onlySettingsAndColor = computeSettingsTabVisibility(setOf(StudioTab.COLOR.name, StudioTab.SETTINGS.name))
        assertFalse(onlySettingsAndColor.showTimerFont)
        assertFalse(onlySettingsAndColor.showCardPixelationToggle)
        assertTrue(onlySettingsAndColor.showPixelPresetBuilderEvenWithoutRefToggle)
        assertFalse(onlySettingsAndColor.showCardBlurSettings)
        assertFalse(onlySettingsAndColor.showDoubleReferenceCards)
        assertFalse(onlySettingsAndColor.showReferenceBlackMargin)
        assertFalse(onlySettingsAndColor.showRefCustomTimer)
        assertFalse(onlySettingsAndColor.showSoundEffects)
        assertFalse(onlySettingsAndColor.showRouletteStudioOptions)
        assertFalse(onlySettingsAndColor.showStudioAudioCard)
        assertFalse(onlySettingsAndColor.showRestoreStarterDecks)

        val withBoardAndSketchbook = computeSettingsTabVisibility(
            setOf(StudioTab.BOARD.name, StudioTab.SKETCHBOOK.name, StudioTab.SETTINGS.name)
        )
        assertTrue(withBoardAndSketchbook.showCardBlurSettings)
        assertTrue(withBoardAndSketchbook.showSoundEffects)
        assertTrue(withBoardAndSketchbook.showStudioAudioCard)
        assertFalse(withBoardAndSketchbook.showRouletteStudioOptions)
    }

    @Test
    fun pinterestPwsAndRssExtraction_excludesRelatedPinsAndDeduplicates() {
        val boardUrl = PinterestUrlValidator.parseValidatedPinterestPageUrl("https://www.pinterest.com/artist1/poses-ref/")!!
        assertEquals(
            "https://www.pinterest.com/artist1/poses-ref.rss",
            PinterestUrlValidator.buildPublicBoardRssUrl(boardUrl)?.toString()
        )
        val pinUrl = PinterestUrlValidator.parseValidatedPinterestPageUrl("https://www.pinterest.com/pin/123456/")!!
        assertNull(PinterestUrlValidator.buildPublicBoardRssUrl(pinUrl))

        val htmlWithPws = """
            <html><head><title>Poses Ref - Pinterest</title></head>
            <body>
              <script id="__PWS_DATA__" type="application/json">
              {
                "props": {
                  "initialReduxState": {
                    "resources": {
                      "BoardFeedResource": {
                        "options": {},
                        "data": [
                          {
                            "id": "p1",
                            "images": {
                              "236x": {"url": "https:\/\/i.pinimg.com\/236x\/aa\/bb\/cc\/0123456789abcdef0123.jpg"},
                              "originals": {"url": "https:\/\/i.pinimg.com\/originals\/aa\/bb\/cc\/0123456789abcdef0123.png"}
                            },
                            "pinner": {"image_small_url": "https:\/\/i.pinimg.com\/75x75_RS\/av\/at\/useravatar0123456789ab.jpg"},
                            "board": {"pin_thumbnail_urls": ["https:\/\/i.pinimg.com\/75x75\/th\/um\/thumb0123456789abcdef.jpg", "https:\/\/i.pinimg.com\/236x\/th\/um\/thumb0123456789abcdef.jpg"]}
                          },
                          {
                            "id": "p2",
                            "images": {
                              "736x": {"url": "https:\/\/i.pinimg.com\/736x\/dd\/ee\/ff\/fedcba9876543210fedc.jpg"}
                            }
                          }
                        ]
                      },
                      "BoardRelatedPinsResource": {
                        "data": [
                          {
                            "id": "rel1",
                            "images": {
                              "originals": {"url": "https:\/\/i.pinimg.com\/originals\/99\/88\/77\/relatedpin000000000001.jpg"}
                            }
                          }
                        ]
                      }
                    }
                  }
                }
              }
              </script>
            </body></html>
        """.trimIndent()

        val extracted = PinterestUrlValidator.extractPinterestImageUrls(htmlWithPws)
        assertEquals(
            listOf(
                "https://i.pinimg.com/originals/aa/bb/cc/0123456789abcdef0123.png",
                "https://i.pinimg.com/736x/dd/ee/ff/fedcba9876543210fedc.jpg"
            ),
            extracted
        )

        val rssXml = """
            <rss version="2.0"><channel><title>Poses Ref</title>
              <item><description>&lt;img src="https://i.pinimg.com/236x/aa/bb/cc/0123456789abcdef0123.jpg" /&gt;</description></item>
              <item><description>&lt;img src="https://i.pinimg.com/564x/11/22/33/aaaabbbbccccddddeeee.jpg" /&gt;</description></item>
            </channel></rss>
        """.trimIndent()
        assertEquals(
            listOf(
                "https://i.pinimg.com/236x/aa/bb/cc/0123456789abcdef0123.jpg",
                "https://i.pinimg.com/564x/11/22/33/aaaabbbbccccddddeeee.jpg"
            ),
            PinterestUrlValidator.extractRssImageUrls(rssXml)
        )
    }

    @Test
    fun moveBoardGroupInWorkspace_refusesToDetachFromLockedMembers() {
        val unlockedBoard = BoardWorkspace(
            id = "b1",
            name = "Board",
            updatedAtMillis = 0L,
            items = listOf(BoardImageItem(id = "i1", filePath = "/tmp/1.jpg", x = 50f, y = 60f, isLocked = false)),
            notes = listOf(BoardNoteItem(id = "n1", text = "Note", x = 100f, y = 120f, isLocked = false)),
            groups = listOf(BoardGroupFrame(id = "g1", title = "G1", x = 30f, y = 20f, widthDp = 240f, heightDp = 220f, memberIds = listOf("i1", "n1")))
        )
        val moved = com.example.data.moveBoardGroupInWorkspace(unlockedBoard, "g1", dxDp = 25f, dyDp = -10f)
        assertEquals(55f, moved.groups.first().x, 0.01f)
        assertEquals(10f, moved.groups.first().y, 0.01f)
        assertEquals(75f, moved.items.first().x, 0.01f)
        assertEquals(125f, moved.notes.first().x, 0.01f)

        val lockedMemberBoard = unlockedBoard.copy(
            items = unlockedBoard.items.map { it.copy(isLocked = true) }
        )
        val stayed = com.example.data.moveBoardGroupInWorkspace(lockedMemberBoard, "g1", dxDp = 25f, dyDp = 25f)
        assertEquals(30f, stayed.groups.first().x, 0.01f)
        assertEquals(50f, stayed.items.first().x, 0.01f)
    }

    @Test
    fun coverFillAspectCrop_worksSafely() {
        // 1:1 square text card filling a 3:4 portrait cover (300 x 400): must expand width to 400 so both edges fill
        val cropPortrait = computeAspectCropFillSize(containerWidth = 300f, containerHeight = 400f, targetAspect = 1f)
        assertTrue(cropPortrait.width >= 300f)
        assertTrue(cropPortrait.height >= 400f)
        assertEquals(400f, cropPortrait.width, 0.01f)
        assertEquals(400f, cropPortrait.height, 0.01f)

        // 3:4 portrait text card filling a 16:9 wide cover (480 x 270): must expand height to 640 so both edges fill
        val cropWide = computeAspectCropFillSize(containerWidth = 480f, containerHeight = 270f, targetAspect = 0.75f)
        assertTrue(cropWide.width >= 480f)
        assertTrue(cropWide.height >= 270f)
        assertEquals(480f, cropWide.width, 0.01f)
        assertEquals(640f, cropWide.height, 0.01f)
    }

    @Test
    fun googleFontsImporter_urlHelpers_validateHostsAndExtractFamilies() {
        assertTrue(GoogleFontsImporter.isAllowedWebViewUrl("https://fonts.google.com"))
        assertTrue(GoogleFontsImporter.isAllowedWebViewUrl("https://fonts.google.com/specimen/Playfair+Display"))
        assertTrue(GoogleFontsImporter.isAllowedWebViewUrl("https://fonts.gstatic.com/s/inter/v18/font.ttf"))
        assertFalse(GoogleFontsImporter.isAllowedWebViewUrl("http://fonts.google.com"))
        assertFalse(GoogleFontsImporter.isAllowedWebViewUrl("javascript:alert(1)"))
        assertFalse(GoogleFontsImporter.isAllowedWebViewUrl("file:///etc/passwd"))
        assertFalse(GoogleFontsImporter.isAllowedWebViewUrl("https://evil.example.com/specimen/Inter"))

        assertTrue(GoogleFontsImporter.isDirectDownloadUrl("https://fonts.google.com/download?family=Inter"))
        assertFalse(GoogleFontsImporter.isDirectDownloadUrl("https://fonts.google.com/specimen/Inter"))

        assertEquals(
            "Playfair Display",
            GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://fonts.google.com/specimen/Playfair+Display")
        )
        assertEquals(
            "Noto Sans JP",
            GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://fonts.google.com/noto/specimen/Noto+Sans+JP/tester")
        )
        assertEquals(
            "Space Grotesk",
            GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://fonts.google.com/download?family=Space+Grotesk:wght@400;700")
        )
        assertEquals(
            "Roboto",
            GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://fonts.google.com/share?selection.family=Roboto:wght@400|Lora")
        )
        assertNull(GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://fonts.google.com/"))
        assertNull(GoogleFontsImporter.extractFamilyFromGoogleFontsUrl("https://evil.example.com/specimen/Inter"))
    }

    @Test
    fun googleFontsImporter_titleCssAndZipExtraction_workReliably() {
        assertEquals("Montserrat", GoogleFontsImporter.extractFamilyFromPageTitle("Montserrat - Google Fonts"))
        assertEquals("Plus Jakarta Sans", GoogleFontsImporter.extractFamilyFromPageTitle("Plus Jakarta Sans — Google Fonts"))
        assertNull(GoogleFontsImporter.extractFamilyFromPageTitle("Browse Fonts - Google Fonts"))
        assertNull(GoogleFontsImporter.extractFamilyFromPageTitle("Google Fonts"))
        assertNull(GoogleFontsImporter.extractFamilyFromPageTitle("Material Symbols and Icons - Google Fonts"))
        assertNull(GoogleFontsImporter.extractFamilyFromPageTitle("Random Site Title"))

        val mixedCss = """
            @font-face { src: url(https://fonts.gstatic.com/s/inter/v18/cyrillic.woff2) format('woff2'); }
            @font-face { src: url(https://fonts.gstatic.com/s/inter/v18/cyrillic.ttf) format('truetype'); }
            @font-face { src: url(https://fonts.gstatic.com/s/inter/v18/latin.ttf) format('truetype'); }
            @font-face { src: url(https://fonts.gstatic.com/s/inter/v18/latin.woff) format('woff'); }
        """.trimIndent()
        assertEquals(
            listOf(
                "https://fonts.gstatic.com/s/inter/v18/latin.ttf",
                "https://fonts.gstatic.com/s/inter/v18/cyrillic.ttf"
            ),
            GoogleFontsImporter.parseFontUrlsFromCss(mixedCss)
        )

        // Build synthetic ZIP with path traversal, italic, and static Regular SFNT .ttf
        val fakeTtfRegular = ByteArray(300).also {
            it[0] = 0; it[1] = 1; it[2] = 0; it[3] = 0; it[12] = 0x42
        }
        val fakeTtfItalic = ByteArray(300).also {
            it[0] = 0; it[1] = 1; it[2] = 0; it[3] = 0; it[12] = 0x11
        }
        val zipOut = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(zipOut).use { zos ->
            zos.putNextEntry(java.util.zip.ZipEntry("../evil.ttf"))
            zos.write(fakeTtfItalic)
            zos.closeEntry()
            zos.putNextEntry(java.util.zip.ZipEntry("Inter-Italic.ttf"))
            zos.write(fakeTtfItalic)
            zos.closeEntry()
            zos.putNextEntry(java.util.zip.ZipEntry("static/Inter-Regular.ttf"))
            zos.write(fakeTtfRegular)
            zos.closeEntry()
        }
        val picked = GoogleFontsImporter.extractBestFontFromZipBytes(zipOut.toByteArray())
        assertTrue(picked != null && picked[12] == 0x42.toByte())
    }

    @Test
    fun pinterestPagination_handlesLongBookmarksAndUnquotedBoardIds() {
        val boardUrl = PinterestUrlValidator.parseValidatedPinterestPageUrl("https://es.pinterest.com/artist_demo/char-ref/")!!
        assertEquals("artist_demo" to "char-ref", PinterestUrlValidator.extractBoardUsernameAndSlug(boardUrl))

        val longBookmark = "Y2J8" + "AbCdEf0123456789".repeat(90) // 1444 chars (> old 1000 cap)
        assertTrue(PinterestUrlValidator.isValidBookmark(longBookmark))
        assertFalse(PinterestUrlValidator.isValidBookmark("-end-"))
        assertFalse(PinterestUrlValidator.isValidBookmark("null"))

        val longUrl = "https://www.pinterest.com/resource/BoardFeedResource/get/?source_url=%2Fa%2Fb%2F&data=" + "A".repeat(2600)
        assertTrue(PinterestUrlValidator.parseValidatedPinterestPageUrl(longUrl) != null)

        val relayHtml = """
            <script type="application/json">
            {"BoardFeedResource":{"options":{"board_id":987654321012345,"bookmarks":["$longBookmark"]}}}
            </script>
        """.trimIndent()
        val meta = PinterestUrlValidator.extractBoardFeedMeta(relayHtml, boardUrl)
        assertEquals("987654321012345", meta.boardId)
        assertEquals("/artist_demo/char-ref/", meta.boardPath)
        assertEquals(listOf(longBookmark), meta.initialBookmarks)

        val blankTextCard = TextCardItem(id = "shape_only", text = "")
        assertEquals("", blankTextCard.text)
    }

    @Test
    fun floatingBoardGeometry_clampsDragResizeAndRotation() {
        val density = 3f
        assertEquals(1.0f, com.example.overlay.FloatingBoardGeometry.DEFAULT_OPACITY, 0.0001f)
        val portrait = com.example.overlay.FloatingBoardGeometry.defaultWindowRect(1080, 2400, density)
        assertTrue(portrait.width in (180 * 3)..1060)
        assertTrue(portrait.height in (160 * 3)..2200)
        assertTrue(portrait.x >= 0 && portrait.x + portrait.width <= 1080)
        assertTrue(portrait.y >= 0 && portrait.y + portrait.height <= 2400)

        val landscape = com.example.overlay.FloatingBoardGeometry.defaultWindowRect(2400, 1080, density)
        assertTrue(landscape.width <= (440 * 3))
        assertTrue(landscape.x + landscape.width <= 2400)

        // Shrinking below minimum clamps cleanly
        val shrunk = com.example.overlay.FloatingBoardGeometry.resizeFromBottomEnd(
            startRect = portrait,
            deltaRawX = -2000f,
            deltaRawY = -2000f,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )
        assertEquals(540, shrunk.width)
        assertEquals(480, shrunk.height)

        // Bottom-start resize keeps right edge anchored while expanding left
        val rightEdge = portrait.x + portrait.width
        val widenedLeft = com.example.overlay.FloatingBoardGeometry.resizeFromBottomStart(
            startRect = portrait,
            deltaRawX = -60f,
            deltaRawY = 80f,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )
        assertEquals(rightEdge, widenedLeft.x + widenedLeft.width)
        assertEquals(portrait.width + 60, widenedLeft.width)
        assertEquals(portrait.height + 80, widenedLeft.height)

        // Dragging way off-screen clamps strictly inside all 4 screen borders
        val clamped = com.example.overlay.FloatingBoardGeometry.clampWindowRect(
            rect = portrait.copy(x = -5000, y = -300),
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )
        assertEquals(0, clamped.x)
        assertEquals(0, clamped.y)
        val clampedFar = com.example.overlay.FloatingBoardGeometry.clampWindowRect(
            rect = portrait.copy(x = 5000, y = 5000),
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )
        assertEquals(1080, clampedFar.x + clampedFar.width)
        assertEquals(2400, clampedFar.y + clampedFar.height)

        // Unlock pill stays strictly inside screen bounds
        val pillPos = com.example.overlay.FloatingBoardGeometry.defaultUnlockPillPosition(
            boardRect = portrait.copy(x = 980, y = 2350),
            pillSizePx = 132,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density
        )
        assertTrue(pillPos.first in 0..(1080 - 132))
        assertTrue(pillPos.second in 0..(2400 - 132))

        // Edge bleed allows the transparent shadow padding to extend outside screen bounds
        val bleed = 24
        val bleedClamped = com.example.overlay.FloatingBoardGeometry.clampWindowRect(
            rect = portrait.copy(x = -50, y = -80),
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density,
            edgeBleedPx = bleed
        )
        assertEquals(-bleed, bleedClamped.y)

        val bleedResized = com.example.overlay.FloatingBoardGeometry.resizeFromBottomEnd(
            startRect = portrait.copy(x = 0, y = 0),
            deltaRawX = 3000f,
            deltaRawY = 3000f,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density,
            edgeBleedPx = bleed
        )
        assertTrue(bleedResized.width <= 1080 + bleed * 2)
        assertTrue(bleedResized.height <= 2400 + bleed * 2)

        val bleedPoint = com.example.overlay.FloatingBoardGeometry.clampPointForBox(
            x = -100,
            y = 5000,
            boxWidthPx = 180,
            boxHeightPx = 180,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            edgeBleedPx = bleed
        )
        assertEquals(-bleed, bleedPoint.first)
        assertEquals(2400 - 180 + bleed, bleedPoint.second)
    }

    @Test
    fun imageFormatUtils_detectsFormatsAndAnimationHeaders() {
        val gif87 = "GIF87a\u0001\u0000".toByteArray(Charsets.US_ASCII)
        val gif89 = "GIF89a\u0001\u0000".toByteArray(Charsets.US_ASCII)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val staticWebp = "RIFF\u0000\u0000\u0000\u0000WEBPVP8X\u000A\u0000\u0000\u0000\u0000".toByteArray(Charsets.US_ASCII)
        val animWebp = "RIFF\u0000\u0000\u0000\u0000WEBPVP8X\u000A\u0000\u0000\u0000\u0002".toByteArray(Charsets.US_ASCII)

        assertEquals("gif", com.example.data.ImageFormatUtils.detectExtensionFromBytes(gif87))
        assertEquals("gif", com.example.data.ImageFormatUtils.detectExtensionFromBytes(gif89))
        assertEquals("png", com.example.data.ImageFormatUtils.detectExtensionFromBytes(png))
        assertEquals("jpg", com.example.data.ImageFormatUtils.detectExtensionFromBytes(jpg))
        assertEquals("webp", com.example.data.ImageFormatUtils.detectExtensionFromBytes(staticWebp))
        assertEquals("webp", com.example.data.ImageFormatUtils.detectExtensionFromBytes(animWebp))

        assertTrue(com.example.data.ImageFormatUtils.isAnimatedBytes(gif87))
        assertTrue(com.example.data.ImageFormatUtils.isAnimatedBytes(gif89))
        assertFalse(com.example.data.ImageFormatUtils.isAnimatedBytes(png))
        assertFalse(com.example.data.ImageFormatUtils.isAnimatedBytes(jpg))
        assertFalse(com.example.data.ImageFormatUtils.isAnimatedBytes(staticWebp))
        assertTrue(com.example.data.ImageFormatUtils.isAnimatedBytes(animWebp))
    }

    @Test
    fun youTubeUrlParser_parsesValidFormatsAndRejectsUnsafeInputs() {
        val id = "dQw4w9WgXcQ"
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://www.youtube.com/watch?v=$id"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://m.youtube.com/watch?t=12&v=$id&list=PL123"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://youtu.be/$id?si=abc"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://www.youtube.com/shorts/$id"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://www.youtube-nocookie.com/embed/$id"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId("https://www.youtube.com/live/$id"))
        assertEquals(id, com.example.model.YouTubeUrlParser.extractVideoId(id))

        assertNull(com.example.model.YouTubeUrlParser.extractVideoId("https://evil.com/watch?v=$id"))
        assertNull(com.example.model.YouTubeUrlParser.extractVideoId("javascript:alert(1)"))
        assertNull(com.example.model.YouTubeUrlParser.extractVideoId("https://youtu.be/short"))
        assertNull(com.example.model.YouTubeUrlParser.extractVideoId("https://youtu.be/waytoolongvideoid123"))
        assertNull(com.example.model.YouTubeUrlParser.extractVideoId(""))
    }

    @Test
    fun colorSphere3dEngine_shadesBrighterUpperRightAndBuildsHexRamp() {
        val shadow = 0xFF4A0A35.toInt()
        val base = 0xFFB50B25.toInt()
        val light = 0xFFFF5238.toInt()
        val lit = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(0.42f, -0.42f, shadow, base, light, 0.5f)
        val dark = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(-0.48f, 0.48f, shadow, base, light, 0.5f)
        fun luma(argb: Int): Double =
            0.299 * ((argb shr 16) and 0xFF) + 0.587 * ((argb shr 8) and 0xFF) + 0.114 * (argb and 0xFF)
        assertTrue("Expected upper-right ($lit) brighter than lower-left ($dark)", luma(lit) > luma(dark) + 35.0)

        val ramp = com.example.ui.components.ColorSphere3DEngine.buildSphereRampHexes(shadow, base, light, 0.46f, base)
        assertTrue(ramp.size >= 5)
        assertEquals(ramp.size, ramp.distinct().size)
        ramp.forEach { hex ->
            assertTrue("Expected #RRGGBB, got $hex", hex.matches(Regex("^#[0-9A-F]{6}$")))
        }

        // Verify all newly added strings are non-blank across all 9 languages
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(s.boardFloatingHideUiDesc.isNotBlank())
            assertTrue(s.boardFloatingShowUiDesc.isNotBlank())
            assertTrue(s.colorWheelTab.isNotBlank())
            assertTrue(s.colorSphere3dTab.isNotBlank())
            assertTrue(s.colorSphereShadowLabel.isNotBlank())
            assertTrue(s.colorSphereBaseLabel.isNotBlank())
            assertTrue(s.colorSphereLightLabel.isNotBlank())
            assertTrue(s.youtubeAddDialogTitle.isNotBlank())
            assertTrue(s.youtubeUrlHint.isNotBlank())
            assertTrue(s.youtubeTitleOptionalHint.isNotBlank())
            assertTrue(s.youtubeInvalidUrlMsg.isNotBlank())
            assertTrue(s.youtubeCardAddedMsg.isNotBlank())
            assertTrue(s.youtubePlayDesc.isNotBlank())
            assertTrue(s.youtubeOpenExternalDesc.isNotBlank())
            assertTrue(s.colorSphereBounceLabel.isNotBlank())
            assertTrue(s.colorSphereHueShiftLabel.isNotBlank())
            assertTrue(s.gifPrevFrameDesc.isNotBlank())
            assertTrue(s.gifNextFrameDesc.isNotBlank())
            assertTrue(s.dropImagesHereHint.isNotBlank())
            assertTrue(s.updateSectionTitle.isNotBlank())
            assertTrue(s.updateCurrentVersionLabel.isNotBlank())
            assertTrue(s.updateCheckBtn.isNotBlank())
            assertTrue(s.updateCheckingLabel.isNotBlank())
            assertTrue(s.updateAvailableTitle.isNotBlank())
            assertTrue(s.updateUpToDateMsg.isNotBlank())
            assertTrue(s.updateNoReleasesMsg.isNotBlank())
            assertTrue(s.updateErrorMsg.isNotBlank())
            assertTrue(s.updateDownloadBtn.isNotBlank())
            assertTrue(s.updateOpenRepoBtn.isNotBlank())
            assertTrue(s.youtubeVideoBadge.isNotBlank())
        }
    }

    @Test
    fun gitHubReleaseValidator_comparesVersionsAndPinsOfficialRepo() {
        assertEquals("1.2", com.example.data.GitHubReleaseValidator.normalizeVersion("v1.2"))
        assertEquals("1.10.3", com.example.data.GitHubReleaseValidator.normalizeVersion("V1.10.3-beta"))
        assertTrue(com.example.data.GitHubReleaseValidator.compareVersions("1.1", "1.2") < 0)
        assertTrue(com.example.data.GitHubReleaseValidator.compareVersions("1.2", "1.10") < 0)
        assertTrue(com.example.data.GitHubReleaseValidator.compareVersions("1.2-beta", "1.2") < 0)
        assertEquals(0, com.example.data.GitHubReleaseValidator.compareVersions("v1.2", "1.2"))
        assertTrue(com.example.data.GitHubReleaseValidator.isUpdateNewer("1.2", "v1.3"))
        assertFalse(com.example.data.GitHubReleaseValidator.isUpdateNewer("1.2", "v1.2"))
        assertFalse(com.example.data.GitHubReleaseValidator.isUpdateNewer("1.2", "v1.1"))

        val officialTag = "https://github.com/Skayfur/Wiggle-/releases/tag/v1.3"
        assertEquals(officialTag, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl(officialTag))
        assertEquals(
            com.example.data.GitHubReleaseValidator.REPO_URL,
            com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("https://github.com/Skayfur/Wiggle-")
        )
        val fallback = com.example.data.GitHubReleaseValidator.RELEASES_PAGE_URL
        assertEquals(fallback, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("http://github.com/Skayfur/Wiggle-/releases"))
        assertEquals(fallback, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("https://evil.com/Skayfur/Wiggle-"))
        assertEquals(fallback, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("https://github.com/OtherUser/Wiggle-"))
        assertEquals(fallback, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("https://github.com/Skayfur/Wiggle-/../evil"))
        assertEquals(fallback, com.example.data.GitHubReleaseValidator.sanitizeOfficialReleaseUrl("javascript:alert(1)"))
    }

    @Test
    fun colorSphere3dEngine_supportsHueShiftBounceLightAndPalette30() {
        val shadow = 0xFF4E0538.toInt()
        val base = 0xFFAF0624.toInt()
        val light = 0xFFF44D31.toInt()
        val warmBounce = 0xFF20E0FF.toInt()
        val darkBounce = 0xFF100508.toInt()

        // Hue shift changes color and 360 wraps back identically
        val shifted = com.example.ui.components.ColorSphere3DEngine.shiftHueArgb(base, 120f)
        assertTrue("Expected hue shift to modify base color", shifted != base)
        assertEquals(base, com.example.ui.components.ColorSphere3DEngine.shiftHueArgb(base, 360f))

        // Bounce light influences the lower-left opposite rim
        val rimCyan = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(-0.70f, 0.62f, shadow, base, light, 0.50f, warmBounce)
        val rimDark = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(-0.70f, 0.62f, shadow, base, light, 0.50f, darkBounce)
        val blueCyan = rimCyan and 0xFF
        val blueDark = rimDark and 0xFF
        assertTrue("Expected cyan bounce rim ($blueCyan) bluer than dark bounce ($blueDark)", blueCyan > blueDark + 35)

        // Organized 12-swatch grid (2x6) matches expected size, exact anchors, hex format & value order
        val grid = com.example.ui.components.ColorSphere3DEngine.buildSpherePalette(shadow, base, light, warmBounce, 0.50f)
        assertEquals(12, grid.size)
        grid.forEach { hex ->
            assertTrue("Expected #RRGGBB, got $hex", hex.matches(Regex("^#[0-9A-F]{6}$")))
        }
        assertEquals("#F44D31", grid[1])
        assertEquals("#AF0624", grid[3])
        assertEquals("#4E0538", grid[5])
        assertEquals("#20E0FF", grid[11])
        fun luma(hex: String): Float {
            val rgb = hex.removePrefix("#").toInt(16)
            return 0.2126f * ((rgb shr 16) and 0xFF) + 0.7152f * ((rgb shr 8) and 0xFF) + 0.0722f * (rgb and 0xFF)
        }
        for (i in 0 until 5) {
            assertTrue(
                "Expected Row 1 value ramp strictly decreasing: ${grid[i]} (${luma(grid[i])}) > ${grid[i + 1]} (${luma(grid[i + 1])})",
                luma(grid[i]) > luma(grid[i + 1])
            )
        }
    }

    @Test
    fun colorSphere3dEngine_lightBalanceSweepNeverThrowsNaN() {
        val shadow = 0xFF4E0538.toInt()
        val base = 0xFFAF0624.toInt()
        val light = 0xFFF44D31.toInt()
        val bounce = 0xFF7D2C5C.toInt()
        for (step in 0..100) {
            val balance = step / 100f
            for (yi in -20..20) {
                val ny = yi / 20f
                for (xi in -20..20) {
                    val nx = xi / 20f
                    val px = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(
                        nx = nx,
                        ny = ny,
                        shadowArgb = shadow,
                        baseArgb = base,
                        lightArgb = light,
                        lightBalance = balance,
                        bounceArgb = bounce
                    )
                    assertEquals(0xFF, (px ushr 24) and 0xFF)
                }
            }
        }
        // Extreme non-finite inputs must also never throw
        com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(
            Float.NaN, Float.POSITIVE_INFINITY, shadow, base, light, Float.NaN, bounce
        )
        assertEquals(base, com.example.ui.components.ColorSphere3DEngine.shiftHueArgb(base, Float.NaN))
    }

    @Test
    fun colorSphere3dEngine_encodeDecodeSpherePaletteModeAndLegacyFallback() {
        val encoded = com.example.ui.components.ColorSphere3DEngine.encodeSpherePaletteMode(
            shadowHex = "#112233",
            baseHex = "#445566",
            lightHex = "#AABBCC",
            bounceHex = "#33CCFF",
            lightBalance = 0.72f
        )
        val decoded = com.example.ui.components.ColorSphere3DEngine.decodeSpherePaletteMode(encoded)
        org.junit.Assert.assertNotNull(decoded)
        assertEquals("#112233", decoded!!.shadowHex)
        assertEquals("#445566", decoded.baseHex)
        assertEquals("#AABBCC", decoded.lightHex)
        assertEquals("#33CCFF", decoded.bounceHex)
        assertEquals(0.72f, decoded.lightBalance, 0.01f)

        val legacyEs = com.example.ui.components.ColorSphere3DEngine.decodeSpherePaletteMode(
            harmonyMode = "Bola 3D",
            fallbackHexColors = com.example.ui.components.ColorSphere3DEngine.buildSpherePalette(
                0xFF4E0538.toInt(), 0xFFAF0624.toInt(), 0xFFF44D31.toInt(), 0xFF7D2C5C.toInt(), 0.5f
            )
        )
        org.junit.Assert.assertNotNull(legacyEs)
        assertEquals("#F44D31", legacyEs!!.lightHex)
        assertEquals("#AF0624", legacyEs.baseHex)
        assertEquals("#4E0538", legacyEs.shadowHex)
        assertEquals("#7D2C5C", legacyEs.bounceHex)

        assertNull(com.example.ui.components.ColorSphere3DEngine.decodeSpherePaletteMode("ANALOGOUS"))
    }

    @Test
    fun gifFrameMath_and_externalDropValidator_behaveCorrectly() {
        assertEquals(1, com.example.ui.components.GifFrameMath.stepFrameIndex(0, 1, 5))
        assertEquals(0, com.example.ui.components.GifFrameMath.stepFrameIndex(4, 1, 5))
        assertEquals(4, com.example.ui.components.GifFrameMath.stepFrameIndex(0, -1, 5))
        assertEquals(0, com.example.ui.components.GifFrameMath.clampFrameIndex(-3, 5))
        assertEquals(4, com.example.ui.components.GifFrameMath.clampFrameIndex(99, 5))

        // Minimal synthetic GIF89a with 2 frames (delays 60ms and 120ms)
        val gifBytes = byteArrayOf(
            // Header "GIF89a"
            'G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte(),
            // LSD (1x1, no GCT)
            1, 0, 1, 0, 0, 0, 0,
            // GCE #1 (delay = 6 cs = 60ms)
            0x21, 0xF9.toByte(), 4, 0, 6, 0, 0, 0,
            // Image Descriptor #1 + empty LZW block
            0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 0,
            // GCE #2 (delay = 12 cs = 120ms)
            0x21, 0xF9.toByte(), 4, 0, 12, 0, 0, 0,
            // Image Descriptor #2 + empty LZW block
            0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 0,
            // Trailer
            0x3B
        )
        assertEquals(listOf(60, 120), com.example.ui.components.GifFrameMath.extractGifFrameDelaysMs(gifBytes))

        assertTrue(com.example.ui.components.ExternalDropValidator.isPotentiallyImageMime("image/gif"))
        assertTrue(com.example.ui.components.ExternalDropValidator.isPotentiallyImageMime("image/webp"))
        assertTrue(com.example.ui.components.ExternalDropValidator.isPotentiallyImageMime("text/uri-list"))
        assertFalse(com.example.ui.components.ExternalDropValidator.isPotentiallyImageMime("text/plain"))
        assertTrue(com.example.ui.components.ExternalDropValidator.isAllowedDropUriScheme("content"))
        assertFalse(com.example.ui.components.ExternalDropValidator.isAllowedDropUriScheme("file"))
        assertFalse(com.example.ui.components.ExternalDropValidator.isAllowedDropUriScheme("http"))
    }

    @Test
    fun pinterestExtractor_prioritizesOriginalGifOverJpgThumbnail() {
        val hash = "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4"
        val html = """
            "url":"https://i.pinimg.com/736x/a1/b2/c3/$hash.jpg"
            "url":"https://i.pinimg.com/originals/a1/b2/c3/$hash.gif"
        """.trimIndent()
        val urls = com.example.data.PinterestUrlValidator.extractPinterestImageUrls(html)
        assertEquals(1, urls.size)
        assertTrue("Expected GIF URL to win over JPG, got ${urls.first()}", urls.first().endsWith(".gif"))
    }

    @Test
    fun refAddTextChooserStrings_arePopulatedInAllLanguages() {
        com.example.data.AppLanguage.entries.forEach { lang ->
            val s = com.example.data.stringsForLanguage(lang)
            assertTrue(lang.name, s.refAddTextChooserTitle.isNotBlank())
            assertTrue(lang.name, s.refAddTextCreateNew.isNotBlank())
            assertTrue(lang.name, s.refAddTextCreateNewSub.isNotBlank())
            assertTrue(lang.name, s.refAddTextPickExisting.isNotBlank())
            assertTrue(lang.name, s.refAddTextPickExistingSub.isNotBlank())
            assertTrue(lang.name, s.refAddTextExistingEmpty.isNotBlank())
        }
    }

    @Test
    fun floatingBoardHitTest_selectsTopmostImageRotatedAndZoomedOut() {
        val group = com.example.model.BoardGroupFrame(
            id = "g1",
            title = "Group",
            x = 0f,
            y = 0f,
            widthDp = 600f,
            heightDp = 600f,
            zIndex = 0
        )
        val backImg = com.example.model.BoardImageItem(
            id = "img_back",
            filePath = "/tmp/a.png",
            x = 50f,
            y = 50f,
            widthDp = 200f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val frontImg = com.example.model.BoardImageItem(
            id = "img_front",
            filePath = "/tmp/b.png",
            x = 120f,
            y = 120f,
            widthDp = 150f,
            aspectRatio = 1f,
            zIndex = 2
        )
        // Rotated 90 deg: aspect 2:1 -> swapped 0.5:1 -> heightDp = 100 / 0.5 = 200dp
        val rotatedImg = com.example.model.BoardImageItem(
            id = "img_rot",
            filePath = "/tmp/c.gif",
            x = 400f,
            y = 50f,
            widthDp = 100f,
            aspectRatio = 2f,
            rotationDeg = 90f,
            zIndex = 3
        )
        val items = listOf(backImg, frontImg, rotatedImg)
        val groups = listOf(group)
        val zoom = 0.12f
        val density = 3f
        val panX = 24f
        val panY = 18f
        fun toPxX(dp: Float) = dp * zoom * density + panX
        fun toPxY(dp: Float) = dp * zoom * density + panY

        // Overlapping area selects front image, NOT group or back image
        assertEquals(
            com.example.overlay.FloatingBoardSelection.Image("img_front"),
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                toPxX(150f), toPxY(150f), panX, panY, zoom, density, items, emptyList(), groups
            )
        )
        // Non-overlapping corner of back image selects back image inside group
        assertEquals(
            com.example.overlay.FloatingBoardSelection.Image("img_back"),
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                toPxX(60f), toPxY(60f), panX, panY, zoom, density, items, emptyList(), groups
            )
        )
        // Lower half of center-rotated 90-deg image (box 100x50 at (400,50) rotated around (450,75) spans y=25..125, beyond unrotated y=100dp)
        assertEquals(
            com.example.overlay.FloatingBoardSelection.Image("img_rot"),
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                toPxX(450f), toPxY(115f), panX, panY, zoom, density, items, emptyList(), groups
            )
        )
        // Empty spot inside group selects group
        assertEquals(
            com.example.overlay.FloatingBoardSelection.Group("g1"),
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                toPxX(550f), toPxY(550f), panX, panY, zoom, density, items, emptyList(), groups
            )
        )
        // Outside everything returns null
        assertNull(
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                toPxX(-300f), toPxY(-300f), panX, panY, zoom, density, items, emptyList(), groups
            )
        )
    }

    @Test
    fun colorSphere3DEngine_rendersCrispHighResSphereWithTransparentCorners() {
        val sizePx = 520
        val pixels = com.example.ui.components.ColorSphere3DEngine.renderSpherePixels(
            sizePx = sizePx,
            shadowArgb = 0xFF28123D.toInt(),
            baseArgb = 0xFFD62839.toInt(),
            lightArgb = 0xFFFF9F68.toInt(),
            bounceArgb = 0xFF3FA7D6.toInt(),
            lightBalance = 0.5f
        )
        assertEquals(sizePx * sizePx, pixels.size)
        // Top-left corner outside sphere circle should be transparent
        val cornerAlpha = (pixels[0] ushr 24) and 0xFF
        assertEquals(0, cornerAlpha)
        // Center pixel inside sphere should be opaque and colored
        val centerIdx = (sizePx / 2) * sizePx + (sizePx / 2)
        val centerAlpha = (pixels[centerIdx] ushr 24) and 0xFF
        assertEquals(255, centerAlpha)
        assertTrue((pixels[centerIdx] and 0x00FFFFFF) != 0)
    }

    @Test
    fun colorSphere3DEngine_cachedRenderMatchesSampleAndReusesGeometry() {
        val sizePx = 129
        val shadow = 0xFF4E0538.toInt()
        val base = 0xFFAF0624.toInt()
        val light = 0xFFF44D31.toInt()
        val bounce = 0xFF7D2C5C.toInt()
        val balance = 0.62f

        val firstPass = com.example.ui.components.ColorSphere3DEngine.renderSpherePixels(
            sizePx = sizePx,
            shadowArgb = shadow,
            baseArgb = base,
            lightArgb = light,
            bounceArgb = bounce,
            lightBalance = balance
        )
        assertTrue(com.example.ui.components.ColorSphere3DEngine.hasCachedGeometry(sizePx, balance))

        val secondPass = com.example.ui.components.ColorSphere3DEngine.renderSpherePixels(
            sizePx = sizePx,
            shadowArgb = shadow,
            baseArgb = base,
            lightArgb = light,
            bounceArgb = bounce,
            lightBalance = balance
        )
        assertTrue(firstPass.contentEquals(secondPass))

        // Compare center and light/shadow quadrant samples against exact per-pixel sampleSphereArgb
        val half = (sizePx - 1) * 0.5f
        val invR = 1f / (half - 1.5f)
        listOf(64 to 64, 88 to 36, 40 to 92).forEach { (x, y) ->
            val rendered = firstPass[y * sizePx + x]
            val sampled = com.example.ui.components.ColorSphere3DEngine.sampleSphereArgb(
                nx = (x - half) * invR,
                ny = (y - half) * invR,
                shadowArgb = shadow,
                baseArgb = base,
                lightArgb = light,
                bounceArgb = bounce,
                lightBalance = balance
            )
            for (shift in listOf(16, 8, 0)) {
                val c1 = (rendered ushr shift) and 0xFF
                val c2 = (sampled ushr shift) and 0xFF
                assertTrue("Channel mismatch at ($x,$y): $c1 vs $c2", kotlin.math.abs(c1 - c2) <= 2)
            }
        }
    }

    @Test
    fun confirmDeleteStrings_presentAcrossAllNineLanguages() {
        com.example.data.AppLanguage.entries.forEach { lang ->
            val strings = com.example.data.stringsForLanguage(lang)
            assertTrue("Missing confirmDeleteTitle for $lang", strings.confirmDeleteTitle.isNotBlank())
            assertTrue("Missing confirmDeleteGenericMsg for $lang", strings.confirmDeleteGenericMsg.isNotBlank())
            assertTrue("Missing confirmClearPageMsg for $lang", strings.confirmClearPageMsg.isNotBlank())
            assertTrue("Missing confirmResetWarningMsg for $lang", strings.confirmResetWarningMsg.isNotBlank())
        }
    }

    @Test
    fun v13Strings_presentAcrossAllNineLanguages() {
        com.example.data.AppLanguage.entries.forEach { lang ->
            val strings = com.example.data.stringsForLanguage(lang)
            assertTrue("Missing organizerViewExplorer for $lang", strings.organizerViewExplorer.isNotBlank())
            assertTrue("Missing organizerTrash for $lang", strings.organizerTrash.isNotBlank())
            assertTrue("Missing organizerTagHierarchies for $lang", strings.organizerTagHierarchies.isNotBlank())
            assertTrue("Missing organizerCharactersSection for $lang", strings.organizerCharactersSection.isNotBlank())
            assertTrue("Missing charactersDescModeBtn for $lang", strings.charactersDescModeBtn.isNotBlank())
            assertTrue("Missing charactersRefLibModeBtn for $lang", strings.charactersRefLibModeBtn.isNotBlank())
            assertTrue("Missing importFbxBtn for $lang", strings.importFbxBtn.isNotBlank())
            assertTrue("Missing boardWarmupLoadingLabel for $lang", strings.boardWarmupLoadingLabel.isNotBlank())
            assertTrue("Missing boardAddYouTubeBtn for $lang", strings.boardAddYouTubeBtn.isNotBlank())
            assertTrue("Missing storageSectionTitle for $lang", strings.storageSectionTitle.isNotBlank())
            assertTrue("Missing backupExportBtn for $lang", strings.backupExportBtn.isNotBlank())
            assertTrue("Missing backupRestoreBtn for $lang", strings.backupRestoreBtn.isNotBlank())
            assertTrue("Missing developerSectionTitle for $lang", strings.developerSectionTitle.isNotBlank())
            assertTrue("Missing enableFbx3dTitle for $lang", strings.enableFbx3dTitle.isNotBlank())
            assertTrue("Missing enableFbx3dSubtitle for $lang", strings.enableFbx3dSubtitle.isNotBlank())
        }
    }

    @Test
    fun fbxModelParser_parsesAsciiQuadAndTriangulatesIntoCenteredUnitBounds() {
        val asciiFbx = """
            ; FBX 7.4.0 project file
            FBXHeaderExtension:  {
                FBXHeaderVersion: 1003
                FBXVersion: 7400
            }
            Objects:  {
                Geometry: 1001, "Geometry::QuadPlane", "Mesh" {
                    Vertices: *12 {
                        a: 10.0, 20.0, 0.0, 30.0, 20.0, 0.0, 30.0, 40.0, 0.0, 10.0, 40.0, 0.0
                    }
                    PolygonVertexIndex: *4 {
                        a: 0, 1, 2, -4
                    }
                }
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val result = com.example.model.FbxModelParser.parseBytes(asciiFbx)
        assertTrue("Expected Success, got $result", result is com.example.model.FbxParseResult.Success)
        val mesh = (result as com.example.model.FbxParseResult.Success).mesh
        assertEquals(4, mesh.vertexCount)
        assertEquals(2, mesh.triangleCount) // 1 quad -> 2 triangles
        assertEquals(7400, mesh.fbxVersion)
        assertEquals(1, mesh.geometryCount)
        assertTrue(mesh.formatLabel.contains("ASCII"))
        // Normalized bounds must fit cleanly inside [-1f, 1f]
        for (coord in mesh.vertices) {
            assertTrue("Coordinate $coord out of normalized bounds", coord in -1.0f..1.0f)
        }
    }

    @Test
    fun fbxModelParser_parsesBinary7400WithZlibAndRejectsCorruptInput() {
        fun buildNode(
            name: String,
            propsBytes: ByteArray = ByteArray(0),
            childrenBytes: ByteArray = ByteArray(0),
            baseOffset: Int
        ): ByteArray {
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            val sentinel = if (childrenBytes.isNotEmpty()) ByteArray(13) else ByteArray(0)
            val endOffset = baseOffset + 13 + nameBytes.size + propsBytes.size + childrenBytes.size + sentinel.size
            val out = java.io.ByteArrayOutputStream()
            val hdr = java.nio.ByteBuffer.allocate(13).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            hdr.putInt(endOffset)
            hdr.putInt(if (propsBytes.isNotEmpty()) 1 else 0)
            hdr.putInt(propsBytes.size)
            hdr.put(nameBytes.size.toByte())
            out.write(hdr.array())
            out.write(nameBytes)
            out.write(propsBytes)
            out.write(childrenBytes)
            out.write(sentinel)
            return out.toByteArray()
        }

        fun doubleArrayProp(values: DoubleArray, compress: Boolean): ByteArray {
            val rawBb = java.nio.ByteBuffer.allocate(values.size * 8).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            values.forEach { rawBb.putDouble(it) }
            val raw = rawBb.array()
            val payload: ByteArray
            val encoding: Int
            if (compress) {
                val deflater = java.util.zip.Deflater()
                deflater.setInput(raw)
                deflater.finish()
                val bos = java.io.ByteArrayOutputStream()
                val buf = ByteArray(256)
                while (!deflater.finished()) {
                    bos.write(buf, 0, deflater.deflate(buf))
                }
                deflater.end()
                payload = bos.toByteArray()
                encoding = 1
            } else {
                payload = raw
                encoding = 0
            }
            val bb = java.nio.ByteBuffer.allocate(13 + payload.size).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            bb.put('d'.code.toByte())
            bb.putInt(values.size)
            bb.putInt(encoding)
            bb.putInt(payload.size)
            bb.put(payload)
            return bb.array()
        }

        fun intArrayProp(values: IntArray): ByteArray {
            val bb = java.nio.ByteBuffer.allocate(13 + values.size * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            bb.put('i'.code.toByte())
            bb.putInt(values.size)
            bb.putInt(0)
            bb.putInt(values.size * 4)
            values.forEach { bb.putInt(it) }
            return bb.array()
        }

        val headerSize = 27
        val objectsHeaderLen = 13 + "Objects".length
        val geomHeaderLen = 13 + "Geometry".length
        val vertStart = headerSize + objectsHeaderLen + geomHeaderLen
        val vertNode = buildNode(
            name = "Vertices",
            propsBytes = doubleArrayProp(doubleArrayOf(0.0, 0.0, 0.0, 2.0, 0.0, 0.0, 0.0, 2.0, 0.0), compress = true),
            baseOffset = vertStart
        )
        val polyStart = vertStart + vertNode.size
        val polyNode = buildNode(
            name = "PolygonVertexIndex",
            propsBytes = intArrayProp(intArrayOf(0, 1, -3)),
            baseOffset = polyStart
        )
        val geomNode = buildNode(
            name = "Geometry",
            childrenBytes = vertNode + polyNode,
            baseOffset = headerSize + objectsHeaderLen
        )
        val objectsNode = buildNode(
            name = "Objects",
            childrenBytes = geomNode,
            baseOffset = headerSize
        )

        val fileBos = java.io.ByteArrayOutputStream()
        fileBos.write("Kaydara FBX Binary  \u0000".toByteArray(Charsets.US_ASCII))
        fileBos.write(byteArrayOf(0x1A, 0x00))
        val verBb = java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(7400)
        fileBos.write(verBb.array())
        fileBos.write(objectsNode)
        fileBos.write(ByteArray(13)) // root sentinel

        val parsed = com.example.model.FbxModelParser.parseBytes(fileBos.toByteArray())
        assertTrue("Expected binary parse Success, got $parsed", parsed is com.example.model.FbxParseResult.Success)
        val mesh = (parsed as com.example.model.FbxParseResult.Success).mesh
        assertEquals(3, mesh.vertexCount)
        assertEquals(1, mesh.triangleCount)
        assertTrue(mesh.formatLabel.contains("Binary"))

        val invalid = com.example.model.FbxModelParser.parseBytes("not an fbx".toByteArray())
        assertTrue(invalid is com.example.model.FbxParseResult.Failure)
    }

    @Test
    fun appBackupManager_tokenizesAndDetokenizesRawAndJsonEscapedPaths() {
        val oldRoot = "/data/user/0/com.randy.wiggle/files"
        val oldJsonRoot = oldRoot.replace("/", "\\/")
        val newRoot = "/data/user/10/com.randy.wiggle/files"
        val newJsonRoot = newRoot.replace("/", "\\/")

        val sampleJson = """{"filePath":"$oldJsonRoot\/board\/img_1.png","raw":"$oldRoot/cards/ref.fbx"}"""
        val tokenized = com.example.data.AppBackupManager.tokenizeJsonText(sampleJson, oldRoot, oldJsonRoot)
        assertFalse(tokenized.contains(oldRoot))
        assertFalse(tokenized.contains(oldJsonRoot))

        val restored = com.example.data.AppBackupManager.detokenizeJsonText(
            text = tokenized,
            targetRawRoot = newRoot,
            targetJsonRoot = newJsonRoot,
            oldRawRoot = oldRoot,
            oldJsonRoot = oldJsonRoot
        )
        assertTrue(restored.contains("$newJsonRoot\\/board\\/img_1.png"))
        assertTrue(restored.contains("$newRoot/cards/ref.fbx"))
    }

    @Test
    fun organizerHierarchies_preventFolderAndTagCycles() {
        val folders = listOf(
            com.example.model.OrganizerFolder("f1", "Anatomia", parentFolderId = null),
            com.example.model.OrganizerFolder("f2", "Manos", parentFolderId = "f1"),
            com.example.model.OrganizerFolder("f3", "Dedos", parentFolderId = "f2")
        )
        assertTrue(com.example.model.wouldFolderCreateCycle(folders, "f1", "f1"))
        assertTrue(com.example.model.wouldFolderCreateCycle(folders, "f1", "f3"))
        assertFalse(com.example.model.wouldFolderCreateCycle(folders, "f3", "f1"))
        assertFalse(com.example.model.wouldFolderCreateCycle(folders, "f2", null))

        val tags = listOf(
            com.example.model.OrganizerTag(id = "t1", name = "Cuerpo", colorHex = "#E85D4A", parentTagName = null),
            com.example.model.OrganizerTag(id = "t2", name = "Torso", colorHex = "#2EC4B6", parentTagName = "Cuerpo"),
            com.example.model.OrganizerTag(id = "t3", name = "Hombros", colorHex = "#38A3D1", parentTagName = "Torso")
        )
        assertTrue(com.example.model.wouldTagCreateCycle(tags, "Cuerpo", "cuerpo"))
        assertTrue(com.example.model.wouldTagCreateCycle(tags, "Cuerpo", "Hombros"))
        assertFalse(com.example.model.wouldTagCreateCycle(tags, "Hombros", "Cuerpo"))
        assertFalse(com.example.model.wouldTagCreateCycle(tags, "Torso", null))
    }

    @Test
    fun mediaTypeFlags_identifyYouTubeAndFbxAcrossBoardAndStackCards() {
        val ytBoard = com.example.model.BoardImageItem(
            id = "b_yt",
            filePath = "",
            youtubeVideoId = "dQw4w9WgXcQ",
            youtubeTitle = "Study"
        )
        val fbxBoard = com.example.model.BoardImageItem(
            id = "b_fbx",
            filePath = "/tmp/anatomy_bust.FBX"
        )
        val pngBoard = com.example.model.BoardImageItem(
            id = "b_png",
            filePath = "/tmp/pose.png"
        )
        assertTrue(ytBoard.isYouTubeCard)
        assertFalse(ytBoard.isFbxModel)
        assertFalse(fbxBoard.isYouTubeCard)
        assertTrue(fbxBoard.isFbxModel)
        assertFalse(pngBoard.isYouTubeCard)
        assertFalse(pngBoard.isFbxModel)

        val fbxCard = com.example.model.ReferenceCard(
            id = "r_fbx",
            filePath = "/tmp/head.fbx",
            label = "Head",
            createdAtMillis = 1L
        )
        val ytCard = com.example.model.ReferenceCard(
            id = "r_yt",
            filePath = "",
            label = "Demo",
            createdAtMillis = 2L,
            youtubeVideoId = "dQw4w9WgXcQ"
        )
        assertTrue(fbxCard.isFbxModel)
        assertFalse(fbxCard.isYouTubeCard)
        assertTrue(ytCard.isYouTubeCard)
        assertFalse(ytCard.isFbxModel)
    }

    @Test
    fun studioSettings_fbxDeveloperToggleOffByDefaultAndViewModeDefault() {
        val defaults = com.example.data.StudioSettings()
        assertFalse(defaults.enableFbx3dImport)
        assertEquals(com.example.model.OrganizerViewMode.GRID_COMPACT.name, defaults.organizerViewModeName)
        assertFalse(defaults.organizerRealAspectRatio)
        assertEquals(124f, defaults.organizerGridCellDp, 0.01f)
        assertEquals(0.50f, defaults.characterPaletteRatio, 0.01f)
    }

    @Test
    fun rotatedBoundsExtents_and45DegHitTest_computeRotatedBoundingBoxAndCorners() {
        val (w0, h0) = com.example.model.rotatedBoundsExtents(200f, 100f, 0f)
        assertEquals(200f, w0, 0.01f)
        assertEquals(100f, h0, 0.01f)

        val (w90, h90) = com.example.model.rotatedBoundsExtents(200f, 100f, 90f)
        assertEquals(100f, w90, 0.05f)
        assertEquals(200f, h90, 0.05f)

        val (w45, h45) = com.example.model.rotatedBoundsExtents(100f, 100f, 45f)
        val expected45 = (100.0 * kotlin.math.sqrt(2.0)).toFloat()
        assertEquals(expected45, w45, 0.2f)
        assertEquals(expected45, h45, 0.2f)

        // Square 100x100 rotated 45 deg centered at (150, 150) has diamond tip at (150, 150 - 70.7) = (150, 79.3),
        // while unrotated corner (102, 102) falls outside the 45-deg rotated square!
        val rotated45 = BoardImageItem(
            id = "img45",
            filePath = "/tmp/rot45.png",
            x = 100f,
            y = 100f,
            widthDp = 100f,
            aspectRatio = 1f,
            rotationDeg = 45f,
            zIndex = 1
        )
        val density = 1f
        val zoom = 1f
        assertEquals(
            com.example.overlay.FloatingBoardSelection.Image("img45"),
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                150f, 88f, 0f, 0f, zoom, density, listOf(rotated45), emptyList(), emptyList()
            )
        )
        assertNull(
            com.example.overlay.FloatingBoardHitTest.findTopHit(
                104f, 104f, 0f, 0f, zoom, density, listOf(rotated45), emptyList(), emptyList()
            )
        )
    }

    @Test
    fun batch8FeaturesStrings_arePopulatedInAllNineLanguages() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang.name, s.organizerRealAspectLabel.isNotBlank())
            assertTrue(lang.name, s.organizerHideUiDesc.isNotBlank())
            assertTrue(lang.name, s.organizerShowUiDesc.isNotBlank())
            assertTrue(lang.name, s.organizerTagGroupsTitle.isNotBlank())
            assertTrue(lang.name, s.organizerAppLibrariesTitle.isNotBlank())
            assertTrue(lang.name, s.charactersPaletteRatioLabel.isNotBlank())
            assertTrue(lang.name, s.charactersFitImageLabel.isNotBlank())
            assertTrue(lang.name, s.charactersEditZoomLabel.isNotBlank())
            assertTrue(lang.name, s.charactersSaveZoomLabel.isNotBlank())
            assertTrue(lang.name, s.charactersRefNoMatchTitle.isNotBlank())
            assertTrue(lang.name, s.charactersRefAssignTagDesc.isNotBlank())
            assertTrue(lang.name, s.boardFreeTransformBtn.isNotBlank())
            assertTrue(lang.name, s.boardCropTab.isNotBlank())
            assertTrue(lang.name, s.boardCompressTab.isNotBlank())
            assertTrue(lang.name, s.boardApplyCropBtn.isNotBlank())
            assertTrue(lang.name, s.boardCompressFileBtn.isNotBlank())
        }
    }

    @Test
    fun characterCardItem_andReferenceCard_framingHelpers_preserveAndPruneProperly() {
        val framing = com.example.model.CharacterImageFraming(
            zoom = 2.4f,
            panFracX = 0.25f,
            panFracY = -0.18f,
            fitInside = true
        )
        val card = com.example.model.CharacterCardItem(
            id = "char_framing",
            imagePaths = listOf("/tmp/a.png", "/tmp/b.png"),
            imageFramings = mapOf("/tmp/a.png" to framing, "/tmp/b.png" to framing)
        )
        assertEquals(framing, card.framingForPath("/tmp/a.png"))
        assertEquals(com.example.model.CharacterImageFraming(), card.framingForPath("/tmp/missing.png"))

        val pruned = card.withImages(listOf("/tmp/a.png"))
        assertEquals(framing, pruned.framingForPath("/tmp/a.png"))
        assertFalse(pruned.imageFramings.containsKey("/tmp/b.png"))

        val refCard = ReferenceCard(
            id = "ref_dual",
            filePath = "/tmp/p1.png",
            label = "Dual",
            createdAtMillis = 1L,
            secondaryFilePath = "/tmp/p2.png",
            primaryZoom = 1.8f,
            primaryPanFracX = 0.12f,
            primaryPanFracY = -0.09f,
            primaryCropFill = true,
            secondaryZoom = 2.1f,
            secondaryPanFracX = -0.15f,
            secondaryPanFracY = 0.08f,
            secondaryCropFill = false
        )
        assertEquals(1.8f, refCard.primaryZoom, 0.001f)
        assertEquals(2.1f, refCard.secondaryZoom, 0.001f)
        assertTrue(refCard.primaryCropFill)
    }

    @Test
    fun studioSettings_panelRatioAndAsteriskAnimationDefaults_andLocalizedStrings() {
        val defaults = StudioSettings()
        assertTrue(defaults.showHeaderAsteriskWatermark)
        assertFalse(defaults.animateHeaderAsteriskWatermark)
        assertEquals(0.58f, defaults.characterPanelRatio, 0.001f)

        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang.name, s.charactersPanelRatioLabel.isNotBlank())
            assertTrue(lang.name, s.animateHeaderAsteriskTitle.isNotBlank())
            assertTrue(lang.name, s.animateHeaderAsteriskSubtitle.isNotBlank())
        }
    }

    @Test
    fun ultraPerformanceSettings_defaultsLodCompressionAndStrings_workCorrectly() {
        val defaults = StudioSettings()
        assertFalse(defaults.ultraPerformanceMode)
        assertTrue(defaults.perfStrictViewportCulling)
        assertEquals(2, defaults.perfDistantCompressionLevel)
        assertEquals(80, defaults.perfCompressionPercent)
        assertTrue(defaults.perfImageAntialiasing)
        assertEquals(1024, defaults.perfMaxTexturePx)
        assertTrue(defaults.perfPauseAnimatedBoardItems)
        assertTrue(defaults.perfForceRgb565)
        assertTrue(defaults.perfDeferDecodeWhileMoving)
        assertTrue(defaults.perfDisableCanvasEffects)
        assertTrue(defaults.perfReduceAppAnimations)

        // Compression level 0 (0%) preserves standard tiers
        assertEquals(BoardImageLodTier.TINY, com.example.ui.screens.computeBoardImageLod(0.10f, 0))
        assertEquals(BoardImageLodTier.MID, com.example.ui.screens.computeBoardImageLod(1.00f, 0))
        assertEquals(BoardImageLodTier.HIGH, com.example.ui.screens.computeBoardImageLod(1.60f, 0))

        // Higher compression levels / percentages downgrade LOD tiers aggressively when zoomed out
        assertEquals(BoardImageLodTier.TINY, com.example.ui.screens.computeBoardImageLod(0.30f, 2))
        assertEquals(BoardImageLodTier.MICRO, com.example.ui.screens.computeBoardImageLod(0.50f, 2))
        assertEquals(BoardImageLodTier.HIGH, com.example.ui.screens.computeBoardImageLod(2.40f, 2))
        assertEquals(BoardImageLodTier.TINY, com.example.ui.screens.computeBoardImageLod(0.35f, 2, compressionPercent = 100))

        val (pxLevel0, _) = com.example.ui.screens.computeBoardItemDecodePx(
            lod = BoardImageLodTier.TINY,
            itemMaxDimDp = 240f,
            zoom = 0.25f,
            densityPx = 3f,
            compressionLevel = 0
        )
        val (pxLevel1, _) = com.example.ui.screens.computeBoardItemDecodePx(
            lod = BoardImageLodTier.TINY,
            itemMaxDimDp = 240f,
            zoom = 0.25f,
            densityPx = 3f,
            compressionLevel = 1
        )
        val (pxLevel2, _) = com.example.ui.screens.computeBoardItemDecodePx(
            lod = BoardImageLodTier.TINY,
            itemMaxDimDp = 240f,
            zoom = 0.25f,
            densityPx = 3f,
            compressionLevel = 2
        )
        val (pxPercent100, _) = com.example.ui.screens.computeBoardItemDecodePx(
            lod = BoardImageLodTier.TINY,
            itemMaxDimDp = 240f,
            zoom = 0.25f,
            densityPx = 3f,
            compressionLevel = 2,
            compressionPercent = 100
        )
        val (pxCapped512, _) = com.example.ui.screens.computeBoardItemDecodePx(
            lod = BoardImageLodTier.HIGH,
            itemMaxDimDp = 600f,
            zoom = 2.5f,
            densityPx = 3f,
            compressionLevel = 0,
            compressionPercent = 0,
            maxTexturePx = 512
        )
        assertEquals(BoardImageLodTier.TINY.decodeMaxPx, pxLevel0)
        assertTrue("Expected level 1 <= 48px, got $pxLevel1", pxLevel1 <= 48)
        assertTrue("Expected level 2 <= 28px, got $pxLevel2", pxLevel2 <= 28)
        assertTrue("Expected 100% <= 20px, got $pxPercent100", pxPercent100 <= 20)
        assertTrue("Expected maxTexturePx cap <= 512, got $pxCapped512", pxCapped512 <= 512)

        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang.name, s.perfSectionTitle.isNotBlank())
            assertTrue(lang.name, s.ultraPerfModeTitle.isNotBlank())
            assertTrue(lang.name, s.ultraPerfModeSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfStrictCullingTitle.isNotBlank())
            assertTrue(lang.name, s.perfStrictCullingSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfDistantCompressionTitle.isNotBlank())
            assertTrue(lang.name, s.perfDistantCompressionSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfCompressionLevel0.isNotBlank())
            assertTrue(lang.name, s.perfCompressionLevel1.isNotBlank())
            assertTrue(lang.name, s.perfCompressionLevel2.isNotBlank())
            assertTrue(lang.name, s.perfDisableEffectsTitle.isNotBlank())
            assertTrue(lang.name, s.perfDisableEffectsSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfReduceAnimsTitle.isNotBlank())
            assertTrue(lang.name, s.perfReduceAnimsSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfAntialiasingTitle.isNotBlank())
            assertTrue(lang.name, s.perfAntialiasingSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfMaxTextureTitle.isNotBlank())
            assertTrue(lang.name, s.perfMaxTextureSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfPauseGifsTitle.isNotBlank())
            assertTrue(lang.name, s.perfPauseGifsSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfForceRgb565Title.isNotBlank())
            assertTrue(lang.name, s.perfForceRgb565Subtitle.isNotBlank())
            assertTrue(lang.name, s.perfDeferDecodeTitle.isNotBlank())
            assertTrue(lang.name, s.perfDeferDecodeSubtitle.isNotBlank())
            assertTrue(lang.name, s.perfRendererLabel.isNotBlank())
        }
    }

    @Test
    fun v134Features_defaultsPerCardNsfwOpacityAndAllLanguageStrings_workCorrectly() {
        val defaults = StudioSettings()
        assertEquals(com.example.data.BoardZoomIndicatorMode.OFF, defaults.boardZoomIndicatorMode)
        assertTrue(defaults.hideFilterSavePngButtons)
        assertTrue(defaults.showCardBlur)
        assertEquals("REFERENCES", defaults.lastSelectedTabName)

        val customCard1 = ReferenceCard(id = "c1", filePath = "/tmp/1.jpg", label = "One", createdAtMillis = 1L, blurRadius = 18f)
        val customCard2 = ReferenceCard(id = "c2", filePath = "/tmp/2.jpg", label = "Two", createdAtMillis = 2L, blurRadius = 0f)
        assertEquals(18f, customCard1.blurRadius, 0.01f)
        assertEquals(0f, customCard2.blurRadius, 0.01f)

        val img = BoardImageItem(id = "i1", filePath = "/tmp/img.png", opacity = 0.65f)
        assertEquals(0.65f, img.opacity, 0.001f)
        assertEquals(1.0f, BoardImageItem(id = "i2", filePath = "/tmp/img2.png").opacity, 0.001f)

        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(lang.name, s.boardZoomIndicatorTitle.isNotBlank())
            assertTrue(lang.name, s.boardZoomIndicatorOff.isNotBlank())
            assertTrue(lang.name, s.boardZoomIndicatorOnRelease.isNotBlank())
            assertTrue(lang.name, s.boardZoomIndicatorRealtime.isNotBlank())
            assertTrue(lang.name, s.hideFilterSavePngTitle.isNotBlank())
            assertTrue(lang.name, s.duplicateLabel.isNotBlank())
            assertTrue(lang.name, s.shareReceiveTitle.isNotBlank())
            assertTrue(lang.name, s.shareTargetBoard.isNotBlank())
            assertTrue(lang.name, s.clipboardPasteImageBtn.isNotBlank())
            assertTrue(lang.name, s.boardOpacityLabel.isNotBlank())
            assertTrue(lang.name, s.settingsExpandAllBtn.isNotBlank())
            assertTrue(lang.name, s.settingsCollapseAllBtn.isNotBlank())
            assertTrue(lang.name, s.boardAddMenuDesc.isNotBlank())
            assertTrue(lang.name, s.boardFiltersMenuDesc.isNotBlank())
        }
    }
}
