package my.slotify.app.core.time

import java.time.LocalTime
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.TimetableSlotEntity

internal data class SessionWindow(val start: LocalTime, val end: LocalTime)

/** Shared by the family dashboard, timetable and pickup plan. A missing lesson is not a dismissal. */
internal fun sessionWindow(
    session: SchoolSessionEntity, day: Int, slots: List<TimetableSlotEntity>
): SessionWindow? {
    fun parse(value: String) = TimeOfDay.normalize(value)?.let { LocalTime.parse(it) }
    val start = parse(session.startTime) ?: return null
    val lessons = slots.filter { it.sessionId == session.id && it.dayOfWeek == day && !it.isRehat }
    val lastEnd = lessons.maxOfOrNull {
        val from = parse(it.startTime) ?: return null
        val until = parse(it.endTime) ?: return null
        if (from < start || from >= until) return null
        until
    } ?: return null

    fun validEnd(value: String) = parse(value)?.takeIf { it >= lastEnd }
    // Older afternoon sessions can carry the morning Friday default (11:30).
    val friday = if (day == SchoolDay.FRIDAY) validEnd(session.fridayEndTime) else null
    return SessionWindow(start, friday ?: validEnd(session.endTime) ?: return null)
}
