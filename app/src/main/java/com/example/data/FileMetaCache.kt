package com.example.data

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight bounded in-memory cache for file existence and size/mtime metadata so
 * `@Composable` render passes never hammer the filesystem synchronously with `File.exists()` / `stat()`.
 */
object FileMetaCache {
    private const val TTL_MS = 20_000L
    private const val MAX_ENTRIES = 2048

    private data class CachedMeta(
        val exists: Boolean,
        val metaKey: String,
        val checkedAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CachedMeta>(256)

    fun exists(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return getOrCompute(path).exists
    }

    fun metaKey(path: String?): String {
        if (path.isNullOrBlank()) return "missing"
        return getOrCompute(path).metaKey
    }

    fun invalidate(path: String?) {
        if (!path.isNullOrBlank()) {
            cache.remove(path)
        }
    }

    private fun getOrCompute(path: String): CachedMeta {
        val now = System.currentTimeMillis()
        val cached = cache[path]
        if (cached != null && (now - cached.checkedAtMs) <= TTL_MS) {
            return cached
        }
        val file = File(path)
        val exists = file.exists()
        val metaKey = if (exists) "${file.lastModified()}|${file.length()}" else "missing"
        val entry = CachedMeta(exists = exists, metaKey = metaKey, checkedAtMs = now)
        if (cache.size >= MAX_ENTRIES) {
            cache.clear()
        }
        cache[path] = entry
        return entry
    }
}
