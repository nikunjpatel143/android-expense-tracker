# Android Expense Tracker

Track expenses by month. Each entry has a description, a CAD amount, and a date. You can add, edit, or delete entries and browse previous or future months. Room stores expenses on the device without requiring an account or network access.

## Run in Android Studio

1. Clone this repository and open its root folder in Android Studio Ladybug Feature Drop (2024.2.2) or newer.
2. In **Settings > Build, Execution, Deployment > Build Tools > Gradle**, select a Gradle JDK running Java 17 or 21.
3. In **Tools > SDK Manager**, install **Android SDK Platform 35** and **Android SDK Build-Tools 35.0.0**. Sync the project. The Gradle wrapper downloads Gradle and sync downloads dependencies.
4. Select the **app** run configuration and an emulator or device running Android 8.0 (API 26) or newer, then click **Run**.

## Build and test

Run these tasks from the repository root with the Android SDK and JDK configured.

| Platform | Command |
| --- | --- |
| macOS or Linux | `./gradlew :app:assembleDebug :app:testDebugUnitTest` |
| Windows | `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` |

The debug APK is written to `app/build/outputs/apk/debug/`. The unit test report is at `app/build/reports/tests/testDebugUnitTest/index.html`.

## Enter expenses

Tap **Add expense**, enter a positive CAD amount with up to two decimal places, and enter a date in `YYYY-MM-DD` format. Saving opens the month of the expense date and refreshes its total. Use **Previous** and **Next** to browse other months. Each entry has **Edit** and **Delete** actions. Amounts are stored as integer cents and totals are computed from the selected calendar month.
