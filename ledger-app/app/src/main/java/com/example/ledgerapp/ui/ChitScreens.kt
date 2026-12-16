package com.example.ledgerapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.chits.MODEL_FLAT_LABEL
import com.example.ledgerapp.chits.MODEL_PERIOD_LABEL
import com.example.ledger.core.calc.StageRow
import com.example.ledgerapp.chits.analyseAuction
import com.example.ledgerapp.chits.bestStageText
import com.example.ledgerapp.chits.everyOf
import com.example.ledgerapp.chits.firstAuctionMonthOf
import com.example.ledgerapp.chits.nextInstalmentDate
import com.example.ledgerapp.chits.paidTotalOf
import com.example.ledgerapp.chits.paymentModelLabel
import com.example.ledgerapp.chits.pctText
import com.example.ledgerapp.chits.poolOf
import com.example.ledger.core.calc.autoMonthsForBid
import com.example.ledgerapp.chits.auctionTermsOf
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.ChitStageEntity
import java.math.BigDecimal

private val GREEN = Color(0xFF16A34A)
private val BLUE = Color(0xFF2563EB)

private fun periodText(c: ChitEntity): String =
    if (everyOf(c) == 1) "every month" else "every ${everyOf(c)} months"

/** Money in rupees as typed in a field, e.g. "259000" or "1000.5". Input is paise. */
private fun minorText(minor: Long): String = BigDecimal.valueOf(minor, 2).stripTrailingZeros().toPlainString()

@Composable
fun ChitsScreen(
    chits: List<ChitEntity>,
    /** Amounts recorded per instalment, keyed by chit id then installment number. */
    instalments: Map<String, Map<Int, Long>>,
    /** Auction stages saved for each chit. */
    stages: List<ChitStageEntity>,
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
            MutedText("Tap a chit for the auction and lending analysis")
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
                MutedText(bestStageText(analyseAuction(c, stages)))
            }
        }
        if (chits.isEmpty()) MutedText("No chits yet.")
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("+ Start a chit") }
    }
}

/** Form for a new chit, or for editing [initial]. Prize and winning bid are kept when editing; see the prize form. */
@Composable
fun ChitFormScreen(initial: ChitEntity? = null, onBack: () -> Unit, onSave: (Map<String, String>) -> Unit) {
    val fields = listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Group name", "e.g. Chit group D")),
        AssetField("monthly", FormField(FieldKind.AMOUNT, "Monthly installment (₹)")),
        AssetField("every", FormField(FieldKind.CHOICE, "Installment period", options = listOf("Every 1 month", "Every 2 months", "Every 3 months", "Every 4 months", "Every 6 months"))),
        AssetField("total", FormField(FieldKind.TEXT, "Total installments", "e.g. 10")),
        AssetField("paid", FormField(FieldKind.TEXT, "Installments paid so far", "e.g. 3")),
        AssetField("startDate", FormField(FieldKind.DATE, "First instalment date (first auction month)")),
        AssetField("minBid", FormField(FieldKind.TEXT, "Minimum bid (% a month)", "e.g. 1")),
        AssetField("commPct", FormField(FieldKind.TEXT, "Foreman commission (%)", "Blank if none")),
        AssetField("organiser", FormField(FieldKind.TEXT, "Organiser (foreman) name", "e.g. Ravi")),
        AssetField("model", FormField(FieldKind.CHOICE, "Payment model", options = listOf(MODEL_PERIOD_LABEL, MODEL_FLAT_LABEL))),
        AssetField("borrowRate", FormField(FieldKind.TEXT, "MIRR borrowing rate (% a year)", "e.g. 12")),
        AssetField("reinvestRate", FormField(FieldKind.TEXT, "MIRR reinvestment rate (% a year)", "e.g. 6.5")),
        AssetField("lendRate", FormField(FieldKind.TEXT, "Lending rate on net received (% a year)", "e.g. 18")),
        AssetField("lendReinvest", FormField(FieldKind.TEXT, "Reinvestment of lending interest (% a year)", "e.g. 12")),
    )
    val start = initial?.let { c ->
        mapOf(
            "name" to c.name,
            "monthly" to minorText(c.monthly),
            "every" to "Every ${everyOf(c)} ${if (everyOf(c) == 1) "month" else "months"}",
            "total" to c.total.toString(),
            "paid" to c.paid.toString(),
            "startDate" to c.startDate.orEmpty(),
            "minBid" to c.minBid.toString(),
            "commPct" to c.commPct.toString(),
            "organiser" to c.organiser.orEmpty(),
            "model" to paymentModelLabel(c.paymentModel),
            "borrowRate" to c.borrowRatePct.toString(),
            "reinvestRate" to c.reinvestRatePct.toString(),
            "lendRate" to c.lendRatePct.toString(),
            "lendReinvest" to c.lendReinvestPct.toString(),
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

/** What the stage dialog saves. A null discount or instalment means the automatic value. */
data class StageSave(
    val discountMinor: Long?,
    val monthsForBid: Int?,
    val instalmentOverrideMinor: Long?,
    val locked: Boolean,
)

@Composable
fun ChitDetailScreen(
    chit: ChitEntity,
    /** Amounts recorded per instalment, keyed by installment number. */
    amounts: Map<Int, Long>,
    /** Auction stages saved for this chit. */
    stages: List<ChitStageEntity>,
    onMarkPaid: () -> Unit,
    onRecordPrize: () -> Unit,
    onEdit: () -> Unit,
    /** Sets the amount paid for an instalment, or null to go back to the monthly amount. */
    onSetInstalment: (Int, Long?) -> Unit,
    /** Saves one auction stage (stage number, values). */
    onSaveStage: (Int, StageSave) -> Unit,
    onBack: () -> Unit,
) {
    val rows = analyseAuction(chit, stages)
    val terms = auctionTermsOf(chit)
    val paidOut = paidTotalOf(chit, amounts)
    val savedStages = stages.filter { it.chitId == chit.id }.associateBy { it.stageNo }
    val bestIrr = rows.filter { it.mirr != null }.maxByOrNull { it.mirr!! }
    val bestLend = rows.filter { it.lendMonths > 0 }.maxByOrNull { it.lendGainMinor }
    var editing by remember { mutableStateOf<Int?>(null) }
    var editingStage by remember { mutableStateOf<Int?>(null) }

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
            MutedText("${formatInr(chit.monthly)} ${periodText(chit)} · ${chit.paid} of ${chit.total} paid")
            LinearProgressIndicator(
                progress = { if (chit.total > 0) chit.paid.toFloat() / chit.total else 0f },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
            Line("Paid in so far", formatInr(-paidOut), ExpenseRed)
            Line("Prize received${if (chit.prize > 0) " (installment ${chit.wonMonth})" else ""}", if (chit.prize > 0) formatInr(chit.prize) else "–", IncomeGreen)
            Line("Net position so far", formatInr(chit.prize - paidOut), if (chit.prize - paidOut < 0) ExpenseRed else IncomeGreen)
        }
        AppCard {
            Text("Analysis summary", fontWeight = FontWeight.SemiBold)
            Line("Chit value", formatInr(poolOf(chit)), MaterialTheme.colorScheme.onSurface)
            Line("Minimum bid", "${chit.minBid}% a month", MaterialTheme.colorScheme.onSurface)
            Line("Foreman commission", "${chit.commPct}%", MaterialTheme.colorScheme.onSurface)
            Line("Best stage by MIRR", bestIrr?.let { "Stage ${it.no} · ${pctText(it.mirr)}" } ?: "–", BLUE)
            Line("Best gain with lending", bestLend?.let { "Stage ${it.no} · ${formatInr(it.lendGainMinor)}" } ?: "–", GREEN)
            Line("Payment model", if (terms.model == "flat") "Flat" else "Each period", MaterialTheme.colorScheme.onSurface)
        }
        AppCard {
            Text("Auction stages", fontWeight = FontWeight.SemiBold)
            MutedText(
                "Discount = minimum bid × months left × chit value ÷ (1 + minimum bid × months), rounded down to ₹1,000. Tap a stage to type its discount and press Finish to lock it. Other stages recalculate.",
            )
            ScrollTable(
                headers = listOf("Stage", "Month", "Months", "Discount", "Net", "Instalment", "Paid", "Gain", "XIRR", "MIRR"),
                lines = rows.map { r ->
                    TableLine(
                        cells = listOf(
                            r.no.toString(),
                            r.month?.let { monthName(it) } ?: "–",
                            r.monthsForBid.toString(),
                            formatInr(r.discountMinor) + if (r.locked) " ✓" else "",
                            formatInr(r.netMinor),
                            formatInr(r.instalmentMinor),
                            formatInr(r.paidMinor),
                            formatInr(r.gainMinor),
                            pctText(r.xirr),
                            pctText(r.mirr),
                        ),
                        colors = listOf(
                            null, null, null, null, null, null, null,
                            if (r.gainMinor < 0) ExpenseRed else IncomeGreen,
                            null,
                            BLUE,
                        ),
                        highlight = bestIrr != null && r.no == bestIrr.no,
                        onClick = { editingStage = r.no },
                    )
                },
            )
            MutedText("XIRR shows – when more than one rate fits the cash flows. In the flat model the instalments equal the net received, so returns are 0%.")
        }
        AppCard {
            Text("Lending by auction stage", fontWeight = FontWeight.SemiBold)
            MutedText(
                "Net received is lent at ${chit.lendRatePct}% a year from the auction to the end of the chit. Interest is reinvested at ${chit.lendReinvestPct}%. Gain with lending is maturity minus total paid in.",
            )
            ScrollTable(
                headers = listOf("Stage", "Month", "Lent", "Months", "Interest a month", "Reinvested", "Maturity", "Chit-only gain", "Gain with lending", "XIRR", "MIRR"),
                lines = rows.map { r ->
                    val lent = r.lendMonths > 0
                    TableLine(
                        cells = listOf(
                            r.no.toString(),
                            r.month?.let { monthName(it) } ?: "–",
                            formatInr(r.netMinor),
                            if (lent) r.lendMonths.toString() else "–",
                            if (lent) formatInr(r.monthlyInterestMinor) else "–",
                            if (lent) formatInr(r.interestReinvestedMinor) else "–",
                            if (lent) formatInr(r.maturityMinor) else "–",
                            formatInr(r.gainMinor),
                            formatInr(r.lendGainMinor),
                            pctText(r.lendXirr),
                            pctText(r.lendMirr),
                        ),
                        colors = listOf(
                            null, null, null, null, null, null, null,
                            if (r.gainMinor < 0) ExpenseRed else IncomeGreen,
                            if (r.lendGainMinor < 0) ExpenseRed else IncomeGreen,
                            null,
                            BLUE,
                        ),
                        highlight = bestLend != null && r.no == bestLend.no,
                        onClick = null,
                    )
                },
            )
        }
        AppCard {
            Text("Installments paid", fontWeight = FontWeight.SemiBold)
            MutedText("Tap a paid installment to change the amount you paid.")
            (1..chit.total).forEach { n ->
                val paid = n <= chit.paid
                val month = firstAuctionMonthOf(chit)?.plusMonths(((n - 1) * everyOf(chit)).toLong())?.let { monthName(it) } ?: "–"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (paid) Modifier.clickable { editing = n } else Modifier)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("$n · $month")
                    Text(
                        when {
                            !paid -> "Due"
                            else -> formatInr(-(amounts[n] ?: chit.monthly))
                        },
                        color = if (paid) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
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
        editingStage?.let { n ->
            val row = rows[n - 1]
            val saved = savedStages[n]
            StageDialog(
                row = row,
                typedMonths = saved?.monthsForBid != null,
                autoMonths = autoMonthsForBid(terms, n - 1),
                onSave = { save -> onSaveStage(n, save); editingStage = null },
                onDismiss = { editingStage = null },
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

private fun monthName(ym: java.time.YearMonth): String =
    ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + ym.year

/** Dialog for one auction stage: discount (Finish locks it), months for the bid and the instalment. */
@Composable
private fun StageDialog(
    row: StageRow,
    typedMonths: Boolean,
    autoMonths: Int,
    onSave: (StageSave) -> Unit,
    onDismiss: () -> Unit,
) {
    var discountText by remember { mutableStateOf(minorText(row.discountMinor)) }
    var monthsText by remember { mutableStateOf(if (typedMonths) row.monthsForBid.toString() else "") }
    var overrideText by remember { mutableStateOf(if (row.instalmentOverridden) minorText(row.instalmentMinor) else "") }
    var error by remember { mutableStateOf<String?>(null) }

    fun parsed(): Triple<Long?, Int?, Long?>? {
        val discount = if (discountText.isBlank()) null else parseRupees(discountText).takeIf { discountText.toDoubleOrNull() != null }
        val months = if (monthsText.isBlank()) null else monthsText.toIntOrNull()?.takeIf { it >= 0 }
        val override = if (overrideText.isBlank()) null else parseRupees(overrideText).takeIf { overrideText.toDoubleOrNull() != null && it > 0L }
        if (discountText.isNotBlank() && discount == null) { error = "Enter the discount as a number."; return null }
        if (monthsText.isNotBlank() && months == null) { error = "Months for bid must be a whole number, 0 or more."; return null }
        if (overrideText.isNotBlank() && override == null) { error = "Enter the instalment as a number above zero."; return null }
        return Triple(discount, months, override)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stage ${row.no} · ${if (row.locked) "locked" else "calculated"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it; error = null },
                    label = { Text("Discount (₹)") },
                    supportingText = { Text("Now ${formatInr(row.discountMinor)}. Finish locks this value.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    value = monthsText,
                    onValueChange = { monthsText = it; error = null },
                    label = { Text("Months for bid") },
                    supportingText = { Text("Blank is automatic: $autoMonths months") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = overrideText,
                    onValueChange = { overrideText = it; error = null },
                    label = { Text("Instalment for this stage (₹, optional)") },
                    supportingText = { Text("Blank is net received ÷ instalments") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                error?.let { Text(it, color = ExpenseRed) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = parsed() ?: return@TextButton
                // Save keeps the lock as it is. A locked stage keeps its discount, an unlocked one uses the calculation.
                onSave(StageSave(if (row.locked) p.first ?: row.discountMinor else null, p.second, p.third, row.locked))
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val p = parsed() ?: return@TextButton
                    val discount = p.first ?: run { error = "Enter the discount to lock it."; return@TextButton }
                    onSave(StageSave(discount, p.second, p.third, locked = true))
                }) { Text("Finish") }
                if (row.locked) {
                    TextButton(onClick = {
                        val p = parsed() ?: return@TextButton
                        onSave(StageSave(null, p.second, p.third, locked = false))
                    }) { Text("Unlock") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** One line of a horizontally scrolling table. [colors] is per cell; null uses the theme colour. */
private data class TableLine(
    val cells: List<String>,
    val colors: List<Color?>,
    val highlight: Boolean,
    val onClick: (() -> Unit)?,
)

@Composable
private fun ScrollTable(headers: List<String>, lines: List<TableLine>, cellWidth: Dp = 92.dp) {
    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        TableCells(headers, header = true, highlight = false, colors = emptyList(), cellWidth = cellWidth, onClick = null)
        lines.forEach { line ->
            TableCells(line.cells, header = false, highlight = line.highlight, colors = line.colors, cellWidth = cellWidth, onClick = line.onClick)
        }
    }
}

@Composable
private fun TableCells(
    cells: List<String>,
    header: Boolean,
    highlight: Boolean,
    colors: List<Color?>,
    cellWidth: Dp,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer else Color.Unspecified)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
    ) {
        cells.forEachIndexed { i, cell ->
            Text(
                cell,
                modifier = Modifier.width(cellWidth).padding(horizontal = 4.dp),
                fontSize = 11.sp,
                color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else colors.getOrNull(i) ?: Color.Unspecified,
                fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
            )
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
    var text by remember { mutableStateOf(minorText(currentMinor)) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                TextButton(onClick = onReset) { Text("Use monthly") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
