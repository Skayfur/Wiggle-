package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.BoardGroupFrame
import com.example.model.BoardImageItem
import com.example.model.BoardNoteItem
import com.example.model.BoardWorkspace
import com.example.model.isValidPixelGridCode
import com.example.model.rotatedBoundsExtents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class BoardContentSnapshot(
    val items: List<BoardImageItem>,
    val notes: List<BoardNoteItem>,
    val groups: List<BoardGroupFrame>
)

class BoardRepository(context: Context) {
    private val appContext = context.applicationContext
    private val boardDir = File(appContext.filesDir, "board_images").apply { mkdirs() }
    private val legacyIndexFile = File(appContext.filesDir, "wiggle_board_items.json")
    private val libraryFile = File(appContext.filesDir, "wiggle_boards_library.json")
    private val mutex = Mutex()

    private val _boards = MutableStateFlow<List<BoardWorkspace>>(emptyList())
    val boards: Flow<List<BoardWorkspace>> = _boards.asStateFlow()

    private val _activeBoardId = MutableStateFlow(DEFAULT_BOARD_ID)
    val activeBoardId: Flow<String> = _activeBoardId.asStateFlow()

    private val undoStacks = mutableMapOf<String, ArrayDeque<BoardContentSnapshot>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<BoardContentSnapshot>>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (loadedBoards, selectedId) = readLibrary()
            _boards.value = loadedBoards
            _activeBoardId.value = selectedId
            refreshUndoRedoFlagsLocked()
            loaded = true
        }
    }

    suspend fun reloadFromDisk() {
        mutex.withLock {
            undoStacks.clear()
            redoStacks.clear()
            val (loadedBoards, selectedId) = readLibrary()
            _boards.value = loadedBoards
            _activeBoardId.value = selectedId
            refreshUndoRedoFlagsLocked()
            loaded = true
        }
    }

    suspend fun selectBoard(boardId: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_boards.value.any { it.id == boardId }) {
                _activeBoardId.value = boardId
                refreshUndoRedoFlagsLocked()
                writeLibrary(_boards.value, boardId)
            }
        }
    }

    suspend fun createBoard(name: String): String {
        loadIfNeeded()
        val cleanName = name.trim().take(40).ifEmpty { "Board ${_boards.value.size + 1}" }
        val newId = "board_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val workspace = BoardWorkspace(
            id = newId,
            name = cleanName,
            updatedAtMillis = System.currentTimeMillis()
        )
        mutex.withLock {
            val updated = listOf(workspace) + _boards.value
            _boards.value = updated
            _activeBoardId.value = newId
            refreshUndoRedoFlagsLocked()
            writeLibrary(updated, newId)
        }
        return newId
    }

    suspend fun renameBoard(boardId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val updated = _boards.value.map {
                if (it.id == boardId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _boards.value = updated
            writeLibrary(updated, _activeBoardId.value)
        }
    }

    suspend fun duplicateBoard(boardId: String): String? {
        loadIfNeeded()
        return mutex.withLock {
            val source = _boards.value.firstOrNull { it.id == boardId } ?: return@withLock null
            val newBoardId = "board_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val idMap = HashMap<String, String>(source.items.size + source.notes.size)
            val copiedItems = source.items.map { item ->
                val newItemId = "brd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                idMap[item.id] = newItemId
                item.copy(id = newItemId)
            }
            val copiedNotes = source.notes.map { note ->
                val newNoteId = "note_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                idMap[note.id] = newNoteId
                note.copy(id = newNoteId)
            }
            val copiedGroups = source.groups.map { grp ->
                grp.copy(
                    id = "grp_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                    memberIds = grp.memberIds.mapNotNull { idMap[it] }
                )
            }
            val copyName = "${source.name} (2)".take(40)
            val duplicated = source.copy(
                id = newBoardId,
                name = copyName,
                updatedAtMillis = System.currentTimeMillis(),
                items = copiedItems,
                notes = copiedNotes,
                groups = copiedGroups
            )
            val srcIdx = _boards.value.indexOfFirst { it.id == boardId }
            val updated = _boards.value.toMutableList().apply {
                add(if (srcIdx >= 0) srcIdx + 1 else 0, duplicated)
            }
            _boards.value = updated
            _activeBoardId.value = newBoardId
            refreshUndoRedoFlagsLocked()
            writeLibrary(updated, newBoardId)
            newBoardId
        }
    }

    suspend fun deleteBoard(boardId: String) {
        loadIfNeeded()
        mutex.withLock {
            val target = _boards.value.firstOrNull { it.id == boardId } ?: return
            undoStacks.remove(boardId)
            redoStacks.remove(boardId)
            val remaining = _boards.value.filterNot { it.id == boardId }
            val nextBoards = if (remaining.isEmpty()) {
                listOf(
                    BoardWorkspace(
                        id = DEFAULT_BOARD_ID,
                        name = "Board principal",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            } else {
                remaining
            }
            val nextActive = if (_activeBoardId.value == boardId) {
                nextBoards.first().id
            } else {
                _activeBoardId.value
            }
            _boards.value = nextBoards
            _activeBoardId.value = nextActive
            refreshUndoRedoFlagsLocked()
            writeLibrary(nextBoards, nextActive)

            val stillUsedPaths = nextBoards.flatMap { b -> b.items.map { it.filePath } }.toSet()
            withContext(Dispatchers.IO) {
                target.items.forEach { item ->
                    if (item.filePath !in stillUsedPaths) {
                        runCatching { File(item.filePath).delete() }
                    }
                }
            }
        }
    }

    private var activeGestureBoardId: String? = null
    private var activeGestureUndoSnapshot: BoardContentSnapshot? = null
    private var pendingRollbackBoardId: String? = null
    private var pendingRollbackSnapshot: BoardContentSnapshot? = null

    fun recordUndoSnapshotForGesture() {
        val board = currentBoard()
        val snapshot = board.toSnapshot()
        activeGestureBoardId = board.id
        activeGestureUndoSnapshot = snapshot
        pendingRollbackBoardId = null
        pendingRollbackSnapshot = null
        val stack = undoStacks.getOrPut(board.id) { ArrayDeque() }
        if (stack.lastOrNull() != snapshot) {
            stack.addLast(snapshot)
            if (stack.size > MAX_HISTORY) stack.removeFirst()
            redoStacks[board.id]?.clear()
            refreshUndoRedoFlagsLocked()
        }
    }

    fun cancelDragRestoreInMemory() {
        val board = currentBoard()
        val targetSnap = activeGestureUndoSnapshot?.takeIf { activeGestureBoardId == board.id }
            ?: return
        pendingRollbackBoardId = board.id
        pendingRollbackSnapshot = targetSnap
        activeGestureUndoSnapshot = null
        activeGestureBoardId = null
        val uStack = undoStacks[board.id]
        if (uStack != null && uStack.lastOrNull() == targetSnap) {
            uStack.removeLast()
        }
        updateActiveBoardInMemory { b ->
            b.copy(
                items = targetSnap.items,
                notes = targetSnap.notes,
                groups = targetSnap.groups,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        refreshUndoRedoFlagsLocked()
    }

    suspend fun cancelDragRestoreSnapshot() {
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            val targetSnap = activeGestureUndoSnapshot?.takeIf { activeGestureBoardId == board.id }
                ?: pendingRollbackSnapshot?.takeIf { pendingRollbackBoardId == board.id }
                ?: return@withLock
            activeGestureUndoSnapshot = null
            activeGestureBoardId = null
            pendingRollbackSnapshot = null
            pendingRollbackBoardId = null
            val uStack = undoStacks[board.id]
            if (uStack != null && uStack.lastOrNull() == targetSnap) {
                uStack.removeLast()
            }
            updateActiveBoardLocked { b ->
                b.copy(
                    items = targetSnap.items,
                    notes = targetSnap.notes,
                    groups = targetSnap.groups,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            refreshUndoRedoFlagsLocked()
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun undo(): Boolean {
        loadIfNeeded()
        return mutex.withLock {
            activeGestureUndoSnapshot = null
            activeGestureBoardId = null
            val board = currentBoard()
            val uStack = undoStacks[board.id] ?: return@withLock false
            if (uStack.isEmpty()) return@withLock false
            val previous = uStack.removeLast()
            val rStack = redoStacks.getOrPut(board.id) { ArrayDeque() }
            rStack.addLast(board.toSnapshot())
            if (rStack.size > MAX_HISTORY) rStack.removeFirst()
            updateActiveBoardLocked { b ->
                b.copy(
                    items = previous.items,
                    notes = previous.notes,
                    groups = previous.groups,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            refreshUndoRedoFlagsLocked()
            writeLibrary(_boards.value, _activeBoardId.value)
            true
        }
    }

    suspend fun redo(): Boolean {
        loadIfNeeded()
        return mutex.withLock {
            val board = currentBoard()
            val rStack = redoStacks[board.id] ?: return@withLock false
            if (rStack.isEmpty()) return@withLock false
            val next = rStack.removeLast()
            val uStack = undoStacks.getOrPut(board.id) { ArrayDeque() }
            uStack.addLast(board.toSnapshot())
            if (uStack.size > MAX_HISTORY) uStack.removeFirst()
            updateActiveBoardLocked { b ->
                b.copy(
                    items = next.items,
                    notes = next.notes,
                    groups = next.groups,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            refreshUndoRedoFlagsLocked()
            writeLibrary(_boards.value, _activeBoardId.value)
            true
        }
    }

    suspend fun importImages(
        uris: List<Uri>,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ): Result<Int> = runCatching {
        loadIfNeeded()
        if (uris.isEmpty()) return@runCatching 0
        val active = currentBoard()
        val baseCount = active.items.size
        val baseZ = maxOf(
            active.items.maxOfOrNull { it.zIndex } ?: 0,
            active.notes.maxOfOrNull { it.zIndex } ?: 0
        ) + 1

        val imported = withContext(Dispatchers.IO) {
            uris.mapIndexedNotNull { idx, uri ->
                val id = "brd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
                val outFile = File(boardDir, "$id.$ext")
                try {
                    val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                        true
                    } ?: false
                    if (copied && outFile.length() > 0L) {
                        val isFbx = ext.equals("fbx", ignoreCase = true)
                        val ratio = if (isFbx) {
                            1f
                        } else {
                            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(outFile.absolutePath, opts)
                            if (opts.outWidth > 0 && opts.outHeight > 0) {
                                (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.35f, 3.0f)
                            } else {
                                1f
                            }
                        }
                        val widthDp = if (isFbx) 200f else 180f
                        val heightDp = widthDp / ratio
                        val spawnX: Float
                        val spawnY: Float
                        if (centerX != null && centerY != null) {
                            val col = idx % 2
                            val row = idx / 2
                            spawnX = (centerX - widthDp * 0.5f + (col - 0.5f) * 196f + (if (uris.size == 1) 98f else 0f)).coerceAtLeast(8f)
                            spawnY = (centerY - heightDp * 0.5f + row * 212f).coerceAtLeast(8f)
                        } else {
                            val slot = baseCount + idx
                            val col = slot % 2
                            val row = slot / 2
                            spawnX = 24f + col * 204f
                            spawnY = 32f + row * 224f
                        }
                        BoardImageItem(
                            id = id,
                            filePath = outFile.absolutePath,
                            x = spawnX,
                            y = spawnY,
                            widthDp = widthDp,
                            aspectRatio = ratio,
                            isLocked = lockNewImages,
                            zIndex = baseZ + idx
                        )
                    } else {
                        outFile.delete()
                        null
                    }
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }

        if (imported.isNotEmpty()) {
            mutex.withLock {
                val activeNow = currentBoard()
                pushUndoLocked(activeNow)
                val packed = if (activeNow.items.isEmpty() && imported.size > 1) {
                    autoPackImportedItems(imported)
                } else {
                    imported
                }
                updateActiveBoardLocked { board ->
                    board.copy(
                        items = board.items + packed,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                writeLibrary(_boards.value, _activeBoardId.value)
            }
        }
        imported.size
    }

    suspend fun importImageFiles(
        paths: List<String>,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ): Result<Int> = runCatching {
        loadIfNeeded()
        if (paths.isEmpty()) return@runCatching 0
        val active = currentBoard()
        val baseCount = active.items.size
        val baseZ = maxOf(
            active.items.maxOfOrNull { it.zIndex } ?: 0,
            active.notes.maxOfOrNull { it.zIndex } ?: 0
        ) + 1

        val imported = withContext(Dispatchers.IO) {
            paths.mapIndexedNotNull { idx, sourcePath ->
                val srcFile = File(sourcePath)
                if (!srcFile.exists() || srcFile.length() == 0L) return@mapIndexedNotNull null
                val id = "brd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = ImageFormatUtils.resolveExtensionForPath(sourcePath, fallback = "jpg")
                val outFile = File(boardDir, "$id.$ext")
                try {
                    srcFile.copyTo(outFile, overwrite = true)
                    val isFbx = ext.equals("fbx", ignoreCase = true)
                    val ratio = if (isFbx) {
                        1f
                    } else {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(outFile.absolutePath, opts)
                        if (opts.outWidth > 0 && opts.outHeight > 0) {
                            (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.35f, 3.0f)
                        } else {
                            1f
                        }
                    }
                    val widthDp = if (isFbx) 200f else 180f
                    val heightDp = widthDp / ratio
                    val spawnX: Float
                    val spawnY: Float
                    if (centerX != null && centerY != null) {
                        val col = idx % 2
                        val row = idx / 2
                        spawnX = (centerX - widthDp * 0.5f + (col - 0.5f) * 196f + (if (paths.size == 1) 98f else 0f)).coerceAtLeast(8f)
                        spawnY = (centerY - heightDp * 0.5f + row * 212f).coerceAtLeast(8f)
                    } else {
                        val slot = baseCount + idx
                        val col = slot % 2
                        val row = slot / 2
                        spawnX = 24f + col * 204f
                        spawnY = 32f + row * 224f
                    }
                    BoardImageItem(
                        id = id,
                        filePath = outFile.absolutePath,
                        x = spawnX,
                        y = spawnY,
                        widthDp = widthDp,
                        aspectRatio = ratio,
                        isLocked = lockNewImages,
                        zIndex = baseZ + idx
                    )
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }
        if (imported.isNotEmpty()) {
            mutex.withLock {
                val activeNow = currentBoard()
                pushUndoLocked(activeNow)
                val packed = if (activeNow.items.isEmpty() && imported.size > 1) {
                    autoPackImportedItems(imported)
                } else {
                    imported
                }
                updateActiveBoardLocked { board ->
                    board.copy(
                        items = board.items + packed,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                writeLibrary(_boards.value, _activeBoardId.value)
            }
        }
        imported.size
    }

    suspend fun importBitmaps(
        bitmaps: List<Bitmap>,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ): Result<Int> = runCatching {
        loadIfNeeded()
        if (bitmaps.isEmpty()) return@runCatching 0
        val active = currentBoard()
        val baseCount = active.items.size
        val baseZ = maxOf(
            active.items.maxOfOrNull { it.zIndex } ?: 0,
            active.notes.maxOfOrNull { it.zIndex } ?: 0
        ) + 1

        val imported = withContext(Dispatchers.IO) {
            bitmaps.mapIndexedNotNull { idx, bmp ->
                val id = "brd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val outFile = File(boardDir, "$id.png")
                try {
                    outFile.outputStream().use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    val ratio = if (bmp.height > 0) {
                        (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.35f, 3.0f)
                    } else {
                        1f
                    }
                    val widthDp = 180f
                    val heightDp = widthDp / ratio
                    val spawnX: Float
                    val spawnY: Float
                    if (centerX != null && centerY != null) {
                        val col = idx % 2
                        val row = idx / 2
                        spawnX = (centerX - widthDp * 0.5f + (col - 0.5f) * 196f + (if (bitmaps.size == 1) 98f else 0f)).coerceAtLeast(8f)
                        spawnY = (centerY - heightDp * 0.5f + row * 212f).coerceAtLeast(8f)
                    } else {
                        val slot = baseCount + idx
                        val col = slot % 2
                        val row = slot / 2
                        spawnX = 24f + col * 204f
                        spawnY = 32f + row * 224f
                    }
                    BoardImageItem(
                        id = id,
                        filePath = outFile.absolutePath,
                        x = spawnX,
                        y = spawnY,
                        widthDp = widthDp,
                        aspectRatio = ratio,
                        isLocked = lockNewImages,
                        zIndex = baseZ + idx
                    )
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }
        if (imported.isNotEmpty()) {
            mutex.withLock {
                val activeNow = currentBoard()
                pushUndoLocked(activeNow)
                val packed = if (activeNow.items.isEmpty() && imported.size > 1) {
                    autoPackImportedItems(imported)
                } else {
                    imported
                }
                updateActiveBoardLocked { board ->
                    board.copy(
                        items = board.items + packed,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                writeLibrary(_boards.value, _activeBoardId.value)
            }
        }
        imported.size
    }

    suspend fun addYouTubeVideo(
        videoId: String,
        title: String? = null,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ): Result<Unit> = runCatching {
        val cleanId = videoId.trim()
        require(com.example.model.YouTubeUrlParser.isValidVideoId(cleanId)) { "Invalid YouTube video ID" }
        loadIfNeeded()
        mutex.withLock {
            val active = currentBoard()
            pushUndoLocked(active)
            val baseZ = maxOf(
                active.items.maxOfOrNull { it.zIndex } ?: 0,
                active.notes.maxOfOrNull { it.zIndex } ?: 0
            ) + 1
            val ratio = 16f / 9f
            val widthDp = 240f
            val heightDp = widthDp / ratio
            val slot = active.items.size
            val spawnX = if (centerX != null) (centerX - widthDp * 0.5f).coerceAtLeast(8f)
            else 24f + (slot % 2) * 204f
            val spawnY = if (centerY != null) (centerY - heightDp * 0.5f).coerceAtLeast(8f)
            else 32f + (slot / 2) * 190f
            val ytItem = BoardImageItem(
                id = "brdyt_${UUID.randomUUID().toString().replace("-", "").take(11)}",
                filePath = "",
                x = spawnX,
                y = spawnY,
                widthDp = widthDp,
                aspectRatio = ratio,
                isLocked = lockNewImages,
                zIndex = baseZ,
                youtubeVideoId = cleanId,
                youtubeTitle = title?.trim()?.take(80)?.takeIf { it.isNotEmpty() } ?: "YouTube"
            )
            updateActiveBoardLocked { board ->
                board.copy(
                    items = board.items + ytItem,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    fun setItemPositionInMemory(id: String, newX: Float, newY: Float) {
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id && !it.isLocked) it.copy(x = newX, y = newY) else it
                }
            )
        }
    }

    fun moveSelectionByInMemory(ids: Set<String>, dxDp: Float, dyDp: Float) {
        if (ids.isEmpty()) return
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id in ids && !it.isLocked) it.copy(x = it.x + dxDp, y = it.y + dyDp) else it
                },
                notes = board.notes.map {
                    if (it.id in ids && !it.isLocked) it.copy(x = it.x + dxDp, y = it.y + dyDp) else it
                }
            )
        }
    }

    fun moveGroupByInMemory(groupId: String, dxDp: Float, dyDp: Float) {
        updateActiveBoardInMemory { board ->
            moveBoardGroupInWorkspace(board, groupId, dxDp, dyDp)
        }
    }

    fun resizeItemByInMemory(id: String, deltaWidthDp: Float) {
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id && !it.isLocked) {
                        it.copy(widthDp = (it.widthDp + deltaWidthDp).coerceIn(84f, 520f))
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun setItemRotationInMemory(id: String, degrees: Float) {
        val norm = ((degrees % 360f) + 360f) % 360f
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id && !it.isLocked) it.copy(rotationDeg = norm) else it
                }
            )
        }
    }

    fun setItemAspectRatioInMemory(id: String, newAspectRatio: Float) {
        val clamped = newAspectRatio.coerceIn(0.20f, 5.0f)
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id && !it.isLocked) it.copy(aspectRatio = clamped) else it
                }
            )
        }
    }

    fun setItemOpacityInMemory(id: String, opacity: Float) {
        val clamped = opacity.coerceIn(0.15f, 1f)
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id && !it.isLocked) it.copy(opacity = clamped) else it
                }
            )
        }
    }

    fun setItemBlurInMemory(id: String, blurRadius: Float) {
        val clamped = if (blurRadius <= 0.5f) 0f else blurRadius.coerceIn(4f, 40f)
        updateActiveBoardInMemory { board ->
            board.copy(
                items = board.items.map {
                    if (it.id == id) it.copy(blurRadius = clamped) else it
                }
            )
        }
    }

    suspend fun setItemCrop(
        id: String,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        nextAspectRatio: Float? = null
    ) {
        val l = cropLeft.coerceIn(0f, 0.90f)
        val t = cropTop.coerceIn(0f, 0.90f)
        val r = cropRight.coerceIn((l + 0.08f).coerceAtMost(1f), 1f)
        val b = cropBottom.coerceIn((t + 0.08f).coerceAtMost(1f), 1f)
        updateImageAndPersist(id) { item ->
            item.copy(
                cropLeft = l,
                cropTop = t,
                cropRight = r,
                cropBottom = b,
                aspectRatio = (nextAspectRatio ?: item.aspectRatio).coerceIn(0.20f, 5.0f)
            )
        }
    }

    suspend fun compressItemImageFile(
        id: String,
        qualityPercent: Int,
        maxDimensionPx: Int
    ): Result<Pair<Long, Long>> = runCatching {
        loadIfNeeded()
        val target = currentBoard().items.firstOrNull { it.id == id }
            ?: error("Item not found")
        if (target.isYouTubeCard || target.isFbxModel || target.filePath.isBlank()) {
            error("Item is not a raster image")
        }
        val srcFile = File(target.filePath)
        if (!srcFile.exists()) error("File not found")
        val beforeBytes = srcFile.length().coerceAtLeast(1L)
        val q = qualityPercent.coerceIn(15, 98)
        val maxDim = maxDimensionPx.coerceIn(240, 4096)

        val outFile = withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(srcFile.absolutePath, bounds)
            val rawW = bounds.outWidth.coerceAtLeast(1)
            val rawH = bounds.outHeight.coerceAtLeast(1)
            var sample = 1
            while ((rawW / sample) > maxDim * 2 || (rawH / sample) > maxDim * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(srcFile.absolutePath, decodeOpts)
                ?: error("Could not decode image")
            val scale = min(1f, maxDim.toFloat() / max(decoded.width, decoded.height).toFloat())
            val finalBmp = if (scale < 0.99f) {
                val tw = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val th = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, tw, th, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val newId = "brdc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val dest = File(boardDir, "$newId.jpg")
            try {
                dest.outputStream().use { stream ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, q, stream)
                }
            } finally {
                if (!finalBmp.isRecycled) finalBmp.recycle()
            }
            dest
        }
        val afterBytes = outFile.length().coerceAtLeast(1L)
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    items = board.items.map { item ->
                        if (item.id == id) item.copy(filePath = outFile.absolutePath) else item
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
        (beforeBytes / 1024L) to (afterBytes / 1024L)
    }

    fun setNotePositionInMemory(id: String, newX: Float, newY: Float) {
        updateActiveBoardInMemory { board ->
            board.copy(
                notes = board.notes.map {
                    if (it.id == id && !it.isLocked) it.copy(x = newX, y = newY) else it
                }
            )
        }
    }

    fun resizeNoteByInMemory(id: String, deltaWidthDp: Float) {
        updateActiveBoardInMemory { board ->
            board.copy(
                notes = board.notes.map {
                    if (it.id == id && !it.isLocked) {
                        it.copy(widthDp = (it.widthDp + deltaWidthDp).coerceIn(110f, 360f))
                    } else {
                        it
                    }
                }
            )
        }
    }

    suspend fun persistCurrent() {
        mutex.withLock {
            activeGestureUndoSnapshot = null
            activeGestureBoardId = null
            pendingRollbackSnapshot = null
            pendingRollbackBoardId = null
            updateActiveBoardLocked { board ->
                detachOutsideGroupMembers(board).copy(updatedAtMillis = System.currentTimeMillis())
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun updateImageAndPersist(id: String, transform: (BoardImageItem) -> BoardImageItem) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    items = board.items.map { if (it.id == id) transform(it) else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun toggleLockAllImages(locked: Boolean) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    items = board.items.map { it.copy(isLocked = locked) },
                    notes = board.notes.map { it.copy(isLocked = locked) },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun unlockAllElements() {
        loadIfNeeded()
        mutex.withLock {
            val cur = currentBoard()
            val hasAnyLocked = cur.items.any { it.isLocked } ||
                cur.notes.any { it.isLocked } ||
                cur.groups.any { it.isLocked }
            if (!hasAnyLocked) return
            pushUndoLocked(cur)
            updateActiveBoardLocked { board ->
                board.copy(
                    items = board.items.map { if (it.isLocked) it.copy(isLocked = false) else it },
                    notes = board.notes.map { if (it.isLocked) it.copy(isLocked = false) else it },
                    groups = board.groups.map { if (it.isLocked) it.copy(isLocked = false) else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun bringItemToFront(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            val maxZ = maxOf(
                board.items.maxOfOrNull { it.zIndex } ?: 0,
                board.notes.maxOfOrNull { it.zIndex } ?: 0
            )
            val target = board.items.firstOrNull { it.id == id } ?: return
            if (target.zIndex == maxZ && board.items.count { it.zIndex == maxZ } == 1) return
            updateActiveBoardLocked { b ->
                b.copy(items = b.items.map { if (it.id == id) it.copy(zIndex = maxZ + 1) else it })
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun addNote(
        text: String,
        colorHex: String,
        fontSizeSp: Float = 14f,
        textAlign: String = "START",
        isBold: Boolean = false,
        isItalic: Boolean = false,
        textColorHex: String = "#F3F4F7",
        x: Float = 36f,
        y: Float = 44f
    ) {
        loadIfNeeded()
        val clean = text.trim().take(240)
        if (clean.isEmpty()) return
        mutex.withLock {
            val board = currentBoard()
            pushUndoLocked(board)
            val maxZ = maxOf(
                board.items.maxOfOrNull { it.zIndex } ?: 0,
                board.notes.maxOfOrNull { it.zIndex } ?: 0
            )
            val spawnX = ((x - 87.5f).takeIf { x != 36f } ?: x + (board.notes.size % 4) * 18f).coerceAtLeast(8f)
            val spawnY = ((y - 45f).takeIf { y != 44f } ?: y + (board.notes.size % 4) * 18f).coerceAtLeast(8f)
            val note = BoardNoteItem(
                id = "note_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                text = clean,
                x = spawnX,
                y = spawnY,
                colorHex = colorHex,
                fontSizeSp = fontSizeSp.coerceIn(11f, 28f),
                textAlign = textAlign,
                isBold = isBold,
                isItalic = isItalic,
                textColorHex = textColorHex,
                zIndex = maxZ + 1
            )
            updateActiveBoardLocked { b ->
                b.copy(
                    notes = b.notes + note,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun updateNoteAndPersist(id: String, transform: (BoardNoteItem) -> BoardNoteItem) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    notes = board.notes.map { if (it.id == id) transform(it) else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun bringNoteToFront(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            val maxZ = maxOf(
                board.items.maxOfOrNull { it.zIndex } ?: 0,
                board.notes.maxOfOrNull { it.zIndex } ?: 0
            )
            val target = board.notes.firstOrNull { it.id == id } ?: return
            if (target.zIndex == maxZ && board.notes.count { it.zIndex == maxZ } == 1) return
            updateActiveBoardLocked { b ->
                b.copy(notes = b.notes.map { if (it.id == id) it.copy(zIndex = maxZ + 1) else it })
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun deleteNote(id: String) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    notes = board.notes.filterNot { it.id == id },
                    groups = board.groups.mapNotNull { g ->
                        val remaining = g.memberIds.filterNot { it == id }
                        if (remaining.isEmpty()) null else g.copy(memberIds = remaining)
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun groupSelection(title: String, selectedIds: Set<String>, colorHex: String) {
        loadIfNeeded()
        if (selectedIds.isEmpty()) return
        val cleanTitle = title.trim().take(36).ifEmpty { "Grupo" }
        mutex.withLock {
            val board = currentBoard()
            val selectedItems = board.items.filter { it.id in selectedIds }
            val selectedNotes = board.notes.filter { it.id in selectedIds }
            if (selectedItems.isEmpty() && selectedNotes.isEmpty()) return

            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE

            selectedItems.forEach { item ->
                val rawH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
                val (rotW, rotH) = rotatedBoundsExtents(item.widthDp, rawH, item.rotationDeg)
                val cx = item.x + item.widthDp * 0.5f
                val cy = item.y + rawH * 0.5f
                minX = min(minX, cx - rotW * 0.5f)
                minY = min(minY, cy - rotH * 0.5f)
                maxX = max(maxX, cx + rotW * 0.5f)
                maxY = max(maxY, cy + rotH * 0.5f)
            }
            selectedNotes.forEach { note ->
                minX = min(minX, note.x)
                minY = min(minY, note.y)
                maxX = max(maxX, note.x + note.widthDp)
                maxY = max(maxY, note.y + 100f)
            }

            pushUndoLocked(board)
            val padX = 18f
            val padTop = 42f
            val padBottom = 18f
            val group = BoardGroupFrame(
                id = "grp_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                title = cleanTitle,
                x = minX - padX,
                y = minY - padTop,
                widthDp = (maxX - minX + padX * 2f).coerceAtLeast(160f),
                heightDp = (maxY - minY + padTop + padBottom).coerceAtLeast(120f),
                colorHex = colorHex,
                memberIds = (selectedItems.map { it.id } + selectedNotes.map { it.id }),
                zIndex = (board.groups.maxOfOrNull { it.zIndex } ?: 0) + 1
            )

            updateActiveBoardLocked { b ->
                // Remove grouped members from any older group so ownership stays unambiguous
                val updatedOldGroups = b.groups.mapNotNull { existing ->
                    val left = existing.memberIds.filterNot { it in selectedIds }
                    if (left.isEmpty()) null else existing.copy(memberIds = left)
                }
                b.copy(
                    groups = updatedOldGroups + group,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun updateGroupAndPersist(groupId: String, transform: (BoardGroupFrame) -> BoardGroupFrame) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    groups = board.groups.map { if (it.id == groupId) transform(it) else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun ungroupAndPersist(groupId: String) {
        loadIfNeeded()
        mutex.withLock {
            pushUndoLocked(currentBoard())
            updateActiveBoardLocked { board ->
                board.copy(
                    groups = board.groups.filterNot { it.id == groupId },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun arrangeGrid(columns: Int = 2) {
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            if (board.items.isEmpty() && board.notes.isEmpty()) return
            pushUndoLocked(board)
            updateActiveBoardLocked { b ->
                arrangeBoardGridWorkspace(b, columns).copy(updatedAtMillis = System.currentTimeMillis())
            }
            writeLibrary(_boards.value, _activeBoardId.value)
        }
    }

    suspend fun deleteItem(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            val removed = board.items.firstOrNull { it.id == id }
            pushUndoLocked(board)
            updateActiveBoardLocked { b ->
                b.copy(
                    items = b.items.filterNot { it.id == id },
                    groups = b.groups.mapNotNull { g ->
                        val remaining = g.memberIds.filterNot { it == id }
                        if (remaining.isEmpty()) null else g.copy(memberIds = remaining)
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
            if (removed != null) {
                val stillUsed = _boards.value.any { b -> b.items.any { it.filePath == removed.filePath } }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) {
                        runCatching { File(removed.filePath).delete() }
                    }
                }
            }
        }
    }

    suspend fun deleteSelection(itemIds: Set<String>, noteIds: Set<String>) {
        if (itemIds.isEmpty() && noteIds.isEmpty()) return
        loadIfNeeded()
        mutex.withLock {
            val board = currentBoard()
            val removedItems = board.items.filter { it.id in itemIds }
            val removedNoteIds = board.notes.asSequence().map { it.id }.filter { it in noteIds }.toSet()
            if (removedItems.isEmpty() && removedNoteIds.isEmpty()) return
            pushUndoLocked(board)
            val allRemovedIds = removedItems.map { it.id }.toSet() + removedNoteIds
            updateActiveBoardLocked { b ->
                b.copy(
                    items = b.items.filterNot { it.id in itemIds },
                    notes = b.notes.filterNot { it.id in removedNoteIds },
                    groups = b.groups.mapNotNull { g ->
                        val remaining = g.memberIds.filterNot { it in allRemovedIds }
                        if (remaining.isEmpty()) null else g.copy(memberIds = remaining)
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
            val candidatePaths = removedItems.map { it.filePath }.toSet()
            if (candidatePaths.isNotEmpty()) {
                val pathsToDelete = candidatePaths.filter { path ->
                    _boards.value.none { b -> b.items.any { it.filePath == path } }
                }
                if (pathsToDelete.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        pathsToDelete.forEach { path ->
                            runCatching { File(path).delete() }
                        }
                    }
                }
            }
        }
    }

    suspend fun duplicateItems(itemIds: Set<String>): List<String> {
        if (itemIds.isEmpty()) return emptyList()
        loadIfNeeded()
        return mutex.withLock {
            val board = currentBoard()
            val sources = board.items.filter { it.id in itemIds }.sortedBy { it.zIndex }
            if (sources.isEmpty()) return@withLock emptyList()
            pushUndoLocked(board)
            val baseZ = maxOf(
                board.items.maxOfOrNull { it.zIndex } ?: 0,
                board.notes.maxOfOrNull { it.zIndex } ?: 0
            ) + 1
            val copies = buildDuplicatedBoardItems(
                sources = sources,
                baseZIndex = baseZ
            ) {
                "brd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
            updateActiveBoardLocked { b ->
                b.copy(
                    items = b.items + copies,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_boards.value, _activeBoardId.value)
            copies.map { it.id }
        }
    }

    private fun pushUndoLocked(board: BoardWorkspace) {
        val snap = board.toSnapshot()
        val stack = undoStacks.getOrPut(board.id) { ArrayDeque() }
        if (stack.lastOrNull() != snap) {
            stack.addLast(snap)
            if (stack.size > MAX_HISTORY) stack.removeFirst()
        }
        redoStacks[board.id]?.clear()
        refreshUndoRedoFlagsLocked()
    }

    private fun refreshUndoRedoFlagsLocked() {
        val activeId = _activeBoardId.value
        _canUndo.value = undoStacks[activeId]?.isNotEmpty() == true
        _canRedo.value = redoStacks[activeId]?.isNotEmpty() == true
    }

    private fun BoardWorkspace.toSnapshot(): BoardContentSnapshot =
        BoardContentSnapshot(items = items, notes = notes, groups = groups)

    private fun currentBoard(): BoardWorkspace {
        val activeId = _activeBoardId.value
        return _boards.value.firstOrNull { it.id == activeId }
            ?: _boards.value.firstOrNull()
            ?: BoardWorkspace(DEFAULT_BOARD_ID, "Board principal", System.currentTimeMillis())
    }

    private fun updateActiveBoardInMemory(transform: (BoardWorkspace) -> BoardWorkspace) {
        val activeId = _activeBoardId.value
        _boards.value = _boards.value.map { if (it.id == activeId) transform(it) else it }
    }

    private fun updateActiveBoardLocked(transform: (BoardWorkspace) -> BoardWorkspace) {
        val activeId = _activeBoardId.value
        _boards.value = _boards.value.map { if (it.id == activeId) transform(it) else it }
    }

    private suspend fun readLibrary(): Pair<List<BoardWorkspace>, String> = withContext(Dispatchers.IO) {
        if (libraryFile.exists()) {
            try {
                val root = JSONObject(libraryFile.readText())
                val activeId = root.optString("activeBoardId", DEFAULT_BOARD_ID)
                val boardsArr = root.optJSONArray("boards") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until boardsArr.length()) {
                        val obj = boardsArr.optJSONObject(i) ?: continue
                        val items = parseItems(obj.optJSONArray("items") ?: JSONArray())
                        val notes = parseNotes(obj.optJSONArray("notes") ?: JSONArray())
                        val groups = parseGroups(obj.optJSONArray("groups") ?: JSONArray())
                        add(
                            BoardWorkspace(
                                id = obj.optString("id").ifBlank { "board_$i" },
                                name = obj.optString("name", "Board").ifBlank { "Board" },
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                                items = items,
                                notes = notes,
                                groups = groups
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) {
                    val resolvedActive = if (list.any { it.id == activeId }) activeId else list.first().id
                    return@withContext list to resolvedActive
                }
            } catch (_: Exception) {
                // Fall back to legacy/default below
            }
        }

        val legacyItems = if (legacyIndexFile.exists()) {
            try {
                parseItems(JSONArray(legacyIndexFile.readText()))
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val defaultBoard = BoardWorkspace(
            id = DEFAULT_BOARD_ID,
            name = "Board principal",
            updatedAtMillis = System.currentTimeMillis(),
            items = legacyItems
        )
        listOf(defaultBoard) to DEFAULT_BOARD_ID
    }

    private fun parseItems(arr: JSONArray): List<BoardImageItem> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("filePath")
            val ytId = obj.optString("youtubeVideoId", "").trim().takeIf {
                com.example.model.YouTubeUrlParser.isValidVideoId(it)
            }
            if (ytId != null || (path.isNotBlank() && File(path).exists())) {
                add(
                    BoardImageItem(
                        id = obj.optString("id"),
                        filePath = if (ytId != null) "" else path,
                        x = obj.optDouble("x", 24.0).toFloat(),
                        y = obj.optDouble("y", 24.0).toFloat(),
                        widthDp = obj.optDouble("widthDp", if (ytId != null) 240.0 else 180.0).toFloat().coerceIn(84f, 520f),
                        aspectRatio = obj.optDouble("aspectRatio", if (ytId != null) (16.0 / 9.0) else 1.0).toFloat().coerceIn(0.20f, 5.0f),
                        rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
                        isMirrored = obj.optBoolean("isMirrored", false),
                        isGrayscale = obj.optBoolean("isGrayscale", false),
                        isLocked = obj.optBoolean("isLocked", false),
                        zIndex = obj.optInt("zIndex", i),
                        pixelDim = obj.optInt("pixelDim", 0).let { if (isValidPixelGridCode(it)) it else 0 },
                        blurRadius = obj.optDouble("blurRadius", 0.0).toFloat().coerceIn(0f, 45f),
                        youtubeVideoId = ytId,
                        youtubeTitle = obj.optString("youtubeTitle", "").takeIf { it.isNotBlank() },
                        cropLeft = obj.optDouble("cropLeft", 0.0).toFloat().coerceIn(0f, 0.94f),
                        cropTop = obj.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.94f),
                        cropRight = obj.optDouble("cropRight", 1.0).toFloat().coerceIn(0.06f, 1f),
                        cropBottom = obj.optDouble("cropBottom", 1.0).toFloat().coerceIn(0.06f, 1f),
                        opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.15f, 1f)
                    ).let { parsed ->
                        val safeR = parsed.cropRight.coerceAtLeast(parsed.cropLeft + 0.05f).coerceAtMost(1f)
                        val safeB = parsed.cropBottom.coerceAtLeast(parsed.cropTop + 0.05f).coerceAtMost(1f)
                        parsed.copy(cropRight = safeR, cropBottom = safeB)
                    }
                )
            }
        }
    }

    private fun parseNotes(arr: JSONArray): List<BoardNoteItem> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val text = obj.optString("text")
            if (text.isNotBlank()) {
                add(
                    BoardNoteItem(
                        id = obj.optString("id"),
                        text = text,
                        x = obj.optDouble("x", 24.0).toFloat(),
                        y = obj.optDouble("y", 24.0).toFloat(),
                        widthDp = obj.optDouble("widthDp", 175.0).toFloat().coerceIn(110f, 360f),
                        colorHex = obj.optString("colorHex", "#23232A"),
                        fontSizeSp = obj.optDouble("fontSizeSp", 14.0).toFloat().coerceIn(11f, 28f),
                        textAlign = obj.optString("textAlign", "START"),
                        isBold = obj.optBoolean("isBold", false),
                        isItalic = obj.optBoolean("isItalic", false),
                        textColorHex = obj.optString("textColorHex", "#F3F4F7"),
                        isLocked = obj.optBoolean("isLocked", false),
                        zIndex = obj.optInt("zIndex", i)
                    )
                )
            }
        }
    }

    private fun parseGroups(arr: JSONArray): List<BoardGroupFrame> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val membersArr = obj.optJSONArray("memberIds") ?: JSONArray()
            val members = buildList {
                for (m in 0 until membersArr.length()) {
                    val id = membersArr.optString(m)
                    if (id.isNotBlank()) add(id)
                }
            }
            add(
                BoardGroupFrame(
                    id = obj.optString("id").ifBlank { "grp_$i" },
                    title = obj.optString("title", "Grupo").ifBlank { "Grupo" },
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    widthDp = obj.optDouble("widthDp", 220.0).toFloat().coerceAtLeast(120f),
                    heightDp = obj.optDouble("heightDp", 180.0).toFloat().coerceAtLeast(100f),
                    colorHex = obj.optString("colorHex", "#272D38"),
                    memberIds = members,
                    isLocked = obj.optBoolean("isLocked", false),
                    zIndex = obj.optInt("zIndex", i)
                )
            )
        }
    }

    private suspend fun writeLibrary(boards: List<BoardWorkspace>, activeId: String) = withContext(Dispatchers.IO) {
        val boardsArr = JSONArray()
        boards.forEach { board ->
            val itemsArr = JSONArray()
            board.items.forEach { item ->
                itemsArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("filePath", item.filePath)
                        put("x", item.x.toDouble())
                        put("y", item.y.toDouble())
                        put("widthDp", item.widthDp.toDouble())
                        put("aspectRatio", item.aspectRatio.toDouble())
                        put("rotationDeg", item.rotationDeg.toDouble())
                        put("isMirrored", item.isMirrored)
                        put("isGrayscale", item.isGrayscale)
                        put("isLocked", item.isLocked)
                        put("zIndex", item.zIndex)
                        put("pixelDim", item.pixelDim)
                        put("blurRadius", item.blurRadius.toDouble())
                        item.youtubeVideoId?.let { put("youtubeVideoId", it) }
                        item.youtubeTitle?.let { put("youtubeTitle", it) }
                        if (item.hasCrop) {
                            put("cropLeft", item.cropLeft.toDouble())
                            put("cropTop", item.cropTop.toDouble())
                            put("cropRight", item.cropRight.toDouble())
                            put("cropBottom", item.cropBottom.toDouble())
                        }
                        if (item.opacity < 0.995f) {
                            put("opacity", item.opacity.toDouble())
                        }
                    }
                )
            }
            val notesArr = JSONArray()
            board.notes.forEach { note ->
                notesArr.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("text", note.text)
                        put("x", note.x.toDouble())
                        put("y", note.y.toDouble())
                        put("widthDp", note.widthDp.toDouble())
                        put("colorHex", note.colorHex)
                        put("fontSizeSp", note.fontSizeSp.toDouble())
                        put("textAlign", note.textAlign)
                        put("isBold", note.isBold)
                        put("isItalic", note.isItalic)
                        put("textColorHex", note.textColorHex)
                        put("isLocked", note.isLocked)
                        put("zIndex", note.zIndex)
                    }
                )
            }
            val groupsArr = JSONArray()
            board.groups.forEach { grp ->
                groupsArr.put(
                    JSONObject().apply {
                        put("id", grp.id)
                        put("title", grp.title)
                        put("x", grp.x.toDouble())
                        put("y", grp.y.toDouble())
                        put("widthDp", grp.widthDp.toDouble())
                        put("heightDp", grp.heightDp.toDouble())
                        put("colorHex", grp.colorHex)
                        put("memberIds", JSONArray(grp.memberIds))
                        put("isLocked", grp.isLocked)
                        put("zIndex", grp.zIndex)
                    }
                )
            }
            boardsArr.put(
                JSONObject().apply {
                    put("id", board.id)
                    put("name", board.name)
                    put("updatedAtMillis", board.updatedAtMillis)
                    put("items", itemsArr)
                    put("notes", notesArr)
                    put("groups", groupsArr)
                }
            )
        }
        val root = JSONObject().apply {
            put("activeBoardId", activeId)
            put("boards", boardsArr)
        }
        val tmp = File(libraryFile.parentFile, "${libraryFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(libraryFile)) {
            tmp.copyTo(libraryFile, overwrite = true)
            tmp.delete()
        }
    }

    private fun autoPackImportedItems(items: List<BoardImageItem>): List<BoardImageItem> {
        if (items.size <= 1) return items
        val colCount = ceil(sqrt(items.size.toDouble())).toInt().coerceIn(2, 6)
        val colWidth = 148f
        val gap = 8f
        val colHeights = FloatArray(colCount) { 20f }
        return items.map { item ->
            val targetCol = colHeights.indices.minByOrNull { colHeights[it] } ?: 0
            val colLeft = 20f + targetCol * (colWidth + gap)
            val colTop = colHeights[targetCol]
            val rawH = colWidth / item.aspectRatio.coerceIn(0.20f, 5.0f)
            val (rotW, rotH) = rotatedBoundsExtents(colWidth, rawH, item.rotationDeg)
            val x = colLeft + (rotW - colWidth) * 0.5f
            val y = colTop + (rotH - rawH) * 0.5f
            colHeights[targetCol] = colTop + rotH + gap
            item.copy(x = x, y = y, widthDp = colWidth)
        }
    }

    private companion object {
        const val DEFAULT_BOARD_ID = "board_default"
        const val MAX_HISTORY = 30
    }
}

internal fun moveBoardGroupInWorkspace(
    board: BoardWorkspace,
    groupId: String,
    dxDp: Float,
    dyDp: Float
): BoardWorkspace {
    val group = board.groups.firstOrNull { it.id == groupId } ?: return board
    if (group.isLocked) return board
    val members = group.memberIds.toSet()
    val hasLockedMember = board.items.any { it.id in members && it.isLocked } ||
        board.notes.any { it.id in members && it.isLocked }
    if (hasLockedMember) return board
    return board.copy(
        groups = board.groups.map {
            if (it.id == groupId) it.copy(x = it.x + dxDp, y = it.y + dyDp) else it
        },
        items = board.items.map {
            if (it.id in members) it.copy(x = it.x + dxDp, y = it.y + dyDp) else it
        },
        notes = board.notes.map {
            if (it.id in members) it.copy(x = it.x + dxDp, y = it.y + dyDp) else it
        }
    )
}

internal fun detachOutsideGroupMembers(board: BoardWorkspace): BoardWorkspace {
    if (board.groups.isEmpty()) return board
    val itemsById = board.items.associateBy { it.id }
    val notesById = board.notes.associateBy { it.id }

    fun centerForId(id: String): Pair<Float, Float>? {
        val item = itemsById[id]
        if (item != null) {
            val rawH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
            return (item.x + item.widthDp * 0.5f) to (item.y + rawH * 0.5f)
        }
        val note = notesById[id]
        if (note != null) {
            return (note.x + note.widthDp * 0.5f) to (note.y + 50f)
        }
        return null
    }

    fun isInsideGroup(group: BoardGroupFrame, cx: Float, cy: Float): Boolean =
        cx in group.x..(group.x + group.widthDp) && cy in group.y..(group.y + group.heightDp)

    // 1. Keep members that are still inside their group's bounds (and all members of locked groups)
    val lockedOwnedIds = HashSet<String>()
    val retainedByGroupId = LinkedHashMap<String, MutableList<String>>(board.groups.size)
    val assignedUnlockedIds = HashSet<String>()

    board.groups.forEach { group ->
        if (group.isLocked) {
            val validLocked = group.memberIds.filter { id -> id in itemsById || id in notesById }
            lockedOwnedIds.addAll(validLocked)
            retainedByGroupId[group.id] = validLocked.toMutableList()
        } else {
            val kept = group.memberIds.filter { id ->
                val center = centerForId(id) ?: return@filter false
                isInsideGroup(group, center.first, center.second)
            }.toMutableList()
            assignedUnlockedIds.addAll(kept)
            retainedByGroupId[group.id] = kept
        }
    }

    // 2. Auto-attach any unowned item/note whose center lies inside an unlocked group (topmost zIndex wins)
    val unlockedByTopZ = board.groups
        .filter { !it.isLocked }
        .sortedWith(compareByDescending<BoardGroupFrame> { it.zIndex })

    if (unlockedByTopZ.isNotEmpty()) {
        val allElementIds = board.items.asSequence().map { it.id } + board.notes.asSequence().map { it.id }
        allElementIds.forEach { id ->
            if (id !in lockedOwnedIds && id !in assignedUnlockedIds) {
                val center = centerForId(id) ?: return@forEach
                val targetGroup = unlockedByTopZ.firstOrNull { g -> isInsideGroup(g, center.first, center.second) }
                if (targetGroup != null) {
                    retainedByGroupId[targetGroup.id]?.add(id)
                    assignedUnlockedIds.add(id)
                }
            }
        }
    }

    var changed = false
    val updatedGroups = board.groups.mapNotNull { group ->
        val nextMembers = retainedByGroupId[group.id].orEmpty()
        if (group.isLocked) {
            if (nextMembers.size != group.memberIds.size) {
                changed = true
                group.copy(memberIds = nextMembers)
            } else {
                group
            }
        } else {
            if (nextMembers != group.memberIds) {
                changed = true
            }
            if (nextMembers.isEmpty()) null else if (nextMembers == group.memberIds) group else group.copy(memberIds = nextMembers)
        }
    }
    return if (changed || updatedGroups.size != board.groups.size) {
        board.copy(groups = updatedGroups)
    } else {
        board
    }
}

internal fun arrangeBoardGridWorkspace(
    board: BoardWorkspace,
    columns: Int = 2
): BoardWorkspace {
    val colCount = columns.coerceIn(1, 6)
    val colWidth = 148f
    val gap = 8f
    var nextZ = 1

    val groupedIds = board.groups.flatMap { it.memberIds }.toSet()
    val colHeights = FloatArray(colCount) { 20f }

    val ungroupedItems = board.items
        .filterNot { it.id in groupedIds }
        .sortedBy { it.zIndex }
        .map { item ->
            val targetCol = colHeights.indices.minByOrNull { colHeights[it] } ?: 0
            val colLeft = 20f + targetCol * (colWidth + gap)
            val colTop = colHeights[targetCol]
            val rawH = colWidth / item.aspectRatio.coerceIn(0.20f, 5.0f)
            val (rotW, rotH) = rotatedBoundsExtents(colWidth, rawH, item.rotationDeg)
            val x = colLeft + (rotW - colWidth) * 0.5f
            val y = colTop + (rotH - rawH) * 0.5f
            colHeights[targetCol] = colTop + rotH + gap
            item.copy(
                x = x,
                y = y,
                widthDp = colWidth,
                zIndex = nextZ++
            )
        }

    val ungroupedNotes = board.notes
        .filterNot { it.id in groupedIds }
        .sortedBy { it.zIndex }
        .map { note ->
            val targetCol = colHeights.indices.minByOrNull { colHeights[it] } ?: 0
            val x = 20f + targetCol * (colWidth + gap)
            val y = colHeights[targetCol]
            colHeights[targetCol] = y + 112f + gap
            note.copy(
                x = x,
                y = y,
                widthDp = colWidth,
                zIndex = nextZ++
            )
        }

    if (board.groups.isEmpty()) {
        return board.copy(
            items = ungroupedItems,
            notes = ungroupedNotes,
            groups = emptyList()
        )
    }

    val itemsById = board.items.associateBy { it.id }
    val notesById = board.notes.associateBy { it.id }
    val hasUngrouped = ungroupedItems.isNotEmpty() || ungroupedNotes.isNotEmpty()
    val maxRowWidth = colCount * (colWidth + gap) + 40f
    var cursorX = 20f
    var cursorY = if (hasUngrouped) (colHeights.maxOrNull() ?: 20f) + 20f else 20f
    var rowMaxH = 0f

    val arrangedGroupedItems = mutableListOf<BoardImageItem>()
    val arrangedGroupedNotes = mutableListOf<BoardNoteItem>()
    val arrangedGroups = mutableListOf<BoardGroupFrame>()
    val assignedMemberIds = mutableSetOf<String>()

    board.groups.sortedBy { it.zIndex }.forEach { group ->
        val memberItems = group.memberIds.asSequence()
            .filter { it !in assignedMemberIds }
            .mapNotNull { itemsById[it] }
            .sortedBy { it.zIndex }
            .toList()
        val memberNotes = group.memberIds.asSequence()
            .filter { it !in assignedMemberIds }
            .mapNotNull { notesById[it] }
            .sortedBy { it.zIndex }
            .toList()
        val totalMembers = memberItems.size + memberNotes.size
        if (totalMembers == 0) return@forEach

        memberItems.forEach { assignedMemberIds.add(it.id) }
        memberNotes.forEach { assignedMemberIds.add(it.id) }

        val subCols = ceil(sqrt(totalMembers.toDouble())).toInt().coerceIn(1, colCount)
        val subHeights = FloatArray(subCols) { 0f }

        val localItems = memberItems.map { item ->
            val targetCol = subHeights.indices.minByOrNull { subHeights[it] } ?: 0
            val colLeft = targetCol * (colWidth + gap)
            val colTop = subHeights[targetCol]
            val rawH = colWidth / item.aspectRatio.coerceIn(0.20f, 5.0f)
            val (rotW, rotH) = rotatedBoundsExtents(colWidth, rawH, item.rotationDeg)
            val lx = colLeft + (rotW - colWidth) * 0.5f
            val ly = colTop + (rotH - rawH) * 0.5f
            subHeights[targetCol] = colTop + rotH + gap
            item.copy(
                x = lx,
                y = ly,
                widthDp = colWidth,
                zIndex = nextZ++
            )
        }
        val localNotes = memberNotes.map { note ->
            val targetCol = subHeights.indices.minByOrNull { subHeights[it] } ?: 0
            val lx = targetCol * (colWidth + gap)
            val ly = subHeights[targetCol]
            subHeights[targetCol] = ly + 112f + gap
            note.copy(
                x = lx,
                y = ly,
                widthDp = colWidth,
                zIndex = nextZ++
            )
        }

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        localItems.forEach { item ->
            val rawH = item.widthDp / item.aspectRatio.coerceIn(0.20f, 5.0f)
            val (rotW, rotH) = rotatedBoundsExtents(item.widthDp, rawH, item.rotationDeg)
            val cx = item.x + item.widthDp * 0.5f
            val cy = item.y + rawH * 0.5f
            minX = min(minX, cx - rotW * 0.5f)
            minY = min(minY, cy - rotH * 0.5f)
            maxX = max(maxX, cx + rotW * 0.5f)
            maxY = max(maxY, cy + rotH * 0.5f)
        }
        localNotes.forEach { note ->
            minX = min(minX, note.x)
            minY = min(minY, note.y)
            maxX = max(maxX, note.x + note.widthDp)
            maxY = max(maxY, note.y + 100f)
        }

        val padX = 18f
        val padTop = 42f
        val padBottom = 18f
        val frameW = (maxX - minX + padX * 2f).coerceAtLeast(160f)
        val frameH = (maxY - minY + padTop + padBottom).coerceAtLeast(120f)

        if (cursorX > 20f && cursorX + frameW > maxRowWidth) {
            cursorX = 20f
            cursorY += rowMaxH + 20f
            rowMaxH = 0f
        }

        val shiftX = cursorX + padX - minX
        val shiftY = cursorY + padTop - minY
        localItems.forEach { arrangedGroupedItems += it.copy(x = it.x + shiftX, y = it.y + shiftY) }
        localNotes.forEach { arrangedGroupedNotes += it.copy(x = it.x + shiftX, y = it.y + shiftY) }
        arrangedGroups += group.copy(
            x = cursorX,
            y = cursorY,
            widthDp = frameW,
            heightDp = frameH,
            memberIds = localItems.map { it.id } + localNotes.map { it.id }
        )

        cursorX += frameW + 20f
        rowMaxH = max(rowMaxH, frameH)
    }

    return board.copy(
        items = ungroupedItems + arrangedGroupedItems,
        notes = ungroupedNotes + arrangedGroupedNotes,
        groups = arrangedGroups
    )
}

internal fun buildDuplicatedBoardItems(
    sources: List<BoardImageItem>,
    baseZIndex: Int,
    offsetDp: Float = 24f,
    idGenerator: () -> String
): List<BoardImageItem> = sources.mapIndexed { idx, src ->
    src.copy(
        id = idGenerator(),
        x = src.x + offsetDp,
        y = src.y + offsetDp,
        isLocked = false,
        zIndex = baseZIndex + idx
    )
}

