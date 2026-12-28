package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleSeries
import org.dr460nf1r3.dragoneye.core.chart.sample.wave
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The status history in the states that the other images do not have. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h900dp-notnight")
class TimelineStatesScreenshotTest {
    @Test
    @Config(fontScale = 2f)
    fun largeText() = capture("large_text", CHECKS.data)

    @Test
    fun oneSample() = capture("one_sample", sampleData(sampleSeries("web", listOf(1.0))))

    @Test
    fun empty() = capture("empty", sampleData())

    @Test
    @Config(qualifiers = "de-w480dp-h900dp-notnight")
    fun tooManySamplesInGerman() =
        capture("too_many_german", sampleData(sampleSeries("web", wave(middle = 1.0, height = 0.0))))

    @Test
    fun oneQueryFailed() =
        capture("error", CHECKS.data.copy(errors = mapOf("B" to "parse error: unexpected end of input")))

    @Test
    @Config(qualifiers = "de-w480dp-h900dp-notnight")
    fun pagesInGerman() =
        capturePanel(
            name = "status_history_pages_german",
            panel = samplePanel(HISTORY.copy(rowsPerPage = 2), SAMPLE_LOAD),
            data = CHECKS.data,
        )

    private fun capture(
        name: String,
        data: PanelData,
    ) = capturePanel("status_history_$name", CHECKS.panel, data)
}
