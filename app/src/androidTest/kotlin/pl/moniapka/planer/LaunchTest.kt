package pl.moniapka.planer

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test

/** Dowód uruchomienia: prawdziwa MainActivity z prawdziwą bazą Room i danymi startowymi na emulatorze. */
class LaunchTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun aplikacjaStartujeIPokazujeEkranDzis() {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTagCount("title") > 0
        }
        rule.onNodeWithTag("title").assertExists()
    }
}

private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTagCount(tag: String): Int =
    onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
