package org.sanatan.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.datetime.LocalDate
import org.sanatan.app.SanatanApp
import org.sanatan.app.data.AppSettings
import org.sanatan.app.ui.screens.AnnualScreen
import org.sanatan.app.ui.screens.CalendarScreen
import org.sanatan.app.ui.screens.CityPickerScreen
import org.sanatan.app.ui.screens.DayScreen
import org.sanatan.app.ui.screens.FestivalDetailScreen
import org.sanatan.app.ui.screens.FestivalsScreen
import org.sanatan.app.ui.screens.MuhuratScreen
import org.sanatan.app.ui.screens.OnboardingScreen
import org.sanatan.app.ui.screens.RemindersScreen
import org.sanatan.app.ui.screens.SettingsScreen
import org.sanatan.app.ui.screens.EventEditScreen
import org.sanatan.app.ui.theme.Sanatan

val LocalSettings = staticCompositionLocalOf { AppSettings() }
val LocalFormat = staticCompositionLocalOf { Format(AppSettings()) }

@Composable
fun app(): SanatanApp = LocalContext.current.applicationContext as SanatanApp

object Routes {
    /** The old Today tab, removed in Dec 2026: links to it (widget, notifications) open the Calendar. */
    const val TODAY = "today"
    const val CALENDAR = "calendar"
    const val FESTIVALS = "festivals"
    const val REMINDERS = "reminders"
    const val SETTINGS = "settings"
    const val CITY = "city"
    fun day(d: LocalDate) = "day/$d"
    fun muhurat(d: LocalDate) = "muhurat/$d"
    fun annual(y: Int) = "annual/$y"
    fun addEvent(d: LocalDate) = "event/new/$d"
    fun editEvent(id: String) = "event/edit/${android.net.Uri.encode(id)}"
    fun festival(key: String) = "festival/${android.net.Uri.encode(key)}"
}

@Composable
fun Root(startRoute: String? = null) {
    val a = app()
    val state by a.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val s = state ?: return
    // One Format per settings value, not one per recomposition.
    val format = remember(s) { Format(s) }
    CompositionLocalProvider(LocalSettings provides s, LocalFormat provides format) {
        val update by org.sanatan.app.data.VersionGate.state.collectAsStateWithLifecycle()
        val reduced = LocalReducedMotion.current
        if (update.required) UpdateRequiredScreen(update)
        else androidx.compose.animation.Crossfade(if (!s.onboarded) 0 else if (!s.profileAsked) 1 else 2, animationSpec = Motion.medium(reduced), label = "onboarding") { stage ->
            when (stage) {
                0 -> OnboardingScreen()
                // Set up before Name / Gender were asked: the same single screen, once.
                1 -> org.sanatan.app.ui.components.Page(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                    org.sanatan.app.ui.screens.ProfileForm(LocalFormat.current.str.continueLabel, showWelcome = false) {}
                }
                else -> Main(startRoute)
            }
        }
        // Asks to allow notifications whenever an alert is turned on while they are off on the phone.
        org.sanatan.app.ui.screens.AlertGateHost()
    }
}

private data class Tab(val route: String, val icon: ImageVector, val label: (Strings) -> String)

private val tabRoutes = setOf(Routes.CALENDAR, Routes.FESTIVALS, Routes.REMINDERS, Routes.SETTINGS)

/** Two tabs each side of the raised + button. Today's Panchang is reached from the Calendar. */
private val tabs = listOf(
    Tab(Routes.CALENDAR, Icons.Outlined.CalendarMonth) { it.calendar },
    Tab(Routes.FESTIVALS, Icons.Outlined.Checklist) { it.occasions },
    Tab(Routes.REMINDERS, Icons.Outlined.NotificationsNone) { it.alertsTab },
    Tab(Routes.SETTINGS, Icons.Outlined.Settings) { it.settings },
)

@Composable
private fun Main(startRoute: String?) {
    val nav = rememberNavController()
    // Tapping the tab you are already in returns it to its first screen, fresh (month, filters, scroll).
    val resets = remember { mutableStateMapOf<String, Int>() }
    val extra = startRoute?.takeIf { it != Routes.TODAY && it != Routes.CALENDAR && it.isNotBlank() }
    LaunchedEffect(extra) { if (extra != null) nav.navigate(extra) { launchSingleTop = true } }
    val reduced = LocalReducedMotion.current
    Scaffold(containerColor = Sanatan.PageBottom, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = { BottomBar(nav) { r -> resets[r] = (resets[r] ?: 0) + 1 } }) { padding ->
        // Tabs cross-fade; inner screens slide in a little from the right and back out (iOS-like, but short).
        // consumeWindowInsets: the bottom bar already covers the navigation bar, so imePadding below adds only the rest.
        NavHost(
            nav, startDestination = Routes.CALENDAR,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = {
                if (reduced) EnterTransition.None
                else if (targetState.destination.route in tabRoutes) fadeIn(tween(Motion.MEDIUM, easing = Motion.Standard))
                else slideInHorizontally(tween(Motion.SLOW, easing = Motion.Decelerate)) { it / 5 } + fadeIn(tween(Motion.MEDIUM, easing = Motion.Standard))
            },
            exitTransition = {
                if (reduced) ExitTransition.None
                else if (targetState.destination.route in tabRoutes) fadeOut(tween(Motion.FAST, easing = Motion.Accelerate))
                else slideOutHorizontally(tween(Motion.SLOW, easing = Motion.Decelerate)) { -it / 12 } + fadeOut(tween(Motion.SLOW, easing = Motion.Standard), 0.6f)
            },
            popEnterTransition = {
                if (reduced) EnterTransition.None
                else slideInHorizontally(tween(Motion.SLOW, easing = Motion.Decelerate)) { -it / 12 } + fadeIn(tween(Motion.MEDIUM, easing = Motion.Standard), 0.6f)
            },
            popExitTransition = {
                if (reduced) ExitTransition.None
                else slideOutHorizontally(tween(Motion.MEDIUM, easing = Motion.Accelerate)) { it / 5 } + fadeOut(tween(Motion.MEDIUM, easing = Motion.Accelerate))
            },
        ) {
            composable(Routes.CALENDAR) { key(resets[Routes.CALENDAR] ?: 0) { CalendarScreen(nav) } }
            composable(Routes.FESTIVALS) { key(resets[Routes.FESTIVALS] ?: 0) { FestivalsScreen(nav) } }
            composable(Routes.REMINDERS) { key(resets[Routes.REMINDERS] ?: 0) { RemindersScreen(nav) } }
            composable(Routes.SETTINGS) { key(resets[Routes.SETTINGS] ?: 0) { SettingsScreen(nav) } }
            composable(Routes.CITY) { CityPickerScreen(onDone = { nav.popBackStack() }) }
            composable("day/{d}") { DayScreen(nav, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("muhurat/{d}") { MuhuratScreen(nav, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("annual/{y}") { AnnualScreen(nav, it.arguments?.getString("y")!!.toInt()) }
            composable("event/new/{d}") { EventEditScreen(nav, null, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("event/edit/{id}") { EventEditScreen(nav, it.arguments?.getString("id")!!, null) }
            composable(org.sanatan.app.ui.screens.CYCLE_SETUP_ROUTE) { org.sanatan.app.ui.screens.CycleSetupScreen(nav) }
            composable(org.sanatan.app.notify.CycleReminder.LOG_ROUTE) { org.sanatan.app.ui.screens.CycleLogScreen(nav) }
            composable("festival/{k}") { FestivalDetailScreen(nav, it.arguments?.getString("k")!!) }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, onReset: (String) -> Unit) {
    val str = LocalFormat.current.str
    val today = todayIn(LocalSettings.current.place.timeZone)
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    // The tab whose screens are showing: the last tab screen opened (inner screens such as a day keep it).
    var activeTab by rememberSaveable { mutableStateOf(Routes.CALENDAR) }
    LaunchedEffect(current) { if (tabs.any { it.route == current }) activeTab = current!! }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Sanatan.GlassFill.copy(alpha = if (Sanatan.dark) 0.80f else 0.78f))
            // The bar's top line stops short of the raised + button, so it does not cross its white ring.
            .drawBehind {
                val gap = 36.dp.toPx(); val mid = size.width / 2; val w = 1.dp.toPx()
                drawRect(Sanatan.Border, topLeft = androidx.compose.ui.geometry.Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(mid - gap, w))
                drawRect(Sanatan.Border, topLeft = androidx.compose.ui.geometry.Offset(mid + gap, 0f), size = androidx.compose.ui.geometry.Size(size.width - mid - gap, w))
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 6.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
    ) {
        val reduced = LocalReducedMotion.current
        tabs.forEachIndexed { i, t ->
            if (i == tabs.size / 2) PlusButton(Modifier.weight(1f)) {
                val s = nav.currentBackStackEntry?.destination?.route
                if (s?.startsWith("event/") != true) nav.go(Routes.addEvent(today))
            }
            val selected = activeTab == t.route
            val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(interactionSource = press, indication = null, role = androidx.compose.ui.semantics.Role.Tab) {
                        if (selected) {
                            if (current != t.route) nav.popBackStack(t.route, inclusive = false)
                            onReset(t.route)
                        } else {
                            activeTab = t.route
                            nav.navigate(t.route) {
                                popUpTo(Routes.CALENDAR) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Selected tab: a soft blue pill grows behind the icon; colours ease between states.
                val c by androidx.compose.animation.animateColorAsState(if (selected) Sanatan.Blue700 else Sanatan.Muted, Motion.medium(reduced), label = "tabColor")
                val pill by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f, Motion.bouncy(reduced), label = "tabPill")
                Box(Modifier.pressScale(press, 0.92f).size(width = 56.dp, height = 30.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.matchParentSize().graphicsLayer { alpha = pill.coerceIn(0f, 1f); scaleX = 0.6f + 0.4f * pill; scaleY = 0.85f + 0.15f * pill }
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(15.dp)).background(Sanatan.Blue50),
                    )
                    Icon(t.icon, null, tint = c, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(2.dp))
                // Tab labels stay near normal size (system bars do the same) and never get cut: smaller text, one line.
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, 1.0f))) {
                    Text(t.label(str), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = c,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 2.dp))
                }
            }
        }
    }
}

/**
 * The raised + in the middle of the bottom bar: a blue circle that sits a little above the bar, with a soft
 * shadow, and opens Add Event for today.
 */
@Composable
private fun PlusButton(modifier: Modifier, onClick: () -> Unit) {
    val str = LocalFormat.current.str
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .offset(y = (-14).dp)
                .pressScale(press, 0.92f)
                .size(56.dp)
                .drawBehind {
                    // A soft blue halo that fades smoothly to nothing: strongest at the button's edge, gone 16dp out.
                    val inner = size.minDimension / 2f
                    val outer = inner + 8.dp.toPx()
                    val tint = if (Sanatan.dark) Color(0xFF5B9BFF) else Color(0xFF2563EB)
                    val k = if (Sanatan.dark) 0.5f else 0.8f // a touch stronger on the light page, where blue on white needs it to show
                    drawCircle(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            0f to Color.Transparent, (inner * 0.9f / outer) to tint.copy(alpha = 0.34f * k),
                            (inner + (outer - inner) * 0.35f) / outer to tint.copy(alpha = 0.16f * k),
                            (inner + (outer - inner) * 0.7f) / outer to tint.copy(alpha = 0.05f * k), 1f to Color.Transparent,
                            center = center, radius = outer,
                        ),
                        radius = outer,
                    )
                }
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Sanatan.hero)
                .border(3.dp, Sanatan.Card, androidx.compose.foundation.shape.CircleShape)
                .clickable(interactionSource = press, indication = androidx.compose.foundation.LocalIndication.current,
                    role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
                .semantics { contentDescription = str.addEventShort },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Suppress("unused")
private fun Modifier.fill() = this.fillMaxSize()

/** Blocks the app until the user installs a newer version. Cannot be dismissed. */
@Composable
private fun UpdateRequiredScreen(u: org.sanatan.app.data.UpdateState) {
    val f = LocalFormat.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(Modifier.fillMaxSize().background(Sanatan.hero))
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(f.str.updateTitle) },
        text = { Text((if (f.lang == org.sanatan.core.i18n.Lang.HI) u.messageHi else u.message).ifBlank { f.str.updateBody }) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u.url))) }
            }) { Text(f.str.updateButton) }
        },
        containerColor = Sanatan.Card,
    )
}
