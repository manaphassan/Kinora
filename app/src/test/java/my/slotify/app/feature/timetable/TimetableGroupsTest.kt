package my.slotify.app.feature.timetable

import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.TimetableSlotEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class TimetableGroupsTest {
    private val am = SchoolSessionEntity("am", "a", "SRA", "4", "PAGI", "8:00", "12:00", "11:00")
    private val pm =
        am.copy(id = "pm", schoolName = "SK", sessionTimeType = "PETANG", startTime = "13:00", endTime = "17:00")

    private fun slot(s: SchoolSessionEntity, start: String = s.startTime, end: String = s.endTime) =
        TimetableSlotEntity(s.id + start, s.id, 1, 1, start, end, "BM", "Bahasa Melayu")

    @Test
    fun groupsOnlySelectedChildAndDayInTimeOrder() {
        val sibling = am.copy(id = "other", studentId = "b")
        val early = slot(am, "8:00", "09:00")
        val late = slot(am, "10:00", "12:00")
        val groups = timetableGroups(
            "a", 1, listOf(pm, sibling, am), listOf(
                slot(pm), late, slot(sibling), early, slot(am).copy(dayOfWeek = 2)
            )
        )
        assertEquals(listOf(am, pm), groups.map { it.session })
        assertEquals(listOf(early, late), groups.first().slots)
        assertEquals(LocalTime.NOON to LocalTime.of(13, 0), groups.last().gap)
    }

    @Test
    fun nestedOverlapsDoNotCreateFalseGapsAndTouchingSessionsAreQuiet() {
        val nested = am.copy(id = "nested", startTime = "09:00", endTime = "10:00")
        val next = pm.copy(startTime = "12:00")
        val sessions = listOf(next, nested, am)
        val groups = timetableGroups("a", 1, sessions, sessions.map { slot(it) })
        assertEquals(LocalTime.of(9, 0) to LocalTime.of(10, 0), groups[1].overlap)
        assertNull(groups.last().gap)
        assertNull(groups.last().overlap)
    }

    @Test
    fun fridayUsesSharedDismissalAndEmptySessionsRemainEditableWithoutTimes() {
        val empty = am.copy(id = "empty", startTime = "12:00")
        val groups = timetableGroups(
            "a", 5, listOf(pm, empty, am), listOf(
                slot(am, end = "10:30").copy(dayOfWeek = 5), slot(pm).copy(dayOfWeek = 5)
            )
        )
        assertNull(groups.single { it.session == empty }.window)
        assertEquals(LocalTime.of(11, 0) to LocalTime.of(13, 0), groups.single { it.session == pm }.gap)
    }

    @Test
    fun equalStartsKeepBothSessionsAndReportTheSharedInterval() {
        val simultaneous = am.copy(id = "second", endTime = "09:00")
        val groups = timetableGroups("a", 1, listOf(simultaneous, am), listOf(slot(am), slot(simultaneous)))
        assertEquals(listOf(am, simultaneous), groups.map { it.session })
        assertEquals(LocalTime.of(8, 0) to LocalTime.of(9, 0), groups.last().overlap)
    }

    @Test
    fun booksRequireRealLessonsAndExplicitBookFlags() {
        val lesson = slot(pm).copy(requiresTextbook = false)
        assertEquals(
            listOf(lesson), bookSlots(
                listOf(
                    slot(am).copy(subjectCode = "SESI"),
                    slot(am).copy(isRehat = true), lesson.copy(requiresWorkbook = false), lesson
                )
            )
        )
        assertEquals(emptyList<TimetableSlotEntity>(), bookSlots(emptyList()))
    }
}
