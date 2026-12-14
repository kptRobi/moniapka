package pl.moniapka.planer

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import pl.moniapka.planer.data.DayData

class TodayScreenTest {
    @get:Rule val rule = createComposeRule()

    private val today = LocalDate.now()
    private val data get() = SampleData.inputs(today).let {
        DayData(SampleData.plan(today), it.medications, emptySet())
    }

    @Test fun pokazujeNaglowekIObowiazekZPlanu() {
        rule.setContent { TodayScreen(data, today) }
        rule.onNodeWithText("Dziś").assertExists()
        rule.onNodeWithTag("check-${SampleData.CLEANING_ID}").assertExists()
    }

    @Test fun odhaczenieZmieniaStan() {
        val done = mutableStateOf(emptySet<String>())
        rule.setContent {
            TodayScreen(data.copy(done = done.value), today, onDone = { k, v -> done.value = if (v) done.value + k else done.value - k })
        }
        val check = rule.onNodeWithTag("check-${SampleData.CLEANING_ID}")
        check.assertIsOff()
        check.performClick()
        check.assertIsOn()
    }
}
