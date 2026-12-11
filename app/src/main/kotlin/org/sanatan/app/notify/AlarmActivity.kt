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
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.SanatanTheme

/** Full-screen alarm for a personal reminder, shown over the lock screen. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        val id = intent.getIntExtra("id", 0)
        val title = intent.getStringExtra("title").orEmpty()
        val body = intent.getStringExtra("body").orEmpty()
        val hi = Regex("[\\u0900-\\u097F]").containsMatchIn(title)
        setContent {
            SanatanTheme {
                Column(
                    Modifier.fillMaxSize().background(Sanatan.hero).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Outlined.AlarmOn, null, tint = Color.White, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(20.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(body, style = MaterialTheme.typography.bodyLarge, color = Sanatan.OnHeroSoft, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(36.dp))
                    PrimaryButton(if (hi) "बंद करें" else "Dismiss", onClick = { AlarmActionReceiver.dismiss(this@AlarmActivity, id); finish() },
                        light = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(if (hi) "10 मिनट बाद" else "Snooze 10 min", icon = Icons.Outlined.Snooze,
                        onClick = { AlarmActionReceiver.snooze(this@AlarmActivity, id, title, body); finish() },
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    companion object {
        fun intent(context: Context, id: Int, title: String, body: String): Intent =
            Intent(context, AlarmActivity::class.java).putExtra("id", id).putExtra("title", title).putExtra("body", body)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

/** Dismiss, snooze, and the snoozed alarm firing again. */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        when (intent.action) {
            DISMISS -> dismiss(context, id)
            SNOOZE -> snooze(context, id, intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty())
            RING -> ReminderScheduler.post(context, id, intent.getStringExtra("title").orEmpty(), intent.getStringExtra("body").orEmpty())
        }
    }

    companion object {
        const val DISMISS = "org.sanatan.app.alarm.DISMISS"
        const val SNOOZE = "org.sanatan.app.alarm.SNOOZE"
        const val RING = "org.sanatan.app.alarm.RING"

        fun dismiss(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

        fun snooze(context: Context, id: Int, title: String, body: String) {
            dismiss(context, id)
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(
                context, id * 10 + 3,
                Intent(context, AlarmActionReceiver::class.java).setAction(RING).putExtra("id", id).putExtra("title", title).putExtra("body", body),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val t = System.currentTimeMillis() + 10 * 60 * 1000L
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(t, pi), pi)
            } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }
}
