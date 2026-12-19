package com.example.ledgerapp.ui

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
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.EntryRow
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ADJUSTMENT_CATEGORY = "Balance adjustment"

/** Balance adjustments from every account, by month. Each one moves an account to its real balance. */
@Composable
fun AdjustingEntryScreen(
    entries: List<EntryRow>,
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
) {
    val adjustments = entries.filter {
        it.categoryRef == CATEGORY_REF_PREFIX + ADJUSTMENT_CATEGORY || it.description == ADJUSTMENT_CATEGORY
    }
    val months = adjustments
        .groupBy { YearMonth.from(LocalDate.parse(it.date)) }
        .toSortedMap(compareByDescending { it })
    val monthTitle = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    val dayTitle = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    val accountNames = accounts.associate { it.account.id to it.account.name }

    fun signed(row: EntryRow): Long = if (row.kind == "INCOME") row.amountMinor else -row.amountMinor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Adjusting entry report", onBack)
        AppCard {
            MutedText("Adjustments added (+) or taken out (−) of each account, to bring it to its real balance.")
            Text(
                "Total ${formatInr(adjustments.sumOf { signed(it) })}",
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (months.isEmpty()) {
            MutedText("No adjusting entries yet.")
        }
        months.forEach { (month, rows) ->
            AppCard {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(month.format(monthTitle), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(formatInr(rows.sumOf { signed(it) }), fontWeight = FontWeight.SemiBold)
                }
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(accountNames[row.accountId] ?: "Account")
                            MutedText(LocalDate.parse(row.date).format(dayTitle))
                        }
                        val amount = signed(row)
                        Text(
                            (if (amount >= 0) "+ " else "− ") + formatInr(kotlin.math.abs(amount)),
                            color = if (amount >= 0) IncomeGreen else ExpenseRed,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}
