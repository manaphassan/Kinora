package my.slotify.app.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import my.slotify.app.MainActivity
import my.slotify.app.R
import my.slotify.app.core.data.currentAppLanguage
import my.slotify.app.core.designsystem.theme.AppLanguage
import my.slotify.app.core.designsystem.theme.SystemStrings
import my.slotify.app.core.designsystem.theme.stringsFor

/** The launcher is outside the PIN boundary, even while the app is unlocked. */
class SlotifyAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        requestUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        // A cached pre-login widget may still send its old switch action.
        if (intent.action == "my.slotify.app.ACTION_SWITCH_STUDENT") requestUpdate(context)
        else super.onReceive(context, intent)
    }

    companion object {
        private const val PREFS_NAME = "slotify_widget_prefs"

        // MainActivity must request an update even if the old detailed widget used the same language.
        private const val PREF_LANGUAGE = "private_widget_language"

        internal fun cachedStrings(context: Context): SystemStrings? {
            val name = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(PREF_LANGUAGE, null)
            return AppLanguage.entries.firstOrNull { it.name == name }?.let { stringsFor(it).systemUi }
        }

        fun requestUpdate(context: Context) {
            if (!render(context, cachedStrings(context) ?: stringsFor(AppLanguage.BM).systemUi)) return
            val work = WorkManager.getInstance(context)
            work.cancelUniqueWork("slotify_widget_update_periodic")
            work.enqueueUniqueWork(
                "slotify_widget_update_once",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
            )
        }

        internal fun updateLanguage(context: Context, language: AppLanguage) {
            if (render(context, stringsFor(language).systemUi)) {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                    putString(PREF_LANGUAGE, language.name)
                }
            }
        }

        private fun render(context: Context, s: SystemStrings): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SlotifyAppWidgetProvider::class.java))
            if (ids.isEmpty()) return false

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val open = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val views = RemoteViews(context.packageName, R.layout.widget_slotify_class)
            // Hosts can reapply the layout to existing views. Clear old text as well as hiding it.
            for (id in intArrayOf(
                R.id.widget_child_name, R.id.widget_switch_child_btn, R.id.widget_live_badge,
                R.id.widget_zone_text, R.id.widget_zone_btn, R.id.widget_next_class,
                R.id.widget_books, R.id.widget_siblings_status, R.id.widget_attire
            )) {
                views.setTextViewText(id, "")
                views.setViewVisibility(id, View.GONE)
            }
            views.setViewVisibility(R.id.widget_zone_container, View.GONE)
            views.setTextViewText(R.id.widget_current_class, s.widgetFallbackCurrent)
            views.setTextViewText(
                R.id.widget_open_action,
                if (s === stringsFor(AppLanguage.EN).systemUi) "Sign in ➔" else "Log masuk ➔"
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            views.setOnClickPendingIntent(R.id.widget_child_header_container, open)
            views.setOnClickPendingIntent(R.id.widget_open_action, open)
            views.setOnClickPendingIntent(R.id.widget_switch_child_btn, null)
            views.setOnClickPendingIntent(R.id.widget_zone_container, null)
            manager.updateAppWidget(ids, views)
            return true
        }
    }
}

/** Also handles work persisted by earlier versions, without loading any family data. */
class WidgetUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val language = runCatching { applicationContext.currentAppLanguage() }.getOrDefault(AppLanguage.BM)
        SlotifyAppWidgetProvider.updateLanguage(applicationContext, language)
        return Result.success()
    }
}
