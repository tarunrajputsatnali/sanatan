package org.sanatan.core.text

import kotlinx.datetime.LocalDate

/**
 * Screens that may be opened from outside the app (notifications, the widget, or any other app's
 * intent). Anything else is ignored, because a malformed date or number would crash the screen.
 */
object SafeRoute {
    private val plain = setOf("today", "calendar", "festivals", "reminders", "settings", "cycle/log")

    fun check(route: String?): String? {
        if (route == null || route.length > 200) return null
        if (route in plain) return route
        val ok = when {
            route.startsWith("day/") -> date(route.removePrefix("day/"))
            route.startsWith("muhurat/") -> date(route.removePrefix("muhurat/"))
            route.startsWith("event/new/") -> date(route.removePrefix("event/new/"))
            route.startsWith("annual/") -> route.removePrefix("annual/").toIntOrNull() in 1900..2100
            route.startsWith("event/edit/") -> route.removePrefix("event/edit/").let { it.isNotBlank() && '/' !in it }
            // A festival key ends in the date it falls on: "diwali@2026-11-08" ('@' may arrive encoded).
            route.startsWith("festival/") -> route.removePrefix("festival/").replace("%40", "@")
                .let { '/' !in it && '@' in it && date(it.substringAfter('@')) }
            else -> false
        }
        return if (ok) route else null
    }

    private fun date(s: String) = runCatching { LocalDate.parse(s).year in 1900..2100 }.getOrDefault(false)
}
