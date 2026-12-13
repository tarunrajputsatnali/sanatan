package org.sanatan.app.ui.screens

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.sanatan.app.ui.theme.softTopEdge
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.foundation.layout.imePadding
import org.sanatan.app.ui.go
import org.sanatan.app.ui.back
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import org.sanatan.app.ui.riseIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.sanatan.app.APP_DOWNLOAD_URL
import org.sanatan.app.notify.ReminderScheduler
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.Routes
import org.sanatan.app.ui.app
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.DetailIcons
import org.sanatan.app.ui.components.ExpandableCard
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.IconTint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import org.sanatan.app.ui.components.PrimaryButton
import androidx.compose.material.icons.rounded.Bedtime
import org.sanatan.app.notify.DailyNotifier
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.ui.graphics.vector.ImageVector
import org.sanatan.app.ui.components.Divider
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SectionTitle
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.i18n.Lang
import org.sanatan.core.panchang.MonthSystem
import org.sanatan.core.panchang.Place

@Composable
fun SettingsScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize().softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
            Text(f.str.settings, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(12.dp))
            // Name, gender, city, month system and the clock are set once, so they have a page of their own.
            Column(Modifier.riseIn(0)) {
                SCard(onClick = { nav.go(Routes.PROFILE) }) {
                    LinkRow(Icons.Rounded.Face, f.str.profile, f.str.profileSummary)
                }
            }
            // Language stays here for a quick change: the label on the left, the two choices on the same line.
            Column(Modifier.riseIn(1)) {
                Spacer(Modifier.height(12.dp))
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Translate)
                        Spacer(Modifier.width(12.dp))
                        Text(f.str.language, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("English", s.lang == Lang.EN, { scope.launch { a.settings.setLang(Lang.EN) } })
                            Chip("हिन्दी", s.lang == Lang.HI, { scope.launch { a.settings.setLang(Lang.HI) } })
                        }
                    }
                    if (s.lang == Lang.HI) {
                        Spacer(Modifier.height(12.dp)); Divider()
                        ToggleRow(Icons.Rounded.Pin, f.str.devanagariDigits, s.devanagariDigits) { scope.launch { a.settings.setDevanagariDigits(it) } }
                    }
                }
            }
            Column(Modifier.riseIn(2)) {
                Spacer(Modifier.height(12.dp))
                SCard(onClick = { nav.go(Routes.HOLIDAY_SETTINGS) }) {
                    LinkRow(Icons.Rounded.BeachAccess, f.str.holidaySettings)
                }
                if (s.cycleAllowed) {
                    Spacer(Modifier.height(12.dp))
                    CycleSettingsCard(nav)
                }
                Spacer(Modifier.height(12.dp))
                SCard(onClick = { nav.go(Routes.PERMISSIONS) }) {
                    LinkRow(Icons.Rounded.GppGood, f.str.permissions, f.str.permissionsSummary)
                }
                Spacer(Modifier.height(12.dp))
                SCard(onClick = { nav.go(Routes.BACKUP) }) {
                    LinkRow(Icons.Rounded.CloudUpload, f.str.backup, f.str.backupSummary)
                }
            }
            Spacer(Modifier.height(12.dp))
            ExpandableCard(title = f.str.about, icon = Icons.Rounded.Info, subtitle = (if (f.lang == Lang.HI) "संस्करण " else "Version ") + versionName(ctx)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The app icon, as on the home screen.
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(
                        androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF0A63FF), androidx.compose.ui.graphics.Color(0xFF0442C4))))) {
                        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(org.sanatan.app.R.drawable.ic_launcher_foreground), null, modifier = Modifier.requiredSize(78.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(f.str.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(f.str.tagline, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(f.str.aboutTagline, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700)
                Spacer(Modifier.height(12.dp))
                Text(f.str.aboutFeaturesTitle, style = MaterialTheme.typography.titleSmall)
                for (line in f.str.aboutFeatures) BulletLine(line)
                Spacer(Modifier.height(12.dp))
                Text(f.str.aboutTryTitle, style = MaterialTheme.typography.titleSmall)
                for (line in f.str.aboutTry) BulletLine(line)
                Spacer(Modifier.height(14.dp))
                Text(f.str.aboutShareLine, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                PrimaryButton(f.str.shareApp, icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, f.str.shareAppMessage + APP_DOWNLOAD_URL)
                    ctx.startActivity(Intent.createChooser(send, f.str.shareApp))
                })
                Spacer(Modifier.height(10.dp))
                Text(f.str.cityData, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
            Spacer(Modifier.height(12.dp))
            SCard(onClick = { openStoreListing(ctx) }) {
                LinkRow(Icons.Rounded.Star, f.str.rateApp, f.str.rateAppNote)
            }
        }
    }
}

/** One row that opens something: an icon, a label, an optional line under it and an arrow. */
@Composable
private fun LinkRow(icon: ImageVector, title: String, note: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Sanatan.Muted)
    }
}

/** The app's Play Store page, where people rate it and leave feedback; the web page where there is no Play Store. */
private fun openStoreListing(ctx: Context) {
    for (uri in listOf("market://details?id=${ctx.packageName}", "https://play.google.com/store/apps/details?id=${ctx.packageName}")) {
        if (runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }.isSuccess) return
    }
}

/**
 * Settings > Permissions: Allow notifications and the alarm permissions on one page. The 7 AM App Notification
 * has no switch of its own; turning off Allow notifications stops it with everything else.
 */
@Composable
fun PermissionsScreen(nav: NavController) {
    val ctx = LocalContext.current
    val f = LocalFormat.current
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.permissions, onBack = { nav.back() })
            Column(Modifier.softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
                SCard {
                    // Read again whenever the app comes back (the user may have changed it in system settings).
                    val resumed = org.sanatan.app.ui.rememberResumeTick()
                    val allowed = remember(resumed) { notificationsAllowed(ctx) }
                    ToggleRow(Icons.Rounded.NotificationsActive, f.str.allowNotificationsToggle, allowed) {
                        if (it) AlertGate.ensure(ctx) {}
                        else ctx.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }
                }
                Spacer(Modifier.height(12.dp))
                AlarmPermissionsCard()
            }
        }
    }
}

/** Settings > Profile: name, gender, city, month system and 24-hour time. */
@Composable
fun ProfileScreen(nav: NavController) {
    val a = app()
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(f.str.profile, onBack = { nav.back() })
            Column(Modifier.softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
                ProfileCard()
                SectionTitle(f.str.city)
                SCard(onClick = { nav.go(Routes.CITY) }) {
                    LinkRow(Icons.Rounded.LocationOn, placeName(s.place, f.lang), "${a.cities.countryName(s.place.country)} · ${s.place.timeZone}")
                }
                SectionTitle(f.str.display)
                SCard {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBadge(DetailIcons.month, IconTint.Moon, IconTint.MoonBg)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.str.monthSystem, style = MaterialTheme.typography.titleSmall)
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip(f.str.purnimanta, s.monthSystem == MonthSystem.PURNIMANTA, { scope.launch { a.settings.setMonthSystem(MonthSystem.PURNIMANTA) } })
                                Chip(f.str.amanta, s.monthSystem == MonthSystem.AMANTA, { scope.launch { a.settings.setMonthSystem(MonthSystem.AMANTA) } })
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp)); Divider()
                    ToggleRow(Icons.Rounded.Schedule, f.str.timeFormat, s.use24h) { scope.launch { a.settings.setUse24h(it) } }
                }
            }
        }
    }
}

/** Settings > Profile: the name used in the morning greeting, and gender (Male hides the cycle feature). */
@Composable
fun ProfileCard() {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    var editingName by remember { mutableStateOf(false) }
    SCard {
        Row(Modifier.fillMaxWidth().clickable { editingName = true }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Face)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.str.yourName, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
                Text(s.name.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            Text(f.str.edit, style = MaterialTheme.typography.labelLarge, color = Sanatan.Blue700)
        }
        Spacer(Modifier.height(10.dp))
        Text(f.str.gender, style = MaterialTheme.typography.labelMedium, color = Sanatan.Muted)
        Spacer(Modifier.height(6.dp))
        GenderChips(s.gender) { g -> scope.launch { setGender(a, ctx, s.name, g) } }
    }
    if (editingName) {
        var text by remember { mutableStateOf(s.name) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text(f.str.yourName) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it.take(40) }, singleLine = true,
                    placeholder = { Text(f.str.yourNameHint) }, shape = RoundedCornerShape(14.dp))
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = {
                editingName = false
                scope.launch { a.settings.setProfile(text, s.gender) }
            }) { Text(f.str.save) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { editingName = false }) { Text(f.str.cancel) } },
            containerColor = Sanatan.Card,
        )
    }
}

/** Female / Male / Other; tapping the chosen one again clears it. */
@Composable
fun GenderChips(value: org.sanatan.app.data.Gender?, onChange: (org.sanatan.app.data.Gender?) -> Unit) {
    val f = LocalFormat.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((g, label) in listOf(org.sanatan.app.data.Gender.FEMALE to f.str.female, org.sanatan.app.data.Gender.MALE to f.str.male,
            org.sanatan.app.data.Gender.OTHER to f.str.otherGender)) {
            Chip(label, value == g, { onChange(if (value == g) null else g) })
        }
    }
}

/** Saves the profile; choosing Male turns the cycle feature off (dates kept) so its reminders stop too. */
suspend fun setGender(a: org.sanatan.app.SanatanApp, ctx: Context, name: String, g: org.sanatan.app.data.Gender?) {
    a.settings.setProfile(name, g)
    if (g == org.sanatan.app.data.Gender.MALE && a.cycle.current().enabled) {
        a.cycle.turnOff(deleteData = false)
        org.sanatan.app.notify.CycleReminder.reschedule(ctx)
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(Modifier.padding(top = 4.dp)) {
        Text("•", style = MaterialTheme.typography.bodyMedium, color = Sanatan.Blue600)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** "7:00 AM" / "07:00" / "7:00 पूर्वाह्न" for minutes after midnight. */
internal fun clock(min: Int, f: org.sanatan.app.ui.Format): String {
    val h24 = min / 60; val mm = (min % 60).toString().padStart(2, '0')
    val s = if (f.settings.use24h) "${h24.toString().padStart(2, '0')}:$mm" else {
        val h = if (h24 % 12 == 0) 12 else h24 % 12
        val ampm = if (f.lang == Lang.HI) (if (h24 < 12) "पूर्वाह्न" else "अपराह्न") else (if (h24 < 12) "AM" else "PM")
        "$h:$mm $ampm"
    }
    return f.digits(s)
}

@Composable
private fun WhenRow(icon: ImageVector, label: String, note: String, on: Boolean, time: String, onToggle: (Boolean) -> Unit, onPick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(note, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            if (on) Text(time, style = MaterialTheme.typography.titleSmall, color = Sanatan.Blue700,
                modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(Sanatan.Blue50)
                    .clickable(onClick = onPick).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Switch(checked = on, onCheckedChange = onToggle, modifier = Modifier.semantics { contentDescription = label }, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
    }
}

@Composable
internal fun TimeDialog(min: Int, is24: Boolean, onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    val f = LocalFormat.current
    val state = androidx.compose.material3.rememberTimePickerState(min / 60, min % 60, is24)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { androidx.compose.material3.TextButton(onClick = { onSet(state.hour * 60 + state.minute) }) { Text(f.str.ok) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(f.str.cancel) } },
        text = { androidx.compose.material3.TimePicker(state = state) },
        containerColor = Sanatan.Card,
    )
}

private fun versionName(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }.getOrDefault("")

@Composable
internal fun ToggleRow(icon: ImageVector, label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = value, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = label }, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
    }
}

fun placeName(p: Place, lang: Lang) = if (lang == Lang.HI) p.nameHi ?: p.name else p.name

@SuppressLint("MissingPermission")
private fun lastLocation(ctx: Context): Location? {
    val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
    return lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
}

@SuppressLint("MissingPermission")
private fun currentLocation(ctx: Context, onResult: (Location?) -> Unit) {
    val lm = ctx.getSystemService(LocationManager::class.java) ?: return onResult(null)
    val last = lastLocation(ctx)
    if (last != null) return onResult(last)
    if (Build.VERSION.SDK_INT >= 30) {
        val provider = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
        lm.getCurrentLocation(provider, null, ctx.mainExecutor) { onResult(it) }
    } else onResult(null)
}

@Composable
fun CityPickerScreen(onDone: () -> Unit, showTopBar: Boolean = true) {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val results by produceState<List<Place>>(emptyList(), query) { delay(150); value = a.cities.search(query) }

    var choosing by remember { mutableStateOf(false) }
    // One choice per visit: a double tap must not close two screens.
    fun choose(p: Place) {
        if (choosing) return
        choosing = true
        scope.launch {
            a.settings.setPlace(p)
            ReminderScheduler.reschedule(ctx)
            onDone()
        }
    }

    fun locate() {
        status = if (f.lang == Lang.HI) "स्थान खोजा जा रहा है…" else "Finding your location…"
        currentLocation(ctx) { loc ->
            if (loc == null) {
                status = if (f.lang == Lang.HI) "स्थान नहीं मिला। शहर खोजें।" else "Location not available. Search for your city."
            } else scope.launch {
                val p = a.cities.nearest(loc.latitude, loc.longitude)
                if (p != null) choose(p)
                else status = if (f.lang == Lang.HI) "स्थान नहीं मिला। शहर खोजें।" else "Location not available. Search for your city."
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else status = f.str.locationDenied
    }

    val pickerBody: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize()) {
            if (showTopBar) TopBar(f.str.city, onBack = onDone)
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(f.str.searchCity) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Sanatan.Muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Sanatan.Card, unfocusedContainerColor = Sanatan.Card,
                    unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 4.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
                item {
                    CityRow(Icons.Rounded.MyLocation, f.str.useLocation, status) {
                        if (hasCoarseLocation(ctx)) locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }
                if (query.isBlank() && s.recent.isNotEmpty()) {
                    item { Text(f.str.recent, style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
                    items(s.recent) { p -> CityRow(Icons.Rounded.History, placeName(p, f.lang), a.cities.countryName(p.country)) { choose(p) } }
                    item { Spacer(Modifier.height(8.dp)) }
                }
                items(results) { p ->
                    CityRow(Icons.Rounded.LocationOn, placeName(p, f.lang),
                        listOfNotNull(if (f.lang == Lang.HI) p.name else p.nameHi, a.cities.countryName(p.country)).joinToString(" · ")) { choose(p) }
                }
            }
        }
    }
    // Inside onboarding the page background is already there: a second one made a visible band under the title.
    if (showTopBar) Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) { pickerBody() } else Box(Modifier.fillMaxSize()) { pickerBody() }
}

@Composable
private fun CityRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Sanatan.Blue600, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (!sub.isNullOrBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
        }
    }
}
