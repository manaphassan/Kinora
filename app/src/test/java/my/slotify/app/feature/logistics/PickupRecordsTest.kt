package my.slotify.app.feature.logistics

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.time.LocalDateTime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import my.slotify.app.core.access.PinAccess
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PickupRecordsTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope) { folder.root.resolve("pickup.preferences_pb") }
    private var identity: String? = PinAccess.PRIMARY
    private var now = LocalDateTime.of(2026, 12, 28, 12, 45)
    private val date = now.toLocalDate()
    private val records = PickupRecords(store, { identity }, { now })

    @After
    fun close() = scope.cancel()

    @Test
    fun assignmentIsNotConfirmationAndUndoRetainsIt() = runBlocking {
        assertTrue(records.assign(date, "a", Collector.VAN))
        assertNull(records.forDay(date).first().getValue("a").confirmedAt)
        assertTrue(records.confirm(date, "a", true))
        assertFalse(records.assign(date, "a", Collector.GUARDIAN))
        val saved = PickupRecords(store, { identity }, { now }).forDay(date).first()
        assertEquals("12:45", saved.getValue("a").confirmedAt)
        assertNull(saved["b"])
        identity = PinAccess.SECONDARY
        assertTrue(records.confirm(date, "a", false))
        assertEquals(PickupRecord(Collector.VAN), records.forDay(date).first()["a"])
    }

    @Test
    fun lockedAndChildSessionsCannotReadOrWrite() = runBlocking {
        records.confirm(date, "a", true)
        for (id in listOf(null, "child:a")) {
            identity = id
            assertTrue(records.forDay(date).first().isEmpty())
            assertFalse(records.confirm(date, "a", false))
            assertFalse(records.assign(date, "b", Collector.VAN))
        }
    }

    @Test
    fun staleDayCannotWriteOrCarryOver() = runBlocking {
        records.confirm(date, "a", true)
        now = now.plusDays(1)
        assertTrue(records.forDay(now.toLocalDate()).first().isEmpty())
        assertFalse(records.confirm(date, "a", false))
        records.assign(now.toLocalDate(), "b", Collector.GUARDIAN)
        assertEquals(setOf("b"), records.forDay(now.toLocalDate()).first().keys)
    }
}
