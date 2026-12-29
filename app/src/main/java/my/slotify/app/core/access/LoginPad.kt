package my.slotify.app.core.access

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import my.slotify.app.core.security.PinHasher

internal enum class PinStep { LOGIN, LEGACY, NEW, CONFIRM }
internal enum class PinAction { INCOMPLETE, ADVANCED, MISMATCH, SUBMIT }

/** Ephemeral input only. Authentication and rate limiting remain in PinAccess. */
internal class LoginPad(creating: Boolean, legacy: Boolean) {
    private val first = when {
        legacy -> PinStep.LEGACY
        creating -> PinStep.NEW
        else -> PinStep.LOGIN
    }
    var step by mutableStateOf(first)
        private set
    var digits by mutableStateOf("")
        private set
    var proof: String? = null
        private set
    private var original = ""
    val ready get() = PinHasher.isValidPin(digits)

    fun enter(digit: Char) {
        if (digit in '0'..'9' && digits.length < 6) digits += digit
    }

    fun clear() {
        digits = ""
    }

    fun delete() {
        digits = digits.dropLast(1)
    }

    fun reset() {
        clear()
        step = first
        original = ""
        proof = null
    }

    fun next(): PinAction {
        if (!ready) return PinAction.INCOMPLETE
        when (step) {
            PinStep.LOGIN -> return PinAction.SUBMIT
            PinStep.LEGACY -> {
                proof = digits
                step = PinStep.NEW
            }

            PinStep.NEW -> {
                original = digits
                step = PinStep.CONFIRM
            }

            PinStep.CONFIRM -> {
                if (digits == original) return PinAction.SUBMIT
                original = ""
                clear()
                step = PinStep.NEW
                return PinAction.MISMATCH
            }
        }
        clear()
        return PinAction.ADVANCED
    }
}
