package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LlmTranslatorTest {
    private val today = LocalDate.of(2026, 12, 14)
    private var n = 0
    private val redactor = Redactor(mapOf("WIZYTA_1" to "Dr Kowalska"))

    private fun run(reply: String, text: String = "jutro o 15 wizyta u dr Kowalska", sent: MutableList<String> = mutableListOf()): TranslationResult {
        val model = LanguageModel { sent += it; reply }
        return LlmTranslator(model, RuleTranslator()).translate(text, today, redactor) { "i${n++}" }
    }

    @Test fun poprawnaOdpowiedzJestZamieniana_aZnacznikiOdslaniane() {
        val sent = mutableListOf<String>()
        val r = run("""{"events":[{"title":"Wizyta WIZYTA_1","date":"2026-12-15","start":"15:00","end":"15:45","weekly":false}]}""", "jutro o 15 wizyta Dr Kowalska", sent)
        val e = (r.changes.single() as Change.AddEvent).event
        assertEquals("Wizyta Dr Kowalska", e.title)
        assertEquals(hm(15), e.start); assertEquals(hm(15, 45), e.end)
        assertEquals(Category.WIZYTY_ZDROWOTNE, e.category)
        assertTrue("WIZYTA_1" in sent.single() && "Kowalska" !in sent.single(), "do modelu idzie tylko znacznik")
    }

    @Test fun zajecieCykliczneZDniemTygodnia() {
        val r = run("""```json
            {"events":[{"title":"Taniec","weekday":"FRIDAY","start":"18:00","end":"19:00","weekly":true}]}
            ```""")
        assertEquals(DayOfWeek.FRIDAY, (r.changes.single() as Change.AddWeekly).event.day)
    }

    @Test fun zlaOdpowiedzModeluWracaDoRegul() {
        val bad = listOf(
            "to nie json",
            """{"events":[]}""",
            """{"events":[{"title":"X WIZYTA_9","date":"2026-12-15","start":"10:00"}]}""", // nieznany znacznik
            """{"events":[{"title":"X","date":"2026-12-15","start":"25:00"}]}""",
            """{"events":[{"title":"X","date":"2026-12-15","start":"10:00","end":"09:00"}]}""",
            """{"events":[{"title":"","date":"2026-12-15","start":"10:00"}]}""",
            """{"events":[{"title":"X","date":"2020-01-01","start":"10:00"}]}""",
            """{"events":[{"title":"X","date":"zły","start":"10:00"}]}""",
            """{"events":[{"title":"X","weekly":true,"start":"10:00"}]}""",
            """{"events":["x"]}""",
            """{"nic":1}""",
        )
        bad.forEach { reply ->
            val r = run(reply, "jutro o 15 kontrola")
            val e = (r.changes.single() as Change.AddEvent).event
            assertEquals("Kontrola", e.title, reply) // wynik z reguł
            assertNotNull(r.problem, reply)
        }
    }

    @Test fun zaDuzoWydarzenInieDostepnyModelOdrzucane() {
        val many = (1..11).joinToString(",") { """{"title":"A$it","date":"2026-12-15","start":"10:00"}""" }
        assertTrue(run("""{"events":[$many]}""", "cos").changes.isEmpty())
        val r = LlmTranslator({ error("brak sieci") }, RuleTranslator()).translate("jutro o 9 basen", today, redactor) { "j${n++}" }
        assertEquals("Basen", (r.changes.single() as Change.AddEvent).event.title)
        assertNotNull(r.problem)
    }

    @Test fun niezrozumialeIModelIReguly_dajaProblem() {
        val r = run("""{"events":[]}""", "cos")
        assertTrue(r.changes.isEmpty()); assertNotNull(r.problem)
    }

    @Test fun redactorForZnakujeLekiIWizyty() {
        val med = Medication("m", "Euthyrox", Category.LEKI, 450, setOf(DayOfWeek.MONDAY))
        val visit = FixedEvent("v", "Endokrynolog", Category.WIZYTY_ZDROWOTNE, today, 600, 660)
        val r = redactorFor(listOf(med), listOf(visit, visit.copy(id = "w", title = "Obiad", category = Category.PRYWATNE)), emptyList())
        assertEquals("LEK_1 i WIZYTA_1", r.redact("Euthyrox i Endokrynolog"))
        assertEquals("Obiad", r.redact("Obiad"))
    }

    @Test fun miniJson() {
        assertEquals(mapOf("a" to listOf(1.0, true, null, "x\ny\u0041")), MiniJson.parse(""" {"a":[1, true,null,"x\ny\u0041"]} """))
        assertEquals(emptyMap<String, Any?>(), MiniJson.parse("{}"))
        assertEquals(emptyList<Any?>(), MiniJson.parse(" [ ] "))
        assertEquals(-2.5, MiniJson.parse("-2.5"))
        assertEquals(false, MiniJson.parse("false"))
        listOf("{", "[1,", "{\"a\" 1}", "{1:2}", "\"abc", "tru", "1 2", "[1 2]", "{\"a\":1 \"b\":2}", "\"\\x\"", "\"\\u12\"", "-").forEach {
            assertFailsWith<IllegalArgumentException>(it) { MiniJson.parse(it) }
        }
        assertNull(MiniJson.parse("null"))
    }
}
