package pl.moniapka.planer

import android.content.Context
import pl.moniapka.engine.ClassicSolver
import pl.moniapka.engine.MedicationReminders
import pl.moniapka.engine.PlanSolver
import pl.moniapka.planer.data.EncryptedDatabase
import pl.moniapka.planer.data.KeystoreKeyProvider
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.reminders.AlarmScheduler

/**
 * Jedyne miejsce, które wie, jaka implementacja stoi za którym modułem (ADR-0007).
 * Wymiana modułu (inny solver, inny mechanizm przypomnień, później OCR, STT, LLM) to zmiana tutaj,
 * reszta aplikacji zna tylko interfejsy z pakietu engine.
 */
object AppModules {
    val solver: PlanSolver = ClassicSolver

    fun reminders(context: Context): MedicationReminders = AlarmScheduler(context.applicationContext)

    /** Fabryka bazy; testy JVM (Robolectric) podstawiają bazę w pamięci, bo SQLCipher i Keystore są natywne. */
    var databaseFactory: (Context) -> PlannerDatabase = { EncryptedDatabase.open(it, KeystoreKeyProvider(it)) }

    @Volatile private var database: PlannerDatabase? = null

    fun database(context: Context): PlannerDatabase = database ?: synchronized(this) {
        database ?: databaseFactory(context.applicationContext).also { database = it }
    }

    /** Tylko do testów: zamyka i zapomina bazę, żeby następny test dostał świeżą. */
    fun resetDatabaseForTests() = synchronized(this) { database?.close(); database = null }

    fun repository(context: Context): PlannerRepository =
        PlannerRepository(database(context).dao(), solver)
}
