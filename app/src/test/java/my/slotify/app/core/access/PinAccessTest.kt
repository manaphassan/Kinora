package my.slotify.app.core.access

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import my.slotify.app.core.access.AccessResult.*
import my.slotify.app.core.security.PinResult
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PinAccessTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = PreferenceDataStoreFactory.create(scope = scope) {
        folder.root.resolve("access.preferences_pb")
    }
    private var now = 1000L
    private var configured = false
    private var verifyExisting: (String) -> PinResult = { error("Unexpected legacy check") }
    private fun open() = PinAccess(store, { configured }, { verifyExisting(it) }, { now })
    private val access = open()
    private val owner = "parent:1"
    private val second = "parent:2"
    private val child = "child:student-1"

    @After
    fun close() = scope.cancel()

    @Test
    fun existingPinMustSucceedEvenWhenVerifierReportsMissingData() = runBlocking {
        configured = true
        verifyExisting = { error("Missing proof must not be submitted") }
        assertEquals(ExistingPinRequired, access.setupPrimary("1234"))
        assertEquals(ParentRequired, access.enroll(owner, "1234"))
        assertEquals(ParentRequired, access.reset(owner, "1234"))
        verifyExisting = { PinResult.NotSet }
        assertEquals(Unavailable, access.setupPrimary("1234", "4321"))
        verifyExisting = { PinResult.Incorrect(1) }
        assertEquals(Incorrect(1), access.setupPrimary("1234", "0000"))
        verifyExisting = { PinResult.LockedOut(500) }
        assertEquals(LockedOut(500), access.setupPrimary("1234", "4321"))
        assertFalse(access.isEnrolled(owner))
        assertNull(access.session.value)
        verifyExisting = { if (it == "4321") PinResult.Success else PinResult.Incorrect(2) }
        assertEquals(Success, access.setupPrimary("1234", "4321"))
        assertEquals(owner, access.session.value)
        access.lock()
        assertEquals(AlreadyEnrolled, access.setupPrimary("9999", "4321"))
        assertEquals(Incorrect(2), access.verify(owner, "4321"))
        assertNull(access.session.value)
        assertEquals(Success, access.verify(owner, "1234"))
    }

    @Test
    fun onlyParentsManagePinsAndSwitchingNeverRetainsParentAuthority() = runBlocking {
        assertEquals(ParentRequired, access.enroll(second, "5678"))
        assertEquals(ParentRequired, access.enroll(child, "0123"))
        assertEquals(Success, access.setupPrimary("1234"))
        assertEquals(NotEnrolled, access.reset(child, "1111"))
        assertEquals(Success, access.enroll(second, "5678"))
        assertEquals(Success, access.enroll(child, "0123"))
        assertEquals(AlreadyEnrolled, access.enroll(child, "2222"))
        assertEquals(owner, access.session.value)
        assertEquals(Success, access.verify(child, "0123"))
        assertEquals(child, access.session.value)
        assertEquals(ParentRequired, access.enroll("child:2", "3333"))
        assertEquals(ParentRequired, access.reset(owner, "2222"))
        assertEquals(ParentRequired, access.reset(child, "2222"))
        assertEquals(Success, access.verify(second, "5678"))
        assertEquals(Success, access.reset(child, "2222"))
        access.lock()
        assertNull(access.session.value)
        assertEquals(ParentRequired, access.reset(child, "3333"))
        assertEquals(Incorrect(2), access.verify(child, "0123"))
        assertEquals(Success, access.verify(child, "2222"))
    }

    @Test
    fun throttlingSurvivesReopeningAndIsScopedToIdentity() = runBlocking {
        access.setupPrimary("1234")
        access.enroll(child, "2345")
        assertEquals(Incorrect(2), access.verify(owner, "2345"))
        assertNull(access.session.value)
        assertEquals(Incorrect(1), access.verify(owner, "2345"))
        assertEquals(LockedOut(30000), access.verify(owner, "2345"))
        val reopened = open()
        assertEquals(Success, reopened.verify(child, "2345"))
        now += 29999
        assertEquals(LockedOut(1), reopened.verify(owner, "1234"))
        now++
        assertEquals(Success, reopened.verify(owner, "1234"))
        assertEquals(Incorrect(2), reopened.verify(owner, "2345"))
    }

    @Test
    fun invalidInputsAndCorruptOwnerFailClosed() = runBlocking {
        for (pin in listOf("123", "1234567", " 123", "１２３４")) {
            assertEquals(InvalidPin, access.setupPrimary(pin))
        }
        access.setupPrimary("123456")
        for (id in listOf("parent:3", "parent:01", "child:", "child: ", "child:parent:1")) {
            assertEquals(InvalidId, access.enroll(id, "1234"))
        }
        assertEquals(InvalidPin, access.reset(owner, "abcd"))
        store.edit { it[stringPreferencesKey(owner)] = "broken" }
        assertEquals(Unavailable, access.verify(owner, "123456"))
        assertNull(access.session.value)
        assertEquals(AlreadyEnrolled, access.setupPrimary("1234"))
    }

    @Test
    fun identicalPinsHaveDistinctStoredVerifiersAndNoSessionIsPersisted() = runBlocking {
        access.setupPrimary("987654")
        access.enroll(child, "987654")
        val records = store.data.first()
        assertNotEquals(records[stringPreferencesKey(owner)], records[stringPreferencesKey(child)])
        assertEquals(2, records.asMap().size)
        for (value in records.asMap().values) {
            val fields = (value as String).split(':')
            assertEquals(5, fields.size)
            assertEquals(16, java.util.Base64.getDecoder().decode(fields[0]).size)
            assertEquals(32, java.util.Base64.getDecoder().decode(fields[1]).size)
            assertEquals(listOf(my.slotify.app.core.security.PinHasher.ITERATIONS.toString(), "0", "0"), fields.drop(2))
        }
        assertNull(open().session.value)
    }

    @Test
    fun secondParentCanRecoverLockedOwnerWithoutChangingIdentity() = runBlocking {
        access.setupPrimary("1234")
        access.enroll(second, "5678")
        repeat(3) { access.verify(owner, "0000") }
        assertEquals(LockedOut(30000), access.verify(owner, "1234"))
        assertEquals(Success, access.verify(second, "5678"))
        assertEquals(Success, access.reset(owner, "2468"))
        assertEquals(second, access.session.value)
        assertEquals(Incorrect(2), access.verify(owner, "1234"))
        assertEquals(Success, access.verify(owner, "2468"))
    }

    @Test
    fun lockingDuringBootstrapCannotReopenSession() = runBlocking {
        configured = true
        verifyExisting = { access.lock(); PinResult.Success }
        assertEquals(Interrupted, access.setupPrimary("1234", "4321"))
        assertNull(access.session.value)
        assertFalse(access.isEnrolled(owner))
    }
}
