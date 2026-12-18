package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CommissionStrings
import com.example.data.LocalStudioStrings
import com.example.data.commissionStringsFor
import com.example.model.CommissionAttachment
import com.example.model.CommissionChecklistItem
import com.example.model.CommissionDeadlineBadge
import com.example.model.CommissionDueFilter
import com.example.model.CommissionItem
import com.example.model.CommissionPaymentStatus
import com.example.model.CommissionStatus
import com.example.model.computeCommissionDeadline
import com.example.model.formatCommissionDate
import com.example.model.formatCommissionMoney
import com.example.model.formatLabel
import com.example.model.sortCommissionsByPriority
import com.example.ui.components.CommissionDetailDialog
import com.example.ui.components.StudioOverlayPortal
import java.io.File

@Composable
fun CommissionsScreen(
    commissions: List<CommissionItem>,
    onUpsertCommission: (CommissionItem) -> Unit,
    onMoveStatus: (String, CommissionStatus) -> Unit,
    onDeleteCommission: (String) -> Unit,
    onImportAttachments: suspend (List<Uri>) -> List<CommissionAttachment>,
    onShowMessage: (String) -> Unit,
    studioChecklist: List<CommissionChecklistItem> = emptyList(),
    onUpdateStudioChecklist: (List<CommissionChecklistItem>) -> Unit = {},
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
    var showChecklistDialog by remember { mutableStateOf(false) }

    val filteredCommissions = remember(
        commissions,
        searchQuery,
        selectedStatusFilter,
        selectedPaymentFilter,
        selectedDueFilter
    ) {
        val now = System.currentTimeMillis()
        val matched = commissions.filter { item ->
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
        sortCommissionsByPriority(matched)
    }

    val activeCount = remember(commissions) {
        commissions.count { it.status != CommissionStatus.PAID_ARCHIVED }
    }
    val checklistPendingCount = remember(studioChecklist) {
        studioChecklist.count { !it.isDone }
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

    if (showChecklistDialog) {
        StudioCommissionChecklistDialog(
            checklist = studioChecklist,
            commissions = commissions,
            cStrings = cStrings,
            onUpdateChecklist = onUpdateStudioChecklist,
            onOpenCommission = { item ->
                showChecklistDialog = false
                isCreatingNew = false
                editingCommission = item
            },
            onDismiss = { showChecklistDialog = false }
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("commissions_screen_root")
    ) {
        val availableWidth = maxWidth
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val outerHorizPad = if (isCompactLandscape) 12.dp else 14.dp
        val outerTopPad = if (isCompactLandscape) 4.dp else 8.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Compact responsive header + search + single unified filter strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = outerHorizPad, end = outerHorizPad, top = outerTopPad, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 5.dp else 6.dp)
            ) {
                if (isCompactLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = cStrings.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "$activeCount ${cStrings.subtitleActiveCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        CompactSearchPill(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = cStrings.searchPlaceholder,
                            closeContentDescription = studioStrings.closeBtn,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showChecklistDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("commissions_checklist_button")
                        ) {
                            Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (checklistPendingCount > 0) "${cStrings.checklistBtnLabel} ($checklistPendingCount)" else cStrings.checklistBtnLabel,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Button(
                            onClick = { openNewCommissionModal(selectedStatusFilter ?: CommissionStatus.QUOTE) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("commissions_new_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = cStrings.newCommissionBtn,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                } else {
                    val hasRoomInline = availableWidth >= 540.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = cStrings.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("commissions_header_title")
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "$activeCount ${cStrings.subtitleActiveCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("commissions_active_count_badge")
                            )
                        }
                        if (hasRoomInline) {
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { showChecklistDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("commissions_checklist_button")
                            ) {
                                Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (checklistPendingCount > 0) "${cStrings.checklistBtnLabel} ($checklistPendingCount)" else cStrings.checklistBtnLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Button(
                                onClick = { openNewCommissionModal(selectedStatusFilter ?: CommissionStatus.QUOTE) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("commissions_new_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = cStrings.newCommissionBtn,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    if (!hasRoomInline) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showChecklistDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .testTag("commissions_checklist_button")
                            ) {
                                Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (checklistPendingCount > 0) "${cStrings.checklistBtnLabel} ($checklistPendingCount)" else cStrings.checklistBtnLabel,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Button(
                                onClick = { openNewCommissionModal(selectedStatusFilter ?: CommissionStatus.QUOTE) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .testTag("commissions_new_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = cStrings.newCommissionBtn,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    CompactSearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = cStrings.searchPlaceholder,
                        closeContentDescription = studioStrings.closeBtn,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Single compact horizontal strip containing workflow status, payment status & due filters
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commissions_filters_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "status_all") {
                        CompactCommissionFilterChip(
                            selected = selectedStatusFilter == null,
                            onClick = { selectedStatusFilter = null },
                            label = cStrings.filterAllStatuses,
                            modifier = Modifier.testTag("commissions_filter_status_all")
                        )
                    }
                    items(CommissionStatus.entries, key = { "st_${it.name}" }) { st ->
                        CompactCommissionFilterChip(
                            selected = selectedStatusFilter == st,
                            onClick = {
                                selectedStatusFilter = if (selectedStatusFilter == st) null else st
                            },
                            label = st.labelFor(cStrings),
                            modifier = Modifier.testTag("commissions_filter_status_${st.name.lowercase()}")
                        )
                    }
                    item(key = "sep_pay") {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                    item(key = "pay_all") {
                        CompactCommissionFilterChip(
                            selected = selectedPaymentFilter == null,
                            onClick = { selectedPaymentFilter = null },
                            label = cStrings.filterAllPayments,
                            modifier = Modifier.testTag("commissions_filter_payment_all")
                        )
                    }
                    items(CommissionPaymentStatus.entries, key = { "pay_${it.name}" }) { pay ->
                        CompactCommissionFilterChip(
                            selected = selectedPaymentFilter == pay,
                            onClick = {
                                selectedPaymentFilter = if (selectedPaymentFilter == pay) null else pay
                            },
                            label = pay.labelFor(cStrings),
                            modifier = Modifier.testTag("commissions_filter_payment_${pay.name.lowercase()}")
                        )
                    }
                    item(key = "sep_due") {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                    item(key = "due_all") {
                        CompactCommissionFilterChip(
                            selected = selectedDueFilter == CommissionDueFilter.ALL,
                            onClick = { selectedDueFilter = CommissionDueFilter.ALL },
                            label = cStrings.filterDueAll,
                            modifier = Modifier.testTag("commissions_filter_due_all")
                        )
                    }
                    item(key = "due_overdue") {
                        CompactCommissionFilterChip(
                            selected = selectedDueFilter == CommissionDueFilter.OVERDUE,
                            onClick = {
                                selectedDueFilter = if (selectedDueFilter == CommissionDueFilter.OVERDUE) {
                                    CommissionDueFilter.ALL
                                } else {
                                    CommissionDueFilter.OVERDUE
                                }
                            },
                            label = cStrings.filterDueOverdue,
                            modifier = Modifier.testTag("commissions_filter_due_overdue")
                        )
                    }
                    item(key = "due_soon") {
                        CompactCommissionFilterChip(
                            selected = selectedDueFilter == CommissionDueFilter.DUE_SOON,
                            onClick = {
                                selectedDueFilter = if (selectedDueFilter == CommissionDueFilter.DUE_SOON) {
                                    CommissionDueFilter.ALL
                                } else {
                                    CommissionDueFilter.DUE_SOON
                                }
                            },
                            label = cStrings.filterDueSoon,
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
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(if (isCompactLandscape) 16.dp else 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (isCompactLandscape) 34.dp else 44.dp)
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
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = { openNewCommissionModal(CommissionStatus.QUOTE) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(cStrings.newCommissionBtn, maxLines = 1, softWrap = false)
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
                        when {
                            maxWidth >= 900.dp -> 310.dp
                            maxWidth >= 600.dp -> 292.dp
                            else -> 286.dp
                        }
                    }

                    LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("commissions_kanban_board"),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(columnsToShow, key = { it.name }) { columnStatus ->
                            val columnItems = remember(filteredCommissions, columnStatus) {
                                filteredCommissions.filter { it.status == columnStatus }
                            }
                            CommissionKanbanColumn(
                                status = columnStatus,
                                items = columnItems,
                                cStrings = cStrings,
                                isCompactLandscape = isCompactLandscape,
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
}

@Composable
private fun CompactSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    closeContentDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commissions_search_input")
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = closeContentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") }
                )
            }
        }
    }
}

@Composable
private fun CompactCommissionFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false
            )
        },
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(34.dp)
    )
}

@Composable
private fun CommissionKanbanColumn(
    status: CommissionStatus,
    items: List<CommissionItem>,
    cStrings: CommissionStrings,
    isCompactLandscape: Boolean,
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("commission_column_${status.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = if (isCompactLandscape) 4.dp else 6.dp, bottom = if (isCompactLandscape) 4.dp else 6.dp),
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
                    maxLines = 2,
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
                        maxLines = 1,
                        softWrap = false,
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

@OptIn(ExperimentalLayoutApi::class)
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
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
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

            // Pricing & Payment Status Row (never truncates badge, never shows balance unless DEPOSIT)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = formatCommissionMoney(item.totalFee, item.currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (item.paymentStatus == CommissionPaymentStatus.DEPOSIT && item.remainingBalance > 0.0) {
                        Text(
                            text = "${cStrings.balanceLabel}: ${formatCommissionMoney(item.remainingBalance, item.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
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
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Due Date Pill (up to 2 lines so nothing cuts off)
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
                    color = dueBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                            maxLines = 2
                        )
                    }
                }
            }

            // Footer: attachments count + quick move status controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

@Composable
private fun StudioCommissionChecklistDialog(
    checklist: List<CommissionChecklistItem>,
    commissions: List<CommissionItem>,
    cStrings: CommissionStrings,
    onUpdateChecklist: (List<CommissionChecklistItem>) -> Unit,
    onOpenCommission: (CommissionItem) -> Unit,
    onDismiss: () -> Unit
) {
    val studioStrings = LocalStudioStrings.current
    var newTaskDraft by remember { mutableStateOf("") }
    val priorityQueue = remember(commissions) {
        sortCommissionsByPriority(commissions.filter { it.status != CommissionStatus.PAID_ARCHIVED })
    }

    StudioOverlayPortal(
        key = "commission_checklist_overlay",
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
                val dialogMaxWidth = if (isLandscape) (maxWidth * 0.96f).coerceAtMost(840.dp) else (maxWidth * 0.98f).coerceAtMost(560.dp)
                val dialogMaxHeight = (maxHeight * 0.96f).coerceAtLeast(220.dp).coerceAtMost(720.dp)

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
                            detectTapGestures { /* keep modal open on inside tap */ }
                        }
                        .testTag("commissions_checklist_dialog")
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                imageVector = Icons.Rounded.PlaylistAddCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = cStrings.studioChecklistTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("commissions_checklist_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = studioStrings.closeBtn)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "tasks_pane") {
                                    ChecklistTasksPane(
                                        checklist = checklist,
                                        newTaskDraft = newTaskDraft,
                                        onDraftChange = { newTaskDraft = it },
                                        cStrings = cStrings,
                                        deleteDesc = studioStrings.deleteBtn,
                                        onUpdateChecklist = onUpdateChecklist,
                                        onClearDraft = { newTaskDraft = "" }
                                    )
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "queue_header") {
                                    Text(
                                        text = cStrings.activeQueueTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (priorityQueue.isEmpty()) {
                                    item(key = "queue_empty") {
                                        Text(
                                            text = cStrings.emptyColumnHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    items(priorityQueue, key = { "q_${it.id}" }) { item ->
                                        PriorityQueueRow(
                                            item = item,
                                            cStrings = cStrings,
                                            onClick = { onOpenCommission(item) }
                                        )
                                    }
                                }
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
                            item(key = "tasks_pane") {
                                ChecklistTasksPane(
                                    checklist = checklist,
                                    newTaskDraft = newTaskDraft,
                                    onDraftChange = { newTaskDraft = it },
                                    cStrings = cStrings,
                                    deleteDesc = studioStrings.deleteBtn,
                                    onUpdateChecklist = onUpdateChecklist,
                                    onClearDraft = { newTaskDraft = "" }
                                )
                            }
                            item(key = "queue_div") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            item(key = "queue_header") {
                                Text(
                                    text = cStrings.activeQueueTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (priorityQueue.isEmpty()) {
                                item(key = "queue_empty") {
                                    Text(
                                        text = cStrings.emptyColumnHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(priorityQueue, key = { "q_${it.id}" }) { item ->
                                    PriorityQueueRow(
                                        item = item,
                                        cStrings = cStrings,
                                        onClick = { onOpenCommission(item) }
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

@Composable
private fun ChecklistTasksPane(
    checklist: List<CommissionChecklistItem>,
    newTaskDraft: String,
    onDraftChange: (String) -> Unit,
    cStrings: CommissionStrings,
    deleteDesc: String,
    onUpdateChecklist: (List<CommissionChecklistItem>) -> Unit,
    onClearDraft: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = cStrings.checklistTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (checklist.isEmpty()) {
                TextButton(
                    onClick = {
                        onUpdateChecklist(
                            cStrings.starterSteps.map { label ->
                                CommissionChecklistItem(label = label, isDone = false)
                            }
                        )
                    }
                ) {
                    Text(cStrings.checklistStarterBtn, maxLines = 1)
                }
            }
        }

        checklist.forEach { step ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = step.isDone,
                        onCheckedChange = { checked ->
                            onUpdateChecklist(
                                checklist.map { if (it.id == step.id) it.copy(isDone = checked) else it }
                            )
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
                            onUpdateChecklist(checklist.filterNot { it.id == step.id })
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = deleteDesc,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newTaskDraft,
                onValueChange = onDraftChange,
                placeholder = { Text(cStrings.checklistAddPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_checklist_add_input")
            )
            Button(
                onClick = {
                    val trimmed = newTaskDraft.trim()
                    if (trimmed.isNotEmpty()) {
                        onUpdateChecklist(checklist + CommissionChecklistItem(label = trimmed))
                        onClearDraft()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("studio_checklist_add_btn")
            ) {
                Text(cStrings.addBtn, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun PriorityQueueRow(
    item: CommissionItem,
    cStrings: CommissionStrings,
    onClick: () -> Unit
) {
    val deadline = remember(item.dueDateMillis, item.status) {
        computeCommissionDeadline(item.dueDateMillis, item.status)
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (deadline is CommissionDeadlineBadge.Overdue) Icons.Rounded.WarningAmber else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = if (deadline is CommissionDeadlineBadge.Overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifBlank { "-" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(item.status.labelFor(cStrings))
                        if (item.clientName.isNotBlank()) append(" · ${item.clientName}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.dueDateMillis != null) {
                val badgeText = if (deadline != CommissionDeadlineBadge.None) {
                    deadline.formatLabel(cStrings)
                } else {
                    formatCommissionDate(item.dueDateMillis)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (deadline is CommissionDeadlineBadge.Overdue) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (deadline is CommissionDeadlineBadge.Overdue) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
