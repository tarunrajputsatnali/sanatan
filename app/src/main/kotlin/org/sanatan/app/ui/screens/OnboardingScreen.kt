package org.sanatan.app.ui.screens

import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.app
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import org.sanatan.app.ui.components.Chip
import org.sanatan.app.ui.components.LotusMark
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.core.i18n.Lang

/** First launch: language, city, notifications. Every step can be skipped. */
@Composable
fun OnboardingScreen() {
    val a = app()
    val ctx = LocalContext.current
    val s = LocalSettings.current
    val f = LocalFormat.current
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableIntStateOf(0) }
    fun finish() = scope.launch { a.settings.setOnboarded() }
    // System back goes to the previous step instead of leaving the app half set up.
    androidx.activity.compose.BackHandler(enabled = step > 0) { step = if (step == 4) 3 else step - 1 }

    val reduced = org.sanatan.app.ui.LocalReducedMotion.current
    Page(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
        // Steps slide forward and back like pages, with a short fade.
        androidx.compose.animation.AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reduced) (androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None)
                else {
                    val dir = if (targetState > initialState) 1 else -1
                    (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.SLOW, easing = org.sanatan.app.ui.Motion.Decelerate)) { it * dir / 4 } +
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.MEDIUM, 60)))
                        .togetherWith(androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.SLOW, easing = org.sanatan.app.ui.Motion.Decelerate)) { -it * dir / 4 } +
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(org.sanatan.app.ui.Motion.FAST)))
                }
            },
            label = "onboarding",
        ) { st ->
        when (st) {
            0 -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                // The app icon: calendar with the rising sun, on the blue gradient.
                androidx.compose.foundation.layout.Box(
                    Modifier.size(88.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(26.dp)).background(Sanatan.hero),
                ) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(org.sanatan.app.R.drawable.ic_launcher_foreground), null,
                        modifier = Modifier.size(88.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(f.str.welcome, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(f.str.tagline, style = MaterialTheme.typography.titleMedium, color = Sanatan.Blue700, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(f.str.welcomeSub, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(32.dp))
                Text(f.str.chooseLanguage, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Chip("English", s.lang == Lang.EN, { scope.launch { a.settings.setLang(Lang.EN) } })
                    Chip("हिन्दी", s.lang == Lang.HI, { scope.launch { a.settings.setLang(Lang.HI) } })
                }
                Spacer(Modifier.height(32.dp))
                PrimaryButton(f.str.continueLabel, onClick = { step = 1 }, modifier = Modifier.fillMaxWidth())
            }
            1 -> Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    Text(f.str.chooseCity, style = MaterialTheme.typography.headlineSmall)
                    Text(f.str.cityWhy, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Muted)
                }
                Box(Modifier.weight(1f)) { CityPickerScreen(onDone = { step = 2 }, showTopBar = false) }
                TextButton(onClick = { step = 2 }, modifier = Modifier.align(Alignment.End).padding(8.dp)) {
                    Text("${f.str.skip} (${placeName(s.place, f.lang)})")
                }
            }
            2 -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(f.str.allowNotifications, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(f.str.notifWhy, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(32.dp))
                PrimaryButton(f.str.allow, onClick = { requestNotificationPermission(ctx); step = 3 }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { step = 3 }) { Text(f.str.skip) }
            }
            // Presented as a special feature for women, never as a question to everyone; "Not for me" skips it.
            3 -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CycleFeatureCard()
                Spacer(Modifier.height(24.dp))
                PrimaryButton(f.str.cycleSetUpForMe, onClick = { step = 4 }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { finish() }) { Text(f.str.notForMe) }
                Text(f.str.cycleLaterNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, textAlign = TextAlign.Center)
            }
            else -> Column(Modifier.fillMaxSize()) {
                Text(f.str.cycleTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp))
                CycleSetupForm(org.sanatan.app.data.CycleSettings(), f.str.continueLabel, onSave = { c, earlier ->
                    fun store(cs: org.sanatan.app.data.CycleSettings) = scope.launch {
                        a.cycle.saveWithLogs(cs, earlier)
                        org.sanatan.app.notify.CycleReminder.reschedule(ctx)
                        a.settings.setOnboarded()
                    }
                    // The reminder stays on only if notifications are allowed.
                    if (c.remind) AlertGate.ensure(ctx, onDeclined = { store(c.copy(remind = false)) }) { store(c) } else store(c)
                }, onSkip = { finish() })
            }
        }
        }
    }
}

@Suppress("unused") private val unusedWidth = Modifier.fillMaxWidth()
