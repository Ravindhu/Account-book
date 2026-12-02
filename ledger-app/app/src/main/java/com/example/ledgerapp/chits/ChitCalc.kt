package com.example.ledgerapp.chits

import com.example.ledgerapp.data.ChitEntity
import java.time.LocalDate
import kotlin.math.pow

/** One cash flow for the return maths. v is in paise: negative is paid out, positive is prize received. */
data class Flow(val k: Int, val t: Int, val v: Long)

fun everyOf(c: ChitEntity): Int = c.every.coerceAtLeast(1)

/** Month number of installment k, counting from month 1. */
fun timeOf(c: ChitEntity, k: Int): Int = (k - 1) * everyOf(c) + 1

fun poolOf(c: ChitEntity): Long = c.monthly * c.total

/** Amount paid for installment k: the amount recorded for it, otherwise the monthly installment. */
fun amountOf(c: ChitEntity, amounts: Map<Int, Long>, k: Int): Long = amounts[k] ?: c.monthly

/** Total paid so far across the installments already paid. */
fun paidTotalOf(c: ChitEntity, amounts: Map<Int, Long>): Long =
    (1..c.paid.coerceAtMost(c.total)).sumOf { amountOf(c, amounts, it) }

/** Due date of the next instalment still to pay. Null when there is no start date or all are paid. */
fun nextInstalmentDate(c: ChitEntity): LocalDate? {
    val start = c.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    if (c.paid >= c.total) return null
    return start.plusMonths(c.paid.toLong() * everyOf(c))
}

fun commOf(c: ChitEntity): Long = Math.round(poolOf(c) * c.commPct / 100.0)

/** The winning bid once a prize is won, otherwise the assumed bid (at least the minimum bid). */
fun bidOf(c: ChitEntity): Double =
    if (c.prize > 0) c.bidPct ?: c.minBid else maxOf(c.minBid, c.assumedBid ?: 30.0)

fun assumedPrize(c: ChitEntity): Long =
    if (c.prize > 0) c.prize else Math.round(poolOf(c) * (1 - bidOf(c) / 100.0)) - commOf(c)

/** Cash flows for the chit. [projected] adds all remaining installments and an assumed prize. */
fun flows(c: ChitEntity, projected: Boolean, won: Int = c.wonMonth, amounts: Map<Int, Long> = emptyMap()): List<Flow> =
    (1..c.total).map { k ->
        var v = 0L
        if (projected || k <= c.paid) v -= amountOf(c, amounts, k)
        val prize = if (projected) assumedPrize(c) else c.prize
        if (won > 0 && k == won && prize > 0) v += prize
        Flow(k, timeOf(c, k), v)
    }

/**
 * Monthly rate that makes the flows net to zero. Scans from -49.5% to 100% in steps of 0.1%,
 * then bisects the first sign change. Returns null when there is no rate in that range.
 */
fun irr(flows: List<Flow>): Double? {
    fun npv(r: Double): Double = flows.sumOf { it.v / (1 + r).pow(it.t) }
    var prevR = -0.495
    var prevV = npv(prevR)
    for (i in 1..1495) {
        val r = -0.495 + i * 0.001
        val v = npv(r)
        if (prevV * v <= 0) {
            var lo = prevR
            var hi = r
            repeat(80) {
                val mid = (lo + hi) / 2
                if (npv(lo) * npv(mid) <= 0) hi = mid else lo = mid
            }
            return (lo + hi) / 2
        }
        prevR = r
        prevV = v
    }
    return null
}

fun annualOf(monthly: Double?): Double? = monthly?.let { (1 + it).pow(12) - 1 }

fun pctText(value: Double?): String = value?.let { "%.1f%%".format(it * 100) } ?: "–"

enum class RetKind { ACTUAL, WHAT_IF, WHAT_IF_TOTAL, NONE }

data class InstallmentRow(
    val n: Int,
    val month: Int,
    val paidOut: Long?,
    val prize: Long?,
    val running: Long,
    val ret: Double?,
    val retKind: RetKind,
    val status: String,
    val isBest: Boolean,
)

data class ChitAnalysis(
    val net: Long,
    val wonReturn: Double?,
    val bestText: String,
    val best: Int?,
    val totalReturn: Double,
    val rows: List<InstallmentRow>,
)

fun analyseChit(c: ChitEntity, amounts: Map<Int, Long> = emptyMap()): ChitAnalysis {
    val actual = flows(c, projected = false, amounts = amounts)
    val net = actual.sumOf { it.v }
    val pool = poolOf(c)
    val totalReturn = if (pool > 0) (assumedPrize(c) - pool).toDouble() / pool else 0.0
    val wonReturn = if (c.prize > 0) annualOf(irr(flows(c, projected = true, amounts = amounts))) else null
    val upcoming = if (c.prize > 0) emptyList() else (0 until (c.total - c.paid)).map { c.paid + 1 + it }
    val whatIf: Map<Int, Double?> = upcoming.associateWith { n -> annualOf(irr(flows(c, projected = true, won = n, amounts = amounts))) }
    val best = upcoming.filter { whatIf[it] != null }.maxByOrNull { whatIf[it]!! }

    var running = 0L
    val rows = (1..c.total).map { n ->
        running += actual[n - 1].v
        val won = c.prize > 0 && n == c.wonMonth
        val status = when {
            won -> "Prize won"
            n <= c.paid -> "Paid"
            else -> "Due"
        }
        val ret: Double?
        val kind: RetKind
        when {
            won -> { ret = wonReturn; kind = RetKind.ACTUAL }
            whatIf.containsKey(n) -> {
                val r = whatIf[n]
                ret = r ?: totalReturn
                kind = if (r == null) RetKind.WHAT_IF_TOTAL else RetKind.WHAT_IF
            }
            else -> { ret = null; kind = RetKind.NONE }
        }
        InstallmentRow(
            n = n,
            month = timeOf(c, n),
            paidOut = if (n <= c.paid) -amountOf(c, amounts, n) else null,
            prize = if (won) c.prize else null,
            running = running,
            ret = ret,
            retKind = kind,
            status = status,
            isBest = n == best,
        )
    }

    val bestText = when {
        best != null -> "Installment $best, month ${timeOf(c, best)}, about ${pctText(whatIf[best])} a year"
        c.prize > 0 -> "Prize already won at installment ${c.wonMonth}"
        upcoming.isNotEmpty() -> "No annual rate for the next installments. Total return if taken: ${pctText(totalReturn)}"
        else -> "No upcoming installment to compare"
    }
    return ChitAnalysis(net, wonReturn, bestText, best, totalReturn, rows)
}
