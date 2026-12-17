package com.example.ledgerapp.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.networth.NetWorthReport
import java.time.LocalDate

/** Amount in INR paise: rupees as-is, or the foreign amount times the rate typed on the entry. */
val EntryRow.inrMinor: Long
    get() = toInrMinor(amountMinor, currency, fxRate)

private val UnspentColor = Color(0xFFE3E7EE)

/** Rows whose date falls inside [range]. Dates are stored as ISO yyyy-MM-dd. */
fun entriesInRange(entries: List<EntryRow>, range: DateRange): List<EntryRow> =
    entries.filter { range.contains(LocalDate.parse(it.date)) }

/** Expense categories as slices of income, plus the part of income left unspent. */
fun buildPieSlices(rows: List<EntryRow>, income: Long, expense: Long): List<PieSlice> {
    val byCategory = rows.filter { it.kind == "EXPENSE" }
        .groupBy { categoryName(it.categoryRef.orEmpty(), it.kind) }
        .map { (name, list) -> name to list.sumOf { it.inrMinor } }
        .sortedByDescending { it.second }
    val slices = byCategory
        .mapIndexed { i, (name, value) -> PieSlice(name, value, SliceColors[i % SliceColors.size]) }
        .toMutableList()
    val unspent = income - expense
    if (unspent > 0L) slices += PieSlice("Unspent", unspent, UnspentColor, unspent = true)
    return slices
}

@Composable
fun HomeContent(
    accounts: List<AccountWithBalance>,
    entries: List<EntryRow>,
    period: PeriodState,
    netWorthMinor: Long,
    report: NetWorthReport?,
    onOpenFlow: (String) -> Unit,
    onOpenNetWorth: () -> Unit = {},
    dueCount: Int = 0,
    onReviewDue: () -> Unit = {},
    onOpenEntry: (EntryRow) -> Unit = {},
    onDeleteEntry: (EntryRow) -> Unit = {},
    /** One line about the best chit stage, or null when there are no chits. */
    chitLine: String? = null,
    onOpenChits: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val inPeriod = entriesInRange(entries, period.range())
    val income = inPeriod.filter { it.kind == "INCOME" }.sumOf { it.inrMinor }
    val expense = inPeriod.filter { it.kind == "EXPENSE" }.sumOf { it.inrMinor }
    val slices = buildPieSlices(inPeriod, income, expense)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (dueCount > 0) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$dueCount recurring ${if (dueCount == 1) "entry" else "entries"} to confirm",
                            fontWeight = FontWeight.SemiBold,
                        )
                        MutedText("Check each due date before it is posted.")
                    }
                    TextButton(onClick = onReviewDue) { Text("Review") }
                }
            }
        }
        AppCard {
            MutedText("Net worth")
            Text(
                formatInr(netWorthMinor),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                MutedText("Liquidity ${formatInr(report?.liquidityMinor ?: 0L)}", modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenNetWorth) { Text("Full report") }
            }
        }
        if (chitLine != null) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        MutedText("Chit funds, best auction stage")
                        Text(chitLine, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onOpenChits) { Text("Open") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Money in", income, IncomeGreen, Modifier.weight(1f)) { onOpenFlow("INCOME") }
            StatTile("Money out", expense, ExpenseRed, Modifier.weight(1f)) { onOpenFlow("EXPENSE") }
        }
        PeriodBar(period)
        HomeChartsCard(
            slices = slices,
            income = income,
            pieSubtitle = "${period.label()} · slices are % of income",
            months = report?.months.orEmpty(),
        )
        AppCard {
            Text("Recent entries", fontWeight = FontWeight.SemiBold)
            var actionEntry by remember { mutableStateOf<EntryRow?>(null) }
            if (inPeriod.isEmpty()) MutedText("No entries in this period.")
            inPeriod.take(5).forEach { row -> EntryLine(row, onClick = { onOpenEntry(row) }, onLongClick = { actionEntry = row }) }
            actionEntry?.let { entry ->
                ItemActionsDialog(
                    title = entry.description.substringBefore(" · "),
                    deleteMessage = "This entry will be removed from your books. This cannot be undone.",
                    onEdit = { actionEntry = null; onOpenEntry(entry) },
                    onDelete = { actionEntry = null; onDeleteEntry(entry) },
                    onDismiss = { actionEntry = null },
                )
            }
        }
    }
}

/** One entry in a list. A tap opens it for editing; a long press opens the Edit or Delete menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntryLine(row: EntryRow, onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null) {
    val isIncome = row.kind == "INCOME"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick) else Modifier)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                row.description.substringBefore(" · "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MutedText(
                row.date + if (row.currency == "INR") "" else " · ${row.currency} ${"%.2f".format(row.amountMinor / 100.0)}",
            )
        }
        Text(
            (if (isIncome) "+" else "-") + formatInr(row.inrMinor),
            color = if (isIncome) IncomeGreen else ExpenseRed,
        )
    }
}
