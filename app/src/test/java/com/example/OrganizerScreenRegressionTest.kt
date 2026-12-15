package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.AppLanguage
import com.example.data.LocalStudioStrings
import com.example.data.stringsForLanguage
import com.example.model.CharacterRefItem
import com.example.model.CharacterRefLibrary
import com.example.model.CharacterRefTag
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerTag
import com.example.model.SketchbookWorkspace
import com.example.ui.screens.OrganizerScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrganizerScreenRegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleFolders() = listOf(
        OrganizerFolder(
            id = "f1",
            name = "Poses",
            isInternal = true,
            addedAtMillis = 100L
        ),
        OrganizerFolder(
            id = "f2",
            name = "Hands",
            isInternal = true,
            addedAtMillis = 90L,
            parentFolderId = "f1"
        ),
        OrganizerFolder(
            id = "f_trash",
            name = "Old",
            isInternal = true,
            addedAtMillis = 50L,
            isTrashed = true,
            trashedAtMillis = 200L
        )
    )

    private fun sampleTags() = listOf(
        OrganizerTag(id = "t1", name = "Anatomía", colorHex = "#E85D4A"),
        OrganizerTag(id = "t2", name = "Manos", colorHex = "#2EC4B6", parentTagName = "Anatomía")
    )

    private fun sampleItems() = listOf(
        OrganizedImageItem(
            id = "img1",
            folderId = "f1",
            uriString = "file:///tmp/sample_1.png",
            displayName = "Pose 1",
            tags = listOf("Anatomía"),
            addedAtMillis = 120L
        ),
        OrganizedImageItem(
            id = "img2",
            folderId = "f2",
            uriString = "file:///tmp/sample_2.png",
            displayName = "Hand Study",
            tags = listOf("Manos"),
            addedAtMillis = 110L
        ),
        OrganizedImageItem(
            id = "img3",
            folderId = "f_trash",
            uriString = "file:///tmp/sample_3.png",
            displayName = "Deleted Ref",
            tags = emptyList(),
            addedAtMillis = 80L,
            isTrashed = true,
            trashedAtMillis = 200L
        )
    )

    private fun sampleCharLibs() = listOf(
        CharacterRefLibrary(
            characterId = "char_1",
            characterName = "Elena",
            tags = listOf(CharacterRefTag("ct1", "Outfit", "#E85D4A")),
            items = listOf(
                CharacterRefItem(
                    id = "ci1",
                    uriString = "file:///tmp/char_ref_1.png",
                    displayName = "Coat",
                    tagIds = listOf("ct1"),
                    addedAtMillis = 100L
                )
            )
        )
    )

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun organizerScreen_portraitEntryAndSwitchToExplorer_rendersWithoutCrash() {
        val strings = stringsForLanguage(AppLanguage.ES)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                OrganizerScreen(
                    folders = sampleFolders(),
                    tags = sampleTags(),
                    items = sampleItems(),
                    sketchbooks = listOf(SketchbookWorkspace(id = "sb1", title = "Sketch")),
                    characterLibraries = sampleCharLibs(),
                    onLinkSafFolder = {},
                    onCreateInternalFolder = { _, _ -> },
                    onDeleteFolder = {},
                    onImportPhotosToInternalFolder = { _, _ -> },
                    onRefreshSafFolders = {},
                    onCreateTag = { _, _, _ -> },
                    onDeleteTag = {},
                    onToggleTagOnImages = { _, _ -> },
                    onSendToCards = {},
                    onSendToBoard = {},
                    onSendToSketchbook = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_view_mode_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_sort_chip").assertIsDisplayed()

        // Switch to Explorer mode via View mode menu
        composeTestRule.onNodeWithTag("organizer_view_mode_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(strings.organizerViewExplorer).performClick()
        composeTestRule.waitForIdle()

        // Open Portrait Explorer drawer and navigate to Character mini ref library
        composeTestRule.onNodeWithTag("organizer_explorer_drawer_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explorer_character_char_1").performClick()
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("character_mini_ref_library_panel").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h480dp-land")
    fun organizerScreen_landscape_rendersWithoutCrash() {
        val strings = stringsForLanguage(AppLanguage.ES)
        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                OrganizerScreen(
                    folders = sampleFolders(),
                    tags = sampleTags(),
                    items = sampleItems(),
                    sketchbooks = emptyList(),
                    characterLibraries = sampleCharLibs(),
                    onLinkSafFolder = {},
                    onCreateInternalFolder = { _, _ -> },
                    onDeleteFolder = {},
                    onImportPhotosToInternalFolder = { _, _ -> },
                    onRefreshSafFolders = {},
                    onCreateTag = { _, _, _ -> },
                    onDeleteTag = {},
                    onToggleTagOnImages = { _, _ -> },
                    onSendToCards = {},
                    onSendToBoard = {},
                    onSendToSketchbook = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_view_mode_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_view_mode_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(strings.organizerViewExplorer).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_sidebar").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun organizerScreen_fullscreenInspector_hidesFilenameAndInactiveTags_andPersistsViewMode() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var persistedMode by mutableStateOf(com.example.model.OrganizerViewMode.LIST)
        var showScreen by mutableStateOf(true)
        var testItems by mutableStateOf(sampleItems())
        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                if (showScreen) {
                    OrganizerScreen(
                        folders = sampleFolders(),
                        tags = sampleTags(),
                        items = testItems,
                        sketchbooks = emptyList(),
                        characterLibraries = sampleCharLibs(),
                        persistedViewMode = persistedMode,
                        onViewModeChange = { persistedMode = it },
                        onLinkSafFolder = {},
                        onCreateInternalFolder = { _, _ -> },
                        onDeleteFolder = {},
                        onImportPhotosToInternalFolder = { _, _ -> },
                        onRefreshSafFolders = {},
                        onCreateTag = { _, _, _ -> },
                        onDeleteTag = {},
                        onToggleTagOnImages = { ids, tag ->
                            testItems = testItems.map { item ->
                                if (item.id in ids) {
                                    val nextTags = if (tag in item.tags) item.tags - tag else item.tags + tag
                                    item.copy(tags = nextTags)
                                } else item
                            }
                        },
                        onSendToCards = {},
                        onSendToBoard = {},
                        onSendToSketchbook = { _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Persisted LIST mode renders item filename row; switch to EXPLORER and verify callback updates persistedMode
        composeTestRule.onNodeWithText("Pose 1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_view_mode_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(strings.organizerViewExplorer).performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertEquals(com.example.model.OrganizerViewMode.EXPLORER, persistedMode)

        // Simulate tab leave & return
        showScreen = false
        composeTestRule.waitForIdle()
        showScreen = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_drawer_button").assertIsDisplayed()

        // Open fullscreen inspector for img1 ("Pose 1", has active tag "Anatomía", inactive tag "Manos")
        composeTestRule.onNodeWithContentDescription("Pose 1").performClick()
        composeTestRule.waitForIdle()

        // Image filename banner is hidden in fullscreen inspector
        composeTestRule.onAllNodesWithTag("organizer_inspector_title").assertCountEquals(0)
        // Active tag is shown; inactive tag is hidden behind assign dropdown
        composeTestRule.onNodeWithText("Anatomía").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Manos").assertCountEquals(0)
        composeTestRule.onNodeWithTag("organizer_inspector_assign_tag_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_inspector_assign_tag_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Manos").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manos").performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertTrue(
            testItems.first { it.id == "img1" }.tags.contains("Manos")
        )
        composeTestRule.onNodeWithText("Manos").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun organizerScreen_realAspectMultiTagCleanFullscreenAndLibrariesBrowser_workEndToEnd() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var realAspect by mutableStateOf(false)
        var openedLib: Pair<com.example.ui.components.AppLibraryCategory, String?>? = null
        val groupedTags = listOf(
            OrganizerTag(id = "t1", name = "Anatomía", colorHex = "#E85D4A", groupName = "Dibujo"),
            OrganizerTag(id = "t2", name = "Manos", colorHex = "#2EC4B6", groupName = "Dibujo")
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                OrganizerScreen(
                    folders = sampleFolders(),
                    tags = groupedTags,
                    items = sampleItems(),
                    sketchbooks = listOf(SketchbookWorkspace(id = "sb1", title = "Mi Cuaderno")),
                    characterLibraries = sampleCharLibs(),
                    realAspectRatio = realAspect,
                    onToggleRealAspectRatio = { realAspect = it },
                    gridCellDp = 120f,
                    onOpenAppLibrary = { cat, id -> openedLib = cat to id },
                    onLinkSafFolder = {},
                    onCreateInternalFolder = { _, _ -> },
                    onDeleteFolder = {},
                    onImportPhotosToInternalFolder = { _, _ -> },
                    onRefreshSafFolders = {},
                    onCreateTag = { _, _, _ -> },
                    onDeleteTag = {},
                    onToggleTagOnImages = { _, _ -> },
                    onSendToCards = {},
                    onSendToBoard = {},
                    onSendToSketchbook = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        // Toggle real aspect ratio & verify columns badge displays
        composeTestRule.onNodeWithTag("organizer_real_aspect_chip").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertTrue(realAspect)
        composeTestRule.onNodeWithTag("organizer_columns_badge").assertIsDisplayed()

        // Multi-tag filtering + clear filter button
        composeTestRule.onNodeWithTag("organizer_tag_group_chip_Dibujo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_tag_chip_Anatomía").performClick()
        composeTestRule.onNodeWithTag("organizer_tag_chip_Manos").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Pose 1").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hand Study").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_clear_tags_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("organizer_clear_tags_button").assertCountEquals(0)

        // Open fullscreen inspector and toggle clean UI chrome off/on
        composeTestRule.onNodeWithContentDescription("Pose 1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_inspector_hide_ui_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_inspector_show_ui_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_inspector_hide_ui_button").assertIsDisplayed()
        // Close inspector via back / close button isn't strictly needed; switch screen directly or check libraries chip after closing
        composeTestRule.onNodeWithContentDescription(strings.closeBtn).performClick()
        composeTestRule.waitForIdle()

        // Open App Libraries browser and jump to Sketchbooks library entry
        composeTestRule.onNodeWithTag("organizer_app_libraries_chip").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_libraries_browser").assertIsDisplayed()
        composeTestRule.onNodeWithTag("organizer_lib_open_sketchbooks_sb1").performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertEquals(
            Pair<com.example.ui.components.AppLibraryCategory, String?>(
                com.example.ui.components.AppLibraryCategory.SKETCHBOOKS,
                "sb1"
            ),
            openedLib
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun organizerScreen_explorerPortraitDrawerStaysOpenOnTagToggle_folderNotEmpty_andCharRefTagsWork() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var testCharLibs by mutableStateOf(
            listOf(
                CharacterRefLibrary(
                    characterId = "char_1",
                    characterName = "Elena",
                    tags = listOf(CharacterRefTag("ct1", "Outfit", "#E85D4A")),
                    items = listOf(
                        CharacterRefItem(
                            id = "ci1",
                            uriString = "file:///tmp/char_ref_1.png",
                            displayName = "Coat",
                            tagIds = listOf("ct1"),
                            addedAtMillis = 100L
                        ),
                        CharacterRefItem(
                            id = "ci2",
                            uriString = "file:///tmp/char_ref_2.png",
                            displayName = "Shoes",
                            tagIds = emptyList(),
                            addedAtMillis = 90L
                        )
                    )
                )
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                OrganizerScreen(
                    folders = sampleFolders(),
                    tags = sampleTags(),
                    items = sampleItems(),
                    sketchbooks = emptyList(),
                    characterLibraries = testCharLibs,
                    persistedViewMode = com.example.model.OrganizerViewMode.EXPLORER,
                    onLinkSafFolder = {},
                    onCreateInternalFolder = { _, _ -> },
                    onDeleteFolder = {},
                    onImportPhotosToInternalFolder = { _, _ -> },
                    onRefreshSafFolders = {},
                    onCreateTag = { _, _, _ -> },
                    onDeleteTag = {},
                    onToggleTagOnImages = { _, _ -> },
                    onSendToCards = {},
                    onSendToBoard = {},
                    onSendToSketchbook = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        // Open portrait Explorer sidebar drawer
        composeTestRule.onNodeWithTag("organizer_explorer_drawer_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_sidebar").assertIsDisplayed()

        // Toggle multiple tags one by one: drawer must STAY open instead of dismissing!
        composeTestRule.onNodeWithTag("explorer_tag_Anatomía").performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_sidebar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("explorer_tag_Manos").performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("organizer_explorer_sidebar").assertIsDisplayed()

        // Now tap folder "Poses": drawer closes & folder items are visible (not empty due to lingering tags)
        composeTestRule.onNodeWithText("Poses").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Pose 1").assertIsDisplayed()

        // Switch to Elena's character library and verify Outfit tag filter & Clear filters
        composeTestRule.onNodeWithTag("organizer_explorer_drawer_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("explorer_character_char_1").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Coat").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Shoes").assertIsDisplayed()

        composeTestRule.onNodeWithTag("char_ref_tag_chip_Outfit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Coat").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Shoes").assertCountEquals(0)
        composeTestRule.onNodeWithTag("char_ref_clear_tags_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Shoes").assertIsDisplayed()
    }
}
