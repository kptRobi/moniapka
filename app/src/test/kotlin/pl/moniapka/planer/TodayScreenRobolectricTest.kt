package pl.moniapka.planer

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pl.moniapka.engine.Category
import pl.moniapka.engine.Medication
import pl.moniapka.planer.data.DayData

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TodayScreenRobolectricTest {
    @get:Rule val rule = createComposeRule()
    private val today = LocalDate.of(2026, 12, 16)
    private fun data(meds: List<Medication> = emptyList()) = DayData(SampleData.plan(today), meds, emptySet())

    @Test fun parsowanieGodziny() {
        assertEquals(8 * 60 + 30, parseTime("8:30"))
        assertEquals(0, parseTime("00:00"))
        assertNull(parseTime("24:00"))
        assertNull(parseTime("abc"))
        assertNull(parseTime("12:60"))
    }

    @Test fun dodanieLekuPrzekazujeGoDoZapisu() {
        var saved: Medication? = null
        rule.setContent { TodayScreen(data(), today, onSaveMedication = { saved = it }, newMedicationId = { "id1" }) }
        rule.onNodeWithTag("add-med").performClick()
        rule.onNodeWithTag("med-save").assertIsNotEnabled() // pusta nazwa
        rule.onNodeWithTag("med-name").performTextInput("Magnez")
        rule.onNodeWithTag("med-time").performTextReplacement("21:15")
        rule.onNodeWithTag("med-supplement").performClick()
        rule.onNodeWithTag("med-save").assertIsEnabled().performClick()
        val m = saved!!
        assertEquals("Magnez", m.name)
        assertEquals(21 * 60 + 15, m.time)
        assertEquals(Category.SUPLEMENTY, m.category)
        assertEquals(7, m.days.size)
    }

    @Test fun blednaGodzinaBlokujeZapis() {
        rule.setContent { TodayScreen(data(), today) }
        rule.onNodeWithTag("add-med").performClick()
        rule.onNodeWithTag("med-name").performTextInput("X")
        rule.onNodeWithTag("med-time").performTextReplacement("99:99")
        rule.onNodeWithTag("med-save").assertIsNotEnabled()
    }

    @Test fun lekTegoDniaJestNaLiscieAInnegoDniaNie() {
        val wed = Medication("w", "Tylko środa", Category.LEKI, 480, setOf(java.time.DayOfWeek.WEDNESDAY))
        val thu = Medication("t", "Tylko czwartek", Category.LEKI, 480, setOf(java.time.DayOfWeek.THURSDAY))
        rule.setContent { TodayScreen(data(listOf(wed, thu)), today) }
        rule.onNodeWithText("08:00  Tylko środa").assertExists()
        rule.onNodeWithText("08:00  Tylko czwartek").assertDoesNotExist()
    }

    @Test fun ostrzezenieOBrakuZgodyNaDokladneAlarmy() {
        rule.setContent { TodayScreen(data(), today, exactAlarmsAllowed = false) }
        rule.onNodeWithTag("exact-warning").assertExists()
    }

    @Test fun usuwanieLekuWolaCallback() {
        var deleted: String? = null
        val m = Medication("w", "Lek", Category.LEKI, 480, setOf(java.time.DayOfWeek.WEDNESDAY))
        rule.setContent { TodayScreen(data(listOf(m)), today, onDeleteMedication = { deleted = it.id }) }
        rule.onNodeWithTag("delete-w").performClick()
        assertEquals("w", deleted)
    }

    @Test fun ekranPokazujePropozycjeIPrzekazujeWybor() {
        val ev = pl.moniapka.engine.FixedEvent("e", "Wizyta", Category.WIZYTY_ZDROWOTNE, today, 600, 660)
        val g = pl.moniapka.engine.Goal("g", "Włoski", Category.ROZWOJ, 3, 30)
        val prop = pl.moniapka.engine.Proposal(
            "p", "Tekst", listOf(pl.moniapka.engine.Change.AddEvent("c1", ev), pl.moniapka.engine.Change.AddGoal("c2", g)),
        )
        var approved: Pair<String, Set<String>>? = null
        rule.setContent {
            TodayScreen(data().copy(proposals = listOf(prop)), today, onApprove = { id, acc -> approved = id to acc })
        }
        rule.onNodeWithText("Dodaj: Wizyta", substring = true).assertExists()
        rule.onNodeWithTag("accept-c2").performClick() // odznacz cel
        rule.onNodeWithTag("approve-p").performClick()
        assertEquals("p" to setOf("c1"), approved)
    }

    @Test fun odrzucenieWolaCallback() {
        val prop = pl.moniapka.engine.Proposal("p", "x", emptyList())
        var rejected: String? = null
        rule.setContent { TodayScreen(data().copy(proposals = listOf(prop)), today, onReject = { rejected = it }) }
        rule.onNodeWithTag("reject-p").performClick()
        assertEquals("p", rejected)
    }

    @Test fun dodanieWydarzeniaTworzyPropozycjeZPoprawnymCzasem() {
        var proposed: pl.moniapka.engine.FixedEvent? = null
        rule.setContent { TodayScreen(data(), today, onProposeEvent = { proposed = it }) }
        rule.onNodeWithTag("add-event").performClick()
        rule.onNodeWithTag("ev-save").assertIsNotEnabled()
        rule.onNodeWithTag("ev-title").performTextInput("Dentysta")
        rule.onNodeWithTag("ev-end").performTextReplacement("08:00") // koniec przed początkiem
        rule.onNodeWithTag("ev-save").assertIsNotEnabled()
        rule.onNodeWithTag("ev-end").performTextReplacement("10:30")
        rule.onNodeWithTag("ev-save").assertIsEnabled().performClick()
        assertEquals("Dentysta", proposed!!.title)
        assertEquals(today, proposed!!.date)
        assertEquals(10 * 60 + 30, proposed!!.end)
    }
}
