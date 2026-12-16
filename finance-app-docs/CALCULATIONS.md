# Calculations

All formulas are implemented in `app/calc/`, as pure functions, with unit tests containing hand-computed expected values. Rates are decimals (12% = 0.12). Intermediate precision: 10+ significant digits. Final display rounding: 2 decimals, `ROUND_HALF_EVEN`.

## 1. Cost basis and lots

- Unit cost of a buy = (quantity × price + fees + taxes) / quantity.
- Sell consumes lots by FIFO (default). For each lot consumed:
  - `cost_consumed = qty_taken × unit_cost`
  - `proceeds_share = (qty_taken / qty_sold) × net_sale_proceeds`, where `net_sale_proceeds = qty_sold × price − fees − taxes`.
  - `realized_gain = proceeds_share − cost_consumed`.
- Holding period is computed from `acquired_on` to `sold_on` in calendar days.

## 2. Unrealized gain

- `market_value = quantity × latest_price_on_or_before(as_of)`
- `unrealized_gain = market_value − total_cost_basis_of_remaining_lots`

## 3. Returns

- Absolute return = `(current_value + realized_gains_in_period − cost_in_period) / cost` (state the period in the report).
- **XIRR:** the rate `r` such that `Σ CF_i / (1 + r)^((d_i − d_0)/365) = 0`, where cash outflows (buys, fees) are negative and inflows (sales, dividends, current value at the as-of date) are positive. Solve with Newton-Raphson, fallback to bisection. If no solution exists, return "not computable" with reason.

## 4. Simple interest

- `interest = principal × annual_rate × days / 365`
- `days` = actual calendar days between dates (Actual/365).

## 5. Compound interest

- `A = P × (1 + r/n)^(n × t)`, where `n` is compounds per year (1, 2, 4, 12, 365), `t = days/365`.
- Interest = `A − P`.

## 6. EMI (reducing balance)

- Monthly rate `i = annual_rate / 12`.
- `EMI = P × i × (1+i)^N / ((1+i)^N − 1)`; if `i = 0`, `EMI = P / N`.
- Round EMI to 2 decimals. The final installment absorbs the rounding difference so the balance ends at exactly zero.

## 7. Amortization schedule

For each period:
- `interest_k = opening_balance_k × i`
- `principal_k = EMI − interest_k` (last period: `principal_k = opening_balance_k`)
- `closing_k = opening_balance_k − principal_k`
- All values rounded to 2 decimals at each row; carry rounding error to the last row.

## 8. Allocating a repayment

Default order: penalty → accrued interest → principal.
- Accrued interest is computed from the last settled date to the payment date using the loan's rate and Actual/365 (or the EMI schedule for EMI loans).
- Any excess beyond outstanding is rejected unless the overpayment flag is set.

## 9. Overdue

- `overdue_days = max(0, as_of − due_date)` for the earliest unpaid installment.
- Penalty (if the loan states one): `penalty = overdue_principal × penalty_rate × overdue_days / 365`, capped at the agreed cap.

## 10. Fixed deposit maturity

- Compounding per section 5 with `n` from the FD terms.
- Simple-interest FDs (uncommon): section 4.

## 10b. Recurring deposit (RD), monthly compounding

- Monthly installment `P`, annual rate `r`, tenure `n` months. Monthly rate `i = r / 12`.
- Convention (decision D-017): each installment is deposited at the start of its month and earns interest every month until maturity.
- Maturity value: `M = P × (1 + i) × ((1 + i)^n − 1) / i`; if `i = 0`, `M = P × n`.
- Expected interest = `M − n × P`.
- Round `M` to 2 decimals (`HALF_EVEN`). Interest is `M` minus total deposits, computed from the rounded `M`.
- Missed installment: the affected month's deposit is not added, and the tenure does not extend unless the owner records a grace extension. Recompute the maturity from the actual deposits: `M = Σ P_k × (1 + i)^(n − k + 1)`, where `k` is the month number of each deposit that was made and `n` is the scheduled tenure.
- Test cases: `P = 1000, r = 0.12, n = 12` gives `M = 12809.33` and interest `809.33`. `n = 1` gives `M = P × (1 + i)`. `r = 0` gives `M = P × n`.

## 11. Net worth

`net_worth(as_of) = Σ asset_values + Σ market_values + Σ cash_balances + Σ lent_principal_outstanding − Σ borrowed_principal_outstanding`

- `asset_values` includes chit funds at their latest manual valuation (never estimated automatically) and inventory items at their latest value (section 16 for gold and silver, manual value for land).
- Business value (section 33) counts in `asset_values`.
- Pledged items are still owned, so they stay in `asset_values`. The pledge principal is deducted as borrowed money, so the pledge is not counted twice.
- Lent and borrowed money count at outstanding principal only; accrued interest is shown separately on the lending register (decision D-018).

- Each component converted to base currency at FX rate on or before `as_of`; state the rate used.
- Missing valuation or price: flag, do not substitute zero.

## 12. Cash flow

- Inflow = sum of income and transfers-in to external accounts.
- Outflow = sum of expenses and transfers-out.
- Net = inflow − outflow. Savings rate = net / inflow (show "n/a" when inflow is zero).

## 13. Allocation

- Share of type T = `value_T / total_value`, rounded to 2 decimals in percent, shares sum to 100.00 after the largest-remainder adjustment.

## 14. Capital gains summary (informational)

- Group realized gains by financial year (April 1 to March 31) and holding period (short or long). Thresholds and rates are not hard-coded; they come from a `TaxRules` config table with an effective date. The report labels output as a summary only.

## 15. Chit fund

Terms: chit value `V`, total months `N`, monthly installment `S`, installments paid `k` (each `S`), prize `Z` received (0 if none), dividends received `D_total`.

- `total_paid = Σ paid installments`
- `remaining_due = Σ installments with status DUE or LATE` (waived excluded)
- `net_outlay = total_paid − D_total`
- Chit return: XIRR (section 3) on dated cash flows: installments as outflows on their paid dates; prize and dividends as inflows on their received dates; the latest manual valuation at the as-of date as a final inflow. If there are no inflows and no valuation, return "not computable".
- Prize and dividend amounts are entered as received; the app never estimates prize or dividend amounts.

Test cases: 10 paid installments of `S = 5000` with no prize gives `total_paid = 50000` and `net_outlay = 50000`. Adding a prize of `Z = 300000` at month 5 and a dividend of `D = 6000` at month 6 gives `net_outlay = 44000`, and the XIRR is computed on the dated flows.

### 15.1 Auction and lending analysis (per stage)

Ported from the chit investment analysis calculator. Code: `core-calc/.../AuctionCalc.kt`. Amounts are paise; rates are percent as typed.

Terms: chit value `C` = monthly × instalments, instalments `n`, interval `step` months, duration `D = n × step`, minimum bid `r` (percent a month), commission `c` (percent of `C`), borrowing rate `b` and reinvestment rate `g` for MIRR, lending rate `l` and lending reinvestment rate `q` (percent a year).

- Months for bid at stage `i` (1-based): `m_i = (n − i) × step` unless typed.
- Discount: `d = floor_1000( r·m·C·(1 − c) / (1 + r·m) )`, with `r = minBid / 100` per month. Rounded down to ₹1,000.
- Commission `= C × c`. Net received `N_i = C − d_i − commission`.
- Instalment per period `S_i = N_i / n` unless an override is typed.
- Payment model: `flat` means every period pays `S_i` (the winner's stage). `period` means period `j` pays `S_j`.
- Paid `= Σ_j pay_j`. Gain `= N_i − paid`.
- XIRR on the dated flows (outflows every `step` months from month 0, inflow `N_i` at month `(i−1)×step`). Solved by scanning −50% to +500% and bisecting. Returns "–" when there is more than one root.
- MIRR over `T = max(D/12, last flow time)` years: negative flows discounted at `b`, positive flows compounded at `g`.
- Lending: `L_i = D − (i−1)×step` months. Monthly interest `I = N_i × l / 12`. Reinvested interest `FV = I × ((1+q/12)^L − 1) / (q/12)`. Maturity `= N_i + FV`. Lending gain `= maturity − paid`. Stages with `L ≤ 0` have no lending.
- Lending XIRR and MIRR use the same flows, with the maturity as the final inflow at month `D`.

Check values (default inputs, ₹10,00,000, 10 instalments, every 4 months, 1% a month, period model): discounts ₹2,59,000 down to ₹0 at stage 10; stage 1 maturity ₹12,84,372; stage 1 MIRR 7.45%; stage 1 XIRR 9.81%; stages 4–6 XIRR "–". Verified by `AuctionCalcTest`.

## 16. Gold and silver market value

- Pure metal grams = `weight_g × fineness / 1000`.
- Market value = `pure_grams × ratePerGramPure`, where `ratePerGramPure` is the latest `MetalRate` on or before the as-of date for that metal.
- Making charges, hallmark premiums, and dealer margins are excluded from market value; they stay in acquisition cost.
- Quantity: multiply the item's per-piece value by `quantity`, with weight entered per piece.
- Test case: a 10.000 g gold item at 916 fineness with a 24K rate of ₹7,000 per gram. Pure grams = 9.160. Value = 9.160 × 7000 = ₹64,120.00.
- Test case: 2 silver coins of 10 g each at 999 fineness, rate ₹90 per gram. Pure grams = 2 × 10 × 0.999 = 19.980. Value = 19.980 × 90 = ₹1,798.20.
- Missing rate on or before the as-of date: value is "unknown", never zero.

## 17. Inventory sale and realised gain

- Net proceeds = `salePrice − saleCost`.
- Realised gain = `netProceeds − acquisitionCost`, where acquisition cost includes making charges.
- Sold items keep the sale record; the gain is shown in the inventory and capital gains reports (section 14).

## 18. Pledge interest and redemption

- Interest accrues as simple interest (section 4) on outstanding principal from the last payment date to the as-of date, using `annualRate` and Actual/365.
- Accrued interest = `outstandingPrincipal × annualRate × days / 365`, computed from the last settled date.
- Redemption amount = `outstandingPrincipal + accruedInterest + penalty`, rounded to 2 decimals. Penalty follows section 9 if the pledge states one.
- Payment allocation follows section 8 (penalty, then interest, then principal).
- Redemption is allowed only when the redemption amount is zero after the payment.
- Monthly equivalent (display only): `annualRate / 12`.

## 19. Loan-to-value and shortfall

- LTV = `outstandingPrincipal / marketValueOfPledgedItems`, as a percentage with 2 decimals, at the as-of date.
- If the market value is unknown for any pledged item, LTV is "unknown", never a number.
- Auction shortfall (after an auction): `shortfall = redemptionAmountAtAuctionDate − auctionProceeds` (positive means the owner owes more; negative is a surplus to be returned, if the lender does so; the app shows the number only).

## 20. Bank savings interest

- Simple interest for the period from the last credit to the credit date: `interest = balance × rate × days / 365` (section 4).
- Interest is credited at the bank's frequency; the owner types the amount credited, and the app checks it against this estimate, showing the difference.
- Test case: balance ₹1,00,000 at 3.5% for 91 days gives `100000 × 0.035 × 91 / 365 = ₹872.60`.

## 21. Credit card

- Outstanding = `Σ charges − Σ refunds − Σ payments`, on the card account.
- Available limit = `creditLimit − outstanding`.
- Utilisation = `outstanding / creditLimit`, shown as a percentage to 2 decimals; exact value kept, not capped.
- Late interest (estimate) on unpaid amount after the due date: `unpaid × annualRate × daysLate / 365`, rounded to 2 decimals; labelled as an estimate until the bank's figure is typed in.
- Statement payment status: PAID if paid ≥ total due; PARTIAL if 0 < paid < total due; OVERDUE if not paid in full after the due date; otherwise DUE or OPEN.
- Test cases: limit ₹1,00,000, charges ₹30,000, refunds ₹2,000, payments ₹10,000: outstanding ₹18,000, available limit ₹82,000, utilisation 18.00%. Unpaid ₹5,000 for 20 days at 36%: late interest ₹98.63.

## 22. PPF interest estimate (informational)

- For each month, minimum balance is the lowest balance from the 5th to the end of that month (contributions after the 5th earn nothing that month).
- Monthly interest = `minimumBalance × rate / 12`.
- Financial-year interest estimate = sum of the monthly interest values, rounded to 2 decimals.
- The bank's credited interest overrides this estimate; the app shows the difference.
- Test case: a ₹1,00,000 balance from the start of the year at 7.1% gives 12 months of `100000 × 0.071 / 12 = ₹591.67` per month, total ₹7,100.00.

## 23. PF balance

- `balance = Σ employeeContributions + Σ employerContributions + Σ interestCredited − Σ withdrawals`.
- Balance is derived from rows only; no manual balance is stored.

## 24. Trading charges and realised P&L

- `feesMinor = BROKERAGE + EXCHANGE + SEBI + OTHER`; `taxesMinor = STT + GST + STAMP_DUTY`.
- Realised P&L for delivery and intraday trades follows section 1, with fees and taxes included.
- Futures and options: realised P&L is the settlement amount entered by the owner, minus charges. No lot matching in v1.
- Test case: buy 10 shares at ₹100 with brokerage ₹20 and GST ₹3.60, sell 10 at ₹120 with brokerage ₹20, STT ₹24, GST ₹7.20. Unit cost = (1000 + 23.60) / 10 = ₹102.36. Net proceeds = 1200 − 51.20 = ₹1148.80. Realised gain = 1148.80 − 1023.60 = ₹125.20.

## 25. Net worth additions

- `asset_values` includes PF balances (section 23) and the bank balances, cash, and trading cash in `cash_balances`.
- Credit card outstanding is a liability: it is deducted in `borrowed` alongside borrowed loans.

## 26. Real estate net worth

- Value = latest manual `InventoryValuation` on or before the as-of date. No appreciation or market estimate is computed.
- Unrealised gain = `value − acquisitionCost` (section 2 analog; acquisition cost includes stamp duty and registration charges entered by the owner).
- Net worth includes the value; a linked home loan's outstanding principal is deducted as borrowed money (section 11).
- Property loan-to-value (informational) = `outstandingPrincipal / value`, same rule as section 19: unknown if no valuation.
- Test case: a flat bought for ₹50,00,000 with ₹2,00,000 of stamp duty and registration (cost ₹52,00,000), valued at ₹65,00,000 with a home loan of ₹30,00,000 outstanding. Unrealised gain = ₹13,00,000. Property LTV = 30,00,000 / 65,00,000 = 46.15%.

## 27. Obligation dates and reminders

- Next occurrence for `MONTHLY`, `QUARTERLY` (every 3 months), `HALF_YEARLY` (every 6 months), `YEARLY` (every 12 months) is the anchor day in the target month, clamped to that month's last day. The anchor is always the original day, so a clamp does not move later dues.
- Days to due = `dueDate − asOf`. Overdue days = `max(0, asOf − dueDate)`.
- Reminder date = `dueDate − leadDays`; a second reminder on `dueDate` if still pending; daily reminders while overdue.
- Test cases: anchor 31 Jan, monthly: 31 Jan, 28 Feb (2027), 31 Mar, 30 Apr. Anchor 15 Mar, yearly: 15 Mar 2027, 15 Mar 2028.

## 28. Obligation totals

- Pending in the next N days = `Σ amount` for occurrences with `dueDate` between `asOf` and `asOf + N` and status `PENDING`.
- Paid in a financial year, by category = `Σ amountMinor` of `PAID` occurrences with `paidOn` in the FY.

## 29. Business transfer totals

- Transferred in period = `Σ amount` of business transfers dated in the period with `reversedById` empty.
- Financial-year totals use the fiscal-year start in Settings (April 1 by default).
- Per business: the same sum filtered by `businessId`.
- Test case: transfers of ₹50,000 (January) and ₹25,000 (March) and ₹10,000 (March, later reversed), all in the same FY. Total for the FY = 50,000 + 25,000 = ₹75,000, because the reversed ₹10,000 is excluded.

## 33. Business value in net worth

- `businessValue(asOf) = latest BusinessValuation.valueMinor with asOf ≤ asOfDate, if one exists`; otherwise `businessValue(asOf) = Σ BusinessTransfer amounts dated ≤ asOf, not reversed` (cost basis).
- A business valuation supersedes the cost value from its date forward; before its date, the cost value applies.
- Transfers reduce the personal cash balance and raise business cost value by the same amount, so the day a transfer is made, net worth does not change.
- Test case: personal cash ₹1,00,000. Transfer ₹50,000 to the business: personal cash ₹50,000, business at cost ₹50,000, net worth ₹1,00,000 (unchanged). Owner later enters a business valuation of ₹65,000: net worth = 50,000 + 65,000 = ₹1,15,000.
- Missing valuation and no transfers: business value is zero (cost basis is known, so zero is correct here, unlike unknown market values).

## 34. Comprehensive income for an item

Definitions for a period `[start, end]`:
- `V_start` = item value at `start` (0 if acquired in the period).
- `V_end` = item value at `end` (0 if sold on or before `end`).
- `A` = additions in the period (acquisition cost plus capital improvements).
- `P` = sale proceeds in the period (0 if not sold).
- `netIncome` = income in the period − expenses in the period (includes linked obligations paid).

Comprehensive income: `CI = (V_end − V_start − A) + P + netIncome`.

- Unrealised value change is included in CI by default (decision D-037). Showing CI without it is an option on the report, computed as `CI − (V_end − V_start − A)`.

- Value change: `V_end − V_start − A` (for a sale, `V_end` is 0, so the value change is removed at the sale).
- Lifetime: `V_start = 0`, `A = acquisition cost`, `V_end = current value or 0`, `P` = sale proceeds, `netIncome` = all income less expenses.
- Test case, gold: 10 g of 916 gold, cost ₹60,000, rate ₹7,000 per gram pure. `V_end = 9.160 × 7000 = ₹64,120`. Lifetime `CI = 64,120 − 60,000 = ₹4,120`.
- Test case, silver: 2 coins of 10 g at 999, cost ₹1,500, rate ₹90 per gram pure. `V_end = 19.980 × 90 = ₹1,798.20`. `CI = ₹298.20`.
- Test case, real estate (unsold): flat cost ₹52,00,000 (including stamp duty), latest value ₹65,00,000, rent ₹3,00,000 in the year, property tax and maintenance ₹40,000. `netIncome = 2,60,000`. `CI = 65,00,000 − 52,00,000 + 2,60,000 = ₹15,60,000`.
- Test case, real estate (sold): same flat sold for ₹70,00,000 after rent and expenses above. `V_end = 0`, `P = 70,00,000`. `CI = 0 − 0 − 52,00,000 + 70,00,000 + 2,60,000 = ₹20,60,000`.

## 35. Item XIRR

- Cash flows: purchase and additions (negative, on their dates); income (positive); expenses (negative); sale proceeds (positive); latest value at the as-of date (positive, unsold items only).
- Solve with section 3 XIRR. "Not computable" if there are no inflows and no latest value.

## 36. Net worth consistency for items

- Item value is counted once, in `asset_values`, at `V_end`.
- Rent, other income, and expenses are counted only in cash and expense postings; they are never added to the item's value.
- Sale: asset value decreases by `V_sale` and cash increases by `P`. The change in net worth from the sale is `P − V_sale`, which equals the realised gain over the last valuation.
- Check: for any period, the change in net worth from an item = value change + cash income − cash expenses − additions (cash) + proceeds (cash) − value removed at sale. Any other difference is reported as a double count.

## 37. Valuation staleness (quarterly update)

- Update interval `m` months (Settings, default 3, i.e., quarterly).
- Cutoff = `asOf` minus `m` calendar months (same day, clamped to month end).
- An item is stale when its latest valuation, metal rate, instrument price, or business valuation is dated before the cutoff.
- Reminder: one VALUATION_STALE per item per calendar quarter while stale.
- Test case: `asOf = 2026-12-01`, `m = 3`, cutoff = 2026-09-01. A rate dated 2026-09-01 is not stale; a rate dated 2026-08-31 is stale.
- Test case: `asOf = 2027-02-28`, `m = 3`, cutoff = 2026-11-28. A valuation dated 2026-11-27 is stale; one dated 2026-11-28 is not.

## Test requirements

- Each formula has at least three test cases: normal, edge (zero rate, zero days, full repayment), and error (negative inputs rejected).
- Schedules must end with closing balance exactly `0.00`.
- Property tests: splitting a payment across lines preserves the total; reversing a journal restores all balances to their pre-journal values.
