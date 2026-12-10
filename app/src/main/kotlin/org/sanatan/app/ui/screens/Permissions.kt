package org.sanatan.app.ui.screens

import android.Manifest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

fun hasNotificationPermission(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

fun requestNotificationPermission(ctx: Context) {
    if (hasNotificationPermission(ctx)) return
    val act = ctx.findActivity() ?: return
    if (Build.VERSION.SDK_INT >= 33) ActivityCompat.requestPermissions(act, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
}

fun canExactAlarm(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

fun openExactAlarmSettings(ctx: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Some phones lack this settings page: fall back to the app's own settings page.
        runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
            .recoverCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }
    }
}

fun hasCoarseLocation(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** False when the phone's battery saver may delay or stop the app's alarms. */
fun ignoresBatteryOptimizations(ctx: Context): Boolean =
    ctx.getSystemService(android.os.PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) ?: true

/** Android 14+: whether reminders may open full screen over the lock screen. */
fun canFullScreenAlarm(ctx: Context): Boolean = Build.VERSION.SDK_INT < 34 ||
    ctx.getSystemService(android.app.NotificationManager::class.java)?.canUseFullScreenIntent() ?: true

fun openNotificationSettings(ctx: Context) = runCatching {
    ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
}

fun openBatterySettings(ctx: Context) = runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    .recoverCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }

fun openFullScreenSettings(ctx: Context) = runCatching {
    if (Build.VERSION.SDK_INT >= 34) ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
}

/** True when the app may show notifications: permission granted and not switched off in the phone's settings. */
fun notificationsAllowed(ctx: Context): Boolean =
    hasNotificationPermission(ctx) && androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()

/**
 * Every time the user turns on a notification or reminder, [AlertGate.ensure] checks that notifications are
 * allowed for the app in the phone's settings. If not, it asks (Android 13+ system prompt, or a short note with a
 * button to the app's notification settings), and turns the alert on only once allowed: declined leaves it off.
 * For reminders (alarms) it also points to exact and full-screen alarm settings when those are off.
 */
object AlertGate {
    class Request(val alarm: Boolean, val onAllowed: () -> Unit, val onDeclined: () -> Unit)

    var pending by androidx.compose.runtime.mutableStateOf<Request?>(null)
        internal set

    fun ensure(ctx: Context, alarm: Boolean = false, onDeclined: () -> Unit = {}, onAllowed: () -> Unit) {
        if (notificationsAllowed(ctx) && (!alarm || (canExactAlarm(ctx) && canFullScreenAlarm(ctx)))) { onAllowed(); return }
        pending = Request(alarm, onAllowed, onDeclined)
    }
}

/** Shows the prompts of [AlertGate]. Placed once at the root of the app. */
@androidx.compose.runtime.Composable
fun AlertGateHost() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val str = org.sanatan.app.ui.LocalFormat.current.str
    val req = AlertGate.pending
    // 0 nothing shown, 1 system prompt running, 2 note about notification settings, 3 note about alarm settings
    var stage by androidx.compose.runtime.remember(req) { androidx.compose.runtime.mutableIntStateOf(0) }
    val resumed = org.sanatan.app.ui.rememberResumeTick()
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> stage = if (granted && notificationsAllowed(ctx)) 10 else 2 }
    if (req == null) return
    fun done(allowed: Boolean) {
        AlertGate.pending = null
        if (allowed) req.onAllowed() else req.onDeclined()
    }
    fun afterNotifications() {
        if (req.alarm && !(canExactAlarm(ctx) && canFullScreenAlarm(ctx))) stage = 3 else done(true)
    }
    androidx.compose.runtime.LaunchedEffect(req, stage, resumed) {
        when (stage) {
            0 -> if (notificationsAllowed(ctx)) afterNotifications()
                else if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission(ctx)) { stage = 1; launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                else stage = 2
            10 -> afterNotifications()
            // Back from the phone's settings with notifications now on: carry on.
            2 -> if (notificationsAllowed(ctx)) afterNotifications()
        }
    }
    when (stage) {
        2 -> androidx.compose.material3.AlertDialog(
            onDismissRequest = { done(false) },
            title = { androidx.compose.material3.Text(str.notifOffTitle) },
            text = { androidx.compose.material3.Text(str.notifOffBody) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { openNotificationSettings(ctx) }) { androidx.compose.material3.Text(str.openSettings) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { done(false) }) { androidx.compose.material3.Text(str.notNow) } },
            containerColor = androidx.compose.ui.graphics.Color.White,
        )
        // The reminder is saved either way (it still rings, maybe a little late); this only explains how to make it exact.
        3 -> androidx.compose.material3.AlertDialog(
            onDismissRequest = { done(true) },
            title = { androidx.compose.material3.Text(str.alarmSettingsTitle) },
            text = { androidx.compose.material3.Text(if (!canExactAlarm(ctx)) str.exactAlarmNote else str.alarmNeedsFullScreen) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                if (!canExactAlarm(ctx)) openExactAlarmSettings(ctx) else openFullScreenSettings(ctx)
                done(true)
            }) { androidx.compose.material3.Text(str.openSettings) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { done(true) }) { androidx.compose.material3.Text(str.notNow) } },
            containerColor = androidx.compose.ui.graphics.Color.White,
        )
    }
}
