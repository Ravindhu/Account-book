# Personal Finance & Asset Manager (Android)

An offline Android app for one owner to track:

- **Accounts and cash flow**: bank accounts (with savings interest), credit cards (with statements, limits, and dues), cash, wallets, and other accounts; income, expenses, transfers, splits, recurring entries.
- **Business transfers**: record money you move from your personal accounts to a business, with date, purpose, and totals by month and financial year. The business counts in net worth at cost until you enter its value.
- **Retirement and trading**: EPF, PPF, and VPF balances with contributions and interest; trading accounts with trades, charges, and realised profit.
- **Categories and budgets**: a built-in Indian-context category set, custom categories, monthly budgets.
- **Assets**: property, vehicles, fixed and recurring deposits, chit funds, insurance, and other holdings, with dated manual valuations.
- **Inventory and real estate**: gold, silver, land, houses, and flats with weight, purity, area, location, photos, valuations, and net worth.
- **Obligations and due dates**: property tax, society maintenance, insurance premiums, road tax, utility bills, and other recurring dues, with reminders.
- **Pledges**: gold, silver, or land pledged against a loan, with interest, payments, renewal, redemption, and loan-to-value.
- **Investments**: stocks, mutual funds, ETFs, bonds, with lots, cost basis, returns, and allocation. Prices are typed in manually.
- **Borrowers and lending**: people and institutions you lent to or borrowed from, with schedules, repayments, overdue tracking, and reminders.
- **Bills and documents**: photograph or pick images of bills, invoices, and IOUs and attach them to any record.
- **Reports**: net worth, cash flow, budget vs actual, investments, lending register, asset register; export to CSV and PDF.

All data stays on the phone. Backups are encrypted files you save where you choose.

## Status

Planning revised for Android, manual entry only. Implementation starts at `TASKS.md` task T-001.

## Documentation map

| File | Purpose |
|---|---|
| `CLAUDE.md` | Rules and working method for the agent. Read first. |
| `ARCHITECTURE.md` | Android stack, modules, packages, storage, and security. |
| `DATA_MODEL.md` | Room entities, fields, and ledger invariants. |
| `FEATURES.md` | Feature requirements and acceptance criteria. |
| `CALCULATIONS.md` | Exact formulas for returns, interest, EMI, net worth, overdue status. |
| `TASKS.md` | Ordered build plan with IDs and acceptance criteria. |
| `DECISIONS.md` | Log of assumptions and choices. |

## Build and run (available after T-001)

```bash
./gradlew assembleDebug          # build debug APK
./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug detekt       # static checks
./gradlew installDebug           # install on a connected phone
```

Release signing uses a keystore file that is never committed. See `ARCHITECTURE.md`, section "Release signing".

## Conventions

- Default currency INR; every amount carries its currency.
- Date display `DD-MM-YYYY`; storage ISO 8601.
- Fiscal year April 1 to March 31 (configurable).
- Indian digit grouping (lakh/crore) by default.
