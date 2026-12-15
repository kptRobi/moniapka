package pl.moniapka.engine

import java.time.LocalDate

/** Lokalny odczyt tekstu ze zrzutu ekranu (OCR na telefonie). Obraz nie opuszcza urządzenia. */
fun interface TextRecognizer {
    fun recognize(image: ByteArray): String
}

/** Model rozumiejący obraz (chmura). Tej ścieżki używamy tylko po osobnej zgodzie i z zaczernionymi fragmentami. */
fun interface ImageLanguageModel {
    fun complete(prompt: String, image: ByteArray, mime: String): String
}

/**
 * Zamienia wieloliniowy tekst (np. z OCR grafiku) na zmiany: każda linia osobno przez [inner].
 * Linie, których nie da się zrozumieć, nie giną po cichu: wracają w komunikacie, a reszta przechodzi.
 */
class LineTranslator(private val inner: TextTranslator, private val maxLines: Int = 30) : TextTranslator {
    override fun translate(text: String, today: LocalDate, redactor: Redactor, newId: () -> String): TranslationResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(maxLines)
        if (lines.isEmpty()) return TranslationResult(emptyList(), "Nie znalazłem tekstu na zrzucie.")
        val changes = mutableListOf<Change>()
        val failed = mutableListOf<String>()
        lines.forEach { line ->
            val r = inner.translate(line, today, redactor, newId)
            if (r.changes.isEmpty()) failed += line else changes += r.changes
        }
        val problem = when {
            failed.isEmpty() -> null
            changes.isEmpty() -> "Nie zrozumiałem żadnej linii. Popraw tekst albo dodaj wydarzenia ręcznie."
            else -> "Nie zrozumiałem ${failed.size} z ${lines.size} linii: " + failed.take(3).joinToString("; ") { "„$it”" } +
                if (failed.size > 3) "…" else ""
        }
        return TranslationResult(changes, problem)
    }
}

/**
 * Zrzut ekranu wysyłany jako obraz do modelu w chmurze. Obrazu nie da się zanonimizować znacznikami,
 * dlatego wywołujący (UI) wymaga zgody i pozwala wcześniej zaczernić fragmenty (ADR-0011).
 * Odpowiedź przechodzi tę samą walidację co przy tekście; przy błędzie nie ma zapasu, bo tekstu nie mamy.
 */
class ImageTranslator(private val model: ImageLanguageModel, private val maxEvents: Int = 10) {
    fun translate(image: ByteArray, mime: String, today: LocalDate, redactor: Redactor, newId: () -> String): TranslationResult =
        try {
            val prompt = LlmProtocol.prompt("(zrzut ekranu z grafikiem lub zaproszeniami w załączniku; wypisz z niego wydarzenia)", today)
            when (val r = LlmProtocol.parse(model.complete(prompt, image, mime), redactor, today, newId, maxEvents)) {
                is LlmProtocol.Parsed.Ok -> TranslationResult(r.changes)
                is LlmProtocol.Parsed.Bad -> TranslationResult(emptyList(), "Model: ${r.why}. Spróbuj trybu offline albo dodaj ręcznie.")
            }
        } catch (e: Exception) {
            TranslationResult(emptyList(), "Model niedostępny. Spróbuj trybu offline albo dodaj ręcznie.")
        }
}
