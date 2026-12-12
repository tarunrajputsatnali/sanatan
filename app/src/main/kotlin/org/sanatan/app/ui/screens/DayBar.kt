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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private class BarTag(val text: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val strong: Boolean, val onClick: (() -> Unit)?)

/**
 * The blue bar for one day, the same on the Calendar tab and the day screen: date with the day's Moon or sticker,
 * the top tag with "+N", then "Go to today" (or a "Today" label) on the left and the screen's own [trailing] buttons.
 */
@Composable
internal fun DayBar(
    nav: NavController, date: LocalDate, today: LocalDate, data: DayData?,
    showTags: Boolean = true, expanded: Boolean = false, onToday: () -> Unit, onMore: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    val events by a.events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val dayEvents = remember(events, date) { events.filter { it.occursOn(date) } }
    val cycleState by a.cycle.settings.collectAsStateWithLifecycle(initialValue = null)
    val cycle = cycleState?.takeIf { s.cycleAllowed }
    val inCycle = remember(cycle, date) { cycle?.periods(date, date)?.firstOrNull() != null }
    // The festival that gives the day its sticker goes first, so tag and sticker agree.
    val motif = org.sanatan.app.ui.components.FestivalArt.forDay(data?.observances.orEmpty().filter { !it.minor })
    val specials = data?.observances.orEmpty().filter { it.recurring?.name != "PANCHAK" && !it.minor }
        .sortedBy { if (motif != null && org.sanatan.app.ui.components.FestivalArt.motif(it) == motif) 0 else 1 }
    HeroCard(ambient = org.sanatan.app.ui.components.ambientFor(motif, data?.day?.tithis?.first()?.value?.number)) {
        DateHeadline(date, date == today, data?.day?.tithis?.first()?.value?.number, data?.observances.orEmpty(), todayTag = false)
        androidx.compose.animation.AnimatedVisibility(
            visible = showTags,
            enter = androidx.compose.animation.expandVertically(Motion.medium(reduced)) + fadeIn(),
            exit = androidx.compose.animation.shrinkVertically(Motion.medium(reduced)) + fadeOut(),
        ) {
            Column(Modifier.padding(top = 10.dp)) {
                if (data == null) org.sanatan.app.ui.components.SkeletonBar(0.5f, 22.dp, Color.White.copy(alpha = 0.25f)) else {
                    val icons = org.sanatan.app.ui.components.DetailIcons
                    val items = buildList {
                        for (h in org.sanatan.core.festival.GazettedHolidays.on(date)) add(BarTag(f.str.govtHoliday + ": " + if (f.lang == org.sanatan.core.i18n.Lang.HI) h.nameHi else h.nameEn, icons.category("GREGORIAN"), true, null))
                        for (h in s.customHolidaysOn(date)) add(BarTag(f.str.myHoliday + ": " + h.name, Icons.Outlined.Event, true) { nav.go(Routes.HOLIDAY_SETTINGS) })
                        for (o in specials) add(BarTag(o.title(f.lang), icons.category(o.category.name), true, null))
                        for (e in dayEvents) add(BarTag(e.name + if (e.allDay) "" else " · " + clock(e.minutes, f), Icons.Outlined.Event, false) { nav.go(Routes.editEvent(e.id)) })
                        add(BarTag("${Names.paksha(data.day.paksha, f.lang)} ${Names.tithi(data.day.tithis.first().value, f.lang)}", icons.tithi, false, null))
                        add(BarTag(f.hinduMonth(data.day), icons.month, false, null))
                        if (inCycle) add(BarTag(f.str.cycleCalendarLine, Icons.Outlined.Female, false, null))
                    }
                    CappedTags(items, expanded = expanded, onMore = onMore)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (date != today) {
                Row(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onToday).padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Today, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(f.str.goToday, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Icon(Icons.Outlined.ChevronRight, null, tint = Color.White, modifier = Modifier.size(16.dp))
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
            trailing()
        }
    }
}

/** One tag and "+N" on a single line; [expanded] shows them all, with "Show less" to fold them again. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CappedTags(items: List<BarTag>, expanded: Boolean, onMore: () -> Unit) {
    val f = LocalFormat.current
    val extra = items.size - 1
    if (expanded && extra > 0) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in items) HeroTag(i.text, i.icon, strong = i.strong, onClick = i.onClick)
            HeroTag(f.str.showLess, strong = false, onClick = onMore)
        }
    } else {
        // Always one line: the tag's text is cut with "..." when needed, and "+N" keeps its place beside it.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in items.take(1)) HeroTag(i.text, i.icon, strong = i.strong, onClick = i.onClick, modifier = Modifier.weight(1f, fill = false))
            if (extra > 0) HeroTag("+" + f.num(extra), strong = false, onClick = onMore)
        }
    }
}

/** A small round arrow on the blue bar, with a full-size touch area. */
@Composable
internal fun BarArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(width = 44.dp, height = 34.dp)) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.95f)), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = Color(0xFF1E3FAE), modifier = Modifier.size(22.dp))
        }
    }
}
