package my.slotify.app.feature.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import my.slotify.app.core.database.SchoolSessionEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.designsystem.theme.*
import my.slotify.app.core.model.AttireGuide
import my.slotify.app.core.model.KpmSubjectCatalog
import my.slotify.app.core.time.SlotState

internal fun SchoolSessionEntity.label(ts: TimetableStrings): String {
    val school = listOf(schoolName, className).filter { it.isNotBlank() }.joinToString(" · ")
    return when (sessionTimeType) {
        "PAGI" -> ts.sessionBadgeMorning(school)
        "PETANG" -> ts.sessionBadgeAfternoon(school)
        "FULL_DAY" -> "$school · ${ts.fullDay}"
        else -> school
    }
}

internal fun TimetableSlotEntity.label(language: AppLanguage): String {
    val subject = KpmSubjectCatalog.subjects[subjectCode.uppercase()] ?: return subjectName
    if (subjectName !in listOf(subject.nameBm, subject.nameEn, subject.code)) return subjectName
    return if (language == AppLanguage.EN) subject.nameEn else subject.nameBm
}

internal fun TimetableSlotEntity.summary(language: AppLanguage) =
    "$subjectCode · ${label(language)} · $startTime–$endTime"

@Composable
private fun StatusLine(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, Modifier.size(20.dp), tint = SlotifyColors.TextPrimary)
        Text(label, style = MaterialTheme.typography.labelLarge, color = SlotifyColors.TextPrimary)
    }
}

@Composable
internal fun SessionHeader(group: TimetableGroup, onAdd: () -> Unit) {
    val ts = strings.timetableUi
    val name = group.session.label(ts)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        group.gap?.let { (start, end) -> StatusLine(Icons.Default.Schedule, "${ts.gap} · $start–$end") }
        group.overlap?.let { (start, end) -> StatusLine(Icons.Default.Warning, "${ts.overlap} · $start–$end") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = SlotifyColors.TextPrimary)
                when {
                    group.window != null -> Text(
                        "${group.window.start}–${group.window.end}",
                        style = MaterialTheme.typography.headlineMedium, color = SlotifyColors.TextPrimary
                    )

                    group.slots.isEmpty() -> Text(ts.emptyDaySlots, color = SlotifyColors.TextSecondary)
                    else -> StatusLine(Icons.Default.Warning, ts.checkTimes)
                }
            }
            FilledIconButton(onClick = onAdd, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Add, "${ts.addSlotDesc}: $name")
            }
        }
    }
}

@Composable
private fun SubjectBadge(code: String) {
    Text(
        code, Modifier.background(SlotifyColors.subjectColor(code).copy(alpha = 0.12f), SlotifyShapes.Small)
            .padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge,
        color = SlotifyColors.TextPrimary
    )
}

@Composable
internal fun TimetableSlotCard(slot: TimetableSlotEntity, state: SlotState?, onDelete: () -> Unit) {
    val ts = strings.timetableUi
    val sch = strings.scheduleUi
    val language = LocalAppLanguage.current
    var confirming by remember(slot.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(SlotifyColors.SurfaceCard, SlotifyShapes.Large).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "${slot.startTime}–${slot.endTime}",
                style = MaterialTheme.typography.headlineMedium,
                color = SlotifyColors.TextPrimary
            )
            if (slot.isSessionMarker()) {
                StatusLine(Icons.Default.Schedule, ts.sessionHours)
            } else {
                SubjectBadge(slot.subjectCode)
                Text(
                    slot.label(language),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SlotifyColors.TextPrimary
                )
            }
            slotPlaceLine(slot)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelLarge,
                    color = SlotifyColors.TextSecondary
                )
            }
            when (state?.status) {
                SlotStatus.COMPLETED -> StatusLine(Icons.Default.CheckCircle, sch.statusCompleted)
                SlotStatus.NOW -> StatusLine(Icons.Default.PlayArrow, sch.statusNow)
                SlotStatus.NEXT -> state.minutesUntilStart?.let { StatusLine(Icons.Default.Schedule, sch.statusIn(it)) }
                SlotStatus.BREAK -> StatusLine(Icons.Default.FreeBreakfast, sch.statusBreak)
                null -> if (!slot.isSessionMarker()) StatusLine(Icons.Default.Warning, ts.checkTimes)
                else -> Unit
            }
        }
        IconButton(onClick = { confirming = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Default.Delete,
                "${ts.deleteSlotButton}: ${slot.summary(language)}",
                tint = SlotifyColors.TextSecondary
            )
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false }, title = { Text(ts.deleteSlotButton) },
            text = { Text(slot.summary(language)) },
            confirmButton = { TextButton(onClick = { confirming = false; onDelete() }) { Text(ts.deleteSlotButton) } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(strings.cancelButton) } })
    }
}

private fun TimetableStrings.weekdays() = listOf(dayMonday, dayTuesday, dayWednesday, dayThursday, dayFriday)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeekOverviewView(slots: List<TimetableSlotEntity>) {
    val ts = strings.timetableUi
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            strings.weeklyAttireSummaryTitle,
            style = MaterialTheme.typography.titleMedium,
            color = SlotifyColors.TextPrimary
        )
        ts.weekdays().forEachIndexed { index, day ->
            val daySlots = slots.filter { it.dayOfWeek == index + 1 }
            Column(
                Modifier.fillMaxWidth().background(SlotifyColors.SurfaceCard, SlotifyShapes.Large).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    day,
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = SlotifyColors.TextPrimary
                )
                Text(AttireGuide.forSchoolDay(index + 1, LocalAppLanguage.current), color = SlotifyColors.TextSecondary)
                if (daySlots.isEmpty()) Text(ts.noSlotsYet, color = SlotifyColors.TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    daySlots.forEach { slot ->
                        if (slot.isSessionMarker()) Text(
                            "${slot.startTime}–${slot.endTime}",
                            color = SlotifyColors.TextPrimary
                        )
                        else SubjectBadge(slot.subjectCode)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TomorrowViewSection(tomorrowSlots: List<TimetableSlotEntity>, tomorrowDow: Int) {
    val ts = strings.timetableUi
    val language = LocalAppLanguage.current
    val books = bookSlots(tomorrowSlots).groupBy { it.subjectCode to it.subjectName }
    Column(
        Modifier.fillMaxWidth().background(SlotifyColors.SurfaceCard, SlotifyShapes.Large).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            strings.dashboardUi.attireFor(AttireGuide.dayName(tomorrowDow, language)),
            style = MaterialTheme.typography.titleMedium,
            color = SlotifyColors.TextPrimary
        )
        Text(AttireGuide.forSchoolDay(tomorrowDow, language), color = SlotifyColors.TextPrimary)
        Text(
            ts.booksFor(ts.weekdays()[tomorrowDow - 1]), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium, color = SlotifyColors.TextPrimary
        )
        if (books.isEmpty()) {
            val hasLessons = tomorrowSlots.any { !it.isRehat && !it.isSessionMarker() }
            Text(if (hasLessons) ts.noBooks else ts.noLessons, color = SlotifyColors.TextSecondary)
        }
        books.values.forEach { periods ->
            val slot = periods.first()
            val types = listOfNotNull(
                ts.bookTypeTextbook.takeIf { periods.any { it.requiresTextbook } },
                ts.bookTypeWorkbook.takeIf { periods.any { it.requiresWorkbook } })
            StatusLine(
                Icons.AutoMirrored.Filled.MenuBook,
                "${slot.subjectCode} · ${slot.label(language)} — ${types.joinToString(" + ")}"
            )
        }
    }
}
