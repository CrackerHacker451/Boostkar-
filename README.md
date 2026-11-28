# Boostkar 0.2.0

Native Android gaming preparation, device diagnostics and privacy assistant. Java 17, min SDK 26, compile/target SDK 35, no root, no cloud backend or Internet permission.

## Android Studio

Clone https://github.com/CrackerHacker451/Boostkar-.git and open the root project. Use JDK 17, SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9. The wrapper is not committed; install Gradle 8.9 and run gradle wrapper --gradle-version 8.9, or select local Gradle in Android Studio. Sync and run on a physical device. GitHub Actions builds the debug APK, runs advisor unit tests and lint.

## What's new

- Opt-in daily persisted JobScheduler checks, manual queued scans, cancellation for manual scans, last report and optional review notifications. Android controls timing; battery-not-low constraint and gaming-session interruption avoid unnecessary contention. Force-stop/OEM policies may delay or disable jobs.
- Device health, security-patch age, secure lock check, visible launchable apps' reported camera/mic/location grants, and optional selected folder scanning. Folder scans read direct files only, bounded to 16 files, 8 MiB per file, 32 MiB total, 128 directory entries. Subfolders, inaccessible files and limit-reached files are skipped. A manual single-file inspector remains available (100 MiB limit).
- Adaptive offline statistical advisor: exponential temperature baseline learned from eligible background scans at most once per hour, anomaly warning after five samples, explicit Balanced / Performance / Cool & stable recommendations. No LLM, cloud AI, externally trained model or guaranteed FPS boost.
- Explicit user-started movable overlay, collapsed/expanded, with session timer, battery temperature, RAM, thermal status, display refresh Hz, profile changes, settings shortcuts and stop action. A visible foreground service supports the panel while other apps are open. No automatic game detection, game input automation, screen reading or privileged settings changes. Some games or devices block overlays. Stop the service when finished.
- Existing game/app launcher, device readings, individual app permission settings and SHA-256 file inspector.

## Usage

Scan tab: optionally select a folder, enable daily scans, allow notifications if wanted, request a manual background scan and refresh the report. You can remove folder access, disable daily scans or cancel manual scans. Only the most recent report and learned baseline are stored in private app preferences.

Gaming tab: select an advice profile, grant optional display-over-other-apps permission when prompted, return and tap Start again, then launch a game. Tap the floating button to expand; drag to move. Use Stop session or the notification to end it. Settings buttons open Android settings; the app does not change global values on your behalf. The overlay does not request screen recording or accessibility.

## Limitations and next steps

This is a development MVP, not a certified antivirus. EICAR is a harmless test signature; extension checks and SHA-256 alone cannot detect arbitrary malware. No file is uploaded, deleted or modified. Scoped storage and package visibility restrict coverage. No real cross-app FPS measurement, direct FPS increase, CPU/GPU overclock, automatic RAM clearing or permission revocation. Display refresh Hz is not FPS. The advisor's temperature baseline can be affected by usage and ambient conditions. Review special-use foreground service and target SDK policy before Play submission. Validate APK, scheduled jobs, overlay permissions and behavior on physical devices before release.
