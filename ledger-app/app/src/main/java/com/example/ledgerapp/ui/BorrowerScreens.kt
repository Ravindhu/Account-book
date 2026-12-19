package com.example.ledgerapp.ui

import com.example.ledgerapp.networth.NetWorthModules

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.borrowers.BorrowerRow
import com.example.ledgerapp.borrowers.Direction
import com.example.ledgerapp.data.LoanEntity
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AccountType

private val BORROWER_FIELDS = listOf(
    AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. Ravi (friend)")),
    AssetField("direction", FormField(FieldKind.CHOICE, "Direction", options = listOf("Lent", "Borrowed"))),
    AssetField("principal", FormField(FieldKind.AMOUNT, "Loan amount (₹)")),
    AssetField("rate", FormField(FieldKind.TEXT, "Interest rate (% a year)", "Optional")),
    AssetField("start", FormField(FieldKind.DATE, "Start date")),
    AssetField("due", FormField(FieldKind.DATE, "Due date")),
)

private val LOAN_FIELDS = BORROWER_FIELDS.filter { it.key in setOf("principal", "rate", "start", "due") }

@Composable
fun BorrowersScreen(
    rows: List<BorrowerRow>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    var showArchived by remember { mutableStateOf(false) }
    val active = rows.filter { !it.archived }
    val lent = active.filter { it.direction == Direction.LENT }.sumOf { it.outstanding }
    val owed = active.filter { it.direction == Direction.BORROWED }.sumOf { it.outstanding }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Borrowers and loans", onBack)
        AppCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    MutedText("Lent out")
                    Text(formatInr(lent), color = IncomeGreen, fontWeight = FontWeight.SemiBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    MutedText("I owe")
                    Text(formatInr(owed), color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                }
            }
            MutedText("Archived people are not counted.")
        }
        active.forEach { BorrowerCard(it, onOpen) }
        if (active.isEmpty()) MutedText("No active borrowers yet.")
        val archived = rows.filter { it.archived }
        if (archived.isNotEmpty()) {
            TextButton(onClick = { showArchived = !showArchived }) {
                Text(if (showArchived) "Hide archived (${archived.size})" else "Show archived (${archived.size})")
            }
            if (showArchived) archived.forEach { BorrowerCard(it, onOpen) }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ New borrower") }
    }
}

@Composable
private fun BorrowerCard(row: BorrowerRow, onOpen: (String) -> Unit) {
    AppCard(modifier = Modifier.clickable { onOpen(row.id) }) {
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(row.name, fontWeight = FontWeight.SemiBold)
                val due = row.nextDue?.let { " · next due $it" } ?: ""
                MutedText("${row.direction.label} · ${row.openLoans} open loan(s)$due")
            }
            Text(
                formatInr(row.outstanding),
                color = if (row.direction == Direction.LENT) IncomeGreen else ExpenseRed,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** A form with a fixed set of fields, a validation message, and a Save button. */
@Composable
fun SimpleForm(
    title: String,
    fields: List<AssetField>,
    onBack: () -> Unit,
    validate: (Map<String, String>) -> String?,
    onSave: (Map<String, String>) -> Unit,
    /** Values the form starts with, used when editing an existing record. */
    initial: Map<String, String> = emptyMap(),
    /** When given, the form asks which account the money moves through and stores it as values["accountId"]. */
    accounts: List<AccountWithBalance> = emptyList(),
    /** A short guide shown above the fields, for forms where a mistake would count money twice. */
    note: String? = null,
) {
    val values = remember(title, initial) { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title, onBack)
        note?.let {
            AppCard { MutedText(it) }
        }
        AppCard {
            fields.forEach { asset ->
                AssetFieldInput(asset.field, values[asset.key].orEmpty()) {
                    values[asset.key] = it
                    error = null
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        if (accounts.isNotEmpty()) {
            AppCard {
                MutedText("Account the money moves through:")
                AccountChoice(
                    accounts.filter { it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name },
                    values["accountId"].orEmpty(),
                ) {
                    values["accountId"] = it
                    error = null
                }
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                error = validate(values.toMap())
                if (error == null) onSave(values.toMap())
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Teal),
        ) {
            Text("Save")
        }
    }
}

private fun validateLoan(values: Map<String, String>): String? = when {
    parseRupees(values["principal"]) <= 0L -> "Enter the loan amount."
    values["accountId"].isNullOrBlank() -> "Choose the account the money moves through."
    else -> null
}

@Composable
fun BorrowerFormScreen(accounts: List<AccountWithBalance>, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "New borrower",
        fields = BORROWER_FIELDS,
        onBack = onBack,
        accounts = accounts,
        validate = { values ->
            when {
                values["name"].orEmpty().isBlank() -> "Enter a name."
                else -> validateLoan(values)
            }
        },
        onSave = onSave,
    )
}

@Composable
fun LoanFormScreen(name: String, accounts: List<AccountWithBalance>, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "Give loan again to $name",
        fields = LOAN_FIELDS,
        onBack = onBack,
        accounts = accounts,
        validate = ::validateLoan,
        onSave = onSave,
    )
}

@Composable
fun ArchiveFormScreen(name: String, onBack: () -> Unit, onSave: (String) -> Unit) {
    SimpleForm(
        title = "Archive $name",
        fields = listOf(AssetField("reason", FormField(FieldKind.TEXT, "Reason for archiving", "e.g. Settled in cash"))),
        onBack = onBack,
        validate = { values -> if (values["reason"].orEmpty().isBlank()) "Enter a reason to archive." else null },
        onSave = { onSave(it["reason"].orEmpty().trim()) },
    )
}

@Composable
fun BorrowerDetailScreen(
    row: BorrowerRow,
    loans: List<LoanEntity>,
    accounts: List<AccountWithBalance> = emptyList(),
    onRepay: (loanId: String, amountText: String, accountId: String) -> Unit,
    onWriteOff: (loanId: String) -> Unit,
    onGiveAgain: () -> Unit,
    onArchive: () -> Unit,
    onReopen: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(row.name, onBack)
        AppCard {
            MutedText(row.direction.label)
            Text(formatInr(row.outstanding), style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Outstanding across open loans")
            if (row.archived) {
                Text("Archived", color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                row.archiveReason?.let { MutedText("Reason: $it") }
            }
        }
        Text("Loans", fontWeight = FontWeight.SemiBold)
        loans.forEach { loan ->
            LoanCard(loan, accounts, onRepay, onWriteOff)
        }
        if (loans.isEmpty()) MutedText("No loans recorded.")
        if (row.archived) {
            Button(onClick = onReopen, modifier = Modifier.fillMaxWidth()) { Text("Reopen") }
        } else {
            Button(
                onClick = onGiveAgain,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Teal),
            ) { Text("Give loan again") }
            OutlinedButton(onClick = onArchive, modifier = Modifier.fillMaxWidth()) { Text("Archive") }
        }
    }
}

@Composable
private fun LoanCard(
    loan: LoanEntity,
    accounts: List<AccountWithBalance>,
    onRepay: (String, String, String) -> Unit,
    onWriteOff: (String) -> Unit,
) {
    var amount by remember(loan.id) { mutableStateOf("") }
    val liquidAccounts = accounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }
    var accountId by remember(loan.id) { mutableStateOf(liquidAccounts.firstOrNull()?.account?.id ?: "") }
    val open = loan.status == "OPEN"
    AppCard {
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Principal ${formatInr(loan.principalMinor)}")
                MutedText(
                    buildString {
                        if (loan.rate.isNotBlank()) append("${loan.rate}% a year · ")
                        if (loan.dueDate.isNotBlank()) append("due ${loan.dueDate}") else append("no due date")
                    },
                )
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text(formatInr(loan.outstandingMinor), fontWeight = FontWeight.SemiBold)
                MutedText(
                    when (loan.status) {
                        "OPEN" -> "open"
                        "WRITTEN_OFF" -> "written off"
                        else -> "closed"
                    },
                )
                if (loan.status == "WRITTEN_OFF") loan.writeOffReason?.let { MutedText("Reason: $it") }
            }
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            MutedText("Repayment is received into or paid from:")
            AccountChoice(liquidAccounts, accountId) { accountId = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Repayment (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onRepay(loan.id, amount, accountId); amount = "" }) { Text("Record") }
            }
            OutlinedButton(onClick = { onWriteOff(loan.id) }, modifier = Modifier.fillMaxWidth()) { Text("Write off as not recoverable") }
        }
    }
}

@Composable
fun WriteOffFormScreen(onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "Write off loan",
        fields = listOf(
            AssetField("date", FormField(FieldKind.DATE, "Written off on")),
            AssetField("reason", FormField(FieldKind.TEXT, "Reason", "e.g. Not recoverable after repeated reminders")),
        ),
        onBack = onBack,
        validate = { v -> if (v["reason"].orEmpty().isBlank()) "Enter the reason." else null },
        onSave = onSave,
    )
}
