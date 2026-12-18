package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.StudioTab
import com.example.data.AppFontChoice
import com.example.data.LocalStudioStrings
import com.example.data.NamedStudioTheme
import com.example.data.StudioSettings
import com.example.data.TabCustomThemeData
import com.example.data.resolveUiFontDisplayName
import com.example.data.resolveUiFontFamily
import com.example.model.ImportedFontItem
import com.example.model.StudioFontOption
import com.example.model.StudioUnifiedPalette
import com.example.model.toComposeColorOrNull

private enum class ThemeColorSlot {
    PRIMARY,
    SECONDARY,
    BACKGROUND,
    SURFACE,
    CARD,
    TEXT,
    BORDER
}

private enum class ThemeFontSlot {
    PRIMARY,
    SECONDARY
}

private fun colorToHex6(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return "#%06X".format(rgb)
}

private fun defaultDarkTabTheme(): TabCustomThemeData = TabCustomThemeData(
    enabled = true,
    isLight = false,
    primaryHex = "#E0E1E6",
    secondaryHex = "#B3B5BC",
    backgroundHex = "#141519",
    surfaceHex = "#1C1D22",
    cardHex = "#25272E",
    textHex = "#F3F4F7",
    borderHex = "#3A3C46"
)

private fun defaultLightTabTheme(): TabCustomThemeData = TabCustomThemeData(
    enabled = true,
    isLight = true,
    primaryHex = "#3D3E47",
    secondaryHex = "#5D5F6B",
    backgroundHex = "#F4F5F8",
    surfaceHex = "#FFFFFF",
    cardHex = "#EAECEF",
    textHex = "#16171D",
    borderHex = "#CFD3DF"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabThemeEditorDialog(
    initialTab: StudioTab,
    settings: StudioSettings,
    importedFonts: List<ImportedFontItem>,
    onImportCustomFont: (Uri) -> Unit,
    onImportGoogleFont: suspend (String) -> Result<ImportedFontItem>,
    onSaveTabTheme: (StudioTab, TabCustomThemeData) -> Unit,
    onResetTabTheme: (StudioTab) -> Unit,
    onDismiss: () -> Unit,
    onSaveNamedTheme: (String, TabCustomThemeData) -> Unit = { _, _ -> },
    onApplyThemeGlobally: (TabCustomThemeData) -> Unit = {},
    onDeleteSavedTheme: (String) -> Unit = {}
) {
    val strings = LocalStudioStrings.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var draft by remember(selectedTab, settings.tabCustomThemes) {
        mutableStateOf(
            settings.tabCustomThemes[selectedTab.name] ?: defaultDarkTabTheme().copy(enabled = false)
        )
    }

    var editingColorSlot by remember { mutableStateOf<ThemeColorSlot?>(null) }
    var editingFontSlot by remember { mutableStateOf<ThemeFontSlot?>(null) }
    var showGoogleFontsBrowser by remember { mutableStateOf(false) }
    var showSaveNamePrompt by remember { mutableStateOf(false) }
    var saveThemeNameDraft by remember { mutableStateOf("") }

    val fontImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCustomFont(uri)
    }

    if (showGoogleFontsBrowser) {
        GoogleFontsBrowserDialog(
            importedFonts = importedFonts,
            onDownloadFamily = onImportGoogleFont,
            onFontReady = { item ->
                draft = when (editingFontSlot) {
                    ThemeFontSlot.PRIMARY -> draft.copy(enabled = true, primaryFontKey = item.fontKey)
                    ThemeFontSlot.SECONDARY -> draft.copy(enabled = true, secondaryFontKey = item.fontKey)
                    null -> draft
                }
            },
            onDismiss = { showGoogleFontsBrowser = false }
        )
    }

    fun slotLabel(slot: ThemeColorSlot): String = when (slot) {
        ThemeColorSlot.PRIMARY -> strings.colorPrimaryLabel
        ThemeColorSlot.SECONDARY -> strings.colorAccentLabel
        ThemeColorSlot.BACKGROUND -> strings.colorBackgroundLabel
        ThemeColorSlot.SURFACE -> strings.colorSurfaceLabel
        ThemeColorSlot.CARD -> strings.colorCardLabel
        ThemeColorSlot.TEXT -> strings.colorTextLabel
        ThemeColorSlot.BORDER -> strings.colorBorderLabel
    }

    fun slotHex(data: TabCustomThemeData, slot: ThemeColorSlot): String = when (slot) {
        ThemeColorSlot.PRIMARY -> data.primaryHex
        ThemeColorSlot.SECONDARY -> data.secondaryHex
        ThemeColorSlot.BACKGROUND -> data.backgroundHex
        ThemeColorSlot.SURFACE -> data.surfaceHex
        ThemeColorSlot.CARD -> data.cardHex
        ThemeColorSlot.TEXT -> data.textHex
        ThemeColorSlot.BORDER -> data.borderHex
    }

    fun withSlotHex(data: TabCustomThemeData, slot: ThemeColorSlot, hex: String): TabCustomThemeData =
        when (slot) {
            ThemeColorSlot.PRIMARY -> data.copy(enabled = true, primaryHex = hex)
            ThemeColorSlot.SECONDARY -> data.copy(enabled = true, secondaryHex = hex)
            ThemeColorSlot.BACKGROUND -> data.copy(enabled = true, backgroundHex = hex)
            ThemeColorSlot.SURFACE -> data.copy(enabled = true, surfaceHex = hex)
            ThemeColorSlot.CARD -> data.copy(enabled = true, cardHex = hex)
            ThemeColorSlot.TEXT -> data.copy(enabled = true, textHex = hex)
            ThemeColorSlot.BORDER -> data.copy(enabled = true, borderHex = hex)
        }

    StudioOverlayPortal(
        key = "tab_theme_editor_overlay",
        visible = true,
        onDismiss = onDismiss
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(40f)
                .background(Color.Black.copy(alpha = 0.56f))
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val isLandscape = maxWidth > maxHeight
                val dialogMaxWidth = if (isLandscape) (maxWidth * 0.96f).coerceAtMost(920.dp) else (maxWidth * 0.98f).coerceAtMost(600.dp)
                val dialogMaxHeight = (maxHeight * 0.96f).coerceAtLeast(220.dp).coerceAtMost(780.dp)

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = dialogMaxWidth)
                        .heightIn(max = dialogMaxHeight)
                        .pointerInput(Unit) {
                            detectTapGestures { /* swallow inside surface */ }
                        }
                        .testTag("tab_theme_editor_dialog")
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.tabCustomThemesTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("tab_theme_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                        }
                    }

                    // Tab Selector Strip
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(StudioTab.entries, key = { it.name }) { tab ->
                            val isSelected = selectedTab == tab
                            val hasCustom = settings.tabCustomThemes[tab.name]?.enabled == true
                            val customName = settings.customTabNames[tab.name]?.takeIf { it.isNotBlank() }
                                ?: tab.labelFor(strings)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTab = tab
                                    editingColorSlot = null
                                    editingFontSlot = null
                                },
                                leadingIcon = if (hasCustom) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        text = customName,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("tab_theme_selector_${tab.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Sub-views (inline Color Picker or Font Picker inside the Dialog window)
                    val activeColorSlot = editingColorSlot
                    val activeFontSlot = editingFontSlot

                    if (activeColorSlot != null) {
                        InlineTabColorPickerPane(
                            title = slotLabel(activeColorSlot),
                            initialHex = slotHex(draft, activeColorSlot),
                            stringsHexLabel = strings.colorHexLabel,
                            stringsHueLabel = strings.hueLabel,
                            stringsSatLabel = strings.saturationLabel,
                            stringsLightLabel = strings.lightnessLabel,
                            applyLabel = strings.applyBtn,
                            cancelLabel = strings.cancelBtn,
                            onApply = { chosenHex ->
                                draft = withSlotHex(draft, activeColorSlot, chosenHex)
                                editingColorSlot = null
                            },
                            onCancel = { editingColorSlot = null },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else if (activeFontSlot != null) {
                        val currentFontKey = when (activeFontSlot) {
                            ThemeFontSlot.PRIMARY -> draft.primaryFontKey
                            ThemeFontSlot.SECONDARY -> draft.secondaryFontKey
                        }
                        val slotTitle = when (activeFontSlot) {
                            ThemeFontSlot.PRIMARY -> strings.primaryFontLabel
                            ThemeFontSlot.SECONDARY -> strings.secondaryFontLabel
                        }
                        InlineTabFontPickerPane(
                            title = slotTitle,
                            selectedFontKey = currentFontKey,
                            importedFonts = importedFonts,
                            onSelectFontKey = { keyStr ->
                                draft = when (activeFontSlot) {
                                    ThemeFontSlot.PRIMARY -> draft.copy(enabled = true, primaryFontKey = keyStr)
                                    ThemeFontSlot.SECONDARY -> draft.copy(enabled = true, secondaryFontKey = keyStr)
                                }
                                editingFontSlot = null
                            },
                            onOpenGoogleFonts = { showGoogleFontsBrowser = true },
                            onImportLocalFont = { fontImportLauncher.launch(arrayOf("*/*")) },
                            onBack = { editingFontSlot = null },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        // Main editor body (responsive 2-column in landscape, 1-column in portrait)
                        val previewSection: @Composable () -> Unit = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Enable & Light Mode toggles
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.tabCustomThemesEnableLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp)
                                            )
                                            Switch(
                                                checked = draft.enabled,
                                                onCheckedChange = { draft = draft.copy(enabled = it) },
                                                modifier = Modifier.testTag("tab_theme_enable_switch")
                                            )
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (draft.isLight) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = strings.tabCustomThemesLightModeLabel,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            Switch(
                                                checked = draft.isLight,
                                                onCheckedChange = { light ->
                                                    val base = if (light) defaultLightTabTheme() else defaultDarkTabTheme()
                                                    draft = draft.copy(
                                                        enabled = true,
                                                        isLight = light,
                                                        backgroundHex = if (draft.backgroundHex == defaultDarkTabTheme().backgroundHex || draft.backgroundHex == defaultLightTabTheme().backgroundHex) base.backgroundHex else draft.backgroundHex,
                                                        surfaceHex = if (draft.surfaceHex == defaultDarkTabTheme().surfaceHex || draft.surfaceHex == defaultLightTabTheme().surfaceHex) base.surfaceHex else draft.surfaceHex,
                                                        cardHex = if (draft.cardHex == defaultDarkTabTheme().cardHex || draft.cardHex == defaultLightTabTheme().cardHex) base.cardHex else draft.cardHex,
                                                        textHex = if (draft.textHex == defaultDarkTabTheme().textHex || draft.textHex == defaultLightTabTheme().textHex) base.textHex else draft.textHex,
                                                        borderHex = if (draft.borderHex == defaultDarkTabTheme().borderHex || draft.borderHex == defaultLightTabTheme().borderHex) base.borderHex else draft.borderHex
                                                    )
                                                },
                                                modifier = Modifier.testTag("tab_theme_light_switch")
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val b = defaultDarkTabTheme()
                                                    draft = b.copy(
                                                        primaryFontKey = draft.primaryFontKey,
                                                        secondaryFontKey = draft.secondaryFontKey
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(strings.themeObsidian, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val b = defaultLightTabTheme()
                                                    draft = b.copy(
                                                        primaryFontKey = draft.primaryFontKey,
                                                        secondaryFontKey = draft.secondaryFontKey
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(strings.themePaper, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }

                                // Live Mini Preview Card
                                val pCol = draft.primaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                                val sCol = draft.secondaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.secondary
                                val bgCol = draft.backgroundHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.background
                                val surfCol = draft.surfaceHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surface
                                val cardCol = draft.cardHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.surfaceVariant
                                val txtCol = draft.textHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.onSurface
                                val brdCol = draft.borderHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.outlineVariant
                                val previewPrimaryFont = resolveUiFontFamily(
                                    draft.primaryFontKey.ifBlank { settings.primaryFontKey },
                                    importedFonts,
                                    settings.effectiveLanguage()
                                )
                                val previewSecondaryFont = resolveUiFontFamily(
                                    draft.secondaryFontKey.ifBlank { settings.secondaryFontKey },
                                    importedFonts,
                                    settings.effectiveLanguage()
                                )
                                val tabLabel = settings.customTabNames[selectedTab.name]?.takeIf { it.isNotBlank() }
                                    ?: selectedTab.labelFor(strings)

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = bgCol,
                                    border = BorderStroke(1.5.dp, brdCol),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = surfCol,
                                            border = BorderStroke(1.dp, brdCol)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = tabLabel,
                                                    color = txtCol,
                                                    fontFamily = previewPrimaryFont,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = pCol
                                                ) {
                                                    val onP = if (0.299f * pCol.red + 0.587f * pCol.green + 0.114f * pCol.blue > 0.58f) {
                                                        Color(0xFF111216)
                                                    } else {
                                                        Color(0xFFF8F9FA)
                                                    }
                                                    Text(
                                                        text = "Aa 123",
                                                        color = onP,
                                                        fontFamily = previewSecondaryFont,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cardCol,
                                            border = BorderStroke(1.dp, brdCol)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = strings.tabCustomThemesColorsTitle,
                                                    color = txtCol,
                                                    fontFamily = previewPrimaryFont,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = strings.tabCustomThemesSubtitle,
                                                    color = txtCol.copy(alpha = 0.8f),
                                                    fontFamily = previewSecondaryFont,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .height(4.dp)
                                                        .fillMaxWidth(0.45f)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(sCol)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val controlsSection: @Composable () -> Unit = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Saved Themes Library Strip (load into tab, apply globally, or delete)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tab_editor_saved_themes_section")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.savedThemesLibraryTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    val tabName = settings.customTabNames[selectedTab.name]?.takeIf { it.isNotBlank() }
                                                        ?: selectedTab.labelFor(strings)
                                                    saveThemeNameDraft = tabName
                                                    showSaveNamePrompt = true
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("tab_theme_save_to_library_btn")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.BookmarkAdd,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = strings.saveThemeToLibraryBtn,
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                        if (settings.savedThemes.isEmpty()) {
                                            Text(
                                                text = strings.savedThemesEmptyHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                items(settings.savedThemes, key = { it.id }) { saved ->
                                                    SavedThemeEditorChipCard(
                                                        item = saved,
                                                        adaptiveBadge = strings.savedThemeAdaptiveBadge,
                                                        customBadge = strings.savedThemeCustomBadge,
                                                        applyToAppLabel = strings.applyThemeToAppBtn,
                                                        deleteDesc = strings.deleteBtn,
                                                        onLoadIntoTab = {
                                                            draft = saved.themeData.copy(enabled = true)
                                                        },
                                                        onApplyGlobally = {
                                                            onApplyThemeGlobally(saved.themeData.copy(enabled = true))
                                                            onDismiss()
                                                        },
                                                        onDelete = { onDeleteSavedTheme(saved.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = strings.tabCustomThemesColorsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                ThemeColorSlot.entries.forEach { slot ->
                                    val hex = slotHex(draft, slot)
                                    val swatchColor = hex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                                    Surface(
                                        onClick = { editingColorSlot = slot },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("tab_theme_color_${slot.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                            Text(
                                                text = slotLabel(slot),
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = hex.uppercase(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.typographyLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                // Primary Font Selector Row
                                val effectivePrimaryName = if (draft.primaryFontKey.isBlank()) {
                                    "${resolveUiFontDisplayName(settings.primaryFontKey, importedFonts, settings.effectiveLanguage())} (${strings.languageAutoLabel})"
                                } else {
                                    resolveUiFontDisplayName(draft.primaryFontKey, importedFonts, settings.effectiveLanguage())
                                }
                                Surface(
                                    onClick = { editingFontSlot = ThemeFontSlot.PRIMARY },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("tab_theme_primary_font_btn")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(strings.primaryFontLabel, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = effectivePrimaryName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Secondary Font Selector Row
                                val effectiveSecondaryName = if (draft.secondaryFontKey.isBlank()) {
                                    "${resolveUiFontDisplayName(settings.secondaryFontKey, importedFonts, settings.effectiveLanguage())} (${strings.languageAutoLabel})"
                                } else {
                                    resolveUiFontDisplayName(draft.secondaryFontKey, importedFonts, settings.effectiveLanguage())
                                }
                                Surface(
                                    onClick = { editingFontSlot = ThemeFontSlot.SECONDARY },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("tab_theme_secondary_font_btn")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(strings.secondaryFontLabel, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = effectiveSecondaryName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isLandscape) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item(key = "preview") { previewSection() }
                                }
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item(key = "controls") { controlsSection() }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "preview") { previewSection() }
                                item(key = "controls") { controlsSection() }
                            }
                        }
                    }

                    // Bottom Action Bar
                    if (editingColorSlot == null && editingFontSlot == null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    onResetTabTheme(selectedTab)
                                    draft = defaultDarkTabTheme().copy(enabled = false)
                                },
                                modifier = Modifier.testTag("tab_theme_reset_btn")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.tabCustomThemesResetBtn, maxLines = 1)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onApplyThemeGlobally(draft.copy(enabled = true))
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("tab_theme_apply_global_btn")
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.applyThemeToAppBtn, maxLines = 1)
                                }
                                TextButton(onClick = onDismiss) {
                                    Text(strings.cancelBtn, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        onSaveTabTheme(selectedTab, draft)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("tab_theme_save_btn")
                                ) {
                                    Text(strings.saveBtn, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (showSaveNamePrompt) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(50f)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .pointerInput(Unit) {
                            detectTapGestures { showSaveNamePrompt = false }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 400.dp)
                            .padding(horizontal = 16.dp)
                            .pointerInput(Unit) { detectTapGestures { /* swallow */ } }
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.saveThemeToLibraryBtn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = saveThemeNameDraft,
                                onValueChange = { if (it.length <= 32) saveThemeNameDraft = it },
                                label = { Text(strings.themeNamePromptLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tab_theme_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showSaveNamePrompt = false }) {
                                    Text(strings.cancelBtn)
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val finalName = saveThemeNameDraft.trim().ifBlank {
                                            selectedTab.labelFor(strings)
                                        }
                                        onSaveNamedTheme(finalName, draft.copy(enabled = true))
                                        showSaveNamePrompt = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("tab_theme_name_confirm_btn")
                                ) {
                                    Text(strings.saveBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SavedThemeEditorChipCard(
    item: NamedStudioTheme,
    adaptiveBadge: String,
    customBadge: String,
    applyToAppLabel: String,
    deleteDesc: String,
    onLoadIntoTab: () -> Unit,
    onApplyGlobally: () -> Unit,
    onDelete: () -> Unit
) {
    val bgC = item.themeData.backgroundHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.background
    val pC = item.themeData.primaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
    val sC = item.themeData.secondaryHex.toComposeColorOrNull() ?: MaterialTheme.colorScheme.secondary
    Surface(
        onClick = onLoadIntoTab,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .widthIn(min = 170.dp, max = 230.dp)
            .testTag("editor_saved_theme_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                    listOf(bgC, pC, sC).forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (item.source == "ADAPTIVE") adaptiveBadge else customBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    TextButton(
                        onClick = onApplyGlobally,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("editor_saved_theme_global_${item.id}")
                    ) {
                        Text(applyToAppLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("editor_saved_theme_delete_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = deleteDesc,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineTabColorPickerPane(
    title: String,
    initialHex: String,
    stringsHexLabel: String,
    stringsHueLabel: String,
    stringsSatLabel: String,
    stringsLightLabel: String,
    applyLabel: String,
    cancelLabel: String,
    onApply: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startColor = remember(initialHex) { initialHex.toComposeColorOrNull() ?: Color(0xFF4A90E2) }
    val startHsv = remember(startColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(startColor.toArgb(), it) }
    }
    var hue by remember(initialHex) { mutableFloatStateOf(startHsv[0]) }
    var sat by remember(initialHex) { mutableFloatStateOf(startHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(startHsv[2]) }
    var hexInput by remember(initialHex) { mutableStateOf(initialHex.uppercase()) }

    val currentColor = remember(hue, sat, value) { Color.hsv(hue, sat, value) }

    fun syncHexFromHsv() {
        hexInput = colorToHex6(Color.hsv(hue, sat, value))
    }

    LazyColumn(
        modifier = modifier.testTag("tab_theme_color_picker_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hdr") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(currentColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(hexInput, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item(key = "hue") {
            Column {
                Text(stringsHueLabel, style = MaterialTheme.typography.labelMedium)
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..360f
                )
            }
        }
        item(key = "sat") {
            Column {
                Text("$stringsSatLabel (${(sat * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..1f
                )
            }
        }
        item(key = "val") {
            Column {
                Text("$stringsLightLabel (${(value * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        syncHexFromHsv()
                    },
                    valueRange = 0f..1f
                )
            }
        }
        item(key = "hex") {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val filtered = raw.uppercase().take(7)
                    hexInput = filtered
                    filtered.toComposeColorOrNull()?.let { parsed ->
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(parsed.toArgb(), hsv)
                        hue = hsv[0]
                        sat = hsv[1]
                        value = hsv[2]
                    }
                },
                label = { Text(stringsHexLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item(key = "presets") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioUnifiedPalette.colors30.forEachIndexed { idx, swatchRaw ->
                    val swatchColor = swatchRaw.toComposeColorOrNull() ?: return@forEachIndexed
                    val swatchHex = colorToHex6(swatchColor)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (swatchHex == hexInput) 2.5.dp else 1.dp,
                                color = if (swatchHex == hexInput) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .testTag("tab_theme_preset_swatch_$idx")
                            .clickable {
                                val hsv = FloatArray(3)
                                android.graphics.Color.colorToHSV(swatchColor.toArgb(), hsv)
                                hue = hsv[0]
                                sat = hsv[1]
                                value = hsv[2]
                                hexInput = swatchHex
                            }
                    )
                }
            }
        }
        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text(cancelLabel)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onApply(colorToHex6(currentColor)) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(applyLabel)
                }
            }
        }
    }
}

@Composable
private fun InlineTabFontPickerPane(
    title: String,
    selectedFontKey: String,
    importedFonts: List<ImportedFontItem>,
    onSelectFontKey: (String) -> Unit,
    onOpenGoogleFonts: () -> Unit,
    onImportLocalFont: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    var query by remember { mutableStateOf("") }
    val builtinItems = remember {
        val base = AppFontChoice.entries.map { it.name to it.displayName }
        val existingKeys = base.map { it.first }.toSet()
        val existingNames = base.map { it.second }.toSet()
        val extraStudio = StudioFontOption.entries
            .filter { it.name !in existingKeys && it.displayName !in existingNames }
            .map { it.name to it.displayName }
        (base + extraStudio).distinctBy { it.first }
    }
    val allEntries = remember(importedFonts, builtinItems) {
        buildList {
            importedFonts.forEach { custom ->
                add(
                    PickerFontEntry(
                        key = custom.fontKey,
                        displayName = custom.displayName,
                        fontFamily = resolveUiFontFamily(custom.fontKey, importedFonts),
                        isImported = true
                    )
                )
            }
            builtinItems.forEach { (key, displayName) ->
                add(
                    PickerFontEntry(
                        key = key,
                        displayName = displayName,
                        fontFamily = resolveUiFontFamily(key, emptyList()),
                        isImported = false
                    )
                )
            }
        }
    }
    val filtered = remember(allEntries, query) {
        val q = query.trim()
        if (q.isEmpty()) allEntries else allEntries.filter { it.displayName.contains(q, ignoreCase = true) }
    }

    Column(modifier = modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = onBack) {
                Text(strings.cancelBtn)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenGoogleFonts,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.googleFontsTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onImportLocalFont,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.importShortBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchGoogleFontsPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "global_default") {
                val isGlobal = selectedFontKey.isBlank()
                Surface(
                    onClick = { onSelectFontKey("") },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isGlobal) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isGlobal) 1.5.dp else 1.dp,
                        color = if (isGlobal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.languageAutoLabel, fontWeight = FontWeight.SemiBold)
                        if (isGlobal) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            items(filtered, key = { it.key }) { entry ->
                val isSelected = selectedFontKey == entry.key
                Surface(
                    onClick = { onSelectFontKey(entry.key) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                fontFamily = entry.fontFamily,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Aa Bb 123",
                                fontFamily = entry.fontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
