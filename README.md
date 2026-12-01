# Account-book
Clone of Account book mobile app 

## Build the Android debug APK

The Android application is in `ledger-app/app`. With JDK 17 and Android SDK 35 installed, run:

```sh
cd ledger-app
./gradlew assembleDebug
```

The APK is written to `ledger-app/app/build/outputs/apk/debug/app-debug.apk`.
On first launch, create an account and optionally enter its opening balance. Home shows an account-only net-worth estimate, monthly income and expenses, account balance pie chart, recent activity, and an income/expense entry form. Use Accounts to view or add accounts. Entries and account data are stored in an encrypted local database.
