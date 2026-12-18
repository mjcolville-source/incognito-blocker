package app.incognitoblocker

import android.view.accessibility.AccessibilityNodeInfo

/** Decides whether a Settings screen is one where the blocker could be switched off. */
object GuardDetector {

    fun needsPin(root: AccessibilityNodeInfo): Boolean {
        if (GuardRules.pageTextsAlone.any { shows(root, it) }) return true
        if (!shows(root, GuardRules.APP_NAME)) return false
        return GuardRules.pageTextsWithName.any { shows(root, it) }
    }

    private fun shows(root: AccessibilityNodeInfo, text: String): Boolean =
        root.findAccessibilityNodeInfosByText(text).any { it.isVisibleToUser }
}
