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
import com.example.data.stringsForLanguage
import java.net.InetAddress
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
        assertEquals(AppThemeMode.OBSIDIAN, defaults.themeMode)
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
        assertFalse(defaults.showCardBlur)
        assertEquals(18, defaults.blurIntensity)
        assertTrue(defaults.rouletteShowDividers)
        assertEquals(RouletteShapeMode.WAVY, defaults.rouletteShape)
        assertFalse(defaults.rouletteSyncCardColors)
        assertEquals(0, defaults.refCustomTimerSeconds)
        assertEquals(0, defaults.uiWidthDpOverride)
        assertEquals(ALL_DEFAULT_TABS, defaults.enabledTabs)
        assertEquals(DEFAULT_TAB_ORDER, defaults.tabOrder)
        assertTrue(StudioTab.SKETCHBOOK.name in defaults.enabledTabs)
        assertTrue(StudioTab.ORGANIZER.name in defaults.enabledTabs)
        assertTrue(StudioTab.SETTINGS.name in defaults.enabledTabs)
        assertFalse(StudioTab.ROULETTE.name in ALL_DEFAULT_TABS)
    }

    @Test
    fun unifiedPalette_and_textCardDefaults_areConsistent() {
        assertEquals(30, StudioUnifiedPalette.colors30.size)
        val defaultCard = TextCardItem(id = "test", text = "Wiggle")
        assertEquals(1f, defaultCard.aspectRatio, 0.001f)
        assertEquals(0f, defaultCard.shapeCornerPct, 0.0001f)
        assertEquals(0f, TextCardShapeLayer().cornerPct, 0.0001f)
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
        assertEquals(4, OrganizerViewMode.entries.size)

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
        assertEquals(AppThemeMode.OBSIDIAN, AppThemeMode.fromKey("UNKNOWN"))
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
        }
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
        assertEquals(BoardImageLodTier.MICRO, computeBoardImageLod(0.25f))
        assertEquals(BoardImageLodTier.LOW, computeBoardImageLod(0.50f))
        assertEquals(BoardImageLodTier.MID, computeBoardImageLod(1.00f))
        assertEquals(BoardImageLodTier.HIGH, computeBoardImageLod(1.60f))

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
}
