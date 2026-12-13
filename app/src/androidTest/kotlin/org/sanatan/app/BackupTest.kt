package org.sanatan.app

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.sanatan.app.data.CycleSettings
import org.sanatan.app.data.EventAlert
import org.sanatan.app.data.PersonalEvent
import org.sanatan.app.data.backup.BackupCloud
import org.sanatan.app.data.backup.BackupError
import org.sanatan.app.data.backup.BackupFormat
import org.sanatan.app.data.backup.DriveClient
import org.sanatan.app.data.backup.GoogleCloud
import org.sanatan.app.data.backup.Http
import org.sanatan.app.data.backup.HttpReply
import org.sanatan.app.data.backup.RemoteFile
import java.io.File
import java.io.IOException

/**
 * Backup and restore with a pretend Google account and Drive (the real ones need an OAuth client), on the
 * separate ".preview" copy only (see [CutOffTextTest] for how to run). It replaces that copy's data.
 */
class BackupTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private class FakeCloud : BackupCloud {
        var file: String? = null
        var time = 0
        var offline = false
        override val configured = true
        private fun online() { if (offline) throw BackupError(BackupError.Kind.OFFLINE) }
        private fun remote() = file?.let { RemoteFile("1", "t$time") }
        override suspend fun signIn(activity: Activity) = "tester@example.com"
        override suspend fun signOut() {}
        override suspend fun find(email: String, activity: Activity?) = online().let { remote() }
        override suspend fun download(email: String, activity: Activity?, id: String) = online().let { file!! }
        override suspend fun upload(email: String, activity: Activity?, id: String?, content: String): RemoteFile {
            online(); file = content; time++; return remote()!!
        }
        override suspend fun deleteAll(email: String, activity: Activity?) { online(); file = null }
    }

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app get() = context.applicationContext as SanatanApp
    private val backup get() = app.backup
    private val cloud = FakeCloud()
    private val preview get() = context.packageName.endsWith(".preview")

    @Before fun pretend() {
        assumeTrue(preview)
        runBlocking { backup.signOut() }
        backup.cloud = cloud
    }

    @After fun putBack() {
        if (!preview) return
        runBlocking { backup.signOut() }
        backup.cloud = GoogleCloud(context)
    }

    private fun event(id: String, name: String) =
        PersonalEvent(id = id, name = name, date = "2027-03-05", alertsV2 = true, reminder = EventAlert(0, 9 * 60))

    private suspend fun names() = app.events.current().filter { it.id.startsWith("b-") }.map { it.name }.sorted()
    private suspend fun clearEvents() = app.events.current().filter { it.id.startsWith("b-") }.forEach { app.events.remove(it.id) }
    private fun kind(block: suspend () -> Unit): BackupError.Kind? =
        try { runBlocking { block() }; null } catch (e: BackupError) { e.kind }

    @Test fun backupComesBackAndCycleStaysOutWithoutConsent() = runBlocking {
        clearEvents()
        app.events.upsert(event("b-1", "जन्मदिन 🎂 \"one\""))
        app.cycle.save(CycleSettings(enabled = true, lastStart = kotlinx.datetime.LocalDate.parse("2026-12-01")))
        backup.signIn(ui.activity)
        assertTrue(backup.current().auto)
        assertNull(BackupFormat.decode(cloud.file!!).cycle)
        assertFalse(cloud.file!!.contains("2026-12-01"))

        clearEvents()
        app.events.upsert(event("b-2", "made later"))
        backup.restore(ui.activity, null)
        assertEquals(listOf("जन्मदिन 🎂 \"one\""), names())
        assertEquals("2026-12-01", app.cycle.current().lastStart.toString()) // left as it was
        clearEvents()
    }

    @Test fun cycleDataIsLockedAndAWrongPasswordChangesNothing() = runBlocking {
        clearEvents()
        app.cycle.save(CycleSettings(enabled = true, lastStart = kotlinx.datetime.LocalDate.parse("2026-12-01")))
        backup.signIn(ui.activity)
        backup.includeCycle(ui.activity, "secret123")
        assertTrue(BackupFormat.decode(cloud.file!!).cycle != null)
        assertFalse(cloud.file!!.contains("2026-12-01"))
        assertFalse(cloud.file!!.contains("secret123"))

        app.cycle.turnOff(deleteData = true)
        app.events.upsert(event("b-1", "only on the phone"))
        assertEquals(BackupError.Kind.WRONG_PASSWORD, kind { backup.restore(ui.activity, "nope123") })
        assertEquals(listOf("only on the phone"), names())
        assertNull(app.cycle.current().lastStart)

        // Skipping the cycle data keeps the backup from being overwritten without being asked.
        backup.restore(ui.activity, null)
        assertTrue(backup.current().choose)
        assertFalse(backup.current().auto)

        backup.restore(ui.activity, "secret123")
        assertEquals("2026-12-01", app.cycle.current().lastStart.toString())
        assertTrue(backup.current().auto && backup.current().includeCycle)

        backup.excludeCycle(ui.activity)
        assertNull(BackupFormat.decode(cloud.file!!).cycle)
        clearEvents()
    }

    @Test fun anExistingBackupIsNeverReplacedWithoutAsking() = runBlocking {
        clearEvents()
        app.events.upsert(event("b-1", "old phone"))
        backup.signIn(ui.activity)
        val old = cloud.file!!
        backup.signOut()
        clearEvents() // a new phone

        backup.signIn(ui.activity)
        assertTrue(backup.current().choose)
        backup.autoBackup()
        assertEquals(old, cloud.file)
        backup.restore(ui.activity, null)
        assertEquals(listOf("old phone"), names())

        // Another phone saves in between: the automatic backup stops and asks, so does "Back up now".
        cloud.time++
        app.events.upsert(event("b-2", "new here"))
        assertFalse(backup.backUpNow(ui.activity))
        assertEquals(old, cloud.file)
        assertTrue(backup.current().choose)
        assertTrue(backup.backUpNow(ui.activity)) // "Replace backup"
        assertTrue(cloud.file!!.contains("new here"))
        clearEvents()
    }

    @Test fun offlineDamagedAndDeletedBackups() = runBlocking {
        clearEvents()
        backup.signIn(ui.activity)
        app.events.upsert(event("b-1", "kept"))
        cloud.offline = true
        assertEquals(BackupError.Kind.OFFLINE, kind { backup.autoBackup() })
        cloud.offline = false
        backup.autoBackup()
        assertTrue(cloud.file!!.contains("kept"))
        val saved = cloud.time
        backup.autoBackup() // nothing changed: nothing uploaded
        assertEquals(saved, cloud.time)

        cloud.file = "not a backup"
        assertEquals(BackupError.Kind.BAD_FILE, kind { backup.restore(ui.activity, null) })
        cloud.file = "{\"version\":99,\"createdAt\":0,\"stores\":{}}"
        assertEquals(BackupError.Kind.NEWER_APP, kind { backup.restore(ui.activity, null) })
        assertEquals(listOf("kept"), names())

        backup.deleteBackup(ui.activity)
        assertNull(cloud.file)
        assertFalse(backup.current().auto)
        backup.autoBackup()
        assertNull(cloud.file)
        clearEvents()
    }

    @Test fun signInIsSuggestedOnceInSevenDays() = runBlocking {
        backup.forgetSignInReminder()
        val day = 24L * 60 * 60 * 1000
        val start = 1_000_000_000_000L
        assertFalse(backup.takeSignInReminder(start)) // never on the first launch
        assertFalse(backup.takeSignInReminder(start + 6 * day))
        assertTrue(backup.takeSignInReminder(start + 7 * day))
        assertFalse(backup.takeSignInReminder(start + 7 * day + 1))
        assertTrue(backup.takeSignInReminder(start + 14 * day))
        assertFalse(backup.takeSignInReminder(start)) // clock set back: start counting again
        assertTrue(backup.takeSignInReminder(start + 8 * day))
        backup.signIn(ui.activity)
        assertFalse(backup.takeSignInReminder(start + 100 * day)) // signed in
        backup.signOut()
        backup.neverRemindSignIn()
        assertFalse(backup.takeSignInReminder(start + 200 * day))
        backup.forgetSignInReminder()
    }

    /** The pop-up itself, a week after the app was first seen. */
    @Test fun theSignInPopUp() {
        runBlocking { backup.forgetSignInReminder(); backup.takeSignInReminder(System.currentTimeMillis() - 8L * 24 * 60 * 60 * 1000) }
        runBlocking { app.settings.setOnboarded() }
        ui.activityRule.scenario.recreate()
        ui.waitUntil(20_000) { ui.onAllNodes(hasText("Keep your events safe")).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(1500)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(context.getExternalFilesDir(null), "backup-popup.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        ui.onNode(hasClickAction() and hasText("Not now")).performClick()
        ui.waitUntil(5_000) { ui.onAllNodes(hasText("Keep your events safe")).fetchSemanticsNodes().isEmpty() }
        runBlocking { backup.forgetSignInReminder() }
    }

    @Test fun driveRequestsStayInTheAppFolder() = runBlocking {
        val sent = mutableListOf<String>()
        var reply = HttpReply(200, "{\"files\":[]}")
        val drive = DriveClient("tok", Http { method, url, headers, body ->
            assertEquals("Bearer tok", headers["Authorization"])
            sent += "$method ${headers["X-HTTP-Method-Override"].orEmpty()} $url ${body?.decodeToString().orEmpty()}"
            reply
        })
        assertNull(drive.find())
        assertTrue(sent.last().contains("spaces=appDataFolder"))
        reply = HttpReply(200, "{\"id\":\"9\",\"modifiedTime\":\"t\"}")
        assertEquals("9", drive.upload(null, "{}").id)
        assertTrue(sent.last().startsWith("POST ") && sent.last().contains("appDataFolder"))
        drive.upload("9", "{}")
        assertTrue(sent.last().startsWith("POST PATCH ") && sent.last().contains("/files/9?"))
        reply = HttpReply(401, "")
        assertEquals(BackupError.Kind.SIGN_IN_AGAIN, kind { drive.find() })
        reply = HttpReply(500, "")
        assertEquals(BackupError.Kind.FAILED, kind { drive.find() })
        assertEquals(BackupError.Kind.OFFLINE, kind { DriveClient("tok", Http { _, _, _, _ -> throw IOException() }).find() })
    }

    /** Walks the real screen with the pretend account and saves pictures of it. */
    @Test fun theBackupScreen() {
        fun settle(ms: Long = 1500) { Thread.sleep(ms); ui.waitForIdle() }
        fun click(label: String) {
            val nodes = ui.onAllNodes(hasClickAction() and hasText(label, substring = true))
            val node = nodes[nodes.fetchSemanticsNodes().size - 1]
            runCatching { node.performScrollTo() }
            node.performClick()
            settle()
        }
        fun picture(name: String) {
            settle()
            val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            File(context.getExternalFilesDir(null), "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        val english = runBlocking { app.settings.settings.first().lang } == org.sanatan.core.i18n.Lang.EN
        assumeTrue(english)
        runBlocking { app.cycle.save(CycleSettings(enabled = true, lastStart = kotlinx.datetime.LocalDate.parse("2026-12-01"))) }
        settle(3000)
        fun shown(label: String) = ui.onAllNodes(hasClickAction() and hasText(label, substring = true)).fetchSemanticsNodes().isNotEmpty()
        // A fresh copy still shows the first-launch pages.
        repeat(20) {
            if (shown("More")) return@repeat
            val next = listOf("Skip", "Not now", "Not for me", "Continue").filter(::shown)
            if (next.isEmpty()) { ui.onRoot().performTouchInput { swipeUp() }; settle() } else next.forEach { if (shown(it)) click(it) }
        }
        click("More"); click("Backup")
        picture("backup-signed-out")
        click("Sign in with Google")
        picture("backup-signed-in")
        click("Include my cycle data")
        picture("backup-password")
        val boxes = ui.onAllNodes(androidx.compose.ui.test.hasSetTextAction())
        boxes[0].performTextInput("secret123"); boxes[1].performTextInput("secret123")
        click("Save")
        click("Restore")
        picture("backup-restore")
        click("Cancel")
        click("Delete my backup")
        picture("backup-delete")
        click("Cancel")
        click("Sign out")
        // The real Google cloud, with no client ID in this build: a friendly message, nothing else.
        backup.cloud = GoogleCloud(context)
        click("Sign in with Google")
        picture("backup-not-set-up")
    }
}
