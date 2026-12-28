package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

/** The options and the data of the panels with categories, as the real Grafana gives them to a Viewer. */
class CategoryPanelsStackTest {
    private val http = StackHttp(StackUser.VIEWER)

    @Test
    fun `a pie chart has its options and all its values`() =
        runTest {
            val panel = panel("Share of each product")
            val pie = panel.content as PieChartContent

            assertEquals(true, pie.isDonut)
            assertEquals(true, pie.reduce.isShowingAllValues)
            assertEquals(setOf(Part.NAME, Part.PERCENT), pie.labels)
            assertEquals(Legend(parts = setOf(Part.VALUE, Part.PERCENT)), pie.legend)
            assertEquals(listOf(10.0, 4.0, 7.0, 12.0, 3.0), numbersOf(panel, "units"))
        }

    @Test
    fun `a share below zero reaches the pie chart`() =
        runTest {
            assertEquals(listOf(12.0, -3.0, 5.0), numbersOf(panel("A share below zero"), "value"))
        }

    @Test
    fun `a bar chart has its options and a number for each category`() =
        runTest {
            val panel = panel("Many categories")
            val bars = panel.content as BarChartContent

            assertEquals(Orientation.HORIZONTAL, bars.orientation)
            assertEquals(ValueVisibility.NEVER, bars.valueVisibility)
            assertEquals(false, bars.legend.isVisible)
            assertEquals(24, numbersOf(panel, "load").size)
            val fruit = panel("Units and price")
            assertEquals(listOf(14.0, 19.0, 3.0), numbersOf(fruit, "units"))
            assertEquals(listOf(2.0, 1.0, 0.0), numbersOf(fruit, "returned"))
        }

    private suspend fun panel(title: String): Panel =
        GrafanaDashboardCatalog(http, ParserThreads())
            .load(TestStack.profile, "dragoneye-categories")
            .value()
            .rows
            .flatMap { it.panels }
            .single { it.title == title }

    private suspend fun numbersOf(
        panel: Panel,
        field: String,
    ): List<Double?> {
        val now = Clock.systemUTC().instant()
        val request =
            PanelRequest(
                targets = panel.targets,
                range = TimeRange(start = now - Duration.ofMinutes(5), end = now),
                intervalMilliseconds = 5_000,
                maxDataPoints = 200,
                zone = ZoneOffset.UTC,
            )
        val frame =
            GrafanaPanelQueries(http, ParserThreads())
                .run(TestStack.profile, request)
                .value()
                .frames
                .first()
        return (frame.fields.single { it.name == field }.column as Column.Numbers).values
    }
}
