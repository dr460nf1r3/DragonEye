package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class XyChartPanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an XY chart says the number and the range of its points`() {
        show(rooms())

        val text = "Rooms. room heat: 24 points, people from 4 to 96, room heat from 18 °C to 27.5 °C"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    @Test
    fun `a result without two fields with numbers has no data`() {
        show(rooms(emptyList()))

        compose.onNodeWithContentDescription("Rooms. No data").assertIsDisplayed()
    }

    @Test
    fun `a tap near a point shows all values of it, and a tap beside the points shows none`() {
        val chart = ShownChart(compose, rooms())
        compose.onNodeWithText("No point selected").assertIsDisplayed()

        repeat(2) { chart.perform("Next value") }
        compose.onNodeWithText("No point selected").assertDoesNotExist()
        compose.onAllNodesWithText("room heat").assertCountEquals(2)
        listOf("people", "area", "room noise").forEach { compose.onNodeWithText(it).assertIsDisplayed() }

        chart.node.performTouchInput { click(Offset(x = width * 0.95f, y = height * 0.85f)) }
        compose.onNodeWithText("No point selected").assertIsDisplayed()
    }

    @Test
    fun `the cursor goes from point to point, and stays in the visible part`() {
        val chart = ShownChart(compose, rooms())

        repeat(3) { chart.perform("Next value") }
        compose.onNodeWithText("12").assertIsDisplayed()
        chart.perform("Previous value")
        compose.onNodeWithText("8").assertIsDisplayed()

        repeat(4) { chart.perform("Zoom in") }
        compose.onNodeWithText("8").assertIsDisplayed()
        assertEquals(SAMPLE_RANGE, chart.viewport)
    }

    @Test
    fun `a chart with too many points says how many it shows`() {
        show(manyPoints(30_000))

        val shown = "Many. Shows 15,000 of 30,000 points. y: 30,000 points, x from 0 to 29999"
        compose.waitFor("The chart does not say how many points it shows") {
            compose.onAllNodesWithContentDescription(shown, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `a series that the dashboard hides in the legend is only in the chart`() {
        val hidden = FieldOptions(visibility = FieldVisibility(isHiddenInLegend = true))
        val content = XyChartContent(SAMPLE_LEGEND)
        val panel = samplePanel(content, title = "Rooms", overrides = listOf(optionsOf("room heat", hidden)))

        val chart = checkNotNull(xyChartOf(fieldsOf(ROOM_ROWS, panel = panel), content, ENGLISH_UTC))
        assertEquals(listOf("room heat", "room noise", "area"), chart.series.map { it.series.name })
        assertEquals(listOf("room noise", "area"), chart.legendItems().map { it.name })
    }

    private fun show(scene: PanelScene) {
        compose.setContent { Themed { SmallChart(scene) } }
    }
}
