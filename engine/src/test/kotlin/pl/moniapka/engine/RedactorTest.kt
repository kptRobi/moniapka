package pl.moniapka.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RedactorTest {
    @Test fun znacznikiSaStabilneINumerowanePoRodzaju() {
        val r = Redactor()
        assertEquals("LEK_1", r.register(TokenKind.LEK, "Euthyrox"))
        assertEquals("LEK_2", r.register(TokenKind.LEK, "Magnez"))
        assertEquals("LEK_1", r.register(TokenKind.LEK, "euthyrox"))
        assertEquals("OSOBA_1", r.register(TokenKind.OSOBA, "dr Kowalska"))
    }

    @Test fun redactIRevealToOdwrotnosc() {
        val r = Redactor()
        r.register(TokenKind.LEK, "Euthyrox")
        r.register(TokenKind.OSOBA, "dr Kowalska")
        val original = "Euthyrox o 7:30, a we wtorek wizyta u dr Kowalska"
        val red = r.redact(original)
        assertEquals("LEK_1 o 7:30, a we wtorek wizyta u OSOBA_1", red)
        assertEquals(original, r.reveal(red))
    }

    @Test fun nieRuszaCzesciSlow() {
        val r = Redactor()
        r.register(TokenKind.LEK, "Mag")
        assertEquals("Magnez i LEK_1", r.redact("Magnez i Mag"))
    }

    @Test fun dluzszaNazwaMaPierwszenstwo() {
        val r = Redactor()
        r.register(TokenKind.OSOBA, "Anna")
        r.register(TokenKind.OSOBA, "Anna Nowak")
        assertEquals("OSOBA_2 i OSOBA_1", r.redact("Anna Nowak i Anna"))
    }

    @Test fun nieznaneZnacznikiWykrywane() {
        val r = Redactor()
        r.register(TokenKind.LEK, "A")
        assertEquals(setOf("LEK_9", "WIZYTA_1"), r.unknownTokens("LEK_1 LEK_9 WIZYTA_1"))
        assertEquals("LEK_9", r.reveal("LEK_9")) // nieznany zostaje
    }

    @Test fun odtworzenieZZapisanejMapy() {
        val r = Redactor()
        r.register(TokenKind.MIEJSCE, "Przychodnia Zdrowie")
        val copy = Redactor(r.entries)
        assertEquals("MIEJSCE_1", copy.redact("Przychodnia Zdrowie"))
        assertEquals("MIEJSCE_2", copy.register(TokenKind.MIEJSCE, "Inna"))
    }

    @Test fun pustaNazwaOdrzucona() {
        assertFailsWith<IllegalArgumentException> { Redactor().register(TokenKind.LEK, "  ") }
        assertTrue(Redactor().redact("nic").isNotEmpty())
    }
}
