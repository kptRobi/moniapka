package pl.moniapka.engine

import java.time.LocalDate

/** Wolne okno [start, end) w minutach. */
data class Window(val start: Minute, val end: Minute) {
    val length: Int get() = end - start
}

/**
 * Silnik planowania: czyste funkcje, bez Androida i bez sieci (ADR-0003, solver klasyczny).
 * Ten sam silnik waliduje plany z warstwy LLM (patrz [PlanValidator]).
 */
object Planner {

    /** Wolne okna dnia po odjęciu zajętych przedziałów wraz z odstępem. */
    fun freeWindows(settings: DaySettings, busy: List<Window>): List<Window> {
        val padded = busy
            .map { Window(maxOf(settings.dayStart, it.start - settings.bufferMinutes), minOf(settings.dayEnd, it.end + settings.bufferMinutes)) }
            .filter { it.start < it.end }
            .sortedBy { it.start }
        val result = mutableListOf<Window>()
        var cursor = settings.dayStart
        for (b in padded) {
            if (b.start > cursor) result += Window(cursor, b.start)
            cursor = maxOf(cursor, b.end)
        }
        if (cursor < settings.dayEnd) result += Window(cursor, settings.dayEnd)
        return result
    }

    fun plan(
        weekStart: LocalDate,
        fixed: List<FixedEvent>,
        goals: List<Goal>,
        chores: List<Chore>,
        settings: DaySettings = DaySettings(),
    ): Plan {
        val days = (0 until 7).map { weekStart.plusDays(it.toLong()) }
        val items = mutableListOf<PlanItem>()
        val unplaced = mutableListOf<Unplaced>()

        for (e in fixed.filter { it.date in days }) {
            items += PlanItem(e.id, e.title, e.category, ItemKind.FIXED, e.date, e.start, e.end)
        }
        val busy = days.associateWith { d ->
            items.filter { it.date == d }.map { Window(it.start, it.end) }.toMutableList()
        }

        fun free(d: LocalDate) = freeWindows(settings, busy.getValue(d))

        fun place(item: PlanItem) {
            items += item
            busy.getValue(item.date) += Window(item.start, item.end)
        }

        // 1. Obowiązki: najpierw te z wyznaczonymi dniami.
        for (chore in chores) {
            for (d in choreDays(chore, days)) {
                val w = free(d).firstOrNull { it.length >= chore.minutes }
                if (w == null) {
                    unplaced += Unplaced(chore.id, chore.title, d, "Brak wolnego okna ${chore.minutes} min")
                } else {
                    place(PlanItem(chore.id, chore.title, chore.category, ItemKind.CHORE, d, w.start, w.start + chore.minutes))
                }
            }
        }

        // 2. Cele: sesje rozkładane na najluźniejsze dni, najpierw cele z większą liczbą sesji.
        for (goal in goals.sortedByDescending { it.sessionsPerWeek }) {
            val used = mutableSetOf<LocalDate>()
            repeat(goal.sessionsPerWeek) {
                val candidate = days
                    .filter { it !in used }
                    .mapNotNull { d ->
                        val w = free(d).filter { it.length >= goal.minMinutes }.maxByOrNull { it.length }
                        if (w == null) null else Triple(d, w, goalSpread(d, used))
                    }
                    // Preferuj dni oddalone od już użytych, potem dłuższe okno, potem wcześniejszy dzień.
                    .sortedWith(compareByDescending<Triple<LocalDate, Window, Int>> { it.third }
                        .thenByDescending { it.second.length }
                        .thenBy { it.first })
                    .firstOrNull()
                if (candidate == null) {
                    unplaced += Unplaced(goal.id, goal.title, null, "Brak miejsca na sesję (min ${goal.minMinutes} min)")
                } else {
                    val (d, w, _) = candidate
                    val len = minOf(goal.targetMinutes, w.length)
                    used += d
                    place(PlanItem(goal.id, goal.title, goal.category, ItemKind.GOAL, d, w.start, w.start + len))
                }
            }
        }

        return Plan(weekStart, items.sortedWith(compareBy({ it.date }, { it.start })), unplaced)
    }

    /** Odległość (w dniach) od najbliższego już użytego dnia; duża, gdy nic nie użyto. */
    private fun goalSpread(d: LocalDate, used: Set<LocalDate>): Int =
        if (used.isEmpty()) 99 else used.minOf { kotlin.math.abs(java.time.temporal.ChronoUnit.DAYS.between(it, d)).toInt() }

    /** Dni, w których obowiązek ma się odbyć w danym tygodniu. */
    fun choreDays(chore: Chore, week: List<LocalDate>): List<LocalDate> = when (val s = chore.schedule) {
        ChoreSchedule.Daily -> week
        is ChoreSchedule.OnDates -> week.filter { it in s.dates }
        // Zakupy co 2–4 dni: bierzemy środkowy odstęp (np. 3), pierwszy raz po (odstęp − 1) dniach.
        is ChoreSchedule.EveryNDays -> {
            val gap = (s.minGapDays + s.maxGapDays) / 2
            week.filterIndexed { i, _ -> i % gap == gap - 1 }
        }
    }
}
