package org.sanatan.app

import android.app.Application
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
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
    lateinit var alerts: org.sanatan.app.data.AlertLog
    lateinit var cycle: org.sanatan.app.data.CycleStore
    lateinit var cities: CityRepository
    lateinit var panchang: PanchangRepository
    lateinit var backup: org.sanatan.app.data.backup.BackupManager

    override fun onCreate() {
        super.onCreate()
        panchang = PanchangRepository(this)
        settings = SettingsStore(this)
        reminders = ReminderStore(this)
        events = EventStore(this)
        alerts = org.sanatan.app.data.AlertLog(this)
        cycle = org.sanatan.app.data.CycleStore(this)
        org.sanatan.app.data.VersionGate.init(this)
        cities = CityRepository(this)
        backup = org.sanatan.app.data.backup.BackupManager(this)
        ReminderScheduler.ensureChannel(this)
        // Keep every alarm scheduled: reminders, event alarms, 7 AM / 6 PM notifications, cycle (also on boot and update).
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            if (settings.forgetGender() && cycle.current().enabled) cycle.turnOff(deleteData = false)
            // Every alarm, re-armed at each start (after an update the system has dropped them), catching up missed ones.
            org.sanatan.app.notify.AlarmRearm.all(this@SanatanApp, catchUp = true)
        }
        // The widget redraws when anything it shows changes: city, language, month system, clock or digit style.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            settings.settings.map { listOf(it.place, it.lang, it.monthSystem, it.use24h, it.devanagariDigits) }.distinctUntilChanged().collect {
                runCatching { org.sanatan.app.widget.TodayWidget.updateAll(this@SanatanApp) }
            }
        }
        // Signed in to backup: save again shortly after anything changes.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            backup.changes().drop(1).collect { if (backup.current().auto) backup.scheduleSoon() }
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
