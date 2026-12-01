# Build Tasks

Work in order. Each task lists acceptance criteria (AC). Mark a task complete only when every AC passes and `./gradlew testDebugUnitTest lintDebug detekt` is green. Record each completion in your session report with the task ID.

## Phase 0: Foundation

- **T-001 Project setup**
  - Create the Gradle multi-module project from `ARCHITECTURE.md`, version catalog, ktlint, detekt, Android Lint configs, `.gitignore` (exclude `local.properties`, `keystore.properties`, `*.jks`, build outputs, backups).
  - Choose the application package name and record it in `DECISIONS.md`.
  - AC: `./gradlew assembleDebug` succeeds; `./gradlew testDebugUnitTest` runs; lint and detekt pass.
- **T-002 Core model**
  - `Money`, `CurrencyCode`, `Rate`, `LocalDate` helpers, fiscal-year helper, typed IDs (UUIDv7 generator), error types.
  - AC: rounding tests (HALF_EVEN); ISO 4217 exponent tests (INR 2, JPY 0, KWD 3); FY boundaries for April and January start.
- **T-003 Database**
  - Room entities and DAOs from `DATA_MODEL.md`; SQLCipher setup; Keystore-wrapped passphrase; schema export enabled.
  - AC: in-memory test inserts and reads each entity; database cannot be opened without the key; migration test scaffold passes.
- **T-004 Design system and navigation**
  - Original theme (colour tokens, typography, shapes), bottom navigation with the five tabs, empty states, form components, Indian number formatting.
  - AC: Compose screenshot tests for light and dark themes; TalkBack labels present on nav items; touch targets at least 48 dp.
- **T-005 Ledger core**
  - `LedgerTransaction` and `Posting` with balance validation per currency; reversal and adjustment functions; repository interface and implementation.
  - AC: unbalanced transaction rejected; reversal restores balances (property test with random transactions); reversing twice refused.
- **T-006 App lock and audit**
  - Biometric or PIN lock, auto-lock, `FLAG_SECURE` setting, audit events on every write path added so far.
  - AC: app is locked after idle timeout; audit event exists for each create and reverse in tests.

## Phase 1: Accounts, categories, transactions, budgets

- **T-010 Accounts**: create, edit, reorder, archive, opening balance. AC: balance equals postings sum; archived accounts reject postings.
- **T-011 Categories**: built-in seed, custom, nested, archive. AC: category with postings cannot be deleted.
- **T-012 Transactions**: income, expense, transfer, split. AC: transfers net zero; splits sum to total.
- **T-013 Attachments**: photo picker and camera, re-encode to JPEG at most 1600 px, thumbnails, SHA-256, duplicate warning, removal with audit. AC: EXIF removed (test with an image containing GPS EXIF); partial failure leaves no files; 10-attachment limit enforced.
- **T-014 Recurring rules**: rules, occurrence generation after confirmation, uniqueness per date. AC: confirming the same occurrence twice creates one transaction.
- **T-015 Search and filter**: AC: filters combine correctly; results match a brute-force reference in tests.
- **T-016 Budgets**: monthly limits, progress, 80% and 100% warnings. AC: matches F4 criteria.
- **T-017 Cash flow report** (model only, UI in Phase 6): AC: totals equal sum of postings; savings-rate "n/a" case tested.

## Phase 2: Assets and net worth

- **T-020 Assets and valuations**: types, details, valuations, document attachments. AC: latest valuation on or before date used; missing valuation flagged, not zero.
- **T-021 Manual prices and FX**: price and FX entry with source note, stale threshold setting. AC: stored prices always carry date and source; stale items listed.
- **T-022 Net worth and trend**: AC: reproducible for any date; stale items listed; trend matches monthly snapshots computed from postings.

## Phase 3: Investments

- **T-030 Instruments, holdings, trades**. AC: sells cannot exceed open quantity.
- **T-031 Lots and cost basis** (`CALCULATIONS.md` section 1). AC: FIFO cases with partial sales, fees, and taxes match hand-computed values.
- **T-032 Unrealised gains and returns** (sections 2 and 3). AC: XIRR within 0.01% of reference cases; "not computable" path tested.
- **T-033 Investment dashboard**. AC: allocation sums to 100.00.

## Phase 4: Borrowers and lending

- **T-040 Borrowers and loans**: create, edit, status transitions with reasons. AC: closing requires zero outstanding unless written off.
- **T-041 Schedules** (`CALCULATIONS.md` sections 6 and 7 for EMI, section 4 and 5 for simple and compound). AC: final balance exactly 0.00 in all cases including rounding-sensitive ones.
- **T-042 Repayments and allocation** (section 8). AC: parts sum to amount; overpayment refused without flag.
- **T-043 Overdue and reminders** (section 9). AC: overdue days correct across month and year boundaries; reminders created once per due date.
- **T-044 Lending register**. AC: totals match loan records.

## Phase 4b: Inventory and pledges

- **T-046 Inventory items**: kinds, metal and land details, attachments, status derived from pledges and sales. AC: unit conversions (grams to milligrams, sqft/acre/cent/ground to sqm) round-trip exactly in tests; an item with an active pledge cannot be sold.
- **T-047 Metal rates and valuation**: manual rates, section 16 formula, manual overrides. AC: both section 16 test cases pass; missing rate returns "unknown".
- **T-048 Sales and realised gains**: section 17. AC: gain equals net proceeds minus acquisition cost (making charges included) in tests; sale creates a ledger transaction.
- **T-049 Pledges**: create, payments, interest, LTV, redeem, renew, auction or default. AC: one active pledge per item; redemption only at zero outstanding; renewal links two pledges; LTV test cases in section 19 pass.
- **T-049b Pledge and inventory reminders and register**: PLEDGE_DUE, PLEDGE_OVERDUE, PLEDGE_AUCTION_RISK; pledge register report. AC: each reminder fires once per due date; register totals match pledge records.

## Phase 4c: Bank, cards, PF, trading

- **T-055 Bank accounts**: BankAccountDetail (account number encrypted and masked in lists), interest income postings. AC: section 20 test case passes; interest totals per FY correct.
- **T-056 Credit cards**: CreditCardDetail, statements, payments, utilisation, late interest estimate. AC: section 21 test cases pass; split payments across two statements match.
- **T-057 PF accounts**: contributions, interest credits, withdrawals, derived balance, PPF estimate. AC: section 22 and 23 test cases pass; PPF maturity reminder fires once.
- **T-058 Trading accounts**: trade kinds, TradeCharge rows, derived fees and taxes, cash account links. AC: section 24 test case passes; F&O trades excluded from lot matching.

## Phase 4d: Real estate and obligations

- **T-046b Real estate**: houses and flats as inventory kinds, property details, net worth, home-loan link through `collateralItemId`. AC: section 26 test case passes; a real estate item never shows an automatic value.
- **T-046c Obligations**: obligations, occurrences, anchor-day rule, paying and skipping, reminders through T-051. AC: section 27 test cases pass; paying creates exactly one transaction; skipping creates none.

## Phase 4e: Business transfers

- **T-080 Business transfers**: business model, transfer posting (debit business, credit personal account), reversal, totals by month, FY, and business. AC: each transfer posts one balanced ledger transaction; reversed transfers are excluded from totals; section 29 test case passes.

- **T-083 Business value in net worth**: business valuations, cost-basis fallback, inclusion in net worth. AC: section 33 test case passes; a transfer does not change net worth on the day it is made.

## Phase 4f: Comprehensive income

- **T-084 Inventory income and expenses**: income and expense entries linked to items, posting to categories and accounts. AC: each entry posts one balanced ledger transaction; linked obligations count as expenses.
- **T-085 Comprehensive income and item XIRR**: sections 34 to 36. AC: all section 34 test cases pass; XIRR matches reference cases within 0.01%; net worth consistency check reports zero double counts.

- **T-086 Valuation update reminders**: quarterly (3-month) update interval setting, stale badges, VALUATION_STALE reminder once per item per quarter, dashboard list. AC: section 37 test cases pass; no more than one reminder per item per quarter.

## Phase 5: Fixed deposits and reminders

- **T-050 FDs and RDs** (sections 10 and 10b). AC: FD maturity matches the formula for n = 1, 2, 4, 12, 365; RD maturity matches section 10b test cases, including a missed-installment case.
- **T-051 Reminder engine**: WorkManager daily job, notifications, dismiss and done states, reboot survival. AC: no duplicate notification per key; reminders survive a simulated reboot test.

- **T-052 Chit funds** (section 15, F15). AC: installment schedule ends at the last month; paid, remaining, and net outlay totals match the sections above; chit return matches the XIRR test case; chit valuation comes only from a manual valuation.

## Phase 6: Reports, export, backup

- **T-060 Report framework**: common header (as-of date, currency, stale banner). AC: every report shows header fields.
- **T-061 Report screens**: cash flow, net worth, budget vs actual, category breakdown, investments, lending register, asset register, capital gains summary (with TaxRules table and effective dates). AC: FY grouping correct at March 31 and April 1.
- **T-062 CSV and PDF export**. AC: exported totals equal on-screen totals (automated comparison).
- **T-063 Encrypted backup and restore** via Storage Access Framework. AC: restore reproduces balances and attachments; wrong password changes nothing.
- **T-064 Full CSV export**. AC: row counts match database counts per table.

## Phase 7: Hardening and release

- **T-070 Performance**: NFR2 benchmark with 10,000 postings (macrobenchmark or Robolectric timing). AC: Home first paint under 1.5 s on the reference device profile.
- **T-071 Accessibility and locale**: TalkBack pass, 200% font scale pass, Indian grouping default. AC: no unlabeled interactive elements per Accessibility Scanner.
- **T-072 Entitlements**: `Entitlements` interface with premium-only features (more accounts, custom categories, bill image upload, more borrowers, more assets) gated by the free limits in FEATURES F16. The owner's build has premium unlocked. AC: each gated feature is blocked when entitlement is off and works when on; no data is hidden or deleted when entitlement changes.
- **T-073 Release build**: R8 minification, signing from environment variables, no `INTERNET` permission verified by a manifest test. AC: release APK builds; manifest test passes; no keystore in repo.
- **T-074 Final review**: all `FEATURES.md` ACs have passing tests; `DECISIONS.md` current; no TODOs in `core-model` or `core-calc`. AC: checklist in `DECISIONS.md` completed.
