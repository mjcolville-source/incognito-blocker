package app.incognitoblocker

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Optional, switched on under Notification access.
 *
 * Chrome posts a "Close all Incognito tabs" notification whenever an incognito tab
 * is open. This taps it for you, so Chrome closes every incognito tab itself.
 * Android hands every notification to a listener; this one ignores all but
 * Chrome's incognito one, and stores nothing.
 */
class IncognitoNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        instance = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || !isIncognitoNotification(sbn)) return
        if (BlockPause.blockingOff()) return
        // Chrome only shows this while incognito tabs are open, so close them now.
        tap(sbn)
    }

    private fun tap(sbn: StatusBarNotification): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTap < 3_000L) return true // already tapped moments ago
        val intent = closeIntent(sbn.notification) ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= 34) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
                intent.send(this, 0, null, null, null, null, options)
            } else {
                intent.send()
            }
            lastTap = now
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }

    /** Prefers a "Close" button on the notification, else the notification itself. */
    private fun closeIntent(notification: Notification): PendingIntent? {
        notification.actions?.forEach { action ->
            if (action.title?.toString()?.contains("close", ignoreCase = true) == true) {
                return action.actionIntent
            }
        }
        return notification.contentIntent
    }

    companion object {
        @Volatile private var instance: IncognitoNotificationListener? = null
        @Volatile private var lastTap = 0L

        fun isConnected(): Boolean = instance != null

        /** Taps Chrome's incognito notification if it's showing. False if it can't. */
        fun closeIncognitoTabs(): Boolean {
            val listener = instance ?: return false
            val active = try {
                listener.activeNotifications
            } catch (e: RuntimeException) {
                null
            } ?: return false
            val sbn = active.firstOrNull { isIncognitoNotification(it) } ?: return false
            return listener.tap(sbn)
        }

        fun isIncognitoNotification(sbn: StatusBarNotification): Boolean {
            if (sbn.packageName !in DetectionRules.chromePackages) return false
            val n = sbn.notification ?: return false
            val channel = n.channelId
            if (channel != null && DetectionRules.incognitoNotificationChannelIds.any { channel == it }) return true
            val title = n.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = n.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            return DetectionRules.incognitoNotificationTexts.any {
                title.contains(it, ignoreCase = true) || text.contains(it, ignoreCase = true)
            }
        }
    }
}
