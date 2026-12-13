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
import androidx.compose.ui.unit.Velocity
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.data.AlertEntry
import org.sanatan.app.notify.AlarmActionReceiver
import org.sanatan.app.ui.app
import kotlin.time.Instant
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
    /** A reminder or alarm that has been marked complete, shown among past things. */
    class Alert(date: LocalDate, val alert: AlertEntry) : DayEntry(date, 5)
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

private fun inOrder(entries: List<DayEntry>) = entries.sortedWith(compareBy<DayEntry> { it.date }.thenBy { it.order }
    .thenBy { if (it is DayEntry.Mine && !it.event.allDay) it.event.minutes else -1 })
    .groupBy { it.date }.entries.toList()

/**
 * The Planner list: what is pending, then month headings with one card per date and everything on that date inside.
 * [past] stays out of sight until the list is pulled down from its top; [top] adds anything above the first month.
 */
@Composable
internal fun PlannerList(
    nav: NavController, entries: List<DayEntry>, today: LocalDate, reminderIds: Set<String>,
    past: List<DayEntry> = emptyList(), top: LazyListScope.() -> Unit = {},
) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val a = app()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val alerts by a.alerts.entries.collectAsStateWithLifecycle(initialValue = emptyList())
    val events by a.events.events.collectAsStateWithLifecycle<List<PersonalEvent>?>(initialValue = null)
    // An alert of an event that has since been deleted is nothing to complete.
    val known = events?.map { it.id }?.toSet()
    val live = alerts.filter { it.eventId == null || known == null || it.eventId in known }
    val pending = live.filter { !it.done }.sortedByDescending { it.firedAt }
    val zone = TimeZone.of(s.place.timeZone)
    val done = live.filter { it.done }.map {
        DayEntry.Alert(Instant.fromEpochMilliseconds(it.firedAt).toLocalDateTime(zone).date, it)
    }

    val days = inOrder(entries)
    val pastDays = inOrder(past + done)
    var showPast by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val pullDistance = with(LocalDensity.current) { 72.dp.toPx() }
    val hasPast by rememberUpdatedState(pastDays.isNotEmpty())
    // Pulling down when the list is already at its top brings in the past, above what is on screen.
    val pull = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                pulled = if (available.y > 0) pulled + available.y else 0f
                return Offset.Zero
            }
            // Shown when the finger lifts, so the drag itself cannot carry the list on into the oldest days.
            override suspend fun onPreFling(available: Velocity): Velocity {
                val enough = pulled > pullDistance && hasPast && !showPast
                pulled = 0f
                if (!enough) return Velocity.Zero
                showPast = true
                return available
            }
        }
    }
    // Once shown, stay where the upcoming part begins, with the latest past days just above it.
    var placed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showPast, pastDays.size) {
        if (showPast && !placed && pastDays.isNotEmpty()) {
            val pastItems = pastDays.size + pastDays.map { it.key.year * 100 + it.key.month.number }.distinct().size
            listState.scrollToItem(pastItems)
            listState.animateScrollBy(-pullDistance * 3)
            placed = true
        }
    }

    fun LazyListScope.months(list: List<Map.Entry<LocalDate, List<DayEntry>>>, prefix: String) {
        for ((ym, month) in list.groupBy { it.key.year * 100 + it.key.month.number }) {
            item(key = "${prefix}h$ym") {
                Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                    modifier = Modifier.animateItem().padding(top = 10.dp, bottom = 6.dp))
            }
            // Cards fade and slide into place when the filter or search changes.
            itemsIndexed(month, key = { _, day -> "${prefix}d${day.key}" }) { i, day ->
                DayCard(nav, day.key, day.value, today, reminderIds, Modifier.animateItem().riseIn(i))
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().softTopEdge().nestedScroll(pull), state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalBarSpace.current)) {
        if (showPast) {
            months(pastDays, "p")
            item(key = "now") {
                Text(f.str.upcomingHeading, style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue700,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            }
        } else if (pastDays.isNotEmpty()) {
            item(key = "pull") {
                Row(Modifier.fillMaxWidth().clickable { showPast = true }.heightIn(min = 40.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Sanatan.Muted, modifier = Modifier.size(18.dp))
                    Text(f.str.pullForPast, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
                }
            }
        }
        if (pending.isNotEmpty()) item(key = "due") {
            PendingCard(nav, pending) { alert -> scope.launch { AlarmActionReceiver.markComplete(context, alert.key) } }
        }
        top()
        if (days.isEmpty()) item(key = "none") {
            Text(f.str.nothingFound, style = MaterialTheme.typography.bodyMedium, color = org.sanatan.app.ui.theme.Sanatan.Muted, modifier = Modifier.padding(8.dp))
        }
        months(days, "")
    }
}

/** Reminders and alarms that went off and were not marked complete: the newest one, and the rest behind "+N". */
@Composable
private fun PendingCard(nav: NavController, pending: List<AlertEntry>, onComplete: (AlertEntry) -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(14.dp)
    var all by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).animateContentSize().glass(shape)
        .background(Sanatan.Holiday.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        val more = pending.size - 1
        // The whole heading opens and closes the rest.
        Row(Modifier.fillMaxWidth().then(if (more > 0) Modifier.clickable(role = Role.Button) { all = !all } else Modifier)
            .heightIn(min = if (more > 0) 40.dp else 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(f.str.pending, style = MaterialTheme.typography.titleSmall, color = Sanatan.Holiday, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            if (more > 0) Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Sanatan.Holiday.copy(alpha = 0.12f))
                .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("+${f.num(more)}", style = MaterialTheme.typography.labelMedium, color = Sanatan.Holiday, fontWeight = FontWeight.Bold)
                Icon(if (all) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = Sanatan.Holiday,
                    modifier = Modifier.size(18.dp))
            }
        }
        (if (all) pending else pending.take(1)).forEachIndexed { i, alert ->
            if (i > 0) Divider()
            Row(Modifier.fillMaxWidth().clickable { nav.go(alert.route) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(alert.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${f.shortDate(LocalDate.parse(alert.date))} · ${if (alert.alarm) f.str.alarmLabel else f.str.reminderLabel}",
                        style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = { onComplete(alert) }, contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Sanatan.Blue100, contentColor = Sanatan.Blue700)) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(f.str.markComplete, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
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
                    is DayEntry.Alert -> EntryRow(Icons.Rounded.CheckCircle, e.alert.title,
                        "${if (e.alert.alarm) str.alarmLabel else str.reminderLabel} · ${str.completed}", dim) { nav.go(e.alert.route) }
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
