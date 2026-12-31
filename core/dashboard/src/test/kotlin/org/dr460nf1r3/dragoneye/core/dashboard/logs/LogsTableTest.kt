package org.dr460nf1r3.dragoneye.core.dashboard.logs

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.testing.fakes.logFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val BODY = "___LOG_LINE_BODY___"
private const val LABELS = """{"job": "node", "level": "info", "detected_level": "error"}"""
private const val DETECTED = "detected_level"

/**
 * Ported from public/app/plugins/panel/logstable/fields/logs.test.ts, fields/defaultLogLevelColumnConfig.test.ts and
 * hooks/useOrganizeFields.test.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
class LogsTableTest {
    @Test
    fun `a panel without columns has the time, the level and the text`() {
        val table = tableOf(LogsTableContent(), frame(labels = LABELS))

        assertEquals(listOf("Time", DETECTED, "Line"), table.shownNames())
        assertEquals(listOf("error", "error"), table.textsOf(DETECTED))
        assertEquals(listOf("first", "second"), table.textsOf("Line"))
    }

    @Test
    fun `the level is a label that at least one line has`() {
        val levels =
            listOf("""{"level": "info"}""", """{"detected_level": "", "level": "info"}""", """{"job": "node"}""")

        val columns = levels.map { labels -> tableOf(LogsTableContent(), frame(labels)).shownNames() }

        assertEquals(
            listOf(listOf("Time", "level", "Line"), listOf("Time", "level", "Line"), listOf("Time", "Line")),
            columns,
        )
    }

    @Test
    fun `shows the chosen columns and labels in their order`() {
        val table = tableOf(LogsTableContent(columns = listOf("job", BODY, "nothing", "id", "Line")), frame())

        assertEquals(listOf("job", "Line", "id"), table.shownNames())
        assertEquals(listOf("node", "node"), table.textsOf("job"))
    }

    @Test
    fun `the time gives the order, also if the panel does not show it`() {
        val content = LogsTableContent(columns = listOf(BODY))
        val own = listOf(Sort("job", isDescending = false))

        assertEquals(listOf(Sort("Time", isDescending = true)), tableOf(content).sort)
        assertEquals(listOf(Sort("Time", isDescending = false)), tableOf(content.copy(isNewestFirst = false)).sort)
        assertEquals(own, tableOf(content.copy(table = Table(hasHeader = true, sort = own))).sort)
        assertEquals(listOf("Line", "Time"), tableOf(content).frame.fields.map { it.name })
    }

    @Test
    fun `each level has its colour in a pill`() {
        val colors =
            listOf("critical", "ERROR", "warn", "info", "debug", "unknown").map { level ->
                val field = tableOf(LogsTableContent(), frame(labels = """{"level": "$level"}""")).field("level")
                assertEquals(Look.Pill, field.options.cell?.look)
                field.options.mappings
                    .orEmpty()
                    .map { (it as ValueMapping.Exact).value to it.display.color }
            }

        val expected =
            listOf("critical" to "red", "ERROR" to "red", "warn" to "orange", "info" to "blue", "debug" to "text")
        assertEquals(expected.map { listOf(it) } + listOf(emptyList()), colors)
    }

    @Test
    fun `the level keeps the mappings and the look of the panel`() {
        val mapping = ValueMapping.Exact("error", ValueMapping.Display(text = "Bad", color = "purple"))
        val defaults = FieldOptions(mappings = listOf(mapping), cell = CellStyle(look = Look.ColoredText))

        val level = tableOf(LogsTableContent(), frame(labels = LABELS), defaults).field(DETECTED)

        assertEquals(listOf(mapping), level.options.mappings)
        assertNull(level.options.cell)
    }

    /** A cell has one line. The layout of a line with a megabyte would stop the app. */
    @Test
    fun `a cell has the start of the text, and the line has all of it`() {
        val text = "a\nb\r\n" + "x".repeat(100_000)
        val wrapped = FieldOptions(cell = CellStyle(isWrapped = true))

        val table = tableOf(LogsTableContent(), logFrame(text to 1))
        val start = table.textsOf("Line").single().orEmpty()

        assertEquals("a b xx", start.take(6))
        assertEquals(true, start.length < 2_000)
        assertEquals(text, table.lines.single()?.text)
        assertEquals("a\nb", tableOf(LogsTableContent(), logFrame("a\nb" to 1), wrapped).textsOf("Line").single())
    }

    @Test
    fun `shows the chosen frame, or else the first one`() {
        val frames = listOf(logFrame("first" to 1), logFrame("other" to 1, refId = "B"))

        val shown =
            listOf(0, 1, 2).map {
                PanelData(frames, errors = emptyMap()).logsTable(LogsTableContent(frame = it), FieldOptions())
            }

        assertEquals(listOf("first", "other", "first"), shown.map { it?.lines?.single()?.text })
    }

    @Test
    fun `a row without a time has no line`() {
        val columns = mapOf("Time" to Column.Times(listOf(null, 5)), "Line" to Column.Texts(listOf("a", "b")))
        val fields =
            columns.map { (name, column) ->
                Field(name = name, labels = emptyMap(), displayName = null, column = column)
            }

        val table = tableOf(LogsTableContent(), Frame("A", name = null, fields = fields))

        assertEquals(listOf(null, "b"), table.lines.map { it?.text })
        assertEquals(listOf("a", "b"), table.textsOf("Line"))
    }

    @Test
    fun `a result without lines has no table`() {
        assertNull(result(1.0).logsTable(LogsTableContent(), FieldOptions()))
        assertNull(PanelData(emptyList(), errors = emptyMap()).logsTable(LogsTableContent(), FieldOptions()))
    }

    private fun frame(labels: String = """{"job": "node"}""") = logFrame("first" to 2, "second" to 1, labels = labels)

    private fun tableOf(
        content: LogsTableContent,
        frame: Frame = frame(),
        defaults: FieldOptions = FieldOptions(),
    ): LogsTable = checkNotNull(PanelData(listOf(frame), errors = emptyMap()).logsTable(content, defaults))

    private fun LogsTable.field(name: String) = frame.fields.single { it.name == name }

    private fun LogsTable.textsOf(name: String) = (field(name).column as Column.Texts).values

    private fun LogsTable.shownNames() = frame.fields.filter { it.options.visibility?.isHidden != true }.map { it.name }
}
