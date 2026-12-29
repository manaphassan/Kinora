package my.slotify.app.feature.child

import androidx.room.withTransaction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import my.slotify.app.core.designsystem.theme.DashboardStrings
import my.slotify.app.core.di.AppContainer
import my.slotify.app.core.rewards.RewardKeys
import my.slotify.app.core.time.SchoolDay
import my.slotify.app.feature.dashboard.SchoolBagHelper
import java.time.LocalDate

internal class ChildRepository(
    private val app: AppContainer,
    private val studentId: String,
    private val labels: DashboardStrings
) {
    private val access = my.slotify.app.core.access.PinAccess.get(app.appContext)
    private val scope = ChildScope(studentId) { access.session.value }
    private val dao = app.dao

    private val dates = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged()

    private val updates = combine(
        dates,
        app.database.invalidationTracker.createFlow("students", "school_sessions", "timetable_slots", "reward_claims"),
        app.schoolwork.homework(studentId)
    ) { date, _, tasks ->
        val student = dao.getStudentById(studentId) ?: return@combine null
        val today = SchoolDay.of(date)?.let { dao.getStudentSlotsForDayOnce(studentId, it) }.orEmpty()
        val next = dao.getStudentSlotsForDayOnce(studentId, SchoolDay.nextAfter(date))
        scope.dashboard(
            student, date, dao.getSessionsOnce(studentId), today + next, tasks,
            dao.isClaimedOnce(RewardKeys.bagPacked(studentId, date)), labels
        )
    }.distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val dashboard = access.session.flatMapLatest {
        if (scope.authorized()) updates else flowOf(null)
    }

    // The shared toggle updates by task ID alone. Resolve ownership and current state in the same transaction.
    suspend fun setCompleted(taskId: String, done: Boolean) = app.database.withTransaction {
        if (!scope.authorized()) return@withTransaction
        val task = scope.change(dao.getStudentById(studentId), app.schoolwork.homework(studentId).first(), taskId, done)
            ?: return@withTransaction
        app.schoolwork.toggleHomework(task)
    }

    suspend fun pack(date: LocalDate, checked: Set<String>) {
        val packed = app.database.withTransaction {
            if (!scope.authorized()) return@withTransaction false
            val student = dao.getStudentById(studentId) ?: return@withTransaction false
            val current = scope.dashboard(
                student, date, dao.getSessionsOnce(studentId),
                dao.getStudentSlotsForDayOnce(studentId, SchoolDay.nextAfter(date)), emptyList(),
                dao.isClaimedOnce(RewardKeys.bagPacked(studentId, date)), labels
            ) ?: return@withTransaction false
            current.canPack(LocalDate.now(), checked) && app.rewards.claimBagPacked(studentId, date)
        }
        if (packed && scope.authorized() && date == LocalDate.now()) SchoolBagHelper.setBagPackedToday(
            app.appContext,
            studentId,
            true
        )
    }
}
