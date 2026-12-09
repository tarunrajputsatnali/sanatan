package org.sanatan.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.minus
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.data.CycleSettings
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.data.Reminder
import org.sanatan.app.notify.CycleReminder
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalReducedMotion
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Motion
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.IconTint
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.go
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

/**
 * Two sections. Notifications: normal notifications ("Notify me"), including the automatic 7 AM and 6 PM ones.
 * Reminders: alerts that ring like an alarm ("Remind me"). Each lists festivals and vrats, the user's own
 * events and the cycle reminder of that kind; tap one to change when it comes, or to switch its kind.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    val list by a.reminders.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val events by a.events.events.collectAsStateWithLifecycle<List<PersonalEvent>>(initialValue = emptyList())
    val cycle by a.cycle.settings.collectAsStateWithLifecycle<CycleSettings?>(initialValue = null)
    var section by rememberSaveable { mutableIntStateOf(0) } // 0 notifications, 1 reminders
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var editingCycle by remember { mutableStateOf(false) }

    fun count(style: AlertStyle) = list.count { it.enabled && it.style == style } +
        events.count { it.remind && it.style == style } +
        (if (cycle?.active == true && cycle?.remind == true && cycle?.remindStyle == style) 1 else 0)

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(f.str.reminders, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp))
            Segmented(
                listOf(f.str.notifications to count(AlertStyle.NOTIFY), f.str.reminders to count(AlertStyle.REMIND)),
                section, { section = it },
            )
            val reduced = LocalReducedMotion.current
            AnimatedContent(
                targetState = section,
                transitionSpec = {
                    if (reduced) (androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None)
                    else fadeIn(androidx.compose.animation.core.tween(Motion.MEDIUM, easing = Motion.Standard)) togetherWith
                        fadeOut(androidx.compose.animation.core.tween(Motion.FAST, easing = Motion.Accelerate))
                },
                label = "alertSection",
            ) { sec ->
                val style = if (sec == 0) AlertStyle.NOTIFY else AlertStyle.REMIND
                Column(Modifier.fillMaxWidth()) {
                    Text(if (sec == 0) f.str.notificationsIntro else f.str.remindersIntro, style = MaterialTheme.typography.bodySmall,
                        color = Sanatan.Muted, modifier = Modifier.padding(top = 12.dp))
                    val mine = list.filter { it.style == style }
                    val myEvents = events.filter { it.remind && it.style == style }
                    val c = cycle
                    val cycleHere = c != null && c.active && c.remind && c.remindStyle == style
                    if (sec == 1) AlarmHealth(hasAlarms = mine.any { it.enabled } || myEvents.isNotEmpty() || cycleHere)
                    else AlarmHealth(hasAlarms = true, notificationsOnly = true)
                    if (sec == 0) {
                        SectionTitle(f.str.automaticNotifications)
                        AutoNotificationCards()
                    }
                    SectionTitle(if (sec == 0) f.str.yourNotifications else f.str.yourReminders)
                    if (mine.isEmpty() && myEvents.isEmpty() && !cycleHere) {
                        Text(if (sec == 0) f.str.noNotificationsYet else f.str.noRemindersYet, style = MaterialTheme.typography.bodyMedium,
                            color = Sanatan.Muted, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    for (r in mine) androidx.compose.runtime.key(r.key) {
                        AlertRow(
                            icon = alertIcon(style), on = r.enabled,
                            title = if (f.lang == Lang.HI) r.nameHi else r.nameEn,
                            subtitle = alertWhenLabel(r.offset, r.minutes, f),
                            onClick = { editing = r },
                            onToggle = { on ->
                                val apply = { scope.launch { a.reminders.upsert(r.copy(enabled = on)); ReminderScheduler.reschedule(ctx) } }
                                if (on) AlertGate.ensure(ctx, alarm = style == AlertStyle.REMIND) { apply() } else apply()
                            },
                        )
                    }
                    if (cycleHere) {
                        AlertRow(
                            icon = Icons.Outlined.WaterDrop, on = true, tint = CycleColors.Rose, bg = CycleColors.RoseBg,
                            title = f.str.cycleAlertName,
                            subtitle = f.str.cycleAlertWhen(c!!.remindDaysBefore, f.num(c.remindDaysBefore)) + " · " + clock(c.remindMinutes, f),
                            // One entry, for the upcoming period only: the day this alert comes next.
                            detail = run {
                                val today = org.sanatan.app.ui.todayIn(LocalSettings.current.place.timeZone)
                                c.periods(today, today.plus(kotlinx.datetime.DatePeriod(days = 400)))
                                    .map { it.start.minus(kotlinx.datetime.DatePeriod(days = c.remindDaysBefore)) }
                                    .firstOrNull { it >= today }?.let { f.longDate(it) }
                            },
                            onClick = { editingCycle = true },
                            onToggle = { on ->
                                val apply = { scope.launch { a.cycle.setReminder(on, c.remindStyle, c.remindDaysBefore, c.remindMinutes); CycleReminder.reschedule(ctx) } }
                                if (on) AlertGate.ensure(ctx, alarm = c.remindStyle == AlertStyle.REMIND) { apply() } else apply()
                            },
                        )
                    }
                    if (myEvents.isNotEmpty()) EventAlerts(nav, myEvents)
                    SectionTitle(f.str.quickAdd)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (q in QUICK) {
                            val existing = list.firstOrNull { it.targetId == q.id && it.style == style }
                            Chip(f.str.everyLabel(if (f.lang == Lang.HI) q.hi else q.en), existing != null, {
                                if (existing != null) scope.launch { a.reminders.remove(existing); ReminderScheduler.reschedule(ctx) }
                                else AlertGate.ensure(ctx, alarm = style == AlertStyle.REMIND) {
                                    scope.launch { a.reminders.upsert(Reminder.new(q.id, q.en, q.hi, style)); ReminderScheduler.reschedule(ctx) }
                                }
                            })
                        }
                    }
                    // A cycle reminder switched off can be turned on again from here.
                    if (c != null && c.active && !c.remind) {
                        Spacer(Modifier.height(8.dp))
                        Chip(f.str.cycleAlertName, false, {
                            AlertGate.ensure(ctx, alarm = style == AlertStyle.REMIND) {
                                scope.launch { a.cycle.setReminder(true, style, c.remindDaysBefore, c.remindMinutes); CycleReminder.reschedule(ctx) }
                            }
                        })
                    }
                }
            }
        }
    }

    editing?.let { r ->
        AlertEditDialog(
            title = if (f.lang == Lang.HI) r.nameHi else r.nameEn, style = r.style, offset = r.offset, minutes = r.minutes,
            onDismiss = { editing = null },
            onSave = { st, off, min ->
                editing = null
                AlertGate.ensure(ctx, alarm = st == AlertStyle.REMIND) {
                    scope.launch { a.reminders.replace(r, r.copy(style = st, dayOffset = off, atMinutes = min, enabled = true)); ReminderScheduler.reschedule(ctx) }
                }
            },
            onRemove = {
                editing = null
                scope.launch { a.reminders.remove(r); ReminderScheduler.reschedule(ctx) }
            },
        )
    }
    val c = cycle
    if (editingCycle && c != null) {
        AlertEditDialog(
            title = f.str.cycleAlertName, style = c.remindStyle, offset = -c.remindDaysBefore, minutes = c.remindMinutes,
            onDismiss = { editingCycle = false },
            onSave = { st, off, min ->
                editingCycle = false
                AlertGate.ensure(ctx, alarm = st == AlertStyle.REMIND) {
                    scope.launch { a.cycle.setReminder(true, st, -off, min); CycleReminder.reschedule(ctx) }
                }
            },
            onRemove = {
                editingCycle = false
                scope.launch { a.cycle.setReminder(false, c.remindStyle, c.remindDaysBefore, c.remindMinutes); CycleReminder.reschedule(ctx) }
            },
            allowAfter = false, maxDays = 7,
        )
    }
}

/** Two-part switch at the top: Notifications | Reminders, each with its count. */
@Composable
private fun Segmented(items: List<Pair<String, Int>>, selected: Int, onSelect: (Int) -> Unit) {
    val f = LocalFormat.current
    val reduced = LocalReducedMotion.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.Blue50).padding(4.dp)) {
        items.forEachIndexed { i, (label, n) ->
            val on = i == selected
            val fill by animateFloatAsState(if (on) 1f else 0f, Motion.medium(reduced), label = "segFill")
            val text by animateColorAsState(if (on) Color.White else Sanatan.Blue700, Motion.medium(reduced), label = "segText")
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
                    .drawBehind { if (fill > 0f) drawRect(Sanatan.hero, alpha = fill) }
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { this.selected = on }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (n > 0) "$label · ${f.num(n)}" else label, style = MaterialTheme.typography.labelLarge, color = text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun AlertRow(
    icon: ImageVector, on: Boolean, title: String, subtitle: String, onClick: () -> Unit, onToggle: ((Boolean) -> Unit)?,
    tint: Color = IconTint.Blue, bg: Color = IconTint.BlueBg, detail: String? = null,
) {
    SCard(Modifier.padding(bottom = 10.dp), onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, if (on) tint else Sanatan.Muted, if (on) bg else Sanatan.Border)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (on) Sanatan.Blue700 else Sanatan.Muted, maxLines = 2)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, maxLines = 2)
            }
            if (onToggle != null) Switch(checked = on, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
        }
    }
}

/** The user's own events with an alert of this kind: when it comes, the next time, tap to open the event. */
@Composable
private fun EventAlerts(nav: NavController, events: List<PersonalEvent>) {
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val next by produceState<Map<String, ReminderScheduler.EventDue>>(emptyMap(), events) {
        value = ReminderScheduler.upcomingEvents(ctx, kotlin.time.Clock.System.now()).distinctBy { it.event.id }.associateBy { it.event.id }
    }
    for (e in events) androidx.compose.runtime.key(e.id) {
        val d = next[e.id]
        // The next occurrence that still has an alert to come; none for a past one-time event.
        val detail = d?.let {
            listOfNotNull(
                "${f.str.eventOn} ${f.shortDate(it.date)}" + if (e.allDay) "" else ", " + clock(e.minutes, f),
                f.str.repeatShort(e.repeat).ifEmpty { null },
            ).joinToString(" · ")
        }
        AlertRow(
            icon = Icons.Outlined.Event, on = d != null, title = e.name,
            subtitle = alertWhenLabel(-e.remindOffsetDays, e.remindMinutes, f),
            detail = detail,
            onClick = { nav.go(Routes.editEvent(e.id)) }, onToggle = null,
        )
    }
}

/**
 * Everything that can stop a reminder from ringing, checked each time the screen comes back:
 * notifications off, exact alarms not allowed, full-screen alarms not allowed (Android 14+), and the
 * battery saver. Each shows one line and a button to the right system screen; only shown when the user
 * has reminders, and the battery note can be dismissed.
 */
@Composable
private fun AlarmHealth(hasAlarms: Boolean, notificationsOnly: Boolean = false) {
    if (!hasAlarms) return
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val resumed = org.sanatan.app.ui.rememberResumeTick()
    val prefs = remember { ctx.getSharedPreferences("alarm_health", android.content.Context.MODE_PRIVATE) }
    var batteryDismissed by remember { mutableStateOf(prefs.getBoolean("battery_dismissed", false)) }
    val notifOk = remember(resumed) { notificationsAllowed(ctx) }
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
        AlertGate.ensure(ctx) {}
    })
    if (notificationsOnly) return
    if (!exactOk) Note(str.exactAlarmNote, str.openSettings, { openExactAlarmSettings(ctx) })
    if (!fullOk) Note(str.alarmNeedsFullScreen, str.openSettings, { openFullScreenSettings(ctx) })
    if (!batteryOk && !batteryDismissed) Note(str.alarmBatteryNote, str.openSettings, { openBatterySettings(ctx) }, onDismiss = {
        batteryDismissed = true
        prefs.edit().putBoolean("battery_dismissed", true).apply()
    })
}
