package org.sanatan.app.ui.screens

import androidx.compose.ui.draw.alpha
import org.sanatan.app.ui.components.SoftButton
import androidx.compose.foundation.layout.WindowInsets
import org.sanatan.app.ui.components.caption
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
import androidx.compose.animation.togetherWith
import org.sanatan.app.ui.riseIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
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
    // Deep indigo into orchid, with a champagne accent: premium, calm, not red.
    val Rose get() = if (Sanatan.dark) Color(0xFFB794F4) else Color(0xFF7C4DCB)
    val RoseText get() = if (Sanatan.dark) Color(0xFFDCC8FF) else Color(0xFF51308F)
    val RoseBg get() = if (Sanatan.dark) Color(0xFF2B2152) else Color(0xFFEBE2FA)
    val RoseDay get() = if (Sanatan.dark) Color(0xFF221B42) else Color(0xFFF4EEFC)
    val Champagne get() = if (Sanatan.dark) Color(0xFFE8CF9C) else Color(0xFFB8935A)
    val HeroTop = Color(0xFF1E1B4B)
    val HeroBottom = Color(0xFF6D3FB8)
}

const val CYCLE_SETUP_ROUTE = "cycle/setup"
const val CYCLE_DASHBOARD_ROUTE = "cycle/dashboard"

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
    // A new reminder has no time (-1) until one is picked.
    var minutes by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(if (initial.active && initial.remind) initial.remindMinutes else -1) }
    var pickingTime by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    // First setup only: up to 2 earlier starts besides the last one (3 logs in all), kept as "yyyy-mm-dd,...".
    val firstSetup = !initial.active
    var earlierText by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val earlier = earlierText.split(',').filter { it.isNotBlank() }.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
    var pickingEarlier by remember { mutableStateOf<Int?>(null) } // index to change, or earlier.size to add
    var earlierError by remember { mutableStateOf(false) }

    // One question per step. Steps: 0 last start, 1 lengths, 2 reminder, 3 earlier starts (first setup only), then a summary.
    val total = if (firstSetup) 5 else 4
    var step by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val summary = step == total - 1
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    fun save() = onSave(initial.copy(enabled = true, lastStart = last, cycleLength = cycle, periodLength = period, remind = remind, remindDaysBefore = before,
        remindMinutes = if (minutes >= 0) minutes else initial.remindMinutes),
        earlier.filter { it < last })

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(bottom = org.sanatan.app.ui.LocalBarSpace.current)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 0 until total) androidx.compose.foundation.layout.Box(
                    Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (i <= step) CycleColors.Rose else CycleColors.RoseBg))
            }
            if (onSkip != null) TextButton(onClick = onSkip) { Text(str.skip, color = Sanatan.Muted) }
        }
        Text(str.cycleStepOf(f.num(step + 1), f.num(total)), style = MaterialTheme.typography.labelMedium, color = CycleColors.RoseText, modifier = Modifier.padding(top = 6.dp))
        androidx.compose.animation.AnimatedContent(
            targetState = step, modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                if (reduced) androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
                else (androidx.compose.animation.slideInHorizontally { it / 4 * dir } + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutHorizontally { -it / 4 * dir } + androidx.compose.animation.fadeOut())
            }, label = "cycleStep",
        ) { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 14.dp), verticalArrangement = Arrangement.Top) {
                when {
                    s == 0 -> {
                        CycleQuestion(str.cycleLastStart, str.cycleLastStartHint)
                        BigCard {
                            Text(longDate(last), style = MaterialTheme.typography.headlineSmall, color = CycleColors.RoseText,
                                modifier = Modifier.fillMaxWidth().clickable { picking = true }, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                                val chips = listOf(str.today to now, str.cycleYesterday to now.minus(DatePeriod(days = 1)))
                                for ((label, d) in chips) org.sanatan.app.ui.components.Chip(label, last == d, { last = d }, rose = true)
                                org.sanatan.app.ui.components.Chip(str.cycleLogOther, chips.none { it.second == last }, { picking = true }, rose = true)
                            }
                        }
                    }
                    s == 1 -> {
                        CycleQuestion(str.cycleLengthsTitle, str.cycleLengthsHint)
                        BigCard {
                            BigStepper(str.cycleLength, f.num(cycle), str.daysUnit, cycle > Cycle.CYCLE_RANGE.first, cycle < Cycle.CYCLE_RANGE.last, { cycle-- }, { cycle++ })
                            Spacer(Modifier.height(18.dp))
                            BigStepper(str.periodLength, f.num(period), str.daysUnit, period > Cycle.PERIOD_RANGE.first, period < Cycle.PERIOD_RANGE.last, { period-- }, { period++ })
                        }
                    }
                    s == 2 -> {
                        CycleQuestion(str.cycleRemind, str.cycleRemindHint)
                        BigCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (remind) str.permOn else str.cycleOffSummary, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Switch(remind, { remind = it }, colors = SwitchDefaults.colors(checkedTrackColor = CycleColors.Rose))
                            }
                            if (remind) {
                                Spacer(Modifier.height(16.dp))
                                BigStepper(null, f.num(before), str.cycleDaysBeforeUnit(before), before > 0, before < 7, { before-- }, { before++ })
                                Spacer(Modifier.height(12.dp))
                                PickRow(str.alertTime, if (minutes >= 0) clock(minutes, f) else str.pickTime, minutes >= 0) { pickingTime = true }
                                if (minutes < 0) Text(str.pickTimeNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted,
                                    modifier = Modifier.padding(top = 6.dp))
                                if (pickingTime) TimeDialog(if (minutes >= 0) minutes else 9 * 60, f.settings.use24h, onDismiss = { pickingTime = false }) { m ->
                                    pickingTime = false
                                    minutes = m
                                }
                            }
                        }
                    }
                    firstSetup && s == 3 -> {
                        CycleQuestion(str.cycleEarlier, str.cycleEarlierNote)
                        BigCard {
                            val all = listOf(last) + earlier
                            val monthsSpan = org.sanatan.core.cycle.CycleHistory.monthsLogged(all, now)
                            val unlocked = org.sanatan.core.cycle.CycleHistory.dashboardUnlocked(all, now)
                            AccuracyMeter(all.size, monthsSpan, unlocked)
                            Spacer(Modifier.height(10.dp))
                            if (earlierError) Text(str.cycleEarlierMustBeBefore, style = MaterialTheme.typography.bodySmall, color = Sanatan.Sunday)

                            earlier.forEachIndexed { i, d ->
                                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(longDate(d), style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText,
                                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(CycleColors.RoseBg).clickable { pickingEarlier = i }
                                            .padding(horizontal = 14.dp, vertical = 8.dp))
                                    Spacer(Modifier.weight(1f))
                                    androidx.compose.material3.IconButton(onClick = {
                                        earlierText = earlier.filterIndexed { j, _ -> j != i }.joinToString(",")
                                    }) { Icon(Icons.Outlined.Close, str.remove, tint = Sanatan.Muted, modifier = Modifier.size(18.dp)) }
                                }
                            }
                            if (earlier.size < org.sanatan.core.cycle.CycleHistory.SETUP_LOGS - 1) {
                                TextButton(onClick = { pickingEarlier = earlier.size }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(str.cycleAddEarlier)
                                }
                            }
                        }
                    }
                    else -> {
                        CycleQuestion(str.cycleSummaryTitle, str.cycleSummaryHint)
                        BigCard {
                            SummaryRow(str.cycleLastStart, longDate(last)) { step = 0 }
                            SummaryRow(str.cycleLength, str.days(f.num(cycle))) { step = 1 }
                            SummaryRow(str.periodLength, str.days(f.num(period))) { step = 1 }
                            SummaryRow(str.cycleRemind, if (remind && minutes >= 0) str.cycleAlertWhen(before, f.num(before)) + " · " + clock(minutes, f) else str.cycleOffSummary) { step = 2 }
                            if (firstSetup && earlier.isNotEmpty()) SummaryRow(str.cycleEarlier, earlier.joinToString(", ") { "${f.num(it.day)} ${str.monthsGregorian[it.month.number - 1]}" }) { step = 3 }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null, tint = Sanatan.Muted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(str.cyclePrivacy, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) TextButton(onClick = { step-- }) { Text(str.back) }
            Spacer(Modifier.weight(1f))
            val ready = !(remind && minutes < 0 && (step == 2 || summary))
            PrimaryButton(if (summary) saveLabel else str.next, onClick = { if (summary) save() else step++ }, enabled = ready,
                modifier = Modifier.width(200.dp).alpha(if (ready) 1f else 0.45f))
        }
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

@Composable
private fun AccuracyMeter(n: Int, months: Int, unlocked: Boolean) {
    val f = LocalFormat.current
    val str = f.str
    val target = if (unlocked) 1f else (kotlin.math.min(n, 7) - 1) / 7f + 0.08f
    val progress by androidx.compose.animation.core.animateFloatAsState(target.coerceIn(0.05f, 1f), org.sanatan.app.ui.Motion.medium(org.sanatan.app.ui.LocalReducedMotion.current), label = "acc")
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (unlocked) Icons.Outlined.AutoAwesome else Icons.Outlined.Insights, null, tint = CycleColors.Champagne, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(str.cycleAccuracyTitle(n, unlocked), style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText, modifier = Modifier.weight(1f))
            Text(str.cycleDatesAdded(f.num(n)), style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
        }
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(CycleColors.RoseBg)) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(CycleColors.Rose, CycleColors.Champagne))))
        }
        Spacer(Modifier.height(6.dp))
        Text(str.cycleAccuracyBody(n, f.num(months), unlocked), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
    }
}

@Composable
private fun CycleQuestion(title: String, hint: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = Sanatan.Text)
    Spacer(Modifier.height(4.dp))
    Text(hint, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun BigCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).glass(shape).padding(20.dp), content = content)
}

/** A large number with round minus and plus buttons. */
@Composable
private fun BigStepper(label: String?, value: String, unit: String, canDec: Boolean, canInc: Boolean, onDec: () -> Unit, onInc: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (label != null) { Text(label, style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText); Spacer(Modifier.height(8.dp)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.Outlined.Remove, canDec, onDec)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, style = MaterialTheme.typography.displaySmall, color = Sanatan.Text)
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
            }
            RoundButton(Icons.Outlined.Add, canInc, onInc)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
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
    ) { org.sanatan.app.ui.components.AppDatePicker(state) }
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
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).padding(bottom = org.sanatan.app.ui.LocalBarSpace.current), horizontalAlignment = Alignment.CenterHorizontally) {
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
    val c = if (enabled) CycleColors.Rose else Sanatan.Border
    androidx.compose.foundation.layout.Box(
        Modifier.size(56.dp).clip(CircleShape).background(if (enabled) CycleColors.RoseBg else Sanatan.Card)
            .border(1.dp, if (enabled) CycleColors.Champagne.copy(alpha = 0.6f) else Sanatan.Border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = c) }
}

/** Settings > Cycle tracking > set up or edit. */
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

/** Card in Settings: status, Set up / Edit, Turn off (with delete or keep). */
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
            IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = CycleColors.RoseBg)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(str.cycleTitle, style = MaterialTheme.typography.titleSmall)
                Text(if (s.active) str.cycleSummary(f.num(s.effectiveCycle), f.num(s.periodLength)) else str.cycleOffSummary,
                    style = MaterialTheme.typography.caption, color = Sanatan.Muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (s.active) {
            SoftButton(str.cycleViewData, { nav.go(CYCLE_DASHBOARD_ROUTE) }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        // Two equal halves, so the pair reads as one control row.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton(if (s.active) str.cycleEdit else str.cycleSetUp, { nav.go(CYCLE_SETUP_ROUTE) }, Modifier.weight(1f))
            if (s.active) SoftButton(str.cycleTurnOff, { confirmOff = true }, Modifier.weight(1f), tint = Sanatan.Sunday)
        }
        Spacer(Modifier.height(12.dp))
        Text(str.cyclePrivacy, style = MaterialTheme.typography.caption, color = Sanatan.Muted)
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

/** The cycle page: dashboard, expected dates and history. Opened from Settings and from Upcoming's Cycle view; back returns there. */
@Composable
fun CycleDashboardScreen(nav: NavController) {
    val f = LocalFormat.current
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.cycleTitle, onBack = { nav.back() })
            CycleList(nav, org.sanatan.app.ui.todayIn(org.sanatan.app.ui.LocalSettings.current.place.timeZone))
        }
    }
}

/** Occasions > Cycle: no dates or numbers here, only the way to the cycle page. */
@Composable
fun CycleEntry(nav: NavController) {
    val str = LocalFormat.current.str
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + org.sanatan.app.ui.LocalBarSpace.current),
    ) {
        SCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconBadge(Icons.Outlined.Female, tint = CycleColors.Rose, bg = CycleColors.RoseBg, size = 64.dp)
                Spacer(Modifier.height(14.dp))
                Text(str.cycleTitle, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(str.cycleEntryNote, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                PrimaryButton(str.cycleViewData, onClick = { nav.go(CYCLE_DASHBOARD_ROUTE) }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(12.dp))
        PrivacyNote()
    }
}

/** The body of the cycle page: expected periods for the next 12 months, plus "started today". */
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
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
    val hero = RoundedCornerShape(28.dp)
    val icons = listOf(Icons.Outlined.CalendarMonth, Icons.Outlined.NotificationsNone, Icons.Outlined.QuestionAnswer,
        Icons.Outlined.EditCalendar, Icons.Outlined.Insights, Icons.Outlined.Lock)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Premium hero: indigo to orchid, soft halo around the emblem, champagne badge.
        Column(
            Modifier.fillMaxWidth().clip(hero)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(CycleColors.HeroTop, CycleColors.HeroBottom)))
                .drawBehind {
                    drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width / 2f, size.height * 0.34f), radius = size.width * 0.5f),
                        radius = size.width * 0.5f, center = Offset(size.width / 2f, size.height * 0.34f))
                }
                .border(1.dp, Color.White.copy(alpha = 0.22f), hero).padding(horizontal = 22.dp, vertical = 26.dp)
                .riseIn(0),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(CycleColors.Champagne.copy(alpha = 0.16f))
                    .border(1.dp, CycleColors.Champagne.copy(alpha = 0.7f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = Color(0xFFE8CF9C), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(str.cycleExclusive, style = MaterialTheme.typography.labelLarge, color = Color(0xFFF3E3C0))
            }
            Spacer(Modifier.height(22.dp))
            androidx.compose.foundation.layout.Box(
                Modifier.size(104.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color(0xFFE8CF9C).copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(78.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Female, null, tint = Color(0xFFF3E3C0), modifier = Modifier.size(46.dp)) }
            }
            Spacer(Modifier.height(20.dp))
            Text(str.cycleFeatureTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(str.cycleFeatureBody, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.82f), textAlign = TextAlign.Center)
        }
        str.cycleFeatures.forEachIndexed { i, (title, line) ->
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().riseIn(i + 1).clip(shape).glass(shape).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(CycleColors.RoseBg)
                        .border(1.dp, CycleColors.Champagne.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icons[i], null, tint = CycleColors.Rose, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = CycleColors.RoseText)
                    Text(line, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                }
            }
        }
        Text(str.cycleEstimateNote, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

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
