package org.sanatan.app.notify

import android.Manifest
import android.app.AlarmManager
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
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.MainActivity
import org.sanatan.app.R
import org.sanatan.app.SanatanApp
import org.sanatan.app.data.Lead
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
    const val CHANNEL = "reminders"
    private const val HORIZON_DAYS = 400

    data class Due(val at: Instant, val reminder: Reminder, val observance: Observance)

    fun fireTime(r: Reminder, o: Observance, zone: TimeZone): Instant {
        val day: LocalDate
        val minutes: Int
        when (r.lead) {
            Lead.EVENING_BEFORE -> { day = o.date.minus(DatePeriod(days = 1)); minutes = 19 * 60 }
            Lead.MORNING_OF -> { day = o.date; minutes = 6 * 60 }
            Lead.CUSTOM -> { day = if (r.customDayBefore) o.date.minus(DatePeriod(days = 1)) else o.date; minutes = r.customMinutes }
        }
        return day.atStartOfDayIn(zone) + minutes.minutes
    }

    /** Every reminder occurrence from [after] within the horizon, earliest first. */
    suspend fun upcoming(context: Context, after: Instant): List<Due> {
        val app = context.applicationContext as SanatanApp
        val settings = app.settings.current()
        val reminders = app.reminders.current().filter { it.enabled }
        if (reminders.isEmpty()) return emptyList()
        val zone = TimeZone.of(settings.place.timeZone)
        val today = after.toLocalDateTime(zone).date
        val years = listOf(today.year, today.year + 1)
        val obs = years.flatMap { app.panchang.observances(settings.place, it) }
        val out = ArrayList<Due>()
        for (r in reminders) for (o in obs) {
            if (o.id != r.targetId) continue
            val at = fireTime(r, o, zone)
            if (at > after && at < after + (HORIZON_DAYS * 24 * 60).minutes) out += Due(at, r, o)
        }
        return out.sortedBy { it.at }
    }

    suspend fun reschedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmIntent(context)
        am.cancel(pi)
        val next = upcoming(context, Clock.System.now()).firstOrNull() ?: return
        val t = next.at.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** Text such as "Ekadashi tomorrow. Fast begins at sunrise, 6:58 AM. Parana Thursday 7:01 to 9:12 AM." */
    suspend fun message(context: Context, due: Due): Pair<String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val o = due.observance
        val hi = s.lang == Lang.HI
        val zone = TimeZone.of(s.place.timeZone)
        val tomorrow = due.at.toLocalDateTime(zone).date < o.date
        val name = if (hi) o.nameHi else o.nameEn
        val title = if (hi) "$name ${if (tomorrow) "कल" else "आज"}" else "$name ${if (tomorrow) "tomorrow" else "today"}"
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

    fun post(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
