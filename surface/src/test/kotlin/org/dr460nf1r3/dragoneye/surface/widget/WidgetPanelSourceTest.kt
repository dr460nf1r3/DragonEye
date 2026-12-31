package org.dr460nf1r3.dragoneye.surface.widget

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.chart.picture
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CHART
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.NOW
import org.dr460nf1r3.dragoneye.surface.chartOf
import org.dr460nf1r3.dragoneye.surface.panelOf
import org.dr460nf1r3.dragoneye.surface.readingOf
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetPanelSourceTest {
    private val panels = FakePanelReader()
    private val source = WidgetPanelSource(panels)

    @Test
    fun `stores the shown values and not more than fit`() =
        runTest {
            addPanel(readingOf(panelOf("7", title = "Load"), 1.0, 2.0, 3.0, 4.0, 5.0))

            val values = checkNotNull((source.stat(HOME, HOME_CPU) as Outcome.Success).value)

            assertEquals("Load", values.title)
            assertEquals(StatValue(name = "node0", text = "1", meaning = StatValue.Meaning.OK), values.values.first())
            assertEquals(StatValues.MAX_VALUES, values.values.size)
        }

    @Test
    fun `asks with the values that the user chose for the widget`() =
        runTest {
            addPanel(chartOf("web-1" to 42.0))
            val selection = VariableSelection(mapOf("host" to VariableValue.All))

            source.stat(HOME, HOME_CPU.copy(selection = selection))
            source.chart(HOME, HOME_CHART.copy(selection = selection))

            assertEquals(listOf(selection, selection), panels.selections)
        }

    @Test
    fun `a panel with log lines has no values`() =
        runTest {
            addPanel(readingOf(panelOf("7", title = "Last line"), 1.0))
            panels.refused += PanelKey("7") to Refusal.CONFIDENTIAL

            assertEquals(Outcome.Success(null), source.stat(HOME, HOME_CPU))
            assertEquals(Outcome.Success(null), source.chart(HOME, HOME_CHART))
        }

    @Test
    fun `a deleted panel is not found`() =
        runTest {
            assertEquals(Outcome.Failure(StackError.NotFound), source.stat(HOME, HOME_CPU))
            assertEquals(Outcome.Failure(StackError.NotFound), source.chart(HOME, HOME_CHART))
        }

    /** JSON has no NaN, and a query that divides by zero gives it. */
    @Test
    fun `a stored chart has the same lines as the panel, also with numbers that JSON does not have`() =
        runTest {
            val times = List(4) { NOW.toEpochMilli() + it }
            val odd = frameOf("odd", times, listOf(Double.NaN, Double.POSITIVE_INFINITY, null, 3.0))
            val reading = chartOf("web-1" to 42.0, "web-2" to 90.0)
            addPanel(reading.copy(data = reading.data.copy(frames = reading.data.frames + odd)))

            val stored = checkNotNull(storedChart().reading())

            assertEquals(panels.dashboards.getValue("nodes").single(), stored)
            val lines = (stored.picture() as Outcome.Success).value.lines
            assertEquals(listOf("web-1" to "42%", "web-2" to "90%", "odd" to "3%"), lines.map { it.name to it.value })
        }

    /** The file is not encrypted, and an address or a query can have a token. */
    @Test
    fun `a stored chart has no query, no link and no text of an error`() =
        runTest {
            val link = DataLink(title = "secret", url = "https://example.org/secret")
            val reading = chartOf("web-1" to 42.0)
            val options = FieldOptions(links = listOf(link))
            val rules = FieldRules(options, listOf(FieldRules.Override(FieldRules.Matcher.First, options)))
            addPanel(
                reading.copy(
                    panel = reading.panel.copy(description = "secret", links = listOf(link), fields = rules),
                    data = reading.data.copy(errors = mapOf("B" to "secret")),
                ),
            )

            assertFalse("secret" in storedChart().text)
        }

    @Test
    fun `values without their transformation are not stored`() =
        runTest {
            val reading = chartOf("web-1" to 42.0)
            addPanel(reading.copy(data = reading.data.copy(unsupportedTransformations = listOf("spatial"))))

            val error = StackError.TransformationsMissing(listOf("spatial"))
            assertEquals(Outcome.Failure(error), source.chart(HOME, HOME_CHART))
        }

    /** Each change of a widget writes the whole file. */
    @Test
    fun `a chart with too many values is not stored`() =
        runTest {
            val times = List(50_001) { it.toLong() }
            val large = PanelData(listOf(frameOf("a", times, times.map { it.toDouble() })), errors = emptyMap())
            addPanel(chartOf("web-1" to 42.0).copy(data = large))

            assertEquals(Outcome.Failure(StackError.AnswerTooLarge), source.chart(HOME, HOME_CHART))
        }

    @Test
    fun `a chart in the format of another version is not readable`() {
        assertNull(StoredChart("""{"panel":7}""").reading())
        assertNull(StoredChart("").reading())
    }

    private fun addPanel(reading: PanelReading) {
        panels.dashboards["nodes"] = listOf(reading)
    }

    private suspend fun storedChart(): StoredChart =
        checkNotNull((source.chart(HOME, HOME_CHART) as Outcome.Success).value)
}
