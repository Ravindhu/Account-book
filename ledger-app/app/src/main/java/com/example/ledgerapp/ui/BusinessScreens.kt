package com.example.ledgerapp.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.business.BusinessSummary
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.BusinessEntity
import com.example.ledgerapp.data.BusinessTransferEntity
import com.example.ledgerapp.data.BusinessValuationEntity
import com.example.ledgerapp.networth.NetWorthModules

private val TRANSFER_FIELDS = listOf(
    AssetField("to", FormField(FieldKind.TEXT, "Sent to", "e.g. Supplier or account name")),
    AssetField("amount", FormField(FieldKind.AMOUNT, "Amount (₹)")),
    AssetField("date", FormField(FieldKind.DATE, "Transfer date")),
)

private val VALUATION_FIELDS = listOf(
    AssetField("amount", FormField(FieldKind.AMOUNT, "New value (₹)")),
    AssetField("date", FormField(FieldKind.DATE, "Valuation date")),
    AssetField("source", FormField(FieldKind.TEXT, "Source", "e.g. CA estimate, registrar rate")),
)

private val BUSINESS_NAME_FIELDS = listOf(
    AssetField("name", FormField(FieldKind.TEXT, "Business name", "e.g. Service business")),
)

@Composable
fun BusinessListScreen(
    businesses: List<BusinessEntity>,
    summaries: Map<String, BusinessSummary>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val total = businesses.sumOf { summaries[it.id]?.valueMinor ?: 0L }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Businesses", onBack)
        AppCard {
            MutedText("Net total, all businesses")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Each business is at cost until a valuation is entered.")
        }
        if (businesses.isEmpty()) AppCard { MutedText("No businesses yet. Add one to start recording transfers.") }
        businesses.forEach { business ->
            val summary = summaries[business.id]
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(business.id) }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(business.name, fontWeight = FontWeight.SemiBold)
                        MutedText(
                            summary?.latestValuation?.let { "Valued ${it.valuationDate}" } ?: "At cost",
                        )
                    }
                    Text(formatInr(summary?.valueMinor ?: 0L), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ New business") }
    }
}

@Composable
fun BusinessNameScreen(onBack: () -> Unit, onSave: (String) -> Unit) {
    SimpleForm(
        title = "New business",
        fields = BUSINESS_NAME_FIELDS,
        onBack = onBack,
        validate = { v -> if (v["name"].orEmpty().isBlank()) "Enter the business name." else null },
        onSave = { v -> onSave(v["name"].orEmpty()) },
    )
}

@Composable
fun BusinessScreen(
    name: String,
    summary: BusinessSummary,
    transfers: List<BusinessTransferEntity>,
    valuations: List<BusinessValuationEntity>,
    onAddTransfer: () -> Unit,
    onAddValuation: () -> Unit,
    accounts: List<AccountWithBalance>,
    onLinkTransfer: (BusinessTransferEntity, String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(name, onBack)
        AppCard {
            MutedText("Net total, this business")
            Text(formatInr(summary.valueMinor), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText(if (summary.latestValuation == null) "At cost until a valuation is entered" else "Latest valuation")
        }
        AppCard {
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Money sent to business")
                Text(formatInr(summary.costMinor))
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Latest valuation")
                Text(summary.latestValuation?.let { formatInr(it.amountMinor) } ?: "None")
            }
        }
        Text("Transfers", fontWeight = FontWeight.SemiBold)
        AppCard {
            if (transfers.isEmpty()) MutedText("No transfers recorded.")
            transfers.forEach { t ->
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.toName, fontWeight = FontWeight.SemiBold)
                        MutedText(t.transferDate)
                    }
                    Text(formatInr(t.amountMinor))
                }
            }
        }
        transfers.filter { it.paidFromAccountId == null }.forEach { t ->
            Text("${t.toName} · ${t.transferDate}", fontWeight = FontWeight.SemiBold)
            PaidFromSection(
                cost = t.amountMinor,
                paidFromName = null,
                accounts = accounts,
                onLink = { accountId -> onLinkTransfer(t, accountId) },
            )
        }
        if (valuations.isNotEmpty()) {
            Text("Valuations", fontWeight = FontWeight.SemiBold)
            AppCard {
                valuations.forEach { v ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.source.ifBlank { "Valuation" }, fontWeight = FontWeight.SemiBold)
                            MutedText(v.valuationDate)
                        }
                        Text(formatInr(v.amountMinor))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onAddValuation, modifier = Modifier.weight(1f)) { Text("+ Add valuation") }
            Button(onClick = onAddTransfer, modifier = Modifier.weight(1f)) { Text("+ Transfer") }
        }
    }
}

@Composable
fun TransferFormScreen(
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    SimpleForm(
        title = "Transfer to business",
        fields = TRANSFER_FIELDS,
        onBack = onBack,
        validate = { v ->
            when {
                v["accountId"].isNullOrBlank() -> "Choose the account the money leaves."
                v["to"].orEmpty().isBlank() -> "Enter where the money went."
                parseRupees(v["amount"]) <= 0L -> "Enter the amount."
                else -> null
            }
        },
        onSave = onSave,
        accounts = accounts,
        note = "Record the money once, here. Do not also record it as an expense, and do not add the business to Assets.",
    )
}

@Composable
fun ValuationFormScreen(onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "Business valuation",
        fields = VALUATION_FIELDS,
        onBack = onBack,
        validate = { v -> if (parseRupees(v["amount"]) <= 0L) "Enter the new value." else null },
        onSave = onSave,
    )
}
