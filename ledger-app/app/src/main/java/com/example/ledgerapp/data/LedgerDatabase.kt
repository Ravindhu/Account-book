package com.example.ledgerapp.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Update
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val currency: String,
    val openingDate: String,
    val sortOrder: Int,
    val createdAt: Long,
    /** Whether this account counts in the net worth total. */
    @ColumnInfo(defaultValue = "1") val includeInNetWorth: Boolean = true,
)

/** The amount actually paid for one instalment of a chit, when it differs from the monthly amount. */
@Entity(tableName = "chit_instalments", primaryKeys = ["chitId", "installment"])
data class ChitInstalmentEntity(
    val chitId: String,
    val installment: Int,
    val amountMinor: Long,
)

@Entity(tableName = "ledger_transactions")
data class LedgerTransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val description: String,
    val kind: String,
    val createdAt: Long,
    val fxRate: String? = null,
    /** The entry form's values and notes as JSON, so the entry can be opened for editing. Null for older entries. */
    val fieldsJson: String? = null,
)

/** A photo attached to an entry. The image file lives in app storage; this row points at it. */
@Entity(
    tableName = "entry_attachments",
    indices = [Index(value = ["transactionId"])],
)
data class EntryAttachmentEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val fileName: String,
    val createdAt: Long,
)

@Entity(
    tableName = "postings",
    foreignKeys = [
        ForeignKey(
            entity = LedgerTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
        ),
    ],
    indices = [
        Index(value = ["transactionId"]),
        Index(value = ["accountRef"]),
    ],
)
data class PostingEntity(
    @PrimaryKey val id: String,
    val transactionId: String,
    val accountRef: String,
    val side: String,
    val amountMinor: Long,
    val currency: String,
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val type: String,
    val name: String,
    val fieldsJson: String,
    val createdAt: Long,
    /** ACTIVE, PLEDGED (held as security for a loan) or SOLD. */
    @ColumnInfo(defaultValue = "ACTIVE") val status: String = "ACTIVE",
    /** The open pledge loan while the asset is PLEDGED. */
    val pledgedLoanId: String? = null,
    /** The account the asset was paid from. Null for assets added before this was recorded. */
    val paidFromAccountId: String? = null,
)

@Entity(tableName = "inventory")
data class InventoryEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val name: String,
    val fieldsJson: String,
    val createdAt: Long,
    /** The account the item was paid from. Null for items added before this was recorded. */
    val paidFromAccountId: String? = null,
)

@Entity(tableName = "pledges")
data class PledgeEntity(
    @PrimaryKey val id: String,
    val lender: String,
    val itemId: String,
    val fieldsJson: String,
    val createdAt: Long,
    /** The account the loan money went into, or null for loans made before that was recorded. */
    val paidFromAccountId: String? = null,
)

@Entity(tableName = "pledge_payments")
data class PledgePaymentEntity(
    @PrimaryKey val id: String,
    val pledgeId: String,
    val date: String,
    val amountMinor: Long,
    val interestPartMinor: Long,
    val principalPartMinor: Long,
    val penaltyPartMinor: Long,
    val ledgerTransactionId: String,
)

@Entity(tableName = "borrowers")
data class BorrowerEntity(
    @PrimaryKey val id: String,
    val direction: String,
    val name: String,
    val status: String,
    val archiveReason: String?,
    val createdAt: Long,
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String,
    val borrowerId: String,
    val principalMinor: Long,
    val outstandingMinor: Long,
    val rate: String,
    val startDate: String,
    val dueDate: String,
    val status: String,
    val createdAt: Long,
    /** Set when the loan is written off as not recoverable. */
    val writeOffDate: String? = null,
    val writeOffReason: String? = null,
)

@Entity(tableName = "chits")
data class ChitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val monthly: Long,
    val every: Int,
    val paid: Int,
    val total: Int,
    val prize: Long,
    val wonMonth: Int,
    val minBid: Double,
    val commPct: Double,
    val bidPct: Double?,
    val assumedBid: Double?,
    val createdAt: Long,
    /** Name of the organiser (foreman) who runs the chit. */
    val organiser: String? = null,
    /** Surrender or resale value, if known. Null means use the amount paid in, less prize received. */
    val currentValueMinor: Long? = null,
    /** Date of the first instalment. Later instalments fall due each period after it. */
    val startDate: String? = null,
    /** Auction analysis: MIRR finance rate, percent a year. */
    @ColumnInfo(defaultValue = "12.0") val borrowRatePct: Double = 12.0,
    /** Auction analysis: MIRR reinvestment rate, percent a year. */
    @ColumnInfo(defaultValue = "6.5") val reinvestRatePct: Double = 6.5,
    /** Auction analysis: lending rate on the net received, percent a year. */
    @ColumnInfo(defaultValue = "18.0") val lendRatePct: Double = 18.0,
    /** Auction analysis: return on reinvested lending interest, percent a year. */
    @ColumnInfo(defaultValue = "12.0") val lendReinvestPct: Double = 12.0,
    /** "flat" or "period" (see AuctionCalc.kt). Null means "period". */
    val paymentModel: String? = null,
    /** Auction analysis: step for the +/- buttons on a discount, in paise. */
    @ColumnInfo(defaultValue = "1000000") val tickSizeMinor: Long = 1_000_000L,
)

/**
 * One auction stage of a chit. Blank fields use the automatic value. Only the value typed last applies.
 * [locked] is no longer used since Finish was removed; it stays so the table schema does not change.
 */
@Entity(tableName = "chit_stages", primaryKeys = ["chitId", "stageNo"])
data class ChitStageEntity(
    val chitId: String,
    val stageNo: Int,
    /** Discount at this auction, in paise. Null means calculated from the minimum bid. */
    val discountMinor: Long?,
    /** Months left for the bid. Null means automatic from the gaps between auctions. */
    val monthsForBid: Int?,
    /** Amount paid each month for this stage, in paise. Net received = this × instalments. Null means not typed. */
    val instalmentOverrideMinor: Long?,
    @ColumnInfo(defaultValue = "0") val locked: Boolean = false,
    /** Months from the previous auction to this one. Null means the chit's default interval. */
    val gapMonths: Int? = null,
    /** Lending period in months, typed. Null means the automatic period. */
    val lendMonths: Int? = null,
)

@Entity(tableName = "pf_accounts")
data class PfEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val balanceMinor: Long,
    val maturity: String,
    val createdAt: Long,
)

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val side: String,
    val kind: String,
    val quantity: Double,
    val priceMinor: Long,
    val chargesMinor: Long,
    val tradeDate: String,
    val createdAt: Long,
)

@Entity(tableName = "symbol_prices")
data class SymbolPriceEntity(
    @PrimaryKey val symbol: String,
    val priceMinor: Long,
)

@Entity(tableName = "business_transfers")
data class BusinessTransferEntity(
    @PrimaryKey val id: String,
    val toName: String,
    val amountMinor: Long,
    val transferDate: String,
    val createdAt: Long,
    val businessId: String? = null,
    /** The account the money left, or null for transfers made before that was recorded. */
    val paidFromAccountId: String? = null,
)

@Entity(tableName = "business_valuations")
data class BusinessValuationEntity(
    @PrimaryKey val id: String,
    val amountMinor: Long,
    val valuationDate: String,
    val source: String,
    val createdAt: Long,
    val businessId: String? = null,
)

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

/** An instalment plan (EMI). Each paid instalment posts an expense; [paidCount] counts them. */
@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val accountId: String,
    val installmentMinor: Long,
    val totalCount: Int,
    val paidCount: Int,
    val startDate: String,
    val createdAt: Long,
)

/** A sub-category under a main category, for example Car > Diesel. */
@Entity(tableName = "sub_categories")
data class SubCategoryEntity(
    @PrimaryKey val id: String,
    val parent: String,
    val name: String,
    val createdAt: Long,
)

@Entity(tableName = "recurring_entries")
data class RecurringEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val name: String,
    val category: String,
    val accountId: String,
    val amountMinor: Long,
    val frequency: String,
    val startDate: String,
    val endDate: String?,
    val lastPostedDate: String?,
    val createdAt: Long,
    /** Notes copied onto each entry this rule posts. */
    @ColumnInfo(defaultValue = "") val notes: String = "",
    /** For transfers to an account: the account the money goes to. */
    val toAccountId: String? = null,
    /** For wealth entries: the ledger reference of the PF account or business. */
    val wealthRef: String? = null,
    /** The wealth item's name when the rule was saved. */
    val wealthLabel: String? = null,
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val category: String,
    val limitMinor: Long,
    val createdAt: Long,
)

@Entity(tableName = "obligations")
data class ObligationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amountMinor: Long,
    val cadence: String,
    val dueDate: String?,
    val accountId: String,
    val createdAt: Long,
)

@Entity(tableName = "obligation_events")
data class ObligationEventEntity(
    @PrimaryKey val id: String,
    val obligationId: String,
    val kind: String,
    val eventDate: String,
    val reason: String?,
    val createdAt: Long,
)

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val name: String,
    val kind: String,
    val fieldsJson: String,
    val createdAt: Long,
)

data class AccountWithBalance(
    @Embedded val account: AccountEntity,
    val balanceMinor: Long,
)

data class MonthlyCashFlow(
    val incomeMinor: Long,
    val expenseMinor: Long,
)

data class RecentEntry(
    val id: String,
    val description: String,
    val date: String,
    val kind: String,
    val amountMinor: Long,
    val currency: String,
)

data class EntryRow(
    val id: String,
    val description: String,
    val date: String,
    val kind: String,
    val amountMinor: Long,
    val currency: String,
    val categoryRef: String?,
    val fxRate: String?,
    val accountId: String = "",
    val fieldsJson: String? = null,
)

/** One posting of a transaction that touches an account, for the account's transaction list. */
data class AccountTxnRow(
    val id: String,
    val date: String,
    val description: String,
    val kind: String,
    /** DEBIT raises the account balance, CREDIT lowers it. */
    val side: String,
    val amountMinor: Long,
    val currency: String,
)

data class FxPostingRow(
    val accountRef: String,
    val side: String,
    val amountMinor: Long,
    val currency: String,
    val fxRate: String?,
    val date: String,
)

@Dao
abstract class AccountDao {
    @Insert
    protected abstract suspend fun insertAccount(account: AccountEntity)

    @Insert
    protected abstract suspend fun insertTransaction(transaction: LedgerTransactionEntity)

    @Insert
    protected abstract suspend fun insertPostings(postings: List<PostingEntity>)

    @Insert
    protected abstract suspend fun insertAttachments(attachments: List<EntryAttachmentEntity>)

    @Update
    abstract suspend fun updateAccount(account: AccountEntity)

    @Query("DELETE FROM postings WHERE transactionId = :transactionId")
    protected abstract suspend fun deletePostingsOf(transactionId: String)

    @Query("DELETE FROM ledger_transactions WHERE id = :transactionId")
    protected abstract suspend fun deleteTransactionRow(transactionId: String)

    @Query("DELETE FROM entry_attachments WHERE id = :attachmentId")
    protected abstract suspend fun deleteAttachmentRow(attachmentId: String)

    @Query("SELECT * FROM entry_attachments WHERE transactionId = :transactionId")
    protected abstract suspend fun attachmentsOfTransaction(transactionId: String): List<EntryAttachmentEntity>

    /** Deletes an entry with its postings and photo records. Returns the removed photos so their files can go too. */
    @Transaction
    open suspend fun deleteEntry(transactionId: String): List<EntryAttachmentEntity> {
        val attachments = attachmentsOfTransaction(transactionId)
        deletePostingsOf(transactionId)
        attachments.forEach { deleteAttachmentRow(it.id) }
        deleteTransactionRow(transactionId)
        return attachments
    }

    @Query(
        "SELECT COUNT(DISTINCT transactionId) FROM postings WHERE accountRef = 'ACCOUNT:' || :accountId " +
            "AND transactionId NOT IN (SELECT transactionId FROM postings WHERE accountRef = 'EXTERNAL:OPENING_BALANCE')",
    )
    protected abstract suspend fun countEntriesBesidesOpening(accountId: String): Int

    @Query(
        "SELECT DISTINCT transactionId FROM postings WHERE accountRef = 'ACCOUNT:' || :accountId " +
            "AND transactionId IN (SELECT transactionId FROM postings WHERE accountRef = 'EXTERNAL:OPENING_BALANCE')",
    )
    protected abstract suspend fun openingTransactionIdsOf(accountId: String): List<String>

    @Query(
        """
        SELECT ledger_transactions.id AS id, ledger_transactions.date AS date,
            ledger_transactions.description AS description, ledger_transactions.kind AS kind,
            postings.side AS side, postings.amountMinor AS amountMinor, postings.currency AS currency
        FROM postings
        INNER JOIN ledger_transactions ON ledger_transactions.id = postings.transactionId
        WHERE postings.accountRef = 'ACCOUNT:' || :accountId
        ORDER BY ledger_transactions.date DESC, ledger_transactions.createdAt DESC
        """,
    )
    abstract suspend fun getAccountTransactions(accountId: String): List<AccountTxnRow>

    @Query("UPDATE assets SET fieldsJson = :fieldsJson WHERE id = :assetId")
    protected abstract suspend fun setAssetFields(assetId: String, fieldsJson: String)

    @Insert
    protected abstract suspend fun insertValuation(valuation: AssetValuationEntity)

    /**
     * Records a revaluation: the new value is saved on the asset, the valuation is logged, and the ledger
     * gets the asset and reserve postings. No cash or bank account is touched.
     */
    @Transaction
    open suspend fun recordRevaluation(
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
        asset: AssetEntity,
        fieldsJson: String,
        valuation: AssetValuationEntity,
    ) {
        require(transaction.kind == "REVALUATION")
        require(postings.size == 2)
        require(postings.all { it.transactionId == transaction.id && it.amountMinor > 0 })
        require(postings.map { it.side }.toSet() == setOf("DEBIT", "CREDIT"))
        require(postings.none { it.accountRef.startsWith("ACCOUNT:") })
        insertTransaction(transaction)
        insertPostings(postings)
        setAssetFields(asset.id, fieldsJson)
        insertValuation(valuation)
    }

    @Insert
    protected abstract suspend fun insertInventoryRow(item: InventoryEntity)

    @Query("SELECT paidFromAccountId FROM inventory WHERE id = :itemId")
    protected abstract suspend fun inventoryPaidFromOf(itemId: String): String?

    @Query("UPDATE inventory SET paidFromAccountId = :accountId WHERE id = :itemId")
    protected abstract suspend fun setInventoryPaidFrom(itemId: String, accountId: String)

    /** Adds an item bought from an account. The money leaves that account and the item is recorded at its cost. */
    @Transaction
    open suspend fun recordInventoryPurchase(
        item: InventoryEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(item.paidFromAccountId != null)
        insertTransaction(transaction)
        insertPostings(postings)
        insertInventoryRow(item)
    }

    /** Records the paying account for an item added before that was kept. The money leaves that account now. */
    @Transaction
    open suspend fun linkInventoryPurchase(
        itemId: String,
        accountId: String,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(inventoryPaidFromOf(itemId) == null)
        insertTransaction(transaction)
        insertPostings(postings)
        setInventoryPaidFrom(itemId, accountId)
    }

    @Insert
    protected abstract suspend fun insertBusinessTransferRow(transfer: BusinessTransferEntity)

    @Query("SELECT paidFromAccountId FROM business_transfers WHERE id = :transferId")
    protected abstract suspend fun businessTransferPaidFromOf(transferId: String): String?

    @Query("UPDATE business_transfers SET paidFromAccountId = :accountId WHERE id = :transferId")
    protected abstract suspend fun setBusinessTransferPaidFrom(transferId: String, accountId: String)

    /** Sends money from an account into a business. The money leaves that account and the transfer counts toward the business. */
    @Transaction
    open suspend fun recordBusinessTransfer(
        transfer: BusinessTransferEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(transfer.paidFromAccountId != null)
        insertTransaction(transaction)
        insertPostings(postings)
        insertBusinessTransferRow(transfer)
    }

    /** Records the paying account for a transfer made before that was kept. The money leaves that account now. */
    @Transaction
    open suspend fun linkBusinessTransfer(
        transferId: String,
        accountId: String,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(businessTransferPaidFromOf(transferId) == null)
        insertTransaction(transaction)
        insertPostings(postings)
        setBusinessTransferPaidFrom(transferId, accountId)
    }

    /** Moves money from one account to another. Both balances move; net worth does not change. */
    @Transaction
    open suspend fun recordAccountTransfer(
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "TRANSFER")
        require(postings.size == 2 && postings.all { it.transactionId == transaction.id })
        require(postings.all { it.accountRef.startsWith("ACCOUNT:") })
        require(postings.map { it.side }.toSet() == setOf("DEBIT", "CREDIT"))
        require(postings[0].accountRef != postings[1].accountRef)
        require(postings[0].amountMinor > 0L && postings[1].amountMinor == postings[0].amountMinor)
        insertTransaction(transaction)
        insertPostings(postings)
    }

    @Insert
    protected abstract suspend fun insertPledgeRow(pledge: PledgeEntity)

    @Query("SELECT paidFromAccountId FROM pledges WHERE id = :pledgeId")
    protected abstract suspend fun pledgePaidFromOf(pledgeId: String): String?

    @Query("UPDATE pledges SET paidFromAccountId = :accountId WHERE id = :pledgeId")
    protected abstract suspend fun setPledgePaidFrom(pledgeId: String, accountId: String)

    /** Records the account a loan from before this was kept was paid into. The loan money goes into that account now. */
    @Transaction
    open suspend fun linkInventoryPledge(
        pledgeId: String,
        accountId: String,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "PLEDGE_LOAN")
        require(postings.all { it.transactionId == transaction.id })
        require(pledgePaidFromOf(pledgeId) == null)
        insertTransaction(transaction)
        insertPostings(postings)
        setPledgePaidFrom(pledgeId, accountId)
    }

    /**
     * Books a loan taken against an item: the loan money goes into the chosen account and the loan is
     * recorded as owed. Repayments are still recorded as pledge payments.
     */
    @Transaction
    open suspend fun recordInventoryPledge(
        pledge: PledgeEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "PLEDGE_LOAN")
        require(postings.all { it.transactionId == transaction.id })
        insertTransaction(transaction)
        insertPostings(postings)
        insertPledgeRow(pledge)
    }

    @Insert
    protected abstract suspend fun insertAssetRow(asset: AssetEntity)

    @Query("SELECT paidFromAccountId FROM assets WHERE id = :assetId")
    protected abstract suspend fun paidFromOf(assetId: String): String?

    @Query("UPDATE assets SET paidFromAccountId = :accountId WHERE id = :assetId")
    protected abstract suspend fun setAssetPaidFrom(assetId: String, accountId: String)

    /** Adds an asset bought from an account. The money leaves that account and the asset is recorded at its cost. */
    @Transaction
    open suspend fun recordAssetPurchase(
        asset: AssetEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(asset.paidFromAccountId != null)
        insertTransaction(transaction)
        insertPostings(postings)
        insertAssetRow(asset)
    }

    /**
     * Records the paying account for an asset added before this was recorded. The money leaves that account
     * as a posting dated when the asset was bought.
     */
    @Transaction
    open suspend fun linkAssetPurchase(
        assetId: String,
        accountId: String,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_PURCHASE")
        require(postings.all { it.transactionId == transaction.id })
        require(paidFromOf(assetId) == null)
        insertTransaction(transaction)
        insertPostings(postings)
        setAssetPaidFrom(assetId, accountId)
    }

    @Update
    protected abstract suspend fun updatePfRow(pf: PfEntity)

    /** A contribution to or withdrawal from a PF account. The PF balance and the cash account move together. */
    @Transaction
    open suspend fun recordPfMovement(
        pf: PfEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_TRANSFER")
        require(postings.all { it.transactionId == transaction.id })
        insertTransaction(transaction)
        insertPostings(postings)
        updatePfRow(pf)
    }

    @Insert
    protected abstract suspend fun insertBorrowerRow(borrower: BorrowerEntity)

    @Insert
    protected abstract suspend fun insertLoanRow(loan: LoanEntity)

    @Update
    protected abstract suspend fun updateLoanRow(loan: LoanEntity)

    /** Opens a loan given or taken, with its borrower when it is new. The money moves through the chosen account. */
    @Transaction
    open suspend fun recordLoanOpened(
        borrower: BorrowerEntity?,
        loan: LoanEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_TRANSFER")
        require(postings.all { it.transactionId == transaction.id })
        insertTransaction(transaction)
        insertPostings(postings)
        if (borrower != null) insertBorrowerRow(borrower)
        insertLoanRow(loan)
    }

    /** Records a repayment on a loan: the loan's outstanding amount and the postings move together. */
    @Transaction
    open suspend fun recordLoanRepayment(
        loan: LoanEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "WEALTH_TRANSFER")
        require(postings.all { it.transactionId == transaction.id })
        insertTransaction(transaction)
        insertPostings(postings)
        updateLoanRow(loan)
    }

    /** Moves money between an account and a holding, such as a trade. This is not income or expense. */
    @Transaction
    open suspend fun recordWealthTransfer(transaction: LedgerTransactionEntity, postings: List<PostingEntity>) {
        require(transaction.kind == "WEALTH_TRANSFER")
        require(transaction.description.isNotBlank())
        require(postings.size == 2)
        require(postings.all { it.transactionId == transaction.id && it.amountMinor > 0 })
        require(postings.map { it.side }.toSet() == setOf("DEBIT", "CREDIT"))
        require(postings.count { it.accountRef.startsWith("ACCOUNT:") } == 1)
        insertTransaction(transaction)
        insertPostings(postings)
    }

    /** Balance of an asset's ledger account: price paid plus revaluations, less any sale. */
    @Query("SELECT COALESCE(SUM(CASE WHEN side = 'DEBIT' THEN amountMinor ELSE -amountMinor END), 0) FROM postings WHERE accountRef = 'EXTERNAL:ASSET:' || :assetId")
    abstract suspend fun assetLedgerMinor(assetId: String): Long

    @Query("SELECT status FROM assets WHERE id = :assetId")
    protected abstract suspend fun assetStatusOf(assetId: String): String?

    @Query("UPDATE assets SET status = 'SOLD' WHERE id = :assetId")
    protected abstract suspend fun setAssetSold(assetId: String)

    /** Sells an asset that is not pledged. The postings must balance. The asset is then marked SOLD. */
    @Transaction
    open suspend fun recordAssetSale(assetId: String, transaction: LedgerTransactionEntity, postings: List<PostingEntity>) {
        require(transaction.kind == "WEALTH_TRANSFER")
        require(postings.all { it.transactionId == transaction.id && it.amountMinor > 0 })
        require(postings.count { it.accountRef.startsWith("ACCOUNT:") } == 1)
        require(postings.sumOf { if (it.side == "DEBIT") it.amountMinor else -it.amountMinor } == 0L)
        require(assetStatusOf(assetId) == "ACTIVE")
        insertTransaction(transaction)
        insertPostings(postings)
        setAssetSold(assetId)
    }

    /** Price paid, as posted when the asset was bought or linked to an account. Excludes revaluations. */
    @Query("SELECT COALESCE(SUM(CASE WHEN p.side = 'DEBIT' THEN p.amountMinor ELSE -p.amountMinor END), 0) FROM postings p JOIN ledger_transactions t ON t.id = p.transactionId WHERE p.accountRef = 'EXTERNAL:ASSET:' || :assetId AND t.kind = 'WEALTH_PURCHASE'")
    abstract suspend fun assetPurchasePostedMinor(assetId: String): Long

    /** Paid into chit funds, less prize money taken out. Used for net worth. */
    @Query("SELECT COALESCE(SUM(CASE WHEN side = 'DEBIT' THEN amountMinor ELSE -amountMinor END), 0) FROM postings WHERE accountRef LIKE 'EXTERNAL:CHIT:%'")
    abstract suspend fun chitLedgerTotal(): Long

    /** Net paid into one chit fund: instalments less prize received. */
    @Query("SELECT COALESCE(SUM(CASE WHEN side = 'DEBIT' THEN amountMinor ELSE -amountMinor END), 0) FROM postings WHERE accountRef = 'EXTERNAL:CHIT:' || :chitId")
    abstract suspend fun chitLedgerOf(chitId: String): Long

    /** Every transaction that touches a chit fund: instalments and prize. */
    @Query("SELECT DISTINCT transactionId FROM postings WHERE accountRef = 'EXTERNAL:CHIT:' || :chitId")
    abstract suspend fun chitTransactionIds(chitId: String): List<String>

    @Query("UPDATE assets SET status = :status, pledgedLoanId = :loanId WHERE id = :assetId")
    protected abstract suspend fun setAssetPledgeState(assetId: String, status: String, loanId: String?)

    @Insert
    protected abstract suspend fun insertAssetPledge(pledge: AssetPledgeEntity)

    @Insert
    protected abstract suspend fun insertPledgeRepayment(repayment: PledgeRepaymentEntity)

    @Query("UPDATE asset_pledges SET status = :status WHERE id = :pledgeId")
    protected abstract suspend fun setPledgeStatus(pledgeId: String, status: String)

    @Query("SELECT * FROM asset_pledges WHERE id = :pledgeId")
    protected abstract suspend fun pledgeRow(pledgeId: String): AssetPledgeEntity?

    /** Money owed on a pledge: credits to its liability account less debits (principal repaid). */
    @Query(
        "SELECT COALESCE(SUM(CASE WHEN side = 'CREDIT' THEN amountMinor ELSE -amountMinor END), 0) " +
            "FROM postings WHERE accountRef = 'EXTERNAL:LIABILITY:' || :pledgeId",
    )
    protected abstract suspend fun liabilityBalanceOf(pledgeId: String): Long

    @Query(
        """
        SELECT p.*, COALESCE((SELECT SUM(CASE WHEN po.side = 'CREDIT' THEN po.amountMinor ELSE -po.amountMinor END)
            FROM postings po WHERE po.accountRef = 'EXTERNAL:LIABILITY:' || p.id), 0) AS outstandingMinor
        FROM asset_pledges p
        ORDER BY p.createdAt DESC
        """,
    )
    abstract suspend fun getAssetPledges(): List<AssetPledgeInfo>

    @Query("SELECT * FROM asset_pledge_repayments ORDER BY repaymentDate DESC, createdAt DESC")
    abstract suspend fun getPledgeRepayments(): List<PledgeRepaymentEntity>

    /**
     * Books a pledge loan: the asset becomes PLEDGED and points at the loan. The money and fee postings
     * are written in the same transaction, so a failure leaves nothing half-done.
     */
    @Transaction
    open suspend fun createAssetPledge(
        pledge: AssetPledgeEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "PLEDGE_LOAN")
        require(postings.all { it.transactionId == transaction.id })
        require(assetStatusOf(pledge.assetId) == "ACTIVE")
        insertTransaction(transaction)
        insertPostings(postings)
        insertAssetPledge(pledge)
        setAssetPledgeState(pledge.assetId, "PLEDGED", pledge.id)
    }

    /**
     * Records a repayment. Returns true when this payment clears the loan: the pledge is closed and the
     * asset goes back to ACTIVE.
     */
    @Transaction
    open suspend fun recordPledgeRepayment(
        repayment: PledgeRepaymentEntity,
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ): Boolean {
        require(transaction.kind == "PLEDGE_REPAYMENT")
        require(postings.all { it.transactionId == transaction.id })
        val pledge = checkNotNull(pledgeRow(repayment.pledgeId))
        require(pledge.status == "OPEN")
        val outstanding = liabilityBalanceOf(pledge.id)
        require(repayment.principalMinor <= outstanding)
        insertTransaction(transaction)
        insertPostings(postings)
        insertPledgeRepayment(repayment)
        if (outstanding - repayment.principalMinor != 0L) return false
        setPledgeStatus(pledge.id, "CLOSED")
        setAssetPledgeState(pledge.assetId, "ACTIVE", null)
        return true
    }

    @Query("DELETE FROM accounts WHERE id = :accountId")
    protected abstract suspend fun deleteAccountRow(accountId: String)

    /**
     * Deletes an account together with its opening balance. Returns false, and changes nothing,
     * when the account has any other entry, because deleting a transfer would change another account too.
     */
    @Transaction
    open suspend fun deleteAccountIfUnused(accountId: String): Boolean {
        if (countEntriesBesidesOpening(accountId) > 0) return false
        openingTransactionIdsOf(accountId).forEach { id ->
            deletePostingsOf(id)
            deleteTransactionRow(id)
        }
        deleteAccountRow(accountId)
        return true
    }

    @Query("SELECT * FROM entry_attachments ORDER BY createdAt")
    abstract suspend fun getAllAttachments(): List<EntryAttachmentEntity>

    /**
     * Saves a money-in or money-out entry. With [replacingId] set, the old entry is replaced
     * by the new one under the same id, its photos listed in [removeAttachmentIds] are removed,
     * and [attachments] are added. Any failure rolls back the whole change.
     */
    @Transaction
    open suspend fun saveIncomeOrExpense(
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
        replacingId: String?,
        removeAttachmentIds: List<String>,
        attachments: List<EntryAttachmentEntity>,
    ) {
        if (replacingId != null) {
            require(replacingId == transaction.id)
            deletePostingsOf(replacingId)
            deleteTransactionRow(replacingId)
            removeAttachmentIds.forEach { deleteAttachmentRow(it) }
        }
        addIncomeOrExpense(transaction, postings)
        if (attachments.isNotEmpty()) insertAttachments(attachments)
    }

    @Query("SELECT currency FROM accounts WHERE id = :accountId")
    protected abstract suspend fun getAccountCurrency(accountId: String): String?

    @Transaction
    open suspend fun addIncomeOrExpense(
        transaction: LedgerTransactionEntity,
        postings: List<PostingEntity>,
    ) {
        require(transaction.kind == "INCOME" || transaction.kind == "EXPENSE")
        require(transaction.description.isNotBlank())
        require(postings.size == 2)
        require(postings.all { it.transactionId == transaction.id && it.amountMinor > 0 })
        require(postings.map { it.side }.toSet() == setOf("DEBIT", "CREDIT"))
        require(postings.map { it.currency }.distinct().size == 1)

        val accountPosting = postings.singleOrNull { it.accountRef.startsWith("ACCOUNT:") }
            ?: throw IllegalArgumentException("Entry must contain one account posting.")
        val externalPosting = postings.singleOrNull { it.accountRef.startsWith("EXTERNAL:") }
            ?: throw IllegalArgumentException("Entry must contain one category posting.")
        require(accountPosting.amountMinor == externalPosting.amountMinor)
        require(
            (transaction.kind == "INCOME" && accountPosting.side == "DEBIT" &&
                externalPosting.side == "CREDIT") ||
                (transaction.kind == "EXPENSE" && accountPosting.side == "CREDIT" &&
                    externalPosting.side == "DEBIT"),
        )
        val accountId = accountPosting.accountRef.removePrefix("ACCOUNT:")
        val accountCurrency = getAccountCurrency(accountId)
            ?: throw IllegalArgumentException("Selected account no longer exists.")
        require(accountCurrency == accountPosting.currency) { "Entry currency does not match the selected account." }
        if (accountCurrency != "INR") require(!transaction.fxRate.isNullOrBlank()) { "Enter the USD to INR rate for this entry." }

        insertTransaction(transaction)
        insertPostings(postings)
    }

    @Transaction
    open suspend fun createAccount(
        account: AccountEntity,
        openingTransaction: LedgerTransactionEntity?,
        postings: List<PostingEntity>,
    ) {
        require(account.name.isNotBlank())
        require(account.currency.length == 3 && account.currency.all(Char::isUpperCase))
        require(AccountType.entries.any { it.name == account.type })
        require(
            (openingTransaction == null && postings.isEmpty()) ||
                (openingTransaction != null && postings.size == 2),
        )
        if (openingTransaction != null) {
            require(openingTransaction.kind == "OPENING")
            require(postings.all { it.transactionId == openingTransaction.id && it.amountMinor > 0 })
            require(postings.map { it.side }.toSet() == setOf("DEBIT", "CREDIT"))
            require(postings.map { it.currency }.distinct().size == 1)
            require(postings.map { it.amountMinor }.distinct().size == 1)
            require(postings.any { it.accountRef == "ACCOUNT:${account.id}" })
            require(postings.any { it.accountRef.startsWith("EXTERNAL:") })
            if (account.currency != "INR") require(!openingTransaction.fxRate.isNullOrBlank()) { "Enter the USD to INR rate for the opening balance." }
        }
        insertAccount(account)
        if (openingTransaction != null) {
            insertTransaction(openingTransaction)
            insertPostings(postings)
        }
    }

    @Query(
        """
        SELECT accounts.*,
            COALESCE(SUM(
                CASE postings.side
                    WHEN 'DEBIT' THEN postings.amountMinor
                    ELSE -postings.amountMinor
                END
            ), 0) AS balanceMinor
        FROM accounts
        LEFT JOIN postings ON postings.accountRef = 'ACCOUNT:' || accounts.id
        GROUP BY accounts.id
        ORDER BY accounts.sortOrder, accounts.name
        """,
    )
    abstract suspend fun getAccountsWithBalances(): List<AccountWithBalance>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN ledger_transactions.kind = 'INCOME'
                THEN postings.amountMinor ELSE 0 END), 0) AS incomeMinor,
            COALESCE(SUM(CASE WHEN ledger_transactions.kind = 'EXPENSE'
                THEN postings.amountMinor ELSE 0 END), 0) AS expenseMinor
        FROM ledger_transactions
        INNER JOIN postings ON postings.transactionId = ledger_transactions.id
        WHERE ledger_transactions.kind IN ('INCOME', 'EXPENSE')
            AND ledger_transactions.date >= :startDate
            AND ledger_transactions.date < :endDate
            AND postings.accountRef LIKE 'EXTERNAL:%'
            AND postings.currency = :currency
        """,
    )
    abstract suspend fun getMonthlyCashFlow(
        startDate: String,
        endDate: String,
        currency: String,
    ): MonthlyCashFlow

    @Query(
        """
        SELECT ledger_transactions.id, ledger_transactions.description, ledger_transactions.date,
            ledger_transactions.kind, MAX(postings.amountMinor) AS amountMinor,
            MAX(postings.currency) AS currency
        FROM ledger_transactions
        INNER JOIN postings ON postings.transactionId = ledger_transactions.id
        WHERE ledger_transactions.kind IN ('INCOME', 'EXPENSE')
            AND postings.accountRef LIKE 'EXTERNAL:%'
        GROUP BY ledger_transactions.id
        ORDER BY ledger_transactions.date DESC, ledger_transactions.createdAt DESC
        LIMIT :limit
        """,
    )
    abstract suspend fun getRecentEntries(limit: Int): List<RecentEntry>

    @Query(
        """
        SELECT ledger_transactions.id AS id, ledger_transactions.description AS description,
            ledger_transactions.date AS date, ledger_transactions.kind AS kind,
            MAX(postings.amountMinor) AS amountMinor, MAX(postings.currency) AS currency,
            MAX(ledger_transactions.fxRate) AS fxRate,
            MAX(CASE WHEN postings.accountRef LIKE 'EXTERNAL:%' THEN postings.accountRef END) AS categoryRef,
            MAX(CASE WHEN postings.accountRef LIKE 'ACCOUNT:%' THEN substr(postings.accountRef, 9) END) AS accountId,
            MAX(ledger_transactions.fieldsJson) AS fieldsJson
        FROM ledger_transactions
        INNER JOIN postings ON postings.transactionId = ledger_transactions.id
        WHERE ledger_transactions.kind IN ('INCOME', 'EXPENSE')
            AND ledger_transactions.date >= :startDate
            AND ledger_transactions.date <= :endDate
        GROUP BY ledger_transactions.id
        ORDER BY ledger_transactions.date DESC, ledger_transactions.createdAt DESC
        """,
    )
    abstract suspend fun getEntriesBetween(startDate: String, endDate: String): List<EntryRow>

    @Query(
        """
        SELECT postings.accountRef AS accountRef, postings.side AS side,
            postings.amountMinor AS amountMinor, postings.currency AS currency,
            ledger_transactions.fxRate AS fxRate, ledger_transactions.date AS date
        FROM postings
        INNER JOIN ledger_transactions ON ledger_transactions.id = postings.transactionId
        WHERE postings.accountRef LIKE 'ACCOUNT:%' AND postings.currency <> 'INR'
        """,
    )
    abstract suspend fun getForeignPostings(): List<FxPostingRow>

    /** Every posting to an account, in account currency, with its date. Used to work out earlier month ends. */
    @Query(
        """
        SELECT postings.accountRef AS accountRef, postings.side AS side,
            postings.amountMinor AS amountMinor, postings.currency AS currency,
            ledger_transactions.fxRate AS fxRate, ledger_transactions.date AS date
        FROM postings
        INNER JOIN ledger_transactions ON ledger_transactions.id = postings.transactionId
        WHERE postings.accountRef LIKE 'ACCOUNT:%'
        """,
    )
    abstract suspend fun getAccountPostings(): List<FxPostingRow>
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN fxRate TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `assets` (`id` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `fieldsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class AssetDao {
    @Insert
    abstract suspend fun insert(asset: AssetEntity)

    @Query("SELECT * FROM assets ORDER BY createdAt")
    abstract suspend fun getAll(): List<AssetEntity>
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `inventory` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `fieldsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pledges` (`id` TEXT NOT NULL, `lender` TEXT NOT NULL, " +
                "`itemId` TEXT NOT NULL, `fieldsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class InventoryDao {
    @Insert
    abstract suspend fun insert(item: InventoryEntity)

    @Query("SELECT * FROM inventory ORDER BY createdAt")
    abstract suspend fun getAll(): List<InventoryEntity>
}

@Dao
abstract class PledgeDao {
    @Insert
    abstract suspend fun insert(pledge: PledgeEntity)

    @Query("SELECT * FROM pledges ORDER BY createdAt")
    abstract suspend fun getAll(): List<PledgeEntity>

    @Query("UPDATE pledges SET fieldsJson = :json WHERE id = :id")
    abstract suspend fun updateFields(id: String, json: String)
}

@Dao
abstract class PledgePaymentDao {
    @Insert
    abstract suspend fun insert(payment: PledgePaymentEntity)

    @Query("SELECT * FROM pledge_payments ORDER BY date")
    abstract suspend fun getAll(): List<PledgePaymentEntity>
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `borrowers` (`id` TEXT NOT NULL, `direction` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `status` TEXT NOT NULL, `archiveReason` TEXT, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `loans` (`id` TEXT NOT NULL, `borrowerId` TEXT NOT NULL, " +
                "`principalMinor` INTEGER NOT NULL, `outstandingMinor` INTEGER NOT NULL, " +
                "`rate` TEXT NOT NULL, `startDate` TEXT NOT NULL, `dueDate` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class BorrowerDao {
    @Insert
    abstract suspend fun insert(borrower: BorrowerEntity)

    @Update
    abstract suspend fun update(borrower: BorrowerEntity)

    @Query("SELECT * FROM borrowers ORDER BY createdAt")
    abstract suspend fun getAll(): List<BorrowerEntity>
}

@Dao
abstract class LoanDao {
    @Query("UPDATE loans SET status = 'WRITTEN_OFF', writeOffDate = :date, writeOffReason = :reason WHERE id = :id")
    abstract suspend fun writeOff(id: String, date: String, reason: String)

    @Insert
    abstract suspend fun insert(loan: LoanEntity)

    @Update
    abstract suspend fun update(loan: LoanEntity)

    @Query("SELECT * FROM loans ORDER BY createdAt")
    abstract suspend fun getAll(): List<LoanEntity>
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `chits` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`monthly` INTEGER NOT NULL, `every` INTEGER NOT NULL, `paid` INTEGER NOT NULL, " +
                "`total` INTEGER NOT NULL, `prize` INTEGER NOT NULL, `wonMonth` INTEGER NOT NULL, " +
                "`minBid` REAL NOT NULL, `commPct` REAL NOT NULL, `bidPct` REAL, `assumedBid` REAL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class ChitDao {
    @Insert
    abstract suspend fun insert(chit: ChitEntity)

    @Update
    abstract suspend fun update(chit: ChitEntity)

    @Query("SELECT * FROM chits ORDER BY createdAt")
    abstract suspend fun getAll(): List<ChitEntity>

    @Query("SELECT * FROM chit_instalments")
    abstract suspend fun getAllInstalments(): List<ChitInstalmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setInstalment(row: ChitInstalmentEntity)

    @Query("DELETE FROM chit_instalments WHERE chitId = :chitId")
    abstract suspend fun deleteInstalments(chitId: String)

    @Query("DELETE FROM chits WHERE id = :chitId")
    abstract suspend fun deleteChit(chitId: String)

    @Query("DELETE FROM chit_instalments WHERE chitId = :chitId AND installment = :installment")
    abstract suspend fun clearInstalment(chitId: String, installment: Int)

    @Query("SELECT * FROM chit_stages")
    abstract suspend fun getAllStages(): List<ChitStageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun setStage(row: ChitStageEntity)
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pf_accounts` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`balanceMinor` INTEGER NOT NULL, `maturity` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `trades` (`id` TEXT NOT NULL, `symbol` TEXT NOT NULL, " +
                "`side` TEXT NOT NULL, `kind` TEXT NOT NULL, `quantity` REAL NOT NULL, " +
                "`priceMinor` INTEGER NOT NULL, `chargesMinor` INTEGER NOT NULL, " +
                "`tradeDate` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `symbol_prices` (`symbol` TEXT NOT NULL, " +
                "`priceMinor` INTEGER NOT NULL, PRIMARY KEY(`symbol`))",
        )
    }
}

@Dao
abstract class PfDao {
    @Insert
    abstract suspend fun insert(account: PfEntity)

    @Update
    abstract suspend fun update(account: PfEntity)

    @Query("SELECT * FROM pf_accounts ORDER BY createdAt")
    abstract suspend fun getAll(): List<PfEntity>
}

@Dao
abstract class TradeDao {
    @Insert
    abstract suspend fun insert(trade: TradeEntity)

    @Query("SELECT * FROM trades ORDER BY tradeDate DESC, createdAt DESC")
    abstract suspend fun getAll(): List<TradeEntity>
}

@Dao
abstract class SymbolPriceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(price: SymbolPriceEntity)

    @Query("SELECT * FROM symbol_prices")
    abstract suspend fun getAll(): List<SymbolPriceEntity>
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `business_transfers` (`id` TEXT NOT NULL, `toName` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, `transferDate` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `business_valuations` (`id` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, `valuationDate` TEXT NOT NULL, `source` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class BusinessDao {
    @Insert
    abstract suspend fun insertBusiness(business: BusinessEntity)

    @Query("SELECT * FROM businesses ORDER BY createdAt")
    abstract suspend fun getBusinesses(): List<BusinessEntity>

    @Insert
    abstract suspend fun insertTransfer(transfer: BusinessTransferEntity)

    @Query("SELECT * FROM business_transfers ORDER BY transferDate DESC, createdAt DESC")
    abstract suspend fun getTransfers(): List<BusinessTransferEntity>

    @Insert
    abstract suspend fun insertValuation(valuation: BusinessValuationEntity)

    @Query("SELECT * FROM business_valuations ORDER BY valuationDate DESC, createdAt DESC")
    abstract suspend fun getValuations(): List<BusinessValuationEntity>
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring_entries` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `category` TEXT NOT NULL, `accountId` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, `frequency` TEXT NOT NULL, `startDate` TEXT NOT NULL, " +
                "`endDate` TEXT, `lastPostedDate` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class RecurringDao {
    @Insert
    abstract suspend fun insert(rule: RecurringEntity)

    @Query("SELECT * FROM recurring_entries ORDER BY createdAt DESC")
    abstract suspend fun getAll(): List<RecurringEntity>

    @Query("UPDATE recurring_entries SET lastPostedDate = :date WHERE id = :id")
    abstract suspend fun setLastPosted(id: String, date: String)
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (`category` TEXT NOT NULL, `limitMinor` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`category`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `obligations` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `cadence` TEXT NOT NULL, " +
                "`dueDate` TEXT, `accountId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `obligation_events` (`id` TEXT NOT NULL, `obligationId` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, `eventDate` TEXT NOT NULL, `reason` TEXT, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

@Dao
abstract class BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(budget: BudgetEntity)

    @Query("SELECT * FROM budgets")
    abstract suspend fun getAll(): List<BudgetEntity>

    @Query("DELETE FROM budgets WHERE category = :category")
    abstract suspend fun delete(category: String)
}

@Dao
abstract class ObligationDao {
    @Insert
    abstract suspend fun insert(obligation: ObligationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(obligation: ObligationEntity)

    @Query("DELETE FROM obligations WHERE id = :id")
    abstract suspend fun delete(id: String)

    @Query("SELECT * FROM obligations ORDER BY createdAt DESC")
    abstract suspend fun getAll(): List<ObligationEntity>

    @Query("UPDATE obligations SET dueDate = :dueDate WHERE id = :id")
    abstract suspend fun setDue(id: String, dueDate: String?)

    @Insert
    abstract suspend fun insertEvent(event: ObligationEventEntity)
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_categories` (`name` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`fieldsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`name`))",
        )
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `writeOffDate` TEXT")
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `writeOffReason` TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `businesses` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        // Existing transfers and valuations belong to the one business that was there before.
        db.execSQL("INSERT OR IGNORE INTO `businesses` (`id`, `name`, `createdAt`) VALUES ('default', 'My business', 0)")
        db.execSQL("ALTER TABLE `business_transfers` ADD COLUMN `businessId` TEXT")
        db.execSQL("ALTER TABLE `business_valuations` ADD COLUMN `businessId` TEXT")
        db.execSQL("UPDATE `business_transfers` SET `businessId` = 'default' WHERE `businessId` IS NULL")
        db.execSQL("UPDATE `business_valuations` SET `businessId` = 'default' WHERE `businessId` IS NULL")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `installments` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, `accountId` TEXT NOT NULL, `installmentMinor` INTEGER NOT NULL, " +
                "`totalCount` INTEGER NOT NULL, `paidCount` INTEGER NOT NULL, `startDate` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sub_categories` (`id` TEXT NOT NULL, `parent` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        seedDefaultSubCategories(db)
    }
}

/** Car sub-categories from the request. INSERT OR IGNORE keeps this safe to run more than once. */
fun seedDefaultSubCategories(db: SupportSQLiteDatabase) {
    listOf("Diesel", "Maintenance", "FASTag").forEachIndexed { i, name ->
        db.execSQL(
            "INSERT OR IGNORE INTO `sub_categories` (`id`, `parent`, `name`, `createdAt`) " +
                "VALUES ('seed-car-$i', 'Car', '$name', $i)",
        )
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recurring_entries` ADD COLUMN `notes` TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `tickSizeMinor` INTEGER NOT NULL DEFAULT 1000000")
        db.execSQL("ALTER TABLE `chit_stages` ADD COLUMN `gapMonths` INTEGER")
        db.execSQL("ALTER TABLE `chit_stages` ADD COLUMN `lendMonths` INTEGER")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `borrowRatePct` REAL NOT NULL DEFAULT 12.0")
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `reinvestRatePct` REAL NOT NULL DEFAULT 6.5")
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `lendRatePct` REAL NOT NULL DEFAULT 18.0")
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `lendReinvestPct` REAL NOT NULL DEFAULT 12.0")
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `paymentModel` TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `chit_stages` (`chitId` TEXT NOT NULL, `stageNo` INTEGER NOT NULL, " +
                "`discountMinor` INTEGER, `monthsForBid` INTEGER, `instalmentOverrideMinor` INTEGER, " +
                "`locked` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`chitId`, `stageNo`))",
        )
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pledge_payments` (`id` TEXT NOT NULL, `pledgeId` TEXT NOT NULL, " +
                "`date` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `interestPartMinor` INTEGER NOT NULL, " +
                "`principalPartMinor` INTEGER NOT NULL, `penaltyPartMinor` INTEGER NOT NULL, " +
                "`ledgerTransactionId` TEXT NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `includeInNetWorth` INTEGER NOT NULL DEFAULT 1")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `chit_instalments` (`chitId` TEXT NOT NULL, " +
                "`installment` INTEGER NOT NULL, `amountMinor` INTEGER NOT NULL, " +
                "PRIMARY KEY(`chitId`, `installment`))",
        )
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `ledger_transactions` ADD COLUMN `fieldsJson` TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `entry_attachments` (`id` TEXT NOT NULL, " +
                "`transactionId` TEXT NOT NULL, `fileName` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_entry_attachments_transactionId` ON `entry_attachments` (`transactionId`)")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `organiser` TEXT")
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `startDate` TEXT")
    }
}

@Dao
abstract class InstallmentDao {
    @Insert
    abstract suspend fun insert(plan: InstallmentEntity)

    @Query("SELECT * FROM installments ORDER BY createdAt")
    abstract suspend fun getAll(): List<InstallmentEntity>

    @Query("UPDATE installments SET paidCount = :paid WHERE id = :id")
    abstract suspend fun setPaid(id: String, paid: Int)

    @Query("DELETE FROM installments WHERE id = :id")
    abstract suspend fun delete(id: String)
}

@Dao
abstract class SubCategoryDao {
    @Insert
    abstract suspend fun insert(sub: SubCategoryEntity)

    @Query("SELECT * FROM sub_categories ORDER BY createdAt")
    abstract suspend fun getAll(): List<SubCategoryEntity>

    @Query("DELETE FROM sub_categories WHERE id = :id")
    abstract suspend fun delete(id: String)
}

@Dao
abstract class CustomCategoryDao {
    @Insert
    abstract suspend fun insert(category: CustomCategoryEntity)

    @Query("SELECT * FROM custom_categories ORDER BY createdAt")
    abstract suspend fun getAll(): List<CustomCategoryEntity>
}

@Database(
    entities = [
        AccountEntity::class,
        LedgerTransactionEntity::class,
        PostingEntity::class,
        AssetEntity::class,
        AssetValuationEntity::class,
        AssetPledgeEntity::class,
        PledgeRepaymentEntity::class,
        InventoryEntity::class,
        PledgeEntity::class,
        BorrowerEntity::class,
        LoanEntity::class,
        ChitEntity::class,
        PfEntity::class,
        TradeEntity::class,
        SymbolPriceEntity::class,
        BusinessTransferEntity::class,
        BusinessValuationEntity::class,
        RecurringEntity::class,
        BudgetEntity::class,
        ObligationEntity::class,
        ObligationEventEntity::class,
        CustomCategoryEntity::class,
        EntryAttachmentEntity::class,
        ChitInstalmentEntity::class,
        ChitStageEntity::class,
        BusinessEntity::class,
        InstallmentEntity::class,
        SubCategoryEntity::class,
        PledgePaymentEntity::class,
    ],
    version = 27,
    exportSchema = false,
)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    abstract fun assetDao(): AssetDao

    abstract fun inventoryDao(): InventoryDao

    abstract fun pledgeDao(): PledgeDao

    abstract fun pledgePaymentDao(): PledgePaymentDao

    abstract fun borrowerDao(): BorrowerDao

    abstract fun loanDao(): LoanDao

    abstract fun chitDao(): ChitDao

    abstract fun pfDao(): PfDao

    abstract fun tradeDao(): TradeDao

    abstract fun symbolPriceDao(): SymbolPriceDao

    abstract fun businessDao(): BusinessDao

    abstract fun recurringDao(): RecurringDao

    abstract fun budgetDao(): BudgetDao

    abstract fun obligationDao(): ObligationDao

    abstract fun customCategoryDao(): CustomCategoryDao

    abstract fun installmentDao(): InstallmentDao

    abstract fun subCategoryDao(): SubCategoryDao

    companion object {
        fun open(context: Context, passphrase: ByteArray): LedgerDatabase {
            System.loadLibrary("sqlcipher")
            return Room.databaseBuilder(
                context.applicationContext,
                LedgerDatabase::class.java,
                "account-book.db",
            )
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        seedDefaultSubCategories(db)
                    }
                })
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27)
                .build()
        }
    }
}

/** One revaluation of an asset: its value before and after, and the change. */
@Entity(tableName = "asset_valuations")
data class AssetValuationEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val valuationDate: String,
    val previousValueMinor: Long,
    val newValueMinor: Long,
    val deltaMinor: Long,
    val createdAt: Long,
)

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset_valuations` (`id` TEXT NOT NULL, `assetId` TEXT NOT NULL, " +
                "`valuationDate` TEXT NOT NULL, `previousValueMinor` INTEGER NOT NULL, `newValueMinor` INTEGER NOT NULL, " +
                "`deltaMinor` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

/** A loan taken against an asset. [status] is OPEN until the principal is repaid, then CLOSED. */
@Entity(tableName = "asset_pledges")
data class AssetPledgeEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val lender: String,
    val sanctionedMinor: Long,
    val feeMinor: Long,
    val depositAccountId: String,
    val ratePct: Double,
    val startDate: String,
    val status: String,
    val createdAt: Long,
)

/** A pledge loan with the principal still owed, as read for the asset screen and net worth. */
data class AssetPledgeInfo(
    val id: String,
    val assetId: String,
    val lender: String,
    val sanctionedMinor: Long,
    val feeMinor: Long,
    val depositAccountId: String,
    val ratePct: Double,
    val startDate: String,
    val status: String,
    val createdAt: Long,
    val outstandingMinor: Long,
)

/** One repayment: principal reduces the loan, interest is an expense. */
@Entity(tableName = "asset_pledge_repayments")
data class PledgeRepaymentEntity(
    @PrimaryKey val id: String,
    val pledgeId: String,
    val repaymentDate: String,
    val principalMinor: Long,
    val interestMinor: Long,
    val ledgerTransactionId: String,
    val createdAt: Long,
)

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `assets` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'ACTIVE'")
        db.execSQL("ALTER TABLE `assets` ADD COLUMN `pledgedLoanId` TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset_pledges` (`id` TEXT NOT NULL, `assetId` TEXT NOT NULL, " +
                "`lender` TEXT NOT NULL, `sanctionedMinor` INTEGER NOT NULL, `feeMinor` INTEGER NOT NULL, " +
                "`depositAccountId` TEXT NOT NULL, `ratePct` REAL NOT NULL, `startDate` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset_pledge_repayments` (`id` TEXT NOT NULL, `pledgeId` TEXT NOT NULL, " +
                "`repaymentDate` TEXT NOT NULL, `principalMinor` INTEGER NOT NULL, `interestMinor` INTEGER NOT NULL, " +
                "`ledgerTransactionId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `assets` ADD COLUMN `paidFromAccountId` TEXT")
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `inventory` ADD COLUMN `paidFromAccountId` TEXT")
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `business_transfers` ADD COLUMN `paidFromAccountId` TEXT")
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `pledges` ADD COLUMN `paidFromAccountId` TEXT")
    }
}

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chits` ADD COLUMN `currentValueMinor` INTEGER")
    }
}

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recurring_entries` ADD COLUMN `toAccountId` TEXT")
        db.execSQL("ALTER TABLE `recurring_entries` ADD COLUMN `wealthRef` TEXT")
        db.execSQL("ALTER TABLE `recurring_entries` ADD COLUMN `wealthLabel` TEXT")
    }
}

