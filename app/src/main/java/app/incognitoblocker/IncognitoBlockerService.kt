package app.incognitoblocker

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Watches Chrome only (see res/xml/accessibility_service_config.xml).
 * When incognito shows, it closes the incognito tabs:
 *   1. by tapping Chrome's "Close all Incognito tabs" notification, if notification access is on;
 *   2. otherwise by working Chrome's tab switcher menu.
 * If neither works, it says so and stops for 30 seconds, so you're never bounced around.
 *
 * No network, no files, no logging. It sleeps between Chrome's events.
 */
class IncognitoBlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tabCloser: ChromeTabCloser

    private var checkPending = false
    private var closing = false
    private var closingStartedAt = 0L

    private val checkRunnable = Runnable {
        checkPending = false
        checkNow()
    }

    private val menuTapRunnable = Runnable { startClose(confirmedIncognito = false) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        tabCloser = ChromeTabCloser(this, handler)
        isRunning = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg !in DetectionRules.chromePackages) return

        if (Inspector.shouldCaptureNow()) {
            Inspector.capture(rootInActiveWindow)
            scheduleCheck(0L)
            return
        }

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                val tapText = event.text.joinToString(" ") +
                    " " + (event.contentDescription ?: "")
                if (IncognitoDetector.isIncognitoMenuTap(tapText)) {
                    handler.removeCallbacks(menuTapRunnable)
                    handler.postDelayed(menuTapRunnable, DetectionRules.MENU_CLICK_DELAY_MS)
                }
            }

            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> scheduleCheck(150L)

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                // Chrome sends lots of these while a page loads or scrolls, so check
                // at most once per interval rather than on every event.
                if (!checkPending) scheduleCheck(DetectionRules.CONTENT_CHECK_INTERVAL_MS)
            }
        }
    }

    private fun scheduleCheck(delayMs: Long) {
        handler.removeCallbacks(checkRunnable)
        checkPending = true
        handler.postDelayed(checkRunnable, delayMs)
    }

    private fun checkNow() {
        if (isClosing() || BlockPause.blockingOff()) return
        if (chromeShowsIncognito()) startClose(confirmedIncognito = true)
    }

    private fun chromeShowsIncognito(): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString() ?: return false
        if (pkg !in DetectionRules.chromePackages) return false
        return IncognitoDetector.isIncognito(root)
    }

    /** Safety net: never stay "closing" for more than 20 seconds. */
    private fun isClosing(): Boolean {
        if (closing && SystemClock.elapsedRealtime() - closingStartedAt > 20_000L) {
            tabCloser.cancel()
            closing = false
        }
        return closing
    }

    private fun startClose(confirmedIncognito: Boolean) {
        if (isClosing() || BlockPause.blockingOff()) return
        closing = true
        closingStartedAt = SystemClock.elapsedRealtime()

        // Way 1: Chrome's own "Close all Incognito tabs" notification.
        if (IncognitoNotificationListener.closeIncognitoTabs()) {
            toast("Closing incognito tabs")
            handler.postDelayed({
                if (chromeShowsIncognito()) closeWithMenus() else finishClose()
            }, DetectionRules.NOTIFICATION_VERIFY_MS)
            return
        }

        // Way 2: Chrome's menus, but only when incognito is definitely on screen.
        if (confirmedIncognito || chromeShowsIncognito()) {
            toast("Closing incognito tabs")
            closeWithMenus()
        } else {
            finishClose()
        }
    }

    private fun closeWithMenus() {
        tabCloser.start { ok ->
            if (ok) finishClose() else giveUp()
        }
    }

    /** Couldn't close it: say so and stop for a while instead of looping. */
    private fun giveUp() {
        BlockPause.pauseAfterFailure()
        val seconds = DetectionRules.FAILED_PAUSE_MS / 1000
        Toast.makeText(
            this,
            "Couldn't close the incognito tab. Please close it yourself. Blocking pauses for $seconds seconds.",
            Toast.LENGTH_LONG,
        ).show()
        finishClose()
    }

    private fun finishClose() {
        closing = false
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {
        // Nothing to stop: the service gives no spoken or haptic feedback.
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        isRunning = false
        super.onDestroy()
    }

    companion object {
        /** True while Android has the service switched on and connected. */
        @Volatile
        var isRunning = false
            private set
    }
}
