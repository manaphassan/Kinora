package my.slotify.app.feature.timetable

import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.time.SessionWindow
import my.slotify.app.core.time.TimeOfDay
import my.slotify.app.core.time.sessionWindow
import java.time.LocalTime

internal data class TimetableGroup(
    val session: SchoolSessionEntity,
    val slots: List<TimetableSlotEntity>,
    val window: SessionWindow?,
    val gap: Pair<LocalTime, LocalTime>? = null,
    val overlap: Pair<LocalTime, LocalTime>? = null
)

internal fun timetableGroups(
    studentId: String?, day: Int, sessions: List<SchoolSessionEntity>, slots: List<TimetableSlotEntity>
): List<TimetableGroup> {
    val bySession = slots.filter { it.dayOfWeek == day }.groupBy { it.sessionId }
    val groups = sessions.filter { it.studentId == studentId }.map { session ->
        val rows = bySession[session.id].orEmpty().sortedWith(
            compareBy({ TimeOfDay.toMinutes(it.startTime) ?: Int.MAX_VALUE }, { it.periodIndex }, { it.id })
        )
        TimetableGroup(session, rows, sessionWindow(session, day, rows))
    }.sortedWith(compareBy({
        it.window?.start?.toSecondOfDay()?.div(60)
            ?: TimeOfDay.toMinutes(it.session.startTime) ?: Int.MAX_VALUE
    }, { it.session.id }))

    // A short session nested inside a longer one doesn't end the occupied interval.
    var occupiedUntil: LocalTime? = null
    return groups.map { group ->
        val window = group.window ?: return@map group
        val previous = occupiedUntil
        occupiedUntil = maxOf(previous ?: window.end, window.end)
        when {
            previous == null || previous == window.start -> group
            previous < window.start -> group.copy(gap = previous to window.start)
            else -> group.copy(overlap = window.start to minOf(previous, window.end))
        }
    }
}

internal fun TimetableSlotEntity.isSessionMarker() = subjectCode.equals("SESI", ignoreCase = true)

internal fun bookSlots(slots: List<TimetableSlotEntity>) = slots.filter {
    !it.isSessionMarker() && !it.isRehat && (it.requiresTextbook || it.requiresWorkbook)
}
