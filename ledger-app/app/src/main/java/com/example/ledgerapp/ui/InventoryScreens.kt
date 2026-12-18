package com.example.ledgerapp.ui

import com.example.ledgerapp.networth.NetWorthModules

import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.assets.encodeAssetFields
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.data.PledgePaymentEntity
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.inventory.InventoryKind
import com.example.ledgerapp.inventory.calcInventory
import com.example.ledgerapp.inventory.calcPledge
import com.example.ledgerapp.assets.parseRupees
import java.time.LocalDate

@Composable
fun InventoryScreen(
    items: List<InventoryEntity>,
    pledges: List<PledgeEntity>,
    onOpen: (String) -> Unit,
    onAdd: (InventoryKind) -> Unit,
    onPledges: () -> Unit,
    onBack: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val rows = items.map { calcInventory(it, today) }
    val total = rows.sumOf { it.value ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Inventory and real estate", onBack)
        AppCard {
            MutedText("Total value")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Gold, silver, land and house. Stale values are marked.")
        }
        rows.forEach { row ->
            AppCard(modifier = Modifier.clickable { onOpen(row.id) }) {
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.name, fontWeight = FontWeight.SemiBold)
                        MutedText("${row.kindLabel} · ${row.detail}")
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        Text(row.value?.let { formatInr(it) } ?: "Not valued", fontWeight = FontWeight.SemiBold)
                        MutedText(if (row.stale) "stale" else "current")
                    }
                }
                val pledged = pledges.any { it.itemId == row.id }
                MutedText(listOfNotNull(if (pledged) "pledged" else null, row.location.ifBlank { null }).joinToString(" · "))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { onAdd(InventoryKind.GOLD) }, modifier = Modifier.weight(1f)) { Text("+ Gold / silver") }
            Button(onClick = { onAdd(InventoryKind.LAND) }, modifier = Modifier.weight(1f)) { Text("+ Land / house") }
        }
        LinkList(listOf("Pledges" to onPledges))
    }
}

@Composable
fun InventoryFormScreen(
    kind: InventoryKind,
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
    onSave: (name: String, values: Map<String, String>, paidFromAccountId: String?) -> Unit,
) {
    val values = remember(kind) { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<String?>(null) }
    var paidFromId by remember(kind) { mutableStateOf("") }
    val cost = calcInventory(
        InventoryEntity(id = "", kind = kind.name, name = "", fieldsJson = encodeAssetFields(values.toMap()), createdAt = 0L),
    ).cost
    val liquidAccounts = accounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("New ${kind.label.lowercase()}", onBack)
        AppCard {
            Text("Record each purchase once")
            MutedText("If you paid from an account, choose it below. That takes the cost out of the account. Do not also record the same money as an expense.")
            MutedText("If you bought this with a loan, record the loan under Pledges instead.")
        }
        AppCard {
            kind.fields.forEach { asset ->
                AssetFieldInput(asset.field, values[asset.key].orEmpty()) {
                    values[asset.key] = it
                    error = null
                }
                Spacer(Modifier.height(10.dp))
            }
            if (kind == InventoryKind.GOLD) {
                MutedText("Value = weight × purity × today's rate per gram you enter.")
            } else {
                MutedText("Real estate never gets an automatic value. You enter one.")
            }
        }
        if (cost > 0L) {
            AppCard {
                MutedText("Paid from. The money leaves this account when the item is added.")
                AccountChoice(liquidAccounts, paidFromId) {
                    paidFromId = it
                    error = null
                }
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val name = values["name"].orEmpty().trim()
                if (name.isEmpty()) {
                    error = "Enter a name."
                    return@Button
                }
                if (cost > 0L && paidFromId.isBlank()) {
                    error = "Choose the account this was paid from."
                    return@Button
                }
                onSave(name, values.toMap(), paidFromId.takeIf { cost > 0L })
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Teal),
        ) {
            Text("Save")
        }
    }
}

@Composable
fun InventoryDetailScreen(
    item: InventoryEntity,
    pledges: List<PledgeEntity>,
    pledgePayments: List<PledgePaymentEntity>,
    accounts: List<AccountWithBalance> = emptyList(),
    onLinkPaidFrom: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val row = calcInventory(item)
    val itemPledges = pledges.filter { it.itemId == item.id }
    val change = row.value?.let { it - row.cost }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(row.name, onBack)
        if (row.cost > 0L) {
            PaidFromSection(
                cost = row.cost,
                paidFromName = accounts.firstOrNull { it.account.id == item.paidFromAccountId }?.account?.name,
                accounts = accounts,
                onLink = onLinkPaidFrom,
            )
        }
        AppCard {
            MutedText("${row.kindLabel} · ${row.detail}")
            Text(row.value?.let { formatInr(it) } ?: "Not valued", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText(if (row.stale) "Value is stale. Update it." else "Value is current.")
        }
        AppCard {
            Text("Workings", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.SpaceBetween) { Text("Cost (incl. charges)"); Text(formatInr(row.cost)) }
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Value now")
                Text(row.value?.let { formatInr(it) } ?: "Not valued")
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Unrealised change")
                Text(
                    change?.let { formatInr(it) } ?: "Not valued",
                    color = if ((change ?: 0L) >= 0L) IncomeGreen else ExpenseRed,
                )
            }
            if (row.location.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween) { Text("Kept at"); Text(row.location) }
            }
        }
        if (itemPledges.isNotEmpty()) {
            AppCard {
                Text("Pledged", fontWeight = FontWeight.SemiBold)
                itemPledges.forEach { pledge ->
                    val p = calcPledge(pledge, listOf(row), pledgePayments)
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.lender)
                        Text(formatInr(p.principal))
                    }
                }
            }
        }
    }
}

@Composable
fun PledgesScreen(
    items: List<InventoryEntity>,
    pledges: List<PledgeEntity>,
    pledgePayments: List<PledgePaymentEntity>,
    accounts: List<AccountWithBalance>,
    onNew: () -> Unit,
    onRelease: (PledgeEntity) -> Unit,
    onLinkPaidFrom: (PledgeEntity, String) -> Unit,
    onBack: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val itemRows = items.map { calcInventory(it, today) }
    val rows = pledges.map { it to calcPledge(it, itemRows, pledgePayments) }
    val active = pledges.filterNot { isReleased(it) }
    val loanTotal = rows.filterNot { isReleased(it.first) }.sumOf { it.second.principal }
    val pledgedValue = itemRows.filter { r -> active.any { it.itemId == r.id } }.sumOf { it.value ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Pledges", onBack)
        AppCard {
            MutedText("Net total, pledge loans")
            Text(formatInr(loanTotal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Items pledged: ${formatInr(pledgedValue)}")
        }
        rows.forEach { (pledge, p) ->
            val released = isReleased(pledge)
            val payments = pledgePayments.filter { it.pledgeId == pledge.id }
            AppCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.lender, fontWeight = FontWeight.SemiBold)
                        MutedText(p.itemName)
                    }
                    Text(formatInr(p.principal), fontWeight = FontWeight.SemiBold)
                }
                MutedText("Original loan ${formatInr(parseRupees(decodeAssetFields(pledge.fieldsJson)["loan"]))}")
                payments.forEach { pay ->
                    MutedText(
                        "Paid ${pay.date}: principal ${formatInr(pay.principalPartMinor)}, " +
                            "interest ${formatInr(pay.interestPartMinor)}, penalty ${formatInr(pay.penaltyPartMinor)}",
                    )
                }
                if (released) {
                    MutedText("Released ${releaseDate(pledge).ifBlank { "date not set" }}")
                    MutedText(
                        "Interest and appraiser charges: ${formatInr(releaseCost(pledge))}",
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.SpaceBetween) {
                        MutedText("Due ${p.due.ifBlank { "not set" }}")
                        Text(
                            p.ltv?.let { "LTV ${"%.1f".format(it)}%" } ?: "No item value",
                            color = if ((p.ltv ?: 0.0) > AppSettings.ltvWarning.toDouble()) ExpenseRed else IncomeGreen,
                        )
                    }
                    OutlinedButton(onClick = { onRelease(pledge) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Release pledge")
                    }
                }
            }
        }
        rows.filter { (pledge, _) -> pledge.paidFromAccountId == null && !isReleased(pledge) }.forEach { (pledge, p) ->
            Text("Loan from ${p.lender}", fontWeight = FontWeight.SemiBold)
            PaidFromSection(
                cost = parseRupees(decodeAssetFields(pledge.fieldsJson)["loan"]),
                paidFromName = null,
                accounts = accounts,
                onLink = { accountId -> onLinkPaidFrom(pledge, accountId) },
                incoming = true,
            )
        }
        Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("+ New pledge") }
    }
}

@Composable
fun PledgeFormScreen(
    items: List<InventoryEntity>,
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
    onSave: (lender: String, values: Map<String, String>) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val itemRows = remember(items) { items.map { calcInventory(it, today) } }
    val values = remember { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedItem = itemRows.firstOrNull { it.id == values["item"] }
    val loan = parseRupees(values["loan"])
    val ltv = selectedItem?.value?.takeIf { it > 0 }?.let { loan * 100.0 / it }
    val liquidAccounts = accounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("New pledge", onBack)
        AppCard {
            Text("Record the loan once")
            MutedText("The loan goes into the account you choose here. Do not also record it as income, or as money borrowed in Borrowers.")
        }
        AppCard {
            Text("Item pledged", fontWeight = FontWeight.SemiBold)
            if (itemRows.isEmpty()) MutedText("Add gold, silver, land or a house first.")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemRows.forEach { row ->
                    FilterChip(
                        selected = values["item"] == row.id,
                        onClick = { values["item"] = row.id; error = null },
                        label = { Text(row.name) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.height(10.dp))
            AssetFieldInput(FormField(FieldKind.TEXT, "Lender name", "e.g. a bank or finance company"), values["lender"].orEmpty()) {
                values["lender"] = it
                error = null
            }
            Spacer(Modifier.height(10.dp))
            AssetFieldInput(FormField(FieldKind.AMOUNT, "Loan amount (₹)"), values["loan"].orEmpty()) {
                values["loan"] = it
                error = null
            }
            Spacer(Modifier.height(10.dp))
            AssetFieldInput(FormField(FieldKind.TEXT, "Interest rate (% a year)", "e.g. 18"), values["rate"].orEmpty()) {
                values["rate"] = it
            }
            Spacer(Modifier.height(10.dp))
            Text("Loan money goes into", fontWeight = FontWeight.SemiBold)
            if (liquidAccounts.isEmpty()) MutedText("Add a bank or cash account first.")
            AccountChoice(accounts = liquidAccounts, selectedId = values["accountId"].orEmpty()) {
                values["accountId"] = it
                error = null
            }
            Spacer(Modifier.height(10.dp))
            AssetFieldInput(FormField(FieldKind.DATE, "Start date"), values["start"].orEmpty()) { values["start"] = it }
            Spacer(Modifier.height(10.dp))
            AssetFieldInput(FormField(FieldKind.DATE, "Due date"), values["due"].orEmpty()) { values["due"] = it }
            if (ltv != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Loan is ${"%.1f".format(ltv)}% of the item's value.",
                    color = if (ltv > AppSettings.ltvWarning.toDouble()) ExpenseRed else IncomeGreen,
                )
                if (ltv > AppSettings.ltvWarning.toDouble()) MutedText("Above 75%: most lenders will not lend this much.")
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        Button(
            onClick = {
                val lender = values["lender"].orEmpty().trim()
                error = when {
                    values["item"].isNullOrBlank() -> "Choose the item pledged."
                    lender.isEmpty() -> "Enter the lender."
                    values["accountId"].isNullOrBlank() -> "Choose the account the loan money goes into."
                    loan <= 0L -> "Enter the loan amount."
                    else -> null
                }
                if (error == null) onSave(lender, values.toMap())
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Teal),
        ) {
            Text("Save pledge")
        }
    }
}
