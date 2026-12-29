package my.slotify.app.feature.child

import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.designsystem.theme.DashboardStrings
import my.slotify.app.core.time.SchoolDay
import my.slotify.app.feature.dashboard.BagItem
import my.slotify.app.feature.dashboard.SchoolBagHelper
import java.time.LocalDate

internal data class Lesson(val start: String, val end: String, val subject: String)
internal data class Assignment(val id: String, val subject: String, val title: String, val done: Boolean)

internal data class ChildDashboard(
    val date: LocalDate,
    val nickname: String,
    val stars: Int,
    val lessons: List<Lesson>,
    val tasks: List<Assignment>,
    val bag: List<BagItem>,
    val packed: Boolean
) {
    fun canPack(today: LocalDate, checked: Set<String>): Boolean =
        date == today && !packed && bag.isNotEmpty() && checked.size == bag.size && bag.all { it.id in checked }
}

internal class ChildScope(private val studentId: String, private val session: () -> String?) {
    fun authorized() = studentId.isNotBlank() && session() == "child:$studentId"
    fun owns(student: StudentEntity?) = authorized() && student?.id == studentId

    fun change(
        student: StudentEntity?,
        tasks: List<HomeworkTaskEntity>,
        taskId: String,
        done: Boolean
    ): HomeworkTaskEntity? {
        if (!owns(student) || taskId.isBlank()) return null
        return tasks.singleOrNull { it.id == taskId }?.takeIf { it.studentId == studentId && it.isCompleted != done }
    }

    fun dashboard(
        student: StudentEntity?, date: LocalDate, sessions: List<SchoolSessionEntity>,
        slots: List<TimetableSlotEntity>, tasks: List<HomeworkTaskEntity>, packed: Boolean, labels: DashboardStrings
    ): ChildDashboard? {
        if (student == null || !owns(student)) return null
        val sessionIds = sessions.filter { it.studentId == studentId }.map { it.id }.toSet()
        fun lessons(day: Int?) = slots.filter { it.sessionId in sessionIds && it.dayOfWeek == day }
        return ChildDashboard(
            date, student.nickname, student.starCoinsBalance,
            lessons(SchoolDay.of(date)).map { Lesson(it.startTime, it.endTime, it.subjectName) },
            tasks.filter { it.studentId == studentId }
                .map { Assignment(it.id, it.subjectName, it.title, it.isCompleted) },
            SchoolBagHelper.getDefaultItemsForStudent(student, lessons(SchoolDay.nextAfter(date)), labels),
            packed
        )
    }
}
