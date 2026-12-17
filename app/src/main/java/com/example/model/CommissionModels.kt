package com.example.model

import androidx.compose.runtime.Immutable
import com.example.data.CommissionStrings
import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class CommissionStatus {
    QUOTE,
    WIP,
    REVIEW,
    DELIVERED,
    PAID_ARCHIVED;

    fun labelFor(strings: CommissionStrings): String = when (this) {
        QUOTE -> strings.statusQuote
        WIP -> strings.statusWip
        REVIEW -> strings.statusReview
        DELIVERED -> strings.statusDelivered
        PAID_ARCHIVED -> strings.statusPaidArchived
    }

    companion object {
        fun fromKey(key: String?): CommissionStatus =
            entries.firstOrNull { it.name == key } ?: QUOTE
    }
}

enum class CommissionPaymentStatus {
    UNPAID,
    DEPOSIT,
    PAID;

    fun labelFor(strings: CommissionStrings): String = when (this) {
        UNPAID -> strings.paymentUnpaid
        DEPOSIT -> strings.paymentDeposit
        PAID -> strings.paymentPaid
    }

    companion object {
        fun fromKey(key: String?): CommissionPaymentStatus =
            entries.firstOrNull { it.name == key } ?: UNPAID
    }
}

enum class CommissionDueFilter {
    ALL,
    OVERDUE,
    DUE_SOON
}

sealed class CommissionDeadlineBadge {
    data object None : CommissionDeadlineBadge()
    data class Overdue(val days: Long) : CommissionDeadlineBadge()
    data object DueToday : CommissionDeadlineBadge()
    data object DueTomorrow : CommissionDeadlineBadge()
    data class DueSoon(val days: Long) : CommissionDeadlineBadge()
    data class OnTrack(val days: Long) : CommissionDeadlineBadge()
}

@Immutable
data class CommissionChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val isDone: Boolean = false
)

@Immutable
data class CommissionNoteEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class CommissionAttachment(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val label: String = "",
    val isWip: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class CommissionItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val clientName: String,
    val contactNotes: String = "",
    val commissionType: String = "",
    val scopeDescription: String = "",
    val status: CommissionStatus = CommissionStatus.QUOTE,
    val paymentStatus: CommissionPaymentStatus = CommissionPaymentStatus.UNPAID,
    val currency: String = "USD",
    val totalFee: Double = 0.0,
    val depositAmount: Double = 0.0,
    val dueDateMillis: Long? = null,
    val checklist: List<CommissionChecklistItem> = emptyList(),
    val attachments: List<CommissionAttachment> = emptyList(),
    val notesHistory: List<CommissionNoteEntry> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val remainingBalance: Double
        get() = when (paymentStatus) {
            CommissionPaymentStatus.DEPOSIT -> (totalFee - depositAmount).coerceAtLeast(0.0)
            CommissionPaymentStatus.UNPAID,
            CommissionPaymentStatus.PAID -> 0.0
        }

    fun matchesQuery(query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return title.contains(q, ignoreCase = true) ||
            clientName.contains(q, ignoreCase = true) ||
            commissionType.contains(q, ignoreCase = true) ||
            scopeDescription.contains(q, ignoreCase = true)
    }
}

fun sortCommissionsByPriority(items: List<CommissionItem>): List<CommissionItem> =
    items.sortedWith(
        compareBy<CommissionItem>(
            { it.dueDateMillis == null },
            { it.dueDateMillis ?: Long.MAX_VALUE },
            { -it.updatedAtMillis }
        )
    )

private fun localStartOfDayMillis(timeMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun computeCommissionDeadline(
    dueDateMillis: Long?,
    status: CommissionStatus,
    nowMillis: Long = System.currentTimeMillis()
): CommissionDeadlineBadge {
    if (dueDateMillis == null || status == CommissionStatus.PAID_ARCHIVED) {
        return CommissionDeadlineBadge.None
    }
    val todayStart = localStartOfDayMillis(nowMillis)
    val dueStart = localStartOfDayMillis(dueDateMillis)
    val diffDays = TimeUnit.MILLISECONDS.toDays(dueStart - todayStart)
    return when {
        diffDays < 0L -> CommissionDeadlineBadge.Overdue(-diffDays)
        diffDays == 0L -> CommissionDeadlineBadge.DueToday
        diffDays == 1L -> CommissionDeadlineBadge.DueTomorrow
        diffDays <= 3L -> CommissionDeadlineBadge.DueSoon(diffDays)
        else -> CommissionDeadlineBadge.OnTrack(diffDays)
    }
}

fun CommissionDeadlineBadge.formatLabel(strings: CommissionStrings): String = when (this) {
    CommissionDeadlineBadge.None -> strings.noDueDateLabel
    is CommissionDeadlineBadge.Overdue -> String.format(Locale.getDefault(), strings.overdueDaysFmt, days.toInt())
    CommissionDeadlineBadge.DueToday -> strings.dueTodayLabel
    CommissionDeadlineBadge.DueTomorrow -> strings.dueTomorrowLabel
    is CommissionDeadlineBadge.DueSoon -> String.format(Locale.getDefault(), strings.dueInDaysFmt, days.toInt())
    is CommissionDeadlineBadge.OnTrack -> String.format(Locale.getDefault(), strings.dueInDaysFmt, days.toInt())
}

fun formatCommissionMoney(amount: Double, currency: String): String {
    val safeAmount = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
    val roundedInt = safeAmount.toLong()
    val numText = if (kotlin.math.abs(safeAmount - roundedInt.toDouble()) < 0.005) {
        roundedInt.toString()
    } else {
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(safeAmount)
    }
    val cur = currency.trim().ifBlank { "USD" }
    return "$numText $cur"
}

fun formatCommissionDate(millis: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))

fun buildCommissionClientSummary(
    item: CommissionItem,
    strings: CommissionStrings,
    nowMillis: Long = System.currentTimeMillis()
): String {
    return buildString {
        append(strings.summaryHeaderPrefix)
        append(": ")
        append(item.title.ifBlank { "-" })
        if (item.commissionType.isNotBlank()) {
            append(" (")
            append(item.commissionType.trim())
            append(")")
        }
        append("\n")
        if (item.clientName.isNotBlank()) {
            append(strings.summaryClientLabel)
            append(": ")
            append(item.clientName.trim())
            append("\n")
        }
        append(strings.summaryStatusLabel)
        append(": ")
        append(item.status.labelFor(strings))
        append("\n")
        append(strings.summaryPaymentLabel)
        append(": ")
        append(item.paymentStatus.labelFor(strings))
        if (item.totalFee > 0.0) {
            append(" · ")
            append(strings.totalFeeLabel)
            append(": ")
            append(formatCommissionMoney(item.totalFee, item.currency))
            if (item.paymentStatus == CommissionPaymentStatus.DEPOSIT) {
                if (item.depositAmount > 0.0) {
                    append(" · ")
                    append(strings.depositLabel)
                    append(": ")
                    append(formatCommissionMoney(item.depositAmount, item.currency))
                }
                if (item.remainingBalance > 0.0) {
                    append(" · ")
                    append(strings.balanceLabel)
                    append(": ")
                    append(formatCommissionMoney(item.remainingBalance, item.currency))
                }
            }
        }
        item.dueDateMillis?.let { due ->
            append("\n")
            append(strings.dueDateLabel)
            append(": ")
            append(formatCommissionDate(due))
            val badge = computeCommissionDeadline(due, item.status, nowMillis)
            if (badge != CommissionDeadlineBadge.None) {
                append(" (")
                append(badge.formatLabel(strings))
                append(")")
            }
        }
        if (item.checklist.isNotEmpty()) {
            val doneCount = item.checklist.count { it.isDone }
            append("\n")
            append(strings.summaryProgressLabel)
            append(": ")
            append(doneCount)
            append("/")
            append(item.checklist.size)
            item.checklist.forEach { step ->
                append("\n  ")
                append(if (step.isDone) "[x] " else "[ ] ")
                append(step.label)
            }
        }
        if (item.scopeDescription.isNotBlank()) {
            append("\n\n")
            append(item.scopeDescription.trim())
        }
        item.notesHistory.firstOrNull()?.let { latestNote ->
            append("\n\n")
            append(formatCommissionDate(latestNote.createdAtMillis))
            append(": ")
            append(latestNote.text.trim())
        }
    }
}
