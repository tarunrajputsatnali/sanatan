package org.sanatan.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.SolidColor
import org.sanatan.app.ui.go
import org.sanatan.app.ui.Routes
import org.sanatan.app.data.MonthCell
import kotlinx.datetime.DayOfWeek
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.produceState
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.foundation.lazy.rememberLazyListState
import org.sanatan.app.ui.theme.softTopEdge
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.data.EventAlert
import org.sanatan.app.data.EventLead
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.LocalBarSpace
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalReducedMotion
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Motion
import org.sanatan.app.ui.app
import org.sanatan.app.ui.back
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.components.caption
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.todayIn
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.festival.LeaveBreak
import org.sanatan.core.festival.LeaveSuggester
import org.sanatan.core.i18n.Lang

/** Holiday settings > Suggested leaves: working days to take off so that holidays join into long breaks. */
@Composable
fun SuggestedLeavesScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    val today = todayIn(s.place.timeZone)
    var max by rememberSaveable { mutableIntStateOf(2) }
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    // Only events that still have an alert: turning it off in Alerts brings "Add reminder" back.
    val eventIds = remember(events) { events.filter { it.alerts.isNotEmpty() }.map { it.id }.toSet() }
    // Recomputed whenever the holiday settings change.
    val suggestions = remember(s, today, max) {
        LeaveSuggester.suggest(today, LocalDate(today.year + 1, 12, 31), max, s.holidayRules)
    }
    var adding by remember { mutableStateOf<LeaveBreak?>(null) }
    fun addReminder(b: LeaveBreak, style: AlertStyle, alert: EventAlert) {
        val first = b.leave.first()
        val e = PersonalEvent(
            id = eventId(b), name = f.str.leaveEventName(dateList(b.leave, f)), date = first.toString(),
            remind = true, lead = if (alert.offset == 0) EventLead.ON_DAY else EventLead.SPECIFIC,
            remindMinutes = alert.minutes, remindOffsetDays = -alert.offset, style = style,
            reminder = alert.takeIf { style == AlertStyle.NOTIFY }, alarm = alert.takeIf { style == AlertStyle.REMIND }, alertsV2 = true,
        )
        fun store() = scope.launch { a.events.upsert(e); ReminderScheduler.reschedule(ctx) }
        AlertGate.ensure(ctx, alarm = style == AlertStyle.REMIND, onDeclined = { store() }) { store() }
    }
    adding?.let { b ->
        AlertEditDialog(
            title = f.str.leaveEventName(dateList(b.leave, f)), style = AlertStyle.NOTIFY, offset = 0, minutes = null,
            passedFor = b.leave.first(), onDismiss = { adding = null },
            onSave = { st, off, min -> adding = null; addReminder(b, st, EventAlert(off, min)) },
        )
    }
    // Most days off for each leave day; then the longer break, then the earlier one.
    val best = suggestions.maxWithOrNull(compareBy<LeaveBreak> { it.days }.thenByDescending { it.start })
    // Every card starts closed; one at a time opens, with its calendar inside it.
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    val firstMonth = today.year * 100 + today.month.number
    val months = suggestions.groupBy { yearMonth(it.leave.first()) }.entries.toList()
    // Where each card sits in the list: the picker and the best break, then each month's heading and its cards.
    val places = remember(suggestions) {
        var i = 2
        buildMap { for ((_, breaks) in months) { i++; for (b in breaks) put(eventId(b), i++) } }
    }
    val list = rememberLazyListState()
    fun show(b: LeaveBreak) {
        val id = eventId(b)
        open = id
        chosen = yearMonth(b.leave.first())
        scope.launch { places[id]?.let { list.animateScrollToItem(it) } }
    }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.suggestedLeaves, onBack = { nav.back() })
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(f.str.maxLeaveDays, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(end = 12.dp))
                LeaveCount(max, Modifier.weight(1f)) { max = it; open = null }
            }
            LazyColumn(Modifier.fillMaxSize().softTopEdge(), state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + LocalBarSpace.current)) {
                item(key = "pick") {
                    for (y in today.year..today.year + 1) if (GazettedHolidays.year(y) == null)
                        Text(f.str.noOfficialList(f.num(y)), style = MaterialTheme.typography.caption, color = Sanatan.Warn, modifier = Modifier.padding(top = 8.dp))
                }
                if (best != null) item(key = "best") { BestBreak(best, Modifier.padding(top = 12.dp).riseIn(0)) { show(best) } }
                else item(key = "none") { NoSuggestions(today, max) }
                for ((ym, breaks) in months) {
                    item(key = "h$ym") {
                        Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.labelLarge, color = Sanatan.Muted,
                            modifier = Modifier.padding(start = 4.dp, top = 14.dp))
                    }
                    items(breaks, key = { eventId(it) }) { b ->
                        val id = eventId(b)
                        val opened = open == id
                        SCard(Modifier.padding(top = 8.dp).animateContentSize(), padding = 8.dp) {
                            LeaveRow(b, added = id in eventIds, opened = opened, onToggle = { if (opened) open = null else show(b) }) { adding = b }
                            if (opened) {
                                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(1.dp).background(Sanatan.Border))
                                LeaveCalendar(chosen ?: yearMonth(b.leave.first()), firstMonth, (today.year + 1) * 100 + 12, today, b,
                                    onMonth = { chosen = it }) { nav.go(Routes.day(it)) }
                            }
                        }
                    }
                }
                if (suggestions.isNotEmpty()) item(key = "basis") {
                    Text(f.str.suggestedLeavesBasis, style = MaterialTheme.typography.caption, color = Sanatan.Muted,
                        modifier = Modifier.padding(start = 4.dp, top = 10.dp))
                }
            }
        }
    }
}

private fun yearMonth(d: LocalDate) = d.year * 100 + d.month.number

/** One month with the holidays in red and this break's leave days shaded, so the break can be seen whole. */
@Composable
private fun LeaveCalendar(
    month: Int, first: Int, last: Int, today: LocalDate, b: LeaveBreak,
    onMonth: (Int) -> Unit, onDay: (LocalDate) -> Unit,
) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val y = month / 100
    val m = month % 100
    val cells by produceState(emptyList<MonthCell>(), s.place, month) { value = a.panchang.monthTithis(s.place, y, m) }
    val green = Highlight.FESTIVALS.color // the calendar's one colour for an extra kind of date
    val marks = remember(b, month, green, f.lang) {
        b.leave.filter { yearMonth(it) == month }.associateWith { listOf(Mark(f.str.suggestedLeaveKey, green, setOf(it))) }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonth(if (m == 1) (y - 1) * 100 + 12 else month - 1) }, enabled = month > first) {
                Icon(Icons.Rounded.ChevronLeft, f.str.previousMonth, tint = if (month > first) Sanatan.Blue700 else Sanatan.Border)
            }
            Text(f.monthTitle(y, m), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { onMonth(if (m == 12) (y + 1) * 100 + 1 else month + 1) }, enabled = month < last) {
                Icon(Icons.Rounded.ChevronRight, f.str.nextMonth, tint = if (month < last) Sanatan.Blue700 else Sanatan.Border)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
            f.str.weekdaysShort.forEachIndexed { i, w ->
                Text(w, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                    color = if (s.holidayRules.isEvery(DayOfWeek((i + 6) % 7 + 1))) Sanatan.Holiday else Sanatan.Muted)
            }
        }
        // No day is "chosen" here (the date passed is outside every month shown); tapping one opens it.
        if (cells.isNotEmpty() && yearMonth(cells.first().date) == month)
            MonthGrid(cells, today, LocalDate(1900, 1, 1), marks = marks, isHoliday = { s.isHoliday(it) }, onPick = onDay)
        else Box(Modifier.fillMaxWidth().height(305.dp))
        Row(Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(6.dp)).background(Sanatan.Holiday))
            Text(f.str.holidayLegend, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp, end = 18.dp))
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(6.dp)).background(green.copy(alpha = 0.34f)))
            Text(f.str.suggestedLeaveKey, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** Why nothing is listed for [leaves] days, and which Saturday setting would change that. */
@Composable
private fun NoSuggestions(today: LocalDate, leaves: Int) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val hint = remember(s, today, leaves) { LeaveSuggester.unlock(today, LocalDate(today.year + 1, 12, 31), leaves, s.holidayRules) }
    SCard(Modifier.padding(top = 12.dp)) {
        Text(str.noLeaveSuggestions(f.num(leaves), leaves == 1), style = MaterialTheme.typography.titleSmall)
        if (hint != null) Text(str.saturdaysWouldGive(hint.first), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted,
            modifier = Modifier.padding(top = 4.dp))
    }
}

/** How many leave days to plan with: four outlined boxes, the chosen one solid blue. */
@Composable
private fun LeaveCount(value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (n in 1..4) {
            val on = value == n
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .background(if (on) Sanatan.hero else SolidColor(Sanatan.Card))
                    .border(1.5.dp, if (on) Sanatan.Blue700 else Sanatan.BorderStrong, shape)
                    .selectable(selected = on, role = Role.RadioButton) { onChange(n) },
                contentAlignment = Alignment.Center,
            ) {
                Text(f.num(n), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (on) Color.White else Sanatan.Blue700)
            }
        }
    }
}

/** The headline in one line: the break that gives the most for the leave spent. */
@Composable
private fun BestBreak(b: LeaveBreak, modifier: Modifier, onShow: () -> Unit) {
    val f = LocalFormat.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Sanatan.hero).clickable(role = Role.Button, onClick = onShow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(f.str.bestBreak(f.range(b.start, b.end), f.num(b.days)), style = MaterialTheme.typography.titleSmall, color = Color.White)
    }
}

/** One reminder for each set of leave days, so the same first day in another choice is not confused with it. */
private fun eventId(b: LeaveBreak) = "leave-" + b.leave.joinToString("_")

/** "24 Dec", "24 & 28 Dec" or "28 Oct & 1 Nov". */
private fun dateList(days: List<LocalDate>, f: Format): String {
    val parts = days.mapIndexed { i, d ->
        val next = days.getOrNull(i + 1)
        if (next != null && next.month == d.month) f.num(d.day) else f.shortDate(d)
    }
    return if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + " & " + parts.last()
}

/** One break: days off, its dates, the leave to take, what it includes, and a bell to be reminded. */
@Composable
private fun LeaveRow(b: LeaveBreak, added: Boolean, opened: Boolean, onToggle: () -> Unit, onRemind: () -> Unit) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val names = generateSequence(b.start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= b.end }.toList().flatMap { d ->
        GazettedHolidays.on(d).map { if (f.lang == Lang.HI) it.nameHi else it.nameEn } + s.customHolidaysOn(d).map { it.name }
    }.distinct()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onToggle).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.widthIn(min = 50.dp).clip(RoundedCornerShape(14.dp)).background(Sanatan.Blue100).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.num(b.days), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Sanatan.Blue700)
            Text(str.daysUnit, style = MaterialTheme.typography.labelSmall, color = Sanatan.Blue700)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(f.range(b.start, b.end), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(str.takeLeaveOn(dateList(b.leave, f)), style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue700)
            if (names.isNotEmpty()) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(names.first(), style = MaterialTheme.typography.labelSmall, color = Sanatan.Holiday, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(50)).background(Sanatan.Holiday.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp))
                if (names.size > 1) Text("+" + f.num(names.size - 1), style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted,
                    modifier = Modifier.padding(start = 6.dp))
            }
        }
        Icon(if (opened) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Sanatan.Muted,
            modifier = Modifier.padding(end = 6.dp).size(22.dp))
        val tint = if (added) Sanatan.Good else Sanatan.Blue700
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(tint.copy(alpha = 0.10f)).clickable(enabled = !added, role = Role.Button, onClick = onRemind),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (added) Icons.Rounded.Check else Icons.Rounded.NotificationAdd, if (added) str.leaveReminderAdded else str.addLeaveReminder,
                tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}
