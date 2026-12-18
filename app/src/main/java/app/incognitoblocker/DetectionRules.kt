package app.incognitoblocker

/**
 * Everything the blocker uses to recognise and close incognito lives in this one file.
 *
 * When a Chrome update stops the blocker working, change the lists below.
 * Use "Check what Chrome shows" in the app to see the view IDs and text
 * Chrome is showing at the moment.
 */
object DetectionRules {

    /** Apps to watch. Must match android:packageNames in res/xml/accessibility_service_config.xml. */
    val chromePackages = setOf(
        "com.android.chrome",
    )

    // ---------------------------------------------------------------- spotting incognito

    /**
     * Text on Chrome's own screens (not web pages) that only shows in incognito.
     * Matched anywhere in the text, ignoring case. Text inside a web page is ignored.
     * "gone Incognito" matches the "You've gone Incognito" new-tab screen.
     */
    val incognitoTexts = listOf(
        "gone Incognito",
    )

    /**
     * Chrome view IDs that only exist in incognito, in the form com.android.chrome:id/NAME.
     * Best guesses from Chrome's source, not yet checked on a phone.
     */
    val incognitoViewIds = listOf(
        "com.android.chrome:id/new_tab_incognito_container",
        "com.android.chrome:id/incognito_badge",
    )

    /** Menu items that open incognito. Tapping one starts a close straight away. */
    val incognitoMenuTexts = listOf(
        "New Incognito tab",
        "Open in Incognito tab",
    )

    /** A tap whose text contains any of these is never treated as opening incognito. */
    val ignoreMenuTexts = listOf(
        "Close",
    )

    // ---------------------------------------------------------------- closing: way 1, Chrome's notification

    /**
     * Chrome shows a "Close all Incognito tabs" notification while incognito tabs are open.
     * With notification access switched on, the app taps it for you, which is the most
     * reliable way to close them. These pick out that notification.
     */
    val incognitoNotificationChannelIds = listOf(
        "incognito",
    )
    val incognitoNotificationTexts = listOf(
        "Incognito",
    )

    // ---------------------------------------------------------------- closing: way 2, Chrome's menus

    /** Chrome's tab switcher button on the toolbar. */
    val tabSwitcherButtonIds = listOf(
        "com.android.chrome:id/tab_switcher_button",
    )
    val tabSwitcherButtonDescriptions = listOf(
        "Switch or close tabs",
        "open tabs",
    )

    /** The three-dot menu button (in the tab switcher). */
    val menuButtonIds = listOf(
        "com.android.chrome:id/menu_button",
    )
    val menuButtonDescriptions = listOf(
        "More options",
        "Customize and control",
    )

    /**
     * The menu item that closes incognito tabs. It must name incognito, so the
     * blocker can never close your normal tabs by mistake.
     */
    val closeIncognitoItemTexts = listOf(
        "Close all Incognito tabs",
        "Close Incognito tabs",
    )

    /** Buttons on a "Close all tabs?" check, if Chrome shows one. Matched exactly, ignoring case. */
    val confirmCloseButtonTexts = listOf(
        "Close all",
        "Close tabs",
        "Close all tabs",
        "Close",
    )

    // ---------------------------------------------------------------- timings

    /** Wait after tapping an incognito menu item before closing. */
    const val MENU_CLICK_DELAY_MS = 700L

    /** While Chrome's screen is changing, check at most this often. */
    const val CONTENT_CHECK_INTERVAL_MS = 1000L

    /** After tapping Chrome's notification, wait this long before checking it worked. */
    const val NOTIFICATION_VERIFY_MS = 1500L

    /** Wait between the menu steps (tab switcher, menu, close). */
    const val UI_STEP_GAP_MS = 700L

    /** How many times to look for each button before giving up on that way. */
    const val UI_STEP_TRIES = 3

    /**
     * If incognito can't be closed, the blocker stops for this long and tells you,
     * rather than bouncing you around. Close the tab yourself in that time.
     */
    const val FAILED_PAUSE_MS = 30_000L

    /** "Check what Chrome shows": how long you get to open the screen you want to capture. */
    const val CAPTURE_DELAY_MS = 15_000L

    /** "Check what Chrome shows": how long to wait for Chrome after the delay before giving up. */
    const val CAPTURE_WINDOW_MS = 15_000L
}
