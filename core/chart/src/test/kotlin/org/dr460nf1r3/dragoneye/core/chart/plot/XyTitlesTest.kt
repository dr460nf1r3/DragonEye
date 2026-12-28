package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.data.AxisName
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.data.xyChartOf
import org.dr460nf1r3.dragoneye.core.chart.draw.xyLayout
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.panel.AxisTitle
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberPlotText
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG = "the mean temperature of all rooms on the ground floor of the old building"

/** The app makes a title from the names of the fields if the dashboard has none. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ON_PHONE)
class XyTitlesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a vertical title of the app has its whole text or is not there`() {
        assertEquals(listOf("heat", null), titlesOf(FieldOptions()))
    }

    @Test
    fun `a vertical title of the dashboard is always there`() {
        assertEquals(listOf("Heat", "Heat"), titlesOf(titled("Heat")))
    }

    @Test
    fun `a horizontal title of the app has its whole text or is not there`() {
        compose.setContent {
            Themed {
                Column(Modifier.width(120.dp)) {
                    AxisTitle(AxisName("people", isOwn = true))
                    AxisTitle(AxisName(LONG, isOwn = true))
                    AxisTitle(AxisName("From the dashboard, $LONG", isOwn = false))
                }
            }
        }

        compose.onNodeWithText("people").assertIsDisplayed()
        compose.onNodeWithText(LONG).assertDoesNotExist()
        compose.onNodeWithText("From the dashboard, $LONG").assertIsDisplayed()
    }

    @Test
    fun `the description has the names of both axes, also if their titles have no space`() {
        val panel = samplePanel(XyChartContent(SAMPLE_LEGEND), title = "Rooms")
        compose.setContent { Themed { SmallChart(PanelScene(panel, sampleData(rows(x = LONG, y = "$LONG, heat")))) } }

        val text = "Rooms. $LONG, heat: 2 points, $LONG from 1 to 2, $LONG, heat from 3 to 4"
        compose.onNodeWithContentDescription(text).assertIsDisplayed()
    }

    private fun titled(text: String) = FieldOptions(graph = GraphStyle(axis = Axis(label = text)))

    private fun titlesOf(options: FieldOptions): List<String?> {
        val heights = listOf(400f, 40f)
        val content = XyChartContent(SAMPLE_LEGEND)
        val panel = samplePanel(content, title = "Rooms", overrides = listOf(optionsOf("heat", options)))
        val chart =
            checkNotNull(xyChartOf(fieldsOf(rows(x = "people", y = "heat"), panel = panel), content, ENGLISH_UTC))
        val titles = mutableListOf<String?>()
        compose.setContent {
            val text = rememberPlotText()
            heights.mapTo(titles) { height ->
                val layout =
                    xyLayout(
                        chart = chart,
                        window = chart.axis.window,
                        size = Size(width = 400f, height = height),
                        text = text,
                    )
                layout.axes.axes
                    .single()
                    .title
                    ?.run { layoutInput.text.text }
            }
        }
        compose.waitForIdle()
        return titles.take(heights.size)
    }

    private fun rows(
        x: String,
        y: String,
    ) = frameOf(columnOf(x, Numbers(listOf(1.0, 2.0))), columnOf(y, Numbers(listOf(3.0, 4.0))))
}
