package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.ALL_DEFAULT_TABS
import com.example.data.AppLanguage
import com.example.data.CommissionsRepository
import com.example.data.DEFAULT_TAB_ORDER
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettings
import com.example.data.commissionStringsFor
import com.example.data.stringsForLanguage
import com.example.model.CommissionChecklistItem
import com.example.model.CommissionDeadlineBadge
import com.example.model.CommissionItem
import com.example.model.CommissionNoteEntry
import com.example.model.CommissionPaymentStatus
import com.example.model.CommissionStatus
import com.example.model.buildCommissionClientSummary
import com.example.model.computeCommissionDeadline
import com.example.overlay.FloatingBoardGeometry
import com.example.overlay.FloatingImagesService
import com.example.overlay.FloatingWindowRect
import com.example.ui.components.CommissionDetailDialog
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.screens.CommissionsScreen
import com.example.ui.screens.SettingsScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CommissionsAndFloatingImagesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun floatingBoardGeometry_minTopInset_preventsWindowsAndPillsFromTrappingUnderStatusBar() {
        val statusBarPx = 96
        val rect = FloatingWindowRect(x = 40, y = -20, width = 400, height = 500)
        val clamped = FloatingBoardGeometry.clampWindowRect(
            rect = rect,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3f,
            edgeBleedPx = 24,
            minTopPx = statusBarPx
        )
        assertEquals(statusBarPx, clamped.y)

        val clampedBubble = FloatingBoardGeometry.clampPointForBox(
            x = 120,
            y = 5,
            boxWidthPx = 210,
            boxHeightPx = 210,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            edgeBleedPx = 30,
            minTopPx = statusBarPx
        )
        assertEquals(statusBarPx, clampedBubble.second)

        val pill = FloatingBoardGeometry.defaultUnlockPillPosition(
            boardRect = FloatingWindowRect(x = 200, y = 0, width = 500, height = 500),
            pillSizePx = 174,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3f,
            edgeBleedPx = 30,
            minTopPx = statusBarPx
        )
        assertTrue(pill.second >= statusBarPx)

        val imgRect = FloatingBoardGeometry.defaultFloatingImageRect(
            indexOffset = 0,
            aspectRatio = 1.5f,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3f,
            edgeBleedPx = 24,
            minTopPx = statusBarPx
        )
        assertTrue(imgRect.y >= statusBarPx)
        val resized = FloatingBoardGeometry.resizeFloatingImageFromCorner(
            startRect = imgRect.copy(y = 10),
            deltaRawX = 120f,
            deltaRawY = 80f,
            aspectRatio = 1.5f,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = 3f,
            edgeBleedPx = 24,
            minTopPx = statusBarPx
        )
        assertEquals(statusBarPx, resized.y)
        assertEquals(1.5f, resized.width.toFloat() / resized.height.toFloat(), 0.05f)
    }

    @Test
    fun floatingImagesService_opacityCycleAndTouchLockAlphaSafe() {
        assertEquals(0.75f, FloatingImagesService.cycleOpacityValue(1.0f), 0.01f)
        assertEquals(0.50f, FloatingImagesService.cycleOpacityValue(0.75f), 0.01f)
        assertEquals(0.35f, FloatingImagesService.cycleOpacityValue(0.50f), 0.01f)
        assertEquals(1.0f, FloatingImagesService.cycleOpacityValue(0.35f), 0.01f)

        assertEquals(0.80f, FloatingImagesService.computeSafeWindowAlpha(1.0f, isTouchLocked = true), 0.001f)
        assertEquals(0.50f, FloatingImagesService.computeSafeWindowAlpha(0.50f, isTouchLocked = true), 0.001f)
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(1.0f, isTouchLocked = false), 0.001f)
    }

    @Test
    fun settingsScreen_reorganizedSections_movesTabStyleToTabsAndResetToBackupDev() {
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
                            onToggleHideTabLabels = { settingsState = settingsState.copy(hideTabLabels = it) },
                            onToggleAsteriskTabIcons = { settingsState = settingsState.copy(asteriskTabIcons = it) },
                            onToggleAsteriskRoulettePointer = {},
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

        // Expanding Appearance does NOT contain tab style toggles anymore
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_appearance"))
        composeTestRule.onNodeWithTag("settings_section_header_appearance")
            .performScrollTo()
            .performClick()
        composeTestRule.onAllNodesWithTag("settings_hide_tab_labels_switch").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("settings_asterisk_tabs_switch").assertCountEquals(0)

        // Expanding Tabs reveals both tab style switches and COMMISSIONS tab toggle
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_tabs"))
        composeTestRule.onNodeWithTag("settings_section_header_tabs")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_hide_tab_labels_switch"))
        composeTestRule.onNodeWithTag("settings_hide_tab_labels_switch")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("toggle_tab_commissions"))
        composeTestRule.onNodeWithTag("toggle_tab_commissions")
            .performScrollTo()
            .assertIsDisplayed()

        // Expanding Backup & System reveals Factory Reset Preferences button
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_backup_dev"))
        composeTestRule.onNodeWithTag("settings_section_header_backup_dev")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_reset_preferences_button"))
        composeTestRule.onNodeWithTag("settings_reset_preferences_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun pinterestLogoIcon_rendersWithAccessibleDescription() {
        composeTestRule.setContent {
            MaterialTheme {
                PinterestLogoIcon(
                    contentDescription = "Pinterest Logo",
                    size = 24.dp
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun commissionsTab_registeredInDefaultsAndModelCalculationsWork() {
        assertTrue(StudioTab.COMMISSIONS.name in ALL_DEFAULT_TABS)
        assertTrue(StudioTab.COMMISSIONS.name in DEFAULT_TAB_ORDER)

        val item = CommissionItem(
            id = "c1",
            title = "Fullbody Cyberpunk",
            clientName = "@nyx_art",
            contactNotes = "PRIVATE EMAIL secret@example.com",
            commissionType = "Fullbody Rendered",
            scopeDescription = "Neon alley background + glowing katana",
            status = CommissionStatus.WIP,
            paymentStatus = CommissionPaymentStatus.DEPOSIT,
            currency = "USD",
            totalFee = 120.0,
            depositAmount = 45.0,
            dueDateMillis = System.currentTimeMillis() + 2L * 86_400_000L,
            checklist = listOf(
                CommissionChecklistItem(label = "Boceto", isDone = true),
                CommissionChecklistItem(label = "Color", isDone = false)
            ),
            notesHistory = listOf(CommissionNoteEntry(text = "Cliente aprobó boceto"))
        )
        assertEquals(75.0, item.remainingBalance, 0.001)
        assertEquals(0.0, item.copy(paymentStatus = CommissionPaymentStatus.PAID).remainingBalance, 0.001)

        val now = 1_700_000_000_000L
        assertTrue(computeCommissionDeadline(now - 2L * 86_400_000L, CommissionStatus.WIP, now) is CommissionDeadlineBadge.Overdue)
        assertEquals(CommissionDeadlineBadge.DueToday, computeCommissionDeadline(now, CommissionStatus.WIP, now))
        assertEquals(CommissionDeadlineBadge.None, computeCommissionDeadline(now - 5L * 86_400_000L, CommissionStatus.PAID_ARCHIVED, now))

        val cStrings = commissionStringsFor(AppLanguage.ES)
        val summary = buildCommissionClientSummary(item, cStrings, now)
        assertTrue(summary.contains("Fullbody Cyberpunk"))
        assertTrue(summary.contains("@nyx_art"))
        assertTrue(summary.contains("75 USD"))
        assertTrue(summary.contains("1/2"))
        // Private contact notes must never leak into the client summary
        assertFalse(summary.contains("PRIVATE EMAIL"))
        assertFalse(summary.contains("secret@example.com"))
    }

    @Test
    fun commissionsRepository_persistsAndReloadsFromDiskCleanly() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            File(context.filesDir, "wiggle_commissions.json").delete()
            val repo1 = CommissionsRepository(context)
            repo1.loadIfNeeded()
            val created = CommissionItem(
                id = "comm_persist_1",
                title = "Bust Sketch",
                clientName = "@aria",
                totalFee = 60.0,
                depositAmount = 20.0,
                paymentStatus = CommissionPaymentStatus.DEPOSIT,
                status = CommissionStatus.QUOTE
            )
            repo1.upsertCommission(created)
            repo1.moveCommissionStatus("comm_persist_1", CommissionStatus.REVIEW)

            val repo2 = CommissionsRepository(context)
            repo2.reloadFromDisk()
            val loaded = repo2.commissions.value.firstOrNull { it.id == "comm_persist_1" }
            assertEquals(CommissionStatus.REVIEW, loaded?.status)
            assertEquals(40.0, loaded?.remainingBalance ?: -1.0, 0.001)
            File(context.filesDir, "wiggle_commissions.json").delete()
        }
    }

    @Test
    fun commissionsScreen_kanbanFiltersMoveAndDetailCopySummary() {
        val strings = stringsForLanguage(AppLanguage.ES)
        val c1 = CommissionItem(
            id = "k1",
            title = "Emote Pack",
            clientName = "@kuro",
            commissionType = "Emotes",
            status = CommissionStatus.QUOTE,
            paymentStatus = CommissionPaymentStatus.UNPAID,
            totalFee = 50.0,
            depositAmount = 0.0
        )
        val c2 = CommissionItem(
            id = "k2",
            title = "Character Sheet",
            clientName = "@luna",
            commissionType = "Ref Sheet",
            status = CommissionStatus.WIP,
            paymentStatus = CommissionPaymentStatus.DEPOSIT,
            totalFee = 200.0,
            depositAmount = 80.0
        )
        var listState by mutableStateOf(listOf(c1, c2))
        var clipboardCaptured = ""
        var toastCaptured = ""

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    val cb = LocalClipboardManager.current
                    Box(modifier = Modifier.size(420.dp, 860.dp)) {
                        CommissionsScreen(
                            commissions = listState,
                            onUpsertCommission = { updated ->
                                val idx = listState.indexOfFirst { it.id == updated.id }
                                listState = if (idx >= 0) {
                                    listState.toMutableList().also { it[idx] = updated }
                                } else {
                                    listOf(updated) + listState
                                }
                            },
                            onMoveStatus = { id, st ->
                                listState = listState.map { if (it.id == id) it.copy(status = st) else it }
                            },
                            onDeleteCommission = { id ->
                                listState = listState.filterNot { it.id == id }
                            },
                            onImportAttachments = { emptyList() },
                            onShowMessage = { msg ->
                                toastCaptured = msg
                                clipboardCaptured = cb.getText()?.text.orEmpty()
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("commission_card_k1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commission_next_btn_k1").assertIsDisplayed()
        // Move k1 forward from QUOTE to WIP via next arrow
        composeTestRule.onNodeWithTag("commission_next_btn_k1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CommissionStatus.WIP, listState.first { it.id == "k1" }.status)

        // Filter by payment status DEPOSIT -> hides k1 (UNPAID), keeps k2 (DEPOSIT)
        composeTestRule.onNodeWithTag("commissions_filter_payment_deposit").performClick()
        composeTestRule.onAllNodesWithTag("commission_card_k1").assertCountEquals(0)
        composeTestRule.onNodeWithTag("commissions_filter_payment_all").performClick()

        // Search query filters cleanly
        composeTestRule.onNodeWithTag("commissions_search_input").performTextInput("Emote")
        composeTestRule.onNodeWithTag("commission_card_k1").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("commission_card_k2").assertCountEquals(0)

        // Tap k1 to open Detail Modal and copy summary to clipboard
        composeTestRule.onNodeWithTag("commission_card_k1").performClick()
        composeTestRule.onNodeWithTag("commission_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commission_copy_summary_btn").performClick()
        assertTrue(clipboardCaptured.contains("Emote Pack"))
        assertTrue(clipboardCaptured.contains("@kuro"))
        assertTrue(toastCaptured.isNotBlank())
    }
}
