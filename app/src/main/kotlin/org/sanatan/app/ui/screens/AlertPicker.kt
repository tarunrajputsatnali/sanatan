package org.sanatan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import org.sanatan.app.data.AlertStyle
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.ui.LocalSettings
import org.sanatan.core.events.AlertTime
import kotlin.time.Clock
import org.sanatan.app.ui.Format
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.theme.Sanatan

/** Icon of each alert style: a bell for a reminder (notification), an alarm clock for an alarm. */
fun alertIcon(style: AlertStyle): ImageVector = if (style == AlertStyle.NOTIFY) Icons.Outlined.NotificationsNone else Icons.Outlined.Alarm

/** "13 Dec · 9:00 AM": the date and time of an alert for something on [anchor]. */
fun alertDateLabel(anchor: LocalDate, offset: Int, minutes: Int, f: Format): String =
    "${f.shortDate(AlertTime.dayFor(anchor, offset))} · ${clock(minutes, f)}"

/**
 * Date and time of an alert for something on [anchor] (an event's start or a festival's day). The date starts
 * as that day; the time stays empty until the user picks one. It is kept as days from [anchor], so a repeating
 * event or a yearly festival gets the same alert each time. [note] replaces the line shown under a repeating one.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AlertDateTimePicker(anchor: LocalDate, offset: Int, minutes: Int?, repeats: Boolean, note: String? = null, onChange: (offset: Int, minutes: Int?) -> Unit) {
    val f = LocalFormat.current
    val str = f.str
    val zone = TimeZone.of(LocalSettings.current.place.timeZone)
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    val day = AlertTime.dayFor(anchor, offset)
    PickRow(str.alertDate, "${f.num(day.day)} ${str.monthsGregorian[day.month.number - 1]} ${f.num(day.year)}", true) { pickingDate = true }
    Spacer(Modifier.height(8.dp))
    PickRow(str.alertTime, minutes?.let { clock(it, f) } ?: str.pickTime, minutes != null) { pickingTime = true }
    val passed = minutes != null && !repeats && AlertTime.at(anchor, offset, minutes, zone) <= Clock.System.now()
    val line = when {
        minutes == null -> str.pickTimeNote
        passed -> str.alertPassed
        repeats -> note ?: str.alertRepeats(f.shortDate(anchor))
        offset != 0 -> str.forDate(f.shortDate(anchor))
        else -> null
    }
    if (line != null) Text(line, style = MaterialTheme.typography.bodySmall, color = if (passed) Sanatan.Warn else Sanatan.Muted,
        modifier = Modifier.padding(top = 6.dp))
    if (pickingDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    val picked = kotlin.time.Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date
                    onChange(AlertTime.offsetFor(anchor, picked), minutes)
                }
                pickingDate = false
            }) { Text(str.ok) } },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text(str.cancel) } },
            colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = Sanatan.Card),
        ) { org.sanatan.app.ui.components.AppDatePicker(state) }
    }
    if (pickingTime) TimeDialog(minutes ?: 9 * 60, f.settings.use24h, onDismiss = { pickingTime = false }) { m ->
        pickingTime = false
        onChange(offset, m)
    }
}

/** A label with its value in a tappable pill; [set] is false while nothing has been chosen. */
@Composable
private fun PickRow(label: String, value: String, set: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
            modifier = Modifier.clip(shape).background(if (set) Sanatan.Blue50 else Color.Transparent)
                .border(1.dp, if (set) Color.Transparent else Sanatan.Blue600, shape)
                .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp))
    }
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
    /** The day this alert is for; for a series, its next one. */
    anchor: LocalDate,
    repeats: Boolean = true,
    note: String? = null,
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
                AlertDateTimePicker(anchor, off, min, repeats, note) { o, m -> off = o; min = m }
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
