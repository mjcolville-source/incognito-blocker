package app.incognitoblocker

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * One screen: whether the blocker is on, shortcuts to the settings it needs,
 * and the "Check what Chrome shows" helper for updating the detection rules.
 *
 * A PIN lock for turning things off can be added later as a separate screen
 * that this activity opens first.
 */
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var notifyStatusView: TextView
    private lateinit var snapshotView: TextView
    private lateinit var copyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = dp(20)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        statusView = TextView(this).apply {
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
        }
        column.addView(statusView)

        column.addView(body(
            "This app watches Chrome only. When an incognito tab opens, it closes your " +
                "incognito tabs and leaves you on a normal tab. It has no internet access and keeps no record."
        ))

        column.addView(button("Open accessibility settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            column.addView(body(
                "Android 13 or later: if the switch is greyed out, open App info, tap the " +
                    "three-dot menu, then Allow restricted settings."
            ))
        }
        column.addView(button("Open App info") {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", packageName, null))
            )
        })

        column.addView(heading("Closing tabs reliably"))
        notifyStatusView = TextView(this).apply {
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(8), 0, 0)
        }
        column.addView(notifyStatusView)
        column.addView(body(
            "Recommended: turn on notification access for Incognito Blocker. Chrome shows a " +
                "\"Close all Incognito tabs\" notification, and the app taps it for you. Chrome's " +
                "notifications must be allowed. Without this, the app works Chrome's tab menu instead."
        ))
        column.addView(button("Open notification access settings") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })

        column.addView(heading("Check what Chrome shows"))
        column.addView(body(
            "Use this if a Chrome update stops the blocker working. Tap the button, then " +
                "within 15 seconds open the Chrome screen you want to check (for example a new " +
                "incognito tab). Blocking pauses until the snapshot is taken. Come back here to see it."
        ))
        column.addView(button("Capture a Chrome screen in 15 seconds") {
            Inspector.arm()
            Toast.makeText(this, "Open Chrome now", Toast.LENGTH_SHORT).show()
            refresh()
        })

        snapshotView = TextView(this).apply {
            setTextIsSelectable(true)
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setPadding(0, dp(12), 0, dp(12))
        }
        column.addView(snapshotView)

        copyButton = button("Copy snapshot") {
            val text = Inspector.lastSnapshot ?: return@button
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Chrome snapshot", text))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
        column.addView(copyButton)

        column.addView(heading("PIN"))
        column.addView(body(
            "The PIN is needed to open this app and to open the Settings pages that could " +
                "switch it off, force-stop it or uninstall it. After you enter it, those stay " +
                "open for 3 minutes."
        ))
        column.addView(button("Change PIN") {
            startActivity(
                Intent(this, PinActivity::class.java)
                    .putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_SET)
            )
        })
        column.addView(button("Lock now") {
            PinStore.lock()
            finish()
        })

        column.addView(body("Version " + appVersion()))

        setContentView(ScrollView(this).apply { addView(column) })
    }

    private var askingForPin = false

    override fun onResume() {
        super.onResume()
        // The app opens only with the PIN (or straight after choosing one).
        if (!askingForPin) {
            val mode = when {
                !PinStore.hasPin(this) -> PinActivity.MODE_SET
                !PinStore.isUnlocked() -> PinActivity.MODE_UNLOCK
                else -> null
            }
            if (mode != null) {
                askingForPin = true
                startActivityForResult(
                    Intent(this, PinActivity::class.java).putExtra(PinActivity.EXTRA_MODE, mode),
                    REQUEST_PIN,
                )
                return
            }
        }
        refresh()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PIN) {
            askingForPin = false
            if (resultCode != RESULT_OK) finish()
        }
    }

    private fun refresh() {
        val on = isServiceEnabled()
        statusView.text = if (on) "Blocker is on" else "Blocker is off"
        statusView.setTextColor(if (on) Color.rgb(0x1B, 0x7F, 0x3A) else Color.rgb(0xB3, 0x26, 0x1E))

        val notifyOn = isNotificationAccessOn()
        notifyStatusView.text = if (notifyOn) "Notification access is on" else "Notification access is off"
        notifyStatusView.setTextColor(if (notifyOn) Color.rgb(0x1B, 0x7F, 0x3A) else Color.rgb(0x8A, 0x5A, 0x00))

        val snapshot = Inspector.lastSnapshot
        snapshotView.text = when {
            Inspector.isWaiting() -> "Waiting for Chrome…"
            snapshot != null -> snapshot
            else -> ""
        }
        copyButton.visibility = if (snapshot != null) View.VISIBLE else View.GONE
    }

    /** Reads Android's own list of switched-on accessibility services. */
    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val me = ComponentName(this, IncognitoBlockerService::class.java)
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it) == me
        }
    }

    /** Reads Android's own list of apps with notification access. */
    private fun isNotificationAccessOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?: return false
        val me = ComponentName(this, IncognitoNotificationListener::class.java)
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it) == me
        }
    }

    private fun appVersion(): String =
        try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }

    private fun heading(text: String) = TextView(this).apply {
        this.text = text
        textSize = 18f
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(28), 0, dp(4))
    }

    private fun body(text: String) = TextView(this).apply {
        this.text = text
        textSize = 15f
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun button(label: String, onTap: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onTap() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_PIN = 1
    }
}
