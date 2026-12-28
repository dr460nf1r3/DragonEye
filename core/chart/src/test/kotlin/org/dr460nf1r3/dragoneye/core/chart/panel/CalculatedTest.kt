package org.dr460nf1r3.dragoneye.core.chart.panel

import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.Semaphore

private const val PATIENCE = 5_000L

@RunWith(RobolectricTestRunner::class)
class CalculatedTest {
    @get:Rule
    val compose = createComposeRule()

    private var place by mutableIntStateOf(1)

    @Test
    fun `a finger that moves faster than the calculation still sees results, and the last one is for its place`() {
        val permits = Semaphore(0)
        compose.setContent {
            val shown =
                rememberCalculated(LARGE, place) {
                    val asked = place
                    permits.acquire()
                    "Result $asked"
                }
            Text(shown ?: "None")
        }
        compose.onNodeWithText("None").assertIsDisplayed()
        compose.waitUntil(PATIENCE) { permits.hasQueuedThreads() }

        listOf(2, 3).forEach { next ->
            place = next
            compose.waitForIdle()
        }
        permits.release()
        waitFor("Result 1")
        permits.release()
        waitFor("Result 3")
    }

    @Test
    fun `only a few values are calculated on the main thread`() {
        val main = Looper.getMainLooper().thread
        compose.setContent {
            listOf(0, 2_000, 2_001, LARGE).forEach { values ->
                val isMain = rememberCalculated(values, values) { Thread.currentThread() === main }
                Text("$values ${isMain ?: "nothing"}")
            }
        }

        waitFor("$LARGE false")
        waitFor("2001 false")
        listOf("0 true", "2000 true").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    private fun waitFor(text: String) {
        compose.waitUntil(PATIENCE) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, compose.onAllNodesWithText(text).fetchSemanticsNodes().size)
    }

    private companion object {
        const val LARGE = 100_000
    }
}
