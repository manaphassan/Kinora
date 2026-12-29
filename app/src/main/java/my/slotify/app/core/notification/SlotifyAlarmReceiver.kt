package my.slotify.app.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import my.slotify.app.core.data.currentAppStrings
import my.slotify.app.core.time.SchoolDay
import java.time.LocalDate

/** Daily reminders depend only on the school week and app language. */
class SlotifyAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_EVENING_ATTIRE = "my.slotify.app.ACTION_EVENING_ATTIRE"
        const val ACTION_MORNING_TRANSIT = "my.slotify.app.ACTION_MORNING_TRANSIT"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val today = LocalDate.now()
        val schoolDate = when (action) {
            ACTION_EVENING_ATTIRE -> today.plusDays(1)
            ACTION_MORNING_TRANSIT -> today
            else -> return
        }
        if (SchoolDay.isWeekend(schoolDate)) return

        val appContext = context.applicationContext
        val pending = goAsync()
        scope.launch {
            try {
                val s = appContext.currentAppStrings().systemUi
                when (action) {
                    ACTION_EVENING_ATTIRE -> SlotifyNotificationManager.showAttireReminder(appContext, s)
                    ACTION_MORNING_TRANSIT -> SlotifyNotificationManager.showTransitAlert(appContext, s)
                }
            } catch (e: Exception) {
                Log.e("SlotifyAlarmReceiver", "Failed to build routine reminder", e)
            } finally {
                pending.finish()
            }
        }
    }

}
