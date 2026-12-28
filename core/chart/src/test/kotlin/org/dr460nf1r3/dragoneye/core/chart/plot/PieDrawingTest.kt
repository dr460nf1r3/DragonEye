package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.LIMITS
import org.dr460nf1r3.dragoneye.core.chart.PIE
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.calculatedPie
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.pieScene
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Order
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val MISSING = "The chart has at most 1000 slices. 3 values are missing"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h700dp")
class PieDrawingTest {
    @get:Rule
    val compose = createComposeRule()

    private val three = pieScene(PIE, "south" to 25.0, "north" to 60.0, "west" to 15.0)

    @Test
    fun `says each slice with its value and percent, the largest first`() {
        compose.showSmall(pieScene(PIE.copy(order = Order.NONE), "south" to 25.0, "north" to 60.0, "west" to 15.0))

        compose
            .onNodeWithContentDescription("Share. north: 60, 60%. south: 25, 25%. west: 15, 15%")
            .assertIsDisplayed()
    }

    @Test
    fun `says the state of a slice that has a colour of a threshold`() {
        compose.showSmall(pieScene(PIE, "db" to 90.0, "web" to 10.0, options = LIMITS))

        compose
            .onNodeWithContentDescription("Share. db: 90%, 90%, state critical. web: 10%, 10%, state OK")
            .assertIsDisplayed()
    }

    @Test
    fun `says ten slices and the number of the others`() {
        compose.showSmall(pieScene(PIE, *Array(12) { "s$it" to 1.0 + it }))

        compose.onNodeWithContentDescription("s2: 3, 4%. +2 more", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("s1: 2", substring = true).assertDoesNotExist()
    }

    @Test
    fun `names the values below zero`() {
        compose.showSmall(pieScene(PIE, "in" to 12.0, "out" to -3.0))

        compose
            .onNodeWithContentDescription("Share. in: 12, 100%. Not in the chart, because the value is below zero: out")
            .assertIsDisplayed()
    }

    @Test
    fun `names the number of the values after the most slices of a chart`() {
        compose.showSmall(calculatedPie(count = 1003))

        compose.onNodeWithContentDescription("+990 more. $MISSING", substring = true).assertIsDisplayed()
    }

    @Test
    fun `full screen shows the number of the values after the most slices`() {
        ShownChart(compose, calculatedPie(count = 1003))

        compose.onNodeWithText(MISSING).assertIsDisplayed()
    }

    @Test
    fun `a chart with the most slices has no notice`() {
        compose.showSmall(calculatedPie(count = 1000))

        compose.onNodeWithContentDescription("at most", substring = true).assertDoesNotExist()
    }

    @Test
    fun `says that there is no data`() {
        compose.showSmall(PanelScene(samplePanel(PIE, title = "Share"), sampleData()))

        compose.onNodeWithContentDescription("Share. No data").assertIsDisplayed()
    }

    @Test
    fun `a touch on a slice selects its row, and beside the pie it selects nothing`() {
        val shown = ShownChart(compose, three)
        compose.onNodeWithText("No value selected").assertIsDisplayed()

        shown.node.performTouchInput { click(center + Offset(x = 60f, y = 0f)) }

        compose.onNodeWithText("north: 60, 60%").assertIsDisplayed()
        row("north").assertIsSelected()
        row("south").assertIsNotSelected()
        assertEquals(1, shown.haptics.felt.size)

        shown.node.performTouchInput { click(Offset(x = 2f, y = 2f)) }
        compose.onNodeWithText("No value selected").assertIsDisplayed()
    }

    @Test
    fun `a touch on a row selects it and a second one ends the selection`() {
        ShownChart(compose, three)
        row("west").assertHeightIsAtLeast(48.dp)

        row("west").performClick()
        compose.onNodeWithText("west: 15, 15%").assertIsDisplayed()

        row("west").performClick()
        compose.onNodeWithText("No value selected").assertIsDisplayed()
    }

    @Test
    fun `the list goes to the slice that the user touches`() {
        val shown = ShownChart(compose, pieScene(PIE, *Array(25) { "s$it" to 1.0 }))
        row("s24").assertDoesNotExist()

        shown.node.performTouchInput { click(center + Offset(x = -5f, y = -60f)) }

        row("s24").assertIsSelected().assertIsDisplayed()
    }

    @Test
    fun `the hole of a donut has the selected value`() {
        ShownChart(compose, pieScene(PIE.copy(isDonut = true), "south" to 25.0, "north" to 60.0))

        row("south").performClick()

        compose.onAllNodesWithText("25")[0].assertIsDisplayed()
        assertEquals(2, compose.onAllNodesWithText("south", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun `a dashboard still scrolls if the finger starts on the pie`() {
        compose.assertDashboardScrolls(three)
    }

    @Test
    fun `has a view for the whole screen`() {
        assertTrue(PIE.isZoomable)
    }

    private fun row(name: String) = compose.onNode(isSelectable() and hasText(name))
}
