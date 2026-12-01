package com.example.ledgerapp

import android.database.SQLException
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.ledgerapp.data.AccountType
import com.example.ledgerapp.data.AccountEntity
import com.example.ledgerapp.data.AccountWithBalance
import com.example.ledgerapp.data.LedgerDatabase
import com.example.ledgerapp.data.LedgerTransactionEntity
import com.example.ledgerapp.data.PostingEntity
import com.example.ledgerapp.data.SecureStorageException
import com.example.ledgerapp.data.SecureStorageKey
import com.example.ledger.core.model.Money
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val accounts = mutableStateListOf<AccountWithBalance>()
    private var isLoading by mutableStateOf(true)
    private var storageError by mutableStateOf<String?>(null)
    private var selectedScreen by mutableStateOf(AppScreen.HOME)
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
            AccountBookScreen(
                accounts = accounts,
                isLoading = isLoading,
                storageError = storageError,
                selectedScreen = selectedScreen,
                onSelectScreen = { selectedScreen = it },
                onSaveAccount = ::saveAccount,
            )
        }

        if (storageError == null) {
            lifecycleScope.launch {
                loadAccounts()
            }
        }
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
            val savedAccounts = withContext(Dispatchers.IO) {
                database.accountDao().getAccountsWithBalances()
            }
            accounts.clear()
            accounts.addAll(savedAccounts)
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

    private companion object {
        const val TAG = "AccountBook"
    }
}

@androidx.compose.runtime.Composable
private fun AccountBookScreen(
    accounts: List<AccountWithBalance>,
    isLoading: Boolean,
    storageError: String?,
    selectedScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit,
    onSaveAccount: (String, AccountType, Money) -> Unit,
) {
    MaterialTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            when {
                isLoading -> LoadingScreen()
                storageError != null -> StorageErrorScreen(storageError)
                accounts.isEmpty() -> AccountSetupScreen(onSaveAccount)
                else -> Scaffold(
                    bottomBar = {
                        NavigationBar {
                            AppScreen.entries.forEach { screen ->
                                NavigationBarItem(
                                    selected = selectedScreen == screen,
                                    onClick = { onSelectScreen(screen) },
                                    icon = {
                                        Icon(
                                            imageVector = when (screen) {
                                                AppScreen.HOME -> Icons.Filled.Home
                                                AppScreen.ACCOUNTS -> Icons.AutoMirrored.Filled.List
                                            },
                                            contentDescription = screen.label,
                                        )
                                    },
                                    label = { Text(screen.label) },
                                )
                            }
                        }
                    },
                ) { contentPadding ->
                    when (selectedScreen) {
                        AppScreen.HOME -> HomeScreen(
                            accounts = accounts,
                            onViewAccounts = { onSelectScreen(AppScreen.ACCOUNTS) },
                            modifier = Modifier.padding(contentPadding),
                        )
                        AppScreen.ACCOUNTS -> AccountsScreen(
                            accounts = accounts,
                            onSaveAccount = onSaveAccount,
                            onViewHome = { onSelectScreen(AppScreen.HOME) },
                            modifier = Modifier.padding(contentPadding),
                        )
                    }
                }
            }
        }
    }
}

private enum class AppScreen(val label: String) {
    HOME("Home"),
    ACCOUNTS("Accounts"),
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

@androidx.compose.runtime.Composable
private fun HomeScreen(
    accounts: List<AccountWithBalance>,
    onViewAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val balancesByCurrency = accounts
        .groupBy { it.account.currency }
        .mapValues { (_, rows) -> rows.sumOf { it.balanceMinor } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Home", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your account book is set up.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Accounts", style = MaterialTheme.typography.titleMedium)
                Text(
                    accounts.size.toString(),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.headlineLarge,
                )
                balancesByCurrency.forEach { (currency, balance) ->
                    Text(
                        "$currency ${formatMinorUnits(balance)}",
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Text(
            "Next, you can start recording income and expenses.",
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedButton(
            onClick = onViewAccounts,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("View accounts")
        }
    }
}

private fun formatMinorUnits(minor: Long): String {
    val value = BigDecimal.valueOf(minor, 2).setScale(2)
    return "%,.2f".format(java.util.Locale("en", "IN"), value)
}
