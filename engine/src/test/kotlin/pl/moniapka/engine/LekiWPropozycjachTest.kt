package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LekiWPropozycjachTest {
    private val today = LocalDate.of(2026, 12, 14)
    private var n = 0
    private val state = PlannerState(emptyList(), emptyList())
    private val med = Medication("m1", "Euthyrox", Category.LEKI, hm(7, 30), DayOfWeek.entries.toSet())

    @Test fun zatwierdzonyLekWchodziDoStanuADuplikatIPustaNazwaSaPomijane() {
        val r = applyChanges(state, listOf(
            Change.AddMedication("1", med), Change.AddMedication("2", med),
            Change.AddMedication("3", med.copy(id = "m2", name = " ")),
        ))
        assertEquals(listOf(med), r.state.medications)
        assertEquals(listOf("Lek już istnieje", "Pusta nazwa leku"), r.skipped.map { it.second })
    }

    @Test fun opisLekuISuplementu() {
        assertEquals("Dodaj lek: Euthyrox, codziennie 07:30", describe(Change.AddMedication("1", med), state))
        val s = med.copy(name = "D3", category = Category.SUPLEMENTY, days = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY))
        assertEquals("Dodaj suplement: D3, poniedziałki, piątki 07:30", describe(Change.AddMedication("2", s), state))
    }

    private fun run(reply: String, redactor: Redactor = Redactor()) =
        LlmTranslator({ reply }, RuleTranslator()).translate("x", today, redactor) { "i${n++}" }

    @Test fun modelMozeZaproponowacLekAleTylkoJakoPropozycje() {
        val r = run("""{"medications":[{"name":"Magnez","time":"21:15","days":["MONDAY","friday"],"supplement":true},
            {"name":"LEK_1","time":"08:00"}]}""", Redactor(mapOf("LEK_1" to "Euthyrox")))
        val meds = r.changes.map { (it as Change.AddMedication).medication }
        assertEquals(listOf("Magnez", "Euthyrox"), meds.map { it.name })
        assertEquals(Category.SUPLEMENTY, meds[0].category)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), meds[0].days)
        assertEquals(7, meds[1].days.size) // brak "days" = codziennie
        assertEquals(Category.LEKI, meds[1].category)
    }

    @Test fun zlyLekWOdpowiedziModeluOdrzucaCalaOdpowiedz() {
        listOf(
            """{"medications":[{"name":"","time":"08:00"}]}""",
            """{"medications":[{"name":"A","time":"8"}]}""",
            """{"medications":[{"name":"A","time":"08:00","days":["FUNDAY"]}]}""",
            """{"medications":[{"name":"A","time":"08:00","days":[]}]}""",
            """{"medications":[{"name":"A","time":"08:00","days":5}]}""",
            """{"medications":["A"]}""",
            """{"medications":[{"name":"LEK_9","time":"08:00"}]}""",
        ).forEach { reply ->
            val r = run(reply)
            assertTrue(r.changes.isEmpty(), reply) // reguły nie zrozumieją tekstu „x”
        }
    }
}
