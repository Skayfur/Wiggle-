package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class WheelLocksSnapshot(
    val lockedWordsByWheel: Map<String, Set<String>> = emptyMap(),
    val autoLockAfterSpin: Boolean = true
)

class WheelLocksStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "wiggle_wheel_locks.json")

    suspend fun load(): WheelLocksSnapshot = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext WheelLocksSnapshot()
        try {
            val root = JSONObject(file.readText())
            val autoLock = root.optBoolean("autoLockAfterSpin", true)
            val mapObj = root.optJSONObject("lockedByWheel") ?: JSONObject()
            val map = buildMap<String, Set<String>> {
                val keys = mapObj.keys()
                while (keys.hasNext()) {
                    val wheelId = keys.next()
                    val arr = mapObj.optJSONArray(wheelId) ?: continue
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            val word = arr.optString(i)
                            if (word.isNotBlank()) add(word)
                        }
                    }
                    if (set.isNotEmpty()) put(wheelId, set)
                }
            }
            WheelLocksSnapshot(lockedWordsByWheel = map, autoLockAfterSpin = autoLock)
        } catch (_: Exception) {
            WheelLocksSnapshot()
        }
    }

    suspend fun save(snapshot: WheelLocksSnapshot) = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("autoLockAfterSpin", snapshot.autoLockAfterSpin)
            put("lockedByWheel", JSONObject().apply {
                snapshot.lockedWordsByWheel.forEach { (wheelId, words) ->
                    if (words.isNotEmpty()) {
                        put(wheelId, JSONArray(words.toList()))
                    }
                }
            })
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(root.toString())
        tmp.renameTo(file)
    }
}
