package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MedicationTest {
    private val mon = LocalDate.of(2026, 12, 14) // poniedziałek
    private fun med(days: Set<DayOfWeek>, time: Minute = hm(8), enabled: Boolean = true) =
        Medication("m", "Lek", Category.LEKI, time, days, enabled)

    @Test fun nastepnaDawkaTegoSamegoDniaGdyJeszczeNieMinela() {
        val m = med(setOf(DayOfWeek.MONDAY))
        assertEquals(mon.atTime(8, 0), m.nextDose(mon.atTime(7, 59)))
    }

    @Test fun dawkaODokladnejGodzinieLiczySieJakoMinionaIPrzechodziNaNastepnyTydzien() {
        val m = med(setOf(DayOfWeek.MONDAY))
        assertEquals(mon.plusDays(7).atTime(8, 0), m.nextDose(mon.atTime(8, 0)))
    }

    @Test fun pomijaDniBezDawki() {
        val m = med(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY))
        assertEquals(LocalDateTime.of(2026, 12, 16, 8, 0), m.nextDose(mon.atTime(12, 0)))
        assertEquals(LocalDateTime.of(2026, 12, 19, 8, 0), m.nextDose(LocalDateTime.of(2026, 12, 16, 9, 0)))
    }

    @Test fun wylaczonyLekNieMaDawki() {
        assertNull(med(setOf(DayOfWeek.MONDAY), enabled = false).nextDose(mon.atTime(0, 0)))
    }

    @Test fun walidacja() {
        assertFailsWith<IllegalArgumentException> { med(emptySet()) }
        assertFailsWith<IllegalArgumentException> { med(setOf(DayOfWeek.MONDAY), time = 24 * 60) }
        assertFailsWith<IllegalArgumentException> {
            Medication("x", "Joga", Category.SPORT, hm(8), setOf(DayOfWeek.MONDAY))
        }
    }

    @Test fun lekiNaDzienPosortowane() {
        val a = med(setOf(DayOfWeek.MONDAY), hm(20)).copy(id = "a")
        val b = med(setOf(DayOfWeek.MONDAY), hm(8)).copy(id = "b")
        val c = med(setOf(DayOfWeek.TUESDAY), hm(9)).copy(id = "c")
        assertEquals(listOf("b", "a"), medicationsFor(mon, listOf(a, b, c)).map { it.id })
    }
}
