package com.example.ledgerapp.ui

import java.math.BigDecimal
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.budgets.BudgetRow
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.ObligationEntity
import com.example.ledgerapp.obligations.Cadence
import com.example.ledgerapp.obligations.ObligationDraft
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun BudgetScreen(
    rows: List<BudgetRow>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) {
    val limit = rows.sumOf { it.limitMinor }
    val spent = rows.sumOf { it.spentMinor }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Budgets", onBack)
        AppCard {
            MutedText("Net total, this month")
            Text(
                "${formatInr(limit - spent)} left",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (limit - spent < 0L) ExpenseRed else IncomeGreen,
            )
            MutedText("Spent ${formatInr(spent)} of ${formatInr(limit)}")
        }
        AppCard {
            if (rows.isEmpty()) MutedText("No budgets yet. Set a monthly limit for an expense category.")
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(row.category, fontWeight = FontWeight.SemiBold)
                    MutedText("${row.percent}%")
                }
                LinearProgressIndicator(
                    progress = { row.fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (row.percent >= 100) ExpenseRed else Teal,
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    MutedText("${formatInr(row.spentMinor)} of ${formatInr(row.limitMinor)}")
                    TextButton(onClick = { onRemove(row.category) }) { Text("Remove", color = ExpenseRed) }
                }
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Set budget") }
        MutedText("Spending is read from this month's expense entries. Setting a budget replaces the limit for that category.")
    }
}

@Composable
fun BudgetFormScreen(
    categories: List<String>,
    onBack: () -> Unit,
    onSave: (category: String, amountText: String) -> Unit,
) {
    var categoryIndex by remember { mutableIntStateOf(0) }
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Set budget", onBack)
        AppCard {
            Text("Category", fontWeight = FontWeight.SemiBold)
            categories.forEachIndexed { i, category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoryIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == categoryIndex, onClick = { categoryIndex = i })
                    Text(category)
                }
            }
        }
        AppCard {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Monthly limit (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                if (parseRupees(amountText) <= 0L) {
                    error = "Enter the monthly limit."
                } else {
                    onSave(categories[categoryIndex], amountText)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
    }
}

@Composable
fun ObligationsScreen(
    obligations: List<ObligationEntity>,
    accounts: List<AccountWithBalance>,
    today: LocalDate,
    onPay: (ObligationEntity) -> Unit,
    onSkip: (ObligationEntity, String) -> Unit,
    onEdit: (ObligationEntity) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    var skipTarget by remember { mutableStateOf<ObligationEntity?>(null) }
    var reason by remember { mutableStateOf("") }

    val open = obligations
        .mapNotNull { o -> o.dueDate?.let { o to LocalDate.parse(it) } }
        .sortedBy { it.second }

    fun accountName(id: String): String = accounts.firstOrNull { it.account.id == id }?.account?.name ?: "Account"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Obligations", onBack)
        AppCard {
            MutedText("Net total due")
            Text(
                formatInr(open.sumOf { it.first.amountMinor }),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            MutedText("${open.size} open dues")
        }
        AppCard {
            if (open.isEmpty()) MutedText("No open obligations.")
            open.forEach { (obligation, due) ->
                val days = ChronoUnit.DAYS.between(today, due)
                val status = when {
                    days < 0L -> "Overdue by ${-days} days"
                    days == 0L -> "Due today"
                    else -> "In $days days"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(obligation.title, fontWeight = FontWeight.SemiBold)
                        MutedText(
                            "${obligation.category} · ${Cadence.valueOf(obligation.cadence).label} · " +
                                "paid from ${accountName(obligation.accountId)}",
                        )
                        Text(
                            "due $due · $status",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (days < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(formatInr(obligation.amountMinor))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(onClick = { onPay(obligation) }, modifier = Modifier.weight(1f)) { Text("Paid") }
                    OutlinedButton(
                        onClick = {
                            reason = ""
                            skipTarget = obligation
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Skip") }
                }
                OutlinedButton(onClick = { onEdit(obligation) }, modifier = Modifier.fillMaxWidth()) { Text("Edit") }
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Add obligation") }
        MutedText("Skip needs a reason. Paying records the payment and creates the next due date.")
    }

    skipTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { skipTarget = null },
            title = { Text("Skip ${target.title}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSkip(target, reason.trim())
                        skipTarget = null
                    },
                    enabled = reason.isNotBlank(),
                ) { Text("Skip") }
            },
            dismissButton = {
                TextButton(onClick = { skipTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ObligationFormScreen(
    accounts: List<AccountWithBalance>,
    initial: ObligationEntity? = null,
    onBack: () -> Unit,
    onSave: (ObligationDraft) -> Unit,
    onDelete: (String) -> Unit = {},
) {
    val today = remember { LocalDate.now() }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(initial?.let { BigDecimal.valueOf(it.amountMinor, 2).toPlainString() }.orEmpty())
    }
    var categoryIndex by remember {
        mutableIntStateOf(categoriesFor("EXPENSE").indexOf(initial?.category).coerceAtLeast(0))
    }
    var cadenceIndex by remember {
        mutableIntStateOf(Cadence.entries.indexOfFirst { it.name == (initial?.cadence ?: Cadence.MONTHLY.name) })
    }
    var accountIndex by remember {
        mutableIntStateOf(accounts.indexOfFirst { it.account.id == initial?.accountId }.coerceAtLeast(0))
    }
    var dueDate by remember { mutableStateOf(initial?.dueDate?.let { LocalDate.parse(it) } ?: today) }
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val categories = categoriesFor("EXPENSE")
    val cadences = Cadence.entries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("New obligation", onBack)
        AppCard {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("e.g. Property tax, Society maintenance") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AppCard {
            Text("Category", fontWeight = FontWeight.SemiBold)
            categories.forEachIndexed { i, category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoryIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == categoryIndex, onClick = { categoryIndex = i })
                    Text(category)
                }
            }
        }
        AppCard {
            Text("How often", fontWeight = FontWeight.SemiBold)
            cadences.forEachIndexed { i, cadence ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { cadenceIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == cadenceIndex, onClick = { cadenceIndex = i })
                    Text(cadence.label)
                }
            }
            DateField(
                label = "First due date",
                value = dueDate,
                onChange = { dueDate = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AppCard {
            Text("Paid from", fontWeight = FontWeight.SemiBold)
            if (accounts.isEmpty()) MutedText("Add an account first from the Accounts tab.")
            accounts.forEachIndexed { i, account ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { accountIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == accountIndex, onClick = { accountIndex = i })
                    Text(account.account.name)
                }
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val account = accounts.getOrNull(accountIndex)
                error = when {
                    title.isBlank() -> "Enter a title."
                    parseRupees(amountText) <= 0L -> "Enter the amount."
                    account == null -> "Add an account first."
                    account.account.currency != "INR" -> "Obligations are paid from INR accounts only."
                    else -> null
                }
                if (error == null && account != null) {
                    onSave(
                        ObligationDraft(
                            title = title,
                            category = categories[categoryIndex],
                            amountText = amountText,
                            cadence = cadences[cadenceIndex],
                            dueDate = dueDate,
                            accountId = account.account.id,
                            id = initial?.id,
                            createdAt = initial?.createdAt,
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
        if (initial != null) {
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Delete obligation", color = ExpenseRed)
            }
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete ${initial.title}?") },
                    text = { Text("Past payments and skips stay in the ledger. Only the schedule is removed.") },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDelete = false
                            onDelete(initial.id)
                        }) { Text("Delete", color = ExpenseRed) }
                    },
                    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
                )
            }
        }
    }
}
