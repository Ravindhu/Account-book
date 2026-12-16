# Decisions Log

Record every assumption or choice made during the build. Format:

```
## D-XXX: Title
- Date:
- Context:
- Decision:
- Reason:
- Reversible? yes/no
```

## D-001: Platform and stack (supersedes earlier web-stack decision)
- Date: 2026-12-01
- Context: Owner chose an Android app.
- Decision: Native Android, Kotlin, Jetpack Compose, Room with SQLCipher, Hilt, WorkManager, Vico charts, JUnit 5 and Kotest.
- Reason: Owner wants an installable app that runs offline on the phone.
- Reversible? Only before T-001 is complete.

## D-002: Manual entry only
- Date: 2026-12-01
- Context: Owner asked for manual entry only.
- Decision: No bank or broker imports, no price or FX feeds, no account aggregation, no SMS or email parsing. Prices, FX rates, and valuations are typed in.
- Reason: Owner's stated preference; avoids network access and data-sharing concerns.
- Reversible? yes.

## D-003: No INTERNET permission
- Date: 2026-12-01
- Context: Follows from D-002.
- Decision: The manifest does not declare `INTERNET`. Adding it requires owner approval logged here.
- Reversible? yes, with owner approval.

## D-004: Money representation
- Date: 2026-12-01
- Context: Floating point is unsafe for money; Room stores primitives well.
- Decision: `Long` minor units plus currency code; rates as `Long` micro-units; `BigDecimal` in domain arithmetic.
- Reversible? no after T-003 (migration cost).

## D-005: Lot method
- Date: 2026-12-01
- Context: Sale cost basis method not specified.
- Decision: FIFO by default; configurable in Settings later.
- Reversible? yes.

## D-006: Loan repayment allocation order
- Date: 2026-12-01
- Context: Not specified.
- Decision: Penalty, then interest, then principal, unless the loan terms state otherwise.
- Reversible? yes, per loan.

## D-007: Base currency and locale
- Date: 2026-12-01
- Context: Owner is in India.
- Decision: INR base currency; Indian digit grouping by default; multi-currency supported.
- Reversible? yes.

## D-008: Export formats
- Date: 2026-12-01
- Context: Owner asked for CSV-style and report outputs; Excel libraries are large on Android.
- Decision: CSV and PDF in v1. Excel export can be added later.
- Reversible? yes.

## D-009: Backup
- Date: 2026-12-01
- Context: Data stays on the phone; the phone can be lost.
- Decision: Owner-triggered encrypted backup to a chosen location via Storage Access Framework. No automatic cloud backup.
- Reversible? yes.

## D-010: Attachments stay local
- Date: 2026-12-01
- Context: Bills and documents may be sensitive.
- Decision: Stored in app private storage, re-encoded to JPEG (EXIF removed), included only in encrypted backups.
- Reversible? yes.

## D-011: Encryption
- Date: 2026-12-01
- Context: Financial data at rest on a personal device.
- Decision: SQLCipher with a passphrase wrapped by an Android Keystore key; app lock by biometric or PIN; `FLAG_SECURE` optional.
- Reversible? no after T-003 (migration cost).

## D-012: Original design, not a copy
- Date: 2026-12-01
- Context: Owner asked for the same UI as the Account Book app on Google Play. Copying another app's UI, icons, colours, or text is not allowed under the project's rules.
- Decision: Build the same functional screens and navigation flow (five-tab layout, transaction entry, account and report lists) with an original visual design. No assets, screenshots, colours, or copy from the other app.
- Reason: Copyright and trade dress.
- Reversible? yes.

## D-013: Built-in categories
- Date: 2026-12-01
- Context: Owner asked for more categories.
- Decision: About 25 built-in categories with Indian context, plus owner-defined nested categories.
- Reversible? yes.

## D-014: Asset and borrower types
- Date: 2026-12-01
- Context: Owner asked for more assets, borrowers, and accounts.
- Decision: Asset types as listed in `DATA_MODEL.md`; account types as listed; borrowers without contact import.
- Reversible? yes.

## D-015: Bill images
- Date: 2026-12-01
- Context: Owner asked for bill image upload.
- Decision: Local attachments from the photo picker or camera, up to 10 per transaction, 20 MB per file on import, re-encoded.
- Reversible? yes.

## D-016: Premium features
- Date: 2026-12-01
- Context: Owner listed the features that belong to the premium version.
- Decision: Premium-only features are: more accounts, custom categories, bill image upload, more borrowers, more assets. Free limits are in FEATURES F16. The owner's build has premium unlocked. Chit funds, FDs, RDs, lending, investments, reports, backup, and export are not premium-gated.
- Reversible? yes.

## D-017: RD compounding
- Date: 2026-12-01
- Context: Owner's RDs use monthly interest.
- Decision: Monthly compounding; each installment is deposited at the start of its month. Formula in `CALCULATIONS.md` section 10b.
- Reversible? yes.

## D-018: Lent money in net worth
- Date: 2026-12-01
- Context: Owner chose how lent money counts.
- Decision: Lent money counts at outstanding principal only in net worth. Accrued interest is shown on the lending register, not added to net worth. Borrowed money is deducted at outstanding principal.
- Reversible? yes.

## D-019: Chit fund as an asset
- Date: 2026-12-01
- Context: Owner wants chit funds tracked, with every asset feature.
- Decision: Chit fund is asset type `CHIT_FUND`, with installments, prize and dividend payouts (`DATA_MODEL.md`), feature set F15, and formulas in `CALCULATIONS.md` section 15. Its net worth value comes only from a manual valuation.
- Reversible? yes.

## D-020: Gold, silver, and land are inventory items
- Date: 2026-12-01
- Context: Owner wants an inventory system for gold, silver, and land.
- Decision: These items move out of `Asset` into `InventoryItem` (details in `DATA_MODEL.md`). Buildings, vehicles, deposits, and other assets stay in `Asset`. Inventory gets its own valuation rules (`CALCULATIONS.md` sections 16 and 17).
- Reversible? yes, before T-046.

## D-021: Pledges are loans secured by inventory
- Date: 2026-12-01
- Context: Owner wants to track items pledged against loans.
- Decision: A pledge is a borrowing from a lender (borrower entity) secured by one or more inventory items. Principal counts as borrowed money in net worth; pledged items stay in asset value. Each item can have one active pledge.
- Reversible? yes.

## D-022: Metal market value
- Date: 2026-12-01
- Context: Gold and silver are valued by weight and purity.
- Decision: Market value = weight × fineness × rate per gram of pure metal, using manually entered rates. Making charges are excluded from market value. Missing rate means "unknown".
- Reversible? yes.

## D-023: Loan-to-value threshold
- Date: 2026-12-01
- Context: Pledge lenders usually cap the loan against the item's value.
- Decision: LTV is shown on every pledge. The warning threshold is 75% by default, configurable in Settings. The number is informational; the app does not enforce any lender's rule.
- Reversible? yes.

## D-024: Bank, card, PF, and trading tracking
- Date: 2026-12-01
- Context: Owner asked for bank accounts (with interest), credit cards, PF, and trading.
- Decision: Bank and card details extend `Account`. Credit card statements are typed from the bank's document; the app checks them against postings. PF balance is derived from contributions, interest, and withdrawals. Trading uses the existing trade model with per-trade charge rows; futures and options record realised P&L at settlement in v1.
- Reversible? yes.

## D-025: Typed bank figures, estimates labelled
- Date: 2026-12-01
- Context: Manual-entry rule (D-002) means bank-computed figures are typed in, not fetched.
- Decision: Where the app estimates a figure (late card interest, PPF interest, savings interest), it labels the estimate and shows the difference from the typed bank figure once entered.
- Reversible? yes.

## D-026: Card and PF data protection
- Date: 2026-12-01
- Context: Card and PF numbers are sensitive.
- Decision: Only the last four digits of card numbers and PF account numbers are stored. Full numbers are never entered in the app.
- Reversible? yes.

## D-027: Trading scope in v1
- Date: 2026-12-01
- Context: Derivatives need contract-level tracking that is larger than the spot model.
- Decision: Lots and FIFO for delivery and intraday trades. Futures and options: realised P&L entered at settlement, no contract tracking.
- Reversible? yes; contract tracking can be added later.

## D-028: Houses and flats are inventory items
- Date: 2026-12-01
- Context: Owner asked for real estate in net worth and inventory.
- Decision: `PROPERTY_HOUSE` and `PROPERTY_FLAT` move from `Asset` to Inventory, alongside land. Real estate uses manual valuations only.
- Reversible? yes, before T-046.

## D-029: Generic obligations
- Date: 2026-12-01
- Context: Owner wants due reminders for property tax, maintenance, and similar dues.
- Decision: One `Obligation` entity with categories and recurrence covers all recurring dues except loan EMIs (which stay in the loan schedule). Paying creates a ledger transaction.
- Reversible? yes.

## D-030: Property loans link to the property
- Date: 2026-12-01
- Context: Home loans are secured by the flat or house.
- Decision: A borrowed loan can link to an inventory item through `collateralItemId`. The property stays in net worth at its value; the loan counts as borrowed money.
- Reversible? yes.

## D-031: Business transfers only
- Date: 2026-12-01
- Context: Owner wants only to track money transferred from personal accounts to a business.
- Decision: A simple business record and a transfer log with totals. No separate business ledger, entities, or business reports.
- Reversible? yes.

## D-032: Business counts in net worth
- Date: 2026-12-01
- Context: Owner wants all assets in net worth, including the business.
- Decision: The business is an asset. Its value is the latest business valuation; with none, it is the net transfers in at cost. Transfers move value from personal cash to the business, so net worth is unchanged when a transfer is made.
- Reversible? yes.

## D-034: Invoices and GST out of scope in v1
- Date: 2026-12-01
- Context: Service businesses usually issue invoices and handle GST; the owner asked for transactions only.
- Decision: v1 records business income and expenses as transactions. Invoices, GST returns, and tax filing are out of scope.
- Reversible? yes; invoicing can be added later.

## D-035: Comprehensive income formula
- Date: 2026-12-01
- Context: Owner wants comprehensive income for gold, silver, and real estate to get correct net worth.
- Decision: Comprehensive income = value change (end value − start value − additions) + sale proceeds + net income (income − expenses). Defined in `CALCULATIONS.md` section 34.
- Reversible? yes.

## D-036: Income in cash, value in assets
- Date: 2026-12-01
- Context: Rent and sale money could be double counted if also added to an item's value.
- Decision: Income and expenses are postings on accounts only. An item's value is its latest valuation (or metal value) and is never adjusted for income. Sales move value out of the asset and proceeds into cash.
- Reversible? yes.

## D-037: Unrealised changes in comprehensive income
- Date: 2026-12-01
- Context: Owner asked whether comprehensive income should include unrealised value changes.
- Decision: Yes, included by default. A report option can show the figure without them.
- Reversible? yes.

## D-038: Quarterly valuation updates
- Date: 2026-12-01
- Context: Owner first asked for a one-month update cycle, then chose quarterly as the better fit.
- Decision: Valuations, metal rates, instrument prices, and business valuations are considered stale after three calendar months (setting, default 3). Stale items get a badge and one reminder per quarter.
- Reversible? yes.

## D-039: Full bank account number stored encrypted
- Date: 2026-12-01
- Context: Owner asked to add bank account numbers. D-026 limited only card and PF numbers to the last four digits; bank accounts were not covered.
- Decision: Bank account numbers are stored in full, encrypted with the database key. Lists show the last four digits only. The full number is shown after app unlock. Card and PF numbers stay last-four only.
- Reversible? yes (switch to last-four storage by migration).

## Open questions for the owner


- Whether single-owner app lock is enough, or you also want a recovery key for the backup.
- Do you want the full bank account number stored (D-039), or only the last four digits?
- Free-tier limits in F16 (3 accounts, 3 borrowers, 3 assets) are placeholders. Confirm or change them.
- Auction-risk reminder: default 90 overdue days in R18.8 is a placeholder. What number of days should trigger the reminder?
- Pledge LTV warning: is 75% the right default for your lenders?
- Obligation reminder lead days: default 7 days is a placeholder. What lead time do you want for property tax and insurance?
- Is the cost basis (transfers in, less reversals) an acceptable default business value until you enter a valuation?
- "Bank account with" (your message was cut off): did you mean interest tracking, a joint account, or something else? Reply and I'll update the spec.

## Android port decisions (ledger-app)

- Unlock uses BiometricPrompt with BIOMETRIC_STRONG or DEVICE_CREDENTIAL, so there is no separate app PIN. The activity is a FragmentActivity for this reason.
- If the phone has no fingerprint and no screen lock, the app opens without a prompt. This is a security tradeoff; revisit before release (option: block use until a screen lock is set).
- When the lock is on, the app locks after it has been away for the auto-lock time (Settings; default 5 minutes, "Immediately" locks every time). Lock now is in Settings.
- Category entries post to `EXTERNAL:CATEGORY:<name>`. Legacy `EXTERNAL:INCOME` / `EXTERNAL:EXPENSE` rows display as "Other income" / "Other".
- Amounts are totalled in INR only for now; other currencies are stored but not summed.
- Dependency injection is manual (constructed in MainActivity), not Hilt, to keep the build small.

## Prototype port decisions (items 1–14)
- Money is stored as paise (`Long`); parsing uses `parseRupees` (HALF_EVEN). Trades, business transfers and inventory are INR. Only the funded trading account is USD, with a rate per entry.
- Recurring entries post only after the user confirms each due date. The prototype text says so; its code posted automatically.
- Reminders are calculated from the data each time, not stored. Lead time is 7 days.
- Budget spending is read from the ledger for the current month (the prototype used fixed demo numbers).
- Paying an obligation posts an expense from its account and moves the due date by its cadence. Skipping records a reason and posts nothing.
- Backup file: magic `ABK1`, PBKDF2-HMAC-SHA256 (210,000 iterations), AES-256-GCM. Contents are every table as JSON. Restore needs the same database version and replaces all data in one transaction. There are no attachments in this app.
- CSV export is plain text, not encrypted. The screen says so.
- Custom categories store their fields as JSON. Builder field types map onto the four stored field kinds (amount, date, text, choice). Every custom category needs an amount field.
- Dark theme follows the phone by default; the user can choose light or dark in Settings.
- The screenshot block (`FLAG_SECURE`) is on by default, as in the prototype.

## Chit auction analysis (round 5)
- The chit screen now shows the auction model from the chit investment analysis calculator: a discount per stage from the monthly minimum bid, Finish to lock a stage's discount, and a lending overlay. It replaces the earlier what-if table (prize and winning bid are still recorded).
- XIRR shows "–" when the cash flows have more than one root. MIRR is shown alongside it. Both are rates, so they are the only Double values in the chit analysis; money stays in paise.
- Default payment model is `period`. Flat is available per chit.
- Auction months are the stages still to come, unless typed. Typing a value stops it from following the instalment schedule.
