package app.incognitoblocker

/**
 * Everything the blocker uses to recognise incognito lives in this one file.
 *
 * When a Chrome update stops the blocker working, change the lists below.
 * Use "Check what Chrome shows" in the app to see the view IDs and text
 * Chrome is showing at the moment, then add the one that only appears in incognito.
 */
object DetectionRules {

    /** Apps to watch. Must match android:packageNames in res/xml/accessibility_service_config.xml. */
    val chromePackages = setOf(
        "com.android.chrome",
    )

    /**
     * Text on Chrome's own screens (not web pages) that only shows in incognito.
     * Matched anywhere in the text, ignoring case. Text inside a web page is ignored,
     * so an article that says "You've gone Incognito" won't trigger it.
     * "gone Incognito" matches the "You've gone Incognito" new-tab screen whichever
     * apostrophe Chrome uses.
     */
    val incognitoTexts = listOf(
        "gone Incognito",
    )

    /**
     * Chrome view IDs that only exist in incognito, in the form com.android.chrome:id/NAME.
     * These are best guesses from Chrome's source and aren't checked on a phone yet.
     * Replace or add to them with what "Check what Chrome shows" reports.
     */
    val incognitoViewIds = listOf(
        "com.android.chrome:id/new_tab_incognito_container",
        "com.android.chrome:id/incognito_badge",
    )

    /**
     * Menu items that open incognito. Tapping one starts a block straight away,
     * which also catches "Open in Incognito tab" on a long-pressed link, where the
     * new-tab screen never shows.
     */
    val incognitoMenuTexts = listOf(
        "New Incognito tab",
        "Open in Incognito tab",
    )

    /** A tap whose text contains any of these is never treated as opening incognito. */
    val ignoreMenuTexts = listOf(
        "Close",
    )

    /** Back presses to try before giving up and going to the home screen. */
    const val MAX_BACK_PRESSES = 4

    /** Wait between back presses, so Chrome has time to switch tabs. */
    const val BACK_PRESS_GAP_MS = 400L

    /** Wait after tapping an incognito menu item before pressing back. */
    const val MENU_CLICK_DELAY_MS = 700L

    /** While Chrome's screen is changing, check at most this often. */
    const val CONTENT_CHECK_INTERVAL_MS = 1000L

    /** "Check what Chrome shows": how long you get to open the screen you want to capture. */
    const val CAPTURE_DELAY_MS = 15_000L

    /** "Check what Chrome shows": how long to wait for Chrome after the delay before giving up. */
    const val CAPTURE_WINDOW_MS = 15_000L
}
