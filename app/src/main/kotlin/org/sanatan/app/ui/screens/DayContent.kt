package org.sanatan.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.navigation.NavController
import kotlinx.datetime.LocalDate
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
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.Span
import org.sanatan.app.ui.theme.Sanatan
import kotlin.time.Clock

class DayData(val day: DayPanchang, val observances: List<Observance>, val upcoming: List<Observance>)

@Composable
fun rememberDayData(date: LocalDate, withUpcoming: Boolean): DayData? {
    val a = app()
    val place = LocalSettings.current.place
    val data by produceState<DayData?>(null, place, date) {
        value = null
        val d = a.panchang.day(place, date)
        val o = a.panchang.observancesOn(place, date)
        val up = if (withUpcoming) a.panchang.upcoming(place, date, 12).filter { it.date > date && it.category.name != "PERIOD" && it.recurring?.name != "PANCHAK" }.take(5) else emptyList()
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
        if (data == null) { Loading(str.loading); return@Column }
        val p = data.day
        Spacer(Modifier.height(12.dp))
        HeroCard {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(f.longDate(date), style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
            }
            Text("${f.hinduMonth(p)} · ${f.tithiLine(p)}", style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.Medium)
            Text("${f.samvat(p)} · ${str.shakaSamvat} ${f.num(p.shakaSamvat)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue100)
            for (o in data.observances.filter { it.recurring?.name != "PANCHAK" }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(Color(0xFFE0ECFF)); Spacer(Modifier.width(8.dp))
                    Text(o.title(f.lang), style = MaterialTheme.typography.titleSmall, color = Color(0xFFE0ECFF))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                p.sunrise?.let { Text("${str.sunrise} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
                p.sunset?.let { Text("${str.sunset} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                p.moonrise?.let { Text("${str.moonrise} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
                p.moonset?.let { Text("${str.moonset} ${f.time(it)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBE6FF)) }
            }
        }

        if (data.observances.isNotEmpty()) {
            SectionTitle(if (isToday) str.todaysFestivals else str.festivals)
            ObservanceList(nav, data.observances)
        }

        if (isToday) NowCard(nav, p)

        SectionTitle(str.panchang)
        SCard {
            LimbRow(str.tithi, p.tithis, date, f) { "${Names.paksha(it.paksha, f.lang)} ${Names.tithi(it, f.lang)}" }
            Divider()
            LimbRow(str.nakshatra, p.nakshatras, date, f) { Names.nakshatra(it, f.lang) }
            Divider()
            LimbRow(str.yoga, p.yogas, date, f) { Names.yoga(it, f.lang) }
            Divider()
            LimbRow(str.karana, p.karanas, date, f) { Names.karana(it, f.lang) }
            Divider()
            InfoRow(str.vara, Names.vara(p.vara, f.lang))
            Divider()
            InfoRow(str.month, f.hinduMonth(p), if (p.month.adhik) str.adhikMaas else null)
            Divider()
            InfoRow(str.paksha, Names.paksha(p.paksha, f.lang))
            Divider()
            InfoRow(str.sunSign, Names.rashi(p.sunSign, f.lang))
            Divider()
            InfoRow(str.moonSign, Names.rashi(p.moonSign, f.lang))
        }

        if (!isToday) {
            SectionTitle(str.muhurat)
            SCard(onClick = { nav.navigate(Routes.muhurat(date)) }) {
                MuhuratSummary(p, f)
            }
        }

        if (data.upcoming.isNotEmpty()) {
            SectionTitle(str.comingUp)
            ObservanceList(nav, data.upcoming, showDate = true)
        }
    }
}

@Composable
private fun <T> LimbRow(label: String, spans: List<Span<T>>, day: LocalDate, f: Format, name: (T) -> String) {
    val first = spans.first()
    val rest = spans.drop(1)
    val endS = f.timeOn(first.end, day)
    val value = if (f.lang == Lang.HI) "${name(first.value)} $endS ${f.str.upto}" else "${name(first.value)} ${f.str.upto} $endS"
    val sub = if (rest.isEmpty()) null else "${f.str.then} " + rest.joinToString(", ") { name(it.value) }
    InfoRow(label, value, sub)
}

@Composable
fun MuhuratSummary(p: DayPanchang, f: Format) {
    val keys = listOf("RAHU_KAAL", "ABHIJIT", "BRAHMA_MUHURTA")
    for (m in p.muhurats.filter { it.kind.name in keys }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(if (m.kind.auspicious) Sanatan.Good else Sanatan.Sunday)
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
    val now = Clock.System.now()
    val current = p.muhurats.filter { it.start <= now && now < it.end }
    val next = p.muhurats.filter { it.start > now }.minByOrNull { it.start }
    SectionTitle(f.str.muhurat)
    SCard(onClick = { nav.navigate(Routes.muhurat(p.date)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, null, tint = Sanatan.Blue600, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(f.str.now, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
        }
        Spacer(Modifier.height(6.dp))
        if (current.isEmpty()) {
            Text(if (f.lang == Lang.HI) "इस समय कोई विशेष काल नहीं" else "No special period right now", style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
        }
        for (m in current) {
            Text("${Names.muhurat(m.kind, f.lang)} · ${f.range(m.start, m.end)}", style = MaterialTheme.typography.titleSmall,
                color = if (m.kind.auspicious) Sanatan.Good else Sanatan.Sunday)
        }
        if (next != null) {
            Text("${f.str.next}: ${Names.muhurat(next.kind, f.lang)} ${f.range(next.start, next.end)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Divider()
        Spacer(Modifier.height(6.dp))
        MuhuratSummary(p, f)
    }
}

@Composable
fun ObservanceList(nav: NavController, list: List<Observance>, showDate: Boolean = false) {
    val f = LocalFormat.current
    SCard(padding = 0.dp) {
        list.forEachIndexed { i, o ->
            if (i > 0) Divider()
            Row(
                Modifier.fillMaxWidth().clickableRow { nav.navigate(Routes.festival(o.key)) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Dot(if (o.category.name == "VRAT") Sanatan.Blue400 else Sanatan.Blue600, 8.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(o.title(f.lang), style = MaterialTheme.typography.titleSmall)
                    if (showDate) Text(f.longDate(o.date), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    else o.endDate?.let { Text("${f.shortDate(o.date)} – ${f.shortDate(it)}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted) }
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Sanatan.Muted)
            }
        }
    }
}

fun Modifier.clickableRow(onClick: () -> Unit): Modifier = this.then(Modifier.clickable(onClick = onClick))
