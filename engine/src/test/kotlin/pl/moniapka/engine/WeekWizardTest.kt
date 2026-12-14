package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekWizardTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private var n = 0

    @Test fun zakupyIGotowanieTrafiajaNaWskazaneDniPoKolei() {
        val c = weekWizardChanges(monday, setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY), setOf(DayOfWeek.MONDAY)) { "i${n++}" }
        val events = c.map { (it as Change.AddEvent).event }
        assertEquals(listOf("Gotowanie", "Zakupy", "Zakupy"), events.map { it.title })
        assertEquals(listOf(monday, monday.plusDays(2), monday.plusDays(6)), events.map { it.date })
        assertTrue(events.all { it.end - it.start == 60 })
        assertEquals(c.size, c.map { it.id }.toSet().size)
    }

    @Test fun pustyWyborDajePustaPropozycje() {
        assertTrue(weekWizardChanges(monday, emptySet(), emptySet()) { "x${n++}" }.isEmpty())
    }
}
