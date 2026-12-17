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
    val per = Math.round(rule.amountMinor.toDouble() / Frequency.valueOf(rule.frequency).months)
    return if (rule.kind == "INCOME") per else -per
}

/** Net per month across rules that have not ended by [today]. */
fun netPerMonthMinor(rules: List<RecurringEntity>, today: LocalDate): Long =
    rules.filter { it.endDate == null || LocalDate.parse(it.endDate) >= today }
        .sumOf { monthlyEffectMinor(it) }
