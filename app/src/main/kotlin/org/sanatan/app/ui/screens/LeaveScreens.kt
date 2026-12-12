package org.sanatan.app.ui.screens

import org.sanatan.app.ui.theme.softTopEdge
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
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
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.suggestedLeaves, onBack = { nav.back() })
            LazyColumn(Modifier.fillMaxSize().softTopEdge(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + LocalBarSpace.current)) {
                item(key = "pick") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.str.maxLeaveDays, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(end = 12.dp))
                        LeaveCount(max, Modifier.weight(1f)) { max = it }
                    }
                    for (y in today.year..today.year + 1) if (GazettedHolidays.year(y) == null)
                        Text(f.str.noOfficialList(f.num(y)), style = MaterialTheme.typography.caption, color = Sanatan.Warn, modifier = Modifier.padding(top = 8.dp))
                }
                if (best != null) item(key = "best") { BestBreak(best, Modifier.padding(top = 12.dp).riseIn(0)) }
                else item(key = "none") { NoSuggestions(today, max) }
                val months = suggestions.groupBy { it.leave.first().let { d -> d.year * 100 + d.month.number } }
                itemsIndexed(months.entries.toList(), key = { _, m -> m.key }) { i, (ym, month) ->
                    Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.labelLarge, color = Sanatan.Muted,
                        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp))
                    SCard(Modifier.riseIn(i), padding = 12.dp) {
                        month.forEachIndexed { j, x ->
                            if (j > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Sanatan.Border))
                            LeaveRow(x, added = eventId(x) in eventIds) { adding = x }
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

/** How many leave days to plan with, as one segmented control with a sliding highlight. */
@Composable
private fun LeaveCount(value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(16.dp)
    val at by animateFloatAsState((value - 1).toFloat(), Motion.medium(LocalReducedMotion.current), label = "segment")
    BoxWithConstraints(modifier.clip(shape).background(Sanatan.Card).border(1.dp, Sanatan.Border, shape).padding(3.dp)) {
        val w = maxWidth / 4
        Box(Modifier.offset { IntOffset((w.toPx() * at).roundToInt(), 0) }.width(w).height(40.dp).clip(RoundedCornerShape(12.dp)).background(Sanatan.hero))
        Row(Modifier.selectableGroup()) {
            for (n in 1..4) Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                    .selectable(selected = value == n, role = Role.RadioButton) { onChange(n) },
                contentAlignment = Alignment.Center,
            ) {
                Text(f.num(n), style = MaterialTheme.typography.titleMedium, color = if (value == n) Color.White else Sanatan.Blue700)
            }
        }
    }
}

/** The headline in one line: the break that gives the most for the leave spent. */
@Composable
private fun BestBreak(b: LeaveBreak, modifier: Modifier) {
    val f = LocalFormat.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Sanatan.hero).padding(horizontal = 14.dp, vertical = 12.dp),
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
private fun LeaveRow(b: LeaveBreak, added: Boolean, onRemind: () -> Unit) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val names = generateSequence(b.start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= b.end }.toList().flatMap { d ->
        GazettedHolidays.on(d).map { if (f.lang == Lang.HI) it.nameHi else it.nameEn } + s.customHolidaysOn(d).map { it.name }
    }.distinct()
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
