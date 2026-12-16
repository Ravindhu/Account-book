# Data Model (Room)

## Principles

- **Ledger first.** Every money movement is a `LedgerTransaction` with one or more `Posting` rows. Postings balance per transaction per currency.
- **Append-only financial rows.** Corrections use `reversalOf` or `adjustmentOf`. Archiving sets `archivedAt` and `archiveReason`. No hard deletes for financial tables.
- **Keys.** Primary keys are `TEXT` UUIDv7 strings (time-sortable), generated in the app.
- **Money.** `Long` minor units plus a `currency` text column (ISO 4217). Rates are `Long` micro-units (1_000_000 = 1.0).
- **Dates.** `LocalDate` stored as ISO text (`YYYY-MM-DD`). Timestamps stored as `Long` UTC epoch millis.
- **Common columns on every table:** `id`, `createdAt`, `createdBy` (always `owner` in v1), `updatedAt` (for non-financial metadata only), `archivedAt`, `archiveReason`.
- **Room.** Each table has a `@Entity`, DAO, and repository. Money-affecting writes run inside `@Transaction` and validate invariants before insert.

## Entities

### Settings
- `key` (TEXT, PK), `value` (TEXT). Holds the keys listed in `ARCHITECTURE.md`.

### Account
- `id`, `name`, `type` (enum: `CASH`, `BANK_SAVINGS`, `BANK_CURRENT`, `CREDIT_CARD`, `WALLET`, `PREPAID_CARD`, `DEMAT_CASH`, `FOREIGN_CURRENCY`, `OTHER`), `institution`, `currency`, `maskedNumber` (e.g., `XXXX1234`), `colorKey`, `sortOrder`, `openingDate`, `archivedAt`, `archiveReason`.
- Balance = opening balance posting + sum of postings where `accountRef` = this account, signed by side and category kind.

### Category
- `id`, `name`, `kind` (`INCOME`, `EXPENSE`, `TRANSFER`, `INVESTMENT`, `LENDING`, `BORROWING`), `parentId` (nullable), `iconKey`, `colorKey`, `isBuiltIn`, `archivedAt`.
- Built-in set is seeded at first run (for example: Groceries, Dining, Rent, Utilities, Mobile and Internet, Fuel, Transport, Travel, Shopping, Clothing, Health, Insurance, Education, Entertainment, Subscriptions, Gifts and Donations, EMI and Loans, Taxes, Home maintenance, Salary, Business income, Interest received, Dividends, Refunds, Other). The owner can rename, add, nest, and archive.
- A category with postings cannot be deleted, only archived.

### LedgerTransaction
- `id`, `date` (LocalDate), `description`, `notes`, `kind` (`NORMAL`, `TRANSFER`, `REVERSAL`, `ADJUSTMENT`, `OPENING`, `LENDING`, `REPAYMENT`, `INVESTMENT`, `ASSET`, `BUSINESS_TRANSFER`), `reversalOf` (nullable), `adjustmentOf` (nullable), `recurringRuleId` (nullable), `createdAt`.

### Posting
- `id`, `transactionId`, `accountRef` (format `ACCOUNT:<id>`, `ASSET:<id>`, `LOAN:<id>`, `HOLDING:<id>`, `BORROWER:<id>`, `EXTERNAL:<label>`), `side` (`DEBIT` | `CREDIT`), `amountMinor` (Long, positive), `currency`, `fxRateMicro` (nullable, the rate to base currency used on the transaction date), `categoryId` (nullable).
- Invariant: for each transaction and each currency, sum of debits equals sum of credits. Cross-currency transactions must carry `fxRateMicro` on every posting in the foreign currency and balance in base currency.

### Split
- Not a separate table. Splits are multiple postings on one transaction, each with its own `categoryId`, summing to the total.

### Recurring rule
- `id`, `templateTransactionId`, `frequency` (`MONTHLY`, `YEARLY`, `WEEKLY`), `interval`, `startDate`, `endDate` (nullable), `nextDue` (LocalDate), `requiresConfirmation` (Boolean, default true).
- Occurrences are created only after the owner confirms. A unique key on `(recurringRuleId, occurrenceDate)` prevents duplicates.

### Budget
- `id`, `categoryId`, `period` (`YYYY-MM`), `limitMinor`, `currency`. Unique on `(categoryId, period, currency)`.

### Asset
- `id`, `type` (`VEHICLE`, `FIXED_DEPOSIT`, `RECURRING_DEPOSIT`, `PPF`, `NPS`, `INSURANCE_POLICY`, `ART_COLLECTIBLE`, `ELECTRONICS`, `CHIT_FUND`, `OTHER`; gold, silver, land, houses, and flats are in Inventory, not here), `name`, `acquisitionDate`, `acquisitionCostMinor`, `currency`, `notes`, `archivedAt`, `archiveReason`.
- `AssetValuation`: `id`, `assetId`, `asOf` (LocalDate), `valueMinor`, `currency`, `source` (`MANUAL` or `DOCUMENT`), `note`. Unique on `(assetId, asOf)`; a new valuation on the same date replaces by archive-and-insert, not update.
- Asset-specific fields stored as typed columns or in `AssetDetail` (`assetId`, `key`, `value`): for example, `areaSqft`, `registrationNo` (masked), `weightGrams`, `purity`, `maturityDate`, `interestRateMicro`, `policyNumber` (masked), `insurer`.

### Chit fund (asset type `CHIT_FUND`)
- Chit fund is an `Asset`, so it gets every asset feature: valuations, document attachments, value history, archive, and net worth inclusion.
- `AssetDetail` keys: `chitGroupName`, `organiser` (foreman name), `chitValueMinor` (total chit amount), `totalMonths`, `monthlyInstallmentMinor`, `ticketNo`, `startDate`, `commissionPct` (Long micro-units), `dividendPolicy` (text).
- `ChitInstallment`: `id`, `assetId`, `monthNo`, `dueDate`, `amountMinor`, `paidOn` (nullable), `status` (`DUE`, `PAID`, `LATE`, `WAIVED`), `ledgerTransactionId` (nullable). Unique on `(assetId, monthNo)`.
- `ChitPayout`: `id`, `assetId`, `monthNo`, `kind` (`PRIZE`, `DIVIDEND`), `amountMinor`, `receivedOn`, `ledgerTransactionId`. A prize is money received; dividends are money returned to the owner.
- Paying an installment or receiving a payout creates a ledger transaction through the normal ledger rules.

### Chit auction analysis (database version 17)
- `chits` gained `borrowRatePct` (default 12.0), `reinvestRatePct` (default 6.5), `lendRatePct` (default 18.0), `lendReinvestPct` (default 12.0), and `paymentModel` (`flat` or `period`, null means `period`). Migration 16 to 17 adds them.
- Table `chit_stages`: `chitId`, `stageNo`, `discountMinor` (nullable), `monthsForBid` (nullable), `instalmentOverrideMinor` (nullable), `locked` (default 0). Primary key `(chitId, stageNo)`. Blank fields use the automatic value. `locked` is set by Finish.
- Backup and CSV export include every table, so `chit_stages` is included. A backup restores only into the same database version.

## Business transfers

### Business
- `id`, `name`, `notes`, `archivedAt`, `archiveReason`.
- A business is a named destination for transfers, not a separate ledger. Its own accounts and reports are out of scope.
- A business is an asset in net worth. Its value is the latest `BusinessValuation` on or before the as-of date; if none exists, it is the net transfers in at cost (`CALCULATIONS.md` section 33).

### BusinessValuation (manual)
- `id`, `businessId`, `asOf` (LocalDate), `valueMinor`, `currency`, `source` (free text, e.g., "owner's estimate", "balance sheet, typed by owner"), `note`.
- Unique on `(businessId, asOf)`; replacing a valuation is archive-and-insert.

### BusinessTransfer
- `id`, `businessId`, `date`, `amountMinor`, `currency`, `fromAccountId` (the personal account the money left), `purpose` (text, optional), `ledgerTransactionId`, `reversedById` (nullable, set when the transfer is reversed).
- Posting: credit the personal `fromAccountId` and debit `BUSINESS:<businessId>`. A reversal posts the opposite entry and sets `reversedById`.
- Totals count transfers that are not reversed (see `CALCULATIONS.md` section 29).

## Obligations and due dates

### Obligation
- `id`, `title`, `category` (`PROPERTY_TAX`, `SOCIETY_MAINTENANCE`, `INSURANCE_PREMIUM`, `ROAD_TAX`, `VEHICLE_INSURANCE`, `UTILITY`, `SUBSCRIPTION`, `OTHER`), `amountMinor` (typed; may be changed per occurrence), `currency`, `dueDate` (LocalDate, next occurrence), `anchorDay` (Int, the day of month to keep for monthly and yearly dues, clamped to the month end), `recurrence` (`ONE_TIME`, `MONTHLY`, `QUARTERLY`, `HALF_YEARLY`, `YEARLY`), `linkedRef` (nullable: `INVENTORY_ITEM:<id>`, `ASSET:<id>`, `ACCOUNT:<id>`, `LOAN:<id>`), `leadDays`, `status` (`PENDING`, `PAID`, `SKIPPED`), `archivedAt`, `archiveReason`.
- Home loan EMI is not an obligation; it is a loan schedule row (F8). Obligations cover all other recurring dues.

### ObligationOccurrence
- `id`, `obligationId`, `dueDate`, `amountMinor`, `status` (`PENDING`, `PAID`, `SKIPPED`), `paidOn` (nullable), `skipReason` (nullable), `ledgerTransactionId` (nullable).
- Unique on `(obligationId, dueDate)`. Paying or skipping an occurrence creates the next occurrence for recurring obligations.

## Bank accounts

### BankAccountDetail (one row per account of type `BANK_SAVINGS` or `BANK_CURRENT`)
- `accountId`, `accountNumberEncrypted` (full number, encrypted with the database key; masked in every list, shown in full only after app unlock), `ifsc` (text), `branch` (text), `interestRateMicro` (Long, annual savings rate as declared by the bank; 3.5% = 35_000), `interestCreditFrequency` (`MONTHLY`, `QUARTERLY`, `HALF_YEARLY`, `YEARLY`), `minimumBalanceMinor` (nullable, informational).
- Interest credited is recorded as an income transaction in category "Interest received", linked to the account.

## Credit cards

### CreditCardDetail (one row per account of type `CREDIT_CARD`)
- `accountId`, `creditLimitMinor`, `billingDay` (1 to 28), `dueDayOffset` (days after the statement date when payment is due), `annualRateMicro` (rate on unpaid balance as declared, Long micro-units), `annualFeeMinor`, `cardNetwork` (text), `maskedNumber` (last 4 digits only; never the full number).

### CardStatement
- `id`, `accountId`, `periodStart`, `periodEnd`, `statementDate`, `totalDueMinor` (typed from the statement), `minimumDueMinor` (typed from the statement), `dueDate`, `paidMinor` (sum of payments against this statement), `status` (`OPEN`, `DUE`, `PAID`, `PARTIAL`, `OVERDUE`), `attachmentRefs` (through `Attachment`).
- Charges and refunds are postings on the card account. Statements are typed from the bank's document; the app does not compute the bank's statement amounts, only checks them against postings.

## Retirement accounts (PF)

### PfAccount
- `id`, `kind` (`EPF`, `PPF`, `VPF`), `institutionName` (text), `accountNoMasked` (last 4 digits), `openedOn`, `maturityDate` (for PPF: 15 years from opening, typed), `status` (`ACTIVE`, `MATURED`, `CLOSED`), `archivedAt`, `archiveReason`.
- Balance is derived from contributions, interest credited, and withdrawals (no manual balance).

### PfContribution
- `id`, `pfAccountId`, `date`, `employeeMinor`, `employerMinor` (zero for PPF and VPF), `financialYear` (text, e.g., `2026-27`), `ledgerTransactionId`.

### PfInterestCredit
- `id`, `pfAccountId`, `financialYear`, `rateMicro` (declared rate for the year), `interestMinor`, `creditedOn`, `ledgerTransactionId`.

### PfWithdrawal
- `id`, `pfAccountId`, `date`, `amountMinor`, `reason` (text), `ledgerTransactionId`.

## Trading accounts

### TradingAccount
- `id`, `brokerName` (text), `clientIdMasked`, `cashAccountId` (the `DEMAT_CASH` account that holds trading cash), `openedOn`, `status`, `archivedAt`, `archiveReason`.

### TradeCharge
- `id`, `tradeId`, `kind` (`BROKERAGE`, `STT`, `EXCHANGE`, `GST`, `STAMP_DUTY`, `SEBI`, `OTHER`), `amountMinor`.
- A trade's `feesMinor` is the sum of `BROKERAGE`, `EXCHANGE`, `SEBI`, and `OTHER` charges; `taxesMinor` is the sum of `STT`, `GST`, and `STAMP_DUTY`. Both are derived, not typed twice.

### Trade (additions)
- `tradeKind` (`DELIVERY`, `INTRADAY`, `FUTURE`, `OPTION`). Lots and FIFO apply to `DELIVERY` and `INTRADAY`. `FUTURE` and `OPTION` trades record the realised P&L entered at settlement, not lot-matched in v1.
- `tradingAccountId` (nullable, links to the trading account).

## Inventory (gold, silver, land)

### InventoryItem
- `id`, `kind` (`GOLD_ORNAMENT`, `GOLD_COIN`, `GOLD_BAR`, `SILVER_ORNAMENT`, `SILVER_COIN`, `SILVER_BAR`, `LAND_PLOT`, `LAND_AGRICULTURAL`, `REAL_ESTATE_HOUSE`, `REAL_ESTATE_FLAT`), `name`, `storageLocation` (free text, e.g., bank locker 12, home safe), `quantity` (Int, for coins and pieces; 1 for land), `acquiredOn`, `acquisitionCostMinor` (includes making charges), `currency`, `status` (`AVAILABLE`, `PLEDGED`, `SOLD`), `notes`, `archivedAt`, `archiveReason`.
- Status is derived from the presence of an active `PledgeItem` (`PLEDGED`) and a sale record (`SOLD`). The stored status is a cache rebuilt from those rows.

### InventoryMetalDetail (gold and silver items; one row per item)
- `itemId`, `weightMg` (Long, milligrams; 10.5 g = 10_500), `fineness` (Long, parts per thousand: 916 for 22K gold, 999 for silver), `makingChargeMinor` (informational, excluded from market value), `hallmarkId` (optional, masked in lists).

### InventoryPropertyDetail (land and buildings; one row per item)
- `itemId`, `areaMicroSqm` (Long, square metres × 1_000_000; for land, plot area; for flats and houses, the plot or share of land if known), `builtUpAreaMicroSqm` (nullable, buildings only), `carpetAreaMicroSqm` (nullable, buildings only), `unitLabel` (`sqft`, `acre`, `cent`, `ground`, `sqm` for display only; stored in sqm), `surveyNo`, `address` (free text), `village`, `district`, `state`, `ownershipType` (`SOLE`, `JOINT`, `FAMILY`), `registrationDate` (nullable), `registrationNo` (masked in lists), `propertyTaxNo` (masked), `documentRef` (text, e.g., title deed note).
- Property taxes, society maintenance, and insurance are obligations (see "Obligations and due dates"), not fields here.

### MetalRate (manual)
- `id`, `metal` (`GOLD` | `SILVER`), `asOf` (LocalDate), `ratePerGramPureMinor` (price for 1 g of 100% pure metal: 24K gold or 999 silver), `currency`, `source` (free text, e.g., "jeweller's rate, typed by owner"), `enteredAt`.
- Unique on `(metal, asOf, source)`. Replacing a rate is archive-and-insert.

### InventoryValuation (manual, land and optional override for metals)
- `id`, `itemId`, `asOf`, `valueMinor`, `currency`, `source` (`MANUAL`, `METAL_RATE`, `DOCUMENT`), `note`.
- For gold and silver, the default value is computed from the latest `MetalRate` (section 16 of `CALCULATIONS.md`). A manual valuation overrides it only when the owner chooses.
- For land, a manual valuation is required; no automatic value exists.

### InventorySale
- `id`, `itemId`, `soldOn`, `salePriceMinor`, `currency`, `saleCostMinor` (commission or fees), `ledgerTransactionId`, `realizedGainMinor` (computed and stored, see `CALCULATIONS.md` section 17).

### InventoryIncome
- `id`, `itemId`, `kind` (`RENT`, `OTHER_INCOME`), `date`, `amountMinor`, `currency`, `accountId` (the account credited), `periodMonth` (`YYYY-MM`), `notes`, `ledgerTransactionId`.
- Posting: debit the account; credit an income category ("Rental income" or "Other income").

### InventoryExpense
- `id`, `itemId`, `kind` (`REPAIR`, `PROPERTY_TAX`, `MAINTENANCE`, `INSURANCE`, `OTHER`), `date`, `amountMinor`, `currency`, `accountId`, `notes`, `ledgerTransactionId`.
- Recurring dues (property tax, society maintenance) can be recorded as obligations linked to the item (F23) instead; both count the same way.

## Pledges (inventory against a loan)

### Pledge
- `id`, `lenderId` (`Borrower` entity: a bank, a finance company, or a person), `principalMinor`, `currency`, `pledgeDate`, `annualRateMicro` (Long micro-units; the monthly rate shown is `annualRate / 12`), `dueDate`, `penaltyRateMicro` (nullable), `status` (`ACTIVE`, `REDEEMED`, `RENEWED`, `AUCTIONED`, `DEFAULTED`), `statusReason`, `renewedToPledgeId` (nullable), `auctionDate` (nullable), `auctionProceedsMinor` (nullable), `archivedAt`, `archiveReason`.
- Pledges are liabilities: principal counts as borrowed money in net worth (`CALCULATIONS.md` section 11).

### PledgeItem
- `id`, `pledgeId`, `itemId`, `addedOn`, `releasedOn` (nullable).
- Invariant: an item has at most one active `PledgeItem` (`releasedOn` is null) at any time.

### PledgePayment
- `id`, `pledgeId`, `date`, `amountMinor`, `interestPartMinor`, `principalPartMinor`, `penaltyPartMinor`, `ledgerTransactionId`.
- Invariant: the three parts sum to `amountMinor`.

## Key invariants added

9. An inventory item cannot be sold or pledged while it has an active pledge.
10. A pledge's principal equals the sum of its payments' principal parts plus the outstanding principal; redemption requires outstanding principal to be zero.
11. Sold items remain in the archive with their sale record; they are never deleted.
12. An obligation occurrence is paid at most once; a paid or skipped occurrence is never changed, only corrected by reversal.
13. A business transfer is posted and reversed as a pair with its ledger entry; its amount is always positive and in the transfer's currency.

### Instrument
- `id`, `type` (`EQUITY`, `MUTUAL_FUND`, `ETF`, `BOND`, `GOLD_ETF`, `OTHER`), `name`, `symbol` (nullable), `isin` (nullable), `currency`, `notes`, `archivedAt`.

### Holding (investment account link)
- `id`, `instrumentId`, `accountId` (the cash or demat account used), `archivedAt`.

### Trade
- `id`, `holdingId`, `date`, `side` (`BUY` | `SELL`), `quantityMicro` (Long, 6 dp, e.g., 10.5 units = 10_500_000), `priceMinor`, `feesMinor`, `taxesMinor`, `currency`, `ledgerTransactionId`.

### Lot
- `id`, `tradeId`, `holdingId`, `acquiredOn`, `quantityOriginalMicro`, `quantityRemainingMicro`, `unitCostMinor` (includes fees and taxes, computed as `CALCULATIONS.md` section 1), `currency`.
- Invariant: `quantityRemainingMicro` is between 0 and `quantityOriginalMicro`.

### PriceEntry (manual)
- `id`, `instrumentId`, `asOf`, `priceMinor`, `currency`, `source` (`MANUAL` or a note such as "NSE closing price, typed by owner"), `enteredAt`.
- Unique on `(instrumentId, asOf)`; replace by archive-and-insert.

### FxEntry (manual)
- `id`, `fromCurrency`, `toCurrency`, `asOf`, `rateMicro`, `source` (free text), `enteredAt`.

### Borrower
- `id`, `name`, `kind` (`PERSON`, `INSTITUTION`, `OTHER`), `phone` (encrypted at rest with the database key), `address` (free text, optional), `notes`, `archivedAt`.
- Phone is stored as typed. Masked in every list. Never included in CSV export unless the owner ticks an option.

### Loan
- `id`, `direction` (`LENT` | `BORROWED`), `borrowerId`, `principalMinor`, `currency`, `startDate`, `interestType` (`NONE`, `SIMPLE`, `COMPOUND`, `EMI`), `annualRateMicro` (Long, 0.12 = 120_000), `compoundingPerYear` (nullable: 1, 2, 4, 12, 365), `termMonths` (nullable), `dueDate` (nullable), `penaltyRateMicro` (nullable), `penaltyCapMinor` (nullable), `status` (`ACTIVE`, `CLOSED`, `WRITTEN_OFF`, `DEFAULTED`), `statusReason`, `archivedAt`.
- Documents (IOU, promissory note) are attached through `Attachment`.
- `collateralItemId` (nullable): links a borrowed loan to the inventory item it is secured on, for example a home loan on a flat. The item's value still counts in net worth; the loan's outstanding principal counts as borrowed.

### ScheduleRow
- `id`, `loanId`, `periodNo`, `dueDate`, `openingMinor`, `interestMinor`, `principalMinor`, `closingMinor`. Generated from `CALCULATIONS.md` sections 6 and 7; regenerated only if the loan's terms change before any payment is recorded.

### LoanPayment
- `id`, `loanId`, `date`, `amountMinor`, `penaltyPartMinor`, `interestPartMinor`, `principalPartMinor`, `overpayment` (Boolean), `ledgerTransactionId`.
- Invariant: the three parts sum to `amountMinor`.

### FixedDeposit
- Stored as an `Asset` of type `FIXED_DEPOSIT` plus `AssetDetail` rows for `principalMinor`, `annualRateMicro`, `compoundingPerYear`, `startDate`, `maturityDate`. Maturity value computed by `CALCULATIONS.md` section 10.

### Attachment
- `id`, `ownerType` (`TRANSACTION`, `ACCOUNT`, `ASSET`, `TRADE`, `LOAN`, `BORROWER`, `INVENTORY_ITEM`, `PLEDGE`, `CARD_STATEMENT`, `PF_ACCOUNT`), `ownerId`, `kind` (`BILL`, `INVOICE`, `RECEIPT`, `IOU`, `DOCUMENT`, `PHOTO`), `filePath` (relative to `filesDir/attachments`), `thumbPath`, `mimeType` (always `image/jpeg` or `application/pdf`), `sizeBytes`, `sha256`, `widthPx`, `heightPx`, `note`, `createdAt`, `removedAt`.
- Multiple attachments per owner allowed. Duplicate detection: same `sha256` on the same owner shows a warning, not a block.

### Reminder
- `id`, `kind` (`RECURRING_DUE`, `EMI_DUE`, `LOAN_OVERDUE`, `FD_MATURITY`, `CHIT_INSTALLMENT_DUE`, `CARD_DUE`, `PPF_MATURITY`, `OBLIGATION_DUE`, `OBLIGATION_OVERDUE`, `PLEDGE_DUE`, `PLEDGE_OVERDUE`, `PLEDGE_AUCTION_RISK`, `PRICE_STALE`, `VALUATION_STALE`, `CUSTOM`), `targetRef`, `dueDate`, `leadDays`, `status` (`PENDING`, `SHOWN`, `DISMISSED`, `DONE`), `createdAt`.
- Unique on `(kind, targetRef, dueDate)` so a reminder is created once.

### AuditEvent
- `id`, `at` (UTC millis), `action` (`CREATE`, `UPDATE`, `ARCHIVE`, `REVERSE`, `ATTACH`, `DETACH`, `BACKUP`, `RESTORE`, `EXPORT`), `entity`, `entityId`, `beforeJson`, `afterJson` (nullable; masked for sensitive fields).

## Key invariants (enforced in code, tested)

1. Each `LedgerTransaction` balances per currency (debits equal credits).
2. Reversing a transaction creates a new transaction whose postings mirror the original; reversing twice is refused.
3. A `Lot`'s remaining quantity never goes negative; a sell cannot exceed the open quantity on the holding.
4. A loan payment's parts sum to the payment amount; overpayment needs the explicit flag.
5. Asset valuation used for a date is the latest valuation with `asOf` on or before that date; none means "value unknown", never zero.
6. Net worth uses only prices and valuations dated on or before the report date.
7. A category with postings cannot be deleted.
8. Attachments are re-encoded before storage; the stored file never contains the original EXIF data.

## Migrations

- Schema version starts at 1 in T-003. Every schema change adds a numbered Room migration and a migration test that opens the old schema and checks data survives.
- `exportSchema = true`; schema JSON files are committed under `core-data/schemas/`.
