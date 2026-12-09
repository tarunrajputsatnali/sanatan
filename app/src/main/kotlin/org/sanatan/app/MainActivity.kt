package org.sanatan.app

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.toInstant
import org.sanatan.app.data.Lead
import org.sanatan.app.data.Reminder
import org.sanatan.app.ui.Root
import org.sanatan.app.ui.theme.SanatanTheme
import org.sanatan.core.i18n.Lang

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is light only: keep dark status and navigation icons even when the phone is in dark mode
        // (the default "auto" style turned them white, invisible on the light pages).
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
        )
        val startRoute = applyDemoExtras() ?: intent.getStringExtra(EXTRA_ROUTE)
        setContent { SanatanTheme { Root(startRoute) } }
    }

    override fun onResume() {
        super.onResume()
        // Learn the minimum supported version (offline-safe: failures change nothing).
        lifecycleScope.launch { org.sanatan.app.data.VersionGate.refresh(this@MainActivity) }
        // Re-arm alarms each time the app comes to the front: battery savers on some phones clear them.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.Default) { org.sanatan.app.notify.AlarmRearm.all(applicationContext, catchUp = true) }
    }

    /**
     * Debug-only hook used by the CI screenshot run:
     * `am start -n org.sanatan.app/.MainActivity --ez demo true --es lang hi --es route calendar`.
     * Marks onboarding done, sets the language, adds sample reminders and opens the given route.
     */
    companion object {
        /** Opens the app at a screen, e.g. "muhurat/2026-12-08" from the morning notification. */
        const val EXTRA_ROUTE = "route"
    }

    private fun applyDemoExtras(): String? {
        if (!BuildConfig.DEBUG || !intent.getBooleanExtra("demo", false)) return null
        val a = application as SanatanApp
        runBlocking {
            intent.getStringExtra("lang")?.let { l -> runCatching { Lang.valueOf(l.uppercase()) }.getOrNull()?.let { a.settings.setLang(it) } }
            a.settings.setOnboarded()
            if (a.reminders.current().isEmpty()) {
                a.reminders.upsert(Reminder("ekadashi", "Ekadashi", "एकादशी"))
                a.reminders.upsert(Reminder("purnima", "Purnima", "पूर्णिमा", Lead.MORNING_OF))
                a.reminders.upsert(Reminder("diwali", "Diwali", "दीवाली"))
            }
        }
        when (intent.getStringExtra("demo_notify")) {
            // Posts sample automatic notifications: this morning's, and the evening before 20 Dec 2026.
            "daily" -> runBlocking {
                val now = kotlin.time.Clock.System.now()
                val (mt, mb) = org.sanatan.app.notify.DailyNotifier.morning(a, now)
                org.sanatan.app.notify.DailyNotifier.post(a, 7001, mt, mb, null)
                val eve = kotlinx.datetime.LocalDateTime(2026, 12, 19, 18, 0).toInstant(kotlinx.datetime.TimeZone.of(a.settings.current().place.timeZone))
                org.sanatan.app.notify.DailyNotifier.evening(a, eve)?.let { (t, b) -> org.sanatan.app.notify.DailyNotifier.post(a, 7002, t, b, null) }
            }
            // Shows the full-screen reminder alarm.
            "alarm" -> {
                val hi = runBlocking { a.settings.current().lang } == Lang.HI
                startActivity(if (hi) org.sanatan.app.notify.AlarmActivity.intent(this, 1, "मोक्षदा एकादशी कल", "व्रत सूर्योदय (7:11 पूर्वाह्न) से। पारण सोमवार 7:12 से 9:16 पूर्वाह्न।")
                    else org.sanatan.app.notify.AlarmActivity.intent(this, 1, "Mokshada Ekadashi tomorrow", "Fast begins at sunrise, 7:11 AM. Parana Monday 7:12 to 9:16 AM."))
            }
        }
        return intent.getStringExtra("route")
    }
}
