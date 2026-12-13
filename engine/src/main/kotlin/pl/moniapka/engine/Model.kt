package pl.moniapka.engine

import java.time.LocalDate

/** Kategorie z wymagań (F6). */
enum class Category {
    ZAWODOWE, PRYWATNE, WIZYTY_ZDROWOTNE, SUPLEMENTY, LEKI, SPORT, HOBBY, ROZWOJ, PRZYJEMNOSCI
}

/** Czas w minutach od północy, np. 7:30 = 450. */
typealias Minute = Int

fun hm(hour: Int, minute: Int = 0): Minute = hour * 60 + minute

fun formatMinute(m: Minute): String = "%02d:%02d".format(m / 60, m % 60)

/** Sztywne wydarzenie (praca, wizyta, stałe zajęcia, import z kalendarza). */
data class FixedEvent(
    val id: String,
    val title: String,
    val category: Category,
    val date: LocalDate,
    val start: Minute,
    val end: Minute,
) {
    init {
        require(start in 0 until end && end <= 24 * 60) { "Nieprawidłowy przedział $start–$end" }
    }
}

/**
 * Cel tygodniowy (F2, F3): [sessionsPerWeek] sesji po [targetMinutes] minut.
 * Gdy wolne okno jest krótsze, sesja się skraca, ale nie poniżej [minMinutes].
 */
data class Goal(
    val id: String,
    val title: String,
    val category: Category,
    val sessionsPerWeek: Int,
    val targetMinutes: Int,
    val minMinutes: Int = targetMinutes,
) {
    init {
        require(sessionsPerWeek in 1..7) { "Sesji w tygodniu: 1–7" }
        require(minMinutes in 1..targetMinutes) { "Minimum musi mieścić się w 1..cel" }
    }
}

/** Rodzaj obowiązku cyklicznego (F4). */
sealed interface ChoreSchedule {
    /** Codziennie (np. 20 min sprzątania). */
    data object Daily : ChoreSchedule

    /** Co najwyżej co [maxGapDays] dni, np. zakupy co 2–4 dni. */
    data class EveryNDays(val minGapDays: Int, val maxGapDays: Int) : ChoreSchedule {
        init {
            require(minGapDays in 1..maxGapDays) { "Odstęp: 1 ≤ min ≤ max" }
        }
    }

    /** Dni wskazane przez użytkownika w kreatorze (np. gotowanie w niedzielę i środę). */
    data class OnDates(val dates: Set<LocalDate>) : ChoreSchedule
}

data class Chore(
    val id: String,
    val title: String,
    val category: Category,
    val minutes: Int,
    val schedule: ChoreSchedule,
) {
    init {
        require(minutes > 0) { "Czas obowiązku musi być dodatni" }
    }
}

/** Ustawienia dnia: okno, w którym wolno planować, i odstęp po wydarzeniach. */
data class DaySettings(
    val dayStart: Minute = hm(7),
    val dayEnd: Minute = hm(22),
    val bufferMinutes: Int = 10,
) {
    init {
        require(dayStart < dayEnd) { "Początek dnia przed końcem" }
        require(bufferMinutes >= 0) { "Odstęp nie może być ujemny" }
    }
}

enum class ItemKind { FIXED, CHORE, GOAL }

/** Element gotowego planu. */
data class PlanItem(
    val sourceId: String,
    val title: String,
    val category: Category,
    val kind: ItemKind,
    val date: LocalDate,
    val start: Minute,
    val end: Minute,
) {
    val minutes: Int get() = end - start
}

/** Czego nie udało się umieścić (np. brak miejsca). */
data class Unplaced(val sourceId: String, val title: String, val date: LocalDate?, val reason: String)

data class Plan(
    val weekStart: LocalDate,
    val items: List<PlanItem>,
    val unplaced: List<Unplaced>,
) {
    fun forDay(date: LocalDate): List<PlanItem> =
        items.filter { it.date == date }.sortedBy { it.start }
}
