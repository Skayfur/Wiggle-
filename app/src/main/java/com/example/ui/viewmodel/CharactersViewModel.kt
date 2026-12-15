package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CharacterCardsRepository
import com.example.data.CharacterLibraryState
import com.example.model.CharacterCardItem
import com.example.model.CharacterColorSwatch
import com.example.model.CharacterImageFraming
import com.example.model.CharacterLibraryWorkspace
import com.example.model.CharacterPaletteGenerator
import com.example.model.DEFAULT_CHARACTER_PALETTE_HEX
import com.example.model.MAX_CHARACTER_COLORS
import com.example.model.MAX_CHARACTER_IMAGES
import com.example.model.MIN_CHARACTER_COLORS
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class CharactersViewModel(
    private val repository: CharacterCardsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        CharacterLibraryState(
            libraries = listOf(
                CharacterLibraryWorkspace(
                    id = "charlib_default",
                    name = "Principal",
                    cards = listOf(
                        CharacterCardItem(
                            id = "char_boot",
                            swatches = DEFAULT_CHARACTER_PALETTE_HEX.mapIndexed { idx, hex ->
                                CharacterColorSwatch(id = "sw_boot_$idx", hex = hex)
                            }
                        )
                    )
                )
            ),
            activeLibraryId = "charlib_default",
            activeCardId = "char_boot"
        )
    )
    val state: StateFlow<CharacterLibraryState> = _state.asStateFlow()

    private var pendingSaveJob: Job? = null

    init {
        viewModelScope.launch {
            _state.value = repository.loadState()
        }
    }

    fun reloadFromDisk() {
        pendingSaveJob?.cancel()
        viewModelScope.launch {
            _state.value = repository.loadState()
        }
    }

    private fun mutateState(debounceMs: Long = 0L, transform: (CharacterLibraryState) -> CharacterLibraryState) {
        val next = transform(_state.value)
        _state.value = next
        pendingSaveJob?.cancel()
        pendingSaveJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            repository.saveState(_state.value)
        }
    }

    private fun mutateActiveCard(debounceMs: Long = 0L, transform: (CharacterCardItem) -> CharacterCardItem) {
        mutateState(debounceMs = debounceMs) { st ->
            val now = System.currentTimeMillis()
            val updatedLibs = st.libraries.map { lib ->
                if (lib.id != st.activeLibraryId) lib
                else lib.copy(
                    cards = lib.cards.map { card ->
                        if (card.id != st.activeCardId) card
                        else transform(card).copy(updatedAtMillis = now)
                    },
                    updatedAtMillis = now
                )
            }
            st.copy(libraries = updatedLibs)
        }
    }

    fun selectCard(cardId: String) {
        mutateState { st ->
            val lib = st.libraries.firstOrNull { it.id == st.activeLibraryId } ?: return@mutateState st
            if (lib.cards.none { it.id == cardId }) st else st.copy(activeCardId = cardId)
        }
    }

    fun nextCard() {
        mutateState { st ->
            val lib = st.libraries.firstOrNull { it.id == st.activeLibraryId } ?: return@mutateState st
            if (lib.cards.size <= 1) return@mutateState st
            val idx = lib.cards.indexOfFirst { it.id == st.activeCardId }.coerceAtLeast(0)
            val next = lib.cards[(idx + 1) % lib.cards.size]
            st.copy(activeCardId = next.id)
        }
    }

    fun previousCard() {
        mutateState { st ->
            val lib = st.libraries.firstOrNull { it.id == st.activeLibraryId } ?: return@mutateState st
            if (lib.cards.size <= 1) return@mutateState st
            val idx = lib.cards.indexOfFirst { it.id == st.activeCardId }.coerceAtLeast(0)
            val prev = lib.cards[(idx - 1 + lib.cards.size) % lib.cards.size]
            st.copy(activeCardId = prev.id)
        }
    }

    fun createNewCard() {
        val freshSwatches = CharacterPaletteGenerator.generateRandomPalette(
            List(5) { idx -> CharacterColorSwatch(id = "sw_${UUID.randomUUID().toString().take(8)}_$idx", hex = "#888888") }
        )
        val newCard = CharacterCardItem(
            id = "char_${UUID.randomUUID().toString().take(8)}",
            name = "",
            description = "",
            imagePath = null,
            swatches = freshSwatches,
            updatedAtMillis = System.currentTimeMillis()
        )
        mutateState { st ->
            val updatedLibs = st.libraries.map { lib ->
                if (lib.id != st.activeLibraryId) lib
                else lib.copy(cards = listOf(newCard) + lib.cards, updatedAtMillis = System.currentTimeMillis())
            }
            st.copy(libraries = updatedLibs, activeCardId = newCard.id)
        }
    }

    /**
     * Saves a snapshot copy or confirms persistence of the current character card in the library.
     */
    fun saveSnapshotToLibrary() {
        mutateState { st ->
            val now = System.currentTimeMillis()
            val lib = st.libraries.firstOrNull { it.id == st.activeLibraryId } ?: return@mutateState st
            val current = lib.cards.firstOrNull { it.id == st.activeCardId } ?: return@mutateState st
            val copy = current.copy(
                id = "char_${UUID.randomUUID().toString().take(8)}",
                swatches = current.swatches.map {
                    it.copy(id = "sw_${UUID.randomUUID().toString().take(8)}")
                },
                updatedAtMillis = now
            )
            val updatedLibs = st.libraries.map { item ->
                if (item.id != lib.id) item
                else item.copy(cards = listOf(copy) + item.cards, updatedAtMillis = now)
            }
            st.copy(libraries = updatedLibs, activeCardId = copy.id)
        }
    }

    fun reorderCardsById(orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        mutateState { st ->
            val now = System.currentTimeMillis()
            val updatedLibs = st.libraries.map { lib ->
                if (lib.id != st.activeLibraryId) lib
                else {
                    val byId = lib.cards.associateBy { it.id }
                    val seen = HashSet<String>(orderedIds.size)
                    val reordered = buildList {
                        orderedIds.forEach { id ->
                            val found = byId[id]
                            if (found != null && seen.add(id)) add(found)
                        }
                        lib.cards.forEach { card ->
                            if (seen.add(card.id)) add(card)
                        }
                    }
                    lib.copy(cards = reordered, updatedAtMillis = now)
                }
            }
            st.copy(libraries = updatedLibs)
        }
    }

    fun deleteCard(cardId: String) {
        var removedImagePaths: List<String> = emptyList()
        mutateState { st ->
            val now = System.currentTimeMillis()
            val updatedLibs = st.libraries.map { lib ->
                if (lib.id != st.activeLibraryId) lib
                else {
                    removedImagePaths = lib.cards.firstOrNull { it.id == cardId }?.resolvedImagePaths.orEmpty()
                    val remaining = lib.cards.filterNot { it.id == cardId }
                    val safeCards = remaining.ifEmpty {
                        listOf(
                            CharacterCardItem(
                                id = "char_${UUID.randomUUID().toString().take(8)}",
                                swatches = DEFAULT_CHARACTER_PALETTE_HEX.mapIndexed { idx, hex ->
                                    CharacterColorSwatch(id = "sw_${idx}_${UUID.randomUUID().toString().take(4)}", hex = hex)
                                },
                                updatedAtMillis = now
                            )
                        )
                    }
                    lib.copy(cards = safeCards, updatedAtMillis = now)
                }
            }
            val activeLib = updatedLibs.first { it.id == st.activeLibraryId }
            val nextActiveId = if (activeLib.cards.any { it.id == st.activeCardId }) {
                st.activeCardId
            } else {
                activeLib.cards.first().id
            }
            st.copy(libraries = updatedLibs, activeCardId = nextActiveId)
        }
        viewModelScope.launch {
            removedImagePaths.forEach { repository.deleteImageFileIfUnreferenced(it, _state.value) }
        }
    }

    fun randomizePalette() {
        mutateActiveCard { card ->
            card.copy(swatches = CharacterPaletteGenerator.generateRandomPalette(card.swatches))
        }
    }

    fun addColorSwatch(hex: String? = null): Boolean {
        val current = activeCard() ?: return false
        if (current.swatches.size >= MAX_CHARACTER_COLORS) return false
        val cleaned = hex?.trim()?.uppercase()?.let { if (it.startsWith("#")) it else "#$it" }
            ?.takeIf { it.length == 7 && CharacterPaletteGenerator.parseRgb(it) != null }
        val nextHex = cleaned ?: CharacterPaletteGenerator.generateNextDistinctColor(current.swatches.map { it.hex })
        val added = CharacterColorSwatch(
            id = "sw_${UUID.randomUUID().toString().take(8)}",
            hex = nextHex,
            isLocked = false
        )
        mutateActiveCard { card ->
            if (card.swatches.size >= MAX_CHARACTER_COLORS) card
            else card.copy(swatches = card.swatches + added)
        }
        return true
    }

    fun applyExtractedPalette(extractedHexes: List<String>): Boolean {
        val valid = extractedHexes
            .map { it.trim().uppercase().let { raw -> if (raw.startsWith("#")) raw else "#$raw" } }
            .filter { it.length == 7 && CharacterPaletteGenerator.parseRgb(it) != null }
            .distinct()
        if (valid.isEmpty()) return false
        mutateActiveCard { card ->
            val lockedHexes = card.swatches.filter { it.isLocked }.map { it.hex.uppercase() }.toMutableList()
            val pool = valid.filterNot { cand ->
                lockedHexes.any { locked -> cand == locked }
            }.toMutableList()
            var poolIdx = 0
            val updated = card.swatches.map { sw ->
                if (sw.isLocked) {
                    sw
                } else {
                    val chosen = when {
                        poolIdx < pool.size -> pool[poolIdx++]
                        else -> valid[poolIdx++ % valid.size]
                    }
                    sw.copy(hex = chosen)
                }
            }
            card.copy(swatches = updated)
        }
        return true
    }

    fun removeColorSwatch(swatchId: String): Boolean {
        val current = activeCard() ?: return false
        if (current.swatches.size <= MIN_CHARACTER_COLORS) return false
        mutateActiveCard { card ->
            if (card.swatches.size <= MIN_CHARACTER_COLORS) card
            else card.copy(swatches = card.swatches.filterNot { it.id == swatchId })
        }
        return true
    }

    fun toggleLockSwatch(swatchId: String) {
        mutateActiveCard { card ->
            card.copy(
                swatches = card.swatches.map { sw ->
                    if (sw.id == swatchId) sw.copy(isLocked = !sw.isLocked) else sw
                }
            )
        }
    }

    fun updateSwatchHex(swatchId: String, hex: String) {
        val clean = hex.trim().uppercase().let { if (it.startsWith("#")) it else "#$it" }
        if (clean.length != 7 || CharacterPaletteGenerator.parseRgb(clean) == null) return
        mutateActiveCard(debounceMs = 120L) { card ->
            card.copy(
                swatches = card.swatches.map { sw ->
                    if (sw.id == swatchId) sw.copy(hex = clean) else sw
                }
            )
        }
    }

    fun moveSwatch(fromIndex: Int, toIndex: Int) {
        mutateActiveCard(debounceMs = 80L) { card ->
            if (fromIndex !in card.swatches.indices || toIndex !in card.swatches.indices || fromIndex == toIndex) {
                card
            } else {
                val mutable = card.swatches.toMutableList()
                val moved = mutable.removeAt(fromIndex)
                mutable.add(toIndex, moved)
                card.copy(swatches = mutable)
            }
        }
    }

    fun updateName(name: String) {
        mutateActiveCard(debounceMs = 260L) { card ->
            card.copy(name = name.take(64))
        }
    }

    fun updateDescription(description: String) {
        mutateActiveCard(debounceMs = 260L) { card ->
            card.copy(description = description.take(1200))
        }
    }

    fun addImagesFromUris(
        uris: List<Uri>,
        onLimitReached: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (uris.isEmpty()) return
        val targetLibId = _state.value.activeLibraryId
        val targetCardId = _state.value.activeCardId
        val currentCount = activeCard()?.resolvedImagePaths?.size ?: 0
        val remainingSlots = (MAX_CHARACTER_IMAGES - currentCount).coerceAtLeast(0)
        if (remainingSlots <= 0) {
            onLimitReached()
            return
        }
        val toImport = uris.take(remainingSlots)
        val hitLimit = uris.size > remainingSlots
        viewModelScope.launch {
            val savedPaths = mutableListOf<String>()
            var firstError: String? = null
            for (uri in toImport) {
                repository.importCharacterImage(uri)
                    .onSuccess { savedPaths.add(it) }
                    .onFailure { err ->
                        if (firstError == null) firstError = err.localizedMessage ?: "Error"
                    }
            }
            if (savedPaths.isNotEmpty()) {
                mutateState { st ->
                    val now = System.currentTimeMillis()
                    val updatedLibs = st.libraries.map { lib ->
                        if (lib.id != targetLibId) lib
                        else lib.copy(
                            cards = lib.cards.map { card ->
                                if (card.id != targetCardId) card
                                else {
                                    val existing = card.resolvedImagePaths
                                    val combined = (existing + savedPaths).take(MAX_CHARACTER_IMAGES)
                                    val nextIdx = existing.size.coerceAtMost((combined.size - 1).coerceAtLeast(0))
                                    card.withImages(combined, activeIndex = nextIdx)
                                        .copy(updatedAtMillis = now)
                                }
                            },
                            updatedAtMillis = now
                        )
                    }
                    st.copy(libraries = updatedLibs)
                }
            }
            if (hitLimit) {
                onLimitReached()
            } else if (savedPaths.isEmpty() && firstError != null) {
                onError(firstError!!)
            }
        }
    }

    fun replaceImageAtIndex(index: Int, uri: Uri, onError: (String) -> Unit = {}) {
        val targetLibId = _state.value.activeLibraryId
        val targetCardId = _state.value.activeCardId
        viewModelScope.launch {
            repository.importCharacterImage(uri)
                .onSuccess { savedPath ->
                    var replacedPath: String? = null
                    mutateState { st ->
                        val now = System.currentTimeMillis()
                        val updatedLibs = st.libraries.map { lib ->
                            if (lib.id != targetLibId) lib
                            else lib.copy(
                                cards = lib.cards.map { card ->
                                    if (card.id != targetCardId) card
                                    else {
                                        val mutable = card.resolvedImagePaths.toMutableList()
                                        val targetIdx = if (index in mutable.indices) {
                                            replacedPath = mutable[index]
                                            mutable[index] = savedPath
                                            index
                                        } else {
                                            mutable.add(savedPath)
                                            mutable.lastIndex
                                        }
                                        card.withImages(mutable, activeIndex = targetIdx)
                                            .copy(updatedAtMillis = now)
                                    }
                                },
                                updatedAtMillis = now
                            )
                        }
                        st.copy(libraries = updatedLibs)
                    }
                    repository.deleteImageFileIfUnreferenced(replacedPath, _state.value)
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Error")
                }
        }
    }

    fun setImageFromUri(uri: Uri, onError: (String) -> Unit = {}) {
        addImagesFromUris(listOf(uri), onError = onError)
    }

    fun selectActiveImage(index: Int) {
        mutateActiveCard(debounceMs = 150L) { card ->
            val list = card.resolvedImagePaths
            if (list.isEmpty()) card
            else card.withImages(list, activeIndex = index.coerceIn(0, list.lastIndex))
        }
    }

    fun stepActiveImage(delta: Int) {
        mutateActiveCard(debounceMs = 150L) { card ->
            val list = card.resolvedImagePaths
            if (list.size <= 1) card
            else {
                val cur = card.resolvedActiveImageIndex
                val next = ((cur + delta) % list.size + list.size) % list.size
                card.withImages(list, activeIndex = next)
            }
        }
    }

    fun removeImageAtIndex(index: Int) {
        var removedPath: String? = null
        mutateActiveCard { card ->
            val mutable = card.resolvedImagePaths.toMutableList()
            if (index !in mutable.indices) return@mutateActiveCard card
            removedPath = mutable.removeAt(index)
            val nextIdx = if (mutable.isEmpty()) {
                0
            } else {
                val cur = card.resolvedActiveImageIndex
                when {
                    index < cur -> (cur - 1).coerceAtLeast(0)
                    index == cur -> cur.coerceAtMost(mutable.lastIndex)
                    else -> cur.coerceAtMost(mutable.lastIndex)
                }
            }
            card.withImages(mutable, activeIndex = nextIdx)
        }
        viewModelScope.launch {
            repository.deleteImageFileIfUnreferenced(removedPath, _state.value)
        }
    }

    fun clearActiveImage() {
        val current = activeCard() ?: return
        removeImageAtIndex(current.resolvedActiveImageIndex)
    }

    fun updateImageFraming(
        cardId: String,
        imagePath: String,
        zoom: Float,
        panFracX: Float,
        panFracY: Float,
        fitInside: Boolean
    ) {
        if (imagePath.isBlank()) return
        val framing = CharacterImageFraming(
            zoom = zoom.coerceIn(0.45f, 5f),
            panFracX = panFracX.coerceIn(-2f, 2f),
            panFracY = panFracY.coerceIn(-2f, 2f),
            fitInside = fitInside
        )
        mutateState { st ->
            val now = System.currentTimeMillis()
            val updatedLibs = st.libraries.map { lib ->
                val hasCard = lib.cards.any { it.id == cardId }
                if (!hasCard) lib
                else lib.copy(
                    cards = lib.cards.map { card ->
                        if (card.id != cardId) card
                        else card.copy(
                            imageFramings = card.imageFramings + (imagePath to framing),
                            updatedAtMillis = now
                        )
                    },
                    updatedAtMillis = now
                )
            }
            st.copy(libraries = updatedLibs)
        }
    }

    fun selectLibrary(libraryId: String) {
        mutateState { st ->
            val target = st.libraries.firstOrNull { it.id == libraryId } ?: return@mutateState st
            st.copy(
                activeLibraryId = target.id,
                activeCardId = target.cards.firstOrNull()?.id ?: st.activeCardId
            )
        }
    }

    fun createLibrary(name: String) {
        val clean = name.trim().take(36).ifBlank { return }
        val now = System.currentTimeMillis()
        val firstCard = CharacterCardItem(
            id = "char_${UUID.randomUUID().toString().take(8)}",
            swatches = CharacterPaletteGenerator.generateRandomPalette(
                List(5) { idx -> CharacterColorSwatch(id = "sw_${UUID.randomUUID().toString().take(6)}_$idx", hex = "#888888") }
            ),
            updatedAtMillis = now
        )
        val newLib = CharacterLibraryWorkspace(
            id = "charlib_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            cards = listOf(firstCard),
            updatedAtMillis = now
        )
        mutateState { st ->
            st.copy(
                libraries = st.libraries + newLib,
                activeLibraryId = newLib.id,
                activeCardId = firstCard.id
            )
        }
    }

    fun renameLibrary(libraryId: String, newName: String) {
        val clean = newName.trim().take(36).ifBlank { return }
        mutateState { st ->
            st.copy(
                libraries = st.libraries.map { lib ->
                    if (lib.id == libraryId) lib.copy(name = clean, updatedAtMillis = System.currentTimeMillis()) else lib
                }
            )
        }
    }

    fun duplicateLibrary(libraryId: String) {
        mutateState { st ->
            val src = st.libraries.firstOrNull { it.id == libraryId } ?: return@mutateState st
            val now = System.currentTimeMillis()
            val newLibId = "charlib_${UUID.randomUUID().toString().take(8)}"
            val clonedCards = src.cards.map { card ->
                card.copy(
                    id = "char_${UUID.randomUUID().toString().take(8)}",
                    swatches = card.swatches.map { sw ->
                        sw.copy(id = "sw_${UUID.randomUUID().toString().take(8)}")
                    },
                    updatedAtMillis = now
                )
            }
            val copy = src.copy(
                id = newLibId,
                name = "${src.name} (2)".take(36),
                cards = clonedCards,
                updatedAtMillis = now
            )
            val idx = st.libraries.indexOfFirst { it.id == libraryId }
            val mutable = st.libraries.toMutableList()
            mutable.add((idx + 1).coerceIn(0, mutable.size), copy)
            st.copy(
                libraries = mutable,
                activeLibraryId = newLibId,
                activeCardId = clonedCards.firstOrNull()?.id ?: st.activeCardId
            )
        }
    }

    fun deleteLibrary(libraryId: String) {
        var orphanPaths: List<String> = emptyList()
        mutateState { st ->
            if (st.libraries.size <= 1) return@mutateState st
            orphanPaths = st.libraries.firstOrNull { it.id == libraryId }
                ?.cards
                ?.flatMap { it.resolvedImagePaths }
                .orEmpty()
            val remaining = st.libraries.filterNot { it.id == libraryId }
            val nextLib = if (st.activeLibraryId == libraryId) remaining.first() else remaining.first { it.id == st.activeLibraryId }
            st.copy(
                libraries = remaining,
                activeLibraryId = nextLib.id,
                activeCardId = if (nextLib.cards.any { it.id == st.activeCardId }) st.activeCardId else nextLib.cards.first().id
            )
        }
        viewModelScope.launch {
            orphanPaths.forEach { repository.deleteImageFileIfUnreferenced(it, _state.value) }
        }
    }

    private fun activeCard(): CharacterCardItem? {
        val st = _state.value
        val lib = st.libraries.firstOrNull { it.id == st.activeLibraryId } ?: return null
        return lib.cards.firstOrNull { it.id == st.activeCardId }
    }
}
