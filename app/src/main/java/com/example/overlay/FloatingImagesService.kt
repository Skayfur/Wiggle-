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
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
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
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettingsStore
import com.example.data.StudioStrings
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
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@Immutable
data class FloatingImageWindowState(
    val id: String,
    val filePath: String,
    val aspectRatio: Float,
    val rect: FloatingWindowRect,
    val opacity: Float = FloatingBoardGeometry.DEFAULT_OPACITY,
    val rotationDeg: Float = 0f,
    val isMirrored: Boolean = false,
    val isGrayscale: Boolean = false,
    val isTouchLocked: Boolean = false,
    val isMinimized: Boolean = false
)

/**
 * Foreground overlay service hosting any number of independent resizable floating image windows
 * outside the Board overlay, reusing Wiggle's overlay geometry, touch-lock, and safe-top-inset guarantees.
 */
class FloatingImagesService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var settingsStore: StudioSettingsStore

    private data class HostedWindow(
        val id: String,
        val cacheOwned: Boolean,
        val stateHolder: androidx.compose.runtime.MutableState<FloatingImageWindowState>,
        val view: ComposeView,
        val params: WindowManager.LayoutParams,
        var expandedRect: FloatingWindowRect = stateHolder.value.rect,
        var bubblePos: Pair<Int, Int>? = null,
        var unlockPillView: ComposeView? = null,
        var unlockPillParams: WindowManager.LayoutParams? = null
    )

    private val hostedWindows = linkedMapOf<String, HostedWindow>()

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
        settingsStore = WiggleApplication.sharedSettingsStore(this)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALL -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_CLOSE_ONE -> {
                val id = intent.getStringExtra(EXTRA_WINDOW_ID)
                if (!id.isNullOrBlank()) {
                    removeHostedWindow(id)
                }
                if (hostedWindows.isEmpty()) stopSelf() else refreshNotification()
                return START_STICKY
            }
            ACTION_UNLOCK_ALL -> {
                hostedWindows.values.forEach { hw ->
                    if (hw.stateHolder.value.isTouchLocked) {
                        setWindowTouchLocked(hw, false)
                    }
                }
                syncPublishedWindows()
                refreshNotification()
                return START_STICKY
            }
        }

        if (!FloatingBoardService.canDrawOverlays(this)) {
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

        val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableArrayListExtra(EXTRA_URIS, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableArrayListExtra<Uri>(EXTRA_URIS)
        }.orEmpty()
        val paths = intent?.getStringArrayListExtra(EXTRA_PATHS).orEmpty()
        val mirrorFlag = intent?.getBooleanExtra(EXTRA_INIT_MIRROR, false) ?: false
        val grayscaleFlag = intent?.getBooleanExtra(EXTRA_INIT_GRAYSCALE, false) ?: false
        val initRatio = intent?.getFloatExtra(EXTRA_INIT_ASPECT, -1f) ?: -1f
        val initRotation = intent?.getFloatExtra(EXTRA_INIT_ROTATION, 0f) ?: 0f

        serviceScope.launch {
            if (uris.isNotEmpty()) {
                val copied = copyUrisToFloatingCache(uris)
                copied.forEach { file ->
                    attachFloatingImage(
                        filePath = file.absolutePath,
                        cacheOwned = true,
                        presetAspectRatio = null,
                        initRotationDeg = 0f,
                        initMirrored = false,
                        initGrayscale = false
                    )
                }
            }
            if (paths.isNotEmpty()) {
                paths.forEach { path ->
                    val f = File(path)
                    if (f.exists() && f.isFile) {
                        attachFloatingImage(
                            filePath = f.absolutePath,
                            cacheOwned = false,
                            presetAspectRatio = initRatio.takeIf { it > 0.05f },
                            initRotationDeg = initRotation,
                            initMirrored = mirrorFlag,
                            initGrayscale = grayscaleFlag
                        )
                    }
                }
            }
            if (hostedWindows.isEmpty()) {
                stopSelf()
            } else {
                refreshNotification()
            }
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val bleed = windowBleedPx(density)
        val safeTop = safeTopInsetPx(density)
        hostedWindows.values.forEach { hw ->
            val current = hw.stateHolder.value
            val clampedExpanded = FloatingBoardGeometry.clampFloatingImageRect(
                rect = hw.expandedRect,
                screenWidthPx = sw,
                screenHeightPx = sh,
                density = density,
                edgeBleedPx = bleed,
                minTopPx = safeTop
            )
            hw.expandedRect = clampedExpanded
            if (current.isMinimized) {
                val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
                val (bx, by) = FloatingBoardGeometry.clampPointForBox(
                    x = hw.params.x,
                    y = hw.params.y,
                    boxWidthPx = bubblePx,
                    boxHeightPx = bubblePx,
                    screenWidthPx = sw,
                    screenHeightPx = sh,
                    edgeBleedPx = bubbleBleedPx(density),
                    minTopPx = safeTop
                )
                hw.bubblePos = bx to by
                hw.params.x = bx
                hw.params.y = by
                hw.params.width = bubblePx
                hw.params.height = bubblePx
                hw.stateHolder.value = current.copy(rect = clampedExpanded)
            } else {
                hw.stateHolder.value = current.copy(rect = clampedExpanded)
                hw.params.x = clampedExpanded.x
                hw.params.y = clampedExpanded.y
                hw.params.width = clampedExpanded.width
                hw.params.height = clampedExpanded.height
            }
            runCatching { windowManager.updateViewLayout(hw.view, hw.params) }

            val pv = hw.unlockPillView
            val pp = hw.unlockPillParams
            if (pv != null && pp != null) {
                val pillPx = (FloatingBoardGeometry.UNLOCK_PILL_SIZE_DP * density).roundToInt()
                val (px, py) = FloatingBoardGeometry.clampPointForBox(
                    x = pp.x,
                    y = pp.y,
                    boxWidthPx = pillPx,
                    boxHeightPx = pillPx,
                    screenWidthPx = sw,
                    screenHeightPx = sh,
                    edgeBleedPx = unlockPillBleedPx(density),
                    minTopPx = safeTop
                )
                pp.x = px
                pp.y = py
                runCatching { windowManager.updateViewLayout(pv, pp) }
            }
        }
        syncPublishedWindows()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        val ids = hostedWindows.keys.toList()
        ids.forEach { removeHostedWindow(it) }
        _activeWindows.value = emptyList()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun attachFloatingImage(
        filePath: String,
        cacheOwned: Boolean,
        presetAspectRatio: Float?,
        initRotationDeg: Float,
        initMirrored: Boolean,
        initGrayscale: Boolean
    ) {
        val id = UUID.randomUUID().toString()
        val aspect = presetAspectRatio ?: decodeAspectRatio(filePath)
        val normalizedRotation = FloatingBoardGeometry.normalizeRightAngleDeg(initRotationDeg)
        val effectiveAspect = FloatingBoardGeometry.effectiveImageAspectRatio(aspect, normalizedRotation)
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val initialRect = FloatingBoardGeometry.defaultFloatingImageRect(
            indexOffset = hostedWindows.size,
            aspectRatio = effectiveAspect,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        val stateHolder = mutableStateOf(
            FloatingImageWindowState(
                id = id,
                filePath = filePath,
                aspectRatio = aspect,
                rect = initialRect,
                opacity = FloatingBoardGeometry.DEFAULT_OPACITY,
                rotationDeg = normalizedRotation,
                isMirrored = initMirrored,
                isGrayscale = initGrayscale,
                isTouchLocked = false
            )
        )
        val params = WindowManager.LayoutParams(
            initialRect.width,
            initialRect.height,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialRect.x
            y = initialRect.y
            alpha = 1f
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val themedContext = ContextThemeWrapper(this, R.style.Theme_MyApplication)
        val composeView = ComposeView(themedContext).apply {
            setViewTreeLifecycleOwner(this@FloatingImagesService)
            setViewTreeViewModelStoreOwner(this@FloatingImagesService)
            setViewTreeSavedStateRegistryOwner(this@FloatingImagesService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(this@FloatingImagesService))
            setContent {
                val settings by settingsStore.settings.collectAsState()
                val liveAdaptivePalette by WiggleApplication.liveAdaptivePalette.collectAsState()
                val isSystemDark = isSystemInDarkTheme()
                val strings = remember(settings.followSystemLanguage, settings.language) {
                    stringsForLanguage(settings.effectiveLanguage(Locale.getDefault()))
                }
                androidx.compose.runtime.LaunchedEffect(settings.keepScreenOn) {
                    keepScreenOn = settings.keepScreenOn
                }
                val itemState by stateHolder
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
                        FloatingImageWindowContent(
                            state = itemState,
                            onGetStartRect = { stateHolder.value.rect },
                            onGetBubblePos = {
                                val p = hostedWindows[id]?.params
                                (p?.x ?: 0) to (p?.y ?: 0)
                            },
                            onMoveTo = { nx, ny ->
                                hostedWindows[id]?.let { hw -> moveWindow(hw, nx, ny) }
                            },
                            onMoveBubbleTo = { nx, ny ->
                                hostedWindows[id]?.let { hw -> moveBubble(hw, nx, ny) }
                            },
                            onResizeBy = { startRect, dx, dy ->
                                hostedWindows[id]?.let { hw -> resizeWindow(hw, startRect, dx, dy) }
                            },
                            onRotate90 = {
                                hostedWindows[id]?.let { hw -> rotateWindow90(hw) }
                            },
                            onToggleMirror = {
                                stateHolder.value = stateHolder.value.copy(isMirrored = !stateHolder.value.isMirrored)
                                syncPublishedWindows()
                            },
                            onToggleGrayscale = {
                                stateHolder.value = stateHolder.value.copy(isGrayscale = !stateHolder.value.isGrayscale)
                                syncPublishedWindows()
                            },
                            onOpacityChange = { nextOpacity ->
                                hostedWindows[id]?.let { hw -> setWindowOpacity(hw, nextOpacity) }
                            },
                            onToggleMinimized = {
                                hostedWindows[id]?.let { hw ->
                                    setWindowMinimized(hw, !hw.stateHolder.value.isMinimized)
                                    syncPublishedWindows()
                                }
                            },
                            onToggleTouchLock = {
                                hostedWindows[id]?.let { hw ->
                                    setWindowTouchLocked(hw, !hw.stateHolder.value.isTouchLocked)
                                    syncPublishedWindows()
                                    refreshNotification()
                                }
                            },
                            onClose = {
                                removeHostedWindow(id)
                                if (hostedWindows.isEmpty()) stopSelf() else refreshNotification()
                            },
                            onBringToFront = {
                                val target = hostedWindows[id]
                                if (target != null && hostedWindows.keys.lastOrNull() != id) {
                                    mainHandler.post {
                                        if (hostedWindows[id] === target && target.view.isAttachedToWindow) {
                                            bringWindowToFront(target)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        val hosted = HostedWindow(
            id = id,
            cacheOwned = cacheOwned,
            stateHolder = stateHolder,
            view = composeView,
            params = params,
            expandedRect = initialRect
        )
        hostedWindows[id] = hosted
        runCatching { windowManager.addView(composeView, params) }
            .onFailure {
                hostedWindows.remove(id)
            }
        syncPublishedWindows()
    }

    private fun moveWindow(hw: HostedWindow, rawX: Int, rawY: Int) {
        if (hw.stateHolder.value.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val current = hw.stateHolder.value
        val clamped = FloatingBoardGeometry.clampFloatingImageRect(
            rect = current.rect.copy(x = rawX, y = rawY),
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        hw.expandedRect = clamped
        hw.stateHolder.value = current.copy(rect = clamped)
        hw.params.x = clamped.x
        hw.params.y = clamped.y
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
    }

    private fun moveBubble(hw: HostedWindow, rawX: Int, rawY: Int) {
        if (!hw.stateHolder.value.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val (bx, by) = FloatingBoardGeometry.clampPointForBox(
            x = rawX,
            y = rawY,
            boxWidthPx = hw.params.width,
            boxHeightPx = hw.params.height,
            screenWidthPx = sw,
            screenHeightPx = sh,
            edgeBleedPx = bubbleBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        hw.bubblePos = bx to by
        hw.params.x = bx
        hw.params.y = by
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
    }

    private fun resizeWindow(hw: HostedWindow, startRect: FloatingWindowRect, dx: Float, dy: Float) {
        if (hw.stateHolder.value.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val current = hw.stateHolder.value
        val effectiveAspect = FloatingBoardGeometry.effectiveImageAspectRatio(
            aspectRatio = current.aspectRatio,
            rotationDeg = current.rotationDeg
        )
        val resized = FloatingBoardGeometry.resizeFloatingImageFromCorner(
            startRect = startRect,
            deltaRawX = dx,
            deltaRawY = dy,
            aspectRatio = effectiveAspect,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        hw.expandedRect = resized
        hw.stateHolder.value = current.copy(rect = resized)
        hw.params.x = resized.x
        hw.params.y = resized.y
        hw.params.width = resized.width
        hw.params.height = resized.height
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
    }

    private fun rotateWindow90(hw: HostedWindow) {
        val current = hw.stateHolder.value
        if (current.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val nextRotation = FloatingBoardGeometry.normalizeRightAngleDeg(current.rotationDeg + 90f)
        val rotatedRect = FloatingBoardGeometry.rotateFloatingImageRect90(
            rect = current.rect,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = windowBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        hw.expandedRect = rotatedRect
        hw.stateHolder.value = current.copy(rect = rotatedRect, rotationDeg = nextRotation)
        hw.params.x = rotatedRect.x
        hw.params.y = rotatedRect.y
        hw.params.width = rotatedRect.width
        hw.params.height = rotatedRect.height
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
        syncPublishedWindows()
    }

    private fun setWindowOpacity(hw: HostedWindow, opacity: Float) {
        val clamped = opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
        hw.stateHolder.value = hw.stateHolder.value.copy(opacity = clamped)
        applyWindowAlpha(hw)
        syncPublishedWindows()
    }

    private fun applyWindowAlpha(hw: HostedWindow) {
        val s = hw.stateHolder.value
        hw.params.alpha = if (s.isMinimized) 1f else computeSafeWindowAlpha(s.opacity, s.isTouchLocked)
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
    }

    private fun setWindowMinimized(hw: HostedWindow, minimized: Boolean) {
        val current = hw.stateHolder.value
        if (current.isMinimized == minimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val safeTop = safeTopInsetPx(density)
        if (minimized) {
            if (current.isTouchLocked) {
                detachUnlockPill(hw)
                hw.params.flags = hw.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            }
            hw.expandedRect = FloatingWindowRect(hw.params.x, hw.params.y, hw.params.width, hw.params.height)
            val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
            val savedBubble = hw.bubblePos ?: run {
                val bx = hw.params.x + hw.params.width - bubblePx
                val by = hw.params.y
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
            hw.bubblePos = cx to cy
            hw.stateHolder.value = current.copy(isMinimized = true, isTouchLocked = false)
            hw.params.width = bubblePx
            hw.params.height = bubblePx
            hw.params.x = cx
            hw.params.y = cy
            hw.params.alpha = 1f
        } else {
            val restored = FloatingBoardGeometry.clampFloatingImageRect(
                rect = hw.expandedRect,
                screenWidthPx = sw,
                screenHeightPx = sh,
                density = density,
                edgeBleedPx = windowBleedPx(density),
                minTopPx = safeTop
            )
            hw.expandedRect = restored
            hw.stateHolder.value = current.copy(rect = restored, isMinimized = false)
            hw.params.width = restored.width
            hw.params.height = restored.height
            hw.params.x = restored.x
            hw.params.y = restored.y
            hw.params.alpha = computeSafeWindowAlpha(current.opacity, current.isTouchLocked)
        }
        hw.view.alpha = 1f
        runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
        hw.view.invalidate()
        refreshNotification()
    }

    private fun setWindowTouchLocked(hw: HostedWindow, locked: Boolean) {
        if (hw.stateHolder.value.isMinimized && locked) return
        hw.stateHolder.value = hw.stateHolder.value.copy(isTouchLocked = locked)
        if (locked) {
            hw.params.flags = hw.params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            hw.params.flags = hw.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        }
        applyWindowAlpha(hw)
        if (locked) {
            attachUnlockPill(hw)
        } else {
            detachUnlockPill(hw)
        }
    }

    private fun attachUnlockPill(hw: HostedWindow) {
        if (hw.unlockPillView != null) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val pillPx = (FloatingBoardGeometry.UNLOCK_PILL_SIZE_DP * density).roundToInt()
        val safeTop = safeTopInsetPx(density)
        val pillBleed = unlockPillBleedPx(density)
        val (px, py) = FloatingBoardGeometry.defaultUnlockPillPosition(
            boardRect = hw.stateHolder.value.rect,
            pillSizePx = pillPx,
            screenWidthPx = sw,
            screenHeightPx = sh,
            density = density,
            edgeBleedPx = pillBleed,
            minTopPx = safeTop
        )
        val pp = WindowManager.LayoutParams(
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
        val pv = ComposeView(themedContext).apply {
            setViewTreeLifecycleOwner(this@FloatingImagesService)
            setViewTreeViewModelStoreOwner(this@FloatingImagesService)
            setViewTreeSavedStateRegistryOwner(this@FloatingImagesService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(this@FloatingImagesService))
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
                        FloatingImageUnlockPillContent(
                            onGetStartPos = { (hw.unlockPillParams?.x ?: 0) to (hw.unlockPillParams?.y ?: 0) },
                            onMoveTo = { nx, ny ->
                                val view = hw.unlockPillView ?: return@FloatingImageUnlockPillContent
                                val params = hw.unlockPillParams ?: return@FloatingImageUnlockPillContent
                                val (cw, ch) = displayBoundsPx()
                                val pillDensity = resources.displayMetrics.density
                                val (cx, cy) = FloatingBoardGeometry.clampPointForBox(
                                    x = nx,
                                    y = ny,
                                    boxWidthPx = params.width,
                                    boxHeightPx = params.height,
                                    screenWidthPx = cw,
                                    screenHeightPx = ch,
                                    edgeBleedPx = unlockPillBleedPx(pillDensity),
                                    minTopPx = safeTopInsetPx(pillDensity)
                                )
                                params.x = cx
                                params.y = cy
                                runCatching { windowManager.updateViewLayout(view, params) }
                            },
                            onUnlock = {
                                setWindowTouchLocked(hw, false)
                                syncPublishedWindows()
                                refreshNotification()
                            }
                        )
                    }
                }
            }
        }
        hw.unlockPillParams = pp
        hw.unlockPillView = pv
        runCatching { windowManager.addView(pv, pp) }
    }

    private fun detachUnlockPill(hw: HostedWindow) {
        hw.unlockPillView?.let { v ->
            runCatching { windowManager.removeViewImmediate(v) }
        }
        hw.unlockPillView = null
        hw.unlockPillParams = null
    }

    private fun removeHostedWindow(id: String) {
        val hw = hostedWindows.remove(id) ?: return
        detachUnlockPill(hw)
        runCatching { windowManager.removeViewImmediate(hw.view) }
        if (hw.cacheOwned) {
            runCatching { File(hw.stateHolder.value.filePath).delete() }
        }
        syncPublishedWindows()
    }

    private fun bringWindowToFront(hw: HostedWindow) {
        if (hostedWindows.keys.lastOrNull() == hw.id) return
        val allWindows = hostedWindows.values.toList()
        val idx = allWindows.indexOfFirst { it.id == hw.id }
        if (idx < 0) return

        val selfRect = Rect(hw.params.x, hw.params.y, hw.params.x + hw.params.width, hw.params.y + hw.params.height)
        val selfPillRect = hw.unlockPillParams?.let {
            Rect(it.x, it.y, it.x + it.width, it.y + it.height)
        }
        val hasHigherOverlap = allWindows.drop(idx + 1).any { other ->
            val otherRect = Rect(
                other.params.x,
                other.params.y,
                other.params.x + other.params.width,
                other.params.y + other.params.height
            )
            val otherPillRect = other.unlockPillParams?.let {
                Rect(it.x, it.y, it.x + it.width, it.y + it.height)
            }
            Rect.intersects(selfRect, otherRect) ||
                (otherPillRect != null && Rect.intersects(selfRect, otherPillRect)) ||
                (selfPillRect != null && Rect.intersects(selfPillRect, otherRect))
        }

        hostedWindows.remove(hw.id)
        hostedWindows[hw.id] = hw
        if (hasHigherOverlap && hw.view.isAttachedToWindow) {
            hw.params.windowAnimations = 0
            runCatching {
                windowManager.removeViewImmediate(hw.view)
                windowManager.addView(hw.view, hw.params)
                val pv = hw.unlockPillView
                val pp = hw.unlockPillParams
                if (pv != null && pp != null && pv.isAttachedToWindow) {
                    pp.windowAnimations = 0
                    windowManager.removeViewImmediate(pv)
                    windowManager.addView(pv, pp)
                }
            }
        }
        syncPublishedWindows()
    }

    private fun syncPublishedWindows() {
        _activeWindows.value = hostedWindows.values.map { it.stateHolder.value }
    }

    private suspend fun copyUrisToFloatingCache(uris: List<Uri>): List<File> = withContext(Dispatchers.IO) {
        val dir = File(filesDir, "floating_images_cache").apply { mkdirs() }
        uris.mapNotNull { uri ->
            runCatching {
                val mime = contentResolver.getType(uri).orEmpty()
                val ext = when {
                    mime.contains("png", true) -> "png"
                    mime.contains("webp", true) -> "webp"
                    mime.contains("gif", true) -> "gif"
                    else -> "jpg"
                }
                val out = File(dir, "float_${UUID.randomUUID()}.$ext")
                contentResolver.openInputStream(uri)?.use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                } ?: return@mapNotNull null
                if (out.exists() && out.length() > 0L) out else null
            }.getOrNull()
        }
    }

    private fun decodeAspectRatio(path: String): Float = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.25f, 4.0f)
        } else 1f
    }.getOrDefault(1f)

    private fun displayBoundsPx(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            return bounds.width().coerceAtLeast(320) to bounds.height().coerceAtLeast(320)
        }
        val dm = resources.displayMetrics
        return dm.widthPixels.coerceAtLeast(320) to dm.heightPixels.coerceAtLeast(320)
    }

    private fun safeTopInsetPx(density: Float = resources.displayMetrics.density): Int {
        var topInset = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val insets = windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()
                )
                topInset = maxOf(topInset, insets.top)
            }
        }
        if (topInset <= 0) {
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) {
                topInset = maxOf(topInset, resources.getDimensionPixelSize(resId))
            }
        }
        val floorPx = (28f * density).roundToInt()
        return maxOf(topInset, floorPx)
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun currentStrings(): StudioStrings {
        val settings = settingsStore.settings.value
        return stringsForLanguage(settings.effectiveLanguage(Locale.getDefault()))
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val strings = currentStrings()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    strings.floatingImagesTitle,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = strings.floatingImagesSubtitle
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
        val openAppPending = PendingIntent.getActivity(
            this,
            11,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            immutableFlag
        )
        val stopPending = PendingIntent.getService(
            this,
            12,
            Intent(this, FloatingImagesService::class.java).apply { action = ACTION_STOP_ALL },
            immutableFlag
        )

        val count = hostedWindows.size
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_floating_board_notif)
            .setContentTitle("${strings.floatingImagesTitle} ($count)")
            .setContentText(strings.floatingImagesSubtitle)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppPending)

        if (hostedWindows.values.any { it.stateHolder.value.isTouchLocked }) {
            val unlockPending = PendingIntent.getService(
                this,
                13,
                Intent(this, FloatingImagesService::class.java).apply { action = ACTION_UNLOCK_ALL },
                immutableFlag
            )
            builder.addAction(0, strings.boardFloatingNotifUnlockBtn, unlockPending)
        }
        builder.addAction(0, strings.floatingImagesCloseAllBtn, stopPending)
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "wiggle_floating_images"
        private const val NOTIFICATION_ID = 4108
        private const val ACTION_ADD = "com.example.overlay.ACTION_ADD_FLOATING_IMAGES"
        private const val ACTION_CLOSE_ONE = "com.example.overlay.ACTION_CLOSE_FLOATING_IMAGE"
        private const val ACTION_UNLOCK_ALL = "com.example.overlay.ACTION_UNLOCK_FLOATING_IMAGES"
        private const val ACTION_STOP_ALL = "com.example.overlay.ACTION_STOP_FLOATING_IMAGES"
        private const val EXTRA_URIS = "extra_floating_image_uris"
        private const val EXTRA_PATHS = "extra_floating_image_paths"
        private const val EXTRA_WINDOW_ID = "extra_floating_window_id"
        private const val EXTRA_INIT_ASPECT = "extra_init_aspect"
        private const val EXTRA_INIT_ROTATION = "extra_init_rotation"
        private const val EXTRA_INIT_MIRROR = "extra_init_mirror"
        private const val EXTRA_INIT_GRAYSCALE = "extra_init_grayscale"

        private val _activeWindows = MutableStateFlow<List<FloatingImageWindowState>>(emptyList())
        val activeWindows: StateFlow<List<FloatingImageWindowState>> = _activeWindows.asStateFlow()

        internal fun computeSafeWindowAlpha(opacity: Float, isTouchLocked: Boolean): Float {
            val clamped = opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
            // Keep WindowManager params.alpha at 1.0f whenever unlocked so Android 12+ never blocks
            // overlay touch input (opacity renders visually inside Compose graphicsLayer instead).
            return if (isTouchLocked) clamped.coerceAtMost(0.80f) else 1.0f
        }

        fun startWithUris(context: Context, uris: List<Uri>): Boolean {
            if (uris.isEmpty() || !FloatingBoardService.canDrawOverlays(context)) return false
            val intent = Intent(context.applicationContext, FloatingImagesService::class.java).apply {
                action = ACTION_ADD
                putParcelableArrayListExtra(EXTRA_URIS, ArrayList(uris))
            }
            return runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            }.getOrDefault(false)
        }

        fun startWithPath(
            context: Context,
            filePath: String,
            aspectRatio: Float? = null,
            rotationDeg: Float = 0f,
            isMirrored: Boolean = false,
            isGrayscale: Boolean = false
        ): Boolean {
            if (filePath.isBlank() || !FloatingBoardService.canDrawOverlays(context)) return false
            val intent = Intent(context.applicationContext, FloatingImagesService::class.java).apply {
                action = ACTION_ADD
                putStringArrayListExtra(EXTRA_PATHS, arrayListOf(filePath))
                if (aspectRatio != null) putExtra(EXTRA_INIT_ASPECT, aspectRatio)
                putExtra(EXTRA_INIT_ROTATION, rotationDeg)
                putExtra(EXTRA_INIT_MIRROR, isMirrored)
                putExtra(EXTRA_INIT_GRAYSCALE, isGrayscale)
            }
            return runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            }.getOrDefault(false)
        }

        fun closeWindow(context: Context, windowId: String) {
            if (windowId.isBlank()) return
            val intent = Intent(context.applicationContext, FloatingImagesService::class.java).apply {
                action = ACTION_CLOSE_ONE
                putExtra(EXTRA_WINDOW_ID, windowId)
            }
            runCatching { context.applicationContext.startService(intent) }
        }

        fun stopAll(context: Context) {
            runCatching {
                val intent = Intent(context.applicationContext, FloatingImagesService::class.java).apply {
                    action = ACTION_STOP_ALL
                }
                context.applicationContext.stopService(intent)
            }
            _activeWindows.value = emptyList()
        }
    }
}
