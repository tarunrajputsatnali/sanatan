package org.sanatan.app.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.data.AppSettings
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.MonthSystem
import kotlin.time.Instant

/** Formats times and dates in the selected city's time zone, language and digit style. */
class Format(val settings: AppSettings) {
    val lang = settings.lang
    val str = Strings(lang)
    val zone: TimeZone = TimeZone.of(settings.place.timeZone)

    fun digits(s: String) = if (lang == Lang.HI && settings.devanagariDigits) Names.devanagariDigits(s) else s
    fun num(n: Int) = digits(n.toString())

    fun time(i: Instant): String {
        val t = i.toLocalDateTime(zone)
        val s = if (settings.use24h) {
            "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
        } else {
            val h = if (t.hour % 12 == 0) 12 else t.hour % 12
            val ampm = if (lang == Lang.HI) (if (t.hour < 12) "पूर्वाह्न" else "अपराह्न") else (if (t.hour < 12) "AM" else "PM")
            "$h:${t.minute.toString().padStart(2, '0')} $ampm"
        }
        return digits(s)
    }

    /** Short time for tight spaces: "7:01" plus "AM"/"PM" (English) or 24-hour (Hindi words are too long). */
    fun timeShort(i: Instant): Pair<String, String> {
        val t = i.toLocalDateTime(zone)
        val mm = t.minute.toString().padStart(2, '0')
        if (settings.use24h || lang == Lang.HI) return digits("${t.hour.toString().padStart(2, '0')}:$mm") to ""
        val h = if (t.hour % 12 == 0) 12 else t.hour % 12
        return digits("$h:$mm") to (if (t.hour < 12) "AM" else "PM")
    }

    /** Time, with a short date when it falls on another day than [day]. */
    fun timeOn(i: Instant, day: LocalDate): String {
        val d = i.toLocalDateTime(zone).date
        return if (d == day) time(i) else "${time(i)}, ${shortDate(d)}"
    }

    fun range(a: Instant, b: Instant) = "${time(a)} – ${time(b)}"

    fun weekday(i: Instant) = str.weekdaysLong[i.toLocalDateTime(zone).date.dayOfWeek.isoDayNumber % 7]
    fun weekday(d: LocalDate) = str.weekdaysLong[d.dayOfWeek.isoDayNumber % 7]

    fun shortDate(d: LocalDate) = "${num(d.day)} ${str.monthsGregorian[d.month.number - 1].take(if (lang == Lang.HI) 10 else 3)}"
    /** "14 – 17 Jun", or "30 Dec – 2 Jan" across months. */
    fun range(from: LocalDate, to: LocalDate) =
        if (from.year == to.year && from.month == to.month) "${num(from.day)} – ${shortDate(to)}" else "${shortDate(from)} – ${shortDate(to)}"
    fun longDate(d: LocalDate) = "${weekday(d)}, ${num(d.day)} ${str.monthsGregorian[d.month.number - 1]} ${num(d.year)}"
    fun monthTitle(year: Int, month: Int) = "${str.monthsGregorian[month - 1]} ${num(year)}"

    fun tithiLine(p: DayPanchang): String {
        val t = p.tithi
        return "${Names.paksha(t.paksha, lang)} ${Names.tithi(t, lang)}"
    }

    /** Hindu month for the day, in the chosen month system, e.g. "Margashirsha". */
    fun hinduMonth(p: DayPanchang): String {
        val idx = p.month.index(settings.monthSystem, p.paksha)
        val name = Names.month(idx, lang)
        return if (p.month.adhik) "${Names.adhik(lang)} $name" else name
    }

    fun samvat(p: DayPanchang) = "${str.vikramSamvat} ${num(p.vikramSamvat)}"
}
