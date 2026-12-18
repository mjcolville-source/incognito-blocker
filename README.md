# Incognito Blocker

A small personal Android app that closes Chrome incognito tabs.

- An accessibility service that only receives events from Chrome (`com.android.chrome`).
- When it sees an incognito tab, it closes all incognito tabs: first by tapping Chrome's "Close all Incognito tabs" notification (needs notification access), otherwise through Chrome's tab switcher menu.
- It also reacts when you tap **New Incognito tab** or **Open in Incognito tab**.
- If it can't close them, it says so and stops for 30 seconds, so it never bounces you around.
- No internet permission, no logging, no background work. It only gets events from Chrome and the Settings and uninstall apps, and checks Chrome's screen at most once a second while Chrome is changing.
- A PIN (stored as a salted hash) is needed to open the app and to reach the Settings pages that could switch it off, force-stop it or uninstall it.
- It's friction, not a lock: safe mode or a computer can still remove it.

Install and test steps: [INSTALL.md](INSTALL.md).
Detection rules: `app/src/main/java/app/incognitoblocker/DetectionRules.kt`.

## Files

- `app/src/main/java/app/incognitoblocker/`
  - `DetectionRules.kt`: what counts as incognito, and the timings
  - `IncognitoDetector.kt`: applies the rules to Chrome's screen
  - `IncognitoBlockerService.kt`: the accessibility service that spots incognito and starts a close
  - `IncognitoNotificationListener.kt`: taps Chrome's "Close all Incognito tabs" notification
  - `ChromeTabCloser.kt`: closes incognito tabs through Chrome's tab switcher menu
  - `BlockPause.kt`: the 30-second stop after a failed close
  - `GuardRules.kt`: which Settings pages need the PIN
  - `GuardDetector.kt`: applies those rules to the Settings screen
  - `PinStore.kt`: the PIN hash and the 3-minute unlock
  - `PinActivity.kt`: the PIN screen (choose, unlock, and the cover over Settings)
  - `Inspector.kt`: the "Check what Chrome shows" snapshot
  - `MainActivity.kt`: the app's one screen
- `app/src/main/res/xml/accessibility_service_config.xml`: limits the service to Chrome
- `.github/workflows/build.yml`: builds the debug APK on each push to `main`

## Later

- Device admin, so uninstalling takes extra steps.
