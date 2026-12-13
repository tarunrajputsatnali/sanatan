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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.sanatan.app.ui.components.Page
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
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val room = maxHeight
                        // Sits in the middle of the screen; scrolls only when long notes or large text need it.
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = room)
                                .padding(horizontal = 20.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val shape = RoundedCornerShape(32.dp)
                            Column(Modifier.fillMaxWidth().shadow(14.dp, shape).clip(shape).background(Sanatan.Card),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Column(Modifier.fillMaxWidth().background(Sanatan.hero).padding(top = 8.dp, bottom = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    RingingBell()
                                    Text(time, style = MaterialTheme.typography.displayMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(date, style = MaterialTheme.typography.bodyLarge, color = Sanatan.OnHeroSoft, textAlign = TextAlign.Center)
                                }
                                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (hi) "अलार्म" else "Alarm", style = MaterialTheme.typography.labelMedium, color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Sanatan.hero).padding(horizontal = 12.dp, vertical = 3.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(title, style = MaterialTheme.typography.headlineMedium, color = Sanatan.Text,
                                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    Spacer(Modifier.height(4.dp))
                                    Text(whenLine, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
                                    if (notes.isNotEmpty()) {
                                        Spacer(Modifier.height(16.dp))
                                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Sanatan.Blue50).padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(if (hi) "नोट्स" else "Notes", style = MaterialTheme.typography.labelMedium,
                                                color = Sanatan.Blue700, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text(notes, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Text, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(28.dp))
                            // An alarm with nothing to tick off (no [key]) is simply stopped by the same button.
                            PrimaryButton(if (hi) "पूरा हुआ" else "Mark complete", icon = Icons.Rounded.CheckCircle,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                onClick = {
                                    if (key != null) AlarmActionReceiver.complete(this@AlarmActivity, id, key)
                                    else AlarmActionReceiver.dismiss(this@AlarmActivity, id)
                                    finish()
                                })
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(if (hi) "10 मिनट बाद" else "Snooze 10 min", icon = Icons.Rounded.Snooze, light = true, onHero = false,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                onClick = { AlarmActionReceiver.snooze(this@AlarmActivity, id, title, body, key, route); finish() })
                        }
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

/**
 * A ringing clock in front of a slowly turning sunrise (Uday), with rings spreading out from it.
 * Still when animations are off.
 */
@Composable
private fun RingingBell() {
    val moving = android.animation.ValueAnimator.areAnimatorsEnabled()
    val beat by loopClock(1400)
    val turn by loopClock(24_000)
    val t = if (moving) beat else 0f
    Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (moving) turn * 360f else 0f }) {
            val r = size.minDimension / 2f
            for (i in 0 until 16) rotate(i * 22.5f) {
                drawLine(Color(0xFFFFD873).copy(alpha = if (i % 2 == 0) 0.85f else 0.45f), Offset(center.x, center.y - r * 0.66f),
                    Offset(center.x, center.y - r * if (i % 2 == 0) 0.88f else 0.80f), strokeWidth = r * 0.045f, cap = StrokeCap.Round)
            }
        }
        for (k in 0..1) {
            val p = (t + k * 0.5f) % 1f
            Box(Modifier.size(100.dp).graphicsLayer { scaleX = 1f + p * 0.75f; scaleY = 1f + p * 0.75f; alpha = (1f - p) * 0.3f }
                .clip(CircleShape).background(Color.White))
        }
        Box(Modifier.size(100.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            // Shakes for the first part of each beat, then rests.
            val swing = if (t < 0.5f) kotlin.math.sin(t * 2f * 6f * Math.PI.toFloat()) * 14f * (1f - t * 2f) else 0f
            Icon(Icons.Rounded.Alarm, null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(56.dp).graphicsLayer { rotationZ = swing })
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
