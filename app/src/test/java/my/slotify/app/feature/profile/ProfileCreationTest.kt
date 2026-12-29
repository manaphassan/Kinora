package my.slotify.app.feature.profile

import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class ProfileCreationTest {
    @Test
    fun onlyExactParentSessionsCanWrite() {
        assertTrue(isProfileParent("parent:1"))
        assertTrue(isProfileParent("parent:2"))
        for (session in listOf(null, "", "child:1", "parent:3", "parent:10", "parent:2 ")) {
            assertFalse(isProfileParent(session))
        }
    }

    @Test
    fun nameIsRequiredAndIdentityIsIndependentOfName() {
        assertNull(newChild(" \t "))
        val child = requireNotNull(newChild("  Ali  "))
        assertEquals("Ali", child.fullName)
        assertEquals(child.fullName, child.nickname)
        assertEquals(0, child.starCoinsBalance)
        assertEquals(0L, child.dailyCanteenBudgetSen)
        assertEquals(child.id, UUID.fromString(child.id).toString())
        assertEquals(child.id, child.copy(fullName = "Ali B").id)
        assertNotEquals(child.id, newChild("Ali")?.id)
    }
}
