package org.sanatan.app.ui.screens

import org.sanatan.app.ui.theme.softTopEdge
import org.sanatan.app.ui.Motion
import kotlinx.datetime.plus
import kotlinx.datetime.minus
import kotlinx.datetime.DatePeriod
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.share.ShareCards
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.DetailIcons
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.IconTint
import org.sanatan.app.ui.components.SkyEvent
import org.sanatan.app.ui.components.SkyEventIcon
import org.sanatan.app.ui.components.LotusMark
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import kotlin.time.Clock

@Composable
fun todayIn(zone: String): LocalDate = org.sanatan.app.ui.todayIn(zone)

@Composable
fun ShareDayButton(date: LocalDate) {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    // One share sheet per tap: further taps are ignored while the card is being drawn.
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    IconButton(onClick = {
        if (busy) return@IconButton
        busy = true
        scope.launch {
            try {
                val d = a.panchang.day(s.place, date)
                val o = a.panchang.allOn(s.place, date)
                ShareCards.shareDay(ctx, s, d, o)
            } finally { busy = false }
        }
    }) { Icon(Icons.Rounded.Share, contentDescription = LocalFormat.current.str.share, tint = Sanatan.Blue700) }
}

@Composable
fun CityChip(onClick: () -> Unit) {
    val s = LocalSettings.current
    val name = if (s.lang == Lang.HI) s.place.nameHi ?: s.place.name else s.place.name
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.heightIn(min = 36.dp).widthIn(max = 140.dp).clip(shape).border(1.dp, Sanatan.BorderStrong, shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.LocationOn, null, tint = Sanatan.Blue700, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun DayScreen(nav: NavController, date: LocalDate) {
    val f = LocalFormat.current
    val today = todayIn(LocalSettings.current.place.timeZone)
    // The arrows and "Go to today" move the day on this same screen.
    var shown by rememberSaveable(date.toString()) { mutableStateOf(date.toString()) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var direction by remember { mutableIntStateOf(1) }
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    val day = LocalDate.parse(shown)
    fun show(d: LocalDate) {
        direction = if (d > day) 1 else -1
        expanded = false
        shown = d.toString()
    }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column {
            TopBar(f.longDate(day), onBack = { nav.back() }) { ShareDayButton(day) }
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    if (reduced) (EnterTransition.None togetherWith ExitTransition.None)
                    else {
                        val d = direction
                        (slideInHorizontally(tween(Motion.MEDIUM, easing = Motion.Decelerate)) { w -> d * w / 4 } + fadeIn(tween(Motion.MEDIUM)))
                            .togetherWith(slideOutHorizontally(tween(Motion.MEDIUM)) { w -> -d * w / 4 } + fadeOut(tween(Motion.FAST)))
                    }
                },
                label = "dayMove",
            ) { key ->
                val d = LocalDate.parse(key)
                DayBody(nav, d, isToday = d == today) { data ->
                    DayBar(nav, d, today, data, expanded = expanded, onToday = { show(today) }, onMore = { expanded = !expanded }) {
                        BarArrow(Icons.Rounded.ChevronLeft, f.str.previousDayLabel) { show(d.minus(DatePeriod(days = 1))) }
                        BarArrow(Icons.Rounded.ChevronRight, f.str.nextDayLabel) { show(d.plus(DatePeriod(days = 1))) }
                    }
                }
            }
        }
    }
}

@Composable
fun MuhuratScreen(nav: NavController, date: LocalDate) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val day by produceState<org.sanatan.core.panchang.DayPanchang?>(null, s.place, date) { value = a.panchang.day(s.place, date) }
    val now = org.sanatan.app.ui.rememberNow()
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("${f.str.muhurat} · ${f.shortDate(date)}", onBack = { nav.back() })
            val p = day
            if (p == null) { Box(Modifier.padding(horizontal = 16.dp)) { org.sanatan.app.ui.components.SkeletonCards(5, 2) }; return@Column }
            Column(Modifier.softTopEdge().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = org.sanatan.app.ui.LocalBarSpace.current), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    p.sunrise?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SkyEventIcon(SkyEvent.SUNRISE, IconTint.Sun, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text("${f.str.sunrise} ${f.time(it)}", style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
                        }
                    }
                    p.sunset?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SkyEventIcon(SkyEvent.SUNSET, IconTint.Sun, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text("${f.str.sunset} ${f.time(it)}", style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
                        }
                    }
                }
                for (m in p.muhurats) {
                    val isNow = m.start <= now && now < m.end
                    val color = if (m.kind.auspicious) Sanatan.Good else Sanatan.Sunday
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(if (isNow) Sanatan.Blue50 else Sanatan.Card)
                            .border(if (isNow) 2.dp else 1.dp, if (isNow) Sanatan.Blue600 else Sanatan.Border, shape).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(DetailIcons.muhurat(m.kind), color, if (m.kind.auspicious) IconTint.GoodBg else IconTint.BadBg, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(Names.muhurat(m.kind, f.lang), style = MaterialTheme.typography.titleSmall)
                            Text(if (m.kind.auspicious) f.str.auspicious else f.str.inauspicious, style = MaterialTheme.typography.bodySmall, color = color)
                            m.note?.let { Text(if (f.lang == Lang.HI) "बुधवार को नहीं माना जाता" else it, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted) }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(f.range(m.start, m.end), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            if (isNow) Text(f.str.now, style = MaterialTheme.typography.labelMedium, color = Sanatan.Blue700)
                        }
                    }
                }
            }
        }
    }
}
