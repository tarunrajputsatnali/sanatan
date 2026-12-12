package org.sanatan.app.ui.screens

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.activity.compose.BackHandler
import org.sanatan.app.ui.theme.glass
import org.sanatan.app.ui.riseIn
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
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.material.icons.outlined.Female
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
import androidx.compose.material.icons.outlined.Today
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
import org.sanatan.app.ui.theme.glassPanel
import androidx.compose.ui.graphics.Brush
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
    val cycleState by a.cycle.settings.collectAsStateWithLifecycle(initialValue = null)
    val cycle = cycleState?.takeIf { s.cycleAllowed }
    val selCycle = remember(cycle, sel) { cycle?.periods(sel, sel)?.firstOrNull() }
    // What the month grid highlights: the user's own choice, kept on the phone.
    val uiPrefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("ui_state", android.content.Context.MODE_PRIVATE)
    var shown by remember {
        mutableStateOf(uiPrefs.getStringSet("month_highlights", null)?.let { saved -> Highlight.entries.filter { it.name in saved }.toSet() } ?: Highlight.DEFAULT)
    }
    var choosing by remember { mutableStateOf(false) }
    val quickIds = shown.filter { it.quick }.map { it.id }.toSet()
    val quickDays by androidx.compose.runtime.produceState(emptyMap<String, Set<LocalDate>>(), s.place, quickIds, year, month) {
        if (quickIds.isEmpty()) { value = emptyMap(); return@produceState }
        val years = setOf(year) + (if (month == 1) setOf(year - 1) else emptySet()) + (if (month == 12) setOf(year + 1) else emptySet())
        val obs = years.flatMap { a.panchang.observances(s.place, it) }.filter { it.id in quickIds && !it.minor }
        value = obs.groupBy { it.id }.mapValues { (_, list) -> list.map { it.date }.toSet() }
    }
    // Cycle can be chosen only when tracking is on.
    val offered = Highlight.entries.filter { it != Highlight.CYCLE || cycle?.active == true }
    fun label(h: Highlight) = when (h) {
        Highlight.HOLIDAYS -> f.str.holidays
        Highlight.EVENTS -> f.str.myEvents
        Highlight.CYCLE -> f.str.cycleChip
        Highlight.FESTIVALS -> f.str.festivalOrVrat
        else -> QUICK.first { it.id == h.id }.let { if (f.lang == org.sanatan.core.i18n.Lang.HI) it.hi else it.en }
    }
    if (choosing) HighlightDialog(offered, shown, ::label, onToggle = { h ->
        shown = if (h in shown) shown - h else shown + h
        uiPrefs.edit().putStringSet("month_highlights", shown.map { it.name }.toSet()).apply()
    }, onDismiss = { choosing = false })
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    var direction by remember { mutableIntStateOf(1) }
    // Looking at another month: same slim bar as the year overview.
    val otherMonth = year != today.year || month != today.month.number
    // Tapping the month name turns the calendar card into a year overview, in place (no new screen).
    var yearView by rememberSaveable { mutableStateOf(false) }
    var viewYear by rememberSaveable { mutableIntStateOf(year) }
    BackHandler(enabled = yearView) { yearView = false }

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
            // Narrow screens or large text: the title stays whole and the buttons drop to the next line.
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(f.str.calendar, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = true))
                CityChip { nav.go(Routes.CITY) }
            }
            Spacer(Modifier.height(12.dp))
            val d = selData
            // The selected day: big date and the Moon, tags for tithi, month and festivals, sun times, then actions.
            // The festival that gives the day its sticker goes first, so tag and sticker agree.
            val dayMotif = org.sanatan.app.ui.components.FestivalArt.forDay(d?.observances.orEmpty().filter { !it.minor })
            val specials = d?.observances.orEmpty().filter { it.recurring?.name != "PANCHAK" && !it.minor }
                .sortedBy { if (dayMotif != null && org.sanatan.app.ui.components.FestivalArt.motif(it) == dayMotif) 0 else 1 }
            HeroCard(ambient = org.sanatan.app.ui.components.ambientFor(dayMotif, d?.day?.tithis?.first()?.value?.number)) {
                // One bar for every state: date with the day's Moon or sticker, the top tag with "+N", then two small buttons.
                DateHeadline(sel, sel == today, d?.day?.tithis?.first()?.value?.number, d?.observances.orEmpty(), todayTag = false)
                // Tags across the bar; below them "Go to today" on the left and "Check Panchang" on the right, under the sticker.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !yearView,
                        enter = androidx.compose.animation.expandVertically(Motion.medium(reduced)) + fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically(Motion.medium(reduced)) + fadeOut(),
                    ) {
                        Column(Modifier.padding(top = 10.dp)) {
                            if (d == null) org.sanatan.app.ui.components.SkeletonBar(0.5f, 22.dp, Color.White.copy(alpha = 0.25f)) else {
                                val DI = org.sanatan.app.ui.components.DetailIcons
                                val items = buildList {
                                    for (h in org.sanatan.core.festival.GazettedHolidays.on(sel)) add(BarTag(f.str.govtHoliday + ": " + if (f.lang == org.sanatan.core.i18n.Lang.HI) h.nameHi else h.nameEn, DI.category("GREGORIAN"), true, null))
                                    for (o in specials) add(BarTag(o.title(f.lang), DI.category(o.category.name), true, null))
                                    for (e in selEvents) add(BarTag(e.name + if (e.allDay) "" else " · " + clock(e.minutes, f), Icons.Outlined.Event, false) { nav.go(Routes.editEvent(e.id)) })
                                    add(BarTag("${Names.paksha(d.day.paksha, f.lang)} ${Names.tithi(d.day.tithis.first().value, f.lang)}", DI.tithi, false, null))
                                    add(BarTag(f.hinduMonth(d.day), DI.month, false, null))
                                    if (selCycle != null) add(BarTag(f.str.cycleCalendarLine, Icons.Outlined.Female, false, null))
                                }
                                CappedTags(items) { nav.go(Routes.day(sel)) }
                            }
                        }
                    }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  if (sel != today) {
                        Row(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.95f))
                                .clickable { direction = 1; year = today.year; month = today.month.number; selected = today.toString(); yearView = false }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Today, null, tint = Color(0xFF1E3FAE), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(f.str.goToday, style = MaterialTheme.typography.labelMedium, color = Color(0xFF1E3FAE), fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFF1E3FAE), modifier = Modifier.size(16.dp))
                        }
                  } else {
                        // On today's date a plain "Today" label takes the button's place: outlined, not tappable.
                        Row(
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Today, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(f.str.today, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                  }
                  Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = if (sel != today) 0.16f else 0.95f))
                            .then(if (sel != today) Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp)) else Modifier)
                            .clickable { nav.go(Routes.day(sel)) }.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val c = if (sel != today) Color.White else Color(0xFF1E3FAE)
                        Text(f.str.checkPanchang, style = MaterialTheme.typography.labelMedium, color = c, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Icon(Icons.Outlined.ChevronRight, null, tint = c, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(24.dp)).padding(8.dp)) {
              // The month minimises towards its own place among the twelve; the other months appear around it.
              val origin = TransformOrigin(((month - 1) % 2 + 0.5f) / 2f, ((month - 1) / 2 + 0.5f) / 6f)
              androidx.compose.animation.AnimatedContent(
                targetState = yearView,
                transitionSpec = {
                    if (reduced) (fadeIn(tween(Motion.FAST)) togetherWith fadeOut(tween(Motion.FAST)))
                    else (scaleIn(Motion.bouncy(false), initialScale = 0.3f, transformOrigin = origin) + fadeIn(tween(Motion.MEDIUM)))
                        .togetherWith(scaleOut(tween(Motion.MEDIUM), targetScale = 0.3f, transformOrigin = origin) + fadeOut(tween(Motion.FAST)))
                        .using(SizeTransform(clip = false))
                },
                label = "yearView",
              ) { isYear ->
              if (isYear) YearOverview(viewYear, today, year * 100 + month, { viewYear += it }, { m -> year = viewYear; month = m; direction = 1
                    selected = (if (year == today.year && m == today.month.number) today else LocalDate(year, m, 1)).toString(); yearView = false }, { yearView = false })
              else Column {
                Box(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { shift(-1) }) { Icon(Icons.Outlined.ChevronLeft, f.str.previousMonth, tint = Sanatan.Blue700) }
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { viewYear = year; yearView = true },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.monthTitle(year, month), style = MaterialTheme.typography.titleLarge)
                            Icon(Icons.Outlined.ExpandMore, null, tint = Sanatan.Blue600, modifier = Modifier.size(20.dp))
                        }
                        selData?.let {
                            Text("${f.hinduMonth(it.day)} · ${f.samvat(it.day)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue600, fontWeight = FontWeight.Medium)
                        }
                        }
                    IconButton(onClick = { shift(1) }) { Icon(Icons.Outlined.ChevronRight, f.str.nextMonth, tint = Sanatan.Blue700) }
                }
                }

                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)) {
                    f.str.weekdaysShort.forEachIndexed { i, w ->
                        Text(w, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                            color = if (i == 0 || (i == 6 && s.saturdayHoliday)) Sanatan.Holiday else Sanatan.Muted)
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
                            (slideInHorizontally(androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(0.9f, 380f)) { w -> d * w / 3 } + fadeIn(tween(Motion.MEDIUM, 60)))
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
                    val cycleDays = remember(cycle, ym) {
                        cycle?.periods(start, end)?.flatMap { r ->
                            generateSequence(r.start) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it <= r.end }.toList()
                        }?.toSet() ?: emptySet()
                    }
                    val dark = Sanatan.dark
                    val marks = remember(quickDays, events, ym, shown, f.lang, dark) {
                        offered.filter { it in shown && it != Highlight.HOLIDAYS && it != Highlight.CYCLE && it != Highlight.FESTIVALS }.map { h ->
                            val days = if (h == Highlight.EVENTS) events.flatMap { it.occurrences(start, end) } else quickDays[h.id].orEmpty()
                            Mark(label(h), h.color, h.shape, days.filter { it in start..end }.toSet())
                        }.filter { it.dates.isNotEmpty() }
                    }
                    val dayMarks = remember(marks) {
                        buildMap<LocalDate, List<Mark>> { for (m in marks) for (d in m.dates) put(d, get(d).orEmpty() + m) }
                    }
                    Column {
                        MonthGrid(list, today, sel, if (Highlight.CYCLE in shown) cycleDays else emptySet(), dayMarks, Highlight.FESTIVALS in shown,
                            { Highlight.HOLIDAYS in shown && s.isHoliday(it) }) { selected = it.toString() }
                        CalendarLegend(Highlight.HOLIDAYS in shown, Highlight.CYCLE in shown && cycleDays.isNotEmpty(), Highlight.FESTIVALS in shown, marks)
                    }
                }
                Box(Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp, end = 8.dp).height(1.dp).background(Sanatan.Border))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        val pill = RoundedCornerShape(16.dp)
                        Row(
                            Modifier.clip(pill).border(1.dp, Sanatan.Blue400, pill).clickable(role = androidx.compose.ui.semantics.Role.Button) { choosing = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Tune, null, tint = Sanatan.Blue600, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(f.str.highlight, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700, maxLines = 1)
                        }
                    }
                    Text(f.str.ksLegend, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, textAlign = TextAlign.End)
                }
              }
              }
            }
        }
    }
}

/** Dates of a month without tithis yet, shown until the cached grid arrives. */
private fun plainMonth(year: Int, month: Int): List<MonthCell> =
    generateSequence(LocalDate(year, month, 1)) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it.month.number == month }
        .map { MonthCell(it, null, false) }.toList()

/** Tick what the month calendar should highlight; several can be on together. Changes apply at once. */
@Composable
private fun HighlightDialog(offered: List<Highlight>, shown: Set<Highlight>, label: (Highlight) -> String, onToggle: (Highlight) -> Unit, onDismiss: () -> Unit) {
    val f = LocalFormat.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(f.str.done) } },
        title = { Text(f.str.highlightTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (h in offered) Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = h in shown, role = androidx.compose.ui.semantics.Role.Checkbox) { onToggle(h) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MarkIcon(h.shape, h.color, 14.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(label(h), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    androidx.compose.material3.Checkbox(checked = h in shown, onCheckedChange = null)
                }
            }
        },
    )
}

/** What the highlights mean, for the types that are on and present this month. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(holidays: Boolean, cycle: Boolean, festivals: Boolean, marks: List<Mark>) {
    val f = LocalFormat.current
    // A tidy grid: equal columns, dot then label, left-aligned. Two columns when text is large.
    val cols = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) 2 else 3
    val items = buildList {
        if (holidays) add(Triple(MarkShape.SQUARE, Highlight.HOLIDAYS.color, f.str.holidayLegend))
        if (cycle) add(Triple(MarkShape.SQUARE, Highlight.CYCLE.color, f.str.cycleChip))
        for (m in marks) add(Triple(m.shape, m.color, m.label))
        if (festivals) add(Triple(MarkShape.CIRCLE, Highlight.FESTIVALS.color, f.str.festivalOrVrat))
    }
    if (items.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, start = 8.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in items.chunked(cols)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until cols) {
                    val it = row.getOrNull(i)
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        if (it != null) {
                            MarkIcon(it.first, it.second, 10.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(it.third, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(cells: List<MonthCell>, today: LocalDate, selected: LocalDate, cycleDays: Set<LocalDate> = emptySet(), marks: Map<LocalDate, List<Mark>> = emptyMap(), festivals: Boolean = false, isHoliday: (LocalDate) -> Boolean = { false }, onPick: (LocalDate) -> Unit) {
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
                        val selK by animateFloatAsState(if (isSel) 1f else 0f, if (reduced) androidx.compose.animation.core.snap() else Motion.bouncy(false), label = "sel")
                        val selA = selK.coerceIn(0f, 1f)
                        val base = if (isHoliday(c.date)) Sanatan.Holiday else Sanatan.Text
                        val numColor by animateColorAsState(if (isSel) Color.White else base, Motion.medium(reduced), label = "selText")
                        val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Column(
                            Modifier.fillMaxSize().pressScale(press, 0.94f).clip(shape)
                                .then(if (isToday) Modifier.background(Sanatan.Blue50.copy(alpha = 0.75f))
                                    else if (c.date in cycleDays) Modifier.background(Highlight.CYCLE.color.copy(alpha = if (Sanatan.dark) 0.34f else 0.20f))
                                    else Modifier)
                                .drawBehind {
                                    if (selA > 0f) {
                                        val k = 0.80f + 0.20f * selK
                                        scale(k) {
                                            drawRoundRect(Sanatan.hero, cornerRadius = CornerRadius(12.dp.toPx()), alpha = selA)
                                            // a faint gloss on the upper half, so the chosen day reads like a glass bead
                                            drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f * selA), Color.Transparent), endY = size.height * 0.6f), cornerRadius = CornerRadius(12.dp.toPx()))
                                        }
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
                                color = if (isSel) Sanatan.OnHeroSoft else if (t?.inPaksha == 15) Sanatan.Blue600 else Sanatan.Muted,
                                fontWeight = if (t?.inPaksha == 15) FontWeight.SemiBold else FontWeight.Normal, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(2.dp))
                            Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                val own = marks[c.date].orEmpty()
                                for (m in own.take(3)) MarkIcon(m.shape, if (isSel) Color.White else m.color, 8.dp)
                                if (festivals && c.hasObservance && own.size < 3) MarkIcon(MarkShape.CIRCLE, if (isSel) Color(0xFFE0ECFF) else Highlight.FESTIVALS.color, 5.dp)
                            }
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

private val HolidayGreen = Color(0xFF1E8E4E) // fill behind a white number in the year view

/** What the year view shades. One at a time; the last choice is remembered on the phone. */
private enum class YearMark { HOLIDAYS, CYCLE, EVENTS }

/** The year overview inside the calendar card: twelve small months with one kind of day shaded; tap a month to open it. */
@Composable
private fun YearOverview(year: Int, today: LocalDate, currentYm: Int, onShift: (Int) -> Unit, onPick: (Int) -> Unit, onClose: () -> Unit) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val obs by produceState<List<Observance>?>(null, s.place, year) { value = a.panchang.observances(s.place, year) }
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val cycleState by a.cycle.settings.collectAsStateWithLifecycle(initialValue = null)
    // Cycle is offered only when the feature is allowed and tracking is on.
    val cycle = cycleState?.takeIf { s.cycleAllowed && it.active }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("ui_state", android.content.Context.MODE_PRIVATE) }
    var saved by remember { mutableStateOf(runCatching { YearMark.valueOf(prefs.getString("year_mark", null)!!) }.getOrDefault(YearMark.HOLIDAYS)) }
    val choices = YearMark.entries.filter { it != YearMark.CYCLE || cycle != null }
    val mode = if (saved in choices) saved else YearMark.HOLIDAYS
    var menu by remember { mutableStateOf(false) }
    fun label(m: YearMark) = when (m) {
        YearMark.HOLIDAYS -> f.str.holidays
        YearMark.CYCLE -> f.str.cycleChip
        YearMark.EVENTS -> f.str.myEvents
    }
    val official = org.sanatan.core.festival.GazettedHolidays.year(year) != null
    val marked = remember(mode, events, cycle, year, s.saturdayHoliday) {
        val first = LocalDate(year, 1, 1); val last = LocalDate(year, 12, 31)
        when (mode) {
            YearMark.HOLIDAYS -> generateSequence(first) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it <= last }
                .filter { s.isHoliday(it) }.toSet()
            YearMark.CYCLE -> cycle?.periods(first, last).orEmpty().flatMap { r ->
                generateSequence(r.start) { it.plus(kotlinx.datetime.DatePeriod(days = 1)) }.takeWhile { it <= r.end }.toList()
            }.toSet()
            YearMark.EVENTS -> events.flatMap { it.occurrences(first, last) }.toSet()
        }
    }
    val (shade, onShade) = when (mode) {
        YearMark.HOLIDAYS -> HolidayGreen to Color.White
        YearMark.CYCLE -> (if (Sanatan.dark) Color(0xFF4B3A8A) else Color(0xFFD9C8F2)) to Sanatan.Text
        YearMark.EVENTS -> Highlight.EVENTS.color to Color.White
    }
    Column(Modifier.fillMaxWidth()) {
        // "< 2027 >" on the left, the highlight choice on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onShift(-1) }) { Icon(Icons.Outlined.ChevronLeft, f.str.previousYear, tint = Sanatan.Blue700) }
            Text(f.num(year), style = MaterialTheme.typography.titleLarge, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClose).padding(horizontal = 4.dp, vertical = 6.dp))
            IconButton(onClick = { onShift(1) }) { Icon(Icons.Outlined.ChevronRight, f.str.nextYear, tint = Sanatan.Blue700) }
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(end = 4.dp)) {
                val pill = RoundedCornerShape(16.dp)
                Row(
                    Modifier.clip(pill).glass(pill).border(1.dp, Sanatan.Blue400, pill).clickable { menu = true }
                        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(shade))
                    Spacer(Modifier.width(6.dp))
                    Text(label(mode), style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700, maxLines = 1)
                    Icon(Icons.Outlined.ExpandMore, null, tint = Sanatan.Blue600, modifier = Modifier.size(18.dp))
                }
                androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    for (m in choices) androidx.compose.material3.DropdownMenuItem(
                        text = { Text(label(m), fontWeight = if (m == mode) FontWeight.Bold else FontWeight.Normal) },
                        trailingIcon = if (m == mode) ({ Icon(Icons.Outlined.Check, null, tint = Sanatan.Blue600) }) else null,
                        onClick = { saved = m; prefs.edit().putString("year_mark", m.name).apply(); menu = false },
                    )
                }
            }
        }
        Text(
            when {
                mode == YearMark.HOLIDAYS -> f.str.yearLegendHolidays(s.saturdayHoliday, official, f.num(year))
                mode == YearMark.CYCLE -> f.str.yearLegendCycle
                marked.isEmpty() -> f.str.yearLegendNoEvents
                else -> f.str.yearLegendEvents
            },
            style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp),
        )
        Spacer(Modifier.height(6.dp))
        for (rowMonths in (1..12).chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (m in rowMonths) {
                    val current = year * 100 + m == currentYm
                    val box = RoundedCornerShape(18.dp)
                    // Each month is its own glass box, so the current one can shrink into its place as one piece.
                    Column(
                        Modifier.weight(1f).riseIn(m - 1).clip(box).glass(box)
                            .then(if (current) Modifier.border(1.5.dp, Sanatan.Blue400, box) else Modifier)
                            .clickable { onPick(m) }.padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(f.str.monthsGregorian[m - 1], style = MaterialTheme.typography.titleSmall,
                            color = if (current) Sanatan.Blue700 else Sanatan.Text, modifier = Modifier.padding(start = 2.dp, bottom = 4.dp), maxLines = 1)
                        MiniMonth(year, m, marked, today, emptyList(), 9, 1.15f, shade, onShade) { onPick(m) }
                    }
                }
            }
        }
        Text(f.str.yearTapHint, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp))
    }
}

private class BarTag(val text: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val strong: Boolean, val onClick: (() -> Unit)?)

/** Shows at most [max] tags on the blue bar; the rest fold into a "+N" tag that runs [onMore]. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CappedTags(items: List<BarTag>, modifier: Modifier = Modifier, max: Int = 1, onMore: () -> Unit) {
    val f = LocalFormat.current
    val extra = items.size - max
    val shown = if (extra > 0) items.take(max) else items
    // Always one line: the tag's text is cut with "..." when needed, and "+N" keeps its place beside it.
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in shown) HeroTag(i.text, i.icon, strong = i.strong, onClick = i.onClick, modifier = Modifier.weight(1f, fill = false))
        if (extra > 0) HeroTag("+" + f.num(extra), strong = false, onClick = onMore)
    }
}

@Composable
private fun MiniMonth(year: Int, month: Int, marked: Set<LocalDate>, today: LocalDate, spans: List<org.sanatan.app.data.HinduSpan>, fontSp: Int = 9, ratio: Float = 1f, markBg: Color = Sanatan.Blue100, markText: Color = Sanatan.Blue900, onPick: (LocalDate) -> Unit) {
    val f = LocalFormat.current
    val first = LocalDate(year, month, 1)
    val lead = first.dayOfWeek.isoDayNumber % 7
    val days = (1..31).mapNotNull { runCatching { LocalDate(year, month, it) }.getOrNull() }
    val slots: List<LocalDate?> = List(lead) { null } + days
    for (row in slots.chunked(7)) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val d = row.getOrNull(i)
                Box(Modifier.weight(1f).aspectRatio(ratio), contentAlignment = Alignment.Center) {
                    if (d != null) {
                        val sp = spans.firstOrNull { d >= it.start && d <= it.end }
                        if (sp != null) {
                            // paksha band: a thin strip along the bottom of the cell, joined across days
                            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)
                                .background(if (sp.paksha == Paksha.SHUKLA) Sanatan.Blue500 else Sanatan.BorderStrong))
                        }
                        val isMarked = d in marked
                        Box(
                            // Sized from the cell's height (the shorter side) so circles on neighbouring days and weeks never touch.
                            Modifier.heightIn(max = 22.dp).fillMaxHeight(0.86f).aspectRatio(1f, matchHeightConstraintsFirst = true).clip(RoundedCornerShape(50))
                                .then(if (isMarked) Modifier.background(markBg) else Modifier)
                                .then(if (d == today) Modifier.background(Sanatan.Blue600) else Modifier)
                                .clickable { onPick(d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(f.num(d.day), fontSize = fontSp.sp, style = MaterialTheme.typography.labelSmall,
                                color = if (d == today) Color.White else if (isMarked) markText else Sanatan.Text)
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
