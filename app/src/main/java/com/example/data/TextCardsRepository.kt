package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.ImportedFontItem
import com.example.model.PatternStyleMode
import com.example.model.ShapeFillMode
import com.example.model.StudioFontOption
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextCardTextLayer
import com.example.model.TextLibraryWorkspace
import com.example.model.TextPositionMode
import com.example.model.isValidPixelGridCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream

class TextCardsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val legacyIndexFile = File(appContext.filesDir, "wiggle_text_cards.json")
    private val legacyCollageFile = File(appContext.filesDir, "wiggle_text_collage.json")
    private val legacyPresentationFile = File(appContext.filesDir, "wiggle_presentation_slides.json")
    private val librariesFile = File(appContext.filesDir, "wiggle_text_libraries.json")
    private val fontsDir = File(appContext.filesDir, "custom_fonts").apply { mkdirs() }
    private val bgDir = File(appContext.filesDir, "text_card_bgs").apply { mkdirs() }
    private val fontsIndexFile = File(appContext.filesDir, "wiggle_custom_fonts.json")
    private val mutex = Mutex()

    private val _libraries = MutableStateFlow<List<TextLibraryWorkspace>>(emptyList())
    val libraries: Flow<List<TextLibraryWorkspace>> = _libraries.asStateFlow()

    private val _activeLibraryId = MutableStateFlow(DEFAULT_LIBRARY_ID)
    val activeLibraryId: Flow<String> = _activeLibraryId.asStateFlow()

    val cards: Flow<List<TextCardItem>> = combine(_libraries, _activeLibraryId) { list, activeId ->
        (list.firstOrNull { it.id == activeId } ?: list.firstOrNull())?.cards.orEmpty()
    }

    val presentationSlides: Flow<List<TextCardItem>> = combine(_libraries, _activeLibraryId) { list, activeId ->
        (list.firstOrNull { it.id == activeId } ?: list.firstOrNull())?.presentationSlides.orEmpty()
    }

    val collageCardIds: Flow<List<String>> = combine(_libraries, _activeLibraryId) { list, activeId ->
        (list.firstOrNull { it.id == activeId } ?: list.firstOrNull())?.collageCardIds.orEmpty()
    }

    private val _importedFonts = MutableStateFlow<List<ImportedFontItem>>(emptyList())
    val importedFonts: Flow<List<ImportedFontItem>> = _importedFonts.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (loadedLibs, selectedId) = readLibrariesOrMigrate()
            _libraries.value = loadedLibs
            _activeLibraryId.value = selectedId
            _importedFonts.value = readImportedFonts()
            loaded = true
        }
    }

    suspend fun reloadFromDisk() {
        mutex.withLock {
            val (loadedLibs, selectedId) = readLibrariesOrMigrate()
            _libraries.value = loadedLibs
            _activeLibraryId.value = selectedId
            _importedFonts.value = readImportedFonts()
            loaded = true
        }
    }

    suspend fun selectLibrary(libraryId: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_libraries.value.any { it.id == libraryId }) {
                _activeLibraryId.value = libraryId
                writeLibraries(_libraries.value, libraryId)
            }
        }
    }

    suspend fun createLibrary(name: String): String {
        loadIfNeeded()
        val cleanName = name.trim().take(40).ifEmpty { "Texto ${_libraries.value.size + 1}" }
        val newId = "txtlib_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val workspace = TextLibraryWorkspace(
            id = newId,
            name = cleanName,
            updatedAtMillis = System.currentTimeMillis(),
            cards = emptyList(),
            presentationSlides = emptyList(),
            collageCardIds = emptyList()
        )
        mutex.withLock {
            val updated = listOf(workspace) + _libraries.value
            _libraries.value = updated
            _activeLibraryId.value = newId
            writeLibraries(updated, newId)
        }
        return newId
    }

    suspend fun renameLibrary(libraryId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val updated = _libraries.value.map {
                if (it.id == libraryId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _libraries.value = updated
            writeLibraries(updated, _activeLibraryId.value)
        }
    }

    suspend fun duplicateLibrary(libraryId: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val src = _libraries.value.firstOrNull { it.id == libraryId } ?: return null
            val now = System.currentTimeMillis()
            val newLibId = "txtlib_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val cardIdMap = HashMap<String, String>(src.cards.size)
            val clonedCards = src.cards.map { c ->
                val cid = "txt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                cardIdMap[c.id] = cid
                c.copy(id = cid, updatedAtMillis = now)
            }
            val clonedSlides = src.presentationSlides.map { s ->
                s.copy(id = "sld_${UUID.randomUUID().toString().replace("-", "").take(10)}", updatedAtMillis = now)
            }
            val clonedCollage = src.collageCardIds.mapNotNull { cardIdMap[it] }
            val copy = TextLibraryWorkspace(
                id = newLibId,
                name = "${src.name} (2)".take(40),
                updatedAtMillis = now,
                cards = clonedCards,
                presentationSlides = clonedSlides,
                collageCardIds = clonedCollage
            )
            val idx = _libraries.value.indexOfFirst { it.id == libraryId }
            val mutable = _libraries.value.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            _libraries.value = mutable
            _activeLibraryId.value = newLibId
            writeLibraries(mutable, newLibId)
            createdId = newLibId
        }
        return createdId
    }

    suspend fun deleteLibrary(libraryId: String) {
        loadIfNeeded()
        mutex.withLock {
            val remaining = _libraries.value.filterNot { it.id == libraryId }
            val nextLibs = if (remaining.isEmpty()) {
                listOf(
                    TextLibraryWorkspace(
                        id = DEFAULT_LIBRARY_ID,
                        name = "Principal",
                        updatedAtMillis = System.currentTimeMillis(),
                        cards = starterCards(),
                        presentationSlides = starterSlides(),
                        collageCardIds = starterCards().take(4).map { it.id }
                    )
                )
            } else {
                remaining
            }
            val nextActive = if (_activeLibraryId.value == libraryId) nextLibs.first().id else _activeLibraryId.value
            _libraries.value = nextLibs
            _activeLibraryId.value = nextActive
            writeLibraries(nextLibs, nextActive)
        }
    }

    suspend fun createCard(draft: TextCardItem): String {
        loadIfNeeded()
        val id = "txt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val card = sanitizeCard(
            draft.copy(
                id = id,
                aspectRatio = draft.aspectRatio.coerceIn(0.45f, 2.2f),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                val updatedCards = listOf(card) + lib.cards
                val nextCollage = if (lib.collageCardIds.size < 4) lib.collageCardIds + id else lib.collageCardIds
                lib.copy(
                    cards = updatedCards,
                    collageCardIds = nextCollage,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
        return id
    }

    suspend fun updateCard(card: TextCardItem) {
        loadIfNeeded()
        val sanitized = sanitizeCard(
            card.copy(
                aspectRatio = card.aspectRatio.coerceIn(0.45f, 2.2f),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    cards = lib.cards.map { if (it.id == card.id) sanitized else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun duplicateCard(id: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val cur = currentLibrary()
            val source = cur.cards.firstOrNull { it.id == id } ?: return null
            val newId = "txt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val copy = source.copy(
                id = newId,
                updatedAtMillis = System.currentTimeMillis()
            )
            val idx = cur.cards.indexOfFirst { it.id == id }
            val mutable = cur.cards.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            updateActiveLibraryLocked { lib ->
                lib.copy(cards = mutable, updatedAtMillis = System.currentTimeMillis())
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
            createdId = newId
        }
        return createdId
    }

    suspend fun deleteCard(id: String) {
        loadIfNeeded()
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    cards = lib.cards.filterNot { it.id == id },
                    collageCardIds = lib.collageCardIds.filterNot { it == id },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun reorderCards(orderedIds: List<String>) {
        loadIfNeeded()
        if (orderedIds.isEmpty()) return
        mutex.withLock {
            val cur = currentLibrary()
            val currentMap = cur.cards.associateBy { it.id }
            val reordered = buildList {
                orderedIds.forEach { id -> currentMap[id]?.let { add(it) } }
                val seen = orderedIds.toSet()
                cur.cards.forEach { if (it.id !in seen) add(it) }
            }
            if (reordered.map { it.id } != cur.cards.map { it.id }) {
                updateActiveLibraryLocked { lib ->
                    lib.copy(cards = reordered, updatedAtMillis = System.currentTimeMillis())
                }
                writeLibraries(_libraries.value, _activeLibraryId.value)
            }
        }
    }

    suspend fun createPresentationSlide(draft: TextCardItem): String {
        loadIfNeeded()
        val id = "sld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val slide = sanitizeCard(draft.copy(id = id, aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    presentationSlides = lib.presentationSlides + slide,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
        return id
    }

    suspend fun updatePresentationSlide(slide: TextCardItem) {
        loadIfNeeded()
        val sanitized = sanitizeCard(slide.copy(aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    presentationSlides = lib.presentationSlides.map { if (it.id == slide.id) sanitized else it },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun duplicatePresentationSlide(id: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val cur = currentLibrary()
            val source = cur.presentationSlides.firstOrNull { it.id == id } ?: return null
            val newId = "sld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val copy = source.copy(id = newId, aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis())
            val idx = cur.presentationSlides.indexOfFirst { it.id == id }
            val mutable = cur.presentationSlides.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            updateActiveLibraryLocked { lib ->
                lib.copy(presentationSlides = mutable, updatedAtMillis = System.currentTimeMillis())
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
            createdId = newId
        }
        return createdId
    }

    suspend fun deletePresentationSlide(id: String) {
        loadIfNeeded()
        mutex.withLock {
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    presentationSlides = lib.presentationSlides.filterNot { it.id == id },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun movePresentationSlide(id: String, delta: Int) {
        loadIfNeeded()
        mutex.withLock {
            val cur = currentLibrary()
            val list = cur.presentationSlides.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (targetIdx == idx) return
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            updateActiveLibraryLocked { lib ->
                lib.copy(presentationSlides = list, updatedAtMillis = System.currentTimeMillis())
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun applySharedText(cardIds: Set<String>, sharedText: String) {
        loadIfNeeded()
        val clean = sharedText.trim().take(280)
        if (clean.isEmpty() || cardIds.isEmpty()) return
        mutex.withLock {
            val now = System.currentTimeMillis()
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    cards = lib.cards.map { card ->
                        if (card.id in cardIds) {
                            card.copy(
                                text = clean,
                                perCharScales = emptyList(),
                                perCharColors = emptyList(),
                                perCharBold = emptyList(),
                                perCharItalic = emptyList(),
                                perCharUnderlined = emptyList(),
                                perCharFontKeys = emptyList(),
                                updatedAtMillis = now
                            )
                        } else {
                            card
                        }
                    },
                    updatedAtMillis = now
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun adjustCollageSizes(
        cardIds: Set<String>,
        textDeltaSp: Float = 0f,
        shapeScaleDelta: Float = 0f
    ) {
        loadIfNeeded()
        if (cardIds.isEmpty()) return
        mutex.withLock {
            val now = System.currentTimeMillis()
            updateActiveLibraryLocked { lib ->
                lib.copy(
                    cards = lib.cards.map { card ->
                        if (card.id in cardIds) {
                            val nextFont = (card.fontSizeSp + textDeltaSp).coerceIn(8f, 200f)
                            val nextShapeScale = (card.shapeScale + shapeScaleDelta).coerceIn(0.10f, 2.20f)
                            val nextLayers = card.shapeLayers.map { layer ->
                                layer.copy(scale = (layer.scale + shapeScaleDelta).coerceIn(0.10f, 2.20f))
                            }
                            card.copy(
                                fontSizeSp = nextFont,
                                shapeScale = nextShapeScale,
                                shapeLayers = nextLayers,
                                updatedAtMillis = now
                            )
                        } else {
                            card
                        }
                    },
                    updatedAtMillis = now
                )
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun toggleCardInCollage(cardId: String) {
        loadIfNeeded()
        mutex.withLock {
            val cur = currentLibrary()
            if (cur.cards.none { it.id == cardId }) return
            val current = cur.collageCardIds
            val next = if (cardId in current) {
                current - cardId
            } else if (current.size < 4) {
                current + cardId
            } else {
                current.drop(1) + cardId
            }
            updateActiveLibraryLocked { lib ->
                lib.copy(collageCardIds = next, updatedAtMillis = System.currentTimeMillis())
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun setCollageSlotCard(slotIndex: Int, cardId: String) {
        loadIfNeeded()
        if (slotIndex !in 0..3) return
        mutex.withLock {
            val cur = currentLibrary()
            if (cur.cards.none { it.id == cardId }) return
            val mutable = cur.collageCardIds.filterNot { it == cardId }.toMutableList()
            val safeIndex = slotIndex.coerceIn(0, mutable.size)
            mutable.add(safeIndex, cardId)
            val next = mutable.take(4)
            updateActiveLibraryLocked { lib ->
                lib.copy(collageCardIds = next, updatedAtMillis = System.currentTimeMillis())
            }
            writeLibraries(_libraries.value, _activeLibraryId.value)
        }
    }

    suspend fun importCardBackgroundFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "tbg_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
            val outFile = File(bgDir, fileName)
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Empty background image")
            }
            outFile.absolutePath
        }
    }

    suspend fun importBackgroundFromFile(sourcePath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val srcFile = File(sourcePath)
            require(srcFile.exists() && srcFile.length() > 0L) { "Missing source image" }
            val ext = if (sourcePath.lowercase().endsWith(".png")) "png" else "jpg"
            val fileName = "tbg_${UUID.randomUUID().toString().replace("-", "").take(12)}.$ext"
            val outFile = File(bgDir, fileName)
            srcFile.copyTo(outFile, overwrite = true)
            outFile.absolutePath
        }
    }

    suspend fun importFontFromUri(uri: Uri): Result<ImportedFontItem> = runCatching {
        loadIfNeeded()
        val fontId = "fnt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val rawName = resolveDisplayName(uri) ?: "Fuente"
        val lower = rawName.lowercase()
        var ext = if (lower.endsWith(".otf")) "otf" else "ttf"
        var resolvedBaseName = rawName.substringBeforeLast(".")

        var outFile = File(fontsDir, "$fontId.$ext")
        withContext(Dispatchers.IO) {
            val tempFile = File(fontsDir, "${fontId}_tmp.bin")
            try {
                val maxDownloadBytes = 32L * 1024L * 1024L
                var totalRead = 0L
                val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalRead += read
                            if (totalRead > maxDownloadBytes) {
                                throw IllegalArgumentException("El archivo de fuente supera el tamaño máximo permitido.")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                    true
                } ?: false
                if (!copied || tempFile.length() < 128L) {
                    throw IllegalArgumentException("El archivo seleccionado está vacío o no es una fuente válida.")
                }

                val magic = tempFile.inputStream().use { ins -> ByteArray(4).also { ins.read(it) } }
                val isZip = lower.endsWith(".zip") ||
                    (magic[0].toInt() == 0x50 && magic[1].toInt() == 0x4B && magic[2].toInt() == 0x03 && magic[3].toInt() == 0x04)

                if (isZip) {
                    val extracted = extractBestFontFromZip(tempFile)
                        ?: throw IllegalArgumentException("El archivo .zip no contiene ninguna fuente .ttf o .otf válida.")
                    ext = extracted.ext
                    resolvedBaseName = extracted.baseName.ifBlank { resolvedBaseName }
                    outFile = File(fontsDir, "$fontId.$ext")
                    outFile.writeBytes(extracted.bytes)
                } else {
                    if (tempFile.length() < 256L) {
                        throw IllegalArgumentException("El archivo seleccionado está vacío o no es una fuente válida.")
                    }
                    tempFile.copyTo(outFile, overwrite = true)
                }

                try {
                    val header = outFile.inputStream().use { ins ->
                        ByteArray(4).also { buf -> ins.read(buf) }
                    }
                    val isSfnt = isValidSfntHeader(header)
                    val tf = Typeface.createFromFile(outFile)
                    if (!isSfnt && (tf == null || tf == Typeface.DEFAULT)) {
                        outFile.delete()
                        throw IllegalArgumentException("Selecciona un archivo de fuente .ttf, .otf o .zip válido.")
                    }
                } catch (e: IllegalArgumentException) {
                    outFile.delete()
                    throw e
                } catch (_: Exception) {
                    outFile.delete()
                    throw IllegalArgumentException("No se pudo leer la fuente (.ttf / .otf / .zip).")
                }
            } finally {
                tempFile.delete()
            }
        }

        val cleanDisplayName = resolvedBaseName
            .replace(Regex("(?i)[- _]?(variablefont.*|regular|static)$"), "")
            .replace("_", " ")
            .replace("-", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(30)
            .ifEmpty { "Fuente $fontId" }

        val item = ImportedFontItem(
            id = fontId,
            displayName = cleanDisplayName,
            filePath = outFile.absolutePath
        )
        mutex.withLock {
            val updated = listOf(item) + _importedFonts.value
            _importedFonts.value = updated
            writeImportedFonts(updated)
        }
        item
    }

    private data class ExtractedZipFont(
        val baseName: String,
        val ext: String,
        val bytes: ByteArray,
        val score: Int
    )

    private fun isValidSfntHeader(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val tag = String(header, 0, 4, Charsets.US_ASCII)
        return (header[0].toInt() == 0 && header[1].toInt() == 1 && header[2].toInt() == 0 && header[3].toInt() == 0) ||
            tag == "OTTO" || tag == "true" || tag == "ttcf"
    }

    private fun extractBestFontFromZip(zipFile: File): ExtractedZipFont? {
        val maxEntries = 100
        val maxEntryBytes = 24 * 1024 * 1024
        var best: ExtractedZipFont? = null
        var entriesSeen = 0
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            while (entriesSeen < maxEntries) {
                val entry = zis.nextEntry ?: break
                entriesSeen++
                if (entry.isDirectory) continue
                val rawEntryName = entry.name.replace('\\', '/')
                if (rawEntryName.startsWith("__MACOSX/") || rawEntryName.contains("/__MACOSX/")) continue
                val fileName = rawEntryName.substringAfterLast('/')
                if (fileName.startsWith(".")) continue
                val lowerName = fileName.lowercase()
                val entryExt = when {
                    lowerName.endsWith(".ttf") -> "ttf"
                    lowerName.endsWith(".otf") -> "otf"
                    else -> continue
                }
                val score = buildZipFontScore(lowerName, rawEntryName.lowercase())
                if (best != null && score <= best!!.score) continue

                val baos = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var readTotal = 0
                var oversized = false
                while (true) {
                    val r = zis.read(buf)
                    if (r <= 0) break
                    readTotal += r
                    if (readTotal > maxEntryBytes) {
                        oversized = true
                        break
                    }
                    baos.write(buf, 0, r)
                }
                if (oversized || readTotal < 256) continue
                val bytes = baos.toByteArray()
                if (!isValidSfntHeader(bytes)) continue
                best = ExtractedZipFont(
                    baseName = fileName.substringBeforeLast('.'),
                    ext = entryExt,
                    bytes = bytes,
                    score = score
                )
            }
        }
        return best
    }

    private fun buildZipFontScore(lowerFileName: String, lowerPath: String): Int {
        var score = 100
        if ("italic" in lowerFileName) score -= 40
        if ("regular" in lowerFileName) score += 35
        if ("variablefont" in lowerFileName && "italic" !in lowerFileName) score += 25
        if ("medium" in lowerFileName) score += 10
        if ("thin" in lowerFileName || "extralight" in lowerFileName || "black" in lowerFileName) score -= 15
        if (!lowerPath.contains("/static/")) score += 5
        if (lowerFileName.endsWith(".ttf")) score += 3
        return score
    }

    suspend fun importGoogleFont(familyName: String): Result<ImportedFontItem> = runCatching {
        loadIfNeeded()
        val fullFamily = familyName.trim().take(80)
        val displayName = fullFamily.take(48)
        val existing = _importedFonts.value.firstOrNull {
            (it.displayName.equals(displayName, ignoreCase = true) ||
                it.displayName.equals(fullFamily, ignoreCase = true)) &&
                File(it.filePath).exists()
        }
        if (existing != null) return@runCatching existing

        val fontId = "gf_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val outFile = File(fontsDir, "$fontId.ttf")
        val downloaded = GoogleFontsImporter.downloadFontTtf(fullFamily, outFile)
        if (downloaded.isFailure) {
            throw downloaded.exceptionOrNull() ?: IllegalStateException("Google Fonts download failed")
        }

        val item = ImportedFontItem(
            id = fontId,
            displayName = displayName,
            filePath = outFile.absolutePath
        )
        mutex.withLock {
            val updated = listOf(item) + _importedFonts.value
            _importedFonts.value = updated
            writeImportedFonts(updated)
        }
        item
    }

    suspend fun deleteImportedFont(fontId: String) {
        loadIfNeeded()
        mutex.withLock {
            val target = _importedFonts.value.firstOrNull { it.id == fontId }
            val updated = _importedFonts.value.filterNot { it.id == fontId }
            _importedFonts.value = updated
            writeImportedFonts(updated)
            if (target != null) {
                withContext(Dispatchers.IO) { runCatching { File(target.filePath).delete() } }
            }
            val customKey = "${ImportedFontItem.CUSTOM_FONT_PREFIX}$fontId"
            var changed = false
            val updatedLibs = _libraries.value.map { lib ->
                val newCards = lib.cards.map { c ->
                    if (c.fontKey == customKey || customKey in c.perCharFontKeys || c.extraTextLayers.any { it.fontKey == customKey }) {
                        changed = true
                        c.copy(
                            fontKey = if (c.fontKey == customKey) StudioFontOption.GABARITO.name else c.fontKey,
                            perCharFontKeys = c.perCharFontKeys.map { fk -> if (fk == customKey) "" else fk },
                            extraTextLayers = c.extraTextLayers.map { l ->
                                if (l.fontKey == customKey) l.copy(fontKey = StudioFontOption.GABARITO.name) else l
                            }
                        )
                    } else c
                }
                val newSlides = lib.presentationSlides.map { c ->
                    if (c.fontKey == customKey || customKey in c.perCharFontKeys || c.extraTextLayers.any { it.fontKey == customKey }) {
                        changed = true
                        c.copy(
                            fontKey = if (c.fontKey == customKey) StudioFontOption.GABARITO.name else c.fontKey,
                            perCharFontKeys = c.perCharFontKeys.map { fk -> if (fk == customKey) "" else fk },
                            extraTextLayers = c.extraTextLayers.map { l ->
                                if (l.fontKey == customKey) l.copy(fontKey = StudioFontOption.GABARITO.name) else l
                            }
                        )
                    } else c
                }
                lib.copy(cards = newCards, presentationSlides = newSlides)
            }
            if (changed) {
                _libraries.value = updatedLibs
                writeLibraries(updatedLibs, _activeLibraryId.value)
            }
        }
    }

    private fun currentLibrary(): TextLibraryWorkspace {
        val activeId = _activeLibraryId.value
        return _libraries.value.firstOrNull { it.id == activeId }
            ?: _libraries.value.firstOrNull()
            ?: TextLibraryWorkspace(DEFAULT_LIBRARY_ID, "Principal", System.currentTimeMillis())
    }

    private fun updateActiveLibraryLocked(transform: (TextLibraryWorkspace) -> TextLibraryWorkspace) {
        val activeId = _activeLibraryId.value
        _libraries.value = _libraries.value.map { if (it.id == activeId) transform(it) else it }
    }

    private fun normalizeAngle(deg: Float): Float = ((deg % 360f) + 360f) % 360f

    private fun sanitizeShapeLayer(layer: TextCardShapeLayer): TextCardShapeLayer = layer.copy(
        id = layer.id.ifBlank { "shp_${UUID.randomUUID().toString().replace("-", "").take(6)}" },
        shapeType = TextCardShapeType.fromKey(layer.shapeType).name,
        fillMode = ShapeFillMode.fromKey(layer.fillMode).name,
        gradientHex = layer.gradientHex?.takeIf { it.isNotBlank() },
        gradientAngleDeg = normalizeAngle(layer.gradientAngleDeg),
        alpha = layer.alpha.coerceIn(0.05f, 1f),
        scale = layer.scale.coerceIn(0.10f, 2.20f),
        scaleX = layer.scaleX.coerceIn(0.20f, 2.50f),
        scaleY = layer.scaleY.coerceIn(0.20f, 2.50f),
        rotationDeg = layer.rotationDeg.coerceIn(-180f, 180f),
        strokeDp = layer.strokeDp.coerceIn(0.5f, 36f),
        cornerPct = layer.cornerPct.coerceIn(0f, 1f),
        sides = layer.sides.coerceIn(3, 24),
        offsetX = layer.offsetX.coerceIn(-0.75f, 0.75f),
        offsetY = layer.offsetY.coerceIn(-0.75f, 0.75f),
        zOrder = layer.zOrder.coerceIn(-100, 100),
        patternEnabled = layer.patternEnabled,
        patternCols = layer.patternCols.coerceIn(2, 6),
        patternRows = layer.patternRows.coerceIn(2, 6),
        patternStagger = layer.patternStagger,
        patternMode = PatternStyleMode.fromKey(layer.patternMode, layer.patternStagger).name,
        extraShapeTypes = layer.extraShapeTypes
            .map { TextCardShapeType.fromKey(it).name }
            .distinct()
            .filter { it != TextCardShapeType.NONE.name && it != TextCardShapeType.fromKey(layer.shapeType).name }
    )

    private fun sanitizeExtraTextLayer(layer: TextCardTextLayer): TextCardTextLayer = layer.copy(
        id = layer.id.ifBlank { "tl_${UUID.randomUUID().toString().replace("-", "").take(6)}" },
        text = layer.text.take(280),
        fontSizeSp = layer.fontSizeSp.coerceIn(8f, 200f),
        gradientHex = layer.gradientHex?.takeIf { it.isNotBlank() },
        gradientAngleDeg = normalizeAngle(layer.gradientAngleDeg),
        letterSpacingSp = layer.letterSpacingSp.coerceIn(-4f, 32f),
        lineHeightMultiplier = layer.lineHeightMultiplier.coerceIn(0.6f, 3.0f),
        alpha = layer.alpha.coerceIn(0.05f, 1f),
        rotationDeg = layer.rotationDeg.coerceIn(-180f, 180f),
        offsetX = layer.offsetX.coerceIn(-0.75f, 0.75f),
        offsetY = layer.offsetY.coerceIn(-0.75f, 0.75f),
        zOrder = layer.zOrder.coerceIn(-100, 100),
        textInShapeLayerId = layer.textInShapeLayerId?.takeIf { it.isNotBlank() },
        circleRadiusPct = layer.circleRadiusPct.coerceIn(0.20f, 0.96f),
        circleStartDeg = layer.circleStartDeg.coerceIn(-180f, 180f),
        patternEnabled = layer.patternEnabled,
        patternCols = layer.patternCols.coerceIn(2, 6),
        patternRows = layer.patternRows.coerceIn(2, 6),
        patternStagger = layer.patternStagger
    )

    private fun sanitizeCard(card: TextCardItem): TextCardItem {
        val cleanedLayers = card.shapeLayers.map { sanitizeShapeLayer(it) }
        val primaryLayer = cleanedLayers.firstOrNull()
        val resolvedShapeType = primaryLayer?.shapeType ?: TextCardShapeType.fromKey(card.shapeType).name
        return card.copy(
            text = card.text.trim().take(280),
            fontSizeSp = card.fontSizeSp.coerceIn(8f, 200f),
            perCharScales = card.perCharScales.map { it.coerceIn(0.25f, 4.0f) },
            perCharColors = card.perCharColors,
            perCharBold = card.perCharBold,
            perCharItalic = card.perCharItalic,
            perCharUnderlined = card.perCharUnderlined,
            perCharFontKeys = card.perCharFontKeys,
            rotationDeg = card.rotationDeg.coerceIn(-180f, 180f),
            letterSpacingSp = card.letterSpacingSp.coerceIn(-4f, 32f),
            lineHeightMultiplier = card.lineHeightMultiplier.coerceIn(0.6f, 3.0f),
            textAlpha = card.textAlpha.coerceIn(0.05f, 1f),
            textPosition = TextPositionMode.fromKey(card.textPosition).name,
            textPaddingDp = card.textPaddingDp.coerceIn(0f, 64f),
            textColorHex = card.textColorHex,
            textGradientHex = card.textGradientHex?.takeIf { it.isNotBlank() },
            textGradientAngleDeg = card.textGradientAngleDeg?.let { normalizeAngle(it) },
            bgColorHex = card.bgColorHex,
            bgGradientHex = card.bgGradientHex?.takeIf { it.isNotBlank() },
            bgImagePath = card.bgImagePath?.takeIf { it.isNotBlank() && File(it).exists() },
            bgPixelDim = card.bgPixelDim.let { if (isValidPixelGridCode(it)) it else 0 },
            bgBlurRadius = card.bgBlurRadius.coerceIn(0f, 45f),
            shapeType = resolvedShapeType,
            shapeFillMode = primaryLayer?.fillMode ?: ShapeFillMode.fromKey(card.shapeFillMode).name,
            shapeColorHex = primaryLayer?.colorHex ?: card.shapeColorHex,
            shapeGradientHex = (primaryLayer?.gradientHex ?: card.shapeGradientHex)?.takeIf { it.isNotBlank() },
            shapeGradientAngleDeg = (primaryLayer?.gradientAngleDeg ?: card.shapeGradientAngleDeg)?.let { normalizeAngle(it) },
            gradientAngleDeg = normalizeAngle(card.gradientAngleDeg),
            shapeAlpha = (primaryLayer?.alpha ?: card.shapeAlpha).coerceIn(0.05f, 1f),
            shapeScale = (primaryLayer?.scale ?: card.shapeScale).coerceIn(0.10f, 2.20f),
            shapeScaleX = (primaryLayer?.scaleX ?: card.shapeScaleX).coerceIn(0.20f, 2.50f),
            shapeScaleY = (primaryLayer?.scaleY ?: card.shapeScaleY).coerceIn(0.20f, 2.50f),
            shapeRotationDeg = (primaryLayer?.rotationDeg ?: card.shapeRotationDeg).coerceIn(-180f, 180f),
            shapeStrokeDp = (primaryLayer?.strokeDp ?: card.shapeStrokeDp).coerceIn(0.5f, 36f),
            shapeCornerPct = (primaryLayer?.cornerPct ?: card.shapeCornerPct).coerceIn(0f, 1f),
            shapeSides = (primaryLayer?.sides ?: card.shapeSides).coerceIn(3, 24),
            shapeOffsetX = (primaryLayer?.offsetX ?: card.shapeOffsetX).coerceIn(-0.75f, 0.75f),
            shapeOffsetY = (primaryLayer?.offsetY ?: card.shapeOffsetY).coerceIn(-0.75f, 0.75f),
            shapeLayers = cleanedLayers,
            extraTextLayers = card.extraTextLayers.filter { it.text.isNotBlank() }.map { sanitizeExtraTextLayer(it) },
            primaryTextZOrder = card.primaryTextZOrder.coerceIn(-100, 100),
            textInShapeLayerId = card.textInShapeLayerId?.takeIf { it.isNotBlank() },
            circleRadiusPct = card.circleRadiusPct.coerceIn(0.20f, 0.96f),
            circleStartDeg = card.circleStartDeg.coerceIn(-180f, 180f),
            patternEnabled = card.patternEnabled,
            patternCols = card.patternCols.coerceIn(2, 6),
            patternRows = card.patternRows.coerceIn(2, 6),
            patternStagger = card.patternStagger,
            aspectRatio = card.aspectRatio.coerceIn(0.45f, 2.2f)
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun starterCards(): List<TextCardItem> = emptyList()

    private fun starterSlides(): List<TextCardItem> = emptyList()

    private fun isUntouchedStockStarterCard(card: TextCardItem): Boolean {
        val expectedText = STOCK_STARTER_CARD_TEXTS[card.id] ?: return false
        return card.text.trim() == expectedText &&
            card.shapeLayers.isEmpty() &&
            card.extraTextLayers.isEmpty() &&
            card.bgImagePath.isNullOrBlank()
    }

    private fun isUntouchedStockStarterSlide(slide: TextCardItem): Boolean {
        return slide.id == "sld_starter_1" &&
            slide.text.trim() == "Wiggle Presentación" &&
            slide.shapeLayers.isEmpty() &&
            slide.extraTextLayers.isEmpty() &&
            slide.bgImagePath.isNullOrBlank()
    }

    private suspend fun readLibrariesOrMigrate(): Pair<List<TextLibraryWorkspace>, String> = withContext(Dispatchers.IO) {
        if (librariesFile.exists()) {
            try {
                val root = JSONObject(librariesFile.readText())
                val activeId = root.optString("activeLibraryId", DEFAULT_LIBRARY_ID)
                val arr = root.optJSONArray("libraries") ?: JSONArray()
                var strippedAnyStockStarter = false
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val rawCards = parseCardsArray(obj.optJSONArray("cards") ?: JSONArray())
                        val parsedCards = rawCards.filterNot { isUntouchedStockStarterCard(it) }
                        if (parsedCards.size != rawCards.size) strippedAnyStockStarter = true
                        val rawSlides = parseCardsArray(obj.optJSONArray("presentationSlides") ?: JSONArray())
                            .map { it.copy(aspectRatio = 16f / 9f) }
                        val parsedSlides = rawSlides.filterNot { isUntouchedStockStarterSlide(it) }
                        if (parsedSlides.size != rawSlides.size) strippedAnyStockStarter = true
                        val collageArr = obj.optJSONArray("collageCardIds")
                        val validIds = parsedCards.map { it.id }.toSet()
                        val collage = if (collageArr != null) {
                            buildList {
                                for (c in 0 until collageArr.length()) {
                                    val cid = collageArr.optString(c)
                                    if (cid in validIds) add(cid)
                                }
                            }.take(4)
                        } else {
                            parsedCards.take(4).map { it.id }
                        }
                        add(
                            TextLibraryWorkspace(
                                id = obj.optString("id").ifBlank { "txtlib_$i" },
                                name = obj.optString("name", "Principal").ifBlank { "Principal" },
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                                cards = parsedCards,
                                presentationSlides = parsedSlides,
                                collageCardIds = if (collage.isNotEmpty() || parsedCards.isEmpty()) collage else parsedCards.take(4).map { it.id }
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) {
                    val resolvedActive = if (list.any { it.id == activeId }) activeId else list.first().id
                    if (strippedAnyStockStarter) {
                        writeLibraries(list, resolvedActive)
                    }
                    return@withContext list to resolvedActive
                }
            } catch (_: Exception) {
                // Fall through to legacy migration
            }
        }

        val legacyCards = readCardsFrom(legacyIndexFile) ?: starterCards()
        val legacySlides = (readCardsFrom(legacyPresentationFile) ?: starterSlides())
            .map { it.copy(aspectRatio = 16f / 9f) }
        val validIds = legacyCards.map { it.id }.toSet()
        val legacyCollage = readCollageIds(legacyCollageFile).filter { it in validIds }.take(4)
            .ifEmpty { legacyCards.take(4).map { it.id } }

        val defaultLib = TextLibraryWorkspace(
            id = DEFAULT_LIBRARY_ID,
            name = "Principal",
            updatedAtMillis = System.currentTimeMillis(),
            cards = legacyCards,
            presentationSlides = legacySlides,
            collageCardIds = legacyCollage
        )
        val libs = listOf(defaultLib)
        writeLibraries(libs, DEFAULT_LIBRARY_ID)
        libs to DEFAULT_LIBRARY_ID
    }

    private fun readCardsFrom(targetFile: File): List<TextCardItem>? {
        if (!targetFile.exists()) return null
        return try {
            parseCardsArray(JSONArray(targetFile.readText()))
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCardsArray(arr: JSONArray): List<TextCardItem> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(TextCardJsonCodec.parseCard(obj, fallbackId = "txt_$i"))
        }
    }

    private fun serializeCards(cards: List<TextCardItem>): JSONArray {
        val arr = JSONArray()
        cards.forEach { card ->
            arr.put(TextCardJsonCodec.serializeCard(card))
        }
        return arr
    }

    private suspend fun writeLibraries(
        libraries: List<TextLibraryWorkspace>,
        activeId: String
    ) = withContext(Dispatchers.IO) {
        val libsArr = JSONArray()
        libraries.forEach { lib ->
            libsArr.put(
                JSONObject().apply {
                    put("id", lib.id)
                    put("name", lib.name)
                    put("updatedAtMillis", lib.updatedAtMillis)
                    put("cards", serializeCards(lib.cards))
                    put("presentationSlides", serializeCards(lib.presentationSlides))
                    put("collageCardIds", JSONArray(lib.collageCardIds))
                }
            )
        }
        val root = JSONObject().apply {
            put("activeLibraryId", activeId)
            put("libraries", libsArr)
        }
        val tmp = File(librariesFile.parentFile, "${librariesFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(librariesFile)) {
            tmp.copyTo(librariesFile, overwrite = true)
            tmp.delete()
        }
    }

    private suspend fun readImportedFonts(): List<ImportedFontItem> = withContext(Dispatchers.IO) {
        if (!fontsIndexFile.exists()) return@withContext emptyList()
        try {
            val arr = JSONArray(fontsIndexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            ImportedFontItem(
                                id = obj.optString("id"),
                                displayName = obj.optString("displayName", "Fuente"),
                                filePath = path
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun writeImportedFonts(fonts: List<ImportedFontItem>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        fonts.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("displayName", f.displayName)
                    put("filePath", f.filePath)
                }
            )
        }
        val tmp = File(fontsIndexFile.parentFile, "${fontsIndexFile.name}.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(fontsIndexFile)) {
            tmp.copyTo(fontsIndexFile, overwrite = true)
            tmp.delete()
        }
    }

    private fun readCollageIds(file: File): List<String> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) add(id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val DEFAULT_LIBRARY_ID = "txtlib_default"
        val STOCK_STARTER_CARD_TEXTS = mapOf(
            "txt_starter_1" to "Wiggle Studio",
            "txt_starter_2" to "WIGGLE",
            "txt_starter_3" to "Wiggle",
            "txt_starter_4" to "Wiggle Lab"
        )
    }
}

internal object TextCardJsonCodec {
    fun parseCard(obj: JSONObject, fallbackId: String = "txt_0"): TextCardItem {
        val scalesArr = obj.optJSONArray("perCharScales")
        val scales = if (scalesArr != null) {
            buildList {
                for (s in 0 until scalesArr.length()) {
                    add(scalesArr.optDouble(s, 1.0).toFloat().coerceIn(0.25f, 4.0f))
                }
            }
        } else emptyList()
        val colorsArr = obj.optJSONArray("perCharColors")
        val charColors = if (colorsArr != null) {
            buildList { for (c in 0 until colorsArr.length()) add(colorsArr.optString(c, "")) }
        } else emptyList()
        val boldArr = obj.optJSONArray("perCharBold")
        val charBold = if (boldArr != null) {
            buildList { for (b in 0 until boldArr.length()) add(boldArr.optBoolean(b, false)) }
        } else emptyList()
        val italicArr = obj.optJSONArray("perCharItalic")
        val charItalic = if (italicArr != null) {
            buildList { for (itIdx in 0 until italicArr.length()) add(italicArr.optBoolean(itIdx, false)) }
        } else emptyList()
        val underArr = obj.optJSONArray("perCharUnderlined")
        val charUnder = if (underArr != null) {
            buildList { for (u in 0 until underArr.length()) add(underArr.optBoolean(u, false)) }
        } else emptyList()
        val fontKeysArr = obj.optJSONArray("perCharFontKeys")
        val charFontKeys = if (fontKeysArr != null) {
            buildList { for (fk in 0 until fontKeysArr.length()) add(fontKeysArr.optString(fk, "")) }
        } else emptyList()
        val layersArr = obj.optJSONArray("shapeLayers")
        val parsedLayers = if (layersArr != null) {
            buildList {
                for (lIdx in 0 until layersArr.length()) {
                    val lo = layersArr.optJSONObject(lIdx) ?: continue
                    val extrasArr = lo.optJSONArray("extraShapeTypes")
                    val extraShapes = if (extrasArr != null) {
                        buildList {
                            for (eIdx in 0 until extrasArr.length()) {
                                val rawShape = extrasArr.optString(eIdx, "")
                                if (rawShape.isNotBlank()) add(rawShape)
                            }
                        }
                    } else emptyList()
                    add(
                        TextCardShapeLayer(
                            id = lo.optString("id", "shp_$lIdx"),
                            shapeType = lo.optString("shapeType", TextCardShapeType.NONE.name),
                            fillMode = lo.optString("fillMode", ShapeFillMode.FILL.name),
                            colorHex = lo.optString("colorHex", "#D99B38"),
                            gradientHex = lo.optString("gradientHex", "").takeIf { it.isNotBlank() },
                            gradientAngleDeg = lo.optDouble("gradientAngleDeg", 45.0).toFloat(),
                            alpha = lo.optDouble("alpha", 1.0).toFloat().coerceIn(0.05f, 1f),
                            scale = lo.optDouble("scale", 0.68).toFloat().coerceIn(0.10f, 2.20f),
                            scaleX = lo.optDouble("scaleX", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                            scaleY = lo.optDouble("scaleY", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                            rotationDeg = lo.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                            strokeDp = lo.optDouble("strokeDp", 5.0).toFloat().coerceIn(0.5f, 36f),
                            cornerPct = lo.optDouble("cornerPct", 0.0).toFloat().coerceIn(0f, 1f),
                            sides = lo.optInt("sides", 6).coerceIn(3, 24),
                            offsetX = lo.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                            offsetY = lo.optDouble("offsetY", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                            zOrder = lo.optInt("zOrder", lIdx),
                            patternEnabled = lo.optBoolean("patternEnabled", false),
                            patternCols = lo.optInt("patternCols", 3).coerceIn(2, 6),
                            patternRows = lo.optInt("patternRows", 3).coerceIn(2, 6),
                            patternStagger = lo.optBoolean("patternStagger", false),
                            patternMode = lo.optString("patternMode", if (lo.optBoolean("patternStagger", false)) PatternStyleMode.BRICK.name else PatternStyleMode.GRID.name),
                            extraShapeTypes = extraShapes
                        )
                    )
                }
            }
        } else emptyList()
        val extraTextArr = obj.optJSONArray("extraTextLayers")
        val parsedExtraTexts = if (extraTextArr != null) {
            buildList {
                for (tIdx in 0 until extraTextArr.length()) {
                    val to = extraTextArr.optJSONObject(tIdx) ?: continue
                    val layerText = to.optString("text", "")
                    if (layerText.isNotBlank()) {
                        add(
                            TextCardTextLayer(
                                id = to.optString("id", "tl_$tIdx"),
                                text = layerText,
                                fontKey = to.optString("fontKey", StudioFontOption.GABARITO.name),
                                fontSizeSp = to.optDouble("fontSizeSp", 20.0).toFloat().coerceIn(8f, 200f),
                                colorHex = to.optString("colorHex", "#F6F7FA"),
                                gradientHex = to.optString("gradientHex", "").takeIf { it.isNotBlank() },
                                gradientAngleDeg = to.optDouble("gradientAngleDeg", 45.0).toFloat(),
                                isBold = to.optBoolean("isBold", false),
                                isItalic = to.optBoolean("isItalic", false),
                                isUnderlined = to.optBoolean("isUnderlined", false),
                                isUppercase = to.optBoolean("isUppercase", false),
                                hasShadow = to.optBoolean("hasShadow", false),
                                letterSpacingSp = to.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-4f, 32f),
                                lineHeightMultiplier = to.optDouble("lineHeightMultiplier", 1.15).toFloat().coerceIn(0.6f, 3.0f),
                                alpha = to.optDouble("alpha", 1.0).toFloat().coerceIn(0.05f, 1f),
                                rotationDeg = to.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                                textAlign = to.optString("textAlign", "CENTER"),
                                offsetX = to.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                                offsetY = to.optDouble("offsetY", 0.28).toFloat().coerceIn(-0.75f, 0.75f),
                                zOrder = to.optInt("zOrder", 20 + tIdx),
                                textInShapeLayerId = to.optString("textInShapeLayerId", "").takeIf { it.isNotBlank() },
                                textOnCircle = to.optBoolean("textOnCircle", false),
                                circleRadiusPct = to.optDouble("circleRadiusPct", 0.62).toFloat().coerceIn(0.20f, 0.96f),
                                circleStartDeg = to.optDouble("circleStartDeg", -90.0).toFloat().coerceIn(-180f, 180f),
                                circleOutward = to.optBoolean("circleOutward", true),
                                patternEnabled = to.optBoolean("patternEnabled", false),
                                patternCols = to.optInt("patternCols", 3).coerceIn(2, 6),
                                patternRows = to.optInt("patternRows", 3).coerceIn(2, 6),
                                patternStagger = to.optBoolean("patternStagger", false),
                                patternMode = to.optString("patternMode", if (to.optBoolean("patternStagger", false)) PatternStyleMode.BRICK.name else PatternStyleMode.GRID.name)
                            )
                        )
                    }
                }
            }
        } else emptyList()
        val textAngle = if (obj.has("textGradientAngleDeg")) obj.optDouble("textGradientAngleDeg", 45.0).toFloat() else null
        val shapeAngle = if (obj.has("shapeGradientAngleDeg")) obj.optDouble("shapeGradientAngleDeg", 45.0).toFloat() else null
        return TextCardItem(
            id = obj.optString("id").ifBlank { fallbackId },
            text = if (obj.isNull("text")) "" else obj.optString("text", ""),
            fontKey = obj.optString("fontKey", StudioFontOption.GABARITO.name),
            fontSizeSp = obj.optDouble("fontSizeSp", 28.0).toFloat().coerceIn(8f, 200f),
            perCharScales = scales,
            perCharColors = charColors,
            perCharBold = charBold,
            perCharItalic = charItalic,
            perCharUnderlined = charUnder,
            perCharFontKeys = charFontKeys,
            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
            isBold = obj.optBoolean("isBold", false),
            isItalic = obj.optBoolean("isItalic", false),
            isUnderlined = obj.optBoolean("isUnderlined", false),
            isUppercase = obj.optBoolean("isUppercase", false),
            hasShadow = obj.optBoolean("hasShadow", false),
            letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-4f, 32f),
            lineHeightMultiplier = obj.optDouble("lineHeightMultiplier", 1.18).toFloat().coerceIn(0.6f, 3.0f),
            textAlpha = obj.optDouble("textAlpha", 1.0).toFloat().coerceIn(0.05f, 1f),
            textAlign = obj.optString("textAlign", "CENTER"),
            textPosition = obj.optString("textPosition", TextPositionMode.CENTER.name),
            textPaddingDp = obj.optDouble("textPaddingDp", 14.0).toFloat().coerceIn(0f, 64f),
            textColorHex = obj.optString("textColorHex", "#F6F7FA"),
            textGradientHex = obj.optString("textGradientHex", "").takeIf { it.isNotBlank() },
            textGradientAngleDeg = textAngle,
            bgColorHex = obj.optString("bgColorHex", "#1B1B20"),
            bgGradientHex = obj.optString("bgGradientHex", "").takeIf { it.isNotBlank() },
            bgImagePath = obj.optString("bgImagePath", "").takeIf { it.isNotBlank() && File(it).exists() },
            bgPixelDim = obj.optInt("bgPixelDim", 0).let { if (isValidPixelGridCode(it)) it else 0 },
            bgBlurRadius = obj.optDouble("bgBlurRadius", 0.0).toFloat().coerceIn(0f, 45f),
            shapeType = obj.optString("shapeType", TextCardShapeType.NONE.name),
            shapeFillMode = obj.optString("shapeFillMode", ShapeFillMode.FILL.name),
            shapeColorHex = obj.optString("shapeColorHex", "#D99B38"),
            shapeGradientHex = obj.optString("shapeGradientHex", "").takeIf { it.isNotBlank() },
            shapeGradientAngleDeg = shapeAngle,
            gradientAngleDeg = obj.optDouble("gradientAngleDeg", 45.0).toFloat(),
            shapeAlpha = obj.optDouble("shapeAlpha", 1.0).toFloat().coerceIn(0.05f, 1f),
            shapeScale = obj.optDouble("shapeScale", 0.68).toFloat().coerceIn(0.10f, 2.20f),
            shapeScaleX = obj.optDouble("shapeScaleX", 1.0).toFloat().coerceIn(0.20f, 2.50f),
            shapeScaleY = obj.optDouble("shapeScaleY", 1.0).toFloat().coerceIn(0.20f, 2.50f),
            shapeRotationDeg = obj.optDouble("shapeRotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
            shapeStrokeDp = obj.optDouble("shapeStrokeDp", 5.0).toFloat().coerceIn(0.5f, 36f),
            shapeCornerPct = obj.optDouble("shapeCornerPct", 0.0).toFloat().coerceIn(0f, 1f),
            shapeSides = obj.optInt("shapeSides", 6).coerceIn(3, 24),
            shapeOffsetX = obj.optDouble("shapeOffsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
            shapeOffsetY = obj.optDouble("shapeOffsetY", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
            shapeLayers = parsedLayers,
            extraTextLayers = parsedExtraTexts,
            primaryTextZOrder = obj.optInt("primaryTextZOrder", 10),
            textInShapeLayerId = obj.optString("textInShapeLayerId", "").takeIf { it.isNotBlank() },
            textOnCircle = obj.optBoolean("textOnCircle", false),
            circleRadiusPct = obj.optDouble("circleRadiusPct", 0.62).toFloat().coerceIn(0.20f, 0.96f),
            circleStartDeg = obj.optDouble("circleStartDeg", -90.0).toFloat().coerceIn(-180f, 180f),
            circleOutward = obj.optBoolean("circleOutward", true),
            patternEnabled = obj.optBoolean("patternEnabled", false),
            patternCols = obj.optInt("patternCols", 3).coerceIn(2, 6),
            patternRows = obj.optInt("patternRows", 3).coerceIn(2, 6),
            patternStagger = obj.optBoolean("patternStagger", false),
            patternMode = obj.optString("patternMode", if (obj.optBoolean("patternStagger", false)) PatternStyleMode.BRICK.name else PatternStyleMode.GRID.name),
            aspectRatio = obj.optDouble("aspectRatio", 1.0).toFloat().coerceIn(0.45f, 2.2f),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    fun serializeCard(card: TextCardItem): JSONObject {
        val shapeLayersJson = JSONArray()
        card.shapeLayers.forEach { layer ->
            shapeLayersJson.put(
                JSONObject().apply {
                    put("id", layer.id)
                    put("shapeType", layer.shapeType)
                    put("fillMode", layer.fillMode)
                    put("colorHex", layer.colorHex)
                    put("gradientHex", layer.gradientHex ?: "")
                    put("gradientAngleDeg", layer.gradientAngleDeg.toDouble())
                    put("alpha", layer.alpha.toDouble())
                    put("scale", layer.scale.toDouble())
                    put("scaleX", layer.scaleX.toDouble())
                    put("scaleY", layer.scaleY.toDouble())
                    put("rotationDeg", layer.rotationDeg.toDouble())
                    put("strokeDp", layer.strokeDp.toDouble())
                    put("cornerPct", layer.cornerPct.toDouble())
                    put("sides", layer.sides)
                    put("offsetX", layer.offsetX.toDouble())
                    put("offsetY", layer.offsetY.toDouble())
                    put("zOrder", layer.zOrder)
                    put("patternEnabled", layer.patternEnabled)
                    put("patternCols", layer.patternCols)
                    put("patternRows", layer.patternRows)
                    put("patternStagger", layer.patternStagger)
                    put("patternMode", layer.patternMode)
                    put("extraShapeTypes", JSONArray(layer.extraShapeTypes))
                }
            )
        }
        val extraTextJson = JSONArray()
        card.extraTextLayers.forEach { tl ->
            extraTextJson.put(
                JSONObject().apply {
                    put("id", tl.id)
                    put("text", tl.text)
                    put("fontKey", tl.fontKey)
                    put("fontSizeSp", tl.fontSizeSp.toDouble())
                    put("colorHex", tl.colorHex)
                    put("gradientHex", tl.gradientHex ?: "")
                    put("gradientAngleDeg", tl.gradientAngleDeg.toDouble())
                    put("isBold", tl.isBold)
                    put("isItalic", tl.isItalic)
                    put("isUnderlined", tl.isUnderlined)
                    put("isUppercase", tl.isUppercase)
                    put("hasShadow", tl.hasShadow)
                    put("letterSpacingSp", tl.letterSpacingSp.toDouble())
                    put("lineHeightMultiplier", tl.lineHeightMultiplier.toDouble())
                    put("alpha", tl.alpha.toDouble())
                    put("rotationDeg", tl.rotationDeg.toDouble())
                    put("textAlign", tl.textAlign)
                    put("offsetX", tl.offsetX.toDouble())
                    put("offsetY", tl.offsetY.toDouble())
                    put("zOrder", tl.zOrder)
                    put("textInShapeLayerId", tl.textInShapeLayerId ?: "")
                    put("textOnCircle", tl.textOnCircle)
                    put("circleRadiusPct", tl.circleRadiusPct.toDouble())
                    put("circleStartDeg", tl.circleStartDeg.toDouble())
                    put("circleOutward", tl.circleOutward)
                    put("patternEnabled", tl.patternEnabled)
                    put("patternCols", tl.patternCols)
                    put("patternRows", tl.patternRows)
                    put("patternStagger", tl.patternStagger)
                    put("patternMode", tl.patternMode)
                }
            )
        }
        return JSONObject().apply {
            put("id", card.id)
            put("text", card.text)
            put("fontKey", card.fontKey)
            put("fontSizeSp", card.fontSizeSp.toDouble())
            put("perCharScales", JSONArray(card.perCharScales.map { it.toDouble() }))
            put("perCharColors", JSONArray(card.perCharColors))
            put("perCharBold", JSONArray(card.perCharBold))
            put("perCharItalic", JSONArray(card.perCharItalic))
            put("perCharUnderlined", JSONArray(card.perCharUnderlined))
            put("perCharFontKeys", JSONArray(card.perCharFontKeys))
            put("rotationDeg", card.rotationDeg.toDouble())
            put("isBold", card.isBold)
            put("isItalic", card.isItalic)
            put("isUnderlined", card.isUnderlined)
            put("isUppercase", card.isUppercase)
            put("hasShadow", card.hasShadow)
            put("letterSpacingSp", card.letterSpacingSp.toDouble())
            put("lineHeightMultiplier", card.lineHeightMultiplier.toDouble())
            put("textAlpha", card.textAlpha.toDouble())
            put("textAlign", card.textAlign)
            put("textPosition", card.textPosition)
            put("textPaddingDp", card.textPaddingDp.toDouble())
            put("textColorHex", card.textColorHex)
            put("textGradientHex", card.textGradientHex ?: "")
            card.textGradientAngleDeg?.let { put("textGradientAngleDeg", it.toDouble()) }
            put("bgColorHex", card.bgColorHex)
            put("bgGradientHex", card.bgGradientHex ?: "")
            put("bgImagePath", card.bgImagePath ?: "")
            put("bgPixelDim", card.bgPixelDim)
            put("bgBlurRadius", card.bgBlurRadius.toDouble())
            put("shapeType", card.shapeType)
            put("shapeFillMode", card.shapeFillMode)
            put("shapeColorHex", card.shapeColorHex)
            put("shapeGradientHex", card.shapeGradientHex ?: "")
            card.shapeGradientAngleDeg?.let { put("shapeGradientAngleDeg", it.toDouble()) }
            put("gradientAngleDeg", card.gradientAngleDeg.toDouble())
            put("shapeAlpha", card.shapeAlpha.toDouble())
            put("shapeScale", card.shapeScale.toDouble())
            put("shapeScaleX", card.shapeScaleX.toDouble())
            put("shapeScaleY", card.shapeScaleY.toDouble())
            put("shapeRotationDeg", card.shapeRotationDeg.toDouble())
            put("shapeStrokeDp", card.shapeStrokeDp.toDouble())
            put("shapeCornerPct", card.shapeCornerPct.toDouble())
            put("shapeSides", card.shapeSides)
            put("shapeOffsetX", card.shapeOffsetX.toDouble())
            put("shapeOffsetY", card.shapeOffsetY.toDouble())
            put("shapeLayers", shapeLayersJson)
            put("extraTextLayers", extraTextJson)
            put("primaryTextZOrder", card.primaryTextZOrder)
            put("textInShapeLayerId", card.textInShapeLayerId ?: "")
            put("textOnCircle", card.textOnCircle)
            put("circleRadiusPct", card.circleRadiusPct.toDouble())
            put("circleStartDeg", card.circleStartDeg.toDouble())
            put("circleOutward", card.circleOutward)
            put("patternEnabled", card.patternEnabled)
            put("patternCols", card.patternCols)
            put("patternRows", card.patternRows)
            put("patternStagger", card.patternStagger)
            put("patternMode", card.patternMode)
            put("aspectRatio", card.aspectRatio.toDouble())
            put("updatedAtMillis", card.updatedAtMillis)
        }
    }
}
