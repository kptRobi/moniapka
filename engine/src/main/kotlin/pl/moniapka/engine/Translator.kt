package pl.moniapka.engine

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Tłumaczy tekst użytkownika na listę zmian do zatwierdzenia. To jedyny punkt, w którym wejdzie
 * LLM (Gemini Nano, Gemini z własnym kluczem); każda implementacja zwraca zwykłe [Change],
 * a plan i tak układa solver. Domyślna implementacja ([RuleTranslator]) działa bez sieci.
 */
interface TextTranslator {
    fun translate(text: String, today: LocalDate, redactor: Redactor = Redactor(), newId: () -> String): TranslationResult
}

data class TranslationResult(val changes: List<Change>, val problem: String? = null)

/**
 * Proste reguły po polsku: „jutro o 15 wizyta u dentysty”, „w piątki 18:00-19:00 taniec”,
 * „środa 9:30 do 10:30 kontrola”. Nie zgaduje: bez godziny nie tworzy wydarzenia.
 */
class RuleTranslator : TextTranslator {
    private val days = mapOf(
        "poniedziałek" to DayOfWeek.MONDAY, "poniedziałki" to DayOfWeek.MONDAY, "poniedziałku" to DayOfWeek.MONDAY,
        "wtorek" to DayOfWeek.TUESDAY, "wtorki" to DayOfWeek.TUESDAY,
        "środa" to DayOfWeek.WEDNESDAY, "środę" to DayOfWeek.WEDNESDAY, "środy" to DayOfWeek.WEDNESDAY,
        "czwartek" to DayOfWeek.THURSDAY, "czwartki" to DayOfWeek.THURSDAY,
        "piątek" to DayOfWeek.FRIDAY, "piątki" to DayOfWeek.FRIDAY,
        "sobota" to DayOfWeek.SATURDAY, "sobotę" to DayOfWeek.SATURDAY, "soboty" to DayOfWeek.SATURDAY,
        "niedziela" to DayOfWeek.SUNDAY, "niedzielę" to DayOfWeek.SUNDAY, "niedziele" to DayOfWeek.SUNDAY,
    )
    private val plural = setOf("poniedziałki", "wtorki", "środy", "czwartki", "piątki", "soboty", "niedziele")
    private val time = Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\b""")

    override fun translate(text: String, today: LocalDate, redactor: Redactor, newId: () -> String): TranslationResult {
        val words = text.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return TranslationResult(emptyList(), "Wpisz, co dodać do planu.")
        var date: LocalDate? = null
        var weekday: DayOfWeek? = null
        var weekly = false
        val rest = mutableListOf<String>()
        var i = 0
        while (i < words.size) {
            val w = words[i]
            when {
                w == "dziś" || w == "dzisiaj" -> date = today
                w == "jutro" -> date = today.plusDays(1)
                w == "pojutrze" -> date = today.plusDays(2)
                w == "co" && words.getOrNull(i + 1) == "tydzień" -> { weekly = true; i++ }
                w in days -> {
                    weekday = days.getValue(w)
                    if (w in plural) weekly = true
                    if (words.getOrNull(i - 1) == "w" && rest.lastOrNull() == "w") rest.removeLast()
                }
                else -> rest += words[i]
            }
            i++
        }
        val joined = rest.joinToString(" ")
        val times = time.findAll(joined).toList()
        if (times.isEmpty()) return TranslationResult(emptyList(), "Nie widzę godziny. Dodaj np. „o 15” albo „15:30-16:30”.")
        fun at(m: MatchResult) = hm(m.groupValues[1].toInt(), m.groupValues[2].ifEmpty { "0" }.toInt())
        val start = at(times[0])
        val end = if (times.size > 1) at(times[1]) else start + 60
        if (start !in 0 until 24 * 60 || end <= start || end > 24 * 60) {
            return TranslationResult(emptyList(), "Godziny wyglądają nieprawidłowo.")
        }
        var title = joined
        times.reversed().forEach { title = title.removeRange(it.range) }
        title = title.split(" ").filter { it !in setOf("o", "od", "do", "godz.", "godzinie", "-", "–") }
            .joinToString(" ").trim(' ', '-', '–').trim()
        if (title.isBlank()) return TranslationResult(emptyList(), "Brakuje nazwy wydarzenia.")
        title = title.replaceFirstChar { it.uppercase() }
        val category = if (Regex("lekarz|wizyt|dentyst|kontrol|badani").containsMatchIn(title.lowercase())) Category.WIZYTY_ZDROWOTNE else Category.PRYWATNE
        val change: Change = if (weekly) {
            val day = weekday ?: date?.dayOfWeek
                ?: return TranslationResult(emptyList(), "Podaj dzień tygodnia dla zajęcia cyklicznego.")
            Change.AddWeekly(newId(), WeeklyEvent(newId(), title, category, day, start, end))
        } else {
            val d = date ?: weekday?.let { today.plusDays(((it.value - today.dayOfWeek.value + 7) % 7).toLong()) } ?: today
            Change.AddEvent(newId(), FixedEvent(newId(), title, category, d, start, end))
        }
        return TranslationResult(listOf(change))
    }
}
