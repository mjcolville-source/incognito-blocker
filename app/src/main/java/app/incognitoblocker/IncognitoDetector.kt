package app.incognitoblocker

import android.view.accessibility.AccessibilityNodeInfo

/** Decides whether the Chrome screen on show is incognito, using [DetectionRules]. */
object IncognitoDetector {

    private const val WEB_VIEW_CLASS = "android.webkit.WebView"

    fun isIncognito(root: AccessibilityNodeInfo): Boolean {
        for (id in DetectionRules.incognitoViewIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (nodes.any { it.isVisibleToUser }) return true
        }
        for (text in DetectionRules.incognitoTexts) {
            val nodes = root.findAccessibilityNodeInfosByText(text)
            if (nodes.any { it.isVisibleToUser && !isInsideWebPage(it) }) return true
        }
        return false
    }

    /** True when the node is part of a web page rather than Chrome's own screens. */
    fun isInsideWebPage(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 60) {
            if (current.className?.toString() == WEB_VIEW_CLASS) return true
            current = current.parent
            depth++
        }
        return false
    }

    fun isWebView(node: AccessibilityNodeInfo): Boolean =
        node.className?.toString() == WEB_VIEW_CLASS

    /** True when a tap's text looks like "New Incognito tab" or "Open in Incognito tab". */
    fun isIncognitoMenuTap(tapText: String): Boolean {
        if (tapText.isBlank()) return false
        if (DetectionRules.ignoreMenuTexts.any { tapText.contains(it, ignoreCase = true) }) return false
        return DetectionRules.incognitoMenuTexts.any { tapText.contains(it, ignoreCase = true) }
    }
}
