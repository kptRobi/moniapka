package pl.moniapka.planer.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import pl.moniapka.engine.Medication
import pl.moniapka.engine.Plan
import pl.moniapka.engine.Planner
import pl.moniapka.planer.SampleData

/** Wszystko, co ekran „Dziś" musi wiedzieć o jednym dniu. */
data class DayData(val plan: Plan, val medications: List<Medication>, val done: Set<String>)

class PlannerRepository(private val dao: PlannerDao) {

    val medications: Flow<List<Medication>> = dao.medications().map { list -> list.map { it.toModel() } }

    fun day(today: LocalDate): Flow<DayData> {
        val weekStart = SampleData.weekStart(today)
        return combine(
            dao.fixedEvents(), dao.goals(), dao.chores(), dao.medications(), dao.completions(today.toString()),
        ) { fixed, goals, chores, meds, done ->
            val plan = Planner.plan(
                weekStart, fixed.map { it.toModel() }, goals.map { it.toModel() }, chores.map { it.toModel() },
            )
            DayData(plan, meds.map { it.toModel() }, done.toSet())
        }
    }

    suspend fun setDone(key: String, date: LocalDate, done: Boolean) {
        val e = CompletionEntity(key, date.toString())
        if (done) dao.put(e) else dao.delete(e)
    }

    suspend fun saveMedication(m: Medication) = dao.put(m.toEntity())

    suspend fun deleteMedication(m: Medication) = dao.delete(m.toEntity())

    suspend fun medication(id: String): Medication? = dao.medication(id)?.toModel()

    suspend fun allMedications(): List<Medication> = dao.medicationsOnce().map { it.toModel() }

    /** Pierwsze uruchomienie: wstaw dane przykładowe z wymagań, raz. Użytkownik potem je edytuje. */
    suspend fun seedIfEmpty(today: LocalDate) {
        if (dao.meta("seeded") != null) return
        val s = SampleData.inputs(today)
        s.fixed.forEach { dao.put(it.toEntity()) }
        s.goals.forEach { dao.put(it.toEntity()) }
        s.chores.forEach { dao.put(it.toEntity()) }
        s.medications.forEach { dao.put(it.toEntity()) }
        dao.put(MetaEntity("seeded", "1"))
    }
}
