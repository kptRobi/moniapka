package pl.moniapka.engine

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
    data class AddGoal(override val id: String, val goal: Goal) : Change
    data class RemoveGoal(override val id: String, val goalId: String) : Change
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
)

data class ApplyResult(val state: PlannerState, val skipped: List<Pair<Change, String>>)

/**
 * Stosuje zatwierdzone zmiany po kolei. Zmiana, której nie da się wykonać (brak celu,
 * duplikat identyfikatora), jest pomijana z powodem, a reszta przechodzi.
 */
fun applyChanges(state: PlannerState, changes: List<Change>): ApplyResult {
    var events = state.events
    var goals = state.goals
    val skipped = mutableListOf<Pair<Change, String>>()
    for (c in changes) {
        when (c) {
            is Change.AddEvent ->
                if (events.any { it.id == c.event.id }) skipped += c to "Wydarzenie już istnieje"
                else events = events + c.event
            is Change.MoveEvent -> {
                val e = events.find { it.id == c.eventId }
                if (e == null) skipped += c to "Nie ma takiego wydarzenia"
                else if (c.start !in 0 until c.end || c.end > 24 * 60) skipped += c to "Nieprawidłowa godzina"
                else events = events.map { if (it.id == e.id) e.copy(date = c.date, start = c.start, end = c.end) else it }
            }
            is Change.RemoveEvent ->
                if (events.none { it.id == c.eventId }) skipped += c to "Nie ma takiego wydarzenia"
                else events = events.filterNot { it.id == c.eventId }
            is Change.AddGoal ->
                if (goals.any { it.id == c.goal.id }) skipped += c to "Cel już istnieje"
                else goals = goals + c.goal
            is Change.RemoveGoal ->
                if (goals.none { it.id == c.goalId }) skipped += c to "Nie ma takiego celu"
                else goals = goals.filterNot { it.id == c.goalId }
        }
    }
    return ApplyResult(PlannerState(events, goals), skipped)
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
        val title = state.events.find { it.id == change.eventId }?.title ?: "?"
        "Przenieś: $title na ${change.date} ${formatMinute(change.start)}–${formatMinute(change.end)}"
    }
    is Change.RemoveEvent -> "Usuń: ${state.events.find { it.id == change.eventId }?.title ?: "?"}"
    is Change.AddGoal -> "Nowy cel: ${change.goal.title}, ${change.goal.sessionsPerWeek}× w tygodniu"
    is Change.RemoveGoal -> "Usuń cel: ${state.goals.find { it.id == change.goalId }?.title ?: "?"}"
}
