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

Ported:
- Fingerprint / screen-lock unlock on every open (`MainActivity`, `ui/Lock.kt`).
- Five-tab shell with Home, Accounts, Add, Reports, More (`ui/Shell.kt`).
- Home: net worth, money-in and money-out tiles, period filter, rotating pie
  with category names and an Unspent slice, recent entries (`ui/Home.kt`).
- Money in / money out breakdown by category, then entries per category (`ui/Breakdown.kt`).
- Add entry: category pick, then category-specific fields and notes (`ui/Add.kt`, `ui/Categories.kt`).

Not ported yet (present in the prototype only):
assets (per-type inputs, deductions, net totals), inventory and real estate,
borrowers (archive, reopen, give again), pledges, chit funds, PF, trading,
business valuation, recurring entries, budgets, obligations, reminders and alerts,
backup, settings, custom category builder, dark theme.

Deliberate choices to review (see DECISIONS.md):
- If the phone has no fingerprint and no screen lock, the app opens without a prompt.
- The Accounts screen's "view home" button is a no-op for now.
- Amounts are summed in INR only; other currencies are stored but not totalled.
