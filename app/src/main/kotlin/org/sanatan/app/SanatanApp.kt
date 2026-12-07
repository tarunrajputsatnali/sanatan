package org.sanatan.app

import android.app.Application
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
    }
}

const val SOURCE_URL = "https://github.com/tarunrajputsatnali/sanatan"
