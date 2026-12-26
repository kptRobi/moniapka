package pl.moniapka.planer.llm

/**
 * Lista modeli dostępnych dla klucza, pobrana od dostawcy (żeby nie trzeba było zgadywać nazwy).
 * Wysyłamy tylko klucz w nagłówku, żadnej treści użytkownika.
 */
object ModelCatalog {
    fun list(provider: LlmProvider, apiKey: String, baseUrl: String? = null, timeoutMs: Int = 15_000): List<String> = when (provider) {
        LlmProvider.GEMINI -> {
            val r = getJson("${baseUrl ?: "https://generativelanguage.googleapis.com"}/v1beta/models?pageSize=200", mapOf("x-goog-api-key" to apiKey), timeoutMs)
            val arr = r.optJSONArray("models")
            (0 until (arr?.length() ?: 0)).map { arr!!.getJSONObject(it) }
                .filter { m -> m.optJSONArray("supportedGenerationMethods")?.let { a -> (0 until a.length()).any { a.getString(it) == "generateContent" } } ?: true }
                .map { it.getString("name").removePrefix("models/") }
        }
        LlmProvider.ANTHROPIC -> idsOf(getJson("${baseUrl ?: "https://api.anthropic.com"}/v1/models?limit=100", mapOf("x-api-key" to apiKey, "anthropic-version" to "2023-06-01"), timeoutMs))
        LlmProvider.OPENAI -> idsOf(getJson("${baseUrl ?: "https://api.openai.com"}/v1/models", mapOf("Authorization" to "Bearer $apiKey"), timeoutMs))
            .filter { it.startsWith("gpt") || it.startsWith("o") || it.startsWith("chatgpt") }
    }.sorted()

    private fun idsOf(r: org.json.JSONObject): List<String> {
        val arr = r.optJSONArray("data")
        return (0 until (arr?.length() ?: 0)).map { arr!!.getJSONObject(it).getString("id") }
    }
}
