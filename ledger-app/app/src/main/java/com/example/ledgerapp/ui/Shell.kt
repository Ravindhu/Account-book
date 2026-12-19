package com.example.ledgerapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ledgerapp.assets.AssetType
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.AssetEntity
import com.example.ledgerapp.data.AssetPledgeInfo
import com.example.ledgerapp.data.PledgeRepaymentEntity
import com.example.ledgerapp.assets.AssetPledgeDraft
import com.example.ledgerapp.assets.PledgeRepaymentDraft
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.BusinessTransferEntity
import com.example.ledgerapp.data.BusinessValuationEntity
import com.example.ledgerapp.business.summarizeBusiness
import com.example.ledgerapp.data.RecurringEntity
import com.example.ledgerapp.recurring.WealthTarget
import com.example.ledgerapp.recurring.DueItem
import com.example.ledgerapp.recurring.RecurringDraft
import com.example.ledgerapp.recurring.dueItems
import com.example.ledgerapp.recurring.netPerMonthMinor
import com.example.ledgerapp.data.BudgetEntity
import com.example.ledgerapp.data.ObligationEntity
import com.example.ledgerapp.budgets.budgetRows
import com.example.ledgerapp.reminders.buildReminders
import com.example.ledgerapp.obligations.ObligationDraft
import java.time.YearMonth
import com.example.ledgerapp.data.PfEntity
import com.example.ledgerapp.data.SymbolPriceEntity
import com.example.ledgerapp.data.TradeEntity
import com.example.ledgerapp.data.BusinessEntity
import com.example.ledgerapp.data.InstallmentEntity
import com.example.ledgerapp.data.SubCategoryEntity
import com.example.ledgerapp.networth.NetWorthReport
import com.example.ledgerapp.trading.holdingsOf
import com.example.ledgerapp.data.LoanEntity
import com.example.ledgerapp.data.BorrowerEntity
import com.example.ledgerapp.borrowers.borrowerRows
import com.example.ledgerapp.borrowers.repaymentOutstanding
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.data.PledgePaymentEntity
import com.example.ledgerapp.inventory.InventoryKind
import com.example.ledgerapp.data.EntryAttachmentEntity
import com.example.ledgerapp.data.ChitInstalmentEntity
import com.example.ledgerapp.data.ChitStageEntity
import com.example.ledgerapp.chits.analyseAuction
import com.example.ledgerapp.chits.pctText
import com.example.ledgerapp.reminders.ReminderTarget
import com.example.ledgerapp.data.EntryRow
import java.time.LocalDate

sealed class Route {
    data object Tabs : Route()
    data class Breakdown(val kind: String) : Route()
    data object NetWorthSummary : Route()
    data object AssetSummary : Route()
    data object YearlySummary : Route()
    data class CategoryEntries(val kind: String, val category: String) : Route()
    data class Pick(val kind: String) : Route()
    data class Form(val kind: String, val category: String) : Route()
    /** Editing an existing entry; [back] is the screen to return to afterwards. */
    data class EditEntry(val entry: EntryRow, val back: Route) : Route()
    data class Coming(val title: String, val body: String) : Route()
    data object Assets : Route()
    data object AssetPick : Route()
    data class AssetNew(val type: AssetType) : Route()
    data class AssetDetail(val id: String) : Route()
    data object Inventory : Route()
    data class InvNew(val kind: InventoryKind) : Route()
    data class InvDetail(val id: String) : Route()
    data object Pledges : Route()
    data object PledgeNew : Route()
    data object Borrowers : Route()
    data object BorrowerNew : Route()
    data class BorrowerDetail(val id: String) : Route()
    data class BorrowerArchive(val id: String) : Route()
    data class BorrowerLoanNew(val id: String) : Route()
    data object Chits : Route()
    data object ChitNew : Route()
    data class ChitDetail(val id: String) : Route()
    data class ChitEdit(val id: String) : Route()
    data class ChitPrize(val id: String) : Route()
    data object Pf : Route()
    data object PfNew : Route()
    data object Trading : Route()
    data object TradeNew : Route()
    data object Business : Route()
    data class BusinessTransferNew(val businessId: String) : Route()
    data class BusinessValuationNew(val businessId: String) : Route()
    data class BusinessDetail(val id: String) : Route()
    data object BusinessNew : Route()
    data object FullNetWorth : Route()
    data object AdjustingEntries : Route()
    data object Installments : Route()
    data object InstallmentNew : Route()
    data class SubCategories(val kind: String, val category: String) : Route()
    data class LoanWriteOff(val loanId: String, val borrowerId: String) : Route()
    data object Recurring : Route()
    data object RecurringNew : Route()
    data object Budgets : Route()
    data object BudgetNew : Route()
    data object Obligations : Route()
    data object ObligationNew : Route()
    data class ObligationEdit(val obligation: ObligationEntity) : Route()
    data object Reminders : Route()
    data object Backup : Route()
    data object Settings : Route()
    data object Categories : Route()
    data class PledgeRelease(val pledge: PledgeEntity) : Route()
    data object NewCategory : Route()
}

enum class AppTab(val label: String, val glyph: String) {
    HOME("Home", "⌂"),
    ACCOUNTS("Accounts", "▤"),
    ADD("Add", "+"),
    WEALTH("Wealth", "◈"),
    MORE("More", "⋮"),
}

val COMING_MORE = emptyList<String>()

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("‹ Back", color = Teal) }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** Where a reminder's tap leads. */
private fun ReminderTarget.toRoute(obligations: List<ObligationEntity>, pledges: List<PledgeEntity>): Route = when (this) {
    is ReminderTarget.Obligation -> obligations.firstOrNull { it.id == id }?.let { Route.ObligationEdit(it) } ?: Route.Obligations
    is ReminderTarget.Pledge -> pledges.firstOrNull { it.id == id }?.let { Route.PledgeRelease(it) } ?: Route.Pledges
    is ReminderTarget.Item -> Route.InvDetail(id)
    is ReminderTarget.Chit -> Route.ChitDetail(id)
    is ReminderTarget.Borrower -> Route.BorrowerDetail(id)
    ReminderTarget.Pledges -> Route.Pledges
    ReminderTarget.Obligations -> Route.Obligations
    ReminderTarget.Recurring -> Route.Recurring
    ReminderTarget.Inventory -> Route.Inventory
}

@Composable
fun AppShell(
    accounts: List<AccountWithBalance>,
    entries: List<EntryRow>,
    period: PeriodState,
    netWorthMinor: Long,
    report: NetWorthReport?,
    businesses: List<BusinessEntity>,
    onSaveBusiness: (String) -> Unit,
    installments: List<InstallmentEntity>,
    onSaveInstallment: (Map<String, String>) -> Unit,
    onPayInstallment: (InstallmentEntity) -> Unit,
    onDeleteInstallment: (String) -> Unit,
    subCategories: List<SubCategoryEntity>,
    onSaveSubCategory: (String, String) -> Unit,
    onDeleteSubCategory: (String) -> Unit,
    onWriteOffLoan: (String, Map<String, String>) -> Unit,
    accountsContent: @Composable () -> Unit,
    assets: List<AssetEntity>,
    onSaveAsset: (AssetType, String, Map<String, String>, String?) -> Unit,
    onLinkAssetPurchase: (AssetEntity, String) -> Unit,
    onSellAsset: (AssetEntity, String, String) -> Unit,
    inventory: List<InventoryEntity>,
    pledges: List<PledgeEntity>,
    pledgePayments: List<PledgePaymentEntity>,
    borrowers: List<BorrowerEntity>,
    loans: List<LoanEntity>,
    onSaveBorrower: (Map<String, String>) -> Unit,
    onSaveLoan: (String, Map<String, String>) -> Unit,
    onRepay: (String, String, String) -> Unit,
    onArchive: (String, String) -> Unit,
    onReopen: (String) -> Unit,
    chits: List<ChitEntity>,
    onSaveChit: (Map<String, String>) -> Unit,
    pfAccounts: List<PfEntity>,
    onSavePf: (Map<String, String>) -> Unit,
    onAdjustPf: (String, String, Boolean, String?) -> Unit,
    trades: List<TradeEntity>,
    prices: List<SymbolPriceEntity>,
    onSaveTrade: (Map<String, String>) -> Unit,
    onSetPrice: (String, String) -> Unit,
    bizTransfers: List<BusinessTransferEntity>,
    bizValuations: List<BusinessValuationEntity>,
    onSaveTransfer: (Map<String, String>) -> Unit,
    onLinkBusinessTransfer: (BusinessTransferEntity, String) -> Unit,
    onSaveValuation: (Map<String, String>) -> Unit,
    recurring: List<RecurringEntity>,
    onSaveRecurring: (RecurringDraft) -> Unit,
    onConfirmRecurring: (DueItem) -> Unit,
    budgets: List<BudgetEntity>,
    onSaveBudget: (String, String) -> Unit,
    onDeleteBudget: (String) -> Unit,
    obligations: List<ObligationEntity>,
    onSaveObligation: (ObligationDraft) -> Unit,
    onPayObligation: (ObligationEntity) -> Unit,
    onSkipObligation: (ObligationEntity, String) -> Unit,
    backup: BackupUi,
    onDeleteObligation: (String) -> Unit,
    onReleasePledge: (String, Map<String, String>) -> Unit,
    autoLockMinutes: Int,
    onSetAutoLock: (Int) -> Unit,
    blockCapture: Boolean,
    onSetBlockCapture: (Boolean) -> Unit,
    lockOn: Boolean,
    onSetLock: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onSaveCategory: (CustomCategory) -> Unit,
    themeMode: ThemeMode,
    onSetTheme: (ThemeMode) -> Unit,
    onMarkChitPaid: (String) -> Unit,
    onRecordPrize: (String, Map<String, String>) -> Unit,
    onSetChitValue: (String, String) -> Unit,
    onDeleteChit: (String) -> Unit,
    onSaveInventory: (InventoryKind, String, Map<String, String>, String?) -> Unit,
    onLinkInventoryPurchase: (InventoryEntity, String) -> Unit,
    onSavePledge: (String, Map<String, String>) -> Unit,
    onLinkInventoryPledge: (PledgeEntity, String) -> Unit,
    entryAttachments: List<EntryAttachmentEntity>,
    chitInstalments: List<ChitInstalmentEntity>,
    chitStages: List<ChitStageEntity>,
    onEditChit: (String, Map<String, String>) -> Unit,
    onSetChitInstalment: (String, Int, Long?, String?) -> Unit,
    onSetChitStage: (String, Int, StageSave) -> Unit,
    onDeleteEntry: (EntryRow) -> Unit,
    onRevalueAsset: (AssetEntity, LocalDate, Long) -> Unit,
    assetPledges: List<AssetPledgeInfo>,
    pledgeRepayments: List<PledgeRepaymentEntity>,
    onPledgeAsset: (AssetEntity, AssetPledgeDraft) -> Unit,
    onRepayPledge: (AssetPledgeInfo, PledgeRepaymentDraft) -> Unit,
    /** Saves a new entry (editingId null) or replaces the entry with that id. */
    onSaveCategoryEntry: (editingId: String?, kind: String, save: EntrySave) -> Unit,
) {
    var tab by remember { mutableStateOf(AppTab.HOME) }
    var route by remember { mutableStateOf<Route>(Route.Tabs) }
    BackHandler(enabled = route != Route.Tabs) { route = Route.Tabs }

    val alertsToday = LocalDate.now()
    val chitAmounts: Map<String, Map<Int, Long>> = chitInstalments
        .groupBy { it.chitId }
        .mapValues { (_, rows) -> rows.associate { it.installment to it.amountMinor } }

    // Best MIRR across all chits, for the Home card: "Name · stage N · MIRR x%"
    val chitHomeLine = remember(chits, chitStages) { chits.mapNotNull { c ->
        analyseAuction(c, chitStages).filter { it.mirr != null }.maxByOrNull { it.mirr!! }?.let { c.name to it }
    }.maxByOrNull { it.second.mirr!! }?.let { (name, row) -> "$name · stage ${row.no} · MIRR ${pctText(row.mirr)}" } }

    val reminders = buildReminders(
        today = alertsToday,
        leadDays = AppSettings.leadDays.toLong(),
        obligations = obligations,
        recurringDues = dueItems(recurring, alertsToday),
        inventory = inventory,
        pledges = pledges,
        loans = loans,
        borrowers = borrowers,
        chits = chits,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (route == Route.Tabs) {
                AlertsBar(count = reminders.size, onAlerts = { route = Route.Reminders })
            }
        },
        bottomBar = {
            if (route == Route.Tabs) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    AppTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Text(item.glyph) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val current = route) {
                Route.Tabs -> when (tab) {
                    AppTab.HOME -> HomeContent(
                        accounts = accounts,
                        entries = entries,
                        period = period,
                        netWorthMinor = netWorthMinor,
                        report = report,
                        onOpenNetWorth = { route = Route.FullNetWorth },
                        onOpenFlow = { kind -> route = Route.Breakdown(kind) },
                        dueCount = dueItems(recurring, LocalDate.now()).size,
                        onReviewDue = { route = Route.Recurring },
                        onOpenEntry = { entry -> route = Route.EditEntry(entry, Route.Tabs) },
                        onDeleteEntry = onDeleteEntry,
                        chitLine = chitHomeLine,
                        onOpenChits = { route = Route.Chits },
                    )
                    AppTab.ACCOUNTS -> accountsContent()
                    AppTab.ADD -> AddPickScreen(onPick = { kind -> route = Route.Pick(kind) })
                    AppTab.WEALTH -> WealthScreen(
                        report = report,
                        onAssets = { route = Route.Assets },
                        onInventory = { route = Route.Inventory },
                        onPledges = { route = Route.Pledges },
                        onBorrowers = { route = Route.Borrowers },
                        onChits = { route = Route.Chits },
                        onPf = { route = Route.Pf },
                        onTrading = { route = Route.Trading },
                        onBusiness = { route = Route.Business },
                        onInstallments = { route = Route.Installments },
                    )
                    AppTab.MORE -> MoreScreen(
                        onBreakdown = { kind -> route = Route.Breakdown(kind) },
                        onNetWorthSummary = { route = Route.NetWorthSummary },
                        onAssetSummary = { route = Route.AssetSummary },
                        onYearlySummary = { route = Route.YearlySummary },
                        onRecurring = { route = Route.Recurring },
                        onBudgets = { route = Route.Budgets },
                        onObligations = { route = Route.Obligations },
                        onReminders = { route = Route.Reminders },
                        onBackup = { route = Route.Backup },
                        onSettings = { route = Route.Settings },
                        onCategories = { route = Route.Categories },
                        onNetWorth = { route = Route.FullNetWorth },
                        onAdjustingEntries = { route = Route.AdjustingEntries },
                        onComing = { title, body -> route = Route.Coming(title, body) },
                    )
                }
                is Route.Breakdown -> BreakdownScreen(
                    kind = current.kind,
                    entries = entries,
                    period = period,
                    onBack = { route = Route.Tabs },
                    onCategory = { category -> route = Route.CategoryEntries(current.kind, category) },
                )
                is Route.CategoryEntries -> CategoryEntriesScreen(
                    kind = current.kind,
                    category = current.category,
                    entries = entries,
                    period = period,
                    onBack = { route = Route.Breakdown(current.kind) },
                    onOpenEntry = { entry -> route = Route.EditEntry(entry, current) },
                    onDeleteEntry = onDeleteEntry,
                )
                is Route.Pick -> CategoryPickScreen(
                    kind = current.kind,
                    onPick = { category -> route = Route.Form(current.kind, category) },
                    onBack = { route = Route.Tabs },
                )
                is Route.Form -> CategoryFormScreen(
                    kind = current.kind,
                    category = current.category,
                    accounts = accounts,
                    onBack = { route = Route.Pick(current.kind) },
                    subCategories = subCategories.filter { it.parent == current.category }.map { it.name },
                    onSave = { save ->
                        onSaveCategoryEntry(null, current.kind, save)
                        tab = AppTab.HOME
                        route = Route.Tabs
                    },
                )
                is Route.EditEntry -> CategoryFormScreen(
                    kind = current.entry.kind,
                    category = categoryName(current.entry.categoryRef.orEmpty(), current.entry.kind),
                    accounts = accounts,
                    subCategories = subCategories
                        .filter { it.parent == categoryName(current.entry.categoryRef.orEmpty(), current.entry.kind) }
                        .map { it.name },
                    initial = current.entry,
                    existingPhotos = entryAttachments.filter { it.transactionId == current.entry.id },
                    onBack = { route = current.back },
                    onSave = { save ->
                        onSaveCategoryEntry(current.entry.id, current.entry.kind, save)
                        route = current.back
                    },
                )
                Route.NetWorthSummary -> NetWorthSummaryScreen(report = report, onBack = { route = Route.Tabs })
                Route.AssetSummary -> AssetSummaryScreen(report = report, onBack = { route = Route.Tabs })
                Route.YearlySummary -> YearlySummaryScreen(entries = entries, onBack = { route = Route.Tabs })
                Route.Assets -> AssetsScreen(
                    assets = assets,
                    onOpen = { id -> route = Route.AssetDetail(id) },
                    onAdd = { route = Route.AssetPick },
                    onBack = { route = Route.Tabs },
                )
                Route.AssetPick -> AssetPickScreen(
                    onPick = { type -> route = Route.AssetNew(type) },
                    onBack = { route = Route.Assets },
                )
                is Route.AssetNew -> AssetFormScreen(
                    type = current.type,
                    accounts = accounts,
                    onBack = { route = Route.AssetPick },
                    onSave = { name, values, paidFromId ->
                        onSaveAsset(current.type, name, values, paidFromId)
                        route = Route.Assets
                    },
                )
                is Route.AssetDetail -> {
                    val asset = assets.firstOrNull { it.id == current.id }
                    if (asset == null) {
                        ComingScreen("Asset", "This asset is no longer available.", onBack = { route = Route.Assets })
                    } else {
                        AssetDetailScreen(
                        asset = asset,
                        onBack = { route = Route.Assets },
                        onRevalue = { value, date -> onRevalueAsset(asset, date, value) },
                        pledge = assetPledges.firstOrNull { it.id == asset.pledgedLoanId },
                        repayments = pledgeRepayments.filter { r -> assetPledges.any { it.assetId == asset.id && it.id == r.pledgeId } },
                        accounts = accounts,
                        onPledge = { draft -> onPledgeAsset(asset, draft) },
                        onLinkPaidFrom = { accountId -> onLinkAssetPurchase(asset, accountId) },
                        onSell = { price, accountId -> onSellAsset(asset, price, accountId) },
                        onRepay = { draft -> assetPledges.firstOrNull { it.id == asset.pledgedLoanId }?.let { onRepayPledge(it, draft) } },
                    )
                    }
                }
                Route.Inventory -> InventoryScreen(
                    items = inventory,
                    pledges = pledges,
                    onOpen = { id -> route = Route.InvDetail(id) },
                    onAdd = { kind -> route = Route.InvNew(kind) },
                    onPledges = { route = Route.Pledges },
                    onBack = { route = Route.Tabs },
                )
                is Route.InvNew -> InventoryFormScreen(
                    kind = current.kind,
                    accounts = accounts,
                    onBack = { route = Route.Inventory },
                    onSave = { name, values, paidFromId ->
                        onSaveInventory(current.kind, name, values, paidFromId)
                        route = Route.Inventory
                    },
                )
                is Route.InvDetail -> {
                    val item = inventory.firstOrNull { it.id == current.id }
                    if (item == null) {
                        ComingScreen("Item", "This item is no longer available.", onBack = { route = Route.Inventory })
                    } else {
                        InventoryDetailScreen(
                            item = item,
                            pledges = pledges,
                            pledgePayments = pledgePayments,
                            accounts = accounts,
                            onLinkPaidFrom = { accountId -> onLinkInventoryPurchase(item, accountId) },
                            onBack = { route = Route.Inventory },
                        )
                    }
                }
                Route.Pledges -> PledgesScreen(
                    items = inventory,
                    pledges = pledges,
                    pledgePayments = pledgePayments,
                    accounts = accounts,
                    onLinkPaidFrom = onLinkInventoryPledge,
                    onNew = { route = Route.PledgeNew },
                    onRelease = { pledge -> route = Route.PledgeRelease(pledge) },
                    onBack = { route = Route.Tabs },
                )
                Route.PledgeNew -> PledgeFormScreen(
                    accounts = accounts,
                    items = inventory.filter { item -> pledges.none { it.itemId == item.id } },
                    onBack = { route = Route.Pledges },
                    onSave = { lender, values ->
                        onSavePledge(lender, values)
                        route = Route.Pledges
                    },
                )
                Route.Borrowers -> BorrowersScreen(
                    rows = borrowerRows(borrowers, loans),
                    onOpen = { id -> route = Route.BorrowerDetail(id) },
                    onAdd = { route = Route.BorrowerNew },
                    onBack = { route = Route.Tabs },
                )
                Route.BorrowerNew -> BorrowerFormScreen(
                    accounts = accounts,
                    onBack = { route = Route.Borrowers },
                    onSave = { values ->
                        onSaveBorrower(values)
                        route = Route.Borrowers
                    },
                )
                is Route.BorrowerDetail -> {
                    val row = borrowerRows(borrowers, loans).firstOrNull { it.id == current.id }
                    if (row == null) {
                        ComingScreen("Borrower", "This person is no longer available.", onBack = { route = Route.Borrowers })
                    } else {
                        BorrowerDetailScreen(
                            row = row,
                            loans = loans.filter { it.borrowerId == row.id }.sortedByDescending { it.createdAt },
                            onRepay = onRepay,
                            accounts = accounts,
                            onWriteOff = { loanId -> route = Route.LoanWriteOff(loanId, current.id) },
                            onGiveAgain = { route = Route.BorrowerLoanNew(row.id) },
                            onArchive = { route = Route.BorrowerArchive(row.id) },
                            onReopen = { onReopen(row.id) },
                            onBack = { route = Route.Borrowers },
                        )
                    }
                }
                is Route.BorrowerLoanNew -> {
                    val name = borrowers.firstOrNull { it.id == current.id }?.name.orEmpty()
                    LoanFormScreen(
                        name = name,
                        accounts = accounts,
                        onBack = { route = Route.BorrowerDetail(current.id) },
                        onSave = { values ->
                            onSaveLoan(current.id, values)
                            route = Route.BorrowerDetail(current.id)
                        },
                    )
                }
                is Route.BorrowerArchive -> {
                    val name = borrowers.firstOrNull { it.id == current.id }?.name.orEmpty()
                    ArchiveFormScreen(
                        name = name,
                        onBack = { route = Route.BorrowerDetail(current.id) },
                        onSave = { reason ->
                            onArchive(current.id, reason)
                            route = Route.Borrowers
                        },
                    )
                }
                Route.Chits -> ChitsScreen(
                    chits = chits,
                    instalments = chitAmounts,
                    stages = chitStages,
                    onOpen = { id -> route = Route.ChitDetail(id) },
                    onAdd = { route = Route.ChitNew },
                    onBack = { route = Route.Tabs },
                )
                is Route.ChitEdit -> {
                    val chit = chits.firstOrNull { it.id == current.id }
                    if (chit == null) {
                        ComingScreen("Chit", "This chit is no longer available.", onBack = { route = Route.Chits })
                    } else {
                        ChitFormScreen(
                            initial = chit,
                            onBack = { route = Route.ChitDetail(chit.id) },
                            onSave = { values ->
                                onEditChit(chit.id, values)
                                route = Route.ChitDetail(chit.id)
                            },
                        )
                    }
                }
                Route.ChitNew -> ChitFormScreen(
                    onBack = { route = Route.Chits },
                    onSave = { values ->
                        onSaveChit(values)
                        route = Route.Chits
                    },
                )
                is Route.ChitDetail -> {
                    val chit = chits.firstOrNull { it.id == current.id }
                    if (chit == null) {
                        ComingScreen("Chit", "This chit is no longer available.", onBack = { route = Route.Chits })
                    } else {
                        ChitDetailScreen(
                            chit = chit,
                            amounts = chitAmounts[chit.id].orEmpty(),
                            stages = chitStages,
                            onSaveStage = { n, save -> onSetChitStage(chit.id, n, save) },
                            onMarkPaid = { onMarkChitPaid(chit.id) },
                            onRecordPrize = { route = Route.ChitPrize(chit.id) },
                            onSetCurrentValue = { text -> onSetChitValue(chit.id, text) },
                            onDelete = { onDeleteChit(chit.id); route = Route.Chits },
                            onEdit = { route = Route.ChitEdit(chit.id) },
                            onSetInstalment = { n, minor, accountId -> onSetChitInstalment(chit.id, n, minor, accountId) },
                            accounts = accounts,
                            onBack = { route = Route.Chits },
                        )
                    }
                }
                is Route.ChitPrize -> {
                    val chit = chits.firstOrNull { it.id == current.id }
                    if (chit == null) {
                        ComingScreen("Chit", "This chit is no longer available.", onBack = { route = Route.Chits })
                    } else {
                        PrizeFormScreen(
                            chit = chit,
                            accounts = accounts,
                            onBack = { route = Route.ChitDetail(chit.id) },
                            onSave = { values ->
                                onRecordPrize(chit.id, values)
                                route = Route.ChitDetail(chit.id)
                            },
                        )
                    }
                }
                Route.Pf -> PfScreen(
                    accounts = pfAccounts,
                    cashAccounts = accounts,
                    onAdd = { route = Route.PfNew },
                    onAdjust = onAdjustPf,
                    onBack = { route = Route.Tabs },
                )
                Route.PfNew -> PfFormScreen(
                    onBack = { route = Route.Pf },
                    onSave = { values ->
                        onSavePf(values)
                        route = Route.Pf
                    },
                )
                Route.Trading -> TradingScreen(
                    holdings = holdingsOf(trades, prices.associate { it.symbol to it.priceMinor }),
                    trades = trades,
                    dematAccounts = accounts.filter { it.account.type == AccountType.DEMAT_CASH.name },
                    onSetPrice = onSetPrice,
                    onRecordTrade = { route = Route.TradeNew },
                    onBack = { route = Route.Tabs },
                )
                Route.TradeNew -> TradeFormScreen(
                    accountNames = accounts.filter { it.account.currency == "INR" }.map { it.account.name },
                    onBack = { route = Route.Trading },
                    onSave = { values ->
                        onSaveTrade(values)
                        route = Route.Trading
                    },
                )
                Route.Business -> BusinessListScreen(
                    businesses = businesses,
                    summaries = businesses.associate { b ->
                        b.id to summarizeBusiness(
                            bizTransfers.filter { it.businessId == b.id },
                            bizValuations.filter { it.businessId == b.id },
                        )
                    },
                    onOpen = { id -> route = Route.BusinessDetail(id) },
                    onAdd = { route = Route.BusinessNew },
                    onBack = { route = Route.Tabs },
                )
                Route.BusinessNew -> BusinessNameScreen(
                    onBack = { route = Route.Business },
                    onSave = { name ->
                        onSaveBusiness(name)
                        route = Route.Business
                    },
                )
                is Route.BusinessDetail -> {
                    val business = businesses.firstOrNull { it.id == current.id }
                    if (business == null) {
                        ComingScreen("Business", "This business is no longer available.", onBack = { route = Route.Business })
                    } else {
                        val transfers = bizTransfers.filter { it.businessId == business.id }
                        val valuations = bizValuations.filter { it.businessId == business.id }
                        BusinessScreen(
                            name = business.name,
                            summary = summarizeBusiness(transfers, valuations),
                            transfers = transfers,
                            valuations = valuations,
                            onAddTransfer = { route = Route.BusinessTransferNew(business.id) },
                            onAddValuation = { route = Route.BusinessValuationNew(business.id) },
                            accounts = accounts,
                            onLinkTransfer = onLinkBusinessTransfer,
                            onBack = { route = Route.Business },
                        )
                    }
                }
                is Route.BusinessTransferNew -> TransferFormScreen(
                    accounts = accounts,
                    onBack = { route = Route.BusinessDetail(current.businessId) },
                    onSave = { values ->
                        onSaveTransfer(values + ("businessId" to current.businessId))
                        route = Route.BusinessDetail(current.businessId)
                    },
                )
                is Route.BusinessValuationNew -> ValuationFormScreen(
                    onBack = { route = Route.BusinessDetail(current.businessId) },
                    onSave = { values ->
                        onSaveValuation(values + ("businessId" to current.businessId))
                        route = Route.BusinessDetail(current.businessId)
                    },
                )
                Route.FullNetWorth -> NetWorthReportScreen(report = report, onBack = { route = Route.Tabs })
                Route.AdjustingEntries -> AdjustingEntryScreen(entries = entries, accounts = accounts, onBack = { route = Route.Tabs })
                Route.Installments -> InstallmentsScreen(
                    plans = installments,
                    onAdd = { route = Route.InstallmentNew },
                    onPay = onPayInstallment,
                    onDelete = onDeleteInstallment,
                    onBack = { route = Route.Tabs },
                )
                Route.InstallmentNew -> InstallmentFormScreen(
                    accountNames = accounts.filter { it.account.currency == "INR" }.map { it.account.name },
                    categoryNames = categoriesFor("EXPENSE"),
                    onBack = { route = Route.Installments },
                    onSave = { values ->
                        onSaveInstallment(values)
                        route = Route.Installments
                    },
                )
                is Route.SubCategories -> SubCategoriesScreen(
                    parent = current.category,
                    subs = subCategories.filter { it.parent == current.category },
                    onAdd = { name -> onSaveSubCategory(current.category, name) },
                    onDelete = onDeleteSubCategory,
                    onBack = { route = Route.Categories },
                )
                is Route.LoanWriteOff -> WriteOffFormScreen(
                    onBack = { route = Route.BorrowerDetail(current.borrowerId) },
                    onSave = { values ->
                        onWriteOffLoan(current.loanId, values)
                        route = Route.BorrowerDetail(current.borrowerId)
                    },
                )
                Route.Recurring -> RecurringScreen(
                    rules = recurring,
                    dues = dueItems(recurring, LocalDate.now()),
                    accounts = accounts,
                    netPerMonthMinor = netPerMonthMinor(recurring, LocalDate.now()),
                    onConfirm = onConfirmRecurring,
                    onAdd = { route = Route.RecurringNew },
                    onBack = { route = Route.Tabs },
                )
                Route.RecurringNew -> RecurringFormScreen(
                    accounts = accounts,
                    subCategories = subCategories,
                    wealthTargets = pfAccounts.map { WealthTarget("EXTERNAL:PF:${it.id}", "PF · ${it.kind}") } +
                        businesses.map { WealthTarget("EXTERNAL:BUSINESS:${it.id}", it.name) },
                    onBack = { route = Route.Recurring },
                    onSave = { draft ->
                        onSaveRecurring(draft)
                        route = Route.Recurring
                    },
                )
                Route.Budgets -> BudgetScreen(
                    rows = budgetRows(budgets, entries, YearMonth.now()),
                    onAdd = { route = Route.BudgetNew },
                    onRemove = onDeleteBudget,
                    onBack = { route = Route.Tabs },
                )
                Route.BudgetNew -> BudgetFormScreen(
                    categories = categoriesFor("EXPENSE"),
                    onBack = { route = Route.Budgets },
                    onSave = { category, amountText ->
                        onSaveBudget(category, amountText)
                        route = Route.Budgets
                    },
                )
                Route.Obligations -> ObligationsScreen(
                    obligations = obligations,
                    accounts = accounts,
                    today = LocalDate.now(),
                    onPay = onPayObligation,
                    onSkip = onSkipObligation,
                    onEdit = { obligation -> route = Route.ObligationEdit(obligation) },
                    onAdd = { route = Route.ObligationNew },
                    onBack = { route = Route.Tabs },
                )
                Route.ObligationNew -> ObligationFormScreen(
                    accounts = accounts,
                    onBack = { route = Route.Obligations },
                    onSave = { draft ->
                        onSaveObligation(draft)
                        route = Route.Obligations
                    },
                )
                Route.Reminders -> ReminderScreen(
                    reminders = reminders,
                    leadDays = AppSettings.leadDays,
                    onBack = { route = Route.Tabs },
                    onOpen = { reminder -> reminder.target?.let { route = it.toRoute(obligations, pledges) } },
                )
                Route.Backup -> BackupScreen(
                    backup = backup,
                    onBack = { route = Route.Tabs },
                )
                Route.Settings -> SettingsScreen(
                    lockOn = lockOn,
                    onSetLock = onSetLock,
                    onLockNow = onLockNow,
                    themeMode = themeMode,
                    onSetTheme = onSetTheme,
                    autoLockMinutes = autoLockMinutes,
                    onSetAutoLock = onSetAutoLock,
                    blockCapture = blockCapture,
                    onSetBlockCapture = onSetBlockCapture,
                    onBack = { route = Route.Tabs },
                )
                Route.Categories -> CategoriesScreen(
                    onNew = { route = Route.NewCategory },
                    onOpen = { kind, category -> route = Route.CategoryEntries(kind, category) },
                    onSubs = { kind, category -> route = Route.SubCategories(kind, category) },
                    onBack = { route = Route.Tabs },
                )
                Route.NewCategory -> NewCategoryScreen(
                    onBack = { route = Route.Categories },
                    onSave = { category ->
                        onSaveCategory(category)
                        route = Route.Categories
                    },
                )
                is Route.ObligationEdit -> ObligationFormScreen(
                    accounts = accounts,
                    initial = current.obligation,
                    onBack = { route = Route.Obligations },
                    onSave = { draft ->
                        onSaveObligation(draft)
                        route = Route.Obligations
                    },
                    onDelete = { id ->
                        onDeleteObligation(id)
                        route = Route.Obligations
                    },
                )
                is Route.PledgeRelease -> PledgeReleaseScreen(
                    onBack = { route = Route.Pledges },
                    onSave = { values ->
                        onReleasePledge(current.pledge.id, values)
                        route = Route.Pledges
                    },
                )
                is Route.Coming -> ComingScreen(
                    title = current.title,
                    body = current.body,
                    onBack = { route = Route.Tabs },
                )
            }
        }
    }
}

@Composable
fun WealthScreen(
    report: NetWorthReport?,
    onAssets: () -> Unit,
    onInventory: () -> Unit,
    onPledges: () -> Unit,
    onBorrowers: () -> Unit,
    onChits: () -> Unit,
    onPf: () -> Unit,
    onTrading: () -> Unit,
    onBusiness: () -> Unit,
    onInstallments: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Wealth", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        AppCard {
            Text("Net worth", fontWeight = FontWeight.SemiBold)
            Text(
                report?.let { formatInr(it.netWorthMinor) } ?: "–",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            MutedText("Every instrument you hold, lend, borrow or owe.")
        }
        LinkList(
            listOf(
                "Chit funds" to onChits,
                "Assets" to onAssets,
                "Inventory and real estate" to onInventory,
                "PF (EPF, PPF, VPF)" to onPf,
                "Portfolio (equity and demat)" to onTrading,
                "Business transfers" to onBusiness,
                "Pledges" to onPledges,
                "Borrowers and loans" to onBorrowers,
                "EMI plans" to onInstallments,
            ),
        )
    }
}

@Composable
fun MoreScreen(
    onBreakdown: (String) -> Unit,
    onNetWorthSummary: () -> Unit,
    onAssetSummary: () -> Unit,
    onYearlySummary: () -> Unit,
    onRecurring: () -> Unit,
    onBudgets: () -> Unit,
    onObligations: () -> Unit,
    onReminders: () -> Unit,
    onBackup: () -> Unit,
    onSettings: () -> Unit,
    onCategories: () -> Unit,
    onNetWorth: () -> Unit,
    onAdjustingEntries: () -> Unit,
    onComing: (String, String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("More", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        LinkList(
            listOf(
                "Net worth summary" to onNetWorthSummary,
                "Asset summary" to onAssetSummary,
                "Yearly summary" to onYearlySummary,
                "Money in breakdown" to { onBreakdown("INCOME") },
                "Money out breakdown" to { onBreakdown("EXPENSE") },
                "Full net worth report" to onNetWorth,
                "Adjusting entry report" to onAdjustingEntries,
            ),
        )
        Text("Other", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        LinkList(
            listOf(
                "Recurring entries" to onRecurring,
                "Budgets" to onBudgets,
                "Obligations (due dates)" to onObligations,
                "Reminders" to onReminders,
                "Backup and restore" to onBackup,
                "Settings" to onSettings,
                "Categories" to onCategories,
            ),
        )
        LinkList(
            COMING_MORE.map { title ->
                title to { onComing(title, "This section is not in this build yet.") }
            },
        )
    }
}

@Composable
fun ComingScreen(title: String, body: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title, onBack)
        AppCard { MutedText(body) }
    }
}
