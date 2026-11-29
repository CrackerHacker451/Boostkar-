# Boostkar 0.3.0

Native Android gaming preparation, device diagnostics and privacy assistant. Java 17, min SDK 26, compile/target SDK 35, no root, no cloud backend or Internet permission.

## Android Studio

Clone https://github.com/CrackerHacker451/Boostkar-.git and open the root project. Use JDK 17, SDK 35, Android Gradle Plugin 8.7.3 and Gradle 8.9. The wrapper is not committed; install Gradle 8.9 and run gradle wrapper --gradle-version 8.9, or select local Gradle in Android Studio. Sync and run on a physical device. GitHub Actions builds the debug APK, runs advisor unit tests and lint.

## Version 0.3: Classic Game Lab

- Classic warm-white interface, forest-green accent, native light dialogs.
- Choose a game, start an overlay-free or optional floating session, and compare the last two sessions for that package. Samples every 15 seconds include battery temperature (not CPU temperature), available RAM, and Android thermal status. Stop from the notification or Gaming tab to save. A session may include time outside the game; no automatic game detection. Scans yield while the session is active. Home refresh reduced to 30 seconds.
- Real frame capture and optional OS Game Mode requests using a separate desktop Python helper. This requires authorized ADB, not root or an in-app privileged service. No game data modification. Game Mode availability and effect depend on OEM and title.

### Battle voice assistant

Opt in from Gaming → Set battle assistant voice (English or Hindi). The next session uses installed local Android text-to-speech voices only, if available. Device warnings are automatic (thermal, low RAM, low battery), sampled every 15 seconds with a 60-second warning cooldown. With the optional overlay, manually select low health, low ammo, squad or safe zone to hear a short tactical reminder. Mute in the panel or end the session to release speech resources. No microphone, screen capture, automatic enemy recognition, automatic firing, or game control. Tactical tips are based on user-selected context, not inferred HUD state. Install an offline speech voice in Android settings if required. Physical-device speech, audio mixing and performance need testing.

### Adaptive learning and training arena

Gaming → Open training arena starts a local synthetic 20-target exercise. Manual rounds update exponentially weighted accuracy and reaction time, and adapt the next target window within 450–2200 ms. Auto-fire demo acts only inside Boostkar's own arena, uses known synthetic target labels, and never trains the manual skill profile or sends touches to other apps. Voice feedback can be enabled in Gaming. The game session report also learns a weighted thermal-stress fraction per selected package from sessions with at least four valid thermal samples. It offers recommendations after two eligible sessions. Reset learned profiles erases the learned statistics, not existing session reports. No neural-network training or live third-party game screen recognition is implemented. No gameplay video is collected.

### A/B performance test

Install Android Platform Tools, enable USB debugging, connect and authorize your own phone. Use Python 3 and replace the example package with the actual game package. Only one ADB device should be connected.

1. Note the original game mode. Request standard using `python tools/game_lab.py mode com.example.game standard`, restart game.
2. Run `python tools/game_lab.py begin`, play a repeatable scene for several minutes, then run `python tools/game_lab.py end baseline.txt`.
3. Repeat at a similar starting temperature, identical graphics and scene after `python tools/game_lab.py mode com.example.game performance`. Save to performance.txt.
4. Inspect the actual game layer in the raw timing dumps (averageFPS and present-to-present timing histogram where available); compare repeated runs, not display refresh. If layer unavailable, result is inconclusive. Restore the original mode using the corresponding mode command or device Game Dashboard.
5. Disable USB debugging when finished. The raw capture may contain other apps' surface names; keep it local. If interrupted, run `adb shell dumpsys SurfaceFlinger --timestats -disable`.

Android references: https://developer.android.com/games/optimize/adpf/gamemode/gamemode-interventions and https://developer.android.com/topic/performance/issues/slow-session

The app itself cannot raise another app's FPS cap, control CPU/GPU clocks, or guarantee an increase. Desktop companion and physical-device behavior require verification.

## Existing features

- Opt-in daily persisted JobScheduler checks, manual queued scans, cancellation for manual scans, last report and optional review notifications. Android controls timing; battery-not-low constraint and gaming-session interruption avoid unnecessary contention. Force-stop/OEM policies may delay or disable jobs.
- Device health, security-patch age, secure lock check, visible launchable apps' reported camera/mic/location grants, and optional selected folder scanning. Folder scans read direct files only, bounded to 16 files, 8 MiB per file, 32 MiB total, 128 directory entries. Subfolders, inaccessible files and limit-reached files are skipped. A manual single-file inspector remains available (100 MiB limit).
- Adaptive offline statistical advisor: exponential temperature baseline learned from eligible background scans at most once per hour, anomaly warning after five samples, explicit Balanced / Performance / Cool & stable recommendations. No LLM, cloud AI, externally trained model or guaranteed FPS boost.
- Explicit user-started movable overlay, collapsed/expanded, with session timer, battery temperature, RAM, thermal status, display refresh Hz, profile changes, settings shortcuts and stop action. A visible foreground service supports the panel while other apps are open. No automatic game detection, game input automation, screen reading or privileged settings changes. Some games or devices block overlays. Stop the service when finished.
- Existing game/app launcher, device readings, individual app permission settings and SHA-256 file inspector.

## Usage

Scan tab: optionally select a folder, enable daily scans, allow notifications if wanted, request a manual background scan and refresh the report. You can remove folder access, disable daily scans or cancel manual scans. Only the most recent report and learned baseline are stored in private app preferences.

Gaming tab: select a game and start an overlay-free or optional floating session. If overlay permission is requested, grant it and select the game again. Tap the floating button to expand; drag to move. Use Stop session or the notification to end it. Settings buttons open Android settings; the app does not change global values on your behalf. The overlay does not request screen recording or accessibility.

## Limitations and next steps

This is a development MVP, not a certified antivirus. EICAR is a harmless test signature; extension checks and SHA-256 alone cannot detect arbitrary malware. No file is uploaded, deleted or modified. Scoped storage and package visibility restrict coverage. No in-app cross-app FPS measurement, guaranteed FPS increase, CPU/GPU overclock, automatic RAM clearing or permission revocation. Display refresh Hz is not FPS. The advisor's temperature baseline can be affected by usage and ambient conditions. Review special-use foreground service and target SDK policy before Play submission. Validate APK, scheduled jobs, overlay permissions and behavior on physical devices before release.
