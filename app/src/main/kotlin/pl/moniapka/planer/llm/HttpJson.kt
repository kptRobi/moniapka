package pl.moniapka.planer.llm

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** Wspólne wywołanie REST dla adapterów dostawców: POST z JSON-em, błąd przy kodzie spoza 2xx. */
internal fun postJson(url: String, headers: Map<String, String>, body: JSONObject, timeoutMs: Int): JSONObject {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = "POST"
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
        return JSONObject(conn.inputStream.use { String(it.readBytes(), Charsets.UTF_8) })
    } finally {
        conn.disconnect()
    }
}
