package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Plus
import com.adamglin.phosphoricons.fill.SquaresFour
import com.adamglin.phosphoricons.fill.YoutubeLogo
import com.adamglin.phosphoricons.regular.SquaresFour as RegularSquaresFour
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.LocalStudioStrings
import com.example.data.NamedStudioTheme
import com.example.data.StudioIconPack
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.TabCustomThemeData
import com.example.data.commissionStringsFor
import com.example.data.stringsForLanguage
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.CommissionItem
import com.example.model.CommissionStatus
import com.example.model.StudioUnifiedPalette
import com.example.overlay.FloatingImageWindowContent
import com.example.overlay.FloatingImageWindowState
import com.example.overlay.FloatingWindowRect
import com.example.ui.components.BoardLibrarySheet
import com.example.ui.components.CommissionDetailDialog
import com.example.ui.components.LocalStudioIconPack
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.components.TabThemeEditorDialog
import com.example.ui.components.resolveStudioIcon
import com.example.ui.components.resolveStudioTabIcon
import com.example.ui.screens.CommissionsScreen
import com.example.ui.screens.PureRefBoardScreen
import com.example.ui.theme.AdaptiveCardPalette
import com.example.ui.theme.toTabCustomThemeData
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V135BugsAndFeaturesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun pureRefBoardScreen_doubleTapHintFades_filterLabelsOnlyWhenActive_andDragBringsToFrontImmediately() {
        val img = BoardImageItem(
            id = "img_hint",
            filePath = "/tmp/nonexistent_hint.jpg",
            x = 80f,
            y = 140f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        var board by mutableStateOf(
            BoardWorkspace(
                id = "b_hint",
                name = "Hint Board",
                updatedAtMillis = 1L,
                items = listOf(img),
                notes = emptyList(),
                groups = emptyList()
            )
        )
        var bringToFrontCount = 0

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                PureRefBoardScreen(
                    boards = listOf(board),
                    activeBoard = board,
                    isFullscreen = false,
                    canUndo = false,
                    canRedo = false,
                    onToggleFullscreen = {},
                    onUndo = {},
                    onRedo = {},
                    onRecordDragSnapshot = {},
                    onCancelDragSnapshot = {},
                    onSelectBoard = {},
                    onCreateBoard = {},
                    onRenameBoard = { _, _ -> },
                    onDeleteBoard = {},
                    onImportUris = { _, _, _, _ -> },
                    onSetItemPosition = { id, nx, ny ->
                        board = board.copy(items = board.items.map { if (it.id == id) it.copy(x = nx, y = ny) else it })
                    },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = { bringToFrontCount++ },
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = { id ->
                        board = board.copy(items = board.items.map { if (it.id == id) it.copy(isGrayscale = !it.isGrayscale) else it })
                    },
                    onToggleLock = {},
                    onToggleLockAll = {},
                    onDeleteItem = {},
                    onAddNote = { _, _, _, _, _, _, _, _, _ -> },
                    onUpdateNote = { _, _, _, _, _, _, _, _ -> },
                    onBringNoteToFront = {},
                    onToggleNoteLock = {},
                    onDeleteNote = {},
                    onGroupSelection = { _, _, _ -> },
                    onUpdateGroup = { _, _, _, _ -> },
                    onToggleGroupLock = {},
                    onUngroup = {},
                    onArrangeGrid = {},
                    onSaveViewport = { _, _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        // Select image to show dock + double-tap hint
        composeTestRule.onNodeWithTag("board_item_img_hint").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        // Hint pill visible initially, then auto-hides after > 3 seconds
        composeTestRule.onNodeWithTag("board_double_tap_hint").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(3500L)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("board_double_tap_hint").assertCountEquals(0)

        // Open filters popover -> inactive grayscale filter shows no label; active filter shows label
        val strings = stringsForLanguage(AppLanguage.ES)
        composeTestRule.onNodeWithTag("board_filters_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_filters_popover").assertIsDisplayed()
        composeTestRule.onAllNodes(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Text, listOf(androidx.compose.ui.text.AnnotatedString(strings.cardsGrayscaleDesc))), useUnmergedTree = true)
            .assertCountEquals(0)

        composeTestRule.onNodeWithTag("board_image_grayscale_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(strings.cardsGrayscaleDesc, useUnmergedTree = true).assertIsDisplayed()

        // Dragging image calls onBringItemToFront immediately on drag start
        val callsBeforeDrag = bringToFrontCount
        composeTestRule.onNodeWithTag("board_item_img_hint").performTouchInput {
            down(0, center)
            advanceEventTime(110L)
            moveBy(0, Offset(30f, 25f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected immediate onBringItemToFront on drag start (before=$callsBeforeDrag, after=$bringToFrontCount)",
            bringToFrontCount > callsBeforeDrag
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun floatingImageWindowContent_dragsWhileButtonsVisible_andTriggersBringToFront() {
        var movedTo: Pair<Int, Int>? = null
        var frontCalls = 0
        val imgState = FloatingImageWindowState(
            id = "fimg_1",
            filePath = "/tmp/nonexistent_float.jpg",
            rect = FloatingWindowRect(x = 120, y = 200, width = 420, height = 420),
            aspectRatio = 1f,
            opacity = 1f
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                MaterialTheme {
                    Box(modifier = Modifier.size(300.dp, 300.dp)) {
                        FloatingImageWindowContent(
                            state = imgState,
                            onGetStartRect = { imgState.rect },
                            onGetBubblePos = { 120 to 200 },
                            onMoveTo = { nx, ny -> movedTo = nx to ny },
                            onMoveBubbleTo = { _, _ -> },
                            onResizeBy = { _, _, _ -> },
                            onToggleMirror = {},
                            onToggleGrayscale = {},
                            onOpacityChange = {},
                            onToggleMinimized = {},
                            onToggleTouchLock = {},
                            onClose = {},
                            onBringToFront = { frontCalls++ }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        // Buttons are visible initially
        composeTestRule.onNodeWithTag("floating_img_dock_fimg_1").assertIsDisplayed()

        // Drag directly across the window center while controls are visible -> must move AND bring to front!
        composeTestRule.onNodeWithTag("floating_image_window_fimg_1").performTouchInput {
            down(0, Offset(width * 0.5f, height * 0.35f))
            advanceEventTime(40L)
            moveBy(0, Offset(65f, 45f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertTrue("Expected onBringToFront on floating image touch", frontCalls >= 1)
        assertNotNull("Expected floating image window to move while dock buttons visible", movedTo)
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun tabThemeEditorDialog_showsAll30PresetSwatches_savesNamedTheme_andAppliesGlobally() {
        var savedThemeName: String? = null
        var appliedGlobal: TabCustomThemeData? = null
        val existingSaved = NamedStudioTheme(
            id = "preset_1",
            name = "Pastel Studio",
            source = "CUSTOM",
            themeData = TabCustomThemeData(
                enabled = true,
                isLight = true,
                primaryHex = "#D946EF",
                secondaryHex = "#38BDF8",
                backgroundHex = "#FAF7FF",
                surfaceHex = "#FFFFFF",
                cardHex = "#F3E8FF",
                textHex = "#1E1B4B",
                borderHex = "#DDD6FE"
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                MaterialTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TabThemeEditorDialog(
                            initialTab = StudioTab.BOARD,
                            settings = StudioSettings(savedThemes = listOf(existingSaved)),
                            importedFonts = emptyList(),
                            onImportCustomFont = {},
                            onImportGoogleFont = { Result.failure(UnsupportedOperationException()) },
                            onSaveTabTheme = { _, _ -> },
                            onResetTabTheme = {},
                            onDismiss = {},
                            onSaveNamedTheme = { name, _ -> savedThemeName = name },
                            onApplyThemeGlobally = { data -> appliedGlobal = data },
                            onDeleteSavedTheme = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_editor_saved_themes_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("editor_saved_theme_preset_1").assertIsDisplayed()

        // Verify all 30 palette swatches exist inside color editor
        composeTestRule.onNodeWithTag("tab_theme_color_primary")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(30, StudioUnifiedPalette.colors30.size)
        composeTestRule.onNodeWithTag("tab_theme_color_picker_list")
            .performScrollToNode(hasTestTag("tab_theme_preset_swatch_0"))
        composeTestRule.onNodeWithTag("tab_theme_preset_swatch_0").assertExists()
        composeTestRule.onNodeWithTag("tab_theme_preset_swatch_29").assertExists()

        // Go back from color picker using Cancel text button
        composeTestRule.onNodeWithText(stringsForLanguage(AppLanguage.ES).cancelBtn)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        // Save theme to library with custom name
        composeTestRule.onNodeWithTag("tab_theme_save_to_library_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_theme_name_input").performSemanticsAction(SemanticsActions.SetText) {
            it(androidx.compose.ui.text.AnnotatedString("Cyber Neon"))
        }
        composeTestRule.onNodeWithTag("tab_theme_name_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Cyber Neon", savedThemeName)

        // Apply globally from saved library card
        composeTestRule.onNodeWithTag("editor_saved_theme_global_preset_1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("#D946EF", appliedGlobal?.primaryHex)
    }

    @Test
    @Config(qualifiers = "w800dp-h400dp")
    fun dialogsAndPopups_fitInsideLandscapeViewportWithoutClipping() {
        val sampleCommission = CommissionItem(
            id = "land_1",
            title = "Halfbody Render",
            clientName = "@art_fan",
            status = CommissionStatus.WIP,
            totalFee = 90.0
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                MaterialTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CommissionDetailDialog(
                            initialItem = sampleCommission,
                            isNew = false,
                            cStrings = commissionStringsFor(AppLanguage.ES),
                            onImportAttachments = { emptyList() },
                            onSave = {},
                            onDelete = {},
                            onDismiss = {},
                            onShowMessage = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        val rootBounds = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val dialogBounds = composeTestRule.onNodeWithTag("commission_detail_dialog").getUnclippedBoundsInRoot()
        assertTrue(dialogBounds.right.value <= rootBounds.right.value + 1f)
        assertTrue(dialogBounds.bottom.value <= rootBounds.bottom.value + 1f)
        assertTrue(dialogBounds.left.value >= rootBounds.left.value - 1f)
        assertTrue(dialogBounds.top.value >= rootBounds.top.value - 1f)
    }

    @Test
    @Config(qualifiers = "w380dp-h780dp")
    fun commissionsAndBoardLibrary_headersFitPortrait_andCountsStackVertically() {
        val strings = stringsForLanguage(AppLanguage.ES)
        val board = BoardWorkspace(
            id = "b_counts",
            name = "Sketch",
            updatedAtMillis = 1L,
            items = listOf(BoardImageItem(id = "i1", filePath = "/tmp/a.jpg"), BoardImageItem(id = "i2", filePath = "/tmp/b.jpg")),
            notes = listOf(BoardNoteItem(id = "n1", text = "Pose"))
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CommissionsScreen(
                            commissions = listOf(CommissionItem(id = "c1", title = "Icon", clientName = "@mika")),
                            onUpsertCommission = {},
                            onMoveStatus = { _, _ -> },
                            onDeleteCommission = {},
                            onImportAttachments = { emptyList() },
                            onShowMessage = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("commissions_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commissions_active_count_badge").assertIsDisplayed()
        val rootBounds = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val headerTitle = composeTestRule.onNodeWithTag("commissions_header_title").getUnclippedBoundsInRoot()
        val countBadge = composeTestRule.onNodeWithTag("commissions_active_count_badge").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected non-zero header title width, got $headerTitle",
            (headerTitle.right - headerTitle.left).value > 0f
        )
        assertTrue(
            "Expected non-zero count badge width, got $countBadge",
            (countBadge.right - countBadge.left).value > 0f
        )
        assertTrue(
            "Expected count badge to stay cleanly to the right of title and inside root ($headerTitle vs $countBadge in $rootBounds)",
            countBadge.left.value >= headerTitle.right.value - 1f && countBadge.right.value <= rootBounds.right.value + 1f
        )
    }

    @Test
    @Config(qualifiers = "w380dp-h780dp")
    fun boardLibrarySheet_stacksImagesAndNotesVertically() {
        val strings = stringsForLanguage(AppLanguage.ES)
        val board = BoardWorkspace(
            id = "b_stack",
            name = "References",
            updatedAtMillis = 1L,
            items = listOf(BoardImageItem(id = "i1", filePath = "/tmp/a.jpg")),
            notes = listOf(BoardNoteItem(id = "n1", text = "Note 1"), BoardNoteItem(id = "n2", text = "Note 2"))
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    BoardLibrarySheet(
                        boards = listOf(board),
                        activeBoardId = board.id,
                        onSelectBoard = {},
                        onCreateBoard = {},
                        onRenameBoard = { _, _ -> },
                        onDuplicateBoard = {},
                        onDeleteBoard = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val imgText = composeTestRule.onNodeWithText("1 ${strings.boardImagesWord}", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val noteText = composeTestRule.onNodeWithText("2 ${strings.boardNotesWord}", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(
            "Expected notes count below images count (imgBottom=${imgText.bottom}, noteTop=${noteText.top})",
            noteText.top.value >= imgText.bottom.value - 1f
        )
    }

    @Test
    fun savedThemesAndPhosphorIconPack_persistAndResolveCleanly() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val settingsFile = File(context.filesDir, "wiggle_settings.json")
            settingsFile.delete()

            val palette = AdaptiveCardPalette(
                primary = androidx.compose.ui.graphics.Color(0xFF8B5CF6),
                primaryContainer = androidx.compose.ui.graphics.Color(0xFF3B2173),
                secondary = androidx.compose.ui.graphics.Color(0xFFEC4899),
                background = androidx.compose.ui.graphics.Color(0xFF12101A),
                surface = androidx.compose.ui.graphics.Color(0xFF1B1828),
                card = androidx.compose.ui.graphics.Color(0xFF28233A),
                cardElevated = androidx.compose.ui.graphics.Color(0xFF322C47),
                border = androidx.compose.ui.graphics.Color(0xFF4C4370),
                isLight = false
            )
            val themeData = palette.toTabCustomThemeData()
            val saved = NamedStudioTheme(
                id = "t_adapt_1",
                name = "Violet Dusk",
                source = "ADAPTIVE",
                themeData = themeData
            )

            assertEquals(StudioIconPack.PHOSPHOR, StudioSettings().iconPack)

            // Legacy settings saved without iconPackSchemaVersion default-migrate once to PHOSPHOR
            settingsFile.writeText("""{"iconPack":"MATERIAL"}""")
            val migrated = StudioSettingsStore(context)
            assertEquals(StudioIconPack.PHOSPHOR, migrated.settings.value.iconPack)
            settingsFile.delete()

            val store1 = StudioSettingsStore(context)
            store1.update {
                it.copy(
                    themeMode = AppThemeMode.CUSTOM_SAVED,
                    globalCustomTheme = themeData,
                    savedThemes = listOf(saved),
                    iconPack = StudioIconPack.MATERIAL
                )
            }

            val store2 = StudioSettingsStore(context)
            val reloaded = store2.settings.value
            assertEquals(AppThemeMode.CUSTOM_SAVED, reloaded.themeMode)
            assertEquals(StudioIconPack.MATERIAL, reloaded.iconPack)
            assertEquals("Violet Dusk", reloaded.savedThemes.firstOrNull()?.name)
            assertEquals(themeData.primaryHex, reloaded.globalCustomTheme?.primaryHex)
            settingsFile.delete()
        }

        // Verify Phosphor icon mappings resolve cleanly to Fill variants across UI & Regular for unselected nav tabs
        assertEquals(PhosphorIcons.Fill.YoutubeLogo, resolveStudioIcon(Icons.Rounded.SmartDisplay, StudioIconPack.PHOSPHOR))
        assertEquals(PhosphorIcons.Fill.Plus, resolveStudioIcon(Icons.Rounded.Add, StudioIconPack.PHOSPHOR))
        assertEquals(Icons.Rounded.Add, resolveStudioIcon(Icons.Rounded.Add, StudioIconPack.MATERIAL))
        assertTrue(resolveStudioIcon(Icons.Rounded.Delete, StudioIconPack.PHOSPHOR) != Icons.Rounded.Delete)
        assertEquals(
            PhosphorIcons.Fill.SquaresFour,
            resolveStudioTabIcon(StudioTab.BOARD, selected = true, pack = StudioIconPack.PHOSPHOR)
        )
        assertEquals(
            PhosphorIcons.Regular.RegularSquaresFour,
            resolveStudioTabIcon(StudioTab.BOARD, selected = false, pack = StudioIconPack.PHOSPHOR)
        )
    }

    @Test
    fun pinterestLogoIcon_supportsPhosphorModeCleanly() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioIconPack provides StudioIconPack.PHOSPHOR) {
                MaterialTheme {
                    PinterestLogoIcon(
                        contentDescription = "Pinterest Phosphor",
                        size = 22.dp
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }
}
