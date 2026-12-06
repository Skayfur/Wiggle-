package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.StudioTab
import com.example.data.ALL_AVAILABLE_PIXEL_DIMS
import com.example.data.AppFontChoice
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.LocalStudioStrings
import com.example.data.StudioSettings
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
import com.example.ui.components.GoogleFontsBrowserDialog
import kotlin.math.roundToInt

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
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onSelectUiWidthDpOverride: (Int) -> Unit = {},
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit = {},
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit = {},
    onAddCustomPixelPreset: (Int) -> Unit = {},
    onToggleShowCardBlur: (Boolean) -> Unit = {},
    onUpdateBlurIntensity: (Int) -> Unit = {},
    onToggleDoubleReferenceCards: (Boolean) -> Unit = {},
    onToggleReferenceBlackMargin: (Boolean) -> Unit = {},
    onUpdateRefCustomTimerSeconds: (Int) -> Unit = {},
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
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val tabVisibility = remember(settings.enabledTabs) {
        computeSettingsTabVisibility(settings.enabledTabs)
    }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var pickingFontSlot by remember { mutableStateOf<String?>(null) } // "primary", "secondary", "timer"
    var googleFontTargetSlot by remember { mutableStateOf<String?>(null) }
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
                googleFontTargetSlot = null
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
        AlertDialog(
            onDismissRequest = { pickingFontSlot = null },
            title = { Text(dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { fontImportLauncher.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.importShortBtn, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = slot
                                pickingFontSlot = null
                                googleFontTargetSlot = target
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.35f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.googleFontsTitle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (importedFonts.isNotEmpty()) {
                            items(importedFonts, key = { it.id }) { custom ->
                                val selected = currentKey == custom.fontKey
                                val family = remember(custom.filePath) {
                                    resolveUiFontFamily(custom.fontKey, importedFonts)
                                }
                                FontChoiceOptionRow(
                                    label = custom.displayName,
                                    badge = strings.importedBadge,
                                    fontFamily = family,
                                    selected = selected,
                                    onClick = { applyPickedKey(custom.fontKey) }
                                )
                            }
                        }
                        items(builtinItems, key = { it.first }) { (key, displayName) ->
                            val selected = currentKey == key
                            val family = remember(key) { resolveUiFontFamily(key, emptyList()) }
                            FontChoiceOptionRow(
                                label = displayName,
                                badge = null,
                                fontFamily = family,
                                selected = selected,
                                onClick = { applyPickedKey(key) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingFontSlot = null }) {
                    Text(strings.closeBtn)
                }
            }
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
                    items(AppLanguage.entries, key = { it.name }) { lang ->
                        val selected = settings.language == lang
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            )
        }

        // 1. Account Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wiggle",
                            style = MaterialTheme.typography.titleLarge
                        )
                        val subtitle = if (isGuestMode) {
                            strings.localModeLabel
                        } else {
                            userDisplayName?.takeIf { it.isNotBlank() }
                                ?: userEmail
                                ?: strings.googleConnectedLabel
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isGuestMode) {
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            modifier = Modifier.testTag("connect_google_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(strings.connectGoogle)
                            }
                        }
                    } else {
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

        // 2. Appearance Card (Theme, App Font, Language, Liquid Glass, Fullscreen, Tab Labels)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = strings.appearanceSection
                    )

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
                                        AppThemeMode.ADAPTIVE_CARD -> Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFC84B31),
                                                Color(0xFFD99B38),
                                                Color(0xFF5C8374),
                                                Color(0xFF2D4F6C),
                                                Color(0xFFC84B31)
                                            )
                                        )
                                        AppThemeMode.ADAPTIVE_CARD_LIGHT -> Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFFFD3BA),
                                                Color(0xFFFFECB8),
                                                Color(0xFFCCE9DF),
                                                Color(0xFFD2E1F7),
                                                Color(0xFFFFD3BA)
                                            )
                                        )
                                        AppThemeMode.SAVED_ADAPTIVE -> {
                                            val savedP = settings.savedAdaptivePalette
                                            val c1 = savedP?.primaryHex?.toComposeColorOrNull() ?: Color(0xFFD99B38)
                                            val c2 = savedP?.backgroundHex?.toComposeColorOrNull() ?: Color(0xFF24262F)
                                            Brush.linearGradient(listOf(c1, c2))
                                        }
                                    }
                                    val checkTint = if (
                                        mode == AppThemeMode.PAPER ||
                                        mode == AppThemeMode.ADAPTIVE_CARD_LIGHT ||
                                        (mode == AppThemeMode.SAVED_ADAPTIVE && settings.savedAdaptivePalette?.isLight == true)
                                    ) {
                                        Color.Black
                                    } else {
                                        Color.White
                                    }
                                    Surface(
                                        onClick = { onSelectTheme(mode) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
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
                            }
                        }

                        if ((settings.themeMode == AppThemeMode.ADAPTIVE_CARD || settings.themeMode == AppThemeMode.ADAPTIVE_CARD_LIGHT) && hasActiveAdaptivePalette) {
                            OutlinedButton(
                                onClick = onSaveCurrentAdaptiveTheme,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_adaptive_theme_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.saveAdaptiveThemeBtn)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Language Picker Row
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
                                    text = settings.language.nativeName,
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Primary & Secondary Font Pickers (supporting built-in & imported fonts)
                    val primaryDisplay = remember(settings.primaryFontKey, settings.language, importedFonts) {
                        resolveUiFontDisplayName(settings.primaryFontKey, importedFonts, settings.language)
                    }
                    val primaryFamily = remember(settings.primaryFontKey, settings.language, importedFonts) {
                        resolveUiFontFamily(settings.primaryFontKey, importedFonts, settings.language)
                    }
                    val secondaryDisplay = remember(settings.secondaryFontKey, settings.language, importedFonts) {
                        resolveUiFontDisplayName(settings.secondaryFontKey, importedFonts, settings.language)
                    }
                    val secondaryFamily = remember(settings.secondaryFontKey, settings.language, importedFonts) {
                        resolveUiFontFamily(settings.secondaryFontKey, importedFonts, settings.language)
                    }

                    val timerDisplay = remember(settings.timerFontKey, settings.language, importedFonts) {
                        resolveUiFontDisplayName(settings.timerFontKey, importedFonts, settings.language)
                    }
                    val timerFamily = remember(settings.timerFontKey, settings.language, importedFonts) {
                        resolveUiFontFamily(settings.timerFontKey, importedFonts, settings.language)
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

                    // UI Width (DPI scaling override)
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
                                    text = if (settings.uiWidthDpOverride == 0) {
                                        strings.uiWidthSystemLabel
                                    } else {
                                        "${settings.uiWidthDpOverride} dp"
                                    },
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
                        icon = Icons.Rounded.VisibilityOff,
                        title = strings.hideTabLabelsTitle,
                        subtitle = strings.hideTabLabelsSubtitle,
                        checked = settings.hideTabLabels,
                        onCheckedChange = onToggleHideTabLabels,
                        testTag = "settings_hide_tab_labels_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = strings.asteriskTabIconsTitle,
                        subtitle = strings.asteriskTabIconsSubtitle,
                        checked = settings.asteriskTabIcons,
                        onCheckedChange = onToggleAsteriskTabIcons,
                        testTag = "settings_asterisk_tabs_switch"
                    )

                    if (tabVisibility.showAsteriskRoulettePointer) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingsSwitchRow(
                            icon = Icons.Rounded.PieChart,
                            title = strings.asteriskRouletteTitle,
                            subtitle = strings.asteriskRouletteSubtitle,
                            checked = settings.asteriskRoulettePointer,
                            onCheckedChange = onToggleAsteriskRoulettePointer,
                            testTag = "settings_asterisk_roulette_switch"
                        )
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
                                        label = {
                                            Text(
                                                text = formatPixelGridLabel(dim),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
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

                    if (tabVisibility.showCardBlurSettings) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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

                    if (tabVisibility.showDoubleReferenceCards) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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

                        // Custom Exact Timer Duration for Reference Cards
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
                                        Text(
                                            text = strings.refCustomTimerTitle,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = strings.refCustomTimerSubtitle,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.refCustomMinLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextMin = (customMin - 1).coerceAtLeast(0)
                                                onUpdateRefCustomTimerSeconds(nextMin * 60 + customSec)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = customMin.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextMin = (customMin + 1).coerceAtMost(180)
                                                onUpdateRefCustomTimerSeconds(nextMin * 60 + customSec)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.refCustomSecLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextTotal = (settings.refCustomTimerSeconds - 1).coerceAtLeast(0)
                                                onUpdateRefCustomTimerSeconds(nextTotal)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = customSec.toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextTotal = (settings.refCustomTimerSeconds + 1).coerceAtMost(10800)
                                                onUpdateRefCustomTimerSeconds(nextTotal)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    val previewText = if (settings.refCustomTimerSeconds > 0) {
                                        "${customMin}:${customSec.toString().padStart(2, '0')}"
                                    } else {
                                        "--:--"
                                    }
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
            }
        }

        // 3. Individual Bottom Tabs Enable/Disable Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.ViewCarousel,
                        title = strings.visibleTabsSection
                    )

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
                                imageVector = tab.selectedIcon,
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
        }

        // 4. Studio & Audio Card (only rendered when at least one child setting belongs to an enabled tab)
        if (tabVisibility.showStudioAudioCard) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            icon = Icons.Rounded.VolumeUp,
                            title = strings.studioAudioSection
                        )

                        if (tabVisibility.showSoundEffects) {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.VolumeUp,
                                title = strings.soundEffectsTitle,
                                subtitle = strings.soundEffectsSubtitle,
                                checked = settings.soundEnabled,
                                onCheckedChange = onToggleSoundEnabled,
                                testTag = "settings_sound_switch"
                            )
                        }

                        if (tabVisibility.showSoundEffects && tabVisibility.showRouletteStudioOptions) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (tabVisibility.showRouletteStudioOptions) {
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
                    }
                }
            }
        }

        // 5. Tools & Maintenance Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.PieChart,
                        title = strings.toolsSection
                    )

                    if (tabVisibility.showRestoreStarterDecks) {
                        OutlinedButton(
                            onClick = onRestoreStarterDecks,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.restoreStarterDecks)
                        }
                    }

                    OutlinedButton(
                        onClick = onResetPreferences,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.resetAppearance)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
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
    fontFamily: androidx.compose.ui.text.font.FontFamily,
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

@Composable
private fun FontChoiceOptionRow(
    label: String,
    badge: String?,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    fontFamily = fontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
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
