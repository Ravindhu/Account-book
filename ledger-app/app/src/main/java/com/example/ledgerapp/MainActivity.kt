package com.example.ledgerapp

import com.example.ledgerapp.data.AssetValuationEntity
import com.example.ledgerapp.assets.REVALUED_ON_KEY
import com.example.ledgerapp.assets.REVALUED_KEY
import com.example.ledgerapp.assets.AssetPledgeDraft
import com.example.ledgerapp.assets.PledgeRepaymentDraft
import com.example.ledgerapp.assets.assetCostBasis
import com.example.ledgerapp.assets.assetPurchaseDate
import com.example.ledgerapp.assets.calcAsset
import org.json.JSONArray
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Settings
import com.example.ledgerapp.data.AccountTxnRow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import com.example.ledgerapp.ui.ItemActionsDialog
import androidx.compose.foundation.combinedClickable
import com.example.ledgerapp.networth.NetWorthModules

import com.example.ledgerapp.assets.decodeAssetFields
import android.view.WindowManager
import android.os.SystemClock
import android.database.SQLException
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import com.example.ledgerapp.backup.BackupCrypto
import com.example.ledgerapp.backup.GoogleDriveBackup
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import androidx.activity.result.IntentSenderRequest
import com.example.ledgerapp.backup.BackupData
import com.example.ledgerapp.backup.BackupException
import com.example.ledgerapp.backup.RestorePreview
import com.example.ledgerapp.ui.BackupUi
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.foundation.clickable
import com.example.ledgerapp.data.ChitInstalmentEntity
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
import androidx.compose.ui.text.font.FontWeight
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
import java.math.RoundingMode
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
import com.example.ledgerapp.data.EntryAttachmentEntity
import com.example.ledgerapp.data.EntryPhotos
import com.example.ledgerapp.data.AssetEntity
import com.example.ledgerapp.data.AssetPledgeEntity
import com.example.ledgerapp.data.AssetPledgeInfo
import com.example.ledgerapp.data.PledgeRepaymentEntity
import com.example.ledgerapp.data.InventoryEntity
import com.example.ledgerapp.data.PledgeEntity
import com.example.ledgerapp.data.PledgePaymentEntity
import com.example.ledgerapp.data.BorrowerEntity
import com.example.ledgerapp.data.LoanEntity
import com.example.ledgerapp.data.ChitEntity
import com.example.ledgerapp.data.ChitStageEntity
import com.example.ledgerapp.chits.paymentModelFromLabel
import com.example.ledgerapp.ui.StageSave
import com.example.ledgerapp.data.PfEntity
import com.example.ledgerapp.data.SymbolPriceEntity
import com.example.ledgerapp.data.TradeEntity
import com.example.ledgerapp.networth.netWorthReport
import com.example.ledgerapp.networth.NetWorthReport
import com.example.ledgerapp.networth.NetWorthInput
import com.example.ledgerapp.data.SubCategoryEntity
import com.example.ledgerapp.data.InstallmentEntity
import com.example.ledgerapp.data.BusinessEntity
import com.example.ledgerapp.trading.holdingsOf
import com.example.ledgerapp.data.BusinessTransferEntity
import com.example.ledgerapp.data.BusinessValuationEntity
import com.example.ledgerapp.business.summarizeBusiness
import com.example.ledgerapp.data.RecurringEntity
import com.example.ledgerapp.data.CustomCategoryEntity
import com.example.ledgerapp.ui.CustomCategories
import com.example.ledgerapp.ui.CustomCategory
import com.example.ledgerapp.ui.EntrySave
import com.example.ledgerapp.ui.decodeFields
import com.example.ledgerapp.ui.encodeFields
import com.example.ledgerapp.recurring.DueItem
import com.example.ledgerapp.recurring.RecurringDraft
import com.example.ledgerapp.data.BudgetEntity
import com.example.ledgerapp.data.ObligationEntity
import com.example.ledgerapp.data.ObligationEventEntity
import com.example.ledgerapp.obligations.Cadence
import com.example.ledgerapp.obligations.ObligationDraft
import com.example.ledgerapp.obligations.nextDueAfter

import com.example.ledgerapp.borrowers.repaymentOutstanding
import com.example.ledgerapp.assets.parseRupees

import com.example.ledgerapp.inventory.InventoryKind
import com.example.ledgerapp.inventory.calcInventory
import com.example.ledgerapp.assets.encodeAssetFields as encodeFields
import com.example.ledgerapp.assets.AssetType
import com.example.ledgerapp.assets.encodeAssetFields
import com.example.ledgerapp.data.FxPostingRow
import com.example.ledgerapp.ui.toInrMinor
import androidx.compose.material3.FilterChip
import com.example.ledgerapp.ui.AppShell
import com.example.ledgerapp.ui.CATEGORY_REF_PREFIX
import com.example.ledgerapp.ui.isReleased
import com.example.ledgerapp.ui.mainCategoryOf
import com.example.ledgerapp.ui.AppSettings
import com.example.ledgerapp.ui.NetWorthToggle
import com.example.ledgerapp.ui.LedgerTheme
import com.example.ledgerapp.ui.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.ledgerapp.ui.LockScreen
import com.example.ledgerapp.ui.PeriodState

class MainActivity : FragmentActivity() {
    private val accounts = mutableStateListOf<AccountWithBalance>()
    private val entries = mutableStateListOf<EntryRow>()
    private val entryAttachments = mutableStateListOf<EntryAttachmentEntity>()
    private val assets = mutableStateListOf<AssetEntity>()
    private val assetPledges = mutableStateListOf<AssetPledgeInfo>()
    private val pledgeRepayments = mutableStateListOf<PledgeRepaymentEntity>()
    private val inventory = mutableStateListOf<InventoryEntity>()
    private val pledges = mutableStateListOf<PledgeEntity>()
    private val pledgePayments = mutableStateListOf<PledgePaymentEntity>()
    private val borrowers = mutableStateListOf<BorrowerEntity>()
    private val loans = mutableStateListOf<LoanEntity>()
    private val chits = mutableStateListOf<ChitEntity>()
    private val chitInstalments = mutableStateListOf<ChitInstalmentEntity>()
    private val chitStages = mutableStateListOf<ChitStageEntity>()
    private val pfAccounts = mutableStateListOf<PfEntity>()
    private val trades = mutableStateListOf<TradeEntity>()
    private val prices = mutableStateListOf<SymbolPriceEntity>()
    private val bizTransfers = mutableStateListOf<BusinessTransferEntity>()
    private val bizValuations = mutableStateListOf<BusinessValuationEntity>()
    private val recurring = mutableStateListOf<RecurringEntity>()
    private val budgets = mutableStateListOf<BudgetEntity>()
    private var pendingBackupPassword: String? = null
    private val restoreFileState = mutableStateOf<ByteArray?>(null)
    private val restorePreviewState = mutableStateOf<RestorePreview?>(null)
    private val createBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val password = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && password != null) writeEncryptedBackup(uri, password)
    }
    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) writeCsvZip(uri) }
    /** Runs once Google has given the app access to the Drive app folder. */
    private var pendingDriveAction: ((String) -> Unit)? = null
    private val driveAuthLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val action = pendingDriveAction
        pendingDriveAction = null
        val token = runCatching {
            Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data).accessToken
        }.getOrNull()
        if (token != null && action != null) {
            action(token)
        } else {
            Toast.makeText(this, "Google sign-in was not completed.", Toast.LENGTH_LONG).show()
        }
    }
    private val openRestoreLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) readRestoreFile(uri) }
    private val obligations = mutableStateListOf<ObligationEntity>()
    private var netWorthInput by mutableStateOf<NetWorthInput?>(null)
    private val businesses = mutableStateListOf<BusinessEntity>()
    private val installments = mutableStateListOf<InstallmentEntity>()
    private val subCategories = mutableStateListOf<SubCategoryEntity>()
    private var isLoading by mutableStateOf(true)
    private var storageError by mutableStateOf<String?>(null)
    private var locked by mutableStateOf(true)
    private var lockOn by mutableStateOf(false)
    private var themeMode by mutableStateOf(ThemeMode.SYSTEM)
    private var autoLockMinutes by mutableStateOf(5)
    private var blockCapture by mutableStateOf(true)
    private var stoppedAtMillis = 0L
    private var lockMessage by mutableStateOf("Unlock with your fingerprint or screen lock to continue.")
    private val period = PeriodState()
    private lateinit var database: LedgerDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locked = lockEnabled()
        lockOn = locked
        themeMode = runCatching {
            ThemeMode.valueOf(
                getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
                    ?: ThemeMode.SYSTEM.name,
            )
        }.getOrDefault(ThemeMode.SYSTEM)
        autoLockMinutes = getSharedPreferences(PREFS, MODE_PRIVATE).getInt(KEY_AUTO_LOCK_MINUTES, 5)
        blockCapture = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_BLOCK_CAPTURE, true)
        applyCaptureBlock()
        AppSettings.init(getSharedPreferences(PREFS, MODE_PRIVATE))
        try {
            database = LedgerDatabase.open(this, SecureStorageKey(this).getOrCreate())
        } catch (error: SecureStorageException) {
            storageError = error.message
            isLoading = false
        }

        setContent {
            LedgerTheme(
                darkTheme = when (themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                },
            ) {
                AccountBookScreen(
                    accounts = accounts,
                    entries = entries,
                    entryAttachments = entryAttachments,
                    isLoading = isLoading,
                    storageError = storageError,
                    locked = locked,
                    lockMessage = lockMessage,
                    period = period,
                    report = netWorthInput?.let { netWorthReport(it, AppSettings.excludedModules.toSet()) },
                    businesses = businesses,
                    onSaveBusiness = ::saveBusiness,
                    installments = installments,
                    onSaveInstallment = ::saveInstallment,
                    onPayInstallment = ::payInstallment,
                    onDeleteInstallment = ::deleteInstallment,
                    subCategories = subCategories,
                    onSaveSubCategory = ::saveSubCategory,
                    onDeleteSubCategory = ::deleteSubCategory,
                    onWriteOffLoan = ::writeOffLoan,
                    assets = assets,
                    onSaveAsset = ::saveAsset,
                    onLinkAssetPurchase = ::linkAssetPurchase,
                    onSellAsset = ::sellAsset,
                    inventory = inventory,
                    pledges = pledges,
                    pledgePayments = pledgePayments,
                    borrowers = borrowers,
                    loans = loans,
                    onSaveBorrower = ::saveBorrower,
                    onSaveLoan = ::saveLoan,
                    onRepay = ::recordRepayment,
                    onArchive = { id, reason -> setBorrowerArchived(id, reason) },
                    onReopen = { id -> setBorrowerArchived(id, null) },
                    chits = chits,
                    chitInstalments = chitInstalments,
                    chitStages = chitStages,
                    onSetChitStage = ::setChitStage,
                    onDeleteEntry = ::deleteEntry,
                    onRevalueAsset = ::saveRevaluation,
                    assetPledges = assetPledges,
                    pledgeRepayments = pledgeRepayments,
                    onPledgeAsset = ::pledgeAsset,
                    onRepayPledge = ::repayPledge,
                    onSaveChit = ::saveChit,
                    onEditChit = ::editChit,
                    onSetChitInstalment = ::setChitInstalment,
                    onMarkChitPaid = ::markChitPaid,
                    onRecordPrize = ::recordChitPrize,
                    onSetChitValue = ::setChitValue,
                    onDeleteChit = ::deleteChit,
                    pfAccounts = pfAccounts,
                    onSavePf = ::savePf,
                    onAdjustPf = ::adjustPf,
                    trades = trades,
                    prices = prices,
                    onSaveTrade = ::saveTrade,
                    onSetPrice = ::setPrice,
                    bizTransfers = bizTransfers,
                    bizValuations = bizValuations,
                    onSaveTransfer = ::saveTransfer,
                    onLinkBusinessTransfer = ::linkBusinessTransfer,
                    onSaveValuation = ::saveValuation,
                    recurring = recurring,
                    onSaveRecurring = ::saveRecurring,
                    onConfirmRecurring = ::confirmRecurring,
                    budgets = budgets,
                    onSaveBudget = ::saveBudget,
                    obligations = obligations,
                    onSaveObligation = ::saveObligation,
                    onPayObligation = ::payObligation,
                    onSkipObligation = ::skipObligation,
                    lockOn = lockOn,
                    onSetLock = ::changeLockFromSettings,
                    onSaveCategory = ::saveCustomCategory,
                    onLockNow = ::lockNow,
                    themeMode = themeMode,
                    onSetTheme = ::saveThemeMode,
                    autoLockMinutes = autoLockMinutes,
                    onSetAutoLock = ::setAutoLock,
                    blockCapture = blockCapture,
                    onSetBlockCapture = ::saveBlockCapture,
                    onDeleteBudget = ::deleteBudget,
                    onDeleteObligation = ::deleteObligation,
                    onReleasePledge = ::releasePledge,
                    backup = BackupUi(
                        hasRestoreFile = restoreFileState.value != null,
                        restorePreview = restorePreviewState.value,
                        onCreate = ::startBackup,
                        onCreateGoogle = ::startDriveBackup,
                        onRestoreGoogle = ::restoreFromDrive,
                        onExportCsv = ::startCsvExport,
                        onPickRestoreFile = ::pickRestoreFile,
                        onUnlockRestore = ::unlockRestore,
                        onConfirmRestore = ::confirmRestore,
                        onCancelRestore = ::cancelRestore,
                    ),
                    onSaveInventory = ::saveInventory,
                    onLinkInventoryPurchase = ::linkInventoryPurchase,
                    onSavePledge = ::savePledge,
                    onLinkInventoryPledge = ::linkInventoryPledge,
                    onAuthenticate = ::requireUnlock,
                    onSaveAccount = ::saveAccount,
                    onUpdateAccount = ::updateAccount,
                    onDeleteAccount = ::deleteAccount,
                    loadAccountTransactions = ::loadAccountTransactions,
                    onPostBalanceAdjustment = ::postBalanceAdjustment,
                    onLockChoice = ::setFingerprintLock,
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
        if (lockEnabled() && !locked && awayLongEnough()) locked = true
        if (locked) requireUnlock()
    }

    override fun onStop() {
        super.onStop()
        stoppedAtMillis = SystemClock.elapsedRealtime()
    }

    /** True once the app has been away for the auto-lock time. Zero means lock every time. */
    private fun awayLongEnough(): Boolean =
        SystemClock.elapsedRealtime() - stoppedAtMillis >= autoLockMinutes * 60_000L

    private fun setAutoLock(minutes: Int) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(KEY_AUTO_LOCK_MINUTES, minutes).apply()
        autoLockMinutes = minutes
    }

    private fun saveBlockCapture(enabled: Boolean) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_BLOCK_CAPTURE, enabled).apply()
        blockCapture = enabled
        applyCaptureBlock()
    }

    private fun applyCaptureBlock() {
        if (blockCapture) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun deleteBudget(category: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.budgetDao().delete(category) }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not remove budget", error)
                Toast.makeText(this@MainActivity, "The budget could not be removed.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteObligation(id: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.obligationDao().delete(id) }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Obligation deleted.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete obligation", error)
                Toast.makeText(this@MainActivity, "The obligation could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun lockEnabled(): Boolean =
        getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_FINGERPRINT_LOCK, false)

    /** Chosen on the first account setup screen. Applies from the next time the app is opened. */
    private fun setFingerprintLock(enabled: Boolean) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_FINGERPRINT_LOCK, enabled).apply()
        lockOn = enabled
    }

    /** From Settings. Turning the lock on needs a fingerprint or screen lock already set up on the phone. */
    private fun changeLockFromSettings(enabled: Boolean) {
        if (enabled) {
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                Toast.makeText(this, "Set up a fingerprint or screen lock on this phone first.", Toast.LENGTH_LONG).show()
                return
            }
        }
        setFingerprintLock(enabled)
    }

    private fun saveThemeMode(mode: ThemeMode) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_THEME_MODE, mode.name).apply()
        themeMode = mode
    }

    private fun lockNow() {
        if (!lockOn) {
            Toast.makeText(this, "Turn on the app lock first.", Toast.LENGTH_SHORT).show()
            return
        }
        lockMessage = "Unlock with your fingerprint or screen lock to continue."
        locked = true
    }

    /** Asks for fingerprint or the phone's screen lock. Nothing is shown until this succeeds. */
    private fun requireUnlock() {
        if (!lockEnabled()) {
            locked = false
            return
        }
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

    private fun saveAccount(name: String, type: AccountType, openingBalance: Money, fxRate: String?) {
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
                            fxRate = if (openingBalance.currency == "INR") null else fxRate,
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

    /** Adds an asset. When it has a cost and a paying account, the money leaves that account. */
    private fun saveAsset(type: AssetType, name: String, values: Map<String, String>, paidFromAccountId: String?) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val cost = assetCostBasis(type, values)
                    val linkedAccount = paidFromAccountId?.takeIf { cost > 0L }
                    val asset = AssetEntity(
                        id = UUID.randomUUID().toString(),
                        type = type.name,
                        name = name,
                        fieldsJson = encodeAssetFields(values),
                        createdAt = System.currentTimeMillis(),
                        paidFromAccountId = linkedAccount,
                    )
                    if (linkedAccount == null) {
                        database.assetDao().insert(asset)
                    } else {
                        val transactionId = UUID.randomUUID().toString()
                        database.accountDao().recordAssetPurchase(
                            asset = asset,
                            transaction = pledgeTransaction(transactionId, assetPurchaseDate(values), "Bought: $name", "WEALTH_PURCHASE"),
                            postings = listOf(
                                pledgePosting(transactionId, "EXTERNAL:ASSET:${asset.id}", "DEBIT", cost),
                                pledgePosting(transactionId, "ACCOUNT:$linkedAccount", "CREDIT", cost),
                            ),
                        )
                    }
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save asset", error)
                Toast.makeText(this@MainActivity, "The asset could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Adds an item. When it has a cost and a paying account, the money leaves that account. */
    private fun saveInventory(kind: InventoryKind, name: String, values: Map<String, String>, paidFromAccountId: String?) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val item = InventoryEntity(
                        id = UUID.randomUUID().toString(),
                        kind = kind.name,
                        name = name,
                        fieldsJson = encodeFields(values),
                        createdAt = System.currentTimeMillis(),
                    )
                    val cost = calcInventory(item).cost
                    val purchaseDate = values["purchaseDate"]?.takeIf { it.isNotBlank() }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
                    val linkedAccount = paidFromAccountId?.takeIf { cost > 0L }
                    if (linkedAccount == null) {
                        database.inventoryDao().insert(item)
                    } else {
                        val transactionId = UUID.randomUUID().toString()
                        database.accountDao().recordInventoryPurchase(
                            item = item.copy(paidFromAccountId = linkedAccount),
                            transaction = pledgeTransaction(transactionId, purchaseDate, "Bought: $name", "WEALTH_PURCHASE"),
                            postings = listOf(
                                pledgePosting(transactionId, "EXTERNAL:ITEM:${item.id}", "DEBIT", cost),
                                pledgePosting(transactionId, "ACCOUNT:$linkedAccount", "CREDIT", cost),
                            ),
                        )
                    }
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save inventory item", error)
                Toast.makeText(this@MainActivity, "The item could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not save inventory item", error)
                Toast.makeText(this@MainActivity, "The item could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records the account a loan from before this was kept was paid into. The loan money goes into that account now. */
    private fun linkInventoryPledge(pledge: PledgeEntity, accountId: String) {
        if (accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the loan money went into.", Toast.LENGTH_SHORT).show()
            return
        }
        val fields = decodeAssetFields(pledge.fieldsJson)
        val loanMinor = parseRupees(fields["loan"])
        if (loanMinor <= 0L) {
            Toast.makeText(this, "This loan has no amount recorded.", Toast.LENGTH_LONG).show()
            return
        }
        val startDate = runCatching { LocalDate.parse(fields["start"].orEmpty()) }.getOrElse { LocalDate.now() }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().linkInventoryPledge(
                        pledgeId = pledge.id,
                        accountId = accountId,
                        transaction = pledgeTransaction(transactionId, startDate, "Loan against item: ${pledge.lender}", "PLEDGE_LOAN"),
                        postings = listOf(
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "DEBIT", loanMinor),
                            pledgePosting(transactionId, "EXTERNAL:LIABILITY:${pledge.id}", "CREDIT", loanMinor),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Paying account recorded.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not link pledge", error)
                Toast.makeText(this@MainActivity, "The paying account could not be recorded.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Pledge already linked", error)
                Toast.makeText(this@MainActivity, "This loan already has a paying account.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Books a loan taken against an item. The loan money goes into the chosen account, and the loan
     * is recorded as owed. Net worth still counts what is owed through the pledge's payments.
     */
    private fun savePledge(lender: String, values: Map<String, String>) {
        val accountId = values["accountId"].orEmpty()
        val loanMinor = parseRupees(values["loan"])
        if (accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the loan money goes into.", Toast.LENGTH_SHORT).show()
            return
        }
        val pledgeId = UUID.randomUUID().toString()
        val transactionId = UUID.randomUUID().toString()
        val startDate = runCatching { LocalDate.parse(values["start"].orEmpty()) }.getOrElse { LocalDate.now() }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.accountDao().recordInventoryPledge(
                        pledge = PledgeEntity(
                            id = pledgeId,
                            lender = lender,
                            itemId = values["item"].orEmpty(),
                            fieldsJson = encodeFields(values),
                            createdAt = System.currentTimeMillis(),
                            paidFromAccountId = accountId,
                        ),
                        transaction = pledgeTransaction(transactionId, startDate, "Loan against item: $lender", "PLEDGE_LOAN"),
                        postings = listOf(
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "DEBIT", loanMinor),
                            pledgePosting(transactionId, "EXTERNAL:LIABILITY:$pledgeId", "CREDIT", loanMinor),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save pledge", error)
                Toast.makeText(this@MainActivity, "The pledge could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Pledge was rejected", error)
                Toast.makeText(this@MainActivity, "The pledge could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * The postings for a loan given or taken, or for a repayment on it. Lent money leaves the chosen
     * account when given and comes back on repayment; borrowed money is the reverse.
     */
    private fun lendingPostings(
        transactionId: String,
        lent: Boolean,
        repayment: Boolean,
        loanId: String,
        accountId: String,
        amountMinor: Long,
    ): List<PostingEntity> {
        val loanRef = if (lent) "EXTERNAL:LOAN:$loanId" else "EXTERNAL:OWED:$loanId"
        val accountInflow = lent == repayment
        return listOf(
            pledgePosting(transactionId, "ACCOUNT:$accountId", if (accountInflow) "DEBIT" else "CREDIT", amountMinor),
            pledgePosting(transactionId, loanRef, if (accountInflow) "CREDIT" else "DEBIT", amountMinor),
        )
    }

    /** Saves a borrower with their first loan. The money moves through the account chosen on the form. */
    private fun saveBorrower(values: Map<String, String>) {
        lifecycleScope.launch {
            try {
                val accountId = values["accountId"].orEmpty()
                if (accountId.isBlank()) {
                    Toast.makeText(this@MainActivity, "Choose the account the money moves through.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val borrowerId = UUID.randomUUID().toString()
                val direction = if (values["direction"] == "Borrowed") "BORROWED" else "LENT"
                val name = values["name"].orEmpty().trim()
                val loan = loanFrom(borrowerId, values)
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().recordLoanOpened(
                        borrower = BorrowerEntity(
                            id = borrowerId,
                            direction = direction,
                            name = name,
                            status = "ACTIVE",
                            archiveReason = null,
                            createdAt = System.currentTimeMillis(),
                        ),
                        loan = loan,
                        transaction = pledgeTransaction(
                            transactionId,
                            loanDate(loan),
                            "Loan ${if (direction == "LENT") "given" else "taken"}: $name",
                            "WEALTH_TRANSFER",
                        ),
                        postings = lendingPostings(transactionId, direction == "LENT", false, loan.id, accountId, loan.principalMinor),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save borrower", error)
                Toast.makeText(this@MainActivity, "The borrower could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not save borrower", error)
                Toast.makeText(this@MainActivity, "The loan could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Gives or takes another loan from an existing borrower. */
    private fun saveLoan(borrowerId: String, values: Map<String, String>) {
        lifecycleScope.launch {
            try {
                val accountId = values["accountId"].orEmpty()
                val borrower = borrowers.firstOrNull { it.id == borrowerId }
                if (borrower == null || accountId.isBlank()) {
                    Toast.makeText(this@MainActivity, "Choose the account the money moves through.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val loan = loanFrom(borrowerId, values)
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().recordLoanOpened(
                        borrower = null,
                        loan = loan,
                        transaction = pledgeTransaction(
                            transactionId,
                            loanDate(loan),
                            "Loan ${if (borrower.direction == "LENT") "given" else "taken"}: ${borrower.name}",
                            "WEALTH_TRANSFER",
                        ),
                        postings = lendingPostings(transactionId, borrower.direction == "LENT", false, loan.id, accountId, loan.principalMinor),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save loan", error)
                Toast.makeText(this@MainActivity, "The loan could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not save loan", error)
                Toast.makeText(this@MainActivity, "The loan could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loanDate(loan: LoanEntity): LocalDate =
        runCatching { LocalDate.parse(loan.startDate) }.getOrDefault(LocalDate.now())

    private fun loanFrom(borrowerId: String, values: Map<String, String>): LoanEntity {
        val principal = parseRupees(values["principal"])
        return LoanEntity(
            id = UUID.randomUUID().toString(),
            borrowerId = borrowerId,
            principalMinor = principal,
            outstandingMinor = principal,
            rate = values["rate"].orEmpty().trim(),
            startDate = values["start"].orEmpty(),
            dueDate = values["due"].orEmpty(),
            status = "OPEN",
            createdAt = System.currentTimeMillis(),
        )
    }

    /** Records a repayment on a loan. The money moves into or out of the chosen account. */
    private fun recordRepayment(loanId: String, amountText: String, accountId: String) {
        val loan = loans.firstOrNull { it.id == loanId } ?: return
        val borrower = borrowers.firstOrNull { it.id == loan.borrowerId } ?: return
        val amount = parseRupees(amountText)
        if (amount <= 0L) {
            Toast.makeText(this, "Enter the repayment amount.", Toast.LENGTH_SHORT).show()
            return
        }
        if (accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the money moves through.", Toast.LENGTH_SHORT).show()
            return
        }
        val left = repaymentOutstanding(loan.outstandingMinor, amount)
        val applied = loan.outstandingMinor - left
        if (applied <= 0L) {
            Toast.makeText(this, "This loan is already paid.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().recordLoanRepayment(
                        loan = loan.copy(outstandingMinor = left, status = if (left == 0L) "CLOSED" else "OPEN"),
                        transaction = pledgeTransaction(
                            transactionId,
                            LocalDate.now(),
                            "Loan repayment: ${borrower.name}",
                            "WEALTH_TRANSFER",
                        ),
                        postings = lendingPostings(transactionId, borrower.direction == "LENT", true, loan.id, accountId, applied),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record repayment", error)
                Toast.makeText(this@MainActivity, "The repayment could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not record repayment", error)
                Toast.makeText(this@MainActivity, "The repayment could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setBorrowerArchived(borrowerId: String, reason: String?) {
        val borrower = borrowers.firstOrNull { it.id == borrowerId } ?: return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.borrowerDao().update(
                        borrower.copy(
                            status = if (reason == null) "ACTIVE" else "ARCHIVED",
                            archiveReason = reason,
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update borrower", error)
                Toast.makeText(this@MainActivity, "The change could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveChit(values: Map<String, String>) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.chitDao().insert(
                        ChitEntity(
                            id = UUID.randomUUID().toString(),
                            name = values["name"].orEmpty().trim(),
                            monthly = parseRupees(values["monthly"]),
                            every = values["every"]?.filter { it.isDigit() }?.toIntOrNull() ?: 1,
                            paid = values["paid"]?.toIntOrNull() ?: 0,
                            total = values["total"]?.toIntOrNull() ?: 0,
                            prize = 0L,
                            wonMonth = 0,
                            minBid = values["minBid"]?.toDoubleOrNull() ?: 1.0,
                            commPct = values["commPct"]?.toDoubleOrNull() ?: 0.0,
                            bidPct = null,
                            assumedBid = null,
                            borrowRatePct = values["borrowRate"]?.toDoubleOrNull() ?: 12.0,
                            reinvestRatePct = values["reinvestRate"]?.toDoubleOrNull() ?: 7.5,
                            lendRatePct = values["lendRate"]?.toDoubleOrNull() ?: 18.0,
                            lendReinvestPct = values["lendReinvest"]?.toDoubleOrNull() ?: 12.0,
                            paymentModel = paymentModelFromLabel(values["model"]),
                            tickSizeMinor = parseRupees(values["tickSize"]).takeIf { it > 0L } ?: 1_000_000L,
                            createdAt = System.currentTimeMillis(),
                            organiser = values["organiser"]?.trim()?.ifBlank { null },
                            startDate = values["startDate"]?.ifBlank { null },
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save chit", error)
                Toast.makeText(this@MainActivity, "The chit could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Replaces the details of an existing chit. Prize and bid already recorded are kept. */
    private fun editChit(id: String, values: Map<String, String>) {
        val chit = chits.firstOrNull { it.id == id } ?: return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.chitDao().update(
                        chit.copy(
                            name = values["name"].orEmpty().trim(),
                            monthly = parseRupees(values["monthly"]),
                            every = values["every"]?.filter { it.isDigit() }?.toIntOrNull() ?: chit.every,
                            paid = (values["paid"]?.toIntOrNull() ?: chit.paid).coerceIn(0, values["total"]?.toIntOrNull() ?: chit.total),
                            total = values["total"]?.toIntOrNull() ?: chit.total,
                            minBid = values["minBid"]?.toDoubleOrNull() ?: chit.minBid,
                            commPct = values["commPct"]?.toDoubleOrNull() ?: chit.commPct,
                            borrowRatePct = values["borrowRate"]?.toDoubleOrNull() ?: chit.borrowRatePct,
                            reinvestRatePct = values["reinvestRate"]?.toDoubleOrNull() ?: chit.reinvestRatePct,
                            lendRatePct = values["lendRate"]?.toDoubleOrNull() ?: chit.lendRatePct,
                            lendReinvestPct = values["lendReinvest"]?.toDoubleOrNull() ?: chit.lendReinvestPct,
                            paymentModel = paymentModelFromLabel(values["model"]),
                            tickSizeMinor = parseRupees(values["tickSize"]).takeIf { it > 0L } ?: chit.tickSizeMinor,
                            organiser = values["organiser"]?.trim()?.ifBlank { null },
                            startDate = values["startDate"]?.ifBlank { null },
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update chit", error)
                Toast.makeText(this@MainActivity, "The chit could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Saves one auction stage: its discount, months for the bid, gap, monthly amount paid and lending period. */
    private fun setChitStage(chitId: String, stageNo: Int, save: StageSave) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.chitDao().setStage(
                        ChitStageEntity(
                            chitId = chitId,
                            stageNo = stageNo,
                            discountMinor = save.discountMinor,
                            monthsForBid = save.monthsForBid,
                            instalmentOverrideMinor = save.monthlyPaidMinor,
                            gapMonths = save.gapMonths,
                            lendMonths = save.lendMonths,
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save chit stage", error)
                Toast.makeText(this@MainActivity, "The stage could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Sets the amount paid for one instalment, or removes it (null) so the monthly amount applies again. */
    /**
     * Saves an instalment paid. The change from the amount already recorded moves through the chosen account;
     * an instalment recorded before this was kept is posted in full the first time it is edited.
     */
    private fun setChitInstalment(chitId: String, installment: Int, amountMinor: Long?, accountId: String?) {
        val previous = chitInstalments.firstOrNull { it.chitId == chitId && it.installment == installment }?.amountMinor ?: 0L
        val delta = (amountMinor ?: 0L) - previous
        if (delta != 0L && accountId.isNullOrBlank()) {
            Toast.makeText(this, "Choose the account the money moves through.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (delta != 0L) {
                        val transactionId = UUID.randomUUID().toString()
                        database.accountDao().recordWealthTransfer(
                            transaction = pledgeTransaction(
                                transactionId,
                                LocalDate.now(),
                                "Chit instalment $installment",
                                "WEALTH_TRANSFER",
                            ),
                            postings = chitPostings(
                                transactionId,
                                chitId,
                                accountId.orEmpty(),
                                kotlin.math.abs(delta),
                                intoChit = delta > 0L,
                            ),
                        )
                    }
                    if (amountMinor == null) {
                        database.chitDao().clearInstalment(chitId, installment)
                    } else {
                        database.chitDao().setInstalment(ChitInstalmentEntity(chitId, installment, amountMinor))
                    }
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update instalment", error)
                Toast.makeText(this@MainActivity, "The instalment could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not update instalment", error)
                Toast.makeText(this@MainActivity, "The instalment could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Every transaction that touches one account, newest first. */
    private suspend fun loadAccountTransactions(accountId: String): List<AccountTxnRow> =
        withContext(Dispatchers.IO) { database.accountDao().getAccountTransactions(accountId) }

    /** Sets an asset's market value. This is not cash: no bank or cash balance changes. */
    /** Books a loan against an asset: money in, a liability, the asset marked PLEDGED, and any fee as a charge. */
    private fun pledgeAsset(asset: AssetEntity, draft: AssetPledgeDraft) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val pledgeId = UUID.randomUUID().toString()
                    val transactionId = UUID.randomUUID().toString()
                    val lender = draft.lender.trim()
                    val postings = mutableListOf(
                        pledgePosting(transactionId, "ACCOUNT:${draft.accountId}", "DEBIT", draft.sanctionedMinor),
                        pledgePosting(transactionId, "EXTERNAL:LIABILITY:$pledgeId", "CREDIT", draft.sanctionedMinor),
                    )
                    if (draft.feeMinor > 0L) {
                        postings += pledgePosting(transactionId, "ACCOUNT:${draft.accountId}", "CREDIT", draft.feeMinor)
                        postings += pledgePosting(transactionId, "EXTERNAL:LOAN_CHARGES", "DEBIT", draft.feeMinor)
                    }
                    database.accountDao().createAssetPledge(
                        pledge = AssetPledgeEntity(
                            id = pledgeId,
                            assetId = asset.id,
                            lender = lender,
                            sanctionedMinor = draft.sanctionedMinor,
                            feeMinor = draft.feeMinor,
                            depositAccountId = draft.accountId,
                            ratePct = draft.ratePct,
                            startDate = draft.startDate.toString(),
                            status = "OPEN",
                            createdAt = System.currentTimeMillis(),
                        ),
                        transaction = pledgeTransaction(
                            transactionId,
                            draft.startDate,
                            "Pledge loan: ${asset.name} ($lender)",
                            "PLEDGE_LOAN",
                        ),
                        postings = postings,
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Asset pledged.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not pledge asset", error)
                Toast.makeText(this@MainActivity, "The pledge could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not pledge asset", error)
                Toast.makeText(this@MainActivity, "This asset cannot be pledged now.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records a repayment: principal reduces the loan, interest is an expense, both paid from the chosen account. */
    private fun repayPledge(pledge: AssetPledgeInfo, draft: PledgeRepaymentDraft) {
        lifecycleScope.launch {
            try {
                val cleared = withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    val postings = mutableListOf<PostingEntity>()
                    if (draft.principalMinor > 0L) {
                        postings += pledgePosting(transactionId, "EXTERNAL:LIABILITY:${pledge.id}", "DEBIT", draft.principalMinor)
                        postings += pledgePosting(transactionId, "ACCOUNT:${draft.accountId}", "CREDIT", draft.principalMinor)
                    }
                    if (draft.interestMinor > 0L) {
                        postings += pledgePosting(transactionId, "EXTERNAL:INTEREST_EXPENSE", "DEBIT", draft.interestMinor)
                        postings += pledgePosting(transactionId, "ACCOUNT:${draft.accountId}", "CREDIT", draft.interestMinor)
                    }
                    database.accountDao().recordPledgeRepayment(
                        repayment = PledgeRepaymentEntity(
                            id = UUID.randomUUID().toString(),
                            pledgeId = pledge.id,
                            repaymentDate = draft.date.toString(),
                            principalMinor = draft.principalMinor,
                            interestMinor = draft.interestMinor,
                            ledgerTransactionId = transactionId,
                            createdAt = System.currentTimeMillis(),
                        ),
                        transaction = pledgeTransaction(
                            transactionId,
                            draft.date,
                            "Loan repayment: ${pledge.lender}",
                            "PLEDGE_REPAYMENT",
                        ),
                        postings = postings,
                    )
                }
                loadAccounts()
                Toast.makeText(
                    this@MainActivity,
                    if (cleared) "Loan cleared. The asset is free again." else "Repayment recorded.",
                    Toast.LENGTH_SHORT,
                ).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record repayment", error)
                Toast.makeText(this@MainActivity, "The repayment could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not record repayment", error)
                Toast.makeText(this@MainActivity, "This repayment cannot be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalStateException) {
                Log.e(TAG, "Could not record repayment", error)
                Toast.makeText(this@MainActivity, "This loan could not be found.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun pledgeTransaction(id: String, date: LocalDate, description: String, kind: String) = LedgerTransactionEntity(
        id = id,
        date = date.toString(),
        description = description,
        kind = kind,
        createdAt = System.currentTimeMillis(),
        fxRate = null,
    )

    private fun pledgePosting(transactionId: String, accountRef: String, side: String, amountMinor: Long) = PostingEntity(
        id = UUID.randomUUID().toString(),
        transactionId = transactionId,
        accountRef = accountRef,
        side = side,
        amountMinor = amountMinor,
        currency = "INR",
    )

    /** Records the paying account for an asset added before that was kept. The money leaves the account, dated when the asset was added. */
    /**
     * Sells an asset that is not pledged. The price goes into the chosen account. The asset leaves the
     * ledger at its ledger balance, and any gain or loss goes to the revaluation reserve.
     */
    private fun sellAsset(asset: AssetEntity, priceText: String, accountId: String) {
        val price = parseRupees(priceText)
        if (price <= 0L) {
            Toast.makeText(this, "Enter the sale price.", Toast.LENGTH_SHORT).show()
            return
        }
        if (accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the money went into.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val ledger = database.accountDao().assetLedgerMinor(asset.id)
                    val transactionId = UUID.randomUUID().toString()
                    val gain = price - ledger
                    val postings = buildList {
                        add(pledgePosting(transactionId, "ACCOUNT:$accountId", "DEBIT", price))
                        if (ledger > 0L) add(pledgePosting(transactionId, "EXTERNAL:ASSET:${asset.id}", "CREDIT", ledger))
                        if (ledger < 0L) add(pledgePosting(transactionId, "EXTERNAL:ASSET:${asset.id}", "DEBIT", -ledger))
                        if (gain > 0L) add(pledgePosting(transactionId, "EXTERNAL:REVALUATION_RESERVE", "CREDIT", gain))
                        if (gain < 0L) add(pledgePosting(transactionId, "EXTERNAL:REVALUATION_RESERVE", "DEBIT", -gain))
                    }
                    database.accountDao().recordAssetSale(
                        assetId = asset.id,
                        transaction = pledgeTransaction(transactionId, LocalDate.now(), "Sold: ${asset.name}", "WEALTH_TRANSFER"),
                        postings = postings,
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Asset sold.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not sell asset", error)
                Toast.makeText(this@MainActivity, "The sale could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not sell asset", error)
                Toast.makeText(this@MainActivity, "This asset cannot be sold. Check that it is not pledged.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun linkAssetPurchase(asset: AssetEntity, accountId: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val cost = assetCostBasis(AssetType.valueOf(asset.type), decodeAssetFields(asset.fieldsJson))
                    require(cost > 0L)
                    val transactionId = UUID.randomUUID().toString()
                    val date = java.time.Instant.ofEpochMilli(asset.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    database.accountDao().linkAssetPurchase(
                        assetId = asset.id,
                        accountId = accountId,
                        transaction = pledgeTransaction(transactionId, date, "Bought: ${asset.name}", "WEALTH_PURCHASE"),
                        postings = listOf(
                            pledgePosting(transactionId, "EXTERNAL:ASSET:${asset.id}", "DEBIT", cost),
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "CREDIT", cost),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Paying account recorded.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not link asset", error)
                Toast.makeText(this@MainActivity, "The paying account could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not link asset", error)
                Toast.makeText(this@MainActivity, "This asset cannot be linked.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records the paying account for an item added before that was kept. The money leaves the account, dated when the item was added. */
    private fun linkInventoryPurchase(item: InventoryEntity, accountId: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val cost = calcInventory(item).cost
                    require(cost > 0L)
                    val transactionId = UUID.randomUUID().toString()
                    val date = java.time.Instant.ofEpochMilli(item.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    database.accountDao().linkInventoryPurchase(
                        itemId = item.id,
                        accountId = accountId,
                        transaction = pledgeTransaction(transactionId, date, "Bought: ${item.name}", "WEALTH_PURCHASE"),
                        postings = listOf(
                            pledgePosting(transactionId, "EXTERNAL:ITEM:${item.id}", "DEBIT", cost),
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "CREDIT", cost),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Paying account recorded.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not link item", error)
                Toast.makeText(this@MainActivity, "The paying account could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not link item", error)
                Toast.makeText(this@MainActivity, "This item cannot be linked.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveRevaluation(asset: AssetEntity, date: LocalDate, newValueMinor: Long) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val fields = decodeAssetFields(asset.fieldsJson)
                    val previous = calcAsset(AssetType.valueOf(asset.type), fields).value ?: 0L
                    val delta = newValueMinor - previous
                    if (delta == 0L) return@withContext
                    val transactionId = UUID.randomUUID().toString()
                    val increase = delta > 0L
                    val amount = kotlin.math.abs(delta)
                    database.accountDao().recordRevaluation(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = date.toString(),
                            description = "Revaluation: ${asset.name}",
                            kind = "REVALUATION",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "EXTERNAL:ASSET:${asset.id}",
                                side = if (increase) "DEBIT" else "CREDIT",
                                amountMinor = amount,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "EXTERNAL:REVALUATION_RESERVE",
                                side = if (increase) "CREDIT" else "DEBIT",
                                amountMinor = amount,
                                currency = "INR",
                            ),
                        ),
                        asset = asset,
                        fieldsJson = encodeAssetFields(
                            fields + mapOf(REVALUED_KEY to newValueMinor.toString(), REVALUED_ON_KEY to date.toString()),
                        ),
                        valuation = AssetValuationEntity(
                            id = UUID.randomUUID().toString(),
                            assetId = asset.id,
                            valuationDate = date.toString(),
                            previousValueMinor = previous,
                            newValueMinor = newValueMinor,
                            deltaMinor = delta,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Value updated.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update asset value", error)
                Toast.makeText(this@MainActivity, "The value could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not update asset value", error)
                Toast.makeText(this@MainActivity, "The value could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Deletes an entry and its photos. */
    private fun deleteEntry(entry: EntryRow) {
        lifecycleScope.launch {
            try {
                val removed = withContext(Dispatchers.IO) { database.accountDao().deleteEntry(entry.id) }
                removed.forEach { EntryPhotos.delete(this@MainActivity, entry.id, it.fileName) }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Entry deleted.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete entry", error)
                Toast.makeText(this@MainActivity, "The entry could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Deletes an account and its opening balance, unless it has other entries. */
    private fun deleteAccount(row: AccountWithBalance) {
        lifecycleScope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) { database.accountDao().deleteAccountIfUnused(row.account.id) }
                if (deleted) {
                    loadAccounts()
                    Toast.makeText(this@MainActivity, "Account deleted.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "This account has other entries. Delete them first, then delete the account.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete account", error)
                Toast.makeText(this@MainActivity, "The account could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Saves a changed account name, type or net-worth switch. The currency and balance are not changed here. */
    private fun updateAccount(account: AccountEntity) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.accountDao().updateAccount(account) }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update account", error)
                Toast.makeText(this@MainActivity, "The account could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Posts the difference between [actualMinor] and the book balance as a balance adjustment entry (rupee accounts only). */
    private fun postBalanceAdjustment(row: AccountWithBalance, actualMinor: Long) {
        if (row.account.currency != "INR") {
            Toast.makeText(this, "Matching is available for rupee accounts only.", Toast.LENGTH_LONG).show()
            return
        }
        val difference = actualMinor - row.balanceMinor
        if (difference == 0L) {
            Toast.makeText(this, "The book balance already matches.", Toast.LENGTH_SHORT).show()
            return
        }
        val isIncome = difference > 0
        val amount = if (isIncome) difference else -difference
        val transactionId = UUID.randomUUID().toString()
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.accountDao().saveIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = LocalDate.now().toString(),
                            description = "Balance adjustment",
                            kind = if (isIncome) "INCOME" else "EXPENSE",
                            createdAt = System.currentTimeMillis(),
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${row.account.id}",
                                side = if (isIncome) "DEBIT" else "CREDIT",
                                amountMinor = amount,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + BALANCE_ADJUSTMENT_CATEGORY,
                                side = if (isIncome) "CREDIT" else "DEBIT",
                                amountMinor = amount,
                                currency = "INR",
                            ),
                        ),
                        replacingId = null,
                        removeAttachmentIds = emptyList(),
                        attachments = emptyList(),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Balance adjusted by ₹${formatMinorUnits(amount)}.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not post balance adjustment", error)
                Toast.makeText(this@MainActivity, "The adjustment could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun markChitPaid(id: String) {
        val chit = chits.firstOrNull { it.id == id } ?: return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.chitDao().update(chit.copy(paid = (chit.paid + 1).coerceAtMost(chit.total)))
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record installment", error)
                Toast.makeText(this@MainActivity, "The installment could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Postings for money moving between an account and a chit fund. [intoChit] is true when money is
     * paid into the chit (an instalment) and false when it comes out to the account (a prize).
     */
    private fun chitPostings(
        transactionId: String,
        chitId: String,
        accountId: String,
        amountMinor: Long,
        intoChit: Boolean,
    ): List<PostingEntity> = listOf(
        pledgePosting(transactionId, "ACCOUNT:$accountId", if (intoChit) "CREDIT" else "DEBIT", amountMinor),
        pledgePosting(transactionId, "EXTERNAL:CHIT:$chitId", if (intoChit) "DEBIT" else "CREDIT", amountMinor),
    )

    /** Records the prize. Only the change from the prize already recorded is posted, through the chosen account. */
    /** Deletes a chit with its instalments and prize, so accounts and net worth no longer include it. */
    private fun deleteChit(chitId: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val accountDao = database.accountDao()
                    accountDao.chitTransactionIds(chitId).forEach { accountDao.deleteEntry(it) }
                    database.chitDao().deleteInstalments(chitId)
                    database.chitDao().deleteChit(chitId)
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Chit deleted.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete chit", error)
                Toast.makeText(this@MainActivity, "The chit could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Sets the optional current value of a chit (surrender or resale). A blank entry clears it. */
    private fun setChitValue(chitId: String, text: String) {
        val chit = chits.firstOrNull { it.id == chitId } ?: return
        val trimmed = text.replace(",", "").trim()
        val value = when {
            trimmed.isEmpty() -> null
            trimmed.toBigDecimalOrNull()?.signum()?.let { it >= 0 } == true -> parseRupees(text)
            else -> {
                Toast.makeText(this, "Enter the value as a number, for example 85000.", Toast.LENGTH_SHORT).show()
                return
            }
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.chitDao().update(chit.copy(currentValueMinor = value))
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save chit value", error)
                Toast.makeText(this@MainActivity, "The chit value could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun recordChitPrize(id: String, values: Map<String, String>) {
        val chit = chits.firstOrNull { it.id == id } ?: return
        val prize = parseRupees(values["prize"])
        val delta = prize - chit.prize
        val accountId = values["accountId"].orEmpty()
        if (delta != 0L && accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the prize goes into.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (delta != 0L) {
                        val transactionId = UUID.randomUUID().toString()
                        database.accountDao().recordWealthTransfer(
                            transaction = pledgeTransaction(
                                transactionId,
                                LocalDate.now(),
                                "Chit prize (instalment ${values["installment"].orEmpty()})",
                                "WEALTH_TRANSFER",
                            ),
                            postings = chitPostings(transactionId, id, accountId, kotlin.math.abs(delta), intoChit = delta < 0L),
                        )
                    }
                    database.chitDao().update(
                        chit.copy(
                            prize = prize,
                            wonMonth = values["installment"]?.toIntOrNull() ?: 0,
                            bidPct = values["bid"]?.toDoubleOrNull(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record prize", error)
                Toast.makeText(this@MainActivity, "The prize could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not record prize", error)
                Toast.makeText(this@MainActivity, "The prize could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun savePf(values: Map<String, String>) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.pfDao().insert(
                        PfEntity(
                            id = UUID.randomUUID().toString(),
                            kind = values["kind"].orEmpty(),
                            balanceMinor = parseRupees(values["balance"]),
                            maturity = values["maturity"].orEmpty(),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save PF account", error)
                Toast.makeText(this@MainActivity, "The PF account could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Adds to or withdraws from a PF account. The money moves to or from the chosen account. */
    private fun adjustPf(id: String, amountText: String, withdraw: Boolean, accountId: String?) {
        val account = pfAccounts.firstOrNull { it.id == id } ?: return
        val amount = parseRupees(amountText)
        if (amount <= 0L) {
            Toast.makeText(this, "Enter the amount.", Toast.LENGTH_SHORT).show()
            return
        }
        if (accountId.isNullOrBlank()) {
            Toast.makeText(this, "Choose the account.", Toast.LENGTH_SHORT).show()
            return
        }
        if (withdraw && amount > account.balanceMinor) {
            Toast.makeText(this, "Withdrawal is more than the balance.", Toast.LENGTH_LONG).show()
            return
        }
        val newBalance = if (withdraw) account.balanceMinor - amount else account.balanceMinor + amount
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    val postings = if (withdraw) {
                        listOf(
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "DEBIT", amount),
                            pledgePosting(transactionId, "EXTERNAL:PF:$id", "CREDIT", amount),
                        )
                    } else {
                        listOf(
                            pledgePosting(transactionId, "EXTERNAL:PF:$id", "DEBIT", amount),
                            pledgePosting(transactionId, "ACCOUNT:$accountId", "CREDIT", amount),
                        )
                    }
                    val label = if (withdraw) "PF withdrawal" else "PF contribution"
                    database.accountDao().recordPfMovement(
                        pf = account.copy(balanceMinor = newBalance),
                        transaction = pledgeTransaction(transactionId, LocalDate.now(), "$label: ${account.kind}", "WEALTH_TRANSFER"),
                        postings = postings,
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not update PF account", error)
                Toast.makeText(this@MainActivity, "The change could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Could not update PF account", error)
                Toast.makeText(this@MainActivity, "The change could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Records the trade and posts its cash side to the chosen INR account:
     * a buy is an expense of qty x price plus charges ("Investments");
     * a sell is income of qty x price less charges ("Investment sale").
     */
    private fun saveTrade(values: Map<String, String>) {
        val account = accounts.firstOrNull { it.account.currency == "INR" && it.account.name == values["account"] }
        if (account == null) {
            Toast.makeText(this, "Choose an INR cash account.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val quantity = values["quantity"]?.toDoubleOrNull() ?: 0.0
                    val priceMinor = parseRupees(values["price"])
                    val chargesMinor = parseRupees(values["charges"])
                    val isSell = values["side"] == "Sell"
                    val gross = Math.round(quantity * priceMinor)
                    val cashMinor = if (isSell) gross - chargesMinor else gross + chargesMinor
                    val date = values["date"].orEmpty().ifBlank { LocalDate.now().toString() }
                    val symbol = values["symbol"].orEmpty().trim()
                    if (cashMinor <= 0L) throw SQLException("Trade cash value must be positive")

                    database.tradeDao().insert(
                        TradeEntity(
                            id = UUID.randomUUID().toString(),
                            symbol = symbol,
                            side = if (isSell) "SELL" else "BUY",
                            kind = values["kind"].orEmpty(),
                            quantity = quantity,
                            priceMinor = priceMinor,
                            chargesMinor = chargesMinor,
                            tradeDate = date,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().recordWealthTransfer(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = date,
                            description = "${if (isSell) "Sell" else "Buy"} $quantity x $symbol",
                            kind = "WEALTH_TRANSFER",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${account.account.id}",
                                side = if (isSell) "DEBIT" else "CREDIT",
                                amountMinor = cashMinor,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "EXTERNAL:HOLDINGS:$symbol",
                                side = if (isSell) "CREDIT" else "DEBIT",
                                amountMinor = cashMinor,
                                currency = "INR",
                            ),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save trade", error)
                Toast.makeText(this@MainActivity, "The trade could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setPrice(symbol: String, priceText: String) {
        val price = parseRupees(priceText)
        if (price <= 0L) {
            Toast.makeText(this, "Enter the price now.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.symbolPriceDao().upsert(SymbolPriceEntity(symbol = symbol, priceMinor = price))
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save price", error)
                Toast.makeText(this@MainActivity, "The price could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** The postings for money sent from an account into a business. */
    private fun businessTransferPostings(
        transactionId: String,
        businessId: String,
        accountId: String,
        amountMinor: Long,
    ): List<PostingEntity> = listOf(
        pledgePosting(transactionId, "EXTERNAL:BUSINESS:$businessId", "DEBIT", amountMinor),
        pledgePosting(transactionId, "ACCOUNT:$accountId", "CREDIT", amountMinor),
    )

    private fun saveTransfer(values: Map<String, String>) {
        val accountId = values["accountId"].orEmpty()
        val businessId = values["businessId"].orEmpty()
        val amountMinor = parseRupees(values["amount"])
        if (accountId.isBlank() || businessId.isBlank() || amountMinor <= 0L) {
            Toast.makeText(this, "Choose the account and enter the amount.", Toast.LENGTH_SHORT).show()
            return
        }
        val to = values["to"].orEmpty().trim()
        val transferDate = values["date"].orEmpty().ifBlank { LocalDate.now().toString() }
        val date = runCatching { LocalDate.parse(transferDate) }.getOrElse { LocalDate.now() }
        val transferId = UUID.randomUUID().toString()
        val transactionId = UUID.randomUUID().toString()
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.accountDao().recordBusinessTransfer(
                        transfer = BusinessTransferEntity(
                            id = transferId,
                            toName = to,
                            amountMinor = amountMinor,
                            transferDate = date.toString(),
                            createdAt = System.currentTimeMillis(),
                            businessId = businessId,
                            paidFromAccountId = accountId,
                        ),
                        transaction = pledgeTransaction(transactionId, date, "Sent to business: $to", "WEALTH_PURCHASE"),
                        postings = businessTransferPostings(transactionId, businessId, accountId, amountMinor),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save business transfer", error)
                Toast.makeText(this@MainActivity, "The transfer could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Business transfer was rejected", error)
                Toast.makeText(this@MainActivity, "The transfer could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records the paying account for a business transfer made before that was kept. The money leaves that account now. */
    private fun linkBusinessTransfer(transfer: BusinessTransferEntity, accountId: String) {
        if (accountId.isBlank()) {
            Toast.makeText(this, "Choose the account the money left.", Toast.LENGTH_SHORT).show()
            return
        }
        val date = runCatching { LocalDate.parse(transfer.transferDate) }.getOrElse { LocalDate.now() }
        val businessId = transfer.businessId ?: "default"
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().linkBusinessTransfer(
                        transferId = transfer.id,
                        accountId = accountId,
                        transaction = pledgeTransaction(transactionId, date, "Sent to business: ${transfer.toName}", "WEALTH_PURCHASE"),
                        postings = businessTransferPostings(transactionId, businessId, accountId, transfer.amountMinor),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Paying account recorded.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not link business transfer", error)
                Toast.makeText(this@MainActivity, "The paying account could not be recorded.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Business transfer already linked", error)
                Toast.makeText(this@MainActivity, "This transfer already has a paying account.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveValuation(values: Map<String, String>) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.businessDao().insertValuation(
                        BusinessValuationEntity(
                            id = UUID.randomUUID().toString(),
                            amountMinor = parseRupees(values["amount"]),
                            valuationDate = values["date"].orEmpty().ifBlank { LocalDate.now().toString() },
                            source = values["source"].orEmpty().trim(),
                            createdAt = System.currentTimeMillis(),
                            businessId = values["businessId"],
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save valuation", error)
                Toast.makeText(this@MainActivity, "The valuation could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveBusiness(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            Toast.makeText(this, "Enter the business name.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.businessDao().insertBusiness(
                        BusinessEntity(id = UUID.randomUUID().toString(), name = clean, createdAt = System.currentTimeMillis()),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save business", error)
                Toast.makeText(this@MainActivity, "The business could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveInstallment(values: Map<String, String>) {
        val account = accounts.firstOrNull { it.account.currency == "INR" && it.account.name == values["account"] }
        val amount = parseRupees(values["amount"])
        val count = values["count"]?.trim()?.toIntOrNull() ?: 0
        if (account == null || amount <= 0L || count < 1) {
            Toast.makeText(this, "Choose an account, an amount and the number of instalments.", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.installmentDao().insert(
                        InstallmentEntity(
                            id = UUID.randomUUID().toString(),
                            name = values["name"].orEmpty().trim(),
                            category = values["category"].orEmpty(),
                            accountId = account.account.id,
                            installmentMinor = amount,
                            totalCount = count,
                            paidCount = 0,
                            startDate = values["start"].orEmpty().ifBlank { LocalDate.now().toString() },
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save instalment plan", error)
                Toast.makeText(this@MainActivity, "The instalment plan could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Posts the next instalment as an expense on the plan's account and counts it as paid. */
    private fun payInstallment(plan: InstallmentEntity) {
        if (plan.paidCount >= plan.totalCount) return
        val number = plan.paidCount + 1
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = LocalDate.now().toString(),
                            description = "${plan.name} · instalment $number of ${plan.totalCount}",
                            kind = "EXPENSE",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${plan.accountId}",
                                side = "CREDIT",
                                amountMinor = plan.installmentMinor,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + plan.category,
                                side = "DEBIT",
                                amountMinor = plan.installmentMinor,
                                currency = "INR",
                            ),
                        ),
                    )
                    database.installmentDao().setPaid(plan.id, number)
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not pay instalment", error)
                Toast.makeText(this@MainActivity, "The instalment could not be posted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteInstallment(id: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.installmentDao().delete(id) }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete instalment plan", error)
                Toast.makeText(this@MainActivity, "The plan could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveSubCategory(parent: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || subCategories.any { it.parent == parent && it.name.equals(clean, ignoreCase = true) }) {
            Toast.makeText(this, "Enter a new sub-category name.", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.subCategoryDao().insert(
                        SubCategoryEntity(
                            id = UUID.randomUUID().toString(),
                            parent = parent,
                            name = clean,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save sub-category", error)
                Toast.makeText(this@MainActivity, "The sub-category could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteSubCategory(id: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.subCategoryDao().delete(id) }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not delete sub-category", error)
                Toast.makeText(this@MainActivity, "The sub-category could not be deleted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records a loan as written off. It stops counting as money to come back; no ledger entry is posted. */
    private fun writeOffLoan(loanId: String, values: Map<String, String>) {
        val reason = values["reason"].orEmpty().trim()
        if (reason.isEmpty()) {
            Toast.makeText(this, "Enter the reason for the write-off.", Toast.LENGTH_SHORT).show()
            return
        }
        val date = values["date"].orEmpty().ifBlank { LocalDate.now().toString() }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { database.loanDao().writeOff(loanId, date, reason) }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not write off loan", error)
                Toast.makeText(this@MainActivity, "The write-off could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveRecurring(draft: RecurringDraft) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.recurringDao().insert(
                        RecurringEntity(
                            id = UUID.randomUUID().toString(),
                            kind = draft.kind,
                            name = draft.name.trim(),
                            category = draft.category,
                            accountId = draft.accountId,
                            amountMinor = parseRupees(draft.amountText),
                            frequency = draft.frequency.name,
                            startDate = draft.startDate.toString(),
                            endDate = draft.endDate?.toString(),
                            lastPostedDate = null,
                            createdAt = System.currentTimeMillis(),
                            notes = draft.notes.trim(),
                            toAccountId = draft.toAccountId,
                            wealthRef = draft.wealthRef,
                            wealthLabel = draft.wealthLabel,
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save recurring entry", error)
                Toast.makeText(this@MainActivity, "The recurring entry could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Posts one confirmed due date, then marks that date as confirmed. Ordinary entries post to their
     * category. Transfers and wealth entries post through the same routes as the manual screens.
     */
    private fun confirmRecurring(item: DueItem) {
        val rule = item.rule
        val wealthRef = rule.wealthRef
        val pf = wealthRef?.takeIf { it.startsWith("EXTERNAL:PF:") }
            ?.let { ref -> pfAccounts.firstOrNull { "EXTERNAL:PF:${it.id}" == ref } }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    val date = item.date
                    val amount = rule.amountMinor
                    when {
                        rule.kind == "TRANSFER" && wealthRef == null -> {
                            val toAccount = requireNotNull(rule.toAccountId) { "Choose the account the money goes to." }
                            database.accountDao().recordAccountTransfer(
                                transaction = pledgeTransaction(transactionId, date, rule.name, "TRANSFER"),
                                postings = listOf(
                                    pledgePosting(transactionId, "ACCOUNT:${rule.accountId}", "CREDIT", amount),
                                    pledgePosting(transactionId, "ACCOUNT:$toAccount", "DEBIT", amount),
                                ),
                            )
                        }
                        wealthRef != null && wealthRef.startsWith("EXTERNAL:BUSINESS:") -> {
                            if (rule.kind == "INCOME") throw IllegalArgumentException("Money cannot come back out of a business here.")
                            val businessId = wealthRef.removePrefix("EXTERNAL:BUSINESS:")
                            database.accountDao().recordBusinessTransfer(
                                transfer = BusinessTransferEntity(
                                    id = UUID.randomUUID().toString(),
                                    toName = rule.name,
                                    amountMinor = amount,
                                    transferDate = date.toString(),
                                    createdAt = System.currentTimeMillis(),
                                    businessId = businessId,
                                    paidFromAccountId = rule.accountId,
                                ),
                                transaction = pledgeTransaction(transactionId, date, rule.name, "WEALTH_PURCHASE"),
                                postings = businessTransferPostings(transactionId, businessId, rule.accountId, amount),
                            )
                        }
                        pf != null -> {
                            val withdraw = rule.kind == "INCOME"
                            if (withdraw && amount > pf.balanceMinor) throw IllegalArgumentException("Withdrawal is more than the PF balance.")
                            val newBalance = if (withdraw) pf.balanceMinor - amount else pf.balanceMinor + amount
                            database.accountDao().recordPfMovement(
                                pf = pf.copy(balanceMinor = newBalance),
                                transaction = pledgeTransaction(transactionId, date, rule.name, "WEALTH_TRANSFER"),
                                postings = listOf(
                                    pledgePosting(transactionId, "ACCOUNT:${rule.accountId}", if (withdraw) "DEBIT" else "CREDIT", amount),
                                    pledgePosting(transactionId, "EXTERNAL:PF:${pf.id}", if (withdraw) "CREDIT" else "DEBIT", amount),
                                ),
                            )
                        }
                        wealthRef != null -> throw IllegalArgumentException("This wealth item cannot take recurring entries yet.")
                        else -> {
                            val isIncome = rule.kind == "INCOME"
                            database.accountDao().addIncomeOrExpense(
                                transaction = LedgerTransactionEntity(
                                    id = transactionId,
                                    date = date.toString(),
                                    description = rule.name,
                                    kind = rule.kind,
                                    createdAt = System.currentTimeMillis(),
                                    fxRate = null,
                                    fieldsJson = if (rule.notes.isBlank()) null else JSONObject()
                                        .put("values", JSONArray())
                                        .put("notes", rule.notes)
                                        .toString(),
                                ),
                                postings = listOf(
                                    PostingEntity(
                                        id = UUID.randomUUID().toString(),
                                        transactionId = transactionId,
                                        accountRef = "ACCOUNT:${rule.accountId}",
                                        side = if (isIncome) "DEBIT" else "CREDIT",
                                        amountMinor = amount,
                                        currency = "INR",
                                    ),
                                    PostingEntity(
                                        id = UUID.randomUUID().toString(),
                                        transactionId = transactionId,
                                        accountRef = CATEGORY_REF_PREFIX + rule.category,
                                        side = if (isIncome) "CREDIT" else "DEBIT",
                                        amountMinor = amount,
                                        currency = "INR",
                                    ),
                                ),
                            )
                        }
                    }
                    database.recurringDao().setLastPosted(rule.id, date.toString())
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Entry posted.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not post recurring entry", error)
                Toast.makeText(this@MainActivity, "The entry could not be posted. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Recurring entry was rejected", error)
                Toast.makeText(this@MainActivity, error.message ?: "The entry is invalid.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveBudget(category: String, amountText: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.budgetDao().upsert(
                        BudgetEntity(
                            category = category,
                            limitMinor = parseRupees(amountText),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save budget", error)
                Toast.makeText(this@MainActivity, "The budget could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveObligation(draft: ObligationDraft) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.obligationDao().upsert(
                        ObligationEntity(
                            id = draft.id ?: UUID.randomUUID().toString(),
                            title = draft.title.trim(),
                            category = draft.category,
                            amountMinor = parseRupees(draft.amountText),
                            cadence = draft.cadence.name,
                            dueDate = draft.dueDate.toString(),
                            accountId = draft.accountId,
                            createdAt = draft.createdAt ?: System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save obligation", error)
                Toast.makeText(this@MainActivity, "The obligation could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Records the payment as an expense from the obligation's account, then moves the due date on. */
    private fun payObligation(obligation: ObligationEntity) {
        val dueText = obligation.dueDate ?: return
        lifecycleScope.launch {
            try {
                val due = LocalDate.parse(dueText)
                val today = LocalDate.now()
                withContext(Dispatchers.IO) {
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = today.toString(),
                            description = obligation.title,
                            kind = "EXPENSE",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${obligation.accountId}",
                                side = "CREDIT",
                                amountMinor = obligation.amountMinor,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + obligation.category,
                                side = "DEBIT",
                                amountMinor = obligation.amountMinor,
                                currency = "INR",
                            ),
                        ),
                    )
                    database.obligationDao().insertEvent(
                        ObligationEventEntity(
                            id = UUID.randomUUID().toString(),
                            obligationId = obligation.id,
                            kind = "PAID",
                            eventDate = due.toString(),
                            reason = null,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    database.obligationDao().setDue(
                        obligation.id,
                        nextDueAfter(due, Cadence.valueOf(obligation.cadence))?.toString(),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Payment recorded.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record payment", error)
                Toast.makeText(this@MainActivity, "The payment could not be recorded.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                Log.e(TAG, "Payment was rejected", error)
                Toast.makeText(this@MainActivity, error.message ?: "The payment is invalid.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Skips one due date with a reason. Nothing is posted; the due date moves on. */
    private fun skipObligation(obligation: ObligationEntity, reason: String) {
        val dueText = obligation.dueDate ?: return
        lifecycleScope.launch {
            try {
                val due = LocalDate.parse(dueText)
                withContext(Dispatchers.IO) {
                    database.obligationDao().insertEvent(
                        ObligationEventEntity(
                            id = UUID.randomUUID().toString(),
                            obligationId = obligation.id,
                            kind = "SKIPPED",
                            eventDate = due.toString(),
                            reason = reason,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    database.obligationDao().setDue(
                        obligation.id,
                        nextDueAfter(due, Cadence.valueOf(obligation.cadence))?.toString(),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not record skip", error)
                Toast.makeText(this@MainActivity, "The skip could not be recorded.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startBackup(password: String) {
        pendingBackupPassword = password
        createBackupLauncher.launch("ledger-backup-${LocalDate.now()}.abkp")
    }

    private fun writeEncryptedBackup(uri: Uri, password: String) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val json = BackupData.exportJson(database.openHelper.writableDatabase)
                    val bytes = BackupCrypto.encrypt(json.toString().toByteArray(Charsets.UTF_8), password)
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: throw IOException("Cannot write the backup file.")
                }
                Toast.makeText(this@MainActivity, "Backup saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Log.e(TAG, "Could not write backup", error)
                Toast.makeText(this@MainActivity, "The backup could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not read data for backup", error)
                Toast.makeText(this@MainActivity, "The backup could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startCsvExport() {
        exportCsvLauncher.launch("ledger-tables-${LocalDate.now()}.zip")
    }

    private fun writeCsvZip(uri: Uri) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        BackupData.exportCsvZip(database.openHelper.writableDatabase, out)
                    } ?: throw IOException("Cannot write the CSV file.")
                }
                Toast.makeText(this@MainActivity, "CSV exported.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Log.e(TAG, "Could not export CSV", error)
                Toast.makeText(this@MainActivity, "The CSV could not be exported.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Asks Google for access to the app's Drive folder, showing the consent screen if needed, then calls [action] with a token. */
    private fun withDriveToken(action: (String) -> Unit) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GoogleDriveBackup.SCOPE)))
            .build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                val intent = result.pendingIntent
                val token = result.accessToken
                when {
                    result.hasResolution() && intent != null -> {
                        pendingDriveAction = action
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
                    }
                    token != null -> action(token)
                    else -> Toast.makeText(this, "Google sign-in was not completed.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Google sign-in failed", error)
                Toast.makeText(this, "Could not sign in to Google. Check the app setup and your connection.", Toast.LENGTH_LONG).show()
            }
    }

    /** Encrypts the data with [password] and stores it in the Google account. The password is never sent. */
    private fun startDriveBackup(password: String) {
        lifecycleScope.launch {
            val bytes = try {
                withContext(Dispatchers.IO) {
                    val json = BackupData.exportJson(database.openHelper.writableDatabase)
                    BackupCrypto.encrypt(json.toString().toByteArray(Charsets.UTF_8), password)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Could not prepare backup", error)
                Toast.makeText(this@MainActivity, "The backup could not be prepared.", Toast.LENGTH_LONG).show()
                return@launch
            }
            withDriveToken { token ->
                lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) { GoogleDriveBackup.upload(token, bytes) }
                        Toast.makeText(this@MainActivity, "Backup saved to your Google account.", Toast.LENGTH_SHORT).show()
                    } catch (error: IOException) {
                        Log.e(TAG, "Could not upload backup", error)
                        Toast.makeText(this@MainActivity, "The backup could not be sent to Google. Check your connection.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    /** Downloads the backup from the Google account into the same restore flow used for files. */
    private fun restoreFromDrive() {
        withDriveToken { token ->
            lifecycleScope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) { GoogleDriveBackup.download(token) }
                    if (bytes == null) {
                        Toast.makeText(this@MainActivity, "No backup was found in your Google account.", Toast.LENGTH_LONG).show()
                    } else {
                        restoreFileState.value = bytes
                        restorePreviewState.value = null
                        Toast.makeText(this@MainActivity, "Backup found. Enter its password to continue.", Toast.LENGTH_LONG).show()
                    }
                } catch (error: IOException) {
                    Log.e(TAG, "Could not download backup", error)
                    Toast.makeText(this@MainActivity, "The backup could not be downloaded from Google.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun pickRestoreFile() {
        openRestoreLauncher.launch(arrayOf("*/*"))
    }

    private fun readRestoreFile(uri: Uri) {
        lifecycleScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IOException("Cannot read the backup file.")
                }
                restoreFileState.value = bytes
                restorePreviewState.value = null
            } catch (error: IOException) {
                Log.e(TAG, "Could not read backup file", error)
                Toast.makeText(this@MainActivity, "The backup file could not be read.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun unlockRestore(password: String) {
        val bytes = restoreFileState.value ?: return
        lifecycleScope.launch {
            try {
                val preview = withContext(Dispatchers.IO) {
                    val plain = BackupCrypto.decrypt(bytes, password)
                    val json = JSONObject(String(plain, Charsets.UTF_8))
                    BackupData.preview(database.openHelper.writableDatabase, json)
                }
                restorePreviewState.value = preview
            } catch (error: BackupException) {
                Toast.makeText(this@MainActivity, error.message ?: "The backup cannot be opened.", Toast.LENGTH_LONG).show()
            } catch (error: JSONException) {
                Log.e(TAG, "Backup content is damaged", error)
                Toast.makeText(this@MainActivity, "This backup is damaged.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Replaces all data in one transaction. If anything fails, the current data is kept. */
    private fun confirmRestore() {
        val preview = restorePreviewState.value ?: return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    BackupData.restore(database.openHelper.writableDatabase, preview.json)
                }
                restoreFileState.value = null
                restorePreviewState.value = null
                loadAccounts()
                Toast.makeText(this@MainActivity, "Backup restored.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Restore failed", error)
                Toast.makeText(this@MainActivity, "The backup could not be restored. Your data was not changed.", Toast.LENGTH_LONG).show()
            } catch (error: JSONException) {
                Log.e(TAG, "Restore failed on damaged backup", error)
                Toast.makeText(this@MainActivity, "The backup could not be restored. Your data was not changed.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun cancelRestore() {
        restoreFileState.value = null
        restorePreviewState.value = null
    }

    private fun saveCustomCategory(category: CustomCategory) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    database.customCategoryDao().insert(
                        CustomCategoryEntity(
                            name = category.name,
                            kind = category.kind,
                            fieldsJson = encodeFields(category.fields),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                }
                loadAccounts()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save category", error)
                Toast.makeText(this@MainActivity, "The category could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun releasePledge(id: String, values: Map<String, String>) {
        val pledge = pledges.firstOrNull { it.id == id } ?: return
        lifecycleScope.launch {
            try {
                val fields = decodeAssetFields(pledge.fieldsJson).toMutableMap()
                fields["status"] = "RELEASED"
                fields["releaseDate"] = values["date"].orEmpty()
                fields["releasePrincipal"] = values["principal"].orEmpty()
                fields["releaseInterest"] = values["interest"].orEmpty()
                fields["releaseAppraiser"] = values["appraiser"].orEmpty()
                withContext(Dispatchers.IO) {
                    database.pledgeDao().updateFields(id, encodeAssetFields(fields))
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Pledge released.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not release pledge", error)
                Toast.makeText(this@MainActivity, "The pledge could not be released.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * One-time fix for assets bought before the price-paid rule: they were posted at current value.
     * Re-posts the difference to the price paid, through the same paying account.
     */
    private suspend fun fixAssetCostOnce() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val key = "asset_cost_fix_v1"
        if (prefs.getBoolean(key, false)) return
        try {
            withContext(Dispatchers.IO) {
                database.assetDao().getAll().forEach { asset ->
                    val account = asset.paidFromAccountId ?: return@forEach
                    val cost = assetCostBasis(AssetType.valueOf(asset.type), decodeAssetFields(asset.fieldsJson))
                    val posted = database.accountDao().assetPurchasePostedMinor(asset.id)
                    val diff = cost - posted
                    if (cost <= 0L || posted <= 0L || diff == 0L) return@forEach
                    val transactionId = UUID.randomUUID().toString()
                    val accountSide = if (diff > 0L) "CREDIT" else "DEBIT"
                    val assetSide = if (diff > 0L) "DEBIT" else "CREDIT"
                    database.accountDao().recordWealthTransfer(
                        transaction = pledgeTransaction(
                            transactionId,
                            LocalDate.now(),
                            "Correction: ${asset.name} at price paid",
                            "WEALTH_TRANSFER",
                        ),
                        postings = listOf(
                            pledgePosting(transactionId, "EXTERNAL:ASSET:${asset.id}", assetSide, kotlin.math.abs(diff)),
                            pledgePosting(transactionId, "ACCOUNT:$account", accountSide, kotlin.math.abs(diff)),
                        ),
                    )
                }
            }
            prefs.edit().putBoolean(key, true).apply()
        } catch (error: SQLException) {
            Log.e(TAG, "Could not correct asset purchases", error)
        } catch (error: IllegalArgumentException) {
            Log.e(TAG, "Could not correct asset purchases", error)
        }
    }

    private suspend fun loadAccounts() {
        fixAssetCostOnce()
        try {
            val (loadedAccounts, loadedEntries, foreign) = withContext(Dispatchers.IO) {
                val dao = database.accountDao()
                Triple(
                    dao.getAccountsWithBalances(),
                    dao.getEntriesBetween(startDate = "0000-01-01", endDate = "9999-12-31"),
                    dao.getForeignPostings(),
                )
            }
            accounts.clear()
            accounts.addAll(loadedAccounts)
            entries.clear()
            entries.addAll(loadedEntries)
            val loadedAttachments = withContext(Dispatchers.IO) { database.accountDao().getAllAttachments() }
            entryAttachments.clear()
            entryAttachments.addAll(loadedAttachments)
            val loadedAssets = withContext(Dispatchers.IO) { database.assetDao().getAll() }
            assets.clear()
            assets.addAll(loadedAssets)
            val loadedAssetPledges = withContext(Dispatchers.IO) { database.accountDao().getAssetPledges() }
            assetPledges.clear()
            assetPledges.addAll(loadedAssetPledges)
            val loadedAccountPostings = withContext(Dispatchers.IO) { database.accountDao().getAccountPostings() }
            val loadedChitLedger = withContext(Dispatchers.IO) {
                val dao = database.accountDao()
                database.chitDao().getAll().sumOf { chit -> chit.currentValueMinor ?: dao.chitLedgerOf(chit.id) }
            }
            val loadedRepayments = withContext(Dispatchers.IO) { database.accountDao().getPledgeRepayments() }
            pledgeRepayments.clear()
            pledgeRepayments.addAll(loadedRepayments)
            val loadedInventory = withContext(Dispatchers.IO) { database.inventoryDao().getAll() }
            val loadedPledges = withContext(Dispatchers.IO) { database.pledgeDao().getAll() }
            val loadedPledgePayments = withContext(Dispatchers.IO) { database.pledgePaymentDao().getAll() }
            pledgePayments.clear()
            pledgePayments.addAll(loadedPledgePayments)
            inventory.clear()
            inventory.addAll(loadedInventory)
            pledges.clear()
            pledges.addAll(loadedPledges)
            val loadedBorrowers = withContext(Dispatchers.IO) { database.borrowerDao().getAll() }
            val loadedLoans = withContext(Dispatchers.IO) { database.loanDao().getAll() }
            borrowers.clear()
            borrowers.addAll(loadedBorrowers)
            loans.clear()
            loans.addAll(loadedLoans)
            val loadedChits = withContext(Dispatchers.IO) { database.chitDao().getAll() }
            chits.clear()
            chits.addAll(loadedChits)
            val loadedInstalments = withContext(Dispatchers.IO) { database.chitDao().getAllInstalments() }
            chitInstalments.clear()
            chitInstalments.addAll(loadedInstalments)
            val loadedStages = withContext(Dispatchers.IO) { database.chitDao().getAllStages() }
            chitStages.clear()
            chitStages.addAll(loadedStages)
            val loadedPf = withContext(Dispatchers.IO) { database.pfDao().getAll() }
            val loadedTrades = withContext(Dispatchers.IO) { database.tradeDao().getAll() }
            val loadedPrices = withContext(Dispatchers.IO) { database.symbolPriceDao().getAll() }
            pfAccounts.clear()
            pfAccounts.addAll(loadedPf)
            trades.clear()
            trades.addAll(loadedTrades)
            prices.clear()
            prices.addAll(loadedPrices)
            val loadedBizTransfers = withContext(Dispatchers.IO) { database.businessDao().getTransfers() }
            val loadedBizValuations = withContext(Dispatchers.IO) { database.businessDao().getValuations() }
            bizTransfers.clear()
            bizTransfers.addAll(loadedBizTransfers)
            bizValuations.clear()
            bizValuations.addAll(loadedBizValuations)
            val loadedBusinesses = withContext(Dispatchers.IO) { database.businessDao().getBusinesses() }
            businesses.clear()
            businesses.addAll(loadedBusinesses)
            val loadedRecurring = withContext(Dispatchers.IO) { database.recurringDao().getAll() }
            recurring.clear()
            recurring.addAll(loadedRecurring)
            val loadedInstallments = withContext(Dispatchers.IO) { database.installmentDao().getAll() }
            installments.clear()
            installments.addAll(loadedInstallments)
            val loadedSubs = withContext(Dispatchers.IO) { database.subCategoryDao().getAll() }
            subCategories.clear()
            subCategories.addAll(loadedSubs)
            val loadedBudgets = withContext(Dispatchers.IO) { database.budgetDao().getAll() }
            budgets.clear()
            budgets.addAll(loadedBudgets)
            val loadedObligations = withContext(Dispatchers.IO) { database.obligationDao().getAll() }
            obligations.clear()
            obligations.addAll(loadedObligations)
            val loadedCategories = withContext(Dispatchers.IO) { database.customCategoryDao().getAll() }
            CustomCategories.items.clear()
            CustomCategories.items.addAll(
                loadedCategories.map { CustomCategory(it.name, it.kind, decodeFields(it.fieldsJson)) },
            )
            netWorthInput = NetWorthInput(
                accounts = loadedAccounts,
                foreign = foreign,
                accountPostings = loadedAccountPostings,
                entries = loadedEntries,
                assets = loadedAssets.filter { it.status != "SOLD" },
                inventory = loadedInventory,
                pledges = loadedPledges,
                pledgePayments = loadedPledgePayments,
                assetPledges = loadedAssetPledges,
                chitLedgerMinor = loadedChitLedger,
                borrowers = loadedBorrowers,
                loans = loadedLoans,
                pf = loadedPf,
                trades = loadedTrades,
                prices = loadedPrices.associate { it.symbol to it.priceMinor },
                businesses = loadedBusinesses,
                bizTransfers = loadedBizTransfers,
                bizValuations = loadedBizValuations,
            )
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

    /**
     * Saves a money-in or money-out entry posted against a category (EXTERNAL:CATEGORY:<name>).
     * With [editingId] set, the entry with that id is replaced: its photos that were removed in the form
     * are deleted, and the new photos are attached.
     */
    /**
     * Investments and Investment sale entries from the + button write the same trade as the Trades form,
     * with the cash entry on the chosen account. Fields: instrument, trade kind, quantity, price, charges, date.
     */
    private fun saveInvestmentEntry(editingId: String?, mainCategory: String, save: EntrySave) {
        if (editingId != null) {
            Toast.makeText(this, "Investment entries cannot be edited here. Delete it and enter it again.", Toast.LENGTH_LONG).show()
            return
        }
        val account = accounts.firstOrNull { it.account.id == save.accountId }
        if (account == null || account.account.currency != "INR") {
            Toast.makeText(this, "Choose an INR cash account.", Toast.LENGTH_SHORT).show()
            return
        }
        val values = runCatching {
            val array = JSONObject(save.fieldsJson).getJSONArray("values")
            List(array.length()) { array.optString(it, "").trim() }
        }.getOrDefault(emptyList())
        val symbol = values.getOrElse(0) { "" }
        val tradeKind = values.getOrElse(1) { "" }
        val quantity = values.getOrElse(2) { "" }.toDoubleOrNull() ?: 0.0
        val priceMinor = parseRupees(values.getOrElse(3) { "" })
        val chargesMinor = parseRupees(values.getOrElse(4) { "" })
        if (symbol.isEmpty() || tradeKind.isEmpty() || quantity <= 0.0 || priceMinor <= 0L) {
            Toast.makeText(this, "Enter the instrument, trade kind, quantity and price.", Toast.LENGTH_LONG).show()
            return
        }
        val isSell = mainCategory == "Investment sale"
        val gross = Math.round(quantity * priceMinor)
        val cashMinor = if (isSell) gross - chargesMinor else gross + chargesMinor
        if (cashMinor <= 0L) {
            Toast.makeText(this, "The trade value must be positive.", Toast.LENGTH_LONG).show()
            return
        }
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val date = save.date.toString()
                    database.tradeDao().insert(
                        TradeEntity(
                            id = UUID.randomUUID().toString(),
                            symbol = symbol,
                            side = if (isSell) "SELL" else "BUY",
                            kind = tradeKind,
                            quantity = quantity,
                            priceMinor = priceMinor,
                            chargesMinor = chargesMinor,
                            tradeDate = date,
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = date,
                            description = "${if (isSell) "Sell" else "Buy"} $quantity x $symbol",
                            kind = if (isSell) "INCOME" else "EXPENSE",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                            fieldsJson = save.fieldsJson,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${account.account.id}",
                                side = if (isSell) "DEBIT" else "CREDIT",
                                amountMinor = cashMinor,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + save.storedCategory,
                                side = if (isSell) "CREDIT" else "DEBIT",
                                amountMinor = cashMinor,
                                currency = "INR",
                            ),
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Trade saved.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save investment entry", error)
                Toast.makeText(this@MainActivity, "The trade could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Pledge payment entries from the + button: the lender name must match exactly one active pledge.
     * The amount paid is split into interest, principal and penalty (the rest), as the Pledges screen expects.
     */
    private fun savePledgePayment(editingId: String?, save: EntrySave) {
        if (editingId != null) {
            Toast.makeText(this, "Pledge payments cannot be edited here. Delete it and enter it again.", Toast.LENGTH_LONG).show()
            return
        }
        val account = accounts.firstOrNull { it.account.id == save.accountId }
        if (account == null || account.account.currency != "INR") {
            Toast.makeText(this, "Choose an INR cash account.", Toast.LENGTH_SHORT).show()
            return
        }
        val values = runCatching {
            val array = JSONObject(save.fieldsJson).getJSONArray("values")
            List(array.length()) { array.optString(it, "").trim() }
        }.getOrDefault(emptyList())
        val lender = values.getOrElse(0) { "" }
        val amountMinor = parseRupees(save.amountText)
        val interestMinor = parseRupees(values.getOrElse(2) { "" })
        val principalMinor = parseRupees(values.getOrElse(3) { "" })
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val matches = database.pledgeDao().getAll()
                        .filter { !isReleased(it) && it.lender.trim().equals(lender, ignoreCase = true) }
                    if (matches.size != 1) {
                        throw IllegalArgumentException(
                            if (matches.isEmpty()) "No active pledge with lender \"$lender\"."
                            else "More than one active pledge has that lender name.",
                        )
                    }
                    val penaltyMinor = amountMinor - interestMinor - principalMinor
                    if (interestMinor < 0L || principalMinor < 0L || penaltyMinor < 0L) {
                        throw IllegalArgumentException("Interest and principal cannot add up to more than the amount paid.")
                    }
                    val transactionId = UUID.randomUUID().toString()
                    database.accountDao().addIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = save.date.toString(),
                            description = save.description.trim(),
                            kind = "EXPENSE",
                            createdAt = System.currentTimeMillis(),
                            fxRate = null,
                            fieldsJson = save.fieldsJson,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${save.accountId}",
                                side = "CREDIT",
                                amountMinor = amountMinor,
                                currency = "INR",
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + save.storedCategory,
                                side = "DEBIT",
                                amountMinor = amountMinor,
                                currency = "INR",
                            ),
                        ),
                    )
                    database.pledgePaymentDao().insert(
                        PledgePaymentEntity(
                            id = UUID.randomUUID().toString(),
                            pledgeId = matches.single().id,
                            date = save.date.toString(),
                            amountMinor = amountMinor,
                            interestPartMinor = interestMinor,
                            principalPartMinor = principalMinor,
                            penaltyPartMinor = penaltyMinor,
                            ledgerTransactionId = transactionId,
                        ),
                    )
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, "Pledge payment saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IllegalArgumentException) {
                Toast.makeText(this@MainActivity, error.message ?: "The pledge payment is invalid.", Toast.LENGTH_LONG).show()
            } catch (error: SQLException) {
                Log.e(TAG, "Could not save pledge payment", error)
                Toast.makeText(this@MainActivity, "The pledge payment could not be saved.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveCategoryEntry(editingId: String?, kind: String, save: EntrySave) {
        val mainCategory = mainCategoryOf(save.storedCategory)
        if (mainCategory == "Investments" || mainCategory == "Investment sale") {
            saveInvestmentEntry(editingId, mainCategory, save)
            return
        }
        if (mainCategory == "Pledge payment") {
            savePledgePayment(editingId, save)
            return
        }
        lifecycleScope.launch {
            val transactionId = editingId ?: UUID.randomUUID().toString()
            val importedFiles = mutableListOf<String>()
            try {
                val currency = accounts.firstOrNull { it.account.id == save.accountId }?.account?.currency ?: "INR"
                val amount = Money.fromDecimal(BigDecimal(save.amountText), currency)
                val removedPhotos = entryAttachments.filter {
                    it.transactionId == transactionId && it.id !in save.keptPhotoIds
                }
                withContext(Dispatchers.IO) {
                    val newAttachments = save.newPhotos.map { uri ->
                        val fileName = EntryPhotos.importPhoto(this@MainActivity, uri, transactionId)
                        importedFiles += fileName
                        EntryAttachmentEntity(
                            id = UUID.randomUUID().toString(),
                            transactionId = transactionId,
                            fileName = fileName,
                            createdAt = System.currentTimeMillis(),
                        )
                    }
                    val isIncome = kind == "INCOME"
                    database.accountDao().saveIncomeOrExpense(
                        transaction = LedgerTransactionEntity(
                            id = transactionId,
                            date = save.date.toString(),
                            description = save.description.trim(),
                            kind = kind,
                            createdAt = System.currentTimeMillis(),
                            fxRate = if (currency == "INR") null else save.fxRate,
                            fieldsJson = save.fieldsJson,
                        ),
                        postings = listOf(
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = "ACCOUNT:${save.accountId}",
                                side = if (isIncome) "DEBIT" else "CREDIT",
                                amountMinor = amount.minor,
                                currency = amount.currency,
                            ),
                            PostingEntity(
                                id = UUID.randomUUID().toString(),
                                transactionId = transactionId,
                                accountRef = CATEGORY_REF_PREFIX + save.storedCategory,
                                side = if (isIncome) "CREDIT" else "DEBIT",
                                amountMinor = amount.minor,
                                currency = amount.currency,
                            ),
                        ),
                        replacingId = editingId,
                        removeAttachmentIds = removedPhotos.map { it.id },
                        attachments = newAttachments,
                    )
                    // + shortcuts that are bills or fee payments also record what the Obligations and
                    // Installments forms record, so the entry shows there as paid. Only for new entries.
                    if (editingId == null) {
                        val main = mainCategoryOf(save.storedCategory)
                        if (main in OBLIGATION_SHORTCUT_CATEGORIES) {
                            val obligationId = UUID.randomUUID().toString()
                            database.obligationDao().upsert(
                                ObligationEntity(
                                    id = obligationId,
                                    title = save.description.trim(),
                                    category = main,
                                    amountMinor = amount.minor,
                                    cadence = Cadence.ONCE.name,
                                    dueDate = save.date.toString(),
                                    accountId = save.accountId,
                                    createdAt = System.currentTimeMillis(),
                                ),
                            )
                            database.obligationDao().insertEvent(
                                ObligationEventEntity(
                                    id = UUID.randomUUID().toString(),
                                    obligationId = obligationId,
                                    kind = "PAID",
                                    eventDate = save.date.toString(),
                                    reason = null,
                                    createdAt = System.currentTimeMillis(),
                                ),
                            )
                        }
                        if (main == "Education") {
                            val values = runCatching {
                                val array = JSONObject(save.fieldsJson).getJSONArray("values")
                                List(array.length()) { array.optString(it, "").trim() }
                            }.getOrDefault(emptyList())
                            database.installmentDao().insert(
                                InstallmentEntity(
                                    id = UUID.randomUUID().toString(),
                                    name = values.getOrElse(2) { "" }.ifBlank { save.description.trim() },
                                    category = main,
                                    accountId = save.accountId,
                                    installmentMinor = amount.minor,
                                    totalCount = 1,
                                    paidCount = 1,
                                    startDate = save.date.toString(),
                                    createdAt = System.currentTimeMillis(),
                                ),
                            )
                        }
                    }
                    // The database change has committed, so the removed photo files can go.
                    removedPhotos.forEach { EntryPhotos.delete(this@MainActivity, transactionId, it.fileName) }
                }
                loadAccounts()
                Toast.makeText(this@MainActivity, if (editingId == null) "Entry saved." else "Entry updated.", Toast.LENGTH_SHORT).show()
            } catch (error: SQLException) {
                importedFiles.forEach { EntryPhotos.delete(this@MainActivity, transactionId, it) }
                Log.e(TAG, "Could not save entry", error)
                Toast.makeText(this@MainActivity, "The entry could not be saved. Check device storage.", Toast.LENGTH_LONG).show()
            } catch (error: IOException) {
                importedFiles.forEach { EntryPhotos.delete(this@MainActivity, transactionId, it) }
                Log.e(TAG, "Could not save a photo", error)
                Toast.makeText(this@MainActivity, error.message ?: "A photo could not be saved.", Toast.LENGTH_LONG).show()
            } catch (error: IllegalArgumentException) {
                importedFiles.forEach { EntryPhotos.delete(this@MainActivity, transactionId, it) }
                Log.e(TAG, "Entry was rejected", error)
                Toast.makeText(this@MainActivity, error.message ?: "The entry is invalid.", Toast.LENGTH_LONG).show()
            } catch (error: SecureStorageException) {
                importedFiles.forEach { EntryPhotos.delete(this@MainActivity, transactionId, it) }
                Log.e(TAG, "Secure database is unavailable", error)
                Toast.makeText(this@MainActivity, error.message ?: "Secure storage is unavailable.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private companion object {
        const val TAG = "AccountBook"
        const val PREFS = "account_book"
        const val KEY_FINGERPRINT_LOCK = "fingerprint_lock"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_AUTO_LOCK_MINUTES = "auto_lock_minutes"
        const val KEY_BLOCK_CAPTURE = "block_capture"
        val OBLIGATION_SHORTCUT_CATEGORIES = setOf("Rent", "Utilities", "Insurance", "Society maintenance", "Property tax")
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
    onAuthenticate: () -> Unit,
    onSaveAccount: (String, AccountType, Money, String?) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountWithBalance) -> Unit,
    loadAccountTransactions: suspend (String) -> List<AccountTxnRow>,
    onPostBalanceAdjustment: (AccountWithBalance, Long) -> Unit,
    onLockChoice: (Boolean) -> Unit,
    entryAttachments: List<EntryAttachmentEntity>,
    onSaveCategoryEntry: (String?, String, EntrySave) -> Unit,
    assets: List<AssetEntity>,
    onSaveAsset: (AssetType, String, Map<String, String>, String?) -> Unit,
    onLinkAssetPurchase: (AssetEntity, String) -> Unit,
    onSellAsset: (AssetEntity, String, String) -> Unit,
    inventory: List<InventoryEntity>,
    pledges: List<PledgeEntity>,
    pledgePayments: List<PledgePaymentEntity>,
    onSaveInventory: (InventoryKind, String, Map<String, String>, String?) -> Unit,
    onLinkInventoryPurchase: (InventoryEntity, String) -> Unit,
    onSavePledge: (String, Map<String, String>) -> Unit,
    onLinkInventoryPledge: (PledgeEntity, String) -> Unit,
    borrowers: List<BorrowerEntity>,
    loans: List<LoanEntity>,
    onSaveBorrower: (Map<String, String>) -> Unit,
    onSaveLoan: (String, Map<String, String>) -> Unit,
    onRepay: (String, String, String) -> Unit,
    onArchive: (String, String) -> Unit,
    onReopen: (String) -> Unit,
    chits: List<ChitEntity>,
    chitInstalments: List<ChitInstalmentEntity>,
    chitStages: List<ChitStageEntity>,
    onSetChitStage: (String, Int, StageSave) -> Unit,
    onDeleteEntry: (EntryRow) -> Unit,
    onRevalueAsset: (AssetEntity, LocalDate, Long) -> Unit,
    assetPledges: List<AssetPledgeInfo>,
    pledgeRepayments: List<PledgeRepaymentEntity>,
    onPledgeAsset: (AssetEntity, AssetPledgeDraft) -> Unit,
    onRepayPledge: (AssetPledgeInfo, PledgeRepaymentDraft) -> Unit,
    onEditChit: (String, Map<String, String>) -> Unit,
    onSetChitInstalment: (String, Int, Long?, String?) -> Unit,
    onSaveChit: (Map<String, String>) -> Unit,
    onMarkChitPaid: (String) -> Unit,
    onRecordPrize: (String, Map<String, String>) -> Unit,
    onSetChitValue: (String, String) -> Unit,
    onDeleteChit: (String) -> Unit,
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
    obligations: List<ObligationEntity>,
    onSaveObligation: (ObligationDraft) -> Unit,
    onPayObligation: (ObligationEntity) -> Unit,
    onSkipObligation: (ObligationEntity, String) -> Unit,
    backup: BackupUi,
    lockOn: Boolean,
    onSetLock: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onSaveCategory: (CustomCategory) -> Unit,
    themeMode: ThemeMode,
    onSetTheme: (ThemeMode) -> Unit,
    autoLockMinutes: Int,
    onSetAutoLock: (Int) -> Unit,
    blockCapture: Boolean,
    onSetBlockCapture: (Boolean) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onDeleteObligation: (String) -> Unit,
    onReleasePledge: (String, Map<String, String>) -> Unit,
) {
    when {
        locked -> LockScreen(message = lockMessage, onAuthenticate = onAuthenticate)
        isLoading -> LoadingScreen()
        storageError != null -> StorageErrorScreen(storageError)
        accounts.isEmpty() -> AccountSetupScreen(
            onSaveAccount = onSaveAccount,
            isFirstAccount = true,
            onLockChoice = onLockChoice,
        )
        else -> AppShell(
            accounts = accounts,
            entries = entries,
            period = period,
            netWorthMinor = report?.netWorthMinor ?: 0L,
            report = report,
            businesses = businesses,
            onSaveBusiness = onSaveBusiness,
            installments = installments,
            onSaveInstallment = onSaveInstallment,
            onPayInstallment = onPayInstallment,
            onDeleteInstallment = onDeleteInstallment,
            subCategories = subCategories,
            onSaveSubCategory = onSaveSubCategory,
            onDeleteSubCategory = onDeleteSubCategory,
            onWriteOffLoan = onWriteOffLoan,
            assets = assets,
            onSaveAsset = onSaveAsset,
            onLinkAssetPurchase = onLinkAssetPurchase,
            onSellAsset = onSellAsset,
            inventory = inventory,
            pledges = pledges,
            pledgePayments = pledgePayments,
            onSaveInventory = onSaveInventory,
            onLinkInventoryPurchase = onLinkInventoryPurchase,
            onSavePledge = onSavePledge,
            onLinkInventoryPledge = onLinkInventoryPledge,
            borrowers = borrowers,
            loans = loans,
            onSaveBorrower = onSaveBorrower,
            onSaveLoan = onSaveLoan,
            onRepay = onRepay,
            onArchive = onArchive,
            onReopen = onReopen,
            chits = chits,
            onSaveChit = onSaveChit,
            onMarkChitPaid = onMarkChitPaid,
            onRecordPrize = onRecordPrize,
            onSetChitValue = onSetChitValue,
            onDeleteChit = onDeleteChit,
            pfAccounts = pfAccounts,
            onSavePf = onSavePf,
            onAdjustPf = onAdjustPf,
            trades = trades,
            prices = prices,
            onSaveTrade = onSaveTrade,
            onSetPrice = onSetPrice,
            bizTransfers = bizTransfers,
            bizValuations = bizValuations,
            onSaveTransfer = onSaveTransfer,
            onLinkBusinessTransfer = onLinkBusinessTransfer,
            onSaveValuation = onSaveValuation,
            recurring = recurring,
            onSaveRecurring = onSaveRecurring,
            onConfirmRecurring = onConfirmRecurring,
            budgets = budgets,
            onSaveBudget = onSaveBudget,
            obligations = obligations,
            onSaveObligation = onSaveObligation,
            onPayObligation = onPayObligation,
            onSkipObligation = onSkipObligation,
            backup = backup,
            lockOn = lockOn,
            onSetLock = onSetLock,
            onLockNow = onLockNow,
            onSaveCategory = onSaveCategory,
            themeMode = themeMode,
            onSetTheme = onSetTheme,
            autoLockMinutes = autoLockMinutes,
            onSetAutoLock = onSetAutoLock,
            blockCapture = blockCapture,
            onSetBlockCapture = onSetBlockCapture,
            onDeleteBudget = onDeleteBudget,
            onDeleteObligation = onDeleteObligation,
            onReleasePledge = onReleasePledge,
            accountsContent = {
                AccountsScreen(
                    accounts = accounts,
                    onSaveAccount = onSaveAccount,
                    onUpdateAccount = onUpdateAccount,
                    onDeleteAccount = onDeleteAccount,
                    loadAccountTransactions = loadAccountTransactions,
                    onPostBalanceAdjustment = onPostBalanceAdjustment,
                )
            },
            onSaveCategoryEntry = onSaveCategoryEntry,
            entryAttachments = entryAttachments,
            chitInstalments = chitInstalments,
            chitStages = chitStages,
            onSetChitStage = onSetChitStage,
            onDeleteEntry = onDeleteEntry,
            onRevalueAsset = onRevalueAsset,
            assetPledges = assetPledges,
            pledgeRepayments = pledgeRepayments,
            onPledgeAsset = onPledgeAsset,
            onRepayPledge = onRepayPledge,
            onEditChit = onEditChit,
            onSetChitInstalment = onSetChitInstalment,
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
private fun AccountSetupScreen(
    onSaveAccount: (String, AccountType, Money, String?) -> Unit,
    isFirstAccount: Boolean = false,
    onLockChoice: (Boolean) -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf("") }
    var fingerprintLock by rememberSaveable { mutableStateOf(true) }
    var currency by rememberSaveable { mutableStateOf("INR") }
    var rateText by rememberSaveable { mutableStateOf("") }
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
        Column(modifier = Modifier.padding(top = 16.dp)) {
            Text("Currency", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("INR", "USD").forEach { code ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { currency = code; validationMessage = null },
                        label = { Text(code) },
                    )
                }
            }
        }
        OutlinedTextField(
            value = openingBalanceText,
            onValueChange = { openingBalanceText = it; validationMessage = null },
            label = { Text("Opening balance ($currency)") },
            placeholder = { Text("0.00") },
            supportingText = { Text("Optional. You can start with zero.") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )
        if (currency == "USD") {
            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it; validationMessage = null },
                label = { Text("USD to INR rate") },
                placeholder = { Text("e.g. 83.50") },
                supportingText = { Text("Used to show this account in rupees for net worth.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
        if (isFirstAccount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lock app with fingerprint", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Asks for your fingerprint or screen lock each time you open the app.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = fingerprintLock, onCheckedChange = { fingerprintLock = it })
            }
        }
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
                    Money.fromDecimal(amount, currency)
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
                val rate = if (currency == "USD") rateText.trim() else null
                if (currency == "USD" && rate?.toBigDecimalOrNull()?.signum() != 1) {
                    validationMessage = "Enter the USD to INR rate."
                    return@Button
                }
                isSaving = true
                if (isFirstAccount) onLockChoice(fingerprintLock)
                onSaveAccount(cleanName, selectedType, openingBalance, rate)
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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@androidx.compose.runtime.Composable
private fun AccountsScreen(
    accounts: List<AccountWithBalance>,
    onSaveAccount: (String, AccountType, Money, String?) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountWithBalance) -> Unit,
    loadAccountTransactions: suspend (String) -> List<AccountTxnRow>,
    onPostBalanceAdjustment: (AccountWithBalance, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAddingAccount by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var actionAccount by remember { mutableStateOf<AccountWithBalance?>(null) }
    var viewingId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    if (isAddingAccount) {
        AccountSetupScreen(onSaveAccount = { name, type, openingBalance, fxRate ->
            onSaveAccount(name, type, openingBalance, fxRate)
            isAddingAccount = false
        })
        return
    }
    editingId?.let { id ->
        val row = accounts.firstOrNull { it.account.id == id }
        if (row != null) {
            AccountEditScreen(
                row = row,
                onBack = { editingId = null },
                onSave = { name, type, include ->
                    onUpdateAccount(row.account.copy(name = name, type = type.name, includeInNetWorth = include))
                    editingId = null
                },
                onPostAdjustment = { actualMinor ->
                    onPostBalanceAdjustment(row, actualMinor)
                    editingId = null
                },
            )
            return
        }
        editingId = null
    }
    viewingId?.let { id ->
        val row = accounts.firstOrNull { it.account.id == id }
        if (row != null) {
            AccountTransactionsView(
                row = row,
                loadTransactions = loadAccountTransactions,
                onBack = { viewingId = null },
            )
            return
        }
        viewingId = null
    }
    if (showSettings) {
        AccountSettingsView(
            onBack = { showSettings = false },
            onAddAccount = {
                showSettings = false
                isAddingAccount = true
            },
        )
        return
    }
    actionAccount?.let { row ->
        ItemActionsDialog(
            title = row.account.name,
            deleteMessage = "This account and its opening balance will be removed. Accounts that have other entries cannot be deleted.",
            onEdit = { actionAccount = null; editingId = row.account.id },
            onDelete = { actionAccount = null; onDeleteAccount(row) },
            onDismiss = { actionAccount = null },
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Accounts", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Your account balances",
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Filled.Settings, contentDescription = "Account settings")
            }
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
                            .combinedClickable(
                                onClick = { viewingId = row.account.id },
                                onLongClick = { actionAccount = row },
                            )
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.account.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                AccountType.valueOf(row.account.type).label +
                                    if (row.account.includeInNetWorth) "" else " · left out of net worth",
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
    }
}


/** Edits an account's name, type and whether it counts in net worth. The currency and opening balance stay as they were. */
@Composable
private fun AccountEditScreen(
    row: AccountWithBalance,
    onBack: () -> Unit,
    onSave: (String, AccountType, Boolean) -> Unit,
    onPostAdjustment: (Long) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(row.account.name) }
    var type by rememberSaveable { mutableStateOf(AccountType.valueOf(row.account.type)) }
    var include by rememberSaveable { mutableStateOf(row.account.includeInNetWorth) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Edit account", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${row.account.currency} · balance ${formatMinorUnits(row.balanceMinor)}. The balance changes only through entries.",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; validationMessage = null },
            label = { Text("Account name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
        Text("Type", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
        AccountType.entries.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { type = option },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = option == type, onClick = { type = option })
                Text(option.label)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Include in net worth total", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (include) "This account is counted in the total." else "This account is left out of the total.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = include, onCheckedChange = { include = it })
        }
        Text("Match actual balance", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 24.dp))
        if (row.account.currency != "INR") {
            Text(
                "Matching is available for rupee accounts only.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            var actualText by rememberSaveable { mutableStateOf("") }
            val actualMinor = parseRupeesToMinor(actualText)
            val difference = actualMinor?.let { it - row.balanceMinor }
            OutlinedTextField(
                value = actualText,
                onValueChange = { actualText = it },
                label = { Text("Real balance now (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Text(
                when {
                    difference == null -> "Enter the real balance. The difference is posted as an adjusting entry."
                    difference == 0L -> "The book balance already matches."
                    difference > 0 -> "The book is short by ₹${formatMinorUnits(difference)}. It will be posted as income named Balance adjustment."
                    else -> "The book is over by ₹${formatMinorUnits(-difference)}. It will be posted as an expense named Balance adjustment."
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            OutlinedButton(
                onClick = { if (actualMinor != null) onPostAdjustment(actualMinor) },
                enabled = difference != null && difference != 0L,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Post adjustment") }
        }
        validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        Button(
            onClick = {
                val clean = name.trim()
                if (clean.isEmpty()) validationMessage = "Enter an account name." else onSave(clean, type, include)
            },
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        ) { Text("Save account") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Cancel") }
    }
}

private const val BALANCE_ADJUSTMENT_CATEGORY = "Balance adjustment"

/** Parses a rupee amount typed by the user into paise. Returns null if it is empty or has more than two decimals. */
private fun parseRupeesToMinor(text: String): Long? {
    val cleaned = text.trim().replace(",", "")
    if (cleaned.isEmpty()) return null
    return try {
        val value = BigDecimal(cleaned)
        if (value.stripTrailingZeros().scale() > 2) null
        else value.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).toLong()
    } catch (error: NumberFormatException) {
        null
    } catch (error: ArithmeticException) {
        null
    }
}

private fun formatMinorUnits(minor: Long): String {
    val value = BigDecimal.valueOf(minor, 2).setScale(2)
    return "%,.2f".format(java.util.Locale("en", "IN"), value)
}

/** The transactions that touch one account, newest first. A long press on the account list opens Edit or Delete instead. */
@androidx.compose.runtime.Composable
private fun AccountTransactionsView(
    row: AccountWithBalance,
    loadTransactions: suspend (String) -> List<AccountTxnRow>,
    onBack: () -> Unit,
) {
    var transactions by remember(row.account.id) { mutableStateOf<List<AccountTxnRow>?>(null) }
    LaunchedEffect(row.account.id, row.balanceMinor) {
        transactions = loadTransactions(row.account.id)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        TextButton(onClick = onBack) { Text("Back to accounts") }
        Text(row.account.name, style = MaterialTheme.typography.headlineMedium)
        Text(
            "Balance ${row.account.currency} ${formatMinorUnits(row.balanceMinor)}",
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        val list = transactions
        when {
            list == null -> Text("Loading transactions…")
            list.isEmpty() -> Text("No transactions in this account yet.")
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list) { txn ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txn.description, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                            Text(
                                txn.date + " · " + txn.kind.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            (if (txn.side == "DEBIT") "+" else "−") + txn.currency + " " + formatMinorUnits(txn.amountMinor),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/** Account settings: which accounts count in net worth, and adding an account. */
@androidx.compose.runtime.Composable
private fun AccountSettingsView(
    onBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text("Back to accounts") }
        Text("Account settings", style = MaterialTheme.typography.headlineMedium)
        NetWorthToggle(NetWorthModules.ACCOUNTS, "Bank and cash accounts in net worth")
        NetWorthToggle(NetWorthModules.SECURITY, "Security deposits in net worth")
        Text("Net worth: what counts", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        NetWorthToggle(NetWorthModules.TRADING, "Portfolio (demat and holdings)")
        NetWorthToggle(NetWorthModules.PF, "PF accounts")
        NetWorthToggle(NetWorthModules.ASSETS, "Assets (vehicles, deposits, investments)")
        NetWorthToggle(NetWorthModules.INVENTORY, "Gold, property and other items")
        NetWorthToggle(NetWorthModules.BUSINESS, "Businesses")
        NetWorthToggle(NetWorthModules.BORROWERS, "Lent and borrowed money")
        NetWorthToggle(NetWorthModules.PLEDGES, "Pledge loans")
        OutlinedButton(
            onClick = onAddAccount,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text("Add account")
        }
    }
}
