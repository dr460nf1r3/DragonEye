package org.dr460nf1r3.dragoneye.data.grafana

import com.sun.management.ThreadMXBean
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory

private const val LIMIT = 2_000
private const val MANY = 100_000

/** The server decides how large a dashboard is, and a phone must open each one. */
class PanelLimitTest {
    @Test
    fun `a dashboard keeps its first panels and rows, and a notice says that some are missing`() {
        val rows = List(500) { """{"type": "row", "title": "R", "panels": [$PANEL, $PANEL, $PANEL]}""" }

        val expected =
            mapOf(
                classic(List(LIMIT) { PANEL }) to (LIMIT to false),
                classic(List(LIMIT + 1) { PANEL }) to (LIMIT to true),
                classic(rows) to (LIMIT to false),
                classic(rows + PANEL) to (LIMIT to true),
                sections(count = 500, size = 3) to (LIMIT to false),
                sections(count = 500, size = 4) to (LIMIT to true),
            )

        assertEquals(
            expected.values.toList(),
            expected.keys.map { spec -> parse(spec).run { this.rows.size() to (notices == TOO_MANY) } },
        )
    }

    @Test
    fun `the work for a dashboard grows with the number of its panels and not faster`() {
        val item = json(PANEL)
        val row = json("""{"type": "row"}""")
        val reader = { items: List<JsonObject> ->
            RowReader(PanelParser(Fixtures.names, hasLoki = true), PanelBudget()).rowsOf(items)
        }
        val _ = reader(List(MANY) { item })

        listOf(item, row).forEach { each ->
            val few = bytesFor { reader(List(MANY / 10) { each }) }
            val many = bytesFor { reader(List(MANY) { each }) }

            assertTrue("$few bytes for a tenth of the items, $many for all", many < few * 15)
        }
    }

    @Test
    fun `equal names cost the same for each item`() {
        val tenth = bytesFor { UniqueNames("panel").run { repeat(MANY / 10) { next(null) } } }
        val all = bytesFor { UniqueNames("panel").run { repeat(MANY) { next(null) } } }

        assertTrue("$tenth bytes for a tenth of the names, $all for all", all < tenth * 15)
    }

    private fun List<Row>.size() = sumOf { row -> row.panels.size + if (row.title == null) 0 else 1 }

    private fun parse(dashboard: String): Dashboard =
        DashboardParser(Fixtures.names, hasLoki = true).parse(dashboard, isStarred = false).value()

    private fun classic(items: List<String>) =
        """{"dashboard": {"uid": "a", "title": "A", "panels": [${items.joinToString()}]}}"""

    private fun sections(
        count: Int,
        size: Int,
    ): String {
        val items = List(size) { """{"spec": {"element": {"name": "one"}}}""" }.joinToString()
        val rows =
            List(count) { """{"spec": {"title": "R", "layout": {"spec": {"items": [$items]}}}}""" }.joinToString()
        val spec = """{"title": "A", "elements": {"one": {"spec": {}}}, "layout": {"spec": {"rows": [$rows]}}}"""
        return """{"metadata": {"name": "a"}, "spec": $spec}"""
    }

    private fun <T> bytesFor(work: () -> T): Long {
        val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
        val before = threads.currentThreadAllocatedBytes
        val _ = work()
        return threads.currentThreadAllocatedBytes - before
    }

    private companion object {
        const val PANEL = """{"id": 1, "type": "stat"}"""
        val TOO_MANY = setOf(DashboardNotice.TOO_MANY_PANELS)
    }
}
