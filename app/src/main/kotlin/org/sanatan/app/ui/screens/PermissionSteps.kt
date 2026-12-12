package org.sanatan.app.ui.screens

import org.sanatan.app.ui.components.Divider
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import org.sanatan.app.ui.components.caption
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.rememberResumeTick
import org.sanatan.app.ui.riseIn
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.glass

/**
 * Onboarding step: shows what notifications will look like, then asks. The system prompt only comes after the
 * person has seen the value. [onNext] runs after any answer, Skip, or the note about turning them on later.
 */
@Composable
fun NotificationStep(onNext: () -> Unit) {
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onNext() else denied = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onNext) { Text(str.skip, color = Sanatan.Muted) }
        }
        Spacer(Modifier.height(8.dp))
        IconBadge(Icons.Outlined.NotificationsActive, size = 88.dp)
        Spacer(Modifier.height(20.dp))
        Text(str.permTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(str.permBody, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        SampleNotification(Icons.Outlined.NotificationsNone, str.sample1Title, str.sample1Body, 0)
        Spacer(Modifier.height(10.dp))
        SampleNotification(Icons.Outlined.Alarm, str.sample2Title, str.sample2Body, 1)
        Spacer(Modifier.height(10.dp))
        SampleNotification(Icons.Outlined.Event, str.sample3Title, str.sample3Body, 2)
        Spacer(Modifier.height(28.dp))
        if (denied) {
            SCard {
                Text(str.permDeniedTitle, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(str.permDeniedBody, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton(str.continueLabel, onClick = onNext, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { openNotificationSettings(ctx) }) { Text(str.openPhoneSettings) }
        } else {
            PrimaryButton(str.allow, onClick = {
                if (hasNotificationPermission(ctx) || Build.VERSION.SDK_INT < 33) onNext()
                else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** One fake notification in the app's glass style. */
@Composable
private fun SampleNotification(icon: ImageVector, title: String, body: String, index: Int) {
    val str = LocalFormat.current.str
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().riseIn(index + 1).clip(shape).glass(shape).padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconBadge(icon, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(str.sampleNow, style = MaterialTheme.typography.labelSmall, color = Sanatan.Muted)
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Text)
        }
    }
}

/** Onboarding step after notifications: exact alarms, lock-screen alarms and battery, each with its state. */
@Composable
fun AlarmReadyStep(onNext: () -> Unit) {
    val str = LocalFormat.current.str
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        IconBadge(Icons.Outlined.AlarmOn, size = 88.dp)
        Spacer(Modifier.height(20.dp))
        Text(str.alarmReadyTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(str.alarmReadyBody, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        SCard { AlarmPermissionRows() }
        Spacer(Modifier.height(8.dp))
        Text(str.alarmReadyLater, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(str.continueLabel, onClick = onNext, modifier = Modifier.fillMaxWidth())
    }
}

/** Settings card with the same rows, so the state of alarm permissions can be checked and fixed at any time. */
@Composable
fun AlarmPermissionsCard() {
    val str = LocalFormat.current.str
    SCard {
        Text(str.alarmPermissionsTitle, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
        Spacer(Modifier.height(4.dp))
        AlarmPermissionRows()
    }
}

/** Rows re-check when the app comes back from the phone's settings. */
@Composable
fun AlarmPermissionRows() {
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val resumed = rememberResumeTick()
    val exact = remember(resumed) { canExactAlarm(ctx) }
    val full = remember(resumed) { canFullScreenAlarm(ctx) }
    val battery = remember(resumed) { ignoresBatteryOptimizations(ctx) }
    Column {
        PermRow(Icons.Outlined.AlarmOn, str.permExactTitle, str.permExactSub, exact) { openExactAlarmSettings(ctx) }
        if (Build.VERSION.SDK_INT >= 34) {
            Divider()
            PermRow(Icons.Outlined.LockClock, str.permFullTitle, str.permFullSub, full) { openFullScreenSettings(ctx) }
        }
        Divider()
        PermRow(Icons.Outlined.BatteryChargingFull, str.permBatteryTitle, str.permBatterySub, battery) { openBatterySettings(ctx) }
    }
}

@Composable
private fun PermRow(icon: ImageVector, title: String, sub: String, ok: Boolean, onFix: () -> Unit) {
    val str = LocalFormat.current.str
    // Badge, title and status start on one line; the description gets the full width below the title.
    // While off, the whole row opens the phone's setting.
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .then(if (ok) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = str.permTurnOn, onClick = onFix))
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(top = 2.dp, end = 8.dp))
                // "On" and "Turn on" are pills of one size, so the right edge reads as a column.
                Row(
                    Modifier.widthIn(min = 76.dp).clip(RoundedCornerShape(50))
                        .background(if (ok) Sanatan.Good.copy(alpha = 0.12f) else Sanatan.Blue600)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (ok) { Icon(Icons.Outlined.Check, null, tint = Sanatan.Good, modifier = Modifier.width(14.dp)); Spacer(Modifier.width(4.dp)) }
                    Text(if (ok) str.permOn else str.permTurnOn, style = MaterialTheme.typography.labelLarge,
                        color = if (ok) Sanatan.Good else Color.White, maxLines = 1)
                }
            }
            Text(sub, style = MaterialTheme.typography.caption.copy(lineHeight = 18.sp), color = Sanatan.Muted)
        }
    }
}
