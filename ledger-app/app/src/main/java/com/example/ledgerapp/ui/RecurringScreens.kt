package com.example.ledgerapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import com.example.ledgerapp.data.SubCategoryEntity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.RecurringEntity
import com.example.ledgerapp.recurring.DueItem
import com.example.ledgerapp.recurring.Frequency
import com.example.ledgerapp.recurring.RecurringDraft
import com.example.ledgerapp.recurring.nextDue
import com.example.ledgerapp.recurring.WealthTarget
import com.example.ledgerapp.recurring.destinationLabel
import com.example.ledgerapp.recurring.wealthTargetsFor
import java.time.LocalDate

private fun signedAmount(kind: String, minor: Long): String = when (kind) {
    "TRANSFER" -> formatInr(minor)
    "INCOME" -> "+" + formatInr(minor)
    else -> "-" + formatInr(minor)
}

@Composable
fun RecurringScreen(
    rules: List<RecurringEntity>,
    dues: List<DueItem>,
    accounts: List<AccountWithBalance>,
    netPerMonthMinor: Long,
    onConfirm: (DueItem) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    fun accountName(id: String): String = accounts.firstOrNull { it.account.id == id }?.account?.name ?: "Account"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Recurring", onBack)
        AppCard {
            MutedText("Net per month from recurring rules")
            Text(
                formatInr(netPerMonthMinor),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (netPerMonthMinor < 0) ExpenseRed else IncomeGreen,
            )
            MutedText("Yearly rules shown as one-twelfth")
        }
        Text("Due to confirm", fontWeight = FontWeight.SemiBold)
        AppCard {
            if (dues.isEmpty()) MutedText("Nothing is due. You are up to date.")
            dues.forEach { due ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(due.rule.name, fontWeight = FontWeight.SemiBold)
                        MutedText("${due.date} · ${destinationLabel(due.rule) { accountName(it) }}")
                    }
                    Text(signedAmount(due.rule.kind, due.rule.amountMinor))
                }
                Button(onClick = { onConfirm(due) }, modifier = Modifier.fillMaxWidth()) { Text("Confirm and post") }
            }
        }
        Text("Rules", fontWeight = FontWeight.SemiBold)
        AppCard {
            if (rules.isEmpty()) MutedText("No recurring entries yet.")
            rules.forEach { rule ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.name, fontWeight = FontWeight.SemiBold)
                        MutedText(
                            "${destinationLabel(rule) { accountName(it) }} · ${Frequency.valueOf(rule.frequency).label} · " +
                                "next ${nextDue(rule)?.toString() ?: "ended"}",
                        )
                    }
                    Text(signedAmount(rule.kind, rule.amountMinor))
                }
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Add recurring entry") }
        MutedText("Each due date waits for your confirmation before it is posted.")
    }
}

@Composable
fun RecurringFormScreen(
    accounts: List<AccountWithBalance>,
    subCategories: List<SubCategoryEntity>,
    wealthTargets: List<WealthTarget>,
    onBack: () -> Unit,
    onSave: (RecurringDraft) -> Unit,
) {
    val today = remember { LocalDate.now() }
    var kind by remember { mutableStateOf("EXPENSE") }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var categoryIndex by remember { mutableIntStateOf(0) }
    var subCategory by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var accountIndex by remember { mutableIntStateOf(0) }
    var frequencyIndex by remember { mutableIntStateOf(0) }
    var startDate by remember { mutableStateOf(today) }
    var hasEnd by remember { mutableStateOf(false) }
    var endDate by remember { mutableStateOf(today.plusYears(1)) }
    var error by remember { mutableStateOf<String?>(null) }
    /** "" for none, "ACCOUNT:<id>" for another account, or "WEALTH:<ref>" for a wealth item. */
    var destId by remember { mutableStateOf("") }

    val categories = categoriesFor(kind)
    val destWealth = wealthTargets.firstOrNull { destId == "WEALTH:${it.ref}" }
    val usesCategory = kind != "TRANSFER" && destWealth == null
    val frequencies = Frequency.entries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Recurring entry", onBack)
        AppCard {
            Text("Type", fontWeight = FontWeight.SemiBold)
            listOf("INCOME" to "Money in", "EXPENSE" to "Money out", "TRANSFER" to "Transfer").forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { kind = value; categoryIndex = 0; destId = "" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = kind == value, onClick = { kind = value; categoryIndex = 0; destId = "" })
                    Text(label)
                }
            }
        }
        AppCard {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                placeholder = { Text("e.g. Salary, Home rent") },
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
        if (usesCategory) AppCard {
            Text("Category", fontWeight = FontWeight.SemiBold)
            categories.forEachIndexed { i, category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoryIndex = i; subCategory = "" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == categoryIndex, onClick = { categoryIndex = i; subCategory = "" })
                    Text(category)
                }
            }
            val subs = subCategories.filter { it.parent == categories.getOrNull(categoryIndex) }.map { it.name }
            if (subs.isNotEmpty()) {
                Text("Sub-category", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = subCategory.isEmpty(), onClick = { subCategory = "" }, label = { Text("None") })
                    subs.forEach { option ->
                        FilterChip(
                            selected = subCategory == option,
                            onClick = { subCategory = if (subCategory == option) "" else option },
                            label = { Text(option) },
                        )
                    }
                }
            }
        }
        AppCard {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AppCard {
            Text("Account", fontWeight = FontWeight.SemiBold)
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
        AppCard {
            Text(if (kind == "TRANSFER") "Send to" else "Wealth item (optional)", fontWeight = FontWeight.SemiBold)
            if (kind == "TRANSFER") {
                accounts.forEach { account ->
                    val id = "ACCOUNT:${account.account.id}"
                    if (account != accounts.getOrNull(accountIndex)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { destId = id },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = destId == id, onClick = { destId = id })
                            Text(account.account.name)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { destId = "" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = destId.isEmpty(), onClick = { destId = "" })
                    Text("No, keep it in the account")
                }
            }
            wealthTargetsFor(kind, wealthTargets).forEach { target ->
                val id = "WEALTH:${target.ref}"
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { destId = id },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = destId == id, onClick = { destId = id })
                    Text(target.label)
                }
            }
            if (kind != "TRANSFER" && wealthTargetsFor(kind, wealthTargets).isEmpty()) {
                MutedText("PF accounts and businesses appear here once you add them.")
            }
        }
        AppCard {
            Text("Frequency", fontWeight = FontWeight.SemiBold)
            frequencies.forEachIndexed { i, frequency ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { frequencyIndex = i },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = i == frequencyIndex, onClick = { frequencyIndex = i })
                    Text(frequency.label)
                }
            }
            DateField(
                label = "First date",
                value = startDate,
                onChange = { startDate = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = hasEnd, onCheckedChange = { hasEnd = it })
                Text("Set an end date")
            }
            if (hasEnd) {
                DateField(
                    label = "Ends on",
                    value = endDate,
                    onChange = { endDate = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val account = accounts.getOrNull(accountIndex)
                val destAccountId = destId.removePrefix("ACCOUNT:").takeIf { destId.startsWith("ACCOUNT:") }
                error = when {
                    name.isBlank() -> "Enter a name."
                    parseRupees(amountText) <= 0L -> "Enter the amount."
                    account == null -> "Add an account first."
                    kind == "TRANSFER" && destAccountId == null && destWealth == null -> "Choose where the money goes."
                    destAccountId != null && destAccountId == account.account.id -> "Choose a different account to send to."
                    account.account.currency != "INR" -> "Recurring entries work in INR accounts only."
                    hasEnd && endDate < startDate -> "The end date is before the first date."
                    else -> null
                }
                if (error == null && account != null) {
                    onSave(
                        RecurringDraft(
                            kind = kind,
                            name = name,
                            category = if (!usesCategory) "" else categories[categoryIndex].let {
                                if (subCategory.isBlank()) it else it + SUB_CATEGORY_SEPARATOR + subCategory
                            },
                            accountId = account.account.id,
                            toAccountId = destAccountId,
                            wealthRef = destWealth?.ref,
                            wealthLabel = destWealth?.label,
                            amountText = amountText,
                            frequency = frequencies[frequencyIndex],
                            startDate = startDate,
                            endDate = if (hasEnd) endDate else null,
                            notes = notes.trim(),
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save") }
    }
}
