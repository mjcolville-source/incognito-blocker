package app.incognitoblocker

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Watches Chrome only (see res/xml/accessibility_service_config.xml).
 * When an incognito tab shows, it presses Back until Chrome is on a normal tab,
 * and goes to the home screen if that doesn't work.
 *
 * No network, no files, no logging. It sleeps between Chrome's events.
 */
class IncognitoBlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    private var checkPending = false
    private var blocking = false
    private var backPresses = 0

    private val checkRunnable = Runnable {
        checkPending = false
        checkNow()
    }

    private val menuTapRunnable = Runnable { startBlock() }

    override fun onServiceConnected() {
        super.onServiceConnected()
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
        if (blocking || Inspector.isPausingBlocker()) return
        if (chromeShowsIncognito()) startBlock()
    }

    private fun chromeShowsIncognito(): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString() ?: return false
        if (pkg !in DetectionRules.chromePackages) return false
        return IncognitoDetector.isIncognito(root)
    }

    /** Presses Back once, then again while incognito still shows. */
    private fun startBlock() {
        if (blocking || Inspector.isPausingBlocker()) return
        blocking = true
        backPresses = 0
        Toast.makeText(this, "Incognito is blocked", Toast.LENGTH_SHORT).show()
        pressBackStep()
    }

    private fun pressBackStep() {
        if (backPresses >= DetectionRules.MAX_BACK_PRESSES) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            finishBlock()
            return
        }
        performGlobalAction(GLOBAL_ACTION_BACK)
        backPresses++
        handler.postDelayed({
            if (chromeShowsIncognito()) pressBackStep() else finishBlock()
        }, DetectionRules.BACK_PRESS_GAP_MS)
    }

    private fun finishBlock() {
        blocking = false
        backPresses = 0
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
