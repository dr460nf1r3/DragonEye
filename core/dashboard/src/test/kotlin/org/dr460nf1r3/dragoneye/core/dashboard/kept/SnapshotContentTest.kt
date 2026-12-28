package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private const val LINE = "user dragon logged in"

class SnapshotContentTest {
    private val number = PanelKey("number")
    private val logs = PanelKey("logs")

    @Test
    fun `no log line gets into the text of the file`() {
        val logPanel = panel("logs").copy(content = PanelContent.Unsupported("logs"))
        val cases =
            listOf(
                logPanel to frame("anything"),
                panel("logs") to frame("Time", "Line", "tsNs"),
                panel("logs") to frame("timestamp", "body"),
            )

        cases.forEach { (panel, lines) ->
            val text = KEPT_DASHBOARD.encode(snapshotOf(panel to lines, panel("number") to result(1.0)))
            val kept = KEPT_DASHBOARD.decode(text)

            assertFalse(text, LINE in text)
            assertEquals(setOf(number), kept.panels.keys)
            assertEquals(mapOf(logs to Omission.LOG_LINES), kept.omitted)
        }
    }

    /** A label can have the name of a column of Loki. */
    @Test
    fun `a table with texts is not a log`() {
        val snapshot = snapshotOf(panel("table") to frame("Line", "job"))

        assertEquals(snapshot, snapshot.withoutOmitted())
    }

    @Test
    fun `leaves out only the panels that do not fit`() {
        val large = frame(*Array(4_000) { "column $it" })
        val snapshot =
            snapshotOf(panel("first") to result(1.0), panel("large") to large, panel("last") to result(2.0))
        val small = snapshot.withoutOmitted(limit = 150_000)

        assertEquals(setOf(PanelKey("first"), PanelKey("last")), small.panels.keys)
        assertEquals(mapOf(PanelKey("large") to Omission.TOO_LARGE), small.omitted)
        assertEquals(snapshot, snapshot.withoutOmitted())
    }

    private fun frame(vararg columns: String): PanelData {
        val texts = Column.Texts(listOf(LINE))
        val fields = columns.map { Field(name = it, labels = emptyMap(), displayName = null, column = texts) }
        return PanelData(listOf(Frame(refId = "A", name = null, fields = fields)), errors = emptyMap())
    }

    private fun snapshotOf(vararg panels: Pair<Panel, PanelData>): DashboardSnapshot {
        val range = periodOf(start = START.minusSeconds(3_600), end = START)
        val source = dashboard(rowOf(*panels.map { it.first }.toTypedArray()), isStarred = true)
        return DashboardSnapshot(
            takenAt = START,
            resolved = ResolvedDashboard(source, variables = emptyList(), rows = source.rows),
            window = LAST_HOUR,
            range = range,
            panels = panels.associate { (panel, data) -> panel.key to SnapshotPanel(data, range, START) },
        )
    }
}
