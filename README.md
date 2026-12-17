# Incognito Blocker

A small personal Android app that closes Chrome incognito tabs.

- An accessibility service that only receives events from Chrome (`com.android.chrome`).
- When it sees an incognito tab, it presses Back until Chrome is on a normal tab, or goes to the home screen after 4 tries.
- It also reacts when you tap **New Incognito tab** or **Open in Incognito tab**.
- No internet permission, no logging, no files, no background work. It checks Chrome's screen at most once a second while Chrome is changing.
- It's friction, not a lock: the service can be switched off in Settings.

Install and test steps: [INSTALL.md](INSTALL.md).
Detection rules: `app/src/main/java/app/incognitoblocker/DetectionRules.kt`.

## Files

- `app/src/main/java/app/incognitoblocker/`
  - `DetectionRules.kt`: what counts as incognito, and the timings
  - `IncognitoDetector.kt`: applies the rules to Chrome's screen
  - `IncognitoBlockerService.kt`: the accessibility service that presses Back
  - `Inspector.kt`: the "Check what Chrome shows" snapshot
  - `MainActivity.kt`: the app's one screen
- `app/src/main/res/xml/accessibility_service_config.xml`: limits the service to Chrome
- `.github/workflows/build.yml`: builds the debug APK on each push to `main`

## Later (not in v1)

- A PIN screen before the app's settings or turning the blocker off.
- Device admin, so uninstalling takes extra steps.
