package org.sanatan.app.ui

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.Arrangement
import org.sanatan.app.ui.theme.softGlow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    const val HOLIDAY_SETTINGS = "holiday_settings"
    const val PROFILE = "profile"
    const val PERMISSIONS = "permissions"
    const val BACKUP = "backup"
    const val SUGGESTED_LEAVES = "suggested_leaves"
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

private data class Tab(val route: String, val icon: ImageVector, val filled: ImageVector, val label: (Strings) -> String)

/** A vertical timeline: three moments on a line, each with its entry. The middle entry is shorter, for a little play. */
private object TimelineIcon {
    private fun dot(y: Float, r: Float) = "M6,${y - r}a$r,$r 0 1,1 0,${2 * r}a$r,$r 0 1,1 0,${-2 * r}z"
    private fun pill(y: Float, width: Float, r: Float) = "M${11f + r},${y - r}h${width - 2 * r}a$r,$r 0 0,1 0,${2 * r}h${2 * r - width}a$r,$r 0 0,1 0,${-2 * r}z"
    private val rows = listOf(5f to 11f, 12f to 8f, 19f to 11f)

    val filled: ImageVector by lazy {
        build("TimelineFilled") {
            solid("M5,5h2v14h-2z")
            for ((y, width) in rows) { solid(dot(y, 2.8f)); solid(pill(y, width, 2.1f)) }
        }
    }
    val outlined: ImageVector by lazy {
        build("TimelineOutlined") {
            solid("M5.25,7.4h1.5v2.2h-1.5zM5.25,14.4h1.5v2.2h-1.5z")
            for ((y, width) in rows) { line(dot(y, 2f)); line(pill(y, width, 1.8f)) }
        }
    }

    private fun build(name: String, paths: ImageVector.Builder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(paths).build()
    private fun ImageVector.Builder.solid(d: String) { addPath(addPathNodes(d), fill = SolidColor(Color.Black)) }
    private fun ImageVector.Builder.line(d: String) { addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = 1.5f) }
}

private val tabRoutes = setOf(Routes.CALENDAR, Routes.FESTIVALS, Routes.REMINDERS, Routes.SETTINGS)

/** Two tabs each side of the raised + button. Today's Panchang is reached from the Calendar. */
private val tabs = listOf(
    Tab(Routes.CALENDAR, Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth) { it.calendar },
    Tab(Routes.FESTIVALS, TimelineIcon.outlined, TimelineIcon.filled) { it.occasions },
    Tab(Routes.REMINDERS, Icons.Outlined.NotificationsNone, Icons.Rounded.Notifications) { it.alertsTab },
    Tab(Routes.SETTINGS, Icons.Outlined.Settings, Icons.Rounded.Settings) { it.settings },
)

@Composable
private fun Main(startRoute: String?) {
    val nav = rememberNavController()
    // Tapping the tab you are already in returns it to its first screen, fresh (month, filters, scroll).
    val resets = remember { mutableStateMapOf<String, Int>() }
    val extra = org.sanatan.core.text.SafeRoute.check(startRoute)?.takeIf { it != Routes.TODAY && it != Routes.CALENDAR && it.isNotBlank() }
    LaunchedEffect(extra) { if (extra != null) nav.navigate(extra) { launchSingleTop = true } }
    val reduced = LocalReducedMotion.current
    // The bar floats over the screens, which run underneath it and show through its glass.
    val backdrop = androidx.compose.ui.graphics.rememberGraphicsLayer()
    var barHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val barSpace = with(LocalDensity.current) { barHeight.toDp() }
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = Sanatan.PageBottom) {
    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalBarSpace provides barSpace) {
        // Tabs cross-fade; inner screens slide in a little from the right and back out (iOS-like, but short).
        // consumeWindowInsets: screens already keep clear of the bar, so imePadding in them adds only the rest.
        NavHost(
            nav, startDestination = Routes.CALENDAR,
            modifier = Modifier.fillMaxSize().captureBackdrop(backdrop)
                .consumeWindowInsets(androidx.compose.foundation.layout.PaddingValues(bottom = barSpace)),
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
            composable(Routes.PROFILE) { org.sanatan.app.ui.screens.ProfileScreen(nav) }
            composable(Routes.PERMISSIONS) { org.sanatan.app.ui.screens.PermissionsScreen(nav) }
            composable(Routes.BACKUP) { org.sanatan.app.ui.screens.BackupScreen(nav) }
            composable(Routes.HOLIDAY_SETTINGS) { org.sanatan.app.ui.screens.HolidaySettingsScreen(nav) }
            composable(Routes.SUGGESTED_LEAVES) { org.sanatan.app.ui.screens.SuggestedLeavesScreen(nav) }
            composable("day/{d}") { DayScreen(nav, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("muhurat/{d}") { MuhuratScreen(nav, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("annual/{y}") { AnnualScreen(nav, it.arguments?.getString("y")!!.toInt()) }
            composable("event/new/{d}") { EventEditScreen(nav, null, LocalDate.parse(it.arguments?.getString("d")!!)) }
            composable("event/edit/{id}") { EventEditScreen(nav, it.arguments?.getString("id")!!, null) }
            composable(org.sanatan.app.ui.screens.CYCLE_SETUP_ROUTE) { org.sanatan.app.ui.screens.CycleSetupScreen(nav) }
            composable(org.sanatan.app.ui.screens.CYCLE_DASHBOARD_ROUTE) { org.sanatan.app.ui.screens.CycleDashboardScreen(nav) }
            composable(org.sanatan.app.notify.CycleReminder.LOG_ROUTE) { org.sanatan.app.ui.screens.CycleLogScreen(nav) }
            composable("festival/{k}") { FestivalDetailScreen(nav, it.arguments?.getString("k")!!) }
        }
    }
    BottomBar(nav, backdrop, Modifier.align(Alignment.BottomCenter).onSizeChanged { barHeight = it.height }) { r -> resets[r] = (resets[r] ?: 0) + 1 }
    }
    }
}

/**
 * A floating glass pill above the system bar, over the screen content: two tabs each side of the + button, with a highlight capsule
 * that slides (and stretches on the way) to the selected tab. Screens add [LocalBarSpace] so nothing stays hidden.
 */
@Composable
private fun BottomBar(nav: NavHostController, backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer, modifier: Modifier, onReset: (String) -> Unit) {
    val str = LocalFormat.current.str
    val today = todayIn(LocalSettings.current.place.timeZone)
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    // The tab whose screens are showing: the last tab screen opened (inner screens such as a day keep it).
    var activeTab by rememberSaveable { mutableStateOf(Routes.CALENDAR) }
    LaunchedEffect(current) { if (tabs.any { it.route == current }) activeTab = current!! }
    val reduced = LocalReducedMotion.current
    val dark = Sanatan.dark
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(34.dp)
    val activeIndex = tabs.indexOfFirst { it.route == activeTab }.coerceAtLeast(0)
    val slot = if (activeIndex < tabs.size / 2) activeIndex else activeIndex + 1 // the + takes the middle slot

    // The two edges of the capsule move at different speeds: the leading one first, so it stretches and settles.
    val move = updateTransition(slot, label = "tabSlot")
    fun spec(leading: Boolean) = if (reduced) snap<Float>() else spring(dampingRatio = 0.82f, stiffness = if (leading) 700f else 280f)
    val left by move.animateFloat({ spec(targetState < initialState) }, label = "capsuleLeft") { it.toFloat() }
    val right by move.animateFloat({ spec(targetState > initialState) }, label = "capsuleRight") { it + 1f }

    // Where the pill sits over the screen, to show the right part of it blurred behind the glass.
    val scratch = androidx.compose.ui.graphics.rememberGraphicsLayer()
    var at by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                // The pill's place in the screen: its own spot inside the bar plus the bar's spot.
                .onGloballyPositioned { at = it.positionInRoot() }
                .softGlow({ if (dark) Color(0x80000000) else Color(0x381E3FAE) }, corner = 34.dp)
                .clip(shape)
                .drawBehind { if (canBlurBackdrop) drawBlurred(backdrop, scratch, at, 16.dp.toPx()) }
                // See-through where the blur works, nearly solid where it does not, so labels always read.
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        if (dark) listOf(Color(0xFF26314C).copy(alpha = if (canBlurBackdrop) 0.48f else 0.95f), Color(0xFF131A2C).copy(alpha = if (canBlurBackdrop) 0.56f else 0.95f))
                        else listOf(Color.White.copy(alpha = if (canBlurBackdrop) 0.52f else 0.96f), Color(0xFFE7EFFF).copy(alpha = if (canBlurBackdrop) 0.40f else 0.94f)),
                    ),
                )
                .border(1.dp, androidx.compose.ui.graphics.Brush.verticalGradient(
                    if (dark) listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))
                    else listOf(Color.White.copy(alpha = 0.95f), Color(0xFF9DB7F5).copy(alpha = 0.60f))), shape)
                .padding(5.dp),
        ) {
            // The capsule, drawn behind the tabs.
            Box(
                Modifier.matchParentSize().drawBehind {
                    val w = size.width / (tabs.size + 1)
                    drawRoundRect(
                        if (dark) Color.White.copy(alpha = 0.14f) else Color(0xFF2563EB).copy(alpha = 0.13f),
                        topLeft = androidx.compose.ui.geometry.Offset(left * w, 0f),
                        size = androidx.compose.ui.geometry.Size((right - left) * w, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                    )
                },
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, t ->
                    if (i == tabs.size / 2) PlusButton(Modifier.weight(1f)) {
                        val s = nav.currentBackStackEntry?.destination?.route
                        if (s?.startsWith("event/") != true) nav.go(Routes.addEvent(today))
                    }
                    val selected = activeTab == t.route
                    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val c by androidx.compose.animation.animateColorAsState(
                        if (selected) (if (dark) Color.White else Sanatan.Blue700) else Sanatan.Muted, Motion.medium(reduced), label = "tabColor",
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .pressScale(press, 0.92f)
                            .selectable(selected = selected, interactionSource = press, indication = null, role = androidx.compose.ui.semantics.Role.Tab) {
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
                            }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(if (selected) t.filled else t.icon, null, tint = c, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(2.dp))
                        // Tab labels grow only a little with large text (system bars do the same) and keep to one line.
                        val d = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, 1.15f))) {
                            Text(t.label(str), style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, color = c,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

/** The + in the middle of the pill: a blue circle that opens Add Event for today. */
@Composable
private fun PlusButton(modifier: Modifier, onClick: () -> Unit) {
    val str = LocalFormat.current.str
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(modifier.heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .pressScale(press, 0.92f)
                .size(52.dp)
                .shadow(6.dp, androidx.compose.foundation.shape.CircleShape, ambientColor = Color(0xFF2563EB), spotColor = Color(0xFF2563EB))
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Sanatan.hero)
                .border(1.dp, Color.White.copy(alpha = 0.35f), androidx.compose.foundation.shape.CircleShape)
                .clickable(interactionSource = press, indication = androidx.compose.foundation.LocalIndication.current,
                    role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
                .semantics { contentDescription = str.addEventShort },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(28.dp))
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
