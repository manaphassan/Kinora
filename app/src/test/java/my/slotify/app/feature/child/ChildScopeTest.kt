package my.slotify.app.feature.child

import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.designsystem.theme.AppLanguage
import my.slotify.app.core.designsystem.theme.stringsFor
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ChildScopeTest {
    private val friday = LocalDate.of(2026, 12, 25)
    private var sessionId: String? = "child:a"
    private val scope = ChildScope("a") { sessionId }
    private val student = StudentEntity("a", "A", "Ace", "4", "", "School", null, "", "", null, null, 17)
    private val session = SchoolSessionEntity("one", "a", "School", "4", "PAGI", "08:00", "12:00")
    private val slot = TimetableSlotEntity("s", "one", 5, 1, "08:00", "09:00", "MT", "Math")
    private val task = HomeworkTaskEntity("t", "a", "MT", "Math", "Page 1", "Today")
    private val other = task.copy(id = "other", studentId = "b")

    private fun dashboard(language: AppLanguage, date: LocalDate = friday) = scope.dashboard(
        student, date, listOf(session, session.copy(id = "two", studentId = "b")),
        listOf(
            slot, slot.copy(sessionId = "two", subjectName = "Private"),
            slot.copy(dayOfWeek = 1, subjectCode = "BI", subjectName = "English"),
            slot.copy(dayOfWeek = 1, sessionId = "two", subjectCode = "SN", subjectName = "Private")
        ),
        listOf(task, other), false, stringsFor(language).dashboardUi
    )!!

    @Test
    fun onlyOwnLessonsHomeworkStarsAndNextSchoolDayBooksReachUi() {
        for (language in listOf(AppLanguage.BM, AppLanguage.EN)) {
            val data = dashboard(language)
            assertEquals(17, data.stars)
            assertEquals(listOf("Math"), data.lessons.map { it.subject })
            assertEquals(listOf("t"), data.tasks.map { it.id })
            assertEquals(listOf("sub-BI"), data.bag.map { it.id }.filter { it.startsWith("sub-") })
            assertTrue(dashboard(language, friday.plusDays(1)).lessons.isEmpty())
        }
    }

    @Test
    fun lockParentAndSiblingSessionsDenyReadsAndWrites() {
        for (id in listOf(null, "parent:1", "child:b", "child:aa")) {
            sessionId = id
            assertFalse(scope.owns(student))
            assertNull(scope.change(student, listOf(task), "t", true))
            assertNull(
                scope.dashboard(
                    student, friday, listOf(session), listOf(slot), listOf(task), false,
                    stringsFor(AppLanguage.EN).dashboardUi
                )
            )
        }
    }

    @Test
    fun missingWrongOrBlankStudentFailsClosed() {
        assertFalse(scope.owns(null))
        assertFalse(scope.owns(student.copy(id = "b")))
        assertFalse(ChildScope(" ") { "child: " }.owns(student.copy(id = " ")))
    }

    @Test
    fun writesResolveCurrentOwnerAndIgnoreStaleOrRepeatedRequests() {
        assertEquals(task, scope.change(student, listOf(task, other), "t", true))
        assertNull(scope.change(student, listOf(other), "other", true))
        assertNull(scope.change(student, listOf(task.copy(studentId = "b")), "t", true))
        assertNull(scope.change(null, listOf(task), "t", true))
        assertNull(scope.change(student, emptyList(), "t", true))
        assertNull(scope.change(student, listOf(task), "t", false))
        val done = task.copy(isCompleted = true)
        assertEquals(done, scope.change(student, listOf(done), "t", false))
    }

    @Test
    fun bagRequiresCurrentCompleteNonemptyChecklist() {
        val data = dashboard(AppLanguage.EN)
        val ids = data.bag.map { it.id }.toSet()
        assertTrue(data.canPack(friday, ids))
        assertFalse(data.canPack(friday.plusDays(1), ids))
        assertFalse(data.canPack(friday, ids - "sub-BI"))
        assertFalse(data.canPack(friday, ids + "foreign"))
        assertFalse(data.copy(bag = emptyList()).canPack(friday, emptySet()))
        assertFalse(data.copy(packed = true).canPack(friday, ids))
    }
}
