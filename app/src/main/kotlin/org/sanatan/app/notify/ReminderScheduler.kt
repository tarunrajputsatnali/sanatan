package org.sanatan.app.notify

import org.sanatan.core.events.AlarmPlan
import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.MainActivity
import org.sanatan.app.R
import org.sanatan.app.SanatanApp
import org.sanatan.app.data.Lead
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.data.Reminder
import org.sanatan.app.ui.Format
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Keeps one alarm set: the next reminder due. When it fires, [ReminderReceiver] posts every
 * notification that is due and sets the next alarm. Works offline.
 */
object ReminderScheduler {
    const val CHANNEL = "reminders_v2"
    /** Alarm-style channel: alarm sound, high importance. Channel sound cannot change later, hence the version. */
    const val ALARM_CHANNEL = "reminder_alarms_v1"
    private const val HORIZON_DAYS = 400

    data class Due(val at: Instant, val reminder: Reminder, val observance: Observance)

    fun fireTime(r: Reminder, o: Observance, zone: TimeZone): Instant =
        org.sanatan.core.events.AlertTime.at(o.date, r.offset, r.minutes, zone)

    /** Every reminder occurrence from [after] within the horizon, earliest first. */
    suspend fun upcoming(context: Context, after: Instant): List<Due> {
        val app = context.applicationContext as SanatanApp
        val settings = app.settings.current()
        val reminders = app.reminders.current().filter { it.enabled }
        if (reminders.isEmpty()) return emptyList()
        val zone = TimeZone.of(settings.place.timeZone)
        val today = after.toLocalDateTime(zone).date
        // An alert dated well away from its occasion can belong to one in the previous year, or two years on.
        val years = (if (reminders.any { it.offset > 0 }) listOf(today.year - 1) else emptyList()) + listOf(today.year, today.year + 1) +
            (if (reminders.any { it.offset < -30 }) listOf(today.year + 2) else emptyList())
        val obs = org.sanatan.core.festival.mergeYears(*years.map { app.panchang.observances(settings.place, it) }.toTypedArray())
        val out = ArrayList<Due>()
        for (r in reminders) for (o in obs) {
            if (o.id != r.targetId) continue
            val at = fireTime(r, o, zone)
            if (at > after && at < after + (HORIZON_DAYS * 24 * 60).minutes) out += Due(at, r, o)
        }
        return out.sortedBy { it.at }
    }

    /** One alert of a personal event: its reminder (NOTIFY) or its alarm (REMIND), for the occurrence on [date]. */
    data class EventDue(val at: Instant, val event: PersonalEvent, val date: LocalDate, val style: org.sanatan.app.data.AlertStyle)

    /** Reminders and alarms of personal events after [after], earliest first. */
    suspend fun upcomingEvents(context: Context, after: Instant): List<EventDue> {
        val app = context.applicationContext as SanatanApp
        val events = app.events.current().filter { it.alerts.isNotEmpty() }
        if (events.isEmpty()) return emptyList()
        val zone = TimeZone.of(app.settings.current().place.timeZone)
        val today = after.toLocalDateTime(zone).date
        val from = today.minus(DatePeriod(days = 400))
        val to = today.plus(DatePeriod(days = HORIZON_DAYS + 400))
        val out = ArrayList<EventDue>()
        for (e in events) for (d in e.occurrences(from, to)) for ((style, alert) in e.alerts) {
            val at = e.alertAt(d, alert, zone)
            if (at > after && at < after + (HORIZON_DAYS * 24 * 60).minutes) out += EventDue(at, e, d, style)
        }
        return out.sortedBy { it.at }
    }

    /** Title and text of a personal event alarm: the name, and when it is. */
    suspend fun eventMessage(context: Context, due: EventDue): Pair<String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val hi = s.lang == Lang.HI
        val zone = TimeZone.of(s.place.timeZone)
        val today = due.at.toLocalDateTime(zone).date
        val daysTo = today.daysUntil(due.date)
        val whenText = when {
            daysTo == 0 -> if (hi) "आज" else "Today"
            daysTo == 1 -> if (hi) "कल" else "Tomorrow"
            daysTo == -1 -> if (hi) "कल था" else "Was yesterday"
            else -> f.longDate(due.date)
        }
        val time = if (due.event.allDay) (if (hi) "पूरा दिन" else "All day") else clockText(due.event.minutes, f)
        val notes = due.event.notes.trim().take(200)
        return due.event.name to ("$whenText · $time" + if (notes.isNotEmpty()) "\n$notes" else "")
    }

    private fun clockText(min: Int, f: Format): String {
        val h24 = min / 60; val mm = (min % 60).toString().padStart(2, '0')
        val t = if (f.settings.use24h) "${h24.toString().padStart(2, '0')}:$mm" else {
            val h = if (h24 % 12 == 0) 12 else h24 % 12
            val ampm = if (f.lang == Lang.HI) (if (h24 < 12) "पूर्वाह्न" else "अपराह्न") else (if (h24 < 12) "AM" else "PM")
            "$h:$mm $ampm"
        }
        return f.digits(t)
    }

    /**
     * Sets the one alarm for the next reminder. [catchUp] (boot, app update, app start) also rings at once
     * any alarm missed in the last few hours while nothing was armed (see [AlarmPlan]). Without it, the call
     * comes from a change the user made, and times already past are left alone.
     */
    suspend fun reschedule(context: Context, catchUp: Boolean = false) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val app = context.applicationContext as SanatanApp
        val pi = alarmIntent(context)
        val now = Clock.System.now()
        val look = now - AlarmPlan.CATCH_UP
        val due = upcoming(context, look).map { it.at } + upcomingEvents(context, look).map { it.at }
        val from = if (catchUp) AlarmPlan.catchUpFrom(now, ms(app.reminders.lastFired()), ms(app.reminders.lastEdited())) else null
        if (!catchUp) app.reminders.setLastEdited(now.toEpochMilliseconds())
        val next = AlarmPlan.next(due, now, from)
        if (next == null) { am.cancel(pi); return }
        val t = next.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            // A real alarm clock entry: exact, shown in the status bar and lock screen like other alarms.
            val show = PendingIntent.getActivity(
                context, 3, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, "reminders"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    private fun ms(v: Long): Instant? = if (v > 0) Instant.fromEpochMilliseconds(v) else null

    /** Which reminders and event alarms to ring now: due since the last ring (or last change), at most 6 hours back. */
    suspend fun dueNow(context: Context, now: Instant): Pair<List<Due>, List<EventDue>> {
        val app = context.applicationContext as SanatanApp
        val from = AlarmPlan.catchUpFrom(now, ms(app.reminders.lastFired()), ms(app.reminders.lastEdited()))
        val until = now + 1.minutes
        return upcoming(context, from).filter { it.at <= until } to upcomingEvents(context, from).filter { it.at <= until }
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        // A channel's sound cannot change once made, so the chime came with a new channel.
        nm.deleteNotificationChannel("reminders")
        val reminders = NotificationChannel(CHANNEL, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH)
        reminders.setSound(AlertCard.chime(context), AlertCard.chimeAttributes)
        reminders.enableVibration(true)
        nm.createNotificationChannel(reminders)
        val alarm = NotificationChannel(ALARM_CHANNEL, context.getString(R.string.channel_alarms), NotificationManager.IMPORTANCE_HIGH)
        alarm.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        )
        alarm.enableVibration(true)
        alarm.vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
        alarm.setBypassDnd(false)
        nm.createNotificationChannel(alarm)
        DailyNotifier.ensureChannel(context)
    }

    fun canNotify(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Text such as "Ekadashi tomorrow. Fast begins at sunrise, 6:58 AM. Parana Thursday 7:01 to 9:12 AM." */
    suspend fun message(context: Context, due: Due): Pair<String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val o = due.observance
        val hi = s.lang == Lang.HI
        val zone = TimeZone.of(s.place.timeZone)
        val daysTo = due.at.toLocalDateTime(zone).date.daysUntil(o.date)
        val name = if (hi) o.nameHi else o.nameEn
        val whenText = when {
            daysTo == 0 -> if (hi) "आज" else "today"
            daysTo == 1 -> if (hi) "कल" else "tomorrow"
            daysTo > 1 -> if (hi) "${f.num(daysTo)} दिन में" else "in ${f.num(daysTo)} days"
            daysTo == -1 -> if (hi) "कल था" else "was yesterday"
            else -> if (hi) "${f.num(-daysTo)} दिन पहले था" else "was ${f.num(-daysTo)} days ago"
        }
        val title = "$name $whenText"
        val body = StringBuilder()
        val day = app.panchang.day(s.place, o.date)
        if (o.recurring?.name == "EKADASHI") {
            day.sunrise?.let { body.append(if (hi) "व्रत सूर्योदय (${f.time(it)}) से। " else "Fast begins at sunrise, ${f.time(it)}. ") }
            if (o.paranaStart != null && o.paranaEnd != null) {
                val wd = f.weekday(o.paranaStart!!)
                body.append(if (hi) "पारण $wd ${f.time(o.paranaStart!!)} से ${f.time(o.paranaEnd!!)}।" else "Parana $wd ${f.time(o.paranaStart!!)} to ${f.time(o.paranaEnd!!)}.")
            }
        } else {
            body.append(f.longDate(o.date))
            day.sunrise?.let { body.append(if (hi) " · सूर्योदय ${f.time(it)}" else " · Sunrise ${f.time(it)}") }
        }
        return title to body.toString()
    }

    private fun openIntent(context: Context, code: Int, route: String?) = PendingIntent.getActivity(
        context, code, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun completeIntent(context: Context, id: Int, key: String) = PendingIntent.getBroadcast(
        context, id * 10 + 4, Intent(context, AlarmActionReceiver::class.java).setAction(AlarmActionReceiver.COMPLETE)
            .putExtra("id", id).putExtra("key", key),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun isHindi(context: Context): Boolean =
        runCatching { kotlinx.coroutines.runBlocking { (context.applicationContext as SanatanApp).settings.current().lang } }.getOrNull() == Lang.HI

    /** A normal notification ("Notify me"): the app's chime, opens [route]; [key] adds "Mark complete". */
    fun notify(context: Context, id: Int, title: String, body: String, route: String?, key: String? = null) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val hi = isHindi(context)
        val open = openIntent(context, id, route)
        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .setAutoCancel(true)
        AlertCard.style(context, b, AlertCard.Kind.REMINDER, title, body, hi)
        if (key != null) b.addAction(0, if (hi) "✓ पूरा हुआ" else "✓ Mark complete", completeIntent(context, id, key))
        b.addAction(0, if (hi) "ऐप खोलें" else "Open app", open)
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(id, b.build())
    }

    /**
     * Rings like an alarm: alarm sound that repeats until dismissed, full screen over the lock screen when
     * allowed, with Complete (when [key] is given), Snooze (10 minutes) and Dismiss.
     */
    fun post(context: Context, id: Int, title: String, body: String, key: String? = null, route: String? = null) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, id, AlarmActivity.intent(context, id, title, body, key, route),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getBroadcast(
            context, id * 10 + 1, Intent(context, AlarmActionReceiver::class.java).setAction(AlarmActionReceiver.DISMISS).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snooze = PendingIntent.getBroadcast(
            context, id * 10 + 2, Intent(context, AlarmActionReceiver::class.java).setAction(AlarmActionReceiver.SNOOZE)
                .putExtra("id", id).putExtra("title", title).putExtra("body", body).putExtra("key", key).putExtra("route", route),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val hi = isHindi(context)
        val b = NotificationCompat.Builder(context, ALARM_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .setOngoing(true)
        AlertCard.style(context, b, AlertCard.Kind.ALARM, title, body, hi)
        if (key != null) b.addAction(0, if (hi) "✓ पूरा हुआ" else "✓ Complete", completeIntent(context, id, key))
        b.addAction(0, if (hi) "बाद में" else "Snooze", snooze)
        b.addAction(0, if (hi) "बंद करें" else "Dismiss", dismiss)
        val n = b.build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
