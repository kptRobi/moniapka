package pl.moniapka.engine

/** Rodzaj wrażliwej rzeczy; określa przedrostek znacznika, np. LEK_1. */
enum class TokenKind(val prefix: String) {
    LEK("LEK"), WIZYTA("WIZYTA"), OSOBA("OSOBA"), MIEJSCE("MIEJSCE")
}

/**
 * Mapa znacznik ↔ prawdziwa treść (ADR-0006). Żyje tylko lokalnie, w zaszyfrowanym magazynie.
 * Do modelu językowego trafia wyłącznie tekst po [redact]; odpowiedź przechodzi przez [unknownTokens]
 * i dopiero [reveal] przywraca treść tuż przed wyświetleniem.
 */
class Redactor(entries: Map<String, String> = emptyMap()) {
    private val tokenToText = LinkedHashMap<String, String>(entries)

    val entries: Map<String, String> get() = tokenToText.toMap()

    private fun tokenFor(text: String): String? =
        tokenToText.entries.firstOrNull { it.value.equals(text, ignoreCase = true) }?.key

    /** Zwraca istniejący znacznik tej treści albo tworzy nowy (LEK_1, LEK_2, ...). */
    fun register(kind: TokenKind, text: String): String {
        val clean = text.trim()
        require(clean.isNotEmpty()) { "Pusta nazwa" }
        tokenFor(clean)?.let { return it }
        val next = (tokenToText.keys.mapNotNull { k ->
            k.removePrefix("${kind.prefix}_").takeIf { k.startsWith("${kind.prefix}_") }?.toIntOrNull()
        }.maxOrNull() ?: 0) + 1
        return "${kind.prefix}_$next".also { tokenToText[it] = clean }
    }

    /** Podmienia znane treści na znaczniki; dłuższe nazwy mają pierwszeństwo przed krótszymi. */
    fun redact(text: String): String =
        tokenToText.entries.sortedByDescending { it.value.length }.fold(text) { acc, (token, value) ->
            Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(value) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
                .replace(acc, token)
        }

    /** Podmienia znaczniki na treść; nieznane znaczniki zostają bez zmian. */
    fun reveal(text: String): String =
        TOKEN.replace(text) { m -> tokenToText[m.value] ?: m.value }

    /** Znaczniki z tekstu, których nie ma w mapie: odpowiedź z takimi odrzucamy. */
    fun unknownTokens(text: String): Set<String> =
        TOKEN.findAll(text).map { it.value }.filter { it !in tokenToText }.toSet()

    companion object {
        private val TOKEN = Regex("\\b(?:LEK|WIZYTA|OSOBA|MIEJSCE)_\\d+\\b")
    }
}
