package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.BoardRepository
import com.example.data.LocalStudioStrings
import com.example.data.PinterestUrlValidator
import com.example.data.moveBoardGroupInWorkspace
import com.example.data.stringsForLanguage
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardWorkspace
import com.example.ui.screens.PureRefBoardScreen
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

            assertEquals("Group width drifted at zoom=$targetZoom", groupW * targetZoom, actualGroupW, 4f)
            assertEquals("Item width drifted at zoom=$targetZoom", itemW * targetZoom, actualItemW, 3f)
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
}
