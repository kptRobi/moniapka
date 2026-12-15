package pl.moniapka.planer.llm

import org.json.JSONObject
import pl.moniapka.engine.ImageLanguageModel
import pl.moniapka.engine.LanguageModel

/**
 * Dostawcy modeli, którzy mają adapter. Dodanie nowego to: wpis tutaj, klasa implementująca
 * [LanguageModel] i gałąź w [LlmConfig.create]. Reszta (tłumacz, walidacja, znaczniki, zatwierdzanie) się nie zmienia.
 * Domyślne nazwy modeli można zmienić w ustawieniach, bo dostawcy je wymieniają.
 */
enum class LlmProvider(val label: String, val defaultModel: String) {
    GEMINI("Gemini", "gemini-flash-latest"),
    ANTHROPIC("Claude", "claude-haiku-5-5"),
    OPENAI("OpenAI", "gpt-4o-mini"),
}

/** Wybór użytkownika: dostawca, jego model i własny klucz. Zapisywany w całości w zaszyfrowanym magazynie. */
data class LlmConfig(val provider: LlmProvider, val apiKey: String, val model: String = provider.defaultModel) {
    fun encode(): String = JSONObject().put("provider", provider.name).put("key", apiKey).put("model", model).toString()

    /** Wszystkie adaptery umieją tekst i obraz; zwracamy ten sam obiekt jako oba interfejsy. */
    fun createVision(): VisionModel = when (provider) {
        LlmProvider.GEMINI -> GeminiModel({ apiKey }, model = model)
        LlmProvider.ANTHROPIC -> AnthropicModel({ apiKey }, model = model)
        LlmProvider.OPENAI -> OpenAiModel({ apiKey }, model = model)
    }

    fun create(): LanguageModel = createVision()

    companion object {
        /** Zwraca null dla pustego lub uszkodzonego wpisu; tekst bez JSON-a traktujemy jak sam klucz Gemini. */
        fun decode(stored: String?): LlmConfig? {
            if (stored.isNullOrBlank()) return null
            return try {
                val o = JSONObject(stored)
                val provider = LlmProvider.valueOf(o.getString("provider"))
                val key = o.getString("key").takeIf { it.isNotBlank() } ?: return null
                LlmConfig(provider, key, o.optString("model").ifBlank { provider.defaultModel })
            } catch (e: Exception) {
                if (stored.trim().startsWith("{")) null else LlmConfig(LlmProvider.GEMINI, stored.trim())
            }
        }
    }
}

/** Adapter dostawcy rozumiejący tekst i obraz. */
interface VisionModel : LanguageModel, ImageLanguageModel
