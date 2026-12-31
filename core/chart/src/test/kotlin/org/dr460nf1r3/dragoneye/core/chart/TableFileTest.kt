package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.tableOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Override
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.util.Locale

private const val TIME = 1_798_381_800_000

class TableFileTest {
    private val servers =
        tableOf(
            "Time" to Column.Times(listOf(TIME, TIME + 500, null)),
            "Server" to Column.Texts(listOf("web-1", "db, old", "=web")),
            "Change" to Column.Numbers(listOf(-4.25, 1_234_567.0, null)),
            "Up" to Column.Booleans(listOf(true, false, null)),
        )

    @Test
    fun `the file has each row with raw numbers and times with their offset`() {
        val panel = tablePanel(FieldOptions(unit = "percent", decimals = 0))

        assertEquals(
            listOf(
                "Time,Server,Change,Up",
                "2026-12-27T15:30:00+01:00,web-1,-4.25,true",
                "2026-12-27T15:30:00.5+01:00,\"db, old\",1234567,false",
                ",'=web,,",
            ),
            linesOf(panel, dataOf(servers)),
        )
    }

    @Test
    fun `the rows and the columns are those of the screen`() {
        val hidden = Override(Matcher.ByName("Up"), FieldOptions(visibility = FieldVisibility(isHidden = true)))
        val panel = tablePanel(FieldOptions(cell = CellStyle(isFilterable = true)), hidden)
        val control = TableControl()
        control.sortBy("Change")
        control.sortBy("Change")
        control.toggle(column = "Server", text = "web-1")
        control.toggle(column = "Server", text = "db, old")

        assertEquals(
            listOf("Time,Server,Change", "\"db, old\"", "web-1"),
            linesOf(panel, dataOf(servers), control).mapIndexed { index, line ->
                if (index == 0) line else line.substringAfter(',').substringBeforeLast(',')
            },
        )
    }

    @Test
    fun `the order of the panel applies without a choice of the user, and only the open table is in the file`() {
        val panel =
            panelOf(PanelContent.Table(hasHeader = false, sort = listOf(Sort("Used", isDescending = true))))
        val other = tableOf("Used" to Column.Numbers(listOf(1.0, 3.0, 2.0)))
        val control = TableControl().apply { showFrame(1) }

        assertEquals(listOf("Used", "3", "2", "1"), linesOf(panel, dataOf(servers, other), control))
    }

    @Test
    fun `a link has its title, and no address of a server is in the file`() {
        val link = DataLink(title = "Runbook", url = "https://docs.example.org/\${__value.raw}?token=secret")
        val links =
            Override(Matcher.ByName("Help"), FieldOptions(links = listOf(link), cell = CellStyle(look = Look.Links)))
        val linked = Override(Matcher.ByName("Host"), FieldOptions(links = listOf(link)))
        val table = tableOf("Host" to Column.Texts(listOf("web-1")), "Help" to Column.Texts(listOf("web-1")))

        assertEquals(
            listOf("Host,Help", "web-1,Runbook"),
            linesOf(tablePanel(FieldOptions(), links, linked), dataOf(table)),
        )
    }

    @Test
    fun `a text has what the dashboard shows instead of it, and a number stays a number`() {
        val down = ValueMapping.Display(text = "Down", color = null)
        val mappings = listOf(ValueMapping.Exact("0", down), ValueMapping.Exact("bad", down))
        val table = tableOf("State" to Column.Texts(listOf("bad")), "Up" to Column.Numbers(listOf(0.0)))

        assertEquals(
            listOf("State,Up", "Down,0"),
            linesOf(tablePanel(FieldOptions(mappings = mappings)), dataOf(table)),
        )
    }

    @Test
    fun `the tables in the rows have no column`() {
        val table =
            tableOf("Host" to Column.Texts(listOf("web-1")), ROW_TABLES to Column.Nested(listOf(listOf(servers))))

        assertEquals(listOf("Host", "web-1"), linesOf(tablePanel(FieldOptions()), dataOf(table)))
    }

    private fun tablePanel(
        options: FieldOptions,
        vararg overrides: Override,
    ) = panelOf(PanelContent.Table(hasHeader = true, sort = emptyList()), options, overrides.toList())

    private fun linesOf(
        panel: Panel,
        data: PanelData,
        control: TableControl = TableControl(),
    ): List<String> {
        val output = ByteArrayOutputStream()
        tableFile(
            panel = panel,
            data = data,
            control = control,
            locale = Locale.GERMANY,
            zone = ZoneId.of("Europe/Berlin"),
        )(output)
        val text = output.toString(Charsets.UTF_8)
        assertEquals("Excel needs the mark at the start", '\uFEFF', text.first())
        return text.drop(1).removeSuffix("\r\n").split("\r\n")
    }
}
