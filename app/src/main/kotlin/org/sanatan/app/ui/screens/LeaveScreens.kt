package org.sanatan.app.ui.screens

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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.TextButton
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
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.todayIn
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.festival.LeaveBreak
import org.sanatan.core.festival.LeaveSuggester
import org.sanatan.core.festival.LeaveSuggestion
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
    val eventIds = remember(events) { events.map { it.id }.toSet() }
    // Recomputed whenever the holiday settings change.
    val suggestions = remember(s, today, max) {
        LeaveSuggester.suggest(today, LocalDate(today.year + 1, 12, 31), max,
            isWeeklyOff = { s.isWeeklyOff(it.dayOfWeek) },
            isHoliday = { it in GazettedHolidays.dates(it.year) || s.customHolidaysOn(it).isNotEmpty() })
    }
    fun addReminder(b: LeaveBreak) {
        val first = b.leave.first()
        val wait = today.daysUntil(first)
        val alert = EventAlert(if (wait > 7) -7 else if (wait > 1) -1 else 0, 9 * 60)
        val e = PersonalEvent(
            id = "leave-$first", name = f.str.leaveEventName(dateList(b.leave, f)), date = first.toString(),
            remind = true, lead = if (alert.offset == 0) EventLead.ON_DAY else EventLead.SPECIFIC,
            remindMinutes = alert.minutes, remindOffsetDays = -alert.offset, style = AlertStyle.NOTIFY,
            reminder = alert, alertsV2 = true,
        )
        fun store() = scope.launch { a.events.upsert(e); ReminderScheduler.reschedule(ctx) }
        AlertGate.ensure(ctx, onDeclined = { store() }) { store() }
    }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.suggestedLeaves, onBack = { nav.back() })
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + LocalBarSpace.current)) {
                item(key = "top") {
                    Text(f.str.maxLeaveDays, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (n in 1..4) Chip(f.num(n), max == n, { max = n }, Modifier.widthIn(min = 56.dp))
                    }
                    Text(f.str.suggestedLeavesBasis, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 10.dp))
                    for (y in today.year..today.year + 1) if (GazettedHolidays.year(y) == null)
                        Text(f.str.noOfficialList(f.num(y)), style = MaterialTheme.typography.bodySmall, color = Sanatan.Warn, modifier = Modifier.padding(top = 6.dp))
                    Text(f.str.leaveKey, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 6.dp))
                }
                if (suggestions.isEmpty()) item(key = "none") {
                    Text(f.str.noLeaveSuggestions, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.padding(top = 16.dp))
                }
                for ((ym, month) in suggestions.groupBy { it.best.leave.first().let { d -> d.year * 100 + d.month.number } }) {
                    item(key = "h$ym") {
                        Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                    }
                    itemsIndexed(month, key = { _, x -> x.best.leave.first().toString() }) { i, x ->
                        LeaveCard(x, added = "leave-${x.best.leave.first()}" in eventIds, Modifier.animateItem().riseIn(i)) { addReminder(x.best) }
                    }
                }
            }
        }
    }
}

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
private fun LeaveCard(x: LeaveSuggestion, added: Boolean, modifier: Modifier, onRemind: () -> Unit) {
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val b = x.best
    val days = generateSequence(b.start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= b.end }.toList()
    val holidays = days.flatMap { d ->
        GazettedHolidays.on(d).map { (if (f.lang == Lang.HI) it.nameHi else it.nameEn) + if (it.moonSighting) " (${str.moonSighting})" else "" } +
            s.customHolidaysOn(d).map { it.name }
    }.distinct()
    SCard(modifier.padding(vertical = 4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${f.shortDate(b.start)} – ${f.shortDate(b.end)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(str.takeLeaveOn(dateList(b.leave, f)), style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
            Text(str.daysForLeaves(f.num(b.days), f.num(b.leave.size), b.leave.size == 1), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (d in days) {
                    val take = d in b.leave
                    val colour = if (take) Color.White else Sanatan.Holiday
                    Column(
                        Modifier.widthIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (take) Sanatan.Blue600 else Sanatan.Holiday.copy(alpha = 0.12f)).padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(f.num(d.day), style = MaterialTheme.typography.titleSmall, color = colour)
                        Text(str.weekdaysShort[d.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall, color = colour, maxLines = 1, softWrap = false)
                    }
                }
            }
            if (holidays.isNotEmpty()) Text(str.includesDays(holidays.joinToString(", ")), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            x.quick?.let { q ->
                Text(str.orOnly(dateList(q.leave, f), f.num(q.days)), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
            TextButton(onClick = onRemind, enabled = !added, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Icon(if (added) Icons.Outlined.Check else Icons.Outlined.NotificationsNone, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (added) str.leaveReminderAdded else str.addLeaveReminder)
            }
        }
    }
}
