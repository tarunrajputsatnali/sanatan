package org.sanatan.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.sanatan.app.SanatanApp
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val app = context.applicationContext as SanatanApp
                val now = Clock.System.now()
                val last = Instant.fromEpochMilliseconds(app.reminders.lastFired())
                // Everything due since the last run, but not older than 6 hours (phone was off).
                val from = maxOf(last, now - 6.hours)
                val due = ReminderScheduler.upcoming(context, from - 1.hours).filter { it.at > from && it.at <= now + 1.hours / 60 }
                for (d in due) {
                    val (title, body) = ReminderScheduler.message(context, d)
                    ReminderScheduler.post(context, d.observance.key.hashCode(), title, body)
                }
                val dueEvents = ReminderScheduler.upcomingEvents(context, from - 1.hours).filter { it.at > from && it.at <= now + 1.hours / 60 }
                for (d in dueEvents) {
                    val (title, body) = ReminderScheduler.eventMessage(context, d)
                    ReminderScheduler.post(context, "${d.event.id}@${d.date}".hashCode(), title, body)
                }
                app.reminders.setLastFired(now.toEpochMilliseconds())
                ReminderScheduler.reschedule(context)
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
            try { ReminderScheduler.reschedule(context); DailyNotifier.reschedule(context); CycleReminder.reschedule(context) } finally { pending.finish() }
        }
    }
}
