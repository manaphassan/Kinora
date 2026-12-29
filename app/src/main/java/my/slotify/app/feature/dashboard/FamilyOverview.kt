package my.slotify.app.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import my.slotify.app.core.access.FamilyAvatar
import androidx.compose.ui.unit.dp
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.designsystem.component.HeroCard
import my.slotify.app.core.designsystem.component.SlotifyScreenTitle
import my.slotify.app.core.designsystem.theme.*
import my.slotify.app.core.model.AttireGuide
import my.slotify.app.core.time.TimeOfDay

@Composable
internal fun FamilyOverview(state: DashboardUiState, date: String, open: (StudentEntity) -> Unit) {
    val ds = strings.dashboardUi
    val language = LocalAppLanguage.current
    val nextDay = AttireGuide.dayName(state.nextSchoolDay, language)
    val day = state.todaySchoolDay
    Surface(color = SlotifyColors.CanvasBase, contentColor = SlotifyColors.TextPrimary) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SlotifyScreenTitle(title = strings.today, subtitle = date) }
            if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                return@LazyColumn
            }
            if (state.family.isEmpty()) {
                item { Text(ds.noChildren) }
                return@LazyColumn
            }
            item {
                val next = state.nextAction
                if (next is DashboardAction.Handoff) {
                    HeroCard(label = ds.upNext, title = next.time.toString()) {
                        state.timeline.takeWhile { it.time == next.time }.forEach { action ->
                            val label = if (action is DashboardAction.SessionStart) ds.sessionStart else ds.dismissal
                            Text(
                                "${action.student.nickname} · $label",
                                color = SlotifyColors.LightCanvasBase,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(action.session.schoolName, color = SlotifyColors.LightCanvasBase)
                        }
                    }
                } else {
                    val label = when {
                        day == null -> ds.weekend
                        state.checkScheduleIds.isNotEmpty() -> ds.checkSchedule
                        else -> ds.sessionsDone
                    }
                    HeroCard(label = label, title = ds.bagFor(nextDay)) {
                        Text(
                            AttireGuide.forSchoolDay(state.nextSchoolDay, language),
                            color = SlotifyColors.LightCanvasBase
                        )
                    }
                }
            }
            items(state.family, key = { it.student.id }) { child ->
                val student = child.student
                val pending = state.timeline.filter { it.student.id == student.id }
                Surface(
                    onClick = { open(student) }, modifier = Modifier.fillMaxWidth(),
                    color = SlotifyColors.SurfaceCard, contentColor = SlotifyColors.TextPrimary,
                    shape = SlotifyShapes.Large, border = BorderStroke(1.dp, SlotifyColors.BorderSubtle)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FamilyAvatar("child:${student.id}", Modifier.size(48.dp))
                            Text(
                                listOf(student.nickname, student.currentLevel).filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                        if (day != null) {
                            child.sessions.sortedBy { TimeOfDay.toMinutes(it.startTime) }.forEach { session ->
                                val range = child.sessionRange(session, day)
                                val status = when (pending.find { it.session.id == session.id }) {
                                    is DashboardAction.SessionStart -> ds.sessionStart
                                    is DashboardAction.SessionEnd -> ds.dismissal
                                    null -> "✓ ${strings.scheduleUi.statusCompleted}"
                                }
                                Column {
                                    Text(listOf(session.schoolName, session.className).filter { it.isNotBlank() }
                                        .joinToString(" · "))
                                    if (range == null) {
                                        Surface(
                                            shape = SlotifyShapes.Small, color = SlotifyColors.Apricot,
                                            contentColor = SlotifyColors.LightTextPrimary
                                        ) {
                                            Text(
                                                "! ${ds.checkSchedule}",
                                                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    } else {
                                        Text(
                                            "$range · $status", style = MaterialTheme.typography.bodyMedium,
                                            color = SlotifyColors.TextSecondary
                                        )
                                    }
                                }
                            }
                            if (child.sessions.isEmpty()) Text(ds.checkSchedule)
                        }
                        HorizontalDivider(color = SlotifyColors.BorderSubtle)
                        val attireDay =
                            if (day == null || (pending.isEmpty() && student.id !in state.checkScheduleIds)) state.nextSchoolDay else day
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PreparationIllustration(false, Modifier.size(40.dp))
                            Column {
                                Text(
                                    ds.attireFor(AttireGuide.dayName(attireDay, language)),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(AttireGuide.forSchoolDay(attireDay, language))
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PreparationIllustration(true, Modifier.size(40.dp))
                            Column {
                                Text(ds.bagFor(nextDay), style = MaterialTheme.typography.labelMedium)
                                Text(
                                    when {
                                        child.bagPacked -> ds.bagCardPackedBadge
                                        child.bookSlots.isEmpty() -> ds.checkSchedule
                                        else -> child.bookSlots.map { it.subjectName }
                                            .distinct().joinToString(", ").ifBlank { ds.checkSchedule }
                                    })
                            }
                        }
                    }
                }
            }
        }
    }
}
