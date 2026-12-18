package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CharacterLibraryState
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettings
import com.example.data.stringsForLanguage
import com.example.model.CharacterCardItem
import com.example.model.CharacterLibraryWorkspace
import com.example.ui.components.HeaderTranslucentAsteriskWatermark
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.SettingsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CharactersAndSettingsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleCharacterState(): CharacterLibraryState {
        val card = CharacterCardItem(
            id = "char_1",
            name = "Mira",
            description = "Traveler"
        )
        val lib = CharacterLibraryWorkspace(
            id = "lib_1",
            name = "Mine",
            cards = listOf(card)
        )
        return CharacterLibraryState(
            libraries = listOf(lib),
            activeLibraryId = lib.id,
            activeCardId = card.id
        )
    }

    @Test
    fun charactersScreen_portrait_tuneShowsBothRatioSliders_andKeepsPanelRatioWhenColorsHidden() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var lastPaletteRatio = 0.50f
        var lastPanelRatio = 0.58f

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(390.dp, 800.dp)) {
                        CharactersScreen(
                            state = sampleCharacterState(),
                            onSelectCard = {},
                            onReorderCardsById = {},
                            onNextCard = {},
                            onPreviousCard = {},
                            onCreateCard = {},
                            onSaveToLibrary = {},
                            onDeleteCard = {},
                            onRandomizePalette = {},
                            onApplyExtractedPalette = { true },
                            onAddColor = { true },
                            onRemoveColor = { true },
                            onToggleLockColor = {},
                            onUpdateColorHex = { _, _ -> },
                            onMoveColor = { _, _ -> },
                            onUpdateName = {},
                            onUpdateDescription = {},
                            onAddImageUris = {},
                            onReplaceImageAtIndex = { _, _ -> },
                            onSelectActiveImage = {},
                            onStepActiveImage = {},
                            onRemoveImageAtIndex = {},
                            onSelectLibrary = {},
                            onCreateLibrary = {},
                            onRenameLibrary = { _, _ -> },
                            onDeleteLibrary = {},
                            onShowMessage = {},
                            paletteRatio = lastPaletteRatio,
                            onPaletteRatioChange = { lastPaletteRatio = it },
                            panelRatio = lastPanelRatio,
                            onPanelRatioChange = { lastPanelRatio = it }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("characters_palette_ratio_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("characters_palette_ratio_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("characters_panel_ratio_slider").assertIsDisplayed()

        composeTestRule.onNodeWithTag("characters_panel_ratio_preset_72").performClick()
        assertEquals(0.72f, lastPanelRatio, 0.01f)

        composeTestRule.onNodeWithTag("characters_ratio_preset_22").performClick()
        assertEquals(0.22f, lastPaletteRatio, 0.01f)

        // Hiding colors hides palette slider, while keeping card-vs-panel ratio controls accessible.
        composeTestRule.onNodeWithTag("characters_toggle_image_only_button").performClick()
        composeTestRule.onAllNodesWithTag("characters_palette_ratio_slider").assertCountEquals(0)
        composeTestRule.onNodeWithTag("characters_panel_ratio_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("characters_panel_ratio_preset_38").performClick()
        assertEquals(0.38f, lastPanelRatio, 0.01f)
    }

    @Test
    fun charactersScreen_landscape_adjustsHorizontalSplit_andKeepsActionDockAccessible() {
        val strings = stringsForLanguage(AppLanguage.EN)
        var panelRatio by mutableFloatStateOf(0.58f)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(840.dp, 460.dp)) {
                        CharactersScreen(
                            state = sampleCharacterState(),
                            onSelectCard = {},
                            onReorderCardsById = {},
                            onNextCard = {},
                            onPreviousCard = {},
                            onCreateCard = {},
                            onSaveToLibrary = {},
                            onDeleteCard = {},
                            onRandomizePalette = {},
                            onApplyExtractedPalette = { true },
                            onAddColor = { true },
                            onRemoveColor = { true },
                            onToggleLockColor = {},
                            onUpdateColorHex = { _, _ -> },
                            onMoveColor = { _, _ -> },
                            onUpdateName = {},
                            onUpdateDescription = {},
                            onAddImageUris = {},
                            onReplaceImageAtIndex = { _, _ -> },
                            onSelectActiveImage = {},
                            onStepActiveImage = {},
                            onRemoveImageAtIndex = {},
                            onSelectLibrary = {},
                            onCreateLibrary = {},
                            onRenameLibrary = { _, _ -> },
                            onDeleteLibrary = {},
                            onShowMessage = {},
                            panelRatio = panelRatio,
                            onPanelRatioChange = { panelRatio = it }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("characters_palette_ratio_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("characters_panel_ratio_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("characters_panel_ratio_preset_72").performClick()
        assertEquals(0.72f, panelRatio, 0.01f)

        // Action dock buttons remain present even when right panel is narrowed to 28% in landscape.
        composeTestRule.onNodeWithTag("characters_add_color_button").assertExists()
        composeTestRule.onNodeWithTag("characters_save_button").assertExists()
        composeTestRule.onNodeWithTag("characters_export_png_button").assertExists()
    }

    @Test
    fun settingsScreen_asteriskAnimationToggle_defaultsOffAndDependsOnWatermarkVisibility() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var settingsState by mutableStateOf(StudioSettings())

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(410.dp, 820.dp)) {
                        SettingsScreen(
                            settings = settingsState,
                            importedFonts = emptyList(),
                            autoLockAfterSpin = false,
                            isGuestMode = true,
                            isSigningIn = false,
                            userEmail = null,
                            userDisplayName = null,
                            onSelectTheme = {},
                            onSelectPrimaryFont = {},
                            onSelectSecondaryFont = {},
                            onImportCustomFont = {},
                            onSelectLanguage = {},
                            onToggleAppFullscreen = {},
                            onToggleHideTabLabels = {},
                            onToggleAsteriskTabIcons = {},
                            onToggleAsteriskRoulettePointer = {},
                            onToggleHeaderAsteriskWatermark = {
                                settingsState = settingsState.copy(showHeaderAsteriskWatermark = it)
                            },
                            onToggleAnimateHeaderAsterisk = {
                                settingsState = settingsState.copy(animateHeaderAsteriskWatermark = it)
                            },
                            onToggleShowCardPixelation = {},
                            onToggleTabEnabled = { _, _ -> },
                            onToggleSoundEnabled = {},
                            onToggleAutoLockAfterSpin = {},
                            onRestoreStarterDecks = {},
                            onResetPreferences = {},
                            onSignOut = {},
                            onSignInClick = {}
                        )
                    }
                }
            }
        }

        assertFalse(settingsState.animateHeaderAsteriskWatermark)
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_appearance"))
        composeTestRule.onNodeWithTag("settings_section_header_appearance")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_animate_header_asterisk_switch"))
        composeTestRule.onNodeWithTag("settings_animate_header_asterisk_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOff()
            .performClick()

        assertTrue(settingsState.animateHeaderAsteriskWatermark)
        composeTestRule.onNodeWithTag("settings_animate_header_asterisk_switch").assertIsOn()

        // Turning off the watermark hides the nested animation switch cleanly.
        composeTestRule.onNodeWithTag("settings_header_asterisk_watermark_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertFalse(settingsState.showHeaderAsteriskWatermark)
        composeTestRule.onAllNodesWithTag("settings_animate_header_asterisk_switch").assertCountEquals(0)
    }

    @Test
    fun headerTranslucentAsteriskWatermark_rendersStaticAndAnimatedModes() {
        var animateState by mutableStateOf(false)
        composeTestRule.setContent {
            MaterialTheme {
                HeaderTranslucentAsteriskWatermark(
                    visible = true,
                    tint = MaterialTheme.colorScheme.primary,
                    animate = animateState,
                    modifier = Modifier.size(180.dp)
                )
            }
        }
        composeTestRule.waitForIdle()
        animateState = true
        composeTestRule.mainClock.advanceTimeBy(120L)
        composeTestRule.waitForIdle()
    }

    @Test
    fun settingsScreen_ultraPerformanceMode_defaultsOffAndRevealsCustomControls() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var settingsState by mutableStateOf(StudioSettings())

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(410.dp, 820.dp)) {
                        SettingsScreen(
                            settings = settingsState,
                            importedFonts = emptyList(),
                            autoLockAfterSpin = false,
                            isGuestMode = true,
                            isSigningIn = false,
                            userEmail = null,
                            userDisplayName = null,
                            onSelectTheme = {},
                            onSelectPrimaryFont = {},
                            onSelectSecondaryFont = {},
                            onImportCustomFont = {},
                            onSelectLanguage = {},
                            onToggleAppFullscreen = {},
                            onToggleHideTabLabels = {},
                            onToggleAsteriskTabIcons = {},
                            onToggleAsteriskRoulettePointer = {},
                            onToggleUltraPerformanceMode = {
                                settingsState = settingsState.copy(ultraPerformanceMode = it)
                            },
                            onTogglePerfStrictCulling = {
                                settingsState = settingsState.copy(perfStrictViewportCulling = it)
                            },
                            onSelectPerfDistantCompression = {
                                settingsState = settingsState.copy(perfDistantCompressionLevel = it)
                            },
                            onUpdatePerfCompressionPercent = {
                                settingsState = settingsState.copy(perfCompressionPercent = it)
                            },
                            onTogglePerfImageAntialiasing = {
                                settingsState = settingsState.copy(perfImageAntialiasing = it)
                            },
                            onSelectPerfMaxTexturePx = {
                                settingsState = settingsState.copy(perfMaxTexturePx = it)
                            },
                            onTogglePerfPauseAnimated = {
                                settingsState = settingsState.copy(perfPauseAnimatedBoardItems = it)
                            },
                            onTogglePerfForceRgb565 = {
                                settingsState = settingsState.copy(perfForceRgb565 = it)
                            },
                            onTogglePerfDeferDecode = {
                                settingsState = settingsState.copy(perfDeferDecodeWhileMoving = it)
                            },
                            onTogglePerfDisableEffects = {
                                settingsState = settingsState.copy(perfDisableCanvasEffects = it)
                            },
                            onTogglePerfReduceAnims = {
                                settingsState = settingsState.copy(perfReduceAppAnimations = it)
                            },
                            onToggleShowCardPixelation = {},
                            onToggleTabEnabled = { _, _ -> },
                            onToggleSoundEnabled = {},
                            onToggleAutoLockAfterSpin = {},
                            onRestoreStarterDecks = {},
                            onResetPreferences = {},
                            onSignOut = {},
                            onSignInClick = {}
                        )
                    }
                }
            }
        }

        assertFalse(settingsState.ultraPerformanceMode)
        composeTestRule.onAllNodesWithTag("settings_ultra_performance_switch").assertCountEquals(0)
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_performance"))
        composeTestRule.onNodeWithTag("settings_section_header_performance")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_ultra_performance_card"))
        composeTestRule.onNodeWithTag("settings_perf_renderer_info")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_ultra_performance_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOff()
        composeTestRule.onAllNodesWithTag("settings_perf_strict_culling_switch").assertCountEquals(0)

        // Turning Ultra Performance ON reveals all customizable GPU & board optimization controls
        composeTestRule.onNodeWithTag("settings_ultra_performance_switch").performClick()
        assertTrue(settingsState.ultraPerformanceMode)

        composeTestRule.onNodeWithTag("settings_perf_antialiasing_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfImageAntialiasing)

        composeTestRule.onNodeWithTag("settings_perf_compression_slider")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_perf_compression_value")
            .performScrollTo()
            .assertTextEquals("80%")
        composeTestRule.onNodeWithTag("settings_perf_compression_preset_50")
            .performScrollTo()
            .performClick()
        assertEquals(50, settingsState.perfCompressionPercent)
        composeTestRule.onNodeWithTag("settings_perf_compression_value")
            .assertTextEquals("50%")

        composeTestRule.onNodeWithTag("settings_perf_max_tex_768")
            .performScrollTo()
            .performClick()
        assertEquals(768, settingsState.perfMaxTexturePx)

        composeTestRule.onNodeWithTag("settings_perf_strict_culling_switch")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfStrictViewportCulling)

        composeTestRule.onNodeWithTag("settings_perf_pause_gifs_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfPauseAnimatedBoardItems)

        composeTestRule.onNodeWithTag("settings_perf_rgb565_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfForceRgb565)

        composeTestRule.onNodeWithTag("settings_perf_defer_decode_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfDeferDecodeWhileMoving)

        composeTestRule.onNodeWithTag("settings_perf_disable_effects_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfDisableCanvasEffects)

        composeTestRule.onNodeWithTag("settings_perf_reduce_anims_switch")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        assertFalse(settingsState.perfReduceAppAnimations)
    }

    @Test
    fun settingsScreen_reorganizedSections_boardZoomAndHidePngControls() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var settingsState by mutableStateOf(StudioSettings())

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(410.dp, 820.dp)) {
                        SettingsScreen(
                            settings = settingsState,
                            importedFonts = emptyList(),
                            autoLockAfterSpin = false,
                            isGuestMode = true,
                            isSigningIn = false,
                            userEmail = null,
                            userDisplayName = null,
                            onSelectTheme = {},
                            onSelectPrimaryFont = {},
                            onSelectSecondaryFont = {},
                            onImportCustomFont = {},
                            onSelectLanguage = {},
                            onToggleAppFullscreen = {},
                            onToggleHideTabLabels = {},
                            onToggleAsteriskTabIcons = {},
                            onToggleAsteriskRoulettePointer = {},
                            onToggleShowCardPixelation = {},
                            onToggleShowCardBlur = { settingsState = settingsState.copy(showCardBlur = it) },
                            onSelectBoardZoomIndicatorMode = {
                                settingsState = settingsState.copy(boardZoomIndicatorMode = it)
                            },
                            onToggleHideFilterSavePngButtons = {
                                settingsState = settingsState.copy(hideFilterSavePngButtons = it)
                            },
                            onToggleTabEnabled = { _, _ -> },
                            onToggleSoundEnabled = {},
                            onToggleAutoLockAfterSpin = {},
                            onRestoreStarterDecks = {},
                            onResetPreferences = {},
                            onSignOut = {},
                            onSignInClick = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onAllNodesWithTag("settings_quick_chip_performance").assertCountEquals(0)
        // Board & Filters section starts collapsed; tapping header expands zoom indicator & NSFW/filter controls
        composeTestRule.onAllNodesWithTag("settings_hide_filter_save_png_switch").assertCountEquals(0)
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_board_filters"))
        composeTestRule.onNodeWithTag("settings_section_header_board_filters")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_zoom_mode_on_gesture_end"))
        composeTestRule.onNodeWithTag("settings_zoom_mode_on_gesture_end")
            .performScrollTo()
            .performClick()
        assertEquals(
            com.example.data.BoardZoomIndicatorMode.ON_GESTURE_END,
            settingsState.boardZoomIndicatorMode
        )

        composeTestRule.onNodeWithTag("settings_zoom_mode_realtime")
            .performScrollTo()
            .performClick()
        assertEquals(
            com.example.data.BoardZoomIndicatorMode.REALTIME,
            settingsState.boardZoomIndicatorMode
        )

        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_hide_filter_save_png_switch"))
        composeTestRule.onNodeWithTag("settings_hide_filter_save_png_switch")
            .performScrollTo()
            .assertIsOff()
            .performClick()
        assertFalse(settingsState.hideFilterSavePngButtons)
    }
}
