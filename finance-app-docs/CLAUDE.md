# CLAUDE.md — Agent Instructions

You are building an **original Android app** for personal finance, assets, investments, borrowers and lending, bills, and reports. It is a personal, offline, manual-entry tool.

Read this file, then `README.md`, `ARCHITECTURE.md`, `DATA_MODEL.md`, `FEATURES.md`, `CALCULATIONS.md`, `TASKS.md`, and `DECISIONS.md`, in that order, before writing code.

## Non-negotiable rules

1. **Original work only.** Do not copy code, text, icons, screenshots, colours, names, or branding from any existing app, including the Account Book app on Google Play. Build features from these specs. Do not decompile, reverse-engineer, or repackage any APK.
2. **Manual entry only.** No bank or broker statement import, no automatic price or FX feeds, no account aggregation, no SMS or email parsing. Every number is typed in by the owner or derived from typed numbers.
3. **Offline and private.** The app declares **no `INTERNET` permission** in `AndroidManifest.xml`. Any change that adds it requires an entry in `DECISIONS.md` approved by the owner.
4. **Money is never a float or a double.** Store amounts as `Long` in minor units (paise), with a `currencyCode` next to every amount. Rates are stored as `Long` scaled by 1,000,000 (12% = 120000). Do arithmetic with `BigDecimal` in the domain layer and convert at the storage boundary. Never mix currencies in arithmetic without a recorded FX rate.
5. **Every financial change is recorded, never overwritten.** Transactions and postings are append-only. Corrections use reversing or adjusting entries that reference the original. Financial records are archived with a reason, never hard-deleted.
6. **Balances are derived.** Account, asset, loan, and holding values come from ledger entries and dated valuations. Cached values must be rebuildable.
7. **Dates and time.** Financial dates (transaction date, due date, trade date) are `LocalDate` with no time zone. Audit and attachment timestamps are stored as UTC epoch milliseconds. Display in the device time zone, default `Asia/Kolkata`.
8. **Attachments stay on the device.** Bill and document images go into the app's private storage, are re-encoded and compressed on import, and are included only in the encrypted backup. Never write attachments to shared storage without an explicit user export action.
9. **Security.** Database encrypted with SQLCipher, key held in the Android Keystore. Optional app lock (biometric or PIN). No secrets, keystores, or signing keys in the repository. Mask account numbers in every UI list and log line.
10. **No silent assumptions.** Record each assumption in `DECISIONS.md` and mention it in your session report. Ask the owner only when a choice is irreversible or changes money correctness.
11. **Tests before done.** Every calculation, ledger rule, schedule, return, and report total has unit tests with hand-computed expected values. A task is not done until its tests pass.
12. **Small, verifiable steps.** Work through `TASKS.md` in order. Do not start a task while the previous one is failing.
13. **Keep docs in sync.** When a data model, screen, or rule changes, update the matching `.md` file in the same change.

## Working method

- Before coding a feature: re-read its entry in `FEATURES.md`, its entities in `DATA_MODEL.md`, and any formula in `CALCULATIONS.md`.
- For money logic, write the failing test first.
- Before reporting completion, run `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, and `./gradlew detekt`. All must pass.
- End each session with a short report: tasks completed (IDs), tests run and results, assumptions added to `DECISIONS.md`, open questions, next task ID.

## Out of scope (unless `DECISIONS.md` says otherwise)

- Bank or broker imports, price or FX feeds, account aggregation.
- Executing trades or moving money.
- Regulated financial or tax advice. The app records and calculates; it does not recommend.
- Multi-user sharing, cloud sync, iOS.
- Premium-only features are gated through the entitlements layer (see `DECISIONS.md`, D-016). The owner's build has premium unlocked.
