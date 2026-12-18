package app.incognitoblocker

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Keeps the PIN as a salted hash in the app's private storage. The PIN itself is
 * never stored, and nothing leaves the phone.
 */
object PinStore {

    private const val PREFS = "pin_store"
    private const val KEY_SALT = "salt"
    private const val KEY_HASH = "hash"
    private const val ITERATIONS = 20_000

    @Volatile private var unlockedUntil = 0L
    @Volatile private var wrongCount = 0
    @Volatile private var waitUntil = 0L

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasPin(context: Context): Boolean = prefs(context).contains(KEY_HASH)

    fun setPin(context: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(context).edit()
            .putString(KEY_SALT, encode(salt))
            .putString(KEY_HASH, encode(hash(pin, salt)))
            .apply()
    }

    /** Checks a PIN, counting wrong ones. Call [secondsToWait] first. */
    fun check(context: Context, pin: String): Boolean {
        val p = prefs(context)
        val salt = decode(p.getString(KEY_SALT, null) ?: return false)
        val stored = decode(p.getString(KEY_HASH, null) ?: return false)
        val ok = MessageDigest.isEqual(stored, hash(pin, salt))
        if (ok) {
            wrongCount = 0
        } else {
            wrongCount++
            if (wrongCount >= GuardRules.MAX_WRONG_PINS) {
                wrongCount = 0
                waitUntil = SystemClock.elapsedRealtime() + GuardRules.WRONG_PIN_WAIT_MS
            }
        }
        return ok
    }

    fun secondsToWait(): Long {
        val left = waitUntil - SystemClock.elapsedRealtime()
        return if (left > 0) (left + 999) / 1000 else 0
    }

    fun unlock() {
        unlockedUntil = SystemClock.elapsedRealtime() + GuardRules.UNLOCK_GRACE_MS
    }

    fun lock() {
        unlockedUntil = 0L
    }

    fun isUnlocked(): Boolean = SystemClock.elapsedRealtime() < unlockedUntil

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)
}
