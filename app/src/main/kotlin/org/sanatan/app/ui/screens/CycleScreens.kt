package org.sanatan.app.ui.screens

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.CalendarMonth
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
import kotlinx.datetime.daysUntil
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
import org.sanatan.app.ui.theme.glass
import org.sanatan.core.cycle.Cycle
import org.sanatan.core.cycle.CycleRange

/** Soft rose used only for cycle days, so they read apart from the blue festival marks. */
object CycleColors {
    val Rose = Color(0xFFE11D48)
    val RoseText get() = if (Sanatan.dark) Color(0xFFFF8FA8) else Color(0xFFBE123C)
    val RoseBg get() = if (Sanatan.dark) Color(0xFF3A1B2A) else Color(0xFFFFE4EA)
    val RoseDay get() = if (Sanatan.dark) Color(0xFF2C1623) else Color(0xFFFFEEF2)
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
fun CycleSetupForm(initial: CycleSettings, saveLabel: String, onSave: (CycleSettings, List<LocalDate>) -> Unit, onSkip: (() -> Unit)? = null) {
    val f = LocalFormat.current
    val str = f.str
    val now = today()
    var last by androidx.compose.runtime.saveable.rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(initial.lastStart ?: now) }
    var cycle by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(initial.cycleLength) }
    var period by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(initial.periodLength) }
    var remind by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initial.remind) }
    var before by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(initial.remindDaysBefore) }
    var picking by remember { mutableStateOf(false) }
    // First setup only: up to 2 earlier starts besides the last one (3 logs in all), kept as "yyyy-mm-dd,...".
    val firstSetup = !initial.active
    var earlierText by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val earlier = earlierText.split(',').filter { it.isNotBlank() }.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
    var pickingEarlier by remember { mutableStateOf<Int?>(null) } // index to change, or earlier.size to add
    var earlierError by remember { mutableStateOf(false) }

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
        if (firstSetup) {
            Spacer(Modifier.height(12.dp))
            SCard {
                Text(str.cycleEarlier, style = MaterialTheme.typography.titleSmall)
                Text(str.cycleEarlierNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                earlier.forEachIndexed { i, d ->
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(longDate(d), style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Sanatan.Blue50).clickable { pickingEarlier = i }
                                .padding(horizontal = 14.dp, vertical = 8.dp))
                        Spacer(Modifier.weight(1f))
                        androidx.compose.material3.IconButton(onClick = {
                            earlierText = earlier.filterIndexed { j, _ -> j != i }.joinToString(",")
                        }) { Icon(Icons.Outlined.Close, str.remove, tint = Sanatan.Muted, modifier = Modifier.size(18.dp)) }
                    }
                }
                if (earlier.size < org.sanatan.core.cycle.CycleHistory.SETUP_LOGS - 1) {
                    TextButton(onClick = { pickingEarlier = earlier.size }) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(str.cycleAddEarlier)
                    }
                }
                if (earlierError) Text(str.cycleEarlierMustBeBefore, style = MaterialTheme.typography.bodySmall, color = Sanatan.Sunday)
            }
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
                StepperRow(null, str.cycleAlertWhen(before, f.num(before)), before > 0, before < 7, { before-- }, { before++ })
            }
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(saveLabel, onClick = {
            // Keeps the reminder's kind and time, which are set in the Reminders tab.
            onSave(initial.copy(enabled = true, lastStart = last, cycleLength = cycle, periodLength = period, remind = remind, remindDaysBefore = before),
                earlier.filter { it < last })
        }, modifier = Modifier.fillMaxWidth())
        if (onSkip != null) TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(str.skip) }
    }

    if (picking) PastDatePicker(last, now, onDismiss = { picking = false }) { last = it; picking = false }
    pickingEarlier?.let { idx ->
        val start = earlier.getOrNull(idx) ?: (earlier.minOrNull() ?: last).minus(DatePeriod(days = cycle))
        PastDatePicker(start, now, onDismiss = { pickingEarlier = null }) { d ->
            pickingEarlier = null
            // An earlier start must come before the last one, at least 10 days apart from every other date.
            val others = listOf(last) + earlier.filterIndexed { j, _ -> j != idx }
            earlierError = d >= last || others.any { kotlin.math.abs(it.daysUntil(d)) < 10 }
            if (!earlierError) {
                val next = earlier.toMutableList().also { if (idx < it.size) it[idx] = d else it += d }
                earlierText = next.sortedDescending().joinToString(",")
            }
        }
    }
}

/** Date picker that allows today and earlier only (a period start cannot be in the future). */
@Composable
private fun PastDatePicker(initial: LocalDate, max: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val str = LocalFormat.current.str
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.toPickerMillis(),
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = pickerDate(utcTimeMillis) <= max
        })
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { onPick(pickerDate(it)) } ?: onDismiss() }) { Text(str.ok) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str.cancel) } },
        colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = Sanatan.Card),
    ) { DatePicker(state = state) }
}

/** Opened from the "did it start?" notification: log today, another day, or not yet. */
@Composable
fun CycleLogScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val str = LocalFormat.current.str
    val now = today()
    var picking by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    fun log(d: LocalDate) = if (done) null else scope.launch {
        a.cycle.logStart(d)
        androidx.core.app.NotificationManagerCompat.from(ctx).cancel(CycleReminder.CHECK_NOTIFICATION_ID)
        CycleReminder.reschedule(ctx)
        done = true
    }
    Page(Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(str.cycleLogTitle, onBack = { nav.back() })
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 64.dp)
                Spacer(Modifier.height(16.dp))
                if (done) {
                    Text(str.cycleLogged, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    PrimaryButton(str.ok, onClick = { nav.back() }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(str.cycleLogAsk, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(str.cyclePrivacy, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(28.dp))
                    PrimaryButton(str.cycleCheckYes, onClick = { log(now) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(str.cycleLogOther, onClick = { picking = true }, modifier = Modifier.fillMaxWidth(), light = true)
                    TextButton(onClick = {
                        androidx.core.app.NotificationManagerCompat.from(ctx).cancel(CycleReminder.CHECK_NOTIFICATION_ID)
                        nav.back()
                    }) { Text(str.cycleCheckNotYet) }
                }
            }
        }
    }
    if (picking) PastDatePicker(now, now, onDismiss = { picking = false }) { picking = false; log(it) }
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
        Modifier.size(44.dp).clip(CircleShape).background(if (enabled) Sanatan.Blue50 else Sanatan.Card)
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
    var saving by remember { mutableStateOf(false) }
    Page(Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(str.cycleTitle, onBack = { nav.back() })
            val c = current ?: return@Column
            CycleSetupForm(c, str.save, onSave = { s, earlier ->
                if (!saving) {
                    saving = true
                    fun store(c: CycleSettings) = scope.launch { a.cycle.saveWithLogs(c, earlier); CycleReminder.reschedule(ctx); nav.popBackStack() }
                    if (s.remind) AlertGate.ensure(ctx, alarm = s.remindStyle == org.sanatan.app.data.AlertStyle.REMIND,
                        onDeclined = { store(s.copy(remind = false)) }) { store(s) }
                    else store(s)
                }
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
            IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(str.cycleTitle, style = MaterialTheme.typography.titleSmall)
                Text(if (s.active) str.cycleSummary(f.num(s.effectiveCycle), f.num(s.periodLength)) else str.cycleOffSummary,
                    style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PrimaryButton(if (s.active) str.cycleEdit else str.cycleSetUp, onClick = { nav.go(CYCLE_SETUP_ROUTE) }, light = true)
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
        containerColor = Sanatan.Card,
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
    var picking by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<LocalDate?>(null) }
    fun log(d: LocalDate) = scope.launch { a.cycle.logStart(d); CycleReminder.reschedule(ctx); saved = true }
    if (picking) PastDatePicker(today, today, onDismiss = { picking = false }) { picking = false; log(it) }
    removing?.let { d ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(str.cycleRemoveTitle) },
            text = { Text(longDate(d)) },
            confirmButton = { TextButton(onClick = {
                removing = null
                scope.launch { a.cycle.removeStart(d); CycleReminder.reschedule(ctx) }
            }) { Text(str.remove, color = Sanatan.Sunday) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(str.cancel) } },
            containerColor = Sanatan.Card,
        )
    }
    if (!s.active) {
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(str.cycleNotSet, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PrimaryButton(str.cycleSetUp, onClick = { nav.go(CYCLE_SETUP_ROUTE) })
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
                PrimaryButton(str.cycleStartedToday, onClick = { log(today) }, light = true)
                PrimaryButton(str.cycleLogStart, onClick = { picking = true }, light = true)
                TextButton(onClick = { nav.go(CYCLE_SETUP_ROUTE) }) { Text(str.cycleEdit) }
            }
            if (saved) Text(str.cycleStartedSaved, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            CycleDashboard(s, today)
            Spacer(Modifier.height(6.dp))
        }
        items(ranges, key = { it.start.toString() }) { r -> CycleRow(r, today, first = r == ranges.firstOrNull()) }
        item(key = "note") {
            Text(str.cycleEstimate, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 12.dp))
        }
        if (s.history.isNotEmpty()) {
            item(key = "historyTitle") {
                Text(str.cycleHistory, style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
            }
            val newestFirst = s.history.sortedDescending()
            items(newestFirst, key = { "h$it" }) { d ->
                val idx = s.history.indexOf(d)
                val next = s.history.getOrNull(idx + 1)
                val len = next?.let { d.daysUntil(it) }
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(longDate(d), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (len != null) Text(str.days(f.num(len)), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    androidx.compose.material3.IconButton(onClick = { removing = d }) {
                        Icon(Icons.Outlined.Close, str.remove, tint = Sanatan.Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CycleRow(r: CycleRange, today: LocalDate, first: Boolean) {
    val f = LocalFormat.current
    val str = f.str
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).glass(shape).padding(12.dp),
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

/** Soft rose card in onboarding: cycle tracking as a special feature for women, with a small tag. */
@Composable
fun CycleFeatureCard() {
    val str = LocalFormat.current.str
    val shape = RoundedCornerShape(24.dp)
    val icons = listOf(Icons.Outlined.CalendarMonth, Icons.Outlined.NotificationsNone, Icons.Outlined.QuestionAnswer,
        Icons.Outlined.EditCalendar, Icons.Outlined.Insights, Icons.Outlined.Lock)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(CycleColors.RoseBg, CycleColors.RoseDay, Sanatan.Card)))
            .border(1.dp, CycleColors.RoseBg, shape).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Sanatan.Card).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = CycleColors.Rose, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(str.cycleExclusive, style = MaterialTheme.typography.labelLarge, color = CycleColors.RoseText)
        }
        Spacer(Modifier.height(16.dp))
        IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = Sanatan.Card, size = 72.dp)
        Spacer(Modifier.height(14.dp))
        Text(str.cycleFeatureTitle, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(str.cycleFeatureBody, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            str.cycleFeatures.forEachIndexed { i, (title, line) ->
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(icons[i], tint = CycleColors.Rose, bg = Sanatan.Card, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText)
                        Text(line, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(str.cycleEstimateNote, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, textAlign = TextAlign.Center)
    }
}

/**
 * Occasions > Cycle dashboard. Locked until logs cover [CycleHistory.DASHBOARD_MONTHS] months (with at least two
 * measured cycles): shows progress and what it will show. Open: average, shortest and longest, regular or not,
 * recent cycles as small bars, and a doctor note when the last cycles were outside 21 to 35 days. Not medical advice.
 */
@Composable
private fun CycleDashboard(s: CycleSettings, today: LocalDate) {
    val f = LocalFormat.current
    val str = f.str
    val total = org.sanatan.core.cycle.CycleHistory.DASHBOARD_MONTHS
    val months = org.sanatan.core.cycle.CycleHistory.monthsLogged(s.history, today).coerceAtMost(total)
    val i = s.insights
    if (!org.sanatan.core.cycle.CycleHistory.dashboardUnlocked(s.history, today)) {
        SCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.Lock, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(str.dashTitle, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
                    Text(str.dashLockedTitle, style = MaterialTheme.typography.titleSmall)
                }
            }
            Spacer(Modifier.height(10.dp))
            // A faded preview of the chart that will appear.
            Row(Modifier.fillMaxWidth().height(44.dp).graphicsLayer { alpha = 0.35f }, horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom) {
                for (h in listOf(0.6f, 0.75f, 0.55f, 0.8f, 0.65f, 0.7f)) {
                    androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxHeight(h).clip(RoundedCornerShape(6.dp)).background(CycleColors.RoseBg))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(str.dashLockedBody, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            Spacer(Modifier.height(12.dp))
            val progress = months / total.toFloat()
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(CycleColors.RoseDay)) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(CycleColors.Rose))
            }
            Spacer(Modifier.height(6.dp))
            Row {
                Text(str.dashProgress(f.num(months), f.num(total)), style = MaterialTheme.typography.labelMedium, color = CycleColors.RoseText, modifier = Modifier.weight(1f))
                Text(str.dashCycles + " " + f.num(i.lengths.size), style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
            }
            if (months >= total) Text(str.dashNeedLogs, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 6.dp))
        }
        return
    }
    val avg = i.average ?: return
    SCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(str.dashTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            i.regular?.let { reg ->
                Text(if (reg) str.cycleRegular else str.cycleVaries, style = MaterialTheme.typography.labelLarge,
                    color = if (reg) Color(0xFF047857) else Color(0xFFB45309),
                    modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (reg) Color(0xFFD1FAE5) else Color(0xFFFEF3C7))
                        .padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Stat(str.cycleAverage, str.days(f.num(avg)), Modifier.weight(1f), strong = true)
            Stat(str.dashShortest, str.days(f.num(i.lengths.min())), Modifier.weight(1f))
            Stat(str.dashLongest, str.days(f.num(i.lengths.max())), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Text(str.cycleRecent, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
        Spacer(Modifier.height(6.dp))
        // Bars scaled between 15 and 45 days; each labelled with its length.
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            for (len in i.lengths) {
                val h = ((len - 15).coerceIn(2, 30)) / 30f
                val typical = len in 21..35
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text(f.num(len), style = MaterialTheme.typography.labelSmall, color = CycleColors.RoseText)
                    Spacer(Modifier.height(2.dp))
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().fillMaxHeight(h * 0.8f).clip(RoundedCornerShape(6.dp))
                        .background(if (typical) CycleColors.Rose.copy(alpha = 0.75f) else Color(0xFFF59E0B)))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val note = when (i.regular) {
            true -> str.cycleRegularNote
            false -> str.cycleVariesNote
            null -> str.cycleNeedMore(f.num(org.sanatan.core.cycle.CycleHistory.MIN_FOR_REGULARITY - i.lengths.size))
        }
        Text(note, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        Text(str.cycleUsingAverage, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        if (i.outsideTypical) {
            Spacer(Modifier.height(8.dp))
            Text(str.cycleDoctor, style = MaterialTheme.typography.bodySmall, color = CycleColors.RoseText,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(CycleColors.RoseDay).padding(10.dp))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, strong: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted, maxLines = 1)
        Text(value, style = if (strong) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = CycleColors.RoseText, maxLines = 1)
    }
}
