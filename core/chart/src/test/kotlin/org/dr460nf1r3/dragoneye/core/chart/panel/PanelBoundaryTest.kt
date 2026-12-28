package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.ui.state.LocalPanelLogger
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PROBLEM = "This panel cannot be drawn"

/** The input 1 gives an error, and each other one gives its number. */
@RunWith(RobolectricTestRunner::class)
class PanelBoundaryTest {
    @get:Rule
    val compose = createComposeRule()

    private val otherThread = HeldThread(compose)
    private val logger = FakeLogger()
    private var input by mutableIntStateOf(1)

    @Test
    fun `a calculation that fails gives a message, and the log has only the type and the place of the error`() {
        show()
        otherThread.finish()

        compose.onNodeWithText(PROBLEM).assertIsDisplayed()
        val line = logger.lines.single()
        assertTrue(line, line.startsWith("An error stopped the calculation of a panel: StackOverflowError in "))
        assertTrue(line, "value of the user" !in line)
    }

    @Test
    fun `new data removes the message`() {
        show()
        otherThread.finish()

        input = 2
        otherThread.finish()

        compose.onNodeWithText("Result 2").assertIsDisplayed()
        compose.onNodeWithText(PROBLEM).assertDoesNotExist()
    }

    @Test
    fun `an error for data that is not shown any more does not count`() {
        show()
        input = 2
        compose.waitForIdle()
        otherThread.finish()
        otherThread.finish()

        compose.onNodeWithText("Result 2").assertIsDisplayed()
        assertEquals(emptyList<String>(), logger.lines)
    }

    private fun show() =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                CompositionLocalProvider(LocalPanelLogger provides logger) {
                    PanelBoundary(input) {
                        val next = input
                        val result =
                            rememberCalculated(next, threads = otherThread.threads) {
                                if (next == 1) throw StackOverflowError("a value of the user")
                                next
                            }
                        Text("Result ${result ?: "is missing"}")
                    }
                }
            }
        }
}
