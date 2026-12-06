package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.FAN_STACK_ID
import com.example.model.POMODORO_STACK_ID
import com.example.model.ReferenceCard
import com.example.model.ReferenceStackWorkspace
import com.example.model.TextCardItem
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
import java.io.File
import java.util.UUID

class ReferenceCardsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val cardsDir = File(appContext.filesDir, "reference_cards").apply { mkdirs() }
    private val legacyIndexFile = File(appContext.filesDir, "wiggle_reference_cards.json")
    private val libraryFile = File(appContext.filesDir, "wiggle_reference_library.json")
    private val mutex = Mutex()
    private val writeMutex = Mutex()

    private val _stacks = MutableStateFlow<List<ReferenceStackWorkspace>>(emptyList())
    val stacks: Flow<List<ReferenceStackWorkspace>> = _stacks.asStateFlow()

    private val _activeStackId = MutableStateFlow(DEFAULT_STACK_ID)
    val activeStackId: Flow<String> = _activeStackId.asStateFlow()

    val cards: Flow<List<ReferenceCard>> = combine(_stacks, _activeStackId) { list, activeId ->
        (list.firstOrNull { it.id == activeId } ?: list.firstOrNull())?.cards.orEmpty()
    }

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (loadedStacks, selectedId) = readLibrary()
            _stacks.value = loadedStacks
            _activeStackId.value = selectedId
            loaded = true
        }
    }

    suspend fun selectStack(stackId: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_stacks.value.any { it.id == stackId }) {
                _activeStackId.value = stackId
                writeLibrary(_stacks.value, stackId)
            }
        }
    }

    suspend fun createStack(name: String): String {
        loadIfNeeded()
        val cleanName = name.trim().take(40).ifEmpty { "Pila ${_stacks.value.size + 1}" }
        val newId = "stack_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val workspace = ReferenceStackWorkspace(
            id = newId,
            name = cleanName,
            updatedAtMillis = System.currentTimeMillis()
        )
        mutex.withLock {
            val updated = listOf(workspace) + _stacks.value
            _stacks.value = updated
            _activeStackId.value = newId
            writeLibrary(updated, newId)
        }
        return newId
    }

    suspend fun renameStack(stackId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val updated = _stacks.value.map {
                if (it.id == stackId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _stacks.value = updated
            writeLibrary(updated, _activeStackId.value)
        }
    }

    suspend fun deleteStack(stackId: String) {
        if (stackId == POMODORO_STACK_ID || stackId == FAN_STACK_ID) return
        loadIfNeeded()
        mutex.withLock {
            val target = _stacks.value.firstOrNull { it.id == stackId } ?: return
            val remaining = _stacks.value.filterNot { it.id == stackId }
            val nextStacks = if (remaining.isEmpty()) {
                listOf(
                    ReferenceStackWorkspace(
                        id = DEFAULT_STACK_ID,
                        name = "Pila principal",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            } else {
                remaining
            }
            val nextActive = if (_activeStackId.value == stackId) {
                nextStacks.first().id
            } else {
                _activeStackId.value
            }
            _stacks.value = nextStacks
            _activeStackId.value = nextActive
            writeLibrary(nextStacks, nextActive)

            val stillUsedPaths = nextStacks.flatMap { s ->
                s.cards.flatMap { listOfNotNull(it.filePath, it.secondaryFilePath) }
            }.toSet()
            withContext(Dispatchers.IO) {
                target.cards.forEach { card ->
                    if (card.filePath !in stillUsedPaths) {
                        runCatching { File(card.filePath).delete() }
                    }
                    card.secondaryFilePath?.let { sec ->
                        if (sec !in stillUsedPaths) {
                            runCatching { File(sec).delete() }
                        }
                    }
                }
            }
        }
    }

    suspend fun importImages(uris: List<Uri>): Result<Int> = runCatching {
        loadIfNeeded()
        if (uris.isEmpty()) return@runCatching 0
        val imported = withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                val id = "ref_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val outFile = File(cardsDir, "$id.jpg")
                try {
                    val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                        true
                    } ?: false
                    if (copied && outFile.length() > 0L) {
                        ReferenceCard(
                            id = id,
                            filePath = outFile.absolutePath,
                            label = "Referencia",
                            createdAtMillis = System.currentTimeMillis()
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
                updateActiveStackLocked { stack ->
                    stack.copy(
                        cards = imported + stack.cards,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                writeLibrary(_stacks.value, _activeStackId.value)
            }
        }
        imported.size
    }

    suspend fun importCardFiles(paths: List<String>): Result<Int> = runCatching {
        loadIfNeeded()
        if (paths.isEmpty()) return@runCatching 0
        val imported = withContext(Dispatchers.IO) {
            paths.mapNotNull { sourcePath ->
                val srcFile = File(sourcePath)
                if (!srcFile.exists() || srcFile.length() == 0L) return@mapNotNull null
                val id = "ref_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = if (sourcePath.lowercase().endsWith(".png")) "png" else "jpg"
                val outFile = File(cardsDir, "$id.$ext")
                try {
                    srcFile.copyTo(outFile, overwrite = true)
                    ReferenceCard(
                        id = id,
                        filePath = outFile.absolutePath,
                        label = "Referencia",
                        createdAtMillis = System.currentTimeMillis()
                    )
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }
        if (imported.isNotEmpty()) {
            mutex.withLock {
                updateActiveStackLocked { stack ->
                    stack.copy(
                        cards = imported + stack.cards,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                writeLibrary(_stacks.value, _activeStackId.value)
            }
        }
        imported.size
    }

    suspend fun addTextCard(textCard: TextCardItem, renderedFilePath: String): Result<Unit> = runCatching {
        loadIfNeeded()
        val id = "reftxt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val outFile = File(cardsDir, "$id.png")
        withContext(Dispatchers.IO) {
            File(renderedFilePath).copyTo(outFile, overwrite = true)
        }
        val cleanTextCard = textCard.copy(
            id = if (textCard.id.isBlank()) id else textCard.id,
            updatedAtMillis = System.currentTimeMillis()
        )
        val label = cleanTextCard.text.trim().ifBlank { "Texto" }.take(32)
        val card = ReferenceCard(
            id = id,
            filePath = outFile.absolutePath,
            label = label,
            createdAtMillis = System.currentTimeMillis(),
            textCard = cleanTextCard
        )
        mutex.withLock {
            updateActiveStackLocked { stack ->
                stack.copy(
                    cards = listOf(card) + stack.cards,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_stacks.value, _activeStackId.value)
        }
    }

    suspend fun updateTextCard(cardId: String, textCard: TextCardItem, renderedFilePath: String): Result<Unit> = runCatching {
        loadIfNeeded()
        val id = "reftxt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val outFile = File(cardsDir, "$id.png")
        withContext(Dispatchers.IO) {
            File(renderedFilePath).copyTo(outFile, overwrite = true)
        }
        val cleanTextCard = textCard.copy(updatedAtMillis = System.currentTimeMillis())
        val label = cleanTextCard.text.trim().ifBlank { "Texto" }.take(32)
        mutex.withLock {
            val previousPath = currentStack().cards.firstOrNull { it.id == cardId }?.filePath
            updateActiveStackLocked { stack ->
                stack.copy(
                    cards = stack.cards.map { card ->
                        if (card.id == cardId) {
                            card.copy(
                                filePath = outFile.absolutePath,
                                label = label,
                                textCard = cleanTextCard
                            )
                        } else {
                            card
                        }
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_stacks.value, _activeStackId.value)
            if (!previousPath.isNullOrBlank() && previousPath != outFile.absolutePath) {
                val stillUsed = _stacks.value.any { s ->
                    s.cards.any { it.filePath == previousPath || it.secondaryFilePath == previousPath }
                }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) { runCatching { File(previousPath).delete() } }
                }
            }
        }
    }

    suspend fun setCardSecondaryImage(cardId: String, uri: Uri): Result<Unit> = runCatching {
        loadIfNeeded()
        val id = "refsec_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val outFile = File(cardsDir, "$id.jpg")
        withContext(Dispatchers.IO) {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Could not import comparison image")
            }
        }
        mutex.withLock {
            val previousSec = currentStack().cards.firstOrNull { it.id == cardId }?.secondaryFilePath
            updateActiveStackLocked { stack ->
                stack.copy(
                    cards = stack.cards.map { c ->
                        if (c.id == cardId) c.copy(secondaryFilePath = outFile.absolutePath) else c
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_stacks.value, _activeStackId.value)
            if (!previousSec.isNullOrBlank() && previousSec != outFile.absolutePath) {
                val stillUsed = _stacks.value.any { s ->
                    s.cards.any { it.filePath == previousSec || it.secondaryFilePath == previousSec }
                }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) { runCatching { File(previousSec).delete() } }
                }
            }
        }
    }

    suspend fun clearCardSecondaryImage(cardId: String) {
        loadIfNeeded()
        mutex.withLock {
            val previousSec = currentStack().cards.firstOrNull { it.id == cardId }?.secondaryFilePath
            updateActiveStackLocked { stack ->
                stack.copy(
                    cards = stack.cards.map { c ->
                        if (c.id == cardId) c.copy(secondaryFilePath = null) else c
                    },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_stacks.value, _activeStackId.value)
            if (!previousSec.isNullOrBlank()) {
                val stillUsed = _stacks.value.any { s ->
                    s.cards.any { it.filePath == previousSec || it.secondaryFilePath == previousSec }
                }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) { runCatching { File(previousSec).delete() } }
                }
            }
        }
    }

    suspend fun moveTopToBack() {
        loadIfNeeded()
        val snapshot: Pair<List<ReferenceStackWorkspace>, String>? = mutex.withLock {
            val current = currentStack().cards
            if (current.size <= 1) return
            val rotated = current.drop(1) + current.first()
            updateActiveStackLocked { it.copy(cards = rotated, updatedAtMillis = System.currentTimeMillis()) }
            _stacks.value to _activeStackId.value
        }
        if (snapshot != null) {
            writeMutex.withLock {
                writeLibrary(_stacks.value, _activeStackId.value)
            }
        }
    }

    suspend fun moveBackToTop() {
        loadIfNeeded()
        val snapshot: Pair<List<ReferenceStackWorkspace>, String>? = mutex.withLock {
            val current = currentStack().cards
            if (current.size <= 1) return
            val rotated = listOf(current.last()) + current.dropLast(1)
            updateActiveStackLocked { it.copy(cards = rotated, updatedAtMillis = System.currentTimeMillis()) }
            _stacks.value to _activeStackId.value
        }
        if (snapshot != null) {
            writeMutex.withLock {
                writeLibrary(_stacks.value, _activeStackId.value)
            }
        }
    }

    suspend fun shuffleCards() {
        loadIfNeeded()
        mutex.withLock {
            val current = currentStack().cards
            if (current.size <= 1) return
            val shuffled = current.shuffled()
            updateActiveStackLocked { it.copy(cards = shuffled, updatedAtMillis = System.currentTimeMillis()) }
            writeLibrary(_stacks.value, _activeStackId.value)
        }
    }

    suspend fun deleteCard(cardId: String) {
        loadIfNeeded()
        mutex.withLock {
            val removed = currentStack().cards.firstOrNull { it.id == cardId }
            updateActiveStackLocked { stack ->
                stack.copy(
                    cards = stack.cards.filterNot { it.id == cardId },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            writeLibrary(_stacks.value, _activeStackId.value)
            if (removed != null) {
                val stillUsed = _stacks.value.any { s ->
                    s.cards.any { it.filePath == removed.filePath || it.secondaryFilePath == removed.filePath }
                }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) {
                        runCatching { File(removed.filePath).delete() }
                    }
                }
                removed.secondaryFilePath?.let { secPath ->
                    val secUsed = _stacks.value.any { s ->
                        s.cards.any { it.filePath == secPath || it.secondaryFilePath == secPath }
                    }
                    if (!secUsed) {
                        withContext(Dispatchers.IO) {
                            runCatching { File(secPath).delete() }
                        }
                    }
                }
            }
        }
    }

    private fun currentStack(): ReferenceStackWorkspace {
        val activeId = _activeStackId.value
        return _stacks.value.firstOrNull { it.id == activeId }
            ?: _stacks.value.firstOrNull()
            ?: ReferenceStackWorkspace(DEFAULT_STACK_ID, "Pila principal", System.currentTimeMillis())
    }

    private fun updateActiveStackLocked(transform: (ReferenceStackWorkspace) -> ReferenceStackWorkspace) {
        val activeId = _activeStackId.value
        _stacks.value = _stacks.value.map { if (it.id == activeId) transform(it) else it }
    }

    private suspend fun readLibrary(): Pair<List<ReferenceStackWorkspace>, String> = withContext(Dispatchers.IO) {
        if (libraryFile.exists()) {
            try {
                val root = JSONObject(libraryFile.readText())
                val activeId = root.optString("activeStackId", DEFAULT_STACK_ID)
                val stacksArr = root.optJSONArray("stacks") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until stacksArr.length()) {
                        val obj = stacksArr.optJSONObject(i) ?: continue
                        val cards = parseCards(obj.optJSONArray("cards") ?: JSONArray())
                        add(
                            ReferenceStackWorkspace(
                                id = obj.optString("id").ifBlank { "stack_$i" },
                                name = obj.optString("name", "Pila").ifBlank { "Pila" },
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                                cards = cards
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) {
                    val withBuiltIns = ensureBuiltInStacks(list)
                    val resolvedActive = if (withBuiltIns.any { it.id == activeId }) activeId else withBuiltIns.first().id
                    return@withContext withBuiltIns to resolvedActive
                }
            } catch (_: Exception) {
                // Fall back to legacy/default
            }
        }

        val legacyCards = if (legacyIndexFile.exists()) {
            try {
                parseCards(JSONArray(legacyIndexFile.readText()))
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val defaultStack = ReferenceStackWorkspace(
            id = DEFAULT_STACK_ID,
            name = "Pila principal",
            updatedAtMillis = System.currentTimeMillis(),
            cards = legacyCards
        )
        ensureBuiltInStacks(listOf(defaultStack)) to DEFAULT_STACK_ID
    }

    private fun ensureBuiltInStacks(list: List<ReferenceStackWorkspace>): List<ReferenceStackWorkspace> {
        var result = list
        if (result.none { it.id == POMODORO_STACK_ID }) {
            result = result + ReferenceStackWorkspace(
                id = POMODORO_STACK_ID,
                name = "Pomodoro",
                updatedAtMillis = 0L,
                cards = emptyList()
            )
        }
        if (result.none { it.id == FAN_STACK_ID }) {
            result = result + ReferenceStackWorkspace(
                id = FAN_STACK_ID,
                name = "Ventilador",
                updatedAtMillis = 0L,
                cards = emptyList()
            )
        }
        return result
    }

    private fun parseCards(arr: JSONArray): List<ReferenceCard> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("filePath")
            val secPath = obj.optString("secondaryFilePath", "").takeIf {
                it.isNotBlank() && File(it).exists()
            }
            val parsedTextCard = obj.optJSONObject("textCard")?.let { tcObj ->
                runCatching { TextCardJsonCodec.parseCard(tcObj) }.getOrNull()
            }
            if (path.isNotBlank() && File(path).exists()) {
                add(
                    ReferenceCard(
                        id = obj.optString("id"),
                        filePath = path,
                        label = obj.optString("label", "Referencia"),
                        createdAtMillis = obj.optLong("createdAtMillis", 0L),
                        secondaryFilePath = secPath,
                        textCard = parsedTextCard
                    )
                )
            }
        }
    }

    private suspend fun writeLibrary(stacks: List<ReferenceStackWorkspace>, activeId: String) = withContext(Dispatchers.IO) {
        val stacksArr = JSONArray()
        stacks.forEach { stack ->
            val cardsArr = JSONArray()
            stack.cards.forEach { card ->
                cardsArr.put(
                    JSONObject().apply {
                        put("id", card.id)
                        put("filePath", card.filePath)
                        put("label", card.label)
                        put("createdAtMillis", card.createdAtMillis)
                        card.secondaryFilePath?.let { put("secondaryFilePath", it) }
                        card.textCard?.let { tc -> put("textCard", TextCardJsonCodec.serializeCard(tc)) }
                    }
                )
            }
            stacksArr.put(
                JSONObject().apply {
                    put("id", stack.id)
                    put("name", stack.name)
                    put("updatedAtMillis", stack.updatedAtMillis)
                    put("cards", cardsArr)
                }
            )
        }
        val root = JSONObject().apply {
            put("activeStackId", activeId)
            put("stacks", stacksArr)
        }
        val tmp = File(libraryFile.parentFile, "${libraryFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(libraryFile)) {
            tmp.copyTo(libraryFile, overwrite = true)
            tmp.delete()
        }
    }

    private companion object {
        const val DEFAULT_STACK_ID = "stack_default"
    }
}
