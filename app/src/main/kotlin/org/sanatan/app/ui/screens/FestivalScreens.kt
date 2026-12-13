package org.sanatan.app.ui.screens

import org.sanatan.app.ui.theme.softTopEdge
import org.sanatan.app.ui.riseIn
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.imePadding
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.sanatan.app.data.Lead
import org.sanatan.app.data.Reminder
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.share.ShareCards
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.DetailIcons
import org.sanatan.app.ui.components.DetailRow
import org.sanatan.app.ui.components.ExpandableCard
import org.sanatan.app.ui.components.IconTint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restaurant
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.components.HeroCard
import org.sanatan.app.ui.components.InfoRow
import org.sanatan.app.ui.components.Loading
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass
import org.sanatan.core.festival.Category
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang

private const val PAST_DAYS = 90

private val DISPUTED = setOf("holika_dahan", "holi", "janmashtami", "ekadashi", "raksha_bandhan")

@Composable
fun FestivalsScreen(nav: NavController) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val today = todayIn(s.place.timeZone)
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 cycle, 2 my events, 3 customised view
    // The customised view: what to show together. 1 festivals, 2 vrats, 3 jayantis, 4 national and global, 5 Hindu months,
    // 6 monthly vrats, 7 cycle, 8 my events, 9 Amavasya, 10 Purnima. Remembered on the phone.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("ui_state", android.content.Context.MODE_PRIVATE) }
    var picked by remember { mutableStateOf(prefs.getString("planner_view", "1,2")!!.split(',').mapNotNull { it.toIntOrNull() }.toSet()) }
    var showPicker by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val list by produceState<List<Observance>?>(null, s.place, today) {
        // Merged by key: a period running over New Year (Panchak) is in both years, and a repeated key crashes the list.
        value = org.sanatan.core.festival.mergeYears(a.panchang.observances(s.place, today.year), a.panchang.observances(s.place, today.year + 1))
            .filter { (it.endDate ?: it.date) >= today && it.date <= LocalDate(today.year + 1, today.month.number, 1) }
    }
    // The last three months, for the pulled-down part.
    val before by produceState(emptyList<Observance>(), s.place, today) {
        val from = today.minus(kotlinx.datetime.DatePeriod(days = PAST_DAYS))
        value = org.sanatan.core.festival.mergeYears(*(from.year..today.year).map { a.panchang.observances(s.place, it) }.toTypedArray())
            .filter { (it.endDate ?: it.date) < today && it.date >= from }
    }
    val reminders by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val reminderIds = reminders.map { it.targetId }.toSet()
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val cycleActive = a.cycle.settings.collectAsStateWithLifecycle(initialValue = null).value?.active == true
    val cycleOn = s.cycleAllowed && cycleActive
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Text(f.str.occasions, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(f.str.search) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Sanatan.Muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Sanatan.Card, unfocusedContainerColor = Sanatan.Card,
                    unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Four filters: All, Cycle (only when on), My events, and a customised view that mixes any of them.
                val labels = listOf(f.str.all, f.str.cycleChip, f.str.myEvents, f.str.customView + if (picked.isNotEmpty()) " · ${f.num(picked.size)}" else "")
                val order = if (cycleOn) listOf(0, 1, 2, 3) else listOf(0, 2, 3)
                for (i in order) Chip(labels[i], filter == i, { filter = i; if (i == 3) showPicker = true }, rose = i == 1)
            }
            if (showPicker) CustomViewDialog(picked, cycleOn, onDismiss = { showPicker = false }) {
                picked = it; prefs.edit().putString("planner_view", it.joinToString(",")).apply()
            }
            if (filter == 2) { MyEventsList(nav, query, today); return@Column }
            if (filter == 1 && cycleOn) { CycleUpcoming(nav, today); return@Column }
            if (filter == 3) {
                CustomViewList(nav, list, before, picked, query, today, cycleOn, reminderIds)
                return@Column
            }
            val all = list
            if (all == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(6, 2) }; return@Column }
            // The list is rebuilt only when the data, filter or search text change.
            val entries = remember(all, query, events, s, today) {
                val q = query.trim().lowercase()
                val to = LocalDate(today.year + 1, today.month.number, 1)
                all.filter { o -> o.recurring?.name != "PANCHAK" && (q.isEmpty() || o.nameEn.lowercase().contains(q) || o.nameHi.contains(query.trim())) }
                    .map { DayEntry.Occasion(it) } +
                    events.filter { q.isEmpty() || it.name.lowercase().contains(q) }.flatMap { e -> e.days(today, to).map { DayEntry.Mine(it.date, e, it.day, it.length) } } +
                    holidayEntries(s, today, to, query)
            }
            val past = remember(before, query, events, s, today) {
                val q = query.trim().lowercase()
                val from = today.minus(kotlinx.datetime.DatePeriod(days = PAST_DAYS))
                val yesterday = today.minus(kotlinx.datetime.DatePeriod(days = 1))
                before.filter { o -> !o.minor && o.recurring?.name != "PANCHAK" && (q.isEmpty() || o.nameEn.lowercase().contains(q) || o.nameHi.contains(query.trim())) }
                    .map { DayEntry.Occasion(it) } +
                    events.filter { q.isEmpty() || it.name.lowercase().contains(q) }.flatMap { e -> e.days(from, yesterday).map { DayEntry.Mine(it.date, e, it.day, it.length) } } +
                    holidayEntries(s, from, yesterday, query)
            }
            PlannerList(nav, entries, today, reminderIds, past)
        }
    }
}

@Composable
fun FestivalDetailScreen(nav: NavController, key: String) {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    val date = LocalDate.parse(key.substringAfter('@'))
    val o by produceState<Observance?>(null, s.place, key) {
        value = a.panchang.observances(s.place, date.year).firstOrNull { it.key == key }
            ?: a.panchang.allOn(s.place, date).firstOrNull { it.id == key.substringBefore('@') }
    }
    val reminders by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    var editingAlert by remember { mutableStateOf<AlertStyle?>(null) }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            val obs = o
            TopBar(obs?.title(f.lang) ?: "", onBack = { nav.back() }) {
                if (obs != null) IconButton(onClick = { ShareCards.shareObservance(ctx, s, obs) }) {
                    Icon(Icons.Rounded.Share, f.str.share, tint = Sanatan.Blue700)
                }
            }
            if (obs == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(2, 3) }; return@Column }
            val alerts = reminders.filter { it.targetId == obs.id }
            editingAlert?.let { style ->
                val existing = alerts.firstOrNull { it.style == style }
                val base = existing ?: Reminder.new(obs.id, genericName(obs, Lang.EN), genericName(obs, Lang.HI), style)
                AlertEditDialog(
                    title = genericName(obs, f.lang), style = style,
                    // A new one starts as "On the day", with the time still to pick.
                    offset = existing?.offset ?: 0, minutes = existing?.minutes,
                    onDismiss = { editingAlert = null },
                    onSave = { st, off, min ->
                        editingAlert = null
                        AlertGate.ensure(ctx, alarm = st == AlertStyle.REMIND) {
                            scope.launch {
                                a.reminders.replace(base, base.copy(style = st, dayOffset = off, atMinutes = min, enabled = true))
                                ReminderScheduler.reschedule(ctx)
                            }
                        }
                    },
                    onRemove = if (existing == null) null else ({
                        editingAlert = null
                        scope.launch { a.reminders.remove(existing); ReminderScheduler.reschedule(ctx) }
                    }),
                )
            }
            Column(Modifier.softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
                HeroCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(obs.title(f.lang), style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.weight(1f))
                        val motif = org.sanatan.app.ui.components.FestivalArt.motif(obs)
                        if (motif != null) org.sanatan.app.ui.components.FestivalMotif(motif, 72.dp)
                        else Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Icon(DetailIcons.category(obs.category.name), null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    // A period (Kharmas, Panchak ...) uses short dates, so both ends are always readable.
                    HeroTag(obs.endDate?.let { "${f.shortDate(obs.date)} – ${f.shortDate(it)} ${f.num(it.year)}" } ?: f.longDate(obs.date), Icons.Rounded.CalendarMonth)
                    Text(if (f.lang == Lang.HI) obs.aboutHi else obs.aboutEn, style = MaterialTheme.typography.bodyMedium, color = Sanatan.OnHeroSoft)
                    // Two choices for every festival and vrat: a notification, an alarm, or both.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (style in listOf(AlertStyle.NOTIFY, AlertStyle.REMIND)) {
                            val existing = alerts.firstOrNull { it.style == style }
                            val on = existing != null
                            val label = when (style) {
                                AlertStyle.NOTIFY -> if (on) f.str.notifyOn else f.str.notifyMe
                                AlertStyle.REMIND -> if (on) f.str.reminderOn else f.str.remindMe
                            }
                            Column(Modifier.weight(1f)) {
                                PrimaryButton(label, icon = if (on) Icons.Rounded.CheckCircle else alertIcon(style), light = true,
                                    modifier = Modifier.fillMaxWidth(), onClick = { editingAlert = style })
                                if (existing != null) Text(alertWhenLabel(existing.offset, existing.minutes, f), style = MaterialTheme.typography.bodySmall,
                                    color = Sanatan.OnHeroSoft, maxLines = 1, modifier = Modifier.padding(top = 4.dp, start = 6.dp))
                            }
                        }
                    }
                    if (obs.recurring != null) Text(f.str.everyLabel(genericName(obs, f.lang)), style = MaterialTheme.typography.bodySmall, color = Sanatan.OnHeroSoft)
                }
                SectionTitle(f.str.panchang)
                SCard(padding = 12.dp) {
                    if (obs.start != null && obs.end != null && obs.recurring?.name != "SANKRANTI") {
                        DetailRow(DetailIcons.tithi, f.str.tithiTime, "${f.timeOn(obs.start!!, obs.date)} – ${f.timeOn(obs.end!!, obs.date)}", tint = IconTint.Moon, bg = IconTint.MoonBg)
                    }
                    if (obs.recurring?.name == "SANKRANTI" && obs.start != null) {
                        DetailRow(DetailIcons.sunSign, if (f.lang == Lang.HI) "संक्रांति क्षण" else "Sankranti moment", f.timeOn(obs.start!!, obs.date), tint = IconTint.Sun, bg = IconTint.SunBg)
                    }
                    if (obs.paranaStart != null && obs.paranaEnd != null) {
                        DetailRow(Icons.Rounded.Restaurant, f.str.parana, "${f.weekday(obs.paranaStart!!)}, ${f.range(obs.paranaStart!!, obs.paranaEnd!!)}", tint = IconTint.Good, bg = IconTint.GoodBg)
                    }
                    DetailRow(DetailIcons.category(obs.category.name), if (f.lang == Lang.HI) "दिन" else "Day", f.longDate(obs.date))
                }
                val ruleText = if (f.lang == Lang.HI && obs.ruleHi.isNotBlank()) obs.ruleHi else obs.ruleEn
                if (ruleText.isNotBlank()) Spacer(Modifier.height(12.dp))
                if (ruleText.isNotBlank()) ExpandableCard(title = f.str.rule, icon = Icons.Rounded.Info) {
                    Text(ruleText, style = MaterialTheme.typography.bodyMedium)
                }
                if (obs.id in DISPUTED) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.NoteBg).padding(14.dp)) {
                        Text(f.str.disputedNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Warn)
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(f.str.openPanchang, onClick = { nav.go(Routes.day(obs.date)) })
            }
        }
    }
}

/** "Ekadashi" for every Ekadashi rather than this one's name; the festival's own name otherwise. */
fun genericName(o: Observance, lang: Lang): String = when (o.recurring?.name) {
    null -> if (lang == Lang.HI) o.nameHi else o.nameEn
    "EKADASHI" -> if (lang == Lang.HI) "एकादशी" else "Ekadashi"
    "PRADOSH" -> if (lang == Lang.HI) "प्रदोष व्रत" else "Pradosh Vrat"
    "SANKRANTI" -> if (lang == Lang.HI) "संक्रांति" else "Sankranti"
    "PURNIMA" -> if (lang == Lang.HI) "पूर्णिमा" else "Purnima"
    "AMAVASYA" -> if (lang == Lang.HI) "अमावस्या" else "Amavasya"
    else -> if (lang == Lang.HI) o.nameHi else o.nameEn
}

/** Whether an observance belongs to one of the chosen kinds of the customised view. */
private fun inView(o: Observance, picked: Set<Int>): Boolean {
    if (o.recurring?.name == "PANCHAK") return false
    val monthly = QUICK.map { it.id }.toSet()
    return (1 in picked && (o.category == Category.FESTIVAL || o.category == Category.SANKRANTI)) ||
        (2 in picked && o.category == Category.VRAT) ||
        (3 in picked && o.category == Category.JAYANTI) ||
        (4 in picked && o.category == Category.GREGORIAN) ||
        (5 in picked && o.category == Category.PERIOD) ||
        (6 in picked && o.id in monthly && !o.minor) ||
        // A named day replaces the plain monthly entry (Diwali is an Amavasya, Holika Dahan a Purnima), so match those too.
        (9 in picked && (o.recurring?.name == "AMAVASYA" || o.id == "diwali" || "Amavasya" in o.nameEn)) ||
        (10 in picked && (o.recurring?.name == "PURNIMA" || o.id == "holika_dahan" || "Purnima" in o.nameEn))
}

/** Popup: tick any mix of festivals, vrats, jayantis, national and global days, Hindu months, monthly vrats, cycle and my events. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CustomViewDialog(picked: Set<Int>, cycleOn: Boolean, onDismiss: () -> Unit, onChange: (Set<Int>) -> Unit) {
    val f = LocalFormat.current
    val items = listOf(1 to f.str.festivalsFilter, 2 to f.str.vrats, 3 to f.str.jayantis, 4 to f.str.national, 5 to f.str.periods,
        6 to f.str.monthlyVrats, 9 to f.str.amavasya, 10 to f.str.purnima, 8 to f.str.myEvents, 11 to f.str.holidays) + (if (cycleOn) listOf(7 to f.str.cycleChip) else emptyList())
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(f.str.customViewTitle) },
        text = {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((id, label) in items) Chip(label, id in picked, { onChange(if (id in picked) picked - id else picked + id) }, rose = id == 7)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(f.str.done) } },
        containerColor = Sanatan.Card,
    )
}

@Composable
private fun CustomViewList(nav: NavController, list: List<Observance>?, before: List<Observance>, picked: Set<Int>, query: String, today: LocalDate, cycleOn: Boolean, reminderIds: Set<String>) {
    val a = app()
    val f = LocalFormat.current
    val s = LocalSettings.current
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val cycle by a.cycle.settings.collectAsStateWithLifecycle<org.sanatan.app.data.CycleSettings?>(initialValue = null)
    if (picked.isEmpty()) {
        Text(f.str.customViewTitle, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.padding(16.dp))
        return
    }
    val entries = remember(list, events, cycle, picked, query, today, cycleOn, s) {
        val q = query.trim().lowercase()
        val out = ArrayList<DayEntry>()
        list?.filter { inView(it, picked) && (q.isEmpty() || it.nameEn.lowercase().contains(q) || it.nameHi.contains(query.trim())) }
            ?.forEach { out += DayEntry.Occasion(it) }
        if (8 in picked) {
            val from = today
            val to = today.plus(kotlinx.datetime.DatePeriod(years = 1))
            for (e in events) if (q.isEmpty() || e.name.lowercase().contains(q)) for (d in e.days(from, to)) out += DayEntry.Mine(d.date, e, d.day, d.length)
        }
        if (11 in picked) out += holidayEntries(s, today, LocalDate(today.year + 1, today.month.number, 1), query)
        val c = cycle
        if (7 in picked && cycleOn && c != null && c.active) {
            c.periods(today.minus(kotlinx.datetime.DatePeriod(days = org.sanatan.core.cycle.Cycle.PERIOD_RANGE.last)), today.plus(kotlinx.datetime.DatePeriod(years = 1)))
                .filter { it.end >= today }.forEachIndexed { i, r -> out += DayEntry.Period(r, first = i == 0) }
        }
        out
    }
    if (list == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(6, 2) }; return }
    val past = remember(before, events, picked, query, today, s) {
        val q = query.trim().lowercase()
        val from = today.minus(kotlinx.datetime.DatePeriod(days = PAST_DAYS))
        val yesterday = today.minus(kotlinx.datetime.DatePeriod(days = 1))
        val out = ArrayList<DayEntry>()
        before.filter { inView(it, picked) && (q.isEmpty() || it.nameEn.lowercase().contains(q) || it.nameHi.contains(query.trim())) }
            .forEach { out += DayEntry.Occasion(it) }
        if (8 in picked) for (e in events) if (q.isEmpty() || e.name.lowercase().contains(q)) for (d in e.days(from, yesterday)) out += DayEntry.Mine(d.date, e, d.day, d.length)
        if (11 in picked) out += holidayEntries(s, from, yesterday, query)
        out
    }
    PlannerList(nav, entries, today, reminderIds, past)
}
