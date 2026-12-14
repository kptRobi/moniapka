package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TranslatorTest {
    private val today = LocalDate.of(2026, 12, 14) // poniedziałek
    private var n = 0
    private fun t(s: String) = RuleTranslator().translate(s, today, Redactor()) { "id${n++}" }

    @Test fun jutroZGodzina() {
        val e = (t("jutro o 15 wizyta u dentysty").changes.single() as Change.AddEvent).event
        assertEquals(today.plusDays(1), e.date)
        assertEquals(hm(15), e.start); assertEquals(hm(16), e.end)
        assertEquals("Wizyta u dentysty", e.title)
        assertEquals(Category.WIZYTY_ZDROWOTNE, e.category)
    }

    @Test fun przedzialCzasu() {
        val e = (t("środa 9:30 do 10:45 kontrola").changes.single() as Change.AddEvent).event
        assertEquals(LocalDate.of(2026, 12, 16), e.date)
        assertEquals(hm(9, 30), e.start); assertEquals(hm(10, 45), e.end)
    }

    @Test fun cyklicznePoLiczbieMnogiej() {
        val w = (t("w piątki 18:00-19:00 taniec").changes.single() as Change.AddWeekly).event
        assertEquals(DayOfWeek.FRIDAY, w.day); assertEquals("Taniec", w.title)
    }

    @Test fun coTydzienZDniem() {
        val w = (t("co tydzień wtorek 7 basen").changes.single() as Change.AddWeekly).event
        assertEquals(DayOfWeek.TUESDAY, w.day)
    }

    @Test fun bezGodzinyAniNazwyToProblem() {
        assertNotNull(t("jutro wizyta").problem)
        assertNotNull(t("jutro o 15").problem)
        assertNotNull(t("   ").problem)
        assertTrue(t("jutro o 25 lekarz").changes.isEmpty())
        assertNotNull(t("co tydzień o 8 joga").problem)
    }

    @Test fun dzisIPojutrze() {
        assertEquals(today, (t("dziś 12 obiad").changes.single() as Change.AddEvent).event.date)
        assertEquals(today.plusDays(2), (t("pojutrze o 8 zakupy").changes.single() as Change.AddEvent).event.date)
    }
}
