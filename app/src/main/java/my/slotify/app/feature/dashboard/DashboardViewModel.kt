package my.slotify.app.feature.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.slotify.app.core.data.RewardsRepository
import my.slotify.app.core.data.SchoolworkRepository
import my.slotify.app.core.data.StudentRepository
import my.slotify.app.core.database.ExamEntity
import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.rewards.RewardKeys
import my.slotify.app.core.time.SchoolDay
import java.time.LocalDate
import java.time.LocalDateTime

data class DashboardUiState(
    val student: StudentEntity? = null,
    val today: LocalDate = LocalDate.now(),
    val nowMinutes: Int = 0,
    /** 1=Isnin..5=Jumaat, null on weekends. */
    val todaySchoolDay: Int? = SchoolDay.of(today),
    val nextSchoolDay: Int = SchoolDay.nextAfter(today),
    val tasks: List<HomeworkTaskEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val todaySlots: List<TimetableSlotEntity> = emptyList(),
    val nextDaySlots: List<TimetableSlotEntity> = emptyList(),
    val bagPacked: Boolean = false,
    val family: List<DashboardChild> = emptyList(),
    val nextAction: DashboardAction? = null,
    val timeline: List<DashboardAction.Handoff> = emptyList(),
    val pickups: List<DashboardAction.SessionEnd> = emptyList(),
    val checkScheduleIds: Set<String> = emptySet(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val appContext: Context,
    private val students: StudentRepository,
    private val schoolwork: SchoolworkRepository,
    private val rewards: RewardsRepository
) : ViewModel() {


    private val clock = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(now)
            delay(60_000L - now.second * 1000L - now.nano / 1_000_000L)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), LocalDateTime.now())

    private val dates = clock.map { it.toLocalDate() }.distinctUntilChanged()

    val uiState: StateFlow<DashboardUiState> = dates.flatMapLatest { date ->
        val family = students.students.distinctUntilChanged().flatMapLatest { children ->
            if (children.isEmpty()) flowOf(emptyList())
            else combine(children.map { observeChild(it, date) }) { it.toList() }
        }
        val selectedId = students.selectedStudent.map { it?.id }.distinctUntilChanged()
        val ticks = clock.filter { it.toLocalDate() == date }
        combine(family, selectedId, ticks) { children, id, now ->
            dashboardState(children, id, date, now.toLocalTime())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    private fun observeChild(student: StudentEntity, date: LocalDate): Flow<DashboardChild> {
        val id = student.id
        val slots = combine(
            students.slotsForDay(id, SchoolDay.of(date)),
            students.slotsForDay(id, SchoolDay.nextAfter(date))
        ) { today, next -> today to next }
        return combine(
            students.sessions(id), schoolwork.homework(id), schoolwork.exams(id), slots,
            rewards.isClaimed(RewardKeys.bagPacked(id, date))
        ) { sessions, tasks, exams, (today, next), packed ->
            DashboardChild(student, sessions, tasks, exams, today, next, packed)
        }
    }


    fun toggleHomework(task: HomeworkTaskEntity) {
        viewModelScope.launch { schoolwork.toggleHomework(task) }
    }

    fun addHomework(task: HomeworkTaskEntity) {
        viewModelScope.launch { schoolwork.addHomework(task) }
    }

    /** Once-per-day bag reward; also sets the flag the home-screen widget reads. */
    fun markBagPacked() {
        val state = uiState.value
        val student = state.student ?: return
        viewModelScope.launch {
            SchoolBagHelper.setBagPackedToday(appContext, student.id, true)
            rewards.claimBagPacked(student.id, state.today)
        }
    }

    fun completeFocusSession() {
        val state = uiState.value
        val student = state.student ?: return
        viewModelScope.launch { rewards.claimFocusSession(student.id, state.today) }
    }
}
