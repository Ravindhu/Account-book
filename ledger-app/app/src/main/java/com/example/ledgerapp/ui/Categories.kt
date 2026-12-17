package com.example.ledgerapp.ui

const val CATEGORY_REF_PREFIX = "EXTERNAL:CATEGORY:"

/** Joins a main category and its sub-category, for example "Car › Diesel". */
const val SUB_CATEGORY_SEPARATOR = " › "

/** The main category of a name that may carry a sub-category. */
fun mainCategoryOf(name: String): String = name.substringBefore(SUB_CATEGORY_SEPARATOR)

enum class FieldKind { AMOUNT, DATE, TEXT, CHOICE, PHOTO }

/** Hint shown on photo fields saved before photo attachments existed; they are read back as photo fields. */
const val LEGACY_PHOTO_HINT = "Attach photo later"

data class FormField(
    val kind: FieldKind,
    val label: String,
    val hint: String = "",
    val options: List<String> = emptyList(),
)

private fun amount(label: String) = FormField(FieldKind.AMOUNT, label)
private fun date(label: String) = FormField(FieldKind.DATE, label)
private fun text(label: String, hint: String = "") = FormField(FieldKind.TEXT, label, hint)
private fun choice(label: String, vararg options: String) =
    FormField(FieldKind.CHOICE, label, options = options.toList())

/** Entry fields per expense category, as in the prototype. Account is chosen separately. */
val EXPENSE_CATEGORIES: Map<String, List<FormField>> = linkedMapOf(
    "Groceries" to listOf(
        amount("Amount (₹)"), date("Date"), text("Store name", "e.g. Big Bazaar"),
        text("Items bought (count)", "e.g. 12"), choice("Payment mode", "Cash", "UPI", "Card"),
    ),
    "Dining" to listOf(
        amount("Bill amount (₹)"), date("Date"), text("Restaurant", "e.g. Cafe name"),
        text("People", "e.g. 4"), amount("Tip or service charge (₹)"),
        choice("Payment mode", "Cash", "UPI", "Card"),
    ),
    "Rent" to listOf(
        amount("Rent amount (₹)"), date("Date paid"), text("Rent for month", "e.g. Dec 2026"),
        text("Landlord name"), amount("Late fee (₹)"),
    ),
    "Utilities" to listOf(
        choice("Bill type", "Electricity", "Water", "Gas", "Internet", "Mobile"),
        amount("Bill amount (₹)"), date("Bill date"), date("Due date"),
        text("Billing period", "e.g. Nov 2026"), text("Units used (optional)", "e.g. 245 kWh"),
    ),
    "Fuel" to listOf(
        choice("Fuel type", "Petrol", "Diesel", "CNG", "EV charging"),
        text("Vehicle", "e.g. Car - Swift"), text("Litres or units", "e.g. 32"),
        amount("Price per litre (₹)"), text("Odometer now (km)", "e.g. 45210"),
        text("Odometer at last fill (km)", "e.g. 44780"),
        text("Mileage (km per litre)", "e.g. 14.5"), date("Date"),
    ),
    "Car" to listOf(
        amount("Amount (₹)"), date("Date"), text("Vehicle", "e.g. Car - Swift"),
        text("Place or workshop", "e.g. Shell, Anna Nagar"), text("Odometer now (km, optional)"),
    ),
    "Travel" to listOf(
        choice("Mode", "Flight", "Train", "Bus", "Cab", "Hotel", "Other"),
        text("From", "e.g. Chennai"), text("To", "e.g. Mumbai"), date("Travel date"),
        text("Trip purpose", "e.g. Family visit"), text("Booking reference (optional)"),
        amount("Amount (₹)"),
    ),
    "Health" to listOf(
        text("Patient name"), text("Hospital or clinic"),
        choice("Type", "Consultation", "Medicine", "Test", "Surgery", "Other"),
        date("Date"), amount("Amount (₹)"), choice("Claimable from insurance?", "No", "Yes"),
    ),
    "Insurance" to listOf(
        text("Policy name", "e.g. Vehicle policy"),
        choice("Premium mode", "Yearly", "Half-yearly", "Quarterly", "Monthly"),
        amount("Premium paid (₹)"), date("Paid on"), date("Next due date"),
        text("Policy number (last 4 only)", "e.g. 1234"),
    ),
    "Education" to listOf(
        text("Student name"), text("Institute"), text("Course or fee type", "e.g. Tuition term 2"),
        text("Academic year", "e.g. 2026-27"), amount("Amount (₹)"), date("Date"),
    ),
    "Entertainment" to listOf(
        choice("Type", "Movie", "OTT subscription", "Event", "Game", "Trip out", "Other"),
        text("Place or platform"), text("People", "e.g. 2"), amount("Amount (₹)"), date("Date"),
    ),
    "Property tax" to listOf(
        text("Property", "e.g. Plot 14"), text("Assessment year", "e.g. 2026-27"),
        amount("Tax amount (₹)"), date("Due date"), date("Paid on"),
    ),
    "Society maintenance" to listOf(
        text("Society name"), text("Flat or plot no."), text("Month covered", "e.g. Dec 2026"),
        amount("Maintenance (₹)"), amount("Late charge (₹)"), date("Due date"),
    ),
    "Gifts" to listOf(
        text("Recipient"), choice("Occasion", "Birthday", "Wedding", "Festival", "Other"),
        text("Gift description"), amount("Amount (₹)"), date("Date"),
    ),
    "Other" to listOf(
        text("What was it for"), amount("Amount (₹)"), date("Date"),
    ),
    "Pledge payment" to listOf(
        text("Lender name", "Must match one active pledge"), amount("Amount paid (₹)"),
        amount("Interest part (₹)"), amount("Principal part (₹)"), date("Date"),
    ),
    "Investments" to listOf(
        text("Instrument", "e.g. Stock A"), choice("Trade kind", "Delivery", "Intraday", "F&O"),
        text("Quantity", "e.g. 10"), amount("Price per unit (₹)"), amount("Charges (₹)"), date("Date"),
    ),
)

/** Entry fields per income category, as in the prototype. Account is chosen separately. */
val INCOME_CATEGORIES: Map<String, List<FormField>> = linkedMapOf(
    "Salary" to listOf(
        text("Employer"), text("Pay month", "e.g. Nov 2026"), amount("Gross salary (₹)"),
        amount("PF deduction (₹)"), amount("Tax deducted, TDS (₹)"), amount("Other deductions (₹)"),
        date("Date received"),
    ),
    "Interest received" to listOf(
        text("Bank or payer"), text("Interest period", "e.g. Sep to Nov 2026"),
        amount("Interest amount (₹)"), amount("TDS deducted (₹)"), date("Date received"),
    ),
    "Rental income" to listOf(
        text("Tenant name"), text("Property", "e.g. Plot 14"), text("Rent for month", "e.g. Dec 2026"),
        amount("Rent received (₹)"), amount("Maintenance deducted (₹)"), date("Date received"),
    ),
    "Investment sale" to listOf(
        text("Instrument", "e.g. Stock A"), choice("Trade kind", "Delivery", "Intraday", "F&O"),
        text("Quantity", "e.g. 10"), amount("Price per unit (₹)"), amount("Charges (₹)"), date("Date"),
    ),
    "Other income" to listOf(
        choice("Type", "Bonus", "Refund", "Dividend", "Cashback", "Gift received", "Other"),
        text("Source"), amount("Amount (₹)"), amount("Tax deducted (₹)"), date("Date"),
    ),
)

fun categoriesFor(kind: String): List<String> =
    ((if (kind == "INCOME") INCOME_CATEGORIES.keys.toList() else EXPENSE_CATEGORIES.keys.toList()) +
        CustomCategories.items.filter { it.kind == kind }.map { it.name })
        .filterNot { AppSettings.archivedCategories.contains(it) }

/** Every category name, archived ones included, so a new name cannot repeat an old one. */
fun allCategoryNames(): List<String> =
    (EXPENSE_CATEGORIES.keys + INCOME_CATEGORIES.keys + CustomCategories.items.map { it.name }).distinct()

fun fieldsFor(kind: String, category: String): List<FormField> =
    (if (kind == "INCOME") INCOME_CATEGORIES[category] else EXPENSE_CATEGORIES[category])
        ?: CustomCategories.items.firstOrNull { it.name == category && it.kind == kind }?.fields
        ?: emptyList()

/** Category name for a stored posting reference. Older entries carry no category. */
fun categoryName(externalRef: String, kind: String): String = when {
    externalRef.startsWith(CATEGORY_REF_PREFIX) -> mainCategoryOf(externalRef.removePrefix(CATEGORY_REF_PREFIX))
    kind == "INCOME" -> "Other income"
    kind == "TRANSFER" -> "Transfer"
    else -> "Other"
}

/** Joins the category and the filled-in fields into the entry description. */
fun buildDescription(category: String, fields: List<FormField>, values: List<String>, notes: String): String {
    val parts = mutableListOf(category)
    // The first amount is the posted amount; any further amounts (tip, fees) go into the description.
    var primaryAmountSeen = false
    fields.forEachIndexed { index, field ->
        val value = values.getOrNull(index)?.trim().orEmpty()
        when (field.kind) {
            FieldKind.DATE, FieldKind.PHOTO -> Unit
            FieldKind.AMOUNT -> {
                if (primaryAmountSeen && value.isNotEmpty()) parts += "${field.label}: $value"
                primaryAmountSeen = true
            }
            else -> if (value.isNotEmpty()) parts += "${field.label}: $value"
        }
    }
    if (notes.isNotBlank()) parts += "Notes: ${notes.trim()}"
    return parts.joinToString(" · ")
}
