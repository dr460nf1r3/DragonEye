package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import kotlinx.coroutines.asCoroutineDispatcher
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.panel.LocalCalculationThreads
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.TablePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TableView
import org.dr460nf1r3.dragoneye.core.chart.panel.describedAs
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.description
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

private const val CALCULATING = "Calculating the chart"
private const val ROWS = 40_000

// The values that a screen has at the same time.
private const val VISIBLE = 2_000

/** The main thread only reads the values that are visible, also if the result is large. */
@RunWith(RobolectricTestRunner::class)
class LargeResultTest {
    @get:Rule
    val compose = createComposeRule()

    private val main = Thread.currentThread()
    private val reads = AtomicInteger()
    private val waiting = ConcurrentLinkedQueue<Runnable>()

    @Test
    fun `a pie is calculated on another thread`() {
        val table = tableOf("a" to numbers(ROWS))
        assertCalculated(table, PieChartContent(reduceWith())) { input -> Plot(input, PieChartContent(reduceWith())) }

        compose.onNodeWithContentDescription("title. a: 39999, 100%").assertIsDisplayed()
    }

    @Test
    fun `bars and their description are calculated on another thread`() {
        val table = tableOf("name" to Texts(watched(ROWS) { "host-$it" }), "a" to numbers(ROWS))
        assertCalculated(table, BARS) { input -> Plot(input, BARS) }

        compose.onNodeWithContentDescription("title. host-0: 0. host-1: 1", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the columns of a table are measured on another thread`() {
        val content = PanelContent.Table(hasHeader = true, sort = emptyList())
        val columns = Array(300) { "c$it" to numbers(60) }
        assertCalculated(tableOf(*columns), content) { input ->
            TablePanel(
                fields = input.fields,
                content = content,
                view = TableView(window = null, isLarge = true) { StableList(emptyList()) },
            )
        }

        compose.onNodeWithText("c1").assertIsDisplayed()
    }

    private fun assertCalculated(
        table: Frame,
        content: PanelContent,
        panel: @Composable (PlotInput) -> Unit,
    ) {
        val threads = CalculationThreads(Executor(waiting::add).asCoroutineDispatcher())
        val fields = StableList(fieldsOf(table, panel = panelOf(content)))
        reads.set(0)
        compose.setContent {
            CompositionLocalProvider(LocalCalculationThreads provides threads) {
                DragonEyeTheme(isMotionRemoved = true) { Column { panel(PlotInput(fields, null, ENGLISH_UTC)) } }
            }
        }
        compose.waitForIdle()
        assertEquals("before the result", 0, reads.get())

        while (waiting.isNotEmpty()) {
            thread { generateSequence(waiting::poll).forEach(Runnable::run) }.join()
            compose.waitForIdle()
        }
        compose.onNode(hasContentDescription(CALCULATING)).assertDoesNotExist()
        assertTrue("${reads.get()} values", reads.get() < VISIBLE)
    }

    private fun numbers(rows: Int) = Numbers(watched(rows) { it.toDouble() })

    private fun <T> watched(
        rows: Int,
        valueOf: (Int) -> T,
    ) = WatchedList(rows, onRead = { if (Thread.currentThread() === main) reads.incrementAndGet() }, valueOf)
}

@Composable
private fun Plot(
    input: PlotInput,
    content: PanelContent.Plot,
) {
    val description = content.drawing().description("title", input)
    content.drawing().Small(input, Modifier.describedAs(description.orEmpty()))
}
