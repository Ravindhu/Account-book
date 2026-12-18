package com.example.ledgerapp.assets

import com.example.ledgerapp.chits.Flow
import com.example.ledgerapp.chits.irr
import com.example.ledgerapp.ui.FieldKind
import com.example.ledgerapp.ui.FormField
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import org.json.JSONObject

data class AssetField(val key: String, val field: FormField)

/** Asset types and the fields each one asks for. Keys match the values stored per asset. */
enum class AssetType(val label: String, val hint: String, val fields: List<AssetField>) {
    VEHICLE("Vehicle", "Depreciation", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. Car - Swift")),
        AssetField("kind", FormField(FieldKind.CHOICE, "Kind", options = listOf("Car", "Bike", "Scooter", "Other"))),
        AssetField("price", FormField(FieldKind.AMOUNT, "Purchase price (₹)")),
        AssetField("start", FormField(FieldKind.DATE, "Purchase date")),
        AssetField("rate", FormField(FieldKind.TEXT, "Depreciation (% a year)", "e.g. 15")),
        AssetField("marketValue", FormField(FieldKind.AMOUNT, "Market value now (optional, overrides)")),
    )),
    FD("Fixed deposit", "Interest, TDS", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Bank or name", "e.g. Bank A")),
        AssetField("principal", FormField(FieldKind.AMOUNT, "Principal (₹)")),
        AssetField("rate", FormField(FieldKind.TEXT, "Interest rate (% a year)", "e.g. 7")),
        AssetField("comp", FormField(FieldKind.CHOICE, "Compounding", options = listOf("Quarterly", "Monthly", "Yearly"))),
        AssetField("start", FormField(FieldKind.DATE, "Start date")),
        AssetField("maturity", FormField(FieldKind.DATE, "Maturity date")),
        AssetField("tds", FormField(FieldKind.TEXT, "TDS % on interest", "e.g. 10")),
    )),
    RD("Recurring deposit", "Monthly deposits, interest", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. RD - Post office")),
        AssetField("monthly", FormField(FieldKind.AMOUNT, "Monthly deposit (₹)")),
        AssetField("rate", FormField(FieldKind.TEXT, "Interest rate (% a year)", "e.g. 6.5")),
        AssetField("start", FormField(FieldKind.DATE, "Start date")),
        AssetField("months", FormField(FieldKind.TEXT, "Tenure (months)", "e.g. 24")),
        AssetField("tds", FormField(FieldKind.TEXT, "TDS % on interest", "e.g. 10")),
    )),
    PPF("PPF or NPS", "Contributions, withdrawals", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. PPF extra")),
        AssetField("start", FormField(FieldKind.TEXT, "Start date (optional, for yearly return)", "e.g. 2024-04-01")),
        AssetField("contributions", FormField(FieldKind.AMOUNT, "Contributions so far (₹)")),
        AssetField("interest", FormField(FieldKind.AMOUNT, "Interest credited (₹)")),
        AssetField("withdrawals", FormField(FieldKind.AMOUNT, "Withdrawals (₹)")),
        AssetField("tax", FormField(FieldKind.AMOUNT, "Tax on withdrawal (₹)")),
    )),
    INSURANCE("Insurance policy", "Surrender charge", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Policy name", "e.g. Life policy - LIC")),
        AssetField("start", FormField(FieldKind.TEXT, "Start date (optional, for yearly return)", "e.g. 2024-04-01")),
        AssetField("premiums", FormField(FieldKind.AMOUNT, "Premiums paid so far (₹)")),
        AssetField("surrender", FormField(FieldKind.AMOUNT, "Surrender value (₹)")),
        AssetField("charge", FormField(FieldKind.TEXT, "Surrender charge (%)", "e.g. 5")),
    )),
    CHIT("Chit fund", "Installments, prize", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Group name", "e.g. Chit group D")),
        AssetField("monthly", FormField(FieldKind.AMOUNT, "Monthly installment (₹)")),
        AssetField("paid", FormField(FieldKind.TEXT, "Installments paid", "e.g. 10")),
        AssetField("total", FormField(FieldKind.TEXT, "Total installments", "e.g. 25")),
        AssetField("prize", FormField(FieldKind.AMOUNT, "Prize received (₹)")),
        AssetField("valuation", FormField(FieldKind.AMOUNT, "Valuation (optional, manual)")),
    )),
    PMS("PMS", "Portfolio value", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Provider and strategy", "e.g. PMS - Provider A, Strategy X")),
        AssetField("invested", FormField(FieldKind.AMOUNT, "Amount invested (₹)")),
        AssetField("start", FormField(FieldKind.DATE, "Start date")),
        AssetField("current", FormField(FieldKind.AMOUNT, "Current portfolio value (₹)")),
    )),
    AIF("AIF", "Commitment and NAV", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Fund name", "e.g. AIF Category II - Fund B")),
        AssetField("start", FormField(FieldKind.TEXT, "Start date (optional, for yearly return)", "e.g. 2024-04-01")),
        AssetField("commitment", FormField(FieldKind.AMOUNT, "Commitment (₹)")),
        AssetField("called", FormField(FieldKind.AMOUNT, "Amount called so far (₹)")),
        AssetField("distributions", FormField(FieldKind.AMOUNT, "Distributions received (₹)")),
        AssetField("nav", FormField(FieldKind.AMOUNT, "Current NAV or value (₹, optional)")),
    )),
    UNLISTED("Unlisted shares", "Shares at fair value", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Company name", "e.g. Company X Pvt Ltd")),
        AssetField("start", FormField(FieldKind.TEXT, "Start date (optional, for yearly return)", "e.g. 2024-04-01")),
        AssetField("shares", FormField(FieldKind.TEXT, "Number of shares", "e.g. 500")),
        AssetField("cost", FormField(FieldKind.AMOUNT, "Cost per share (₹)")),
        AssetField("fair", FormField(FieldKind.AMOUNT, "Fair value per share (₹, optional)")),
    )),
    MUTUAL_FUND("Mutual fund", "Units at NAV", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Scheme name", "e.g. Equity Fund - Growth")),
        AssetField("start", FormField(FieldKind.TEXT, "Start date (optional, for yearly return)", "e.g. 2024-04-01")),
        AssetField("folio", FormField(FieldKind.TEXT, "Folio number (optional)")),
        AssetField("units", FormField(FieldKind.TEXT, "Units held", "e.g. 245.678")),
        AssetField("nav", FormField(FieldKind.AMOUNT, "Current NAV per unit (₹)")),
        AssetField("invested", FormField(FieldKind.AMOUNT, "Amount invested (₹)")),
    )),
    OTHER("Other", "Manual value", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. Office laptop")),
        AssetField("value", FormField(FieldKind.AMOUNT, "Value (₹)")),
        AssetField("valueDate", FormField(FieldKind.DATE, "Value date")),
        AssetField("source", FormField(FieldKind.TEXT, "Source of value", "e.g. own estimate, dealer quote")),
    )),
}

/** One line of the workings shown on an asset. Amounts are paise. */
data class WorkRow(val label: String, val amount: Long?, val minus: Boolean = false, val total: Boolean = false)

data class AssetWorkings(
    val value: Long?,
    val deduction: Long,
    val deductionLabel: String,
    val rows: List<WorkRow>,
    /** Return on the money put in. Null when there is no cost to measure against. */
    val returns: AssetReturn? = null,
    /** Set when an entered number or date cannot be read. The value above is then not reliable. */
    val problem: String? = null,
)

/**
 * Return on an instrument as fractions (0.12 is 12%). [total] is the whole gain or loss on the cost.
 * [annual] is the compound yearly rate, shown only when the start date is known. Taxes already deducted
 * in the workings (such as TDS) are not added back.
 */
data class AssetReturn(val total: Double, val annual: Double?, val note: String?)

/** Parses rupees typed as text (for example "1,250.50") into paise. Blank or bad input is zero. */
fun parseRupees(text: String?): Long = runCatching {
    BigDecimal(text.orEmpty().replace(",", "").trim().ifEmpty { "0" })
        .movePointRight(2)
        .setScale(0, RoundingMode.HALF_EVEN)
        .toLong()
}.getOrDefault(0L)

private fun Map<String, String>.paise(key: String): Long = parseRupees(this[key])

private fun Map<String, String>.paiseOrNull(key: String): Long? =
    this[key]?.takeIf { it.isNotBlank() }?.let { parseRupees(it) }

private fun Map<String, String>.number(key: String): Double =
    this[key]?.trim()?.toDoubleOrNull() ?: 0.0

private fun Map<String, String>.date(key: String): LocalDate? =
    this[key]?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private fun daysBetween(a: LocalDate, b: LocalDate): Long = ChronoUnit.DAYS.between(a, b).coerceAtLeast(0)

/** Whole months from [a] to [b]. A month counts only once it is complete, so Jan 31 to Feb 1 is zero. */
private fun monthsBetween(a: LocalDate, b: LocalDate): Int =
    ChronoUnit.MONTHS.between(a, b).coerceAtLeast(0L).toInt()

/** Works out the value of one asset as of [asOf], using the same rules as the prototype. */
/** Saved field holding an asset's latest revalued market value, in paise. Set by a revaluation. */
const val REVALUED_KEY = "revaluedMinor"

/** Saved field holding the date of that revaluation (yyyy-mm-dd). */
const val REVALUED_ON_KEY = "revaluedOn"

fun calcAsset(type: AssetType, v: Map<String, String>, asOf: LocalDate = LocalDate.now()): AssetWorkings {
    val problem = assetProblem(type, v)
    val revalued = v[REVALUED_KEY]?.toLongOrNull()
    if (revalued != null) {
        val on = v[REVALUED_ON_KEY]
        val label = if (on.isNullOrBlank()) "Revalued value" else "Revalued on $on"
        return AssetWorkings(
            value = revalued,
            deduction = 0L,
            deductionLabel = "",
            rows = listOf(WorkRow(label, revalued, total = true)),
            returns = assetReturn(type, v, revalued, asOf),
            problem = problem,
        )
    }
    val base = calcAssetRows(type, v, asOf)
    return base.copy(returns = assetReturn(type, v, base.value, asOf), problem = problem)
}

private fun calcAssetRows(type: AssetType, v: Map<String, String>, asOf: LocalDate): AssetWorkings =
    when (type) {
        AssetType.VEHICLE -> {
            val price = v.paise("price")
            val start = v.date("start") ?: asOf
            val rate = v.number("rate")
            var worth = price
            repeat((daysBetween(start, asOf) / 365).toInt()) {
                worth = Math.round(worth * (100 - rate) / 100.0)
            }
            val value = v.paiseOrNull("marketValue") ?: worth
            val ded = price - worth
            val adjustment = value - worth
            AssetWorkings(value, ded, "Depreciation", listOfNotNull(
                WorkRow("Purchase price", price),
                WorkRow("Depreciation (reducing balance)", -ded, minus = true),
                if (adjustment != 0L) WorkRow("Market value adjustment", adjustment) else null,
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.FD -> {
            val principal = v.paise("principal")
            // Interest stops at maturity. Before maturity the value keeps growing up to today.
            val end = v.date("maturity")?.let { minOf(it, asOf) } ?: asOf
            val years = daysBetween(v.date("start") ?: asOf, end) / 365.0
            val n = when (v["comp"]) { "Monthly" -> 12.0; "Yearly" -> 1.0; else -> 4.0 }
            val interest = Math.round(principal * ((1 + v.number("rate") / 100 / n).pow(n * years) - 1))
            val tds = Math.round(interest * v.number("tds") / 100)
            val value = principal + interest - tds
            AssetWorkings(value, tds, "TDS on interest", listOf(
                WorkRow("Principal", principal),
                WorkRow("Interest earned so far", interest),
                WorkRow("TDS (deduction)", -tds, minus = true),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.RD -> {
            val monthly = v.paise("monthly")
            val tenure = v.number("months").toInt()
            val months = minOf(monthsBetween(v.date("start") ?: asOf, asOf), tenure)
            val deposited = monthly * months
            val interest = Math.round(monthly * (v.number("rate") / 100 / 12) * months * (months + 1) / 2.0)
            val tds = Math.round(interest * v.number("tds") / 100)
            val value = deposited + interest - tds
            AssetWorkings(value, tds, "TDS on interest", listOf(
                WorkRow("Deposited ($months of $tenure months)", deposited),
                WorkRow("Interest earned so far", interest),
                WorkRow("TDS (deduction)", -tds, minus = true),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.PPF -> {
            val contributions = v.paise("contributions")
            val interest = v.paise("interest")
            val withdrawals = v.paise("withdrawals")
            val tax = v.paise("tax")
            val value = contributions + interest - withdrawals - tax
            AssetWorkings(value, withdrawals + tax, "Withdrawals and tax", listOf(
                WorkRow("Contributions", contributions),
                WorkRow("Interest credited", interest),
                WorkRow("Withdrawals", -withdrawals, minus = true),
                WorkRow("Tax on withdrawal", -tax, minus = true),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.INSURANCE -> {
            val surrender = v.paise("surrender")
            val charge = Math.round(surrender * v.number("charge") / 100)
            val value = surrender - charge
            AssetWorkings(value, charge, "Surrender charge", listOf(
                WorkRow("Premiums paid (info only)", v.paise("premiums")),
                WorkRow("Surrender value", surrender),
                WorkRow("Surrender charge", -charge, minus = true),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.CHIT -> {
            val paidCount = v.number("paid").toInt()
            val paid = v.paise("monthly") * paidCount
            val prize = v.paise("prize")
            val net = paid - prize
            val value = v.paiseOrNull("valuation")
            AssetWorkings(value, net, "Net outlay", listOf(
                WorkRow("Paid so far ($paidCount of ${v.number("total").toInt()})", paid),
                WorkRow("Prize received", prize),
                WorkRow("Net outlay", net, minus = true),
                WorkRow("Value (manual only)", value, total = true),
            ))
        }
        AssetType.PMS -> {
            val invested = v.paise("invested")
            val current = v.paise("current")
            val value = if (current > 0L) current else invested
            AssetWorkings(value, value - invested, "Gain or loss", listOf(
                WorkRow("Amount invested", invested),
                WorkRow("Current value", current.takeIf { it > 0L }),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.AIF -> {
            val called = v.paise("called")
            val distributions = v.paise("distributions")
            val nav = v.paise("nav")
            val value = if (nav > 0L) nav else (called - distributions).coerceAtLeast(0L)
            AssetWorkings(value, distributions, "Distributions received", listOf(
                WorkRow("Commitment (info only)", v.paise("commitment")),
                WorkRow("Amount called", called),
                WorkRow("Distributions", -distributions, minus = true),
                WorkRow("NAV entered", nav.takeIf { it > 0L }),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.UNLISTED -> {
            val shares = v.number("shares")
            val cost = Math.round(shares * v.paise("cost"))
            val fair = v.paise("fair")
            val value = if (fair > 0L) Math.round(shares * fair) else cost
            AssetWorkings(value, cost, "Cost of shares", listOf(
                WorkRow("Cost of shares", cost),
                WorkRow("Fair value per share", fair.takeIf { it > 0L }),
                WorkRow("Value now", value, total = true),
            ))
        }
        AssetType.MUTUAL_FUND -> {
            val units = v.number("units")
            val nav = v.paise("nav")
            val invested = v.paise("invested")
            val value = if (nav > 0L) Math.round(units * nav) else invested
            AssetWorkings(value, invested, "Invested", listOf(
                WorkRow("Amount invested", invested),
                WorkRow("Units x NAV", value, total = true),
            ))
        }
        AssetType.OTHER -> {
            val value = v.paise("value")
            AssetWorkings(value, 0, "", listOf(WorkRow("Value", value, total = true)))
        }
    }

/** Returns for instruments that have a cost. Types without a cost (vehicles, chits, other) have none here. */
fun assetReturn(type: AssetType, v: Map<String, String>, value: Long?, asOf: LocalDate): AssetReturn? {
    if (value == null) return null
    if (type == AssetType.RD) return rdReturn(v, value, asOf)
    val (cost, start) = when (type) {
        AssetType.FD -> v.paise("principal") to v.date("start")
        AssetType.PMS -> v.paise("invested") to v.date("start")
        AssetType.UNLISTED -> Math.round(v.number("shares") * v.paise("cost")) to v.date("start")
        AssetType.MUTUAL_FUND -> v.paise("invested") to v.date("start")
        AssetType.AIF -> v.paise("called") to v.date("start")
        AssetType.PPF -> v.paise("contributions") to v.date("start")
        AssetType.INSURANCE -> v.paise("premiums") to v.date("start")
        else -> return null
    }
    if (cost <= 0L) return null
    val total = (value - cost).toDouble() / cost
    val annual = start?.let { yearlyRate(cost, value, daysBetween(it, asOf)) }
    return AssetReturn(total, annual, if (start == null) "Enter a start date to see the yearly return" else null)
}

/** Compound yearly rate for a lump sum held for [days]. Null for under a month, where it is not meaningful. */
private fun yearlyRate(cost: Long, value: Long, days: Long): Double? {
    if (cost <= 0L || value <= 0L || days < 30L) return null
    return (value.toDouble() / cost).pow(365.0 / days) - 1
}

/** RD: each monthly deposit is a separate cash flow, so the yearly rate comes from the monthly IRR. */
private fun rdReturn(v: Map<String, String>, value: Long, asOf: LocalDate): AssetReturn? {
    val monthly = v.paise("monthly")
    val start = v.date("start") ?: return null
    val tenure = v.number("months").toInt()
    val months = minOf(monthsBetween(start, asOf), tenure)
    if (monthly <= 0L || months <= 0) return null
    val deposited = monthly * months
    val flows = (1..months).map { Flow(it, it, -monthly) } + Flow(months + 1, months, value)
    val monthlyRate = irr(flows)
    val annual = monthlyRate?.let { (1 + it).pow(12) - 1 }
    return AssetReturn((value - deposited).toDouble() / deposited, annual, null)
}

/** Chit funds with no valuation are left out of the total, as in the prototype. */
fun assetsTotal(items: List<Pair<AssetType, Map<String, String>>>, asOf: LocalDate = LocalDate.now()): Long =
    items.sumOf { (type, values) -> calcAsset(type, values, asOf).value ?: 0L }

fun encodeAssetFields(values: Map<String, String>): String = JSONObject(values).toString()

fun decodeAssetFields(json: String): Map<String, String> {
    val obj = JSONObject(json)
    return obj.keys().asSequence().associateWith { obj.optString(it) }
}

private val NUMBER_KEYS = setOf("rate", "tds", "months", "paid", "total", "charge", "units", "shares", "nav", "fair")
private val DATE_KEYS = setOf("start", "maturity", "valueDate", "due")

/**
 * The first problem with what was typed for an asset, or null when it can be saved. Text that cannot be
 * read as a number or a date is reported, rather than being counted as zero.
 */
fun assetProblem(type: AssetType, v: Map<String, String>): String? {
    type.fields.forEach { (key, field) ->
        val text = v[key]?.trim().orEmpty()
        if (text.isEmpty()) return@forEach
        val ok = when {
            key in DATE_KEYS -> runCatching { LocalDate.parse(text) }.isSuccess
            field.kind == FieldKind.AMOUNT -> text.replace(",", "").toBigDecimalOrNull() != null
            key in NUMBER_KEYS -> text.toDoubleOrNull() != null
            else -> true
        }
        if (!ok) {
            val hint = if (key in DATE_KEYS) "as yyyy-mm-dd" else "as a number, without % or ₹"
            return "Enter ${field.label} $hint."
        }
    }
    return null
}

/** The money that left (or would leave) an account to buy this asset: the price paid, not its value today. */
fun assetCostBasis(type: AssetType, v: Map<String, String>, asOf: LocalDate = LocalDate.now()): Long = when (type) {
    AssetType.VEHICLE -> v.paise("price")
    AssetType.FD -> v.paise("principal")
    AssetType.RD -> {
        val tenure = v.number("months").toInt()
        val months = minOf(monthsBetween(v.date("start") ?: asOf, asOf), tenure)
        v.paise("monthly") * months.coerceAtLeast(0)
    }
    AssetType.PPF -> v.paise("contributions")
    AssetType.INSURANCE -> v.paise("premiums")
    AssetType.CHIT -> v.paise("monthly") * v.number("paid").toInt()
    AssetType.PMS -> v.paise("invested")
    AssetType.AIF -> v.paise("called")
    AssetType.UNLISTED -> Math.round(v.number("shares") * v.paise("cost"))
    AssetType.MUTUAL_FUND -> v.paise("invested")
    AssetType.OTHER -> v.paise("value")
}

/** Date the asset was bought, from its start field. Falls back to today. */
fun assetPurchaseDate(v: Map<String, String>): LocalDate = v.date("start") ?: LocalDate.now()
