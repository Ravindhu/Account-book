package com.example.ledgerapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.AccountWithBalance
import java.time.LocalDate

@Composable
fun AddPickScreen(onPick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Add entry", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        ActionTile("Money out", "Groceries, dining, fuel and more") { onPick("EXPENSE") }
        ActionTile("Money in", "Salary, bonus, refund and more") { onPick("INCOME") }
        MutedText("Every entry can carry notes. Pick a category, then fill its fields.")
    }
}

@Composable
fun CategoryPickScreen(kind: String, onPick: (String) -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(if (kind == "INCOME") "Money in category" else "Money out category", onBack)
        LinkList(categoriesFor(kind).map { category -> category to { onPick(category) } })
    }
}

@Composable
fun CategoryFormScreen(
    kind: String,
    category: String,
    accounts: List<AccountWithBalance>,
    subCategories: List<String> = emptyList(),
    onBack: () -> Unit,
    onSave: (accountId: String, amountText: String, date: LocalDate, description: String, fxRate: String?, storedCategory: String) -> Unit,
) {
    val fields = remember(kind, category) { fieldsFor(kind, category) }
    val values = remember(kind, category) { mutableStateListOf<String>().apply { fields.forEach { add("") } } }
    var notes by remember(kind, category) { mutableStateOf("") }
    var accountIndex by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val amountIndex = fields.indexOfFirst { it.kind == FieldKind.AMOUNT }
    val dateIndex = fields.indexOfFirst { it.kind == FieldKind.DATE }
    val isIncome = kind == "INCOME"
    val accent = if (isIncome) IncomeGreen else ExpenseRed
    var rateText by remember { mutableStateOf("") }
    var subCategory by remember(kind, category) { mutableStateOf("") }
    val storedCategory = if (subCategory.isBlank()) category else category + SUB_CATEGORY_SEPARATOR + subCategory
    val selectedCurrency = accounts.getOrNull(accountIndex)?.account?.currency ?: "INR"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(category, onBack)
        MutedText(if (isIncome) "Money in" else "Money out")
        if (subCategories.isNotEmpty()) {
            AppCard {
                Text("Sub-category", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = subCategory.isEmpty(), onClick = { subCategory = "" }, label = { Text("None") })
                    subCategories.forEach { option ->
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
            fields.forEachIndexed { i, field ->
                when (field.kind) {
                    FieldKind.AMOUNT -> OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(amountLabel(field.label, selectedCurrency)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.DATE -> DateField(
                        label = field.label,
                        value = LocalDate.parse(values[i].ifBlank { today.toString() }),
                        onChange = { values[i] = it.toString() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.TEXT -> OutlinedTextField(
                        value = values[i],
                        onValueChange = { values[i] = it },
                        label = { Text(field.label) },
                        placeholder = { Text(field.hint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FieldKind.CHOICE -> {
                        MutedText(field.label)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            field.options.forEach { option ->
                                FilterChip(
                                    selected = values[i] == option,
                                    onClick = { values[i] = if (values[i] == option) "" else option },
                                    label = { Text(option) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Anything to remember about this entry") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (selectedCurrency != "INR") {
            AppCard {
                MutedText("This account is in $selectedCurrency. Enter the amount in $selectedCurrency.")
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; error = null },
                    label = { Text("$selectedCurrency to INR rate for this entry") },
                    placeholder = { Text("e.g. 83.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val account = accounts.getOrNull(accountIndex)
                val amountText = if (amountIndex >= 0) values[amountIndex].trim() else ""
                val amountValue = amountText.replace(",", "").toBigDecimalOrNull()
                val date = if (dateIndex >= 0) {
                    runCatching { LocalDate.parse(values[dateIndex].ifBlank { today.toString() }) }
                        .getOrDefault(today)
                } else {
                    today
                }
                error = when {
                    account == null -> "Choose an account."
                    amountValue == null || amountValue.signum() <= 0 -> "Enter an amount greater than zero."
                    selectedCurrency != "INR" && rateText.trim().toBigDecimalOrNull()?.signum() != 1 ->
                        "Enter the $selectedCurrency to INR rate."
                    else -> null
                }
                if (error == null && account != null) {
                    onSave(
                        account.account.id,
                        amountText.replace(",", ""),
                        date,
                        buildDescription(storedCategory, fields, values.toList(), notes),
                        if (selectedCurrency != "INR") rateText.trim() else null,
                        storedCategory,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent),
        ) {
            Text("Save entry")
        }
    }
}

/** "Amount (₹)" becomes "Amount (USD)" when the entry is in a foreign-currency account. */
private fun amountLabel(label: String, currency: String): String =
    if (currency == "INR") label else label.replace("₹", currency)
