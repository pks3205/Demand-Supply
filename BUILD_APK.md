# Build the Android Gold Candle Timer APK

The native Android timer app displays a compact **1M / 5M / 1H** floating overlay over other apps.

## Requirements

- Android Studio with Android SDK Platform 34
- JDK 17 (Android Studio's bundled JDK is fine)
- Windows 10/11, macOS or Linux

## Build on Windows

Open Command Prompt in the project folder and run each command separately:

```bat
cd /d path\to\Demand-Supply\android
gradlew.bat assembleDebug
```

APK output:

```text
android\app\build\outputs\apk\debug\app-debug.apk
```

## First launch

1. Install and open the APK.
2. Enter the time shown by the gold chart, such as `14:32:10`, then tap **SYNC TO CHART TIME**.
3. Tap **START FLOATING TIMER**. Android opens its overlay-permission screen; enable **Allow display over other apps** for Gold Candle Timer.
4. Return to the app. The compact widget appears above other apps. Drag the `⠿` handle to move it; tap `⚙` to return to sync settings.
5. Stop it from the app or the persistent Android notification.

The app has no network requirement. Android may pause or remove background services under aggressive battery-saving settings; if the overlay disappears, reopen the app and start it again.

## Release build

For a shareable release APK, in Android Studio choose **Build → Generate Signed Bundle / APK → APK** and create/store a signing key safely. The debug APK is for testing and is not signed with a distributable release key.
