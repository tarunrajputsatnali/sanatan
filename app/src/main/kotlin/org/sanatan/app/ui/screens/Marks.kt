package org.sanatan.app.ui.screens

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate

/** Days of one kind on the calendar, drawn in their own colour: a Quick Add series or a repeating personal event. */
class Mark(val label: String, val color: Color, val dates: Set<LocalDate>)

/**
 * Colours for the calendar marks. Every kind of date has its own hue, not a shade of another one:
 * green is holidays, blue is today and festivals, violet is the cycle, orange is personal events,
 * and each Quick Add series takes one of the rest.
 */
object MarkColors {
    private val quick = mapOf(
        "ekadashi" to Color(0xFFDB2777), // pink
        "purnima" to Color(0xFFEAB308), // yellow
        "amavasya" to Color(0xFF6B7280), // grey
        "pradosh" to Color(0xFF9A5B2B), // brown
        "sankashti" to Color(0xFFDC2626), // red
        "masik_shivaratri" to Color(0xFF06B6D4), // turquoise
    )
    val events = Color(0xFFF97316) // orange

    fun forQuick(id: String): Color = quick[id] ?: Color(0xFF6B7280)
}
