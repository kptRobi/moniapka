package pl.moniapka.planer

import android.graphics.Bitmap
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test

/**
 * Robi zrzuty prawdziwych ekranów aplikacji na emulatorze (CI zbiera je jako artefakt):
 * Dziś, karta propozycji do zatwierdzenia, dialog dodawania leku. To też test przepływu na prawdziwej bazie.
 */
class ScreenshotsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(800) // zrzut systemowy bywa o klatkę za Compose
        val inst = InstrumentationRegistry.getInstrumentation()
        val bmp = inst.uiAutomation.takeScreenshot()
        val dir = File(inst.targetContext.filesDir, "ekrany").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitFor(tag: String) = rule.waitUntil(10_000) {
        rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    /** Lista jest leniwa, a nad przyciskami są pole tekstowe i propozycje: przewijamy do elementu przed kliknięciem. */
    private fun tap(tag: String) {
        rule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(hasTestTag(tag))
        rule.onNodeWithTag(tag).performClick()
    }

    @Test fun zrzutyGlownychEkranow() {
        waitFor("add-med")
        shot("1-dzis")

        tap("add-event")
        waitFor("ev-title")
        rule.onNodeWithTag("ev-title").performTextInput("Wizyta kontrolna")
        rule.onNodeWithTag("ev-save").performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(androidx.compose.ui.test.hasText("Zatwierdź wybrane")).fetchSemanticsNodes().isNotEmpty()
        }
        shot("2-propozycja-do-zatwierdzenia")

        tap("add-med")
        waitFor("med-name")
        rule.onNodeWithTag("med-name").performTextInput("Magnez")
        shot("3-dodawanie-leku-z-klawiatura")
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent 111").close() // schowaj klawiaturę
        Thread.sleep(800)
        shot("3-dodawanie-leku")
    }
}
