package pl.moniapka.planer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import pl.moniapka.engine.Category
import pl.moniapka.engine.Chore
import pl.moniapka.engine.ChoreSchedule
import pl.moniapka.engine.FixedEvent
import pl.moniapka.engine.Goal
import pl.moniapka.engine.Plan
import pl.moniapka.engine.Planner
import pl.moniapka.engine.hm

/** Dane przykładowe z wymagań, do czasu zapisu w Room (kamień M3). */
object SampleData {
    const val CLEANING_ID = "sprzatanie"

    fun weekStart(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun plan(today: LocalDate): Plan {
        val mon = weekStart(today)
        val fixed = (0..4).map {
            FixedEvent("praca-$it", "Praca", Category.ZAWODOWE, mon.plusDays(it.toLong()), hm(9), hm(17))
        } + listOf(
            FixedEvent("joga", "Joga", Category.SPORT, mon, hm(18), hm(19)),
            FixedEvent("taniec", "Taniec", Category.SPORT, mon.plusDays(4), hm(18), hm(19)),
        )
        val goals = listOf(
            Goal("wloski", "Włoski", Category.ROZWOJ, 3, 30, 15),
            Goal("rysowanie", "Rysowanie", Category.HOBBY, 3, 45, 15),
            Goal("biodra", "Ćwiczenia na biodra", Category.SPORT, 3, 20, 10),
        )
        val chores = listOf(
            Chore(CLEANING_ID, "Sprzątanie 20 min", Category.PRYWATNE, 20, ChoreSchedule.Daily),
            Chore("zakupy", "Zakupy", Category.PRYWATNE, 45, ChoreSchedule.EveryNDays(2, 4)),
        )
        return Planner.plan(mon, fixed, goals, chores)
    }
}
