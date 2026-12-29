package my.slotify.app.core.access

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import my.slotify.app.core.access.AccessResult.*
import my.slotify.app.core.security.PinHasher
import my.slotify.app.core.security.PinManager
import my.slotify.app.core.security.PinResult

sealed interface AccessResult {
    data object Success : AccessResult
    data object InvalidId : AccessResult
    data object InvalidPin : AccessResult
    data object ExistingPinRequired : AccessResult
    data object ParentRequired : AccessResult
    data object AlreadyEnrolled : AccessResult
    data object NotEnrolled : AccessResult
    data class Incorrect(val attemptsBeforeLockout: Int) : AccessResult
    data class LockedOut(val remainingMs: Long) : AccessResult
    data object Unavailable : AccessResult
    data object Interrupted : AccessResult
}

private val Context.accessStore by preferencesDataStore(name = "slotify_access")

/** One process-local session. Only setupPrimary and verify unlock; lock on background or handoff. */
class PinAccess internal constructor(
    private val store: DataStore<Preferences>,
    private val existingPinSet: () -> Boolean,
    private val verifyExisting: (String) -> PinResult,
    private val now: () -> Long,
) {
    companion object {
        const val PRIMARY = "parent:1"
        const val SECONDARY = "parent:2"
        private val child = Regex("child:[A-Za-z0-9_-]{1,128}")
        private var instance: PinAccess? = null

        @Synchronized
        fun get(context: Context): PinAccess {
            val app = context.applicationContext
            return instance ?: PinAccess(
                app.accessStore,
                { PinManager.isPinSet(app) },
                { PinManager.verifyPin(app, it) },
                System::currentTimeMillis,
            ).also { instance = it }
        }
    }

    private val active = MutableStateFlow<String?>(null)
    val session = active.asStateFlow()
    private val operations = Mutex()
    @Volatile
    private var generation = 0L

    @Synchronized
    fun lock() {
        generation++
        active.value = null
    }

    private fun String?.isParent() = this == PRIMARY || this == SECONDARY
    private fun valid(id: String) = id.isParent() || child.matches(id)

    /** Presence only, never authorization. Read errors propagate rather than indicating first use. */
    suspend fun isEnrolled(id: String): Boolean = valid(id) && store.data.first().contains(stringPreferencesKey(id))

    suspend fun setupPrimary(newPin: String, existingPin: String? = null): AccessResult =
        update(PRIMARY, unlock = true) { prefs, key ->
            if (prefs.contains(key)) return@update AlreadyEnrolled
            if (prefs.asMap().isNotEmpty()) return@update Unavailable
            if (!PinHasher.isValidPin(newPin)) return@update InvalidPin
            val record = Credential.create(newPin)
            if (existingPinSet()) {
                if (existingPin == null) return@update ExistingPinRequired
                if (!PinHasher.isValidPin(existingPin)) return@update InvalidPin
                when (val proof = verifyExisting(existingPin)) {
                    PinResult.Success -> Unit
                    is PinResult.Incorrect -> return@update Incorrect(proof.attemptsBeforeLockout)
                    is PinResult.LockedOut -> return@update LockedOut(proof.remainingMs)
                    else -> return@update Unavailable
                }
            }
            prefs[key] = record.encode()
            Success
        }

    suspend fun enroll(id: String, pin: String): AccessResult = setManaged(id, pin, reset = false)
    suspend fun reset(id: String, newPin: String): AccessResult = setManaged(id, newPin, reset = true)

    private suspend fun setManaged(id: String, pin: String, reset: Boolean) = update(id, unlock = false) { prefs, key ->
        if (!active.value.isParent()) return@update ParentRequired
        if (prefs.contains(key) != reset) return@update if (reset) NotEnrolled else AlreadyEnrolled
        if (!PinHasher.isValidPin(pin)) return@update InvalidPin
        prefs[key] = Credential.create(pin).encode()
        Success
    }

    /** A failed switch leaves no previous identity active. */
    suspend fun verify(id: String, pin: String): AccessResult = update(id, unlock = true) { prefs, key ->
        val record = Credential.decode(prefs[key] ?: return@update NotEnrolled)
        val remaining = record.until - now()
        if (remaining > 0) return@update LockedOut(remaining)
        if (!PinHasher.isValidPin(pin)) return@update InvalidPin
        if (PinHasher.matches(pin, record.salt, record.hash, record.iterations)) {
            prefs[key] = record.copy(failures = 0, until = 0).encode()
            Success
        } else {
            val failed = record.failures + 1
            val delay = PinHasher.lockoutDurationMs(failed)
            prefs[key] = record.copy(failures = failed, until = if (delay > 0) now() + delay else 0).encode()
            if (delay > 0) LockedOut(delay) else Incorrect(3 - failed % 3)
        }
    }

    private suspend fun update(
        id: String,
        unlock: Boolean,
        action: (MutablePreferences, Preferences.Key<String>) -> AccessResult,
    ): AccessResult {
        val ticket = generation
        return operations.withLock {
            synchronized(this) {
                if (ticket != generation) return@withLock Interrupted
                if (unlock) active.value = null
            }
            if (!valid(id)) return@withLock InvalidId
            var result: AccessResult = Unavailable
            try {
                store.edit { prefs ->
                    if (ticket != generation) return@edit
                    result = withContext(Dispatchers.Default) { action(prefs, stringPreferencesKey(id)) }
                    // Abort an uncommitted credential change on handoff, but retain failed attempts.
                    if (ticket != generation && result == Success) throw SessionChanged()
                }
            } catch (_: SessionChanged) {
                return@withLock Interrupted
            } catch (_: IOException) {
                return@withLock Unavailable
            } catch (_: GeneralSecurityException) {
                return@withLock Unavailable
            } catch (_: IllegalArgumentException) {
                return@withLock Unavailable
            } catch (_: ClassCastException) {
                return@withLock Unavailable
            }
            synchronized(this) {
                if (ticket != generation) return@withLock Interrupted
                if (unlock && result == Success) {
                    generation++
                    active.value = id
                }
                result
            }
        }
    }

    private class SessionChanged : Exception()
}

private data class Credential(
    val salt: ByteArray,
    val hash: ByteArray,
    val iterations: Int,
    val failures: Int = 0,
    val until: Long = 0,
) {
    fun encode() = "${PinHasher.encode(salt)}:${PinHasher.encode(hash)}:$iterations:$failures:$until"

    companion object {
        fun create(pin: String): Credential {
            val salt = PinHasher.newSalt()
            return Credential(salt, PinHasher.hash(pin, salt), PinHasher.ITERATIONS)
        }

        fun decode(value: String): Credential {
            val fields = value.split(':')
            require(fields.size == 5)
            val (salt, hash, iterations, failures, until) = fields
            return Credential(
                PinHasher.decode(salt),
                PinHasher.decode(hash),
                iterations.toInt(),
                failures.toInt(),
                until.toLong()
            ).also {
                require(it.salt.size == 16 && it.hash.size == 32 && it.iterations in 60_000..2_000_000)
                require(it.failures in 0 until Int.MAX_VALUE && it.until >= 0)
            }
        }
    }
}
