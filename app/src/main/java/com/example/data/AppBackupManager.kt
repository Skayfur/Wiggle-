package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class StoragePathSummary(
    val filesDirPath: String,
    val totalBytes: Long,
    val fileCount: Int
)

data class BackupExportResult(
    val fileCount: Int,
    val totalBytes: Long
)

data class BackupRestoreResult(
    val restoredFiles: Int
)

/**
 * Full-workspace `.zip` backup & restore for Wiggle (`filesDir` JSONs, imported images,
 * FBX models, fonts, DataStore preferences, and SharedPreferences).
 *
 * Tokenizes absolute `filesDir` paths (both raw and JSON-escaped `\/`) inside `.json`
 * files during export and detokenizes them during restore so backups survive reinstall
 * or migration across devices/Android versions cleanly.
 */
object AppBackupManager {
    private const val TOKEN_FILES_DIR_RAW = "{{WIGGLE_FILES_DIR_RAW}}"
    private const val TOKEN_FILES_DIR_JSON = "{{WIGGLE_FILES_DIR_JSON}}"
    private const val MANIFEST_ENTRY = "manifest.json"

    suspend fun getStorageSummary(context: Context): StoragePathSummary = withContext(Dispatchers.IO) {
        val dir = context.filesDir
        var count = 0
        var bytes = 0L
        dir.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".tmp") }
            .forEach { f ->
                count++
                bytes += f.length()
            }
        StoragePathSummary(
            filesDirPath = dir.absolutePath,
            totalBytes = bytes,
            fileCount = count
        )
    }

    suspend fun exportBackupZip(
        context: Context,
        destinationUri: Uri,
        appVersionName: String = "1.3.4"
    ): Result<BackupExportResult> = runCatching {
        withContext(Dispatchers.IO) {
            val filesDir = context.filesDir
            val rawRoot = filesDir.absolutePath
            val jsonEscapedRoot = rawRoot.replace("/", "\\/")
            var exportedCount = 0
            var totalBytes = 0L

            val outStream = context.contentResolver.openOutputStream(destinationUri)
                ?: error("Cannot open destination URI for backup")

            ZipOutputStream(BufferedOutputStream(outStream)).use { zos ->
                // 1. Write manifest.json
                val manifest = JSONObject().apply {
                    put("app", "Wiggle")
                    put("version", appVersionName)
                    put("exportedAtMillis", System.currentTimeMillis())
                    put("originalFilesDir", rawRoot)
                }.toString().toByteArray(Charsets.UTF_8)
                zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zos.write(manifest)
                zos.closeEntry()

                // 2. Write filesDir contents under "files/"
                filesDir.walkTopDown()
                    .filter { it.isFile && !it.name.endsWith(".tmp") }
                    .forEach { file ->
                        val rel = file.relativeTo(filesDir).invariantSeparatorsPath
                        val entryName = "files/$rel"
                        zos.putNextEntry(ZipEntry(entryName))
                        val bytesWritten = if (file.extension.equals("json", ignoreCase = true)) {
                            val text = file.readText(Charsets.UTF_8)
                            val tokenized = tokenizeJsonText(text, rawRoot, jsonEscapedRoot)
                            val outBytes = tokenized.toByteArray(Charsets.UTF_8)
                            zos.write(outBytes)
                            outBytes.size.toLong()
                        } else {
                            file.inputStream().use { input ->
                                input.copyTo(zos)
                            }
                        }
                        zos.closeEntry()
                        exportedCount++
                        totalBytes += bytesWritten
                    }

                // 3. Write SharedPreferences under "shared_prefs/"
                val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
                if (prefsDir.exists() && prefsDir.isDirectory) {
                    prefsDir.listFiles()
                        ?.filter { it.isFile && it.name.endsWith(".xml") }
                        ?.forEach { prefFile ->
                            zos.putNextEntry(ZipEntry("shared_prefs/${prefFile.name}"))
                            val written = prefFile.inputStream().use { input -> input.copyTo(zos) }
                            zos.closeEntry()
                            exportedCount++
                            totalBytes += written
                        }
                }
            }

            BackupExportResult(fileCount = exportedCount, totalBytes = totalBytes)
        }
    }

    suspend fun restoreBackupZip(
        context: Context,
        sourceUri: Uri
    ): Result<BackupRestoreResult> = runCatching {
        withContext(Dispatchers.IO) {
            val filesDir = context.filesDir
            val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs").apply { mkdirs() }
            val filesCanonicalRoot = filesDir.canonicalPath + File.separator
            val prefsCanonicalRoot = prefsDir.canonicalPath + File.separator

            val tempStageDir = File(context.cacheDir, "wiggle_restore_stage").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val stageCanonicalRoot = tempStageDir.canonicalPath + File.separator

            try {
                var originalFilesDirFromManifest: String? = null
                var hasWiggleContent = false
                var restoredCount = 0

                val inStream = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Cannot open backup ZIP file")

                ZipInputStream(BufferedInputStream(inStream)).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (entry.isDirectory) {
                            zis.closeEntry()
                            continue
                        }
                        val name = entry.name.replace('\\', '/')
                        if (name == MANIFEST_ENTRY) {
                            hasWiggleContent = true
                            val bytes = zis.readBytes()
                            runCatching {
                                val obj = JSONObject(String(bytes, Charsets.UTF_8))
                                originalFilesDirFromManifest = obj.optString("originalFilesDir").takeIf { it.isNotBlank() }
                            }
                            zis.closeEntry()
                            continue
                        }

                        if (!name.startsWith("files/") && !name.startsWith("shared_prefs/")) {
                            zis.closeEntry()
                            continue
                        }
                        hasWiggleContent = true

                        val stagedFile = File(tempStageDir, name)
                        // Strict canonical path traversal / Zip-Slip guard
                        if (!stagedFile.canonicalPath.startsWith(stageCanonicalRoot)) {
                            error("Unsafe ZIP entry path rejected: $name")
                        }
                        stagedFile.parentFile?.mkdirs()
                        stagedFile.outputStream().use { out ->
                            zis.copyTo(out)
                        }
                        zis.closeEntry()
                    }
                }

                if (!hasWiggleContent) {
                    error("Selected ZIP is not a valid Wiggle backup archive")
                }

                val targetRawRoot = filesDir.absolutePath
                val targetJsonRoot = targetRawRoot.replace("/", "\\/")
                val oldRawRoot = originalFilesDirFromManifest
                val oldJsonRoot = oldRawRoot?.replace("/", "\\/")

                // Copy staged files into filesDir cleanly
                val stagedFilesRoot = File(tempStageDir, "files")
                if (stagedFilesRoot.exists()) {
                    stagedFilesRoot.walkTopDown().filter { it.isFile }.forEach { src ->
                        val rel = src.relativeTo(stagedFilesRoot).invariantSeparatorsPath
                        val dst = File(filesDir, rel)
                        if (!dst.canonicalPath.startsWith(filesCanonicalRoot)) {
                            error("Unsafe restore destination rejected: $rel")
                        }
                        dst.parentFile?.mkdirs()
                        if (dst.extension.equals("json", ignoreCase = true)) {
                            val text = src.readText(Charsets.UTF_8)
                            val restoredText = detokenizeJsonText(
                                text = text,
                                targetRawRoot = targetRawRoot,
                                targetJsonRoot = targetJsonRoot,
                                oldRawRoot = oldRawRoot,
                                oldJsonRoot = oldJsonRoot
                            )
                            dst.writeText(restoredText, Charsets.UTF_8)
                        } else {
                            src.copyTo(dst, overwrite = true)
                        }
                        restoredCount++
                    }
                }

                val stagedPrefsRoot = File(tempStageDir, "shared_prefs")
                if (stagedPrefsRoot.exists()) {
                    stagedPrefsRoot.listFiles()?.filter { it.isFile && it.name.endsWith(".xml") }?.forEach { src ->
                        val dst = File(prefsDir, src.name)
                        if (!dst.canonicalPath.startsWith(prefsCanonicalRoot)) {
                            error("Unsafe preference path rejected: ${src.name}")
                        }
                        src.copyTo(dst, overwrite = true)
                        restoredCount++
                    }
                }

                BackupRestoreResult(restoredFiles = restoredCount)
            } finally {
                tempStageDir.deleteRecursively()
            }
        }
    }

    internal fun tokenizeJsonText(text: String, rawRoot: String, jsonEscapedRoot: String): String {
        var out = text
        if (jsonEscapedRoot != rawRoot) {
            out = out.replace(jsonEscapedRoot, TOKEN_FILES_DIR_JSON)
        }
        out = out.replace(rawRoot, TOKEN_FILES_DIR_RAW)
        return out
    }

    internal fun detokenizeJsonText(
        text: String,
        targetRawRoot: String,
        targetJsonRoot: String,
        oldRawRoot: String? = null,
        oldJsonRoot: String? = null
    ): String {
        var out = text
            .replace(TOKEN_FILES_DIR_JSON, targetJsonRoot)
            .replace(TOKEN_FILES_DIR_RAW, targetRawRoot)
        if (!oldJsonRoot.isNullOrBlank() && oldJsonRoot != targetJsonRoot) {
            out = out.replace(oldJsonRoot, targetJsonRoot)
        }
        if (!oldRawRoot.isNullOrBlank() && oldRawRoot != targetRawRoot) {
            out = out.replace(oldRawRoot, targetRawRoot)
        }
        return out
    }
}
