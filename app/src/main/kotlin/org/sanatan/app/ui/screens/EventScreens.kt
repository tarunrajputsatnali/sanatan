package org.sanatan.app.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import org.sanatan.app.ui.components.Chip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.data.EventLead
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.core.events.Repeat
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import java.util.UUID

/** Saves a date across rotation and process death. */
val LocalDateSaver = androidx.compose.runtime.saveable.Saver<LocalDate, String>({ it.toString() }, { LocalDate.parse(it) })

private fun LocalDate.toPickerMillis() = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
private fun pickerDate(ms: Long) = kotlin.time.Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.UTC).date

/** Saves an event alert across rotation: "offset,minutes", or "" for none. */
private val AlertSaver = androidx.compose.runtime.saveable.Saver<org.sanatan.app.data.EventAlert?, String>(
    { it?.let { a -> "${a.offset},${a.minutes}" } ?: "" },
    { v -> v.split(',').takeIf { it.size == 2 }?.let { org.sanatan.app.data.EventAlert(it[0].toInt(), it[1].toInt()) } },
)

/**
 * Add Event (from the + button, or a day on the Calendar) or edit one: Event name *, Date *, Repeat, notes, then
 * "Reminder & Alarm": Set Reminder and Set Alarm, both collapsed and empty until chosen. At least one is required.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EventEditScreen(nav: NavController, eventId: String?, startDate: LocalDate?) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val str = f.str
    val scope = rememberCoroutineScope()
    val fallback = startDate ?: LocalDate(2026, 1, 1)

    // Saveable, so typing survives rotation and the app being sent to the background.
    var loaded by rememberSaveable { mutableStateOf(eventId == null) }
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(fallback) }
    var repeat by rememberSaveable { mutableStateOf(Repeat.NEVER) }
    var notes by rememberSaveable { mutableStateOf("") }
    // Reminder (a notification) and alarm (rings): empty until the user picks Before / On the day / After.
    var reminder by rememberSaveable(stateSaver = AlertSaver) { mutableStateOf<org.sanatan.app.data.EventAlert?>(null) }
    var alarm by rememberSaveable(stateSaver = AlertSaver) { mutableStateOf<org.sanatan.app.data.EventAlert?>(null) }
    var reminderOpen by rememberSaveable { mutableStateOf(false) }
    var alarmOpen by rememberSaveable { mutableStateOf(false) }
    var alertError by rememberSaveable { mutableStateOf(false) }
    // A new event keeps one id from the first Save, so a double tap cannot add it twice.
    val eventKey = rememberSaveable { eventId ?: UUID.randomUUID().toString() }
    var existing by remember { mutableStateOf<PersonalEvent?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(eventId) {
        if (eventId == null) return@LaunchedEffect
        val e = a.events.current().firstOrNull { it.id == eventId }
        if (e != null) {
            existing = e
            if (!loaded) {
                // Older events had one alert (a notification or an alarm); it opens as the matching field.
                name = e.name; date = e.start; repeat = e.repeat; notes = e.notes
                reminder = e.alertOf(AlertStyle.NOTIFY)?.let { it.copy(offset = it.offset.coerceIn(org.sanatan.core.events.AlertTime.OFFSETS)) }
                alarm = e.alertOf(AlertStyle.REMIND)?.let { it.copy(offset = it.offset.coerceIn(org.sanatan.core.events.AlertTime.OFFSETS)) }
            }
        }
        loaded = true
    }

    var picking by remember { mutableStateOf(false) }
    var repeatOpen by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        if (saving) return
        if (name.isBlank()) { nameError = true; scope.launch { scroll.animateScrollTo(0) }; return }
        if (reminder == null && alarm == null) {
            alertError = true; reminderOpen = true
            scope.launch { scroll.animateScrollTo(scroll.maxValue) }
            return
        }
        val first = alarm ?: reminder!!
        val e = PersonalEvent(
            id = existing?.id ?: eventKey, name = name.trim(), date = date.toString(),
            // The time of day was dropped from the form: older events keep theirs, new ones are all day.
            allDay = existing?.allDay ?: true, minutes = existing?.minutes ?: 0,
            repeat = repeat, notes = notes.trim(), remind = true,
            lead = when { first.offset == 0 -> EventLead.ON_DAY; first.offset == -1 -> EventLead.DAY_BEFORE; else -> EventLead.SPECIFIC },
            remindMinutes = first.minutes, remindOffsetDays = -first.offset,
            style = if (alarm != null) AlertStyle.REMIND else AlertStyle.NOTIFY,
            reminder = reminder, alarm = alarm, alertsV2 = true,
        )
        saving = true
        fun store() = scope.launch {
            a.events.upsert(e)
            ReminderScheduler.reschedule(ctx)
            nav.popBackStack()
        }
        // With notifications off on the phone, ask first. Declined still saves: the Reminders tab then shows what to turn on.
        AlertGate.ensure(ctx, alarm = alarm != null, onDeclined = { store() }) { store() }
    }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().padding(bottom = org.sanatan.app.ui.LocalBarSpace.current)) {
            TopBar(if (eventId == null) str.addEventShort else str.editEvent, onBack = { nav.back() }) {
                if (existing != null) IconButton(onClick = { confirmDelete = true }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Delete, str.delete, tint = Sanatan.Sunday)
                }
            }
            if (!loaded) return@Column
            // imePadding keeps the field being typed in above the keyboard.
            Column(Modifier.weight(1f).imePadding().verticalScroll(scroll).padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; nameError = false }, singleLine = true,
                    label = { Text(str.eventName) }, placeholder = { Text(str.eventNameHint) },
                    isError = nameError, supportingText = if (nameError) ({ Text(str.eventNameMissing) }) else null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Sanatan.Card, unfocusedContainerColor = Sanatan.Card,
                        unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )

                Spacer(Modifier.height(12.dp))
                SCard {
                    ValueRow(str.eventDate, "${f.num(date.day)} ${str.monthsGregorian[date.month.number - 1]} ${f.num(date.year)}") { picking = true }
                }

                SectionTitle(str.eventAlert)
                SCard(padding = 0.dp) {
                    AlertField(AlertStyle.NOTIFY, str.setReminder, reminder, reminderOpen, { reminderOpen = !reminderOpen },
                        onChange = { reminder = it; alertError = false }, defaultMinutes = 9 * 60)
                    Divider()
                    AlertField(AlertStyle.REMIND, str.setAlarm, alarm, alarmOpen, { alarmOpen = !alarmOpen },
                        onChange = { alarm = it; alertError = false }, defaultMinutes = 8 * 60)
                }
                if (alertError) Text(str.pleaseSetAlert, style = MaterialTheme.typography.bodySmall, color = Sanatan.Sunday,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp))


                Spacer(Modifier.height(16.dp))
                // One tappable field showing the choice; it opens a sheet listing every option.
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.Card)
                        .border(1.dp, Sanatan.Border, RoundedCornerShape(14.dp))
                        .clickable { repeatOpen = true }.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(str.whenToRepeat, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(if (repeat == Repeat.NEVER) str.repeatNever else str.repeatShort(repeat),
                        style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
                    androidx.compose.material3.Icon(Icons.Outlined.ExpandMore, null, tint = Sanatan.Blue600, modifier = Modifier.padding(start = 6.dp))
                }
                val repeatNote = str.repeatDetail(repeat, f.weekday(date), f.num(date.day),
                    "${f.num(date.day)} ${str.monthsGregorian[date.month.number - 1]}").ifEmpty { null }
                if (repeatNote != null) Text(repeatNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(start = 4.dp, top = 6.dp))

                OutlinedTextField(
                    value = notes, onValueChange = { notes = it.take(500) }, minLines = 1, maxLines = 4,
                    label = { Text(str.eventNotes) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Sanatan.Card, unfocusedContainerColor = Sanatan.Card,
                        unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
            // Save stays at the bottom, always in view.
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                PrimaryButton(str.save, onClick = { save() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (repeatOpen) androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = { repeatOpen = false }, containerColor = Sanatan.GlassSheet,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(str.whenToRepeat, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        for (r in listOf(Repeat.NEVER, Repeat.DAILY, Repeat.WEEKDAYS, Repeat.WEEKLY, Repeat.BIWEEKLY, Repeat.MONTHLY, Repeat.QUARTERLY, Repeat.HALF_YEARLY, Repeat.YEARLY)) {
            Row(
                Modifier.fillMaxWidth().clickable { repeat = r; repeatOpen = false }.padding(horizontal = 20.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (r == Repeat.NEVER) str.repeatNever else str.repeatShort(r), style = MaterialTheme.typography.bodyLarge,
                    color = if (r == repeat) Sanatan.Blue700 else Color.Unspecified,
                    fontWeight = if (r == repeat) androidx.compose.ui.text.font.FontWeight.SemiBold else null, modifier = Modifier.weight(1f))
                if (r == repeat) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Check, null, tint = Sanatan.Blue600)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { ms -> date = pickerDate(ms) }
                picking = false
            }) { Text(str.ok) } },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(str.cancel) } },
            colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = Sanatan.Card),
        ) { DatePicker(state = state) }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(str.deleteEventTitle) },
        text = { Text(name) },
        confirmButton = { TextButton(onClick = {
            confirmDelete = false
            val id = existing?.id ?: return@TextButton
            if (saving) return@TextButton
            saving = true
            scope.launch { a.events.remove(id); ReminderScheduler.reschedule(ctx); nav.popBackStack() }
        }) { Text(str.delete, color = Sanatan.Sunday) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(str.cancel) } },
        containerColor = Sanatan.Card,
    )
}

/**
 * One collapsible field of "Reminder & Alarm": a header (icon, "Set Reminder" or "Set Alarm", what is set) that opens
 * Before / On the day / After, the number of days and the time. Empty until a choice is made; Clear empties it again.
 */
@Composable
private fun AlertField(
    style: AlertStyle, title: String, value: org.sanatan.app.data.EventAlert?, open: Boolean, onToggle: () -> Unit,
    onChange: (org.sanatan.app.data.EventAlert?) -> Unit, defaultMinutes: Int,
) {
    val f = LocalFormat.current
    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    val angle by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, org.sanatan.app.ui.Motion.medium(reduced), label = "alertChevron")
    val alarm = style == AlertStyle.REMIND
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        org.sanatan.app.ui.components.IconBadge(alertIcon(style), if (alarm) Color.White else Sanatan.Blue700,
            if (alarm) Color(0xFF1D4ED8) else Sanatan.Blue50, 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (value != null) Text(alertWhenLabel(value.offset, value.minutes, f), style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue700)
        }
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.ExpandMore, null, tint = Sanatan.Blue600,
            modifier = Modifier.graphicsLayer { rotationZ = angle })
    }
    androidx.compose.animation.AnimatedVisibility(open, enter = org.sanatan.app.ui.components.expandSection(reduced), exit = org.sanatan.app.ui.components.collapseSection(reduced)) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
            Text(if (alarm) f.str.remindMeNote else f.str.notifyMeNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            Spacer(Modifier.height(10.dp))
            AlertWhenPicker(value?.offset, value?.minutes ?: defaultMinutes, { o, m -> onChange(org.sanatan.app.data.EventAlert(o, m)) }, showLabel = false)
            if (value != null) TextButton(onClick = { onChange(null) }, modifier = Modifier.padding(top = 4.dp)) { Text(f.str.clear, color = Sanatan.Sunday) }
        }
    }
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Sanatan.Blue50).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp))
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    // On a narrow screen or with large text the value drops under the label instead of squeezing it into a column.
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Pill(value, onClick)
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, trailing: String? = null, onTrailing: () -> Unit = {}, onSelect: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onSelect), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect, colors = RadioButtonDefaults.colors(selectedColor = Sanatan.Blue600))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (trailing != null) Pill(trailing, onTrailing)
    }
}

/** A personal event as a row: used on Today and day screens. */
@Composable
fun PersonalEventList(nav: NavController, events: List<PersonalEvent>) {
    val f = LocalFormat.current
    SCard(padding = 0.dp) {
        events.forEachIndexed { i, e ->
            if (i > 0) Divider()
            Row(
                Modifier.fillMaxWidth().clickable { nav.go(org.sanatan.app.ui.Routes.editEvent(e.id)) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                org.sanatan.app.ui.components.IconBadge(Icons.Outlined.Event, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = MaterialTheme.typography.titleSmall)
                    if (!e.allDay) Text(clock(e.minutes, f), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    if (e.notes.isNotBlank()) Text(e.notes.trim(), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Every personal event of the year and the next 12 months, by date, repeats expanded. */
@Composable
fun MyEventsList(nav: NavController, query: String, today: LocalDate) {
    val a = app()
    val f = LocalFormat.current
    val str = f.str
    val events by a.events.events.collectAsStateWithLifecycle<List<PersonalEvent>?>(initialValue = null)
    val all = events ?: return
    val from = LocalDate(today.year, 1, 1)
    val to = today.plus(DatePeriod(years = 1))
    val rows = remember(all, query, today) {
        val q = query.trim().lowercase()
        all.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.notes.lowercase().contains(q) }
            .flatMap { e -> e.occurrences(from, to).map { e to it } }
            .sortedWith(compareBy({ it.second }, { if (it.first.allDay) -1 else it.first.minutes }))
    }
    if (all.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            org.sanatan.app.ui.components.IconBadge(Icons.Outlined.Event, size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(str.noEvents, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(str.noEventsNote, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PrimaryButton(str.addEvent, onClick = { nav.go(org.sanatan.app.ui.Routes.addEvent(today)) })
        }
        return
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
        item(key = "top") {
            // The Add button shows only in the empty state; the + in the bottom bar adds events otherwise.
            Text(str.eventCount(all.size), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted, modifier = Modifier.padding(bottom = 4.dp))
        }
        for ((ym, group) in rows.groupBy { it.second.year * 100 + it.second.month.number }) {
            item(key = "h$ym") {
                Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            }
            items(group, key = { "${it.first.id}@${it.second}" }) { (e, d) -> EventRow(nav, e, d, today, Modifier.animateItem()) }
        }
        if (rows.isEmpty()) item(key = "none") {
            Text(str.noEvents, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

/** One dated personal event, as a tile. */
@Composable
internal fun EventRow(nav: NavController, e: PersonalEvent, d: LocalDate, today: LocalDate, modifier: Modifier = Modifier) {
    val f = LocalFormat.current
    val str = f.str
                val shape = RoundedCornerShape(14.dp)
                Row(
                    modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(Sanatan.Card)
                        .border(1.dp, Sanatan.Border, shape)
                        .clickable { nav.go(org.sanatan.app.ui.Routes.editEvent(e.id)) }
                        .padding(12.dp).then(if (d < today) Modifier.alpha(0.6f) else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier.width(48.dp).clip(RoundedCornerShape(10.dp)).background(Sanatan.Blue50).padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(f.num(d.day), style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue900)
                        Text(str.weekdaysShort[d.dayOfWeek.isoDayNumber % 7], style = MaterialTheme.typography.labelSmall, color = Sanatan.Blue700,
                            maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        val sub = listOfNotNull(
                            if (e.allDay) null else clock(e.minutes, f),
                            str.repeatShort(e.repeat).ifEmpty { null },
                            e.notes.trim().lineSequence().firstOrNull()?.ifEmpty { null },
                        ).joinToString(" · ")
                        if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
}
