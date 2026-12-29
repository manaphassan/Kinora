package my.slotify.app.feature.timetable

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import my.slotify.app.core.database.SchoolSessionEntity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import my.slotify.app.core.di.SlotifyViewModelFactory
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.designsystem.theme.LocalAppLanguage
import my.slotify.app.core.designsystem.theme.NeumorphicElevation
import my.slotify.app.core.designsystem.theme.SlotifyColors
import my.slotify.app.core.designsystem.theme.SlotifyShapes
import my.slotify.app.core.designsystem.theme.neumorphic
import my.slotify.app.core.designsystem.theme.strings
import my.slotify.app.core.model.KpmSubjectCatalog
import java.util.UUID
import androidx.compose.runtime.saveable.rememberSaveable
import my.slotify.app.core.time.SchoolDay
import my.slotify.app.core.time.TimeOfDay
import my.slotify.app.core.time.rememberNow
import my.slotify.app.core.designsystem.component.slotifySection
import my.slotify.app.core.designsystem.component.SlotifyScreenTitle
import my.slotify.app.core.designsystem.theme.SlotStatus
import my.slotify.app.core.designsystem.theme.AppLanguage
import my.slotify.app.core.time.SlotStates
import java.util.Locale

enum class TimetableViewMode {
    DAY,
    WEEK,
    TOMORROW
}

@Composable
fun TimetableScreen(
    viewModel: TimetableViewModel = viewModel(factory = SlotifyViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedStudent = state.student
    val allSlots = state.slots
    val session = state.activeSession
    val sessions = state.sessions
    val liveNow by rememberNow()
    val today = liveNow.toLocalDate()
    val todayDow: Int? = SchoolDay.of(today)

    var viewMode by remember { mutableStateOf(TimetableViewMode.DAY) }
    var selectedDay by rememberSaveable { mutableIntStateOf(todayDow ?: SchoolDay.MONDAY) }
    var editingId by remember(selectedStudent?.id) { mutableStateOf<String?>(null) }

    // Optional time preview (null = live clock).
    var simulatedMinutes by remember { mutableStateOf<Int?>(null) }

    val ts = strings.timetableUi
    val days =
        listOf(ts.dayMonday to 1, ts.dayTuesday to 2, ts.dayWednesday to 3, ts.dayThursday to 4, ts.dayFriday to 5)

    val groups = remember(selectedStudent?.id, selectedDay, sessions, allSlots) {
        timetableGroups(selectedStudent?.id, selectedDay, sessions, allSlots)
    }
    val lessons = remember(allSlots) {
        allSlots.filterNot { it.isSessionMarker() }.filter { TimeOfDay.isValidRange(it.startTime, it.endTime) }
            .map {
                it.copy(
                    startTime = TimeOfDay.normalize(it.startTime)!!,
                    endTime = TimeOfDay.normalize(it.endTime)!!
                )
            }
    }

    // School week shown: this week on school days, next week at the weekend.
    val appLanguage = LocalAppLanguage.current
    val dateLocale = if (appLanguage == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("ms-MY")
    val weekStart = remember(today) {
        if (todayDow == null) SchoolDay.nextSchoolDate(today) else today.minusDays((todayDow - 1).toLong())
    }

    fun dateOf(dayIndex: Int) = weekStart.plusDays((dayIndex - 1).toLong())
    val weekRangeLabel = remember(weekStart, dateLocale) {
        val end = weekStart.plusDays(4)
        val dm = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", dateLocale)
        if (weekStart.month == end.month) "${weekStart.dayOfMonth}–${end.format(dm)}"
        else "${
            weekStart.format(
                java.time.format.DateTimeFormatter.ofPattern(
                    "d MMM",
                    dateLocale
                )
            )
        } – ${end.format(dm)}"
    }
    val now = liveNow.hour * 60 + liveNow.minute
    val dayStates = remember(lessons, selectedDay, todayDow, now) {
        SlotStates.forDay(lessons.filter { it.dayOfWeek == selectedDay }, now.takeIf { selectedDay == todayDow })
            .associate { it.first.id to it.second }
    }
    val currentSimMinutes = simulatedMinutes ?: now
    val trackedDay = if (simulatedMinutes == null) todayDow else selectedDay
    val tracked = remember(lessons, trackedDay, currentSimMinutes) {
        SlotStates.forDay(lessons.filter { it.dayOfWeek == trackedDay }, currentSimMinutes)
    }
    val activeSlot = tracked.firstOrNull { it.second.minutesLeft != null }?.first
    val nextSlot = tracked.firstOrNull { it.second.status == SlotStatus.NEXT }?.first

    // Next school day's slots for the book list (Friday/weekend → Monday)
    val tomorrowDow = SchoolDay.nextAfter(today)
    val tomorrowSlots = allSlots.filter { it.dayOfWeek == tomorrowDow }

    var trackerOpen by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SlotifyColors.CanvasBase)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SlotifyScreenTitle(title = strings.timetable, subtitle = weekRangeLabel) }

            selectedStudent?.let { student ->
                item {
                    Text(
                        student.nickname.ifBlank { student.fullName }, style = MaterialTheme.typography.titleLarge,
                        color = SlotifyColors.TextPrimary, modifier = Modifier.semantics { heading() })
                }
            }

            // View Mode Switcher
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SlotifyShapes.Large)
                        .background(SlotifyColors.SurfaceCard)
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                        ViewModeTab(
                            title = ts.dayLabel,
                            icon = Icons.Default.CalendarToday,
                            isSelected = viewMode == TimetableViewMode.DAY,
                            modifier = Modifier.weight(1f)
                        ) { viewMode = TimetableViewMode.DAY }

                        ViewModeTab(
                            title = strings.weekView,
                            icon = Icons.Default.ViewWeek,
                            isSelected = viewMode == TimetableViewMode.WEEK,
                            modifier = Modifier.weight(1f)
                        ) { viewMode = TimetableViewMode.WEEK }

                        ViewModeTab(
                            title = ts.preparation,
                            icon = Icons.Default.FastForward,
                            isSelected = viewMode == TimetableViewMode.TOMORROW,
                            modifier = Modifier.weight(1f)
                        ) { viewMode = TimetableViewMode.TOMORROW }
                    }
                }
            }

            // View Content
            when (viewMode) {
                TimetableViewMode.DAY -> {
                    // Days Filter Tabs (Isnin - Jumaat)
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.selectableGroup()
                        ) {
                            items(days) { (dayName, dayIndex) ->
                                val isSelected = selectedDay == dayIndex
                                val fg =
                                    if (isSelected) MaterialTheme.colorScheme.onPrimary else SlotifyColors.TextPrimary
                                Column(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                        .clip(SlotifyShapes.Large)
                                        .background(if (isSelected) SlotifyColors.Brand else SlotifyColors.SurfaceCard)
                                        .selectable(isSelected, role = Role.Tab) { selectedDay = dayIndex }
                                        .semantics {
                                            contentDescription =
                                                dayName + if (dayIndex == todayDow) ", " + ts.today else ""
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isSelected) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = fg)
                                        Text(dayName.take(3), style = MaterialTheme.typography.labelLarge, color = fg)
                                        if (dayIndex == todayDow) {
                                            Spacer(Modifier.width(4.dp))
                                            Box(
                                                Modifier.size(5.dp).background(
                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary else SlotifyColors.Brand,
                                                    CircleShape
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        "${dateOf(dayIndex).dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else SlotifyColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                days.first { it.second == selectedDay }.first,
                                style = MaterialTheme.typography.headlineLarge,
                                color = SlotifyColors.TextPrimary
                            )
                            Text(
                                dateOf(selectedDay).format(
                                    java.time.format.DateTimeFormatter.ofPattern(
                                        "d MMMM",
                                        dateLocale
                                    )
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlotifyColors.TextSecondary
                            )
                        }
                    }

                    if (groups.isEmpty()) item { Text(ts.noSessions, color = SlotifyColors.TextPrimary) }
                    groups.forEach { group ->
                        item(key = "session:" + group.session.id) {
                            SessionHeader(group) { editingId = group.session.id }
                        }
                        items(group.slots, key = { "slot:" + it.id }) { slot ->
                            TimetableSlotCard(slot, dayStates[slot.id]) { viewModel.deleteSlot(slot) }
                        }
                    }
                }

                TimetableViewMode.WEEK -> {
                    item {
                        if (session != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(session.label(ts), Modifier.weight(1f), color = SlotifyColors.TextPrimary)
                                if (sessions.size > 1) {
                                    IconButton(onClick = viewModel::nextSession) {
                                        Icon(Icons.Default.Autorenew, strings.sessionToggleDesc)
                                    }
                                }
                                IconButton(onClick = { editingId = session.id }) {
                                    Icon(Icons.Default.Add, ts.addSlotDesc + ": " + session.label(ts))
                                }
                            }
                        }
                        WeekOverviewView(allSlots.filter { it.sessionId == session?.id })
                    }
                }

                TimetableViewMode.TOMORROW -> {
                    item {
                        TomorrowViewSection(tomorrowSlots, tomorrowDow)
                    }
                }
            }

            slotifySection(
                key = "tracker",
                title = ts.groupTracker,
                expanded = trackerOpen,
                onToggle = { trackerOpen = !trackerOpen },
                summary = if (simulatedMinutes != null) ts.clockPreviewTag else activeSlot?.let {
                    ts.trackerSummary(
                        it.label(
                            appLanguage
                        )
                    )
                }
            ) {
                // Realtime Tracker Card
                item {
                    RealtimeClassTrackerCard(
                        activeSlot = activeSlot,
                        nextSlot = nextSlot,
                        simulatedTime = days.firstOrNull { it.second == trackedDay }?.first.orEmpty() + " " + String.format(
                            java.util.Locale.US,
                            "%02d:%02d",
                            currentSimMinutes / 60,
                            currentSimMinutes % 60
                        ) +
                                if (simulatedMinutes == null) " (${ts.clockLiveTag})" else " (${ts.clockPreviewTag})",
                        onSimulateMorning = { simulatedMinutes = 8 * 60 + 15 },
                        onSimulateNoon = { simulatedMinutes = 10 * 60 + 15 },
                        onSimulateAfternoon = { simulatedMinutes = 14 * 60 + 30 },
                        onLive = { simulatedMinutes = null }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        sessions.firstOrNull { it.id == editingId }?.let { target ->
            AddSlotDialog(
                session = target,
                preselectedDay = selectedDay,
                existingSlots = allSlots.filter { it.sessionId == target.id },
                onDismiss = { editingId = null },
                onConfirm = { newSlot ->
                    viewModel.addSlot(newSlot)
                    editingId = null
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSlotDialog(
    session: SchoolSessionEntity,
    preselectedDay: Int,
    existingSlots: List<TimetableSlotEntity>,
    onDismiss: () -> Unit,
    onConfirm: (TimetableSlotEntity) -> Unit
) {
    val ts = strings.timetableUi
    val days =
        listOf(ts.dayMonday to 1, ts.dayTuesday to 2, ts.dayWednesday to 3, ts.dayThursday to 4, ts.dayFriday to 5)
    val subjects = KpmSubjectCatalog.subjects.values.toList()

    var selectedDay by remember { mutableIntStateOf(preselectedDay) }
    var selectedSubject by remember { mutableStateOf(subjects.first()) }
    val sessionStart = TimeOfDay.normalize(session.startTime)
    var startTime by remember { mutableStateOf(sessionStart.orEmpty()) }
    var endTime by remember {
        mutableStateOf(sessionStart?.let {
            java.time.LocalTime.parse(it).plusMinutes(30).toString()
        }.orEmpty())
    }
    var teacherName by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var requiresTextbook by remember { mutableStateOf(true) }
    var requiresWorkbook by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphic(elevation = NeumorphicElevation.HIGH, cornerRadius = SlotifyShapes.XLargeDp)
                .background(SlotifyColors.SurfaceCard, SlotifyShapes.XLarge)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ts.addSlotTitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = SlotifyColors.TextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = SlotifyColors.TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = SlotifyColors.BorderSubtle)

                Text(session.label(ts), color = SlotifyColors.TextPrimary)

                // Day Selector
                Text(ts.dayLabel, style = MaterialTheme.typography.labelMedium, color = SlotifyColors.TextSecondary)
                LazyRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(days) { (dayName, dayIdx) ->
                        val isSel = selectedDay == dayIdx
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(SlotifyShapes.Small)
                                .background(if (isSel) SlotifyColors.KpmSkyBlue else SlotifyColors.CanvasBase)
                                .selectable(isSel, role = Role.RadioButton) { selectedDay = dayIdx }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (isSel) "✓ " + dayName else dayName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else SlotifyColors.TextPrimary
                            )
                        }
                    }
                }

                // Subject Picker
                Text(ts.subjectLabel, style = MaterialTheme.typography.labelMedium, color = SlotifyColors.TextSecondary)
                Text(
                    if (LocalAppLanguage.current == AppLanguage.EN) selectedSubject.nameEn else selectedSubject.nameBm,
                    color = SlotifyColors.TextPrimary
                )
                FlowRow(
                    Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subjects.forEach { subject ->
                        val selected = subject.code == selectedSubject.code
                        val name = if (LocalAppLanguage.current == AppLanguage.EN) subject.nameEn else subject.nameBm
                        Box(
                            Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(SlotifyShapes.Small)
                                .background(if (selected) MaterialTheme.colorScheme.primary else SlotifyColors.CanvasBase)
                                .selectable(selected, role = Role.RadioButton) { selectedSubject = subject }
                                .semantics { contentDescription = name }.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (selected) "✓ " + subject.code else subject.code,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else SlotifyColors.TextPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Time inputs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            ts.startTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = SlotifyColors.TextSecondary
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { if (it.length <= 5) startTime = it },
                            placeholder = { Text("08:00") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = ts.startTimeLabel },
                            shape = SlotifyShapes.Small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SlotifyColors.KpmSkyBlue,
                                unfocusedBorderColor = SlotifyColors.BorderSubtle,
                                focusedTextColor = SlotifyColors.TextPrimary,
                                unfocusedTextColor = SlotifyColors.TextPrimary
                            )
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            ts.endTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = SlotifyColors.TextSecondary
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { if (it.length <= 5) endTime = it },
                            placeholder = { Text("08:30") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = ts.endTimeLabel },
                            shape = SlotifyShapes.Small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SlotifyColors.KpmSkyBlue,
                                unfocusedBorderColor = SlotifyColors.BorderSubtle,
                                focusedTextColor = SlotifyColors.TextPrimary,
                                unfocusedTextColor = SlotifyColors.TextPrimary
                            )
                        )
                    }
                }

                // Teacher name
                Text(
                    ts.teacherNameLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SlotifyColors.TextSecondary
                )
                OutlinedTextField(
                    value = teacherName,
                    onValueChange = { teacherName = it },
                    placeholder = { Text(ts.teacherNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = ts.teacherNameLabel },
                    shape = SlotifyShapes.Small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SlotifyColors.KpmSkyBlue,
                        unfocusedBorderColor = SlotifyColors.BorderSubtle,
                        focusedTextColor = SlotifyColors.TextPrimary,
                        unfocusedTextColor = SlotifyColors.TextPrimary
                    )
                )

                // Room / location
                Text(
                    ts.roomLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SlotifyColors.TextSecondary
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    placeholder = { Text(ts.roomPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = ts.roomLabel },
                    shape = SlotifyShapes.Small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SlotifyColors.KpmSkyBlue,
                        unfocusedBorderColor = SlotifyColors.BorderSubtle,
                        focusedTextColor = SlotifyColors.TextPrimary,
                        unfocusedTextColor = SlotifyColors.TextPrimary
                    )
                )

                // Book toggles
                if (!selectedSubject.isRehat) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(SlotifyShapes.Small)
                                .background(if (requiresTextbook) SlotifyColors.KpmSkyBlue.copy(0.1f) else SlotifyColors.CanvasBase)
                                .toggleable(requiresTextbook, role = Role.Checkbox) { requiresTextbook = it }
                                .padding(8.dp)
                        ) {
                            Checkbox(checked = requiresTextbook, onCheckedChange = null)
                            Text(
                                ts.textbookToggle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlotifyColors.TextPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(SlotifyShapes.Small)
                                .background(if (requiresWorkbook) SlotifyColors.ActionAmber.copy(0.1f) else SlotifyColors.CanvasBase)
                                .toggleable(requiresWorkbook, role = Role.Checkbox) { requiresWorkbook = it }
                                .padding(8.dp)
                        ) {
                            Checkbox(checked = requiresWorkbook, onCheckedChange = null)
                            Text(
                                ts.workbookToggle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlotifyColors.TextPrimary
                            )
                        }
                    }
                }

                // Confirm Button
                val normalizedStart = TimeOfDay.normalize(startTime)
                val normalizedEnd = TimeOfDay.normalize(endTime)
                val timesValid = normalizedStart != null && normalizedEnd != null && normalizedStart < normalizedEnd
                if (!timesValid && startTime.isNotBlank() && endTime.isNotBlank()) {
                    Text(
                        ts.invalidTimeMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlotifyColors.EnglishRed
                    )
                }
                Button(
                    enabled = timesValid,
                    onClick = {
                        val slot = TimetableSlotEntity(
                            id = UUID.randomUUID().toString(),
                            sessionId = session.id,
                            dayOfWeek = selectedDay,
                            periodIndex = (existingSlots.filter { it.dayOfWeek == selectedDay }
                                .maxOfOrNull { it.periodIndex } ?: 0) + 1,
                            startTime = normalizedStart!!,
                            endTime = normalizedEnd!!,
                            subjectCode = selectedSubject.code,
                            subjectName = selectedSubject.nameBm,
                            teacherName = teacherName.ifBlank { null },
                            room = room.trim().ifBlank { null },
                            isRehat = selectedSubject.isRehat,
                            requiresTextbook = if (selectedSubject.isRehat) false else requiresTextbook,
                            requiresWorkbook = if (selectedSubject.isRehat) false else requiresWorkbook
                        )
                        onConfirm(slot)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SlotifyColors.KpmSkyBlue),
                    shape = SlotifyShapes.Medium
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        ts.saveSlotButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewModeTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(SlotifyShapes.Large)
            .background(if (isSelected) SlotifyColors.Brand else Color.Transparent)
            .heightIn(min = 48.dp)
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isSelected) Icons.Default.Check else icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else SlotifyColors.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else SlotifyColors.TextPrimary
            )
        }
    }
}

@Composable
private fun RealtimeClassTrackerCard(
    activeSlot: TimetableSlotEntity?,
    nextSlot: TimetableSlotEntity?,
    simulatedTime: String,
    onSimulateMorning: () -> Unit,
    onSimulateNoon: () -> Unit,
    onSimulateAfternoon: () -> Unit,
    onLive: () -> Unit
) {
    val ts = strings.timetableUi
    val language = LocalAppLanguage.current
    Column(
        Modifier.fillMaxWidth().background(SlotifyColors.SurfaceCard, SlotifyShapes.Large).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(strings.realtimeTrackerTitle + " · " + simulatedTime, color = SlotifyColors.TextPrimary)
        LazyRow {
            item { TextButton(onClick = onLive) { Text(ts.simLiveChip) } }
            item { TextButton(onClick = onSimulateMorning) { Text("08:15") } }
            item { TextButton(onClick = onSimulateNoon) { Text("10:15") } }
            item { TextButton(onClick = onSimulateAfternoon) { Text("14:30") } }
        }
        Text(
            strings.ongoingStatus + ": " + (activeSlot?.summary(language) ?: ts.noClassOrBreak),
            color = SlotifyColors.TextPrimary
        )
        Text(
            strings.nextStatus + ": " + (nextSlot?.summary(language) ?: ts.sessionFinished),
            color = SlotifyColors.TextPrimary
        )
    }
}

/** "Room • Teacher" when both are known, else whichever exists. */
internal fun slotPlaceLine(slot: TimetableSlotEntity): String? =
    listOfNotNull(slot.room?.takeIf { it.isNotBlank() }, slot.teacherName?.takeIf { it.isNotBlank() })
        .joinToString(" • ")
        .ifBlank { null }
