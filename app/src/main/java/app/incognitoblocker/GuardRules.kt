package app.incognitoblocker

/**
 * Which Settings screens need the PIN.
 *
 * The blocker watches these apps only for screens where it could be switched off,
 * force-stopped or uninstalled, and covers them with the PIN screen.
 * Everything else in Settings works as normal.
 */
object GuardRules {

    /**
     * Settings and uninstall apps to watch. Must also be listed in
     * android:packageNames in res/xml/accessibility_service_config.xml.
     */
    val guardedPackages = setOf(
        "com.android.settings",
        "com.samsung.accessibility",
        "com.google.android.permissioncontroller",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
    )

    /** The app's name as Settings shows it. */
    const val APP_NAME = "Incognito Blocker"

    /**
     * Text that only appears on this app's own accessibility page: the start of
     * its description (res/values/strings.xml, service_description). Keep the two in step.
     */
    val pageTextsAlone = listOf(
        "Closes Chrome incognito tabs",
    )

    /** Text that, on a screen that also shows APP_NAME, means the PIN is needed. */
    val pageTextsWithName = listOf(
        "Use $APP_NAME",          // accessibility switch on Pixel and others
        "Force stop",             // App info
        "Uninstall",              // App info and the uninstall check
        "notification access",    // notification access list and detail page
    )

    /** After a correct PIN, the app and its Settings pages stay open this long. */
    const val UNLOCK_GRACE_MS = 3 * 60_000L

    /** Wrong PINs allowed before a wait. */
    const val MAX_WRONG_PINS = 5

    /** The wait after too many wrong PINs. */
    const val WRONG_PIN_WAIT_MS = 30_000L
}
