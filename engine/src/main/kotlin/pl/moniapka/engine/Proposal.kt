package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate

/** Jedna zmiana w planie, którą użytkownik może zaakceptować albo odrzucić osobno. */
sealed interface Change {
    val id: String

    data class AddEvent(override val id: String, val event: FixedEvent) : Change
    data class MoveEvent(
        override val id: String,
        val eventId: String,
        val date: LocalDate,
        val start: Minute,
        val end: Minute,
    ) : Change
    data class RemoveEvent(override val id: String, val eventId: String) : Change
    /** Zmiana nazwy wydarzenia jednorazowego albo cyklicznego (po id). */
    data class RenameEvent(override val id: String, val eventId: String, val title: String) : Change
    /** Zajęcie powtarzane co tydzień w ten sam dzień i o tej samej porze (np. joga w poniedziałki). */
    data class AddWeekly(override val id: String, val event: WeeklyEvent) : Change
    data class AddGoal(override val id: String, val goal: Goal) : Change
    data class RemoveGoal(override val id: String, val goalId: String) : Change
    /** Nowy lek lub suplement (nazwa, dni, godzina). Nazwę zawsze zatwierdza użytkownik, zanim lek trafi do planu i alarmów. */
    data class AddMedication(override val id: String, val medication: Medication) : Change
}

/**
 * Propozycja zmian z jednego źródła (ręczna edycja, tekst, zrzut ekranu).
 * Nic nie trafia do planu, dopóki użytkownik jej nie zatwierdzi.
 */
data class Proposal(
    val id: String,
    val source: String,
    val changes: List<Change>,
)

/** Stan, na którym działają propozycje: to, co użytkownik już zatwierdził. */
data class PlannerState(
    val events: List<FixedEvent>,
    val goals: List<Goal>,
    val weekly: List<WeeklyEvent> = emptyList(),
    val medications: List<Medication> = emptyList(),
)

data class ApplyResult(val state: PlannerState, val skipped: List<Pair<Change, String>>)

/**
 * Stosuje zatwierdzone zmiany po kolei. Zmiana, której nie da się wykonać (brak celu,
 * duplikat identyfikatora), jest pomijana z powodem, a reszta przechodzi.
 */
fun applyChanges(state: PlannerState, changes: List<Change>): ApplyResult {
    var events = state.events
    var goals = state.goals
    var weekly = state.weekly
    var medications = state.medications
    val skipped = mutableListOf<Pair<Change, String>>()
    for (c in changes) {
        when (c) {
            is Change.AddEvent ->
                if (events.any { it.id == c.event.id }) skipped += c to "Wydarzenie już istnieje"
                else events = events + c.event
            is Change.MoveEvent -> {
                val e = events.find { it.id == c.eventId }
                val w = weekly.find { it.id == c.eventId }
                if (e == null && w == null) skipped += c to "Nie ma takiego wydarzenia"
                else if (c.start !in 0 until c.end || c.end > 24 * 60) skipped += c to "Nieprawidłowa godzina"
                else if (e != null) events = events.map { if (it.id == e.id) e.copy(date = c.date, start = c.start, end = c.end) else it }
                else weekly = weekly.map { if (it.id == c.eventId) w!!.copy(day = c.date.dayOfWeek, start = c.start, end = c.end) else it }
            }
            is Change.RenameEvent -> when {
                c.title.isBlank() -> skipped += c to "Pusta nazwa"
                events.any { it.id == c.eventId } ->
                    events = events.map { if (it.id == c.eventId) it.copy(title = c.title.trim()) else it }
                weekly.any { it.id == c.eventId } ->
                    weekly = weekly.map { if (it.id == c.eventId) it.copy(title = c.title.trim()) else it }
                else -> skipped += c to "Nie ma takiego wydarzenia"
            }
            is Change.RemoveEvent -> when {
                events.any { it.id == c.eventId } -> events = events.filterNot { it.id == c.eventId }
                weekly.any { it.id == c.eventId } -> weekly = weekly.filterNot { it.id == c.eventId }
                else -> skipped += c to "Nie ma takiego wydarzenia"
            }
            is Change.AddWeekly ->
                if (weekly.any { it.id == c.event.id }) skipped += c to "Zajęcie już istnieje"
                else weekly = weekly + c.event
            is Change.AddGoal ->
                if (goals.any { it.id == c.goal.id }) skipped += c to "Cel już istnieje"
                else goals = goals + c.goal
            is Change.AddMedication ->
                if (c.medication.name.isBlank()) skipped += c to "Pusta nazwa leku"
                else if (medications.any { it.id == c.medication.id }) skipped += c to "Lek już istnieje"
                else medications = medications + c.medication
            is Change.RemoveGoal ->
                if (goals.none { it.id == c.goalId }) skipped += c to "Nie ma takiego celu"
                else goals = goals.filterNot { it.id == c.goalId }
        }
    }
    return ApplyResult(PlannerState(events, goals, weekly, medications), skipped)
}

/** Pary wydarzeń, które nakładają się w czasie tego samego dnia (ostrzeżenie przed zatwierdzeniem). */
fun overlaps(events: List<FixedEvent>): List<Pair<FixedEvent, FixedEvent>> =
    events.flatMapIndexed { i, a ->
        events.drop(i + 1).filter { b -> a.date == b.date && a.start < b.end && b.start < a.end }.map { a to it }
    }

/** Opis zmiany po polsku do ekranu zatwierdzania. */
fun describe(change: Change, state: PlannerState): String = when (change) {
    is Change.AddEvent -> "Dodaj: ${change.event.title}, ${change.event.date} ${formatMinute(change.event.start)}–${formatMinute(change.event.end)}"
    is Change.MoveEvent -> {
        val title = state.events.find { it.id == change.eventId }?.title
            ?: state.weekly.find { it.id == change.eventId }?.title ?: "?"
        "Przenieś: $title na ${change.date} ${formatMinute(change.start)}–${formatMinute(change.end)}"
    }
    is Change.RemoveEvent -> {
        val w = state.weekly.find { it.id == change.eventId }
        if (w != null) "Usuń zajęcie cykliczne: ${w.title}"
        else "Usuń: ${state.events.find { it.id == change.eventId }?.title ?: "?"}"
    }
    is Change.RenameEvent -> "Zmień nazwę na: ${change.title}"
    is Change.AddWeekly -> "Dodaj co tydzień: ${change.event.title}, ${dayName(change.event.day)} ${formatMinute(change.event.start)}–${formatMinute(change.event.end)}"
    is Change.AddGoal -> "Nowy cel: ${change.goal.title}, ${change.goal.sessionsPerWeek}× w tygodniu"
    is Change.AddMedication -> change.medication.let {
        val kind = if (it.category == Category.SUPLEMENTY) "suplement" else "lek"
        val days = if (it.days.size == 7) "codziennie" else it.days.sortedBy { d -> d.value }.joinToString(", ") { d -> dayName(d) }
        "Dodaj $kind: ${it.name}, $days ${formatMinute(it.time)}"
    }
    is Change.RemoveGoal -> "Usuń cel: ${state.goals.find { it.id == change.goalId }?.title ?: "?"}"
}

private fun dayName(d: DayOfWeek): String = when (d) {
    DayOfWeek.MONDAY -> "poniedziałki"
    DayOfWeek.TUESDAY -> "wtorki"
    DayOfWeek.WEDNESDAY -> "środy"
    DayOfWeek.THURSDAY -> "czwartki"
    DayOfWeek.FRIDAY -> "piątki"
    DayOfWeek.SATURDAY -> "soboty"
    DayOfWeek.SUNDAY -> "niedziele"
}
