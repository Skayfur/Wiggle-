package com.example.data

import android.content.Context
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
    private val file = File(context.applicationContext.filesDir, "wiggle_color_palettes.json")
    private val mutex = Mutex()

    private val _palettes = MutableStateFlow<List<SavedColorPalette>>(emptyList())
    val palettes: StateFlow<List<SavedColorPalette>> = _palettes.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            _palettes.value = readSync()
            loaded = true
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
            val next = listOf(entry) + _palettes.value
            _palettes.value = next
            writeSync(next)
        }
        return entry
    }

    suspend fun deletePalette(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val next = _palettes.value.filterNot { it.id == id }
            _palettes.value = next
            writeSync(next)
        }
    }

    private fun readSync(): List<SavedColorPalette> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            buildList {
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
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun writeSync(list: List<SavedColorPalette>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        list.forEach { pal ->
            arr.put(
                JSONObject().apply {
                    put("id", pal.id)
                    put("name", pal.name)
                    put("harmonyMode", pal.harmonyMode)
                    put("hexColors", JSONArray(pal.hexColors))
                    put("updatedAtMillis", pal.updatedAtMillis)
                }
            )
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(file)
    }
}
