package org.sanatan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.data.CycleSettings
import org.sanatan.app.notify.CycleReminder
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.cycle.Cycle
import org.sanatan.core.cycle.CycleRange

/** Soft rose used only for cycle days, so they read apart from the blue festival marks. */
object CycleColors {
    val Rose = Color(0xFFE11D48)
    val RoseText = Color(0xFFBE123C)
    val RoseBg = Color(0xFFFFE4EA)
    val RoseDay = Color(0xFFFFEEF2)
}

const val CYCLE_SETUP_ROUTE = "cycle/setup"

private fun today(): LocalDate = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
private fun LocalDate.toPickerMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
private fun pickerDate(ms: Long) = kotlin.time.Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date

/** Full date such as "3 December 2026" in the app language. */
@Composable
private fun longDate(d: LocalDate): String {
    val f = LocalFormat.current
    return "${f.num(d.day)} ${f.str.monthsGregorian[d.month.number - 1]} ${f.num(d.year)}"
}

/** The setup questions: last start, cycle length, period length, reminder. Used by onboarding and Settings. */
@Composable
fun CycleSetupForm(initial: CycleSettings, saveLabel: String, onSave: (CycleSettings) -> Unit, onSkip: (() -> Unit)? = null) {
    val f = LocalFormat.current
    val str = f.str
    val now = today()
    var last by remember { mutableStateOf(initial.lastStart ?: now) }
    var cycle by remember { mutableIntStateOf(initial.cycleLength) }
    var period by remember { mutableIntStateOf(initial.periodLength) }
    var remind by remember { mutableStateOf(initial.remind) }
    var before by remember { mutableIntStateOf(initial.remindDaysBefore) }
    var picking by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
        PrivacyNote()
        Spacer(Modifier.height(12.dp))
        SCard {
            Text(str.cycleLastStart, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Text(longDate(last), style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue700,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Sanatan.Blue50).clickable { picking = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp))
        }
        Spacer(Modifier.height(12.dp))
        SCard {
            StepperRow(str.cycleLength, str.days(f.num(cycle)), cycle > Cycle.CYCLE_RANGE.first, cycle < Cycle.CYCLE_RANGE.last,
                { cycle-- }, { cycle++ })
            Spacer(Modifier.height(12.dp))
            StepperRow(str.periodLength, str.days(f.num(period)), period > Cycle.PERIOD_RANGE.first, period < Cycle.PERIOD_RANGE.last,
                { period-- }, { period++ })
        }
        Spacer(Modifier.height(12.dp))
        SCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(str.cycleRemind, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(remind, { remind = it }, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
            }
            if (remind) {
                Spacer(Modifier.height(10.dp))
                StepperRow(null, str.cycleRemindDays(f.num(before)), before > 1, before < 7, { before-- }, { before++ })
            }
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(saveLabel, onClick = {
            onSave(CycleSettings(enabled = true, lastStart = last, cycleLength = cycle, periodLength = period, remind = remind, remindDaysBefore = before))
        }, modifier = Modifier.fillMaxWidth())
        if (onSkip != null) TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(str.skip) }
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = last.toPickerMillis(),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                // A last start in the future makes no sense; allow up to today.
                override fun isSelectableDate(utcTimeMillis: Long) = pickerDate(utcTimeMillis) <= now
            })
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { last = pickerDate(it) }; picking = false }) { Text(str.ok) } },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(str.cancel) } },
            colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = Color.White),
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun PrivacyNote() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CycleColors.RoseDay).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, null, tint = CycleColors.RoseText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(LocalFormat.current.str.cyclePrivacy, style = MaterialTheme.typography.bodySmall, color = CycleColors.RoseText)
    }
}

@Composable
private fun StepperRow(label: String?, value: String, canDec: Boolean, canInc: Boolean, onDec: () -> Unit, onInc: () -> Unit) {
    Column {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.Outlined.Remove, canDec, onDec)
            Text(value, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            RoundButton(Icons.Outlined.Add, canInc, onInc)
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val c = if (enabled) Sanatan.Blue700 else Sanatan.Border
    androidx.compose.foundation.layout.Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (enabled) Sanatan.Blue50 else Color.White)
            .border(1.dp, if (enabled) Sanatan.Blue50 else Sanatan.Border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = c) }
}

/** Settings > Advanced settings > Cycle tracking > set up or edit. */
@Composable
fun CycleSetupScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val str = LocalFormat.current.str
    val current by a.cycle.settings.collectAsStateWithLifecycle<CycleSettings?>(initialValue = null)
    Page {
        Column(Modifier.fillMaxSize()) {
            TopBar(str.cycleTitle, onBack = { nav.popBackStack() })
            val c = current ?: return@Column
            CycleSetupForm(c, str.save, onSave = { s ->
                scope.launch { a.cycle.save(s); CycleReminder.reschedule(ctx); nav.popBackStack() }
            })
        }
    }
}

/** Card in Advanced settings: status, Set up / Edit, Turn off (with delete or keep). */
@Composable
fun CycleSettingsCard(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val f = LocalFormat.current
    val str = f.str
    val c by a.cycle.settings.collectAsStateWithLifecycle<CycleSettings?>(initialValue = null)
    val s = c ?: return
    var confirmOff by remember { mutableStateOf(false) }
    SCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.WaterDrop, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(str.cycleTitle, style = MaterialTheme.typography.titleSmall)
                Text(if (s.active) str.cycleSummary(f.num(s.cycleLength), f.num(s.periodLength)) else str.cycleOffSummary,
                    style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PrimaryButton(if (s.active) str.cycleEdit else str.cycleSetUp, onClick = { nav.navigate(CYCLE_SETUP_ROUTE) }, light = true)
            if (s.active) TextButton(onClick = { confirmOff = true }) { Text(str.cycleTurnOff, color = Sanatan.Sunday) }
        }
        Spacer(Modifier.height(6.dp))
        Text(str.cyclePrivacy, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
    }
    if (confirmOff) AlertDialog(
        onDismissRequest = { confirmOff = false },
        title = { Text(str.cycleOffTitle) },
        text = { Text(str.cycleOffNote) },
        confirmButton = { TextButton(onClick = {
            confirmOff = false
            scope.launch { a.cycle.turnOff(deleteData = true); CycleReminder.reschedule(ctx) }
        }) { Text(str.cycleOffDelete, color = Sanatan.Sunday) } },
        dismissButton = { TextButton(onClick = {
            confirmOff = false
            scope.launch { a.cycle.turnOff(deleteData = false); CycleReminder.reschedule(ctx) }
        }) { Text(str.cycleOffKeep) } },
        containerColor = Color.White,
    )
}

/** Occasions > Cycle: expected periods for the next 12 months, plus "started today". */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun CycleList(nav: NavController, today: LocalDate) {
    val a = app()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val f = LocalFormat.current
    val str = f.str
    val c by a.cycle.settings.collectAsStateWithLifecycle<CycleSettings?>(initialValue = null)
    val s = c ?: return
    var saved by remember { mutableStateOf(false) }
    if (!s.active) {
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            IconBadge(Icons.Outlined.WaterDrop, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(str.cycleNotSet, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PrimaryButton(str.cycleSetUp, onClick = { nav.navigate(CYCLE_SETUP_ROUTE) })
        }
        return
    }
    val ranges = s.periods(today.minus(DatePeriod(days = Cycle.PERIOD_RANGE.last)), today.plus(DatePeriod(years = 1)))
        .filter { it.end >= today }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item(key = "top") {
            PrivacyNote()
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PrimaryButton(str.cycleStartedToday, onClick = {
                    scope.launch { a.cycle.setLastStart(today); CycleReminder.reschedule(ctx); saved = true }
                }, light = true)
                TextButton(onClick = { nav.navigate(CYCLE_SETUP_ROUTE) }) { Text(str.cycleEdit) }
            }
            if (saved) Text(str.cycleStartedSaved, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(6.dp))
        }
        items(ranges, key = { it.start.toString() }) { r -> CycleRow(r, today, first = r == ranges.firstOrNull()) }
        item(key = "note") {
            Text(str.cycleEstimate, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun CycleRow(r: CycleRange, today: LocalDate, first: Boolean) {
    val f = LocalFormat.current
    val str = f.str
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(Color.White).border(1.dp, Sanatan.Border, shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.width(48.dp).clip(RoundedCornerShape(10.dp)).background(CycleColors.RoseBg).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.num(r.start.day), style = MaterialTheme.typography.titleMedium, color = CycleColors.RoseText)
            Text(str.weekdaysShort[r.start.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall, color = CycleColors.RoseText,
                maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val label = when {
                today in r -> str.cycleInProgress
                first -> str.cycleNext
                else -> str.cycleExpected
            }
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text("${f.shortDate(r.start)} – ${f.shortDate(r.end)} · ${str.days(f.num(r.days))}",
                style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
    }
}
