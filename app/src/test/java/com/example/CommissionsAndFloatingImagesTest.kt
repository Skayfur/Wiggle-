package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.ALL_DEFAULT_TABS
import com.example.data.AppLanguage
import com.example.data.CommissionsRepository
import com.example.data.DEFAULT_TAB_ORDER
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.TabCustomThemeData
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
import com.example.model.sortCommissionsByPriority
import com.example.overlay.FloatingBoardGeometry
import com.example.overlay.FloatingImageWindowContent
import com.example.overlay.FloatingImageWindowState
import com.example.overlay.FloatingImagesService
import com.example.overlay.FloatingWindowRect
import com.example.ui.components.CommissionDetailDialog
import com.example.ui.components.PinterestLogoIcon
import com.example.ui.screens.CommissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SnapBounds
import com.example.ui.screens.computeResizeSnap
import com.example.ui.screens.computeSnap
import com.example.ui.theme.buildCustomTabColorScheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun floatingImagesService_sliderOpacityAndTouchLockAlphaSafe() {
        // Unlocked windows keep WindowManager.LayoutParams.alpha = 1.0f while content alpha controls opacity
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(0.25f, isTouchLocked = false), 0.001f)
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(0.50f, isTouchLocked = false), 0.001f)
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(1.0f, isTouchLocked = false), 0.001f)
        assertFalse(FloatingImagesService.shouldUseNotTouchableFlag(0.50f, isTouchLocked = false))

        // Touch-locked windows above 0.80f stay full opacity in WindowManager (Compose applies exact opacity)
        // and avoid FLAG_NOT_TOUCHABLE so Android 12+ never dims 100% opaque windows down to 0.80f.
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(1.0f, isTouchLocked = true), 0.001f)
        assertEquals(1.0f, FloatingImagesService.computeSafeWindowAlpha(0.90f, isTouchLocked = true), 0.001f)
        assertFalse(FloatingImagesService.shouldUseNotTouchableFlag(1.0f, isTouchLocked = true))
        assertFalse(FloatingImagesService.shouldUseNotTouchableFlag(0.90f, isTouchLocked = true))

        // Touch-locked passthrough windows at <= 0.80f preserve exact user opacity in params.alpha + FLAG_NOT_TOUCHABLE
        assertEquals(0.80f, FloatingImagesService.computeSafeWindowAlpha(0.80f, isTouchLocked = true), 0.001f)
        assertEquals(0.50f, FloatingImagesService.computeSafeWindowAlpha(0.50f, isTouchLocked = true), 0.001f)
        assertEquals(0.25f, FloatingImagesService.computeSafeWindowAlpha(0.25f, isTouchLocked = true), 0.001f)
        assertTrue(FloatingImagesService.shouldUseNotTouchableFlag(0.80f, isTouchLocked = true))
        assertTrue(FloatingImagesService.shouldUseNotTouchableFlag(0.50f, isTouchLocked = true))
        assertTrue(FloatingImagesService.shouldUseNotTouchableFlag(0.25f, isTouchLocked = true))

        // Drag proxy never uses FLAG_NOT_TOUCHABLE so Android 12+ / OEMs never dim dragged images
        val flagsWithUntouchable = android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val proxyFlags = FloatingImagesService.computeDragProxyFlags(flagsWithUntouchable)
        assertEquals(0, proxyFlags and android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        assertTrue((proxyFlags and android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0)

        // Z-order rotation helper brings touched window to tail without removing views
        assertEquals(
            listOf("b", "c", "a"),
            FloatingImagesService.rotateFrontZOrder(listOf("a", "b", "c"), "a")
        )
        assertEquals(
            listOf("a", "b", "c"),
            FloatingImagesService.rotateFrontZOrder(listOf("a", "b", "c"), "c")
        )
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

        // Expanding Appearance does NOT contain tab style toggles anymore,
        // and DOES reveal Keep Screen On and Per-Tab Custom Themes controls
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_appearance"))
        composeTestRule.onNodeWithTag("settings_section_header_appearance")
            .performScrollTo()
            .performClick()
        composeTestRule.onAllNodesWithTag("settings_hide_tab_labels_switch").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("settings_asterisk_tabs_switch").assertCountEquals(0)
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_keep_screen_on_switch"))
        composeTestRule.onNodeWithTag("settings_keep_screen_on_switch")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_per_tab_theme_btn"))
        composeTestRule.onNodeWithTag("settings_per_tab_theme_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("tab_theme_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_theme_close_btn").performClick()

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
        // UNPAID ("Sin seña") must NOT report a remaining deposit balance
        val unpaid = item.copy(paymentStatus = CommissionPaymentStatus.UNPAID, depositAmount = 20.0)
        assertEquals(0.0, unpaid.remainingBalance, 0.001)

        val now = 1_700_000_000_000L
        assertTrue(computeCommissionDeadline(now - 2L * 86_400_000L, CommissionStatus.WIP, now) is CommissionDeadlineBadge.Overdue)
        assertEquals(CommissionDeadlineBadge.DueToday, computeCommissionDeadline(now, CommissionStatus.WIP, now))
        assertEquals(CommissionDeadlineBadge.None, computeCommissionDeadline(now - 5L * 86_400_000L, CommissionStatus.PAID_ARCHIVED, now))

        val cStrings = commissionStringsFor(AppLanguage.ES)
        val summary = buildCommissionClientSummary(item, cStrings, now)
        assertTrue(summary.contains("Fullbody Cyberpunk"))
        assertTrue(summary.contains("@nyx_art"))
        assertTrue(summary.contains("75 USD"))
        // Private contact notes must never leak into the client summary
        assertFalse(summary.contains("PRIVATE EMAIL"))
        assertFalse(summary.contains("secret@example.com"))

        // UNPAID summary omits deposit/balance lines even if depositAmount > 0
        val unpaidSummary = buildCommissionClientSummary(unpaid, cStrings, now)
        assertFalse(unpaidSummary.contains(cStrings.depositLabel))
        assertFalse(unpaidSummary.contains(cStrings.balanceLabel))

        // Priority sorting places earliest / overdue deadlines at the top and nulls last
        val noDue = CommissionItem(id = "none", title = "Later", clientName = "@c1", dueDateMillis = null, updatedAtMillis = 999L)
        val farDue = CommissionItem(id = "far", title = "Far", clientName = "@c2", dueDateMillis = now + 5L * 86_400_000L, updatedAtMillis = 100L)
        val urgentDue = CommissionItem(id = "urgent", title = "Urgent", clientName = "@c3", dueDateMillis = now + 86_400_000L, updatedAtMillis = 50L)
        val overdue = CommissionItem(id = "over", title = "Overdue", clientName = "@c4", dueDateMillis = now - 86_400_000L, updatedAtMillis = 10L)
        val sortedIds = sortCommissionsByPriority(listOf(noDue, farDue, urgentDue, overdue)).map { it.id }
        assertEquals(listOf("over", "urgent", "far", "none"), sortedIds)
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
            repo1.updateStudioChecklist(listOf(CommissionChecklistItem(id = "chk_1", label = "Enviar bocetos", isDone = true)))

            val repo2 = CommissionsRepository(context)
            repo2.reloadFromDisk()
            val loaded = repo2.commissions.value.firstOrNull { it.id == "comm_persist_1" }
            assertEquals(CommissionStatus.REVIEW, loaded?.status)
            assertEquals(40.0, loaded?.remainingBalance ?: -1.0, 0.001)
            assertEquals(1, repo2.studioChecklist.value.size)
            assertTrue(repo2.studioChecklist.value.first().isDone)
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
        composeTestRule.onNodeWithTag("commissions_filters_row")
            .performScrollToNode(hasTestTag("commissions_filter_payment_deposit"))
        composeTestRule.onNodeWithTag("commissions_filter_payment_deposit").performClick()
        composeTestRule.onAllNodesWithTag("commission_card_k1").assertCountEquals(0)
        composeTestRule.onNodeWithTag("commissions_filters_row")
            .performScrollToNode(hasTestTag("commissions_filter_payment_all"))
        composeTestRule.onNodeWithTag("commissions_filter_payment_all").performClick()

        // Search query filters cleanly
        composeTestRule.onNodeWithTag("commissions_search_input").performTextInput("Emote")
        composeTestRule.onNodeWithTag("commission_card_k1").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("commission_card_k2").assertCountEquals(0)

        // Open board-level Checklist dialog from header button
        composeTestRule.onNodeWithTag("commissions_checklist_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("commissions_checklist_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commissions_checklist_close").performClick()

        // Tap k1 to open Detail Modal (should NOT show deposit/remaining since paymentStatus == UNPAID) and copy summary
        composeTestRule.onNodeWithTag("commission_card_k1").performClick()
        composeTestRule.onNodeWithTag("commission_detail_dialog").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("commission_deposit_input").assertCountEquals(0)
        composeTestRule.onNodeWithTag("commission_copy_summary_btn").performClick()
        assertTrue(clipboardCaptured.contains("Emote Pack"))
        assertTrue(clipboardCaptured.contains("@kuro"))
        assertTrue(toastCaptured.isNotBlank())
    }

    @Test
    fun boardSnapping_flushBordersAndCenterAlignment_workIndependently() {
        val anchor = SnapBounds(id = "anchor", x = 200f, y = 100f, w = 100f, h = 100f)
        // Standard 8dp edge snap vs Flush 0dp border snap
        val withGap = computeSnap(
            selfId = "mover",
            rawX = 305f,
            rawY = 100f,
            w = 100f,
            h = 100f,
            others = listOf(anchor),
            gap = 8f,
            snapEdges = true,
            snapCenters = false
        )
        assertEquals(308f, withGap.x, 0.05f)

        val flush = computeSnap(
            selfId = "mover",
            rawX = 305f,
            rawY = 100f,
            w = 100f,
            h = 100f,
            others = listOf(anchor),
            gap = 0f,
            snapEdges = true,
            snapCenters = false
        )
        assertEquals(300f, flush.x, 0.05f)

        // Center-to-center snapping without edge snapping: anchor center is (250, 150)
        // mover w=80 -> placing rawX at 214 has center at 254 -> snaps to rawX = 210 (center 250)
        val centerOnly = computeSnap(
            selfId = "mover",
            rawX = 214f,
            rawY = 105f,
            w = 80f,
            h = 80f,
            others = listOf(anchor),
            gap = 8f,
            snapEdges = false,
            snapCenters = true
        )
        assertEquals(210f, centerOnly.x, 0.05f)
        assertEquals(110f, centerOnly.y, 0.05f)

        // Resize snap with gapDp = 0f aligns right edge flush against anchor.x (300) when image x=100 -> w=200
        val flushResize = computeResizeSnap(
            selfId = "mover",
            rawWidthDp = 197f,
            x = 100f,
            y = 100f,
            aspectRatio = 1f,
            rotationDeg = 0f,
            isNote = false,
            minWidthDp = 56f,
            maxWidthDp = 2200f,
            others = listOf(anchor),
            gapDp = 0f,
            snapCenters = true
        )
        assertEquals(200f, flushResize.widthDp, 0.05f)
    }

    @Test
    fun studioSettings_keepScreenOnAndPerTabCustomThemePersistence_andColorScheme() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val settingsFile = File(context.filesDir, "wiggle_studio_settings.json")
            settingsFile.delete()

            val customBoard = TabCustomThemeData(
                enabled = true,
                isLight = true,
                primaryHex = "#FF3366",
                secondaryHex = "#22CCAA",
                backgroundHex = "#FAF9F5",
                surfaceHex = "#FFFFFF",
                cardHex = "#F0EFEA",
                textHex = "#1A1B20",
                borderHex = "#D2D0C8",
                primaryFontKey = "SPACE_GROTESK",
                secondaryFontKey = "INTER"
            )
            val defaults = StudioSettings()
            assertTrue(defaults.keepScreenOn)

            val store1 = StudioSettingsStore(context)
            store1.update {
                it.copy(
                    keepScreenOn = false,
                    tabCustomThemes = it.tabCustomThemes + (StudioTab.BOARD.name to customBoard)
                )
            }

            val store2 = StudioSettingsStore(context)
            val reloaded = store2.settings.value
            assertFalse(reloaded.keepScreenOn)
            val loadedBoardTheme = reloaded.tabCustomThemes[StudioTab.BOARD.name]
            assertNotNull(loadedBoardTheme)
            assertEquals(true, loadedBoardTheme?.enabled)
            assertEquals("#FF3366", loadedBoardTheme?.primaryHex)
            assertEquals("SPACE_GROTESK", loadedBoardTheme?.primaryFontKey)

            val scheme = buildCustomTabColorScheme(customBoard)
            assertTrue(scheme.primary.red > 0.9f && scheme.primary.green < 0.3f)
            assertTrue(scheme.background.red > 0.9f)
            settingsFile.delete()
        }
    }

    @Test
    fun allLanguages_includeNewSnapThemeAndChecklistStrings() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(s.boardSnapFlushLabel.isNotBlank())
            assertTrue(s.boardSnapCenterLabel.isNotBlank())
            assertTrue(s.keepScreenOnTitle.isNotBlank())
            assertTrue(s.tabCustomThemesTitle.isNotBlank())
            assertTrue(s.tabCustomThemesResetBtn.isNotBlank())
            val cs = commissionStringsFor(lang)
            assertTrue(cs.checklistBtnLabel.isNotBlank())
            assertTrue(cs.studioChecklistTitle.isNotBlank())
        }
    }

    @Test
    fun floatingImageGeometry_rotate90_swapsContentDimensionsAndAspectCleanly() {
        val density = 3f
        val bleedPx = 24
        val start = FloatingWindowRect(x = 200, y = 400, width = 600 + bleedPx * 2, height = 360 + bleedPx * 2)
        val rotated = FloatingBoardGeometry.rotateFloatingImageRect90(
            rect = start,
            screenWidthPx = 1080,
            screenHeightPx = 2400,
            density = density,
            edgeBleedPx = bleedPx,
            minTopPx = 96
        )
        assertEquals(360 + bleedPx * 2, rotated.width)
        assertEquals(600 + bleedPx * 2, rotated.height)
        assertTrue(rotated.y >= 96)
        assertEquals(0.5f, FloatingBoardGeometry.effectiveImageAspectRatio(2.0f, 90f), 0.001f)
        assertEquals(2.0f, FloatingBoardGeometry.effectiveImageAspectRatio(2.0f, 180f), 0.001f)
        assertEquals(0.5f, FloatingBoardGeometry.effectiveImageAspectRatio(2.0f, 270f), 0.001f)
    }

    @Test
    fun floatingImageWindowContent_hasCornerCloseAndRotate90AndDeferredBringToFront() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var rotateCount = 0
        var closeCount = 0
        var bringToFrontCount = 0
        var state by mutableStateOf(
            FloatingImageWindowState(
                id = "win_1",
                filePath = "/tmp/nonexistent_float.jpg",
                aspectRatio = 1.5f,
                rect = FloatingWindowRect(0, 100, 648, 448),
                rotationDeg = 0f
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Box(modifier = Modifier.size(280.dp, 220.dp)) {
                        FloatingImageWindowContent(
                            state = state,
                            onGetStartRect = { state.rect },
                            onGetBubblePos = { 0 to 0 },
                            onMoveTo = { _, _ -> },
                            onMoveBubbleTo = { _, _ -> },
                            onResizeBy = { _, _, _ -> },
                            onToggleMirror = {},
                            onToggleGrayscale = {},
                            onOpacityChange = {},
                            onToggleMinimized = {},
                            onToggleTouchLock = {},
                            onClose = { closeCount++ },
                            onRotate90 = {
                                rotateCount++
                                state = state.copy(rotationDeg = (state.rotationDeg + 90f) % 360f)
                            },
                            onBringToFront = { bringToFrontCount++ }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("floating_img_rotate_win_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_img_close_win_1").assertIsDisplayed()
        val closeBounds = composeTestRule.onNodeWithTag("floating_img_close_win_1").getUnclippedBoundsInRoot()
        val dockBounds = composeTestRule.onNodeWithTag("floating_img_dock_win_1").getUnclippedBoundsInRoot()
        // Close button must sit in the top-right corner well above the bottom action dock
        assertTrue(
            "Expected corner close button above dock ($closeBounds vs $dockBounds)",
            closeBounds.bottom.value < dockBounds.top.value
        )

        composeTestRule.onNodeWithTag("floating_img_rotate_win_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, rotateCount)
        assertEquals(90f, state.rotationDeg, 0.001f)
        assertEquals(1, bringToFrontCount)

        // Tap the image body -> toggles controls off cleanly and invokes onBringToFront after ACTION_UP
        composeTestRule.onNodeWithTag("floating_image_window_win_1").performTouchInput { click() }
        composeTestRule.waitForIdle()
        assertEquals(2, bringToFrontCount)
        composeTestRule.onAllNodesWithTag("floating_img_dock_win_1").assertCountEquals(0)

        // Tap image body again -> toggles controls back on
        composeTestRule.onNodeWithTag("floating_image_window_win_1").performTouchInput { click() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_img_close_win_1").assertIsDisplayed().performClick()
        assertEquals(1, closeCount)
    }

    @Test
    fun floatingImageWindowContent_gestureHooksFireAroundBringToFront_withoutSwappingOtherWindow() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var sessions by mutableStateOf(
            listOf(
                FloatingImageWindowState(
                    id = "img_a",
                    filePath = "/tmp/nonexistent_a.jpg",
                    aspectRatio = 1f,
                    rect = FloatingWindowRect(20, 120, 320, 320),
                    controlsVisible = true
                ),
                FloatingImageWindowState(
                    id = "img_b",
                    filePath = "/tmp/nonexistent_b.jpg",
                    aspectRatio = 1f,
                    rect = FloatingWindowRect(80, 160, 320, 320),
                    controlsVisible = true
                )
            )
        )
        val events = mutableListOf<String>()
        val movedIds = mutableListOf<String>()
        val initialBRect = sessions.first { it.id == "img_b" }.rect

        fun moveWindow(id: String, nx: Int, ny: Int) {
            movedIds += id
            sessions = sessions.map { s ->
                if (s.id == id) s.copy(rect = s.rect.copy(x = nx, y = ny)) else s
            }
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    Column(modifier = Modifier.size(300.dp, 620.dp)) {
                        sessions.forEach { winState ->
                            Box(modifier = Modifier.size(220.dp, 220.dp)) {
                                FloatingImageWindowContent(
                                    state = winState,
                                    onGetStartRect = { winState.rect },
                                    onGetBubblePos = { 0 to 0 },
                                    onMoveTo = { nx, ny -> moveWindow(winState.id, nx, ny) },
                                    onMoveBubbleTo = { _, _ -> },
                                    onResizeBy = { _, _, _ -> },
                                    onToggleMirror = {},
                                    onToggleGrayscale = {},
                                    onOpacityChange = {},
                                    onToggleMinimized = {},
                                    onToggleTouchLock = {},
                                    onClose = {},
                                    onBringToFront = { events += "front:${winState.id}" },
                                    onGestureStart = { events += "start:${winState.id}" },
                                    onGestureEnd = { events += "end:${winState.id}" },
                                    onTapBodyForId = { tid ->
                                        sessions = sessions.map { s ->
                                            if (s.id == tid) s.copy(controlsVisible = !s.controlsVisible) else s
                                        }
                                    },
                                    onControlsChangedForId = { tid, vis, slider ->
                                        sessions = sessions.map { s ->
                                            if (s.id == tid) s.copy(controlsVisible = vis, showOpacitySlider = slider) else s
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Drag img_a: start -> front must fire on ACTION_DOWN, end on ACTION_UP, and img_b must stay untouched.
        composeTestRule.onNodeWithTag("floating_image_window_img_a").performTouchInput {
            down(0, androidx.compose.ui.geometry.Offset(width * 0.5f, height * 0.4f))
            advanceEventTime(30L)
            moveBy(0, androidx.compose.ui.geometry.Offset(60f, 50f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf("start:img_a", "front:img_a", "end:img_a"), events)
        assertTrue(movedIds.isNotEmpty())
        assertTrue(movedIds.all { it == "img_a" })
        assertEquals(initialBRect, sessions.first { it.id == "img_b" }.rect)

        // Tap img_b -> toggles controls off and back on cleanly without affecting img_a
        composeTestRule.onNodeWithTag("floating_image_window_img_b").performTouchInput { click() }
        composeTestRule.waitForIdle()
        assertFalse(sessions.first { it.id == "img_b" }.controlsVisible)
        composeTestRule.onAllNodesWithTag("floating_img_dock_img_b").assertCountEquals(0)
        assertTrue(sessions.first { it.id == "img_a" }.controlsVisible)

        composeTestRule.onNodeWithTag("floating_image_window_img_b").performTouchInput { click() }
        composeTestRule.waitForIdle()
        assertTrue(sessions.first { it.id == "img_b" }.controlsVisible)
        composeTestRule.onNodeWithTag("floating_img_dock_img_b").assertIsDisplayed()
    }

    @Test
    fun fullscreenReferenceDialog_usesHorizontalSwipeInsteadOfBottomArrows() {
        val strings = stringsForLanguage(AppLanguage.ES)
        var prevCount = 0
        var nextCount = 0
        val card1 = com.example.model.ReferenceCard(
            id = "rc_1",
            filePath = "/tmp/nonexistent_rc1.jpg",
            label = "Card 1",
            createdAtMillis = 1L
        )
        val card2 = com.example.model.ReferenceCard(
            id = "rc_2",
            filePath = "/tmp/nonexistent_rc2.jpg",
            label = "Card 2",
            createdAtMillis = 2L
        )
        var currentCard by mutableStateOf(card1)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides strings) {
                MaterialTheme {
                    com.example.ui.screens.FullscreenReferenceDialog(
                        visible = true,
                        card = currentCard,
                        importedFonts = emptyList(),
                        formattedTime = "00:30",
                        timerFontFamily = androidx.compose.ui.text.font.FontFamily.Default,
                        sessionState = com.example.ui.viewmodel.ReferenceSessionState(),
                        showTimer = true,
                        pixelDim = 0,
                        blurRadius = 0f,
                        showPixelationToggle = true,
                        showBlurToggle = true,
                        enableDoubleReferenceCards = false,
                        doubleDisplayMode = 0,
                        onSelectDoubleDisplayMode = {},
                        onPickSecondaryImage = {},
                        onClearSecondaryImage = {},
                        rotationDeg = 0f,
                        mirrorScaleX = 1f,
                        grayscaleFilter = null,
                        hasMultipleCards = true,
                        onDismiss = {},
                        onToggleMirror = {},
                        onRotateRight = {},
                        onToggleGrayscale = {},
                        onCyclePixelMode = {},
                        onToggleBlur = {},
                        onExportPixelPng = {},
                        onExportBlurPng = {},
                        onToggleRunning = {},
                        onPreviousCard = {
                            prevCount++
                            currentCard = card1
                        },
                        onNextCard = {
                            nextCount++
                            currentCard = card2
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Bottom prev/next arrow buttons must be removed
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription(strings.cardsPrevDesc))
            .assertCountEquals(0)
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasContentDescription(strings.cardsNextDesc))
            .assertCountEquals(0)

        // Swipe left -> next card
        composeTestRule.onNodeWithTag("ref_fullscreen_viewer").performTouchInput {
            down(0, androidx.compose.ui.geometry.Offset(width * 0.8f, height * 0.5f))
            advanceEventTime(20L)
            moveTo(0, androidx.compose.ui.geometry.Offset(width * 0.2f, height * 0.5f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertEquals(1, nextCount)
        assertEquals("rc_2", currentCard.id)

        // Swipe right -> previous card
        composeTestRule.onNodeWithTag("ref_fullscreen_viewer").performTouchInput {
            down(0, androidx.compose.ui.geometry.Offset(width * 0.2f, height * 0.5f))
            advanceEventTime(20L)
            moveTo(0, androidx.compose.ui.geometry.Offset(width * 0.8f, height * 0.5f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertEquals(1, prevCount)
        assertEquals("rc_1", currentCard.id)
    }

    @Test
    fun settingsScreen_defaultsAllAccordionsCollapsedAndOmitsBackupVersionBadge() {
        val strings = stringsForLanguage(AppLanguage.ES)
        val settingsState = StudioSettings()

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
                            onToggleTabEnabled = { _, _ -> },
                            onToggleSoundEnabled = {},
                            onToggleAutoLockAfterSpin = {},
                            onRestoreStarterDecks = {},
                            onResetPreferences = {},
                            onSignOut = {},
                            onSignInClick = {},
                            currentVersionName = "1.3.5"
                        )
                    }
                }
            }
        }

        composeTestRule.onAllNodesWithTag("settings_ultra_performance_switch").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("settings_reset_preferences_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("settings_main_list")
            .performScrollToNode(hasTestTag("settings_section_header_backup_dev"))
        composeTestRule.onNodeWithTag("settings_section_header_backup_dev").assertIsDisplayed()
        composeTestRule.onAllNodes(
            hasTestTag("settings_section_header_backup_dev") and hasAnyDescendant(hasText("v1.3.5"))
        ).assertCountEquals(0)
    }
}
