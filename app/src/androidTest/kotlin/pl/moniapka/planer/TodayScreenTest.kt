package pl.moniapka.planer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class TodayScreenTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pokazujeNaglowekIObowiazekZPlanu() {
        rule.setContent { TodayScreen(LocalDate.now(), emptySet()) { _, _ -> } }
        rule.onNodeWithText("Dziś").assertExists()
        rule.onNodeWithTag("check-${SampleData.CLEANING_ID}").assertExists()
    }

    @Test fun odhaczenieZmieniaStan() {
        var keys by mutableStateOf(emptySet<String>())
        rule.setContent {
            TodayScreen(LocalDate.now(), keys) { k, on -> keys = if (on) keys + k else keys - k }
        }
        val check = rule.onNodeWithTag("check-${SampleData.CLEANING_ID}")
        check.assertIsOff()
        check.performClick()
        check.assertIsOn()
    }
}
