package com.example.ledgerapp.recurring

import com.example.ledgerapp.data.RecurringEntity
import java.time.LocalDate

enum class Frequency(val months: Long, val label: String) {
    MONTHLY(1, "Monthly"),
    QUARTERLY(3, "Quarterly"),
    YEARLY(12, "Yearly"),
}

/** What the form hands back before the rule is stored. Amount is still text. */
data class RecurringDraft(
    val kind: String,
    val name: String,
    val category: String,
    val accountId: String,
    val amountText: String,
    val frequency: Frequency,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val notes: String = "",
    /** For transfers to an account: the account the money goes to. */
    val toAccountId: String? = null,
    /** For wealth entries: the ledger reference of the PF account or business, such as EXTERNAL:PF:<id>. */
    val wealthRef: String? = null,
    /** The wealth item's name, kept on the rule so it can be shown without looking the item up. */
    val wealthLabel: String? = null,
)

/** A due date that has not been confirmed yet. */
data class DueItem(val rule: RecurringEntity, val date: LocalDate)

/**
 * Due dates from the first date, stepping by the frequency, up to [today] and the end date,
 * skipping any date already confirmed (on or before lastPostedDate).
 */
fun dueDates(rule: RecurringEntity, today: LocalDate): List<LocalDate> {
    val start = LocalDate.parse(rule.startDate)
    val end = rule.endDate?.let { LocalDate.parse(it) }
    val confirmed = rule.lastPostedDate?.let { LocalDate.parse(it) }
    val step = Frequency.valueOf(rule.frequency).months
    val out = mutableListOf<LocalDate>()
    var n = 0L
    while (true) {
        val date = start.plusMonths(n * step)
        if (date > today) break
        if (end != null && date > end) break
        if (confirmed == null || date > confirmed) out.add(date)
        n++
    }
    return out
}

/** The next date not yet confirmed, or null when the rule has ended. */
fun nextDue(rule: RecurringEntity): LocalDate? {
    val start = LocalDate.parse(rule.startDate)
    val end = rule.endDate?.let { LocalDate.parse(it) }
    val confirmed = rule.lastPostedDate?.let { LocalDate.parse(it) }
    val step = Frequency.valueOf(rule.frequency).months
    var n = 0L
    while (true) {
        val date = start.plusMonths(n * step)
        if (end != null && date > end) return null
        if (confirmed == null || date > confirmed) return date
        n++
    }
}

fun dueItems(rules: List<RecurringEntity>, today: LocalDate): List<DueItem> =
    rules.flatMap { rule -> dueDates(rule, today).map { DueItem(rule, it) } }
        .sortedBy { it.date }

/** Monthly effect of one rule in paise: income positive, expense negative. Quarterly is a third, yearly a twelfth. */
fun monthlyEffectMinor(rule: RecurringEntity): Long {
    if (rule.kind == "TRANSFER") return 0L
    val per = Math.round(rule.amountMinor.toDouble() / Frequency.valueOf(rule.frequency).months)
    return if (rule.kind == "INCOME") per else -per
}

/** Net per month across rules that have not ended by [today]. */
fun netPerMonthMinor(rules: List<RecurringEntity>, today: LocalDate): Long =
    rules.filter { it.endDate == null || LocalDate.parse(it.endDate) >= today }
        .sumOf { monthlyEffectMinor(it) }

/** A wealth item a recurring entry can post to: a PF account (ledger ref EXTERNAL:PF:<id>) or a business. */
data class WealthTarget(val ref: String, val label: String)

/** PF accounts only for money coming back out of wealth; any wealth item for everything else. */
fun wealthTargetsFor(kind: String, all: List<WealthTarget>): List<WealthTarget> =
    if (kind == "INCOME") all.filter { it.ref.startsWith("EXTERNAL:PF:") } else all

/** A short description of where a rule's money goes, for the rule and due lists. */
fun destinationLabel(rule: RecurringEntity, accountName: (String) -> String): String = when {
    rule.kind == "TRANSFER" && rule.toAccountId != null ->
        "${accountName(rule.accountId)} to ${accountName(rule.toAccountId)}"
    rule.kind == "TRANSFER" && rule.wealthRef != null ->
        "${accountName(rule.accountId)} to ${rule.wealthLabel ?: "wealth item"}"
    rule.kind == "TRANSFER" -> accountName(rule.accountId)
    rule.wealthRef != null ->
        "${accountName(rule.accountId)} ${if (rule.kind == "INCOME") "from" else "to"} ${rule.wealthLabel ?: "wealth item"}"
    else -> "${rule.category} · ${accountName(rule.accountId)}"
}
