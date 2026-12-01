package com.example.ledgerapp

import android.database.SQLException
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.AccountEntity
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.LedgerDatabase
import com.example.ledgerapp.data.LedgerTransactionEntity
import com.example.ledgerapp.data.MonthlyCashFlow
import com.example.ledgerapp.data.PostingEntity
import com.example.ledgerapp.data.RecentEntry
import com.example.ledgerapp.data.SecureStorageException
import com.example.ledgerapp.data.SecureStorageKey
import com.example.ledger.core.model.Money
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.runtime.Composable
import com.example.ledgerapp.data.EntryRow
import com.example.ledgerapp.ui.AppShell
import com.example.ledgerapp.ui.CATEGORY_REF_PREFIX
import com.example.ledgerapp.ui.LedgerTheme
import com.example.ledgerapp.ui.LockScreen
import com.example.ledgerapp.ui.PeriodState

class MainActivity : FragmentActivity() {
    private val accounts = mutableStateListOf<AccountWithBalance>()
    private val entries = mutableStateListOf<EntryRow>()
    private var isLoading by mutableStateOf(true)
    private var storageError by mutableStateOf<String?>(null)
    private var locked by mutableStateOf(true)
    private var lockMessage by mutableStateOf("Unlock with your fingerprint or screen lock to continue.")
    private val period = PeriodState()
    private lateinit var database: LedgerDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            database = LedgerDatabase.open(this, SecureStorageKey(this).getOrCreate())
        } catch (error: SecureStorageException) {
            storageError = error.message
            isLoading = false
        }

        setContent {
            LedgerTheme {
                AccountBookScreen(
                    accounts = accounts,
                    entries = entries,
                    isLoading = isLoading,
                    storageError = storageError,
                    locked = locked,
                    lockMessage = lockMessage,
                    period = period,
                    onAuthenticate = ::requireUnlock,
                    onSaveAccount = ::saveAccount,
                    onSaveCategoryEntry = ::saveCategoryEntry,
                )
            }
        }

        if (storageError == null) {
            lifecycleScope.launch {
                loadAccounts()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (locked) requireUnlock()
    }

    override fun onStop() {
        super.onStop()
        // Lock again whenever the app leaves the screen.
        locked = true
    }

    /** Asks for fingerprint or the phone's screen lock. Nothing is shown until this succeeds. */
    private fun requireUnlock() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        when (BiometricManager.from(this).canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> showUnlockPrompt(authenticators)
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                // No fingerprint and no screen lock on this phone, so there is nothing to check.
                // Deliberate tradeoff, recorded in docs/DECISIONS.md.
                locked = false
            }
            else -> {
                lockMessage = "Fingerprint unlock is not available on this phone. Set a screen lock in phone settings."
                locked = true
            }
        }
    }

    private fun showUnlockPrompt(authenticators: Int) {
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    locked = false
                    lockMessage = ""
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    lockMessage = errString.toString()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Account Book")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun saveAccount(name: String, type: AccountType, openingBalance: Money) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val accountId = UUID.randomUUID().toString()
                    val transactionId = UUID.randomUUID().toString()
                    val now = System.currentTimeMillis()
                    val openingTransaction = if (openingBalance.minor == 0L) {
                        null
                    } else {
                        LedgerTransactionEntity(
                            id = transactionId,
                            date = LocalDate.now().toString(),
                            description = "Opening balance",
                            kind = "OPENING",
                            createdAt = now,
                        )
                    }
                    val postings = if (openingBalance.minor == 0L) {
                        emptyList()
                    } else {
                        val amount = kotlin.math.abs(openingBalance.minor)
                        val accountSide = if (openingBalance.minor > 0) "DEBIT" else "CREDIT"
                        val externalSide = if (openingBalance.minor > 0) "CREDIT" else "DEBIT"
                        listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:$accountId",
                                side = accountSide,
                                amountMinor = amount,
                                currency = openingBalance.currency,
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "EXTERNAL:OPENING_BALANCE",
                                side = externalSide,
                                amountMinor = amount,
                                currency = openingBalance.currency,
                            ),
                        )
                    }

                    database.accountDao().createAccount(
                        account = AccountEntity(
                            id = accountId,
                            name = name,
                            type = type.name,
                            currency = openingBalance.currency,
                            openingDate = LocalDate.now().toString(),
                            sortOrder = accounts.size,
                            createdAt = now,
                        ),
                        openingTransaction = openingTransaction,
                        postings = postings,
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save account", error)
                storageError = "The account could not be saved. Check available device storage and try again."
            } catch (error: SecureStorageException) {
                Log.e(TAG, "Secure database is unavailable", error)
                storageError = error.message
            }
        }
    }

    private suspend fun loadAccounts() {
        try {
            val (loadedAccounts, loadedEntries) = withContext(Dispatchers.IO) {
                val dao = database.accountDao()
                dao.getAccountsWithBalances() to dao.getEntriesBetween(
                    startDate = "0000-01-01",
                    endDate = "9999-12-31",
                    currency = "INR",
                )
            }
            accounts.clear()
            accounts.addAll(loadedAccounts)
            entries.clear()
            entries.addAll(loadedEntries)
            storageError = null
        } catch (error: SQLException) {
            Log.e(TAG, "Could not load accounts", error)
            storageError = "Account data could not be loaded. Your saved data has not been changed."
        } catch (error: SecureStorageException) {
            Log.e(TAG, "Secure database is unavailable", error)
            storageError = error.message
        } finally {
            isLoading = false
        }
    }

    /** Saves a money-in or money-out entry posted against a category (EXTERNAL:CATEGORY:<name>). */
    private fun saveCategoryEntry(
        kind: String,
        category: String,
        accountId: String,
        amountText: String,
        date: LocalDate,
        description: String,
    ) {
        lifecycleScope.launch {
            try {
                val amount = Money.fromDecimal(BigDecimal(amountText), "INR")
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    val isIncome = kind == "INCOME"
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = date.toString(),
                            description = description.trim(),
                            kind = kind,
                            createdAt = System.currentTimeMillis(),
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:$accountId",
                                side = if (isIncome) "DEBIT" else "CREDIT",
                                amountMinor = amount.minor,
                                currency = amount.currency,
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + category,
                                side = if (isIncome) "CREDIT" else "DEBIT",
                                amountMinor = amount.minor,
                                currency = amount.currency,
                            ),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Entry saved.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save entry", error)
                Toast.makeText(this@MainActivity, "The entry could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Entry was rejected", error)
                Toast.makeText(this@MainActivity, error.message ?: "The entry is invalid.", Toast.LENGTH_LONG).show()
            } catch (error: SecureStorageException) {
                Log.e(TAG, "Secure database is unavailable", error)
                Toast.makeText(this@MainActivity, error.message ?: "Secure storage is unavailable.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private companion object {
        const val TAG = "AccountBook"
    }
}

@Composable
private fun AccountBookScreen(
    accounts: List<AccountWithBalance>,
    entries: List<EntryRow>,
    isLoading: Boolean,
    storageError: String?,
    locked: Boolean,
    lockMessage: String,
    period: PeriodState,
    onAuthenticate: () -> Unit,
    onSaveAccount: (String, AccountType, Money) -> Unit,
    onSaveCategoryEntry: (String, String, String, String, LocalDate, String) -> Unit,
) {
    when {
        locked -> LockScreen(message = lockMessage, onAuthenticate = onAuthenticate)
        isLoading -> LoadingScreen()
        storageError != null -> StorageErrorScreen(storageError)
        accounts.isEmpty() -> AccountSetupScreen(onSaveAccount)
        else -> AppShell(
            accounts = accounts,
            entries = entries,
            period = period,
            accountsContent = {
                AccountsScreen(accounts = accounts, onSaveAccount = onSaveAccount, onViewHome = {})
            },
            onSaveCategoryEntry = onSaveCategoryEntry,
        )
    }
}


@androidx.compose.runtime.Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text("Opening your encrypted account book", modifier = Modifier.padding(top = 16.dp))
    }
}

@androidx.compose.runtime.Composable
private fun StorageErrorScreen(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Secure storage unavailable", style = MaterialTheme.typography.headlineSmall)
        Text(message, modifier = Modifier.padding(top = 12.dp))
    }
}

@androidx.compose.runtime.Composable
private fun AccountSetupScreen(onSaveAccount: (String, AccountType, Money) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var openingBalanceText by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf(AccountType.BANK_SAVINGS) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top,
    ) {
        Text("Set up your first account", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Add a cash, bank, or other account to start tracking your money.",
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; validationMessage = null },
            label = { Text("Account name") },
            placeholder = { Text("e.g. Main bank account") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(modifier = Modifier.padding(top = 16.dp)) {
            Text("Account type", style = MaterialTheme.typography.labelLarge)
            androidx.compose.foundation.layout.Box {
                OutlinedButton(
                    onClick = { typeMenuExpanded = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Text(selectedType.label)
                }
                DropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false },
                ) {
                    AccountType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.label) },
                            onClick = {
                                selectedType = type
                                typeMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = openingBalanceText,
            onValueChange = { openingBalanceText = it; validationMessage = null },
            label = { Text("Opening balance (INR)") },
            placeholder = { Text("0.00") },
            supportingText = { Text("Optional. You can start with zero.") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )
        validationMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Button(
            onClick = {
                val cleanName = name.trim()
                if (cleanName.isEmpty()) {
                    validationMessage = "Enter an account name."
                    return@Button
                }
                val openingBalance = try {
                    val amount = if (openingBalanceText.isBlank()) {
                        BigDecimal.ZERO
                    } else {
                        BigDecimal(openingBalanceText.trim())
                    }
                    Money.fromDecimal(amount, "INR")
                } catch (_: NumberFormatException) {
                    validationMessage = "Enter a valid opening balance."
                    return@Button
                } catch (_: ArithmeticException) {
                    validationMessage = "That opening balance is too large."
                    return@Button
                }
                if (openingBalance.minor == Long.MIN_VALUE) {
                    validationMessage = "That opening balance is too large."
                    return@Button
                }
                isSaving = true
                onSaveAccount(cleanName, selectedType, openingBalance)
            },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
        ) {
            Text(if (isSaving) "Saving..." else "Save account")
        }
    }
}

@androidx.compose.runtime.Composable
private fun AccountsScreen(
    accounts: List<AccountWithBalance>,
    onSaveAccount: (String, AccountType, Money) -> Unit,
    onViewHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAddingAccount by rememberSaveable { mutableStateOf(false) }
    if (isAddingAccount) {
        AccountSetupScreen { name, type, openingBalance ->
            onSaveAccount(name, type, openingBalance)
            isAddingAccount = false
        }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Text("Accounts", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your account balances",
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedButton(
            onClick = onViewHome,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            Text("Go to Home")
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(accounts, key = { it.account.id }) { row ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.account.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                AccountType.valueOf(row.account.type).label,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            "${row.account.currency} ${formatMinorUnits(row.balanceMinor)}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { isAddingAccount = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            Text("Add account")
        }
    }
}


private fun formatMinorUnits(minor: Long): String {
    val value = BigDecimal.valueOf(minor, 2).setScale(2)
    return "%,.2f".format(java.util.Locale("en", "IN"), value)
}
