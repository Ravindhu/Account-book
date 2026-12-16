# Build status

## Implemented
- T-001 Project skeleton: Gradle multi-module (`core-model`, `core-calc`), Kotlin 2.0.21, JUnit 5.
- Android app: first-run account setup, Home account-only net-worth summary, monthly cash flow, account balance pie chart, recent activity, income/expense entry, and Accounts navigation.
- Account metadata and opening ledger postings persist in a Room database encrypted with SQLCipher; its passphrase is wrapped by Android Keystore.
- T-002 Money: `Money` in minor units, `HALF_EVEN` rounding, currency exponents, currency-mismatch refusal.
- Interest: simple (CALCULATIONS section 4), compound (section 5).
- EMI: monthly installment (section 6).
- Compound interest (section 5) now uses exact BigDecimal arithmetic (exp/ln series). The floating-point version is removed.
- Ledger core (T-004 pure part): balanced immutable transactions per currency, append-only ledger, one-time reversal, account balances.
- FIFO lot matching for sales (CALCULATIONS section 1), with rounding remainder on the last lot.
- XIRR (section 3) by bisection; returns null when not computable. Solves a rate, not money.
- Loan amortization schedule (section 7) and recurring deposit maturity (section 10b).
- Overdue days and penalty with cap (section 9); repayment allocation, penalty then interest then principal, overpayment only with the flag (section 8).
- Fixed deposit maturity (section 10).
- Net worth (section 11): any unknown value makes the total unknown, never zero.

## Verified
- `./gradlew assembleDebug` succeeds and produces `app/build/outputs/apk/debug/app-debug.apk`.
- `./gradlew test` passes for `core-model` and `core-calc`.
- Expected values were checked with an independent Python calculation:
  EMI 8884.88; simple 872.60; compound annual 100.00; compound monthly 12% 126.83; compound 10% for 182 days 48.67; half-even rounding 0.125 → 0.12, 0.135 → 0.14.
- Ledger test logic reviewed by hand; not executed.
- Penalty 197.26, accrued interest 1019.18, FD interest 7185.90 (7% quarterly, one year): checked independently.
- Schedule first row (interest 1000.00, principal 7884.88, closing 92115.12), RD maturity 12809.33, XIRR 20% for a one-year doubling: checked independently.
- FIFO example (sell 15 of 10@100 and 10@120 for 1950): gains 300 and 50, total 350: checked by hand.

## Not verified
- The Android account setup has not been run on an emulator or device.

## Known issues
- None open in the calculation core. The code has not been compiled yet, so compile errors are possible.

## Next
- Expand the encrypted Room schema and app screens to cover the remaining account-book features.
- Pure calculations are complete for the spec. Remaining work is Android-only: Room, screens, reminders, reports, backup.

## Prototype port (current state, not yet compiled)

Written against the prototype in `prototype/index.html`. Not built or run yet: the
agent sandbox cannot reach Google's Maven or Gradle hosts, so the first real build
must be done with JDK 17 and Android SDK 35 (`./gradlew assembleDebug`).

Branch `android-prototype-port` holds the port. Pushing it was blocked (GitHub
returned 403 for `Ravindhu/Account-book`); the commits are local until access is fixed.

All 14 prototype items are written:
1. Assets: per-type inputs, deductions, net totals (`assets/`, `ui/AssetScreens.kt`).
2. Inventory and real estate, pledges with loan-to-value warning (`inventory/`, `ui/InventoryScreens.kt`).
3. Borrowers and loans: archive with reason, reopen, give loan again, repayments (`borrowers/`, `ui/BorrowerScreens.kt`).
4. Pledges: lender picked from borrowers.
5. Chit funds: monthly table, installment periods, minimum bid, foreman commission, best month, return colouring (`chits/`, `ui/ChitScreens.kt`).
6. PF and trading: average-cost holdings, realised and unrealised gains (`trading/`, `ui/PfTradingScreens.kt`).
7. Business: money sent in, valuations, business value in net worth (`business/`, `ui/BusinessScreens.kt`).
8. Recurring entries: rules, due dates confirmed before posting; Home banner (`recurring/`, `ui/RecurringScreens.kt`).
9. Budgets (spending read from the ledger) and obligations (Paid posts an expense, Skip needs a reason; edit and delete) (`budgets/`, `obligations/`, `ui/BudgetObligationScreens.kt`).
10. Reminders and alerts: bell with count; obligations, recurring, loans, pledges within 7 days; stale valuations (`reminders/`, `ui/ReminderScreens.kt`).
11. Backup: AES-256-GCM file with a PBKDF2 key from the user's password; restore shows counts before replacing; CSV export as a zip (`backup/`, `ui/BackupScreens.kt`).
12. Settings: fingerprint lock toggle, lock now, auto-lock time, screenshot block, theme (`ui/SettingsScreen.kt`).
13. Custom categories: name, expense or income, fields; used in every picker (`ui/CustomCategories.kt`, `ui/CategoryBuilderScreens.kt`).
14. Dark theme: follows the phone or set to light or dark in Settings (`ui/Theme.kt`).

Database: Room version 11 (SQLCipher), migrations 1→2 through 10→11 in `data/LedgerDatabase.kt`.
Each migration must match its entity exactly, because `exportSchema = false`.

Not built (gaps still open):
- Budgets and obligations: no edit for budgets (setting a budget replaces it).
- Placeholder settings from the prototype: reminder lead time (fixed at 7 days), pledge LTV warning (fixed at 75%), currency and financial year (fixed). These are stated on the Settings screen.
- Organizer (foreman) view for chit funds (not in the 14 items).
- Trades do not post to the cash ledger; pledges have no release flow.
- USD amount label on entry forms still says ₹ in places.
- `ledger-app/app-debug.apk` is a stale committed build; delete it.
- Built-in categories cannot be renamed or archived.

Deliberate choices to review (see DECISIONS.md):
- If the phone has no fingerprint and no screen lock, the app opens without a prompt.
- Auto-lock defaults to 5 minutes away; the lock is off until the user turns it on.

## Round 2 (requested list)

Built, not compiled in the build sandbox (Gradle is blocked there). Build with JDK 17 and SDK 35 before trusting it.

- Trades settle in cash: buy posts an Investments expense, sell posts an Investment sale income, to the chosen INR account.
- Pledge release: records principal, interest and appraiser charges on the pledge; no ledger entry.
- Home: swipe pages for the pie, 12-month income and expense bars, and 12-month net worth with the monthly change.
- Assets: PMS, AIF, unlisted shares and mutual fund types. Assets report sits at the back of the screen.
- Security deposit account type (counted in net worth, not in bank balances).
- Net worth covers all modules, with a switch on each module screen to leave it out of the total. Liabilities (money borrowed, pledge loans) count as negatives.
- Liquidity: FY income less expenses, unpledged gold at 70%, money lent, broker and trading, bank balances. Known overlap: bank balances already include the FY income and expenses, so the figure double-counts that surplus. Kept as the requested formula; review before relying on it.
- Full net worth report screen.
- Roundup tracker (tracking only, no postings).
- Loan write-off (record only, no ledger entry). Written-off loans leave receivables and reminders.
- Multiple businesses, each with its own transfers and valuations.
- Instalment plans (EMI): pay next instalment posts an expense.
- Sub-categories under a main category. Car: Diesel, Maintenance, FASTag seeded. Breakdowns roll sub-categories up to the main category.
- Launcher icon: adaptive icon (ledger book with a rupee coin).
- Database version 12, migration 11 to 12.

Open: the organiser (foreman) chit view has not been specified.

## Round 3 (entry editing and category photos)
- Tapping an entry in Home (Recent entries) or in a category's entry list opens it in the entry form. Saving replaces the entry under the same id, with the new account, amount, date, category, fields and notes. Built-in and custom categories both work.
- Photo fields in a category now open a photo picker (up to 10 photos per entry, images only). Photos are copied to app storage, rotated upright, scaled to about 1600 px and saved as JPEG. Removing a photo while editing deletes it.
- Database version 14: `ledger_transactions.fieldsJson` (entry form values and notes) and table `entry_attachments`. Migration 13→14 is in `data/LedgerDatabase.kt`.
- Photo fields saved before this round (plain text fields with the hint "Attach photo later") are read back as photo fields.

Deviations and gaps (decide before release):
- Editing changes the stored entry in place. FEATURES R3.4 asks for a reversal plus a new entry, so the original stays in the audit trail. There is no audit log in the code yet.
- Entries saved before this round have no saved form values. Editing them fills in the amount, date, account and category only; other fields and notes start empty.
- Photos are not included in encrypted backup (FEATURES R13.1 asks for them). Restoring a backup loses photos.
- Photos are stored unencrypted in app-private storage. The 20 MB import limit from D-010 is not enforced.
- Not compiled or run. This environment cannot download Gradle or the Android SDK, so the change was checked by reading only.

## Round 5 (chit auction and lending analysis)

Built, compiled in part. The pure calculation compiled with the Kotlin compiler bundled with Gradle and matches the calculator. The Android app was not compiled: Maven and Google's Maven host are not reachable from the build sandbox. Build with JDK 17 and SDK 35 and run `core-calc` tests before trusting it.

- Chit detail now shows the auction analysis: per-stage table (discount, net, instalment, paid, gain, XIRR, MIRR), a lending table, and a summary. Tap a stage to edit its discount (Finish locks it), months for bid, and instalment.
- Chit form: minimum bid, commission, payment model, MIRR borrowing and reinvestment rates, lending and reinvestment rates.
- Home shows the best chit stage by MIRR. The chit list shows each chit's best stage.
- Database version 17, migration 16 to 17: new columns on `chits` and new table `chit_stages`. Backups made before this version do not restore into it.
- The old what-if table and its returns were removed from the chit screen. Installment records, prize recording and installment amounts are unchanged.
- Calculation is in `core-calc` (`AuctionCalc.kt`), tests in `core-calc/src/test`. Helpers in `chits/ChitAuction.kt`.

## Round 4 (edit everywhere, reminders, chits, accounts)

Built, not compiled in the build sandbox. Build with JDK 17 and SDK 35 before trusting it.

- Accounts: tap an account to edit its name and type, and to switch it in or out of the net worth total (per account). Currency and opening balance stay as they were. Net worth module total counts only accounts switched in; liquidity is unchanged.
- Database version 15, migration 14 to 15: `accounts.includeInNetWorth` (default on) and table `chit_instalments`.
- Reminders: each reminder opens what it is about. Chit reminders open the chit, loan reminders open the borrower, pledge reminders open Pledges, obligation and recurring reminders open their lists, valuation reminders open Inventory.
- Chits: "Edit chit details" changes name, installment, period, total, paid count, bids, commission, organiser and first date. Prize and winning bid are kept.
- Chits: each paid installment can be edited to the amount actually paid. Tap a paid row; "Use monthly" goes back to the monthly amount. Totals, net position and returns use these amounts.
- Instrument returns: PPF, insurance, unlisted, mutual fund and AIF assets take an optional start date. The asset detail screen shows the total return and the annualised return. RD uses the IRR of its monthly deposits. Without a start date only the total return is shown.
- Google account backup: "Back up to Google account" encrypts the backup with the same password as the file backup and stores it in the app's private Drive folder (drive.appdata). "Restore from Google account" downloads it and then asks for the password. The password is never sent to Google.
- Match actual balance: open an account (rupee accounts only), enter the real balance, and post the difference as an entry named "Balance adjustment". Short by money posts as income; over by money posts as an expense. The difference is exact, to the paisa.
- Google setup needed before it works: enable the Google Drive API in the Google Cloud project; create an Android OAuth client for package com.example.ledgerapp with the SHA-1 of the signing key. No client secret is stored in the repo.

Not done (needs a decision, see the reply):
- Backup photos: attachments are not included in Google or file backups.
- Editing transactions that come from modules (opening balances, transfers, trades, instalment payments). Only money-in and money-out entries are editable.
