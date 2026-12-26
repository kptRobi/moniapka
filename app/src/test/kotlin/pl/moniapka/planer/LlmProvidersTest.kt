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
import pl.moniapka.planer.llm.AnthropicModel
import pl.moniapka.planer.llm.GeminiModel
import pl.moniapka.planer.llm.LlmConfig
import pl.moniapka.planer.llm.LlmProvider
import pl.moniapka.planer.llm.OpenAiModel

/** Prawdziwe zapytanie HTTP do lokalnego serwera udającego Gemini (bez sieci zewnętrznej). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LlmProvidersTest {
    private lateinit var server: ServerSocket
    @Volatile private var status = 200
    @Volatile private var reply = ""
    @Volatile private var seenKey: String? = null
    @Volatile private var headers = mapOf<String, String>()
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
                    val hs = mutableMapOf<String, String>()
                    while (true) {
                        val h = line(); if (h.isEmpty()) break
                        val (k, v) = h.split(":", limit = 2).let { p -> p[0].trim().lowercase() to p.getOrElse(1) { "" }.trim() }
                        hs[k] = v
                        if (k == "x-goog-api-key") seenKey = v
                        if (k == "content-length") length = v.toInt()
                    }
                    headers = hs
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

    @Test fun anthropicWysylaKluczINaglowekWersjiIOdczytujeTekst() {
        reply = """{"content":[{"type":"text","text":"{\"events\":[]}"}]}"""
        val out = AnthropicModel({ "sk-ant-1" }, "http://127.0.0.1:${server.localPort}", "claude-test").complete("Polecenie WIZYTA_1")
        assertEquals("""{"events":[]}""", out)
        assertEquals("/v1/messages", seenPath)
        assertEquals("sk-ant-1", headers["x-api-key"])
        assertEquals("2023-06-01", headers["anthropic-version"])
        val body = JSONObject(seenBody)
        assertEquals("claude-test", body.getString("model"))
        assertTrue(seenBody.contains("WIZYTA_1"))
    }

    @Test fun openAiWysylaBearerIOdczytujeTekst() {
        reply = """{"choices":[{"message":{"role":"assistant","content":"{\"events\":[]}"}}]}"""
        val out = OpenAiModel({ "sk-oa-1" }, "http://127.0.0.1:${server.localPort}", "gpt-test").complete("x")
        assertEquals("""{"events":[]}""", out)
        assertEquals("/v1/chat/completions", seenPath)
        assertEquals("Bearer sk-oa-1", headers["authorization"])
        assertEquals("json_object", JSONObject(seenBody).getJSONObject("response_format").getString("type"))
    }

    @Test fun kazdyDostawcaPrzechodziTaSamaWalidacjeITenSamTlumacz() {
        val answer = """{"events":[{"title":"Basen","date":"2026-12-15","start":"07:00","end":"08:00","weekly":false}]}"""
        val replies = mapOf(
            LlmProvider.GEMINI to envelope(answer),
            LlmProvider.ANTHROPIC to JSONObject().put("content", org.json.JSONArray().put(JSONObject().put("text", answer))).toString(),
            LlmProvider.OPENAI to JSONObject().put("choices", org.json.JSONArray().put(JSONObject().put("message", JSONObject().put("content", answer)))).toString(),
        )
        LlmProvider.entries.forEach { p ->
            reply = replies.getValue(p)
            val model = when (p) {
                LlmProvider.GEMINI -> GeminiModel({ "k" }, "http://127.0.0.1:${server.localPort}")
                LlmProvider.ANTHROPIC -> AnthropicModel({ "k" }, "http://127.0.0.1:${server.localPort}")
                LlmProvider.OPENAI -> OpenAiModel({ "k" }, "http://127.0.0.1:${server.localPort}")
            }
            val r = LlmTranslator(model, RuleTranslator()).translate("jutro o 7 basen", LocalDate.of(2026, 12, 14), Redactor()) { java.util.UUID.randomUUID().toString() }
            assertEquals(p.name, "Basen", (r.changes.single() as Change.AddEvent).event.title)
        }
    }

    @Test fun konfiguracjaZapisujeSieIOdczytujeIObslugujeStareWpisy() {
        val c = LlmConfig(LlmProvider.OPENAI, "sk-x", "gpt-inny")
        assertEquals(c, LlmConfig.decode(c.encode()))
        assertEquals(LlmProvider.OPENAI.defaultModel, LlmConfig.decode("""{"provider":"OPENAI","key":"k"}""")!!.model)
        assertEquals(LlmConfig(LlmProvider.GEMINI, "AIza"), LlmConfig.decode("AIza")) // sam klucz = Gemini
        assertEquals(null, LlmConfig.decode(null))
        assertEquals(null, LlmConfig.decode("  "))
        assertEquals(null, LlmConfig.decode("""{"provider":"NIEZNANY","key":"k"}"""))
        assertEquals(null, LlmConfig.decode("""{"provider":"GEMINI","key":" "}"""))
        assertTrue(c.create() is OpenAiModel)
        assertTrue(LlmConfig(LlmProvider.ANTHROPIC, "k").create() is AnthropicModel)
        assertTrue(LlmConfig(LlmProvider.GEMINI, "k").create() is GeminiModel)
    }

    @Test fun kazdyAdapterWysylaObrazWSwoimFormacieIOdczytujeOdpowiedz() {
        val img = byteArrayOf(1, 2, 3)
        val b64 = java.util.Base64.getEncoder().encodeToString(img)
        val base = "http://127.0.0.1:${server.localPort}"

        reply = envelope("""{"events":[]}""")
        GeminiModel({ "k" }, base).complete("p", img, "image/jpeg")
        val g = JSONObject(seenBody).getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getJSONObject("inline_data")
        assertEquals("image/jpeg", g.getString("mime_type")); assertEquals(b64, g.getString("data"))

        reply = """{"content":[{"text":"{}"}]}"""
        AnthropicModel({ "k" }, base).complete("p", img, "image/jpeg")
        val a = JSONObject(seenBody).getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(0)
        assertEquals("image", a.getString("type"))
        assertEquals("image/jpeg", a.getJSONObject("source").getString("media_type")); assertEquals(b64, a.getJSONObject("source").getString("data"))

        reply = """{"choices":[{"message":{"content":"{}"}}]}"""
        OpenAiModel({ "k" }, base).complete("p", img, "image/jpeg")
        val o = JSONObject(seenBody).getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(1)
        assertEquals("data:image/jpeg;base64,$b64", o.getJSONObject("image_url").getString("url"))
    }

    private fun translateProblem(): String? =
        LlmTranslator(model("TAJNY-KLUCZ-123"), RuleTranslator())
            .translate("cos niezrozumialego", LocalDate.of(2026, 12, 14), Redactor()) { "id" }.problem

    @Test fun blad404PokazujeKodIPowodBezKlucza() {
        status = 404
        reply = """{"error":{"code":404,"status":"NOT_FOUND","message":"models/zly is not found. key TAJNY-KLUCZ-123"}}"""
        val p = translateProblem()!!
        assertTrue(p, p.contains("404") && p.contains("NOT_FOUND") && p.contains("nazwę modelu"))
        assertFalse(p, p.contains("TAJNY-KLUCZ-123"))
    }

    @Test fun bledy403i429MajaPodpowiedz() {
        status = 403; reply = """{"error":{"status":"PERMISSION_DENIED","message":"API key not valid"}}"""
        assertTrue(translateProblem()!!.contains("klucz odrzucony"))
        status = 429; reply = """{"error":{"status":"RESOURCE_EXHAUSTED","message":"quota"}}"""
        assertTrue(translateProblem()!!.contains("limit"))
    }

    @Test fun pustaOdpowiedzZPowodemZakonczeniaIBlokada() {
        reply = """{"candidates":[{"finishReason":"MAX_TOKENS","content":{"role":"model"}}]}"""
        assertTrue(translateProblem()!!.contains("MAX_TOKENS"))
        reply = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        assertTrue(translateProblem()!!.contains("SAFETY"))
    }

    @Test fun czesciMyslenieSaPomijaneATekstSieSklada() {
        reply = """{"candidates":[{"content":{"parts":[{"thought":true,"text":"hmm"},{"text":"{\"events\""},{"text":":[]}"}]}}]}"""
        assertEquals("""{"events":[]}""", model().complete("x"))
    }

    @Test fun listaModeliGeminiBierzeTylkoTeZGenerateContent() {
        reply = """{"models":[{"name":"models/gemini-3.8-flash","supportedGenerationMethods":["generateContent"]},{"name":"models/embed-1","supportedGenerationMethods":["embedContent"]}]}"""
        val r = pl.moniapka.planer.llm.ModelCatalog.list(LlmProvider.GEMINI, "KLUCZ-1", "http://127.0.0.1:${server.localPort}")
        assertEquals(listOf("gemini-3.8-flash"), r)
        assertEquals("KLUCZ-1", seenKey)
        assertTrue(seenPath!!.startsWith("/v1beta/models"))
    }

    @Test fun listaModeliClaudeIOpenAi() {
        val base = "http://127.0.0.1:${server.localPort}"
        reply = """{"data":[{"id":"claude-b"},{"id":"claude-a"}]}"""
        assertEquals(listOf("claude-a", "claude-b"), pl.moniapka.planer.llm.ModelCatalog.list(LlmProvider.ANTHROPIC, "k", base))
        reply = """{"data":[{"id":"gpt-4o-mini"},{"id":"whisper-1"}]}"""
        assertEquals(listOf("gpt-4o-mini"), pl.moniapka.planer.llm.ModelCatalog.list(LlmProvider.OPENAI, "k", base))
    }

    @Test fun przeciazenie503JestPowtarzaneAPotemMowiPrzeciazony() {
        status = 503; reply = """{"error":{"status":"UNAVAILABLE","message":"The model is overloaded."}}"""
        val m = GeminiModel({ "k" }, "http://127.0.0.1:${server.localPort}", retryDelaysMs = listOf(0, 0))
        val r = runCatching { m.complete("x") }
        assertTrue(r.exceptionOrNull()!!.message!!.contains("przeciążony"))
        val t = LlmTranslator(m, RuleTranslator()).translate("jutro o 7 basen", LocalDate.of(2026, 12, 14), Redactor()) { "id" }
        assertEquals("Basen", (t.changes.single() as Change.AddEvent).event.title) // reguły przejmują
        assertTrue(t.problem!!.contains("przeciążony"))
    }

    @Test fun po503KolejnaProbaMozeSieUdac() {
        status = 503; reply = """{"error":{"status":"UNAVAILABLE","message":"x"}}"""
        val m = GeminiModel({ "k" }, "http://127.0.0.1:${server.localPort}", retryDelaysMs = listOf(300))
        Thread { Thread.sleep(150); status = 200; reply = envelope("""{"events":[]}""") }.start()
        assertEquals("""{"events":[]}""", m.complete("x"))
    }
}
