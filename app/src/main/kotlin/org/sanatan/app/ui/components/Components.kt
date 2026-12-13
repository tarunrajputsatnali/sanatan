package org.sanatan.app.ui.components

import androidx.lifecycle.repeatOnLifecycle
import org.sanatan.app.ui.theme.softGlow
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import org.sanatan.app.ui.LocalReducedMotion
import org.sanatan.app.ui.Motion
import org.sanatan.app.ui.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass

val CardShape = RoundedCornerShape(18.dp)

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Background first, then the caller's insets padding, so the gradient runs under the status bar.
    Box(Modifier.fillMaxSize().background(Sanatan.page).drawBehind { drawAurora() }.then(modifier)) { content() }
}

@Composable
fun SCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.pressScale(press, 0.985f) else it }
            .clip(CardShape)
            .glass(CardShape)
            .let { if (onClick != null) it.clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick) else it }
            .padding(padding),
        content = content,
    )
}

/**
 * A looping 0..1 clock for the small decorative motions (moving backgrounds, stickers), stepped 25 times
 * a second rather than at every screen refresh: they look the same and the phone draws far less.
 * Stops while the app is not in front.
 */
@Composable
internal fun loopClock(periodMs: Long): androidx.compose.runtime.State<Float> {
    val t = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(owner, periodMs) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                t.floatValue = (android.os.SystemClock.uptimeMillis() % periodMs) / periodMs.toFloat()
                kotlinx.coroutines.delay(40)
            }
        }
    }
    return t
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, ambient: Ambient? = null, content: @Composable ColumnScope.() -> Unit) {
    val reduced = LocalReducedMotion.current
    // Moving background on special days (snow, sparkles ...): a single loop value, read only while drawing.
    val loop = if (ambient != null && !reduced) loopClock(16000L) else null
    val shape = RoundedCornerShape(24.dp)
    // A gentle spring-in the first time the card appears.
    val enter = remember { androidx.compose.animation.core.Animatable(if (reduced) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (!reduced) enter.animateTo(1f, Motion.bouncy(false)) }
    Column(
        modifier.fillMaxWidth()
            // Soft blurred blue glow, only outside the card's edge.
            .softGlow({ if (Sanatan.dark) Color(0x383B82F6) else Color(0x803B82F6) })
            // Size changes animate inside the glow: a clip around the whole card would cut the glow into a square.
            .animateContentSize(Motion.medium(reduced))
            .clip(shape)
            .background(Sanatan.hero, alpha = if (Sanatan.dark) 0.84f else 0.88f)
            .drawBehind {
                // richer depth: an indigo bloom bottom-right, a bright sheen top-left, a warm sun glow low left
                drawRect(Brush.radialGradient(listOf(Color(0xFF6366F1).copy(alpha = 0.45f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width, size.height), radius = size.width * 0.8f))
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.12f, 0f), radius = size.width * 0.7f))
                drawRect(Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = 0.16f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(0f, size.height), radius = size.width * 0.55f))
            }
            .drawBehind { if (loop != null && ambient != null) drawAmbient(ambient, loop.value) }
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.25f))), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke(this)
    }
}

/** Label on the left, value on the right; [sub] below the value. */
@Composable
fun InfoRow(label: String, value: String, sub: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.width(110.dp))
        Column(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
    }
}

@Composable
fun Divider() { Box(Modifier.fillMaxWidth().height(1.dp).background(Sanatan.Border)) }

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, rose: Boolean = false) {
    val shape = RoundedCornerShape(18.dp)
    val reduced = LocalReducedMotion.current
    val press = remember { MutableInteractionSource() }
    // The blue fill fades in and out instead of switching, and the label colour follows.
    val fill by animateFloatAsState(if (selected) 1f else 0f, Motion.bouncy(reduced), label = "chipFill")
    // [rose]: the soft pink used only for the cycle feature.
    val textColor by animateColorAsState(if (selected) Color.White else if (rose) RoseChip.Text else Sanatan.Blue700, Motion.medium(reduced), label = "chipText")
    Box(
        modifier
            .heightIn(min = 44.dp)
            .pressScale(press, 0.95f)
            .clip(shape)
            .background(if (rose) RoseChip.Bg else Sanatan.Card)
            .border(1.dp, (if (rose) RoseChip.Border else Sanatan.BorderStrong).copy(alpha = (1f - fill).coerceIn(0f, 1f)), shape)
            .drawBehind { if (fill > 0f) drawRect(if (rose) RoseChip.Fill else Sanatan.hero, alpha = fill.coerceIn(0f, 1f)) }
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Two lines at most, so a long label wraps with large text instead of being cut off.
        Text(text, style = MaterialTheme.typography.labelLarge, color = textColor, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, light: Boolean = false, onHero: Boolean = true, enabled: Boolean = true) {
    val shape = RoundedCornerShape(22.dp)
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 44.dp)
            .pressScale(press, 0.96f)
            .clip(shape)
            .then(if (light) Modifier.background(if (onHero) Color.White else Sanatan.Card) else Modifier.background(Sanatan.hero))
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val c = if (light) (if (onHero) Color(0xFF1D4ED8) else Sanatan.Blue700) else Color.White
        if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = c, maxLines = 1, softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = org.sanatan.app.ui.LocalFormat.current.str.back, tint = Sanatan.Blue700) }
        } else Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun Loading(text: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Sanatan.Blue600, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 6.dp) { Box(Modifier.size(size).clip(CircleShape).background(color)) }

/** The Sanatan lotus mark from the design canvas. */
@Composable
fun LotusMark(size: Dp = 26.dp, color: Color = Sanatan.Blue400) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 26f
        fun p(block: Path.() -> Unit) = Path().apply(block)
        val stroke = Stroke(width = 1.4f * s)
        drawPath(p { moveTo(13 * s, 4 * s); cubicTo(15.6f * s, 7 * s, 15.6f * s, 12.5f * s, 13 * s, 16 * s); cubicTo(10.4f * s, 12.5f * s, 10.4f * s, 7 * s, 13 * s, 4 * s) }, color, style = stroke)
        drawPath(p { moveTo(13 * s, 16 * s); cubicTo(11.5f * s, 12.2f * s, 8 * s, 9.8f * s, 4.5f * s, 9.7f * s); cubicTo(5.1f * s, 13.5f * s, 8.5f * s, 16.3f * s, 13 * s, 16 * s) }, color, style = stroke)
        drawPath(p { moveTo(13 * s, 16 * s); cubicTo(14.5f * s, 12.2f * s, 18 * s, 9.8f * s, 21.5f * s, 9.7f * s); cubicTo(20.9f * s, 13.5f * s, 17.5f * s, 16.3f * s, 13 * s, 16 * s) }, color, style = stroke)
        drawLine(color, androidx.compose.ui.geometry.Offset(5 * s, 20 * s), androidx.compose.ui.geometry.Offset(21 * s, 20 * s), strokeWidth = 1.4f * s)
    }
}

/** A light placeholder block shown while data fills in (instead of a "Calculating…" screen). */
@Composable
fun SkeletonBar(width: Float = 1f, height: Dp = 14.dp, color: Color = Sanatan.Border) {
    // A slow, soft pulse says "loading" without a spinner; still when the phone asks for no animations.
    val reduced = LocalReducedMotion.current
    val alpha = if (reduced) 1f else {
        val t = rememberInfiniteTransition(label = "skeleton")
        t.animateFloat(1f, 0.55f, infiniteRepeatable(tween(900, easing = Motion.Standard), RepeatMode.Reverse), label = "pulse").value
    }
    Box(Modifier.fillMaxWidth(width).height(height).graphicsLayer { this.alpha = alpha }.clip(RoundedCornerShape(7.dp)).background(color))
}

/** Placeholder cards with a few grey lines. */
@Composable
fun SkeletonCards(cards: Int = 3, lines: Int = 2) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
        repeat(cards) {
            SCard {
                SkeletonBar(0.55f, 16.dp)
                repeat(lines - 1) { Spacer(Modifier.height(10.dp)); SkeletonBar(0.85f, 12.dp) }
            }
        }
    }
}

/** Colours of the pink Cycle chip. */
private object RoseChip {
    // Orchid, matching the cycle pages.
    val Text get() = if (Sanatan.dark) Color(0xFFDCC8FF) else Color(0xFF51308F)
    val Bg get() = if (Sanatan.dark) Color(0xFF221B42) else Color(0xFFF4EEFC)
    val Border get() = if (Sanatan.dark) Color(0xFF4B3A8A) else Color(0xFFD9C8F2)
    val Fill = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF4C2A9A), Color(0xFF7C4DCB)))
}


/**
 * A soft "aurora" over the page gradient: blurred blue, indigo and violet light from the corners, with a faint cyan
 * glow low on the page. Very low opacity, so cards and text keep their contrast, and smooth radial fades avoid banding.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAurora() {
    val dark = Sanatan.dark
    fun glow(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) = drawCircle(
        androidx.compose.ui.graphics.Brush.radialGradient(
            0f to color.copy(alpha = alpha), 0.45f to color.copy(alpha = alpha * 0.45f), 0.8f to color.copy(alpha = alpha * 0.10f), 1f to Color.Transparent,
            center = androidx.compose.ui.geometry.Offset(cx, cy), radius = r,
        ),
        radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy),
    )
    val w = size.width; val h = size.height
    if (dark) {
        glow(Color(0xFF4F46E5), 0.34f, w * 0.95f, h * 0.02f, w * 0.95f)   // indigo, top right
        glow(Color(0xFF2563EB), 0.26f, w * 0.0f, h * 0.18f, w * 0.85f)    // blue, left
        glow(Color(0xFF7C3AED), 0.20f, w * 0.85f, h * 0.62f, w * 0.9f)    // violet, lower right
        glow(Color(0xFF06B6D4), 0.10f, w * 0.05f, h * 0.98f, w * 0.9f)    // cyan, bottom left
    } else {
        glow(Color(0xFFA78BFA), 0.38f, w * 0.95f, h * 0.0f, w * 0.95f)    // violet, top right
        glow(Color(0xFF60A5FA), 0.34f, w * 0.0f, h * 0.16f, w * 0.85f)    // blue, left
        glow(Color(0xFF818CF8), 0.22f, w * 0.85f, h * 0.64f, w * 0.9f)    // indigo, lower right
        glow(Color(0xFF67E8F9), 0.20f, w * 0.05f, h * 0.98f, w * 0.9f)    // cyan, bottom left
    }
}

/** Explanatory text under a title or at the foot of a card: small, with room between the lines. */
val androidx.compose.material3.Typography.caption get() = bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp)

/**
 * The quiet action button: a tinted fill and hairline edge, 48 dp tall, the same wherever it is used.
 * The label may wrap to two lines (Hindi, large text) rather than being cut.
 */
@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, tint: Color = Sanatan.Blue700, enabled: Boolean = true) {
    val shape = RoundedCornerShape(14.dp)
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 48.dp)
            .pressScale(press, 0.96f)
            .clip(shape)
            .background(tint.copy(alpha = 0.09f))
            .border(1.dp, tint.copy(alpha = 0.3f), shape)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/**
 * The app's date picker. The theme's text styles carry their own colour, which would override the picker's:
 * the chosen day would be dark on blue, and days that cannot be picked would not look faded.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppDatePicker(state: androidx.compose.material3.DatePickerState) {
    val t = androidx.compose.material3.MaterialTheme.typography
    fun androidx.compose.ui.text.TextStyle.plain() = copy(color = androidx.compose.ui.graphics.Color.Unspecified)
    androidx.compose.material3.MaterialTheme(typography = t.copy(
        bodyLarge = t.bodyLarge.plain(), bodyMedium = t.bodyMedium.plain(), bodySmall = t.bodySmall.plain(),
        labelLarge = t.labelLarge.plain(), labelMedium = t.labelMedium.plain(), titleSmall = t.titleSmall.plain(),
    )) {
        // MaterialTheme merges into the text style already in force, so its colour has to be cleared here as well.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.plain(),
        ) {
            androidx.compose.material3.DatePicker(state = state, colors = androidx.compose.material3.DatePickerDefaults.colors(
                containerColor = Sanatan.Card, selectedDayContentColor = androidx.compose.ui.graphics.Color.White,
                dayContentColor = Sanatan.Text, disabledDayContentColor = Sanatan.Muted.copy(alpha = 0.4f),
            ))
        }
    }
}
