package pl.moniapka.planer

import android.content.Context
import pl.moniapka.engine.ClassicSolver
import pl.moniapka.engine.MedicationReminders
import pl.moniapka.engine.PlanSolver
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.reminders.AlarmScheduler

/**
 * Jedyne miejsce, które wie, jaka implementacja stoi za którym modułem (ADR-0007).
 * Wymiana modułu (inny solver, inny mechanizm przypomnień, później OCR, STT, LLM) to zmiana tutaj,
 * reszta aplikacji zna tylko interfejsy z pakietu engine.
 */
object AppModules {
    val solver: PlanSolver = ClassicSolver

    fun reminders(context: Context): MedicationReminders = AlarmScheduler(context.applicationContext)

    fun repository(context: Context): PlannerRepository =
        PlannerRepository(PlannerDatabase.get(context).dao(), solver)
}
