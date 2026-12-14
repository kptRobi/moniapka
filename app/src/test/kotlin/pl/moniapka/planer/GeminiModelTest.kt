package pl.moniapka.planer

import java.net.ServerSocket
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import pl.moniapka.engine.Change
import pl.moniapka.engine.LlmTranslator
import pl.moniapka.engine.Redactor
import pl.moniapka.engine.RuleTranslator
import pl.moniapka.planer.llm.GeminiModel

/** Prawdziwe zapytanie HTTP do lokalnego serwera udającego Gemini (bez sieci zewnętrznej). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GeminiModelTest {
    private lateinit var server: ServerSocket
    @Volatile private var status = 200
    @Volatile private var reply = ""
    @Volatile private var seenKey: String? = null
    @Volatile private var seenPath: String? = null
    @Volatile private var seenBody = ""

    /** Najprostszy serwer HTTP na gnieździe (com.sun.net.httpserver nie jest dostępny w klasach Androida). */
    @Before fun start() {
        server = ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1"))
        Thread {
            while (!server.isClosed) {
                val sock = try { server.accept() } catch (e: Exception) { return@Thread }
                sock.use {
                    val input = it.getInputStream().buffered()
                    fun line(): String {
                        val sb = StringBuilder()
                        while (true) { val c = input.read(); if (c < 0 || c == '\n'.code) break; if (c != '\r'.code) sb.append(c.toChar()) }
                        return sb.toString()
                    }
                    seenPath = line().split(" ").getOrNull(1)
                    var length = 0
                    while (true) {
                        val h = line(); if (h.isEmpty()) break
                        val (k, v) = h.split(":", limit = 2).let { p -> p[0].trim().lowercase() to p.getOrElse(1) { "" }.trim() }
                        if (k == "x-goog-api-key") seenKey = v
                        if (k == "content-length") length = v.toInt()
                    }
                    seenBody = String(ByteArray(length).also { buf -> var n = 0; while (n < length) n += input.read(buf, n, length - n) })
                    val out = reply.toByteArray()
                    it.getOutputStream().apply {
                        write("HTTP/1.1 $status X\r\nContent-Type: application/json\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(out); flush()
                    }
                }
            }
        }.apply { isDaemon = true }.start()
    }

    @After fun stop() = server.close()

    private fun model(key: String = "KLUCZ-1") = GeminiModel({ key }, "http://127.0.0.1:${server.localPort}")
    private fun envelope(text: String) =
        JSONObject("""{"candidates":[{"content":{"parts":[{"text":""}]}}]}""").also {
            it.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).put("text", text)
        }.toString()

    @Test fun kluczIdzieWNaglowkuNieWAdresieATekstJestWZapytaniu() {
        reply = envelope("""{"events":[]}""")
        assertEquals("""{"events":[]}""", model().complete("Polecenie: LEK_1"))
        assertEquals("KLUCZ-1", seenKey)
        assertFalse("klucz nie może być w adresie", seenPath!!.contains("KLUCZ"))
        assertTrue(seenBody.contains("LEK_1"))
    }

    @Test fun bladSerweraRzucaWyjatek() {
        status = 403; reply = "{}"
        val r = runCatching { model().complete("x") }
        assertTrue(r.isFailure)
    }

    @Test fun calaSciezkaModelPlusWalidacjaDajeZmiany() {
        reply = envelope("""{"events":[{"title":"Basen","date":"2026-12-15","start":"07:00","end":"08:00","weekly":false}]}""")
        val t = LlmTranslator(model(), RuleTranslator())
        val r = t.translate("jutro o 7 basen", LocalDate.of(2026, 12, 14), Redactor()) { java.util.UUID.randomUUID().toString() }
        assertEquals("Basen", (r.changes.single() as Change.AddEvent).event.title)
    }

    @Test fun niedostepnySerwerWracaDoRegul() {
        status = 500; reply = "{}"
        val t = LlmTranslator(model(), RuleTranslator())
        val r = t.translate("jutro o 7 basen", LocalDate.of(2026, 12, 14), Redactor()) { java.util.UUID.randomUUID().toString() }
        assertEquals("Basen", (r.changes.single() as Change.AddEvent).event.title)
        assertTrue(r.problem != null)
    }
}
