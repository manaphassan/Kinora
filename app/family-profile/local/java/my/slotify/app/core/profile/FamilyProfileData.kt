package my.slotify.app.core.profile

import my.slotify.app.core.database.ExamEntity
import my.slotify.app.core.database.HomeworkTaskEntity
import my.slotify.app.core.database.LocationNodeEntity
import my.slotify.app.core.database.PbdAssessmentEntity
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.feature.dashboard.BagItem
import my.slotify.app.feature.logistics.PoiItem
import my.slotify.app.feature.logistics.RouteSelection

object FamilyProfileData : FamilyProfile {
    override val profileName = "local"
    override val seedVersion = 1

    override val students = emptyList<StudentEntity>()
    override val sessions = emptyList<SchoolSessionEntity>()
    override val slots = emptyList<TimetableSlotEntity>()
    override val icsImports = emptyList<IcsImport>()
    override val locationNodes = emptyList<LocationNodeEntity>()
    override val homework = emptyList<HomeworkTaskEntity>()
    override val exams = emptyList<ExamEntity>()
    override val pbdAssessments = emptyList<PbdAssessmentEntity>()
    override val feeTemplates = emptyList<FeeTemplate>()

    override val defaultPois = emptyList<PoiItem>()

    // The interface requires a map and prayer fallback even without a configured location.
    override val mapCenter = GeoCoordinate(3.139, 101.6869)
    override val prayerZoneLabel = "Kuala Lumpur (lalai)"
    override val addressLandmarks = emptyList<AddressLandmark>()
    override val routes = emptyMap<RouteSelection, RouteProfile>()
    override val routineZones = emptyMap<String, List<RoutineZone>>()
    override val bagEssentials = emptyMap<String, List<BagItem>>()
    override val defaultBagEssentials = listOf(
        BagItem("base-1", "Alat tulis", "Alat Tulis"),
        BagItem("base-2", "Botol air", "Keperluan")
    )
    override val morningTransitReminder: String? = null
}
