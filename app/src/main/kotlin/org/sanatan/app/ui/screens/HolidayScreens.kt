package org.sanatan.app.ui.screens

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.sanatan.app.ui.theme.softTopEdge
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.FlightTakeoff
import org.sanatan.app.ui.components.caption
import org.sanatan.app.ui.components.SoftButton
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.ui.semantics.Role
import org.sanatan.core.festival.SaturdayRule
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.data.CustomHoliday
import org.sanatan.app.ui.LocalBarSpace
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.app
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.todayIn

/** One weekday in the weekly-off row: filled when it is a day off. */
@Composable
private fun DayToggle(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(shape)
            .then(if (on) Modifier.background(Sanatan.hero) else Modifier.background(Sanatan.Card))
            .border(1.dp, if (on) Color.Transparent else Sanatan.BorderStrong, shape)
            .toggleable(value = on, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else Sanatan.Blue700, maxLines = 1, softWrap = false)
    }
}

private fun LocalDate.toPickerMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
private fun pickerDate(ms: Long) = kotlin.time.Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date

/** Settings > Holiday settings: the weekly days off and the user's own holidays. */
@Composable
fun HolidaySettingsScreen(nav: NavController) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    val today = todayIn(s.place.timeZone)
    // The id of the holiday in the editor; "" is a new one.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<CustomHoliday?>(null) }
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.holidaySettings, onBack = { nav.back() })
            Column(Modifier.fillMaxSize().softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + LocalBarSpace.current)) {
                SCard(Modifier.padding(top = 4.dp).riseIn(0), onClick = { nav.go(Routes.SUGGESTED_LEAVES) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HolidayBadge(Icons.Rounded.FlightTakeoff, HolidayTint.Leaves)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(f.str.suggestedLeaves, style = MaterialTheme.typography.titleSmall)
                            Text(f.str.suggestedLeavesNote, style = MaterialTheme.typography.caption, color = Sanatan.Muted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Sanatan.Muted)
                    }
                }
                Column(Modifier.riseIn(0)) {
                    SectionTitle(f.str.weeklyHolidays)
                    SCard {
                        DayOffRow(Icons.Rounded.LocalCafe, HolidayTint.Saturday, f.str.saturdayHoliday, s.saturdays != SaturdayRule.OFF) {
                            scope.launch { a.settings.setSaturdays(if (it) SaturdayRule.ALL else SaturdayRule.OFF) }
                        }
                        // Which Saturdays, shown while Saturdays count at all. Indented to line up with the labels.
                        if (s.saturdays != SaturdayRule.OFF) Column(Modifier.fillMaxWidth().selectableGroup().padding(bottom = 4.dp)) {
                            for ((rule, label) in listOf(SaturdayRule.ALL to f.str.allSaturdays,
                                SaturdayRule.SECOND_AND_FOURTH to f.str.secondFourthSaturdays, SaturdayRule.SECOND_ONLY to f.str.secondSaturday)) {
                                val on = s.saturdays == rule
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 52.dp).clip(RoundedCornerShape(12.dp))
                                        .selectable(selected = on, role = Role.RadioButton) { scope.launch { a.settings.setSaturdays(rule) } }
                                        .heightIn(min = 44.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = on, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Sanatan.Blue600))
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Divider()
                        DayOffRow(Icons.Rounded.WbSunny, HolidayTint.Sunday, f.str.sundayHoliday, s.sundayHoliday) { scope.launch { a.settings.setSundayHoliday(it) } }
                        Divider()
                        // Laid out like the switch rows above: badge, then the label with its hint.
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            HolidayBadge(Icons.Rounded.EventRepeat, HolidayTint.Weekly)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.str.otherWeeklyOff, style = MaterialTheme.typography.titleSmall)
                                Text(f.str.otherWeeklyOffNote, style = MaterialTheme.typography.caption, color = Sanatan.Muted)
                            }
                        }
                        // Monday to Friday in five equal parts; Saturday and Sunday have their own switches above.
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (i in 1..5) {
                                val day = DayOfWeek(i)
                                val on = day in s.weeklyOff
                                DayToggle(f.str.weekdaysShort[i], on, Modifier.weight(1f)) { scope.launch { a.settings.setWeeklyOff(day, !on) } }
                            }
                        }
                    }
                }
                Column(Modifier.riseIn(1)) {
                    SectionTitle(f.str.myHolidays)
                    SCard {
                        // Yearly ones first by their day in the year, then single dates in order.
                        val list = s.customHolidays.sortedWith(compareBy<CustomHoliday> { !it.yearly }.thenBy { if (it.yearly) it.date.substring(5) else it.date })
                        if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            HolidayBadge(Icons.Rounded.Celebration, HolidayTint.Own, 52.dp)
                            Text(f.str.noHolidaysYet, style = MaterialTheme.typography.caption, color = Sanatan.Muted, textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 12.dp, start = 8.dp, end = 8.dp))
                        }
                        list.forEachIndexed { i, h ->
                            if (i > 0) Divider()
                            Row(Modifier.fillMaxWidth().clickable { editing = h.id }.heightIn(min = 60.dp).padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                HolidayBadge(Icons.Rounded.Celebration, HolidayTint.Own)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(h.name, style = MaterialTheme.typography.titleSmall)
                                    Text(if (h.yearly) "${f.shortDate(h.day)} · ${f.str.everyYear}" else f.longDate(h.day),
                                        style = MaterialTheme.typography.caption, color = Sanatan.Muted)
                                }
                                IconButton(onClick = { editing = h.id }) { Icon(Icons.Rounded.Edit, f.str.edit, tint = Sanatan.Blue600) }
                                IconButton(onClick = { deleting = h }) { Icon(Icons.Rounded.Delete, f.str.delete, tint = Sanatan.Muted) }
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                            SoftButton(f.str.addHoliday, { editing = "" }, icon = Icons.Rounded.Add)
                        }
                    }
                }
                Text(f.str.holidayNote + " " + f.str.holidaySource, style = MaterialTheme.typography.caption, color = Sanatan.Muted,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp))
            }
        }
    }
    editing?.let { id ->
        HolidayEditor(s.customHolidays.firstOrNull { it.id == id }, today, onDismiss = { editing = null }) { h ->
            editing = null
            scope.launch { a.settings.saveHoliday(h) }
        }
    }
    deleting?.let { h ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(f.str.deleteHoliday) },
            text = { Text(h.name) },
            confirmButton = { TextButton(onClick = { deleting = null; scope.launch { a.settings.deleteHoliday(h.id) } }) { Text(f.str.delete) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(f.str.cancel) } },
            containerColor = Sanatan.Card,
        )
    }
}

/** One colour for each setting on this page, so they can be told apart at a glance. */
private object HolidayTint {
    val Leaves = Color(0xFF0D9488)
    val Saturday = Color(0xFF8B5CF6)
    val Sunday = Color(0xFFF59E0B)
    val Weekly = Color(0xFF3B82F6)
    val Own = Color(0xFFEC4899)
}

@Composable
private fun HolidayBadge(icon: ImageVector, colour: Color, size: Dp = 40.dp) = IconBadge(icon, colour, colour.copy(alpha = 0.14f), size)

/** A weekend switch: badge, label, switch. */
@Composable
private fun DayOffRow(icon: ImageVector, colour: Color, label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        HolidayBadge(icon, colour)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = value, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = label }, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HolidayEditor(old: CustomHoliday?, today: LocalDate, onDismiss: () -> Unit, onSave: (CustomHoliday) -> Unit) {
    val f = LocalFormat.current
    var name by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(old?.date ?: today.toString()) }
    var yearly by rememberSaveable { mutableStateOf(old?.yearly ?: false) }
    var picking by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (old == null) f.str.addHoliday else f.str.editHoliday) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, singleLine = true, label = { Text(f.str.holidayName) },
                    placeholder = { Text(f.str.holidayNameHint) }, shape = RoundedCornerShape(14.dp))
                Row(Modifier.fillMaxWidth().clickable { picking = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = Sanatan.Blue600)
                    Spacer(Modifier.width(10.dp))
                    Text(f.longDate(LocalDate.parse(date)), style = MaterialTheme.typography.bodyLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.str.repeatYearly, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = yearly, onCheckedChange = { yearly = it }, modifier = Modifier.semantics { contentDescription = f.str.repeatYearly }, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(CustomHoliday(old?.id ?: java.util.UUID.randomUUID().toString(), name.trim(), date, yearly))
            }) { Text(f.str.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(f.str.cancel) } },
        containerColor = Sanatan.Card,
    )
    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(date).toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { date = pickerDate(it).toString() }
                picking = false
            }) { Text(f.str.ok) } },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(f.str.cancel) } },
            colors = DatePickerDefaults.colors(containerColor = Sanatan.Card),
        ) { org.sanatan.app.ui.components.AppDatePicker(state) }
    }
}
