package my.slotify.app.feature.logistics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.IOException
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import my.slotify.app.core.access.FamilyAvatar
import my.slotify.app.core.designsystem.component.SlotifyScreenTitle
import my.slotify.app.core.designsystem.theme.*
import my.slotify.app.core.di.SlotifyViewModelFactory
import my.slotify.app.feature.dashboard.DashboardAction.SessionEnd
import my.slotify.app.feature.dashboard.DashboardViewModel

@Composable
internal fun PickupScreen(viewModel: DashboardViewModel = viewModel(factory = SlotifyViewModelFactory)) {
    val en = LocalAppLanguage.current == AppLanguage.EN
    var showMap by remember { mutableStateOf(false) }
    if (showMap) {
        BackHandler { showMap = false }
        Column {
            TextButton(onClick = { showMap = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                Text(strings.shellUi.navLogistics)
            }
            Box(Modifier.weight(1f)) { LogisticsMapScreen() }
        }
        return
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val records = remember(context) { PickupRecords(context) }
    val date = state.today
    val ds = strings.dashboardUi
    key(date) {
        var error by remember { mutableStateOf(false) }
        var retry by remember { mutableIntStateOf(0) }
        val flow = remember(retry) {
            records.forDay(date).catch { if (it is IOException) error = true else throw it }
        }
        val saved by flow.collectAsStateWithLifecycle(initialValue = null)
        val scope = rememberCoroutineScope()
        var busy by remember { mutableStateOf(false) }
        fun save(change: suspend () -> Boolean) {
            if (busy) return
            busy = true
            scope.launch {
                try {
                    error = !change()
                } catch (_: IOException) {
                    error = true
                } finally {
                    busy = false
                }
            }
        }

        val locale = if (en) Locale.ENGLISH else Locale.forLanguageTag("ms-MY")
        val label = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))
        val plans = saved
        Surface(Modifier.fillMaxSize(), color = SlotifyColors.CanvasBase, contentColor = SlotifyColors.TextPrimary) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    SlotifyScreenTitle(if (en) "School pickup" else "Jemput anak", subtitle = label)
                    Text(
                        if (en) "Scheduled times. Confirmations stay on this device." else
                            "Waktu mengikut jadual. Pengesahan disimpan pada peranti ini sahaja.",
                        style = MaterialTheme.typography.labelMedium, color = SlotifyColors.TextSecondary
                    )
                }
                when {
                    error -> item {
                        Text(if (en) "Could not update pickup records." else "Rekod jemputan gagal dikemas kini.")
                        TextButton(onClick = { error = false; retry++ }) { Text(if (en) "Retry" else "Cuba lagi") }
                    }

                    state.isLoading || plans == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    state.family.isEmpty() -> item { Text(ds.noChildren) }
                    state.todaySchoolDay == null -> item { Text(ds.weekendNoClass) }
                    else -> {
                        val (pending, done) = state.pickups.partition { plans[it.session.id]?.confirmedAt == null }
                        val first = pending.firstOrNull()?.time
                        items(pending + done, key = { it.session.id }) { pickup ->
                            val id = pickup.session.id
                            PickupCard(
                                pickup, plans[id] ?: PickupRecord(), first == pickup.time, en, !busy,
                                assign = { save { records.assign(date, id, it) } },
                                confirm = { save { records.confirm(date, id, it) } })
                        }
                        items(state.family.filter { it.student.id in state.checkScheduleIds }) { child ->
                            Surface(
                                shape = SlotifyShapes.Large, color = SlotifyColors.Apricot,
                                contentColor = SlotifyColors.LightTextPrimary
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, null)
                                    Text("${child.student.nickname} · ${ds.checkSchedule}")
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showMap = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Map, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (en) "Open map and routes" else "Buka peta dan laluan")
                    }
                }
            }
        }
    }
}

private fun Collector.label(en: Boolean) = when (this) {
    Collector.UNASSIGNED -> if (en) "Choose collector" else "Siapa jemput?"
    Collector.FIRST_PARENT -> if (en) "Parent 1" else "Abah"
    Collector.SECOND_PARENT -> if (en) "Parent 2" else "Mama"
    Collector.VAN -> if (en) "School van" else "Van sekolah"
    Collector.GUARDIAN -> if (en) "Guardian" else "Penjaga"
}

@Composable
private fun PickupCard(
    pickup: SessionEnd, record: PickupRecord, first: Boolean, en: Boolean, enabled: Boolean,
    assign: (Collector) -> Unit, confirm: (Boolean) -> Unit
) {
    val student = pickup.student
    val collected = record.confirmedAt != null
    val highlight = first && !collected
    var menu by remember { mutableStateOf(false) }
    var asking by remember(pickup, record) { mutableStateOf(false) }
    val who = record.collector.label(en)
    val action = when {
        collected -> if (en) "Undo confirmation" else "Batalkan pengesahan"
        else -> if (en) "Confirm pickup" else "Sahkan jemputan"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(), shape = SlotifyShapes.Large,
        color = if (highlight) SlotifyColors.DefaultKpmSkyBlue else SlotifyColors.SurfaceCard,
        contentColor = if (highlight) SlotifyColors.LightCanvasBase else SlotifyColors.TextPrimary,
        border = BorderStroke(1.dp, SlotifyColors.BorderSubtle)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FamilyAvatar("child:${student.id}", Modifier.size(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${pickup.time} · ${student.nickname}", Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(listOf(pickup.session.schoolName, pickup.session.className).filter { it.isNotBlank() }
                        .joinToString(" · "))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (collected) Icons.Default.CheckCircle else Icons.Default.Schedule, null, Modifier.size(20.dp))
                val status = if (collected) {
                    if (en) "Confirmed at ${record.confirmedAt}" else "Disahkan pada ${record.confirmedAt}"
                } else if (en) "Not confirmed" else "Belum disahkan"
                Text(status, style = MaterialTheme.typography.labelLarge)
            }
            if (!collected) {
                Box {
                    TextButton(
                        onClick = { menu = true }, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)
                    ) {
                        Text(who)
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        Collector.entries.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice.label(en)) }, onClick = {
                                menu = false
                                assign(choice)
                            })
                        }
                    }
                }
            } else if (record.collector != Collector.UNASSIGNED) Text(who)
            if (highlight) {
                Button(
                    onClick = { asking = true },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SlotifyColors.BrandOnDark,
                        contentColor = SlotifyColors.DefaultKpmSkyBlue
                    )
                ) { Text(action) }
            } else {
                OutlinedButton(
                    onClick = { asking = true },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(action) }
            }
        }
    }
    if (asking) {
        val question = when {
            collected -> if (en) "Undo this pickup confirmation?" else "Batalkan pengesahan jemputan ini?"
            en -> "Has ${student.nickname} been picked up?"
            else -> "${student.nickname} sudah dijemput?"
        }
        AlertDialog(
            onDismissRequest = { asking = false }, title = { Text(question) },
            text = { Text("${pickup.time} · ${student.nickname} · ${pickup.session.schoolName}") },
            confirmButton = { TextButton(onClick = { asking = false; confirm(!collected) }) { Text(action) } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(strings.cancelButton) } })
    }
}
