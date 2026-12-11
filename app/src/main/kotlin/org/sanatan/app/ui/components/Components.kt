package org.sanatan.app.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import org.sanatan.app.ui.theme.Sanatan

val CardShape = RoundedCornerShape(18.dp)

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Background first, then the caller's insets padding, so the gradient runs under the status bar.
    Box(Modifier.fillMaxSize().background(Sanatan.page).then(modifier)) { content() }
}

@Composable
fun SCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.pressScale(press, 0.985f) else it }
            .clip(CardShape)
            .background(Sanatan.Card)
            .border(1.dp, Sanatan.Border, CardShape)
            .let { if (onClick != null) it.clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick) else it }
            .padding(padding),
        content = content,
    )
}

@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(CardShape).background(Sanatan.hero).padding(horizontal = 18.dp, vertical = 16.dp),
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
    val fill by animateFloatAsState(if (selected) 1f else 0f, Motion.medium(reduced), label = "chipFill")
    // [rose]: the soft pink used only for the cycle feature.
    val textColor by animateColorAsState(if (selected) Color.White else if (rose) RoseChip.Text else Sanatan.Blue700, Motion.medium(reduced), label = "chipText")
    Box(
        modifier
            .heightIn(min = 36.dp)
            .pressScale(press, 0.95f)
            .clip(shape)
            .background(if (rose) RoseChip.Bg else Sanatan.Card)
            .border(1.dp, (if (rose) RoseChip.Border else Sanatan.BorderStrong).copy(alpha = 1f - fill), shape)
            .drawBehind { if (fill > 0f) drawRect(if (rose) RoseChip.Fill else Sanatan.hero, alpha = fill) }
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = textColor, maxLines = 1)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, light: Boolean = false, onHero: Boolean = true) {
    val shape = RoundedCornerShape(22.dp)
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 44.dp)
            .pressScale(press, 0.96f)
            .clip(shape)
            .then(if (light) Modifier.background(if (onHero) Color.White else Sanatan.Card) else Modifier.background(Sanatan.hero))
            .clickable(interactionSource = press, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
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
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = org.sanatan.app.ui.LocalFormat.current.str.back, tint = Sanatan.Blue700) }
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
    val Text = Color(0xFFBE123C)
    val Bg = Color(0xFFFFF1F4)
    val Border = Color(0xFFFBCFDA)
    val Fill = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF472B6), Color(0xFFE11D48)))
}
