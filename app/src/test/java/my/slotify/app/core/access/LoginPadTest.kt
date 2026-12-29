package my.slotify.app.core.access

import org.junit.Assert.*
import org.junit.Test

class LoginPadTest {
    @Test
    fun digitsAreBoundedAndNeverAutoSubmit() {
        val pad = LoginPad(creating = false, legacy = false)
        pad.enter('x')
        assertEquals(0, pad.digits.length)
        "0123456".forEach(pad::enter)
        assertEquals("012345", pad.digits)
        assertEquals(PinStep.LOGIN, pad.step)
        pad.delete()
        assertEquals("01234", pad.digits)
        assertEquals(PinAction.SUBMIT, pad.next())
        pad.clear()
        assertFalse(pad.ready)
        assertEquals(PinAction.INCOMPLETE, pad.next())
    }

    @Test
    fun setupRequiresConfirmationAndMismatchClearsNewPin() {
        val pad = LoginPad(creating = true, legacy = false)
        "1234".forEach(pad::enter)
        assertEquals(PinAction.ADVANCED, pad.next())
        assertEquals(PinStep.CONFIRM, pad.step)
        assertTrue(pad.digits.isEmpty())
        "4321".forEach(pad::enter)
        assertEquals(PinAction.MISMATCH, pad.next())
        assertEquals(PinStep.NEW, pad.step)
        assertTrue(pad.digits.isEmpty())
    }

    @Test
    fun legacyProofIsKeptOnlyUntilReset() {
        val pad = LoginPad(creating = true, legacy = true)
        assertEquals(PinStep.LEGACY, pad.step)
        "4321".forEach(pad::enter)
        assertEquals(PinAction.ADVANCED, pad.next())
        "654321".forEach(pad::enter)
        assertEquals(PinAction.ADVANCED, pad.next())
        "654321".forEach(pad::enter)
        assertEquals(PinAction.SUBMIT, pad.next())
        assertEquals("4321", pad.proof)
        pad.reset()
        assertNull(pad.proof)
        assertTrue(pad.digits.isEmpty())
        assertEquals(PinStep.LEGACY, pad.step)
    }
}
