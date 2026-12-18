package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.WiggleApplication
import com.example.data.AppThemeMode
import com.example.data.BoardRepository
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettingsStore
import com.example.data.StudioStrings
import com.example.data.resolveUiFontFamily
import com.example.data.stringsForLanguage
import com.example.ui.components.LocalStudioIconPack
import com.example.ui.theme.WiggleTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Foreground overlay service that hosts a resizable, draggable, interactive
 * PureRef-style Board window floating above other apps (via SYSTEM_ALERT_WINDOW).
 * Shares the application-scoped [BoardRepository] and [StudioSettingsStore] so edits,
 * undo/redo, active board, theme, and language stay live-synced with the main app.
 */
class FloatingBoardService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var boardRepository: BoardRepository
    private lateinit var settingsStore: StudioSettingsStore

    private var mainView: ComposeView? = null
    private var mainParams: WindowManager.LayoutParams? = null

    private var unlockPillView: ComposeView? = null
    private var unlockPillParams: WindowManager.LayoutParams? = null

    private var expandedRect: FloatingWindowRect? = null
    private var bubblePos: Pair<Int, Int>? = null
    private var isKeyboardFocusable = false

    private val isMinimizedState = mutableStateOf(false)
    private val isTouchLockedState = mutableStateOf(false)
    private val hideChromeState = mutableStateOf(false)
    private val windowOpacityState = mutableFloatStateOf(FloatingBoardGeometry.DEFAULT_OPACITY)
    private val cardsLockedState = mutableStateOf(false)
    private val globalGrayscaleState = mutableStateOf(false)
    private val savedViewports = mutableMapOf<String, Triple<Float, Float, Float>>()

    private fun windowBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP * density).roundToInt()

    private fun bubbleBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.BUBBLE_SHADOW_PAD_DP * density).roundToInt()

    private fun unlockPillBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.UNLOCK_PILL_SHADOW_PAD_DP * density).roundToInt()

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        boardRepository = WiggleApplication.sharedBoardRepository(this)
        settingsStore = WiggleApplication.sharedSettingsStore(this)

        serviceScope.launch { boardRepository.loadIfNeeded() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_EXPAND -> {
                if (mainView != null) {
                    hideChromeState.value = false
                    setTouchLocked(false)
                    setMinimized(false)
                }
                return START_STICKY
            }
            ACTION_UNLOCK_TOUCH -> {
                if (mainView != null) {
                    setTouchLocked(false)
                }
                return START_STICKY
            }
        }

        if (!canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val startedForeground = runCatching {
            ensureNotificationChannel()
            val notif = buildNotification(currentStrings())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
            true
        }.getOrDefault(false)

        if (!startedForeground) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (mainView == null) {
            cardsLockedState.value = false
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            val attached = runCatching { attachMainOverlay(); true }.getOrDefault(false)
            if (!attached) {
                stopSelf()
                return START_NOT_STICKY
            }
        } else {
            setTouchLocked(false)
            setMinimized(false)
        }

        _isRunning.value = true
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val winBleed = windowBleedPx(density)
        val safeTop = safeTopInsetPx(density)
        expandedRect = expandedRect?.let {
            FloatingBoardGeometry.clampWindowRect(
                rect = it,
                screenWidthPx = sw,
                screenHeightPx = sh,
                density = density,
                edgeBleedPx = winBleed,
                minTopPx = safeTop
            )
        }
        val params = mainParams ?: return
        val view = mainView ?: return
        if (isMinimizedState.value) {
            val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
            val (bx, by) = FloatingBoardGeometry.clampPointForBox(
                x = params.x,
                y = params.y,
                boxWidthPx = bubblePx,
                boxHeightPx = bubblePx,
                screenWidthPx = sw,
                screenHeightPx = sh,
                edgeBleedPx = bubbleBleedPx(density),
                minTopPx = safeTop
            )
            params.x = bx
            params.y = by
            params.width = bubblePx
            params.height = bubblePx
            bubblePos = bx to by
        } else {
            val rect = expandedRect ?: FloatingBoardGeometry.defaultWindowRect(sw, sh, density, minTopPx = safeTop)
            params.x = rect.x
            params.y = rect.y
            params.width = rect.width
            params.height = rect.height
        }
        runCatching { windowManager.updateViewLayout(view, params) }

        val pillParams = unlockPillParams
        val pillView = unlockPillView
        if (pillParams != null && pillView != null) {
            val pillPx = (FloatingBoardGeometry.UNLOCK_PILL_SIZE_DP * density).roundToInt()
            val (px, py) = FloatingBoardGeometry.clampPointForBox(
                x = pillParams.x,
                y = pillParams.y,
                boxWidthPx = pillPx,
                boxHeightPx = pillPx,
                screenWidthPx = sw,
                screenHeightPx = sh,
                edgeBleedPx = unlockPillBleedPx(density),
                minTopPx = safeTop
            )
            pillParams.x = px
            pillParams.y = py
            runCatching { windowManager.updateViewLayout(pillView, pillParams) }
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        detachUnlockPill()
        mainView?.let { v ->
            runCatching { windowManager.removeViewImmediate(v) }
        }
        mainView = null
        mainParams = null
        serviceScope.cancel()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun displayBoundsPx(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = windowManager.currentWindowMetrics.bounds
            b.width().coerceAtLeast(240) to b.height().coerceAtLeast(240)
        } else {
            val dm = resources.displayMetrics
            dm.widthPixels.coerceAtLeast(240) to dm.heightPixels.coerceAtLeast(240)
        }
    }

    private fun safeTopInsetPx(density: Float = resources.displayMetrics.density): Int {
        var topInset = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = runCatching {
                windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                    android.view.WindowInsets.Type.statusBars() or
                        android.view.WindowInsets.Type.displayCutout()
                )
            }.getOrNull()
            if (insets != null) {
                topInset = maxOf(insets.top, 0)
            }
        }
        if (topInset <= 0) {
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) {
                topInset = runCatching { resources.getDimensionPixelSize(resId) }.getOrDefault(0)
            }
        }
        val minFloor = (28f * density).roundToInt()
        return maxOf(topInset, minFloor)
    }

    private fun computeMainFlags(): Int {
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        if (isTouchLockedState.value) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            // Android 12+ blocks pass-through touches above 0.80f opacity anyway and some OEMs
            // visually dim FLAG_NOT_TOUCHABLE overlay windows. At > 80% opacity (default 100%),
            // keep the overlay fully opaque and absorb accidental board touches in Compose;
            // at <= 80% opacity, allow true click-through tracing over apps underneath.
            if (windowOpacityState.floatValue <= 0.80f) {
                flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
        } else if (!isKeyboardFocusable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        return flags
    }

    private fun attachMainOverlay() {
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val safeTop = safeTopInsetPx(density)
        val initial = expandedRect?.let {
            FloatingBoardGeometry.clampWindowRect(
                rect = it,
                screenWidthPx = sw,
                screenHeightPx = sh,
                density = density,
                edgeBleedPx = windowBleedPx(density),
                minTopPx = safeTop
            )
        } ?: FloatingBoardGeometry.defaultWindowRect(sw, sh, density, minTopPx = safeTop)
        expandedRect = initial

        val params = WindowManager.LayoutParams(
            initial.width,
            initial.height,
            overlayWindowType(),
            computeMainFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initial.x
            y = initial.y
            alpha = windowOpacityState.floatValue.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
            windowAnimations = 0
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val themedContext = ContextThemeWrapper(this, R.style.Theme_MyApplication)
        val composeView = ComposeView(themedContext).apply {
            setViewTreeLifecycleOwner(this@FloatingBoardService)
            setViewTreeViewModelStoreOwner(this@FloatingBoardService)
            setViewTreeSavedStateRegistryOwner(this@FloatingBoardService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by settingsStore.settings.collectAsState()
                val boards by boardRepository.boards.collectAsState(initial = emptyList())
                val activeBoardId by boardRepository.activeBoardId.collectAsState(
                    initial = "board_default"
                )
                val canUndo by boardRepository.canUndo.collectAsState()
                val canRedo by boardRepository.canRedo.collectAsState()
                val isSystemDark = isSystemInDarkTheme()
                val config = LocalConfiguration.current
                val systemLocale = if (!config.locales.isEmpty) {
                    config.locales[0] ?: Locale.getDefault()
                } else {
                    Locale.getDefault()
                }
                val resolvedLanguage = remember(settings.followSystemLanguage, settings.language, systemLocale) {
                    settings.effectiveLanguage(systemLocale)
                }
                val strings = remember(resolvedLanguage) { stringsForLanguage(resolvedLanguage) }
                val liveAdaptivePalette by WiggleApplication.liveAdaptivePalette.collectAsState()
                val liveImportedFonts by WiggleApplication.liveImportedFonts.collectAsState()
                val activeGlobalTheme = settings.globalCustomTheme?.takeIf {
                    settings.themeMode == AppThemeMode.CUSTOM_SAVED
                }
                val primaryFont = remember(settings.primaryFontKey, activeGlobalTheme?.primaryFontKey, liveImportedFonts, resolvedLanguage) {
                    val key = activeGlobalTheme?.primaryFontKey?.takeIf { it.isNotBlank() } ?: settings.primaryFontKey
                    resolveUiFontFamily(key, liveImportedFonts, resolvedLanguage)
                }
                val secondaryFont = remember(settings.secondaryFontKey, activeGlobalTheme?.secondaryFontKey, liveImportedFonts, resolvedLanguage) {
                    val key = activeGlobalTheme?.secondaryFontKey?.takeIf { it.isNotBlank() } ?: settings.secondaryFontKey
                    resolveUiFontFamily(key, liveImportedFonts, resolvedLanguage)
                }

                LaunchedEffect(Unit) {
                    boardRepository.loadIfNeeded()
                }
                LaunchedEffect(settings.keepScreenOn) {
                    keepScreenOn = settings.keepScreenOn
                }

                CompositionLocalProvider(
                    LocalStudioStrings provides strings,
                    LocalStudioIconPack provides settings.iconPack
                ) {
                    WiggleTheme(
                        themeMode = settings.themeMode,
                        primaryFontFamily = primaryFont,
                        secondaryFontFamily = secondaryFont,
                        adaptivePalette = liveAdaptivePalette,
                        savedAdaptivePalette = settings.savedAdaptivePalette,
                        globalCustomTheme = activeGlobalTheme,
                        systemInDarkTheme = isSystemDark
                    ) {
                        val minimized = isMinimizedState.value
                        val touchLocked = isTouchLockedState.value
                        val hideChrome = hideChromeState.value
                        val opacity = windowOpacityState.floatValue
                        if (minimized) {
                            FloatingBoardBubbleContent(
                                onGetStartPos = {
                                    val p = mainParams
                                    (p?.x ?: 0) to (p?.y ?: 0)
                                },
                                onMoveTo = { nx, ny -> moveBubbleTo(nx, ny) },
                                onExpand = { setMinimized(false) }
                            )
                        } else {
                            FloatingBoardWindowRoot(
                                boards = boards,
                                activeBoardId = activeBoardId,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                settings = settings,
                                repository = boardRepository,
                                opacity = opacity,
                                onOpacityChange = { setWindowOpacity(it) },
                                cardsLocked = cardsLockedState.value,
                                onCardsLockedChange = { cardsLockedState.value = it },
                                globalGrayscale = globalGrayscaleState.value,
                                onGlobalGrayscaleChange = { globalGrayscaleState.value = it },
                                hideChrome = hideChrome,
                                onToggleHideChrome = { hideChromeState.value = !hideChromeState.value },
                                onAddImages = { cx, cy ->
                                    OverlayImagePickerActivity.launch(this@FloatingBoardService, cx, cy)
                                },
                                getSavedViewport = { boardId -> savedViewports[boardId] },
                                onSaveViewport = { boardId, px, py, zm ->
                                    savedViewports[boardId] = Triple(px, py, zm)
                                },
                                isTouchLocked = touchLocked,
                                onEnableTouchLock = { setTouchLocked(true) },
                                onSetKeyboardFocusable = { setKeyboardFocusable(it) },
                                onGetWindowRect = { currentExpandedRect() },
                                onMoveWindowTo = { nx, ny -> moveWindowTo(nx, ny) },
                                onResizeWindowFromBottomEnd = { start, dx, dy -> resizeWindowFromBottomEnd(start, dx, dy) },
                                onMinimize = { setMinimized(true) },
                                onOpenFullApp = { openMainAppOnBoard() },
                                onClose = { stopSelf() }
                            )
                        }
                    }
                }
            }
        }

        mainParams = params
        mainView = composeView
        windowManager.addView(composeView, params)
    }

    private fun currentExpandedRect(): FloatingWindowRect {
        val p = mainParams
        if (p != null && !isMinimizedState.value) {
            return FloatingWindowRect(p.x, p.y, p.width, p.height)
        }
        return expandedRect ?: run {
            val (sw, sh) = displayBoundsPx()
            val density = resources.displayMetrics.density
            FloatingBoardGeometry.defaultWindowRect(sw, sh, density, minTopPx = safeTopInsetPx(density))
        }
    }

    private fun moveWindowTo(newX: Int, newY: Int) {
        val view = mainView ?: return
        val params = mainParams ?: return
        if (isMinimizedState.value) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val clamped = FloatingBoardGeometry.clampWindowRect(
            rect = FloatingWindowRect(newX, newY, params.width, params.height),
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        params.x = clamped.x
        params.y = clamped.y
        expandedRect = clamped
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun resizeWindowFromBottomEnd(startRect: FloatingWindowRect, deltaRawX: Float, deltaRawY: Float) {
        val view = mainView ?: return
        val params = mainParams ?: return
        if (isMinimizedState.value) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val resized = FloatingBoardGeometry.resizeFromBottomEnd(
            startRect = startRect,
            deltaRawX = deltaRawX,
            deltaRawY = deltaRawY,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        params.x = resized.x
        params.y = resized.y
        params.width = resized.width
        params.height = resized.height
        expandedRect = resized
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun moveBubbleTo(newX: Int, newY: Int) {
        val view = mainView ?: return
        val params = mainParams ?: return
        if (!isMinimizedState.value) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val (cx, cy) = FloatingBoardGeometry.clampPointForBox(
            x = newX,
            y = newY,
            boxWidthPx = params.width,
            boxHeightPx = params.height,
            screenWidthPx = sw,
            screenHeightPx = sh,
            edgeBleedPx = bubbleBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        params.x = cx
        params.y = cy
        bubblePos = cx to cy
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun setMinimized(minimized: Boolean) {
        if (isMinimizedState.value == minimized) return
        val view = mainView ?: return
        val params = mainParams ?: return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val safeTop = safeTopInsetPx(density)
        isKeyboardFocusable = false
        if (minimized) {
            if (isTouchLockedState.value) {
                isTouchLockedState.value = false
                detachUnlockPill()
            }
            expandedRect = FloatingWindowRect(params.x, params.y, params.width, params.height)
            val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
            val savedBubble = bubblePos ?: run {
                val bx = params.x + params.width - bubblePx
                val by = params.y
                bx to by
            }
            val (cx, cy) = FloatingBoardGeometry.clampPointForBox(
                x = savedBubble.first,
                y = savedBubble.second,
                boxWidthPx = bubblePx,
                boxHeightPx = bubblePx,
                screenWidthPx = sw,
                screenHeightPx = sh,
                edgeBleedPx = bubbleBleedPx(density),
                minTopPx = safeTop
            )
            bubblePos = cx to cy
            isMinimizedState.value = true
            params.width = bubblePx
            params.height = bubblePx
            params.x = cx
            params.y = cy
            params.alpha = 1f
            params.flags = computeMainFlags()
        } else {
            val restored = FloatingBoardGeometry.clampWindowRect(
                rect = expandedRect ?: FloatingBoardGeometry.defaultWindowRect(sw, sh, density, minTopPx = safeTop),
                screenWidthPx = sw,
                screenHeightPx = sh,
                density = density,
                edgeBleedPx = windowBleedPx(density),
                minTopPx = safeTop
            )
            expandedRect = restored
            isMinimizedState.value = false
            params.width = restored.width
            params.height = restored.height
            params.x = restored.x
            params.y = restored.y
            params.alpha = windowOpacityState.floatValue.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
            params.flags = computeMainFlags()
        }
        view.alpha = 1f
        runCatching { windowManager.updateViewLayout(view, params) }
        view.invalidate()
        refreshNotification()
    }

    private fun setWindowOpacity(newOpacity: Float) {
        val clamped = newOpacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
        windowOpacityState.floatValue = clamped
        val view = mainView ?: return
        val params = mainParams ?: return
        if (!isMinimizedState.value) {
            params.alpha = clamped
            params.flags = computeMainFlags()
            view.alpha = 1f
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun setTouchLocked(locked: Boolean) {
        if (isTouchLockedState.value == locked) return
        val view = mainView ?: return
        val params = mainParams ?: return
        isKeyboardFocusable = false
        isTouchLockedState.value = locked
        params.flags = computeMainFlags()
        params.alpha = if (isMinimizedState.value) {
            1f
        } else {
            windowOpacityState.floatValue.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
        }
        view.alpha = 1f
        runCatching { windowManager.updateViewLayout(view, params) }
        view.invalidate()
        if (locked) {
            attachUnlockPill()
        } else {
            detachUnlockPill()
        }
        refreshNotification()
    }

    private fun setKeyboardFocusable(focusable: Boolean) {
        if (isKeyboardFocusable == focusable) return
        val view = mainView ?: return
        val params = mainParams ?: return
        isKeyboardFocusable = focusable
        params.flags = computeMainFlags()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun attachUnlockPill() {
        if (unlockPillView != null) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val pillPx = (FloatingBoardGeometry.UNLOCK_PILL_SIZE_DP * density).roundToInt()
        val rect = currentExpandedRect()
        val pillBleed = unlockPillBleedPx(density)
        val safeTop = safeTopInsetPx(density)
        val (px, py) = FloatingBoardGeometry.defaultUnlockPillPosition(
            boardRect = rect,
            pillSizePx = pillPx,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = pillBleed,
            minTopPx = safeTop
        )
        val params = WindowManager.LayoutParams(
            pillPx,
            pillPx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = px
            y = py
            alpha = 1f
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val themedContext = ContextThemeWrapper(this, R.style.Theme_MyApplication)
        val view = ComposeView(themedContext).apply {
            setViewTreeLifecycleOwner(this@FloatingBoardService)
            setViewTreeViewModelStoreOwner(this@FloatingBoardService)
            setViewTreeSavedStateRegistryOwner(this@FloatingBoardService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by settingsStore.settings.collectAsState()
                val liveAdaptivePalette by WiggleApplication.liveAdaptivePalette.collectAsState()
                val isSystemDark = isSystemInDarkTheme()
                val strings = remember(settings.followSystemLanguage, settings.language) {
                    stringsForLanguage(settings.effectiveLanguage(Locale.getDefault()))
                }
                CompositionLocalProvider(
                    LocalStudioStrings provides strings,
                    LocalStudioIconPack provides settings.iconPack
                ) {
                    WiggleTheme(
                        themeMode = settings.themeMode,
                        adaptivePalette = liveAdaptivePalette,
                        savedAdaptivePalette = settings.savedAdaptivePalette,
                        globalCustomTheme = settings.globalCustomTheme?.takeIf {
                            settings.themeMode == AppThemeMode.CUSTOM_SAVED
                        },
                        systemInDarkTheme = isSystemDark
                    ) {
                        FloatingBoardUnlockPillContent(
                            onGetStartPos = {
                                val p = unlockPillParams
                                (p?.x ?: 0) to (p?.y ?: 0)
                            },
                            onMoveTo = { nx, ny ->
                                val pv = unlockPillView ?: return@FloatingBoardUnlockPillContent
                                val pp = unlockPillParams ?: return@FloatingBoardUnlockPillContent
                                val (cw, ch) = displayBoundsPx()
                                val pillDensity = resources.displayMetrics.density
                                val (cx, cy) = FloatingBoardGeometry.clampPointForBox(
                                    x = nx,
                                    y = ny,
                                    boxWidthPx = pp.width,
                                    boxHeightPx = pp.height,
                                    screenWidthPx = cw,
                                    screenHeightPx = ch,
                                    edgeBleedPx = unlockPillBleedPx(pillDensity),
                                    minTopPx = safeTopInsetPx(pillDensity)
                                )
                                pp.x = cx
                                pp.y = cy
                                runCatching { windowManager.updateViewLayout(pv, pp) }
                            },
                            onUnlock = { setTouchLocked(false) }
                        )
                    }
                }
            }
        }
        unlockPillParams = params
        unlockPillView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun detachUnlockPill() {
        unlockPillView?.let { v ->
            runCatching { windowManager.removeViewImmediate(v) }
        }
        unlockPillView = null
        unlockPillParams = null
    }

    private fun openMainAppOnBoard() {
        WiggleApplication.requestOpenBoardTab()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(EXTRA_OPEN_BOARD_TAB, true)
        }
        runCatching { startActivity(intent) }
        stopSelf()
    }

    private fun currentStrings(): StudioStrings {
        val settings = settingsStore.settings.value
        return stringsForLanguage(settings.effectiveLanguage(Locale.getDefault()))
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    currentStrings().boardFloatingNotifTitle,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = currentStrings().boardFloatingNotifBody
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun refreshNotification() {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(NOTIFICATION_ID, buildNotification(currentStrings()))
        }
    }

    private fun buildNotification(strings: StudioStrings): Notification {
        val immutableFlag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(EXTRA_OPEN_BOARD_TAB, true)
        }
        val openAppPending = PendingIntent.getActivity(this, 1, openAppIntent, immutableFlag)

        val stopPending = PendingIntent.getService(
            this,
            2,
            Intent(this, FloatingBoardService::class.java).apply { action = ACTION_STOP },
            immutableFlag
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_floating_board_notif)
            .setContentTitle(strings.boardFloatingNotifTitle)
            .setContentText(strings.boardFloatingNotifBody)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppPending)

        if (isTouchLockedState.value) {
            val unlockPending = PendingIntent.getService(
                this,
                3,
                Intent(this, FloatingBoardService::class.java).apply { action = ACTION_UNLOCK_TOUCH },
                immutableFlag
            )
            builder.addAction(0, strings.boardFloatingNotifUnlockBtn, unlockPending)
        } else if (isMinimizedState.value) {
            val expandPending = PendingIntent.getService(
                this,
                4,
                Intent(this, FloatingBoardService::class.java).apply { action = ACTION_EXPAND },
                immutableFlag
            )
            builder.addAction(0, strings.boardFloatingNotifShowBtn, expandPending)
        }

        builder.addAction(0, strings.closeBtn, stopPending)
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "wiggle_floating_board"
        private const val NOTIFICATION_ID = 4107
        private const val ACTION_START = "com.example.overlay.ACTION_START_FLOATING_BOARD"
        private const val ACTION_STOP = "com.example.overlay.ACTION_STOP_FLOATING_BOARD"
        private const val ACTION_EXPAND = "com.example.overlay.ACTION_EXPAND_FLOATING_BOARD"
        private const val ACTION_UNLOCK_TOUCH = "com.example.overlay.ACTION_UNLOCK_FLOATING_BOARD"
        const val EXTRA_OPEN_BOARD_TAB = "extra_open_board_tab"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun canDrawOverlays(context: Context): Boolean =
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

        fun createOverlayPermissionIntent(context: Context): Intent =
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )

        fun start(context: Context): Boolean {
            if (!canDrawOverlays(context)) return false
            val intent = Intent(context.applicationContext, FloatingBoardService::class.java).apply {
                action = ACTION_START
            }
            return runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context.applicationContext, FloatingBoardService::class.java).apply {
                    action = ACTION_STOP
                }
                context.applicationContext.stopService(intent)
            }
            _isRunning.value = false
        }
    }
}
