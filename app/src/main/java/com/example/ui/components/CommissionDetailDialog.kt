package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CommissionStrings
import com.example.data.LocalStudioStrings
import com.example.data.safeMultiPhotoPickLimit
import com.example.model.CommissionAttachment
import com.example.model.CommissionChecklistItem
import com.example.model.CommissionDeadlineBadge
import com.example.model.CommissionItem
import com.example.model.CommissionNoteEntry
import com.example.model.CommissionPaymentStatus
import com.example.model.CommissionStatus
import com.example.model.buildCommissionClientSummary
import com.example.model.computeCommissionDeadline
import com.example.model.formatCommissionDate
import com.example.model.formatCommissionMoney
import com.example.model.formatLabel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

private val COMMISSION_CURRENCIES = listOf("USD", "EUR", "MXN", "ARS", "COP", "CLP", "BRL", "JPY")

private fun utcMidnightToLocalMidday(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}

private fun localToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return utcCal.timeInMillis
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CommissionDetailDialog(
    initialItem: CommissionItem,
    isNew: Boolean,
    cStrings: CommissionStrings,
    onImportAttachments: suspend (List<Uri>) -> List<CommissionAttachment>,
    onSave: (CommissionItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val studioStrings = LocalStudioStrings.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(initialItem.id) { mutableStateOf(initialItem.title) }
    var clientName by remember(initialItem.id) { mutableStateOf(initialItem.clientName) }
    var contactNotes by remember(initialItem.id) { mutableStateOf(initialItem.contactNotes) }
    var commissionType by remember(initialItem.id) { mutableStateOf(initialItem.commissionType) }
    var scopeDescription by remember(initialItem.id) { mutableStateOf(initialItem.scopeDescription) }
    var status by remember(initialItem.id) { mutableStateOf(initialItem.status) }
    var paymentStatus by remember(initialItem.id) { mutableStateOf(initialItem.paymentStatus) }
    var currency by remember(initialItem.id) { mutableStateOf(initialItem.currency.ifBlank { "USD" }) }
    var totalFeeText by remember(initialItem.id) {
        mutableStateOf(
            if (initialItem.totalFee > 0.0) {
                val r = initialItem.totalFee.toLong()
                if (kotlin.math.abs(initialItem.totalFee - r.toDouble()) < 0.005) r.toString() else initialItem.totalFee.toString()
            } else ""
        )
    }
    var depositText by remember(initialItem.id) {
        mutableStateOf(
            if (initialItem.depositAmount > 0.0) {
                val r = initialItem.depositAmount.toLong()
                if (kotlin.math.abs(initialItem.depositAmount - r.toDouble()) < 0.005) r.toString() else initialItem.depositAmount.toString()
            } else ""
        )
    }
    var dueDateMillis by remember(initialItem.id) { mutableStateOf(initialItem.dueDateMillis) }
    var checklist by remember(initialItem.id) { mutableStateOf(initialItem.checklist) }
    var attachments by remember(initialItem.id) { mutableStateOf(initialItem.attachments) }
    var notesHistory by remember(initialItem.id) { mutableStateOf(initialItem.notesHistory) }

    var newStepDraft by remember { mutableStateOf("") }
    var newNoteDraft by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var previewAttachment by remember { mutableStateOf<CommissionAttachment?>(null) }

    val parsedTotal = totalFeeText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedDeposit = depositText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    fun currentDraftItem(): CommissionItem = initialItem.copy(
        title = title.trim(),
        clientName = clientName.trim(),
        contactNotes = contactNotes.trim(),
        commissionType = commissionType.trim(),
        scopeDescription = scopeDescription.trim(),
        status = status,
        paymentStatus = paymentStatus,
        currency = currency.trim().ifBlank { "USD" },
        totalFee = parsedTotal,
        depositAmount = parsedDeposit,
        dueDateMillis = dueDateMillis,
        checklist = checklist,
        attachments = attachments,
        notesHistory = notesHistory
    )

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = safeMultiPhotoPickLimit(12))
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = onImportAttachments(uris)
                if (imported.isNotEmpty()) {
                    attachments = attachments + imported
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMillis?.let(::localToUtcMidnight)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueDateMillis = datePickerState.selectedDateMillis?.let(::utcMidnightToLocalMidday)
                        showDatePicker = false
                    }
                ) {
                    Text(studioStrings.applyBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(studioStrings.cancelBtn)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showConfirmDelete && onDelete != null) {
        ConfirmDeleteDialog(
            title = studioStrings.deleteBtn,
            message = title.ifBlank { clientName }.ifBlank { cStrings.editTitle },
            confirmLabel = studioStrings.deleteBtn,
            onConfirm = {
                showConfirmDelete = false
                onDelete()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }

    previewAttachment?.let { att ->
        Dialog(
            onDismissRequest = { previewAttachment = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewAttachment = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(att.filePath))
                        .crossfade(false)
                        .build(),
                    contentDescription = cStrings.galleryTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )
                IconButton(
                    onClick = { previewAttachment = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = studioStrings.closeBtn,
                        tint = Color.White
                    )
                }
            }
        }
    }

    val draftSnapshot = currentDraftItem()
    val deadlineBadge = remember(dueDateMillis, status) {
        computeCommissionDeadline(dueDateMillis, status)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.54f))
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp)
                    .heightIn(max = 880.dp)
                    .testTag("commission_detail_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("commission_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = studioStrings.closeBtn)
                        }
                        Text(
                            text = if (isNew) cStrings.createTitle else cStrings.editTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = {
                                val summary = buildCommissionClientSummary(draftSnapshot, cStrings)
                                clipboardManager.setText(AnnotatedString(summary))
                                onShowMessage(cStrings.summaryCopiedMsg)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("commission_copy_summary_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = cStrings.copySummaryBtn,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(cStrings.copySummaryBtn, maxLines = 1)
                        }
                        if (!isNew && onDelete != null) {
                            IconButton(
                                onClick = { showConfirmDelete = true },
                                modifier = Modifier.testTag("commission_delete_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = studioStrings.deleteBtn,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val trimmedTitle = title.trim()
                                val finalItem = draftSnapshot.copy(
                                    title = trimmedTitle.ifBlank {
                                        clientName.trim().ifBlank { cStrings.createTitle }
                                    }
                                )
                                onSave(finalItem)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("commission_save_btn")
                        ) {
                            Text(studioStrings.saveBtn, maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Due date warning banner if overdue or due soon
                        if (deadlineBadge is CommissionDeadlineBadge.Overdue ||
                            deadlineBadge is CommissionDeadlineBadge.DueToday ||
                            deadlineBadge is CommissionDeadlineBadge.DueTomorrow ||
                            deadlineBadge is CommissionDeadlineBadge.DueSoon
                        ) {
                            item(key = "deadline_banner") {
                                val isOverdue = deadlineBadge is CommissionDeadlineBadge.Overdue
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "${cStrings.dueDateLabel}: ${dueDateMillis?.let(::formatCommissionDate).orEmpty()} · ${deadlineBadge.formatLabel(cStrings)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Basic info fields
                        item(key = "basic_fields") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text(cStrings.fieldTitleLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("commission_field_title")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = clientName,
                                        onValueChange = { clientName = it },
                                        label = { Text(cStrings.fieldClientLabel) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("commission_field_client")
                                    )
                                    OutlinedTextField(
                                        value = commissionType,
                                        onValueChange = { commissionType = it },
                                        label = { Text(cStrings.fieldTypeLabel) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("commission_field_type")
                                    )
                                }
                                OutlinedTextField(
                                    value = contactNotes,
                                    onValueChange = { contactNotes = it },
                                    label = { Text(cStrings.fieldContactLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("commission_field_contact")
                                )
                                OutlinedTextField(
                                    value = scopeDescription,
                                    onValueChange = { scopeDescription = it },
                                    label = { Text(cStrings.fieldScopeLabel) },
                                    minLines = 2,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("commission_field_scope")
                                )
                            }
                        }

                        // Workflow Status
                        item(key = "workflow_status") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = cStrings.fieldWorkflowStatusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CommissionStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = status == st,
                                            onClick = { status = st },
                                            label = { Text(st.labelFor(cStrings), maxLines = 1) },
                                            modifier = Modifier.testTag("commission_status_chip_${st.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        // Payment & Balance Calculator
                        item(key = "payment_block") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = cStrings.fieldPaymentStatusLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CommissionPaymentStatus.entries.forEach { pay ->
                                            FilterChip(
                                                selected = paymentStatus == pay,
                                                onClick = { paymentStatus = pay },
                                                label = { Text(pay.labelFor(cStrings), maxLines = 1) },
                                                modifier = Modifier.testTag("commission_payment_chip_${pay.name.lowercase()}")
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        COMMISSION_CURRENCIES.forEach { cur ->
                                            FilterChip(
                                                selected = currency.equals(cur, ignoreCase = true),
                                                onClick = { currency = cur },
                                                label = { Text(cur, maxLines = 1) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = totalFeeText,
                                            onValueChange = { totalFeeText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                            label = { Text("${cStrings.totalFeeLabel} ($currency)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("commission_field_total")
                                        )
                                        OutlinedTextField(
                                            value = depositText,
                                            onValueChange = { depositText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                                            label = { Text("${cStrings.depositLabel} ($currency)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("commission_field_deposit")
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (draftSnapshot.remainingBalance > 0.0) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cStrings.balanceLabel,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                text = formatCommissionMoney(draftSnapshot.remainingBalance, currency),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.testTag("commission_balance_value")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Delivery Due Date Picker Row
                        item(key = "due_date_block") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cStrings.dueDateLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = dueDateMillis?.let { "${formatCommissionDate(it)} · ${deadlineBadge.formatLabel(cStrings)}" }
                                                ?: cStrings.noDueDateLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (dueDateMillis != null) {
                                        IconButton(onClick = { dueDateMillis = null }) {
                                            Icon(Icons.Rounded.EventBusy, contentDescription = cStrings.clearDueDateBtn)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showDatePicker = true },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(cStrings.pickDueDateBtn, maxLines = 1)
                                    }
                                }
                            }
                        }

                        // Checklist of steps
                        item(key = "checklist_block") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commission_checklist_section")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlaylistAddCheck,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${cStrings.checklistTitle} (${checklist.count { it.isDone }}/${checklist.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (checklist.isEmpty()) {
                                            TextButton(
                                                onClick = {
                                                    checklist = cStrings.starterSteps.map { stepLabel ->
                                                        CommissionChecklistItem(label = stepLabel)
                                                    }
                                                },
                                                modifier = Modifier.testTag("commission_checklist_starter_btn")
                                            ) {
                                                Text(cStrings.checklistStarterBtn)
                                            }
                                        }
                                    }

                                    checklist.forEach { step ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    checklist = checklist.map {
                                                        if (it.id == step.id) it.copy(isDone = !it.isDone) else it
                                                    }
                                                },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = step.isDone,
                                                onCheckedChange = { checked ->
                                                    checklist = checklist.map {
                                                        if (it.id == step.id) it.copy(isDone = checked) else it
                                                    }
                                                }
                                            )
                                            Text(
                                                text = step.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textDecoration = if (step.isDone) TextDecoration.LineThrough else null,
                                                color = if (step.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    checklist = checklist.filterNot { it.id == step.id }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = studioStrings.deleteBtn,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newStepDraft,
                                            onValueChange = { newStepDraft = it },
                                            placeholder = { Text(cStrings.checklistAddPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("commission_checklist_input")
                                        )
                                        IconButton(
                                            onClick = {
                                                val txt = newStepDraft.trim()
                                                if (txt.isNotEmpty()) {
                                                    checklist = checklist + CommissionChecklistItem(label = txt)
                                                    newStepDraft = ""
                                                }
                                            },
                                            modifier = Modifier.testTag("commission_checklist_add_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = cStrings.addBtn)
                                        }
                                    }
                                }
                            }
                        }

                        // Linked images / WIPs gallery
                        item(key = "gallery_block") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commission_gallery_section")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${cStrings.galleryTitle} (${attachments.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                imagePickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(cStrings.galleryAddImagesBtn, maxLines = 1)
                                        }
                                    }

                                    if (attachments.isEmpty()) {
                                        Text(
                                            text = cStrings.galleryEmptyHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(attachments, key = { it.id }) { att ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(96.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                        .clickable { previewAttachment = att }
                                                ) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(File(att.filePath))
                                                            .crossfade(false)
                                                            .build(),
                                                        contentDescription = cStrings.galleryTitle,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Surface(
                                                        onClick = {
                                                            attachments = attachments.map {
                                                                if (it.id == att.id) it.copy(isWip = !it.isWip) else it
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (att.isWip) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f),
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(4.dp)
                                                            .minimumInteractiveComponentSize()
                                                    ) {
                                                        Text(
                                                            text = if (att.isWip) "WIP" else "REF",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (att.isWip) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            attachments = attachments.filterNot { it.id == att.id }
                                                        },
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color.Black.copy(alpha = 0.65f),
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Close,
                                                                    contentDescription = studioStrings.deleteBtn,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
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

                        // Client change-log / notes history
                        item(key = "notes_history_block") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commission_notes_section")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = cStrings.notesHistoryTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newNoteDraft,
                                            onValueChange = { newNoteDraft = it },
                                            placeholder = { Text(cStrings.notesAddPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("commission_note_input")
                                        )
                                        IconButton(
                                            onClick = {
                                                val txt = newNoteDraft.trim()
                                                if (txt.isNotEmpty()) {
                                                    notesHistory = listOf(
                                                        CommissionNoteEntry(
                                                            id = UUID.randomUUID().toString(),
                                                            text = txt,
                                                            createdAtMillis = System.currentTimeMillis()
                                                        )
                                                    ) + notesHistory
                                                    newNoteDraft = ""
                                                }
                                            },
                                            modifier = Modifier.testTag("commission_note_add_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = cStrings.addBtn)
                                        }
                                    }

                                    if (notesHistory.isEmpty()) {
                                        Text(
                                            text = cStrings.notesEmptyHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        notesHistory.forEach { entry ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = formatCommissionDate(entry.createdAtMillis),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = entry.text,
                                                            style = MaterialTheme.typography.bodyMedium
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            notesHistory = notesHistory.filterNot { it.id == entry.id }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = studioStrings.deleteBtn,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }
}
