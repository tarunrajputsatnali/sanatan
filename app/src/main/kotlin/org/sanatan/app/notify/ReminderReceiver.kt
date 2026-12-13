package org.sanatan.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.sanatan.app.SanatanApp
import org.sanatan.app.data.AlertEntry
import org.sanatan.app.data.AlertStyle
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as SanatanApp
                val now = Clock.System.now()
                // Everything due since the last ring, not older than 6 hours (phone was off), not past when last edited.
                val (due, dueEvents) = ReminderScheduler.dueNow(context, now)
                // A reminder posts a normal notification, an alarm rings. Both are logged so they can be marked complete.
                for (d in due) {
                    val (title, body) = ReminderScheduler.message(context, d)
                    val id = "${d.observance.key}#${d.reminder.style}".hashCode()
                    val key = AlertEntry.festivalKey(d.observance.key)
                    val route = "festival/${android.net.Uri.encode(d.observance.key)}"
                    val name = if (app.settings.current().lang == org.sanatan.core.i18n.Lang.HI) d.observance.nameHi else d.observance.nameEn
                    app.alerts.fired(AlertEntry(key, name, d.observance.date.toString(), route, now.toEpochMilliseconds(), d.reminder.style == AlertStyle.REMIND), id)
                    if (d.reminder.style == AlertStyle.NOTIFY) ReminderScheduler.notify(context, id, title, body, route, key)
                    else ReminderScheduler.post(context, id, title, body, key, route)
                }
                for (d in dueEvents) {
                    val (title, body) = ReminderScheduler.eventMessage(context, d)
                    val id = "${d.event.id}@${d.date}#${d.style}".hashCode()
                    val key = AlertEntry.eventKey(d.event.id, d.date.toString())
                    val route = "event/edit/${android.net.Uri.encode(d.event.id)}"
                    app.alerts.fired(AlertEntry(key, d.event.name, d.date.toString(), route, now.toEpochMilliseconds(), d.style == AlertStyle.REMIND), id)
                    if (d.style == AlertStyle.NOTIFY) ReminderScheduler.notify(context, id, title, body, route, key)
                    else ReminderScheduler.post(context, id, title, body, key, route)
                }
                // Up to the end of the window just posted, so an alarm a few seconds ahead does not ring twice.
                app.reminders.setLastFired((now + 1.minutes).toEpochMilliseconds())
                ReminderScheduler.reschedule(context, catchUp = true)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try { AlarmRearm.all(context, catchUp = true) } finally { pending.finish() }
        }
    }
}

/**
 * Arms every alarm again: personal reminders and event alarms, the daily notifications and cycle reminders.
 * Called on boot, after an app update, after a time or time zone change, at app start and whenever the app
 * comes to the front, because phones drop alarms in all of those cases. Each part is independent: one
 * failing never stops the others.
 */
object AlarmRearm {
    suspend fun all(context: Context, catchUp: Boolean) {
        runCatching { ReminderScheduler.reschedule(context, catchUp) }.onFailure { android.util.Log.w("SanatanAlarm", "reminders", it) }
        runCatching { DailyNotifier.reschedule(context) }.onFailure { android.util.Log.w("SanatanAlarm", "daily", it) }
        runCatching { CycleReminder.reschedule(context) }.onFailure { android.util.Log.w("SanatanAlarm", "cycle", it) }
        // The home-screen widget follows the same moments (new day after boot, time zone change, app open).
        runCatching { org.sanatan.app.widget.TodayWidget.updateAll(context) }.onFailure { android.util.Log.w("SanatanAlarm", "widget", it) }
    }
}
