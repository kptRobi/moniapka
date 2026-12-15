package pl.moniapka.planer

import android.content.Context
import pl.moniapka.engine.ClassicSolver
import pl.moniapka.engine.MedicationReminders
import pl.moniapka.engine.LlmTranslator
import pl.moniapka.engine.PlanSolver
import pl.moniapka.engine.RuleTranslator
import pl.moniapka.engine.TextTranslator
import pl.moniapka.planer.data.KeystoreSecretStore
import pl.moniapka.planer.data.SecretStore
import pl.moniapka.engine.ImageTranslator
import pl.moniapka.engine.TextRecognizer
import pl.moniapka.planer.llm.LlmConfig
import pl.moniapka.planer.screen.MlKitTextRecognizer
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

    /** Magazyn klucza Gemini; testy podstawiają wersję w pamięci (Keystore jest natywny). */
    var secretStoreFactory: (Context) -> SecretStore = { KeystoreSecretStore(it) }

    fun secrets(context: Context): SecretStore = secretStoreFactory(context.applicationContext)

    fun llmConfig(context: Context): LlmConfig? = LlmConfig.decode(secrets(context).get())

    /** Reguły bez sieci, a gdy użytkownik świadomie wybrał dostawcę i wpisał własny klucz: ten model z regułami jako zapasem. */
    fun translator(context: Context): TextTranslator {
        val config = llmConfig(context) ?: return RuleTranslator()
        return LlmTranslator(config.create(), RuleTranslator())
    }

    /** OCR na telefonie; testy JVM podstawiają atrapę, bo ML Kit jest natywny. */
    var recognizerFactory: () -> TextRecognizer = { MlKitTextRecognizer() }

    /** Tłumacz obrazów (chmura) tylko wtedy, gdy użytkownik świadomie włączył własnego dostawcę. */
    fun imageTranslator(context: Context): ImageTranslator? =
        llmConfig(context)?.let { ImageTranslator(it.createVision()) }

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
