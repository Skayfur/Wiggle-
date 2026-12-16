package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CommissionStrings
import com.example.data.LocalStudioStrings
import com.example.data.commissionStringsFor
import com.example.model.CommissionAttachment
import com.example.model.CommissionDeadlineBadge
import com.example.model.CommissionDueFilter
import com.example.model.CommissionItem
import com.example.model.CommissionPaymentStatus
import com.example.model.CommissionStatus
import com.example.model.computeCommissionDeadline
import com.example.model.formatCommissionDate
import com.example.model.formatCommissionMoney
import com.example.model.formatLabel
import com.example.ui.components.CommissionDetailDialog
import java.io.File

@Composable
fun CommissionsScreen(
    commissions: List<CommissionItem>,
    onUpsertCommission: (CommissionItem) -> Unit,
    onMoveStatus: (String, CommissionStatus) -> Unit,
    onDeleteCommission: (String) -> Unit,
    onImportAttachments: suspend (List<Uri>) -> List<CommissionAttachment>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioStrings = LocalStudioStrings.current
    val cStrings = remember(studioStrings) { commissionStringsFor(studioStrings) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatusFilter by rememberSaveable { mutableStateOf<CommissionStatus?>(null) }
    var selectedPaymentFilter by rememberSaveable { mutableStateOf<CommissionPaymentStatus?>(null) }
    var selectedDueFilter by rememberSaveable { mutableStateOf(CommissionDueFilter.ALL) }

    var editingCommission by remember { mutableStateOf<CommissionItem?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    val filteredCommissions = remember(
        commissions,
        searchQuery,
        selectedStatusFilter,
        selectedPaymentFilter,
        selectedDueFilter
    ) {
        val now = System.currentTimeMillis()
        commissions.filter { item ->
            val matchesQ = item.matchesQuery(searchQuery)
            val matchesStatus = selectedStatusFilter == null || item.status == selectedStatusFilter
            val matchesPay = selectedPaymentFilter == null || item.paymentStatus == selectedPaymentFilter
            val matchesDue = when (selectedDueFilter) {
                CommissionDueFilter.ALL -> true
                CommissionDueFilter.OVERDUE ->
                    computeCommissionDeadline(item.dueDateMillis, item.status, now) is CommissionDeadlineBadge.Overdue
                CommissionDueFilter.DUE_SOON -> {
                    when (computeCommissionDeadline(item.dueDateMillis, item.status, now)) {
                        is CommissionDeadlineBadge.Overdue,
                        CommissionDeadlineBadge.DueToday,
                        CommissionDeadlineBadge.DueTomorrow,
                        is CommissionDeadlineBadge.DueSoon -> true
                        else -> false
                    }
                }
            }
            matchesQ && matchesStatus && matchesPay && matchesDue
        }
    }

    val activeCount = remember(commissions) {
        commissions.count { it.status != CommissionStatus.PAID_ARCHIVED }
    }

    editingCommission?.let { target ->
        CommissionDetailDialog(
            initialItem = target,
            isNew = isCreatingNew,
            cStrings = cStrings,
            onImportAttachments = onImportAttachments,
            onSave = { updated ->
                onUpsertCommission(updated)
                editingCommission = null
                isCreatingNew = false
            },
            onDelete = if (isCreatingNew) null else {
                {
                    onDeleteCommission(target.id)
                    editingCommission = null
                    isCreatingNew = false
                }
            },
            onDismiss = {
                editingCommission = null
                isCreatingNew = false
            },
            onShowMessage = onShowMessage
        )
    }

    fun openNewCommissionModal(initialStatus: CommissionStatus = CommissionStatus.QUOTE) {
        isCreatingNew = true
        editingCommission = CommissionItem(
            title = "",
            clientName = "",
            status = initialStatus
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("commissions_screen_root")
    ) {
        // Header + Search + Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Text(
                        text = cStrings.title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "$activeCount ${cStrings.subtitleActiveCount}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Button(
                    onClick = { openNewCommissionModal(selectedStatusFilter ?: CommissionStatus.QUOTE) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("commissions_new_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(cStrings.newCommissionBtn, maxLines = 1)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(cStrings.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = studioStrings.closeBtn)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("commissions_search_input")
            )

            // Horizontal filter chips (Workflow Status + Payment + Due Date Proximity)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "status_all") {
                    FilterChip(
                        selected = selectedStatusFilter == null,
                        onClick = { selectedStatusFilter = null },
                        label = { Text(cStrings.filterAllStatuses, maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_status_all")
                    )
                }
                items(CommissionStatus.entries, key = { "st_${it.name}" }) { st ->
                    FilterChip(
                        selected = selectedStatusFilter == st,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == st) null else st
                        },
                        label = { Text(st.labelFor(cStrings), maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_status_${st.name.lowercase()}")
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "pay_all") {
                    FilterChip(
                        selected = selectedPaymentFilter == null,
                        onClick = { selectedPaymentFilter = null },
                        label = { Text(cStrings.filterAllPayments, maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_payment_all")
                    )
                }
                items(CommissionPaymentStatus.entries, key = { "pay_${it.name}" }) { pay ->
                    FilterChip(
                        selected = selectedPaymentFilter == pay,
                        onClick = {
                            selectedPaymentFilter = if (selectedPaymentFilter == pay) null else pay
                        },
                        label = { Text(pay.labelFor(cStrings), maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_payment_${pay.name.lowercase()}")
                    )
                }
                item(key = "due_all") {
                    FilterChip(
                        selected = selectedDueFilter == CommissionDueFilter.ALL,
                        onClick = { selectedDueFilter = CommissionDueFilter.ALL },
                        label = { Text(cStrings.filterDueAll, maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_due_all")
                    )
                }
                item(key = "due_overdue") {
                    FilterChip(
                        selected = selectedDueFilter == CommissionDueFilter.OVERDUE,
                        onClick = {
                            selectedDueFilter = if (selectedDueFilter == CommissionDueFilter.OVERDUE) {
                                CommissionDueFilter.ALL
                            } else {
                                CommissionDueFilter.OVERDUE
                            }
                        },
                        label = { Text(cStrings.filterDueOverdue, maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_due_overdue")
                    )
                }
                item(key = "due_soon") {
                    FilterChip(
                        selected = selectedDueFilter == CommissionDueFilter.DUE_SOON,
                        onClick = {
                            selectedDueFilter = if (selectedDueFilter == CommissionDueFilter.DUE_SOON) {
                                CommissionDueFilter.ALL
                            } else {
                                CommissionDueFilter.DUE_SOON
                            }
                        },
                        label = { Text(cStrings.filterDueSoon, maxLines = 1) },
                        modifier = Modifier.testTag("commissions_filter_due_soon")
                    )
                }
            }
        }

        if (commissions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = cStrings.emptyBoardTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cStrings.emptyBoardDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { openNewCommissionModal(CommissionStatus.QUOTE) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(cStrings.newCommissionBtn)
                        }
                    }
                }
            }
        } else {
            val columnsToShow = remember(selectedStatusFilter) {
                selectedStatusFilter?.let { listOf(it) } ?: CommissionStatus.entries
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val singleColumnMode = columnsToShow.size == 1
                val columnWidth = if (singleColumnMode) {
                    (maxWidth - 24.dp).coerceIn(280.dp, 620.dp)
                } else {
                    if (maxWidth > 720.dp) 320.dp else 288.dp
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("commissions_kanban_board"),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(columnsToShow, key = { it.name }) { columnStatus ->
                        val columnItems = remember(filteredCommissions, columnStatus) {
                            filteredCommissions.filter { it.status == columnStatus }
                        }
                        CommissionKanbanColumn(
                            status = columnStatus,
                            items = columnItems,
                            cStrings = cStrings,
                            onAddHere = { openNewCommissionModal(columnStatus) },
                            onOpenItem = { item ->
                                isCreatingNew = false
                                editingCommission = item
                            },
                            onMoveStatus = onMoveStatus,
                            modifier = Modifier
                                .width(columnWidth)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommissionKanbanColumn(
    status: CommissionStatus,
    items: List<CommissionItem>,
    cStrings: CommissionStrings,
    onAddHere: () -> Unit,
    onOpenItem: (CommissionItem) -> Unit,
    onMoveStatus: (String, CommissionStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = when (status) {
        CommissionStatus.QUOTE -> MaterialTheme.colorScheme.secondary
        CommissionStatus.WIP -> MaterialTheme.colorScheme.tertiary
        CommissionStatus.REVIEW -> MaterialTheme.colorScheme.primary
        CommissionStatus.DELIVERED -> MaterialTheme.colorScheme.primary
        CommissionStatus.PAID_ARCHIVED -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("commission_column_${status.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = status.labelFor(cStrings),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                IconButton(
                    onClick = onAddHere,
                    modifier = Modifier.testTag("commission_col_add_${status.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = cStrings.newCommissionBtn,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cStrings.emptyColumnHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        CommissionKanbanCard(
                            item = item,
                            cStrings = cStrings,
                            onClick = { onOpenItem(item) },
                            onMoveStatus = { next -> onMoveStatus(item.id, next) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommissionKanbanCard(
    item: CommissionItem,
    cStrings: CommissionStrings,
    onClick: () -> Unit,
    onMoveStatus: (CommissionStatus) -> Unit
) {
    val context = LocalContext.current
    var showMoveMenu by remember { mutableStateOf(false) }
    val deadline = remember(item.dueDateMillis, item.status) {
        computeCommissionDeadline(item.dueDateMillis, item.status)
    }
    val thumbPath = item.attachments.firstOrNull()?.filePath

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("commission_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (!thumbPath.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(File(thumbPath))
                            .crossfade(false)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title.ifBlank { "-" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.clientName.isNotBlank()) {
                        Text(
                            text = item.clientName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.commissionType.isNotBlank()) {
                        Text(
                            text = item.commissionType,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Pricing & Payment Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = formatCommissionMoney(item.totalFee, item.currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.remainingBalance > 0.0) {
                        Text(
                            text = "${cStrings.balanceLabel}: ${formatCommissionMoney(item.remainingBalance, item.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val (payBg, payFg) = when (item.paymentStatus) {
                    CommissionPaymentStatus.UNPAID ->
                        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                    CommissionPaymentStatus.DEPOSIT ->
                        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                    CommissionPaymentStatus.PAID ->
                        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = payBg
                ) {
                    Text(
                        text = item.paymentStatus.labelFor(cStrings),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = payFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Due Date Pill
            if (item.dueDateMillis != null) {
                val (dueBg, dueFg, dueIcon) = when (deadline) {
                    is CommissionDeadlineBadge.Overdue -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                        Icons.Rounded.WarningAmber
                    )
                    CommissionDeadlineBadge.DueToday,
                    CommissionDeadlineBadge.DueTomorrow,
                    is CommissionDeadlineBadge.DueSoon -> Triple(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer,
                        Icons.Rounded.CalendarMonth
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Rounded.CalendarMonth
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = dueBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(dueIcon, contentDescription = null, tint = dueFg, modifier = Modifier.size(14.dp))
                        val label = if (deadline == CommissionDeadlineBadge.None) {
                            formatCommissionDate(item.dueDateMillis)
                        } else {
                            "${formatCommissionDate(item.dueDateMillis)} · ${deadline.formatLabel(cStrings)}"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = dueFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Footer: checklist + attachments + quick move status controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.checklist.isNotEmpty()) {
                        val done = item.checklist.count { it.isDone }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlaylistAddCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "$done/${item.checklist.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (item.attachments.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.attachments.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statuses = CommissionStatus.entries
                    val idx = statuses.indexOf(item.status)
                    if (idx > 0) {
                        IconButton(
                            onClick = { onMoveStatus(statuses[idx - 1]) },
                            modifier = Modifier.testTag("commission_prev_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = statuses[idx - 1].labelFor(cStrings),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < statuses.lastIndex) {
                        IconButton(
                            onClick = { onMoveStatus(statuses[idx + 1]) },
                            modifier = Modifier.testTag("commission_next_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = statuses[idx + 1].labelFor(cStrings),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showMoveMenu = true },
                            modifier = Modifier.testTag("commission_move_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = cStrings.moveStatusAction,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoveMenu,
                            onDismissRequest = { showMoveMenu = false }
                        ) {
                            CommissionStatus.entries.forEach { targetStatus ->
                                DropdownMenuItem(
                                    text = { Text(targetStatus.labelFor(cStrings)) },
                                    leadingIcon = if (targetStatus == item.status) {
                                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        showMoveMenu = false
                                        onMoveStatus(targetStatus)
                                    },
                                    modifier = Modifier.testTag("commission_move_opt_${targetStatus.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
