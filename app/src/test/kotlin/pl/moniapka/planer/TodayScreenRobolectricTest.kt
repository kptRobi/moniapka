package pl.moniapka.planer

import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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

    /** Lista jest leniwa, a nad planem doszło pole tekstowe: przewijamy do wiersza przed użyciem. */
    private fun scrollTo(tag: String) {
        rule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasTestTag(tag))
    }

    @Test fun zakladkaTydzienPokazujeDniIKreatorProponujeZakupyIGotowanie() {
        var proposed: List<pl.moniapka.engine.Change> = emptyList()
        rule.setContent { AppScreen(data(), today, onPropose = { proposed = it }) }
        rule.onNodeWithTag("tab-week").performClick()
        rule.onNodeWithTag("week-day-${data().plan.weekStart}").assertExists()
        rule.onNodeWithTag("plan-week").performClick()
        rule.onNodeWithTag("shop-3").performClick()
        rule.onNodeWithTag("cook-5").performClick()
        rule.onNodeWithTag("wizard-save").performClick()
        assertEquals(listOf("Zakupy", "Gotowanie"), proposed.map { (it as pl.moniapka.engine.Change.AddEvent).event.title })
    }

    @Test fun kreatorBezWyboruNicNieProponuje() {
        var called = false
        rule.setContent { WeekScreen(data(), today, onPropose = { called = true }) }
        rule.onNodeWithTag("plan-week").performClick()
        rule.onNodeWithTag("wizard-save").performClick()
        assertEquals(false, called)
    }

    @Test fun kluczGeminiWymagaZgodyIMoznaGoUsunac() {
        var saved: pl.moniapka.planer.llm.LlmConfig? = null
        rule.setContent { TodayScreen(data(), today, aiEnabled = false, onSaveAiKey = { saved = it }) }
        rule.onNodeWithTag("ai-settings").performClick()
        rule.onNodeWithTag("ai-provider-ANTHROPIC").performClick()
        rule.onNodeWithTag("ai-key").performTextInput("sk-test")
        rule.onNodeWithTag("ai-save").assertIsNotEnabled() // bez zgody
        rule.onNodeWithTag("ai-consent").performClick()
        rule.onNodeWithTag("ai-save").assertIsEnabled().performClick()
        assertEquals(pl.moniapka.planer.llm.LlmProvider.ANTHROPIC, saved!!.provider)
        assertEquals("sk-test", saved!!.apiKey)
        assertEquals(pl.moniapka.planer.llm.LlmProvider.ANTHROPIC.defaultModel, saved!!.model)
    }

    @Test fun wylaczenieAiUsuwaKlucz() {
        var saved: pl.moniapka.planer.llm.LlmConfig? = pl.moniapka.planer.llm.LlmConfig(pl.moniapka.planer.llm.LlmProvider.GEMINI, "x")
        rule.setContent { TodayScreen(data(), today, aiEnabled = true, onSaveAiKey = { saved = it }) }
        rule.onNodeWithTag("ai-settings").performClick()
        rule.onNodeWithTag("ai-off").performClick()
        assertNull(saved)
    }

    @Test fun komunikatOChmurzeTylkoPrzyWlaczonymAi() {
        val on = androidx.compose.runtime.mutableStateOf(false)
        rule.setContent { TodayScreen(data(), today, aiEnabled = on.value) }
        rule.onNodeWithTag("cloud-notice").assertDoesNotExist()
        on.value = true
        rule.onNodeWithTag("cloud-notice").assertExists()
    }

    @Test fun przyciskDodajLekDzialaOfflineINiePytaModelu() {
        val model = pl.moniapka.engine.TextTranslator { _, _, _, _ -> error("Dodaj lek nie może wołać modelu") }
        var saved: Medication? = null
        rule.setContent { TodayScreen(data(), today, aiEnabled = true, translator = model, onSaveMedication = { saved = it }, newMedicationId = { "id1" }) }
        rule.onNodeWithTag("add-med").performClick()
        rule.onNodeWithTag("med-name").performTextInput("Magnez")
        rule.onNodeWithTag("med-save").performClick()
        assertEquals("Magnez", saved!!.name) // zapis poszedł bez udziału translatora (inaczej test by się wywalił)
    }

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

    @Test fun tekstWPoluTworzyPropozycjeAleNiePlan() {
        var proposed: List<pl.moniapka.engine.Change> = emptyList()
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        rule.onNodeWithTag("nl-input").performTextInput("jutro o 15 wizyta u dentysty")
        rule.onNodeWithTag("nl-send").performClick()
        rule.waitUntil(5_000) { proposed.isNotEmpty() }
        val e = (proposed.single() as pl.moniapka.engine.Change.AddEvent).event
        assertEquals("Wizyta u dentysty", e.title)
        assertEquals(today.plusDays(1), e.date)
    }

    @Test fun niezrozumialyTekstPokazujeProblemIniczegoNieProponuje() {
        var called = false
        rule.setContent { TodayScreen(data(), today, onPropose = { called = true }) }
        rule.onNodeWithTag("nl-input").performTextInput("jutro wizyta")
        rule.onNodeWithTag("nl-send").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("nl-problem", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("nl-problem", useUnmergedTree = true).assertExists()
        assertEquals(false, called)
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
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        rule.onNodeWithTag("add-event").performClick()
        rule.onNodeWithTag("ev-save").assertIsNotEnabled()
        rule.onNodeWithTag("ev-title").performTextInput("Dentysta")
        rule.onNodeWithTag("ev-end").performTextReplacement("08:00") // koniec przed początkiem
        rule.onNodeWithTag("ev-save").assertIsNotEnabled()
        rule.onNodeWithTag("ev-end").performTextReplacement("10:30")
        rule.onNodeWithTag("ev-save").assertIsEnabled().performClick()
        val e = (proposed!!.single() as pl.moniapka.engine.Change.AddEvent).event
        assertEquals("Dentysta", e.title)
        assertEquals(today, e.date)
        assertEquals(10 * 60 + 30, e.end)
    }

    @Test fun dodanieZajeciaCotygodniowego() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        rule.onNodeWithTag("add-event").performClick()
        rule.onNodeWithTag("ev-title").performTextInput("Siłownia")
        rule.onNodeWithTag("ev-weekly").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithTag("ev-save").performClick()
        val w = (proposed!!.single() as pl.moniapka.engine.Change.AddWeekly).event
        assertEquals(today.dayOfWeek, w.day)
    }

    @Test fun wydarzenieMoznaDodacNaWybranyDzienChipemLubData() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        rule.onNodeWithTag("add-event").performClick()
        rule.onNodeWithTag("ev-title").performTextInput("Dentysta")
        val target = today.plusDays(3)
        rule.onNodeWithTag("ev-date-$target").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithTag("ev-save").performClick()
        assertEquals(target, (proposed!!.single() as pl.moniapka.engine.Change.AddEvent).event.date)
    }

    @Test fun bledniaDataBlokujeZapis() {
        rule.setContent { TodayScreen(data(), today) }
        rule.onNodeWithTag("add-event").performClick()
        rule.onNodeWithTag("ev-title").performTextInput("X")
        rule.onNodeWithTag("ev-date").performTextReplacement("jutro")
        rule.onNodeWithTag("ev-save").assertIsNotEnabled()
        rule.onNodeWithTag("ev-date").performTextReplacement("2026-12-30")
        rule.onNodeWithTag("ev-save").assertIsEnabled()
    }

    @Test fun edycjaMozeZmienicDzienIMaWidocznyPrzycisk() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        scrollTo("edit-btn-praca-3"); rule.onNodeWithTag("edit-btn-praca-3").performClick()
        val target = today.plusDays(5)
        rule.onNodeWithTag("edit-date-$target").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithTag("edit-save").performClick()
        val m = proposed!!.single() as pl.moniapka.engine.Change.MoveEvent
        assertEquals(target, m.date)
    }

    @Test fun lekMoznaEdytowac() {
        var saved: Medication? = null
        val med = Medication("m1", "Witamina", Category.SUPLEMENTY, 8 * 60, java.time.DayOfWeek.entries.toSet())
        rule.setContent { TodayScreen(data(listOf(med)), today, onSaveMedication = { saved = it }) }
        scrollTo("edit-med-${med.id}"); rule.onNodeWithTag("edit-med-${med.id}").performClick()
        rule.onNodeWithTag("med-name").performTextReplacement("Zmieniona")
        rule.onNodeWithTag("med-save").performClick()
        assertEquals(med.id, saved!!.id)
        assertEquals("Zmieniona", saved!!.name)
    }

    @Test fun edycjaNazwyICzasuTworzyDwieZmiany() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        scrollTo("edit-praca-3"); rule.onNodeWithTag("edit-praca-3").performClick() // środa w danych startowych
        rule.onNodeWithTag("edit-title").performTextReplacement("Praca zdalna")
        rule.onNodeWithTag("edit-start").performTextReplacement("10:00")
        rule.onNodeWithTag("edit-save").assertIsEnabled().performClick()
        val c = proposed!!
        assertEquals(2, c.size)
        assertEquals("Praca zdalna", (c[0] as pl.moniapka.engine.Change.RenameEvent).title)
        val m = c[1] as pl.moniapka.engine.Change.MoveEvent
        assertEquals("praca-3", m.eventId)
        assertEquals(10 * 60, m.start)
    }

    @Test fun edycjaBezZmianNicNieProponuje() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        scrollTo("edit-praca-3"); rule.onNodeWithTag("edit-praca-3").performClick()
        rule.onNodeWithTag("edit-save").performClick()
        assertEquals(emptyList<pl.moniapka.engine.Change>(), proposed)
    }

    @Test fun usuniecieWydarzeniaProponujeUsuniecie() {
        var proposed: List<pl.moniapka.engine.Change>? = null
        rule.setContent { TodayScreen(data(), today, onPropose = { proposed = it }) }
        scrollTo("edit-praca-3"); rule.onNodeWithTag("edit-praca-3").performClick()
        rule.onNodeWithTag("edit-delete").performClick()
        assertEquals("praca-3", (proposed!!.single() as pl.moniapka.engine.Change.RemoveEvent).eventId)
    }

    @Test fun bledneCzasyBlokujaZapisEdycji() {
        rule.setContent { TodayScreen(data(), today) }
        scrollTo("edit-praca-3"); rule.onNodeWithTag("edit-praca-3").performClick()
        rule.onNodeWithTag("edit-end").performTextReplacement("08:00")
        rule.onNodeWithTag("edit-save").assertIsNotEnabled()
    }

    @Test fun zajecieCykliczneMaZnacznikWPlanie() {
        val d = SampleData.inputs(today).let { DayData(SampleData.plan(today), it.medications, emptySet(),
            state = pl.moniapka.engine.PlannerState(emptyList(), emptyList(), it.weekly)) }
        rule.setContent { TodayScreen(d, today) }
        scrollTo("edit-praca-3"); rule.onNodeWithText("Praca ⟳", substring = true).assertExists()
    }
}
