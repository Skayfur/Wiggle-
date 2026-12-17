package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.StudioSoundCue
import com.example.audio.StudioSoundEngine
import com.example.data.AppUpdateCheckResult
import com.example.data.AppUpdateChecker
import com.example.data.ArtSpinDataSource
import com.example.data.BoardRepository
import com.example.data.ColorPalettesRepository
import com.example.data.CommissionsRepository
import com.example.data.FileMetaCache
import com.example.data.ImageOrganizerRepository
import com.example.data.PinterestBoardImporter
import com.example.data.PinterestFailureReason
import com.example.data.PinterestImportException
import com.example.data.PinterestImportPhase
import com.example.data.PinterestImportProgress
import com.example.data.PinterestUrlValidator
import com.example.data.ReferenceCardsRepository
import com.example.data.SketchbookRepository
import com.example.data.TextCardsRepository
import com.example.data.WheelLocksSnapshot
import com.example.data.WheelLocksStore
import com.example.model.YouTubeUrlParser
import com.example.model.ArtistWheel
import com.example.model.BoardWorkspace
import com.example.model.CharacterRefLibrary
import com.example.model.ColorPaletteLibrary
import com.example.model.CommissionAttachment
import com.example.model.CommissionChecklistItem
import com.example.model.CommissionItem
import com.example.model.CommissionStatus
import com.example.model.ImportedFontItem
import com.example.model.OrganizedImageItem
import com.example.model.OrganizerFolder
import com.example.model.OrganizerTag
import com.example.model.POMODORO_STACK_ID
import com.example.model.PracticeEntry
import com.example.model.ReferenceCard
import com.example.model.ReferencePixelMode
import com.example.model.ReferenceStackWorkspace
import com.example.model.SavedColorPalette
import com.example.model.SketchbookFormat
import com.example.model.SketchbookWorkspace
import com.example.model.TextCardItem
import com.example.model.TextLibraryWorkspace
import com.example.model.UiState
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import com.example.model.toHexRgb
import com.example.ui.components.ColorSphereState
import com.example.ui.components.TextCardPngExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.UUID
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

@Immutable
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

@Immutable
data class ReferenceSessionState(
    val intervalSeconds: Int = 120, // 0 means Libre (no auto-advance)
    val remainingSeconds: Int = 120,
    val isRunning: Boolean = false,
    val grayscaleMode: Boolean = false,
    val isMirrored: Boolean = false,
    val rotationQuarterTurns: Int = 0,
    val transformCardId: String? = null,
    val pixelMode: ReferencePixelMode = ReferencePixelMode.OFF,
    val pixelDim: Int = 0,
    val blurRadius: Float = 0f,
    val completedInSession: Int = 0
)

@Immutable
data class BoardViewportState(
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f
)

@Immutable
data class SketchbookViewState(
    val openedBookId: String? = null,
    val isGridView: Boolean = false,
    val shelfIsGridView: Boolean = true,
    val spreadIndexByBook: Map<String, Int> = emptyMap(),
    val zoomBookId: String? = null,
    val zoomSlotIdx: Int = -1,
    val bookZoom: Float = 1f,
    val bookPanX: Float = 0f,
    val bookPanY: Float = 0f,
    val shelfScrollIndex: Int = 0,
    val shelfScrollOffset: Int = 0
)

class ArtSpinViewModel(
    private val repository: ArtSpinDataSource,
    private val referenceRepository: ReferenceCardsRepository,
    private val boardRepository: BoardRepository,
    private val textCardsRepository: TextCardsRepository,
    private val colorPalettesRepository: ColorPalettesRepository,
    private val sketchbookRepository: SketchbookRepository,
    private val imageOrganizerRepository: ImageOrganizerRepository,
    private val commissionsRepository: CommissionsRepository,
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

    val commissions: StateFlow<List<CommissionItem>> = commissionsRepository.commissions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val studioChecklist: StateFlow<List<CommissionChecklistItem>> = commissionsRepository.studioChecklist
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

    val textLibraries: StateFlow<List<TextLibraryWorkspace>> = textCardsRepository.libraries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val activeTextLibrary: StateFlow<TextLibraryWorkspace> = combine(
        textCardsRepository.libraries,
        textCardsRepository.activeLibraryId
    ) { list, activeId ->
        list.firstOrNull { it.id == activeId }
            ?: list.firstOrNull()
            ?: TextLibraryWorkspace(id = "txtlib_default", name = "Principal", updatedAtMillis = 0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TextLibraryWorkspace(id = "txtlib_default", name = "Principal", updatedAtMillis = 0L)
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

    val colorLibraries: StateFlow<List<ColorPaletteLibrary>> = colorPalettesRepository.libraries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val activeColorLibrary: StateFlow<ColorPaletteLibrary> = combine(
        colorPalettesRepository.libraries,
        colorPalettesRepository.activeLibraryId
    ) { libs, activeId ->
        libs.firstOrNull { it.id == activeId }
            ?: libs.firstOrNull()
            ?: ColorPaletteLibrary(id = "collib_default", name = "Principal", updatedAtMillis = 0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ColorPaletteLibrary(id = "collib_default", name = "Principal", updatedAtMillis = 0L)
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

    val sketchbooks: StateFlow<List<SketchbookWorkspace>> = sketchbookRepository.sketchbooks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val activeSketchbookId: StateFlow<String?> = sketchbookRepository.activeSketchbookId
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val organizerFolders: StateFlow<List<OrganizerFolder>> = imageOrganizerRepository.folders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val organizerTags: StateFlow<List<OrganizerTag>> = imageOrganizerRepository.tags
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val organizerItems: StateFlow<List<OrganizedImageItem>> = imageOrganizerRepository.items
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val characterRefLibraries: StateFlow<List<CharacterRefLibrary>> = imageOrganizerRepository.characterLibraries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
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

    private val _colorPickerMode = MutableStateFlow(0) // 0 = Wheel, 1 = 3D Sphere
    val colorPickerMode: StateFlow<Int> = _colorPickerMode.asStateFlow()

    private val _colorSphereState = MutableStateFlow(ColorSphereState())
    val colorSphereState: StateFlow<ColorSphereState> = _colorSphereState.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateCheckResult = MutableStateFlow<AppUpdateCheckResult?>(null)
    val updateCheckResult: StateFlow<AppUpdateCheckResult?> = _updateCheckResult.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var timerJob: Job? = null
    private var refTimerJob: Job? = null
    private var hasAttemptedSeed = false

    fun setColorPickerMode(mode: Int) {
        _colorPickerMode.value = mode.coerceIn(0, 1)
    }

    fun updateColorSphereState(state: ColorSphereState) {
        _colorSphereState.value = state
    }

    fun checkForAppUpdates(currentVersionName: String) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            try {
                _updateCheckResult.value = AppUpdateChecker.checkLatestRelease(currentVersionName)
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    init {
        viewModelScope.launch {
            coroutineScope {
                launch(Dispatchers.IO) { referenceRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { boardRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { textCardsRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { colorPalettesRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { sketchbookRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { imageOrganizerRepository.loadIfNeeded() }
                launch(Dispatchers.IO) { commissionsRepository.loadIfNeeded() }
                launch(Dispatchers.IO) {
                    val snapshot = wheelLocksStore.load()
                    _lockedWordsByWheel.value = snapshot.lockedWordsByWheel
                    _autoLockAfterSpin.value = snapshot.autoLockAfterSpin
                }
            }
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

    fun duplicateWheel(wheel: ArtistWheel) {
        viewModelScope.launch {
            val copyTitle = "${wheel.title} (2)".take(40)
            val copyColors = wheel.words.indices.map { idx -> wheel.hexForIndex(idx) }
            repository.createWheel(
                title = copyTitle,
                category = wheel.categoryEnum,
                words = wheel.words,
                wordColors = copyColors,
                palette = wheel.paletteEnum
            ).onSuccess { newId ->
                _selectedWheelId.value = newId
                _lastWinningWord.value = null
                emitMessage("Mazo \"$copyTitle\" duplicado.")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo duplicar el mazo.")
            }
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

    fun addReferenceTextCard(textCard: TextCardItem, renderedFilePath: String) {
        viewModelScope.launch {
            referenceRepository.addTextCard(textCard, renderedFilePath)
                .onFailure { emitMessage("No se pudo crear la tarjeta de texto.") }
        }
    }

    fun addReferenceYouTubeCard(videoId: String, title: String? = null) {
        val safeId = YouTubeUrlParser.extractVideoId(videoId)
            ?: videoId.trim().takeIf { YOUTUBE_ID_REGEX.matches(it) }
            ?: run {
                emitMessage("Enlace de YouTube no válido.")
                return
            }
        viewModelScope.launch {
            val cleanedTitle = title?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
                ?: fetchYouTubeOEmbedTitle(safeId)
                ?: "YouTube · $safeId"
            referenceRepository.addYouTubeCard(safeId, cleanedTitle)
                .onFailure { emitMessage("No se pudo agregar el video de YouTube.") }
        }
    }

    private suspend fun fetchYouTubeOEmbedTitle(safeVideoId: String): String? =
        withContext(Dispatchers.IO) {
            if (!YOUTUBE_ID_REGEX.matches(safeVideoId)) return@withContext null
            runCatching {
                val url = URL("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$safeVideoId&format=json")
                if (!"https".equals(url.protocol, ignoreCase = true) ||
                    !url.host.equals("www.youtube.com", ignoreCase = true)
                ) {
                    return@runCatching null
                }
                val addrs = InetAddress.getAllByName(url.host)
                if (addrs.isEmpty() || addrs.any { !PinterestUrlValidator.isSafePublicAddress(it) }) {
                    return@runCatching null
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 4_000
                    readTimeout = 4_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Wiggle-Android-App")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(2048)
                    var total = 0
                    val maxBytes = 32 * 1024
                    conn.inputStream.use { input ->
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            val allowed = (maxBytes - total).coerceAtMost(r)
                            if (allowed > 0) {
                                out.write(buf, 0, allowed)
                                total += allowed
                            }
                            if (total >= maxBytes) break
                        }
                    }
                    val rawTitle = JSONObject(out.toString(Charsets.UTF_8.name()))
                        .optString("title", "")
                        .trim()
                        .take(120)
                    rawTitle.takeIf { it.isNotEmpty() }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    fun updateReferenceTextCard(cardId: String, textCard: TextCardItem, renderedFilePath: String) {
        viewModelScope.launch {
            referenceRepository.updateTextCard(cardId, textCard, renderedFilePath)
                .onFailure { emitMessage("No se pudo actualizar la tarjeta de texto.") }
        }
    }

    fun sendReferenceTextCardToTextTab(textCard: TextCardItem) {
        viewModelScope.launch {
            textCardsRepository.createCard(
                textCard.copy(
                    id = "",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            emitMessage("Tarjeta enviada a Texto.")
        }
    }

    fun nextReferenceCard(fromTimerAutoAdvance: Boolean = false) {
        val interval = _refSessionState.value.intervalSeconds
        _refSessionState.update { state ->
            state.copy(
                remainingSeconds = interval,
                isMirrored = false,
                rotationQuarterTurns = 0,
                transformCardId = null,
                completedInSession = if (fromTimerAutoAdvance) state.completedInSession + 1 else state.completedInSession
            )
        }
        viewModelScope.launch {
            referenceRepository.moveTopToBack()
        }
    }

    fun previousReferenceCard() {
        val interval = _refSessionState.value.intervalSeconds
        _refSessionState.update {
            it.copy(
                remainingSeconds = interval,
                isMirrored = false,
                rotationQuarterTurns = 0,
                transformCardId = null
            )
        }
        viewModelScope.launch {
            referenceRepository.moveBackToTop()
        }
    }

    fun shuffleReferenceCards() {
        val interval = _refSessionState.value.intervalSeconds
        _refSessionState.update {
            it.copy(
                remainingSeconds = interval,
                isMirrored = false,
                rotationQuarterTurns = 0,
                transformCardId = null
            )
        }
        viewModelScope.launch {
            referenceRepository.shuffleCards()
        }
    }

    fun reorderReferenceCardsById(orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        viewModelScope.launch {
            referenceRepository.reorderCardsById(orderedIds)
        }
    }

    fun deleteReferenceCard(cardId: String) {
        _refSessionState.update { it.copy(isMirrored = false, rotationQuarterTurns = 0, transformCardId = null) }
        viewModelScope.launch {
            referenceRepository.deleteCard(cardId)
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
        val topId = referenceCards.value.firstOrNull()?.id
        _refSessionState.update { state ->
            val sameCard = state.transformCardId == null || state.transformCardId == topId
            val currentMirrored = if (sameCard) state.isMirrored else false
            val currentTurns = if (sameCard) state.rotationQuarterTurns else 0
            state.copy(
                isMirrored = !currentMirrored,
                rotationQuarterTurns = currentTurns,
                transformCardId = topId
            )
        }
    }

    fun rotateReferenceRight() {
        val topId = referenceCards.value.firstOrNull()?.id
        _refSessionState.update { state ->
            val sameCard = state.transformCardId == null || state.transformCardId == topId
            val currentMirrored = if (sameCard) state.isMirrored else false
            val currentTurns = if (sameCard) state.rotationQuarterTurns else 0
            state.copy(
                rotationQuarterTurns = currentTurns + 1,
                isMirrored = currentMirrored,
                transformCardId = topId
            )
        }
    }

    fun cycleReferencePixelMode(
        enabledDims: List<Int> = com.example.data.DEFAULT_PIXEL_DIMS,
        cardId: String? = null
    ) {
        val targetId = cardId ?: referenceCards.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            referenceRepository.cycleCardPixelDim(targetId, enabledDims)
        }
    }

    fun setReferenceCardSecondaryImage(cardId: String, uri: Uri) {
        viewModelScope.launch {
            referenceRepository.setCardSecondaryImage(cardId, uri)
                .onSuccess { emitMessage("Imagen comparativa añadida.") }
                .onFailure { emitMessage("No se pudo añadir la imagen comparativa.") }
        }
    }

    fun clearReferenceCardSecondaryImage(cardId: String) {
        viewModelScope.launch {
            referenceRepository.clearCardSecondaryImage(cardId)
            emitMessage("Imagen comparativa eliminada.")
        }
    }

    fun setReferenceCardDualViewMode(cardId: String, mode: Int) {
        viewModelScope.launch {
            referenceRepository.setCardDualViewMode(cardId, mode)
        }
    }

    fun saveReferenceCardPaneFraming(
        cardId: String,
        isSecondary: Boolean,
        zoom: Float,
        panFracX: Float,
        panFracY: Float,
        cropFill: Boolean
    ) {
        viewModelScope.launch {
            referenceRepository.saveCardPaneFraming(
                cardId = cardId,
                isSecondary = isSecondary,
                zoom = zoom,
                panFracX = panFracX,
                panFracY = panFracY,
                cropFill = cropFill
            )
        }
    }

    fun toggleReferenceBlur(cardId: String? = null, intensity: Float = 18f) {
        val targetId = cardId ?: referenceCards.value.firstOrNull()?.id ?: return
        viewModelScope.launch {
            referenceRepository.toggleCardBlur(targetId, intensity)
        }
    }

    fun selectReferenceStack(stackId: String) {
        refTimerJob?.cancel()
        _refSessionState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.intervalSeconds,
                isMirrored = false,
                rotationQuarterTurns = 0,
                transformCardId = null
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
                rotationQuarterTurns = 0,
                transformCardId = null
            )
        }
        viewModelScope.launch { referenceRepository.createStack(name) }
    }

    fun renameReferenceStack(stackId: String, newName: String) {
        viewModelScope.launch { referenceRepository.renameStack(stackId, newName) }
    }

    fun duplicateReferenceStack(stackId: String) {
        refTimerJob?.cancel()
        _refSessionState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.intervalSeconds,
                isMirrored = false,
                rotationQuarterTurns = 0,
                transformCardId = null
            )
        }
        viewModelScope.launch {
            if (referenceRepository.duplicateStack(stackId) != null) {
                emitMessage("Pila duplicada.")
            }
        }
    }

    fun deleteReferenceStack(stackId: String) {
        viewModelScope.launch { referenceRepository.deleteStack(stackId) }
    }

    fun toggleReferenceTimerRunning() {
        val state = _refSessionState.value
        val isPomodoro = activeReferenceStack.value.id == POMODORO_STACK_ID
        if (state.intervalSeconds <= 0 || (referenceCards.value.isEmpty() && !isPomodoro)) return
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
                val isPomodoro = activeReferenceStack.value.id == POMODORO_STACK_ID
                if (!current.isRunning || current.intervalSeconds <= 0 || (referenceCards.value.isEmpty() && !isPomodoro)) {
                    _refSessionState.update { it.copy(isRunning = false) }
                    break
                }
                if (current.remainingSeconds <= 1) {
                    StudioSoundEngine.play(StudioSoundCue.TIMER_FINISH)
                    if (referenceCards.value.isNotEmpty()) {
                        referenceRepository.moveTopToBack()
                    }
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

    fun duplicateBoard(boardId: String) {
        viewModelScope.launch {
            if (boardRepository.duplicateBoard(boardId) != null) {
                emitMessage("Board duplicado.")
            }
        }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            boardRepository.deleteBoard(boardId)
            emitMessage("Board eliminado.")
        }
    }

    fun importBoardImages(
        uris: List<Uri>,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            boardRepository.importImages(uris, lockNewImages, centerX, centerY)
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

    fun addBoardYouTubeVideo(
        videoId: String,
        title: String? = null,
        lockNewImages: Boolean = false,
        centerX: Float? = null,
        centerY: Float? = null
    ) {
        viewModelScope.launch {
            boardRepository.addYouTubeVideo(
                videoId = videoId,
                title = title,
                lockNewImages = lockNewImages,
                centerX = centerX,
                centerY = centerY
            ).onSuccess {
                emitMessage("Video de YouTube añadido al board.")
            }.onFailure {
                emitMessage("No se pudo añadir el video de YouTube.")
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

    fun cancelBoardDragSnapshot() {
        boardRepository.cancelDragRestoreInMemory()
        viewModelScope.launch { boardRepository.cancelDragRestoreSnapshot() }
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

    fun setBoardItemRotation(id: String, degrees: Float, persist: Boolean = true) {
        val norm = ((degrees % 360f) + 360f) % 360f
        boardRepository.setItemRotationInMemory(id, norm)
        if (persist) {
            viewModelScope.launch {
                boardRepository.persistCurrent()
            }
        }
    }

    fun setBoardItemAspectRatio(id: String, aspectRatio: Float, persist: Boolean = true) {
        val clamped = aspectRatio.coerceIn(0.20f, 5.0f)
        if (!persist) {
            boardRepository.setItemAspectRatioInMemory(id, clamped)
        } else {
            viewModelScope.launch {
                boardRepository.updateImageAndPersist(id) { it.copy(aspectRatio = clamped) }
            }
        }
    }

    fun setBoardItemCrop(
        id: String,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        nextAspectRatio: Float? = null
    ) {
        viewModelScope.launch {
            boardRepository.setItemCrop(
                id = id,
                cropLeft = cropLeft,
                cropTop = cropTop,
                cropRight = cropRight,
                cropBottom = cropBottom,
                nextAspectRatio = nextAspectRatio
            )
        }
    }

    fun compressBoardItemImage(
        id: String,
        qualityPercent: Int,
        maxDimensionPx: Int
    ) {
        viewModelScope.launch {
            boardRepository.compressItemImageFile(id, qualityPercent, maxDimensionPx)
                .onSuccess { (beforeKb, afterKb) ->
                    activeBoard.value.items.firstOrNull { it.id == id }?.filePath?.let { path ->
                        FileMetaCache.invalidate(path)
                    }
                    emitMessage("Imagen comprimida: ${beforeKb}KB -> ${afterKb}KB")
                }
                .onFailure {
                    emitMessage("No se pudo comprimir la imagen.")
                }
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

    fun cycleBoardItemPixelDim(id: String, enabledDims: List<Int> = com.example.data.DEFAULT_PIXEL_DIMS) {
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

    fun setBoardItemBlur(id: String, blurRadius: Float, persist: Boolean = true) {
        val clamped = if (blurRadius <= 0.5f) 0f else blurRadius.coerceIn(4f, 40f)
        boardRepository.setItemBlurInMemory(id, clamped)
        if (persist) {
            viewModelScope.launch {
                boardRepository.persistCurrent()
            }
        }
    }

    fun setBoardItemOpacity(id: String, opacity: Float, persist: Boolean = true) {
        val clamped = opacity.coerceIn(0.10f, 1f)
        boardRepository.setItemOpacityInMemory(id, clamped)
        if (persist) {
            viewModelScope.launch {
                boardRepository.persistCurrent()
            }
        }
    }

    fun toggleLockAllBoardImages(locked: Boolean) {
        viewModelScope.launch {
            boardRepository.toggleLockAllImages(locked)
            emitMessage(
                if (locked) "Elementos bloqueados para mover la vista."
                else "Elementos desbloqueados."
            )
        }
    }

    fun deleteBoardItem(id: String) {
        viewModelScope.launch { boardRepository.deleteItem(id) }
    }

    fun deleteBoardSelection(itemIds: Set<String>, noteIds: Set<String>) {
        if (itemIds.isEmpty() && noteIds.isEmpty()) return
        viewModelScope.launch {
            boardRepository.deleteSelection(itemIds = itemIds, noteIds = noteIds)
        }
    }

    fun duplicateBoardItems(itemIds: Set<String>, onDuplicated: (List<String>) -> Unit = {}) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val newIds = boardRepository.duplicateItems(itemIds)
            if (newIds.isNotEmpty()) {
                onDuplicated(newIds)
            }
        }
    }

    fun addBoardNote(
        text: String,
        colorHex: String,
        fontSizeSp: Float,
        textAlign: String,
        isBold: Boolean,
        isItalic: Boolean,
        textColorHex: String,
        centerX: Float? = null,
        centerY: Float? = null
    ) {
        viewModelScope.launch {
            boardRepository.addNote(
                text = text,
                colorHex = colorHex,
                fontSizeSp = fontSizeSp,
                textAlign = textAlign,
                isBold = isBold,
                isItalic = isItalic,
                textColorHex = textColorHex,
                x = centerX ?: 36f,
                y = centerY ?: 44f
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

    // --- Texto (Logo & Typography Studio Cards + Multi-Library) ---

    fun selectTextLibrary(libraryId: String) {
        viewModelScope.launch { textCardsRepository.selectLibrary(libraryId) }
    }

    fun createTextLibrary(name: String) {
        viewModelScope.launch {
            textCardsRepository.createLibrary(name)
            emitMessage("Librería \"$name\" creada.")
        }
    }

    fun renameTextLibrary(libraryId: String, newName: String) {
        viewModelScope.launch { textCardsRepository.renameLibrary(libraryId, newName) }
    }

    fun duplicateTextLibrary(libraryId: String) {
        viewModelScope.launch {
            if (textCardsRepository.duplicateLibrary(libraryId) != null) {
                emitMessage("Librería duplicada.")
            }
        }
    }

    fun deleteTextLibrary(libraryId: String) {
        viewModelScope.launch {
            textCardsRepository.deleteLibrary(libraryId)
            emitMessage("Librería eliminada.")
        }
    }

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

    fun adjustCollageTextSizes(cardIds: Set<String>, deltaSp: Float) {
        viewModelScope.launch { textCardsRepository.adjustCollageSizes(cardIds, textDeltaSp = deltaSp) }
    }

    fun adjustCollageShapeScales(cardIds: Set<String>, deltaScale: Float) {
        viewModelScope.launch { textCardsRepository.adjustCollageSizes(cardIds, shapeScaleDelta = deltaScale) }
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

    suspend fun importFileAsTextCardBackground(sourcePath: String): Result<String> =
        textCardsRepository.importBackgroundFromFile(sourcePath)

    // --- Cross-section Shared Libraries Actions ---

    fun importImagesToReferenceStack(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            referenceRepository.importCardFiles(paths)
                .onSuccess { count ->
                    if (count > 0) emitMessage("$count imágenes añadidas a Tarjetas.")
                }
                .onFailure { emitMessage("No se pudieron importar a Tarjetas.") }
        }
    }

    fun importImagesToBoard(paths: List<String>, lockNewImages: Boolean = false) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            boardRepository.importImageFiles(paths, lockNewImages)
                .onSuccess { count ->
                    if (count > 0) emitMessage("$count imágenes añadidas al Board.")
                }
                .onFailure { emitMessage("No se pudieron añadir al Board.") }
        }
    }

    fun importTextCardsToBoard(context: Context, cards: List<TextCardItem>, lockNewImages: Boolean = false) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            val fonts = importedFonts.value
            val bitmaps = withContext(Dispatchers.IO) {
                cards.map { TextCardPngExporter.renderCardBitmap(context.applicationContext, it, fonts) }
            }
            boardRepository.importBitmaps(bitmaps, lockNewImages)
                .onSuccess { count ->
                    bitmaps.forEach { if (!it.isRecycled) it.recycle() }
                    if (count > 0) emitMessage("$count tarjetas enviadas al Board.")
                }
                .onFailure {
                    bitmaps.forEach { if (!it.isRecycled) it.recycle() }
                    emitMessage("No se pudieron enviar al Board.")
                }
        }
    }

    fun importTextCardsToReferenceStack(context: Context, cards: List<TextCardItem>) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            val fonts = importedFonts.value
            val tempDir = File(context.cacheDir, "shared_text_refs").apply { mkdirs() }
            val tempPaths = withContext(Dispatchers.IO) {
                cards.map { card ->
                    val bmp = TextCardPngExporter.renderCardBitmap(context.applicationContext, card, fonts)
                    val out = File(tempDir, "txref_${UUID.randomUUID().toString().replace("-", "").take(10)}.png")
                    try {
                        out.outputStream().use { stream ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                        }
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                    out.absolutePath
                }
            }
            referenceRepository.importCardFiles(tempPaths)
                .onSuccess { count ->
                    tempPaths.forEach { runCatching { File(it).delete() } }
                    if (count > 0) emitMessage("$count tarjetas enviadas a Tarjetas.")
                }
                .onFailure {
                    tempPaths.forEach { runCatching { File(it).delete() } }
                    emitMessage("No se pudieron enviar a Tarjetas.")
                }
        }
    }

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

    fun selectColorLibrary(libraryId: String) {
        viewModelScope.launch { colorPalettesRepository.selectLibrary(libraryId) }
    }

    fun createColorLibrary(name: String) {
        viewModelScope.launch {
            colorPalettesRepository.createLibrary(name)
            emitMessage("Biblioteca \"$name\" creada.")
        }
    }

    fun renameColorLibrary(libraryId: String, newName: String) {
        viewModelScope.launch { colorPalettesRepository.renameLibrary(libraryId, newName) }
    }

    fun duplicateColorLibrary(libraryId: String) {
        viewModelScope.launch {
            if (colorPalettesRepository.duplicateLibrary(libraryId) != null) {
                emitMessage("Biblioteca duplicada.")
            }
        }
    }

    fun deleteColorLibrary(libraryId: String) {
        viewModelScope.launch {
            colorPalettesRepository.deleteLibrary(libraryId)
            emitMessage("Biblioteca eliminada.")
        }
    }

    fun showStudioMessage(msg: String) {
        emitMessage(msg)
    }

    // --- Sketchbook Actions ---

    fun selectSketchbook(id: String) {
        viewModelScope.launch { sketchbookRepository.selectSketchbook(id) }
    }

    fun createSketchbook(
        title: String,
        coverColorHex: String,
        formatKey: String = SketchbookFormat.PORTRAIT_3_4.name,
        paperColorHex: String = "#F6F2E9",
        showPageNumbers: Boolean = true
    ) {
        viewModelScope.launch {
            sketchbookRepository.createSketchbook(
                title = title,
                coverColorHex = coverColorHex,
                formatKey = formatKey,
                paperColorHex = paperColorHex,
                showPageNumbers = showPageNumbers
            )
        }
    }

    fun renameSketchbook(id: String, newTitle: String) {
        viewModelScope.launch { sketchbookRepository.renameSketchbook(id, newTitle) }
    }

    fun duplicateSketchbook(id: String) {
        viewModelScope.launch {
            if (sketchbookRepository.duplicateSketchbook(id) != null) {
                emitMessage("Sketchbook duplicado.")
            }
        }
    }

    fun updateSketchbookCoverColor(id: String, colorHex: String) {
        viewModelScope.launch { sketchbookRepository.updateCoverColor(id, colorHex) }
    }

    fun updateSketchbookSettings(
        id: String,
        formatKey: String? = null,
        paperColorHex: String? = null,
        showPageNumbers: Boolean? = null,
        coverColorHex: String? = null,
        bulkFitMode: String? = null,
        bulkDoubleSpread: Boolean? = null
    ) {
        viewModelScope.launch {
            sketchbookRepository.updateBookSettings(
                id = id,
                formatKey = formatKey,
                paperColorHex = paperColorHex,
                showPageNumbers = showPageNumbers,
                coverColorHex = coverColorHex,
                bulkFitMode = bulkFitMode,
                bulkDoubleSpread = bulkDoubleSpread
            )
        }
    }

    fun setSketchbookCoverImageFromUri(id: String, uri: Uri) {
        viewModelScope.launch { sketchbookRepository.setCoverImageFromUri(id, uri) }
    }

    fun setSketchbookBackCoverImageFromUri(id: String, uri: Uri) {
        viewModelScope.launch { sketchbookRepository.setBackCoverImageFromUri(id, uri) }
    }

    fun setSketchbookCoverPage(sketchbookId: String, filePath: String?) {
        viewModelScope.launch {
            sketchbookRepository.setCoverPage(sketchbookId, filePath)
            emitMessage("Portada actualizada.")
        }
    }

    fun setSketchbookBackCoverPage(sketchbookId: String, filePath: String?) {
        viewModelScope.launch {
            sketchbookRepository.setBackCoverPage(sketchbookId, filePath)
            emitMessage("Contraportada actualizada.")
        }
    }

    fun setSketchbookCoverTextCard(id: String, textCard: TextCardItem?, renderedSourcePath: String?) {
        viewModelScope.launch {
            sketchbookRepository.setCoverTextCard(id, textCard, renderedSourcePath)
            emitMessage("Portada actualizada.")
        }
    }

    fun setSketchbookBackCoverTextCard(id: String, textCard: TextCardItem?, renderedSourcePath: String?) {
        viewModelScope.launch {
            sketchbookRepository.setBackCoverTextCard(id, textCard, renderedSourcePath)
            emitMessage("Contraportada actualizada.")
        }
    }

    fun updateSketchbookCoverFitMode(sketchbookId: String, isFrontCover: Boolean, fitMode: String) {
        viewModelScope.launch { sketchbookRepository.updateCoverFitMode(sketchbookId, isFrontCover, fitMode) }
    }

    fun swapSketchbookCovers(id: String) {
        viewModelScope.launch { sketchbookRepository.swapCovers(id) }
    }

    fun deleteSketchbook(id: String) {
        viewModelScope.launch { sketchbookRepository.deleteSketchbook(id) }
    }

    fun addSketchbookPagesFromUris(sketchbookId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            sketchbookRepository.addPagesFromUris(sketchbookId, uris)
                .onSuccess { count ->
                    if (count > 0) emitMessage("$count páginas añadidas.")
                }
                .onFailure { emitMessage("No se pudieron añadir páginas.") }
        }
    }

    fun addSketchbookTextCardPage(
        sketchbookId: String,
        textCard: TextCardItem,
        renderedSourcePath: String,
        isDoubleSpread: Boolean = false
    ) {
        viewModelScope.launch {
            sketchbookRepository.addTextCardPage(sketchbookId, textCard, renderedSourcePath, isDoubleSpread)
                .onFailure { emitMessage("No se pudo añadir la página de texto.") }
        }
    }

    fun updateSketchbookTextCardPage(
        sketchbookId: String,
        pageId: String,
        textCard: TextCardItem,
        renderedSourcePath: String
    ) {
        viewModelScope.launch {
            sketchbookRepository.updateTextCardPage(sketchbookId, pageId, textCard, renderedSourcePath)
                .onFailure { emitMessage("No se pudo actualizar la página.") }
        }
    }

    fun updateSketchbookPageOptions(
        sketchbookId: String,
        pageId: String,
        fitMode: String? = null,
        isDoubleSpread: Boolean? = null
    ) {
        viewModelScope.launch {
            sketchbookRepository.updatePageOptions(sketchbookId, pageId, fitMode, isDoubleSpread)
        }
    }

    fun addSketchbookBlankPage(
        sketchbookId: String,
        insertAtIndex: Int? = null,
        isDoubleSpread: Boolean = false
    ) {
        viewModelScope.launch {
            sketchbookRepository.addBlankPage(sketchbookId, insertAtIndex, isDoubleSpread)
        }
    }

    fun clearSketchbookPageToBlank(sketchbookId: String, pageId: String) {
        viewModelScope.launch {
            sketchbookRepository.clearPageToBlank(sketchbookId, pageId)
        }
    }

    fun setSketchbookPageImageFromUri(sketchbookId: String, pageId: String, uri: Uri) {
        viewModelScope.launch {
            sketchbookRepository.setPageImageFromUri(sketchbookId, pageId, uri)
                .onFailure { emitMessage("No se pudo cargar la imagen.") }
        }
    }

    fun deleteSketchbookPage(sketchbookId: String, pageId: String) {
        viewModelScope.launch { sketchbookRepository.deletePage(sketchbookId, pageId) }
    }

    fun reorderSketchbookPages(sketchbookId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { sketchbookRepository.reorderPages(sketchbookId, fromIndex, toIndex) }
    }

    fun reorderSketchbookPagesById(sketchbookId: String, orderedPageIds: List<String>) {
        viewModelScope.launch { sketchbookRepository.reorderPagesById(sketchbookId, orderedPageIds) }
    }

    fun reorderSketchbooks(orderedIds: List<String>) {
        viewModelScope.launch { sketchbookRepository.reorderSketchbooks(orderedIds) }
    }

    fun stackSketchbooks(sourceBookId: String, targetBookId: String, preferredTitle: String? = null) {
        viewModelScope.launch { sketchbookRepository.stackSketchbooks(sourceBookId, targetBookId, preferredTitle) }
    }

    fun unstackSketchbook(bookId: String) {
        viewModelScope.launch { sketchbookRepository.unstackBook(bookId) }
    }

    fun renameSketchbookStack(stackId: String, newTitle: String) {
        viewModelScope.launch { sketchbookRepository.renameStack(stackId, newTitle) }
    }

    fun disbandSketchbookStack(stackId: String) {
        viewModelScope.launch { sketchbookRepository.disbandStack(stackId) }
    }

    // --- Play-Compliant Image & Tag Organizer Actions ---

    fun linkOrganizerSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            imageOrganizerRepository.linkSafFolder(treeUri)
                .onSuccess { count -> emitMessage("Carpeta vinculada ($count imágenes).") }
                .onFailure { emitMessage("No se pudo vincular la carpeta.") }
        }
    }

    fun createOrganizerInternalFolder(name: String, parentFolderId: String? = null) {
        viewModelScope.launch { imageOrganizerRepository.createInternalFolder(name, parentFolderId) }
    }

    fun renameOrganizerFolder(folderId: String, newName: String) {
        viewModelScope.launch { imageOrganizerRepository.renameFolder(folderId, newName) }
    }

    fun duplicateOrganizerFolder(folderId: String) {
        viewModelScope.launch {
            if (imageOrganizerRepository.duplicateFolder(folderId) != null) {
                emitMessage("Carpeta duplicada.")
            }
        }
    }

    fun moveOrganizerFolder(folderId: String, targetParentId: String?) {
        viewModelScope.launch {
            val ok = imageOrganizerRepository.moveFolder(folderId, targetParentId)
            if (!ok) emitMessage("No se puede mover una carpeta dentro de sí misma.")
        }
    }

    fun renameOrganizerImage(itemId: String, newName: String) {
        viewModelScope.launch { imageOrganizerRepository.renameImage(itemId, newName) }
    }

    fun moveOrganizerImages(itemIds: Set<String>, targetFolderId: String) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.moveImagesToFolder(itemIds, targetFolderId)
            if (count > 0) emitMessage("$count movidas.")
        }
    }

    fun copyOrganizerImages(itemIds: Set<String>, targetFolderId: String) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.copyImagesToFolder(itemIds, targetFolderId)
            if (count > 0) emitMessage("$count copiadas.")
        }
    }

    fun trashOrganizerImages(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.trashImages(itemIds)
            if (count > 0) emitMessage("$count en la papelera.")
        }
    }

    fun restoreOrganizerImages(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.restoreImages(itemIds)
            if (count > 0) emitMessage("$count restauradas.")
        }
    }

    fun trashOrganizerFolder(folderId: String) {
        viewModelScope.launch { imageOrganizerRepository.trashFolder(folderId) }
    }

    fun restoreOrganizerFolder(folderId: String) {
        viewModelScope.launch { imageOrganizerRepository.restoreFolder(folderId) }
    }

    fun emptyOrganizerTrash() {
        viewModelScope.launch {
            val count = imageOrganizerRepository.emptyTrash()
            if (count > 0) emitMessage("Papelera vaciada.")
        }
    }

    fun importOrganizerPhotos(folderId: String?, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            imageOrganizerRepository.importPhotosToInternalFolder(folderId, uris)
                .onSuccess { count ->
                    if (count > 0) emitMessage("$count imágenes importadas.")
                }
                .onFailure { emitMessage("No se pudieron importar las imágenes.") }
        }
    }

    fun refreshOrganizerSafFolders() {
        viewModelScope.launch { imageOrganizerRepository.refreshSafFolders() }
    }

    fun deleteOrganizerFolder(folderId: String) {
        viewModelScope.launch { imageOrganizerRepository.deleteFolder(folderId) }
    }

    fun deleteOrganizerImages(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.deleteImages(itemIds)
            if (count > 0) {
                emitMessage(
                    if (count == 1) "1 imagen eliminada."
                    else "$count imágenes eliminadas."
                )
            }
        }
    }

    fun setOrganizerFolderCover(folderId: String, coverUriString: String?) {
        viewModelScope.launch { imageOrganizerRepository.setFolderCover(folderId, coverUriString) }
    }

    private val _isPinterestImporting = MutableStateFlow(false)
    val isPinterestImporting: StateFlow<Boolean> = _isPinterestImporting.asStateFlow()

    private val _pinterestImportProgress = MutableStateFlow<PinterestImportProgress?>(null)
    val pinterestImportProgress: StateFlow<PinterestImportProgress?> = _pinterestImportProgress.asStateFlow()

    fun importPinterestBoardToOrganizer(
        url: String,
        targetFolderId: String?,
        cacheDir: File,
        onComplete: (Boolean) -> Unit
    ) {
        if (_isPinterestImporting.value) return
        viewModelScope.launch {
            _isPinterestImporting.value = true
            _pinterestImportProgress.value = PinterestImportProgress(PinterestImportPhase.SCANNING)
            val tmpDir = File(cacheDir, "pin_${UUID.randomUUID().toString().replace("-", "").take(10)}")
            var succeeded = false
            try {
                val downloadRes = PinterestBoardImporter.fetchAndDownloadBoard(
                    rawUrl = url,
                    targetDir = tmpDir,
                    onProgress = { _pinterestImportProgress.value = it }
                )
                val download = downloadRes.getOrElse { err ->
                    emitMessage(formatPinterestError(err))
                    return@launch
                }
                _pinterestImportProgress.value = PinterestImportProgress(
                    phase = PinterestImportPhase.SAVING,
                    completed = download.downloadedFiles.size,
                    total = download.downloadedFiles.size
                )
                imageOrganizerRepository.importFilesToInternalFolder(
                    folderId = targetFolderId,
                    sourceFiles = download.downloadedFiles,
                    preferredFolderName = download.boardTitle ?: "Pinterest"
                ).onSuccess { count ->
                    succeeded = count > 0
                    if (count > 0) {
                        val titleSuffix = download.boardTitle?.let { " · $it" }.orEmpty()
                        emitMessage("$count imágenes importadas$titleSuffix.")
                    } else {
                        emitMessage("No se encontraron imágenes descargables en ese enlace de Pinterest.")
                    }
                }.onFailure {
                    emitMessage("No se pudieron importar las imágenes de Pinterest.")
                }
            } finally {
                withContext(Dispatchers.IO) { runCatching { tmpDir.deleteRecursively() } }
                _isPinterestImporting.value = false
                _pinterestImportProgress.value = null
                onComplete(succeeded)
            }
        }
    }

    fun importPinterestBoardToReferences(
        url: String,
        cacheDir: File,
        onComplete: (Boolean) -> Unit
    ) {
        if (_isPinterestImporting.value) return
        viewModelScope.launch {
            _isPinterestImporting.value = true
            _pinterestImportProgress.value = PinterestImportProgress(PinterestImportPhase.SCANNING)
            val tmpDir = File(cacheDir, "pin_${UUID.randomUUID().toString().replace("-", "").take(10)}")
            var succeeded = false
            try {
                val downloadRes = PinterestBoardImporter.fetchAndDownloadBoard(
                    rawUrl = url,
                    targetDir = tmpDir,
                    onProgress = { _pinterestImportProgress.value = it }
                )
                val download = downloadRes.getOrElse { err ->
                    emitMessage(formatPinterestError(err))
                    return@launch
                }
                _pinterestImportProgress.value = PinterestImportProgress(
                    phase = PinterestImportPhase.SAVING,
                    completed = download.downloadedFiles.size,
                    total = download.downloadedFiles.size
                )
                val paths = download.downloadedFiles.map { it.absolutePath }
                referenceRepository.importCardFiles(paths).onSuccess { count ->
                    succeeded = count > 0
                    if (count > 0) {
                        val titleSuffix = download.boardTitle?.let { " · $it" }.orEmpty()
                        emitMessage("$count referencias importadas$titleSuffix.")
                    } else {
                        emitMessage("No se encontraron imágenes descargables en ese enlace de Pinterest.")
                    }
                }.onFailure {
                    emitMessage("No se pudieron importar las imágenes de Pinterest.")
                }
            } finally {
                withContext(Dispatchers.IO) { runCatching { tmpDir.deleteRecursively() } }
                _isPinterestImporting.value = false
                _pinterestImportProgress.value = null
                onComplete(succeeded)
            }
        }
    }

    fun importPinterestBoardToBoard(
        url: String,
        cacheDir: File,
        centerX: Float? = null,
        centerY: Float? = null,
        onComplete: (Boolean) -> Unit
    ) {
        if (_isPinterestImporting.value) return
        viewModelScope.launch {
            _isPinterestImporting.value = true
            _pinterestImportProgress.value = PinterestImportProgress(PinterestImportPhase.SCANNING)
            val tmpDir = File(cacheDir, "pin_${UUID.randomUUID().toString().replace("-", "").take(10)}")
            var succeeded = false
            try {
                val downloadRes = PinterestBoardImporter.fetchAndDownloadBoard(
                    rawUrl = url,
                    targetDir = tmpDir,
                    onProgress = { _pinterestImportProgress.value = it }
                )
                val download = downloadRes.getOrElse { err ->
                    emitMessage(formatPinterestError(err))
                    return@launch
                }
                _pinterestImportProgress.value = PinterestImportProgress(
                    phase = PinterestImportPhase.SAVING,
                    completed = download.downloadedFiles.size,
                    total = download.downloadedFiles.size
                )
                val paths = download.downloadedFiles.map { it.absolutePath }
                boardRepository.importImageFiles(
                    paths = paths,
                    lockNewImages = false,
                    centerX = centerX,
                    centerY = centerY
                ).onSuccess { count ->
                    succeeded = count > 0
                    if (count > 0) {
                        val titleSuffix = download.boardTitle?.let { " · $it" }.orEmpty()
                        emitMessage("$count imágenes importadas al board$titleSuffix.")
                    } else {
                        emitMessage("No se encontraron imágenes descargables en ese enlace de Pinterest.")
                    }
                }.onFailure {
                    emitMessage("No se pudieron importar las imágenes de Pinterest.")
                }
            } finally {
                withContext(Dispatchers.IO) { runCatching { tmpDir.deleteRecursively() } }
                _isPinterestImporting.value = false
                _pinterestImportProgress.value = null
                onComplete(succeeded)
            }
        }
    }

    private fun formatPinterestError(error: Throwable): String {
        val reason = (error as? PinterestImportException)?.reason
        return when (reason) {
            PinterestFailureReason.INVALID_URL -> "Usa un enlace HTTPS válido de Pinterest."
            PinterestFailureReason.UNSAFE_HOST_OR_NETWORK -> "El enlace no pertenece a un servidor público de Pinterest."
            PinterestFailureReason.NO_IMAGES_FOUND -> "No se encontraron imágenes públicas en ese tablero."
            PinterestFailureReason.HTTP_ERROR, null -> "No se pudo abrir el tablero público de Pinterest."
        }
    }

    fun createOrganizerTag(
        name: String,
        colorHex: String?,
        parentTagName: String? = null,
        groupName: String? = null
    ) {
        viewModelScope.launch {
            imageOrganizerRepository.createTag(
                name = name,
                colorHex = colorHex,
                parentTagName = parentTagName,
                groupName = groupName
            )
        }
    }

    fun renameOrganizerTag(oldName: String, newName: String) {
        viewModelScope.launch { imageOrganizerRepository.renameTag(oldName, newName) }
    }

    fun setOrganizerTagParent(tagName: String, parentTagName: String?) {
        viewModelScope.launch { imageOrganizerRepository.setTagParent(tagName, parentTagName) }
    }

    fun setOrganizerTagGroup(tagName: String, groupName: String?) {
        viewModelScope.launch { imageOrganizerRepository.setTagGroup(tagName, groupName) }
    }

    fun renameOrganizerTagGroup(oldGroupName: String, newGroupName: String?) {
        viewModelScope.launch { imageOrganizerRepository.renameTagGroup(oldGroupName, newGroupName) }
    }

    fun deleteOrganizerTag(tagName: String) {
        viewModelScope.launch { imageOrganizerRepository.deleteTag(tagName) }
    }

    fun toggleOrganizerTagOnImages(itemIds: Set<String>, tagName: String) {
        viewModelScope.launch { imageOrganizerRepository.toggleTagOnImages(itemIds, tagName) }
    }

    // --- Character Mini Reference Libraries ---

    fun syncCharacterRefLibraries(characters: List<Pair<String, String>>) {
        viewModelScope.launch { imageOrganizerRepository.syncCharacterLibraries(characters) }
    }

    fun createCharacterRefTag(characterId: String, name: String, colorHex: String? = null) {
        viewModelScope.launch { imageOrganizerRepository.createCharacterRefTag(characterId, name, colorHex) }
    }

    fun deleteCharacterRefTag(characterId: String, tagId: String) {
        viewModelScope.launch { imageOrganizerRepository.deleteCharacterRefTag(characterId, tagId) }
    }

    fun addCharacterRefPhotos(
        characterId: String,
        uris: List<Uri>,
        characterNameHint: String = "",
        initialTagIds: List<String> = emptyList()
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            imageOrganizerRepository.addCharacterRefPhotos(characterId, uris, characterNameHint, initialTagIds)
                .onSuccess { count ->
                    if (count > 0) emitMessage("$count referencias añadidas.")
                }
        }
    }

    fun addCharacterRefFromOrganizerItems(
        characterId: String,
        sourceItems: List<OrganizedImageItem>,
        characterNameHint: String = "",
        initialTagIds: List<String> = emptyList()
    ) {
        if (sourceItems.isEmpty()) return
        viewModelScope.launch {
            val count = imageOrganizerRepository.addCharacterRefFromOrganizerItems(
                characterId,
                sourceItems,
                characterNameHint,
                initialTagIds
            )
            if (count > 0) emitMessage("$count referencias añadidas.")
        }
    }

    fun toggleCharacterRefTag(characterId: String, itemId: String, tagId: String) {
        viewModelScope.launch { imageOrganizerRepository.toggleCharacterRefTag(characterId, itemId, tagId) }
    }

    fun deleteCharacterRefItem(characterId: String, itemId: String) {
        viewModelScope.launch { imageOrganizerRepository.deleteCharacterRefItem(characterId, itemId) }
    }

    fun updateCharacterRefLibraryMeta(characterId: String, customAccentHex: String?, note: String) {
        viewModelScope.launch { imageOrganizerRepository.updateCharacterRefLibraryMeta(characterId, customAccentHex, note) }
    }

    fun reloadAllAfterBackupRestore(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            referenceRepository.reloadFromDisk()
            boardRepository.reloadFromDisk()
            textCardsRepository.reloadFromDisk()
            colorPalettesRepository.reloadFromDisk()
            sketchbookRepository.reloadFromDisk()
            imageOrganizerRepository.reloadFromDisk()
            commissionsRepository.reloadFromDisk()
            val snapshot = wheelLocksStore.load()
            _lockedWordsByWheel.value = snapshot.lockedWordsByWheel
            _autoLockAfterSpin.value = snapshot.autoLockAfterSpin
            onDone()
        }
    }

    fun upsertCommission(item: CommissionItem) {
        viewModelScope.launch { commissionsRepository.upsertCommission(item) }
    }

    fun moveCommissionStatus(id: String, nextStatus: CommissionStatus) {
        viewModelScope.launch { commissionsRepository.moveCommissionStatus(id, nextStatus) }
    }

    fun deleteCommission(id: String) {
        viewModelScope.launch { commissionsRepository.deleteCommission(id) }
    }

    fun updateStudioCommissionChecklist(next: List<CommissionChecklistItem>) {
        viewModelScope.launch { commissionsRepository.updateStudioChecklist(next) }
    }

    suspend fun importCommissionAttachments(uris: List<Uri>): List<CommissionAttachment> =
        commissionsRepository.importAttachmentUris(uris)

    fun sendOrganizerUrisToReferenceStack(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            val tempPaths = imageOrganizerRepository.exportUriItemsToTempFiles(uriStrings)
            if (tempPaths.isNotEmpty()) {
                referenceRepository.importCardFiles(tempPaths)
                    .onSuccess { count ->
                        if (count > 0) emitMessage("$count imágenes enviadas a Tarjetas.")
                    }
            }
        }
    }

    fun sendOrganizerUrisToBoard(uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            val tempPaths = imageOrganizerRepository.exportUriItemsToTempFiles(uriStrings)
            if (tempPaths.isNotEmpty()) {
                boardRepository.importImageFiles(tempPaths, lockNewImages = false)
                    .onSuccess { count ->
                        if (count > 0) emitMessage("$count imágenes enviadas al Board.")
                    }
            }
        }
    }

    fun sendOrganizerUrisToSketchbook(sketchbookId: String, uriStrings: List<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            val tempPaths = imageOrganizerRepository.exportUriItemsToTempFiles(uriStrings)
            if (tempPaths.isNotEmpty()) {
                sketchbookRepository.addPagesFromFiles(sketchbookId, tempPaths)
                    .onSuccess { count ->
                        if (count > 0) emitMessage("$count páginas añadidas al Sketchbook.")
                    }
            }
        }
    }

    private val boardViewportsMap = HashMap<String, BoardViewportState>()

    fun getBoardViewport(boardId: String): BoardViewportState? = boardViewportsMap[boardId]

    fun saveBoardViewport(boardId: String, panX: Float, panY: Float, zoom: Float) {
        boardViewportsMap[boardId] = BoardViewportState(panX = panX, panY = panY, zoom = zoom)
    }

    private val _sketchbookViewState = MutableStateFlow(SketchbookViewState())
    val sketchbookViewState: StateFlow<SketchbookViewState> = _sketchbookViewState.asStateFlow()

    private var savedBookZoomState: SketchbookViewState = SketchbookViewState()

    fun openSketchbook(bookId: String, isGridView: Boolean, initialSpreadIndex: Int? = null) {
        _sketchbookViewState.update { prev ->
            val nextSpreads = if (initialSpreadIndex != null) {
                prev.spreadIndexByBook + (bookId to initialSpreadIndex)
            } else {
                prev.spreadIndexByBook
            }
            prev.copy(
                openedBookId = bookId,
                isGridView = isGridView,
                spreadIndexByBook = nextSpreads
            )
        }
    }

    fun closeSketchbook() {
        _sketchbookViewState.update { it.copy(openedBookId = null, isGridView = false) }
    }

    fun setSketchbookGridView(isGridView: Boolean) {
        _sketchbookViewState.update { it.copy(isGridView = isGridView) }
    }

    fun setSketchbookShelfGridView(isGridView: Boolean) {
        _sketchbookViewState.update { it.copy(shelfIsGridView = isGridView) }
    }

    fun setSketchbookSpreadIndex(bookId: String, slotIndex: Int) {
        _sketchbookViewState.update { prev ->
            if (prev.spreadIndexByBook[bookId] == slotIndex) prev
            else prev.copy(spreadIndexByBook = prev.spreadIndexByBook + (bookId to slotIndex))
        }
    }

    fun getSketchbookZoom(bookId: String, slotIdx: Int): Triple<Float, Float, Float>? {
        val st = savedBookZoomState
        return if (st.zoomBookId == bookId && st.zoomSlotIdx == slotIdx) {
            Triple(st.bookZoom, st.bookPanX, st.bookPanY)
        } else {
            null
        }
    }

    fun saveSketchbookZoom(bookId: String, slotIdx: Int, zoom: Float, panX: Float, panY: Float) {
        savedBookZoomState = savedBookZoomState.copy(
            zoomBookId = bookId,
            zoomSlotIdx = slotIdx,
            bookZoom = zoom,
            bookPanX = panX,
            bookPanY = panY
        )
    }

    fun getSketchbookShelfScroll(): Pair<Int, Int> =
        savedBookZoomState.shelfScrollIndex to savedBookZoomState.shelfScrollOffset

    fun saveSketchbookShelfScroll(index: Int, offset: Int) {
        savedBookZoomState = savedBookZoomState.copy(
            shelfScrollIndex = index,
            shelfScrollOffset = offset
        )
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
        val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    }
}
