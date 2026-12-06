package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerTag
import com.example.model.StudioUnifiedPalette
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

class ImageOrganizerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val organizerDir = File(appContext.filesDir, "organizer_media").apply { mkdirs() }
    private val indexFile = File(appContext.filesDir, "wiggle_organizer.json")
    private val mutex = Mutex()

    private val _folders = MutableStateFlow<List<OrganizerFolder>>(emptyList())
    val folders: Flow<List<OrganizerFolder>> = _folders.asStateFlow()

    private val _tags = MutableStateFlow<List<OrganizerTag>>(emptyList())
    val tags: Flow<List<OrganizerTag>> = _tags.asStateFlow()

    private val _items = MutableStateFlow<List<OrganizedImageItem>>(emptyList())
    val items: Flow<List<OrganizedImageItem>> = _items.asStateFlow()

    private var loaded = false
    private val excludedSafUris = mutableSetOf<String>()

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val state = readIndex()
            _folders.value = state.folders
            _tags.value = state.tags
            _items.value = state.items
            excludedSafUris.clear()
            excludedSafUris.addAll(state.excludedSafUris)
            loaded = true
        }
    }

    suspend fun linkSafFolder(treeUri: Uri): Result<Int> = runCatching {
        loadIfNeeded()
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Carpeta" }
        val existingFolder = _folders.value.firstOrNull { it.treeUri == treeUri.toString() }
        val folderId = existingFolder?.id ?: "fld_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val discovered = withContext(Dispatchers.IO) {
            queryTreeImages(treeUri, docId, folderId)
        }

        mutex.withLock {
            val nextFolders = if (existingFolder != null) {
                _folders.value
            } else {
                _folders.value + OrganizerFolder(
                    id = folderId,
                    name = folderName,
                    treeUri = treeUri.toString(),
                    isInternal = false,
                    addedAtMillis = System.currentTimeMillis()
                )
            }
            val existingByUri = _items.value.filter { it.folderId == folderId }.associateBy { it.uriString }
            val mergedFolderItems = discovered
                .filterNot { it.uriString in excludedSafUris }
                .map { item ->
                    existingByUri[item.uriString]?.copy(
                        displayName = item.displayName,
                        addedAtMillis = item.addedAtMillis
                    ) ?: item
                }
            val otherItems = _items.value.filterNot { it.folderId == folderId }
            val nextItems = otherItems + mergedFolderItems
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
            mergedFolderItems.size
        }
    }

    suspend fun createInternalFolder(name: String): String {
        loadIfNeeded()
        val clean = name.trim().take(36).ifEmpty { "Carpeta ${_folders.value.size + 1}" }
        val id = "fld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val folder = OrganizerFolder(
            id = id,
            name = clean,
            treeUri = null,
            isInternal = true,
            addedAtMillis = System.currentTimeMillis()
        )
        mutex.withLock {
            val next = _folders.value + folder
            _folders.value = next
            writeIndex(next, _tags.value, _items.value)
        }
        return id
    }

    suspend fun importPhotosToInternalFolder(folderId: String?, uris: List<Uri>): Result<Int> = runCatching {
        loadIfNeeded()
        if (uris.isEmpty()) return@runCatching 0
        val resolvedFolderId = folderId?.takeIf { fid -> _folders.value.any { it.id == fid && it.isInternal } }
            ?: _folders.value.firstOrNull { it.isInternal }?.id
            ?: createInternalFolder("Colección")

        val importBaseMillis = System.currentTimeMillis()
        val imported = withContext(Dispatchers.IO) {
            uris.mapIndexedNotNull { idx, uri ->
                val id = "org_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val outFile = File(organizerDir, "$id.jpg")
                val resolvedName = resolveUriDisplayName(uri) ?: "Imagen ${idx + 1}"
                try {
                    val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (copied && outFile.length() > 0L) {
                        OrganizedImageItem(
                            id = id,
                            folderId = resolvedFolderId,
                            uriString = Uri.fromFile(outFile).toString(),
                            displayName = resolvedName,
                            tags = emptyList(),
                            addedAtMillis = importBaseMillis + (uris.size - idx).toLong()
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
                val nextItems = imported + _items.value
                _items.value = nextItems
                writeIndex(_folders.value, _tags.value, nextItems)
            }
        }
        imported.size
    }

    suspend fun importFilesToInternalFolder(
        folderId: String?,
        sourceFiles: List<File>,
        preferredFolderName: String? = null
    ): Result<Int> = runCatching {
        loadIfNeeded()
        if (sourceFiles.isEmpty()) return@runCatching 0
        val resolvedFolderId = folderId?.takeIf { fid -> _folders.value.any { it.id == fid && it.isInternal } }
            ?: createInternalFolder(preferredFolderName?.trim()?.take(36)?.ifBlank { null } ?: "Pinterest")

        val importBaseMillis = System.currentTimeMillis()
        val imported = withContext(Dispatchers.IO) {
            sourceFiles.mapIndexedNotNull { idx, srcFile ->
                if (!srcFile.exists() || srcFile.length() == 0L) return@mapIndexedNotNull null
                val id = "org_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = srcFile.extension.lowercase().takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"
                val outFile = File(organizerDir, "$id.$ext")
                try {
                    srcFile.copyTo(outFile, overwrite = true)
                    OrganizedImageItem(
                        id = id,
                        folderId = resolvedFolderId,
                        uriString = Uri.fromFile(outFile).toString(),
                        displayName = srcFile.nameWithoutExtension.ifBlank { "Imagen ${idx + 1}" },
                        tags = emptyList(),
                        addedAtMillis = importBaseMillis + (sourceFiles.size - idx).toLong()
                    )
                } catch (_: Exception) {
                    outFile.delete()
                    null
                }
            }
        }
        if (imported.isNotEmpty()) {
            mutex.withLock {
                val nextItems = imported + _items.value
                _items.value = nextItems
                writeIndex(_folders.value, _tags.value, nextItems)
            }
        }
        imported.size
    }

    suspend fun setFolderCover(folderId: String, coverUriString: String?) {
        loadIfNeeded()
        mutex.withLock {
            val cleanCover = coverUriString?.trim()?.takeIf { it.isNotEmpty() }
            val nextFolders = _folders.value.map { folder ->
                if (folder.id == folderId) folder.copy(coverUriString = cleanCover) else folder
            }
            _folders.value = nextFolders
            writeIndex(nextFolders, _tags.value, _items.value)
        }
    }

    suspend fun refreshSafFolders() {
        loadIfNeeded()
        val safFolders = _folders.value.filter { !it.isInternal && !it.treeUri.isNullOrBlank() }
        if (safFolders.isEmpty()) return
        val refreshedPerFolder = withContext(Dispatchers.IO) {
            safFolders.associate { folder ->
                val uri = Uri.parse(folder.treeUri)
                val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
                val items = if (docId != null) runCatching { queryTreeImages(uri, docId, folder.id) }.getOrDefault(emptyList()) else emptyList()
                folder.id to items
            }
        }
        mutex.withLock {
            val existingByUri = _items.value.associateBy { it.folderId to it.uriString }
            val nonSafItems = _items.value.filter { item ->
                _folders.value.firstOrNull { it.id == item.folderId }?.isInternal == true
            }
            val updatedSafItems = refreshedPerFolder.flatMap { (fid, discovered) ->
                discovered
                    .filterNot { it.uriString in excludedSafUris }
                    .map { item ->
                        existingByUri[fid to item.uriString]?.copy(
                            displayName = item.displayName,
                            addedAtMillis = item.addedAtMillis
                        ) ?: item
                    }
            }
            val nextItems = nonSafItems + updatedSafItems
            _items.value = nextItems
            writeIndex(_folders.value, _tags.value, nextItems)
        }
    }

    suspend fun deleteImages(itemIds: Set<String>): Int {
        if (itemIds.isEmpty()) return 0
        loadIfNeeded()
        return mutex.withLock {
            val removedItems = _items.value.filter { it.id in itemIds }
            if (removedItems.isEmpty()) return@withLock 0
            val internalFolderIds = _folders.value.filter { it.isInternal }.map { it.id }.toSet()
            removedItems.forEach { item ->
                if (item.folderId !in internalFolderIds) {
                    excludedSafUris.add(item.uriString)
                }
            }
            val nextItems = _items.value.filterNot { it.id in itemIds }
            val remainingUris = nextItems.map { it.uriString }.toSet()
            val removedUris = removedItems.map { it.uriString }.toSet()
            val nextFolders = _folders.value.map { folder ->
                val cover = folder.coverUriString
                if (cover != null && cover in removedUris && cover !in remainingUris) {
                    folder.copy(coverUriString = null)
                } else {
                    folder
                }
            }
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
            deleteUnreferencedInternalFiles(removedItems, remainingUris)
            removedItems.size
        }
    }

    suspend fun deleteFolder(folderId: String) {
        loadIfNeeded()
        mutex.withLock {
            val targetFolder = _folders.value.firstOrNull { it.id == folderId }
            val removedItems = _items.value.filter { it.folderId == folderId }
            val nextFolders = _folders.value.filterNot { it.id == folderId }
            val nextItems = _items.value.filterNot { it.folderId == folderId }
            val treePrefix = targetFolder?.treeUri?.trim()?.takeIf { it.isNotEmpty() }
            if (treePrefix != null) {
                excludedSafUris.removeAll { it == treePrefix || it.startsWith("$treePrefix/") }
            }
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
            val remainingUris = nextItems.map { it.uriString }.toSet()
            deleteUnreferencedInternalFiles(removedItems, remainingUris)
        }
    }

    private suspend fun deleteUnreferencedInternalFiles(
        removedItems: List<OrganizedImageItem>,
        remainingUris: Set<String>
    ) = withContext(Dispatchers.IO) {
        val orgCanonical = organizerDir.canonicalPath + File.separator
        removedItems.forEach { item ->
            if (item.uriString !in remainingUris) {
                val uri = Uri.parse(item.uriString)
                if (uri.scheme == "file") {
                    uri.path?.let { path ->
                        runCatching {
                            val f = File(path)
                            if (f.canonicalPath.startsWith(orgCanonical)) f.delete()
                        }
                    }
                }
            }
        }
    }

    suspend fun createTag(name: String, colorHex: String? = null) {
        loadIfNeeded()
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return
        if (_tags.value.any { it.name.equals(clean, ignoreCase = true) }) return
        val palette = StudioUnifiedPalette.colors30
        val color = colorHex ?: palette[(_tags.value.size * 3 + 12) % palette.size]
        val tag = OrganizerTag(
            id = "tag_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            name = clean,
            colorHex = color
        )
        mutex.withLock {
            val next = _tags.value + tag
            _tags.value = next
            writeIndex(_folders.value, next, _items.value)
        }
    }

    suspend fun deleteTag(tagName: String) {
        loadIfNeeded()
        mutex.withLock {
            val nextTags = _tags.value.filterNot { it.name == tagName }
            val nextItems = _items.value.map { item ->
                if (tagName in item.tags) item.copy(tags = item.tags.filterNot { it == tagName }) else item
            }
            _tags.value = nextTags
            _items.value = nextItems
            writeIndex(_folders.value, nextTags, nextItems)
        }
    }

    suspend fun toggleTagOnImages(itemIds: Set<String>, tagName: String) {
        loadIfNeeded()
        if (itemIds.isEmpty()) return
        val clean = tagName.trim()
        if (clean.isEmpty()) return
        mutex.withLock {
            val nextTags = if (_tags.value.none { it.name.equals(clean, ignoreCase = true) }) {
                val palette = StudioUnifiedPalette.colors30
                _tags.value + OrganizerTag(
                    id = "tag_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                    name = clean,
                    colorHex = palette[(_tags.value.size * 3 + 12) % palette.size]
                )
            } else _tags.value
            val targets = _items.value.filter { it.id in itemIds }
            val allHaveTag = targets.isNotEmpty() && targets.all { clean in it.tags }
            val nextItems = _items.value.map { item ->
                if (item.id in itemIds) {
                    val updatedTags = if (allHaveTag) {
                        item.tags.filterNot { it == clean }
                    } else {
                        (item.tags + clean).distinct()
                    }
                    item.copy(tags = updatedTags)
                } else item
            }
            _tags.value = nextTags
            _items.value = nextItems
            writeIndex(_folders.value, nextTags, nextItems)
        }
    }

    suspend fun assignTagToImages(itemIds: Set<String>, tagName: String) {
        loadIfNeeded()
        if (itemIds.isEmpty()) return
        val clean = tagName.trim()
        if (clean.isEmpty()) return
        mutex.withLock {
            val nextTags = if (_tags.value.none { it.name.equals(clean, ignoreCase = true) }) {
                val palette = StudioUnifiedPalette.colors30
                _tags.value + OrganizerTag(
                    id = "tag_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                    name = clean,
                    colorHex = palette[(_tags.value.size * 3 + 12) % palette.size]
                )
            } else _tags.value
            val nextItems = _items.value.map { item ->
                if (item.id in itemIds && clean !in item.tags) {
                    item.copy(tags = item.tags + clean)
                } else item
            }
            _tags.value = nextTags
            _items.value = nextItems
            writeIndex(_folders.value, nextTags, nextItems)
        }
    }

    suspend fun exportUriItemsToTempFiles(uriStrings: List<String>): List<String> = withContext(Dispatchers.IO) {
        val tempDir = File(appContext.cacheDir, "organizer_exports").apply { mkdirs() }
        uriStrings.mapIndexedNotNull { idx, raw ->
            val uri = Uri.parse(raw)
            if (uri.scheme == "file") {
                val p = uri.path
                if (p != null && File(p).exists()) p else null
            } else {
                val out = File(tempDir, "exp_${System.currentTimeMillis()}_$idx.jpg")
                try {
                    val ok = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (ok && out.length() > 0L) out.absolutePath else {
                        out.delete()
                        null
                    }
                } catch (_: Exception) {
                    out.delete()
                    null
                }
            }
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                cursor.getString(idx)?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        }
    }.getOrNull()

    private fun queryTreeImages(treeUri: Uri, rootDocId: String, folderId: String): List<OrganizedImageItem> {
        val out = mutableListOf<OrganizedImageItem>()
        val queue = ArrayDeque<String>()
        queue.add(rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val fallbackBaseMillis = System.currentTimeMillis()
        var scannedDirs = 0
        while (queue.isNotEmpty() && out.size < 400 && scannedDirs < 30) {
            val currentDocId = queue.removeFirst()
            scannedDirs++
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
            runCatching {
                appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    while (cursor.moveToNext() && out.size < 400) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Imagen" else "Imagen"
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            queue.add(docId)
                        } else if (mime.startsWith("image/")) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val lastModified = if (modIdx >= 0 && !cursor.isNull(modIdx)) {
                                cursor.getLong(modIdx)
                            } else {
                                0L
                            }
                            out.add(
                                OrganizedImageItem(
                                    id = "org_${UUID.nameUUIDFromBytes("${folderId}_$docUri".toByteArray()).toString().take(12)}",
                                    folderId = folderId,
                                    uriString = docUri.toString(),
                                    displayName = name,
                                    tags = emptyList(),
                                    addedAtMillis = if (lastModified > 0L) {
                                        lastModified
                                    } else {
                                        fallbackBaseMillis - out.size.toLong()
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }
        return out
    }

    private data class OrganizerState(
        val folders: List<OrganizerFolder>,
        val tags: List<OrganizerTag>,
        val items: List<OrganizedImageItem>,
        val excludedSafUris: Set<String> = emptySet()
    )

    private suspend fun readIndex(): OrganizerState = withContext(Dispatchers.IO) {
        val defaultTags = listOf(
            OrganizerTag("tag_anat", "Anatomía", "#E85D4A"),
            OrganizerTag("tag_color", "Color", "#2EC4B6"),
            OrganizerTag("tag_pose", "Poses", "#F39C12"),
            OrganizerTag("tag_bg", "Fondos", "#6D28D9")
        )
        if (!indexFile.exists()) {
            return@withContext OrganizerState(emptyList(), defaultTags, emptyList())
        }
        return@withContext runCatching {
            val root = JSONObject(indexFile.readText())
            val fArr = root.optJSONArray("folders") ?: JSONArray()
            val folders = buildList {
                for (i in 0 until fArr.length()) {
                    val o = fArr.optJSONObject(i) ?: continue
                    add(
                        OrganizerFolder(
                            id = o.optString("id"),
                            name = o.optString("name", "Carpeta"),
                            treeUri = o.optString("treeUri", "").takeIf { it.isNotBlank() },
                            isInternal = o.optBoolean("isInternal", false),
                            addedAtMillis = o.optLong("addedAtMillis", 0L),
                            coverUriString = o.optString("coverUriString", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            val tArr = root.optJSONArray("tags") ?: JSONArray()
            val tags = buildList {
                for (i in 0 until tArr.length()) {
                    val o = tArr.optJSONObject(i) ?: continue
                    add(
                        OrganizerTag(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            colorHex = o.optString("colorHex", "#38A3D1")
                        )
                    )
                }
            }.ifEmpty { defaultTags }
            val iArr = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until iArr.length()) {
                    val o = iArr.optJSONObject(i) ?: continue
                    val itemTags = buildList {
                        val ta = o.optJSONArray("tags") ?: JSONArray()
                        for (t in 0 until ta.length()) {
                            val tv = ta.optString(t)
                            if (tv.isNotBlank()) add(tv)
                        }
                    }
                    add(
                        OrganizedImageItem(
                            id = o.optString("id"),
                            folderId = o.optString("folderId"),
                            uriString = o.optString("uriString"),
                            displayName = o.optString("displayName", "Imagen"),
                            tags = itemTags,
                            addedAtMillis = o.optLong("addedAtMillis", 0L)
                        )
                    )
                }
            }
            val eArr = root.optJSONArray("excludedSafUris") ?: JSONArray()
            val excludedSet = buildSet {
                for (i in 0 until eArr.length()) {
                    val v = eArr.optString(i, "").trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
            OrganizerState(folders, tags, items, excludedSet)
        }.getOrElse {
            OrganizerState(emptyList(), defaultTags, emptyList(), emptySet())
        }
    }

    private suspend fun writeIndex(
        folders: List<OrganizerFolder>,
        tags: List<OrganizerTag>,
        items: List<OrganizedImageItem>
    ) = withContext(Dispatchers.IO) {
        val fArr = JSONArray()
        folders.forEach { f ->
            fArr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    f.treeUri?.let { put("treeUri", it) }
                    put("isInternal", f.isInternal)
                    put("addedAtMillis", f.addedAtMillis)
                    f.coverUriString?.let { put("coverUriString", it) }
                }
            )
        }
        val tArr = JSONArray()
        tags.forEach { t ->
            tArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("colorHex", t.colorHex)
                }
            )
        }
        val iArr = JSONArray()
        items.forEach { item ->
            iArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("folderId", item.folderId)
                    put("uriString", item.uriString)
                    put("displayName", item.displayName)
                    put("tags", JSONArray(item.tags))
                    put("addedAtMillis", item.addedAtMillis)
                }
            )
        }
        val eArr = JSONArray().apply {
            excludedSafUris.forEach { put(it) }
        }
        val root = JSONObject().apply {
            put("folders", fArr)
            put("tags", tArr)
            put("items", iArr)
            if (excludedSafUris.isNotEmpty()) {
                put("excludedSafUris", eArr)
            }
        }
        val tmp = File(indexFile.parentFile, "${indexFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(indexFile)) {
            tmp.copyTo(indexFile, overwrite = true)
            tmp.delete()
        }
    }
}
