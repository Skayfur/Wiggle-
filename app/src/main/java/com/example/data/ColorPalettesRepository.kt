package com.example.data

import android.content.Context
import com.example.model.ColorPaletteLibrary
import com.example.model.SavedColorPalette
import kotlinx.coroutines.Dispatchers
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

class ColorPalettesRepository(context: Context) {
    private val legacyFile = File(context.applicationContext.filesDir, "wiggle_color_palettes.json")
    private val libraryFile = File(context.applicationContext.filesDir, "wiggle_color_library.json")
    private val mutex = Mutex()

    private val _libraries = MutableStateFlow<List<ColorPaletteLibrary>>(emptyList())
    val libraries: StateFlow<List<ColorPaletteLibrary>> = _libraries.asStateFlow()

    private val _activeLibraryId = MutableStateFlow(DEFAULT_LIBRARY_ID)
    val activeLibraryId: StateFlow<String> = _activeLibraryId.asStateFlow()

    private val _palettes = MutableStateFlow<List<SavedColorPalette>>(emptyList())
    val palettes: StateFlow<List<SavedColorPalette>> = _palettes.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val (loadedLibs, activeId) = readLibrarySync()
            _libraries.value = loadedLibs
            _activeLibraryId.value = activeId
            _palettes.value = loadedLibs.firstOrNull { it.id == activeId }?.palettes
                ?: loadedLibs.firstOrNull()?.palettes.orEmpty()
            loaded = true
        }
    }

    suspend fun reloadFromDisk() {
        mutex.withLock {
            val (loadedLibs, activeId) = readLibrarySync()
            _libraries.value = loadedLibs
            _activeLibraryId.value = activeId
            _palettes.value = loadedLibs.firstOrNull { it.id == activeId }?.palettes
                ?: loadedLibs.firstOrNull()?.palettes.orEmpty()
            loaded = true
        }
    }

    suspend fun selectLibrary(libraryId: String) {
        loadIfNeeded()
        mutex.withLock {
            val match = _libraries.value.firstOrNull { it.id == libraryId } ?: return
            _activeLibraryId.value = libraryId
            _palettes.value = match.palettes
            writeLibrarySync(_libraries.value, libraryId)
        }
    }

    suspend fun createLibrary(name: String): String {
        loadIfNeeded()
        val clean = name.trim().take(40).ifEmpty { "Biblioteca ${_libraries.value.size + 1}" }
        val newId = "collib_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val created = ColorPaletteLibrary(
            id = newId,
            name = clean,
            updatedAtMillis = System.currentTimeMillis(),
            palettes = emptyList()
        )
        mutex.withLock {
            val next = listOf(created) + _libraries.value
            _libraries.value = next
            _activeLibraryId.value = newId
            _palettes.value = emptyList()
            writeLibrarySync(next, newId)
        }
        return newId
    }

    suspend fun renameLibrary(libraryId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        mutex.withLock {
            val next = _libraries.value.map {
                if (it.id == libraryId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else it
            }
            _libraries.value = next
            writeLibrarySync(next, _activeLibraryId.value)
        }
    }

    suspend fun duplicateLibrary(libraryId: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val src = _libraries.value.firstOrNull { it.id == libraryId } ?: return null
            val now = System.currentTimeMillis()
            val newId = "collib_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val clonedPalettes = src.palettes.map { pal ->
                pal.copy(
                    id = "pal_${UUID.randomUUID().toString().take(8)}",
                    updatedAtMillis = now
                )
            }
            val copy = src.copy(
                id = newId,
                name = "${src.name} (2)".take(40),
                updatedAtMillis = now,
                palettes = clonedPalettes
            )
            val idx = _libraries.value.indexOfFirst { it.id == libraryId }
            val mutable = _libraries.value.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            _libraries.value = mutable
            _activeLibraryId.value = newId
            _palettes.value = copy.palettes
            writeLibrarySync(mutable, newId)
            createdId = newId
        }
        return createdId
    }

    suspend fun deleteLibrary(libraryId: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_libraries.value.none { it.id == libraryId }) return
            val remaining = _libraries.value.filterNot { it.id == libraryId }
            val nextLibs = if (remaining.isEmpty()) {
                listOf(
                    ColorPaletteLibrary(
                        id = DEFAULT_LIBRARY_ID,
                        name = "Principal",
                        updatedAtMillis = System.currentTimeMillis(),
                        palettes = emptyList()
                    )
                )
            } else {
                remaining
            }
            val nextActive = if (_activeLibraryId.value == libraryId) {
                nextLibs.first().id
            } else {
                _activeLibraryId.value
            }
            _libraries.value = nextLibs
            _activeLibraryId.value = nextActive
            _palettes.value = nextLibs.firstOrNull { it.id == nextActive }?.palettes.orEmpty()
            writeLibrarySync(nextLibs, nextActive)
        }
    }

    suspend fun savePalette(
        name: String,
        harmonyMode: String,
        hexColors: List<String>
    ): SavedColorPalette {
        loadIfNeeded()
        val entry = SavedColorPalette(
            id = "pal_${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { "Paleta" },
            harmonyMode = harmonyMode,
            hexColors = hexColors,
            updatedAtMillis = System.currentTimeMillis()
        )
        mutex.withLock {
            val activeId = _activeLibraryId.value
            val nextLibs = _libraries.value.map { lib ->
                if (lib.id == activeId) {
                    lib.copy(
                        palettes = listOf(entry) + lib.palettes,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    lib
                }
            }
            _libraries.value = nextLibs
            _palettes.value = nextLibs.firstOrNull { it.id == activeId }?.palettes.orEmpty()
            writeLibrarySync(nextLibs, activeId)
        }
        return entry
    }

    suspend fun deletePalette(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val activeId = _activeLibraryId.value
            val nextLibs = _libraries.value.map { lib ->
                if (lib.id == activeId) {
                    lib.copy(
                        palettes = lib.palettes.filterNot { it.id == id },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    lib
                }
            }
            _libraries.value = nextLibs
            _palettes.value = nextLibs.firstOrNull { it.id == activeId }?.palettes.orEmpty()
            writeLibrarySync(nextLibs, activeId)
        }
    }

    private fun readLibrarySync(): Pair<List<ColorPaletteLibrary>, String> {
        if (libraryFile.exists()) {
            try {
                val root = JSONObject(libraryFile.readText())
                val activeId = root.optString("activeLibraryId", DEFAULT_LIBRARY_ID)
                val libsArr = root.optJSONArray("libraries") ?: JSONArray()
                val libs = buildList {
                    for (i in 0 until libsArr.length()) {
                        val obj = libsArr.optJSONObject(i) ?: continue
                        val pals = parsePaletteArray(obj.optJSONArray("palettes") ?: JSONArray())
                        add(
                            ColorPaletteLibrary(
                                id = obj.optString("id").ifBlank { "collib_$i" },
                                name = obj.optString("name", "Principal").ifBlank { "Principal" },
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                                palettes = pals
                            )
                        )
                    }
                }
                if (libs.isNotEmpty()) {
                    val resolvedActive = if (libs.any { it.id == activeId }) activeId else libs.first().id
                    return libs to resolvedActive
                }
            } catch (_: Exception) {
                // Fall back to legacy
            }
        }
        val legacyPalettes = if (legacyFile.exists()) {
            try {
                parsePaletteArray(JSONArray(legacyFile.readText()))
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        val defaultLib = ColorPaletteLibrary(
            id = DEFAULT_LIBRARY_ID,
            name = "Principal",
            updatedAtMillis = System.currentTimeMillis(),
            palettes = legacyPalettes
        )
        return listOf(defaultLib) to DEFAULT_LIBRARY_ID
    }

    private fun parsePaletteArray(arr: JSONArray): List<SavedColorPalette> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val colorsArr = obj.optJSONArray("hexColors") ?: continue
            val colors = buildList {
                for (j in 0 until colorsArr.length()) {
                    add(colorsArr.optString(j))
                }
            }.filter { it.isNotBlank() }
            if (colors.isNotEmpty()) {
                add(
                    SavedColorPalette(
                        id = obj.optString("id"),
                        name = obj.optString("name", "Paleta"),
                        harmonyMode = obj.optString("harmonyMode", "ANALOGOUS"),
                        hexColors = colors,
                        updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                    )
                )
            }
        }
    }

    private suspend fun writeLibrarySync(libraries: List<ColorPaletteLibrary>, activeId: String) = withContext(Dispatchers.IO) {
        val libsArr = JSONArray()
        libraries.forEach { lib ->
            val palsArr = JSONArray()
            lib.palettes.forEach { pal ->
                palsArr.put(
                    JSONObject().apply {
                        put("id", pal.id)
                        put("name", pal.name)
                        put("harmonyMode", pal.harmonyMode)
                        put("hexColors", JSONArray(pal.hexColors))
                        put("updatedAtMillis", pal.updatedAtMillis)
                    }
                )
            }
            libsArr.put(
                JSONObject().apply {
                    put("id", lib.id)
                    put("name", lib.name)
                    put("updatedAtMillis", lib.updatedAtMillis)
                    put("palettes", palsArr)
                }
            )
        }
        val root = JSONObject().apply {
            put("activeLibraryId", activeId)
            put("libraries", libsArr)
        }
        val tmp = File(libraryFile.parentFile, "${libraryFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(libraryFile)) {
            tmp.copyTo(libraryFile, overwrite = true)
            tmp.delete()
        }
    }

    private companion object {
        const val DEFAULT_LIBRARY_ID = "collib_default"
    }
}
