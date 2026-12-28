package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_REDUCE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val LINKS = listOf(DataLink(title = "Runbook", url = "https://docs.example/\${__value.raw}"))
private val LINKED = FieldOptions(links = LINKS)
private const val LOAD_TEXT = "Sample. web: last 40, minimum 20, maximum 90"
private val HOSTS =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                sampleField("host", Column.Texts(listOf("web", "db", "mail"))),
                sampleField("load", Column.Numbers(listOf(20.0, 90.0, 40.0))),
            ),
    )

/** A touch on a value tells its place in the data, so the caller can show its links. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class PointTest {
    @get:Rule
    val compose = createComposeRule()

    private val points = mutableListOf<DataPoint>()
    private val load = sampleData(sampleSeries("web", listOf(20.0, 90.0, 40.0)))

    @Test
    fun `a stat gives its calculated value`() = assertCalculated(sampleStat())

    @Test
    fun `a gauge gives its calculated value`() = assertCalculated(sampleGauge())

    @Test
    fun `a bar gauge gives its calculated value`() = assertCalculated(sampleBarGauge(DisplayMode.GRADIENT))

    @Test
    fun `a stat with all values gives the row`() {
        show(sampleStat().copy(reduce = SAMPLE_REDUCE.copy(isShowingAllValues = true)), sampleData(HOSTS))
        compose.onNodeWithText("90").performClick()

        assertEquals(
            pointOf(frame = HOSTS, column = 1, row = 1, text = "90", number = 90.0, series = "load"),
            points.single(),
        )
    }

    @Test
    fun `a table gives the row of the data and not the one on the screen`() {
        show(PanelContent.Table(hasHeader = true, sort = listOf(Sort("load", isDescending = true))), sampleData(HOSTS))
        compose.onNodeWithText("web").performClick()

        assertEquals(
            pointOf(frame = HOSTS, column = 0, row = 0, text = "web", number = null, series = "host"),
            points.single(),
        )
    }

    @Test
    fun `a time series gives the sample at the cursor, or the last one`() {
        zoomable(HOURLY)
        compose.onNodeWithText("queue").performClick()
        assertEquals(3 to "40", points.last().run { row to text })

        tapMiddle(HOURLY)
        compose.onNodeWithText("queue").performClick()

        val frame = HOURLY.data.frames.single()
        assertEquals(
            pointOf(frame = frame, column = 1, row = 1, text = "20", number = 20.0, series = "queue"),
            points.last(),
        )
    }

    @Test
    fun `a state timeline gives the state at the cursor, or the last one`() {
        zoomable(OUTAGE)
        compose.onNodeWithText("Up").performClick()
        assertEquals(3 to "Up", points.last().run { row to text })

        tapMiddle(OUTAGE)
        compose.onNodeWithText("Down").performClick()

        assertEquals(1 to "Down", points.last().run { row to text })
    }

    @Test
    fun `a value without a link does not react`() {
        show(sampleStat(), load, options = FieldOptions())

        compose.onNodeWithContentDescription(LOAD_TEXT).assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `a card keeps the touch and the description`() {
        compose.setContent { Chart(samplePanel(sampleStat(), LINKED), load, onPoint = null) }

        compose.onNodeWithContentDescription(LOAD_TEXT).assertIsDisplayed().assertHasNoClickAction()
    }

    private fun pointOf(
        frame: Frame,
        column: Int,
        row: Int?,
        text: String,
        number: Double?,
        series: String,
    ) = DataPoint(
        frame = frame,
        column = column,
        row = row,
        text = text,
        number = number,
        seriesName = series,
        links = LINKS,
    )

    private fun assertCalculated(content: PanelContent) {
        show(content, load)
        compose.onNodeWithText("40").assertHasClickAction().performClick()

        val frame = load.frames.single()
        assertEquals(
            pointOf(frame = frame, column = 1, row = null, text = "40", number = 40.0, series = "web"),
            points.single(),
        )
    }

    private fun show(
        content: PanelContent,
        data: PanelData,
        options: FieldOptions = LINKED,
    ) = compose.setContent { Chart(samplePanel(content, options), data, onPoint = { points += it }) }

    private fun zoomable(scene: PanelScene) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                Surface {
                    ZoomableChart(
                        panel = samplePanel(scene.panel.content, LINKED, title = scene.panel.title),
                        data = scene.data,
                        viewport = SAMPLE_RANGE,
                        onViewportChange = {},
                        onPoint = { points += it },
                    )
                }
            }
        }
    }

    private fun tapMiddle(scene: PanelScene) {
        compose.onNodeWithContentDescription(scene.panel.title, substring = true).performTouchInput { click(center) }
        compose.waitForIdle()
    }
}

@Composable
private fun Chart(
    panel: Panel,
    data: PanelData,
    onPoint: ((DataPoint) -> Unit)?,
) {
    DragonEyeTheme(isMotionRemoved = true) {
        Column(Modifier.height(300.dp)) { PanelChart(panel, data, onPoint = onPoint) }
    }
}
