package org.dr460nf1r3.dragoneye.core.chart

import android.os.Looper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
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
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import java.lang.reflect.Modifier.isAbstract
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

/** A large result must not stop the screen, whatever the type of the panel is. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class CalculationThreadTest(
    private val name: String,
    private val content: PanelContent,
) {
    @get:Rule
    val compose = createComposeRule()

    private val reads = AtomicInteger()
    private val others = AtomicInteger()
    private var ready = CountDownLatch(1)
    private var data by mutableStateOf(largeData(), referentialEqualityPolicy())

    @After
    fun finish() {
        ready.countDown()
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

    private fun assertNoWork(panel: @Composable () -> Unit) {
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { panel() } }
        compose.waitForIdle()
        assertEquals("before the result", 0, reads.get())
        assertTrue("$name shows that it calculates", isCalculating())

        ready.countDown()
        compose.waitFor("$name has no result") { !isCalculating() }
        assertVisibleReads()

        ready = CountDownLatch(1)
        data = largeData()
        compose.waitForIdle()
        assertTrue("$name keeps the last result", !isCalculating())
        assertVisibleReads()

        ready.countDown()
        compose.waitFor("$name still calculates") { isQuiet() }
        assertVisibleReads()
    }

    // The new result has the same values as the one before, so a comparison of both reads all of them.
    private fun isQuiet(): Boolean {
        val before = others.get()
        Thread.sleep(QUIET)
        return before == others.get()
    }

    // A table reads the cells that are visible, and only them.
    private fun assertVisibleReads() = assertTrue("$name reads ${reads.get()} values", reads.get() < VISIBLE)

    private fun isCalculating() =
        compose.onAllNodes(hasContentDescription(CALCULATING)).fetchSemanticsNodes().isNotEmpty()

    private fun largeData(): PanelData {
        val start = SAMPLE_START.toEpochMilli()
        val names = if (content is PanelContent.StateTimeline) 2 else ROWS
        val fields =
            listOf(
                sampleField("Time", Times(Watched(ROWS) { start + it })),
                sampleField("Line", Texts(Watched(ROWS) { "text ${it * names / ROWS}" })),
            ) + listOf("value", "open", "close").map { sampleField(it, Numbers(Watched(ROWS, Int::toDouble))) }
        return sampleData(Frame(refId = "A", name = null, fields = fields))
    }

    /** Counts the work of the main thread, and holds back the one of all others until the test is ready for it. */
    private inner class Watched<T>(
        override val size: Int,
        private val valueOf: (Int) -> T,
    ) : AbstractList<T>() {
        override fun get(index: Int): T {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                reads.incrementAndGet()
            } else {
                ready.await()
                others.incrementAndGet()
            }
            return valueOf(index)
        }
    }

    companion object {
        private const val CALCULATING = "Calculating the chart"
        private const val ROWS = 4_000
        private const val VISIBLE = 1_000
        private const val QUIET = 200L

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

        // The module of the dashboards draws them, and their rows do not come from the columns of a result.
        private val LISTS: Set<Class<*>> =
            setOf(AlertListContent::class.java, DashboardListContent::class.java, NewsContent::class.java)

        @JvmStatic
        @Parameters(name = "{0}")
        fun parameters(): List<Array<Any>> {
            val missing = typesWithDrawing(PanelContent::class.java) - CONTENTS.map { it.javaClass }.toSet() - LISTS
            check(missing.isEmpty()) { "Add $missing to this test." }
            return CONTENTS.map { arrayOf(it.javaClass.simpleName, it) }
        }

        private fun typesWithDrawing(type: Class<*>): Set<Class<*>> =
            when {
                PanelContent.Tile::class.java.isAssignableFrom(type) || type == PanelContent.Text::class.java -> {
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
