package com.example.ledgerapp.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.EntryRow

@Composable
fun BreakdownScreen(
    kind: String,
    entries: List<EntryRow>,
    period: PeriodState,
    onBack: () -> Unit,
    onCategory: (String) -> Unit,
) {
    val isIncome = kind == "INCOME"
    val title = if (isIncome) "Money in" else "Money out"
    val rows = entriesInRange(entries, period.range()).filter { it.kind == kind }
    val total = rows.sumOf { it.inrMinor }
    val groups = rows
        .groupBy { categoryName(it.categoryRef.orEmpty(), kind) }
        .map { (name, list) -> name to list.sumOf { it.inrMinor } }
        .sortedByDescending { it.second }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title, onBack)
        PeriodBar(period)
        AppCard {
            Text(
                formatInr(total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isIncome) IncomeGreen else ExpenseRed,
            )
            MutedText("${period.label()} · ${rows.size} entries")
        }
        AppCard {
            Text("By category", fontWeight = FontWeight.SemiBold)
            if (groups.isEmpty()) MutedText("No entries in this period.")
            groups.forEach { (name, amount) ->
                val share = if (total > 0L) amount * 100.0 / total else 0.0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCategory(name) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name)
                        MutedText("${"%.1f".format(share)}% of ${title.lowercase()}")
                    }
                    Text(formatInr(amount))
                }
            }
        }
    }
}

@Composable
fun CategoryEntriesScreen(
    kind: String,
    category: String,
    entries: List<EntryRow>,
    period: PeriodState,
    onBack: () -> Unit,
    onOpenEntry: (EntryRow) -> Unit = {},
    onDeleteEntry: (EntryRow) -> Unit = {},
) {
    val rows = entriesInRange(entries, period.range()).filter {
        it.kind == kind && categoryName(it.categoryRef.orEmpty(), kind) == category
    }
    val total = rows.sumOf { it.inrMinor }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(category, onBack)
        PeriodBar(period)
        AppCard {
            Text(formatInr(total), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleLarge)
            MutedText("${rows.size} entries in ${period.label()}")
        }
        AppCard {
            if (rows.isEmpty()) MutedText("No entries for this category in this period.")
            var actionEntry by remember { mutableStateOf<EntryRow?>(null) }
            rows.forEach { row -> EntryLine(row, onClick = { onOpenEntry(row) }, onLongClick = { actionEntry = row }) }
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
