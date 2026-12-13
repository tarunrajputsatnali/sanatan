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
import kotlinx.datetime.LocalDate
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
 * The App Notifications, no setup needed: one every morning (default 7 AM), two kinds on alternate days.
 * Panchang: "Good Morning <Name>! Happy <Festival>!" (famous festivals only), tap opens today's Panchang.
 * Plan: "Good Morning <Name>! Plan your day", tap opens Add Event. The time and on/off are in Settings, Permissions.
 * One alarm is kept set: the next morning in the city's time zone.
 */
object DailyNotifier {
    const val CHANNEL = "daily_v2"
    private const val ID = 7001

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.deleteNotificationChannel("daily")
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_DEFAULT)
        channel.setSound(AlertCard.chime(context), AlertCard.chimeAttributes)
        nm.createNotificationChannel(channel)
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

    /** The two App Notifications, sent one per morning on alternate days. */
    enum class Kind { PANCHANG, PLAN }

    /**
     * Which one goes out on [date]: they take turns day by day, and a famous festival always gets the
     * Panchang one, so the wish is never skipped.
     */
    fun kindFor(date: LocalDate, festivalDay: Boolean): Kind =
        if (festivalDay || date.toEpochDays().toLong() % 2 == 0L) Kind.PANCHANG else Kind.PLAN

    /** Title, text and the screen a tap opens for the morning App Notification on the day of [now]. */
    suspend fun morning(context: Context, now: Instant): Triple<String, String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val today = now.toLocalDateTime(f.zone).date
        val wish = Greetings.forDay(app.panchang.allOn(s.place, today), today)
        return when (kindFor(today, wish != null)) {
            // Opens today's Panchang (with its Muhurat), on top of the Calendar.
            Kind.PANCHANG -> message(s.lang, s.name, wish?.let { if (s.lang == Lang.HI) it.hi else it.en }).let { Triple(it.first, it.second, Routes.day(today)) }
            Kind.PLAN -> plan(s.lang, s.name).let { Triple(it.first, it.second, Routes.addEvent(today)) }
        }
    }

    /**
     * Panchang day: "Good Morning Lu! Happy Diwali! 🙏" / "Tap to see today's Panchang and auspicious timings."
     * [festival] null on ordinary days. Hindi needs native review.
     */
    fun message(lang: Lang, name: String, festival: String?): Pair<String, String> {
        val n = name.trim()
        return if (lang == Lang.HI) {
            val hello = if (n.isEmpty()) "सुप्रभात!" else "सुप्रभात $n!"
            val title = if (festival != null) "$hello $festival की शुभकामनाएँ! 🙏" else "$hello 🙏"
            title to "आज का पंचांग और शुभ मुहूर्त देखने के लिए टैप करें।"
        } else {
            val hello = if (n.isEmpty()) "Good Morning!" else "Good Morning $n!"
            val title = if (festival != null) "$hello Happy $festival! 🙏" else "$hello 🙏"
            title to "Tap to see today's Panchang and auspicious timings."
        }
    }

    /** Plan day: "Good Morning Lu! Plan your day 📝" / "Tap to add today's events and set a reminder." Hindi needs native review. */
    fun plan(lang: Lang, name: String): Pair<String, String> {
        val n = name.trim()
        return if (lang == Lang.HI) {
            val hello = if (n.isEmpty()) "सुप्रभात!" else "सुप्रभात $n!"
            "$hello अपने दिन की योजना बनाएँ 📝" to "आज के इवेंट जोड़ने और रिमाइंडर लगाने के लिए टैप करें।"
        } else {
            val hello = if (n.isEmpty()) "Good Morning!" else "Good Morning $n!"
            "$hello Plan your day 📝" to "Tap to add today's events and set a reminder."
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
        val hi = Regex("[\\u0900-\\u097F]").containsMatchIn(title)
        // The button says what opens: today's Panchang, or a new event.
        val cta = when {
            route?.startsWith("day") == true -> if (hi) "पंचांग देखें" else "See Panchang"
            route?.startsWith("event") == true -> if (hi) "योजना बनाएँ" else "Plan my day"
            else -> if (hi) "ऐप खोलें" else "Open app"
        }
        val b = androidx.core.app.NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(open)
            .setAutoCancel(true)
        AlertCard.style(context, b, AlertCard.Kind.MORNING, title, body, hi)
        b.addAction(0, cta, open)
        if (addEventAction != null) {
            val add = PendingIntent.getActivity(
                context, id + 1, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, addEventAction.first)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.addAction(0, addEventAction.second, add)
        }
        val n = b.build()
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
            val (t, b, route) = morning(context, now)
            post(context, ID, t, b, route)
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
