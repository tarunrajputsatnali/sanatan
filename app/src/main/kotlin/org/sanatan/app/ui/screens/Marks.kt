package org.sanatan.app.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.sanatan.app.ui.theme.Sanatan

/** Days of one kind on the month calendar, marked with its colour. */
class Mark(val label: String, val color: Color, val dates: Set<LocalDate>)

/**
 * What the month calendar can highlight, in the order the choices are listed. Holidays colour the date number; every
 * other kind is a ring of its colour around the number. [quick] types are the Quick Add series.
 */
enum class Highlight(private val light: Long, private val dark: Long, val quick: Boolean = false) {
    HOLIDAYS(0xFF2563EB, 0xFF60A5FA),
    EVENTS(0xFFF97316, 0xFFFB8C32),
    CYCLE(0xFF7C4DCB, 0xFFB794F4),
    FESTIVALS(0xFF15803D, 0xFF6DD79A),
    EKADASHI(0xFFE0218A, 0xFFFF5CB8, true),
    PURNIMA(0xFFEAB308, 0xFFFFD60A, true),
    AMAVASYA(0xFF111827, 0xFFF3F4F6, true),
    PRADOSH(0xFF8B4513, 0xFFB07845, true),
    SANKASHTI(0xFFDC2626, 0xFFFF4D4D, true),
    MASIK_SHIVARATRI(0xFF00ACC1, 0xFF22D3EE, true);

    val color: Color get() = Color(if (Sanatan.dark) dark else light)
    /** The observance id of a Quick Add series. */
    val id: String get() = name.lowercase()

    companion object {
        /** Shown until the user chooses otherwise. */
        val DEFAULT = setOf(HOLIDAYS, EVENTS, CYCLE)
    }
}

/**
 * The mark behind a date number: a soft disc with a ring of the colour. Several kinds on one day share the circle in
 * equal slices, so they stay apart without any words. [backing] puts a solid disc underneath, for the chosen day.
 */
fun DrawScope.drawDayMark(colors: List<Color>, fillAlpha: Float, backing: Color? = null) {
    if (colors.isEmpty()) return
    val stroke = 2.dp.toPx()
    val d = size.minDimension - stroke
    val at = Offset((size.width - d) / 2f, (size.height - d) / 2f)
    val box = Size(d, d)
    if (backing != null) drawCircle(backing, radius = d / 2f)
    val sweep = 360f / colors.size
    val gap = if (colors.size > 1) 16f else 0f
    colors.forEachIndexed { i, c ->
        val from = -90f + i * sweep
        drawArc(c.copy(alpha = fillAlpha), from, sweep, useCenter = true, topLeft = at, size = box)
        drawArc(c, from + gap / 2f, sweep - gap, useCenter = false, topLeft = at, size = box, style = Stroke(stroke))
    }
}
