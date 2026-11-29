package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.data.LocalGuestRepository
import com.example.data.LocalStudioStrings
import com.example.data.ReferenceCardsRepository
import com.example.data.StudioSettings
import com.example.data.StudioSettingsStore
import com.example.data.StudioStrings
import com.example.data.TextCardsRepository
import com.example.data.WheelLocksStore
import com.example.data.resolveUiFontFamily
import com.example.data.stringsForLanguage
import com.example.model.ArtistWheel
import com.example.model.ImportedFontItem
import com.example.ui.components.EricaAsteriskIcon
import com.example.ui.components.EricaWIcon
import com.example.ui.components.HeaderTranslucentAsteriskWatermark
import com.example.ui.components.LocalStudioOverlayHost
import com.example.ui.components.PracticeTimerSheet
import com.example.ui.components.StudioOverlayHostState
import com.example.ui.components.WheelEditorDialog
import com.example.ui.screens.ColorScreen
import com.example.ui.screens.PureRefBoardScreen
import com.example.ui.screens.ReferenceStackScreen
import com.example.ui.screens.RouletteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TextoScreen
import com.example.ui.theme.AdaptiveCardPalette
import com.example.ui.theme.WiggleTheme
import com.example.ui.theme.extractAdaptiveCardPalette
import com.example.ui.theme.getCachedAdaptiveCardPalette
import com.example.ui.viewmodel.ArtSpinViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    var adaptivePalette by remember(settings.themeMode, topReferencePath) {
        mutableStateOf(
            if (settings.themeMode == AppThemeMode.ADAPTIVE_CARD) {
                getCachedAdaptiveCardPalette(topReferencePath)
            } else {
                null
            }
        )
    }

    LaunchedEffect(settings.themeMode, topReferencePath) {
        adaptivePalette = if (settings.themeMode == AppThemeMode.ADAPTIVE_CARD) {
            getCachedAdaptiveCardPalette(topReferencePath) ?: extractAdaptiveCardPalette(topReferencePath)
        } else {
            null
        }
    }

    val isLightTheme = settings.themeMode == AppThemeMode.PAPER ||
        (settings.themeMode == AppThemeMode.ADAPTIVE_CARD && (adaptivePalette?.isLight == true))
    val strings = remember(settings.language) { stringsForLanguage(settings.language) }
    val primaryFontFamily = remember(settings.primaryFontKey, importedFontsSnapshot) {
        resolveUiFontFamily(settings.primaryFontKey, importedFontsSnapshot)
    }
    val secondaryFontFamily = remember(settings.secondaryFontKey, importedFontsSnapshot) {
        resolveUiFontFamily(settings.secondaryFontKey, importedFontsSnapshot)
    }
    val timerFontFamily = remember(settings.timerFontKey, importedFontsSnapshot) {
        resolveUiFontFamily(settings.timerFontKey, importedFontsSnapshot)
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

    LaunchedEffect(firebaseAuth) {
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
        delay(1150L)
        showLaunchWordmark = false
    }

    val overlayHost = remember { StudioOverlayHostState() }

    CompositionLocalProvider(
        LocalStudioStrings provides strings,
        LocalStudioOverlayHost provides overlayHost
    ) {
        WiggleTheme(
            themeMode = settings.themeMode,
            primaryFontFamily = primaryFontFamily,
            secondaryFontFamily = secondaryFontFamily,
            adaptivePalette = adaptivePalette
        ) {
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
                            onSelectTheme = { mode -> scope.launch { settingsStore.update { it.copy(themeMode = mode) } } },
                            onSelectPrimaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(primaryFontKey = keyStr) } } },
                            onSelectSecondaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(secondaryFontKey = keyStr) } } },
                            onSelectTimerFont = { keyStr -> scope.launch { settingsStore.update { it.copy(timerFontKey = keyStr) } } },
                            timerFontFamily = timerFontFamily,
                            onSelectLanguage = { lang -> scope.launch { settingsStore.update { it.copy(language = lang) } } },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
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
                            onToggleShowCardBlur = { show -> scope.launch { settingsStore.update { it.copy(showCardBlur = show) } } },
                            onUpdateBlurIntensity = { intensity -> scope.launch { settingsStore.update { it.copy(blurIntensity = intensity.coerceIn(6, 40)) } } },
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
                            onSelectTheme = { mode -> scope.launch { settingsStore.update { it.copy(themeMode = mode) } } },
                            onSelectPrimaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(primaryFontKey = keyStr) } } },
                            onSelectSecondaryFont = { keyStr -> scope.launch { settingsStore.update { it.copy(secondaryFontKey = keyStr) } } },
                            onSelectTimerFont = { keyStr -> scope.launch { settingsStore.update { it.copy(timerFontKey = keyStr) } } },
                            timerFontFamily = timerFontFamily,
                            onSelectLanguage = { lang -> scope.launch { settingsStore.update { it.copy(language = lang) } } },
                            onToggleAppFullscreen = { full -> scope.launch { settingsStore.update { it.copy(isAppFullscreen = full) } } },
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
                            onToggleShowCardBlur = { show -> scope.launch { settingsStore.update { it.copy(showCardBlur = show) } } },
                            onUpdateBlurIntensity = { intensity -> scope.launch { settingsStore.update { it.copy(blurIntensity = intensity.coerceIn(6, 40)) } } },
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

@Composable
fun WiggleStudioRoot(
    currentUserId: String,
    isGuestMode: Boolean,
    isSigningIn: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    settings: StudioSettings,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectPrimaryFont: (String) -> Unit,
    onSelectSecondaryFont: (String) -> Unit,
    onSelectTimerFont: (String) -> Unit,
    timerFontFamily: FontFamily,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit,
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit,
    onToggleShowCardBlur: (Boolean) -> Unit,
    onUpdateBlurIntensity: (Int) -> Unit,
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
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
                    wheelLocksStore = WheelLocksStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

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
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val collageCardIds by viewModel.collageCardIds.collectAsStateWithLifecycle()
    val savedPalettes by viewModel.savedPalettes.collectAsStateWithLifecycle()
    val refSessionState by viewModel.refSessionState.collectAsStateWithLifecycle()
    val selectedWheelId by viewModel.selectedWheelId.collectAsStateWithLifecycle()
    val lastWinningWord by viewModel.lastWinningWord.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val lockedWordsByWheel by viewModel.lockedWordsByWheel.collectAsStateWithLifecycle()
    val autoLockAfterSpin by viewModel.autoLockAfterSpin.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()

    LaunchedEffect(referenceCards.firstOrNull()?.filePath) {
        onTopReferencePathChanged(referenceCards.firstOrNull()?.filePath)
    }

    LaunchedEffect(importedFonts) {
        onImportedFontsChanged(importedFonts)
    }

    val visibleTabs = remember(settings.enabledTabs) {
        StudioTab.entries.filter { it == StudioTab.SETTINGS || it.name in settings.enabledTabs }
    }

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.REFERENCES) }
    var isBoardFullscreen by rememberSaveable { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingWheel by remember { mutableStateOf<ArtistWheel?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            val labelText = tab.labelFor(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (settings.asteriskTabIcons) {
                                        if (tab == StudioTab.SETTINGS) {
                                            EricaWIcon(
                                                contentDescription = labelText,
                                                selected = selected
                                            )
                                        } else {
                                            EricaAsteriskIcon(
                                                contentDescription = labelText,
                                                selected = selected
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = labelText
                                        )
                                    }
                                },
                                label = if (settings.hideTabLabels) {
                                    null
                                } else {
                                    {
                                        Text(
                                            text = labelText,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                HeaderTranslucentAsteriskWatermark(
                    visible = settings.showHeaderAsteriskWatermark && !hideChrome,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .size(340.dp)
                        .align(Alignment.TopStart)
                        .offset(x = (-90).dp, y = (-80).dp)
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && !hideChrome) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = currentTab == tab
                                    val labelText = tab.labelFor(strings)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            if (settings.asteriskTabIcons) {
                                                if (tab == StudioTab.SETTINGS) {
                                                    EricaWIcon(
                                                        contentDescription = labelText,
                                                        selected = selected
                                                    )
                                                } else {
                                                    EricaAsteriskIcon(
                                                        contentDescription = labelText,
                                                        selected = selected
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = labelText
                                                )
                                            }
                                        },
                                        label = if (settings.hideTabLabels) {
                                            null
                                        } else {
                                            { Text(labelText, maxLines = 1, softWrap = false) }
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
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
                                onImportUris = viewModel::importReferenceImages,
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
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.TEXTO -> TextoScreen(
                                cards = textCards,
                                presentationSlides = presentationSlides,
                                importedFonts = importedFonts,
                                collageCardIds = collageCardIds,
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
                                onToggleCardInCollage = viewModel::toggleCardInCollage,
                                onSetCollageSlotCard = viewModel::setCollageSlotCard,
                                onImportCustomFont = viewModel::importCustomFont,
                                onImportGoogleFont = viewModel::importGoogleFont,
                                onDeleteCustomFont = viewModel::deleteCustomFont,
                                onImportBackgroundImage = viewModel::importTextCardBackgroundImage,
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.COLOR -> ColorScreen(
                                savedPalettes = savedPalettes,
                                onSavePalette = viewModel::saveColorPalette,
                                onDeletePalette = viewModel::deleteColorPalette,
                                onShowMessage = viewModel::showStudioMessage
                            )

                            StudioTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                importedFonts = importedFonts,
                                autoLockAfterSpin = autoLockAfterSpin,
                                isGuestMode = isGuestMode,
                                isSigningIn = isSigningIn,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                onSelectTheme = onSelectTheme,
                                onSelectPrimaryFont = onSelectPrimaryFont,
                                onSelectSecondaryFont = onSelectSecondaryFont,
                                onSelectTimerFont = onSelectTimerFont,
                                onImportCustomFont = viewModel::importCustomFont,
                                onImportGoogleFont = viewModel::importGoogleFont,
                                onSelectLanguage = onSelectLanguage,
                                onToggleAppFullscreen = onToggleAppFullscreen,
                                onToggleHideTabLabels = onToggleHideTabLabels,
                                onToggleAsteriskTabIcons = onToggleAsteriskTabIcons,
                                onToggleAsteriskRoulettePointer = onToggleAsteriskRoulettePointer,
                                onToggleHeaderAsteriskWatermark = onToggleHeaderAsteriskWatermark,
                                onToggleShowCardPixelation = onToggleShowCardPixelation,
                                onTogglePixelDimPreset = onTogglePixelDimPreset,
                                onToggleShowCardBlur = onToggleShowCardBlur,
                                onUpdateBlurIntensity = onUpdateBlurIntensity,
                                onToggleTabEnabled = onToggleTabEnabled,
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
