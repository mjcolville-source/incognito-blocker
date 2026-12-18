package app.incognitoblocker

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * The PIN screen. Three uses:
 * - MODE_SET: choose a PIN (first run, or Change PIN)
 * - MODE_UNLOCK: open the app
 * - MODE_GUARD: shown over a Settings page that could switch the blocker off
 *   (see [GuardPinActivity]). Back takes you to the home screen.
 */
open class PinActivity : Activity() {

    private lateinit var mode: String
    private lateinit var titleView: TextView
    private lateinit var messageView: TextView
    private lateinit var input: EditText
    private var firstEntry: String? = null

    protected open fun defaultMode(): String = MODE_UNLOCK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: defaultMode()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)

        val pad = dp(24)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, dp(64), pad, pad)
            fitsSystemWindows = true
        }

        titleView = TextView(this).apply {
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        column.addView(titleView)

        messageView = TextView(this).apply {
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }
        column.addView(messageView)

        input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
            gravity = Gravity.CENTER
            textSize = 24f
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submit()
                    true
                } else {
                    false
                }
            }
        }
        column.addView(input, LinearLayout.LayoutParams(dp(220), LinearLayout.LayoutParams.WRAP_CONTENT))

        column.addView(Button(this).apply {
            text = "OK"
            isAllCaps = false
            setOnClickListener { submit() }
        })

        setContentView(column)
        showPrompt()
        input.requestFocus()
    }

    private fun showPrompt(message: String = "") {
        titleView.text = when (mode) {
            MODE_SET -> if (firstEntry == null) "Choose a PIN" else "Enter the PIN again"
            MODE_GUARD -> "PIN needed for this page"
            else -> "Enter your PIN"
        }
        messageView.text = message.ifEmpty {
            when (mode) {
                MODE_SET -> if (firstEntry == null) "4 to 8 digits. You'll need it to open this app or change its settings." else ""
                MODE_GUARD -> "This page could switch off Incognito Blocker."
                else -> ""
            }
        }
        input.setText("")
    }

    private fun submit() {
        val pin = input.text.toString()
        if (mode == MODE_SET) {
            submitNewPin(pin)
        } else {
            submitCheck(pin)
        }
    }

    private fun submitNewPin(pin: String) {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
            showPrompt("Use 4 to 8 digits.")
            return
        }
        val first = firstEntry
        if (first == null) {
            firstEntry = pin
            showPrompt()
            return
        }
        if (first != pin) {
            firstEntry = null
            showPrompt("Those didn't match. Try again.")
            return
        }
        PinStore.setPin(this, pin)
        PinStore.unlock()
        Toast.makeText(this, "PIN saved", Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }

    private fun submitCheck(pin: String) {
        val wait = PinStore.secondsToWait()
        if (wait > 0) {
            showPrompt("Too many wrong PINs. Try again in $wait seconds.")
            return
        }
        if (PinStore.check(this, pin)) {
            PinStore.unlock()
            setResult(RESULT_OK)
            finish()
        } else {
            val after = PinStore.secondsToWait()
            showPrompt(if (after > 0) "Too many wrong PINs. Try again in $after seconds." else "Wrong PIN.")
        }
    }

    @Deprecated("Still called on all supported Android versions")
    override fun onBackPressed() {
        if (mode == MODE_GUARD) {
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        setResult(RESULT_CANCELED)
        finish()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_SET = "set"
        const val MODE_UNLOCK = "unlock"
        const val MODE_GUARD = "guard"
    }
}

/** The PIN screen shown over Settings. Its own task, so finishing returns to Settings. */
class GuardPinActivity : PinActivity() {
    override fun defaultMode(): String = PinActivity.MODE_GUARD
}
