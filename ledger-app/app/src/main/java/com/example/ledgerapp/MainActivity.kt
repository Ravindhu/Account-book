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

class MainActivity : ComponentActivity() {
    private val accounts = mutableStateListOf<AccountWithBalance>()
    private val recentEntries = mutableStateListOf<RecentEntry>()
    private var isLoading by mutableStateOf(true)
    private var monthlyCashFlow by mutableStateOf(MonthlyCashFlow(0, 0))
    private var storageError by mutableStateOf<String?>(null)
    private var entryError by mutableStateOf<String?>(null)
    private var isSavingEntry by mutableStateOf(false)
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
                monthlyCashFlow = monthlyCashFlow,
                recentEntries = recentEntries,
                entryError = entryError,
                isSavingEntry = isSavingEntry,
                onSaveEntry = ::saveIncomeOrExpense,
                onClearEntryMessage = { entryError = null },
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
            val month = YearMonth.now()
            val dashboardData = withContext(Dispatchers.IO) {
                val dao = database.accountDao()
                Triple(
                    dao.getAccountsWithBalances(),
                    dao.getMonthlyCashFlow(
                        startDate = month.atDay(1).toString(),
                        endDate = month.plusMonths(1).atDay(1).toString(),
                        currency = "INR",
                    ),
                    dao.getRecentEntries(limit = 5),
                )
            }
            accounts.clear()
            accounts.addAll(dashboardData.first)
            monthlyCashFlow = dashboardData.second
            recentEntries.clear()
            recentEntries.addAll(dashboardData.third)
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

    private fun saveIncomeOrExpense(
        accountId: String,
        kind: String,
        amount: Money,
        description: String,
    ) {
        lifecycleScope.launch {
            entryError = null
            isSavingEntry = true
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    val isIncome = kind == "INCOME"
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = LocalDate.now().toString(),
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
                                accountRef = "EXTERNAL:$kind",
                                side = if (isIncome) "CREDIT" else "DEBIT",
                                amountMinor = amount.minor,
                                currency = amount.currency,
                            ),
                        ),
                    )
                }
                loadAccounts()
                entryError = "Entry saved."
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save income or expense", error)
                entryError = "The entry could not be saved. Check device storage and try again."
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Income or expense entry was rejected", error)
                entryError = error.message ?: "The entry is invalid. Check the details and try again."
            } catch (error: SecureStorageException) {
                Log.e(TAG, "Secure database is unavailable", error)
                entryError = error.message
            } finally {
                isSavingEntry = false
            }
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
    monthlyCashFlow: MonthlyCashFlow,
    recentEntries: List<RecentEntry>,
    entryError: String?,
    isSavingEntry: Boolean,
    onSaveEntry: (String, String, Money, String) -> Unit,
    onClearEntryMessage: () -> Unit,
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
                            monthlyCashFlow = monthlyCashFlow,
                            recentEntries = recentEntries,
                            entryError = entryError,
                            isSavingEntry = isSavingEntry,
                            onSaveEntry = onSaveEntry,
                            onClearEntryMessage = onClearEntryMessage,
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
    monthlyCashFlow: MonthlyCashFlow,
    recentEntries: List<RecentEntry>,
    entryError: String?,
    isSavingEntry: Boolean,
    onSaveEntry: (String, String, Money, String) -> Unit,
    onClearEntryMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedType by rememberSaveable { mutableStateOf("EXPENSE") }
    var selectedAccountId by rememberSaveable { mutableStateOf(accounts.first().account.id) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    val selectedAccount = accounts.firstOrNull { it.account.id == selectedAccountId } ?: accounts.first()
    val inrAccounts = accounts.filter { it.account.currency == "INR" }
    val netWorthMinor = inrAccounts.sumOf { it.balanceMinor }
    val pieSegments = inrAccounts
        .filter { it.balanceMinor > 0L }
        .map { it.account.name to it.balanceMinor }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Home", style = MaterialTheme.typography.headlineMedium)
        Text("Net worth (accounts only)", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    "INR ${formatMinorUnits(netWorthMinor)}",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "Based on account balances; assets, investments, and loans are not included yet.",
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Text(
            "${YearMonth.now().month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)} income and expenses",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CashFlowCard(
                title = "Income",
                amountMinor = monthlyCashFlow.incomeMinor,
                modifier = Modifier.weight(1f),
            )
            CashFlowCard(
                title = "Expenses",
                amountMinor = monthlyCashFlow.expenseMinor,
                modifier = Modifier.weight(1f),
            )
        }

        Text("Account balance breakdown", style = MaterialTheme.typography.titleMedium)
        if (pieSegments.isEmpty()) {
            Text("No positive INR balances to chart yet.")
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountPieChart(pieSegments, Modifier.size(148.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val chartTotal = pieSegments.sumOf { it.second }.toDouble()
                    pieSegments.forEachIndexed { index, (name, amount) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(pieChartColors[index % pieChartColors.size], CircleShape),
                            )
                            Text(
                                "$name · ${"%.0f".format(amount / chartTotal * 100)}%",
                                modifier = Modifier.padding(start = 6.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }

        Text("Recent activity", style = MaterialTheme.typography.titleMedium)
        if (recentEntries.isEmpty()) {
            Text("No income or expenses recorded yet.")
        } else {
            recentEntries.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${entry.date} · ${entry.kind.lowercase().replaceFirstChar(Char::uppercase)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    val sign = if (entry.kind == "INCOME") "+" else "-"
                    Text("$sign${entry.currency} ${formatMinorUnits(entry.amountMinor)}")
                }
            }
        }

        Text(
            "Add income or expense",
            style = MaterialTheme.typography.headlineSmall,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf("EXPENSE" to "Expense", "INCOME" to "Income").forEach { (kind, label) ->
                if (selectedType == kind) {
                    Button(
                        onClick = {
                            selectedType = kind
                            validationMessage = null
                            onClearEntryMessage()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            selectedType = kind
                            validationMessage = null
                            onClearEntryMessage()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { accountMenuExpanded = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Account: ${selectedAccount.account.name} (${selectedAccount.account.currency})")
        }
        DropdownMenu(
            expanded = accountMenuExpanded,
            onDismissRequest = { accountMenuExpanded = false },
        ) {
            accounts.forEach { row ->
                DropdownMenuItem(
                    text = { Text("${row.account.name} (${row.account.currency})") },
                    onClick = {
                        selectedAccountId = row.account.id
                        accountMenuExpanded = false
                        onClearEntryMessage()
                    },
                )
            }
        }
        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = it
                validationMessage = null
                onClearEntryMessage()
            },
            label = { Text("Amount (${selectedAccount.account.currency})") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = {
                description = it
                validationMessage = null
                onClearEntryMessage()
            },
            label = { Text("Description") },
            placeholder = { Text(if (selectedType == "INCOME") "e.g. Salary" else "e.g. Groceries") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        validationMessage?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
        }
        entryError?.let { message ->
            Text(
                message,
                color = if (message == "Entry saved.") {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        Button(
            enabled = !isSavingEntry,
            onClick = {
                val parsedAmount = try {
                    Money.fromDecimal(BigDecimal(amountText.trim()), selectedAccount.account.currency)
                } catch (_: NumberFormatException) {
                    validationMessage = "Enter a valid amount."
                    return@Button
                } catch (_: IllegalArgumentException) {
                    validationMessage = "Enter a supported account currency and valid amount."
                    return@Button
                } catch (_: ArithmeticException) {
                    validationMessage = "That amount is too large."
                    return@Button
                }
                if (parsedAmount.minor <= 0L) {
                    validationMessage = "Amount must be greater than zero."
                } else if (description.isBlank()) {
                    validationMessage = "Enter a description."
                } else {
                    validationMessage = null
                    onSaveEntry(selectedAccount.account.id, selectedType, parsedAmount, description.trim())
                    amountText = ""
                    description = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isSavingEntry) "Saving..." else "Save entry")
        }

        Text(
            "${accounts.size} accounts available",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@androidx.compose.runtime.Composable
private fun CashFlowCard(title: String, amountMinor: Long, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                "INR ${formatMinorUnits(amountMinor)}",
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun AccountPieChart(segments: List<Pair<String, Long>>, modifier: Modifier = Modifier) {
    val total = segments.sumOf { it.second }.toDouble()
    Canvas(modifier = modifier) {
        var startAngle = -90f
        val diameter = minOf(size.width, size.height)
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val chartSize = Size(diameter, diameter)
        segments.forEachIndexed { index, (_, amount) ->
            val sweepAngle = (amount.toDouble() / total * 360.0).toFloat()
            drawArc(
                color = pieChartColors[index % pieChartColors.size],
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = topLeft,
                size = chartSize,
            )
            startAngle += sweepAngle
        }
    }
}

private val pieChartColors = listOf(
    Color(0xFF315C72),
    Color(0xFFD17A43),
    Color(0xFF5C8D68),
    Color(0xFF9873A6),
    Color(0xFFC5A54A),
    Color(0xFF507CA8),
)

private fun formatMinorUnits(minor: Long): String {
    val value = BigDecimal.valueOf(minor, 2).setScale(2)
    return "%,.2f".format(java.util.Locale("en", "IN"), value)
}
