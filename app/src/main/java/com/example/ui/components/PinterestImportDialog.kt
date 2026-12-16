package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.data.PinterestImportPhase
import com.example.data.PinterestImportProgress
import com.example.data.PinterestUrlValidator
import kotlin.math.roundToInt

@Composable
fun PinterestImportDialog(
    isImporting: Boolean,
    progress: PinterestImportProgress? = null,
    onDismiss: () -> Unit,
    onConfirmImport: (String) -> Unit
) {
    val strings = LocalStudioStrings.current
    var urlDraft by remember { mutableStateOf("") }
    val cleanUrl = urlDraft.trim()
    val isValidUrl = remember(cleanUrl) {
        cleanUrl.isNotEmpty() && PinterestUrlValidator.parseValidatedPinterestPageUrl(cleanUrl) != null
    }
    val showInvalidHint = cleanUrl.isNotEmpty() && !isValidUrl

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        icon = {
            PinterestLogoIcon(
                contentDescription = null,
                size = 28.dp
            )
        },
        title = { Text(strings.pinterestImportTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.pinterestImportDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { if (it.length <= 500) urlDraft = it },
                    enabled = !isImporting,
                    label = { Text(strings.pinterestUrlLabel) },
                    placeholder = { Text("https://www.pinterest.com/...") },
                    isError = showInvalidHint,
                    supportingText = if (showInvalidHint) {
                        { Text(strings.pinterestInvalidUrlError) }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pinterest_url_input")
                )
                if (isImporting) {
                    val activeFraction = progress?.fraction
                    val animatedFraction by animateFloatAsState(
                        targetValue = activeFraction ?: 0f,
                        animationSpec = tween(durationMillis = 120),
                        label = "pinterestProgressAnim"
                    )
                    val statusLabel = when (progress?.phase) {
                        PinterestImportPhase.DOWNLOADING ->
                            "${strings.downloadingLabel} ${progress.completed} / ${progress.total}"
                        PinterestImportPhase.SAVING ->
                            "${strings.saveBtn}… (${progress.total})"
                        PinterestImportPhase.SCANNING ->
                            if (progress.total > 0) {
                                "${strings.pinterestImportingLabel} (${progress.total})"
                            } else {
                                strings.pinterestImportingLabel
                            }
                        null -> strings.pinterestImportingLabel
                    }
                    val pctText = if (activeFraction != null) {
                        "${(activeFraction * 100f).roundToInt()}%"
                    } else {
                        null
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pinterest_progress_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (pctText != null) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = pctText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (activeFraction != null) {
                            LinearProgressIndicator(
                                progress = { animatedFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .testTag("pinterest_progress_bar")
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .testTag("pinterest_progress_bar")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmImport(cleanUrl) },
                enabled = isValidUrl && !isImporting,
                modifier = Modifier.testTag("pinterest_confirm_button")
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(strings.importShortBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isImporting
            ) {
                Text(strings.cancelBtn)
            }
        }
    )
}
