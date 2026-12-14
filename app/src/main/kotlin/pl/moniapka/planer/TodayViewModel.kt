package pl.moniapka.planer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.moniapka.engine.Medication
import pl.moniapka.planer.data.DayData
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.reminders.AlarmScheduler
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll

class TodayViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = PlannerRepository(PlannerDatabase.get(app).dao())
    private val alarms = AlarmScheduler(app)
    val today: LocalDate = LocalDate.now()

    val day: StateFlow<DayData?> = flow {
        repo.seedIfEmpty(today)
        alarms.rescheduleAll(repo.allMedications())
        emitAll(repo.day(today))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDone(key: String, done: Boolean) = viewModelScope.launch { repo.setDone(key, today, done) }

    fun saveMedication(med: Medication) = viewModelScope.launch {
        repo.saveMedication(med)
        alarms.schedule(med)
    }

    fun deleteMedication(med: Medication) = viewModelScope.launch {
        alarms.cancel(med.id)
        repo.deleteMedication(med)
    }

    /** Ręczne dodanie wydarzenia trafia do planu dopiero po zatwierdzeniu propozycji. */
    fun proposeEvent(event: pl.moniapka.engine.FixedEvent) = viewModelScope.launch {
        repo.submitProposal(
            pl.moniapka.engine.Proposal(
                "prop-" + UUID.randomUUID(), "Ręczna edycja",
                listOf(pl.moniapka.engine.Change.AddEvent("chg-" + UUID.randomUUID(), event)),
            ),
        )
    }

    fun approve(proposalId: String, accepted: Set<String>) = viewModelScope.launch {
        repo.approveProposal(proposalId, accepted)
    }

    fun reject(proposalId: String) = viewModelScope.launch { repo.rejectProposal(proposalId) }

    fun newMedicationId(): String = "med-" + UUID.randomUUID()

    fun canScheduleExact(): Boolean = alarms.canScheduleExact()
}
