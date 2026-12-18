package com.example.ledgerapp.networth

import com.example.ledgerapp.assets.AssetType
import com.example.ledgerapp.assets.calcAsset
import com.example.ledgerapp.assets.decodeAssetFields
import com.example.ledgerapp.business.summarizeBusiness
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AssetEntity
import com.example.ledgerapp.data.AssetPledgeInfo
import com.example.ledgerapp.data.BorrowerEntity
import com.example.ledgerapp.data.BusinessEntity
import com.example.ledgerapp.data.BusinessTransferEntity
import com.example.ledgerapp.data.BusinessValuationEntity
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.data.FxPostingRow
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.LoanEntity
import com.example.ledgerapp.data.PfEntity
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.data.PledgePaymentEntity
import com.example.ledgerapp.data.TradeEntity
import com.example.ledgerapp.inventory.calcInventory
import com.example.ledgerapp.inventory.calcPledge
import com.example.ledgerapp.trading.holdingsOf
import com.example.ledgerapp.ui.inrMinor
import com.example.ledgerapp.ui.toInrMinor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Keys used by the include-in-net-worth switches on each module screen. */
object NetWorthModules {
    const val ACCOUNTS = "accounts"
    const val SECURITY = "security"
    const val TRADING = "trading"
    const val PF = "pf"
    const val ASSETS = "assets"
    const val INVENTORY = "inventory"
    const val BUSINESS = "business"
    const val BORROWERS = "borrowers"
    const val PLEDGES = "pledges"
    const val CHITS = "chits"
}

/** Everything the net worth figures are worked out from, as loaded from the database. */
data class NetWorthInput(
    val accounts: List<AccountWithBalance>,
    val foreign: List<FxPostingRow>,
    val entries: List<EntryRow>,
    val assets: List<AssetEntity>,
    val inventory: List<InventoryEntity>,
    val pledges: List<PledgeEntity>,
    val pledgePayments: List<PledgePaymentEntity> = emptyList(),
    /** Loans taken against assets. The asset stays in the assets total; the loan is a liability. */
    val assetPledges: List<AssetPledgeInfo> = emptyList(),
    /** Net paid into chit funds: instalments paid from accounts less prize money received. */
    val chitLedgerMinor: Long = 0L,
    /** Every posting to an account, for working out balances at earlier month ends. */
    val accountPostings: List<FxPostingRow> = emptyList(),
    val borrowers: List<BorrowerEntity>,
    val loans: List<LoanEntity>,
    val pf: List<PfEntity>,
    val trades: List<TradeEntity>,
    val prices: Map<String, Long>,
    val businesses: List<BusinessEntity>,
    val bizTransfers: List<BusinessTransferEntity>,
    val bizValuations: List<BusinessValuationEntity>,
)

/** One line of the full report. Liabilities carry a negative value. Amounts are paise. */
data class NetWorthModule(
    val key: String,
    val label: String,
    val group: String,
    val valueMinor: Long,
    val included: Boolean,
)

data class LiquidityPart(val label: String, val valueMinor: Long)

data class MonthPoint(
    val label: String,
    val netWorthMinor: Long,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

data class NetWorthReport(
    val modules: List<NetWorthModule>,
    /** Sum of the modules that are included in the summary. */
    val netWorthMinor: Long,
    val liquidityParts: List<LiquidityPart>,
    val liquidityMinor: Long,
    /** Last twelve months, oldest first. */
    val months: List<MonthPoint>,
    val accountsIncluded: Boolean,
)

/** Gold and silver not pledged are counted at this share of their value. */
const val GOLD_LIQUIDITY_PERCENT = 70L

fun netWorthReport(
    input: NetWorthInput,
    excluded: Set<String>,
    today: LocalDate = LocalDate.now(),
): NetWorthReport {
    val itemRows = input.inventory.map { calcInventory(it, today) }
    val valueById = itemRows.associateBy { it.id }
    val isSecurity: (AccountWithBalance) -> Boolean = { it.account.type == AccountType.SECURITY_DEPOSIT.name }
    val isDemat: (AccountWithBalance) -> Boolean = { it.account.type == AccountType.DEMAT_CASH.name }

    val accountsRaw = input.accounts.filterNot { isSecurity(it) || isDemat(it) }.sumOf { inrOf(it, input.foreign) }
    // Accounts switched off in their own settings are left out of the net worth total only.
    val accountsInNetWorth = input.accounts
        .filterNot { isSecurity(it) || isDemat(it) || !it.account.includeInNetWorth }
        .sumOf { inrOf(it, input.foreign) }
    val securityRaw = input.accounts.filter(isSecurity).sumOf { inrOf(it, input.foreign) }
    val dematCash = input.accounts.filter(isDemat).sumOf { inrOf(it, input.foreign) }
    val holdings = holdingsOf(input.trades, input.prices).sumOf { it.valueMinor ?: 0L }
    val tradingRaw = dematCash + holdings
    val pfRaw = input.pf.sumOf { it.balanceMinor }
    val assetsRaw = input.assets.sumOf { entity ->
        calcAsset(AssetType.valueOf(entity.type), decodeAssetFields(entity.fieldsJson), today).value ?: 0L
    }
    val inventoryRaw = itemRows.sumOf { it.value ?: 0L }
    val businessRaw = input.businesses.sumOf { b ->
        summarizeBusiness(
            input.bizTransfers.filter { it.businessId == b.id },
            input.bizValuations.filter { it.businessId == b.id },
        ).valueMinor
    }

    val directionOf = input.borrowers.associate { it.id to it.direction }
    val openLoans = input.loans.filter { it.status == "OPEN" }
    val lent = openLoans.filter { directionOf[it.borrowerId] == "LENT" }.sumOf { it.outstandingMinor }
    val owed = openLoans.filter { directionOf[it.borrowerId] == "BORROWED" }.sumOf { it.outstandingMinor }

    val activePledges = input.pledges.filterNot { decodeAssetFields(it.fieldsJson)["status"] == "RELEASED" }
    val pledgeOwed = activePledges.sumOf { calcPledge(it, itemRows, input.pledgePayments).principal }
    val assetPledgeOwed = input.assetPledges.filter { it.status == "OPEN" }.sumOf { it.outstandingMinor }
    val pledgedItemIds = activePledges.map { it.itemId }.toSet()

    fun module(key: String, label: String, group: String, value: Long) =
        NetWorthModule(key, label, group, value, included = key !in excluded)

    val modules = listOf(
        module(NetWorthModules.ACCOUNTS, "Bank, cash and wallet accounts", "Cash", accountsInNetWorth),
        module(NetWorthModules.SECURITY, "Security deposits", "Deposits", securityRaw),
        module(NetWorthModules.TRADING, "Demat cash and trading holdings", "Investments", tradingRaw),
        module(NetWorthModules.PF, "PF accounts", "Investments", pfRaw),
        module(NetWorthModules.ASSETS, "Assets (vehicles, deposits, investments)", "Assets", assetsRaw),
        module(NetWorthModules.INVENTORY, "Gold, property and other items", "Assets", inventoryRaw),
        module(NetWorthModules.BUSINESS, "Businesses", "Business", businessRaw),
        module(NetWorthModules.BORROWERS, "Money lent less money borrowed", "Lending", lent - owed),
        module(NetWorthModules.CHITS, "Chit funds (paid in, less prize, or current value)", "Investments", input.chitLedgerMinor),
        module(NetWorthModules.PLEDGES, "Pledge loans outstanding", "Liabilities", -(pledgeOwed + assetPledgeOwed)),
    )
    val netWorth = modules.filter { it.included }.sumOf { it.valueMinor }

    // Liquidity uses the raw values, so the switches above do not change it.
    val goldUnpledged = input.inventory
        .filter { it.kind == "GOLD" && it.id !in pledgedItemIds }
        .sumOf { valueById[it.id]?.value ?: 0L }
    val liquidityParts = listOf(
        LiquidityPart("Unpledged gold and silver at $GOLD_LIQUIDITY_PERCENT% of value", goldUnpledged * GOLD_LIQUIDITY_PERCENT / 100),
        LiquidityPart("Money lent and still to come back", lent),
        LiquidityPart("Broker account and trading holdings", tradingRaw),
        LiquidityPart("All bank account balances", accountsRaw),
    )
    val liquidity = liquidityParts.sumOf { it.valueMinor }

    val accountsIncluded = NetWorthModules.ACCOUNTS !in excluded
    val monthLabel = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH)
    val includedAccountIds = input.accounts
        .filterNot { isSecurity(it) || isDemat(it) || !it.account.includeInNetWorth }
        .map { it.account.id }
        .toSet()
    fun addedOn(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    fun boughtOn(asset: AssetEntity): LocalDate =
        decodeAssetFields(asset.fieldsJson)["start"]?.let { s -> runCatching { LocalDate.parse(s) }.getOrNull() }
            ?: addedOn(asset.createdAt)

    /**
     * Net worth at a past month end: today's figure, with later account movements undone, and with assets
     * and inventory valued as at that date. Items bought after that date are left out. Pledges, loans,
     * PF, trading holdings, chits and businesses are still taken at today's value.
     */
    fun netWorthAt(end: LocalDate): Long {
        val laterAccounts = if (accountsIncluded) {
            input.accountPostings
                .filter { LocalDate.parse(it.date).isAfter(end) && it.accountRef.removePrefix("ACCOUNT:") in includedAccountIds }
                .sumOf { row ->
                    val inr = toInrMinor(row.amountMinor, row.currency, row.fxRate)
                    if (row.side == "DEBIT") inr else -inr
                }
        } else 0L
        val assetsThen = input.assets
            .filter { !boughtOn(it).isAfter(end) }
            .sumOf { calcAsset(AssetType.valueOf(it.type), decodeAssetFields(it.fieldsJson), end).value ?: 0L }
        val assetsDelta = if (NetWorthModules.ASSETS in excluded) 0L else assetsThen - assetsRaw
        val inventoryThen = input.inventory
            .filter { !addedOn(it.createdAt).isAfter(end) }
            .sumOf { calcInventory(it, end).value ?: 0L }
        val inventoryDelta = if (NetWorthModules.INVENTORY in excluded) 0L else inventoryThen - inventoryRaw
        return netWorth - laterAccounts + assetsDelta + inventoryDelta
    }

    val months = (11 downTo 0).map { back ->
        val ym = YearMonth.from(today).minusMonths(back.toLong())
        val end = ym.atEndOfMonth()
        val inMonth = input.entries.filter { YearMonth.from(LocalDate.parse(it.date)) == ym }
        MonthPoint(
            label = ym.format(monthLabel),
            netWorthMinor = netWorthAt(end),
            incomeMinor = inMonth.filter { it.kind == "INCOME" }.sumOf { it.inrMinor },
            expenseMinor = inMonth.filter { it.kind == "EXPENSE" }.sumOf { it.inrMinor },
        )
    }

    return NetWorthReport(
        modules = modules,
        netWorthMinor = netWorth,
        liquidityParts = liquidityParts,
        liquidityMinor = liquidity,
        months = months,
        accountsIncluded = accountsIncluded,
    )
}

/**
 * INR value of an account. Foreign accounts are valued at the most recent rate typed for their currency,
 * so the value follows the latest exchange rate. Without any rate, each posting is counted at its own rate.
 */
private fun inrOf(account: AccountWithBalance, foreign: List<FxPostingRow>): Long {
    if (account.account.currency == "INR") return account.balanceMinor
    val currency = account.account.currency
    val latest = foreign
        .filter { it.currency == currency && !it.fxRate.isNullOrBlank() }
        .maxByOrNull { it.date }
        ?.fxRate
    if (latest != null) return toInrMinor(account.balanceMinor, currency, latest)
    val ref = "ACCOUNT:${account.account.id}"
    return foreign.filter { it.accountRef == ref }.sumOf { row ->
        val signed = if (row.side == "DEBIT") row.amountMinor else -row.amountMinor
        toInrMinor(signed, row.currency, row.fxRate)
    }
}
