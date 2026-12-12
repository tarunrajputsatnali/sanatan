package org.sanatan.app.ui.screens

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.shape.CircleShape
import org.sanatan.app.ui.LocalReducedMotion
import org.sanatan.app.ui.Motion
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import org.sanatan.app.ui.riseIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Female
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import org.sanatan.app.ui.components.PrimaryButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import org.sanatan.app.ui.components.collapseSection
import org.sanatan.app.ui.components.expandSection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.data.CycleSettings
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.data.Reminder
import org.sanatan.app.notify.CycleReminder
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.go
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass
import org.sanatan.core.i18n.Lang
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal data class Quick(val id: String, val en: String, val hi: String)

internal val QUICK = listOf(
    Quick("ekadashi", "Ekadashi", "एकादशी"),
    Quick("purnima", "Purnima", "पूर्णिमा"),
    Quick("amavasya", "Amavasya", "अमावस्या"),
    Quick("pradosh", "Pradosh Vrat", "प्रदोष व्रत"),
    Quick("sankashti", "Sankashti Chaturthi", "संकष्टी चतुर्थी"),
    Quick("masik_shivaratri", "Masik Shivaratri", "मासिक शिवरात्रि"),
)

/** One upcoming reminder or alarm in the list. */
private class Entry(
    val key: String,
    val at: Instant,
    val style: AlertStyle,
    val title: String,
    /** The day of the festival, vrat, event or expected period this alert is for. */
    val occasion: LocalDate,
    val offset: Int,
    val minutes: Int,
    val reminder: Reminder? = null,
    val event: PersonalEvent? = null,
    val cycle: Boolean = false,
    /** "Every Ekadashi" and the like: one tile for the whole series; [occasion] is the next one. */
    val recurring: Boolean = false,
    /** "Every month" and the like, for a repeating personal event. */
    val repeatLabel: String? = null,
)

/** How far ahead the list goes: a full year. */
private const val LIST_DAYS = 400

/**
 * Reminders tab: every reminder (a notification) and alarm (rings) coming up in the next year, festivals, vrats,
 * the user's own events and the cycle together, one list in date order, grouped by month. Reminders are light
 * tiles with a bell; alarms are bolder blue tiles with an alarm clock. Tap one to change it.
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    val list by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val events by a.events.events.collectAsStateWithLifecycle<List<PersonalEvent>>(initialValue = emptyList())
    val cycleState by a.cycle.settings.collectAsStateWithLifecycle<CycleSettings?>(initialValue = null)
    // Never shown to men (see AppSettings.cycleAllowed).
    val cycle = cycleState?.takeIf { s.cycleAllowed }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 reminders, 2 alarms
    var editing by remember { mutableStateOf<Reminder?>(null) }
    // The festival day of the alert being edited; null for a switched-off alert.
    var editingDay by remember { mutableStateOf<LocalDate?>(null) }
    var quickSheet by remember { mutableStateOf(false) }
    var qSel by remember { mutableStateOf(setOf<String>()) }
    var qRem by remember { mutableStateOf<QChoice>(QChoice.Keep) }
    var qAlm by remember { mutableStateOf<QChoice>(QChoice.Keep) }
    var qDlg by remember { mutableStateOf<AlertStyle?>(null) }
    var quickEdit by remember { mutableStateOf<Pair<Quick, AlertStyle>?>(null) }
    var editingCycle by remember { mutableStateOf(false) }
    val quickState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // What Apply just did: a short confirmation, and the series whose tiles are outlined.
    var applied by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(setOf<String>()) }
    androidx.compose.runtime.LaunchedEffect(applied) {
        if (applied != null) { kotlinx.coroutines.delay(4000); applied = null; fresh = emptySet() }
    }
    val today = todayIn(s.place.timeZone)
    // The next date of every festival, vrat and series: a new or switched-off alert is picked against it.
    val nextDays by produceState<Map<String, LocalDate>>(emptyMap(), s.place, today) {
        val years = listOf(today.year, today.year + 1).map { a.panchang.observances(s.place, it) }
        value = org.sanatan.core.festival.mergeYears(*years.toTypedArray()).filter { it.date >= today }
            .groupBy { it.id }.mapValues { (_, list) -> list.minOf { it.date } }
    }

    val entries by produceState<List<Entry>?>(null, list, events, cycle, s.place, s.lang, today) {
        val now = Clock.System.now()
        val until = now + (LIST_DAYS * 24 * 60).minutes
        val zone = TimeZone.of(s.place.timeZone)
        val hi = s.lang == Lang.HI
        val out = ArrayList<Entry>()
        val everyIds = QUICK.map { it.id }.toSet()
        val seenSeries = HashSet<String>()
        for (d in ReminderScheduler.upcoming(ctx, now)) if (d.at < until) {
            val r = d.reminder
            if (r.targetId in everyIds) {
                // A series (every Ekadashi, Purnima ...): one tile, for the next one coming.
                if (!seenSeries.add(r.key)) continue
                out += Entry("every-${r.key}", d.at, r.style, f.str.everyLabel(if (hi) r.nameHi else r.nameEn),
                    d.observance.date, r.offset, r.minutes, reminder = r, recurring = true)
                continue
            }
            out += Entry("${d.observance.key}#${r.style}", d.at, r.style, if (hi) d.observance.nameHi else d.observance.nameEn,
                d.observance.date, r.offset, r.minutes, reminder = r)
        }
        val seenEvents = HashSet<String>()
        for (d in ReminderScheduler.upcomingEvents(ctx, now)) if (d.at < until) {
            val al = d.event.alertOf(d.style) ?: continue
            if (d.event.repeat != org.sanatan.core.events.Repeat.NEVER) {
                // A repeating event: one tile for the next one coming. The Planner lists every date.
                if (!seenEvents.add("${d.event.id}#${d.style}")) continue
                out += Entry("every-${d.event.id}#${d.style}", d.at, d.style, d.event.name, d.date, al.offset, al.minutes, event = d.event,
                    recurring = true, repeatLabel = f.str.repeatShort(d.event.repeat))
                continue
            }
            out += Entry("${d.event.id}@${d.date}#${d.style}", d.at, d.style, d.event.name, d.date, al.offset, al.minutes, event = d.event)
        }
        val c = cycle
        if (c != null && c.active && c.remind) {
            // One entry: the next one coming, as it is an estimate that moves with each log.
            c.periods(today.minus(DatePeriod(days = 400)), today.plus(DatePeriod(days = 400))).map { it.start }
                .map { st -> st to st.minus(DatePeriod(days = c.remindDaysBefore)).atStartOfDayIn(zone) + c.remindMinutes.minutes }
                .firstOrNull { it.second > now }?.let { (st, at) ->
                    out += Entry("cycle", at, c.remindStyle, f.str.cycleAlertName, st, -c.remindDaysBefore, c.remindMinutes, cycle = true)
                }
        }
        value = out.sortedBy { it.at }
    }

    val all = entries
    val shown = all?.filter { filter == 0 || (filter == 1) == (it.style == AlertStyle.NOTIFY) }
    val off = list.filter { !it.enabled }
    val hasAlarms = all?.any { it.style == AlertStyle.REMIND } == true

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
            item(key = "title") {
                Column {
                    Text(f.str.alertsTab, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp))
                    Text(f.str.remindersTabIntro, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                }
            }
            // Quick add sits at the top, so adding several needs no scrolling past the list.
            item(key = "quick") {
                // One field showing how many series are on; it opens a sheet with each series' reminder and alarm.
                val active = QUICK.count { q -> list.any { it.targetId == q.id && it.enabled } }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.Card)
                        .border(1.dp, Sanatan.Border, RoundedCornerShape(14.dp))
                        .clickable { quickSheet = true }.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(f.str.quickAdd, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (active > 0) Text(f.str.quickOn(f.num(active)), style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
                    Icon(Icons.Outlined.ExpandMore, f.str.expand, tint = Sanatan.Blue600, modifier = Modifier.padding(start = 6.dp))
                }
            }
            applied?.let { msg ->
                item(key = "applied") {
                    Row(
                        Modifier.animateItem().fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(Sanatan.Blue100)
                            .padding(horizontal = 16.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = Sanatan.Blue700, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(msg, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
                    }
                }
            }
            item(key = "filters") {
                Column {
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val nR = all?.count { it.style == AlertStyle.NOTIFY } ?: 0
                        val nA = all?.count { it.style == AlertStyle.REMIND } ?: 0
                        Chip(f.str.all, filter == 0, { filter = 0 })
                        Chip(f.str.reminders + if (nR > 0) " · ${f.num(nR)}" else "", filter == 1, { filter = 1 })
                        Chip(f.str.alarmsLabel + if (nA > 0) " · ${f.num(nA)}" else "", filter == 2, { filter = 2 })
                    }
                    AlarmHealth(hasAlarms = (all?.isNotEmpty() == true), notificationsOnly = !hasAlarms)
                }
            }
            if (shown == null) item(key = "loading") { org.sanatan.app.ui.components.SkeletonCards(3, 2) }
            else if (shown.isEmpty()) item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    org.sanatan.app.ui.components.IconBadge(alertIcon(if (filter == 2) AlertStyle.REMIND else AlertStyle.NOTIFY), size = 56.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(f.str.remindersEmpty, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            else {
                val zone = TimeZone.of(s.place.timeZone)
                // Today and the next 7 days first, then the rest by month, so what is close stands out.
                val todayD = today
                val weekEnd = todayD.plus(kotlinx.datetime.DatePeriod(days = 7))
                fun groupOf(e: Entry): Int { val d = e.at.toLocalDateTime(zone).date
                    return if (d == todayD) -2 else if (d <= weekEnd) -1 else d.year * 100 + d.month.number }
                for ((ym, group) in shown.groupBy { groupOf(it) }) {
                    item(key = "m$ym") {
                        Text(if (ym == -2) f.str.today else if (ym == -1) f.str.thisWeek else f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                    }
                    itemsIndexed(group, key = { _, e -> e.key }) { i, e ->
                        AlertTile(e, zone, Modifier.animateItem().riseIn(i), highlight = e.reminder?.targetId in fresh) {
                            when {
                                e.reminder != null -> { editingDay = e.occasion; editing = e.reminder }
                                e.event != null -> nav.go(Routes.editEvent(e.event.id))
                                e.cycle -> editingCycle = true
                            }
                        }
                    }
                }
            }
            if (off.isNotEmpty()) {
                item(key = "offTitle") { SectionTitle(f.str.alertOff) }
                items(off, key = { "off-" + it.key }) { r ->
                    OffTile(r) { editingDay = null; editing = r }
                }
            }
        }
    }

    editing?.let { r ->
        AlertEditDialog(
            title = if (f.lang == Lang.HI) r.nameHi else r.nameEn, style = r.style, offset = r.offset, minutes = r.minutes, anchor = editingDay ?: nextDays[r.targetId] ?: today,
            onDismiss = { editing = null },
            onSave = { st, o, min ->
                editing = null
                AlertGate.ensure(ctx, alarm = st == AlertStyle.REMIND) {
                    scope.launch { a.reminders.replace(r, r.copy(style = st, dayOffset = o, atMinutes = min, enabled = true)); ReminderScheduler.reschedule(ctx) }
                }
            },
            onRemove = {
                editing = null
                scope.launch { a.reminders.remove(r); ReminderScheduler.reschedule(ctx) }
            },
        )
    }
    // The soonest of the ticked series: the shared date is picked against it, and each repeats the same way.
    val quickFirst = QUICK.filter { it.id in qSel }.mapNotNull { q -> nextDays[q.id]?.let { q to it } }.minByOrNull { it.second }
    val quickAnchor = quickFirst?.second ?: today
    // The date and time a series' alert comes next.
    fun seriesLabel(r: Reminder): String {
        val coming = entries?.firstOrNull { it.reminder?.key == r.key }
        return alertDateLabel(coming?.occasion ?: nextDays[r.targetId] ?: today, r.offset, r.minutes, f)
    }
    // Quick add: tick any series, pick one shared reminder and/or alarm, press Apply once.
    if (quickSheet) androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = { quickSheet = false; qSel = emptySet(); qRem = QChoice.Keep; qAlm = QChoice.Keep }, containerColor = Sanatan.GlassSheet,
        sheetState = quickState,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(f.str.quickAdd, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { qSel = if (qSel.size == QUICK.size) emptySet() else QUICK.map { it.id }.toSet() }) {
                    Text(if (qSel.size == QUICK.size) f.str.clearAll else f.str.selectAll)
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                // One grouped list: name and current state on the left, a switch on the right to include the series.
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Sanatan.Card).border(1.dp, Sanatan.Border, RoundedCornerShape(16.dp))) {
                    QUICK.forEachIndexed { i, q ->
                        val rem = list.firstOrNull { it.targetId == q.id && it.style == AlertStyle.NOTIFY }
                        val alm = list.firstOrNull { it.targetId == q.id && it.style == AlertStyle.REMIND }
                        val on = q.id in qSel
                        if (i > 0) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(Sanatan.Border))
                        Row(
                            Modifier.fillMaxWidth().clickable { qSel = if (on) qSel - q.id else qSel + q.id }.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(f.str.everyLabel(if (f.lang == Lang.HI) q.hi else q.en), style = MaterialTheme.typography.titleSmall)
                                val parts = listOfNotNull(
                                    rem?.let { it.offset * 1440 + it.minutes to f.str.reminderLabel + " " + seriesLabel(it) },
                                    alm?.let { it.offset * 1440 + it.minutes to f.str.alarmLabel + " " + seriesLabel(it) })
                                    .sortedBy { it.first }.map { it.second } // whichever comes first is listed first
                                Text(if (parts.isEmpty()) f.str.off else parts.joinToString("\n"), style = MaterialTheme.typography.bodySmall,
                                    color = Sanatan.Muted, maxLines = 2)
                            }
                            Box(
                                Modifier.padding(start = 12.dp).size(26.dp).clip(CircleShape)
                                    .background(if (on) Sanatan.Blue600 else androidx.compose.ui.graphics.Color.Transparent)
                                    .border(1.5.dp, if (on) Sanatan.Blue600 else Sanatan.Muted.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.animation.AnimatedVisibility(on, enter = androidx.compose.animation.scaleIn(Motion.bouncy(LocalReducedMotion.current)) + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Check, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(when {
                        qSel.isEmpty() -> f.str.quickPickHint
                        qRem == QChoice.Keep && qAlm == QChoice.Keep -> f.str.quickNowChoose
                        else -> f.str.quickForSelected(f.num(qSel.size))
                    },
                    style = MaterialTheme.typography.labelLarge, color = Sanatan.Muted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (style in listOf(AlertStyle.NOTIFY, AlertStyle.REMIND)) {
                        val ch = if (style == AlertStyle.NOTIFY) qRem else qAlm
                        val set = ch is QChoice.On
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (set) Sanatan.Blue100 else Sanatan.Card)
                                .border(1.dp, if (set) Sanatan.Blue100 else Sanatan.Border, RoundedCornerShape(14.dp))
                                .clickable(enabled = qSel.isNotEmpty()) { qDlg = style }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(alertIcon(style), null, tint = if (qSel.isEmpty()) Sanatan.Muted else Sanatan.Blue700, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (style == AlertStyle.NOTIFY) f.str.reminderLabel else f.str.alarmLabel, style = MaterialTheme.typography.labelLarge)
                                Text(when (ch) { is QChoice.On -> alertDateLabel(quickAnchor, ch.offset, ch.minutes, f); QChoice.Off -> f.str.off; QChoice.Keep -> f.str.noChange },
                                    style = MaterialTheme.typography.bodySmall, color = if (set) Sanatan.Blue700 else Sanatan.Muted)
                            }
                        }
                    }
                }
                // A cycle reminder switched off can be turned on again from here.
                val cy = cycle
                if (cy != null && cy.active && !cy.remind) {
                    Spacer(Modifier.height(12.dp))
                    Chip(f.str.cycleAlertName, false, { quickSheet = false; editingCycle = true }, rose = true)
                }
            }
            val canApply = qSel.isNotEmpty() && (qRem != QChoice.Keep || qAlm != QChoice.Keep)
            PrimaryButton(if (qSel.isEmpty()) f.str.apply else f.str.applyTo(f.num(qSel.size)), onClick = {
                val sel = QUICK.filter { it.id in qSel }
                val choices = listOf(AlertStyle.NOTIFY to qRem, AlertStyle.REMIND to qAlm)
                val message = f.str.quickApplied(f.num(sel.size))
                val needsAlarm = qAlm is QChoice.On
                // Slide the sheet away first, so the list behind it shows the change.
                scope.launch { quickState.hide() }.invokeOnCompletion {
                    quickSheet = false
                    qSel = emptySet(); qRem = QChoice.Keep; qAlm = QChoice.Keep
                }
                AlertGate.ensure(ctx, alarm = needsAlarm, onDeclined = { applied = f.str.quickNotApplied }) {
                    scope.launch {
                        for (q in sel) for ((style, ch) in choices) {
                            val ex = list.firstOrNull { it.targetId == q.id && it.style == style }
                            when (ch) {
                                QChoice.Keep -> {}
                                QChoice.Off -> if (ex != null) a.reminders.remove(ex)
                                is QChoice.On -> { val base = ex ?: Reminder.new(q.id, q.en, q.hi, style)
                                    a.reminders.replace(base, base.copy(style = style, dayOffset = ch.offset, atMinutes = ch.minutes, enabled = true)) }
                            }
                        }
                        ReminderScheduler.reschedule(ctx)
                        filter = 0
                        fresh = sel.map { it.id }.toSet()
                        applied = message
                    }
                }
            }, enabled = canApply, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp).alpha(if (canApply) 1f else 0.45f))
        }
    }
    qDlg?.let { style ->
        val cur = (if (style == AlertStyle.NOTIFY) qRem else qAlm) as? QChoice.On
        AlertEditDialog(
            title = f.str.quickForSelected(f.num(qSel.size)), style = style, offset = cur?.offset ?: 0, minutes = cur?.minutes, anchor = quickAnchor,
            note = quickFirst?.takeIf { qSel.size > 1 }?.let { (q, d) -> f.str.alertRepeatsFor(if (f.lang == Lang.HI) q.hi else q.en, f.shortDate(d)) },
            onDismiss = { qDlg = null },
            onSave = { st, o, min ->
                qDlg = null
                val c = QChoice.On(o, min)
                if (st == AlertStyle.NOTIFY) qRem = c else qAlm = c
            },
            onRemove = { qDlg = null; if (style == AlertStyle.NOTIFY) qRem = QChoice.Off else qAlm = QChoice.Off },
        )
    }
    val c = cycle
    if (editingCycle && c != null) {
        val cycleDay = entries?.firstOrNull { it.cycle }?.occasion
            ?: c.periods(today, today.plus(DatePeriod(days = 400))).firstOrNull { it.start > today }?.start ?: today
        AlertEditDialog(
            title = f.str.cycleAlertName, style = c.remindStyle,
            offset = if (c.remind) -c.remindDaysBefore else 0, minutes = c.remindMinutes.takeIf { c.remind }, anchor = cycleDay,
            onDismiss = { editingCycle = false },
            onSave = { st, o, min ->
                editingCycle = false
                AlertGate.ensure(ctx, alarm = st == AlertStyle.REMIND) {
                    scope.launch { a.cycle.setReminder(true, st, -o, min); CycleReminder.reschedule(ctx) }
                }
            },
            onRemove = if (!c.remind) null else ({
                editingCycle = false
                scope.launch { a.cycle.setReminder(false, c.remindStyle, c.remindDaysBefore, c.remindMinutes); CycleReminder.reschedule(ctx) }
            }),
        )
    }
}

/** Colours of the two kinds of tile: reminders light, alarms bolder. */
private object TileColors {
    val ReminderBg get() = Sanatan.Card
    val ReminderBorder get() = Sanatan.Border
    val AlarmBg get() = if (Sanatan.dark) Color(0xFF1B2C52) else Color(0xFFE6EEFF)
    val AlarmBorder get() = if (Sanatan.dark) Color(0xFF34508F) else Color(0xFFB9CDFB)
}

/**
 * One upcoming alert: the day it goes off on the left, what it is for and when, and a tag that says
 * Reminder (bell, light) or Alarm (alarm clock, filled blue).
 */
@Composable
private fun AlertTile(e: Entry, zone: TimeZone, modifier: Modifier = Modifier, highlight: Boolean = false, onClick: () -> Unit) {
    val f = LocalFormat.current
    val alarm = e.style == AlertStyle.REMIND
    val day = e.at.toLocalDateTime(zone).date
    val shape = RoundedCornerShape(16.dp)
    val bg = if (e.cycle) CycleColors.RoseBg else if (alarm) TileColors.AlarmBg else TileColors.ReminderBg
    val border = if (e.cycle) Color(0xFFFBCFDA) else if (alarm) TileColors.AlarmBorder else TileColors.ReminderBorder
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(bg).border(if (highlight) 2.dp else 1.dp, if (highlight) Sanatan.Blue600 else border, shape)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The day the alert comes.
        Column(
            Modifier.width(46.dp).clip(RoundedCornerShape(12.dp))
                .background(if (alarm && !e.cycle) Color(0xFF1D4ED8) else Sanatan.Card)
                .border(1.dp, if (alarm && !e.cycle) Sanatan.Blue700 else border, RoundedCornerShape(12.dp))
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val c = if (alarm && !e.cycle) Color.White else Sanatan.Blue900
            Text(f.num(day.day), style = MaterialTheme.typography.titleMedium, color = c, fontWeight = FontWeight.Bold)
            Text(f.str.weekdaysShort[day.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall,
                color = if (alarm && !e.cycle) Color(0xFFDBEAFE) else Sanatan.Muted, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (e.event != null) { Icon(Icons.Outlined.Event, null, tint = Sanatan.Muted, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
                if (e.cycle) { Icon(Icons.Outlined.Female, null, tint = CycleColors.Rose, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
                Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (alarm) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(alertDateLabel(e.occasion, e.offset, e.minutes, f),
                style = MaterialTheme.typography.bodySmall,
                color = if (alarm) Sanatan.Blue700 else Sanatan.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (e.recurring) Text(listOfNotNull(e.repeatLabel, f.str.forDate(f.shortDate(e.occasion))).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = Sanatan.Muted, maxLines = 1)
            else if (e.offset != 0) Text(f.str.forDate(f.shortDate(e.occasion)), style = MaterialTheme.typography.bodySmall,
                color = Sanatan.Muted, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        KindTag(e.style)
    }
}

/** Small tag: "Reminder" with a bell (light) or "Alarm" with an alarm clock (filled). */
@Composable
private fun KindTag(style: AlertStyle) {
    val f = LocalFormat.current
    val alarm = style == AlertStyle.REMIND
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.clip(shape).background(if (alarm) Color(0xFF1D4ED8) else Sanatan.Blue50).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val c = if (alarm) Color.White else Sanatan.Blue700
        Icon(alertIcon(style), null, tint = c, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (alarm) f.str.alarmLabel else f.str.reminderLabel, style = MaterialTheme.typography.labelSmall, color = c, maxLines = 1)
    }
}

/** A festival or vrat alert that was turned off: dimmed, tap to set it again. */
@Composable
private fun OffTile(r: Reminder, onClick: () -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).glass(shape)
            .clickable(onClick = onClick).padding(12.dp).alpha(0.7f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        org.sanatan.app.ui.components.IconBadge(alertIcon(r.style), Sanatan.Muted, Sanatan.Border, 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (f.lang == Lang.HI) r.nameHi else r.nameEn, style = MaterialTheme.typography.titleSmall)
            Text(clock(r.minutes, f), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
        Text(f.str.turnOn, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
    }
}

/**
 * Everything that can stop a reminder from ringing, checked each time the screen comes back:
 * notifications off, exact alarms not allowed, full-screen alarms not allowed (Android 14+), and the
 * battery saver. Each shows one line and a button to the right system screen; only shown when the user
 * has reminders, and the battery note can be dismissed.
 */
@Composable
private fun AlarmHealth(hasAlarms: Boolean, notificationsOnly: Boolean = false) {
    if (!hasAlarms) return
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val resumed = org.sanatan.app.ui.rememberResumeTick()
    val prefs = remember { ctx.getSharedPreferences("alarm_health", android.content.Context.MODE_PRIVATE) }
    var batteryDismissed by remember { mutableStateOf(prefs.getBoolean("battery_dismissed", false)) }
    val notifOk = remember(resumed) { notificationsAllowed(ctx) }
    val exactOk = remember(resumed) { canExactAlarm(ctx) }
    val fullOk = remember(resumed) { canFullScreenAlarm(ctx) }
    val batteryOk = remember(resumed) { ignoresBatteryOptimizations(ctx) }
    @Composable
    fun Note(text: String, button: String, onClick: () -> Unit, onDismiss: (() -> Unit)? = null) {
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.NoteBg).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.AlarmOff, null, tint = Sanatan.Warn, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = Sanatan.Warn)
            }
            Row {
                TextButton(onClick = onClick) { Text(button) }
                if (onDismiss != null) TextButton(onClick = onDismiss) { Text(str.notNow, color = Sanatan.Muted) }
            }
        }
    }
    if (!notifOk) Note(str.alarmNeedsNotifications, str.openSettings, {
        AlertGate.ensure(ctx) {}
    })
    if (notificationsOnly) return
    if (!exactOk) Note(str.exactAlarmNote, str.openSettings, { openExactAlarmSettings(ctx) })
    if (!fullOk) Note(str.alarmNeedsFullScreen, str.openSettings, { openFullScreenSettings(ctx) })
    if (!batteryOk && !batteryDismissed) Note(str.alarmBatteryNote, str.openSettings, { openBatterySettings(ctx) }, onDismiss = {
        batteryDismissed = true
        prefs.edit().putBoolean("battery_dismissed", true).apply()
    })
}


/** What the quick sheet will do to the ticked series for one kind of alert: leave it, switch it off, or set it. */
private sealed interface QChoice {
    data object Keep : QChoice
    data object Off : QChoice
    data class On(val offset: Int, val minutes: Int) : QChoice
}
