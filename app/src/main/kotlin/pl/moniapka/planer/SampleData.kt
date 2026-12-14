package pl.moniapka.planer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import pl.moniapka.engine.Category
import pl.moniapka.engine.Chore
import pl.moniapka.engine.ChoreSchedule
import pl.moniapka.engine.ClassicSolver
import pl.moniapka.engine.WeeklyEvent
import pl.moniapka.engine.expandWeek
import pl.moniapka.engine.Goal
import pl.moniapka.engine.Medication
import pl.moniapka.engine.Plan
import pl.moniapka.engine.hm

/** Dane przykładowe z wymagań, wstawiane do bazy przy pierwszym uruchomieniu (PlannerRepository.seedIfEmpty). */
object SampleData {
    const val CLEANING_ID = "sprzatanie"

    fun weekStart(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    class Inputs(
        val weekly: List<WeeklyEvent>,
        val goals: List<Goal>,
        val chores: List<Chore>,
        val medications: List<Medication>,
    )

    fun plan(today: LocalDate): Plan {
        val i = inputs(today)
        val mon = weekStart(today)
        return ClassicSolver.plan(mon, expandWeek(mon, emptyList(), i.weekly), i.goals, i.chores)
    }

    fun inputs(today: LocalDate): Inputs {
        val mon = weekStart(today)
        val weekly = DayOfWeek.entries.take(5).map {
            WeeklyEvent("praca-${it.value}", "Praca", Category.ZAWODOWE, it, hm(9), hm(17))
        } + listOf(
            WeeklyEvent("joga", "Joga", Category.SPORT, DayOfWeek.MONDAY, hm(18), hm(19)),
            WeeklyEvent("taniec", "Taniec", Category.SPORT, DayOfWeek.FRIDAY, hm(18), hm(19)),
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
        return Inputs(weekly, goals, chores, meds)
    }
}
