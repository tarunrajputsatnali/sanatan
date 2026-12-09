package org.sanatan.core.events

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Which time the one reminder alarm is set for, so no alarm is lost.
 *
 * Android drops alarms when the phone switches off, and an app update or a phone's battery
 * saver can drop them too. The app re-arms on boot, update, time change and every app start;
 * when re-arming it also looks back for alarms that fell due while nothing was armed and rings
 * those at once (only from the last 6 hours, so a phone off for days does not ring a backlog).
 */
object AlarmPlan {
    val CATCH_UP = 6.hours
    /** How soon a caught-up alarm rings after re-arming. */
    val CATCH_UP_DELAY = 2.seconds

    /**
     * Start of the look-back window: nothing older than [CATCH_UP], nothing that already rang
     * ([lastFired]), and nothing that was already in the past when the user last changed reminders
     * ([lastEdited]), so a reminder set for a time that has passed does not ring.
     */
    fun catchUpFrom(now: Instant, lastFired: Instant?, lastEdited: Instant?): Instant =
        listOfNotNull(now - CATCH_UP, lastFired, lastEdited).max()

    /** Due times in (from, until], the ones to ring now. */
    fun dueBetween(due: List<Instant>, from: Instant, until: Instant): List<Instant> = due.filter { it > from && it <= until }

    /**
     * The time to set the alarm for, or null when nothing is due.
     * With [catchUpFrom] set, an alarm missed since then makes the alarm ring almost at once.
     */
    fun next(due: List<Instant>, now: Instant, catchUpFrom: Instant?): Instant? {
        if (catchUpFrom != null && dueBetween(due, catchUpFrom, now).isNotEmpty()) return now + CATCH_UP_DELAY
        return due.filter { it > now }.minOrNull()
    }
}
