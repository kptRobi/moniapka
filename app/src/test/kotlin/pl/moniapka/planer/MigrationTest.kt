package pl.moniapka.planer

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import pl.moniapka.planer.data.PlannerDatabase

/** Dane użytkownika muszą przetrwać aktualizację aplikacji: baza v1 (jak z PR #5) otwiera się w v3. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class MigrationTest {
    @Test fun bazaV1ZachowujeLekiPoMigracjiDoV3() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val file = ctx.getDatabasePath("migracja.db").also { it.parentFile!!.mkdirs(); it.delete() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `fixed_event` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `date` TEXT NOT NULL, `start` INTEGER NOT NULL, `end` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `goal` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `sessionsPerWeek` INTEGER NOT NULL, `targetMinutes` INTEGER NOT NULL, `minMinutes` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `chore` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `minutes` INTEGER NOT NULL, `scheduleType` TEXT NOT NULL, `minGapDays` INTEGER NOT NULL, `maxGapDays` INTEGER NOT NULL, `dates` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `medication` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `time` INTEGER NOT NULL, `daysMask` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `completion` (`key` TEXT NOT NULL, `date` TEXT NOT NULL, PRIMARY KEY(`key`, `date`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `meta` (`name` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`name`))")
            db.execSQL("INSERT INTO medication VALUES ('m','Euthyrox','LEKI',450,127,1)")
            db.version = 1
        }
        val db = Room.databaseBuilder(ctx, PlannerDatabase::class.java, "migracja.db")
            .addMigrations(*PlannerDatabase.MIGRATIONS).allowMainThreadQueries().build()
        try {
            assertEquals("Euthyrox", db.dao().medicationsOnce().single().name)
            assertEquals(0, db.dao().weeklyOnce().size) // nowa tabela istnieje i działa
        } finally {
            db.close()
        }
    }
}
