package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SuggestionListTest {
    @get:Rule
    val compose = createComposeRule()

    private var names by mutableStateOf(List(40) { "metric_$it" })

    @Test
    fun `an entry stays under the finger when one above it goes away`() {
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("metric_20"))
        val before = compose.onNodeWithText("metric_20").getUnclippedBoundsInRoot()

        names = names - "metric_3"
        compose.waitForIdle()

        assertEquals(before, compose.onNodeWithText("metric_20").getUnclippedBoundsInRoot())
    }

    @Test
    fun `a better first entry is visible at once`() {
        show()
        names = listOf("best") + names
        compose.waitForIdle()

        compose.onNodeWithText("best").assertIsDisplayed()
    }

    @Test
    fun `two equal entries do not stop the app`() {
        names = listOf("up", "up")
        show()
    }

    private fun show() {
        compose.setContent {
            Themed {
                val entries = names.map { Completion(Completion.Kind.METRIC, label = it, insertion = it) }
                SuggestionList(CompletionList(start = 0, end = 0, entries = entries), chosen = -1, onTake = {})
            }
        }
        compose.waitForIdle()
    }
}
