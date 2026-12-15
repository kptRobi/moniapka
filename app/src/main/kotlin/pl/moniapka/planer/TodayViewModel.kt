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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll

class TodayViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppModules.repository(app)
    private val alarms = AppModules.reminders(app)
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

    /** Ręczne zmiany (dodanie, edycja, usunięcie) trafiają do planu dopiero po zatwierdzeniu propozycji. */
    fun propose(changes: List<pl.moniapka.engine.Change>) = viewModelScope.launch {
        if (changes.isNotEmpty()) {
            repo.submitProposal(pl.moniapka.engine.Proposal("prop-" + UUID.randomUUID(), "Ręczna edycja", changes))
        }
    }

    fun approve(proposalId: String, accepted: Set<String>) = viewModelScope.launch {
        repo.approveProposal(proposalId, accepted)
        alarms.rescheduleAll(repo.allMedications()) // nowe leki z propozycji dostają alarmy tak jak z formularza
    }

    fun reject(proposalId: String) = viewModelScope.launch { repo.rejectProposal(proposalId) }

    fun newMedicationId(): String = "med-" + UUID.randomUUID()

    fun canScheduleExact(): Boolean = alarms.canScheduleExact()
}
