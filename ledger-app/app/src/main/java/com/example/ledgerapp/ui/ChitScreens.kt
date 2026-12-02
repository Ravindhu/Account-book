package com.example.ledgerapp.ui

import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.chits.RetKind
import com.example.ledgerapp.chits.analyseChit
import com.example.ledgerapp.chits.assumedPrize
import com.example.ledgerapp.chits.bidOf
import com.example.ledgerapp.chits.commOf
import com.example.ledgerapp.chits.paidTotalOf
import com.example.ledgerapp.chits.everyOf
import com.example.ledgerapp.chits.everyOf
import com.example.ledgerapp.chits.nextInstalmentDate
import com.example.ledgerapp.chits.pctText
import com.example.ledgerapp.chits.poolOf
import com.example.ledgerapp.data.ChitEntity

private val GREEN = Color(0xFF16A34A)
private val BLUE = Color(0xFF2563EB)

private fun periodText(c: ChitEntity): String =
    if (everyOf(c) == 1) "every month" else "every ${everyOf(c)} months"

@Composable
fun ChitsScreen(
    chits: List<ChitEntity>,
    /** Amounts recorded per instalment, keyed by chit id then installment number. */
    instalments: Map<String, Map<Int, Long>>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val net = chits.sumOf { paidTotalOf(it, instalments[it.id].orEmpty()) - it.prize }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Chit funds", onBack)
        AppCard {
            MutedText("Net total, chit funds (paid minus prize)")
            Text(formatInr(net), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = if (net > 0) ExpenseRed else IncomeGreen)
            MutedText("Tap a chit for the monthly table and return")
        }
        chits.forEach { c ->
            AppCard(modifier = Modifier.clickable { onOpen(c.id) }) {
                Text(c.name, fontWeight = FontWeight.SemiBold)
                MutedText("${formatInr(c.monthly)} ${periodText(c)} · ${c.paid} of ${c.total} paid")
                LinearProgressIndicator(
                    progress = { if (c.total > 0) c.paid.toFloat() / c.total else 0f },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                )
                MutedText("Net ${formatInr(paidTotalOf(c, instalments[c.id].orEmpty()) - c.prize)}${if (c.prize > 0) " · prize won" else ""}")
            }
        }
        if (chits.isEmpty()) MutedText("No chits yet.")
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Start a chit") }
    }
}

/** Form for a new chit, or for editing [initial]. Prize and bid are kept when editing; see the prize form. */
@Composable
fun ChitFormScreen(initial: ChitEntity? = null, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    val fields = listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Group name", "e.g. Chit group D")),
        AssetField("monthly", FormField(FieldKind.AMOUNT, "Monthly installment (₹)")),
        AssetField("every", FormField(FieldKind.CHOICE, "Installment period", options = listOf("Every 1 month", "Every 2 months", "Every 3 months", "Every 4 months", "Every 6 months"))),
        AssetField("total", FormField(FieldKind.TEXT, "Total installments", "e.g. 25")),
        AssetField("paid", FormField(FieldKind.TEXT, "Installments paid so far", "e.g. 10")),
        AssetField("minBid", FormField(FieldKind.TEXT, "Minimum bid (%)", "e.g. 1")),
        AssetField("commPct", FormField(FieldKind.TEXT, "Foreman commission (%)", "Only if you run the chit")),
        AssetField("assumedBid", FormField(FieldKind.TEXT, "Assumed bid for what-if (%)", "Blank uses 30")),
        AssetField("organiser", FormField(FieldKind.TEXT, "Organiser (foreman) name", "e.g. Ravi")),
        AssetField("startDate", FormField(FieldKind.DATE, "First instalment date")),
    )
    val start = initial?.let { c ->
        mapOf(
            "name" to c.name,
            "monthly" to java.math.BigDecimal.valueOf(c.monthly, 2).toPlainString(),
            "every" to "Every ${everyOf(c)} ${if (everyOf(c) == 1) "month" else "months"}",
            "total" to c.total.toString(),
            "paid" to c.paid.toString(),
            "minBid" to c.minBid.toString(),
            "commPct" to c.commPct.toString(),
            "assumedBid" to (c.assumedBid?.toString().orEmpty()),
            "organiser" to c.organiser.orEmpty(),
            "startDate" to c.startDate.orEmpty(),
        )
    }.orEmpty()
    SimpleForm(
        title = if (initial == null) "Start a chit" else "Edit chit",
        fields = fields,
        onBack = onBack,
        initial = start,
        validate = { v ->
            val total = v["total"]?.toIntOrNull() ?: 0
            val paid = v["paid"]?.toIntOrNull() ?: 0
            when {
                v["name"].orEmpty().isBlank() -> "Enter the group name."
                parseRupees(v["monthly"]) <= 0L -> "Enter the monthly installment."
                total <= 0 -> "Enter the total installments."
                paid < 0 || paid > total -> "Installments paid must be between 0 and $total."
                else -> null
            }
        },
        onSave = onSave,
    )
}

@Composable
fun PrizeFormScreen(chit: ChitEntity, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    val fields = listOf(
        AssetField("installment", FormField(FieldKind.TEXT, "Installment number won", "1 to ${chit.total}")),
        AssetField("prize", FormField(FieldKind.AMOUNT, "Prize received (₹)")),
        AssetField("bid", FormField(FieldKind.TEXT, "Winning bid (%)", "e.g. 36")),
    )
    SimpleForm(
        title = "Record prize won",
        fields = fields,
        onBack = onBack,
        validate = { v ->
            val n = v["installment"]?.toIntOrNull() ?: 0
            when {
                n !in 1..chit.total -> "Enter an installment from 1 to ${chit.total}."
                parseRupees(v["prize"]) <= 0L -> "Enter the prize received."
                v["bid"]?.toDoubleOrNull() == null -> "Enter the winning bid."
                else -> null
            }
        },
        onSave = onSave,
    )
}

@Composable
fun ChitDetailScreen(
    chit: ChitEntity,
    /** Amounts recorded per instalment, keyed by installment number. */
    amounts: Map<Int, Long>,
    onMarkPaid: () -> Unit,
    onRecordPrize: () -> Unit,
    onEdit: () -> Unit,
    /** Sets the amount paid for an instalment, or null to go back to the monthly amount. */
    onSetInstalment: (Int, Long?) -> Unit,
    onBack: () -> Unit,
) {
    val a = analyseChit(chit, amounts)
    val pool = poolOf(chit)
    val bid = bidOf(chit)
    val disc = Math.round(pool * bid / 100.0)
    val prize = if (chit.prize > 0) chit.prize else assumedPrize(chit)
    var editing by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(chit.name, onBack)
        AppCard {
            Line("Organiser", chit.organiser ?: "Not set", MaterialTheme.colorScheme.onSurface)
            nextInstalmentDate(chit)?.let { Line("Next instalment due", it.toString(), ExpenseRed) }
        }
        AppCard {
            Text(
                "Best upcoming installment to take the prize (what-if)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(a.bestText, color = BLUE, fontWeight = FontWeight.SemiBold)
        }
        AppCard {
            MutedText("${formatInr(chit.monthly)} ${periodText(chit)} · ${chit.paid} of ${chit.total} paid")
            LinearProgressIndicator(
                progress = { if (chit.total > 0) chit.paid.toFloat() / chit.total else 0f },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
            Line("Total paid", formatInr(-paidTotalOf(chit, amounts)), ExpenseRed)
            Line("Prize received${if (chit.prize > 0) " (installment ${chit.wonMonth})" else ""}", if (chit.prize > 0) formatInr(chit.prize) else "–", IncomeGreen)
            Line("Net position so far", formatInr(a.net), if (a.net < 0) ExpenseRed else IncomeGreen)
            Line(
                "Your actual return",
                if (chit.prize > 0) "${pctText(a.wonReturn)} a year" else "Not won yet",
                if (chit.prize > 0) GREEN else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AppCard {
            Text("Auction breakdown · ${if (chit.prize > 0) "won" else "what-if, assumed bid"}", fontWeight = FontWeight.SemiBold)
            Line("Pool (${chit.total} × ${formatInr(chit.monthly)})", formatInr(pool), MaterialTheme.colorScheme.onSurfaceVariant)
            Line("Minimum bid", "${chit.minBid}%", MaterialTheme.colorScheme.onSurfaceVariant)
            Line(if (chit.prize > 0) "Winning bid" else "Assumed bid", "$bid% · ${formatInr(disc)} discount", MaterialTheme.colorScheme.onSurfaceVariant)
            Line("Foreman commission (${chit.commPct}%)", "-${formatInr(commOf(chit))}", ExpenseRed)
            Line("Prize to winner", formatInr(prize), IncomeGreen)
        }
        AppCard {
            Text("Installment table", fontWeight = FontWeight.SemiBold)
            Text(
                "Tap a paid installment to change the amount you paid. Green is your actual return. Blue is a what-if for every remaining installment, shown only while no prize is won.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TableRow(
                listOf("No.", "Month", "Paid", "Prize", "Running", "Return"),
                header = true,
                highlight = false,
            )
            a.rows.forEach { row ->
                val ret = when (row.retKind) {
                    RetKind.ACTUAL -> GREEN
                    RetKind.WHAT_IF, RetKind.WHAT_IF_TOTAL -> BLUE
                    RetKind.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier.fillMaxWidth().then(
                        if (row.n <= chit.paid) Modifier.clickable { editing = row.n } else Modifier,
                    ),
                ) {
                TableRow(
                    listOf(
                        row.n.toString(),
                        row.month.toString(),
                        row.paidOut?.let { formatInr(it) } ?: "–",
                        row.prize?.let { formatInr(it) } ?: "–",
                        formatInr(row.running),
                        if (row.retKind == RetKind.NONE) "–" else pctText(row.ret),
                    ),
                    header = false,
                    highlight = row.isBest,
                    returnColor = ret,
                    runningColor = if (row.running < 0) ExpenseRed else IncomeGreen,
                )
                MutedText("   ${row.status}${if (row.n <= chit.paid) " · tap to edit amount" else ""}")
                }
            }
        }
        editing?.let { n ->
            InstalmentAmountDialog(
                installment = n,
                currentMinor = amounts[n] ?: chit.monthly,
                monthlyMinor = chit.monthly,
                onSave = { minor -> onSetInstalment(n, minor); editing = null },
                onReset = { onSetInstalment(n, null); editing = null },
                onDismiss = { editing = null },
            )
        }
        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Edit chit details") }
        if (chit.paid < chit.total) {
            Button(
                onClick = onMarkPaid,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Teal),
            ) { Text("Record installment paid") }
        }
        if (chit.prize == 0L) {
            OutlinedButton(onClick = onRecordPrize, modifier = Modifier.fillMaxWidth()) { Text("Record prize won") }
        }
    }
}

@Composable
private fun Line(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label)
        Text(value, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    header: Boolean,
    highlight: Boolean,
    returnColor: Color = Color.Unspecified,
    runningColor: Color = Color.Unspecified,
) {
    val weights = listOf(0.7f, 0.8f, 1.6f, 1.6f, 1.8f, 1.2f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer else Color.Unspecified)
            .padding(vertical = 4.dp),
    ) {
        cells.forEachIndexed { i, cell ->
            val color = when {
                header -> MaterialTheme.colorScheme.onSurfaceVariant
                i == 4 -> runningColor
                i == 5 -> returnColor
                else -> Color.Unspecified
            }
            Text(
                cell,
                modifier = Modifier.weight(weights[i]),
                fontSize = 10.sp,
                color = color,
                fontWeight = if (header || i == 5) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** Asks for the amount actually paid for one instalment. */
@Composable
private fun InstalmentAmountDialog(
    installment: Int,
    currentMinor: Long,
    monthlyMinor: Long,
    onSave: (Long) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(java.math.BigDecimal.valueOf(currentMinor, 2).toPlainString()) }
    var error by remember { mutableStateOf<String?>(null) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Instalment $installment paid") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text("Amount paid (₹)") },
                    supportingText = { Text("Monthly installment is ${formatInr(monthlyMinor)}") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    ),
                )
                error?.let { Text(it, color = ExpenseRed) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val minor = parseRupees(text)
                if (minor <= 0L) error = "Enter the amount paid." else onSave(minor)
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                androidx.compose.material3.TextButton(onClick = onReset) { Text("Use monthly") }
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
