package my.slotify.app.feature.dashboard

import my.slotify.app.core.database.ExamEntity
import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.time.SchoolDay
import my.slotify.app.core.time.sessionWindow
import java.time.LocalDate
import java.time.LocalTime

data class DashboardChild(
    val student: StudentEntity,
    val sessions: List<SchoolSessionEntity> = emptyList(),
    val tasks: List<HomeworkTaskEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val todaySlots: List<TimetableSlotEntity> = emptyList(),
    val nextDaySlots: List<TimetableSlotEntity> = emptyList(),
    val bagPacked: Boolean = false
) {
    val bookSlots = nextDaySlots.filter { !it.isRehat && (it.requiresTextbook || it.requiresWorkbook) }
}

sealed interface DashboardAction {
    sealed interface Handoff : DashboardAction {
        val student: StudentEntity
        val session: SchoolSessionEntity
        val time: LocalTime
    }

    data class SessionStart(
        override val student: StudentEntity,
        override val session: SchoolSessionEntity,
        override val time: LocalTime
    ) : Handoff

    data class SessionEnd(
        override val student: StudentEntity,
        override val session: SchoolSessionEntity,
        override val time: LocalTime
    ) : Handoff

    data class TomorrowPrep(val schoolDate: LocalDate) : DashboardAction
}

internal fun dashboardState(
    family: List<DashboardChild>,
    selectedId: String?,
    date: LocalDate,
    now: LocalTime
): DashboardUiState {
    val selected = family.find { it.student.id == selectedId } ?: family.firstOrNull()
    val day = SchoolDay.of(date)
    val checkScheduleIds = mutableSetOf<String>()
    val timeline = mutableListOf<DashboardAction.Handoff>()
    val pickups = mutableListOf<DashboardAction.SessionEnd>()
    if (day != null) {
        for (child in family) {
            val student = child.student
            val sessions = child.sessions.filter { it.studentId == student.id }
            if (sessions.isEmpty()) checkScheduleIds += student.id
            for (session in sessions) {
                val window = sessionWindow(session, day, child.todaySlots)
                if (window == null) {
                    checkScheduleIds += student.id
                    continue
                }
                val (start, end) = window
                val pickup = DashboardAction.SessionEnd(student, session, end)
                pickups += pickup
                when {
                    now < start -> timeline += DashboardAction.SessionStart(student, session, start)
                    now < end -> timeline += pickup
                }
            }
        }
    }
    timeline.sortBy { it.time }
    return DashboardUiState(
        student = selected?.student,
        today = date,
        nowMinutes = now.hour * 60 + now.minute,
        tasks = selected?.tasks.orEmpty(),
        exams = selected?.exams.orEmpty(),
        todaySlots = selected?.todaySlots.orEmpty(),
        nextDaySlots = selected?.bookSlots.orEmpty(),
        bagPacked = selected?.bagPacked ?: false,
        family = family,
        timeline = timeline,
        pickups = pickups.sortedBy { it.time },
        checkScheduleIds = checkScheduleIds,
        isLoading = false,
        nextAction = timeline.firstOrNull() ?: if (family.isEmpty()) null
        else DashboardAction.TomorrowPrep(SchoolDay.nextSchoolDate(date))
    )
}

internal fun DashboardChild.sessionRange(session: SchoolSessionEntity, day: Int): String? =
    sessionWindow(session, day, todaySlots)?.let { it.start.toString() + " – " + it.end }
