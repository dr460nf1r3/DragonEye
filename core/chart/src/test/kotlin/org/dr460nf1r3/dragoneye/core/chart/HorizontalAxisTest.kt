package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h500dp-notnight")
class HorizontalAxisTest {
    @get:Rule
    val compose = createComposeRule()

    private val chart get() = compose.onNodeWithContentDescription("Chart")

    @Test
    fun `a tap on a number axis shows the number and the value`() {
        show(numberChart())
        compose.onNodeWithText("No value selected").assertIsDisplayed()
        compose.onNodeWithText("\u2013").assertIsDisplayed()

        tapMiddle()

        compose.onNodeWithText("20 ms").assertIsDisplayed()
        capture("number")
    }

    @Test
    fun `a zoom changes only the view, and its ticks follow`() {
        show(numberChart())

        repeat(3) { perform("Zoom in") }
        tapMiddle()

        compose.onNodeWithText("20 ms").assertIsDisplayed()
        capture("number_zoomed")
    }

    @Test
    @Config(qualifiers = "w400dp-h500dp-night")
    fun `a logarithmic axis has the same distance between the powers`() {
        show(numberChart(base = 10))

        tapMiddle()

        compose.onNodeWithText("100 ms").assertIsDisplayed()
        capture("logarithmic")
    }

    @Test
    fun `a tap on a category shows its name`() {
        show(categoryChart(listOf("web-1", "web-2", "db-1", "db-2", "cache")))

        tapMiddle()

        compose.onNodeWithText("db-1").assertIsDisplayed()
        capture("categories")
    }

    @Test
    @Config(fontScale = 2f)
    fun `long and many names stay readable`() {
        show(categoryChart(List(24) { "a-service-with-a-long-name-$it" }))

        capture("categories_long")
    }

    @Test
    fun `the actions name the direction and not the time`() {
        show(numberChart())

        val labels = chart.fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }

        assertEquals(
            listOf("Previous value", "Next value", "Move left", "Move right", "Zoom in", "Zoom out", "Hide the cursor"),
            labels,
        )
    }

    private fun show(shown: HorizontalAxisChart) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { Surface { HorizontalAxisPanel(shown, Modifier.padding(12.dp)) } }
        }
    }

    private fun tapMiddle() {
        chart.performTouchInput { click(Offset(x = width * MIDDLE, y = centerY)) }
    }

    private fun perform(label: String) {
        val actions = chart.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.single { it.label == label }.action() }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.onRoot().captureRoboImage("src/test/screenshots/axis_$name.png")
    }

    private companion object {
        // The labels of the value axis are on the left, so the middle of the plot is a little to the right.
        const val MIDDLE = 0.54f
    }
}
