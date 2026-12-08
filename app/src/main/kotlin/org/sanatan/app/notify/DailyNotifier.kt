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
import org.sanatan.app.data.NotifyType
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.screens.observanceWindow
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Automatic notifications, no setup needed:
 *  - Day before (default 6 PM): what tomorrow brings (Ekadashi, Purnima, Amavasya, festivals, national days), with time windows.
 *  - On the day (default 7 AM): good morning, today's tithi and festivals, key muhurats; tap opens today's Muhurat.
 * Both times can be changed or turned off, and each kind of day can be turned off, in Settings.
 * One alarm is kept set: the next enabled slot in the city's time zone.
 */
object DailyNotifier {
    const val CHANNEL = "daily"
    private const val EXTRA_SLOT = "slot"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_daily), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** Next enabled slot after [now], and whether it is the on-the-day one; null when both are off. */
    private fun nextSlot(now: Instant, zone: TimeZone, s: org.sanatan.app.data.AppSettings): Pair<Instant, Boolean>? {
        val today = now.toLocalDateTime(zone).date
        val cands = listOf(0, 1).flatMap { add ->
            val d = today.plus(DatePeriod(days = add))
            listOfNotNull(
                if (s.morningOn) (d.atStartOfDayIn(zone) + s.morningMin.minutes) to true else null,
                if (s.eveningOn) (d.atStartOfDayIn(zone) + s.eveningMin.minutes) to false else null,
            )
        }
        return cands.filter { it.first > now + 1.minutes }.minByOrNull { it.first }
    }

    suspend fun reschedule(context: Context) {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val slot = nextSlot(Clock.System.now(), TimeZone.of(s.place.timeZone), s)
        val pi = PendingIntent.getBroadcast(
            context, 2, Intent(context, DailyReceiver::class.java).putExtra(EXTRA_SLOT, if (slot?.second != false) "morning" else "evening"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
        val at = slot?.first ?: return
        val t = at.toEpochMilliseconds()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    private fun announced(list: List<Observance>, s: org.sanatan.app.data.AppSettings) =
        list.filter { o -> NotifyType.of(o)?.let { s.notifies(it) } ?: false }

    private fun name(o: Observance, lang: Lang) = if (lang == Lang.HI) o.nameHi else o.nameEn

    /** Title and text for tomorrow's observances; null when there is nothing to announce. */
    suspend fun evening(context: Context, now: Instant): Pair<String, String>? {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val hi = s.lang == Lang.HI
        val tomorrow = now.toLocalDateTime(f.zone).date.plus(DatePeriod(days = 1))
        val list = announced(app.panchang.allOn(s.place, tomorrow), s)
        if (list.isEmpty()) return null
        val names = list.joinToString(", ") { name(it, s.lang) }
        val title = if (hi) "कल: $names" else "Tomorrow: $names"
        val body = list.joinToString("\n") { o ->
            val w = observanceWindow(o, f)
            if (w != null) "${name(o, s.lang)} · $w" else name(o, s.lang)
        }
        return title to body
    }

    /** Good-morning title and text for today. */
    suspend fun morning(context: Context, now: Instant): Pair<String, String> {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val f = Format(s)
        val hi = s.lang == Lang.HI
        val today = now.toLocalDateTime(f.zone).date
        val p = app.panchang.day(s.place, today)
        val obs = app.panchang.allOn(s.place, today).filter { NotifyType.of(it) != null }
        val main = obs.firstOrNull { it.category.name == "FESTIVAL" } ?: obs.firstOrNull()
        val title = when {
            main != null && main.category.name == "FESTIVAL" -> if (hi) "${main.nameHi} की शुभकामनाएँ! 🙏" else "Happy ${main.nameEn}! 🙏"
            else -> if (hi) "सुप्रभात! 🙏" else "Good morning! 🙏"
        }
        val tithi = "${Names.paksha(p.paksha, s.lang)} ${Names.tithi(p.tithis.first().value, s.lang)}"
        val lines = ArrayList<String>()
        lines += "${Names.vara(p.vara, s.lang)} · ${f.hinduMonth(p)} · $tithi"
        if (obs.isNotEmpty()) lines += (if (hi) "आज: " else "Today: ") + obs.joinToString(", ") { name(it, s.lang) }
        val key = p.muhurats.filter { it.kind.name in setOf("ABHIJIT", "RAHU_KAAL") }
        if (key.isNotEmpty()) lines += key.joinToString(" · ") { "${Names.muhurat(it.kind, s.lang)} ${f.range(it.start, it.end)}" }
        lines += if (hi) "आज के मुहूर्त देखने के लिए टैप करें।" else "Tap to see today's Muhurat."
        return title to lines.joinToString("\n")
    }

    fun post(context: Context, id: Int, title: String, body: String, route: String?) {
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
            .build()
        @Suppress("MissingPermission")
        androidx.core.app.NotificationManagerCompat.from(context).notify(id, n)
    }

    /** Runs when the 7 AM or 6 PM alarm fires (or late, if the phone was asleep: skipped after 3 hours). */
    suspend fun fire(context: Context, slot: String?) {
        val app = context.applicationContext as SanatanApp
        val s = app.settings.current()
        val now = Clock.System.now()
        val local = now.toLocalDateTime(TimeZone.of(s.place.timeZone))
        val minutes = local.hour * 60 + local.minute
        val same = s.morningMin == s.eveningMin
        val doMorning = s.morningOn && (slot == "morning" || same) && minutes in s.morningMin - 5..s.morningMin + 3 * 60
        val doEvening = s.eveningOn && (slot == "evening" || same) && minutes in s.eveningMin - 5..s.eveningMin + 3 * 60
        if (doMorning) {
            val (t, b) = morning(context, now)
            post(context, 7001, t, b, Routes.muhurat(local.date))
        }
        if (doEvening) {
            evening(context, now)?.let { (t, b) ->
                post(context, 7002, t, b, "day/${local.date.plus(DatePeriod(days = 1))}")
            }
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
