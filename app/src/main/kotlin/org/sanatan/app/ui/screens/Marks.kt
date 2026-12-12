package org.sanatan.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlinx.datetime.LocalDate
import org.sanatan.app.ui.theme.Sanatan

/** Each kind of date has its own shape as well as its own colour, so no two rest on colour alone. */
enum class MarkShape { CIRCLE, SQUARE, DIAMOND, TRIANGLE, TRIANGLE_DOWN, RING, PLUS }

/** Days of one kind on the month calendar. */
class Mark(val label: String, val color: Color, val shape: MarkShape, val dates: Set<LocalDate>)

/**
 * What the month calendar can highlight, in the order the choices are listed. Holidays colour the date number and the
 * cycle tints the whole day; everything else is a small marker under the date. [quick] types are the Quick Add series.
 */
enum class Highlight(val shape: MarkShape, private val light: Long, private val dark: Long, val quick: Boolean = false) {
    HOLIDAYS(MarkShape.SQUARE, 0xFF15803D, 0xFF6DD79A),
    EVENTS(MarkShape.SQUARE, 0xFFF97316, 0xFFFB8C32),
    CYCLE(MarkShape.SQUARE, 0xFF7C4DCB, 0xFFB794F4),
    FESTIVALS(MarkShape.CIRCLE, 0xFF3B82F6, 0xFF60A5FA),
    EKADASHI(MarkShape.DIAMOND, 0xFFE0218A, 0xFFFF5CB8, true),
    PURNIMA(MarkShape.CIRCLE, 0xFFEAB308, 0xFFFFD60A, true),
    AMAVASYA(MarkShape.RING, 0xFF111827, 0xFFF3F4F6, true),
    PRADOSH(MarkShape.TRIANGLE, 0xFF8B4513, 0xFFB07845, true),
    SANKASHTI(MarkShape.PLUS, 0xFFDC2626, 0xFFFF4D4D, true),
    MASIK_SHIVARATRI(MarkShape.TRIANGLE_DOWN, 0xFF00ACC1, 0xFF22D3EE, true);

    val color: Color get() = Color(if (Sanatan.dark) dark else light)
    /** The observance id of a Quick Add series. */
    val id: String get() = name.lowercase()

    companion object {
        /** Shown until the user chooses otherwise. */
        val DEFAULT = setOf(HOLIDAYS, EVENTS, CYCLE)
    }
}

/** One marker, drawn in a square of [size]. */
@Composable
fun MarkIcon(shape: MarkShape, color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        fun poly(a: Offset, b: Offset, c: Offset, d: Offset = c) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close() }
        when (shape) {
            MarkShape.CIRCLE -> drawCircle(color, w * 0.46f)
            MarkShape.RING -> drawCircle(color, w * 0.36f, style = Stroke(w * 0.2f))
            MarkShape.SQUARE -> drawRect(color, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f))
            MarkShape.DIAMOND -> drawPath(poly(Offset(w / 2, 0f), Offset(w, h / 2), Offset(w / 2, h), Offset(0f, h / 2)), color)
            MarkShape.TRIANGLE -> drawPath(poly(Offset(w / 2, 0f), Offset(w, h * 0.92f), Offset(0f, h * 0.92f)), color)
            MarkShape.TRIANGLE_DOWN -> drawPath(poly(Offset(0f, h * 0.08f), Offset(w, h * 0.08f), Offset(w / 2, h)), color)
            MarkShape.PLUS -> {
                drawRect(color, Offset(w * 0.34f, 0f), Size(w * 0.32f, h))
                drawRect(color, Offset(0f, h * 0.34f), Size(w, h * 0.32f))
            }
        }
    }
}
