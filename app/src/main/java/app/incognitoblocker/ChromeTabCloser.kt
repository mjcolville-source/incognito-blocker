package app.incognitoblocker

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Closes incognito tabs by working Chrome's own menus:
 * tab switcher, then the three-dot menu, then "Close all Incognito tabs",
 * then Chrome's "Close all?" check if it shows one.
 *
 * Only started when Chrome is showing incognito, and the close item must name
 * incognito, so normal tabs are never touched.
 */
class ChromeTabCloser(
    private val service: AccessibilityService,
    private val handler: Handler,
) {
    private var onDone: ((Boolean) -> Unit)? = null

    private val steps: List<() -> Boolean> = listOf(
        ::openTabSwitcher,
        ::openMenu,
        ::tapCloseIncognito,
        ::confirmIfAsked,
    )

    fun start(done: (Boolean) -> Unit) {
        onDone = done
        runStep(0, 0)
    }

    fun cancel() {
        onDone = null
    }

    private fun runStep(index: Int, attempt: Int) {
        if (onDone == null) return
        if (index >= steps.size) {
            finish(!stillIncognito())
            return
        }
        when {
            steps[index]() ->
                handler.postDelayed({ runStep(index + 1, 0) }, DetectionRules.UI_STEP_GAP_MS)
            attempt + 1 < DetectionRules.UI_STEP_TRIES ->
                handler.postDelayed({ runStep(index, attempt + 1) }, DetectionRules.UI_STEP_GAP_MS)
            else -> finish(false)
        }
    }

    private fun finish(ok: Boolean) {
        val done = onDone ?: return
        onDone = null
        done(ok)
    }

    // ------------------------------------------------------------ steps

    private fun openTabSwitcher(): Boolean {
        // Already in the tab switcher with the close item showing? Skip ahead.
        if (findCloseItem() != null) return true
        val button = findById(DetectionRules.tabSwitcherButtonIds)
            ?: findByDescription(DetectionRules.tabSwitcherButtonDescriptions)
            ?: return false
        return click(button)
    }

    private fun openMenu(): Boolean {
        if (findCloseItem() != null) return true
        val button = findById(DetectionRules.menuButtonIds)
            ?: findByDescription(DetectionRules.menuButtonDescriptions)
            ?: return false
        return click(button)
    }

    private fun tapCloseIncognito(): Boolean {
        val item = findCloseItem() ?: return false
        return click(item)
    }

    private fun confirmIfAsked(): Boolean {
        if (!stillIncognito()) return true
        val button = findExactText(DetectionRules.confirmCloseButtonTexts) ?: return false
        return click(button)
    }

    // ------------------------------------------------------------ helpers

    private fun stillIncognito(): Boolean =
        chromeRoots().any { IncognitoDetector.isIncognito(it) }

    /** Chrome's windows, including pop-up menus and dialogs. */
    private fun chromeRoots(): List<AccessibilityNodeInfo> {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        try {
            for (window in service.windows) {
                val root = window.root ?: continue
                if (root.packageName?.toString() in DetectionRules.chromePackages) roots += root
            }
        } catch (e: RuntimeException) {
            // Fall back to the active window below.
        }
        if (roots.isEmpty()) {
            service.rootInActiveWindow?.let {
                if (it.packageName?.toString() in DetectionRules.chromePackages) roots += it
            }
        }
        return roots
    }

    private fun findCloseItem(): AccessibilityNodeInfo? {
        for (root in chromeRoots()) {
            for (text in DetectionRules.closeIncognitoItemTexts) {
                val match = root.findAccessibilityNodeInfosByText(text).firstOrNull {
                    it.isVisibleToUser && !IncognitoDetector.isInsideWebPage(it)
                }
                if (match != null) return match
            }
        }
        return null
    }

    private fun findById(ids: List<String>): AccessibilityNodeInfo? {
        for (root in chromeRoots()) {
            for (id in ids) {
                val match = root.findAccessibilityNodeInfosByViewId(id).firstOrNull { it.isVisibleToUser }
                if (match != null) return match
            }
        }
        return null
    }

    private fun findByDescription(texts: List<String>): AccessibilityNodeInfo? {
        for (root in chromeRoots()) {
            for (text in texts) {
                val match = root.findAccessibilityNodeInfosByText(text).firstOrNull {
                    it.isVisibleToUser &&
                        !IncognitoDetector.isInsideWebPage(it) &&
                        it.contentDescription?.toString()?.contains(text, ignoreCase = true) == true
                }
                if (match != null) return match
            }
        }
        return null
    }

    private fun findExactText(texts: List<String>): AccessibilityNodeInfo? {
        for (root in chromeRoots()) {
            for (text in texts) {
                val match = root.findAccessibilityNodeInfosByText(text).firstOrNull {
                    it.isVisibleToUser &&
                        !IncognitoDetector.isInsideWebPage(it) &&
                        it.text?.toString()?.trim().equals(text, ignoreCase = true)
                }
                if (match != null) return match
            }
        }
        return null
    }

    /** Clicks the node, or the nearest parent that takes clicks. */
    private fun click(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            current = current.parent
            depth++
        }
        return false
    }
}
