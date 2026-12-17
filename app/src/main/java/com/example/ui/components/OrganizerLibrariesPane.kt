package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.LocalStudioStrings
import com.example.data.StudioStrings
import com.example.model.ArtistWheel
import com.example.model.BoardWorkspace
import com.example.model.CharacterLibraryWorkspace
import com.example.model.CharacterRefLibrary
import com.example.model.ColorPaletteLibrary
import com.example.model.ReferenceStackWorkspace
import com.example.model.SketchbookWorkspace
import com.example.model.TextLibraryWorkspace
import com.example.model.toComposeColorOrNull
import java.io.File

enum class AppLibraryCategory {
    REFERENCES,
    BOARDS,
    SKETCHBOOKS,
    CHARACTERS,
    TEXTS,
    PALETTES,
    ROULETTES
}

fun AppLibraryCategory.localizedTitle(strings: StudioStrings): String = when (this) {
    AppLibraryCategory.REFERENCES -> strings.tabCards
    AppLibraryCategory.BOARDS -> strings.tabBoard
    AppLibraryCategory.SKETCHBOOKS -> strings.tabSketchbook
    AppLibraryCategory.CHARACTERS -> strings.tabCharacters
    AppLibraryCategory.TEXTS -> strings.tabText
    AppLibraryCategory.PALETTES -> strings.tabColor
    AppLibraryCategory.ROULETTES -> strings.tabRoulette
}

fun AppLibraryCategory.icon(): ImageVector = when (this) {
    AppLibraryCategory.REFERENCES -> Icons.Rounded.PhotoLibrary
    AppLibraryCategory.BOARDS -> Icons.Rounded.Dashboard
    AppLibraryCategory.SKETCHBOOKS -> Icons.AutoMirrored.Rounded.MenuBook
    AppLibraryCategory.CHARACTERS -> Icons.Rounded.Face
    AppLibraryCategory.TEXTS -> Icons.Rounded.TextFields
    AppLibraryCategory.PALETTES -> Icons.Rounded.Palette
    AppLibraryCategory.ROULETTES -> Icons.Rounded.PieChart
}

private data class AppLibraryEntry(
    val category: AppLibraryCategory,
    val id: String?,
    val title: String,
    val subtitle: String,
    val previewPath: String? = null,
    val swatchHexes: List<String> = emptyList(),
    val accentHex: String? = null
)

private fun previewUriForPath(raw: String?): Uri? {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return null
    return if (clean.contains("://")) Uri.parse(clean) else Uri.fromFile(File(clean))
}

@Composable
fun OrganizerAppLibrariesBrowser(
    selectedCategory: AppLibraryCategory?,
    onSelectCategory: (AppLibraryCategory?) -> Unit,
    referenceStacks: List<ReferenceStackWorkspace>,
    boards: List<BoardWorkspace>,
    sketchbooks: List<SketchbookWorkspace>,
    characterWorkspaces: List<CharacterLibraryWorkspace>,
    characterLibraries: List<CharacterRefLibrary>,
    textLibraries: List<TextLibraryWorkspace>,
    colorLibraries: List<ColorPaletteLibrary>,
    rouletteWheels: List<ArtistWheel>,
    onOpenAppLibrary: (AppLibraryCategory, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val context = LocalContext.current

    val countsByCategory = remember(
        referenceStacks,
        boards,
        sketchbooks,
        characterWorkspaces,
        characterLibraries,
        textLibraries,
        colorLibraries,
        rouletteWheels
    ) {
        mapOf(
            AppLibraryCategory.REFERENCES to referenceStacks.size,
            AppLibraryCategory.BOARDS to boards.size,
            AppLibraryCategory.SKETCHBOOKS to sketchbooks.size,
            AppLibraryCategory.CHARACTERS to maxOf(characterWorkspaces.size, characterLibraries.size),
            AppLibraryCategory.TEXTS to textLibraries.size,
            AppLibraryCategory.PALETTES to colorLibraries.size,
            AppLibraryCategory.ROULETTES to rouletteWheels.size
        )
    }

    val entries = remember(
        selectedCategory,
        referenceStacks,
        boards,
        sketchbooks,
        characterWorkspaces,
        characterLibraries,
        textLibraries,
        colorLibraries,
        rouletteWheels,
        strings
    ) {
        val all = buildList {
            referenceStacks.forEach { stack ->
                val thumb = stack.cards.firstOrNull { !it.isYouTubeCard && !it.isFbxModel && it.filePath.isNotBlank() }?.filePath
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.REFERENCES,
                        id = stack.id,
                        title = stack.name,
                        subtitle = "${stack.cards.size} ${strings.cardsCardPlural}",
                        previewPath = thumb
                    )
                )
            }
            boards.forEach { board ->
                val thumb = board.items.firstOrNull { !it.isYouTubeCard && !it.isFbxModel && it.filePath.isNotBlank() }?.filePath
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.BOARDS,
                        id = board.id,
                        title = board.name,
                        subtitle = "${board.items.size} ${strings.boardImagesWord} · ${board.notes.size} ${strings.boardNotesWord}",
                        previewPath = thumb
                    )
                )
            }
            sketchbooks.forEach { book ->
                val thumb = book.coverImagePath ?: book.pages.firstOrNull { it.filePath.isNotBlank() }?.filePath
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.SKETCHBOOKS,
                        id = book.id,
                        title = book.title,
                        subtitle = "${book.pages.size} ${strings.sketchbookPagesWord}",
                        previewPath = thumb,
                        accentHex = book.coverColorHex
                    )
                )
            }
            if (characterWorkspaces.isNotEmpty()) {
                characterWorkspaces.forEach { ws ->
                    val thumb = ws.cards.firstNotNullOfOrNull { it.currentImagePath }
                    val swatches = ws.cards.firstOrNull()?.swatches?.take(5)?.map { it.hex }.orEmpty()
                    add(
                        AppLibraryEntry(
                            category = AppLibraryCategory.CHARACTERS,
                            id = ws.id,
                            title = ws.name,
                            subtitle = "${ws.cards.size} ${strings.tabCharacters}",
                            previewPath = thumb,
                            swatchHexes = swatches
                        )
                    )
                }
            } else {
                characterLibraries.forEach { lib ->
                    val thumb = lib.items.firstOrNull()?.uriString
                    add(
                        AppLibraryEntry(
                            category = AppLibraryCategory.CHARACTERS,
                            id = null,
                            title = lib.characterName.ifBlank { strings.tabCharacters },
                            subtitle = "${lib.items.size} ${strings.organizerImagesWord}",
                            previewPath = thumb,
                            accentHex = lib.customAccentHex
                        )
                    )
                }
            }
            textLibraries.forEach { lib ->
                val swatches = lib.cards.take(5).map { it.bgColorHex }
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.TEXTS,
                        id = lib.id,
                        title = lib.name,
                        subtitle = "${lib.cards.size} ${strings.textCardsTab}",
                        swatchHexes = swatches
                    )
                )
            }
            colorLibraries.forEach { lib ->
                val swatches = lib.palettes.firstOrNull()?.hexColors?.take(5).orEmpty()
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.PALETTES,
                        id = lib.id,
                        title = lib.name,
                        subtitle = "${lib.palettes.size} ${strings.savedPalettesTitle}",
                        swatchHexes = swatches
                    )
                )
            }
            rouletteWheels.forEach { wheel ->
                val swatches = (0 until wheel.words.size.coerceAtMost(5)).map { wheel.hexForIndex(it) }
                add(
                    AppLibraryEntry(
                        category = AppLibraryCategory.ROULETTES,
                        id = wheel.id,
                        title = wheel.title.ifBlank { strings.tabRoulette },
                        subtitle = "${wheel.words.size} ${strings.organizerAllTags}",
                        swatchHexes = swatches
                    )
                )
            }
        }
        if (selectedCategory == null) all else all.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("organizer_libraries_browser"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
                leadingIcon = {
                    Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(strings.organizerAllContent, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("organizer_lib_chip_all")
            )
            AppLibraryCategory.entries.forEach { cat ->
                val count = countsByCategory[cat] ?: 0
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                    leadingIcon = {
                        Icon(cat.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text("${cat.localizedTitle(strings)} ($count)", maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier.testTag("organizer_lib_chip_${cat.name.lowercase()}")
                )
            }
        }

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.organizerEmptyTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(
                    entries,
                    key = { "${it.category.name}_${it.id ?: it.title}" }
                ) { entry ->
                    val catIcon = entry.category.icon()
                    val accent = entry.accentHex?.toComposeColorOrNull() ?: MaterialTheme.colorScheme.primary
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val previewUri = remember(entry.previewPath) { previewUriForPath(entry.previewPath) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.size(54.dp)
                            ) {
                                if (previewUri != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(previewUri)
                                            .size(200)
                                            .precision(Precision.INEXACT)
                                            .build(),
                                        contentDescription = entry.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(catIcon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(catIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = entry.category.localizedTitle(strings),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = entry.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.swatchHexes.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            entry.swatchHexes.forEach { hex ->
                                                val c = hex.toComposeColorOrNull() ?: Color.Gray
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(c)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { onOpenAppLibrary(entry.category, entry.id) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("organizer_lib_open_${entry.category.name.lowercase()}_${entry.id ?: "root"}")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.organizerOpenInTabBtn, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
