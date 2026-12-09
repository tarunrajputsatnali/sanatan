package org.sanatan.app.ui.screens

import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import org.sanatan.app.ui.LocalSettings
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.ui.Routes
import androidx.compose.runtime.produceState
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import org.sanatan.app.data.Lead
import org.sanatan.app.data.Reminder
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.IconTint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.i18n.Lang

private data class Quick(val id: String, val en: String, val hi: String)

private val QUICK = listOf(
    Quick("ekadashi", "Ekadashi", "एकादशी"),
    Quick("purnima", "Purnima", "पूर्णिमा"),
    Quick("amavasya", "Amavasya", "अमावस्या"),
    Quick("pradosh", "Pradosh Vrat", "प्रदोष व्रत"),
    Quick("sankashti", "Sankashti Chaturthi", "संकष्टी चतुर्थी"),
    Quick("masik_shivaratri", "Masik Shivaratri", "मासिक शिवरात्रि"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    val list by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    var editing by remember { mutableStateOf<Reminder?>(null) }

    fun save(r: Reminder) = scope.launch { a.reminders.upsert(r); ReminderScheduler.reschedule(ctx) }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(f.str.reminders, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(f.str.reminderCount(list.count { it.enabled }), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
            val eventsForHealth by a.events.events.collectAsStateWithLifecycle<List<org.sanatan.app.data.PersonalEvent>>(initialValue = emptyList())
            AlarmHealth(hasAlarms = list.any { it.enabled } || eventsForHealth.any { it.remind })
            SectionTitle(f.str.quickAdd)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (q in QUICK) {
                    val on = list.any { it.targetId == q.id }
                    Chip(f.str.everyLabel(if (f.lang == Lang.HI) q.hi else q.en), on, {
                        scope.launch {
                            if (on) a.reminders.remove(q.id) else a.reminders.upsert(Reminder(q.id, q.en, q.hi))
                            ReminderScheduler.reschedule(ctx)
                        }
                        if (!on) requestNotificationPermission(ctx)
                    })
                }
            }
            SectionTitle(f.str.reminders)
            Text(if (f.lang == Lang.HI) "अनुस्मारक अलार्म की तरह बजते हैं। त्योहारों की सामान्य सूचनाएँ अपने आप आती हैं (सेटिंग्स में बदलें)।"
                else "Reminders ring as an alarm. Festival notifications come automatically (change them in Settings).",
                style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, modifier = Modifier.padding(bottom = 8.dp))
            EventAlarmsSection(nav)
            if (list.isEmpty()) {
                Text(f.str.noReminders, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
            }
            for (r in list) androidx.compose.runtime.key(r.targetId) {
                var open by remember { mutableStateOf(false) }
                SCard(Modifier.padding(bottom = 10.dp), onClick = { open = !open }, padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            if (r.enabled) Icons.Outlined.AlarmOn else Icons.Outlined.AlarmOff,
                            if (r.enabled) IconTint.Blue else Sanatan.Muted, if (r.enabled) IconTint.BlueBg else Sanatan.Border,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (f.lang == Lang.HI) r.nameHi else r.nameEn, style = MaterialTheme.typography.titleSmall)
                            Text(leadLabel(r, f, f.str.eveningBefore, f.str.morningOf), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                        }
                        Switch(checked = r.enabled, onCheckedChange = { save(r.copy(enabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
                    }
                    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
                    AnimatedVisibility(open, enter = org.sanatan.app.ui.components.expandSection(reduced), exit = org.sanatan.app.ui.components.collapseSection(reduced)) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip(f.str.eveningBefore, r.lead == Lead.EVENING_BEFORE, { save(r.copy(lead = Lead.EVENING_BEFORE)) })
                                Chip(f.str.morningOf, r.lead == Lead.MORNING_OF, { save(r.copy(lead = Lead.MORNING_OF)) })
                                Chip(f.str.customTime, r.lead == Lead.CUSTOM, { editing = r })
                            }
                            TextButton(onClick = { scope.launch { a.reminders.remove(r.targetId); ReminderScheduler.reschedule(ctx) } }) {
                                Icon(Icons.Outlined.Delete, null, tint = Sanatan.Sunday, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(f.str.delete, color = Sanatan.Sunday)
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { r ->
        val state = rememberTimePickerState(initialHour = r.customMinutes / 60, initialMinute = r.customMinutes % 60, is24Hour = f.settings.use24h)
        var dayBefore by remember(r) { mutableStateOf(r.customDayBefore) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(f.str.customTime) },
            confirmButton = {
                TextButton(onClick = {
                    save(r.copy(lead = Lead.CUSTOM, customMinutes = state.hour * 60 + state.minute, customDayBefore = dayBefore))
                    editing = null
                }) { Text(f.str.ok) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(f.str.cancel) } },
            containerColor = Color.White,
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = state)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(f.str.dayBeforeShort, dayBefore, { dayBefore = true })
                        Chip(f.str.sameDayShort, !dayBefore, { dayBefore = false })
                    }
                }
            },
        )
    }
}

private fun leadLabel(r: Reminder, f: org.sanatan.app.ui.Format, evening: String, morning: String): String = when (r.lead) {
    Lead.EVENING_BEFORE -> evening
    Lead.MORNING_OF -> morning
    // Same clock style as the rest of the app (12/24-hour, Devanagari digits).
    Lead.CUSTOM -> "${if (r.customDayBefore) f.str.dayBeforeShort else f.str.sameDayShort}, ${clock(r.customMinutes, f)}"
}

@Suppress("unused") private val keepBox: @Composable () -> Unit = { Box(Modifier.width(0.dp)) }

/** Alarms of the user's own events: the next ring of each, tap to open the event. */
@Composable
private fun EventAlarmsSection(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val events by a.events.events.collectAsStateWithLifecycle<List<org.sanatan.app.data.PersonalEvent>?>(initialValue = null)
    val next by produceState<List<ReminderScheduler.EventDue>>(emptyList(), events) {
        value = if (events == null) emptyList()
        else ReminderScheduler.upcomingEvents(ctx, kotlin.time.Clock.System.now()).distinctBy { it.event.id }
    }
    if (events.isNullOrEmpty()) return
    val zone = kotlinx.datetime.TimeZone.of(LocalSettings.current.place.timeZone)
    SectionTitle(f.str.myEventAlarms)
    if (next.isEmpty()) {
        Text(f.str.noEventAlarms, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, modifier = Modifier.padding(bottom = 8.dp))
    }
    for (d in next) {
        val e = d.event
        SCard(Modifier.padding(bottom = 10.dp), onClick = { nav.go(Routes.editEvent(e.id)) }, padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.AlarmOn)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    val ring = d.at.toLocalDateTime(zone)
                    val rings = "${f.str.rings} ${f.shortDate(ring.date)}, ${clock(ring.hour * 60 + ring.minute, f)}"
                    Text(rings, style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue700, maxLines = 2)
                    val sub = listOfNotNull(
                        "${f.str.eventOn} ${f.shortDate(d.date)}" + if (e.allDay) "" else ", " + clock(e.minutes, f),
                        f.str.repeatShort(e.repeat).ifEmpty { null },
                    ).joinToString(" · ")
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2)
                }
            }
        }
    }
}

/**
 * Everything that can stop a reminder from ringing, checked each time the screen comes back:
 * notifications off, exact alarms not allowed, full-screen alarms not allowed (Android 14+), and the
 * battery saver. Each shows one line and a button to the right system screen; only shown when the user
 * has reminders, and the battery note can be dismissed.
 */
@Composable
private fun AlarmHealth(hasAlarms: Boolean) {
    if (!hasAlarms) return
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val resumed = org.sanatan.app.ui.rememberResumeTick()
    val prefs = remember { ctx.getSharedPreferences("alarm_health", android.content.Context.MODE_PRIVATE) }
    var batteryDismissed by remember { mutableStateOf(prefs.getBoolean("battery_dismissed", false)) }
    val notifOk = remember(resumed) { hasNotificationPermission(ctx) }
    val exactOk = remember(resumed) { canExactAlarm(ctx) }
    val fullOk = remember(resumed) { canFullScreenAlarm(ctx) }
    val batteryOk = remember(resumed) { ignoresBatteryOptimizations(ctx) }
    @Composable
    fun Note(text: String, button: String, onClick: () -> Unit, onDismiss: (() -> Unit)? = null) {
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF7ED)).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.AlarmOff, null, tint = Sanatan.Warn, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = Sanatan.Warn)
            }
            Row {
                TextButton(onClick = onClick) { Text(button) }
                if (onDismiss != null) TextButton(onClick = onDismiss) { Text(str.notNow, color = Sanatan.Muted) }
            }
        }
    }
    if (!notifOk) Note(str.alarmNeedsNotifications, str.openSettings, {
        requestNotificationPermission(ctx)
        if (android.os.Build.VERSION.SDK_INT < 33) openNotificationSettings(ctx)
    })
    if (!exactOk) Note(str.exactAlarmNote, str.openSettings, { openExactAlarmSettings(ctx) })
    if (!fullOk) Note(str.alarmNeedsFullScreen, str.openSettings, { openFullScreenSettings(ctx) })
    if (!batteryOk && !batteryDismissed) Note(str.alarmBatteryNote, str.openSettings, { openBatterySettings(ctx) }, onDismiss = {
        batteryDismissed = true
        prefs.edit().putBoolean("battery_dismissed", true).apply()
    })
}
