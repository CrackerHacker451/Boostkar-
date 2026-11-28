# Boostkar

Native Android device diagnostics, gaming preparation and privacy/security assistant. Version 0.1.0 MVP, no root, no network permission, no backend.

## Run in Android Studio

Use Android Studio with support for Android Gradle Plugin 8.7.3, JDK 17, Android SDK 35 and Gradle 8.9. Clone this repository and open the root folder as a project. Select a local Gradle 8.9 installation if prompted (the Gradle wrapper JAR is not included). Alternatively install Gradle 8.9 and run `gradle wrapper --gradle-version 8.9` in the root, then open or sync the project. Select a physical device or API 26+ emulator and press Run.

## Implemented in the starter source
- RAM and internal storage available, battery percentage/temperature, thermal status where available, display refresh rate, device recommendations.
- Gaming preparation and app launcher; shortcuts to display, Battery Saver and Do Not Disturb settings.
- Visible launchable apps' reported granted dangerous permissions, with links to system settings.
- User-selected local file SHA-256 hashing, basic executable checks and exact EICAR harmless test signature detection. 100 MiB read limit. No upload or file modification.

## Important limitations
- No direct FPS increase, cross-app FPS overlay, RAM clearing, CPU/GPU overclocking, automatic permission revocation or background process killing. Display Hz is not FPS.
- No comprehensive antivirus engine or malware database; a file with no warnings is NOT certified safe. Android scoped storage and package visibility limit access. Diagnostics cannot prove hardware health.
- No APK has been built or tested in the authoring environment. Run Android Studio to validate first. Target SDK 35 is a development baseline, not a guarantee of current Play Store eligibility.

## Roadmap
1. Instrumented tests on physical devices; improve large app list performance and accessibility.
2. Game favorites, session logging, real thermal history and user-controlled reminders.
3. Verified signed malware signature updates, optional reputable threat intelligence with explicit consent, and secure quarantine design (never delete automatically).
4. On-device privacy dashboard and storage insights using user-granted access.
5. Review Play policy and target SDK before publishing. No root or accessibility-service misuse.

## Clone
```sh
git clone https://github.com/CrackerHacker451/Boostkar-.git
```
