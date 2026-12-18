# Installing Incognito Blocker on your phone

## 1. Get the APK

1. On your phone, open github.com in Chrome and sign in.
2. Go to your repo `mjcolville-source/incognito-blocker` and tap **Actions**.
3. Tap the newest **Build APK** run with a green tick. (If it's still running, wait a few minutes.)
4. Scroll to **Artifacts** and tap **incognito-blocker-apk**. It downloads as a zip file.
5. Open the **Files** app (or **My Files** on Samsung), go to **Downloads**, tap the zip and extract it. Inside is `incognito-blocker.apk`.

If the phone won't extract it, download the zip on your computer instead, unzip it there, and copy the APK to the phone.

## 2. Install it

1. Tap `incognito-blocker.apk`.
2. If Android says the Files app isn't allowed to install apps, tap **Settings**, turn on **Allow from this source**, then go back.
3. Tap **Install**.
4. If Play Protect warns about an unknown app, tap **More details** then **Install anyway**. (It warns because the app came from GitHub, not the Play Store.)

## 3. Allow restricted settings (Android 13 or later)

Android blocks accessibility access for sideloaded apps until you allow it.

1. Open **Settings > Apps > Incognito Blocker** (or open the app and tap **Open App info**).
2. Tap the **three-dot menu** at the top right.
3. Tap **Allow restricted settings** and confirm with your PIN or fingerprint.

If you don't see the three-dot menu, try step 4 first. Android only shows the option after you've tried to switch the service on once.

## 4. Switch on the blocker

1. Open **Incognito Blocker** and tap **Open accessibility settings**.
2. Find **Incognito Blocker** (it may be under **Downloaded apps** or **Installed apps**).
3. Turn it on and tap **Allow**.
4. Go back to the app. It should say **Blocker is on** in green.

## 5. Turn on notification access (recommended)

This is the most reliable way to close incognito tabs. Chrome shows a "Close all Incognito tabs" notification whenever an incognito tab is open, and the app taps it for you.

1. In Incognito Blocker, tap **Open notification access settings**.
2. Tap **Incognito Blocker**, turn it on and tap **Allow**.
3. Make sure Chrome's notifications are allowed: **Settings > Apps > Chrome > Notifications**. At least the **Incognito** category must be on.
4. Back in the app, it should say **Notification access is on**.

Android shows a warning that the app can read all notifications. It ignores everything except Chrome's incognito one and keeps nothing.

Without notification access, the app works Chrome's tab switcher menu instead (tab switcher, three-dot menu, Close all Incognito tabs).

If neither way closes the tab, the app tells you and stops for 30 seconds, so you can close it yourself. It never sends you out of Chrome.

## 6. Set your PIN (version 2.0 and later)

The first time you open the app, it asks you to choose a PIN (4 to 8 digits), twice.

From then on the PIN is needed to:
- open Incognito Blocker
- open the Settings pages that could switch it off, force-stop it or uninstall it: its accessibility page, its App info page, the notification access page, and the uninstall check

When one of those pages opens, the PIN screen covers it. Enter the PIN to carry on, or press Back to go to the home screen. After a correct PIN, those pages stay open for 3 minutes. **Lock now** in the app ends that early.

Five wrong PINs in a row means a 30-second wait.

### If you forget the PIN

There's no reset inside the app. Either way below removes it, and you can reinstall afterwards.
- **Safe mode:** press and hold the power button, then press and hold **Power off** (or **Restart**) until **Safe mode** appears, and tap it. In safe mode, sideloaded apps are switched off, so go to **Settings > Apps > Incognito Blocker > Uninstall**. Restart to leave safe mode.
- **From a computer:** with USB debugging on, run `adb uninstall app.incognitoblocker`.

## 7. Test it

1. Open Chrome, tap the three-dot menu, then **New Incognito tab**. Within a couple of seconds you should see "Closing incognito tabs" and land on a normal tab.
2. Long-press any link and tap **Open in Incognito tab**. You should end up on a normal tab.
3. Open the tab switcher and check no incognito tabs are left.
4. Wait 3 minutes after using the PIN (or tap **Lock now**), then open **Settings > Apps > Incognito Blocker**. The PIN screen should cover it.

If an incognito tab stays open, use **Check what Chrome shows** (below) on the incognito tab and on Chrome's tab switcher menu, and send me the snapshots.

## Updating the app

Each push to `main` builds a new APK. Install it over the old one; you don't need to uninstall first, and your settings stay. (That works because the repo holds a fixed signing key, `app/debug.keystore`. Keep the repo private.)

Before committing a change, raise `versionCode` and `versionName` in `app/build.gradle.kts`.

## Updating the detection rules after a Chrome update

Everything the app uses to spot incognito is in one file:
`app/src/main/java/app/incognitoblocker/DetectionRules.kt`

1. In the app, tap **Capture a Chrome screen in 15 seconds**.
2. Within 15 seconds, open Chrome and get to the incognito screen that isn't being blocked. (Blocking pauses only until the snapshot is taken.)
3. Go back to the app. You'll see a list of Chrome's view IDs and text. Tap **Copy snapshot**.
4. Look for an ID or text that only appears in incognito, such as an ID with `incognito` in it.
5. On GitHub, open `DetectionRules.kt`, tap the pencil icon, and add it:
   - an ID goes in `incognitoViewIds`, written like `"com.android.chrome:id/some_name",`
   - text goes in `incognitoTexts`, like `"some words",`
6. Commit the change. GitHub builds a new APK; install it as above.

Or paste the snapshot to Claude and ask for the change.

The snapshot stays in the app's memory only. It never leaves the phone unless you copy it, and web page content is left out.

## Turning it off

Settings > Accessibility > Incognito Blocker > off (after the PIN), and turn off its notification access. Or uninstall it (after the PIN). If the PIN screen covers a Settings page it shouldn't, the page names are in `app/src/main/java/app/incognitoblocker/GuardRules.kt`.
