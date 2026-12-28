package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_REDUCE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_TIMELINE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleGauge
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.testing.screens.ResultReads
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import java.lang.reflect.Modifier.isAbstract

/** A large result must not stop the screen, whatever the type of the panel is. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class CalculationThreadTest(
    type: String,
) {
    @get:Rule
    val compose = createComposeRule()

    private val content = CONTENTS.first { it.javaClass.simpleName == type }
    private val reads = ResultReads(compose, calculating = "Calculating the chart")
    private var data by mutableStateOf(largeData(), referentialEqualityPolicy())

    @After
    fun finish() {
        reads.finish()
    }

    @Test
    fun `the main thread does not read the result in a dashboard`() =
        assertNoWork { Column(Modifier.size(360.dp)) { PanelChart(samplePanel(content), data) } }

    @Test
    fun `the main thread does not read the result in full screen`() =
        assertNoWork {
            val panel = samplePanel(content)
            if (content.isZoomable) {
                ZoomableChart(panel = panel, data = data, viewport = SAMPLE_RANGE, onViewportChange = {})
            } else {
                PanelChart(panel, data, isLarge = true)
            }
        }

    private fun assertNoWork(panel: @Composable () -> Unit) =
        reads.assertNoWork(refresh = { data = largeData() }, panel = panel)

    private fun largeData(): PanelData {
        val start = SAMPLE_START.toEpochMilli()
        val names = if (content is PanelContent.StateTimeline) 2 else ROWS
        val fields =
            listOf(
                sampleField("Time", Times(reads.valuesOf(ROWS) { start + it })),
                sampleField("Line", Texts(reads.valuesOf(ROWS) { "text ${it * names / ROWS}" })),
            ) + listOf("value", "open", "close").map { sampleField(it, Numbers(reads.valuesOf(ROWS, Int::toDouble))) }
        return sampleData(Frame(refId = "A", name = null, fields = fields))
    }

    companion object {
        private const val ROWS = 4_000

        private val CONTENTS: List<PanelContent> =
            listOf(
                PanelContent.TimeSeries(SAMPLE_LEGEND),
                SAMPLE_TIMELINE,
                sampleStat(),
                sampleGauge(),
                sampleBarGauge(DisplayMode.BASIC),
                PanelContent.Table(hasHeader = true, sort = emptyList()),
                PanelContent.Logs(),
                PieChartContent(reduce = SAMPLE_REDUCE),
                BarChartContent(SAMPLE_LEGEND),
                HeatmapContent(calculation = HeatmapContent.Calculation()),
                HistogramContent(SAMPLE_LEGEND),
                StatusHistoryContent(SAMPLE_LEGEND),
                TrendContent(SAMPLE_LEGEND),
                XyChartContent(SAMPLE_LEGEND),
                CandlestickContent(SAMPLE_LEGEND),
            )

        // `core:diagram` draws the diagrams and has a test of its own for them. The module of the dashboards draws the
        // lists, and their rows do not come from the columns of a result.
        private val OTHERS =
            listOf(PanelContent.Tile::class.java, PanelContent.Text::class.java, PanelContent.Diagram::class.java) +
                listOf(AlertListContent::class.java, DashboardListContent::class.java, NewsContent::class.java)

        @JvmStatic
        @Parameters(name = "{0}")
        fun parameters(): List<Array<Any>> {
            val missing = typesWithDrawing(PanelContent::class.java) - CONTENTS.map { it.javaClass }.toSet()
            check(missing.isEmpty()) { "Add $missing to this test." }
            return CONTENTS.map { arrayOf(it.javaClass.simpleName) }
        }

        private fun typesWithDrawing(type: Class<*>): Set<Class<*>> =
            when {
                OTHERS.any { it.isAssignableFrom(type) } -> {
                    emptySet()
                }

                isAbstract(type.modifiers) -> {
                    type.permittedSubclasses
                        .orEmpty()
                        .flatMap { typesWithDrawing(it) }
                        .toSet()
                }

                else -> {
                    setOf(type)
                }
            }
    }
}
