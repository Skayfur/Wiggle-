package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.StudioSoundEngine
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArtSpinRepository
import com.example.data.BoardRepository
import com.example.data.BoardZoomIndicatorMode
import com.example.data.CharacterCardsRepository
import com.example.data.ColorPalettesRepository
import com.example.data.ImageOrganizerRepository
import com.example.data.LocalGuestRepository
import androidx.compose.ui.platform.LocalConfiguration
import com.example.data.LocalStudioStrings
import java.util.Locale
import com.example.data.NamedStudioTheme
import com.example.data.ReferenceCardsRepository
import com.example.data.SketchbookRepository
import com.example.data.StudioIconPack
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.StudioStrings
import com.example.data.TabCustomThemeData
import com.example.data.TextCardsRepository
import com.example.data.WheelLocksStore
import com.example.data.normalizeTabOrder
import com.example.data.resolveUiFontFamily
import com.example.data.stringsForLanguage
import com.example.model.ArtistWheel
import com.example.model.ImportedFontItem
import com.example.model.RouletteShapeMode
import com.example.model.TextCardItem
import com.example.model.UiState
import com.example.model.toComposeColorOrNull
import com.example.ui.components.AppLibraryCategory
import com.example.ui.components.EricaAsteriskIcon
import com.example.ui.components.EricaWIcon
import com.example.ui.components.HeaderTranslucentAsteriskWatermark
import com.example.ui.components.LocalStudioIconPack
import com.example.ui.components.LocalStudioOverlayHost
import com.example.ui.components.PracticeTimerSheet
import com.example.ui.components.StudioOverlayHostState
import com.example.ui.components.TabIconStyleOnboardingOverlay
import com.example.ui.components.TextCardPngExporter
import com.example.ui.components.WheelEditorDialog
import com.example.ui.components.resolveStudioTabIcon
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.ColorScreen
import com.example.ui.screens.CommissionsScreen
import com.example.ui.screens.OrganizerScreen
import com.example.ui.screens.PureRefBoardScreen
import com.example.ui.screens.ReferenceStackScreen
import com.example.ui.screens.RouletteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SketchbookScreen
import com.example.ui.screens.TextoScreen
import com.example.overlay.FloatingBoardService
import com.example.ui.theme.AdaptiveCardPalette
import com.example.ui.theme.WiggleTheme
import com.example.ui.theme.extractAdaptiveCardPalette
import com.example.ui.theme.extractTopCardRouletteColors
import com.example.ui.theme.getCachedAdaptiveCardPalette
import com.example.ui.theme.toSavedData
import com.example.ui.theme.toTabCustomThemeData
import com.example.ui.viewmodel.ArtSpinViewModel
import com.example.ui.viewmodel.CharactersViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val EricaOneFamily = FontFamily(Font(R.font.erica_one))

private fun resolveFirebaseAuthOrNull(context: android.content.Context): FirebaseAuth? = runCatching {
    val appCtx = context.applicationContext
    if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx)
    }
    Firebase.auth
}.getOrNull()

enum class StudioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    REFERENCES(
        labelRes = R.string.tab_references,
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_references"
    ),
    BOARD(
        labelRes = R.string.tab_board,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_board"
    ),
    TEXTO(
        labelRes = R.string.tab_text,
        selectedIcon = Icons.Rounded.TextFields,
        unselectedIcon = Icons.Outlined.TextFields,
        testTag = "nav_text"
    ),
    CHARACTERS(
        labelRes = R.string.tab_characters,
        selectedIcon = Icons.Rounded.Face,
        unselectedIcon = Icons.Outlined.Face,
        testTag = "nav_characters"
    ),
    COLOR(
        labelRes = R.string.tab_color,
        selectedIcon = Icons.Rounded.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_color"
    ),
    SKETCHBOOK(
        labelRes = R.string.tab_sketchbook,
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_sketchbook"
    ),
    ORGANIZER(
        labelRes = R.string.tab_organizer,
        selectedIcon = Icons.Rounded.FolderOpen,
        unselectedIcon = Icons.Outlined.FolderOpen,
        testTag = "nav_organizer"
    ),
    COMMISSIONS(
        labelRes = R.string.tab_commissions,
        selectedIcon = Icons.Rounded.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
        testTag = "nav_commissions"
    ),
    ROULETTE(
        labelRes = R.string.tab_roulette,
        selectedIcon = Icons.Rounded.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTag = "nav_roulette"
    ),
    SETTINGS(
        labelRes = R.string.tab_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    );

    fun labelFor(strings: StudioStrings): String = when (this) {
        REFERENCES -> strings.tabCards
        BOARD -> strings.tabBoard
        TEXTO -> strings.tabText
        CHARACTERS -> strings.tabCharacters
        COLOR -> strings.tabColor
        SKETCHBOOK -> strings.tabSketchbook
        ORGANIZER -> strings.tabOrganizer
        COMMISSIONS -> strings.tabCommissions
        ROULETTE -> strings.tabRoulette
        SETTINGS -> strings.tabSettings
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        } else if (intent?.getBooleanExtra(FloatingBoardService.EXTRA_OPEN_BOARD_TAB, false) == true) {
            WiggleApplication.requestOpenBoardTab()
        }
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        runCatching { enableEdgeToEdge() }
        setContent {
            AppNavigation()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(FloatingBoardService.EXTRA_OPEN_BOARD_TAB, false)) {
            WiggleApplication.requestOpenBoardTab()
        }
        val sharedUris = extractSharedImageUris(intent)
        if (sharedUris.isNotEmpty()) {
            WiggleApplication.requestPendingShareImages(sharedUris)
        }
    }

    private fun extractSharedImageUris(intent: Intent): List<Uri> {
        val action = intent.action ?: return emptyList()
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return emptyList()
        }
        val collected = LinkedHashSet<Uri>()
        if (action == Intent.ACTION_SEND) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.let { collected.add(it) }
        } else {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.forEach { collected.add(it) }
        }
        val clip = intent.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { collected.add(it) }
            }
        }
        val isImageMime = intent.type?.startsWith("image/") == true
        return collected.filter { uri ->
            isImageMime || (contentResolver.getType(uri)?.startsWith("image/") == true)
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val firebaseAuth = remember(context) { resolveFirebaseAuthOrNull(context) }
    val settingsStore = remember(context) { WiggleApplication.sharedSettingsStore(context) }
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val view = LocalView.current
    val activity = context as? ComponentActivity
    var topReferencePath by remember { mutableStateOf<String?>(null) }
    var importedFontsSnapshot by remember { mutableStateOf<List<ImportedFontItem>>(emptyList()) }
    val isSystemDark = isSystemInDarkTheme()
    val adaptiveLightMode = settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
        (settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO && !isSystemDark)
    val isDynamicAdaptiveMode = settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO ||
        settings.themeMode == AppThemeMode.ADAPTIVE_CARD ||
        settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT
    var adaptivePalette by remember {
        mutableStateOf<AdaptiveCardPalette?>(
            if (isDynamicAdaptiveMode) {
                getCachedAdaptiveCardPalette(topReferencePath, lightMode = adaptiveLightMode)
            } else {
                null
            }
        )
    }

    var lastAppliedAdaptiveKey by remember { mutableStateOf(settings.themeMode to adaptiveLightMode) }
    LaunchedEffect(settings.themeMode, adaptiveLightMode, topReferencePath) {
        if (isDynamicAdaptiveMode) {
            val currentKey = settings.themeMode to adaptiveLightMode
            val modeChanged = lastAppliedAdaptiveKey != currentKey
            val startedMs = android.os.SystemClock.uptimeMillis()
            val cached = getCachedAdaptiveCardPalette(topReferencePath, lightMode = adaptiveLightMode)
            val resolved = cached ?: extractAdaptiveCardPalette(topReferencePath, lightMode = adaptiveLightMode)
            if (!modeChanged && adaptivePalette != null && resolved != null && resolved != adaptivePalette) {
                val elapsed = android.os.SystemClock.uptimeMillis() - startedMs
                val remaining = 180L - elapsed
                if (remaining > 0L) delay(remaining)
            }
            lastAppliedAdaptiveKey = currentKey
            if (resolved != null) {
                adaptivePalette = resolved
            } else if (modeChanged) {
                adaptivePalette = null
            }
        } else {
            lastAppliedAdaptiveKey = settings.themeMode to adaptiveLightMode
            adaptivePalette = null
        }
    }

    var activeDisplayTab by rememberSaveable {
        mutableStateOf(
            StudioTab.entries.firstOrNull { it.name == settings.lastSelectedTabName } ?: StudioTab.REFERENCES
        )
    }
    val activeCustomTabTheme = settings.tabCustomThemes[activeDisplayTab.name]?.takeIf { it.enabled }
    val activeGlobalCustomTheme = settings.globalCustomTheme?.takeIf {
        settings.themeMode == AppThemeMode.CUSTOM_SAVED
    }

    val isLightTheme = if (activeCustomTabTheme != null) {
        activeCustomTabTheme.isLight
    } else if (activeGlobalCustomTheme != null) {
        activeGlobalCustomTheme.isLight
    } else {
        settings.themeMode == AppThemeMode.PAPER ||
            settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
            (settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO && !isSystemDark) ||
            (settings.themeMode == AppThemeMode.ADAPTIVE_CARD && (adaptivePalette?.isLight == true)) ||
            (settings.themeMode == AppThemeMode.SAVED_ADAPTIVE && (settings.savedAdaptivePalette?.isLight == true))
    }
    val configuration = LocalConfiguration.current
    val systemLocale = if (!configuration.locales.isEmpty) {
        configuration.locales[0] ?: Locale.getDefault()
    } else {
        Locale.getDefault()
    }
    val resolvedLanguage = remember(settings.followSystemLanguage, settings.language, systemLocale) {
        settings.effectiveLanguage(systemLocale)
    }
    val strings = remember(resolvedLanguage) { stringsForLanguage(resolvedLanguage) }
    val effectivePrimaryFontKey = activeCustomTabTheme?.primaryFontKey?.takeIf { it.isNotBlank() }
        ?: activeGlobalCustomTheme?.primaryFontKey?.takeIf { it.isNotBlank() }
        ?: settings.primaryFontKey
    val effectiveSecondaryFontKey = activeCustomTabTheme?.secondaryFontKey?.takeIf { it.isNotBlank() }
        ?: activeGlobalCustomTheme?.secondaryFontKey?.takeIf { it.isNotBlank() }
        ?: settings.secondaryFontKey
    val primaryFontFamily = remember(effectivePrimaryFontKey, resolvedLanguage, importedFontsSnapshot) {
        resolveUiFontFamily(effectivePrimaryFontKey, importedFontsSnapshot, resolvedLanguage)
    }
    val secondaryFontFamily = remember(effectiveSecondaryFontKey, resolvedLanguage, importedFontsSnapshot) {
        resolveUiFontFamily(effectiveSecondaryFontKey, importedFontsSnapshot, resolvedLanguage)
    }
    val timerFontFamily = remember(settings.timerFontKey, resolvedLanguage, importedFontsSnapshot) {
        resolveUiFontFamily(settings.timerFontKey, importedFontsSnapshot, resolvedLanguage)
    }

    LaunchedEffect(settings.soundEnabled) {
        StudioSoundEngine.isMuted = !settings.soundEnabled
    }

    LaunchedEffect(settings.keepScreenOn, activity, view) {
        view.keepScreenOn = settings.keepScreenOn
        runCatching {
            activity?.window?.let { win ->
                if (settings.keepScreenOn) {
                    win.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
    }

    LaunchedEffect(adaptivePalette) {
        WiggleApplication.updateLiveAdaptivePalette(adaptivePalette)
    }

    LaunchedEffect(importedFontsSnapshot) {
        WiggleApplication.updateLiveImportedFonts(importedFontsSnapshot)
    }

    LaunchedEffect(isLightTheme) {
        runCatching {
            activity?.enableEdgeToEdge(
                statusBarStyle = if (isLightTheme) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (isLightTheme) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
            )
        }
    }

    LaunchedEffect(isLightTheme, settings.isAppFullscreen, configuration.orientation, view) {
        runCatching {
            activity?.window?.let { win ->
                val controller = WindowCompat.getInsetsController(win, view)
                controller.isAppearanceLightStatusBars = isLightTheme
                controller.isAppearanceLightNavigationBars = isLightTheme
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (settings.isAppFullscreen) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    var currentUser by remember(firebaseAuth) {
        mutableStateOf<FirebaseUser?>(runCatching { firebaseAuth?.currentUser }.getOrNull())
    }
    var isSigningIn by remember { mutableStateOf(false) }
    var showLaunchWordmark by rememberSaveable { mutableStateOf(true) }
    var signInErrorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            runCatching { firebaseAuth.addAuthStateListener(listener) }
            onDispose { runCatching { firebaseAuth.removeAuthStateListener(listener) } }
        }
    }

    LaunchedEffect(Unit) {
        delay(1150L)
        showLaunchWordmark = false
    }

    val overlayHost = remember { StudioOverlayHostState() }
    val baseDensity = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val shortSidePx = minOf(constraints.maxWidth, constraints.maxHeight).toFloat()
        val shortSideDp = if (baseDensity.density > 0f) shortSidePx / baseDensity.density else 400f
        val effectiveDensity = remember(baseDensity, shortSidePx, shortSideDp, settings.uiWidthDpOverride) {
            val targetShortDp = when {
                settings.uiWidthDpOverride in 360..600 -> settings.uiWidthDpOverride.toFloat()
                // Auto-scale proportionally when resized into a narrow Android floating / split-screen window
                shortSideDp in 100f..359f -> 360f
                else -> null
            }
            if (targetShortDp != null && shortSidePx > 0f) {
                Density(
                    density = (shortSidePx / targetShortDp).coerceAtLeast(0.72f),
                    fontScale = baseDensity.fontScale
                )
            } else {
                baseDensity
            }
        }

        CompositionLocalProvider(
            LocalStudioStrings provides strings,
            LocalStudioOverlayHost provides overlayHost,
            LocalStudioIconPack provides settings.iconPack,
            LocalDensity provides effectiveDensity
        ) {
            WiggleTheme(
                themeMode = settings.themeMode,
                primaryFontFamily = primaryFontFamily,
                secondaryFontFamily = secondaryFontFamily,
                adaptivePalette = adaptivePalette,
                savedAdaptivePalette = settings.savedAdaptivePalette,
                customTabTheme = activeCustomTabTheme,
                globalCustomTheme = activeGlobalCustomTheme,
                systemInDarkTheme = isSystemDark
            ) {
            val saveCurrentAdaptiveTheme: () -> Unit = {
                adaptivePalette?.toSavedData()?.let { saved ->
                    scope.launch {
                        settingsStore.update {
                            it.copy(
                                savedAdaptivePalette = saved,
                                themeMode = AppThemeMode.SAVED_ADAPTIVE
                            )
                        }
                    }
                }
            }
            val saveNamedTheme: (String, TabCustomThemeData, String) -> Unit = { name, data, source ->
                scope.launch {
                    val trimmed = name.trim().ifBlank { "Theme" }
                    val newEntry = NamedStudioTheme(
                        id = "thm_${System.currentTimeMillis()}_${(100..999).random()}",
                        name = trimmed,
                        themeData = data.copy(enabled = true),
                        source = source
                    )
                    settingsStore.update { prev ->
                        prev.copy(savedThemes = listOf(newEntry) + prev.savedThemes)
                    }
                }
            }
            val deleteSavedTheme: (String) -> Unit = { id ->
                scope.launch {
                    settingsStore.update { prev ->
                        prev.copy(savedThemes = prev.savedThemes.filterNot { it.id == id })
                    }
                }
            }
            val applySavedThemeGlobally: (TabCustomThemeData) -> Unit = { data ->
                scope.launch {
                    settingsStore.update { prev ->
                        prev.copy(
                            themeMode = AppThemeMode.CUSTOM_SAVED,
                            globalCustomTheme = data.copy(enabled = true)
                        )
                    }
                }
            }
            val saveCurrentAdaptiveToLibrary: (String) -> Unit = { name ->
                val data = adaptivePalette?.toTabCustomThemeData()
                    ?: settings.savedAdaptivePalette?.toTabCustomThemeData()
                if (data != null) {
                    saveNamedTheme(name, data, "ADAPTIVE")
                }
            }
            val selectIconPack: (StudioIconPack) -> Unit = { pack ->
                scope.launch {
                    settingsStore.update { it.copy(iconPack = pack) }
                }
            }
            val addCustomPixelPreset: (Int) -> Unit = { encodedCode ->
                scope.launch {
                    settingsStore.update { prev ->
                        val next = (prev.enabledPixelDims + encodedCode).distinct()
                        prev.copy(enabledPixelDims = next)
                    }
                }
            }
            val toggleDoubleReferenceCards: (Boolean) -> Unit = { enabled ->
                scope.launch { settingsStore.update { it.copy(enableDoubleReferenceCards = enabled) } }
            }
            val toggleReferenceBlackMargin: (Boolean) -> Unit = { showMargin ->
                scope.launch { settingsStore.update { it.copy(showReferenceBlackMargin = showMargin) } }
            }
            val renameTab: (StudioTab, String) -> Unit = { tab, customName ->
                scope.launch {
                    settingsStore.update { prev ->
                        val nextMap = prev.customTabNames.toMutableMap()
                        val trimmed = customName.trim()
                        if (trimmed.isEmpty()) nextMap.remove(tab.name) else nextMap[tab.name] = trimmed
                        prev.copy(customTabNames = nextMap)
                    }
                }
            }
            val moveTabOrder: (StudioTab, Int) -> Unit = { tab, delta ->
                scope.launch {
                    settingsStore.update { prev ->
                        val current = normalizeTabOrder(prev.tabOrder).toMutableList()
                        val idx = current.indexOf(tab.name)
                        val targetIdx = idx + delta
                        if (idx >= 0 && targetIdx in current.indices) {
                            val moved = current.removeAt(idx)
                            current.add(targetIdx, moved)
                            prev.copy(tabOrder = current)
                        } else {
                            prev
                        }
                    }
                }
            }
            val user = currentUser
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (user != null) {
                    key(user.uid) {
                        WiggleStudioRoot(
                            currentUserId = user.uid,
                            isGuestMode = false,
                            isSigningIn = false,
                            userEmail = user.email,
                            userDisplayName = user.displayName,
                            settings = settings,
                            hasActiveAdaptivePalette = adaptivePalette != null,
                            onSelectTheme = { mode -> scope.launch { settingsStore.update { it.copy(themeMode = mode) } } },
                            onSaveCurrentAdaptiveTheme = saveCurrentAdaptiveTheme,
                            onSelectPrimaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(primaryFontKey = keyStr) } } },
                            onSelectSecondaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(secondaryFontKey = keyStr) } } },
                            onSelectTimerFont = { keyStr -> scope.launch { settingsStore.update { it.copy(timerFontKey = keyStr) } } },
                            timerFontFamily = timerFontFamily,
                            onSelectLanguage = { lang ->
                                scope.launch {
                                    settingsStore.update {
                                        if (lang == null) {
                                            it.copy(
                                                followSystemLanguage = true,
                                                language = AppLanguage.fromLocale(systemLocale)
                                            )
                                        } else {
                                            it.copy(followSystemLanguage = false, language = lang)
                                        }
                                    }
                                }
                            },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
                            onToggleKeepScreenOn = { keepOn -> scope.launch { settingsStore.update { it.copy(keepScreenOn = keepOn) } } },
                            onSaveTabCustomTheme = { tab, themeData ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextMap = prev.tabCustomThemes.toMutableMap()
                                        nextMap[tab.name] = themeData
                                        prev.copy(tabCustomThemes = nextMap)
                                    }
                                }
                            },
                            onResetTabCustomTheme = { tab ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextMap = prev.tabCustomThemes.toMutableMap()
                                        nextMap.remove(tab.name)
                                        prev.copy(tabCustomThemes = nextMap)
                                    }
                                }
                            },
                            onSaveNamedTheme = saveNamedTheme,
                            onDeleteSavedTheme = deleteSavedTheme,
                            onApplySavedThemeGlobally = applySavedThemeGlobally,
                            onSaveCurrentAdaptiveToLibrary = saveCurrentAdaptiveToLibrary,
                            onSelectIconPack = selectIconPack,
                            onActiveTabChanged = { tab -> activeDisplayTab = tab },
                            onSelectUiWidthDpOverride = { dpVal ->
                                val clamped = if (dpVal == 0) 0 else dpVal.coerceIn(360, 600)
                                scope.launch { settingsStore.update { it.copy(uiWidthDpOverride = clamped) } }
                            },
                            onToggleHideTabLabels = { hide -> scope.launch { settingsStore.update { it.copy(hideTabLabels = hide) } } },
                            onToggleAsteriskTabIcons = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskTabIcons = enabled) } } },
                            onToggleAsteriskRoulettePointer = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskRoulettePointer = enabled) } } },
                            onToggleHeaderAsteriskWatermark = { show -> scope.launch { settingsStore.update { it.copy(showHeaderAsteriskWatermark = show) } } },
                            onToggleAnimateHeaderAsterisk = { animate -> scope.launch { settingsStore.update { it.copy(animateHeaderAsteriskWatermark = animate) } } },
                            onToggleShowCardPixelation = { show -> scope.launch { settingsStore.update { it.copy(showCardPixelation = show) } } },
                            onTogglePixelDimPreset = { dim ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val current = prev.enabledPixelDims.toMutableSet()
                                        if (dim in current && current.size > 1) {
                                            current.remove(dim)
                                        } else {
                                            current.add(dim)
                                        }
                                        prev.copy(enabledPixelDims = current.sorted().ifEmpty { listOf(dim) })
                                    }
                                }
                            },
                            onAddCustomPixelPreset = addCustomPixelPreset,
                            onToggleShowCardBlur = { show -> scope.launch { settingsStore.update { it.copy(showCardBlur = show) } } },
                            onUpdateBlurIntensity = { intensity -> scope.launch { settingsStore.update { it.copy(blurIntensity = intensity.coerceIn(6, 40)) } } },
                            onSelectBoardZoomIndicatorMode = { mode ->
                                scope.launch { settingsStore.update { it.copy(boardZoomIndicatorMode = mode) } }
                            },
                            onToggleHideFilterSavePngButtons = { hide ->
                                scope.launch { settingsStore.update { it.copy(hideFilterSavePngButtons = hide) } }
                            },
                            onToggleDoubleReferenceCards = toggleDoubleReferenceCards,
                            onToggleReferenceBlackMargin = toggleReferenceBlackMargin,
                            onToggleHideReferenceTimer = { hide ->
                                scope.launch { settingsStore.update { it.copy(hideReferenceTimer = hide) } }
                            },
                            onUpdateRefCustomTimerSeconds = { secs ->
                                scope.launch { settingsStore.update { it.copy(refCustomTimerSeconds = secs.coerceIn(0, 3600)) } }
                            },
                            onToggleEnableFbx3dImport = { enabled ->
                                scope.launch { settingsStore.update { it.copy(enableFbx3dImport = enabled) } }
                            },
                            onToggleUltraPerformanceMode = { enabled ->
                                scope.launch { settingsStore.update { it.copy(ultraPerformanceMode = enabled) } }
                            },
                            onTogglePerfStrictCulling = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfStrictViewportCulling = enabled) } }
                            },
                            onSelectPerfDistantCompression = { level ->
                                val mappedPct = when (level.coerceIn(0, 2)) {
                                    0 -> 0
                                    1 -> 50
                                    else -> 80
                                }
                                scope.launch {
                                    settingsStore.update {
                                        it.copy(
                                            perfDistantCompressionLevel = level.coerceIn(0, 2),
                                            perfCompressionPercent = mappedPct
                                        )
                                    }
                                }
                            },
                            onUpdatePerfCompressionPercent = { pct ->
                                val clamped = pct.coerceIn(0, 100)
                                val mappedLevel = when {
                                    clamped < 20 -> 0
                                    clamped < 60 -> 1
                                    else -> 2
                                }
                                scope.launch {
                                    settingsStore.update {
                                        it.copy(
                                            perfCompressionPercent = clamped,
                                            perfDistantCompressionLevel = mappedLevel
                                        )
                                    }
                                }
                            },
                            onTogglePerfImageAntialiasing = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfImageAntialiasing = enabled) } }
                            },
                            onSelectPerfMaxTexturePx = { maxPx ->
                                scope.launch { settingsStore.update { it.copy(perfMaxTexturePx = maxPx.coerceIn(512, 2048)) } }
                            },
                            onTogglePerfPauseAnimated = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfPauseAnimatedBoardItems = enabled) } }
                            },
                            onTogglePerfForceRgb565 = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfForceRgb565 = enabled) } }
                            },
                            onTogglePerfDeferDecode = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfDeferDecodeWhileMoving = enabled) } }
                            },
                            onTogglePerfDisableEffects = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfDisableCanvasEffects = enabled) } }
                            },
                            onTogglePerfReduceAnims = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfReduceAppAnimations = enabled) } }
                            },
                            onSelectOrganizerViewMode = { mode ->
                                scope.launch { settingsStore.update { it.copy(organizerViewModeName = mode.name) } }
                            },
                            onToggleOrganizerRealAspectRatio = { enabled ->
                                scope.launch { settingsStore.update { it.copy(organizerRealAspectRatio = enabled) } }
                            },
                            onUpdateOrganizerGridCellDp = { cellDp ->
                                scope.launch { settingsStore.update { it.copy(organizerGridCellDp = cellDp.coerceIn(72f, 260f)) } }
                            },
                            onUpdateCharacterPaletteRatio = { ratio ->
                                scope.launch { settingsStore.update { it.copy(characterPaletteRatio = ratio.coerceIn(0.18f, 0.52f)) } }
                            },
                            onUpdateCharacterPanelRatio = { ratio ->
                                scope.launch { settingsStore.update { it.copy(characterPanelRatio = ratio.coerceIn(0.30f, 0.74f)) } }
                            },
                            onToggleRouletteShowDividers = { show ->
                                scope.launch { settingsStore.update { it.copy(rouletteShowDividers = show) } }
                            },
                            onSelectRouletteShape = { shape ->
                                scope.launch { settingsStore.update { it.copy(rouletteShape = shape) } }
                            },
                            onToggleRouletteSyncCardColors = { sync ->
                                scope.launch { settingsStore.update { it.copy(rouletteSyncCardColors = sync) } }
                            },
                            onToggleTabEnabled = { tab, enabled ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextTabs = if (enabled) {
                                            prev.enabledTabs + tab.name
                                        } else {
                                            (prev.enabledTabs - tab.name) + StudioTab.SETTINGS.name
                                        }
                                        prev.copy(enabledTabs = nextTabs)
                                    }
                                }
                            },
                            onMoveTabOrder = moveTabOrder,
                            onRenameTab = renameTab,
                            onSaveLastSelectedTab = { tab ->
                                scope.launch { settingsStore.update { it.copy(lastSelectedTabName = tab.name) } }
                            },
                            onToggleSoundEnabled = { enabled -> scope.launch { settingsStore.update { it.copy(soundEnabled = enabled) } } },
                            onResetPreferences = { scope.launch { settingsStore.update { StudioSettings(hasChosenTabIconStyle = true) } } },
                            onTopReferencePathChanged = { topReferencePath = it },
                            onImportedFontsChanged = { importedFontsSnapshot = it },
                            externalMessage = signInErrorMessage,
                            onConsumeExternalMessage = { signInErrorMessage = null },
                            onSignOut = {
                                signOut(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            },
                            onRequestSignIn = {}
                        )
                    }
                } else {
                    key("guest") {
                        WiggleStudioRoot(
                            currentUserId = "guest",
                            isGuestMode = true,
                            isSigningIn = isSigningIn,
                            userEmail = null,
                            userDisplayName = null,
                            settings = settings,
                            hasActiveAdaptivePalette = adaptivePalette != null,
                            onSelectTheme = { mode -> scope.launch { settingsStore.update { it.copy(themeMode = mode) } } },
                            onSaveCurrentAdaptiveTheme = saveCurrentAdaptiveTheme,
                            onSelectPrimaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(primaryFontKey = keyStr) } } },
                            onSelectSecondaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(secondaryFontKey = keyStr) } } },
                            onSelectTimerFont = { keyStr -> scope.launch { settingsStore.update { it.copy(timerFontKey = keyStr) } } },
                            timerFontFamily = timerFontFamily,
                            onSelectLanguage = { lang ->
                                scope.launch {
                                    settingsStore.update {
                                        if (lang == null) {
                                            it.copy(
                                                followSystemLanguage = true,
                                                language = AppLanguage.fromLocale(systemLocale)
                                            )
                                        } else {
                                            it.copy(followSystemLanguage = false, language = lang)
                                        }
                                    }
                                }
                            },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
                            onToggleKeepScreenOn = { keepOn -> scope.launch { settingsStore.update { it.copy(keepScreenOn = keepOn) } } },
                            onSaveTabCustomTheme = { tab, themeData ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextMap = prev.tabCustomThemes.toMutableMap()
                                        nextMap[tab.name] = themeData
                                        prev.copy(tabCustomThemes = nextMap)
                                    }
                                }
                            },
                            onResetTabCustomTheme = { tab ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextMap = prev.tabCustomThemes.toMutableMap()
                                        nextMap.remove(tab.name)
                                        prev.copy(tabCustomThemes = nextMap)
                                    }
                                }
                            },
                            onSaveNamedTheme = saveNamedTheme,
                            onDeleteSavedTheme = deleteSavedTheme,
                            onApplySavedThemeGlobally = applySavedThemeGlobally,
                            onSaveCurrentAdaptiveToLibrary = saveCurrentAdaptiveToLibrary,
                            onSelectIconPack = selectIconPack,
                            onActiveTabChanged = { tab -> activeDisplayTab = tab },
                            onSelectUiWidthDpOverride = { dpVal ->
                                val clamped = if (dpVal == 0) 0 else dpVal.coerceIn(360, 600)
                                scope.launch { settingsStore.update { it.copy(uiWidthDpOverride = clamped) } }
                            },
                            onToggleHideTabLabels = { hide -> scope.launch { settingsStore.update { it.copy(hideTabLabels = hide) } } },
                            onToggleAsteriskTabIcons = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskTabIcons = enabled) } } },
                            onToggleAsteriskRoulettePointer = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskRoulettePointer = enabled) } } },
                            onToggleHeaderAsteriskWatermark = { show -> scope.launch { settingsStore.update { it.copy(showHeaderAsteriskWatermark = show) } } },
                            onToggleAnimateHeaderAsterisk = { animate -> scope.launch { settingsStore.update { it.copy(animateHeaderAsteriskWatermark = animate) } } },
                            onToggleShowCardPixelation = { show -> scope.launch { settingsStore.update { it.copy(showCardPixelation = show) } } },
                            onTogglePixelDimPreset = { dim ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val current = prev.enabledPixelDims.toMutableSet()
                                        if (dim in current && current.size > 1) {
                                            current.remove(dim)
                                        } else {
                                            current.add(dim)
                                        }
                                        prev.copy(enabledPixelDims = current.sorted().ifEmpty { listOf(dim) })
                                    }
                                }
                            },
                            onAddCustomPixelPreset = addCustomPixelPreset,
                            onToggleShowCardBlur = { show -> scope.launch { settingsStore.update { it.copy(showCardBlur = show) } } },
                            onUpdateBlurIntensity = { intensity -> scope.launch { settingsStore.update { it.copy(blurIntensity = intensity.coerceIn(6, 40)) } } },
                            onSelectBoardZoomIndicatorMode = { mode ->
                                scope.launch { settingsStore.update { it.copy(boardZoomIndicatorMode = mode) } }
                            },
                            onToggleHideFilterSavePngButtons = { hide ->
                                scope.launch { settingsStore.update { it.copy(hideFilterSavePngButtons = hide) } }
                            },
                            onToggleDoubleReferenceCards = toggleDoubleReferenceCards,
                            onToggleReferenceBlackMargin = toggleReferenceBlackMargin,
                            onToggleHideReferenceTimer = { hide ->
                                scope.launch { settingsStore.update { it.copy(hideReferenceTimer = hide) } }
                            },
                            onUpdateRefCustomTimerSeconds = { secs ->
                                scope.launch { settingsStore.update { it.copy(refCustomTimerSeconds = secs.coerceIn(0, 3600)) } }
                            },
                            onToggleEnableFbx3dImport = { enabled ->
                                scope.launch { settingsStore.update { it.copy(enableFbx3dImport = enabled) } }
                            },
                            onToggleUltraPerformanceMode = { enabled ->
                                scope.launch { settingsStore.update { it.copy(ultraPerformanceMode = enabled) } }
                            },
                            onTogglePerfStrictCulling = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfStrictViewportCulling = enabled) } }
                            },
                            onSelectPerfDistantCompression = { level ->
                                val mappedPct = when (level.coerceIn(0, 2)) {
                                    0 -> 0
                                    1 -> 50
                                    else -> 80
                                }
                                scope.launch {
                                    settingsStore.update {
                                        it.copy(
                                            perfDistantCompressionLevel = level.coerceIn(0, 2),
                                            perfCompressionPercent = mappedPct
                                        )
                                    }
                                }
                            },
                            onUpdatePerfCompressionPercent = { pct ->
                                val clamped = pct.coerceIn(0, 100)
                                val mappedLevel = when {
                                    clamped < 20 -> 0
                                    clamped < 60 -> 1
                                    else -> 2
                                }
                                scope.launch {
                                    settingsStore.update {
                                        it.copy(
                                            perfCompressionPercent = clamped,
                                            perfDistantCompressionLevel = mappedLevel
                                        )
                                    }
                                }
                            },
                            onTogglePerfImageAntialiasing = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfImageAntialiasing = enabled) } }
                            },
                            onSelectPerfMaxTexturePx = { maxPx ->
                                scope.launch { settingsStore.update { it.copy(perfMaxTexturePx = maxPx.coerceIn(512, 2048)) } }
                            },
                            onTogglePerfPauseAnimated = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfPauseAnimatedBoardItems = enabled) } }
                            },
                            onTogglePerfForceRgb565 = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfForceRgb565 = enabled) } }
                            },
                            onTogglePerfDeferDecode = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfDeferDecodeWhileMoving = enabled) } }
                            },
                            onTogglePerfDisableEffects = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfDisableCanvasEffects = enabled) } }
                            },
                            onTogglePerfReduceAnims = { enabled ->
                                scope.launch { settingsStore.update { it.copy(perfReduceAppAnimations = enabled) } }
                            },
                            onSelectOrganizerViewMode = { mode ->
                                scope.launch { settingsStore.update { it.copy(organizerViewModeName = mode.name) } }
                            },
                            onToggleOrganizerRealAspectRatio = { enabled ->
                                scope.launch { settingsStore.update { it.copy(organizerRealAspectRatio = enabled) } }
                            },
                            onUpdateOrganizerGridCellDp = { cellDp ->
                                scope.launch { settingsStore.update { it.copy(organizerGridCellDp = cellDp.coerceIn(72f, 260f)) } }
                            },
                            onUpdateCharacterPaletteRatio = { ratio ->
                                scope.launch { settingsStore.update { it.copy(characterPaletteRatio = ratio.coerceIn(0.18f, 0.52f)) } }
                            },
                            onUpdateCharacterPanelRatio = { ratio ->
                                scope.launch { settingsStore.update { it.copy(characterPanelRatio = ratio.coerceIn(0.30f, 0.74f)) } }
                            },
                            onToggleRouletteShowDividers = { show ->
                                scope.launch { settingsStore.update { it.copy(rouletteShowDividers = show) } }
                            },
                            onSelectRouletteShape = { shape ->
                                scope.launch { settingsStore.update { it.copy(rouletteShape = shape) } }
                            },
                            onToggleRouletteSyncCardColors = { sync ->
                                scope.launch { settingsStore.update { it.copy(rouletteSyncCardColors = sync) } }
                            },
                            onToggleTabEnabled = { tab, enabled ->
                                scope.launch {
                                    settingsStore.update { prev ->
                                        val nextTabs = if (enabled) {
                                            prev.enabledTabs + tab.name
                                        } else {
                                            (prev.enabledTabs - tab.name) + StudioTab.SETTINGS.name
                                        }
                                        prev.copy(enabledTabs = nextTabs)
                                    }
                                }
                            },
                            onMoveTabOrder = moveTabOrder,
                            onRenameTab = renameTab,
                            onSaveLastSelectedTab = { tab ->
                                scope.launch { settingsStore.update { it.copy(lastSelectedTabName = tab.name) } }
                            },
                            onToggleSoundEnabled = { enabled -> scope.launch { settingsStore.update { it.copy(soundEnabled = enabled) } } },
                            onResetPreferences = { scope.launch { settingsStore.update { StudioSettings(hasChosenTabIconStyle = true) } } },
                            onTopReferencePathChanged = { topReferencePath = it },
                            onImportedFontsChanged = { importedFontsSnapshot = it },
                            externalMessage = signInErrorMessage,
                            onConsumeExternalMessage = { signInErrorMessage = null },
                            onSignOut = {},
                            onRequestSignIn = {
                                if (!isSigningIn) {
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            currentUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            signInErrorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                }
                            }
                        )
                    }
                }

                // Active full-screen studio overlays (stacked in Z-order) rendered inside root edge-to-edge Box
                overlayHost.entries.forEach { entry ->
                    key(entry.key) {
                        entry.content()
                    }
                }
                BackHandler(enabled = overlayHost.entries.isNotEmpty()) {
                    overlayHost.dismissActive()
                }

                // First-launch bottom bar icon style chooser (Asterisk vs Standard icons)
                AnimatedVisibility(
                    visible = !showLaunchWordmark && !settings.hasChosenTabIconStyle,
                    exit = fadeOut(tween(durationMillis = 240))
                ) {
                    TabIconStyleOnboardingOverlay(
                        initialUseAsterisk = settings.asteriskTabIcons,
                        onConfirm = { useAsterisk ->
                            scope.launch {
                                settingsStore.update {
                                    it.copy(
                                        asteriskTabIcons = useAsterisk,
                                        hasChosenTabIconStyle = true
                                    )
                                }
                            }
                        }
                    )
                }

                // Animated Wiggle* launch overlay in Erica One Regular with true-center spinning asterisk
                AnimatedVisibility(
                    visible = showLaunchWordmark,
                    exit = fadeOut(tween(durationMillis = 360))
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "splashAsterisk")
                    val spinAngle by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 850, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "spin"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Wiggle",
                                fontFamily = EricaOneFamily,
                                fontSize = 46.sp,
                                color = Color.White
                            )
                            EricaAsteriskIcon(
                                contentDescription = null,
                                size = 26.dp,
                                tint = Color.White,
                                rotationDeg = spinAngle,
                                selected = true,
                                modifier = Modifier.padding(start = 1.dp, bottom = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun WiggleStudioRoot(
    currentUserId: String,
    isGuestMode: Boolean,
    isSigningIn: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    settings: StudioSettings,
    hasActiveAdaptivePalette: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSaveCurrentAdaptiveTheme: () -> Unit,
    onSelectPrimaryFont: (String) -> Unit,
    onSelectSecondaryFont: (String) -> Unit,
    onSelectTimerFont: (String) -> Unit,
    timerFontFamily: FontFamily,
    onSelectLanguage: (AppLanguage?) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onSaveTabCustomTheme: (StudioTab, com.example.data.TabCustomThemeData) -> Unit = { _, _ -> },
    onResetTabCustomTheme: (StudioTab) -> Unit = {},
    onSaveNamedTheme: (String, TabCustomThemeData, String) -> Unit = { _, _, _ -> },
    onDeleteSavedTheme: (String) -> Unit = {},
    onApplySavedThemeGlobally: (TabCustomThemeData) -> Unit = {},
    onSaveCurrentAdaptiveToLibrary: (String) -> Unit = {},
    onSelectIconPack: (StudioIconPack) -> Unit = {},
    onActiveTabChanged: (StudioTab) -> Unit = {},
    onSelectUiWidthDpOverride: (Int) -> Unit,
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit,
    onToggleAnimateHeaderAsterisk: (Boolean) -> Unit = {},
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit,
    onAddCustomPixelPreset: (Int) -> Unit,
    onToggleShowCardBlur: (Boolean) -> Unit,
    onUpdateBlurIntensity: (Int) -> Unit,
    onSelectBoardZoomIndicatorMode: (BoardZoomIndicatorMode) -> Unit = {},
    onToggleHideFilterSavePngButtons: (Boolean) -> Unit = {},
    onToggleDoubleReferenceCards: (Boolean) -> Unit,
    onToggleReferenceBlackMargin: (Boolean) -> Unit,
    onToggleHideReferenceTimer: (Boolean) -> Unit,
    onUpdateRefCustomTimerSeconds: (Int) -> Unit,
    onToggleEnableFbx3dImport: (Boolean) -> Unit = {},
    onToggleUltraPerformanceMode: (Boolean) -> Unit = {},
    onTogglePerfStrictCulling: (Boolean) -> Unit = {},
    onSelectPerfDistantCompression: (Int) -> Unit = {},
    onUpdatePerfCompressionPercent: (Int) -> Unit = {},
    onTogglePerfImageAntialiasing: (Boolean) -> Unit = {},
    onSelectPerfMaxTexturePx: (Int) -> Unit = {},
    onTogglePerfPauseAnimated: (Boolean) -> Unit = {},
    onTogglePerfForceRgb565: (Boolean) -> Unit = {},
    onTogglePerfDeferDecode: (Boolean) -> Unit = {},
    onTogglePerfDisableEffects: (Boolean) -> Unit = {},
    onTogglePerfReduceAnims: (Boolean) -> Unit = {},
    onSelectOrganizerViewMode: (com.example.model.OrganizerViewMode) -> Unit = {},
    onToggleOrganizerRealAspectRatio: (Boolean) -> Unit = {},
    onUpdateOrganizerGridCellDp: (Float) -> Unit = {},
    onUpdateCharacterPaletteRatio: (Float) -> Unit = {},
    onUpdateCharacterPanelRatio: (Float) -> Unit = {},
    onToggleRouletteShowDividers: (Boolean) -> Unit,
    onSelectRouletteShape: (RouletteShapeMode) -> Unit,
    onToggleRouletteSyncCardColors: (Boolean) -> Unit,
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onMoveTabOrder: (StudioTab, Int) -> Unit,
    onRenameTab: (StudioTab, String) -> Unit,
    onSaveLastSelectedTab: (StudioTab) -> Unit = {},
    onToggleSoundEnabled: (Boolean) -> Unit,
    onResetPreferences: () -> Unit,
    onTopReferencePathChanged: (String?) -> Unit,
    onImportedFontsChanged: (List<ImportedFontItem>) -> Unit,
    externalMessage: String?,
    onConsumeExternalMessage: () -> Unit,
    onSignOut: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val viewModel: ArtSpinViewModel = viewModel(
        key = "${currentUserId}_$isGuestMode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode) {
                    LocalGuestRepository(app)
                } else {
                    runCatching {
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ArtSpinRepository(db)
                    }.getOrElse {
                        LocalGuestRepository(app)
                    }
                }
                ArtSpinViewModel(
                    repository = dataSource,
                    referenceRepository = ReferenceCardsRepository(app),
                    boardRepository = WiggleApplication.sharedBoardRepository(app),
                    textCardsRepository = TextCardsRepository(app),
                    colorPalettesRepository = ColorPalettesRepository(app),
                    sketchbookRepository = SketchbookRepository(app),
                    imageOrganizerRepository = ImageOrganizerRepository(app),
                    commissionsRepository = (app as? WiggleApplication)?.commissionsRepository
                        ?: com.example.data.CommissionsRepository(app),
                    wheelLocksStore = WheelLocksStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val charactersViewModel: CharactersViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                CharactersViewModel(CharacterCardsRepository(app))
            }
        }
    )

    val context = LocalContext.current
    val strings = LocalStudioStrings.current

    StudioSideEffectsHost(
        viewModel = viewModel,
        charactersViewModel = charactersViewModel,
        settings = settings,
        onTopReferencePathChanged = onTopReferencePathChanged,
        onImportedFontsChanged = onImportedFontsChanged
    )

    val orderedTabs = remember(settings.tabOrder) {
        val byName = StudioTab.entries.associateBy { it.name }
        normalizeTabOrder(settings.tabOrder).mapNotNull { byName[it] }
    }
    val visibleTabs = remember(orderedTabs, settings.enabledTabs) {
        orderedTabs.filter { it == StudioTab.SETTINGS || it.name in settings.enabledTabs }
    }

    val savedInitialTab = StudioTab.entries.firstOrNull { it.name == settings.lastSelectedTabName }
        ?.takeIf { it in visibleTabs }
        ?: (visibleTabs.firstOrNull { it == StudioTab.REFERENCES } ?: visibleTabs.firstOrNull() ?: StudioTab.SETTINGS)
    var currentTab by rememberSaveable { mutableStateOf(savedInitialTab) }
    LaunchedEffect(currentTab) {
        onActiveTabChanged(currentTab)
    }
    var didApplyInitialSavedTab by rememberSaveable { mutableStateOf(settings.lastSelectedTabName.isNotBlank()) }
    var userChangedTabManually by rememberSaveable { mutableStateOf(false) }

    fun navigateToTab(target: StudioTab) {
        userChangedTabManually = true
        didApplyInitialSavedTab = true
        if (target !in visibleTabs) {
            onToggleTabEnabled(target, true)
        }
        currentTab = target
        onSaveLastSelectedTab(target)
    }

    LaunchedEffect(settings.lastSelectedTabName, visibleTabs) {
        if (!didApplyInitialSavedTab && !userChangedTabManually && settings.lastSelectedTabName.isNotBlank()) {
            val saved = StudioTab.entries.firstOrNull { it.name == settings.lastSelectedTabName }
            if (saved != null && saved in visibleTabs) {
                currentTab = saved
            }
            didApplyInitialSavedTab = true
        }
    }

    val openBoardTabSeq by WiggleApplication.openBoardTabSeq.collectAsStateWithLifecycle()
    var lastHandledOpenBoardSeq by rememberSaveable { mutableStateOf(0L) }
    LaunchedEffect(openBoardTabSeq, visibleTabs) {
        if (openBoardTabSeq > lastHandledOpenBoardSeq) {
            lastHandledOpenBoardSeq = openBoardTabSeq
            if (StudioTab.BOARD in visibleTabs) {
                didApplyInitialSavedTab = true
                currentTab = StudioTab.BOARD
                onSaveLastSelectedTab(StudioTab.BOARD)
            }
        }
    }
    val pendingShareState by WiggleApplication.pendingShareImages.collectAsStateWithLifecycle()
    val pendingShareSeq = pendingShareState.first
    val pendingShareUris = pendingShareState.second
    var isBoardFullscreen by rememberSaveable { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingWheel by remember { mutableStateOf<ArtistWheel?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingRefExportCard by remember { mutableStateOf<TextCardItem?>(null) }

    val refFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) viewModel.importCustomFont(uri)
        }
    )

    val refPngExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val card = pendingRefExportCard
            pendingRefExportCard = null
            if (uri != null && card != null) {
                val latestFonts = viewModel.importedFonts.value
                scope.launch {
                    TextCardPngExporter.saveToGalleryOrUri(
                        context = context,
                        card = card,
                        importedFonts = latestFonts,
                        targetUri = uri,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { viewModel.showStudioMessage(it) }
                        .onFailure { viewModel.showStudioMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            }
        }
    )

    LaunchedEffect(visibleTabs) {
        if (currentTab !in visibleTabs) {
            val fallback = visibleTabs.firstOrNull() ?: StudioTab.SETTINGS
            currentTab = fallback
        }
    }

    if (pendingShareUris.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { WiggleApplication.consumePendingShareImages(pendingShareSeq) },
            title = { Text("${strings.shareReceiveTitle} (${pendingShareUris.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.shareReceiveSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val uris = pendingShareUris
                            WiggleApplication.consumePendingShareImages(pendingShareSeq)
                            viewModel.importBoardImages(uris)
                            navigateToTab(StudioTab.BOARD)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_target_board_button")
                    ) {
                        Text(strings.shareTargetBoard)
                    }
                    OutlinedButton(
                        onClick = {
                            val uris = pendingShareUris
                            WiggleApplication.consumePendingShareImages(pendingShareSeq)
                            viewModel.importReferenceImages(uris)
                            navigateToTab(StudioTab.REFERENCES)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_target_cards_button")
                    ) {
                        Text(strings.shareTargetCards)
                    }
                    OutlinedButton(
                        onClick = {
                            val uris = pendingShareUris
                            WiggleApplication.consumePendingShareImages(pendingShareSeq)
                            viewModel.importOrganizerPhotos(null, uris)
                            navigateToTab(StudioTab.ORGANIZER)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_target_organizer_button")
                    ) {
                        Text(strings.shareTargetOrganizer)
                    }
                    OutlinedButton(
                        onClick = {
                            val uris = pendingShareUris
                            WiggleApplication.consumePendingShareImages(pendingShareSeq)
                            charactersViewModel.addImagesFromUris(
                                uris = uris,
                                onLimitReached = { viewModel.showStudioMessage(strings.charactersMaxImagesMsg) },
                                onError = { err -> viewModel.showStudioMessage(err) }
                            )
                            navigateToTab(StudioTab.CHARACTERS)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_target_characters_button")
                    ) {
                        Text(strings.shareTargetCharacters)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { WiggleApplication.consumePendingShareImages(pendingShareSeq) },
                    modifier = Modifier.testTag("share_target_cancel_button")
                ) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    var snackbarJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun showBriefSnackbar(message: String) {
        snackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarJob = scope.launch {
            val dismissTimer = launch {
                kotlinx.coroutines.delay(1800L)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            try {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = androidx.compose.material3.SnackbarDuration.Indefinite
                )
            } finally {
                dismissTimer.cancel()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            showBriefSnackbar(message)
        }
    }

    LaunchedEffect(externalMessage) {
        if (!externalMessage.isNullOrBlank()) {
            showBriefSnackbar(externalMessage)
            onConsumeExternalMessage()
        }
    }

    val homeTab = visibleTabs.firstOrNull() ?: StudioTab.SETTINGS
    if (currentTab == StudioTab.BOARD && isBoardFullscreen) {
        BackHandler { isBoardFullscreen = false }
    } else if (settings.isAppFullscreen) {
        BackHandler { onToggleAppFullscreen(false) }
    } else if (currentTab != homeTab) {
        BackHandler { navigateToTab(homeTab) }
    }

    if (showCreateDialog) {
        WheelEditorDialog(
            initialWheel = null,
            onDismiss = { showCreateDialog = false },
            onSave = { title, category, words, wordColors, palette ->
                viewModel.createWheel(title, category, words, wordColors, palette)
                showCreateDialog = false
            }
        )
    }

    if (editingWheel != null) {
        val target = editingWheel!!
        WheelEditorDialog(
            initialWheel = target,
            onDismiss = { editingWheel = null },
            onSave = { title, category, words, wordColors, palette ->
                viewModel.updateWheel(target.id, title, category, words, wordColors, palette)
                editingWheel = null
            }
        )
    }

    PracticeTimerSheetHost(
        viewModel = viewModel,
        timerFontFamily = timerFontFamily
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val hideChrome = currentTab == StudioTab.BOARD && isBoardFullscreen

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (hideChrome) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !hideChrome) {
                    WiggleStudioBottomBar(
                        tabs = visibleTabs,
                        currentTab = currentTab,
                        settings = settings,
                        strings = strings,
                        onSelectTab = { navigateToTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            val supportsExternalImageDrop = currentTab == StudioTab.REFERENCES ||
                currentTab == StudioTab.BOARD ||
                currentTab == StudioTab.SKETCHBOOK ||
                currentTab == StudioTab.ORGANIZER ||
                currentTab == StudioTab.CHARACTERS
            val isExternalDragHovering = com.example.ui.components.rememberExternalImageDropHoverState(
                enabled = supportsExternalImageDrop,
                onImagesDropped = { uris ->
                    if (uris.isEmpty()) return@rememberExternalImageDropHoverState
                    when (currentTab) {
                        StudioTab.REFERENCES -> viewModel.importReferenceImages(uris)
                        StudioTab.BOARD -> viewModel.importBoardImages(uris)
                        StudioTab.SKETCHBOOK -> {
                            val targetBookId = (viewModel.sketchbookViewState.value.openedBookId
                                ?: viewModel.activeSketchbookId.value)
                                .orEmpty()
                                .ifBlank { viewModel.sketchbooks.value.firstOrNull()?.id.orEmpty() }
                            if (targetBookId.isNotBlank()) {
                                viewModel.addSketchbookPagesFromUris(targetBookId, uris)
                            }
                        }
                        StudioTab.ORGANIZER -> viewModel.importOrganizerPhotos(null, uris)
                        StudioTab.CHARACTERS -> charactersViewModel.addImagesFromUris(
                            uris = uris,
                            onLimitReached = { viewModel.showStudioMessage(strings.charactersMaxImagesMsg) },
                            onError = { err -> viewModel.showStudioMessage(err) }
                        )
                        else -> Unit
                    }
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val reduceAnims = settings.ultraPerformanceMode && settings.perfReduceAppAnimations
                HeaderTranslucentAsteriskWatermark(
                    visible = settings.showHeaderAsteriskWatermark && !hideChrome && currentTab != StudioTab.BOARD,
                    tint = MaterialTheme.colorScheme.primary,
                    alpha = 0.095f,
                    animate = settings.animateHeaderAsteriskWatermark && !reduceAnims,
                    modifier = Modifier
                        .size(340.dp)
                        .align(Alignment.TopStart)
                        .offset(x = (-90).dp, y = (-80).dp)
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && !hideChrome) {
                        WiggleStudioSideRail(
                            tabs = visibleTabs,
                            currentTab = currentTab,
                            settings = settings,
                            strings = strings,
                            onSelectTab = { navigateToTab(it) },
                            modifier = Modifier.zIndex(2f)
                        )
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reduceAnims) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                fadeIn(tween(75)) togetherWith fadeOut(tween(55))
                            }
                        },
                        label = "studioTabAnimatedContent",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (currentTab == StudioTab.SKETCHBOOK) Modifier else Modifier.clipToBounds())
                    ) { tab ->
                        when (tab) {
                            StudioTab.ROULETTE -> RouletteTabHost(
                                viewModel = viewModel,
                                settings = settings,
                                onOpenNewWheel = { showCreateDialog = true },
                                onEditWheel = { editingWheel = it }
                            )

                            StudioTab.REFERENCES -> ReferencesTabHost(
                                viewModel = viewModel,
                                settings = settings,
                                timerFontFamily = timerFontFamily,
                                onImportCustomFont = {
                                    refFontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "*/*"))
                                },
                                onLaunchLegacyPngExport = { card ->
                                    pendingRefExportCard = card
                                    refPngExportLauncher.launch("wiggle_texto_${System.currentTimeMillis()}.png")
                                }
                            )

                            StudioTab.BOARD -> BoardTabHost(
                                viewModel = viewModel,
                                settings = settings,
                                isFullscreen = isBoardFullscreen,
                                onToggleFullscreen = { isBoardFullscreen = !isBoardFullscreen }
                            )

                            StudioTab.TEXTO -> TextoTabHost(
                                viewModel = viewModel,
                                settings = settings
                            )

                            StudioTab.CHARACTERS -> CharactersTabHost(
                                viewModel = viewModel,
                                charactersViewModel = charactersViewModel,
                                settings = settings,
                                onUpdateCharacterPaletteRatio = onUpdateCharacterPaletteRatio,
                                onUpdateCharacterPanelRatio = onUpdateCharacterPanelRatio
                            )

                            StudioTab.COLOR -> ColorTabHost(
                                viewModel = viewModel,
                                settings = settings
                            )

                            StudioTab.SKETCHBOOK -> SketchbookTabHost(
                                viewModel = viewModel,
                                settings = settings,
                                onImportCustomFont = {
                                    refFontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "*/*"))
                                }
                            )

                            StudioTab.ORGANIZER -> OrganizerTabHost(
                                viewModel = viewModel,
                                charactersViewModel = charactersViewModel,
                                settings = settings,
                                visibleTabs = visibleTabs,
                                onSelectOrganizerViewMode = onSelectOrganizerViewMode,
                                onToggleOrganizerRealAspectRatio = onToggleOrganizerRealAspectRatio,
                                onUpdateOrganizerGridCellDp = onUpdateOrganizerGridCellDp,
                                onToggleTabEnabled = onToggleTabEnabled,
                                onNavigateToTab = { navigateToTab(it) }
                            )

                            StudioTab.COMMISSIONS -> CommissionsTabHost(
                                viewModel = viewModel
                            )

                            StudioTab.SETTINGS -> SettingsTabHost(
                                viewModel = viewModel,
                                charactersViewModel = charactersViewModel,
                                settings = settings,
                                isGuestMode = isGuestMode,
                                isSigningIn = isSigningIn,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                hasActiveAdaptivePalette = hasActiveAdaptivePalette,
                                onSelectTheme = onSelectTheme,
                                onSaveCurrentAdaptiveTheme = onSaveCurrentAdaptiveTheme,
                                onSelectPrimaryFont = onSelectPrimaryFont,
                                onSelectSecondaryFont = onSelectSecondaryFont,
                                onSelectTimerFont = onSelectTimerFont,
                                onSelectLanguage = onSelectLanguage,
                                onToggleAppFullscreen = onToggleAppFullscreen,
                                onToggleKeepScreenOn = onToggleKeepScreenOn,
                                onSaveTabCustomTheme = onSaveTabCustomTheme,
                                onResetTabCustomTheme = onResetTabCustomTheme,
                                onSaveNamedTheme = onSaveNamedTheme,
                                onDeleteSavedTheme = onDeleteSavedTheme,
                                onApplySavedThemeGlobally = onApplySavedThemeGlobally,
                                onSaveCurrentAdaptiveToLibrary = onSaveCurrentAdaptiveToLibrary,
                                onSelectIconPack = onSelectIconPack,
                                onSelectUiWidthDpOverride = onSelectUiWidthDpOverride,
                                onToggleHideTabLabels = onToggleHideTabLabels,
                                onToggleAsteriskTabIcons = onToggleAsteriskTabIcons,
                                onToggleAsteriskRoulettePointer = onToggleAsteriskRoulettePointer,
                                onToggleHeaderAsteriskWatermark = onToggleHeaderAsteriskWatermark,
                                onToggleAnimateHeaderAsterisk = onToggleAnimateHeaderAsterisk,
                                onToggleShowCardPixelation = onToggleShowCardPixelation,
                                onTogglePixelDimPreset = onTogglePixelDimPreset,
                                onAddCustomPixelPreset = onAddCustomPixelPreset,
                                onToggleShowCardBlur = onToggleShowCardBlur,
                                onUpdateBlurIntensity = onUpdateBlurIntensity,
                                onSelectBoardZoomIndicatorMode = onSelectBoardZoomIndicatorMode,
                                onToggleHideFilterSavePngButtons = onToggleHideFilterSavePngButtons,
                                onToggleDoubleReferenceCards = onToggleDoubleReferenceCards,
                                onToggleReferenceBlackMargin = onToggleReferenceBlackMargin,
                                onToggleHideReferenceTimer = onToggleHideReferenceTimer,
                                onUpdateRefCustomTimerSeconds = onUpdateRefCustomTimerSeconds,
                                onToggleEnableFbx3dImport = onToggleEnableFbx3dImport,
                                onToggleUltraPerformanceMode = onToggleUltraPerformanceMode,
                                onTogglePerfStrictCulling = onTogglePerfStrictCulling,
                                onSelectPerfDistantCompression = onSelectPerfDistantCompression,
                                onUpdatePerfCompressionPercent = onUpdatePerfCompressionPercent,
                                onTogglePerfImageAntialiasing = onTogglePerfImageAntialiasing,
                                onSelectPerfMaxTexturePx = onSelectPerfMaxTexturePx,
                                onTogglePerfPauseAnimated = onTogglePerfPauseAnimated,
                                onTogglePerfForceRgb565 = onTogglePerfForceRgb565,
                                onTogglePerfDeferDecode = onTogglePerfDeferDecode,
                                onTogglePerfDisableEffects = onTogglePerfDisableEffects,
                                onTogglePerfReduceAnims = onTogglePerfReduceAnims,
                                onToggleRouletteShowDividers = onToggleRouletteShowDividers,
                                onSelectRouletteShape = onSelectRouletteShape,
                                onToggleRouletteSyncCardColors = onToggleRouletteSyncCardColors,
                                onToggleTabEnabled = onToggleTabEnabled,
                                onMoveTabOrder = onMoveTabOrder,
                                onRenameTab = onRenameTab,
                                onToggleSoundEnabled = onToggleSoundEnabled,
                                onResetPreferences = onResetPreferences,
                                onSignOut = onSignOut,
                                onRequestSignIn = onRequestSignIn
                            )
                        }
                    }
                }
                com.example.ui.components.ExternalImageDropOverlay(
                    visible = isExternalDragHovering,
                    label = strings.dropImagesHereHint,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f)
                )
            }
        }
    }
}

@Composable
private fun StudioSideEffectsHost(
    viewModel: ArtSpinViewModel,
    charactersViewModel: CharactersViewModel,
    settings: StudioSettings,
    onTopReferencePathChanged: (String?) -> Unit,
    onImportedFontsChanged: (List<ImportedFontItem>) -> Unit
) {
    val context = LocalContext.current
    val charactersState by charactersViewModel.state.collectAsStateWithLifecycle()
    val referenceCards by viewModel.referenceCards.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()

    LaunchedEffect(charactersState.libraries) {
        val allChars = charactersState.libraries
            .flatMap { it.cards }
            .map { it.id to it.name }
        viewModel.syncCharacterRefLibraries(allChars)
    }

    val topRefPath = referenceCards.firstOrNull()?.filePath
    LaunchedEffect(topRefPath) {
        onTopReferencePathChanged(topRefPath)
    }

    LaunchedEffect(importedFonts) {
        onImportedFontsChanged(importedFonts)
    }

    val warmedMainRefPaths = remember { HashSet<String>() }
    val refContentSignature = remember(referenceCards) {
        referenceCards.take(10).map { "${it.id}|${it.filePath}|${it.secondaryFilePath.orEmpty()}" }
    }

    LaunchedEffect(refContentSignature, settings.ultraPerformanceMode, settings.perfDisableCanvasEffects) {
        if (referenceCards.isEmpty() || (settings.ultraPerformanceMode && settings.perfDisableCanvasEffects)) {
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(220L)
        val loader = context.imageLoader
        val memCache = loader.memoryCache
        fun enqueueRefWarm(path: String) {
            if (path.isBlank() || !warmedMainRefPaths.add(path)) return
            val key = "ref_${path}_960"
            if (memCache?.get(coil.memory.MemoryCache.Key(key)) != null) return
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(File(path))
                    .size(960)
                    .precision(Precision.INEXACT)
                    .memoryCacheKey(key)
                    .crossfade(false)
                    .build()
            )
        }
        referenceCards.take(4).forEach { card ->
            if (card.textCard == null) enqueueRefWarm(card.filePath)
            card.secondaryFilePath?.let(::enqueueRefWarm)
        }
        val remaining = referenceCards.drop(4).take(6)
        if (remaining.isNotEmpty()) {
            kotlinx.coroutines.delay(900L)
            remaining.forEach { card ->
                if (card.textCard == null) enqueueRefWarm(card.filePath)
                card.secondaryFilePath?.let(::enqueueRefWarm)
            }
        }
        if (warmedMainRefPaths.size > 160) warmedMainRefPaths.clear()
    }

    val systemDarkForPrewarm = isSystemInDarkTheme()
    LaunchedEffect(refContentSignature, settings.themeMode, systemDarkForPrewarm) {
        if (settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO ||
            settings.themeMode == AppThemeMode.ADAPTIVE_CARD ||
            settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT
        ) {
            kotlinx.coroutines.delay(450L)
            val light = settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
                (settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO && !systemDarkForPrewarm)
            withContext(Dispatchers.IO) {
                referenceCards.take(4).forEach { card ->
                    extractAdaptiveCardPalette(card.filePath, lightMode = light)
                    kotlinx.coroutines.yield()
                }
            }
        }
    }
}

@Composable
private fun PracticeTimerSheetHost(
    viewModel: ArtSpinViewModel,
    timerFontFamily: FontFamily
) {
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    PracticeTimerSheet(
        state = timerState,
        timerFontFamily = timerFontFamily,
        onSelectDuration = viewModel::selectTimerDuration,
        onToggleRunning = viewModel::toggleTimerRunning,
        onAddMinute = viewModel::addOneMinuteToTimer,
        onComplete = viewModel::completePracticeSession,
        onDismiss = viewModel::dismissPracticeTimer
    )
}

@Composable
private fun RouletteTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings,
    onOpenNewWheel: () -> Unit,
    onEditWheel: (ArtistWheel) -> Unit
) {
    val wheelsState by viewModel.wheelsState.collectAsStateWithLifecycle()
    val selectedWheelId by viewModel.selectedWheelId.collectAsStateWithLifecycle()
    val lastWinningWord by viewModel.lastWinningWord.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val lockedWordsByWheel by viewModel.lockedWordsByWheel.collectAsStateWithLifecycle()
    val autoLockAfterSpin by viewModel.autoLockAfterSpin.collectAsStateWithLifecycle()
    val referenceCards by viewModel.referenceCards.collectAsStateWithLifecycle()

    val topRefPath = referenceCards.firstOrNull()?.filePath
    val activeWheelWordCount = (wheelsState as? UiState.Success)?.data?.let { list ->
        (list.firstOrNull { it.id == selectedWheelId } ?: list.firstOrNull())?.words?.size
    } ?: 12
    var rouletteSyncedColors by remember { mutableStateOf<List<Color>?>(null) }

    LaunchedEffect(settings.rouletteSyncCardColors, topRefPath, activeWheelWordCount) {
        if (settings.rouletteSyncCardColors && !topRefPath.isNullOrBlank()) {
            val hexes = extractTopCardRouletteColors(
                filePath = topRefPath,
                count = activeWheelWordCount.coerceAtLeast(12)
            )
            rouletteSyncedColors = hexes.mapNotNull { it.toComposeColorOrNull() }.takeIf { it.isNotEmpty() }
        } else {
            rouletteSyncedColors = null
        }
    }

    RouletteScreen(
        wheelsState = wheelsState,
        selectedWheelId = selectedWheelId,
        lastWinningWord = lastWinningWord,
        isSpinning = isSpinning,
        lockedWordsByWheel = lockedWordsByWheel,
        autoLockAfterSpin = autoLockAfterSpin,
        useAsteriskPointer = settings.asteriskRoulettePointer,
        showDividers = settings.rouletteShowDividers,
        wheelShape = settings.rouletteShape,
        syncedSliceColors = rouletteSyncedColors,
        onSelectWheel = viewModel::selectWheel,
        onSpinStarted = viewModel::onSpinStarted,
        onSpinCompleted = viewModel::onSpinCompleted,
        onAddWord = viewModel::addWordToWheel,
        onUpdateWordColor = viewModel::updateWordColor,
        onRemoveWord = viewModel::removeWordFromWheel,
        onShuffleWords = viewModel::shuffleWheelWords,
        onToggleAutoLock = viewModel::toggleAutoLockAfterSpin,
        onToggleWordLock = viewModel::toggleWordLocked,
        onUnlockAllWords = viewModel::unlockAllWords,
        onSaveQuickPractice = viewModel::saveQuickPractice,
        onStartPracticeTimer = { wheel, prompt ->
            viewModel.openPracticeTimer(wheel, prompt, minutes = 10)
        },
        onOpenNewWheel = onOpenNewWheel,
        onEditWheel = onEditWheel,
        onDuplicateWheel = { wheelId ->
            (wheelsState as? UiState.Success)?.data?.firstOrNull { it.id == wheelId }?.let { wheel ->
                viewModel.duplicateWheel(wheel)
            }
        },
        onDeleteWheel = viewModel::deleteWheel,
        onRestoreStarters = viewModel::restoreStarterDecks
    )
}

@Composable
private fun ReferencesTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings,
    timerFontFamily: FontFamily,
    onImportCustomFont: () -> Unit,
    onLaunchLegacyPngExport: (TextCardItem) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val scope = rememberCoroutineScope()
    val referenceCards by viewModel.referenceCards.collectAsStateWithLifecycle()
    val referenceStacks by viewModel.referenceStacks.collectAsStateWithLifecycle()
    val activeReferenceStack by viewModel.activeReferenceStack.collectAsStateWithLifecycle()
    val refSessionState by viewModel.refSessionState.collectAsStateWithLifecycle()
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val textCards by viewModel.textCards.collectAsStateWithLifecycle()
    val textLibraries by viewModel.textLibraries.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val isPinterestImporting by viewModel.isPinterestImporting.collectAsStateWithLifecycle()
    val pinterestImportProgress by viewModel.pinterestImportProgress.collectAsStateWithLifecycle()

    ReferenceStackScreen(
        cards = referenceCards,
        stacks = referenceStacks,
        activeStack = activeReferenceStack,
        sessionState = refSessionState,
        timerFontFamily = timerFontFamily,
        showPixelationToggle = settings.showCardPixelation,
        showBlurToggle = settings.showCardBlur,
        hideFilterSavePngButtons = settings.hideFilterSavePngButtons,
        enableDoubleReferenceCards = settings.enableDoubleReferenceCards,
        showReferenceBlackMargin = settings.showReferenceBlackMargin,
        hideTimer = settings.hideReferenceTimer,
        customTimerSeconds = settings.refCustomTimerSeconds,
        showFbxImport = settings.enableFbx3dImport,
        importedFonts = importedFonts,
        enabledPixelDims = settings.enabledPixelDims,
        boards = boards,
        onImportUris = viewModel::importReferenceImages,
        onAddYouTubeCard = viewModel::addReferenceYouTubeCard,
        onSetSecondaryImage = viewModel::setReferenceCardSecondaryImage,
        onClearSecondaryImage = viewModel::clearReferenceCardSecondaryImage,
        onSetCardDualViewMode = viewModel::setReferenceCardDualViewMode,
        onSavePaneFraming = viewModel::saveReferenceCardPaneFraming,
        onNextCard = { viewModel.nextReferenceCard(fromTimerAutoAdvance = false) },
        onPreviousCard = viewModel::previousReferenceCard,
        onShuffleCards = viewModel::shuffleReferenceCards,
        onReorderCardsById = viewModel::reorderReferenceCardsById,
        onDeleteCard = viewModel::deleteReferenceCard,
        onSelectInterval = viewModel::selectReferenceInterval,
        onToggleRunning = viewModel::toggleReferenceTimerRunning,
        onToggleGrayscale = viewModel::toggleReferenceGrayscale,
        onToggleMirror = viewModel::toggleReferenceMirror,
        onRotateRight = viewModel::rotateReferenceRight,
        onCyclePixelMode = { viewModel.cycleReferencePixelMode(settings.enabledPixelDims) },
        onCycleCardPixelMode = { cardId -> viewModel.cycleReferencePixelMode(settings.enabledPixelDims, cardId) },
        onToggleBlur = { viewModel.toggleReferenceBlur(null, settings.blurIntensity.toFloat()) },
        onToggleCardBlur = { cardId -> viewModel.toggleReferenceBlur(cardId, settings.blurIntensity.toFloat()) },
        onSelectStack = viewModel::selectReferenceStack,
        onCreateStack = viewModel::createReferenceStack,
        onRenameStack = viewModel::renameReferenceStack,
        onDuplicateStack = viewModel::duplicateReferenceStack,
        onDeleteStack = viewModel::deleteReferenceStack,
        onSendStackToBoard = {
            val filePaths = referenceCards
                .filterNot { it.isYouTubeCard }
                .map { it.filePath }
                .filter { it.isNotBlank() && com.example.data.FileMetaCache.exists(it) }
            if (filePaths.isNotEmpty()) {
                viewModel.importImagesToBoard(filePaths)
            }
            referenceCards
                .filter { it.isYouTubeCard }
                .forEach { yt ->
                    yt.youtubeVideoId?.let { vid ->
                        viewModel.addBoardYouTubeVideo(vid, yt.label)
                    }
                }
        },
        onSendCardToBoard = { card ->
            if (card.isYouTubeCard && !card.youtubeVideoId.isNullOrBlank()) {
                viewModel.addBoardYouTubeVideo(card.youtubeVideoId, card.label)
            } else if (card.filePath.isNotBlank() && com.example.data.FileMetaCache.exists(card.filePath)) {
                viewModel.importImagesToBoard(listOf(card.filePath))
            } else if (card.textCard != null) {
                viewModel.importTextCardsToBoard(context, listOf(card.textCard))
            }
        },
        onImportCustomFont = onImportCustomFont,
        onImportGoogleFont = viewModel::importGoogleFont,
        onDeleteImportedFont = viewModel::deleteCustomFont,
        onImportTextBgImage = viewModel::importTextCardBackgroundImage,
        onImportTextBgFromFile = viewModel::importFileAsTextCardBackground,
        onExportTextCardPng = { card ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                scope.launch {
                    TextCardPngExporter.saveToGalleryOrUri(
                        context = context,
                        card = card,
                        importedFonts = importedFonts,
                        targetUri = null,
                        successMessage = strings.pngExportSuccessMsg
                    )
                        .onSuccess { viewModel.showStudioMessage(it) }
                        .onFailure { viewModel.showStudioMessage(it.localizedMessage ?: strings.pngExportErrorMsg) }
                }
            } else {
                onLaunchLegacyPngExport(card)
            }
        },
        savedTextCards = remember(textCards, textLibraries) {
            val seen = LinkedHashMap<String, com.example.model.TextCardItem>()
            textCards.forEach { seen.putIfAbsent(it.id, it) }
            textLibraries.forEach { lib ->
                lib.cards.forEach { seen.putIfAbsent(it.id, it) }
            }
            seen.values.toList()
        },
        onAddTextCard = viewModel::addReferenceTextCard,
        onImportExistingTextCards = { picked ->
            viewModel.importTextCardsToReferenceStack(context, picked)
        },
        onUpdateTextCard = viewModel::updateReferenceTextCard,
        onSendTextCardToTextTab = viewModel::sendReferenceTextCardToTextTab,
        isPinterestImporting = isPinterestImporting,
        pinterestImportProgress = pinterestImportProgress,
        onImportPinterestBoard = { url, onDone ->
            viewModel.importPinterestBoardToReferences(url, context.cacheDir, onDone)
        },
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun BoardTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val activeBoard by viewModel.activeBoard.collectAsStateWithLifecycle()
    val canBoardUndo by viewModel.canBoardUndo.collectAsStateWithLifecycle()
    val canBoardRedo by viewModel.canBoardRedo.collectAsStateWithLifecycle()
    val isPinterestImporting by viewModel.isPinterestImporting.collectAsStateWithLifecycle()
    val pinterestImportProgress by viewModel.pinterestImportProgress.collectAsStateWithLifecycle()

    PureRefBoardScreen(
        boards = boards,
        activeBoard = activeBoard,
        isFullscreen = isFullscreen,
        canUndo = canBoardUndo,
        canRedo = canBoardRedo,
        onToggleFullscreen = onToggleFullscreen,
        onUndo = viewModel::undoBoard,
        onRedo = viewModel::redoBoard,
        onRecordDragSnapshot = viewModel::recordBoardDragSnapshot,
        onCancelDragSnapshot = viewModel::cancelBoardDragSnapshot,
        onSelectBoard = viewModel::selectBoard,
        onCreateBoard = viewModel::createBoard,
        onRenameBoard = viewModel::renameBoard,
        onDuplicateBoard = viewModel::duplicateBoard,
        onDeleteBoard = viewModel::deleteBoard,
        onImportUris = viewModel::importBoardImages,
        onAddYouTubeVideo = viewModel::addBoardYouTubeVideo,
        onSetItemPosition = viewModel::setBoardItemPosition,
        onMoveSelectionBy = viewModel::moveBoardSelectionBy,
        onMoveGroupBy = viewModel::moveBoardGroupBy,
        onResizeItemBy = viewModel::resizeBoardItemBy,
        onSetNotePosition = viewModel::setBoardNotePosition,
        onResizeNoteBy = viewModel::resizeBoardNoteBy,
        onPersistBoard = viewModel::persistBoard,
        onBringItemToFront = viewModel::bringBoardItemToFront,
        onToggleMirror = viewModel::toggleBoardItemMirror,
        onRotateItem = viewModel::rotateBoardItem,
        onSetItemRotation = viewModel::setBoardItemRotation,
        onSetItemAspectRatio = viewModel::setBoardItemAspectRatio,
        onSetItemCrop = viewModel::setBoardItemCrop,
        onCompressItemImage = viewModel::compressBoardItemImage,
        onToggleGrayscale = viewModel::toggleBoardItemGrayscale,
        onSetItemOpacity = viewModel::setBoardItemOpacity,
        onToggleLock = viewModel::toggleBoardItemLock,
        onToggleLockAll = viewModel::toggleLockAllBoardImages,
        onDuplicateItems = viewModel::duplicateBoardItems,
        onDeleteItem = viewModel::deleteBoardItem,
        onDeleteSelection = viewModel::deleteBoardSelection,
        onAddNote = viewModel::addBoardNote,
        onUpdateNote = viewModel::updateBoardNote,
        onBringNoteToFront = viewModel::bringBoardNoteToFront,
        onToggleNoteLock = viewModel::toggleBoardNoteLock,
        onDeleteNote = viewModel::deleteBoardNote,
        onGroupSelection = viewModel::groupBoardSelection,
        onUpdateGroup = viewModel::updateBoardGroup,
        onToggleGroupLock = viewModel::toggleBoardGroupLock,
        onUngroup = viewModel::ungroupBoardGroup,
        onArrangeGrid = viewModel::arrangeBoardGrid,
        onCyclePixelDim = { id -> viewModel.cycleBoardItemPixelDim(id, settings.enabledPixelDims) },
        showCardBlur = settings.showCardBlur,
        hideFilterSavePngButtons = settings.hideFilterSavePngButtons,
        boardZoomIndicatorMode = settings.boardZoomIndicatorMode,
        showFbxImport = settings.enableFbx3dImport,
        ultraPerformanceMode = settings.ultraPerformanceMode,
        perfStrictViewportCulling = settings.perfStrictViewportCulling,
        perfDistantCompressionLevel = settings.perfDistantCompressionLevel,
        perfCompressionPercent = settings.perfCompressionPercent,
        perfImageAntialiasing = settings.perfImageAntialiasing,
        perfMaxTexturePx = settings.perfMaxTexturePx,
        perfPauseAnimatedBoardItems = settings.perfPauseAnimatedBoardItems,
        perfForceRgb565 = settings.perfForceRgb565,
        perfDeferDecodeWhileMoving = settings.perfDeferDecodeWhileMoving,
        perfDisableCanvasEffects = settings.perfDisableCanvasEffects,
        onToggleBlur = { id -> viewModel.toggleBoardItemBlur(id, settings.blurIntensity.toFloat()) },
        onSetItemBlur = viewModel::setBoardItemBlur,
        defaultBlurIntensity = settings.blurIntensity.toFloat(),
        onSendBoardToCards = {
            val filePaths = activeBoard.items
                .filterNot { it.isYouTubeCard }
                .map { it.filePath }
                .filter { it.isNotBlank() && com.example.data.FileMetaCache.exists(it) }
            if (filePaths.isNotEmpty()) {
                viewModel.importImagesToReferenceStack(filePaths)
            }
            activeBoard.items
                .filter { it.isYouTubeCard }
                .forEach { ytItem ->
                    ytItem.youtubeVideoId?.let { vid ->
                        viewModel.addReferenceYouTubeCard(vid, ytItem.youtubeTitle)
                    }
                }
        },
        getSavedViewport = viewModel::getBoardViewport,
        onSaveViewport = viewModel::saveBoardViewport,
        isPinterestImporting = isPinterestImporting,
        pinterestImportProgress = pinterestImportProgress,
        onImportPinterestBoard = { url, cx, cy, onDone ->
            viewModel.importPinterestBoardToBoard(url, context.cacheDir, cx, cy, onDone)
        },
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun TextoTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings
) {
    val context = LocalContext.current
    val textCards by viewModel.textCards.collectAsStateWithLifecycle()
    val presentationSlides by viewModel.presentationSlides.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val collageCardIds by viewModel.collageCardIds.collectAsStateWithLifecycle()
    val textLibraries by viewModel.textLibraries.collectAsStateWithLifecycle()
    val activeTextLibrary by viewModel.activeTextLibrary.collectAsStateWithLifecycle()
    val referenceStacks by viewModel.referenceStacks.collectAsStateWithLifecycle()
    val boards by viewModel.boards.collectAsStateWithLifecycle()

    TextoScreen(
        cards = textCards,
        presentationSlides = presentationSlides,
        importedFonts = importedFonts,
        collageCardIds = collageCardIds,
        libraries = textLibraries,
        activeLibrary = activeTextLibrary,
        referenceStacks = referenceStacks,
        boards = boards,
        enabledPixelDims = settings.enabledPixelDims,
        onSelectLibrary = viewModel::selectTextLibrary,
        onCreateLibrary = viewModel::createTextLibrary,
        onRenameLibrary = viewModel::renameTextLibrary,
        onDuplicateLibrary = viewModel::duplicateTextLibrary,
        onDeleteLibrary = viewModel::deleteTextLibrary,
        onAddCard = viewModel::addTextCard,
        onUpdateCard = viewModel::updateTextCard,
        onDuplicateCard = viewModel::duplicateTextCard,
        onDeleteCard = viewModel::deleteTextCard,
        onReorderCards = viewModel::reorderTextCards,
        onAddSlide = viewModel::addPresentationSlide,
        onUpdateSlide = viewModel::updatePresentationSlide,
        onDuplicateSlide = viewModel::duplicatePresentationSlide,
        onDeleteSlide = viewModel::deletePresentationSlide,
        onMoveSlide = viewModel::movePresentationSlide,
        onApplySharedText = viewModel::applySharedTextToCards,
        onAdjustCollageTextSizes = viewModel::adjustCollageTextSizes,
        onAdjustCollageShapeScales = viewModel::adjustCollageShapeScales,
        onToggleCardInCollage = viewModel::toggleCardInCollage,
        onSetCollageSlotCard = viewModel::setCollageSlotCard,
        onImportCustomFont = viewModel::importCustomFont,
        onImportGoogleFont = viewModel::importGoogleFont,
        onDeleteCustomFont = viewModel::deleteCustomFont,
        onImportBackgroundImage = viewModel::importTextCardBackgroundImage,
        onImportBackgroundFromFile = viewModel::importFileAsTextCardBackground,
        onImportTextCardsToBoard = { cardsToSend ->
            viewModel.importTextCardsToBoard(context, cardsToSend)
        },
        onImportTextCardsToReferenceStack = { cardsToSend ->
            viewModel.importTextCardsToReferenceStack(context, cardsToSend)
        },
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun CharactersTabHost(
    viewModel: ArtSpinViewModel,
    charactersViewModel: CharactersViewModel,
    settings: StudioSettings,
    onUpdateCharacterPaletteRatio: (Float) -> Unit,
    onUpdateCharacterPanelRatio: (Float) -> Unit
) {
    val strings = LocalStudioStrings.current
    val charactersState by charactersViewModel.state.collectAsStateWithLifecycle()
    val characterRefLibraries by viewModel.characterRefLibraries.collectAsStateWithLifecycle()
    val organizerFolders by viewModel.organizerFolders.collectAsStateWithLifecycle()
    val organizerItems by viewModel.organizerItems.collectAsStateWithLifecycle()

    CharactersScreen(
        state = charactersState,
        onSelectCard = charactersViewModel::selectCard,
        onReorderCardsById = charactersViewModel::reorderCardsById,
        onNextCard = charactersViewModel::nextCard,
        onPreviousCard = charactersViewModel::previousCard,
        onCreateCard = charactersViewModel::createNewCard,
        onSaveToLibrary = charactersViewModel::saveSnapshotToLibrary,
        onDeleteCard = charactersViewModel::deleteCard,
        onRandomizePalette = charactersViewModel::randomizePalette,
        onApplyExtractedPalette = charactersViewModel::applyExtractedPalette,
        onAddColor = charactersViewModel::addColorSwatch,
        onRemoveColor = charactersViewModel::removeColorSwatch,
        onToggleLockColor = charactersViewModel::toggleLockSwatch,
        onUpdateColorHex = charactersViewModel::updateSwatchHex,
        onMoveColor = charactersViewModel::moveSwatch,
        onUpdateName = charactersViewModel::updateName,
        onUpdateDescription = charactersViewModel::updateDescription,
        onAddImageUris = { uris ->
            charactersViewModel.addImagesFromUris(
                uris = uris,
                onLimitReached = { viewModel.showStudioMessage(strings.charactersMaxImagesMsg) },
                onError = { err -> viewModel.showStudioMessage(err) }
            )
        },
        onReplaceImageAtIndex = { idx, uri ->
            charactersViewModel.replaceImageAtIndex(idx, uri) { err ->
                viewModel.showStudioMessage(err)
            }
        },
        onSelectActiveImage = charactersViewModel::selectActiveImage,
        onStepActiveImage = charactersViewModel::stepActiveImage,
        onRemoveImageAtIndex = charactersViewModel::removeImageAtIndex,
        onSelectLibrary = charactersViewModel::selectLibrary,
        onCreateLibrary = charactersViewModel::createLibrary,
        onRenameLibrary = charactersViewModel::renameLibrary,
        onDuplicateLibrary = charactersViewModel::duplicateLibrary,
        onDeleteLibrary = charactersViewModel::deleteLibrary,
        onShowMessage = viewModel::showStudioMessage,
        characterRefLibraries = characterRefLibraries,
        organizerFolders = organizerFolders,
        organizerItems = organizerItems,
        onCreateCharRefTag = viewModel::createCharacterRefTag,
        onDeleteCharRefTag = viewModel::deleteCharacterRefTag,
        onAddCharRefPhotos = viewModel::addCharacterRefPhotos,
        onAddCharRefFromOrganizer = viewModel::addCharacterRefFromOrganizerItems,
        onToggleCharRefTag = viewModel::toggleCharacterRefTag,
        onDeleteCharRefItem = viewModel::deleteCharacterRefItem,
        onSaveImageFraming = charactersViewModel::updateImageFraming,
        paletteRatio = settings.characterPaletteRatio,
        onPaletteRatioChange = onUpdateCharacterPaletteRatio,
        panelRatio = settings.characterPanelRatio,
        onPanelRatioChange = onUpdateCharacterPanelRatio
    )
}

@Composable
private fun ColorTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings
) {
    val savedPalettes by viewModel.savedPalettes.collectAsStateWithLifecycle()
    val colorLibraries by viewModel.colorLibraries.collectAsStateWithLifecycle()
    val activeColorLibrary by viewModel.activeColorLibrary.collectAsStateWithLifecycle()
    val colorPickerMode by viewModel.colorPickerMode.collectAsStateWithLifecycle()
    val colorSphereState by viewModel.colorSphereState.collectAsStateWithLifecycle()

    ColorScreen(
        savedPalettes = savedPalettes,
        colorLibraries = colorLibraries,
        activeColorLibrary = activeColorLibrary,
        enabledPixelDims = settings.enabledPixelDims,
        colorPickerMode = colorPickerMode,
        onColorPickerModeChange = viewModel::setColorPickerMode,
        sphereState = colorSphereState,
        onSphereStateChange = viewModel::updateColorSphereState,
        onSelectColorLibrary = viewModel::selectColorLibrary,
        onCreateColorLibrary = viewModel::createColorLibrary,
        onRenameColorLibrary = viewModel::renameColorLibrary,
        onDuplicateColorLibrary = viewModel::duplicateColorLibrary,
        onDeleteColorLibrary = viewModel::deleteColorLibrary,
        onSavePalette = viewModel::saveColorPalette,
        onDeletePalette = viewModel::deleteColorPalette,
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun SketchbookTabHost(
    viewModel: ArtSpinViewModel,
    settings: StudioSettings,
    onImportCustomFont: () -> Unit
) {
    val sketchbooks by viewModel.sketchbooks.collectAsStateWithLifecycle()
    val activeSketchbookId by viewModel.activeSketchbookId.collectAsStateWithLifecycle()
    val sketchbookViewState by viewModel.sketchbookViewState.collectAsStateWithLifecycle()
    val textCards by viewModel.textCards.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val referenceStacks by viewModel.referenceStacks.collectAsStateWithLifecycle()
    val boards by viewModel.boards.collectAsStateWithLifecycle()

    SketchbookScreen(
        sketchbooks = sketchbooks,
        activeSketchbookId = activeSketchbookId,
        viewState = sketchbookViewState,
        onOpenBookView = viewModel::openSketchbook,
        onCloseBookView = viewModel::closeSketchbook,
        onSetGridView = viewModel::setSketchbookGridView,
        onSetShelfGridView = viewModel::setSketchbookShelfGridView,
        onSetSpreadIndex = viewModel::setSketchbookSpreadIndex,
        getSavedBookZoom = viewModel::getSketchbookZoom,
        onSaveBookZoom = viewModel::saveSketchbookZoom,
        getSavedShelfScroll = viewModel::getSketchbookShelfScroll,
        onSaveShelfScroll = viewModel::saveSketchbookShelfScroll,
        textCards = textCards,
        importedFonts = importedFonts,
        enabledPixelDims = settings.enabledPixelDims,
        referenceStacks = referenceStacks,
        boards = boards,
        onSelectSketchbook = viewModel::selectSketchbook,
        onCreateSketchbook = viewModel::createSketchbook,
        onRenameSketchbook = viewModel::renameSketchbook,
        onUpdateCoverColor = viewModel::updateSketchbookCoverColor,
        onUpdateBookSettings = viewModel::updateSketchbookSettings,
        onSetCoverImageFromUri = viewModel::setSketchbookCoverImageFromUri,
        onSetBackCoverImageFromUri = viewModel::setSketchbookBackCoverImageFromUri,
        onSetCoverPage = viewModel::setSketchbookCoverPage,
        onSetBackCoverPage = viewModel::setSketchbookBackCoverPage,
        onSetCoverTextCard = viewModel::setSketchbookCoverTextCard,
        onSetBackCoverTextCard = viewModel::setSketchbookBackCoverTextCard,
        onUpdateCoverFitMode = viewModel::updateSketchbookCoverFitMode,
        onSwapCovers = viewModel::swapSketchbookCovers,
        onDuplicateSketchbook = viewModel::duplicateSketchbook,
        onDeleteSketchbook = viewModel::deleteSketchbook,
        onAddPagesFromUris = viewModel::addSketchbookPagesFromUris,
        onAddBlankPage = viewModel::addSketchbookBlankPage,
        onClearPageToBlank = viewModel::clearSketchbookPageToBlank,
        onSetPageImageFromUri = viewModel::setSketchbookPageImageFromUri,
        onAddTextCardPage = viewModel::addSketchbookTextCardPage,
        onUpdateTextCardPage = viewModel::updateSketchbookTextCardPage,
        onUpdatePageOptions = viewModel::updateSketchbookPageOptions,
        onDeletePage = viewModel::deleteSketchbookPage,
        onReorderPages = viewModel::reorderSketchbookPages,
        onReorderPagesById = viewModel::reorderSketchbookPagesById,
        onReorderSketchbooks = viewModel::reorderSketchbooks,
        onStackSketchbooks = viewModel::stackSketchbooks,
        onUnstackSketchbook = viewModel::unstackSketchbook,
        onRenameSketchbookStack = viewModel::renameSketchbookStack,
        onDisbandSketchbookStack = viewModel::disbandSketchbookStack,
        onSendPagesToCards = viewModel::importImagesToReferenceStack,
        onSendPagesToBoard = { paths -> viewModel.importImagesToBoard(paths) },
        onImportCustomFont = onImportCustomFont,
        onImportGoogleFont = viewModel::importGoogleFont,
        onDeleteImportedFont = viewModel::deleteCustomFont,
        onImportTextBgImage = viewModel::importTextCardBackgroundImage,
        onImportTextBgFromFile = viewModel::importFileAsTextCardBackground,
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun OrganizerTabHost(
    viewModel: ArtSpinViewModel,
    charactersViewModel: CharactersViewModel,
    settings: StudioSettings,
    visibleTabs: List<StudioTab>,
    onSelectOrganizerViewMode: (com.example.model.OrganizerViewMode) -> Unit,
    onToggleOrganizerRealAspectRatio: (Boolean) -> Unit,
    onUpdateOrganizerGridCellDp: (Float) -> Unit,
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onNavigateToTab: (StudioTab) -> Unit
) {
    val context = LocalContext.current
    val organizerFolders by viewModel.organizerFolders.collectAsStateWithLifecycle()
    val organizerTags by viewModel.organizerTags.collectAsStateWithLifecycle()
    val organizerItems by viewModel.organizerItems.collectAsStateWithLifecycle()
    val sketchbooks by viewModel.sketchbooks.collectAsStateWithLifecycle()
    val characterRefLibraries by viewModel.characterRefLibraries.collectAsStateWithLifecycle()
    val isPinterestImporting by viewModel.isPinterestImporting.collectAsStateWithLifecycle()
    val pinterestImportProgress by viewModel.pinterestImportProgress.collectAsStateWithLifecycle()
    val referenceStacks by viewModel.referenceStacks.collectAsStateWithLifecycle()
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val charactersState by charactersViewModel.state.collectAsStateWithLifecycle()
    val textLibraries by viewModel.textLibraries.collectAsStateWithLifecycle()
    val colorLibraries by viewModel.colorLibraries.collectAsStateWithLifecycle()
    val wheelsState by viewModel.wheelsState.collectAsStateWithLifecycle()

    OrganizerScreen(
        folders = organizerFolders,
        tags = organizerTags,
        items = organizerItems,
        sketchbooks = sketchbooks,
        characterLibraries = characterRefLibraries,
        persistedViewMode = runCatching {
            com.example.model.OrganizerViewMode.valueOf(settings.organizerViewModeName)
        }.getOrDefault(com.example.model.OrganizerViewMode.GRID_COMPACT),
        onViewModeChange = onSelectOrganizerViewMode,
        realAspectRatio = settings.organizerRealAspectRatio,
        onToggleRealAspectRatio = onToggleOrganizerRealAspectRatio,
        gridCellDp = settings.organizerGridCellDp,
        onGridCellDpChange = onUpdateOrganizerGridCellDp,
        onLinkSafFolder = viewModel::linkOrganizerSafFolder,
        onCreateInternalFolder = viewModel::createOrganizerInternalFolder,
        onRenameFolder = viewModel::renameOrganizerFolder,
        onDuplicateFolder = viewModel::duplicateOrganizerFolder,
        onMoveFolder = viewModel::moveOrganizerFolder,
        onTrashFolder = viewModel::trashOrganizerFolder,
        onRestoreFolder = viewModel::restoreOrganizerFolder,
        onDeleteFolder = viewModel::deleteOrganizerFolder,
        onImportPhotosToInternalFolder = viewModel::importOrganizerPhotos,
        onRefreshSafFolders = viewModel::refreshOrganizerSafFolders,
        onRenameImage = viewModel::renameOrganizerImage,
        onMoveImages = viewModel::moveOrganizerImages,
        onCopyImages = viewModel::copyOrganizerImages,
        onTrashImages = viewModel::trashOrganizerImages,
        onRestoreImages = viewModel::restoreOrganizerImages,
        onEmptyTrash = viewModel::emptyOrganizerTrash,
        onDeleteImages = viewModel::deleteOrganizerImages,
        onCreateTag = viewModel::createOrganizerTag,
        onCreateTagWithGroup = { name, colorHex, parentTagName, groupName ->
            viewModel.createOrganizerTag(name, colorHex, parentTagName, groupName)
        },
        onRenameTag = viewModel::renameOrganizerTag,
        onSetTagParent = viewModel::setOrganizerTagParent,
        onSetTagGroup = viewModel::setOrganizerTagGroup,
        onRenameTagGroup = viewModel::renameOrganizerTagGroup,
        onDeleteTag = viewModel::deleteOrganizerTag,
        onToggleTagOnImages = viewModel::toggleOrganizerTagOnImages,
        onSendToCards = viewModel::sendOrganizerUrisToReferenceStack,
        onSendToBoard = viewModel::sendOrganizerUrisToBoard,
        onSendToSketchbook = viewModel::sendOrganizerUrisToSketchbook,
        onSetFolderCover = viewModel::setOrganizerFolderCover,
        onCreateCharRefTag = viewModel::createCharacterRefTag,
        onDeleteCharRefTag = viewModel::deleteCharacterRefTag,
        onAddCharRefPhotos = viewModel::addCharacterRefPhotos,
        onAddCharRefFromOrganizer = viewModel::addCharacterRefFromOrganizerItems,
        onToggleCharRefTag = viewModel::toggleCharacterRefTag,
        onDeleteCharRefItem = viewModel::deleteCharacterRefItem,
        onUpdateCharRefMeta = viewModel::updateCharacterRefLibraryMeta,
        isPinterestImporting = isPinterestImporting,
        pinterestImportProgress = pinterestImportProgress,
        onImportPinterestBoard = { url, folderId, onDone ->
            viewModel.importPinterestBoardToOrganizer(url, folderId, context.cacheDir, onDone)
        },
        referenceStacks = referenceStacks,
        boards = boards,
        characterWorkspaces = charactersState.libraries,
        textLibraries = textLibraries,
        colorLibraries = colorLibraries,
        rouletteWheels = (wheelsState as? UiState.Success)?.data.orEmpty(),
        onOpenAppLibrary = { cat, id ->
            val targetTab = when (cat) {
                AppLibraryCategory.REFERENCES -> {
                    if (id != null) viewModel.selectReferenceStack(id)
                    StudioTab.REFERENCES
                }
                AppLibraryCategory.BOARDS -> {
                    if (id != null) viewModel.selectBoard(id)
                    StudioTab.BOARD
                }
                AppLibraryCategory.SKETCHBOOKS -> {
                    if (id != null) {
                        viewModel.selectSketchbook(id)
                        viewModel.openSketchbook(id, isGridView = false)
                    }
                    StudioTab.SKETCHBOOK
                }
                AppLibraryCategory.CHARACTERS -> {
                    if (id != null) charactersViewModel.selectLibrary(id)
                    StudioTab.CHARACTERS
                }
                AppLibraryCategory.TEXTS -> {
                    if (id != null) viewModel.selectTextLibrary(id)
                    StudioTab.TEXTO
                }
                AppLibraryCategory.PALETTES -> {
                    if (id != null) viewModel.selectColorLibrary(id)
                    StudioTab.COLOR
                }
                AppLibraryCategory.ROULETTES -> {
                    if (id != null) viewModel.selectWheel(id)
                    StudioTab.ROULETTE
                }
            }
            if (targetTab !in visibleTabs) {
                onToggleTabEnabled(targetTab, true)
            }
            onNavigateToTab(targetTab)
        },
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun CommissionsTabHost(
    viewModel: ArtSpinViewModel
) {
    val commissions by viewModel.commissions.collectAsStateWithLifecycle()
    val studioChecklist by viewModel.studioChecklist.collectAsStateWithLifecycle()
    CommissionsScreen(
        commissions = commissions,
        onUpsertCommission = viewModel::upsertCommission,
        onMoveStatus = viewModel::moveCommissionStatus,
        onDeleteCommission = viewModel::deleteCommission,
        onImportAttachments = viewModel::importCommissionAttachments,
        onShowMessage = viewModel::showStudioMessage,
        studioChecklist = studioChecklist,
        onUpdateStudioChecklist = viewModel::updateStudioCommissionChecklist
    )
}

@Composable
private fun SettingsTabHost(
    viewModel: ArtSpinViewModel,
    charactersViewModel: CharactersViewModel,
    settings: StudioSettings,
    isGuestMode: Boolean,
    isSigningIn: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    hasActiveAdaptivePalette: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSaveCurrentAdaptiveTheme: () -> Unit,
    onSelectPrimaryFont: (String) -> Unit,
    onSelectSecondaryFont: (String) -> Unit,
    onSelectTimerFont: (String) -> Unit,
    onSelectLanguage: (AppLanguage?) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onSaveTabCustomTheme: (StudioTab, com.example.data.TabCustomThemeData) -> Unit = { _, _ -> },
    onResetTabCustomTheme: (StudioTab) -> Unit = {},
    onSaveNamedTheme: (String, TabCustomThemeData, String) -> Unit = { _, _, _ -> },
    onDeleteSavedTheme: (String) -> Unit = {},
    onApplySavedThemeGlobally: (TabCustomThemeData) -> Unit = {},
    onSaveCurrentAdaptiveToLibrary: (String) -> Unit = {},
    onSelectIconPack: (StudioIconPack) -> Unit = {},
    onSelectUiWidthDpOverride: (Int) -> Unit,
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit,
    onToggleAnimateHeaderAsterisk: (Boolean) -> Unit,
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit,
    onAddCustomPixelPreset: (Int) -> Unit,
    onToggleShowCardBlur: (Boolean) -> Unit,
    onUpdateBlurIntensity: (Int) -> Unit,
    onSelectBoardZoomIndicatorMode: (BoardZoomIndicatorMode) -> Unit = {},
    onToggleHideFilterSavePngButtons: (Boolean) -> Unit = {},
    onToggleDoubleReferenceCards: (Boolean) -> Unit,
    onToggleReferenceBlackMargin: (Boolean) -> Unit,
    onToggleHideReferenceTimer: (Boolean) -> Unit,
    onUpdateRefCustomTimerSeconds: (Int) -> Unit,
    onToggleEnableFbx3dImport: (Boolean) -> Unit,
    onToggleUltraPerformanceMode: (Boolean) -> Unit = {},
    onTogglePerfStrictCulling: (Boolean) -> Unit = {},
    onSelectPerfDistantCompression: (Int) -> Unit = {},
    onUpdatePerfCompressionPercent: (Int) -> Unit = {},
    onTogglePerfImageAntialiasing: (Boolean) -> Unit = {},
    onSelectPerfMaxTexturePx: (Int) -> Unit = {},
    onTogglePerfPauseAnimated: (Boolean) -> Unit = {},
    onTogglePerfForceRgb565: (Boolean) -> Unit = {},
    onTogglePerfDeferDecode: (Boolean) -> Unit = {},
    onTogglePerfDisableEffects: (Boolean) -> Unit = {},
    onTogglePerfReduceAnims: (Boolean) -> Unit = {},
    onToggleRouletteShowDividers: (Boolean) -> Unit,
    onSelectRouletteShape: (RouletteShapeMode) -> Unit,
    onToggleRouletteSyncCardColors: (Boolean) -> Unit,
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onMoveTabOrder: (StudioTab, Int) -> Unit,
    onRenameTab: (StudioTab, String) -> Unit,
    onToggleSoundEnabled: (Boolean) -> Unit,
    onResetPreferences: () -> Unit,
    onSignOut: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val autoLockAfterSpin by viewModel.autoLockAfterSpin.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        importedFonts = importedFonts,
        autoLockAfterSpin = autoLockAfterSpin,
        isGuestMode = isGuestMode,
        isSigningIn = isSigningIn,
        userEmail = userEmail,
        userDisplayName = userDisplayName,
        hasActiveAdaptivePalette = hasActiveAdaptivePalette,
        onSelectTheme = onSelectTheme,
        onSaveCurrentAdaptiveTheme = {
            onSaveCurrentAdaptiveTheme()
            viewModel.showStudioMessage(strings.adaptiveThemeSavedMsg)
        },
        onSelectPrimaryFont = onSelectPrimaryFont,
        onSelectSecondaryFont = onSelectSecondaryFont,
        onSelectTimerFont = onSelectTimerFont,
        onImportCustomFont = viewModel::importCustomFont,
        onImportGoogleFont = viewModel::importGoogleFont,
        onSelectLanguage = onSelectLanguage,
        onToggleAppFullscreen = onToggleAppFullscreen,
        onToggleKeepScreenOn = onToggleKeepScreenOn,
        onSaveTabCustomTheme = onSaveTabCustomTheme,
        onResetTabCustomTheme = onResetTabCustomTheme,
        onSaveNamedTheme = onSaveNamedTheme,
        onDeleteSavedTheme = onDeleteSavedTheme,
        onApplySavedThemeGlobally = onApplySavedThemeGlobally,
        onSaveCurrentAdaptiveToLibrary = onSaveCurrentAdaptiveToLibrary,
        onSelectIconPack = onSelectIconPack,
        onSelectUiWidthDpOverride = onSelectUiWidthDpOverride,
        onToggleHideTabLabels = onToggleHideTabLabels,
        onToggleAsteriskTabIcons = onToggleAsteriskTabIcons,
        onToggleAsteriskRoulettePointer = onToggleAsteriskRoulettePointer,
        onToggleHeaderAsteriskWatermark = onToggleHeaderAsteriskWatermark,
        onToggleAnimateHeaderAsterisk = onToggleAnimateHeaderAsterisk,
        onToggleShowCardPixelation = onToggleShowCardPixelation,
        onTogglePixelDimPreset = onTogglePixelDimPreset,
        onAddCustomPixelPreset = onAddCustomPixelPreset,
        onToggleShowCardBlur = onToggleShowCardBlur,
        onUpdateBlurIntensity = onUpdateBlurIntensity,
        onSelectBoardZoomIndicatorMode = onSelectBoardZoomIndicatorMode,
        onToggleHideFilterSavePngButtons = onToggleHideFilterSavePngButtons,
        onToggleDoubleReferenceCards = onToggleDoubleReferenceCards,
        onToggleReferenceBlackMargin = onToggleReferenceBlackMargin,
        onToggleHideReferenceTimer = onToggleHideReferenceTimer,
        onUpdateRefCustomTimerSeconds = onUpdateRefCustomTimerSeconds,
        onToggleEnableFbx3dImport = onToggleEnableFbx3dImport,
        onToggleUltraPerformanceMode = onToggleUltraPerformanceMode,
        onTogglePerfStrictCulling = onTogglePerfStrictCulling,
        onSelectPerfDistantCompression = onSelectPerfDistantCompression,
        onUpdatePerfCompressionPercent = onUpdatePerfCompressionPercent,
        onTogglePerfImageAntialiasing = onTogglePerfImageAntialiasing,
        onSelectPerfMaxTexturePx = onSelectPerfMaxTexturePx,
        onTogglePerfPauseAnimated = onTogglePerfPauseAnimated,
        onTogglePerfForceRgb565 = onTogglePerfForceRgb565,
        onTogglePerfDeferDecode = onTogglePerfDeferDecode,
        onTogglePerfDisableEffects = onTogglePerfDisableEffects,
        onTogglePerfReduceAnims = onTogglePerfReduceAnims,
        onToggleRouletteShowDividers = onToggleRouletteShowDividers,
        onSelectRouletteShape = onSelectRouletteShape,
        onToggleRouletteSyncCardColors = onToggleRouletteSyncCardColors,
        onToggleTabEnabled = onToggleTabEnabled,
        onMoveTabOrder = onMoveTabOrder,
        onRenameTab = onRenameTab,
        onToggleSoundEnabled = onToggleSoundEnabled,
        onToggleAutoLockAfterSpin = viewModel::toggleAutoLockAfterSpin,
        onRestoreStarterDecks = viewModel::restoreStarterDecks,
        onResetPreferences = {
            onResetPreferences()
            viewModel.showStudioMessage(strings.appearanceResetMsg)
        },
        onSignOut = onSignOut,
        onSignInClick = onRequestSignIn,
        currentVersionName = BuildConfig.VERSION_NAME,
        isCheckingUpdate = isCheckingUpdate,
        updateCheckResult = updateCheckResult,
        onCheckForUpdates = {
            viewModel.checkForAppUpdates(BuildConfig.VERSION_NAME)
        },
        onOpenUpdateUrl = { rawUrl ->
            val safeUrl = com.example.data.GitHubReleaseValidator
                .sanitizeOfficialReleaseUrl(rawUrl)
            runCatching {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    android.net.Uri.parse(safeUrl)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }.onFailure {
                viewModel.showStudioMessage(strings.updateErrorMsg)
            }
        },
        onBackupRestored = {
            viewModel.reloadAllAfterBackupRestore {
                charactersViewModel.reloadFromDisk()
                generateSequence(context) {
                    (it as? android.content.ContextWrapper)?.baseContext
                }.filterIsInstance<android.app.Activity>()
                    .firstOrNull()
                    ?.recreate()
            }
        },
        onShowMessage = viewModel::showStudioMessage
    )
}

@Composable
private fun WiggleStudioBottomBar(
    tabs: List<StudioTab>,
    currentTab: StudioTab,
    settings: StudioSettings,
    strings: StudioStrings,
    onSelectTab: (StudioTab) -> Unit
) {
    val barBg = MaterialTheme.colorScheme.surfaceContainerLow
    val pillBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val unselectedTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val selectedTint = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(barBg)
                .navigationBarsPadding()
                .height(62.dp)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(76.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            tabs.forEach { tab ->
                val isSelected = currentTab == tab
                val labelText = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() } ?: tab.labelFor(strings)
                val reduceAnims = settings.ultraPerformanceMode && settings.perfReduceAppAnimations
                val pillProgressState = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = if (reduceAnims) snap() else tween(durationMillis = 130),
                    label = "tabPillProgress"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clipToBounds()
                        .drawBehind {
                            val p = pillProgressState.value
                            if (p > 0.005f) {
                                val h = (62f + 14f * p).dp.toPx()
                                val r = 20.dp.toPx()
                                drawRoundRect(
                                    color = pillBg.copy(alpha = pillBg.alpha * p),
                                    topLeft = Offset(0f, size.height - h),
                                    size = Size(size.width, h + r),
                                    cornerRadius = CornerRadius(r, r)
                                )
                            }
                        }
                        .semantics {
                            this.contentDescription = labelText
                            this.selected = isSelected
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isSelected) 76.dp else 62.dp),
                        contentAlignment = Alignment.Center
                    ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = if (isSelected) 6.dp else 0.dp)
                    ) {
                        if (settings.asteriskTabIcons) {
                            when {
                                tab == StudioTab.SETTINGS -> {
                                    EricaWIcon(
                                        contentDescription = labelText,
                                        size = if (isSelected) 22.dp else 20.dp,
                                        tint = if (isSelected) selectedTint else unselectedTint,
                                        selected = isSelected
                                    )
                                }
                                isSelected -> {
                                    EricaAsteriskIcon(
                                        contentDescription = labelText,
                                        size = 24.dp,
                                        tint = selectedTint,
                                        selected = true
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(unselectedTint)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = resolveStudioTabIcon(tab, isSelected, settings.iconPack),
                                contentDescription = labelText,
                                tint = if (isSelected) selectedTint else unselectedTint,
                                modifier = Modifier.size(if (isSelected) 24.dp else 20.dp)
                            )
                        }

                        if (!settings.hideTabLabels) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = labelText,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) selectedTint else unselectedTint
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun WiggleStudioSideRail(
    tabs: List<StudioTab>,
    currentTab: StudioTab,
    settings: StudioSettings,
    strings: StudioStrings,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val barBg = MaterialTheme.colorScheme.surfaceContainerLow
    val pillBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val unselectedTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val selectedTint = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(78.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(64.dp)
                .background(barBg)
        )
        Column(
            modifier = Modifier
                .width(78.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.Start
        ) {
            tabs.forEach { tab ->
                val isSelected = currentTab == tab
                val labelText = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() } ?: tab.labelFor(strings)
                val reduceAnims = settings.ultraPerformanceMode && settings.perfReduceAppAnimations
                val pillProgressState = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = if (reduceAnims) snap() else tween(durationMillis = 130),
                    label = "sideTabPillProgress"
                )

                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .clipToBounds()
                        .drawBehind {
                            val p = pillProgressState.value
                            if (p > 0.005f) {
                                val w = (64f + 12f * p).dp.toPx()
                                val r = 20.dp.toPx()
                                drawRoundRect(
                                    color = pillBg.copy(alpha = pillBg.alpha * p),
                                    topLeft = Offset(-r, 0f),
                                    size = Size(w + r, size.height),
                                    cornerRadius = CornerRadius(r, r)
                                )
                            }
                        }
                        .semantics {
                            this.contentDescription = labelText
                            this.selected = isSelected
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier.width(if (isSelected) 70.dp else 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(start = if (isSelected) 4.dp else 0.dp)
                    ) {
                        if (settings.asteriskTabIcons) {
                            when {
                                tab == StudioTab.SETTINGS -> {
                                    EricaWIcon(
                                        contentDescription = labelText,
                                        size = if (isSelected) 22.dp else 20.dp,
                                        tint = if (isSelected) selectedTint else unselectedTint,
                                        selected = isSelected
                                    )
                                }
                                isSelected -> {
                                    EricaAsteriskIcon(
                                        contentDescription = labelText,
                                        size = 24.dp,
                                        tint = selectedTint,
                                        selected = true
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(unselectedTint)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = resolveStudioTabIcon(tab, isSelected, settings.iconPack),
                                contentDescription = labelText,
                                tint = if (isSelected) selectedTint else unselectedTint,
                                modifier = Modifier.size(if (isSelected) 24.dp else 20.dp)
                            )
                        }

                        if (!settings.hideTabLabels) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = labelText,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) selectedTint else unselectedTint
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

