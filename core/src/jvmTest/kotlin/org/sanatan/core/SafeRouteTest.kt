package org.sanatan.core

import org.sanatan.core.text.SafeRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SafeRouteTest {
    @Test fun routesTheAppSendsAreAllowed() {
        for (r in listOf("calendar", "reminders", "cycle/log", "day/2026-12-13", "muhurat/2026-12-08", "event/new/2026-12-13",
            "annual/2027", "event/edit/0f1e-22", "festival/diwali%402026-11-08", "festival/ekadashi%3Ax%402026-12-20"))
            assertEquals(r, SafeRoute.check(r), r)
    }

    @Test fun malformedRoutesAreIgnored() {
        for (r in listOf(null, "", "garbage", "day/notadate", "day/2026-13-45", "day/+999999999-01-01", "annual/x", "annual/9999999",
            "festival/zzz", "festival/a@b", "event/edit/", "day/2026-12-13/extra", "x".repeat(500)))
            assertNull(SafeRoute.check(r), r)
    }
}
