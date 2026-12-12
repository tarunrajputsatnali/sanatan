package org.sanatan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import org.sanatan.app.ui.theme.Sanatan

/** Days of one kind on the month calendar, marked with its colour and a short word ([code]). */
class Mark(val label: String, val code: String, val color: Color, val dates: Set<LocalDate>)

/**
 * What the month calendar can highlight, in the order the choices are listed. Holidays colour the date number and the
 * cycle tints the whole day; everything else is a coloured word under the date, so it never rests on colour or a small
 * shape alone. [quick] types are the Quick Add series.
 */
enum class Highlight(private val light: Long, private val dark: Long, private val en: String, private val hi: String, val quick: Boolean = false) {
    HOLIDAYS(0xFF15803D, 0xFF6DD79A, "", ""),
    EVENTS(0xFFF97316, 0xFFFB8C32, "Event", "इवेंट"),
    CYCLE(0xFF7C4DCB, 0xFFB794F4, "", ""),
    FESTIVALS(0xFF3B82F6, 0xFF60A5FA, "Fest", "पर्व"),
    EKADASHI(0xFFE0218A, 0xFFFF5CB8, "Ekad.", "एका.", true),
    PURNIMA(0xFFEAB308, 0xFFFFD60A, "Purn.", "पूर्णि.", true),
    AMAVASYA(0xFF111827, 0xFFF3F4F6, "Amav.", "अमा.", true),
    PRADOSH(0xFF8B4513, 0xFFB07845, "Prad.", "प्रदोष", true),
    SANKASHTI(0xFFDC2626, 0xFFFF4D4D, "Sank.", "संकष्टी", true),
    MASIK_SHIVARATRI(0xFF00ACC1, 0xFF22D3EE, "Shiv.", "शिव.", true);

    val color: Color get() = Color(if (Sanatan.dark) dark else light)
    /** The observance id of a Quick Add series. */
    val id: String get() = name.lowercase()
    fun code(hindi: Boolean) = if (hindi) hi else en

    companion object {
        /** Shown until the user chooses otherwise. */
        val DEFAULT = setOf(HOLIDAYS, EVENTS, CYCLE)
    }
}

/** A short word on a filled colour. The text is black or white, whichever reads better on that colour. */
@Composable
fun MarkBadge(code: String, color: Color, modifier: Modifier = Modifier, outlined: Boolean = false) {
    // Follows the phone's text size up to a point, so the word still fits inside one date of the calendar.
    val scale = LocalDensity.current.fontScale
    val size = 11f * scale.coerceIn(1f, 1.2f) / scale
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier.height(15.dp * scale.coerceIn(1f, 1.2f)).clip(shape).background(color)
            .then(if (outlined) Modifier.border(1.dp, Color.White, shape) else Modifier).padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(code, fontSize = size.sp, lineHeight = size.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
            color = if (color.luminance() > 0.2f) Color(0xFF111827) else Color.White, style = MaterialTheme.typography.labelSmall)
    }
}
