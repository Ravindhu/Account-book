# Account-book
Clone of Account book mobile app 

## Build the Android debug APK

The Android application is in `ledger-app/app`. With JDK 17 and Android SDK 35 installed, run:

```sh
cd ledger-app
./gradlew assembleDebug
```

The APK is written to `ledger-app/app/build/outputs/apk/debug/app-debug.apk`.
On first launch, create an account and optionally enter its opening balance. After saving, use the Home and Accounts tabs to move between the dashboard and your accounts. Account data is stored in an encrypted local database.
