package org.sanatan.app

import android.app.Application
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.sanatan.app.data.CityRepository
import org.sanatan.app.data.EventStore
import org.sanatan.app.data.PanchangRepository
import org.sanatan.app.data.ReminderStore
import org.sanatan.app.data.SettingsStore
import org.sanatan.app.notify.ReminderScheduler

class SanatanApp : Application() {
    lateinit var settings: SettingsStore
    lateinit var reminders: ReminderStore
    lateinit var events: EventStore
    lateinit var cycle: org.sanatan.app.data.CycleStore
    lateinit var cities: CityRepository
    lateinit var panchang: PanchangRepository

    override fun onCreate() {
        super.onCreate()
        panchang = PanchangRepository(this)
        settings = SettingsStore(this)
        reminders = ReminderStore(this)
        events = EventStore(this)
        cycle = org.sanatan.app.data.CycleStore(this)
        org.sanatan.app.data.VersionGate.init(this)
        cities = CityRepository(this)
        ReminderScheduler.ensureChannel(this)
        // Keep the 7 AM / 6 PM automatic notifications scheduled (also re-set after reboot).
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            runCatching { org.sanatan.app.notify.DailyNotifier.reschedule(this@SanatanApp) }
            runCatching { org.sanatan.app.notify.CycleReminder.reschedule(this@SanatanApp) }
        }
        // Precompute festivals and months in the background: now, on city change, and weekly.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            var first = true
            settings.settings.map { it.place }.distinctUntilChanged().collect {
                runCatching { org.sanatan.app.data.PrecomputeWorker.schedule(this@SanatanApp, replace = !first) }
                first = false
            }
        }
    }
}
