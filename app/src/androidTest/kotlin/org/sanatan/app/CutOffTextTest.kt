package org.sanatan.app

import android.util.Log
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/**
 * Walks the main screens in English and Hindi and fails on any text that is cut off ("…" or clipped).
 *
 * Run it only against the separate preview copy, never the real app (the Gradle "connected" task
 * uninstalls what it tests):
 *   gradlew :app:assembleDebug :app:assembleDebugAndroidTest -Puitest
 *   adb install -r app/build/outputs/apk/debug/app-debug.apk
 *   adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
 *   adb shell am instrument -w org.sanatan.app.preview.test/androidx.test.runner.AndroidJUnitRunner
 * Change the phone's font size first to check large text.
 */
class CutOffTextTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private val found = linkedSetOf<String>()

    @Test fun noTextIsCutOff() {
        assumeTrue(InstrumentationRegistry.getInstrumentation().targetContext.packageName.endsWith(".preview"))
        settle(4000)
        skipFirstLaunch()
        for (lang in listOf("English", "हिन्दी")) {
            tab("Settings", "सेटिंग्स"); click(lang); walk(lang)
        }
        assertTrue("Cut-off text:\n" + found.joinToString("\n"), found.isEmpty())
    }

    private fun walk(lang: String) {
        tab("Calendar", "पंचांग"); check("$lang calendar")
        if (click("Check Panchang", "पंचांग देखें")) { check("$lang day"); back() }
        tab("Timeline", "समयरेखा"); check("$lang timeline")
        if (click("Kharmas", "खरमास", "Vivah Panchami", "विवाह पंचमी")) { check("$lang festival"); back() }
        tab("Alerts", "अलर्ट"); check("$lang alerts")
        if (click("Add event", "इवेंट जोड़ें")) { check("$lang add event"); back() }
        tab("Settings", "सेटिंग्स"); check("$lang settings")
        for ((name, labels) in listOf("profile" to listOf("Profile", "प्रोफ़ाइल"), "permissions" to listOf("Permissions", "अनुमतियाँ"),
            "holidays" to listOf("Holiday settings", "अवकाश सेटिंग"), "backup" to listOf("Backup", "बैकअप"), "cycle" to listOf("dashboard", "डैशबोर्ड"))) {
            tab("Settings", "सेटिंग्स")
            if (click(*labels.toTypedArray())) {
                check("$lang $name")
                if (name == "holidays" && click("Suggested leaves", "छुट्टी के सुझाव")) { check("$lang suggested leaves"); back() }
                back()
            } else Log.w(TAG, "not reached: $lang $name")
        }
    }

    private fun settle(ms: Long = 1200) { Thread.sleep(ms); app.waitForIdle() }

    /** Clicks the first of these labels that is on screen (text or description); false when none is. */
    private fun click(vararg labels: String, last: Boolean = false): Boolean {
        for (label in labels) {
            val match = hasClickAction() and (hasText(label, substring = true) or hasContentDescription(label))
            val nodes = app.onAllNodes(match)
            val count = nodes.fetchSemanticsNodes().size
            if (count == 0) continue
            val node = nodes[if (last) count - 1 else 0]
            if (!last) runCatching { node.performScrollTo() }
            Log.i(TAG, "click $label ($count)")
            node.performClick()
            settle()
            return true
        }
        return false
    }

    /** The bottom bar is drawn last, so its item is the last match. */
    private fun tab(en: String, hi: String) {
        if (!click(en, hi, last = true)) { back(); click(en, hi, last = true) }
    }

    private fun back() { Espresso.pressBack(); settle() }

    private fun homeShown() = listOf("Timeline", "समयरेखा").any { app.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }

    private fun skipFirstLaunch() {
        repeat(20) {
            if (homeShown()) return
            click("Male", "पुरुष") // the first page needs a gender before it lets you continue
            if (!click("Skip", "छोड़ें", "Not now", "अभी नहीं", "Continue", "आगे बढ़ें")) {
                app.onRoot().performTouchInput { swipeUp() }; settle()
            }
        }
        check(false) { "could not get past first launch" }
    }

    /** Checks what is on screen, then scrolls down a few times and checks again. */
    private fun check(screen: String) {
        repeat(4) { pass ->
            val hasLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
            for (node in app.onAllNodes(hasLayout, useUnmergedTree = true).fetchSemanticsNodes()) {
                val results = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
                val r = results.firstOrNull() ?: continue
                // "…" at the end of a line, or lines dropped by a line limit.
                val dots = (0 until r.lineCount).any { r.isLineEllipsized(it) }
                if (!dots && !r.multiParagraph.didExceedMaxLines) continue
                // Text fields scroll sideways by design.
                if (node.config.getOrNull(SemanticsProperties.EditableText) != null) continue
                val text = r.layoutInput.text.text
                if (found.add("$screen: \"$text\"")) Log.w(TAG, "$screen: \"$text\"")
            }
            if (pass < 3) { app.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.3f) }; settle(700) }
        }
        Log.i(TAG, "checked $screen")
    }

    private companion object { const val TAG = "CutOff" }
}
