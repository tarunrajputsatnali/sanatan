package org.sanatan.core

import org.sanatan.core.events.AlarmPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AlarmPlanTest {
    private val now = Instant.parse("2026-12-20T14:30:00Z") // 8 PM in India

    @Test fun nextFutureAlarmWhenNothingMissed() {
        val due = listOf(now + 1.hours, now + 3.days, now - 2.days)
        assertEquals(now + 1.hours, AlarmPlan.next(due, now, catchUpFrom = null))
        assertEquals(now + 1.hours, AlarmPlan.next(due, now, AlarmPlan.catchUpFrom(now, now - 1.hours, null)))
    }

    @Test fun nothingDue() {
        assertNull(AlarmPlan.next(emptyList(), now, null))
        assertNull(AlarmPlan.next(listOf(now - 1.hours), now, null))
    }

    @Test fun phoneOffDuringAlarmRingsOnBoot() {
        // Alarm at 7 PM, phone off from 6:30 PM to 8 PM; last ring was yesterday.
        val missed = now - 1.hours
        val from = AlarmPlan.catchUpFrom(now, lastFired = now - 1.days, lastEdited = now - 3.days)
        assertEquals(now + AlarmPlan.CATCH_UP_DELAY, AlarmPlan.next(listOf(missed, now + 1.days), now, from))
        assertEquals(listOf(missed), AlarmPlan.dueBetween(listOf(missed, now + 1.days), from, now))
    }

    @Test fun alreadyRangIsNotRepeated() {
        val rang = now - 1.hours
        val from = AlarmPlan.catchUpFrom(now, lastFired = rang + 1.minutes, lastEdited = null)
        assertEquals(now + 2.days, AlarmPlan.next(listOf(rang, now + 2.days), now, from))
    }

    @Test fun oldBacklogIsDropped() {
        // Phone off for two days: alarms older than 6 hours do not ring.
        val from = AlarmPlan.catchUpFrom(now, lastFired = now - 3.days, lastEdited = null)
        assertEquals(now + 5.hours, AlarmPlan.next(listOf(now - 2.days, now - 7.hours, now + 5.hours), now, from))
    }

    @Test fun reminderSetForPastTimeDoesNotRing() {
        // At 8 PM the user adds "evening before at 7 PM": already past when edited, so it waits for next time.
        val from = AlarmPlan.catchUpFrom(now, lastFired = now - 1.days, lastEdited = now)
        assertEquals(now + 1.days, AlarmPlan.next(listOf(now - 1.hours, now + 1.days), now, from))
    }

    @Test fun updateWhileAlarmPendingKeepsIt() {
        // App updated at 8 PM, alarm at 9 PM: re-armed for 9 PM.
        val from = AlarmPlan.catchUpFrom(now, now - 1.days, now - 1.days)
        assertEquals(now + 1.hours, AlarmPlan.next(listOf(now + 1.hours), now, from))
    }
}
