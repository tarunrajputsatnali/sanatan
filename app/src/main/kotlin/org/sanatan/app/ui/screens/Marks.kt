package org.sanatan.app.ui.screens

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDate

/** Days of one kind on the calendar, drawn in their own colour: a Quick Add series or a repeating personal event. */
class Mark(val label: String, val color: Color, val dates: Set<LocalDate>)

/**
 * Colours for the calendar marks. Each Quick Add item has its own; repeating personal events take one of a
 * second set. Green is kept for holidays.
 */
object MarkColors {
    private val quick = mapOf(
        "ekadashi" to Color(0xFFDB2777), // pink: well away from the green of holidays
        "purnima" to Color(0xFFF59E0B),
        "amavasya" to Color(0xFF7C3AED),
        "pradosh" to Color(0xFF8D6E63),
        "sankashti" to Color(0xFFEA580C),
        "masik_shivaratri" to Color(0xFF0891B2),
    )
    private val events = listOf(Color(0xFF4F46E5), Color(0xFF64748B), Color(0xFF92400E), Color(0xFFC026D3), Color(0xFF0369A1))

    fun forQuick(id: String): Color = quick[id] ?: Color(0xFF64748B)
    fun forEvent(id: String): Color = events[(id.hashCode() and 0x7fffffff) % events.size]
}
