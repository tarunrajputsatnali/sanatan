package org.sanatan.app.ui.screens

import org.sanatan.app.ui.riseIn
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ColumnScope
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import org.sanatan.app.ui.components.DetailIcons
import org.sanatan.app.ui.components.DetailRow
import org.sanatan.app.ui.components.ExpandableCard
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.IconTint
import org.sanatan.app.ui.components.MoonPhase
import org.sanatan.app.ui.components.SkyEvent
import org.sanatan.app.ui.components.SkyEventIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.components.Dot
import org.sanatan.app.ui.components.HeroCard
import org.sanatan.app.ui.components.InfoRow
import org.sanatan.app.ui.components.Loading
import org.sanatan.app.ui.components.SkeletonBar
import org.sanatan.app.ui.components.SkeletonCards
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.Span
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass
import kotlin.time.Clock

class DayData(val day: DayPanchang, val observances: List<Observance>, val upcoming: List<Observance>, val festivalsLoading: Boolean = false)

@Composable
fun rememberDayData(date: LocalDate, withUpcoming: Boolean): DayData? {
    val a = app()
    val place = LocalSettings.current.place
    val data by produceState<DayData?>(null, place, date) {
        value = null
        val d = a.panchang.day(place, date)
        // Show the day's Panchang at once; festivals need the whole year worked out first.
        value = DayData(d, emptyList(), emptyList(), festivalsLoading = true)
        val o = a.panchang.allOn(place, date)
        val up = if (withUpcoming) a.panchang.upcomingAll(place, date, 12).filter { it.date > date && it.category.name != "PERIOD" && it.recurring?.name != "PANCHAK" }.take(5) else emptyList()
        value = DayData(d, o, up)
    }
    return data
}

fun Observance.title(lang: Lang) = if (lang == Lang.HI) nameHi else nameEn

@Composable
fun DayBody(nav: NavController, date: LocalDate, isToday: Boolean, header: @Composable () -> Unit) {
    val f = LocalFormat.current
    val str = f.str
    val data = rememberDayData(date, withUpcoming = isToday)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
    ) {
        header()
        // Placeholders cross-fade into the day's details; sections that fill in later grow into place.
        val reduced = org.sanatan.app.ui.LocalReducedMotion.current
        androidx.compose.animation.Crossfade(targetState = data != null, animationSpec = org.sanatan.app.ui.Motion.medium(reduced), label = "day") { ready ->
            val loaded = data
            if (!ready || loaded == null) Column {
                Spacer(Modifier.height(12.dp))
                HeroCard {
                    Text(f.longDate(date), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    SkeletonBar(0.6f, 16.dp, Color.White.copy(alpha = 0.25f))
                    SkeletonBar(0.45f, 12.dp, Color.White.copy(alpha = 0.18f))
                }
                SkeletonCards(3, 2)
            } else Column(Modifier.animateContentSize(org.sanatan.app.ui.Motion.medium(reduced)).riseIn(0)) {
                DayDetails(nav, date, isToday, loaded)
            }
        }
    }
}

@Composable
private fun ColumnScope.DayDetails(nav: NavController, date: LocalDate, isToday: Boolean, data: DayData) {
    val f = LocalFormat.current
    val str = f.str
    val p = data.day
    Spacer(Modifier.height(12.dp))
    HeroCard {
        DateHeadline(date, isToday, p.tithis.first().value.number, data.observances)
        HeroTags(p, data.observances, org.sanatan.core.festival.GazettedHolidays.on(date))
        Text("${f.samvat(p)} · ${str.shakaSamvat} ${f.num(p.shakaSamvat)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.OnHeroSoft)
    }

    SunMoonCard(p, f)

    val myEvents by app().events.events.collectAsStateWithLifecycle(initialValue = emptyList())
    val onDay = myEvents.filter { it.occursOn(date) }
    if (onDay.isNotEmpty()) {
        SectionTitle(str.myEvents)
        PersonalEventList(nav, onDay)
    }

    if (data.observances.isNotEmpty()) {
        SectionTitle(if (isToday) str.todaysFestivals else str.festivals)
        ObservanceList(nav, data.observances)
    }

    SectionTitle(str.panchang)
    ExpandableCard(
        title = f.hinduMonth(p),
        icon = DetailIcons.month,
        subtitle = "${Names.vara(p.vara, f.lang)} · ${f.samvat(p)}",
        moreLabel = str.moreDetails,
        lessLabel = str.showLess,
        preview = {
            LimbRow(DetailIcons.tithi, str.tithi, p.tithis, date, f, IconTint.Moon, IconTint.MoonBg) { "${Names.paksha(it.paksha, f.lang)} ${Names.tithi(it, f.lang)}" }
            LimbRow(DetailIcons.nakshatra, str.nakshatra, p.nakshatras, date, f) { Names.nakshatra(it, f.lang) }
        },
    ) {
        LimbRow(DetailIcons.yoga, str.yoga, p.yogas, date, f) { Names.yoga(it, f.lang) }
        LimbRow(DetailIcons.karana, str.karana, p.karanas, date, f) { Names.karana(it, f.lang) }
        DetailRow(DetailIcons.vara, str.vara, Names.vara(p.vara, f.lang))
        DetailRow(DetailIcons.month, str.month, f.hinduMonth(p), if (p.month.adhik) str.adhikMaas else null)
        DetailRow(DetailIcons.paksha, str.paksha, Names.paksha(p.paksha, f.lang))
        DetailRow(DetailIcons.sunSign, str.sunSign, Names.rashi(p.sunSign, f.lang), tint = IconTint.Sun, bg = IconTint.SunBg)
        DetailRow(DetailIcons.moonSign, str.moonSign, Names.rashi(p.moonSign, f.lang), tint = IconTint.Moon, bg = IconTint.MoonBg)
    }

    // Today gets the live "now" muhurat card; any other day gets that day's summary.
    if (isToday) NowCard(nav, p) else {
        SectionTitle(str.muhurat)
        SCard(onClick = { nav.go(Routes.muhurat(date)) }) {
            MuhuratSummary(p, f)
        }
    }

    if (data.upcoming.isNotEmpty()) {
        SectionTitle(str.comingUp)
        ObservanceList(nav, data.upcoming, showDate = true)
    }
}

@Composable
private fun <T> LimbRow(
    icon: ImageVector, label: String, spans: List<Span<T>>, day: LocalDate, f: Format,
    tint: Color = IconTint.Blue, bg: Color = IconTint.BlueBg, name: (T) -> String,
) {
    val first = spans.first()
    val rest = spans.drop(1)
    val endS = f.timeOn(first.end, day)
    val value = name(first.value)
    val until = if (f.lang == Lang.HI) "$endS ${f.str.upto}" else "${f.str.upto} $endS"
    val sub = if (rest.isEmpty()) until else "$until · ${f.str.then} " + rest.joinToString(", ") { name(it.value) }
    DetailRow(icon, label, value, sub, tint, bg)
}

/** Sunrise, sunset, moonrise and moonset in one slim bar: icon and time only. */
@Composable
private fun SunMoonCard(p: DayPanchang, f: Format) {
    Spacer(Modifier.height(10.dp))
    // One slim bar of four when there is room; two rows of two on narrow screens or with larger text.
    val compact = LocalDensity.current.fontScale > 1.1f || LocalConfiguration.current.screenWidthDp < 360
    val shape = RoundedCornerShape(16.dp)
    val card = Modifier.fillMaxWidth().clip(shape).glass(shape).padding(horizontal = 6.dp, vertical = 10.dp)
    val sunrise = p.sunrise?.let { f.timeShort(it) }; val sunset = p.sunset?.let { f.timeShort(it) }
    val moonrise = p.moonrise?.let { f.timeShort(it) }; val moonset = p.moonset?.let { f.timeShort(it) }
    if (compact) {
        Column(card, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkyItem(SkyEvent.SUNRISE, f.str.sunrise, sunrise, IconTint.Sun, Modifier.weight(1f))
                BarDivider()
                SkyItem(SkyEvent.SUNSET, f.str.sunset, sunset, IconTint.Sun, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkyItem(SkyEvent.MOONRISE, f.str.moonrise, moonrise, IconTint.Moon, Modifier.weight(1f))
                BarDivider()
                SkyItem(SkyEvent.MOONSET, f.str.moonset, moonset, IconTint.Moon, Modifier.weight(1f))
            }
        }
    } else Row(card, verticalAlignment = Alignment.CenterVertically) {
        SkyItem(SkyEvent.SUNRISE, f.str.sunrise, sunrise, IconTint.Sun, Modifier.weight(1f))
        BarDivider()
        SkyItem(SkyEvent.SUNSET, f.str.sunset, sunset, IconTint.Sun, Modifier.weight(1f))
        BarDivider()
        SkyItem(SkyEvent.MOONRISE, f.str.moonrise, moonrise, IconTint.Moon, Modifier.weight(1f))
        BarDivider()
        SkyItem(SkyEvent.MOONSET, f.str.moonset, moonset, IconTint.Moon, Modifier.weight(1f))
    }
}

@Composable
private fun BarDivider() { Box(Modifier.width(1.dp).height(22.dp).background(Sanatan.Border)) }

@Composable
private fun SkyItem(event: SkyEvent, label: String, time: Pair<String, String>?, tint: Color, modifier: Modifier) {
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "$label ${time?.first ?: ""} ${time?.second ?: ""}" },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        SkyEventIcon(event, tint, Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text(time?.first ?: "—", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        if (!time?.second.isNullOrEmpty()) {
            Spacer(Modifier.width(2.dp))
            Text(time!!.second, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = Sanatan.Muted, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun MuhuratSummary(p: DayPanchang, f: Format) {
    val keys = listOf("RAHU_KAAL", "ABHIJIT", "BRAHMA_MUHURTA")
    for (m in p.muhurats.filter { it.kind.name in keys }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (m.kind.auspicious) IconBadge(DetailIcons.muhurat(m.kind), IconTint.Good, IconTint.GoodBg, 28.dp)
            else IconBadge(DetailIcons.muhurat(m.kind), IconTint.Bad, IconTint.BadBg, 28.dp)
            Spacer(Modifier.width(10.dp))
            Text(Names.muhurat(m.kind, f.lang), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(f.range(m.start, m.end), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(f.str.allMuhurats, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Sanatan.Blue700)
    }
}

@Composable
private fun NowCard(nav: NavController, p: DayPanchang) {
    val f = LocalFormat.current
    val now = org.sanatan.app.ui.rememberNow()
    val current = p.muhurats.filter { it.start <= now && now < it.end }
    val next = p.muhurats.filter { it.start > now }.minByOrNull { it.start }
    SectionTitle(f.str.muhurat)
    val title = current.firstOrNull()?.let { "${f.str.now}: ${Names.muhurat(it.kind, f.lang)}" }
        ?: (if (f.lang == Lang.HI) "इस समय कोई विशेष काल नहीं" else "No special period right now")
    val subtitle = next?.let { "${f.str.next}: ${Names.muhurat(it.kind, f.lang)} ${f.range(it.start, it.end)}" }
    ExpandableCard(title = title, icon = Icons.Outlined.Schedule, subtitle = subtitle, moreLabel = f.str.keyMuhurats, lessLabel = f.str.showLess) {
        for (m in current.drop(1)) {
            Text("${Names.muhurat(m.kind, f.lang)} · ${f.range(m.start, m.end)}", style = MaterialTheme.typography.bodySmall,
                color = if (m.kind.auspicious) Sanatan.Good else Sanatan.Sunday)
        }
        Column(Modifier.fillMaxWidth().clickableRow { nav.go(Routes.muhurat(p.date)) }) { MuhuratSummary(p, f) }
    }
}

@Composable
fun ObservanceList(nav: NavController, list: List<Observance>, showDate: Boolean = false) {
    val f = LocalFormat.current
    SCard(padding = 0.dp) {
        list.forEachIndexed { i, o ->
            if (i > 0) Divider()
            Row(
                Modifier.fillMaxWidth().clickableRow { nav.go(Routes.festival(o.key)) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(if (o.minor) Modifier.alpha(0.55f) else Modifier) { IconBadge(DetailIcons.category(o.category.name), size = 32.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (o.minor) Text(o.title(f.lang), style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
                    else Text(o.title(f.lang), style = MaterialTheme.typography.titleSmall)
                    if (showDate) Text(f.longDate(o.date), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    else o.endDate?.let { Text("${f.shortDate(o.date)} – ${f.shortDate(it)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted) }
                    if (!showDate) observanceWindow(o, f)?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Schedule, null, tint = Sanatan.Blue600, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue700)
                        }
                    }
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Sanatan.Muted)
            }
        }
    }
}

/** The time window that matters for an observance: tithi span, or the Ekadashi parana. */
fun observanceWindow(o: Observance, f: Format): String? {
    val hi = f.lang == Lang.HI
    if (o.recurring?.name == "SANKRANTI" || o.category.name == "SANKRANTI") return o.start?.let { (if (hi) "संक्रांति " else "Sankranti at ") + f.timeOn(it, o.date) }
    val s = o.start ?: return null
    val e = o.end ?: return null
    val tithi = if (hi) "तिथि ${f.timeOn(s, o.date)} – ${f.timeOn(e, o.date)}" else "Tithi ${f.timeOn(s, o.date)} – ${f.timeOn(e, o.date)}"
    val ps = o.paranaStart; val pe = o.paranaEnd
    return if (ps != null && pe != null) tithi + (if (hi) " · पारण ${f.weekday(ps)} ${f.range(ps, pe)}" else " · Parana ${f.weekday(ps)} ${f.range(ps, pe)}") else tithi
}

fun Modifier.clickableRow(onClick: () -> Unit): Modifier = this.then(Modifier.clickable(onClick = onClick))

/**
 * Top of a day's blue card: the date large, weekday and month beside it, and on the right the Moon of the day
 * (or the festival's art). Shared by the Calendar panel and the day screen.
 */
@Composable
fun DateHeadline(date: LocalDate, isToday: Boolean, tithi: Int?, observances: List<Observance>, trailing: (@Composable () -> Unit)? = null, flagOnly: Boolean = false, todayTag: Boolean = true) {
    val f = LocalFormat.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(f.num(date.day), color = Color.White, fontSize = 46.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(12.dp))
        // Month and year strong, weekday light; the Today tag sits beside the weekday so the date
        // keeps the same height and alignment as on any other day.
        Column(Modifier.weight(1f)) {
            Text("${f.str.monthsGregorian[date.month.number - 1]} ${f.num(date.year)}", style = MaterialTheme.typography.titleMedium,
                color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(f.weekday(date), style = MaterialTheme.typography.bodyMedium, color = Sanatan.OnHeroSoft,
                    fontWeight = FontWeight.Normal, maxLines = 1)
                if (isToday && todayTag) HeroTag(f.str.today, strong = true, compact = true)
            }
        }
        val motif = org.sanatan.app.ui.components.FestivalArt.forDay(observances.filter { !it.minor })
        // With very large text the month name needs the room more than the picture does.
        if (trailing != null) trailing()
        else if (androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.15f) {
            // flagOnly (Calendar tab): no Moon, and a fixed emblem only for national days.
            if (flagOnly) { if (motif == org.sanatan.app.ui.components.Motif.FLAG) org.sanatan.app.ui.components.FestivalMotif(motif, 60.dp) }
            else if (motif != null) org.sanatan.app.ui.components.FestivalMotif(motif, 60.dp, animated = true)
            else if (tithi != null) MoonPhase(tithi, 60.dp)
        }
    }
}

/** A small rounded tag on the blue card, for one piece of text (tithi, month, festival). */
@Composable
fun HeroTag(text: String, icon: ImageVector? = null, strong: Boolean = false, compact: Boolean = false, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = if (strong) 0.95f else 0.16f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 1.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val c = if (strong) Color(0xFF1D4ED8) else Color.White
        if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(5.dp)) }
        Text(text, style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium, color = c,
            fontWeight = FontWeight.Medium, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Sunrise and sunset on the blue card: icon and time only, side by side. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun HeroSunTimes(p: DayPanchang) {
    val f = LocalFormat.current
    androidx.compose.foundation.layout.FlowRow(verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        p.sunrise?.let {
            SkyEventIcon(SkyEvent.SUNRISE, Color(0xFFFCD34D), Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(f.time(it), style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1)
            Spacer(Modifier.width(18.dp))
        }
        p.sunset?.let {
            SkyEventIcon(SkyEvent.SUNSET, Color(0xFFFDBA74), Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(f.time(it), style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1)
        }
    }
}

/** The day's tithi and Hindu month, then its festivals, as tags. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HeroTags(p: DayPanchang, observances: List<Observance>, holidays: List<org.sanatan.core.festival.GazettedHolidays.Holiday> = emptyList()) {
    val f = LocalFormat.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HeroTag("${Names.paksha(p.paksha, f.lang)} ${Names.tithi(p.tithis.first().value, f.lang)}", DetailIcons.tithi)
        HeroTag(f.hinduMonth(p), DetailIcons.month)
        for (h in holidays) HeroTag(f.str.govtHoliday + ": " + (if (f.lang == org.sanatan.core.i18n.Lang.HI) h.nameHi else h.nameEn) +
            (if (h.moonSighting) " (" + f.str.moonSighting + ")" else ""), DetailIcons.category("GREGORIAN"), strong = true)
        for (o in observances.filter { it.recurring?.name != "PANCHAK" && !it.minor }) HeroTag(o.title(f.lang), DetailIcons.category(o.category.name), strong = true)
    }
}
