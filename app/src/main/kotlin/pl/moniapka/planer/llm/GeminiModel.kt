package pl.moniapka.planer.llm

import org.json.JSONArray
import org.json.JSONObject
import pl.moniapka.engine.LanguageModel

/**
 * Gemini przez REST z kluczem użytkownika (BYOK). Klucz idzie w nagłówku, nie w adresie URL.
 * Uwaga prawna (docs/legal): darmowy klucz oznacza, że Google może używać danych do ulepszania produktów.
 */
class GeminiModel(
    private val apiKey: () -> String,
    private val baseUrl: String = "https://generativelanguage.googleapis.com",
    private val model: String = LlmProvider.GEMINI.defaultModel,
    private val timeoutMs: Int = 15_000,
) : LanguageModel {
    override fun complete(prompt: String): String {
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0))
        val reply = postJson("$baseUrl/v1beta/models/$model:generateContent", mapOf("x-goog-api-key" to apiKey()), body, timeoutMs)
        return reply.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
    }
}

/** Claude (Anthropic Messages API) z kluczem użytkownika. */
class AnthropicModel(
    private val apiKey: () -> String,
    private val baseUrl: String = "https://api.anthropic.com",
    private val model: String = LlmProvider.ANTHROPIC.defaultModel,
    private val timeoutMs: Int = 15_000,
) : LanguageModel {
    override fun complete(prompt: String): String {
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 1024)
            .put("temperature", 0)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        val reply = postJson(
            "$baseUrl/v1/messages",
            mapOf("x-api-key" to apiKey(), "anthropic-version" to "2023-06-01"), body, timeoutMs,
        )
        return reply.getJSONArray("content").getJSONObject(0).getString("text")
    }
}

/** OpenAI (Chat Completions) z kluczem użytkownika; ten sam format ma wielu innych dostawców, więc adres bazowy jest zmienny. */
class OpenAiModel(
    private val apiKey: () -> String,
    private val baseUrl: String = "https://api.openai.com",
    private val model: String = LlmProvider.OPENAI.defaultModel,
    private val timeoutMs: Int = 15_000,
) : LanguageModel {
    override fun complete(prompt: String): String {
        val body = JSONObject()
            .put("model", model)
            .put("temperature", 0)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        val reply = postJson("$baseUrl/v1/chat/completions", mapOf("Authorization" to "Bearer ${apiKey()}"), body, timeoutMs)
        return reply.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }
}
