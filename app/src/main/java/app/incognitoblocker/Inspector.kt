package app.incognitoblocker

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo

/**
 * "Check what Chrome shows": takes one snapshot of the view IDs and text on
 * Chrome's own screen, so the detection rules can be updated after a Chrome change.
 *
 * The snapshot is kept in memory only, until you close the app or take another.
 * Web page content is skipped. Blocking pauses only until the snapshot is taken
 * (at most CAPTURE_DELAY_MS + CAPTURE_WINDOW_MS), then a normal check runs at once.
 */
object Inspector {

    private const val MAX_NODES = 600
    private const val MAX_LINES = 250

    @Volatile private var captureAt = 0L
    @Volatile private var giveUpAt = 0L
    @Volatile var lastSnapshot: String? = null
        private set

    fun arm() {
        val now = SystemClock.elapsedRealtime()
        captureAt = now + DetectionRules.CAPTURE_DELAY_MS
        giveUpAt = captureAt + DetectionRules.CAPTURE_WINDOW_MS
        lastSnapshot = null
    }

    fun isWaiting(): Boolean {
        if (captureAt == 0L) return false
        if (SystemClock.elapsedRealtime() > giveUpAt) {
            captureAt = 0L
            return false
        }
        return true
    }

    /** Blocking pauses while a capture is waiting, so the incognito screen can be captured. */
    fun isPausingBlocker(): Boolean = isWaiting()

    fun shouldCaptureNow(): Boolean =
        isWaiting() && SystemClock.elapsedRealtime() >= captureAt

    fun capture(root: AccessibilityNodeInfo?) {
        captureAt = 0L
        lastSnapshot = if (root == null) {
            "Chrome's screen couldn't be read. Try again."
        } else {
            describe(root)
        }
    }

    private fun describe(root: AccessibilityNodeInfo): String {
        val lines = mutableListOf<String>()
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)
        var visited = 0

        while (stack.isNotEmpty() && visited < MAX_NODES && lines.size < MAX_LINES) {
            val (node, depth) = stack.removeLast()
            visited++

            if (IncognitoDetector.isWebView(node)) {
                lines += "  ".repeat(depth) + "[web page content skipped]"
                continue
            }

            val id = node.viewIdResourceName
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            if (id != null || text.isNotEmpty() || desc.isNotEmpty()) {
                val parts = mutableListOf<String>()
                parts += "id=" + (id ?: "-")
                if (text.isNotEmpty()) parts += "text=\"" + text.take(80) + "\""
                if (desc.isNotEmpty()) parts += "desc=\"" + desc.take(80) + "\""
                if (!node.isVisibleToUser) parts += "(hidden)"
                lines += "  ".repeat(depth.coerceAtMost(10)) + parts.joinToString("  ")
            }

            // Push children in reverse so they come out in screen order.
            for (i in node.childCount - 1 downTo 0) {
                val child = node.getChild(i) ?: continue
                stack.addLast(child to depth + 1)
            }
        }

        if (lines.isEmpty()) return "Nothing readable on Chrome's screen."
        val header = "Chrome screen snapshot (" + lines.size + " items)"
        return header + "\n" + lines.joinToString("\n")
    }
}
