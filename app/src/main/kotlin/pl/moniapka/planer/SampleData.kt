package pl.moniapka.planer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import pl.moniapka.engine.Category
import pl.moniapka.engine.Chore
import pl.moniapka.engine.ChoreSchedule
import pl.moniapka.engine.FixedEvent
import pl.moniapka.engine.Goal
import pl.moniapka.engine.Medication
import pl.moniapka.engine.Plan
import pl.moniapka.engine.Planner
import pl.moniapka.engine.hm

/** Dane przykładowe z wymagań, wstawiane do bazy przy pierwszym uruchomieniu (PlannerRepository.seedIfEmpty). */
object SampleData {
    const val CLEANING_ID = "sprzatanie"

    fun weekStart(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    class Inputs(
        val fixed: List<FixedEvent>,
        val goals: List<Goal>,
        val chores: List<Chore>,
        val medications: List<Medication>,
    )

    fun plan(today: LocalDate): Plan {
        val i = inputs(today)
        return Planner.plan(weekStart(today), i.fixed, i.goals, i.chores)
    }

    fun inputs(today: LocalDate): Inputs {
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
        val meds = listOf(
            Medication("suplement-d3", "Witamina D3", Category.SUPLEMENTY, hm(8), DayOfWeek.entries.toSet()),
        )
        return Inputs(fixed, goals, chores, meds)
    }
}
