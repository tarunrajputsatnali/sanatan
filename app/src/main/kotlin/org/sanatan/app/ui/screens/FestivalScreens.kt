package org.sanatan.app.ui.screens

import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.imePadding
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restaurant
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
import org.sanatan.core.festival.Category
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang

private val DISPUTED = setOf("holika_dahan", "holi", "janmashtami", "ekadashi", "raksha_bandhan")

@Composable
fun FestivalsScreen(nav: NavController) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val today = todayIn(s.place.timeZone)
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 cycle, 2 my events, 3 special days
    var sub by rememberSaveable { mutableIntStateOf(1) } // inside special days: 1 festivals ... 6 monthly vrats
    var query by rememberSaveable { mutableStateOf("") }
    val list by produceState<List<Observance>?>(null, s.place, today) {
        // Merged by key: a period running over New Year (Panchak) is in both years, and a repeated key crashes the list.
        value = org.sanatan.core.festival.mergeYears(a.panchang.observances(s.place, today.year), a.panchang.observances(s.place, today.year + 1))
            .filter { (it.endDate ?: it.date) >= today && it.date <= LocalDate(today.year + 1, today.month.number, 1) }
    }
    val reminders by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val reminderIds = reminders.map { it.targetId }.toSet()
    val cycleActive = a.cycle.settings.collectAsStateWithLifecycle(initialValue = null).value?.active == true
    val cycleOn = s.cycleAllowed && cycleActive
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Text(f.str.occasions, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(f.str.search) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Sanatan.Muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Four filters: All, Cycle (only when on), My events, and Special days.
                val labels = listOf(f.str.all, f.str.cycleChip, f.str.myEvents, f.str.specialDays)
                val order = if (cycleOn) listOf(0, 1, 2, 3) else listOf(0, 2, 3)
                for (i in order) Chip(labels[i], filter == i, { filter = i }, rose = i == 1)
            }
            // Special days: festivals, vrats, jayantis, national and global days, Hindu months, and the monthly vrats (Ekadashi, Purnima ...).
            if (filter == 3) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val subs = listOf(1 to f.str.festivalsFilter, 2 to f.str.vrats, 3 to f.str.jayantis, 4 to f.str.national, 5 to f.str.periods, 6 to f.str.monthlyVrats)
                for ((id, label) in subs) Chip(label, sub == id, { sub = id })
            }
            if (filter == 2) { MyEventsList(nav, query, today); return@Column }
            if (filter == 1 && cycleOn) { CycleList(nav, today); return@Column }
            val all = list
            if (all == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(6, 2) }; return@Column }
            // Filtering and grouping run again only when the list, filter or search text change.
            val grouped = remember(all, filter, sub, query) {
            val q = query.trim().lowercase()
            val shown = all.filter { o ->
                val monthly = QUICK.map { it.id }.toSet()
                val catOk = when (if (filter == 3) sub else 0) {
                    1 -> o.category == Category.FESTIVAL || o.category == Category.SANKRANTI
                    2 -> o.category == Category.VRAT
                    3 -> o.category == Category.JAYANTI
                    4 -> o.category == Category.GREGORIAN
                    5 -> o.category == Category.PERIOD
                    6 -> o.id in monthly && !o.minor
                    else -> o.recurring?.name != "PANCHAK"
                }
                catOk && (q.isEmpty() || o.nameEn.lowercase().contains(q) || o.nameHi.contains(query.trim()))
            }
            shown.groupBy { it.date.year * 100 + it.date.month.number }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                for ((ym, items) in grouped) {
                    item(key = "h$ym") {
                        Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                            modifier = Modifier.animateItem().padding(top = 10.dp, bottom = 6.dp))
                    }
                    // Rows fade and slide into place when the filter or search changes.
                    items(items, key = { it.key }) { o -> FestivalRow(o, o.id in reminderIds, Modifier.animateItem()) { nav.go(Routes.festival(o.key)) } }
                }
            }
        }
    }
}

@Composable
private fun FestivalRow(o: Observance, hasReminder: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val f = LocalFormat.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(Color.White).border(1.dp, Sanatan.Border, shape)
            .clickable(onClick = onClick).then(if (o.minor) Modifier.alpha(0.6f).padding(horizontal = 12.dp, vertical = 6.dp) else Modifier.padding(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.width(48.dp).clip(RoundedCornerShape(10.dp)).background(when (o.category) { Category.VRAT -> Sanatan.Blue50; Category.GREGORIAN -> androidx.compose.ui.graphics.Color(0xFFF1F5F9); else -> Sanatan.Blue100 }).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.num(o.date.day), style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue900)
            Text(f.str.weekdaysShort[o.date.dayOfWeek.ordinal.let { (it + 1) % 7 }], style = MaterialTheme.typography.labelSmall, color = Sanatan.Blue700, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(DetailIcons.category(o.category.name), null, tint = Sanatan.Blue600, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(o.title(f.lang), style = MaterialTheme.typography.titleSmall)
            }
            val sub = o.endDate?.let { "${f.shortDate(o.date)} – ${f.shortDate(it)}" }
                ?: (if (f.lang == Lang.HI) o.aboutHi else o.aboutEn)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 1)
        }
        if (hasReminder) Icon(Icons.Outlined.AlarmOn, null, tint = Sanatan.Blue600, modifier = Modifier.size(18.dp))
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
                    Icon(Icons.Outlined.Share, f.str.share, tint = Sanatan.Blue700)
                }
            }
            if (obs == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(2, 3) }; return@Column }
            val alerts = reminders.filter { it.targetId == obs.id }
            editingAlert?.let { style ->
                val existing = alerts.firstOrNull { it.style == style }
                val base = existing ?: Reminder.new(obs.id, genericName(obs, Lang.EN), genericName(obs, Lang.HI), style)
                AlertEditDialog(
                    title = genericName(obs, f.lang), style = style, offset = base.offset, minutes = base.minutes,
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
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                HeroCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(obs.title(f.lang), style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.weight(1f))
                        val motif = org.sanatan.app.ui.components.FestivalArt.motif(obs)
                        if (motif != null) org.sanatan.app.ui.components.FestivalMotif(motif, 72.dp)
                        else Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            Icon(DetailIcons.category(obs.category.name), null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    HeroTag(f.longDate(obs.date) + (obs.endDate?.let { " – ${f.longDate(it)}" } ?: ""), Icons.Outlined.CalendarMonth)
                    Text(if (f.lang == Lang.HI) obs.aboutHi else obs.aboutEn, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Blue100)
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
                                PrimaryButton(label, icon = if (on) Icons.Outlined.CheckCircle else alertIcon(style), light = true,
                                    modifier = Modifier.fillMaxWidth(), onClick = { editingAlert = style })
                                if (existing != null) Text(alertWhenLabel(existing.offset, existing.minutes, f), style = MaterialTheme.typography.bodySmall,
                                    color = Sanatan.Blue100, maxLines = 1, modifier = Modifier.padding(top = 4.dp, start = 6.dp))
                            }
                        }
                    }
                    if (obs.recurring != null) Text(f.str.everyLabel(genericName(obs, f.lang)), style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue100)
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
                        DetailRow(Icons.Outlined.Restaurant, f.str.parana, "${f.weekday(obs.paranaStart!!)}, ${f.range(obs.paranaStart!!, obs.paranaEnd!!)}", tint = IconTint.Good, bg = IconTint.GoodBg)
                    }
                    DetailRow(DetailIcons.category(obs.category.name), if (f.lang == Lang.HI) "दिन" else "Day", f.longDate(obs.date))
                }
                val ruleText = if (f.lang == Lang.HI && obs.ruleHi.isNotBlank()) obs.ruleHi else obs.ruleEn
                if (ruleText.isNotBlank()) Spacer(Modifier.height(12.dp))
                if (ruleText.isNotBlank()) ExpandableCard(title = f.str.rule, icon = Icons.Outlined.Info) {
                    Text(ruleText, style = MaterialTheme.typography.bodyMedium)
                }
                if (obs.id in DISPUTED) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF7ED)).padding(14.dp)) {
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
