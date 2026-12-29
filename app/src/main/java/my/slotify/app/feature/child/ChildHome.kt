package my.slotify.app.feature.child

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import my.slotify.app.SlotifyApplication
import my.slotify.app.core.access.FamilyAvatar
import my.slotify.app.core.access.PinAccess
import my.slotify.app.core.designsystem.theme.AppLanguage
import my.slotify.app.core.designsystem.theme.LocalAppLanguage
import my.slotify.app.core.designsystem.theme.SlotifyColors
import my.slotify.app.core.designsystem.theme.strings
import my.slotify.app.core.model.AttireGuide
import my.slotify.app.core.rewards.StarRewards
import my.slotify.app.core.time.SchoolDay
import my.slotify.app.feature.dashboard.PreparationIllustration

/** The caller supplies the authenticated child ID and removes this screen when the session ends. */
@Composable
fun ChildHome(studentId: String, onLock: () -> Unit) {
    val app = (LocalContext.current.applicationContext as SlotifyApplication).container
    val access = remember { PinAccess.get(app.appContext) }
    val session by access.session.collectAsState()
    val lock = { access.lock(); onLock() }
    BackHandler(onBack = lock)
    if (studentId.isBlank() || session != "child:$studentId") {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Button(onClick = lock) { Text(if (LocalAppLanguage.current == AppLanguage.EN) "Lock" else "Kunci") }
            }
        }
        return
    }
    val language = LocalAppLanguage.current
    val text = strings
    val en = language == AppLanguage.EN
    key(studentId, language) {
        val repo = remember { ChildRepository(app, studentId, text.dashboardUi) }
        var failed by remember { mutableStateOf(false) }
        val updates = remember { repo.dashboard.catch { emit(null) } }
        val state by updates.collectAsStateWithLifecycle(initialValue = null)
        val scope = rememberCoroutineScope()
        fun save(action: suspend () -> Unit) {
            scope.launch {
                failed = false
                try {
                    action()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    failed = true
                }
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
                val data = state
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FamilyAvatar("child:$studentId", Modifier.size(48.dp))
                    Box(Modifier.weight(1f)) {
                        if (data != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SlotifyColors.LightTextPrimary,
                                contentColor = SlotifyColors.LightCanvasBase
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (data.stars > 0) {
                                        Text("★", Modifier.padding(end = 8.dp), color = SlotifyColors.DefaultStarGold)
                                    }
                                    val unit = if (en && data.stars == 1) "Star" else text.stars
                                    Text("${data.stars} $unit", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    TextButton(onClick = lock, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (en) "Lock" else "Kunci")
                    }
                }
                if (data == null) {
                    Text(if (en) "Waiting for your school data…" else "Menunggu data sekolah anda…")
                    return@Column
                }
                if (failed) Text(
                    if (en) "Could not save. Try again." else "Gagal disimpan. Cuba lagi.",
                    color = MaterialTheme.colorScheme.error
                )
                ChildContent(
                    data,
                    onComplete = { id, done -> save { repo.setCompleted(id, done) } },
                    onPack = { checked -> save { repo.pack(data.date, checked) } }
                )
            }
        }
    }
}

@Composable
private fun ChildContent(data: ChildDashboard, onComplete: (String, Boolean) -> Unit, onPack: (Set<String>) -> Unit) {
    val text = strings
    val labels = text.dashboardUi
    val language = LocalAppLanguage.current
    val next = AttireGuide.dayName(SchoolDay.nextAfter(data.date), language)
    var checked by remember(data.date, data.bag) { mutableStateOf(emptySet<String>()) }
    val en = language == AppLanguage.EN
    val focusIndex = if (data.packed) -1 else data.bag.indexOfFirst { it.id !in checked }
    val focus = data.bag.getOrNull(focusIndex)
    val canPack = data.canPack(data.date, checked)
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        if (data.nickname.isNotBlank()) item {
            Text(
                data.nickname, Modifier.padding(bottom = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.displayLarge
            )
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PreparationIllustration(true, Modifier.size(64.dp))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                labels.bagFor(next),
                                Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (!data.packed && data.bag.isNotEmpty()) {
                                Text(
                                    text.bagItemsProgress(checked.size, data.bag.size),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    when {
                        data.packed -> {
                            val name = if (data.nickname.isBlank()) "" else ", ${data.nickname}"
                            Text(
                                if (en) "✓ Bag packed. Well done$name!" else "✓ Beg dah siap. Syabas$name!",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }

                        data.bag.isEmpty() -> Text(if (en) "Nothing to pack" else "Tiada barang untuk dikemas")
                        focus != null -> Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            CheckRow(
                                if (en) "Pack this next: ${focus.title}" else "Masukkan ke dalam beg: ${focus.title}",
                                checked = false, primary = true
                            ) { checked = checked + focus.id }
                        }
                    }
                    if (!data.packed && data.bag.isNotEmpty()) {
                        Button(
                            onClick = { onPack(checked) },
                            enabled = canPack,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            val action = if (en) "My bag is packed" else "Beg saya dah siap"
                            Text("$action (+${StarRewards.BAG_PACKED_STARS} ${text.stars})")
                        }
                    }
                }
            }
        }
        items(data.bag.filterIndexed { index, _ -> index != focusIndex }) { item ->
            CheckRow(item.title, data.packed || item.id in checked, !data.packed) { added ->
                checked = if (added) checked + item.id else checked - item.id
            }
        }
        item { SectionTitle("${text.timetable} · ${AttireGuide.dayName(SchoolDay.of(data.date), language)}") }
        if (data.lessons.isEmpty()) item {
            Text(if (SchoolDay.isWeekend(data.date)) labels.weekendNoClass else labels.timetableNotSet)
        }
        items(data.lessons) { lesson ->
            Text("${lesson.start}–${lesson.end}   ${lesson.subject}", Modifier.padding(vertical = 8.dp))
        }
        item { SectionTitle(text.homeworkTrackerTitle) }
        if (data.tasks.isEmpty()) item { Text(labels.emptyPendingTasks) }
        items(data.tasks, key = { it.id }) { task ->
            CheckRow("${task.subject} · ${task.title}", task.done) { onComplete(task.id, it) }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title, Modifier.padding(top = 20.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun CheckRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    primary: Boolean = false,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled, Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = if (primary) 16.dp else 0.dp, vertical = if (primary) 12.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked, onCheckedChange = null, enabled = enabled,
            colors = CheckboxDefaults.colors(uncheckedColor = LocalContentColor.current)
        )
        Text(
            title, Modifier.weight(1f).padding(start = 12.dp),
            style = if (primary) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge
        )
    }
}
