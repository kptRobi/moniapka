package pl.moniapka.planer.llm

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import pl.moniapka.engine.LanguageModel

/**
 * Gemini przez REST z kluczem użytkownika (BYOK). Klucz idzie w nagłówku, nie w adresie URL.
 * Uwaga prawna (docs/legal): darmowy klucz oznacza, że Google może używać danych do ulepszania produktów;
 * dlatego do modelu trafia wyłącznie tekst po zamianie wrażliwych nazw na znaczniki.
 */
class GeminiModel(
    private val apiKey: () -> String,
    private val baseUrl: String = "https://generativelanguage.googleapis.com",
    private val model: String = "gemini-flash-latest",
    private val timeoutMs: Int = 15_000,
) : LanguageModel {
    override fun complete(prompt: String): String {
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0))
        val conn = URL("$baseUrl/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", apiKey())
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            check(conn.responseCode in 200..299) { "Gemini: HTTP ${conn.responseCode}" }
            val reply = conn.inputStream.use { String(it.readBytes(), Charsets.UTF_8) }
            return JSONObject(reply).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        } finally {
            conn.disconnect()
        }
    }
}
