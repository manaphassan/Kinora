package my.slotify.app.feature.dashboard

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.edit
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.database.TimetableSlotEntity
import my.slotify.app.core.designsystem.theme.DashboardStrings
import my.slotify.app.core.designsystem.theme.SlotifyColors
import my.slotify.app.core.designsystem.theme.strings
import my.slotify.app.core.profile.FamilyProfileData
import my.slotify.app.core.rewards.StarRewards
import java.time.LocalDate

data class BagItem(
    val id: String,
    val title: String,
    val category: String,
    val isMandatory: Boolean = true
)

object SchoolBagHelper {
    private const val PREFS_NAME = "slotify_bag_pack_prefs"

    fun isBagPackedToday(context: Context, studentId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayKey = LocalDate.now().toString()
        return prefs.getBoolean("packed_${studentId}_$todayKey", false)
    }

    fun setBagPackedToday(context: Context, studentId: String, packed: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayKey = LocalDate.now().toString()
        prefs.edit { putBoolean("packed_${studentId}_$todayKey", packed) }
    }

    fun getDefaultItemsForStudent(
        student: StudentEntity,
        slots: List<TimetableSlotEntity>,
        ds: DashboardStrings
    ): List<BagItem> {
        val subjectItems = slots
            .filter { !it.isRehat && (it.requiresTextbook || it.requiresWorkbook) }
            .distinctBy { it.subjectCode }
            .map { slot ->
                BagItem(
                    id = "sub-${slot.subjectCode}",
                    title = ds.bagSubjectBooksItem(slot.subjectName),
                    category = ds.bagCategoryStudyBooks
                )
            }

        val baseItems = FamilyProfileData.bagEssentials[student.id] ?: FamilyProfileData.defaultBagEssentials

        return if (subjectItems.isNotEmpty()) (subjectItems + baseItems).distinctBy { it.title } else baseItems
    }
}

/**
 * Checklist for the next school day's bag. When every item is ticked, [onAllPacked] is invoked;
 * the caller records the (idempotent, once-per-day) reward claim.
 */
@Composable
fun SchoolBagPackDialog(
    student: StudentEntity,
    tomorrowSlots: List<TimetableSlotEntity> = emptyList(),
    alreadyPacked: Boolean = false,
    onAllPacked: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val ds = strings.dashboardUi

    val bagItems = remember(student.id, tomorrowSlots, ds) {
        SchoolBagHelper.getDefaultItemsForStudent(student, tomorrowSlots, ds)
    }

    val checkedStates = remember(student.id, bagItems) {
        mutableStateMapOf<String, Boolean>().apply {
            bagItems.forEach { item -> put(item.id, alreadyPacked) }
        }
    }

    val totalCount = bagItems.size
    val checkedCount = checkedStates.values.count { it }
    val isAllChecked = checkedCount == totalCount && totalCount > 0

    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography

    LaunchedEffect(isAllChecked) {
        if (isAllChecked && !alreadyPacked) onAllPacked()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            contentColor = colors.onSurface
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PreparationIllustration(
                                isBag = true,
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(SlotifyColors.LightCanvasBase, RoundedCornerShape(16.dp))
                                    .padding(4.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = strings.bagDialogTitle,
                                    modifier = Modifier.semantics { heading() },
                                    style = type.headlineMedium
                                )
                                Text(student.fullName, style = type.bodyLarge)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Close, contentDescription = strings.close)
                            }
                        }
                    }
                    item {
                        Text(
                            text = strings.bagItemsProgress(checkedCount, totalCount),
                            style = type.labelMedium
                        )
                        LinearProgressIndicator(
                            progress = { if (totalCount > 0) checkedCount.toFloat() / totalCount else 0f },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            color = colors.primary,
                            trackColor = colors.surfaceVariant
                        )
                    }
                    items(bagItems, key = { it.id }) { item ->
                        val isChecked = checkedStates[item.id] == true
                        val ink = if (isChecked) SlotifyColors.DefaultKpmSkyBlue else colors.onSurface
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isChecked) SlotifyColors.BrandOnDark else colors.surfaceVariant)
                                .toggleable(value = isChecked, role = Role.Checkbox) { checked ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    checkedStates[item.id] = checked
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = SlotifyColors.DefaultKpmSkyBlue,
                                    checkmarkColor = SlotifyColors.LightCanvasBase,
                                    uncheckedColor = colors.onSurfaceVariant
                                )
                            )
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = type.bodyLarge, color = ink)
                                Text(
                                    text = item.category,
                                    style = type.labelMedium,
                                    color = if (isChecked) ink else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (isAllChecked) {
                    Row(
                        modifier = Modifier
                            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                            .background(SlotifyColors.DefaultStarGold, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = SlotifyColors.LightTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.bagStarsEarned(StarRewards.BAG_PACKED_STARS),
                            style = type.labelLarge,
                            color = SlotifyColors.LightTextPrimary
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    elevation = null,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isAllChecked) strings.done else strings.close, style = type.labelLarge)
                }
            }
        }
    }
}
