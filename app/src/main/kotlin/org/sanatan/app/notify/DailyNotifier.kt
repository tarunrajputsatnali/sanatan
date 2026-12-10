package org.sanatan.app.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.MainActivity
import org.sanatan.app.R
import org.sanatan.app.SanatanApp
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.Routes
import org.sanatan.core.festival.Greetings
import org.sanatan.core.i18n.Lang
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The one App Notification, no setup needed: every morning (default 7 AM)
 * "Good Morning <Name>! Happy <Festival>!" on a famous festival, else "Good Morning <Name>!",
 * with a line inviting the user to open the app. The time and on/off are in Settings, Advanced settings.
 * One alarm is kept set: the next morning in the city's time zone.
 */
object DailyNotifier {
    const val CHANNEL = "daily"
    private const val ID = 7001

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** The next morning slot after [now]; null when App Notifications are off. */
    private fun nextSlot(now: Instant, zone: TimeZone, s: org.sanatan.app.data.AppSettings): Instant? {
        if (!s.morningOn) return null
        val today = now.toLocalDateTime(zone).date
        return listOf(0, 1).map { add -> today.plus(DatePeriod(days = add)).atStartOfDayIn(zone) + s.morningMin.minutes }
            .firstOrNull { it > now + 1.minutes }
    }

    suspend fun reschedule(context: Context) {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = nextSlot(Clock.System.now(), TimeZone.of(s.place.timeZone), s)
        val pi = PendingIntent.getBroadcast(
            context, 2, Intent(context, DailyReceiver::class.java).putExtra(EXTRA_SLOT, "morning"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
        if (at == null) return
        val t = at.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    private const val EXTRA_SLOT = "slot"

    /** Title and text of the morning App Notification for the day of [now]. */
    suspend fun morning(context: Context, now: Instant): Pair<String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val today = now.toLocalDateTime(f.zone).date
        val wish = Greetings.forDay(app.panchang.allOn(s.place, today), today)
        return message(s.lang, s.name, wish?.let { if (s.lang == Lang.HI) it.hi else it.en })
    }

    /**
     * "Good Morning Lu! Happy Diwali! 🙏" / "Check today's day, auspicious timings and more." / "Plan your day: add your events."
     * [festival] null on ordinary days. Hindi needs native review.
     */
    fun message(lang: Lang, name: String, festival: String?): Pair<String, String> {
        val n = name.trim()
        return if (lang == Lang.HI) {
            val hello = if (n.isEmpty()) "सुप्रभात!" else "सुप्रभात $n!"
            val title = if (festival != null) "$hello $festival की शुभकामनाएँ! 🙏" else "$hello 🙏"
            title to "आज का दिन, शुभ मुहूर्त और बहुत कुछ देखें।\nअपने दिन की योजना बनाएँ: अपने इवेंट जोड़ें।"
        } else {
            val hello = if (n.isEmpty()) "Good Morning!" else "Good Morning $n!"
            val title = if (festival != null) "$hello Happy $festival! 🙏" else "$hello 🙏"
            title to "Check today's day, auspicious timings and more.\nPlan your day: add your events."
        }
    }

    fun post(context: Context, id: Int, title: String, body: String, route: String?, addEventAction: Pair<String, String>? = null) {
        if (!ReminderScheduler.canNotify(context)) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, route)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = androidx.core.app.NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .apply {
                if (addEventAction != null) {
                    val add = PendingIntent.getActivity(
                        context, id + 1, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, addEventAction.first)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    addAction(0, addEventAction.second, add)
                }
            }
            .build()
        @Suppress("MissingPermission")
        androidx.core.app.NotificationManagerCompat.from(context).notify(id, n)
    }

    /** Runs when the morning alarm fires (or late, if the phone was asleep: skipped after 3 hours). */
    suspend fun fire(context: Context, @Suppress("UNUSED_PARAMETER") slot: String?) {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val now = Clock.System.now()
        val local = now.toLocalDateTime(TimeZone.of(s.place.timeZone))
        val minutes = local.hour * 60 + local.minute
        if (s.morningOn && minutes in s.morningMin - 5..s.morningMin + 3 * 60) {
            val (t, b) = morning(context, now)
            // Tap opens the Calendar on today; the "Add event" button opens Add Event for today.
            post(context, ID, t, b, null, addEventAction = Routes.addEvent(local.date) to (if (s.lang == Lang.HI) "इवेंट जोड़ें" else "Add event"))
        }
        reschedule(context)
    }
}

class DailyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val slot = intent.getStringExtra("slot")
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try { DailyNotifier.fire(context, slot) } finally { pending.finish() }
        }
    }
}
