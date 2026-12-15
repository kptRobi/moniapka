package pl.moniapka.planer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
import pl.moniapka.engine.Change
import pl.moniapka.engine.FixedEvent
import pl.moniapka.engine.Goal
import pl.moniapka.engine.Proposal
import pl.moniapka.engine.hm
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.data.ProposalCodec

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class ProposalFlowTest {
    private lateinit var db: PlannerDatabase
    private lateinit var repo: PlannerRepository
    private val day = LocalDate.of(2026, 12, 16)
    private val ev = FixedEvent("e1", "Wizyta", Category.WIZYTY_ZDROWOTNE, day, hm(10), hm(11))
    private val goal = Goal("g1", "Włoski", Category.ROZWOJ, 3, 30, 15)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PlannerDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = PlannerRepository(db.dao())
    }

    @After fun tearDown() = db.close()

    @Test fun kodekZachowujeWszystkieRodzajeZmian() {
        val changes = listOf(
            Change.AddEvent("1", ev), Change.MoveEvent("2", "e1", day, hm(12), hm(13)),
            Change.RemoveEvent("3", "e1"), Change.AddGoal("4", goal), Change.RemoveGoal("5", "g1"),
            Change.RenameEvent("6", "e1", "Nowa"),
            Change.AddMedication("8", pl.moniapka.engine.Medication("m", "Euthyrox", Category.LEKI, hm(7, 30), setOf(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.FRIDAY), enabled = false)),
            Change.AddWeekly("7", pl.moniapka.engine.WeeklyEvent("w", "Joga", Category.SPORT, java.time.DayOfWeek.MONDAY, hm(18), hm(19))),
        )
        assertEquals(changes, ProposalCodec.decode(ProposalCodec.encode(changes)))
    }

    @Test fun lekZPropozycjiTrafiaDoBazyDopieroPoZatwierdzeniu() = runBlocking {
        val med = pl.moniapka.engine.Medication("m", "Magnez", Category.SUPLEMENTY, hm(21), setOf(java.time.DayOfWeek.MONDAY))
        repo.submitProposal(Proposal("p", "Tekst", listOf(Change.AddMedication("c1", med))))
        assertTrue(repo.allMedications().isEmpty())
        repo.approveProposal("p", setOf("c1"))
        assertEquals(listOf(med), repo.allMedications())
        assertEquals(listOf(med), repo.day(day).first().state.medications)
    }

    @Test fun propozycjaNieZmieniaPlanuDoZatwierdzenia() = runBlocking {
        repo.submitProposal(Proposal("p", "Ręczna edycja", listOf(Change.AddEvent("c1", ev))))
        val d = repo.day(day).first()
        assertEquals(1, d.proposals.size)
        assertTrue(d.state.events.isEmpty())
    }

    @Test fun zatwierdzeniePrzenosiTylkoZaznaczoneZmiany() = runBlocking {
        repo.submitProposal(Proposal("p", "Tekst", listOf(Change.AddEvent("c1", ev), Change.AddGoal("c2", goal))))
        repo.approveProposal("p", setOf("c1"))
        val d = repo.day(day).first()
        assertEquals(listOf(ev), d.state.events)
        assertTrue(d.state.goals.isEmpty())
        assertTrue(d.proposals.isEmpty())
    }

    @Test fun zatwierdzoneUsuniecieIPrzesuniecieZapisujaSie() = runBlocking {
        repo.submitProposal(Proposal("p1", "x", listOf(Change.AddEvent("c1", ev), Change.AddGoal("c2", goal))))
        repo.approveProposal("p1", setOf("c1", "c2"))
        repo.submitProposal(Proposal("p2", "x", listOf(Change.MoveEvent("m", "e1", day, hm(14), hm(15)))))
        repo.approveProposal("p2", setOf("m"))
        assertEquals(hm(14), repo.day(day).first().state.events.single().start)
        repo.submitProposal(Proposal("p3", "x", listOf(Change.RemoveEvent("r", "e1"), Change.RemoveGoal("rg", "g1"))))
        repo.approveProposal("p3", setOf("r", "rg"))
        val s = repo.day(day).first().state
        assertTrue(s.events.isEmpty() && s.goals.isEmpty())
    }

    @Test fun odrzucenieUsuwaPropozycjeIBezZmianPlanu() = runBlocking {
        repo.submitProposal(Proposal("p", "x", listOf(Change.AddEvent("c1", ev))))
        repo.rejectProposal("p")
        val d = repo.day(day).first()
        assertTrue(d.proposals.isEmpty() && d.state.events.isEmpty())
    }

    @Test fun zatwierdzenieNieistniejacejPropozycjiNicNieRobi() = runBlocking {
        assertTrue(repo.approveProposal("brak", setOf("x")).isEmpty())
    }

    @Test fun pominieteZmianyWracajaZPowodem() = runBlocking {
        repo.submitProposal(Proposal("p", "x", listOf(Change.RemoveEvent("r", "brak"))))
        assertEquals(listOf("Nie ma takiego wydarzenia"), repo.approveProposal("p", setOf("r")))
    }

    @Test fun zajecieCotygodnioweZatwierdzoneRozwijaSieWPlanieIdaSieEdytowacIUsuwac() = runBlocking {
        val joga = pl.moniapka.engine.WeeklyEvent("w", "Joga", Category.SPORT, java.time.DayOfWeek.WEDNESDAY, hm(18), hm(19))
        repo.submitProposal(Proposal("p1", "x", listOf(Change.AddWeekly("a", joga))))
        assertTrue(repo.day(day).first().plan.forDay(day).none { it.sourceId == "w" }) // jeszcze propozycja
        repo.approveProposal("p1", setOf("a"))
        assertEquals("Joga", repo.day(day).first().plan.forDay(day).single { it.sourceId == "w" }.title)
        // ten sam wpis w następnym tygodniu
        val nextWeek = day.plusDays(7)
        assertTrue(repo.day(nextWeek).first().plan.forDay(nextWeek).any { it.sourceId == "w" })
        repo.submitProposal(Proposal("p2", "x", listOf(
            Change.RenameEvent("r", "w", "Joga wieczorna"), Change.MoveEvent("m", "w", day.plusDays(1), hm(17), hm(18)),
        )))
        repo.approveProposal("p2", setOf("r", "m"))
        val w = repo.day(day).first().state.weekly.single()
        assertEquals("Joga wieczorna", w.title)
        assertEquals(java.time.DayOfWeek.THURSDAY, w.day)
        repo.submitProposal(Proposal("p3", "x", listOf(Change.RemoveEvent("d", "w"))))
        repo.approveProposal("p3", setOf("d"))
        assertTrue(repo.day(day).first().state.weekly.isEmpty())
    }
}
