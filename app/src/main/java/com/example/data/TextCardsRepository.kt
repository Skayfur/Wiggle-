package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.ImportedFontItem
import com.example.model.ShapeFillMode
import com.example.model.StudioFontOption
import com.example.model.TextCardItem
import com.example.model.TextCardShapeLayer
import com.example.model.TextCardShapeType
import com.example.model.TextCardTextLayer
import com.example.model.TextPositionMode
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

class TextCardsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val indexFile = File(appContext.filesDir, "wiggle_text_cards.json")
    private val fontsDir = File(appContext.filesDir, "custom_fonts").apply { mkdirs() }
    private val bgDir = File(appContext.filesDir, "text_card_bgs").apply { mkdirs() }
    private val fontsIndexFile = File(appContext.filesDir, "wiggle_custom_fonts.json")
    private val collageIndexFile = File(appContext.filesDir, "wiggle_text_collage.json")
    private val presentationIndexFile = File(appContext.filesDir, "wiggle_presentation_slides.json")
    private val mutex = Mutex()

    private val _cards = MutableStateFlow<List<TextCardItem>>(emptyList())
    val cards: Flow<List<TextCardItem>> = _cards.asStateFlow()

    private val _presentationSlides = MutableStateFlow<List<TextCardItem>>(emptyList())
    val presentationSlides: Flow<List<TextCardItem>> = _presentationSlides.asStateFlow()

    private val _importedFonts = MutableStateFlow<List<ImportedFontItem>>(emptyList())
    val importedFonts: Flow<List<ImportedFontItem>> = _importedFonts.asStateFlow()

    private val _collageCardIds = MutableStateFlow<List<String>>(emptyList())
    val collageCardIds: Flow<List<String>> = _collageCardIds.asStateFlow()

    private var loaded = false

    suspend fun loadIfNeeded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            val existingCards = readCardsFrom(indexFile)
            val resolvedCards = if (existingCards != null) {
                existingCards
            } else {
                val seeded = starterCards()
                writeCardsTo(indexFile, seeded)
                seeded
            }
            _cards.value = resolvedCards

            val existingSlides = readCardsFrom(presentationIndexFile)
            val resolvedSlides = if (existingSlides != null) {
                existingSlides.map { it.copy(aspectRatio = 16f / 9f) }
            } else {
                val seededSlides = starterSlides()
                writeCardsTo(presentationIndexFile, seededSlides)
                seededSlides
            }
            _presentationSlides.value = resolvedSlides

            _importedFonts.value = readImportedFonts()
            val validIds = resolvedCards.map { it.id }.toSet()
            val savedCollage = readCollageIds().filter { it in validIds }.take(4)
            _collageCardIds.value = if (savedCollage.isNotEmpty()) {
                savedCollage
            } else {
                resolvedCards.take(4).map { it.id }
            }
            loaded = true
        }
    }

    suspend fun createCard(draft: TextCardItem): String {
        loadIfNeeded()
        val id = "txt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val card = sanitizeCard(draft.copy(id = id, aspectRatio = 1f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            val updated = listOf(card) + _cards.value
            _cards.value = updated
            writeCardsTo(indexFile, updated)
            if (_collageCardIds.value.size < 4) {
                val nextCollage = _collageCardIds.value + id
                _collageCardIds.value = nextCollage
                writeCollageIds(nextCollage)
            }
        }
        return id
    }

    suspend fun updateCard(card: TextCardItem) {
        loadIfNeeded()
        val sanitized = sanitizeCard(card.copy(aspectRatio = 1f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            val updated = _cards.value.map { if (it.id == card.id) sanitized else it }
            _cards.value = updated
            writeCardsTo(indexFile, updated)
        }
    }

    suspend fun createPresentationSlide(draft: TextCardItem): String {
        loadIfNeeded()
        val id = "sld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val slide = sanitizeCard(draft.copy(id = id, aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            val updated = _presentationSlides.value + slide
            _presentationSlides.value = updated
            writeCardsTo(presentationIndexFile, updated)
        }
        return id
    }

    suspend fun updatePresentationSlide(slide: TextCardItem) {
        loadIfNeeded()
        val sanitized = sanitizeCard(slide.copy(aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis()))
        mutex.withLock {
            val updated = _presentationSlides.value.map { if (it.id == slide.id) sanitized else it }
            _presentationSlides.value = updated
            writeCardsTo(presentationIndexFile, updated)
        }
    }

    suspend fun duplicatePresentationSlide(id: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val source = _presentationSlides.value.firstOrNull { it.id == id } ?: return null
            val newId = "sld_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val copy = source.copy(id = newId, aspectRatio = 16f / 9f, updatedAtMillis = System.currentTimeMillis())
            val idx = _presentationSlides.value.indexOfFirst { it.id == id }
            val mutable = _presentationSlides.value.toMutableList()
            mutable.add(idx + 1, copy)
            _presentationSlides.value = mutable
            writeCardsTo(presentationIndexFile, mutable)
            createdId = newId
        }
        return createdId
    }

    suspend fun deletePresentationSlide(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val updated = _presentationSlides.value.filterNot { it.id == id }
            _presentationSlides.value = updated
            writeCardsTo(presentationIndexFile, updated)
        }
    }

    suspend fun movePresentationSlide(id: String, delta: Int) {
        loadIfNeeded()
        mutex.withLock {
            val list = _presentationSlides.value.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (targetIdx == idx) return
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            _presentationSlides.value = list
            writeCardsTo(presentationIndexFile, list)
        }
    }

    suspend fun reorderCards(orderedIds: List<String>) {
        loadIfNeeded()
        if (orderedIds.isEmpty()) return
        mutex.withLock {
            val currentMap = _cards.value.associateBy { it.id }
            val reordered = buildList {
                orderedIds.forEach { id -> currentMap[id]?.let { add(it) } }
                val seen = orderedIds.toSet()
                _cards.value.forEach { if (it.id !in seen) add(it) }
            }
            if (reordered.map { it.id } != _cards.value.map { it.id }) {
                _cards.value = reordered
                writeCardsTo(indexFile, reordered)
            }
        }
    }

    private fun normalizeAngle(deg: Float): Float = ((deg % 360f) + 360f) % 360f

    private fun sanitizeShapeLayer(layer: TextCardShapeLayer): TextCardShapeLayer = layer.copy(
        id = layer.id.ifBlank { "shp_${UUID.randomUUID().toString().replace("-", "").take(6)}" },
        shapeType = TextCardShapeType.fromKey(layer.shapeType).name,
        fillMode = ShapeFillMode.fromKey(layer.fillMode).name,
        gradientHex = layer.gradientHex?.takeIf { it.isNotBlank() },
        gradientAngleDeg = normalizeAngle(layer.gradientAngleDeg),
        alpha = layer.alpha.coerceIn(0.05f, 1f),
        scale = layer.scale.coerceIn(0.10f, 2.20f),
        scaleX = layer.scaleX.coerceIn(0.20f, 2.50f),
        scaleY = layer.scaleY.coerceIn(0.20f, 2.50f),
        rotationDeg = layer.rotationDeg.coerceIn(-180f, 180f),
        strokeDp = layer.strokeDp.coerceIn(0.5f, 36f),
        cornerPct = layer.cornerPct.coerceIn(0f, 1f),
        sides = layer.sides.coerceIn(3, 24),
        offsetX = layer.offsetX.coerceIn(-0.75f, 0.75f),
        offsetY = layer.offsetY.coerceIn(-0.75f, 0.75f)
    )

    private fun sanitizeExtraTextLayer(layer: TextCardTextLayer): TextCardTextLayer = layer.copy(
        id = layer.id.ifBlank { "tl_${UUID.randomUUID().toString().replace("-", "").take(6)}" },
        text = layer.text.take(280),
        fontSizeSp = layer.fontSizeSp.coerceIn(8f, 120f),
        gradientHex = layer.gradientHex?.takeIf { it.isNotBlank() },
        gradientAngleDeg = normalizeAngle(layer.gradientAngleDeg),
        letterSpacingSp = layer.letterSpacingSp.coerceIn(-4f, 32f),
        lineHeightMultiplier = layer.lineHeightMultiplier.coerceIn(0.6f, 3.0f),
        alpha = layer.alpha.coerceIn(0.05f, 1f),
        rotationDeg = layer.rotationDeg.coerceIn(-180f, 180f),
        offsetX = layer.offsetX.coerceIn(-0.75f, 0.75f),
        offsetY = layer.offsetY.coerceIn(-0.75f, 0.75f)
    )

    private fun sanitizeCard(card: TextCardItem): TextCardItem {
        val cleanedLayers = card.shapeLayers.map { sanitizeShapeLayer(it) }
        val primaryLayer = cleanedLayers.firstOrNull()
        val resolvedShapeType = primaryLayer?.shapeType ?: TextCardShapeType.fromKey(card.shapeType).name
        return card.copy(
            text = card.text.trim().take(280).ifEmpty { "Texto" },
            fontSizeSp = card.fontSizeSp.coerceIn(8f, 120f),
            perCharScales = card.perCharScales.map { it.coerceIn(0.25f, 4.0f) },
            perCharColors = card.perCharColors,
            perCharBold = card.perCharBold,
            perCharItalic = card.perCharItalic,
            perCharUnderlined = card.perCharUnderlined,
            perCharFontKeys = card.perCharFontKeys,
            rotationDeg = card.rotationDeg.coerceIn(-180f, 180f),
            letterSpacingSp = card.letterSpacingSp.coerceIn(-4f, 32f),
            lineHeightMultiplier = card.lineHeightMultiplier.coerceIn(0.6f, 3.0f),
            textAlpha = card.textAlpha.coerceIn(0.05f, 1f),
            textPosition = TextPositionMode.fromKey(card.textPosition).name,
            textPaddingDp = card.textPaddingDp.coerceIn(0f, 64f),
            textColorHex = card.textColorHex,
            textGradientHex = card.textGradientHex?.takeIf { it.isNotBlank() },
            textGradientAngleDeg = card.textGradientAngleDeg?.let { normalizeAngle(it) },
            bgColorHex = card.bgColorHex,
            bgGradientHex = card.bgGradientHex?.takeIf { it.isNotBlank() },
            bgImagePath = card.bgImagePath?.takeIf { it.isNotBlank() && File(it).exists() },
            bgPixelDim = card.bgPixelDim.let { if (it in 2..24) it else 0 },
            bgBlurRadius = card.bgBlurRadius.coerceIn(0f, 45f),
            shapeType = resolvedShapeType,
            shapeFillMode = primaryLayer?.fillMode ?: ShapeFillMode.fromKey(card.shapeFillMode).name,
            shapeColorHex = primaryLayer?.colorHex ?: card.shapeColorHex,
            shapeGradientHex = (primaryLayer?.gradientHex ?: card.shapeGradientHex)?.takeIf { it.isNotBlank() },
            shapeGradientAngleDeg = (primaryLayer?.gradientAngleDeg ?: card.shapeGradientAngleDeg)?.let { normalizeAngle(it) },
            gradientAngleDeg = normalizeAngle(card.gradientAngleDeg),
            shapeAlpha = (primaryLayer?.alpha ?: card.shapeAlpha).coerceIn(0.05f, 1f),
            shapeScale = (primaryLayer?.scale ?: card.shapeScale).coerceIn(0.10f, 2.20f),
            shapeScaleX = (primaryLayer?.scaleX ?: card.shapeScaleX).coerceIn(0.20f, 2.50f),
            shapeScaleY = (primaryLayer?.scaleY ?: card.shapeScaleY).coerceIn(0.20f, 2.50f),
            shapeRotationDeg = (primaryLayer?.rotationDeg ?: card.shapeRotationDeg).coerceIn(-180f, 180f),
            shapeStrokeDp = (primaryLayer?.strokeDp ?: card.shapeStrokeDp).coerceIn(0.5f, 36f),
            shapeCornerPct = (primaryLayer?.cornerPct ?: card.shapeCornerPct).coerceIn(0f, 1f),
            shapeSides = (primaryLayer?.sides ?: card.shapeSides).coerceIn(3, 24),
            shapeOffsetX = (primaryLayer?.offsetX ?: card.shapeOffsetX).coerceIn(-0.75f, 0.75f),
            shapeOffsetY = (primaryLayer?.offsetY ?: card.shapeOffsetY).coerceIn(-0.75f, 0.75f),
            shapeLayers = cleanedLayers,
            extraTextLayers = card.extraTextLayers.filter { it.text.isNotBlank() }.map { sanitizeExtraTextLayer(it) },
            aspectRatio = card.aspectRatio.coerceIn(0.5f, 2.2f)
        )
    }

    suspend fun importCardBackgroundFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "tbg_${UUID.randomUUID().toString().replace("-", "").take(12)}.jpg"
            val outFile = File(bgDir, fileName)
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() == 0L) {
                outFile.delete()
                error("Empty background image")
            }
            outFile.absolutePath
        }
    }

    suspend fun applySharedText(cardIds: Set<String>, sharedText: String) {
        loadIfNeeded()
        val clean = sharedText.trim().take(280)
        if (clean.isEmpty() || cardIds.isEmpty()) return
        mutex.withLock {
            val now = System.currentTimeMillis()
            val updated = _cards.value.map { card ->
                if (card.id in cardIds) {
                    card.copy(
                        text = clean,
                        perCharScales = emptyList(),
                        perCharColors = emptyList(),
                        perCharBold = emptyList(),
                        perCharItalic = emptyList(),
                        perCharUnderlined = emptyList(),
                        perCharFontKeys = emptyList(),
                        updatedAtMillis = now
                    )
                } else {
                    card
                }
            }
            _cards.value = updated
            writeCardsTo(indexFile, updated)
        }
    }

    suspend fun duplicateCard(id: String): String? {
        loadIfNeeded()
        var createdId: String? = null
        mutex.withLock {
            val source = _cards.value.firstOrNull { it.id == id } ?: return null
            val newId = "txt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val copy = source.copy(
                id = newId,
                updatedAtMillis = System.currentTimeMillis()
            )
            val idx = _cards.value.indexOfFirst { it.id == id }
            val mutable = _cards.value.toMutableList()
            mutable.add(idx + 1, copy)
            _cards.value = mutable
            writeCardsTo(indexFile, mutable)
            createdId = newId
        }
        return createdId
    }

    suspend fun deleteCard(id: String) {
        loadIfNeeded()
        mutex.withLock {
            val updated = _cards.value.filterNot { it.id == id }
            _cards.value = updated
            writeCardsTo(indexFile, updated)
            val nextCollage = _collageCardIds.value.filterNot { it == id }
            if (nextCollage != _collageCardIds.value) {
                _collageCardIds.value = nextCollage
                writeCollageIds(nextCollage)
            }
        }
    }

    suspend fun toggleCardInCollage(cardId: String) {
        loadIfNeeded()
        mutex.withLock {
            if (_cards.value.none { it.id == cardId }) return
            val current = _collageCardIds.value
            val next = if (cardId in current) {
                current - cardId
            } else if (current.size < 4) {
                current + cardId
            } else {
                current.drop(1) + cardId
            }
            _collageCardIds.value = next
            writeCollageIds(next)
        }
    }

    suspend fun setCollageSlotCard(slotIndex: Int, cardId: String) {
        loadIfNeeded()
        if (slotIndex !in 0..3) return
        mutex.withLock {
            if (_cards.value.none { it.id == cardId }) return
            val mutable = _collageCardIds.value.filterNot { it == cardId }.toMutableList()
            val safeIndex = slotIndex.coerceIn(0, mutable.size)
            mutable.add(safeIndex, cardId)
            val next = mutable.take(4)
            _collageCardIds.value = next
            writeCollageIds(next)
        }
    }

    suspend fun importFontFromUri(uri: Uri): Result<ImportedFontItem> = runCatching {
        loadIfNeeded()
        val fontId = "fnt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val rawName = resolveDisplayName(uri) ?: "Fuente"
        val lower = rawName.lowercase()
        val ext = when {
            lower.endsWith(".otf") -> "otf"
            else -> "ttf"
        }
        val cleanDisplayName = rawName
            .substringBeforeLast(".")
            .replace("_", " ")
            .replace("-", " ")
            .trim()
            .take(30)
            .ifEmpty { "Fuente $fontId" }

        val outFile = File(fontsDir, "$fontId.$ext")
        withContext(Dispatchers.IO) {
            val copied = appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || outFile.length() < 256L) {
                outFile.delete()
                throw IllegalArgumentException("El archivo seleccionado está vacío o no es una fuente válida.")
            }
            try {
                val tf = Typeface.createFromFile(outFile)
                if (tf == null || tf == Typeface.DEFAULT) {
                    val header = outFile.inputStream().use { ins ->
                        ByteArray(4).also { buf -> ins.read(buf) }
                    }
                    val tag = String(header, Charsets.US_ASCII)
                    val isSfnt = (header[0].toInt() == 0 && header[1].toInt() == 1 && header[2].toInt() == 0 && header[3].toInt() == 0) ||
                        tag == "OTTO" || tag == "true" || tag == "ttcf"
                    if (!isSfnt) {
                        outFile.delete()
                        throw IllegalArgumentException("Selecciona un archivo de fuente .ttf o .otf válido.")
                    }
                }
            } catch (_: Exception) {
                outFile.delete()
                throw IllegalArgumentException("No se pudo leer la fuente (.ttf / .otf).")
            }
        }

        val item = ImportedFontItem(
            id = fontId,
            displayName = cleanDisplayName,
            filePath = outFile.absolutePath
        )
        mutex.withLock {
            val updated = listOf(item) + _importedFonts.value
            _importedFonts.value = updated
            writeImportedFonts(updated)
        }
        item
    }

    suspend fun importGoogleFont(familyName: String): Result<ImportedFontItem> = runCatching {
        loadIfNeeded()
        val cleanName = familyName.trim().take(40)
        val existing = _importedFonts.value.firstOrNull {
            it.displayName.equals(cleanName, ignoreCase = true) && File(it.filePath).exists()
        }
        if (existing != null) return@runCatching existing

        val fontId = "gf_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val outFile = File(fontsDir, "$fontId.ttf")
        val downloaded = GoogleFontsImporter.downloadFontTtf(cleanName, outFile)
        if (downloaded.isFailure) {
            throw downloaded.exceptionOrNull() ?: IllegalStateException("Google Fonts download failed")
        }

        val item = ImportedFontItem(
            id = fontId,
            displayName = cleanName,
            filePath = outFile.absolutePath
        )
        mutex.withLock {
            val updated = listOf(item) + _importedFonts.value
            _importedFonts.value = updated
            writeImportedFonts(updated)
        }
        item
    }

    suspend fun deleteImportedFont(fontId: String) {
        loadIfNeeded()
        mutex.withLock {
            val target = _importedFonts.value.firstOrNull { it.id == fontId }
            val updated = _importedFonts.value.filterNot { it.id == fontId }
            _importedFonts.value = updated
            writeImportedFonts(updated)
            if (target != null) {
                withContext(Dispatchers.IO) { runCatching { File(target.filePath).delete() } }
            }
            val customKey = "${ImportedFontItem.CUSTOM_FONT_PREFIX}$fontId"
            if (_cards.value.any { c -> c.fontKey == customKey || customKey in c.perCharFontKeys || c.extraTextLayers.any { it.fontKey == customKey } }) {
                val updatedCards = _cards.value.map { c ->
                    c.copy(
                        fontKey = if (c.fontKey == customKey) StudioFontOption.GABARITO.name else c.fontKey,
                        perCharFontKeys = c.perCharFontKeys.map { fk -> if (fk == customKey) "" else fk },
                        extraTextLayers = c.extraTextLayers.map { l ->
                            if (l.fontKey == customKey) l.copy(fontKey = StudioFontOption.GABARITO.name) else l
                        }
                    )
                }
                _cards.value = updatedCards
                writeCardsTo(indexFile, updatedCards)
            }
            if (_presentationSlides.value.any { c -> c.fontKey == customKey || customKey in c.perCharFontKeys || c.extraTextLayers.any { it.fontKey == customKey } }) {
                val updatedSlides = _presentationSlides.value.map { c ->
                    c.copy(
                        fontKey = if (c.fontKey == customKey) StudioFontOption.GABARITO.name else c.fontKey,
                        perCharFontKeys = c.perCharFontKeys.map { fk -> if (fk == customKey) "" else fk },
                        extraTextLayers = c.extraTextLayers.map { l ->
                            if (l.fontKey == customKey) l.copy(fontKey = StudioFontOption.GABARITO.name) else l
                        }
                    )
                }
                _presentationSlides.value = updatedSlides
                writeCardsTo(presentationIndexFile, updatedSlides)
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun starterCards(): List<TextCardItem> {
        val now = System.currentTimeMillis()
        return listOf(
            TextCardItem(
                id = "txt_starter_1",
                text = "Wiggle Studio",
                fontKey = StudioFontOption.PLAYFAIR.name,
                fontSizeSp = 28f,
                isItalic = true,
                letterSpacingSp = 0.5f,
                textAlign = "CENTER",
                textColorHex = "#EAE3D2",
                bgColorHex = "#1B1B20",
                updatedAtMillis = now
            ),
            TextCardItem(
                id = "txt_starter_2",
                text = "WIGGLE",
                fontKey = StudioFontOption.BEBAS_NEUE.name,
                fontSizeSp = 38f,
                isUppercase = true,
                letterSpacingSp = 4f,
                textAlign = "CENTER",
                textColorHex = "#121216",
                bgColorHex = "#EAE3D2",
                updatedAtMillis = now - 1000L
            ),
            TextCardItem(
                id = "txt_starter_3",
                text = "Wiggle",
                fontKey = StudioFontOption.GABARITO.name,
                fontSizeSp = 34f,
                isBold = true,
                letterSpacingSp = 0.5f,
                textAlign = "CENTER",
                textColorHex = "#F6F7FA",
                bgColorHex = "#2D4F6C",
                updatedAtMillis = now - 2000L
            ),
            TextCardItem(
                id = "txt_starter_4",
                text = "Wiggle Lab",
                fontKey = StudioFontOption.GOOGLE_SANS.name,
                fontSizeSp = 28f,
                isBold = true,
                letterSpacingSp = 1f,
                textAlign = "CENTER",
                textColorHex = "#F6F7FA",
                bgColorHex = "#0E0E11",
                updatedAtMillis = now - 3000L
            )
        )
    }

    private fun starterSlides(): List<TextCardItem> {
        val now = System.currentTimeMillis()
        return listOf(
            TextCardItem(
                id = "sld_starter_1",
                text = "Wiggle Presentación",
                fontKey = StudioFontOption.PLAYFAIR.name,
                fontSizeSp = 34f,
                isItalic = true,
                textAlign = "CENTER",
                textColorHex = "#EAE3D2",
                bgColorHex = "#16171C",
                shapeType = TextCardShapeType.ASTERISK.name,
                shapeColorHex = "#F39C12",
                shapeAlpha = 0.25f,
                shapeScale = 0.65f,
                aspectRatio = 16f / 9f,
                updatedAtMillis = now
            )
        )
    }

    private suspend fun readCardsFrom(targetFile: File): List<TextCardItem>? = withContext(Dispatchers.IO) {
        if (!targetFile.exists()) return@withContext null
        try {
            val arr = JSONArray(targetFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val scalesArr = obj.optJSONArray("perCharScales")
                    val scales = if (scalesArr != null) {
                        buildList {
                            for (s in 0 until scalesArr.length()) {
                                add(scalesArr.optDouble(s, 1.0).toFloat().coerceIn(0.25f, 4.0f))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val colorsArr = obj.optJSONArray("perCharColors")
                    val charColors = if (colorsArr != null) {
                        buildList {
                            for (c in 0 until colorsArr.length()) {
                                add(colorsArr.optString(c, ""))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val boldArr = obj.optJSONArray("perCharBold")
                    val charBold = if (boldArr != null) {
                        buildList {
                            for (b in 0 until boldArr.length()) {
                                add(boldArr.optBoolean(b, false))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val italicArr = obj.optJSONArray("perCharItalic")
                    val charItalic = if (italicArr != null) {
                        buildList {
                            for (itIdx in 0 until italicArr.length()) {
                                add(italicArr.optBoolean(itIdx, false))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val underArr = obj.optJSONArray("perCharUnderlined")
                    val charUnder = if (underArr != null) {
                        buildList {
                            for (u in 0 until underArr.length()) {
                                add(underArr.optBoolean(u, false))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val fontKeysArr = obj.optJSONArray("perCharFontKeys")
                    val charFontKeys = if (fontKeysArr != null) {
                        buildList {
                            for (fk in 0 until fontKeysArr.length()) {
                                add(fontKeysArr.optString(fk, ""))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val layersArr = obj.optJSONArray("shapeLayers")
                    val parsedLayers = if (layersArr != null) {
                        buildList {
                            for (lIdx in 0 until layersArr.length()) {
                                val lo = layersArr.optJSONObject(lIdx) ?: continue
                                add(
                                    TextCardShapeLayer(
                                        id = lo.optString("id", "shp_$lIdx"),
                                        shapeType = lo.optString("shapeType", TextCardShapeType.NONE.name),
                                        fillMode = lo.optString("fillMode", ShapeFillMode.FILL.name),
                                        colorHex = lo.optString("colorHex", "#D99B38"),
                                        gradientHex = lo.optString("gradientHex", "").takeIf { it.isNotBlank() },
                                        gradientAngleDeg = lo.optDouble("gradientAngleDeg", 45.0).toFloat(),
                                        alpha = lo.optDouble("alpha", 0.85).toFloat().coerceIn(0.05f, 1f),
                                        scale = lo.optDouble("scale", 0.68).toFloat().coerceIn(0.10f, 2.20f),
                                        scaleX = lo.optDouble("scaleX", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                                        scaleY = lo.optDouble("scaleY", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                                        rotationDeg = lo.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                                        strokeDp = lo.optDouble("strokeDp", 5.0).toFloat().coerceIn(0.5f, 36f),
                                        cornerPct = lo.optDouble("cornerPct", 0.0).toFloat().coerceIn(0f, 1f),
                                        sides = lo.optInt("sides", 6).coerceIn(3, 24),
                                        offsetX = lo.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                                        offsetY = lo.optDouble("offsetY", 0.0).toFloat().coerceIn(-0.75f, 0.75f)
                                    )
                                )
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val extraTextArr = obj.optJSONArray("extraTextLayers")
                    val parsedExtraTexts = if (extraTextArr != null) {
                        buildList {
                            for (tIdx in 0 until extraTextArr.length()) {
                                val to = extraTextArr.optJSONObject(tIdx) ?: continue
                                val layerText = to.optString("text", "")
                                if (layerText.isNotBlank()) {
                                    add(
                                        TextCardTextLayer(
                                            id = to.optString("id", "tl_$tIdx"),
                                            text = layerText,
                                            fontKey = to.optString("fontKey", StudioFontOption.GABARITO.name),
                                            fontSizeSp = to.optDouble("fontSizeSp", 20.0).toFloat().coerceIn(8f, 120f),
                                            colorHex = to.optString("colorHex", "#F6F7FA"),
                                            gradientHex = to.optString("gradientHex", "").takeIf { it.isNotBlank() },
                                            gradientAngleDeg = to.optDouble("gradientAngleDeg", 45.0).toFloat(),
                                            isBold = to.optBoolean("isBold", false),
                                            isItalic = to.optBoolean("isItalic", false),
                                            isUnderlined = to.optBoolean("isUnderlined", false),
                                            isUppercase = to.optBoolean("isUppercase", false),
                                            hasShadow = to.optBoolean("hasShadow", false),
                                            letterSpacingSp = to.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-4f, 32f),
                                            lineHeightMultiplier = to.optDouble("lineHeightMultiplier", 1.15).toFloat().coerceIn(0.6f, 3.0f),
                                            alpha = to.optDouble("alpha", 1.0).toFloat().coerceIn(0.05f, 1f),
                                            rotationDeg = to.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                                            textAlign = to.optString("textAlign", "CENTER"),
                                            offsetX = to.optDouble("offsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                                            offsetY = to.optDouble("offsetY", 0.28).toFloat().coerceIn(-0.75f, 0.75f)
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val textAngle = if (obj.has("textGradientAngleDeg")) obj.optDouble("textGradientAngleDeg", 45.0).toFloat() else null
                    val shapeAngle = if (obj.has("shapeGradientAngleDeg")) obj.optDouble("shapeGradientAngleDeg", 45.0).toFloat() else null
                    add(
                        TextCardItem(
                            id = obj.optString("id").ifBlank { "txt_$i" },
                            text = obj.optString("text", "Texto"),
                            fontKey = obj.optString("fontKey", StudioFontOption.GABARITO.name),
                            fontSizeSp = obj.optDouble("fontSizeSp", 28.0).toFloat().coerceIn(8f, 120f),
                            perCharScales = scales,
                            perCharColors = charColors,
                            perCharBold = charBold,
                            perCharItalic = charItalic,
                            perCharUnderlined = charUnder,
                            perCharFontKeys = charFontKeys,
                            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                            isBold = obj.optBoolean("isBold", false),
                            isItalic = obj.optBoolean("isItalic", false),
                            isUnderlined = obj.optBoolean("isUnderlined", false),
                            isUppercase = obj.optBoolean("isUppercase", false),
                            hasShadow = obj.optBoolean("hasShadow", false),
                            letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-4f, 32f),
                            lineHeightMultiplier = obj.optDouble("lineHeightMultiplier", 1.18).toFloat().coerceIn(0.6f, 3.0f),
                            textAlpha = obj.optDouble("textAlpha", 1.0).toFloat().coerceIn(0.05f, 1f),
                            textAlign = obj.optString("textAlign", "CENTER"),
                            textPosition = obj.optString("textPosition", TextPositionMode.CENTER.name),
                            textPaddingDp = obj.optDouble("textPaddingDp", 14.0).toFloat().coerceIn(0f, 64f),
                            textColorHex = obj.optString("textColorHex", "#F6F7FA"),
                            textGradientHex = obj.optString("textGradientHex", "").takeIf { it.isNotBlank() },
                            textGradientAngleDeg = textAngle,
                            bgColorHex = obj.optString("bgColorHex", "#1B1B20"),
                            bgGradientHex = obj.optString("bgGradientHex", "").takeIf { it.isNotBlank() },
                            bgImagePath = obj.optString("bgImagePath", "").takeIf { it.isNotBlank() && File(it).exists() },
                            bgPixelDim = obj.optInt("bgPixelDim", 0).let { if (it in 2..24) it else 0 },
                            bgBlurRadius = obj.optDouble("bgBlurRadius", 0.0).toFloat().coerceIn(0f, 45f),
                            shapeType = obj.optString("shapeType", TextCardShapeType.NONE.name),
                            shapeFillMode = obj.optString("shapeFillMode", ShapeFillMode.FILL.name),
                            shapeColorHex = obj.optString("shapeColorHex", "#D99B38"),
                            shapeGradientHex = obj.optString("shapeGradientHex", "").takeIf { it.isNotBlank() },
                            shapeGradientAngleDeg = shapeAngle,
                            gradientAngleDeg = obj.optDouble("gradientAngleDeg", 45.0).toFloat(),
                            shapeAlpha = obj.optDouble("shapeAlpha", 0.85).toFloat().coerceIn(0.05f, 1f),
                            shapeScale = obj.optDouble("shapeScale", 0.68).toFloat().coerceIn(0.10f, 2.20f),
                            shapeScaleX = obj.optDouble("shapeScaleX", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                            shapeScaleY = obj.optDouble("shapeScaleY", 1.0).toFloat().coerceIn(0.20f, 2.50f),
                            shapeRotationDeg = obj.optDouble("shapeRotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                            shapeStrokeDp = obj.optDouble("shapeStrokeDp", 5.0).toFloat().coerceIn(0.5f, 36f),
                            shapeCornerPct = obj.optDouble("shapeCornerPct", 0.0).toFloat().coerceIn(0f, 1f),
                            shapeSides = obj.optInt("shapeSides", 6).coerceIn(3, 24),
                            shapeOffsetX = obj.optDouble("shapeOffsetX", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                            shapeOffsetY = obj.optDouble("shapeOffsetY", 0.0).toFloat().coerceIn(-0.75f, 0.75f),
                            shapeLayers = parsedLayers,
                            extraTextLayers = parsedExtraTexts,
                            aspectRatio = obj.optDouble("aspectRatio", 1.0).toFloat().coerceIn(0.5f, 2.2f),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun writeCardsTo(targetFile: File, cards: List<TextCardItem>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        cards.forEach { card ->
            val shapeLayersJson = JSONArray()
            card.shapeLayers.forEach { layer ->
                shapeLayersJson.put(
                    JSONObject().apply {
                        put("id", layer.id)
                        put("shapeType", layer.shapeType)
                        put("fillMode", layer.fillMode)
                        put("colorHex", layer.colorHex)
                        put("gradientHex", layer.gradientHex ?: "")
                        put("gradientAngleDeg", layer.gradientAngleDeg.toDouble())
                        put("alpha", layer.alpha.toDouble())
                        put("scale", layer.scale.toDouble())
                        put("scaleX", layer.scaleX.toDouble())
                        put("scaleY", layer.scaleY.toDouble())
                        put("rotationDeg", layer.rotationDeg.toDouble())
                        put("strokeDp", layer.strokeDp.toDouble())
                        put("cornerPct", layer.cornerPct.toDouble())
                        put("sides", layer.sides)
                        put("offsetX", layer.offsetX.toDouble())
                        put("offsetY", layer.offsetY.toDouble())
                    }
                )
            }
            val extraTextJson = JSONArray()
            card.extraTextLayers.forEach { tl ->
                extraTextJson.put(
                    JSONObject().apply {
                        put("id", tl.id)
                        put("text", tl.text)
                        put("fontKey", tl.fontKey)
                        put("fontSizeSp", tl.fontSizeSp.toDouble())
                        put("colorHex", tl.colorHex)
                        put("gradientHex", tl.gradientHex ?: "")
                        put("gradientAngleDeg", tl.gradientAngleDeg.toDouble())
                        put("isBold", tl.isBold)
                        put("isItalic", tl.isItalic)
                        put("isUnderlined", tl.isUnderlined)
                        put("isUppercase", tl.isUppercase)
                        put("hasShadow", tl.hasShadow)
                        put("letterSpacingSp", tl.letterSpacingSp.toDouble())
                        put("lineHeightMultiplier", tl.lineHeightMultiplier.toDouble())
                        put("alpha", tl.alpha.toDouble())
                        put("rotationDeg", tl.rotationDeg.toDouble())
                        put("textAlign", tl.textAlign)
                        put("offsetX", tl.offsetX.toDouble())
                        put("offsetY", tl.offsetY.toDouble())
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", card.id)
                    put("text", card.text)
                    put("fontKey", card.fontKey)
                    put("fontSizeSp", card.fontSizeSp.toDouble())
                    put("perCharScales", JSONArray(card.perCharScales.map { it.toDouble() }))
                    put("perCharColors", JSONArray(card.perCharColors))
                    put("perCharBold", JSONArray(card.perCharBold))
                    put("perCharItalic", JSONArray(card.perCharItalic))
                    put("perCharUnderlined", JSONArray(card.perCharUnderlined))
                    put("perCharFontKeys", JSONArray(card.perCharFontKeys))
                    put("rotationDeg", card.rotationDeg.toDouble())
                    put("isBold", card.isBold)
                    put("isItalic", card.isItalic)
                    put("isUnderlined", card.isUnderlined)
                    put("isUppercase", card.isUppercase)
                    put("hasShadow", card.hasShadow)
                    put("letterSpacingSp", card.letterSpacingSp.toDouble())
                    put("lineHeightMultiplier", card.lineHeightMultiplier.toDouble())
                    put("textAlpha", card.textAlpha.toDouble())
                    put("textAlign", card.textAlign)
                    put("textPosition", card.textPosition)
                    put("textPaddingDp", card.textPaddingDp.toDouble())
                    put("textColorHex", card.textColorHex)
                    put("textGradientHex", card.textGradientHex ?: "")
                    card.textGradientAngleDeg?.let { put("textGradientAngleDeg", it.toDouble()) }
                    put("bgColorHex", card.bgColorHex)
                    put("bgGradientHex", card.bgGradientHex ?: "")
                    put("bgImagePath", card.bgImagePath ?: "")
                    put("bgPixelDim", card.bgPixelDim)
                    put("bgBlurRadius", card.bgBlurRadius.toDouble())
                    put("shapeType", card.shapeType)
                    put("shapeFillMode", card.shapeFillMode)
                    put("shapeColorHex", card.shapeColorHex)
                    put("shapeGradientHex", card.shapeGradientHex ?: "")
                    card.shapeGradientAngleDeg?.let { put("shapeGradientAngleDeg", it.toDouble()) }
                    put("gradientAngleDeg", card.gradientAngleDeg.toDouble())
                    put("shapeAlpha", card.shapeAlpha.toDouble())
                    put("shapeScale", card.shapeScale.toDouble())
                    put("shapeScaleX", card.shapeScaleX.toDouble())
                    put("shapeScaleY", card.shapeScaleY.toDouble())
                    put("shapeRotationDeg", card.shapeRotationDeg.toDouble())
                    put("shapeStrokeDp", card.shapeStrokeDp.toDouble())
                    put("shapeCornerPct", card.shapeCornerPct.toDouble())
                    put("shapeSides", card.shapeSides)
                    put("shapeOffsetX", card.shapeOffsetX.toDouble())
                    put("shapeOffsetY", card.shapeOffsetY.toDouble())
                    put("shapeLayers", shapeLayersJson)
                    put("extraTextLayers", extraTextJson)
                    put("aspectRatio", card.aspectRatio.toDouble())
                    put("updatedAtMillis", card.updatedAtMillis)
                }
            )
        }
        val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(targetFile)
    }

    private suspend fun readImportedFonts(): List<ImportedFontItem> = withContext(Dispatchers.IO) {
        if (!fontsIndexFile.exists()) return@withContext emptyList()
        try {
            val arr = JSONArray(fontsIndexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            ImportedFontItem(
                                id = obj.optString("id"),
                                displayName = obj.optString("displayName", "Fuente"),
                                filePath = path
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun writeImportedFonts(fonts: List<ImportedFontItem>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        fonts.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("displayName", f.displayName)
                    put("filePath", f.filePath)
                }
            )
        }
        val tmp = File(fontsIndexFile.parentFile, "${fontsIndexFile.name}.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(fontsIndexFile)
    }

    private suspend fun readCollageIds(): List<String> = withContext(Dispatchers.IO) {
        if (!collageIndexFile.exists()) return@withContext emptyList()
        try {
            val arr = JSONArray(collageIndexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id.isNotBlank()) add(id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun writeCollageIds(ids: List<String>) = withContext(Dispatchers.IO) {
        val arr = JSONArray(ids)
        val tmp = File(collageIndexFile.parentFile, "${collageIndexFile.name}.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(collageIndexFile)
    }
}
