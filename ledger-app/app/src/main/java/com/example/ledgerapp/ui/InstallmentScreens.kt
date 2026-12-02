package com.example.ledgerapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.data.InstallmentEntity
import com.example.ledgerapp.installments.installmentRows

@Composable
fun InstallmentsScreen(
    plans: List<InstallmentEntity>,
    onAdd: () -> Unit,
    onPay: (InstallmentEntity) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val rows = installmentRows(plans)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Instalment plans (EMI)", onBack)
        AppCard {
            MutedText("Still to pay across all plans")
            Text(
                formatInr(rows.sumOf { it.remainingMinor }),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (rows.isEmpty()) {
            AppCard { MutedText("No instalment plans yet. Add an EMI or a purchase paid in instalments.") }
        }
        rows.forEach { row ->
            val plan = plans.first { it.id == row.id }
            AppCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.name, fontWeight = FontWeight.SemiBold)
                        MutedText("${row.category} · ${formatInr(row.installmentMinor)} each")
                    }
                    Text("${row.paidCount} of ${row.totalCount}", fontWeight = FontWeight.SemiBold)
                }
                LinearProgressIndicator(
                    progress = { if (row.totalCount == 0) 0f else row.paidCount.toFloat() / row.totalCount },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (row.completed) {
                    MutedText("All instalments paid.")
                } else {
                    MutedText("Next due ${row.nextDue}. ${formatInr(row.remainingMinor)} left to pay.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!row.completed) {
                        Button(onClick = { onPay(plan) }, modifier = Modifier.weight(1f)) { Text("Pay next instalment") }
                    }
                    OutlinedButton(onClick = { onDelete(row.id) }, modifier = Modifier.weight(1f)) { Text("Delete plan") }
                }
                MutedText("Deleting a plan keeps the instalments already posted in your entries.")
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ New instalment plan") }
    }
}

@Composable
fun InstallmentFormScreen(
    accountNames: List<String>,
    categoryNames: List<String>,
    onBack: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val fields = listOf(
        AssetField("name", FormField(FieldKind.TEXT, "What was bought", "e.g. Phone on EMI")),
        AssetField("category", FormField(FieldKind.CHOICE, "Category", options = categoryNames)),
        AssetField("account", FormField(FieldKind.CHOICE, "Pay from (INR account)", options = accountNames)),
        AssetField("amount", FormField(FieldKind.AMOUNT, "Amount per instalment (₹)")),
        AssetField("count", FormField(FieldKind.TEXT, "Number of instalments", "e.g. 12")),
        AssetField("start", FormField(FieldKind.DATE, "First instalment date")),
    )
    SimpleForm(
        title = "New instalment plan",
        fields = fields,
        onBack = onBack,
        validate = { v ->
            when {
                v["name"].orEmpty().isBlank() -> "Enter what was bought."
                v["category"].isNullOrBlank() -> "Choose a category."
                v["account"].isNullOrBlank() -> "Choose the account."
                parseRupees(v["amount"]) <= 0L -> "Enter the amount per instalment."
                (v["count"]?.trim()?.toIntOrNull() ?: 0) < 1 -> "Enter the number of instalments."
                else -> null
            }
        },
        onSave = onSave,
    )
}
