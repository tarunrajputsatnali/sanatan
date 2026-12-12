package org.sanatan.app.ui.screens

import org.sanatan.app.ui.theme.softTopEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.sanatan.app.data.AppSettings
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.ui.LocalBarSpace
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.components.DetailIcons
import org.sanatan.app.ui.go
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass
import org.sanatan.core.cycle.CycleRange
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang

/** One thing on one date in the Planner. A date's card lists them in [order]. */
internal sealed class DayEntry(val date: LocalDate, val order: Int) {
    class Govt(date: LocalDate, val holiday: GazettedHolidays.Holiday) : DayEntry(date, 0)
    class Own(date: LocalDate, val name: String) : DayEntry(date, 1)
    class Occasion(val obs: Observance) : DayEntry(obs.date, 2)
    class Mine(date: LocalDate, val event: PersonalEvent, val day: Int = 1, val length: Int = 1) : DayEntry(date, 3)
    class Period(val range: CycleRange, val first: Boolean) : DayEntry(range.start, 4)
}

/** Government and the user's own holidays from [from] to [to] whose name matches [query]. */
internal fun holidayEntries(s: AppSettings, from: LocalDate, to: LocalDate, query: String): List<DayEntry> {
    val q = query.trim().lowercase()
    return generateSequence(from) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= to }.flatMap { d ->
        GazettedHolidays.on(d).filter { q.isEmpty() || it.nameEn.lowercase().contains(q) || it.nameHi.contains(query.trim()) }
            .map { DayEntry.Govt(d, it) as DayEntry } +
            s.customHolidaysOn(d).filter { q.isEmpty() || it.name.lowercase().contains(q) }.map { DayEntry.Own(d, it.name) }
    }.toList()
}

/** Whether the occasion [o] is the same day the government holiday is for, so the two share a row. */
private fun sameDay(o: Observance, h: GazettedHolidays.Holiday): Boolean {
    // Either name may be the longer one: "Vijayadashami (Dussehra)" and "Dussehra", "Christmas" and "Christmas Day".
    fun within(part: String, whole: String) = Regex("\\b${Regex.escape(part)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(whole)
    return within(h.nameEn, o.nameEn) || within(o.nameEn, h.nameEn)
}

/**
 * The Planner list: month headings, then one card per date with everything on that date inside.
 * [top] adds anything that goes above the first month.
 */
@Composable
internal fun PlannerList(nav: NavController, entries: List<DayEntry>, today: LocalDate, reminderIds: Set<String>, top: LazyListScope.() -> Unit = {}) {
    val f = LocalFormat.current
    val days = entries.sortedWith(compareBy<DayEntry> { it.date }.thenBy { it.order }
        .thenBy { if (it is DayEntry.Mine && !it.event.allDay) it.event.minutes else -1 })
        .groupBy { it.date }.entries.toList()
    LazyColumn(Modifier.fillMaxSize().softTopEdge(), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalBarSpace.current)) {
        top()
        if (days.isEmpty()) item(key = "none") {
            Text(f.str.nothingFound, style = MaterialTheme.typography.bodyMedium, color = org.sanatan.app.ui.theme.Sanatan.Muted, modifier = Modifier.padding(8.dp))
        }
        for ((ym, month) in days.groupBy { it.key.year * 100 + it.key.month.number }) {
            item(key = "h$ym") {
                Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                    modifier = Modifier.animateItem().padding(top = 10.dp, bottom = 6.dp))
            }
            // Cards fade and slide into place when the filter or search changes.
            itemsIndexed(month, key = { _, day -> "d${day.key}" }) { i, day ->
                DayCard(nav, day.key, day.value, today, reminderIds, Modifier.animateItem().riseIn(i))
            }
        }
    }
}

@Composable
private fun DayCard(nav: NavController, date: LocalDate, all: List<DayEntry>, today: LocalDate, reminderIds: Set<String>, modifier: Modifier) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val shape = RoundedCornerShape(14.dp)
    // A government holiday that is also an occasion of the day is shown once, as a tag on the occasion's row.
    val govt = all.filterIsInstance<DayEntry.Govt>()
    val occasions = all.filterIsInstance<DayEntry.Occasion>()
    val merged = govt.filter { g -> occasions.any { sameDay(it.obs, g.holiday) } }
    val entries = all - merged.toSet()
    fun faded(e: DayEntry) = (e is DayEntry.Occasion && e.obs.minor) || (e is DayEntry.Mine && date < today)
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).glass(shape).padding(horizontal = 12.dp, vertical = 8.dp)) {
        val holiday = s.isHoliday(date)
        val onlyCycle = entries.all { it is DayEntry.Period }
        val badge = when { onlyCycle -> CycleColors.RoseBg; holiday -> Sanatan.Holiday.copy(alpha = 0.12f); else -> Sanatan.Blue100 }
        val number = when { onlyCycle -> CycleColors.RoseText; holiday -> Sanatan.Holiday; else -> Sanatan.Blue900 }
        Column(
            Modifier.padding(top = 4.dp).then(if (entries.all(::faded)) Modifier.alpha(0.6f) else Modifier)
                .widthIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(badge).padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.num(date.day), style = MaterialTheme.typography.titleMedium, color = number)
            Text(str.weekdaysShort[date.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall, color = number, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            entries.forEachIndexed { i, e ->
                if (i > 0) Divider()
                val dim = if (faded(e)) Modifier.alpha(0.6f) else Modifier
                when (e) {
                    is DayEntry.Govt -> EntryRow(Icons.Rounded.BeachAccess, if (f.lang == Lang.HI) e.holiday.nameHi else e.holiday.nameEn,
                        str.govtHoliday, dim, tint = Sanatan.Holiday) { nav.go(Routes.day(date)) }
                    is DayEntry.Own -> EntryRow(Icons.Rounded.BeachAccess, e.name, str.myHoliday, dim, tint = Sanatan.Holiday) { nav.go(Routes.HOLIDAY_SETTINGS) }
                    is DayEntry.Occasion -> {
                        val o = e.obs
                        // Just the name (the description is one tap away); a period also shows its dates.
                        val sub = o.endDate?.let { "${f.shortDate(o.date)} – ${f.shortDate(it)}" }.orEmpty()
                        EntryRow(DetailIcons.category(o.category.name), o.title(f.lang), sub, dim, alarm = o.id in reminderIds,
                            tag = if (merged.any { sameDay(o, it.holiday) }) str.holidayLegend else null) { nav.go(Routes.festival(o.key)) }
                    }
                    is DayEntry.Mine -> {
                        val ev = e.event
                        val sub = listOfNotNull(
                            if (e.length > 1) str.dayOfSpan(f.num(e.day), f.num(e.length)) else null,
                            if (ev.allDay) null else clock(ev.minutes, f),
                            str.repeatShort(ev.repeat).ifEmpty { null },
                            ev.notes.trim().lineSequence().firstOrNull()?.ifEmpty { null },
                        ).joinToString(" · ").ifEmpty { str.myEvents }
                        EntryRow(Icons.Rounded.EventNote, ev.name, sub, dim, alarm = ev.remind) { nav.go(Routes.editEvent(ev.id)) }
                    }
                    is DayEntry.Period -> {
                        val r = e.range
                        val label = when { today in r -> str.cycleInProgress; e.first -> str.cycleNext; else -> str.cycleExpected }
                        EntryRow(Icons.Rounded.WaterDrop, label, "${f.shortDate(r.start)} – ${f.shortDate(r.end)} · ${str.days(f.num(r.days))}",
                            dim, tint = CycleColors.RoseText, onClick = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    icon: ImageVector, title: String, sub: String, modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified, alarm: Boolean = false, tag: String? = null, onClick: (() -> Unit)?,
) {
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                org.sanatan.app.ui.components.IconBadge(icon, tint, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (tag != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(tag, style = MaterialTheme.typography.labelSmall, color = Sanatan.Holiday, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Sanatan.Holiday.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 1.dp))
                }
            }
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (alarm) Icon(Icons.Rounded.AlarmOn, null, tint = Sanatan.Blue600, modifier = Modifier.padding(start = 8.dp).size(18.dp))
    }
}
