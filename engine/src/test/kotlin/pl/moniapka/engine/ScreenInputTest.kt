package pl.moniapka.engine

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenInputTest {
    private val today = LocalDate.of(2026, 12, 14)
    private var n = 0
    private fun lines(text: String) = LineTranslator(RuleTranslator()).translate(text, today, Redactor()) { "i${n++}" }

    @Test fun kazdaLiniaOsobnoAZleLinieSaZglaszane() {
        val r = lines("""
            Poniedziałek 9:00-10:00 Spotkanie zespołu
            --- grafik ---
            wtorek 14:30 kontrola
        """.trimIndent())
        assertEquals(listOf("Spotkanie zespołu", "Kontrola"), r.changes.map { (it as Change.AddEvent).event.title })
        assertTrue(r.problem!!.contains("1 z 3") && r.problem!!.contains("grafik"))
    }

    @Test fun samaDobraTrescNieMaProblemu() {
        assertNull(lines("jutro o 15 basen").problem)
    }

    @Test fun pustyIZupelnieNiezrozumialyTekst() {
        assertNotNull(lines("   \n  ").problem)
        val r = lines("abc\ndef")
        assertTrue(r.changes.isEmpty()); assertNotNull(r.problem)
    }

    @Test fun zaDuzoLiniiJestObcinane() {
        val r = LineTranslator(RuleTranslator(), maxLines = 2).translate("jutro o 8 a\njutro o 9 b\njutro o 10 c", today, Redactor()) { "k${n++}" }
        assertEquals(2, r.changes.size)
    }

    @Test fun obrazDajeZmianyPoWalidacjiAlboBladBezZapasu() {
        val ok = """{"events":[{"title":"Spotkanie","date":"2026-12-15","start":"10:00","end":"11:00"}]}"""
        var sent: Triple<String, Int, String>? = null
        val t = ImageTranslator(ImageLanguageModel { prompt, img, mime -> sent = Triple(prompt, img.size, mime); ok })
        val r = t.translate(byteArrayOf(1, 2, 3), "image/jpeg", today, Redactor()) { "x${n++}" }
        assertEquals("Spotkanie", (r.changes.single() as Change.AddEvent).event.title)
        assertEquals(3, sent!!.second); assertEquals("image/jpeg", sent!!.third)
        assertTrue(sent!!.first.contains("zrzut ekranu"))

        assertNotNull(ImageTranslator(ImageLanguageModel { _, _, _ -> "to nie json" }).translate(byteArrayOf(1), "image/png", today, Redactor()) { "y${n++}" }.problem)
        assertNotNull(ImageTranslator(ImageLanguageModel { _, _, _ -> error("sieć") }).translate(byteArrayOf(1), "image/png", today, Redactor()) { "z${n++}" }.problem)
    }
}
