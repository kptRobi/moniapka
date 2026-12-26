package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate

/** Model językowy jako czarna skrzynka: dostaje tekst, zwraca tekst (oczekiwany JSON). Może rzucić wyjątek. */
fun interface LanguageModel {
    fun complete(prompt: String): String
}

/**
 * Tłumacz z modelem językowym (ADR-0003: „LLM tłumaczy, solver układa”). Model widzi tylko tekst
 * po zamianie wrażliwych nazw na znaczniki (ADR-0006), a jego odpowiedź jest sprawdzana jak dane
 * z zewnątrz: zły JSON, nieznany znacznik, zła godzina albo za dużo wydarzeń oznaczają odrzucenie
 * i powrót do tłumacza zapasowego (reguły). Model nigdy nie dostaje ani nie zwraca leków.
 */
class LlmTranslator(
    private val model: LanguageModel,
    private val fallback: TextTranslator,
    private val maxEvents: Int = 10,
) : TextTranslator {

    override fun translate(text: String, today: LocalDate, redactor: Redactor, newId: () -> String): TranslationResult {
        val failure = try {
            val raw = model.complete(LlmProtocol.prompt(redactor.redact(text), today))
            when (val r = LlmProtocol.parse(raw, redactor, today, newId, maxEvents)) {
                is LlmProtocol.Parsed.Ok -> return TranslationResult(r.changes)
                is LlmProtocol.Parsed.Bad -> r.why
            }
        } catch (e: Exception) {
            // Komunikat wyjątku opisuje błąd dostawcy (kod i powód), nigdy klucz ani wpisany tekst.
            val why = if (e is java.io.IOException) "brak połączenia lub przekroczony czas" else e.message?.take(240)
            if (why.isNullOrBlank()) "model niedostępny" else "model niedostępny, $why"
        }
        val r = fallback.translate(text, today, redactor, newId)
        return if (r.changes.isNotEmpty()) r.copy(problem = "Model: $failure. Użyto prostych reguł.")
        else TranslationResult(emptyList(), "Model: $failure." + (r.problem?.let { " Reguły: $it" } ?: ""))
    }
}

/** Wspólny protokół z modelem (tekst i obraz): prompt i ścisłe sprawdzanie odpowiedzi jak danych z zewnątrz. */
object LlmProtocol {
    sealed interface Parsed {
        data class Ok(val changes: List<Change>) : Parsed
        data class Bad(val why: String) : Parsed
    }

    fun parse(raw: String, redactor: Redactor, today: LocalDate, newId: () -> String, maxEvents: Int = 10): Parsed {
        val unknown = redactor.unknownTokens(raw)
        if (unknown.isNotEmpty()) return Parsed.Bad("nieznane znaczniki")
        val root = try { MiniJson.parse(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")) }
        catch (e: IllegalArgumentException) { return Parsed.Bad("zły format odpowiedzi") }
        val obj = root as? Map<*, *> ?: return Parsed.Bad("brak listy wydarzeń")
        val list = (obj["events"] as? List<*>) ?: emptyList<Any?>()
        val meds = (obj["medications"] as? List<*>) ?: emptyList<Any?>()
        if (obj["events"] == null && obj["medications"] == null) return Parsed.Bad("brak listy wydarzeń")
        if (list.size + meds.size !in 1..maxEvents) return Parsed.Bad("zła liczba wydarzeń")
        val out = mutableListOf<Change>()
        for (item in meds) {
            val m = item as? Map<*, *> ?: return Parsed.Bad("zły wpis leku")
            val name = redactor.reveal((m["name"] as? String)?.trim().orEmpty())
            if (name.isBlank() || name.length > 80) return Parsed.Bad("zła nazwa leku")
            val time = minutes(m["time"]) ?: return Parsed.Bad("zła godzina leku")
            val daysRaw = m["days"]
            val days: Set<DayOfWeek> = when {
                daysRaw == null || daysRaw == "daily" -> DayOfWeek.entries.toSet()
                daysRaw is List<*> -> daysRaw.map { d ->
                    DayOfWeek.entries.firstOrNull { it.name == (d as? String)?.uppercase() } ?: return Parsed.Bad("zły dzień leku")
                }.toSet()
                else -> return Parsed.Bad("zły dzień leku")
            }
            if (days.isEmpty()) return Parsed.Bad("zły dzień leku")
            val cat = if (m["supplement"] == true) Category.SUPLEMENTY else Category.LEKI
            out += Change.AddMedication(newId(), Medication(newId(), name, cat, time, days))
        }
        for (item in list) {
            val m = item as? Map<*, *> ?: return Parsed.Bad("zły wpis")
            val title = redactor.reveal((m["title"] as? String)?.trim().orEmpty())
            if (title.isBlank() || title.length > 80) return Parsed.Bad("zła nazwa")
            val start = minutes(m["start"]) ?: return Parsed.Bad("zła godzina")
            val end = minutes(m["end"]) ?: (start + 60)
            if (start !in 0 until 24 * 60 || end <= start || end > 24 * 60) return Parsed.Bad("zła godzina")
            val category = if (Regex("lekarz|wizyt|dentyst|kontrol|badani").containsMatchIn(title.lowercase())) Category.WIZYTY_ZDROWOTNE else Category.PRYWATNE
            val weekly = m["weekly"] == true
            val dateText = m["date"] as? String
            val dayText = (m["weekday"] as? String)?.uppercase()
            val day = dayText?.let { d -> DayOfWeek.entries.firstOrNull { it.name == d } }
            if (weekly) {
                val dow = day ?: dateText?.let(::date)?.dayOfWeek ?: return Parsed.Bad("brak dnia tygodnia")
                out += Change.AddWeekly(newId(), WeeklyEvent(newId(), title, category, dow, start, end))
            } else {
                val d = dateText?.let(::date) ?: return Parsed.Bad("zła data")
                if (d.isBefore(today.minusDays(1)) || d.isAfter(today.plusDays(366))) return Parsed.Bad("data poza zakresem")
                out += Change.AddEvent(newId(), FixedEvent(newId(), title, category, d, start, end))
            }
        }
        return Parsed.Ok(out)
    }

    private fun date(s: String): LocalDate? = try { LocalDate.parse(s) } catch (e: Exception) { null }

    private fun minutes(v: Any?): Int? {
        val m = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire((v as? String)?.trim() ?: return null) ?: return null
        val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) hm(h, min) else null
    }

    fun prompt(redacted: String, today: LocalDate) = """
        Zamień polskie polecenie użytkownika na wydarzenia do kalendarza. Dziś jest $today (${today.dayOfWeek}).
        Odpowiedz WYŁĄCZNIE JSON-em w formacie:
        {"events":[{"title":"...","date":"RRRR-MM-DD","start":"HH:MM","end":"HH:MM","weekly":false}]}
        Dla zajęcia cyklicznego ustaw "weekly":true i podaj "weekday" (MONDAY..SUNDAY) zamiast "date".
        Leki i suplementy dodawaj tylko, gdy użytkownik wprost je podał (nazwa i godzina), do osobnej listy:
        {"medications":[{"name":"...","time":"HH:MM","days":["MONDAY"],"supplement":false}]} ("days" pominięte = codziennie).
        Nigdy nie wymyślaj leków ani godzin ich przyjmowania. Znaczniki typu LEK_1, WIZYTA_2 zostaw bez zmian.
        Jeśli brakuje godziny, zwróć {"events":[]}.
        Polecenie: $redacted
    """.trimIndent()
}

/** Buduje mapę znaczników z tego, co aplikacja już wie: leki i wizyty zdrowotne nie opuszczają telefonu jawnie. */
fun redactorFor(medications: List<Medication>, events: List<FixedEvent>, weekly: List<WeeklyEvent>): Redactor =
    Redactor().also { r ->
        medications.forEach { r.register(TokenKind.LEK, it.name) }
        events.filter { it.category == Category.WIZYTY_ZDROWOTNE }.forEach { r.register(TokenKind.WIZYTA, it.title) }
        weekly.filter { it.category == Category.WIZYTY_ZDROWOTNE }.forEach { r.register(TokenKind.WIZYTA, it.title) }
    }
