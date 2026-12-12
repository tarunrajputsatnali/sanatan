package org.sanatan.app.ui.screens

import androidx.compose.runtime.mutableStateOf
import kotlin.math.roundToInt
import org.sanatan.app.ui.components.caption
import org.sanatan.app.ui.components.SoftButton
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.HeroCard
import org.sanatan.app.ui.components.CardShape
import org.sanatan.app.ui.Motion
import org.sanatan.app.ui.LocalReducedMotion
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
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
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.app
import org.sanatan.app.ui.back
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.todayIn
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.festival.LeaveBreak
import org.sanatan.core.festival.LeaveSuggester
import org.sanatan.core.i18n.Lang

/** Holiday settings > Suggested leaves: working days to take off so that holidays join into long breaks. */
@OptIn(ExperimentalLayoutApi::class)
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
            anchor = b.leave.first(), repeats = false, onDismiss = { adding = null },
            onSave = { st, off, min -> adding = null; addReminder(b, st, EventAlert(off, min)) },
        )
    }
    // Most days off for each leave day; then the longer break, then the earlier one.
    val best = suggestions.maxWithOrNull(compareBy<LeaveBreak> { it.days }.thenByDescending { it.start })
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.suggestedLeaves, onBack = { nav.back() })
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + LocalBarSpace.current)) {
                item(key = "pick") {
                    Text(f.str.maxLeaveDays, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                    LeaveCount(max) { max = it }
                    for (y in today.year..today.year + 1) if (GazettedHolidays.year(y) == null)
                        Text(f.str.noOfficialList(f.num(y)), style = MaterialTheme.typography.caption, color = Sanatan.Warn, modifier = Modifier.padding(top = 8.dp))
                }
                if (best != null) item(key = "best") { BestBreak(best, Modifier.padding(top = 16.dp).riseIn(0)) }
                if (suggestions.isNotEmpty()) item(key = "key") {
                    FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeyDot(Sanatan.Blue600, f.str.keyLeave)
                        KeyDot(Sanatan.Holiday, f.str.keyHoliday)
                        KeyDot(Sanatan.Muted.copy(alpha = 0.5f), f.str.keyWeeklyOff)
                    }
                }
                else item(key = "none") {
                    NoSuggestions(today, max)
                }
                for ((ym, month) in suggestions.groupBy { it.leave.first().let { d -> d.year * 100 + d.month.number } }) {
                    item(key = "h$ym") { SectionTitle(f.monthTitle(ym / 100, ym % 100)) }
                    itemsIndexed(month, key = { _, x -> x.leave.first().toString() }) { i, x ->
                        LeaveCard(x, added = eventId(x) in eventIds, Modifier.animateItem().riseIn(i)) { adding = x }
                    }
                }
                item(key = "basis") {
                    Text(f.str.suggestedLeavesBasis, style = MaterialTheme.typography.caption, color = Sanatan.Muted,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
                }
            }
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
    SCard(Modifier.padding(top = 16.dp)) {
        Text(str.noLeaveSuggestions(f.num(leaves), f.num(LeaveSuggester.minDays(leaves)), leaves == 1), style = MaterialTheme.typography.bodyMedium)
        if (hint == null) return@SCard
        val (saturdays, found) = hint
        val example = found.first()
        // The Saturday in that example which the user's settings still count as a working day.
        val working = generateSequence(example.start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= example.end }
            .firstOrNull { it !in example.leave && !s.holidayRules.isHoliday(it) }
        Text(
            listOfNotNull(
                working?.let { str.isWorkingSaturday(f.shortDate(it)) },
                str.saturdaysWouldGive(saturdays, f.num(found.size), found.size == 1),
                str.forExample(f.range(example.start, example.end), dateList(example.leave, f)),
                str.changeInHolidaySettings,
            ).joinToString(" "),
            style = MaterialTheme.typography.caption, color = Sanatan.Muted, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** How many leave days to plan with, as one segmented control with a sliding highlight. */
@Composable
private fun LeaveCount(value: Int, onChange: (Int) -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(16.dp)
    val at by animateFloatAsState((value - 1).toFloat(), Motion.medium(LocalReducedMotion.current), label = "segment")
    BoxWithConstraints(Modifier.fillMaxWidth().clip(shape).background(Sanatan.Card).border(1.dp, Sanatan.Border, shape).padding(4.dp)) {
        val w = maxWidth / 4
        Box(Modifier.offset { IntOffset((w.toPx() * at).roundToInt(), 0) }.width(w).height(48.dp).clip(RoundedCornerShape(12.dp)).background(Sanatan.hero))
        Row(Modifier.selectableGroup()) {
            for (n in 1..4) Box(
                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                    .selectable(selected = value == n, role = Role.RadioButton) { onChange(n) },
                contentAlignment = Alignment.Center,
            ) {
                Text(f.num(n), style = MaterialTheme.typography.titleMedium, color = if (value == n) Color.White else Sanatan.Blue700)
            }
        }
    }
}

/** "2.5×": days off for each leave day. */
private fun efficiency(b: LeaveBreak, f: Format): String {
    val tenths = (b.days * 10.0 / b.leave.size).roundToInt()
    return f.digits(if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}") + "×"
}

/** The headline: the break that gives the most for the leave spent. */
@Composable
private fun BestBreak(b: LeaveBreak, modifier: Modifier) {
    val f = LocalFormat.current
    val str = f.str
    HeroCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(str.bestBreak, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.92f), modifier = Modifier.weight(1f))
            Text(efficiency(b, f), style = MaterialTheme.typography.titleSmall, color = Color(0xFF1E40AF),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.95f)).padding(horizontal = 10.dp, vertical = 2.dp))
        }
        Text("${f.shortDate(b.start)} – ${f.shortDate(b.end)}",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp, lineHeight = 36.sp), color = Color.White, fontWeight = FontWeight.Bold)
        Text(str.daysForLeaves(f.num(b.days), f.num(b.leave.size), b.leave.size == 1), style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text(str.takeLeaveOn(dateList(b.leave, f)), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
    }
}

@Composable
private fun KeyDot(colour: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colour))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.caption, color = Sanatan.Muted)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeaveCard(b: LeaveBreak, added: Boolean, modifier: Modifier, onRemind: () -> Unit) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val days = generateSequence(b.start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= b.end }.toList()
    val holidays = days.flatMap { d ->
        GazettedHolidays.on(d).map { (if (f.lang == Lang.HI) it.nameHi else it.nameEn) + if (it.moonSighting) " (${str.moonSighting})" else "" } +
            s.customHolidaysOn(d).map { it.name }
    }.distinct()
    val edge = Brush.linearGradient(listOf(Sanatan.Blue400.copy(alpha = 0.55f), Color.Transparent, Color(0xFF8B5CF6).copy(alpha = 0.4f)))
    SCard(modifier.padding(bottom = 12.dp).border(1.dp, edge, CardShape)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("${f.shortDate(b.start)} – ${f.shortDate(b.end)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(str.daysForLeaves(f.num(b.days), f.num(b.leave.size), b.leave.size == 1), style = MaterialTheme.typography.caption, color = Sanatan.Muted)
            }
            Text(efficiency(b, f), style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Sanatan.Blue100).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Text(str.takeLeaveOn(dateList(b.leave, f)), style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
        // A week to a row. Blue is leave, red a holiday, grey an ordinary weekly day off.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp), maxItemsInEachRow = 7) {
            for (d in days) {
                val take = d in b.leave
                val holiday = s.holidayRules.isDatedHoliday(d)
                val colour = if (take) Color.White else if (holiday) Sanatan.Holiday else Sanatan.Muted
                val fill = if (take) Sanatan.Blue600 else if (holiday) Sanatan.Holiday.copy(alpha = 0.14f) else Sanatan.Muted.copy(alpha = 0.12f)
                Column(
                    Modifier.width(42.dp).heightIn(min = 60.dp).clip(RoundedCornerShape(12.dp)).background(fill).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text(f.num(d.day), style = MaterialTheme.typography.titleMedium, color = colour)
                    Text(str.weekdaysShort[d.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall, color = colour, maxLines = 1, softWrap = false)
                    if (take) Text(str.leaveChip, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colour, maxLines = 1, softWrap = false)
                }
            }
        }
        if (holidays.isNotEmpty()) Text(str.includesDays(holidays.joinToString(", ")), style = MaterialTheme.typography.caption, color = Sanatan.Muted,
            modifier = Modifier.padding(top = 8.dp))
        Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.CenterEnd) {
            SoftButton(if (added) str.leaveReminderAdded else str.addLeaveReminder, onRemind, enabled = !added,
                icon = if (added) Icons.Outlined.Check else Icons.Outlined.NotificationsNone, tint = if (added) Sanatan.Good else Sanatan.Blue700)
        }
    }
}
