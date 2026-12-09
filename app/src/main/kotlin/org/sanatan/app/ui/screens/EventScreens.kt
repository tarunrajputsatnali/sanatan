package org.sanatan.app.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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

/** Create ([eventId] null, starting on [startDate]) or edit a personal event. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
    var allDay by rememberSaveable { mutableStateOf(true) }
    var minutes by rememberSaveable { mutableIntStateOf(9 * 60) }
    var repeat by rememberSaveable { mutableStateOf(Repeat.NEVER) }
    var notes by rememberSaveable { mutableStateOf("") }
    var remind by rememberSaveable { mutableStateOf(true) }
    var lead by rememberSaveable { mutableStateOf(EventLead.ON_DAY) }
    var dayBeforeMin by rememberSaveable { mutableIntStateOf(18 * 60) }
    var onDayMin by rememberSaveable { mutableIntStateOf(8 * 60) }
    var specificDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(fallback) }
    var specificMin by rememberSaveable { mutableIntStateOf(8 * 60) }
    var specificError by rememberSaveable { mutableStateOf(false) }
    // A new event keeps one id from the first Save, so a double tap cannot add it twice.
    val eventKey = rememberSaveable { eventId ?: UUID.randomUUID().toString() }
    var existing by remember { mutableStateOf<PersonalEvent?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(eventId) {
        if (eventId == null) return@LaunchedEffect
        val e = a.events.current().firstOrNull { it.id == eventId }
        if (e != null) {
            existing = e
            if (!loaded) {
                name = e.name; date = e.start; allDay = e.allDay; minutes = e.minutes; repeat = e.repeat; notes = e.notes
                remind = e.remind; lead = e.lead
                when (e.lead) {
                    EventLead.DAY_BEFORE -> dayBeforeMin = e.remindMinutes
                    EventLead.ON_DAY -> onDayMin = e.remindMinutes
                    EventLead.SPECIFIC -> { specificMin = e.remindMinutes; specificDate = e.start.minus(DatePeriod(days = e.remindOffsetDays)) }
                }
            }
        }
        loaded = true
    }

    // 0 event date, 1 event time, 2 day-before time, 3 on-the-day time, 4 specific date, 5 specific time
    var picking by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        if (saving) return
        if (name.isBlank()) { nameError = true; return }
        // A reminder after the event never rings in time: ask for a day on or before it.
        if (remind && lead == EventLead.SPECIFIC && specificDate > date) { specificError = true; return }
        val (offset, rmin) = when (lead) {
            EventLead.DAY_BEFORE -> 1 to dayBeforeMin
            EventLead.ON_DAY -> 0 to onDayMin
            EventLead.SPECIFIC -> specificDate.daysUntil(date) to specificMin
        }
        val e = PersonalEvent(
            id = existing?.id ?: eventKey, name = name.trim(), date = date.toString(),
            allDay = allDay, minutes = minutes, repeat = repeat, notes = notes.trim(), remind = remind, lead = lead,
            remindMinutes = rmin, remindOffsetDays = offset,
        )
        saving = true
        scope.launch {
            a.events.upsert(e)
            if (remind) requestNotificationPermission(ctx)
            ReminderScheduler.reschedule(ctx)
            nav.popBackStack()
        }
    }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(if (eventId == null) str.newEvent else str.editEvent, onBack = { nav.back() }) {
                if (existing != null) IconButton(onClick = { confirmDelete = true }) {
                    androidx.compose.material3.Icon(Icons.Outlined.Delete, str.delete, tint = Sanatan.Sunday)
                }
            }
            if (!loaded) return@Column
            // imePadding keeps the field being typed in above the keyboard.
            Column(Modifier.weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; nameError = false }, singleLine = true,
                    label = { Text(str.eventName) }, placeholder = { Text(str.eventNameHint) },
                    isError = nameError, supportingText = if (nameError) ({ Text(str.eventNameMissing) }) else null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )

                SectionTitle(str.eventDate)
                SCard {
                    ValueRow(str.eventDate, "${f.num(date.day)} ${str.monthsGregorian[date.month.number - 1]} ${f.num(date.year)}") { picking = 0 }
                    Divider()
                    ChoiceRow(str.wholeDay, allDay) { allDay = true }
                    ChoiceRow(str.specificTime, !allDay, trailing = if (!allDay) clock(minutes, f) else null,
                        onTrailing = { picking = 1 }) { allDay = false; picking = 1 }
                }

                SectionTitle(str.whenToRepeat)
                SCard {
                    ChoiceRow(str.repeatNever, repeat == Repeat.NEVER) { repeat = Repeat.NEVER }
                    ChoiceRow(str.repeatWeekly(f.weekday(date)), repeat == Repeat.WEEKLY) { repeat = Repeat.WEEKLY }
                    ChoiceRow(str.repeatMonthly(f.num(date.day)), repeat == Repeat.MONTHLY) { repeat = Repeat.MONTHLY }
                    ChoiceRow(str.repeatYearly("${f.num(date.day)} ${str.monthsGregorian[date.month.number - 1]}"), repeat == Repeat.YEARLY) { repeat = Repeat.YEARLY }
                }

                OutlinedTextField(
                    value = notes, onValueChange = { notes = it.take(500) }, minLines = 3, maxLines = 6,
                    label = { Text(str.eventNotes) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )

                SectionTitle(str.reminderRequired)
                SCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        org.sanatan.app.ui.components.Chip(str.yes, remind, { remind = true })
                        org.sanatan.app.ui.components.Chip(str.no, !remind, { remind = false })
                    }
                    if (remind) {
                        Spacer(Modifier.height(14.dp))
                        Text(str.whenToRemind, style = MaterialTheme.typography.titleSmall)
                        ChoiceRow(str.dayBeforeAt, lead == EventLead.DAY_BEFORE, trailing = clock(dayBeforeMin, f),
                            onTrailing = { lead = EventLead.DAY_BEFORE; picking = 2 }) { lead = EventLead.DAY_BEFORE }
                        ChoiceRow(str.onTheDayAt, lead == EventLead.ON_DAY, trailing = clock(onDayMin, f),
                            onTrailing = { lead = EventLead.ON_DAY; picking = 3 }) { lead = EventLead.ON_DAY }
                        ChoiceRow(str.chooseSpecific, lead == EventLead.SPECIFIC) { lead = EventLead.SPECIFIC }
                        if (lead == EventLead.SPECIFIC) {
                            FlowRow(Modifier.padding(start = 40.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Pill("${f.num(specificDate.day)} ${str.monthsGregorian[specificDate.month.number - 1]} ${f.num(specificDate.year)}") { picking = 4 }
                                Text(str.remindAt, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                                Pill(clock(specificMin, f)) { picking = 5 }
                            }
                            androidx.compose.animation.AnimatedVisibility(specificError) {
                                Text(str.remindAfterEvent, style = MaterialTheme.typography.bodySmall, color = Sanatan.Sunday,
                                    modifier = Modifier.padding(start = 40.dp, top = 6.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(str.reminderAlarmNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    }
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(str.save, onClick = { save() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    when (picking) {
        0, 4 -> {
            val initial = if (picking == 0) date else specificDate
            val state = rememberDatePickerState(initialSelectedDateMillis = initial.toPickerMillis())
            DatePickerDialog(
                onDismissRequest = { picking = null },
                confirmButton = { TextButton(onClick = {
                    state.selectedDateMillis?.let { ms -> if (picking == 0) date = pickerDate(ms) else specificDate = pickerDate(ms) }
                    specificError = false
                    picking = null
                }) { Text(str.ok) } },
                dismissButton = { TextButton(onClick = { picking = null }) { Text(str.cancel) } },
                colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = Color.White),
            ) { DatePicker(state = state) }
        }
        1, 2, 3, 5 -> {
            val which = picking!!
            val initial = when (which) { 1 -> minutes; 2 -> dayBeforeMin; 3 -> onDayMin; else -> specificMin }
            TimeDialog(initial, f.settings.use24h, onDismiss = { picking = null }) { m ->
                when (which) { 1 -> minutes = m; 2 -> dayBeforeMin = m; 3 -> onDayMin = m; else -> specificMin = m }
                picking = null
            }
        }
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
        containerColor = Color.White,
    )
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Sanatan.Blue50).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp))
}

@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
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
                    Text(if (e.allDay) f.str.wholeDay else clock(e.minutes, f), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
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
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        item(key = "top") {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(str.eventCount(all.size), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted, modifier = Modifier.weight(1f))
                PrimaryButton(str.addEvent, onClick = { nav.go(org.sanatan.app.ui.Routes.addEvent(today)) })
            }
        }
        for ((ym, group) in rows.groupBy { it.second.year * 100 + it.second.month.number }) {
            item(key = "h$ym") {
                Text(f.monthTitle(ym / 100, ym % 100), style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted,
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            }
            items(group, key = { "${it.first.id}@${it.second}" }) { (e, d) ->
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(Color.White)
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
                            if (e.allDay) str.wholeDay else clock(e.minutes, f),
                            str.repeatShort(e.repeat).ifEmpty { null },
                            e.notes.trim().lineSequence().firstOrNull()?.ifEmpty { null },
                        ).joinToString(" · ")
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (rows.isEmpty()) item(key = "none") {
            Text(str.noEvents, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.padding(top = 16.dp))
        }
    }
}
