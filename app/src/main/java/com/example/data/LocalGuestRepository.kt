package com.example.data

import android.content.Context
import com.example.model.ArtistWheel
import com.example.model.PracticeEntry
import com.example.model.StarterArtistDecks
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import com.example.model.toHexRgb
import com.google.firebase.Timestamp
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

class LocalGuestRepository(context: Context) : ArtSpinDataSource {
    private val storageFile = File(context.applicationContext.filesDir, "wiggle_guest_data.json")
    private val mutex = Mutex()

    private val _wheels = MutableStateFlow<List<ArtistWheel>>(emptyList())
    private val _practices = MutableStateFlow<List<PracticeEntry>>(emptyList())
    private var loaded = false

    private suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (loadedWheels, loadedPractices) = readFromDisk()
            _wheels.value = loadedWheels
            _practices.value = loadedPractices
            loaded = true
        }
    }

    override fun observeWheels(userId: String): Flow<List<ArtistWheel>> = _wheels.asStateFlow()

    override fun observePractices(userId: String): Flow<List<PracticeEntry>> = _practices.asStateFlow()

    override suspend fun seedStarterWheels(userId: String): Result<Unit> = runCatching {
        ensureLoaded()
        mutex.withLock {
            if (_wheels.value.isNotEmpty()) return@withLock
            val now = Timestamp.now()
            val starters = StarterArtistDecks.defaults.map { template ->
                val defaultColors = template.words.indices.map { idx ->
                    template.palette.sliceColors[idx % template.palette.sliceColors.size].toHexRgb()
                }
                ArtistWheel(
                    id = template.id,
                    userId = userId,
                    title = template.title.take(50),
                    category = template.category.name,
                    words = template.words.take(40),
                    wordColors = defaultColors,
                    paletteKey = template.palette.name,
                    spinCount = 0L,
                    createdAt = now,
                    updatedAt = now
                )
            }
            _wheels.value = starters
            writeToDisk(starters, _practices.value)
        }
    }

    override suspend fun restoreStarterWheels(userId: String): Result<Unit> = runCatching {
        ensureLoaded()
        mutex.withLock {
            val existingIds = _wheels.value.map { it.id }.toSet()
            val now = Timestamp.now()
            val missing = StarterArtistDecks.defaults
                .filter { it.id !in existingIds }
                .map { template ->
                    val defaultColors = template.words.indices.map { idx ->
                        template.palette.sliceColors[idx % template.palette.sliceColors.size].toHexRgb()
                    }
                    ArtistWheel(
                        id = template.id,
                        userId = userId,
                        title = template.title.take(50),
                        category = template.category.name,
                        words = template.words.take(40),
                        wordColors = defaultColors,
                        paletteKey = template.palette.name,
                        spinCount = 0L,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            if (missing.isNotEmpty()) {
                val updated = _wheels.value + missing
                _wheels.value = updated
                writeToDisk(updated, _practices.value)
            }
        }
    }

    override suspend fun createWheel(
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<String> = runCatching {
        ensureLoaded()
        val cleanTitle = title.trim().take(50)
        require(cleanTitle.isNotEmpty()) { "El nombre de la ruleta no puede estar vacío." }
        val paired = words.mapIndexed { idx, raw ->
            raw.trim().take(40) to (wordColors.getOrNull(idx)?.trim()?.take(9)
                ?: palette.sliceColors[idx % palette.sliceColors.size].toHexRgb())
        }.filter { it.first.isNotEmpty() }.distinctBy { it.first }.take(40)
        require(paired.isNotEmpty()) { "Agrega al menos una palabra." }

        val newId = "guest_wheel_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val now = Timestamp.now()
        val wheel = ArtistWheel(
            id = newId,
            userId = "guest",
            title = cleanTitle,
            category = category.name,
            words = paired.map { it.first },
            wordColors = paired.map { it.second },
            paletteKey = palette.name,
            spinCount = 0L,
            createdAt = now,
            updatedAt = now
        )
        mutex.withLock {
            val updated = _wheels.value + wheel
            _wheels.value = updated
            writeToDisk(updated, _practices.value)
        }
        newId
    }

    override suspend fun updateWheel(
        wheelId: String,
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<Unit> = runCatching {
        ensureLoaded()
        val cleanTitle = title.trim().take(50)
        require(cleanTitle.isNotEmpty()) { "El nombre de la ruleta no puede estar vacío." }
        val paired = words.mapIndexed { idx, raw ->
            raw.trim().take(40) to (wordColors.getOrNull(idx)?.trim()?.take(9)
                ?: palette.sliceColors[idx % palette.sliceColors.size].toHexRgb())
        }.filter { it.first.isNotEmpty() }.distinctBy { it.first }.take(40)
        require(paired.isNotEmpty()) { "La ruleta necesita al menos una palabra." }

        val now = Timestamp.now()
        mutex.withLock {
            val updated = _wheels.value.map { w ->
                if (w.id == wheelId) {
                    w.copy(
                        title = cleanTitle,
                        category = category.name,
                        words = paired.map { it.first },
                        wordColors = paired.map { it.second },
                        paletteKey = palette.name,
                        updatedAt = now
                    )
                } else {
                    w
                }
            }
            _wheels.value = updated
            writeToDisk(updated, _practices.value)
        }
    }

    override suspend fun incrementSpinCount(wheelId: String): Result<Unit> = runCatching {
        ensureLoaded()
        val now = Timestamp.now()
        mutex.withLock {
            val updated = _wheels.value.map { w ->
                if (w.id == wheelId) {
                    w.copy(spinCount = w.spinCount + 1L, updatedAt = now)
                } else {
                    w
                }
            }
            _wheels.value = updated
            writeToDisk(updated, _practices.value)
        }
    }

    override suspend fun deleteWheel(wheelId: String): Result<Unit> = runCatching {
        ensureLoaded()
        mutex.withLock {
            val updated = _wheels.value.filterNot { it.id == wheelId }
            _wheels.value = updated
            writeToDisk(updated, _practices.value)
        }
    }

    override suspend fun logPractice(
        wheelId: String,
        wheelTitle: String,
        promptWord: String,
        durationMinutes: Long,
        completed: Boolean,
        note: String?
    ): Result<String> = runCatching {
        ensureLoaded()
        val cleanPrompt = promptWord.trim().take(60)
        require(cleanPrompt.isNotEmpty()) { "La palabra no puede estar vacía." }
        val newId = "guest_practice_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val now = Timestamp.now()
        val entry = PracticeEntry(
            id = newId,
            userId = "guest",
            wheelId = wheelId,
            wheelTitle = wheelTitle.trim().take(50).ifEmpty { "Ruleta" },
            promptWord = cleanPrompt,
            durationMinutes = durationMinutes.coerceIn(0L, 240L),
            completed = completed,
            note = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now
        )
        mutex.withLock {
            val updated = listOf(entry) + _practices.value
            _practices.value = updated
            writeToDisk(_wheels.value, updated)
        }
        newId
    }

    override suspend fun updatePractice(
        practiceId: String,
        completed: Boolean,
        durationMinutes: Long,
        note: String?
    ): Result<Unit> = runCatching {
        ensureLoaded()
        val now = Timestamp.now()
        val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
        mutex.withLock {
            val updated = _practices.value.map { p ->
                if (p.id == practiceId) {
                    p.copy(
                        completed = completed,
                        durationMinutes = durationMinutes.coerceIn(0L, 240L),
                        note = cleanNote ?: p.note,
                        updatedAt = now
                    )
                } else {
                    p
                }
            }
            _practices.value = updated
            writeToDisk(_wheels.value, updated)
        }
    }

    override suspend fun deletePractice(practiceId: String): Result<Unit> = runCatching {
        ensureLoaded()
        mutex.withLock {
            val updated = _practices.value.filterNot { it.id == practiceId }
            _practices.value = updated
            writeToDisk(_wheels.value, updated)
        }
    }

    private suspend fun readFromDisk(): Pair<List<ArtistWheel>, List<PracticeEntry>> =
        withContext(Dispatchers.IO) {
            if (!storageFile.exists()) return@withContext emptyList<ArtistWheel>() to emptyList()
            try {
                val root = JSONObject(storageFile.readText())
                val wheelsArray = root.optJSONArray("wheels") ?: JSONArray()
                val practicesArray = root.optJSONArray("practices") ?: JSONArray()

                val wheels = buildList {
                    for (i in 0 until wheelsArray.length()) {
                        val obj = wheelsArray.optJSONObject(i) ?: continue
                        val wordsJson = obj.optJSONArray("words") ?: JSONArray()
                        val wordsList = buildList {
                            for (j in 0 until wordsJson.length()) {
                                val w = wordsJson.optString(j)
                                if (w.isNotBlank()) add(w)
                            }
                        }
                        if (wordsList.isEmpty()) continue
                        val colorsJson = obj.optJSONArray("wordColors") ?: JSONArray()
                        val colorsList = buildList {
                            for (j in 0 until colorsJson.length()) {
                                val c = colorsJson.optString(j)
                                if (c.isNotBlank()) add(c)
                            }
                        }
                        add(
                            ArtistWheel(
                                id = obj.optString("id"),
                                userId = "guest",
                                title = obj.optString("title"),
                                category = obj.optString("category", WheelCategory.CUSTOM.name),
                                words = wordsList,
                                wordColors = colorsList,
                                paletteKey = obj.optString("paletteKey", WheelPalette.TERRACOTTA.name),
                                spinCount = obj.optLong("spinCount", 0L),
                                createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
                                updatedAt = Timestamp(obj.optLong("updatedAtSec", 0L), 0)
                            )
                        )
                    }
                }

                val practices = buildList {
                    for (i in 0 until practicesArray.length()) {
                        val obj = practicesArray.optJSONObject(i) ?: continue
                        add(
                            PracticeEntry(
                                id = obj.optString("id"),
                                userId = "guest",
                                wheelId = obj.optString("wheelId"),
                                wheelTitle = obj.optString("wheelTitle"),
                                promptWord = obj.optString("promptWord"),
                                durationMinutes = obj.optLong("durationMinutes", 0L),
                                completed = obj.optBoolean("completed", false),
                                note = obj.optString("note").takeIf { it.isNotBlank() },
                                createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
                                updatedAt = Timestamp(obj.optLong("updatedAtSec", 0L), 0)
                            )
                        )
                    }
                }
                wheels to practices
            } catch (_: Exception) {
                emptyList<ArtistWheel>() to emptyList()
            }
        }

    private suspend fun writeToDisk(wheels: List<ArtistWheel>, practices: List<PracticeEntry>) =
        withContext(Dispatchers.IO) {
            val wheelsArray = JSONArray()
            wheels.forEach { w ->
                val obj = JSONObject().apply {
                    put("id", w.id)
                    put("title", w.title)
                    put("category", w.category)
                    put("words", JSONArray(w.words))
                    put("wordColors", JSONArray(w.wordColors))
                    put("paletteKey", w.paletteKey)
                    put("spinCount", w.spinCount)
                    put("createdAtSec", w.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", w.updatedAt?.seconds ?: 0L)
                }
                wheelsArray.put(obj)
            }

            val practicesArray = JSONArray()
            practices.forEach { p ->
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("wheelId", p.wheelId)
                    put("wheelTitle", p.wheelTitle)
                    put("promptWord", p.promptWord)
                    put("durationMinutes", p.durationMinutes)
                    put("completed", p.completed)
                    if (!p.note.isNullOrBlank()) put("note", p.note)
                    put("createdAtSec", p.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", p.updatedAt?.seconds ?: 0L)
                }
                practicesArray.put(obj)
            }

            val root = JSONObject().apply {
                put("wheels", wheelsArray)
                put("practices", practicesArray)
            }
            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(root.toString())
            tmpFile.renameTo(storageFile)
        }
}
