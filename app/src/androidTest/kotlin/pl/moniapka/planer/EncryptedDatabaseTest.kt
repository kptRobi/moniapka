package pl.moniapka.planer

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.DayOfWeek
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pl.moniapka.engine.Category
import pl.moniapka.engine.Medication
import pl.moniapka.planer.data.DbKeyProvider
import pl.moniapka.planer.data.EncryptedDatabase
import pl.moniapka.planer.data.KeystoreKeyProvider
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.toEntity

/** Sprawdza na prawdziwym SQLCipher i Android Keystore (emulator), że dane na dysku są zaszyfrowane. */
class EncryptedDatabaseTest {
    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "test-szyfrowanie.db"
    private val med = Medication("m", "Euthyrox", Category.LEKI, 450, setOf(DayOfWeek.MONDAY))
    private fun keys(pass: String) = object : DbKeyProvider { override fun passphrase() = pass }

    @Before @After fun clean() {
        ctx.deleteDatabase(name)
    }

    @Test fun plikNaDyskuNieJestJawnyADaneWracajaPoPonownymOtwarciu() = runBlocking {
        val db = EncryptedDatabase.open(ctx, keys("klucz-testowy-1"), name)
        db.dao().put(med.toEntity())
        db.close()
        val file = ctx.getDatabasePath(name)
        assertFalse("plik nie powinien być jawnym SQLite", EncryptedDatabase.isPlaintext(file))
        assertFalse("nazwa leku nie może być widoczna w pliku", String(file.readBytes(), Charsets.ISO_8859_1).contains("Euthyrox"))
        val again = EncryptedDatabase.open(ctx, keys("klucz-testowy-1"), name)
        assertEquals("Euthyrox", again.dao().medicationsOnce().single().name)
        again.close()
    }

    @Test fun zleHasloNieOdczytaDanych() = runBlocking {
        EncryptedDatabase.open(ctx, keys("dobre"), name).also { it.dao().put(med.toEntity()); it.close() }
        val wrong = EncryptedDatabase.open(ctx, keys("zle"), name)
        val failed = runCatching { wrong.dao().medicationsOnce() }.isFailure
        wrong.close()
        assertTrue("z błędnym hasłem odczyt musi się nie udać", failed)
    }

    @Test fun jawnaBazaZPoprzedniejWersjiJestSzyfrowanaBezUtratyDanych() = runBlocking {
        System.loadLibrary("sqlcipher")
        // jawna baza jak z wcześniejszej wersji aplikacji (zwykły Room bez szyfrowania)
        val plain = Room.databaseBuilder(ctx, PlannerDatabase::class.java, name).build()
        plain.dao().put(med.toEntity())
        plain.close()
        assertTrue(EncryptedDatabase.isPlaintext(ctx.getDatabasePath(name)))

        val db = EncryptedDatabase.open(ctx, keys("klucz-migracji"), name)
        assertEquals("Euthyrox", db.dao().medicationsOnce().single().name)
        db.close()
        assertFalse(EncryptedDatabase.isPlaintext(ctx.getDatabasePath(name)))
        assertFalse(File(ctx.getDatabasePath(name).path + ".enc").exists())
    }

    @Test fun kluczZKeystoreJestStabilnyIniejawnyNaDysku() {
        val alias = "planer_db_wrap_test"
        val noBackup = File(ctx.noBackupFilesDir, "test-db.key").also { it.delete() }
        val a = KeystoreKeyProvider(ctx, alias, "test-db.key").passphrase()
        val b = KeystoreKeyProvider(ctx, alias, "test-db.key").passphrase()
        assertEquals(a, b)
        assertEquals(64, a.length)
        assertFalse("hasło nie może leżeć jawnie w pliku", String(noBackup.readBytes(), Charsets.ISO_8859_1).contains(a))
        noBackup.delete()
        assertNotEquals("po usunięciu pliku powstaje nowe hasło", a, KeystoreKeyProvider(ctx, alias, "test-db.key").passphrase())
        noBackup.delete()
    }
}
