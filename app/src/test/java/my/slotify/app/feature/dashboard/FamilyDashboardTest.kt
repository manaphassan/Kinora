package my.slotify.app.feature.dashboard

import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FamilyDashboardTest {
    private val monday = LocalDate.of(2026, 12, 28)
    private val ana = StudentEntity("a", "Ana", "Ana", "4", "", "SK", null, "", "", null, null)
    private val ben = ana.copy(id = "b", fullName = "Ben", nickname = "Ben")
    private val morning = SchoolSessionEntity("am", ana.id, "SK", "4", "PAGI", "8:00", "12:00", "11:00")
    private val afternoon = morning.copy(id = "pm", startTime = "13:00", endTime = "17:00", fridayEndTime = "16:00")
    private fun slot(session: SchoolSessionEntity, day: Int = 1, end: String = session.endTime) =
        TimetableSlotEntity("slot-${session.id}", session.id, day, 1, session.startTime, end, "BM", "BM")

    private val child = DashboardChild(
        ana, sessions = listOf(afternoon, morning),
        todaySlots = listOf(slot(morning), slot(afternoon))
    )

    private fun action(time: String, date: LocalDate = monday, children: List<DashboardChild> = listOf(child)) =
        dashboardState(children, ana.id, date, LocalTime.parse(time)).nextAction

    @Test
    fun sessionWindowsDoNotBecomeBooks() {
        val window = slot(morning).copy(subjectCode = "SESI", requiresTextbook = false, requiresWorkbook = false)
        val lesson = slot(afternoon).copy(requiresTextbook = false, requiresWorkbook = true)
        val family = listOf(child.copy(nextDaySlots = listOf(window, lesson)))
        val state = dashboardState(family, ana.id, monday, LocalTime.NOON)
        assertEquals(listOf(lesson), state.nextDaySlots)
        assertEquals(listOf(lesson), state.family.single().bookSlots)
    }

    @Test
    fun sessionBoundariesAdvanceAtTheExactMinute() {
        assertEquals(DashboardAction.SessionStart(ana, morning, LocalTime.of(8, 0)), action("07:59"))
        assertEquals(DashboardAction.SessionEnd(ana, morning, LocalTime.NOON), action("08:00"))
        assertEquals(DashboardAction.SessionStart(ana, afternoon, LocalTime.of(13, 0)), action("12:00"))
        assertEquals(DashboardAction.TomorrowPrep(monday.plusDays(1)), action("17:00"))
    }

    @Test
    fun earliestFamilyActionDoesNotChangeSelectedChildOrMixHomework() {
        val other = morning.copy(id = "other", studentId = ben.id, startTime = "09:00")
        val task = HomeworkTaskEntity("t", ana.id, "BM", "BM", "Read", "Today")
        val family = listOf(
            child.copy(tasks = listOf(task), bagPacked = true),
            DashboardChild(ben, listOf(other), todaySlots = listOf(slot(other)))
        )
        val state = dashboardState(family, ana.id, monday, LocalTime.of(8, 30))
        assertEquals(DashboardAction.SessionStart(ben, other, LocalTime.of(9, 0)), state.nextAction)
        assertEquals(family, state.family)
        assertEquals(ana, state.student)
        assertEquals(listOf(task), state.tasks)
        assertEquals(true, state.bagPacked)
        val switched = dashboardState(family, ben.id, monday, LocalTime.NOON)
        assertEquals(ben, switched.student)
        assertEquals(emptyList<HomeworkTaskEntity>(), switched.tasks)
        assertEquals(false, switched.bagPacked)
    }

    @Test
    fun fridayAndWeekendPrepTargetMonday() {
        val friday = monday.plusDays(4)
        val family = listOf(child.copy(todaySlots = listOf(slot(morning, 5, "11:00"), slot(afternoon, 5, "16:00"))))
        assertEquals(DashboardAction.SessionEnd(ana, afternoon, LocalTime.of(16, 0)), action("15:00", friday, family))
        val prep = DashboardAction.TomorrowPrep(monday.plusWeeks(1))
        assertEquals(prep, action("16:00", friday, family))
        assertEquals(prep, action("09:00", friday.plusDays(1)))
        assertEquals(prep, action("07:00", friday.plusDays(2)))
    }

    @Test
    fun simultaneousHandoffsAndLaterStartsStayVisible() {
        val other = morning.copy(id = "other", studentId = ben.id)
        val sibling = DashboardChild(ben, listOf(other), todaySlots = listOf(slot(other)))
        val state = dashboardState(listOf(child, sibling), ben.id, monday, LocalTime.MIDNIGHT)
        assertEquals(listOf(ana, ben), state.timeline.take(2).map { it.student })
        assertEquals(listOf(8, 8, 13), state.timeline.map { it.time.hour })
        assertEquals(ben, state.student)
    }

    @Test
    fun pickupPlanPreservesPastDismissalsAndSimultaneousSiblings() {
        val other = morning.copy(id = "other", studentId = ben.id)
        val sibling = DashboardChild(ben, listOf(other), todaySlots = listOf(slot(other)))
        val family = listOf(child, sibling)
        val before = dashboardState(family, ana.id, monday, LocalTime.MIDNIGHT)
        val after = dashboardState(family, ana.id, monday, LocalTime.of(19, 0))
        assertEquals(listOf(ana, ben, ana), before.pickups.map { it.student })
        assertEquals(listOf(12, 12, 17), before.pickups.map { it.time.hour })
        assertEquals(before.pickups, after.pickups)
        assertEquals(true, dashboardState(family, ana.id, monday.plusDays(5), LocalTime.NOON).pickups.isEmpty())
    }

    @Test
    fun malformedLessonCannotGeneratePickup() {
        val invalid =
            child.copy(sessions = listOf(morning), todaySlots = listOf(slot(morning).copy(startTime = "13:00")))
        val state = dashboardState(listOf(invalid), ana.id, monday, LocalTime.NOON)
        assertEquals(setOf(ana.id), state.checkScheduleIds)
        assertEquals(true, state.pickups.isEmpty())
    }

    @Test
    fun fridayDefaultsCannotOverrideLessonsOrPrecedeAfternoonStart() {
        val sessions = child.sessions.map { it.copy(fridayEndTime = "11:30") }
        val family = listOf(child.copy(sessions = sessions, todaySlots = sessions.map { slot(it, 5) }))
        val state = dashboardState(family, ana.id, monday.plusDays(4), LocalTime.of(11, 45))
        assertEquals(listOf(12, 13), state.timeline.map { it.time.hour })
        assertEquals(
            DashboardAction.SessionEnd(ana, sessions.first(), LocalTime.of(17, 0)),
            action("14:00", monday.plusDays(4), family)
        )
    }

    @Test
    fun missingOrMismatchedTimetableDoesNotInventAPickup() {
        val family = listOf(child.copy(todaySlots = listOf(slot(morning, 2), slot(afternoon.copy(id = "other")))))
        val state = dashboardState(family, ana.id, monday, LocalTime.of(9, 0))
        assertEquals(setOf(ana.id), state.checkScheduleIds)
        assertEquals(true, state.timeline.isEmpty())
        assertEquals(false, state.isLoading)
    }

    @Test
    fun invalidSessionsAreIgnoredAndEmptyFamilyHasNoAction() {
        val invalid = child.copy(sessions = listOf(morning.copy(startTime = "25:00"), morning.copy(endTime = "07:00")))
        assertEquals(DashboardAction.TomorrowPrep(monday.plusDays(1)), action("06:00", children = listOf(invalid)))
        assertNull(action("06:00", children = emptyList()))
    }
}
