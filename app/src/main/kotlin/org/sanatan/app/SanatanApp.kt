package org.sanatan.app

import android.app.Application
import kotlinx.coroutines.launch
import org.sanatan.app.data.CityRepository
import org.sanatan.app.data.PanchangRepository
import org.sanatan.app.data.ReminderStore
import org.sanatan.app.data.SettingsStore
import org.sanatan.app.notify.ReminderScheduler

class SanatanApp : Application() {
    lateinit var settings: SettingsStore
    lateinit var reminders: ReminderStore
    lateinit var cities: CityRepository
    val panchang = PanchangRepository()

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        reminders = ReminderStore(this)
        cities = CityRepository(this)
        ReminderScheduler.ensureChannel(this)
        // Keep the 7 AM / 6 PM automatic notifications scheduled (also re-set after reboot).
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            runCatching { org.sanatan.app.notify.DailyNotifier.reschedule(this@SanatanApp) }
        }
    }
}

const val SOURCE_URL = "https://github.com/tarunrajputsatnali/sanatan"
