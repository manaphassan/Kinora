package my.slotify.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.slotify.app.SlotifyApplication
import my.slotify.app.core.access.PinAccess
import my.slotify.app.core.data.SchoolworkRepository
import my.slotify.app.core.data.StudentRepository
import my.slotify.app.core.database.PbdAssessmentEntity
import my.slotify.app.core.database.StudentEntity

internal fun isProfileParent(session: String?) =
    session == PinAccess.PRIMARY || session == PinAccess.SECONDARY

internal fun newChild(name: String): StudentEntity? {
    val trimmed = name.trim().ifEmpty { return null }
    return StudentEntity(
        fullName = trimmed, nickname = trimmed, avatarEmoji = "🧒",
        currentLevel = "", primarySchoolName = "", secondarySchoolName = null,
        sessionType = "", academicYearShift = "", vanDriverName = null, vanDriverPhone = null,
        starCoinsBalance = 0, dailyCanteenBudgetSen = 0L
    )
}

data class ProfileUiState(
    val student: StudentEntity? = null,
    val assessments: List<PbdAssessmentEntity> = emptyList()
)

/** Outcome of saving a PBD record; the UI turns it into localised text. [starsAwarded] is 0 on re-record. */
data class PbdRecordResult(
    val tahapPenguasaan: Int,
    val subjectName: String,
    val starsAwarded: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val students: StudentRepository,
    private val schoolwork: SchoolworkRepository
) : ViewModel() {

    private val _message = MutableStateFlow<PbdRecordResult?>(null)
    val message: StateFlow<PbdRecordResult?> = _message.asStateFlow()

    val uiState: StateFlow<ProfileUiState> = students.selectedStudent
        .flatMapLatest { student -> schoolwork.assessments(student?.id).map { ProfileUiState(student, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    suspend fun addChild(app: SlotifyApplication, name: String): StudentEntity? {
        val child = newChild(name) ?: return null
        val dao = app.container.dao
        if (!isProfileParent(PinAccess.get(app).session.value)) return null
        dao.upsertStudent(child)
        return child
    }

    fun saveProfile(app: SlotifyApplication, updated: StudentEntity) {
        viewModelScope.launch {
            if (isProfileParent(PinAccess.get(app).session.value)) students.update(updated)
        }
    }

    /** One award per subject per assessment period, however often it is re-recorded. */
    fun recordAssessment(app: SlotifyApplication, assessment: PbdAssessmentEntity) {
        viewModelScope.launch {
            if (!isProfileParent(PinAccess.get(app).session.value)) return@launch
            val stars = schoolwork.recordAssessment(assessment)
            _message.value = PbdRecordResult(assessment.tahapPenguasaan, assessment.subjectName, stars)
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
