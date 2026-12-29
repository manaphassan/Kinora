package my.slotify.app.core.notification

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import my.slotify.app.MainActivity
import my.slotify.app.core.designsystem.theme.EnSystemStrings
import my.slotify.app.core.designsystem.theme.SystemStrings
import java.util.Calendar

object SlotifyNotificationManager {

    const val CHANNEL_ATTIRE = "slotify_attire_channel"
    const val CHANNEL_TRANSIT = "slotify_transit_channel"
    const val CHANNEL_FINANCE = "slotify_finance_channel"

    const val NOTIFICATION_ID_TEST = 1001
    const val NOTIFICATION_ID_ATTIRE = 1002
    const val NOTIFICATION_ID_TRANSIT = 1003
    const val NOTIFICATION_ID_FINANCE = 1004
    private const val NOTIFICATION_ID_GEOFENCE = 3000

    /** Creates or renames the channels; call again with the new table when the language changes. */
    fun createNotificationChannels(context: Context, s: SystemStrings) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val attireChannel = NotificationChannel(
            CHANNEL_ATTIRE,
            s.channelAttireName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s.channelAttireDesc
            enableVibration(true)
        }

        val transitChannel = NotificationChannel(
            CHANNEL_TRANSIT,
            s.channelTransitName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = s.channelTransitDesc
            enableVibration(true)
        }

        val financeChannel = NotificationChannel(
            CHANNEL_FINANCE,
            s.channelFinanceName,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = s.channelFinanceDesc
        }

        notificationManager.createNotificationChannels(
            listOf(attireChannel, transitChannel, financeChannel)
        )

    }

    /**
     * Posts [notification] only when the user has granted POST_NOTIFICATIONS (Android 13+)
     * and notifications are enabled; silently drops it otherwise.
     */
    private fun notifySafely(context: Context, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id, notification)
        } catch (e: SecurityException) {
            Log.w("KinoraNotification", "Notification permission revoked", e)
        }
    }

    private fun getLaunchPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, 0, intent, flags)
    }

    // Keep named arguments for existing callers, but never forward their payloads to Android.
    @Suppress("UNUSED_PARAMETER")
    fun showTestNotification(context: Context, s: SystemStrings, title: String, message: String) {
        postReminder(
            context, s, CHANNEL_FINANCE, NOTIFICATION_ID_TEST, s.channelFinanceName,
            if (s === EnSystemStrings) "Open Kinora to review school fees."
            else "Buka Kinora untuk menyemak yuran sekolah."
        )
    }

    @Suppress("UNUSED_PARAMETER")
    fun showAttireReminder(
        context: Context, s: SystemStrings, childName: String = "", attire: String = "", books: String = ""
    ) {
        postReminder(
            context, s, CHANNEL_ATTIRE, NOTIFICATION_ID_ATTIRE, s.channelAttireName,
            if (s === EnSystemStrings) "Check tomorrow’s uniform and school books in Kinora."
            else "Semak pakaian seragam dan buku sekolah untuk esok dalam Kinora."
        )
    }

    @Suppress("UNUSED_PARAMETER")
    fun showTransitAlert(context: Context, s: SystemStrings, childName: String = "", transitMsg: String = "") {
        postReminder(
            context, s, CHANNEL_TRANSIT, NOTIFICATION_ID_TRANSIT, s.channelTransitName,
            if (s === EnSystemStrings) "Open Kinora to check transport arrangements and the transit bag."
            else "Buka Kinora untuk menyemak pengangkutan dan beg transit."
        )
    }

    @Suppress("UNUSED_PARAMETER")
    fun showGeofenceProximityAlert(
        context: Context,
        s: SystemStrings,
        locationName: String,
        distanceMeters: Double,
        eventType: String
    ) {
        postReminder(
            context, s, CHANNEL_TRANSIT, NOTIFICATION_ID_GEOFENCE, s.channelTransitName,
            if (s === EnSystemStrings) "Open Kinora to check the latest travel update."
            else "Buka Kinora untuk menyemak maklumat perjalanan terkini."
        )
    }

    private fun postReminder(
        context: Context, s: SystemStrings, channel: String, id: Int, title: String, body: String
    ) {
        createNotificationChannels(context, s)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(my.slotify.app.R.drawable.kinora_symbol)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getLaunchPendingIntent(context))
            .setAutoCancel(true)
            .build()
        notifySafely(context, id, notification)
    }

    fun scheduleDailyReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val immutableFlag = PendingIntent.FLAG_IMMUTABLE

        // Schedule Evening Attire Reminder at 8:30 PM (20:30)
        val eveningIntent = Intent(context, SlotifyAlarmReceiver::class.java).apply {
            action = SlotifyAlarmReceiver.ACTION_EVENING_ATTIRE
        }
        val eveningPending = PendingIntent.getBroadcast(
            context,
            2001,
            eveningIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag
        )

        val eveningCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            eveningCalendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            eveningPending
        )

        // Fix 2.4: Schedule Morning Transit Bag Drop alert at 06:30 AM (previously dead code)
        val morningIntent = Intent(context, SlotifyAlarmReceiver::class.java).apply {
            action = SlotifyAlarmReceiver.ACTION_MORNING_TRANSIT
        }
        val morningPending = PendingIntent.getBroadcast(
            context,
            2002,
            morningIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag
        )

        val morningCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            morningCalendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            morningPending
        )
    }
}
