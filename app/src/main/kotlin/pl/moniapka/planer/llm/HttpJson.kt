package pl.moniapka.planer.llm

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** Wspólne wywołanie REST dla adapterów dostawców: POST z JSON-em, błąd przy kodzie spoza 2xx. */
internal fun postJson(url: String, headers: Map<String, String>, body: JSONObject, timeoutMs: Int): JSONObject =
    requestJson("POST", url, headers, body, timeoutMs)

internal fun getJson(url: String, headers: Map<String, String>, timeoutMs: Int): JSONObject =
    requestJson("GET", url, headers, null, timeoutMs)

private fun requestJson(method: String, url: String, headers: Map<String, String>, body: JSONObject?, timeoutMs: Int): JSONObject {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = method
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body != null) {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            val raw = try { conn.errorStream?.use { String(it.readBytes(), Charsets.UTF_8) } } catch (e: Exception) { null }
            throw LlmException(describeHttpError(code, raw, headers.values), code)
        }
        return JSONObject(conn.inputStream.use { String(it.readBytes(), Charsets.UTF_8) })
    } finally {
        conn.disconnect()
    }
}

/** Błąd dostawcy z opisem po polsku: kod HTTP i powód od dostawcy, bez klucza i bez treści wpisu użytkownika. */
class LlmException(message: String, val httpCode: Int? = null) : Exception(message)

internal fun describeHttpError(code: Int, rawBody: String?, secrets: Collection<String>): String {
    val err = try { rawBody?.let { JSONObject(it).optJSONObject("error") } } catch (e: Exception) { null }
    val status = err?.optString("status").orEmpty()
    var reason = err?.optString("message").orEmpty()
    secrets.filter { it.length >= 8 }.forEach { reason = reason.replace(it, "***") }
    reason = reason.replace(Regex("""AIza[0-9A-Za-z_\-]{10,}"""), "***").replace('\n', ' ').take(160)
    val hint = when (code) {
        400 -> "złe żądanie lub klucz nieprawidłowy"
        401, 403 -> "klucz odrzucony lub bez uprawnień do tego modelu"
        404 -> "nie ma takiego modelu (sprawdź nazwę modelu w ustawieniach AI)"
        429 -> "przekroczony limit zapytań lub darmowy limit dzienny"
        503 -> "model przeciążony, spróbuj za chwilę albo wybierz inny model w ustawieniach AI"
        in 500..599 -> "usługa dostawcy chwilowo niedostępna, spróbuj za chwilę"
        else -> "nieoczekiwana odpowiedź"
    }
    return "błąd $code" + (if (status.isNotEmpty()) " $status" else "") + ": $hint" + (if (reason.isNotEmpty()) " (\"$reason\")" else "")
}
