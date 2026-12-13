package org.sanatan.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.MainActivity
import org.sanatan.app.R
import org.sanatan.app.SanatanApp
import org.sanatan.app.ui.Strings
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Optional reminder for an expected period, on the date and time the user picked, and a "did it start?" check-in on the
 * days just after it (10 AM, at most 3 days, only while no newer start is logged). The wording is deliberately
 * discreet ("Personal reminder"), and the lock screen shows only a generic line.
 */
object CycleReminder {
    private const val NOTIFICATION_ID = 7003
    const val CHECK_NOTIFICATION_ID = 7004
    private const val CHECK_AT_MINUTES = 10 * 60
    const val ACTION_YES = "org.sanatan.app.cycle.YES"
    const val ACTION_NOT_YET = "org.sanatan.app.cycle.NOT_YET"
    const val LOG_ROUTE = "cycle/log"

    private enum class Kind { REMIND, CHECK }

    /** Alarm times of upcoming reminders and check-ins after [after], earliest first. */
    private suspend fun upcoming(context: Context, after: Instant): List<Pair<Instant, Kind>> {
        val app = context.applicationContext as SanatanApp
        val c = app.cycle.current()
        if (!c.active) return emptyList()
        val zone = TimeZone.of(app.settings.current().place.timeZone)
        val today = after.toLocalDateTime(zone).date
        val reminders = if (!c.remind) emptyList() else c.periods(today.minus(DatePeriod(days = 400)), today.plus(DatePeriod(days = 400)))
            .map { it.start.minus(DatePeriod(days = c.remindDaysBefore)).atStartOfDayIn(zone) + c.remindMinutes.minutes to Kind.REMIND }
        val checks = c.checkDays().map { it.atStartOfDayIn(zone) + CHECK_AT_MINUTES.minutes to Kind.CHECK }
        return (reminders + checks).filter { it.first > after }.sortedBy { it.first }
    }

    private fun intent(context: Context) = PendingIntent.getBroadcast(
        context, 4, Intent(context, CycleReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun reschedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = intent(context)
        am.cancel(pi)
        // The cycle feature is never used for men, whatever was saved before.
        if (!(context.applicationContext as SanatanApp).settings.current().cycleAllowed) return
        val next = upcoming(context, Clock.System.now()).firstOrNull() ?: return
        val t = next.first.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    private fun openIntent(context: Context, id: Int, route: String) = PendingIntent.getActivity(
        context, id,
        Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun actionIntent(context: Context, action: String, code: Int) = PendingIntent.getBroadcast(
        context, code, Intent(context, CycleReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun fire(context: Context) {
        val app = context.applicationContext as SanatanApp
        val now = Clock.System.now()
        // Post only what was due in the last 6 hours (not after the phone was off for days).
        val due = upcoming(context, now - 6.hours).filter { it.first <= now + 1.minutes }.map { it.second }.toSet()
        if (due.isNotEmpty() && ReminderScheduler.canNotify(context)) {
            val str = Strings(app.settings.current().lang)
            val hi = app.settings.current().lang == org.sanatan.core.i18n.Lang.HI
            DailyNotifier.ensureChannel(context)
            val public = NotificationCompat.Builder(context, DailyNotifier.CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(str.cycleNotifTitle)
                .build()
            val nm = NotificationManagerCompat.from(context)
            if (Kind.REMIND in due && app.cycle.current().remindStyle == org.sanatan.app.data.AlertStyle.REMIND) {
                // "Remind me": rings like an alarm, with the same discreet words.
                ReminderScheduler.post(context, NOTIFICATION_ID, str.cycleNotifTitle, str.cycleNotifBody)
            } else if (Kind.REMIND in due) {
                val open = openIntent(context, NOTIFICATION_ID, "calendar")
                val b = NotificationCompat.Builder(context, DailyNotifier.CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(public)
                    .setContentIntent(open)
                    .setAutoCancel(true)
                AlertCard.style(context, b, AlertCard.Kind.PRIVATE, str.cycleNotifTitle, str.cycleNotifBody, hi)
                val n = b.addAction(0, if (hi) "ऐप खोलें" else "Open app", open).build()
                @Suppress("MissingPermission")
                nm.notify(NOTIFICATION_ID, n)
            }
            if (Kind.CHECK in due) {
                val b = NotificationCompat.Builder(context, DailyNotifier.CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(public)
                    .setContentIntent(openIntent(context, CHECK_NOTIFICATION_ID, LOG_ROUTE))
                    .addAction(0, str.cycleCheckYes, actionIntent(context, ACTION_YES, 41))
                    .addAction(0, str.cycleCheckNotYet, actionIntent(context, ACTION_NOT_YET, 42))
                    .addAction(0, if (hi) "ऐप खोलें" else "Open app", openIntent(context, CHECK_NOTIFICATION_ID, LOG_ROUTE))
                    .setAutoCancel(true)
                AlertCard.style(context, b, AlertCard.Kind.PRIVATE, str.cycleNotifTitle, str.cycleCheckBody, hi)
                val n = b.build()
                @Suppress("MissingPermission")
                nm.notify(CHECK_NOTIFICATION_ID, n)
            }
        }
        reschedule(context)
    }

    /** "Yes" on the check-in: log today as a period start. */
    suspend fun confirmToday(context: Context) {
        val app = context.applicationContext as SanatanApp
        val zone = TimeZone.of(app.settings.current().place.timeZone)
        app.cycle.logStart(Clock.System.now().toLocalDateTime(zone).date)
        NotificationManagerCompat.from(context).cancel(CHECK_NOTIFICATION_ID)
        reschedule(context)
    }
}

class CycleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    CycleReminder.ACTION_YES -> CycleReminder.confirmToday(context)
                    // "Not yet": just close it; the next day's check-in is already scheduled (3 days at most).
                    CycleReminder.ACTION_NOT_YET -> NotificationManagerCompat.from(context).cancel(CycleReminder.CHECK_NOTIFICATION_ID)
                    else -> CycleReminder.fire(context)
                }
            } finally { pending.finish() }
        }
    }
}
