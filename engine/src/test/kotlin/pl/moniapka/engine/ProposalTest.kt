package pl.moniapka.engine

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProposalTest {
    private val d = LocalDate.of(2026, 12, 14)
    private val praca = FixedEvent("praca", "Praca", Category.ZAWODOWE, d, hm(9), hm(17))
    private val state = PlannerState(listOf(praca), listOf(Goal("g", "Włoski", Category.ROZWOJ, 3, 30)))

    @Test fun dodajPrzesunUsun() {
        val joga = FixedEvent("joga", "Joga", Category.SPORT, d, hm(18), hm(19))
        val r = applyChanges(
            state,
            listOf(
                Change.AddEvent("1", joga),
                Change.MoveEvent("2", "praca", d, hm(10), hm(18)),
                Change.RemoveEvent("3", "joga"),
            ),
        )
        assertTrue(r.skipped.isEmpty())
        assertEquals(listOf(praca.copy(start = hm(10), end = hm(18))), r.state.events)
    }

    @Test fun celeDodawaneIUsuwane() {
        val g = Goal("r", "Rysowanie", Category.HOBBY, 3, 45, 15)
        val r = applyChanges(state, listOf(Change.AddGoal("1", g), Change.RemoveGoal("2", "g")))
        assertEquals(listOf(g), r.state.goals)
    }

    @Test fun niemozliweZmianySaPomijaneZPowodemAResztaPrzechodzi() {
        val ok = FixedEvent("x", "X", Category.PRYWATNE, d, hm(8), hm(9))
        val bad = listOf(
            Change.AddEvent("a", praca), // duplikat
            Change.MoveEvent("b", "brak", d, hm(8), hm(9)),
            Change.MoveEvent("c", "praca", d, hm(9), hm(8)), // koniec przed początkiem
            Change.RemoveEvent("d", "brak"),
            Change.AddGoal("e", state.goals[0]),
            Change.RemoveGoal("f", "brak"),
        )
        val r = applyChanges(state, bad + Change.AddEvent("g", ok))
        assertEquals(6, r.skipped.size)
        assertEquals(listOf(praca, ok), r.state.events)
    }

    @Test fun nakladanieSieWydarzen() {
        val a = FixedEvent("a", "A", Category.PRYWATNE, d, hm(9), hm(10))
        val b = FixedEvent("b", "B", Category.PRYWATNE, d, hm(9, 30), hm(11))
        val c = FixedEvent("c", "C", Category.PRYWATNE, d, hm(10), hm(11)) // styka się z A, nie nakłada
        val other = FixedEvent("o", "O", Category.PRYWATNE, d.plusDays(1), hm(9), hm(10))
        assertEquals(listOf(a to b), overlaps(listOf(a, b, other)))
        assertTrue(overlaps(listOf(a, c)).isEmpty())
    }

    @Test fun opisyZmian() {
        assertEquals("Usuń: Praca", describe(Change.RemoveEvent("1", "praca"), state))
        assertEquals("Usuń: ?", describe(Change.RemoveEvent("1", "brak"), state))
        assertTrue(describe(Change.MoveEvent("1", "praca", d, hm(10), hm(11)), state).startsWith("Przenieś: Praca"))
        assertTrue(describe(Change.AddEvent("1", praca), state).startsWith("Dodaj: Praca"))
        assertTrue(describe(Change.AddGoal("1", state.goals[0]), state).contains("3×"))
        assertEquals("Usuń cel: Włoski", describe(Change.RemoveGoal("1", "g"), state))
    }
}
