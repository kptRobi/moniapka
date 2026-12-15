package pl.moniapka.planer.data

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import pl.moniapka.engine.Medication
import pl.moniapka.engine.Plan
import pl.moniapka.engine.PlannerState
import pl.moniapka.engine.Proposal
import pl.moniapka.engine.applyChanges
import pl.moniapka.engine.ClassicSolver
import pl.moniapka.engine.PlanSolver
import pl.moniapka.engine.expandWeek
import pl.moniapka.planer.SampleData

/** Wszystko, co ekran „Dziś" musi wiedzieć o jednym dniu. */
data class DayData(
    val plan: Plan,
    val medications: List<Medication>,
    val done: Set<String>,
    val proposals: List<Proposal> = emptyList(),
    val state: PlannerState = PlannerState(emptyList(), emptyList()),
)

private data class Five<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

class PlannerRepository(
    private val dao: PlannerDao,
    private val solver: PlanSolver = ClassicSolver,
) {

    val medications: Flow<List<Medication>> = dao.medications().map { list -> list.map { it.toModel() } }

    fun day(today: LocalDate): Flow<DayData> {
        val weekStart = SampleData.weekStart(today)
        return combine(
            combine(dao.fixedEvents(), dao.goals(), dao.chores(), dao.medications(), dao.completions(today.toString())) {
                fixed, goals, chores, meds, done -> Five(fixed, goals, chores, meds, done)
            },
            dao.proposals(),
            dao.weeklyEvents(),
        ) { f, proposals, w ->
            val (fixed, goals, chores, meds, done) = f
            val weekly = w.map { it.toModel() }
            val plan = solver.plan(
                weekStart, expandWeek(weekStart, fixed.map { it.toModel() }, weekly),
                goals.map { it.toModel() }, chores.map { it.toModel() },
            )
            DayData(
                plan, meds.map { it.toModel() }, done.toSet(), proposals.map { it.toModel() },
                PlannerState(fixed.map { it.toModel() }, goals.map { it.toModel() }, weekly, meds.map { it.toModel() }),
            )
        }
    }

    suspend fun setDone(key: String, date: LocalDate, done: Boolean) {
        val e = CompletionEntity(key, date.toString())
        if (done) dao.put(e) else dao.delete(e)
    }

    suspend fun submitProposal(p: Proposal) = dao.put(p.toEntity())

    suspend fun rejectProposal(id: String) = dao.deleteProposal(id)

    /** Stosuje tylko zaakceptowane zmiany, zapisuje wynik i usuwa propozycję. Zwraca pominięte zmiany z powodem. */
    suspend fun approveProposal(id: String, accepted: Set<String>): List<String> {
        val proposal = dao.proposal(id)?.toModel() ?: return emptyList()
        val before = PlannerState(
            dao.fixedEventsOnce().map { it.toModel() }, dao.goalsOnce().map { it.toModel() },
            dao.weeklyOnce().map { it.toModel() }, dao.medicationsOnce().map { it.toModel() },
        )
        val result = applyChanges(before, proposal.changes.filter { it.id in accepted })
        (before.events.map { it.id } - result.state.events.map { it.id }.toSet()).forEach { dao.deleteFixedEvent(it) }
        (before.goals.map { it.id } - result.state.goals.map { it.id }.toSet()).forEach { dao.deleteGoal(it) }
        (before.weekly.map { it.id } - result.state.weekly.map { it.id }.toSet()).forEach { dao.deleteWeekly(it) }
        result.state.weekly.forEach { dao.put(it.toEntity()) }
        result.state.events.forEach { dao.put(it.toEntity()) }
        result.state.goals.forEach { dao.put(it.toEntity()) }
        (result.state.medications.map { it.id } - before.medications.map { it.id }.toSet()).forEach { id ->
            result.state.medications.first { it.id == id }.let { dao.put(it.toEntity()) }
        }
        dao.deleteProposal(id)
        return result.skipped.map { it.second }
    }

    suspend fun saveMedication(m: Medication) = dao.put(m.toEntity())

    suspend fun deleteMedication(m: Medication) = dao.delete(m.toEntity())

    suspend fun medication(id: String): Medication? = dao.medication(id)?.toModel()

    suspend fun allMedications(): List<Medication> = dao.medicationsOnce().map { it.toModel() }

    /** Pierwsze uruchomienie: wstaw dane przykładowe z wymagań, raz. Użytkownik potem je edytuje. */
    suspend fun seedIfEmpty(today: LocalDate) {
        if (dao.meta("seeded") != null) return
        val s = SampleData.inputs(today)
        s.weekly.forEach { dao.put(it.toEntity()) }
        s.goals.forEach { dao.put(it.toEntity()) }
        s.chores.forEach { dao.put(it.toEntity()) }
        s.medications.forEach { dao.put(it.toEntity()) }
        dao.put(MetaEntity("seeded", "1"))
    }
}
