package pl.moniapka.engine

/** Naruszenie reguł planu. */
data class Violation(val message: String, val item: PlanItem)

/**
 * Sprawdza dowolny plan (z solvera, z LLM albo ręczny): nakładanie się, wyjście poza okno dnia,
 * zmiana sztywnych wydarzeń i za krótkie sesje celów.
 */
object PlanValidator {
    fun validate(plan: Plan, fixed: List<FixedEvent>, goals: List<Goal>, settings: DaySettings = DaySettings()): List<Violation> {
        val out = mutableListOf<Violation>()
        val movable = plan.items.filter { it.kind != ItemKind.FIXED }

        for (it in movable) {
            if (it.start < settings.dayStart || it.end > settings.dayEnd) out += Violation("Poza oknem dnia", it)
        }
        for (a in plan.items.indices) for (b in a + 1 until plan.items.size) {
            val x = plan.items[a]
            val y = plan.items[b]
            if (x.date == y.date && x.start < y.end && y.start < x.end) {
                out += Violation("Nakłada się z „${x.title}”", y)
            }
        }
        for (f in fixed.filter { it.date in plan.weekStart..plan.weekStart.plusDays(6) }) {
            val ok = plan.items.any {
                it.kind == ItemKind.FIXED && it.sourceId == f.id && it.date == f.date && it.start == f.start && it.end == f.end
            }
            if (!ok) out += Violation("Sztywne wydarzenie przesunięte lub usunięte", PlanItem(f.id, f.title, f.category, ItemKind.FIXED, f.date, f.start, f.end))
        }
        for (g in goals) {
            for (it in movable.filter { m -> m.kind == ItemKind.GOAL && m.sourceId == g.id }) {
                if (it.minutes < g.minMinutes) out += Violation("Sesja krótsza niż minimum ${g.minMinutes} min", it)
            }
        }
        return out
    }
}
