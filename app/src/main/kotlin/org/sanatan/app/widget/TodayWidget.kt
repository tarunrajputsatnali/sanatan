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
import org.sanatan.app.ui.components.Ambient
import org.sanatan.app.ui.components.FestivalArt
import org.sanatan.app.ui.components.Motif
import org.sanatan.app.ui.components.ambientFor
import org.sanatan.app.ui.screens.title
import org.sanatan.core.festival.GazettedHolidays
import android.content.res.Configuration
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Home-screen widget: the Calendar tab's blue bar for today. Same gradient, themed background and sticker (festival art,
 * else the Moon), date, top tag with "+N" and the "Today" label; tapping opens the app on the Calendar. The background
 * and sticker are a still picture (a widget cannot animate). Follows the app's language and city.
 * Never shows personal events, custom holidays or cycle data.
 *
 * Refreshed at midnight (a non-waking alarm), on boot, time and time zone changes, city or language change,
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
            try { updateAll(context) } catch (t: Throwable) { android.util.Log.w("TodayWidget", "refresh failed", t) } finally { pending.finish() }
        }
    }

    /** What the widget shows, worked out once and drawn for every size. */
    private class Content(
        val day: String, val monthYear: String, val weekday: String, val todayLabel: String,
        val tag: String, val strong: Boolean, val more: Int, val moreText: String,
        val ambient: Ambient, val motif: Motif?, val tithi: Int?,
    )

    companion object {
        const val ACTION_REFRESH = "org.sanatan.app.widget.REFRESH"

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
            // Festivals need the year worked out; use it when cached, otherwise wait briefly and show without them.
            val obs = if (app.panchang.hasYear(s.place, today.year)) app.panchang.allOn(s.place, today)
                else withTimeoutOrNull(4_000) { app.panchang.allOn(s.place, today) } ?: emptyList()

            // The same tag list as the app's blue bar, minus personal events and cycle: holidays, festivals, tithi, month.
            val motif = FestivalArt.forDay(obs.filter { !it.minor })
            val specials = obs.filter { it.recurring?.name != "PANCHAK" && !it.minor }
                .sortedBy { if (motif != null && FestivalArt.motif(it) == motif) 0 else 1 }
            val hi = s.lang == Lang.HI
            val tags = buildList {
                for (h in GazettedHolidays.on(today)) add((f.str.govtHoliday + ": " + if (hi) h.nameHi else h.nameEn) to true)
                for (o in specials) add(o.title(s.lang) to true)
                add("${Names.paksha(p.paksha, s.lang)} ${Names.tithi(p.tithis.first().value, s.lang)}" to false)
                add(f.hinduMonth(p) to false)
            }
            val tithi = p.tithis.first().value.number
            val extra = tags.size - 1
            val c = Content(
                day = f.num(today.day),
                monthYear = "${f.str.monthsGregorian[today.month.number - 1]} ${f.num(today.year)}",
                weekday = f.weekday(today),
                todayLabel = f.str.today,
                tag = tags.first().first, strong = tags.first().second,
                more = extra, moreText = "+" + f.num(extra),
                ambient = ambientFor(motif, tithi), motif = motif, tithi = tithi,
            )
            val scale = context.resources.configuration.fontScale
            val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            for (id in ids) {
                val views = if (Build.VERSION.SDK_INT >= 31) {
                    // The launcher picks the layout that fits the widget's current size.
                    RemoteViews(SIZES.associateWith { build(context, c, it.width, it.height, scale, dark) })
                } else {
                    val o = manager.getAppWidgetOptions(id)
                    val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250).toFloat()
                    val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110).toFloat()
                    build(context, c, w, h, scale, dark)
                }
                runCatching { manager.updateAppWidget(id, views) }.onFailure { android.util.Log.w("TodayWidget", "update failed", it) }
            }

            // Next redraw at midnight.
            val midnight = today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
            if (midnight > now) scheduleRefresh(context, midnight)
        }

        private val SIZES = listOf(SizeF(110f, 110f), SizeF(250f, 110f), SizeF(250f, 150f), SizeF(250f, 220f))

        /** One layout for a size: small under 220 dp wide, medium above. Rows are dropped when the height cannot hold them. */
        private fun build(context: Context, c: Content, w: Float, h: Float, fontScale: Float, dark: Boolean): RemoteViews {
            val small = w < 220f
            val v = RemoteViews(context.packageName, if (small) R.layout.widget_small else R.layout.widget_today)
            // The sticker is hidden, as in the app, when the phone's text is very large.
            val sticker = fontScale <= 1.15f
            val bar = WidgetBar.render(context, w, h, dark, c.ambient, c.motif, c.tithi, if (small) 44f else 60f, sticker)
            v.setImageViewBitmap(R.id.w_bg, bar)
            v.setTextViewText(R.id.w_day, c.day)
            v.setTextViewText(R.id.w_month, c.monthYear)
            v.setTextViewText(R.id.w_weekday, c.weekday)
            v.setTextViewText(R.id.w_tag, c.tag)
            // A holiday or festival gets the white chip with blue text, as in the app.
            v.setInt(R.id.w_tag, "setBackgroundResource", if (c.strong) R.drawable.widget_chip_strong else R.drawable.widget_chip)
            v.setTextColor(R.id.w_tag, if (c.strong) 0xFF1D4ED8.toInt() else 0xFFFFFFFF.toInt())
            if (small) {
                v.setViewVisibility(R.id.w_tag, if (h >= 100f) View.VISIBLE else View.GONE)
            } else {
                v.setTextViewText(R.id.w_more, c.moreText)
                v.setViewVisibility(R.id.w_more, if (c.more > 0) View.VISIBLE else View.GONE)
                v.setTextViewText(R.id.w_today, c.todayLabel)
                v.setViewVisibility(R.id.w_tags, if (h >= 100f * fontScale.coerceAtLeast(1f)) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.w_today, if (h >= 140f * fontScale.coerceAtLeast(1f)) View.VISIBLE else View.GONE)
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
