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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.resolveUiFontDisplayName
import com.example.data.resolveUiFontFamily
import com.example.model.ImportedFontItem
import com.example.model.StudioFontOption
import com.example.ui.components.GoogleFontsBrowserDialog
import kotlin.math.roundToInt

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
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectPrimaryFont: (String) -> Unit,
    onSelectSecondaryFont: (String) -> Unit,
    onSelectTimerFont: (String) -> Unit = {},
    onImportCustomFont: (Uri) -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem> = { Result.failure(UnsupportedOperationException()) },
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAppFullscreen: (Boolean) -> Unit,
    onToggleHideTabLabels: (Boolean) -> Unit,
    onToggleAsteriskTabIcons: (Boolean) -> Unit,
    onToggleAsteriskRoulettePointer: (Boolean) -> Unit,
    onToggleHeaderAsteriskWatermark: (Boolean) -> Unit = {},
    onToggleShowCardPixelation: (Boolean) -> Unit,
    onTogglePixelDimPreset: (Int) -> Unit = {},
    onToggleShowCardBlur: (Boolean) -> Unit = {},
    onUpdateBlurIntensity: (Int) -> Unit = {},
    onToggleTabEnabled: (StudioTab, Boolean) -> Unit,
    onToggleSoundEnabled: (Boolean) -> Unit,
    onToggleAutoLockAfterSpin: () -> Unit,
    onRestoreStarterDecks: () -> Unit,
    onResetPreferences: () -> Unit,
    onSignOut: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var pickingFontSlot by remember { mutableStateOf<String?>(null) } // "primary", "secondary", "timer"
    var googleFontTargetSlot by remember { mutableStateOf<String?>(null) }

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
            val existingNames = base.map { it.second }.toSet()
            val extraStudio = StudioFontOption.entries
                .filter { it.displayName !in existingNames }
                .map { it.name to it.displayName }
            base + extraStudio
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
                                                        tint = if (mode == AppThemeMode.PAPER) Color.Black else Color.White,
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
                    val primaryDisplay = remember(settings.primaryFontKey, importedFonts) {
                        resolveUiFontDisplayName(settings.primaryFontKey, importedFonts)
                    }
                    val primaryFamily = remember(settings.primaryFontKey, importedFonts) {
                        resolveUiFontFamily(settings.primaryFontKey, importedFonts)
                    }
                    val secondaryDisplay = remember(settings.secondaryFontKey, importedFonts) {
                        resolveUiFontDisplayName(settings.secondaryFontKey, importedFonts)
                    }
                    val secondaryFamily = remember(settings.secondaryFontKey, importedFonts) {
                        resolveUiFontFamily(settings.secondaryFontKey, importedFonts)
                    }

                    val timerDisplay = remember(settings.timerFontKey, importedFonts) {
                        resolveUiFontDisplayName(settings.timerFontKey, importedFonts)
                    }
                    val timerFamily = remember(settings.timerFontKey, importedFonts) {
                        resolveUiFontFamily(settings.timerFontKey, importedFonts)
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.PieChart,
                        title = strings.asteriskRouletteTitle,
                        subtitle = strings.asteriskRouletteSubtitle,
                        checked = settings.asteriskRoulettePointer,
                        onCheckedChange = onToggleAsteriskRoulettePointer,
                        testTag = "settings_asterisk_roulette_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.headerAsteriskWatermarkTitle,
                        subtitle = strings.headerAsteriskWatermarkSubtitle,
                        checked = settings.showHeaderAsteriskWatermark,
                        onCheckedChange = onToggleHeaderAsteriskWatermark,
                        testTag = "settings_header_asterisk_watermark_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.GridOn,
                        title = strings.cardPixelationSettingTitle,
                        subtitle = strings.cardPixelationSettingSubtitle,
                        checked = settings.showCardPixelation,
                        onCheckedChange = onToggleShowCardPixelation,
                        testTag = "settings_card_pixelation_switch"
                    )

                    if (settings.showCardPixelation) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ALL_AVAILABLE_PIXEL_DIMS.forEach { dim ->
                                    val enabled = dim in settings.enabledPixelDims
                                    FilterChip(
                                        selected = enabled,
                                        onClick = { onTogglePixelDimPreset(dim) },
                                        label = {
                                            Text(
                                                text = "${dim}×${dim}",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag("pixel_preset_chip_$dim")
                                    )
                                }
                            }
                        }
                    }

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

                    StudioTab.entries.forEachIndexed { idx, tab ->
                        val tabLabel = tab.labelFor(strings)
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
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (isSettingsTab) {
                                    Text(
                                        text = strings.alwaysVisible,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isChecked,
                                enabled = !isSettingsTab,
                                onCheckedChange = { checked -> onToggleTabEnabled(tab, checked) },
                                modifier = Modifier.testTag("toggle_tab_${tab.name.lowercase()}")
                            )
                        }

                        if (idx < StudioTab.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        // 4. Studio & Audio Card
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

                    SettingsSwitchRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = strings.soundEffectsTitle,
                        subtitle = strings.soundEffectsSubtitle,
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSoundEnabled,
                        testTag = "settings_sound_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Lock,
                        title = strings.autoLockWheelTitle,
                        subtitle = strings.autoLockWheelSubtitle,
                        checked = autoLockAfterSpin,
                        onCheckedChange = { onToggleAutoLockAfterSpin() },
                        testTag = "settings_autolock_wheel_switch"
                    )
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
