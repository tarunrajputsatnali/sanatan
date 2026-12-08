package org.sanatan.app.ui.screens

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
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
import org.sanatan.app.SOURCE_URL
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Translate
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
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(f.str.settings, style = MaterialTheme.typography.titleLarge, color = Sanatan.Blue700, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            SectionTitle(f.str.city)
            SCard(onClick = { nav.navigate(Routes.CITY) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Outlined.LocationOn)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(placeName(s.place, f.lang), style = MaterialTheme.typography.titleSmall)
                        Text("${a.cities.countryName(s.place.country)} · ${s.place.timeZone}", style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Sanatan.Muted)
                }
            }
            SectionTitle(f.str.language)
            SCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Outlined.Translate)
                    Spacer(Modifier.width(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("English", s.lang == Lang.EN, { scope.launch { a.settings.setLang(Lang.EN) } })
                        Chip("हिन्दी", s.lang == Lang.HI, { scope.launch { a.settings.setLang(Lang.HI) } })
                    }
                }
            }
            SectionTitle(f.str.monthSystem)
            SCard {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(DetailIcons.month, IconTint.Moon, IconTint.MoonBg)
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(f.str.purnimanta, s.monthSystem == MonthSystem.PURNIMANTA, { scope.launch { a.settings.setMonthSystem(MonthSystem.PURNIMANTA) } })
                        Chip(f.str.amanta, s.monthSystem == MonthSystem.AMANTA, { scope.launch { a.settings.setMonthSystem(MonthSystem.AMANTA) } })
                    }
                }
            }
            SectionTitle(f.str.settings)
            SCard {
                ToggleRow(Icons.Outlined.Schedule, f.str.timeFormat, s.use24h) { scope.launch { a.settings.setUse24h(it) } }
                if (s.lang == Lang.HI) {
                    Divider()
                    ToggleRow(Icons.Outlined.Pin, f.str.devanagariDigits, s.devanagariDigits) { scope.launch { a.settings.setDevanagariDigits(it) } }
                }
                Divider()
                ToggleRow(Icons.Outlined.NotificationsNone, f.str.notifications, hasNotificationPermission(ctx)) {
                    if (it) requestNotificationPermission(ctx)
                    else ctx.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                }
            }
            SectionTitle(if (s.lang == Lang.HI) "स्वचालित सूचनाएँ" else "Automatic notifications")
            ExpandableCard(
                title = if (s.lang == Lang.HI) "क्या सूचित करें" else "What to notify",
                icon = Icons.Outlined.NotificationsNone,
                subtitle = if (s.lang == Lang.HI) "सुबह 7 बजे, और विशेष दिन से पहले शाम 6 बजे" else "7 AM daily, and 6 PM before special days",
            ) {
                for (t in org.sanatan.app.data.NotifyType.entries) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (s.lang == Lang.HI) t.hi else t.en, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = s.notifies(t), onCheckedChange = { on -> scope.launch { a.settings.setNotify(t, on) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            ExpandableCard(title = f.str.about, icon = Icons.Outlined.Info, subtitle = "Sanatan ${versionName(ctx)} · AGPL-3.0") {
                Text(f.str.aboutText, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(f.str.sourceCode + ": " + SOURCE_URL, style = MaterialTheme.typography.bodySmall, color = Sanatan.Blue700,
                    modifier = Modifier.clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) })
                Spacer(Modifier.height(6.dp))
                Text(f.str.cityData, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                Text((if (f.lang == Lang.HI) "संस्करण " else "Version ") + versionName(ctx), style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
        }
    }
}

private fun versionName(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }.getOrDefault("")

@Composable
private fun ToggleRow(icon: ImageVector, label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Sanatan.Blue600))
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

    fun choose(p: Place) = scope.launch {
        a.settings.setPlace(p)
        ReminderScheduler.reschedule(ctx)
        onDone()
    }

    fun locate() {
        status = if (f.lang == Lang.HI) "स्थान खोजा जा रहा है…" else "Finding your location…"
        currentLocation(ctx) { loc ->
            if (loc == null) {
                status = if (f.lang == Lang.HI) "स्थान नहीं मिला। शहर खोजें।" else "Location not available. Search for your city."
            } else scope.launch {
                val p = a.cities.nearest(loc.latitude, loc.longitude)
                if (p != null) choose(p)
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) locate() }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            if (showTopBar) TopBar(f.str.city, onBack = onDone)
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(f.str.searchCity) },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Sanatan.Muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                    unfocusedBorderColor = Sanatan.Border, focusedBorderColor = Sanatan.Blue600),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                item {
                    CityRow(Icons.Outlined.MyLocation, f.str.useLocation, status) {
                        if (hasCoarseLocation(ctx)) locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }
                if (query.isBlank() && s.recent.isNotEmpty()) {
                    item { Text(f.str.recent, style = MaterialTheme.typography.titleSmall, color = Sanatan.Muted, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
                    items(s.recent) { p -> CityRow(Icons.Outlined.History, placeName(p, f.lang), a.cities.countryName(p.country)) { choose(p) } }
                    item { Spacer(Modifier.height(8.dp)) }
                }
                items(results) { p ->
                    CityRow(Icons.Outlined.LocationOn, placeName(p, f.lang),
                        listOfNotNull(if (f.lang == Lang.HI) p.name else p.nameHi, a.cities.countryName(p.country)).joinToString(" · ")) { choose(p) }
                }
            }
        }
    }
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
