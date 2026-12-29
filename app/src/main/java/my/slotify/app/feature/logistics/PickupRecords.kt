package my.slotify.app.feature.logistics

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.map
import my.slotify.app.core.access.PinAccess

private val Context.pickupStore by preferencesDataStore(name = "kinora_pickups")
private val dayKey = stringPreferencesKey("day")

internal enum class Collector { UNASSIGNED, FIRST_PARENT, SECOND_PARENT, VAN, GUARDIAN }
internal data class PickupRecord(val collector: Collector = Collector.UNASSIGNED, val confirmedAt: String? = null)

/** Session IDs distinguish a child's different schools. No history, names or GPS coordinates are stored. */
internal class PickupRecords(
    private val store: DataStore<Preferences>,
    private val identity: () -> String?,
    private val now: () -> LocalDateTime = LocalDateTime::now
) {
    constructor(context: Context) : this(
        context.applicationContext.pickupStore,
        { PinAccess.get(context.applicationContext).session.value })

    private fun isParent() = when (identity()) {
        PinAccess.PRIMARY, PinAccess.SECONDARY -> true
        else -> false
    }

    private fun decode(value: String): PickupRecord {
        val collector = Collector.entries.firstOrNull { it.name == value.substringBefore('|') } ?: Collector.UNASSIGNED
        return PickupRecord(collector, value.substringAfter('|', "").ifEmpty { null })
    }

    fun forDay(date: LocalDate) = store.data.map { prefs ->
        if (!isParent() || prefs[dayKey] != date.toString()) emptyMap()
        else prefs.asMap().entries.filter { it.key.name.startsWith("session:") }.associate {
            it.key.name.removePrefix("session:") to decode(it.value as String)
        }
    }

    suspend fun assign(date: LocalDate, id: String, collector: Collector) = change(date, id) { record, _ ->
        if (record.confirmedAt == null) record.copy(collector = collector) else null
    }

    suspend fun confirm(date: LocalDate, id: String, collected: Boolean) = change(date, id) { record, time ->
        if (collected == (record.confirmedAt != null)) null
        else record.copy(confirmedAt = if (collected) time.toLocalTime().withSecond(0).withNano(0).toString() else null)
    }

    private suspend fun change(
        date: LocalDate, id: String, update: (PickupRecord, LocalDateTime) -> PickupRecord?
    ): Boolean {
        var saved = false
        store.edit { prefs ->
            val time = now()
            if (!isParent() || id.isBlank() || time.toLocalDate() != date) return@edit
            val key = stringPreferencesKey("session:$id")
            val sameDay = prefs[dayKey] == date.toString()
            val current = if (sameDay) prefs[key]?.let(::decode) else null
            val record = update(current ?: PickupRecord(), time) ?: return@edit
            if (!sameDay) prefs.clear()
            prefs[dayKey] = date.toString()
            prefs[key] = record.collector.name + "|" + record.confirmedAt.orEmpty()
            saved = true
        }
        return saved
    }
}
