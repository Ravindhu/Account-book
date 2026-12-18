package com.example.ledgerapp.ui

import com.example.ledgerapp.assets.parseRupees
import com.example.ledgerapp.assets.AssetPledgeDraft
import com.example.ledgerapp.assets.PledgeRepaymentDraft
import com.example.ledgerapp.assets.pledgeProblem
import com.example.ledgerapp.assets.repaymentProblem
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AssetPledgeInfo
import com.example.ledgerapp.data.PledgeRepaymentEntity
import com.example.ledgerapp.assets.accruedInterestEstimate
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.example.ledgerapp.networth.NetWorthModules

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.chits.pctText
import com.example.ledgerapp.assets.AssetType
import com.example.ledgerapp.assets.assetCostBasis
import com.example.ledgerapp.assets.assetProblem
import com.example.ledgerapp.assets.calcAsset
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.data.AssetEntity
import java.time.LocalDate

@Composable
fun AssetsScreen(
    assets: List<AssetEntity>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    val asOf = remember { LocalDate.now() }
    val parsed = assets.map { entity ->
        val type = AssetType.valueOf(entity.type)
        Triple(entity, type, calcAsset(type, decodeAssetFields(entity.fieldsJson), asOf))
    }
    val total = parsed.sumOf { it.third.value ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Assets", onBack)
        AppCard {
            MutedText("Net total, all assets")
            Text(formatInr(total), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            MutedText("Chit funds without a valuation are not counted.")
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Add asset") }
        AssetType.entries.forEach { type ->
            val group = parsed.filter { it.second == type }
            if (group.isNotEmpty()) {
                val subtotal = group.sumOf { it.third.value ?: 0L }
                Text("${type.label} · net ${formatInr(subtotal)}", fontWeight = FontWeight.SemiBold)
                AppCard {
                    group.forEach { (entity, _, workings) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(entity.id) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entity.name, fontWeight = FontWeight.SemiBold)
                                if (workings.deductionLabel.isNotBlank()) {
                                    MutedText("${workings.deductionLabel}: ${formatInr(workings.deduction)}")
                                }
                            }
                            Text(workings.value?.let { formatInr(it) } ?: "Not valued", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Text("Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        AppCard {
            AssetType.entries.forEach { type ->
                val group = parsed.filter { it.second == type }
                if (group.isNotEmpty()) {
                    val subtotal = group.sumOf { it.third.value ?: 0L }
                    val share = if (total > 0L) subtotal * 100 / total else 0L
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(type.label, fontWeight = FontWeight.SemiBold)
                            MutedText("${group.size} item(s) · $share% of total")
                        }
                        Text(formatInr(subtotal), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", fontWeight = FontWeight.SemiBold)
                Text(formatInr(total), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AssetPickScreen(onPick: (AssetType) -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Pick the asset type", onBack)
        AssetType.entries.forEach { type ->
            ActionTile(type.label, type.hint) { onPick(type) }
        }
    }
}

@Composable
fun AssetFormScreen(
    type: AssetType,
    accounts: List<AccountWithBalance>,
    onBack: () -> Unit,
    onSave: (name: String, values: Map<String, String>, paidFromAccountId: String?) -> Unit,
) {
    val values = remember(type) { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<String?>(null) }
    var paidFromId by remember(type) { mutableStateOf("") }
    var chitAcknowledged by remember(type) { mutableStateOf(false) }
    val cost = assetCostBasis(type, values.toMap())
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
        ScreenHeader("New ${type.label.lowercase()}", onBack)
        if (type == AssetType.CHIT) {
            AppCard {
                Text("Chit funds go in Wealth → Chits, not here", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                MutedText(
                    "Saving a chit here counts it twice: once as this asset, and again through its " +
                        "instalments and prize in the Chits section. To record it correctly:"
                )
                Spacer(Modifier.height(6.dp))
                MutedText("1. Open Wealth → Chits and open this chit.")
                MutedText("2. Record each instalment you pay, with the account you paid from.")
                MutedText("3. When you win, record the prize with the account it arrived in.")
                MutedText("4. Come back here only to delete any existing \"Chit fund\" asset.")
            }
            Spacer(Modifier.height(4.dp))
        }
        AppCard {
            type.fields.forEach { asset ->
                AssetFieldInput(asset.field, values[asset.key].orEmpty()) {
                    values[asset.key] = it
                    error = null
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        if (cost > 0L) {
            AppCard {
                MutedText("Paid from. The money leaves this account when the asset is added.")
                AccountChoice(liquidAccounts, paidFromId) {
                    paidFromId = it
                    error = null
                }
            }
        }
        error?.let { Text(it, color = ExpenseRed) }
        if (type == AssetType.CHIT && !chitAcknowledged) {
            OutlinedButton(
                onClick = { chitAcknowledged = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("I understand, save as an asset anyway")
            }
        } else {
            Button(
                onClick = {
                    val name = values["name"].orEmpty().trim()
                    if (name.isEmpty()) {
                        error = "Enter a name."
                        return@Button
                    }
                    assetProblem(type, values.toMap())?.let {
                        error = it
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
}

@Composable
fun AssetFieldInput(field: FormField, value: String, onChange: (String) -> Unit) {
    when (field.kind) {
        FieldKind.AMOUNT -> OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(field.label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        FieldKind.DATE -> DateField(
            label = field.label,
            value = runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now()),
            onChange = { onChange(it.toString()) },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldKind.PHOTO -> Unit
        FieldKind.TEXT -> OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(field.label) },
            placeholder = { Text(field.hint) },
            singleLine = true,
            keyboardOptions = if (field.hint.startsWith("e.g. 1") || field.label.contains("%") || field.label.contains("(months)") || field.label.contains("Tenure")) {
                KeyboardOptions(keyboardType = KeyboardType.Decimal)
            } else {
                KeyboardOptions.Default
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldKind.CHOICE -> {
            MutedText(field.label)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                field.options.forEach { option ->
                    FilterChip(
                        selected = value == option,
                        onClick = { onChange(option) },
                        label = { Text(option) },
                    )
                }
            }
        }
    }
}

@Composable
fun AssetDetailScreen(
    asset: AssetEntity,
    onBack: () -> Unit,
    onRevalue: (Long, LocalDate) -> Unit,
    pledge: AssetPledgeInfo? = null,
    repayments: List<PledgeRepaymentEntity> = emptyList(),
    accounts: List<AccountWithBalance> = emptyList(),
    onPledge: (AssetPledgeDraft) -> Unit = {},
    onRepay: (PledgeRepaymentDraft) -> Unit = {},
    onLinkPaidFrom: (String) -> Unit = {},
    onSell: (String, String) -> Unit = { _, _ -> },
) {
    var showSell by remember { mutableStateOf(false) }
    var sellPrice by remember { mutableStateOf("") }
    var sellAccountId by remember { mutableStateOf("") }
    var showLink by remember { mutableStateOf(false) }
    var linkAccountId by remember { mutableStateOf("") }
    val type = AssetType.valueOf(asset.type)
    val workings = calcAsset(type, decodeAssetFields(asset.fieldsJson))
    var showRevalue by remember { mutableStateOf(false) }
    var newValueText by remember { mutableStateOf("") }
    var valuationDate by remember { mutableStateOf(LocalDate.now()) }
    var revalueError by remember { mutableStateOf<String?>(null) }
    var showPledge by remember { mutableStateOf(false) }
    var showRepay by remember { mutableStateOf(false) }
    var lenderText by remember { mutableStateOf("") }
    var sanctionedText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var pledgeAccountId by remember { mutableStateOf("") }
    var pledgeStart by remember { mutableStateOf(LocalDate.now()) }
    var pledgeError by remember { mutableStateOf<String?>(null) }
    var repayDate by remember { mutableStateOf(LocalDate.now()) }
    var principalText by remember { mutableStateOf("") }
    var interestText by remember { mutableStateOf("") }
    var repayAccountId by remember { mutableStateOf("") }
    var repayError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(asset.name, onBack)
        AppCard {
            MutedText(type.label)
            workings.problem?.let { Text(it, color = ExpenseRed) }
            Text(
                workings.value?.let { formatInr(it) } ?: "Not valued",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            MutedText("Net value after deductions")
        }
        Button(
            onClick = {
                newValueText = ""
                valuationDate = LocalDate.now()
                revalueError = null
                showRevalue = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Update value") }
        // Deposit and repayment accounts: cash and bank accounts only, not deposits or demat cash.
        val liquidAccounts = accounts.filter {
            it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
        }
        val paidFromName = accounts.firstOrNull { it.account.id == asset.paidFromAccountId }?.account?.name
        AppCard {
            if (paidFromName != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Paid from")
                    Text(paidFromName, fontWeight = FontWeight.SemiBold)
                }
            } else {
                MutedText("Paid from: not recorded yet. Recording it takes the cost out of that account's balance.")
                OutlinedButton(
                    onClick = {
                        linkAccountId = accounts.firstOrNull { it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name }?.account?.id ?: ""
                        showLink = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = (workings.value ?: 0L) > 0L,
                ) { Text("Record paying account") }
            }
        }
        if (asset.status == "ACTIVE") {
            OutlinedButton(
                onClick = {
                    sellPrice = ""
                    sellAccountId = accounts.firstOrNull { it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name }?.account?.id ?: ""
                    showSell = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Sell asset") }
        }
        if (asset.status == "PLEDGED") {
            MutedText("This asset is pledged for a loan. Repay the loan to release it before selling.")
        }
        if (showSell) {
            AlertDialog(
                onDismissRequest = { showSell = false },
                title = { Text("Sell ${asset.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = sellPrice,
                            onValueChange = { sellPrice = it },
                            label = { Text("Sale price (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        AccountChoice(
                            accounts.filter { it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name },
                            sellAccountId,
                        ) { sellAccountId = it }
                        MutedText("The sale price goes into the chosen account. The asset leaves your net worth.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSell(sellPrice, sellAccountId)
                        showSell = false
                    }) { Text("Sell") }
                },
                dismissButton = { TextButton(onClick = { showSell = false }) { Text("Cancel") } },
            )
        }
        if (showLink) {
            val costNow = workings.value ?: 0L
            AlertDialog(
                onDismissRequest = { showLink = false },
                title = { Text("Record paying account") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccountChoice(
                            accounts.filter { it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name },
                            linkAccountId,
                        ) { linkAccountId = it }
                        MutedText("This takes ${formatInr(costNow)} out of the chosen account, dated when the asset was added.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (linkAccountId.isBlank()) return@TextButton
                        onLinkPaidFrom(linkAccountId)
                        showLink = false
                    }) { Text("Record") }
                },
                dismissButton = { TextButton(onClick = { showLink = false }) { Text("Cancel") } },
            )
        }
        if (asset.status == "ACTIVE") {
            OutlinedButton(
                onClick = {
                    lenderText = ""
                    sanctionedText = ""
                    feeText = ""
                    rateText = ""
                    pledgeAccountId = liquidAccounts.firstOrNull()?.account?.id ?: ""
                    pledgeStart = LocalDate.now()
                    pledgeError = null
                    showPledge = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Pledge for a loan") }
        }
        pledge?.takeIf { asset.status == "PLEDGED" }?.let { loan ->
            AppCard {
                Text("Pledged to ${loan.lender}", fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Still owed")
                    Text(formatInr(loan.outstandingMinor), fontWeight = FontWeight.SemiBold, color = ExpenseRed)
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Loan amount")
                    Text(formatInr(loan.sanctionedMinor))
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Interest rate")
                    Text("${loan.ratePct}% a year")
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Started")
                    Text(loan.startDate)
                }
                val paidTill = repayments.maxOfOrNull { java.time.LocalDate.parse(it.repaymentDate) }
                    ?: java.time.LocalDate.parse(loan.startDate)
                val accrued = accruedInterestEstimate(loan.outstandingMinor, loan.ratePct, paidTill, LocalDate.now())
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Interest built up (estimate)")
                    Text(formatInr(accrued))
                }
                MutedText("Estimate since $paidTill. Booked only when you record a repayment.")
                val myRepayments = repayments.filter { it.pledgeId == loan.id }
                if (myRepayments.isNotEmpty()) {
                    Text("Repayments", fontWeight = FontWeight.SemiBold)
                    myRepayments.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.repaymentDate}  ·  interest ${formatInr(r.interestMinor)}")
                            Text(formatInr(r.principalMinor))
                        }
                    }
                }
                MutedText("The asset is free again once the loan is fully repaid.")
                Button(
                    onClick = {
                        repayDate = LocalDate.now()
                        principalText = ""
                        interestText = ""
                        repayAccountId = liquidAccounts.firstOrNull()?.account?.id ?: ""
                        repayError = null
                        showRepay = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Record repayment") }
            }
        }
        if (showPledge) {
            AlertDialog(
                onDismissRequest = { showPledge = false },
                title = { Text("Pledge ${asset.name}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = lenderText,
                            onValueChange = { lenderText = it; pledgeError = null },
                            label = { Text("Lender name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = sanctionedText,
                            onValueChange = { sanctionedText = it; pledgeError = null },
                            label = { Text("Loan amount received (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = feeText,
                            onValueChange = { feeText = it; pledgeError = null },
                            label = { Text("Processing fee (₹, optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it; pledgeError = null },
                            label = { Text("Interest rate (% a year)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DateField(
                            label = "Start date",
                            value = pledgeStart,
                            onChange = { pledgeStart = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MutedText("The money goes into this account:")
                        AccountChoice(liquidAccounts, pledgeAccountId) { pledgeAccountId = it; pledgeError = null }
                        MutedText("The asset is marked as pledged. The loan is recorded as a liability.")
                        pledgeError?.let { Text(it, color = ExpenseRed) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val draft = AssetPledgeDraft(
                            lender = lenderText,
                            sanctionedMinor = parseRupees(sanctionedText),
                            feeMinor = parseRupees(feeText),
                            accountId = pledgeAccountId,
                            ratePct = rateText.trim().toDoubleOrNull() ?: -1.0,
                            startDate = pledgeStart,
                        )
                        val problem = pledgeProblem(draft)
                        if (problem != null) {
                            pledgeError = problem
                            return@TextButton
                        }
                        onPledge(draft)
                        showPledge = false
                    }) { Text("Pledge") }
                },
                dismissButton = { TextButton(onClick = { showPledge = false }) { Text("Cancel") } },
            )
        }
        if (showRepay && pledge != null) {
            AlertDialog(
                onDismissRequest = { showRepay = false },
                title = { Text("Record repayment") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MutedText("Still owed: ${formatInr(pledge.outstandingMinor)}")
                        DateField(
                            label = "Payment date",
                            value = repayDate,
                            onChange = { repayDate = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = principalText,
                            onValueChange = { principalText = it; repayError = null },
                            label = { Text("Principal repaid (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = interestText,
                            onValueChange = { interestText = it; repayError = null },
                            label = { Text("Interest paid (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MutedText("Paid from:")
                        AccountChoice(liquidAccounts, repayAccountId) { repayAccountId = it; repayError = null }
                        MutedText("Principal reduces the loan. Interest is booked as an expense.")
                        repayError?.let { Text(it, color = ExpenseRed) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val draft = PledgeRepaymentDraft(
                            date = repayDate,
                            principalMinor = parseRupees(principalText),
                            interestMinor = parseRupees(interestText),
                            accountId = repayAccountId,
                        )
                        val balance = liquidAccounts.firstOrNull { it.account.id == repayAccountId }?.balanceMinor ?: 0L
                        val problem = repaymentProblem(draft, pledge.outstandingMinor, balance)
                        if (problem != null) {
                            repayError = problem
                            return@TextButton
                        }
                        onRepay(draft)
                        showRepay = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showRepay = false }) { Text("Cancel") } },
            )
        }
        workings.returns?.let { r ->
            AppCard {
                Text("Return", fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("In total")
                    Text(pctText(r.total), fontWeight = FontWeight.SemiBold, color = if (r.total < 0) ExpenseRed else IncomeGreen)
                }
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("A year")
                    Text(pctText(r.annual), fontWeight = FontWeight.SemiBold, color = if ((r.annual ?: 0.0) < 0) ExpenseRed else IncomeGreen)
                }
                r.note?.let { MutedText(it) }
            }
        }
        if (showRevalue) {
            val newMinor = parseRupees(newValueText)
            val bookValue = workings.value ?: 0L
            val delta = newMinor - bookValue
            AlertDialog(
                onDismissRequest = { showRevalue = false },
                title = { Text("Update value") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateField(
                            label = "Valuation date",
                            value = valuationDate,
                            onChange = { valuationDate = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newValueText,
                            onValueChange = {
                                newValueText = it
                                revalueError = null
                            },
                            label = { Text("New market value (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MutedText("Current book value: ${workings.value?.let { formatInr(it) } ?: "Not valued"}")
                        if (newValueText.isNotBlank()) {
                            Text(
                                "Gain or loss: " + (if (delta < 0L) "−" else "+") + formatInr(kotlin.math.abs(delta)),
                                fontWeight = FontWeight.SemiBold,
                                color = if (delta < 0L) ExpenseRed else IncomeGreen,
                            )
                        }
                        MutedText("This is not cash. No bank or cash balance changes.")
                        revalueError?.let { Text(it, color = ExpenseRed) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newValueText.isBlank()) {
                            revalueError = "Enter the new market value."
                            return@TextButton
                        }
                        onRevalue(newMinor, valuationDate)
                        showRevalue = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showRevalue = false }) { Text("Cancel") } },
            )
        }
        AppCard {
            Text("Workings", fontWeight = FontWeight.SemiBold)
            workings.rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(row.label, fontWeight = if (row.total) FontWeight.SemiBold else FontWeight.Normal)
                    Text(
                        row.amount?.let { formatInr(it) } ?: "Not valued",
                        color = if (row.minus) ExpenseRed else Color.Unspecified,
                    )
                }
            }
        }
    }
}

/** A row of account chips; the selected one is highlighted. */
@Composable
fun AccountChoice(accounts: List<AccountWithBalance>, selectedId: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        accounts.forEach { row ->
            FilterChip(
                selected = row.account.id == selectedId,
                onClick = { onSelect(row.account.id) },
                label = { Text(row.account.name) },
            )
        }
    }
}

/**
 * Shows the account an item was paid from. Items added before that was kept get a one-time
 * "record paying account" step, which takes the cost out of that account, dated when the item was added.
 */
@Composable
fun PaidFromSection(
    cost: Long,
    paidFromName: String?,
    accounts: List<AccountWithBalance>,
    onLink: (String) -> Unit,
    /** True for money that comes in, such as a loan, rather than money that goes out. */
    incoming: Boolean = false,
) {
    var showLink by remember { mutableStateOf(false) }
    var linkAccountId by remember { mutableStateOf("") }
    val liquidAccounts = accounts.filter {
        it.account.type != AccountType.SECURITY_DEPOSIT.name && it.account.type != AccountType.DEMAT_CASH.name
    }
    AppCard {
        if (paidFromName != null) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Paid from")
                Text(paidFromName, fontWeight = FontWeight.SemiBold)
            }
        } else {
            MutedText(
                if (incoming) "Paid into: not recorded yet. Recording it adds the loan to that account's balance."
                else "Paid from: not recorded yet. Recording it takes the cost out of that account's balance.",
            )
            OutlinedButton(
                onClick = {
                    linkAccountId = liquidAccounts.firstOrNull()?.account?.id ?: ""
                    showLink = true
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = cost > 0L,
            ) { Text("Record paying account") }
        }
    }
    if (showLink) {
        AlertDialog(
            onDismissRequest = { showLink = false },
            title = { Text("Record paying account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccountChoice(liquidAccounts, linkAccountId) { linkAccountId = it }
                    MutedText(
                        if (incoming) "This adds ${formatInr(cost)} to the chosen account, dated when the loan started."
                        else "This takes ${formatInr(cost)} out of the chosen account, dated when the item was added.",
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (linkAccountId.isBlank()) return@TextButton
                    onLink(linkAccountId)
                    showLink = false
                }) { Text("Record") }
            },
            dismissButton = { TextButton(onClick = { showLink = false }) { Text("Cancel") } },
        )
    }
}

