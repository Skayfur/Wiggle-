package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.SketchbookFormat
import com.example.model.SketchbookPage
import com.example.model.SketchbookPageFit
import com.example.model.SketchbookWorkspace
import com.example.model.TextCardItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class SketchbookRepository(context: Context) {
    private val appContext = context.applicationContext
    private val booksDir = File(appContext.filesDir, "sketchbooks").apply { mkdirs() }
    private val indexFile = File(appContext.filesDir, "wiggle_sketchbooks.json")
    private val mutex = Mutex()

    private val _sketchbooks = MutableStateFlow<List<SketchbookWorkspace>>(emptyList())
    val sketchbooks: Flow<List<SketchbookWorkspace>> = _sketchbooks.asStateFlow()

    private val _activeSketchbookId = MutableStateFlow<String?>(null)
    val activeSketchbookId: Flow<String?> = _activeSketchbookId.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (books, activeId) = readIndex()
            _sketchbooks.value = books
            _activeSketchbookId.value = activeId
            loaded = true
        }
    }

    suspend fun reloadFromDisk() {
        mutex.withLock {
            val (books, activeId) = readIndex()
            _sketchbooks.value = books
            _activeSketchbookId.value = activeId
            loaded = true
        }
    }

    suspend fun selectSketchbook(id: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_sketchbooks.value.any { it.id == id }) {
                _activeSketchbookId.value = id
                writeIndex(_sketchbooks.value, id)
            }
        }
    }

    suspend fun createSketchbook(
        title: String,
        coverColorHex: String = "#272D38",
        formatKey: String = SketchbookFormat.PORTRAIT_3_4.name,
        paperColorHex: String = "#F6F2E9",
        showPageNumbers: Boolean = true
    ): String {
        loadIfNeeded()
        val cleanTitle = title.trim().take(40).ifEmpty { "Sketchbook ${_sketchbooks.value.size + 1}" }
        val newId = "skb_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val book = SketchbookWorkspace(
            id = newId,
            title = cleanTitle,
            coverColorHex = coverColorHex,
            updatedAtMillis = System.currentTimeMillis(),
            formatKey = SketchbookFormat.fromKey(formatKey).name,
            paperColorHex = paperColorHex.ifBlank { "#F6F2E9" },
            showPageNumbers = showPageNumbers
        )
        mutex.withLock {
            val next = listOf(book) + _sketchbooks.value
            _sketchbooks.value = next
            _activeSketchbookId.value = newId
            writeIndex(next, newId)
        }
        return newId
    }

    suspend fun renameSketchbook(id: String, newTitle: String) {
        loadIfNeeded()
        val clean = newTitle.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val next = _sketchbooks.value.map {
                if (it.id == id) it.copy(title = clean, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun duplicateSketchbook(id: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val src = _sketchbooks.value.firstOrNull { it.id == id } ?: return null
            val now = System.currentTimeMillis()
            val newId = "skb_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val clonedPages = src.pages.map { pg ->
                pg.copy(
                    id = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    addedAtMillis = now
                )
            }
            val copy = src.copy(
                id = newId,
                title = "${src.title} (2)".take(40),
                pages = clonedPages,
                updatedAtMillis = now,
                stackId = null,
                stackTitle = null
            )
            val idx = _sketchbooks.value.indexOfFirst { it.id == id }
            val mutable = _sketchbooks.value.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            _sketchbooks.value = mutable
            writeIndex(mutable, _activeSketchbookId.value)
            createdId = newId
        }
        return createdId
    }

    suspend fun updateCoverColor(id: String, colorHex: String) {
        loadIfNeeded()
        mutex.withLock {
            val next = _sketchbooks.value.map {
                if (it.id == id) it.copy(coverColorHex = colorHex, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun updateBookSettings(
        id: String,
        formatKey: String? = null,
        paperColorHex: String? = null,
        showPageNumbers: Boolean? = null,
        coverColorHex: String? = null,
        bulkFitMode: String? = null,
        bulkDoubleSpread: Boolean? = null
    ) {
        loadIfNeeded()
        mutex.withLock {
            val normalizedBulkFit = bulkFitMode?.let { SketchbookPageFit.fromKey(it).name }
            val next = _sketchbooks.value.map { book ->
                if (book.id == id) {
                    val updatedPages = if (normalizedBulkFit != null || bulkDoubleSpread != null) {
                        book.pages.map { page ->
                            page.copy(
                                fitMode = if (!page.isBlank && normalizedBulkFit != null) normalizedBulkFit else page.fitMode,
                                isDoubleSpread = bulkDoubleSpread ?: page.isDoubleSpread
                            )
                        }
                    } else {
                        book.pages
                    }
                    book.copy(
                        formatKey = formatKey?.let { SketchbookFormat.fromKey(it).name } ?: book.formatKey,
                        paperColorHex = paperColorHex?.ifBlank { book.paperColorHex } ?: book.paperColorHex,
                        showPageNumbers = showPageNumbers ?: book.showPageNumbers,
                        coverColorHex = coverColorHex ?: book.coverColorHex,
                        pages = updatedPages,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun setCoverImageFromUri(id: String, uri: Uri): Result<Unit> = runCatching {
        loadIfNeeded()
        val pageId = "cover_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val ext = withContext(Dispatchers.IO) {
            ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
        }
        val outFile = File(booksDir, "$pageId.$ext")
        withContext(Dispatchers.IO) {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Could not copy cover image")
            }
        }
        mutex.withLock {
            val oldCover = _sketchbooks.value.firstOrNull { it.id == id }?.coverImagePath
            val next = _sketchbooks.value.map {
                if (it.id == id) {
                    it.copy(
                        coverImagePath = outFile.absolutePath,
                        coverTextCard = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldCover, next)
        }
    }

    suspend fun setBackCoverImageFromUri(id: String, uri: Uri): Result<Unit> = runCatching {
        loadIfNeeded()
        val pageId = "backcover_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val ext = withContext(Dispatchers.IO) {
            ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
        }
        val outFile = File(booksDir, "$pageId.$ext")
        withContext(Dispatchers.IO) {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Could not copy back cover image")
            }
        }
        mutex.withLock {
            val oldBack = _sketchbooks.value.firstOrNull { it.id == id }?.backCoverImagePath
            val next = _sketchbooks.value.map {
                if (it.id == id) {
                    it.copy(
                        backCoverImagePath = outFile.absolutePath,
                        backCoverTextCard = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldBack, next)
        }
    }

    suspend fun setCoverPage(sketchbookId: String, filePath: String?) {
        loadIfNeeded()
        mutex.withLock {
            val oldCover = _sketchbooks.value.firstOrNull { it.id == sketchbookId }?.coverImagePath
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    val matchingPageCard = if (filePath != null) {
                        book.pages.firstOrNull { it.filePath == filePath }?.textCard
                    } else null
                    book.copy(
                        coverImagePath = filePath,
                        coverTextCard = if (filePath == null) null else matchingPageCard,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            if (oldCover != filePath) cleanupUnusedFile(oldCover, next)
        }
    }

    suspend fun setBackCoverPage(sketchbookId: String, filePath: String?) {
        loadIfNeeded()
        mutex.withLock {
            val oldBack = _sketchbooks.value.firstOrNull { it.id == sketchbookId }?.backCoverImagePath
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    val matchingPageCard = if (filePath != null) {
                        book.pages.firstOrNull { it.filePath == filePath }?.textCard
                    } else null
                    book.copy(
                        backCoverImagePath = filePath,
                        backCoverTextCard = if (filePath == null) null else matchingPageCard,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            if (oldBack != filePath) cleanupUnusedFile(oldBack, next)
        }
    }

    suspend fun setCoverTextCard(
        sketchbookId: String,
        textCard: TextCardItem?,
        renderedSourcePath: String?
    ): Result<Unit> = runCatching {
        loadIfNeeded()
        val storedPath = copyRenderedFileIfNeeded(renderedSourcePath, prefix = "covtx")
        mutex.withLock {
            val oldCover = _sketchbooks.value.firstOrNull { it.id == sketchbookId }?.coverImagePath
            val next = _sketchbooks.value.map {
                if (it.id == sketchbookId) {
                    it.copy(
                        coverTextCard = textCard,
                        coverImagePath = if (textCard == null) null else (storedPath ?: it.coverImagePath),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldCover, next)
        }
    }

    suspend fun setBackCoverTextCard(
        sketchbookId: String,
        textCard: TextCardItem?,
        renderedSourcePath: String?
    ): Result<Unit> = runCatching {
        loadIfNeeded()
        val storedPath = copyRenderedFileIfNeeded(renderedSourcePath, prefix = "bcovtx")
        mutex.withLock {
            val oldBack = _sketchbooks.value.firstOrNull { it.id == sketchbookId }?.backCoverImagePath
            val next = _sketchbooks.value.map {
                if (it.id == sketchbookId) {
                    it.copy(
                        backCoverTextCard = textCard,
                        backCoverImagePath = if (textCard == null) null else (storedPath ?: it.backCoverImagePath),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else it
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldBack, next)
        }
    }

    suspend fun updateCoverFitMode(sketchbookId: String, isFrontCover: Boolean, fitMode: String) {
        loadIfNeeded()
        val normalized = SketchbookPageFit.fromKey(fitMode).name
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    if (isFrontCover) {
                        book.copy(coverFitMode = normalized, updatedAtMillis = System.currentTimeMillis())
                    } else {
                        book.copy(backCoverFitMode = normalized, updatedAtMillis = System.currentTimeMillis())
                    }
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun swapCovers(sketchbookId: String) {
        loadIfNeeded()
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        coverImagePath = book.backCoverImagePath,
                        backCoverImagePath = book.coverImagePath,
                        coverTextCard = book.backCoverTextCard,
                        backCoverTextCard = book.coverTextCard,
                        coverFitMode = book.backCoverFitMode,
                        backCoverFitMode = book.coverFitMode,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun deleteSketchbook(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val removed = _sketchbooks.value.firstOrNull { it.id == id } ?: return
            val remaining = cleanupSingletonStacks(_sketchbooks.value.filterNot { it.id == id })
            val nextActive = if (_activeSketchbookId.value == id) remaining.firstOrNull()?.id else _activeSketchbookId.value
            _sketchbooks.value = remaining
            _activeSketchbookId.value = nextActive
            writeIndex(remaining, nextActive)
            removed.coverImagePath?.let { cleanupUnusedFile(it, remaining) }
            removed.backCoverImagePath?.let { cleanupUnusedFile(it, remaining) }
            removed.pages.forEach { cleanupUnusedFile(it.filePath, remaining) }
        }
    }

    suspend fun reorderSketchbooks(orderedIds: List<String>) {
        loadIfNeeded()
        if (orderedIds.isEmpty()) return
        mutex.withLock {
            val current = _sketchbooks.value
            if (current.size <= 1) return
            val byId = current.associateBy { it.id }
            val orderedSet = orderedIds.toSet()
            val merged = orderedIds.mapNotNull { byId[it] } + current.filter { it.id !in orderedSet }
            if (merged.map { it.id } != current.map { it.id }) {
                _sketchbooks.value = merged
                writeIndex(merged, _activeSketchbookId.value)
            }
        }
    }

    suspend fun stackSketchbooks(
        sourceBookId: String,
        targetBookId: String,
        preferredTitle: String? = null
    ) {
        loadIfNeeded()
        if (sourceBookId == targetBookId) return
        mutex.withLock {
            val current = _sketchbooks.value
            val source = current.firstOrNull { it.id == sourceBookId } ?: return
            val target = current.firstOrNull { it.id == targetBookId } ?: return
            val resolvedStackId = target.stackId?.takeIf { it.isNotBlank() }
                ?: "stack_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val resolvedTitle = target.stackTitle?.takeIf { it.isNotBlank() }
                ?: preferredTitle?.trim()?.take(40)?.ifBlank { null }
                ?: target.title
            val now = System.currentTimeMillis()
            val updated = current.map { book ->
                when {
                    book.id == source.id -> book.copy(
                        stackId = resolvedStackId,
                        stackTitle = resolvedTitle,
                        updatedAtMillis = now
                    )
                    book.id == target.id || (!target.stackId.isNullOrBlank() && book.stackId == target.stackId) -> book.copy(
                        stackId = resolvedStackId,
                        stackTitle = resolvedTitle,
                        updatedAtMillis = now
                    )
                    else -> book
                }
            }
            val mutable = updated.toMutableList()
            val srcMoved = mutable.firstOrNull { it.id == sourceBookId }
            val tgtIdx = mutable.indexOfFirst { it.id == targetBookId }
            if (srcMoved != null && tgtIdx >= 0) {
                mutable.remove(srcMoved)
                val insertIdx = (mutable.indexOfFirst { it.id == targetBookId } + 1).coerceIn(0, mutable.size)
                mutable.add(insertIdx, srcMoved)
            }
            val cleaned = cleanupSingletonStacks(mutable)
            _sketchbooks.value = cleaned
            writeIndex(cleaned, _activeSketchbookId.value)
        }
    }

    suspend fun unstackBook(bookId: String) {
        loadIfNeeded()
        mutex.withLock {
            val now = System.currentTimeMillis()
            val next = cleanupSingletonStacks(
                _sketchbooks.value.map { book ->
                    if (book.id == bookId) book.copy(stackId = null, stackTitle = null, updatedAtMillis = now)
                    else book
                }
            )
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun renameStack(stackId: String, newTitle: String) {
        loadIfNeeded()
        val clean = newTitle.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val now = System.currentTimeMillis()
            val next = _sketchbooks.value.map { book ->
                if (book.stackId == stackId) book.copy(stackTitle = clean, updatedAtMillis = now) else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun disbandStack(stackId: String) {
        loadIfNeeded()
        mutex.withLock {
            val now = System.currentTimeMillis()
            val next = _sketchbooks.value.map { book ->
                if (book.stackId == stackId) book.copy(stackId = null, stackTitle = null, updatedAtMillis = now) else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    private fun cleanupSingletonStacks(books: List<SketchbookWorkspace>): List<SketchbookWorkspace> {
        val counts = HashMap<String, Int>()
        books.forEach { book ->
            val sid = book.stackId?.takeIf { it.isNotBlank() } ?: return@forEach
            counts[sid] = (counts[sid] ?: 0) + 1
        }
        return books.map { book ->
            val sid = book.stackId?.takeIf { it.isNotBlank() }
            if (sid == null || (counts[sid] ?: 0) <= 1) {
                if (book.stackId != null || book.stackTitle != null) book.copy(stackId = null, stackTitle = null) else book
            } else {
                book
            }
        }
    }

    suspend fun addPagesFromUris(sketchbookId: String, uris: List<Uri>): Result<Int> = runCatching {
        loadIfNeeded()
        if (uris.isEmpty()) return@runCatching 0
        val newPages = withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                val pageId = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
                val outFile = File(booksDir, "$pageId.$ext")
                try {
                    val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (copied && outFile.length() > 0L) {
                        SketchbookPage(
                            id = pageId,
                            filePath = outFile.absolutePath,
                            addedAtMillis = System.currentTimeMillis()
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
        if (newPages.isNotEmpty()) {
            mutex.withLock {
                val next = _sketchbooks.value.map { book ->
                    if (book.id == sketchbookId) {
                        val cover = if (book.coverImagePath == null && book.coverTextCard == null) {
                            newPages.first().filePath
                        } else book.coverImagePath
                        book.copy(
                            pages = book.pages + newPages,
                            coverImagePath = cover,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else book
                }
                _sketchbooks.value = next
                writeIndex(next, _activeSketchbookId.value)
            }
        }
        newPages.size
    }

    suspend fun addPagesFromFiles(sketchbookId: String, paths: List<String>): Result<Int> = runCatching {
        loadIfNeeded()
        if (paths.isEmpty()) return@runCatching 0
        val newPages = withContext(Dispatchers.IO) {
            paths.mapNotNull { sourcePath ->
                val src = File(sourcePath)
                if (!src.exists() || src.length() == 0L) return@mapNotNull null
                val pageId = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = if (sourcePath.lowercase().endsWith(".png")) "png" else "jpg"
                val outFile = File(booksDir, "$pageId.$ext")
                try {
                    src.copyTo(outFile, overwrite = true)
                    SketchbookPage(
                        id = pageId,
                        filePath = outFile.absolutePath,
                        addedAtMillis = System.currentTimeMillis()
                    )
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }
        if (newPages.isNotEmpty()) {
            mutex.withLock {
                val targetId = sketchbookId.ifBlank {
                    _sketchbooks.value.firstOrNull()?.id ?: ""
                }
                val next = if (targetId.isBlank()) {
                    val newBook = SketchbookWorkspace(
                        id = "skb_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                        title = "Sketchbook 1",
                        coverImagePath = newPages.first().filePath,
                        pages = newPages,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    _activeSketchbookId.value = newBook.id
                    listOf(newBook)
                } else {
                    _sketchbooks.value.map { book ->
                        if (book.id == targetId) {
                            val cover = if (book.coverImagePath == null && book.coverTextCard == null) {
                                newPages.first().filePath
                            } else book.coverImagePath
                            book.copy(
                                pages = book.pages + newPages,
                                coverImagePath = cover,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        } else book
                    }
                }
                _sketchbooks.value = next
                writeIndex(next, _activeSketchbookId.value)
            }
        }
        newPages.size
    }

    suspend fun addTextCardPage(
        sketchbookId: String,
        textCard: TextCardItem,
        renderedSourcePath: String,
        isDoubleSpread: Boolean = false
    ): Result<Unit> = runCatching {
        loadIfNeeded()
        val storedPath = copyRenderedFileIfNeeded(renderedSourcePath, prefix = "pgtx")
            ?: error("Could not copy rendered text card")
        val pageId = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val newPage = SketchbookPage(
            id = pageId,
            filePath = storedPath,
            caption = textCard.text.take(40),
            addedAtMillis = System.currentTimeMillis(),
            textCard = textCard,
            fitMode = SketchbookPageFit.FIT.name,
            isDoubleSpread = isDoubleSpread
        )
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        pages = book.pages + newPage,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun updateTextCardPage(
        sketchbookId: String,
        pageId: String,
        textCard: TextCardItem,
        renderedSourcePath: String
    ): Result<Unit> = runCatching {
        loadIfNeeded()
        val storedPath = copyRenderedFileIfNeeded(renderedSourcePath, prefix = "pgtx")
        mutex.withLock {
            var oldPath: String? = null
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        pages = book.pages.map { pg ->
                            if (pg.id == pageId) {
                                oldPath = pg.filePath
                                pg.copy(
                                    filePath = storedPath ?: pg.filePath,
                                    caption = textCard.text.take(40),
                                    textCard = textCard
                                )
                            } else pg
                        },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            if (oldPath != null && storedPath != null && oldPath != storedPath) {
                cleanupUnusedFile(oldPath, next)
            }
        }
    }

    suspend fun updatePageOptions(
        sketchbookId: String,
        pageId: String,
        fitMode: String? = null,
        isDoubleSpread: Boolean? = null
    ) {
        loadIfNeeded()
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        pages = book.pages.map { pg ->
                            if (pg.id == pageId) {
                                pg.copy(
                                    fitMode = fitMode?.let { SketchbookPageFit.fromKey(it).name } ?: pg.fitMode,
                                    isDoubleSpread = isDoubleSpread ?: pg.isDoubleSpread
                                )
                            } else pg
                        },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun addBlankPage(
        sketchbookId: String,
        insertAtIndex: Int? = null,
        isDoubleSpread: Boolean = false
    ): Result<SketchbookPage> = runCatching {
        loadIfNeeded()
        val pageId = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val blankPage = SketchbookPage(
            id = pageId,
            filePath = "",
            caption = "",
            addedAtMillis = System.currentTimeMillis(),
            textCard = null,
            fitMode = SketchbookPageFit.FIT.name,
            isDoubleSpread = isDoubleSpread
        )
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    val mutable = book.pages.toMutableList()
                    val targetIdx = insertAtIndex?.coerceIn(0, mutable.size) ?: mutable.size
                    mutable.add(targetIdx, blankPage)
                    book.copy(
                        pages = mutable,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
        blankPage
    }

    suspend fun clearPageToBlank(sketchbookId: String, pageId: String) {
        loadIfNeeded()
        mutex.withLock {
            var oldPath: String? = null
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        pages = book.pages.map { pg ->
                            if (pg.id == pageId) {
                                oldPath = pg.filePath
                                pg.copy(
                                    filePath = "",
                                    caption = "",
                                    textCard = null
                                )
                            } else pg
                        },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldPath, next)
        }
    }

    suspend fun setPageImageFromUri(sketchbookId: String, pageId: String, uri: Uri): Result<Unit> = runCatching {
        loadIfNeeded()
        val newFileId = "pg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val ext = withContext(Dispatchers.IO) {
            ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
        }
        val outFile = File(booksDir, "$newFileId.$ext")
        withContext(Dispatchers.IO) {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Could not copy page image")
            }
        }
        mutex.withLock {
            var oldPath: String? = null
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    book.copy(
                        pages = book.pages.map { pg ->
                            if (pg.id == pageId) {
                                oldPath = pg.filePath
                                pg.copy(
                                    filePath = outFile.absolutePath,
                                    caption = "",
                                    textCard = null
                                )
                            } else pg
                        },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(oldPath, next)
        }
    }

    suspend fun deletePage(sketchbookId: String, pageId: String) {
        loadIfNeeded()
        mutex.withLock {
            var removedPath: String? = null
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId) {
                    val target = book.pages.firstOrNull { it.id == pageId }
                    removedPath = target?.filePath?.takeIf { it.isNotBlank() }
                    val remaining = book.pages.filterNot { it.id == pageId }
                    val nextCover = if (removedPath != null && book.coverImagePath == removedPath && book.coverTextCard == null) {
                        remaining.firstOrNull { it.filePath.isNotBlank() }?.filePath
                    } else book.coverImagePath
                    val nextBack = if (removedPath != null && book.backCoverImagePath == removedPath && book.backCoverTextCard == null) {
                        null
                    } else book.backCoverImagePath
                    book.copy(
                        pages = remaining,
                        coverImagePath = nextCover,
                        backCoverImagePath = nextBack,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
            cleanupUnusedFile(removedPath, next)
        }
    }

    suspend fun reorderPages(sketchbookId: String, fromIndex: Int, toIndex: Int) {
        loadIfNeeded()
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId && fromIndex in book.pages.indices && toIndex in book.pages.indices && fromIndex != toIndex) {
                    val mutable = book.pages.toMutableList()
                    val moved = mutable.removeAt(fromIndex)
                    mutable.add(toIndex, moved)
                    book.copy(pages = mutable, updatedAtMillis = System.currentTimeMillis())
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    suspend fun reorderPagesById(sketchbookId: String, orderedPageIds: List<String>) {
        loadIfNeeded()
        if (orderedPageIds.isEmpty()) return
        mutex.withLock {
            val next = _sketchbooks.value.map { book ->
                if (book.id == sketchbookId && book.pages.size > 1) {
                    val byId = book.pages.associateBy { it.id }
                    val reordered = orderedPageIds.mapNotNull { byId[it] }
                    val leftovers = book.pages.filter { it.id !in orderedPageIds.toSet() }
                    val merged = reordered + leftovers
                    if (merged.map { it.id } != book.pages.map { it.id }) {
                        book.copy(pages = merged, updatedAtMillis = System.currentTimeMillis())
                    } else book
                } else book
            }
            _sketchbooks.value = next
            writeIndex(next, _activeSketchbookId.value)
        }
    }

    private suspend fun copyRenderedFileIfNeeded(sourcePath: String?, prefix: String): String? {
        if (sourcePath.isNullOrBlank()) return null
        val src = File(sourcePath)
        if (!src.exists() || src.length() == 0L) return null
        val outFile = File(booksDir, "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}.png")
        return withContext(Dispatchers.IO) {
            runCatching {
                src.copyTo(outFile, overwrite = true)
                outFile.absolutePath
            }.getOrNull()
        }
    }

    private suspend fun cleanupUnusedFile(path: String?, books: List<SketchbookWorkspace>) {
        if (path.isNullOrBlank()) return
        val stillUsed = books.any { b ->
            b.coverImagePath == path || b.backCoverImagePath == path || b.pages.any { it.filePath == path }
        }
        if (!stillUsed) {
            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
        }
    }

    private suspend fun readIndex(): Pair<List<SketchbookWorkspace>, String?> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) {
            val starter = SketchbookWorkspace(
                id = "skb_default",
                title = "Sketchbook",
                coverColorHex = "#272D38",
                updatedAtMillis = System.currentTimeMillis()
            )
            return@withContext listOf(starter) to starter.id
        }
        return@withContext runCatching {
            val root = JSONObject(indexFile.readText())
            val activeId = root.optString("activeSketchbookId", "").takeIf { it.isNotBlank() }
            val arr = root.optJSONArray("sketchbooks") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pagesArr = obj.optJSONArray("pages") ?: JSONArray()
                    val pages = buildList {
                        for (p in 0 until pagesArr.length()) {
                            val po = pagesArr.optJSONObject(p) ?: continue
                            val path = po.optString("filePath")
                            val txCard = po.optJSONObject("textCard")?.let { TextCardJsonCodec.parseCard(it) }
                            val fileExists = path.isNotBlank() && File(path).exists()
                            val isBlank = po.optBoolean("isBlank", false) || (path.isBlank() && txCard == null)
                            if (fileExists || txCard != null || isBlank) {
                                add(
                                    SketchbookPage(
                                        id = po.optString("id").ifBlank { "pg_$p" },
                                        filePath = if (fileExists) path else "",
                                        caption = po.optString("caption", ""),
                                        addedAtMillis = po.optLong("addedAtMillis", 0L),
                                        textCard = txCard,
                                        fitMode = SketchbookPageFit.fromKey(po.optString("fitMode", SketchbookPageFit.FIT.name)).name,
                                        isDoubleSpread = po.optBoolean("isDoubleSpread", false)
                                    )
                                )
                            }
                        }
                    }
                    val coverPath = obj.optString("coverImagePath", "").takeIf {
                        it.isNotBlank() && File(it).exists()
                    }
                    val backCoverPath = obj.optString("backCoverImagePath", "").takeIf {
                        it.isNotBlank() && File(it).exists()
                    }
                    val coverTxCard = obj.optJSONObject("coverTextCard")?.let { TextCardJsonCodec.parseCard(it) }
                    val backCoverTxCard = obj.optJSONObject("backCoverTextCard")?.let { TextCardJsonCodec.parseCard(it) }
                    add(
                        SketchbookWorkspace(
                            id = obj.optString("id").ifBlank { "skb_$i" },
                            title = obj.optString("title", "Sketchbook").ifBlank { "Sketchbook" },
                            coverColorHex = obj.optString("coverColorHex", "#272D38"),
                            coverImagePath = coverPath,
                            pages = pages,
                            updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                            formatKey = SketchbookFormat.fromKey(obj.optString("formatKey", SketchbookFormat.PORTRAIT_3_4.name)).name,
                            paperColorHex = obj.optString("paperColorHex", "#F6F2E9").ifBlank { "#F6F2E9" },
                            showPageNumbers = obj.optBoolean("showPageNumbers", true),
                            backCoverImagePath = backCoverPath,
                            coverTextCard = coverTxCard,
                            backCoverTextCard = backCoverTxCard,
                            coverFitMode = SketchbookPageFit.fromKey(
                                obj.optString("coverFitMode", SketchbookPageFit.FILL.name)
                            ).name,
                            backCoverFitMode = SketchbookPageFit.fromKey(
                                obj.optString("backCoverFitMode", SketchbookPageFit.FILL.name)
                            ).name,
                            stackId = obj.optString("stackId", "").takeIf { it.isNotBlank() },
                            stackTitle = obj.optString("stackTitle", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            if (list.isEmpty()) {
                val starter = SketchbookWorkspace(
                    id = "skb_default",
                    title = "Sketchbook",
                    coverColorHex = "#272D38",
                    updatedAtMillis = System.currentTimeMillis()
                )
                listOf(starter) to starter.id
            } else {
                val resolvedActive = if (activeId != null && list.any { it.id == activeId }) activeId else list.first().id
                list to resolvedActive
            }
        }.getOrElse {
            val starter = SketchbookWorkspace(
                id = "skb_default",
                title = "Sketchbook",
                coverColorHex = "#272D38",
                updatedAtMillis = System.currentTimeMillis()
            )
            listOf(starter) to starter.id
        }
    }

    private suspend fun writeIndex(books: List<SketchbookWorkspace>, activeId: String?) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        books.forEach { book ->
            val pagesArr = JSONArray()
            book.pages.forEach { pg ->
                pagesArr.put(
                    JSONObject().apply {
                        put("id", pg.id)
                        put("filePath", pg.filePath)
                        put("caption", pg.caption)
                        put("addedAtMillis", pg.addedAtMillis)
                        put("fitMode", pg.fitMode)
                        put("isDoubleSpread", pg.isDoubleSpread)
                        put("isBlank", pg.isBlank)
                        pg.textCard?.let { put("textCard", TextCardJsonCodec.serializeCard(it)) }
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", book.id)
                    put("title", book.title)
                    put("coverColorHex", book.coverColorHex)
                    book.coverImagePath?.let { put("coverImagePath", it) }
                    book.backCoverImagePath?.let { put("backCoverImagePath", it) }
                    book.coverTextCard?.let { put("coverTextCard", TextCardJsonCodec.serializeCard(it)) }
                    book.backCoverTextCard?.let { put("backCoverTextCard", TextCardJsonCodec.serializeCard(it)) }
                    put("coverFitMode", book.coverFitMode)
                    put("backCoverFitMode", book.backCoverFitMode)
                    put("formatKey", book.formatKey)
                    put("paperColorHex", book.paperColorHex)
                    put("showPageNumbers", book.showPageNumbers)
                    put("pages", pagesArr)
                    put("updatedAtMillis", book.updatedAtMillis)
                    book.stackId?.takeIf { it.isNotBlank() }?.let { put("stackId", it) }
                    book.stackTitle?.takeIf { it.isNotBlank() }?.let { put("stackTitle", it) }
                }
            )
        }
        val root = JSONObject().apply {
            activeId?.let { put("activeSketchbookId", it) }
            put("sketchbooks", arr)
        }
        val tmp = File(indexFile.parentFile, "${indexFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(indexFile)) {
            tmp.copyTo(indexFile, overwrite = true)
            tmp.delete()
        }
    }
}

