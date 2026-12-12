package org.sanatan.app.ui.theme

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.clipPath
import org.sanatan.app.R

/**
 * Colours from the design canvas: minimal white and blue gradient, with a dark counterpart. Each colour is a getter,
 * so it reads the current mode; [SanatanTheme] sets [dark] from the phone's setting.
 */
object Sanatan {
    var dark by mutableStateOf(false)
    private fun c(light: Long, night: Long) = Color(if (dark) night else light)

    // Blues used as text, icons and outlines are lighter in dark mode; the filled hero card keeps the deep blues.
    val Blue900 get() = c(0xFF1E40AF, 0xFFBFD6FF)
    val Blue700 get() = c(0xFF1D4ED8, 0xFF8DB4FF)
    val Blue600 get() = c(0xFF2563EB, 0xFF6AA0FF)
    val Blue500 get() = c(0xFF3B82F6, 0xFF5B9BFF)
    val Blue400 get() = c(0xFF60A5FA, 0xFF7FB2FF)
    val Blue100 get() = c(0xFFDBEAFE, 0xFF24407A)
    val Blue50 get() = c(0xFFEAF1FF, 0xFF1C2D52)
    val PageTop get() = c(0xFFE3EDFF, 0xFF13213F)
    val PageBottom get() = c(0xFFF5F8FD, 0xFF0B1220)
    val Card get() = c(0xFFFFFFFF, 0xFF151F33)
    val Border get() = c(0xFFE4E9F2, 0xFF27344D)
    val BorderStrong get() = c(0xFFCBD5E1, 0xFF3A4A66)
    val Text get() = c(0xFF0F172A, 0xFFE8EDF7)
    val Muted get() = c(0xFF64748B, 0xFF9AA8BF)
    /** Red used for warnings and delete actions. */
    val Sunday get() = c(0xFFB42318, 0xFFFF8A80)
    /** Sundays, chosen Saturdays and government holidays. */
    val Holiday get() = c(0xFFD32F2F, 0xFFFF6B6B)
    val Warn get() = c(0xFFB45309, 0xFFFBBF24)
    val Good get() = c(0xFF047857, 0xFF4ADE9C)
    /** Soft text on the blue hero card (the hero stays blue in both modes). */
    val OnHeroSoft = Color(0xFFDBEAFE)
    /** Frosted-glass fill: the card colour, but see-through enough for the aurora to glow behind it. */
    val GlassFill get() = if (dark) Color(0xFF18233B).copy(alpha = 0.66f) else Color.White.copy(alpha = 0.66f)
    /** A thin light edge, brighter at the top left, like light catching the rim of glass. */
    val GlassEdge get() = Brush.linearGradient(
        0f to (if (dark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.95f)),
        0.5f to (if (dark) Color.White.copy(alpha = 0.07f) else Color(0xFFCBD5E1).copy(alpha = 0.45f)),
        1f to (if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.80f)),
        start = Offset(0f, 0f), end = Offset(600f, 600f),
    )
    /** Bottom sheets and dialogs: nearly solid, so text stays easy to read. */
    val GlassSheet get() = if (dark) Color(0xFF151F33).copy(alpha = 0.985f) else Color.White.copy(alpha = 0.985f)
    /** Neutral tile background. */
    val Neutral get() = c(0xFFF1F5F9, 0xFF212D44)
    /** Soft amber note background. */
    val NoteBg get() = c(0xFFFFF7ED, 0xFF3A2A12)

    private val heroDeep = Color(0xFF1E40AF)
    private val heroMid = Color(0xFF2563EB)
    private val heroLight = Color(0xFF3B82F6)
    private val heroDeepNight = Color(0xFF1A3680)
    private val heroMidNight = Color(0xFF2350B8)

    val hero get() = Brush.linearGradient(
        0f to (if (dark) heroDeepNight else heroDeep), 0.55f to (if (dark) heroMidNight else heroMid), 1f to heroLight,
        start = Offset(0f, 0f), end = Offset(1000f, 1000f),
    )
    val page get() = Brush.verticalGradient(0f to PageTop, 0.35f to PageBottom, 1f to PageBottom)
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun t(size: Int, weight: FontWeight, line: Int) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, color = Sanatan.Text)

private fun typography() = Typography(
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
    val night = isSystemInDarkTheme()
    Sanatan.dark = night
    MaterialTheme(
        colorScheme = run {
            if (night) darkColorScheme(primary = Sanatan.Blue600, onPrimary = Color.White, primaryContainer = Sanatan.Blue50,
                onPrimaryContainer = Sanatan.Blue900, secondary = Sanatan.Blue700, background = Sanatan.PageBottom, surface = Sanatan.Card,
                onSurface = Sanatan.Text, onSurfaceVariant = Sanatan.Muted, outline = Sanatan.BorderStrong, outlineVariant = Sanatan.Border,
                surfaceContainer = Sanatan.Card, surfaceContainerHigh = Sanatan.Card, surfaceContainerHighest = Sanatan.Blue50,
                surfaceContainerLow = Sanatan.Card, surfaceContainerLowest = Sanatan.Card, surfaceVariant = Sanatan.Blue50, onBackground = Sanatan.Text)
            else lightColorScheme(primary = Sanatan.Blue600, onPrimary = Color.White, primaryContainer = Sanatan.Blue50,
                onPrimaryContainer = Sanatan.Blue900, secondary = Sanatan.Blue700, background = Sanatan.PageBottom, surface = Sanatan.Card,
                onSurface = Sanatan.Text, onSurfaceVariant = Sanatan.Muted, outline = Sanatan.BorderStrong, outlineVariant = Sanatan.Border,
                surfaceContainer = Sanatan.Card, surfaceContainerHigh = Sanatan.Card)
        },
        typography = remember(night) { typography() },
        content = content,
    )
    }
}

const val MAX_FONT_SCALE = 1.25f


/** Frosted-glass surface: translucent fill with a light rim. Use instead of background + border on cards. */
fun androidx.compose.ui.Modifier.glass(shape: androidx.compose.ui.graphics.Shape): androidx.compose.ui.Modifier =
    this.background(Sanatan.GlassFill, shape).border(1.dp, Sanatan.GlassEdge, shape)


/**
 * A stronger glass for the main Calendar card: a soft vertical sheen, a bright rim at the top left,
 * a pool of light in the top-left corner and a layered, blue-tinted shadow underneath for depth.
 * Light enough that the date numbers stay crisp.
 */
fun androidx.compose.ui.Modifier.glassPanel(shape: androidx.compose.foundation.shape.RoundedCornerShape): androidx.compose.ui.Modifier = this
    // The glow is painted only OUTSIDE the card. A normal elevation shadow also shows through the
    // see-through fill, which looked like a second box inside the card.
    .softGlow({ if (Sanatan.dark) Color(0x2E3B82F6) else Color(0x663B72E0) })
    .background(
        Brush.verticalGradient(
            if (Sanatan.dark) listOf(Color(0xFF26355A).copy(alpha = 0.66f), Color(0xFF16213C).copy(alpha = 0.54f), Color(0xFF1A2745).copy(alpha = 0.60f))
            else listOf(Color.White.copy(alpha = 0.62f), Color(0xFFF3F6FF).copy(alpha = 0.30f), Color(0xFFDCE7FF).copy(alpha = 0.42f))
        ), shape)
    .clip(shape)
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = if (Sanatan.dark) 0.12f else 0.55f), Color.Transparent),
                center = Offset(size.width * 0.18f, 0f), radius = size.width * 0.75f,
            ),
        )
    }
    .border(1.2.dp, Sanatan.GlassEdge, shape)

/**
 * A soft, truly blurred glow painted only outside a rounded card, so there are no rings or edges.
 * The blur needs Android 9 (hardware blur); older phones simply show no glow.
 */
fun androidx.compose.ui.Modifier.softGlow(color: () -> Color, corner: androidx.compose.ui.unit.Dp = 24.dp): androidx.compose.ui.Modifier =
    this.drawWithCache {
        val r = corner.toPx()
        val outline = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(r)))
        }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color().toArgb()
            if (android.os.Build.VERSION.SDK_INT >= 28) maskFilter = android.graphics.BlurMaskFilter(30.dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val grow = 4.dp.toPx(); val lift = 6.dp.toPx()
        onDrawBehind {
            if (android.os.Build.VERSION.SDK_INT >= 28) clipPath(outline, androidx.compose.ui.graphics.ClipOp.Difference) {
                drawIntoCanvas { it.nativeCanvas.drawRoundRect(-grow, -grow + lift, size.width + grow, size.height + grow + lift, r + grow, r + grow, paint) }
            }
        }
    }

/**
 * Fades the top few dp of a scrolling area. Without it the scroll area cuts card glows and scrolled
 * cards off in a hard line under the title bar. Put it before verticalScroll, or on a LazyColumn.
 */
fun androidx.compose.ui.Modifier.softTopEdge(): androidx.compose.ui.Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val h = 16.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = h),
            size = androidx.compose.ui.geometry.Size(size.width, h), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }
