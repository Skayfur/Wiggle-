package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import com.example.ui.components.resolveStudioTabIcon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.StudioTab
import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.AppBackupManager
import com.example.data.AppFontChoice
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.AppUpdateCheckResult
import com.example.data.BoardZoomIndicatorMode
import com.example.data.GitHubReleaseValidator
import com.example.data.LocalStudioStrings
import com.example.data.NamedStudioTheme
import com.example.data.StoragePathSummary
import com.example.data.StudioIconPack
import com.example.data.StudioSettings
import com.example.data.TabCustomThemeData
import com.example.data.localizedLabel
import com.example.data.normalizeTabOrder
import com.example.data.resolveUiFontDisplayName
import com.example.data.resolveUiFontFamily
import com.example.model.ImportedFontItem
import com.example.model.RouletteShapeMode
import com.example.model.StudioFontOption
import com.example.model.encodePixelGrid
import com.example.model.formatPixelGridLabel
import com.example.model.toComposeColorOrNull
import com.example.ui.components.AdaptiveFontPickerOverlay
import com.example.ui.components.EricaAsteriskIcon
import com.example.ui.components.GoogleFontsBrowserDialog
import com.example.ui.components.PickerFontEntry
import com.example.ui.components.TabThemeEditorDialog
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val WiggleSettingsLogoFontFamily = FontFamily(Font(R.font.erica_one))

private enum class SettingsSectionId {
    APPEARANCE,
    TABS,
    TYPOGRAPHY,
    BOARD_FILTERS,
    CARDS_AUDIO,
    PERFORMANCE,
    BACKUP_DEV
}

internal data class SettingsTabVisibility(
    val showTimerFont: Boolean,
    val showAsteriskRoulettePointer: Boolean,
    val showCardPixelationToggle: Boolean,
    val showPixelPresetBuilderEvenWithoutRefToggle: Boolean,
    val showCardBlurSettings: Boolean,
    val showDoubleReferenceCards: Boolean,
    val showReferenceBlackMargin: Boolean,
    val showRefCustomTimer: Boolean,
    val showSoundEffects: Boolean,
    val showRouletteStudioOptions: Boolean,
    val showRestoreStarterDecks: Boolean
) {
    val showStudioAudioCard: Boolean get() = showSoundEffects || showRouletteStudioOptions
}

internal fun computeSettingsTabVisibility(enabledTabs: Set<String>): SettingsTabVisibility {
    val hasReferences = StudioTab.REFERENCES.name in enabledTabs
    val hasBoard = StudioTab.BOARD.name in enabledTabs
    val hasTexto = StudioTab.TEXTO.name in enabledTabs
    val hasColor = StudioTab.COLOR.name in enabledTabs
    val hasRoulette = StudioTab.ROULETTE.name in enabledTabs
    val hasSketchbook = StudioTab.SKETCHBOOK.name in enabledTabs
    return SettingsTabVisibility(
        showTimerFont = hasReferences || hasRoulette,
        showAsteriskRoulettePointer = hasRoulette,
        showCardPixelationToggle = hasReferences,
        showPixelPresetBuilderEvenWithoutRefToggle = hasBoard || hasTexto || hasColor || hasSketchbook,
        showCardBlurSettings = hasReferences || hasBoard,
        showDoubleReferenceCards = hasReferences,
        showReferenceBlackMargin = hasReferences,
        showRefCustomTimer = hasReferences,
        showSoundEffects = hasReferences || hasRoulette || hasSketchbook,
        showRouletteStudioOptions = hasRoulette,
        showRestoreStarterDecks = hasRoulette
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    importedFonts: List<ImportedFontItem>,
    autoLockAfterSpin: Boolean,
    isGuestMode: Boolean,
    isSigningIn: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    hasActiveAdaptivePalette: Boolean = false,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSaveCurrentAdaptiveTheme: () -> Unit = {},
    onSelectPrimaryFont: (String) -> Unit,
    onSelectSecondaryFont: (String) -> Unit,
    onSelectTimerFont: (String) -> Unit = {},
    onImportCustomFont: (Uri) -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onSelectLanguage: (AppLanguage?) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onSaveTabCustomTheme: (StudioTab, TabCustomThemeData) -> Unit = { _, _ -> },
    onResetTabCustomTheme: (StudioTab) -> Unit = {},
    onSaveNamedTheme: (String, TabCustomThemeData, String) -> Unit = { _, _, _ -> },
    onDeleteSavedTheme: (String) -> Unit = {},
    onApplySavedThemeGlobally: (TabCustomThemeData) -> Unit = {},
    onSaveCurrentAdaptiveToLibrary: (String) -> Unit = {},
    onSelectIconPack: (StudioIconPack) -> Unit = {},
    onSelectUiWidthDpOverride: (Int) -> Unit = {},
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit = {},
    onToggleAnimateHeaderAsterisk: (Boolean) -> Unit = {},
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit = {},
    onAddCustomPixelPreset: (Int) -> Unit = {},
    onToggleShowCardBlur: (Boolean) -> Unit = {},
    onUpdateBlurIntensity: (Int) -> Unit = {},
    onSelectBoardZoomIndicatorMode: (BoardZoomIndicatorMode) -> Unit = {},
    onToggleHideFilterSavePngButtons: (Boolean) -> Unit = {},
    onToggleDoubleReferenceCards: (Boolean) -> Unit = {},
    onToggleReferenceBlackMargin: (Boolean) -> Unit = {},
    onToggleHideReferenceTimer: (Boolean) -> Unit = {},
    onUpdateRefCustomTimerSeconds: (Int) -> Unit = {},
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
    onToggleRouletteShowDividers: (Boolean) -> Unit = {},
    onSelectRouletteShape: (RouletteShapeMode) -> Unit = {},
    onToggleRouletteSyncCardColors: (Boolean) -> Unit = {},
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onMoveTabOrder: (StudioTab, Int) -> Unit = { _, _ -> },
    onRenameTab: (StudioTab, String) -> Unit = { _, _ -> },
    onToggleSoundEnabled: (Boolean) -> Unit,
    onToggleAutoLockAfterSpin: () -> Unit,
    onRestoreStarterDecks: () -> Unit,
    onResetPreferences: () -> Unit,
    onSignOut: () -> Unit,
    onSignInClick: () -> Unit,
    currentVersionName: String = BuildConfig.VERSION_NAME,
    isCheckingUpdate: Boolean = false,
    updateCheckResult: AppUpdateCheckResult? = null,
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateUrl: (String) -> Unit = {},
    onBackupRestored: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStudioStrings.current
    val systemLanguage = AppLanguage.fromLocale()
    val effectiveLanguage = if (settings.followSystemLanguage) systemLanguage else settings.language
    val tabVisibility = remember(settings.enabledTabs) {
        computeSettingsTabVisibility(settings.enabledTabs)
    }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var pickingFontSlot by remember { mutableStateOf<String?>(null) }
    var googleFontTargetSlot by remember { mutableStateOf<String?>(null) }
    var pendingResetAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var editingTabThemeTarget by remember { mutableStateOf<StudioTab?>(null) }
    var showSaveAdaptiveLibraryDialog by remember { mutableStateOf(false) }
    var adaptiveThemeNameDraft by remember { mutableStateOf("") }
    var pickingTabForSavedTheme by remember { mutableStateOf<NamedStudioTheme?>(null) }
    var storageSummary by remember { mutableStateOf<StoragePathSummary?>(null) }
    var isBackupBusy by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    // Keep Performance expanded by default for immediate access & fast first composition;
    // collapse heavy secondary cards by default to eliminate Settings tab lag.
    var expandedSections by rememberSaveable {
        mutableStateOf(setOf(SettingsSectionId.PERFORMANCE.name))
    }
    val listState = rememberLazyListState()

    fun isSectionExpanded(id: SettingsSectionId): Boolean = id.name in expandedSections
    fun toggleSection(id: SettingsSectionId) {
        expandedSections = if (id.name in expandedSections) {
            expandedSections - id.name
        } else {
            expandedSections + id.name
        }
    }

    LaunchedEffect(Unit) {
        storageSummary = AppBackupManager.getStorageSummary(context)
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBackupBusy = true
                try {
                    AppBackupManager.exportBackupZip(context, uri, currentVersionName)
                        .onSuccess { res ->
                            onShowMessage("${strings.backupExportSuccessMsg} (${res.fileCount})")
                        }
                        .onFailure { err ->
                            onShowMessage(err.localizedMessage ?: strings.backupErrorMsg)
                        }
                } finally {
                    isBackupBusy = false
                }
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    pendingRestoreUri?.let { restoreUri ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = strings.backupRestoreBtn,
            message = strings.backupRestoreConfirmMsg,
            confirmLabel = strings.backupRestoreBtn,
            onConfirm = {
                pendingRestoreUri = null
                scope.launch {
                    isBackupBusy = true
                    try {
                        AppBackupManager.restoreBackupZip(context, restoreUri)
                            .onSuccess {
                                storageSummary = AppBackupManager.getStorageSummary(context)
                                onShowMessage(strings.backupRestoreSuccessMsg)
                                onBackupRestored()
                            }
                            .onFailure { err ->
                                onShowMessage(err.localizedMessage ?: strings.backupErrorMsg)
                            }
                    } finally {
                        isBackupBusy = false
                    }
                }
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    pendingResetAction?.let { (label, action) ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = label,
            message = strings.confirmResetWarningMsg,
            confirmLabel = label,
            onConfirm = {
                action()
                pendingResetAction = null
            },
            onDismiss = { pendingResetAction = null }
        )
    }

    var renamingTab by remember { mutableStateOf<StudioTab?>(null) }
    var renameTabDraft by remember { mutableStateOf("") }
    var customPixelCols by remember { mutableIntStateOf(3) }
    var customPixelRows by remember { mutableIntStateOf(5) }

    val fontImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCustomFont(uri)
        }
    }

    editingTabThemeTarget?.let { targetTab ->
        TabThemeEditorDialog(
            initialTab = targetTab,
            settings = settings,
            importedFonts = importedFonts,
            onImportCustomFont = onImportCustomFont,
            onImportGoogleFont = onImportGoogleFont,
            onSaveTabTheme = onSaveTabCustomTheme,
            onResetTabTheme = onResetTabCustomTheme,
            onDismiss = { editingTabThemeTarget = null },
            onSaveNamedTheme = { name, data ->
                onSaveNamedTheme(name, data, "CUSTOM")
                onShowMessage(strings.savedThemeSavedMsg)
            },
            onApplyThemeGlobally = { data ->
                onApplySavedThemeGlobally(data)
                onShowMessage(strings.savedThemeAppliedMsg)
            },
            onDeleteSavedTheme = onDeleteSavedTheme
        )
    }

    if (showSaveAdaptiveLibraryDialog) {
        AlertDialog(
            onDismissRequest = { showSaveAdaptiveLibraryDialog = false },
            title = { Text(strings.saveThemeToLibraryBtn) },
            text = {
                OutlinedTextField(
                    value = adaptiveThemeNameDraft,
                    onValueChange = { if (it.length <= 32) adaptiveThemeNameDraft = it },
                    label = { Text(strings.themeNamePromptLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adaptive_theme_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = adaptiveThemeNameDraft.trim().ifBlank { strings.savedThemeAdaptiveBadge }
                        onSaveCurrentAdaptiveToLibrary(name)
                        onShowMessage(strings.savedThemeSavedMsg)
                        showSaveAdaptiveLibraryDialog = false
                    },
                    modifier = Modifier.testTag("adaptive_theme_name_confirm_btn")
                ) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAdaptiveLibraryDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    pickingTabForSavedTheme?.let { themeItem ->
        AlertDialog(
            onDismissRequest = { pickingTabForSavedTheme = null },
            title = { Text("${strings.applyThemeToTabBtn}: ${themeItem.name}") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(StudioTab.entries, key = { it.name }) { tab ->
                        val tabLabel = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() }
                            ?: tab.labelFor(strings)
                        Surface(
                            onClick = {
                                onSaveTabCustomTheme(tab, themeItem.themeData.copy(enabled = true))
                                onShowMessage("${strings.savedThemeAppliedMsg}: $tabLabel")
                                pickingTabForSavedTheme = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("saved_theme_pick_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = resolveStudioTabIcon(tab, true, settings.iconPack),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(tabLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pickingTabForSavedTheme = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (googleFontTargetSlot != null) {
        val targetSlot = googleFontTargetSlot!!
        GoogleFontsBrowserDialog(
            importedFonts = importedFonts,
            onDownloadFamily = onImportGoogleFont,
            onFontReady = { item ->
                when (targetSlot) {
                    "primary" -> onSelectPrimaryFont(item.fontKey)
                    "secondary" -> onSelectSecondaryFont(item.fontKey)
                    "timer" -> onSelectTimerFont(item.fontKey)
                }
            },
            onDismiss = { googleFontTargetSlot = null }
        )
    }

    if (pickingFontSlot != null) {
        val slot = pickingFontSlot!!
        val currentKey = when (slot) {
            "primary" -> settings.primaryFontKey
            "secondary" -> settings.secondaryFontKey
            else -> settings.timerFontKey
        }
        val dialogTitle = when (slot) {
            "primary" -> strings.primaryFontLabel
            "secondary" -> strings.secondaryFontLabel
            else -> strings.timerFontLabel
        }
        fun applyPickedKey(k: String) {
            when (slot) {
                "primary" -> onSelectPrimaryFont(k)
                "secondary" -> onSelectSecondaryFont(k)
                else -> onSelectTimerFont(k)
            }
            pickingFontSlot = null
        }
        val builtinItems = remember {
            val base = AppFontChoice.entries.map { it.name to it.displayName }
            val existingKeys = base.map { it.first }.toSet()
            val existingNames = base.map { it.second }.toSet()
            val extraStudio = StudioFontOption.entries
                .filter { it.name !in existingKeys && it.displayName !in existingNames }
                .map { it.name to it.displayName }
            (base + extraStudio).distinctBy { it.first }
        }
        val pickerEntries = remember(importedFonts, builtinItems) {
            buildList {
                importedFonts.forEach { custom ->
                    add(
                        PickerFontEntry(
                            key = custom.fontKey,
                            displayName = custom.displayName,
                            fontFamily = resolveUiFontFamily(custom.fontKey, importedFonts),
                            isImported = true,
                            deleteId = null
                        )
                    )
                }
                builtinItems.forEach { (key, displayName) ->
                    add(
                        PickerFontEntry(
                            key = key,
                            displayName = displayName,
                            fontFamily = resolveUiFontFamily(key, emptyList()),
                            isImported = false,
                            deleteId = null
                        )
                    )
                }
            }
        }
        val previewSample = if (slot == "timer") "00:45 · 12:30" else "Aa Bb 123"
        AdaptiveFontPickerOverlay(
            overlayKey = "settings_font_picker",
            title = dialogTitle,
            selectedFontKey = currentKey,
            previewText = previewSample,
            entries = pickerEntries,
            onSelectFont = { applyPickedKey(it) },
            onOpenGoogleFonts = {
                val target = slot
                pickingFontSlot = null
                googleFontTargetSlot = target
            },
            onImportLocalFont = { fontImportLauncher.launch(arrayOf("*/*")) },
            onDeleteImportedFont = null,
            onDismiss = { pickingFontSlot = null }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.languageLabel) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "AUTO") {
                        val selected = settings.followSystemLanguage
                        Surface(
                            onClick = {
                                onSelectLanguage(null)
                                showLanguageDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag("language_option_auto")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.languageAutoLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = systemLanguage.nativeName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    items(AppLanguage.entries, key = { it.name }) { lang ->
                        val selected = !settings.followSystemLanguage && settings.language == lang
                        Surface(
                            onClick = {
                                onSelectLanguage(lang)
                                showLanguageDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag("language_option_${lang.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (renamingTab != null) {
        val targetTab = renamingTab!!
        AlertDialog(
            onDismissRequest = { renamingTab = null },
            title = { Text(strings.renameTabTitle) },
            text = {
                OutlinedTextField(
                    value = renameTabDraft,
                    onValueChange = { if (it.length <= 24) renameTabDraft = it },
                    placeholder = { Text(targetTab.labelFor(strings)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            onRenameTab(targetTab, "")
                            renamingTab = null
                        }
                    ) {
                        Text(strings.renameTabResetBtn)
                    }
                    Button(
                        onClick = {
                            onRenameTab(targetTab, renameTabDraft.trim())
                            renamingTab = null
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTab = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    val allSectionIds = remember { SettingsSectionId.entries.map { it.name }.toSet() }
    val allExpanded = expandedSections.containsAll(allSectionIds)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_main_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "settings_header_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
                TextButton(
                    onClick = {
                        expandedSections = if (allExpanded) emptySet() else allSectionIds
                    },
                    modifier = Modifier.testTag("settings_expand_collapse_all_button")
                ) {
                    Icon(
                        imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (allExpanded) strings.settingsCollapseAllBtn else strings.settingsExpandAllBtn,
                        maxLines = 1
                    )
                }
            }
        }

        // 1. Compact Wiggle* identity card
        item(key = "settings_brand_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("settings_brand_logo"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Wiggle",
                            fontFamily = WiggleSettingsLogoFontFamily,
                            fontSize = 38.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        EricaAsteriskIcon(
                            contentDescription = null,
                            size = 22.dp,
                            tint = MaterialTheme.colorScheme.onSurface,
                            rotationDeg = 0f,
                            selected = true,
                            modifier = Modifier.padding(start = 1.dp, bottom = 8.dp)
                        )
                    }
                    Text(
                        text = "v$currentVersionName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isGuestMode) {
                        Spacer(Modifier.height(8.dp))
                        val accountLabel = userDisplayName?.takeIf { it.isNotBlank() }
                            ?: userEmail
                            ?: strings.googleConnectedLabel
                        Text(
                            text = accountLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }

        // Mini-section 1: Appearance & Screen (moved first, logical UI grouping)
        item(key = "sec_appearance") {
            CollapsibleSettingsCard(
                sectionKey = "appearance",
                icon = Icons.Rounded.Palette,
                title = strings.settingsCatAppearance,
                badge = settings.themeMode.localizedLabel(strings),
                expanded = isSectionExpanded(SettingsSectionId.APPEARANCE),
                onToggleExpand = { toggleSection(SettingsSectionId.APPEARANCE) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = strings.appThemeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.chunked(2).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowModes.forEach { mode ->
                                val selected = settings.themeMode == mode
                                val previewBrush = when (mode) {
                                    AppThemeMode.OBSIDIAN -> Brush.linearGradient(listOf(Color(0xFF121215), Color(0xFF1A1A1F)))
                                    AppThemeMode.AMOLED -> Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF0A0A0E)))
                                    AppThemeMode.DARK_GRAY -> Brush.linearGradient(listOf(Color(0xFF1F2024), Color(0xFF2B2D32)))
                                    AppThemeMode.SLATE -> Brush.linearGradient(listOf(Color(0xFF313540), Color(0xFF434957)))
                                    AppThemeMode.PAPER -> Brush.linearGradient(listOf(Color(0xFFF6F6F8), Color(0xFFE6E6EC)))
                                    AppThemeMode.ADAPTIVE_CARD_AUTO -> Brush.sweepGradient(
                                        listOf(Color(0xFFC84B31), Color(0xFFFFECB8), Color(0xFFCCE9DF), Color(0xFF2D4F6C), Color(0xFFC84B31))
                                    )
                                    AppThemeMode.ADAPTIVE_CARD -> Brush.sweepGradient(
                                        listOf(Color(0xFFC84B31), Color(0xFFD99B38), Color(0xFF5C8374), Color(0xFF2D4F6C), Color(0xFFC84B31))
                                    )
                                    AppThemeMode.ADAPTIVE_CARD_LIGHT -> Brush.sweepGradient(
                                        listOf(Color(0xFFFFD3BA), Color(0xFFFFECB8), Color(0xFFCCE9DF), Color(0xFFD2E1F7), Color(0xFFFFD3BA))
                                    )
                                    AppThemeMode.SAVED_ADAPTIVE -> {
                                        val savedP = settings.savedAdaptivePalette
                                        val c1 = savedP?.primaryHex?.toComposeColorOrNull() ?: Color(0xFFD99B38)
                                        val c2 = savedP?.backgroundHex?.toComposeColorOrNull() ?: Color(0xFF24262F)
                                        Brush.linearGradient(listOf(c1, c2))
                                    }
                                    AppThemeMode.CUSTOM_SAVED -> {
                                        val gc = settings.globalCustomTheme
                                        val c1 = gc?.primaryHex?.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                                        val c2 = gc?.backgroundHex?.toComposeColorOrNull() ?: Color(0xFF141519)
                                        Brush.linearGradient(listOf(c1, c2))
                                    }
                                }
                                val checkTint = if (
                                    mode == AppThemeMode.PAPER ||
                                    mode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
                                    (mode == AppThemeMode.SAVED_ADAPTIVE && settings.savedAdaptivePalette?.isLight == true) ||
                                    (mode == AppThemeMode.CUSTOM_SAVED && settings.globalCustomTheme?.isLight == true)
                                ) Color.Black else Color.White
                                Surface(
                                    onClick = { onSelectTheme(mode) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_option_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(previewBrush)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = checkTint,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = mode.localizedLabel(strings),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (rowModes.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    val canSaveAdaptive = (settings.themeMode == AppThemeMode.ADAPTIVE_CARD_AUTO ||
                        settings.themeMode == AppThemeMode.ADAPTIVE_CARD ||
                        settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT) && hasActiveAdaptivePalette
                    val canSaveToLibraryFromAdaptive = canSaveAdaptive ||
                        (settings.themeMode == AppThemeMode.SAVED_ADAPTIVE && settings.savedAdaptivePalette != null)
                    if (canSaveAdaptive || canSaveToLibraryFromAdaptive) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canSaveAdaptive) {
                                OutlinedButton(
                                    onClick = onSaveCurrentAdaptiveTheme,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("save_adaptive_theme_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.saveAdaptiveThemeBtn, maxLines = 1)
                                }
                            }
                            if (canSaveToLibraryFromAdaptive) {
                                OutlinedButton(
                                    onClick = {
                                        adaptiveThemeNameDraft = "${strings.savedThemeAdaptiveBadge} ${settings.savedThemes.size + 1}"
                                        showSaveAdaptiveLibraryDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("save_adaptive_to_library_btn")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.saveThemeToLibraryBtn, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Per-Tab Custom Themes section
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_per_tab_theme_section")
                ) {
                    val activeTabThemeCount = settings.tabCustomThemes.values.count { it.enabled }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.tabCustomThemesTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (activeTabThemeCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = activeTabThemeCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = strings.tabCustomThemesSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                editingTabThemeTarget = StudioTab.entries.firstOrNull {
                                    settings.tabCustomThemes[it.name]?.enabled == true
                                } ?: StudioTab.REFERENCES
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("settings_per_tab_theme_btn")
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.tabCustomThemesEditBtn, maxLines = 1, softWrap = false)
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(StudioTab.entries, key = { "pt_${it.name}" }) { tab ->
                            val customCfg = settings.tabCustomThemes[tab.name]?.takeIf { it.enabled }
                            val tabLabel = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() }
                                ?: tab.labelFor(strings)
                            FilterChip(
                                selected = customCfg != null,
                                onClick = { editingTabThemeTarget = tab },
                                leadingIcon = if (customCfg != null) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    customCfg.primaryHex.toComposeColorOrNull()
                                                        ?: MaterialTheme.colorScheme.primary
                                                )
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    }
                                } else null,
                                label = { Text(tabLabel, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("per_tab_theme_chip_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Saved Themes Library (apply any saved custom/adaptive theme to a tab or globally)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_saved_themes_library")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.savedThemesLibraryTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.savedThemes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = settings.savedThemes.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (settings.savedThemes.isEmpty()) {
                        Text(
                            text = strings.savedThemesEmptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            settings.savedThemes.forEach { savedTheme ->
                                val bgC = savedTheme.themeData.backgroundHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.background
                                val sfC = savedTheme.themeData.surfaceHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surface
                                val pC = savedTheme.themeData.primaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                                val sC = savedTheme.themeData.secondaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.secondary
                                val isGlobalActive = settings.themeMode == AppThemeMode.CUSTOM_SAVED &&
                                    settings.globalCustomTheme == savedTheme.themeData.copy(enabled = true)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isGlobalActive) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = if (isGlobalActive) 1.5.dp else 1.dp,
                                        color = if (isGlobalActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_theme_card_${savedTheme.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                                listOf(bgC, sfC, pC, sC).forEach { col ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(col)
                                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = savedTheme.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (savedTheme.source == "ADAPTIVE") {
                                                        strings.savedThemeAdaptiveBadge
                                                    } else {
                                                        strings.savedThemeCustomBadge
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteSavedTheme(savedTheme.id) },
                                                modifier = Modifier.testTag("saved_theme_delete_${savedTheme.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = strings.deleteBtn,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onApplySavedThemeGlobally(savedTheme.themeData.copy(enabled = true))
                                                    onShowMessage("${strings.savedThemeAppliedMsg}: ${savedTheme.name}")
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("saved_theme_apply_app_${savedTheme.id}")
                                            ) {
                                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.applyThemeToAppBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { pickingTabForSavedTheme = savedTheme },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("saved_theme_apply_tab_${savedTheme.id}")
                                            ) {
                                                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.applyThemeToTabBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Icon Pack Selector (Material vs Phosphor)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_icon_pack_section")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.iconPackTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.iconPackSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            StudioIconPack.MATERIAL to strings.iconPackMaterialLabel,
                            StudioIconPack.PHOSPHOR to strings.iconPackPhosphorLabel
                        ).forEach { (pack, label) ->
                            val isSelected = settings.iconPack == pack
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectIconPack(pack) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_icon_pack_${pack.name.lowercase()}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsSwitchRow(
                    icon = Icons.Rounded.LightMode,
                    title = strings.keepScreenOnTitle,
                    subtitle = strings.keepScreenOnSubtitle,
                    checked = settings.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    testTag = "settings_keep_screen_on_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsSwitchRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = strings.appFullscreenTitle,
                    subtitle = strings.appFullscreenSubtitle,
                    checked = settings.isAppFullscreen,
                    onCheckedChange = onToggleAppFullscreen,
                    testTag = "settings_app_fullscreen_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.uiWidthSettingTitle,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = strings.uiWidthSettingSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (settings.uiWidthDpOverride == 0) {
                                strings.uiWidthSystemLabel
                            } else {
                                "${settings.uiWidthDpOverride} dp"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 380, 420, 460, 500, 540).forEach { dpVal ->
                            FilterChip(
                                selected = settings.uiWidthDpOverride == dpVal,
                                onClick = { onSelectUiWidthDpOverride(dpVal) },
                                label = {
                                    Text(
                                        text = if (dpVal == 0) strings.uiWidthSystemLabel else "${dpVal}dp",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("ui_width_preset_$dpVal")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    val base = if (settings.uiWidthDpOverride == 0) 420 else settings.uiWidthDpOverride
                                    onSelectUiWidthDpOverride((base - 10).coerceIn(360, 600))
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("ui_width_decrease_button")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = if (settings.uiWidthDpOverride == 0) strings.uiWidthSystemLabel else "${settings.uiWidthDpOverride} dp",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = {
                                    val base = if (settings.uiWidthDpOverride == 0) 420 else settings.uiWidthDpOverride
                                    onSelectUiWidthDpOverride((base + 10).coerceIn(360, 600))
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("ui_width_increase_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = strings.headerAsteriskWatermarkTitle,
                    subtitle = strings.headerAsteriskWatermarkSubtitle,
                    checked = settings.showHeaderAsteriskWatermark,
                    onCheckedChange = onToggleHeaderAsteriskWatermark,
                    testTag = "settings_header_asterisk_watermark_switch"
                )

                if (settings.showHeaderAsteriskWatermark) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = strings.animateHeaderAsteriskTitle,
                        subtitle = strings.animateHeaderAsteriskSubtitle,
                        checked = settings.animateHeaderAsteriskWatermark,
                        onCheckedChange = onToggleAnimateHeaderAsterisk,
                        testTag = "settings_animate_header_asterisk_switch"
                    )
                }
            }
        }

        // Mini-section 2: Navigation & Tabs (tab bar style + order/rename/enable unified)
        item(key = "sec_tabs") {
            CollapsibleSettingsCard(
                sectionKey = "tabs",
                icon = Icons.Rounded.ViewCarousel,
                title = strings.settingsCatTabs,
                badge = "${settings.enabledTabs.size}",
                expanded = isSectionExpanded(SettingsSectionId.TABS),
                onToggleExpand = { toggleSection(SettingsSectionId.TABS) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                SectionHeader(icon = Icons.Rounded.Palette, title = strings.settingsSubTabsStyle)
                SettingsSwitchRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = strings.hideTabLabelsTitle,
                    subtitle = strings.hideTabLabelsSubtitle,
                    checked = settings.hideTabLabels,
                    onCheckedChange = onToggleHideTabLabels,
                    testTag = "settings_hide_tab_labels_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = strings.asteriskTabIconsTitle,
                    subtitle = strings.asteriskTabIconsSubtitle,
                    checked = settings.asteriskTabIcons,
                    onCheckedChange = onToggleAsteriskTabIcons,
                    testTag = "settings_asterisk_tabs_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SectionHeader(icon = Icons.Rounded.ViewCarousel, title = strings.settingsSubTabsOrder)

                val orderedTabs = remember(settings.tabOrder) {
                    val byName = StudioTab.entries.associateBy { it.name }
                    normalizeTabOrder(settings.tabOrder).mapNotNull { byName[it] }
                }
                orderedTabs.forEachIndexed { idx, tab ->
                    val defaultLabel = tab.labelFor(strings)
                    val tabLabel = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() } ?: defaultLabel
                    val isSettingsTab = tab == StudioTab.SETTINGS
                    val isChecked = isSettingsTab || tab.name in settings.enabledTabs

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSettingsTab) {
                                onToggleTabEnabled(tab, !isChecked)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = resolveStudioTabIcon(tab, true, settings.iconPack),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSettingsTab) {
                                Text(
                                    text = strings.alwaysVisible,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { onMoveTabOrder(tab, -1) },
                            enabled = idx > 0,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("move_tab_up_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = strings.tabMoveUpDesc,
                                tint = if (idx > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onMoveTabOrder(tab, 1) },
                            enabled = idx < orderedTabs.lastIndex,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("move_tab_down_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = strings.tabMoveDownDesc,
                                tint = if (idx < orderedTabs.lastIndex) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                renameTabDraft = settings.customTabNames[tab.name].orEmpty().ifBlank { defaultLabel }
                                renamingTab = tab
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("rename_tab_${tab.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.renameTabTitle,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Switch(
                            checked = isChecked,
                            enabled = !isSettingsTab,
                            onCheckedChange = { checked -> onToggleTabEnabled(tab, checked) },
                            modifier = Modifier.testTag("toggle_tab_${tab.name.lowercase()}")
                        )
                    }

                    if (idx < orderedTabs.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // Mini-section 3: Fonts & Language
        item(key = "sec_typography") {
            CollapsibleSettingsCard(
                sectionKey = "typography",
                icon = Icons.Rounded.TextFields,
                title = strings.settingsCatTypographyLang,
                badge = effectiveLanguage.nativeName,
                expanded = isSectionExpanded(SettingsSectionId.TYPOGRAPHY),
                onToggleExpand = { toggleSection(SettingsSectionId.TYPOGRAPHY) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Surface(
                    onClick = { showLanguageDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_language_picker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (settings.followSystemLanguage) {
                                    "${strings.languageAutoLabel} · ${effectiveLanguage.nativeName}"
                                } else {
                                    effectiveLanguage.nativeName
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val primaryDisplay = remember(settings.primaryFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontDisplayName(settings.primaryFontKey, importedFonts, effectiveLanguage)
                }
                val primaryFamily = remember(settings.primaryFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontFamily(settings.primaryFontKey, importedFonts, effectiveLanguage)
                }
                val secondaryDisplay = remember(settings.secondaryFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontDisplayName(settings.secondaryFontKey, importedFonts, effectiveLanguage)
                }
                val secondaryFamily = remember(settings.secondaryFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontFamily(settings.secondaryFontKey, importedFonts, effectiveLanguage)
                }
                val timerDisplay = remember(settings.timerFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontDisplayName(settings.timerFontKey, importedFonts, effectiveLanguage)
                }
                val timerFamily = remember(settings.timerFontKey, effectiveLanguage, importedFonts) {
                    resolveUiFontFamily(settings.timerFontKey, importedFonts, effectiveLanguage)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontPickerTile(
                        label = strings.primaryFontLabel,
                        value = primaryDisplay,
                        fontFamily = primaryFamily,
                        onClick = { pickingFontSlot = "primary" },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("primary_font_picker_button")
                    )
                    FontPickerTile(
                        label = strings.secondaryFontLabel,
                        value = secondaryDisplay,
                        fontFamily = secondaryFamily,
                        onClick = { pickingFontSlot = "secondary" },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("secondary_font_picker_button")
                    )
                }

                if (tabVisibility.showTimerFont) {
                    FontPickerTile(
                        label = strings.timerFontLabel,
                        value = timerDisplay,
                        fontFamily = timerFamily,
                        leadingIcon = Icons.Rounded.Timer,
                        onClick = { pickingFontSlot = "timer" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timer_font_picker_button")
                    )
                }
            }
        }

        // Mini-section 4: Board & Filters (Zoom marker, NSFW, Pixelation, Hide filter PNG)
        item(key = "sec_board_filters") {
            CollapsibleSettingsCard(
                sectionKey = "board_filters",
                icon = Icons.Rounded.Dashboard,
                title = strings.settingsCatBoardFilters,
                expanded = isSectionExpanded(SettingsSectionId.BOARD_FILTERS),
                onToggleExpand = { toggleSection(SettingsSectionId.BOARD_FILTERS) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                // Board Zoom Marker Mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.boardZoomIndicatorTitle,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = strings.boardZoomIndicatorSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modes = listOf(
                            BoardZoomIndicatorMode.OFF to strings.boardZoomIndicatorOff,
                            BoardZoomIndicatorMode.ON_GESTURE_END to strings.boardZoomIndicatorOnRelease,
                            BoardZoomIndicatorMode.REALTIME to strings.boardZoomIndicatorRealtime
                        )
                        modes.forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.boardZoomIndicatorMode == mode,
                                onClick = { onSelectBoardZoomIndicatorMode(mode) },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("settings_zoom_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                if (tabVisibility.showCardBlurSettings || tabVisibility.showCardPixelationToggle) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SectionHeader(icon = Icons.Rounded.BlurOn, title = strings.settingsSubFilters)
                }

                if (tabVisibility.showCardBlurSettings) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.BlurOn,
                        title = strings.blurSettingTitle,
                        subtitle = strings.blurSettingSubtitle,
                        checked = settings.showCardBlur,
                        onCheckedChange = onToggleShowCardBlur,
                        testTag = "settings_card_blur_switch"
                    )
                    if (settings.showCardBlur) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.blurIntensityLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${settings.blurIntensity} px",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.blurIntensity.toFloat(),
                                onValueChange = { onUpdateBlurIntensity(it.roundToInt().coerceIn(6, 40)) },
                                valueRange = 6f..40f,
                                modifier = Modifier.testTag("settings_blur_intensity_slider")
                            )
                        }
                    }
                }

                val showPixelPresetsBlock =
                    (tabVisibility.showCardPixelationToggle && settings.showCardPixelation) ||
                        (!tabVisibility.showCardPixelationToggle && tabVisibility.showPixelPresetBuilderEvenWithoutRefToggle)

                if (tabVisibility.showCardPixelationToggle || showPixelPresetsBlock) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                if (tabVisibility.showCardPixelationToggle) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.GridOn,
                        title = strings.cardPixelationSettingTitle,
                        subtitle = strings.cardPixelationSettingSubtitle,
                        checked = settings.showCardPixelation,
                        onCheckedChange = onToggleShowCardPixelation,
                        testTag = "settings_card_pixelation_switch"
                    )
                }

                if (showPixelPresetsBlock) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.pixelPresetsSettingTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.pixelPresetsSettingSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val allVisibleDims = remember(settings.enabledPixelDims) {
                            (ALL_AVAILABLE_PIXEL_DIMS + settings.enabledPixelDims).distinct()
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allVisibleDims.forEach { dim ->
                                val enabled = dim in settings.enabledPixelDims
                                FilterChip(
                                    selected = enabled,
                                    onClick = { onTogglePixelDimPreset(dim) },
                                    label = { Text(formatPixelGridLabel(dim), maxLines = 1, softWrap = false) },
                                    modifier = Modifier.testTag("pixel_preset_chip_$dim")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.pixelCustomColsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { if (customPixelCols > 2) customPixelCols-- },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = customPixelCols.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { if (customPixelCols < 24) customPixelCols++ },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.pixelCustomRowsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { if (customPixelRows > 2) customPixelRows-- },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = customPixelRows.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { if (customPixelRows < 24) customPixelRows++ },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onAddCustomPixelPreset(encodePixelGrid(customPixelCols, customPixelRows)) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(strings.pixelAddPresetBtn, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    icon = Icons.Rounded.Download,
                    title = strings.hideFilterSavePngTitle,
                    subtitle = strings.hideFilterSavePngSubtitle,
                    checked = !settings.hideFilterSavePngButtons,
                    onCheckedChange = { showSaveButtons ->
                        onToggleHideFilterSavePngButtons(!showSaveButtons)
                    },
                    testTag = "settings_hide_filter_save_png_switch"
                )
            }
        }

        // Mini-section 5: Practice Cards, Audio & Roulette (grouped with subheaders)
        item(key = "sec_cards_audio") {
            CollapsibleSettingsCard(
                sectionKey = "cards_audio",
                icon = Icons.Rounded.PieChart,
                title = strings.settingsCatCardsRoulette,
                expanded = isSectionExpanded(SettingsSectionId.CARDS_AUDIO),
                onToggleExpand = { toggleSection(SettingsSectionId.CARDS_AUDIO) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                val hasPracticeSection = tabVisibility.showDoubleReferenceCards ||
                    tabVisibility.showReferenceBlackMargin ||
                    tabVisibility.showRefCustomTimer
                if (hasPracticeSection) {
                    SectionHeader(icon = Icons.Rounded.Compare, title = strings.settingsSubPracticeCards)
                }
                if (tabVisibility.showDoubleReferenceCards) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Compare,
                        title = strings.doubleRefCardsTitle,
                        subtitle = strings.doubleRefCardsSubtitle,
                        checked = settings.enableDoubleReferenceCards,
                        onCheckedChange = onToggleDoubleReferenceCards,
                        testTag = "settings_double_ref_cards_switch"
                    )
                }
                if (tabVisibility.showReferenceBlackMargin) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.CropFree,
                        title = strings.refBlackMarginTitle,
                        subtitle = strings.refBlackMarginSubtitle,
                        checked = settings.showReferenceBlackMargin,
                        onCheckedChange = onToggleReferenceBlackMargin,
                        testTag = "settings_ref_black_margin_switch"
                    )
                }
                if (tabVisibility.showRefCustomTimer) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.TimerOff,
                        title = strings.hideRefTimerTitle,
                        subtitle = strings.hideRefTimerSubtitle,
                        checked = settings.hideReferenceTimer,
                        onCheckedChange = onToggleHideReferenceTimer,
                        testTag = "settings_hide_ref_timer_switch"
                    )
                    if (!settings.hideReferenceTimer) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val customMin = (settings.refCustomTimerSeconds / 60).coerceIn(0, 180)
                        val customSec = (settings.refCustomTimerSeconds % 60).coerceIn(0, 59)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(strings.refCustomTimerTitle, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            strings.refCustomTimerSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (settings.refCustomTimerSeconds > 0) {
                                    TextButton(
                                        onClick = { onUpdateRefCustomTimerSeconds(0) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("settings_custom_timer_clear")
                                    ) {
                                        Text(strings.refCustomTimerClearBtn)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(strings.refCustomMinLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        IconButton(
                                            onClick = { onUpdateRefCustomTimerSeconds((customMin - 1).coerceAtLeast(0) * 60 + customSec) },
                                            modifier = Modifier.size(32.dp)
                                        ) { Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        Text(customMin.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        IconButton(
                                            onClick = { onUpdateRefCustomTimerSeconds((customMin + 1).coerceAtMost(180) * 60 + customSec) },
                                            modifier = Modifier.size(32.dp)
                                        ) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(strings.refCustomSecLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        IconButton(
                                            onClick = { onUpdateRefCustomTimerSeconds((settings.refCustomTimerSeconds - 1).coerceAtLeast(0)) },
                                            modifier = Modifier.size(32.dp)
                                        ) { Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        Text(customSec.toString().padStart(2, '0'), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        IconButton(
                                            onClick = { onUpdateRefCustomTimerSeconds((settings.refCustomTimerSeconds + 1).coerceAtMost(10800)) },
                                            modifier = Modifier.size(32.dp)
                                        ) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    }
                                    val previewText = if (settings.refCustomTimerSeconds > 0) "${customMin}:${customSec.toString().padStart(2, '0')}" else "--:--"
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (settings.refCustomTimerSeconds > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (tabVisibility.showSoundEffects) {
                    if (hasPracticeSection) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    SectionHeader(icon = Icons.Rounded.VolumeUp, title = strings.studioAudioSection)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = strings.soundEffectsTitle,
                        subtitle = strings.soundEffectsSubtitle,
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSoundEnabled,
                        testTag = "settings_sound_switch"
                    )
                }

                if (tabVisibility.showRouletteStudioOptions || tabVisibility.showAsteriskRoulettePointer || tabVisibility.showRestoreStarterDecks) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SectionHeader(icon = Icons.Rounded.PieChart, title = strings.tabRoulette)
                }

                if (tabVisibility.showAsteriskRoulettePointer) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.PieChart,
                        title = strings.asteriskRouletteTitle,
                        subtitle = strings.asteriskRouletteSubtitle,
                        checked = settings.asteriskRoulettePointer,
                        onCheckedChange = onToggleAsteriskRoulettePointer,
                        testTag = "settings_asterisk_roulette_switch"
                    )
                }

                if (tabVisibility.showRouletteStudioOptions) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Lock,
                        title = strings.autoLockWheelTitle,
                        subtitle = strings.autoLockWheelSubtitle,
                        checked = autoLockAfterSpin,
                        onCheckedChange = { onToggleAutoLockAfterSpin() },
                        testTag = "settings_autolock_wheel_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.PieChart,
                        title = strings.rouletteDividersTitle,
                        subtitle = strings.rouletteDividersSubtitle,
                        checked = settings.rouletteShowDividers,
                        onCheckedChange = onToggleRouletteShowDividers,
                        testTag = "settings_roulette_dividers_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = strings.rouletteSyncCardColorsTitle,
                        subtitle = strings.rouletteSyncCardColorsSubtitle,
                        checked = settings.rouletteSyncCardColors,
                        onCheckedChange = onToggleRouletteSyncCardColors,
                        testTag = "settings_roulette_sync_colors_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = strings.rouletteShapeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RouletteShapeMode.entries.forEach { shapeOpt ->
                            val label = when (shapeOpt) {
                                RouletteShapeMode.WAVY -> strings.rouletteShapeWavy
                                RouletteShapeMode.CIRCLE -> strings.rouletteShapeCircle
                                RouletteShapeMode.HEXAGON -> strings.rouletteShapeHexagon
                                RouletteShapeMode.STAR -> strings.rouletteShapeStar
                            }
                            FilterChip(
                                selected = settings.rouletteShape == shapeOpt,
                                onClick = { onSelectRouletteShape(shapeOpt) },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("roulette_shape_${shapeOpt.name.lowercase()}")
                            )
                        }
                    }
                }

                if (tabVisibility.showRestoreStarterDecks) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = { pendingResetAction = strings.restoreStarterDecks to onRestoreStarterDecks },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.restoreStarterDecks)
                    }
                }
            }
        }

        // Mini-section 6: Performance & Graphics (kept expanded by default for instant access)
        item(key = "sec_performance") {
            CollapsibleSettingsCard(
                sectionKey = "performance",
                icon = Icons.Rounded.Speed,
                title = strings.settingsCatPerformance,
                badge = if (settings.ultraPerformanceMode) "ON" else null,
                expanded = isSectionExpanded(SettingsSectionId.PERFORMANCE),
                highlighted = settings.ultraPerformanceMode,
                onToggleExpand = { toggleSection(SettingsSectionId.PERFORMANCE) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("settings_ultra_performance_card")
            ) {
                val rendererSummary = remember(context, strings.perfRendererLabel) {
                    val hasVulkan = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        runCatching {
                            context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
                        }.getOrDefault(false)
                    val glEs = runCatching {
                        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
                            ?.deviceConfigurationInfo?.glEsVersion
                    }.getOrNull().orEmpty().ifBlank { "3.0" }
                    val backend = if (hasVulkan) "HWUI GPU (Vulkan / OpenGL ES $glEs)" else "HWUI GPU (OpenGL ES $glEs)"
                    "${strings.perfRendererLabel}: $backend"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_perf_renderer_info")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = rendererSummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SettingsSwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = strings.ultraPerfModeTitle,
                    subtitle = strings.ultraPerfModeSubtitle,
                    checked = settings.ultraPerformanceMode,
                    onCheckedChange = onToggleUltraPerformanceMode,
                    testTag = "settings_ultra_performance_switch"
                )
                if (settings.ultraPerformanceMode) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.BlurOn,
                        title = strings.perfAntialiasingTitle,
                        subtitle = strings.perfAntialiasingSubtitle,
                        checked = settings.perfImageAntialiasing,
                        onCheckedChange = onTogglePerfImageAntialiasing,
                        testTag = "settings_perf_antialiasing_switch"
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Compress,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.perfDistantCompressionTitle,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = strings.perfDistantCompressionSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${settings.perfCompressionPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("settings_perf_compression_value")
                                )
                            }
                        }
                        Slider(
                            value = settings.perfCompressionPercent.toFloat(),
                            onValueChange = { onUpdatePerfCompressionPercent(it.roundToInt().coerceIn(0, 100)) },
                            valueRange = 0f..100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_perf_compression_slider")
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 25, 50, 75, 90, 100).forEach { pct ->
                                FilterChip(
                                    selected = settings.perfCompressionPercent == pct,
                                    onClick = { onUpdatePerfCompressionPercent(pct) },
                                    label = { Text("$pct%", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("settings_perf_compression_preset_$pct")
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.perfMaxTextureTitle,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = strings.perfMaxTextureSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(512, 768, 1024, 1440, 2048).forEach { capPx ->
                                FilterChip(
                                    selected = settings.perfMaxTexturePx == capPx,
                                    onClick = { onSelectPerfMaxTexturePx(capPx) },
                                    label = { Text("${capPx}px", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("settings_perf_max_tex_$capPx")
                                )
                            }
                        }
                    }
                    SettingsSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = strings.perfStrictCullingTitle,
                        subtitle = strings.perfStrictCullingSubtitle,
                        checked = settings.perfStrictViewportCulling,
                        onCheckedChange = onTogglePerfStrictCulling,
                        testTag = "settings_perf_strict_culling_switch"
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.TimerOff,
                        title = strings.perfPauseGifsTitle,
                        subtitle = strings.perfPauseGifsSubtitle,
                        checked = settings.perfPauseAnimatedBoardItems,
                        onCheckedChange = onTogglePerfPauseAnimated,
                        testTag = "settings_perf_pause_gifs_switch"
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = strings.perfForceRgb565Title,
                        subtitle = strings.perfForceRgb565Subtitle,
                        checked = settings.perfForceRgb565,
                        onCheckedChange = onTogglePerfForceRgb565,
                        testTag = "settings_perf_rgb565_switch"
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = strings.perfDeferDecodeTitle,
                        subtitle = strings.perfDeferDecodeSubtitle,
                        checked = settings.perfDeferDecodeWhileMoving,
                        onCheckedChange = onTogglePerfDeferDecode,
                        testTag = "settings_perf_defer_decode_switch"
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.LayersClear,
                        title = strings.perfDisableEffectsTitle,
                        subtitle = strings.perfDisableEffectsSubtitle,
                        checked = settings.perfDisableCanvasEffects,
                        onCheckedChange = onTogglePerfDisableEffects,
                        testTag = "settings_perf_disable_effects_switch"
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Bolt,
                        title = strings.perfReduceAnimsTitle,
                        subtitle = strings.perfReduceAnimsSubtitle,
                        checked = settings.perfReduceAppAnimations,
                        onCheckedChange = onTogglePerfReduceAnims,
                        testTag = "settings_perf_reduce_anims_switch"
                    )
                }
            }
        }

        // Mini-section 7: Storage Backup, GitHub Updates & Developer
        item(key = "sec_backup_dev") {
            CollapsibleSettingsCard(
                sectionKey = "backup_dev",
                icon = Icons.Rounded.Folder,
                title = strings.settingsCatBackupUpdates,
                badge = "v$currentVersionName",
                expanded = isSectionExpanded(SettingsSectionId.BACKUP_DEV),
                onToggleExpand = { toggleSection(SettingsSectionId.BACKUP_DEV) },
                animateTransitions = !settings.perfReduceAppAnimations,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("settings_storage_backup_card")
            ) {
                SectionHeader(icon = Icons.Rounded.Folder, title = strings.storageSectionTitle)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.storagePathLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = storageSummary?.filesDirPath ?: context.filesDir.absolutePath,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        storageSummary?.let { summary ->
                            Text(
                                text = "${summary.fileCount} · ${Formatter.formatShortFileSize(context, summary.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = strings.storagePathExplain,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isBackupBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val stamp = System.currentTimeMillis()
                            backupExportLauncher.launch("wiggle_backup_v${currentVersionName}_$stamp.zip")
                        },
                        enabled = !isBackupBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_backup_export_button")
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.backupExportBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            backupRestoreLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isBackupBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_backup_restore_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.backupRestoreBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SectionHeader(icon = Icons.Rounded.SystemUpdate, title = strings.updateSectionTitle)
                Text(
                    text = "${strings.updateCurrentVersionLabel}: Wiggle v$currentVersionName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("check_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.updateCheckingLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.updateCheckBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenUpdateUrl(GitHubReleaseValidator.REPO_URL) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("open_github_repo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = strings.updateOpenRepoBtn,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when (val result = updateCheckResult) {
                    is AppUpdateCheckResult.UpdateAvailable -> {
                        val rel = result.release
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${strings.updateAvailableTitle}: ${rel.tagName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (rel.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = rel.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onOpenUpdateUrl(rel.releasePageUrl) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_update_github_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.updateDownloadBtn)
                                }
                            }
                        }
                    }
                    is AppUpdateCheckResult.UpToDate -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("${strings.updateUpToDateMsg} (v${result.latestVersion})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AppUpdateCheckResult.NoReleasesYet -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text(strings.updateNoReleasesMsg, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    is AppUpdateCheckResult.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Text(strings.updateErrorMsg, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    null -> Unit
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SectionHeader(icon = Icons.Rounded.Code, title = strings.developerSectionTitle)
                SettingsSwitchRow(
                    icon = Icons.Rounded.ViewInAr,
                    title = strings.enableFbx3dTitle,
                    subtitle = strings.enableFbx3dSubtitle,
                    checked = settings.enableFbx3dImport,
                    onCheckedChange = onToggleEnableFbx3dImport,
                    testTag = "settings_enable_fbx_3d_switch"
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SectionHeader(icon = Icons.Rounded.RestartAlt, title = strings.settingsSubResetFactory)
                OutlinedButton(
                    onClick = { pendingResetAction = strings.resetAppearance to onResetPreferences },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_preferences_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.resetAppearance)
                }
            }
        }

        item(key = "settings_bottom_spacer") { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun CollapsibleSettingsCard(
    sectionKey: String,
    icon: ImageVector,
    title: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    highlighted: Boolean = false,
    animateTransitions: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 18.dp, vertical = 15.dp)
                    .testTag("settings_section_header_$sectionKey"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (animateTransitions) {
                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            } else if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun FontPickerTile(
    label: String,
    value: String,
    fontFamily: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector = Icons.Rounded.TextFields
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    fontFamily = fontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
