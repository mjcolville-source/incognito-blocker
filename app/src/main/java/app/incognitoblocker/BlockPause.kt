package app.incognitoblocker

import android.os.SystemClock

/** Shared "stop for a while" switch, set when closing incognito fails. */
object BlockPause {
    @Volatile private var pausedUntil = 0L

    fun pauseAfterFailure() {
        pausedUntil = SystemClock.elapsedRealtime() + DetectionRules.FAILED_PAUSE_MS
    }

    fun isPaused(): Boolean = SystemClock.elapsedRealtime() < pausedUntil

    /** True when nothing should close incognito right now. */
    fun blockingOff(): Boolean = isPaused() || Inspector.isPausingBlocker()
}
