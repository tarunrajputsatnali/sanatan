package org.sanatan.app.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.sanatan.core.festival.Observance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Small festive illustrations, drawn in code (no image assets), shown on the blue hero cards. */
enum class Motif {
    DIYA, COLOURS, FIRE, FLUTE, RAKHI, BOW, KITE, MODAK, DANDIYA, TRISHUL, MOON, SUN, KALASH, LOTUS,
    FLAG, TREE, HEART, FIREWORKS, GLASSES, EGG,
}

object FestivalArt {
    private val byId = mapOf(
        "diwali" to Motif.DIYA, "dhanteras" to Motif.DIYA, "narak_chaturdashi" to Motif.DIYA, "govardhan_puja" to Motif.DIYA,
        "kartik_purnima" to Motif.DIYA, "tulsi_vivah" to Motif.DIYA,
        "holi" to Motif.COLOURS, "holika_dahan" to Motif.FIRE, "lohri" to Motif.FIRE,
        "janmashtami" to Motif.FLUTE, "radha_ashtami" to Motif.FLUTE,
        "raksha_bandhan" to Motif.RAKHI, "bhai_dooj" to Motif.RAKHI,
        "ram_navami" to Motif.BOW, "vijayadashami" to Motif.BOW, "sita_navami" to Motif.BOW, "vivah_panchami" to Motif.BOW,
        "makar_sankranti" to Motif.KITE,
        "ganesh_chaturthi" to Motif.MODAK, "anant_chaturdashi" to Motif.MODAK, "sakat_chauth" to Motif.MODAK,
        "sharad_navratri" to Motif.DANDIYA, "chaitra_navratri" to Motif.DANDIYA, "durga_ashtami" to Motif.DANDIYA,
        "maha_shivaratri" to Motif.TRISHUL,
        "sharad_purnima" to Motif.MOON, "karwa_chauth" to Motif.MOON, "guru_purnima" to Motif.MOON, "buddha_purnima" to Motif.MOON,
        "chhath" to Motif.SUN, "ratha_saptami" to Motif.SUN, "baisakhi" to Motif.SUN,
        "hindu_new_year" to Motif.KALASH, "akshaya_tritiya" to Motif.KALASH, "gangaur" to Motif.KALASH,
        "republic_day" to Motif.FLAG, "independence_day" to Motif.FLAG, "constitution_day" to Motif.FLAG,
        "christmas" to Motif.TREE, "valentines_day" to Motif.HEART,
        "new_year" to Motif.FIREWORKS, "new_years_eve" to Motif.FIREWORKS,
        "gandhi_jayanti" to Motif.GLASSES, "easter" to Motif.EGG,
        "pongal" to Motif.SUN, "uttarayan" to Motif.KITE, "magh_bihu" to Motif.FIRE,
        "vishu" to Motif.KALASH, "puthandu" to Motif.KALASH, "bohag_bihu" to Motif.SUN, "cheti_chand" to Motif.KALASH,
        "onam" to Motif.LOTUS, "phulera_dooj" to Motif.COLOURS, "rang_panchami" to Motif.COLOURS,
        "maha_navami" to Motif.DANDIYA, "kalabhairav_jayanti" to Motif.TRISHUL, "sawan_somwar" to Motif.TRISHUL,
        "shakambhari_purnima" to Motif.MOON, "guru_ravidas_jayanti" to Motif.MOON, "kabir_jayanti" to Motif.MOON,
        "ganga_saptami" to Motif.KALASH, "hariyali_amavasya" to Motif.LOTUS, "parshuram_jayanti" to Motif.BOW,
    )
    private val byRecurring = mapOf(
        "PURNIMA" to Motif.MOON, "PRADOSH" to Motif.TRISHUL, "MASIK_SHIVARATRI" to Motif.TRISHUL,
        "SANKASHTI" to Motif.MODAK, "VINAYAKA" to Motif.MODAK, "SANKRANTI" to Motif.SUN, "EKADASHI" to Motif.LOTUS,
    )

    fun motif(o: Observance): Motif? = byId[o.id] ?: o.recurring?.name?.let { byRecurring[it] }
        ?: if (o.category.name == "FESTIVAL" || o.category.name == "JAYANTI") Motif.LOTUS else null

    /** The motif for a day: big festivals first, then national days, then vrats and monthly days. */
    fun forDay(list: List<Observance>): Motif? {
        val ranked = list.filter { it.category.name != "PERIOD" && it.recurring?.name != "PANCHAK" }.sortedBy {
            when {
                it.id in byId && it.category.name == "FESTIVAL" -> 0
                it.id in byId -> 1
                it.category.name == "FESTIVAL" -> 2
                it.recurring == null -> 3
                else -> 4
            }
        }
        return ranked.firstNotNullOfOrNull { motif(it) }
    }
}

private val Saffron = Color(0xFFFF9933)
private val Amber = Color(0xFFFBBF24)
private val Flame = Color(0xFFFFE08A)
private val Clay = Color(0xFFE07A3F)
private val Pink = Color(0xFFF472B6)
private val Green = Color(0xFF34D399)
private val Teal = Color(0xFF2DD4BF)
private val White = Color.White
private val Soft = Color.White.copy(alpha = 0.85f)

@Composable
fun FestivalMotif(motif: Motif, size: Dp = 56.dp, modifier: Modifier = Modifier, animated: Boolean = false) {
    val time = stickerClock(animated)
    Canvas(modifier.size(size)) { drawFestivalMotif(motif, time?.value) }
}

/** Draws [motif] filling this scope; [clock] is its 0..1 loop position, or null for the still picture (also used by the home-screen widget). */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFestivalMotif(motif: Motif, clock: Float?) {
    run {
        val time = clock
        val t = time ?: 0f
        val u = this.size.width / 48f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun circle(c: Color, x: Float, y: Float, r: Float) = drawCircle(c, r * u, o(x, y))
        fun line(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 2f) =
            drawLine(c, o(x1, y1), o(x2, y2), w * u, StrokeCap.Round)
        fun path(block: Path.() -> Unit) = Path().apply(block)
        fun sparkle(x: Float, y: Float, r: Float, c: Color = Flame) {
            line(c, x - r, y, x + r, y, 1.4f); line(c, x, y - r, x, y + r, 1.4f)
        }
        val s = sin(t * 2 * PI).toFloat()
        // soft glow behind every motif, breathing gently
        val glow = if (time == null) 0.28f else 0.30f + 0.14f * s
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = glow), Color.Transparent), o(24f, 24f), 24 * u), 24 * u, o(24f, 24f))
        fun art() {
            when (motif) {
                Motif.DIYA -> {
                    // flame
                    drawPath(path { moveTo(24 * u, 9 * u); cubicTo(29 * u, 16 * u, 28 * u, 22 * u, 24 * u, 24 * u); cubicTo(20 * u, 22 * u, 19 * u, 16 * u, 24 * u, 9 * u) },
                        Brush.verticalGradient(listOf(Flame, Saffron), 9 * u, 24 * u))
                    circle(Color(0xFFFFF7D6), 24f, 20f, 1.8f)
                    // lamp bowl
                    drawPath(path { moveTo(9 * u, 26 * u); quadraticTo(24 * u, 27 * u, 39 * u, 24 * u); quadraticTo(36 * u, 38 * u, 24 * u, 38 * u); quadraticTo(12 * u, 38 * u, 9 * u, 26 * u) }, Clay)
                    drawPath(path { moveTo(11 * u, 27 * u); quadraticTo(24 * u, 29 * u, 37 * u, 26 * u) }, Amber, style = Stroke(1.6f * u))
                    circle(Amber, 18f, 32f, 1.2f); circle(Amber, 24f, 33f, 1.2f); circle(Amber, 30f, 32f, 1.2f)
                    sparkle(10f, 12f, 2.5f); sparkle(38f, 10f, 2f); sparkle(40f, 18f, 1.5f, White)
                }
                Motif.COLOURS -> {
                    circle(Pink, 18f, 20f, 9f); circle(Green.copy(alpha = 0.9f), 30f, 18f, 8f); circle(Amber.copy(alpha = 0.9f), 26f, 30f, 9f)
                    circle(Pink, 9f, 33f, 2.2f); circle(Green, 40f, 30f, 2f); circle(Amber, 37f, 9f, 1.8f); circle(Color(0xFF60A5FA), 12f, 10f, 2f)
                }
                Motif.FIRE -> {
                    line(Clay, 12f, 40f, 36f, 34f, 3f); line(Clay, 12f, 34f, 36f, 40f, 3f)
                    drawPath(path { moveTo(24 * u, 8 * u); cubicTo(34 * u, 18 * u, 34 * u, 30 * u, 24 * u, 35 * u); cubicTo(14 * u, 30 * u, 14 * u, 18 * u, 24 * u, 8 * u) },
                        Brush.verticalGradient(listOf(Flame, Saffron, Color(0xFFEF4444)), 8 * u, 35 * u))
                    drawPath(path { moveTo(24 * u, 18 * u); cubicTo(29 * u, 24 * u, 28 * u, 30 * u, 24 * u, 33 * u); cubicTo(20 * u, 30 * u, 19 * u, 24 * u, 24 * u, 18 * u) }, Flame)
                    sparkle(10f, 14f, 2f); sparkle(38f, 12f, 2f)
                }
                Motif.FLUTE -> {
                    // peacock feather
                    drawPath(path { moveTo(30 * u, 40 * u); quadraticTo(28 * u, 22 * u, 34 * u, 8 * u) }, Soft, style = Stroke(1.4f * u))
                    drawOval(Green, o(27f, 6f), Size(12 * u, 16 * u))
                    drawOval(Teal.copy(alpha = 0.95f), o(29.5f, 9f), Size(7 * u, 10 * u))
                    drawOval(Color(0xFF1E3A8A), o(31.3f, 11f), Size(3.6f * u, 5.4f * u))
                    // flute
                    rotate(-28f, o(22f, 28f)) {
                        drawRoundRect(Amber, o(4f, 25.5f), Size(36 * u, 5 * u), androidx.compose.ui.geometry.CornerRadius(2.5f * u))
                        for (x in listOf(14f, 19f, 24f, 29f)) circle(Clay, x, 28f, 0.9f)
                        line(Pink, 9f, 25.5f, 9f, 30.5f, 1.6f)
                    }
                }
                Motif.RAKHI -> {
                    line(Saffron, 4f, 26f, 44f, 26f, 2.2f)
                    line(Pink, 4f, 28f, 44f, 28f, 1.4f)
                    for (i in 0 until 8) {
                        val a = i * PI / 4
                        circle(if (i % 2 == 0) Amber else Pink, 24f + 8f * cos(a).toFloat(), 27f + 8f * sin(a).toFloat(), 4f)
                    }
                    circle(Color.White, 24f, 27f, 5f); circle(Saffron, 24f, 27f, 3f)
                    sparkle(9f, 12f, 2f); sparkle(39f, 13f, 2f, White)
                }
                Motif.BOW -> {
                    drawArc(Amber, -120f, 240f, false, o(6f, 6f), Size(30 * u, 36 * u), style = Stroke(3f * u, cap = StrokeCap.Round))
                    line(Soft, 13.5f, 9f, 13.5f, 39f, 1.2f)
                    line(White, 10f, 24f, 42f, 24f, 2f)
                    drawPath(path { moveTo(44 * u, 24 * u); lineTo(38 * u, 20.5f * u); lineTo(38 * u, 27.5f * u); close() }, Flame)
                    line(Pink, 10f, 24f, 7f, 21f, 1.6f); line(Pink, 10f, 24f, 7f, 27f, 1.6f)
                }
                Motif.KITE -> {
                    val k = path { moveTo(26 * u, 5 * u); lineTo(40 * u, 19 * u); lineTo(26 * u, 33 * u); lineTo(12 * u, 19 * u); close() }
                    drawPath(k, Saffron)
                    drawPath(path { moveTo(26 * u, 5 * u); lineTo(40 * u, 19 * u); lineTo(26 * u, 19 * u); close() }, Pink)
                    line(Clay, 26f, 5f, 26f, 33f, 1.2f); line(Clay, 12f, 19f, 40f, 19f, 1.2f)
                    drawPath(path { moveTo(26 * u, 33 * u); cubicTo(22 * u, 37 * u, 30 * u, 40 * u, 20 * u, 45 * u) }, Soft, style = Stroke(1.2f * u))
                    circle(Amber, 23f, 37f, 1.4f); circle(Green, 25f, 41f, 1.4f)
                }
                Motif.MODAK -> {
                    val m = path { moveTo(24 * u, 8 * u); cubicTo(33 * u, 18 * u, 38 * u, 28 * u, 34 * u, 36 * u); lineTo(14 * u, 36 * u); cubicTo(10 * u, 28 * u, 15 * u, 18 * u, 24 * u, 8 * u) }
                    drawPath(m, Color(0xFFFFF1D6))
                    for (x in listOf(18f, 24f, 30f)) drawPath(path { moveTo(24 * u, 9 * u); quadraticTo(x * u, 22 * u, x * u, 35 * u) }, Amber, style = Stroke(1.2f * u))
                    drawRoundRect(Saffron, o(11f, 35f), Size(26 * u, 4 * u), androidx.compose.ui.geometry.CornerRadius(2 * u))
                    sparkle(10f, 12f, 2f); sparkle(38f, 12f, 2f, White)
                }
                Motif.DANDIYA -> {
                    for ((ang, c) in listOf(-35f to Saffron, 35f to Pink)) rotate(ang, o(24f, 24f)) {
                        drawRoundRect(c, o(22.5f, 4f), Size(3 * u, 40 * u), androidx.compose.ui.geometry.CornerRadius(1.5f * u))
                        for (y in listOf(10f, 18f, 30f, 38f)) line(Amber, 22f, y, 26f, y, 1.4f)
                    }
                    sparkle(24f, 8f, 2.5f); sparkle(10f, 30f, 1.6f, White); sparkle(38f, 30f, 1.6f, White)
                }
                Motif.TRISHUL -> {
                    line(White, 24f, 12f, 24f, 44f, 2.4f)
                    drawPath(path { moveTo(14 * u, 8 * u); quadraticTo(14 * u, 20 * u, 24 * u, 20 * u); quadraticTo(34 * u, 20 * u, 34 * u, 8 * u) }, White, style = Stroke(2.4f * u, cap = StrokeCap.Round))
                    drawPath(path { moveTo(24 * u, 4 * u); lineTo(26.5f * u, 12 * u); lineTo(21.5f * u, 12 * u); close() }, White)
                    // damru
                    drawPath(path { moveTo(18 * u, 26 * u); lineTo(30 * u, 26 * u); lineTo(26 * u, 30 * u); lineTo(30 * u, 34 * u); lineTo(18 * u, 34 * u); lineTo(22 * u, 30 * u); close() }, Saffron)
                    sparkle(38f, 36f, 2f); sparkle(10f, 36f, 1.6f, White)
                }
                Motif.MOON -> {
                    circle(Color(0xFFFFF7E0), 24f, 24f, 13f)
                    circle(Color(0xFFF5E6B8), 19f, 20f, 2.5f); circle(Color(0xFFF5E6B8), 28f, 29f, 3f); circle(Color(0xFFF5E6B8), 29f, 18f, 1.5f)
                    sparkle(8f, 9f, 2f, White); sparkle(41f, 40f, 2f, White); sparkle(40f, 8f, 1.4f)
                }
                Motif.SUN -> {
                    for (i in 0 until 12) {
                        val a = i * PI / 6
                        line(Amber, 24f + 14f * cos(a).toFloat(), 24f + 14f * sin(a).toFloat(), 24f + 20f * cos(a).toFloat(), 24f + 20f * sin(a).toFloat(), 2.2f)
                    }
                    circle(Saffron, 24f, 24f, 11f); circle(Amber, 24f, 24f, 7.5f)
                }
                Motif.KALASH -> {
                    for (a in listOf(-50f, -20f, 20f, 50f)) rotate(a, o(24f, 16f)) { drawOval(Green, o(21.5f, 3f), Size(5 * u, 12 * u)) }
                    circle(Color(0xFFB45309), 24f, 13f, 5f)
                    drawPath(path { moveTo(15 * u, 19 * u); lineTo(33 * u, 19 * u); cubicTo(42 * u, 26 * u, 38 * u, 42 * u, 24 * u, 42 * u); cubicTo(10 * u, 42 * u, 6 * u, 26 * u, 15 * u, 19 * u) }, Amber)
                    line(Pink, 13f, 27f, 35f, 27f, 1.6f)
                    drawPath(path { moveTo(20 * u, 31 * u); lineTo(24 * u, 35 * u); lineTo(28 * u, 31 * u) }, Saffron, style = Stroke(1.6f * u))
                }
                Motif.LOTUS -> {
                    val c = Color(0xFFFBCFE8)
                    drawPath(path { moveTo(24 * u, 10 * u); cubicTo(30 * u, 17 * u, 30 * u, 27 * u, 24 * u, 34 * u); cubicTo(18 * u, 27 * u, 18 * u, 17 * u, 24 * u, 10 * u) }, Pink)
                    drawPath(path { moveTo(24 * u, 34 * u); cubicTo(20 * u, 24 * u, 13 * u, 19 * u, 6 * u, 19 * u); cubicTo(8 * u, 28 * u, 15 * u, 34 * u, 24 * u, 34 * u) }, c)
                    drawPath(path { moveTo(24 * u, 34 * u); cubicTo(28 * u, 24 * u, 35 * u, 19 * u, 42 * u, 19 * u); cubicTo(40 * u, 28 * u, 33 * u, 34 * u, 24 * u, 34 * u) }, c)
                    line(Soft, 10f, 38f, 38f, 38f, 1.6f)
                    sparkle(10f, 10f, 1.8f); sparkle(38f, 9f, 1.8f, White)
                }
                Motif.FLAG -> {
                    line(White, 12f, 6f, 12f, 44f, 2f)
                    drawRect(Saffron, o(13f, 8f), Size(24 * u, 6 * u))
                    drawRect(White, o(13f, 14f), Size(24 * u, 6 * u))
                    drawRect(Color(0xFF138808), o(13f, 20f), Size(24 * u, 6 * u))
                    drawCircle(Color(0xFF000080), 2.4f * u, o(25f, 17f), style = Stroke(0.8f * u))
                }
                Motif.TREE -> {
                    for ((y, w) in listOf(10f to 8f, 18f to 12f, 27f to 16f)) drawPath(path { moveTo(24 * u, (y - 4) * u); lineTo((24 + w) * u, (y + 9) * u); lineTo((24 - w) * u, (y + 9) * u); close() }, Green)
                    drawRect(Clay, o(21.5f, 36f), Size(5 * u, 6 * u))
                    drawPath(path { moveTo(24 * u, 2 * u); lineTo(25.5f * u, 6 * u); lineTo(22.5f * u, 6 * u); close() }, Amber)
                    circle(Pink, 20f, 22f, 1.5f); circle(Amber, 28f, 28f, 1.5f); circle(White, 18f, 32f, 1.3f); circle(Pink, 30f, 34f, 1.3f)
                }
                Motif.HEART -> {
                    drawPath(path { moveTo(24 * u, 40 * u); cubicTo(4 * u, 26 * u, 10 * u, 8 * u, 24 * u, 17 * u); cubicTo(38 * u, 8 * u, 44 * u, 26 * u, 24 * u, 40 * u) }, Pink)
                    sparkle(10f, 10f, 2f, White); sparkle(40f, 38f, 1.6f)
                }
                Motif.FIREWORKS -> {
                    for ((cx, cy, c) in listOf(Triple(18f, 18f, Amber), Triple(33f, 28f, Pink))) for (i in 0 until 10) {
                        val a = i * PI / 5
                        line(c, cx + 3f * cos(a).toFloat(), cy + 3f * sin(a).toFloat(), cx + 9f * cos(a).toFloat(), cy + 9f * sin(a).toFloat(), 1.6f)
                    }
                    sparkle(38f, 9f, 2f, White); sparkle(10f, 38f, 2f)
                }
                Motif.GLASSES -> {
                    drawCircle(White, 7 * u, o(15f, 26f), style = Stroke(2.2f * u)); drawCircle(White, 7 * u, o(33f, 26f), style = Stroke(2.2f * u))
                    drawArc(White, 200f, 140f, false, o(20f, 22f), Size(8 * u, 6 * u), style = Stroke(2f * u))
                    line(White, 8f, 25f, 4f, 22f, 2f); line(White, 40f, 25f, 44f, 22f, 2f)
                    sparkle(24f, 10f, 2f)
                }
                Motif.EGG -> {
                    drawOval(Color(0xFFFDE68A), o(13f, 8f), Size(22 * u, 30 * u))
                    drawPath(path { moveTo(13.5f * u, 22 * u); lineTo(18 * u, 19 * u); lineTo(22 * u, 22 * u); lineTo(26 * u, 19 * u); lineTo(30 * u, 22 * u); lineTo(34.5f * u, 19 * u) }, Pink, style = Stroke(1.6f * u))
                    line(Green, 14f, 28f, 34f, 28f, 1.6f)
                }
            }
        }
        if (time == null) art() else moving(motif, t, u) { art() }
    }
}


/** The moving background themes of the blue bar. */
enum class Ambient { SNOW, SPARKLE, MULTI, DOTS, KITES, EMBERS, STARS, MOONGLOW, BUBBLES, CALM }

/** Theme for a day: its festival's effect, else by tithi (Amavasya, Purnima, Ekadashi), else calm drifting light, stars and waves. */
fun ambientFor(motif: Motif?, tithi: Int?): Ambient = when (motif) {
    Motif.TREE -> Ambient.SNOW
    Motif.DIYA, Motif.KALASH -> Ambient.SPARKLE
    Motif.FIREWORKS -> Ambient.MULTI
    Motif.COLOURS -> Ambient.DOTS
    Motif.KITE -> Ambient.KITES
    Motif.FIRE -> Ambient.EMBERS
    else -> when (tithi) {
        30 -> Ambient.STARS
        15 -> Ambient.MOONGLOW
        11, 26 -> Ambient.BUBBLES
        else -> Ambient.CALM
    }
}

/** Soft moving background for the blue bar, drawn in code and cheap (at most about 16 shapes). */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAmbient(m: Ambient, t: Float) {
    val n = 16
    fun frac(v: Float) = v - kotlin.math.floor(v)
    val d = 1.dp.toPx()
    val w = size.width; val h = size.height
    val tau = 2 * PI.toFloat()
    if (m == Ambient.CALM) {
        // two soft lights drifting, so the colour of the bar itself keeps changing
        val cols = listOf(Color(0xFFA78BFA), Color(0xFF67E8F9))
        for (j in 0..1) {
            val c = Offset(w * (0.5f + 0.4f * sin((t + j * 0.5f) * tau)), h * (0.5f + 0.35f * cos((t + j * 0.5f) * tau)))
            drawCircle(Brush.radialGradient(listOf(cols[j].copy(alpha = 0.30f), Color.Transparent), c, w * 0.45f), w * 0.45f, c)
        }
        for (i in 0 until 14) {
            val a = (sin((t * (if (i % 3 == 0) 3 else 2) + frac(i * 0.3719f)) * tau) + 1f) / 2f
            drawCircle(Color.White.copy(alpha = 0.15f + a * 0.7f), (0.9f + (i % 3) * 0.6f) * d,
                Offset(frac(i * 0.6180339f + 0.13f) * w, frac(i * 0.7548776f + 0.31f) * h))
        }
        // two slow waves rolling along the foot of the bar
        for (j in 0..1) {
            val base = h - (22 - j * 9) * d
            val wave = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w + 8 * d) {
                    lineTo(x, base + sin((x / w * (1.3f + j * 0.5f) + t * (if (j == 0) 2 else -3)) * tau) * 7 * d)
                    x += 8 * d
                }
                lineTo(w + 8 * d, h); close()
            }
            drawPath(wave, Color.White.copy(alpha = 0.09f))
        }
        return
    }
    if (m == Ambient.MOONGLOW) {
        val g = 0.26f + 0.07f * sin(t * tau)
        val c = Offset(w * 0.8f, h * 0.32f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3C4).copy(alpha = g), Color.Transparent), c, w * 0.42f), w * 0.42f, c)
    }
    for (i in 0 until n) {
        val x0 = frac(i * 0.6180339f + 0.13f)
        val y0 = frac(i * 0.7548776f + 0.31f)
        val ph = frac(i * 0.3719f)
        val k = if (i % 3 == 0) 2f else 1f
        when (m) {
            Ambient.SNOW -> {
                val y = frac(t * k + ph) * (h + 12 * d) - 6 * d
                val x = x0 * w + sin((t * 2 + ph) * tau) * 7 * d
                drawCircle(Color.White.copy(alpha = 0.55f + 0.3f * ph), (1.4f + (i % 3) * 0.7f) * d, Offset(x, y))
            }
            Ambient.SPARKLE, Ambient.MULTI -> {
                val a = (sin((t * k + ph) * tau) + 1f) / 2f
                val c = if (m == Ambient.MULTI) listOf(Color(0xFFFBBF24), Color(0xFFF472B6), Color(0xFF60A5FA), Color.White)[i % 4] else Color(0xFFFFE08A)
                val r = (2.5f + (i % 3) * 1.5f) * d
                val o = Offset(x0 * w, y0 * h)
                drawLine(c.copy(alpha = a * 0.85f), Offset(o.x - r, o.y), Offset(o.x + r, o.y), 1.3f * d, StrokeCap.Round)
                drawLine(c.copy(alpha = a * 0.85f), Offset(o.x, o.y - r), Offset(o.x, o.y + r), 1.3f * d, StrokeCap.Round)
            }
            Ambient.STARS, Ambient.MOONGLOW -> { // twinkling stars; Amavasya gets more, Purnima only a few
                if (m == Ambient.MOONGLOW && i % 2 == 0) continue
                val a = (sin((t * k + ph) * tau) + 1f) / 2f
                val r = (0.9f + (i % 3) * 0.6f) * d
                drawCircle(Color.White.copy(alpha = 0.25f + a * 0.6f), r, Offset(x0 * w, y0 * h))
            }
            Ambient.DOTS -> {
                val y = h - frac(t + ph) * (h + 20 * d) + 10 * d
                val x = x0 * w + sin((t + ph) * tau) * 8 * d
                val c = listOf(Color(0xFFF472B6), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFF60A5FA), Color(0xFFA78BFA))[i % 5]
                drawCircle(c.copy(alpha = 0.38f), (3f + (i % 3) * 1.6f) * d, Offset(x, y))
            }
            Ambient.BUBBLES -> { // slow rising light bubbles
                val f = frac(t + ph)
                val y = h - f * (h + 16 * d) + 8 * d
                val x = x0 * w + sin((t + ph) * tau) * 6 * d
                drawCircle(Color.White.copy(alpha = 0.32f * sin(f * PI.toFloat())), (4f + (i % 3) * 2f) * d, Offset(x, y), style = Stroke(1.2f * d))
            }
            Ambient.KITES -> {
                val y = h - frac(t + ph) * (h + 20 * d) + 10 * d
                val x = x0 * w + sin((t + ph) * tau) * 10 * d
                val c = listOf(Color(0xFFFBBF24), Color(0xFFF472B6), Color(0xFF34D399), Color.White)[i % 4]
                val s = (3.5f + (i % 3)) * d
                val p = Path().apply { moveTo(x, y - s * 1.3f); lineTo(x + s, y); lineTo(x, y + s * 1.3f); lineTo(x - s, y); close() }
                drawPath(p, c.copy(alpha = 0.45f))
            }
            Ambient.EMBERS -> {
                val f = frac(t * k + ph)
                val x = x0 * w + sin((t + ph) * 2 * tau) * 5 * d
                drawCircle(Color(0xFFFFB347).copy(alpha = (1f - f) * 0.7f), (1.6f + (i % 2)) * d, Offset(x, h - f * h))
            }
            Ambient.CALM -> {}
        }
    }
}

/** A looping 0..1 clock for the small sticker motions; null (still) when not asked for or with reduced animations. */
@Composable
internal fun stickerClock(animated: Boolean): androidx.compose.runtime.State<Float>? =
    if (animated && !org.sanatan.app.ui.LocalReducedMotion.current) loopClock(3200L) else null

/** Each sticker's own small motion: the flag waves, the kalash bobs, the flame flickers, the sun turns and so on. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.moving(
    motif: Motif, t: Float, u: Float, art: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    val s = sin(t * 2 * PI).toFloat()
    val mid = Offset(24 * u, 24 * u)
    when (motif) {
        Motif.FLAG -> { // drawn in thin upright strips, each lifted by a wave that grows away from the pole
            val strips = 16
            val step = (size.width - 13 * u) / strips
            clipRect(right = 13 * u) { art() }
            for (i in 0 until strips) {
                val lift = sin((t * 2 - i / 11f) * 2 * PI).toFloat() * 2.2f * u * (i + 1) / strips
                translate(top = lift) { clipRect(left = 13 * u + i * step, right = 13 * u + (i + 1) * step + 0.6f, top = -6 * u, bottom = size.height + 6 * u) { art() } }
            }
        }
        Motif.KALASH, Motif.MODAK, Motif.EGG -> translate(top = s * 2.4f * u) { art() }
        Motif.HEART -> scale(1f + 0.10f * maxOf(0f, sin(t * 4 * PI).toFloat()), mid) { art() }
        Motif.LOTUS, Motif.COLOURS, Motif.MOON -> scale(1f + 0.07f * s, mid) { art() }
        Motif.FIREWORKS -> scale(1f + 0.12f * s, mid) { art() }
        Motif.DIYA, Motif.FIRE -> scale(1f + 0.02f * sin(t * 10 * PI).toFloat(), 1f + 0.06f * sin(t * 6 * PI).toFloat(), Offset(24 * u, 40 * u)) { art() }
        Motif.SUN -> rotate(t * 30f, mid) { art() } // 12 rays, so a 30 degree turn loops without a jump
        Motif.KITE -> translate(top = sin(t * 4 * PI).toFloat() * 1.5f * u) { rotate(10f * s, mid) { art() } }
        Motif.TREE -> {
            rotate(3f * s, Offset(24 * u, 42 * u)) { art() }
            listOf(Offset(14f, 14f), Offset(36f, 20f), Offset(10f, 33f), Offset(38f, 34f)).forEachIndexed { i, p ->
                val a = (sin((t * 2 + i * 0.27f) * 2 * PI).toFloat() + 1f) / 2f
                val c = Offset(p.x * u, p.y * u); val r = 2.6f * u * a
                drawLine(Color(0xFFFFE08A).copy(alpha = a), Offset(c.x - r, c.y), Offset(c.x + r, c.y), u, StrokeCap.Round)
                drawLine(Color(0xFFFFE08A).copy(alpha = a), Offset(c.x, c.y - r), Offset(c.x, c.y + r), u, StrokeCap.Round)
            }
        }
        else -> rotate(8f * s, mid) { art() } // flute, rakhi, bow, dandiya, trishul, glasses: a gentle rocking
    }
}
