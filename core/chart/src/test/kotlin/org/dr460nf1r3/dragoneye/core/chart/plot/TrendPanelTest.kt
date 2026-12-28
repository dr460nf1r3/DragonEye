package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.data.timesOf
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class TrendPanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a trend says the range of its axis and of each series`() {
        show(engine())

        val text = "Engine. rpm from 1000 rpm to 6000 rpm. torque from 43.8 Nm to 200 Nm. power from 4.58 kW to 82.8 kW"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    @Test
    fun `a trend says why it has no drawing`() {
        val times = frameOf(timesOf(3))
        val falling = frameOf(columnOf("rpm", Numbers(listOf(2.0, 1.0))), columnOf("power", Numbers(listOf(1.0, 2.0))))
        val problems =
            mapOf(
                engine(listOf(ENGINE_ROWS, ENGINE_ROWS.copy(refId = "B"))) to "The queries give several results",
                engine(content = TrendContent(SAMPLE_LEGEND, xField = "speed")) to "The result has no field speed",
                engine(listOf(times), content = TrendContent(SAMPLE_LEGEND)) to "No field has numbers",
                engine(listOf(falling)) to "The values of the horizontal axis must rise",
                engine(emptyList()) to "No data",
                engine(listOf(frameOf(columnOf("rpm", Numbers(listOf(1.0, 2.0)))))) to "No data",
            )

        var shown by mutableStateOf(problems.keys.first())
        compose.setContent { Themed { SmallChart(shown) } }

        problems.forEach { (scene, text) ->
            shown = scene
            compose.onNodeWithContentDescription("Engine. $text", substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun `a tap in full screen shows the values at the nearest number`() {
        val chart = ShownChart(compose, engine())
        compose.onNodeWithText("No value selected").assertIsDisplayed()
        compose.onAllNodesWithText("–").assertCountEquals(2)

        chart.node.performTouchInput { click(center) }

        compose.onNodeWithText("3500 rpm").assertIsDisplayed()
        compose.onNodeWithText("200 Nm").assertIsDisplayed()
        compose.onNodeWithText("73.3 kW").assertIsDisplayed()
    }

    @Test
    fun `a zoom does not change the time of the dashboard`() {
        val chart = ShownChart(compose, engine())
        assertTrue(engine().panel.content.isZoomable)

        repeat(2) { chart.perform("Zoom in") }
        chart.perform("Move right")
        chart.perform("Next value")

        assertEquals(SAMPLE_RANGE, chart.viewport)
        compose.onNodeWithText("3500 rpm").assertIsDisplayed()
    }

    @Test
    fun `a problem has no actions in full screen`() {
        val chart = ShownChart(compose, engine(content = TrendContent(SAMPLE_LEGEND, xField = "speed")))

        compose.onNodeWithText("The result has no field speed").assertIsDisplayed()
        chart.node.assertDoesNotExist()
    }

    @Test
    fun `a chart with many values says that it is calculated, and then shows them`() {
        val numbers = List(15_000) { it.toDouble() }
        ShownChart(
            compose,
            engine(listOf(frameOf(columnOf("rpm", Numbers(numbers)), columnOf("torque", Numbers(numbers))))),
            isCalculating = true,
        )

        compose.onNodeWithContentDescription("Calculating the chart").assertIsDisplayed()
        compose.awaitCalculation()
        compose.onNodeWithText("torque").assertIsDisplayed()
        val text = "Engine. rpm from 0 rpm to 14999 rpm. torque from 0 Nm to 14999 Nm"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    private fun show(scene: PanelScene) {
        compose.setContent { Themed { SmallChart(scene) } }
    }
}
