package com.example.ledger.core.calc

/** One line of net worth. [valueMinor] null means the value is unknown (never treated as zero). Values are in base currency. */
data class NetWorthItem(
    val label: String,
    val isLiability: Boolean,
    val valueMinor: Long?,
)

data class NetWorthResult(
    /** Null when any item is unknown. */
    val netWorthMinor: Long?,
    /** Labels of items with unknown values, so the report can flag them. */
    val unknownLabels: List<String>,
)

/** Section 11: net worth = assets − liabilities. Any unknown value makes the total unknown. */
object NetWorth {

    fun compute(items: List<NetWorthItem>): NetWorthResult {
        val unknown = items.filter { it.valueMinor == null }.map { it.label }
        if (unknown.isNotEmpty()) return NetWorthResult(null, unknown)
        val total = items.sumOf { if (it.isLiability) -it.valueMinor!! else it.valueMinor!! }
        return NetWorthResult(total, emptyList())
    }
}
