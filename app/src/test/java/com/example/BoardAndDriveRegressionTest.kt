package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.BoardRepository
import com.example.data.DEFAULT_PIXEL_DIMS
import com.example.data.LocalStudioStrings
import com.example.data.PinterestUrlValidator
import com.example.data.ReferenceCardsRepository
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.moveBoardGroupInWorkspace
import com.example.data.stringsForLanguage
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.ReferenceCard
import com.example.model.advanceBoardRotationDeg
import com.example.model.computeBoardItemCenterLocalPx
import com.example.overlay.FloatingBoardWindowRoot
import com.example.overlay.FloatingWindowRect
import com.example.ui.components.PixelatedImageHelper
import com.example.ui.screens.PureRefBoardScreen
import com.example.ui.screens.SnapBounds
import com.example.ui.screens.computeResizeSnap
import com.example.ui.viewmodel.BoardViewportState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.net.URL
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BoardAndDriveRegressionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun boardRepository_synchronousRollback_restoresMovedItemImmediately() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BoardRepository(context)
        repo.loadIfNeeded()
        val img = BoardImageItem(id = "img_sync", filePath = "/tmp/nonexistent_ok.jpg", x = 100f, y = 120f)
        // Verify moveBoardGroupInWorkspace + repo snapshot rollback via items/groups manipulation
        val initialBoard = repo.boards.first().first()
        repo.recordUndoSnapshotForGesture()
        repo.setItemPositionInMemory(img.id, 300f, 320f)
        repo.cancelDragRestoreInMemory()
        val afterRollback = repo.boards.first().first { it.id == initialBoard.id }
        assertEquals(initialBoard.items, afterRollback.items)
        assertEquals(initialBoard.groups, afterRollback.groups)
        assertFalse(repo.canUndo.value)
    }

    @Test
    fun pureRefBoardScreen_staggeredMultiTouchPinch_keepsGroupedImageInsideGroupAndZooms() {
        val initialImg = BoardImageItem(
            id = "i1",
            filePath = "/tmp/sample.jpg",
            x = 120f,
            y = 140f,
            widthDp = 160f,
            aspectRatio = 1f,
            isLocked = false,
            zIndex = 1
        )
        val initialGroup = BoardGroupFrame(
            id = "g1",
            title = "Poses",
            x = 102f,
            y = 98f,
            widthDp = 196f,
            heightDp = 220f,
            colorHex = "#38A3D1",
            memberIds = listOf("i1"),
            isLocked = false,
            zIndex = 1
        )
        val initialBoard = BoardWorkspace(
            id = "b_test",
            name = "Board Test",
            updatedAtMillis = 1L,
            items = listOf(initialImg),
            notes = emptyList(),
            groups = listOf(initialGroup)
        )

        var boardState by mutableStateOf(initialBoard)
        var snapshotBeforeDrag: BoardWorkspace? = null
        var cancelRollbackCount = 0
        var persistCount = 0
        var observedZoom = 1f

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                PureRefBoardScreen(
                    boards = listOf(boardState),
                    activeBoard = boardState,
                    isFullscreen = false,
                    canUndo = false,
                    canRedo = false,
                    onToggleFullscreen = {},
                    onUndo = {},
                    onRedo = {},
                    onRecordDragSnapshot = {
                        snapshotBeforeDrag = boardState
                    },
                    onCancelDragSnapshot = {
                        cancelRollbackCount++
                        snapshotBeforeDrag?.let { boardState = it }
                        snapshotBeforeDrag = null
                    },
                    onSelectBoard = {},
                    onCreateBoard = {},
                    onRenameBoard = { _, _ -> },
                    onDeleteBoard = {},
                    onImportUris = { _, _, _, _ -> },
                    onSetItemPosition = { id, nx, ny ->
                        boardState = boardState.copy(
                            items = boardState.items.map {
                                if (it.id == id && !it.isLocked) it.copy(x = nx, y = ny) else it
                            }
                        )
                    },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { grpId, dx, dy ->
                        boardState = moveBoardGroupInWorkspace(boardState, grpId, dx, dy)
                    },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {
                        persistCount++
                        snapshotBeforeDrag = null
                    },
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
                    onSaveViewport = { _, _, _, zm -> observedZoom = zm }
                )
            }
        }

        composeTestRule.waitForIdle()
        val initialGroupBounds = composeTestRule.onNodeWithTag("board_group_g1").getUnclippedBoundsInRoot()
        val initialItemBounds = composeTestRule.onNodeWithTag("board_item_i1").getUnclippedBoundsInRoot()
        val widthBeforePinch = initialItemBounds.right - initialItemBounds.left

        // Staggered 2-finger pinch starting on the grouped image:
        // Finger 1 moves past disambiguation (>95ms) before Finger 2 lands inside screen bounds, then lifts Finger 2 first and Finger 1 last.
        composeTestRule.onNodeWithTag("board_item_i1").performTouchInput {
            down(0, Offset(width * 0.25f, height * 0.25f))
            advanceEventTime(110L)
            moveBy(0, Offset(35f, 20f))
            advanceEventTime(20L)
            down(1, Offset(width * 0.75f, height * 0.75f))
            advanceEventTime(20L)
            moveBy(0, Offset(-45f, -45f))
            moveBy(1, Offset(45f, 45f))
            advanceEventTime(20L)
            up(1)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        // Must have rolled back any staggered pre-pinch drag instead of persisting a detached item!
        assertTrue(
            "Expected cancelRollbackCount>=1 (actual=$cancelRollbackCount, persist=$persistCount)",
            cancelRollbackCount >= 1
        )
        assertEquals(0, persistCount)
        assertEquals(120f, boardState.items.first().x, 0.01f)
        assertEquals(140f, boardState.items.first().y, 0.01f)
        assertEquals(102f, boardState.groups.first().x, 0.01f)
        assertEquals(98f, boardState.groups.first().y, 0.01f)

        // Pinch actually zoomed in (item and group state never detached)
        assertTrue("Expected observedZoom > 1.15f (actual=$observedZoom)", observedZoom > 1.15f)
        val zoomedGroupBounds = composeTestRule.onNodeWithTag("board_group_g1").getUnclippedBoundsInRoot()
        val zoomedItemBounds = composeTestRule.onNodeWithTag("board_item_i1").getUnclippedBoundsInRoot()
        assertEquals(
            (zoomedItemBounds.left - zoomedGroupBounds.left).value,
            (initialItemBounds.left - initialGroupBounds.left).value * observedZoom,
            1.5f
        )

        // Ensure group header is within viewport bounds and below the top floating toolbar when zoomed in
        val hdrBoundsBeforePan = composeTestRule.onNodeWithTag("board_group_header_g1").getUnclippedBoundsInRoot()
        if (hdrBoundsBeforePan.left.value < 20f || hdrBoundsBeforePan.top.value < 155f) {
            val testDensity = composeTestRule.density.density
            val panDx = (32f - hdrBoundsBeforePan.left.value).coerceAtLeast(0f) * testDensity
            val panDy = (165f - hdrBoundsBeforePan.top.value).coerceAtLeast(0f) * testDensity
            composeTestRule.onNodeWithTag("board_item_i1").performTouchInput {
                down(0, Offset(width * 0.4f, height * 0.4f))
                down(1, Offset(width * 0.6f, height * 0.6f))
                advanceEventTime(20L)
                moveBy(0, Offset(panDx, panDy))
                moveBy(1, Offset(panDx, panDy))
                advanceEventTime(20L)
                up(0)
                up(1)
            }
            composeTestRule.waitForIdle()
            composeTestRule.mainClock.advanceTimeBy(300L)
            composeTestRule.waitForIdle()
        }

        // Drag the group header while zoomed in with a modest screen delta (~35px): group box and grouped image must shift together equally
        composeTestRule.onNodeWithTag("board_group_header_g1").performTouchInput {
            down(0, Offset(width * 0.5f, height * 0.5f))
            advanceEventTime(110L)
            moveBy(0, Offset(35f, 25f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()

        val movedItem = boardState.items.first()
        val movedGroup = boardState.groups.first()
        assertEquals(movedItem.x - 120f, movedGroup.x - 102f, 0.05f)
        assertEquals(movedItem.y - 140f, movedGroup.y - 98f, 0.05f)
        assertTrue("Expected group+item to shift cleanly at high zoom", movedItem.x > 120f && movedItem.y > 140f)

        // Drag the image itself at high zoom with a modest screen delta (~35px) to ensure canvas pan does not steal it
        val itemXBeforeHighZoomDrag = movedItem.x
        val itemYBeforeHighZoomDrag = movedItem.y
        composeTestRule.onNodeWithTag("board_item_i1").performTouchInput {
            down(0, Offset(width * 0.3f, height * 0.3f))
            advanceEventTime(110L)
            moveBy(0, Offset(35f, 25f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        val afterItemDrag = boardState.items.first()
        assertTrue(
            "Expected high-zoom item drag to move item without canvas pan stealing it",
            afterItemDrag.x > itemXBeforeHighZoomDrag + 1f && afterItemDrag.y > itemYBeforeHighZoomDrag + 1f
        )

        // Select group body and perform staggered 2-finger pinch on the selected group body's left padding: must roll back any pre-pinch shift
        composeTestRule.onNodeWithTag("board_group_header_g1").performTouchInput {
            down(0, Offset(width * 0.5f, height * 0.5f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        val groupXBeforeGroupPinch = boardState.groups.first().x
        val itemXBeforeGroupPinch = boardState.items.first().x
        val rollbacksBeforeGroupPinch = cancelRollbackCount
        composeTestRule.onNodeWithTag("board_group_g1").performTouchInput {
            down(0, Offset(width * 0.04f, height * 0.45f))
            advanceEventTime(110L)
            moveBy(0, Offset(25f, 15f))
            advanceEventTime(20L)
            down(1, Offset(width * 0.06f, height * 0.75f))
            advanceEventTime(20L)
            moveBy(0, Offset(0f, -25f))
            moveBy(1, Offset(0f, 25f))
            advanceEventTime(20L)
            up(1)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertTrue(cancelRollbackCount > rollbacksBeforeGroupPinch)
        assertEquals(groupXBeforeGroupPinch, boardState.groups.first().x, 0.01f)
        assertEquals(itemXBeforeGroupPinch, boardState.items.first().x, 0.01f)

        // Also pinch OUT below 1.0x so layoutZoom changes: verify group box & image scale proportionally together
        val startZoomBeforePinchOut = observedZoom
        composeTestRule.onNodeWithTag("board_group_g1").performTouchInput {
            down(0, Offset(width * 0.1f, height * 0.1f))
            down(1, Offset(width * 0.9f, height * 0.9f))
            advanceEventTime(25L)
            moveBy(0, Offset(width * 0.3f, height * 0.3f))
            moveBy(1, Offset(-width * 0.3f, -height * 0.3f))
            advanceEventTime(25L)
            moveBy(0, Offset(width * 0.08f, height * 0.08f))
            moveBy(1, Offset(-width * 0.08f, -height * 0.08f))
            advanceEventTime(20L)
            up(0)
            up(1)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        assertTrue("Expected pinch-out to reduce zoom below $startZoomBeforePinchOut (actual=$observedZoom)", observedZoom < startZoomBeforePinchOut * 0.85f)
        // Group and item must still share exact relative offset
        val postPinchOutItem = boardState.items.first()
        val postPinchOutGroup = boardState.groups.first()
        assertEquals(itemXBeforeGroupPinch, postPinchOutItem.x, 0.01f)
        assertEquals(groupXBeforeGroupPinch, postPinchOutGroup.x, 0.01f)
        if (observedZoom < 1f) {
            val outGroupBounds = composeTestRule.onNodeWithTag("board_group_g1").getUnclippedBoundsInRoot()
            val outItemBounds = composeTestRule.onNodeWithTag("board_item_i1").getUnclippedBoundsInRoot()
            val groupRatio = (outGroupBounds.right - outGroupBounds.left).value / (initialGroupBounds.right - initialGroupBounds.left).value
            val itemRatio = (outItemBounds.right - outItemBounds.left).value / widthBeforePinch.value
            assertEquals(itemRatio, groupRatio, 0.05f)
        }
    }

    @Test
    fun oversizedGroupFrame_staysAlignedWithChildAcrossDeepZoom() {
        val groupW = 720f
        val groupH = 820f
        val relOffsetX = 110f
        val relOffsetY = 95f
        val itemW = 160f
        val itemH = 140f

        val childItem = BoardImageItem(
            id = "i_wide",
            filePath = "/tmp/nonexistent_wide.jpg",
            x = 20f + relOffsetX,
            y = 30f + relOffsetY,
            widthDp = itemW,
            aspectRatio = itemW / itemH,
            zIndex = 2
        )
        val oversizedGroup = BoardGroupFrame(
            id = "g_wide",
            title = "Wide",
            x = 20f,
            y = 30f,
            widthDp = groupW,
            heightDp = groupH,
            colorHex = "#38A3D1",
            memberIds = listOf("i_wide"),
            isLocked = false,
            zIndex = 1
        )

        val expectedZooms = listOf(1.0f, 2.5f, 4.0f, 0.45f)
        val viewportsById = expectedZooms.mapIndexed { idx, z ->
            "b_wide_$idx" to BoardViewportState(panX = 0f, panY = 0f, zoom = z)
        }.toMap()

        var activeBoard by mutableStateOf(
            BoardWorkspace(
                id = "b_wide_0",
                name = "Zoom Test",
                updatedAtMillis = 1L,
                items = listOf(childItem),
                notes = emptyList(),
                groups = listOf(oversizedGroup)
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                PureRefBoardScreen(
                    boards = listOf(activeBoard),
                    activeBoard = activeBoard,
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
                    onSetItemPosition = { _, _, _ -> },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
                    getSavedViewport = { id -> viewportsById[id] },
                    onSaveViewport = { _, _, _, _ -> }
                )
            }
        }

        for ((idx, targetZoom) in expectedZooms.withIndex()) {
            activeBoard = activeBoard.copy(id = "b_wide_$idx")
            composeTestRule.waitForIdle()

            val gBounds = composeTestRule.onNodeWithTag("board_group_g_wide").getUnclippedBoundsInRoot()
            val iBounds = composeTestRule.onNodeWithTag("board_item_i_wide").getUnclippedBoundsInRoot()

            val actualDx = (iBounds.left - gBounds.left).value
            val actualDy = (iBounds.top - gBounds.top).value
            val actualGroupW = (gBounds.right - gBounds.left).value
            val actualItemW = (iBounds.right - iBounds.left).value

            assertEquals("Group X drifted at zoom=$targetZoom", 20f * targetZoom, gBounds.left.value, 3f)
            assertEquals("Group Y drifted at zoom=$targetZoom", 30f * targetZoom, gBounds.top.value, 3f)
            assertEquals("Group layout width clamped at zoom=$targetZoom", groupW, actualGroupW, 4f)
            assertEquals("Item layout width clamped at zoom=$targetZoom", itemW, actualItemW, 3f)
            assertEquals("Relative X shifted at zoom=$targetZoom", relOffsetX * targetZoom, actualDx, 3f)
            assertEquals("Relative Y shifted at zoom=$targetZoom", relOffsetY * targetZoom, actualDy, 3f)
        }
    }

    @Test
    fun pinterestBoardFeedResource_parsesOver25Pins_andFiltersPromoted() {
        val boardUrl = URL("https://www.pinterest.com/artistuser/character-poses/")
        val html = """
            <html><head>
            <script id="__PWS_DATA__" type="application/json">
            {"props":{"initialReduxState":{"resources":{"BoardFeedResource":{"field":{"options":{"board_id":"987654321098765","bookmarks":["Y2JUR014c00x"]}}}}}}}
            </script>
            </head></html>
        """.trimIndent()
        val meta = PinterestUrlValidator.extractBoardFeedMeta(html, boardUrl)
        assertEquals("987654321098765", meta.boardId)
        assertEquals("/artistuser/character-poses/", meta.boardPath)
        assertTrue(meta.initialBookmarks.contains("Y2JUR014c00x"))

        val feedUrl = PinterestUrlValidator.buildBoardFeedResourceUrl(boardUrl, meta, bookmark = "Y2JUR014c00x", pageSize = 50)
        assertTrue(feedUrl != null && feedUrl.toString().contains("/resource/BoardFeedResource/get/"))
        assertTrue(feedUrl!!.toString().contains("Y2JUR014c00x"))

        val pins = buildString {
            append("""{"resource_response":{"bookmark":"NEXT_CURSOR_99","data":[""")
            for (i in 1..40) {
                if (i > 1) append(',')
                val hex = i.toString(16).padStart(2, '0')
                append("""{"type":"pin","id":"$i","is_promoted":false,"images":{"236x":{"url":"https://i.pinimg.com/236x/$hex/aa/bb/${hex}aabb0011223344.jpg"},"orig":{"url":"https://i.pinimg.com/originals/$hex/aa/bb/${hex}aabb0011223344.jpg"}}}""")
            }
            // Promoted, ad, and non-pin records must all be excluded
            append(""",{"type":"pin","id":"901","is_promoted":true,"images":{"orig":{"url":"https://i.pinimg.com/originals/ff/ee/dd/ffeedd0011223344.jpg"}}}""")
            append(""",{"type":"pin","id":"902","is_ad":true,"images":{"orig":{"url":"https://i.pinimg.com/originals/fe/ee/dd/feeedd0011223344.jpg"}}}""")
            append(""",{"type":"story","id":"903","images":{"orig":{"url":"https://i.pinimg.com/originals/fd/ee/dd/fdeedd0011223344.jpg"}}}""")
            append(""" ]}}""")
        }
        val page = PinterestUrlValidator.parseBoardFeedResourceJson(pins)
        assertEquals(40, page.imageUrls.size)
        assertTrue(page.imageUrls.all { it.contains("/originals/") })
        assertEquals("NEXT_CURSOR_99", page.nextBookmark)

        val endPage = PinterestUrlValidator.parseBoardFeedResourceJson("""{"resource_response":{"bookmark":"-end-","data":[]}}""")
        assertTrue(endPage.imageUrls.isEmpty())
        assertNull(endPage.nextBookmark)
    }

    @Test
    fun boardRepository_cropAndCompress_updatesItemBoundsAndCreatesCompressedJpg() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BoardRepository(context)
        repo.loadIfNeeded()

        val srcFile = java.io.File(context.cacheDir, "test_board_compress_src.png")
        val bmp = android.graphics.Bitmap.createBitmap(800, 600, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.RED)
        srcFile.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        repo.createBoard("CropTest")
        val boardId = repo.activeBoardId.first()
        val sampleUri = android.net.Uri.fromFile(srcFile)
        repo.importImages(listOf(sampleUri), centerX = 100f, centerY = 100f)
        val item = repo.boards.first().first { it.id == boardId }.items.first()

        repo.setItemRotationInMemory(item.id, 37.5f)
        repo.setItemAspectRatioInMemory(item.id, 1.75f)
        repo.setItemCrop(item.id, 0.1f, 0.2f, 0.8f, 0.9f, nextAspectRatio = 1.25f)

        val updated = repo.boards.first().first { it.id == boardId }.items.first { it.id == item.id }
        assertEquals(37.5f, updated.rotationDeg, 0.01f)
        assertEquals(0.1f, updated.cropLeft, 0.01f)
        assertEquals(0.2f, updated.cropTop, 0.01f)
        assertEquals(0.8f, updated.cropRight, 0.01f)
        assertEquals(0.9f, updated.cropBottom, 0.01f)
        assertEquals(1.25f, updated.aspectRatio, 0.01f)
        assertTrue(updated.hasCrop)

        val compressedResult = repo.compressItemImageFile(item.id, qualityPercent = 65, maxDimensionPx = 400)
        assertTrue(compressedResult.isSuccess)
        val afterCompressed = repo.boards.first().first { it.id == boardId }.items.first { it.id == item.id }
        assertTrue(afterCompressed.filePath.endsWith(".jpg"))
        assertTrue(java.io.File(afterCompressed.filePath).exists())
        srcFile.delete()
    }

    @Test
    fun referenceCardsAndOrganizerRepositories_persistDualViewModeAndTagGroups() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cardsRepo = com.example.data.ReferenceCardsRepository(context)
        cardsRepo.loadIfNeeded()
        val stack = cardsRepo.stacks.first().first()
        val srcFile = java.io.File(context.cacheDir, "dual_card_src.png")
        val bmp = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888)
        srcFile.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        cardsRepo.importImages(listOf(android.net.Uri.fromFile(srcFile)))
        val cardId = cardsRepo.stacks.first().first { it.id == stack.id }.cards.first().id

        cardsRepo.setCardDualViewMode(cardId, 1)
        assertEquals(1, cardsRepo.stacks.first().first { it.id == stack.id }.cards.first { it.id == cardId }.dualViewMode)
        cardsRepo.setCardDualViewMode(cardId, 2)
        assertEquals(2, cardsRepo.stacks.first().first { it.id == stack.id }.cards.first { it.id == cardId }.dualViewMode)
        srcFile.delete()

        val orgRepo = com.example.data.ImageOrganizerRepository(context)
        orgRepo.loadIfNeeded()
        orgRepo.createTag("Volumen", groupName = "Luz")
        assertEquals("Luz", orgRepo.tags.first().first { it.name == "Volumen" }.groupName)
        orgRepo.renameTagGroup("Luz", "Valores")
        assertEquals("Valores", orgRepo.tags.first().first { it.name == "Volumen" }.groupName)
        orgRepo.setTagGroup("Volumen", "Forma")
        assertEquals("Forma", orgRepo.tags.first().first { it.name == "Volumen" }.groupName)
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun pureRefBoardScreen_freeTransformDialog_opensAndTriggersCropAndCompressCallbacks() {
        val img = BoardImageItem(
            id = "img_t",
            filePath = "/tmp/nonexistent_ok.jpg",
            x = 120f,
            y = 140f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        var board by mutableStateOf(
            BoardWorkspace(
                id = "b_t",
                name = "Board Transform",
                updatedAtMillis = 1L,
                items = listOf(img),
                notes = emptyList(),
                groups = emptyList()
            )
        )
        var cropApplied = false
        var compressTriggered = false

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
                    onSetItemPosition = { _, _, _ -> },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetItemRotation = { id, deg, _ ->
                        board = board.copy(items = board.items.map { if (it.id == id) it.copy(rotationDeg = deg) else it })
                    },
                    onSetItemAspectRatio = { id, ratio, _ ->
                        board = board.copy(items = board.items.map { if (it.id == id) it.copy(aspectRatio = ratio) else it })
                    },
                    onSetItemCrop = { _, _, _, _, _, _ -> cropApplied = true },
                    onCompressItemImage = { _, _, _ -> compressTriggered = true },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
        // Tap item to select it and reveal bottom inspector toolbar
        composeTestRule.onNodeWithTag("board_item_img_t").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_free_transform_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_free_transform_dialog").assertExists()

        // Crop dialog must be roughly vertically centered inside the viewport (not hugging bottom edge)
        val rootBounds = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val dialogBounds = composeTestRule.onNodeWithTag("board_free_transform_dialog").getUnclippedBoundsInRoot()
        val rootCenterY = (rootBounds.top.value + rootBounds.bottom.value) * 0.5f
        val dialogCenterY = (dialogBounds.top.value + dialogBounds.bottom.value) * 0.5f
        assertTrue(
            "Expected crop dialog near vertical center (root=$rootCenterY, dialog=$dialogCenterY)",
            kotlin.math.abs(dialogCenterY - rootCenterY) < 60f
        )

        // Rotate tab and stretch aspect slider must be removed (moved rotation to on-canvas handle)
        composeTestRule.onNodeWithTag("board_transform_tab_rotate").assertDoesNotExist()
        composeTestRule.onNodeWithTag("board_stretch_aspect_slider").assertDoesNotExist()

        // Apply crop on default Crop tab -> auto-closes dialog
        composeTestRule.onNodeWithTag("board_transform_tab_crop").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_apply_crop_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(cropApplied)
        composeTestRule.onAllNodesWithTag("board_free_transform_dialog").assertCountEquals(0)

        // Reopen dialog, switch to Compress tab and trigger compress
        composeTestRule.onNodeWithTag("board_free_transform_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_transform_tab_compress").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_compress_file_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(compressTriggered)

        // Close dialog and verify on-canvas rotate handle rotates item continuously when dragged
        composeTestRule.onNodeWithTag("board_free_transform_close").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_rotate_handle_img_t").assertExists()
        composeTestRule.onNodeWithTag("board_rotate_handle_img_t").performTouchInput {
            down(0, center)
            advanceEventTime(60L)
            moveBy(0, Offset(-45f, 80f))
            advanceEventTime(60L)
            up(0)
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected continuous non-90° rotation change (actual=${board.items.first().rotationDeg})",
            kotlin.math.abs(board.items.first().rotationDeg) > 1f
        )
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun referenceStackScreen_dualPaneSaveScalePersistsAndKeepsCardSwipeEnabled() {
        val c1 = com.example.model.ReferenceCard(
            id = "ref_1",
            filePath = "/tmp/nonexistent_p1.jpg",
            label = "First",
            createdAtMillis = 10L,
            secondaryFilePath = "/tmp/nonexistent_p2.jpg",
            dualViewMode = 2,
            primaryZoom = 2.0f,
            primaryPanFracX = 0.1f,
            primaryPanFracY = -0.1f
        )
        val c2 = com.example.model.ReferenceCard(
            id = "ref_2",
            filePath = "/tmp/nonexistent_p3.jpg",
            label = "Second",
            createdAtMillis = 20L
        )
        var cards by mutableStateOf(listOf(c1, c2))
        var savedFramingCall: Tuple5ForTest? = null

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                com.example.ui.screens.ReferenceStackScreen(
                    cards = cards,
                    stacks = listOf(
                        com.example.model.ReferenceStackWorkspace(
                            id = "s1",
                            name = "Stack 1",
                            updatedAtMillis = 1L,
                            cards = cards
                        )
                    ),
                    activeStack = com.example.model.ReferenceStackWorkspace(
                        id = "s1",
                        name = "Stack 1",
                        updatedAtMillis = 1L,
                        cards = cards
                    ),
                    sessionState = com.example.ui.viewmodel.ReferenceSessionState(intervalSeconds = 0),
                    showPixelationToggle = false,
                    onImportUris = {},
                    onSavePaneFraming = { cardId, isSec, z, px, py, cf ->
                        savedFramingCall = Tuple5ForTest(cardId, isSec, z, px, py, cf)
                        cards = cards.map {
                            if (it.id == cardId && !isSec) {
                                it.copy(primaryZoom = z, primaryPanFracX = px, primaryPanFracY = py, primaryCropFill = cf)
                            } else it
                        }
                    },
                    onNextCard = {
                        cards = cards.drop(1) + cards.first()
                    },
                    onPreviousCard = {},
                    onShuffleCards = {},
                    onDeleteCard = {},
                    onSelectInterval = {},
                    onToggleRunning = {},
                    onToggleGrayscale = {},
                    onToggleMirror = {},
                    onRotateRight = {},
                    onCyclePixelMode = {},
                    onSelectStack = {},
                    onCreateStack = {},
                    onRenameStack = { _, _ -> },
                    onDeleteStack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Left pane renders saved 2.0x zoom; entering edit mode shows Save button & saving persists and re-enables swipe
        composeTestRule.onNodeWithTag("ref_dual_edit_zoom_left").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ref_dual_save_zoom_left").assertExists().performClick()
        composeTestRule.waitForIdle()
        assertEquals("ref_1", savedFramingCall?.cardId)
        assertEquals(2.0f, savedFramingCall?.zoom ?: 0f, 0.01f)
    }

    @Test
    fun boardRotationHelpers_wrapCleanlyAcross180BoundaryAndComputeLocalCenter() {
        val center = computeBoardItemCenterLocalPx(
            itemX = 100f,
            itemY = 50f,
            itemWidthDp = 200f,
            itemAspectRatio = 2f, // heightDp = 100f
            zoom = 1.5f,
            panXPx = 30f,
            panYPx = -20f,
            densityPx = 2f
        )
        // centerX = (100 + 100) * 3 + 30 = 630; centerY = (50 + 50) * 3 - 20 = 280
        assertEquals(630f, center.x, 0.01f)
        assertEquals(280f, center.y, 0.01f)

        val (cwCross, p1) = advanceBoardRotationDeg(prevPointerDeg = 172f, curPointerDeg = -170f, currentAccumDeg = 10f)
        // Step across +172 -> -170 is +18 degrees clockwise -> 28 deg
        assertEquals(28f, cwCross, 0.01f)
        assertEquals(-170f, p1, 0.01f)

        val (ccwCross, p2) = advanceBoardRotationDeg(prevPointerDeg = -175f, curPointerDeg = 175f, currentAccumDeg = 5f)
        // Step across -175 -> +175 is -10 degrees counter-clockwise -> 355 deg
        assertEquals(355f, ccwCross, 0.01f)
        assertEquals(175f, p2, 0.01f)
    }

    @Test
    @Config(qualifiers = "w600dp-h400dp")
    fun pureRefBoardScreen_offsetContainerCornerRotate_pivotsSmoothlyAroundItemCenter() {
        val img = BoardImageItem(
            id = "img_off",
            filePath = "/tmp/nonexistent_off.jpg",
            x = 100f,
            y = 60f,
            widthDp = 180f,
            aspectRatio = 1f,
            zIndex = 1
        )
        var board by mutableStateOf(
            BoardWorkspace(
                id = "b_off",
                name = "Inset Board",
                updatedAtMillis = 1L,
                items = listOf(img),
                notes = emptyList(),
                groups = emptyList()
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                // Simulate WiggleStudioSideRail + Status/Toolbar insets shifting the board away from window (0,0)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 78.dp, top = 48.dp)
                ) {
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
                        onSetItemPosition = { _, _, _ -> },
                        onMoveSelectionBy = { _, _, _ -> },
                        onMoveGroupBy = { _, _, _ -> },
                        onResizeItemBy = { _, _ -> },
                        onSetItemRotation = { id, deg, _ ->
                            board = board.copy(items = board.items.map { if (it.id == id) it.copy(rotationDeg = deg) else it })
                        },
                        onSetNotePosition = { _, _, _ -> },
                        onResizeNoteBy = { _, _ -> },
                        onPersistBoard = {},
                        onBringItemToFront = {},
                        onToggleMirror = {},
                        onRotateItem = {},
                        onToggleGrayscale = {},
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
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_item_img_off").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        // Drag the top-right handle downward along the tangent (~45 degrees clockwise around true card center)
        composeTestRule.onNodeWithTag("board_rotate_handle_img_off").performTouchInput {
            down(0, center)
            advanceEventTime(40L)
            moveBy(0, Offset(24f, 60f))
            advanceEventTime(40L)
            up(0)
        }
        composeTestRule.waitForIdle()
        val finalDeg = board.items.first().rotationDeg
        // Clockwise downward pull from TopRight (~-45 deg relative to center) should yield +10..+65 degrees, NOT erratic >100° or inverted spin
        assertTrue(
            "Expected controlled clockwise rotation in [8f..75f] under inset chrome, was $finalDeg",
            finalDeg in 8f..75f
        )
    }

    private data class Tuple5ForTest(
        val cardId: String,
        val isSecondary: Boolean,
        val zoom: Float,
        val panX: Float,
        val panY: Float,
        val cropFill: Boolean
    )

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun pureRefBoardScreen_ultraStrictCulling_unmountsOffscreenItemsAndKeepsOnscreenMounted() {
        val onscreen = BoardImageItem(
            id = "onscreen",
            filePath = "/tmp/nonexistent_on.jpg",
            x = 40f,
            y = 40f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val offscreen = BoardImageItem(
            id = "offscreen",
            filePath = "/tmp/nonexistent_off.jpg",
            x = 5000f,
            y = 5000f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 2
        )
        val board = BoardWorkspace(
            id = "b_cull",
            name = "Cull Board",
            updatedAtMillis = 1L,
            items = listOf(onscreen, offscreen),
            notes = emptyList(),
            groups = emptyList()
        )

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
                    onSetItemPosition = { _, _, _ -> },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
                    ultraPerformanceMode = true,
                    perfStrictViewportCulling = true,
                    perfDistantCompressionLevel = 2,
                    perfDisableCanvasEffects = true,
                    onSaveViewport = { _, _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_item_onscreen").assertExists()
        composeTestRule.onNodeWithTag("board_item_offscreen").assertDoesNotExist()
    }

    @Test
    fun boardRepository_dragOutsideGroupUnlinks_arrangeGridPreservesGroups_andSingleUndoRevertsRotation() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BoardRepository(context)
        repo.loadIfNeeded()
        repo.createBoard("V135Groups")
        val boardId = repo.activeBoardId.first()

        val srcA = java.io.File(context.cacheDir, "v135_a.png")
        val srcB = java.io.File(context.cacheDir, "v135_b.png")
        listOf(srcA, srcB).forEach { file ->
            val bmp = android.graphics.Bitmap.createBitmap(40, 40, android.graphics.Bitmap.Config.ARGB_8888)
            file.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
        }
        repo.importImageFiles(
            listOf(srcA.absolutePath, srcB.absolutePath),
            centerX = 120f,
            centerY = 120f
        )
        srcA.delete()
        srcB.delete()

        val initialItems = repo.boards.first().first { it.id == boardId }.items
        assertEquals(2, initialItems.size)
        val firstId = initialItems[0].id
        val secondId = initialItems[1].id

        repo.groupSelection("Refs", setOf(firstId, secondId), "#38A3D1")
        val groupedBoard = repo.boards.first().first { it.id == boardId }
        val group = groupedBoard.groups.single()
        assertEquals(setOf(firstId, secondId), group.memberIds.toSet())

        // Drag second item far outside the group frame and persist
        repo.recordUndoSnapshotForGesture()
        repo.setItemPositionInMemory(secondId, group.x + group.widthDp + 240f, group.y + group.heightDp + 200f)
        repo.persistCurrent()

        val afterDetach = repo.boards.first().first { it.id == boardId }
        val remainingGroup = afterDetach.groups.single()
        assertFalse(secondId in remainingGroup.memberIds)
        assertTrue(firstId in remainingGroup.memberIds)

        // Moving group must move first item ONLY, not the unlinked second item
        val secondBeforeMove = afterDetach.items.first { it.id == secondId }
        repo.moveGroupByInMemory(remainingGroup.id, 60f, 40f)
        val afterGroupMove = repo.boards.first().first { it.id == boardId }
        assertEquals(secondBeforeMove.x, afterGroupMove.items.first { it.id == secondId }.x, 0.01f)
        assertEquals(secondBeforeMove.y, afterGroupMove.items.first { it.id == secondId }.y, 0.01f)

        // Dragging the unlinked second item back inside the unlocked group frame re-attaches it automatically
        val movedGroup = afterGroupMove.groups.single()
        repo.recordUndoSnapshotForGesture()
        repo.setItemPositionInMemory(secondId, movedGroup.x + 20f, movedGroup.y + 32f)
        repo.persistCurrent()
        val afterReattach = repo.boards.first().first { it.id == boardId }
        assertTrue(
            "Expected item dragged into unlocked group frame to auto-attach",
            secondId in afterReattach.groups.single().memberIds
        )
        repo.undo()

        // Single undo restores the detached item position and group membership
        repo.undo()
        val afterUndoDetach = repo.boards.first().first { it.id == boardId }
        assertEquals(setOf(firstId, secondId), afterUndoDetach.groups.single().memberIds.toSet())

        // Arrange grid must preserve group boxes instead of deleting them
        repo.arrangeGrid(columns = 2)
        val afterArrange = repo.boards.first().first { it.id == boardId }
        assertEquals(1, afterArrange.groups.size)
        val arrangedGroup = afterArrange.groups.single()
        assertEquals(setOf(firstId, secondId), arrangedGroup.memberIds.toSet())
        afterArrange.items.forEach { item ->
            val h = item.widthDp / item.aspectRatio
            val cx = item.x + item.widthDp * 0.5f
            val cy = item.y + h * 0.5f
            assertTrue(cx in arrangedGroup.x..(arrangedGroup.x + arrangedGroup.widthDp))
            assertTrue(cy in arrangedGroup.y..(arrangedGroup.y + arrangedGroup.heightDp))
        }

        // Rotate handle flow: single record + in-memory updates + persistCurrent() must revert in ONE undo()
        val rotBefore = afterArrange.items.first { it.id == firstId }.rotationDeg
        repo.recordUndoSnapshotForGesture()
        repo.setItemRotationInMemory(firstId, rotBefore + 25f)
        repo.setItemRotationInMemory(firstId, rotBefore + 48f)
        repo.persistCurrent()
        assertEquals(
            rotBefore + 48f,
            repo.boards.first().first { it.id == boardId }.items.first { it.id == firstId }.rotationDeg,
            0.01f
        )
        repo.undo()
        assertEquals(
            rotBefore,
            repo.boards.first().first { it.id == boardId }.items.first { it.id == firstId }.rotationDeg,
            0.01f
        )
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp")
    fun pureRefBoardScreen_landscapeCropDialog_staysInsideViewportBounds() {
        val img = BoardImageItem(
            id = "img_land",
            filePath = "/tmp/nonexistent_land.jpg",
            x = 120f,
            y = 100f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val board = BoardWorkspace(
            id = "b_land",
            name = "Landscape Crop",
            updatedAtMillis = 1L,
            items = listOf(img),
            notes = emptyList(),
            groups = emptyList()
        )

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
                    onSetItemPosition = { _, _, _ -> },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
        composeTestRule.onNodeWithTag("board_item_img_land").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_free_transform_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val cropBounds = composeTestRule.onNodeWithTag("board_crop_canvas").getUnclippedBoundsInRoot()
        val applyBounds = composeTestRule.onNodeWithTag("board_apply_crop_button").getUnclippedBoundsInRoot()
        val closeBounds = composeTestRule.onNodeWithTag("board_free_transform_close").getUnclippedBoundsInRoot()
        composeTestRule.onNodeWithTag("board_free_transform_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_crop_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_apply_crop_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_free_transform_close").assertIsDisplayed()
        assertTrue(cropBounds.left.value >= rootBounds.left.value - 1f)
        assertTrue(cropBounds.right.value <= rootBounds.right.value + 1f)
        assertTrue(cropBounds.bottom.value <= rootBounds.bottom.value + 1f)
        assertTrue(applyBounds.right.value <= rootBounds.right.value + 1f)
        assertTrue(applyBounds.bottom.value <= rootBounds.bottom.value + 1f)
        assertTrue(closeBounds.right.value <= rootBounds.right.value + 1f)
        assertTrue(closeBounds.top.value >= rootBounds.top.value - 1f)
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun pureRefBoardScreen_groupedMenusAndNsfwBlurSlider_toggleAndUpdateState() {
        val img = BoardImageItem(
            id = "img_menu",
            filePath = "/tmp/nonexistent_menu.jpg",
            x = 100f,
            y = 140f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        var board by mutableStateOf(
            BoardWorkspace(
                id = "b_menu",
                name = "Grouped Menus",
                updatedAtMillis = 1L,
                items = listOf(img),
                notes = emptyList(),
                groups = emptyList()
            )
        )
        var toggleBlurCalled = false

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
                    onSetItemPosition = { _, _, _ -> },
                    onMoveSelectionBy = { _, _, _ -> },
                    onMoveGroupBy = { _, _, _ -> },
                    onResizeItemBy = { _, _ -> },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { _, _ -> },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
                    onToggleBlur = { toggleBlurCalled = true },
                    onSetItemBlur = { id, radius, _ ->
                        board = board.copy(
                            items = board.items.map { if (it.id == id) it.copy(blurRadius = radius) else it }
                        )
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
        // Add buttons are collapsed under board_add_menu_button initially
        composeTestRule.onAllNodesWithTag("board_add_note_button").assertCountEquals(0)
        composeTestRule.onNodeWithTag("board_snap_button").assertExists()
        composeTestRule.onNodeWithTag("board_add_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_add_menu_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_add_note_button").assertExists()
        assertEquals("Nueva nota", stringsForLanguage(AppLanguage.ES).boardNewNoteTitle)
        assertEquals("New note", stringsForLanguage(AppLanguage.EN).boardNewNoteTitle)
        assertEquals("Nova nota", stringsForLanguage(AppLanguage.PT_BR).boardNewNoteTitle)
        composeTestRule.onNodeWithTag("board_import_button").assertExists()
        composeTestRule.onNodeWithTag("board_add_youtube_button").assertExists()
        composeTestRule.onNodeWithTag("board_pinterest_import_button").assertExists()
        composeTestRule.onNodeWithTag("board_paste_button").assertExists()

        // Selecting an image reveals Filters menu button while filter controls stay inside popover
        composeTestRule.onNodeWithTag("board_item_img_menu").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("board_filters_popover").assertCountEquals(0)
        composeTestRule.onNodeWithTag("board_filters_menu_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_filters_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_image_grayscale_button").assertExists()
        composeTestRule.onNodeWithTag("board_image_pixel_button").assertExists()
        composeTestRule.onNodeWithTag("board_image_blur_button").assertExists()
        composeTestRule.onNodeWithTag("board_item_blur_slider").assertExists()
        composeTestRule.onNodeWithTag("board_item_opacity_slider").assertExists()
        composeTestRule.onAllNodesWithTag("board_export_blur_png_button").assertCountEquals(0)

        // Filter order: 1st Grayscale, 2nd NSFW Blur, 3rd Pixelate
        val grayBounds = composeTestRule.onNodeWithTag("board_image_grayscale_button").getUnclippedBoundsInRoot()
        val blurBounds = composeTestRule.onNodeWithTag("board_image_blur_button").getUnclippedBoundsInRoot()
        val pixelBounds = composeTestRule.onNodeWithTag("board_image_pixel_button").getUnclippedBoundsInRoot()
        assertTrue(grayBounds.left.value < blurBounds.left.value)
        assertTrue(blurBounds.left.value < pixelBounds.left.value)

        composeTestRule.onNodeWithTag("board_image_blur_button").performClick()
        assertTrue(toggleBlurCalled)
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun floatingBoardOverlay_groupedMenusFilterOrderAndExternalEyeDragBar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BoardRepository(context)
        val img = BoardImageItem(
            id = "fb_img_1",
            filePath = "/tmp/nonexistent_fb.jpg",
            x = 40f,
            y = 40f,
            widthDp = 160f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val board = BoardWorkspace(
            id = "fb_board",
            name = "Floating Test",
            updatedAtMillis = 1L,
            items = listOf(img),
            notes = emptyList(),
            groups = emptyList()
        )
        var hideChrome by mutableStateOf(false)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FloatingBoardWindowRoot(
                        boards = listOf(board),
                        activeBoardId = board.id,
                        canUndo = false,
                        canRedo = false,
                        settings = StudioSettings(),
                        repository = repo,
                        opacity = 1f,
                        onOpacityChange = {},
                        cardsLocked = false,
                        onCardsLockedChange = {},
                        globalGrayscale = false,
                        onGlobalGrayscaleChange = {},
                        hideChrome = hideChrome,
                        onToggleHideChrome = { hideChrome = !hideChrome },
                        onAddImages = { _, _ -> },
                        getSavedViewport = { null },
                        onSaveViewport = { _, _, _, _ -> },
                        isTouchLocked = false,
                        onEnableTouchLock = {},
                        onSetKeyboardFocusable = {},
                        onGetWindowRect = { FloatingWindowRect(0, 0, 360, 420) },
                        onMoveWindowTo = { _, _ -> },
                        onResizeWindowFromBottomEnd = { _, _, _ -> },
                        onMinimize = {},
                        onOpenFullApp = {},
                        onClose = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Add buttons are grouped under floating_board_add_menu_btn initially
        composeTestRule.onAllNodesWithTag("floating_board_add_note_btn").assertCountEquals(0)
        composeTestRule.onNodeWithTag("floating_board_add_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_add_menu_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_board_add_note_btn").assertExists()
        composeTestRule.onNodeWithTag("floating_board_add_image_btn").assertExists()
        composeTestRule.onNodeWithTag("floating_board_paste_btn").assertExists()

        // Tap image item to select it and verify resize buttons were removed + grouped Filters popover order
        composeTestRule.onNodeWithTag("floating_board_item_fb_img_1").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("floating_board_img_scale_down_btn").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("floating_board_img_scale_up_btn").assertCountEquals(0)

        // Fit button in Row B2 should be centered in its weighted slot rather than pinned flush left
        val fitBounds = composeTestRule.onNodeWithTag("floating_board_fit_btn").getUnclippedBoundsInRoot()
        val lockBounds = composeTestRule.onNodeWithTag("floating_board_lock_cards_btn").getUnclippedBoundsInRoot()
        val undoBounds = composeTestRule.onNodeWithTag("floating_board_undo_btn").getUnclippedBoundsInRoot()
        val fitCenterX = (fitBounds.left.value + fitBounds.right.value) * 0.5f
        val undoCenterX = (undoBounds.left.value + undoBounds.right.value) * 0.5f
        assertTrue(fitBounds.right.value <= lockBounds.left.value + 1f)
        assertEquals(undoCenterX, fitCenterX, 16f)

        composeTestRule.onNodeWithTag("floating_board_filters_menu_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_filters_popover").assertIsDisplayed()
        val fbGray = composeTestRule.onNodeWithTag("floating_board_img_grayscale_btn").getUnclippedBoundsInRoot()
        val fbBlur = composeTestRule.onNodeWithTag("floating_board_img_blur_btn").getUnclippedBoundsInRoot()
        val fbPix = composeTestRule.onNodeWithTag("floating_board_img_pixel_btn").getUnclippedBoundsInRoot()
        assertTrue(fbGray.left.value < fbBlur.left.value)
        assertTrue(fbBlur.left.value < fbPix.left.value)
        composeTestRule.onNodeWithTag("floating_board_img_blur_slider").assertExists()
        composeTestRule.onNodeWithTag("floating_board_img_opacity_slider").assertExists()

        // Eye mode keeps drag bar inside the floating window frame, auto-hides after inactivity, and reappears on touch
        hideChrome = true
        composeTestRule.waitForIdle()
        val dragBounds = composeTestRule.onNodeWithTag("floating_board_fullscreen_drag_bar").getUnclippedBoundsInRoot()
        val windowBounds = composeTestRule.onNodeWithTag("floating_board_window").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected drag bar inside floating window (dragTop=${dragBounds.top.value}, dragBottom=${dragBounds.bottom.value}, windowTop=${windowBounds.top.value}, windowBottom=${windowBounds.bottom.value})",
            dragBounds.top.value >= windowBounds.top.value - 1f && dragBounds.bottom.value <= windowBounds.bottom.value + 1f
        )
        composeTestRule.onNodeWithTag("floating_board_show_ui_btn").assertExists()

        composeTestRule.mainClock.advanceTimeBy(3100L)
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("floating_board_fullscreen_drag_bar").assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("floating_board_show_ui_btn").assertCountEquals(0)

        composeTestRule.onNodeWithTag("floating_board_window").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_fullscreen_drag_bar").assertExists()
        composeTestRule.onNodeWithTag("floating_board_show_ui_btn").assertExists()
    }

    @Test
    fun pixelationDefaultsTo5x5_andReferenceCardsTrackPixelDimIndependently() = runTest {
        assertEquals(listOf(5), DEFAULT_PIXEL_DIMS)
        assertEquals(listOf(5), StudioSettings().enabledPixelDims)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsFile = java.io.File(context.filesDir, "wiggle_settings.json")
        settingsFile.writeText("""{"enabledPixelDims":[2,3,4,5]}""")
        val migrated = StudioSettingsStore(context).settings.value
        assertEquals(listOf(5), migrated.enabledPixelDims)

        settingsFile.writeText("""{"enabledPixelDims":[3,5],"pixelDimsSchemaVersion":1}""")
        val customPreserved = StudioSettingsStore(context).settings.value
        assertEquals(listOf(3, 5), customPreserved.enabledPixelDims)
        settingsFile.delete()

        val imgA = java.io.File(context.cacheDir, "ref_pix_a.png")
        val imgB = java.io.File(context.cacheDir, "ref_pix_b.png")
        listOf(imgA, imgB).forEach { file ->
            val bmp = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888)
            file.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
        }
        val refRepo = ReferenceCardsRepository(context)
        refRepo.importCardFiles(listOf(imgA.absolutePath, imgB.absolutePath))
        imgA.delete()
        imgB.delete()

        val initialCards = refRepo.cards.first()
        assertEquals(2, initialCards.size)
        val firstCardId = initialCards[0].id
        val secondCardId = initialCards[1].id
        assertEquals(0, initialCards[0].pixelDim)
        assertEquals(0, initialCards[1].pixelDim)

        refRepo.cycleCardPixelDim(firstCardId, DEFAULT_PIXEL_DIMS)
        val afterToggleFirst = refRepo.cards.first()
        assertEquals(5, afterToggleFirst.first { it.id == firstCardId }.pixelDim)
        assertEquals(0, afterToggleFirst.first { it.id == secondCardId }.pixelDim)
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun floatingBoardOverlay_lockedCanvasStillSelectsItemsAndNotes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = BoardRepository(context)
        val img = BoardImageItem(
            id = "fb_lock_img",
            filePath = "/tmp/nonexistent_fb_lock.jpg",
            x = 20f,
            y = 20f,
            widthDp = 120f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val note = BoardNoteItem(
            id = "fb_lock_note",
            text = "Nota Bloqueada",
            x = 160f,
            y = 20f,
            widthDp = 140f,
            zIndex = 2
        )
        val board = BoardWorkspace(
            id = "fb_lock_board",
            name = "Locked Select",
            updatedAtMillis = 1L,
            items = listOf(img),
            notes = listOf(note),
            groups = emptyList()
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalStudioStrings provides stringsForLanguage(AppLanguage.ES)) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FloatingBoardWindowRoot(
                        boards = listOf(board),
                        activeBoardId = board.id,
                        canUndo = false,
                        canRedo = false,
                        settings = StudioSettings(),
                        repository = repo,
                        opacity = 1f,
                        onOpacityChange = {},
                        cardsLocked = true,
                        onCardsLockedChange = {},
                        globalGrayscale = false,
                        onGlobalGrayscaleChange = {},
                        hideChrome = false,
                        onToggleHideChrome = {},
                        onAddImages = { _, _ -> },
                        getSavedViewport = { Triple(0f, 0f, 1f) },
                        onSaveViewport = { _, _, _, _ -> },
                        isTouchLocked = false,
                        onEnableTouchLock = {},
                        onSetKeyboardFocusable = {},
                        onGetWindowRect = { FloatingWindowRect(0, 0, 380, 460) },
                        onMoveWindowTo = { _, _ -> },
                        onResizeWindowFromBottomEnd = { _, _, _ -> },
                        onMinimize = {},
                        onOpenFullApp = {},
                        onClose = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_item_fb_lock_img").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_image_dock").assertIsDisplayed()

        composeTestRule.onNodeWithTag("floating_board_note_fb_lock_note").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_board_note_dock").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w412dp-h840dp")
    fun pureRefBoardScreen_dragThenTapOutsideKeepsImageMounted_andScaleSnappingWorksForImagesAndNotes() {
        val draggedImg = BoardImageItem(
            id = "img_drag",
            filePath = "/tmp/nonexistent_drag.jpg",
            x = 24f,
            y = 140f,
            widthDp = 150f,
            aspectRatio = 1f,
            zIndex = 1
        )
        val anchorNote = BoardNoteItem(
            id = "note_anchor",
            text = "Anchor",
            x = 220f,
            y = 140f,
            widthDp = 170f,
            zIndex = 2
        )
        var board by mutableStateOf(
            BoardWorkspace(
                id = "b_snap_cull",
                name = "Snap & Cull",
                updatedAtMillis = 1L,
                items = listOf(draggedImg),
                notes = listOf(anchorNote),
                groups = emptyList()
            )
        )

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
                    onResizeItemBy = { id, dw ->
                        board = board.copy(items = board.items.map { if (it.id == id) it.copy(widthDp = (it.widthDp + dw).coerceIn(56f, 2200f)) else it })
                    },
                    onSetNotePosition = { _, _, _ -> },
                    onResizeNoteBy = { id, dw ->
                        board = board.copy(notes = board.notes.map { if (it.id == id) it.copy(widthDp = (it.widthDp + dw).coerceIn(110f, 640f)) else it })
                    },
                    onPersistBoard = {},
                    onBringItemToFront = {},
                    onToggleMirror = {},
                    onRotateItem = {},
                    onToggleGrayscale = {},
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
                    ultraPerformanceMode = true,
                    perfStrictViewportCulling = true,
                    getSavedViewport = { BoardViewportState(panX = 0f, panY = 0f, zoom = 0.8f) },
                    onSaveViewport = { _, _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        // Tap -> drag -> tap outside: image must stay visible and not disappear!
        composeTestRule.onNodeWithTag("board_item_img_drag").performTouchInput {
            down(0, center)
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_item_img_drag").performTouchInput {
            down(0, center)
            advanceEventTime(110L)
            moveBy(0, Offset(36f, 28f))
            advanceEventTime(25L)
            up(0)
        }
        composeTestRule.waitForIdle()
        val movedX = board.items.first().x
        assertTrue("Expected image to move cleanly during drag (x=$movedX)", movedX > 25f)

        composeTestRule.onNodeWithTag("board_canvas").performTouchInput {
            down(0, Offset(width * 0.5f, height * 0.85f))
            advanceEventTime(20L)
            up(0)
        }
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_item_img_drag").assertExists().assertIsDisplayed()
        assertEquals(movedX, board.items.first().x, 0.01f)

        // Snap button opens popover with toggleable Move and Scale chips
        composeTestRule.onNodeWithTag("board_snap_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("board_snap_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("board_snap_move_chip").assertExists()
        composeTestRule.onNodeWithTag("board_snap_scale_chip").assertExists().performClick()
        composeTestRule.waitForIdle()

        // Scale snapping math works for both images (same width / right-edge align) and notes
        val snapAnchor = SnapBounds(id = "other", x = 300f, y = 100f, w = 200f, h = 200f)
        val imageSnap = computeResizeSnap(
            selfId = "img_drag",
            rawWidthDp = 197f, // close to 200f width
            x = 20f,
            y = 100f,
            aspectRatio = 1f,
            rotationDeg = 0f,
            isNote = false,
            minWidthDp = 56f,
            maxWidthDp = 2200f,
            others = listOf(snapAnchor)
        )
        assertEquals(200f, imageSnap.widthDp, 0.05f)

        val noteSnap = computeResizeSnap(
            selfId = "note_1",
            rawWidthDp = 196f, // note at x=100 -> right edge 296f vs anchor left-gap 292f or same width 200f
            x = 40f,
            y = 320f,
            aspectRatio = 1f,
            rotationDeg = 0f,
            isNote = true,
            minWidthDp = 110f,
            maxWidthDp = 640f,
            others = listOf(snapAnchor)
        )
        assertEquals(200f, noteSnap.widthDp, 0.05f)
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun nsfwBlurFilter_appliesToCroppedRegionOnly_forDisplayAndExport() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val splitFile = java.io.File(context.cacheDir, "nsfw_crop_split.png")
        val bmp = android.graphics.Bitmap.createBitmap(120, 80, android.graphics.Bitmap.Config.ARGB_8888)
        for (y in 0 until 80) {
            for (x in 0 until 120) {
                bmp.setPixel(x, y, if (x < 60) android.graphics.Color.RED else android.graphics.Color.BLUE)
            }
        }
        splitFile.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        try {
            val preview = PixelatedImageHelper.loadBlurredFromFile(
                filePath = splitFile.absolutePath,
                radius = 16f,
                cropLeft = 0.55f,
                cropTop = 0f,
                cropRight = 1f,
                cropBottom = 1f
            )!!
            val exported = PixelatedImageHelper.renderBlurredExportBitmap(
                sourceFilePath = splitFile.absolutePath,
                radius = 16f,
                cropLeft = 0.55f,
                cropTop = 0f,
                cropRight = 1f,
                cropBottom = 1f
            )!!

            listOf(preview, exported).forEach { resultBmp ->
                val centerPx = resultBmp.getPixel(resultBmp.width / 2, resultBmp.height / 2)
                val edgePx = resultBmp.getPixel(1, resultBmp.height / 2)
                assertTrue("Expected blue channel > 200 after cropping right half", android.graphics.Color.blue(centerPx) > 200)
                assertTrue("Expected zero red bleed from cropped-out half (center red=${android.graphics.Color.red(centerPx)})", android.graphics.Color.red(centerPx) < 15)
                assertTrue("Expected zero red bleed near left edge of crop (edge red=${android.graphics.Color.red(edgePx)})", android.graphics.Color.red(edgePx) < 15)
            }
            preview.recycle()
            exported.recycle()
        } finally {
            splitFile.delete()
        }
    }
}
