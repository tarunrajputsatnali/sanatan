package org.sanatan.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalReducedMotion
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.collapseSection
import org.sanatan.app.ui.components.expandSection
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.events.AlertTime

/** Icon of each alert style: a bell for a reminder (notification), an alarm clock for an alarm. */
fun alertIcon(style: AlertStyle): ImageVector = if (style == AlertStyle.NOTIFY) Icons.Outlined.NotificationsNone else Icons.Outlined.Alarm

/** "1 day before · 7:00 PM", "On the day · 6:00 AM", "2 days after · 9:00 AM". [offset]: negative before. */
fun alertWhenLabel(offset: Int, minutes: Int, f: Format): String {
    val day = when {
        offset < 0 -> f.str.daysBefore(-offset, f.num(-offset))
        offset > 0 -> f.str.daysAfter(offset, f.num(offset))
        else -> f.str.alertOnDay
    }
    return "$day · ${clock(minutes, f)}"
}

/** Off / Reminder / Alarm, with one line saying what the chosen one does. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertStyleChoice(style: AlertStyle?, onChange: (AlertStyle?) -> Unit, allowOff: Boolean = true) {
    val str = LocalFormat.current.str
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowOff) Chip(str.off, style == null, { onChange(null) })
        Chip(str.reminderLabel, style == AlertStyle.NOTIFY, { onChange(AlertStyle.NOTIFY) })
        Chip(str.alarmLabel, style == AlertStyle.REMIND, { onChange(AlertStyle.REMIND) })
    }
    if (style != null) {
        Spacer(Modifier.height(6.dp))
        Text(if (style == AlertStyle.NOTIFY) str.notifyMeNote else str.remindMeNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
    }
}

/**
 * When an alert goes off: Before / On the day / After, how many days, and the time.
 * [offset] is negative before the day, positive after. The time stays empty until the user picks one.
 * [allowAfter] is false where "after" makes no sense (cycle). [showLabel] shows the small "When" heading.
 * [passedFor] is the day of a one-off occasion: a warning shows if the chosen moment is already gone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertWhenPicker(offset: Int, minutes: Int?, onChange: (offset: Int, minutes: Int?) -> Unit, allowAfter: Boolean = true, maxDays: Int = 30, showLabel: Boolean = true,
    passedFor: LocalDate? = null) {
    val f = LocalFormat.current
    val str = f.str
    var pickingTime by remember { mutableStateOf(false) }
    // The last number of days chosen, kept when switching between Before and After.
    var lastDays by remember { mutableIntStateOf(abs(offset).takeIf { it > 0 } ?: 1) }
    if (showLabel) {
        Text(str.alertWhen, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
        Spacer(Modifier.height(6.dp))
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(str.alertBefore, offset < 0, { onChange(-lastDays, minutes) })
        Chip(str.alertOnDay, offset == 0, { onChange(0, minutes) })
        if (allowAfter) Chip(str.alertAfter, offset > 0, { onChange(lastDays, minutes) })
    }
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(offset != 0, enter = expandSection(reduced), exit = collapseSection(reduced)) {
        val n = abs(offset).coerceAtLeast(1)
        val sign = if (offset < 0) -1 else 1
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallRound(Icons.Outlined.Remove, str.alertBefore, n > 1) { lastDays = n - 1; onChange(sign * (n - 1), minutes) }
            Text(if (sign < 0) str.daysBefore(n, f.num(n)) else str.daysAfter(n, f.num(n)),
                style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            SmallRound(Icons.Outlined.Add, str.alertAfter, n < maxDays) { lastDays = n + 1; onChange(sign * (n + 1), minutes) }
        }
    }
    Spacer(Modifier.height(12.dp))
    PickRow(str.alertTime, minutes?.let { clock(it, f) } ?: str.pickTime, minutes != null) { pickingTime = true }
    val zone = TimeZone.of(LocalSettings.current.place.timeZone)
    val passed = minutes != null && passedFor != null && AlertTime.at(passedFor, offset, minutes, zone) <= Clock.System.now()
    val line = if (minutes == null) str.pickTimeNote else if (passed) str.alertPassed else null
    if (line != null) Text(line, style = MaterialTheme.typography.bodySmall, color = if (passed) Sanatan.Warn else Sanatan.Muted,
        modifier = Modifier.padding(top = 6.dp))
    if (pickingTime) TimeDialog(minutes ?: 9 * 60, f.settings.use24h, onDismiss = { pickingTime = false }) { m ->
        pickingTime = false
        onChange(offset, m)
    }
}

@Composable
private fun SmallRound(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (enabled) Sanatan.Blue50 else Sanatan.Card)
            .border(1.dp, if (enabled) Sanatan.Blue50 else Sanatan.Border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) Sanatan.Blue700 else Sanatan.Border, modifier = Modifier.size(20.dp)) }
}

/** A label with its value in a tappable pill; [set] is false while nothing has been chosen. */
@Composable
internal fun PickRow(label: String, value: String, set: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
            modifier = Modifier.clip(shape).background(if (set) Sanatan.Blue50 else Color.Transparent)
                .border(1.dp, if (set) Color.Transparent else Sanatan.Blue600, shape)
                .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp))
    }
}

/**
 * Dialog to set or change one alert of a festival or vrat: style, day and time. [onRemove] shows a Remove button.
 */
@Composable
fun AlertEditDialog(
    title: String,
    style: AlertStyle,
    offset: Int,
    minutes: Int?,
    onDismiss: () -> Unit,
    onSave: (AlertStyle, Int, Int) -> Unit,
    onRemove: (() -> Unit)? = null,
    allowAfter: Boolean = true,
    maxDays: Int = 30,
    passedFor: LocalDate? = null,
) {
    val str = LocalFormat.current.str
    var st by remember { mutableStateOf(style) }
    var off by remember { mutableIntStateOf(offset) }
    var min by remember { mutableStateOf(minutes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                AlertStyleChoice(st, { if (it != null) st = it }, allowOff = false)
                Spacer(Modifier.height(16.dp))
                AlertWhenPicker(off, min, { o, m -> off = o; min = m }, allowAfter = allowAfter, maxDays = maxDays, passedFor = passedFor)
            }
        },
        confirmButton = { TextButton(onClick = { min?.let { onSave(st, off, it) } }, enabled = min != null) {
            Text(str.save, color = if (min != null) Sanatan.Blue700 else Sanatan.Muted.copy(alpha = 0.45f))
        } },
        dismissButton = {
            Row {
                if (onRemove != null) TextButton(onClick = onRemove) { Text(str.remove, color = Sanatan.Sunday) }
                TextButton(onClick = onDismiss) { Text(str.cancel) }
            }
        },
        containerColor = Sanatan.Card,
    )
}
