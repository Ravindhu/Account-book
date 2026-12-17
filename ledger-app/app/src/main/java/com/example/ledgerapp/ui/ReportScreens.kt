package com.example.ledgerapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.networth.NetWorthReport
import java.time.LocalDate

/** Net worth now, the change over the last twelve months, and each month with its income and spending. */
@Composable
fun NetWorthSummaryScreen(report: NetWorthReport?, onBack: () -> Unit) {
    ReportScaffold("Net worth summary", onBack) {
        if (report == null) AppCard { MutedText("Net worth appears once you add accounts or entries.") }
        else NetWorthSummaryBody(report)
    }
}

@Composable
private fun NetWorthSummaryBody(report: NetWorthReport) {
    val months = report.months
    val change = if (months.isEmpty()) 0L else months.last().netWorthMinor - months.first().netWorthMinor
    AppCard {
        Text("Net worth now", fontWeight = FontWeight.SemiBold)
        Text(formatInr(report.netWorthMinor), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        MutedText("Over the last twelve months: ${signedRupees(change)}")
    }
    AppCard {
        Text("Month by month", fontWeight = FontWeight.SemiBold)
        months.indices.reversed().forEach { i ->
            val m = months[i]
            val monthChange = if (i == 0) null else m.netWorthMinor - months[i - 1].netWorthMinor
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(m.label, fontWeight = FontWeight.SemiBold)
                    MutedText("In ${formatInr(m.incomeMinor)} · Out ${formatInr(m.expenseMinor)}")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatInr(m.netWorthMinor), fontWeight = FontWeight.SemiBold)
                    Text(
                        monthChange?.let { signedRupees(it) } ?: "–",
                        color = when {
                            monthChange == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            monthChange >= 0 -> IncomeGreen
                            else -> ExpenseRed
                        },
                    )
                }
            }
        }
    }
}

/** Each module's value grouped by kind, with liquid money at the end. Switched-off modules are marked. */
@Composable
fun AssetSummaryScreen(report: NetWorthReport?, onBack: () -> Unit) {
    ReportScaffold("Asset summary", onBack) {
        if (report == null) AppCard { MutedText("Assets appear once you add them.") }
        else AssetSummaryBody(report)
    }
}

@Composable
private fun AssetSummaryBody(report: NetWorthReport) {
    AppCard {
        Text("Net worth", fontWeight = FontWeight.SemiBold)
        Text(formatInr(report.netWorthMinor), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        MutedText("Only modules that are included count. Liabilities are shown as negatives.")
    }
    report.modules.groupBy { it.group }.forEach { (group, modules) ->
        val groupTotal = modules.filter { it.included }.sumOf { it.valueMinor }
        AppCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(group, fontWeight = FontWeight.SemiBold)
                Text(formatInr(groupTotal), fontWeight = FontWeight.SemiBold)
            }
            modules.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.label)
                        if (!m.included) MutedText("Left out of net worth")
                    }
                    Text(
                        formatInr(m.valueMinor),
                        color = if (m.valueMinor < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
    AppCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Liquid money", fontWeight = FontWeight.SemiBold)
            Text(formatInr(report.liquidityMinor), fontWeight = FontWeight.SemiBold)
        }
        report.liquidityParts.forEach { part ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(part.label, modifier = Modifier.weight(1f))
                Text(formatInr(part.valueMinor))
            }
        }
    }
}

/** Income, expenses and savings for each calendar year, newest first. Amounts are in rupees. */
@Composable
fun YearlySummaryScreen(entries: List<EntryRow>, onBack: () -> Unit) {
    ReportScaffold("Yearly summary", onBack) {
        val years = entries
            .filter { it.kind == "INCOME" || it.kind == "EXPENSE" }
            .groupBy { it.date.substring(0, 4) }
            .toList()
            .sortedByDescending { it.first }
        if (years.isEmpty()) AppCard { MutedText("Yearly totals appear once you add income or expenses.") }
        val thisYear = LocalDate.now().year.toString()
        years.forEach { (year, rows) ->
            val income = rows.filter { it.kind == "INCOME" }.sumOf { it.inrMinor }
            val expense = rows.filter { it.kind == "EXPENSE" }.sumOf { it.inrMinor }
            val saved = income - expense
            val rate = if (income > 0L) saved * 100.0 / income else null
            AppCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (year == thisYear) "$year (so far)" else year, fontWeight = FontWeight.SemiBold)
                    Text(signedRupees(saved), fontWeight = FontWeight.SemiBold, color = if (saved < 0L) ExpenseRed else IncomeGreen)
                }
                MutedText("Income ${formatInr(income)} · Expenses ${formatInr(expense)}")
                MutedText("Saved ${rate?.let { "%.0f%%".format(it) } ?: "–"} of income")
            }
        }
        if (years.isNotEmpty()) MutedText("Savings is income less expenses. Year-end net worth is not tracked per year yet.")
    }
}

@Composable
private fun ReportScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title, onBack)
        content()
    }
}

private fun signedRupees(minor: Long): String =
    (if (minor < 0L) "−" else "+") + formatInr(kotlin.math.abs(minor))
