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
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WaterDrop
import org.sanatan.app.ui.LocalSettings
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

/**
 * Onboarding step: a bell, one line, and a phone with example notifications, then asks. The system prompt only comes
 * after the person has seen the value. [onNext] runs after any answer, Skip, or the note about turning them on later.
 */
@Composable
fun NotificationStep(onNext: () -> Unit) {
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    // The cycle example is never shown to men; they see a puja alarm instead.
    val cycle = LocalSettings.current.cycleAllowed
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onNext() else denied = true
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(onNext)
        // Scrolls only on small screens or with large text; the button below stays in view.
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            IconBadge(Icons.Outlined.NotificationsActive, tint = Sanatan.Blue700, bg = Sanatan.Blue50, size = 80.dp)
            Spacer(Modifier.height(16.dp))
            Text(str.permTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(str.permBody, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            PhoneExamples(cycle)
            Spacer(Modifier.height(12.dp))
        }
        if (denied) {
            Text(str.permDeniedBody, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(str.continueLabel, onClick = onNext, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { openNotificationSettings(ctx) }) { Text(str.openPhoneSettings) }
        } else {
            PrimaryButton(str.allow, onClick = {
                if (hasNotificationPermission(ctx) || Build.VERSION.SDK_INT < 33) onNext()
                else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** The top of a phone, fading out downwards, with one-line example notifications lying a little wider than it. */
@Composable
private fun PhoneExamples(cycle: Boolean) {
    val str = LocalFormat.current.str
    PhoneFrame(318.dp) {
        Column(Modifier.fillMaxWidth().padding(top = 52.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val pink = if (Sanatan.dark) Color(0xFFF29AC0) else Color(0xFFC93D7C)
            val pinkBg = if (Sanatan.dark) Color(0xFF45203A) else Color(0xFFFCE4EF)
            Example(Icons.Outlined.Cake, str.sampleBirthday, 0)
            Example(Icons.Outlined.TaskAlt, str.sampleTask, 1)
            if (cycle) Example(Icons.Outlined.WaterDrop, str.samplePeriod, 2, pink, pinkBg)
            else Example(Icons.Outlined.Alarm, str.samplePuja, 2)
            Example(Icons.Outlined.NotificationsNone, str.sampleEkadashi, 3)
        }
    }
}

@Composable
private fun PhoneFrame(height: Dp, content: @Composable () -> Unit) {
    val frame = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.fillMaxWidth(0.78f).height(height)
                .border(5.dp, Brush.verticalGradient(listOf(Sanatan.BorderStrong, Sanatan.BorderStrong, Color.Transparent)), frame),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.padding(top = 16.dp).width(72.dp).height(18.dp).clip(RoundedCornerShape(50)).background(Sanatan.BorderStrong))
        }
        content()
    }
}

/** App name in the middle, Skip on the right. */
@Composable
private fun StepHeader(onSkip: () -> Unit) {
    val str = LocalFormat.current.str
    Box(Modifier.fillMaxWidth()) {
        Text(str.brandName, style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue700, modifier = Modifier.align(Alignment.Center))
        TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.CenterEnd)) { Text(str.skip, color = Sanatan.Muted) }
    }
}

/** One example notification: a small icon and a single line. */
@Composable
private fun Example(icon: ImageVector, line: String, index: Int, tint: Color = Sanatan.Blue700, bg: Color = Sanatan.Blue50) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().riseIn(index + 1).shadow(6.dp, shape).background(Sanatan.Card, shape)
            .border(1.dp, Sanatan.Border, shape).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint = tint, bg = bg, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Text(line, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
    }
}

/**
 * Onboarding step after notifications: an example of a ringing alarm, then exact alarms, lock-screen alarms and
 * battery, each with its state. The button opens whatever is still off, one at a time, then becomes Continue.
 */
@Composable
fun AlarmReadyStep(onNext: () -> Unit) {
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val resumed = rememberResumeTick()
    val exact = remember(resumed) { canExactAlarm(ctx) }
    val full = remember(resumed) { Build.VERSION.SDK_INT < 34 || canFullScreenAlarm(ctx) }
    val battery = remember(resumed) { ignoresBatteryOptimizations(ctx) }
    // Which settings pages the button has already opened, so a "no" is not asked again.
    var tried by rememberSaveable { mutableIntStateOf(0) }
    val asks = listOf<Pair<Boolean, () -> Unit>>(
        exact to { openExactAlarmSettings(ctx) },
        full to { openFullScreenSettings(ctx); Unit },
        battery to { openBatterySettings(ctx); Unit },
    )
    val next = asks.indices.firstOrNull { !asks[it].first && tried and (1 shl it) == 0 }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        StepHeader(onNext)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Text(str.alarmReadyTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(str.alarmReadyBody, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PhoneFrame(196.dp) { RingingExample() }
            Spacer(Modifier.height(16.dp))
            SCard { AlarmPermissionRows() }
            Spacer(Modifier.height(10.dp))
            Text(str.batteryNote, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
        }
        PrimaryButton(if (next != null) str.allow else str.continueLabel, onClick = {
            if (next == null) onNext() else { tried = tried or (1 shl next); asks[next].second() }
        }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
    }
}

/** A picture of an alarm going off; its Snooze and Stop do nothing. */
@Composable
private fun RingingExample() {
    val str = LocalFormat.current.str
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().padding(top = 46.dp).riseIn(1).shadow(8.dp, shape).background(Sanatan.Card, shape)
            .border(1.dp, Sanatan.Border, shape).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Outlined.Alarm, tint = Sanatan.Blue700, bg = Sanatan.Blue50, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(str.sampleAlarmTime, style = MaterialTheme.typography.headlineSmall)
                Text(str.sampleAlarmTitle, style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val pill = RoundedCornerShape(50)
            Text(str.sampleSnooze, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).background(Sanatan.Blue50, pill).padding(vertical = 10.dp))
            Text(str.sampleStop, style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).background(Sanatan.hero, pill).padding(vertical = 10.dp))
        }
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
        IconBadge(icon, tint = Sanatan.Blue700, bg = Sanatan.Blue50)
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
