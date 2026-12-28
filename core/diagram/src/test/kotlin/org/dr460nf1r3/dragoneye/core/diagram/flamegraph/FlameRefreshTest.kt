package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.RefreshedPanel
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One dp is one pixel here. The last call has the right half of the width. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class FlameRefreshTest {
    @get:Rule
    val compose = createComposeRule()

    private val panel = RefreshedPanel(compose, FlameGraphContent(isGraphOnly = true))

    @Test
    fun `new data with fewer calls never meets the bars of the old data`() {
        panel.show(calls(1_000, last = "old"))

        panel.refresh(calls(500, last = "new")) { panel.isDescribed("new") }
    }

    @Test
    fun `the card of a call closes after the call has gone`() {
        panel.show(calls(1_000, last = "old"))
        touchLastCall()
        compose.onNodeWithText("old").assertIsDisplayed()

        panel.refresh(calls(500, last = "new")) { panel.has(GONE) }

        compose.onNodeWithText("“old” $GONE").assertIsDisplayed()
        touchLastCall()
        assertFalse(panel.has(GONE))
    }

    @Test
    fun `a selected call stays selected at its new place`() {
        panel.show(calls(1_000, last = "hot"))
        touchLastCall()

        panel.refresh(calls(500, last = "hot", cost = 700)) { panel.has("700 (") }

        compose.onNodeWithText("hot").assertIsDisplayed()
    }

    @Test
    fun `a focus ends if its call has gone`() {
        panel.show(calls(1_000, last = "old"))
        touchLastCall()
        compose.onNodeWithText("Focus").performClick()
        compose.waitFor("There is no Reset") { panel.has("Reset") }

        panel.refresh(calls(500, last = "new")) { panel.has(GONE) }

        compose.onNodeWithText("Reset").assertDoesNotExist()
        assertTrue(panel.has("“old” $GONE"))
    }

    private fun touchLastCall() {
        compose
            .onNodeWithContentDescription("Flame graph", substring = true)
            .performTouchInput { click(Offset(x = 350f, y = 36f)) }
        compose.waitFor("There is no Focus") { panel.has("Focus") }
    }

    // Many calls that are too narrow for a bar, and then one large one.
    private fun calls(
        count: Int,
        last: String,
        cost: Int = 1_000,
    ): Frame {
        val small = count - 2
        return profileFrame(
            levels = listOf(0) + List(small + 1) { 1 },
            values = listOf(small + cost) + List(small) { 1 } + cost,
            own = listOf(0) + List(small) { 1 } + cost,
            names = listOf("total") + List(small) { "f$it" } + last,
        )
    }

    private companion object {
        const val GONE = "is no longer in the data."
    }
}
