package pl.moniapka.engine

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PlannerTest {
    private val mon = LocalDate.of(2026, 12, 14) // poniedziałek
    private val s = DaySettings(dayStart = hm(8), dayEnd = hm(20), bufferMinutes = 0)

    private fun fixed(id: String, day: Int, from: Minute, to: Minute) =
        FixedEvent(id, id, Category.ZAWODOWE, mon.plusDays(day.toLong()), from, to)

    @Test fun `pusty dzien ma jedno okno na cały dzien`() {
        assertEquals(listOf(Window(hm(8), hm(20))), Planner.freeWindows(s, emptyList()))
    }

    @Test fun `wydarzenie dzieli dzien na dwa okna`() {
        val w = Planner.freeWindows(s, listOf(Window(hm(12), hm(13))))
        assertEquals(listOf(Window(hm(8), hm(12)), Window(hm(13), hm(20))), w)
    }

    @Test fun `odstep po wydarzeniach zmniejsza okna`() {
        val w = Planner.freeWindows(s.copy(bufferMinutes = 10), listOf(Window(hm(12), hm(13))))
        assertEquals(listOf(Window(hm(8), hm(11, 50)), Window(hm(13, 10), hm(20))), w)
    }

    @Test fun `nakladajace sie wydarzenia sa laczone`() {
        val w = Planner.freeWindows(s, listOf(Window(hm(9), hm(11)), Window(hm(10), hm(12))))
        assertEquals(listOf(Window(hm(8), hm(9)), Window(hm(12), hm(20))), w)
    }

    @Test fun `dzien calkowicie zajety nie ma okien`() {
        assertTrue(Planner.freeWindows(s, listOf(Window(0, 24 * 60))).isEmpty())
    }

    @Test fun `sprzatanie codziennie daje siedem pozycji`() {
        val p = Planner.plan(mon, emptyList(), emptyList(),
            listOf(Chore("c", "Sprzątanie", Category.PRYWATNE, 20, ChoreSchedule.Daily)), s)
        assertEquals(7, p.items.count { it.kind == ItemKind.CHORE })
        assertTrue(p.unplaced.isEmpty())
    }

    @Test fun `gotowanie tylko we wskazane dni`() {
        val dates = setOf(mon.plusDays(6), mon.plusDays(2), mon.plusDays(30))
        val p = Planner.plan(mon, emptyList(), emptyList(),
            listOf(Chore("g", "Gotowanie", Category.PRYWATNE, 60, ChoreSchedule.OnDates(dates))), s)
        assertEquals(setOf(mon.plusDays(2), mon.plusDays(6)), p.items.map { it.date }.toSet())
    }

    @Test fun `zakupy co 2-4 dni daja dwa razy w tygodniu`() {
        val p = Planner.plan(mon, emptyList(), emptyList(),
            listOf(Chore("z", "Zakupy", Category.PRYWATNE, 45, ChoreSchedule.EveryNDays(2, 4))), s)
        val days = p.items.map { it.date }
        assertEquals(listOf(mon.plusDays(2), mon.plusDays(5)), days)
    }

    @Test fun `zakupy co jeden dzien to kazdy dzien`() {
        val week = (0..6).map { mon.plusDays(it.toLong()) }
        val c = Chore("z", "Zakupy", Category.PRYWATNE, 10, ChoreSchedule.EveryNDays(1, 1))
        assertEquals(week, Planner.choreDays(c, week))
    }

    @Test fun `obowiazek omija sztywne wydarzenie`() {
        val p = Planner.plan(mon, listOf(fixed("praca", 0, hm(8), hm(16))), emptyList(),
            listOf(Chore("c", "Sprzątanie", Category.PRYWATNE, 20, ChoreSchedule.Daily)), s)
        val c = p.forDay(mon).first { it.kind == ItemKind.CHORE }
        assertEquals(hm(16), c.start)
    }

    @Test fun `dzien ciasny - obowiazek bez miejsca ladue w nieumieszczonych`() {
        val p = Planner.plan(mon, listOf(fixed("praca", 0, hm(8), hm(20))), emptyList(),
            listOf(Chore("c", "Sprzątanie", Category.PRYWATNE, 20, ChoreSchedule.Daily)), s)
        assertEquals(1, p.unplaced.size)
        assertEquals(mon, p.unplaced.single().date)
    }

    @Test fun `cel jest rozlozony na rozne dni`() {
        val g = Goal("i", "Włoski", Category.ROZWOJ, 3, 30)
        val p = Planner.plan(mon, emptyList(), listOf(g), emptyList(), s)
        val days = p.items.map { it.date }
        assertEquals(3, days.size)
        assertEquals(3, days.toSet().size)
        // Rozstaw: nie sąsiednie dni, jeśli da się inaczej.
        val sorted = days.sorted()
        assertTrue(sorted.zipWithNext().all { (a, b) -> java.time.temporal.ChronoUnit.DAYS.between(a, b) >= 2 })
    }

    @Test fun `sesja skraca sie do wolnego okna`() {
        val g = Goal("r", "Rysowanie", Category.HOBBY, 1, 60, minMinutes = 15)
        val busy = (0..6).map { fixed("p$it", it, hm(8), hm(19, 30)) }
        val p = Planner.plan(mon, busy, listOf(g), emptyList(), s)
        val session = p.items.single { it.kind == ItemKind.GOAL }
        assertEquals(30, session.minutes)
    }

    @Test fun `okno krotsze niz minimum - sesja nieumieszczona`() {
        val g = Goal("r", "Rysowanie", Category.HOBBY, 1, 60, minMinutes = 45)
        val busy = (0..6).map { fixed("p$it", it, hm(8), hm(19, 30)) }
        val p = Planner.plan(mon, busy, listOf(g), emptyList(), s)
        assertTrue(p.items.none { it.kind == ItemKind.GOAL })
        assertEquals(1, p.unplaced.size)
    }

    @Test fun `cel z siedmioma sesjami zajmuje caly tydzien`() {
        val g = Goal("j", "Joga", Category.SPORT, 7, 20)
        val p = Planner.plan(mon, emptyList(), listOf(g), emptyList(), s)
        assertEquals(7, p.items.map { it.date }.toSet().size)
    }

    @Test fun `wydarzenia spoza tygodnia sa pomijane`() {
        val p = Planner.plan(mon, listOf(fixed("stare", -3, hm(9), hm(10))), emptyList(), emptyList(), s)
        assertTrue(p.items.isEmpty())
    }

    @Test fun `plan jest deterministyczny`() {
        val goals = listOf(Goal("a", "A", Category.SPORT, 3, 30), Goal("b", "B", Category.HOBBY, 2, 45))
        val chores = listOf(Chore("c", "C", Category.PRYWATNE, 20, ChoreSchedule.Daily))
        assertEquals(Planner.plan(mon, emptyList(), goals, chores, s), Planner.plan(mon, emptyList(), goals, chores, s))
    }

    @Test fun `plan z solvera przechodzi walidacje`() {
        val fx = listOf(fixed("praca", 0, hm(9), hm(17)), fixed("joga", 0, hm(18), hm(19)), fixed("taniec", 4, hm(18), hm(19)))
        val goals = listOf(Goal("i", "Włoski", Category.ROZWOJ, 3, 30), Goal("r", "Rysowanie", Category.HOBBY, 3, 45, 15))
        val chores = listOf(Chore("c", "Sprzątanie", Category.PRYWATNE, 20, ChoreSchedule.Daily),
            Chore("z", "Zakupy", Category.PRYWATNE, 45, ChoreSchedule.EveryNDays(2, 4)))
        val p = Planner.plan(mon, fx, goals, chores, s)
        assertEquals(emptyList(), PlanValidator.validate(p, fx, goals, s))
    }

    @Test fun `formatowanie godziny`() {
        assertEquals("07:05", formatMinute(hm(7, 5)))
    }

    @Test fun `walidator wykrywa nakladanie i wyjscie poza okno`() {
        val a = PlanItem("a", "A", Category.SPORT, ItemKind.GOAL, mon, hm(9), hm(10))
        val b = PlanItem("b", "B", Category.SPORT, ItemKind.GOAL, mon, hm(9, 30), hm(10, 30))
        val c = PlanItem("c", "C", Category.SPORT, ItemKind.CHORE, mon, hm(6), hm(7))
        val v = PlanValidator.validate(Plan(mon, listOf(a, b, c), emptyList()), emptyList(), emptyList(), s)
        assertEquals(setOf("Poza oknem dnia", "Nakłada się z „A”"), v.map { it.message }.toSet())
    }

    @Test fun `walidator wykrywa przesuniete sztywne wydarzenie`() {
        val f = fixed("praca", 0, hm(9), hm(10))
        val moved = PlanItem("praca", "praca", Category.ZAWODOWE, ItemKind.FIXED, mon, hm(10), hm(11))
        val v = PlanValidator.validate(Plan(mon, listOf(moved), emptyList()), listOf(f), emptyList(), s)
        assertEquals(1, v.size)
    }

    @Test fun `walidator wykrywa za krotka sesje`() {
        val g = Goal("r", "Rysowanie", Category.HOBBY, 1, 60, 30)
        val short = PlanItem("r", "Rysowanie", Category.HOBBY, ItemKind.GOAL, mon, hm(9), hm(9, 10))
        val v = PlanValidator.validate(Plan(mon, listOf(short), emptyList()), emptyList(), listOf(g), s)
        assertEquals(listOf("Sesja krótsza niż minimum 30 min"), v.map { it.message })
    }

    @Test fun `nieprawidlowe dane sa odrzucane`() {
        assertFailsWith<IllegalArgumentException> { FixedEvent("x", "x", Category.PRYWATNE, mon, 600, 500) }
        assertFailsWith<IllegalArgumentException> { Goal("x", "x", Category.SPORT, 0, 30) }
        assertFailsWith<IllegalArgumentException> { Goal("x", "x", Category.SPORT, 1, 30, 40) }
        assertFailsWith<IllegalArgumentException> { Chore("x", "x", Category.PRYWATNE, 0, ChoreSchedule.Daily) }
        assertFailsWith<IllegalArgumentException> { ChoreSchedule.EveryNDays(3, 2) }
        assertFailsWith<IllegalArgumentException> { DaySettings(dayStart = 600, dayEnd = 500) }
        assertFailsWith<IllegalArgumentException> { DaySettings(bufferMinutes = -1) }
    }
}
