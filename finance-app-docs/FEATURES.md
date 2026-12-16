# Features

Each feature lists requirements (R) and acceptance criteria (AC). A feature is complete only when every AC is met and covered by tests.

## UI overview (original design)

Screens follow standard finance-app patterns. Visual style (colours, icons, typography, illustrations) is original and is defined in T-004.

Bottom navigation with five tabs:

1. **Home** — net worth summary, this month's cash flow, budget bars, upcoming reminders, recent transactions.
2. **Accounts** — list of accounts with balances, grouped by type; tap for account detail with transactions.
3. **Add (+)** — floating button opening the transaction form (expense, income, transfer, loan, investment trade, asset valuation). Has a category picker, amount keypad, date, notes, and attachment button.
4. **Reports** — list of reports; each opens with filters (period, account, category) and export actions.
5. **More** — assets, investments, borrowers and loans, budgets, categories, reminders, backup, settings, audit log.

Common patterns:

- Search and filter on every list.
- Swipe actions for archive and attach; long-press for multi-select on transactions.
- Empty states with one clear action.
- Confirmation dialog for archive, reversal, and restore.
- All forms validate inline and keep typed values if the app is backgrounded.

## F1. Accounts

- R1.1 Create, edit, reorder, archive accounts of the types in `DATA_MODEL.md` (bank, cash, wallet, card, prepaid, demat cash, foreign currency, other).
- R1.2 Show balance per account, net of postings, and balance as of any date.
- R1.3 Account detail shows transactions, monthly totals, and attachments.
- R1.4 Archived accounts are hidden by default and can be shown with a filter.
- AC: balance equals the sum of postings; archived accounts reject new postings; reordering persists after restart.

## F2. Categories

- R2.1 Built-in categories seeded on first run; owner can rename, add, nest, archive, and set icon and colour from a fixed palette.
- R2.2 Category picker shows recent categories first.
- AC: a category with postings cannot be deleted; archiving keeps history visible.

## F3. Transactions

- R3.1 Record income, expense, and transfer between accounts.
- R3.2 Split a transaction into parts with separate categories; parts must sum to the total.
- R3.3 Recurring rules (weekly, monthly, yearly) create occurrences only after the owner confirms them on the Home screen or a Recurring list.
- R3.4 Edit is allowed only as a correction: the app creates a reversal and a new transaction, linked in the audit log.
- R3.5 Attach up to 10 images to a transaction (bill, invoice, receipt) through the camera or photo picker.
- R3.6 Search by description, amount range, category, account, and date range.
- AC: transfers net to zero across accounts; splits sum to total; recurring occurrences unique per date; attachments survive app restart and backup restore.

## F4. Budgets

- R4.1 Monthly budget per category and currency.
- R4.2 Show spent, remaining, and percentage used; warn at 80% and 100%.
- AC: spent equals the sum of expense postings in that category and month, including splits; warnings trigger once per threshold per month.

## F5. Assets

- R5.1 Create assets of the types listed in `DATA_MODEL.md` with acquisition date, cost, and type-specific details.
- R5.2 Add dated valuations manually; valuations can be attached as documents (photo of valuation report, insurance schedule).
- R5.3 Show current value (latest valuation on or before a date), unrealised gain/loss versus cost, and value history.
- R5.4 Fixed deposits and recurring deposits show maturity value and expected interest (see F9).
- AC: no valuation means "value unknown", never zero; current value uses only valuations on or before the chosen date.

## F6. Investments

- R6.1 Create instruments (equity, mutual fund, ETF, bond, gold ETF, other) and holdings linked to an account.
- R6.2 Record buy and sell trades with quantity (up to 6 decimals), price, fees, and taxes.
- R6.3 Maintain lots and compute realised and unrealised gains per `CALCULATIONS.md`.
- R6.4 Enter prices manually with date and source note; show "price stale" when the latest price is older than the threshold in Settings.
- R6.5 Dashboard: holdings, allocation by type and by currency, XIRR, absolute return.
- AC: partial lot sales reduce remaining quantity correctly; XIRR matches reference values within 0.01%; sells cannot exceed open quantity.

## F7. Borrowers

- R7.1 Create borrowers (person, institution, other) with name, phone (optional), address, notes.
- R7.2 Borrower detail shows all loans in both directions, total outstanding, and attachments.
- R7.3 Tap to call or message the borrower (uses the device's dialler or messaging app; no contact import).
- AC: outstanding totals on the borrower match the sum of its loans; phone is masked in lists.

## F8. Lending and borrowing

- R8.1 Create a loan with direction, borrower, principal, interest type, rate, start date, term or due date, and optional penalty rules.
- R8.2 Generate a repayment schedule for EMI, simple, and compound interest.
- R8.3 Record repayments; allocate to penalty, then interest, then principal unless the loan states otherwise.
- R8.4 Show outstanding principal, accrued interest as of a date, next due date, and overdue days.
- R8.5 Reminders for upcoming and overdue installments (F12).
- R8.6 Status transitions (active, closed, written off, defaulted) require a reason.
- R8.7 Attach an IOU or promissory note photo to the loan.
- AC: schedule's final balance is zero within ₹0.01; overdue days from due date to as-of date; closing requires zero outstanding unless written off.

## F9. Fixed and recurring deposits

- R9.1 Record a fixed deposit with principal, rate, compounding frequency, start date, and maturity date.
- R9.2 Record a recurring deposit as an asset with monthly installment, annual rate, start date, and tenure in months. Compounding is monthly (decision D-017).
- R9.3 Record each RD installment as paid or due; the RD's maturity value is shown from the formula in `CALCULATIONS.md` section 10b.
- R9.4 Show maturity value and expected interest for FDs and RDs.
- AC: FD maturity matches the formula for each compounding frequency; RD maturity matches the formula in section 10b for 1, 12, 24, and 60-month tenures, including a missed-installment case.

## F10. Net worth and dashboard

- R10.1 Net worth = asset values (including chit funds at their latest valuation, inventory, PF, and business value from F24) + holding market values + cash balances + lent principal outstanding − borrowed principal outstanding, in base currency. Lent money counts at principal only; accrued interest is not added (decision D-018).
- R10.2 Trend chart over months, computed from postings and valuations.
- R10.3 Stale items (old valuations, old prices) are listed on the dashboard with their dates.
- AC: net worth at any date is reproducible; missing values are flagged, never zero-filled.

## F11. Reports and export

- R11.1 Reports: cash flow (month, fiscal year), net worth statement, budget vs actual, category breakdown, investment performance, lending register, asset register, capital gains summary (labelled as a summary, not tax advice).
- R11.2 Every report shows as-of date, base currency, and a stale-data banner when relevant.
- R11.3 Export CSV for any report and PDF for any report.
- AC: exported totals equal on-screen totals (automated test); a report with stale data shows the banner.

## F12. Reminders

- R12.1 Notifications for recurring occurrences due, EMI due, loan overdue, FD or RD maturity, stale prices, stale valuations.
- R12.2 Lead days configurable per kind in Settings.
- R12.3 Each reminder shows once per due date and can be dismissed or marked done.
- R12.4 Obligations (F23), card statements (F20), PF maturity (F21), chit installments (F15), pledges (F18), and RD installments (F9) all use this reminder engine.
- R12.5 Valuation update reminder: when the latest valuation, metal rate, instrument price, or business valuation is older than the update interval (default three months, quarterly), the item shows a "stale" badge and a VALUATION_STALE reminder is raised once per item per quarter.
- R12.6 The dashboard lists every stale item, grouped by kind, with its last update date.
- AC: no duplicate notifications for the same reminder key; reminders survive device reboot.

## F13. Backup, restore, and data export

- R13.1 Create an encrypted backup (database and attachments) to a location the owner picks.
- R13.2 Restore from an encrypted backup into an empty or existing database after a confirmation step that shows what will be replaced.
- R13.3 Full CSV export of all tables.
- AC: restore reproduces all balances and attachments; wrong password fails cleanly without changing data.

## F14. Security and settings

- R14.1 App lock with biometric or PIN; auto-lock after configurable idle time.
- R14.2 Settings: base currency, fiscal year start, time zone, lot method, reminder lead days, valuation update interval in months (default 3, quarterly), auto-lock minutes, locale grouping, screen capture block.
- R14.3 Audit log viewable in-app, with filters.
- AC: sensitive screens are unreadable in the recents preview when screen capture block is on; every create, update, archive, reversal, attach, detach, backup, and restore writes an audit event.

## F15. Chit funds (asset type)

A chit fund is an asset, so it has every asset feature (F5): typed details, valuations, document attachments, value history, archive, and net worth inclusion. It also has the chit-specific features below.

- R15.1 Create a chit with group name, organiser, chit value, total months, monthly installment, ticket number, start date, commission percentage, and dividend policy note.
- R15.2 Generate the installment schedule (one row per month) from the terms.
- R15.3 Mark an installment as paid, late, or waived; paying creates a ledger transaction.
- R15.4 Record payouts: prize money received and dividends received, each with month and date.
- R15.5 Show totals: installments paid, installments remaining, prize received, dividends received, and net outlay (paid minus dividends).
- R15.6 Show chit return as XIRR using installment outflows, payout inflows, and the latest valuation (`CALCULATIONS.md` section 15).
- R15.7 Reminders for installments due and late installments (F12).
- R15.8 The net worth value of a chit comes only from a dated valuation the owner enters; it is never estimated automatically.
- R15.9 Auction analysis per stage: discount from the minimum bid (or typed), net received, instalment, total paid, gain, XIRR and MIRR (`CALCULATIONS.md` section 15.1). Tap a stage to type its discount, press Finish to lock it, and the other stages recalculate. Months for bid and labels follow the instalment schedule unless typed.
- R15.10 Lending overlay per stage: lend the net received at the chit's lending rate, reinvest the interest, and show maturity, gain with lending, XIRR and MIRR.
- R15.11 Chit terms: minimum bid, foreman commission, payment model, MIRR borrowing and reinvestment rates, lending rate and reinvestment rate. Edited in "Edit chit details".
- R15.12 Home shows the best chit stage by MIRR. The chit list shows each chit's best stage.
- AC: total paid equals the sum of paid installments; remaining equals the sum of unpaid, non-waived installments; schedule ends at the last month; a late or waived installment is excluded from remaining correctly; chit return is "not computable" when there are no inflows and no valuation.

## F16. Premium entitlements

Premium features are gated by an entitlements layer (T-072). The owner's build has premium unlocked.

- R16.1 Premium-only features: more accounts (beyond the free limit), custom categories (beyond the built-in set), bill image upload, more borrowers (beyond the free limit), more assets (beyond the free limit).
- R16.2 Free limits (defaults, configurable in code): 3 accounts, 3 borrowers, 3 assets, built-in categories only, no bill images.
- R16.3 Chit funds, FDs, RDs, lending, investments, inventory, pledges, bank accounts, credit cards, PF accounts, trading accounts, reports, backup, and export are not premium-gated.
- AC: each premium feature is blocked with a clear message when entitlement is off and works when on; existing data is never hidden or deleted when entitlement changes.

## F17. Inventory (gold, silver, land)

- R17.1 Add gold, silver, and land items. Gold and silver items have weight (in grams, up to 3 decimals), fineness (22K, 24K, 916, 999, or any entered value), quantity, making charges, storage location, and an optional hallmark ID.
- R17.2 Land items have area (in sqft, acre, cent, ground, or sqm, all stored in sqm), survey number, village, district, state, registration number, and document reference.
- R17.10 Real estate items (houses and flats) have plot or land share area, built-up area, carpet area, address, ownership type (sole, joint, family), registration date and number, property tax number, and document reference.
- R17.11 Real estate net worth: each house and flat counts at its latest manual valuation, with its cost basis and unrealised gain or loss. A home loan linked to the property (`collateralItemId`) shows loan-to-value and outstanding principal on the property page.
- R17.3 Add photos and documents to any item (bills, purchase receipts, title deeds, hallmark certificates) using the attachment pipeline.
- R17.4 Enter metal rates manually, per gram of pure metal (24K gold or 999 silver), with a date and source note.
- R17.5 Show market value of gold and silver items at the latest metal rate, using the formula in `CALCULATIONS.md` section 16. Show land at its latest manual valuation.
- R17.6 Record a manual valuation for any item; it replaces the automatic value only when the owner chooses.
- R17.7 Record a sale: sale price, date, sale costs, and the resulting realised gain or loss against acquisition cost (section 17).
- R17.8 Inventory summary: total pure gold and silver grams, total market value, total pledged value, unpledged value, and land area.
- R17.9 Search and filter by kind, location, status, and value.
- AC: a gold item of 10.000 g at 916 fineness and a pure-gold rate of ₹7,000 per gram values at ₹64,120 (section 16 test case); land never shows an automatic value; sold items keep their sale record; an item with an active pledge cannot be sold.

## F18. Pledges

- R18.1 Create a pledge: choose one or more available inventory items, the lender (borrower entity), principal, pledge date, annual interest rate, due date, and optional penalty.
- R18.2 Show the pledge's loan-to-value: principal divided by the market value of the pledged items at the as-of date. Warn when it exceeds the threshold in Settings (default 75%, decision D-023).
- R18.3 Record interest and principal payments. Allocation order is penalty, then interest, then principal, unless the pledge terms say otherwise. Interest accrues by Actual/365 (`CALCULATIONS.md` section 4), using the pledge's annual rate.
- R18.4 Show outstanding principal, accrued interest as of a date, redemption amount (principal plus accrued interest minus payments), next due date, and overdue days.
- R18.5 Redeem: when the redemption amount is paid in full, release all pledged items to `AVAILABLE` and mark the pledge `REDEEMED`.
- R18.6 Renew: close the current pledge with status `RENEWED`, create a new pledge that carries the same items, and link the two. The renewal records any amount paid at renewal.
- R18.7 Auction or default: mark the pledge `AUCTIONED` or `DEFAULTED` with a reason. For an auction, record the auction date and proceeds; the difference from the outstanding amount is shown as a shortfall or surplus.
- R18.8 Reminders: pledge due, pledge overdue, and auction risk after a configurable number of overdue days (default 90, placeholder; see open questions in `DECISIONS.md`).
- R18.9 Pledge register report and pledge detail, each showing items, lender, payments, and loan-to-value history.
- AC: an item cannot be in two active pledges; redemption releases items only when outstanding principal and accrued interest are zero; renewal creates exactly one new pledge and links it; LTV uses the as-of market value; the pledge's payments sum correctly across interest and principal.

## F19. Bank accounts

- R19.1 Create bank accounts with account number, IFSC, branch, account type (savings or current), and declared interest rate and credit frequency.
- R19.4 The account number is stored encrypted. Lists show only the last four digits (for example XXXX1234). The full number is shown only after app unlock, with a copy button.
- R19.5 Every bank account appears in the accounts list. Tapping one opens its own detail, with its entries, balance, and interest, and no entries from other accounts.
- R19.2 Record interest credited as income in "Interest received", linked to the account.
- R19.3 Show balance and interest earned in a financial year.
- AC: balance equals the sum of postings; interest totals per FY match the sum of credited interest; the full account number never appears in lists, logs, or exports unless the owner chooses to export it; each account's detail shows only its own entries.

## F20. Credit cards

- R20.1 Create a credit card account with limit, billing day, due-day offset, declared rate on unpaid balance, annual fee, network, and last four digits.
- R20.2 Charges and refunds are postings on the card account.
- R20.3 Record a monthly statement: statement date, period, total due and minimum due as typed from the bank's statement, due date.
- R20.4 Record payments and link them to a statement; a statement is PAID when paid equals total due, PARTIAL when some is paid, and OVERDUE after the due date if not fully paid.
- R20.5 Show outstanding balance, available limit, utilisation percentage, and days to next due date.
- R20.6 When a statement is paid late, show late interest on the unpaid amount using `CALCULATIONS.md` section 21, labelled as an estimate until the bank's figure is typed in.
- R20.7 Reminders for statement due dates (F12).
- AC: outstanding equals charges minus refunds minus payments; available limit equals limit minus outstanding; utilisation is capped at 100% in display with the exact number available; a payment split across two statements matches the typed amounts.

## F21. PF accounts (EPF, PPF, VPF)

- R21.1 Create a PF account with kind, institution name, opening date, and maturity date (PPF).
- R21.2 Record contributions with employee and employer amounts (EPF and VPF), or a single amount (PPF), tagged to a financial year.
- R21.3 Record interest credited per financial year, using the declared rate.
- R21.4 Record withdrawals with reason.
- R21.5 Show balance (derived), contributions and interest per financial year, and PPF maturity date.
- R21.6 Optional PPF interest estimate from minimum monthly balances (`CALCULATIONS.md` section 22), labelled as an estimate.
- R21.7 Reminders for PPF maturity (F12).
- AC: balance equals opening contributions plus interest credited minus withdrawals; FY totals match records; PPF estimate matches the section 22 test case.

## F22. Trading accounts

- R22.1 Create a trading account with broker name, masked client ID, and the linked trading cash account.
- R22.2 Record trades with trade kind (delivery, intraday, future, option) and charges (brokerage, STT, exchange, GST, stamp duty, SEBI, other), each as a separate row.
- R22.3 Lots and FIFO apply to delivery and intraday trades (F4). Futures and options record the realised P&L entered at settlement.
- R22.4 Show trading cash balance, total charges, realised P&L by financial year, and unrealised P&L on open holdings.
- R22.5 Record cash deposits to and withdrawals from the trading cash account as transfers.
- AC: fees and taxes on each trade equal the sums of their charge rows; realised P&L matches section 1 for delivery trades with charges; the trading cash balance equals the sum of its postings.

## F23. Obligations and due dates

- R23.1 Create an obligation with title, category (property tax, society maintenance, insurance premium, road tax, vehicle insurance, utility, subscription, other), amount, due date, recurrence, and optional link to an inventory item, asset, account, or loan.
- R23.2 Recurring obligations keep the anchor day of the month (or the original date); a month without that day uses the last day of that month.
- R23.3 Mark an occurrence paid: enter the amount and date paid; the app creates a ledger transaction in the category and creates the next occurrence.
- R23.4 Skip an occurrence with a reason; no transaction is created; the next occurrence is created.
- R23.5 Show all pending occurrences in the next 30, 60, and 90 days, and all overdue occurrences.
- R23.6 Show the property obligations (property tax, maintenance, insurance) on each real estate item's page with a yearly total.
- R23.7 Reminders fire `leadDays` before the due date and again on the due date if still pending; overdue occurrences are reminded daily until paid or skipped.
- R23.8 Yearly obligations report: total paid by category per financial year.
- AC: a monthly obligation anchored on the 31st goes to 28 February (non-leap year) and back to the 31st in March; paying an occurrence creates exactly one transaction; skipping creates none; reminders fire once per due date and once per overdue day.

## F24. Business transfers

- R24.1 Create a business by name (for example, your service business) with optional notes.
- R24.2 Record a transfer: date, business, amount, source personal account, optional purpose. The personal account is debited and the business is credited in the ledger.
- R24.3 List transfers, filter by business, month, and financial year, and search by purpose.
- R24.4 Show totals: transferred in the month, in the financial year, and to date, per business and overall. Reversed transfers are excluded.
- R24.5 Reverse a transfer with a reason; the reversal posts the opposite entry and keeps the original visible.
- R24.6 The business counts as an asset in net worth. Its value is the latest business valuation on or before the as-of date; with no valuation, it is the net transfers in at cost.
- R24.7 Enter a business valuation with date, value, and source note (for example, an owner's estimate or a figure from the business's own balance sheet).
- AC: a transfer posts exactly one ledger transaction with matching debit and credit; reversed transfers do not count in totals; totals equal the sum of the listed transfers in the same period; a transfer does not change net worth on the day it is made (cash goes down, business value goes up); a business valuation replaces the cost value from its date onwards.

## F25. Comprehensive income for gold, silver, and real estate

- R25.1 Record income for an item: rent for a house or flat, or other income. Each entry credits an account and records the item it came from.
- R25.2 Record one-off expenses for an item (repair, property tax, maintenance, insurance, other). Recurring dues linked to the item (F23) count as expenses too.
- R25.3 Record sales (F17) with sale price, date, and costs.
- R25.4 Show, per item: acquisition cost, additions, latest value, unrealised gain or loss, income, expenses, net income, realised gain on sale, and comprehensive income.
- R25.5 Show comprehensive income for a period (financial year or custom dates), and for the item's lifetime. Unrealised value changes are included (decision D-037).
- R25.6 Show annualised return per item using XIRR on dated cash flows (purchase, additions, income, expenses, sale proceeds, latest value).
- R25.7 Net worth check: each item's value is counted once (at its latest valuation or at metal value), income and sale proceeds are counted in cash only, and the check reports any double count as an error.
- AC: comprehensive income = (value at end − value at start − additions) + sale proceeds + net income; test cases in `CALCULATIONS.md` section 34 pass; income is never added to an item's value; net worth change from a sale equals proceeds minus the carrying value.

## Non-functional requirements

- NFR1 Money math passes property tests (no rounding drift across splits, schedules, and reversals).
- NFR2 Home screen first meaningful paint under 1.5 s on a mid-range device with 10,000 postings (benchmark test).
- NFR3 Fully offline. No `INTERNET` permission in the manifest.
- NFR4 Accessibility: TalkBack labels on all interactive elements, minimum touch target 48 dp, text scales to 200%.
- NFR5 Indian digit grouping (lakh/crore) by default; international option in Settings.
- NFR6 Minimum Android 8.0 (API 26).
