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
 * Optional reminder a few days before an expected period, at 9 AM. The wording is deliberately
 * discreet ("Personal reminder"), and the lock screen shows only a generic line.
 */
object CycleReminder {
    private const val NOTIFICATION_ID = 7003
    private const val AT_MINUTES = 9 * 60

    /** Alarm times of upcoming reminders after [after], earliest first. */
    private suspend fun upcoming(context: Context, after: Instant): List<Instant> {
        val app = context.applicationContext as SanatanApp
        val c = app.cycle.current()
        if (!c.active || !c.remind) return emptyList()
        val zone = TimeZone.of(app.settings.current().place.timeZone)
        val today = after.toLocalDateTime(zone).date
        return c.periods(today.minus(DatePeriod(days = 10)), today.plus(DatePeriod(days = 400)))
            .map { it.start.minus(DatePeriod(days = c.remindDaysBefore)).atStartOfDayIn(zone) + AT_MINUTES.minutes }
            .filter { it > after }
            .sorted()
    }

    private fun intent(context: Context) = PendingIntent.getBroadcast(
        context, 4, Intent(context, CycleReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun reschedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = intent(context)
        am.cancel(pi)
        val next = upcoming(context, Clock.System.now()).firstOrNull() ?: return
        val t = next.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    suspend fun fire(context: Context) {
        val app = context.applicationContext as SanatanApp
        val now = Clock.System.now()
        // Post only if a reminder was due in the last 6 hours (not after the phone was off for days).
        val due = upcoming(context, now - 6.hours).any { it <= now + 1.minutes }
        if (due && ReminderScheduler.canNotify(context)) {
            val str = Strings(app.settings.current().lang)
            DailyNotifier.ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, NOTIFICATION_ID,
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, "calendar")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val public = NotificationCompat.Builder(context, DailyNotifier.CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(str.cycleNotifTitle)
                .build()
            val n = NotificationCompat.Builder(context, DailyNotifier.CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(str.cycleNotifTitle)
                .setContentText(str.cycleNotifBody)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(public)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            @Suppress("MissingPermission")
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n)
        }
        reschedule(context)
    }
}

class CycleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try { CycleReminder.fire(context) } finally { pending.finish() }
        }
    }
}
