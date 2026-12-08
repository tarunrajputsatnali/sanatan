package org.sanatan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.runBlocking
import org.sanatan.app.data.Lead
import org.sanatan.app.data.Reminder
import org.sanatan.app.ui.Root
import org.sanatan.app.ui.theme.SanatanTheme
import org.sanatan.core.i18n.Lang

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val startRoute = applyDemoExtras()
        setContent { SanatanTheme { Root(startRoute) } }
    }

    /**
     * Debug-only hook used by the CI screenshot run:
     * `am start -n org.sanatan.app/.MainActivity --ez demo true --es lang hi --es route calendar`.
     * Marks onboarding done, sets the language, adds sample reminders and opens the given route.
     */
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
        return intent.getStringExtra("route")
    }
}
