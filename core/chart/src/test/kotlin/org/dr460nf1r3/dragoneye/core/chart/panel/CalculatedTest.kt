package org.dr460nf1r3.dragoneye.core.chart.panel

import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.CountDownLatch

/** The other thread only works when the test wants it. */
@RunWith(RobolectricTestRunner::class)
class CalculatedTest {
    @get:Rule
    val compose = createComposeRule()

    private val otherThread = StandardTestDispatcher()
    private val threads = CalculationThreads(otherThread)
    private val calculated = mutableListOf<Int>()
    private val shown = mutableListOf<Int?>()
    private var input by mutableIntStateOf(1)
    private var values by mutableIntStateOf(MANY)

    @Test
    fun `a small result is there from the start`() {
        values = 1
        showResult()

        assertEquals(listOf<Int?>(1), shown)
    }

    @Test
    fun `only a few values are calculated on the main thread`() {
        values = 2_000
        showResult()
        assertEquals(listOf(1), calculated)

        input = 2
        values = 2_001
        compose.waitForIdle()
        assertEquals(listOf(1), calculated)
    }

    @Test
    fun `a zoom calculates only its newest step after the one that runs`() {
        showResult()

        (2..5).forEach { next ->
            input = next
            compose.waitForIdle()
        }
        finish()
        finish()

        assertEquals(listOf(1, 5), calculated)
        assertEquals(5, shown.last())
    }

    @Test
    fun `the last result stays when the next one is larger`() {
        values = 1
        showResult()

        input = 2
        values = MANY
        compose.waitForIdle()
        assertEquals(1, shown.last())

        finish()
        assertEquals(2, shown.last())
    }

    @Test
    fun `the lines of a large chart wait for the other thread`() {
        val ready = CountDownLatch(1)
        val data = dataOf(seriesOf("web", List(MANY) { it.toDouble() }))
        val model = timeSeriesModel(panelFields(panelOf(), data, ENGLISH_UTC), window = null)
        val held = model.series.map { it.copy(extents = Held(it.extents, ready)) }
        show { TimeSeriesPlot(model.copy(series = held, axes = model.axes.map { ChartAxis(it.key, held) }), LABELS) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription(CALCULATING).assertExists()

        ready.countDown()

        compose.waitFor("The plot still calculates") {
            compose.onAllNodesWithContentDescription(CALCULATING).fetchSemanticsNodes().isEmpty()
        }
    }

    private class Held<T>(
        private val values: List<T>,
        private val ready: CountDownLatch,
    ) : AbstractList<T>() {
        override val size: Int get() = values.size

        override fun get(index: Int): T {
            check(Looper.myLooper() != Looper.getMainLooper()) { "The main thread reads the values." }
            ready.await()
            return values[index]
        }
    }

    private fun showResult() =
        show {
            val next = input
            shown +=
                rememberCalculated(values, next, threads = threads) {
                    next.also(calculated::add)
                }
        }

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true, content = content)
        }

    private fun finish() {
        compose.waitForIdle()
        otherThread.scheduler.advanceUntilIdle()
        compose.waitForIdle()
    }

    private companion object {
        const val MANY = 30_000
        const val CALCULATING = "Calculating the chart"
        val LABELS = TimePlaceLabels(ENGLISH_UTC)
    }
}
