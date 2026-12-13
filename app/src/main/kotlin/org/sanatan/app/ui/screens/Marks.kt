package org.sanatan.app.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlinx.datetime.LocalDate
import org.sanatan.app.ui.theme.Sanatan

/** Days of one kind on the month calendar, marked with its colour. */
class Mark(val label: String, val color: Color, val dates: Set<LocalDate>)

// Whichever extra kind is picked wears this one colour, so the calendar never has more than four.
private const val EXTRA_LIGHT = 0xFF15803D
private const val EXTRA_DARK = 0xFF6DD79A

/**
 * What the month calendar can highlight, in the order the choices are listed. Holidays colour the date number; every
 * other kind fills the date with a soft shade of its colour. [quick] types are the Quick Add series.
 */
enum class Highlight(private val light: Long, private val dark: Long, val quick: Boolean = false) {
    HOLIDAYS(0xFFD32F2F, 0xFFFF6B6B),
    EVENTS(0xFFEAB308, 0xFFFFD60A),
    CYCLE(0xFFE4579D, 0xFFF78FC0),
    FESTIVALS(EXTRA_LIGHT, EXTRA_DARK),
    EKADASHI(EXTRA_LIGHT, EXTRA_DARK, true),
    PURNIMA(EXTRA_LIGHT, EXTRA_DARK, true),
    AMAVASYA(EXTRA_LIGHT, EXTRA_DARK, true),
    PRADOSH(EXTRA_LIGHT, EXTRA_DARK, true),
    SANKASHTI(EXTRA_LIGHT, EXTRA_DARK, true),
    MASIK_SHIVARATRI(EXTRA_LIGHT, EXTRA_DARK, true);

    val color: Color get() = Color(if (Sanatan.dark) dark else light)
    /** The observance id of a Quick Add series. */
    val id: String get() = name.lowercase()

    companion object {
        /** Shown until the user chooses otherwise. */
        val DEFAULT = setOf(HOLIDAYS, EVENTS, CYCLE)
    }
}

/**
 * The soft fill of a marked date. Fills whatever it is drawn in (the caller clips it to a rounded square); several
 * kinds on one day share it side by side, so they stay apart without any words.
 */
fun DrawScope.drawDayMark(colors: List<Color>, alpha: Float) {
    if (colors.isEmpty()) return
    val w = size.width / colors.size
    colors.forEachIndexed { i, c -> drawRect(c.copy(alpha = alpha), topLeft = Offset(i * w, 0f), size = Size(w, size.height)) }
}
