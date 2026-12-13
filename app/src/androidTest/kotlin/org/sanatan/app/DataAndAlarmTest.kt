package org.sanatan.app

import android.app.NotificationManager
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.sanatan.app.data.AlertStyle
import org.sanatan.app.data.CycleSettings
import org.sanatan.app.data.EventAlert
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.notify.ReminderScheduler
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * Saved data and alerts, on the separate ".preview" copy only (see [CutOffTextTest] for how to run).
 * Needs notifications and exact alarms allowed for that copy. It deletes what it creates.
 */
class DataAndAlarmTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = context.applicationContext as SanatanApp

    @Before fun onlyThePreviewCopy() = assumeTrue(context.packageName.endsWith(".preview"))

    private fun event(id: String, name: String = id, date: String = "2027-03-05") =
        PersonalEvent(id = id, name = name, date = date, alertsV2 = true, reminder = EventAlert(0, 9 * 60))

    private suspend fun clear() = app.events.current().filter { it.id.startsWith("t-") }.forEach { app.events.remove(it.id) }

    @Test fun eventsAreSavedEditedAndDeletedByTheirOwnRecord() = runBlocking {
        clear()
        val before = app.events.current().size
        val odd = "जन्मदिन 🎂 \"quotes\" <tag> \\ % ; ' " + "x".repeat(300)
        app.events.upsert(event("t-a", odd)); app.events.upsert(event("t-b"))
        assertEquals(before + 2, app.events.current().size)
        assertEquals(odd, app.events.current().first { it.id == "t-a" }.name)
        app.events.upsert(event("t-a", "edited")) // same id: replaces, never duplicates
        assertEquals(before + 2, app.events.current().size)
        assertEquals("edited", app.events.current().first { it.id == "t-a" }.name)
        app.events.remove("t-a")
        assertEquals(listOf("t-b"), app.events.current().filter { it.id.startsWith("t-") }.map { it.id })
        clear()
    }

    @Test fun manyChangesAtOnceLoseNothing() = runBlocking {
        clear()
        val started = System.currentTimeMillis()
        (1..200).map { i -> async(kotlinx.coroutines.Dispatchers.Default) { app.events.upsert(event("t-$i", date = "2027-%02d-%02d".format(1 + i % 12, 1 + i % 28))) } }.awaitAll()
        val saved = System.currentTimeMillis()
        assertEquals(200, app.events.current().count { it.id.startsWith("t-") })
        ReminderScheduler.reschedule(context)
        Log.i(TAG, "200 concurrent saves ${saved - started} ms, reschedule with them ${System.currentTimeMillis() - saved} ms")
        clear()
        assertEquals(0, app.events.current().count { it.id.startsWith("t-") })
    }

    @Test fun cycleDataIsErasedWhenAskedTo() = runBlocking {
        val day = kotlinx.datetime.LocalDate(2026, 12, 1)
        app.cycle.save(CycleSettings(enabled = true, lastStart = day, cycleLength = 999, periodLength = -3))
        val c = app.cycle.current()
        assertTrue(c.active && c.cycleLength in 15..60 && c.periodLength >= 1)
        app.cycle.turnOff(deleteData = false)
        assertEquals(day, app.cycle.current().lastStart)
        app.cycle.turnOff(deleteData = true)
        assertEquals(null, app.cycle.current().lastStart)
        assertTrue(app.cycle.current().history.isEmpty())
    }

    /** End to end through Android's alarm manager: a reminder and an alarm due in two minutes both arrive. */
    @Test fun aReminderAndAnAlarmArriveOnTime() = runBlocking {
        clear()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancelAll()
        val zone = TimeZone.of(app.settings.current().place.timeZone)
        val due = (Clock.System.now() + 2.minutes).toLocalDateTime(zone)
        val alert = EventAlert(0, due.hour * 60 + due.minute)
        app.events.upsert(PersonalEvent("t-ring", "Audit ring", due.date.toString(), alertsV2 = true, reminder = alert, alarm = alert))
        ReminderScheduler.reschedule(context)
        val end = System.currentTimeMillis() + 3 * 60_000
        fun arrived() = manager.activeNotifications.filter { it.notification.extras.getString("android.title") == "Audit ring" }
        while (arrived().size < 2 && System.currentTimeMillis() < end) Thread.sleep(2000)
        val got = arrived()
        val late = System.currentTimeMillis() / 1000 % 60
        Log.i(TAG, "got ${got.map { it.notification.channelId }}, seen $late s into the minute")
        assertEquals(setOf(ReminderScheduler.CHANNEL, ReminderScheduler.ALARM_CHANNEL), got.map { it.notification.channelId }.toSet())
        manager.cancelAll()
        clear()
    }

    private companion object { const val TAG = "Audit" }
}
