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
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.AndroidUiDispatcher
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
    val isMinimized: Boolean = false,
    val controlsVisible: Boolean = true,
    val showOpacitySlider: Boolean = false
)

/**
 * Foreground overlay service hosting any number of independent resizable floating image windows
 * outside the Board overlay.
 *
 * Each image owns its own permanent [HostedWindow] (never swapping positions or images with
 * another window, avoiding any WindowManager/SurfaceFlinger swap animation). A service-owned
 * [Recomposer] keeps Compose alive across `removeViewImmediate` + `addView` z-order promotion,
 * and a temporary non-touchable topmost proxy keeps dragged images above other windows immediately
 * on `ACTION_DOWN` without disturbing the underlying `InputChannel` or any other window.
 */
class FloatingImagesService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val recomposerJob = SupervisorJob()
    private var recomposerScope: CoroutineScope? = null
    private var serviceRecomposer: Recomposer? = null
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
        val stateHolder: MutableState<FloatingImageWindowState>,
        val isVisualHiddenHolder: MutableState<Boolean>,
        val view: ComposeView,
        val params: WindowManager.LayoutParams,
        var expandedRect: FloatingWindowRect = stateHolder.value.rect,
        var bubblePos: Pair<Int, Int>? = null,
        var isGestureActive: Boolean = false
    )

    private data class UnlockPillHost(
        val imageId: String,
        val view: ComposeView,
        val params: WindowManager.LayoutParams
    )

    private data class DragProxyHost(
        val imageId: String,
        val stateHolder: MutableState<FloatingImageWindowState>,
        val view: ComposeView,
        val params: WindowManager.LayoutParams,
        var preDrawHideListener: ViewTreeObserver.OnPreDrawListener? = null
    )

    // Ordered bottom-to-top in WindowManager z-order (last item is always on top).
    private val hostedWindows = linkedMapOf<String, HostedWindow>()
    private val unlockPills = linkedMapOf<String, UnlockPillHost>()
    private val sharedPainters = mutableMapOf<String, Painter>()
    private var activeDragProxy: DragProxyHost? = null
    private var pendingProxyRemoveRunnable: Runnable? = null

    private fun windowBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.WINDOW_SHADOW_PAD_DP * density).roundToInt()

    private fun bubbleBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.BUBBLE_SHADOW_PAD_DP * density).roundToInt()

    private fun unlockPillBleedPx(density: Float = resources.displayMetrics.density): Int =
        (FloatingBoardGeometry.UNLOCK_PILL_SHADOW_PAD_DP * density).roundToInt()

    private fun baseWindowFlags(): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsStore = WiggleApplication.sharedSettingsStore(this)
        val rScope = CoroutineScope(AndroidUiDispatcher.Main + recomposerJob)
        val recomposer = Recomposer(rScope.coroutineContext)
        recomposerScope = rScope
        serviceRecomposer = recomposer
        rScope.launch {
            recomposer.runRecomposeAndApplyChanges()
        }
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
                    removeHostedImage(id)
                }
                if (hostedWindows.isEmpty()) stopSelf() else refreshNotification()
                return START_STICKY
            }
            ACTION_UNLOCK_ALL -> {
                hostedWindows.keys.toList().forEach { id ->
                    if (hostedWindows[id]?.stateHolder?.value?.isTouchLocked == true) {
                        setWindowTouchLocked(id, false)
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
        clearDragProxyImmediate()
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
                val rawBubble = hw.bubblePos ?: (clampedExpanded.x to clampedExpanded.y)
                val (bx, by) = FloatingBoardGeometry.clampPointForBox(
                    x = rawBubble.first,
                    y = rawBubble.second,
                    boxWidthPx = bubblePx,
                    boxHeightPx = bubblePx,
                    screenWidthPx = sw,
                    screenHeightPx = sh,
                    edgeBleedPx = bubbleBleedPx(density),
                    minTopPx = safeTop
                )
                hw.bubblePos = bx to by
            }
            hw.stateHolder.value = current.copy(rect = clampedExpanded)
            applyWindowLayout(hw)

            unlockPills[hw.id]?.let { pillHost ->
                val pillPx = (FloatingBoardGeometry.UNLOCK_PILL_SIZE_DP * density).roundToInt()
                val (px, py) = FloatingBoardGeometry.clampPointForBox(
                    x = pillHost.params.x,
                    y = pillHost.params.y,
                    boxWidthPx = pillPx,
                    boxHeightPx = pillPx,
                    screenWidthPx = sw,
                    screenHeightPx = sh,
                    edgeBleedPx = unlockPillBleedPx(density),
                    minTopPx = safeTop
                )
                pillHost.params.x = px
                pillHost.params.y = py
                runCatching { windowManager.updateViewLayout(pillHost.view, pillHost.params) }
            }
        }
        syncPublishedWindows()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        clearDragProxyImmediate()
        unlockPills.keys.toList().forEach { detachUnlockPill(it) }
        hostedWindows.values.forEach { hw ->
            runCatching { windowManager.removeViewImmediate(hw.view) }
            if (hw.cacheOwned) {
                runCatching { File(hw.stateHolder.value.filePath).delete() }
            }
        }
        hostedWindows.clear()
        sharedPainters.clear()
        _activeWindows.value = emptyList()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceRecomposer?.cancel()
        serviceRecomposer = null
        recomposerScope?.cancel()
        recomposerScope = null
        recomposerJob.cancel()
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun configureOverlayComposeView(view: ComposeView) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        serviceRecomposer?.let { view.setParentCompositionContext(it) }
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(this))
    }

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
        val initialState = FloatingImageWindowState(
            id = id,
            filePath = filePath,
            aspectRatio = aspect,
            rect = initialRect,
            opacity = FloatingBoardGeometry.DEFAULT_OPACITY,
            rotationDeg = normalizedRotation,
            isMirrored = initMirrored,
            isGrayscale = initGrayscale,
            isTouchLocked = false,
            controlsVisible = true,
            showOpacitySlider = false
        )
        val stateHolder = mutableStateOf(initialState)
        val isVisualHiddenHolder = mutableStateOf(false)
        val params = WindowManager.LayoutParams(
            initialRect.width,
            initialRect.height,
            overlayWindowType(),
            baseWindowFlags(),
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
            configureOverlayComposeView(this)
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
                val isHidden by isVisualHiddenHolder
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
                            sharedPainters = sharedPainters,
                            isVisualHidden = isHidden,
                            onGetStartRect = { hostedWindows[id]?.stateHolder?.value?.rect ?: itemState.rect },
                            onGetBubblePos = { currentBubblePosFor(id) },
                            onMoveTo = { nx, ny -> moveWindow(id, nx, ny) },
                            onMoveBubbleTo = { nx, ny -> moveBubble(id, nx, ny) },
                            onResizeBy = { startRect, dx, dy -> resizeWindow(id, startRect, dx, dy) },
                            onRotate90 = { rotateWindow90(id) },
                            onToggleMirror = { toggleMirror(id) },
                            onToggleGrayscale = { toggleGrayscale(id) },
                            onOpacityChange = { nextOpacity -> setWindowOpacity(id, nextOpacity) },
                            onToggleMinimized = { toggleMinimized(id) },
                            onToggleTouchLock = { toggleTouchLock(id) },
                            onClose = { closeImageAndUpdate(id) },
                            onBringToFront = { bringImageToFront(id) },
                            onTapBodyForId = { toggleBodyControls(id) },
                            onControlsChangedForId = { _, visible, slider ->
                                setImageControlsState(id, visible, slider)
                            },
                            onGestureStart = {
                                hostedWindows[id]?.isGestureActive = true
                            },
                            onGestureEnd = {
                                onWindowGestureEnded(id)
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
            isVisualHiddenHolder = isVisualHiddenHolder,
            view = composeView,
            params = params,
            expandedRect = initialRect
        )
        hostedWindows[id] = hosted
        runCatching { windowManager.addView(composeView, params) }
            .onFailure { hostedWindows.remove(id) }
        syncPublishedWindows()
    }

    private fun applyWindowLayout(hw: HostedWindow) {
        val s = hw.stateHolder.value
        if (s.isMinimized) {
            val density = resources.displayMetrics.density
            val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
            val bp = hw.bubblePos ?: ((s.rect.x + s.rect.width - bubblePx) to s.rect.y)
            hw.params.x = bp.first
            hw.params.y = bp.second
            hw.params.width = bubblePx
            hw.params.height = bubblePx
            hw.params.alpha = 1f
        } else {
            hw.params.x = s.rect.x
            hw.params.y = s.rect.y
            hw.params.width = s.rect.width
            hw.params.height = s.rect.height
            hw.params.alpha = computeSafeWindowAlpha(s.opacity, s.isTouchLocked)
        }

        var flags = baseWindowFlags()
        if (!s.isMinimized && shouldUseNotTouchableFlag(s.opacity, s.isTouchLocked)) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        hw.params.flags = flags
        hw.params.windowAnimations = 0
        if (hw.view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(hw.view, hw.params) }
        }
        syncDragProxyFor(hw)
    }

    private fun syncDragProxyFor(hw: HostedWindow) {
        val proxy = activeDragProxy ?: return
        if (proxy.imageId != hw.id) return
        proxy.stateHolder.value = hw.stateHolder.value
        proxy.params.x = hw.params.x
        proxy.params.y = hw.params.y
        proxy.params.width = hw.params.width
        proxy.params.height = hw.params.height
        proxy.params.alpha = hw.params.alpha
        proxy.params.windowAnimations = 0
        if (proxy.view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(proxy.view, proxy.params) }
        }
    }

    private fun startDragProxy(hw: HostedWindow) {
        clearDragProxyImmediate()
        val stateHolder = mutableStateOf(hw.stateHolder.value)
        val proxyParams = WindowManager.LayoutParams(
            hw.params.width,
            hw.params.height,
            overlayWindowType(),
            computeDragProxyFlags(baseWindowFlags()),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = hw.params.x
            y = hw.params.y
            alpha = hw.params.alpha
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val themedContext = ContextThemeWrapper(this, R.style.Theme_MyApplication)
        val proxyView = ComposeView(themedContext).apply {
            configureOverlayComposeView(this)
            setContent {
                val settings by settingsStore.settings.collectAsState()
                val liveAdaptivePalette by WiggleApplication.liveAdaptivePalette.collectAsState()
                val isSystemDark = isSystemInDarkTheme()
                val strings = remember(settings.followSystemLanguage, settings.language) {
                    stringsForLanguage(settings.effectiveLanguage(Locale.getDefault()))
                }
                val itemState by stateHolder
                val clampedOpacity = itemState.opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
                val contentAlpha = if (shouldUseNotTouchableFlag(clampedOpacity, itemState.isTouchLocked)) {
                    1f
                } else {
                    clampedOpacity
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
                        FloatingImageVisualLayer(
                            state = itemState,
                            controlsVisible = itemState.controlsVisible,
                            contentAlpha = contentAlpha,
                            sharedPainters = sharedPainters,
                            showStaticControls = true
                        )
                    }
                }
            }
        }

        val proxyHost = DragProxyHost(
            imageId = hw.id,
            stateHolder = stateHolder,
            view = proxyView,
            params = proxyParams
        )
        // Keep opaque base windows visible underneath the proxy so a 1-frame SurfaceFlinger
        // desync can never produce a blank blink on ACTION_DOWN. Only hide semi-transparent
        // base windows once the proxy has actually committed its first frame.
        val shouldHideBaseWhenReady = hw.stateHolder.value.opacity < 0.99f
        activeDragProxy = proxyHost
        runCatching {
            windowManager.addView(proxyView, proxyParams)
            if (shouldHideBaseWhenReady) {
                scheduleAfterFrameCommit(proxyView) {
                    if (activeDragProxy === proxyHost &&
                        hostedWindows[hw.id]?.stateHolder?.value?.opacity?.let { it < 0.99f } == true
                    ) {
                        hw.isVisualHiddenHolder.value = true
                    }
                }
            }
        }.onFailure {
            activeDragProxy = null
            hw.isVisualHiddenHolder.value = false
        }
    }

    private fun scheduleAfterFrameCommit(view: ComposeView, onCommitted: () -> Unit) {
        var executed = false
        val runOnce = {
            if (!executed) {
                executed = true
                onCommitted()
            }
        }
        val registerCommit = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && view.viewTreeObserver.isAlive) {
                val callback = Runnable { mainHandler.post(runOnce) }
                runCatching {
                    view.viewTreeObserver.registerFrameCommitCallback(callback)
                }.onFailure {
                    view.postOnAnimation { view.postOnAnimation(runOnce) }
                }
            } else {
                view.postOnAnimation { view.postOnAnimation(runOnce) }
            }
        }
        // Wait for a post-attach pre-draw pass first so registerFrameCommitCallback binds to
        // the frame that actually renders the ComposeView content (not an empty attach frame).
        val vto = view.viewTreeObserver
        if (vto.isAlive) {
            val preDraw = object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (view.viewTreeObserver.isAlive) {
                        view.viewTreeObserver.removeOnPreDrawListener(this)
                    }
                    registerCommit()
                    return true
                }
            }
            vto.addOnPreDrawListener(preDraw)
        } else {
            view.postOnAnimation { registerCommit() }
        }
        view.invalidate()
    }

    private fun clearDragProxyImmediate() {
        pendingProxyRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingProxyRemoveRunnable = null
        val proxy = activeDragProxy ?: return
        activeDragProxy = null
        proxy.preDrawHideListener?.let { listener ->
            if (proxy.view.viewTreeObserver.isAlive) {
                proxy.view.viewTreeObserver.removeOnPreDrawListener(listener)
            }
        }
        proxy.preDrawHideListener = null
        hostedWindows[proxy.imageId]?.isVisualHiddenHolder?.value = false
        runCatching { windowManager.removeViewImmediate(proxy.view) }
    }

    private fun hasHigherOverlappingWindow(hw: HostedWindow): Boolean {
        val all = hostedWindows.values.toList()
        val idx = all.indexOfFirst { it.id == hw.id }
        if (idx < 0 || idx >= all.lastIndex) return false
        val selfRect = Rect(
            hw.params.x,
            hw.params.y,
            hw.params.x + hw.params.width,
            hw.params.y + hw.params.height
        )
        val selfPillRect = unlockPills[hw.id]?.params?.let {
            Rect(it.x, it.y, it.x + it.width, it.y + it.height)
        }
        return all.drop(idx + 1).any { other ->
            val otherRect = Rect(
                other.params.x,
                other.params.y,
                other.params.x + other.params.width,
                other.params.y + other.params.height
            )
            val otherPillRect = unlockPills[other.id]?.params?.let {
                Rect(it.x, it.y, it.x + it.width, it.y + it.height)
            }
            Rect.intersects(selfRect, otherRect) ||
                (otherPillRect != null && Rect.intersects(selfRect, otherPillRect)) ||
                (selfPillRect != null && Rect.intersects(selfPillRect, otherRect))
        }
    }

    private fun ensureDragProxyIfOverlapping(hw: HostedWindow) {
        if (!hw.isGestureActive) return
        if (hostedWindows.keys.lastOrNull() == hw.id) return
        if (activeDragProxy?.imageId == hw.id) return
        if (hasHigherOverlappingWindow(hw)) {
            startDragProxy(hw)
        }
    }

    private fun onWindowGestureEnded(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        hw.isGestureActive = false
        val proxy = activeDragProxy ?: return
        if (proxy.imageId != imageId) return

        // Promote the real window above the proxy (service-owned Recomposer keeps Compose alive),
        // then wait until SurfaceFlinger commits the promoted frame before removing the proxy so
        // there is never a blank frame blink on tap or drop.
        hw.isVisualHiddenHolder.value = false
        promoteRealWindowToTop(hw)
        pendingProxyRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
        val expectedProxy = proxy
        val removeRunnable = Runnable {
            pendingProxyRemoveRunnable = null
            if (activeDragProxy === expectedProxy) {
                clearDragProxyImmediate()
            }
        }
        pendingProxyRemoveRunnable = removeRunnable
        scheduleAfterFrameCommit(hw.view) {
            if (activeDragProxy === expectedProxy) {
                pendingProxyRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
                pendingProxyRemoveRunnable = null
                clearDragProxyImmediate()
            }
        }
        mainHandler.postDelayed(removeRunnable, 120L)
    }

    private fun promoteRealWindowToTop(hw: HostedWindow) {
        if (hostedWindows.keys.lastOrNull() == hw.id && hw.view.isAttachedToWindow) {
            return
        }
        hostedWindows.remove(hw.id)
        hostedWindows[hw.id] = hw
        if (hw.view.isAttachedToWindow) {
            hw.params.windowAnimations = 0
            runCatching {
                windowManager.removeViewImmediate(hw.view)
                windowManager.addView(hw.view, hw.params)
                unlockPills[hw.id]?.let { pillHost ->
                    if (pillHost.view.isAttachedToWindow) {
                        pillHost.params.windowAnimations = 0
                        windowManager.removeViewImmediate(pillHost.view)
                        windowManager.addView(pillHost.view, pillHost.params)
                    }
                }
            }
        }
        syncPublishedWindows()
    }

    private fun promoteWithProxyCover(hw: HostedWindow) {
        if (hostedWindows.keys.lastOrNull() == hw.id && hw.view.isAttachedToWindow) {
            return
        }
        val createdFreshProxy = activeDragProxy?.imageId != hw.id
        if (createdFreshProxy) {
            startDragProxy(hw)
        }
        val expectedProxy = activeDragProxy
        if (expectedProxy == null || expectedProxy.imageId != hw.id) {
            hw.isVisualHiddenHolder.value = false
            promoteRealWindowToTop(hw)
            return
        }
        var promoted = false
        val promoteAndScheduleCleanup = {
            if (!promoted) {
                promoted = true
                if (activeDragProxy === expectedProxy && hostedWindows[hw.id] === hw) {
                    hw.isVisualHiddenHolder.value = false
                    promoteRealWindowToTop(hw)
                    pendingProxyRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
                    val removeRunnable = Runnable {
                        pendingProxyRemoveRunnable = null
                        if (activeDragProxy === expectedProxy) {
                            clearDragProxyImmediate()
                        }
                    }
                    pendingProxyRemoveRunnable = removeRunnable
                    scheduleAfterFrameCommit(hw.view) {
                        if (activeDragProxy === expectedProxy) {
                            pendingProxyRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
                            pendingProxyRemoveRunnable = null
                            clearDragProxyImmediate()
                        }
                    }
                    mainHandler.postDelayed(removeRunnable, 150L)
                }
            }
        }
        if (createdFreshProxy) {
            scheduleAfterFrameCommit(expectedProxy.view) { promoteAndScheduleCleanup() }
            mainHandler.postDelayed({ promoteAndScheduleCleanup() }, 100L)
        } else {
            promoteAndScheduleCleanup()
        }
    }

    private fun bringImageToFront(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        if (hostedWindows.keys.lastOrNull() == imageId) return
        if (hw.isGestureActive) {
            // Only allocate a topmost drag proxy when this image actually overlaps a higher window.
            // Non-overlapping taps skip window creation/teardown entirely -> zero flicker.
            if (activeDragProxy?.imageId != imageId && hasHigherOverlappingWindow(hw)) {
                startDragProxy(hw)
            }
        } else {
            if (hasHigherOverlappingWindow(hw)) {
                promoteWithProxyCover(hw)
            } else {
                clearDragProxyImmediate()
            }
        }
    }

    private fun currentBubblePosFor(imageId: String): Pair<Int, Int> {
        val hw = hostedWindows[imageId] ?: return 0 to 0
        hw.bubblePos?.let { return it }
        val density = resources.displayMetrics.density
        val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
        val s = hw.stateHolder.value
        return (s.rect.x + s.rect.width - bubblePx) to s.rect.y
    }

    private fun toggleBodyControls(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        val nextVisible = !current.controlsVisible
        hw.stateHolder.value = current.copy(
            controlsVisible = nextVisible,
            showOpacitySlider = if (nextVisible) current.showOpacitySlider else false
        )
        syncDragProxyFor(hw)
        syncPublishedWindows()
    }

    private fun setImageControlsState(imageId: String, visible: Boolean, showSlider: Boolean) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        if (current.controlsVisible == visible && current.showOpacitySlider == showSlider) return
        hw.stateHolder.value = current.copy(
            controlsVisible = visible,
            showOpacitySlider = visible && showSlider
        )
        syncDragProxyFor(hw)
        syncPublishedWindows()
    }

    private fun moveWindow(imageId: String, rawX: Int, rawY: Int) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        if (current.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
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
        applyWindowLayout(hw)
        ensureDragProxyIfOverlapping(hw)
    }

    private fun moveBubble(imageId: String, rawX: Int, rawY: Int) {
        val hw = hostedWindows[imageId] ?: return
        if (!hw.stateHolder.value.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
        val (bx, by) = FloatingBoardGeometry.clampPointForBox(
            x = rawX,
            y = rawY,
            boxWidthPx = bubblePx,
            boxHeightPx = bubblePx,
            screenWidthPx = sw,
            screenHeightPx = sh,
            edgeBleedPx = bubbleBleedPx(density),
            minTopPx = safeTopInsetPx(density)
        )
        hw.bubblePos = bx to by
        applyWindowLayout(hw)
        ensureDragProxyIfOverlapping(hw)
    }

    private fun resizeWindow(imageId: String, startRect: FloatingWindowRect, dx: Float, dy: Float) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        if (current.isMinimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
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
        applyWindowLayout(hw)
        ensureDragProxyIfOverlapping(hw)
    }

    private fun rotateWindow90(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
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
        applyWindowLayout(hw)
        syncPublishedWindows()
    }

    private fun toggleMirror(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        hw.stateHolder.value = current.copy(isMirrored = !current.isMirrored)
        syncDragProxyFor(hw)
        syncPublishedWindows()
    }

    private fun toggleGrayscale(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        hw.stateHolder.value = current.copy(isGrayscale = !current.isGrayscale)
        syncDragProxyFor(hw)
        syncPublishedWindows()
    }

    private fun setWindowOpacity(imageId: String, opacity: Float) {
        val hw = hostedWindows[imageId] ?: return
        val clamped = opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
        hw.stateHolder.value = hw.stateHolder.value.copy(opacity = clamped)
        applyWindowLayout(hw)
        syncPublishedWindows()
    }

    private fun toggleMinimized(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        setWindowMinimized(hw, !hw.stateHolder.value.isMinimized)
        syncPublishedWindows()
    }

    private fun toggleTouchLock(imageId: String) {
        val hw = hostedWindows[imageId] ?: return
        setWindowTouchLocked(imageId, !hw.stateHolder.value.isTouchLocked)
        syncPublishedWindows()
        refreshNotification()
    }

    private fun closeImageAndUpdate(imageId: String) {
        removeHostedImage(imageId)
        if (hostedWindows.isEmpty()) stopSelf() else refreshNotification()
    }

    private fun setWindowMinimized(hw: HostedWindow, minimized: Boolean) {
        val current = hw.stateHolder.value
        if (current.isMinimized == minimized) return
        val (sw, sh) = displayBoundsPx()
        val density = resources.displayMetrics.density
        val safeTop = safeTopInsetPx(density)
        if (minimized) {
            if (current.isTouchLocked) {
                detachUnlockPill(hw.id)
            }
            hw.expandedRect = current.rect
            val bubblePx = (FloatingBoardGeometry.BUBBLE_SIZE_DP * density).roundToInt()
            val savedBubble = hw.bubblePos ?: run {
                val bx = current.rect.x + current.rect.width - bubblePx
                val by = current.rect.y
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
            hw.stateHolder.value = current.copy(
                isMinimized = true,
                isTouchLocked = false,
                showOpacitySlider = false
            )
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
        }
        hw.view.alpha = 1f
        applyWindowLayout(hw)
        hw.view.invalidate()
        refreshNotification()
    }

    private fun setWindowTouchLocked(imageId: String, locked: Boolean) {
        val hw = hostedWindows[imageId] ?: return
        val current = hw.stateHolder.value
        if (current.isMinimized && locked) return
        hw.stateHolder.value = current.copy(
            isTouchLocked = locked,
            showOpacitySlider = if (locked) false else current.showOpacitySlider
        )
        applyWindowLayout(hw)
        if (locked) {
            attachUnlockPill(hw)
        } else {
            detachUnlockPill(imageId)
        }
    }

    private fun attachUnlockPill(hw: HostedWindow) {
        val imageId = hw.id
        if (unlockPills.containsKey(imageId)) return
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
            baseWindowFlags(),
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
            configureOverlayComposeView(this)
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
                            onGetStartPos = {
                                val params = unlockPills[imageId]?.params
                                (params?.x ?: 0) to (params?.y ?: 0)
                            },
                            onMoveTo = { nx, ny ->
                                val host = unlockPills[imageId] ?: return@FloatingImageUnlockPillContent
                                val (cw, ch) = displayBoundsPx()
                                val pillDensity = resources.displayMetrics.density
                                val (cx, cy) = FloatingBoardGeometry.clampPointForBox(
                                    x = nx,
                                    y = ny,
                                    boxWidthPx = host.params.width,
                                    boxHeightPx = host.params.height,
                                    screenWidthPx = cw,
                                    screenHeightPx = ch,
                                    edgeBleedPx = unlockPillBleedPx(pillDensity),
                                    minTopPx = safeTopInsetPx(pillDensity)
                                )
                                host.params.x = cx
                                host.params.y = cy
                                runCatching { windowManager.updateViewLayout(host.view, host.params) }
                            },
                            onUnlock = {
                                setWindowTouchLocked(imageId, false)
                                syncPublishedWindows()
                                refreshNotification()
                            }
                        )
                    }
                }
            }
        }
        val host = UnlockPillHost(imageId = imageId, view = pv, params = pp)
        unlockPills[imageId] = host
        runCatching { windowManager.addView(pv, pp) }
            .onFailure { unlockPills.remove(imageId) }
    }

    private fun detachUnlockPill(imageId: String) {
        val host = unlockPills.remove(imageId) ?: return
        runCatching { windowManager.removeViewImmediate(host.view) }
    }

    private fun removeHostedImage(imageId: String) {
        if (activeDragProxy?.imageId == imageId) {
            clearDragProxyImmediate()
        }
        val hw = hostedWindows.remove(imageId) ?: return
        detachUnlockPill(imageId)
        runCatching { windowManager.removeViewImmediate(hw.view) }
        if (hw.cacheOwned) {
            runCatching { File(hw.stateHolder.value.filePath).delete() }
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
        internal const val MAX_PASSTHROUGH_OPACITY = 0.80f

        private val _activeWindows = MutableStateFlow<List<FloatingImageWindowState>>(emptyList())
        val activeWindows: StateFlow<List<FloatingImageWindowState>> = _activeWindows.asStateFlow()

        internal fun computeSafeWindowAlpha(opacity: Float, isTouchLocked: Boolean): Float {
            val clamped = opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
            // Keep WindowManager params.alpha = 1.0f whenever unlocked OR locked above 80% opacity
            // (so Android 12+ never forces a 100% solid window to 80% translucency). At <= 80% while
            // locked, match exact opacity in params.alpha alongside FLAG_NOT_TOUCHABLE for click-through.
            return if (isTouchLocked && clamped <= MAX_PASSTHROUGH_OPACITY) clamped else 1.0f
        }

        internal fun shouldUseNotTouchableFlag(opacity: Float, isTouchLocked: Boolean): Boolean {
            if (!isTouchLocked) return false
            val clamped = opacity.coerceIn(FloatingBoardGeometry.MIN_OPACITY, 1f)
            return clamped <= MAX_PASSTHROUGH_OPACITY
        }

        internal fun computeDragProxyFlags(baseFlags: Int): Int {
            // Never set FLAG_NOT_TOUCHABLE on the active drag proxy; Android 12+ / OEMs visually
            // dim untouchable overlay windows (making the dragged image look semi-transparent
            // until finger lift). The active gesture stays bound to the underlying InputChannel.
            return baseFlags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        }

        internal fun rotateFrontZOrder(order: List<String>, targetId: String): List<String> {
            if (targetId !in order || order.lastOrNull() == targetId) return order
            return order.filterNot { it == targetId } + targetId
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
