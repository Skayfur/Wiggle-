package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.CommissionAttachment
import com.example.model.CommissionChecklistItem
import com.example.model.CommissionItem
import com.example.model.CommissionNoteEntry
import com.example.model.CommissionPaymentStatus
import com.example.model.CommissionStatus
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

/**
 * Local durable store for Artist Commissions (`wiggle_commissions.json` + `commissions_media/`
 * inside `filesDir` so [AppBackupManager] backs up & restores all commissions + WIPs seamlessly).
 */
class CommissionsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "wiggle_commissions.json")
    private val mediaDir = File(appContext.filesDir, "commissions_media")
    private val writeMutex = Mutex()

    @Volatile
    private var hasLoaded = false

    private val _commissions = MutableStateFlow<List<CommissionItem>>(emptyList())
    val commissions: StateFlow<List<CommissionItem>> = _commissions.asStateFlow()

    private val _studioChecklist = MutableStateFlow<List<CommissionChecklistItem>>(emptyList())
    val studioChecklist: StateFlow<List<CommissionChecklistItem>> = _studioChecklist.asStateFlow()

    suspend fun loadIfNeeded() {
        if (hasLoaded) return
        writeMutex.withLock {
            if (hasLoaded) return@withLock
            val (loadedItems, loadedChecklist) = readFromDisk()
            _commissions.value = loadedItems
            _studioChecklist.value = loadedChecklist
            hasLoaded = true
        }
    }

    suspend fun reloadFromDisk() {
        writeMutex.withLock {
            val (loadedItems, loadedChecklist) = readFromDisk()
            _commissions.value = loadedItems
            _studioChecklist.value = loadedChecklist
            hasLoaded = true
        }
    }

    suspend fun upsertCommission(item: CommissionItem) {
        loadIfNeeded()
        writeMutex.withLock {
            val stamped = item.copy(updatedAtMillis = System.currentTimeMillis())
            val current = _commissions.value.toMutableList()
            val idx = current.indexOfFirst { it.id == stamped.id }
            if (idx >= 0) {
                current[idx] = stamped
            } else {
                current.add(0, stamped)
            }
            _commissions.value = current
            persistToDisk(current, _studioChecklist.value)
            pruneUnreferencedMediaLocked(current)
        }
    }

    suspend fun moveCommissionStatus(id: String, nextStatus: CommissionStatus) {
        loadIfNeeded()
        writeMutex.withLock {
            val current = _commissions.value
            var changed = false
            val updated = current.map { item ->
                if (item.id == id && item.status != nextStatus) {
                    changed = true
                    item.copy(status = nextStatus, updatedAtMillis = System.currentTimeMillis())
                } else {
                    item
                }
            }
            if (changed) {
                _commissions.value = updated
                persistToDisk(updated, _studioChecklist.value)
            }
        }
    }

    suspend fun deleteCommission(id: String) {
        loadIfNeeded()
        writeMutex.withLock {
            val updated = _commissions.value.filterNot { it.id == id }
            _commissions.value = updated
            persistToDisk(updated, _studioChecklist.value)
            pruneUnreferencedMediaLocked(updated)
        }
    }

    suspend fun updateStudioChecklist(next: List<CommissionChecklistItem>) {
        loadIfNeeded()
        writeMutex.withLock {
            _studioChecklist.value = next
            persistToDisk(_commissions.value, next)
        }
    }

    suspend fun importAttachmentUris(
        uris: List<Uri>,
        isWip: Boolean = false
    ): List<CommissionAttachment> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        mediaDir.mkdirs()
        uris.mapNotNull { uri ->
            runCatching {
                val mime = appContext.contentResolver.getType(uri).orEmpty()
                val ext = when {
                    mime.contains("png", true) -> "png"
                    mime.contains("webp", true) -> "webp"
                    mime.contains("gif", true) -> "gif"
                    else -> "jpg"
                }
                val dst = File(mediaDir, "comm_${UUID.randomUUID()}.$ext")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    dst.outputStream().use { output -> input.copyTo(output) }
                } ?: return@mapNotNull null
                if (!dst.exists() || dst.length() <= 0L) {
                    dst.delete()
                    return@mapNotNull null
                }
                CommissionAttachment(
                    id = UUID.randomUUID().toString(),
                    filePath = dst.absolutePath,
                    isWip = isWip,
                    addedAtMillis = System.currentTimeMillis()
                )
            }.getOrNull()
        }
    }

    private suspend fun readFromDisk(): Pair<List<CommissionItem>, List<CommissionChecklistItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!storeFile.exists()) return@runCatching emptyList<CommissionItem>() to emptyList()
            val root = JSONObject(storeFile.readText())
            val arr = root.optJSONArray("items")
            val parsedItems = if (arr != null) {
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { parseCommissionJson(it)?.let(::add) }
                    }
                }
            } else emptyList()

            val studioArr = root.optJSONArray("studioChecklist")
            val parsedChecklist = if (studioArr != null) {
                buildList {
                    for (i in 0 until studioArr.length()) {
                        studioArr.optJSONObject(i)?.let { s ->
                            val label = s.optString("label")
                            if (label.isNotBlank()) {
                                add(
                                    CommissionChecklistItem(
                                        id = s.optString("id").ifBlank { UUID.randomUUID().toString() },
                                        label = label,
                                        isDone = s.optBoolean("isDone", false)
                                    )
                                )
                            }
                        }
                    }
                }
            } else emptyList()

            parsedItems to parsedChecklist
        }.getOrDefault(emptyList<CommissionItem>() to emptyList())
    }

    private suspend fun persistToDisk(
        items: List<CommissionItem>,
        studioChecklist: List<CommissionChecklistItem>
    ) = withContext(Dispatchers.IO) {
        runCatching {
            storeFile.parentFile?.mkdirs()
            val arr = JSONArray()
            items.forEach { arr.put(serializeCommissionJson(it)) }
            val studioArr = JSONArray()
            studioChecklist.forEach { task ->
                studioArr.put(JSONObject().apply {
                    put("id", task.id)
                    put("label", task.label)
                    put("isDone", task.isDone)
                })
            }
            val root = JSONObject().apply {
                put("version", 2)
                put("items", arr)
                put("studioChecklist", studioArr)
            }
            val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
            tmp.writeText(root.toString())
            if (storeFile.exists()) storeFile.delete()
            tmp.renameTo(storeFile)
        }
    }

    private fun pruneUnreferencedMediaLocked(items: List<CommissionItem>) {
        if (!mediaDir.exists()) return
        val referenced = items.asSequence()
            .flatMap { it.attachments.asSequence() }
            .map { it.filePath }
            .toSet()
        mediaDir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in referenced) {
                runCatching { file.delete() }
            }
        }
    }

    private fun serializeCommissionJson(item: CommissionItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("title", item.title)
        put("clientName", item.clientName)
        put("contactNotes", item.contactNotes)
        put("commissionType", item.commissionType)
        put("scopeDescription", item.scopeDescription)
        put("status", item.status.name)
        put("paymentStatus", item.paymentStatus.name)
        put("currency", item.currency)
        put("totalFee", item.totalFee)
        put("depositAmount", item.depositAmount)
        if (item.dueDateMillis != null) {
            put("dueDateMillis", item.dueDateMillis)
        } else {
            put("dueDateMillis", JSONObject.NULL)
        }
        put("createdAtMillis", item.createdAtMillis)
        put("updatedAtMillis", item.updatedAtMillis)

        put("checklist", JSONArray().apply {
            item.checklist.forEach { step ->
                put(JSONObject().apply {
                    put("id", step.id)
                    put("label", step.label)
                    put("isDone", step.isDone)
                })
            }
        })
        put("attachments", JSONArray().apply {
            item.attachments.forEach { att ->
                put(JSONObject().apply {
                    put("id", att.id)
                    put("filePath", att.filePath)
                    put("label", att.label)
                    put("isWip", att.isWip)
                    put("addedAtMillis", att.addedAtMillis)
                })
            }
        })
        put("notesHistory", JSONArray().apply {
            item.notesHistory.forEach { note ->
                put(JSONObject().apply {
                    put("id", note.id)
                    put("text", note.text)
                    put("createdAtMillis", note.createdAtMillis)
                })
            }
        })
    }

    private fun parseCommissionJson(obj: JSONObject): CommissionItem? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val checklistArr = obj.optJSONArray("checklist")
        val checklist = if (checklistArr != null) {
            buildList {
                for (i in 0 until checklistArr.length()) {
                    checklistArr.optJSONObject(i)?.let { s ->
                        val label = s.optString("label")
                        if (label.isNotBlank()) {
                            add(
                                CommissionChecklistItem(
                                    id = s.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    label = label,
                                    isDone = s.optBoolean("isDone", false)
                                )
                            )
                        }
                    }
                }
            }
        } else emptyList()

        val attArr = obj.optJSONArray("attachments")
        val attachments = if (attArr != null) {
            buildList {
                for (i in 0 until attArr.length()) {
                    attArr.optJSONObject(i)?.let { a ->
                        val path = a.optString("filePath")
                        if (path.isNotBlank()) {
                            add(
                                CommissionAttachment(
                                    id = a.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    filePath = path,
                                    label = a.optString("label", ""),
                                    isWip = a.optBoolean("isWip", false),
                                    addedAtMillis = a.optLong("addedAtMillis", 0L)
                                )
                            )
                        }
                    }
                }
            }
        } else emptyList()

        val notesArr = obj.optJSONArray("notesHistory")
        val notes = if (notesArr != null) {
            buildList {
                for (i in 0 until notesArr.length()) {
                    notesArr.optJSONObject(i)?.let { n ->
                        val txt = n.optString("text")
                        if (txt.isNotBlank()) {
                            add(
                                CommissionNoteEntry(
                                    id = n.optString("id").ifBlank { UUID.randomUUID().toString() },
                                    text = txt,
                                    createdAtMillis = n.optLong("createdAtMillis", 0L)
                                )
                            )
                        }
                    }
                }
            }
        } else emptyList()

        val dueVal = if (obj.isNull("dueDateMillis")) null else obj.optLong("dueDateMillis", -1L).takeIf { it > 0L }

        return CommissionItem(
            id = id,
            title = obj.optString("title", ""),
            clientName = obj.optString("clientName", ""),
            contactNotes = obj.optString("contactNotes", ""),
            commissionType = obj.optString("commissionType", ""),
            scopeDescription = obj.optString("scopeDescription", ""),
            status = CommissionStatus.fromKey(obj.optString("status")),
            paymentStatus = CommissionPaymentStatus.fromKey(obj.optString("paymentStatus")),
            currency = obj.optString("currency", "USD").ifBlank { "USD" },
            totalFee = obj.optDouble("totalFee", 0.0).takeIf { it.isFinite() } ?: 0.0,
            depositAmount = obj.optDouble("depositAmount", 0.0).takeIf { it.isFinite() } ?: 0.0,
            dueDateMillis = dueVal,
            checklist = checklist,
            attachments = attachments,
            notesHistory = notes,
            createdAtMillis = obj.optLong("createdAtMillis", 0L),
            updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
        )
    }
}
