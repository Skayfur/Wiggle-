package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.example.model.CharacterCardItem
import com.example.model.CharacterColorSwatch
import com.example.model.CharacterImageFraming
import com.example.model.CharacterLibraryWorkspace
import com.example.model.DEFAULT_CHARACTER_PALETTE_HEX
import com.example.model.MAX_CHARACTER_COLORS
import com.example.model.MAX_CHARACTER_IMAGES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

data class CharacterLibraryState(
    val libraries: List<CharacterLibraryWorkspace>,
    val activeLibraryId: String,
    val activeCardId: String
)

class CharacterCardsRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val dataFile = File(appContext.filesDir, "wiggle_characters_v1.json")
    private val imagesDir = File(appContext.filesDir, "character_images")

    suspend fun loadState(): CharacterLibraryState = withContext(Dispatchers.IO) {
        runCatching {
            if (!dataFile.exists()) return@withContext createInitialState()
            val obj = JSONObject(dataFile.readText())
            val libsArr = obj.optJSONArray("libraries") ?: return@withContext createInitialState()
            val libs = buildList {
                for (i in 0 until libsArr.length()) {
                    val lo = libsArr.optJSONObject(i) ?: continue
                    val cardsArr = lo.optJSONArray("cards")
                    val cards = if (cardsArr != null) {
                        buildList {
                            for (c in 0 until cardsArr.length()) {
                                val co = cardsArr.optJSONObject(c) ?: continue
                                val swArr = co.optJSONArray("swatches")
                                val swatches = if (swArr != null) {
                                    buildList {
                                        for (s in 0 until swArr.length()) {
                                            val so = swArr.optJSONObject(s) ?: continue
                                            val hex = so.optString("hex", "").trim()
                                            if (hex.startsWith("#") && (hex.length == 7 || hex.length == 9)) {
                                                add(
                                                    CharacterColorSwatch(
                                                        id = so.optString("id", "sw_${UUID.randomUUID().toString().take(8)}"),
                                                        hex = hex.uppercase(),
                                                        isLocked = so.optBoolean("isLocked", false)
                                                    )
                                                )
                                            }
                                        }
                                    }.take(MAX_CHARACTER_COLORS)
                                } else {
                                    emptyList()
                                }
                                val legacyImgPath = co.optString("imagePath", "")
                                    .takeIf { it.isNotBlank() && File(it).exists() }
                                val imgPathsArr = co.optJSONArray("imagePaths")
                                val loadedPaths = if (imgPathsArr != null) {
                                    buildList {
                                        for (p in 0 until imgPathsArr.length()) {
                                            val candidate = imgPathsArr.optString(p, "").trim()
                                            if (candidate.isNotBlank() && File(candidate).exists()) {
                                                add(candidate)
                                            }
                                        }
                                    }.take(MAX_CHARACTER_IMAGES)
                                } else {
                                    emptyList()
                                }.ifEmpty { listOfNotNull(legacyImgPath) }
                                val safeImgIdx = if (loadedPaths.isEmpty()) {
                                    0
                                } else {
                                    co.optInt("activeImageIndex", 0).coerceIn(0, loadedPaths.lastIndex)
                                }
                                val framingsObj = co.optJSONObject("imageFramings")
                                val loadedFramings = if (framingsObj != null) {
                                    buildMap {
                                        val keys = framingsObj.keys()
                                        while (keys.hasNext()) {
                                            val pathKey = keys.next()
                                            if (pathKey !in loadedPaths) continue
                                            val fo = framingsObj.optJSONObject(pathKey) ?: continue
                                            put(
                                                pathKey,
                                                CharacterImageFraming(
                                                    zoom = fo.optDouble("zoom", 1.0).toFloat().coerceIn(0.45f, 5.0f),
                                                    panFracX = fo.optDouble("panFracX", 0.0).toFloat().coerceIn(-2f, 2f),
                                                    panFracY = fo.optDouble("panFracY", 0.0).toFloat().coerceIn(-2f, 2f),
                                                    fitInside = fo.optBoolean("fitInside", false)
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    emptyMap()
                                }
                                add(
                                    CharacterCardItem(
                                        id = co.optString("id", "char_${UUID.randomUUID().toString().take(8)}"),
                                        name = co.optString("name", ""),
                                        description = co.optString("description", ""),
                                        imagePath = loadedPaths.getOrNull(safeImgIdx),
                                        imagePaths = loadedPaths,
                                        activeImageIndex = safeImgIdx,
                                        imageFramings = loadedFramings,
                                        swatches = swatches.ifEmpty {
                                            DEFAULT_CHARACTER_PALETTE_HEX.mapIndexed { idx, h ->
                                                CharacterColorSwatch(id = "sw_$idx", hex = h)
                                            }
                                        },
                                        updatedAtMillis = co.optLong("updatedAtMillis", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                    } else {
                        emptyList()
                    }
                    add(
                        CharacterLibraryWorkspace(
                            id = lo.optString("id", "charlib_${UUID.randomUUID().toString().take(8)}"),
                            name = lo.optString("name", "Principal").ifBlank { "Principal" },
                            cards = cards.ifEmpty { listOf(createStarterCard()) },
                            updatedAtMillis = lo.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.ifEmpty { listOf(createDefaultLibrary()) }

            val activeLibId = obj.optString("activeLibraryId", libs.first().id)
                .takeIf { id -> libs.any { it.id == id } }
                ?: libs.first().id
            val activeLib = libs.first { it.id == activeLibId }
            val activeCardId = obj.optString("activeCardId", activeLib.cards.first().id)
                .takeIf { id -> activeLib.cards.any { it.id == id } }
                ?: activeLib.cards.first().id

            CharacterLibraryState(
                libraries = libs,
                activeLibraryId = activeLibId,
                activeCardId = activeCardId
            )
        }.getOrElse { createInitialState() }
    }

    suspend fun saveState(state: CharacterLibraryState) = withContext(Dispatchers.IO) {
        runCatching {
            dataFile.parentFile?.mkdirs()
            val libsArr = JSONArray()
            state.libraries.forEach { lib ->
                val cardsArr = JSONArray()
                lib.cards.forEach { card ->
                    val swArr = JSONArray()
                    card.swatches.forEach { sw ->
                        swArr.put(
                            JSONObject().apply {
                                put("id", sw.id)
                                put("hex", sw.hex)
                                put("isLocked", sw.isLocked)
                            }
                        )
                    }
                    val pathsArr = JSONArray()
                    card.resolvedImagePaths.forEach { pathsArr.put(it) }
                    cardsArr.put(
                        JSONObject().apply {
                            put("id", card.id)
                            put("name", card.name)
                            put("description", card.description)
                            put("imagePath", card.currentImagePath ?: "")
                            put("imagePaths", pathsArr)
                            put("activeImageIndex", card.resolvedActiveImageIndex)
                            if (card.imageFramings.isNotEmpty()) {
                                val framingsJson = JSONObject()
                                card.imageFramings.forEach { (pathKey, framing) ->
                                    if (pathKey.isNotBlank()) {
                                        framingsJson.put(
                                            pathKey,
                                            JSONObject().apply {
                                                put("zoom", framing.zoom.toDouble())
                                                put("panFracX", framing.panFracX.toDouble())
                                                put("panFracY", framing.panFracY.toDouble())
                                                put("fitInside", framing.fitInside)
                                            }
                                        )
                                    }
                                }
                                if (framingsJson.length() > 0) {
                                    put("imageFramings", framingsJson)
                                }
                            }
                            put("swatches", swArr)
                            put("updatedAtMillis", card.updatedAtMillis)
                        }
                    )
                }
                libsArr.put(
                    JSONObject().apply {
                        put("id", lib.id)
                        put("name", lib.name)
                        put("cards", cardsArr)
                        put("updatedAtMillis", lib.updatedAtMillis)
                    }
                )
            }
            val root = JSONObject().apply {
                put("libraries", libsArr)
                put("activeLibraryId", state.activeLibraryId)
                put("activeCardId", state.activeCardId)
            }
            val tmp = File(dataFile.parentFile, "${dataFile.name}.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(dataFile)) {
                tmp.copyTo(dataFile, overwrite = true)
                tmp.delete()
            }
        }
    }

    suspend fun importCharacterImage(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            imagesDir.mkdirs()
            if (ImageFormatUtils.isAnimatedUri(appContext.contentResolver, uri)) {
                val ext = ImageFormatUtils.resolveExtensionForUri(appContext.contentResolver, uri, fallback = "gif")
                val outFile = File(imagesDir, "char_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
                val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                    true
                } ?: false
                if (copied && outFile.length() > 0L) {
                    return@runCatching outFile.absolutePath
                } else {
                    outFile.delete()
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val targetMax = 1440
            var sampleSize = 1
            while (maxDim / sampleSize > targetMax * 2) {
                sampleSize *= 2
            }
            val decoded = appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: error("Cannot decode selected image")

            val oriented = try {
                val curMax = max(decoded.width, decoded.height)
                if (curMax > targetMax) {
                    val scale = targetMax.toFloat() / curMax.toFloat()
                    val m = Matrix().apply { postScale(scale, scale) }
                    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
            } catch (e: Exception) {
                decoded.recycle()
                throw e
            }

            val outFile = File(imagesDir, "char_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")
            try {
                FileOutputStream(outFile).use { fos ->
                    if (!oriented.compress(Bitmap.CompressFormat.PNG, 95, fos)) {
                        error("Failed to save character image")
                    }
                }
            } finally {
                oriented.recycle()
            }
            outFile.absolutePath
        }
    }

    fun deleteImageFileIfUnreferenced(path: String?, state: CharacterLibraryState) {
        if (path.isNullOrBlank()) return
        val stillUsed = state.libraries.any { lib ->
            lib.cards.any { card -> card.imagePath == path || path in card.resolvedImagePaths }
        }
        if (!stillUsed) {
            runCatching {
                val f = File(path)
                if (f.parentFile?.absolutePath == imagesDir.absolutePath && f.exists()) {
                    f.delete()
                }
            }
        }
    }

    private fun createInitialState(): CharacterLibraryState {
        val lib = createDefaultLibrary()
        return CharacterLibraryState(
            libraries = listOf(lib),
            activeLibraryId = lib.id,
            activeCardId = lib.cards.first().id
        )
    }

    private fun createDefaultLibrary(): CharacterLibraryWorkspace =
        CharacterLibraryWorkspace(
            id = "charlib_default",
            name = "Principal",
            cards = listOf(createStarterCard()),
            updatedAtMillis = System.currentTimeMillis()
        )

    private fun createStarterCard(): CharacterCardItem =
        CharacterCardItem(
            id = "char_${UUID.randomUUID().toString().take(8)}",
            name = "",
            description = "",
            imagePath = null,
            swatches = DEFAULT_CHARACTER_PALETTE_HEX.mapIndexed { idx, hex ->
                CharacterColorSwatch(id = "sw_${idx}_${UUID.randomUUID().toString().take(4)}", hex = hex)
            },
            updatedAtMillis = System.currentTimeMillis()
        )
}
