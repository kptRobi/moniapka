package pl.moniapka.planer

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pl.moniapka.engine.Change
import pl.moniapka.engine.ImageLanguageModel
import pl.moniapka.engine.ImageTranslator
import pl.moniapka.engine.TextRecognizer
import pl.moniapka.planer.data.DayData
import pl.moniapka.planer.screen.Blackout
import pl.moniapka.planer.screen.Images
import pl.moniapka.planer.screen.ScreenInput

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE) // prawdziwe piksele i dekodowanie
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val today = LocalDate.of(2026, 12, 16)
    private fun data() = DayData(SampleData.plan(today), emptyList(), emptySet())

    private fun white(w: Int = 200, h: Int = 100) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE) }
    private fun png(b: Bitmap = white()) = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    @Test fun zaczernienieMalujeTylkoWskazanyObszarIZostawiaOryginal() {
        val src = white()
        val out = Images.blackOut(src, listOf(Blackout(0.5f, 0f, 1f, 0.5f)))
        assertEquals(Color.BLACK, out.getPixel(150, 25))
        assertEquals(Color.WHITE, out.getPixel(50, 25))
        assertEquals(Color.WHITE, out.getPixel(150, 75))
        assertEquals(Color.WHITE, src.getPixel(150, 25)) // oryginał nietknięty
        assertNotNull(Images.decode(Images.jpeg(out)))
    }

    @Test fun dekodowanieZmniejszaDuzyObrazIOdrzucaSmieci() {
        val big = Images.decode(png(white(4000, 100)), maxSide = 1000)!!
        assertTrue(big.width <= 2000 && big.width < 4000)
        assertNull(Images.decode(byteArrayOf(1, 2, 3)))
        val small = Images.decode(png())
        assertNotNull("mały PNG musi się zdekodować", small)
    }

    @Test fun offlineOdczytujeTekstPozwalaPoprawicIProponujeBezSieci() {
        var proposed: List<Change> = emptyList()
        var cleared = false
        var cloudCalled = false
        val recognizer = TextRecognizer { "jutro o 15 basen\nśmieci bez godziny" }
        val input = ScreenInput(png(), {}, { cleared = true }, recognizer, null)
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }, screen = input) }
        rule.onAllNodesWithTag("shot-cloud").fetchSemanticsNodes().let { assertTrue("bez dostawcy nie ma chmury", it.isEmpty()) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("shot-propose").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("shot-text").performTextReplacement("jutro o 15 basen")
        rule.onNodeWithTag("shot-propose").performClick()
        rule.waitUntil(5_000) { proposed.isNotEmpty() }
        assertEquals("Basen", (proposed.single() as Change.AddEvent).event.title)
        assertTrue(cleared)
        assertFalse(cloudCalled)
    }

    @Test fun nieczytelnyZrzutPokazujeKomunikatINicNieProponuje() {
        var proposed = false
        val input = ScreenInput(png(), {}, {}, TextRecognizer { "" }, null)
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = true }, screen = input) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("shot-problem").fetchSemanticsNodes().isNotEmpty() }
        assertFalse(proposed)
    }

    @Test fun chmuraWymagaZgodyIWysylaObrazZZaczernieniem() {
        var sentImage: ByteArray? = null
        var proposed: List<Change> = emptyList()
        val vision = ImageTranslator(ImageLanguageModel { _, img, mime ->
            sentImage = img; assertEquals("image/jpeg", mime)
            """{"events":[{"title":"Spotkanie","date":"2026-12-17","start":"10:00","end":"11:00"}]}"""
        })
        val input = ScreenInput(png(), {}, {}, TextRecognizer { "" }, vision)
        rule.setContent { TodayScreen(data(), today, aiEnabled = true, onPropose = { proposed = it }, screen = input) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("shot-problem").fetchSemanticsNodes().isNotEmpty() } // OCR skończył
        rule.onNodeWithTag("shot-cloud").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithTag("shot-cloud-warning").assertExists()
        rule.onNodeWithTag("shot-send").assertIsNotEnabled() // bez zgody
        rule.onNodeWithTag("blackout-area").performScrollTo().performTouchInput {
            swipe(Offset(width * 0.5f, height * 0.05f), Offset(width * 0.95f, height * 0.45f), 200)
        }
        rule.onNodeWithTag("shot-consent").performScrollTo().performClick()
        rule.onNodeWithTag("shot-send").assertIsEnabled().performClick()
        rule.waitUntil(5_000) { proposed.isNotEmpty() }
        assertEquals("Spotkanie", (proposed.single() as Change.AddEvent).event.title)
        val sent = Images.decode(sentImage!!)!!
        assertTrue("zaczerniony obszar musi być ciemny", Color.red(sent.getPixel((sent.width * 0.8f).toInt(), (sent.height * 0.2f).toInt())) < 60)
        assertTrue("reszta zostaje jasna", Color.red(sent.getPixel((sent.width * 0.1f).toInt(), (sent.height * 0.8f).toInt())) > 200)
    }

    @Test fun przyciskWczytajZrzutWolaWybor() {
        var picked = false
        val input = ScreenInput(null, { picked = true }, {}, TextRecognizer { "" }, null)
        rule.setContent { TodayScreen(data(), today, screen = input) }
        rule.onNodeWithTag("pick-screenshot").performClick()
        assertTrue(picked)
    }
}
