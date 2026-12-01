# Architecture

## Platform and stack (change only via `DECISIONS.md`)

- **Platform:** Native Android. Min SDK 26 (Android 8.0), target and compile SDK latest stable.
- **Language:** Kotlin 2.x, coroutines, `Flow`.
- **UI:** Jetpack Compose with Material 3. Single-activity app, Navigation Compose.
- **Architecture:** MVVM with a unidirectional state flow per screen. ViewModels expose `StateFlow<UiState>`.
- **Dependency injection:** Hilt.
- **Local database:** Room on SQLite, encrypted with SQLCipher (`net.zetetic:sqlcipher-android` with `androidx.sqlite`). Schema migrations are Room migrations with tests.
- **Key storage:** Database passphrase generated once, wrapped by a key in the Android Keystore (AES-GCM). Never written in plain text.
- **App lock:** `androidx.biometric` with device credential fallback, or an app PIN if the owner chooses.
- **Background work:** WorkManager for reminders and the daily overdue check.
- **Images:** Photo picker (`ActivityResult` with `PickVisualMedia`) and camera capture through `FileProvider`. Decoding and compression with `BitmapFactory` and `ImageDecoder`; thumbnails with Coil.
- **Charts:** Vico (Compose chart library).
- **Export:** CSV via platform writers; PDF via `android.graphics.pdf.PdfDocument`. No Excel library in v1.
- **Backup:** Encrypted zip (AES-256, password-protected) of the database export plus attachments, written through the Storage Access Framework (`ACTION_CREATE_DOCUMENT`).
- **Testing:** JUnit 5 for pure logic, Turbine for `Flow`, Room in-memory tests with Robolectric, Compose UI tests for key flows, a property-test library (Kotest) for money math.
- **Static checks:** ktlint, detekt, Android Lint. All must pass.
- **Build:** Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`).

## Modules

```
app/                 # Application, navigation, DI wiring, entitlements
core-model/         # Money, dates, IDs, errors, ledger rules (pure Kotlin, no Android)
core-calc/          # Pure calculation functions from CALCULATIONS.md (pure Kotlin)
core-data/          # Room entities, DAOs, repositories, migrations, SQLCipher setup
core-attachments/   # Image import, compression, thumbnails, file storage (Android)
core-backup/        # Encrypted backup, restore, CSV export
core-reports/       # Report models and PDF/CSV renderers
feature-accounts/   # Accounts, categories, transactions, transfers, recurring, budgets
feature-assets/     # Assets and valuations
feature-investments/# Instruments, trades, lots, manual prices, returns
feature-lending/    # Borrowers, loans, schedules, repayments, overdue
feature-deposits/   # FDs, RDs (as asset type), maturity
feature-retirement/ # PF accounts (EPF, PPF, VPF) and PF contributions
feature-trading/    # Trading accounts, trade charges, realised P&L
feature-inventory/  # Gold, silver, land, houses, flats, pledges, sales
feature-obligations/# Recurring dues, occurrences, property-linked obligations
feature-business/   # Business transfers and totals
feature-dashboard/  # Net worth, dashboard, reports screens
feature-settings/   # Settings, app lock, categories admin, audit log
```

Rules:

- `core-model` and `core-calc` depend on no Android or Room classes.
- Features depend on core modules, never on each other's internals.
- Repositories are interfaces in `core-model`; implementations live in `core-data`.
- Calculation functions are pure: no clock, no randomness, no I/O. Pass `asOf: LocalDate` explicitly.

## Package layout (examples)

```
com.example.ledgerapp.core.model.money.Money
com.example.ledgerapp.core.calc.emi.EmiCalculator
com.example.ledgerapp.core.data.db.LedgerDatabase
com.example.ledgerapp.feature.lending.LoanDetailViewModel
```

Replace `com.example.ledgerapp` with the owner's chosen package name (decide in T-001 and record in `DECISIONS.md`).

## Money representation

- `Money(minor: Long, currency: CurrencyCode)`. `minor` is in paise for INR (2 decimals). Currencies with 0 or 3 decimals use their ISO 4217 exponent.
- Domain arithmetic uses `BigDecimal` internally, converted via `Money.fromDecimal()` and `toDecimal()`.
- Rounding: `HALF_EVEN` everywhere, as in `CALCULATIONS.md`.
- Rates: `Rate(micro: Long)` where 1.0 = 1_000_000.

## Storage locations

- Database: app private storage, encrypted (SQLCipher).
- Attachments: `filesDir/attachments/<yyyy>/<mm>/<uuid>.jpg` and `.../thumbs/<uuid>.jpg`. Original file name is not used for storage.
- Export and backup files: written only to a location the owner picks through the Storage Access Framework.

## Attachment pipeline

1. Owner picks an image from the photo picker or captures one.
2. Read the stream; reject files above 20 MB or non-image MIME types.
3. Decode with `ImageDecoder`, scale so the longest edge is at most 1600 px, and re-encode as JPEG at quality 80. EXIF location data is dropped by re-encoding.
4. Write the file and a 256 px thumbnail, compute SHA-256, insert an `Attachment` row, all in one unit of work. If any step fails, remove partial files.
5. Deleting an attachment removes the file and writes an audit event. Attachments on archived records are kept.

## Release signing

- Keystore file and passwords live outside the repository. `local.properties` and `keystore.properties` are in `.gitignore`.
- CI or the owner's machine supplies signing values through environment variables.

## Security baseline

- `AndroidManifest.xml`: no `INTERNET` permission; `android:allowBackup="false"`; `android:usesCleartextTraffic` not set; `FileProvider` with minimal paths.
- Screen capture blocked on sensitive screens with `FLAG_SECURE` (setting to disable it is available).
- Logs: no amounts with account identifiers, no attachment paths, release builds strip debug logs (Timber or equivalent with a release no-op tree).
- Auto-lock after a configurable idle time.

## Configuration

Stored in a `Settings` table (not environment variables, since this is an app):

- Base currency (default INR), fiscal-year start month (default 4), time zone (default device, `Asia/Kolkata` if undetermined), lot method (default FIFO), reminder lead days, valuation update interval in months (default 3, quarterly), auto-lock minutes, locale grouping (Indian or international).
