package org.sanatan.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.ReportGmailerrorred
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.panchang.MuhuratKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Accent colours for icon badges. Blue stays the brand; sun and moon get their own warm and cool tints. */
object IconTint {
    val Sun = Color(0xFFF59E0B); val SunBg = Sun.copy(alpha = 0.15f)
    val Moon = Color(0xFF6366F1); val MoonBg = Moon.copy(alpha = 0.15f)
    val Blue get() = Sanatan.Blue600; val BlueBg get() = Sanatan.Blue600.copy(alpha = 0.15f)
    val Good get() = Sanatan.Good; val GoodBg get() = Sanatan.Good.copy(alpha = 0.15f)
    val Bad get() = Sanatan.Sunday; val BadBg get() = Sanatan.Sunday.copy(alpha = 0.15f)
}

/** Panchang detail icons. */
object DetailIcons {
    val tithi: ImageVector = Icons.Rounded.Bedtime
    val nakshatra: ImageVector = Icons.Rounded.AutoAwesome
    val yoga: ImageVector = Icons.Rounded.AllInclusive
    val karana: ImageVector = Icons.Rounded.HourglassTop
    val vara: ImageVector = Icons.Rounded.Today
    val month: ImageVector = Icons.Rounded.CalendarMonth
    val paksha: ImageVector = Icons.Rounded.Contrast
    val sunSign: ImageVector = Icons.Rounded.WbSunny
    val moonSign: ImageVector = Icons.Rounded.NightsStay

    fun muhurat(k: MuhuratKind): ImageVector = when (k) {
        MuhuratKind.BRAHMA_MUHURTA -> Icons.Rounded.SelfImprovement
        MuhuratKind.ABHIJIT -> Icons.Rounded.Stars
        MuhuratKind.VIJAYA -> Icons.Rounded.EmojiEvents
        MuhuratKind.GODHULI -> Icons.Rounded.WbTwilight
        MuhuratKind.RAHU_KAAL -> Icons.Rounded.DoNotDisturbOn
        MuhuratKind.YAMAGANDA, MuhuratKind.GULIKA -> Icons.Rounded.Warning
        MuhuratKind.DUR_MUHURTA, MuhuratKind.VARJYAM -> Icons.Rounded.HourglassBottom
    }

    fun category(name: String): ImageVector = when (name) {
        "VRAT" -> Icons.Rounded.Spa
        "JAYANTI" -> Icons.Rounded.TempleHindu
        "PERIOD" -> Icons.Rounded.DateRange
        "SANKRANTI" -> Icons.Rounded.WbSunny
        "FESTIVAL" -> Icons.Rounded.Celebration
        "GREGORIAN" -> Icons.Rounded.Public
        else -> Icons.Rounded.LocalFlorist
    }
}

/** Each kind of icon has its own colour, so the same thing looks the same on every screen. */
private val iconColours: Map<String, Long> = mapOf(
    "Face" to 0xFFEC4899, "Cake" to 0xFFEC4899, "Celebration" to 0xFFEC4899, "LocalFlorist" to 0xFFEC4899, "WaterDrop" to 0xFFDB2777,
    "Translate" to 0xFF0D9488, "Pin" to 0xFF0D9488, "Public" to 0xFF0D9488, "FlightTakeoff" to 0xFF0D9488,
    "BeachAccess" to 0xFFF97316, "Alarm" to 0xFFF97316, "TempleHindu" to 0xFFF97316,
    "NotificationsActive" to 0xFFF59E0B, "Star" to 0xFFF59E0B, "Stars" to 0xFFF59E0B, "WbSunny" to 0xFFF59E0B, "EmojiEvents" to 0xFFF59E0B,
    "LocationOn" to 0xFFEF4444,
    "GppGood" to 0xFF10B981, "TaskAlt" to 0xFF10B981, "Spa" to 0xFF10B981, "AlarmOn" to 0xFF10B981, "BatteryChargingFull" to 0xFF10B981,
    "CalendarMonth" to 0xFF8B5CF6, "DateRange" to 0xFF8B5CF6, "AutoAwesome" to 0xFF8B5CF6, "LockClock" to 0xFF8B5CF6, "SelfImprovement" to 0xFF8B5CF6,
    "Bedtime" to 0xFF6366F1, "NightsStay" to 0xFF6366F1, "Contrast" to 0xFF6366F1, "Schedule" to 0xFF6366F1,
)

/** A round tinted badge holding an icon. Without a [tint] the icon's own colour is used. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color = Color.Unspecified, bg: Color = Color.Unspecified, size: Dp = 40.dp) {
    val colour = if (tint != Color.Unspecified) tint else iconColours[icon.name.substringAfterLast('.')]?.let { Color(it) } ?: Sanatan.Blue600
    val fill = if (bg != Color.Unspecified) bg else colour.copy(alpha = 0.15f)
    Box(Modifier.size(size).clip(CircleShape).background(fill).border(1.dp, colour.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = colour, modifier = Modifier.size(size * 0.58f))
    }
}

enum class SkyEvent { SUNRISE, SUNSET, MOONRISE, MOONSET }

/** Hand-drawn sunrise / sunset / moonrise / moonset glyph: body on the horizon with an up or down arrow. */
@Composable
fun SkyEventIcon(event: SkyEvent, tint: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val s = size.width / 24f
        val w = 1.8f * s
        val stroke = Stroke(width = w, cap = StrokeCap.Round)
        val up = event == SkyEvent.SUNRISE || event == SkyEvent.MOONRISE
        val sun = event == SkyEvent.SUNRISE || event == SkyEvent.SUNSET
        val horizon = 18.5f * s
        // horizon
        drawLine(tint, Offset(2.5f * s, horizon), Offset(21.5f * s, horizon), w, StrokeCap.Round)
        if (sun) {
            // half sun
            drawArc(tint, 180f, 180f, false, Offset(7f * s, horizon - 5f * s), Size(10f * s, 10f * s), style = stroke)
            for (a in listOf(200.0, 245.0, 295.0, 340.0)) {
                val r = a * PI / 180
                val c = Offset(12f * s, horizon)
                drawLine(tint, c + Offset((7.6 * cos(r)).toFloat() * s, (7.6 * sin(r)).toFloat() * s),
                    c + Offset((9.6 * cos(r)).toFloat() * s, (9.6 * sin(r)).toFloat() * s), w, StrokeCap.Round)
            }
            arrow(tint, up, 12f * s, 2.5f * s, 8.5f * s, s, w)
        } else {
            val a = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(9.5f * s, 11.8f * s), 5.5f * s)) }
            val b = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(12.6f * s, 9.6f * s), 4.6f * s)) }
            drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, a, b), tint)
            arrow(tint, up, 19.5f * s, 6.5f * s, 14f * s, s, w)
        }
    }
}

private fun DrawScope.arrow(c: Color, up: Boolean, x: Float, top: Float, bottom: Float, s: Float, w: Float) {
    drawLine(c, Offset(x, top), Offset(x, bottom), w, StrokeCap.Round)
    if (up) {
        drawLine(c, Offset(x, top), Offset(x - 2.6f * s, top + 2.6f * s), w, StrokeCap.Round)
        drawLine(c, Offset(x, top), Offset(x + 2.6f * s, top + 2.6f * s), w, StrokeCap.Round)
    } else {
        drawLine(c, Offset(x, bottom), Offset(x - 2.6f * s, bottom - 2.6f * s), w, StrokeCap.Round)
        drawLine(c, Offset(x, bottom), Offset(x + 2.6f * s, bottom - 2.6f * s), w, StrokeCap.Round)
    }
}

/**
 * The Moon for a tithi (1..30), drawn for the blue hero cards: the unlit part is a deep navy disc with a faint rim,
 * the lit part a warm moonlight gradient with a few soft craters and a glow that grows towards Purnima.
 * Amavasya (and the thinnest crescents) show the dark disc with a fine rim of earthshine instead of an empty circle.
 * Waxing is lit on the right, as seen from the northern hemisphere.
 */
@Composable
fun MoonPhase(tithi: Int, size: Dp, modifier: Modifier = Modifier) {
    val label = org.sanatan.app.ui.LocalFormat.current.str.let { if (tithi == 30) it.moonNew else if (tithi == 15) it.moonFull else null }
    val time = stickerClock(true)
    val breathe = Modifier.graphicsLayer {
        val k = time?.let { kotlin.math.sin(it.value * 2 * PI).toFloat() } ?: 0f
        scaleX = 1f + 0.05f * k; scaleY = 1f + 0.05f * k
    }
    Canvas(modifier.size(size).then(breathe).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        drawMoon(tithi, time?.let { 1f + 0.6f * kotlin.math.sin(it.value * 2 * PI).toFloat() } ?: 1f)
    }
}

/** Draws the Moon of [tithi] filling this scope ([pulse] 1 = still); also used by the home-screen widget. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMoon(tithi: Int, pulse: Float) {
    run {
        val w = this.size.width
        val c = Offset(w / 2f, w / 2f)
        val r = w / 2f * 0.84f
        val phase = ((tithi - 0.5) / 30.0) // 0 new .. 0.5 full .. 1 new
        val illum = ((1 - cos(2 * PI * phase)) / 2).toFloat() // 0..1
        val waxing = phase < 0.5
        // Glow, stronger as the Moon fills.
        if (illum >= 0.03f) drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF4CC).copy(alpha = (0.45f * illum * pulse + 0.06f * (pulse - 0.4f)).coerceIn(0f, 1f)), Color.Transparent), c, w / 2f), w / 2f, c,
        )
        // Only the lit part is drawn, as the Moon looks in the sky. Tilted: the waxing Moon (evening, western sky)
        // is lit from lower right, the waning Moon (morning, eastern sky) from lower left.
        if (illum < 0.03f) {
            drawCircle(Color(0xFFFFF4CC).copy(alpha = 0.35f), r, c, style = Stroke(width = 1.dp.toPx()))
            return
        }
        // Thinnest crescents are drawn a little fatter so they stay readable at this size.
        val tx = r * (1 - 2 * illum.coerceAtLeast(0.15f))
        val lit = Path().apply {
            val rect = androidx.compose.ui.geometry.Rect(c, r)
            moveTo(c.x, c.y - r)
            if (waxing) arcTo(rect, -90f, 180f, false) else arcTo(rect, -90f, -180f, false)
            val trect = androidx.compose.ui.geometry.Rect(Offset(c.x - kotlin.math.abs(tx), c.y - r), Size(2 * kotlin.math.abs(tx), 2 * r))
            val sweep = if (waxing) (if (tx > 0) -180f else 180f) else (if (tx > 0) 180f else -180f)
            arcTo(trect, 90f, sweep, false)
            close()
        }
        rotate(if (waxing) 30f else -30f, c) {
            val litCentre = Offset(c.x + (if (waxing) r * 0.35f else -r * 0.35f), c.y - r * 0.25f)
            drawPath(lit, Brush.radialGradient(listOf(Color(0xFFFFF0A8), Color(0xFFFFD54A)), litCentre, r * 1.4f))
            clipPath(lit) {
                val crater = Color(0xFFE0A82E).copy(alpha = 0.30f)
                drawCircle(crater, r * 0.16f, Offset(c.x - r * 0.30f, c.y - r * 0.28f))
                drawCircle(crater, r * 0.11f, Offset(c.x + r * 0.34f, c.y + r * 0.18f))
                drawCircle(crater, r * 0.08f, Offset(c.x - r * 0.05f, c.y + r * 0.45f))
                drawCircle(crater, r * 0.07f, Offset(c.x + r * 0.12f, c.y - r * 0.52f))
            }
        }
    }
}

/**
 * A card that shows [header] (and [preview]) and reveals [content] when tapped.
 * Keeps the screen calm: details are one tap away.
 */
@Composable
fun ExpandableCard(
    title: String,
    icon: ImageVector? = null,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    moreLabel: String? = null,
    lessLabel: String? = null,
    preview: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    val angle by animateFloatAsState(if (open) 180f else 0f, org.sanatan.app.ui.Motion.medium(reduced), label = "chevron")
    SCard(padding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) { IconBadge(icon, size = 32.dp); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 1)
            }
            Icon(Icons.Rounded.ExpandMore, contentDescription = if (open) lessLabel else moreLabel, tint = Sanatan.Blue600, modifier = Modifier.rotate(angle))
        }
        if (preview != null) Column(Modifier.padding(horizontal = 16.dp).padding(bottom = if (open) 0.dp else 12.dp)) { preview() }
        AnimatedVisibility(open, enter = expandSection(reduced), exit = collapseSection(reduced)) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) { content() }
        }
        if (moreLabel != null && !open) {
            Divider()
            Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                Text(moreLabel, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
            }
        }
    }
}

/** A detail row: icon badge, small label, value and an optional note. */
@Composable
fun DetailRow(icon: ImageVector, label: String, value: String, sub: String? = null, tint: Color = IconTint.Blue, bg: Color = IconTint.BlueBg) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, bg, 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
    }
}

/** Section opening: height grows with a soft ease while the content fades in (250 ms). */
fun expandSection(reduced: Boolean): androidx.compose.animation.EnterTransition =
    if (reduced) androidx.compose.animation.EnterTransition.None
    else expandVertically(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.MEDIUM, easing = org.sanatan.app.ui.Motion.Standard)) +
        fadeIn(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.MEDIUM, delayMillis = 50))

/** Section closing: a little quicker than opening (200 ms). */
fun collapseSection(reduced: Boolean): androidx.compose.animation.ExitTransition =
    if (reduced) androidx.compose.animation.ExitTransition.None
    else shrinkVertically(androidx.compose.animation.core.tween(200, easing = org.sanatan.app.ui.Motion.Standard)) +
        fadeOut(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.FAST))
