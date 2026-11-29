package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.ArtSpinDataSource
import com.example.data.BoardRepository
import com.example.data.ColorPalettesRepository
import com.example.data.ReferenceCardsRepository
import com.example.data.TextCardsRepository
import com.example.data.WheelLocksSnapshot
import com.example.data.WheelLocksStore
import com.example.model.ArtistWheel
import com.example.model.BoardWorkspace
import com.example.model.ImportedFontItem
import com.example.model.PracticeEntry
import com.example.model.ReferenceCard
import com.example.model.ReferencePixelMode
import com.example.model.ReferenceStackWorkspace
import com.example.model.SavedColorPalette
import com.example.model.TextCardItem
import com.example.model.UiState
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import com.example.model.toHexRgb
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerUiState(
    val isVisible: Boolean = false,
    val promptWord: String = "",
    val wheelId: String = "",
    val wheelTitle: String = "",
    val selectedMinutes: Int = 10,
    val remainingSeconds: Int = 600,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val isSaving: Boolean = false
)

data class ReferenceSessionState(
    val intervalSeconds: Int = 120, // 0 means Libre (no auto-advance)
    val remainingSeconds: Int = 120,
    val isRunning: Boolean = false,
    val grayscaleMode: Boolean = false,
    val isMirrored: Boolean = false,
    val rotationQuarterTurns: Int = 0,
    val pixelMode: ReferencePixelMode = ReferencePixelMode.OFF,
    val pixelDim: Int = 0,
    val blurRadius: Float = 0f,
    val completedInSession: Int = 0
)

class ArtSpinViewModel(
    private val repository: ArtSpinDataSource,
    private val referenceRepository: ReferenceCardsRepository,
    private val boardRepository: BoardRepository,
    private val textCardsRepository: TextCardsRepository,
    private val colorPalettesRepository: ColorPalettesRepository,
    private val wheelLocksStore: WheelLocksStore,
    private val currentUserId: String
) : ViewModel() {

    val wheelsState: StateFlow<UiState<List<ArtistWheel>>> = repository.observeWheels(currentUserId)
        .map<List<ArtistWheel>, UiState<List<ArtistWheel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing wheels", rootError)
            emit(UiState.Error(rootError.message ?: "No se pudieron cargar las ruletas"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val practicesState: StateFlow<UiState<List<PracticeEntry>>> = repository.observePractices(currentUserId)
        .map<List<PracticeEntry>, UiState<List<PracticeEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing practices", rootError)
            emit(UiState.Error(rootError.message ?: "No se pudo cargar la bitácora"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val referenceCards: StateFlow<List<ReferenceCard>> = referenceRepository.cards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val referenceStacks: StateFlow<List<ReferenceStackWorkspace>> = referenceRepository.stacks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val activeReferenceStack: StateFlow<ReferenceStackWorkspace> = combine(
        referenceRepository.stacks,
        referenceRepository.activeStackId
    ) { list, activeId ->
        list.firstOrNull { it.id == activeId }
            ?: list.firstOrNull()
            ?: ReferenceStackWorkspace(id = "stack_default", name = "Pila principal", updatedAtMillis = 0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReferenceStackWorkspace(id = "stack_default", name = "Pila principal", updatedAtMillis = 0L)
    )

    val boards: StateFlow<List<BoardWorkspace>> = boardRepository.boards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val canBoardUndo: StateFlow<Boolean> = boardRepository.canUndo
    val canBoardRedo: StateFlow<Boolean> = boardRepository.canRedo

    val textCards: StateFlow<List<TextCardItem>> = textCardsRepository.cards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val presentationSlides: StateFlow<List<TextCardItem>> = textCardsRepository.presentationSlides
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val importedFonts: StateFlow<List<ImportedFontItem>> = textCardsRepository.importedFonts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val collageCardIds: StateFlow<List<String>> = textCardsRepository.collageCardIds
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val savedPalettes: StateFlow<List<SavedColorPalette>> = colorPalettesRepository.palettes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val activeBoard: StateFlow<BoardWorkspace> = combine(
        boardRepository.boards,
        boardRepository.activeBoardId
    ) { list, activeId ->
        list.firstOrNull { it.id == activeId }
            ?: list.firstOrNull()
            ?: BoardWorkspace(id = "board_default", name = "Board principal", updatedAtMillis = 0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BoardWorkspace(id = "board_default", name = "Board principal", updatedAtMillis = 0L)
    )

    private val _selectedWheelId = MutableStateFlow<String?>(null)
    val selectedWheelId: StateFlow<String?> = _selectedWheelId.asStateFlow()

    private val _lastWinningWord = MutableStateFlow<String?>(null)
    val lastWinningWord: StateFlow<String?> = _lastWinningWord.asStateFlow()

    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()

    private val _lockedWordsByWheel = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val lockedWordsByWheel: StateFlow<Map<String, Set<String>>> = _lockedWordsByWheel.asStateFlow()

    private val _autoLockAfterSpin = MutableStateFlow(true)
    val autoLockAfterSpin: StateFlow<Boolean> = _autoLockAfterSpin.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _refSessionState = MutableStateFlow(ReferenceSessionState())
    val refSessionState: StateFlow<ReferenceSessionState> = _refSessionState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var timerJob: Job? = null
    private var refTimerJob: Job? = null
    private var hasAttemptedSeed = false

    init {
        viewModelScope.launch {
            referenceRepository.loadIfNeeded()
            boardRepository.loadIfNeeded()
            textCardsRepository.loadIfNeeded()
            colorPalettesRepository.loadIfNeeded()
            val snapshot = wheelLocksStore.load()
            _lockedWordsByWheel.value = snapshot.lockedWordsByWheel
            _autoLockAfterSpin.value = snapshot.autoLockAfterSpin
        }
        viewModelScope.launch {
            wheelsState.collect { state ->
                if (state is UiState.Success) {
                    val wheels = state.data
                    if (wheels.isEmpty() && !hasAttemptedSeed) {
                        hasAttemptedSeed = true
                        repository.seedStarterWheels(currentUserId)
                    } else if (wheels.isNotEmpty()) {
                        val current = _selectedWheelId.value
                        if (current == null || wheels.none { it.id == current }) {
                            _selectedWheelId.value = wheels.first().id
                        }
                    }
                }
            }
        }
    }

    fun selectWheel(wheelId: String) {
        if (_isSpinning.value) return
        _selectedWheelId.value = wheelId
        _lastWinningWord.value = null
    }

    fun onSpinStarted() {
        _isSpinning.value = true
        _lastWinningWord.value = null
    }

    fun onSpinCompleted(wheel: ArtistWheel, winningWord: String) {
        _isSpinning.value = false
        _lastWinningWord.value = winningWord
        if (_autoLockAfterSpin.value) {
            lockWord(wheel.id, winningWord)
        }
        viewModelScope.launch {
            repository.incrementSpinCount(wheel.id)
        }
    }

    fun toggleAutoLockAfterSpin() {
        val next = !_autoLockAfterSpin.value
        _autoLockAfterSpin.value = next
        persistWheelLocks()
    }

    fun toggleWordLocked(wheelId: String, word: String) {
        if (_isSpinning.value) return
        _lockedWordsByWheel.update { map ->
            val current = map[wheelId].orEmpty()
            val nextSet = if (word in current) current - word else current + word
            if (nextSet.isEmpty()) map - wheelId else map + (wheelId to nextSet)
        }
        persistWheelLocks()
    }

    fun unlockAllWords(wheelId: String) {
        if (_isSpinning.value) return
        _lockedWordsByWheel.update { it - wheelId }
        persistWheelLocks()
    }

    private fun lockWord(wheelId: String, word: String) {
        _lockedWordsByWheel.update { map ->
            val current = map[wheelId].orEmpty()
            map + (wheelId to (current + word))
        }
        persistWheelLocks()
    }

    private fun persistWheelLocks() {
        val snapshot = WheelLocksSnapshot(
            lockedWordsByWheel = _lockedWordsByWheel.value,
            autoLockAfterSpin = _autoLockAfterSpin.value
        )
        viewModelScope.launch {
            wheelLocksStore.save(snapshot)
        }
    }

    fun addWordToWheel(wheel: ArtistWheel, rawInput: String) {
        val parsed = rawInput
            .split(",", "\n")
            .map { it.trim().take(40) }
            .filter { it.isNotEmpty() }
            .distinct()
        if (parsed.isEmpty()) return

        val currentPairs = wheel.words.mapIndexed { idx, w -> w to wheel.hexForIndex(idx) }
        val existingSet = currentPairs.map { it.first }.toSet()
        val additions = parsed.filter { it !in existingSet }
        if (additions.isEmpty() || currentPairs.size >= 40) {
            emitMessage("Esas palabras ya están en la ruleta o alcanzaste el límite (40).")
            return
        }
        val availableSlots = (40 - currentPairs.size).coerceAtLeast(0)
        val newPairs = additions.take(availableSlots).mapIndexed { offset, word ->
            val colorIdx = currentPairs.size + offset
            val hex = wheel.paletteEnum.sliceColors[colorIdx % wheel.paletteEnum.sliceColors.size].toHexRgb()
            word to hex
        }
        val combined = currentPairs + newPairs

        viewModelScope.launch {
            repository.updateWheel(
                wheelId = wheel.id,
                title = wheel.title,
                category = wheel.categoryEnum,
                words = combined.map { it.first },
                wordColors = combined.map { it.second },
                palette = wheel.paletteEnum
            ).onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo agregar la palabra.")
            }
        }
    }

    fun updateWordColor(wheel: ArtistWheel, index: Int, newColorHex: String) {
        if (index !in wheel.words.indices || _isSpinning.value) return
        val updatedColors = wheel.words.indices.map { i ->
            if (i == index) newColorHex else wheel.hexForIndex(i)
        }
        viewModelScope.launch {
            repository.updateWheel(
                wheelId = wheel.id,
                title = wheel.title,
                category = wheel.categoryEnum,
                words = wheel.words,
                wordColors = updatedColors,
                palette = wheel.paletteEnum
            ).onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo cambiar el color.")
            }
        }
    }

    fun removeWordFromWheel(wheel: ArtistWheel, word: String) {
        if (wheel.words.size <= 1) {
            emitMessage("La ruleta necesita al menos 1 palabra para girar.")
            return
        }
        val remainingPairs = wheel.words.mapIndexed { idx, w -> w to wheel.hexForIndex(idx) }
            .filterNot { it.first == word }
        viewModelScope.launch {
            repository.updateWheel(
                wheelId = wheel.id,
                title = wheel.title,
                category = wheel.categoryEnum,
                words = remainingPairs.map { it.first },
                wordColors = remainingPairs.map { it.second },
                palette = wheel.paletteEnum
            ).onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo quitar la palabra.")
            }
        }
    }

    fun shuffleWheelWords(wheel: ArtistWheel) {
        if (wheel.words.size <= 1 || _isSpinning.value) return
        val shuffledPairs = wheel.words.mapIndexed { idx, w -> w to wheel.hexForIndex(idx) }.shuffled()
        viewModelScope.launch {
            repository.updateWheel(
                wheelId = wheel.id,
                title = wheel.title,
                category = wheel.categoryEnum,
                words = shuffledPairs.map { it.first },
                wordColors = shuffledPairs.map { it.second },
                palette = wheel.paletteEnum
            )
        }
    }

    fun createWheel(
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ) {
        viewModelScope.launch {
            repository.createWheel(title, category, words, wordColors, palette)
                .onSuccess { newId ->
                    _selectedWheelId.value = newId
                    _lastWinningWord.value = null
                    emitMessage("Mazo \"$title\" creado.")
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "No se pudo crear el mazo.")
                }
        }
    }

    fun updateWheel(
        wheelId: String,
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ) {
        viewModelScope.launch {
            repository.updateWheel(wheelId, title, category, words, wordColors, palette)
                .onSuccess { emitMessage("Mazo actualizado.") }
                .onFailure { emitMessage(it.localizedMessage ?: "No se pudo actualizar el mazo.") }
        }
    }

    fun deleteWheel(wheelId: String) {
        viewModelScope.launch {
            repository.deleteWheel(wheelId)
                .onSuccess {
                    if (_selectedWheelId.value == wheelId) {
                        _selectedWheelId.value = null
                        _lastWinningWord.value = null
                    }
                    emitMessage("Mazo eliminado.")
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "No se pudo eliminar el mazo.")
                }
        }
    }

    fun restoreStarterDecks() {
        viewModelScope.launch {
            repository.restoreStarterWheels(currentUserId)
                .onSuccess { emitMessage("Mazos iniciales de artista restaurados.") }
                .onFailure { emitMessage("No se pudieron restaurar los mazos.") }
        }
    }

    fun saveQuickPractice(wheel: ArtistWheel, promptWord: String) {
        viewModelScope.launch {
            repository.logPractice(
                wheelId = wheel.id,
                wheelTitle = wheel.title,
                promptWord = promptWord,
                durationMinutes = 0L,
                completed = false,
                note = null
            ).onSuccess {
                emitMessage("\"$promptWord\" guardado en tu bitácora.")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo guardar en la bitácora.")
            }
        }
    }

    fun openPracticeTimer(wheel: ArtistWheel, promptWord: String, minutes: Int = 10) {
        timerJob?.cancel()
        _timerState.value = TimerUiState(
            isVisible = true,
            promptWord = promptWord,
            wheelId = wheel.id,
            wheelTitle = wheel.title,
            selectedMinutes = minutes,
            remainingSeconds = minutes * 60,
            isRunning = true,
            isFinished = false,
            isSaving = false
        )
        startTimerLoop()
    }

    fun selectTimerDuration(minutes: Int) {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                selectedMinutes = minutes,
                remainingSeconds = minutes * 60,
                isRunning = false,
                isFinished = false
            )
        }
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (current.isFinished) return
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            _timerState.update { it.copy(isRunning = true) }
            startTimerLoop()
        }
    }

    fun addOneMinuteToTimer() {
        _timerState.update {
            val nextRemaining = (it.remainingSeconds + 60).coerceAtMost(240 * 60)
            val nextTotal = (it.selectedMinutes + 1).coerceAtMost(240)
            it.copy(
                selectedMinutes = nextTotal,
                remainingSeconds = nextRemaining,
                isFinished = false
            )
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                var shouldStop = false
                _timerState.update { state ->
                    if (!state.isRunning) {
                        shouldStop = true
                        state
                    } else if (state.remainingSeconds <= 1) {
                        shouldStop = true
                        state.copy(remainingSeconds = 0, isRunning = false, isFinished = true)
                    } else {
                        state.copy(remainingSeconds = state.remainingSeconds - 1)
                    }
                }
                if (shouldStop) break
            }
        }
    }

    fun completePracticeSession(note: String?) {
        val state = _timerState.value
        if (state.isSaving) return
        timerJob?.cancel()
        _timerState.update { it.copy(isSaving = true, isRunning = false) }

        val elapsedSeconds = (state.selectedMinutes * 60 - state.remainingSeconds).coerceAtLeast(60)
        val loggedMinutes = (elapsedSeconds / 60L).coerceIn(1L, 240L)

        viewModelScope.launch {
            repository.logPractice(
                wheelId = state.wheelId,
                wheelTitle = state.wheelTitle,
                promptWord = state.promptWord,
                durationMinutes = loggedMinutes,
                completed = true,
                note = note
            ).onSuccess {
                _timerState.value = TimerUiState()
                emitMessage("¡Práctica de \"${state.promptWord}\" completada!")
            }.onFailure {
                _timerState.update { s -> s.copy(isSaving = false) }
                emitMessage(it.localizedMessage ?: "No se pudo guardar la práctica.")
            }
        }
    }

    fun dismissPracticeTimer() {
        timerJob?.cancel()
        _timerState.value = TimerUiState()
    }

    fun togglePracticeCompleted(entry: PracticeEntry) {
        viewModelScope.launch {
            repository.updatePractice(
                practiceId = entry.id,
                completed = !entry.completed,
                durationMinutes = entry.durationMinutes,
                note = entry.note
            ).onFailure {
                emitMessage("No se pudo actualizar la entrada.")
            }
        }
    }

    fun updatePracticeNote(entry: PracticeEntry, note: String) {
        viewModelScope.launch {
            repository.updatePractice(
                practiceId = entry.id,
                completed = entry.completed,
                durationMinutes = entry.durationMinutes,
                note = note
            ).onSuccess {
                emitMessage("Nota guardada.")
            }.onFailure {
                emitMessage("No se pudo guardar la nota.")
            }
        }
    }

    fun deletePractice(practiceId: String) {
        viewModelScope.launch {
            repository.deletePractice(practiceId)
                .onFailure { emitMessage("No se pudo eliminar la entrada.") }
        }
    }

    // --- Stackable Reference Cards & Timer ---

    fun importReferenceImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            referenceRepository.importImages(uris)
                .onSuccess { count ->
                    if (count > 0) {
                        emitMessage("$count ${if (count == 1) "referencia importada" else "referencias importadas"}.")
                    }
                }
                .onFailure {
                    emitMessage("No se pudieron importar las imágenes.")
                }
        }
    }

    fun nextReferenceCard(fromTimerAutoAdvance: Boolean = false) {
        viewModelScope.launch {
            referenceRepository.moveTopToBack()
            val interval = _refSessionState.value.intervalSeconds
            _refSessionState.update { state ->
                state.copy(
                    remainingSeconds = interval,
                    isMirrored = false,
                    rotationQuarterTurns = 0,
                    completedInSession = if (fromTimerAutoAdvance) state.completedInSession + 1 else state.completedInSession
                )
            }
        }
    }

    fun previousReferenceCard() {
        viewModelScope.launch {
            referenceRepository.moveBackToTop()
            val interval = _refSessionState.value.intervalSeconds
            _refSessionState.update {
                it.copy(
                    remainingSeconds = interval,
                    isMirrored = false,
                    rotationQuarterTurns = 0
                )
            }
        }
    }

    fun shuffleReferenceCards() {
        viewModelScope.launch {
            referenceRepository.shuffleCards()
            val interval = _refSessionState.value.intervalSeconds
            _refSessionState.update {
                it.copy(
                    remainingSeconds = interval,
                    isMirrored = false,
                    rotationQuarterTurns = 0
                )
            }
        }
    }

    fun deleteReferenceCard(cardId: String) {
        viewModelScope.launch {
            referenceRepository.deleteCard(cardId)
            _refSessionState.update { it.copy(isMirrored = false, rotationQuarterTurns = 0) }
            if (referenceCards.value.size <= 1) {
                refTimerJob?.cancel()
                _refSessionState.update { it.copy(isRunning = false) }
            }
        }
    }

    fun selectReferenceInterval(seconds: Int) {
        refTimerJob?.cancel()
        _refSessionState.update {
            it.copy(
                intervalSeconds = seconds,
                remainingSeconds = seconds,
                isRunning = false
            )
        }
    }

    fun toggleReferenceGrayscale() {
        _refSessionState.update { it.copy(grayscaleMode = !it.grayscaleMode) }
    }

    fun toggleReferenceMirror() {
        _refSessionState.update { it.copy(isMirrored = !it.isMirrored) }
    }

    fun rotateReferenceRight() {
        _refSessionState.update { it.copy(rotationQuarterTurns = it.rotationQuarterTurns + 1) }
    }

    fun cycleReferencePixelMode(enabledDims: List<Int> = listOf(2, 3, 4, 5)) {
        _refSessionState.update { state ->
            val nextDim = com.example.model.nextPixelDimInList(state.pixelDim, enabledDims)
            val nextMode = ReferencePixelMode.entries.firstOrNull { it.gridDim == nextDim } ?: ReferencePixelMode.OFF
            state.copy(pixelMode = nextMode, pixelDim = nextDim)
        }
    }

    fun toggleReferenceBlur(intensity: Float = 18f) {
        _refSessionState.update { state ->
            val nextBlur = if (state.blurRadius > 0.5f) 0f else intensity.coerceIn(6f, 40f)
            state.copy(blurRadius = nextBlur)
        }
    }

    fun selectReferenceStack(stackId: String) {
        refTimerJob?.cancel()
        _refSessionState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.intervalSeconds,
                isMirrored = false,
                rotationQuarterTurns = 0
            )
        }
        viewModelScope.launch { referenceRepository.selectStack(stackId) }
    }

    fun createReferenceStack(name: String) {
        refTimerJob?.cancel()
        _refSessionState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.intervalSeconds,
                isMirrored = false,
                rotationQuarterTurns = 0
            )
        }
        viewModelScope.launch { referenceRepository.createStack(name) }
    }

    fun renameReferenceStack(stackId: String, newName: String) {
        viewModelScope.launch { referenceRepository.renameStack(stackId, newName) }
    }

    fun deleteReferenceStack(stackId: String) {
        viewModelScope.launch { referenceRepository.deleteStack(stackId) }
    }

    fun toggleReferenceTimerRunning() {
        val state = _refSessionState.value
        if (state.intervalSeconds <= 0 || referenceCards.value.isEmpty()) return
        if (state.isRunning) {
            refTimerJob?.cancel()
            _refSessionState.update { it.copy(isRunning = false) }
        } else {
            val startFrom = if (state.remainingSeconds <= 0) state.intervalSeconds else state.remainingSeconds
            _refSessionState.update { it.copy(isRunning = true, remainingSeconds = startFrom) }
            startReferenceTimerLoop()
        }
    }

    private fun startReferenceTimerLoop() {
        refTimerJob?.cancel()
        refTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _refSessionState.value
                if (!current.isRunning || current.intervalSeconds <= 0 || referenceCards.value.isEmpty()) {
                    _refSessionState.update { it.copy(isRunning = false) }
                    break
                }
                if (current.remainingSeconds <= 1) {
                    StudioSoundEngine.play(StudioSoundCue.TIMER_FINISH)
                    referenceRepository.moveTopToBack()
                    _refSessionState.update { state ->
                        state.copy(
                            remainingSeconds = state.intervalSeconds,
                            isMirrored = false,
                            rotationQuarterTurns = 0,
                            completedInSession = state.completedInSession + 1
                        )
                    }
                } else {
                    _refSessionState.update { state ->
                        state.copy(remainingSeconds = state.remainingSeconds - 1)
                    }
                }
            }
        }
    }

    // --- PureRef-style Multi-Board Library, Notes & Canvas ---

    fun selectBoard(boardId: String) {
        viewModelScope.launch { boardRepository.selectBoard(boardId) }
    }

    fun createBoard(name: String) {
        viewModelScope.launch {
            boardRepository.createBoard(name)
            emitMessage("Board \"$name\" creado.")
        }
    }

    fun renameBoard(boardId: String, newName: String) {
        viewModelScope.launch { boardRepository.renameBoard(boardId, newName) }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            boardRepository.deleteBoard(boardId)
            emitMessage("Board eliminado.")
        }
    }

    fun importBoardImages(uris: List<Uri>, lockNewImages: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            boardRepository.importImages(uris, lockNewImages)
                .onSuccess { count ->
                    if (count > 0) {
                        emitMessage("$count ${if (count == 1) "imagen añadida al board" else "imágenes añadidas al board"}.")
                    }
                }
                .onFailure {
                    emitMessage("No se pudieron importar las imágenes al board.")
                }
        }
    }

    fun setBoardItemPosition(id: String, newX: Float, newY: Float) {
        boardRepository.setItemPositionInMemory(id, newX, newY)
    }

    fun moveBoardSelectionBy(ids: Set<String>, dxDp: Float, dyDp: Float) {
        boardRepository.moveSelectionByInMemory(ids, dxDp, dyDp)
    }

    fun moveBoardGroupBy(groupId: String, dxDp: Float, dyDp: Float) {
        boardRepository.moveGroupByInMemory(groupId, dxDp, dyDp)
    }

    fun resizeBoardItemBy(id: String, deltaWidthDp: Float) {
        boardRepository.resizeItemByInMemory(id, deltaWidthDp)
    }

    fun setBoardNotePosition(id: String, newX: Float, newY: Float) {
        boardRepository.setNotePositionInMemory(id, newX, newY)
    }

    fun resizeBoardNoteBy(id: String, deltaWidthDp: Float) {
        boardRepository.resizeNoteByInMemory(id, deltaWidthDp)
    }

    fun recordBoardDragSnapshot() {
        boardRepository.recordUndoSnapshotForGesture()
    }

    fun undoBoard() {
        viewModelScope.launch { boardRepository.undo() }
    }

    fun redoBoard() {
        viewModelScope.launch { boardRepository.redo() }
    }

    fun persistBoard() {
        viewModelScope.launch { boardRepository.persistCurrent() }
    }

    fun bringBoardItemToFront(id: String) {
        viewModelScope.launch { boardRepository.bringItemToFront(id) }
    }

    fun toggleBoardItemMirror(id: String) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) { it.copy(isMirrored = !it.isMirrored) }
        }
    }

    fun rotateBoardItem(id: String) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) }
        }
    }

    fun toggleBoardItemGrayscale(id: String) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) { it.copy(isGrayscale = !it.isGrayscale) }
        }
    }

    fun toggleBoardItemLock(id: String) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) { it.copy(isLocked = !it.isLocked) }
        }
    }

    fun cycleBoardItemPixelDim(id: String, enabledDims: List<Int> = listOf(2, 3, 4, 5)) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) { it.copy(pixelDim = it.nextPixelDim(enabledDims)) }
        }
    }

    fun toggleBoardItemBlur(id: String, intensity: Float = 18f) {
        viewModelScope.launch {
            boardRepository.updateImageAndPersist(id) {
                val nextBlur = if (it.blurRadius > 0.5f) 0f else intensity.coerceIn(6f, 40f)
                it.copy(blurRadius = nextBlur)
            }
        }
    }

    fun toggleLockAllBoardImages(locked: Boolean) {
        viewModelScope.launch {
            boardRepository.toggleLockAllImages(locked)
            emitMessage(
                if (locked) "Imágenes bloqueadas para mover la vista."
                else "Imágenes desbloqueadas."
            )
        }
    }

    fun deleteBoardItem(id: String) {
        viewModelScope.launch { boardRepository.deleteItem(id) }
    }

    fun addBoardNote(
        text: String,
        colorHex: String,
        fontSizeSp: Float,
        textAlign: String,
        isBold: Boolean,
        isItalic: Boolean,
        textColorHex: String
    ) {
        viewModelScope.launch {
            boardRepository.addNote(
                text = text,
                colorHex = colorHex,
                fontSizeSp = fontSizeSp,
                textAlign = textAlign,
                isBold = isBold,
                isItalic = isItalic,
                textColorHex = textColorHex
            )
        }
    }

    fun updateBoardNote(
        id: String,
        text: String,
        colorHex: String,
        fontSizeSp: Float,
        textAlign: String,
        isBold: Boolean,
        isItalic: Boolean,
        textColorHex: String
    ) {
        val clean = text.trim().take(240)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            boardRepository.updateNoteAndPersist(id) {
                it.copy(
                    text = clean,
                    colorHex = colorHex,
                    fontSizeSp = fontSizeSp.coerceIn(11f, 28f),
                    textAlign = textAlign,
                    isBold = isBold,
                    isItalic = isItalic,
                    textColorHex = textColorHex
                )
            }
        }
    }

    fun bringBoardNoteToFront(id: String) {
        viewModelScope.launch { boardRepository.bringNoteToFront(id) }
    }

    fun toggleBoardNoteLock(id: String) {
        viewModelScope.launch {
            boardRepository.updateNoteAndPersist(id) { it.copy(isLocked = !it.isLocked) }
        }
    }

    fun deleteBoardNote(id: String) {
        viewModelScope.launch { boardRepository.deleteNote(id) }
    }

    fun groupBoardSelection(title: String, selectedIds: Set<String>, colorHex: String) {
        viewModelScope.launch {
            boardRepository.groupSelection(title, selectedIds, colorHex)
            emitMessage("Elementos agrupados en \"$title\".")
        }
    }

    fun updateBoardGroup(groupId: String, title: String, colorHex: String, isLocked: Boolean) {
        val clean = title.trim().take(36).ifEmpty { "Grupo" }
        viewModelScope.launch {
            boardRepository.updateGroupAndPersist(groupId) {
                it.copy(title = clean, colorHex = colorHex, isLocked = isLocked)
            }
        }
    }

    fun toggleBoardGroupLock(groupId: String) {
        viewModelScope.launch {
            boardRepository.updateGroupAndPersist(groupId) { it.copy(isLocked = !it.isLocked) }
        }
    }

    fun ungroupBoardGroup(groupId: String) {
        viewModelScope.launch {
            boardRepository.ungroupAndPersist(groupId)
            emitMessage("Recuadro desagrupado.")
        }
    }

    fun arrangeBoardGrid(columns: Int = 2) {
        viewModelScope.launch { boardRepository.arrangeGrid(columns) }
    }

    // --- Texto (Logo & Typography Studio Cards) ---

    fun addTextCard(draft: TextCardItem) {
        viewModelScope.launch {
            textCardsRepository.createCard(draft)
        }
    }

    fun updateTextCard(card: TextCardItem) {
        viewModelScope.launch { textCardsRepository.updateCard(card) }
    }

    fun duplicateTextCard(id: String) {
        viewModelScope.launch {
            textCardsRepository.duplicateCard(id)
            emitMessage("Tarjeta duplicada.")
        }
    }

    fun deleteTextCard(id: String) {
        viewModelScope.launch { textCardsRepository.deleteCard(id) }
    }

    fun reorderTextCards(orderedIds: List<String>) {
        viewModelScope.launch { textCardsRepository.reorderCards(orderedIds) }
    }

    fun addPresentationSlide(draft: TextCardItem) {
        viewModelScope.launch { textCardsRepository.createPresentationSlide(draft) }
    }

    fun updatePresentationSlide(slide: TextCardItem) {
        viewModelScope.launch { textCardsRepository.updatePresentationSlide(slide) }
    }

    fun duplicatePresentationSlide(id: String) {
        viewModelScope.launch { textCardsRepository.duplicatePresentationSlide(id) }
    }

    fun deletePresentationSlide(id: String) {
        viewModelScope.launch { textCardsRepository.deletePresentationSlide(id) }
    }

    fun movePresentationSlide(id: String, delta: Int) {
        viewModelScope.launch { textCardsRepository.movePresentationSlide(id, delta) }
    }

    fun applySharedTextToCards(cardIds: Set<String>, sharedText: String) {
        viewModelScope.launch {
            textCardsRepository.applySharedText(cardIds, sharedText)
            emitMessage("Texto aplicado al collage.")
        }
    }

    fun toggleCardInCollage(cardId: String) {
        viewModelScope.launch { textCardsRepository.toggleCardInCollage(cardId) }
    }

    fun setCollageSlotCard(slotIndex: Int, cardId: String) {
        viewModelScope.launch { textCardsRepository.setCollageSlotCard(slotIndex, cardId) }
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            textCardsRepository.importFontFromUri(uri)
                .onSuccess { font -> emitMessage("Fuente \"${font.displayName}\" importada.") }
                .onFailure { emitMessage(it.localizedMessage ?: "No se pudo importar la fuente.") }
        }
    }

    suspend fun importGoogleFont(familyName: String): Result<ImportedFontItem> =
        textCardsRepository.importGoogleFont(familyName)

    suspend fun importTextCardBackgroundImage(uri: Uri): Result<String> =
        textCardsRepository.importCardBackgroundFromUri(uri)

    fun deleteCustomFont(fontId: String) {
        viewModelScope.launch {
            textCardsRepository.deleteImportedFont(fontId)
            emitMessage("Fuente eliminada.")
        }
    }

    fun saveColorPalette(name: String, harmonyMode: String, hexColors: List<String>) {
        viewModelScope.launch {
            colorPalettesRepository.savePalette(name, harmonyMode, hexColors)
            emitMessage("Paleta guardada.")
        }
    }

    fun deleteColorPalette(id: String) {
        viewModelScope.launch {
            colorPalettesRepository.deletePalette(id)
        }
    }

    fun showStudioMessage(msg: String) {
        emitMessage(msg)
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _events.emit(msg) }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        refTimerJob?.cancel()
    }

    private companion object {
        const val TAG = "WiggleVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
