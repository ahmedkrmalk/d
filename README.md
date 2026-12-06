# الورديات بلس – Android WebView wrapper

This project keeps the original `24_24_24.html` page unchanged inside Android WebView and connects its existing `WardiyatiNative` JavaScript bridge to Android alarm/notification APIs.

## Project layout

- `app/src/main/assets/index.html` – original HTML page; do not edit it.
- `app/src/main/res/raw/adhan.mp3` – original adhan audio.
- `app/src/main/res/raw/salawat.mp3` – original salawat audio.
- `app/src/main/res/mipmap-*` – launcher icon generated from the supplied icon.
- `app/src/main/java/com/wardiyati/plus/` – Android WebView bridge, alarm scheduling, receiver and audio service.
- `.github/workflows/main.yml` – GitHub Actions APK build.

## GitHub Actions

The workflow uses the Android SDK already installed on GitHub's Ubuntu runner. It deliberately does not call `android-actions/setup-android` or `sdkmanager`, because that SDK setup step was the failure in the earlier runs.

To install this project in the repository, upload the **contents** of this folder to the repository root. Replace the existing `.github/workflows/main.yml` and the existing Android project files. Keep the `app/`, `build.gradle`, and `settings.gradle` paths at repository root.

Then open **Actions → Build Wardiyati Plus APK**. The APK is published as an artifact named `WardiyatiPlus-debug-APK`.

## Important Android behavior

- Android 13+ requires notification permission.
- Android 12+ may require the user to enable Alarms & reminders / exact alarms.
- Battery-optimization exemption is optional and depends on device policy/manufacturer.
- Android and device power-management policies can still delay background delivery on some devices.

The generated workflow builds a debug APK for testing. A release APK needs a signing key and a separate release configuration.

## Validation performed for this rebuild

- AndroidManifest.xml parses as valid XML.
- The embedded HTML is byte-for-byte identical to the supplied original HTML.
- Both audio files are byte-for-byte identical to the supplied originals.
- The original inline JavaScript passes `node --check`.
- The workflow YAML parses successfully.

A full Android Gradle build still needs to run on GitHub Actions, because this workspace does not contain an Android SDK. Do not treat source-level checks as a successful APK build.
