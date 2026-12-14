package pl.moniapka.planer.data

import android.content.Context
import android.database.Cursor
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

    /**
     * Przepisuje jawną bazę do nowego, zaszyfrowanego pliku (schemat + wiersze + wersja).
     * Robimy to zwykłymi zapytaniami zamiast ATTACH/sqlcipher_export, bo ATTACH jest per połączenie,
     * a pula połączeń SQLCipher potrafi wykonać kolejne polecenia na innym (sprawdzone na emulatorze).
     */
    private fun encryptInPlace(file: File, passphrase: String) {
        val tmp = File(file.path + ".enc").apply { delete() }
        val plain = SQLiteDatabase.openDatabase(file.path, "", null, SQLiteDatabase.OPEN_READWRITE, null, null)
        try {
            plain.disableWriteAheadLogging()
            val enc = SQLiteDatabase.openOrCreateDatabase(tmp.path, passphrase, null, null, null)
            try {
                copyAll(plain, enc)
                enc.version = plain.version
            } finally {
                enc.close()
            }
        } finally {
            plain.close()
        }
        File(file.path + "-wal").delete()
        File(file.path + "-shm").delete()
        File(file.path + "-journal").delete()
        check(file.delete() && tmp.renameTo(file)) { "Nie udało się podmienić bazy na zaszyfrowaną" }
    }

    private fun copyAll(from: SQLiteDatabase, to: SQLiteDatabase) {
        data class Obj(val type: String, val name: String, val table: String, val sql: String)
        val objs = from.rawQuery(
            "SELECT type, name, tbl_name, sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%'",
            emptyArray(),
        ).use { c ->
            buildList { while (c.moveToNext()) add(Obj(c.getString(0), c.getString(1), c.getString(2), c.getString(3))) }
        }
        to.beginTransaction()
        try {
            objs.filter { it.type == "table" }.forEach { t ->
                to.execSQL(t.sql)
                from.rawQuery("SELECT * FROM \"${t.name}\"", emptyArray()).use { c ->
                    val marks = List(c.columnCount) { "?" }.joinToString(",")
                    val insert = to.compileStatement("INSERT INTO \"${t.name}\" VALUES ($marks)")
                    while (c.moveToNext()) {
                        insert.clearBindings()
                        for (i in 0 until c.columnCount) when (c.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> insert.bindNull(i + 1)
                            Cursor.FIELD_TYPE_INTEGER -> insert.bindLong(i + 1, c.getLong(i))
                            Cursor.FIELD_TYPE_FLOAT -> insert.bindDouble(i + 1, c.getDouble(i))
                            Cursor.FIELD_TYPE_BLOB -> insert.bindBlob(i + 1, c.getBlob(i))
                            else -> insert.bindString(i + 1, c.getString(i))
                        }
                        insert.executeInsert()
                    }
                    insert.close()
                }
            }
            objs.filter { it.type != "table" }.forEach { to.execSQL(it.sql) }
            to.setTransactionSuccessful()
        } finally {
            to.endTransaction()
        }
    }
}
