package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Lek lub suplement przyjmowany o stałej porze w wybrane dni tygodnia (F5). */
data class Medication(
    val id: String,
    val name: String,
    val category: Category,
    val time: Minute,
    val days: Set<DayOfWeek>,
    val enabled: Boolean = true,
) {
    init {
        require(category == Category.LEKI || category == Category.SUPLEMENTY) { "Tylko leki lub suplementy" }
        require(time in 0 until 24 * 60) { "Godzina poza dobą" }
        require(days.isNotEmpty()) { "Wskaż co najmniej jeden dzień" }
    }

    fun takenOn(date: LocalDate): Boolean = enabled && date.dayOfWeek in days

    /** Najbliższa dawka ściśle po [after], albo null gdy lek jest wyłączony. */
    fun nextDose(after: LocalDateTime): LocalDateTime? {
        if (!enabled) return null
        val at = LocalTime.of(time / 60, time % 60)
        for (offset in 0L..7L) {
            val candidate = LocalDateTime.of(after.toLocalDate().plusDays(offset), at)
            if (candidate.dayOfWeek in days && candidate.isAfter(after)) return candidate
        }
        return null
    }
}

/** Leki i suplementy do wzięcia danego dnia, w kolejności godzin. */
fun medicationsFor(date: LocalDate, all: List<Medication>): List<Medication> =
    all.filter { it.takenOn(date) }.sortedBy { it.time }
