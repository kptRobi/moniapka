package pl.moniapka.planer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import pl.moniapka.engine.Category
import pl.moniapka.engine.ChoreSchedule
import pl.moniapka.engine.Medication
import pl.moniapka.engine.hm
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.data.daysFromMask
import pl.moniapka.planer.data.daysToMask
import pl.moniapka.planer.data.toEntity

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PersistenceTest {
    private lateinit var db: PlannerDatabase
    private lateinit var repo: PlannerRepository
    private val today = LocalDate.of(2026, 12, 16) // środa

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PlannerDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = PlannerRepository(db.dao())
    }

    @After fun tearDown() = db.close()

    @Test fun maskaDniWTamIZPowrotem() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)
        assertEquals(days, daysFromMask(daysToMask(days)))
        assertEquals(0, daysToMask(emptySet()))
    }

    @Test fun lekZapisujeSieIOdczytuje() = runBlocking {
        val med = Medication("m1", "Euthyrox", Category.LEKI, hm(7, 30), setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        repo.saveMedication(med)
        assertEquals(listOf(med), repo.medications.first())
        repo.deleteMedication(med)
        assertTrue(repo.allMedications().isEmpty())
    }

    @Test fun obowiazkiWszystkichRodzajowWracajaBezZmian() {
        for (schedule in listOf(
            ChoreSchedule.Daily,
            ChoreSchedule.EveryNDays(2, 4),
            ChoreSchedule.OnDates(setOf(today, today.plusDays(2))),
        )) {
            val chore = pl.moniapka.engine.Chore("c", "X", Category.PRYWATNE, 20, schedule)
            assertEquals(chore, chore.toEntity().toModel())
        }
    }

    @Test fun daneStartoweWstawiajaSieRazIPlanJestZBazy() = runBlocking {
        repo.seedIfEmpty(today)
        repo.seedIfEmpty(today) // drugi raz nic nie dubluje
        val day = repo.day(today).first()
        assertEquals(1, day.medications.size)
        assertTrue(day.plan.forDay(today).any { it.sourceId == SampleData.CLEANING_ID })
    }

    @Test fun odhaczenieTrwaIMoznaJeCofnac() = runBlocking {
        repo.setDone("k", today, true)
        assertEquals(setOf("k"), repo.day(today).first().done)
        repo.setDone("k", today, false)
        assertTrue(repo.day(today).first().done.isEmpty())
    }

    @Test fun odhaczenieJednegoDniaNieDotyczyInnego() = runBlocking {
        repo.setDone("k", today, true)
        assertTrue(repo.day(today.plusDays(1)).first().done.isEmpty())
    }
}
