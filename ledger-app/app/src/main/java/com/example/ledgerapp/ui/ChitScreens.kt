package com.example.ledgerapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Alignment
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
import com.example.ledgerapp.chits.stageInputsOf
import com.example.ledger.core.calc.auctionOffsets
import com.example.ledger.core.calc.chitDurationMonths
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.ChitStageEntity
import java.math.BigDecimal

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
        AssetField("tickSize", FormField(FieldKind.AMOUNT, "Min tick size (₹, +/− step on discount)")),
        AssetField("commPct", FormField(FieldKind.TEXT, "Foreman commission (%)", "Blank if none")),
        AssetField("organiser", FormField(FieldKind.TEXT, "Organiser (foreman) name", "e.g. Ravi")),
        AssetField("model", FormField(FieldKind.CHOICE, "Payment model", options = listOf(MODEL_PERIOD_LABEL, MODEL_FLAT_LABEL))),
        AssetField("borrowRate", FormField(FieldKind.TEXT, "MIRR borrowing rate (% a year)", "e.g. 12")),
        AssetField("reinvestRate", FormField(FieldKind.TEXT, "MIRR reinvestment rate (% a year)", "e.g. 7.5")),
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
            "tickSize" to minorText(c.tickSizeMinor),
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
fun PrizeFormScreen(
    chit: ChitEntity,
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val fields = listOf(
        AssetField("installment", FormField(FieldKind.TEXT, "Installment number won", "1 to ${chit.total}")),
        AssetField("prize", FormField(FieldKind.AMOUNT, "Prize received (₹)")),
        AssetField("bid", FormField(FieldKind.TEXT, "Winning bid (%)", "e.g. 36")),
    )
    SimpleForm(
        title = "Record prize won",
        fields = fields,
        onBack = onBack,
        accounts = accounts,
        validate = { v ->
            val n = v["installment"]?.toIntOrNull() ?: 0
            when {
                n !in 1..chit.total -> "Enter an installment from 1 to ${chit.total}."
                parseRupees(v["prize"]) <= 0L -> "Enter the prize received."
                v["accountId"].isNullOrBlank() -> "Choose the account the prize goes into."
                v["bid"]?.toDoubleOrNull() == null -> "Enter the winning bid."
                else -> null
            }
        },
        onSave = onSave,
    )
}

/** What the stage dialog saves. Null means the value is not typed; the value typed last applies. */
data class StageSave(
    val discountMinor: Long?,
    val monthsForBid: Int?,
    val gapMonths: Int?,
    val monthlyPaidMinor: Long?,
    val lendMonths: Int?,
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
    /** Saves the optional current value entered as text. A blank entry clears it. */
    onSetCurrentValue: (String) -> Unit = {},
    onEdit: () -> Unit,
    /** Sets the amount paid for an instalment, or null to go back to the monthly amount. */
    accounts: List<AccountWithBalance> = emptyList(),
    onSetInstalment: (Int, Long?, String?) -> Unit,
    /** Saves one auction stage (stage number, values). */
    onSaveStage: (Int, StageSave) -> Unit,
    onBack: () -> Unit,
) {
    val rows = analyseAuction(chit, stages)
    val terms = auctionTermsOf(chit)
    val inputs = stageInputsOf(chit, stages)
    val offsets = auctionOffsets(terms, inputs)
    val duration = chitDurationMonths(terms, inputs)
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
            Line("Min tick size", formatInr(terms.tickSizeMinor), MaterialTheme.colorScheme.onSurface)
            Line("Foreman commission", "${chit.commPct}%", MaterialTheme.colorScheme.onSurface)
            Line("Best stage by MIRR", bestIrr?.let { "Stage ${it.no} · ${pctText(it.mirr)}" } ?: "–", Teal)
            Line("Best gain with lending", bestLend?.let { "Stage ${it.no} · ${formatInr(it.lendGainMinor)}" } ?: "–", IncomeGreen)
            Line("Payment model", if (terms.model == "flat") "Flat" else "Each period", MaterialTheme.colorScheme.onSurface)
        }
        AppCard {
            Text("Auction stages", fontWeight = FontWeight.SemiBold)
            MutedText(
                "Discount = minimum bid × months left × chit value ÷ (1 + minimum bid × months), rounded down to ₹1,000. Tap a stage to change its discount, gap, months, lending period or monthly amount paid. The + and − buttons move the discount by the min tick size. Bid is the monthly interest the discount implies.",
            )
            ScrollTable(
                headers = listOf("Stage", "Month", "Gap", "Months", "Discount", "Net", "Paid", "Gain", "Gain with lending", "XIRR", "MIRR", "Monthly paid"),
                lines = rows.map { r ->
                    TableLine(
                        cells = listOf(
                            r.no.toString(),
                            r.month?.let { monthName(it) } ?: "–",
                            if (r.no == 1) "–" else r.gapMonths.toString(),
                            r.monthsForBid.toString(),
                            formatInr(r.discountMinor) + "\n" + (r.bidRatePct?.let { String.format("Bid %.2f%%", it) } ?: "Bid –"),
                            formatInr(r.netMinor),
                            formatInr(r.paidMinor),
                            formatInr(r.gainMinor),
                            formatInr(r.lendGainMinor),
                            pctText(r.xirr),
                            pctText(r.mirr),
                            formatInr(r.instalmentMinor),
                        ),
                        colors = listOf(
                            null, null, null, null, null, null, null,
                            if (r.gainMinor < 0) ExpenseRed else IncomeGreen,
                            if (r.lendGainMinor < 0) ExpenseRed else IncomeGreen,
                            null,
                            Teal,
                            null,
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
                            Teal,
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
                val month = firstAuctionMonthOf(chit)?.plusMonths(offsets.getOrElse(n - 1) { 0 }.toLong())?.let { monthName(it) } ?: "–"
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
                accounts = accounts,
                onSave = { minor, accountId -> onSetInstalment(n, minor, accountId); editing = null },
                onReset = { accountId -> onSetInstalment(n, null, accountId); editing = null },
                onDismiss = { editing = null },
            )
        }
        editingStage?.let { n ->
            val row = rows[n - 1]
            val saved = savedStages[n]
            StageDialog(
                row = row,
                discountTyped = saved?.discountMinor != null,
                monthsTyped = saved?.monthsForBid != null,
                gapTyped = saved?.gapMonths != null,
                defaultGap = everyOf(chit),
                autoMonths = autoMonthsForBid(terms, inputs, n - 1),
                autoLend = duration - offsets[n - 1],
                tickMinor = terms.tickSizeMinor,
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
        var showValue by remember { mutableStateOf(false) }
        var valueText by remember { mutableStateOf("") }
        OutlinedButton(
            onClick = {
                valueText = chit.currentValueMinor?.let { "%.2f".format(it / 100.0) }.orEmpty()
                showValue = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Set current value (optional)") }
        if (showValue) {
            AlertDialog(
                onDismissRequest = { showValue = false },
                title = { Text("Current value of this chit") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valueText,
                            onValueChange = { valueText = it },
                            label = { Text("Surrender or resale value (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MutedText("Leave blank to use the amount paid in, less prize received.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSetCurrentValue(valueText)
                        showValue = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showValue = false }) { Text("Cancel") } },
            )
        }
    }
}

private fun monthName(ym: java.time.YearMonth): String =
    ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + ym.year

/**
 * Dialog for one auction stage. Discount, monthly amount paid, months for the bid, gap and lending period.
 * Typing a discount or a monthly amount clears the other, so the value typed last applies.
 */
@Composable
private fun StageDialog(
    row: StageRow,
    discountTyped: Boolean,
    monthsTyped: Boolean,
    gapTyped: Boolean,
    defaultGap: Int,
    autoMonths: Int,
    autoLend: Int,
    tickMinor: Long,
    onSave: (StageSave) -> Unit,
    onDismiss: () -> Unit,
) {
    var discountText by remember { mutableStateOf(if (discountTyped) minorText(row.discountMinor) else "") }
    var monthsText by remember { mutableStateOf(if (monthsTyped) row.monthsForBid.toString() else "") }
    var gapText by remember { mutableStateOf(if (gapTyped) row.gapMonths.toString() else "") }
    var monthlyText by remember { mutableStateOf(if (row.monthlyPaidTyped) minorText(row.instalmentMinor) else "") }
    var lendText by remember { mutableStateOf(if (row.lendTyped) row.lendMonths.toString() else "") }
    var error by remember { mutableStateOf<String?>(null) }

    fun parsed(): StageSave? {
        val discount = if (discountText.isBlank()) null else parseRupees(discountText).takeIf { discountText.toDoubleOrNull() != null && it >= 0L }
        val months = if (monthsText.isBlank()) null else monthsText.toIntOrNull()?.takeIf { it >= 0 }
        val gap = if (gapText.isBlank()) null else gapText.toIntOrNull()?.takeIf { it >= 1 }
        val monthly = if (monthlyText.isBlank()) null else parseRupees(monthlyText).takeIf { monthlyText.toDoubleOrNull() != null && it > 0L }
        val lend = if (lendText.isBlank()) null else lendText.toIntOrNull()?.takeIf { it >= 0 }
        val problem = when {
            discountText.isNotBlank() && discount == null -> "Enter the discount as a number."
            monthsText.isNotBlank() && months == null -> "Months for bid must be a whole number, 0 or more."
            gapText.isNotBlank() && gap == null -> "The gap must be a whole number of months, 1 or more."
            monthlyText.isNotBlank() && monthly == null -> "Enter the monthly amount paid as a number above zero."
            lendText.isNotBlank() && lend == null -> "Lending months must be a whole number, 0 or more."
            else -> null
        }
        if (problem != null) {
            error = problem
            return null
        }
        return StageSave(discount, months, gap, monthly, lend)
    }

    // The + and − buttons start from the discount on screen and move it by one tick
    fun adjust(direction: Int) {
        val current = discountText.takeIf { it.isNotBlank() }?.let { parseRupees(it) } ?: row.discountMinor
        discountText = minorText((current + direction * tickMinor).coerceAtLeast(0L))
        monthlyText = ""
        error = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stage ${row.no}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { adjust(-1) }) { Text("−") }
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it; monthlyText = ""; error = null },
                        label = { Text("Discount (₹)") },
                        supportingText = { Text("Now ${formatInr(row.discountMinor)}. Blank keeps it calculated.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    TextButton(onClick = { adjust(1) }) { Text("+") }
                }
                OutlinedTextField(
                    value = monthlyText,
                    onValueChange = { monthlyText = it; discountText = ""; error = null },
                    label = { Text("Monthly amount paid (₹, optional)") },
                    supportingText = { Text("Net received = this × instalments") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (row.no > 1) {
                    OutlinedTextField(
                        value = gapText,
                        onValueChange = { gapText = it; error = null },
                        label = { Text("Gap from previous auction (months)") },
                        supportingText = { Text("Blank is $defaultGap months") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                OutlinedTextField(
                    value = monthsText,
                    onValueChange = { monthsText = it; error = null },
                    label = { Text("Months for bid") },
                    supportingText = { Text("Blank is automatic: $autoMonths months") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = lendText,
                    onValueChange = { lendText = it; error = null },
                    label = { Text("Lending months") },
                    supportingText = { Text("Blank is automatic: $autoLend months") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                error?.let { Text(it, color = ExpenseRed) }
            }
        },
        confirmButton = {
            TextButton(onClick = { parsed()?.let(onSave) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** One line of a table. [colors] is per cell; null uses the theme colour. The first cell stays in view. */
private data class TableLine(
    val cells: List<String>,
    val colors: List<Color?>,
    val highlight: Boolean,
    val onClick: (() -> Unit)?,
)

private val STAGE_COLUMN_WIDTH = 44.dp

/** A table whose stage column stays fixed while the other columns scroll sideways. */
@Composable
private fun ScrollTable(headers: List<String>, lines: List<TableLine>, cellWidth: Dp = 92.dp) {
    val scroll = rememberScrollState()
    Column {
        TableCells(headers, header = true, highlight = false, colors = emptyList(), cellWidth = cellWidth, onClick = null, scroll = scroll)
        lines.forEach { line ->
            TableCells(line.cells, header = false, highlight = line.highlight, colors = line.colors, cellWidth = cellWidth, onClick = line.onClick, scroll = scroll)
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
    scroll: ScrollState,
) {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer else Color.Unspecified)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
    ) {
        TableCell(cells.firstOrNull().orEmpty(), 0, header, colors, STAGE_COLUMN_WIDTH)
        Row(modifier = Modifier.horizontalScroll(scroll)) {
            cells.drop(1).forEachIndexed { index, cell ->
                TableCell(cell, index + 1, header, colors, cellWidth)
            }
        }
    }
}

@Composable
private fun TableCell(cell: String, index: Int, header: Boolean, colors: List<Color?>, width: Dp) {
    Text(
        cell,
        modifier = Modifier.width(width).padding(horizontal = 4.dp),
        fontSize = 11.sp,
        color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else colors.getOrNull(index) ?: Color.Unspecified,
        fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
    )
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
    accounts: List<AccountWithBalance>,
    onSave: (Long, String) -> Unit,
    onReset: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(minorText(currentMinor)) }
    var error by remember { mutableStateOf<String?>(null) }
    val liquidAccounts = accounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }
    var accountId by remember { mutableStateOf(liquidAccounts.firstOrNull()?.account?.id ?: "") }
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
                MutedText("Account the money moves through:")
                AccountChoice(liquidAccounts, accountId) {
                    accountId = it
                    error = null
                }
                error?.let { Text(it, color = ExpenseRed) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val minor = parseRupees(text)
                when {
                    minor <= 0L -> error = "Enter the amount paid."
                    accountId.isBlank() -> error = "Choose the account the money moves through."
                    else -> onSave(minor, accountId)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    if (accountId.isBlank()) error = "Choose the account the money moves through." else onReset(accountId)
                }) { Text("Use monthly") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
