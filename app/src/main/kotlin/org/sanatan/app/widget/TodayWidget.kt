package org.sanatan.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.MainActivity
import org.sanatan.app.R
import org.sanatan.app.SanatanApp
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.Routes
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.Muhurat
import org.sanatan.core.panchang.MuhuratKind
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Home-screen widget: today's Gregorian and Hindu date, tithi, the main festival or vrat (else the
 * nakshatra), and the current or next key muhurat. Follows the app's language and city.
 * Never shows personal events or cycle data. Tap opens Today.
 *
 * Refreshed at midnight and when the shown muhurat starts or ends (a non-waking alarm, so it costs
 * no battery while the phone sleeps), on boot, time and time zone changes, city or language change,
 * after the background precompute, and every time the app opens.
 */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refreshAsync(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refreshAsync(context)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAsync(context)
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(context))
    }

    private fun refreshAsync(context: Context) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try { updateAll(context) } finally { pending.finish() }
        }
    }

    /** What the widget shows, worked out once and drawn for every size. */
    private class Content(
        val day: String, val weekdayMonth: String, val monthYear: String, val weekday: String, val city: String,
        val hinduMonth: String, val tithi: String, val main: String, val isFestival: Boolean,
        val sunrise: String?, val sunset: String?, val muhurat: String?,
    )

    companion object {
        const val ACTION_REFRESH = "org.sanatan.app.widget.REFRESH"
        private val KEY_KINDS = setOf(MuhuratKind.BRAHMA_MUHURTA, MuhuratKind.ABHIJIT, MuhuratKind.RAHU_KAAL, MuhuratKind.YAMAGANDA, MuhuratKind.GODHULI)

        /** Redraws every placed widget. Safe to call often; does nothing when none is placed. */
        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
            if (ids.isEmpty()) return
            val app = context.applicationContext as SanatanApp
            val s = app.settings.current()
            val f = Format(s)
            val zone = TimeZone.of(s.place.timeZone)
            val now = Clock.System.now()
            val today = now.toLocalDateTime(zone).date
            val p = app.panchang.day(s.place, today)
            // Festivals need the year worked out; use it when cached, otherwise wait briefly and show the nakshatra.
            val obs = if (app.panchang.hasYear(s.place, today.year)) app.panchang.allOn(s.place, today)
                else withTimeoutOrNull(4_000) { app.panchang.allOn(s.place, today) } ?: emptyList()
            val top = obs.filter { !it.minor && it.recurring?.name != "PANCHAK" && it.category.name != "PERIOD" }
                .sortedBy { when (it.category.name) { "FESTIVAL" -> 0; "VRAT" -> 1; "JAYANTI" -> 2; "SANKRANTI" -> 3; else -> 4 } }
                .firstOrNull()
            val hi = s.lang == Lang.HI
            val nak = "${if (hi) "नक्षत्र" else "Nakshatra"}: ${Names.nakshatra(p.nakshatras.first().value, s.lang)}"
            val main = top?.let { if (hi) it.nameHi else it.nameEn } ?: nak

            // The muhurat to show: the one under way, else the next today, else tomorrow's first.
            val (m, label) = pickMuhurat(p, now) ?: run {
                val p2 = app.panchang.day(s.place, today.plus(DatePeriod(days = 1)))
                pickMuhurat(p2, now)?.let { Triple(it.first, if (hi) "कल" else "Tomorrow", p2) }
            } ?: Triple(null, "", p)
            val muhuratText = m?.let {
                val l = when (label) { "now" -> f.str.now; "next" -> f.str.next; else -> label }
                "$l: ${Names.muhurat(it.kind, s.lang)} ${f.range(it.start, it.end)}"
            }

            val c = Content(
                day = f.num(today.day),
                weekdayMonth = "${f.weekday(today)}, ${f.str.monthsGregorian[today.month.number - 1]}",
                monthYear = "${f.str.monthsGregorian[today.month.number - 1]} ${f.num(today.year)}",
                weekday = f.weekday(today),
                city = if (hi) s.place.nameHi ?: s.place.name else s.place.name,
                hinduMonth = f.hinduMonth(p),
                tithi = f.tithiLine(p),
                main = main,
                isFestival = top != null,
                sunrise = p.sunrise?.let { f.time(it) },
                sunset = p.sunset?.let { f.time(it) },
                muhurat = muhuratText,
            )
            val scale = context.resources.configuration.fontScale
            for (id in ids) {
                val views = if (Build.VERSION.SDK_INT >= 31) {
                    // The launcher picks the layout that fits the widget's current size.
                    RemoteViews(SIZES.associateWith { build(context, c, it.width, it.height, scale) })
                } else {
                    val o = manager.getAppWidgetOptions(id)
                    val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250).toFloat()
                    val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110).toFloat()
                    build(context, c, w, h, scale)
                }
                runCatching { manager.updateAppWidget(id, views) }
            }

            // Next redraw: when the shown muhurat starts or ends, and at midnight at the latest.
            val midnight = today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
            val change = m?.let { if (it.start > now) it.start else it.end }
            scheduleRefresh(context, listOfNotNull(midnight, change).filter { it > now }.min())
        }

        private fun pickMuhurat(p: DayPanchang, now: Instant): Triple<Muhurat, String, DayPanchang>? {
            val list = p.muhurats.filter { it.kind in KEY_KINDS }.sortedBy { it.start }
            list.firstOrNull { it.start <= now && now < it.end }?.let { return Triple(it, "now", p) }
            list.firstOrNull { it.start > now }?.let { return Triple(it, "next", p) }
            return null
        }

        private val SIZES = listOf(SizeF(110f, 60f), SizeF(110f, 110f), SizeF(250f, 60f), SizeF(250f, 110f), SizeF(250f, 180f))

        /**
         * One layout for a size: small under 220 dp wide, medium above. Lines are dropped from the bottom
         * when the height (with the phone's font size) cannot hold them, so nothing is clipped.
         */
        private fun build(context: Context, c: Content, w: Float, h: Float, fontScale: Float): RemoteViews {
            val line = 19f * fontScale
            val fit = ((h - 22f) / line).toInt()
            val v: RemoteViews
            if (w < 220f) {
                v = RemoteViews(context.packageName, R.layout.widget_small)
                v.setTextViewText(R.id.w_day, c.day)
                v.setTextViewText(R.id.w_date, c.weekdayMonth)
                v.setTextViewText(R.id.w_hindu, c.tithi)
                v.setTextViewText(R.id.w_main, c.main)
                // Day number counts as two lines.
                v.setViewVisibility(R.id.w_date, if (fit >= 3) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_hindu, if (fit >= 2) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_main, if (fit >= 4) View.VISIBLE else View.GONE)
            } else {
                // Same look as the app's blue date card. The date block counts as two lines.
                v = RemoteViews(context.packageName, R.layout.widget_today)
                v.setTextViewText(R.id.w_day, c.day)
                v.setTextViewText(R.id.w_month, c.monthYear)
                v.setTextViewText(R.id.w_weekday, c.weekday)
                v.setTextViewText(R.id.w_city, c.city)
                v.setTextViewText(R.id.w_tithi, c.tithi)
                v.setTextViewText(R.id.w_hmonth, c.hinduMonth)
                v.setTextViewText(R.id.w_main, c.main)
                // A festival gets the white chip, as in the app; the nakshatra a plain one.
                v.setInt(R.id.w_main, "setBackgroundResource", if (c.isFestival) R.drawable.widget_chip_strong else R.drawable.widget_chip)
                v.setTextColor(R.id.w_main, if (c.isFestival) 0xFF1D4ED8.toInt() else 0xFFFFFFFF.toInt())
                v.setTextViewText(R.id.w_sunrise, c.sunrise ?: "")
                v.setTextViewText(R.id.w_sunset, c.sunset ?: "")
                v.setViewVisibility(R.id.w_sunrise, if (c.sunrise != null) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_sunset, if (c.sunset != null) View.VISIBLE else View.GONE)
                v.setTextViewText(R.id.w_muhurat, c.muhurat ?: "")
                v.setViewVisibility(R.id.w_chips, if (fit >= 3) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_sun, if (fit >= 4 && (c.sunrise != null || c.sunset != null)) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_muhurat, if (fit >= 6 && c.muhurat != null) View.VISIBLE else View.GONE)
            }
            v.setOnClickPendingIntent(R.id.widget_root, openToday(context))
            return v
        }

        private fun openToday(context: Context) = PendingIntent.getActivity(
            context, 90,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, Routes.CALENDAR)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun refreshIntent(context: Context) = PendingIntent.getBroadcast(
            context, 91, Intent(context, TodayWidget::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** A non-waking alarm: if the phone sleeps, the widget redraws as soon as the screen turns on. */
        private fun scheduleRefresh(context: Context, at: Instant) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            am.set(AlarmManager.RTC, at.toEpochMilliseconds() + 1_000, refreshIntent(context))
        }
    }
}
