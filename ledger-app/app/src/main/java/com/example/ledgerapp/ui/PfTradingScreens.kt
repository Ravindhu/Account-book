package com.example.ledgerapp.ui

import com.example.ledgerapp.networth.NetWorthModules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.data.PfEntity
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.SymbolPriceEntity
import com.example.ledgerapp.data.TradeEntity
import com.example.ledgerapp.trading.Holding
import com.example.ledgerapp.trading.holdingsOf

private val PF_FIELDS = listOf(
    AssetField("kind", FormField(FieldKind.CHOICE, "Account", options = listOf("PPF", "EPF", "VPF"))),
    AssetField("balance", FormField(FieldKind.AMOUNT, "Current balance (₹)")),
    AssetField("maturity", FormField(FieldKind.DATE, "Maturity date (leave blank for EPF or VPF)")),
)

private val TRADE_FIELDS = listOf(
    AssetField("symbol", FormField(FieldKind.TEXT, "Symbol", "e.g. Stock A")),
    AssetField("side", FormField(FieldKind.CHOICE, "Side", options = listOf("Buy", "Sell"))),
    AssetField("kind", FormField(FieldKind.CHOICE, "Trade kind", options = listOf("Delivery", "Intraday", "F&O"))),
    AssetField("quantity", FormField(FieldKind.TEXT, "Quantity", "e.g. 10")),
    AssetField("price", FormField(FieldKind.AMOUNT, "Price per unit (₹)")),
    AssetField("date", FormField(FieldKind.DATE, "Trade date")),
    AssetField("charges", FormField(FieldKind.AMOUNT, "Brokerage, STT, GST and other charges (₹)")),
)

@Composable
fun PfScreen(
    accounts: List<PfEntity>,
    cashAccounts: List<AccountWithBalance>,
    onAdd: () -> Unit,
    onAdjust: (id: String, amountText: String, withdraw: Boolean, accountId: String?) -> Unit,
    onBack: () -> Unit,
) {
    val total = accounts.sumOf { it.balanceMinor }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("PF (EPF, PPF, VPF)", onBack)
        NetWorthToggle(NetWorthModules.PF, "PF in net worth")
        AppCard {
            MutedText("Net total, PF accounts")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Balance = contributions + interest − withdrawals")
        }
        accounts.forEach { account -> PfCard(account, cashAccounts, onAdjust) }
        if (accounts.isEmpty()) MutedText("No PF accounts yet.")
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Add PF account") }
    }
}

@Composable
private fun PfCard(
    account: PfEntity,
    cashAccounts: List<AccountWithBalance>,
    onAdjust: (String, String, Boolean, String?) -> Unit,
) {
    var amount by remember(account.id) { mutableStateOf("") }
    val liquidAccounts = cashAccounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }
    var paidAccountId by remember(account.id) { mutableStateOf(liquidAccounts.firstOrNull()?.account?.id ?: "") }
    AppCard {
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(account.kind, fontWeight = FontWeight.SemiBold)
                MutedText(
                    if (account.maturity.isBlank()) "Balance from contributions and interest"
                    else "Maturity ${account.maturity}",
                )
            }
            Text(formatInr(account.balanceMinor), fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        MutedText("Money moves to or from this account:")
        AccountChoice(liquidAccounts, paidAccountId) { paidAccountId = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onAdjust(account.id, amount, false, paidAccountId); amount = "" }, modifier = Modifier.weight(1f)) { Text("Add") }
            OutlinedButton(onClick = { onAdjust(account.id, amount, true, paidAccountId); amount = "" }, modifier = Modifier.weight(1f)) { Text("Withdraw") }
        }
    }
}

@Composable
fun PfFormScreen(onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "Add PF account",
        fields = PF_FIELDS,
        onBack = onBack,
        validate = { v -> if (v["kind"].isNullOrBlank()) "Choose the account type." else null },
        onSave = onSave,
    )
}

@Composable
fun TradingScreen(
    holdings: List<Holding>,
    trades: List<TradeEntity>,
    onSetPrice: (symbol: String, priceText: String) -> Unit,
    onRecordTrade: () -> Unit,
    onBack: () -> Unit,
) {
    val valued = holdings.filter { it.valueMinor != null }
    val valueTotal = valued.sumOf { it.valueMinor ?: 0L }
    val costTotal = valued.sumOf { it.costMinor }
    val realisedTotal = holdings.sumOf { it.realisedMinor }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Trading", onBack)
        NetWorthToggle(NetWorthModules.TRADING, "Demat and trading in net worth")
        AppCard {
            MutedText("Net total, trading (holdings with a price)")
            Text(formatInr(valueTotal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Cost ${formatInr(costTotal)} · Unrealised ${formatInr(valueTotal - costTotal)}")
            MutedText("Realised so far ${formatInr(realisedTotal)}")
        }
        holdings.forEach { h -> HoldingCard(h, onSetPrice) }
        if (holdings.isEmpty()) MutedText("No holdings yet. Record a trade to start.")

        Text("Trades", fontWeight = FontWeight.SemiBold)
        AppCard {
            if (trades.isEmpty()) MutedText("No trades recorded.")
            trades.forEach { t ->
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${t.side.lowercase().replaceFirstChar { it.uppercase() }} ${t.symbol}", fontWeight = FontWeight.SemiBold)
                        MutedText("${t.kind} · ${t.tradeDate} · ${t.quantity} @ ${formatInr(t.priceMinor)}")
                    }
                    Text(formatInr(Math.round(t.quantity * t.priceMinor)))
                }
            }
        }
        Button(onClick = onRecordTrade, modifier = Modifier.fillMaxWidth()) { Text("+ Record trade") }
    }
}

@Composable
private fun HoldingCard(h: Holding, onSetPrice: (String, String) -> Unit) {
    var priceText by remember(h.symbol) { mutableStateOf("") }
    AppCard {
        Row(horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(h.symbol, fontWeight = FontWeight.SemiBold)
                MutedText("${h.quantity} shares · cost ${formatInr(h.costMinor)}")
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(h.valueMinor?.let { formatInr(it) } ?: "Enter price", fontWeight = FontWeight.SemiBold)
                h.unrealisedMinor?.let { MutedText("Unrealised ${formatInr(it)}") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Price now (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { onSetPrice(h.symbol, priceText) }) { Text("Save") }
        }
    }
}

@Composable
fun TradeFormScreen(accountNames: List<String>, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    SimpleForm(
        title = "Record trade",
        fields = TRADE_FIELDS + AssetField("account", FormField(FieldKind.CHOICE, "Cash account (INR)", options = accountNames)),
        onBack = onBack,
        validate = { v ->
            val qty = v["quantity"]?.toDoubleOrNull() ?: 0.0
            when {
                accountNames.isEmpty() -> "Add an INR account first."
                v["account"].isNullOrBlank() -> "Choose the cash account this trade settles in."
                v["symbol"].orEmpty().isBlank() -> "Enter the symbol."
                v["side"].isNullOrBlank() -> "Choose Buy or Sell."
                v["kind"].isNullOrBlank() -> "Choose the trade kind."
                qty <= 0.0 -> "Enter the quantity."
                parseRupees(v["price"]) <= 0L -> "Enter the price."
                else -> null
            }
        },
        onSave = onSave,
    )
}
