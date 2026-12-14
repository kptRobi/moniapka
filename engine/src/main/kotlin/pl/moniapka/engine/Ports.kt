package pl.moniapka.engine

import java.time.LocalDate

/*
 * Granice modułów (ADR-0007). Reszta aplikacji zależy od tych interfejsów, nigdy od konkretnych
 * implementacji, więc wymiana modułu (np. solvera, alarmów) nie dotyka pozostałych.
 * Implementacje są składane w jednym miejscu (AppModules w aplikacji).
 */

/** Układa plan tygodnia. Dziś: klasyczny solver; później np. wersja podpowiadana przez LLM. */
interface PlanSolver {
    fun plan(weekStart: LocalDate, fixed: List<FixedEvent>, goals: List<Goal>, chores: List<Chore>): Plan
}

/** Domyślny solver oparty na regułach, bez sieci i bez LLM. */
object ClassicSolver : PlanSolver {
    override fun plan(weekStart: LocalDate, fixed: List<FixedEvent>, goals: List<Goal>, chores: List<Chore>): Plan =
        Planner.plan(weekStart, fixed, goals, chores)
}

/** Przypomnienia o lekach. Dziś: alarmy systemowe Androida; można podmienić na inny mechanizm. */
interface MedicationReminders {
    fun canScheduleExact(): Boolean
    fun schedule(med: Medication)
    fun cancel(medId: String)
    fun rescheduleAll(meds: List<Medication>)
}
