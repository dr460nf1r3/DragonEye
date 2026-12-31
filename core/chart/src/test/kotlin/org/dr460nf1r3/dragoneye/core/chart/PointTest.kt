package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_REDUCE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val LINKS =
    listOf(DataLink(title = "Runbook", url = "https://docs.example/\${__value.raw}?row=\${__data.fields.host}"))
private val LINKED = FieldOptions(links = LINKS)
private val ALL_VALUES = SAMPLE_REDUCE.copy(isShowingAllValues = true)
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

private val ROOMS =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                sampleField("people", Column.Numbers(listOf(0.0, 50.0, 100.0))),
                sampleField("heat", Column.Numbers(listOf(20.0, 22.0, 24.0))),
                sampleField("host", Column.Texts(listOf("hall", "office", "lab"))),
            ),
    )

/** A touch on a value tells its place in the data, so the caller can show its links. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class PointTest {
    @get:Rule
    val compose = createComposeRule()

    private val points = mutableListOf<DataPoint>()
    private val followed = mutableListOf<ResolvedLink>()
    private val touch = PanelTouch(onPoint = { points += it }, onLink = { followed += it })
    private val load = sampleData(sampleSeries("web", listOf(20.0, 90.0, 40.0)))

    @Test
    fun `a stat gives its calculated value`() = assertCalculated(sampleStat())

    @Test
    fun `a gauge gives its calculated value`() = assertCalculated(sampleGauge())

    @Test
    fun `a bar gauge gives its calculated value`() = assertCalculated(sampleBarGauge(DisplayMode.GRADIENT))

    @Test
    fun `a stat with all values gives the row`() {
        show(sampleStat().copy(reduce = ALL_VALUES), sampleData(HOSTS))
        compose.onNodeWithText("90").performClick()

        assertPoint(text = "90", series = "load", query = "90?row=db")
    }

    @Test
    fun `a table gives the link of the row of the data and not the one on the screen`() {
        show(PanelContent.Table(hasHeader = true, sort = listOf(Sort("load", isDescending = true))), sampleData(HOSTS))
        compose.onNodeWithContentDescription("host: web, load: 20").performClick()
        compose.onAllNodesWithText("Runbook").onLast().performClick()

        assertEquals(Browser("https://docs.example/20?row=web"), followed.single().target)
        assertEquals(emptyList<DataPoint>(), points)
    }

    @Test
    fun `a time series gives the sample at the cursor, or the last one`() {
        zoomable(HOURLY)
        compose.onNodeWithText("queue").performClick()
        assertPoint(text = "40", series = "queue", query = "40?row=")

        tapMiddle(HOURLY)
        compose.onNodeWithText("queue").performClick()
        assertPoint(text = "20", series = "queue", query = "20?row=")
    }

    @Test
    fun `a state timeline gives the state at the cursor, or the last one`() {
        zoomable(OUTAGE)
        compose.onNodeWithText("backup").performClick()
        assertPoint(text = "Up", series = "backup", query = "Up?row=")

        tapMiddle(OUTAGE)
        compose.onNodeWithText("backup").performClick()
        assertPoint(text = "Down", series = "backup", query = "Down?row=")
    }

    @Test
    fun `bars give the value of the selected category`() {
        val bars =
            PanelScene(
                samplePanel(BarChartContent(SAMPLE_LEGEND, orientation = PanelContent.Orientation.VERTICAL)),
                sampleData(HOSTS),
            )
        zoomable(bars)
        compose.onNodeWithText("\u2013").assertHasNoClickAction()

        tapMiddle(bars)
        compose.onNodeWithText("90").performClick()

        assertPoint(text = "90", series = "load", query = "90?row=db")
    }

    @Test
    fun `a histogram gives the count of the selected bucket`() {
        zoomable(FEW_VALUES)
        compose.onNodeWithText("\u2013").assertHasNoClickAction()

        chartOf(FEW_VALUES).performTouchInput { click(Offset(x = width * 0.2f, y = centerY)) }
        compose.waitForIdle()
        compose.onNodeWithText("shop").performClick()

        assertPoint(text = "2", series = "shop", query = "2?row=")
    }

    @Test
    fun `a heatmap gives the count of the selected cell`() {
        zoomable(FEW_BUCKETS)
        compose.onNodeWithText("Count").performClick()
        assertPoint(text = "40", series = "2", query = "40?row=")

        chartOf(FEW_BUCKETS).performTouchInput { click(Offset(x = width * 0.7f, y = height * 0.7f)) }
        compose.waitForIdle()
        compose.onNodeWithText("Count").performClick()
        assertPoint(text = "8", series = "1", query = "8?row=")
    }

    @Test
    fun `a point of an XY chart gives the values of its row`() {
        val rooms = PanelScene(samplePanel(XyChartContent(SAMPLE_LEGEND)), sampleData(ROOMS))
        zoomable(rooms)
        compose.onNodeWithText("heat").assertHasNoClickAction()

        tapMiddle(rooms)
        compose.onNodeWithText("22").performClick()

        assertPoint(text = "22", series = "heat", query = "22?row=office")
    }

    @Test
    fun `the selected slice of a pie has a button for its links`() {
        zoomable(PanelScene(samplePanel(PieChartContent(reduce = ALL_VALUES)), sampleData(HOSTS)))
        compose.onNodeWithContentDescription("Show the links").assertDoesNotExist()

        compose.onNodeWithText("db").performClick()
        compose.onNodeWithContentDescription("Show the links").performClick()

        assertPoint(text = "90", series = "load", query = "90?row=db")
    }

    @Test
    fun `a value without a link does not react`() {
        show(sampleStat(), load, options = FieldOptions())

        compose.onNodeWithContentDescription(LOAD_TEXT).assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `a card keeps the touch and the description`() {
        compose.setContent { Chart(samplePanel(sampleStat(), LINKED), load, touch = null) }

        compose.onNodeWithContentDescription(LOAD_TEXT).assertIsDisplayed().assertHasNoClickAction()
    }

    private fun assertPoint(
        text: String,
        series: String,
        query: String,
    ) {
        val point = points.last()
        assertEquals(text to series, point.text to point.seriesName)
        assertEquals(listOf(Browser("https://docs.example/$query")), point.resolvedLinks().map { it.target })
    }

    private fun assertCalculated(content: PanelContent) {
        show(content, load)
        compose.onNodeWithText("40").assertHasClickAction().performClick()

        assertPoint(text = "40", series = "web", query = "40?row=\$%7B__data.fields.host%7D")
    }

    private fun show(
        content: PanelContent,
        data: PanelData,
        options: FieldOptions = LINKED,
    ) = compose.setContent { Chart(samplePanel(content, options), data, touch) }

    private fun zoomable(scene: PanelScene) {
        compose.setContent {
            Calculated {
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
        chartOf(scene).performTouchInput { click(center) }
        compose.waitForIdle()
    }

    private fun chartOf(scene: PanelScene) =
        compose.onNodeWithContentDescription("${scene.panel.title}. ", substring = true)
}

@Composable
private fun Chart(
    panel: Panel,
    data: PanelData,
    touch: PanelTouch?,
) {
    Calculated {
        Column(Modifier.height(300.dp)) { PanelChart(panel, data, touch = touch) }
    }
}

// The chart has its results at once.
@Composable
private fun Calculated(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        DragonEyeTheme(isMotionRemoved = true, content = content)
    }
}
