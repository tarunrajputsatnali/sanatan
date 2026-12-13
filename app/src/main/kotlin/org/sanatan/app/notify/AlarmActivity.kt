package org.sanatan.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.loopClock
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.SanatanTheme

/** Full-screen alarm, shown over the lock screen, in the app's own look: the event, its time and its notes. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        val id = intent.getIntExtra("id", 0)
        val title = intent.getStringExtra("title").orEmpty()
        val body = intent.getStringExtra("body").orEmpty()
        val key = intent.getStringExtra("key")
        val route = intent.getStringExtra("route")
        val settings = kotlinx.coroutines.runBlocking { (application as org.sanatan.app.SanatanApp).settings.current() }
        val hi = settings.lang == org.sanatan.core.i18n.Lang.HI
        val format = org.sanatan.app.ui.Format(settings)
        val moment = kotlin.time.Clock.System.now()
        val time = format.time(moment)
        val date = format.longDate(moment.toLocalDateTime(format.zone).date)
        // The first line says when; anything after it is the event's notes.
        val whenLine = body.substringBefore('\n')
        val notes = body.substringAfter('\n', "").trim()
        setContent {
            SanatanTheme {
                Page(Modifier.safeDrawingPadding()) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(time, style = MaterialTheme.typography.displayMedium, color = Sanatan.Blue700, fontWeight = FontWeight.Bold)
                        Text(date, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted)
                        Spacer(Modifier.height(24.dp))
                        RingingBell()
                        Spacer(Modifier.height(24.dp))
                        SCard(padding = 20.dp) {
                            Text(if (hi) "अलार्म" else "ALARM", style = MaterialTheme.typography.labelMedium, color = Sanatan.Holiday,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(title, style = MaterialTheme.typography.headlineSmall, color = Sanatan.Text, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(whenLine, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted)
                            if (notes.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sanatan.Blue50).padding(14.dp)) {
                                    Text(if (hi) "नोट्स" else "Notes", style = MaterialTheme.typography.labelMedium, color = Sanatan.Blue700,
                                        fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(notes, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Text)
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        if (key != null) {
                            PrimaryButton(if (hi) "पूरा हुआ" else "Mark complete", icon = Icons.Rounded.CheckCircle,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                                onClick = { AlarmActionReceiver.complete(this@AlarmActivity, id, key); finish() })
                            Spacer(Modifier.height(12.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PrimaryButton(if (hi) "10 मिनट बाद" else "Snooze 10 min", icon = Icons.Rounded.Snooze, light = true, onHero = false,
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                onClick = { AlarmActionReceiver.snooze(this@AlarmActivity, id, title, body, key, route); finish() })
                            PrimaryButton(if (hi) "बंद करें" else "Dismiss", light = true, onHero = false,
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                onClick = { AlarmActionReceiver.dismiss(this@AlarmActivity, id); finish() })
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = {
                            AlarmActionReceiver.dismiss(this@AlarmActivity, id)
                            startActivity(Intent(this@AlarmActivity, org.sanatan.app.MainActivity::class.java)
                                .putExtra(org.sanatan.app.MainActivity.EXTRA_ROUTE, route ?: "calendar")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            finish()
                        }) { Text(if (hi) "ऐप खोलें" else "Open app", color = Sanatan.Blue700, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }

    companion object {
        fun intent(context: Context, id: Int, title: String, body: String, key: String? = null, route: String? = null): Intent =
            Intent(context, AlarmActivity::class.java).putExtra("id", id).putExtra("title", title).putExtra("body", body)
                .putExtra("key", key).putExtra("route", route)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

/** An alarm clock that swings like it is ringing, inside rings that spread out. Still when animations are off. */
@Composable
private fun RingingBell() {
    val moving = android.animation.ValueAnimator.areAnimatorsEnabled()
    val clock by loopClock(1400)
    val t = if (moving) clock else 0f
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        for (k in 0..1) {
            val p = (t + k * 0.5f) % 1f
            Box(Modifier.size(96.dp).graphicsLayer { scaleX = 1f + p * 0.55f; scaleY = 1f + p * 0.55f; alpha = (1f - p) * 0.35f }
                .clip(CircleShape).background(Sanatan.Blue600))
        }
        Box(Modifier.size(96.dp).clip(CircleShape).background(Sanatan.hero), contentAlignment = Alignment.Center) {
            // Shakes for the first part of each beat, then rests.
            val swing = if (t < 0.5f) kotlin.math.sin(t * 2f * 6f * Math.PI.toFloat()) * 14f * (1f - t * 2f) else 0f
            Icon(Icons.Rounded.Alarm, null, tint = Color.White, modifier = Modifier.size(52.dp).graphicsLayer { rotationZ = swing })
        }
    }
}

/** Dismiss, snooze, and the snoozed alarm firing again. */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        when (intent.action) {
            DISMISS -> dismiss(context, id)
            SNOOZE -> snooze(context, id, intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty(),
                intent.getStringExtra("key"), intent.getStringExtra("route"))
            RING -> ReminderScheduler.post(context, id, intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty(),
                intent.getStringExtra("key"), intent.getStringExtra("route"))
            COMPLETE -> {
                val key = intent.getStringExtra("key") ?: return
                val pending = goAsync()
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                    try { markComplete(context, key, id) } finally { pending.finish() }
                }
            }
        }
    }

    companion object {
        const val DISMISS = "org.sanatan.app.alarm.DISMISS"
        const val SNOOZE = "org.sanatan.app.alarm.SNOOZE"
        const val RING = "org.sanatan.app.alarm.RING"
        const val COMPLETE = "org.sanatan.app.alarm.COMPLETE"

        fun dismiss(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

        /** Marks [key] complete and takes its notifications (reminder, alarm, snoozed alarm) away. */
        suspend fun markComplete(context: Context, key: String, id: Int? = null) {
            val entry = (context.applicationContext as org.sanatan.app.SanatanApp).alerts.complete(key, System.currentTimeMillis())
            for (i in (entry?.notificationIds.orEmpty() + listOfNotNull(id)).distinct()) {
                dismiss(context, i)
                cancelSnooze(context, i)
            }
        }

        /** The same, from the alarm screen: the ringing stops at once. */
        fun complete(context: Context, id: Int, key: String) {
            dismiss(context, id)
            val app = context.applicationContext
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch { markComplete(app, key, id) }
        }

        private fun cancelSnooze(context: Context, id: Int) {
            val pi = PendingIntent.getBroadcast(
                context, id * 10 + 3, Intent(context, AlarmActionReceiver::class.java).setAction(RING),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return
            context.getSystemService(AlarmManager::class.java)?.cancel(pi)
        }

        fun snooze(context: Context, id: Int, title: String, body: String, key: String? = null, route: String? = null) {
            dismiss(context, id)
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(
                context, id * 10 + 3,
                Intent(context, AlarmActionReceiver::class.java).setAction(RING).putExtra("id", id).putExtra("title", title).putExtra("body", body).putExtra("key", key).putExtra("route", route),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val t = System.currentTimeMillis() + 10 * 60 * 1000L
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(t, pi), pi)
            } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }
}
