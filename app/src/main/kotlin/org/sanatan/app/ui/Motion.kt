package org.sanatan.app.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * One motion language for the whole app: short, eased, never bouncy.
 * Durations follow the 150 to 350 ms range; [LocalReducedMotion] turns movement off.
 */
object Motion {
    /** Material "emphasized decelerate": quick start, soft landing. Used for things arriving. */
    val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    /** Standard ease for things changing in place. */
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** Things leaving: accelerate away. */
    val Accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val FAST = 150
    const val MEDIUM = 250
    const val SLOW = 320

    fun <T> fast(reduced: Boolean): FiniteAnimationSpec<T> = if (reduced) snap() else tween(FAST, easing = Standard)
    fun <T> medium(reduced: Boolean): FiniteAnimationSpec<T> = if (reduced) snap() else tween(MEDIUM, easing = Standard)
    /** A soft spring with just a hint of overshoot: taps, tab pills and chips settle smoothly. */
    fun <T> bouncy(reduced: Boolean): FiniteAnimationSpec<T> = if (reduced) snap() else spring(dampingRatio = 0.72f, stiffness = 420f)
}

/** True when the phone asks for no animations (Accessibility > Remove animations, or animator scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    // Re-read on resume: the setting can change while the app is in the background.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return remember(tick) {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) == 0f
    }
}

/**
 * Fade and rise into place the first time this is shown, one after another by [index] (a 45 ms step, capped).
 * A negative index, or reduced motion, shows it at once. Uses graphicsLayer, so it never re-lays-out.
 */
fun Modifier.riseIn(index: Int = 0): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val k = remember { Animatable(if (reduced || index < 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (k.value < 1f) {
            delay(index.coerceAtMost(7) * 45L)
            k.animateTo(1f, tween(320, easing = Motion.Decelerate))
        }
    }
    Modifier.graphicsLayer { alpha = k.value; translationY = (1f - k.value) * 14.dp.toPx() }
}

/** A gentle shrink while pressed (0.97), released with the same ease. Pair with clickable(interactionSource = source). */
fun Modifier.pressScale(source: InteractionSource, scale: Float = 0.97f): Modifier = this.then(PressScaleElement(source, scale))

private fun PressScaleElement(source: InteractionSource, scale: Float): Modifier = Modifier.composed {
    val pressed by source.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val s by animateFloatAsState(if (pressed && !reduced) scale else 1f, if (pressed) tween(90, easing = Motion.Standard) else Motion.bouncy(reduced), label = "press")
    Modifier.graphicsLayer { scaleX = s; scaleY = s }
}

/**
 * Today's date in [zone] that stays right: it moves on at midnight while the screen is open,
 * and is checked again whenever the app comes back to the foreground.
 */
@Composable
fun todayIn(zone: String): LocalDate {
    val tz = remember(zone) { TimeZone.of(zone) }
    var today by remember(zone) { mutableStateOf(Clock.System.now().toLocalDateTime(tz).date) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(tz, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Clock.System.now()
                today = now.toLocalDateTime(tz).date
                val midnight = today.plus(DatePeriod(days = 1)).atStartOfDayIn(tz)
                delay((midnight - now).inWholeMilliseconds.coerceIn(1_000L, 60 * 60 * 1000L) + 250)
            }
        }
    }
    return today
}

/** The current time, refreshed every [everyMs] while the screen is visible (for "now" highlights). */
@Composable
fun rememberNow(everyMs: Long = 30_000L): Instant {
    var now by remember { mutableStateOf(Clock.System.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, everyMs) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { now = Clock.System.now(); delay(everyMs) }
        }
    }
    return now
}

/** Changes each time the screen comes back to the foreground: key remembered checks (permissions) on it. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

/**
 * Navigation that ignores a second tap while a screen change is under way, so a double tap
 * cannot open a screen twice or go back two screens.
 */
private fun NavController.settled() =
    currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true

fun NavController.go(route: String) { if (settled()) navigate(route) }

fun NavController.go(route: String, options: androidx.navigation.NavOptionsBuilder.() -> Unit) { if (settled()) navigate(route, options) }

fun NavController.back() { if (settled()) popBackStack() }
