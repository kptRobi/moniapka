package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate

/** Sztywne zajęcie powtarzane co tydzień (praca, joga, taniec). */
data class WeeklyEvent(
    val id: String,
    val title: String,
    val category: Category,
    val day: DayOfWeek,
    val start: Minute,
    val end: Minute,
) {
    init {
        require(start in 0 until end && end <= 24 * 60) { "Nieprawidłowy przedział $start–$end" }
    }

    /** Wystąpienie w tygodniu zaczynającym się w [weekStart] (poniedziałek). */
    fun occurrenceIn(weekStart: LocalDate): FixedEvent =
        FixedEvent(id, title, category, weekStart.plusDays((day.value - 1).toLong()), start, end)
}

/** Wydarzenia jednorazowe plus wystąpienia zajęć cyklicznych w danym tygodniu. */
fun expandWeek(weekStart: LocalDate, once: List<FixedEvent>, weekly: List<WeeklyEvent>): List<FixedEvent> =
    once + weekly.map { it.occurrenceIn(weekStart) }
