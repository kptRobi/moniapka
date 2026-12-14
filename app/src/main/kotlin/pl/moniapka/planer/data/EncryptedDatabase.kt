package pl.moniapka.planer.data

import android.content.Context
import androidx.room.Room
import java.io.File
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Dostarcza hasło do bazy. Implementacja produkcyjna trzyma je w Android Keystore (ADR-0006). */
interface DbKeyProvider {
    /** Hasło jako tekst ASCII (hex); to samo hasło zawsze, dopóki istnieje instalacja. */
    fun passphrase(): String
}

/**
 * Otwiera bazę Room zaszyfrowaną SQLCipher: jeden plik `planer.db`, bez jawnych danych na dysku (ADR-0006).
 * Starą, jawną bazę z wcześniejszych wersji aplikacji szyfruje przy pierwszym otwarciu, nie tracąc danych.
 */
object EncryptedDatabase {
    const val FILE_NAME = "planer.db"

    fun open(context: Context, keys: DbKeyProvider, name: String = FILE_NAME): PlannerDatabase {
        System.loadLibrary("sqlcipher")
        val passphrase = keys.passphrase()
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        if (isPlaintext(file)) encryptInPlace(file, passphrase)
        return Room.databaseBuilder(context.applicationContext, PlannerDatabase::class.java, name)
            .openHelperFactory(SupportOpenHelperFactory(passphrase.toByteArray(Charsets.US_ASCII)))
            .addMigrations(*PlannerDatabase.MIGRATIONS)
            .build()
    }

    /** Plik SQLite bez szyfrowania zaczyna się od tekstu „SQLite format 3”. */
    fun isPlaintext(file: File): Boolean {
        if (!file.exists() || file.length() < 16) return false
        val header = ByteArray(15)
        file.inputStream().use { if (it.read(header) < 15) return false }
        return String(header, Charsets.US_ASCII) == "SQLite format 3"
    }

    private fun encryptInPlace(file: File, passphrase: String) {
        val tmp = File(file.path + ".enc").apply { delete() }
        val plain = SQLiteDatabase.openDatabase(file.path, "", null, SQLiteDatabase.OPEN_READWRITE, null, null)
        try {
            // Room włącza WAL, a w WAL zapytania idą przez pulę połączeń; ATTACH działa tylko na
            // jednym połączeniu. Wyłączamy WAL (to też scala plik -wal), by wszystko szło jednym.
            plain.disableWriteAheadLogging()
            val version = plain.version
            plain.rawExecSQL("ATTACH DATABASE '${tmp.path}' AS encrypted KEY '$passphrase'")
            // rawExecSQL idzie tym samym (głównym) połączeniem co ATTACH; rawQuery mógł trafić na inne.
            plain.rawExecSQL("SELECT sqlcipher_export('encrypted')")
            plain.close() // zamknięcie odłącza też bazę „encrypted”
            // user_version (wersję schematu Rooma) ustawiamy już na zaszyfrowanym pliku
            val enc = SQLiteDatabase.openDatabase(tmp.path, passphrase, null, SQLiteDatabase.OPEN_READWRITE, null, null)
            try { enc.version = version } finally { enc.close() }
        } finally {
            if (plain.isOpen) plain.close()
        }
        File(file.path + "-wal").delete()
        File(file.path + "-shm").delete()
        File(file.path + "-journal").delete()
        check(file.delete() && tmp.renameTo(file)) { "Nie udało się podmienić bazy na zaszyfrowaną" }
    }
}
