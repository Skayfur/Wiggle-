package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.ReferenceCard
import com.example.model.ReferenceStackWorkspace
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

            val stillUsedPaths = nextStacks.flatMap { s -> s.cards.map { it.filePath } }.toSet()
            withContext(Dispatchers.IO) {
                target.cards.forEach { card ->
                    if (card.filePath !in stillUsedPaths) {
                        runCatching { File(card.filePath).delete() }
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

    suspend fun moveTopToBack() {
        loadIfNeeded()
        mutex.withLock {
            val current = currentStack().cards
            if (current.size <= 1) return
            val rotated = current.drop(1) + current.first()
            updateActiveStackLocked { it.copy(cards = rotated, updatedAtMillis = System.currentTimeMillis()) }
            writeLibrary(_stacks.value, _activeStackId.value)
        }
    }

    suspend fun moveBackToTop() {
        loadIfNeeded()
        mutex.withLock {
            val current = currentStack().cards
            if (current.size <= 1) return
            val rotated = listOf(current.last()) + current.dropLast(1)
            updateActiveStackLocked { it.copy(cards = rotated, updatedAtMillis = System.currentTimeMillis()) }
            writeLibrary(_stacks.value, _activeStackId.value)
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
                val stillUsed = _stacks.value.any { s -> s.cards.any { it.filePath == removed.filePath } }
                if (!stillUsed) {
                    withContext(Dispatchers.IO) {
                        runCatching { File(removed.filePath).delete() }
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
                    val resolvedActive = if (list.any { it.id == activeId }) activeId else list.first().id
                    return@withContext list to resolvedActive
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
        listOf(defaultStack) to DEFAULT_STACK_ID
    }

    private fun parseCards(arr: JSONArray): List<ReferenceCard> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = obj.optString("filePath")
            if (path.isNotBlank() && File(path).exists()) {
                add(
                    ReferenceCard(
                        id = obj.optString("id"),
                        filePath = path,
                        label = obj.optString("label", "Referencia"),
                        createdAtMillis = obj.optLong("createdAtMillis", 0L)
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
        tmp.renameTo(libraryFile)
    }

    private companion object {
        const val DEFAULT_STACK_ID = "stack_default"
    }
}
