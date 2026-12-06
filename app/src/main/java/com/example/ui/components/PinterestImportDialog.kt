package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LocalStudioStrings
import com.example.data.PinterestUrlValidator

@Composable
fun PinterestImportDialog(
    isImporting: Boolean,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = strings.pinterestImportingLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
