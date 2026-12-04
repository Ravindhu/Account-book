package com.example.ledgerapp.inventory

import com.example.ledgerapp.assets.AssetField
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.data.PledgePaymentEntity
import com.example.ledgerapp.ui.FieldKind
import com.example.ledgerapp.ui.FormField
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class InventoryKind(val label: String, val fields: List<AssetField>) {
    GOLD("Gold or silver", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name", "e.g. Gold chain")),
        AssetField("purity", FormField(FieldKind.CHOICE, "Purity", options = PURITY_OPTIONS.map { it.first })),
        AssetField("weight", FormField(FieldKind.TEXT, "Weight (grams)", "e.g. 10")),
        AssetField("rate", FormField(FieldKind.AMOUNT, "Today's rate per gram, pure (₹)")),
        AssetField("cost", FormField(FieldKind.AMOUNT, "Cost incl. charges (₹)")),
        AssetField("valueDate", FormField(FieldKind.DATE, "Rate date")),
        AssetField("location", FormField(FieldKind.TEXT, "Where it is kept", "e.g. Bank locker 12")),
    )),
    LAND("Land or house", listOf(
        AssetField("name", FormField(FieldKind.TEXT, "Name or place", "e.g. Plot 14")),
        AssetField("type", FormField(FieldKind.CHOICE, "Type", options = listOf("Land", "House", "Flat"))),
        AssetField("area", FormField(FieldKind.TEXT, "Area", "e.g. 1800")),
        AssetField("unit", FormField(FieldKind.CHOICE, "Area unit", options = listOf("sq ft", "acre", "cent", "ground", "sq m"))),
        AssetField("cost", FormField(FieldKind.AMOUNT, "Purchase cost (₹)")),
        AssetField("purchaseDate", FormField(FieldKind.DATE, "Purchase date")),
        AssetField("value", FormField(FieldKind.AMOUNT, "Current value (₹), you enter it")),
        AssetField("valueDate", FormField(FieldKind.DATE, "Value date")),
        AssetField("location", FormField(FieldKind.TEXT, "Address or place", "Optional")),
    )),
}

/** Purity label and the share of pure metal it contains. */
val PURITY_OPTIONS: List<Pair<String, Double>> = listOf(
    "24K gold" to 1.0,
    "22K gold (916)" to 0.916,
    "18K gold" to 0.75,
    "Silver 999" to 0.999,
    "Silver 925" to 0.925,
)

/** Items older than this on their value date are marked stale. */
const val STALE_AFTER_DAYS = 180L

data class InventoryRow(
    val id: String,
    val name: String,
    val kindLabel: String,
    val detail: String,
    val value: Long?,
    val cost: Long,
    val stale: Boolean,
    val location: String,
)

fun calcInventory(entity: InventoryEntity, today: LocalDate = LocalDate.now()): InventoryRow {
    val kind = InventoryKind.valueOf(entity.kind)
    val v = decodeAssetFields(entity.fieldsJson)
    val value: Long? = when (kind) {
        InventoryKind.GOLD -> {
            val fraction = PURITY_OPTIONS.firstOrNull { it.first == v["purity"] }?.second ?: 1.0
            val weight = v["weight"]?.toDoubleOrNull() ?: 0.0
            Math.round(weight * fraction * parseRupees(v["rate"]))
        }
        InventoryKind.LAND -> v["value"]?.takeIf { it.isNotBlank() }?.let { parseRupees(it) }
    }
    val valueDate = v["valueDate"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val stale = valueDate == null || ChronoUnit.DAYS.between(valueDate, today) > STALE_AFTER_DAYS
    val detail = when (kind) {
        InventoryKind.GOLD -> "${v["weight"].orEmpty()} g, ${v["purity"].orEmpty()}"
        InventoryKind.LAND -> "${v["type"].orEmpty()} · ${v["area"].orEmpty()} ${v["unit"].orEmpty()}"
    }
    return InventoryRow(
        id = entity.id,
        name = entity.name,
        kindLabel = kind.label,
        detail = detail,
        value = value,
        cost = parseRupees(v["cost"]),
        stale = stale,
        location = v["location"].orEmpty(),
    )
}

data class PledgeRow(
    val id: String,
    val lender: String,
    val itemId: String,
    val itemName: String,
    val principal: Long,
    val rate: String,
    val due: String,
    /** Loan as a share of the item's value, in percent. Null when the item has no value. */
    val ltv: Double?,
)

/**
 * The pledge with its outstanding principal: the loan less the principal parts of its payments.
 * Interest and penalty parts do not reduce the loan.
 */
fun calcPledge(
    entity: PledgeEntity,
    items: List<InventoryRow>,
    payments: List<PledgePaymentEntity> = emptyList(),
): PledgeRow {
    val v = decodeAssetFields(entity.fieldsJson)
    val item = items.firstOrNull { it.id == entity.itemId }
    val repaid = payments.filter { it.pledgeId == entity.id }.sumOf { it.principalPartMinor }
    val principal = (parseRupees(v["loan"]) - repaid).coerceAtLeast(0L)
    val ltv = item?.value?.takeIf { it > 0 }?.let { principal * 100.0 / it }
    return PledgeRow(
        id = entity.id,
        lender = entity.lender,
        itemId = entity.itemId,
        itemName = item?.name ?: "Item removed",
        principal = principal,
        rate = v["rate"].orEmpty(),
        due = v["due"].orEmpty(),
        ltv = ltv,
    )
}

/** Loan-to-value above this is flagged, as in the prototype. */
const val LTV_WARNING = 75.0
