package org.dr460nf1r3.dragoneye.core.chart.plot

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
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class CandlestickPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val rows = listOf(twoCandles(step = 60_000, other = "average"))
    private val content = CandlestickContent(SAMPLE_LEGEND, isShowingAllFields = true)

    @Test
    fun `the panel says the last candle, the range of the prices and the other series`() {
        show(prices(rows, content))

        val text =
            "Price. 2 candles. Last candle at 1970-01-01 00:01:00: open 3.0, high 8.0, low 2.0, close 2.5, " +
                "volume 50.0, falling. Lowest price 1.0, highest 9.0. average from 5.0 to 6.0"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    @Test
    fun `the panel says why it has no candles`() {
        show(prices(listOf(ENGINE_ROWS)))

        compose.onNodeWithContentDescription("Price. The result has no field with times").assertIsDisplayed()
    }

    @Test
    fun `an empty result has no data`() {
        show(prices(emptyList<Frame>()))

        compose.onNodeWithContentDescription("Price. No data").assertIsDisplayed()
    }

    @Test
    fun `the cursor shows all five values of a candle`() {
        val chart = ShownChart(compose, prices())

        chart.node.performTouchInput { click(center) }

        listOf("open", "high", "low", "close", "volume").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onAllNodesWithText("–").assertCountEquals(0)
        compose.onNodeWithText("average").assertDoesNotExist()
    }

    @Test
    fun `a zoom changes the time of the dashboard`() {
        val chart = ShownChart(compose, prices())
        val before = chart.viewport

        chart.perform("Zoom in")

        assertNotEquals(before, chart.viewport)
    }

    private fun show(scene: PanelScene) {
        compose.setContent { Themed { SmallChart(scene) } }
    }
}
