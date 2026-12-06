package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ArtSpinRepository
import com.example.data.BoardRepository
import com.example.data.ColorPalettesRepository
import com.example.data.ImageOrganizerRepository
import com.example.data.LocalGuestRepository
import com.example.data.LocalStudioStrings
import com.example.data.ReferenceCardsRepository
import com.example.data.SketchbookRepository
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.StudioStrings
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
import com.example.ui.components.EricaAsteriskIcon
import com.example.ui.components.EricaWIcon
import com.example.ui.components.HeaderTranslucentAsteriskWatermark
import com.example.ui.components.LocalStudioOverlayHost
import com.example.ui.components.PracticeTimerSheet
import com.example.ui.components.StudioOverlayHostState
import com.example.ui.components.TextCardPngExporter
import com.example.ui.components.WheelEditorDialog
import com.example.ui.screens.ColorScreen
import com.example.ui.screens.OrganizerScreen
import com.example.ui.screens.PureRefBoardScreen
import com.example.ui.screens.ReferenceStackScreen
import com.example.ui.screens.RouletteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SketchbookScreen
import com.example.ui.screens.TextoScreen
import com.example.ui.theme.AdaptiveCardPalette
import com.example.ui.theme.WiggleTheme
import com.example.ui.theme.extractAdaptiveCardPalette
import com.example.ui.theme.extractTopCardRouletteColors
import com.example.ui.theme.getCachedAdaptiveCardPalette
import com.example.ui.theme.toSavedData
import com.example.ui.viewmodel.ArtSpinViewModel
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
        COLOR -> strings.tabColor
        SKETCHBOOK -> strings.tabSketchbook
        ORGANIZER -> strings.tabOrganizer
        ROULETTE -> strings.tabRoulette
        SETTINGS -> strings.tabSettings
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        runCatching { enableEdgeToEdge() }
        setContent {
            AppNavigation()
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
    val settingsStore = remember(context) { StudioSettingsStore(context) }
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val view = LocalView.current
    val activity = context as? ComponentActivity
    var topReferencePath by remember { mutableStateOf<String?>(null) }
    var importedFontsSnapshot by remember { mutableStateOf<List<ImportedFontItem>>(emptyList()) }
    val adaptiveLightMode = settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT
    val isDynamicAdaptiveMode = settings.themeMode == AppThemeMode.ADAPTIVE_CARD ||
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

    var lastAppliedAdaptiveMode by remember { mutableStateOf(settings.themeMode) }
    LaunchedEffect(settings.themeMode, topReferencePath) {
        if (isDynamicAdaptiveMode) {
            val modeChanged = lastAppliedAdaptiveMode != settings.themeMode
            val startedMs = android.os.SystemClock.uptimeMillis()
            val cached = getCachedAdaptiveCardPalette(topReferencePath, lightMode = adaptiveLightMode)
            val resolved = cached ?: extractAdaptiveCardPalette(topReferencePath, lightMode = adaptiveLightMode)
            if (!modeChanged && adaptivePalette != null && resolved != null && resolved != adaptivePalette) {
                val elapsed = android.os.SystemClock.uptimeMillis() - startedMs
                val remaining = 180L - elapsed
                if (remaining > 0L) delay(remaining)
            }
            lastAppliedAdaptiveMode = settings.themeMode
            if (resolved != null) {
                adaptivePalette = resolved
            }
        } else {
            lastAppliedAdaptiveMode = settings.themeMode
            adaptivePalette = null
        }
    }

    val isLightTheme = settings.themeMode == AppThemeMode.PAPER ||
        settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
        (settings.themeMode == AppThemeMode.ADAPTIVE_CARD && (adaptivePalette?.isLight == true)) ||
        (settings.themeMode == AppThemeMode.SAVED_ADAPTIVE && (settings.savedAdaptivePalette?.isLight == true))
    val strings = remember(settings.language) { stringsForLanguage(settings.language) }
    val primaryFontFamily = remember(settings.primaryFontKey, settings.language, importedFontsSnapshot) {
        resolveUiFontFamily(settings.primaryFontKey, importedFontsSnapshot, settings.language)
    }
    val secondaryFontFamily = remember(settings.secondaryFontKey, settings.language, importedFontsSnapshot) {
        resolveUiFontFamily(settings.secondaryFontKey, importedFontsSnapshot, settings.language)
    }
    val timerFontFamily = remember(settings.timerFontKey, settings.language, importedFontsSnapshot) {
        resolveUiFontFamily(settings.timerFontKey, importedFontsSnapshot, settings.language)
    }

    LaunchedEffect(settings.soundEnabled) {
        StudioSoundEngine.isMuted = !settings.soundEnabled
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

    LaunchedEffect(isLightTheme, settings.isAppFullscreen, view) {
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

    var didAttemptAutoSignIn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(firebaseAuth) {
        if (!didAttemptAutoSignIn) {
            didAttemptAutoSignIn = true
            if (firebaseAuth != null && runCatching { firebaseAuth.currentUser }.getOrNull() == null) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        currentUser = runCatching { firebaseAuth.currentUser }.getOrNull()
                    },
                    onUnauthenticated = {},
                    scope = scope
                )
            }
        }
        delay(1150L)
        showLaunchWordmark = false
    }

    val overlayHost = remember { StudioOverlayHostState() }
    val baseDensity = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val shortSidePx = minOf(constraints.maxWidth, constraints.maxHeight).toFloat()
        val effectiveDensity = remember(baseDensity, shortSidePx, settings.uiWidthDpOverride) {
            if (settings.uiWidthDpOverride in 360..600 && shortSidePx > 0f) {
                Density(
                    density = shortSidePx / settings.uiWidthDpOverride.toFloat(),
                    fontScale = baseDensity.fontScale
                )
            } else {
                baseDensity
            }
        }

        CompositionLocalProvider(
            LocalStudioStrings provides strings,
            LocalStudioOverlayHost provides overlayHost,
            LocalDensity provides effectiveDensity
        ) {
            WiggleTheme(
                themeMode = settings.themeMode,
                primaryFontFamily = primaryFontFamily,
                secondaryFontFamily = secondaryFontFamily,
                adaptivePalette = adaptivePalette,
                savedAdaptivePalette = settings.savedAdaptivePalette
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
                            onSelectLanguage = { lang -> scope.launch { settingsStore.update { it.copy(language = lang) } } },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
                            onSelectUiWidthDpOverride = { dpVal ->
                                val clamped = if (dpVal == 0) 0 else dpVal.coerceIn(360, 600)
                                scope.launch { settingsStore.update { it.copy(uiWidthDpOverride = clamped) } }
                            },
                            onToggleHideTabLabels = { hide -> scope.launch { settingsStore.update { it.copy(hideTabLabels = hide) } } },
                            onToggleAsteriskTabIcons = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskTabIcons = enabled) } } },
                            onToggleAsteriskRoulettePointer = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskRoulettePointer = enabled) } } },
                            onToggleHeaderAsteriskWatermark = { show -> scope.launch { settingsStore.update { it.copy(showHeaderAsteriskWatermark = show) } } },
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
                            onToggleDoubleReferenceCards = toggleDoubleReferenceCards,
                            onToggleReferenceBlackMargin = toggleReferenceBlackMargin,
                            onUpdateRefCustomTimerSeconds = { secs ->
                                scope.launch { settingsStore.update { it.copy(refCustomTimerSeconds = secs.coerceIn(0, 3600)) } }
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
                            onToggleSoundEnabled = { enabled -> scope.launch { settingsStore.update { it.copy(soundEnabled = enabled) } } },
                            onResetPreferences = { scope.launch { settingsStore.update { StudioSettings() } } },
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
                            onSelectLanguage = { lang -> scope.launch { settingsStore.update { it.copy(language = lang) } } },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
                            onSelectUiWidthDpOverride = { dpVal ->
                                val clamped = if (dpVal == 0) 0 else dpVal.coerceIn(360, 600)
                                scope.launch { settingsStore.update { it.copy(uiWidthDpOverride = clamped) } }
                            },
                            onToggleHideTabLabels = { hide -> scope.launch { settingsStore.update { it.copy(hideTabLabels = hide) } } },
                            onToggleAsteriskTabIcons = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskTabIcons = enabled) } } },
                            onToggleAsteriskRoulettePointer = { enabled -> scope.launch { settingsStore.update { it.copy(asteriskRoulettePointer = enabled) } } },
                            onToggleHeaderAsteriskWatermark = { show -> scope.launch { settingsStore.update { it.copy(showHeaderAsteriskWatermark = show) } } },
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
                            onToggleDoubleReferenceCards = toggleDoubleReferenceCards,
                            onToggleReferenceBlackMargin = toggleReferenceBlackMargin,
                            onUpdateRefCustomTimerSeconds = { secs ->
                                scope.launch { settingsStore.update { it.copy(refCustomTimerSeconds = secs.coerceIn(0, 3600)) } }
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
                            onToggleSoundEnabled = { enabled -> scope.launch { settingsStore.update { it.copy(soundEnabled = enabled) } } },
                            onResetPreferences = { scope.launch { settingsStore.update { StudioSettings() } } },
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

                // Active full-screen studio overlays rendered inside root edge-to-edge Box
                overlayHost.activeContent?.invoke()
                BackHandler(enabled = overlayHost.activeKey != null) {
                    overlayHost.dismissActive()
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
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onSelectUiWidthDpOverride: (Int) -> Unit,
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit,
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit,
    onAddCustomPixelPreset: (Int) -> Unit,
    onToggleShowCardBlur: (Boolean) -> Unit,
    onUpdateBlurIntensity: (Int) -> Unit,
    onToggleDoubleReferenceCards: (Boolean) -> Unit,
    onToggleReferenceBlackMargin: (Boolean) -> Unit,
    onUpdateRefCustomTimerSeconds: (Int) -> Unit,
    onToggleRouletteShowDividers: (Boolean) -> Unit,
    onSelectRouletteShape: (RouletteShapeMode) -> Unit,
    onToggleRouletteSyncCardColors: (Boolean) -> Unit,
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onMoveTabOrder: (StudioTab, Int) -> Unit,
    onRenameTab: (StudioTab, String) -> Unit,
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
                    boardRepository = BoardRepository(app),
                    textCardsRepository = TextCardsRepository(app),
                    colorPalettesRepository = ColorPalettesRepository(app),
                    sketchbookRepository = SketchbookRepository(app),
                    imageOrganizerRepository = ImageOrganizerRepository(app),
                    wheelLocksStore = WheelLocksStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val wheelsState by viewModel.wheelsState.collectAsStateWithLifecycle()
    val referenceCards by viewModel.referenceCards.collectAsStateWithLifecycle()
    val referenceStacks by viewModel.referenceStacks.collectAsStateWithLifecycle()
    val activeReferenceStack by viewModel.activeReferenceStack.collectAsStateWithLifecycle()
    val boards by viewModel.boards.collectAsStateWithLifecycle()
    val activeBoard by viewModel.activeBoard.collectAsStateWithLifecycle()
    val canBoardUndo by viewModel.canBoardUndo.collectAsStateWithLifecycle()
    val canBoardRedo by viewModel.canBoardRedo.collectAsStateWithLifecycle()
    val textCards by viewModel.textCards.collectAsStateWithLifecycle()
    val presentationSlides by viewModel.presentationSlides.collectAsStateWithLifecycle()
    val textLibraries by viewModel.textLibraries.collectAsStateWithLifecycle()
    val activeTextLibrary by viewModel.activeTextLibrary.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val collageCardIds by viewModel.collageCardIds.collectAsStateWithLifecycle()
    val savedPalettes by viewModel.savedPalettes.collectAsStateWithLifecycle()
    val colorLibraries by viewModel.colorLibraries.collectAsStateWithLifecycle()
    val activeColorLibrary by viewModel.activeColorLibrary.collectAsStateWithLifecycle()
    val sketchbooks by viewModel.sketchbooks.collectAsStateWithLifecycle()
    val activeSketchbookId by viewModel.activeSketchbookId.collectAsStateWithLifecycle()
    val sketchbookViewState by viewModel.sketchbookViewState.collectAsStateWithLifecycle()
    val organizerFolders by viewModel.organizerFolders.collectAsStateWithLifecycle()
    val organizerTags by viewModel.organizerTags.collectAsStateWithLifecycle()
    val organizerItems by viewModel.organizerItems.collectAsStateWithLifecycle()
    val refSessionState by viewModel.refSessionState.collectAsStateWithLifecycle()
    val selectedWheelId by viewModel.selectedWheelId.collectAsStateWithLifecycle()
    val lastWinningWord by viewModel.lastWinningWord.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val lockedWordsByWheel by viewModel.lockedWordsByWheel.collectAsStateWithLifecycle()
    val autoLockAfterSpin by viewModel.autoLockAfterSpin.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val isPinterestImporting by viewModel.isPinterestImporting.collectAsStateWithLifecycle()

    val topRefPath = referenceCards.firstOrNull()?.filePath
    val activeWheelWordCount = (wheelsState as? UiState.Success)?.data?.let { list ->
        (list.firstOrNull { it.id == selectedWheelId } ?: list.firstOrNull())?.words?.size
    } ?: 12
    var rouletteSyncedColors by remember { mutableStateOf<List<Color>?>(null) }

    LaunchedEffect(topRefPath) {
        onTopReferencePathChanged(topRefPath)
    }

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

    val warmedMainRefPaths = remember { HashSet<String>() }
    val refContentSignature = remember(referenceCards) {
        referenceCards.map { "${it.id}|${it.filePath}|${it.secondaryFilePath.orEmpty()}" }.toSet()
    }

    LaunchedEffect(refContentSignature) {
        if (referenceCards.isEmpty()) return@LaunchedEffect
        val loader = context.imageLoader
        referenceCards.take(16).forEach { card ->
            if (card.textCard == null && card.filePath.isNotBlank() && warmedMainRefPaths.add(card.filePath)) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(File(card.filePath))
                        .size(960)
                        .precision(Precision.INEXACT)
                        .memoryCacheKey("ref_${card.filePath}_960")
                        .crossfade(false)
                        .build()
                )
            }
            card.secondaryFilePath?.takeIf { it.isNotBlank() }?.let { secPath ->
                if (warmedMainRefPaths.add(secPath)) {
                    loader.enqueue(
                        ImageRequest.Builder(context)
                            .data(File(secPath))
                            .size(960)
                            .precision(Precision.INEXACT)
                            .memoryCacheKey("ref_${secPath}_960")
                            .crossfade(false)
                            .build()
                    )
                }
            }
        }
        if (warmedMainRefPaths.size > 160) warmedMainRefPaths.clear()
    }

    LaunchedEffect(refContentSignature, settings.themeMode) {
        if (settings.themeMode == AppThemeMode.ADAPTIVE_CARD || settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT) {
            val light = settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT
            withContext(Dispatchers.IO) {
                referenceCards.take(24).forEach { card ->
                    extractAdaptiveCardPalette(card.filePath, lightMode = light)
                }
            }
        }
    }

    LaunchedEffect(importedFonts) {
        onImportedFontsChanged(importedFonts)
    }

    val orderedTabs = remember(settings.tabOrder) {
        val byName = StudioTab.entries.associateBy { it.name }
        normalizeTabOrder(settings.tabOrder).mapNotNull { byName[it] }
    }
    val visibleTabs = remember(orderedTabs, settings.enabledTabs) {
        orderedTabs.filter { it == StudioTab.SETTINGS || it.name in settings.enabledTabs }
    }

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.REFERENCES) }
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
                scope.launch {
                    TextCardPngExporter.saveToGalleryOrUri(
                        context = context,
                        card = card,
                        importedFonts = importedFonts,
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
            currentTab = visibleTabs.firstOrNull() ?: StudioTab.SETTINGS
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(externalMessage) {
        if (!externalMessage.isNullOrBlank()) {
            scope.launch { snackbarHostState.showSnackbar(externalMessage) }
            onConsumeExternalMessage()
        }
    }

    val homeTab = visibleTabs.firstOrNull() ?: StudioTab.SETTINGS
    if (currentTab == StudioTab.BOARD && isBoardFullscreen) {
        BackHandler { isBoardFullscreen = false }
    } else if (settings.isAppFullscreen) {
        BackHandler { onToggleAppFullscreen(false) }
    } else if (currentTab != homeTab) {
        BackHandler { currentTab = homeTab }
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

    PracticeTimerSheet(
        state = timerState,
        timerFontFamily = timerFontFamily,
        onSelectDuration = viewModel::selectTimerDuration,
        onToggleRunning = viewModel::toggleTimerRunning,
        onAddMinute = viewModel::addOneMinuteToTimer,
        onComplete = viewModel::completePracticeSession,
        onDismiss = viewModel::dismissPracticeTimer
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
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                HeaderTranslucentAsteriskWatermark(
                    visible = settings.showHeaderAsteriskWatermark && !hideChrome && currentTab != StudioTab.BOARD,
                    tint = MaterialTheme.colorScheme.onBackground,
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
                            onSelectTab = { currentTab = it },
                            modifier = Modifier.zIndex(2f)
                        )
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(
                                initialScale = 0.985f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )) togetherWith fadeOut(tween(140))
                        },
                        label = "studioTabAnimatedContent",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clipToBounds()
                    ) { tab ->
                        when (tab) {
                            StudioTab.ROULETTE -> RouletteScreen(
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
                                onOpenNewWheel = { showCreateDialog = true },
                                onEditWheel = { editingWheel = it },
                                onDeleteWheel = viewModel::deleteWheel,
                                onRestoreStarters = viewModel::restoreStarterDecks
                            )

                            StudioTab.REFERENCES -> ReferenceStackScreen(
                                cards = referenceCards,
                                stacks = referenceStacks,
                                activeStack = activeReferenceStack,
                                sessionState = refSessionState,
                                timerFontFamily = timerFontFamily,
                                showPixelationToggle = settings.showCardPixelation,
                                showBlurToggle = settings.showCardBlur,
                                enableDoubleReferenceCards = settings.enableDoubleReferenceCards,
                                showReferenceBlackMargin = settings.showReferenceBlackMargin,
                                customTimerSeconds = settings.refCustomTimerSeconds,
                                importedFonts = importedFonts,
                                enabledPixelDims = settings.enabledPixelDims,
                                boards = boards,
                                onImportUris = viewModel::importReferenceImages,
                                onSetSecondaryImage = viewModel::setReferenceCardSecondaryImage,
                                onClearSecondaryImage = viewModel::clearReferenceCardSecondaryImage,
                                onNextCard = { viewModel.nextReferenceCard(fromTimerAutoAdvance = false) },
                                onPreviousCard = viewModel::previousReferenceCard,
                                onShuffleCards = viewModel::shuffleReferenceCards,
                                onDeleteCard = viewModel::deleteReferenceCard,
                                onSelectInterval = viewModel::selectReferenceInterval,
                                onToggleRunning = viewModel::toggleReferenceTimerRunning,
                                onToggleGrayscale = viewModel::toggleReferenceGrayscale,
                                onToggleMirror = viewModel::toggleReferenceMirror,
                                onRotateRight = viewModel::rotateReferenceRight,
                                onCyclePixelMode = { viewModel.cycleReferencePixelMode(settings.enabledPixelDims) },
                                onToggleBlur = { viewModel.toggleReferenceBlur(settings.blurIntensity.toFloat()) },
                                onSelectStack = viewModel::selectReferenceStack,
                                onCreateStack = viewModel::createReferenceStack,
                                onRenameStack = viewModel::renameReferenceStack,
                                onDeleteStack = viewModel::deleteReferenceStack,
                                onSendStackToBoard = {
                                    viewModel.importImagesToBoard(referenceCards.map { it.filePath })
                                },
                                onImportCustomFont = {
                                    refFontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "*/*"))
                                },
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
                                        pendingRefExportCard = card
                                        refPngExportLauncher.launch("wiggle_texto_${System.currentTimeMillis()}.png")
                                    }
                                },
                                onAddTextCard = viewModel::addReferenceTextCard,
                                onUpdateTextCard = viewModel::updateReferenceTextCard,
                                onSendTextCardToTextTab = viewModel::sendReferenceTextCardToTextTab,
                                isPinterestImporting = isPinterestImporting,
                                onImportPinterestBoard = { url, onDone ->
                                    viewModel.importPinterestBoardToReferences(url, context.cacheDir, onDone)
                                },
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.BOARD -> PureRefBoardScreen(
                                boards = boards,
                                activeBoard = activeBoard,
                                isFullscreen = isBoardFullscreen,
                                canUndo = canBoardUndo,
                                canRedo = canBoardRedo,
                                onToggleFullscreen = { isBoardFullscreen = !isBoardFullscreen },
                                onUndo = viewModel::undoBoard,
                                onRedo = viewModel::redoBoard,
                                onRecordDragSnapshot = viewModel::recordBoardDragSnapshot,
                                onCancelDragSnapshot = viewModel::cancelBoardDragSnapshot,
                                onSelectBoard = viewModel::selectBoard,
                                onCreateBoard = viewModel::createBoard,
                                onRenameBoard = viewModel::renameBoard,
                                onDeleteBoard = viewModel::deleteBoard,
                                onImportUris = viewModel::importBoardImages,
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
                                onToggleGrayscale = viewModel::toggleBoardItemGrayscale,
                                onToggleLock = viewModel::toggleBoardItemLock,
                                onToggleLockAll = viewModel::toggleLockAllBoardImages,
                                onDuplicateItems = viewModel::duplicateBoardItems,
                                onDeleteItem = viewModel::deleteBoardItem,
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
                                onToggleBlur = { id -> viewModel.toggleBoardItemBlur(id, settings.blurIntensity.toFloat()) },
                                onSendBoardToCards = {
                                    viewModel.importImagesToReferenceStack(activeBoard.items.map { it.filePath })
                                },
                                getSavedViewport = viewModel::getBoardViewport,
                                onSaveViewport = viewModel::saveBoardViewport,
                                isPinterestImporting = isPinterestImporting,
                                onImportPinterestBoard = { url, cx, cy, onDone ->
                                    viewModel.importPinterestBoardToBoard(url, context.cacheDir, cx, cy, onDone)
                                },
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.TEXTO -> TextoScreen(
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

                            StudioTab.COLOR -> ColorScreen(
                                savedPalettes = savedPalettes,
                                colorLibraries = colorLibraries,
                                activeColorLibrary = activeColorLibrary,
                                enabledPixelDims = settings.enabledPixelDims,
                                onSelectColorLibrary = viewModel::selectColorLibrary,
                                onCreateColorLibrary = viewModel::createColorLibrary,
                                onRenameColorLibrary = viewModel::renameColorLibrary,
                                onDeleteColorLibrary = viewModel::deleteColorLibrary,
                                onSavePalette = viewModel::saveColorPalette,
                                onDeletePalette = viewModel::deleteColorPalette,
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.SKETCHBOOK -> SketchbookScreen(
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
                                onImportCustomFont = {
                                    refFontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "*/*"))
                                },
                                onImportGoogleFont = viewModel::importGoogleFont,
                                onDeleteImportedFont = viewModel::deleteCustomFont,
                                onImportTextBgImage = viewModel::importTextCardBackgroundImage,
                                onImportTextBgFromFile = viewModel::importFileAsTextCardBackground,
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.ORGANIZER -> OrganizerScreen(
                                folders = organizerFolders,
                                tags = organizerTags,
                                items = organizerItems,
                                sketchbooks = sketchbooks,
                                onLinkSafFolder = viewModel::linkOrganizerSafFolder,
                                onCreateInternalFolder = viewModel::createOrganizerInternalFolder,
                                onImportPhotosToInternalFolder = viewModel::importOrganizerPhotos,
                                onRefreshSafFolders = viewModel::refreshOrganizerSafFolders,
                                onDeleteFolder = viewModel::deleteOrganizerFolder,
                                onDeleteImages = viewModel::deleteOrganizerImages,
                                onCreateTag = viewModel::createOrganizerTag,
                                onDeleteTag = viewModel::deleteOrganizerTag,
                                onToggleTagOnImages = viewModel::toggleOrganizerTagOnImages,
                                onSendToCards = viewModel::sendOrganizerUrisToReferenceStack,
                                onSendToBoard = viewModel::sendOrganizerUrisToBoard,
                                onSendToSketchbook = viewModel::sendOrganizerUrisToSketchbook,
                                onSetFolderCover = viewModel::setOrganizerFolderCover,
                                isPinterestImporting = isPinterestImporting,
                                onImportPinterestBoard = { url, folderId, onDone ->
                                    viewModel.importPinterestBoardToOrganizer(url, folderId, context.cacheDir, onDone)
                                }
                            )

                            StudioTab.SETTINGS -> SettingsScreen(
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
                                onSelectUiWidthDpOverride = onSelectUiWidthDpOverride,
                                onToggleHideTabLabels = onToggleHideTabLabels,
                                onToggleAsteriskTabIcons = onToggleAsteriskTabIcons,
                                onToggleAsteriskRoulettePointer = onToggleAsteriskRoulettePointer,
                                onToggleHeaderAsteriskWatermark = onToggleHeaderAsteriskWatermark,
                                onToggleShowCardPixelation = onToggleShowCardPixelation,
                                onTogglePixelDimPreset = onTogglePixelDimPreset,
                                onAddCustomPixelPreset = onAddCustomPixelPreset,
                                onToggleShowCardBlur = onToggleShowCardBlur,
                                onUpdateBlurIntensity = onUpdateBlurIntensity,
                                onToggleDoubleReferenceCards = onToggleDoubleReferenceCards,
                                onToggleReferenceBlackMargin = onToggleReferenceBlackMargin,
                                onUpdateRefCustomTimerSeconds = onUpdateRefCustomTimerSeconds,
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
                                onSignInClick = onRequestSignIn
                            )
                        }
                    }
                }
            }
        }
    }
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
                val pillHeight by animateDpAsState(
                    targetValue = if (isSelected) 76.dp else 62.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tabPillHeight"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(pillHeight)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = 0.dp,
                                bottomEnd = 0.dp
                            )
                        )
                        .background(if (isSelected) pillBg else Color.Transparent)
                        .semantics {
                            this.contentDescription = labelText
                            this.selected = isSelected
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .testTag(tab.testTag),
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
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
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
                val pillWidth by animateDpAsState(
                    targetValue = if (isSelected) 76.dp else 64.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "sideTabPillWidth"
                )

                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .clip(
                            RoundedCornerShape(
                                topStart = 0.dp,
                                bottomStart = 0.dp,
                                topEnd = 20.dp,
                                bottomEnd = 20.dp
                            )
                        )
                        .background(if (isSelected) pillBg else Color.Transparent)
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
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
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

