package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Kreator „Zaplanuj tydzień”: użytkownik wskazuje dni zakupów i gotowania, a my zamieniamy to
 * w propozycję zwykłych wydarzeń (domyślnie po 60 minut, o 17:30 i 18:30), które można poprawić.
 * Resztę tygodnia układa solver.
 */
fun weekWizardChanges(
    weekStart: LocalDate,
    shoppingDays: Set<DayOfWeek>,
    cookingDays: Set<DayOfWeek>,
    newId: () -> String,
): List<Change> {
    fun at(day: DayOfWeek) = weekStart.plusDays(((day.value - weekStart.dayOfWeek.value + 7) % 7).toLong())
    fun add(title: String, day: DayOfWeek, start: Minute): Change =
        Change.AddEvent(newId(), FixedEvent(newId(), title, Category.PRYWATNE, at(day), start, start + 60))
    val shopping = DayOfWeek.entries.filter { it in shoppingDays }.map { add("Zakupy", it, hm(17, 30)) }
    val cooking = DayOfWeek.entries.filter { it in cookingDays }.map { add("Gotowanie", it, hm(18, 30)) }
    return (shopping + cooking).sortedBy { (it as Change.AddEvent).event.date }
}
