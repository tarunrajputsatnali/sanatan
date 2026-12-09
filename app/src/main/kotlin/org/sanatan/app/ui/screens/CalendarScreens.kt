package org.sanatan.app.ui.screens

import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import org.sanatan.app.ui.Motion
import org.sanatan.app.ui.pressScale
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.minus
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.sanatan.app.data.MonthCell
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.Dot
import org.sanatan.app.ui.components.HeroCard
import org.sanatan.app.ui.components.Loading
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.festival.Category
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.Paksha
import org.sanatan.core.panchang.MonthSystem

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(nav: NavController) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val today = todayIn(s.place.timeZone)
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var month by rememberSaveable { mutableIntStateOf(today.month.number) }
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    // Dates show at once; tithis (fast, cached) and festival dots fill in behind.
    // Kept per month so the month sliding out keeps its own cells while the new one slides in.
    val monthCells = remember(s.place) { androidx.compose.runtime.mutableStateMapOf<Int, List<MonthCell>>() }
    LaunchedEffect(s.place, year, month) {
        val ym = year * 100 + month
        if (monthCells[ym]?.firstOrNull()?.tithi == null) monthCells[ym] = a.panchang.monthTithis(s.place, year, month)
        monthCells[ym] = a.panchang.month(s.place, year, month)
    }
    val sel = LocalDate.parse(selected)
    val selData = rememberDayData(sel, withUpcoming = false)
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val selEvents = remember(events, sel) { events.filter { it.occursOn(sel) } }
    // Expected period days (estimates, only when the user turned cycle tracking on). Never leaves the phone.
    val cycle by a.cycle.settings.collectAsStateWithLifecycle(initialValue = null)
    val selCycle = remember(cycle, sel) { cycle?.periods(sel, sel)?.firstOrNull() }
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    var direction by remember { mutableIntStateOf(1) }

    fun shift(by: Int) {
        direction = by
        var m = month + by; var y = year
        if (m < 1) { m = 12; y-- }
        if (m > 12) { m = 1; y++ }
        month = m; year = y
        selected = (if (y == today.year && m == today.month.number) today else LocalDate(y, m, 1)).toString()
    }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(f.str.calendar, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                PrimaryButton(f.str.year, onClick = { nav.go(Routes.annual(year)) }, icon = Icons.Outlined.GridView, light = true)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { shift(-1) }) { Icon(Icons.Outlined.ChevronLeft, f.str.previousMonth, tint = Sanatan.Blue700) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(f.monthTitle(year, month), style = MaterialTheme.typography.headlineMedium)
                    selData?.let {
                        Text("${f.hinduMonth(it.day)} · ${f.samvat(it.day)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue600, fontWeight = FontWeight.Medium)
                    }
                }
                IconButton(onClick = { shift(1) }) { Icon(Icons.Outlined.ChevronRight, f.str.nextMonth, tint = Sanatan.Blue700) }
            }
            Spacer(Modifier.height(10.dp))
            SCard(padding = 8.dp) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    f.str.weekdaysShort.forEachIndexed { i, w ->
                        Text(w, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                            color = if (i == 0) Sanatan.Sunday else Sanatan.Muted)
                    }
                }
                // Months slide sideways in the direction of travel; swipe left or right to change month.
                val swipe = Modifier.pointerInput(today) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total < -60.dp.toPx()) shift(1) else if (total > 60.dp.toPx()) shift(-1) },
                    ) { _, d -> total += d }
                }
                androidx.compose.animation.AnimatedContent(
                    targetState = year * 100 + month,
                    modifier = swipe,
                    transitionSpec = {
                        if (reduced) (androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None)
                        else {
                            val d = direction
                            (slideInHorizontally(tween(Motion.SLOW, easing = Motion.Decelerate)) { w -> d * w / 3 } + fadeIn(tween(Motion.MEDIUM, 60)))
                                .togetherWith(slideOutHorizontally(tween(Motion.SLOW, easing = Motion.Decelerate)) { w -> -d * w / 3 } + fadeOut(tween(Motion.FAST)))
                                .using(SizeTransform(clip = true))
                        }
                    },
                    label = "month",
                ) { ym ->
                    val y = ym / 100; val m = ym % 100
                    val plain = remember(ym) { plainMonth(y, m) }
                    val list = monthCells[ym] ?: plain
                    val start = LocalDate(y, m, 1)
                    val end = start.plus(kotlinx.datetime.DatePeriod(months = 1)).minus(kotlinx.datetime.DatePeriod(days = 1))
                    val eventDays = remember(events, ym) { events.flatMap { it.occurrences(start, end) }.toSet() }
                    val cycleDays = remember(cycle, ym) {
                        cycle?.periods(start, end)?.flatMap { r ->
                            generateSequence(r.start) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it <= r.end }.toList()
                        }?.toSet() ?: emptySet()
                    }
                    Column {
                        MonthGrid(list.map { c -> if (c.date in eventDays) c.copy(hasObservance = true) else c }, today, sel, cycleDays) { selected = it.toString() }
                        if (cycleDays.isNotEmpty()) CycleLegend()
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Dot(Sanatan.Blue400); Spacer(Modifier.width(5.dp))
                    Text(f.str.festivalOrVrat, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
                    Spacer(Modifier.width(14.dp))
                    Text(f.str.ksLegend, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
                }
            }
            Spacer(Modifier.height(14.dp))
            val d = selData
            HeroCard(Modifier.animateContentSize(Motion.medium(reduced))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${f.num(sel.day)} ${f.str.monthsGregorian[sel.month.number - 1]}${if (sel == today) " · ${f.str.today}" else ""}",
                        style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(f.weekday(sel), style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue100, maxLines = 1, softWrap = false)
                }
                if (d == null) org.sanatan.app.ui.components.SkeletonBar(0.5f, 16.dp, Color.White.copy(alpha = 0.25f)) else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.tithiLine(d.day), style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
                        org.sanatan.app.ui.components.FestivalArt.forDay(d.observances)?.let { org.sanatan.app.ui.components.FestivalMotif(it, 48.dp) }
                    }
                    for (o in d.observances.filter { it.recurring?.name != "PANCHAK" }) {
                        Text(o.title(f.lang), style = MaterialTheme.typography.titleSmall, color = Color(0xFFE0ECFF))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        d.day.sunrise?.let { Text("${f.str.sunrise} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
                        d.day.sunset?.let { Text("${f.str.sunset} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
                    }
                }
                if (selCycle != null) {
                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WaterDrop, null, tint = Color(0xFFFFD1DC), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(f.str.cycleCalendarLine, style = MaterialTheme.typography.titleSmall, color = Color(0xFFFFE4EA))
                    }
                }
                for (e in selEvents) {
                    Row(Modifier.clickable { nav.go(Routes.editEvent(e.id)) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Event, null, tint = Color(0xFFE0ECFF), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(e.name + if (e.allDay) "" else " · " + clock(e.minutes, f), style = MaterialTheme.typography.titleSmall, color = Color(0xFFE0ECFF))
                    }
                    if (e.notes.isNotBlank()) Text(e.notes.trim(), style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue100, maxLines = 2,
                        modifier = Modifier.padding(start = 24.dp))
                }
                // Side by side when they fit; "+ Add Event" drops below Open full Panchang when space is tight.
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    PrimaryButton(f.str.openPanchang, onClick = { nav.go(Routes.day(sel)) }, light = true)
                    // Plain white text on the blue card, not a button.
                    Text(f.str.addEvent, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).clickable { nav.go(Routes.addEvent(sel)) }
                            .padding(horizontal = 14.dp).wrapContentHeight(Alignment.CenterVertically))
                }
            }
        }
    }
}

/** Dates of a month without tithis yet, shown until the cached grid arrives. */
private fun plainMonth(year: Int, month: Int): List<MonthCell> =
    generateSequence(LocalDate(year, month, 1)) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it.month.number == month }
        .map { MonthCell(it, null, false) }.toList()

@Composable
private fun CycleLegend() {
    val f = LocalFormat.current
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(CycleColors.RoseDay))
        Spacer(Modifier.width(5.dp))
        Text(f.str.cycleChip, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
    }
}

@Composable
private fun MonthGrid(cells: List<MonthCell>, today: LocalDate, selected: LocalDate, cycleDays: Set<LocalDate> = emptySet(), onPick: (LocalDate) -> Unit) {
    val f = LocalFormat.current
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    val lead = cells.first().date.dayOfWeek.isoDayNumber % 7
    val slots: List<MonthCell?> = List(lead) { null } + cells
    for (row in slots.chunked(7)) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val c = row.getOrNull(i)
                Box(Modifier.weight(1f).height(56.dp).padding(1.dp)) {
                    if (c != null) {
                        val isSel = c.date == selected
                        val isToday = c.date == today
                        val shape = RoundedCornerShape(12.dp)
                        // The blue selection fades and grows into place, and fades from the day left behind.
                        val selA by animateFloatAsState(if (isSel) 1f else 0f, Motion.medium(reduced), label = "sel")
                        val sunday = c.date.dayOfWeek.isoDayNumber == 7
                        val base = if (sunday) Sanatan.Sunday else Sanatan.Text
                        val numColor by animateColorAsState(if (isSel) Color.White else base, Motion.medium(reduced), label = "selText")
                        val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Column(
                            Modifier.fillMaxSize().pressScale(press, 0.94f).clip(shape)
                                .then(if (isToday) Modifier.background(Sanatan.Blue50)
                                    else if (c.date in cycleDays) Modifier.background(CycleColors.RoseDay) else Modifier)
                                .drawBehind {
                                    if (selA > 0f) {
                                        val k = 0.85f + 0.15f * selA
                                        scale(k) { drawRoundRect(Sanatan.hero, cornerRadius = CornerRadius(12.dp.toPx()), alpha = selA) }
                                    }
                                }
                                .clickable(interactionSource = press, indication = androidx.compose.foundation.LocalIndication.current) { onPick(c.date) }
                                .semantics { this.selected = isSel }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(f.num(c.date.day), fontSize = 17.sp, fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = numColor, style = MaterialTheme.typography.bodyLarge)
                            val t = c.tithi
                            val label = if (t == null) "" else when (t.number) {
                                15 -> if (f.lang.name == "HI") "पूर्णिमा" else "Purn."
                                30 -> if (f.lang.name == "HI") "अमा." else "Amav."
                                else -> "${Names.pakshaShort(t.paksha, f.lang)} ${f.num(t.inPaksha)}"
                            }
                            Text(label, fontSize = 10.sp, maxLines = 1,
                                color = if (isSel) Sanatan.Blue100 else if (t?.inPaksha == 15) Sanatan.Blue600 else Sanatan.Muted,
                                fontWeight = if (t?.inPaksha == 15) FontWeight.SemiBold else FontWeight.Normal, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(2.dp))
                            Dot(if (c.hasObservance) (if (isSel) Color(0xFFE0ECFF) else Sanatan.Blue400) else Color.Transparent, 5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnnualScreen(nav: NavController, year: Int) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 festivals, 2 vrats
    val obs by produceState<List<Observance>?>(null, s.place, year) { value = a.panchang.observances(s.place, year) }
    val spans by produceState<List<org.sanatan.app.data.HinduSpan>>(emptyList(), s.place, year, s.monthSystem) {
        value = a.panchang.hinduSpans(s.place, year, s.monthSystem)
    }
    val today = todayIn(s.place.timeZone)
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val eventDays = remember(events, year) { events.flatMap { it.occurrences(LocalDate(year, 1, 1), LocalDate(year, 12, 31)) }.toSet() }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.num(year), onBack = { nav.back() }) {
                IconButton(onClick = { nav.go(Routes.annual(year - 1)) { popUpTo("annual/{y}") { inclusive = true } } }) { Icon(Icons.Outlined.ChevronLeft, f.str.previousYear, tint = Sanatan.Blue700) }
                IconButton(onClick = { nav.go(Routes.annual(year + 1)) { popUpTo("annual/{y}") { inclusive = true } } }) { Icon(Icons.Outlined.ChevronRight, f.str.nextYear, tint = Sanatan.Blue700) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(f.str.all, filter == 0, { filter = 0 })
                Chip(f.str.festivalsFilter, filter == 1, { filter = 1 })
                Chip(f.str.vrats, filter == 2, { filter = 2 })
                Chip(f.str.national, filter == 3, { filter = 3 })
            }
            // Months draw at once; festival marks and Hindu months fill in when ready.
            val marked = remember(obs, filter) {
                val list = obs.orEmpty()
                list.filter {
                it.category != Category.PERIOD && !it.minor && when (filter) {
                    1 -> it.category != Category.VRAT && it.category != Category.GREGORIAN
                    2 -> it.category == Category.VRAT
                    3 -> it.category == Category.GREGORIAN
                    else -> true
                }
            }.groupBy { it.date }
            }
            val markedDays = remember(marked, eventDays) { marked.keys + eventDays }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = 14.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Sanatan.Blue500))
                    Spacer(Modifier.width(6.dp))
                    Text(Names.paksha(Paksha.SHUKLA, f.lang), style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
                    Spacer(Modifier.width(14.dp))
                    Box(Modifier.size(width = 14.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Sanatan.BorderStrong))
                    Spacer(Modifier.width(6.dp))
                    Text(Names.paksha(Paksha.KRISHNA, f.lang), style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
                    Spacer(Modifier.weight(1f))
                    Text(if (s.monthSystem == MonthSystem.PURNIMANTA) f.str.purnimanta else f.str.amanta,
                        style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, maxLines = 1)
                }
                for (rowMonths in (1..12).chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (m in rowMonths) {
                            SCard(Modifier.weight(1f), padding = 8.dp) {
                                Text(f.str.monthsGregorian[m - 1], style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
                                Spacer(Modifier.height(4.dp))
                                val ms = spans.filter { it.start.month.number == m }
                                MiniMonth(year, m, markedDays, today, ms) { nav.go(Routes.day(it)) }
                                HinduMonthLines(ms)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniMonth(year: Int, month: Int, marked: Set<LocalDate>, today: LocalDate, spans: List<org.sanatan.app.data.HinduSpan>, onPick: (LocalDate) -> Unit) {
    val f = LocalFormat.current
    val first = LocalDate(year, month, 1)
    val lead = first.dayOfWeek.isoDayNumber % 7
    val days = (1..31).mapNotNull { runCatching { LocalDate(year, month, it) }.getOrNull() }
    val slots: List<LocalDate?> = List(lead) { null } + days
    for (row in slots.chunked(7)) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val d = row.getOrNull(i)
                Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                    if (d != null) {
                        val sp = spans.firstOrNull { d >= it.start && d <= it.end }
                        if (sp != null) {
                            // paksha band: a thin strip along the bottom of the cell, joined across days
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)
                                .background(if (sp.paksha == Paksha.SHUKLA) Sanatan.Blue500 else Sanatan.BorderStrong))
                        }
                        val isMarked = d in marked
                        Box(
                            Modifier.fillMaxWidth(0.95f).widthIn(max = 22.dp).aspectRatio(1f).clip(RoundedCornerShape(50))
                                .then(if (isMarked) Modifier.background(Sanatan.Blue100) else Modifier)
                                .then(if (d == today) Modifier.background(Sanatan.Blue600) else Modifier)
                                .clickable { onPick(d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(f.num(d.day), fontSize = 9.sp, style = MaterialTheme.typography.labelSmall,
                                color = if (d == today) Color.White else if (isMarked) Sanatan.Blue900 else Sanatan.Text)
                        }
                    }
                }
            }
        }
    }
}

/** One line per Hindu month in this Gregorian month: name and the date range it covers. */
@Composable
private fun HinduMonthLines(spans: List<org.sanatan.app.data.HinduSpan>) {
    if (spans.isEmpty()) return
    val f = LocalFormat.current
    // merge the two pakshas of one month into a single line
    val groups = ArrayList<Pair<org.sanatan.app.data.HinduSpan, LocalDate>>()
    for (sp in spans) {
        val last = groups.lastOrNull()
        if (last != null && last.first.monthIndex == sp.monthIndex && last.first.adhik == sp.adhik) groups[groups.size - 1] = last.first to sp.end
        else groups += sp to sp.end
    }
    Spacer(Modifier.height(6.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Sanatan.Border))
    Spacer(Modifier.height(4.dp))
    for ((sp, end) in groups) {
        val name = (if (sp.adhik) Names.adhik(f.lang) + " " else "") + Names.month(sp.monthIndex, f.lang)
        val range = if (sp.start == end) f.num(sp.start.day) else "${f.num(sp.start.day)}–${f.num(end.day)}"
        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp,
                color = if (sp.adhik) Sanatan.Warn else Sanatan.Blue700, maxLines = 1, modifier = Modifier.weight(1f))
            Text(range, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Sanatan.Muted, maxLines = 1)
        }
    }
}
