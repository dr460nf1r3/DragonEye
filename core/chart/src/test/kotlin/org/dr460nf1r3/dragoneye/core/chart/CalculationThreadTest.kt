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
import org.dr460nf1r3.dragoneye.core.chart.panel.ANY_TOUCH
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleField
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Times
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.testing.screens.ResultReads
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config

/** A large result must not stop the screen, whatever the type of the panel is. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class CalculationThreadTest(
    type: String,
) {
    @get:Rule
    val compose = createComposeRule()

    private val content = chartOfType(type)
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
            val panel = samplePanel(content, FieldOptions(links = listOf(DataLink(title = "Runbook", url = "/d/a"))))
            if (content.isZoomable) {
                ZoomableChart(
                    panel = panel,
                    data = data,
                    viewport = SAMPLE_RANGE,
                    onViewportChange = {},
                    onPoint = {},
                )
            } else {
                PanelChart(panel, data, touch = ANY_TOUCH)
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

        @JvmStatic
        @Parameters(name = "{0}")
        fun parameters() = eachChartType()
    }
}
