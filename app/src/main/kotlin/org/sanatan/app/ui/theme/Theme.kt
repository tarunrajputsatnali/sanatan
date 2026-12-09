package org.sanatan.app.ui.theme

import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.sanatan.app.R

/** Colours from the design canvas: minimal white and blue gradient. */
object Sanatan {
    val Blue900 = Color(0xFF1E40AF)
    val Blue700 = Color(0xFF1D4ED8)
    val Blue600 = Color(0xFF2563EB)
    val Blue500 = Color(0xFF3B82F6)
    val Blue400 = Color(0xFF60A5FA)
    val Blue100 = Color(0xFFDBEAFE)
    val Blue50 = Color(0xFFEAF1FF)
    val PageTop = Color(0xFFE3EDFF)
    val PageBottom = Color(0xFFF5F8FD)
    val Card = Color(0xFFFFFFFF)
    val Border = Color(0xFFE4E9F2)
    val BorderStrong = Color(0xFFCBD5E1)
    val Text = Color(0xFF0F172A)
    val Muted = Color(0xFF64748B)
    val Sunday = Color(0xFFB42318)
    val Warn = Color(0xFFB45309)
    val Good = Color(0xFF047857)

    val hero = Brush.linearGradient(
        0f to Blue900, 0.55f to Blue600, 1f to Blue500,
        start = Offset(0f, 0f), end = Offset(1000f, 1000f),
    )
    val page = Brush.verticalGradient(0f to PageTop, 0.35f to PageBottom, 1f to PageBottom)
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun t(size: Int, weight: FontWeight, line: Int) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, color = Sanatan.Text)

private val typography = Typography(
    headlineLarge = t(28, FontWeight.SemiBold, 34),
    headlineMedium = t(24, FontWeight.SemiBold, 30),
    headlineSmall = t(20, FontWeight.SemiBold, 26),
    titleLarge = t(18, FontWeight.SemiBold, 24),
    titleMedium = t(16, FontWeight.SemiBold, 22),
    titleSmall = t(14, FontWeight.SemiBold, 20),
    bodyLarge = t(16, FontWeight.Normal, 23),
    bodyMedium = t(14, FontWeight.Normal, 20),
    bodySmall = t(12, FontWeight.Normal, 17),
    labelLarge = t(14, FontWeight.SemiBold, 20),
    labelMedium = t(12, FontWeight.Medium, 16),
    labelSmall = t(11, FontWeight.Medium, 14),
)

@Composable
fun SanatanTheme(content: @Composable () -> Unit) {
    // Text follows the phone's font size, but only up to 1.25x so layouts keep working on small, zoomed screens.
    val d = LocalDensity.current
    val reduced = org.sanatan.app.ui.rememberReducedMotion()
    CompositionLocalProvider(
        LocalDensity provides Density(d.density, minOf(d.fontScale, MAX_FONT_SCALE)),
        org.sanatan.app.ui.LocalReducedMotion provides reduced,
    ) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Sanatan.Blue600,
            onPrimary = Color.White,
            primaryContainer = Sanatan.Blue50,
            onPrimaryContainer = Sanatan.Blue900,
            secondary = Sanatan.Blue700,
            background = Sanatan.PageBottom,
            surface = Sanatan.Card,
            onSurface = Sanatan.Text,
            onSurfaceVariant = Sanatan.Muted,
            outline = Sanatan.BorderStrong,
            outlineVariant = Sanatan.Border,
            surfaceContainer = Sanatan.Card,
            surfaceContainerHigh = Sanatan.Card,
        ),
        typography = typography,
        content = content,
    )
    }
}

const val MAX_FONT_SCALE = 1.25f
