package com.example.ledgerapp.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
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
)

@Entity(tableName = "ledger_transactions")
data class LedgerTransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val description: String,
    val kind: String,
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

data class AccountWithBalance(
    @Embedded val account: AccountEntity,
    val balanceMinor: Long,
)

@Dao
abstract class AccountDao {
    @Insert
    protected abstract suspend fun insertAccount(account: AccountEntity)

    @Insert
    protected abstract suspend fun insertTransaction(transaction: LedgerTransactionEntity)

    @Insert
    protected abstract suspend fun insertPostings(postings: List<PostingEntity>)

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
}

@Database(
    entities = [AccountEntity::class, LedgerTransactionEntity::class, PostingEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LedgerDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    companion object {
        fun open(context: Context, passphrase: ByteArray): LedgerDatabase {
            System.loadLibrary("sqlcipher")
            return Room.databaseBuilder(
                context.applicationContext,
                LedgerDatabase::class.java,
                "account-book.db",
            )
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()
        }
    }
}
