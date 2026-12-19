package com.example.ledgerapp.reminders

import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.chits.nextInstalmentDate
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.BorrowerEntity
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.LoanEntity
import com.example.ledgerapp.data.ObligationEntity
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.inventory.calcInventory
import com.example.ledgerapp.recurring.DueItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ReminderGroup(val label: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    NEXT_7("Next 7 days"),
}

/** The screen a reminder opens when tapped. */
sealed class ReminderTarget {
    data class Chit(val id: String) : ReminderTarget()
    data class Borrower(val id: String) : ReminderTarget()
    data object Pledges : ReminderTarget()
    data class Pledge(val id: String) : ReminderTarget()
    data object Obligations : ReminderTarget()
    data class Obligation(val id: String) : ReminderTarget()
    data class Item(val id: String) : ReminderTarget()
    data object Recurring : ReminderTarget()
    data object Inventory : ReminderTarget()
}

data class Reminder(
    val kind: String,
    val text: String,
    val whenText: String,
    val group: ReminderGroup,
    val target: ReminderTarget? = null,
    /** Days until due (negative when overdue), used to order reminders within a group. */
    val sortDays: Long = 0L,
)

private fun dueWhen(days: Long): String = when {
    days < 0L -> "Overdue by ${-days} days"
    days == 0L -> "Due today"
    else -> "In $days days"
}

private fun groupOf(days: Long): ReminderGroup = when {
    days < 0L -> ReminderGroup.OVERDUE
    days == 0L -> ReminderGroup.TODAY
    else -> ReminderGroup.NEXT_7
}

/**
 * Reminders are worked out from the data each time, not stored: due obligations, recurring
 * entries waiting for confirmation, loan and pledge due dates, and inventory that needs a valuation.
 */
fun buildReminders(
    today: LocalDate,
    leadDays: Long,
    obligations: List<ObligationEntity>,
    recurringDues: List<DueItem>,
    inventory: List<InventoryEntity>,
    pledges: List<PledgeEntity>,
    loans: List<LoanEntity>,
    borrowers: List<BorrowerEntity>,
    chits: List<ChitEntity> = emptyList(),
): List<Reminder> {
    val out = mutableListOf<Reminder>()
    fun daysUntil(date: LocalDate): Long = ChronoUnit.DAYS.between(today, date)

    obligations.forEach { o ->
        val due = o.dueDate?.let { LocalDate.parse(it) } ?: return@forEach
        val days = daysUntil(due)
        if (days <= leadDays) {
            out.add(Reminder("Obligation", "${o.title} due $due", dueWhen(days), groupOf(days), ReminderTarget.Obligation(o.id), days))
        }
    }

    recurringDues.forEach { due ->
        val days = daysUntil(due.date)
        out.add(Reminder("Recurring", "${due.rule.name} to confirm", dueWhen(days), groupOf(days), ReminderTarget.Recurring, days))
    }

    inventory.forEach { item ->
        if (calcInventory(item, today).stale) {
            out.add(Reminder("Valuation", "${item.name} needs a fresh valuation", "Stale", ReminderGroup.OVERDUE, ReminderTarget.Item(item.id), -100000L))
        }
    }

    pledges.forEach { p ->
        if (decodeAssetFields(p.fieldsJson)["status"] == "RELEASED") return@forEach
        val due = runCatching { LocalDate.parse(decodeAssetFields(p.fieldsJson)["due"].orEmpty()) }.getOrNull()
            ?: return@forEach
        val days = daysUntil(due)
        if (days <= leadDays) {
            out.add(Reminder("Pledge", "Pledge with ${p.lender} due $due", dueWhen(days), groupOf(days), ReminderTarget.Pledge(p.id), days))
        }
    }

    val names = borrowers.associate { it.id to it.name }
    loans.filter { it.status == "OPEN" }.forEach { loan ->
        val due = runCatching { LocalDate.parse(loan.dueDate) }.getOrNull() ?: return@forEach
        val days = daysUntil(due)
        if (days <= leadDays) {
            val who = names[loan.borrowerId] ?: "borrower"
            out.add(Reminder("Loan", "Loan with $who due $due", dueWhen(days), groupOf(days), ReminderTarget.Borrower(loan.borrowerId), days))
        }
    }

    chits.forEach { c ->
        val due = nextInstalmentDate(c) ?: return@forEach
        val days = daysUntil(due)
        if (days <= leadDays) {
            val who = c.organiser?.let { " to $it" }.orEmpty()
            out.add(Reminder("Chit", "${c.name} instalment$who due $due", dueWhen(days), groupOf(days), ReminderTarget.Chit(c.id), days))
        }
    }

    return out.sortedWith(compareBy<Reminder>({ it.group.ordinal }, { it.sortDays }))
}
