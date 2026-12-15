package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.model.CharacterRefItem
import com.example.model.CharacterRefLibrary
import com.example.model.CharacterRefTag
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerTag
import com.example.model.StudioUnifiedPalette
import com.example.model.wouldFolderCreateCycle
import com.example.model.wouldTagCreateCycle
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
    private val charRefsDir = File(appContext.filesDir, "character_ref_media").apply { mkdirs() }
    private val indexFile = File(appContext.filesDir, "wiggle_organizer.json")
    private val mutex = Mutex()

    private val _folders = MutableStateFlow<List<OrganizerFolder>>(emptyList())
    val folders: Flow<List<OrganizerFolder>> = _folders.asStateFlow()

    private val _tags = MutableStateFlow<List<OrganizerTag>>(emptyList())
    val tags: Flow<List<OrganizerTag>> = _tags.asStateFlow()

    private val _items = MutableStateFlow<List<OrganizedImageItem>>(emptyList())
    val items: Flow<List<OrganizedImageItem>> = _items.asStateFlow()

    private val _characterLibraries = MutableStateFlow<List<CharacterRefLibrary>>(emptyList())
    val characterLibraries: Flow<List<CharacterRefLibrary>> = _characterLibraries.asStateFlow()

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
            _characterLibraries.value = state.characterLibraries
            excludedSafUris.clear()
            excludedSafUris.addAll(state.excludedSafUris)
            loaded = true
        }
    }

    suspend fun reloadFromDisk() {
        mutex.withLock {
            val state = readIndex()
            _folders.value = state.folders
            _tags.value = state.tags
            _items.value = state.items
            _characterLibraries.value = state.characterLibraries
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

    suspend fun createInternalFolder(name: String, parentFolderId: String? = null): String {
        loadIfNeeded()
        val clean = name.trim().take(36).ifEmpty { "Carpeta ${_folders.value.size + 1}" }
        val id = "fld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val validParent = parentFolderId?.takeIf { pid ->
            _folders.value.any { it.id == pid && it.isInternal && !it.isTrashed }
        }
        val folder = OrganizerFolder(
            id = id,
            name = clean,
            treeUri = null,
            isInternal = true,
            addedAtMillis = System.currentTimeMillis(),
            parentFolderId = validParent
        )
        mutex.withLock {
            val next = _folders.value + folder
            _folders.value = next
            writeIndex(next, _tags.value, _items.value)
        }
        return id
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(36)
        if (clean.isEmpty()) return
        mutex.withLock {
            val nextFolders = _folders.value.map {
                if (it.id == folderId) it.copy(name = clean) else it
            }
            _folders.value = nextFolders
            writeIndex(nextFolders, _tags.value, _items.value)
        }
    }

    suspend fun duplicateFolder(folderId: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val src = _folders.value.firstOrNull { it.id == folderId } ?: return null
            val now = System.currentTimeMillis()
            val newId = "fld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val copy = src.copy(
                id = newId,
                name = "${src.name} (2)".take(36),
                addedAtMillis = now,
                isTrashed = false,
                trashedAtMillis = null
            )
            val clonedItems = _items.value
                .filter { it.folderId == folderId && !it.isTrashed }
                .map { item ->
                    item.copy(
                        id = "org_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                        folderId = newId,
                        addedAtMillis = now
                    )
                }
            val nextFolders = _folders.value + copy
            val nextItems = clonedItems + _items.value
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
            createdId = newId
        }
        return createdId
    }

    suspend fun moveFolder(folderId: String, targetParentId: String?): Boolean {
        loadIfNeeded()
        return mutex.withLock {
            if (wouldFolderCreateCycle(_folders.value, folderId, targetParentId)) return@withLock false
            val validParent = targetParentId?.takeIf { pid ->
                _folders.value.any { it.id == pid && !it.isTrashed }
            }
            val nextFolders = _folders.value.map {
                if (it.id == folderId) it.copy(parentFolderId = validParent) else it
            }
            _folders.value = nextFolders
            writeIndex(nextFolders, _tags.value, _items.value)
            true
        }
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
                val ext = ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
                val outFile = File(organizerDir, "$id.$ext")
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
                val ext = ImageFormatUtils.resolveExtensionForPath(srcFile.absolutePath, fallback = "jpg")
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

    suspend fun renameImage(itemId: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(80)
        if (clean.isEmpty()) return
        mutex.withLock {
            val nextItems = _items.value.map {
                if (it.id == itemId) it.copy(displayName = clean) else it
            }
            _items.value = nextItems
            writeIndex(_folders.value, _tags.value, nextItems)
        }
    }

    suspend fun moveImagesToFolder(itemIds: Set<String>, targetFolderId: String): Int {
        if (itemIds.isEmpty()) return 0
        loadIfNeeded()
        return mutex.withLock {
            val target = _folders.value.firstOrNull { it.id == targetFolderId && it.isInternal && !it.isTrashed }
                ?: return@withLock 0
            var movedCount = 0
            val nextItems = _items.value.map { item ->
                if (item.id in itemIds && item.folderId != target.id) {
                    movedCount++
                    item.copy(folderId = target.id, isTrashed = false, trashedAtMillis = null)
                } else {
                    item
                }
            }
            if (movedCount > 0) {
                _items.value = nextItems
                writeIndex(_folders.value, _tags.value, nextItems)
            }
            movedCount
        }
    }

    suspend fun copyImagesToFolder(itemIds: Set<String>, targetFolderId: String): Int {
        if (itemIds.isEmpty()) return 0
        loadIfNeeded()
        val targetFolder = _folders.value.firstOrNull { it.id == targetFolderId && it.isInternal && !it.isTrashed }
            ?: return 0
        val sources = _items.value.filter { it.id in itemIds }
        if (sources.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val copies = withContext(Dispatchers.IO) {
            sources.mapIndexedNotNull { idx, src ->
                val newId = "org_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val srcUri = Uri.parse(src.uriString)
                val ext = if (srcUri.scheme == "file" && !srcUri.path.isNullOrBlank()) {
                    ImageFormatUtils.resolveExtensionForPath(srcUri.path!!, fallback = "jpg")
                } else {
                    ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, srcUri, fallback = "jpg")
                }
                val outFile = File(organizerDir, "$newId.$ext")
                val copied = runCatching {
                    if (srcUri.scheme == "file" && !srcUri.path.isNullOrBlank()) {
                        val f = File(srcUri.path!!)
                        if (f.exists()) {
                            f.copyTo(outFile, overwrite = true)
                            true
                        } else false
                    } else {
                        appContext.contentResolver.openInputStream(srcUri)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                            true
                        } ?: false
                    }
                }.getOrDefault(false)
                if (copied && outFile.exists() && outFile.length() > 0L) {
                    OrganizedImageItem(
                        id = newId,
                        folderId = targetFolder.id,
                        uriString = Uri.fromFile(outFile).toString(),
                        displayName = src.displayName,
                        tags = src.tags,
                        addedAtMillis = now + idx
                    )
                } else {
                    outFile.delete()
                    null
                }
            }
        }
        if (copies.isNotEmpty()) {
            mutex.withLock {
                val nextItems = copies + _items.value
                _items.value = nextItems
                writeIndex(_folders.value, _tags.value, nextItems)
            }
        }
        return copies.size
    }

    suspend fun trashImages(itemIds: Set<String>): Int {
        if (itemIds.isEmpty()) return 0
        loadIfNeeded()
        return mutex.withLock {
            val now = System.currentTimeMillis()
            var count = 0
            val nextItems = _items.value.map { item ->
                if (item.id in itemIds && !item.isTrashed) {
                    count++
                    item.copy(isTrashed = true, trashedAtMillis = now)
                } else item
            }
            if (count > 0) {
                _items.value = nextItems
                writeIndex(_folders.value, _tags.value, nextItems)
            }
            count
        }
    }

    suspend fun restoreImages(itemIds: Set<String>): Int {
        if (itemIds.isEmpty()) return 0
        loadIfNeeded()
        return mutex.withLock {
            var count = 0
            val folderIds = _folders.value.associateBy { it.id }
            val nextFolders = _folders.value.map { fld ->
                val hasRestoredChild = _items.value.any { it.id in itemIds && it.folderId == fld.id }
                if (hasRestoredChild && fld.isTrashed) fld.copy(isTrashed = false, trashedAtMillis = null) else fld
            }
            val nextItems = _items.value.map { item ->
                if (item.id in itemIds && item.isTrashed) {
                    count++
                    val restoredFolderId = if (folderIds.containsKey(item.folderId)) item.folderId else ""
                    item.copy(folderId = restoredFolderId, isTrashed = false, trashedAtMillis = null)
                } else item
            }
            if (count > 0) {
                _folders.value = nextFolders
                _items.value = nextItems
                writeIndex(nextFolders, _tags.value, nextItems)
            }
            count
        }
    }

    suspend fun trashFolder(folderId: String) {
        loadIfNeeded()
        mutex.withLock {
            val now = System.currentTimeMillis()
            val subIds = collectDescendantFolderIdsLocked(folderId)
            val nextFolders = _folders.value.map { f ->
                if (f.id in subIds) f.copy(isTrashed = true, trashedAtMillis = now) else f
            }
            val nextItems = _items.value.map { item ->
                if (item.folderId in subIds && !item.isTrashed) {
                    item.copy(isTrashed = true, trashedAtMillis = now)
                } else item
            }
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
        }
    }

    suspend fun restoreFolder(folderId: String) {
        loadIfNeeded()
        mutex.withLock {
            val subIds = collectDescendantFolderIdsLocked(folderId)
            val nextFolders = _folders.value.map { f ->
                if (f.id in subIds) {
                    val parentAlive = f.parentFolderId?.let { pid ->
                        _folders.value.firstOrNull { it.id == pid }?.isTrashed == false
                    } ?: false
                    f.copy(
                        parentFolderId = if (f.id == folderId && !parentAlive) null else f.parentFolderId,
                        isTrashed = false,
                        trashedAtMillis = null
                    )
                } else f
            }
            val nextItems = _items.value.map { item ->
                if (item.folderId in subIds && item.isTrashed) {
                    item.copy(isTrashed = false, trashedAtMillis = null)
                } else item
            }
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
        }
    }

    suspend fun emptyTrash(): Int {
        loadIfNeeded()
        return mutex.withLock {
            val trashedItems = _items.value.filter { it.isTrashed }
            val trashedFolderIds = _folders.value.filter { it.isTrashed }.map { it.id }.toSet()
            val internalFolderIds = _folders.value.filter { it.isInternal }.map { it.id }.toSet()
            trashedItems.forEach { item ->
                if (item.folderId !in internalFolderIds) {
                    excludedSafUris.add(item.uriString)
                }
            }
            val nextFolders = _folders.value.filterNot { it.id in trashedFolderIds }
            val nextItems = _items.value.filterNot { it.isTrashed || it.folderId in trashedFolderIds }
            val remainingUris = nextItems.map { it.uriString }.toSet()
            _folders.value = nextFolders
            _items.value = nextItems
            writeIndex(nextFolders, _tags.value, nextItems)
            deleteUnreferencedInternalFiles(trashedItems, remainingUris)
            trashedItems.size + trashedFolderIds.size
        }
    }

    private fun collectDescendantFolderIdsLocked(rootId: String): Set<String> {
        val out = linkedSetOf(rootId)
        var added = true
        while (added) {
            added = false
            _folders.value.forEach { f ->
                if (f.parentFolderId in out && out.add(f.id)) {
                    added = true
                }
            }
        }
        return out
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
            val subIds = collectDescendantFolderIdsLocked(folderId)
            val removedItems = _items.value.filter { it.folderId in subIds }
            subIds.forEach { sid ->
                val targetFolder = _folders.value.firstOrNull { it.id == sid }
                val treePrefix = targetFolder?.treeUri?.trim()?.takeIf { it.isNotEmpty() }
                if (treePrefix != null) {
                    excludedSafUris.removeAll { it == treePrefix || it.startsWith("$treePrefix/") }
                }
            }
            val nextFolders = _folders.value.filterNot { it.id in subIds }
            val nextItems = _items.value.filterNot { it.folderId in subIds }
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

    suspend fun createTag(
        name: String,
        colorHex: String? = null,
        parentTagName: String? = null,
        groupName: String? = null
    ) {
        loadIfNeeded()
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return
        if (_tags.value.any { it.name.equals(clean, ignoreCase = true) }) return
        val palette = StudioUnifiedPalette.colors30
        val color = colorHex ?: palette[(_tags.value.size * 3 + 12) % palette.size]
        val validParent = parentTagName?.trim()?.takeIf { p ->
            p.isNotEmpty() && _tags.value.any { it.name.equals(p, ignoreCase = true) }
        }
        val cleanGroup = groupName?.trim()?.take(28)?.takeIf { it.isNotEmpty() }
        val tag = OrganizerTag(
            id = "tag_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            name = clean,
            colorHex = color,
            parentTagName = validParent,
            groupName = cleanGroup
        )
        mutex.withLock {
            val next = _tags.value + tag
            _tags.value = next
            writeIndex(_folders.value, next, _items.value)
        }
    }

    suspend fun renameTag(oldName: String, newName: String) {
        loadIfNeeded()
        val clean = newName.trim().take(24)
        if (clean.isEmpty() || oldName == clean) return
        mutex.withLock {
            if (_tags.value.any { it.name.equals(clean, ignoreCase = true) && !it.name.equals(oldName, ignoreCase = true) }) {
                return@withLock
            }
            val nextTags = _tags.value.map { tag ->
                val renamedSelf = if (tag.name == oldName) tag.copy(name = clean) else tag
                if (renamedSelf.parentTagName == oldName) {
                    renamedSelf.copy(parentTagName = clean)
                } else {
                    renamedSelf
                }
            }
            val nextItems = _items.value.map { item ->
                if (oldName in item.tags) {
                    item.copy(tags = item.tags.map { if (it == oldName) clean else it }.distinct())
                } else item
            }
            _tags.value = nextTags
            _items.value = nextItems
            writeIndex(_folders.value, nextTags, nextItems)
        }
    }

    suspend fun setTagParent(tagName: String, parentTagName: String?): Boolean {
        loadIfNeeded()
        return mutex.withLock {
            if (wouldTagCreateCycle(_tags.value, tagName, parentTagName)) return@withLock false
            val resolvedParent = parentTagName?.let { p ->
                _tags.value.firstOrNull { it.name.equals(p, ignoreCase = true) }?.name
            }
            val nextTags = _tags.value.map {
                if (it.name == tagName) it.copy(parentTagName = resolvedParent) else it
            }
            _tags.value = nextTags
            writeIndex(_folders.value, nextTags, _items.value)
            true
        }
    }

    suspend fun setTagGroup(tagName: String, groupName: String?) {
        loadIfNeeded()
        val cleanGroup = groupName?.trim()?.take(28)?.takeIf { it.isNotEmpty() }
        mutex.withLock {
            val nextTags = _tags.value.map {
                if (it.name.equals(tagName, ignoreCase = true)) it.copy(groupName = cleanGroup) else it
            }
            _tags.value = nextTags
            writeIndex(_folders.value, nextTags, _items.value)
        }
    }

    suspend fun renameTagGroup(oldGroupName: String, newGroupName: String?) {
        loadIfNeeded()
        val cleanOld = oldGroupName.trim()
        if (cleanOld.isEmpty()) return
        val cleanNew = newGroupName?.trim()?.take(28)?.takeIf { it.isNotEmpty() }
        mutex.withLock {
            val nextTags = _tags.value.map {
                if (it.groupName.equals(cleanOld, ignoreCase = true)) it.copy(groupName = cleanNew) else it
            }
            _tags.value = nextTags
            writeIndex(_folders.value, nextTags, _items.value)
        }
    }

    suspend fun deleteTag(tagName: String) {
        loadIfNeeded()
        mutex.withLock {
            val removedTag = _tags.value.firstOrNull { it.name == tagName }
            val nextTags = _tags.value
                .filterNot { it.name == tagName }
                .map { t ->
                    if (t.parentTagName == tagName) t.copy(parentTagName = removedTag?.parentTagName) else t
                }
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

    // --- Character Mini Reference Libraries (synced with Characters tab & Folders -> Personajes) ---

    suspend fun syncCharacterLibraries(characters: List<Pair<String, String>>) {
        loadIfNeeded()
        mutex.withLock {
            val existingById = _characterLibraries.value.associateBy { it.characterId }
            var changed = false
            val nextList = _characterLibraries.value.toMutableList()
            characters.forEach { (charId, charName) ->
                if (charId.isBlank()) return@forEach
                val cleanName = charName.trim()
                val cur = existingById[charId]
                if (cur == null) {
                    nextList.add(
                        CharacterRefLibrary(
                            characterId = charId,
                            characterName = cleanName,
                            tags = defaultCharacterRefTags()
                        )
                    )
                    changed = true
                } else if (cleanName.isNotEmpty() && cur.characterName != cleanName) {
                    val idx = nextList.indexOfFirst { it.characterId == charId }
                    if (idx >= 0) {
                        nextList[idx] = cur.copy(characterName = cleanName)
                        changed = true
                    }
                }
            }
            if (changed) {
                _characterLibraries.value = nextList
                writeIndex(_folders.value, _tags.value, _items.value, nextList)
            }
        }
    }

    suspend fun createCharacterRefTag(characterId: String, name: String, colorHex: String? = null) {
        loadIfNeeded()
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return
        mutex.withLock {
            val palette = StudioUnifiedPalette.colors30
            val nextList = upsertCharacterLibraryLocked(characterId) { lib ->
                if (lib.tags.any { it.name.equals(clean, ignoreCase = true) }) {
                    lib
                } else {
                    val chosenHex = colorHex ?: palette[(lib.tags.size * 5 + 7) % palette.size]
                    lib.copy(
                        tags = lib.tags + CharacterRefTag(
                            id = "crtag_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                            name = clean,
                            colorHex = chosenHex
                        )
                    )
                }
            }
            _characterLibraries.value = nextList
            writeIndex(_folders.value, _tags.value, _items.value, nextList)
        }
    }

    suspend fun deleteCharacterRefTag(characterId: String, tagId: String) {
        loadIfNeeded()
        mutex.withLock {
            val nextList = upsertCharacterLibraryLocked(characterId) { lib ->
                lib.copy(
                    tags = lib.tags.filterNot { it.id == tagId },
                    items = lib.items.map { item ->
                        if (tagId in item.tagIds) item.copy(tagIds = item.tagIds - tagId) else item
                    }
                )
            }
            _characterLibraries.value = nextList
            writeIndex(_folders.value, _tags.value, _items.value, nextList)
        }
    }

    suspend fun addCharacterRefPhotos(
        characterId: String,
        uris: List<Uri>,
        characterNameHint: String = "",
        initialTagIds: List<String> = emptyList()
    ): Result<Int> = runCatching {
        loadIfNeeded()
        if (uris.isEmpty()) return@runCatching 0
        val now = System.currentTimeMillis()
        val imported = withContext(Dispatchers.IO) {
            uris.mapIndexedNotNull { idx, uri ->
                val id = "cref_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "jpg")
                val outFile = File(charRefsDir, "$id.$ext")
                val label = resolveUriDisplayName(uri) ?: "Ref ${idx + 1}"
                try {
                    val ok = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (ok && outFile.length() > 0L) {
                        CharacterRefItem(
                            id = id,
                            uriString = Uri.fromFile(outFile).toString(),
                            displayName = label,
                            addedAtMillis = now + (uris.size - idx).toLong()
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
                val nextList = upsertCharacterLibraryLocked(characterId, characterNameHint) { lib ->
                    val validTagIds = initialTagIds.filter { tid -> lib.tags.any { it.id == tid } }.distinct()
                    val tagged = if (validTagIds.isEmpty()) imported else imported.map { it.copy(tagIds = validTagIds) }
                    lib.copy(items = tagged + lib.items)
                }
                _characterLibraries.value = nextList
                writeIndex(_folders.value, _tags.value, _items.value, nextList)
            }
        }
        imported.size
    }

    suspend fun addCharacterRefFromOrganizerItems(
        characterId: String,
        sourceItems: List<OrganizedImageItem>,
        characterNameHint: String = "",
        initialTagIds: List<String> = emptyList()
    ): Int {
        if (sourceItems.isEmpty()) return 0
        loadIfNeeded()
        val now = System.currentTimeMillis()
        val copied = withContext(Dispatchers.IO) {
            sourceItems.mapIndexedNotNull { idx, src ->
                val srcUri = Uri.parse(src.uriString)
                val id = "cref_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val ext = if (srcUri.scheme == "file" && !srcUri.path.isNullOrBlank()) {
                    ImageFormatUtils.resolveExtensionForPath(srcUri.path!!, fallback = "jpg")
                } else {
                    ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, srcUri, fallback = "jpg")
                }
                val outFile = File(charRefsDir, "$id.$ext")
                val ok = runCatching {
                    if (srcUri.scheme == "file" && !srcUri.path.isNullOrBlank()) {
                        val f = File(srcUri.path!!)
                        if (f.exists()) {
                            f.copyTo(outFile, overwrite = true)
                            true
                        } else false
                    } else {
                        appContext.contentResolver.openInputStream(srcUri)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                            true
                        } ?: false
                    }
                }.getOrDefault(false)
                if (ok && outFile.exists() && outFile.length() > 0L) {
                    CharacterRefItem(
                        id = id,
                        uriString = Uri.fromFile(outFile).toString(),
                        displayName = src.displayName,
                        addedAtMillis = now + idx
                    )
                } else {
                    outFile.delete()
                    null
                }
            }
        }
        if (copied.isNotEmpty()) {
            mutex.withLock {
                val nextList = upsertCharacterLibraryLocked(characterId, characterNameHint) { lib ->
                    val validTagIds = initialTagIds.filter { tid -> lib.tags.any { it.id == tid } }.distinct()
                    val tagged = if (validTagIds.isEmpty()) copied else copied.map { it.copy(tagIds = validTagIds) }
                    lib.copy(items = tagged + lib.items)
                }
                _characterLibraries.value = nextList
                writeIndex(_folders.value, _tags.value, _items.value, nextList)
            }
        }
        return copied.size
    }

    suspend fun toggleCharacterRefTag(characterId: String, itemId: String, tagId: String) {
        loadIfNeeded()
        mutex.withLock {
            val nextList = upsertCharacterLibraryLocked(characterId) { lib ->
                lib.copy(
                    items = lib.items.map { item ->
                        if (item.id != itemId) item
                        else {
                            val nextTags = if (tagId in item.tagIds) item.tagIds - tagId else item.tagIds + tagId
                            item.copy(tagIds = nextTags)
                        }
                    }
                )
            }
            _characterLibraries.value = nextList
            writeIndex(_folders.value, _tags.value, _items.value, nextList)
        }
    }

    suspend fun deleteCharacterRefItem(characterId: String, itemId: String) {
        loadIfNeeded()
        mutex.withLock {
            val removedUri = _characterLibraries.value
                .firstOrNull { it.characterId == characterId }
                ?.items
                ?.firstOrNull { it.id == itemId }
                ?.uriString
            val nextList = upsertCharacterLibraryLocked(characterId) { lib ->
                lib.copy(items = lib.items.filterNot { it.id == itemId })
            }
            _characterLibraries.value = nextList
            writeIndex(_folders.value, _tags.value, _items.value, nextList)
            if (removedUri != null) {
                val stillUsed = nextList.any { lib -> lib.items.any { it.uriString == removedUri } }
                if (!stillUsed) {
                    val uri = Uri.parse(removedUri)
                    if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                        val charCanonical = charRefsDir.canonicalPath + File.separator
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val f = File(uri.path!!)
                                if (f.canonicalPath.startsWith(charCanonical)) f.delete()
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun updateCharacterRefLibraryMeta(
        characterId: String,
        customAccentHex: String?,
        note: String
    ) {
        loadIfNeeded()
        mutex.withLock {
            val nextList = upsertCharacterLibraryLocked(characterId) { lib ->
                lib.copy(
                    customAccentHex = customAccentHex,
                    note = note.take(400)
                )
            }
            _characterLibraries.value = nextList
            writeIndex(_folders.value, _tags.value, _items.value, nextList)
        }
    }

    private fun defaultCharacterRefTags(): List<CharacterRefTag> = emptyList()

    private fun upsertCharacterLibraryLocked(
        characterId: String,
        nameHint: String = "",
        transform: (CharacterRefLibrary) -> CharacterRefLibrary
    ): List<CharacterRefLibrary> {
        val list = _characterLibraries.value
        val idx = list.indexOfFirst { it.characterId == characterId }
        return if (idx >= 0) {
            list.mapIndexed { i, lib ->
                if (i == idx) transform(lib) else lib
            }
        } else {
            val created = transform(
                CharacterRefLibrary(
                    characterId = characterId,
                    characterName = nameHint.trim(),
                    tags = defaultCharacterRefTags()
                )
            )
            list + created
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
        val excludedSafUris: Set<String> = emptySet(),
        val characterLibraries: List<CharacterRefLibrary> = emptyList()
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
                            coverUriString = o.optString("coverUriString", "").takeIf { it.isNotBlank() },
                            parentFolderId = o.optString("parentFolderId", "").takeIf { it.isNotBlank() },
                            isTrashed = o.optBoolean("isTrashed", false),
                            trashedAtMillis = o.optLong("trashedAtMillis", 0L).takeIf { it > 0L }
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
                            colorHex = o.optString("colorHex", "#38A3D1"),
                            parentTagName = o.optString("parentTagName", "").takeIf { it.isNotBlank() },
                            groupName = o.optString("groupName", "").takeIf { it.isNotBlank() }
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
                            addedAtMillis = o.optLong("addedAtMillis", 0L),
                            isTrashed = o.optBoolean("isTrashed", false),
                            trashedAtMillis = o.optLong("trashedAtMillis", 0L).takeIf { it > 0L }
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
            val cArr = root.optJSONArray("characterLibraries") ?: JSONArray()
            val charLibs = buildList {
                for (i in 0 until cArr.length()) {
                    val o = cArr.optJSONObject(i) ?: continue
                    val charId = o.optString("characterId").takeIf { it.isNotBlank() } ?: continue
                    val tagArr = o.optJSONArray("tags") ?: JSONArray()
                    val libTags = buildList {
                        for (t in 0 until tagArr.length()) {
                            val to = tagArr.optJSONObject(t) ?: continue
                            add(
                                CharacterRefTag(
                                    id = to.optString("id"),
                                    name = to.optString("name"),
                                    colorHex = to.optString("colorHex", "#E85D4A")
                                )
                            )
                        }
                    }
                    val itemArr = o.optJSONArray("items") ?: JSONArray()
                    val libItems = buildList {
                        for (m in 0 until itemArr.length()) {
                            val io = itemArr.optJSONObject(m) ?: continue
                            val tids = buildList {
                                val tia = io.optJSONArray("tagIds") ?: JSONArray()
                                for (k in 0 until tia.length()) {
                                    val tv = tia.optString(k)
                                    if (tv.isNotBlank()) add(tv)
                                }
                            }
                            add(
                                CharacterRefItem(
                                    id = io.optString("id"),
                                    uriString = io.optString("uriString"),
                                    displayName = io.optString("displayName", "Ref"),
                                    tagIds = tids,
                                    addedAtMillis = io.optLong("addedAtMillis", 0L)
                                )
                            )
                        }
                    }
                    add(
                        CharacterRefLibrary(
                            characterId = charId,
                            characterName = o.optString("characterName", ""),
                            tags = libTags,
                            items = libItems,
                            customAccentHex = o.optString("customAccentHex", "").takeIf { it.isNotBlank() },
                            note = o.optString("note", "")
                        )
                    )
                }
            }
            OrganizerState(folders, tags, items, excludedSet, charLibs)
        }.getOrElse {
            OrganizerState(emptyList(), defaultTags, emptyList(), emptySet(), emptyList())
        }
    }

    private suspend fun writeIndex(
        folders: List<OrganizerFolder>,
        tags: List<OrganizerTag>,
        items: List<OrganizedImageItem>,
        characterLibraries: List<CharacterRefLibrary> = _characterLibraries.value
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
                    f.parentFolderId?.let { put("parentFolderId", it) }
                    if (f.isTrashed) put("isTrashed", true)
                    f.trashedAtMillis?.let { put("trashedAtMillis", it) }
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
                    t.parentTagName?.let { put("parentTagName", it) }
                    t.groupName?.let { put("groupName", it) }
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
                    if (item.isTrashed) put("isTrashed", true)
                    item.trashedAtMillis?.let { put("trashedAtMillis", it) }
                }
            )
        }
        val cArr = JSONArray()
        characterLibraries.forEach { lib ->
            cArr.put(
                JSONObject().apply {
                    put("characterId", lib.characterId)
                    put("characterName", lib.characterName)
                    lib.customAccentHex?.let { put("customAccentHex", it) }
                    if (lib.note.isNotBlank()) put("note", lib.note)
                    put(
                        "tags",
                        JSONArray().apply {
                            lib.tags.forEach { t ->
                                put(
                                    JSONObject().apply {
                                        put("id", t.id)
                                        put("name", t.name)
                                        put("colorHex", t.colorHex)
                                    }
                                )
                            }
                        }
                    )
                    put(
                        "items",
                        JSONArray().apply {
                            lib.items.forEach { it ->
                                put(
                                    JSONObject().apply {
                                        put("id", it.id)
                                        put("uriString", it.uriString)
                                        put("displayName", it.displayName)
                                        put("tagIds", JSONArray(it.tagIds))
                                        put("addedAtMillis", it.addedAtMillis)
                                    }
                                )
                            }
                        }
                    )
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
            if (characterLibraries.isNotEmpty()) {
                put("characterLibraries", cArr)
            }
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
