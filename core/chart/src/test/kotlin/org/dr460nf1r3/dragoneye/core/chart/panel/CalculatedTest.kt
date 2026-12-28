package org.dr460nf1r3.dragoneye.core.chart.panel

import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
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

    private val otherThread = HeldThread(compose)
    private val calculated = mutableListOf<Int>()
    private val shown = mutableListOf<Int?>()
    private var input by mutableIntStateOf(1)

    private val result: @Composable () -> Unit = {
        val next = input
        shown += rememberCalculated(next, threads = otherThread.threads) { next.also(calculated::add) }
    }

    @Test
    fun `no result comes from the main thread, also not a small one`() {
        showResult()
        compose.waitForIdle()

        assertEquals(emptyList<Int>(), calculated)
        assertEquals(listOf<Int?>(null), shown)
    }

    @Test
    fun `a picture has its result at once, because it is not drawn again`() {
        show { CompositionLocalProvider(LocalInspectionMode provides true) { result() } }

        assertEquals(listOf<Int?>(1), shown)
    }

    @Test
    fun `a zoom calculates only its newest step after the one that runs`() {
        showResult()

        (2..5).forEach { next ->
            input = next
            compose.waitForIdle()
        }
        otherThread.finish()
        otherThread.finish()

        assertEquals(listOf(1, 5), calculated)
        assertEquals(5, shown.last())
    }

    @Test
    fun `the last result stays until the next one`() {
        showResult()
        otherThread.finish()

        input = 2
        compose.waitForIdle()
        assertEquals(1, shown.last())

        otherThread.finish()
        assertEquals(2, shown.last())
    }

    @Test
    fun `the lines of a chart wait for the other thread`() {
        val ready = CountDownLatch(1)
        val data = dataOf(seriesOf("web", List(3) { it.toDouble() }))
        val model = timeSeriesModel(panelFields(panelOf(), data, ENGLISH_UTC), window = null)
        val held = model.series.map { it.copy(extents = Held(it.extents, ready)) }
        show { TimeSeriesPlot(model.copy(series = held, axes = model.axes.map { ChartAxis(it.key, held) }), LABELS) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription(CALCULATING).assertExists()

        ready.countDown()

        compose.waitFor("The chart has no lines") {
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

    private fun showResult() = show(result)

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true, content = content)
        }

    private companion object {
        const val CALCULATING = "Calculating the chart"
        val LABELS = TimePlaceLabels(ENGLISH_UTC)
    }
}
