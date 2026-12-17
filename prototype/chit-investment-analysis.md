# Chit and lending analysis (HTML calculator)

Single-file calculator for a chit fund auction plan. Open `chit-investment-analysis.html` in a browser.

## Tabs
- **Chit**: chit terms, the auction stages (months for bid, discount, instalment override, Finish), then the analysis: summary, future instalment schedule, and returns by stage (net received, total paid, total gain, MIRR).
- **Lending**: the lending terms, and per stage the lending maturity, gain with lending, XIRR and MIRR.

## How the numbers are worked out
- **Discount** = minimum bid per month × months left × chit value ÷ (1 + minimum bid × months), after commission, rounded down to ₹1,000. A typed discount overrides it.
- **Net received** = chit value − discount − commission.
- **Instalment** = net received ÷ instalments, unless an override is typed for that stage.
- **Payment model**: `period` means each period pays its own instalment. `flat` means the winner pays the stage's instalment every period.
- **Total gain** = net received − total paid.
- **MIRR**: negative flows discounted at the borrowing rate, positive flows compounded at the reinvestment rate, over the chit duration.
- **XIRR** is shown as "—" when more than one rate fits the cash flows.
- **Lending**: net received is lent for the lending period, then maturity = net received + reinvested interest. The lending period is automatic (chit duration less the months already passed at that auction) unless a number of months is typed for that stage on the Lending tab. A blank field means automatic.

## Saving values
- Values are saved to the artifact's database when the page is opened as the published artifact. Only the owner can read or write them.
- A copy is also kept in this browser's local storage.
- Opening the downloaded file on another device starts from the local copy only.

## Notes
- Months for bid are automatic from the instalment count and interval unless typed. Stage 1 defaults to 35 months, as in the owner's notes.
- Stage 10's instalment override defaults to ₹1,00,000 in the example.
- The example figures are the default inputs. "Restore example figures" resets everything to them.
- The FD (MIRR reinvestment) rate is 7.5%. Saved copies are moved to 7.5% once.
