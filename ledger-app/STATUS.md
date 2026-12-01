# Build status

## Done (written, not yet compiled)
- T-001 Project skeleton: Gradle multi-module (`core-model`, `core-calc`), Kotlin 2.0.21, JUnit 5.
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
- Expected values were checked with an independent Python calculation:
  EMI 8884.88; simple 872.60; compound annual 100.00; compound monthly 12% 126.83; compound 10% for 182 days 48.67; half-even rounding 0.125 → 0.12, 0.135 → 0.14.
- Ledger test logic reviewed by hand; not executed.
- Penalty 197.26, accrued interest 1019.18, FD interest 7185.90 (7% quarterly, one year): checked independently.
- Schedule first row (interest 1000.00, principal 7884.88, closing 92115.12), RD maturity 12809.33, XIRR 20% for a one-year doubling: checked independently.
- FIFO example (sell 15 of 10@100 and 10@120 for 1950): gains 300 and 50, total 350: checked by hand.

## Not verified
- `gradle test` could not run: Gradle plugin and Maven repositories are unreachable from the build environment.
  Run `./gradlew test` on a machine with network access.

## Known issues
- None open in the calculation core. The code has not been compiled yet, so compile errors are possible.

## Next
- Run tests on a machine with network. Fix any failures.
- Run `gradle test` (all modules). Expect to fix small compile errors on first run.
- T-003 Room and SQLCipher (Android module; needs the Android SDK).
- Pure calculations are complete for the spec. Remaining work is Android-only: Room, screens, reminders, reports, backup.
